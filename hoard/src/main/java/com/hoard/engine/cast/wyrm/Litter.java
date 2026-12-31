package com.hoard.engine.cast.wyrm;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import static com.hoard.engine.cast.wyrm.Hide.*;

/**
 * What there is on a very old, very big animal besides itself: plates that stand off the hide, roots, shelves of fungus, flowers, a nest, and
 * everything that was ever stuck into it and never came out. All of it is real boxes, so that somebody standing next to it sees big, middling
 * and small things with light on their edges and shade under them.
 */
final class Litter {
    private Litter() {
    }

    private static final int[] SHAFT = ramp(0x4A3626, 0x7A5C3E, 0xA98458), STEEL = ramp(0x2B3037, 0x4D565E, 0x7F8B93, 0xB9C4C8, 0xEAF2F2), RUSTY = ramp(0x3A2119, 0x5E3425, 0x8A5234),
            SHELF = ramp(0x5A2E1C, 0x8F4B26, 0xC77A35, 0xEBB468, 0xF7E3B8), TWIG = ramp(0x2E2219, 0x4C3828, 0x6F543A, 0x967550), EGG = ramp(0x4E8A97, 0x7FBFC6, 0xB5E3E0);

    /** One plate against a side of something: its middle, its size, how far its lower edge stands off, and how crooked it hangs. */
    static void plate(Model.Bone b, int face, double x, double y, double z, int wide, int high, int thick, double off, double crooked, Paint p) {
        if (face == Paint.NORTH) b.box(x - wide / 2.0, y - high / 2.0, z - thick / 2.0, wide, high, thick, off, 0, crooked, p);
        else if (face == Paint.SOUTH) b.box(x - wide / 2.0, y - high / 2.0, z - thick / 2.0, wide, high, thick, -off, 0, crooked, p);
        else b.box(x - thick / 2.0, y - high / 2.0, z - wide / 2.0, thick, high, wide, crooked, 0, face == Paint.WEST ? -off : off, p);
    }

    interface Board {
        Paint paint(int which);
    }

    /**
     * Rows of plates lapping over each other like the slates of a roof that nobody has looked after.
     *
     * @param along the middle of the wall they are on, sideways; top where the first row begins; wall how far out the wall is
     */
    static void shingles(Model.Bone b, int face, double along, double top, double wall, double wide, int across, int rows, double step, int high, int seed, Board board) {
        boolean side = face == Paint.WEST || face == Paint.EAST;
        double out = face == Paint.WEST || face == Paint.NORTH ? -1 : 1, one = wide / across;
        for (int r = rows - 1; r >= 0; r--)
            for (int i = 0; i < across; i++) {
                int k = pick(i + r * 7, seed, 131), w = (int) Math.round(one) + (k % 3 == 0 ? 1 : 0), h = high + k / 3 % 3 - 1;
                double a = along - wide / 2 + (i + .5 + (r % 2 == 0 ? .12 : -.12)) * one, y = top - r * step - h / 2.0 + k / 9 % 3 * .5, o = wall + out * (.35 + k / 27 % 3 * .25);
                plate(b, face, side ? o : a, y, side ? a : o, w, h, 2, 9 + k / 81 % 9, k / 729 % 9 - 4, board.paint(k));
            }
    }

    /** A bar from here that way, thinner than a whole pixel if asked to be. Returns where it ends. */
    static double[] rod(Model.Bone b, double[] from, double[] way, double length, int w, int d, double thinner, Paint p) {
        double l = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]), dx = way[0] / l, dy = way[1] / l, dz = way[2] / l;
        int high = Math.max(1, (int) Math.round(length));
        b.over(from[0] + dx * length / 2 - w / 2.0, from[1] + dy * length / 2 - high / 2.0, from[2] + dz * length / 2 - d / 2.0, w, high, d, -thinner, Math.toDegrees(Math.acos(dy)), Math.toDegrees(Math.atan2(dx, dz)), 0, p);
        return new double[]{from[0] + dx * length, from[1] + dy * length, from[2] + dz * length};
    }

    private static double[] on(double[] from, double[] way, double much) {
        double l = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
        return v(from[0] + way[0] / l * much, from[1] + way[1] / l * much, from[2] + way[2] / l * much);
    }

    /** Somebody's arrow, with what is left of its feathers in his colour. */
    static void arrow(Model.Bone b, double[] in, double[] way, double length, int feathers) {
        rod(b, in, way, length, 1, 1, .24, (f, x, y, z, u, v, w, h) -> SHAFT[v % 4 == 3 ? 1 : 2]);
        Paint p = (f, x, y, z, u, v, w, h) -> v == h - 1 && u != 1 ? 0 : v == 1 ? 0xFF000000 | (feathers >> 1 & 0x7F7F7F) : 0xFF000000 | feathers;
        double[] tail = on(in, way, length - 3);
        rod(b, tail, way, 3, 3, 1, .3, p);
        rod(b, tail, way, 3, 1, 3, .3, p);
    }

    /** A sword up to half its length in it. Whoever left it did not come back for it. */
    static void sword(Model.Bone b, double[] in, double[] way, double length, int grip) {
        rod(b, in, way, length, 2, 1, .15, (f, x, y, z, u, v, w, h) -> pick(u, v, 17) % 5 == 0 ? RUSTY[1 + v % 2] : f == Paint.NORTH || f == Paint.SOUTH ? STEEL[u == 0 ? 3 : 1] : STEEL[4]);
        rod(b, on(in, way, length), way, 1, 6, 2, .1, (f, x, y, z, u, v, w, h) -> STEEL[f == Paint.UP ? 3 : u == 0 || u == w - 1 ? 1 : 2]);
        rod(b, on(in, way, length + 1), way, 3, 1, 1, 0, (f, x, y, z, u, v, w, h) -> v % 2 == 0 ? 0xFF000000 | grip : 0xFF000000 | (grip >> 1 & 0x7F7F7F));
        rod(b, on(in, way, length + 4), way, 1, 2, 2, .1, plain(STEEL[2]));
    }

    /** A spear that broke: the end of the shaft is splinters. */
    static void spear(Model.Bone b, double[] in, double[] way, double length, int rag) {
        rod(b, in, way, length, 1, 1, .08, (f, x, y, z, u, v, w, h) -> v == 0 ? SHAFT[2] : SHAFT[(u + v) % 5 == 0 ? 0 : 1]);
        rod(b, on(in, way, length), v(way[0] + .3, way[1] + .2, way[2]), 2, 1, 1, .28, plain(SHAFT[2]));
        if (rag == 0) return;
        double[] at = on(in, way, length * .55);
        b.over(at[0] - .5, at[1] - 7, at[2] - 1.5, 1, 7, 3, -.3, (f, x, y, z, u, v, w, h) -> v > h - 2 - pick(u, f, 29) % 3 ? 0 : 0xFF000000 | (v % 3 == 2 ? rag >> 1 & 0x7F7F7F : rag));
    }

    /** Shelves of fungus, one above another. */
    static void fungus(Model.Bone b, int face, double x, double y, double z, int most) {
        Paint p = (f, u0, y0, z0, u, v, w, h) -> f == Paint.DOWN ? SHELF[4] : f != Paint.UP ? SHELF[3] : SHELF[Math.min(Math.min(u, w - 1 - u), Math.min(v, h - 1 - v)) == 0 ? 3 : (u + v) % 3 == 0 ? 1 : 2];
        for (int i = 0; i < 3; i++) {
            int wide = most - i, deep = Math.max(2, most - 2 - i);
            double push = i % 2 == 0 ? .8 : -1.1, up = y + i * 2.3;
            boolean side = face == Paint.WEST || face == Paint.EAST;
            if (side) b.box(x - deep / 2.0, up, z + push - wide / 2.0, deep, 1, wide, 0, 0, face == Paint.WEST ? 6 : -6, p);
            else b.box(x + push - wide / 2.0, up, z - deep / 2.0, wide, 1, deep, p);
        }
    }

    /** A small flower, flat against a side of it or looking up. */
    static void flower(Model.Bone b, int face, double x, double y, double z, int petals) {
        Paint p = (f, x0, y0, z0, u, v, w, h) -> w < 3 || h < 3 ? (u + v) % 2 == 0 && (w > 1 || h > 1) ? 0 : 0xFF000000 | petals : (u + v) % 2 == 0 && u != 1 ? 0 : u == 1 && v == 1 ? 0xFFFFC23A : 0xFF000000 | petals;
        boolean side = face == Paint.WEST || face == Paint.EAST, up = face == Paint.UP;
        int w = side ? 1 : 3, h = up ? 1 : 3, d = side || up ? 3 : 1;
        b.over(x - w / 2.0, y - h / 2.0, z - d / 2.0, w, h, d, -.2, p);
    }

    /** Blades of grass or fern growing out of it: two crossed cards. */
    static void sprig(Model.Bone b, double x, double y, double z, int wide, int high, int[] green, int seed) {
        Paint p = (f, x0, y0, z0, u, v, w, h) -> {
            if (f == Paint.UP || f == Paint.DOWN || w < 2) return 0;
            int tall = 1 + pick(u, seed, 37) % h, up = h - 1 - v;
            return up >= tall ? 0 : of(green, up == tall - 1 ? 3 : up == 0 ? 0 : 1 + u % 2);
        };
        b.box(x - wide / 2.0, y, z - .5, wide, high, 1, 0, 45, 0, p);
        b.box(x - wide / 2.0, y, z - .5, wide, high, 1, 0, -45, 0, p);
    }

    /** A nest, and what is in it. */
    static void nest(Model.Bone b, double x, double y, double z, int wide, int eggs) {
        Paint p = (f, x0, y0, z0, u, v, w, h) -> {
            int k = pick(u + v * 3, f, 43) % 4;
            return pick(u, v, 47) % 9 == 0 && (v == 0 || v == h - 1) ? 0 : TWIG[f == Paint.DOWN ? 0 : k];
        };
        double r = wide / 2.0;
        b.box(x - r + 1, y, z - r + 1, wide - 2, 1, wide - 2, p);
        for (int s = -1; s <= 1; s += 2) {
            b.box(x - r, y, s < 0 ? z - r : z + r - 2, wide, 3, 2, s * -14, 0, s * 3, p);
            b.box(s < 0 ? x - r : x + r - 2, y + .4, z - r, 2, 3, wide, s * 2, 0, s * 14, p);
        }
        rod(b, v(x + r - 1, y + 1, z - r + 1), v(1, .3, -.4), 4, 1, 1, .2, plain(TWIG[3]));
        rod(b, v(x - r + 1, y + 1, z + r - 2), v(-1, .5, .3), 5, 1, 1, .2, plain(TWIG[2]));
        rod(b, v(x - r + 2, y + 1.5, z - r), v(-.6, .2, -1), 3, 1, 1, .2, plain(TWIG[3]));
        double[][] at = {{-1.2, -.6}, {1.2, .2}, {-.2, 1.5}};
        for (int i = 0; i < eggs; i++) b.over(x + at[i][0] - 1, y + 1.2, z + at[i][1] - 1, 2, 3, 2, -.2, i * 9 - 8, i * 40, 0, (f, x0, y0, z0, u, v, w, h) -> pick(u, v, f + 53) % 5 == 0 ? EGG[0] : EGG[v == 0 || f == Paint.UP ? 2 : 1]);
    }

    /** A knight's helmet, by the strap. */
    static void helmet(Model.Bone b, double x, double y, double z) {
        rod(b, v(x, y, z), v(0, -1, 0), 2, 1, 1, .25, plain(SHAFT[0]));
        Paint p = (f, x0, y0, z0, u, v, w, h) -> {
            if (f == Paint.DOWN) return 0xFF101216;
            if (f == Paint.NORTH && v == 2 && u != w / 2) return 0xFF07080A;
            if (f == Paint.NORTH && v > 2 && (u + v) % 2 == 0 && u != w / 2) return 0xFF14171B;
            int i = f == Paint.UP ? 3 : u == 0 ? 3 : u == w - 1 ? 1 : 2;
            return pick(u, v, f + 59) % 7 == 0 ? RUSTY[1] : f == Paint.NORTH && u == w / 2 ? STEEL[4] : STEEL[i];
        };
        b.box(x - 2.5, y - 7.5, z - 2.5, 5, 6, 5, 5, 24, 8, p);
        b.over(x - 2.5, y - 4.4, z - 2.5, 5, 1, 5, .3, 5, 24, 8, plain(STEEL[1]));
    }

    /** A length of chain going down from here, swinging a little to one side at each link. */
    static void chain(Model.Bone b, double x, double y, double z, int links, double lean, int[] iron) {
        for (int i = 0; i < links; i++) {
            Paint p = (f, x0, y0, z0, u, v, w, h) -> w > 2 || h > 2 ? u == 1 && v == 1 && w == 3 ? 0 : iron[v == 0 ? 4 : v == h - 1 ? 1 : 3] : iron[2];
            if (i % 2 == 0) b.over(x - 1.5 + i * lean, y - 3 - i * 2.2, z - .5, 3, 3, 1, -.2, 0, 0, 0, p);
            else b.over(x - .5 + i * lean, y - 3 - i * 2.2, z - 1.5, 1, 3, 3, -.2, 0, 0, 0, p);
        }
    }

    /** What is left of a candle, stuck on in its own wax. */
    static void stub(Model.Bone b, double x, double y, double z, int high, int[] wax) {
        Paint run = (f, x0, y0, z0, u, v, w, h) -> f == Paint.UP ? wax[2 + (u + v) % 2] : v > pick(u + f * 5, high, 61) % h ? 0 : wax[v == 0 ? 3 : 1 + u % 2];
        b.box(x - 2, y - 1.6, z - 2, 4, 3, 4, run);
        b.box(x - 1, y, z - 1, 2, high, 2, (f, x0, y0, z0, u, v, w, h) -> f == Paint.UP ? wax[1] : wax[v == 0 ? 3 : u == 0 ? 2 : 1]);
        b.over(x - .5, y + high - .2, z - .5, 1, 1, 1, -.25, plain(0xFF17120F));
    }

    /** A padlock, shut, hanging down from there: its keyhole looks ahead. */
    static void lock(Model.Bone b, double x, double y, double z, int wide, int[] metal) {
        Paint p = (f, x0, y0, z0, u, v, w, h) -> {
            if (f == Paint.NORTH && (u == w / 2 && v > 1 && v < h - 1 || v == 2 && Math.abs(u - w / 2) == 1 && w > 5)) return 0xFF07080A;
            return metal[f == Paint.UP || v == 0 ? 4 : f == Paint.DOWN || v == h - 1 ? 1 : u == 0 ? 4 : u == w - 1 ? 2 : pick(u, v, 67) % 6 == 0 ? 2 : 3];
        };
        double r = wide / 2.0;
        b.box(x - r, y - wide - 2, z - 1.5, wide, wide, 3, p);
        for (int s = -1; s <= 1; s += 2) b.box(x + s * (r - 1.5) - .5, y - 2, z - .5, 1, 3, 1, plain(metal[s < 0 ? 4 : 2]));
        b.box(x - r + 1, y + .4, z - .5, wide - 2, 1, 1, plain(metal[4]));
    }

    /** The head of a rivet or a stud. */
    static void rivet(Model.Bone b, int face, double x, double y, double z, int[] metal) {
        boolean side = face == Paint.WEST || face == Paint.EAST;
        b.over(x - (side ? .5 : 1), y - 1, z - (side ? 1 : .5), side ? 1 : 2, 2, side ? 2 : 1, -.1, (f, x0, y0, z0, u, v, w, h) -> metal[f == Paint.UP || u == 0 && v == 0 ? metal.length - 1 : v == 0 ? metal.length - 2 : metal.length - 4]);
    }
}
