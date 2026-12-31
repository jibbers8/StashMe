package com.hoard.engine.land;

/** Names the places that the land itself makes. What people built is named by whoever builds it. */
final class Sites {
    private Sites() {
    }

    static void mark(Country c) {
        put(c, "start", 700, 470, 95, 5);
        int n = 0;
        // Those in the town and the castle, 2 and 3, are marked with the houses round them
        for (int[] h : new int[][]{{1, 660, 480, 90}, {4, 790, 520, 90}, {5, 890, 600, 0}, {6, 480, 790, 180}, {7, 560, 940, 180}, {8, 530, 300, 0}, {9, 520, 190, 0}, {10, 150, 500, 90}}) put(c, "hearth " + h[0], h[1], h[2], h[3], 3);
        for (int[] s : new int[][]{{620, 430}, {760, 560}, {900, 440}, {460, 850}, {600, 960}, {420, 300}, {190, 430}}) put(c, "stones " + ++n, s[0], s[1], 90, 6);
        n = 0;
        for (int[] b : new int[][]{{560, 260}, {640, 90}, {330, 200}, {850, 380}, {110, 520}}) put(c, "beacon " + (++n + 1), b[0], b[1], 90, 2);
        put(c, "camp rustwood 1", 800, 430, 90, 16);
        put(c, "camp rustwood 2", 880, 520, 90, 16);
        put(c, "camp rustwood 3", 780, 690, 90, 16);
        put(c, "camp cold 1", 440, 250, 90, 18);
        put(c, "lair hawthorn", 905, 640, 0, 34);
        for (Object[] r : new Object[][]{{"vale", 590, 560, 110}, {"vale", 600, 400, 80}, {"vale", 340, 500, 110}, {"vale", 500, 690, 60}, {"highwick", 500, 500, 50}, {"mirrormere", 440, 530, 70}, {"underwick", 590, 545, 45},
                {"rustwood", 800, 450, 110}, {"rustwood", 930, 470, 100}, {"rustwood", 820, 640, 110}, {"rustwood", 940, 700, 100}, {"sorrow", 905, 640, 45}, {"sallows", 380, 850, 110}, {"sallows", 520, 880, 120}, {"sallows", 670, 880, 110},
                {"cold", 330, 170, 110}, {"cold", 480, 170, 120}, {"cold", 640, 150, 130}, {"cold", 820, 180, 130}, {"cold", 960, 200, 90}, {"westering", 150, 400, 110}, {"westering", 150, 560, 110}, {"westering", 180, 720, 90}, {"downs", 900, 930, 110}})
            put(c, "region " + r[0], (Integer) r[1], (Integer) r[2], 0, (Integer) r[3]);
        put(c, "sight vale", 694, 470, 92, 0);
        put(c, "sight mere", 372, 610, 230, 0);
        put(c, "sight falls", 478, 706, 60, 0);
        put(c, "sight sorrow", 911, 668, 172, 0);
        put(c, "sight cold", 536, 320, 180, 0);
        put(c, "sight sea", 128, 508, 85, 0);
        put(c, "sight sallows", 470, 800, 160, 0);
        put(c, "sight tower", 850, 392, 95, 0);
    }

    private static void put(Country c, String name, int x, int z, float yaw, float size) {
        c.places.mark(name, x + .5, Math.max(c.terrain.top(x, z), c.terrain.wet(x, z)) + 1, z + .5, yaw, size);
    }
}
