package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;

/**
 * Where the great ones of the realm sit, and where the night of the siege happens: marks only, as in docs/REALM.md. What stands here is a stand-in
 * on ground that is there already, so that fights and story can be made before the halls are. Whoever builds a place takes its line out of here
 * and sets the same mark with the building.
 */
final class Realm {
    /** Name, x, y (-1: on the ground), z, which way it looks in Minecraft's degrees, and how far it reaches. */
    private static final Object[][] MARKS = {
            {"seat sorrel", 880.5, 97.0, 520.5, 90.0, 12.0}, {"door sorrel", 866.5, -1.0, 520.5, 90.0, 0.0},
            {"seat hald", 565.5, 169.0, 126.5, 0.0, 16.0},
            {"seat fenn", 415.5, 64.0, 757.5, 0.0, 13.0}, {"door fenn", 424.5, 64.0, 757.5, -90.0, 0.0},
            {"seat amaranth", 84.5, -1.0, 560.5, -90.0, 13.0}, {"door evenhall", 98.5, -1.0, 560.5, -90.0, 0.0},
            {"throne", 496.5, 113.0, 525.5, -180.0, 0.0}, {"seat orla", 496.5, 112.0, 516.5, -180.0, 6.0}, {"door court", 508.5, 112.0, 512.5, -90.0, 0.0},
            {"council 1", 493.5, 112.0, 514.5, -90.0, 0.0}, {"council 2", 493.5, 112.0, 516.5, -90.0, 0.0}, {"council 3", 499.5, 112.0, 514.5, 90.0, 0.0},
            {"council 4", 499.5, 112.0, 516.5, 90.0, 0.0}, {"council 5", 496.5, 112.0, 519.5, 180.0, 0.0},
            {"siege way 1", 566.5, -1.0, 500.5, 90.0, 6.0}, {"siege way 2", 534.5, 112.0, 500.5, 90.0, 6.0}, {"siege way 3", 506.5, 112.0, 512.5, 90.0, 3.0},
            // Who waits for us there: the chancellor, Lord Marrow's daughter at the doors, an old soldier before the captain's hold; the captain himself, if he lives; Mab at her cards; and Dame Hester, if she stays.
            {"person pell", 500.5, 112.0, 508.5, 90.0, 0.0}, {"person runa", 562.5, 169.0, 161.5, 0.0, 0.0}, {"person picket", 858.5, -1.0, 523.5, 90.0, 0.0},
            {"person wat", 526.5, 112.0, 498.5, -90.0, 0.0}, {"person mab", 569.5, 169.0, 151.5, 0.0, 0.0}, {"person hester", 519.5, 112.0, 497.5, -90.0, 0.0},
    };

    private final Country c;

    Realm(Country c) {
        this.c = c;
    }

    void build(int x0, int z0, int x1, int z1) {
        for (Object[] m : MARKS) put(x0, z0, x1, z1, (String) m[0], (Double) m[1], (Double) m[2], (Double) m[3], (Double) m[4], (Double) m[5]);
        // Half of our side above the gate and half in the court behind it.
        for (int i = 0; i < 6; i++) put(x0, z0, x1, z1, "siege post " + (i + 1), 532.5, 121, 486.5 + i * 5.2, -90, 0);
        for (int i = 0; i < 6; i++) put(x0, z0, x1, z1, "siege post " + (i + 7), 526.5 - i % 2 * 3, 112, 492.5 + i * 3.2, -90, 0);
    }

    private void put(int x0, int z0, int x1, int z1, String name, double x, double y, double z, double yaw, double size) {
        if (x < x0 || x >= x1 + 1 || z < z0 || z >= z1 + 1) return;
        c.places.mark(name, x, y < 0 ? c.height((int) x, (int) z) + 1 : y, z, (float) yaw, (float) size);
    }
}
