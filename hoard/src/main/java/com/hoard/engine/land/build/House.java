package com.hoard.engine.land.build;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * One house of the town. The plot's middle is the middle of its front wall, and it goes back from there. Say how it differs from its
 * neighbours before calling build.
 */
final class House extends Home {
    final int y, L, R, B, storeys;
    /** The foot of the walls, what fills the frame above, and the roof. */
    Mix foot = Mix.RUBBLE, fill = Mix.LIME, top = Mix.TILE;
    /** Whether the ridge runs along the street, or the gable faces it. */
    boolean along = true, hip, framedBelow;
    double pitch = 1;
    /** How far each storey stands out over the one below, and how far the ridge has sunk. */
    int jetty = 1, sag;
    /** Where the door is, and which end the chimney is at: W, E, or -1 for none. */
    int door, stack = W;
    boolean dormer, bay, porch, lit = true;
    /** Boards on the gable instead of plaster. */
    boolean boarded;

    House(Home p, int y, int wide, int deep, int storeys) {
        super(p.c, p.ox, p.oz, p.turn);
        this.y = y;
        L = -(wide / 2);
        R = L + wide - 1;
        B = -(deep - 1);
        this.storeys = storeys;
    }

    int front(int storey) {
        return storey == 0 ? 0 : jetty > 0 ? 1 : 0;
    }

    int floor(int storey) {
        return y + storey * 4;
    }

    House build() {
        claim(L - 1, B - 1, R + 1, 2);
        footing(L, B, R, 0, y - 1, foot);
        for (int u = L - 1; u <= R + 1; u++) for (int w = B - 1; w <= 2; w++) if (empty(u, y - 1, w)) footing(u, y - 1, w, Mix.COBBLE);
        clear(L - 1, y, B - 1, R + 1, y + storeys * 4 + 10, 2);
        box(L + 1, y - 1, B + 1, R - 1, y - 1, -1, storeys > 2 ? Mix.FLAGS : Mix.PLANK_OLD);
        for (int s = 0; s < storeys; s++) storey(s);
        roof();
        if (storeys == 2) up(1);
        else if (storeys > 2) {
            int u = stack == E ? L + 2 : R - 2;
            for (int s = 1; s < storeys; s++) for (int b = B + 1; b <= B + 4; b++) for (int a = u - 2; a <= u + 2; a++) if (a > L && a < R && floor(s) - 2 >= y && get(a, floor(s) - 2, b) == Vox.TIMBER_LIE) {
                set(a, floor(s) - 2, b, AIR);
                // What has been cut off ends on a corbel under the floor, and not in the air.
                int e = stack == E ? u + 3 : u - 3;
                if (e > L && e < R && get(e, floor(s) - 2, b) == Vox.TIMBER_LIE) set(e, floor(s) - 2, b, Vox.TIMBER_LIE, OVER[stack == E ? E : W]);
            }
            at(u, B + 2, stack == E ? 2 : 3).winding(-1, -1, 1, 1, 1, y, floor(storeys - 1), Mix.PLANK);
            box(u, y, B + 2, u, floor(storeys - 1), B + 2, Mix.TIMBER);
        }
        if (stack >= 0) {
            int u = stack == W ? L + 1 : R - 1, w = B / 2;
            hearth(u, y, w, stack, ridge(u, w) + 3, foot == Mix.RUBBLE ? Mix.RUBBLE : Mix.BRICK);
        }
        openings();
        ivy(L - 1, B, L - 1, front(0), E, y, storeys * 4, .42);
        ivy(R + 1, B, R + 1, front(0), W, y, storeys * 4, .42);
        ivy(L, B - 1, R, B - 1, S, y, storeys * 4 + 1, .5);
        clutter(L - 1, B, L - 1, -1, E, y, .3);
        clutter(R + 1, B, R + 1, -1, W, y, .3);
        clutter(L, B - 1, R, B - 1, S, y, .25);
        return this;
    }

    private void storey(int s) {
        int f = floor(s), w1 = front(s);
        boolean framed = s > 0 || framedBelow;
        Mix wall = framed ? fill : foot;
        walls(L, f, B, R, f + 2, w1, wall);
        if (s == 0 && framed) walls(L, f, B, R, f, w1, foot);
        // the sill, the plate, and posts between
        walls(L, f + 3, B, R, f + 3, front(Math.min(s + 1, storeys - 1)), Mix.BEAM);
        if (framed) for (int h = f; h < f + 3; h++) {
            for (int u = L; u <= R; u++) if (u == L || u == R || (u - L) % 3 == 0 && R - u > 1) {
                set(u, h, w1, Vox.TIMBER);
                set(u, h, B, Vox.TIMBER);
            }
            for (int w = B; w <= w1; w += 3) {
                set(L, h, w, Vox.TIMBER);
                set(R, h, w, Vox.TIMBER);
            }
        }
        if (s + 1 < storeys) {
            int over = front(s + 1);
            box(L + 1, f + 3, B + 1, R - 1, f + 3, over - 1, Mix.PLANK);
            // Not over the foot of the stair, which with two storeys is under the first one.
            for (int w = B + (storeys == 2 ? 3 : 2); w < 0; w += 3) box(L + 1, f + 2, w, R - 1, f + 2, w, Vox.TIMBER_LIE, Form.BEAM_X);
            if (over > w1) for (int u = L; u <= R; u++) if (u == L || u == R || (u - L) % 3 == 0) set(u, f + 2, over, Vox.TIMBER_LIE, OVER[N]);
        }
    }

    private void roof() {
        int f = floor(storeys), w1 = front(storeys - 1);
        clear(L + 1, f - 1, B + 1, R - 1, f - 1, w1 - 1);
        roof(L, B, R, w1, f, along, pitch, 1, hip, sag, top, Mix.PLANK_DARK, hip ? null : Mix.BEAM);
        if (!hip) gable(L, B, R, w1, f, along, pitch, 1, sag, boarded ? Mix.BOARD : fill);
        // a tie beam or two across, to hang things from
        if (along) for (int u = L + 3; u < R - 1; u += 4) box(u, f - 1, B, u, f - 1, w1, Mix.BEAM);
        else for (int w = B + 3; w < w1 - 1; w += 4) box(L, f - 1, w, R, f - 1, w, Mix.BEAM);
        if (!hip && !along) window(-1, f + 1, w1, 2, 2, S, lit, null);
        if (dormer && along) for (int u : R - L > 9 ? new int[]{L + 3, R - 3} : new int[]{(L + R) / 2}) dormer(u, f, w1);
    }

    private void dormer(int u, int f, int w1) {
        clear(u, f, w1 - 3, u, f + 2, w1 - 1);
        for (int k = -1; k <= 1; k++) for (int w = w1 - 3; w <= w1; w++) for (int h = 0; h < 3; h++)
            if (k != 0) set(u + k, f + h, w, w == w1 ? Mix.TIMBER : fill);
        set(u, f, w1, fill);
        set(u, f + 1, w1, lit ? Vox.PANE_LIT : Vox.PANE_DARK, Form.PANE_X);
        set(u, f + 2, w1, fill);
        for (int w = w1 - 4; w <= w1 + 1; w++) {
            for (int k = -2; k <= 2; k++) {
                int h = f + 4 - Math.abs(k);
                if (w < w1 - 2 && !empty(u + k, h, w) && k != 0) continue;
                set(u + k, h, w, top, k == 0 ? Form.SLAB : STAIR[k < 0 ? E : W]);
                if (k == 0) set(u, h - 1, w, w == w1 + 1 ? Mix.BEAM : fill);
            }
        }
    }

    /** The roof's height here, near enough. */
    private int ridge(int u, int w) {
        for (int h = floor(storeys) + 30; h > y; h--) if (!empty(u, h, w)) return h;
        return y;
    }

    /** Stairs along the back wall, starting at the end away from the fire. */
    private void up(int s) {
        int f = floor(s - 1);
        boolean east = stack == E;
        int u = east ? L + 1 : R - 1;
        flight(u, f, B + 1, east ? E : W, 4, 1, Mix.PLANK, s == 1);
        int a = Math.min(u, u + (east ? 3 : -3));
        for (int k = 0; k < 4; k++) add(a + k, f + 4, B + 2, Vox.TIMBER_LIE, Form.RAIL_X);
    }

    private void openings() {
        door(door, y, 0, S, 1, Vox.BOARD);
        set(door - 1, y, 0, Vox.TIMBER);
        set(door - 1, y + 1, 0, Vox.TIMBER);
        set(door + 1, y, 0, Vox.TIMBER);
        set(door + 1, y + 1, 0, Vox.TIMBER);
        box(door - 1, y + 2, 0, door + 1, y + 2, 0, Mix.BEAM);
        set(door, y - 1, 1, Vox.HEW_TRIM);
        for (int s = 0; s < storeys; s++) {
            int f = floor(s), w1 = front(s);
            for (int u = L + 1; u < R; u++) {
                boolean post = (u - L) % 3 == 0;
                if (s == 0 && Math.abs(u - door) < 2 || post || u + 1 >= R && (u - L) % 3 == 2) continue;
                if ((u - L) % 3 == 1 && luck(u, f, 3) < .8) {
                    int wide = u + 1 < R && !(s == 0 && u + 1 == door - 1) ? 2 : 1;
                    window(u + wide - 1, f + 1, w1, wide, s == 0 ? 1 : 2, S, lit && luck(u, f, 4) < .62, null);
                    sill(u, f, w1, wide, S);
                }
            }
            for (int w = B + 2; w < w1 - 1; w += 3) for (int k = 0; k < 2; k++) {
                int u = k == 0 ? L : R, out = k == 0 ? W : E;
                if (stack == out && Math.abs(w - B / 2) < 3 || luck(u, f, w) < .3) continue;
                window(u, f + 1, w, 1, 1, out, lit && luck(u, f + 1, w) < .5, null);
            }
            for (int u = L + 2; u < R - 1; u += 3) if (s > 0 && luck(u, f, B) < .55 && empty(u, f + 1, B + 1)) window(u, f + 1, B, 1, 1, N, lit, null);
        }
        if (bay) bay();
        if (porch) {
            for (int k = -1; k <= 1; k += 2) for (int h = 0; h < 2; h++) set(door + k, y + h, 2, Vox.TIMBER, Form.POST);
            for (int k = -2; k <= 2; k++) for (int w = 1; w <= 2; w++) if (jetty == 0 || w == 2) set(door + k, y + 2, w, top, w == 2 ? Form.STAIR_N : Form.SLAB_TOP);
        }
        torch(door + 1, y + 1, 1, N);
    }

    /** A sill, sometimes with flowers, sometimes shutters. */
    private void sill(int u, int f, int w1, int wide, int out) {
        float l = luck(u, f + 7, w1);
        for (int k = 0; k < wide; k++) {
            if (!empty(u + k, f, w1 + 1)) continue;
            if (l < .45) {
                set(u + k, f, w1 + 1, Vox.PLANK_DARK, Form.SHELF_N);
                if (l < .25 && empty(u + k, f + 1, w1 + 1)) set(u + k, f + 1, w1 + 1, Vox.HERBS);
            } else set(u + k, f, w1 + 1, Vox.TIMBER_LIE, Form.SHELF_N);
        }
        if (l > .4) for (int h = 1; h < (f == y ? 2 : 3); h++) {
            Vox x = l > .8 ? Vox.CLOTH_GREEN : l > .6 ? Vox.BOARD_OLD : Vox.BOARD;
            if (solid(u - 1, f + h, w1)) add(u - 1, f + h, w1 + 1, x, Form.FLAT_N);
            if (solid(u + wide, f + h, w1)) add(u + wide, f + h, w1 + 1, x, Form.FLAT_N);
        }
    }

    /** A window that stands out into the street. */
    private void bay() {
        int u = door > 0 ? L + 2 : R - 3;
        for (int k = 0; k < 3; k++) {
            set(u + k - 1, y, 1, foot);
            set(u + k - 1, y + 1, 1, k == 1 ? Vox.PANE_LIT : Vox.TIMBER, k == 1 ? Form.PANE_X : Form.THICK);
            set(u + k - 1, y + 2, 1, top, Form.STAIR_N);
            set(u + k - 1, y + 1, 0, AIR);
        }
    }

    // ---- insides

    /** What fills the room downstairs, which depends on who lives there. */
    static final int FAMILY = 0, LOOM = 1, SHOP = 2, EMPTY = 3, CHILDREN = 4, CARDS = 5;

    House lived(int kind) {
        int s = stack == E ? -1 : 1, near = stack == E ? R - 3 : L + 3, wide = R - L, mid = B / 2, back = s > 0 ? E : W;
        // where a lantern hangs
        int lu = near + s, lw = mid + (wide > 8 ? 1 : 0);
        if (kind == LOOM) {
            // across the room from the fire, so that the light falls on the work
            for (int k = -1; k <= 1; k++) {
                for (int h = 0; h < 2; h++) set(near + s, y + h, mid + k, k == 0 ? Vox.LINEN : Vox.TIMBER, k == 0 ? Form.PANE_Z : Form.POST);
                set(near + s, y + 2, mid + k, Vox.TIMBER_LIE, Form.BEAM_Z);
            }
            chair(near + s * 2, y, mid, back);
            lu = near + s * 2;
            lw = mid + 1;
        } else if (kind == SHOP) {
            for (int k = -1; k <= 1; k++) set(near + s, y, mid + k, Vox.PLANK_DARK);
            candles(near + s, y + 1, mid - 1);
            set(near + s, y + 1, mid, Vox.BRASS, Form.POT);
            set(near + s, y + 1, mid + 1, Vox.LOAVES, Form.LOW);
        } else if (kind == CARDS) {
            set(near + s, y, mid, Vox.BARREL);
            candles(near + s, y + 1, mid);
            for (int k = 0; k < 4; k++) add(near + s + DU[k], y, mid + DW[k], Vox.PLANK_OLD, Form.STOOL);
        } else if (wide > 8) {
            table(near + s, y, mid, near + s * 2, mid);
            if (kind == EMPTY) for (int k = 1; k < 3; k++) set(near + s * k, y + 1, mid, Vox.PLANK_DARK, Form.STOOL);
            else {
                candles(near + s, y + 1, mid);
                chair(near, y, mid, s > 0 ? W : E);
                if (kind == CHILDREN) bench(near + s, y, mid + 1, near + s * 2, mid + 1);
                else chair(near + s * 3, y, mid, back);
            }
        } else {
            // a small room: the table stands along it, with the chairs on the far side from the fire
            table(near + s, y, mid, near + s, mid + 1);
            if (kind == EMPTY) for (int k = 0; k < 2; k++) set(near + s, y + 1, mid + k, Vox.PLANK_DARK, Form.STOOL);
            else {
                candles(near + s, y + 1, mid);
                if (kind == CHILDREN) bench(near + s * 2, y, mid, near + s * 2, mid + 1);
                else for (int k = 0; k < 2; k++) chair(near + s * 2, y, mid + k, back);
            }
        }
        int far = stack == E ? L + 1 : R - 1;
        // More of them than there are beds for upstairs.
        if (kind == CHILDREN) for (int w = B + 3; w < -1; w += 2) if (empty(far, y, w) && empty(far, y, w + 1)) bed(far, y, w, N, new Vox[]{Vox.CLOTH_GREEN, Vox.CLOTH_RED, Vox.CLOTH_BLUE}[pick(3, far, y, w)]);
        for (int w = -1; w >= B + 3; w--) {
            float l = luck(far, y, w);
            if (!empty(far, y, w) || Math.abs(far - door) < 2 && w == -1 || wide <= 8 && Math.abs(w - mid) < 3 && kind != SHOP && kind != LOOM) continue;
            if (kind == LOOM) {
                if (l < .6) set(far, y, w, Vox.SACK, Form.LOW);
            } else if (kind == EMPTY) {
                if (l < .3) set(far, y, w, Vox.CRATE);
            } else if (l < .3 || kind == SHOP && l < .8) for (int h = 0; h < 3; h++) set(far, y + h, w, h == 1 ? Vox.LOAVES : Vox.JARS);
            else if (l < .55) barrel(far, y, w);
            else if (l < .7) set(far, y, w, Vox.SACK, Form.LOW);
        }
        if (kind == EMPTY) cold();
        else {
            if (kind != CARDS) rug(near + s, y, mid + 1, near + s * 2, mid + 1, luck(1, y, 1) < .5 ? Vox.CLOTH_GREEN : Vox.CLOTH_BLUE);
            lantern(lu, y + 2, lw);
        }
        // With no stairs to go up, they sleep by the wall.
        if (storeys == 1) bed(far, y, B + 1, N, luck(2, y, 2) < .5 ? Vox.CLOTH_RED : Vox.CLOTH_BLUE);
        for (int k = 1; k < storeys; k++) {
            int f = floor(k), w1 = front(k);
            for (int i = 0, u = L + 1; u < R - 1 && i < 3; u += 3, i++) if (empty(u, f, w1 - 2)) bed(u, f, w1 - 1, S, new Vox[]{Vox.CLOTH_RED, Vox.CLOTH_BLUE, Vox.CLOTH_GREEN}[pick(3, u, f, i)]);
            for (int u = L + 2; u < R; u += 3) if (empty(u, f, w1 - 1)) {
                set(u, f, w1 - 1, Vox.CRATE);
                candles(u, f + 1, w1 - 1);
            }
        }
        return this;
    }

    /** Nobody has lit the fire for a long time. */
    private void cold() {
        int u = stack == W ? L + 1 : R - 1, w = B / 2;
        set(u, y, w, Vox.COAL, Form.LAYER1);
        double x = x(u, w) + .5, z = z(u, w) + .5;
        for (java.util.Iterator<com.hoard.engine.land.Places.Place> i = c.places.all.iterator(); i.hasNext(); ) {
            com.hoard.engine.land.Places.Place p = i.next();
            if ((p.name.equals("fire") || p.name.equals("smoke")) && Math.hypot(p.x - x, p.z - z) < 1) i.remove();
        }
    }

    /** Somebody who stays in of an evening, beside the fire. */
    void inside(String name) {
        int u = stack == E ? R - 3 : L + 3, far = 99, at = 0;
        for (int w = B + 2; w < -1; w++) if (Math.abs(w - B / 2 - 1) < far && empty(u, y, w) && empty(u, y + 1, w)) {
            far = Math.abs(w - B / 2 - 1);
            at = w;
        }
        if (far < 99) spot(name, u, y, at, stack);
    }
}
