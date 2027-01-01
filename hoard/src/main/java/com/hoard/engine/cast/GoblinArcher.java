package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Long, thin and patient, twice as much leg as the others and a face like a shut door, dressed as a heap of leaves. Keeps away. */
public final class GoblinArcher extends Goblin {
    private final Bow bow;
    private final int draw, nock;

    public GoblinArcher() {
        super("goblin archer", ASH);
        restless = 1.6f;
        hunch = 8;
        readyHunch = 4;
        runHunch = 24;
        knees = .5f;
        readyKnees = 1;
        walkStride = 1.3f;
        runStride = 2.6f;
        int[] leaf = Coat.ramp(0xB0642A), gold = Coat.ramp(0xC79A3E), green = Coat.ramp(0x6E7038);
        Coat rag = Coat.cloth(Coat.ramp(0x5E5A3A)), hide = Coat.leather(DARK_HIDE);
        bottom(12.5, 5, 4, rag, rag.shade(-1), 1.7);
        loincloth(rag, 4, 7, 2);
        trunk(6, 8, 4, skin);
        chestBone.over(-3, 1, -2, 6, 7, 4, .3, Coat.leather(Coat.ramp(0x5A5230)).ink("s", 0xA88A54).on(Paint.NORTH, 2, 1, "s.s", ".s.", "s.s", ".s."));
        chestBone.over(-3, 3, -2, 6, 1, 4, .6, 0, 0, -30, hide.open());
        arms(3.8, 7, 5, 5, rag);
        // High and narrow, one eye as good as shut already, and a nose to sight along.
        skull = 7;
        crown = 8;
        chin = 5;
        tusk = 1;
        scowl = 3;
        eyeRow = 4;
        eyeRows = 1;
        eyeIn = .5;
        lobe = 2;
        face = new String[]{"..5.5..", "1.....1", ".......", "111.111", "yyk.kyy", "322.223", "3.1.1.3", "5.1.1.5"};
        head(8.5, -1, 4, -16, 5);
        // A cape and hood sewn all over with leaves, three rows of them, each its own colour.
        Coat leaves = Coat.fur(leaf);
        headBone.over(-3.5, 2, -5, 7, 8, 7, .5, leaves.on(Paint.NORTH, 0, 0, "5434543", "4___4_4", "3_____3", "3_____3", "2_____2", "2_____2", "_______", "_______").side(Paint.DOWN, (f, x, y, z, u, v, w, h) -> 0).torn(1));
        headBone.over(-2.5, 10.4, -3, 5, 1, 5, .3, leaves);
        headBone.front(-4, 10, -4.5, 1, Coat.fur(gold), " .   .  ", "... ....", "........");
        Coat quill = Coat.flat(Coat.ramp(0x3E4450));
        Model.Bone plume = headBone.bone("plume", 2.5, 10.5, -1).joined().turned(-38, 0, -14);
        plume.cut(-.5, 0, -1, 1, quill, " 45 ", "3445", "3445", "2344", " 234", " 23 ", " 2  ");
        chestBone.over(-3.5, 4.5, -2.5, 7, 4, 5, .8, leaves.torn(1));
        Model.Bone cape = chestBone.bone("cape", 0, 6.5, 3);
        cape.over(-4, -5, -.5, 8, 6, 1, .2, leaves.torn(1));
        Model.Bone hem = cape.bone("hem", 0, -4.5, 0);
        hem.over(-4.5, -6, -.2, 9, 7, 1, .1, Coat.fur(green).patches(3, false, Coat.fur(gold)).torn(3));
        // Quiver, low on the back where a long arm can find it.
        Model.Bone quiver = chestBone.bone("quiver", 2.5, 3, 4.2).turned(0, 0, -24);
        quiver.box(-1.5, -4, -1, 3, 8, 3, hide.top(1, Coat.fur(Coat.ramp(0xA89A7A))));
        for (int i = 0; i < 4; i++) quiver.box(-1.4 + i % 2 * 1.6, 4, -.8 + i / 2 * 1.5, 1, i == 1 ? 3 : 2, 1, Coat.flat(Coat.ramp(i % 2 == 0 ? 0xC8C0A8 : 0x9C4A2A)));
        for (int i = -1; i <= 1; i += 2) model.get(i > 0 ? "foreR" : "foreL").over(-1, -4, -1, 2, 4, 2, .3, i > 0 ? rag : hide.band(1, 1, Coat.flat(ROPE)));
        bow = new Bow(model, model.get("handL"), model.get("handR"), Coat.wood(Coat.ramp(0x6A4A30)), Coat.leather(RUST), Coat.flat(Coat.ramp(0xC8C0A8)), 13);
        model.mark("tip", model.get("arrowR"), 0, 0, -17).mark("eyes", headBone, 0, 4.5, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        legs(4, 1);
        draw = dial("draw");
        nock = dial("nock");
        limbs.get(footR).readyOut = 1.5f;
        limbs.get(footL).readyOut = .5f;
        limbs.get(footL).readyFront = 3.5f;
        limbs.get(footR).readyFront = -3;
        readyTurn = -38;
        arms(hand(4.8, -2.5, -1, 0, -40, 0), hand(5, 1, -4, 10, -20, 0), hand(5.5, 2, 1, 0, 0, 0),
                hand(-5, -2.5, -1.5, 0, 20, 0), hand(-7, 3, -6, -20, 30, 14), hand(-6, 2, -1, -10, 60, 0));
        loose();
        dangle("plume", 0, 7, 0, 150, 7, 60, 40);
        dangle("cape", 0, -5, 0, 60, 5, 280, 46);
        dangle("hem", 0, -6, 0, 40, 5, 240, 50);
        behind(.03, "head");
        size = new Size(.65, 1.95, 1.65).part("head", -4, 0, -7, 8, 11, 9, 1.8).part("chest", -3.5, 0, -2.5, 7, 9, 6, 1).part("hip", -3, -11.5, -2.5, 6, 14.5, 5, .9);

        // Over its shoulder for one, onto the string, and back to the ear.
        act(new Act("shoot", 1.0, 1.05, 1.6, 24, 6)).holds(.12, .3)
                .key(.18, "chest 2 -8 4 | head 0 6 0 | handR@ 4 10 5 0 80 0 | handL@ -7 3 -6 -10 20 20 | #nock 0")
                .key(.26, 's', "handR@ 3.5 10.5 4.5 0 90 0 | #nock 0")
                .key(.27, 'l', "#nock 1")
                .key(.48, "chest 0 -14 0 | head 0 12 0 | handR@ -3 6.5 -6 38 0 0 | handL@ -6.5 7 -9.5 38 0 0 | #draw 0")
                .key(.5, 'l', "#draw 1")
                .key(.86, "chest 6 -42 0 | hip 0 -8 0 | hip+ 0 -.4 1 | head -3 36 6 | handR@ 4.5 8 -2 62 0 0 | handL@ -7.5 8 -7.5 62 0 0 | #draw 1")
                .key(1, "chest 7 -45 0 | hip 0 -9 0 | hip+ 0 -.5 1.2 | head -3 39 7 | handR@ 5 8 -1.6 64 0 0 | handL@ -7.6 8 -7.6 64 0 0 | #draw 1 | #nock 1")
                .key(1.015, 'l', "#draw 0 | #nock 0")
                .key(1.08, 'o', "chest 4 -50 0 | head -2 42 4 | handR@ 7.5 8.5 3 50 20 0 | handL@ -8 6.5 -8 66 -24 0")
                .key(1.3, 's', "chest 2 -40 0 | head 0 34 0 | handR@ 7 6 1 30 0 0 | handL@ -8 6 -7 50 0 0");
        act(new Act("kick", .5, .62, 1.05, 1.7, 60).going(.4, .58, .3))
                .key(.24, "chest -8 -10 0 | hip -4 -20 0 | hip+ -1 -1 1.5 | head 6 24 0 | footR@ 0 3 4 0 -30")
                .key(.4, "chest 4 -10 0 | hip 0 -24 0 | hip+ -1.6 -.6 1 | head -2 28 0 | footR@ -1 5 1 0 10 | handR@ 8 6 0 20 20 0")
                .key(.52, 'i', "chest 24 10 0 | hip 10 14 0 | hip+ -1 .5 -1.5 | head -18 -18 0 | footR@ -2 7.5 -15.5 0 50 | handR@ 8.5 5 4 -20 0 0 | handL@ -9 6 2 20 40 0")
                .key(.62, 's', "chest 20 8 0 | hip 8 12 0 | head -16 -16 0 | footR@ -2 7 -15.5 0 50")
                .key(.8, "chest -6 0 0 | hip -2 6 0 | hip+ 0 -1.4 -1 | head 4 -4 0 | footR@ 0 0 -8 0 0 | footL@ 0 0 -1");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        if (m.aim > 0) {
            float k = m.aim * (1 - s.rooted);
            turn(p, chest, 4 * k, -8 * k, 0);
            aim(s, handR, new float[]{4.5f, 8, -2}, k, 62, 0, 0);
            aim(s, handL, new float[]{-7.5f, 8, -7.5f}, k, 62, 0, 0);
        }
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float d = Math.max(s.dial(draw), m.act == null ? Ease.over(m.aim, .3f, .6f) : 0);
        bow.bend(p, limbs.get(handR).c, d, s.dial(nock) > .5f || m.act == null && m.aim > .1f, s.point);
    }
}
