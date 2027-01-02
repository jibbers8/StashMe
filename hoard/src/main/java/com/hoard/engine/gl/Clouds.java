package com.hoard.engine.gl;

import com.hoard.engine.land.Light;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.ByteBuffer;
import java.util.Random;

/**
 * Clouds built of big blocks, heaped up like real ones: flat below, billowing above, each darkening whatever is behind it. They are
 * made once, and one square of them repeats for ever as they drift.
 */
final class Clouds {
    static final String[] ATTRIBUTES = {"aAt", "aLight", "aHeap"};
    /** Blocks to one of their cells, across and up, and how many cells there are. */
    static final int WIDE = 24, HIGH = 11, N = 256, H = 26, PIECE = 32, BASE = 330;
    private static final int STRIDE = 20;
    private final int[] first = new int[N / PIECE * (N / PIECE) + 1];
    private final int buffer;
    int draws, quads;

    Clouds() {
        boolean[] c = new boolean[N * N * H];
        Random r = new Random(41);
        for (int k = 0; k < 74; k++) {
            // A few great heaps, many middling ones, and scraps. They keep together in banks with clear sky between.
            double bank = r.nextInt(9) * 2.4, big = k < 9 ? 13 + r.nextInt(8) : k < 34 ? 5 + r.nextInt(6) : 2 + r.nextInt(3);
            double cx = (Math.sin(bank * 3.1) * .5 + .5) * N + r.nextGaussian() * 26, cz = (Math.cos(bank * 1.7) * .5 + .5) * N + r.nextGaussian() * 26;
            double way = r.nextDouble() * .7 - .35;
            int parts = (int) (big * 2.6);
            for (int i = 0; i < parts; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()), out = d * big * (i < parts / 3 ? 1.5 : 1);
                double x = cx + Math.cos(a) * out * 1.25, z = cz + Math.sin(a) * out * .75 + Math.cos(a) * out * way, size = Math.max(1.1, big * (.62 - .42 * d) * (.55 + .6 * r.nextDouble()));
                double y = size * (.1 + .75 * r.nextDouble()) * (1 - d * .7);
                for (int j = 0; j < H; j++)
                    for (int v = (int) Math.floor(z - size); v <= z + size; v++)
                        for (int u = (int) Math.floor(x - size); u <= x + size; u++) {
                            double dx = (u + .5 - x) / size, dy = (j + .5 - y) * HIGH / (WIDE * .8) / size, dz = (v + .5 - z) / size;
                            // Rough, or they come out as balls.
                            if (dx * dx + dy * dy + dz * dz < .62 + .5 * rough(u >> 1, j >> 1, v >> 1) + .16 * rough(u, j, v)) c[at(u, j, v)] = true;
                        }
            }
        }
        // Their bellies are flat, but not cut with a knife.
        for (int v = 0; v < N; v++)
            for (int u = 0; u < N; u++) if (rough(u >> 1, 7, v >> 1) * .7 + rough(u, 9, v) * .3 > .56) c[at(u, 0, v)] = c[at(u, 1, v)] && rough(u >> 2, 5, v >> 2) > .5;
        int[] heap = heaps(c);
        ByteBuffer b = BufferUtils.createByteBuffer(1 << 20);
        int n = 0;
        for (int p = 0; p < first.length - 1; p++) {
            first[p] = n;
            int px = p % (N / PIECE) * PIECE, pz = p / (N / PIECE) * PIECE;
            for (int j = 0; j < H; j++)
                for (int v = pz; v < pz + PIECE; v++)
                    for (int u = px; u < px + PIECE; u++) {
                        if (!c[at(u, j, v)]) continue;
                        for (int f = 0; f < 6; f++) {
                            int[] d = OUT[f];
                            if (j + d[1] >= 0 && j + d[1] < H && c[at(u + d[0], j + d[1], v + d[2])]) continue;
                            if (b.remaining() < STRIDE * 4) {
                                ByteBuffer o = BufferUtils.createByteBuffer(b.capacity() * 2);
                                b.flip();
                                o.put(b);
                                b = o;
                            }
                            for (int k = 0; k < 4; k++) {
                                int x = u - px + CORNER[f][k * 3], y = j + CORNER[f][k * 3 + 1], z = v - pz + CORNER[f][k * 3 + 2];
                                b.putShort((short) x).putShort((short) y).putShort((short) z).putShort((short) f);
                                b.put(light(c, u, j, v, f, x + px, y, z + pz, Light.EVENING)).put(light(c, u, j, v, f, x + px, y, z + pz, Light.MORNING)).put(open(c, f, x + px, y, z + pz)).put(thick(c, u, j, v));
                                int h = heap[at(u, j, v)] * 3;
                                b.putShort((short) near(heaps[h], px)).putShort((short) near(heaps[h + 1], pz)).putShort((short) heaps[h + 2]).putShort((short) 0);
                            }
                            n += 4;
                        }
                    }
        }
        first[first.length - 1] = n;
        b.flip();
        buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, b, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /** For each heap its middle, in cells, and half of how wide it is. */
    private int[] heaps;

    private static int near(int at, int piece) {
        return Math.floorMod(at - piece - PIECE / 2 + N / 2, N) - N / 2 + PIECE / 2;
    }

    /** Which heap each cell hangs together with, seen from below. Crumbs that belong to nothing are blown away: alone in the sky they are paper. */
    private int[] heaps(boolean[] c) {
        int[] of = new int[N * N], out = new int[c.length], row = new int[N * N * 2];
        java.util.Arrays.fill(of, -1);
        java.util.List<Integer> all = new java.util.ArrayList<Integer>();
        boolean[] any = new boolean[N * N];
        for (int i = 0; i < c.length; i++) if (c[i]) any[i % (N * N)] = true;
        for (int i = 0; i < N * N; i++) {
            if (!any[i] || of[i] >= 0) continue;
            // Walked without wrapping, so that a heap over the seam has its middle in itself.
            int from = 0, to = 0, x0 = 1 << 20, x1 = -x0, z0 = x0, z1 = -x0;
            row[to++] = i % N;
            row[to++] = i / N;
            of[i] = all.size() / 3;
            while (from < to) {
                int x = row[from++], z = row[from++];
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                z0 = Math.min(z0, z);
                z1 = Math.max(z1, z);
                for (int f = 2; f < 6; f++) {
                    int nx = x + OUT[f][0], nz = z + OUT[f][2], k = (nz & N - 1) * N + (nx & N - 1);
                    if (!any[k] || of[k] >= 0) continue;
                    of[k] = all.size() / 3;
                    row[to++] = nx;
                    row[to++] = nz;
                }
            }
            if (to / 2 < 9) for (int k = 0; k < to; k += 2) for (int j = 0; j < H; j++) c[at(row[k], j, row[k + 1])] = false;
            all.add((x0 + x1) / 2);
            all.add((z0 + z1) / 2);
            all.add(Math.max(x1 - x0, z1 - z0) / 2 + 1);
        }
        for (int i = 0; i < c.length; i++) out[i] = of[i % (N * N)];
        heaps = new int[all.size()];
        for (int i = 0; i < heaps.length; i++) heaps[i] = all.get(i);
        return out;
    }

    void close() {
        GL15.glDeleteBuffers(buffer);
    }

    /** Up, down, north, south, west, east, and their corners against the clock. */
    private static final int[][] OUT = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final int[][] CORNER = {
            {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0}, {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1}, {1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0},
            {0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1}, {0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1}, {1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 0}};

    private static double rough(int u, int j, int v) {
        int h = u * 374761393 + j * 668265263 + v * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 1023) / 1023.0;
    }

    private static int at(int u, int j, int v) {
        return (j * N + (v & N - 1)) * N + (u & N - 1);
    }

    private static boolean full(boolean[] c, double x, double y, double z) {
        int j = (int) Math.floor(y);
        return j >= 0 && j < H && c[at((int) Math.floor(x), j, (int) Math.floor(z))];
    }

    /** How much sun is left at this corner after what stands in its way. */
    private static byte light(boolean[] c, int u, int j, int v, int f, int x, int y, int z, float[] sun) {
        double sx = sun[0], sy = sun[1] * WIDE / HIGH, sz = sun[2], through = 0;
        // Starts from just outside its own face, a little towards the middle of it.
        double ax = x + (u + .5 - x) * .3 + OUT[f][0] * .4, ay = y + (j + .5 - y) * .3 + OUT[f][1] * .4, az = z + (v + .5 - z) * .3 + OUT[f][2] * .4;
        for (double t = .5; t < 14; t += .7) if (full(c, ax + sx * t, ay + sy * t, az + sz * t)) through += .7;
        return (byte) Math.round(255 * Math.exp(-through * .42));
    }

    /** How little of itself is round this corner: folds are darker than what stands out. */
    private static byte open(boolean[] c, int f, int x, int y, int z) {
        int n = 0;
        for (int k = 0; k < 8; k++) if (full(c, x - .5 + (k & 1) + OUT[f][0], y - .5 + (k >> 1 & 1) + OUT[f][1], z - .5 + (k >> 2) + OUT[f][2])) n++;
        return (byte) (255 - n * 26);
    }

    /** How much cloud there is over this: the middle of a belly is darker than its rim. */
    private static byte thick(boolean[] c, int u, int j, int v) {
        int n = 0;
        for (int k = j + 1; k < H; k++) if (c[at(u, k, v)]) n++;
        return (byte) Math.min(255, n * 30);
    }

    /** The shader is in use. */
    void draw(Shader s, Planes seen, double x, double y, double z, float time) {
        int across = N * WIDE, piece = PIECE * WIDE;
        double dx = time * 1.6, dz = time * .5;
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        for (int i = 0; i < 3; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_SHORT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_UNSIGNED_BYTE, true, STRIDE, 8);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_SHORT, false, STRIDE, 12);
        for (int p = 0; p < first.length - 1; p++) {
            int many = first[p + 1] - first[p];
            if (many == 0) continue;
            double ox = p % (N / PIECE) * piece + dx - x, oz = p / (N / PIECE) * piece + dz - z;
            // Whichever copy of it is nearest.
            ox -= Math.round((ox + piece / 2.0) / across) * across;
            oz -= Math.round((oz + piece / 2.0) / across) * across;
            float low = (float) (BASE - y);
            if (!seen.box((float) ox, low, (float) oz, (float) ox + piece, low + H * HIGH, (float) oz + piece)) continue;
            s.set("uOrigin", (float) ox, low, (float) oz);
            // First how far off they are, so that where they are thin one sees the sky through them and not their own insides.
            GL11.glColorMask(false, false, false, false);
            GL11.glDrawArrays(GL11.GL_QUADS, first[p], many);
            GL11.glColorMask(true, true, true, true);
            GL11.glDepthFunc(GL11.GL_EQUAL);
            GL11.glEnable(GL11.GL_BLEND);
            org.lwjgl.opengl.GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glDrawArrays(GL11.GL_QUADS, first[p], many);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            draws++;
            quads += many / 4;
        }
        for (int i = 0; i < 3; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
