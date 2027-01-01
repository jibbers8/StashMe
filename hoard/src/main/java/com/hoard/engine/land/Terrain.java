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

    /** Round Kilnhall House Marrow has the last fire in the north, and there is light in its windows when nothing else burns. */
    public static boolean kept(int x, int z) {
        return (x - 565) * (x - 565) + (z - 112) * (z - 112) < 78 * 78;
    }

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
    /** Not nothing where a fall keeps the stone wet and dark. */
    final byte[] spray = new byte[N * N];
    /** The columns that are somebody's only way out of somewhere. */
    final java.util.BitSet earth = new java.util.BitSet(N * N), stepped = new java.util.BitSet(N * N);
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
        Walks.ground(this);
        s = took("Roads.lay(th", s);
        Water.settle(this);
        s = took("Water.settle", s);
        open();
        s = took("open", s);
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

    static long took(String what, long since) {
        if (Boolean.getBoolean("times")) System.out.println(what + " " + (System.nanoTime() - since) / 1000000 + " ms");
        return System.nanoTime();
    }

    /**
     * Wherever one can get to, one can get away from again: the lowest place in the wall round any hole is given steps, a block or two of fallen rock at a time.
     */
    private void open() {
        int[] feet = new int[N * N];
        byte[] deck = Roads.last.deck;
        // Somebody swimming has their feet a block lower than somebody standing on the bank
        for (int i = 0; i < N * N; i++) feet[i] = Math.max((int) high[i], Math.max((wet[i] & 255) - 1, deck[i] & 255));
        open(feet, i -> {
            // Nor lower than any water beside it
            int x = i % N, z = i / N;
            feet[i] = Math.max(feet[i], Math.max(Math.max(wet(x - 1, z), wet(x + 1, z)), Math.max(wet(x, z - 1), wet(x, z + 1))));
            high[i] = feet[i] + .5f;
            stepped.set(i);
            wet[i] = 0;
            flow[i * 2] = flow[i * 2 + 1] = 0;
        });
    }

    interface Raised {
        void at(int i);
    }

    /** @param feet how high the ground is, and is made @param raised told of every column that has been made higher */
    static void open(int[] feet, Raised raised) {
        boolean[] home = new boolean[N * N];
        int[] todo = new int[N * N];
        int head = 0, tail = 0;
        Erosion.Heap heap = new Erosion.Heap(1 << 16);
        home[todo[tail++] = at(700, 470)] = true;
        while (true) {
            while (head < tail) {
                int a = todo[head++], x = a % N, z = a / N;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0), b = at(nx, nz);
                    if (!in(nx, nz) || home[b]) continue;
                    if (feet[a] - feet[b] <= 1) home[todo[tail++] = b] = true;
                    else heap.push(b, feet[a] - feet[b]);
                }
            }
            if (heap.size == 0) return;
            int b = heap.pop(), x = b % N, z = b / N, up = 1 << 9;
            if (home[b]) continue;
            for (int k = 0; k < 4; k++) {
                int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
                if (in(nx, nz) && home[at(nx, nz)]) up = Math.min(up, feet[at(nx, nz)]);
            }
            feet[b] = up - 1;
            raised.at(b);
            home[todo[tail++] = b] = true;
        }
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
