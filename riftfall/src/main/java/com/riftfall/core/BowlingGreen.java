package com.riftfall.core;

import java.util.Random;

/** The one thing in the Sun Terraces that is exactly as it was meant to be. */
final class BowlingGreen extends Grown {
    BowlingGreen(RoomPlan p, Random rand) {
        super(p, rand);
    }

    @Override
    void plan() {
        for (int u = -17; u <= 17; u++)
            for (int v = -17; v <= 17; v++) {
                p.cell(u, v, 0);
                p.skin(u, v, MOSS);
                p.top(u, v, 99);
            }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        p.doors();
    }
}
