package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Volume;
import com.hoard.engine.land.Vox;

/**
 * A place to build, with directions of its own: u runs right, w runs towards whoever stands in front, y is the country's own height.
 * Everything here is given in the plot's numbers, so that one house can face any way.
 */
class Plot {
    static final Form[] STAIR = {Form.STAIR_N, Form.STAIR_E, Form.STAIR_S, Form.STAIR_W}, OVER = {Form.OVER_N, Form.OVER_E, Form.OVER_S, Form.OVER_W};
    static final Form[] FLAT = {Form.FLAT_N, Form.FLAT_E, Form.FLAT_S, Form.FLAT_W}, WALL = {Form.WALL_N, Form.WALL_E, Form.WALL_S, Form.WALL_W};
    static final Form[] TORCH = {Form.TORCH_N, Form.TORCH_E, Form.TORCH_S, Form.TORCH_W}, CHAIR = {Form.CHAIR_N, Form.CHAIR_E, Form.CHAIR_S, Form.CHAIR_W};
    static final Form[] SHELF = {Form.SHELF_N, Form.SHELF_E, Form.SHELF_S, Form.SHELF_W};
    /** North, east, south, west. */
    static final int N = 0, E = 1, S = 2, W = 3;
    static final int[] DU = {0, 1, 0, -1}, DW = {-1, 0, 1, 0};
    static final Vox AIR = Vox.AIR;

    final Country c;
    final Volume v;
    final int ox, oz, turn;

    /** @param turn how many quarters clockwise it is turned, seen from above: at 0 its front looks south */
    Plot(Country c, int ox, int oz, int turn) {
        this.c = c;
        this.v = c.v;
        this.ox = ox;
        this.oz = oz;
        this.turn = turn & 3;
    }

    /** Another, with its middle here and turned this much more. */
    Plot at(int u, int w, int more) {
        return new Plot(c, x(u, w), z(u, w), turn + more);
    }

    int x(int u, int w) {
        return ox + (turn == 0 ? u : turn == 1 ? -w : turn == 2 ? -u : w);
    }

    int z(int u, int w) {
        return oz + (turn == 0 ? w : turn == 1 ? u : turn == 2 ? -w : -u);
    }

    // ---- one block at a time

    void set(int u, int y, int w, Vox x) {
        v.set(x(u, w), y, z(u, w), x);
    }

    void set(int u, int y, int w, Vox x, Form f) {
        v.set(x(u, w), y, z(u, w), x, f.turned(turn));
    }

    void set(int u, int y, int w, Mix m) {
        int x = x(u, w), z = z(u, w);
        v.set(x, y, z, m.at(x, y, z));
    }

    void set(int u, int y, int w, Mix m, Form f) {
        int x = x(u, w), z = z(u, w);
        v.set(x, y, z, m.cell(x, y, z, f.turned(turn)));
    }

    /** Only if there is nothing there. */
    void add(int u, int y, int w, Vox x, Form f) {
        if (get(u, y, w) == AIR) set(u, y, w, x, f);
    }

    Vox get(int u, int y, int w) {
        return v.vox(x(u, w), y, z(u, w));
    }

    boolean empty(int u, int y, int w) {
        return get(u, y, w) == AIR;
    }

    boolean solid(int u, int y, int w) {
        return get(u, y, w).solid;
    }

    /** 0 to 1, always the same here. */
    float luck(int u, int y, int w) {
        return Noise.at(x(u, w) + 5000, y, z(u, w));
    }

    int pick(int many, int u, int y, int w) {
        return (int) (luck(u, y, w) * many);
    }

    // ---- marks

    void mark(String name, double u, double y, double w, int facing, double size) {
        double px = turn == 0 ? u : turn == 1 ? 1 - w : turn == 2 ? 1 - u : w, pz = turn == 0 ? w : turn == 1 ? u : turn == 2 ? 1 - w : 1 - u;
        c.places.mark(name, ox + px, y, oz + pz, yaw(facing), (float) size);
    }

    /** Minecraft's degrees for north, east, south or west of the plot. */
    float yaw(int facing) {
        return ((facing + turn) & 3) * 90 - 180;
    }

    /** Whose country this is built in, as rpg.Holds knows it. */
    String holder() {
        return ox < 240 ? "westering" : oz < 330 ? "kilnhall" : oz > 650 && ox < 720 ? "sallows" : ox > 720 ? "rustwood" : "highwick";
    }

    /** Marks the middle of a block. */
    void spot(String name, int u, int y, int w, int facing) {
        mark(name, u + .5, y, w + .5, facing, 0);
    }

    // ---- masses

    void box(int u0, int y0, int w0, int u1, int y1, int w1, Mix m) {
        for (int y = y0; y <= y1; y++) for (int w = Math.min(w0, w1); w <= Math.max(w0, w1); w++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) set(u, y, w, m);
    }

    void box(int u0, int y0, int w0, int u1, int y1, int w1, Vox x, Form f) {
        for (int y = y0; y <= y1; y++) for (int w = Math.min(w0, w1); w <= Math.max(w0, w1); w++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) set(u, y, w, x, f);
    }

    void box(int u0, int y0, int w0, int u1, int y1, int w1, Mix m, Form f) {
        for (int y = y0; y <= y1; y++) for (int w = Math.min(w0, w1); w <= Math.max(w0, w1); w++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) set(u, y, w, m, f);
    }

    void clear(int u0, int y0, int w0, int u1, int y1, int w1) {
        box(u0, y0, w0, u1, y1, w1, AIR, Form.FULL);
    }

    /** Four walls, one thick, with nothing done to what is inside. */
    void walls(int u0, int y0, int w0, int u1, int y1, int w1, Mix m) {
        box(u0, y0, w0, u1, y1, w0, m);
        box(u0, y0, w1, u1, y1, w1, m);
        box(u0, y0, w0, u0, y1, w1, m);
        box(u1, y0, w0, u1, y1, w1, m);
    }

    /** A line of one shape round the outside of a rectangle, each piece facing out: string courses, eaves. High half against the wall. */
    void course(int u0, int y, int w0, int u1, int w1, Mix m, Form[] kind) {
        for (int u = u0; u <= u1; u++) {
            set(u, y, w0 - 1, m, kind[S]);
            set(u, y, w1 + 1, m, kind[N]);
        }
        for (int w = w0; w <= w1; w++) {
            set(u0 - 1, y, w, m, kind[E]);
            set(u1 + 1, y, w, m, kind[W]);
        }
        if (kind == STAIR) {
            set(u0 - 1, y, w0 - 1, m, Form.CORNER_SE);
            set(u1 + 1, y, w0 - 1, m, Form.CORNER_SW);
            set(u0 - 1, y, w1 + 1, m, Form.CORNER_NE);
            set(u1 + 1, y, w1 + 1, m, Form.CORNER_NW);
        } else for (int k = 0; k < 4; k++) set(k % 2 == 0 ? u0 - 1 : u1 + 1, y, k < 2 ? w0 - 1 : w1 + 1, m, Form.SLAB_TOP);
    }

    /** Fills down from here to whatever is there, so that nothing hangs in the air. */
    void footing(int u, int y, int w, Mix m) {
        for (int k = 0; k < 60 && y - k > 0; k++) {
            Vox x = get(u, y - k, w);
            if (k > 0 && x.solid && v.cell(x(u, w), y - k, z(u, w)) >> 8 == 0 && x.look == Vox.Look.SOLID && solid(u, y - k - 1, w)) return;
            set(u, y - k, w, m);
        }
    }

    void footing(int u0, int w0, int u1, int w1, int y, Mix m) {
        for (int w = w0; w <= w1; w++) for (int u = u0; u <= u1; u++) footing(u, y, w, m);
    }

    // ---- ground

    /** The top of the ground here, whatever has been built over it. */
    int ground(int u, int w) {
        int x = x(u, w), z = z(u, w);
        for (int y = 250; y > 0; y--) if (earth(v.cell(x, y, z))) return y;
        return 0;
    }

    static boolean earth(int cell) {
        int k = cell & 255;
        return k >= Vox.GRASS.ordinal() && k <= Vox.CHALK.ordinal();
    }

    /**
     * Levels the ground under a rectangle to y (the top solid block), and eases what is round it into that over some blocks. Keeps what the
     * ground was made of. Nothing will grow in the rectangle.
     */
    void grade(int u0, int w0, int u1, int w1, int y, int skirt) {
        claim(u0, w0, u1, w1);
        for (int w = w0 - skirt; w <= w1 + skirt; w++)
            for (int u = u0 - skirt; u <= u1 + skirt; u++) {
                double d = Math.hypot(Math.max(0, Math.max(u0 - u, u - u1)), Math.max(0, Math.max(w0 - w, w - w1)));
                if (d > skirt) continue;
                double t = d / (skirt + 1);
                t = t * t * (3 - 2 * t);
                int g = ground(u, w), to = (int) Math.round(y + (g - y) * t);
                level(u, w, g, to);
            }
    }

    void round(int u, int w, double r, int y, int skirt) {
        for (int b = (int) (w - r - skirt); b <= w + r + skirt; b++)
            for (int a = (int) (u - r - skirt); a <= u + r + skirt; a++) {
                double d = Math.hypot(a - u, b - w) - r;
                if (d > skirt) continue;
                if (d <= 0) claim(a, b, a, b);
                double t = Math.max(0, d) / (skirt + 1);
                t = t * t * (3 - 2 * t);
                int g = ground(a, b);
                level(a, b, g, (int) Math.round(y + (g - y) * t));
            }
    }

    void level(int u, int w, int from, int to) {
        // a bank that holds water back stays as high as the water
        if (to < from) for (int k = 0; k < 4; k++) for (int y = from; y > to; y--) if (v.vox(x(u, w) + DU[k], y, z(u, w) + DW[k]) == Vox.WATER) to = y;
        if (from == to) {
            for (int y = to + 1; y < to + 4; y++) if (get(u, y, w).look == Vox.Look.PLANT) set(u, y, w, AIR);
            return;
        }
        int x = x(u, w), z = z(u, w);
        Vox top = v.vox(x, from, z), next = v.vox(x, from - 1, z);
        if (to < from) for (int y = to + 1; y <= from + 2; y++) v.set(x, y, z, y <= com.hoard.engine.land.Land.SEA && to < com.hoard.engine.land.Land.SEA ? Vox.WATER : AIR);
        else for (int y = from; y < to; y++) v.set(x, y, z, y < to - 3 ? Vox.STONE : next);
        v.set(x, to, z, top);
        v.set(x, to - 1, z, next);
        if (to > from) for (int y = to + 1; y <= to + 2; y++) if (v.vox(x, y, z).look != Vox.Look.NONE && v.vox(x, y, z) != Vox.WATER) v.set(x, y, z, y <= com.hoard.engine.land.Land.SEA ? Vox.WATER : AIR);
    }

    void claim(int u0, int w0, int u1, int w1) {
        int xa = x(u0, w0), za = z(u0, w0), xb = x(u1, w1), zb = z(u1, w1);
        synchronized (c) {
            c.claim(Math.min(xa, xb), Math.min(za, zb), Math.max(xa, xb), Math.max(za, zb));
        }
    }

    // ---- going up

    /** A straight flight: n steps, each a block on and a block up, starting at u, w with its foot on y - 1. Wide runs to the right of the way it goes. */
    void flight(int u, int y, int w, int way, int n, int wide, Mix m, boolean solidUnder) {
        int side = (way + 1) & 3;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < wide; k++) {
                int a = u + DU[way] * i + DU[side] * k, b = w + DW[way] * i + DW[side] * k;
                for (int h = 1; h <= 3; h++) set(a, y + i + h, b, AIR);
                set(a, y + i, b, m, STAIR[way]);
                if (solidUnder) for (int h = 0; h < i; h++) set(a, y + h, b, m);
                else if (i > 0) set(a, y + i - 1, b, m, OVER[way ^ 2]);
            }
    }

    /** A shallow one: half a block at a time. */
    void ramp(int u, int y, int w, int way, int n, int wide, Mix m) {
        int side = (way + 1) & 3;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < wide; k++) {
                int a = u + DU[way] * i + DU[side] * k, b = w + DW[way] * i + DW[side] * k;
                for (int h = 1; h <= 3; h++) set(a, y + i / 2 + h, b, AIR);
                set(a, y + i / 2, b, m, i % 2 == 0 ? Form.SLAB : Form.FULL);
                for (int h = 0; h < i / 2; h++) set(a, y + h, b, m);
            }
    }

    /**
     * A stair that winds up inside a rectangle, clockwise from its north-west corner, as wide as said, with a level landing in each corner.
     * The first landing is the floor itself at y - 1; it goes on until its landing is at top - 1. Clears its own way.
     */
    int winding(int u0, int w0, int u1, int w1, int wide, int y, int top, Mix m) {
        int a = u0, b = w0, level = y - 1, way = E, corner = 0;
        // One turn of a small stair gains four, and then the landing above may have nothing hanging under it, or nobody gets his head past it.
        boolean tight = 2 * (u1 - u0 + w1 - w0 + 2 - 4 * wide) < 5;
        while (true) {
            // the landing, which grows out of the floor at the bottom
            for (int i = 0; i < wide; i++)
                for (int j = 0; j < wide; j++) {
                    if (level >= y) {
                        set(a + i, level, b + j, m);
                        if (!tight && level - 1 >= y && empty(a + i, level - 1, b + j)) set(a + i, level - 1, b + j, m, Form.SLAB_TOP);
                    }
                    clear(a + i, level + 1, b + j, a + i, level + 3, b + j);
                }
            if (level >= top - 1) return corner & 3;
            int run = (way == E || way == W ? u1 - u0 : w1 - w0) + 1 - 2 * wide;
            for (int i = 0; i < run && level < top - 1; i++) {
                level++;
                for (int k = 0; k < wide; k++) {
                    int p = way == E ? a + wide + i : way == W ? a - 1 - i : a + k, q = way == S ? b + wide + i : way == N ? b - 1 - i : b + k;
                    set(p, level, q, m, STAIR[way]);
                    if (level - 1 >= y && empty(p, level - 1, q)) set(p, level - 1, q, m, OVER[way ^ 2]);
                    clear(p, level + 1, q, p, level + 3, q);
                }
            }
            if (way == E) a = u1 - wide + 1;
            else if (way == S) b = w1 - wide + 1;
            else if (way == W) a = u0;
            else b = w0;
            way = (way + 1) & 3;
            corner++;
            if (level >= top - 1) {
                // finish on a landing, wherever it is, so that one can step off
                int f = level;
                for (int i = 0; i < wide; i++) for (int j = 0; j < wide; j++) {
                    set(a + i, f, b + j, m);
                    clear(a + i, f + 1, b + j, a + i, f + 3, b + j);
                }
                return corner & 3;
            }
        }
    }

    // ---- openings

    /** Cuts a way through walls: wide along u or w, high to the top of its arch. A round head for anything three or more across. */
    void arch(int u0, int y, int w0, int u1, int w1, int high, boolean alongU, Mix head, boolean pointed) {
        int a0 = alongU ? u0 : w0, a1 = alongU ? u1 : w1, span = a1 - a0 + 1;
        clear(u0, y, w0, u1, y + high - 1, w1);
        for (int d = alongU ? w0 : u0; d <= (alongU ? w1 : u1); d++)
            for (int i = 0; i < span; i++) {
                int from = Math.min(i, span - 1 - i), a = a0 + i;
                boolean left = i < span / 2.0 - .5;
                int side = alongU ? (left ? W : E) : (left ? N : S);
                int rows = pointed ? (span + 1) / 2 : span < 3 ? 0 : span < 6 ? 1 : 2;
                for (int r = 0; r < rows; r++) {
                    int yy = y + high - 1 - r, u = alongU ? a : d, w = alongU ? d : a;
                    int gap = pointed ? rows - 1 - r : rows == 1 ? 0 : r == 0 ? 1 : 0;
                    if (from < gap) set(u, yy, w, head);
                    else if (from == gap && (span % 2 == 0 || i != span / 2)) set(u, yy, w, head, OVER[side]);
                }
            }
    }

    /** A door in a wall: one or two wide, a lintel, and its leaves standing open inside. */
    void door(int u, int y, int w, int out, int wide, Vox leaf) {
        int side = (out + 1) & 3, in = out ^ 2;
        for (int k = 0; k < wide; k++) {
            int a = u + DU[side] * k, b = w + DW[side] * k;
            clear(a, y, b, a, y + 1, b);
        }
        for (int k = 0; k < wide; k += Math.max(1, wide - 1)) {
            int hinge = k == 0 ? side ^ 2 : side, a = u + DU[side] * k + DU[in], b = w + DW[side] * k + DW[in];
            for (int h = 0; h < 2; h++) if (empty(a, y + h, b)) set(a, y + h, b, leaf, FLAT[hinge]);
            if (wide == 1) break;
        }
    }

    // ---- roofs

    /**
     * A pitched roof over walls whose outsides are these, sitting on wall tops at y - 1.
     * @param ridgeU whether the ridge runs along u
     * @param pitch blocks up for each block in
     * @param out how far the eaves and gables hang over
     * @param hip slopes at the ends as well
     * @param sag how far the middle of the ridge has sunk
     */
    void roof(int u0, int w0, int u1, int w1, int y, boolean ridgeU, double pitch, int out, boolean hip, int sag, Mix m, Mix under, Mix verge) {
        int a0 = (ridgeU ? w0 : u0) - out, a1 = (ridgeU ? w1 : u1) + out, l0 = (ridgeU ? u0 : w0) - (hip ? out : 1), l1 = (ridgeU ? u1 : w1) + (hip ? out : 1);
        for (int l = l0; l <= l1; l++)
            for (int a = a0; a <= a1; a++) {
                int i = Math.min(a - a0, a1 - a), j = hip ? Math.min(l - l0, l1 - l) : 999, d = Math.min(i, j);
                int t = rise(y, d, out, pitch, sag, l, l0, l1, a1 - a0), before = d == 0 ? t : rise(y, d - 1, out, pitch, sag, l, l0, l1, a1 - a0);
                int u = ridgeU ? l : a, w = ridgeU ? a : l;
                boolean middle = d == i && a - a0 == a1 - a, end = !hip && (l == l0 || l == l1);
                Mix k = end && verge != null ? verge : m;
                int up = d == i ? (ridgeU ? (a - a0 < a1 - a ? S : N) : (a - a0 < a1 - a ? E : W)) : ridgeU ? (l - l0 < l1 - l ? E : W) : (l - l0 < l1 - l ? S : N);
                Form top = pitch < .75 ? ((int) Math.floor(d * pitch * 2) % 2 == 0 ? Form.SLAB : Form.FULL) : STAIR[up];
                if (hip && i == j && !middle && pitch >= .75) top = corner(ridgeU ? l - l0 < l1 - l : a - a0 < a1 - a, ridgeU ? a - a0 < a1 - a : l - l0 < l1 - l);
                if (middle) top = Form.SLAB;
                for (int h = middle ? before : before + 1; h < t; h++) set(u, h, w, k);
                set(u, t, w, k, top);
                if (d > 0 && pitch >= .75 && !middle) set(u, before, w, end && verge != null ? verge : under, OVER[up ^ 2]);
                else if (middle) set(u, t - 1, w, k);
            }
    }

    private static Form corner(boolean west, boolean north) {
        return north ? (west ? Form.CORNER_SE : Form.CORNER_SW) : west ? Form.CORNER_NE : Form.CORNER_NW;
    }

    private static int rise(int y, int d, int out, double pitch, int sag, int l, int l0, int l1, int across) {
        double s = sag == 0 ? 0 : sag * Math.sin(Math.PI * (l - l0) / Math.max(1, l1 - l0)) * d / Math.max(1, across / 2);
        return y + (int) Math.floor(d * pitch) - (int) Math.floor(out * pitch) - (int) Math.round(s);
    }

    /** Fills the wall under the end of a roof made with the same numbers. */
    void gable(int u0, int w0, int u1, int w1, int y, boolean ridgeU, double pitch, int out, int sag, Mix m) {
        int a0 = (ridgeU ? w0 : u0) - out, a1 = (ridgeU ? w1 : u1) + out, l0 = (ridgeU ? u0 : w0) - 1, l1 = (ridgeU ? u1 : w1) + 1;
        for (int l : new int[]{l0 + 1, l1 - 1})
            for (int a = a0 + out; a <= a1 - out; a++) {
                int d = Math.min(a - a0, a1 - a), t = rise(y, d, out, pitch, sag, l, l0, l1, a1 - a0);
                for (int h = y; h <= t; h++) {
                    int u = ridgeU ? l : a, w = ridgeU ? a : l;
                    if (h < t - 1 || empty(u, h, w)) set(u, h, w, m);
                }
            }
    }

    /** A cone, or a spire with corners if sides is 4: how high it is over the middle, flaring a little at the eaves. */
    void spire(double u, int y, double w, double r, int high, boolean square, Mix m) {
        int R = (int) Math.ceil(r + 1);
        for (int b = (int) Math.floor(w) - R; b <= Math.ceil(w) + R; b++)
            for (int a = (int) Math.floor(u) - R; a <= Math.ceil(u) + R; a++) {
                double d = square ? Math.max(Math.abs(a - u), Math.abs(b - w)) : Math.hypot(a - u, b - w);
                if (d > r + .3) continue;
                double h = spireAt(d, r, high);
                int top = (int) Math.floor(h);
                for (int k = 0; k < top; k++) set(a, y + k, b, m);
                set(a, y + top, b, m, h - top > .5 ? Form.FULL : Form.SLAB);
            }
    }

    private static double spireAt(double d, double r, int high) {
        double t = 1 - Math.max(0, d) / (r + .6);
        return high * (t * .72 + t * t * .28);
    }

    // ---- wearing away

    /** Takes the top off walls as if they had fallen: the more, the lower. Only touches what is at or above y. */
    void crumble(int u0, int y, int w0, int u1, int y1, int w1, double keep, int seed) {
        for (int w = w0; w <= w1; w++)
            for (int u = u0; u <= u1; u++) {
                double n = Noise.value(x(u, w) / 6.0, z(u, w) / 6.0, seed) * .75 + Noise.value(x(u, w) / 2.0, z(u, w) / 2.0, seed + 1) * .25;
                int top = y + (int) Math.round((y1 - y) * Math.max(0, Math.min(1, (n - .5) * 2.2 + keep)));
                for (int k = top + 1; k <= y1; k++) set(u, k, w, AIR);
            }
    }

    /** Lets fall whatever the crumbling has left hanging: anything in this box that no longer touches the floor of it, or its sides. */
    void settle(int u0, int y0, int w0, int u1, int y1, int w1) {
        int x0 = Math.min(x(u0, w0), x(u1, w1)), x1 = Math.max(x(u0, w0), x(u1, w1)), z0 = Math.min(z(u0, w0), z(u1, w1)), z1 = Math.max(z(u0, w0), z(u1, w1));
        int a = x1 - x0 + 1, b = z1 - z0 + 1, h = y1 - y0 + 1;
        java.util.BitSet held = new java.util.BitSet(a * b * h);
        java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<Integer>();
        for (int pass = 0; pass < 2; pass++)
            for (int y = 0; y < h; y++) for (int z = 0; z < b; z++) for (int x = 0; x < a; x++) {
                int i = (y * b + z) * a + x;
                boolean there = v.vox(x0 + x, y0 + y, z0 + z) != AIR && v.vox(x0 + x, y0 + y, z0 + z) != Vox.WATER;
                if (pass == 1) {
                    if (there && !held.get(i)) v.set(x0 + x, y0 + y, z0 + z, v.vox(x0 + x, y0 + y + 1, z0 + z) == Vox.WATER || v.vox(x0 + x - 1, y0 + y, z0 + z) == Vox.WATER ? Vox.WATER.cell() : 0);
                    continue;
                }
                if (!there || held.get(i) || y > 0 && x > 0 && z > 0 && x < a - 1 && z < b - 1) continue;
                held.set(i);
                todo.add(i);
                while (!todo.isEmpty()) {
                    int c = todo.poll(), p = c % a, q = c / a % b, r = c / a / b;
                    for (int s = 0; s < 6; s++) {
                        int p2 = p + (s == 0 ? 1 : s == 1 ? -1 : 0), q2 = q + (s == 2 ? 1 : s == 3 ? -1 : 0), r2 = r + (s == 4 ? 1 : s == 5 ? -1 : 0);
                        if (p2 < 0 || q2 < 0 || r2 < 0 || p2 >= a || q2 >= b || r2 >= h) continue;
                        Vox o = v.vox(x0 + p2, y0 + r2, z0 + q2);
                        int n = (r2 * b + q2) * a + p2;
                        if (o == AIR || o == Vox.WATER || held.get(n)) continue;
                        held.set(n);
                        todo.add(n);
                    }
                }
            }
    }

    /** Blocks lying about where they fell. */
    void rubble(int u0, int w0, int u1, int w1, int y, double much, Mix m) {
        for (int w = w0; w <= w1; w++)
            for (int u = u0; u <= u1; u++) {
                float l = luck(u, y + 77, w);
                if (l > much || !empty(u, y, w) || !solid(u, y - 1, w)) continue;
                set(u, y, w, m, l < much * .25 ? Form.FULL : l < much * .6 ? Form.SLAB : Form.LOW);
            }
    }
}
