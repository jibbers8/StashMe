package com.hoard.engine.arms;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import static com.hoard.engine.arms.Arsenal.*;
import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Paint.*;

/** The weapons with names. Each should be known by its outline alone, black on white. */
final class More {
    private static final int[] WAX = ramp(0xE9DDB4, .8), PALE_STEEL = ramp(0xB9C9D6, 1.2), MOSS = ramp(0x5E7238), GRANITE = ramp(0x77787C, .9), ICE = ramp(0x8CC8E8, 1.1), YEW = ramp(0x9A6236), HORN = ramp(0x3E3230),
            BONE = ramp(0xCDBF9C), VINE = ramp(0x4A6A34), ROSE = ramp(0xA02C44), EBONY = ramp(0x2C2A36), CANVAS = ramp(0xC8B68E), HAZEL = ramp(0x86613C), VIOLET = ramp(0x4B3A6E), BLUE = ramp(0x3F6C94);

    private More() {
    }

    /**
     * A blade from the tip down, one number for the width of each row: bright edges, a groove, wear. All widths odd, or all even. Its first
     * row is at y + how many there are.
     */
    static void blade(Model.Bone g, double y, int thick, int[] tones, int groove, int... wide) {
        int most = 0;
        for (int w : wide) most = Math.max(most, w);
        String[] rows = new String[wide.length];
        for (int j = 0; j < wide.length; j++) {
            int w = wide[j];
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < (most - w) / 2; i++) b.append(' ');
            for (int i = 0; i < w; i++) {
                int from = Math.min(i, w - 1 - i), k = i == 0 ? 6 : i == w - 1 ? 5 : i < w / 2 ? 4 : 3;
                if (w > 3 && from >= w / 2 - (groove > 1 && w > 5 ? 2 : 1) && j > 3 + wide.length / 5) k = groove == 0 ? k : i < w / 2 ? 2 : 3;
                // A nick here and there along the edge, and nowhere else.
                if (i == 0 && Coat.pick(j, 3, w, 9) == 0) k = 4;
                b.append(w == 1 ? '6' : (char) ('0' + k));
            }
            rows[j] = b.toString();
        }
        g.front(-most / 2.0, y, -thick / 2.0, thick, Coat.flat(tones), rows);
        // What is two wide at the end still comes to a point.
        if (wide[0] == 2) g.box(-.5, y + wide.length, -.5, 1, 1, 1, Coat.flat(tones).shade(2));
    }

    private static Paint blade2(int[] t) {
        return Coat.flat(t).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> t[u == 0 ? 6 : 3]);
    }

    private static int[] same(int w, int n, int... tip) {
        int[] r = new int[n + tip.length];
        System.arraycopy(tip, 0, r, 0, tip.length);
        for (int i = tip.length; i < r.length; i++) r[i] = w;
        return r;
    }

    private static Coat wrap(int[] tones) {
        return Coat.leather(tones).on(Coat.ROUND, 0, 0, "5.", ".5", "..", "5.", ".5", "..", "5.", ".5", "..", "5.", ".5", "..", "5.", ".5");
    }

    /** Something to hold: wrapped, with a cap at the end of it. */
    private static void hilt(Model.Bone g, int from, int to, int[] hide, Coat cap) {
        g.box(-1, from, -1, 2, to - from, 2, wrap(hide)).box(-1.5, from - 2, -1.5, 3, 2, 3, cap).box(-.5, from - 3, -.5, 1, 1, 1, cap);
    }

    /** A bar across, a little thicker in the middle and at its ends. */
    private static void cross(Model.Bone g, double y, int wide, Coat of) {
        g.box(-wide / 2.0, y, -.5, wide, 1, 1, of).box(-1.5, y - .5, -1.5, 3, 2, 3, of).box(-wide / 2.0 - 1, y - .5, -1, 2, 2, 2, of).box(wide / 2.0 - 1, y - .5, -1, 2, 2, 2, of);
    }

    private static String[] mirror(String... rows) {
        String[] r = new String[rows.length];
        for (int i = 0; i < r.length; i++) r[i] = new StringBuilder(rows[i]).reverse().toString();
        return r;
    }

    private static void ends(Model m, Model.Bone g, double heel, double tip) {
        m.mark("heel", g, 0, heel, 0).mark("tip", g, 0, tip, 0);
    }

    static boolean make(Model m, Model.Bone g, String id) {
        switch (id) {
            // ---- swords
            case "candlewright": {
                // A narrow sword with a gutter down the middle for oil. Unlit it is only that; what grows out of the gutter does the work.
                hilt(g, -4, 3, ramp(0x3A2A26), Coat.plate(BRASS));
                cross(g, 4, 9, Coat.plate(BRASS));
                g.box(-2.5, 5.5, -1.5, 5, 1, 3, Coat.plate(BRASS));
                blade(g, 6, 2, DARK, 0, same(3, 15, 1, 1, 1));
                g.box(-.5, 7, -1.2, 1, 13, 1, Coat.glow(0xFFB040, 200)).box(-.5, 7, .2, 1, 13, 1, Coat.glow(0xFFB040, 200));
                Model.Bone f = g.bone("flame", 0, 7, 0);
                Paint[] hot = {Coat.glow(0xFFFFF2D0, 250), Coat.glow(0xFFFFC04A, 235), Coat.glow(0xFFF0802A, 215), Coat.glow(0xFFC8441C, 180)};
                String[] row = {"   3   ", "   3   ", "   3   ", "  32   ", "   23  ", "   23  ", "  322  ", "  3213 ", "  3123 ", "  2112 ", " 32112 ", "  2112 ", "  21123", " 32112 ", " 21112 ", " 211123", "  21112", " 21112 ", "  2112 "};
                for (int y = 0; y < row.length; y++)
                    for (int x = 0; x < 7; x++) {
                        int from = x;
                        while (x + 1 < 7 && row[y].charAt(x + 1) == row[y].charAt(from)) x++;
                        if (row[y].charAt(from) != ' ') f.box(from - 3.5, row.length - 1 - y, -.5, x - from + 1, 1, 1, hot[row[y].charAt(from) - '0']);
                    }
                ends(m, g, 8, 26);
                return true;
            }
            case "gatekeeper": {
                // As much shield as one man can lift: oak, bound in iron, with a rib down its face to walk in behind. Its face is -z.
                Coat iron = Coat.plate(IRON), oak = Coat.wood(ramp(0xA0764A));
                for (int x = 0; x < 6; x++) g.box(-9 + x * 3, x == 0 || x == 5 ? -14 : -15, -1, 3, x == 0 || x == 5 ? 25 : 20, 2, oak.shade(x % 3 - 1));
                g.box(-10, -14, -1.5, 1, 25, 3, iron).box(9, -14, -1.5, 1, 25, 3, iron).box(-9, -16, -1.5, 18, 2, 3, iron);
                // A slit to see through, as in a helmet: behind this one would meet nobody's eye otherwise.
                g.box(-7, 7, -1.3, 1, 5, 2, iron).box(6, 7, -1.3, 1, 5, 2, iron).box(-9, 11, -1.5, 18, 2, 3, iron).box(-5, 13, -1.5, 10, 1, 3, iron);
                Coat stud = Coat.plate(IRON).ink("b", STEEL[6]);
                g.box(-9, -9, -1.6, 18, 2, 1, stud.on(NORTH, 1, 0, "b..b..b....b..b..b")).box(-9, 5, -1.6, 18, 2, 1, stud.on(NORTH, 1, 0, "b..b..b....b..b..b"));
                g.box(-1.5, -15, -2.6, 3, 20, 2, Coat.plate(IRON)).box(-2.5, -4, -4, 5, 5, 3, Coat.plate(IRON).edge(Coat.flat(STEEL))).box(-1.5, -3, -5, 3, 3, 1, Coat.plate(IRON));
                g.box(-9, -9, .7, 18, 2, 1, iron).box(-9, 5, .7, 18, 2, 1, iron).box(-1, -7, .8, 2, 12, 2, Coat.leather(HIDE)).box(-1, -8, 1, 2, 2, 1, iron).box(-1, 4, 1, 2, 2, 1, iron);
                // The blow reaches a little past the rim.
                ends(m, g, -10, 18);
                return true;
            }
            case "heron": {
                // Nothing but a point and what is needed to hold it.
                hilt(g, -5, 4, ramp(0x2F4356), Coat.plate(PALE_STEEL));
                // Two shells and a bow over the knuckles.
                g.box(-2.5, 4, -2.5, 5, 1, 5, Coat.plate(PALE_STEEL)).box(-3.5, 5, -1.5, 7, 1, 3, Coat.plate(PALE_STEEL)).box(-7, 5, -.5, 14, 1, 1, Coat.plate(PALE_STEEL)).box(-7.5, 4.5, -1, 2, 2, 2, Coat.plate(PALE_STEEL)).box(5.5, 4.5, -1, 2, 2, 2, Coat.plate(PALE_STEEL));
                g.box(2.5, -4, -.5, 1, 9, 1, Coat.plate(PALE_STEEL)).box(1.5, -6, -.5, 1, 2, 1, Coat.plate(PALE_STEEL));
                g.box(-1, 6, -1, 2, 6, 2, Coat.plate(PALE_STEEL)).box(-1, 12, -.5, 2, 24, 1, Coat.flat(PALE_STEEL).side(Coat.ROUND, blade2(PALE_STEEL))).box(-.5, 36, -.5, 1, 9, 1, Coat.flat(PALE_STEEL).shade(1));
                // The last of it is the part that matters.
                g.box(-.5, 45, -.5, 1, 6, 1, Coat.glow(0xF2FAFF, 90));
                ends(m, g, 20, 51);
                return true;
            }
            case "fetch": {
                // Short, broad and plain, for close behind a shield.
                g.box(-1, -3, -1, 2, 6, 2, Coat.bone(BONE)).box(-1.5, -1, -1.5, 3, 1, 3, Coat.bone(BONE)).box(-1.5, 1, -1.5, 3, 1, 3, Coat.bone(BONE)).box(-1.5, -6, -1.5, 3, 3, 3, Coat.wood(OAK)).box(-2, -5.5, -1, 4, 2, 2, Coat.wood(OAK));
                g.box(-3.5, 3, -1.5, 7, 2, 3, Coat.wood(OAK)).box(-3, 5, -1, 6, 1, 2, Coat.plate(BRASS));
                blade(g, 5, 1, STEEL, 1, 2, 2, 4, 4, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6);
                ends(m, g, 6, 21);
                return true;
            }
            case "fetch.shield": {
                // Round, blue and white, iron in the middle of it: weight all round the rim, so that it flies.
                Coat wood = Coat.wood(ramp(0x3E5A6E)).ink("w", 0xD8CBA8);
                g.front(-7, -8, -2, 1, wood.shade(0), "    ......    ", "  ..........  ", " ............ ", " ............ ", "..............", "..............", "..............", "..............", "..............", "..............", " ............ ", " ............ ", "  ..........  ", "    ......    ");
                g.front(-6, -7, -2.2, 1, wood, "   www      ", "  wwww      ", " wwwww      ", "wwwwww      ", "wwwwww      ", "wwwwww      ", "      wwwwww", "      wwwwww", "      wwwwww", "      wwwww ", "      wwww  ", "      www   ");
                g.box(-3, -4, -3, 6, 6, 1, Coat.plate(IRON)).box(-2, -3, -4.5, 4, 4, 2, Coat.plate(IRON).edge(Coat.flat(STEEL)));
                Coat rim = Coat.plate(BRASS);
                g.box(-3, 6, -2.5, 6, 1, 2, rim).box(-3, -9, -2.5, 6, 1, 2, rim).box(-8, -4, -2.5, 1, 6, 2, rim).box(7, -4, -2.5, 1, 6, 2, rim);
                g.box(-5, 5, -2.5, 2, 1, 2, rim).box(3, 5, -2.5, 2, 1, 2, rim).box(-5, -8, -2.5, 2, 1, 2, rim).box(3, -8, -2.5, 2, 1, 2, rim);
                g.box(-7, 2, -2.5, 1, 2, 2, rim).box(6, 2, -2.5, 1, 2, 2, rim).box(-7, -6, -2.5, 1, 2, 2, rim).box(6, -6, -2.5, 1, 2, 2, rim);
                g.box(-6, 4, -2.5, 1, 1, 2, rim).box(5, 4, -2.5, 1, 1, 2, rim).box(-6, -7, -2.5, 1, 1, 2, rim).box(5, -7, -2.5, 1, 1, 2, rim);
                g.box(-5, -2, -1, 10, 1, 1, Coat.leather(HIDE)).box(-5, 2, -1, 10, 1, 1, Coat.leather(HIDE)).box(-1, -3, -1, 2, 6, 2, Coat.leather(HIDE));
                m.mark("tip", g, 0, 7, -2).mark("heel", g, 0, -8, -2);
                return true;
            }

            // ---- two hands
            case "woodsplitter": {
                // An axe, and nothing else about it: two good edges and a long straight haft.
                g.box(-1, -14, -1, 2, 46, 2, Coat.shaft(OAK).band(34, 12, wrap(HIDE))).box(-1.5, -16, -1.5, 3, 3, 3, Coat.plate(IRON));
                g.box(-2, 20, -1.5, 4, 9, 3, Coat.plate(DARK)).box(-1.5, 12, -1.5, 1, 8, 3, Coat.plate(DARK)).box(.5, 12, -1.5, 1, 8, 3, Coat.plate(DARK)).box(-1.5, 31, -1.5, 3, 1, 3, Coat.plate(DARK));
                String[] r = {"     6e", "   456e", "  4456e", " 34456e", "334456e", "334456e", "334456e", "334456e", "334456e", " 34456e", "  4456e", "   456e", "     6e"};
                Coat a = Coat.flat(STEEL).ink("e", 0xF2F5F6);
                g.front(2, 18, -1, 2, a, r).front(-9, 18, -1, 2, a, mirror(r));
                m.mark("heel", g, 0, 14, 0).mark("tip", g, 0, 32, 0);
                return true;
            }
            case "miller": {
                // The longest sword there is, taller than whoever swings it, with a second guard for the hand that goes up the blade.
                hilt(g, -12, 6, ramp(0x4A3026), Coat.plate(IRON));
                g.box(-1.5, -4, -1.5, 3, 1, 3, Coat.plate(BRASS));
                cross(g, 7, 16, Coat.plate(IRON));
                g.box(-10, 8, -1, 2, 2, 2, Coat.plate(IRON)).box(8, 8, -1, 2, 2, 2, Coat.plate(IRON));
                g.box(-2, 9, -1, 4, 8, 2, wrap(RED));
                g.front(-6, 17, -.5, 1, Coat.flat(STEEL), "    3333    ", "6  433334  5", "664433334455", " 6644334455 ", "   643345   ");
                blade(g, 21, 1, STEEL, 1, same(6, 27, 2, 2, 4, 4, 4, 4));
                ends(m, g, 10, 54);
                return true;
            }
            case "patience": {
                // Cut out of one stone by somebody who was in no hurry. There is one line in it for each of the forty, and they are not quite cold.
                hilt(g, -12, 5, ramp(0x34323A), Coat.rock(GRANITE));
                g.box(-7, 5, -2, 14, 3, 4, Coat.rock(GRANITE).shade(-1)).box(-8, 5.5, -1.5, 2, 4, 3, Coat.rock(GRANITE)).box(6, 5.5, -1.5, 2, 4, 3, Coat.rock(GRANITE));
                Coat b = Coat.rock(GRANITE);
                g.box(-4, 8, -1, 8, 34, 2, b).box(-3, 42, -1, 6, 3, 2, b).box(-2, 45, -1, 4, 2, 2, b).box(-1, 47, -1, 2, 2, 2, b);
                g.box(-5, 9, -.5, 1, 32, 1, b.shade(2)).box(4, 9, -.5, 1, 32, 1, b.shade(1));
                Paint line = Coat.glow(0xE8B860, 150);
                g.box(-.5, 10, -1.2, 1, 30, 1, line).box(-.5, 10, .2, 1, 30, 1, line);
                for (int i = 0; i < 5; i++) for (int side = 0; side < 2; side++) g.box(i % 2 == 0 ? -2.5 : .5, 13 + i * 5, side == 0 ? -1.2 : .2, 2, 1, 1, line);
                ends(m, g, 9, 49);
                return true;
            }
            case "floe": {
                hilt(g, -11, 4, ramp(0x46545F), Coat.plate(PALE_STEEL));
                // It was never forged. It was found, and somebody put a hilt to it: silver, that has crept a little way up.
                g.box(-5, 4, -1.5, 10, 2, 3, Coat.plate(PALE_STEEL)).box(-6, 5, -1, 2, 3, 2, Coat.plate(PALE_STEEL)).box(4, 5, -1, 2, 3, 2, Coat.plate(PALE_STEEL)).box(-2, 6, -1.4, 4, 3, 3, Coat.plate(PALE_STEEL)).box(-1, 9, -1.3, 2, 2, 3, Coat.plate(PALE_STEEL));
                // Clear along one side, deep along the other, the light caught where they meet.
                Coat i = Coat.flat(ICE).ink("wglb", 0xE8F8FDFF, 0x98BCEBFF, 0x7084C8EC, 0x603C84BC);
                g.front(-4, 6, -1, 2, i, "    w   ", "    wl  ", "   wwl  ", "   gwl  ", "   gwlb ", "  wgwlb ", "  wgwlb ", "  wgwlb ", "  wgwllb", " wggwllb", " wggwllb", " wggwllb", " wggwllb", "wgggwllb", "wgggwllb", "wggwlllb", "wggwlllb", " wgwlllb", " wgwlllb", " wgwlllb", " wggwllb", " wggwllb", "  wgwllb", "  wgwlb ", "  wgwlb ", "  wgwlb ", "   gwl  ");
                g.box(-.5, 10, -.5, 1, 17, 1, Coat.glow(0xD8F6FF, 120));
                ends(m, g, 8, 33);
                return true;
            }
            case "longdrop": {
                // A block of iron on a long pole. Whatever is under it is flat afterwards.
                g.box(-1, -14, -1, 2, 56, 2, Coat.shaft(ramp(0x55433A)).band(40, 14, wrap(ramp(0x2F2C34)))).box(-1.5, -16, -1.5, 3, 3, 3, Coat.plate(IRON));
                g.box(-7, 31, -3.5, 14, 8, 7, Coat.plate(DARK)).box(-2, 30.5, -4, 4, 9, 8, Coat.plate(BRASS));
                Coat face = Coat.plate(IRON).edge(Coat.flat(STEEL[3], STEEL[5], STEEL[6]));
                g.box(-10, 30, -4.5, 3, 10, 9, face).box(7, 30, -4.5, 3, 10, 9, face);
                g.box(-1.5, 24, -1.5, 3, 7, 3, Coat.plate(DARK)).box(-1.5, 40, -1.5, 3, 2, 3, Coat.plate(IRON));
                m.mark("heel", g, 0, 26, 0).mark("tip", g, 0, 42, 0);
                return true;
            }

            // ---- knives, two of each
            case "cutpurses": case "cutpurses.off": {
                // Thin, bent, sharp on the inside, and a ring to put a finger through.
                g.box(-1, -3, -1, 2, 5, 2, wrap(ramp(0x33283A))).box(-1.5, 2, -1.5, 3, 1, 3, Coat.plate(BRASS));
                g.box(-1.5, -4, -.5, 3, 1, 1, Coat.plate(BRASS)).box(-1.5, -7, -.5, 3, 1, 1, Coat.plate(BRASS)).box(-2, -6, -.5, 1, 2, 1, Coat.plate(BRASS)).box(1, -6, -.5, 1, 2, 1, Coat.plate(BRASS));
                g.front(-3, 3, -.5, 1, Coat.flat(STEEL), " 6    ", " 65   ", " 654  ", " 654  ", " 6543 ", " 6543 ", " 6543 ", "  6543", "  6543", "  6543", "  6543", " 65433");
                ends(m, g, 3, 15);
                return true;
            }
            case "wasps": case "wasps.off": {
                // Whatever these were taken from was not dead yet. A sting, the wings it came with, and amber to hold it by.
                Coat stripes = Coat.flat(ramp(0xD9A52C)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> y % 3 == 0 ? 0xFF1E1716 : u == 0 ? 0xFFF4CC5C : 0xFFC98C22);
                g.box(-1, -4, -1, 2, 6, 2, stripes).box(-1.5, -6, -1.5, 3, 2, 3, Coat.flat(DARK)).box(-1, -7, -1, 2, 1, 2, Coat.flat(DARK));
                g.box(-1.5, 2, -1.5, 3, 2, 3, Coat.plate(DARK));
                // Only the veins of them are left.
                Coat vein = Coat.flat(ramp(0xB98636, 1.1));
                g.front(1.5, 2, -.5, 1, vein, "  55", "55 5", " 544").front(-5.5, 2, -.5, 1, vein, "55  ", "5 55", "445 ");
                blade(g, 4, 1, DARK, 0, 1, 1, 1, 1, 1, 3, 3, 3, 3, 3, 3);
                g.box(-.5, 5, -.7, 1, 6, 1, Coat.glow(0xFFB52E, 160)).box(-.5, 13, -.5, 1, 2, 1, Coat.glow(0xFFD060, 200));
                ends(m, g, 4, 15);
                return true;
            }
            case "briar": case "briar.off": {
                Coat v = Coat.shaft(VINE);
                g.box(-1, -5, -1, 2, 9, 2, v.band(4, 5, wrap(ramp(0x5A3030)))).box(-1.5, 3, -1.5, 3, 2, 3, v.shade(1)).box(-1, -7, -1, 2, 2, 2, Coat.flat(ROSE)).box(-1.5, -7, -1.5, 3, 1, 3, Coat.flat(ROSE).shade(-1));
                g.front(-3, 2, -.5, 1, Coat.flat(VINE), "6    5", "56  54", " 5554 ", "  44  ");
                // For whoever sees it from outside: the rest of it, hanging. From behind it a longer one is put in its place, that moves.
                Model.Bone at = g.bone("coil0", 0, 5, 0);
                for (int i = 0; i < 6; i++) {
                    at.box(-.5, 0, -.5, 1, 6, 1, v).box(i % 2 == 0 ? .5 : -1.5, 3, -.5, 1, 1, 1, Coat.flat(ramp(0x7A3A3A)));
                    if (i < 5) at = at.bone("coil" + (i + 1), 0, 6, 0);
                }
                ends(m, g, 5, 20);
                return true;
            }
            case "thong": {
                Coat v = Coat.shaft(VINE), t = Coat.flat(ramp(0x9A4640));
                g.box(-.5, 0, -.5, 1, 7, 1, v).box(.5, 1, -.5, 1, 1, 1, t).box(1.5, 2, -.5, 1, 1, 1, t.shade(1)).box(-1.5, 4, -.5, 1, 1, 1, t).box(-2.5, 5, -.5, 1, 1, 1, t.shade(1)).box(-.5, 5.5, .5, 1, 1, 1, t);
                ends(m, g, 0, 7);
                return true;
            }
            case "thong.end":
                g.box(-.5, 0, -.5, 1, 5, 1, Coat.shaft(VINE)).box(-1, 4, -1, 2, 2, 2, Coat.flat(ROSE)).box(-.5, 6, -.5, 1, 2, 1, Coat.flat(ramp(0x9A4640))).box(-1.5, 3, -.5, 3, 1, 1, Coat.flat(VINE).shade(1));
                ends(m, g, 0, 8);
                return true;
            case "flintsteel":
                // A pair, off one bench: the one of black stone, flaked to an edge that no smith could give it.
                g.box(-1, -4, -1, 2, 6, 2, wrap(ramp(0x5A3E30))).box(-1.5, -6, -1.5, 3, 2, 3, Coat.plate(IRON)).box(-2.5, 2, -1.5, 5, 2, 3, Coat.plate(IRON));
                g.front(-3, 4, -.5, 1, Coat.flat(ramp(0x34373F, 1.2)).ink("e", 0x98A2AE), "  ee  ", "  e4  ", " e43e ", " e43e ", "e4532e", "e4432e", "e5432e", "e4532e", " e43e ", " e42e ", " 4432 ");
                g.box(-1, 4, -1, 2, 7, 2, Coat.flat(ramp(0x34373F, 1.2)));
                ends(m, g, 3, 15);
                return true;
            case "flintsteel.off": {
                // And the one of steel.
                g.box(-1, -4, -1, 2, 6, 2, wrap(ramp(0x5A3E30))).box(-1.5, -6, -1.5, 3, 2, 3, Coat.plate(IRON)).box(-2.5, 2, -1.5, 5, 2, 3, Coat.plate(IRON));
                blade(g, 4, 1, STEEL, 1, 2, 2, 4, 4, 4, 4, 4, 4, 4, 4, 4);
                ends(m, g, 3, 15);
                return true;
            }

            // ---- bows
            case "poacher": bow(m, g, YEW, HIDE, 17, false, 0); return true;
            case "threestring": bow(m, g, HORN, RED, 11, true, 1); return true;
            case "kitestring": bow(m, g, BONE, BLUE, 9, false, 2); return true;
            case "longwait": bow(m, g, EBONY, BRASS, 30, false, 3); return true;
            case "arrow":
                g.box(-.5, -8, -.5, 1, 17, 1, Coat.shaft(PALE)).box(-1, 9, -1, 2, 1, 2, Coat.plate(IRON)).box(-.5, 10, -.5, 1, 2, 1, Coat.flat(STEEL));
                g.box(-1.5, -8, -.5, 3, 4, 1, Coat.flat(ramp(0xB8A88E))).box(-.5, -8, -1.5, 1, 4, 3, Coat.flat(RED));
                ends(m, g, -8, 12);
                return true;

            case "flask":
                // Round, corked, and half full of something that glows.
                g.box(-2.5, -3, -2.5, 5, 2, 5, Coat.glow(0xC8283A, 120)).box(-3, -1, -3, 6, 2, 6, Coat.glow(0xE0384A, 140)).box(-2.5, 1, -2.5, 5, 1, 5, Coat.flat(ramp(0xA8C4C8))).box(-1.5, 2, -1.5, 3, 1, 3, Coat.flat(ramp(0x9AB8BE)));
                g.box(-1, 3, -1, 2, 3, 2, Coat.flat(ramp(0xB4D0D4))).box(-1.5, 5, -1.5, 3, 1, 3, Coat.plate(BRASS)).box(-1, 3.4, -1, 2, 1, 2, Coat.leather(HIDE));
                ends(m, g, -3, 6);
                return true;

            // ---- staves
            case "crook": {
                // Hazel, bent green over a fire and rubbed smooth by somebody's hand for forty years.
                Coat h = Coat.shaft(HAZEL);
                g.box(-1, -22, -1, 2, 46, 2, h.band(22, 8, wrap(HIDE))).box(-1.5, -24, -1.5, 3, 3, 3, Coat.plate(IRON)).box(-1.5, 20, -1.5, 3, 2, 3, Coat.plate(IRON));
                g.box(-1.5, 24, -1, 2, 4, 2, h).box(-2.5, 28, -1, 2, 2, 2, h).box(-4, 30, -1, 2, 2, 2, h).box(-8, 31, -1, 4, 2, 2, h).box(-10, 30, -1, 2, 2, 2, h).box(-11, 27, -1, 2, 3, 2, h).box(-11.5, 24, -1, 2, 3, 2, h).box(-13, 23, -1, 2, 2, 2, h);
                // A light no bigger than a nut, hung where a lamb's neck would go.
                Model.Bone stone = g.bone("stone", -6, 27, 0);
                stone.box(-1, -1, -1, 2, 2, 2, Coat.glow(0xFFE6A0, 220)).box(-.5, 1, -.5, 1, 3, 1, Coat.flat(DARK)).box(-1.5, -1.5, -.5, 3, 1, 1, Coat.plate(IRON));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, -6, 27, 0);
                return true;
            }
            case "chandelier": {
                // The lamp that goes in front of a procession.
                Coat brass = Coat.plate(BRASS);
                g.box(-1, -22, -1, 2, 46, 2, Coat.shaft(EBONY).band(22, 8, wrap(VIOLET))).box(-1.5, -24, -1.5, 3, 3, 3, brass).box(-1.5, 16, -1.5, 3, 1, 3, brass);
                g.box(-1.5, 21, -1.5, 3, 2, 3, brass).box(-2.5, 23, -2.5, 5, 1, 5, brass);
                for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) g.box(-3 + x * 5, 23, -3 + z * 5, 1, 9, 1, brass);
                g.box(-3, 32, -3, 6, 1, 6, brass).box(-2, 33, -2, 4, 2, 4, brass).box(-1, 35, -1, 2, 1, 2, brass).box(-.5, 36, -.5, 1, 2, 1, brass);
                g.box(-1, 24, -1, 2, 3, 2, Coat.skin(WAX)).box(-1, 27, -1, 2, 3, 2, Coat.glow(0xFFC860, 240)).box(-.5, 30, -.5, 1, 1, 1, Coat.glow(0xFFE8B0, 250));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, 0, 29, 0);
                return true;
            }
            case "dowser": {
                // A forked rod, cut in one piece, with silver round the places where it would split.
                Coat h = Coat.shaft(HAZEL.clone()), silver = Coat.plate(PALE_STEEL);
                g.box(-1, -22, -1, 2, 44, 2, h.band(20, 8, wrap(BLUE))).box(-1.5, -24, -1.5, 3, 3, 3, silver).box(-1.5, 20, -1.5, 3, 2, 3, silver);
                for (int k = -1; k <= 1; k += 2) {
                    g.box(k * 1.5 - 1, 22, -1, 2, 3, 2, h).box(k * 2.5 - 1, 25, -1, 2, 3, 2, h).box(k * 3.5 - 1, 28, -1, 2, 3, 2, h).box(k * 4 - .5, 31, -.5, 1, 4, 1, h).box(k * 4 - 1, 30.5, -1, 2, 1, 2, silver);
                }
                Model.Bone drop = g.bone("stone", 0, 30, 0);
                drop.box(-1, -2, -1, 2, 3, 2, Coat.glow(0x70D0FF, 190)).box(-.5, 1, -.5, 1, 2, 1, Coat.glow(0xC8F4FF, 220)).box(-.5, -3, -.5, 1, 1, 1, Coat.glow(0x4CB4F0, 180));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, 0, 30, 0);
                return true;
            }
            case "snuffer": {
                // It hung over the altar of a god who went out. Black iron, a neck like a swan's, a tall narrow cone as for any candle, and what is caught under it.
                Coat h = Coat.plate(DARK);
                g.box(-1, -22, -1, 2, 46, 2, Coat.shaft(ramp(0x2C2932)).band(22, 8, wrap(VIOLET))).box(-1.5, -24, -1.5, 3, 3, 3, h).box(-1.5, 20, -1.5, 3, 2, 3, Coat.plate(BRASS));
                g.box(0, 24, -1, 2, 3, 2, h).box(-1, 27, -1, 2, 2, 2, h).box(-4, 28.5, -1, 4, 1, 2, h).box(-5, 27, -1, 2, 2, 2, h);
                Model.Bone cone = g.bone("stone", -4, 22, 0);
                cone.box(-.5, 4, -.5, 1, 2, 1, h).box(-1, 1, -1, 2, 3, 2, h).box(-1.5, -2, -1.5, 3, 3, 3, h).box(-2, -5, -2, 4, 3, 4, h).box(-2.5, -8, -2.5, 5, 3, 5, h).over(-2.5, -8, -2.5, 5, 1, 5, .3, Coat.plate(BRASS));
                cone.box(-1.5, -9, -1.5, 3, 2, 3, Coat.glow(0xB070FF, 220)).box(-.5, -11, -.5, 1, 2, 1, Coat.glow(0xE8CCFF, 235));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, -4, 14, 0);
                return true;
            }
            default:
                return false;
        }
    }

    /** Strung along +z. The bones "up" and "down" are its limbs; the marks "up" and "down" are where the string is tied. */
    private static void bow(Model m, Model.Bone g, int[] wood, int[] wrap, int long_, boolean three, int kind) {
        Coat w = kind == 1 ? Coat.bone(wood) : Coat.wood(wood);
        g.box(-1, -3, -1.5, 2, 6, 3, Coat.leather(wrap).on(Coat.ROUND, 0, 0, "5..", ".5.", "..5", "5..", ".5.", "..5"));
        g.box(-1, 3, -1.5, 2, 1, 3, Coat.plate(kind == 3 ? BRASS : IRON)).box(-1, -4, -1.5, 2, 1, 3, Coat.plate(kind == 3 ? BRASS : IRON));
        for (int side = 1; side >= -1; side -= 2) {
            Model.Bone at = g;
            String name = side > 0 ? "up" : "down";
            // Three lengths to a limb, so that it bends and does not hinge; and each of them in steps, along the curve it was steamed to.
            int one = long_ / 3;
            double y = side * 4, out = 0;
            for (int i = 0; i < 3; i++) {
                at = at.bone(name + i, 0, y, 0);
                int l = i == 2 ? long_ - 2 * one : one;
                for (int from = 0; from < l; ) {
                    int n = Math.min(from + 5 >= l ? l - from : 3, l - from);
                    double s = (i * one + from + n / 2.0) / long_;
                    // Towards us, and at the very end away again.
                    out = (kind == 1 ? 2.4 : kind == 3 ? 2.2 : 1.6) * Math.sin(Math.min(1, s / .78) * Math.PI * .5) - (s > .78 ? (s - .78) * (kind == 1 ? 17 : kind == 0 ? 9 : 13) : 0);
                    int thick = s < .4 ? kind == 1 ? 4 : 3 : 2, wide = s > .72 ? 1 : 2;
                    at.box(-wide / 2.0, side > 0 ? from : -from - n, out - thick / 2.0, wide, n, thick, w.shade(kind == 1 ? (from / 3 & 1) : s > .6 ? 1 : 0));
                    from += n;
                }
                if (i == 0 && kind < 2) at.box(-1.5, side > 0 ? 0 : -2, -1.6, 3, 2, 4, Coat.leather(wrap));
                if (i == 1 && kind == 1) at.box(-1.5, side > 0 ? 0 : -1, .2, 3, 1, 4, Coat.plate(IRON));
                if (i == 0 && kind == 2) at.box(-1.5, side > 0 ? 0 : -1, -1.6, 3, 1, 4, Coat.plate(PALE_STEEL));
                if (i == 1 && kind == 3) at.box(-1.5, side > 0 ? 0 : -2, .2, 3, 2, 4, Coat.plate(BRASS));
                if (i == 2) {
                    at.box(-1, side > 0 ? l - 1 : -l - 1, out - 1, 2, 2, 2, Coat.plate(kind == 2 ? PALE_STEEL : kind == 3 ? BRASS : HORN));
                    m.mark(name, at, 0, side * l, out + .8);
                    // A yoke across the tip, and a nock for each string on it.
                    if (three) {
                        at.box(-2, side > 0 ? l - 1 : -l, out + .2, 4, 1, 1, Coat.plate(BRASS));
                        at.box(-2.5, side > 0 ? l - 1 : -l - 1, out + .2, 1, 2, 1, Coat.plate(BRASS)).box(1.5, side > 0 ? l - 1 : -l - 1, out + .2, 1, 2, 1, Coat.plate(BRASS));
                    }
                    // A strip of silk at each end, for the wind.
                    if (kind == 2) for (int k = 0; k < 3; k++) at.box(-.5, side * l - 3 * k - 3, out - 2 - k * .8, 1, 3, 1, 14, 0, 0, Coat.cloth(BLUE).shade(k));
                }
                y = side * l;
            }
        }
        if (kind == 3) {
            // Sand in a glass, above the grip, that never quite runs out.
            g.box(-1.5, 4, -3.5, 3, 1, 3, Coat.plate(BRASS)).box(-1, 5, -3, 2, 2, 2, Coat.glow(0xFFE0A0, 120)).box(-.5, 7, -2.5, 1, 1, 1, Coat.glow(0xFFE8B8, 160)).box(-1, 8, -3, 2, 2, 2, Coat.flat(PALE_STEEL)).box(-1.5, 10, -3.5, 3, 1, 3, Coat.plate(BRASS));
        }
        m.mark("heel", g, 0, 0, -2).mark("tip", g, 0, 0, -3);
    }
}
