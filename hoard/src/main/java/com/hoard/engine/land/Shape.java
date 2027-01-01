package com.hoard.engine.land;

/** Raises the ground: hills where they were wanted, mountains along drawn ridges, the coast, the castle's rock, and level places for whatever is to be built. */
final class Shape {
    private static final int N = Terrain.N;

    private Shape() {
    }

    /** What the lie of the land is like in general: x, z, height. Everything between is drawn smoothly through these. */
    private static final int[] HILLS = {
            // the vale and the slope down from the start
            590, 545, 80, 560, 600, 79, 632, 548, 81, 618, 505, 82, 642, 500, 87, 660, 480, 95, 680, 474, 101, 620, 430, 83, 650, 446, 87, 680, 450, 97, 690, 430, 101, 648, 420, 87, 600, 425, 79, 700, 470, 108, 722, 446, 112, 700, 500, 107, 712, 530, 103, 676, 560, 89, 655, 610, 84,
            // north of the lake, up to the mountains' feet
            600, 385, 82, 648, 380, 90, 570, 420, 79, 585, 450, 81, 700, 390, 109, 545, 375, 81, 540, 332, 90, 480, 366, 84, 420, 385, 81, 420, 300, 97, 660, 330, 100, 760, 345, 118, 350, 380, 87,
            // the Rustwood
            760, 480, 101, 800, 430, 99, 850, 380, 119, 880, 440, 106, 900, 440, 109, 880, 520, 97, 790, 520, 95, 760, 560, 93, 820, 600, 92, 890, 595, 95, 860, 650, 94, 950, 640, 100, 905, 690, 96,
            955, 540, 113, 780, 690, 84, 840, 730, 90, 720, 660, 89, 730, 760, 76, 900, 770, 94, 980, 770, 112, 1000, 500, 132, 1015, 650, 128, 1015, 820, 118, 985, 380, 136, 820, 820, 78, 680, 730, 79,
            // the downs in the south-east
            860, 900, 86, 940, 950, 96, 1015, 960, 108, 790, 880, 68, 800, 1000, 66, 880, 1010, 84,
            // the Sallows
            300, 790, 65, 380, 820, 65, 420, 760, 63, 520, 905, 63, 640, 790, 65, 700, 900, 65, 560, 940, 64, 600, 960, 64, 460, 850, 64, 480, 790, 64, 340, 940, 64, 450, 1000, 59, 600, 1015, 58, 730, 1000, 61, 620, 860, 62, 420, 900, 61,
            // between town and marsh
            570, 655, 79, 600, 705, 74, 540, 712, 73, 505, 665, 81, 420, 665, 82, 340, 650, 87, 345, 730, 76, 260, 720, 86, 640, 730, 73, 455, 735, 66,
            // west of the lake and the Westering
            335, 540, 84, 330, 450, 86, 280, 570, 95, 245, 480, 92, 190, 430, 94, 150, 500, 95, 105, 520, 95, 130, 600, 93, 185, 640, 102, 210, 560, 104, 175, 730, 90, 210, 800, 72,
            150, 390, 82, 120, 330, 72, 185, 318, 74, 260, 330, 80, 190, 250, 84, 240, 190, 96, 230, 90, 100, 230, 10, 100,
            // under the mountains: the floors of their valleys
            440, 250, 137, 530, 300, 97, 527, 262, 113, 520, 226, 130, 520, 190, 147, 560, 170, 164, 565, 125, 166, 330, 200, 152, 330, 260, 112, 640, 90, 176, 690, 260, 118, 720, 190, 140, 640, 290, 108, 740, 290, 118, 800, 260, 128, 860, 270, 130, 900, 270, 138,
            270, 220, 100, 290, 110, 122, 360, 190, 142, 400, 200, 140, 410, 270, 108, 470, 130, 158, 660, 150, 158, 830, 200, 142, 760, 170, 150, 720, 60, 170, 860, 90, 156, 1010, 180, 150, 1010, 20, 158, 700, 5, 170, 500, 5, 166, 330, 5, 130,
            800, 330, 116, 900, 340, 126, 610, 240, 126, 490, 215, 150, 470, 300, 100,
    };

    /** Crests of the mountains: x, z, height, along each. */
    private static final double[][] RIDGES = {
            // the wall behind everything, peak and saddle by turns
            {250, 176, 108, 296, 172, 158, 318, 176, 150, 356, 150, 206, 372, 128, 178, 408, 92, 226, 430, 84, 190, 470, 62, 212, 494, 52, 190, 548, 50, 249, 596, 60, 206, 640, 84, 214, 662, 92, 192, 700, 92, 240, 736, 122, 186, 776, 140, 222, 822, 160, 172, 872, 156, 204, 920, 196, 160, 970, 216, 186, 1023, 236, 172},
            // and the arms it puts out towards the vale
            {408, 92, 226, 440, 140, 178, 470, 172, 204, 484, 214, 168, 482, 250, 132, 492, 286, 104},
            {640, 84, 214, 628, 130, 178, 606, 178, 208, 592, 216, 158, 572, 250, 140, 566, 290, 104},
            {700, 92, 240, 700, 140, 196, 672, 186, 188, 664, 230, 150, 650, 276, 118},
            {356, 150, 206, 378, 196, 168, 382, 236, 170, 372, 280, 112},
            {776, 140, 222, 790, 190, 176, 770, 230, 160, 772, 276, 124},
            {872, 156, 204, 880, 214, 164, 850, 250, 146, 846, 300, 124},
            {548, 50, 249, 546, 0, 200}, {776, 140, 222, 780, 60, 190, 800, 0, 206}, {872, 156, 204, 900, 80, 180, 930, 0, 190}, {356, 150, 206, 340, 70, 170, 330, 0, 164}, {970, 216, 186, 966, 290, 148, 990, 380, 140},
    };

    /** The edge of the sea, north to south. Land is to its east. */
    private static final double[] COAST = {214, -40, 206, 60, 186, 150, 150, 230, 112, 300, 104, 352, 118, 400, 92, 450, 76, 508, 84, 536, 52, 552, 56, 584, 92, 600, 104, 660, 132, 730, 176, 782, 232, 830, 262, 900, 250, 980, 240, 1070};

    /** The faces of the castle's rock: which way each looks, in degrees from east towards south, and how far out it stands. */
    private static final double[] FACES = {0, 58, 32, 55, 61, 50, 98, 53, 128, 48, 163, 52, 196, 48, 224, 53, 259, 47, 290, 52, 326, 50};

    /** Blocks out from the edge of the rock's flat top, less than nothing on it. */
    static double rockAt(int x, int z) {
        double dx = x - 500, dz = z - 500, d = -99;
        for (int i = 0; i < FACES.length; i += 2) d = Math.max(d, dx * Math.cos(Math.toRadians(FACES[i])) + dz * Math.sin(Math.toRadians(FACES[i])) - FACES[i + 1]);
        return d + (Noise.layers(x / 13.0, z / 13.0, 3, 612) - .5) * 9;
    }

    /** How high the rock is there: a wall in up to three lifts, with ledges between them that come and go, and blocks fallen at its foot. */
    private static float rock(int x, int z) {
        double d = rockAt(x, z);
        if (d < 0) return 111.4f;
        double lean = Noise.value(x / 31.0, z / 31.0, 613), first = 5 * Math.max(0, lean * 2 - .75), second = first + 1 + 7 * Math.max(0, Noise.value(x / 27.0, z / 27.0, 614) * 2 - .8);
        if (d < first) return (float) (97 + 9 * Noise.value(x / 9.0, z / 9.0, 615) - d);
        if (d < second) return (float) (82 + 9 * Noise.value(x / 8.0, z / 8.0, 616) - (d - first) * .8);
        return (float) (73 - (d - second) * 1.7 + 13 * Math.max(0, Noise.value(x / 7.0, z / 7.0, 617) - .5) * Math.max(0, 1 - (d - second) / 16));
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
            float cold = Terrain.smooth(338, 262, bz) * Terrain.smooth(200, 290, bx);
            float marsh = Terrain.smooth(720, 770, bz) * Terrain.smooth(250, 300, bx) * (1 - Terrain.smooth(740, 830, bx - Math.max(0, bz - 850)));
            float rough = (1 - marsh) * (.45f + .55f * cold);
            h += rough * 20 * (Noise.layers(x / 105.0, z / 105.0, 3, 41) - .5f);
            h += (1 - marsh) * (2.4f + 3 * cold) * (Noise.layers(x / 26.0, z / 26.0, 2, 42) - .5f);
            // Mountains: the ground falls away from each crest, faster near the top
            if (cold > 0) {
                float m = 0;
                for (double[] r : RIDGES) m = Math.max(m, crest(r, bx, bz));
                m *= 1 + .09f * (Noise.ridges(x / 52.0, z / 52.0, 3, 43) - .45f);
                h = Terrain.mix(h, soft(h, m, 10), cold);
            }
            // Barely above water, in hummocks, with black pools between
            if (marsh > 0) {
                h = Terrain.mix(h, h + 5.5f * (Noise.layers(x / 34.0, z / 34.0, 4, 44) - .5f), marsh);
                // Open water, black and broad, but not among the houses
                float pool = Noise.layers(x / 52.0, z / 40.0, 3, 47) + (float) (.25 * Terrain.smooth(62, 34, Noise.far(x - 415, z - 765)));
                h = Terrain.mix(h, Math.min(h, 59.2f), Terrain.smooth(.45, .4, pool) * Terrain.smooth(.6, 1, marsh) * Terrain.smooth(67.4, 65.4, h));
            }
            t.high[i] = h;
        });
        // The coast goes on before the wearing down, so that streams find the sea
        Terrain.each((x, z, i) -> {
            if (x > 380) return;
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
        double keep = Terrain.smooth(70, 44, Noise.far(x - 90, z - 545));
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
            double d = Math.min(110, Noise.far(x - ax - k * bx, z - az - k * bz)), top = r[i + 2] + (r[i + 5] - r[i + 2]) * k;
            best = Math.max(best, (float) (top - 1.55 * d + .0068 * d * d));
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
            float slope = (float) Noise.far(a, b) / 6, v = h[i];
            float cold = Terrain.smooth(330, 270, z);
            float much = Terrain.smooth(.45, 1.1, slope) * (.35f + .5f * cold) * Terrain.smooth(.3, .6, Noise.value(x / 55.0, z / 55.0, 71));
            if (much > 0) {
                // Beds of every thickness from 4 to 20, a little tilted
                double thick = 9, w = v / thick + .27 * Math.sin(v * .31) + x * .011 - z * .007 + (Noise.value(x / 80.0, z / 80.0, 72) - .5) * 2.2, f = w - Math.floor(w);
                v = Terrain.mix(v, (float) (v + (Terrain.smooth(.62, .95, f) - f) * thick), much);
            }
            t.high[i] = v;
        });
        Terrain.each((x, z, i) -> {
            if (Math.abs(x - 520) > 130 || Math.abs(z - 500) > 90) return;
            // Sheer over the water; on the east a long shoulder comes up from the town
            double[] spur = Terrain.line(x, z, 540, 500, 566, 492, 592, 476, 612, 462);
            float along = (float) (spur[1] / 3), side = (float) Math.max(0, spur[0] - 6 - 7 * along - 5 * (Noise.value(x / 15.0, z / 15.0, 73) - .5));
            float shoulder = 111.4f - 22 * along - (float) Math.pow(side, 1.2) * 1.05f + 2.5f * (Noise.value(x / 9.0, z / 9.0, 74) - .5f) * Math.min(1, side / 3);
            t.high[i] = Math.max(soft(t.high[i], shoulder, 7), rock(x, z));
        });
    }

    /** x, z, how far it is level, how far beyond that it takes to meet the land, the height one stands at. */
    private static final double[][] LEVEL = {
            {700, 470, 5, 7, 108}, {620, 430, 9, 14, 95}, {660, 480, 4, 9, 95}, {800, 430, 15, 14, 99}, {880, 520, 17, 12, 97}, {780, 690, 13, 12, 84}, {850, 380, 10, 12, 122}, {760, 560, 8, 10, 94}, {900, 440, 8, 10, 110},
            {790, 520, 5, 9, 96}, {890, 600, 4, 8, 93}, {590, 545, 34, 24, 80}, {440, 250, 17, 16, 140}, {420, 300, 8, 12, 98}, {530, 300, 5, 10, 99}, {520, 190, 6, 10, 150}, {150, 500, 5, 9, 96}, {105, 520, 9, 7, 96}, {190, 430, 8, 12, 95},
            {380, 820, 14, 12, 66}, {640, 790, 14, 12, 66}, {700, 900, 14, 12, 66}, {460, 850, 8, 8, 65}, {600, 960, 8, 8, 65}, {480, 790, 5, 7, 65}, {560, 940, 5, 7, 65}, {70, 560, 5, 6, 64},
    };

    static void sites(final Terrain t) {
        for (double[] s : LEVEL) {
            int r = (int) (s[2] + s[3]) + 3;
            for (int z = (int) s[1] - r; z <= s[1] + r; z++)
                for (int x = (int) s[0] - r; x <= s[0] + r; x++) {
                    if (!Terrain.in(x, z)) continue;
                    double d = Noise.far(x - s[0], z - s[1]) + (Noise.value(x / 6.0, z / 6.0, 81) - .5) * 3;
                    if (d < s[2] + s[3]) t.high[Terrain.at(x, z)] = Terrain.mix(t.high(x, z), (float) s[4] - .6f, Terrain.smooth(s[2] + s[3], s[2], d));
                }
        }
        Terrain.each((x, z, i) -> {
            float h = t.high[i];
            // Under Old Sorrow the ground is a bowl, open to the south where the water leaves
            double d = Noise.far(x - 905, z - 640);
            if (d < 82) {
                d += (Noise.value(x / 11.0, z / 11.0, 82) - .5) * 9;
                float bowl = (float) (73.4 + Math.pow(Math.max(0, d - 34) / 15, 1.6) * 9);
                // Its sides go up in ledges
                double ledge = 3.6 + 2 * Noise.value(x / 30.0, z / 30.0, 89), w = (bowl - 73.4) / ledge, f = w - Math.floor(w);
                bowl += (Terrain.smooth(.55, .95, (float) f) - f) * ledge * .9;
                h = Terrain.mix(Math.min(h, bowl), h, Terrain.smooth(54, 74, d));
            }
            // The nave of Saint Orrin's stands in water to its sills
            if (Math.abs(x - 520) < 100 && Math.abs(z - 905) < 70) {
                double round = Math.max(0, Noise.far(Math.max(0, Math.abs(x - 520) - 40), Math.max(0, Math.abs(z - 905) - 12)) - 12) + (Noise.layers(x / 18.0, z / 18.0, 3, 83) - .5) * 26;
                h = Terrain.mix(60.4f, h, Terrain.smooth(5, 22, round));
            }
            // Kiln's mountain comes down in one face behind his yard, with room inside it for two halls and a furnace. Beside the yard it stands forward in buttresses
            if (x > 470 && x < 660 && z < 186) {
                double beside = Math.max(0, Math.abs(x - 565) - 23), out = Math.max(0, Math.max(Math.abs(x - 565) - 46, 84 - z)) + (Noise.layers(x / 17.0, z / 17.0, 3, 84) - .5) * 12;
                double front = 158.6 + Math.min(13, beside * .9) + (beside > 0 ? (Noise.layers(x / 11.0, 7.3, 2, 86) - .4) * Math.min(16, beside * 1.6) : 0) - Math.max(0, beside - 26) * .5;
                float crag = (float) (222 + 22 * (Noise.ridges(x / 38.0, z / 38.0, 3, 85) - .4) + Math.max(0, 120 - z) * .3 - Math.pow(Math.max(0, out), 1.1) * 1.5);
                // as high as it must be over what is inside, and no corner to be seen anywhere from the air
                crag = Math.max(crag, Math.max(over(x, z, 40, 58, 157, 215), over(x, z, 19, 28, 64, 193)));
                // Three ledges, each broken in its own places
                double back = front - z, cut = 0;
                if (back < 0) cut = 400;
                else {
                    if (back < 2.2 + 2 * Noise.value(x / 7.0, 1.5, 88)) cut += crag - 196 - 9 * Noise.value(x / 9.0, 2.5, 88);
                    else if (back < 5 + 4 * Noise.value(x / 9.0, 3.5, 88)) cut += Math.max(0, crag - 215);
                }
                h = Math.max(h, (float) (crag - Math.max(0, cut)));
            }
            // The yard before its doors
            if (Math.abs(x - 565) < 44 && z > 158 && z < 190 && h < 190) h = Terrain.mix(h, 168.4f, Terrain.smooth(44, 24, Math.abs(x - 565)) * Terrain.smooth(190, 174, z));
            t.high[i] = h;
        });
    }

    /** That high over a room so wide on either side of Kiln's axis, from z to z, and away from it down in spurs and gullies. */
    private static float over(int x, int z, double wide, double z0, double z1, double top) {
        double d = Noise.far(Math.max(0, Math.abs(x - 565) - wide), Math.max(0, Math.max(z0 - z, z - z1)));
        double spur = Noise.ridges(x / 27.0, z / 27.0, 3, 87);
        return (float) (top + 11 * spur + 2 * Noise.value(x / 6.0, z / 6.0, 87) - d * (.9 + 1.5 * Noise.layers(x / 15.0, z / 15.0, 2, 90)) - Math.min(1, d / 9) * 14 * (1 - spur));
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
