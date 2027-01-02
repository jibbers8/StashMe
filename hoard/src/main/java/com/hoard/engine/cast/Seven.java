package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.fur;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.plate;
import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Coat.wood;
import static com.hoard.engine.model.Paint.NORTH;

/** Who sits down with Lord Fenn of an evening. They are all of one colour by now, and one of them has only powdered. */
final class Seven {
    private static final Coat DARK = leather(ramp(0x33302E)), BRASS = plate(ramp(0x8E8A58)), SILVER = plate(ramp(0xA9B6B8)), LEAD = Coat.flat(ramp(0x5E6670)), LINEN = cloth(ramp(0xC2C6B4, .8)), WEED = fur(ramp(0x4A6B38, .9));
    private static final int PALLID = 0xB9C0AA, GREEN = 0xA9B9A4, GREY = 0xB4B6B0;

    private Seven() {
    }

    /** Null if it is none of them. */
    static Person of(String who) {
        switch (who) {
            case "fenn.aunt": return aunt();
            case "fenn.bride": return bride();
            case "fenn.captain": return captain();
            case "fenn.fiddler": return fiddler();
            case "fenn.pedlar": return pedlar();
            case "fenn.steward": return steward();
            case "fenn.tides": return tides();
            default: return null;
        }
    }

    private static Guest done(Guest g) {
        g.glass(SILVER);
        g.stand(g.hang(1), g.hang(-1), 0);
        return g;
    }

    /** Lady Ottoline: eighty, upright, violet to the chin, and a fan. */
    private static Person aunt() {
        Guest g = new Guest("fenn.aunt", PALLID);
        Coat violet = cloth(ramp(0x4A2F58)), deep = cloth(ramp(0x33213F)), lace = cloth(ramp(0xD6D6C8, .8)), white = fur(ramp(0xD8DAD0, .7));
        g.shape(12.4, 7, 11, 4, 3, .4).legs(3, deep, DARK, 2).top(violet, deep).sleeves(violet, false).gown(violet.bottom(2, deep), 10);
        // A collar that has been starched every day of its life, and pearls.
        g.chestBone.over(-3.5, 0, -2, 7, 11, 4, .3, violet.on(NORTH, 2, 0, "ddd", "ddd", "ddd", "ddd", ".d.", ".d.").ink("d", 0x33213F)).over(-4, 9.6, -2.5, 8, 2, 5, .8, lace).over(-3, 11, -2, 6, 2, 4, .5, lace.shade(1));
        for (int i = -2; i <= 2; i++) g.chestBone.box(i * 1.1 - .5, 7.6 + Math.abs(i) * .7, -3.1, 1, 1, 1, Coat.flat(ramp(0xEDE9DC)));
        g.both("fore", b -> b.over(-1.5, -5, -1.5, 3, 2, 3, .8, lace));
        g.face(0x6A7A86, 0xB8BAB0, 3, 1, 2).set(-1, -1, -6).hair(white, 3, "33333333", "3______3").headBone.over(-3, 7.6, -3, 6, 3, 6, .2, white.shade(1)).box(-2, 10.4, -2, 4, 2, 4, white).box(-.5, 11, -2.8, 1, 1, 1, Coat.flat(ramp(0x7A4A90))).box(-5, 9.4, .5, 10, 1, 1, 0, 0, 14, SILVER);
        g.locks(white, 14, 4, 168);
        // Painted silk on five sticks.
        Model.Bone f = g.model.get("handL").bone("fan", 0, -.5, -1);
        for (int i = -2; i <= 2; i++) f.box(-.5 + i * 1.7, -.3, -8 + Math.abs(i) * .9, 2, 1, 6, 0, i * -14, 0, (i & 1) == 0 ? lace : cloth(ramp(0x7A4A90))).box(-.5 + i * .5, -.2, -3, 1, 1, 3, 0, i * -14, 0, wood(ramp(0x4A3A30)));
        g.fan = f.index;
        return done(g);
    }

    /** Miss Marsh, who was on her way to church by water. */
    private static Person bride() {
        Guest g = new Guest("fenn.bride", GREY);
        Coat white = cloth(ramp(0xDADCCF, .8)), thin = cloth(ramp(0xC2D2CA, .6)), red = fur(ramp(0x8E4A2A));
        g.shape(11.8, 6, 9, 3, 2, .2).legs(2, white, DARK, 2).top(white, white).sleeves(white, false).gown(white.bottom(1, LEAD), 9);
        g.chestBone.over(-3, 0, -1.5, 6, 7, 3, .35, white.shade(1).on(NORTH, 2, 1, "l", "ll", "l", "ll", "l").ink("l", 0xA9B6B8)).over(-3, 7, -1.5, 6, 2, 3, .7, thin);
        g.face(0x4E6E5A, 0x7A4428, 1, 1, 1).freckles().hair(red, 6, "33333333", "3_3333_3", "3______3");
        // Flowers that were fresh, and a veil with a fishing weight in every corner of it.
        for (int i = -2; i <= 2; i++) g.headBone.box(i * 1.7 - .5, 8 - Math.abs(i) * .3, -4.6 + Math.abs(i) * .5, 1, 1, 1, Coat.flat(ramp(i % 2 == 0 ? 0xE2DFC8 : 0xC7A0A8)));
        for (int way : new int[]{0, 34, -34}) {
            double a = Math.toRadians(way);
            Model.Bone[] l = g.loose(g.headBone, "veil" + (way + 90), Math.sin(a) * 3.6, 8.4, Math.cos(a) * 4, way, 3, 5, 120, 3);
            for (int i = 0; i < 3; i++) l[i].box(-2.5, -5.2, -.3, 5, 6, 1, thin.shade(i == 1 ? 0 : 1));
            l[2].box(-2.2, -6.2, -.5, 1, 1, 1, LEAD).box(-.2, -6.2, -.5, 1, 1, 1, LEAD.shade(1)).box(1.6, -6.2, -.5, 1, 1, 1, LEAD);
            g.lead();
        }
        // What the veil does not hold goes where it likes.
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone[] l = g.loose(g.headBone, i < 0 ? "curlA" : "curlB", i * 4.2, 5, -2.4, i * 80, 4, 3.4, 172, 13);
            for (int k = 0; k < 4; k++) l[k].box(-1, -3.6, -.5, k == 3 ? 1 : 2, 4, 1, red.shade(k % 2));
        }
        return done(g);
    }

    /** Captain Wade, who held the dyke, until somebody let go of a pike on the other side of it. */
    private static Person captain() {
        Guest g = new Guest("fenn.captain", GREEN);
        Coat rust = plate(ramp(0x7C8078)).patches(5, true, Coat.flat(ramp(0x8E5A38))), buff = leather(ramp(0x8A7A52)), hose = cloth(ramp(0x3A4A44)), grey = fur(ramp(0x868A82, .8)), sash = cloth(ramp(0x7A2F2A));
        g.shape(13.5, 9, 11, 5, 4, .6).legs(4, hose, DARK, 6).top(buff, hose).sleeves(buff, false).gown(buff.torn(1), 7).belt(DARK, 0x8E8A58);
        g.chestBone.over(-4.5, 1, -2.5, 9, 9, 5, .5, rust).over(-2, 10, -1.5, 4, 2, 3, .5, rust.shade(1)).box(-4.4, 1, -3.5, 2, 11, 1, 0, 0, -38, sash);
        // Where it went in, under the collar on the right. He has had it mended twice.
        g.chestBone.box(1.4, 8, -3.35, 2, 3, 1, Coat.flat(ramp(0x1C1214))).box(1, 7.6, -3.2, 1, 1, 1, sash.shade(-1)).box(3.2, 10.4, -3.2, 1, 1, 1, sash.shade(-1));
        g.both("arm", b -> b.over(-2, -.5, -2, 4, 3, 4, .5, rust.shade(1)));
        g.face(0x5E6E5E, 0x6E726A, 2, 2, 3).hair(grey, 4, "33333333", "3__33__3").beard(grey, 5, 3, true);
        g.headBone.box(-4.4, 1.7, -5.8, 4, 1, 1, 0, 0, 12, grey.shade(1)).box(.4, 1.7, -5.8, 4, 1, 1, 0, 0, -12, grey.shade(1));
        g.locks(grey, 11, 4, 165);
        for (int i = 0; i < 2; i++) {
            Model.Bone[] l = g.loose(g.hipBone, "sash" + i, -4.6, 2, 1 + i, -70, 3, 4, 130 - i * 24, 14);
            for (int k = 0; k < 3; k++) l[k].box(-1, -4.2, -.5, 2, 5, 1, k == 2 ? sash.torn(2) : sash);
        }
        return done(g);
    }

    /** Jem, who played at weddings. All elbows. */
    private static Person fiddler() {
        Guest g = new Guest("fenn.fiddler", PALLID);
        Coat green = cloth(ramp(0x4E6A3E)).patches(5, true, cloth(ramp(0x7A6A34))), hose = cloth(ramp(0x5A4A3A)), ginger = fur(ramp(0xA85E30)), scarf = cloth(ramp(0xB8862E));
        g.shape(14.4, 6, 10, 4, 3, 1.4).legs(2, hose, DARK, 4).top(LINEN, hose).sleeves(green, false).gown(green.torn(1), 8);
        g.chestBone.over(-3, 0, -2, 6, 10, 4, .5, green.on(NORTH, 2, 0, "ww", "ww", "ww", "ww", "ww", "ww").ink("w", 0xC2C6B4)).over(-2.5, 9, -2, 5, 2, 4, .7, scarf);
        g.face(0x6A7A4A, 0x8A4E28, 1, 1, 3).set(1, 0, 8).freckles().hair(ginger, 3, "33333333", "33_33_33", "3______3");
        g.locks(ginger, 11, 3, 162);
        Model.Bone[] l = g.loose(g.chestBone, "scarf", -2.6, 10, 1.6, -30, 4, 4, 165, 16);
        for (int k = 0; k < 4; k++) l[k].box(-1.5, -4.2, -.5, 3, 5, 1, k == 3 ? scarf.band(0, 1, cloth(ramp(0x7A2F2A))).torn(2) : scarf.shade(k % 2));
        // On his back, in the warm.
        Coat red = wood(ramp(0x7A3E20));
        g.chestBone.box(-2, 1, 2.6, 5, 4, 2, 0, 0, 24, red).box(-1.6, 4.4, 2.6, 4, 3, 2, 0, 0, 24, red.shade(-1)).box(-3, 7, 3, 1, 8, 1, 0, 0, 24, Coat.flat(ramp(0x2A211C)));
        return done(g);
    }

    /** Mother Corrie, and as much of her shop as she could carry. */
    private static Person pedlar() {
        Guest g = new Guest("fenn.pedlar", GREEN);
        Coat brown = cloth(ramp(0x6A4E3A)).patches(4, true, cloth(ramp(0x54503A))), shawl = cloth(ramp(0xA0482E)), grey = fur(ramp(0x9A9A90, .8)), kerchief = cloth(ramp(0xB8A24A));
        g.shape(11, 9, 9, 6, 4, 1.8).legs(4, brown.shade(-1), DARK, 3).top(brown, brown).sleeves(brown, true).gown(brown.torn(1), 8).apron(LINEN.patches(5, true, brown), 7, 6, 0);
        g.chestBone.over(-4.5, 5, -3, 9, 4, 6, .7, shawl).over(-2, 2, -3, 4, 4, 1, .7, shawl.shade(-1).torn(1));
        g.face(0x4A4030, 0x8A8A80, 3, 2, 3).set(1, 1, 4).hair(grey, 2, "3______3").headBone.over(-4, 5, -4.5, 8, 4, 8, .6, kerchief.ink("r", 0x8E3A2A).on(NORTH, 1, 1, "r..r..", "..r..r")).box(-1, -1.2, -4.8, 2, 1, 1, kerchief.shade(-1));
        // The one eye shuts when it feels like it.
        Model.Bone w = g.headBone.bone("wink", 2, 4, -4.7).joined();
        w.over(-1, -1, 0, 2, 1, 1, .12, g.skin.shade(-1));
        g.wink = w.index;
        // A frame on her back with all there is on it, and everything that is light enough stands up from it.
        g.chestBone.box(-4, -1, 3.6, 8, 10, 3, wood(ramp(0x5E4A38))).box(-3, 9, 3.8, 6, 3, 3, shawl.shade(-2)).box(-5, 3, 4, 1, 3, 3, SILVER).box(4, 4, 4, 1, 3, 3, BRASS);
        int[] colours = {0xB8862E, 0x7A4A90, 0xA0482E, 0x5A8A7A};
        for (int i = 0; i < 4; i++) {
            Coat c = cloth(ramp(colours[i]));
            Model.Bone[] l = g.loose(g.chestBone, "ribbon" + i, -3 + i * 2, 11, 6, (i - 1.5) * 24, 3, 3.6 + i % 2, 170 - i * 7, 15);
            for (int k = 0; k < 3; k++) l[k].box(-.5, -4.6, -.5, 1, 5, 1, k == 2 ? c.torn(1) : c);
        }
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone[] l = g.loose(g.headBone, i < 0 ? "wispA" : "wispB", i * 4.3, 4, -2, i * 90, 2, 3, 150, 12);
            for (int k = 0; k < 2; k++) l[k].box(-.5, -3.4, -.5, 1, 4, 1, grey.shade(k));
        }
        return done(g);
    }

    /** Mr. Purslow, who has carved at this table for thirty years, and for nine of them nothing much. */
    private static Person steward() {
        Guest g = new Guest("fenn.steward", GREY);
        Coat black = cloth(ramp(0x26302E)), grey = fur(ramp(0x6E726E)), white = cloth(ramp(0xD2D6C8, .8));
        g.shape(13.8, 8, 11, 5, 3, 1).legs(3, black, DARK, 2).top(white, black).sleeves(black, false).gown(black, 9).belt(DARK, 0xA9B6B8);
        g.chestBone.over(-4, 0, -2.5, 8, 11, 5, .35, black.on(NORTH, 2, 0, "wwww", "wwww", ".ww.", ".ww.", ".ww.", ".ww.", ".ww.", ".ww.", ".ww.", ".ww.").ink("w", 0xD2D6C8)).over(-2.5, 10, -2, 5, 1, 4, .5, white);
        g.chestBone.box(-3.6, 1.4, -3.2, 3, 1, 1, 0, 0, -12, SILVER).box(-.6, 1.2, -3.2, 3, 1, 1, 0, 0, 12, SILVER);
        g.both("hand", b -> b.over(-1.5, -1.5, -1.5, 3, 3, 3, .2, white));
        g.face(0x6A6E70, 0x6E726E, 2, 1, 4).set(-1, -1, 4).headBone.over(-4, 1.4, .5, 8, 4, 3, .3, grey).box(-4.5, 1, -2, 1, 4, 3, grey).box(3.5, 1, -2, 1, 4, 3, grey).over(-4, 7, -4.5, 8, 1, 8, .05, g.skin.shade(1));
        // Combed over, every morning. It does not stay.
        for (int i = 0; i < 4; i++) {
            Model.Bone[] l = g.loose(g.headBone, "comb" + i, -3.6, 6.8, -2.4 + i * 1.6, -90, 3, 3, 172 - i * 6, 12);
            for (int k = 0; k < 3; k++) l[k].box(-.5, -3.2, -.5, 1, 4, 1, grey.shade(k));
        }
        // A cloth for his arm, and that does not stay either.
        for (int i = 0; i < 2; i++) {
            Model.Bone[] l = g.loose(g.chestBone, "tail" + i, i * 4 - 2, 1, 3.2, i * 20 - 10, 3, 3.6, 105, 10);
            for (int k = 0; k < 3; k++) l[k].box(-1.5, -4, -.5, 3, 5, 1, black.shade(k - 1));
        }
        Model.Bone[] l = g.loose(g.model.get("foreL"), "napkin", 0, -3, 0, 0, 2, 4, 150, 14);
        for (int k = 0; k < 2; k++) l[k].box(-1.5, -4.2, -.5, 3, 5, 1, white.shade(k));
        return done(g);
    }

    /** Doctor Hobday, who reckoned the tides. He was two days out. */
    private static Person tides() {
        Guest g = new Guest("fenn.tides", PALLID);
        Coat blue = cloth(ramp(0x2F3E5E)), white = fur(ramp(0xCED2C8, .7)), felt = cloth(ramp(0x2A3348));
        g.shape(12.6, 7, 11, 4, 3, 1.6).legs(3, blue.shade(-1), DARK, 2).top(blue, blue).sleeves(blue, false).gown(blue.bottom(1, BRASS), 10);
        g.chestBone.over(-3.5, 0, -2, 7, 11, 4, .4, blue.on(NORTH, 1, 1, "b...b", "..b..", "b...b", "..b..", "b...b", "..b..", "b...b").ink("b", 0xA8A468)).over(-3, 9.6, -2, 6, 2, 4, .6, LINEN);
        g.face(0x56626E, 0xA8ACA2, 3, 2, 2).hair(white, 4, "3______3", "3______3");
        // Two rounds of glass and something to hold them on.
        for (int i = -1; i <= 1; i += 2) g.headBone.front(i > 0 ? .4 : -3.4, 2.4, -5.6, 1, BRASS.ink("g", 0x30CFE8E0), "...", ".g.", "...");
        g.headBone.box(-.5, 3.6, -5.5, 1, 1, 1, BRASS);
        g.locks(white, 11, 3, 165);
        // His beard has gone over his shoulder to see what is behind him.
        for (int i = -1; i <= 1; i++) {
            Model.Bone[] l = g.loose(g.headBone, "beard" + (i + 1), i * 1.8, .2, -4.8, 180 - i * 30, 3, 3.4, 118 + i * 14, 11);
            for (int k = 0; k < 3; k++) l[k].box(-1, -3.8, -.5, 2, 5, 1, k == 2 ? white.torn(2) : white.shade(k));
        }
        // And his hat is on a string.
        Model.Bone h = g.headBone.bone("hat", 0, 8, 0).joined();
        h.box(-5.5, 0, -5.5, 11, 1, 11, felt).box(-3.5, 1, -3.5, 7, 5, 7, felt.shade(1)).over(-3.5, 1, -3.5, 7, 1, 7, .3, BRASS).box(-.5, -7, 3.4, 1, 7, 1, LINEN);
        g.hat = h.index;
        return done(g);
    }
}
