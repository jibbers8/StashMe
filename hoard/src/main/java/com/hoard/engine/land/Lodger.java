package com.hoard.engine.land;

/** The round the mill of Underwick walks on its lodger's back, over the low hills south of the town and down to the shore. It is kept free of trees. */
final class Lodger {
    /** x and z of every place on it, about 25 apart. The first is repeated at the end. */
    static final double[] ROUND = {502, 658, 528, 649, 556, 644, 584, 644, 612, 644, 636, 652, 644, 676, 648, 692, 624, 682, 601, 692, 595, 719, 572, 731, 544, 731, 516, 730, 504, 715, 507, 692, 502, 658};
    /** How many minutes it sleeps at each: over the lake, on the hill before the wood, and at the edge of the marsh. */
    private static final int[] SLEEPS = {9, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7, 0, 0};

    private Lodger() {
    }

    static void mark(Country c) {
        for (int i = 0; i * 2 + 3 < ROUND.length; i++) {
            double dx = ROUND[i * 2 + 2] - ROUND[i * 2], dz = ROUND[i * 2 + 3] - ROUND[i * 2 + 1];
            Sites.put(c, "walk lodger " + (i + 1), (int) ROUND[i * 2], (int) ROUND[i * 2 + 1], (float) ((Math.toDegrees(Math.atan2(-dx, dz)) + 360) % 360), SLEEPS[i]);
        }
    }
}
