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
        // the room before it, where those wait who have business here
        box(431, FLOOR - 2, 756, 440, FLOOR + 8, 774, stone);
        clear(432, FLOOR, 757, 439, FLOOR + 6, 773);
        arch(X1 + 1, FLOOR, 763, 431, 767, 7, false, trim, true);
        // and the tower, its stair turning round a thick middle
        Home p = at(434, 752, 2);
        p.box(-3, FLOOR - 2, -3, 3, TOP + 6, 3, stone);
        p.clear(-2, FLOOR, -2, 2, TOP + 5, 2);
        p.box(-1, TOP, -2, 2, TOP, 1, trim);
        p.winding(-2, -2, 2, 2, 1, FLOOR, TOP + 1, trim);
        p.box(-1, FLOOR, -1, 1, TOP, 1, stone);
        p.clear(0, TOP + 1, -4, 1, TOP + 2, -2);
        p.box(-1, TOP, -6, 2, TOP, -3, Mix.PLANK_OLD);
        p.clear(-2, FLOOR, -4, -2, FLOOR + 1, -3);
        mark("seat fenn", 412.5, FLOOR, 765.5, E, 12);
        mark("door fenn", 433.5, TOP + 1, 757.5, S, 0);
    }
}
