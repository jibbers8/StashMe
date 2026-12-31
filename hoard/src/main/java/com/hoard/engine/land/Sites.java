package com.hoard.engine.land;

/** Names the places that the land itself makes. What people built is named by whoever builds it. */
final class Sites {
    private Sites() {
    }

    /** Fine views: name, x, z, which way. Nothing tall grows in front of them. */
    static final Object[][] VIEWS = {{"vale", 694, 470, 92}, {"mere", 425, 630, 210}, {"falls", 446, 656, 199}, {"sorrow", 920, 680, 159}, {"cold", 480, 208, 239}, {"sea", 107, 436, 104}, {"sallows", 500, 775, 55}, {"downs", 950, 960, 100}, {"tower", 906, 462, 146}};

    /** Whether something would stand in one of them that is this high and reaches as far to each side. */
    static boolean blocks(int x, int z, double tall) {
        if (Noise.far(x + .5 - 700, z + .5 - 470) < 4) return true;
        for (Object[] v : VIEWS) {
            double dx = x + .5 - (Integer) v[1], dz = z + .5 - (Integer) v[2], d = Noise.far(dx, dz), a = Math.toRadians((Integer) v[3]);
            if (d < 7 && tall > 2 || d < 4 || d < tall) return true;
            if (tall > 2 && d < 34 && (-Math.sin(a) * dx + Math.cos(a) * dz) / d > .74) return true;
        }
        return false;
    }

    static void mark(Country c) {
        put(c, "start", 700, 470, 95, 5);
        // Where the first ambush waits, on the road coming down out of the trees, looking at the wagon
        put(c, "start foe 1", 715, 467, 90, 1);
        put(c, "start foe 2", 722, 466, 90, 1);
        put(c, "start foe 3", 725, 465, 90, 1);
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
        for (Object[] v : VIEWS) put(c, "sight " + v[0], (Integer) v[1], (Integer) v[2], (Integer) v[3], 0);
        Walks.mark(c);
    }

    static void put(Country c, String name, int x, int z, float yaw, float size) {
        c.places.mark(name, x + .5, Math.max(c.terrain.top(x, z), c.terrain.wet(x, z)) + 1, z + .5, yaw, size);
    }
}
