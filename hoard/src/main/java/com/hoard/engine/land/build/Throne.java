package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * The throne hall. It lies east and west. One comes in at the east end, under a gallery, and the seat is at the other, under a window as wide as a house with the
 * sun in it: whoever sits there has been nothing but a shape against the light for eleven years. When there is a morning it will come in over the door, and lie on
 * the steps. The seat is a candle, and the window behind it is the flame. Beside it there is a place to lie for somebody much larger, where nobody has lain for
 * three hundred years. People put candles there.
 */
final class Throne extends Home {
    static final int G = Highwick.G;
    /** Its outsides, and the middle of it, which the door, the seat and the window share. */
    static final int U0 = -26, W0 = 3, U1 = 9, W1 = 27, MID = 15, EAVES = G + 15;
    private final Mix stone = Mix.HEW.damp(Vox.HEW_MOSS, 70, 46), trim = Mix.HEW_TRIM, floor = Mix.FLAGS;

    Throne(Country c) {
        super(c, 500, 500, 0);
        shut = true;
    }

    void build() {
        shell();
        chapel();
        council();
        windows();
        frame();
        gallery();
        turret();
        fireplace();
        dais();
        ground();
        knights();
        tables();
        lights();
    }

    private void shell() {
        footing(U0 - 1, W0 - 1, U1 + 1, W1, G - 1, stone);
        for (int k = 0; k < 2; k++) walls(U0 + k, G, W0 + k, U1 - k, EAVES - 1, W1 - k, stone);
        clear(U0 + 2, G, W0 + 2, U1 - 2, EAVES + 20, W1 - 2);
        box(U0 + 2, G - 1, W0 + 2, U1 - 2, G - 1, W1 - 2, floor);
        box(U0, EAVES - 1, W0 - 1, U1, EAVES - 1, W0 - 1, trim, OVER[S]);
        box(U0, EAVES - 1, W1 + 1, U1, EAVES - 1, W1 + 1, trim, OVER[N]);
        roof(U0, W0, U1, W1, EAVES, true, 1.5, 1, false, 0, Mix.SLATE, Mix.PLANK_DARK, trim);
        for (int k = 0; k < 2; k++) gable(U0 + k, W0, U1 - k, W1, EAVES, true, 1.5, 1, 0, stone);
        // buttresses at the corners and along the side one sees
        for (int u : new int[]{-26, -21, -17}) for (int h = G; h < EAVES - 2; h++) set(u, h, W0 - 1, h == EAVES - 3 ? trim : stone, h == EAVES - 3 ? STAIR[S] : Form.FULL);
        for (int w : new int[]{W0, 8, 22, W1}) for (int h = G; h < EAVES + 2; h++) for (int s = 0; s < 2; s++)
            set(s == 0 ? U0 - 1 : U1 + 1, h, w, h == EAVES + 1 ? trim : stone, h == EAVES + 1 ? STAIR[s == 0 ? E : W] : Form.FULL);
        finial(U0, EAVES + 20, MID, 4, null);
        finial(U1, EAVES + 20, MID, 5, Vox.CLOTH_BLUE);
    }

    /** Half as wide as the flame is so far above the floor. */
    private static double flame(double h) {
        if (h < 9 || h > 27.5) return -1;
        return h < 15 ? 4.9 * Math.sqrt(1 - Math.pow((15 - h) / 6.2, 2)) : 4.9 * Math.pow(Math.cos((h - 15) / 12.8 * Math.PI / 2), .8);
    }

    private void windows() {
        // The west window: one flame, as wide as a house, on blue. She has had the glass taken out of the heart of it, to see sooner who is coming.
        for (int w = MID - 8; w <= MID + 8; w++) for (int y = G + 6; y < G + 30; y++) {
            int a = Math.abs(w - MID);
            double half = y < G + 18 ? 6.6 : 6.6 * Math.sqrt(Math.max(0, 1 - Math.pow((y - G - 18) / 10.5, 1.8)));
            boolean open = y > G + 6 && a < half, rim = !open && (a < half + 1.1 && y < G + 30 || y == G + 6 && a < 7.6);
            for (int k = 0; k < 2; k++) {
                if (rim) set(U0 + k, y, w, trim);
                if (open) set(U0 + k, y, w, AIR);
            }
            if (!open) continue;
            double flame = flame(y - G), in = flame - a;
            boolean bar = a == 5 && y < G + 24 || (y == G + 12 || y == G + 18) && in < 1.2;
            if (bar) set(U0, y, w, trim, a == 5 ? Form.THICK : Form.BEAM_Z);
            else if (in < 1.2 + (luck(3, y, w) < .2 ? 1 : 0)) set(U0, y, w, in > .35 ? Vox.STAIN_GOLD : in > -.75 ? Vox.STAIN_RED : Vox.STAIN_BLUE, Form.PANE_Z);
            // what is left of the lead
            else if (in < 2.2 && luck(5, y, w) < .3) set(U0, y, w, Vox.IRON, luck(6, y, w) < .5 ? Form.ROD : Form.ROD_Z);
        }
        // over the door a wheel. The middle of this one is out as well, and nothing has ever come in there but rain
        for (int b = -6; b <= 6; b++) for (int a = -6; a <= 6; a++) {
            double d = dist(a, b);
            if (d > 6.3) continue;
            for (int k = 0; k < 2; k++) {
                int u = U1 - k, y = G + 20 + b, w = MID + a;
                boolean spoke = a == 0 || b == 0 || Math.abs(a) == Math.abs(b);
                set(u, y, w, d > 5.3 ? trim : Mix.of(Vox.AIR));
                if (k == 1 || d > 5.3) continue;
                if (d > 3.9) set(u, y, w, spoke ? trim : Mix.of((a > 0) == (b > 0) ? Vox.STAIN_BLUE : Vox.STAIN_GOLD), spoke ? Form.WALL_E : Form.PANE_Z);
                else if (a == 0 && Math.abs(b) > 1) set(u, y, w, Vox.IRON, Form.ROD);
                else if (b == 0 && Math.abs(a) > 1) set(u, y, w, Vox.IRON, Form.ROD_Z);
            }
        }
        // To the south one looks out on to the wall walk, and whoever keeps the wall looks in.
        for (int u = -18; u <= 0; u += 6) if (u != -12 && u != -6) lancet(u + 1, G + 9, W1, 3, 5, S, 2, Vox.PANE_LIT, trim);
        lancet(-20, G + 5, W0, 3, 8, N, 2, Vox.PANE_LIT, trim);
    }

    /** The timber of the roof: five great frames, each standing on a stone head at the wall. */
    private void frame() {
        for (int u = -21; u <= 3; u += 6) {
            for (int s = -1; s <= 1; s += 2) {
                int wall = MID + s * 10, in = s > 0 ? N : S;
                set(u, G + 9, wall, trim, OVER[in ^ 2]);
                set(u, G + 10, wall, trim);
                for (int h = G + 11; h < EAVES + 3; h++) set(u, h, wall, Vox.TIMBER);
                // an arm into the room, a post on the end of it, and a brace under it
                for (int k = 1; k < 5; k++) set(u, EAVES, wall - s * k, Vox.TIMBER_LIE);
                for (int k = 1; k < 4; k++) set(u, EAVES - 4 + k, wall - s * k, Vox.TIMBER_LIE, k < 4 ? OVER[in ^ 2] : Form.FULL);
                for (int h = EAVES + 1; h < EAVES + 10; h++) set(u, h, wall - s * 4, Vox.TIMBER);
                set(u, EAVES - 1, wall - s * 4, Vox.TIMBER, Form.POT);
                for (int k = 5; k < 8; k++) set(u, EAVES + 2 + k, wall - s * k, Vox.TIMBER_LIE, OVER[in ^ 2]);
            }
            box(u, EAVES + 9, MID - 6, u, EAVES + 9, MID + 6, Mix.BEAM);
            for (int h = EAVES + 10; h < EAVES + 18; h++) set(u, h, MID, Vox.TIMBER);
        }
        for (int s = -1; s <= 1; s += 2) box(U0 + 2, EAVES + 9, MID + s * 6, U1 - 2, EAVES + 9, MID + s * 6, Mix.BEAM);
    }

    /** Over the way in, with a rail to lean on: musicians, when there were any. */
    private void gallery() {
        box(4, G + 7, W0 + 2, 7, G + 7, W1 - 2, Mix.PLANK_DARK);
        box(4, G + 7, W0 + 2, 4, G + 7, W1 - 2, Mix.BEAM);
        box(4, G + 8, W0 + 2, 4, G + 8, W1 - 2, Vox.PLANK_DARK, Form.RAIL_Z);
        for (int w : new int[]{W0 + 2, MID - 5, MID + 5, W1 - 2}) {
            box(4, G, w, 4, G + 6, w, Vox.TIMBER, Form.THICK);
            if (w > W0 + 2) set(4, G + 6, w - 1, Vox.TIMBER_LIE, OVER[S]);
            if (w < W1 - 2) set(4, G + 6, w + 1, Vox.TIMBER_LIE, OVER[N]);
            set(4, G + 8, w, Vox.TIMBER);
            candles(4, G + 9, w);
        }
        // the great door
        arch(U1 - 1, G, MID - 2, U1 + 1, MID + 2, 7, false, trim, true);
        // and a porch before it, one arch inside another
        box(U1 + 1, G, MID - 5, U1 + 2, G + 9, MID + 5, stone);
        footing(U1 + 1, MID - 5, U1 + 2, MID + 5, G - 1, stone);
        for (int h = 0; h < 7; h++) {
            box(U1 + 1, G + 10 + h, MID - 5 + h, U1 + 2, G + 10 + h, MID + 5 - h, stone);
            if (h > 5) continue;
            for (int k = 1; k < 3; k++) {
                set(U1 + k, G + 10 + h, MID - 6 + h, trim, Form.STAIR_S);
                set(U1 + k, G + 10 + h, MID + 6 - h, trim, Form.STAIR_N);
            }
        }
        finial(U1 + 2, G + 17, MID, 0, null);
        arch(U1 + 2, G, MID - 3, U1 + 2, MID + 3, 9, false, trim, true);
        arch(U1 + 1, G, MID - 2, U1 + 1, MID + 2, 7, false, trim, true);
        for (int k = -4; k <= 4; k += 8) {
            box(U1 + 3, G, MID + k, U1 + 3, G, MID + k, trim);
            box(U1 + 3, G + 1, MID + k, U1 + 3, G + 7, MID + k, trim, Form.PILLAR);
            set(U1 + 3, G + 8, MID + k, trim);
            set(U1 + 3, G + 9, MID + k, trim, Form.STAIR_W);
        }
        lantern(U1 + 2, G + 6, MID);
        box(U1 - 1, G - 1, MID - 2, U1 + 6, G - 1, MID + 2, floor);
        for (int s = -1; s <= 1; s += 2) for (int h = 0; h < 6; h++) set(U1 - 2, G + h, MID + s * 3, Vox.BOARD, Form.FLAT_E);
        spot("door hall", U1 + 4, G, MID, E);
        spot("door court", U1 + 4, G, MID, E);
    }

    /** At the corner by the door: a stair to the gallery and on up to a lamp that is seen from the water. */
    private void turret() {
        block(10, 20, 15, 25, G, G + 30, 1, stone, trim);
        winding(11, 21, 14, 24, 1, G, G + 24, trim);
        box(12, G, 22, 13, G + 23, 23, trim);
        box(13, G + 23, 22, 14, G + 23, 24, Mix.PLANK);
        box(12, G + 23, 22, 12, G + 23, 24, Mix.PLANK);
        clear(8, G, 21, 10, G + 1, 21);
        clear(8, G + 8, 21, 10, G + 9, 21);
        for (int k = 0; k < 5; k++) candles(k % 4 < 2 ? 12 : 13, G + 2 + k * 4, k % 2 == 0 ? 22 : 23);
        for (int y = G + 4; y < G + 22; y += 7) slit(15, y, 22, E, 1, 3, false);
        for (int s = 0; s < 4; s++) lancet(s == E ? 15 : s == W ? 10 : s == N ? 12 : 13, G + 25, s == S ? 25 : s == N ? 20 : s == E ? 22 : 23, 2, 3, s, 1, null, trim);
        lantern(12, G + 27, 22);
        spire(12.5, G + 30, 22.5, 3.4, 17, true, Mix.SLATE);
        finial(12, G + 47, 22, 4, Vox.CLOTH_BLUE);
    }

    private void fireplace() {
        int u = -9;
        for (int k = -4; k <= 4; k++) for (int h = 0; h < 15; h++) for (int d = 0; d < 3; d++) {
            int a = Math.abs(k), w = 24 + d;
            boolean mouth = a < 3 && h < (a == 2 ? 4 : 5);
            // the hood draws in as it goes up, and back into the wall
            boolean hood = h > 5 && a <= 3 - (h - 6) / 3 && (d > 0 || h < 9);
            if (mouth) set(u + k, G + h, w, d == 2 ? Mix.of(Vox.BRICK) : Mix.of(Vox.AIR));
            else if (h < 5 && (d > 0 || a == 4)) set(u + k, G + h, w, a == 4 && d == 0 ? trim : stone);
            else if (h == 5) set(u + k, G + h, w, trim);
            else if (hood) set(u + k, G + h, w, d == 0 && h == 8 ? trim : stone, d == 0 && h == 8 ? STAIR[S] : Form.FULL);
        }
        for (int k = -4; k <= 4; k++) if (k != 0 && Math.abs(k) != 2) set(u + k, G + 5, 23, trim, OVER[S]);
        for (int k = -4; k <= 4; k += 8) candles(u + k, G + 6, 24);
        for (int k = -2; k <= 2; k++) set(u + k, G, 25, Math.abs(k) < 2 ? Vox.EMBERS : Vox.COAL, Form.LAYER2);
        for (int k = -2; k <= 2; k++) set(u + k, G, 24, Mix.HEW_TRIM, Form.LAYER1);
        for (int k = -1; k <= 1; k++) set(u + k, G + 1, 25, Vox.OAK_WOOD, k == 0 ? Form.BEAM_Z : Form.BEAM_X);
        for (int k = -1; k <= 1; k++) set(u + k, G, 25, Vox.EMBERS);
        for (int k = -1; k <= 1; k++) fire(u + k + .5, G + 1.2, 25.4, 1.5);
        // the stack goes up inside the wall and stands over the roof
        box(u - 1, G + 13, 25, u + 1, G + 27, 26, stone);
        for (int k = -1; k <= 1; k++) set(u + k, G + 28, 25, Vox.BRICK, Form.THICK);
        mark("smoke", u + .5, G + 29, 25.5, S, 1.6);
        mark("hearth 3", u + .5, G, 22.5, S, 3);
        bench(u - 5, G, 21, u - 5, 23);
        bench(u + 5, G, 21, u + 5, 23);
    }

    /** A step across the whole hall, and two more in the middle of it. */
    private void dais() {
        int[][] at = {{-15, 99}, {-17, 6}, {-19, 3}};
        for (int i = 0; i < 3; i++) {
            int a = at[i][0], n = Math.max(W0 + 2, MID - at[i][1]), m = Math.min(W1 - 2, MID + at[i][1]);
            box(-24, G + i, n, a, G + i, m, i == 0 ? floor : trim);
            box(a, G + i, n, a, G + i, m, trim);
            box(a + 1, G + i, n, a + 1, G + i, m, trim, Form.STAIR_W);
            if (i == 0) continue;
            box(-24, G + i, n - 1, a, G + i, n - 1, trim, Form.STAIR_S);
            box(-24, G + i, m + 1, a, G + i, m + 1, trim, Form.STAIR_N);
            set(a + 1, G + i, n - 1, trim, Form.CORNER_SW);
            set(a + 1, G + i, m + 1, trim, Form.CORNER_NW);
        }
        // the seat, which has run down at the sides the way a candle does
        Mix wax = Mix.of(Vox.IVORY);
        int[] tall = {5, 8, 12, 9, 4};
        for (int w = -2; w <= 2; w++) for (int h = 3; h < 3 + tall[w + 2]; h++) set(-23, G + h, MID + w, wax);
        for (int w = -2; w <= 2; w++) candles(-23, G + 3 + tall[w + 2], MID + w);
        // what one leans against: cloth, as high as a head, in a frame of gilt
        for (int h = 4; h <= 6; h++) for (int w = -1; w <= 1; w++) set(-23, G + h, MID + w, Mix.of(w == 0 && h < 6 ? Vox.CLOTH_BLUE : Vox.GILT));
        for (int w = -1; w <= 1; w++) set(-22, G + 3, MID + w, w == 0 ? Mix.of(Vox.CLOTH_BLUE) : wax, Form.SLAB);
        for (int s = -2; s <= 2; s += 4) {
            set(-22, G + 3, MID + s, wax);
            set(-22, G + 4, MID + s, wax, Form.LAYER2);
            set(-21, G + 3, MID + s, wax, Form.LOW);
        }
        mark("throne", -20.5, G + 3, MID + .5, E, 0);
        // Against such a window she would be nothing but a hole in it. What people have put down before her is light enough to see a face by.
        for (int s = -1; s <= 1; s += 2) {
            tree(-19, G + 3, MID + s * 3);
            candles(-20, G + 3, MID + s * 3);
            candles(-21, G + 3, MID + s * 3);
            candles(-17, G + 2, MID + s * 5);
            candles(-18, G + 2, MID + s * 5);
            candles(-15, G + 1, MID + s * 4);
            candles(-15, G + 1, MID + s * 6);
        }
        // Somebody lay here once with her head beside his. It is worn into the stone.
        for (int w = -5; w <= 4; w++) for (int u = -4; u <= 5; u++) {
            double d = dist(u, w);
            int p = -20 + u, q = 21 + w;
            if (q > W1 - 2 || p < -24 || p > -16 || !empty(p, G + 1, q) || !solid(p, G, q)) continue;
            boolean mouth = u > 0 && w < 1;
            if (d < 2.7) set(p, G, q, Mix.PALE_TRIM, d < 1.7 ? Form.LAYER5 : Form.LAYER7);
            else if (d < 4.4 && !mouth) {
                boolean high = d > 3.5 && u < 2;
                box(p, G + 1, q, p, G + (high ? 2 : 1), q, Mix.PALE_TRIM);
                if (luck(p, 41, q) < .8) candles(p, G + (high ? 3 : 2), q);
            } else if (d < 7 && luck(p, 42, q) < (mouth ? .2 : .6)) candles(p, G + 1, q);
        }
        // where the roof will come down, if it does
        mark("fall orla 1", 3.5, G, 11.5, E, 0);
        mark("fall orla 2", -7.5, G, 7.5, E, 0);
        mark("fall orla 3", -12.5, G, 18.5, E, 0);
        mark("throne dragon", -19.5, G + 1, 21.5, E, 2.5);
        for (int i = 0; i < 2; i++) for (int s = -1; s <= 1; s += 2) tree(i == 0 ? -22 : -17, G + (i == 0 ? 2 : 1), MID + s * (i == 0 ? 5 : 8));
    }

    /** An iron stem as high as a man, and a plate of candles on it. */
    private void tree(int u, int y, int w) {
        if (!empty(u, y, w)) return;
        set(u, y, w, Vox.IRON, Form.POT);
        set(u, y + 1, w, Vox.IRON, Form.ROD);
        candles(u, y + 3, w);
        set(u, y + 2, w, Vox.IRON, Form.SLAB_TOP);
    }

    /** What one walks on: stone in squares, a border round it, and a carpet from the door to the steps that wants a new middle. */
    private void ground() {
        for (int u = -14; u <= U1 - 2; u++) for (int w = W0 + 2; w <= W1 - 2; w++) {
            boolean line = Math.floorMod(u - 3, 6) == 0 || Math.abs(w - MID) == 7 || w == W0 + 2 || w == W1 - 2;
            if (line) set(u, G - 1, w, trim);
            else if (Math.abs(w - MID) > 7) set(u, G - 1, w, Mix.of(Vox.CHECKER));
        }
        for (int u = -21; u <= U1 + 1; u++) for (int w = MID - 1; w <= MID + 1; w++) {
            int y = u > -14 ? G - 1 : G + (-13 - u) / 2 - (u < -19 ? (-18 - u) / 2 : 0);
            boolean step = u == -14 || u == -16 || u == -18;
            if (step || !(luck(u, 44, w) < (w == MID ? .12 : .04))) set(u, step ? y : Math.min(y, G + 2), w, Mix.of(Vox.CLOTH_BLUE), step ? Form.STAIR_W : Form.FULL);
        }
    }

    /** Where there is room between the frames the wall is cut back, with the king's arms in it and somebody's candles. */
    private void knights() {
        int[][] at = {{-18, 1}, {0, 1}, {0, -1}};
        for (int[] p : at) {
            int u = p[0], w = p[1] < 0 ? W0 + 1 : W1 - 1;
            for (int k = -2; k <= 2; k++) for (int h = 0; h < 8; h++) {
                boolean in = Math.abs(k) < 2 && h > 0 && h < (k == 0 ? 7 : 6);
                set(u + k, G + h, w, in ? Mix.of(Vox.AIR) : trim);
            }
            banner("throne", u, G + 6, w, p[1] < 0 ? N : S, 5);
            for (int k = -1; k <= 1; k++) if (k != 0 || p[0] == 0) candles(u + k, G + 1, w);
        }
    }

    /** A low room off the north side. The country lies in it on a table, hills and all, and she has the end of it under the window, with the whole of it before her. */
    private void council() {
        int u0 = -15, u1 = -3, w0 = -9, top = G + 8;
        footing(u0 - 1, w0 - 1, u1 + 1, W0 - 1, G - 1, stone);
        walls(u0, G, w0, u1, top - 1, W0, stone);
        roof(u0, w0, u1, W0 - 1, top, false, 1, 1, false, 0, Mix.SLATE, Mix.PLANK_DARK, trim);
        gable(u0, w0, u1, W0 - 1, top, false, 1, 1, 0, stone);
        clear(u0 + 1, G, w0 + 1, u1 - 1, top, W0 - 1);
        box(u0 + 1, G - 1, w0 + 1, u1 - 1, G - 1, W0 + 1, Mix.of(Vox.CHECKER));
        box(u0 + 1, G - 1, w0 + 1, u1 - 1, G - 1, W0 - 1, floor);
        arch(-13, G, W0, -5, W0 + 1, 8, true, trim, false);
        for (int i = -1; i <= 1; i++) lancet(-9 + i * 3, G + 3, w0, 1, i == 0 ? 7 : 5, N, 1, i == 0 ? Vox.STAIN_RED : Vox.STAIN_GOLD, trim);
        lancet(u0, G + 3, -5, 2, 4, W, 1, Vox.PANE_LIT, trim);
        lancet(u1, G + 3, -4, 2, 4, E, 1, Vox.PANE_LIT, trim);
        for (int s = -1; s <= 1; s += 2) {
            int u = s < 0 ? u0 + 1 : u1 - 1;
            for (int w = w0 + 1; w <= 2; w++) {
                if (w > -7 && w < -1) continue;
                for (int h = 0; h < 4; h++) set(u, G + h, w, luck(u, h, w) < .2 ? Vox.JARS : Vox.BOOKS);
                set(u, G + 4, w, Vox.PLANK_DARK, Form.SLAB);
                if (w == w0 + 1 || w == 1) candles(u, G + 5, w);
            }
            box(u, G, -6, u, G, -2, Vox.PLANK_DARK, Form.BENCH_Z);
        }
        // panelled as high as a man sits, and a red carpet that was somebody's sail once
        for (int u = u0 + 2; u < u1 - 1; u++) for (int h = 0; h < 3; h++) set(u, G + h, w0 + 1, h == 2 ? trim : Mix.PLANK_DARK, h == 2 ? Form.FLAT_N : Form.WALL_N);
        box(-14, G - 1, -7, -4, G - 1, 0, Mix.of(Vox.CLOTH_RED));
        // One desk for whoever writes it down, and one for what was written down before
        for (int s = -1; s <= 1; s += 2) {
            box(-9 + s * 3 - 1, G, w0 + 1, -9 + s * 3 + 1, G, w0 + 1, Vox.PLANK_DARK, Form.TABLE);
            candles(-9 + s * 4, G + 1, w0 + 1);
            set(-9 + s * 2, G + 1, w0 + 1, s < 0 ? Vox.LINEN : Vox.BOOKS, s < 0 ? Form.LAYER1 : Form.LOW);
            set(-9 + s * 3, G + 1, w0 + 1, Vox.LINEN, Form.LAYER1);
        }
        set(-12, G, w0 + 2, Vox.PLANK_DARK, Form.STOOL);
        country(-12, -5, 7, 5);
        int[][] at = {{-13, -4, W}, {-5, -4, E}, {-5, -2, E}, {-13, -2, W}, {-9, -6, N}};
        for (int i = 0; i < 5; i++) {
            chair(at[i][0], G, at[i][1], at[i][2]);
            instead("council " + (i + 1));
            spot("council " + (i + 1), at[i][0], G, at[i][1], at[i][2] ^ 2);
        }
        chandelier(-9, G + 6, -3, 3);
        mark("council table", -8.5, G, .5, N, 2);
    }

    /** All of it, so many blocks by so many, in a rim of oak: no higher than a table is, or who sits at it is not seen over the hills. */
    private void country(int u0, int w0, int wide, int deep) {
        box(u0, G, w0, u0 + wide - 1, G, w0 + deep - 1, Vox.PLANK_DARK, Form.LAYER6);
        for (int j = 1; j < deep - 1; j++) for (int i = 1; i < wide - 1; i++) {
            int x = (2 * i - 1) * 512 / (wide - 2), z = (2 * j - 1) * 512 / (deep - 2), high = 0;
            for (int b = -40; b <= 40; b += 20) for (int a = -40; a <= 40; a += 20) high += c.terrain.top(x + a, z + b);
            high /= 25;
            boolean wet = high < 66;
            set(u0 + i, G, w0 + j, high > 130 ? Vox.SNOW : high > 105 ? Vox.STONE : wet ? Vox.CLOTH_BLUE : x > 600 ? Vox.LITTER : z < 300 ? Vox.HEATH : z > 700 ? Vox.MOSS : Vox.MEADOW, Form.layer(wet ? 5 : Math.max(6, Math.min(8, 6 + (high - 80) / 20))));
        }
        // A candle stands at each corner, on the post that holds it up.
        for (int[] p : new int[][]{{0, 0}, {wide - 1, deep - 1}, {wide - 1, 0}, {0, deep - 1}}) {
            set(u0 + p[0], G, w0 + p[1], Vox.PLANK_DARK);
            candles(u0 + p[0], G + 1, w0 + p[1]);
        }
    }

    /** Beside the door, against the hall: small, and always somebody in it. */
    private void chapel() {
        int u0 = 1, w0 = -8, u1 = 13, w1 = 2, eaves = G + 9;
        footing(u0 - 1, w0 - 1, u1 + 1, w1 + 1, G - 1, stone);
        walls(u0, G, w0, u1, eaves - 1, w1 + 1, stone);
        clear(u0 + 1, G, w0 + 1, u1 - 1, eaves + 12, w1);
        box(u0 + 1, G - 1, w0 + 1, u1 - 1, G - 1, w1, floor);
        roof(u0, w0, u1, w1, eaves, true, 2, 1, false, 0, Mix.SLATE, Mix.PLANK_DARK, trim);
        gable(u0, w0, u1, w1, eaves, true, 2, 1, 0, stone);
        for (int k = 0; k < 2; k++) walls(U0 + k, G, W0 + k, U1 - k, EAVES - 1, W1 - k, stone);
        lancet(u1, G + 4, -4, 3, 8, E, 1, Vox.STAIN_RED, trim);
        lancet(3, G + 3, w0, 2, 5, N, 1, Vox.STAIN_BLUE, trim);
        lancet(7, G + 3, w0, 2, 5, N, 1, Vox.STAIN_GOLD, trim);
        // in from the court, and through to the hall
        clear(11, G, w0, 12, G + 2, w0);
        for (int u = 10; u <= 13; u++) for (int h = 0; h < 4; h++) if (u == 10 || u == 13 || h == 3) set(u, G + h, w0 - 1, h == 3 ? trim : stone);
        clear(2, G, W0 - 1, 2, G + 2, W0 + 1);
        spot("door chapel", 11, G, w0 - 2, N);
        torch(10, G + 2, w0 - 2, S);
        torch(13, G + 2, w0 - 2, S);
        box(2, G, -5, 3, G, -1, Mix.HEW_TRIM, Form.SLAB);
        box(2, G, -4, 2, G + 1, -2, Mix.PALE_TRIM);
        for (int w = -4; w <= -2; w++) candles(2, G + 2, w);
        for (int u = 6; u <= 10; u += 2) {
            bench(u, G, -7, u, -5);
            bench(u, G, -1, u, 1);
        }
        rug(4, G, -4, 10, -2, Vox.CLOTH_BLUE);
        for (int i = 0; i < 26; i++) {
            int u = 2 + pick(10, i, 5, 1), w = pick(2, i, 6, 2) == 0 ? -7 : 1;
            if (u > 2 && u != 11 && u != 12 && empty(u, G, w)) candles(u, G, w);
        }
        chandelier(7, G + 8, -3, 2);
        spot("person orla", 5, G, -3, W);
    }

    /** Laid for people who have not come back. */
    private void tables() {
        for (int s = -1; s <= 1; s += 2) {
            int w = MID + s * 9;
            table(-3, G, w, 2, w);
            bench(-3, G, w - s, 2, w - s);
            for (int u = -3; u <= 2; u += 2) candles(u, G + 1, w);
        }
    }

    private void lights() {
        for (int u = -18; u <= 0; u += 6) for (int s = -1; s <= 1; s += 2) if (u != -6) chandelier(u, G + 10, MID + s * 5, 2);
        for (int u = -21; u <= 3; u += 6) for (int s = -1; s <= 1; s += 2) banner(u < -12 ? "throne" : "highwick", u + 1, EAVES, MID + s * 6, W, 8);
        mark("seat orla", -5.5, G, MID + .5, E, 8);
    }
}
