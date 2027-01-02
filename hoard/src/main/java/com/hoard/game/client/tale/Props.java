package com.hoard.game.client.tale;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import java.util.HashMap;
import java.util.Map;

import static com.hoard.engine.model.Coat.ramp;

/** What the things one can touch look like, sixteen pixels to a block. */
final class Props {
    private static final int[] OAK = ramp(0x6B4A2C), IRON = ramp(0x5A5E6A), SOOT = ramp(0x34323C), BRASS = ramp(0xB98A3A), WAX = ramp(0xE9DDBE), GREEN = ramp(0x3E5A36), PAGE = ramp(0xDCCB9E), SHELL = ramp(0x6D4B57, 1.15), GOLD = ramp(0xD9A441, 1.1);
    private static final Map<String, Model> MADE = new HashMap<String, Model>();

    private Props() {
    }

    static synchronized Model of(String look) {
        Model m = MADE.get(look);
        if (m == null) MADE.put(look, m = look.startsWith("weapon.") ? Arsenal.of(look.substring(7)) : make(look).done());
        return m;
    }

    private static Model make(String look) {
        Model m = new Model(look, 16);
        Model.Bone r = m.root("root", 0, 0, 0);
        if (look.equals("chest")) {
            Coat wood = Coat.wood(OAK), iron = Coat.plate(IRON);
            r.box(-7, 0, -5, 14, 7, 10, wood);
            r.box(-7.5, 0, -5.5, 2, 8, 11, iron).box(5.5, 0, -5.5, 2, 8, 11, iron);
            r.box(-6, 6.2, -4, 12, 0, 8, Coat.flat(ramp(0x17111A)));
            Model.Bone lid = r.bone("lid", 0, 7, 5);
            lid.box(-7, 0, -10, 14, 3, 10, wood).box(-6, 3, -9, 12, 1, 8, wood);
            lid.box(-7.5, 0, -10.5, 2, 4, 11, iron).box(5.5, 0, -10.5, 2, 4, 11, iron);
            lid.box(-1.5, -2, -11, 3, 4, 1, Coat.plate(BRASS));
        } else if (look.equals("box")) {
            box(r);
        } else if (look.equals("egg") || look.equals("bare egg")) {
            // Standing in what is left of its box, in straw.
            Paint shell = (f, x, y, z, u, v, w, h) -> {
                int k = 2 + Coat.pick(x >> 1, y >> 1, z >> 1, 3) + (y > 4 ? 1 : 0);
                // Cracks of light in it.
                return Coat.pick(x + (y >> 1), z, y >> 2, 11) == 0 ? 0xA0FFB04A : SHELL[Math.min(6, k)];
            };
            Model.Bone e = r.bone("egg", 0, 1.5, 0);
            e.box(-3, 0, -3, 6, 1, 6, shell).box(-4, 1, -4, 8, 4, 8, shell).box(-3.5, 5, -3.5, 7, 2, 7, shell).box(-2.5, 7, -2.5, 5, 1, 5, shell).box(-1.5, 8, -1.5, 3, 1, 3, shell);
            if (look.equals("egg")) box(r);
        } else if (look.equals("osric")) {
            // All there is to see of Sir Osric: his boots, his shield laid over the rest, and what is left of the plume.
            Coat plate = Coat.plate(ramp(0x7C8590)), dark = Coat.plate(IRON), red = Coat.cloth(ramp(0x8E2A2C));
            for (int i = -1; i <= 1; i += 2) {
                Model.Bone leg = r.bone(i < 0 ? "left" : "right", i * 2.6, 2, -2).turned(0, i * 13, i * 9);
                leg.box(-2, -2, -10, 4, 4, 12, plate).over(-2, -2, -4, 4, 4, 3, .5, dark).box(-2, -2, -13, 4, 8, 3, plate).box(-1.5, 5, -14, 3, 1, 4, dark);
            }
            r.box(-5, 0, 0, 10, 5, 13, plate).box(-5.5, 5, -1, 11, 1, 14, red).box(-4.5, 6, 0, 9, 1, 12, red.shade(1)).box(-1, 7, 2, 2, 1, 8, Coat.flat(ramp(0xC9A25A))).box(-3, 7, 4, 6, 1, 2, Coat.flat(ramp(0xC9A25A)));
            r.box(-3.5, 0, 14, 7, 7, 7, plate).box(-4, 3, 16, 8, 1, 3, Coat.flat(ramp(0x17111A))).box(-.5, 7, 13, 1, 3, 9, red);
        } else if (look.equals("tub")) {
            // Half a barrel, with more in it than anybody meant to plant.
            Coat wood = Coat.wood(OAK), leaf = Coat.fur(ramp(0x4F7A34));
            r.box(-5, 0, -5, 10, 7, 10, wood).over(-5, 1, -5, 10, 1, 10, .25, Coat.flat(SOOT)).over(-5, 5, -5, 10, 1, 10, .25, Coat.flat(SOOT)).box(-4, 6.5, -4, 8, 1, 8, Coat.fur(ramp(0x3A2A20)));
            r.box(-4, 7, -4, 8, 3, 8, leaf).box(-5, 9, -2, 5, 3, 5, leaf).box(0, 9, -4, 5, 4, 5, leaf);
            int[][] at = {{-5, 12, 0}, {-3, 11, -4}, {1, 13, -3}, {3, 12, 1}, {0, 10, 3}, {-4, 10, 3}, {4, 11, -4}, {-1, 13, 0}};
            Coat[] kinds = {Coat.flat(ramp(0xE58AA8, 1.05)), Coat.flat(ramp(0xF2E6C4)), Coat.flat(ramp(0xE8B23E, 1.05))};
            for (int i = 0; i < at.length; i++) r.box(at[i][0], at[i][1], at[i][2], 2, 2, 2, kinds[i % 3]).box(at[i][0] + .5, at[i][1] - 2, at[i][2] + .5, 1, 2, 1, leaf);
        } else if (look.equals("candles")) {
            // Set down on the stones for somebody, a few at a time.
            int[][] at = {{-3, 5, -2}, {1, 8, 0}, {-1, 3, 3}, {4, 4, 3}, {-5, 3, 2}, {3, 2, -4}};
            Coat wax = Coat.flat(WAX);
            Paint wick = Coat.glow(0xFFD070, 250);
            for (int[] a : at) r.box(a[0] - 1, 0, a[2] - 1, 2, a[1], 2, wax).box(a[0] - .5, a[1], a[2] - .5, 1, 2, 1, wick).box(a[0] - 1.5, 0, a[2] - 1.5, 3, 1, 3, wax);
        } else if (look.equals("grate")) {
            // As many as went in: the short ones before, the tall ones behind, and what has run down from all of them.
            Paint wick = Coat.glow(0xFFD070, 250);
            int n = 0;
            for (int row = 0; row < 3; row++) for (int i = 0; i < 6 - row % 2; i++) {
                int q = Coat.pick(i, row, 3, 9), high = 2 + row * 2 + q % 4, wide = 1 + q % 2;
                double x = i * 2.6 - 6.6 + row % 2 * 1.3, z = -4 + row * 3.6 + q % 3 * .5;
                Coat wax = Coat.flat(ramp(n++ % 4 == 1 ? 0xD9C79A : 0xE9DDBE));
                r.box(x, 0, z, wide, high, wide, wax).box(x - .5, 0, z - .5, wide + 1, 1, wide + 1, wax.shade(-1)).box(x + wide / 2.0 - .4, high, z + wide / 2.0 - .5, 1, 2, 1, wick);
            }
            r.box(-7, -.5, -4.4, 14, 1, 10, Coat.flat(WAX).shade(-1));
        } else if (look.equals("hat")) {
            // His, on top of the gatepost, and a nail through the brim against the wind.
            Coat felt = Coat.cloth(ramp(0x54402F)), band = Coat.cloth(ramp(0x7A2F2A));
            r.box(-6, 0, -6, 12, 1, 12, 0, 0, 3, felt.torn(1)).box(-3.5, 1, -3.5, 7, 4, 7, 0, 0, 3, felt.shade(1)).over(-3.5, 1, -3.5, 7, 1, 7, .3, 0, 0, 3, band).box(-2.5, 5, -2.5, 5, 1, 5, 0, 0, 3, felt).box(3.6, .6, -4.4, 1, 1, 1, Coat.plate(IRON));
            r.box(-4.4, 1, 1, 1, 7, 1, 0, 0, 26, Coat.flat(ramp(0x6E7078)));
        } else if (look.equals("chair")) {
            // Out of somebody's kitchen.
            Coat wood = Coat.wood(OAK), rush = Coat.fur(ramp(0xB79A5C));
            r.box(-5, 7, -5, 10, 1, 10, wood).box(-4, 8, -4, 8, 0, 8, rush);
            for (int i = 0; i < 4; i++) r.box(i % 2 * 8 - 5, 0, i / 2 * 8 - 5, 2, i < 2 ? 7 : 20, 2, wood);
            r.box(-3, 12, 3.5, 6, 2, 1, wood).box(-3, 16, 3.5, 6, 2, 1, wood);
        } else if (look.equals("door")) {
            // New boards, not yet painted, and she has never in her life made a prettier hinge.
            Coat ash = Coat.wood(ramp(0xA98656)), iron = Coat.plate(IRON);
            for (int i = 0; i < 5; i++) r.box(-10 + i * 4, 0, -1, 4, 38, 2, ash.shade(i * 7 % 3 - 1));
            for (int i = 0; i < 2; i++) r.box(-10, 6 + i * 23, -1.6, 15, 2, 1, iron).box(4, 5 + i * 23, -1.6, 2, 4, 1, iron).box(-12, 5 + i * 23, -1.6, 3, 4, 3, iron);
            r.box(7, 18, -2.4, 1, 4, 1, Coat.plate(BRASS));
        } else if (look.equals("beans")) {
            // Three canes and a good deal of hope.
            Coat cane = Coat.wood(ramp(0x8E7350)), leaf = Coat.fur(ramp(0x5E8A3A));
            r.box(-7, 0, -7, 14, 1, 14, Coat.fur(ramp(0x3E2C22)));
            for (int i = 0; i < 3; i++) {
                Model.Bone c = r.bone("cane" + i, i * 5 - 5, 0, i % 2 * 5 - 2).turned(i % 2 * -8 + 3, 0, 6 - i * 6);
                c.box(-.5, 0, -.5, 1, 22, 1, cane);
                for (int k = 0; k < 4 - i; k++) c.box(k % 2 * 2 - 2, 2 + k * 3.5, -1, 3, 2, 2, leaf);
            }
        } else if (look.equals("grave")) {
            Coat stone = Coat.plate(ramp(0x8C8A84)), moss = Coat.cloth(ramp(0x5E6E3A)), cloth = Coat.cloth(ramp(0x2F4A78)), gold = Coat.cloth(ramp(0xC9A25A));
            r.box(-9, 0, -1, 18, 20, 5, stone).box(-7, 20, -1, 14, 2, 5, stone).box(-10, 0, -3, 20, 2, 9, stone).box(-9.3, 2, -1.2, 4, 3, 5, moss).box(5, 2, -1.2, 4, 2, 5, moss);
            // His coat, over the corner of it.
            r.box(5, 20.5, -2, 6, 2, 7, cloth).box(5.5, 9, -2.2, 5, 12, 1, cloth).box(10, 6, -2, 1, 15, 7, cloth).box(6, 7, 4, 4, 14, 1, cloth).box(5.5, 9, -2.4, 5, 1, 1, gold).box(6.5, 22.5, -1.5, 3, 1, 6, gold);
        } else if (look.equals("fence")) {
            // Her own work.
            Coat ash = Coat.wood(ramp(0xA98656));
            double[] lean = {-4, 9, -7, 15};
            for (int i = 0; i < 4; i++) r.bone("post" + i, i * 20 - 30, 0, 0).turned(0, 0, lean[i]).box(-1.5, -4, -1.5, 3, 22, 3, ash.shade(i % 2));
            for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) r.bone("rail" + i + k, i * 20 - 20, 6 + k * 7, -2).turned(0, 0, i * 5 - 4 + k * 3).box(-12, -1, -.5, 24, 2, 1, ash.shade(k));
        } else if (look.equals("brazier")) {
            Coat iron = Coat.flat(SOOT), edge = Coat.flat(ramp(0x4A4650));
            for (int i = 0; i < 4; i++) r.box(i % 2 * 9 - 5, 0, i / 2 * 9 - 5, 1, 9, 1, iron).box(i % 2 * 11 - 6, 0, i / 2 * 11 - 6, 1, 1, 1, iron);
            r.box(-4, 3, -4.5, 8, 1, 1, iron).box(-4, 3, 3.5, 8, 1, 1, iron).box(-5, 8, -5, 10, 2, 10, iron);
            for (int i = -1; i <= 1; i += 2) r.box(-6, 10, i * 5.5 - .5, 12, 3, 1, iron).box(i * 5.5 - .5, 10, -5, 1, 3, 10, iron).box(-6, 13, i * 5.5 - .5, 12, 1, 1, edge).box(i * 5.5 - .5, 13, -5, 1, 1, 10, edge);
            Paint coal = (f, x, y, z, u, v, w, h) -> {
                int k = Coat.pick(x, y, z, 7);
                return k < 2 ? 0xFF2A1D1C : k < 4 ? 0xD0FF9A3C : k < 6 ? 0x90E2561E : 0xF0FFD884;
            };
            r.box(-5, 10, -5, 10, 3, 10, coal).box(-3, 13, -3, 5, 1, 5, coal).box(1, 13, 1, 3, 1, 3, coal);
        } else if (look.equals("item.ring")) {
            Coat gold = Coat.flat(GOLD);
            r.box(-1.5, 0, -.5, 3, 1, 1, gold).box(-2.5, 1, -.5, 1, 3, 1, gold).box(1.5, 1, -.5, 1, 3, 1, gold).box(-1.5, 4, -.5, 3, 1, 1, gold).box(-1, 5, -1, 2, 1, 2, Coat.glow(0xFFE28A, 120));
        } else if (look.equals("item.letter")) {
            Coat page = Coat.flat(PAGE);
            r.box(-4, 0, -3, 8, 1, 6, page).box(-1, 1, -1, 2, 1, 2, Coat.flat(ramp(0xA82C26)));
        } else if (look.equals("item.ledger")) {
            Coat cover = Coat.leather(GREEN);
            r.box(-4, 0, -5, 8, 1, 10, cover).box(-3.5, 1, -4.5, 7, 2, 9, Coat.flat(PAGE)).box(-4, 3, -5, 8, 1, 10, cover).box(1, .5, 5, 1, 1, 3, Coat.flat(ramp(0xA82C26)));
        } else if (look.equals("item.longcandle")) {
            // Lying across the sill until it is lit.
            r.box(-4, 0, -4, 8, 2, 8, Coat.plate(IRON)).box(-2.5, 2, -2.5, 5, 3, 5, Coat.flat(WAX));
        } else if (look.equals("item.pipe")) {
            // Spotted metal, as wide as a man: a foot, a mouth with two lips, and then a long way of nothing but pipe.
            Paint tin = (f, x, y, z, u, v, w, h) -> {
                int i = Coat.pick(x, y / 2, z, 9);
                boolean seam = y % 16 == 0;
                return seam ? 0xFF5C5F6B : i < 2 ? 0xFF767C8A : i < 5 ? 0xFF8F96A3 : i < 8 ? 0xFFA6ADB8 : 0xFFC3CAD0;
            };
            // Twenty blocks of it, to stand with the rest of them.
            r.box(-3, 0, -3, 6, 3, 6, tin).box(-6, 3, -4, 12, 317, 8, tin).box(-4, 3, -6, 8, 317, 12, tin);
            r.box(-3.5, 70, 5.4, 7, 4, 1, Coat.flat(SOOT)).box(-4, 74, 5.8, 8, 1, 1, tin).box(-4, 69, 5.8, 8, 1, 1, tin);
        } else if (look.equals("item.oil")) {
            Coat wood = Coat.wood(OAK), hoop = Coat.plate(IRON);
            r.box(-4, 0, -4, 8, 11, 8, wood).over(-4, 2, -4, 8, 1, 8, .5, hoop).over(-4, 8, -4, 8, 1, 8, .5, hoop);
        } else if (!hold(look, r)) r.box(-2, 0, -2, 4, 4, 4, Coat.flat(PAGE));
        return m;
    }

    private static final Coat HEMP = Coat.cloth(ramp(0xA48C60)).patches(6, true, Coat.cloth(ramp(0x8A744C))), LINING = Coat.cloth(ramp(0xAE9870, .95)).patches(7, true, Coat.cloth(ramp(0x8C7A5A))), RED = Coat.cloth(ramp(0x8A3A28));

    /** What lies about in the captain's hold, and what is carried through it. */
    private static boolean hold(String look, Model.Bone r) {
        Coat wood = Coat.wood(OAK), old = Coat.wood(ramp(0x7A6A52)), iron = Coat.plate(IRON);
        switch (look) {
            case "bucket": {
                // Staves and two hoops, and the kettle's water up to a hand below the rim.
                r.box(-3.5, 0, -3.5, 7, 1, 7, old).box(-4, 0, -4.5, 8, 8, 1, old).box(-4, 0, 3.5, 8, 8, 1, old).box(-4.5, 0, -4, 1, 8, 8, old).box(3.5, 0, -4, 1, 8, 8, old);
                r.over(-4, 1, -4.5, 8, 1, 9, .25, iron).over(-4, 6, -4.5, 8, 1, 9, .25, iron);
                r.box(-3.5, 6, -3.5, 7, 0, 7, (f, x, y, z, u, v, w, h) -> Coat.pick(x, z, 1, 6) == 0 ? 0xFF8FB0B4 : Coat.pick(x, z, 2, 3) == 0 ? 0xFF4E6E78 : 0xFF3E5A66);
                r.box(-4.6, 8, -.5, 1, 4, 1, iron).box(3.6, 8, -.5, 1, 4, 1, iron).box(-4.6, 12, -.5, 9, 1, 1, iron);
                return true;
            }
            case "sandbag": case "sandbag wet": {
                boolean wet = look.endsWith("wet");
                Coat bag = wet ? Coat.cloth(ramp(0x6A5638)).patches(4, true, Coat.cloth(ramp(0x54442C))) : HEMP, sand = Coat.fur(ramp(wet ? 0x5E4A30 : 0xD6BC86));
                r.box(-5, 0, -4, 10, 5, 8, bag).box(-4, 5, -3.5, 8, 2, 7, bag.shade(1)).box(-3, 6.4, -2.5, 6, 1, 5, sand).box(-5, 6, -3, 2, 3, 6, 0, 0, 24, bag).box(3, 6, -3, 2, 2, 6, 0, 0, -30, bag);
                // Some has run out of the corner. Or it has all run out.
                r.box(3, 0, -5, 5, 1, 4, 0, 20, 0, sand).box(5, 0, -4, 2, 2, 2, sand);
                if (wet) r.box(-9, .1, -8, 18, 0, 15, (f, x, y, z, u, v, w, h) -> Math.hypot(u - w / 2.0, (v - h / 2.0) * 1.2) > 8 + Coat.pick(u, v, 3, 3) ? 0 : Coat.pick(u, v, 1, 7) == 0 ? 0xFF7A8E90 : 0xFF3A3228);
                return true;
            }
            case "strings": case "strings bare": {
                r.box(-6, 0, -4, 12, 1, 8, wood).box(-6, 1, -4, 12, 4, 1, wood).box(-6, 1, 3, 12, 4, 1, wood).box(-6, 1, -3, 1, 4, 6, wood).box(5, 1, -3, 1, 4, 6, wood);
                r.box(-6, 1, 4, 12, 9, 1, -24, 0, 0, wood).box(-6.3, 0, -4.3, 1, 5, 1, iron).box(5.3, 0, -4.3, 1, 5, 1, iron);
                if (look.endsWith("bare")) return true;
                Coat cord = Coat.fur(ramp(0xDCCB9E, 1.05)), wax = Coat.fur(ramp(0xB98A3A));
                for (int i = 0; i < 4; i++) r.box(-4.6 + i * 2.5, 1, -2.6, 2, 3, 5, i * 9 - 12, 0, 0, i % 2 == 0 ? cord : wax).box(-4.8 + i * 2.5, 2, -.6, 2, 3, 1, Coat.flat(ramp(0xA82C26)));
                return true;
            }
            case "sack":
                r.box(-6, 0, -4, 12, 6, 8, HEMP).box(-5, 5.6, -3.4, 10, 2, 7, HEMP.shade(1)).box(5.5, 1.4, -1.6, 3, 3, 3, 0, 0, 14, HEMP.shade(-1)).over(5.6, 1.8, -1.1, 1, 2, 2, .5, Coat.flat(SOOT));
                return true;
            case "sacks":
                r.box(-9, 0, -5, 12, 6, 8, HEMP).box(3.6, 0, -4, 8, 6, 11, 0, 8, 0, HEMP.shade(-1)).box(-7, 6, -4, 12, 5, 8, 0, 14, 0, HEMP.shade(1)).box(-10, 0, 4, 10, 5, 7, 0, -12, 0, HEMP).box(4, 5.6, -1, 7, 4, 7, 6, 30, 0, HEMP);
                return true;
            case "hatch": {
                // A frame let into the mud, and a lid on two straps that somebody has thrown straw over, and not very well.
                Coat frame = old.shade(-1);
                r.box(-9, 0, -9, 18, 1, 2, frame).box(-9, 0, 7, 18, 1, 2, frame).box(-9, 0, -7, 2, 1, 14, frame).box(7, 0, -7, 2, 1, 14, frame).box(-7, .1, -7, 14, 0, 14, Coat.flat(ramp(0x0E0B10)));
                Model.Bone lid = r.bone("lid", 0, .6, 7);
                for (int i = 0; i < 4; i++) lid.box(-7 + i * 3.5, 0, -14, i == 3 ? 4 : 3, 1, 14, old.shade(i % 2));
                lid.box(-6.5, .8, -11, 13, 1, 2, iron).box(-6.5, .8, -4, 13, 1, 2, iron).box(-1.5, 1, -13, 3, 1, 1, iron);
                Coat straw = Coat.fur(ramp(0xB0924A));
                lid.box(-5, 1, -9, 5, 1, 4, 0, 20, 0, straw).box(1, 1, -13, 5, 1, 3, 0, -30, 0, straw).box(-7, 1, -3, 4, 1, 3, straw);
                return true;
            }
            case "hung coat":
                // His other one: brushed, and never worn. It hangs from two pegs, and the red of it is inside.
                coat(r, 28, LINING, true);
                return true;
            case "post coat":
                post(r, wood);
                coat(r, 23, LINING, false);
                return true;
            case "post bare":
                post(r, wood);
                return true;
            case "folded coat":
                r.box(-6, 0, -4, 12, 2, 8, LINING).box(-6.2, 2, -4.2, 12, 2, 8, LINING.shade(1)).box(-6, 1.6, -4.4, 12, 1, 1, RED).box(-3, 4, -3, 6, 1, 6, RED.shade(1)).box(3, 3.6, -5, 3, 1, 9, 0, 10, 0, LINING.shade(-1));
                return true;
            default:
                return false;
        }
    }

    private static void post(Model.Bone r, Coat wood) {
        r.box(-1.5, 0, 1, 3, 27, 3, wood).box(-.5, 23, -1.6, 1, 1, 3, 30, 0, 0, Coat.plate(IRON)).box(-2, 27, .5, 4, 1, 4, wood.shade(-1));
    }

    /** A long coat with nobody in it, and its collar so far up. */
    private static void coat(Model.Bone r, double top, Coat cloth, boolean good) {
        Coat skirt = good ? cloth.bottom(1, RED) : cloth.bottom(2, RED).torn(2);
        r.box(-4.5, top - 9, -1, 9, 9, 2, cloth).box(-5, top - 21, -1.5, 5, 12, 2, 0, 0, -2, skirt).box(0, top - 21, -1.2, 5, 12, 2, 0, 0, 2, skirt).box(-3, top - 1, -1.4, 6, 2, 3, RED).box(-.5, top - 9, -1.3, 1, 9, 1, RED.shade(-1));
        for (int i = -1; i <= 1; i += 2) r.box(i * 5.4 - 1.5, top - 12, -1, 3, 12, 2, 0, 0, i * 5, cloth.shade(-1)).over(i * 6.2 - 1.5, top - 13, -1, 3, 2, 2, .3, 0, 0, i * 5, RED);
        for (int i = 0; i < 4; i++) r.box(-1.6, top - 2.5 - i * 2, -1.5, 1, 1, 1, Coat.plate(BRASS));
        if (!good) r.box(1.5, top - 15, -1.7, 3, 3, 1, Coat.cloth(ramp(0x6E5E44)));
    }

    /** What it came in, and where it was. */
    private static void box(Model.Bone r) {
        Coat wood = Coat.wood(OAK);
        r.box(-8, 0, -6, 16, 1, 12, wood).box(-8, 1, 5, 16, 4, 1, wood).box(-8, 1, -6, 1, 3, 11, wood).box(7, 1, -6, 1, 5, 11, wood).box(-7, 1, -6, 9, 2, 1, wood);
        Coat straw = Coat.fur(ramp(0xC2A250));
        r.box(-7, 1, -5, 14, 1, 10, straw).box(-6, 2, 1, 4, 1, 3, straw).box(3, 2, -4, 3, 1, 4, straw);
    }
}
