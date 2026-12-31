package com.hoard.engine.cast.wyrm;

import com.hoard.engine.M4;
import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Size;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import static com.hoard.engine.cast.wyrm.Hide.*;

/**
 * The mill of Underwick, and what lives under it: a hermit crab as big as a house, which has a house. It walks a round of the vale. When it
 * sits down the legs dig themselves in, the turf comes down flat on the grass and the big claw, which is as mossy as the wall round it, shuts
 * the hole in front; after that it is a mill on a hill.
 *
 * {@link Motion#extra} is how far it is folded up: 0 walking about, 1 a mill. Run it evenly over {@link #FOLD} seconds, either way.
 */
public final class Lodger implements Role {
    /** Seconds it takes to sit down and shut, or to get up. */
    public static final float FOLD = 7;
    /** The bone that everything stands on that one can stand on. */
    public static final String BACK = "back";
    /** How far the turf is off the ground when it is up, in pixels. */
    private static final float HIGH = 30;

    private static final int LEGS = 6;
    private static final Act LISTEN = new Act("listen", 1, 3, 4, 0, 0), PEEP = new Act("peep", 1, 2, 3, 0, 0);
    private static final Act[] ACTS = {LISTEN, PEEP};
    private static final Size SIZE = new Size(9, 15, 5);

    // ---- colours

    private static final int[] SHELL = ramp(0x1E0C12, 0x40181C, 0x6A2822, 0x96402A, 0xBE6338, 0xDF9C60), PALE = ramp(0x4A3A34, 0x7D6450, 0xAE9270, 0xD6C096, 0xF1E6C2),
            STONE = ramp(0x2B2830, 0x46424C, 0x696367, 0x7A736F, 0x8C8478, 0xA8A08F), MOSS = ramp(0x28331F, 0x384726, 0x4B5D2E, 0x617439, 0x7B8C47, 0x99A45C),
            GRASS = ramp(0x3C3422, 0x554A29, 0x726133, 0x8F783D, 0xAB904B, 0xC4A962), SOIL = ramp(0x241712, 0x35231F, 0x4A3027, 0x5E3F2E, 0x71503A),
            WOOD = ramp(0x211915, 0x362820, 0x4E3A2C, 0x69503A, 0x86694B, 0xA48660), CREAM = ramp(0x4F463D, 0x746957, 0x9A8D73, 0xBDB092, 0xD8CDAD, 0xEFE7CB),
            SHAKE = ramp(0x2C2628, 0x423834, 0x574A41, 0x6D5D4E, 0x83715D, 0x99866D), CLOTH = ramp(0x6E6656, 0xA0967D, 0xC9BFA2, 0xE4DCC0, 0xF6F1DC), IRON = ramp(0x17181C, 0x2A2D33, 0x434850, 0x646B73, 0x9099A0);
    private static final int LAMP = 0xFFB650;

    /** A paint worked out in the small pixels, sixteen to a block, which is what the houses round here are made of. */
    private interface Small {
        int at(int f, int x, int y, int z, int u, int v, int w, int h);
    }

    private static Paint small(Small s) {
        return new Paint() {
            @Override
            public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
                return s.at(f, x * 2, y * 2, z * 2, u * 2, v * 2, w * 2, h * 2);
            }

            @Override
            public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
                return s.at(f, x, y, z, u, v, w, h);
            }
        };
    }

    private static boolean flat(int f) {
        return f == Paint.UP || f == Paint.DOWN;
    }

    /** Moss as it grows: in cushions, more of it where the first number is greater. 0 for none here. */
    private static int moss(int a, int b, int seed, int inAHundred) {
        int big = pick(Math.floorDiv(a + Math.floorDiv(b, 3), 7), Math.floorDiv(b, 5), seed) % 100, one = pick(a, b, seed + 1) % 100;
        if (big + one / 6 >= inAHundred) return 0;
        return of(MOSS, 1 + one % 3 + (wrap(b, 5) == 4 ? 1 : 0));
    }

    /** Weatherboards, lapped, no two of the same age, green towards the ground. */
    private static Paint boards(int seed, int green) {
        return small((f, x, y, z, u, v, w, h) -> {
            int a = along(f, x, z) + 500, row = Math.floorDiv(y, 5), q = wrap(y, 5), piece = Math.floorDiv(a + pick(row, seed, 3) % 40, 34), end = wrap(a + pick(row, seed, 3) % 40, 34);
            if (flat(f)) return of(WOOD, f == Paint.UP ? 3 + pick(x / 3, z, seed) % 2 : 0);
            int m = moss(a, y, seed + f, green - y / 2);
            if (m != 0 && q != 0) return m;
            int age = pick(piece, row, seed + f) % 12, i = 4 - (age < 3 ? 1 : 0) + (age == 11 ? 1 : 0);
            if (q == 0) return of(CREAM, 0);
            if (q == 4) i++;
            if (end == 0) return of(CREAM, 1);
            if ((end == 2 || end == 32) && q == 2) return of(WOOD, 1);
            if (pick(a / 4, row, seed + 9) % 9 == 0 && q < 3) i--;
            // Where one has come off there is only what was behind it.
            if (age == 5 && pick(piece, row, seed) % 4 == 0) return of(WOOD, q == 1 ? 0 : 1 + (a / 5 & 1));
            return of(CREAM, i);
        });
    }

    /** Stones out of the fields, no two alike, with moss in the joints and on every ledge. */
    private static Paint stones(int seed, int green) {
        return small((f, x, y, z, u, v, w, h) -> {
            int a = flat(f) ? x : along(f, x, z), b = flat(f) ? z : y, row = Math.floorDiv(b, 7), q = wrap(b, 7), shift = pick(row, seed, 5) % 13, wide = 11 + pick(row, seed, 6) % 5, i = Math.floorDiv(a + shift, wide), p = wrap(a + shift, wide);
            int m = moss(a, b, seed + f, flat(f) ? green + 30 : green);
            if (m != 0) return m;
            if (q == 0 || p == 0) return of(STONE, 0);
            boolean corner = (q == 1 || q == 6) && (p == 1 || p == wide - 1);
            if (corner) return of(STONE, 1);
            int k = 2 + pick(i, row, seed + 7) % 3 + (q == 6 ? 1 : 0) - (q == 1 || p == wide - 1 ? 1 : 0) - (pick(a, b, seed) % 11 == 0 ? 1 : 0);
            return of(STONE, f == Paint.DOWN ? k - 2 : k);
        });
    }

    /** The hill it took with it: grass on top and hanging over the edge, and earth with stones in it. */
    private static final Paint TURF = small((f, x, y, z, u, v, w, h) -> {
        int a = flat(f) ? x : along(f, x, z), k = pick(a, flat(f) ? z : v, 11);
        if (f == Paint.UP) {
            int patch = pick(Math.floorDiv(x + z / 3, 9), Math.floorDiv(z, 7), 13) % 5;
            return patch == 0 ? of(MOSS, 2 + k % 3) : of(GRASS, 2 + k % 7 / 3 + (patch == 1 ? 1 : 0));
        }
        if (f == Paint.DOWN) return of(SOIL, k % 3);
        int hang = 3 + pick(a / 2, 3, f + 17) % 5;
        if (v < hang) return of(v == 0 ? GRASS : k % 3 == 0 ? MOSS : GRASS, v == 0 ? 4 : v == hang - 1 ? 1 : 2 + k % 2);
        int s = pick(Math.floorDiv(a, 5), Math.floorDiv(v, 4), 19) % 9;
        return s == 0 ? of(STONE, wrap(v, 4) == 0 ? 4 : 2) : of(SOIL, 1 + k % 4 / 2 + (v < hang + 2 ? -1 : 0));
    });

    private static final Paint EARTH = small((f, x, y, z, u, v, w, h) -> {
        int a = flat(f) ? x : along(f, x, z), b = flat(f) ? z : y, k = pick(a, b, 23), s = pick(Math.floorDiv(a, 7), Math.floorDiv(b, 5), 29) % 8;
        if (s == 0) return of(STONE, wrap(b, 5) == 4 ? 4 : wrap(b, 5) == 0 ? 1 : 2 + k % 2);
        return of(SOIL, (f == Paint.DOWN ? 0 : 1) + k % 5 / 2);
    });

    private static Paint wood(int seed) {
        return small((f, x, y, z, u, v, w, h) -> {
            boolean lies = w > h;
            int a = lies ? u : v, b = lies ? v : u, k = pick(b, a / 7, seed);
            return of(WOOD, (f == Paint.UP ? 4 : f == Paint.DOWN ? 1 : 3) - (b == (lies ? h : w) - 1 ? 1 : 0) + (b == 0 ? 1 : 0) - (k % 4 == 0 ? 1 : 0));
        });
    }

    /** Planks to walk on, running across: worn pale down the middle. */
    private static final Paint DECK = small((f, x, y, z, u, v, w, h) -> {
        if (!flat(f)) return of(WOOD, v == 0 ? 4 : wrap(along(f, x, z), 6) == 0 ? 0 : 2);
        int row = Math.floorDiv(x, 6), q = wrap(x, 6), k = pick(row, Math.floorDiv(z, 9), 31);
        if (q == 0) return of(WOOD, 0);
        int end = wrap(z + pick(row, 1, 33) % 50, 50);
        if (end == 0) return of(WOOD, 1);
        if ((end == 2 || end == 48) && q == 3) return of(IRON, 1);
        return of(WOOD, (f == Paint.UP ? 4 : 1) - (k % 3 == 0 ? 1 : 0) + (q == 5 ? 1 : 0));
    });

    private static final Paint ROOF = small((f, x, y, z, u, v, w, h) -> {
        int a = flat(f) ? z : along(f, x, z), b = flat(f) ? Math.abs(x) : -y, row = Math.floorDiv(b, 6), q = wrap(b, 6), wide = 5 + pick(row, 2, 37) % 3, s = pick(row, 4, 39) % 7, i = Math.floorDiv(a + s, wide), p = wrap(a + s, wide);
        if (f == Paint.DOWN) return of(WOOD, 1);
        int m = moss(a, b, 41 + f, f == Paint.UP ? 34 : 22);
        if (m != 0) return m;
        int k = pick(i, row, 43) % 9;
        if (p == 0) return of(SHAKE, 1);
        if (q >= 5 - k % 2) return of(SHAKE, 0);
        return of(SHAKE, 2 + k % 3 + (q == 0 ? 1 : 0));
    });

    /** Shell: rust red, spotted, ringed pale at the joints. */
    private static Paint shell(int seed, int length) {
        return small((f, x, y, z, u, v, w, h) -> {
            int a = flat(f) ? x : f == Paint.NORTH || f == Paint.SOUTH ? x : z, b = flat(f) ? z : y;
            int light = f == Paint.NORTH || f == Paint.UP ? 3 : f == Paint.SOUTH || f == Paint.DOWN ? 1 : 2;
            if (!flat(f) && length > 0 && (v < 2 || v > h - 3)) return of(PALE, light - (v == 0 || v == h - 1 ? 2 : 0));
            if (light < 2) return of(PALE, 1 + (wrap(b, 6) == 0 ? -1 : pick(a / 3, b / 5, seed) % 2));
            // It grew a ring at a time, thicker and paler in the good years; between the rings it is pitted, and here and there spotted.
            int year = Math.floorDiv(b + pick(a / 5, 1, seed) % 2, 9), q = wrap(b + pick(a / 5, 1, seed) % 2, 9), good = pick(year, seed, 171) % 4;
            boolean edge = u == 0 || u == w - 1;
            if (q == 0) return of(SHELL, 0);
            if (q == 8) return of(SHELL, light + (edge ? 0 : 2));
            int cu = Math.floorDiv(a, 5), p = wrap(a, 5);
            if (good < 2 && !edge && pick(cu, year, seed + 5) % 3 == 0 && p > 0 && p < 4 && q > 2 && q < 6 && (p == 2 || q == 4)) return of(PALE, p == 2 && q == 4 ? light + 1 : light);
            if (pick(a, b, seed + 3) % 13 == 0) return of(SHELL, light - 2);
            // Green in the wet places, where the water runs down to.
            if (q < 4 && pick(a / 2, year, seed + 7) % 7 == 0) return of(MOSS, light);
            return of(SHELL, light - (edge ? 1 : 0) + (good == 0 ? 1 : 0) - (q < 3 ? 1 : 0) + (pick(a, b / 2, seed + 9) % 5 == 0 ? 1 : 0));
        });
    }

    /** The back of the big claw has been out in the weather against a wall for so long that it is one. */
    private static final Paint CLAW = new Paint() {
        private final Paint wall = stones(71, 46), shell = shell(73, 0);

        @Override
        public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
            return close(2, f, x * 2, y * 2, z * 2, u * 2, v * 2, w * 2, h * 2);
        }

        @Override
        public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
            return (f == EAST || f == UP ? wall : shell).close(q, f, x, y, z, u, v, w, h);
        }
    };

    /** A picture a row at a time, in the big pixels, seen from any side it has room on. */
    private static Paint picture(String key, int[] colours, String... rows) {
        return (f, x, y, z, u, v, w, h) -> {
            if (v >= rows.length || w < 2 || h < 2) return w < 2 || h < 2 ? colours[0] : 0;
            int i = f == Paint.EAST || f == Paint.SOUTH ? w - 1 - u : u, c = i < rows[v].length() ? key.indexOf(rows[v].charAt(i)) : -1;
            return c < 0 ? 0 : colours[c];
        };
    }

    // ---- the body

    private final Model model = new Model("lodger", 8);
    private Model.Bone frame, back, crab, sails, vane;
    private final Model.Bone[] thigh = new Model.Bone[LEGS], shin = new Model.Bone[LEGS], tip = new Model.Bone[LEGS], stalk = new Model.Bone[2], eye = new Model.Bone[2], feeler = new Model.Bone[2], whip = new Model.Bone[2], mouth = new Model.Bone[2],
            arm = new Model.Bone[2], fore = new Model.Bone[2], palm = new Model.Bone[2], thumb = new Model.Bone[2], wash = new Model.Bone[4];
    private static final float THIGH = 39, SHIN = 25, TIP = 13, ARM = 17, FORE = 16;
    /** Where a leg comes out of it, and where its foot would like to be: front, middle, back. */
    private static final float[] HIP_Z = {-15, 2, 19}, HOME_X = {55, 61, 56}, HOME_Z = {-38, -3, 34};
    private static final float HIP_X = 17, HIP_Y = -17;

    public Lodger() {
        model.fine = 2;
        frame = model.root("frame", 0, 0, 0);
        back = frame.bone(BACK, 0, 0, 0);
        crab = frame.bone("crab", 0, -4, -30);
        hill();
        mill();
        works();
        living();
        crab();
        for (int i = 0; i < LEGS; i++) leg(i);
        model.done();
    }

    private void hill() {
        back.box(-38, -2, -24, 78, 5, 54, TURF).box(-31, -2, -31, 64, 5, 69, TURF).box(-35, -2, -28, 71, 5, 63, TURF);
        frame.box(-32, -8, -22, 65, 6, 50, EARTH).box(-26, -8, -28, 54, 6, 62, EARTH).box(-25, -14, -18, 50, 6, 44, EARTH).box(-17, -19, -13, 34, 6, 36, EARTH);
        // Roots that used to be holding on to something.
        Paint roots = small((f, x, y, z, u, v, w, h) -> flat(f) || v > pick(along(f, x, z) / 2, 3, f + 47) % (h + 6) - 4 || wrap(along(f, x, z), 2) == 1 && v > 5 || pick(along(f, x, z) / 2, 5, 49) % 3 == 0 ? 0 : of(SOIL, v % 7 == 0 ? 4 : 2 + pick(along(f, x, z), 1, 51) % 2));
        back.box(-36, -14, -23, 1, 13, 52, roots).box(37, -14, -23, 1, 13, 52, roots).box(-30, -14, 35, 62, 13, 1, roots).box(-30, -10, -29, 62, 9, 1, roots);
        int[][] rocks = {{-37, 1, -14, 7, 5, 6}, {33, 1, 30, 6, 4, 5}, {-29, 1, 31, 8, 6, 6}, {-35, 1, 22, 5, 4, 7}, {27, 1, -29, 6, 5, 6}, {-24, 1, -31, 7, 6, 5}};
        for (int i = 0; i < rocks.length; i++) back.box(rocks[i][0], rocks[i][1], rocks[i][2], rocks[i][3], rocks[i][4], rocks[i][5], i * 5 - 12, i * 31, 6 - i * 3, stones(80 + i, 40));
        double[][] grass = {{-34, -19}, {-37, 3}, {-34, 12}, {-26, 35}, {-10, 36}, {12, 36}, {24, 34}, {38, 20}, {38, 2}, {38, -14}, {31, -27}, {20, -30}, {-19, -30}, {-31, -24}, {-36, 28}};
        for (int i = 0; i < grass.length; i++) Litter.sprig(back, grass[i][0], 2.8, grass[i][1], 5 + i % 3, 4 + i % 4, i % 3 == 0 ? MOSS : GRASS, i * 7);
        Litter.flower(back, Paint.UP, -30, 3.6, -20, 0xE9E3CF);
        Litter.flower(back, Paint.UP, 34, 3.6, -22, 0xD9A53C);
        Litter.flower(back, Paint.UP, -20, 3.6, 34, 0xB9C6E0);
        // What he grows: the best-drained cabbages in the vale.
        back.box(-36, 2, 2, 12, 2, 18, small((f, x, y, z, u, v, w, h) -> of(SOIL, f == Paint.UP ? wrap(z, 6) < 2 ? 0 : 2 + pick(x, z, 53) % 2 : 1)));
        for (int i = 0; i < 6; i++) {
            if (i == 4) continue;
            double x = -33.4 + i % 2 * 5.4, z = 5 + i / 2 * 5.6;
            Paint leaf = small((f, a, y, b, u, v, w, h) -> of(MOSS, f == Paint.UP ? 3 + pick(u, v, 57) % 3 : v < 2 ? 4 : 2 - v / 4));
            back.box(x - 2, 3.4, z - 2, 4, 2, 4, 0, i * 27, 0, leaf).box(x - 1.5, 4.4, z - 1.5, 3, 2, 3, 0, i * 27 + 40, 0, leaf);
        }
        // The rope he lets down for the milk.
        Paint rope = small((f, x, y, z, u, v, w, h) -> of(CLOTH, (u + v) % 4 < 2 ? 1 : 0));
        for (int s = -1; s <= 1; s += 2) back.box(18 + s * 3 - .5, -27, 38.2, 1, 31, 1, rope);
        for (int i = 0; i < 7; i++) back.box(14.5, -25 + i * 4, 38, 7, 1, 1, wood(60 + i));
        model.mark("ropeFoot", back, 18, -HIGH, 42);
        model.mark("ropeTop", back, 18, 3, 33);
    }

    /** A tower as round as boxes make it. */
    private static void round(Model.Bone b, double y, int wide, int high, Paint p) {
        int a = wide / 2 & ~1, c = wide * 4 / 5 & ~1;
        b.box(-wide / 2.0, y, -a / 2.0, wide, high, a, p).box(-c / 2.0, y, -c / 2.0, c, high, c, p).box(-a / 2.0, y, -wide / 2.0, a, high, wide, p);
    }

    private void mill() {
        round(back, 2, 52, 14, stones(3, 26));
        round(back, 15, 54, 2, stones(5, 60));
        round(back, 17, 44, 20, boards(1, 34));
        round(back, 39, 38, 22, boards(2, 8));
        round(back, 60, 40, 2, wood(8));
        round(back, 62, 34, 18, boards(4, 0));
        // The hole in front, which is why there is a porch: he thinks it is the cellar.
        back.box(-14, 2, -27, 28, 15, 2, plain(0xFF060507));
        back.box(-17, 2, -28, 3, 16, 3, stones(9, 20)).box(14, 2, -28, 3, 16, 3, stones(10, 20)).box(-17, 17, -28.4, 34, 3, 4, wood(11));
        // Porch.
        back.box(-20, 27, -45, 40, 2, 25, -13, 0, 0, ROOF).box(-19, 25.4, -44, 38, 1, 22, -13, 0, 0, wood(12));
        for (int s = -1; s <= 1; s += 2) {
            back.box(s * 17 - 1, 3, -30.5, 2, 22, 2, wood(13 + s)).box(s * 17 - 1, 17, -39, 2, 13, 2, 52, 0, 0, wood(15 + s));
        }
        // Deck, with struts under it.
        back.box(-33, 37, -28, 59, 2, 61, DECK).box(26, 37, -28, 11, 2, 11, DECK);
        for (int i = 0; i < 4; i++) {
            double z = -22 + i * 15;
            back.box(-30, 24, z, 2, 18, 2, 0, 0, 40, wood(20 + i));
            if (i == 0) back.box(28, 24, z, 2, 18, 2, 0, 0, -40, wood(24));
        }
        for (int i = 0; i < 3; i++) back.box(-19 + i * 18, 24, 27, 2, 18, 2, 40, 0, 0, wood(26 + i));
        rail(-33, -28, -33, 33);
        rail(-33, 32, 26, 32);
        rail(-33, -28, -12, -28);
        rail(14, -28, 37, -28);
        rail(25, -17, 25, 33);
        rail(36, -28, 36, -17);
        // Stairs up its right side, half a block at a time.
        for (int i = 0; i < 9; i++) {
            back.box(26, 3 + i * 4 + 2, 23 - i * 5, 11, 2, 6, DECK);
            if (i > 0) back.box(26.5, 3 + i * 4 - 2, 26 - i * 5, 10, 4, 1, wood(30 + i));
        }
        back.box(35, 20, -23, 2, 3, 58, 38.7, 0, 0, wood(41)).box(26, 20, -23, 2, 3, 58, 38.7, 0, 0, wood(42));
        back.box(34, 3, -18, 2, 34, 2, wood(43)).box(27, 3, -18, 2, 34, 2, wood(44)).box(34, 3, 0, 2, 16, 2, wood(45));
        // Windows with somebody in.
        window(back, Paint.NORTH, 0, 47, -19, 8, 9, true);
        window(back, Paint.WEST, -19, 46, 2, 8, 9, true);
        window(back, Paint.EAST, 19, 47, 4, 7, 8, false);
        window(back, Paint.SOUTH, 0, 46, 19, 8, 9, true);
        window(back, Paint.WEST, -22, 24, -3, 7, 8, true);
        window(back, Paint.EAST, 17, 70, 0, 6, 6, true);
        window(back, Paint.WEST, -17, 69, -1, 6, 6, false);
        // The way in, round the back.
        back.box(-9, 2, 20, 18, 20, 10, boards(6, 40)).box(-11, 21, 19, 22, 2, 13, 14, 0, 0, ROOF);
        back.box(-5, 3, 29.4, 10, 16, 1, small((f, x, y, z, u, v, w, h) -> {
            if (f != Paint.SOUTH) return of(WOOD, 2);
            if (v == 0 || u == 0 || u == w - 1) return of(WOOD, 1);
            if ((v == 6 || v == 24) && u < w - 4) return of(IRON, 3);
            if (u == 15 && v > 15 && v < 19) return of(IRON, 4);
            if (v > 7 && v < 14 && u > 7 && u < 13) return v == 8 || v == 13 || u == 8 || u == 12 ? of(WOOD, 1) : glow(LAMP, 200);
            return u % 5 == 0 ? 0xFF1D2B2C : pick(u / 5, v / 6, 61) % 3 == 0 ? 0xFF35544F : 0xFF3F645C;
        }));
        back.box(-6, 2, 30, 12, 2, 4, stones(12, 20)).box(-4, 3.2, 34, 8, 1, 3, small((f, x, y, z, u, v, w, h) -> of(CREAM, 1 + (u + v) % 2)));
        // Chimney, not quite straight.
        back.box(9, 36, 15, 6, 44, 6, 0, 0, 2, stones(14, 12)).box(7.6, 79, 14, 8, 3, 8, 0, 0, 2, stones(15, 0)).box(9.4, 82, 16, 4, 3, 4, 0, 0, 2, small((f, x, y, z, u, v, w, h) -> flat(f) ? 0xFF0B0808 : 0xFF000000 | (v < 2 ? 0x6B3527 : 0x8A4A30)));
        model.mark("chimney", back, 11, 86, 18);
        model.mark("door", back, 0, 4, 34);
        model.mark("dace", back, 10, 3, 33);
        model.mark("up", back, 31, 3, 32);
        model.mark("stand", back, -20, 39, -24);
    }

    /** A railing between two corners of the deck: posts, a top bar and a lower one, and a few uprights that are still there. */
    private void rail(double x0, double z0, double x1, double z1) {
        boolean across = z0 == z1;
        double long_ = across ? x1 - x0 : z1 - z0;
        int posts = Math.max(1, (int) Math.round(long_ / 13));
        for (int i = 0; i <= posts; i++) back.box((across ? x0 + (long_ - 1) * i / posts : x0) - .5, 39, (across ? z0 : z0 + (long_ - 1) * i / posts) - .5, 2, 9, 2, wood(i + (int) x0));
        int l = (int) long_;
        back.box(x0, 47, z0, across ? l : 1, 1, across ? 1 : l, wood(50)).box(x0, 43, z0, across ? l : 1, 1, across ? 1 : l, wood(51));
    }

    /** A window in a wall that faces that way: its middle, how wide and high, and whether anybody has lit the lamp. */
    private void window(Model.Bone b, int face, double x, double y, double z, int wide, int high, boolean lit) {
        boolean side = face == Paint.WEST || face == Paint.EAST;
        int s = face == Paint.WEST || face == Paint.NORTH ? -1 : 1;
        Paint p = small((f, a, c, d, u, v, w, h) -> {
            if (f != face) return of(WOOD, f == Paint.UP ? 4 : 2);
            if (u < 2 || v < 2 || u > w - 3 || v > h - 3) return of(WOOD, u == 0 || v == 0 ? 4 : 2);
            if (u == w / 2 || v == h / 2 - 1) return of(WOOD, 1);
            if (!lit) return (u + v) % 7 == 0 ? 0xFF4C5E68 : v < h / 2 ? 0xFF1C2329 : 0xFF141A1F;
            // Somebody has hung a curtain, and there is a jar on the sill.
            if (v < 5 && u < w / 2) return 0xFF7A3A34;
            if (v > h - 6 && u > w - 6 && u < w - 3) return 0xFF3A2114;
            return glow(v < h / 2 ? 0xFFC766 : LAMP, 236 - (u + v) % 3 * 10);
        });
        b.box(side ? x + s * .4 - 1 : x - wide / 2.0, y, side ? z - wide / 2.0 : z + s * .4 - 1, side ? 2 : wide, high, side ? wide : 2, p);
        b.box(side ? x + s - 1.5 : x - wide / 2.0 - 1, y - 1, side ? z - wide / 2.0 - 1 : z + s - 1.5, side ? 3 : wide + 2, 1, side ? wide + 2 : 3, wood(55));
    }

    private void works() {
        // The cap, boarded at the ends, shakes on top.
        int[] wide = {38, 34, 28, 20, 10};
        for (int i = 0; i < wide.length; i++) back.box(-wide[i] / 2.0, 80 + i * 4, -23, wide[i], 4, 45, ROOF).box(-wide[i] / 2.0 + 1, 80 + i * 4, -22.4 - 1, wide[i] - 2, 4, 1, boards(20 + i, 0)).box(-wide[i] / 2.0 + 1, 80 + i * 4, 21.4, wide[i] - 2, 4, 1, boards(30 + i, 0));
        back.box(-1.5, 99, -25, 3, 2, 49, wood(70));
        back.box(-4, 84, -29, 8, 8, 6, wood(71)).box(-3, 85, -32, 6, 6, 4, (f, x, y, z, u, v, w, h) -> of(IRON, v == 0 ? 4 : 2 + (u & 1)));
        sails = back.bone("sails", 0, 88, -34);
        sails.box(-4, -4, -2, 8, 8, 4, wood(72)).box(-2, -2, -4, 4, 4, 3, (f, x, y, z, u, v, w, h) -> of(IRON, u == 0 || v == 0 ? 4 : 2));
        for (int i = 0; i < 4; i++) {
            Model.Bone a = sails.bone("sail" + i, 0, 0, 0).turned(0, 0, i * 90 + 8);
            boolean gone = i == 2;
            a.box(-1, 2, -1, 2, gone ? 13 : 45, 2, wood(73 + i));
            if (gone) {
                // One arm is missing. It has not said how.
                a.box(-1, 14, -1, 1, 4, 1, 0, 0, 9, plain(WOOD[5])).box(0, 14, 0, 1, 3, 1, 0, 0, -12, plain(WOOD[4])).box(0, 12, -1.2, 1, 5, 1, 6, 0, -4, plain(WOOD[5]));
                a.box(-2, 6, -1.5, 4, 2, 3, small((f, x, y, z, u, v, w, h) -> of(CLOTH, (u + v) % 4 / 2)));
                continue;
            }
            int which = i;
            a.box(-1, 11, .4, 11, 35, 1, 0, 9, 0, small((f, x, y, z, u, v, w, h) -> {
                if (w < 4 || h < 4) return of(WOOD, 2);
                int r = h - 1 - v, q = f == Paint.SOUTH ? w - 1 - u : u;
                if (f == Paint.NORTH) q = w - 1 - u;
                // How far out the canvas is set; past that there is only the frame.
                boolean cloth = r < 50 - pick(q / 3, which, 63) % 5 && !(which == 0 && r > 18 && r < 27 && q > 8 + pick(r, 1, 65) % 4) && !(which == 3 && r > 38 && q > 12 - (r - 38) / 2);
                boolean bar = r % 9 == 0 || q == w - 1 || q == w / 2 || r == h - 1 || r == 0;
                if (cloth && !(bar && f == Paint.SOUTH)) {
                    if (which == 1 && r > 22 && r < 33 && q > 5 && q < 15) return r == 23 || r == 32 || q == 6 || q == 14 ? (r + q) % 2 == 0 ? 0xFF5B2B26 : 0xFF9A4A3C : 0xFFB8604A;
                    int k = r % 9 == 1 ? 2 : r % 9 > 6 ? 4 : 3;
                    return of(CLOTH, k - (pick(q / 2, r / 5, which + 67) % 7 == 0 ? 1 : 0));
                }
                return bar ? of(WOOD, 3) : 0;
            }));
        }
        model.mark("hub", back, 0, 88, -34);
        // The weathercock is a crab. Dace thinks it came with the place.
        back.box(-.5, 100, 14, 1, 7, 1, plain(IRON[1]));
        vane = back.bone("vane", 0, 106, 14.5);
        vane.box(-.5, 0, -6, 1, 8, 13, picture("#o", new int[]{0xFF2D332F, 0xFF89A08A}, "##.......##..", "#.#.....#.#..", ".##.o.o.##...", "..#.#.#.#....", "...#####.....", "..#######....", ".#.#####.#...", "#.#.#.#.#.#.."));
        lamp(-19, 23, -44);
    }

    private void lamp(double x, double y, double z) {
        back.box(x - .5, y, z - .5, 1, 3, 1, plain(IRON[1])).box(x - 1.5, y - 1, z - 1.5, 3, 1, 3, plain(IRON[2])).box(x - 1, y - 4, z - 1, 2, 3, 2, plain(glow(0xFFD27A, 246))).box(x - 1.5, y - 5, z - 1.5, 3, 1, 3, plain(IRON[1]));
    }

    /** Everything that says somebody is at home. */
    private void living() {
        // Washing line along its left side.
        for (int i = 0; i < 2; i++) back.box(-34.6, 39, i == 0 ? -26 : 29, 2, 19, 2, wood(80 + i)).box(-35.6, 56, i == 0 ? -26 : 29, 4, 1, 2, wood(82 + i));
        back.over(-34, 55.6, -25, 1, 1, 28, -.33, 1.6, 0, 0, plain(CLOTH[1])).over(-34, 55.6, 3, 1, 1, 27, -.33, -1.6, 0, 0, plain(CLOTH[1]));
        double[] z = {-16, -3, 9, 20};
        for (int i = 0; i < 4; i++) {
            wash[i] = back.bone("wash" + i, -33.5, 55.2 - (i == 1 || i == 2 ? .6 : 0), z[i]);
            wash[i].box(-1, -.6, i == 2 ? -1 : -3, 2, 1, 1, plain(WOOD[5])).box(-1, -.6, i == 2 ? 1 : 3, 2, 1, 1, plain(WOOD[5]));
        }
        int[] linen = {0xFF8D8672, 0xFFD9D2B8, 0xFFF2EDD8, 0xFFB9B196}, red = {0xFF5B2320, 0xFF93392F, 0xFFB9503E, 0xFF742E28}, blue = {0xFF24344A, 0xFF3F5B7C, 0xFF5C7EA2, 0xFF31465F};
        wash[0].box(-.5, -10, -6, 1, 10, 12, picture("sbla", linen, ".ablllllba..", "sbbllllllbbs", "sbbllllllbbs", "ss.blllb.ss.", "ss.blllb.ss.", "...blllb....", "...blllb....", "...bllab....", "...bblbb....", "...s.s.s...."));
        wash[1].box(-.5, -13, -4, 1, 13, 8, picture("sbla", red, "sbbbbbbs", "bllllllb", "bllllllb", "blllallb", "bllbblla", "blls.lla", "bll..bla", "bll..bla", "bll..bla", "bll..bla", "bla..bla", "bbb..bbs", "bbb..bbs"));
        // One sock. It is a very large sock.
        wash[2].box(-.5, -14, -3, 1, 14, 9, picture("sblawd", new int[]{0xFF3A4A30, 0xFF66803E, 0xFF8AA552, 0xFF4B5D2E, 0xFFE9E0C4, 0xFFBDB092}, "wwwwww", "dwwwwd", "bllllb", "bllllb", "wwwwww", "dwwwwd", "bllllb", "bllllb", "wwwwww", "dwwwwwww", "bllllllll", "sblllllll", "swwwwwwww", ".dddddddd"));
        wash[3].box(-.5, -9, -3, 1, 9, 7, picture("sbla", blue, "..bbb..", ".b...b.", "bllllab", "bllllab", "blsslab", "blsslab", "bllllab", "bllllab", "sbbbbbs"));
        // Flour, a bucket, a broom against the wall, a chair where the evening is.
        Paint sack = small((f, x, y, z0, u, v, w, h) -> of(CLOTH, f == Paint.UP ? 3 : f == Paint.DOWN ? 0 : (v < 2 ? 2 : 2 + (pick(u / 2, v / 3, 85) % 3 == 0 ? -1 : 0)) + (u == 0 ? 1 : u > w - 3 ? -1 : 0)));
        back.box(12, 39, 23, 6, 7, 5, 0, 8, 0, sack).box(18, 39, 24, 6, 6, 5, 0, -14, 4, sack).box(14.6, 45, 23.6, 6, 5, 5, 0, 24, 6, sack).box(15.4, 50, 25, 2, 2, 2, 8, 30, 0, sack);
        back.box(-28, 39, -24, 5, 5, 5, small((f, x, y, z0, u, v, w, h) -> f == Paint.UP ? u < 2 || v < 2 || u > w - 3 || v > h - 3 ? of(WOOD, 4) : 0xFF24404A : v == 3 || v == 7 ? of(IRON, 3) : of(WOOD, u % 3 == 0 ? 2 : 3)));
        back.box(-22.2, 39, 14, 1, 16, 1, 0, 0, -10, plain(WOOD[4])).box(-24, 39, 12.5, 2, 4, 4, 0, 0, -10, small((f, x, y, z0, u, v, w, h) -> v > h - 3 && (u & 1) == 0 ? 0 : of(CLOTH, v < 2 ? 0 : 1 + (u & 1))));
        back.box(-27, 43, -13, 6, 1, 6, wood(90)).box(-22, 44, -13, 1, 8, 6, 0, 0, -6, wood(91));
        for (int i = 0; i < 4; i++) back.box(-27 + i % 2 * 5, 39, -13 + i / 2 * 5, 1, 4, 1, plain(WOOD[2]));
        back.box(-26, 44, -11, 3, 2, 3, small((f, x, y, z0, u, v, w, h) -> 0xFF000000 | (f == Paint.UP ? 0x8E4138 : v == h - 1 ? 0x4C221F : 0x742E28)));
        // A letterbox. Something has been put in it every week for a year.
        back.box(29, 3, 33, 1, 9, 1, plain(WOOD[2])).box(27, 11, 31.5, 5, 4, 4, small((f, x, y, z0, u, v, w, h) -> f == Paint.UP ? of(IRON, 3) : f == Paint.SOUTH && v == 2 && u > 1 && u < w - 2 ? 0xFF0A0A0C : of(IRON, 2))).box(28, 13.4, 35, 3, 1, 2, 24, 0, 0, plain(CLOTH[4])).box(28.6, 13, 35.4, 2, 1, 3, 12, 14, 0, plain(CLOTH[2]));
        Litter.nest(back, 14, 62.6, -13, 7, 2);
        // It was under the sea once, and does not say much about that either.
        int[][] shells = {{-18, 7, -26}, {-22, 10, -21}, {20, 6, -24}, {-26, 8, -6}, {-26, 6, 7}, {-21, 9, 21}, {15, 9, 25}, {22, 12, -21}, {-11, 21, -22}, {11, 22, -22}};
        for (int i = 0; i < shells.length; i++) barnacle(back, shells[i][0], shells[i][1], shells[i][2], 3 + i % 3);
        Litter.fungus(back, Paint.WEST, -22, 26, 6, 5);
        Litter.fungus(back, Paint.SOUTH, -16, 17, 24, 4);
        Litter.sword(back, v(-26, 7, 1), v(-1, .3, .2), 7, 0x7A2430);
    }

    private static void barnacle(Model.Bone b, double x, double y, double z, int wide) {
        double r = wide / 2.0;
        b.box(x - r, y - r, z - r, wide, wide, wide, wide * 9, wide * 17, 8, small((f, a, c, d, u, v, w, h) -> Math.abs(u - w / 2) < 2 && Math.abs(v - h / 2) < 2 ? 0xFF120E10 : of(PALE, u == 0 || v == 0 ? 4 : (u + v) % 3 == 0 ? 2 : 3)));
    }

    private void crab() {
        crab.box(-15, -12, -13, 30, 15, 26, shell(101, 0)).box(-12, -9, -18, 24, 11, 6, shell(102, 0)).box(-13, 2, -14, 26, 3, 20, shell(103, 0)).box(-3, 1, -20, 6, 3, 8, shell(104, 0));
        for (int s = -1; s <= 1; s += 2) {
            crab.box(s * 13 - 2, 1, -14, 4, 4, 7, -8, s * -12, 0, shell(105, 0)).box(s * 8 - 1.5, 3, -17, 3, 3, 4, -20, 0, 0, plain(PALE[3]));
            barnacle(crab, s * 10, 4, -2 - s * 4, 4);
        }
        barnacle(crab, 4, 4.6, -7, 3);
        crab.box(-9, 4.4, -10, 9, 1, 8, small((f, x, y, z, u, v, w, h) -> { int m = moss(x, z, 107, 80); return m; }));
        // Its face is mostly mouth, and the mouth is mostly small legs.
        crab.box(-7, -9, -18.6, 14, 8, 2, small((f, x, y, z, u, v, w, h) -> f == Paint.NORTH ? v < 2 ? of(SHELL, 1) : of(SHELL, 0) : 0xFF120709));
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? -1 : 1;
            Paint hair = small((f, x, y, z, u, v, w, h) -> of(PALE, v < 3 ? 1 : 2 + (u + v) % 2));
            mouth[i] = crab.side(s, "mouth", 3.4, -2, -19);
            mouth[i].box(-1.5, -9, -1.5, 3, 9, 3, hair).box(-3.5, -10, -2, 3, 3, 3, 0, 0, 24, hair);
            stalk[i] = crab.side(s, "stalk", 6, 2, -14);
            stalk[i].box(-1.5, 0, -1.5, 3, 9, 3, shell(110, 0));
            eye[i] = stalk[i].bone("eye", 0, 9, 0);
            eye[i].over(-1.5, 0, -1.5, 3, 7, 3, -.15, shell(111, 0));
            eye[i].box(-2, 6, -2, 4, 2, 4, plain(PALE[4])).box(-2.5, 7.4, -2.5, 5, 6, 5, small((f, x, y, z, u, v, w, h) -> {
                if (v < 3 && f != Paint.DOWN && !flat(f) && u > 1 && u < 5) return glow(0xFFF3D8, 200);
                boolean rim = v > h - 3 && !flat(f);
                return rim ? 0xFF6B4A1E : f == Paint.UP ? 0xFF2B2430 : (u + v) % 5 == 0 ? 0xFF1B141C : 0xFF0B080D;
            }));
            feeler[i] = crab.side(s, "feeler", 9.5, 0, -16);
            feeler[i].box(-1, 0, -1, 2, 14, 2, shell(112, 0));
            whip[i] = feeler[i].bone("whip", 0, 13.6, 0);
            whip[i].over(-.5, 0, -.5, 1, 24, 1, -.18, small((f, x, y, z, u, v, w, h) -> of(SHELL, v % 5 < 2 ? 2 : 4)));
            claw(i, s);
        }
        model.mark("eyes", crab, 0, 14, -14);
    }

    private void claw(int i, int s) {
        boolean big = i == 1;
        arm[i] = crab.side(s, "arm", 13, -4, -10);
        int t = big ? 9 : 6;
        arm[i].box(-t / 2.0, -ARM, -t / 2.0, t, (int) ARM + 2, t, shell(120 + i, 1));
        fore[i] = crab.side(s, "fore", 13, -4, -26);
        t = big ? 11 : 7;
        fore[i].box(-t / 2.0, -FORE, -t / 2.0, t, (int) FORE + 3, t, shell(122 + i, 1));
        for (int j = 0; j < (big ? 3 : 2); j++) spike(fore[i], j % 2 * 4 - 2, -4 - j * 4.5, -t / 2.0, big ? 3 : 2);
        palm[i] = crab.side(s, "palm", 13, -4, -40);
        if (big) {
            palm[i].box(-6, -8, -22, 13, 16, 24, CLAW).box(-5, -9, -19, 11, 18, 17, CLAW).box(-4, -8, -34, 9, 7, 13, CLAW).box(-3, -6, -40, 6, 4, 7, CLAW);
            for (int k = 0; k < 4; k++) palm[i].box(-1, -2, -38 + k * 4.4, 3, 2 + k % 2, 3, 0, 45, 0, plain(PALE[3 + k % 2]));
            thumb[i] = palm[i].bone("thumb", 0, 4, -21);
            thumb[i].box(-4, -4, -13, 9, 8, 15, CLAW).box(-3, -3, -19, 6, 5, 7, CLAW);
            for (int k = 0; k < 3; k++) thumb[i].box(-1, -5, -16 + k * 4.4, 3, 2, 3, 0, 45, 0, plain(PALE[3 + k % 2]));
            barnacle(palm[i], 7, 3, -8, 5);
            barnacle(palm[i], 6.6, -4, -14, 4);
            barnacle(palm[i], 7, 5, -15, 3);
            Litter.sprig(palm[i], 2, 8.6, -9, 7, 4, MOSS, 5);
            Litter.sprig(palm[i], 1, 8.6, -3, 6, 5, GRASS, 9);
        } else {
            palm[i].box(-4, -5, -13, 8, 10, 15, shell(126, 0)).box(-3, -5, -21, 5, 4, 9, shell(127, 0)).box(-2, -4, -25, 3, 3, 5, plain(PALE[4]));
            thumb[i] = palm[i].bone("thumb", 0, 2, -12);
            thumb[i].box(-3, -2, -9, 5, 5, 11, shell(128, 0)).box(-2, -2, -13, 3, 3, 5, plain(PALE[4]));
        }
    }

    /** A thorn on its shell, pointing out of the front of a bone and down it: thick, then thin, then sharp. */
    private static void spike(Model.Bone b, double x, double y, double z, int thick) {
        double[] way = v(0, -.4, -1), at = stick(b, v(x, y, z + 1), way, 3, thick, plain(SHELL[4]));
        at = stick(b, at, way, 2, thick - 1, plain(PALE[3]));
        if (thick > 2) stick(b, at, way, 2, 1, plain(PALE[4]));
    }

    private void leg(int i) {
        int row = i % 3, s = i < 3 ? -1 : 1;
        // Hung from the frame, but each is put where it has to be: only its shape is given here, running down from its joint with its top to the front.
        thigh[i] = frame.side(s, "thigh" + row, HIP_X, HIP_Y, HIP_Z[row]);
        int l = (int) THIGH;
        thigh[i].box(-5, -l, -4, 10, l, 9, shell(130 + i, 1)).box(-4, -l + 3, -6, 8, l - 8, 3, shell(136 + i, 0)).box(-4, -l - 3, -4, 8, 6, 8, plain(PALE[1]));
        for (int k = 0; k < 4; k++) spike(thigh[i], (k % 2) * 3 - 1.5, -l + 6 + k * 7, -6, 3);
        barnacle(thigh[i], 3, -l + 13 + row * 3, -6, 4);
        barnacle(thigh[i], -3, -l + 20 - row * 2, -5.6, 5);
        Litter.fungus(thigh[i], Paint.NORTH, 1, -12, -6.4, 4);
        thigh[i].box(-4.5, -26 - row * 2, -6.6, 9, 13, 1, small((f, x, y, z, u, v, w, h) -> moss(x, y, 140 + i, 66)));
        thigh[i].box(-3 + row, -20, 3, 3, 1, 1, plain(PALE[1]));
        Paint weed = small((f, x, y, z, u, v, w, h) -> flat(f) || v > 4 + pick(along(f, x, z) / 2, i, 145) % h ? 0 : of(MOSS, 1 + pick(along(f, x, z), v / 3, 147) % 3));
        thigh[i].box(-4, -24, 3, 1, 9, 9, 0, 0, 0, weed);
        shin[i] = frame.side(s, "shin" + row, HIP_X + 38, HIP_Y, HIP_Z[row]);
        l = (int) SHIN;
        shin[i].box(-4, -l, -4, 8, l + 2, 8, shell(150 + i, 1)).box(-3, -l + 3, -5.4, 6, l - 5, 2, shell(156 + i, 0)).box(-3, -l - 2, -3, 6, 4, 6, plain(PALE[1]));
        for (int k = 0; k < 3; k++) spike(shin[i], 1 - (k % 2) * 2, -l + 6 + k * 7, -5, 2);
        barnacle(shin[i], 3.4, -9 - row * 2, -2, 4);
        Paint fringe = small((f, x, y, z, u, v, w, h) -> flat(f) || (along(f, x, z) & 1) == 0 || v > h - 1 - pick(along(f, x, z), i, 149) % 6 ? 0 : of(PALE, 1 + v / 4 % 2));
        shin[i].box(-4.6, -l, -4, 1, 9, 8, fringe).box(3.6, -l, -4, 1, 9, 8, fringe);
        tip[i] = frame.side(s, "tip" + row, HIP_X + 40, HIP_Y - 20, HIP_Z[row]);
        tip[i].box(-3, -7, -3, 6, 8, 6, shell(160 + i, 0)).box(-2, -11, -2, 4, 5, 4, plain(PALE[2])).box(-1, -(int) TIP - 3, -1, 2, 6, 2, plain(0xFF1C1316));
    }

    // ---- where one can stand, in blocks on the bone BACK: right, up, ahead

    /** x0 z0 x1 z1 y. */
    public static final float[] FLOORS = floors();
    /** x0 y0 z0 x1 y1 z1. */
    public static final float[] WALLS = walls();

    private static float[] floors() {
        double[][] f = {{-38, -30, 40, 24, 3}, {-31, -38, 33, 31, 3}, {-35, -35, 36, 28, 3}, {-6, -34, 6, -30, 4}, {-33, -33, 26, 28, 39}, {26, 17, 37, 28, 39}, {-19, -22, 19, 23, 84}, {-17, -22, 17, 23, 88}, {-14, -22, 14, 23, 92}, {-10, -22, 10, 23, 96}, {-5, -22, 5, 23, 101}};
        float[] out = new float[(f.length + 9) * 5];
        int n = 0;
        for (double[] a : f) for (double b : a) out[n++] = (float) b / 8;
        for (int i = 0; i < 9; i++) for (double b : new double[]{26, i * 5 - 29, 37, i * 5 - 23, 7 + i * 4}) out[n++] = (float) b / 8;
        return out;
    }

    private static float[] walls() {
        double[][] w = {{-26, 3, -14, 26, 17, 14}, {-21, 3, -21, 21, 17, 21}, {-14, 3, -26, 14, 17, 26}, {-22, 17, -11, 22, 37, 11}, {-18, 17, -18, 18, 37, 18}, {-11, 17, -22, 11, 37, 22}, {-19, 39, -10, 19, 62, 10}, {-15, 39, -15, 15, 62, 15},
                {-10, 39, -19, 10, 62, 19}, {-17, 62, -17, 17, 80, 17}, {-9, 3, -30, 9, 22, -20}, {8, 39, -22, 16, 80, -14},
                // the rails
                {-34, 39, -33, -32, 48, 28}, {-33, 39, -33, 26, 48, -31}, {-33, 39, 27, -12, 48, 29}, {14, 39, 27, 37, 48, 29}, {25, 39, -33, 27, 48, 17}, {35, 39, 17, 37, 48, 28},
                // sacks, chair, bucket
                {12, 39, -29, 24, 46, -23}, {-27, 39, 7, -21, 44, 13}, {-28, 39, 19, -23, 44, 24}};
        float[] out = new float[w.length * 6];
        int n = 0;
        for (double[] a : w) for (double b : a) out[n++] = (float) b / 8;
        return out;
    }

    // ---- how it moves

    /** What one of them remembers. Lengths in pixels, in the space of the model. */
    private static final class Own {
        float time, walked, fold, gait, spin = .4f, turn, dip, dipping, pitch, pitching, roll, rolling, high, slope, lean, still;
        boolean fresh = true;
        final float[] x = new float[LEGS], y = new float[LEGS], z = new float[LEGS], fromX = new float[LEGS], fromY = new float[LEGS], fromZ = new float[LEGS], step = new float[LEGS], quick = new float[LEGS], phase = new float[LEGS];
        final float[] m = new float[16], a = new float[3], b = new float[3], c = new float[3];
    }

    @Override
    public Model model() {
        return model;
    }

    @Override
    public Act[] acts() {
        return ACTS;
    }

    @Override
    public Size size() {
        return SIZE;
    }

    /** How far between two moments of the fold this is, eased at both ends. */
    private static float when(float s, float from, float to) {
        float u = Math.max(0, Math.min(1, (s - from) / (to - from)));
        return u * u * (3 - 2 * u);
    }

    private static float under(Motion m, float x, float z) {
        return m.ground == null ? 0 : Math.max(-20, Math.min(20, m.ground.height(x / 8, -z / 8) * 8));
    }

    private void tell(Motion m, String what, float x, float y, float z, float strength) {
        if (m.felt.size() < 40) m.felt.add(new Motion.Felt(what, x / 8, y / 8, -z / 8, strength));
    }

    @Override
    public void pose(Pose p, Motion m) {
        Own k = m.kept instanceof Own ? (Own) m.kept : null;
        if (k == null) m.kept = k = new Own();
        float dt = k.fresh ? 0 : Math.max(0, Math.min(.1f, m.time - k.time)), s = Math.max(0, Math.min(1, m.extra));
        k.time = m.time;
        if (k.fresh) k.turn = m.seed * .7f;
        p.clear();
        // Itself into its house, down with the house, the legs into the ground, and the door shut.
        float hidden = when(s, .06f, .4f), down = when(s, .2f, .56f), shut = when(s, .64f, .95f);
        if (!k.fresh && k.fold < .54f && s >= .54f) {
            tell(m, "settle", 0, 0, 0, 2.5f);
            k.dipping -= 26;
        }
        k.fold = s;
        float listen = m.act == LISTEN ? when(m.actTime, 0, .6f) * (1 - when(m.actTime, 3.3f, 4)) : m.was == LISTEN ? m.wasLeft * .2f : 0, peep = m.act == PEEP ? when(m.actTime, .2f, 1.1f) * (1 - when(m.actTime, 2, 2.6f)) : 0;
        walk(k, m, dt, s, listen);
        // Everything heavy comes to rest a little after it should.
        k.dip = spring(k, k.dip, k.dipping, dt, 30, 4.4f);
        k.dipping = k.still;
        k.pitch = spring(k, k.pitch, k.pitching, dt, 16, 2.6f);
        k.pitching = k.still;
        k.roll = spring(k, k.roll, k.rolling, dt, 16, 2.6f);
        k.rolling = k.still;
        float breath = (float) Math.sin(m.time * .9f) * (1 - s), up = HIGH * (1 - down);
        int f = frame.index * 9, b = back.index * 9, c = crab.index * 9;
        p.set[f + 4] = up + k.high * (1 - down) + k.dip * (.25f + .75f * (1 - down)) + breath * .5f;
        p.set[f] = k.slope * (1 - down) + k.pitch * .5f;
        p.set[f + 2] = k.lean * (1 - down) + k.roll * .5f;
        // The house rocks on its back, a little more than it and a little later.
        p.set[b] = k.pitch * .8f;
        p.set[b + 2] = k.roll * .8f;
        p.set[c + 5] = hidden * 25 - peep * 9;
        p.set[c + 4] = breath * .5f - hidden * 1.5f;
        // Wind: always from the same side, never quite the same.
        float gust = .75f + .35f * (float) Math.sin(m.time * .31f + 1) + .2f * (float) Math.sin(m.time * .83f);
        k.turn += dt * .85f * gust * (1 - .8f * listen);
        if (k.turn > 6.2831853f) k.turn -= 6.2831853f;
        p.set[sails.index * 9 + 2] = k.turn;
        p.set[vane.index * 9 + 1] = .5f + .35f * (float) Math.sin(m.time * .4f) + .1f * (float) Math.sin(m.time * 2.1f);
        for (int i = 0; i < 4; i++) {
            float w = m.time * 1.9f + i * 1.3f;
            p.set[wash[i].index * 9 + 2] = -.16f * gust - .11f * gust * (float) Math.sin(w) - .04f * (float) Math.sin(w * 2.3f) - k.roll * 2;
            p.set[wash[i].index * 9 + 1] = .1f * (float) Math.sin(w * .7f + 2);
        }
        face(p, m, s, hidden, listen, peep);
        p.settle();
        claws(p, k, m, hidden, shut, listen, peep);
        legs(p, k, m, s);
        p.settle();
        k.fresh = false;
    }

    /** One step of something heavy on something soft that wants to go back to nothing. Leaves its speed in {@link Own#still}. */
    private static float spring(Own k, float at, float speed, float dt, float stiff, float drag) {
        for (int i = 0; i < 4; i++) {
            speed += (-at * stiff - speed * drag) * dt / 4;
            at += speed * dt / 4;
        }
        k.still = speed;
        return at;
    }

    /** Decides where each foot stands. One that is down stays where it is while the house goes over it. */
    private void walk(Own k, Motion m, float dt, float s, float listen) {
        float gone = m.walked - k.walked, v = (float) Math.sqrt(m.forward * m.forward + m.left * m.left);
        k.walked = m.walked;
        if (k.fresh || gone < 0 || gone > 6) gone = 0;
        float vx = v < .02f ? 0 : -m.left / v, vz = v < .02f ? -1 : -m.forward / v, turned = (float) Math.toRadians(m.turning) * dt, ct = (float) Math.cos(turned), st = (float) Math.sin(turned), dx = vx * gone * 8, dz = vz * gone * 8;
        float cycle = 30, air = .3f, along = gone * 8 + Math.abs(turned) * 58, speed = dt > 0 ? along / dt : 0;
        k.gait += along / cycle;
        k.gait -= (float) Math.floor(k.gait);
        int busy = 0;
        for (int i = 0; i < LEGS; i++) if (k.step[i] >= 0) busy++;
        float mean = 0, front = 0, side = 0;
        for (int i = 0; i < LEGS; i++) {
            int row = i % 3, w = i < 3 ? -1 : 1;
            float hx = HOME_X[row] * w, hz = HOME_Z[row];
            if (k.fresh) {
                k.x[i] = hx;
                k.z[i] = hz;
                k.y[i] = under(m, hx, hz);
                k.step[i] = -1;
            }
            float x = k.x[i] - dx, z = k.z[i] - dz;
            k.x[i] = x * ct + z * st;
            k.z[i] = z * ct - x * st;
            x = k.fromX[i] - dx;
            z = k.fromZ[i] - dz;
            k.fromX[i] = x * ct + z * st;
            k.fromZ[i] = z * ct - x * st;
            // From the back to the front down one side, and the other side half a round later: never two neighbours at once.
            float at = k.gait + (2 - row) / 3f + (w < 0 ? .5f : 0);
            at -= (float) Math.floor(at);
            boolean due = at < k.phase[i] - .5f && along > 0;
            k.phase[i] = at;
            float off = (float) Math.hypot(k.x[i] - hx, k.z[i] - hz);
            if (k.step[i] < 0 && s < .02f && (due || speed < 1 && busy == 0 && off > 7)) {
                k.step[i] = 0;
                k.fromX[i] = k.x[i];
                k.fromY[i] = k.y[i];
                k.fromZ[i] = k.z[i];
                busy++;
            }
            if (k.step[i] >= 0) {
                k.quick[i] = Math.max(.75f, speed * air / cycle > 0 ? Math.min(2.4f, speed / (cycle * air)) : 0);
                k.step[i] += dt * k.quick[i];
                float u = Math.min(1, k.step[i]), far = Math.min(1, speed / 6) * cycle * (1 - air) / 2, spin = m.turning * dt == 0 ? 0 : Math.signum(turned) * Math.min(1, Math.abs(turned) * 58 / Math.max(.001f, along)) * far / 58;
                float walkShare = Math.min(1, gone * 8 / Math.max(.001f, along));
                float tx = hx + vx * far * walkShare, tz = hz + vz * far * walkShare, cs = (float) Math.cos(-spin), sn = (float) Math.sin(-spin), rx = tx * cs + tz * sn, rz = tz * cs - tx * sn, ry = under(m, rx, rz);
                // Up, over, feel for the ground, and then the weight.
                float over = when(u, .12f, .78f), lift = u < .45f ? when(u, 0, .45f) : 1 - .8f * when(u, .45f, .78f) - .2f * when(u, .84f, 1);
                if (u < .78f) {
                    k.x[i] = k.fromX[i] + (rx - k.fromX[i]) * over;
                    k.z[i] = k.fromZ[i] + (rz - k.fromZ[i]) * over;
                } else ry = under(m, k.x[i], k.z[i]);
                k.y[i] = k.fromY[i] + (ry - k.fromY[i]) * over + lift * 15;
                if (k.step[i] >= 1) {
                    k.step[i] = -1;
                    k.y[i] = ry;
                    tell(m, "step", k.x[i], ry, k.z[i], 1.6f);
                    k.dipping -= 9;
                    k.rolling += w * -.05f;
                    k.pitching += (row - 1) * .035f;
                    busy--;
                }
            }
            float stand = k.step[i] >= 0 ? k.fromY[i] : k.y[i];
            mean += stand / LEGS;
            front += (row - 1) * stand / 4;
            side += w * stand / LEGS;
        }
        // It keeps the house level as well as it can. That is not very well.
        float ease = k.fresh ? 1 : 1 - (float) Math.exp(-dt * 2.2f);
        k.high += (mean - k.high) * ease;
        k.slope += (Math.max(-.16f, Math.min(.16f, -front / 36 * .6f)) - k.slope) * ease;
        k.lean += (Math.max(-.16f, Math.min(.16f, side / 58 * .6f)) - k.lean) * ease;
    }

    private void face(Pose p, Motion m, float s, float hidden, float listen, float peep) {
        float t = m.time;
        for (int i = 0; i < 2; i++) {
            int w = i == 0 ? -1 : 1, a = stalk[i].index * 9, b = eye[i].index * 9, c = feeler[i].index * 9, d = whip[i].index * 9;
            // Each looks where it likes, and both at whatever moves.
            float own = Beast.glance(t, m.seed + i * 31, 2.3f + i * .7f), dart = Beast.glance(t, m.seed + 77 + i * 13, 3.1f), lazy = (1 - listen) * (1 - m.alert);
            float yaw = (float) Math.toRadians(Math.max(-70, Math.min(70, m.lookYaw))) * (.3f + .7f * Math.max(m.alert, listen)), blink = Beast.glance(t, m.seed + i * 5, 4.6f) > .82f ? 1 : 0;
            float out = Math.max(1 - hidden, i == 0 ? peep * 1.15f : 0);
            p.set[a] = -.18f + .16f * dart * lazy + listen * .16f + (1 - out) * 1.5f - (float) Math.toRadians(m.lookPitch) * -.2f;
            p.set[a + 1] = -yaw * .5f;
            p.set[a + 2] = -w * (.22f + .12f * own * lazy) * (1 - .7f * listen);
            p.set[a + 4] = -5 * (1 - out) + listen * 2 + (i == 0 ? peep * 4 : 0) - blink * 2.5f * lazy;
            p.set[b] = .1f + .22f * own * lazy - listen * .1f;
            p.set[b + 1] = -yaw * .5f;
            p.set[b + 2] = -w * .1f + .15f * dart * lazy;
            float wave = (float) Math.sin(t * 1.3f + i * 2.1f), slow = (float) Math.sin(t * .47f + i);
            p.set[c] = -.75f - .2f * slow + listen * .35f + hidden * 1.9f;
            p.set[c + 2] = -w * (.5f + .15f * wave);
            p.set[d] = -.5f - .25f * wave * (1 - .8f * listen) + listen * .35f;
            p.set[d + 2] = -w * (.2f + .2f * slow);
            float chew = (float) Math.sin(t * 5.2f + i * 1.6f) * (Math.sin(t * .35f) > 0 ? 1 : .25f) * (1 - listen);
            p.set[mouth[i].index * 9] = -.12f + .16f * chew;
            p.set[mouth[i].index * 9 + 2] = w * .16f * chew;
        }
    }

    /** Two bones from a joint to a place, bending towards the hint; the place is brought nearer if it cannot be reached. Both are in the space of the model. */
    private static void bend(Pose p, Own k, Model.Bone one, Model.Bone two, float l1, float l2, float[] from, float[] to, float hx, float hy, float hz) {
        float dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2], d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-4f, reach = Math.max(Math.abs(l1 - l2) + .5f, Math.min(l1 + l2 - .2f, d));
        dx /= d;
        dy /= d;
        dz /= d;
        to[0] = from[0] + dx * reach;
        to[1] = from[1] + dy * reach;
        to[2] = from[2] + dz * reach;
        float on = (l1 * l1 - l2 * l2 + reach * reach) / (2 * reach), off = (float) Math.sqrt(Math.max(0, l1 * l1 - on * on)), q = hx * dx + hy * dy + hz * dz;
        hx -= q * dx;
        hy -= q * dy;
        hz -= q * dz;
        float l = (float) Math.sqrt(hx * hx + hy * hy + hz * hz) + 1e-5f;
        float kx = from[0] + dx * on + hx / l * off, ky = from[1] + dy * on + hy / l * off, kz = from[2] + dz * on + hz / l * off;
        Joint.aim(p, one, Joint.DOWN, from[0], from[1], from[2], (kx - from[0]) / l1, (ky - from[1]) / l1, (kz - from[2]) / l1, hx, hy, hz, k.m);
        Joint.aim(p, two, Joint.DOWN, kx, ky, kz, (to[0] - kx) / l2, (to[1] - ky) / l2, (to[2] - kz) / l2, hx, hy, hz, k.m);
    }

    private void claws(Pose p, Own k, Motion m, float hidden, float shut, float listen, float peep) {
        float[] body = p.at[crab.index], house = p.at[back.index];
        float t = m.time, slow = (float) Math.sin(t * .6f), go = (float) Math.sin(k.gait * 12.566f);
        for (int i = 0; i < 2; i++) {
            boolean big = i == 1;
            int w = big ? 1 : -1;
            // From where the big one hangs when it is indoors it can reach round and pull the door to.
            M4.point(body, big ? 13 - 6 * hidden : -13, big ? -4 + 13 * hidden : -4, big ? -10 + 9 * peep : -10, k.a);
            // Held in front of it, where it can be thought about.
            float x = big ? 25 : -21, y = big ? -14 + slow * 1.2f + go * 1.3f : -16 - slow * 1.5f + go * 1.6f + listen * 9, z = big ? -62 : -60 - listen * 3, nx = big ? -.62f : .55f, ny = big ? -.22f : -.42f + listen * .5f, nz = -.75f;
            // Shut, the big one lies across the hole with its weathered side out, and the small one is indoors.
            float sx = big ? 10 : -9, sy = big ? 10 : -12, sz = big ? -29.5f : -18, u = big ? shut : hidden, arc = (float) Math.sin(u * Math.PI);
            x += (sx - x) * u;
            // To look out it lets the door down a hand's breadth.
            y += (sy - y) * u - (big ? peep * 8 : 0) + arc * (big ? 7 : 0);
            z += (sz - z) * u - arc * (big ? 6 : 0) - (big ? peep * 1.5f : 0);
            nx += ((big ? -1 : .6f) - nx) * u;
            ny += ((big ? -.02f - peep * .06f : -.3f) - ny) * u;
            nz += ((big ? 0 : -.7f) - nz) * u;
            M4.point(house, x, y, z, k.b);
            // Never into the ground, unless it is indoors.
            float room = (under(m, k.b[0], k.b[2]) + (big ? 9.5f : 6) - k.b[1]) * (1 - (big ? u : hidden));
            if (room > 0) {
                k.b[1] += room;
                ny *= Math.max(0, 1 - room / 8);
            }
            float ux = house[4], uy = house[5], uz = house[6], qx = house[0] * nx + house[4] * ny + house[8] * nz, qy = house[1] * nx + house[5] * ny + house[9] * nz, qz = house[2] * nx + house[6] * ny + house[10] * nz, l = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
            bend(p, k, arm[i], fore[i], ARM, FORE, k.a, k.b, w * (.8f - 1.6f * u), .7f - .9f * u, .1f + 1.3f * u);
            Joint.aim(p, palm[i], Joint.AHEAD, k.b[0], k.b[1], k.b[2], qx / l, qy / l, qz / l, ux, uy, uz, k.m);
            float snap = Beast.glance(t, m.seed + 50 + i, 3.7f);
            p.set[thumb[i].index * 9] = (.16f + .16f * snap * (1 - listen) + listen * .2f) * (1 - u);
        }
    }

    private void legs(Pose p, Own k, Motion m, float s) {
        float[] body = p.at[frame.index];
        for (int i = 0; i < LEGS; i++) {
            int row = i % 3, w = i < 3 ? -1 : 1;
            // One after another they go into the ground beside it, and it closes over them.
            float dig = when(s, .46f + row * .05f + (w < 0 ? .06f : 0), .74f + row * .05f + (w < 0 ? .06f : 0)), in = 1 - dig * .42f;
            float x = k.x[i] * in, z = k.z[i] + (HIP_Z[row] - k.z[i]) * dig, y = k.y[i] - dig * 44;
            // The last joint stands nearly straight, leaning in a little at the bottom when the foot is far out.
            float ox = x - w * 20, oz = z - HIP_Z[row], l = (float) Math.sqrt(ox * ox + oz * oz) + .01f, lean = .3f + .2f * dig, n = (float) Math.sqrt(1 + lean * lean);
            float tx = ox / l * lean / n, ty = -1 / n, tz = oz / l * lean / n;
            M4.point(body, HIP_X * w, HIP_Y - dig * 38, HIP_Z[row], k.a);
            k.b[0] = x - tx * TIP;
            k.b[1] = y - ty * TIP;
            k.b[2] = z - tz * TIP;
            bend(p, k, thigh[i], shin[i], THIGH, SHIN, k.a, k.b, ox / l * .2f, 1, oz / l * .2f);
            Joint.aim(p, tip[i], Joint.DOWN, k.b[0], k.b[1], k.b[2], tx, ty, tz, ox / l, .3f, oz / l, k.m);
        }
    }
}
