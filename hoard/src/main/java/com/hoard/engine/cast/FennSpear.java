package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Nobody is turned away from Lord Fenn's door, and somebody has to stand at it. An eel-spear three times as long as an eel, a collar of scales, and water that has been running out of his sleeves since the year it rose. */
public final class FennSpear extends Soldier {
    static final int[] REED = Coat.ramp(0x3E6A56, .95), SILVER = Coat.ramp(0xA9B8BC), DEAD = Coat.ramp(0x93B2A8, .75), WEED = Coat.ramp(0x56783A);
    static final int LIGHT = 0xB8F0D8;

    public FennSpear() {
        super("fenn spear");
        restless = .2f;
        breath = .2f;
        hunch = 5;
        readyHunch = 10;
        sway = 1.2f;
        walkLift = 1.2f;
        runSpeed = 4.2f;
        wears(this, 11);
        pale(this);
        // A wide hat of rushes, for the rain, of which he has had enough.
        Coat rush = Coat.shaft(Coat.ramp(0x8A8450)).patches(6, true, Coat.fur(WEED));
        headBone.box(-7, 6, -7, 14, 1, 14, rush).box(-5, 7, -5, 10, 1, 10, rush.shade(1)).box(-3, 8, -3, 6, 2, 6, rush).box(-1, 10, -1, 2, 1, 2, rush.shade(1));
        Model.Bone s = shaft(22, 15, Coat.shaft(Coat.ramp(0x5A5A44)).patches(8, true, Coat.fur(WEED)));
        Coat steel = Coat.plate(SILVER);
        // Five tines, flat, and every one of them with a hook to it.
        s.cut(-.5, -4, -32, 1, steel, "444444...", " 2    .  ", "444444.. ", " 2    .  ", "4444444..", " 2    .  ", "444444.. ", " 2    .  ", "444444...").box(-1, -1, -23, 2, 2, 2, Coat.cloth(REED));
        model.mark("tip", s, 0, 0, -32).mark("root", s, 0, 0, -12);
        poled(8);
        hangSkirts(11);
        sized(1.95, 0);
        thrust(.74, 1.45, 4.3, 1, 1.5);
        sweep(.72, 1.5, 3.6, 1, .5);
        rise();
    }

    /** Green that has been under, and over it what fish wear. */
    static void wears(Soldier o, int down) {
        Coat green = Coat.cloth(REED), wet = green.bottom(3, green.shade(-1)), scale = Coat.mail(SILVER);
        o.dress(Coat.cloth(Coat.ramp(0x2C4038)), Coat.leather(Coat.ramp(0x33403A)).patches(5, true, Coat.fur(WEED)), 4, wet, wet, Coat.skin(DEAD), down);
        o.chestBone.over(-4.5, 5, -2.5, 9, 5, 5, .6, scale.ink("ks", 0xDCE6E6, 0x7FB0A0).torn(2)).over(-4, -1, -2.5, 8, 9, 5, .45, green.on(Paint.NORTH, 1, 0, EEL).ink("ks", 0xC3CDD0, 0x8FD0B8));
        o.hipBone.over(-4, 1, -2.5, 8, 2, 5, .6, Coat.mail(Coat.ramp(0x8A7C5A)));
        // It has come up with some of the floor on it.
        o.pad(1).box(-2, 1.4, -2, 3, 1, 4, 0, 0, -10, Coat.fur(WEED)).box(1.4, -4, -1, 1, 5, 2, Coat.fur(WEED));
        o.model.get("train").box(-3, -down - 2, .6, 2, down, 1, Coat.fur(WEED).torn(3)).box(2, -down, .6, 1, down - 3, 1, Coat.fur(WEED).torn(2));
    }

    /** The colour of somebody who has been looked for, and eyes with the lamp of the mere in them. */
    static void pale(Soldier o) {
        Coat skin = Coat.skin(DEAD).ink("ekm", LIGHT & 0xFFFFFF | 0xE0000000, 0x14241F, 0x24332E);
        o.headBone.box(-4, 0, -4.5, 8, 8, 8, skin.on(Paint.NORTH, 0, 0, "........", ".1....1.", "1kk..kk1", "1ke..ek1", ".kk..kk.", "...00...", "..mmmm..", "...mm..."));
        o.headBone.box(-1, 2.2, -5.2, 2, 2, 1, skin.shade(1));
        Coat hair = Coat.fur(Coat.ramp(0x3E4A40)).torn(3);
        o.headBone.over(-4, -3, .5, 8, 10, 3, .45, hair).over(-4, 1, -3, 1, 6, 5, .4, hair).over(3, 1, -3, 1, 6, 5, .4, hair);
        Model.Bone jaw = o.headBone.bone("jaw", 0, 1, 0).joined();
        jaw.box(-2.5, -1.8, -4.8, 5, 2, 3, skin.shade(-1));
        o.model.mark("eyes", o.headBone, 0, 4, -5).mark("mouth", o.headBone, 0, 1, -5);
    }

    private void rise() {
        up(this);
    }

    /** Out of the water, or the floor, hands first. */
    static void up(Soldier o) {
        o.act(new Act("rise", 9, 9, 1.7, 0, 0)).holds(.001, .3)
                .key(.001, 'l', "hip+ 0 -28 0 | chest -10 0 0 | head 10 0 0 | footR@ 0 -26 0 | footL@ 0 -26 0 | handL@ -6 14 -4 0 60 0")
                .key(.5, 'o', "hip+ 0 -18 0 | footR@ 0 -18 0 | footL@ 0 -18 0 | handL@ -7 13 -6 0 20 0 | head 16 0 10")
                .key(1, 's', "hip+ 0 -8 1 | hip -14 0 0 | chest -24 0 -6 | head 28 -12 8 | footL@ 0 -6 0 | footR@ 0 0 -4 0 0")
                .key(1.35, 's', "hip+ 0 -2 1 | hip -6 0 0 | chest -12 0 0 | head 10 6 -6 | footL@ 0 0 0 | footR@ 0 0 -2");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        turn(p, head, 0, 0, 7 * (1 - s.dead) + wave(m.time * .2 + m.seed) * 4);
    }
}
