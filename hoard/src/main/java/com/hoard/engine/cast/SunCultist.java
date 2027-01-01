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
        int[] linen = Coat.ramp(0xC2AC86, .95), ochre = Coat.ramp(0xA84A24, .95), gold = {0xFF24160E, 0xFF45290F, 0xFF6E4518, 0xFF936224, 0xFFB38136, 0xFFD0A65A, 0xFFEBD194}, brown = Coat.ramp(0xA04A38);
        Coat cloth = Coat.cloth(linen), sash = Coat.cloth(ochre), brass = Coat.plate(gold), skin = Coat.skin(brown), strap = Coat.leather(DARK);
        joints(12.5, 2.2, 2.5, 5, 8, 5, 5, 10, -.6);
        hipBone.box(-3, -1, -2, 6, 4, 4, cloth.shade(-1)).over(-3.5, .6, -2.5, 7, 2, 5, .5, sash.band(1, 1, sash.shade(-2)));
        both("leg", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, cloth.shade(-1)));
        both("shin", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, skin.band(1, 1, strap).band(3, 1, strap)).box(-1, -3.6, -2, 2, 4, 1, brass));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 1, 6, strap).box(-1.5, -.8, -3.6, 3, 1, 3, skin).over(-1.5, -.8, -2.6, 3, 1, 1, .2, strap));
        // The sun, by somebody who had a brush for the first time.
        skirts(cloth.torn(2).ink("r", 0x94301F).on(Paint.NORTH, 0, 0, "r..r..r", ".r...r.", "..rrr..", "r.r.r..", "..rrr.r", ".r..r..", "r..r..."), 7, 5, 9);
        chestBone.box(-3.5, 0, -2, 7, 9, 4, cloth.on(Paint.NORTH, 2, 1, "111", ".1.")).over(-3.5, 1, -2, 7, 2, 4, .5, 0, 0, 34, sash.open());
        // A gorget with rays on it, over the shoulders.
        chestBone.over(-5, 7.4, -3, 10, 2, 6, .3, brass.ink("r", 0xC8402A).on(Paint.NORTH, 1, 0, "r..rr..r"));
        chestBone.front(-3.5, 4, -3.3, 1, brass, ".......", " . . . ", " .   . ");
        both("arm", b -> b.box(-1.5, -4, -1.5, 3, 5, 3, cloth).over(-2, -2.4, -2, 4, 3, 4, .3, 0, 0, -8, cloth.bottom(1, sash)));
        both("fore", b -> b.box(-1, -5, -1, 2, 6, 2, skin).over(-1, -4, -1, 2, 3, 2, .5, brass.band(1, 1, strap)));
        both("hand", b -> b.box(-1.5, -2, -1.5, 3, 3, 3, skin.on(Paint.NORTH, 0, 0, "555", "1.1")));
        // A hood, and tied in front of it the bottom of a copper pan, hammered into what he thinks it looks like. It is smiling. The rays are whatever was in the drawer.
        Coat dark = Coat.flat(Coat.ramp(0x1E1418));
        headBone.over(-4, 0, -3.5, 8, 9, 8, .5, cloth.side(Paint.NORTH, dark).side(Paint.DOWN, NOTHING)).box(-3, 9, -1, 6, 1, 5, cloth.shade(1)).box(-3.5, 0, 0, 7, 8, 4, dark);
        Coat pan = brass.ink("ekt", 0xE0FF8A2A, 0x1A0E0E, 0xE6D8B2);
        headBone.front(-5.5, 1.6, -5.4, 1, pan, "   55555   ", "  4.....3  ", " 4.kk....3 ", "4.kkek....2", "4.kekk.kk.2", "3..kk..ke.1", "2t.......t1", " ktttktttk ");
        Model.Bone jaw = headBone.bone("jaw", 0, 1.4, -2.4).joined();
        jaw.front(-5.5, -3, -2.9, 1, pan, " tkttkttkt ", "  3kkkkk1  ", "   22222   ");
        int[] lean = {4, -27, 31, 58, -52, 84, -88}, long_ = {6, 4, 5, 4, 6, 5, 4};
        Coat knife = Coat.plate(Coat.ramp(0x6A6460));
        for (int i = 0; i < lean.length; i++) {
            Model.Bone r = headBone.bone("ray" + i, 0, 4.6, -4).joined().turned(0, 0, lean[i]);
            String[] ray = new String[long_[i]];
            for (int j = 0; j < ray.length; j++) ray[j] = i % 3 == 1 ? j < 2 ? "..." : " . " : j < ray.length - 2 ? " . " : "...";
            r.front(-1.5, 4.4, -.5, 1, i % 3 == 2 ? knife : i % 2 == 0 ? brass : brass.shade(-1), ray);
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
        stance(1, 9);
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
