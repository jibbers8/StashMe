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
            BONE = ramp(0xCDBF9C), VINE = ramp(0x4A6A34), ROSE = ramp(0xA02C44), EBONY = ramp(0x2C2A36), CANVAS = ramp(0xC8B68E), COPPER = ramp(0xB5673A, 1.1), HAZEL = ramp(0x86613C), VIOLET = ramp(0x4B3A6E), BLUE = ramp(0x3F6C94);

    private More() {
    }

    /**
     * A blade from the tip down, one number for the width of each row: bright edges, a groove, wear. All widths odd, or all even. Its first
     * row is at y + how many there are.
     */
    private static void blade(Model.Bone g, double y, int thick, int[] tones, int groove, int... wide) {
        int most = 0;
        for (int w : wide) most = Math.max(most, w);
        String[] rows = new String[wide.length];
        for (int j = 0; j < wide.length; j++) {
            int w = wide[j];
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < (most - w) / 2; i++) b.append(' ');
            for (int i = 0; i < w; i++) {
                int from = Math.min(i, w - 1 - i), k = i == 0 ? 6 : i == w - 1 ? 5 : i < w / 2 ? 4 : 3;
                if (w > 3 && from >= w / 2 - (groove > 1 && w > 5 ? 2 : 1) && j > 3) k = groove == 0 ? k : i < w / 2 ? 1 : 2;
                if (Coat.pick(j, i, w, 11) == 0) k = Math.max(1, Math.min(6, k + (i == 0 ? -2 : 1)));
                b.append(w == 1 ? '6' : (char) ('0' + k));
            }
            rows[j] = b.toString();
        }
        g.front(-most / 2.0, y, -thick / 2.0, thick, Coat.flat(tones), rows);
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

    private static void ends(Model m, Model.Bone g, double heel, double tip) {
        m.mark("heel", g, 0, heel, 0).mark("tip", g, 0, tip, 0);
    }

    static boolean make(Model m, Model.Bone g, String id) {
        switch (id) {
            // ---- swords
            case "candlewright": {
                // A candlestick with ideas. The dish is the guard, and the wax has run down over everything.
                g.box(-1, -4, -1, 2, 8, 2, Coat.flat(WAX).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> WAX[(x + y + z & 3) == 0 ? 2 : u == 0 ? 5 : 4]));
                g.box(-1.5, -6, -1.5, 3, 2, 3, Coat.plate(BRASS));
                g.box(-3.5, 4, -2.5, 7, 1, 5, Coat.plate(BRASS)).box(-2.5, 3, -1.5, 5, 1, 3, Coat.plate(BRASS));
                g.box(-4.5, 5, -2.5, 1, 1, 5, Coat.plate(BRASS)).box(3.5, 5, -2.5, 1, 1, 5, Coat.plate(BRASS));
                g.box(-2.5, 5, -1.5, 5, 2, 3, Coat.skin(WAX)).box(-3, 2, -2.6, 1, 3, 1, Coat.flat(WAX)).box(1.5, 1, 1.6, 1, 4, 1, Coat.flat(WAX)).box(2.6, 3, -2, 1, 2, 1, Coat.flat(WAX));
                // A short iron tongue, and round it the part that does the work. It is on a bone of its own, so that it can grow.
                blade(g, 6, 1, PALE_STEEL, 0, same(3, 9, 1, 1));
                Model.Bone f = g.bone("flame", 0, 7, 0);
                Paint[] hot = {Coat.glow(0xFFFFF2D0, 250), Coat.glow(0xFFFFC04A, 235), Coat.glow(0xFFF0802A, 215), Coat.glow(0xFFC8441C, 180)};
                String[] row = {"   3   ", "   3   ", "  32   ", "  323  ", "   23  ", "  3223 ", "  3213 ", " 32123 ", " 32112 ", " 321123", "  32113", " 321012", " 321012", "3210123", "3210123", "3210012", " 321012", " 321012", "  32123"};
                for (int y = 0; y < row.length; y++)
                    for (int x = 0; x < 7; x++) {
                        int from = x;
                        while (x + 1 < 7 && row[y].charAt(x + 1) == row[y].charAt(from)) x++;
                        if (row[y].charAt(from) != ' ') f.box(from - 3.5, row.length - 1 - y, -.5 - (row[y].charAt(from) < '2' ? .5 : 0), x - from + 1, 1, row[y].charAt(from) < '2' ? 2 : 1, hot[row[y].charAt(from) - '0']);
                    }
                ends(m, g, 8, 26);
                return true;
            }
            case "gatekeeper": {
                // One half of the way into somewhere very large, hinges and all. Its face is -z; we are behind it, with a hand through the ring.
                Coat iron = Coat.plate(DARK), oak = Coat.wood(OAK);
                g.box(-10, -15, -1.5, 3, 31, 3, iron).box(7, -15, -1.5, 3, 31, 3, iron);
                g.box(-7, 14, -1.5, 14, 2, 3, iron).box(-7, 1, -1.5, 14, 2, 3, iron).box(-7, -15, -1.5, 14, 2, 3, iron);
                for (int x = -7; x < 7; x += 3) g.box(x + (x > 0 ? .5 : 0), -13, -1, 3, 14, 2, oak.shade((x + 7) / 3 % 3 - 1));
                // Bars, to see through.
                for (int x = -5; x <= 5; x += 5) g.box(x - .5, 3, -.5, 1, 11, 1, iron);
                g.box(-7, 8, -.5, 14, 1, 1, iron);
                // Teeth along the top, so that nobody climbs over.
                for (int x = -9; x <= 8; x += 4) g.box(x, 16, -1, 2, 2, 2, iron).box(x + .5, 18, -.5, 1, 2, 1, Coat.flat(STEEL));
                // Straps, studs, and where the key went.
                Coat stud = Coat.plate(DARK).ink("b", BRASS[5]);
                g.box(-7, -3, -1.8, 14, 2, 1, stud.on(NORTH, 1, 0, "b..b..b..b..b")).box(-7, -10, -1.8, 14, 2, 1, stud.on(NORTH, 1, 0, "b..b..b..b..b"));
                g.box(-7, -4, .9, 14, 2, 1, stud.on(SOUTH, 1, 0, "b..b..b..b..b")).box(-7, -11, .9, 14, 2, 1, stud.on(SOUTH, 1, 0, "b..b..b..b..b"));
                g.box(2.5, -8, -2, 4, 5, 1, Coat.plate(BRASS).ink("k", 0x14100C).on(NORTH, 1, 1, "kk", "kk", ".k"));
                g.box(-12, -11, -1, 2, 5, 2, iron).box(-12, 5, -1, 2, 5, 2, iron);
                // The ring.
                g.box(-2.5, -3, 1.5, 1, 6, 2, Coat.plate(BRASS)).box(1.5, -3, 1.5, 1, 6, 2, Coat.plate(BRASS)).box(-2.5, 3, 1.5, 5, 1, 2, Coat.plate(BRASS)).box(-2.5, -4, 1.5, 5, 1, 2, Coat.plate(BRASS));
                ends(m, g, -10, 18);
                return true;
            }
            case "heron": {
                // Long, thin, grey, and stands very still.
                g.box(-1, -5, -1, 2, 9, 2, wrap(ramp(0x3F5468)));
                g.box(-1, -7, -1, 2, 2, 2, Coat.plate(PALE_STEEL)).box(-.5, -8, -.5, 1, 1, 1, Coat.glow(0xF0B040, 120));
                // Wings for a guard, held back.
                g.front(-7.5, 3, -.5, 1, Coat.flat(PALE_STEEL), "6             6", "66           66", "565    6    565", " 565  666  565 ", "  54456665445  ", "    3344433    ");
                g.box(-1, 8, -1, 2, 12, 2, blade2(PALE_STEEL)).box(-.5, 20, -.5, 1, 30, 1, Coat.flat(PALE_STEEL).shade(1)).box(-.5, 9, -1.2, 1, 9, 1, Coat.flat(BLUE));
                // The last of it is the part that matters.
                g.box(-.5, 44, -.5, 1, 7, 1, Coat.glow(0xDDF2FF, 120));
                ends(m, g, 20, 51);
                return true;
            }
            case "fetch": {
                // A short broad thing, much chewed.
                g.box(-1, -3, -1, 2, 6, 2, wrap(RED)).box(-1.5, -5, -1.5, 3, 2, 3, Coat.bone(BONE));
                g.box(-3.5, 3, -1, 7, 2, 2, Coat.bone(BONE)).box(-4.5, 2.5, -1.2, 2, 3, 2, Coat.bone(BONE)).box(2.5, 2.5, -1.2, 2, 3, 2, Coat.bone(BONE));
                g.front(-3, 5, -.5, 1, Coat.flat(STEEL), "  66  ", " 6645 ", " 6415 ", "664155", "644 25", "664155", "644155", "64  55", "664155", "664155", " 64255", "664155", "644155", "66415 ", "664155", "644155");
                ends(m, g, 6, 21);
                return true;
            }
            case "fetch.shield": {
                // Round, brass rimmed, and very pleased to see you.
                Coat wood = Coat.wood(ramp(0x3E5A6E)).ink("wbnetr", 0xE4D6B4, 0x2A1D18, 0x8A5A34, 0xF4ECD8, 0x5E3A22, 0xC24A4A);
                g.front(-7, -8, -2, 1, wood.shade(0), "    ......    ", "  ..........  ", " ............ ", " ............ ", "..............", "..............", "..............", "..............", "..............", "..............", " ............ ", " ............ ", "  ..........  ", "    ......    ");
                g.front(-5, -7, -2.6, 1, wood, " tt    tt ", "tttnnnnttt", "ttnnnnnntt", "tnnbnnbnnt", " nnnnnnnn ", " nnwbbwnn ", "  wwbbww  ", "  wwwwww  ", "   wrrw   ", "    rr    ");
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
                g.box(-1, -14, -1, 2, 44, 2, Coat.shaft(OAK).band(38, 6, Coat.leather(HIDE)).band(24, 7, Coat.leather(RED)));
                g.box(-1.5, -16, -1.5, 3, 3, 3, Coat.plate(IRON));
                g.box(-2, 20, -1.5, 4, 8, 3, Coat.plate(DARK).on(NORTH, 1, 2, "66", "..", "66", "..", "66")).box(-1.5, 29, -1.5, 3, 2, 3, Coat.plate(DARK));
                Coat a = Coat.plate(IRON).ink("e", 0xE8EEF2);
                g.front(2, 18, -1, 2, a, "e6    ", "e56   ", "e4556 ", "e33456", "e23345", "e33345", "e23345", "e33455", "e3344 ", "e344  ", "e34   ", "e3    ");
                g.front(-8, 18, -1, 2, a, "    6e", "   65e", " 6554e", "65433e", "54332e", "54333e", "54332e", "55433e", " 4433e", "  443e", "   43e", "    3e");
                m.mark("heel", g, 0, 14, 0).mark("tip", g, 0, 32, 0);
                return true;
            }
            case "miller": {
                // One arm of a windmill, with the canvas still on it.
                g.box(-1, -12, -1, 2, 64, 2, Coat.shaft(OAK).band(34, 14, wrap(HIDE)));
                g.box(-1.5, -14, -1.5, 3, 3, 3, Coat.plate(IRON)).box(-2.5, 5, -1.5, 5, 2, 3, Coat.plate(IRON));
                Coat l = Coat.wood(OAK).ink("cde", CANVAS[4], CANVAS[3], CANVAS[5]);
                String full = "3cde33", bar = "333333", rib = "2dcd34";
                String[] r = new String[41];
                for (int i = 0; i < r.length; i++) r[i] = i % 6 == 0 ? bar : i % 6 == 3 ? rib : full;
                g.front(1, 9, -.5, 1, l, r);
                for (int i = 0; i < r.length; i++) r[i] = i > 29 ? i % 6 == 0 ? bar : "3    3" : i % 6 == 0 ? bar : i % 5 == 2 ? "3ed cd" : "3ecdc3";
                g.front(-7, 9, -.5, 1, l, r);
                // The edges are iron, and those are new.
                g.box(7, 8, -.5, 1, 43, 1, Coat.flat(STEEL)).box(-8, 8, -.5, 1, 43, 1, Coat.flat(STEEL)).box(-7, 50, -1, 14, 2, 2, Coat.plate(IRON)).box(-2, 52, -1, 4, 2, 2, Coat.plate(IRON));
                ends(m, g, 10, 54);
                return true;
            }
            case "patience": {
                // Somebody's gravestone, sharpened.
                g.box(-1, -11, -1, 2, 16, 2, wrap(ramp(0x4C4A44))).box(-2, -14, -2, 4, 3, 4, Coat.rock(GRANITE));
                g.box(-6, 5, -2, 12, 3, 4, Coat.rock(GRANITE)).box(-7, 6, -1.5, 14, 1, 3, Coat.plate(DARK));
                Coat b = Coat.rock(GRANITE).patches(13, true, Coat.flat(MOSS[2], MOSS[3], MOSS[4]));
                g.box(-4, 8, -1, 8, 37, 2, b.on(NORTH, 1, 3, "111111", "......", ".0.11.", "0.0.0.", "......", "110.0.", "......", ".1111.").on(SOUTH, 1, 3, "111111", "......", ".0.11.", "0.0.0.", "......", "110.0.", "......", ".1111."));
                g.box(-3, 45, -1, 6, 2, 2, b).box(-2, 47, -1, 4, 1, 2, b);
                g.box(4, 9, -.5, 1, 11, 1, Coat.flat(STEEL)).box(4, 22, -.5, 1, 9, 1, Coat.flat(STEEL)).box(4, 33, -.5, 1, 12, 1, Coat.flat(STEEL)).box(-5, 9, -.5, 1, 16, 1, Coat.flat(STEEL)).box(-5, 27, -.5, 1, 18, 1, Coat.flat(STEEL));
                ends(m, g, 9, 49);
                return true;
            }
            case "floe": {
                g.box(-1, -11, -1, 2, 15, 2, wrap(ramp(0x54626E))).box(-1.5, -13, -1.5, 3, 2, 3, Coat.plate(DARK));
                g.box(-5, 4, -1.5, 10, 2, 3, Coat.plate(DARK)).box(-6, 5, -1, 2, 3, 2, Coat.plate(DARK)).box(4, 5, -1, 2, 3, 2, Coat.plate(DARK));
                // It was never forged. It was found.
                Coat i = Coat.flat(ICE).ink("wgb", 0x90F4FCFF, 0x70A8E4FF, 0x402F78B0);
                g.front(-5, 6, -1, 2, i, "     6    ", "    66    ", "    w65   ", "   66g5   ", "   6wg55  ", "  66gb5   ", "  6wgb55  ", " 66gbb5   ", " 6wggb55  ", "  6gbbb55 ", "  6wgbb5  ", " 66ggb55  ", "66wgbbb5  ", " 6wggbb55 ", "  6gbbbb55",
                        "  6wgbbb5 ", " 66ggbb55 ", "66wgbbb5  ", "6wwggbb55 ", " 6wgbbbb55", "  6ggbbb5 ", " 66wgbb55 ", "66wggbbb5 ", " 6wgbbb55 ", "  6ggbbb5 ", "  66gbb55 ", "  6wggb5  ");
                g.box(-1.5, 10, -1.6, 3, 12, 3, 0, 0, 9, Coat.flat(ICE).shade(1)).box(-1, 19, -1.5, 2, 8, 3, 0, 0, -11, Coat.flat(ICE).shade(1));
                ends(m, g, 8, 33);
                return true;
            }
            case "longdrop": {
                // It was the weight of the town clock.
                g.box(-1, -14, -1, 2, 50, 2, Coat.shaft(ramp(0x55433A)).band(26, 14, wrap(ramp(0x2F2C34)))).box(-1.5, -16, -1.5, 3, 2, 3, Coat.plate(BRASS));
                Coat h = Coat.plate(DARK).ink("b", BRASS[4]).on(NORTH, 0, 1, "bbbbbbbbbbbbbbbbbb").on(NORTH, 0, -2, "bbbbbbbbbbbbbbbbbb").on(SOUTH, 0, 1, "bbbbbbbbbbbbbbbbbb").on(SOUTH, 0, -2, "bbbbbbbbbbbbbbbbbb");
                g.box(-9, 31, -4, 18, 9, 8, h);
                g.box(-11, 30, -5, 3, 11, 10, Coat.plate(IRON).edge(Coat.flat(STEEL[3], STEEL[5], STEEL[6]))).box(8, 30, -5, 3, 11, 10, Coat.plate(IRON).edge(Coat.flat(STEEL[3], STEEL[5], STEEL[6])));
                // A clock face on each flat, stopped.
                Coat dial = Coat.flat(BONE).ink("kb", 0x1E1A20, BRASS[4]);
                g.front(-3, 32, -4.6, 1, dial, " bbbb ", "b5k55b", "b5k55b", "b5kk5b", "b5555b", "b5555b", " bbbb ").front(-3, 32, 3.6, 1, dial, " bbbb ", "b5k55b", "b5k55b", "b5kk5b", "b5555b", "b5555b", " bbbb ");
                g.box(-2, 40, -2, 4, 2, 4, Coat.plate(BRASS)).box(-1, 28, -1.5, 2, 3, 3, Coat.plate(BRASS));
                m.mark("heel", g, 0, 26, 0).mark("tip", g, 0, 42, 0);
                return true;
            }

            // ---- knives, two of each
            case "cutpurses": case "cutpurses.off": {
                g.box(-1, -3, -1, 2, 5, 2, wrap(ramp(0x43324A))).box(-1.5, -5, -1.5, 3, 2, 3, Coat.plate(BRASS)).box(-2.5, 2, -1, 5, 1, 2, Coat.plate(BRASS));
                // Hooked, for getting a finger under a string.
                g.front(-3, 3, -.5, 1, Coat.flat(STEEL), "666   ", " 6655 ", "  6645", "   645", "   645", "  6642", "  645 ", "  642 ", "  645 ", "  642 ", "  645 ", "  645 ");
                g.box(-2, -8, 0, 1, 3, 1, Coat.cloth(RED)).box(-2, -10, .4, 1, 2, 1, Coat.plate(BRASS));
                ends(m, g, 3, 15);
                return true;
            }
            case "wasps": case "wasps.off": {
                Coat stripes = Coat.flat(ramp(0xD9A52C)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> (y & 2) == 0 ? u == 0 ? 0xFFF0C850 : 0xFFD0982A : 0xFF241C1A);
                g.box(-1, -4, -1, 2, 6, 2, stripes).box(-1.5, -6, -1.5, 3, 3, 3, stripes).box(-.5, -7, -.5, 1, 1, 1, Coat.flat(DARK));
                // Four wings for a guard.
                g.front(-5, 1, 0, 1, Coat.flat(PALE_STEEL).ink("w", 0x50E8F4FF), "6ww    ww6", "6www  www6", " 6wwwwww6 ", "   6ww6   ");
                blade(g, 4, 1, DARK, 0, 1, 1, 1, 1, 1, 3, 3, 3, 3, 3, 3);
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
                // Struck from the one, and with the other.
                g.box(-1, -4, -1, 2, 6, 2, wrap(ramp(0x6A5A48))).box(-1.5, 2, -1.5, 3, 1, 3, Coat.leather(HIDE));
                g.front(-3, 3, -1, 2, Coat.rock(ramp(0x3C3F46)).ink("e", 0x8A929C), "   e  ", "  ee. ", "  e.. ", " e...e", " e.... ".substring(0, 6), "e....e", "e.....", " e...e", "e.....", " e..e ", "  ...e", "  ..  ");
                ends(m, g, 3, 15);
                return true;
            case "flintsteel.off": {
                g.box(-1, -4, -1, 2, 6, 2, wrap(ramp(0x6A5A48)));
                g.front(-3, 2, -.5, 1, Coat.flat(STEEL).ink("sr", 0xF0FFC060, 0xE0F07830), "   66 ", "  665 ", " 6645 ", " 645s ", " 645r ", " 645s ", " 645  ", " 645s ", " 645r ", " 645  ", "6666665", "5444443".substring(0, 7));
                ends(m, g, 3, 15);
                return true;
            }

            // ---- bows
            case "poacher": bow(m, g, YEW, HIDE, 17, 1, 0); return true;
            case "threestring": bow(m, g, HORN, RED, 11, 3, 1); return true;
            case "kitestring": bow(m, g, BONE, BLUE, 9, 1, 2); return true;
            case "longwait": bow(m, g, EBONY, BRASS, 30, 1, 3); return true;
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
                g.box(-1, -22, -1, 2, 44, 2, Coat.shaft(HAZEL).band(20, 7, wrap(HIDE))).box(-1.5, -24, -1.5, 3, 2, 3, Coat.plate(IRON));
                Coat h = Coat.shaft(HAZEL);
                g.box(-1, 22, -1, 2, 6, 2, h).box(-2, 28, -1, 2, 2, 2, h).box(-3, 30, -1, 2, 2, 2, h).box(-8, 32, -1, 6, 2, 2, h).box(-10, 30, -1, 2, 2, 2, h).box(-11, 26, -1, 2, 4, 2, h).box(-10, 24, -1, 2, 2, 2, h).box(-8, 23, -1, 2, 2, 2, h);
                // What it holds, on a bit of wool.
                Model.Bone stone = g.bone("stone", -6, 28, 0);
                stone.box(-1.5, -1.5, -1.5, 3, 3, 3, Coat.glow(0xFFE6A0, 200)).box(-.5, 1.5, -.5, 1, 2, 1, Coat.cloth(BONE)).over(-1.5, -1.5, -1.5, 3, 3, 3, .6, Coat.flat(BRASS).on(Coat.ALL, 0, 0, ".__", "_._", "__."));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, -6, 28, 0);
                return true;
            }
            case "chandelier": {
                g.box(-1, -22, -1, 2, 48, 2, Coat.shaft(EBONY).band(24, 7, wrap(VIOLET))).box(-1.5, -24, -1.5, 3, 2, 3, Coat.plate(BRASS));
                g.box(-1.5, 18, -1.5, 3, 2, 3, Coat.plate(BRASS)).box(-5, 25, -1, 10, 1, 2, Coat.plate(BRASS)).box(-1, 25, -5, 2, 1, 10, Coat.plate(BRASS)).box(-1.5, 22, -1.5, 3, 5, 3, Coat.plate(BRASS));
                int n = 0;
                for (double[] a : new double[][]{{-5, 26, 0}, {5, 26, 0}, {0, 26, -5}, {0, 26, 5}, {0, 27, 0}}) {
                    int tall = 2 + n % 3;
                    g.box(a[0] - 1.5, a[1], a[2] - 1.5, 3, 1, 3, Coat.plate(BRASS)).box(a[0] - 1, a[1] + 1, a[2] - 1, 2, tall, 2, Coat.skin(WAX));
                    g.box(a[0] - .5, a[1] + 1 + tall, a[2] - .5, 1, 2, 1, Coat.glow(n % 2 == 0 ? 0xFFD870 : 0xFFB850, 235));
                    n++;
                }
                m.mark("heel", g, 0, 10, 0).mark("tip", g, 0, 31, 0);
                return true;
            }
            case "dowser": {
                g.box(-1, -22, -1, 2, 44, 2, Coat.shaft(HAZEL).band(18, 7, wrap(BLUE)));
                Coat h = Coat.shaft(HAZEL);
                g.box(-1, 22, -1, 2, 3, 2, h).box(-3, 24, -1, 2, 3, 2, h).box(1, 24, -1, 2, 3, 2, h).box(-5, 26, -1, 2, 4, 2, h).box(3, 26, -1, 2, 4, 2, h).box(-6, 29, -1, 2, 5, 2, h).box(4, 29, -1, 2, 5, 2, h);
                g.box(-7, 33, -.5, 1, 2, 1, Coat.flat(VINE)).box(6, 32, -.5, 1, 2, 1, Coat.flat(VINE));
                // A drop of water that has not made up its mind to fall.
                Model.Bone drop = g.bone("stone", 0, 30, 0);
                drop.box(-1.5, -2, -1.5, 3, 3, 3, Coat.glow(0x80E0FF, 190)).box(-1, 1, -1, 2, 1, 2, Coat.glow(0xB0F0FF, 200)).box(-.5, 2, -.5, 1, 2, 1, Coat.glow(0xD8FAFF, 210));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, 0, 30, 0);
                return true;
            }
            case "snuffer": {
                g.box(-1, -22, -1, 2, 46, 2, Coat.shaft(ramp(0x3A3640)).band(20, 7, wrap(HIDE))).box(-1.5, -24, -1.5, 3, 2, 3, Coat.plate(DARK));
                Coat h = Coat.plate(DARK);
                g.box(-1, 24, -1, 6, 2, 2, h).box(4, 25, -1, 2, 3, 2, h).box(-2, 27, -1, 7, 1, 2, h);
                // The bell that goes over the flame, and what is under it.
                Model.Bone bell = g.bone("stone", -3, 22, 0);
                bell.box(-1, 4, -1, 2, 2, 2, h).box(-2, 2, -2, 4, 2, 4, h.edge(Coat.flat(BRASS[2], BRASS[4], BRASS[5]))).box(-3, -1, -3, 6, 3, 6, h).box(-4, -2, -4, 8, 1, 8, Coat.plate(BRASS));
                bell.box(-1.5, -4, -1.5, 3, 3, 3, Coat.glow(0xB070FF, 220)).box(-1, -6, -1, 2, 2, 2, Coat.glow(0xE0B8FF, 230));
                m.mark("heel", g, 0, 10, 0).mark("tip", g, -3, 19, 0);
                return true;
            }
            default:
                return false;
        }
    }

    /** Strung along +z. The bones "up" and "down" are its limbs; the marks "up" and "down" are where the string is tied. */
    private static void bow(Model m, Model.Bone g, int[] wood, int[] wrap, int long_, int strings, int kind) {
        Coat w = kind == 1 ? Coat.bone(wood) : Coat.wood(wood);
        g.box(-1, -3, -1.5, 2, 6, 3, Coat.leather(wrap).on(Coat.ROUND, 0, 0, "5..", ".5.", "..5", "5..", ".5.", "..5"));
        g.box(-1, 3, -1.5, 2, 1, 3, Coat.plate(kind == 3 ? BRASS : IRON)).box(-1, -4, -1.5, 2, 1, 3, Coat.plate(kind == 3 ? BRASS : IRON));
        for (int side = 1; side >= -1; side -= 2) {
            Model.Bone at = g;
            String name = side > 0 ? "up" : "down";
            // Three lengths to a limb, so that it bends and does not hinge.
            int one = long_ / 3;
            double y = side * 4;
            for (int i = 0; i < 3; i++) {
                at = at.bone(name + i, 0, y, i == 0 ? 0 : 0);
                int l = i == 2 ? long_ - 2 * one : one, thick = i == 0 ? 3 : 2, wide = i == 2 ? 1 : 2;
                at.box(-wide / 2.0, side > 0 ? 0 : -l, -thick / 2.0, wide, l, thick, w.shade(i == 1 ? 1 : 0));
                if (i == 0 && kind == 0) at.box(-1.5, side > 0 ? 2 : -3, -1.8, 3, 1, 3, Coat.cloth(ramp(0x55602E)));
                if (i == 0 && kind == 1) at.box(-1.5, side > 0 ? 1 : -4, -2.2, 3, 3, 1, Coat.plate(IRON));
                if (i == 1 && kind == 2) at.box(-1, side > 0 ? 1 : -4, -1.6, 2, 3, 3, Coat.plate(COPPER));
                if (i == 1 && kind == 3) at.box(-1.5, side > 0 ? 0 : -2, -1.6, 3, 2, 3, Coat.plate(BRASS));
                if (i == 2) {
                    at.box(-1, side > 0 ? l : -l - 2, -1, 2, 2, 2, Coat.plate(kind == 2 ? COPPER : kind == 3 ? BRASS : IRON));
                    m.mark(name, at, 0, side * (l + .5), .5);
                    if (kind == 2) {
                        // The tail of a kite.
                        for (int k = 0; k < 3; k++) at.box(-1.5 + (k & 1), side * (l + 1) - 3 * k - (side > 0 ? 3 : 0), -2.6 - k * .4, 2, 2, 1, 0, 0, k % 2 == 0 ? 20 : -20, Coat.cloth(k % 2 == 0 ? RED : BLUE));
                    }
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
