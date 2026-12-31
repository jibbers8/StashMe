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
            // out of Old Sorrow's bowl
            new River(3, 5, 1.4, 3, 73, 62, 898, 662, 888, 690, 872, 712, 878, 745, 856, 775, 832, 800, 812, 838, 780, 856, 745, 880),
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
        lip(t);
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

    /** Rocks standing in the lip of the falls out of the lake, so that they come down in several strands. */
    private static void lip(Terrain t) {
        for (int z = 600; z < 660; z++)
            for (int x = 420; x < 500; x++) {
                int c = Terrain.at(x, z);
                if ((t.wet[c] & 255) != 76) continue;
                boolean edge = false;
                for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) edge |= (t.wet(x + dx, z + dz) & 255) > 0 && t.wet(x + dx, z + dz) < 75;
                if (!edge || Noise.value(x / 2.6, z / 4.5, 103) < .7) continue;
                t.high[c] = 76.5f + 2 * Noise.at(x, 104, z);
                t.wet[c] = 0;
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
