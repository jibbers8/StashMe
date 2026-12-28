package com.riftfall.core;

import java.util.Random;

/** A hillside of planted terraces, going up one side of a hall. */
final class HangingSteps extends Grown {
    HangingSteps(RoomPlan p, Random rand) {
        super(p, rand);
    }

    @Override
    void plan() {
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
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
