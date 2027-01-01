package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Quick, thin, hooded, all nose and elbows, bent so low that its knees are in the way, its blades held out to either side like a mantis: with a cleaver in one hand and the end of a scythe in the other. There is never only one. */
public final class GoblinCutter extends Goblin {
    public GoblinCutter() {
        super("goblin cutter", MOSS);
        Coat rag = Coat.cloth(RUST), hide = Coat.leather(HIDE), belt = Coat.leather(DARK_HIDE);
        hunch = 22;
        readyHunch = 30;
        runHunch = 38;
        readyKnees = 3.2f;
        bottom(9, 5, 4, rag, rag.shade(-1), 1.8);
        loincloth(rag, 4, 4, 2);
        hipBone.over(-2.5, 1, -2, 5, 1, 4, .4, belt.ink("g", 0xC79A3E).on(Paint.NORTH, 1, 0, "gg"));
        // A jerkin laced up the front over a bare belly, with a strap for the knives.
        trunk(6, 7, 4, skin);
        chestBone.over(-3, 1, -2, 6, 6, 4, .3, hide.ink("s", 0xA88A54, 0x7F9442).ink("n", tone[2]).on(Paint.NORTH, 2, 0, "nn", "sn", "n.", "s.", "n.", "nn"));
        chestBone.over(-3, 4, -2, 6, 2, 4, .55, 0, 0, 24, belt.open());
        arms(4, 6, 5, 5, hide);
        // A narrow one, and most of it is nose.
        skull = 7;
        chin = 6;
        lobe = 2;
        scowl = 15;
        eyeIn = .5;
        face = new String[]{"5.....5", "11...11", "yyk.kyy", "0110110", "32...23", "5.1.1.5"};
        head(7, -1.5, 4, 26, 5);
        // The hood: over the skull, open at the face, with a point that stands up and falls to one side.
        Coat hood = Coat.cloth(Coat.ramp(0x7A3E2A)), lined = hood.on(Paint.NORTH, 0, 0, "4454544", "4433344", "3_____3", "3_____3", "2_____2", "2_____2", "1_____1");
        headBone.over(-3.5, 1, -5, 7, 7, 7, .45, lined.side(Paint.DOWN, (f, x, y, z, u, v, w, h) -> 0));
        headBone.over(-2.5, 8.3, -3, 5, 1, 5, .2, hood);
        Model.Bone point = headBone.bone("point", 0, 8.6, -.5).joined().turned(-10, 0, 8);
        point.box(-2, 0, -2.5, 4, 3, 5, hood).box(-1.5, 3, -2, 3, 2, 4, hood);
        Model.Bone flop = point.bone("flop", 0, 4.6, 0).joined().turned(0, 0, -62);
        flop.box(-1.5, -.5, -1.5, 3, 4, 3, hood.shade(-1)).box(-1, 3.5, -1, 2, 3, 2, hood.shade(-1));
        // One shoulder has the bottom of a pan on it.
        model.get("armR").over(-1.5, -1.5, -2, 3, 3, 4, .5, Coat.plate(IRON).ink("r", 0x7A4A30).patches(7, true, Coat.flat(Coat.ramp(0x7A4A30))));
        for (int i = -1; i <= 1; i += 2) model.get(i > 0 ? "foreR" : "foreL").over(-1, -3, -1, 2, 3, 2, .35, i > 0 ? belt : Coat.cloth(Coat.ramp(0x9A8A68)));

        Coat iron = Coat.plate(IRON).ink("ewrhd", 0xD8DDDC, 0xA9AEB0, 0x7A4A30, 0x5A3A26, 0x3C2A20);
        Model.Bone cleaver = model.get("handR").bone("cleaver", 0, 0, 0);
        cleaver.box(-.5, -.5, -2, 1, 1, 5, Coat.leather(DARK_HIDE));
        cleaver.cut(-.5, -3.5, -12, 1, iron,
                "  44444444  ",
                " 44333333344",
                "433333r33344",
                "w3332rr3332 ",
                "ew3333333w  ",
                " eeewe eee  ");
        Model.Bone hook = model.get("handL").bone("hook", 0, 0, 0);
        hook.box(-.5, -.5, -2, 1, 1, 5, Coat.leather(HIDE));
        hook.cut(-.5, -4.5, -11, 1, iron,
                "   344444 ",
                " 44333 334",
                "w43r     3",
                "e33       ",
                "ew3       ",
                " ew       ",
                "  e       ");
        model.mark("tip", cleaver, 0, -1, -12).mark("root", cleaver, 0, -1, -3).mark("tip 2", hook, 0, -2, -11).mark("root 2", hook, 0, 0, -2).mark("eyes", headBone, 0, 3.5, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        legs(4, 1);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1.2f;
        limbs.get(footL).readyFront = 2.5f;
        limbs.get(footR).readyFront = -2;
        readyTurn = -14;
        arms(hand(5.2, -1.5, -1, 10, -50, 70), hand(9, 2.5, -2.5, -40, 48, 0), hand(6.5, 1.5, 1, -30, 10, 0),
                hand(-5.2, -1.5, -1, -10, -50, -70), hand(-8.5, 3.5, -3.5, 44, 40, 0), hand(-6.5, 1.5, 1, 30, 10, 0));
        loose();
        dangle("point", 0, 4, 0, 160, 9, 60, 20);
        dangle("flop", 0, 6, 0, 110, 7, 120, 50);
        behind(.03, "head");
        size = new Size(.7, 1.45, 1.2).part("head", -4, 0, -7, 8, 9, 9, 1.6).part("chest", -4, 0, -3, 8, 8, 6, 1).part("hip", -3, -8, -2.5, 6, 11, 5, .9);

        // The cleaver goes up beside its head, flat to whoever it is meant for, hangs there, and comes down across.
        act(new Act("slash", .5, .66, 1.05, 2.1, 100).going(.3, .58, 1.4))
                .key(.2, "chest 8 -20 -8 | hip 0 -8 0 | hip+ .5 -1 2 | head -4 18 4 | handR@ 10.5 9 0 -56 66 0 | handL@ -4.5 4 -7 -10 10 20 | footR@ 0 0 1.5")
                .key(.4, "chest 12 -27 -10 | hip 2 -12 0 | hip+ .8 -1.6 3 | head -6 26 5 | handR@ 9.5 12.8 .6 -50 96 0 | handL@ -4 5 -7.5 -10 0 20 | footL@ 0 1 -2")
                .key(.52, 'i', "chest -16 20 6 | hip -6 10 0 | hip+ 0 -1.2 -2 | head 14 -18 -4 | handR@ 1.5 4 -9.5 25 0 -50 | handL@ -6 3 0 30 10 20 | footL@ 0 0 -8.5 | footR@ 0 0 -1")
                .key(.62, 'o', "chest -17 44 10 | hip -5 20 0 | hip+ -.5 -1.6 -2.5 | head 20 -36 -6 | handR@ -6 -1 -5.5 95 -35 -60 | handL@ -7.5 2 3 60 20 20 | footR@ 0 0 -3.4 -25")
                .key(.78, 's', "chest -15 40 9 | hip -4 18 0 | hip+ -.4 -1.4 -2 | head 16 -32 -6 | handR@ -5.5 -1.5 -4.5 100 -40 -60 | handL@ -7 2 2 50 20 20 | footR@ 0 0 -5 0");
        // The hook, back the other way, low to high.
        act(new Act("backslash", .45, .6, 1, 2, 110).going(.26, .53, 1.3))
                .key(.18, "chest -6 20 8 | hip 0 8 0 | hip+ -.5 -1.4 1 | head 4 -18 -4 | handL@ -10 -.6 -1.6 54 -4 10 | handR@ 5 3 -7 0 40 0")
                .key(.35, "chest -8 26 10 | hip 0 10 0 | hip+ -.8 -2 1.6 | head 6 -24 -5 | handL@ -10.6 -.4 -.6 60 -14 20 | handR@ 5 3.5 -7.5 0 40 0 | footR@ 0 1 -1")
                .key(.47, 'i', "chest -8 -18 -4 | hip -4 -10 0 | hip+ 0 -1.2 -2.5 | head 8 14 3 | handL@ -1.5 3 -9.5 -10 5 85 | handR@ 7 2 0 -40 30 0 | footR@ 0 0 -9 | footL@ 0 0 0")
                .key(.57, 'o', "chest 6 -42 -8 | hip -2 -20 0 | hip+ .4 0 -3 | head -4 34 5 | handL@ 5.5 8 -5 -85 40 100 | handR@ 7.5 1 3 -70 20 0 | footL@ 0 0 -2 -25")
                .key(.72, 's', "chest 5 -38 -7 | hip -2 -18 0 | hip+ .4 -.2 -2.6 | head -3 30 5 | handL@ 5 7.5 -5 -80 45 100 | handR@ 7.5 1 2 -60 20 0 | footL@ 0 0 -6 0");
        // Down on its haunches with both of them spread, up with both over its head, and down with everything.
        act(new Act("leap", .8, 1.02, 1.5, 2.2, 80).leaping(.42, .8, 4, 1.1))
                .key(.22, "chest -26 0 0 | hip -8 0 0 | hip+ 0 -3.5 1 | head 28 0 0 | handR@ 11 3 0 -66 8 0 | handL@ -11 3 0 66 8 0")
                .key(.4, "chest -34 0 0 | hip -10 0 0 | hip+ 0 -4.4 1.5 | head 34 0 0 | handR@ 11.6 6 1 -84 36 0 | handL@ -11.6 6 1 84 36 0")
                .key(.52, 'o', "chest 14 0 0 | hip -10 0 0 | hip+ 0 0 0 | head -4 0 0 | handR@ 6 11 1 -10 110 0 | handL@ -6 11 1 10 110 0 | footR@ 0 2 6 0 -40 | footL@ 0 2 4 0 -40")
                .key(.7, "chest 20 0 0 | hip -4 0 0 | head -10 0 0 | handR@ 5 12.5 3 -5 140 0 | handL@ -5 12.5 3 5 140 0 | footR@ 0 3 -2 0 0 | footL@ 0 4 -5 0 10")
                .key(.81, 'i', "chest -36 0 0 | hip -14 0 0 | hip+ 0 -3.6 -1 | head 30 0 0 | handR@ 3 1 -9 5 -20 0 | handL@ -3 1 -9 -5 -20 0 | footR@ 1 0 1 | footL@ -1 0 -2")
                .key(.9, 'o', "chest -44 0 0 | hip -16 0 0 | hip+ 0 -4.4 -1 | head 40 0 0 | handR@ 4 -1.5 -7.5 10 -40 0 | handL@ -4 -1.5 -7.5 -10 -40 0")
                .key(1.12, 's', "chest -38 0 0 | hip -14 0 0 | hip+ 0 -4 -1 | head 32 0 0 | handR@ 4 -1.5 -7 10 -40 0 | handL@ -4 -1.5 -7 -10 -40 0");
        // Bangs its blades together and tells us what it thinks.
        act(new Act("taunt", 9, 9, 1.3, 0, 0)).holds(.12, .3)
                .key(.2, "chest 10 0 0 | head 8 0 0 | hip+ 0 .5 0 | handR@ 6 8 -5 60 40 0 | handL@ -6 8 -5 -60 40 0 | jaw -10 0 0")
                .key(.34, 'i', "chest -8 0 0 | head 14 0 6 | hip+ 0 -1.5 0 | handR@ 2 6 -8 60 50 0 | handL@ -2 6 -8 -60 50 0 | jaw -34 0 0")
                .key(.5, 'o', "chest 8 0 0 | head 10 0 -6 | hip+ 0 1 0 | handR@ 6 7.5 -5 50 50 0 | handL@ -6 7.5 -5 -50 50 0 | jaw -26 0 0")
                .key(.64, 'i', "chest -8 0 0 | head 14 0 8 | hip+ 0 -1.5 0 | handR@ 2 6 -8 60 50 0 | handL@ -2 6 -8 -60 50 0 | jaw -36 0 0")
                .key(.8, 'o', "chest 12 0 0 | head 20 0 -4 | hip+ 0 1.4 0 | handR@ 8 9 -2 -30 80 0 | handL@ -8 9 -2 30 80 0 | jaw -40 0 0")
                .key(1.05, "chest 10 0 0 | head 18 0 4 | hip+ 0 1 0 | handR@ 8 9 -2 -34 84 0 | handL@ -8 9 -2 34 84 0 | jaw -36 0 0");
    }

    /** Its head is never where it just was: a jerk to one side, to hear better, and back. */
    @Override
    protected void live(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = idle(m, s), a = Ease.sometimes(m.time, m.seed, 4.3f, .8f), b = Ease.sometimes(m.time, m.seed + 3, 3.7f, .7f);
        if (a >= 0) turn(p, head, 0, 0, 22 * Ease.over(a, 0, .09f) * (1 - Ease.over(a, .78f, .92f)) * k);
        if (b >= 0) turn(p, head, 0, 0, -26 * Ease.over(b, 0, .1f) * (1 - Ease.over(b, .75f, .9f)) * k);
    }
}
