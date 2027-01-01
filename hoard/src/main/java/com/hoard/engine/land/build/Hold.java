package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * Where sixty soldiers live who walked off the wall the third winter nobody paid them. They had houses once. The houses are somebody else's now, but each man
 * brought his front door, and they have set them in the bank behind the yard, one over another, like a street stood on end, where the last of the sun gets at
 * them. Only one opens. Round the rest of the yard is whatever was on the road: wagons on their sides, and the pews out of a church.
 */
final class Hold extends Home {
    /** The top of the yard, half as long and half as wide as it is, and how far the gate is from its middle. */
    private static final int Y = 99, U = 17, W0 = 16;
    private static final Vox[][] DOORS = {{Vox.DOOR_RED, Vox.DOOR_RED_TOP}, {Vox.DOOR_BLUE, Vox.DOOR_BLUE_TOP}, {Vox.DOOR_GREEN, Vox.DOOR_GREEN_TOP}, {Vox.DOOR_OCHRE, Vox.DOOR_OCHRE_TOP}, {Vox.DOOR_BARE, Vox.DOOR_BARE_TOP}};

    Hold(Country c) {
        super(c, 918, 525, 0);
    }

    void build() {
        yard();
        for (int s = 0; s < 4; s++) side(at(s == E ? U : s == W ? -U : 0, s == N ? -W0 : s == S ? W0 : 0, s), s == N || s == S ? U : W0, s);
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            footing(a * U, Y - 1, b * W0, Mix.of(Vox.DIRT));
            for (int h = 0; h < 9; h++) if (h < 5 || !empty(a * U, Y + h, b * W0)) set(a * U, Y + h, b * W0, Vox.TIMBER);
        }
        gate();
        dugout();
        wagon();
        bonfire(5, Y, 0);
        kettle();
        pews();
        tent(at(-7, -15, 0), 5, 1);
        perch(at(1, -15, 0), 1);
        tent(at(9, -15, 0), 5, 3);
        tent(at(-9, 15, 2), 4, 4);
        perch(at(0, 15, 2), 2);
        tent(at(8, 15, 2), 5, 5);
        bow();
        litter();
        mark("seat sorrel", -2.5, Y, .5, W, 11);
        mark("door sorrel", -U - 3.5, Y, .5, W, 0);
        spot("person picket", -U - 6, stand(-U - 6, 4), 4, W);
    }

    private void yard() {
        claim(-U - 3, -W0 - 1, U + 6, W0 + 1);
        claim(-U - 7, -3, -U, 5);
        // the track they have made to it from the road
        for (int i = 0; i <= 60; i++) {
            double t = i / 60.0, mu = -28 + 9 * t * t, mw = 20 - 19 * t;
            for (int b = -1; b <= 2; b++) for (int a = -1; a <= 2; a++) {
                int u = (int) Math.round(mu) + a, w = (int) Math.round(mw) + b;
                if (luck(u, 52, w) < .12 || !earth(v.cell(x(u, w), ground(u, w), z(u, w)))) continue;
                claim(u, w, u, w);
                set(u, ground(u, w), w, luck(u / 2, 53, w / 2) < .45 ? Vox.MUD : luck(u, 54, w) < .5 ? Vox.RUT : Vox.PATH);
            }
        }
        for (int w = -W0 - 7; w <= W0 + 7; w++) for (int u = -U - 9; u <= U + 2; u++) {
            double d = Math.hypot(Math.max(0, Math.max(-U - u, u - U)), Math.max(0, Math.abs(w) - W0));
            int g = ground(u, w);
            if (d > 0 && (g >= Y - 1 || d > 7)) continue;
            double t = d / 8;
            level(u, w, g, d == 0 ? Y - 1 : (int) Math.round(Y - 1 + (g - Y + 1) * t * t * (3 - 2 * t)));
            if (d > 2 || u > U) continue;
            double walked = dist(u + 2, w) / 15 + (luck(u / 2, 1, w / 2) - .5) * .5;
            set(u, Y - 1, w, walked < .75 ? Vox.MUD : walked < 1 ? Vox.PATH : Vox.DIRT);
        }
    }

    /** One side of it, seen from inside: t runs along, and everything less than 0 the other way is the country. */
    private void side(Home p, int half, int s) {
        for (int t = -half; t <= half; ) {
            int bank = bank(p, t);
            if (bank > 2) {
                street(p, t++, bank);
                continue;
            }
            int many = 0;
            while (many < 5 && t + many <= half && bank(p, t + many) < 3) many++;
            if (s == W && t <= 1 && t + many > -1) {
                // the gate goes here
                if (t < -2) many = -2 - t;
                else {
                    t = 3;
                    continue;
                }
            }
            if (many < 3) boards(p, t, many, bank);
            else switch (p.pick(3, t, 3, 0)) {
                case 0:
                    upset(p, t, many, bank);
                    break;
                case 1:
                    stacked(p, t, many, bank);
                    break;
                default:
                    boards(p, t, many, bank);
            }
            t += many;
        }
    }

    private int bank(Home p, int t) {
        return Math.max(p.ground(t, -1), p.ground(t, -2)) - Y + 1;
    }

    /** The bank, a column of it: earth and roots, with front doors let into it wherever there was room, each under its own lintel. */
    private void street(Home p, int t, int bank) {
        for (int h = 0; h < bank; h++) {
            p.set(t, Y + h, -1, Vox.DIRT);
            p.set(t, Y + h, 0, p.luck(t / 2, h / 2, 8) < .4 ? Vox.ROOTS : p.luck(t, h, 8) < .15 ? Vox.MOSSTONE : Vox.DIRT);
        }
        // no two columns have their doors at the same heights
        for (int h = p.pick(3, t, 41, 0) == 0 ? 1 : 0; h + 1 < bank; ) {
            boolean here = !door(p, t - 1, h) || p.luck(t, h, 42) < .35;
            if (!door(p, t, h)) {
                h++;
                continue;
            }
            Vox[] d = DOORS[p.pick(5, t, h + 20, 0)];
            p.set(t, Y + h, 0, d[0], Form.WALL_N);
            p.set(t, Y + h + 1, 0, d[1], Form.WALL_N);
            if (h + 2 < bank) p.set(t, Y + h + 2, 0, Vox.TIMBER_LIE);
            if (h == 0) p.add(t, Y, 1, Vox.PLANK_OLD, p.luck(t, 31, 0) < .5 ? Form.SLAB : Form.LAYER2);
            else {
                // a sill to stand on, if one could get there, and a light for whoever is at home
                p.add(t, Y + h - 1, 1, Vox.PLANK_OLD, Form.SLAB_TOP);
                if (here && p.luck(t, h, 43) < .4) p.candles(t, Y + h, 1);
            }
            h += 3;
        }
        if (p.luck(t, 33, 0) < .16 && bank > 3) {
            p.set(t, Y + 3, 1, Vox.TIMBER_LIE, Form.BEAM_Z);
            p.set(t, Y + 2, 1, Vox.LANTERN, Form.LAMP_HUNG);
        }
        // and along the top, so that nobody walks off it in the dark
        int top = Y + bank;
        for (int h = top; h < top + 2; h++) if (p.get(t, h, -1).look == Vox.Look.PLANT) p.set(t, h, -1, AIR);
        p.set(t, top, 0, Vox.PLANK_OLD, Form.RAIL_X);
        p.set(t, top + 1, 0, Vox.TIMBER_LIE, Form.BEAM_X);
    }

    /** Whether a door has its foot here. */
    private static boolean door(Home p, int t, int h) {
        return room(p, t, h) && !(room(p, t - 1, h) && p.luck(t, h / 3, 46) < .7);
    }

    private static boolean room(Home p, int t, int h) {
        return h >= 0 && p.luck(t, h / 3, 44) < .72 && (h % 3 == (p.luck(t / 2, h / 3, 45) < .5 ? 0 : 1));
    }

    private void boards(Home p, int t, int many, int bank) {
        for (int k = 0; k < many; k++) {
            int tall = Math.max(3, bank + 2) + p.pick(2, t + k, 5, 0);
            for (int h = 0; h < tall; h++) p.set(t + k, Y + h, 0, h < bank ? Vox.DIRT : Vox.BOARD_OLD, Form.FULL);
            if (k % 2 == 0) for (int h = 0; h < tall + 1; h++) p.set(t + k, Y + h, 1, Vox.TIMBER, Form.POST);
            p.footing(t + k, Y - 1, 0, Mix.of(Vox.DIRT));
        }
    }

    /** A wagon on its side: what was under it is towards us. */
    private void upset(Home p, int t, int many, int bank) {
        int y = Y + Math.max(0, bank);
        for (int k = 0; k < many; k++) {
            p.footing(t + k, y - 1, 0, Mix.of(Vox.DIRT));
            for (int h = 0; h < 3; h++) p.set(t + k, y + h, 0, h == 1 ? Vox.TIMBER_LIE : Vox.PLANK_OLD);
            p.set(t + k, y + 3, 0, Vox.PLANK_OLD, Form.SLAB);
        }
        for (int k = 0; k < many; k += many - 1) {
            p.set(t + k, y, 1, Vox.WHEEL, Form.FLAT_N);
            p.set(t + k, y + 2, 1, Vox.WHEEL, Form.FLAT_N);
        }
        p.set(t + many / 2, y + 1, 1, Vox.TIMBER, Form.ROD_Z);
    }

    private void stacked(Home p, int t, int many, int bank) {
        int y = Y + Math.max(0, bank);
        for (int k = 0; k < many; k++) {
            p.footing(t + k, y - 1, 0, Mix.of(Vox.DIRT));
            p.set(t + k, y, 0, Vox.SACK);
            for (int h = 1; h < 4; h++) p.set(t + k, y + h, 0, Vox.PLANK_DARK, h % 2 == 0 ? Form.PEW_S : Form.PEW_N);
        }
    }

    /** Two masts off a river barge and what they had for flags: their own coats, the wrong way out. */
    private void gate() {
        for (int s = -1; s <= 1; s += 2) {
            int w = s * 2;
            footing(-U, Y - 1, w, Mix.of(Vox.DIRT));
            for (int h = 0; h < 7; h++) set(-U, Y + h, w, h < 6 ? Vox.TIMBER : Vox.TIMBER, h < 5 ? Form.THICK : Form.POST);
            box(-U, Y, s * 3, -U, Y + 3, s * 3, Mix.BOARD_OLD);
            torch(-U - 1, Y + 2, w, E);
            // the leaves of it came off a barn
            for (int h = 0; h < 4; h++) for (int k = 1; k < 3; k++) set(-U + k, Y + h, w, h == 1 || h == 3 ? Vox.TIMBER_LIE : Vox.BOARD_OLD, s < 0 ? Form.FLAT_N : Form.FLAT_S);
        }
        for (int w = -3; w <= 3; w++) set(-U, Y + 5, w, Vox.TIMBER_LIE, Form.BEAM_Z);
        for (int w : new int[]{-1, 0, 1}) {
            set(-U, Y + 4, w, w == 0 ? Vox.CLOTH_RED : Vox.LINEN_RED, Form.PANE_Z);
            if (w == 0) set(-U, Y + 3, w, Vox.LINEN_RED, Form.PANE_Z);
        }
        // duckboards, over the worst of it
        for (int u = -U - 4; u < 1; u++) for (int w = 0; w < 2; w++) if (luck(u, 51, w) < .86 && empty(u, Y, w) && solid(u, Y - 1, w)) set(u, Y, w, Vox.PLANK_OLD, Form.LAYER1);
    }

    /** Behind the one door that opens: a bed, a strongbox with nothing in it, and more new candles than sixty men could burn in a year. */
    private void dugout() {
        int w0 = 3, w1 = 8;
        box(U + 1, Y - 1, w0 - 1, U + 7, Y + 3, w1 + 1, Mix.BOARD_OLD);
        clear(U + 2, Y, w0, U + 6, Y + 2, w1);
        for (int u = U + 2; u <= U + 6; u += 2) box(u, Y + 2, w0, u, Y + 2, w1, Vox.TIMBER_LIE, Form.SLAB_TOP);
        for (int u = U; u <= U + 1; u++) {
            clear(u, Y, 5, u, Y + 1, 5);
            set(u, Y - 1, 5, Vox.PLANK_OLD);
        }
        clear(U - 1, Y, 5, U - 1, Y + 2, 5);
        for (int h = 0; h < 2; h++) set(U - 1, Y + h, 6, DOORS[2][h], Form.FLAT_E);
        bed(U + 6, Y, 8, E, Vox.CLOTH_RED);
        set(U + 6, Y, 3, Vox.PLANK_DARK, Form.TABLE);
        set(U + 5, Y, 3, Vox.PLANK_DARK, Form.TABLE);
        candles(U + 6, Y + 1, 3);
        chair(U + 5, Y, 4, S);
        for (int k = 0; k < 3; k++) {
            set(U + 2 + k, Y, 8, Vox.CRATE);
            set(U + 2 + k, Y + 1, 8, Vox.WAX, k == 1 ? Form.FULL : Form.SLAB);
        }
        set(U + 2, Y, 7, Vox.WAX, Form.LAYER6);
        set(U + 6, Y, 5, Vox.IRON, Form.LOW);
        set(U + 7, Y + 1, 5, Vox.TALLY);
        set(U + 7, Y + 1, 6, Vox.TALLY);
        set(U + 7, Y + 1, 7, Vox.TALLY_END);
        spot("sorrel box", U + 4, Y, 5, E);
    }

    /** The pay wagon. They kept it. It was the only part of the pay that came. */
    private void wagon() {
        int u = 12;
        for (int w = -3; w <= 3; w++) for (int a = 0; a < 3; a++) {
            set(u + a, Y + 1, w, Vox.PLANK_DARK);
            if (a != 1 || w == -3) set(u + a, Y + 2, w, Vox.PLANK_DARK, a == 0 ? Form.WALL_W : a == 2 ? Form.WALL_E : Form.WALL_N);
            // the hood has fallen in at one end
            if (w > 1) continue;
            set(u + a, Y + 3, w, a == 1 ? AIR : w == 0 ? Vox.CANVAS_WET : Vox.CANVAS, a == 0 ? Form.WALL_W : a == 2 ? Form.WALL_E : Form.FULL);
            set(u + a, Y + 4, w, w == 0 ? Vox.CANVAS_WET : Vox.CANVAS, a == 0 ? Form.STAIR_E : a == 2 ? Form.STAIR_W : Form.FULL);
        }
        clear(u, Y + 2, 0, u, Y + 3, 1);
        for (int s = -1; s <= 1; s += 2) for (int a = 0; a < 3; a += 2) {
            set(u + a, Y, s * 2, Vox.WHEEL, a == 0 ? Form.FLAT_W : Form.FLAT_E);
            set(u + 1, Y, s * 2, Vox.TIMBER_LIE, Form.BEAM_X);
        }
        standard("rustwood", u + 1, Y + 2, 3, W, 6);
        candles(u + 1, Y + 2, -2);
        // where he sits
        box(u - 2, Y, -1, u - 1, Y, 1, Vox.PLANK_OLD, Form.LAYER2);
        set(u - 1, Y, 0, Vox.CLOTH_RED, CHAIR[E]);
        set(u - 1, Y, 1, Vox.BARREL, Form.THICK);
        candles(u - 1, Y + 1, 1);
        set(u - 1, Y, 2, Vox.CRATE);
    }

    private void kettle() {
        for (int s = -1; s <= 1; s += 2) for (int h = 0; h < 4; h++) set(5, Y + h, s * 2, Vox.TIMBER, Form.POST);
        for (int w = -2; w <= 2; w++) set(5, Y + 4, w, Vox.TIMBER_LIE, Form.BEAM_Z);
        set(5, Y + 3, 0, Vox.IRON, Form.ROD);
        set(5, Y + 2, 0, Vox.IRON, Form.THICK);
    }

    private void pews() {
        for (int s = -1; s <= 1; s += 2) for (int r = 0; r < 2; r++) for (int k = 0; k < 4; k++) if (!(s > 0 && r == 1 && k == 3))
            set(3 + k, Y, s * (5 + r * 2), Vox.PLANK_DARK, s < 0 ? Form.PEW_N : Form.PEW_S);
    }

    /** Sailcloth over a pole, closed behind, sagging. The back is at w = 0 and it is open the other way. */
    private void tent(Home p, int deep, int n) {
        for (int w = 0; w < deep; w++) {
            Vox x = p.luck(w, n, 1) < .4 ? Vox.CANVAS_WET : Vox.CANVAS;
            for (int a = -3; a <= 3; a++) {
                int h = 3 - Math.abs(a);
                p.set(a, Y + h, w, x, a == 0 ? Form.SLAB : a < 0 ? Form.STAIR_E : Form.STAIR_W);
                if (a != 0 && h > 0 && Math.abs(a) < 3) p.set(a, Y + h - 1, w, x, a < 0 ? Form.OVER_W : Form.OVER_E);
                if (w == 0) for (int k = 0; k < h; k++) p.set(a, Y + k, w, Vox.CANVAS_WET);
            }
            p.set(0, Y + 2, w, Vox.TIMBER_LIE, Form.BEAM_Z);
        }
        for (int h = 0; h < 2; h++) p.set(0, Y + h, deep - 1, Vox.TIMBER, Form.POST);
        p.set(-1, Y, 1, Vox.HAY, Form.LAYER3);
        p.set(-1, Y, 2, n % 2 == 0 ? Vox.CLOTH_CREAM : Vox.CLOTH_GREEN, Form.LAYER3);
        p.set(1, Y, 1, n % 3 == 0 ? Vox.CRATE : Vox.SACK, n % 3 == 0 ? Form.FULL : Form.LOW);
        if (n % 2 == 1) p.candles(1, Y, 2);
    }

    /** Half a hayloft, with a roof of sailcloth on two poles. Whoever has the watch sleeps under it and is called from above. */
    private void perch(Home p, int n) {
        for (int a = -2; a <= 2; a += 4) for (int w = 0; w < 4; w += 3) for (int h = 0; h < 3; h++) p.set(a, Y + h, w, Vox.TIMBER, Form.THICK);
        p.box(-2, Y + 3, 0, 2, Y + 3, 3, Mix.PLANK_OLD);
        for (int a = -2; a <= 2; a++) {
            p.set(a, Y + 3, 4, Vox.TIMBER_LIE, Form.FLAT_N);
            if (a != 0) p.set(a, Y + 4, 3, Vox.BOARD_OLD, a < 0 ? Form.WALL_S : Form.RAIL_X);
        }
        for (int h = 0; h < 4; h++) p.set(0, Y + h, 4, Vox.LADDER, Form.FLAT_N);
        for (int h = 0; h < 3; h++) p.set(0, Y + h, 3, Vox.TIMBER, Form.THICK);
        p.set(n == 1 ? 2 : -2, Y + 4, 0, Vox.CRATE);
        p.set(n == 1 ? 1 : -1, Y + 4, 0, Vox.SACK, Form.LOW);
        p.set(-1, Y, 0, Vox.HAY, Form.LAYER3);
        p.set(-1, Y, 1, n == 1 ? Vox.CLOTH_GREEN : Vox.CLOTH_CREAM, Form.LAYER3);
        p.set(1, Y, 0, Vox.BARREL);
        p.set(1, Y + 1, 0, Vox.BARREL);
        p.mark("roof sorrel " + n, .5, Y + 4, 1.5, S, 0);
    }

    /** Somewhere to shoot from, beside the gate. One goes up at one end and can drop off the other. */
    private void bow() {
        box(-U + 1, Y + 3, 5, -U + 3, Y + 3, 9, Mix.PLANK_OLD);
        for (int w = 5; w <= 9; w += 4) for (int h = 0; h < 3; h++) set(-U + 3, Y + h, w, Vox.TIMBER, Form.THICK);
        for (int w = 5; w <= 9; w++) set(-U, Y + 4, w, Vox.BOARD_OLD, Form.WALL_W);
        for (int w = 5; w <= 9; w++) for (int h = 0; h < 4; h++) set(-U, Y + h, w, Vox.BOARD_OLD);
        flight(-U + 2, Y, 13, N, 4, 1, Mix.PLANK_OLD, false);
        for (int i = 0; i < 2; i++) mark("sorrel bow " + (i + 1), -U + 2.5, Y + 4, 6.5 + i * 2, W, 0);
        // Where they stand up when he whistles: here, over the two lofts, and on top of what is left of the pay.
        mark("roof sorrel 3", -U + 2.5, Y + 4, 6.5, E, 0);
        mark("roof sorrel 4", 13.5, Y + 5, -1.5, W, 0);
        mark("sorrel bow 3", U + 2.5, ground(U + 2, -7) + 1, -6.5, W, 0);
        mark("sorrel bow 4", U + 2.5, ground(U + 2, 11) + 1, 11.5, W, 0);
    }

    private void litter() {
        // their washing
        for (int w : new int[]{-15, -8}) for (int h = 0; h < 4; h++) set(-3, Y + h, w, Vox.TIMBER, Form.POST);
        for (int w = -14; w <= -9; w++) set(-3, Y + 3, w, Vox.ROPE, Form.ROD_Z);
        for (int w = -13; w <= -9; w++) if (empty(-3, Y + 2, w)) set(-3, Y + 2, w, w % 3 == 0 ? Vox.LINEN : w % 2 == 0 ? Vox.LINEN_RED : Vox.LINEN_BLUE, Form.PANE_Z);
        stores(-14, Y, -9, -12, -6, .5);
        stores(13, Y, 10, 14, 13, .6);
        // targets, and what has been shot into them
        for (int k = 0; k < 2; k++) {
            set(-3 + k * 4, Y, 13, Vox.HAY);
            set(-3 + k * 4, Y + 1, 13, Vox.HAY, Form.LAYER6);
        }
        for (int w = -W0 + 1; w < W0; w++) for (int u = -U + 1; u < U; u++) if (empty(u, Y, w) && solid(u, Y - 1, w) && dist(u + 2, w) > 9 && luck(u / 2, 61, w / 2) < .2 && luck(u, 62, w) < .7) set(u, Y, w, Vox.HAY, Form.LAYER1);
    }
}
