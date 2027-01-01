package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Light;
import com.hoard.engine.land.Vox;

/**
 * Where the Gilded live, on the edge of the western cliffs: a court, a hall open to the sun like the mouth of a tunnel, and a terrace with nothing
 * behind it but the sea. It is always the same evening in there, and they have had time: every shadow that falls on the floor has been let into it in
 * grey stone. Nothing is worn. u is counted from the middle of the hall eastwards, and w southwards.
 */
final class Evenhall extends Home {
    /** What one stands on. */
    static final int E0 = 93;
    /** The hall inside: west and east end, and half as wide. The terrace: how far out, and how far north; the court's far end. */
    private static final int WEST = -18, EAST = 20, R = 15, EDGE = -29, NORTH = -9, GATE = 46;
    private static final Mix WALL = Mix.of(Vox.IVORY), TRIM = Mix.of(Vox.IVORY_TRIM), GOLD = Mix.of(Vox.GILT);

    Evenhall(Country c) {
        super(c, 118, 584, 0);
    }

    void build() {
        ground();
        hall();
        court();
        chair();
        down();
        shadows();
        mark("seat amaranth", 1.5, E0, .5, E, 14);
        mark("door evenhall", GATE + 1.5, stand(GATE + 1, 0), .5, W, 0);
        mark("sight evenhall", GATE - 2.5, E0, 6.5, W, 0);
    }

    private void ground() {
        grade(-8, -R - 3, GATE, R + 3, E0 - 1, 5);
        claim(WEST, -R - 2, GATE + 4, R + 5);
        claim(EDGE - 2, NORTH - 1, WEST, R + 3);
        // where the cliff falls away the floor stands on the rock below with its own feet. The old path to the beach goes round the corner of it
        for (int w = -R - 2; w <= R + 2; w++) for (int u = EDGE; u < -7; u++) {
            if (u < WEST && w < NORTH) continue;
            clear(u, E0, w, u, E0 + 30, w);
            footing(u, E0 - 1, w, WALL);
        }
        for (int w = -R - 2; w <= R + 2; w++) for (int u = EDGE; u <= GATE; u++) if (u >= WEST || w >= NORTH) set(u, E0 - 1, w, WALL);
    }

    /** A half round vault from end to end, and both its ends as open as they can be. */
    private static int vault(int w) {
        return 9 + (int) Math.round(Math.sqrt(Math.max(0, (R + .4) * (R + .4) - w * w)));
    }

    private void hall() {
        for (int u = WEST; u <= EAST; u++) for (int w = -R - 2; w <= R + 2; w++) {
            int in = Math.abs(w) > R ? 0 : vault(w), out = 11 + (int) Math.round(Math.sqrt(Math.max(0, (R + 2.4) * (R + 2.4) - w * w)));
            clear(u, E0, w, u, E0 + out, w);
            for (int y = in; y <= out; y++) set(u, E0 + y, w, WALL);
        }
        // the half sun, in the wall that looks east
        for (int w = -R; w <= R; w++) for (int y = 0; y < vault(w); y++) {
            double d = Math.hypot(w, y - 9);
            boolean open = y >= 9 && d < 13.5 || y < 9 && Math.abs(w) < 4;
            if (!open) set(EAST, E0 + y, w, WALL);
            if (y >= 9 && d >= 13.5 && d < 15) set(EAST, E0 + y, w, GOLD);
        }
        for (int w = -14; w <= 14; w++) set(EAST, E0 + 8, w, GOLD);
    }

    private void court() {
        for (int w = -R - 2; w <= R + 2; w += R * 2 + 4) box(EAST, E0, w, GATE, E0 + 5, w, WALL);
        box(GATE, E0, -R - 2, GATE, E0 + 5, R + 2, WALL);
        int top = ground(GATE + 2, 0) + 1;
        clear(GATE - 6, E0, -3, GATE, E0 + 9, 3);
        flight(GATE - (top - E0), E0, -3, E, top - E0, 7, TRIM, true);
        box(GATE, E0 - 1, -3, GATE, top - 1, 3, WALL);
    }

    private void chair() {
        for (int k = 0; k < 3; k++) box(WEST + 1, E0 + k, -5 + k, WEST + 7 - k, E0 + k, 5 - k, TRIM);
        spot("chair amaranth", WEST + 3, E0 + 3, 0, E);
    }

    /** Down to the beach, as straight as the light comes up it. */
    private void down() {
        for (int n = 0; n < 40; n++) {
            int u = EDGE - 1 - n, y = E0 - 1 - n, low = 0;
            for (int w = -6; w <= 6; w++) low = Math.max(low, ground(u, w));
            if (y <= Math.max(low, 62)) break;
            claim(u, -8, u, 8);
            for (int w = -6; w <= 6; w++) {
                boolean side = Math.abs(w) == 6;
                clear(u, y + 1, w, u, y + 6, w);
                if (side) set(u, y + 1, w, TRIM, Form.STAIR_E);
                set(u, y, w, TRIM, side ? Form.FULL : Form.STAIR_E);
                footing(u, y - 1, w, WALL);
            }
        }
    }

    /** The sun has not moved, so the shadows have not either, and somebody has let them into the floor. */
    private void shadows() {
        for (int w = -R - 1; w <= R + 1; w++) for (int u = EDGE; u < GATE; u++) {
            if (!empty(u, E0, w) || get(u, E0 - 1, w) != Vox.IVORY) continue;
            if (Light.reach(v, x(u, w) + .5, E0 + .02, z(u, w) + .5, Light.EVENING, 200) < .5) set(u, E0 - 1, w, Vox.DUSK);
        }
    }
}
