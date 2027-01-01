package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/** The castle on its rock. Seen first from the east with the sun behind it, so what counts is how it stands against the sky from there. */
final class Highwick extends Home {
    /** What one stands on in the bailey, and on the wall walks. */
    static final int G = 112, WALK = G + 9, KEEP = G + 43;
    private final Mix stone = Mix.HEW.damp(Vox.HEW_MOSS, 70, 46), trim = Mix.HEW_TRIM, floor = Mix.FLAGS;

    Highwick(Country c) {
        super(c, 500, 500, 0);
        shut = true;
    }

    void build() {
        round(-1, 1, 45, G - 1, 0);
        for (int w = -27; w <= 31; w++) for (int u = -35; u <= 33; u++) set(u, G - 1, w, luck(u, 3, w) < .72 ? Mix.COBBLE : Mix.of(Vox.DIRT));
        curtains();
        gate();
        ward();
        keep();
        new Throne(c).build();
        // between two walls up there was a shaft, and nobody came out of it again
        box(28, G + 4, 24, 29, G + 8, 24, stone);
        stables();
        // and another behind the stables' gable
        box(28, G + 4, -22, 28, G + 5, -22, stone);
        bailey();
        new Crooked(at(-29, -23, 0), G + 6).build();
        // the other side of a door that stands in a field a good way from here
        Home back = at(-31, 16, 3);
        Asides.frame(back, G, 0);
        back.mark("aside.door.out", .5, G, 1.5, S, 0);
        mark("sight castle", 32.5, WALK, 12.5, S, 0);
        // two places where the merlons have been taken down by somebody who liked the view: over the town, and over the water
        clear(0, KEEP + 1, -20, 3, KEEP + 5, -14);
        box(1, KEEP + 1, -20, 1, KEEP + 1, -14, trim, Form.RAIL_Z);
        c.places.mark("sight keep", x(-1, -17) + .5, KEEP, z(-1, -17) + .5, -62, 0);
        clear(-40, WALK + 1, 10, -35, WALK + 4, 18);
        box(-37, WALK + 1, 10, -37, WALK + 1, 18, trim, Form.RAIL_Z);
        // Somebody sits here every evening until the candle is done, and looks at the road the king's son went by.
        chair(-35, WALK, 16, E);
        candles(-35, WALK, 17);
        c.places.mark("sight lake", x(-34, 14) + .5, WALK, z(-34, 14) + .5, 100, 0);
    }

    // ---- the walls

    private void curtains() {
        curtain(34, -22, 34, 26, E, WALK, stone, trim);
        curtain(-28, -28, 27, -28, N, WALK, stone, trim);
        curtain(-30, 32, 28, 32, S, WALK, stone, trim);
        curtain(-36, -20, -36, 27, W, WALK, stone, trim);
        wallTower(32, -26, 5.5, WALK + 13, 13, S, W);
        // three of them have a wall across the foot, and are solid as high as the walk: a roof below nothing says so, and -1 is no roof
        wallTower(32, 30, 6.5, WALK + 6, -1, N, W);
        wallTower(-34, 30, 5.5, WALK + 17, -15, N, E);
        wallTower(-35, -1, 4.5, WALK + 7, 9, N, S);
        // the beacon stands over the north wall
        wallTower(14, -29, 5.5, WALK + 9, -1, E, W);
        beacon(14, WALK + 8, -29, 1);
        // stairs up to the walk
        for (int side = -1; side <= 1; side += 2) {
            int w = side < 0 ? -10 : 12, way = side < 0 ? N : S;
            flight(side < 0 ? 28 : 29, G, w, way, 9, 2, stone, true);
            box(28, G, w + side * 9, 29, WALK - 1, w + side * 11, stone);
            clear(28, WALK, w + side * 9, 30, WALK + 2, w + side * 10);
            set(28, WALK, w + side * 11, trim, Form.SLAB);
            set(29, WALK, w + side * 11, trim, Form.SLAB);
        }
        // Where the causeway and the vale can be seen from, and where ladders will stand: two gaps on either side of the gate, down to the floor, with a rail across
        for (int i : new int[]{-18, -13, 14, 19}) for (int k = -1; k <= 1; k++) {
            clear(35, WALK + 1, i + k, 35, WALK + 2, i + k);
            set(35, WALK, i + k, Vox.HEW, Form.RAIL_Z);
            if (k == 0) c.places.mark("siege gap", x(35, i) + .5, WALK, z(35, i) + .5, -90, 3);
        }
        for (int i = -18; i <= 22; i += 10) if (Math.abs(i) > 7) lampOnWall(33, i, W);
        for (int i = -22; i <= 22; i += 11) {
            lampOnWall(i, -27, S);
            lampOnWall(i, 31, N);
        }
        for (int i = -14; i <= 24; i += 9) lampOnWall(-35, i, E);
    }

    private void lampOnWall(int u, int w, int in) {
        if (empty(u, WALK, w) && solid(u, WALK - 1, w)) lamp(u, WALK, w);
        int a = u + DU[in] * 4, b = w + DW[in] * 4;
        if (empty(a, WALK - 5, b)) torch(a, WALK - 5, b, in ^ 2);
    }

    /** A round tower on the wall with the walk going through it. */
    private void wallTower(int u, int w, double r, int top, int roof, int... doors) {
        boolean solid = roof < 0;
        roof = roof == -1 ? 0 : Math.abs(roof);
        tower(u, w, r, 2, G, top, stone, trim);
        disc(u, WALK - 1, w, r - 1.6, Mix.PLANK);
        boolean high = top - WALK > 9;
        if (high) disc(u, WALK + 6, w, r - 1.6, Mix.PLANK);
        // a way in from the bailey, and a stair to every floor and, where there is no roof, out on top
        int in = Math.abs(u) > Math.abs(w) ? u > 0 ? W : E : w > 0 ? N : S, R0 = (int) r;
        if (solid) {
            int out = roof > 0 ? WALK + 7 : top;
            drum(u, G, WALK - 1, w, r - 1, -1, stone);
            // the stair goes round a thick middle, so that one comes out beside whatever stands on it
            box(u - 1, WALK, w - 1, u + 1, out - 1, w + 1, stone);
            winding(u - 2, w - 2, u + 2, w + 2, 1, WALK, out, trim);
        } else {
            winding(u - 1, w - 1, u + 1, w + 1, 1, G, high ? WALK + 7 : roof > 0 ? WALK : top, trim);
            box(u, G, w, u, (high ? WALK + 7 : roof > 0 ? WALK : top) - 1, w, trim);
            for (int k = 2; k <= R0 + 1; k++) clear(u + DU[in] * k, G, w + DW[in] * k, u + DU[in] * k, G + 1, w + DW[in] * k);
            torch(u + DU[in] * (R0 + 1) + DW[in], G + 2, w + DW[in] * (R0 + 1) + DU[in], in ^ 2);
        }
        for (int d : doors)
            for (int k = solid ? 3 : (int) (r - 3); k <= r + 1; k++)
                for (int h = 0; h < 3; h++) for (int s = -1; s <= 1; s++) if (s == 0 || h < 2) set(u + DU[d] * k + DW[d] * s, WALK + h, w + DW[d] * k + DU[d] * s, AIR);
        for (int s = 0; s < 4; s++) {
            boolean door = false;
            for (int d : doors) door |= d == s;
            if (door) continue;
            int R = (int) r;
            for (int h : new int[]{WALK + 1, top - 6}) slit(u + DU[s] * R, h, w + DW[s] * R, s, 2, 2, h != WALK + 1 || s == E);
            if (!solid) slit(u + DU[s] * R, G + 4, w + DW[s] * R, s, 2, 2, false);
        }
        if (!solid || roof > 0) lantern(u, top - 4, w);
        else for (int s = 0; s < 4; s++) torch(u + DU[s] * 2, WALK + 5, w + DW[s] * 2, s ^ 2);
        if (roof > 0) {
            spire(u, top, w, r + .2, roof, false, Mix.SLATE);
            finial(u, top + roof, w, 4, Vox.CLOTH_RED);
        }
        if (r > 5 && !solid) {
            candles(u + 2, WALK, w + 2);
            barrel(u - 2, WALK, w + 2);
        }
    }

    private void gate() {
        int w = 0;
        box(30, G, w - 7, 38, G + 15, w + 7, stone);
        for (int s = -1; s <= 1; s += 2) {
            tower(38, w + s * 7, 4.5, 2, G, WALK + 9, stone, trim);
            spire(38, WALK + 9, w + s * 7, 4.6, 10, false, Mix.SLATE);
            finial(38, WALK + 19, w + s * 7, 4, Vox.CLOTH_RED);
            slit(42, G + 4, w + s * 7, E, 2, 3, false);
            slit(42, WALK + 2, w + s * 7, E, 2, 2, true);
            // a stair in each, from the passage to the room over the gate and on to the top of the tower
            disc(38, WALK - 1, w + s * 7, 2.9, Mix.PLANK);
            winding(37, w + s * 7 - 1, 39, w + s * 7 + 1, 1, G, WALK, trim);
            box(38, G, w + s * 7, 38, WALK - 1, w + s * 7, trim);
        }
        box(38, G, w - 3, 40, WALK + 5, w + 3, stone);
        merlons(41, WALK + 6, w - 3, 41, w + 3, stone, trim);
        for (int s = -3; s <= 3; s++) {
            set(41, WALK + 5, w + s, trim);
            set(41, WALK + 4, w + s, trim, OVER[W]);
        }
        box(30, G + 15, w - 7, 40, G + 15, w + 7, trim);
        // the way in
        arch(30, G, w - 2, 41, w + 2, 6, false, trim, false);
        box(28, G - 1, w - 2, 44, G - 1, w + 2, floor);
        for (int s = -1; s <= 1; s += 2) {
            banner(41, G + 12, w + s * 3, W, 6);
            torch(41, G + 4, w + s * 3, W);
        }
        for (int s = -2; s <= 2; s++) {
            set(39, G + 5, w + s, Vox.BARS, Form.FLAT_E);
            set(39, G + 4, w + s, Vox.BARS, Form.FLAT_E);
        }
        for (int u = 32; u < 40; u += 3) for (int s = -1; s <= 1; s += 2) candles(u, G, w + s * 2);
        for (int s = -1; s <= 1; s += 2) for (int k = 3; k <= 5; k++) clear(36, G, w + s * k, 36, G + 1, w + s * k);
        // the room over it, on the level of the wall walk
        clear(32, WALK, w - 5, 38, WALK + 4, w + 5);
        for (int s = -1; s <= 1; s += 2) clear(36, WALK, w + s * 5, 36, WALK + 1, w + s * 6);
        box(32, WALK - 1, w - 5, 38, WALK - 1, w + 5, Mix.PLANK);
        for (int s = -1; s <= 1; s += 2) for (int k = 5; k <= 8; k++) clear(32, WALK, w + s * k, 33, WALK + 2, w + s * k);
        window(30, WALK + 1, w - 1, 3, 2, W, true, trim);
        clear(31, WALK, w - 1, 31, WALK + 2, w + 1);
        table(35, WALK, w - 1, 35, w + 1);
        candles(35, WALK + 1, w);
        chair(36, WALK, w, E);
        stores(37, WALK, w - 5, 38, w - 3, .7);
        chandelier(35, WALK + 3, w, 1);
        spot("door gate", 41, G, w, E);
        causeway();
    }

    /** How far out from the rock the cut lies that the causeway goes over, and how far the causeway goes. */
    private static final int OUT = 60;

    /** The rock has been cut through in front of the gate, and a causeway set across on arches, wide enough for two carts and with sides nobody falls over. */
    private void causeway() {
        for (int w = -46; w <= 46; w++) for (int u = 36; u <= 62; u++) {
            // sheer where the causeway is, and running out to both sides, so that whoever goes in can walk out
            double d = dist(u + 1, w - 1) - 45, in = Math.min(d, 13 - d) + (luck(u / 2, 3, w / 3) - .5) * 1.6, side = 1 - Math.max(0, Math.min(1, (Math.abs(w) - 16) / 26.0));
            if (d < 0 || d > 13 || in <= (Math.abs(w) > 16 ? 1.3 : 0)) continue;
            int g = ground(u, w), to = (int) (G - 1 - (17 + (luck(u, 4, w) < .2 ? 1 : 0)) * Math.min(1, .35 + in / 2.6) * side);
            if (to >= g) continue;
            level(u, w, g, to);
            claim(u, w, u, w);
            for (int y = to; y > to - 3; y--) set(u, y, w, in > 2 && luck(u / 2, 5, w / 2) < .45 ? Vox.GRAVEL : luck(u, y / 2, w) < .3 ? Vox.MOSSTONE : Vox.STONE);
        }
        claim(43, -7, OUT, 7);
        for (int u = 43; u <= OUT; u++) {
            // level as far as the middle, then half a step down for every one on, to where the road is
            int k = Math.floorMod(u - 44, 7), off = Math.min(k, 7 - k), half = Math.max(0, u - 50), y = G - 1 - (half + 1) / 2;
            boolean slab = half % 2 == 1;
            for (int b = -5; b <= 5; b++) {
                boolean edge = Math.abs(b) == 5;
                // piers every seven, and a round arch from one to the next
                if (off < 2) footing(u, y, b, stone);
                else for (int h = 0; h <= (off == 2 ? 4 : 3); h++) set(u, y - h, b, stone);
                set(u, y, b, edge ? trim : Mix.COBBLE);
                clear(u, y + 1, b, u, y + 5, b);
                if (slab) set(u, y + 1, b, edge ? trim : Mix.COBBLE, edge ? Form.FULL : Form.SLAB);
                if (!edge) continue;
                int on = slab ? y + 2 : y + 1;
                set(u, y - 1, b + Integer.signum(b), trim, OVER[b > 0 ? N : S]);
                set(u, on, b, stone);
                set(u, on + 1, b, off == 0 ? trim : stone, off == 0 ? Form.FULL : Form.SLAB);
                if (off == 0) {
                    set(u, on + 2, b, trim);
                    lamp(u, on + 3, b);
                }
            }
        }
        mark("siege gate", 36, G, .5, E, 2.5);
    }

    /** The upper ward, where the wizard is let keep his tower: six blocks up, behind its own wall. */
    private void ward() {
        box(-31, G, -23, -17, G + 5, -4, stone);
        box(-31, G + 5, -23, -17, G + 5, -4, floor);
        for (int u = -30; u < -26; u++) set(u, G + 5, -3, trim, OVER[N]);
        for (int w = -23; w <= -4; w++) set(-16, G + 5, w, trim, OVER[W]);
        for (int u = -30; u <= -17; u++) if (u < -26 || u > -23) set(u, G + 6, -4, trim, Form.RAIL_X);
        for (int w = -14; w <= -5; w++) set(-17, G + 6, w, trim, Form.RAIL_Z);
        // up along its foot, from the keep's side
        box(-26, G, -3, -23, G + 4, -1, stone);
        box(-26, G + 5, -3, -23, G + 5, -1, floor);
        box(-26, G + 6, -1, -23, G + 6, -1, trim, Form.RAIL_X);
        set(-26, G + 6, -2, trim, Form.RAIL_Z);
        set(-26, G + 6, -3, trim, Form.RAIL_Z);
        flight(-17, G, -1, W, 6, 3, stone, true);
        lamp(-27, G + 7, -4);
        set(-27, G + 6, -4, trim, Form.THICK);
        set(-22, G + 6, -4, trim, Form.THICK);
        lamp(-22, G + 7, -4);
    }

    // ---- the keep

    private void keep() {
        int u0 = -14, w0 = -26, u1 = 0, w1 = -12, top = KEEP;
        block(u0, w0, u1, w1, G, top, 3, stone, trim);
        int[] floors = {G, G + 11, G + 19, G + 27, G + 35};
        for (int i = 1; i < floors.length; i++) {
            box(-11, floors[i] - 1, -23, -3, floors[i] - 1, -15, Mix.PLANK);
            for (int w = -23; w <= -15; w += 4) box(-11, floors[i] - 2, w, -3, floors[i] - 2, w, Vox.TIMBER_LIE, Form.BEAM_X);
        }
        course(u0, G + 18, w0, u1, w1, trim, OVER);
        // flat strips up the faces
        for (int s = -13; s <= -1; s += 6) for (int y = G; y < top - 3; y++) {
            boolean end = y == top - 4;
            set(s, y, w1 + 1, end ? trim : stone, end ? STAIR[N] : Form.FULL);
            if (s > -13) set(u1 + 1, y, w1 + s + 1, end ? trim : stone, end ? STAIR[W] : Form.FULL);
        }
        // the stair turret on its corner, a head taller than the rest
        for (int b = -4; b <= 4; b++) for (int a = -4; a <= 4; a++) if (dist(a, b) < 4.2) footing(1 + a, G, -26 + b, stone);
        drum(1, G, top + 9, -26, 3.4, 1.9, stone);
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) clear(1 + a, G, -26 + b, 1 + a, top + 4, -26 + b);
        box(1, G, -26, 1, top + 1, -26, trim);
        winding(0, -27, 2, -25, 1, G, top, trim);
        crown(1, -26, 3.4, top + 10, stone, trim);
        spire(1, top + 10, -26, 3.6, 11, false, Mix.SLATE);
        finial(1, top + 21, -26, 5, Vox.CLOTH_RED);
        // steep roof within the walk
        roof(-12, -24, -2, -14, top, true, 2, 0, true, 0, Mix.SLATE, Mix.PLANK_DARK, null);
        box(-11, top, -23, -3, top + 1, -15, Mix.PLANK_DARK);
        finial(-7, top + 12, -19, 5, Vox.CLOTH_RED);
        chimney(-12, top, -19, top + 10, Mix.BRICK);
        clear(0, G, -26, 0, G + 1, -25);
        // a way in from the turret on every floor, and out on to the roof
        for (int f : floors) {
            clear(0, f, -24, 0, f + 1, -23);
            clear(-2, f, -23, 0, f + 1, -23);
            candles(-3, f, -22);
            // two torches, and cloth on the walls against the cold
            torch(-11, f + 3, -18, W);
            torch(-11, f + 3, -23, W);
            torch(-3, f + 3, -18, E);
            banner(-7, f + 5, -23, S, 4);
            banner(-7, f + 5, -15, N, 4);
        }
        clear(0, top, -24, 0, top + 1, -23);
        for (int y = G + 6; y < top; y += 8) slit(4, y, -26, E, 2, 2, true);
        // windows, larger as it is safer
        for (int i = 1; i < 5; i++) {
            int y = floors[i] + 2, h = i < 3 ? 3 : 4;
            for (int k = 0; k < 2; k++) {
                lancet(-4 - k * 6, y, w1, i == 4 ? 2 : 1, h, S, 3, Vox.PANE_LIT, trim);
                lancet(u1, y, -21 + k * 5, i == 4 ? 2 : 1, h, E, 3, Vox.PANE_LIT, trim);
                lancet(-10 + k * 6, y, w0, 1, h, N, 3, k == 0 ? Vox.PANE_LIT : Vox.PANE_DARK, trim);
                lancet(u0, y, -16 - k * 5, 1, h, W, 3, Vox.PANE_LIT, trim);
            }
        }
        // the door
        arch(-8, G, w1 - 2, -6, w1 + 1, 4, true, trim, false);
        for (int u = -9; u <= -5; u += 4) for (int h = 0; h < 5; h++) set(u, G + h, w1 + 1, h == 4 ? trim : stone, h == 4 ? STAIR[N] : Form.FULL);
        banner(-10, G + 9, w1 + 1, N, 5);
        banner(-4, G + 9, w1 + 1, N, 5);
        torch(-9, G + 3, w1 + 2, N);
        torch(-5, G + 3, w1 + 2, N);
        spot("door keep", -7, G, w1 + 1, S);
        // armoury
        box(-11, G - 1, -23, -3, G - 1, -15, floor);
        for (int w = -22; w <= -16; w += 2) {
            set(-11, G, w, Vox.PLANK_DARK, Form.BENCH_Z);
            set(-11, G + 1, w, Vox.IRON, w % 4 == 0 ? Form.POT : Form.POST);
        }
        stores(-10, G, -23, -5, -23, .8);
        table(-8, G, -19, -6, -19);
        candles(-8, G + 1, -19);
        chandelier(-7, G + 6, -19, 2);
        spot("chest 1", -4, G, -16, W);
        // sleeping floor of the guard, empty beds made up
        for (int w = -22; w <= -16; w += 3) bed(-11, floors[1], w, W, Vox.CLOTH_BLUE);
        chandelier(-7, floors[1] + 5, -19, 1);
        rug(-8, floors[1], -20, -5, -18, Vox.CLOTH_GREEN);
        table(-5, floors[1], -17, -5, -16);
        set(-5, floors[1] + 1, -16, Vox.LOAVES, Form.LAYER3);
        candles(-5, floors[1] + 1, -17);
        chair(-6, floors[1], -17, W);
        chair(-6, floors[1], -16, W);
        stores(-5, floors[1], -23, -4, -22, .6);
        // muniment room
        for (int w = -23; w <= -15; w++) if (w != -16 && w != -21) for (int h = 0; h < 4; h++) set(-11, floors[2] + h, w, luck(w, h, 5) < .85 ? Vox.BOOKS : Vox.JARS);
        table(-7, floors[2], -20, -6, -18);
        candles(-7, floors[2] + 1, -20);
        candles(-6, floors[2] + 1, -18);
        set(-6, floors[2] + 1, -19, Vox.CHART, Form.LAYER1);
        chair(-5, floors[2], -19, E);
        chandelier(-7, floors[2] + 5, -19, 1);
        // the king's room, as he left it
        hearth(-10, floors[3], -19, W, top + 10, Mix.HEW_TRIM);
        bed(-4, floors[3], -17, E, Vox.CLOTH_RED);
        bed(-4, floors[3], -18, E, Vox.CLOTH_RED);
        rug(-8, floors[3], -21, -5, -17, Vox.RUG);
        chair(-8, floors[3], -21, N);
        candles(-3, floors[3], -16);
        spot("chest 2", -4, floors[3], -21, W);
        // the watch room
        table(-8, floors[4], -20, -6, -18);
        box(-8, floors[4] + 1, -20, -6, floors[4] + 1, -18, Vox.CHART, Form.LAYER1);
        candles(-8, floors[4] + 1, -20);
        candles(-6, floors[4] + 1, -18);
        chandelier(-7, floors[4] + 5, -19, 2);
    }

    // ---- where our squire worked

    private void stables() {
        int u0 = 10, w0 = -23, u1 = 26, w1 = -17;
        walls(u0, G, w0, u1, G + 3, w1, Mix.BOARD_OLD);
        box(u0, G, w0, u1, G + 1, w0, Mix.RUBBLE);
        clear(u0 + 1, G, w0 + 1, u1 - 1, G + 9, w1 - 1);
        box(u0 + 1, G - 1, w0 + 1, u1 - 1, G - 1, w1 - 1, Mix.of(Vox.HAY, Vox.DIRT, Vox.DIRT));
        roof(u0, w0, u1, w1, G + 4, true, 1, 1, false, 1, Mix.THATCH, Mix.PLANK_OLD, Mix.PLANK_OLD);
        gable(u0, w0, u1, w1, G + 4, true, 1, 1, 1, Mix.BOARD_OLD);
        for (int u = u0; u <= u1; u += 4) {
            box(u, G, w1, u, G + 3, w1, Mix.TIMBER);
            if (u == u1) break;
            clear(u + 1, G, w1, u + 3, G + 2, w1);
            box(u + 1, G + 3, w1, u + 3, G + 3, w1, Mix.BEAM);
            if (u + 4 < u1) box(u + 4, G, w0 + 1, u + 4, G + 1, w1 - 2, Mix.BOARD_OLD);
            box(u + 1, G, w0 + 1, u + 3, G, w0 + 1, Vox.PLANK_OLD, Form.TRAY_S);
            set(u + 2, G, w0 + 1, Vox.HAY, Form.LAYER6);
            if (u != 18) for (int k = 1; k <= 3; k += 2) set(u + k, G, w1, Vox.PLANK_OLD, Form.RAIL_X);
            lantern(u + 2, G + 3, w1 - 1);
            // Two of them are kept as if somebody were expected back.
            if (u == 10 || u == 22) {
                set(u + 2, G, w0 + 2, Vox.HAY, Form.LAYER2);
                set(u + 3, G, w0 + 2, Vox.HAY, Form.LAYER1);
                set(u + 1, G, w1 - 1, Vox.BARREL, Form.POT);
            }
        }
        // his own corner: a bed of hay, a shelf, a candle he paid for
        bed(19, G, w0 + 3, W, Vox.CLOTH_GREEN);
        candles(21, G, w0 + 3);
        spot("squire's bed", 20, G, w0 + 4, S);
        for (int i = 0; i < 7; i++) set(27 + pick(2, i, 1, 4), G + i / 4, -22 + pick(4, i, 2, 4), Vox.HAY);
        spot("person groom", 16, G, -14, S);
    }

    private void bailey() {
        well(18, G, -4);
        cart(23, G, -11, E, Vox.HAY);
        cart(23, G, 21, N, null);
        stores(26, G, 8, 27, 11, .75);
        // butts and a post to hit
        for (int i = 0; i < 2; i++) {
            box(7, G, -13 + i * 3, 7, G + 1, -13 + i * 3, Mix.of(Vox.HAY));
            set(8, G + 1, -13 + i * 3, Vox.RUG, Form.FLAT_W);
        }
        set(14, G, -9, Vox.TIMBER, Form.PILLAR);
        set(14, G + 1, -9, Vox.SACK, Form.THICK);
        set(14, G + 2, -9, Vox.SACK, Form.POT);
        for (int[] p : new int[][]{{24, 5, W}, {24, 17, W}, {17, 24, N}, {-14, -9, E}, {4, -14, S}}) lampPost(p[0], G, p[1], p[2]);
        // behind the hall, under her window, a garden with the lake under it
        for (int w = 1; w <= 27; w++) for (int u = -31; u <= -28; u++) {
            boolean path = u < -29 || w > 12 && w < 20 || w < 4;
            set(u, G - 1, w, path ? Mix.FLAGS : Mix.of(Vox.SOIL));
            if (!path && luck(u, 8, w) < .7) set(u, G, w, luck(u, 9, w) < .7 ? Vox.HERBS : Vox.CABBAGE);
        }
        bench(-29, G, 13, -29, 14);
        for (int i = 0; i < 4; i++) spot("person guard " + (i + 1), new int[]{29, 43, -5, 20}[i], G, new int[]{3, 2, -12, 9}[i], new int[]{W, E, S, W}[i]);
    }
}
