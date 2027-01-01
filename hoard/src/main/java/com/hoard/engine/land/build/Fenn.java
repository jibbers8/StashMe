package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * Lord Fenn's court, under the drowned village. His house went down with everybody in it, and further than the rest, and it has gone on being his house. One goes
 * in by the top of his gate tower, which still looks out of the water, and down a stair the water does not come into. Nobody has told it not to. In the ceiling
 * of the hall there is a round hole with the whole pond standing over it, and what daylight he has comes down through that.
 */
final class Fenn extends Home {
    /** What one stands on in the court, and where the stone over it begins; the level of the planks outside. */
    private static final int FLOOR = 40, ROOF = 54, TOP = 63;
    /** The hall, in the country's own numbers, and the middle of the hole. */
    private static final int X0 = 396, Z0 = 755, X1 = 428, Z1 = 775, MID = 765;
    private static final double EX = 413.8, EZ = 766, WIDE = 4.6;
    private final Mix stone = Mix.PALE.damp(Vox.PALE_MOSS, FLOOR, 9), trim = Mix.PALE_TRIM, floor = Mix.FLAGS.worn(Vox.MOSSTONE, .3);

    Fenn(Country c) {
        super(c, 0, 0, 0);
    }

    void build() {
        box(X0 - 3, FLOOR - 3, Z0 - 3, X1 + 2, ROOF + 1, Z1 + 3, stone);
        clear(X0, FLOOR, Z0, X1, ROOF - 1, Z1);
        for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
            double d = Math.hypot(x + .5 - EX, z + .5 - EZ);
            set(x, FLOOR - 1, z, d > 5 && d < 6.1 ? trim : Math.abs(z - MID) < 2 && d > 5 ? Mix.of(Vox.CHECKER) : floor);
        }
        pillars();
        eye();
        highSeat();
        feast();
        waiting();
        tower();
        silt();
        mark("seat fenn", 412.5, FLOOR, 765.5, E, 11);
    }

    /** Two rows of them, with ribs across from one to the other, and a window behind each pair that looks at nothing but water. */
    private void pillars() {
        for (int x = 400; x <= 424; x += 6) {
            for (int s = -1; s <= 1; s += 2) {
                int z = MID + s * 7;
                box(x - 1, FLOOR, z - 1, x + 1, FLOOR, z + 1, trim, Form.SLAB);
                box(x, FLOOR, z, x, ROOF - 1, z, stone);
                set(x, FLOOR + 1, z, trim);
                for (int k = 0; k < 4; k++) {
                    for (int h = 1; h < 9; h++) set(x + DU[k], FLOOR + h, z + DW[k], trim, h == 1 ? STAIR[k ^ 2] : Form.POST);
                    set(x + DU[k], FLOOR + 9, z + DW[k], trim, OVER[k ^ 2]);
                }
                box(x - 1, FLOOR + 10, z - 1, x + 1, FLOOR + 10, z + 1, trim);
                // the rib springs inwards, and the other way to the wall
                for (int k = 1; k < 7; k++) {
                    int up = FLOOR + 10 + (k > 3 ? 3 : k);
                    set(x, up, z - s * k, trim, k < 4 ? OVER[s > 0 ? S : N] : Form.FULL);
                    for (int h = up + 1; h < ROOF; h++) set(x, h, z - s * k, trim);
                }
                for (int k = 1; k < 4; k++) {
                    set(x, FLOOR + 10 + k, z + s * k, trim, OVER[s > 0 ? N : S]);
                    for (int h = FLOOR + 11 + k; h < ROOF; h++) set(x, h, z + s * k, trim);
                }
            }
            set(x, ROOF - 1, MID, trim);
            if (x == 418 || x == 424) for (int s = -1; s <= 1; s += 2) banner("sallows", x + 1, FLOOR + 9, MID + s * 7, W, 5);
            for (int s = -1; s <= 1; s += 2) {
                set(x, FLOOR + 6, MID + s * 4, Vox.STAIN_GREEN, Form.LAMP_HUNG);
                for (int h = FLOOR + 7; h < ROOF && empty(x, h, MID + s * 4); h++) set(x, h, MID + s * 4, Vox.IRON_COLD, Form.ROD);
            }
        }
        for (int x = 403; x <= 421; x += 6) for (int s = -1; s <= 1; s += 2) lancet(s < 0 ? x - 1 : x + 1, FLOOR + 3, s < 0 ? Z0 - 1 : Z1 + 1, 3, 8, s < 0 ? N : S, 1, Vox.STAIN_GREEN, trim);
    }

    /** The water is held up by nothing one can see. */
    private void eye() {
        for (int z = 760; z <= 772; z++) for (int x = 406; x <= 421; x++) {
            double d = Math.hypot(x + .5 - EX, z + .5 - EZ);
            if (d > WIDE + 1.2) continue;
            if (d > WIDE) {
                box(x, ROOF - 1, z, x, ROOF + 1, z, trim);
                continue;
            }
            clear(x, ROOF - 1, z, x, ROOF - 1, z);
            // some of the glass is still in it
            boolean lead = Math.floorMod((int) Math.round(Math.atan2(z + .5 - EZ, x + .5 - EX) * 4 / Math.PI), 2) == 0 && d > 1.5;
            if (lead && luck(x, 64, z) < .8) set(x, ROOF, z, d > 3 ? Vox.STAIN_BLUE : Vox.STAIN_GREEN, Form.LAYER1);
            else set(x, ROOF, z, Vox.BARRIER);
            for (int y = ROOF + 1; y < 63; y++) set(x, y, z, Vox.WATER);
            if (v.vox(x, 63, z) != AIR && v.vox(x, 63, z).look != Vox.Look.NONE) set(x, 63, z, AIR);
        }
        // (the lamp that stood on the planks here has gone down with them)
        clear(414, 63, 761, 414, 67, 762);
        // and the willow on the bank has come through the ceiling to see
        for (int i = 0; i < 40; i++) {
            double a = i * 2.4;
            int x = (int) Math.floor(EX + Math.cos(a) * (5.6 + luck(i, 1, 1) * 2.5)), z = (int) Math.floor(EZ + Math.sin(a) * (5.6 + luck(i, 2, 1) * 2.5)), top = ROOF - 1;
            while (top > ROOF - 4 && !empty(x, top, z)) top--;
            if (empty(x, top, z)) root(x, top, z, 1 + pick(5, i, 3, 1));
        }
    }

    private void root(int x, int top, int z, int many) {
        for (int k = 0; k < many; k++) if (empty(x, top - k, z)) set(x, top - k, z, Vox.WILLOW_BARK, k > 1 ? Form.twig(k == many - 1 ? 1 : 3) : Form.limb(3));
        else return;
    }

    /** His own boat, stood on its end, with his sign over it in silver. */
    private void highSeat() {
        for (int i = 0; i < 2; i++) {
            int a = X0 + 5 - i * 2, half = 5 - i * 2;
            box(X0, FLOOR + i, MID - half, a, FLOOR + i, MID + half, trim);
            box(a + 1, FLOOR + i, MID - half, a + 1, FLOOR + i, MID + half, trim, Form.STAIR_W);
            box(X0, FLOOR + i, MID - half - 1, a, FLOOR + i, MID - half - 1, trim, Form.STAIR_S);
            box(X0, FLOOR + i, MID + half + 1, a, FLOOR + i, MID + half + 1, trim, Form.STAIR_N);
            set(a + 1, FLOOR + i, MID - half - 1, trim, Form.CORNER_SW);
            set(a + 1, FLOOR + i, MID + half + 1, trim, Form.CORNER_NW);
        }
        int y = FLOOR + 2;
        for (int h = 0; h < 7; h++) {
            set(X0 + 1, y + h, MID, Vox.BOARD_OLD, Form.WALL_W);
            if (h == 6) continue;
            for (int s = -1; s <= 1; s += 2) {
                set(X0 + 1, y + h, MID + s, Vox.BOARD_OLD, h < 5 ? Form.WALL_W : s < 0 ? Form.FLAT_W : Form.FLAT_W);
                if (h < 5) set(X0 + 1, y + h, MID + s * 2, Vox.PLANK_DARK, Form.THICK);
            }
        }
        set(X0 + 2, y, MID, Vox.CLOTH_GREEN, Form.SLAB);
        for (int s = -1; s <= 1; s += 2) {
            set(X0 + 2, y, MID + s, Vox.PLANK_DARK, Form.LAYER6);
            // his cloth, and a light that is not quite a candle's
            banner("sallows", X0, FLOOR + 12, MID + s * 7, W, 9);
            lampOf(X0 + 2, y, MID + s * 3);
        }
        // a round window behind him, and the water behind that
        for (int h = -6; h <= 6; h++) for (int w = -6; w <= 6; w++) {
            double d = dist(w, h);
            if (d > 5.7) continue;
            if (d > 4.7) set(X0 - 1, FLOOR + 7 + h, MID + w, trim);
            else if (FLOOR + 7 + h > FLOOR + 1) set(X0 - 1, FLOOR + 7 + h, MID + w, d > 3.2 ? Vox.STAIN_BLUE : Vox.STAIN_GREEN, Form.PANE_Z);
        }
        // one long eel, up the wall and over: up is 1, down 2, north 4, south 8
        int[][] eel = {{-3, 9, 8}, {-2, 9, 5}, {-2, 10, 10}, {-1, 10, 12}, {0, 10, 5}, {0, 11, 10}, {1, 11, 6}, {1, 10, 9}, {2, 10, 12}, {3, 10, 5}, {3, 11, 2}};
        for (int[] e : eel) set(X0, FLOOR + e[1], MID + e[0], Vox.IRON_COLD, Form.limb(e[2]));
        for (int z = MID - 5; z <= MID + 5; z++) if (Math.abs(z - MID) > 1 && luck(1, 65, z) < .7) {
            if (empty(X0 + 5, FLOOR + 1, z)) candles(X0 + 5, FLOOR + 1, z);
            if (Math.abs(z - MID) == 3) candles(X0 + 3, FLOOR + 2, z + (z < MID ? 1 : -1));
        }
        mark("fenn chair", X0 + 2.5, y, 765.5, E, 0);
    }

    private void lampOf(int x, int y, int z) {
        set(x, y, z, Vox.IRON_COLD, Form.POST);
        set(x, y + 1, z, Vox.IRON_COLD, Form.POST);
        set(x, y + 2, z, Vox.STAIN_GREEN, Form.LAMP);
    }

    /** Laid every night for nine years, and nobody has been hungry. */
    private void feast() {
        int n = 0;
        for (int s = -1; s <= 1; s += 2) {
            int z = MID + s * 9;
            for (int x = 401; x <= 425; x++) {
                if ((x - 400) % 6 == 0) continue;
                set(x, FLOOR, z - s, Vox.PLANK_DARK, Form.TABLE);
                set(x, FLOOR, z, Vox.PLANK_DARK, Form.BENCH_X);
                float l = luck(x, 7, z);
                if (l < .34) candles(x, FLOOR + 1, z - s);
                else if (l < .5) set(x, FLOOR + 1, z - s, Vox.BRASS, Form.LAYER1);
                else if (l < .58) set(x, FLOOR + 1, z - s, Vox.LOAVES, Form.LAYER2);
            }
            for (int x = 403; x <= 421; x += 6) mark("fenn court " + ++n, x + .5, FLOOR, MID + .5 - s * -9, s < 0 ? S : N, 0);
        }
        // punts hung up by their ends, with candles in
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? 403 : 420, z = i < 2 ? MID - 4 : MID + 3, y = FLOOR + 8 - i % 3 / 2;
            boat(x, y, z - 1 + (i < 2 ? -1 : 0), N, i % 2 == 0 ? Vox.PLANK_OLD : Vox.PLANK_DARK);
            for (int k = 0; k < 4; k += 3) for (int a = 0; a < 2; a++) {
                int zz = z - 1 + (i < 2 ? -1 : 0) + k;
                for (int h = y + 1; h < ROOF && empty(x + a, h, zz); h++) set(x + a, h, zz, Vox.IRON, Form.ROD);
            }
            for (int k = 1; k < 3; k++) for (int a = 0; a < 2; a++) if (luck(x + a, k, 91) < .8) candles(x + a, y + 1, z - 1 + (i < 2 ? -1 : 0) + k);
        }
    }

    /** Where one waits. There is always somebody before one. */
    private void waiting() {
        int x0 = 432, x1 = 439, z0 = 757, z1 = 773, top = FLOOR + 6;
        box(x0 - 2, FLOOR - 2, z0 - 1, x1 + 1, top + 2, z1 + 1, stone);
        clear(x0, FLOOR, z0, x1, top, z1);
        box(x0, FLOOR - 1, z0, x1, FLOOR - 1, z1, floor);
        box(x0, top, z0, x0, top, z1, trim, Form.OVER_W);
        box(x1, top, z0, x1, top, z1, trim, Form.OVER_E);
        arch(X1 + 1, FLOOR, MID - 2, 431, MID + 2, 7, false, trim, true);
        box(X1 + 1, FLOOR - 1, MID - 2, 431, FLOOR - 1, MID + 2, Mix.of(Vox.CHECKER));
        for (int z = z0 + 2; z < z1; z++) if (Math.abs(z - MID) != 4 && z != 765) set(x1, FLOOR, z, Vox.PLANK_DARK, Form.BENCH_Z);
        for (int z : new int[]{759, 761, 769, 771}) set(x0, FLOOR, z, Vox.PLANK_DARK, Form.BENCH_Z);
        // a clerk's table with everybody's name in the book
        set(x0 + 2, FLOOR, 770, Vox.PLANK_DARK, Form.TABLE);
        set(x0 + 3, FLOOR, 770, Vox.PLANK_DARK, Form.TABLE);
        set(x0 + 3, FLOOR + 1, 770, Vox.BOOKS, Form.LAYER2);
        candles(x0 + 2, FLOOR + 1, 770);
        chair(x0 + 3, FLOOR, 771, S);
        set(x1, FLOOR + 2, MID, Vox.STAIN_GREEN, Form.LAMP_HUNG);
        set(x1, FLOOR + 3, MID, Vox.IRON_COLD, Form.BEAM_X);
        lantern(x0 + 3, FLOOR + 4, 760);
        for (int i = 0; i < 3; i++) mark("fenn wait " + (i + 1), 437.5, FLOOR, 760.5 + i * 2, N, 0);
    }

    /** The top of it stands out of the pond beside the planks. */
    private void tower() {
        Home p = at(434, 752, 2);
        p.box(-3, FLOOR - 2, -3, 3, TOP + 6, 3, stone);
        for (int s = 0; s < 4; s++) p.box(DU[s] * 3 - DW[s] * 3, 56, DW[s] * 3 + DU[s] * 3, DU[s] * 3 - DW[s] * 3, TOP + 6, DW[s] * 3 + DU[s] * 3, trim);
        p.clear(-2, FLOOR, -2, 2, TOP + 5, 2);
        p.box(-1, TOP, -2, 2, TOP, 1, trim);
        p.winding(-2, -2, 2, 2, 1, FLOOR, TOP + 1, trim);
        p.box(-1, FLOOR, -1, 1, TOP, 1, stone);
        // out to the planks
        p.arch(0, TOP + 1, -4, 1, -2, 3, true, trim, false);
        p.box(-1, TOP, -6, 2, TOP, -3, Mix.PLANK_OLD);
        for (int a = -1; a <= 2; a += 3) {
            p.set(a, TOP + 1, -4, Vox.TIMBER, Form.POST);
            p.set(a, TOP + 2, -4, Vox.TIMBER, Form.POST);
        }
        p.set(-1, TOP + 3, -4, Vox.STAIN_GREEN, Form.LAMP);
        p.clear(-2, FLOOR, -5, -2, FLOOR + 2, -3);
        p.set(-2, FLOOR - 1, -4, Vox.FLAG);
        p.set(-2, FLOOR - 1, -3, Vox.FLAG);
        // it gets greener as one goes down
        for (int y = FLOOR + 4; y < TOP - 2; y += 3) for (int s = y / 3 % 4, h = 0; h < 2; h++) {
            p.set(DU[s] * 3, y + h, DW[s] * 3, Vox.STAIN_GREEN, s % 2 == 0 ? Form.WALL_S : Form.WALL_E);
        }
        for (int y = FLOOR + 3, s = 0; y < TOP - 1; y += 3, s++) p.candles(DU[s % 4], y, DW[s % 4]);
        p.candles(1, TOP + 1, 1);
        p.roof(-3, -3, 3, 3, TOP + 7, true, 1.5, 1, true, 0, Mix.of(Vox.SLATES, Vox.SLATES_B).worn(Vox.SLATES_MOSS, .7), Mix.PLANK_OLD, null);
        for (int s = 0; s < 4; s++) if (s != 0) p.lancet(s == E ? 3 : s == W ? -3 : 0, TOP + 3, s == S ? 3 : 0, 1, 2, s, 1, s == S ? Vox.STAIN_GREEN : null, trim);
        // (limbs do not turn with the rest)
        p.set(0, TOP + 13, 0, Vox.IRON_COLD, Form.limb(3));
        p.set(0, TOP + 14, 0, Vox.IRON_COLD, Form.limb(2 | 16));
        p.set(1, TOP + 14, 0, Vox.IRON_COLD, Form.limb(32 | 1));
        p.set(1, TOP + 15, 0, Vox.IRON_COLD, Form.limb(2 | 16));
        p.set(2, TOP + 15, 0, Vox.IRON_COLD, Form.limb(32));
        mark("door fenn", 433.5, TOP + 1, 757.5, S, 0);
    }

    /** What nine years have left in the corners. */
    private void silt() {
        for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= 439; x++) {
            if (!empty(x, FLOOR, z) || !solid(x, FLOOR - 1, z) || get(x, FLOOR - 1, z) == Vox.CHECKER) continue;
            int wall = Math.min(Math.min(x - X0, Math.abs(X1 - x)), Math.min(z - Z0, Z1 - z));
            double much = 2.6 - wall * .9 + (luck(x / 3, 71, z / 3) - .5) * 3.4 + (luck(x, 72, z) - .5);
            if (much < .6) {
                if (luck(x, 73, z) < .03) set(x, FLOOR, z, Vox.PEBBLES, Form.FULL);
                continue;
            }
            if (much > 2.2 && luck(x, 74, z) < .3) set(x, FLOOR, z, luck(x, 75, z) < .5 ? Vox.GLOWCAP : Vox.SEDGE_TUFT, Form.FULL);
            else set(x, FLOOR, z, Vox.MUD, Form.layer((int) Math.min(3, much + .4)));
        }
    }
}
