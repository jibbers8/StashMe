package com.hoard.engine.land;

import java.util.Arrays;

/**
 * Rain, for a long time. Rivers cut down in proportion to how much land drains through them while the ground is slowly pushed back up to
 * where it was drawn, which is what gives mountains their branching ridges and valleys that all lead somewhere; then loose
 * slopes slide.
 */
final class Erosion {
    private static final int N = Terrain.N, M = N / 2;

    private Erosion() {
    }

    /** @return how much land drains through each column, as a power of two */
    static float[] wear(Terrain t) {
        final float[] want = new float[M * M], hard = new float[M * M];
        for (int z = 0; z < M; z++)
            for (int x = 0; x < M; x++) {
                int i = Terrain.at(x * 2, z * 2);
                want[z * M + x] = (t.high[i] + t.high[i + 1] + t.high[i + N] + t.high[i + N + 1]) / 4 + Noise.at(x, 5, z) * .3f;
                int k = t.kind[i];
                hard[z * M + x] = k == Terrain.COLD ? .8f : k == Terrain.SALLOWS ? .02f : k == Terrain.RUSTWOOD ? .24f : k == Terrain.WESTERING ? .16f : .09f;
            }
        final float[] h = want.clone();
        int[] order = new int[M * M], to = new int[M * M];
        final float[] area = new float[M * M];
        for (int step = 0; step < 34; step++) {
            drain(h, order, to);
            Arrays.fill(area, 1);
            for (int k = order.length - 1; k >= 0; k--) if (to[order[k]] != order[k]) area[to[order[k]]] += area[order[k]];
            for (int i : order) {
                if (to[i] == i) continue;
                float f = .034f * hard[i] * (float) Math.sqrt(area[i]) / (away(i, to[i]) ? 1.414f : 1);
                float v = h[i] + .05f * (want[i] - h[i]);
                h[i] = (v + f * Math.min(v, h[to[i]])) / (1 + f);
            }
            slide(h, hard);
        }
        final float[] damp = new float[N * N];
        final float[] high = t.high;
        Terrain.each((x, z, i) -> {
            float gx = Math.max(0, Math.min(M - 1.001f, (x - .5f) / 2)), gz = Math.max(0, Math.min(M - 1.001f, (z - .5f) / 2));
            int ix = (int) gx, iz = (int) gz, o = iz * M + ix;
            float fx = gx - ix, fz = gz - iz;
            float cut = Terrain.mix(Terrain.mix(h[o] - want[o], h[o + 1] - want[o + 1], fx), Terrain.mix(h[o + M] - want[o + M], h[o + M + 1] - want[o + M + 1], fx), fz);
            high[i] += cut;
            damp[i] = (float) (Math.log(area[o]) / Math.log(2));
        });
        return damp;
    }

    /** Whether two neighbours only touch at a corner. */
    private static boolean away(int a, int b) {
        int d = Math.abs(a - b);
        return d != 1 && d != M;
    }

    /** Which neighbour each square drains to, with hollows filled over so that everything reaches the edge or the sea; lowest first. */
    private static void drain(float[] h, int[] order, int[] to) {
        boolean[] seen = new boolean[M * M], done = new boolean[M * M];
        Heap heap = new Heap(M * M);
        for (int z = 0; z < M; z++)
            for (int x = 0; x < M; x++) {
                int i = z * M + x;
                if (x > 0 && z > 0 && x < M - 1 && z < M - 1 && h[i] > Land.SEA - 1) continue;
                seen[i] = true;
                to[i] = i;
                heap.push(i, h[i]);
            }
        int n = 0;
        while (heap.size > 0) {
            float level = heap.keys[0];
            int i = heap.pop(), x = i % M, z = i / M;
            order[n++] = i;
            // Down the steepest way there is among those the flood has already been through
            if (to[i] != i) {
                float best = (h[i] - h[to[i]]) / (away(i, to[i]) ? 1.414f : 1);
                for (int dz = -1; dz <= 1; dz++)
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, nz = z + dz, j = nz * M + nx;
                        if ((dx | dz) == 0 || nx < 0 || nz < 0 || nx >= M || nz >= M || !done[j]) continue;
                        float down = (h[i] - h[j]) / ((dx & dz) != 0 ? 1.414f : 1);
                        if (down > best) {
                            best = down;
                            to[i] = j;
                        }
                    }
            }
            done[i] = true;
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, nz = z + dz, j = nz * M + nx;
                    if (nx < 0 || nz < 0 || nx >= M || nz >= M || seen[j]) continue;
                    seen[j] = true;
                    to[j] = i;
                    heap.push(j, Math.max(h[j], level + 1e-3f));
                }
        }
    }

    /** Ground too steep to stay lies down at the foot of itself. Mountains hold a steeper slope than hills. */
    private static void slide(float[] h, float[] hard) {
        for (int z = 1; z < M - 1; z++)
            for (int x = 1; x < M - 1; x++) {
                int i = z * M + x;
                float most = hard[i] > .7f ? 2.5f : 1.7f;
                for (int k = 0; k < 4; k++) {
                    int j = i + (k == 0 ? 1 : k == 1 ? -1 : k == 2 ? M : -M);
                    float over = h[i] - h[j] - most;
                    if (over > 0 && h[j] > Land.SEA) {
                        h[i] -= over * .2f;
                        h[j] += over * .2f;
                    }
                }
            }
    }

    /** Smallest first. */
    static final class Heap {
        float[] keys;
        int[] what;
        int size;

        Heap(int room) {
            keys = new float[room + 1];
            what = new int[room + 1];
        }

        void push(int w, float k) {
            if (size == keys.length) {
                keys = Arrays.copyOf(keys, size * 2);
                what = Arrays.copyOf(what, size * 2);
            }
            int i = size++;
            while (i > 0) {
                int p = i - 1 >> 1;
                if (keys[p] <= k) break;
                keys[i] = keys[p];
                what[i] = what[p];
                i = p;
            }
            keys[i] = k;
            what[i] = w;
        }

        int pop() {
            int out = what[0], w = what[--size];
            float k = keys[size];
            int i = 0;
            while (true) {
                int c = i * 2 + 1;
                if (c >= size) break;
                if (c + 1 < size && keys[c + 1] < keys[c]) c++;
                if (keys[c] >= k) break;
                keys[i] = keys[c];
                what[i] = what[c];
                i = c;
            }
            keys[i] = k;
            what[i] = w;
            return out;
        }
    }
}
