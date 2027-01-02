package com.hoard.engine.land;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Roads find their own way between the places they were told to pass, as people would have trodden them: round hills rather than over,
 * to the narrow part of a river, and onto an older road where there is one. Then they are dug in, never steeper than one can walk.
 */
public final class Roads {
    /** A cart road; a footpath; planks on posts; a bridge; a path worn deep between roots; a mountain way. */
    public static final byte CART = 1, FOOT = 2, PLANKS = 3, BRIDGE = 4, HOLLOW = 5, HIGH = 6;
    private static final int N = Terrain.N, M = N / 2;

    /** One road as it was laid, for whoever wants to put things beside it: x, y, z for every step. */
    public static final class Road {
        public final byte sort;
        public final double[] steps;

        Road(byte sort, double[] steps) {
            this.sort = sort;
            this.steps = steps;
        }
    }

    public static final class Bridge {
        /** Where it begins and ends, and how high one walks. */
        public final int x0, z0, x1, z1, y;
        public final byte sort;

        Bridge(int x0, int z0, int x1, int z1, int y, byte sort) {
            this.x0 = x0;
            this.z0 = z0;
            this.x1 = x1;
            this.z1 = z1;
            this.y = y;
            this.sort = sort;
        }
    }

    public final List<Road> all = new ArrayList<Road>();
    public final List<Bridge> bridges = new ArrayList<Bridge>();
    /** Where a road goes over water or a drop: the top cell of its deck, or 0. */
    public final byte[] deck = new byte[N * N];

    private final Terrain t;
    private final float[] walk = new float[N * N], near = new float[N * N];
    private final int[] which = new int[N * N];

    private Roads(Terrain t) {
        this.t = t;
        Arrays.fill(near, 1e9f);
    }

    static Roads last;

    static void lay(Terrain t) {
        Roads r = new Roads(t);
        last = r;
        // Down from the wood, past the start, to the town: the first road anybody walks
        r.road(CART, 5, .34, 594, 545, 632, 545, 641, 539, 643, 528, 642, 514, 645, 507, 653, 501, 657, 493, 662, 484, 700, 470, 742, 452, 784, 434, 800, 430);
        r.road(CART, 5, .34, 594, 545, 600, 510, 612, 474, 590, 476, 566, 492, 551, 500);
        r.road(CART, 4, .34, 800, 430, 832, 402, 850, 386);
        r.road(HOLLOW, 4, .34, 632, 548, 668, 572, 712, 572, 754, 566, 786, 524, 836, 520, 864, 520);
        r.road(HOLLOW, 3, .4, 880, 536, 890, 570, 890, 597, 902, 615, 905, 628);
        r.road(FOOT, 3, .36, 600, 575, 650, 610, 716, 652, 766, 688, 840, 690, 884, 700, 892, 668, 903, 652);
        r.road(CART, 4, .34, 585, 570, 572, 640, 566, 700, 556, 745, 540, 790);
        r.road(PLANKS, 3, .34, 540, 790, 484, 792);
        r.road(PLANKS, 3, .34, 540, 790, 566, 845, 590, 900, 562, 936);
        r.road(CART, 4, .36, 612, 474, 616, 440, 596, 396, 560, 356, 536, 306);
        r.road(HIGH, 5, .5, 536, 306, 532, 262, 520, 226, 518, 194, 540, 182, 565, 172);
        // where the giants' own stair comes out, and straight on over the flat
        r.road(HIGH, 4, .5, 553, 234, 559, 222, 562, 210, 562, 198, 563, 186, 565, 173);
        r.road(HIGH, 3, .5, 544, 320, 552, 312);
        r.road(HIGH, 3, .5, 534, 292, 500, 272, 456, 252);
        r.road(CART, 4, .34, 578, 382, 540, 380, 480, 372, 426, 330, 420, 308, 372, 340, 300, 380, 240, 420, 200, 440, 160, 490, 150, 497, 116, 516);
        r.road(FOOT, 3, .5, 116, 526, 100, 548, 72, 560);
        r.road(CART, 4, .34, 150, 497, 166, 530, 183, 562, 181, 588);
        r.road(FOOT, 3, .34, 568, 690, 520, 694, 458, 684, 400, 700, 372, 730, 402, 762);
        r.road(PLANKS, 3, .34, 402, 762, 420, 772, 456, 792, 476, 790);
        r.road(PLANKS, 3, .34, 476, 794, 464, 830, 460, 844);
        r.road(PLANKS, 3, .34, 456, 850, 420, 834, 392, 822);
        r.road(PLANKS, 3, .34, 566, 940, 594, 956);
        r.road(FOOT, 3, .34, 700, 886, 706, 830, 690, 790, 654, 790);
        r.road(FOOT, 3, .34, 640, 776, 620, 744, 570, 700);
        r.road(PLANKS, 3, .34, 604, 958, 650, 930, 688, 908);
        r.road(FOOT, 3, .36, 706, 824, 740, 780, 772, 700);
        r.road(FOOT, 3, .36, 854, 390, 884, 420, 900, 432, 892, 470, 880, 504);
        r.road(FOOT, 3, .36, 340, 356, 330, 450, 322, 540, 340, 630, 380, 700);
        r.road(HIGH, 3, .5, 440, 236, 396, 212, 340, 206, 331, 202);
        r.road(HIGH, 3, .5, 580, 172, 606, 150, 628, 110, 640, 92);
        r.road(FOOT, 3, .36, 300, 380, 262, 340, 200, 318, 140, 322);
        r.road(FOOT, 3, .36, 880, 540, 836, 600, 800, 640, 786, 676);
        // Trodden ways to what lies off the road
        r.road(FOOT, 2, .4, 826, 605, 815, 597, 806, 589);
        r.road(FOOT, 2, .4, 712, 652, 724, 648, 731, 645);
        r.road(FOOT, 2, .4, 800, 640, 790, 628, 780, 617);
        r.road(FOOT, 2, .4, 571, 644, 540, 640, 510, 635, 503, 634);
        r.decks();
    }

    private void road(byte sort, int wide, double grade, double... via) {
        List<double[]> way = new ArrayList<double[]>();
        for (int i = 0; i + 3 < via.length; i += 2) find(way, via[i], via[i + 1], via[i + 2], via[i + 3]);
        way.add(new double[]{via[via.length - 2], via[via.length - 1]});
        // Smooth, then a step at a time
        for (int k = 0; k < 5; k++)
            for (int i = 1; i + 1 < way.size(); i++) {
                double[] a = way.get(i - 1), b = way.get(i), c = way.get(i + 1);
                b[0] = (a[0] + 2 * b[0] + c[0]) / 4;
                b[1] = (a[1] + 2 * b[1] + c[1]) / 4;
            }
        List<double[]> fine = new ArrayList<double[]>();
        for (int i = 0; i + 1 < way.size(); i++) {
            double[] a = way.get(i), b = way.get(i + 1);
            int s = Math.max(1, (int) Math.ceil(Noise.far(b[0] - a[0], b[1] - a[1])));
            for (int k = 0; k < s; k++) fine.add(new double[]{a[0] + (b[0] - a[0]) * k / s, a[1] + (b[1] - a[1]) * k / s});
        }
        fine.add(way.get(way.size() - 1));
        int n = fine.size();
        double[] p = new double[n], least = new double[n], pin = new double[n];
        Arrays.fill(pin, Double.NaN);
        for (int i = 0; i < n; i++) {
            int x = (int) fine.get(i)[0], z = (int) fine.get(i)[1], c = Terrain.at(x, z), w = t.wet[c] & 255;
            double sink = sort == HOLLOW ? 2.6 * Terrain.smooth(.35, .6, Noise.value(x / 40.0, z / 40.0, 111)) * Math.min(1, Math.min(i, n - i) / 14.0) : 0;
            p[i] = t.high[c] - sink;
            least[i] = 0;
            for (int dz = -2; dz <= 2; dz += 2)
                for (int dx = -2; dx <= 2; dx += 2) {
                    int o = t.wet(x + dx, z + dz);
                    if (o > 0) least[i] = Math.max(least[i], o + (sort == PLANKS ? 1.5 : o <= 62 ? 1.6 : 2.5));
                }
            if (w > 0) p[i] = least[i];
            if (sort == PLANKS) p[i] = Math.max(Math.min(p[i], 64.5), 63.5);
            if (walk[c] > 0) pin[i] = walk[c];
        }
        if (Double.isNaN(pin[0])) pin[0] = Math.max(least[0], t.high(( int) fine.get(0)[0], (int) fine.get(0)[1]));
        if (Double.isNaN(pin[n - 1])) pin[n - 1] = Math.max(least[n - 1], t.high((int) fine.get(n - 1)[0], (int) fine.get(n - 1)[1]));
        double[] soft = p.clone();
        for (int i = 0; i < n; i++) {
            double sum = 0;
            int many = 0;
            for (int k = Math.max(0, i - 7); k <= Math.min(n - 1, i + 7); k++, many++) sum += p[k];
            soft[i] = Math.max(least[i], sum / many);
        }
        // As steep as it may be and no steeper: halfway between the lowest such line above it and the highest below
        double[] up = soft.clone(), down = soft.clone();
        for (int i = 1; i < n; i++) {
            up[i] = Math.max(up[i], up[i - 1] - grade);
            down[i] = Math.min(down[i], down[i - 1] + grade);
        }
        for (int i = n - 2; i >= 0; i--) {
            up[i] = Math.max(up[i], up[i + 1] - grade);
            down[i] = Math.min(down[i], down[i + 1] + grade);
        }
        double[] high = new double[n], low = new double[n];
        for (int i = 0; i < n; i++) {
            soft[i] = (up[i] + down[i]) / 2;
            high[i] = Double.isNaN(pin[i]) ? 1e9 : pin[i];
            low[i] = Math.max(least[i], Double.isNaN(pin[i]) ? -1e9 : pin[i]);
        }
        for (int i = 1; i < n; i++) {
            high[i] = Math.min(high[i], high[i - 1] + grade);
            low[i] = Math.max(low[i], low[i - 1] - grade);
        }
        for (int i = n - 2; i >= 0; i--) {
            high[i] = Math.min(high[i], high[i + 1] + grade);
            low[i] = Math.max(low[i], low[i + 1] - grade);
        }
        double[] steps = new double[n * 3];
        for (int i = 0; i < n; i++) {
            soft[i] = Math.max(low[i], Math.min(Math.max(high[i], low[i]), soft[i]));
            steps[i * 3] = fine.get(i)[0];
            steps[i * 3 + 1] = soft[i];
            steps[i * 3 + 2] = fine.get(i)[1];
        }
        all.add(new Road(sort, steps));
        dig(sort, wide / 2.0, steps);
    }

    /** Presses a road into the ground, and the ground on both sides towards it. */
    private void dig(byte sort, double half, double[] s) {
        int far = 14, n = s.length / 3;
        int x0 = N, z0 = N, x1 = 0, z1 = 0;
        for (int i = 0; i < n; i++) {
            int cx = (int) s[i * 3], cz = (int) s[i * 3 + 2], ax = Math.max(0, cx - far), az = Math.max(0, cz - far), bx = Math.min(N - 1, cx + far), bz = Math.min(N - 1, cz + far);
            x0 = Math.min(x0, ax);
            z0 = Math.min(z0, az);
            x1 = Math.max(x1, bx);
            z1 = Math.max(z1, bz);
            for (int z = az; z <= bz; z++)
                for (int x = ax; x <= bx; x++) {
                    int c = Terrain.at(x, z);
                    float ex = (float) (x + .5 - s[i * 3]), ez = (float) (z + .5 - s[i * 3 + 2]), d = ex * ex + ez * ez;
                    if (near[c] <= d) continue;
                    near[c] = d;
                    which[c] = i;
                }
        }
        for (int c = Terrain.at(x0, z0); c <= Terrain.at(x1, z1); c++) {
            if (near[c] > 1e8f) continue;
            float away = (float) Math.sqrt(near[c]);
            near[c] = 1e9f;
            int x = c % N, z = c / N, i = which[c];
            double edge = sort == PLANKS || sort == BRIDGE ? 0 : (Noise.value(x / 5.0, z / 5.0, 112) - .5) * 1.6, d = away - half - edge;
            float y = (float) s[i * 3 + 1], h = t.high[c];
            boolean water = t.wet[c] != 0;
            if (d < 0) {
                if (walk[c] == 0 || walk[c] > y) walk[c] = y;
                if (road(c) == 0) t.road[c] = sort;
                float flat = (float) Math.floor(walk[c]) + .5f;
                if (water || sort == PLANKS && h < flat - .6f) {
                    deck[c] = (byte) (int) flat;
                    if (t.road[c] != PLANKS) t.road[c] = BRIDGE;
                } else if (deck[c] == 0) t.high[c] = flat;
            } else if (!water && road(c) == 0 && sort != PLANKS) {
                float off = h - y;
                double reach = Math.max(2, Math.min(far - half - 1, Math.abs(off) * (off > 0 ? sort == HOLLOW ? .55 : 1 : 1.5)));
                if (d < reach) t.high[c] = Terrain.mix(y, h, Terrain.smooth(-.6, reach, d));
            }
        }
    }

    private int road(int c) {
        return t.road[c];
    }

    /** Groups what has a deck into bridges. */
    private void decks() {
        boolean[] seen = new boolean[N * N];
        for (int c = 0; c < N * N; c++) {
            if (seen[c] || t.road[c] != BRIDGE) continue;
            int[] q = new int[4000];
            int head = 0, tail = 0, x0 = N, z0 = N, x1 = 0, z1 = 0, y = 0;
            q[tail++] = c;
            seen[c] = true;
            while (head < tail) {
                int a = q[head++], x = a % N, z = a / N;
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                z0 = Math.min(z0, z);
                z1 = Math.max(z1, z);
                y = Math.max(y, deck[a] & 255);
                for (int k = 0; k < 4 && tail < q.length; k++) {
                    int b = a + (k == 0 ? 1 : k == 1 ? -1 : k == 2 ? N : -N);
                    if (b < 0 || b >= N * N || seen[b] || t.road[b] != BRIDGE) continue;
                    seen[b] = true;
                    q[tail++] = b;
                }
            }
            bridges.add(new Bridge(x0, z0, x1, z1, y + 1, BRIDGE));
        }
    }

    /** The easiest way from one place to another. Adds every step but the last. */
    private void find(List<double[]> out, double x0, double z0, double x1, double z1) {
        int from = (int) z0 / 2 * M + (int) x0 / 2, to = (int) z1 / 2 * M + (int) x1 / 2;
        float[] cost = new float[M * M];
        int[] back = new int[M * M];
        Arrays.fill(cost, 1e9f);
        Erosion.Heap heap = new Erosion.Heap(1 << 14);
        cost[from] = 0;
        back[from] = from;
        heap.push(from, 0);
        int tx = to % M, tz = to / M;
        while (heap.size > 0) {
            int a = heap.pop();
            if (a == to) break;
            int x = a % M, z = a / M;
            float base = cost[a], h = t.high[Terrain.at(x * 2, z * 2)];
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, nz = z + dz;
                    if ((dx | dz) == 0 || nx < 1 || nz < 1 || nx >= M - 1 || nz >= M - 1) continue;
                    int b = nz * M + nx, c = Terrain.at(nx * 2, nz * 2);
                    float run = (dx & dz) != 0 ? 1.414f : 1, rise = Math.abs(t.high[c] - h) / (2 * run);
                    float price = run * (1 + 9 * rise * rise + .5f * Noise.value(nx / 7.0, nz / 7.0, 113) + (t.wet[c] != 0 ? 7 : 0));
                    if (t.road[c] != 0) price *= .5f;
                    if (base + price < cost[b] - 1e-4f) {
                        cost[b] = base + price;
                        back[b] = a;
                        heap.push(b, cost[b] + .5f * (float) Noise.far(nx - tx, nz - tz));
                    }
                }
        }
        List<double[]> way = new ArrayList<double[]>();
        for (int a = back[to]; a != from; a = back[a]) way.add(new double[]{a % M * 2 + 1, a / M * 2 + 1});
        java.util.Collections.reverse(way);
        out.add(new double[]{x0, z0});
        out.addAll(way);
    }
}
