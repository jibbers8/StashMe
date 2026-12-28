package com.riftfall.core;

import java.util.Random;

/** A glasshouse with a drinking fountain in it. */
final class Fountain extends Grown {
    Fountain(RoomPlan p, Random rand) {
        super(p, rand);
    }

    @Override
    void plan() {
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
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
