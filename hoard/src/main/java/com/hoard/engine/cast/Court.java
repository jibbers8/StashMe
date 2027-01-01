package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.fur;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.plate;
import static com.hoard.engine.model.Coat.ramp;
import static com.hoard.engine.model.Coat.wood;
import static com.hoard.engine.model.Paint.NORTH;

/** Those who stand about the great ones of the realm and are talked to: the Queen's chancellor, Lord Marrow's daughter, an old soldier before the captain's hold, and the first of the forty. */
final class Court {
    private static final Coat DARK = leather(ramp(0x3A2E2A)), LEATHER = leather(ramp(0x6E4A30)), BRASS = plate(ramp(0xBC8C3A)), STEEL = plate(ramp(0x8E959E)), LINEN = cloth(ramp(0xD2C3A0, .8));
    private static final Coat WHITE = fur(ramp(0xD6D2C6, .7)), GREY = fur(ramp(0x98948C, .8)), RED = fur(ramp(0x9A4A26)), BLACK = fur(ramp(0x2E2A2C));

    private Court() {
    }

    /** Null if it is none of them. */
    static Person of(String who) {
        switch (who) {
            case "pell": return pell();
            case "runa": return runa();
            case "picket": return picket();
            default: return null;
        }
    }

    /** Chancellor Pell: long, thin, bald and buttoned to the chin, and every ring of keys there is. One would buy nothing from him. */
    private static Person pell() {
        Person p = new Person("pell", Person.PALE);
        Coat black = cloth(ramp(0x2A2A34)), blue = cloth(ramp(0x1F2F5E)), ink = Coat.flat(ramp(0x23222A));
        p.poise = -.9f;
        p.restless = .3f;
        p.shape(14.5, 7, 12, 4, 3, 1.2).legs(3, black, DARK, 4).top(black, black).sleeves(black, false).gown(black.bottom(1, cloth(ramp(0xB08A42))), 12);
        // Buttons, all of them, all done up, and a chain over it with a candle on.
        p.chestBone.over(-3.5, -1, -2, 7, 13, 4, .35, black.shade(1).on(NORTH, 3, 1, "b", ".", "b", ".", "b", ".", "b", ".", "b", ".", "b").ink("b", 0xC8A050));
        p.chestBone.over(-3.5, 8.6, -2, 7, 3, 4, .7, blue).over(-3, 11, -2, 6, 1, 4, .5, LINEN.shade(1)).box(-2.6, 5.4, -3, 1, 4, 1, 0, 0, 24, BRASS).box(1.6, 5.4, -3, 1, 4, 1, 0, 0, -24, BRASS).box(-1, 4, -3.2, 2, 2, 1, BRASS.shade(1));
        p.belt(DARK, 0xC8A050);
        Model.Bone keys = p.hipBone.bone("keys", 3.4, 1, -2.6).turned(0, 0, -6);
        keys.box(-1.5, -2, 0, 3, 3, 1, BRASS.on(NORTH, 1, 1, "_")).box(-2, -6, 0, 1, 4, 1, 0, 0, 8, STEEL).box(-.5, -7, .2, 1, 5, 1, STEEL.shade(-1)).box(1, -6, 0, 1, 4, 1, 0, 0, -10, BRASS);
        p.both("fore", b -> b.over(-1.5, -5, -1.5, 3, 1, 3, .5, LINEN.shade(1)));
        p.model.get("handR").over(-1.5, -2, -1.5, 3, 1, 3, .1, ink);
        p.face(0x6A7A7E, 0x8A867E, 3, 1, 4).hair(GREY, 3, "........", "3______3").headBone.over(-4, 7, -4, 8, 2, 8, -.3, p.skin.shade(1));
        p.headBone.box(-4.7, 1, -2, 1, 4, 4, GREY).box(3.7, 1, -2, 1, 4, 4, GREY).box(-1, -1.4, -4.6, 2, 3, 1, GREY.shade(1));
        // An account book that is never further off than his elbow, and something to cross out with.
        Model.Bone book = p.model.get("handL").bone("accounts", 0, 0, 0);
        book.box(-3, -1, -4, 6, 2, 8, 0, 0, 80, leather(ramp(0x43332C)).edge(BRASS)).box(-3.4, -.6, -3.6, 1, 1, 7, 0, 0, 80, LINEN.shade(1));
        p.stand(p.clasped(1), p.at(-3.6, 5, -4.4, 20, 0, 60, 0), 1);
        return p.works(4, .6, "head -14 -8 0 | chest -3 0 0", 1.4, "head -16 8 0", 2.1, "head -4 -26 0 | chest 0 -6 0", 3, "head 4 0 0 | handR@ 2 8 -6 20 0 0", 3.5, "head -14 0 0 | handR@ 1 7 -6 20 0 0");
    }

    /** Runa Marrow, a giant's granddaughter, who has not slept: taller than anybody, fur and mail, and dark under the eyes. */
    private static Person runa() {
        Person p = new Person("runa", Person.FAIR);
        Coat mail = Coat.mail(ramp(0x5A5A64)), coat = cloth(ramp(0x2A262C)), ember = cloth(ramp(0xA8402A)), bear = fur(ramp(0x54453C));
        p.poise = .5f;
        p.restless = .4f;
        p.walkStride = 1.6f;
        p.shape(16.5, 10, 13, 5, 4, .2).legs(4, coat, LEATHER, 7).top(mail, coat).sleeves(mail, false).gown(coat.bottom(1, ember), 8).belt(DARK, 0xB8BCC2);
        p.chestBone.over(-4, 0, -2.5, 8, 11, 5, .5, coat.on(NORTH, 2, 2, "wwww", "wwww", ".ww.", ".ww.", ".ww.").ink("w", 0xE9E4DA));
        p.chestBone.over(-6, 9.5, -3.5, 12, 4, 7, .6, bear).over(-5, 2, 2.4, 10, 10, 1, .4, bear.torn(2));
        p.both("fore", b -> b.over(-2, -5, -2, 4, 5, 4, .35, LEATHER.band(1, 1, STEEL).band(3, 1, STEEL)));
        p.both("leg", b -> b.over(-2, -2, -2, 4, 2, 4, .4, coat));
        p.face(0x56707E, 0x8A4424, 1, 2, 2).freckles();
        p.headBone.box(-3, 2.5, -4.7, 2, 1, 1, p.skin.shade(-2)).box(1, 2.5, -4.7, 2, 1, 1, p.skin.shade(-2));
        p.hair(RED, 7, "33333333", "3__33__3", "3______3", "2______2");
        for (int s = -1; s <= 1; s += 2) {
            Model.Bone plait = p.headBone.bone(s < 0 ? "plaitL" : "plaitR", s * 4.2, 3, -1);
            for (int i = 0; i < 5; i++) plait.over(-1, -2 - i * 2.6, -1, 2, 2, 2, i % 2 == 0 ? .25 : -.05, RED.shade(i % 2));
            plait.box(-1, -14.4, -1, 2, 1, 2, STEEL);
        }
        // Her hammer stands on its head, and she on it.
        Model.Bone h = p.model.get("handR").bone("hammer", 0, 0, 0);
        h.box(-.5, -.5, -3, 1, 1, 22, Coat.shaft(ramp(0x7A5A3E))).box(-3, -2, 16, 6, 4, 4, STEEL.shade(-1)).box(-3.5, -1.5, 16.5, 1, 3, 3, STEEL).box(2.5, -1.5, 16.5, 1, 3, 3, STEEL).box(-1, -1, -4, 2, 2, 2, STEEL);
        p.stand(p.at(6, 8.6, -5, 0, 84, 0, 0), p.inBelt(-1), 1);
        p.size = new Size(1, 2.5, 2.15);
        return p.works(4.4, .8, "head 16 0 4 | chest 4 0 0", 1.8, "head 20 6 6 | chest 5 0 0", 2.4, "head -6 30 0 | chest 0 8 0", 3.4, "head -4 -24 0 | chest 0 -6 0");
    }

    /** Bess, who was eleven winters on the wall and has her coat on inside out. */
    private static Person picket() {
        Person p = new Person("picket", Person.TAN);
        // The lining outwards, with all its seams, and what is left of the red at the edges.
        Coat lining = cloth(ramp(0xA08A68)).patches(7, true, cloth(ramp(0x7E6A50))), red = cloth(ramp(0x7A2F2A)), mail = Coat.mail(ramp(0x6E7078)), hose = cloth(ramp(0x4E4A44));
        p.poise = .2f;
        p.restless = .3f;
        p.shape(12.5, 8, 10, 5, 4, .9).legs(4, hose, DARK, 5).top(mail, hose).sleeves(lining, false).gown(lining.bottom(1, red).torn(1), 9).belt(LEATHER, 0x8E959E);
        p.chestBone.over(-4, 0, -2.5, 8, 11, 5, .5, lining.on(NORTH, 2, 1, "r..r", "r..r", "r..r", "r..r", "r..r").ink("r", 0x7A2F2A)).over(-4, 8, -2.5, 8, 3, 5, .8, cloth(ramp(0xA04A26)));
        p.face(0x4A4030, 0x8A867E, 3, 2, 2).hair(GREY, 4, "33333333", "3______3").headBone.over(-4, 5.4, -4.5, 8, 3, 8, .5, leather(ramp(0x54402F))).box(-4.6, 2, -3.4, 1, 4, 1, GREY);
        p.headBone.box(1.4, .4, -4.72, 1, 4, 1, 0, 0, 18, Coat.flat(ramp(0xB0705C)));
        p.chestBone.box(3, 1, 2.6, 3, 11, 3, 12, 0, 16, LEATHER).box(3.4, 11.6, 4.8, 2, 2, 1, 12, 0, 16, cloth(ramp(0x4A74B8)));
        Model.Bone s = p.model.get("handR").bone("spear", 0, 0, 0);
        s.box(-.5, -.5, -21, 1, 1, 34, Coat.shaft(ramp(0x6A5240))).cut(-.5, -1.5, -28, 1, STEEL, "  .....", "55555555", "  .....").box(-1, -1, -22, 2, 2, 2, LEATHER);
        p.stand(p.at(6.4, 4, -4, 0, 89, 0, 0), p.behindBack(-1), 1);
        return p.works(4, .8, "head 0 34 0 | chest 0 8 0", 1.7, "head 2 38 0", 2.5, "head 0 -30 0 | chest 0 -6 0", 3.2, "head -4 0 0");
    }

    /** Dame Hester, who was first through the gate and is first in the line still. */
    static void hester(Person p) {
        Coat blue = cloth(ramp(0x3E5A8E)), fine = plate(ramp(0xA4ACB4));
        p.chestBone.over(-4, 3, -2.5, 8, 7, 5, .55, fine).over(-4, 0, -2.5, 8, 4, 5, .3, blue).over(-2, 10, -1.5, 4, 2, 3, .5, fine.shade(1));
        p.both("arm", b -> b.over(-2, -.5, -2, 4, 3, 4, .6, 0, 0, -8, fine.shade(1)).over(-2, 1.4, -2, 4, 1, 4, .85, fine));
        p.both("fore", b -> b.over(-1.5, -5, -1.5, 3, 5, 3, .5, fine.band(1, 1, fine.shade(-2))));
        p.face(0x46667E, 0x54443A, 2, 1, 3).hair(BLACK, 4, "33333333", "2______2", "2______2");
        p.headBone.over(-4, 5.4, -4.5, 8, 1, 8, .5, BRASS).box(-4.9, -1, -1, 1, 7, 4, BLACK).box(3.9, -1, -1, 1, 7, 4, BLACK);
        // Point down, both hands on it: on duty.
        Model.Bone s = p.model.get("handR").bone("sword", 0, 0, 0);
        s.box(-.5, -.5, -3, 1, 1, 5, DARK).box(-2.5, -.5, 2, 5, 1, 1, BRASS).cut(-.5, -1, 3, 1, fine, "3333333333333 ", "55555555555555", "3333333333333 ").box(-1, -1, -4, 2, 2, 1, BRASS);
        p.stand(p.at(.8, 6.4, -5.6, 0, 88, 0, 0), p.at(-.8, 7.4, -5.4, 0, 30, 0, 0), 1);
    }
}
