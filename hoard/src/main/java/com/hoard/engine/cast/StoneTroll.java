package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Sat down on the giants' stairs for a rest, some time ago. There is a tree on him. The rock comes off if you hit it hard enough, and he minds. */
public final class StoneTroll extends Biped {
    private final int boulder, held;
    private final int[] shell = new int[8];

    public StoneTroll() {
        super("stone troll");
        restless = .3f;
        breath = 1.8f;
        hunch = 30;
        readyHunch = 34;
        runHunch = 42;
        knees = 1;
        readyKnees = 2.5f;
        runKnees = 2;
        walkSpeed = 1.3f;
        runSpeed = 4;
        walkStride = 1.9f;
        runStride = 3.2f;
        walkDown = .68f;
        runDown = .54f;
        walkLift = 3;
        runLift = 5;
        bob = 1.6f;
        runBob = 2;
        sway = 3;
        twist = 12;
        swing = 8;
        runSwing = 11;
        int[] slate = Coat.ramp(0x747A88, .85), belly = Coat.ramp(0x6A5C70, .8), lichen = Coat.ramp(0x8E9A52);
        Coat rock = Coat.rock(slate).patches(9, false, Coat.fur(lichen)), low = Coat.rock(slate).shade(-1), hide = Coat.skin(belly), snow = HollowArmour.RIME;
        Model.Bone hipB = model.root("hip", 0, 14, 2);
        hipB.box(-8, -4, -5, 16, 9, 11, hide.shade(-1));
        Model.Bone s1 = hipB.bone("rock1", 0, 0, 0).joined();
        s1.over(-8, -5, -6, 16, 5, 13, .4, low.on(Paint.NORTH, 5, 0, "______", "______", "______", "_____", "_____").torn(2));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hipB.side(i, "leg", 5, -1, 0);
            leg.box(-3.5, -6, -3.5, 7, 8, 7, hide.shade(-1));
            Model.Bone shin = leg.bone("shin", 0, -5.5, 0);
            shin.box(-3.5, -5, -3.5, 7, 7, 7, low);
            shin.bone("foot", 0, -5.5, 0).box(-4.5, -2.5, -6, 9, 4, 10, rock.shade(-1).on(Paint.NORTH, 0, 1, "55.55.55.", "55.55.55."));
        }
        Model.Bone c = hipB.bone("chest", 0, 4, 0);
        c.box(-9, -1, -7, 18, 9, 13, hide.on(Paint.NORTH, 3, 2, "1..........1", "", "..1......1..", "", "1..........1"));
        c.box(-11, 7, -7, 22, 12, 15, hide);
        // What he wears is what fell on him.
        Model.Bone s2 = c.bone("rock2", 0, 0, 0).joined();
        s2.box(-12, 9, 0, 24, 13, 10, rock).box(-9, 21, 1, 17, 4, 8, rock.shade(1)).box(-10, 0, 3, 20, 10, 6, low);
        s2.box(-8, 24.6, 2, 13, 1, 6, snow).box(5, 21.7, 1, 6, 1, 7, snow).box(-12, 21.7, 3, 4, 1, 6, snow).box(-3, 25.3, 3, 6, 1, 4, snow);
        // The tree is a small one. It has not been there as long as he has.
        Coat bark = Coat.shaft(Coat.ramp(0x5E4636)), needles = Coat.fur(Coat.ramp(0x3E6650));
        Model.Bone tree = s2.bone("tree", 5, 24, 5).turned(-24, 0, -12);
        tree.box(-1, -1, -1, 2, 5, 2, bark).box(-4, 3, -4, 8, 2, 8, needles.shade(-1).torn(1)).box(-3, 5, -3, 6, 3, 6, needles.torn(1)).box(-2, 8, -2, 4, 3, 4, needles.shade(1).torn(1)).box(-1, 11, -1, 2, 2, 2, needles.shade(1));
        tree.box(-2.4, 7.9, -2.4, 4, 1, 4, snow).box(-3.4, 4.9, -1, 3, 1, 4, snow);
        Model.Bone s3 = c.bone("rock3", 0, 0, 0).joined();
        s3.box(-9, 9, -8.6, 8, 8, 3, 0, 4, 3, rock).box(1.5, 10, -8.4, 7, 7, 3, 0, -4, -4, rock.shade(1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone arm = c.side(i, "arm", 13.5, 16, -1);
            arm.box(-3.5, -11, -3.5, 7, 13, 7, hide);
            Model.Bone cap = arm.bone(i > 0 ? "rock4" : "rock5", 0, 0, 0).joined();
            cap.box(-5, -3, -5.5, 10, 9, 11, 0, 0, i * -8, rock).box(-4, 5.4, -4, 7, 2, 8, 0, 0, i * -8, rock.shade(1)).box(-3, 7.2, -3, 5, 1, 6, 0, 0, i * -8, snow);
            Model.Bone fore = arm.bone("fore", 0, -10.5, 0);
            fore.box(-4, -11, -4, 8, 13, 8, hide.shade(0));
            Model.Bone cuff = fore.bone(i > 0 ? "rock6" : "rock7", 0, 0, 0).joined();
            cuff.box(-5, -11, -5, 10, 9, 10, rock).box(i > 0 ? 3 : -6, -8, -3, 3, 7, 6, rock.shade(1));
            Model.Bone hand = fore.bone("hand", 0, -13, 0);
            hand.box(-5, -5, -5, 10, 9, 10, rock.shade(-1).on(Paint.NORTH, 0, 2, "55.55.55.5", "44.44.44.4", "44.44.44.4", "33.33.33.3", "1111111111").on(Paint.DOWN, 1, 1, "11111111", "1......1", "1......1", "11111111"));
        }
        // The head sits in front of all that, low, with a jaw like a doorstep.
        Model.Bone h = c.bone("head", 0, 14, -7);
        Coat face = Coat.rock(slate).shade(1).ink("ek", 0xE0FFC24A, 0x15131A);
        h.box(-5, -3, -8, 10, 9, 9, face.on(Paint.NORTH, 0, 2, "4444444444", "kkkk11kkkk", "kekk11kkek", "kkk1111kkk", "..1....1.."));
        h.box(-6, 3.4, -9.4, 12, 3, 4, rock.shade(1)).box(-4, 6, -7, 8, 2, 7, rock).box(-3, 7.8, -6, 6, 1, 5, snow);
        h.box(-1.5, -1, -10, 3, 5, 3, face.shade(1).on(Paint.NORTH, 0, 3, "1.1"));
        Model.Bone jawB = h.bone("jaw", 0, -1.5, -2).joined();
        jawB.box(-6, -4, -8.4, 12, 4, 10, face.shade(-1).on(Paint.UP, 1, 1, "kkkkkkkkkk", "kkkkkkkkkk", "kkkkkkkkkk", "kkkkkkkkkk", "kkkkkkkkkk"));
        Coat tooth = Coat.bone(Coat.ramp(0xC8C0A4));
        jawB.box(-6.4, -.4, -8.2, 2, 3, 2, tooth).box(4.4, -.4, -8.2, 2, 2, 2, tooth).box(-2, -.4, -8, 2, 1, 1, tooth).box(1, -.4, -8, 1, 1, 1, tooth);
        // A beard of icicles, and he has never noticed.
        Coat icicle = Coat.plate(Coat.ramp(0x9CD0EA, .7));
        jawB.box(-4, -7, -7.6, 1, 3, 1, icicle).box(-1.6, -9, -7.8, 1, 5, 1, icicle).box(.6, -7.6, -7.6, 1, 4, 1, icicle).box(3, -6.4, -7.6, 1, 3, 1, icicle);
        for (int i = -1; i <= 1; i += 2) h.side(i, "ear", 5, 1.5, -2).joined().turned(0, -20, -20).box(0, -2, -1, 4, 4, 2, rock);
        // Something he keeps for throwing.
        Model.Bone b = model.get("handR").bone("boulder", 0, -9, 0);
        b.box(-7, -7, -7, 14, 13, 14, Coat.rock(slate)).box(-5, 5.5, -5, 10, 2, 9, rock.shade(1)).box(-8.4, -4, -4, 2, 8, 8, low).box(-4, -4, -8.6, 8, 8, 2, rock).box(-4, 7, -3, 7, 1, 6, snow);
        model.mark("tip", model.get("handR"), 0, -4, -4).mark("tip 2", model.get("handL"), 0, -4, -4).mark("ball", b, 0, 0, 0).mark("mouth", h, 0, -2, -10).mark("eyes", h, 0, 2, -9).mark("weak", h, 0, 1.5, -10);
        ready();
        boulder = b.index;
        held = dial("boulder");
        for (int i = 1; i < shell.length; i++) shell[i] = model.get(model.has("rock" + i) ? "rock" + i : "rock" + i + (i % 2 == 0 ? "R" : "L")).index;
        legs(6, 4);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 2.5f;
        limbs.get(footL).readyFront = 3;
        limbs.get(footR).readyFront = -3;
        arms(hand(17, -6, -9, 0, 0, 0), hand(17, -2, -14, 16, 10, 0), hand(17, -5, -12, 0, 0, 0));
        dangle("tree", 0, 10, 0, 160, 7, -40, 16);
        behind(.06, "head");
        size = new Size(1.9, 3, 2.2).part("head", -6, -6, -10, 12, 15, 11, 1.8).part("chest", -12, -1, -9, 24, 27, 19, .8).part("hip", -8, -14, -6, 16, 19, 13, .8);

        heaved(.76);
        act(new Act("punch", .85, 1, 1.75, 3.4, 40).going(.7, .92, 1))
                .key(.35, "chest 6 -30 0 | hip 0 -12 0 | hip+ 1 -2 3 | head -4 28 0 | handR@ 19 6 2 0 10 0")
                .key(.7, "chest 12 -46 0 | hip 2 -20 0 | hip+ 2 -3 5 | head -8 42 0 | handR@ 19 11 8 0 20 0 | handL@ -13 4 -17 -20 20 0 | footL@ 0 2 -3 0 10 | jaw -14 0 0")
                .key(.87, 'i', "chest -10 26 0 | hip -6 14 0 | hip+ 0 -4.4 -6 | head 8 -24 0 | handR@ 7 8 -26 -10 0 0 | handL@ -19 2 0 0 0 0 | footL@ 0 0 -20 0 0 | footR@ 0 0 -1 | jaw -32 0 0")
                .key(1, 'o', "chest -12 34 0 | hip -7 18 0 | hip+ 0 -5 -7 | head 9 -30 0 | handR@ 4 7 -27 -18 0 0 | footR@ 0 0 -5 0 -20")
                .key(1.32, 's', "chest -8 24 0 | hip -4 12 0 | hip+ 0 -4 -4 | head 6 -20 0 | handR@ 9 1 -21 0 0 0 | footR@ 0 0 -13 0 0 | jaw -10 0 0");
        act(new Act("slam", 1.1, 1.24, 2.3, 3.4, 360).going(.95, 1.14, .5))
                .key(.4, "chest 6 0 0 | hip+ 0 -3 2 | handR@ 15 14 -12 20 40 0 | handL@ -15 14 -12 -20 40 0 | head -6 0 0")
                .key(.8, "chest 34 0 0 | hip 10 0 0 | hip+ 0 2 4 | head -24 0 0 | handR@ 8 33 -6 10 100 0 | handL@ -8 33 -6 -10 100 0 | jaw -24 0 0")
                .key(.98, "chest 40 0 0 | hip 12 0 0 | hip+ 0 3 5 | head -28 0 0 | handR@ 7 34 -3 10 112 0 | handL@ -7 34 -3 -10 112 0 | jaw -34 0 0")
                .key(1.11, 'i', "chest -10 0 0 | hip -8 0 0 | hip+ 0 -4 -5 | head 14 0 0 | handR@ 8 -6 -22 8 -40 0 | handL@ -8 -6 -22 -8 -40 0 | footR@ 0 0 -8 | footL@ 0 0 -8 | jaw -40 0 0")
                .key(1.17, 'l', "chest -14 0 0 | hip+ 0 -6.4 -6")
                .key(1.28, 'o', "chest -10 0 0 | hip+ 0 -4.6 -5")
                .key(1.75, 's', "chest -11 0 0 | hip -8 0 0 | hip+ 0 -5.4 -5 | head 10 0 0 | jaw -14 0 0")
                .key(2.02, "chest -4 0 0 | hip -2 0 0 | hip+ 0 -2 -1 | head 4 0 0 | handR@ 15 -3 -16 0 0 0 | handL@ -15 -3 -16 0 0 0");
        // Digs it out of the ground, which takes him a moment.
        act(new Act("throw", 1.6, 1.68, 2.5, 18, 10)).holds(.12, .35)
                .key(.4, "chest -16 0 0 | hip -10 0 0 | hip+ 0 -6 -2 | head 20 0 0 | handR@ 7 -5 -18 0 -30 0 | handL@ -7 -5 -18 0 -30 0 | #boulder 0")
                .key(.44, 'l', "#boulder 1")
                .key(.75, 's', "chest -10 0 0 | hip+ 0 -7 -1 | handR@ 7 -2 -18 0 -30 0 | handL@ -7 -8 -18 0 -30 0 | jaw -14 0 0")
                .key(1.2, "chest 24 -14 0 | hip 6 -8 0 | hip+ 0 0 4 | head -16 12 0 | handR@ 10 31 -4 0 100 0 | handL@ -11 26 -8 0 90 0 | jaw -10 0 0")
                .key(1.42, "chest 32 -18 0 | hip 8 -10 0 | hip+ 0 .6 5.4 | head -22 16 0 | handR@ 10 32 0 0 120 0 | handL@ -9 28 -8 0 90 0 | footL@ 0 2 -4 0 12 | jaw -26 0 0")
                .key(1.59, 'i', "chest 0 12 0 | hip -4 8 0 | hip+ 0 -2 -5 | head 4 -10 0 | handR@ 8 21 -22 0 20 0 | handL@ -18 8 -4 0 0 0 | footL@ 0 0 -9 0 0 | #boulder 1 | jaw -40 0 0")
                .key(1.6, 'l', "#boulder 0")
                .key(1.78, 'o', "chest -12 22 0 | hip -8 12 0 | hip+ 0 -4 -6 | head 12 -18 0 | handR@ 4 0 -24 0 -30 0 | footR@ 0 2 -1 0 -20")
                .key(2.1, 's', "chest -8 14 0 | hip -5 8 0 | hip+ 0 -4 -4 | head 8 -10 0 | handR@ 8 -3 -20 0 -10 0 | footR@ 0 0 0 0 0 | jaw -10 0 0");
        act(new Act("roar", 9, 9, 2.1, 0, 0)).holds(.2, .4)
                .key(.4, "chest -8 0 0 | hip+ 0 -4 1 | head 4 0 0 | handR@ 12 -4 -18 0 0 0 | handL@ -12 -4 -18 0 0 0")
                .key(.72, 'o', "chest 34 0 0 | hip 8 0 0 | hip+ 0 1 0 | head 0 0 0 | handR@ 24 14 -4 -20 40 0 | handL@ -24 14 -4 20 40 0 | jaw -42 0 0")
                .key(1, "chest 36 4 3 | head 2 -8 -4 | jaw -46 0 0")
                .key(1.3, "chest 36 -4 -3 | head 2 8 4 | jaw -44 0 0")
                .key(1.6, "chest 28 0 0 | head 0 0 0 | handR@ 22 10 -6 -10 30 0 | handL@ -22 10 -6 10 30 0 | jaw -34 0 0");
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        for (int i = 6; i < 9; i++) p.set[boulder * 9 + i] = Math.max(.001f, s.dial(held));
        // It comes off him a piece at a time, the front of him first.
        // A blow rings in him: every stone on him jumps, one after another, and sits down again.
        if (m.struck > 0 && s.dead == 0) for (int i = 1; i < shell.length; i++) {
            float k = m.struck * m.struck, hop = Math.abs(wave((1 - m.struck) * 1.7 + i * .19)) * k;
            move(p, shell[i], 0, hop * 1.1, 0);
            turn(p, shell[i], 0, 0, wave((1 - m.struck) * 3 + i * .31) * 2.2 * k);
        }
        p.set[jaw * 9] -= Math.toRadians(9) * m.struck * m.struck;
        for (int i = 0; i < ORDER.length; i++) {
            boolean gone = m.bare * ORDER.length > i + .5f;
            float t = ending(m);
            // While we are in him he comes apart along every seam, and shuts again on the blow.
            if (t > .35f) move(p, shell[ORDER[i]], (i % 3 - 1) * 1.6 * seams(t), (i & 1) * 1.4 * seams(t), -1.8 * seams(t));
            if (gone) for (int j = 6; j < 9; j++) p.set[shell[ORDER[i]] * 9 + j] = .001f;
        }
    }

    private static float seams(float t) {
        return Ease.over(t, .35f, 1.27f) * (1 - Ease.over(t, 1.38f, 1.46f)) * (1 + .15f * wave(t * 9));
    }

    private static final int[] ORDER = {3, 6, 5, 7, 4, 1, 2};

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        Ogre.Heft h = Ogre.Heft.of(m, s, .9f, .42f);
        float f = s.cycle * 2 - (float) Math.floor(s.cycle * 2), alive = 1 - s.dead, w = s.going * (1 - s.rooted) * alive, k = h.swing * (1 - s.rooted) * alive;
        // A step is put down and then leant on, like a stone being walked across a yard.
        move(p, hip, 0, -1.8 * Ogre.Heft.thud(f, 0) * w, 0);
        turn(p, chest, -2 * Ogre.Heft.thud(f, .1f) * w, 0, 0);
        turn(p, head, -3 * Ogre.Heft.thud(f, .2f) * w, 0, 0);
        // He goes round all in one piece, over the foot that stays; only the head is ahead of it.
        turn(p, head, 0, 14 * k, 0);
        turn(p, chest, 0, 7 * k, 8 * k);
        move(p, hip, -2.4 * k, -.8 * Math.abs(k), 0);
        float sink = h.sink * alive;
        move(p, hip, 0, 5 * sink, 0);
        turn(p, chest, 9 * sink, 0, 0);
    }

    /** He hardly goes with it at all, and is slow about that. It is the stones that jump: see below. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        float hit = m.struck;
        m.struck = 0;
        super.react(p, m, s);
        m.struck = hit;
        if (s.dead > 0 || !(m.kept instanceof Ogre.Heft)) return;
        Ogre.Heft h = (Ogre.Heft) m.kept;
        // With his rock off he is only flesh, and feels it more.
        float q = (1 - .5f * s.rooted) * (1 - .4f * m.broken) * (.6f + .7f * m.bare), on = h.on * q, side = h.side * q;
        move(p, hip, side * 1.2, 0, -on * 1.2);
        turn(p, chest, -on * 6, side * 2, -side * 6);
        turn(p, head, on * 3, -side * 8, side * 3);
    }
}
