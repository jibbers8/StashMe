package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.fur;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.plate;
import static com.hoard.engine.model.Coat.ramp;

/** Those of Captain Sorrel's sixty whom one can meet by their own fire: "hold.dob". Some of them are soldiers, and the others were. */
final class Leavings {
    private static final Coat DARK = leather(ramp(0x3A2E2A)), LEATHER = leather(ramp(0x6E4A30)), IRON = plate(ramp(0x6E7078)), LINEN = cloth(ramp(0xC2B492, .8));

    private Leavings() {
    }

    /** Null if it is none of them. */
    static Role of(String who) {
        switch (who) {
            // On the gate, on the rounds, and at his supper.
            case "hold.dob": return new LeavingBillman(who, 0xC48A68, 0x4A5A62, 0x8A4A26, false, 3, true, true);
            case "hold.coyle": return new LeavingBillman(who, 0xB07E5E, 0x3A4A3A, 0x8E8A84, true, 0, true, true);
            case "hold.marl": return new LeavingBillman(who, 0x9A6A48, 0x4A3422, 0x2E2622, false, 2, false, true);
            case "hold.pim": return new LeavingBowman(who, 0xD0A080, 0x4A6A8A, 0xB98A4A, false, 0, true);
            case "hold.nell": return new LeavingBowman(who, 0xC08A64, 0x5A4A2E, 0x6A3422, false, 0, true);
            case "hold.ned": return new LeavingBowman(who, 0xB98562, 0x3E4A5A, 0x3A302A, true, 0, true);
            // Up in the lofts, and nobody has asked.
            case "hold.lad": return new LeavingBowman(who, 0xC49474, 0x4A4A3A, 0x5A4230, false, 0, false);
            case "hold.hobb": return hobb();
            case "hold.sim": return sim();
            case "hold.ada": return ada();
            case "hold.davy": return davy();
            case "hold.tam": return tam();
            case "hold.jem": return jem();
            default: return null;
        }
    }

    /** What they all have on, one way or another. */
    private static Coat lining(int patch) {
        return cloth(ramp(0xAE9870, .95)).patches(patch, true, cloth(ramp(0x8C7A5A)));
    }

    private static final Coat RED = cloth(ramp(0x8A3A28)), HOSE = cloth(ramp(0x54493F));

    /** The cook: broad, bald, sleeves up, and a ladle that is not the captain's ladle. */
    private static Person hobb() {
        Person p = new Person("hold.hobb", Person.TAN);
        p.poise = .3f;
        p.restless = .6f;
        p.shape(12.5, 11, 11, 7, 4, .8).legs(4, HOSE, DARK, 4).top(lining(6), HOSE).sleeves(lining(6), true).thumbs().belt(LEATHER, 0x8E959E).apron(LINEN.patches(5, true, cloth(ramp(0x8E6A44))), 9, 9, 7);
        p.chestBone.over(-4, 9.4, -3.5, 8, 2, 7, .5, RED);
        p.face(0x4A4030, 0x5A4636, 2, 3, 2).beard(fur(ramp(0x6A5844)), 7, 3, true);
        Model.Bone l = p.model.get("handR").bone("ladle", 0, 0, 0);
        l.box(-.5, -.5, -12, 1, 1, 15, Coat.wood(ramp(0xA9824F))).box(-1.5, -2, -15, 3, 3, 3, Coat.wood(ramp(0x8E6A40)));
        p.stand(p.at(6, 5, -7, 20, -30, 0, 0), p.onHip(-1), 1);
        return p.works(3.2, .5, "handR@ 4 5 -10 30 -44 0 | head -14 0 0 | chest -6 0 0", 1.1, "handR@ 8 5 -9 -6 -44 0", 1.7, "handR@ 4 5 -10 30 -44 0", 2.3, "handR@ 7 9 -8 0 10 0 | head -4 0 0");
    }

    /** Somebody with something about him that is only sometimes there: see {@link Motion#extra}. */
    private static final class Laden extends Person {
        private final String what;

        Laden(String name, int flesh, String what) {
            super(name, flesh);
            this.what = what;
        }

        @Override
        protected void after(Pose p, Motion m, State s) {
            super.after(p, m, s);
            if (m.extra < .5f) Orla.hide(p, model.get(what).index);
        }
    }

    /** Little Sim, who is not little, and has been sent for something. */
    private static Person sim() {
        Person p = new Laden("hold.sim", Person.FAIR, "sack");
        p.poise = -.2f;
        p.restless = .5f;
        p.walkStride = 1.5f;
        p.shape(15, 10, 12, 5, 4, 1.4).legs(4, HOSE, LEATHER, 5).top(lining(7), HOSE).sleeves(lining(7), false).thumbs().gown(lining(7).bottom(1, RED).torn(1), 7).belt(DARK, 0x8E959E);
        p.chestBone.over(-4, 10.2, -3, 8, 2, 6, .5, RED);
        p.face(0x5A7A8A, 0xA8803E, 1, 2, 2).freckles().hair(fur(ramp(0xC09448)), 3, "33333333", "3_3__3_3");
        // What he carries when he carries something: see Motion.extra.
        Model.Bone s = p.chestBone.bone("sack", 5.2, 12.4, 0);
        Coat hemp = cloth(ramp(0xA48C60)).patches(6, true, cloth(ramp(0x8A744C)));
        s.box(-4.4, -.6, -6, 9, 7, 14, 8, 0, 12, hemp).box(-4, -2.4, 6.4, 8, 7, 4, 24, 0, 12, hemp.shade(-1)).box(-3.6, -1.4, -7.6, 7, 6, 2, 8, 0, 12, hemp.shade(1)).box(-1.6, .2, -9.6, 3, 3, 2, 8, 0, 12, hemp.shade(-1));
        p.stand(p.hang(1), p.hang(-1), 0);
        return p.works(3, .7, "head 10 0 0 | chest 6 0 0", 1.6, "head 6 20 0", 2.4, "head 0 -14 0");
    }

    /** Ada, who washes for sixty and has opinions about all of them. */
    private static Person ada() {
        Person p = new Person("hold.ada", Person.FAIR);
        Coat wool = cloth(ramp(0x6A5E52)), cap = cloth(ramp(0xC8BEA4, .8));
        p.poise = .4f;
        p.restless = .6f;
        p.shape(12, 8, 10, 5, 3, 1).legs(3, HOSE, DARK, 4).top(lining(5), wool).sleeves(lining(5), true).thumbs().gown(wool.bottom(1, wool.shade(-2)), 10).belt(LEATHER, 0x8E959E).apron(LINEN, 8, 8, 0);
        p.chestBone.over(-3.5, 8.6, -2.5, 7, 2, 5, .6, RED);
        p.face(0x4A5A4A, 0x7E7468, 3, 2, 3).hair(fur(ramp(0x8E8880, .8)), 3, "33333333", "3______3").headBone.over(-4, 5.6, -3.6, 8, 3, 8, .6, cap);
        p.stand(p.at(5, 6, -6, 30, 10, 0, 0), p.at(-5, 6, -6, -30, 10, 0, 0), 0);
        return p.works(3.6, .7, "handR@ 4 14 -7 20 40 0 | handL@ -4 14 -7 -20 40 0 | head 14 0 0 | chest 6 0 0", 1.6, "handR@ 5 15 -7 10 44 0 | handL@ -2 15 -7 -20 44 0 | head 16 10 0", 2.6, "handR@ 4 4 -6 40 0 0 | handL@ -4 4 -6 -40 0 0 | head -12 0 0 | chest -8 0 0");
    }

    /** Davy, in his shirt: he gave his coat to somebody who was colder. */
    private static Person davy() {
        Person p = new Laden("hold.davy", Person.FAIR, "cover");
        Coat shirt = cloth(ramp(0xA89C84)).patches(6, true, cloth(ramp(0x908468)));
        p.poise = -.8f;
        p.restless = .2f;
        p.shape(13, 6, 10, 4, 3, 1.6).legs(3, HOSE, LEATHER, 4).top(shirt, HOSE).sleeves(shirt, false).belt(DARK, 0x8E959E);
        p.face(0x5A6E5E, 0x6A4A2C, 1, 1, 2).freckles().set(-1, -1, -14);
        p.hair(fur(ramp(0x8A6238)), 4, "33333333", "3_33_3_3", "3______3").headBone.box(-4.6, 3, -3, 1, 3, 3, fur(ramp(0x8A6238))).box(3.6, 3, -3, 1, 3, 3, fur(ramp(0x8A6238)));
        // Laid over him by somebody: see Motion.extra.
        Model.Bone c = p.chestBone.bone("cover", 0, 4, -2.6);
        c.over(-6, -14, -1.4, 12, 19, 2, .4, lining(7).bottom(1, RED).torn(1)).over(-5, 4, -1.6, 10, 2, 2, .5, RED);
        p.stand(p.folded(1), p.folded(-1), 0);
        return p.works(6, 1.2, "head -10 0 0 | chest -3 0 0", 2.6, "head 3 -6 0 | chest 1 0 0", 4.2, "head 4 6 0", 5.2, "head -12 0 0 | chest -4 0 0");
    }

    /** Tam, who has been told to watch a hatch, and has watched it until his eyes closed. */
    private static Person tam() {
        Person p = new Person("hold.tam", Person.TAN);
        p.poise = .1f;
        p.restless = .3f;
        p.shape(12.5, 9, 10, 6, 4, 1.8).legs(4, HOSE, DARK, 5).top(lining(6), HOSE).sleeves(lining(6), false).thumbs().gown(lining(6).bottom(1, RED).torn(1), 7).belt(LEATHER, 0x8E959E);
        p.chestBone.over(-4, 8.6, -3, 8, 2, 6, .5, RED);
        p.face(0x5A4A3A, 0x3A322C, 2, 3, 2).hair(fur(ramp(0x3E342C)), 4, "33333333", "3_3333_3").headBone.over(-4, 5.4, -4.5, 8, 3, 8, .6, leather(ramp(0x54402F)));
        p.stand(p.folded(1), p.folded(-1), 0);
        return p.works(4, 1, "head -14 0 0", 2, "head -20 0 4", 2.5, "head 4 0 0", 3.2, "head -8 0 0");
    }

    /** Jem Tanner, who lost both his feet the third winter. He sits nearest the fire, with a blanket, and misses nothing. */
    private static Person jem() {
        Person p = new Person("hold.jem", Person.PALE);
        Coat wool = cloth(ramp(0x5E6A5A)), blanket = cloth(ramp(0x7A5A4A)).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> Math.floorMod(v, 4) == 1 ? 0xFFB0986E : ramp(0x7A5A4A)[3 + (Coat.pick(x, y, z, 5) == 0 ? 1 : 0)]);
        p.poise = .2f;
        p.restless = .4f;
        p.shape(12, 8, 10, 5, 3, 1.2).legs(3, HOSE, HOSE, 0).top(wool, HOSE).sleeves(wool, false).thumbs().belt(DARK, 0x8E959E);
        p.chestBone.over(-3.5, 8.6, -2.5, 7, 2, 5, .6, RED);
        p.face(0x6A7A86, 0xB0A894, 3, 2, 3).hair(fur(ramp(0xB8B0A0, .8)), 3, "3______3", "3______3").beard(fur(ramp(0xB8B0A0, .8)), 5, 3, true);
        p.hipBone.over(-5, -3, -8, 10, 4, 12, .6, blanket).over(-5, -9, -8.4, 10, 8, 2, .5, blanket.shade(-1).torn(1));
        p.both("shin", b -> b.over(-2, -3, -2, 4, 6, 4, .5, blanket.shade(-1)));
        p.stand(p.clasped(1), p.clasped(-1), 0);
        return p.works(4.6, 1, "head -8 20 0", 2.2, "head 6 -24 0 | chest 2 0 0", 3.4, "head -10 0 0 | chest -4 0 0");
    }
}
