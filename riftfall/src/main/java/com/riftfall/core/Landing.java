package com.riftfall.core;

import java.util.Random;

/** Where the lift lets you out. */
final class Landing extends Grown {
    Landing(RoomPlan p, Random rand) {
        super(p, rand);
    }

    @Override
    void plan() {
        for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) {
            p.cell(u, v, 0);
            p.skin(u, v, GROUND);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        p.doors();
    }
}
