package com.hoard.engine.land;

/** Raises the ground: hills where they were wanted, mountains along drawn ridges, the coast, the castle's rock, and level places for whatever is to be built. */
final class Shape {
    private static final int N = Terrain.N;

    private Shape() {
    }

    /** What the lie of the land is like in general: x, z, height. Everything between is drawn smoothly through these. */
    private static final int[] HILLS = {
            // the vale and the slope down from the start
            590, 545, 80, 560, 600, 79, 632, 548, 83, 618, 505, 86, 645, 500, 92, 660, 480, 98, 620, 430, 93, 700, 470, 108, 722, 446, 115, 700, 500, 107, 712, 530, 103, 676, 560, 92, 655, 610, 87,
            // north of the lake, up to the mountains' feet
            600, 380, 86, 650, 370, 98, 700, 390, 110, 545, 372, 83, 540, 332, 91, 480, 362, 86, 420, 385, 82, 420, 300, 97, 760, 345, 118, 350, 380, 87,
            // the Rustwood
            760, 480, 101, 800, 430, 99, 850, 380, 119, 880, 440, 106, 900, 440, 109, 880, 520, 97, 790, 520, 95, 760, 560, 93, 820, 600, 92, 890, 595, 95, 860, 650, 94, 950, 640, 100, 905, 690, 96,
            955, 540, 113, 780, 690, 84, 840, 730, 90, 720, 660, 89, 730, 760, 76, 900, 770, 94, 980, 770, 112, 1000, 500, 132, 1015, 650, 128, 1015, 820, 118, 985, 380, 136, 820, 820, 78, 680, 730, 79,
            // the downs in the south-east
            860, 900, 86, 940, 950, 96, 1015, 960, 108, 790, 880, 68, 800, 1000, 66, 880, 1010, 84,
            // the Sallows
            300, 790, 65, 380, 820, 65, 420, 760, 63, 520, 905, 63, 640, 790, 65, 700, 900, 65, 560, 940, 64, 600, 960, 64, 460, 850, 64, 480, 790, 64, 340, 940, 61, 450, 1000, 59, 600, 1015, 58, 730, 1000, 61, 620, 860, 62, 420, 900, 61,
            // between town and marsh
            570, 655, 79, 600, 705, 74, 540, 712, 73, 505, 665, 81, 420, 665, 82, 340, 650, 87, 345, 730, 76, 260, 720, 86, 640, 730, 73, 455, 735, 66,
            // west of the lake and the Westering
            335, 540, 84, 330, 450, 86, 280, 570, 95, 245, 480, 92, 190, 430, 94, 150, 500, 95, 105, 520, 95, 130, 600, 93, 185, 640, 102, 210, 560, 104, 175, 730, 90, 210, 800, 72,
            150, 390, 82, 120, 330, 72, 185, 318, 74, 260, 330, 80, 190, 250, 84, 240, 190, 96, 230, 90, 100, 230, 10, 100,
            // under the mountains
            440, 250, 136, 530, 300, 97, 530, 250, 120, 520, 190, 146, 560, 170, 162, 565, 125, 166, 330, 200, 152, 330, 260, 116, 640, 90, 176, 700, 240, 136, 640, 270, 124, 800, 250, 134, 900, 260, 146,
            300, 90, 128, 400, 140, 166, 480, 90, 172, 720, 100, 172, 860, 90, 156, 1010, 180, 158, 1010, 20, 158, 700, 5, 170, 500, 5, 166, 330, 5, 130, 800, 330, 122, 900, 340, 128, 600, 200, 160, 480, 200, 158,
    };

    /** Crests of the mountains: x, z, height, along each. */
    private static final double[][] RIDGES = {
            {255, 170, 118, 300, 178, 150, 330, 200, 168, 352, 158, 192, 380, 118, 206, 430, 88, 214, 480, 60, 226, 530, 44, 236, 600, 48, 244, 640, 86, 214, 690, 96, 232, 742, 128, 220, 800, 150, 196, 870, 160, 186, 940, 210, 172, 1023, 240, 170},
            {430, 88, 214, 452, 150, 196, 478, 196, 178, 492, 246, 152, 500, 290, 124},
            {640, 86, 214, 634, 140, 200, 620, 190, 188, 600, 236, 164, 560, 262, 138, 556, 300, 112},
            {690, 96, 232, 706, 170, 192, 690, 230, 166, 664, 290, 134},
            {380, 118, 206, 392, 176, 182, 396, 232, 158, 384, 290, 118},
            {800, 150, 196, 806, 220, 164, 790, 290, 138},
            {530, 44, 236, 540, 0, 226}, {742, 128, 220, 770, 60, 206, 800, 0, 196}, {870, 160, 186, 900, 80, 184, 930, 0, 180}, {380, 118, 206, 350, 60, 180, 330, 0, 160}, {940, 210, 172, 960, 300, 150, 990, 380, 140},
    };

    /** The edge of the sea, north to south. Land is to its east. */
    private static final double[] COAST = {214, -40, 206, 60, 186, 150, 150, 230, 112, 300, 104, 352, 118, 400, 92, 450, 76, 508, 84, 536, 52, 552, 56, 584, 92, 600, 104, 660, 132, 730, 176, 782, 232, 830, 262, 900, 250, 980, 240, 1070};

    static double rockAt(int x, int z) {
        double a = Math.atan2(z - 500, x - 500);
        double d = Math.hypot(x - 500, (z - 500) * 1.04);
        double buttress = Math.abs(Noise.value(a * 5 + 40, 3.3, 611) * 2 - 1) * 5 + (Noise.value(x / 7.0, z / 7.0, 612) - .5) * 3;
        return d - 45 - buttress;
    }

    /** What sort of country each part is, with ragged edges. */
    static void kinds(final Terrain t) {
        Terrain.each((x, z, i) -> {
            double wx = x + (Noise.layers(x / 70.0, z / 70.0, 3, 21) - .5) * 70, wz = z + (Noise.layers(x / 70.0, z / 70.0, 3, 22) - .5) * 70;
            byte k = Terrain.VALE;
            if (wx < 236 + Terrain.smooth(560, 760, wz) * 40 && wz > 250) k = Terrain.WESTERING;
            if (wx > 690 - Terrain.smooth(480, 640, wz) * 14 && wz > 330) k = Terrain.RUSTWOOD;
            if (wz > 736 + Terrain.smooth(690, 860, wx) * 90 - Terrain.smooth(380, 460, wx) * Terrain.smooth(560, 470, wx) * 16 && wx > 262) k = Terrain.SALLOWS;
            if (wx > 790 && wz > 842) k = Terrain.DOWNS;
            if (wz < 322 + Terrain.smooth(640, 760, wx) * 6 - Terrain.smooth(330, 240, wx) * 90) k = Terrain.COLD;
            t.kind[i] = k;
        });
    }

    static void raise(final Terrain t) {
        final float[] base = through(HILLS);
        Terrain.each((x, z, i) -> {
            double bx = x + (Noise.layers(x / 60.0, z / 60.0, 3, 31) - .5) * 34, bz = z + (Noise.layers(x / 60.0, z / 60.0, 3, 32) - .5) * 34;
            float h = pick(base, bx, bz);
            float cold = Terrain.smooth(345, 270, bz) * Terrain.smooth(200, 290, bx);
            float marsh = Terrain.smooth(720, 770, bz) * Terrain.smooth(250, 300, bx) * (1 - Terrain.smooth(740, 830, bx - Math.max(0, bz - 850)));
            float rough = (1 - marsh) * (.45f + .55f * cold);
            h += rough * 22 * (Noise.layers(x / 90.0, z / 90.0, 5, 41) - .5f);
            h += (1 - marsh) * 5 * (Noise.layers(x / 24.0, z / 24.0, 3, 42) - .5f);
            // Mountains: the ground falls away from each crest, faster near the top
            if (cold > 0) {
                float m = 0;
                for (double[] r : RIDGES) m = Math.max(m, crest(r, bx, bz));
                m *= 1 + .16f * (Noise.ridges(x / 46.0, z / 46.0, 4, 43) - .45f);
                h = Terrain.mix(h, soft(h, m, 10), cold);
            }
            // Barely above water, in hummocks, with black pools between
            if (marsh > 0) h = Terrain.mix(h, h + 5.5f * (Noise.layers(x / 34.0, z / 34.0, 4, 44) - .5f), marsh);
            t.high[i] = h;
        });
        // The coast goes on before the wearing down, so that streams find the sea
        Terrain.each((x, z, i) -> {
            double c = coast(x, z);
            if (c > 70) return;
            float land = t.high[i];
            float beach = Math.max(Terrain.smooth(285, 312, z) * Terrain.smooth(378, 350, z), Math.max(Terrain.smooth(534, 545, z) * Terrain.smooth(598, 588, z) * Terrain.smooth(100, 88, x), Terrain.smooth(770, 820, z)));
            float floor = (float) (54 + c * .22 + 4 * (Noise.layers(x / 20.0, z / 20.0, 3, 52) - .5));
            float cliff = Terrain.mix(floor, land, Terrain.smooth(-1.5, 3.5, c));
            float sand = (float) Math.min(land, c > 0 ? 62.4 + c * .13 + Math.max(0, c - 14) * .3 : 62.4 + c * .22);
            t.high[i] = Math.max(38, Terrain.mix(cliff, sand, beach));
        });
    }

    /** Blocks inland, less than nothing out at sea. */
    static double coast(int x, int z) {
        double wx = x + (Noise.layers(x / 38.0, z / 38.0, 4, 61) - .5) * 40, wz = z + (Noise.layers(x / 38.0, z / 38.0, 4, 62) - .5) * 40;
        // The lighthouse head and the last beach are where they were drawn
        double keep = Terrain.smooth(70, 44, Math.hypot(x - 90, z - 545));
        wx += (x - wx) * keep * .8;
        wz += (z - wz) * keep * .8;
        double d = Terrain.line(wx, wz, COAST)[0];
        return wx > shoreAt(wz) ? d : -d;
    }

    private static double shoreAt(double z) {
        for (int i = 0; i + 3 < COAST.length; i += 2)
            if (z <= COAST[i + 3] || i + 5 >= COAST.length) return COAST[i] + (COAST[i + 2] - COAST[i]) * Math.max(0, Math.min(1, (z - COAST[i + 1]) / (COAST[i + 3] - COAST[i + 1])));
        return 0;
    }

    private static float crest(double[] r, double x, double z) {
        float best = 0;
        for (int i = 0; i + 5 < r.length; i += 3) {
            double ax = r[i], az = r[i + 1], bx = r[i + 3] - ax, bz = r[i + 4] - az, k = Math.max(0, Math.min(1, ((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz)));
            double d = Math.min(110, Math.hypot(x - ax - k * bx, z - az - k * bz)), top = r[i + 2] + (r[i + 5] - r[i + 2]) * k;
            best = Math.max(best, (float) (top - 1.25 * d + .0052 * d * d));
        }
        return best;
    }

    private static float soft(float a, float b, float k) {
        float h = Math.max(k - Math.abs(a - b), 0) / k;
        return Math.max(a, b) + h * h * k * .25f;
    }

    /** Beds of harder rock stand out as steps on steep ground, and the castle's rock is put in, which nothing has worn. */
    static void harden(final Terrain t) {
        final float[] h = t.high.clone();
        Terrain.each((x, z, i) -> {
            float a = h[Terrain.at(Math.min(N - 1, x + 3), z)] - h[Terrain.at(Math.max(0, x - 3), z)], b = h[Terrain.at(x, Math.min(N - 1, z + 3))] - h[Terrain.at(x, Math.max(0, z - 3))];
            float slope = (float) Math.hypot(a, b) / 6, v = h[i];
            float cold = Terrain.smooth(330, 270, z);
            float much = Terrain.smooth(.45, 1.1, slope) * (.35f + .5f * cold) * Terrain.smooth(.3, .6, Noise.value(x / 55.0, z / 55.0, 71));
            if (much > 0) {
                double thick = 9, w = v / thick + (Noise.value(x / 80.0, z / 80.0, 72) - .5) * 1.4, f = w - Math.floor(w);
                v = Terrain.mix(v, (float) (v + (Terrain.smooth(.62, .95, f) - f) * thick), much);
            }
            t.high[i] = v;
        });
        Terrain.each((x, z, i) -> {
            if (Math.abs(x - 520) > 130 || Math.abs(z - 500) > 90) return;
            double d = rockAt(x, z);
            // Sheer over the water, with a broken foot; on the east a long shoulder comes up from the town
            float top = 111.4f, sheer = (float) (d < 0 ? top : d < 4 ? top - d * d * 1.6 : top - 26 - (d - 4) * 5);
            double[] spur = Terrain.line(x, z, 540, 500, 566, 492, 592, 476, 612, 462);
            float along = (float) (spur[1] / 3), shoulder = 111.4f - 21 * along - (float) Math.pow(Math.max(0, spur[0] - 5 - 5 * along), 1.25) * .95f;
            float v = Math.max(t.high[i], Math.max(sheer, shoulder + 2 * (Noise.value(x / 9.0, z / 9.0, 73) - .5f)));
            t.high[i] = d < -2 ? top : v;
        });
    }

    /** x, z, how far it is level, how far beyond that it takes to meet the land, the height one stands at. */
    private static final double[][] LEVEL = {
            {700, 470, 5, 14, 108}, {620, 430, 9, 14, 95}, {660, 480, 4, 8, 98}, {800, 430, 15, 14, 99}, {880, 520, 17, 12, 97}, {780, 690, 13, 12, 84}, {850, 380, 10, 12, 122}, {760, 560, 8, 10, 94}, {900, 440, 8, 10, 110},
            {790, 520, 5, 9, 96}, {890, 600, 4, 8, 93}, {590, 545, 34, 24, 80}, {440, 250, 17, 16, 140}, {420, 300, 8, 12, 98}, {530, 300, 5, 10, 99}, {520, 190, 6, 10, 150}, {150, 500, 5, 9, 96}, {105, 520, 9, 7, 96}, {190, 430, 8, 12, 95},
            {380, 820, 14, 12, 66}, {640, 790, 14, 12, 66}, {700, 900, 14, 12, 66}, {460, 850, 8, 8, 65}, {600, 960, 8, 8, 65}, {480, 790, 5, 7, 65}, {560, 940, 5, 7, 65}, {70, 560, 5, 6, 64},
    };

    static void sites(final Terrain t) {
        Terrain.each((x, z, i) -> {
            float h = t.high[i];
            for (double[] s : LEVEL) {
                double d = Math.hypot(x - s[0], z - s[1]) + (Noise.value(x / 6.0, z / 6.0, 81) - .5) * 3;
                if (d < s[2] + s[3]) h = Terrain.mix(h, (float) s[4] - .6f, Terrain.smooth(s[2] + s[3], s[2], d));
            }
            // Under Old Sorrow the ground is a bowl, open to the south where the water leaves
            double d = Math.hypot(x - 905, z - 640) + (Noise.value(x / 11.0, z / 11.0, 82) - .5) * 9;
            if (d < 74) {
                float bowl = (float) (73.4 + Math.pow(Math.max(0, d - 34) / 15, 1.6) * 9);
                h = Terrain.mix(Math.min(h, bowl), h, Terrain.smooth(54, 74, d));
            }
            // The nave of Saint Orrin's stands in water to its sills
            if (Math.abs(x - 520) < 66 && Math.abs(z - 905) < 38) h = Terrain.mix(h, 60.5f, Terrain.smooth(66, 54, Math.abs(x - 520)) * Terrain.smooth(38, 28, Math.abs(z - 905)));
            // The yard before the doors of Kilnhall
            if (Math.abs(x - 565) < 26 && z > 152 && z < 186) h = Terrain.mix(h, 168.4f, Terrain.smooth(26, 14, Math.abs(x - 565)) * Terrain.smooth(152, 158, z) * Terrain.smooth(186, 172, z));
            t.high[i] = h;
        });
    }

    // ---- a smooth sheet through scattered points

    private static final int G = 8, W = N / G + 3;

    /** Solves for a sheet through every point, and samples it every {@link #G} blocks. */
    private static float[] through(int[] p) {
        int n = p.length / 3;
        double mean = 0;
        for (int i = 0; i < n; i++) mean += p[i * 3 + 2] / (double) n;
        double[][] m = new double[n][n + 1];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) m[i][j] = bend(p[i * 3] - p[j * 3], p[i * 3 + 1] - p[j * 3 + 1]);
            m[i][n] = p[i * 3 + 2] - mean;
        }
        for (int c = 0; c < n; c++) {
            int best = c;
            for (int r = c + 1; r < n; r++) if (Math.abs(m[r][c]) > Math.abs(m[best][c])) best = r;
            double[] swap = m[c];
            m[c] = m[best];
            m[best] = swap;
            for (int r = 0; r < n; r++) {
                if (r == c) continue;
                double k = m[r][c] / m[c][c];
                if (k != 0) for (int j = c; j <= n; j++) m[r][j] -= k * m[c][j];
            }
        }
        float[] out = new float[W * W];
        for (int gz = 0; gz < W; gz++)
            for (int gx = 0; gx < W; gx++) {
                double v = mean;
                for (int i = 0; i < n; i++) v += m[i][n] / m[i][i] * bend((gx - 1) * G - p[i * 3], (gz - 1) * G - p[i * 3 + 1]);
                out[gz * W + gx] = (float) v;
            }
        return out;
    }

    private static double bend(double x, double z) {
        return Math.sqrt(x * x + z * z + 24 * 24);
    }

    private static float pick(float[] g, double x, double z) {
        x = Math.max(0, Math.min(N - 1, x)) / G + 1;
        z = Math.max(0, Math.min(N - 1, z)) / G + 1;
        int ix = Math.min(W - 3, (int) x), iz = Math.min(W - 3, (int) z);
        float fx = (float) x - ix, fz = (float) z - iz;
        float[] r = new float[4];
        for (int k = 0; k < 4; k++) {
            int o = (iz - 1 + k) * W + ix;
            r[k] = curve(g[o - 1], g[o], g[o + 1], g[o + 2], fx);
        }
        return curve(r[0], r[1], r[2], r[3], fz);
    }

    private static float curve(float a, float b, float c, float d, float t) {
        return b + .5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
    }
}
