package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * Lord Fenn's court, under the drowned village. His house went down with everybody in it, and further than the rest, and it has gone on being his house. One goes
 * in by the top of his gate tower, which still looks out of the water, and down a stair the water does not come into. Nobody has told it not to.
 */
final class Fenn extends Home {
    /** What one stands on in the court, and where the water begins over it. */
    static final int FLOOR = 40, ROOF = 54, TOP = 63;
    /** The hall, in the country's own numbers. */
    private static final int X0 = 396, Z0 = 755, X1 = 428, Z1 = 775;
    private final Mix stone = Mix.of(Vox.RUBBLE, Vox.RUBBLE_B).worn(Vox.RUBBLE_MOSS, .4), trim = Mix.of(Vox.PALE_TRIM);

    Fenn(Country c) {
        super(c, 0, 0, 0);
    }

    void build() {
        box(X0 - 3, FLOOR - 3, Z0 - 3, X1 + 3, ROOF + 1, Z1 + 3, stone);
        clear(X0, FLOOR, Z0, X1, ROOF - 1, Z1);
        // the stair tower, and a passage from its foot
        int tx = 434, tz = 752;
        box(tx - 3, FLOOR - 2, tz - 3, tx + 3, TOP + 5, tz + 3, stone);
        clear(tx - 2, FLOOR, tz - 2, tx + 2, TOP + 4, tz + 2);
        winding(tx - 2, tz - 2, tx + 2, tz + 2, 1, FLOOR, TOP + 1, trim);
        box(tx - 1, FLOOR, tz - 1, tx + 1, TOP, tz + 1, stone);
        box(tx - 1, TOP, tz - 1, tx + 1, TOP, tz + 1, trim);
        clear(tx - 1, TOP + 1, tz + 1, tx, TOP + 2, tz + 4);
        box(tx - 2, TOP, tz + 3, tx + 1, TOP, tz + 5, Mix.PLANK_OLD);
        box(tx - 2, FLOOR - 1, tz + 3, tx + 2, FLOOR + 5, 768, stone);
        clear(tx - 1, FLOOR, tz + 2, tx + 1, FLOOR + 3, 766);
        box(X1, FLOOR - 1, 763, tx + 1, FLOOR + 5, 767, stone);
        clear(X1, FLOOR, 764, tx + 1, FLOOR + 3, 766);
        mark("seat fenn", 412.5, FLOOR, 765.5, E, 12);
        mark("door fenn", tx, TOP + 1, tz + 5.5, S, 0);
    }
}
