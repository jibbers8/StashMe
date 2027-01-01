package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Used to be a spark in somebody's hearth. Froze where it stood, flame and all, and has been in a temper about it for eleven years. */
public final class FrostImp extends Biped {
    private final int cold, ball;

    public FrostImp() {
        super("frost imp");
        restless = 4;
        breath = 1.6f;
        hunch = 24;
        readyHunch = 38;
        runHunch = 62;
        knees = 1.4f;
        readyKnees = 2;
        walkSpeed = 1.8f;
        runSpeed = 6.2f;
        walkStride = .7f;
        runStride = 1.35f;
        walkDown = .55f;
        runDown = .4f;
        walkLift = 2;
        runLift = 3;
        bob = 1.2f;
        runBob = 1.6f;
        sway = 1.2f;
        twist = 14;
        swing = 3;
        runSwing = 6;
        int[] soot = Coat.ramp(0x3E4656, .85), ice = Coat.ramp(0x7FC4E6, .8), pale = Coat.ramp(0xB9E2F2, .6);
        Coat coal = Coat.rock(soot), frost = Coat.plate(ice), claw = Coat.flat(pale);
        Paint glow = Coat.glow(0x8FE3FF, 150);
        Model.Bone hipB = model.root("hip", 0, 6, 0);
        hipB.box(-2, -1, -1.5, 4, 3, 3, coal);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hipB.side(i, "leg", 1.8, 0, 0);
            leg.box(-1, -2.5, -1, 2, 3, 2, coal);
            Model.Bone shin = leg.bone("shin", 0, -2.4, 0);
            shin.box(-.5, -2.5, -.5, 1, 3, 1, coal.shade(-1));
            shin.bone("foot", 0, -2.4, 0).box(-1.5, -1.2, -2.5, 3, 1, 4, coal.on(Paint.UP, 0, 0, "6.6")).box(-1.5, -1.2, -3.5, 1, 1, 1, claw).box(.5, -1.2, -3.5, 1, 1, 1, claw);
        }
        Model.Bone chestB = hipB.bone("chest", 0, 1.5, 0);
        // A cold grate in its belly.
        chestB.box(-2.5, 0, -2, 5, 5, 4, coal.on(Paint.NORTH, 1, 1, "444", "...", "444"));
        chestB.box(-1.5, 1, -2.3, 3, 2, 1, glow);
        for (int i = 0; i < 3; i++) chestB.box(-.5, 1 + i * 1.6, 1.6, 1, 1, 3 - i % 2, 34, 0, 0, frost);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone arm = chestB.side(i, "arm", 3, 4, 0);
            arm.box(-1, -3.6, -1, 2, 4, 2, coal);
            Model.Bone fore = arm.bone("fore", 0, -3.6, 0);
            fore.box(-.5, -3.6, -.5, 1, 4, 1, coal.shade(-1)).box(-1, -3, -1, 2, 2, 2, frost);
            Model.Bone hand = fore.bone("hand", 0, -3.8, 0);
            hand.box(-1.5, -1.5, -1.5, 3, 2, 3, coal);
            for (int j = 0; j < 3; j++) hand.box(-1.5 + j, -1, -4, 1, 1, 3, 0, 0, 0, claw);
        }
        // Mostly head: a grin all the way round, and the flame it used to be.
        Model.Bone h = chestB.bone("head", 0, 5, -1);
        Coat face = coal.ink("ekg", 0xF0D8F6FF, 0x0C1018, 0xA08FE3FF);
        h.box(-4, 0, -4.5, 8, 6, 7, face.on(Paint.NORTH, 0, 0, "........", ".4....4.", "4ek..ke4", "4ee..ee4", "........", "gkgkgkgk").on(Paint.EAST, 0, 5, "kgkg").on(Paint.WEST, 3, 5, "gkgk"));
        Model.Bone jawB = h.bone("jaw", 0, .8, 0).joined();
        jawB.box(-4, -2, -5, 8, 2, 6, face.on(Paint.NORTH, 0, 0, "kgkgkgkg").on(Paint.UP, 0, 0, "kkkkkkkk", "kggggggk", "kggggggk", "kggggggk"));
        Model.Bone lidsB = h.bone("lids", 0, 4.2, -4.6).joined();
        lidsB.over(-4, -2, 0, 3, 2, 1, .03, coal.shade(1)).over(1, -2, 0, 3, 2, 1, .03, coal.shade(1));
        // The flame, blown back and stopped.
        h.cut(-1, 5, -5, 2, frost, "            ", "        ... ", "  .   ....  ", "  .. .....  ", " .........  ", " ........   ", ".........   ");
        h.cut(-3, 5, -4, 2, frost.shade(-1), "      ..", ".    .. ", ".. .... ", ".......");
        h.cut(1, 5, -4, 2, frost.shade(-1), "     ..  ", "    ... .", "...... ..", "........");
        h.box(-.5, 5.5, -2, 1, 4, 3, glow);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone ear = h.side(i, "ear", 4, 3, -1).joined().turned(0, -30, -14);
            ear.box(0, -1, -.5, 3, 2, 1, frost.shade(-1)).box(3, -.5, -.5, 2, 1, 1, frost);
        }
        Model.Bone b = model.get("handR").bone("ball", 0, 0, -2.5);
        b.box(-2, -2, -2, 4, 4, 4, frost).box(-1, 1.6, -1, 2, 2, 2, 20, 0, 20, frost.shade(1)).box(1.4, -1, -1.6, 2, 2, 2, 0, 30, 20, frost).box(-1.4, -3.2, 0, 1, 2, 1, 0, 0, 30, frost.shade(1)).box(-2.6, -1, -2.6, 2, 2, 2, frost.shade(-1));
        model.mark("tip", model.get("handR"), 0, -1, -4).mark("ball", b, 0, 0, 0).mark("mouth", h, 0, 1, -5).mark("eyes", h, 0, 3, -5);
        ready();
        cold = b.index;
        ball = dial("ball");
        legs(3, 1.5);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1;
        arms(hand(4.5, -2, -3, 0, -40, 0), hand(5.5, 1, -5.5, 20, 10, 0), hand(4, -1, -7, 0, -10, 0));
        dangle("earR", 4, 0, 0, 420, 14, 60, 40);
        dangle("earL", 4, 0, 0, 420, 14, 60, 40);
        size = new Size(.6, 1.05, .8).part("head", -4, -2, -5, 8, 14, 8, 1.3).part("chest", -3, 0, -2.5, 6, 6, 5, 1).part("hip", -2.5, -6, -2, 5, 8, 4, .9);
        // A hop, and both hands.
        act(new Act("claw", .45, .58, .95, 1.6, 90).going(.34, .52, 1))
                .key(.2, "chest 20 0 0 | hip+ 0 -1.4 1.6 | head -10 0 0 | handR@ 7 7 0 -10 60 0 | handL@ -7 7 0 10 60 0 | jaw -20 0 0")
                .key(.36, "chest 28 0 0 | hip+ 0 -2 2.4 | head -16 0 8 | handR@ 7 9.5 2 -10 90 0 | handL@ -7 9.5 2 10 90 0 | jaw -40 0 0")
                .key(.47, 'i', "chest 4 0 0 | hip+ 0 .4 -2.4 | head 6 0 -6 | handR@ 2 4 -7 20 -20 0 | handL@ -2 6 -7 -20 0 0 | footL@ 0 0 -16 | footR@ 0 0 -10 | jaw -50 0 0")
                .key(.58, 'o', "chest -10 0 0 | hip+ 0 -1.2 -2.6 | head 12 0 0 | handR@ -2 -1 -5.5 50 -50 0 | handL@ 2 0 -6 -50 -40 0 | footR@ 0 0 -14 | jaw -16 0 0")
                .key(.74, 's', "chest -6 0 0 | handR@ 1 0 -5 30 -40 0 | handL@ -1 1 -5 -30 -30 0 | footR@ 0 0 -16");
        // Breathes on its hand until there is something in it.
        act(new Act("throw", .8, .86, 1.35, 14, 8)).holds(.1, .24)
                .key(.12, "chest 4 -10 0 | handR@ 2 6 -6 30 0 0 | handL@ -2 5 -6 -30 0 0 | head 6 0 0 | jaw -24 0 0 | #ball .3")
                .key(.32, "handR@ 1.5 5.5 -6.4 30 0 0 | #ball 1 | jaw -30 0 0")
                .key(.62, "chest 16 -40 -6 | hip 0 -18 0 | hip+ .6 -.6 2 | head -8 36 0 | handR@ 7 9 4 -20 100 0 | handL@ -5 7 -5 0 20 0 | footL@ 0 2 -3 | jaw -8 0 0")
                .key(.79, 'i', "chest -4 18 4 | hip -4 10 0 | hip+ 0 -.6 -2 | head 0 -14 0 | handR@ 2 9 -7 0 0 0 | handL@ -6 3 3 0 0 0 | footL@ 0 0 -4 | #ball 1 | jaw -40 0 0")
                .key(.8, 'l', "#ball 0")
                .key(.95, 'o', "chest -16 34 6 | hip -6 14 0 | hip+ 0 -1.6 -2.4 | head 10 -26 0 | handR@ -3 0 -6 40 -50 0 | footR@ 0 2 2 0 -30")
                .key(1.12, 's', "chest -10 20 4 | head 6 -16 0 | handR@ -1 0 -5 30 -40 0 | footR@ 0 0 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // It will not stand still: a shiver every so often.
        float k = Ease.sometimes(m.time, m.seed + 1, 2.1f, .4f);
        if (k >= 0 && s.dead == 0) turn(p, head, 0, wave(k * 5) * 7 * (1 - k), wave(k * 5 + .2f) * 5 * (1 - k));
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float k = Math.max(s.dial(ball), m.act == null ? m.aim : 0);
        for (int i = 6; i < 9; i++) p.set[cold * 9 + i] = Math.max(.001f, k);
    }

    /** It weighs nothing and minds everything: straight up in the air, arms and legs all ways, and its head still shaking when it is down again. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        super.react(p, m, s);
        float k = m.struck, u = 1 - k;
        if (k <= 0 || s.dead > 0) return;
        float up = (float) Math.sin(Math.PI * Math.min(1, u * 1.7f)) * Math.min(1, k * 1.5f) * (1 - .4f * m.broken) * (1 - .7f * s.rooted), kick = wave(u * 3.2) * up;
        move(p, hip, 0, 4.5 * up, 0);
        foot(s, footR, 1.6f * up, 4.5f * up + Math.max(0, 2 * kick), -3 * kick, 24 * up);
        foot(s, footL, -1.6f * up, 4.5f * up + Math.max(0, -2 * kick), 3 * kick, 24 * up);
        s.aim[handR * 8] += 2.5f * up;
        s.aim[handL * 8] -= 2.5f * up;
        s.aim[handR * 8 + 1] += 4 * up + 1.5f * kick;
        s.aim[handL * 8 + 1] += 4 * up - 1.5f * kick;
        turn(p, head, 0, wave(u * 4.5) * 26 * k, wave(u * 4.5 + .2) * 10 * k);
    }
}
