package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Coat.wood;

/**
 * People seen from the road and not spoken to, at something of their own that was going on before we came: "lantern", "sentry", "fisher",
 * "washer", "pedlar", "thief". Each has one line that can be read as a black shape sixty blocks off.
 */
final class Folk extends Person {
    private static final int WALKS = 0, FISHES = 1, WASHES = 2;
    private static final Coat LINEN = cloth(ramp(0xD8C8A0)), DARK = leather(ramp(0x4A3628)), BRASS = Coat.plate(ramp(0xBC8C3A)), STEEL = Coat.plate(ramp(0x8A9098));
    private int at;
    private int boot = -1, rod = -1, line, bites;

    private Folk(String name, int flesh) {
        super(name, flesh);
    }

    /** Null if it is none of them. */
    static Role seen(String who) {
        switch (who) {
            case "lantern": return lantern();
            case "sentry": return sentry();
            case "fisher": return fisher();
            case "washer": return washer();
            case "pedlar": return pedlar();
            case "thief": return thief();
            default: return null;
        }
    }

    /** Going home late along the wall, with a long coat and the light held out in front. */
    private static Role lantern() {
        Folk p = new Folk("lantern", FAIR);
        Coat coat = cloth(ramp(0x4E4A5E)), hose = cloth(ramp(0x5A4A3C));
        p.hunch = 7;
        p.restless = .6f;
        p.shape(12, 8, 10, 5, 4, .6).legs(3, hose, DARK, 5).top(LINEN, hose).sleeves(coat, false).gown(coat.bottom(1, coat.shade(-1)).torn(1), 9);
        p.chestBone.over(-4, -1, -2.5, 8, 11, 5, .45, coat).over(-4, 7.4, -2.5, 8, 3, 5, .8, cloth(ramp(0xA8492E)));
        p.chestBone.box(1, 1, 2.8, 2, 7, 1, 0, 0, -14, cloth(ramp(0xA8492E)).torn(1));
        p.face(0x3E3020, 0x6B4028, 2, 2, 2);
        p.headBone.over(-5.5, 5.6, -6, 11, 1, 11, .1, DARK).over(-4, 6.6, -4.5, 8, 3, 8, .15, DARK).box(-3, 9.6, -3, 5, 2, 6, 0, 0, 12, DARK.shade(1));
        Model.Bone l = p.model.get("handL").bone("lantern", 0, -1, 0);
        l.box(-.5, -2, -.5, 1, 2, 1, STEEL).box(-2, -3, -2, 4, 1, 4, BRASS).box(-1.5, -7, -1.5, 3, 4, 3, Coat.glow(0xFFC46A, 200)).box(-2, -8, -2, 4, 1, 4, BRASS);
        for (int i = 0; i < 4; i++) l.box(i % 2 == 0 ? -2 : 1, -7, i < 2 ? -2 : 1, 1, 4, 1, BRASS);
        p.model.mark("light", l, 0, -5, 0);
        p.stand(p.hang(1), p.at(-5.4, 6.4, -8.4, 0, 10, 0, 0), -1);
        p.dangle("lanternL", 0, -6, 0, 24, 2.2, 320, 50);
        // Holds it up, looks along the road behind, thinks better of it.
        return p.works(4.2, .6, "handL@ -4.6 11.5 -8 0 30 0 | chest 4 0 0 | head 8 0 0", 1.3, "handL@ -8.6 11 -5 40 20 0 | chest 4 34 0 | head 6 40 0", 2.7, "handL@ -8.8 11 -4.6 44 20 0 | chest 4 36 0 | head 2 46 0", 3.3, "handL@ -5 8 -8 0 10 0 | chest -4 0 0 | head -4 0 6");
    }

    /** Off the wall at last, with his spear asleep on his shoulder. */
    private static Role sentry() {
        Folk p = new Folk("sentry", TAN);
        Coat wool = cloth(ramp(0x2C437E, .95)), mail = Coat.mail(ramp(0x7E848C)), hose = cloth(ramp(0x4E4A44));
        p.restless = .7f;
        p.shape(12.5, 8, 10, 5, 4, .7).legs(4, hose, DARK, 5).top(mail, hose).sleeves(mail, false);
        p.chestBone.over(-4, 0, -2.5, 8, 10, 5, .5, wool.ink("fgw", 0xE8902E, 0xFFE39A, 0xF0DDA8).on(Paint.NORTH, 2, 1, "..f.", ".fgf", "..g.", ".www", ".www", ".www"));
        p.gown(wool.bottom(1, BRASS), 7).belt(DARK, 0xBC8C3A);
        p.face(0x4A3A2A, 0xA8562A, 1, 2, 2).beard(cloth(ramp(0xA8562A)), 5, 2, true);
        p.headBone.over(-4, 1, -2, 8, 5, 6, .4, mail).over(-4, 5.6, -4.5, 8, 3, 8, .5, STEEL).over(-5.5, 5.6, -6, 11, 1, 11, .2, STEEL.shade(1)).over(-2.5, 8.6, -3, 5, 1, 5, .3, STEEL.shade(1));
        Model.Bone s = p.model.get("handR").bone("spear", 0, 0, 0);
        s.box(-.5, -.5, -27, 1, 1, 36, Coat.shaft(ramp(0x7A5A3E))).cut(-.5, -1.5, -34, 1, STEEL.ink("5", 0xD8DDDC), "  .....", "55555555", "  .....").box(-1, -1, -28, 2, 2, 2, BRASS);
        // His dinner went up in this, tied to the end of it.
        Model.Bone b = s.bone("bundle", 0, -.5, -22);
        b.box(-.5, -3, -.5, 1, 3, 1, LINEN.shade(-1)).box(-2.5, -7, -2.5, 5, 4, 5, LINEN.ink("r", 0xA8302E).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> ramp((u + v) % 2 == 0 ? 0xB0443A : 0xD8C8A0)[3])).box(-1.5, -3.4, -.5, 3, 1, 1, cloth(ramp(0xB0443A)));
        p.swing = 1.2f;
        p.stand(p.at(4.6, 5, -5.6, 188, 38, 0, 24), p.hang(-1), 1);
        p.dangle("bundleR", 0, -5, 0, 20, 2.4, 320, 90);
        // A yawn that starts at his boots.
        return p.works(3.4, .7, "chest 10 0 0 | head 12 0 0 | jaw -20 0 0 | handL@ -3 8 -5 -60 60 0", 1.7, "chest 14 0 0 | chest+ 0 .6 0 | head 18 0 4 | jaw -34 0 0 | handL@ -1.6 12.6 -7 -70 60 0", 2.2, "chest 4 0 0 | head 4 0 0 | jaw -6 0 0 | handL@ -2 12 -7 -70 60 0", 2.5, "head -4 20 0 | jaw 0 0 0", 2.75, "head -4 -20 0", 3, "head 0 0 0");
    }

    /**
     * On the bank with his feet over it and his hat over his eyes. The line goes into the water a long way out and a little below him.
     * "bite" is what everybody has been waiting for; it is a boot.
     */
    private static Role fisher() {
        Folk p = new Folk("fisher", BROWN);
        p.at = FISHES;
        Coat shirt = cloth(ramp(0x5E7078)), hose = cloth(ramp(0x7A6A4A)), straw = Coat.mail(ramp(0xC8A050));
        p.hunch = 4;
        p.restless = .2f;
        p.shape(11.5, 8, 10, 5, 4, 1).legs(4, hose, p.skin, 0).top(shirt, hose).sleeves(shirt, true).belt(DARK, 0xBC8C3A);
        for (int i = -1; i <= 1; i += 2) p.chestBone.over(i * 2.5 - .5, 0, -2.5, 1, 10, 5, .4, leather(ramp(0x6E4A2E)));
        p.face(0x3E5A6A, 0x98948C, Person.WEATHERED, 2, 2).beard(cloth(ramp(0xC8C2B4)), 6, 3, true);
        p.headBone.over(-6.5, 5, -7, 13, 1, 13, 0, straw.shade(-1).torn(1)).over(-4, 6, -4.5, 8, 3, 8, .2, straw).over(-4, 6, -4.5, 8, 1, 8, .35, cloth(ramp(0xA8492E)));
        // What he has caught so far, beside him.
        Model.Bone k = p.model.root("creel", -11, 0, 1);
        k.box(-3, 0, -3, 6, 6, 6, Coat.mail(ramp(0xA88A54))).over(-3, 5, -3, 6, 1, 6, .4, Coat.mail(ramp(0xA88A54)).shade(1)).box(-1, 6.4, -1, 2, 1, 2, wood(ramp(0x7A5A38)));
        Model.Bone r = p.model.get("handR").bone("rod", 0, 0, 0);
        r.box(-.5, -.5, -18, 1, 1, 24, Coat.shaft(ramp(0x9A7A4E))).over(-.5, -.5, -34, 1, 1, 16, -.15, Coat.shaft(ramp(0xB89A64))).over(-.5, -.5, -44, 1, 1, 10, -.28, Coat.shaft(ramp(0xD8C08A)));
        Model.Bone l = r.bone("line", 0, 0, -43.8);
        l.over(-.5, -46, -.5, 1, 46, 1, -.4, Coat.flat(ramp(0xE8E4D8)));
        Coat hide = leather(ramp(0x5C4234));
        l.bone("float", 0, -42, 0).box(-1, -1, -1, 2, 2, 2, Coat.flat(ramp(0xC8402E)).bottom(1, Coat.flat(ramp(0xE8E4D8))));
        l.bone("boot", 0, -45, 0).turned(0, 90, 0).box(-2, -6, -1.5, 3, 6, 3, hide).box(-2, -8, -1.5, 3, 2, 6, hide.shade(-1)).over(-2, -1.5, -1.5, 3, 2, 3, .4, hide.shade(1)).box(-1.2, -9.4, .4, 1, 2, 1, Coat.flat(ramp(0x5E8A4E)));
        p.model.mark("line", l, 0, -44, 0);
        p.stand(p.at(3.4, 3.2, -6, 6, 34, 0, 0), p.at(-1.4, 4.4, -5, -50, 0, 0, 0), 1);
        p.twoHands("rodR", 0, 0, 5, 0);
        p.rod = p.model.get("rodR").index;
        p.line = l.index;
        p.boot = p.model.get("bootR").index;
        p.bites = p.dial("boot");
        p.act(new Act("bite", 9, 9, 9, 0, 0)).holds(.1, .8)
                .key(.12, 'i', "rodR -9 0 0 | #grip 1").key(.3, "rodR 0 0 0 | head 0 0 0 | #grip 1").key(.7, 'l', "rodR 0 0 0 | head 14 0 0 | #grip 1").key(.8, 'i', "rodR -14 0 0 | chest -4 0 0 | hip+ 0 0 -.6 | #grip 1").key(.95, "rodR -4 0 0 | chest 0 0 0 | #grip 1")
                .key(1.2, 'o', "handR@ 3 7 -5.4 6 66 0 | chest 12 0 0 | head 4 0 0 | rodR -12 0 0 | #grip 1").key(1.7, "handR@ 3 6 -6 6 54 0 | chest 6 0 0 | rodR -18 0 0 | #grip 1").key(2.1, "handR@ 3 7.4 -5 6 68 0 | chest 15 0 0 | rodR -10 0 0 | #grip 1 | #boot 0").key(2.14, 'l', "#boot 1 | #grip 1")
                .key(2.6, 'o', "handR@ 3 9.4 -4.6 6 84 0 | chest 12 0 0 | head 0 0 0 | rodR 0 0 0 | #boot 1 | #grip 1").key(3.4, "chest 8 0 0 | head 12 0 0 | #boot 1 | #grip 1").key(4.6, 'l', "handR@ 3 9.4 -4.6 6 84 0 | chest 8 0 0 | head 12 0 0 | #boot 1 | #grip 1")
                // A long look at it. A longer one at his own feet.
                .key(5.2, "head -34 0 0 | chest -2 0 0 | #boot 1 | #grip 1").key(6.1, 'l', "head -34 0 0 | chest -2 0 0 | #boot 1 | #grip 1").key(6.6, "head 12 0 0 | chest 8 0 0 | #boot 1 | #grip 1").key(7.1, 'l', "head 12 0 8 | chest 8 0 0 | handR@ 3 9.4 -4.6 6 84 0 | #boot 1 | #grip 1")
                .key(8.1, "handR@ 3.4 3.2 -6 6 34 0 | chest 0 0 0 | head 0 0 0 | #boot 1 | #grip 1").key(8.14, 'l', "#boot 0 | #grip 1");
        return p.works(4, .8, "head -8 0 0", 1.6, "head -12 0 4 | chest -3 0 0", 2.6, "head -14 0 6 | chest -4 0 0", 2.8, "head 6 0 0 | chest 2 0 0", 3.4, "head 0 0 0");
    }

    /** On her knees at the water, beating sheets as if they were somebody. Seen long before she is heard. */
    private static Role washer() {
        Folk p = new Folk("washer", FAIR);
        p.at = WASHES;
        Coat dress = cloth(ramp(0x4E6478)), apron = LINEN.shade(1), red = cloth(ramp(0xB0443A)).ink("w", 0xE8DCC0);
        Coat scarf = red.on(Paint.UP, 0, 0, "w...w...", "........", "..w...w.", "........", "w...w...", "........", "..w...w.").on(Paint.NORTH, 0, 1, "..w...w.");
        for (int side : new int[]{Paint.EAST, Paint.WEST, Paint.SOUTH}) scarf = scarf.on(side, 0, 1, "..w...w.", "........", "w...w...");
        p.hunch = 14;
        p.restless = .4f;
        p.shape(12, 8, 10, 6, 4, .6).legs(3, LINEN, DARK, 2).top(LINEN, dress).sleeves(LINEN, true);
        p.chestBone.over(-4, 0, -3, 8, 8, 6, .35, cloth(ramp(0x8A4A38)).on(Paint.NORTH, 3, 0, "11", "", "11", "", "11"));
        p.gown(dress, 7).apron(apron, 7, 7, 0);
        p.face(0x4A5E3A, 0x7C6650, 2, 1, 2).headBone.over(-4, 6.2, -4.5, 8, 3, 8, .5, scarf).over(-4, 1, -.4, 8, 5, 4, .45, scarf.shade(-1)).box(-1, 1, 3.8, 3, 4, 2, 0, 0, 16, scarf.torn(1));
        Model.Bone stone = p.model.root("stone", 0, 0, -15);
        stone.box(-5, 0, -3, 10, 3, 6, Coat.rock(ramp(0x7E7C78))).over(-4, 2.4, -3.4, 8, 1, 7, .2, LINEN.shade(1)).box(-3.4, -1, -4, 7, 4, 1, LINEN.torn(1));
        // The clean ones on one side, and what there is still to do on the other.
        Model.Bone b = p.model.root("basket", 13, 0, -2);
        b.box(-4, 0, -4, 8, 5, 8, Coat.mail(ramp(0xB08A4A))).over(-4, 4, -4, 8, 1, 8, .4, wood(ramp(0x9A7A4E))).box(-3, 4.4, -3, 6, 3, 5, LINEN.shade(1)).box(-1, 6, -2, 4, 3, 4, 0, 20, 0, cloth(ramp(0xA8492E))).box(-3.6, 2.4, -5, 3, 4, 1, LINEN.torn(1));
        Model.Bone d = p.model.get("handR").bone("paddle", 0, 0, 0);
        d.box(-.5, -.5, -5, 1, 1, 7, wood(ramp(0x7A5A38))).box(-2, -.5, -13, 4, 1, 8, wood(ramp(0xA88254)));
        p.model.mark("tip", d, 0, 0, -10);
        p.stand(p.at(4.4, 2, -7, -10, 0, 0, 0), p.at(-2.4, -1, -9, -20, -10, 0, 0), 1);
        return p.works(3.2, .5, "chest 18 0 0 | head 10 0 0 | handR@ 6 0 -3 -30 -10 0 | handL@ -3 3 -6 -40 10 0", 1.2, "chest 20 0 0 | head 10 0 8 | handL@ -2 12.4 -6 -70 60 0", 1.6, "head 12 0 -6 | handL@ -3.4 13 -5.4 -70 60 0", 2.4, "chest 14 0 0 | head 14 24 0 | handL@ -5 1 0 -40 -20 0");
    }

    /** A hat, and under the hat everything there is to buy between here and the sea. */
    private static Role pedlar() {
        Folk p = new Folk("pedlar", TAN);
        Coat coat = cloth(ramp(0x7A5A2E)), hose = cloth(ramp(0x4E5E4A)), pack = leather(ramp(0x8A5E38)), felt = cloth(ramp(0x4E6A4A)), red = cloth(ramp(0xA8382E)), blue = cloth(ramp(0x3E5E86));
        p.hunch = 13;
        p.restless = 1.1f;
        p.shape(11.5, 8, 10, 5, 4, .8).legs(3, hose, DARK, 4).top(LINEN, hose).sleeves(coat, false).belt(DARK, 0xBC8C3A);
        p.chestBone.over(-4, -1, -2.5, 8, 11, 5, .4, coat.on(Paint.NORTH, 3, 0, "__", "__", "__", "__", "b_", "..", "b.", "..", "b.").ink("b", 0xBC8C3A)).over(-4, 8, -2.5, 8, 2, 5, .7, red);
        p.gown(coat.shade(-1).torn(1), 5);
        p.face(0x3E5A3A, 0x6B4028, 2, 3, 2).beard(cloth(ramp(0x6B4028)), 6, 5, true);
        p.headBone.over(-6.5, 5.8, -7, 13, 1, 13, .1, felt.shade(-1)).over(-4, 6.8, -4.5, 8, 3, 8, .2, felt).over(-4, 6.8, -4.5, 8, 1, 8, .35, red).box(-3, 9.8, -3, 6, 2, 6, -8, 0, 0, felt.shade(1));
        p.headBone.box(4, 7.4, -1, 1, 7, 2, 24, 0, -22, Coat.fur(ramp(0xE8E0C8)).top(3, red));
        // Taller than he is. The straps, the box, the rolls across it, and what would not go in.
        Model.Bone b = p.chestBone.bone("pack", 0, 6, 3);
        b.box(-5, -8, 0, 10, 14, 7, pack.on(Paint.SOUTH, 2, 3, "111111", "1....1", "1.kk.1", "1....1", "111111").ink("k", 0xBC8C3A)).over(-5, 3, 0, 10, 3, 7, .4, pack.shade(1)).over(-5, -5, 0, 10, 1, 7, .3, DARK);
        b.box(-7, 6.4, .6, 14, 4, 4, blue.side(Paint.EAST, ramp4(0x3E5E86)).side(Paint.WEST, ramp4(0x3E5E86))).over(-4, 6.4, .6, 1, 4, 4, .3, DARK).over(3, 6.4, .6, 1, 4, 4, .3, DARK).box(-6, 10.4, 1.2, 12, 3, 3, red).box(-3, 13.4, 1, 6, 3, 4, 0, 10, 0, Coat.mail(ramp(0xB08A4A)));
        b.box(4, 2, 2, 1, 14, 1, 0, 0, -9, Coat.shaft(ramp(0x9A7A4E))).box(5.6, 14.6, 1, 3, 3, 3, 0, 0, -9, Coat.mail(ramp(0xD8B860)));
        for (int i = -1; i <= 1; i += 2) p.chestBone.over(i * 3 - 1, 1, -2.5, 2, 9, 5, .75, DARK);
        b.bone("pan", -5.6, 1, 4).box(-.5, -3, -.5, 1, 3, 1, STEEL.shade(-1)).box(-1, -8, -2.5, 1, 5, 5, Coat.plate(ramp(0xB86A3A)));
        b.bone("kettle", 5.8, -2, 3).box(-.5, -2, -.5, 1, 2, 1, STEEL.shade(-1)).box(-1.5, -6, -2, 3, 4, 4, Coat.plate(ramp(0x5E6468))).box(-.5, -4.6, -4, 1, 1, 2, STEEL);
        b.bone("lamp", 2, -8, 4).box(-.5, -1, -.5, 1, 1, 1, STEEL).box(-1.5, -5, -1.5, 3, 4, 3, BRASS.on(Paint.SOUTH, 1, 1, "g", "g").ink("g", 0xFFD88A));
        p.stand(p.hang(1), p.hang(-1), 0);
        p.dangle("pack", 0, 8, 6, 260, 12, 0, 7);
        p.dangle("pan", 0, -5, 0, 20, 2, 320, 60);
        p.dangle("kettle", 0, -4, 0, 20, 2, 320, 60);
        p.dangle("lamp", 0, -3, 0, 20, 2, 320, 60);
        // Reason has failed.
        p.act(new Act("kick", 9, 9, 3.3, 0, 0)).holds(.1, .3)
                .key(.35, "hip 0 -10 0 | hip+ -1.4 -.6 1.4 | chest 10 -10 0 | footR@ 0 3 6 0 -40 | handR@ 7 4 2 20 0 0 | handL@ -7 6 -4 20 20 0")
                .key(.47, 'i', "hip 10 6 0 | hip+ -1.4 0 -.6 | chest 4 8 0 | footR@ 0 5 -10 0 10 | handR@ 7 3 4 0 -20 0 | jaw -10 0 0").key(.56, 'l', "footR@ 0 5 -9.6 0 16 | hip 10 6 0 | jaw -10 0 0")
                // And the wheel was harder.
                .key(.85, 'o', "hip 0 8 0 | hip+ -1.6 .4 .6 | chest -22 0 0 | head 18 0 0 | jaw -34 0 0 | footR@ -1 8 -6 0 20 | handR@ 2.4 -1.6 -8 30 -30 0 | handL@ -1 -1.6 -8 -30 -30 0")
                .key(1.1, 'o', "hip+ -1.6 2.4 .2 | footL@ 0 2.4 0 | footR@ -1 10 -6 0 20 | head 20 0 10 | jaw -26 0 0").key(1.28, 'i', "hip+ -1.6 -.8 0 | footL@ 0 0 0 | footR@ -1 7 -6 0 20 | head 10 0 0 | jaw -34 0 0")
                .key(1.5, 'o', "hip+ -1.6 2.2 0 | footL@ 0 2.2 0 | footR@ -1 10 -6 0 20 | head 20 0 -10 | jaw -20 0 0").key(1.68, 'i', "hip+ -1.6 -.8 0 | footL@ 0 0 0 | footR@ -1 7 -6 0 20 | head 10 0 0 | jaw -30 0 0")
                .key(1.9, 'o', "hip+ -1.6 1.6 0 | footL@ 0 1.6 0 | footR@ -1 9 -6 0 20 | head 18 0 8 | jaw -14 0 0").key(2.06, 'i', "hip+ -1.4 -.6 0 | footL@ 0 0 0 | footR@ -1 6 -5 0 16 | handR@ 2.4 -1.6 -8 30 -30 0 | handL@ -1 -1.6 -8 -30 -30 0 | jaw -6 0 0")
                .key(2.5, "hip 0 0 0 | hip+ 0 -.4 0 | chest 2 0 0 | head -10 14 8 | jaw 0 0 0 | footR@ 0 0 -1.4 | handR@ 6 .6 -1 -50 -20 0 | handL@ -6 .6 -1 50 -20 0").key(2.95, 's', "chest -4 0 0 | head -16 14 8");
        return p.works(3.2, .6, "chest 8 0 0 | head 14 0 0 | handR@ 2 14 -6 40 60 0", 1.4, "chest 10 0 0 | head 16 20 0 | handR@ 2 14 -6 40 60 0", 2.4, "chest -6 0 0 | head -10 -14 0 | handR@ 6 1 -1 -50 -20 0");
    }

    /** Somebody else's purse, in a sack that says so, and his eyes on what is behind him. */
    private static Role thief() {
        Folk p = new Folk("thief", PALE);
        Coat coat = cloth(ramp(0x3E4A44)), hose = cloth(ramp(0x4A3E4E)), sack = cloth(ramp(0xB89A64)), hood = cloth(ramp(0x6E3A34));
        p.hunch = 10;
        p.runHunch = 24;
        p.restless = 2;
        p.walkSpeed = 1.6f;
        p.swing = 1.4f;
        p.runSwing = 2;
        p.shape(12, 7, 9, 4, 3, .8).legs(3, hose, DARK, 3).top(coat, hose).sleeves(coat, false).belt(DARK, 0xBC8C3A);
        p.chestBone.over(-3.5, -1, -2, 7, 10, 4, .4, coat.shade(-1).torn(2));
        p.face(0x2E221A, 0x35302F, 1, 2, 2);
        // A mask that hides everything but who he is.
        p.headBone.over(-4, 2.6, -4.6, 8, 3, 1, .1, cloth(ramp(0x2A2630)).ink("we", 0xF2EEE2, 0x14100E).on(Paint.NORTH, 0, 0, ".we..ew.", ".we..ew.", "........")).over(-4, 1, -3.4, 8, 8, 7, .5, hood).box(-1.5, 6, 3.4, 3, 3, 3, -30, 0, 0, hood.shade(-1));
        Model.Bone b = p.model.get("handR").bone("sack", 0, 0, 0);
        b.box(-1, -1, -4, 2, 2, 4, sack.shade(-1)).box(-3.5, -5, -12, 7, 8, 8, sack.ink("c", 0x8A5A2A).on(Paint.UP, 1, 1, ".ccc.", "cc...", "cc...", ".ccc.")).box(-2.5, -6, -11, 5, 1, 6, sack.shade(-1)).box(-2.5, 3, -11, 5, 1, 6, sack.shade(1)).over(-1, -1, -4.6, 2, 2, 1, .4, cloth(ramp(0xA8382E)));
        p.stand(p.at(3.4, 7, -4.4, 190, 6, 0, 24), p.hang(-1), 1);
        p.dangle("sackR", 0, 0, -8, 90, 5, 260, 24);
        // Under his arm, behind him, and into the sack, to see if it is still there.
        return p.works(3, .5, "head 0 70 0 | chest 0 20 0", 1.1, "head 0 70 0 | chest 0 20 0", 1.5, "head -4 -60 0 | chest 0 -18 0", 2, "head -4 -60 0", 2.4, "head -12 0 0 | chest -8 0 0");
    }

    /** The end of a roll of cloth: round and round. */
    private static Paint ramp4(int c) {
        int[] r = ramp(c);
        return (f, x, y, z, u, v, w, h) -> r[(u == 0 || v == 0 || u == w - 1 || v == h - 1) ? 4 : (u + v) % 2 == 0 ? 1 : 3];
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = 1 - s.dead, t = m.time + m.seed * .37f;
        if (at == WALKS || k <= 0 || s.going > .5f) return;
        k *= 1 - s.going;
        float tall = model.get("legR").y + model.get("hip").y;
        if (at == FISHES) {
            // Sitting on the edge of something, shins down over it, and one foot going to a tune.
            move(p, hip, 0, -(tall - 2) * k, 3 * k);
            turn(p, chest, 6 * k, 0, 0);
            float beat = Math.max(0, wave(t * .8));
            foot(s, footR, .6f * k, -2.6f * k, -10 * k, -6 * k + beat * 14 * k);
            foot(s, footL, -.6f * k, -3 * k, -9 * k, -6 * k);
            turn(p, rod, wave(t * .11) * 2 * k, wave(t * .07) * 3 * k, 0);
        } else {
            // On her knees. Three blows and a turn of the sheet, three blows and a turn of the sheet.
            move(p, hip, 0, -(tall - 6.6f) * k, 1 * k);
            foot(s, footR, .6f * k, .6f * k, 8.4f * k, -80 * k);
            foot(s, footL, -.6f * k, .6f * k, 8 * k, -80 * k);
            float c = t * .3f - (float) Math.floor(t * .3f), b = c * 5, n = b - (float) Math.floor(b);
            if (b < 3) {
                float up = n < .55f ? Ease.soft(n / .55f) : 1 - Ease.over(n, .55f, .7f), hit = Ease.over(n, .66f, .7f) * (1 - Ease.over(n, .7f, 1));
                aim(s, handR, HIGH, up * k, -8, 100, 0);
                aim(s, handR, LOW, (1 - up) * k, -6, 4, 0);
                turn(p, chest, (up * 17 - 8 - hit * 7) * k, -up * 9 * k, 0);
                turn(p, head, (4 - up * 10 + hit * 8) * k, 0, 0);
                move(p, hip, 0, -hit * .5 * k, 0);
            } else {
                float a = (b - 3) / 2, rub = wave(a * 3) * (1 - Math.abs(a * 2 - 1));
                aim(s, handR, LOW, k, 0, 6, 0);
                turn(p, chest, (-9 + rub * 5) * k, rub * 5 * k, 0);
                move(p, hip, 0, 0, rub * .8 * k);
            }
        }
    }

    private static final float[] HIGH = {5.4f, 14.5f, -1}, LOW = {3.4f, 1, -9.4f};

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // Whatever the rod does, a line hangs down.
        if (rod >= 0) p.set[line * 9] = .05f * wave(m.time * .33) - s.aim[handR * 8 + 4] - p.set[rod * 9];
        if (boot >= 0 && s.dial(bites) < .5f) for (int i = 6; i < 9; i++) p.set[boot * 9 + i] = .001f;
    }
}
