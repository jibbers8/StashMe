package com.hoard.engine.land;

import java.util.Arrays;

/**
 * The lake, the rivers and the sea. Every stretch of a river is level, and drops to the next over a sill, with a gorge below the drop that
 * the fall has cut on its way back up; so water is only ever level or falling, and always has a bed and banks.
 */
final class Water {
    private static final int N = Terrain.N;

    private Water() {
    }

    /** x, z, how far across. Together they make Mirrormere, which holds the castle's rock in its arms. */
    private static final double[][] MERE = {{448, 548, 74}, {418, 505, 58}, {452, 452, 44}, {498, 436, 30}, {528, 428, 20}, {552, 414, 13}, {498, 582, 46}, {530, 572, 18}, {452, 610, 24}, {395, 560, 40}};

    /** Below nothing in the water, blocks to the shore otherwise. */
    static double mere(int x, int z) {
        double wx = x + (Noise.layers(x / 32.0, z / 32.0, 3, 91) - .5) * 26, wz = z + (Noise.layers(x / 32.0, z / 32.0, 3, 92) - .5) * 26, d = 1e9;
        for (double[] c : MERE) {
            double e = Noise.far(wx - c[0], wz - c[1]) - c[2], h = Math.max(12 - Math.abs(d - e), 0) / 12;
            d = Math.min(d, e) - h * h * 3;
        }
        return d;
    }

    /** x, z along it; then how wide it is at each end, how deep, and the biggest drop it makes. */
    private static final class River {
        final double[] line;
        final double from, to, deep;
        final int drop, start, end;

        /** @param start the level it leaves something at, or 0 to begin as a spring @param end the level of what it runs into */
        River(double from, double to, double deep, int drop, int start, int end, double... line) {
            this.line = line;
            this.from = from;
            this.to = to;
            this.deep = deep;
            this.drop = drop;
            this.start = start;
            this.end = end;
        }
    }

    private static final River[] RIVERS = {
            // out of the mere, over the falls, to the marsh and through it to the sea
            new River(9, 9, 3, 11, 76, 62, 452, 618, 455, 645, 462, 672, 454, 698, 440, 720, 436, 742, 452, 765, 470, 790, 452, 815, 430, 845, 442, 880, 425, 920, 410, 960, 430, 1000, 425, 1060),
            // the brook from the mountains into the north arm
            new River(3, 5, 1.6, 4, 0, 76, 604, 262, 598, 300, 584, 330, 594, 362, 584, 392, 572, 408, 552, 414, 540, 420),
            // through the Rustwood, past the mill
            new River(3, 6, 1.8, 4, 0, 62, 968, 392, 936, 410, 918, 470, 850, 462, 838, 505, 822, 548, 846, 580, 822, 622, 806, 660, 797, 694, 780, 722, 742, 744, 716, 776, 730, 820, 742, 868, 738, 920, 720, 960, 726, 1060),
            // out from under Old Sorrow's bowl, far enough off that nobody is thrown into it from there
            new River(3, 5, 1.4, 3, 72, 62, 889, 687, 885, 695, 872, 712, 878, 745, 856, 775, 832, 800, 812, 838, 780, 856, 745, 880),
            // from the western hills to the bay
            new River(3, 5, 1.4, 3, 0, 62, 288, 236, 262, 262, 250, 296, 214, 312, 170, 318, 130, 326, 90, 330),
    };

    static void fill(final Terrain t) {
        Terrain.each((x, z, i) -> {
            double d = Math.abs(x - 455) > 160 || Math.abs(z - 520) > 170 ? 99 : mere(x, z);
            if (d > 26) return;
            double rock = Math.abs(x - 500) > 90 || Math.abs(z - 500) > 90 ? 99 : Shape.rockAt(x, z);
            float h = t.high[i];
            if (d < 0) {
                float bed = (float) (76.4 + Math.max(-13, d * .42) + 2.4 * (Noise.layers(x / 14.0, z / 14.0, 2, 93) - .5));
                // The castle's rock goes straight down into it
                if (rock < 9) bed = Math.max(bed, h > 90 ? h : (float) (h - Math.max(0, rock - 1) * 2.2));
                h = Math.min(h, bed);
            } else if (rock > 8) {
                float bank = (float) (76.7 + d * .2 + Math.max(0, d - 6) * .5);
                h = Terrain.mix(Math.max(77.1f, Math.min(h, bank)), h, Terrain.smooth(4, 26, d));
            }
            t.high[i] = h;
            if (d < 1.5 && h < 76) t.wet[i] = 76;
        });
        float[] near = new float[N * N];
        int[] which = new int[N * N];
        for (River r : RIVERS) cut(t, r, near, which);
        falls(t);
        Terrain.each((x, z, i) -> {
            if (t.wet[i] == 0 && t.high[i] < 62) t.wet[i] = 62;
        });
    }

    /** A smooth line through points with small bends of its own: x, z, x, z, a block or less apart. */
    static double[] wind(double[] p, double bend, int seed) {
        int n = p.length / 2, m = 0;
        double[] out = new double[4096 * 4];
        for (int i = 0; i + 1 < n; i++) {
            int a = Math.max(0, i - 1), b = i, c = i + 1, d = Math.min(n - 1, i + 2);
            int steps = (int) Math.ceil(Noise.far(p[c * 2] - p[b * 2], p[c * 2 + 1] - p[b * 2 + 1]) * 1.5);
            for (int k = 0; k < steps; k++) {
                double f = k / (double) steps;
                double[] q = new double[2];
                for (int j = 0; j < 2; j++) {
                    double A = p[a * 2 + j], B = p[b * 2 + j], C = p[c * 2 + j], D = p[d * 2 + j];
                    q[j] = B + .5 * f * (C - A + f * (2 * A - 5 * B + 4 * C - D + f * (3 * (B - C) + D - A)));
                }
                double ends = Math.min(1, Math.min(m / 2, 40) / 40.0);
                out[m++] = q[0] + ends * bend * (Noise.layers(q[0] / 17, q[1] / 17, 2, seed) - .5) * 2;
                out[m++] = q[1] + ends * bend * (Noise.layers(q[0] / 17, q[1] / 17, 2, seed + 1) - .5) * 2;
            }
        }
        return Arrays.copyOf(out, m);
    }

    private static void cut(Terrain t, River r, float[] near, int[] which) {
        double[] p = wind(r.line, 7, 95);
        int n = p.length / 2;
        int[] level = new int[n];
        // What the ground would let it be, never going up
        float low = r.start > 0 ? r.start : 1e9f;
        int last = n;
        for (int i = 0; i < n; i++) {
            int x = (int) p[i * 2], z = (int) p[i * 2 + 1];
            float g = 1e9f;
            for (int dz = -3; dz <= 3; dz += 3) for (int dx = -3; dx <= 3; dx += 3) g = Math.min(g, t.high(x + dx, z + dz));
            low = Math.max(r.end, Math.min(low, g - 1.2f));
            level[i] = (int) low;
            if (i > 20 && last == n && Terrain.in(x, z) && r.end == 76 && (t.wet[Terrain.at(x, z)] & 255) == 76) last = i;
        }
        // Gather the small drops into fewer, bigger ones, by letting each stretch lie as low as its lower end
        for (int i = n - 2, base = level[n - 1], most; i >= 0; i--) {
            most = 1 + (int) (Noise.at((int) p[i * 2] / 40, 97, (int) p[i * 2 + 1] / 40) * r.drop);
            if (level[i] - base < most) level[i] = base;
            else base = level[i];
        }
        // How near below a big fall each part is: 1 at its foot, 0 when it is some way behind
        float[] foot = new float[n];
        for (int i = 1, since = 999; i < n; i++) {
            since = level[i - 1] - level[i] >= 5 && level[i - 1] < 1000 ? 0 : since + 1;
            foot[i] = Math.max(0, 1 - since / 75f);
        }
        int far = 26;
        Arrays.fill(near, 1e9f);
        for (int i = 0; i < n; i++) {
            int cx = (int) p[i * 2], cz = (int) p[i * 2 + 1];
            for (int z = Math.max(0, cz - far); z <= Math.min(N - 1, cz + far); z++)
                for (int x = Math.max(0, cx - far); x <= Math.min(N - 1, cx + far); x++) {
                    if ((x - cx) * (x - cx) + (z - cz) * (z - cz) > near[Terrain.at(x, z)] * near[Terrain.at(x, z)] + 60) continue;
                    int c = Terrain.at(x, z);
                    float d = (float) Noise.far(x + .5 - p[i * 2], z + .5 - p[i * 2 + 1]);
                    if (d < near[c]) {
                        near[c] = d;
                        which[c] = i;
                    }
                }
        }
        for (int z = 0; z < N; z++)
            for (int x = 0; x < N; x++) {
                int c = Terrain.at(x, z), i = which[c];
                if (near[c] > far) continue;
                double wide = Terrain.mix((float) r.from, (float) r.to, i / (float) n) / 2 * (.8 + .5 * Noise.value(x / 13.0, z / 13.0, 98)) + 4.5 * Terrain.smooth(.78, .95, foot[i]), d = near[c] - wide;
                if (r.start == 0) wide *= Math.min(1, .4 + i / 60.0);
                int l = level[i], here = t.wet[c] & 255;
                if (here == 76) continue;
                if (d < 0) {
                    float bed = (float) (l - .4 - Math.min(r.deep + 2 * foot[i], -d * 1.1 + .3) - Noise.value(x / 4.0, z / 4.0, 99) * .8);
                    t.high[c] = Math.min(t.high[c], bed);
                    if (t.high[c] >= l) t.high[c] = l - .5f;
                    t.wet[c] = (byte) l;
                    int ahead = Math.min(n - 1, i + 4), behind = Math.max(0, i - 4);
                    double fx = p[ahead * 2] - p[behind * 2], fz = p[ahead * 2 + 1] - p[behind * 2 + 1], fl = Math.max(.01, Noise.far(fx, fz));
                    int fall = level[Math.max(0, i - 24)] - level[Math.min(n - 1, i + 24)];
                    double fast = (l <= 62 ? 10 : 22 + Math.min(60, fall * 14)) * (.55 + .45 * Math.min(1, -d));
                    t.flow[c * 2] = (byte) Math.round(fx / fl * fast);
                    t.flow[c * 2 + 1] = (byte) Math.round(fz / fl * fast);
                } else if (here == 0) {
                    float rough = .8f + 2.2f * Noise.value(x / 16.0, z / 16.0, 100);
                    // Under a fall the walls are sheer, with a strand of stones along one side
                    double strand = 1.5 + foot[i] * (x > p[i * 2] ? 4.5 * Noise.value(x / 9.0, z / 9.0, 102) + 1.5 : 0);
                    rough += 5 * foot[i];
                    float bank = (float) (l + 1.2 + Math.max(0, d - strand) * rough);
                    if (l <= 62) bank = Math.max(bank, 60 + (float) d);
                    if (l > 62 || t.high[c] > 63) t.high[c] = Math.min(t.high[c], bank);
                    if (d < 2.2 && l > 62) t.high[c] = Math.max(t.high[c], l + .3f + .7f * Noise.value(x / 5.0, z / 5.0, 101));
                }
            }
    }

    /**
     * What makes a fall out of a drop: a lip worn unevenly, so that neighbouring strands leave it at other heights and farther out; ledges on the
     * way down that stand out and split it; buttresses of dry rock between the arms; a deep pool with boulders in it; and wet dark stone all round.
     */
    private static void falls(Terrain t) {
        boolean[] lip = new boolean[N * N];
        Terrain.each((x, z, i) -> {
            int w = t.wet[i] & 255;
            if (w == 0) return;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) lip[i] |= t.wet(x + dx, z + dz) > 0 && t.wet(x + dx, z + dz) <= w - 5;
        });
        for (int i = 0; i < N * N; i++) {
            if (!lip[i]) continue;
            // Every part of this lip, across gaps of a block or two
            java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<Integer>();
            java.util.ArrayList<Integer> all = new java.util.ArrayList<Integer>();
            todo.add(i);
            lip[i] = false;
            while (!todo.isEmpty()) {
                int c = todo.poll(), x = c % N, z = c / N;
                all.add(c);
                for (int dz = -3; dz <= 3; dz++)
                    for (int dx = -3; dx <= 3; dx++) {
                        if (!Terrain.in(x + dx, z + dz) || !lip[Terrain.at(x + dx, z + dz)]) continue;
                        lip[Terrain.at(x + dx, z + dz)] = false;
                        todo.add(Terrain.at(x + dx, z + dz));
                    }
            }
            fall(t, all);
        }
    }

    private static void fall(Terrain t, java.util.List<Integer> lip) {
        int x0 = N, z0 = N, x1 = 0, z1 = 0, top = 0, seed = lip.get(0);
        double mx = 0, mz = 0;
        for (int c : lip) {
            int x = c % N, z = c / N;
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            z0 = Math.min(z0, z);
            z1 = Math.max(z1, z);
            top = Math.max(top, t.wet[c] & 255);
            mx += x / (double) lip.size();
            mz += z / (double) lip.size();
        }
        x0 = Math.max(1, x0 - 13);
        z0 = Math.max(1, z0 - 13);
        x1 = Math.min(N - 2, x1 + 13);
        z1 = Math.min(N - 2, z1 + 13);
        // Which way it falls: towards the low water
        double ox = 0, oz = 0;
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) {
                int w = t.wet(x, z);
                if (w == 0 || w > top - 5 || Noise.far(x - mx, z - mz) > 9) continue;
                ox += x - mx;
                oz += z - mz;
            }
        double l = Math.max(.01, Noise.far(ox, oz));
        ox /= l;
        oz /= l;
        int wide = x1 - x0 + 1;
        int[] wet = new int[wide * (z1 - z0 + 1)];
        float[] high = new float[wet.length];
        java.util.Arrays.fill(wet, -1);
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) {
                int c = Terrain.at(x, z), w = t.wet[c] & 255, k = (z - z0) * wide + x - x0;
                double s = 99;
                for (int o : lip) s = Math.min(s, Noise.far(x - o % N, z - o / N));
                if (s < 3.7) t.spray[c] = 1;
                if (w == 0) continue;
                // Across the fall
                double u = (x - mx) * -oz + (z - mz) * ox;
                int strand = (int) Math.floor(u);
                boolean dry = Noise.value(u / 2.1, seed * .37, 103) < .39;
                int notch = (int) (3 * Noise.at(strand / 2, seed, 105) * Noise.at(strand, seed, 106) * 1.5), out = (int) (2.99 * Noise.value(u / 1.7, seed * .37, 107));
                if (s == 0) {
                    if (dry) {
                        wet[k] = 0;
                        high[k] = top + .5f + 1.9f * Noise.at(x, 104, z);
                    } else {
                        wet[k] = w - Math.min(2, notch);
                        high[k] = Math.min(t.high[c], wet[k] - 1.4f);
                    }
                    continue;
                }
                if (w > top - 5) continue;
                int drop = top - w;
                if (dry && s < 1.5 + out * .5) {
                    wet[k] = 0;
                    high[k] = top - .5f - (float) s * (1 + 2 * Noise.at(x, 108, z));
                    continue;
                }
                if (s <= out) {
                    wet[k] = top - Math.min(2, notch) - (Noise.at(strand, seed, 109) > .6 ? 1 : 0);
                    high[k] = wet[k] - 1.4f;
                    continue;
                }
                double edge = out;
                for (int ledge = 0; ledge < (drop >= 9 ? 2 : 1); ledge++) {
                    double here = Noise.value(u / 2.9, seed * .37 + ledge * 9, 110);
                    if (here < .48) continue;
                    edge += 1 + 1.6 * Noise.value(u / 1.6, seed * .37 + ledge * 9, 111);
                    if (s > edge) continue;
                    int y = w + (int) Math.round(drop * (drop < 9 ? .5 : ledge == 0 ? .64 : .3) + 5 * (Noise.at((int) Math.floor(u / 3), seed, 112 + ledge) - .5));
                    wet[k] = Math.max(w + 1, y);
                    high[k] = wet[k] - 1.4f;
                    // A tooth of rock on the edge of it
                    if (s > edge - 1.2 && Noise.at(x, 114, z) > .74) {
                        wet[k] = 0;
                        high[k] = y + .5f + Noise.at(x, 115, z);
                    }
                    break;
                }
                if (wet[k] >= 0) continue;
                if (s < edge + 7) {
                    wet[k] = w;
                    high[k] = Math.min(t.high[c], w - 2.6f);
                }
                // Boulders that came down with it, some of them breaking the surface
                if (s > edge + 2 && s < 12 && Noise.value(x / 2.3, z / 2.3, 116) > .74) {
                    wet[k] = 0;
                    high[k] = w + .4f + 1.2f * Noise.at(x, 117, z);
                }
            }
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++) {
                int c = Terrain.at(x, z), k = (z - z0) * wide + x - x0;
                if (wet[k] < 0) continue;
                boolean moved = wet[k] != (t.wet[c] & 255);
                t.wet[c] = (byte) wet[k];
                t.high[c] = high[k];
                if (!moved) continue;
                for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) if (Terrain.in(x + dx, z + dz)) t.spray[Terrain.at(x + dx, z + dz)] = 1;
                t.flow[c * 2] = (byte) (wet[k] == 0 ? 0 : ox * 100);
                t.flow[c * 2 + 1] = (byte) (wet[k] == 0 ? 0 : oz * 100);
            }
    }

    /** Whatever has been done to the ground since, no water stands higher than what is beside it, unless it is falling. */
    static void settle(Terrain t) {
        for (int z = 0; z < N; z++)
            for (int x = 0; x < N; x++) {
                int c = Terrain.at(x, z), l = t.wet[c] & 255;
                if (l == 0) continue;
                if (t.high[c] >= l) t.high[c] = l - .5f;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
                    if (!Terrain.in(nx, nz)) continue;
                    int o = Terrain.at(nx, nz);
                    if (t.wet[o] == 0 && t.high[o] < l) t.high[o] = l + .2f;
                }
            }
    }
}
