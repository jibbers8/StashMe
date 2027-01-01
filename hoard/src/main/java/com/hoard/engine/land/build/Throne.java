package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * The throne hall. It lies east and west. One comes in at the east end, under a gallery, and the seat is at the other, under a window as wide as a house with the
 * sun in it: whoever sits there has been nothing but a shape against the light for eleven years. When there is a morning it will come in over the door, and lie on
 * the steps. The seat was made for two, and there is a place beside it that nobody has lain in for three hundred years. People put candles there.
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

    private void windows() {
        // The west window. She has had the glass taken out of the middle of it, to see sooner who is coming.
        for (int w = MID - 8; w <= MID + 8; w++) for (int y = G + 5; y < G + 28; y++) {
            int a = Math.abs(w - MID);
            double half = y < G + 17 ? 6.5 : 6.5 * Math.sqrt(Math.max(0, 1 - Math.pow((y - G - 17) / 9.5, 1.7)));
            boolean open = y > G + 5 && a < half, rim = !open && y <= G + 27 && (a < half + 1.1 || y == G + 5 && a < 7.5);
            for (int k = 0; k < 2; k++) {
                if (rim) set(U0 + k, y, w, trim);
                if (!open) continue;
                set(U0 + k, y, w, AIR);
                if (k == 1) continue;
                boolean mullion = y < G + 18 && (a == 2 || a == 5) || y == G + 12 && a > 2;
                double d = Math.hypot(w - MID, y - (G + 20.5));
                boolean wheel = y >= G + 17 && (Math.abs(d - 3.4) < .55 || d < 3.4 && Math.abs(Math.sin(Math.atan2(y - G - 20.5, w - MID) * 4)) * d < .5);
                if (wheel || mullion) set(U0, y, w, trim, wheel ? Form.WALL_E : y == G + 12 && a > 2 && a != 5 ? Form.BEAM_Z : Form.THICK);
                else if (y >= G + 17 ? d > 3.4 : a > 5 || a > 2 && (y < G + 8 || y == G + 16)) set(U0, y, w, (w + y & 1) == 0 ? Vox.STAIN_GOLD : a > 4 ? Vox.STAIN_BLUE : Vox.PANE_LIT, Form.PANE_Z);
            }
        }
        // over the door a wheel, and a tall light to the north of it, for a sun that has not been seen here
        for (int b = -5; b <= 5; b++) for (int a = -5; a <= 5; a++) {
            double d = dist(a, b);
            if (d > 5.6) continue;
            for (int k = 0; k < 2; k++) {
                int u = U1 - k, y = G + 21 + b, w = MID + a;
                if (d > 4.6) {
                    set(u, y, w, trim);
                    continue;
                }
                set(u, y, w, AIR);
                if (k == 0) set(u, y, w, d < 1.2 ? Vox.STAIN_GOLD : a == 0 || b == 0 || Math.abs(a) == Math.abs(b) ? trim.at(u, y, w) : d > 3 ? Vox.STAIN_BLUE : Vox.STAIN_GOLD, d < 1.2 || a != 0 && b != 0 && Math.abs(a) != Math.abs(b) ? Form.PANE_Z : Form.WALL_E);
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
        box(U1 + 1, G, MID - 3, U1 + 1, G + 7, MID - 3, trim);
        box(U1 + 1, G, MID + 3, U1 + 1, G + 7, MID + 3, trim);
        box(U1 - 1, G - 1, MID - 2, U1 + 6, G - 1, MID + 2, floor);
        for (int s = -1; s <= 1; s += 2) for (int h = 0; h < 6; h++) set(U1 - 2, G + h, MID + s * 3, Vox.BOARD, Form.FLAT_E);
        torch(U1 + 2, G + 4, MID - 3, W);
        torch(U1 + 2, G + 4, MID + 3, W);
        spot("door hall", U1 + 3, G, MID, E);
        spot("door court", U1 + 3, G, MID, E);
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
        for (int y = G + 4; y < G + 22; y += 7) slit(15, y, 22, E, 1, 3, false);
        for (int s = 0; s < 4; s++) lancet(s == E ? 15 : s == W ? 10 : s == N ? 12 : 13, G + 25, s == S ? 25 : s == N ? 20 : s == E ? 22 : 23, 2, 3, s, 1, null, trim);
        lantern(12, G + 27, 22);
        spire(12.5, G + 30, 22.5, 3.4, 17, true, Mix.SLATE);
        finial(12, G + 47, 22, 4, Vox.CLOTH_BLUE);
    }

    private void fireplace() {
        int u = -9;
        for (int k = -3; k <= 3; k++) for (int h = 0; h < 9; h++) for (int d = 0; d < 2; d++) {
            boolean mouth = Math.abs(k) < 3 && h < (Math.abs(k) == 2 ? 3 : 4);
            if (mouth) set(u + k, G + h, 25 + d, AIR);
            else if (d == 1 || h < 4 || Math.abs(k) < 4 - (h - 4) / 2) set(u + k, G + h, 25 + d, h == 4 ? trim : stone);
        }
        for (int k = -3; k <= 3; k++) set(u + k, G + 4, 24, trim, OVER[S]);
        for (int k = -2; k <= 2; k++) set(u + k, G, 25, Math.abs(k) < 2 ? Vox.EMBERS : Vox.COAL, Form.LAYER2);
        for (int k = -1; k <= 1; k++) set(u + k, G, 26, Vox.OAK_WOOD, Form.BEAM_X);
        for (int k = -1; k <= 1; k++) fire(u + k + .5, G + .3, 25.6, 1.3);
        // the stack goes up inside the wall and stands over the roof
        box(u - 1, EAVES, 25, u + 1, G + 27, 26, stone);
        for (int k = -1; k <= 1; k++) set(u + k, G + 28, 25, Vox.BRICK, Form.THICK);
        mark("smoke", u + .5, G + 29, 25.5, S, 1.6);
        mark("hearth 3", u + .5, G, 22.5, S, 3);
        bench(u - 5, G, 22, u - 5, 24);
        bench(u + 5, G, 22, u + 5, 24);
    }

    private void dais() {
        for (int i = 0; i < 3; i++) {
            int a = -14 - i * 2 - (i == 2 ? 1 : 0), half = 7 - i * 2;
            box(-24, G + i, MID - half, a, G + i, MID + half, trim);
            box(-24, G + i, MID - half - 1, a, G + i, MID - half - 1, trim, Form.STAIR_S);
            box(-24, G + i, MID + half + 1, a, G + i, MID + half + 1, trim, Form.STAIR_N);
            box(a + 1, G + i, MID - half, a + 1, G + i, MID + half, trim, Form.STAIR_W);
            set(a + 1, G + i, MID - half - 1, trim, Form.CORNER_SW);
            set(a + 1, G + i, MID + half + 1, trim, Form.CORNER_NW);
        }
        // the seat
        for (int w = MID - 1; w <= MID + 1; w++) for (int h = 3; h < (w == MID ? 9 : 7); h++) set(-22, G + h, w, trim, Form.WALL_W);
        set(-21, G + 3, MID, Vox.BRASS, Form.SLAB);
        for (int s = -1; s <= 1; s += 2) set(-21, G + 3, MID + s, Vox.HEW_TRIM, Form.THICK);
        mark("throne", -20, G + 3, MID + .5, E, 0);
        mark("throne dragon", -18.5, G + 2, MID + 4.5, E, 3);
    }

    /** A low room off the north side, where there is a table with the country on it. */
    private void council() {
        int u0 = -15, u1 = -3, w0 = -6, top = G + 8;
        footing(u0 - 1, w0 - 1, u1 + 1, W0 - 1, G - 1, stone);
        walls(u0, G, w0, u1, top - 1, W0, stone);
        roof(u0, w0, u1, W0 - 1, top, false, 1, 1, false, 0, Mix.SLATE, Mix.PLANK_DARK, trim);
        gable(u0, w0, u1, W0 - 1, top, false, 1, 1, 0, stone);
        clear(u0 + 1, G, w0 + 1, u1 - 1, top + 1, W0 - 1);
        box(u0 + 1, G - 1, w0 + 1, u1 - 1, G - 1, W0 + 1, Mix.of(Vox.CHECKER));
        arch(-12, G, W0, -6, W0 + 1, 7, true, trim, false);
        lancet(-10, G + 2, w0, 3, 6, N, 1, Vox.STAIN_GOLD, trim);
        lancet(u0, G + 3, -1, 2, 4, W, 1, Vox.PANE_LIT, trim);
        lancet(u1, G + 3, -2, 2, 4, E, 1, Vox.PANE_LIT, trim);
        box(-10, G, -2, -8, G, 1, Vox.PLANK_DARK, Form.FULL);
        box(-10, G + 1, -2, -8, G + 1, 1, Vox.CHART, Form.LAYER1);
        int[][] at = {{-9, -4, N}, {-12, -1, W}, {-12, 1, W}, {-6, -1, E}, {-6, 1, E}};
        for (int i = 0; i < 5; i++) {
            chair(at[i][0], G, at[i][1], at[i][2]);
            spot("council " + (i + 1), at[i][0], G, at[i][1], at[i][2] ^ 2);
        }
        chandelier(-9, G + 6, 0, 2);
        mark("council table", -8.5, G + 1, 0, S, 2);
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
        for (int u = -18; u <= 0; u += 9) chandelier(u, G + 14, MID, 4);
        for (int u = -21; u <= 3; u += 6) for (int s = -1; s <= 1; s += 2) banner(u + 1, EAVES, MID + s * 6, W, 8);
        mark("seat orla", -5.5, G, MID + .5, E, 8);
    }
}
