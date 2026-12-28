package com.riftfall.core;

import java.util.Random;

/** A street of shops, indoors, with a pavement up each side of it. */
final class Parade extends Grown {
    Parade(RoomPlan p, Random rand) {
        super(p, rand);
    }

    @Override
    void plan() {
        for (int u = -16; u <= 16; u++) for (int v = -11; v <= 11; v++) {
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
