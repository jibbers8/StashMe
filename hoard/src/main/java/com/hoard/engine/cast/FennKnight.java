package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** One of the forty who rode into the Sallows after the road had gone. Black plate, green at every edge, a helm nobody has opened since, and behind the bars of it one small light that keeps looking for the others. */
public final class FennKnight extends Soldier {
    static final int[] DROWNED = Coat.ramp(0x46545A, .95), VERDIGRIS = Coat.ramp(0x5E8E7C);

    public FennKnight() {
        super("fenn knight");
        restless = .12f;
        breath = .15f;
        bob = .5f;
        walkSpeed = 1.3f;
        runSpeed = 4;
        Coat plate = Coat.plate(DROWNED).patches(7, true, Coat.flat(Coat.ramp(0x83492C))), trim = Coat.plate(VERDIGRIS), green = Coat.cloth(FennSpear.REED), weed = Coat.fur(FennSpear.WEED);
        dress(Coat.mail(Coat.ramp(0x4A5250)), plate, 6, Coat.mail(Coat.ramp(0x4A5250)), Coat.mail(Coat.ramp(0x4A5250)), plate.shade(-1), 10);
        chestBone.over(-5, 1, -3, 10, 9, 6, .5, plate).box(-.5, 1, -3.9, 1, 9, 1, trim).over(-5, 9, -3, 10, 1, 6, .7, trim);
        hipBone.over(-4.5, 1, -2.5, 9, 2, 5, .7, trim);
        tassets(plate, 5, 5);
        pauldrons(plate.band(2, 1, trim), 6, .6);
        both("arm", b -> b.over(-2, -4, -2, 4, 4, 4, .3, plate));
        both("fore", b -> b.over(-1.5, -5, -1.5, 3, 5, 3, .6, plate.band(4, 1, trim)));
        both("leg", b -> b.box(-2.5, -6.5, -2.8, 5, 3, 4, plate.shade(1)));
        // What is left of a good surcoat, and a cloak that will never be dry.
        model.get("skirt").over(-3, -10, -1, 6, 11, 1, .1, green.ink("ks", 0xC3CDD0, 0x8FD0B8).on(Paint.NORTH, 0, 1, "..kkkk", ".kk.ks", "..kk..", "...kk.", ".k..kk", ".kkkk.").torn(3));
        cloak(green.shade(-1).patches(6, true, weed), 9, 9, 3.2, 6, 4);
        pad(1).box(-2.6, 1.6, -2, 4, 1, 4, 0, 0, -10, weed).box(1.8, -5, -1, 1, 6, 2, weed);
        // Shut, and rusted shut. Breaths of it, once.
        Coat dark = Coat.flat(Coat.ramp(0x0E1514));
        headBone.box(-3, 1, -3.5, 6, 6, 6, dark).box(-4, .5, -4.5, 8, 8, 8, plate.ink("e", 0xC0000000 | LIGHT & 0xFFFFFF).on(Paint.NORTH, 0, 0, "...11...", "...11...", "..k11k..", "kkk11kek", ".k.11.k.", "..k11k..", ".k.11.k.", "...11...").ink("k", 0xFF0C1211)).box(-.5, 0, -5.3, 1, 9, 1, trim);
        headBone.over(-4, 0, -4.5, 8, 1, 8, .5, trim).box(-3, 8.5, -3.5, 6, 1, 6, plate.shade(1));
        // The crest was an eel, and then eels lived in it.
        headBone.cut(-.5, 9, -4, 1, trim.ink("e", 0xC3CDD0), "  eee     ", " e. ee    ", "ee   ..   ", "      ... ", "       ...", "  ........");
        greatsword(21, 5, Coat.plate(Coat.ramp(0x8A9A98)).patches(6, true, Coat.flat(Coat.ramp(0x7A4A30))), trim, Coat.leather(DARK));
        model.mark("eyes", headBone, 1.5, 4.5, -5).mark("mouth", headBone, 0, 2, -5).mark("weak", chestBone, 0, 6, -4);
        ready();
        legs(4, 2);
        stance(1, 6);
        twoHands("bladeR", 0, 0, 6, 1);
        blade = model.get("bladeR").index;
        armL = model.get("armL").index;
        hangSkirts(10);
        hangCloak(6);
        sized(2.05, 2);
        chop(.86, 1.65, 3, 1, 10, .9);
        sweep(.78, 1.6, 3.1, 1, .7);
        thrust(.84, 1.6, 3.9, 1, 1.5);
        FennSpear.up(this);
        kneel();
        ended(1);
    }

    private static final int LIGHT = 0xB8F0D8;
    private final int blade, armL;

    /** Point down, both hands on the hilt, and one knee: to whoever has given them their word back. */
    private void kneel() {
        act(new Act("kneel", 9, 9, 4, 0, 0)).holds(.3, .5)
                .key(.9, 's', "hip+ 0 -6 1 | chest -10 0 0 | head -12 0 0 | handR@ 1 6 -9 0 -84 0 | footL@ 0 0 -4 | footR@ 0 0 6 0 -40")
                .key(3.3, 's', "hip+ 0 -6.4 1 | chest -14 0 0 | head -18 0 0 | handR@ 1 5.6 -9 0 -84 0 | footL@ 0 0 -4 | footR@ 0 0 6 0 -40");
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        p.settle(blade);
        super.after(p, m, s);
        HollowArmour.lend(this, p, m, s, blade, armL, handL, 6, 11, 2.5f);
    }
}
