package com.hoard.engine.land;

/**
 * The four walks, set down by hand. What grows by itself keeps out of the way here, and everything that stands beside these roads
 * stands there for the reason given.
 *
 * First walk, from the wagon to the castle gate.
 * 1. The brow. The whole vale at once: the castle, the town, the lake. Nothing is asked.
 * 2. Under the great oak that leans over the road, with the wagon in its shade. The castle is seen between trunk and crown.
 * 3. The hearth, out in the grass. The one place to sit. The castle stands clear, the town is still a few roofs.
 * 4. The road goes down between banks with roots in them, and a hedge. The castle goes first, then the light.
 * 5. It turns, and in front of one there is a gap in the hedge with the sun in it: a field, somebody standing in it, roofs behind,
 *    and the castle over it all, larger than before.
 * 6. The hedge closes again, under a second oak, past a shrine with its candle. The first lit window is at the end of it.
 * 7. A house keeps the street until the corner. Then the street, straight, narrow, with lamps.
 * 8. The square. People.
 * 9. Out by the narrow way north between two walls. One tree, a thorn, where the wall ends.
 * 10. The causeway climbs into the sun with the lake down on the right. Nothing on it but grass, up to the gate.
 *
 * Second walk, from the town to the hollow oak.
 * 1. Under the last tree of the town. The orchard is on the right, below the road.
 * 2. The long meadow. Nothing in it but grass and evening, and far ahead the wood, like a red wall.
 * 3. Two oaks stand on either side where the road goes in, and hold hands above it. It is dark at once.
 * 4. The road sinks between its banks. No view, only leaves coming down.
 * 5. The stones, in a round of sky.
 * 6. Uphill between two trunks close to the road. Behind them is a fire: the hearth over the river. One sits here.
 * 7. The bridge, and the camp behind it with its smoke, which can be gone round by the bank.
 * 8. Down the river. Past the ford the trees draw apart to the west, and over all other crowns there is one, still in the sun.
 * 9. A trodden way from the river to its foot.
 *
 * Third walk, from the ferry to Saint Orrin's.
 * 1. The landing. Water behind.
 * 2. Reeds higher than one's eyes, left and right, and planks between them. One hears the village first.
 * 3. The village on its legs, lamps over the water.
 * 4. A still water on the left with lilies. Flat, wide, nothing.
 * 5. Three pairs of willows let their hair down over the planks. The darkest part.
 * 6. Out onto the open water, all at once: mist, and the church standing in it.
 * 7. Trees hide it again, on the last island, until one is under its wall.
 * 8. The hearth at the end of the planks, across from the door. One sits here before going in.
 *
 * Fourth walk, up to Kilnhall.
 * 1. Green country, the round hill with the old stones on it against the sky.
 * 2. The river comes down to the road. At the bridge the valley opens to the north and the frozen fall hangs at its end.
 * 3. A wood of firs, close, straight, and the ground goes up.
 * 4. The giant's head, from below.
 * 5. Round it, out of the trees, into the snow. For a hundred steps there is nothing at all but white, and one fir.
 * 6. The road bends round a rock with a fire behind it, out of the wind. One sits here.
 * 7. Past the rock the doors of Kilnhall.
 */
final class Walks {
    private Walks() {
    }

    /** Where the evening sun stands. */
    private static final double SUN_X = .958, SUN_Z = .287;

    /** Ground raised, or lowered, along a line: how much, how wide the top of it, how wide each slope, then x and z of its points. */
    private static final double[][] RISE = {
            // The banks of the first road. The higher one is uphill, and both let go at the gap
            {3.4, 1.4, 4, 664, 492, 661, 502, 655, 511, 650, 519, 649, 528},
            {2.6, .8, 2.4, 653, 488, 650, 496, 645, 502}, {1.8, .8, 2.4, 638, 514, 638, 522, 637, 529},
            // The dell where the goblins sing, a few steps off the north road, with an edge to look over
            {-2, 7, 4.5, 903, 421}, {1.2, .5, 2, 893.5, 417, 893, 421, 894.5, 425},
            // The rise with the grave
            {3.2, 2.5, 8, 762, 806},
            // Behind the scarecrow's field the ground drops a little, so that the roofs look over it
            {-1.5, 5, 6, 612, 520, 618, 526},
    };

    /** Rock on the left hand of the climb to the castle, as far as the landing. */
    private static final double[] CRAG = {4.6, 1.3, 2.2, 603, 481.4, 592, 480.9, 585, 482.8, 580.5, 487};

    /** Level ground: x, z, how wide, how wide the slope round it, how high, or nothing for as high as it is in the middle. */
    private static final double[][] LEVEL = {{548, 222, 11, 7, 0}, {772, 616, 8, 5, 0}, {Causeway.LAND_X, Causeway.LAND_Z, Causeway.LAND + .8, 3, Causeway.LAND_Y}};

    /** Just under the water, so that one can walk there and nobody can see it. */
    private static final int[] LANTERNS = {567, 866, 574, 866, 581, 867, 588, 866, 595, 863, 601, 859, 607, 855, 613, 851, 618, 846, 622, 840, 624, 833, 624, 826, 622, 819, 618, 811};

    /** Where nothing grows that is taller than grass unless it is in the list below: how far to each side, then x and z along a line. */
    private static final double[][] BARE = {
            {13, 664, 484, 655, 500, 643, 514, 642, 538}, {17, 624, 504}, {14, 612, 528, 640, 545}, {9, 600, 505, 612, 476, 590, 476, 556, 498},
            {16, 652, 556, 672, 560, 690, 566}, {6, 640, 556, 664, 575, 698, 578}, {13, 764, 556}, {5, 764, 546, 786, 526}, {9, 790, 521}, {8, 850, 588, 846, 586},
            {20, 804, 574}, {13, 903, 421}, {10, 772, 616}, {26, 640, 398}, {12, 502, 634}, {15, 762, 806}, {9, 95, 464}, {24, 806, 893, 806, 917},
            {8, 542, 798, 560, 838}, {7, 484, 796, 536, 798}, {7, 402, 762, 420, 772, 456, 792},
            {13, 510, 262, 519, 236, 517, 206}, {5, 517, 206, 518, 194, 540, 182, 565, 172}, {19, 540, 222}, {15, 620, 430}, {8, 594, 398, 594, 366},
            {8, 592, 598, 576, 620, 572, 640},
    };

    /** What is to be seen from where: the eye, what it looks at, how high that is above its ground, and how much to each side of it. No tree stands higher than that line. */
    private static final int[][] SEEN = {
            {647, 507, 541, 500, 4, 26}, {647, 507, 612, 538, 5, 14}, {851, 589, 804, 574, 14, 11}, {594, 372, 600, 306, 6, 10}, {772, 616, 742, 610, 3, 5},
            {568, 850, 540, 905, 6, 22}, {740, 786, 762, 806, 2, 6}, {700, 905, 800, 905, 0, 22}, {648, 560, 706, 578, 6, 14},
    };

    /** Where the evening sun comes through the wood and lies across the road, just before a bend: x and z. Dark on both sides of it. */
    private static final int[][] SUNNY = {{722, 573}, {768, 541}, {874, 556}, {836, 600}, {566, 350}};

    /** Trees by the walks: kind, x, z, age in hundredths. */
    static final int[][] TREES = {
            // The great oak at the start, that leans over the road into the first sight of the vale
            {Woods.OAK, 684, 489, 100}, {Woods.OAK, 735, 442, 92}, {Woods.BIRCH, 712, 452, 50},
            // The roof over the way down, and the right-hand post of the gap
            {Woods.OAK, 643, 494, 84},
            // The one that closes over the road again after the gap. Its bole is in the bank
            {Woods.OAK, 652, 521, 78},
            // Where the town ends, and where the causeway is steepest
            {Woods.THORN, 606, 508, 60}, {Woods.THORN, 583, 484, 50},
            // The gate of the wood
            {Woods.OAK, 702, 570, 88}, {Woods.OAK, 703, 588, 84},
            // The two trunks before the hearth
            {Woods.OAK, 770, 533, 58}, {Woods.OAK, 778, 542, 62},
            // Willows over the planks
            {Woods.WILLOW, 537, 806, 90}, {Woods.WILLOW, 550, 801, 80}, {Woods.WILLOW, 545, 821, 95}, {Woods.WILLOW, 559, 815, 90}, {Woods.WILLOW, 551, 835, 80}, {Woods.WILLOW, 565, 829, 95},
            // One fir in all that snow
            {Woods.PINE, 507, 232, 92},
            // The thorn by the grave
            {Woods.THORN, 766, 802, 60},
            // The bough the thief forgets
            {Woods.OAK, 578, 628, 86},
            // Eleven years of wood
            {Woods.STUMP, 780, 609, 80}, {Woods.STUMP, 783, 618, 40}, {Woods.STUMP, 779, 625, 80}, {Woods.STUMP, 770, 626, 40}, {Woods.STUMP, 763, 622, 80}, {Woods.STUMP, 764, 608, 40}, {Woods.STUMP, 773, 605, 80},
            // The one he never cut, which has not heard that it is autumn
            {Woods.GREEN, 757, 604, 84},
            // Somewhere to crouch
            {Woods.BUSH, 892, 420, 100}, {Woods.BUSH, 891, 422, 90}, {Woods.BUSH, 892, 425, 80},
    };

    /** Hedges: how high, then x and z of their points. Gaps are left out. */
    private static final double[][] HEDGES = {
            {2, 653, 487, 650, 495, 645, 501}, {2, 639, 512, 638, 522, 637, 530},
            {2, 609, 488, 622, 487, 634, 489, 641, 496, 643, 501}, {1, 608, 520, 620, 521, 632, 520, 637, 519},
    };

    /** Reeds as thick as a wall: how far to each side, then the line. */
    private static final double[][] REEDS = {{5, 404, 766, 420, 774, 452, 793}, {5, 408, 758, 424, 766, 446, 780}, {4, 492, 634}, {4, 513, 633}};

    /** Where the small plays are given, and which way one looks at them from: name, x, z, yaw from there back to whoever walks up. */
    private static final Object[][] MARKS = {
            {"play cart", 599, 507, 0}, {"play cart 2", 726, 572, 90}, {"play shadow", 664, 552, 20}, {"play rope", 664, 618, 127}, {"play ogre", 824, 520, 90},
            {"play deer", 620, 432, 148}, {"play coffin", 556, 826, 162}, {"play thief", 588, 592, 180}, {"play.thief.tree", 574, 628, 180}, {"play hen", 535, 722, 270},
            {"view gap", 647, 507, 90}, {"view hearth", 662, 482, 85}, {"view meadow", 648, 560, 288}, {"view oak", 851, 589, 73}, {"view orrin", 567, 849, 27}, {"view fall", 594, 372, 175}, {"view kiln", 520, 197, 270},
    };

    static void mark(Country c) {
        for (Object[] m : MARKS) Sites.put(c, (String) m[0], (Integer) m[1], (Integer) m[2], (Integer) m[3], 1);
        Lodger.mark(c);
    }

    private interface Seg {
        void at(double x0, double z0, double x1, double z1);
    }

    private static void along(double[] line, int from, Seg s) {
        if (line.length == from + 2) s.at(line[from], line[from + 1], line[from], line[from + 1]);
        for (int i = from; i + 3 < line.length; i += 2) s.at(line[i], line[i + 1], line[i + 2], line[i + 3]);
    }

    /** How far it is to a line. */
    static double off(double[] line, int from, double x, double z) {
        double[] least = {1e9};
        along(line, from, (x0, z0, x1, z1) -> {
            double dx = x1 - x0, dz = z1 - z0, long2 = dx * dx + dz * dz, f = long2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - x0) * dx + (z - z0) * dz) / long2));
            least[0] = Math.min(least[0], Noise.far(x - x0 - f * dx, z - z0 - f * dz));
        });
        return least[0];
    }

    /** The ground beside the walks, after the roads have been laid and before anything is measured. */
    static void ground(Terrain t) {
        // Banks and sunken lanes are cut in earth, with roots in it, and not in rock
        for (double[] r : RISE) if (r[0] > 0) near(r, 3, r[1] + r[2] + 4, (x, z, i, d) -> t.earth.set(i));
        for (int z = 6; z < Terrain.N - 6; z++) for (int x = 6; x < Terrain.N - 6; x++) if (t.road[Terrain.at(x, z)] == Roads.HOLLOW) for (int k = -5; k <= 5; k++) t.earth.set(Terrain.at(x - 5, z + k), Terrain.at(x + 5, z + k) + 1);
        for (double[] r : RISE) near(r, 3, r[1] + r[2] + 1, (x, z, i, d) -> {
            if (t.road[i] != 0 || t.wet[i] != 0) return;
            d += (Noise.value(x / 4.0, z / 4.0, 120) - .5) * 1.6;
            t.high[i] += r[0] * Terrain.smooth(r[1] + r[2], r[1], d) * (.85 + .3 * Noise.value(x / 5.0, z / 5.0, 121));
        });
        near(CRAG, 3, CRAG[1] + CRAG[2], (x, z, i, d) -> {
            if (t.road[i] == 0) t.high[i] += CRAG[0] * Terrain.smooth(CRAG[1] + CRAG[2], CRAG[1], d) * (.6 + .8 * Noise.value(x / 3.0, z / 3.0, 127));
        });
        for (double[] l : LEVEL) {
            float y = l[4] > 0 ? (float) l[4] : t.high((int) l[0], (int) l[1]);
            near(new double[]{l[0], l[1]}, 0, l[2] + l[3], (x, z, i, d) -> {
                if (t.road[i] == 0 && t.wet[i] == 0) t.high[i] = Terrain.mix(t.high[i], (float) Math.floor(y) + .5f, Terrain.smooth(l[2] + l[3], l[2], d));
            });
        }
        // The down with the giant on it: one even slope to the west
        float foot = t.high(790, 905);
        for (int z = 872; z <= 938; z++)
            for (int x = 782; x <= 836; x++) {
                int i = Terrain.at(x, z);
                double out = Math.max(Math.max(Math.max(792 - x, x - 822), Math.max(882 - z, z - 928)), 0);
                if (t.road[i] == 0 && t.wet[i] == 0) {
                    t.high[i] = Terrain.mix(t.high[i], (float) (foot + 1 + (x - 792) * .5), Terrain.smooth(10, 0, out));
                    t.earth.set(i);
                }
            }
        double[] way = new double[LANTERNS.length];
        for (int i = 0; i < way.length; i++) way[i] = LANTERNS[i];
        near(way, 0, 6, (x, z, i, d) -> {
            if (t.wet[i] == 0 || t.road[i] != 0) return;
            t.high[i] = d < 1.3 ? 61.5f : Math.min(t.high[i], (float) (61 - (d - 1) * 1.6));
        });
        near(new double[]{618, 811}, 0, 11, (x, z, i, d) -> {
            d += (Noise.value(x / 3.0, z / 3.0, 122) - .5) * 1.4;
            if (t.road[i] != 0 || d > 9) return;
            if (d < 5) {
                t.high[i] = d < 3.5 ? 64.5f : 63.5f;
                t.wet[i] = 0;
                t.flow[i * 2] = t.flow[i * 2 + 1] = 0;
            } else if (t.wet[i] != 0 && off(way, 0, x + .5, z + .5) > 1.3) t.high[i] = Math.min(t.high[i], (float) (62 - (d - 5) * 1.2));
        });
    }

    private interface Near {
        void at(int x, int z, int i, double d);
    }

    private static void near(double[] line, int from, double far, Near n) {
        double x0 = 1e9, z0 = 1e9, x1 = 0, z1 = 0;
        for (int i = from; i < line.length; i += 2) {
            x0 = Math.min(x0, line[i]);
            x1 = Math.max(x1, line[i]);
            z0 = Math.min(z0, line[i + 1]);
            z1 = Math.max(z1, line[i + 1]);
        }
        for (int z = (int) (z0 - far); z <= z1 + far; z++)
            for (int x = (int) (x0 - far); x <= x1 + far; x++) {
                double d = off(line, from, x + .5, z + .5);
                if (Terrain.in(x, z) && d <= far) n.at(x, z, Terrain.at(x, z), d);
            }
    }

    /** Whether something of this height and width would stand where nothing is meant to, or before something that is meant to be seen. */
    static boolean blocks(Terrain t, int x, int z, double tall, double wide) {
        for (double[] b : BARE) if (off(b, 1, x + .5, z + .5) < b[0] + wide * .6) return true;
        if (off(Lodger.ROUND, 0, x + .5, z + .5) < 8 + wide * .8) return true;
        for (int[] s : SEEN) {
            double dx = s[2] - s[0], dz = s[3] - s[1], d = Noise.far(dx, dz), f = ((x - s[0]) * dx + (z - s[1]) * dz) / d, side = Math.abs((x - s[0]) * dz - (z - s[1]) * dx) / d;
            if (f < -2 || f > d - 3 || side > wide + 2 + s[5] * Math.max(0, f) / d) continue;
            double eye = t.top(s[0], s[1]) + 2.6, aim = t.top(s[2], s[3]) + s[4];
            if (t.top(x, z) + tall > eye + (aim - eye) * f / d) return true;
        }
        for (int[] s : SUNNY) {
            double f = (s[0] - x) * SUN_X + (s[1] - z) * SUN_Z, side = Math.abs((s[0] - x) * SUN_Z - (s[1] - z) * SUN_X);
            if (f > -2 && f < 80 && side < wide * .7 + 4 && t.top(x, z) + tall > t.top(s[0], s[1]) + 2 + f * .33) return true;
        }
        // Round the hollow oak nothing comes up to its crown
        return Noise.far(x - 804, z - 574) < 60 && t.top(x, z) + tall > t.top(804, 574) + 31;
    }

    /** After the trees, before the small plants. */
    static void hedges(Country c, int x0, int z0, int x1, int z1) {
        Terrain t = c.terrain;
        for (double[] h : HEDGES) near(h, 1, 2, (x, z, i, d) -> {
            if (x < x0 || z < z0 || x > x1 || z > z1 || t.road[i] != 0 || t.wet[i] != 0 || c.claimed(x, z)) return;
            float own = Noise.at(x, 123, z), long1 = Noise.value(x / 3.0, z / 3.0, 124);
            if (d > .75 + .6 * long1) return;
            int up = (int) h[0] + (long1 > .72 ? 1 : 0) - (d > 1 ? 1 : 0), y = t.top(x, z) + 1;
            for (int k = 0; k < up; k++) if (c.v.cell(x, y + k, z) == 0) c.v.set(x, y + k, z, own < .06 ? Vox.OAK_GOLD : Vox.BUSH);
        });
    }

    /** The hillside the giant lies on is green on every side, so that he can be read from below. */
    static boolean lawn(int x, int z) {
        double out = Math.max(Math.max(790 - x, x - 824), Math.max(880 - z, z - 930)) + (Noise.value(x / 4.0, z / 4.0, 125) - .5) * 6;
        return out < 0;
    }

    /** The willows over the planks are the ones that still have their hair. */
    static boolean curtain(int x, int z) {
        return x > 530 && x < 572 && z > 795 && z < 840;
    }

    /** Round one tree in the red wood it is still spring. */
    static boolean spring(int x, int z) {
        return Noise.far(x - 757, z - 604) + (Noise.value(x / 3.0, z / 3.0, 126) - .5) * 4 < 11;
    }

    /** Whether a ring of toadstools goes through here, in the long meadow. */
    static boolean ring(int x, int z) {
        return Math.abs(Noise.far(x - 670, z - 550) - 3.6) < .5;
    }

    /** Footprints in the snow, from the lone fir out into the open. They stop. */
    static void prints(Country c, int x0, int z0, int x1, int z1) {
        double x = 511, z = 230;
        for (int i = 0; i < 17; i++) {
            double a = -.35 + .5 * Math.sin(i * .35);
            x += Math.cos(a) * 1.7;
            z += Math.sin(a) * 1.7;
            int px = (int) (x + (i % 2 == 0 ? 0 : -Math.sin(a) * 1.2)), pz = (int) (z + (i % 2 == 0 ? 0 : Math.cos(a) * 1.2)), y = c.terrain.top(px, pz);
            if (px < x0 || pz < z0 || px > x1 || pz > z1 || c.terrain.road(px, pz) != 0 || c.claimed(px, pz) || c.v.vox(px, y, pz) != Vox.SNOW && c.v.vox(px, y, pz) != Vox.SNOWY) continue;
            c.v.set(px, y, pz, Vox.SNOW, Form.LAYER5);
            c.v.set(px, y + 1, pz, 0);
        }
    }

    /** A lamp on a post at the bend before the giant, to climb towards. */
    static void lamp(Country c, int x0, int z0, int x1, int z1) {
        int x = 505, z = 319, y = c.terrain.top(x, z) + 1;
        if (x < x0 || z < z0 || x > x1 || z > z1) return;
        for (int k = 0; k < 3; k++) c.v.set(x, y + k, z, Vox.PINE_BARK, Form.POST);
        c.v.set(x, y + 3, z, Vox.LANTERN, Form.LAMP);
    }

    static boolean reeds(int x, int z) {
        for (double[] r : REEDS) if (off(r, 1, x + .5, z + .5) < r[0]) return true;
        return false;
    }
}
