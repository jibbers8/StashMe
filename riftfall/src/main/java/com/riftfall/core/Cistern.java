package com.riftfall.core;

import java.util.Random;

/** Where the rain goes: a deep tank, and the walkways over it. */
final class Cistern extends Grown {
    Cistern(RoomPlan p, Random rand) {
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
