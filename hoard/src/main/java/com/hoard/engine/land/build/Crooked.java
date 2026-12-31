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
        double[] r = {5.5, 5.2, 4.7, 4.7, 5.6, 6.4};
        int[] from = {0, 11, 23, 35, 47, 56, 66};
        for (int b = -8; b <= 8; b++) for (int a = -8; a <= 8; a++) {
            double d = dist(a, b);
            if (d <= 6.6) footing(a, y + (d <= 5.5 ? 0 : 2), b, stone);
            if (d > 5.5 && d <= 6.6) set(a, y + 3, b, trim, STAIR[side(a, b) ^ 2]);
        }
        for (int i = 0; i < 6; i++) {
            int u = at[i][0], w = at[i][1];
            Mix m = i < 4 ? stone : i == 4 ? Mix.LIME : Mix.OCHRE;
            drum(u, y + from[i], y + from[i + 1] - 1, w, r[i], r[i] - 1.7, m);
            hollow(u, y + from[i], y + from[i + 1] - 1, w, r[i] - 1.7);
            if (i > 0) for (int b = -8; b <= 8; b++) for (int a = -8; a <= 8; a++) {
                // whatever sticks out past the storey below is carried on brackets, and whatever is left uncovered gets a little roof
                double d = dist(a - u, b - w), e = dist(a - at[i - 1][0], b - at[i - 1][1]);
                if (d <= r[i] && e > r[i - 1]) {
                    set(a, y + from[i] - 1, b, trim, OVER[side(a - u, b - w) ^ 2]);
                    set(a, y + from[i], b, trim);
                } else if (e <= r[i - 1] && d > r[i]) set(a, y + from[i], b, Mix.SLATE, STAIR[side(a - at[i - 1][0], b - at[i - 1][1]) ^ 2]);
            }
            if (i >= 4) for (int b = -8; b <= 8; b++) for (int a = -8; a <= 8; a++) {
                double d = dist(a, b);
                if (d > r[i] || d <= r[i] - 1.05) continue;
                for (int h = from[i]; h < from[i + 1]; h++) if (h == from[i] || h == from[i + 1] - 1) set(u + a, y + h, w + b, Vox.TIMBER_LIE);
                else if (Math.floorMod((int) Math.round(Math.atan2(b, a) * r[i]), 4) == 0) set(u + a, y + h, w + b, Vox.TIMBER);
            }
        }
        // the stair runs in the middle all the way, and every storey has a floor round it
        int top = y + 56;
        int[] floors = {y, y + 11, y + 23, y + 35, y + 47, top};
        for (int f = 1; f < floors.length; f++) for (int b = -7; b <= 7; b++) for (int a = -7; a <= 7; a++)
            if (empty(a, floors[f] - 1, b) && dist(a - at[f][0], b - at[f][1]) <= r[f] - 1.2) set(a, floors[f] - 1, b, Mix.PLANK);
        winding(-1, -1, 1, 1, 1, y, top, Mix.PLANK_DARK);
        box(0, y, 0, 0, top + 1, 0, trim);
        candles(0, top + 2, 0);
        // windows here and there, each somebody else's idea of one
        for (int i = 0; i < 6; i++) for (int s = 0; s < 4; s++) {
            if (i == 0 && s == E || Noise.at(i, s, 77) < .25) continue;
            int R = (int) r[i], u = at[i][0] + DU[s] * R, w = at[i][1] + DW[s] * R, h = y + Math.min(from[i] + 2 + pick(4, i, s, 3), from[i + 1] - 4);
            for (int d = 0; d < 3; d++) for (int k = 0; k < (i > 3 ? 2 : 3); k++) set(u - DU[s] * d, h + k, w - DW[s] * d, d == 1 ? Vox.PANE_LIT : AIR, d == 1 ? (s % 2 == 0 ? Form.PANE_X : Form.PANE_Z) : Form.FULL);
            add(u + DU[s], h - 1, w + DW[s], Vox.HEW_TRIM, SHELF[s ^ 2]);
        }
        // the roof leans as if it had heard something
        int roof = y + 66;
        for (int k = 0; k < 24; k++) {
            double lean = k * k / 90.0, rr = 7.3 * Math.pow(1 - k / 24.0, 1.12), cu = 1 + lean * .4, cw = lean;
            for (int b = -9; b <= 16; b++) for (int a = -9; a <= 12; a++) {
                double d = Math.hypot(a - cu, b - cw);
                if (d <= rr + .3 && (d > rr - 2.2 || k > 18)) set(a, roof + k, b, Mix.SLATE, d > rr - .35 ? Form.SLAB : Form.FULL);
            }
        }
        finial(3, roof + 24, 6, 3, null);
        chimney(-4, y + 60, -2, roof + 9, Mix.BRICK);
        ground();
        workroom(y + 11);
        study(top);
    }

    private void ground() {
        clear(3, y, 0, 7, y + 2, 1);
        clear(7, y, -2, 9, y + 3, 3);
        for (int h = 0; h < 4; h++) for (int s = 0; s < 2; s++) set(6, y + h, s == 0 ? -1 : 2, trim);
        for (int s = 0; s < 2; s++) set(6, y + 3, s, trim);
        spot("door tower", 6, y, 0, E);
        torch(7, y + 2, 2, W);
        stores(-3, y, 2, -2, 3, 1);
        for (int s = -1; s <= 1; s++) set(s, y, -3, Vox.BOOKS);
        for (int i = 0; i < 9; i++) {
            int a = pick(9, i, 1, 1) - 4, b = pick(9, i, 2, 1) - 4;
            if (dist(a, b) < 3.7 && dist(a, b) > 1.6 && a < 2 && empty(a, y, b)) candles(a, y, b);
        }
    }

    private void workroom(int f) {
        for (int b = -4; b <= 4; b++) for (int a = -4; a <= 4; a++) {
            double d = dist(a, b);
            if (d <= 3.4 && d > 2.8 && empty(a, f, b) && luck(a, f, b) < .55) for (int h = 0; h < 5; h++) set(a, f + h, b, luck(a, f + h, b) < .7 ? Vox.BOOKS : Vox.JARS);
        }
        set(2, f, 2, Vox.IRON, Form.CAULDRON);
        set(-2, f, 2, Vox.PLANK_DARK, Form.TABLE);
        set(-2, f + 1, 2, Vox.CHART, Form.LAYER1);
        set(-2, f, -2, Vox.PLANK_DARK, Form.TABLE);
        candles(-2, f + 1, -2);
        set(2, f, -2, Vox.PALE_TRIM, Form.PILLAR);
        set(2, f + 1, -2, Vox.BLOSSOM, Form.POT);
        spot("person tull", 2, f, 1, W);
    }

    private void study(int f) {
        for (int b = -6; b <= 6; b++) for (int a = -6; a <= 6; a++) {
            double d = dist(a - 1, b);
            if (d <= 4.7 && d > 3.9 && empty(a, f, b) && luck(a, f, b) < .5) for (int h = 0; h < 3; h++) set(a, f + h, b, Vox.BOOKS);
        }
        bed(1, f, -4, W, Vox.CLOTH_BLUE);
        set(4, f, 2, Vox.PLANK_DARK, Form.TABLE);
        set(4, f + 1, 2, Vox.BRASS, Form.POT);
        candles(3, f, 3);
        spot("chest 3", -2, f, 3, N);
        spot("sight study", 3, f, 0, E);
    }
}
