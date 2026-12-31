package com.hoard.engine.land;

import java.util.stream.IntStream;

/**
 * The lie of the land before anything is put on it: one height for every column, how high water stands there, what sort of country it is
 * and whether a road goes over it. Always made for the whole country, whatever part of it is being built, because water and roads
 * come from far away.
 */
public final class Terrain {
    public static final int N = Land.SIZE;
    /** Water stands with its top cell at these heights. */
    public static final int LAKE = 76, SEA = Land.SEA;

    /** Kinds of country. */
    public static final byte VALE = 0, RUSTWOOD = 1, SALLOWS = 2, COLD = 3, WESTERING = 4, DOWNS = 5;

    /** How high the ground is. The top cell is this rounded down. */
    public final float[] high = new float[N * N];
    /** The top cell of water here, or 0. */
    public final byte[] wet = new byte[N * N];
    /** Which way water goes, east then south, in sixteenths of a block a second. */
    public final byte[] flow = new byte[N * N * 2];
    public final byte[] kind = new byte[N * N];
    /** 0 nothing, else a sort of road from {@link Roads}. */
    public final byte[] road = new byte[N * N];
    /** Steps away from the nearest road, up to 60. */
    public final byte[] off = new byte[N * N];
    /** Blocks to the nearest water, up to 60. */
    public final byte[] shore = new byte[N * N];
    /** Steepness: blocks up for one along, over four blocks. */
    public final float[] steep = new float[N * N];
    /** Where water would gather if it rained: big in hollows and stream beds, small on ridges. */
    public float[] damp;

    static int at(int x, int z) {
        return z * N + x;
    }

    static boolean in(int x, int z) {
        return (x | z) >= 0 && x < N && z < N;
    }

    public float high(int x, int z) {
        return high[at(Math.max(0, Math.min(N - 1, x)), Math.max(0, Math.min(N - 1, z)))];
    }

    /** The top cell of ground here. */
    public int top(int x, int z) {
        return (int) high(x, z);
    }

    public int wet(int x, int z) {
        return in(x, z) ? wet[at(x, z)] & 255 : 0;
    }

    public int road(int x, int z) {
        return in(x, z) ? road[at(x, z)] : 0;
    }

    public int kind(int x, int z) {
        return kind[at(Math.max(0, Math.min(N - 1, x)), Math.max(0, Math.min(N - 1, z)))];
    }

    interface Cell {
        void at(int x, int z, int i);
    }

    static void each(final Cell c) {
        IntStream.range(0, N).parallel().forEach(z -> {
            for (int x = 0; x < N; x++) c.at(x, z, z * N + x);
        });
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float smooth(double from, double to, double x) {
        double t = Math.max(0, Math.min(1, (x - from) / (to - from)));
        return (float) (t * t * (3 - 2 * t));
    }

    public Terrain() {
        long s = System.nanoTime();
        Shape.kinds(this);
        s = took("Shape.kinds(", s);
        Shape.raise(this);
        s = took("Shape.raise(", s);
        damp = Erosion.wear(this);
        s = took("damp = Erosi", s);
        Shape.harden(this);
        s = took("Shape.harden", s);
        Shape.sites(this);
        s = took("Shape.sites(", s);
        Water.fill(this);
        s = took("Water.fill(t", s);
        Roads.lay(this);
        s = took("Roads.lay(th", s);
        Water.settle(this);
        s = took("Water.settle", s);
        measure();
        s = took("measure();", s);
    }

    /** Flat, for trying things out on. */
    Terrain(float high) {
        java.util.Arrays.fill(this.high, high);
        java.util.Arrays.fill(off, (byte) 60);
        java.util.Arrays.fill(shore, (byte) 60);
        damp = new float[N * N];
    }

    private static long took(String what, long since) {
        if (Boolean.getBoolean("times")) System.out.println(what + " " + (System.nanoTime() - since) / 1000000 + " ms");
        return System.nanoTime();
    }

    private void measure() {
        each((x, z, i) -> {
            float a = high(x + 2, z) - high(x - 2, z), b = high(x, z + 2) - high(x, z - 2);
            steep[i] = (float) Math.sqrt(a * a + b * b) / 4;
        });
        spread(off, 60, i -> road[i] != 0);
        spread(shore, 60, i -> wet[i] != 0);
    }

    interface Where {
        boolean is(int i);
    }

    /** How far each column is from the nearest one that is something, near enough: two sweeps. */
    static void spread(byte[] out, int most, Where w) {
        int[] d = new int[N * N];
        for (int i = 0; i < d.length; i++) d[i] = w.is(i) ? 0 : most * 5;
        for (int z = 0; z < N; z++)
            for (int x = 0; x < N; x++) {
                int i = at(x, z);
                if (x > 0) d[i] = Math.min(d[i], d[i - 1] + 5);
                if (z > 0) {
                    d[i] = Math.min(d[i], d[i - N] + 5);
                    if (x > 0) d[i] = Math.min(d[i], d[i - N - 1] + 7);
                    if (x < N - 1) d[i] = Math.min(d[i], d[i - N + 1] + 7);
                }
            }
        for (int z = N - 1; z >= 0; z--)
            for (int x = N - 1; x >= 0; x--) {
                int i = at(x, z);
                if (x < N - 1) d[i] = Math.min(d[i], d[i + 1] + 5);
                if (z < N - 1) {
                    d[i] = Math.min(d[i], d[i + N] + 5);
                    if (x > 0) d[i] = Math.min(d[i], d[i + N - 1] + 7);
                    if (x < N - 1) d[i] = Math.min(d[i], d[i + N + 1] + 7);
                }
                out[i] = (byte) (d[i] / 5);
            }
    }

    /** How far a point is from a line through these points (x z x z ...), and how far along it the nearest place is, 0 to the number of pieces. */
    static double[] line(double x, double z, double... p) {
        double best = 1e9, along = 0;
        for (int i = 0; i + 3 < p.length; i += 2) {
            double ax = p[i], az = p[i + 1], bx = p[i + 2] - ax, bz = p[i + 3] - az, t = Math.max(0, Math.min(1, ((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz)));
            double d = Noise.far(x - ax - t * bx, z - az - t * bz);
            if (d < best) {
                best = d;
                along = i / 2 + t;
            }
        }
        return new double[]{best, along};
    }
}
