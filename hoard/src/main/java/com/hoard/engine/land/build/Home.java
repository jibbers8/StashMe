package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** What makes a place lived in: furniture, lamps, stalls, boats, carts. Anything with a back is told which side its back is on. */
class Home extends Works {
    Home(Country c, int ox, int oz, int turn) {
        super(c, ox, oz, turn);
    }

    @Override
    Home at(int u, int w, int more) {
        return new Home(c, x(u, w), z(u, w), turn + more);
    }

    // ---- light

    void candles(int u, int y, int w) {
        set(u, y, w, Vox.CANDLES, Form.CANDLES);
    }

    void torch(int u, int y, int w, int back) {
        set(u, y, w, Vox.TORCH, TORCH[back]);
        fire(u + .5 + DU[back] * .3, y + .8, w + .5 + DW[back] * .3, .35);
    }

    /** A lantern hanging from whatever is above it. */
    void lantern(int u, int y, int w) {
        set(u, y, w, Vox.LANTERN, Form.LAMP_HUNG);
        for (int k = 1; k < 30 && empty(u, y + k, w); k++) set(u, y + k, w, Vox.IRON, Form.ROD);
    }

    void lamp(int u, int y, int w) {
        set(u, y, w, Vox.LANTERN, Form.LAMP);
    }

    /** A lamp on a post, for streets. */
    void lampPost(int u, int y, int w, int way) {
        set(u, y, w, Vox.RUBBLE, Form.PILLAR);
        for (int k = 1; k < 4; k++) set(u, y + k, w, Vox.TIMBER, Form.POST);
        set(u, y + 3, w, Vox.TIMBER, Form.POST);
        set(u, y + 4, w, Vox.TIMBER_LIE, way % 2 == 0 ? Form.BEAM_Z : Form.BEAM_X);
        set(u + DU[way], y + 4, w + DW[way], Vox.TIMBER_LIE, way % 2 == 0 ? Form.BEAM_Z : Form.BEAM_X);
        set(u + DU[way], y + 3, w + DW[way], Vox.LANTERN, Form.LAMP_HUNG);
    }

    void fire(double u, double y, double w, double size) {
        mark("fire", u, y, w, S, size);
    }

    /** An iron cross on a chain, with candles at the ends. y is the arms. */
    void chandelier(int u, int y, int w, int reach) {
        for (int i = -reach; i <= reach; i++) {
            if (i == 0) continue;
            set(u + i, y, w, Vox.IRON, Form.BEAM_X);
            set(u, y, w + i, Vox.IRON, Form.BEAM_Z);
        }
        for (int s = 0; s < 4; s++)
            for (int i = 1; i <= reach; i++) if (i == reach || i % 2 == 1) {
                set(u + DU[s] * i, y, w + DW[s] * i, Vox.IRON, Form.SLAB_TOP);
                candles(u + DU[s] * i, y + 1, w + DW[s] * i);
            }
        set(u, y, w, Vox.BRASS, Form.PILLAR);
        for (int k = 1; k < 40 && empty(u, y + k, w); k++) set(u, y + k, w, Vox.IRON, Form.ROD);
    }

    /** An iron basket on a tall stone. Dark until somebody lights it. */
    void beacon(int u, int y, int w, int n) {
        // the first stands on a tower, where there is a stair to be left clear
        if (n > 1) ring(u, y, w, 2.3, -1, Mix.HEW, Form.FULL);
        else ring(u, y, w, 1.5, -1, Mix.HEW, Form.FULL);
        ring(u, y + 1, w, 1.5, -1, Mix.HEW, Form.FULL);
        if (n > 1) for (int k = 0; k < 4; k++) set(u + DU[k] * 2, y + 1, w + DW[k] * 2, Mix.HEW_TRIM, STAIR[k ^ 2]);
        for (int k = 2; k < 7; k++) set(u, y + k, w, Mix.MENHIR);
        for (int k = 2; k < 4; k++) set(u + 1, y + k, w, Mix.MENHIR);
        set(u + 1, y + 4, w, Vox.MENHIR, Form.STAIR_W);
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) set(u + a, y + 7, w + b, Vox.IRON, a == 0 && b == 0 ? Form.FULL : Form.SLAB_TOP);
        box(u - 1, y + 8, w - 1, u + 1, y + 8, w - 1, Vox.BARS, Form.FLAT_N);
        box(u - 1, y + 8, w + 1, u + 1, y + 8, w + 1, Vox.BARS, Form.FLAT_S);
        set(u - 1, y + 8, w, Vox.BARS, Form.FLAT_W);
        set(u + 1, y + 8, w, Vox.BARS, Form.FLAT_E);
        set(u, y + 8, w, Vox.COAL, Form.LAYER6);
        instead("beacon " + n);
        mark("beacon " + n, u + .5, y + 9, w + .5, S, 1);
    }

    // ---- furniture

    void table(int u0, int y, int w0, int u1, int w1) {
        box(u0, y, w0, u1, y, w1, Vox.PLANK, Form.TABLE);
    }

    void bench(int u0, int y, int w0, int u1, int w1) {
        box(u0, y, w0, u1, y, w1, Vox.PLANK_DARK, u0 == u1 && w0 != w1 ? Form.BENCH_Z : Form.BENCH_X);
    }

    void chair(int u, int y, int w, int back) {
        set(u, y, w, Vox.PLANK_DARK, CHAIR[back]);
    }

    /** Head against that side: pillow and blanket. */
    void bed(int u, int y, int w, int head, Vox blanket) {
        set(u, y, w, Vox.CLOTH_CREAM, Form.LAYER5);
        set(u - DU[head], y, w - DW[head], blanket, Form.SLAB);
    }

    void barrel(int u, int y, int w) {
        set(u, y, w, Vox.BARREL, Form.THICK);
    }

    /** A heap of whatever is stored here. */
    void stores(int u0, int y, int w0, int u1, int w1, double much) {
        for (int w = w0; w <= w1; w++)
            for (int u = u0; u <= u1; u++) {
                float l = luck(u, y + 9, w);
                if (l > much || !empty(u, y, w)) continue;
                int k = pick(5, u, y + 13, w);
                if (k == 0) set(u, y, w, Vox.CRATE);
                else if (k < 3) barrel(u, y, w);
                else set(u, y, w, Vox.SACK, Form.LOW);
                if ((k == 0 || k == 1) && luck(u, y + 21, w) < .4) set(u, y + 1, w, k == 0 ? Vox.SACK : Vox.BARREL, k == 0 ? Form.LOW : Form.THICK);
            }
    }

    void rug(int u0, int y, int w0, int u1, int w1, Vox x) {
        for (int w = w0; w <= w1; w++) for (int u = u0; u <= u1; u++) add(u, y, w, x, Form.LAYER1);
    }

    /** Cloth hanging down from y against that side, so many blocks long and half as wide. Whose it is depends on who holds the place, so it is only marked here, and hung by client.Banners. */
    void banner(String seat, int u, int y, int w, int back, int tall) {
        mark("banner " + seat + " hang", u + .5 + DU[back] * .36, y + .95, w + .5 + DW[back] * .36, back ^ 2, tall);
    }

    void banner(int u, int y, int w, int back, int tall) {
        banner(holder(), u, y, w, back, tall);
    }

    /** The same on a pole of its own, standing on y. */
    void standard(String seat, int u, int y, int w, int facing, int tall) {
        mark("banner " + seat + " pole", u + .5, y, w + .5, facing, tall);
    }

    /** Carved and painted, a shield on a wall, two blocks high or more. */
    void shield(String seat, int u, int y, int w, int back, double tall) {
        mark("banner " + seat + " shield", u + .5 + DU[back] * .48, y + .5, w + .5 + DW[back] * .48, back ^ 2, tall);
    }

    /**
     * A fireplace against a wall, three wide with its back on that side, and a stack going up through everything to top. The embers glow;
     * flames are the game's business.
     */
    void hearth(int u, int y, int w, int back, int top, Mix m) {
        int s = (back + 1) & 3, a = u + DU[back], b = w + DW[back];
        for (int k = -1; k <= 1; k++)
            for (int h = 0; h < 3; h++) {
                int p = u + DU[s] * k, q = w + DW[s] * k;
                if (k == 0 && h < 2) set(p, y + h, q, AIR);
                else set(p, y + h, q, m);
            }
        set(u, y, w, Vox.EMBERS, Form.LAYER2);
        set(u, y + 1, w, m, OVER[back]);
        for (int k = -1; k <= 1; k++) add(u + DU[s] * k - DU[back], y + 2, w + DW[s] * k - DW[back], Vox.TIMBER_LIE, SHELF[back]);
        fire(u + .5, y + .3, w + .5, .8);
        boolean room = true;
        for (int h = y + 3; h < top; h++) {
            room &= empty(a, h, b);
            set(u, h, w, m);
            // the breast stays as wide as the fireplace as far as the ceiling
            if (room) for (int k = -1; k <= 1; k++) if (empty(a + DU[s] * k, h, b + DW[s] * k)) set(a + DU[s] * k, h, b + DW[s] * k, m);
        }
        chimney(u, y + 3, w, top, m);
    }

    /** Forgets what the land called by this name, because here comes the thing itself. */
    void instead(final String name) {
        for (java.util.Iterator<com.hoard.engine.land.Places.Place> i = c.places.all.iterator(); i.hasNext(); ) if (i.next().name.equals(name)) i.remove();
    }

    /** What the lamps in a place shine on: feet stand on this. */
    int stand(int u, int w) {
        return ground(u, w) + 1;
    }

    /** Where one rests: a ring of stone with a fire in it and a bench to look at it from. */
    void rest(int u, int y, int w, int n, int seat) {
        claim(u - 3, w - 3, u + 3, w + 3);
        for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) if (dist(a, b) < 2.6 && solid(u + a, y - 1, w + b)) set(u + a, y - 1, w + b, Mix.COBBLE);
        for (int k = 0; k < 4; k++) set(u + DU[k], y, w + DW[k], Vox.RUBBLE, Form.SLAB);
        set(u + 1, y, w + 1, Vox.RUBBLE_MOSS, Form.LAYER3);
        set(u - 1, y, w + 1, Vox.RUBBLE, Form.LAYER3);
        set(u + 1, y, w - 1, Vox.RUBBLE_B, Form.LAYER3);
        set(u - 1, y, w - 1, Vox.RUBBLE, Form.LAYER3);
        set(u, y, w, Vox.EMBERS, Form.LAYER3);
        fire(u + .5, y + .4, w + .5, 1);
        int s = (seat + 1) & 3;
        for (int k = -1; k <= 1; k++) {
            int a = u + DU[seat] * 3 + DU[s] * k, b = w + DW[seat] * 3 + DW[s] * k;
            set(a, y, b, Vox.PLANK_OLD, seat % 2 == 0 ? Form.BENCH_X : Form.BENCH_Z);
        }
        instead("hearth " + n);
        mark("hearth " + n, u + .5 + DU[seat] * 2, y, w + .5 + DW[seat] * 2, seat ^ 2, 3);
    }

    // ---- out of doors

    void fence(int u0, int y, int w0, int u1, int w1) {
        for (int w = w0; w <= w1; w++) for (int u = u0; u <= u1; u++) if (!solid(u, y, w)) set(u, y, w, Vox.PLANK_OLD, u0 == u1 ? Form.RAIL_Z : Form.RAIL_X);
    }

    /** A counter under a striped roof, open to the front, with something on it. */
    void stall(int u, int y, int w, Vox cloth, Vox goods) {
        for (int k = 0; k < 4; k++) for (int h = 0; h < 3 - k / 2; h++) set(u + (k % 2) * 3, y + h, w - 2 + k / 2 * 2, Vox.TIMBER, Form.POST);
        for (int a = 0; a < 4; a++) {
            set(u + a, y + 3, w - 2, cloth, Form.SLAB);
            set(u + a, y + 2, w - 1, cloth, Form.SLAB_TOP);
            set(u + a, y + 2, w, cloth, Form.LAYER2);
        }
        for (int a = 1; a < 3; a++) {
            set(u + a, y, w, goods == Vox.LOAVES ? Vox.PLANK : Vox.CRATE, Form.FULL);
            if (goods != null) set(u + a, y + 1, w, goods, Form.LOW);
        }
        set(u + 1, y, w - 2, Vox.CRATE);
        set(u + 2, y, w - 2, Vox.SACK, Form.LOW);
    }

    /** A big wheel standing up, two blocks across: along u from u, or along w from w. */
    void wheel(int u, int y, int w, boolean alongU) {
        int a = u + (alongU ? 1 : 0), b = w + (alongU ? 0 : 1);
        boolean x = alongU == (turn % 2 == 0);
        int xa = Math.min(x(u, w), x(a, b)), za = Math.min(z(u, w), z(a, b));
        for (int k = 0; k < 4; k++) v.set(xa + (x ? k & 1 : 0), y + (k >> 1), za + (x ? 0 : k & 1), Vox.TIMBER_LIE, Form.values()[(x ? Form.QUARTER_X0 : Form.QUARTER_Z0).ordinal() + k]);
    }

    /** A cart two wide and three long, standing or tipped on its side. Its shafts point that way. */
    void cart(int u, int y, int w, int way, Vox load) {
        Home p = at(u, w, way);
        for (int b = 0; b < 3; b++)
            for (int a = 0; a < 2; a++) {
                Form f = b == 0 ? (a == 0 ? Form.TRAY_NW : Form.TRAY_NE) : b == 2 ? (a == 0 ? Form.TRAY_SW : Form.TRAY_SE) : a == 0 ? Form.TRAY_W : Form.TRAY_E;
                // A laden one is full to the brim, so that what is heaped on it lies on something.
                p.set(a, y + 1, b, Vox.PLANK_OLD, load == null ? f : Form.FULL);
                if (load != null) p.set(a, y + 2, b, load, Form.layer(2 + p.pick(3, a, y, b)));
                p.set(a, y, b, b == 1 ? Vox.TIMBER_LIE : AIR, b == 1 ? Form.BEAM_X : Form.FULL);
            }
        p.set(-1, y, 1, Vox.WHEEL, Form.FLAT_E);
        p.set(2, y, 1, Vox.WHEEL, Form.FLAT_W);
        for (int b = 1; b < 3; b++) for (int a = 0; a < 2; a++) p.add(a, y + 1, -b, Vox.TIMBER_LIE, Form.ROD_Z);
        p.add(0, y, -2, Vox.TIMBER, Form.POST);
    }

    /** Four long, two wide, floating with its floor at the water. */
    void boat(int u, int y, int w, int way, Vox paint) {
        Home p = at(u, w, way);
        for (int b = 0; b < 4; b++)
            for (int a = 0; a < 2; a++) p.set(a, y, b, paint, b == 0 ? (a == 0 ? Form.TRAY_NW : Form.TRAY_NE) : b == 3 ? (a == 0 ? Form.TRAY_SW : Form.TRAY_SE) : a == 0 ? Form.TRAY_W : Form.TRAY_E);
        p.set(0, y, -1, paint, Form.SLAB);
        p.set(1, y, -1, paint, Form.SLAB);
    }

    /** Washing between two posts. */
    void washing(int u0, int y, int w, int u1) {
        for (int k = 0; k < 3; k++) {
            set(u0, y + k, w, Vox.TIMBER, Form.POST);
            set(u1, y + k, w, Vox.TIMBER, Form.POST);
        }
        for (int u = u0 + 1; u < u1; u++) {
            int k = pick(5, u, y, w);
            set(u, y + 2, w, k == 0 ? Vox.LINEN_RED : k == 1 ? Vox.LINEN_BLUE : k == 4 ? Vox.ROPE : Vox.LINEN, k == 4 ? Form.ROD_X : Form.PANE_X);
        }
    }

    void well(int u, int y, int w) {
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) {
            for (int k = 1; k < 5; k++) set(u + a, y - k, w + b, a == 0 && b == 0 ? (k > 2 ? Vox.WATER : AIR) : Vox.RUBBLE);
            if (a != 0 || b != 0) set(u + a, y, w + b, Mix.RUBBLE, Form.LAYER7);
        }
        for (int s = -1; s <= 1; s += 2) for (int k = 1; k < 4; k++) set(u + s, y + k, w, Vox.TIMBER, Form.POST);
        set(u, y + 3, w, Vox.TIMBER_LIE, Form.BEAM_X);
        set(u, y + 2, w, Vox.ROPE, Form.ROD);
        set(u, y + 1, w, Vox.BARREL, Form.POT);
        for (int a = -2; a <= 2; a++) {
            set(u + a, y + 4, w - 1, Mix.SHAKE, Form.STAIR_S);
            set(u + a, y + 4, w + 1, Mix.SHAKE, Form.STAIR_N);
            set(u + a, y + 5, w, Mix.SHAKE, Form.SLAB);
            set(u + a, y + 4, w, Vox.TIMBER_LIE);
        }
    }

    /** A sign on a bracket over a door. */
    /** Lamps on a line straight across from one place to another, hanging down a little in the middle. */
    void festoon(int u0, int y, int w0, int u1, int w1, int sag) {
        int n = Math.max(Math.abs(u1 - u0), Math.abs(w1 - w0)), before = y;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            int u = u0 + Integer.signum(u1 - u0) * i, w = w0 + Integer.signum(w1 - w0) * i, h = y - (int) Math.round(sag * 4 * t * (1 - t));
            for (int k = Math.min(h, before) + 1; k <= Math.max(h, before); k++) if (empty(u, k, w)) set(u, k, w, Vox.ROPE, Form.ROD);
            before = h;
            if (!empty(u, h, w)) continue;
            set(u, h, w, Vox.ROPE, u0 != u1 ? Form.ROD_X : Form.ROD_Z);
            if (i % 4 == 2) add(u, h - 1, w, Vox.LANTERN, Form.LAMP_HUNG);
        }
    }

    /** Ivy up a wall: it goes where the wall is to that side, in tongues of different lengths. */
    void ivy(int u0, int w0, int u1, int w1, int wall, int y, int high, double much) {
        for (int w = w0; w <= w1; w++) for (int u = u0; u <= u1; u++) {
            double n = com.hoard.engine.land.Noise.value(x(u, w) / 3.0, z(u, w) / 3.0, 61);
            if (n > much) continue;
            int top = (int) (high * (1 - n / much) * (.6 + luck(u, 6, w) * .6)) + 1;
            for (int h = 0; h < top; h++) if (empty(u, y + h, w) && get(u + DU[wall], y + h, w + DW[wall]).opaque() && v.cell(x(u + DU[wall], w + DW[wall]), y + h, z(u + DU[wall], w + DW[wall])) >> 8 == 0) set(u, y + h, w, Vox.IVY);
        }
    }

    /** What collects against the outside of a wall. */
    void clutter(int u0, int w0, int u1, int w1, int wall, int y, double much) {
        for (int w = w0; w <= w1; w++) for (int u = u0; u <= u1; u++) {
            if (luck(u, y + 21, w) > much || !empty(u, y, w) || !empty(u, y + 1, w) || !solid(u, y - 1, w) || !solid(u + DU[wall], y, w + DW[wall])) continue;
            int k = pick(9, u, y + 22, w);
            if (k == 0 || k == 1) {
                // firewood, as high as it has not yet been burnt
                set(u, y, w, Vox.OAK_WOOD);
                if (k == 0) set(u, y + 1, w, Vox.OAK_WOOD, Form.SLAB);
            } else if (k == 2 || k == 3) barrel(u, y, w);
            else if (k == 4) set(u, y, w, Vox.CRATE);
            else if (k == 5) set(u, y, w, Vox.SACK, Form.LOW);
            else if (k == 6) {
                set(u, y, w, Vox.BRICK, Form.POT);
                set(u, y + 1, w, Vox.HERBS);
            } else if (k == 7) set(u, y, w, Vox.PLANK_OLD, wall % 2 == 0 ? Form.BENCH_X : Form.BENCH_Z);
            else set(u, y, w, Vox.HAY, Form.LAYER6);
        }
    }

    void sign(int u, int y, int w, int out, Vox picture) {
        // Where there is an eave it hangs from that.
        add(u + DU[out], y + 1, w + DW[out], Vox.IRON, out % 2 == 0 ? Form.ROD_Z : Form.ROD_X);
        set(u + DU[out], y, w + DW[out], picture, out % 2 == 0 ? Form.PANE_Z : Form.PANE_X);
    }

    // ---- what goblins and dragons leave about

    /** A tent of hides over crossed poles, open at both ends. */
    void hides(int u, int y, int w, int n) {
        boolean x = n % 2 == 0;
        for (int l = -2; l <= 2; l++) {
            boolean end = Math.abs(l) == 2;
            for (int a = -3; a <= 3; a++) {
                int p = x ? u + l : u + a, q = x ? w + a : w + l, side = a < 0 ? (x ? S : E) : x ? N : W;
                for (int h = 0; h < 4; h++) set(p, y + h, q, AIR);
                if (a == 0) {
                    set(p, y + 3, q, Vox.LEATHER, Form.SLAB);
                    set(p, y + 2, q, Vox.TIMBER_LIE, x ? Form.BEAM_X : Form.BEAM_Z);
                    if (end) set(p, y + 4, q, Vox.TIMBER, Form.ROD);
                    continue;
                }
                int h = 3 - Math.abs(a);
                // one skin has been let go at one end
                if (l == 2 && a == (n % 3 == 0 ? 3 : -3)) continue;
                set(p, y + h, q, Vox.LEATHER, STAIR[side]);
                if (h > 0) set(p, y + h - 1, q, Vox.LEATHER, OVER[side ^ 2]);
                if (end && h > 0) add(p, y + h + 1, q, Vox.TIMBER, Form.ROD);
            }
        }
        set(u, y, w, Vox.HAY, Form.LAYER2);
        set(x ? u + 1 : u, y, x ? w : w + 1, Vox.HAY, Form.LAYER2);
        set(x ? u - 1 : u, y, x ? w : w - 1, Vox.CLOTH_GREEN, Form.LAYER1);
        claim(u - 3, w - 3, u + 3, w + 3);
    }

    /** A fire big enough to be proud of. */
    void bonfire(int u, int y, int w) {
        for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) {
            double d = dist(a, b);
            if (d < 1.5) set(u + a, y, w + b, d < 1 ? Vox.EMBERS : Vox.COAL, d < 1 ? Form.LAYER5 : Form.LAYER2);
            else if (d > 1.9 && d < 2.6) set(u + a, y, w + b, Vox.RUBBLE, luck(u + a, y, w + b) < .5 ? Form.LAYER3 : Form.LOW);
        }
        for (int s = 0; s < 4; s++) set(u + DU[s], y, w + DW[s], Vox.OAK_WOOD, STAIR[s ^ 2]);
        fire(u + .5, y + .6, w + .5, 2);
    }

    /** A pole with something nasty at the top. */
    void pole(int u, int y, int w) {
        for (int h = 0; h < 4; h++) set(u, y + h, w, Vox.TIMBER, Form.POST);
        set(u, y + 4, w, Vox.SKULL, Form.POT);
        set(u, y + 3, w + 1, Vox.LINEN_RED, Form.PANE_Z);
        if (luck(u, y, w) < .6) set(u, y + 2, w + 1, Vox.LINEN_RED, Form.PANE_Z);
    }

    /** An egg of something, for shapes no mason made. */
    void lump(double u, double y, double w, double ru, double ry, double rw, Mix m) {
        for (int h = (int) Math.floor(y - ry); h <= y + ry; h++) for (int b = (int) Math.floor(w - rw); b <= w + rw; b++) for (int a = (int) Math.floor(u - ru); a <= u + ru; a++) {
            double i = (a - u) / ru, j = (h - y) / ry, k = (b - w) / rw;
            if (i * i + j * j + k * k <= 1) set(a, h, b, m);
        }
    }

    /** Whatever a dragon has scraped together, blown low and broad since, and steeper on one side. */
    void heap(int u, int y, int w, double r, Vox x) {
        int m = (int) Math.ceil(r * 1.45);
        for (int b = -m; b <= m; b++) for (int a = -m; a <= m; a++) {
            double i = (a * .7 + b * .25) / r, j = b * 1.1 / r, h = 1.5 * (1 - i * i - j * j) * (.45 + .6 * Noise.value((u + a) / 2.5, (w + b) / 2.5, 89)) - .15;
            int g = stand(u + a, w + b);
            if (h <= 0 || Math.abs(g - y) > 2) continue;
            for (int k = 0; k < (int) h; k++) set(u + a, g + k, w + b, x);
            int e = (int) ((h - (int) h) * 8);
            if (e > 0) set(u + a, g + (int) h, w + b, x, Form.layer(e));
        }
    }

    /** What is left of something large. */
    void ribs(int u, int y, int w, int n) {
        for (int k = 0; k < 5; k++) {
            set(u + k * 2 - 4, y, w, Vox.BONE, Form.BEAM_X);
            set(u + k * 2 - 3, y, w, Vox.BONE, Form.BEAM_X);
            int tall = (k == 0 || k == 4 ? 1 : 2) + (luck(k, 9, n) < .4 ? 1 : 0);
            for (int s = -1; s <= 1; s += 2) {
                set(u + k * 2 - 4, y, w + s, Vox.BONE, Form.BEAM_Z);
                // Here and there one has gone.
                if (n == k || luck(k, 10 + s, n) < .2) continue;
                // Up, and over the spine: 1 up, 2 down, 4 north, 8 south.
                for (int h = 0; h < tall; h++) set(u + k * 2 - 4, y + h, w + s * 2, Vox.BONE, Form.limb(3));
                set(u + k * 2 - 4, y + tall, w + s * 2, Vox.BONE, Form.limb(2 | (s < 0 ? 8 : 4)));
                if (tall > 1) set(u + k * 2 - 4, y + tall, w + s, Vox.BONE, Form.limb(s < 0 ? 4 : 8));
            }
        }
        set(u + 6, y, w, Vox.BONE, Form.THICK);
        set(u + 7, y, w, Vox.BONE, Form.LOW);
    }
}
