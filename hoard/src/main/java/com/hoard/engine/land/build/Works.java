package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/** The big pieces: towers, curtain walls, chimneys, windows, whole houses. */
class Works extends Plot {
    Works(Country c, int ox, int oz, int turn) {
        super(c, ox, oz, turn);
    }

    /** Between the merlons as well it is higher than anybody jumps: nobody goes over the edge of this place by mistake. */
    boolean shut;

    @Override
    Works at(int u, int w, int more) {
        return new Works(c, x(u, w), z(u, w), turn + more);
    }

    static double dist(int u, int w) {
        return Math.hypot(u, w);
    }

    // ---- round things

    void disc(int u, int y, int w, double r, Mix m) {
        ring(u, y, w, r, -1, m, Form.FULL);
    }

    /** Everything further than in and no further than out from the middle. */
    void ring(int u, int y, int w, double out, double in, Mix m, Form f) {
        int R = (int) Math.ceil(out);
        for (int b = -R; b <= R; b++) for (int a = -R; a <= R; a++) if (dist(a, b) <= out && dist(a, b) > in) set(u + a, y, w + b, m, f);
    }

    void drum(int u, int y0, int y1, int w, double out, double in, Mix m) {
        for (int y = y0; y <= y1; y++) ring(u, y, w, out, in, m, Form.FULL);
    }

    void hollow(int u, int y0, int y1, int w, double r) {
        for (int y = y0; y <= y1; y++) ring(u, y, w, r, -1, Mix.of(Vox.AIR), Form.FULL);
    }

    /** Which side of a circle this is on. */
    static int side(double a, double b) {
        return Math.abs(a) > Math.abs(b) ? (a > 0 ? E : W) : b > 0 ? S : N;
    }

    /**
     * A round tower, solid stone round a hollow: a spreading foot, a string course, and at the top corbels carrying a parapet.
     * The walk behind the parapet is on top - 1; hollow from the floor up to there.
     */
    void tower(int u, int w, double r, double thick, int y, int top, Mix m, Mix trim) {
        for (int b = (int) -r - 3; b <= r + 3; b++)
            for (int a = (int) -r - 3; a <= r + 3; a++) {
                double d = dist(a, b);
                if (d <= r + 2.2) footing(u + a, y + (d <= r ? 0 : d <= r + 1.2 ? 2 : 0), w + b, m);
                if (d > r && d <= r + 1.2) set(u + a, y + 3, w + b, m, STAIR[side(a, b) ^ 2]);
            }
        drum(u, y, top - 1, w, r, r - thick, m);
        hollow(u, y, top - 2, w, r - thick);
        crown(u, w, r, top, m, trim);
    }

    /** What finishes a round tower. */
    void crown(int u, int w, double r, int top, Mix m, Mix trim) {
        int R = (int) Math.ceil(r + 2);
        for (int b = -R; b <= R; b++)
            for (int a = -R; a <= R; a++) {
                double d = dist(a, b);
                if (d <= r) {
                    set(u + a, top - 1, w + b, m);
                    continue;
                }
                if (d > r + 1.05) continue;
                int s = side(a, b);
                boolean arm = ((a + b) & 1) == 0;
                if (arm) set(u + a, top - 3, w + b, trim, OVER[s ^ 2]);
                set(u + a, top - 2, w + b, arm ? trim : m, arm ? Form.FULL : OVER[s ^ 2]);
                set(u + a, top - 1, w + b, trim);
                set(u + a, top, w + b, m);
                if (Math.floorMod((int) Math.round(Math.atan2(b, a) * (r + 1) / 1.35), 2) == 0) {
                    set(u + a, top + 1, w + b, m);
                    set(u + a, top + 2, w + b, trim, Form.SLAB);
                } else if (shut) set(u + a, top + 1, w + b, trim, Form.SLAB);
            }
    }

    /** Something gilt at the top of a roof, and perhaps the flag of whoever holds the place: any cloth will do to ask for it. The wind is from the sun. */
    void finial(int u, int y, int w, int pole, Vox flag) {
        for (int k = 1; k < 5 && !solid(u, y - k, w); k++) set(u, y - k, w, Vox.IRON, Form.PILLAR);
        for (int k = 0; k < pole; k++) set(u, y + k, w, k < 1 ? Vox.BRASS : Vox.IRON, k < 1 ? Form.PILLAR : Form.ROD);
        set(u, y + pole, w, Vox.BRASS, Form.POT);
        if (flag != null) c.places.mark("banner " + holder() + " fly", x(u, w) + .5, y + pole, z(u, w) + .5, -90, 3.5f);
    }

    // ---- square things

    /** Battlements along a line, on top of what is there. */
    void merlons(int u0, int y, int w0, int u1, int w1, Mix m, Mix trim) {
        int n = Math.max(Math.abs(u1 - u0), Math.abs(w1 - w0));
        for (int i = 0; i <= n; i++) {
            int u = u0 + Integer.signum(u1 - u0) * i, w = w0 + Integer.signum(w1 - w0) * i;
            set(u, y, w, m);
            if (i % 3 != 2 || i == n) {
                set(u, y + 1, w, m);
                set(u, y + 2, w, trim, Form.SLAB);
            } else if (shut) set(u, y + 1, w, trim, Form.SLAB);
        }
    }

    /**
     * A square tower with the same crown as the round one, cornered with dressed stone. Its walls are the rectangle's edge, two thick if said.
     */
    void block(int u0, int w0, int u1, int w1, int y, int top, int thick, Mix m, Mix trim) {
        for (int w = w0 - 1; w <= w1 + 1; w++)
            for (int u = u0 - 1; u <= u1 + 1; u++) {
                boolean out = u < u0 || u > u1 || w < w0 || w > w1;
                footing(u, out ? y + 1 : y, w, m);
            }
        course(u0, y + 2, w0, u1, w1, trim, STAIR);
        for (int k = 0; k < thick; k++) walls(u0 + k, y, w0 + k, u1 - k, top - 1, w1 - k, m);
        clear(u0 + thick, y, w0 + thick, u1 - thick, top - 2, w1 - thick);
        box(u0, top - 1, w0, u1, top - 1, w1, m);
        for (int h = y + 3; h < top - 2; h++) if ((h - y) % 4 < 2) for (int k = 0; k < 4; k++) set(k % 2 == 0 ? u0 : u1, h, k < 2 ? w0 : w1, trim);
        for (int u = u0 - 1; u <= u1 + 1; u++) for (int k = 0; k < 2; k++) corbel(u, top, k == 0 ? w0 - 1 : w1 + 1, k == 0 ? N : S, (u - u0 & 1) == 0, m, trim);
        for (int w = w0; w <= w1; w++) for (int k = 0; k < 2; k++) corbel(k == 0 ? u0 - 1 : u1 + 1, top, w, k == 0 ? W : E, (w - w0 & 1) == 0, m, trim);
        merlons(u0 - 1, top, w0 - 1, u1 + 1, w0 - 1, m, trim);
        merlons(u0 - 1, top, w1 + 1, u1 + 1, w1 + 1, m, trim);
        merlons(u0 - 1, top, w0 - 1, u0 - 1, w1 + 1, m, trim);
        merlons(u1 + 1, top, w0 - 1, u1 + 1, w1 + 1, m, trim);
    }

    private void corbel(int u, int top, int w, int out, boolean arm, Mix m, Mix trim) {
        if (arm) set(u, top - 3, w, trim, OVER[out ^ 2]);
        set(u, top - 2, w, arm ? trim : m, arm ? Form.FULL : OVER[out ^ 2]);
        set(u, top - 1, w, trim);
    }

    /**
     * A length of curtain wall along u or w, five thick: battlements on the outer side, a walk at walk - 1, a low rail inside.
     * @param out which way the enemy is
     */
    void curtain(int u0, int w0, int u1, int w1, int out, int walk, Mix m, Mix trim) {
        int n = Math.max(Math.abs(u1 - u0), Math.abs(w1 - w0)), du = Integer.signum(u1 - u0), dw = Integer.signum(w1 - w0), in = out ^ 2;
        for (int i = 0; i <= n; i++) {
            int u = u0 + du * i, w = w0 + dw * i;
            for (int k = 0; k < 5; k++) {
                int a = u + DU[in] * k, b = w + DW[in] * k, g = ground(a, b);
                footing(a, walk - 1, b, m);
                if (k == 2 || g < walk - 6) footing(a, Math.min(g, walk - 2), b, m);
                clear(a, walk, b, a, walk + 3, b);
            }
            int a = u + DU[out], b = w + DW[out], g = ground(a, b);
            for (int h = 0; h < 3; h++) if (g + h + 1 < walk - 4) set(a, g + h + 1, b, m, h < 2 ? Form.FULL : STAIR[in]);
            if (i % 11 == 5) for (int h = g + 1; h < walk - 4; h++) set(a, h, b, m, h == walk - 5 ? STAIR[in] : Form.FULL);
            corbel(a, walk + 1, b, out, (i & 1) == 0, m, trim);
            set(a, walk, b, m);
            if (i % 3 != 2) {
                set(a, walk + 1, b, m);
                set(a, walk + 2, b, trim, Form.SLAB);
            } else if (shut) set(a, walk + 1, b, trim, Form.SLAB);
            set(u + DU[in] * 4, walk, w + DW[in] * 4, trim, Form.SLAB);
        }
    }

    // ---- windows

    /** Looks out through a wall one thick that runs along u or w. Tall ones get a head. */
    void window(int u, int y, int w, int wide, int high, int out, boolean lit, Mix trim) {
        int side = (out + 1) & 3;
        Form pane = out % 2 == 0 ? Form.PANE_X : Form.PANE_Z;
        for (int k = 0; k < wide; k++)
            for (int h = 0; h < high; h++) {
                int a = u + DU[side] * k, b = w + DW[side] * k;
                set(a, y + h, b, lit ? Vox.PANE_LIT : Vox.PANE_DARK, pane);
            }
        if (trim == null) return;
        for (int k = 0; k < wide; k++) {
            int a = u + DU[side] * k + DU[out], b = w + DW[side] * k + DW[out];
            if (empty(a, y - 1, b)) set(a, y - 1, b, trim, Plot.SHELF[out ^ 2]);
        }
    }

    /** A slit to shoot through, however thick the wall, with a splay inside and perhaps a light behind it. */
    void slit(int u, int y, int w, int out, int thick, int high, boolean lit) {
        int in = out ^ 2;
        for (int h = 0; h < high; h++) {
            int x = x(u, w), z = z(u, w);
            Vox k = v.vox(x, y + h, z);
            set(u, y + h, w, k.solid ? k : Vox.HEW, out % 2 == 0 ? Form.SLIT_X : Form.SLIT_Z);
            for (int d = 1; d < thick; d++) set(u + DU[in] * d, y + h, w + DW[in] * d, lit && d == 1 ? Vox.PANE_LIT : AIR, lit && d == 1 ? (out % 2 == 0 ? Form.PANE_X : Form.PANE_Z) : Form.FULL);
        }
    }

    /** Tall and pointed, one or more lights wide, in a wall of any thickness. */
    void lancet(int u, int y, int w, int wide, int high, int out, int thick, Vox glass, Mix trim) {
        int side = (out + 1) & 3, in = out ^ 2;
        for (int k = 0; k < wide; k++)
            for (int h = 0; h < high; h++)
                for (int d = 0; d < thick; d++) {
                    int a = u + DU[side] * k + DU[in] * d, b = w + DW[side] * k + DW[in] * d, from = Math.min(k, wide - 1 - k);
                    boolean head = wide == 1 ? false : h >= high - (wide + 1) / 2 && from < h - (high - (wide + 1) / 2) + 0;
                    if (head) continue;
                    if (d == thick / 2 && glass != null) set(a, y + h, b, glass, out % 2 == 0 ? Form.PANE_X : Form.PANE_Z);
                    else set(a, y + h, b, AIR);
                }
        if (trim == null) return;
        for (int h = 0; h < high; h++) {
            set(u - DU[side], y + h, w - DW[side], trim);
            set(u + DU[side] * wide, y + h, w + DW[side] * wide, trim);
        }
        for (int k = 0; k < wide; k++) {
            set(u + DU[side] * k, y - 1, w + DW[side] * k, trim);
            set(u + DU[side] * k, y + high, w + DW[side] * k, trim);
        }
    }

    // ---- chimneys

    /** A stack from here up to its pot, with a shoulder, and smoke at the top. */
    void chimney(int u, int y, int w, int top, Mix m) {
        for (int h = y; h < top; h++) set(u, h, w, m);
        for (int k = 0; k < 4; k++) add(u + DU[k], top - 1, w + DW[k], Vox.HEW_TRIM, OVER[k ^ 2]);
        set(u, top, w, Vox.BRICK, Form.THICK);
        set(u, top + 1, w, Vox.BRICK, Form.POT);
        mark("smoke", u + .5, top + 1.7, w + .5, S, 1);
    }

    /** A bundled column with a base and a spreading head: its foot on y, its head finishing at top. */
    void column(int u, int y, int w, int top, Mix m, Mix trim) {
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) {
            boolean corner = a != 0 && b != 0;
            for (int h = y; h <= top; h++) if (!corner) set(u + a, h, w + b, m);
            else set(u + a, h, w + b, trim, h < y + 3 || h > top - 1 ? Form.FULL : a > 0 ? (b > 0 ? Form.CORNER_NW : Form.CORNER_SW) : b > 0 ? Form.CORNER_NE : Form.CORNER_SE);
            if (corner) for (int h = y + 3; h < top; h++) set(u + a, h, w + b, trim, Form.POST);
        }
        for (int s = 0; s < 4; s++) for (int k = -1; k <= 1; k++) {
            int a = u + DU[s] * 2 + DU[(s + 1) & 3] * k, b = w + DW[s] * 2 + DW[(s + 1) & 3] * k;
            set(a, y + 1, b, trim, STAIR[s ^ 2]);
            set(a, y, b, trim);
            set(a, top, b, trim, OVER[s ^ 2]);
        }
    }
}
