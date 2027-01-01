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
    /** The hall inside: west and east end, and half as wide. The terrace: how far out, and how far north; the court's far end; where the middle of the beach stair is. */
    private static final int WEST = -18, EAST = 20, R = 19, EDGE = -29, NORTH = -13, GATE = 46, DOWN = -4;
    private static final Mix WALL = Mix.of(Vox.IVORY), TRIM = Mix.of(Vox.IVORY_TRIM), GOLD = Mix.of(Vox.GILT);

    Evenhall(Country c) {
        super(c, 118, 588, 0);
    }

    void build() {
        ground();
        hall();
        columns();
        screen();
        court();
        gate();
        garden();
        shoes();
        chair();
        stones();
        supper();
        child();
        terrace();
        down();
        outside();
        shadows();
        nobody();
        mark("seat amaranth", 4.5, E0, .5, E, 14);
        mark("door evenhall", GATE + 3.5, stand(GATE + 3, 0), .5, W, 0);
        mark("sight evenhall", GATE - 2.5, E0, 4.5, W, 0);
    }

    private void ground() {
        grade(-8, -R - 3, GATE, R + 3, E0 - 1, 5);
        claim(WEST, -R - 2, GATE + 4, R + 5);
        claim(EDGE - 2, NORTH - 1, WEST, R + 3);
        // where the cliff falls away the floor stands on the rock below with its own feet. The old path to the beach goes round the corner of it
        for (int w = -R - 2; w <= R + 2; w++) for (int u = EDGE; u < -7; u++) {
            if (u < WEST && w < NORTH) continue;
            clear(u, E0, w, u, E0 + 34, w);
            footing(u, E0 - 1, w, WALL);
        }
        for (int w = -R - 2; w <= R + 2; w++) for (int u = EDGE; u <= GATE; u++) if (u >= WEST || w >= NORTH) set(u, E0 - 1, w, WALL);
    }

    // ---- the hall

    /** A half round vault from end to end, and both its ends as open as they can be. */
    private static int vault(int w) {
        return 9 + (int) Math.round(Math.sqrt(Math.max(0, (R + .4) * (R + .4) - w * w)));
    }

    private static boolean bay(int u) {
        return Math.floorMod(u - WEST - 2, 7) == 0;
    }

    private void hall() {
        for (int u = WEST; u <= EAST; u++) for (int w = -R - 2; w <= R + 2; w++) {
            int in = Math.abs(w) > R ? 0 : vault(w), out = 11 + (int) Math.round(Math.sqrt(Math.max(0, (R + 2.4) * (R + 2.4) - w * w)));
            boolean end = u < WEST + 2 || u > EAST - 1;
            clear(u, E0, w, u, E0 + out + 2, w);
            for (int y = in; y <= out; y++) set(u, E0 + y, w, end || bay(u) ? TRIM : WALL);
            // each bay has its rib, and a thread of gold runs along under the middle of them
            if (bay(u) && in > 9) set(u, E0 + in - 1, w, TRIM);
            if (w == 0 && in > 0) set(u, E0 + in, w, GOLD);
            if (end && in > 0 && u < 0) set(u, E0 + in, w, GOLD);
            if ((bay(u) || end) && out > 11) set(u, E0 + out + 1, w, TRIM, Form.SLAB);
            if (w == 0) set(u, E0 + out + 1, w, GOLD, Form.PILLAR);
            // and round both mouths a moulding that stands out
            if (end && (u == WEST || u == EAST)) for (int y = 7; y <= out; y++) if (y < 12 ? Math.abs(w) > R : Math.hypot(w, y - 11) > R + .6) set(u + (u < 0 ? -1 : 1), E0 + y, w, TRIM);
            if (Math.abs(w) == R) {
                set(u, E0, w, TRIM);
                set(u, E0 + 9, w, GOLD, w < 0 ? Form.STAIR_N : Form.STAIR_S);
                set(u, E0 + 8, w, TRIM, w < 0 ? Form.OVER_N : Form.OVER_S);
            }
        }
    }

    private void column(int u, int w, int top) {
        for (int y = 0; y < top; y++) for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) {
            boolean corner = a != 0 && b != 0;
            if (corner && y > 0 && y < top - 1) continue;
            set(u + a, E0 + y, w + b, y == 1 || y == top - 2 ? GOLD : y == 0 || y == top - 1 ? TRIM : WALL);
        }
    }

    private void columns() {
        for (int u = WEST + 2; u < EAST; u += 7) for (int s = -1; s <= 1; s += 2) {
            column(u, s * 16, vault(17) - 1);
            // from one to the next a cloth that has never been taken down to be washed
            if (u + 7 < EAST) banner(u + 3, E0 + 16, s * (R - 1), s < 0 ? N : S, 13);
        }
    }

    /** The side that looks east is their arms, as large as they could build them: half a sun on its two lines. What shines through is the sky behind. */
    private void screen() {
        for (int w = -R; w <= R; w++) for (int y = 0; y < vault(w); y++) {
            double d = Math.hypot(w, y - 10);
            if (y >= 10 && d < 15.6) continue;
            if (y < 6) continue;
            set(EAST, E0 + y, w, y == 9 || y == 6 || y > 9 && d < 17 ? GOLD : WALL);
            if (y == 9 || y == 6) set(EAST + 1, E0 + y, w, GOLD, Form.SLAB);
        }
        for (int w = 5; w <= R; w += 5) for (int s = -1; s <= 1; s += 2) for (int y = 0; y < 6; y++) {
            for (int b = 0; b < 2; b++) set(EAST, E0 + y, s * (w + b > R ? R : w + b), y == 0 || y == 5 ? TRIM : WALL);
        }
    }

    // ---- the court before it

    private void court() {
        for (int s = -1; s <= 1; s += 2) for (int u = EAST + 1; u <= GATE; u++) {
            int w = s * (R + 2);
            box(u, E0, w, u, E0 + 6, w, WALL);
            set(u, E0, w - s, TRIM);
            set(u, E0 + 7, w, TRIM, Form.SLAB);
            if ((u - EAST) % 6 == 3) {
                box(u, E0, w - s, u, E0 + 6, w - s, TRIM);
                set(u, E0 + 7, w, TRIM);
                set(u, E0 + 8, w, GOLD, Form.PILLAR);
            }
        }
        for (int w = -R - 2; w <= R + 2; w++) {
            box(GATE, E0, w, GATE, E0 + 7, w, WALL);
            set(GATE, E0 + 8, w, TRIM, Form.SLAB);
        }
        // two sheets of water that nothing has ever fallen into
        for (int s = -1; s <= 1; s += 2) for (int u = EAST + 5; u <= GATE - 6; u++) for (int w = 5; w <= 12; w++) {
            boolean rim = u == EAST + 5 || u == GATE - 6 || w == 5 || w == 12;
            set(u, E0 - 2, s * w, WALL);
            set(u, E0 - 3, s * w, WALL);
            set(u, E0 - 1, s * w, rim ? TRIM : Mix.of(Vox.WATER));
        }
    }

    /** There is no lintel over it, so that from the top of the steps one sees the whole of their sun with the other one in it. */
    private void gate() {
        clear(GATE - 1, E0, -5, GATE + 1, E0 + 9, 5);
        for (int s = -1; s <= 1; s += 2) {
            box(GATE - 1, E0, s * 6, GATE + 1, E0 + 9, s * 8, WALL);
            box(GATE - 1, E0, s * 6, GATE + 1, E0, s * 8, TRIM);
            box(GATE - 1, E0 + 9, s * 6, GATE + 1, E0 + 9, s * 8, TRIM);
            box(GATE - 1, E0 + 7, s * 6, GATE + 1, E0 + 7, s * 8, GOLD);
            box(GATE, E0 + 10, s * 6, GATE, E0 + 10, s * 8, GOLD);
            set(GATE, E0 + 11, s * 7, GOLD, Form.SLAB);
            banner(GATE + 2, E0 + 9, s * 7, W, 7);
            for (int y = 0; y < 5; y++) for (int u = GATE - 5; u < GATE - 1; u++) set(u, E0 + y, s * 6, y == 1 || y == 4 ? Vox.GILT : Vox.CLOTH_CREAM, s < 0 ? Form.FLAT_S : Form.FLAT_N);
        }
        // the land is higher outside, and one comes down to them
        boolean there = false;
        for (int u = GATE + 1, y = E0 - 1; u < GATE + 20 && !there; u++) {
            if (u > GATE + 3) y++;
            there = y >= ground(u + 1, 0) && y >= ground(u + 1, 3) && y >= ground(u + 1, -3);
            claim(u, -9, u + 3, 9);
            for (int w = -8; w <= 8; w++) {
                if (u < GATE + 2 && Math.abs(w) > 5) continue;
                boolean side = Math.abs(w) > 6;
                if (side && !there && ground(u, w) > y + 1) {
                    // the bank stands on a wall of its own at either side
                    if (Math.abs(w) == 7) {
                        int g = ground(u, w);
                        box(u, E0 - 1, w, u, g, w, WALL);
                        set(u, g + 1, w, TRIM, Form.SLAB);
                    }
                    continue;
                }
                clear(u, y + 1, w, u, Math.max(y + 7, ground(u, w)), w);
                footing(u, y, w, WALL);
                set(u, y, w, TRIM, u > GATE + 3 && !side ? Form.STAIR_E : Form.FULL);
            }
            if (there) for (int s = -1; s <= 1; s += 2) urn(u, y + 1, s * 7);
        }
        claim(GATE, -8, GATE + 30, 8);
    }

    private static final Vox[] BED = {Vox.DAISY, Vox.POPPY, Vox.DAISY, Vox.BELLFLOWER};

    /** They have had time to get it right, and then they have had more time. */
    private void garden() {
        for (int s = -1; s <= 1; s += 2) {
            for (int u = EAST + 4; u < GATE - 4; u++) for (int w = 15; w <= 18; w++) {
                boolean rim = w == 15;
                if (rim) set(u, E0, s * w, TRIM, Form.SLAB);
                else {
                    set(u, E0 - 1, s * w, Vox.MEADOW);
                    if (get(u, E0, s * w) == AIR) set(u, E0, s * w, BED[(u + w * 2) & 3]);
                }
            }
            for (int u = EAST + 6; u < GATE - 4; u += 6) {
                int w = s * 17;
                set(u, E0 - 1, w, Vox.MEADOW);
                set(u, E0, w, Vox.PINE_BARK, Form.POST);
                for (int y = 1; y < 8; y++) {
                    double r = y < 2 ? 1.1 : 1.5 - (y - 2) * .22;
                    for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) if (dist(a, b) <= r) set(u + a, E0 + y, w + b, Vox.YEW_LEAF);
                }
            }
            for (int u = EAST + 3; u <= GATE - 4; u += 19) urn(u, E0, s * 3);
        }
    }

    private static final Vox[] WORN = {Vox.LEATHER, Vox.SACK, Vox.LEATHER, Vox.CLOTH_BLACK, Vox.LEATHER, Vox.CLOTH_GREEN, Vox.LEATHER};

    /** What they came in: nobody has been cold since, or gone anywhere. The sticks are from those who had to be helped up the steps. */
    private void shoes() {
        for (int s = -1; s <= 1; s += 2) for (int w = 10; w <= 18; w++) {
            for (int k = 0; k < 3; k++) if (pick(9, w, k, s) > 0) set(GATE - 1 - k, E0, s * w, WORN[pick(7, w, k + 7, s)], Form.BOOTS);
            set(GATE - 1, E0 + 3, s * w, Vox.TIMBER_LIE, Form.SHELF_E);
            int l = pick(7, w, 3, s);
            if (l < 5) for (int h = 1; h < 3; h++) set(GATE - 1, E0 + h, s * w, l == 0 ? Vox.CLOTH_BLUE : l == 1 ? Vox.CLOTH_GREEN : l == 2 ? Vox.CLOTH_RED : l == 3 ? Vox.SACK : Vox.LEATHER, Form.FLAT_E);
            if (l == 5) for (int h = 0; h < 3; h++) set(GATE - 1, E0 + h, s * w, Vox.OAK_WOOD, Form.ROD);
        }
        spot("shoes evenhall", GATE - 5, E0, 14, E);
    }

    private void urn(int u, int y, int w) {
        set(u, y, w, TRIM, Form.THICK);
        set(u, y + 1, w, GOLD, Form.THICK);
        set(u, y + 2, w, Vox.POTTED);
    }

    // ---- who lives there

    /** Half a sun of gold, with its back to the whole one. */
    private void chair() {
        for (int k = 0; k < 3; k++) for (int b = -6 + k; b <= 6 - k; b++) for (int a = -18 + k; a <= -11 - k; a++) {
            boolean edge = a == -11 - k, side = Math.abs(b) == 6 - k;
            set(a, E0 + k, b, TRIM, edge ? Form.STAIR_W : side ? b < 0 ? Form.STAIR_S : Form.STAIR_N : Form.FULL);
        }
        // their sun is made of rings, and has no rays
        for (int b = -6; b <= 6; b++) for (int y = 0; y <= 6; y++) {
            double d = Math.hypot(b, y);
            if (d < 6.5) set(-17, E0 + 2 + y, b, d > 2.7 && d < 4.3 ? TRIM : GOLD, d > 5.4 ? Form.WALL_W : Form.FULL);
            if (d < 2.7) set(-18, E0 + 2 + y, b, GOLD, Form.WALL_E);
        }
        for (int b = -1; b <= 1; b++) {
            set(-15, E0 + 3, b, Mix.of(Vox.CLOTH_GOLD), Form.SLAB);
            set(-16, E0 + 3, b, TRIM);
            set(-16, E0 + 4, b, Vox.CLOTH_GOLD, Form.WALL_W);
        }
        for (int s = -1; s <= 1; s += 2) set(-15, E0 + 3, s * 2, TRIM, Form.LAYER7);
        for (int u = -13; u < -7; u++) for (int b = -1; b <= 1; b++) if (u > -11) add(u, E0, b, Vox.CLOTH_GOLD, Form.LAYER1);
        mark("chair amaranth", -14.3, E0 + 3.5, .5, E, 0);
    }

    /** Four short pillars on the open floor, for lamps, when there was a use for lamps. They are where there is any shade. */
    private void stones() {
        for (int a = -1; a <= 9; a += 10) for (int b = -6; b <= 5; b += 11) {
            box(a, E0, b, a + 1, E0 + 4, b + 1, WALL);
            box(a, E0, b, a + 1, E0, b + 1, TRIM);
            box(a, E0 + 3, b, a + 1, E0 + 3, b + 1, GOLD);
            box(a, E0 + 5, b, a + 1, E0 + 5, b + 1, TRIM, Form.SLAB);
        }
        spot("mirror 1", 15, E0, 0, W);
        spot("mirror 2", 1, E0, 11, N);
        spot("mirror 3", 1, E0, -11, S);
    }

    /** A supper for twelve, laid once. It is still warm. */
    private void supper() {
        int w = -18;
        for (int u = -7; u <= 11; u++) {
            if (bay(u)) continue;
            set(u, E0, w, Vox.CLOTH_CREAM, Form.FULL);
            int k = Math.floorMod(u, 7);
            if (k == 1 || k == 5) set(u, E0 + 1, w, Vox.GILT, Form.PLACE);
            else if (k == 2 || k == 6) set(u, E0 + 1, w, Vox.LOAVES, Form.LAYER3);
            else if (k == 3) set(u, E0 + 1, w, Vox.POTTED);
            else set(u, E0 + 1, w, Vox.GILT, Form.CUP);
            if (k % 2 == 1) set(u, E0, w + 1, Vox.GILT, Form.CHAIR_S);
        }
        // and the glass that used to say how long one sat
        int u = 15;
        box(u - 2, E0, w + 1, u + 2, E0, w + 1, TRIM, Form.LAYER5);
        box(u - 2, E0, w, u + 2, E0, w, TRIM);
        set(u - 2, E0 + 1, w, Vox.GILT, Form.WALL_W);
        set(u - 1, E0 + 1, w, Vox.STAIN_GOLD, Form.THICK);
        set(u, E0 + 1, w, Vox.GILT, Form.BEAM_X);
        set(u + 1, E0 + 1, w, Vox.STAIN_GOLD, Form.THICK);
        set(u + 2, E0 + 1, w, Vox.GILT, Form.WALL_E);
        spot("glass evenhall", u, E0, w + 2, N);
    }

    /** One of them has been seven for eleven years. Every sleep they stand him against the post, and cut the notch where it was. */
    private void child() {
        int w = 18, u = 8;
        set(u, E0, w, Vox.CLOTH_CREAM, Form.LAYER5);
        set(u - 1, E0, w, Vox.CLOTH_GOLD, Form.SLAB);
        set(u + 1, E0, w, Vox.GILT, Form.WALL_E);
        set(u - 3, E0, w, Vox.TIMBER, Form.POST);
        set(u - 3, E0 + 1, w, Vox.TALLY, Form.THICK);
        set(u - 3, E0 + 2, w, Vox.TIMBER, Form.POST);
        set(u - 3, E0 + 3, w, Vox.GILT, Form.POT);
        spot("post evenhall", u - 3, E0, w - 1, S);
        set(u - 1, E0, w - 2, Vox.LEATHER, Form.BOOTS);
        set(u + 3, E0, w, Vox.PLANK, Form.STOOL);
        set(u + 4, E0, w, Vox.BOOKS, Form.LOW);
        for (int k = 0; k < 2; k++) {
            set(-9 + k * 4, E0, w, Vox.GILT, Form.CHAIR_S);
            set(-7, E0, w, Vox.PLANK, Form.TABLE);
        }
        set(-7, E0 + 1, w, Vox.CHECKER, Form.LAYER1);
    }

    // ---- the side to the sea

    private void terrace() {
        for (int w = NORTH; w <= R + 2; w++) rail(EDGE, w, w - NORTH);
        for (int u = EDGE + 1; u < WEST; u++) {
            rail(u, NORTH, u);
            rail(u, R + 2, u);
        }
        // a dial with one hour on it
        int u = -25, w = 10;
        ring(u, E0 - 1, w, 4.4, 3.5, TRIM, Form.FULL);
        set(u + 4, E0 - 1, w + 1, GOLD);
        set(u, E0, w, TRIM);
        set(u, E0 + 1, w, GOLD, Form.PILLAR);
        set(u, E0 + 2, w, GOLD, Form.POST);
        set(u, E0 + 3, w, GOLD, Form.ROD);
        spot("dial evenhall", u + 3, E0, w, W);
    }

    private void rail(int u, int w, int n) {
        boolean post = Math.floorMod(n, 5) == 0;
        set(u, E0, w, TRIM, post ? Form.FULL : Form.PILLAR);
        set(u, E0 + 1, w, TRIM, post ? Form.FULL : Form.SLAB);
        if (post && Math.floorMod(n, 10) == 0) {
            set(u, E0 + 2, w, Vox.POTTED);
        }
    }

    /** Down to the beach, as straight as the light comes up it. */
    private void down() {
        for (int w = DOWN - 4; w <= DOWN + 4; w++) clear(EDGE, E0, w, EDGE, E0 + 3, w);
        for (int s = -1; s <= 1; s += 2) {
            box(EDGE, E0, DOWN + s * 5, EDGE, E0 + 2, DOWN + s * 5, TRIM);
            set(EDGE, E0 + 3, DOWN + s * 5, GOLD, Form.THICK);
            set(EDGE, E0 + 4, DOWN + s * 5, Vox.POTTED);
        }
        for (int n = 0; n < 40; n++) {
            int u = EDGE - 1 - n, y = E0 - 1 - n, low = 0;
            for (int w = DOWN - 5; w <= DOWN + 5; w++) low = Math.max(low, ground(u, w));
            if (y <= Math.max(low, 62)) break;
            claim(u, DOWN - 7, u, DOWN + 7);
            for (int w = DOWN - 5; w <= DOWN + 5; w++) {
                boolean side = Math.abs(w - DOWN) == 5;
                clear(u, y + 1, w, u, y + 6, w);
                if (side) set(u, y + 1, w, TRIM, Form.STAIR_E);
                set(u, y, w, TRIM, side ? Form.FULL : Form.STAIR_E);
                footing(u, y - 1, w, WALL);
            }
        }
    }

    /** What one sees of it from the lighthouse, the sea and the beach. */
    private void outside() {
        for (int s = -1; s <= 1; s += 2) for (int u = WEST; u <= EAST; u++) {
            int w = s * (R + 3), g = ground(u, w);
            if (g > E0 + 8) continue;
            if (bay(u) || bay(u - 1)) {
                for (int y = Math.max(40, g); y < E0 + 12; y++) set(u, y, w, TRIM);
                set(u, E0 + 12, w, GOLD, s < 0 ? Form.STAIR_S : Form.STAIR_N);
            } else set(u, E0 + 11, w, TRIM, Form.SLAB_TOP);
        }
        for (int w = NORTH; w <= R + 2; w++) {
            if (Math.abs(w - DOWN) < 7) continue;
            set(EDGE - 1, E0 - 1, w, TRIM, Form.SLAB_TOP);
            set(EDGE, E0 - 1, w, GOLD);
            if (Math.floorMod(w - NORTH, 5) == 0) for (int y = E0 - 2; y > 30 && !solid(EDGE - 1, y, w); y--) set(EDGE - 1, y, w, TRIM);
        }
    }

    /** The sun has not moved, so the shadows have not either, and somebody has let them into the floor. */
    private void shadows() {
        for (int w = -R - 1; w <= R + 1; w++) for (int u = EDGE; u < GATE + 1; u++) {
            if (get(u, E0, w).opaque() && v.cell(x(u, w), E0, z(u, w)) >> 8 == 0 || get(u, E0 - 1, w) != Vox.IVORY) continue;
            if (Light.reach(v, x(u, w) + .5, E0 + .02, z(u, w) + .5, Light.EVENING, 200) < .5) set(u, E0 - 1, w, Vox.DUSK);
        }
    }

    /** Two of them have gone. Nobody thought of taking up the floor. */
    private void nobody() {
        for (int[] p : new int[][]{{-25, -1}, {-24, -1}, {-23, 0}, {-22, 0}, {-21, 0}, {-25, 2}, {-24, 2}, {-23, 3}}) set(p[0], E0 - 1, p[1], Vox.DUSK);
        spot("shade evenhall", -26, E0, 0, E);
    }
}
