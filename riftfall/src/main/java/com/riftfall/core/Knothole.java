package com.riftfall.core;

import java.util.Random;

/** Inside a wall that turned out to be hollow. */
final class Knothole extends Grown {
    Knothole(RoomPlan p, Random rand) {
        super(p, rand);
    }

    @Override
    void plan() {
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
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
