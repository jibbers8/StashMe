package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Went out one evening to see to the boats. Heavy with water, wound in its own net, and it still has hold of the anchor. */
public final class Drowned extends Human {
    public Drowned() {
        super("drowned");
        restless = .3f;
        breath = .6f;
        walkSpeed = 1;
        runSpeed = 2.8f;
        walkStride = 1.2f;
        runStride = 1.9f;
        walkDown = .7f;
        runDown = .58f;
        walkLift = 1.2f;
        runLift = 2.5f;
        hunch = 16;
        readyHunch = 20;
        runHunch = 28;
        sway = 1.8f;
        bob = 1;
        twist = 11;
        int[] flesh = Coat.ramp(0x8DB0A6, .8), sick = Coat.ramp(0xB4C2A0, .7), oil = Coat.ramp(0x2C4350, .95), weedy = Coat.ramp(0x5C8038), shell = Coat.ramp(0xB9AE98);
        Coat skin = Coat.skin(flesh), coat = Coat.cloth(oil), weed = Coat.fur(weedy), limpet = Coat.bone(shell), rope = Coat.mail(Coat.ramp(0x8A7C5A));
        joints(12.5, 2.8, 2, 7, 8, 6, 6, 8.5, -3);
        hipBone.box(-4.5, -1, -3, 9, 4, 6, coat.shade(-1));
        both("leg", b -> b.box(-2, -6, -2, 4, 7, 4, coat.shade(-1)));
        both("shin", b -> b.box(-1.5, -4, -1.5, 3, 5, 3, skin.shade(-1)).over(-2, -5, -2, 4, 5, 4, .15, Coat.leather(Human.DARK).patches(4, true, weed)));
        both("foot", b -> b.box(-2, -1.5, -4, 4, 3, 6, Coat.leather(Human.DARK).patches(4, true, weed)));
        // A belly full of the Sallows, under a coat that no longer meets.
        chestBone.box(-5, -2, -4.5, 10, 8, 8, Coat.skin(sick).ink("n", flesh[1]).on(Paint.NORTH, 4, 4, "nn"));
        chestBone.box(-5.5, 5, -3.5, 11, 6, 7, skin.shade(0).on(Paint.NORTH, 3, 2, "1...1", ".111."));
        chestBone.over(-5.5, -2, -3.5, 11, 13, 7, .55, coat.ink("b", 0xD0A040).on(Paint.NORTH, 1, 3, "b", ".", ".", ".", "b", ".", ".", ".", "b").on(Paint.NORTH, 3, 0, "0___0", "0___0", "0____", "0____", "_____", "_____", "_____", "_____", "_____", "_____", "_____", "_____", "_____").torn(2));
        both("arm", b -> b.box(-2, -6, -2, 4, 7, 4, coat).over(-2, -1, -2, 4, 2, 4, .5, coat.shade(1)));
        both("fore", b -> b.box(-1.5, -5, -1.5, 3, 6, 3, skin).over(-1.5, -3, -1.5, 3, 4, 3, .5, coat.torn(2)));
        both("hand", b -> b.box(-2, -2, -2, 4, 4, 4, skin.ink("n", 0xB9AE98).on(Paint.NORTH, 0, 1, "0.0.", "n.n.")));
        // The net, over one shoulder and trailing, with what it has caught.
        // Wide meshes, so that he is still there behind it; and the floats, which go on doing their best.
        int[] twine = Coat.ramp(0xB9A67A, .8);
        Coat net = Coat.flat(twine).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> {
            int a = f == Paint.WEST || f == Paint.EAST ? z : x, b = f < 2 ? z : y;
            boolean one = Math.floorMod(a, 4) == 0, two = Math.floorMod(b, 4) == 0;
            return one && two ? twine[5] : one || two ? twine[2] : 0;
        });
        Coat cork = Coat.flat(Coat.ramp(0xD8602C));
        chestBone.over(-5.5, 2, -4, 11, 9, 8, 1.1, 0, 0, 16, net);
        chestBone.box(-6.4, 3.4, -5.6, 2, 2, 2, cork).box(-.6, 6.2, -5.8, 2, 2, 2, cork.shade(-1)).box(4, 9.4, -5, 2, 2, 2, cork);
        Model.Bone drag = chestBone.bone("drag", -3, 5, 5);
        drag.over(-4, -11, -.5, 8, 11, 1, 0, net).box(-2, -10, -.8, 3, 2, 1, Coat.plate(Coat.ramp(0x8FA2A8)).ink("k", 0x14100F).on(Paint.SOUTH, 2, 0, "k")).box(1, -8, -.7, 2, 2, 2, limpet).box(-4.6, -5, -1, 2, 2, 2, cork).box(2.4, -12, -1, 2, 2, 2, cork.shade(-1));
        both("arm", b -> { if (b.side > 0) b.box(-2.6, -1, -2.6, 2, 2, 2, limpet).box(.6, 1, -1, 2, 1, 2, limpet); });
        chestBone.box(2, 10.6, 0, 3, 2, 3, limpet).box(-1, 10.8, 1.5, 2, 1, 2, limpet.shade(-1));
        // A face that has been under for some time, with weed for hair.
        Coat face = skin.ink("ekmw", 0xD0D8F0E0, 0x10201F, 0x1E2C2C, 0xDDE8DC);
        headBone.box(-4, 0, -4.5, 8, 8, 8, face.on(Paint.NORTH, 0, 0, "........", ".1....1.", "1kk..kk1", "1kew.ek1", ".kk..kk.", "...00...", "..mmmm..", ".mwmmwm."));
        // He only went out to see to the boats, and put his hat on for it: short before, long behind.
        Coat oilskin = Coat.leather(Coat.ramp(0x8E6E2C, .9)).patches(4, true, weed);
        headBone.over(-4, 6, -4.5, 8, 3, 8, .5, oilskin).box(-3, 9.2, -3.5, 6, 1, 6, oilskin.shade(1)).box(-6, 5.6, -6.5, 12, 1, 6, 10, 0, 0, oilskin.shade(-1)).box(-6.5, 4.4, -1, 13, 1, 9, -20, 0, 0, oilskin.shade(-1).torn(2));
        headBone.over(-4, -1, .5, 8, 6, 3, .5, weed.torn(3));
        headBone.box(-2, 1.5, -5.5, 2, 2, 1, skin.shade(1));
        Model.Bone jaw = headBone.bone("jaw", 0, .5, -1).joined();
        jaw.box(-3.5, -2.5, -4, 7, 3, 5, face.on(Paint.UP, 1, 1, "mmmmm", "mmmmm", "mmmmm").on(Paint.NORTH, 0, 0, "w.w..ww"));
        // It swallowed one of the lights on the mere, or the other way round. It shows when it opens its mouth; and in the one eye.
        gulp = headBone.bone("gulp", 0, .1, -2.4).joined().box(-2.5, -2, -1.5, 5, 2, 3, Coat.glow(MERE, 200)).index;
        glare = headBone.bone("glare", 1.5, 4.5, -4.6).joined().box(-.5, -.5, -.5, 1, 1, 1, Coat.glow(0xF0FFC8, 235)).index;
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone lock = headBone.side(i, "lock", 4.4, 6, -2.5).joined();
            lock.box(-.5, -8, -.5, 1, 8, 2, weed).box(-.5, -11, -.5, 1, 3, 1, weed.shade(1));
        }
        // The anchor. One arm of it is broken off, and not by accident.
        Model.Bone anchor = model.get("handR").bone("anchor", 0, 0, 0);
        Coat iron = Coat.plate(Coat.ramp(0x59636E)).patches(5, true, Coat.flat(Coat.ramp(0xA8562E)));
        anchor.box(-1, -1, -17, 2, 2, 22, iron).box(-1, -3, 1, 2, 6, 2, Coat.wood(Coat.ramp(0x5E4A38)));
        anchor.cut(-1, -8, -22, 2, iron,
                "     ....  ",
                "   .....   ",
                "  ...  .   ",
                " ...       ",
                "...        ",
                "...        ",
                "....       ",
                "...        ",
                " ...       ",
                "  ...      ",
                "   ...  .. ",
                "    ...... ",
                "     ..... ");
        anchor.front(-1.5, -1.5, 5, 1, iron, "...", ". .", "...");
        anchor.over(-1, -1, -4, 2, 2, 7, .5, rope);
        // For when it is asked to dinner: a napkin that has been in the lake as long as it has, and a fish fork.
        napkin = chestBone.bone("napkin", 0, 8.4, -4.4).joined().turned(8, 0, 0);
        napkin.box(-3, -7, -.6, 6, 7, 1, Coat.cloth(Coat.ramp(0xC8D0BC)).ink("r", 0x7A3A34).on(Paint.NORTH, 0, 0, "", "r.r.r.", "", "").torn(2)).box(-4, -1, -.4, 8, 1, 1, Coat.cloth(Coat.ramp(0xC8D0BC)).shade(1));
        fork = model.get("handR").bone("fork", 0, 0, 0).joined();
        fork.box(-.5, -.5, -5, 1, 1, 7, Coat.plate(Coat.ramp(0xA8AEB0))).front(-1.5, -.5, -6, 1, Coat.plate(Coat.ramp(0xA8AEB0)), "...").box(-1.5, -.5, -9, 1, 1, 3, Coat.plate(Coat.ramp(0xA8AEB0))).box(.5, -.5, -9, 1, 1, 3, Coat.plate(Coat.ramp(0xA8AEB0))).box(-.5, -.5, -8, 1, 1, 2, Coat.plate(Coat.ramp(0xA8AEB0)));
        model.mark("tip", anchor, 0, -4, -20).mark("root", anchor, 0, 0, -10).mark("eyes", headBone, 0, 4, -5).mark("mouth", headBone, 0, 1, -5).mark("hand", model.get("handL"), 0, 0, -2);
        ready();
        legs(4, 2);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1;
        limbs.get(footL).readyFront = 2.5f;
        limbs.get(footR).readyFront = -2;
        arms(hand(8.5, -3, -3, 0, -36, 90), hand(8.5, 0, -6, 10, -14, 90), hand(9, -1, -3, 6, -28, 90), hand(-8, -3, -3, 0, -30, 0), hand(-6, 6, -9, 0, 20, 0), hand(-6, 6, -9, 0, 10, 0));
        dangle("drag", 0, -10, 0, 40, 6, 340, 38);
        dangle("lockR", 0, -9, 0, 30, 5, 260, 60);
        dangle("lockL", 0, -9, 0, 30, 5, 260, 60);
        behind(.05, "head");
        size = new Size(.85, 1.8, 1.5).part("head", -4, -2, -5.5, 8, 10, 9, 1.6).part("chest", -5.5, -2, -5, 11, 13, 10, 1).part("hip", -4.5, -12, -3, 9, 15, 6, .8);

        // It only wants company.
        act(new Act("grab", .65, .8, 1.5, 1.9, 46).going(.5, .75, .8))
                .key(.28, "chest 14 10 0 | hip+ 0 -1 2 | head 8 -6 10 | handL@ -9 10 0 40 60 0 | handR@ 9 6 -2 -20 0 90 | jaw -14 0 0")
                .key(.5, "chest 20 14 0 | hip 4 0 0 | hip+ 0 -1.4 3 | head 10 -10 14 | handL@ -9 13 3 50 80 0 | handR@ 10 8 0 -30 10 90 | jaw -30 0 0 | footL@ 0 1 -2")
                .key(.66, 'i', "chest -14 -8 0 | hip -8 0 0 | hip+ 0 -2 -4 | head 14 6 -6 | handL@ -2.5 8 -13 -10 10 0 | handR@ 6 6 -11 20 0 90 | footL@ 0 0 -13 | footR@ 0 0 0 | jaw -40 0 0")
                .key(.8, 'o', "chest -18 -8 0 | hip -10 0 0 | hip+ 0 -2.6 -5 | head 18 6 -6 | handL@ -1 6 -12 -30 0 0 | handR@ 3 5 -11 40 0 90 | footR@ 0 0 -3 0 -20")
                .key(1.1, 's', "chest -10 -4 0 | hip -4 0 0 | hip+ 0 -2 -2 | head 10 0 8 | handL@ -3 4 -9 -20 0 0 | handR@ 5 3 -9 20 -10 90 | footR@ 0 0 -11 0 0 | jaw -18 0 0");
        // Hauls it up out of the water and out to the side, where one sees all of it, and then it is the anchor that is swinging him.
        act(new Act("swing", .85, 1.02, 1.8, 2.8, 130).going(.7, .95, .5))
                .key(.35, "chest 0 -34 -8 | hip 0 -16 0 | hip+ 1 -1.6 2 | head 0 34 4 | handR@ 10.5 2.5 -2 -44 -18 90 | handL@ -7 6 -7 20 20 0")
                .key(.68, "chest 6 -58 -10 | hip 0 -28 0 | hip+ 2 -2.4 3.4 | head 0 56 6 | handR@ 9.5 7 -6 -24 12 90 | handL@ -5 8 -9 30 20 0 | footL@ 0 1 -2 | jaw -16 0 0")
                .key(.87, 'i', "chest -4 -8 2 | hip -4 0 0 | hip+ 0 -2 -2 | head 6 8 0 | handR@ 9 5 -10 -10 0 90 | handL@ -9 5 -2 10 0 0 | footL@ 0 0 -10 | footR@ 0 0 0 | jaw -34 0 0")
                .key(.98, 'l', "chest -8 40 8 | hip -4 22 0 | hip+ -2 -2 -3 | head 8 -30 0 | handR@ 0 6 -12 50 6 90 | footR@ 0 0 -2 0 -20")
                .key(1.12, 'o', "chest -4 70 12 | hip -2 36 0 | hip+ -3 -1.6 -3 | head 4 -56 -10 | handR@ -7 9 -9 100 16 90 | handL@ -9 4 4 40 0 0 | footR@ 0 0 -5 0 -20")
                .key(1.42, 's', "chest -8 58 10 | hip -2 30 0 | hip+ -2.4 -2 -2 | head 4 -48 6 | handR@ -6 1 -8 90 -30 90 | footR@ 0 0 -8 0 0 | footL@ 0 0 -8 | jaw -14 0 0");
        act(new Act("rise", 9, 9, 2.3, 0, 0)).holds(.001, .3)
                .key(.001, 'l', "hip+ 0 -30 0 | chest -10 0 0 | head 10 0 0 | footR@ 0 -28 0 | footL@ 0 -28 0 | handL@ -6 14 -4 0 60 0 | handR@ 7 4 -4 0 0 90")
                .key(.5, 'o', "hip+ 0 -22 0 | footR@ 0 -22 0 | footL@ 0 -22 0 | handL@ -7 17 -5 0 40 0 | head 16 0 14")
                .key(.75, 's', "handL@ -8 11 -10 0 -10 0 | hip+ 0 -20 0 | chest -16 0 -6 | jaw -20 0 0")
                .key(1.25, 's', "hip+ 0 -10 1 | hip -18 0 0 | chest -30 0 -6 | head 34 -16 10 | footL@ 0 -8 0 | footR@ 0 0 -5 0 0 | handL@ -7 3 -8 0 -20 0 | handR@ 10 2 -4 0 -20 90")
                .key(1.7, 's', "hip+ 0 -4 1 | hip -10 0 0 | chest -20 0 0 | head 12 10 -10 | footL@ 0 0 0 | footR@ 0 0 -3 | handL@ -7 0 -4 0 -20 0")
                .key(2, "hip+ 0 -1 0 | hip 0 0 0 | chest 0 0 0 | head -4 0 6 | jaw -8 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // One leg does not do as it is told, and the head hangs.
        turn(p, head, 0, 0, 9 * (1 - s.dead) + wave(m.time * .23 + m.seed) * 5);
        turn(p, jaw, -8 - 4 * wave(m.time * .31), 0, 0);
        move(p, hip, 0, -Math.max(0, wave(s.cycle + .1)) * 1.4 * s.going * (1 - s.rooted), 0);
        turn(p, chest, 0, 0, wave(s.cycle) * 6 * s.going * (1 - s.rooted));
    }

    private static final int MERE = 0xC4EE86;
    private final Model.Bone napkin, fork;
    private final int gulp, glare;

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float k = Bones.winding(m);
        Bones.grow(p, gulp, k > 0 ? 1 : 0, k * (1 + .1f * wave(m.time * 4.7)), k > 0 ? 1 : 0);
        Bones.grow(p, glare, 1.9f * k, 1.9f * k, 1.3f * k);
        if (m.mood == Motion.TABLE && m.moodIn > .3f && s.dead == 0) return;
        for (int i = 6; i < 9; i++) p.set[napkin.index * 9 + i] = p.set[fork.index * 9 + i] = .001f;
    }
}
