package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Joined for the sandals. Believes the dragon is the sun, that the sun is hungry, and that it had better be somebody else. */
public final class SunCultist extends Plated {
    public SunCultist() {
        super("sun cultist");
        restless = 1;
        walkSpeed = 1.6f;
        runSpeed = 5.4f;
        runHunch = 16;
        int[] linen = Coat.ramp(0xE4D6B4, .7), ochre = Coat.ramp(0xC8702E, .95), gold = Coat.ramp(0xD09A3C, 1.05), brown = Coat.ramp(0x8E5C40);
        Coat cloth = Coat.cloth(linen), sash = Coat.cloth(ochre), brass = Coat.plate(gold), skin = Coat.skin(brown), strap = Coat.leather(DARK);
        joints(12.5, 2.2, 2.5, 5, 8, 5, 5, 10, -.6);
        hipBone.box(-3, -1, -2, 6, 4, 4, cloth.shade(-1)).over(-3.5, .6, -2.5, 7, 2, 5, .5, sash.band(1, 1, sash.shade(-2)));
        both("leg", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, cloth.shade(-1)));
        both("shin", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, skin.band(1, 1, strap).band(3, 1, strap)).box(-1, -3.6, -2, 2, 4, 1, brass));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 1, 6, strap).box(-1.5, -.8, -3.6, 3, 1, 3, skin).over(-1.5, -.8, -2.6, 3, 1, 1, .2, strap));
        skirts(cloth.bottom(1, sash).torn(1), 7, 5, 9);
        chestBone.box(-3.5, 0, -2, 7, 9, 4, cloth.on(Paint.NORTH, 2, 1, "111", ".1.")).over(-3.5, 1, -2, 7, 2, 4, .5, 0, 0, 34, sash.open());
        // A gorget with rays on it, over the shoulders.
        chestBone.over(-5, 7.4, -3, 10, 2, 6, .3, brass.ink("r", 0xC8402A).on(Paint.NORTH, 1, 0, "r..rr..r"));
        chestBone.front(-3.5, 4, -3.3, 1, brass, ".......", " . . . ", " .   . ");
        both("arm", b -> b.box(-1.5, -4, -1.5, 3, 5, 3, cloth).over(-2, -2.4, -2, 4, 3, 4, .3, 0, 0, -8, cloth.bottom(1, sash)));
        both("fore", b -> b.box(-1, -5, -1, 2, 6, 2, skin).over(-1, -4, -1, 2, 3, 2, .5, brass.band(1, 1, strap)));
        both("hand", b -> b.box(-1.5, -2, -1.5, 3, 3, 3, skin.on(Paint.NORTH, 0, 0, "555", "1.1")));
        // A hood, and in it a brass sun with a man's face, not very well done.
        headBone.over(-4, 0, -3.5, 8, 9, 8, .5, cloth.side(Paint.NORTH, Coat.flat(Coat.ramp(0x2A2020))).side(Paint.DOWN, NOTHING)).box(-3, 9, -1, 6, 1, 5, cloth.shade(1)).box(-3.5, 0, 0, 7, 8, 4, Coat.flat(Coat.ramp(0x2A2020)));
        Coat mask = brass.ink("ek", 0xE0FF8A2A, 0x2A1A14);
        headBone.box(-3.5, .6, -5, 7, 7, 2, mask.on(Paint.NORTH, 0, 0, "4555554", "2114112", "eek4kee", "3335333", "4325234", "4kkkkk4", "2344432"));
        String[] ray = {" . ", " . ", "..."};
        for (int i = 0; i < 8; i++) {
            Model.Bone r = headBone.bone("ray" + i, 0, 4.1, -4).joined().turned(0, 0, i * 45);
            r.front(-1.5, i % 2 == 0 ? 3.6 : 4, -.5, 1, i % 2 == 0 ? brass : brass.shade(-1), ray);
        }
        cloak(sash.bottom(1, brass), 7, 8, 2.6, 5, 2);
        // The lance: more sun.
        Model.Bone l = model.get("handR").bone("blade", 0, 0, 0);
        l.box(-.5, -.5, -20, 1, 1, 36, Coat.shaft(Coat.ramp(0xA0522E))).box(-1, -1, 15, 2, 2, 2, brass).box(-1, -1, -22, 2, 2, 3, brass);
        l.cut(-.5, -5, -33, 1, brass.ink("e", 0xF4E2AC), "         . . ", "        . .  ", "  eeeeee1111 ", "e11111111441.", "e11111111441.", "  eeeeee1111 ", "        . .  ", "         . . ");
        Model.Bone flag = l.bone("pennon", 0, -.4, -19);
        flag.over(-.5, -7, 0, 1, 7, 4, -.2, sash.torn(3));
        model.mark("tip", l, 0, 0, -33).mark("root", l, 0, 0, -21).mark("eyes", headBone, 0, 4.5, -5).mark("mouth", headBone, 0, 2, -5);
        ready();
        legs(4, 1.5);
        stance(1, 7);
        hangSkirts(9);
        hangCloak(5);
        dangle("pennonR", 0, -7, 0, 20, 3, 240, 90);
        behind(.03, "head");
        size = new Size(.75, 1.95, 1.7).part("head", -4.5, 0, -5, 9, 10, 10, 1.6).part("chest", -4, 0, -3, 8, 10, 6, 1).part("hip", -4, -12, -3, 8, 14, 6, .8);
        thrust(.62, 1.35, 4, 1, 1.1);
        sweep(.7, 1.5, 3.7, 1, .4);
        // Lance down, and runs at the light, which is you.
        act(new Act("charge", .75, 1.65, 2.35, 2.8, 30).going(.62, 1.65, 6)).walking().holds(.15, .35)
                .key(.3, "chest 6 -30 0 | hip+ 0 -1 2 | head -2 28 0 | handR@ 6 9 -2 0 60 0").key(.6, "chest 4 -46 0 | hip+ 0 -3 3 | head -2 44 0 | handR@ 6 6 1 44 2 0 | jaw -10 0 0")
                .key(.78, "chest -14 -30 0 | hip -6 0 0 | hip+ 0 -2 -2 | head 14 28 0 | handR@ 5 6 -3 30 -2 0").key(1.6, "chest -16 -30 0 | hip -8 0 0 | hip+ 0 -2 -2 | head 16 28 0 | handR@ 4.6 6.4 -4 30 -3 0").key(1.85, 'o', "chest 8 -20 6 | hip 6 0 0 | hip+ 0 -3 2 | head 0 16 -6 | handR@ 5 5 -5 24 -14 0");
    }
}
