package com.hoard.engine.land.build;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** Ambrose Tull's tower, put up a storey at a time by people who had each fallen out with the last. */
final class Crooked extends Home {
    private final int y;
    private final Mix stone = Mix.HEW.damp(Vox.HEW_MOSS, 70, 60), trim = Mix.HEW_TRIM;

    Crooked(Home p, int y) {
        super(p.c, p.ox, p.oz, p.turn);
        this.y = y;
    }

    void build() {
        // each storey: how far off the middle, how wide, how high it starts
        int[][] at = {{0, 0}, {0, 0}, {1, -1}, {0, -1}, {-1, 0}, {1, 0}};
        double[] r = {7.2, 6.9, 6.2, 5.7, 6.5, 7.6};
        int[] from = {0, 11, 23, 35, 47, 56, 66};
        for (int b = -9; b <= 9; b++) for (int a = -9; a <= 9; a++) {
            double d = dist(a, b);
            if (d <= 8.3) footing(a, y + (d <= 7.2 ? 0 : 2), b, stone);
            if (d > 7.2 && d <= 8.3) set(a, y + 3, b, trim, STAIR[side(a, b) ^ 2]);
        }
        for (int i = 0; i < 6; i++) {
            int u = at[i][0], w = at[i][1];
            Mix m = i < 4 ? stone : i == 4 ? Mix.LIME : Mix.OCHRE;
            drum(u, y + from[i], y + from[i + 1] - 1, w, r[i], r[i] - 1.7, m);
            hollow(u, y + from[i], y + from[i + 1] - 1, w, r[i] - 1.7);
            if (i > 0) for (int b = -10; b <= 10; b++) for (int a = -10; a <= 10; a++) {
                // whatever sticks out past the storey below is carried on brackets, and whatever is left uncovered gets a little roof
                double d = dist(a - u, b - w), e = dist(a - at[i - 1][0], b - at[i - 1][1]);
                if (d <= r[i] && e > r[i - 1]) {
                    set(a, y + from[i] - 1, b, trim, OVER[side(a - u, b - w) ^ 2]);
                    if (d > r[i] - 1.7) set(a, y + from[i], b, trim);
                } else if (e <= r[i - 1] && d > r[i]) set(a, y + from[i], b, Mix.SLATE, STAIR[side(a - at[i - 1][0], b - at[i - 1][1]) ^ 2]);
            }
            if (i >= 4) for (int b = -9; b <= 9; b++) for (int a = -9; a <= 9; a++) {
                double d = dist(a, b);
                if (d > r[i] || d <= r[i] - 1.05) continue;
                for (int h = from[i]; h < from[i + 1]; h++) if (h == from[i] || h == from[i + 1] - 1) set(u + a, y + h, w + b, Vox.TIMBER_LIE);
                else if (Math.floorMod((int) Math.round(Math.atan2(b, a) * r[i]), 4) == 0) set(u + a, y + h, w + b, Vox.TIMBER);
            }
        }
        // the stair runs in the middle all the way, and every storey has a floor round it
        int top = y + 56;
        int[] floors = {y, y + 11, y + 23, y + 35, y + 47, top};
        for (int f = 1; f < floors.length; f++) for (int b = -8; b <= 8; b++) for (int a = -8; a <= 8; a++)
            if (dist(a - at[f][0], b - at[f][1]) <= r[f] - 1.2) set(a, floors[f] - 1, b, Mix.PLANK);
        winding(-1, -1, 1, 1, 1, y, top, Mix.PLANK_DARK);
        box(0, y, 0, 0, top + 1, 0, trim);
        candles(0, top + 2, 0);
        // windows here and there, each somebody else's idea of one
        for (int i = 0; i < 6; i++) for (int s = 0; s < 4; s++) {
            if (i == 0 && s == E || Noise.at(i, s, 77) < .25) continue;
            int R = (int) r[i], u = at[i][0] + DU[s] * R, w = at[i][1] + DW[s] * R, h = y + Math.min(from[i] + 2 + pick(4, i, s, 3), from[i + 1] - 4);
            for (int d = 0; d < 2; d++) for (int k = 0; k < (i > 3 ? 2 : 3); k++) set(u - DU[s] * d, h + k, w - DW[s] * d, d == 0 ? Vox.PANE_LIT : AIR, d == 0 ? (s % 2 == 0 ? Form.PANE_X : Form.PANE_Z) : Form.FULL);
            add(u + DU[s], h - 1, w + DW[s], Vox.HEW_TRIM, SHELF[s ^ 2]);
        }
        // the roof leans as if it had heard something
        int roof = y + 66;
        for (int k = 0; k < 28; k++) {
            double lean = k * k / 110.0, rr = 8.7 * Math.pow(1 - k / 28.0, 1.12), cu = 1 + lean * .4, cw = lean;
            for (int b = -10; b <= 18; b++) for (int a = -10; a <= 14; a++) {
                double d = Math.hypot(a - cu, b - cw);
                if (d <= rr + .3 && (d > rr - 2.2 || k > 21)) set(a, roof + k, b, Mix.SLATE, d > rr - .35 ? Form.SLAB : Form.FULL);
            }
        }
        finial(4, roof + 28, 7, 3, null);
        chimney(-5, y + 60, -2, roof + 9, Mix.BRICK);
        ground();
        workroom(y + 11);
        study(top);
    }

    /** A place on the wall of a round room, so many eighths of the way round from the east, with this much floor between it and the middle. */
    private int[] round(double u, double w, double r, int eighth) {
        return new int[]{(int) Math.round(u + Math.cos(eighth * Math.PI / 4) * r), (int) Math.round(w + Math.sin(eighth * Math.PI / 4) * r)};
    }

    /** Shelves round a room, but not across its windows. */
    private void shelves(int u, int w, double in, int f, int high, double much) {
        for (int b = -7; b <= 7; b++) for (int a = -7; a <= 7; a++) {
            double d = dist(a, b);
            if (d > in || d <= in - 1 || Math.abs(a) < 2 || Math.abs(b) < 2 || luck(a, f, b) > much || !empty(u + a, f, w + b)) continue;
            for (int h = 0; h < high; h++) set(u + a, f + h, w + b, h == high - 1 || luck(a, f + h, b) < .25 ? Vox.JARS : Vox.BOOKS);
            if (luck(a, f + 9, b) < .5) candles(u + a, f + high, w + b);
        }
    }

    private void ground() {
        clear(4, y, 0, 9, y + 2, 1);
        clear(8, y, -2, 11, y + 3, 3);
        for (int h = 0; h < 4; h++) for (int s = 0; s < 2; s++) set(7, y + h, s == 0 ? -1 : 2, trim);
        for (int s = 0; s < 2; s++) set(7, y + 3, s, trim);
        spot("door tower", 7, y, 0, E);
        torch(8, y + 2, 2, W);
        torch(8, y + 2, -1, W);
        disc(0, y - 1, 0, 5.4, Mix.FLAGS);
        box(0, y - 1, 0, 0, y - 1, 0, trim);
        stores(-4, y, 2, -2, 4, .8);
        shelves(0, 0, 5.4, y, 3, .35);
        for (int i = 0; i < 26; i++) {
            int a = pick(11, i, 1, 1) - 5, b = pick(11, i, 2, 1) - 5;
            if (dist(a, b) < 5.3 && dist(a, b) > 3.8 && a < 3 && empty(a, y, b)) candles(a, y, b);
        }
        lantern(3, y + 7, 2);
        lantern(-3, y + 6, -2);
        banner(-1, y + 9, -5, S, 5);
        // the two storeys between are where things are put that may be needed
        for (int i = 2; i < 5; i++) {
            int f = y + new int[]{0, 0, 23, 35, 47}[i], u = new int[]{0, 0, 1, 0, -1}[i], w = new int[]{0, 0, -1, -1, 0}[i];
            double in = new double[]{0, 0, 4.5, 4, 4.8}[i];
            shelves(u, w, in, f, i == 3 ? 4 : 2, i == 3 ? .9 : .5);
            for (int k = 1; k < 8; k += 2) {
                int[] p = round(u, w, in - 1.4, k);
                if (!empty(p[0], f, p[1])) continue;
                if (k == 1 || i == 3) candles(p[0], f, p[1]);
                else if (k == 3) set(p[0], f, p[1], Vox.CRATE);
                else barrel(p[0], f, p[1]);
            }
            lantern(u + 3, f + 5, w + 1);
            lantern(u - 2, f + 4, w - 2);
        }
    }

    /** Where he works: everything within reach of one chair, and nothing where he left it. */
    private void workroom(int f) {
        shelves(0, 0, 5.2, f, 5, .85);
        for (int a = -1; a <= 1; a++) for (int b = 2; b <= 4; b++) set(a, f - 1, b, a == 0 && b == 3 ? Vox.SIGIL : Vox.TOMB);
        // the pot, over a fire that does not mind the floorboards
        set(3, f - 1, 3, Vox.TOMB);
        set(3, f, 3, Vox.EMBERS, Form.LAYER1);
        set(3, f + 1, 3, Vox.IRON, Form.CAULDRON);
        fire(3.5, f + .2, 3.5, .5);
        for (int k = 2; k < 9; k++) if (empty(3, f + k, 3)) set(3, f + k, 3, Vox.CHAIN, Form.PANE_X);
        // the table
        table(-4, f, -1, -3, 1);
        set(-4, f + 1, 0, Vox.CHART, Form.LAYER1);
        set(-3, f + 1, 0, Vox.CHART, Form.LAYER1);
        candles(-4, f + 1, -1);
        candles(-3, f + 1, 1);
        set(-4, f + 1, 2, Vox.BRASS, Form.POT);
        chair(-2, f, 0, E);
        // a twig of what this is all about, under glass
        set(3, f, -3, Vox.PALE_TRIM, Form.PILLAR);
        set(3, f + 1, -3, Vox.BLOSSOM, Form.POT);
        set(-3, f, 3, Vox.PALE_TRIM, Form.LAYER6);
        set(-3, f + 1, 3, Vox.BONES, Form.LAYER2);
        candles(-3, f, -3);
        candles(4, f, 1);
        lantern(3, f + 5, -2);
        lantern(-3, f + 5, 2);
        lantern(-2, f + 6, -3);
        rug(2, f, -1, 4, 0, Vox.RUG);
        spot("person tull", 2, f, 2, W);
    }

    /** Where he looks at the sun, and has been keeping notes. */
    private void study(int f) {
        shelves(1, 0, 5.8, f, 3, .7);
        bed(-3, f, -3, N, Vox.CLOTH_BLUE);
        set(-2, f, -4, Vox.CRATE);
        candles(-2, f + 1, -4);
        // the glass: it points at the window in the west, on three legs
        set(-3, f, 2, Vox.TIMBER, Form.POST);
        set(-3, f + 1, 2, Vox.BRASS, Form.BEAM_X);
        set(-4, f + 1, 1, Vox.BRASS, Form.THICK);
        table(4, f, 2, 5, 2);
        set(4, f + 1, 2, Vox.CHART, Form.LAYER1);
        candles(5, f + 1, 2);
        chair(4, f, 3, S);
        table(3, f, -4, 4, -4);
        set(3, f + 1, -4, Vox.BRASS, Form.POT);
        set(4, f + 1, -4, Vox.CHART, Form.LAYER1);
        rug(3, f, -2, 5, 0, Vox.RUG);
        for (int k = 1; k < 8; k += 2) {
            int[] p = round(1, 0, 4.4, k);
            if (empty(p[0], f, p[1])) candles(p[0], f, p[1]);
        }
        lantern(3, f + 5, -2);
        lantern(-1, f + 5, 3);
        lantern(2, f + 6, 3);
        spot("chest 3", 0, f, 4, N);
        // some panes have been taken out to look through, at the height of his eye. It is very cold in here
        for (int u = -4; u >= -9; u--) for (int w = -1; w <= 1; w++) for (int k = 1; k < 4; k++) set(u, f + k, w, AIR);
        spot("sight study", -4, f, 0, W);
    }
}
