package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Has somewhere to be, and would rather you did not ask. Hears something under the leaves, goes straight up and comes down on its nose, and
 * is stuck like that for a moment ("pounce"). Sits with its brush round its feet, an ear for each side of the road, and yawns at the whole of it.
 */
public final class Fox extends Critter {
    private final int[] tails = new int[3];
    private final int earR, earL;

    public Fox() {
        super("fox");
        walkSpeed = 1.3f;
        runSpeed = 7;
        walkStride = 1.05f;
        runStride = 2.9f;
        walkLift = 1.6f;
        runLift = 3;
        bound = 3.5f;
        stretch = 18;
        crouch = 1.6f;
        graze = 76;
        restless = 1.2f;
        int[] red = Coat.ramp(0xC4622C, .95), white = Coat.ramp(0xEEE2CC, .5), black = Coat.ramp(0x2E2526);
        Coat fur = Coat.fur(red), pale = Coat.fur(white), sock = Coat.flat(black), back = fur.top(1, Coat.fur(Coat.ramp(0xA24A24))).bottom(1, pale);
        Model.Bone hip = model.root("hip", 0, 8.4, 4);
        hip.box(-2, -2, -2.5, 4, 5, 5, back).box(-1.5, -1.4, -6, 3, 4, 4, back);
        Model.Bone chest = hip.bone("chest", 0, 0, -5.4);
        chest.box(-2, -2.2, -4, 4, 5, 5, back).box(-1.5, -2, -5, 3, 4, 2, pale);
        Model.Bone neck = chest.bone("neck", 0, 1.8, -3.2).turned(34, 0, 0);
        neck.box(-1.5, -1.6, -3, 3, 3, 4, fur.bottom(1, pale));
        Model.Bone h = neck.bone("head", 0, .4, -2.4).turned(-34, 0, 0);
        h.box(-2.5, -1.6, -3, 5, 4, 4, fur.ink("ewb", 0xE8B84A, white[4], 0x1C1414).on(Paint.NORTH, 0, 0, ".....", "eb.be", "ww.ww", "wwwww").flank(0, 2, "w", "ww"));
        h.box(-1, -1.5, -6, 2, 2, 3, fur.bottom(1, pale)).box(-.5, -.4, -6.6, 1, 1, 1, sock);
        h.bone("jaw", 0, -1.2, -2.8).joined().box(-.5, -.9, -2.8, 1, 1, 3, pale);
        h.bone("lids", 0, 1.4, -3.1).joined().over(-2.5, -1, 0, 2, 1, 1, .03, fur).over(.5, -1, 0, 2, 1, 1, .03, fur);
        for (int i = -1; i <= 1; i += 2) h.side(i, "ear", 1.7, 2.2, -.8).joined().front(-1, 0, -.5, 1, Coat.flat(black).ink("wr", white[3], red[3]), "  .", " rw", "rrw");
        front(chest, 1.4, -1, -2.2, 3.4, 3.2, 2, 2, fur, sock);
        hind(hip, 1.5, -.6, .6, 3.6, 3.4, 2, 4, 3, fur, sock);
        Model.Bone t = hip.bone("tail", 0, 1.8, 2).turned(-14, 0, 0);
        t.box(-1, -1, 0, 2, 2, 3, fur);
        Model.Bone t2 = t.bone("tail2", 0, 0, 2.6);
        t2.box(-1.5, -1.5, 0, 3, 3, 5, fur);
        t2.bone("tail3", 0, 0, 5).box(-1.5, -1.4, 0, 3, 3, 2, pale).box(-1, -1, 2, 2, 2, 2, pale);
        model.mark("eyes", h, 0, .8, -3).mark("mouth", h, 0, -1, -6);
        ready();
        for (int i = 0; i < 3; i++) tails[i] = model.get(i == 0 ? "tail" : "tail" + (i + 1)).index;
        legs(1.6, 1);
        earR = model.get("earR").index;
        earL = model.get("earL").index;
        size = new Size(.55, .9, .75);
        act(new Act("sniff", 9, 9, 2.2, 0, 0)).walking().holds(.25, .35).key(.35, "neck -52 0 0 | head 24 0 0").key(.7, "neck -56 14 0 | head 20 8 0").key(1.1, "neck -56 -14 0 | head 20 -8 0").key(1.45, "neck -52 4 0 | head 20 0 0").key(1.7, 'o', "neck 14 0 0 | head -6 0 0");
        act(new Act("pounce", 9, 9, 3.6, 0, 0).leaping(1.2, 1.78, 0, .95)).holds(.3, .35)
                .key(.35, "hip+ 0 -1 1 | neck 14 0 0 | head -34 0 0")
                .key(.6, "head -30 14 24").key(.85, "head -30 -14 -24 | hip+ 0 -1.6 1.4")
                .key(1.14, "hip+ 0 -3.4 2 | hip -6 0 0 | neck 10 0 0 | head -20 0 0 | tail 20 0 0")
                .key(1.36, 'o', "hip+ 0 0 0 | hip 34 0 0 | chest 10 0 0 | neck 10 0 0 | head -40 0 0 | pawR@ -.4 4 -2 0 -50 | pawL@ .4 4 -2 0 -50 | footR@ 0 0 2 0 -40 | footL@ 0 0 2 0 -40 | tail -20 0 0")
                .key(1.56, 's', "hip+ 0 1 0 | hip -40 0 0 | chest -20 0 0 | neck -30 0 0 | head -10 0 0 | pawR@ 0 3 -1 0 -60 | pawL@ 0 3 -1 0 -60 | tail 30 0 0")
                .key(1.78, 'i', "hip+ 0 3.4 -3 | hip -62 0 0 | chest -16 0 0 | neck -34 0 0 | head 10 0 0 | pawR@ 1 0 -1 0 0 | pawL@ -1 0 -1 0 0 | footR@ 0 6 0 0 -40 | footL@ 0 4 0 0 -40 | tail -22 0 0")
                // There it is, with its head in the ground and its feet kicking.
                .key(1.98, "tail -22 24 0 | footR@ 0 3 0 0 -40 | footL@ 0 6.4 0 0 -40").key(2.18, "tail -22 -24 0 | footR@ 0 6.4 0 0 -40 | footL@ 0 3 0 0 -40").key(2.38, "tail -22 24 0 | footR@ 0 3 0 0 -40 | footL@ 0 6 0 0 -40")
                .key(2.7, "hip+ 0 0 0 | hip 0 0 0 | chest 0 0 0 | neck 0 0 0 | head 0 0 0 | footR@ 0 0 0 0 0 | footL@ 0 0 0 0 0 | tail 0 0 0")
                // Shakes it off as if nobody had seen.
                .key(2.82, 'l', "head 0 0 34").key(2.92, 'l', "head 0 0 -34").key(3.02, 'l', "head 0 0 28").key(3.12, 'l', "head 0 0 -20").key(3.3, "head 6 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        float k = 1 - s.dead, low = m.mood == Motion.SIT || m.mood == Motion.SLEEP ? m.moodIn : 0;
        for (int i = 0; i < 3; i++) turn(p, tails[i], (i == 0 ? 14 * s.running + (24 - 4 * low) * (1 - s.running) : wave(m.time * .31 - i * .14) * 5 + (i == 1 ? 8 * low : 0)) * k, (wave((s.going > .3f ? s.cycle : m.time * .24) - i * .16) * (7 + 5 * i) * (1 - low) + 46 * low) * k, 0);
        // Whatever it is looking at, it is listening to something else.
        float still = (1 - s.running) * k, r = Ease.glance(m.time, m.seed + 9, 1.7f), l = Ease.glance(m.time, m.seed + 31, 2.1f), yawn = Ease.sometimes(m.time, m.seed + 5, 12, 1.9f), wide = m.mood == Motion.SIT ? swell(yawn, 3) * idle(m, s) * m.moodIn : 0;
        turn(p, earR, 34 * s.running * k + 30 * wide, (r * 34 - 8) * still * (1 - m.alert), -10 * s.running * k);
        turn(p, earL, 34 * s.running * k + 30 * wide, (l * 34 + 8) * still * (1 - m.alert), 10 * s.running * k);
        if (wide > 0) {
            turn(p, neck, 10 * wide, 0, 0);
            turn(p, head, 24 * wide, 0, 8 * wide);
            turn(p, jaw, -46 * wide, 0, 0);
            closed = wide;
        }
    }
}
