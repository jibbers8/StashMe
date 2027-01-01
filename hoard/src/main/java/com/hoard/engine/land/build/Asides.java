package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/**
 * Twelve places off the way. Each has one idea that can be seen at a glance, and no other place has it. What happens in them is the game's
 * business and goes by the marks: "aside name", and "aside.name.part" for the parts of it.
 */
final class Asides extends Home {
    /** Where each is, and which way it opens. The ground is chosen with whoever shapes the land; nothing else here has to change with it. */
    private static final Object[][] WHERE = {
            {"oak", 804, 574, 0}, {"scarecrow", 624, 504, 1}, {"door", 640, 398, 0}, {"notches", 772, 616, 0},
            {"supper", 425, 766, 0}, {"duel", 548, 222, 0}, {"chalk", 806, 905, 0}, {"boat", 502, 632, 0},
            {"choir", 903, 421, 0}, {"grave", 762, 806, 0}, {"lanterns", 600, 840, 0}, {"table", 95, 464, 0},
    };

    Asides(Country c) {
        super(c, 0, 0, 0);
    }

    void build(int x0, int z0, int x1, int z1) {
        for (Object[] a : WHERE) {
            int x = (Integer) a[1], z = (Integer) a[2];
            if (x + 90 < x0 || x - 90 > x1 || z + 90 < z0 || z - 90 > z1) continue;
            Home p = at(x, z, (Integer) a[3]);
            switch ((String) a[0]) {
                case "oak": oak(p); break;
                case "scarecrow": field(p); break;
                case "door": door(p); break;
                case "notches": notches(p); break;
                case "supper": supper(p); break;
                case "duel": duel(p); break;
                case "chalk": chalk(p); break;
                case "boat": boat(p); break;
                case "choir": choir(p); break;
                case "grave": grave(p); break;
                case "lanterns": lanterns(p); break;
                default: table(p);
            }
        }
    }

    // ---- the hollow oak

    /** How far round the hollow a hop takes one, and a walked half step. */
    private static final double STEP = .5, HALF = .4;
    private static final int CROWN = 38;
    private double way;
    private int up;

    /**
     * Somebody lives at the top of this, and has never thought it odd. One goes up inside: over roots, a chair at a knothole, shelves of fungus, a
     * landing full of books, planks, a beam across the drop, out through a hole in the side and along a bough with the wood below, in again, and up
     * through the floor beside a bed that somebody has made. It looks west.
     */
    private void oak(Home p) {
        int y = p.stand(0, 0);
        p.round(0, 0, 9, y - 1, 5);
        // the trunk
        for (int h = -3; h < CROWN + 3; h++) {
            double in = room(h), big = in + 1.9 + 4.4 * Math.exp(-Math.max(0, h) / 3.2);
            for (int b = -13; b <= 13; b++) for (int a = -13; a <= 13; a++) {
                double d = Math.hypot(a, b), turn = Math.atan2(b, a);
                double edge = big + (.45 + 1.5 * Math.exp(-Math.max(0, h) / 5.0)) * Math.cos(6 * turn - h * .13) + (Noise.value((a + 40) / 2.4, h / 5.0, (b + 40) / 2.4, 871) - .5) * 1.1;
                if (d > edge || h >= 0 && d < in) continue;
                // the crown is broken off, high at the back and low to the west
                if (h >= CROWN && (a < 1 || h > CROWN + 3 * (a / d) + p.pick(2, a, 3, b) - .5 || d < in + .4)) continue;
                boolean inner = d < in + 1.1;
                p.set(a, y + h, b, inner ? Vox.HEARTWOOD : h < 10 && Noise.value((a + 50) / 3.0, h / 3.0, (b + 50) / 3.0, 872) + (b < 0 ? .14 : -.1) > .6 ? Vox.OAK_MOSS : Vox.OAK_BARK);
            }
        }
        for (int k = 0; k < 7; k++) root(p, y, k * .8976 + .45);
        boughs(p, y);
        // the way in, a split that lightning made, wide at the foot
        for (int w = 3; w < 14; w++) for (int h = 0; h < 6; h++) for (int u = -1; u <= 1; u++) if (h < 3 || h < 5 && u < 1 || u == 0) p.set(u, y + h, w, AIR);
        p.claim(-2, 8, 2, 15);
        // a light where one ducks in, and one over the first roots
        p.lampPost(3, p.stand(3, 11), 11, W);
        p.spot("aside oak", 0, p.stand(0, 13), 13, N);

        way = 2.25;
        up = 0;
        climb(p, y, 7, 0);
        double chair = way + 1;
        landing(p, y, 2.3);
        climb(p, y, 9, 1);
        double books = way + 1.1;
        landing(p, y, 2.4);
        climb(p, y, 5, 2);
        beam(p, y);
        climb(p, y, 5, 1);
        outside(p, y);
        climb(p, y, CROWN - 1 - up, 0);
        for (int k = 0; k < 5; k++) {
            // lanterns on the wall, up the whole of it, each in sight of the next
            int h = 3 + k * 7;
            double a = 1.1 + k * 2.2, d = 2.9;
            int u = (int) Math.round(Math.cos(a) * d), w = (int) Math.round(Math.sin(a) * d);
            for (int n = 0; n < 6; n++) if (p.empty(u, y + h + n, w) && p.empty(u, y + h + n - 1, w) && p.empty(u, y + h + n - 2, w) && !p.empty(u, y + h + n + 1, w)) {
                p.set(u, y + h + n, w, Vox.LANTERN, Form.LAMP_HUNG);
                break;
            }
        }
        chairRoom(p, y + 7, chair);
        bookRoom(p, y + 16, books);
        bedroom(p, y + CROWN);
    }

    /** How wide it is inside at each height. */
    private static double room(int h) {
        return h > 22 ? 3.75 : 4.1;
    }

    /** A wedge of floor from one side of the hollow to its middle. */
    private void wedge(Home p, int y, double from, double to, double in, Vox x, Form f) {
        for (int b = -5; b <= 5; b++) for (int a = -5; a <= 5; a++) {
            double d = Math.hypot(a, b), t = Math.atan2(b, a) - from;
            t -= Math.floor(t / (2 * Math.PI)) * 2 * Math.PI;
            if (d > 4.7 || d < in || t > to - from + .5 / Math.max(1, d) && t < 2 * Math.PI - .5 / Math.max(1, d)) continue;
            if (p.empty(a, y, b)) p.set(a, y, b, x, f);
        }
    }

    /** Roots and planks are walked up, half a block at a time. Fungus has to be hopped: it is what is there. */
    private void climb(Home p, int y, int steps, int kind) {
        for (int k = 0; k < steps; k++, up++) {
            if (kind == 1) {
                wedge(p, y + up, way, way + STEP, 1.3, Vox.BRACKET, Form.SLAB_TOP);
                way += STEP;
                continue;
            }
            Vox x = kind == 0 ? Vox.HEARTWOOD : Vox.PLANK_OLD;
            wedge(p, y + up, way, way + HALF, 1.1, x, Form.SLAB);
            wedge(p, y + up, way + HALF, way + 2 * HALF, 1.1, x, kind == 0 ? Form.FULL : Form.SLAB_TOP);
            way += 2 * HALF;
        }
    }

    private void landing(Home p, int y, double wide) {
        wedge(p, y + up - 1, way, way + wide, 0, Vox.PLANK_OLD, Form.SLAB_TOP);
        way += wide;
    }

    /** From one side to the other over nothing at all. Something fell across, and was found to be useful. */
    private void beam(Home p, int y) {
        double c = Math.cos(way - .3), s = Math.sin(way - .3);
        for (int b = -4; b <= 4; b++) for (int a = -4; a <= 4; a++) if (Math.abs(a * s - b * c) < .95 && p.empty(a, y + up - 1, b)) p.set(a, y + up - 1, b, Vox.HEARTWOOD);
        // and a rope to hold on to
        for (int b = -4; b <= 4; b++) for (int a = -4; a <= 4; a++) if (Math.abs(a * s - b * c - 1.6) < .5 && p.empty(a, y + up, b)) p.set(a, y + up, b, Vox.ROPE, Math.abs(c) > .7 ? Form.ROD_X : Form.ROD_Z);
        way += Math.PI - .3;
    }

    /** Out of a hole, along a ledge of the bark a quarter of the way round, and in at the next. */
    private void outside(Home p, int y) {
        int foot = y + up;
        double from = way, to = way + 1.9;
        for (int b = -10; b <= 10; b++) for (int a = -10; a <= 10; a++) {
            double d = Math.hypot(a, b), t = Math.atan2(b, a) - from;
            t -= Math.floor(t / (2 * Math.PI)) * 2 * Math.PI;
            boolean gate = t < .5 || t > to - from - .1 && t < to - from + .4;
            if (t > to - from + .4 || d < 3) continue;
            if (d > 5.3 && d < 8.2) {
                p.set(a, foot - 1, b, Vox.OAK_BARK);
                if (d < 7.4) p.set(a, foot - 2, b, Vox.OAK_BARK);
                for (int h = 0; h < 4; h++) p.set(a, foot + h, b, AIR);
                if (d > 7.3 && !gate) p.set(a, foot, b, Vox.ROPE, Math.abs(Math.sin(from + t)) > .7 ? Form.RAIL_X : Form.RAIL_Z);
                else if (d > 7.3) p.set(a, foot, b, Vox.TIMBER, Form.POST);
            } else if (gate && d <= 5.3) {
                for (int h = 0; h < 3; h++) p.set(a, foot + h, b, AIR);
                p.set(a, foot - 1, b, Vox.HEARTWOOD);
            }
        }
        // the inside must not be walked past: what is over the hollow here stays open
        way = to + .35;
        wedge(p, foot - 1, to - .2, way + .1, 1.5, Vox.HEARTWOOD, Form.FULL);
    }

    private void root(Home p, int y, double a) {
        if (Math.abs(Math.atan2(Math.sin(a - Math.PI / 2), Math.cos(a - Math.PI / 2))) < .5) a += .55;
        double u = Math.cos(a) * 5, w = Math.sin(a) * 5, high = 3.4, thick = 1.7;
        for (int s = 0; s < 16; s++) {
            u += Math.cos(a) * .7;
            w += Math.sin(a) * .7;
            a += (Noise.value(s / 3.0, a * 5, 873) - .5) * .45;
            high *= .82;
            thick *= .955;
            p.lump(u, p.stand((int) Math.round(u), (int) Math.round(w)) - 1 + high, w, thick, thick, thick, Mix.of(s % 3 == 0 ? Vox.OAK_MOSS : Vox.OAK_BARK));
        }
    }

    /** Boughs and what leaves are left. None to the west above the bed, so that nothing is in the way of the evening. */
    private void boughs(Home p, int y) {
        double[][] all = {{.2, 23, 12, .5}, {1.15, 29, 11, .45}, {2.35, 21, 9, .1}, {4.0, 22, 9, .15}, {4.95, 27, 12, .5}, {5.7, 32, 10, .7}, {.75, 34, 8, .75}};
        for (int i = 0; i < all.length; i++) {
            // from the thick of the trunk, and not from inside the hollow, where people are going up the stairs
            double a = all[i][0], u = Math.cos(a) * 5.9, w = Math.sin(a) * 5.9, h = all[i][1], rise = all[i][3], n = all[i][2];
            for (int s = 0; s < n * 1.4; s++) {
                double thick = 1.75 - s / (n * 1.4) * 1.1;
                p.lump(u, y + h, w, thick, thick, thick, Mix.of(Vox.OAK_BARK));
                u += Math.cos(a) * .72;
                w += Math.sin(a) * .72;
                h += rise * .72 * (1 - s / (n * 2.4));
                a += (Noise.value(s / 4.0, i * 7, 874) - .5) * .3;
            }
            for (int k = 0; k < 3; k++) {
                double t = 1 - k * .33, r = 3.6 - k * .5;
                leaves(p, u * t + (k == 1 ? 1.5 : 0), y + h + 1 - k * 1.2, w * t + (k == 2 ? 1.5 : 0), r, y + CROWN, i % 3 == 0 ? Vox.OAK_GOLD : Vox.OAK_LEAF);
            }
        }
    }

    private void leaves(Home p, double u, double y, double w, double r, int bed, Vox x) {
        int m = (int) r + 1;
        for (int h = -m; h <= m; h++) for (int b = -m; b <= m; b++) for (int a = -m; a <= m; a++) {
            int ua = (int) Math.floor(u) + a, yh = (int) Math.floor(y) + h, wb = (int) Math.floor(w) + b;
            double d = Math.hypot(Math.hypot(a, b), h * 1.5) / r + (Noise.value((ua + 60) / 2.2, yh / 2.0, (wb + 60) / 2.2, 875) - .5) * .8;
            if (d > 1 || Math.hypot(ua, wb) < 6.3 && yh > bed - 9 || ua < 2 && yh > bed - 3 || !p.empty(ua, yh, wb)) continue;
            p.set(ua, yh, wb, x);
        }
    }

    /** First landing: a chair, and a knothole for it to look out of. */
    private void chairRoom(Home p, int y, double a) {
        int u = (int) Math.round(Math.cos(a) * 2), w = (int) Math.round(Math.sin(a) * 2);
        int side = Works.side(Math.cos(a), Math.sin(a));
        for (int k = 3; k < 12; k++) for (int h = 1; h < 3; h++) for (int s = 0; s < 2 - h % 2 * 0; s++) if (h < 2 || s == 0) p.set(DU[side] * k + DU[side + 1 & 3] * s, y + h, DW[side] * k + DW[side + 1 & 3] * s, AIR);
        p.chair(DU[side] * 2, y, DW[side] * 2, side ^ 2);
        int t = side + 1 & 3;
        p.set(DU[side] * 2 + DU[t] * 2, y, DW[side] * 2 + DW[t] * 2, Vox.PLANK, Form.STOOL);
        p.set(DU[side] * 2 + DU[t] * 2, y + 1, DW[side] * 2 + DW[t] * 2, AIR);
        hang(p, DU[side] * 2 - DU[t], y, DW[side] * 2 - DW[t], 5);
    }

    /** Second landing: all the books that nobody would carry any further. */
    private void bookRoom(Home p, int y, double a) {
        for (int b = -4; b <= 4; b++) for (int u = -4; u <= 4; u++) {
            double d = Math.hypot(u, b), t = Math.abs(Math.atan2(Math.sin(Math.atan2(b, u) - a), Math.cos(Math.atan2(b, u) - a)));
            if (d < 3.1 || t > .95 || p.empty(u, y - 1, b)) continue;
            int high = 1 + p.pick(4, u, 5, b);
            for (int h = 0; h < high; h++) if (p.empty(u, y + h, b)) p.set(u, y + h, b, Vox.BOOKS, h == high - 1 && high > 1 ? Form.SLAB : Form.FULL);
            if (high < 3) p.candles(u, y + high, b);
        }
        hang(p, (int) Math.round(Math.cos(a + 1.1) * 2.6), y, (int) Math.round(Math.sin(a + 1.1) * 2.6), 6);
    }

    /** A lantern on as much rope as it takes to reach something, at least that high over the floor. */
    private void hang(Home p, int u, int y, int w, int least) {
        for (int h = least; h < 16; h++) if (!p.empty(u, y + h, w)) {
            int k = Math.min(h - 1, least - 1);
            p.set(u, y + k, w, Vox.LANTERN, Form.LAMP_HUNG);
            for (int n = k + 1; n < h; n++) p.set(u, y + n, w, Vox.ROPE, Form.ROD);
            return;
        }
    }

    /** The room at the top, which has no walls to speak of. */
    private void bedroom(Home p, int y) {
        double from = way - 3.4 * 2 * HALF;
        for (int b = -7; b <= 7; b++) for (int a = -7; a <= 7; a++) {
            double d = Math.hypot(a, b), t = Math.atan2(b, a) - from;
            t -= Math.floor(t / (2 * Math.PI)) * 2 * Math.PI;
            if (d > 6.6) continue;
            boolean hole = d < 3.75 && d > 1.3 && t < 3.4 * 2 * HALF + .1;
            if (hole) continue;
            if (d < 5.6 || p.empty(a, y - 1, b)) p.set(a, y - 1, b, Vox.PLANK_OLD, d > 5.6 ? Form.SLAB_TOP : Form.FULL);
        }
        for (int b = -7; b <= 7; b++) for (int a = -7; a <= 7; a++) if (rim(a, b) && p.empty(a, y, b)) {
            // posts at the corners, and one rope from each to the next
            boolean across = rim(a - 1, b) || rim(a + 1, b), along = rim(a, b - 1) || rim(a, b + 1);
            if (across == along || (a + b) % 4 == 0) p.set(a, y, b, Vox.TIMBER, Form.POST);
            else p.set(a, y, b, Vox.ROPE, across ? Form.ROD_X : Form.ROD_Z);
        }
        // the bed has its back to the broken crown and its feet to the sun
        for (int w = 2; w <= 3; w++) {
            p.set(3, y, w, Vox.CLOTH_CREAM, Form.LAYER6);
            p.set(2, y, w, Vox.CLOTH_RED, Form.SLAB);
            p.set(1, y, w, Vox.CLOTH_RED, Form.SLAB);
            p.set(4, y, w, Vox.PLANK_DARK);
            p.set(4, y + 1, w, Vox.PLANK_DARK, Form.SLAB);
        }
        // on one side what one wants at night; at the foot what one wants in the morning
        p.set(3, y, 4, Vox.CRATE);
        p.candles(3, y + 1, 4);
        p.set(2, y, 4, Vox.BOOKS, Form.LAYER3);
        p.set(0, y, 1, Vox.LEATHER, Form.BOOTS);
        p.set(0, y, 2, Vox.RUG, Form.LAYER1);
        p.set(0, y, 3, Vox.RUG, Form.LAYER1);
        p.set(-3, y, -3, Vox.PLANK_DARK, Form.TABLE);
        p.set(-3, y + 1, -3, Vox.LIME, Form.PLACE);
        p.chair(-3, y, -2, S);
        p.set(-4, y, -2, Vox.POTTED);
        // a line for the washing, with one sock's worth of linen on it
        for (int h = 0; h < 3; h++) {
            p.set(1, y + h, -5, Vox.TIMBER, Form.POST);
            p.set(-3, y + h, -5, Vox.TIMBER, Form.POST);
        }
        for (int u = -2; u <= 0; u++) p.set(u, y + 2, -5, u == -1 ? Vox.LINEN_BLUE : Vox.ROPE, u == -1 ? Form.PANE_X : Form.ROD_X);
        p.lampPost(-4, y, 3, W);
        p.spot("aside.oak.bed", -1, y, 2, W);
        p.settle(-25, y - CROWN + 8, -25, 25, y + 14, 25);
    }

    private static boolean rim(int a, int b) {
        double d = Math.hypot(a, b);
        return d > 5.7 && d <= 6.6;
    }

    // ---- the field

    /**
     * A field of wheat that was ripe eleven years ago and still is. The farmer sat by the gate and watched it until he had to go and tell somebody. There is
     * no scarecrow here: there are five places for him to have been.
     */
    private void field(Home p) {
        int[][] stands = {{-9, -8}, {8, -10}, {10, 5}, {-2, 9}, {-11, 4}};
        int px = 1, pz = -1;
        p.claim(-13, -13, 13, 13);
        p.claim(1, -16, 9, -14);
        for (int w = -13; w <= 13; w++) for (int u = -13; u <= 13; u++) {
            int g = p.ground(u, w), y = g + 1;
            double edge = Math.max(Math.abs(u) * (1 + .1 * Math.sin(w * .4)), Math.abs(w) * (1 + .08 * Math.cos(u * .5)));
            if (edge > 13) continue;
            double near = 99;
            for (int[] s : stands) near = Math.min(near, Math.hypot(u - s[0], w - s[1]));
            double prize = Math.hypot(u - px, w - pz);
            boolean furrow = Math.floorMod(w, 5) == 0;
            p.set(u, g, w, furrow || prize < 2 || near < 1.2 ? Vox.SOIL : Vox.DIRT);
            if (prize < 1.9) {
                if (prize > 1.2 && p.luck(u, 1, w) < .5) p.set(u, y, w, Vox.DIRT, Form.LAYER1);
            } else if (near < 1.6 || furrow) {
                if (!furrow && p.luck(u, 2, w) < .4) p.set(u, y, w, Vox.HAY, Form.LAYER1);
            } else if (p.luck(u, 3, w) < .93) p.set(u, y, w, Vox.WHEAT);
        }
        for (int i = 0; i < stands.length; i++) {
            int y = p.stand(stands[i][0], stands[i][1]);
            p.mark("aside.scarecrow." + (i + 1), stands[i][0] + .5, y, stands[i][1] + .5, i & 3, 0);
        }
        // the hedge round it is the land's; in the gap there is what is left of a gate
        int y = Math.max(p.stand(5, -16), p.stand(9, -16));
        for (int k = -1; k <= 1; k += 2) for (int h = p.stand(7 + k * 2, -16); h < y + 2; h++) p.set(7 + k * 2, h, -16, Vox.TIMBER, Form.POST);
        for (int w = -15; w < -13; w++) p.set(9, p.stand(9, w), w, Vox.PLANK_OLD, Form.RAIL_Z);
        // where he sat: a bench with its back to the hedge, a jug, half a loaf
        int b = p.stand(3, -15);
        p.bench(2, b, -15, 3, -15);
        p.set(4, b, -15, Vox.BARREL, Form.THICK);
        p.set(4, b + 1, -15, Vox.LOAVES, Form.LOW);
        p.set(1, b, -15, Vox.OCHRE, Form.JUG);
        p.mark("aside scarecrow", .5, p.stand(0, 2), 2.5, S, 13);
        p.mark("aside.scarecrow.prize", px + .5, p.stand(px, pz), pz + .5, N, 0);
    }

    // ---- the door

    /** A door in the middle of nothing, looked after by somebody. Its other side is in Highwick. */
    private void door(Home p) {
        int y = p.stand(0, 0);
        p.round(0, 0, 4, y - 1, 3);
        frame(p, y, 0);
        // three stones of a path that did not think it worth starting any further off
        p.set(0, y - 1, 2, Vox.FLAG);
        p.set(0, y - 1, 4, Vox.FLAG_B);
        p.set(1, y - 1, 5, Vox.FLAG);
        p.spot("aside door", 0, y, 1, N);
    }

    /** The frame, and what stands by it, which is the same on both sides: the opening is one wide and looks south. */
    static void frame(Home p, int y, int w) {
        for (int s = -1; s <= 1; s += 2) for (int h = 0; h < 2; h++) p.set(s, y + h, w, Vox.TIMBER);
        for (int u = -1; u <= 1; u++) p.set(u, y + 2, w, Vox.TIMBER_LIE);
        p.set(0, y + 3, w, Vox.TIMBER_LIE, Form.SLAB);
        for (int h = 0; h < 2; h++) p.set(0, y + h, w, AIR);
        p.set(0, y - 1, w, Vox.FLAG);
        // the mat that the key is under
        p.set(0, y, w + 1, Vox.RUG, Form.LAYER1);
        // somebody waters these
        p.set(-1, y, w + 1, Vox.POTTED);
        p.set(1, y, w + 1, Vox.POTTED);
        p.set(1, y + 2, w + 1, Vox.LANTERN, Form.LAMP_HUNG);
        p.set(1, y + 3, w + 1, Vox.IRON, Form.SLAB);
        p.set(1, y + 3, w, Vox.IRON, Form.SLAB);
    }

    // ---- the woodcutter's hut

    /**
     * Two of everything, and one of each has not been used. He cut a notch in the wall every evening, which was a mistake, because it has been evening for
     * eleven years.
     */
    private void notches(Home p) {
        int y = p.stand(0, 0);
        p.grade(-6, -6, 6, 6, y - 1, 5);
        Mix logs = Mix.of(Vox.TIMBER_LIE);
        // logs laid crossways at the corners, the ends left long
        for (int h = 0; h < 4; h++) {
            for (int s = -1; s <= 1; s += 2) {
                boolean longer = h % 2 == 0;
                for (int u = longer ? -5 : -4; u <= (longer ? 5 : 4); u++) p.set(u, y + h, s * 3, logs);
                for (int w = longer ? -3 : -4; w <= (longer ? 3 : 4); w++) if (Math.abs(w) != 3 || !longer) p.set(s * 4, y + h, w, logs);
            }
        }
        p.gable(-4, -3, 4, 3, y + 4, true, 1, 1, 0, Mix.BOARD_OLD);
        p.roof(-4, -3, 4, 3, y + 4, true, 1, 1, false, 1, Mix.of(Vox.SHAKE, Vox.SHAKE_B), Mix.PLANK_DARK, Mix.of(Vox.TIMBER_LIE));
        p.box(-3, y - 1, -2, 3, y - 1, 2, Mix.PLANK_OLD);
        p.clear(-3, y, -2, 3, y + 3, 2);
        p.door(-2, y, 3, S, 1, Vox.PLANK_DARK);
        p.set(-2, y - 1, 3, Vox.PLANK_OLD);
        p.set(-2, y - 1, 4, Vox.FLAG);
        // the evening comes in here and falls on the wall across from it
        p.window(-4, y + 1, 0, 1, 1, W, false, Mix.of(Vox.TIMBER_LIE));
        // eleven years, on the east wall, from under the eaves to the floor. The last row has only just been begun
        for (int h = 0; h < 3; h++) for (int w = -2; w <= 2; w++) p.set(4, y + h, w, h == 0 && w > 0 ? Vox.TIMBER_LIE : h == 0 && w == 0 ? Vox.TALLY_END : Vox.TALLY);
        p.mark("aside.notches.wall", 4, y + .5, .8, W, 0);
        p.chair(2, y, 0, W);
        // the hearth is on the north side; two of everything on the table
        p.hearth(1, y, -3, N, y + 9, Mix.RUBBLE);
        p.table(-1, y, 0, 0, 0);
        p.chair(-1, y, 1, S);
        p.chair(0, y, -1, N);
        p.set(-1, y + 1, 0, Vox.LIME, Form.PLACE);
        p.set(0, y + 1, 0, Vox.LIME, Form.PLACE);
        p.bed(-3, y, -2, N, Vox.CLOTH_GREEN);
        p.set(-2, y, -2, Vox.CLOTH_CREAM, Form.LAYER5);
        p.set(-2, y, -1, Vox.CLOTH_BLUE, Form.SLAB);
        p.lantern(0, y + 3, 1);
        // outside: a block with the axe in it, wood for a winter that has not come, and stumps
        for (int u = -3; u <= 3; u++) for (int h = 0; h < 3; h++) if (h < 2 || Math.abs(u) < 3) p.set(u, y + h, -5, Vox.OAK_WOOD, Form.FULL);
        p.set(4, y, 5, Vox.OAK_WOOD, Form.THICK);
        p.set(4, y + 1, 5, Vox.IRON, Form.PANE_X);
        p.lampPost(0, y, 5, S);
        for (int i = 0; i < 9; i++) {
            double a = i * .7 + .3, r = 8 + p.pick(4, i, 1, 2);
            int u = (int) Math.round(Math.cos(a) * r), w = (int) Math.round(Math.sin(a) * r);
            p.claim(u, w, u, w);
            p.set(u, p.stand(u, w), w, Vox.OAK_WOOD, i % 3 == 0 ? Form.FULL : Form.THICK);
        }
        p.spot("aside notches", 2, y, 1, E);
    }

    // ---- the supper

    /**
     * An upper room in the drowned village, its roof gone and the water over its floor. It is laid for eight, and the candles have been burning for as long as
     * the village has been down there. Seven places have somebody's own things at them.
     */
    private void supper(Home p) {
        final int floor = 61, y = 62;
        Mix wall = Mix.LIME.damp(Vox.LIME_WORN, y - 6, 5), oak = Mix.of(Vox.TIMBER), lie = Mix.of(Vox.TIMBER_LIE);
        for (int w = -5; w <= 5; w++) for (int u = -6; u <= 6; u++) {
            boolean edge = Math.abs(u) == 6 || Math.abs(w) == 5, corner = edge && (Math.abs(u) % 6 == 0 && Math.abs(w) == 5 || Math.abs(u) == 6 && w == 0);
            if (edge) for (int h = p.ground(u, w); h <= floor; h++) p.set(u, h, w, h < 59 ? Mix.RUBBLE : h == floor ? lie : corner ? oak : wall);
            else {
                p.set(u, floor, w, p.luck(u, 1, w) < .7 ? Mix.PLANK_OLD : Mix.PLANK_DARK);
                p.set(u, y, w, Vox.WATER);
            }
            // walls as high as they have been left, the west end nearly whole and the east one hardly there
            if (!edge) continue;
            int high = corner ? 4 : (int) Math.round(3.6 - (u + 6) * .27 + Noise.value((u + 30) / 2.0, (w + 30) / 2.0, 877) * 1.6);
            for (int h = 0; h < high; h++) p.set(u, y + h, w, corner ? oak : wall);
        }
        // the west gable still has its window, and two pairs of rafters still have each other
        for (int h = 4; h < 8; h++) for (int w = -4 + (h - 4); w <= 4 - (h - 4); w++) p.set(-6, y + h, w, Math.abs(w) == 4 - (h - 4) ? lie : wall);
        p.set(-6, y + 4, 0, Vox.PANE_LIT, Form.PANE_Z);
        p.set(-6, y + 5, 0, Vox.PANE_LIT, Form.PANE_Z);
        for (int u = -6; u <= 0; u += 3) {
            int cut = u == 0 ? 2 : 0;
            for (int k = 0; k <= 5; k++) {
                // a rafter goes up in joints: in from the wall and up, then on towards the ridge
                for (int side = -1; side <= 1; side += 2) {
                    if (side < 0 && k >= 5 - cut) continue;
                    int w = side * (5 - k), out = side < 0 ? 4 : 8;
                    if (u == -6) p.set(u, y + 4 + k, w, Vox.TIMBER_LIE);
                    else if (k == 5) p.set(u, y + 9, 0, Vox.TIMBER_LIE, Form.limb(cut > 0 ? 8 : 12));
                    else {
                        p.set(u, y + 4 + k, w, Vox.TIMBER_LIE, Form.limb(k == 0 ? 3 : out | 1));
                        p.set(u, y + 5 + k, w, Vox.TIMBER_LIE, Form.limb(2 | 12 - out));
                    }
                }
            }
            if (u > -6) for (int s = -1; s <= 1; s += 2) for (int h = 0; h < 4; h++) p.set(u, y + h, s * 5, oak);
        }
        for (int u = -5; u <= -1; u++) if (u != -3) p.set(u, y + 9, 0, Vox.TIMBER_LIE, Form.BEAM_X);
        // over the middle of the table, from the last whole tie
        for (int w = -4; w <= 4; w++) p.set(-3, y + 4, w, Vox.TIMBER_LIE, Form.BEAM_Z);
        p.set(-3, y + 3, 0, Vox.LANTERN, Form.LAMP_HUNG);
        // the door is on the side of the planks, which come up to it
        p.clear(1, y, -5, 1, y + 2, -5);
        p.set(0, y, -5, oak);
        p.set(2, y, -5, oak);
        for (int u = 0; u <= 2; u++) p.set(u, y + 3, -5, lie);
        for (int h = 0; h < 3; h++) for (int u = 0; u <= 2; u += 2) p.set(u, y + h, -5, oak);
        p.set(1, floor, -5, lie);
        for (int w = -7; w <= -6; w++) {
            p.set(1, y, w, Vox.PLANK_OLD, w == -6 ? Form.SLAB : Form.FULL);
            p.clear(1, y + 1, w, 1, y + 4, w);
        }
        for (int h = p.ground(0, -7); h < y; h++) p.set(1, h, -7, Vox.TIMBER, Form.PILLAR);
        // the table, with a cloth down the middle of it
        p.table(-3, y, 0, 3, 0);
        // west to east along the north side, then the south, then the ends
        int[][] seats = {{-2, -1, N}, {0, -1, N}, {2, -1, N}, {-2, 1, S}, {0, 1, S}, {2, 1, S}, {-4, 0, W}, {4, 0, E}};
        for (int i = 0; i < 8; i++) {
            int u = seats[i][0], w = seats[i][1];
            // the free one has been pulled out for somebody
            boolean yours = i == 7;
            if (i == 4) p.set(u, y, w, Vox.PLANK_DARK, Form.STOOL);
            else p.chair(yours ? 5 : u, y, w, seats[i][2]);
            p.mark(yours ? "aside.supper.yours" : "aside.supper." + (i + 1), (yours ? 5 : u) + .5, y + .5, w + .5, seats[i][2] ^ 2, 0);
        }
        for (int u = -3; u <= 3; u++) p.set(u, y + 1, 0, u == 0 ? Vox.LOAVES : u == -1 || u == 1 ? Vox.WAX : Vox.LIME, u == 0 ? Form.LOW : Form.PLACE);
        p.candles(-1, y + 1, 0);
        p.candles(1, y + 1, 0);
        // against the wall: a dresser with the good plates, coats on their pegs, and a cat's dish that is always full
        for (int w = -3; w <= -2; w++) {
            p.set(-5, y, w, Vox.PLANK_DARK);
            p.set(-5, y + 1, w, Vox.JARS, Form.SHELF_W);
            p.set(-5, y + 2, w, Vox.BRASS, Form.SHELF_W);
        }
        p.set(-5, y + 1, 3, Vox.LEATHER, Form.FLAT_W);
        p.set(-5, y + 1, 2, Vox.CLOTH_GREEN, Form.FLAT_W);
        p.set(-5, y + 1, 4, Vox.CLOTH_BLUE, Form.FLAT_W);
        p.set(4, y, 4, Vox.CRATE);
        p.set(4, y + 1, 4, Vox.WAX, Form.LAYER1);
        p.mark("aside supper", 1.5, y, -3.5, S, 5);
        p.claim(-8, -8, 8, 7);
    }

    // ---- the duel

    /**
     * A shelf of ice swept clean by a fight. On one side lies what the knight put down before it, on the other is what the wolf was standing in front of:
     * one can tell a good deal about both of them before choosing. The two themselves, and the ice they are in, are the game's.
     */
    private void duel(Home p) {
        int y = p.stand(0, 0);
        p.round(0, 0, 10, y - 1, 5);
        for (int w = -11; w <= 11; w++) for (int u = -11; u <= 11; u++) {
            double d = Math.hypot(u, w) + (Noise.value((u + 30) / 3.0, (w + 30) / 3.0, 878) - .5) * 3;
            if (d < 9) p.set(u, y - 1, w, d < 7 || p.luck(u, 1, w) < .4 ? Vox.ICE : Vox.SNOW);
            // snow thrown out by their feet into a low bank, open to the west
            else if (d < 11 && !(u < 0 && Math.abs(w) < 4)) p.set(u, y, w, Vox.SNOW, d < 10 ? Form.LAYER3 : Form.LAYER5);
        }
        // where they went round each other the ice is bare; what was there before lies about in drifts
        for (int w = -8; w <= 8; w++) for (int u = -8; u <= 8; u++) {
            double d = Math.hypot(u, w), n = Noise.value((u + 50) / 3.4, (w + 50) / 2.2, 879);
            if (d > 3.4 && d < 8 && n > .66) p.set(u, y - 1, w, Vox.SNOW);
        }
        // the breath that caught them both came from above and behind: a frozen wave, leaning out over the ring
        for (int i = -9; i <= 9; i++) {
            double a = -.2 + i * .075;
            int high = (int) Math.round(9.5 - Math.abs(i) * .7 - (i & 1) * 2.4 + p.luck(i, 2, 2) * 2);
            for (int h = 0; h < high; h++) {
                double r = 10.5 - h * h * .045 * (1.2 - Math.abs(i) * .06);
                int u = (int) Math.round(Math.cos(a) * r), w = (int) Math.round(Math.sin(a) * r);
                p.set(u, y + h, w, Vox.ICE);
                if (h < high - 2) p.set((int) Math.round(Math.cos(a) * (r + 1)), y + h, (int) Math.round(Math.sin(a) * (r + 1)), h < 2 ? Vox.SNOW : Vox.ICE);
            }
        }
        p.settle(-14, y - 2, -14, 14, y + 14, 14);
        // his side, to the south: the pack set down neatly, the helmet he meant to come back for, and four tails on a string
        p.set(-3, y, 7, Vox.LEATHER, Form.LOW);
        p.set(-2, y, 7, Vox.CLOTH_BLUE, Form.LAYER3);
        p.set(-4, y, 7, Vox.IRON, Form.POT);
        for (int h = 0; h < 3; h++) for (int k = 0; k < 2; k++) p.set(-6 + k * 3, y + h, 8, Vox.TIMBER, Form.POST);
        for (int u = -5; u <= -4; u++) p.set(u, y + 2, 8, Vox.ROPE, Form.ROD_X);
        p.set(-5, y + 1, 8, Vox.CLOTH_CREAM, Form.POST);
        p.set(-4, y + 1, 8, Vox.CLOTH_CREAM, Form.POST);
        // hers, to the north: a den under a slab, a hollow lined with what she pulled out of her own coat, and something small to chew
        p.lump(3, y, -10.5, 5, 4.2, 4, Mix.of(Vox.GRANITE));
        p.lump(7, y, -9, 2.4, 2.2, 2.4, Mix.of(Vox.GRANITE));
        p.lump(-1.5, y, -11, 2.6, 2.6, 2, Mix.of(Vox.GRANITE));
        p.lump(3, y - 1, -9.4, 2.6, 3.1, 2.6, Mix.of(AIR));
        p.clear(2, y, -8, 4, y + 1, -6);
        for (int u = 0; u <= 6; u++) for (int w = -13; w <= -6; w++) if (p.empty(u, y, w) || p.empty(u, y - 1, w)) p.set(u, y - 1, w, w > -8 ? Vox.SNOW : Vox.DIRT);
        for (int u = -5; u <= 10; u++) for (int w = -15; w <= -5; w++) for (int h = 1; h < 7; h++)
            if (p.get(u, y + h - 1, w) == Vox.GRANITE && p.empty(u, y + h, w) && p.empty(u, y + h + 2, w)) p.set(u, y + h, w, Vox.SNOW, Form.LAYER3);
        for (int u = 2; u <= 4; u++) p.set(u, y, -10, u == 3 ? Vox.CLOTH_CREAM : Vox.HAY, u == 3 ? Form.LAYER1 : Form.LAYER2);
        p.set(5, y, -9, Vox.BONES, Form.LAYER1);
        p.set(1, y, -8, Vox.SKULL, Form.POT);
        p.mark("aside.duel.den", 3.5, y, -8.5, S, 1);
        p.mark("aside.duel.knight", .5, y, 2, N, 0);
        p.mark("aside.duel.wolf", .5, y, -1, S, 0);
        p.mark("aside duel", -4.5, y, .5, E, 10);
    }

    // ---- the chalk giant

    /** Only what the people who scour him have left: he himself is drawn by the game, for reasons of his own. */
    private void chalk(Home p) {
        // the lamp is a block of the hill, hollowed, with a rim worn by hands. It is where his eye comes when he lies as he ought to
        int eu = 7, ew = -15, y = p.stand(eu, ew);
        p.claim(eu - 2, ew - 2, eu + 2, ew + 2);
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) for (int h = p.ground(eu + a, ew + b); h < y; h++) p.set(eu + a, h, ew + b, Vox.PALE);
        for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) p.clear(eu + a, y, ew + b, eu + a, y + 3, ew + b);
        p.set(eu, y, ew, Vox.PALE_TRIM, Form.FULL);
        p.set(eu, y + 1, ew, Vox.BRASS, Form.CAULDRON);
        p.mark("aside.chalk.eye", eu + .5, y + 1.5, ew + .5, W, 0);
        // at his feet, so to speak: a bench worn in two places, a bucket of white, a turf spade stuck in where it was last used
        int u = -20, s = p.stand(u, 3);
        p.claim(u - 1, 0, u + 1, 7);
        p.box(u, s - 1, 1, u, s - 1, 5, Vox.PALE, Form.FULL);
        for (int w = 1; w <= 5; w++) p.clear(u, s, w, u, s + 2, w);
        p.bench(u, s, 2, u, 4);
        p.set(u, s, 5, Vox.BARREL, Form.POT);
        p.set(u, s, 1, Vox.TIMBER, Form.POST);
        p.set(u, s + 1, 1, Vox.TIMBER, Form.POST);
        for (int i = 0; i < 5; i++) {
            int a = u + 1 + p.pick(2, i, 1, 1), b = p.pick(8, i, 2, 1);
            if (p.empty(a, p.stand(a, b), b)) p.set(a, p.stand(a, b), b, Vox.WAX, Form.LAYER1);
        }
        p.mark("aside chalk", .5, p.stand(0, 0), .5, W, 24);
    }

    // ---- the boat that knows where it is going

    /** A jetty where somebody took his boots off. The boat is the game's. */
    private void boat(Home p) {
        int wet = 0;
        for (int w = -4; w > -14; w--) wet = Math.max(wet, c.terrain.wet(p.x(0, w), p.z(0, w)));
        int y = wet + 1, land = 2;
        while (land > -9 && c.terrain.wet(p.x(0, land), p.z(0, land)) >= wet) land--;
        int from = land;
        for (int w = 6; w > -20; w--) if (c.terrain.wet(p.x(0, w), p.z(0, w)) >= wet) {
            from = w;
            break;
        }
        int end = from - 8;
        for (int w = from + 2; w >= end; w--) for (int u = 0; u <= 1; u++) {
            p.claim(u, w, u, w);
            if (p.ground(u, w) >= y) continue;
            p.set(u, y, w, Vox.PLANK_OLD, p.luck(u, 4, w) < .1 ? Form.LAYER3 : Form.SLAB);
            p.clear(u, y + 1, w, u, y + 4, w);
        }
        int last = from - 1 - (from - 1 - end) / 3 * 3;
        for (int w = from - 1; w >= last; w -= 3) for (int s = 0; s < 2; s++) {
            int u = s * 3 - 1;
            for (int h = p.ground(u, w); h <= y + (w == last ? 1 : 0); h++) p.set(u, h, w, Vox.TIMBER, Form.PILLAR);
        }
        end = last;
        // the last posts are worn thin by a rope that has been tied and untied by nobody
        p.set(-1, y + 2, end, Vox.ROPE, Form.LOW);
        p.set(2, y + 2, end, Vox.LANTERN, Form.LAMP);
        // the boots, side by side, toes to the water
        p.set(0, y + 1, end, Vox.LEATHER, Form.BOOTS);
        // on the bank: a drying net, a creel, a stool that looks out
        int g = p.stand(-3, from + 2);
        p.claim(-6, from + 1, 3, from + 5);
        for (int k = 0; k < 2; k++) for (int h = 0; h < 2; h++) p.set(-6 + k * 3, p.stand(-6 + k * 3, from + 3) + h, from + 3, Vox.TIMBER, Form.POST);
        for (int u = -5; u <= -4; u++) for (int h = 0; h < 2; h++) p.set(u, p.stand(u, from + 3) + h, from + 3, Vox.NET, Form.PANE_X);
        p.set(-2, p.stand(-2, from + 2), from + 2, Vox.PLANK_DARK, Form.STOOL);
        p.barrel(-1, p.stand(-1, from + 3), from + 3);
        p.mark("aside boat", -1.5, y, end + 2, N, 0);
        bones(new Home(c, 440, 566, 0));
    }

    /**
     * What lies in the middle of the mere. She was the first of them and nobody now knows of her; she went down there to die, curled round something,
     * and it is still alight.
     */
    private void bones(Home p) {
        int wet = c.terrain.wet(p.x(0, 0), p.z(0, 0));
        if (wet == 0) return;
        p.mark("aside.boat.middle", .5, wet + 1, .5, N, 0);
        // on a bank of silt, so that the light gets down to her
        for (int w = -24; w <= 24; w++) for (int u = -24; u <= 24; u++) {
            int to = wet - 8 - (int) Math.round(Math.max(0, Math.hypot(u, w) - 17) * .8);
            for (int h = p.ground(u, w) + 1; h <= to; h++) p.set(u, h, w, h == to ? Vox.SAND : Vox.MUD);
        }
        p.claim(-24, -24, 24, 24);
        int top = wet - 2;
        int steps = 230;
        for (int i = 0; i < steps; i++) {
            // nose to tail, in one turn and a half, from the inside out
            double f = i / (double) steps, a = 1.2 + f * 8.4, r = 5.5 + f * 12.5, u = Math.cos(a) * r, w = Math.sin(a) * r;
            int bed = p.ground((int) Math.round(u), (int) Math.round(w));
            double body = Math.exp(-Math.pow((f - .42) / .17, 2)), lift = 1 + 3.2 * body, thick = f < .1 ? .8 : f > .7 ? .95 - (f - .7) * 1.9 : .95 + .35 * body;
            if (i % 4 != 3) p.lump(u, bed + lift, w, thick, thick, thick, Mix.of(Vox.BONE));
            // a spine on every joint of her back
            if (i % 8 == 1 && f > .12 && f < .8) for (int h = 1; h < 2 + body * 2; h++) put(p, u, bed + lift + thick + h - .5, w, top, Form.POST);
            // ribs, down to the mud on both sides
            if (i % 7 == 2 && body > .22) for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 26; k++) {
                double t = k / 25.0 * 2.5, out = Math.sin(t) * 3.6 * body, up = (Math.cos(t) - 1) * 2.4 * body;
                put(p, u + Math.cos(a) * out * s, bed + lift + up, w + Math.sin(a) * out * s, top, Form.FULL);
            }
        }
        // the head, laid on its side along the first of the neck, and turned in to what she had
        double a = 1.05;
        for (int k = 0; k < 9; k++) {
            double u = Math.cos(a) * 5.6 + Math.sin(a) * k * .8, w = Math.sin(a) * 5.6 - Math.cos(a) * k * .8, wide = k < 4 ? 1.9 : 1.75 - (k - 3) * .2;
            int bed = p.ground((int) Math.round(u), (int) Math.round(w));
            p.lump(u, bed + 1.4, w, wide, wide * .8, wide, Mix.of(Vox.BONE));
            if (k == 3) for (int s = -1; s <= 1; s += 2) p.set((int) Math.floor(u + Math.cos(a) * 1.6 * s), bed + 2, (int) Math.floor(w + Math.sin(a) * 1.6 * s), Vox.COAL);
        }
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 7; k++) {
            double u = Math.cos(a) * (5.6 + s * (1.3 + k * .35)) - Math.sin(a) * k * .8, w = Math.sin(a) * (5.6 + s * (1.3 + k * .35)) + Math.cos(a) * k * .8;
            put(p, u, p.ground((int) Math.round(u), (int) Math.round(w)) + 2.4 + k * .4, w, top, Form.FULL);
        }
        // an egg, on a nest of the town's own silver
        int bed = p.ground(0, 0);
        for (int b = -2; b <= 2; b++) for (int d = -2; d <= 2; d++) if (Math.hypot(d, b) < 2.6) p.set(d, p.ground(d, b) + 1, b, Vox.BRASS, p.luck(d, 1, b) < .5 ? Form.LAYER3 : Form.SLAB);
        for (int h = 1; h < 5; h++) for (int b = -1; b <= 1; b++) for (int d = -1; d <= 1; d++) if (h == 2 || h == 3 && (d == 0 || b == 0) || d == 0 && b == 0) p.set(d, bed + h, b, d == 0 && b == 0 && h < 4 ? Vox.LANTERN : Vox.STAIN_GOLD);
        p.settle(-26, bed - 4, -26, 26, wet, 26);
    }

    private static void put(Home p, double u, double y, double w, int top, Form f) {
        int a = (int) Math.floor(u), b = (int) Math.floor(w), h = (int) Math.floor(y);
        if (h <= top && h > p.ground(a, b)) p.set(a, h, b, Vox.BONE, f);
    }

    // ---- the choir

    /** Four goblins have built themselves a concert hall out of a cart. The public is of the kind that does not walk out. */
    private void choir(Home p) {
        int y = p.stand(0, 0);
        p.round(0, 0, 5, y - 1, 4);
        p.claim(-7, -5, 6, 5);
        // the cart, on its side behind them, because somebody had heard that the sound has to come off something
        for (int w = -3; w <= 3; w++) for (int h = 0; h < 4; h++) if (h < 3 || Math.abs(w) < 3) p.set(4, y + h, w, h == 3 ? Vox.TIMBER_LIE : Vox.BOARD_OLD, h == 3 ? Form.SLAB : Form.FULL);
        for (int s = -1; s <= 1; s += 2) {
            for (int h = 0; h < 3; h++) p.set(3, y + h, s * 4, Vox.BOARD_OLD, Form.PANE_X);
            p.set(5, y + 2, s * 2, Vox.TIMBER_LIE, Form.BEAM_X);
        }
        p.wheel(6, y + 2, -2, false);
        // a stump each, by height of singer, the smallest highest
        int[] tall = {0, 1, 3, 4};
        for (int i = 0; i < 4; i++) {
            int w = -3 + i * 2;
            Form f = i == 0 ? Form.LAYER2 : i == 1 ? Form.SLAB : i == 2 ? Form.LAYER7 : Form.FULL;
            p.set(2, y, w, Vox.OAK_WOOD, f);
            p.mark("aside.choir." + (i + 1), 2.5, y + tall[i] / 4.0, w + .5, W, 0);
        }
        // footlights
        for (int w = -4; w <= 4; w += 2) p.candles(0, y, w);
        // who beats time stands on this, with his back to the public, like the real ones
        p.set(-2, y, -1, Vox.OAK_WOOD, Form.BEAM_Z);
        p.set(-2, y, 0, Vox.OAK_WOOD, Form.SLAB);
        p.mark("aside.choir.log", -1.5, y + .5, .5, E, 0);
        p.set(-1, y, -2, Vox.TIMBER, Form.POST);
        p.set(-1, y + 1, -2, Vox.CHART, Form.SLAB);
        // the drum
        p.set(0, y, 3, AIR);
        p.set(1, y, 5, Vox.BARREL, Form.THICK);
        p.set(1, y + 1, 5, Vox.CLOTH_CREAM, Form.LAYER1);
        p.mark("aside.choir.drum", 1.5, y + 1, 5.5, W, 0);
        // the public
        for (int i = 0; i < 5; i++) {
            int w = -4 + i * 2, u = i % 4 == 0 ? -5 : -6;
            // the one in the middle has a season ticket
            p.set(u, y, w, i == 2 ? Vox.CLOTH_RED : Vox.OAK_WOOD, i == 2 ? Form.FULL : Form.THICK);
            if (i == 3) p.set(u, y, w, Vox.PLANK_OLD, Form.STOOL);
            else p.set(u, y + 1, w, Vox.SKULL, Form.POT);
        }
        // where one listens from, up behind the bush
        int u = -11, w = 5;
        p.mark("aside choir", u + .5, p.stand(u, w), w + .5, E, 4);
    }

    // ---- the grave

    /** Dug this morning. The earth is still wet, there are flowers already, and whoever it was has left his dinner and means to come back. */
    private void grave(Home p) {
        int y = p.stand(0, 0);
        p.round(0, 0, 4, y - 1, 3);
        // two deep, with a step left at the foot of it for whoever has to get out again
        for (int u = -1; u <= 1; u++) {
            p.set(u, y - 1, 0, AIR);
            if (u > -1) p.set(u, y - 2, 0, u == 0 ? Vox.SOIL : AIR, u == 0 ? Form.SLAB : Form.FULL);
            p.set(u, y - 3, 0, Vox.SOIL);
            for (int s = -1; s <= 1; s += 2) for (int h = 1; h < 3; h++) p.set(u, y - h, s, h == 1 ? Vox.SOIL : Vox.DIRT);
        }
        p.set(-1, y - 1, 0, Vox.SOIL, Form.SLAB);
        p.set(-1, y - 2, 0, Vox.DIRT);
        p.set(2, y - 2, 0, Vox.DIRT);
        p.set(2, y - 1, 0, Vox.SOIL);
        // the stone, with nothing on it that was not cut by the game
        p.set(2, y, 0, Vox.TOMB, Form.PANE_Z);
        p.set(2, y + 1, 0, Vox.TOMB, Form.GRAVE_Z);
        p.mark("aside.grave.stone", 2.375, y + 1, .5, W, 0);
        // what came out of the hole, and the spade in it
        p.lump(.5, y - .6, 2.6, 2, 1.3, 1.1, Mix.of(Vox.SOIL, Vox.DIRT));
        p.set(1, y + 1, 2, Vox.TIMBER, Form.ROD);
        p.set(1, y + 2, 2, Vox.TIMBER, Form.ROD_Z);
        p.set(2, y, -1, Vox.POTTED);
        p.set(1, y, -1, Vox.PETALS);
        p.set(-1, y, -1, Vox.LANTERN, Form.LAMP);
        // his dinner, on the stone that is meant for somebody else, face down
        p.set(-1, y, 3, Vox.TOMB, Form.LAYER2);
        p.set(-2, y, 3, Vox.TOMB, Form.LAYER2);
        p.set(-3, y, 3, Vox.LOAVES, Form.POT);
        // and older ones, that nobody has come back to: three, going down the slope, each lower in the grass than the last
        for (int k = 0; k < 3; k++) {
            int u = 3 - k, w = -4 - k * 3, g = p.stand(u, w);
            p.claim(u, w, u, w);
            p.set(u, g, w, Vox.TOMB_MARK, k == 0 ? Form.GRAVE_Z : k == 1 ? Form.LOW : Form.LAYER2);
        }
        p.spot("aside grave", -3, y, 0, E);
    }

    // ---- the lanterns

    /** Twelve posts through the lagoon, each with a hook and nothing on it. At the end is the chair of the man who used to light them, which looks back. */
    private void lanterns(Home p) {
        int[][] at = {{574, 866}, {581, 867}, {588, 866}, {595, 863}, {601, 859}, {607, 855}, {613, 851}, {618, 846}, {622, 840}, {624, 833}, {624, 826}, {622, 819}};
        Home o = new Home(c, 0, 0, 0);
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1], wet = c.terrain.wet(x, z), y = Math.max(wet, c.terrain.top(x, z)) + 1;
            o.claim(x, z, x, z);
            // the seventh was put up on a bad day
            int high = 3 + i % 2, off = i == 6 ? 1 : 0;
            for (int h = o.ground(x, z) + 1; h <= y + high; h++) o.set(x + (h > y ? off : 0), h, z, Vox.TIMBER, Form.POST);
            if (off > 0) {
                o.set(x, y, z, Vox.TIMBER, Form.twig(34));
                o.set(x + 1, y, z, Vox.TIMBER, Form.twig(17));
            }
            int back = i < 7 ? W : S;
            // arms of a branch: 1 up, 2 down, 4 north, 8 south, 16 west, 32 east
            o.set(x + off, y + high, z, Vox.TIMBER, Form.twig(back == W ? 18 : 10));
            o.set(x + off + DU[back], y + high, z + DW[back], Vox.TIMBER, Form.twig(back == W ? 32 : 4));
            o.mark("aside.lanterns." + (i + 1), x + off + DU[back] + .5, y + high + .375, z + DW[back] + .5, back, 0);
        }
        // the island
        Home q = new Home(c, 618, 811, 1);
        int y = q.stand(0, 0);
        // half a boat, up on end, is a roof if one is not particular
        for (int h = 0; h < 4; h++) for (int w = -1; w <= 1; w++) for (int u = 0; u < 3; u++) {
            boolean shell = Math.abs(w) == 1 || u == 2;
            if (!shell || h == 3 && (Math.abs(w) == 1 || u == 0)) continue;
            q.set(-3 + (2 - u), y + h, w - 1, h == 2 ? Vox.CLOTH_BLUE : Vox.PLANK_OLD);
        }
        q.set(-2, y + 3, -1, Vox.PLANK_OLD);
        q.set(-2, y + 4, -1, Vox.TIMBER, Form.POST);
        q.chair(-2, y, -1, W);
        // his pole with the hook, a can of oil, a cup, the box where they all used to hang, with one still in it that will not light
        for (int h = 0; h < 4; h++) q.set(0, y + h, -3, Vox.TIMBER, h == 3 ? Form.twig(34) : Form.POST);
        q.set(0, y + 3, -4, Vox.TIMBER, Form.twig(18));
        q.set(1, y, -2, Vox.CRATE);
        q.set(1, y + 1, -2, Vox.IRON, Form.LAMP);
        q.set(0, y, 0, Vox.BRASS, Form.JUG);
        q.set(-1, y, -2, Vox.PLANK_DARK, Form.STOOL);
        q.claim(-5, -5, 5, 5);
        q.mark("aside.lanterns.end", 1.5, y, .5, E, 4);
        o.mark("aside lanterns", 571.5, Math.max(c.terrain.wet(571, 866), c.terrain.top(571, 866)) + 1, 866.5, E, 5);
    }

    // ---- the table

    /**
     * Laid for two on the edge of the cliff. The far chair is a good deal too large and has a round hole in its back, and from the near one the sun is just
     * about to sit down in it. It has been about to for eleven years.
     */
    private void table(Home p) {
        int y = p.stand(1, 1);
        for (int w = -4; w <= 5; w++) for (int u = -7; u <= 4; u++) y = Math.max(y, p.stand(u, w));
        p.grade(-7, -4, 4, 5, y - 1, 3);
        // the chair. The evening comes along here, seven back and two across, and as steep as this is high
        int cu = -5;
        for (int w = -2; w <= 2; w++) for (int h = 0; h <= 7; h++) {
            int a = Math.abs(w), b = Math.abs(h - 4);
            boolean ring = Math.max(a, b) == 2 && a + b < 4;
            if (h < 2 && a == 2) p.set(cu, y + h, w, Vox.TIMBER);
            else if (h == 1 || ring || a == 2 && b == 2) p.set(cu, y + h, w, ring ? Vox.BRASS : Vox.TIMBER_LIE);
            else if (h == 7 && a < 2) p.set(cu, y + h, w, Vox.BRASS, a == 0 ? Form.FULL : Form.SLAB);
        }
        // its seat and arms
        for (int w = -2; w <= 2; w++) for (int k = 1; k <= 2; k++) {
            p.set(cu + k, y + 1, w, Math.abs(w) < 2 ? Vox.CLOTH_RED : Vox.TIMBER_LIE, Form.SLAB);
            if (Math.abs(w) == 2) {
                p.set(cu + k, y + 2, w, Vox.TIMBER_LIE, Form.SLAB);
                if (k == 2) p.set(cu + k, y, w, Vox.TIMBER);
            }
        }
        // the table, and a cloth on it that somebody ironed
        for (int w = 0; w <= 2; w++) for (int u = -2; u <= 1; u++) {
            p.set(u, y, w, Vox.PLANK_DARK, (u == -2 || u == 1) && w != 1 ? Form.TABLE : Form.SLAB_TOP);
            p.set(u, y + 1, w, w == 1 ? Vox.CLOTH_RED : Vox.CLOTH_CREAM, Form.LAYER1);
        }
        // the great plate, and a cup that would do for a bath
        p.set(-2, y + 1, 1, Vox.BRASS, Form.LAYER2);
        p.set(-2, y + 1, 0, Vox.BRASS, Form.CAULDRON);
        // a small plate and a small cup
        p.set(1, y + 1, 2, Vox.LIME, Form.PLACE);
        // supper, one slice gone. Four candles have been let burn down and a fifth has been lit from the last of them
        p.set(0, y + 1, 1, Vox.LOAVES, Form.LOW);
        p.candles(-1, y + 1, 0);
        p.set(-1, y + 1, 2, Vox.WAX, Form.LAYER2);
        p.set(0, y + 1, 0, Vox.WAX, Form.LAYER2);
        p.set(0, y + 1, 2, Vox.BRASS, Form.JUG);
        p.chair(2, y, 2, E);
        p.set(3, y, 3, Vox.PLANK_DARK, Form.STOOL);
        p.set(3, y, 0, Vox.SACK, Form.LOW);
        p.lampPost(3, y, -3, W);
        p.mark("aside.table.sun", cu + 1.5, y + 1.5, .5, E, 0);
        p.mark("aside table", 3.5, y, 2.5, W, 3);
    }
}
