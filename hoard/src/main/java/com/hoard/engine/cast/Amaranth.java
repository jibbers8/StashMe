package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Amaranth, who was Prince Alder. Eleven years in the last of the light have left nothing on him that could be called a fault, and that is what is
 * wrong with him. He wears half a sun on his back. At his side there is a boy's sword with a blue cord, and it is the only blue thing in the whole
 * west. Bit 1 of {@link Motion#lost} is a shaft of light in his hands, bit 2 the sword drawn, bit 4 that the sun on his back is out and the years
 * have found him.
 */
public final class Amaranth extends Gilded {
    public static final int LIGHT = 1, STEEL = 2, DUSK = 4;
    private static final double K = 1.28;
    private final int light, steel, worn, disc, mask, grip;
    private final int[] gilt = new int[7], grey = new int[7];
    private int locks;

    public Amaranth() {
        super("amaranth");
        restless = .12f;
        breath = .5f;
        hunch = -3;
        readyHunch = 0;
        runHunch = 10;
        walkSpeed = 1.4f;
        runSpeed = 5;
        walkStride = 1.7f;
        runStride = 3.1f;
        walkDown = .66f;
        walkLift = 1.5f;
        runLift = 4;
        bob = .3f;
        runBob = .9f;
        sway = .2f;
        twist = 3;
        runTwist = 9;
        swing = 1.4f;
        int[] flesh = Coat.ramp(0xE0CDB2, .6), robe = Coat.ramp(0x6A2231, .95), shade = Coat.ramp(0x481826, .95), fair = Coat.ramp(0xE0C178, .8), ash = Coat.ramp(0xA8A6A2, .8), blue = Coat.ramp(0x1F2F5E, 1);
        Coat skin = Coat.skin(flesh), cloth = Coat.cloth(robe), under = Coat.cloth(shade), hem = cloth.bottom(1, gold).ink("g", GOLD[4]).on(Paint.NORTH, 4, 2, "g.g", "g.g", "g.g", "g.g", "g.g", "g.g", "g.g");
        joints(18.5, 2.5, 3, 6.1, 11.2, 7.2, 7.2, 15.2, -.3);
        hipBone.box(-4, -2, -2.5, 8, 6, 5, under);
        hipBone.over(-4.5, 1.4, -3, 9, 2, 6, .35, gold.shade(-1)).box(-1.5, .8, -4, 3, 3, 1, gold.shade(1));
        both("leg", b -> b.box(-1.5, -8.5, -1.5, 3, 9, 3, under.shade(-1)));
        both("shin", b -> b.box(-1.5, -7, -1.5, 3, 8, 3, skin).over(-1.5, -7, -1.5, 3, 4, 3, .25, poured(skin)));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 2, 6, skin.shade(-1)).over(-1.5, -1.5, -4, 3, 1, 6, .2, gold));
        skirts(hem, 10, 7, 17);
        chestBone.box(-4.5, 0, -2.5, 9, 13, 5, cloth.ink("gk", GOLD[4], GOLD[2]).on(Paint.NORTH, 0, 0, "gg..k..gg", ".g..k..g.", ".gg.k.gg.", "..g.k.g..", "..ggkgg..", "...gkg...", "...gkg...", "....g....", "....g....", "....g...."));
        // High in the waist, and broad where it lies on him like the two halves of a shell.
        chestBone.over(-4.5, 3, -2.5, 9, 1, 5, .3, gold.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone a = pad(i);
            a.over(-1.8, -1.6, -2.5, 4, 3, 5, .6, 0, 0, i * -14, cloth.shade(1).bottom(1, gold)).box(-1.6, 1.6, -3.2, 5, 1, 6, 0, 0, i * -18, gold.shade(1));
        }
        both("arm", b -> b.box(-1.5, -7, -1.5, 3, 8, 3, cloth).over(-1.5, -6.6, -1.5, 3, 3, 3, .3, cloth.shade(-1)));
        // Gold to the elbow, where he has held what one cannot hold.
        both("fore", b -> b.box(-1, -6.6, -1, 2, 7, 2, gold).over(-1.5, -1.4, -1.5, 3, 2, 3, .35, poured(cloth)));
        for (int i = 1; i >= -1; i -= 2) {
            Model.Bone sleeve = model.get(i > 0 ? "foreR" : "foreL").bone("sleeve", 0, -.6, .8);
            sleeve.over(-1.5, -9, -1, 3, 9, 3, .3, cloth.shade(-1).bottom(1, gold).side(Paint.NORTH, NOTHING).side(Paint.UP, NOTHING).side(Paint.DOWN, NOTHING));
        }
        both("hand", b -> b.box(-1.5, -2, -1.5, 3, 3, 3, gold.on(Paint.NORTH, 0, 0, "...", "1.1", "1.1")).box(-1.5, -3, -1.5, 1, 1, 2, gold).box(.5, -3.4, -1.5, 1, 2, 2, gold).box(-.5, -3.6, -1.4, 1, 2, 2, gold.shade(1)));
        chestBone.box(-1.5, 12.5, -1.5, 3, 4, 3, skin.shade(-1)).over(-3.5, 12, -2.5, 7, 2, 5, .3, gold.shade(-1));
        // A face one would know again. The half of it the sun was on has gone over to it.
        int[] shine = {GOLD[2], GOLD[3], GOLD[4], GOLD[5]};
        Coat face = skin.ink("ekmbs", 0xD0FFD890, 0x6A4636, 0xB07A62, flesh[1], flesh[2]);
        headBone.box(-3.5, 0, -4, 7, 9, 7, face.on(Paint.NORTH, 0, 0, ".......", ".......", ".......", ".bb.bb.", ".ke.ek.", ".......", ".......", "..mmm..", "s.....s"));
        headBone.box(-.5, 2.8, -4.9, 1, 3, 1, skin.shade(1)).box(-1.5, -.7, -4.1, 3, 1, 3, skin);
        for (int i = -1; i <= 1; i += 2) headBone.box(i > 0 ? 3.1 : -4.1, 3.2, -1, 1, 3, 2, i > 0 ? skin.shade(-1) : gold);
        Model.Bone lids = headBone.bone("lids", 0, 5, -4.1).joined();
        lids.over(-2.5, -1, 0, 2, 1, 1, .06, skin.shade(-1)).over(.5, -1, 0, 2, 1, 1, .06, skin.shade(-1));
        for (int i = -1; i <= 1; i += 2) headBone.side(i, "brow", 1.6, 6.2, -4.1).joined().box(-1, -.5, -.4, 2, 1, 1, 0, 0, 6, Coat.flat(fair).shade(-1));
        Coat leaf = Coat.flat(GOLD).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> shine[Coat.pick(x + 9, y >> 1, 3, 3) + (v == 0 ? 1 : 0)] & 0xFFFFFF | 0x28000000);
        Model.Bone m = headBone.bone("mask", 0, 0, 0).joined();
        m.over(-3.5, 0, -4, 4, 9, 7, .22, leaf.ink("ek", 0xF0FFF0C0, INK).on(Paint.NORTH, 0, 0, "_...", "__..", "_...", "_kk.", "_ek.", "_...", "__..", "___.", "__..").side(Paint.EAST, NOTHING).side(Paint.UP, NOTHING));
        // Hair twice over, as it is and as it ought to be by now: only ever one of them to be seen.
        hairs(headBone, (b, c) -> b.over(-3.5, 5, -4, 7, 4, 7, .5, c.on(Paint.NORTH, 0, 0, ".......", "..___..", "._____.", "_______").side(Paint.DOWN, NOTHING)).box(-4.3, 3, -2.4, 1, 3, 3, c).box(3.3, 3, -2.4, 1, 3, 3, c), fair, ash, "cap");
        Model.Bone t1 = headBone.bone("hair", 0, 7, 3).joined(), t2 = t1.bone("hair2", 0, -7, .2).joined(), t3 = t2.bone("hair3", 0, -6, 0).joined();
        hairs(t1, (b, c) -> b.box(-3.5, -7, -.6, 7, 8, 2, c), fair, ash, "a");
        hairs(t2, (b, c) -> b.box(-3.5, -6, -.5, 7, 7, 1, c.shade(-1)), fair, ash, "b");
        hairs(t3, (b, c) -> b.box(-3, -7, -.5, 6, 8, 1, c.torn(3)), fair, ash, "c");
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone l = headBone.side(i, "lock", 3.9, 6, -2).joined();
            hairs(l, (b, c) -> b.box(-.5, -10, -.5, 1, 10, 2, c.torn(2)), fair, ash, "d");
        }
        cloak(cloth.shade(-1).bottom(1, gold).ink("g", GOLD[3]).on(Paint.SOUTH, 0, 0, "g..........g"), 11, 12.4, 3.6, 10, 0);
        // Half a sun, without rays, over the two lines of the sea: it stands on a yoke across his shoulders, a little behind his head.
        Model.Bone d = chestBone.bone("disc", 0, 13, 4.6).joined();
        int[] hot = {GOLD[3], GOLD[4], GOLD[5], 0xFFE9A8};
        Coat plate = gold.side(Paint.NORTH, (f, x, y, z, u, v, w, h) -> {
            double r = Math.hypot(x + .5, y - 1.5);
            return r > 11.2 ? GOLD[5] & 0xFFFFFF | 0x50000000 : r > 9.4 ? GOLD[2] & 0xFFFFFF | 0x20000000 : (r > 4.6 ? hot[2] : hot[3]) & 0xFFFFFF | (r > 4.6 ? 0x90000000 : 0xC8000000);
        });
        d.front(-13, 2, 0, 1, plate, half(13, 12.8)).box(-14, 0, -.5, 28, 1, 2, gold.shade(1)).box(-10, -2, -.5, 20, 1, 2, gold.shade(-1));
        for (int i = -1; i <= 1; i += 2) d.box(i > 0 ? 3.4 : -4.4, -1.4, -6, 1, 1, 7, gold.shade(-1)).box(i * 5.2 - .5, -2, 0, 1, 3, 1, gold.shade(-1));
        // A boy's sword. It is too short for him by now.
        Coat iron = Coat.plate(STEEL_), hide = Coat.leather(Coat.ramp(0x4A3A30)), cord = Coat.cloth(blue);
        Model.Bone w = hipBone.bone("worn", -4.6, 1.6, 0).turned(-116, 0, 8);
        w.box(-.5, -1, -15, 1, 2, 14, hide).box(-.5, -1, -16, 1, 2, 1, iron).box(-1, -1.5, -2, 2, 3, 2, iron.shade(-1));
        Model.Bone hilt = w.bone("hilt", 0, 0, 0);
        hilt.box(-.5, -2.5, 0, 1, 5, 1, iron).box(-.5, -.5, 1, 1, 1, 4, cord).box(-.5, -1, 5, 1, 2, 1, iron);
        w.box(-1, -2.6, -4, 2, 3, 1, cord.shade(1)).box(-.5, -6, -4.4, 1, 4, 1, cord);
        Model.Bone s = sword("handR", 24, iron, iron.shade(-1), cord, false);
        Model.Bone tie = s.bone("tie", 0, -.5, 3.6).joined();
        tie.box(-.5, -5, -.5, 1, 5, 1, cord.shade(1));
        // What comes in between two shutters, late in the afternoon, and lies across the floor; and he has picked it up.
        Model.Bone l = model.get("handR").bone("light", 0, 0, 0);
        // Only the heart of it: what it throws about it is no box and is put there by whoever draws it.
        // His hall is cream and gold, so it is the red of the last of it along the edge that one sees coming.
        l.box(-.5, -.5, -44, 1, 1, 60, Coat.glow(0xFFD27A, 252)).box(-.5, .4, -41, 1, 1, 50, Coat.glow(0xC8341A, 240)).box(-.5, -1.4, -36, 1, 1, 42, Coat.glow(0xC8341A, 240));
        model.mark("tip 3", l, 0, 0, -44).mark("root 3", l, 0, 0, -18).mark("eyes", headBone, 0, 4.5, -4.5).mark("mouth", headBone, 0, 1.5, -4.5).mark("sun", d, 0, 6, -1).mark("palm", model.get("handL"), 0, -2, 0).mark("hand", model.get("handR"), 0, -2, 0);
        ready();
        legs(4, 2);
        limbs.get(footL).readyFront = 3.4f;
        limbs.get(footR).readyFront = -3;
        limbs.get(footR).readyOut = 1.4f;
        arms(hand(7.6, -2, -2, 4, -40, 0), hand(6.4, 4, -6, 6, 10, 20), hand(7.6, 2, -3, 6, -10, 10), hand(-7.6, -2, -2, 0, -30, 0), hand(-7.6, 1, -4, 0, -10, 0), hand(-7.4, 1, -3, 0, -20, 0));
        twoHands("lightR", 0, 0, 16, 0);
        grip = dial("grip");
        light = l.index;
        steel = s.index;
        worn = hilt.index;
        disc = d.index;
        mask = m.index;
        // As if the air about him were honey.
        dangle("hair", 0, -7, 0, 46, 7, 160, 40);
        dangle("hair2", 0, -6, 0, 26, 6, 150, 46);
        dangle("hair3", 0, -7, 0, 20, 5, 140, 50);
        dangle("lockR", 0, -10, 0, 40, 7, 160, 34);
        dangle("lockL", 0, -10, 0, 40, 7, 160, 34);
        dangle("sleeveR", 0, -8, 3, 24, 5, 220, 80);
        dangle("sleeveL", 0, -8, 3, 24, 5, 220, 80);
        dangle("tieR", 0, -5, 0, 20, 3, 260, 90);
        dangle("skirt", 0, -17, 0, 46, 6, 300, 58);
        dangle("train", 0, -17, 0, 40, 6, 300, 62);
        dangle("sideR", 0, -17, 0, 60, 7, 300, 40);
        dangle("sideL", 0, -17, 0, 60, 7, 300, 40);
        dangle("cloak", 0, -10, 0, 60, 7, 320, 42);
        dangle("cloak2", 0, -10, 0, 34, 6, 300, 42);
        dangle("cloak3", 0, -10, 0, 24, 5, 280, 46);
        behind(.04, "head");
        size = new Size(.9, 2.6, 2.25).part("head", -4, -1, -4.5, 8, 11, 8, 1.6).part("chest", -5, 0, -3.5, 10, 14, 7, 1).part("hip", -4.5, -17, -3.5, 9, 21, 7, .8);
        beams();
        boy();
        ended(K);
    }

    private static final int[] STEEL_ = Coat.ramp(0xA4ACB4);

    private interface Lock {
        void on(Model.Bone b, Coat c);
    }

    /** The same hair in both colours, each on a bone of its own. */
    private void hairs(Model.Bone on, Lock what, int[] now, int[] then, String name) {
        Model.Bone a = on.bone("gilt " + name, 0, 0, 0).joined(), b = on.bone("grey " + name, 0, 0, 0).joined();
        what.on(a, Coat.fur(now));
        what.on(b, Coat.fur(then));
        gilt[locks] = a.index;
        grey[locks++] = b.index;
    }

    /** The upper half of a round plate, for {@link Model.Bone#front}. */
    private static String[] half(int r, double rim) {
        String[] rows = new String[r];
        for (int j = 0; j < r; j++) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 2 * r; i++) b.append(Math.hypot(i - r + .5, r - j - .5) < rim ? '.' : ' ');
            rows[j] = b.toString();
        }
        return rows;
    }

    /** What he does with the light. There is never any hurry in it. */
    private void beams() {
        // A hand put up into it, and closed.
        act(new Act("take", .9, .9, 1.7, 0, 0)).holds(.16, .35).big(K)
                .key(.5, 's', "chest 8 -14 0 | hip 2 0 0 | head 20 -10 0 | hip+ 0 .6 0 | handR@ 6.4 20 -5 0 84 0 | handL@ -8 1 -2 10 -30 0")
                .key(.9, 's', "chest 10 -16 0 | head 22 -12 0 | hip+ 0 1 0 | handR@ 6 21.4 -4.6 0 88 0")
                .key(1.24, 's', "chest -2 -24 0 | hip 0 -8 0 | head 0 20 0 | hip+ 0 -1 0 | handR@ 7 9 -7 0 40 0 | #grip 1")
                .key(1.5, "chest 0 -30 0 | handR@ 4 6 -8 -12 20 0");
        // Level, over his hip, and a long way.
        act(new Act("stab", .86, 1, 1.8, 5.6, 18).going(.66, .92, 1.5)).big(K)
                .key(.3, "chest 2 -34 0 | hip 0 -14 0 | hip+ 0 -.8 2 | head -2 32 0 | handR@ 6.6 6.4 0 24 2 0 | #grip 1 | footL@ 0 .8 2")
                .key(.64, 's', "chest 5 -46 0 | hip 2 -20 0 | hip+ 0 -2 4 | head -5 44 0 | handR@ 7 7.6 5.4 42 2 0 | footL@ 0 1.6 5")
                .key(.87, 'i', "chest -10 12 0 | hip -6 8 0 | hip+ 0 -3 -4 | head 11 -14 0 | handR@ 2 8.4 -12 -16 1 0 | footL@ 0 0 -24 | footR@ 0 0 -3 0 -24")
                .key(1, 'o', "chest -11 15 0 | hip -7 10 0 | hip+ 0 -3.4 -4.6 | head 12 -18 0 | handR@ 1.6 8.2 -12.4 -18 0 0")
                .key(1.34, 's', "chest -6 -4 0 | hip -3 0 0 | hip+ 0 -2 -2 | head 7 2 0 | handR@ 4 6 -7 0 6 0 | footR@ 0 0 -14 0 0");
        // One turn of the wrist, as if he were putting out candles.
        act(new Act("sweep", .96, 1.2, 2.1, 4.9, 190).going(.8, 1.08, .5)).big(K)
                .key(.34, "chest 4 -30 0 | hip 0 -12 0 | hip+ 0 .2 1 | head -3 28 0 | handR@ 7.4 11.6 -2 -36 24 0 | #grip 1")
                .key(.72, 's', "chest 6 -60 -6 | hip 2 -28 0 | hip+ .6 -.6 2 | head -4 54 3 | handR@ 7.6 11.4 2 -82 14 0 | footL@ 0 1 1")
                .key(.97, 'i', "chest -4 -10 0 | hip -2 -2 0 | hip+ 0 -1.4 -1.4 | head 4 10 0 | handR@ 5 7.6 -9.6 -28 2 0 | footL@ 0 0 -8")
                .key(1.2, 'l', "chest -4 58 5 | hip -2 30 0 | hip+ -.8 -1.4 -2 | head 3 -50 0 | handR@ -4 7.6 -8.6 76 2 0 | footR@ 0 0 -2 0 -18")
                .key(1.38, 'o', "chest 0 70 6 | hip 0 36 0 | hip+ -1 -1 -1.6 | head 0 -60 0 | handR@ -5.4 9 -7 98 8 0")
                .key(1.74, 's', "chest 0 30 2 | hip 0 12 0 | hip+ 0 -.6 0 | head 0 -26 0 | handR@ 0 7 -8 40 20 0 | footR@ 0 0 -8 0 0");
        // The same once more, before one has finished being glad.
        act(new Act("again", .46, .6, 1.5, 5.6, 18).going(.3, .52, 1)).big(K)
                .key(.24, 's', "chest 2 -26 0 | hip 0 -12 0 | hip+ 0 -1.6 2 | head -2 26 0 | handR@ 6.6 7 2 30 2 0 | #grip 1 | footL@ 0 1 2")
                .key(.47, 'i', "chest -12 14 0 | hip -7 8 0 | hip+ 0 -3.2 -4.4 | head 13 -16 0 | handR@ 1.8 9.4 -12.4 -18 4 0 | footL@ 0 0 -16 | footR@ 0 0 -2 0 -24")
                .key(.6, 'o', "chest -13 17 0 | hip -8 10 0 | hip+ 0 -3.6 -4.8 | head 14 -20 0 | handR@ 1.4 9.2 -12.8 -20 3 0")
                .key(.96, 's', "chest -6 -4 0 | hip -3 0 0 | hip+ 0 -2 -2 | head 7 2 0 | handR@ 4 6 -7 0 6 0 | footR@ 0 0 -10 0 0");
        // He does not hurry after anybody. He turns where he stands, and the light has gone round the whole hall before he has.
        act(new Act("round", .94, 1.2, 2.1, 4.9, 340)).big(K).holds(.12, .4)
                .key(.34, "chest 4 -30 0 | hip 0 -14 0 | hip+ 0 .2 1 | head -3 28 0 | handR@ 7.6 10 -1 -60 12 0 | handL@ -6 6 -6 0 10 0")
                .key(.62, 's', "chest 5 -56 -5 | hip 0 -30 0 | hip+ 0 .4 1.4 | head -4 54 0 | handR@ 8.4 9 2 -98 6 0 | handL@ -9 7 -2 30 20 0 | footL@ 0 1 -1")
                .key(.78, 'i', "chest 0 -20 -4 | hip -2 150 0 | hip+ 0 -.6 0 | head 0 34 0 | handR@ 8 8 -7 -46 2 0 | handL@ -10 8 2 50 20 0 | footR@ -4 .6 0 150 0 | footL@ 4 1 0 150 0")
                .key(.95, 'l', "chest -3 0 -2 | hip -2 330 0 | hip+ 0 -1.2 -1 | head 2 6 0 | handR@ 5 7.8 -10 -18 0 0 | handL@ -10 8 2 50 20 0 | footR@ 0 .8 0 340 0 | footL@ 0 0 0 340 0")
                .key(1.2, 'l', "chest -3 46 4 | hip 0 384 0 | hip+ -.6 -1.2 -1 | head 2 -40 0 | handR@ -4 8 -8.6 72 2 0 | footR@ 0 0 0 360 0 | footL@ 0 0 0 360 0")
                .key(1.6, 's', "chest 0 24 2 | hip 0 370 0 | hip+ 0 -.6 0 | head 0 -22 0 | handR@ 1 7 -8 36 16 0 | handL@ -6 4 -2 20 -10 0")
                .key(2.1, 's', "chest 0 0 0 | hip 0 360 0 | head 0 0 0 | footR@ 0 0 0 360 0 | footL@ 0 0 0 360 0");
        // He weighs it, and lets you have it.
        act(new Act("cast", 1.06, 1.1, 2, 0, 0)).big(K)
                .key(.36, "chest 4 -36 0 | hip 0 -16 0 | hip+ 0 -.4 1.4 | head -3 34 0 | handR@ 8 13 -1 -4 10 0 | handL@ -5 9 -10 0 10 0")
                .key(.84, 's', "chest 12 -54 -4 | hip 4 -24 0 | hip+ 0 -.8 4 | head -10 50 2 | handR@ 8.4 16.4 5.4 2 6 0 | handL@ -3 11 -12 0 20 0 | footL@ 0 2.4 -1 0 10")
                .key(1.07, 'i', "chest -14 24 4 | hip -8 12 0 | hip+ 0 -2 -4 | head 14 -24 0 | handR@ 4 12 -13 4 -10 0 | handL@ -8 4 2 20 -20 0 | footL@ 0 0 -9 | footR@ 0 0 0 0 -22")
                .key(1.24, 'o', "chest -18 36 6 | hip -9 18 0 | hip+ 0 -2.6 -4.6 | head 17 -34 0 | handR@ -1 5 -11 30 -40 0")
                .key(1.6, 's', "chest -8 16 2 | hip -4 8 0 | hip+ 0 -1.2 -2 | head 8 -14 0 | handR@ 3 1 -7 16 -40 0 | footR@ 0 0 -6 0 0");
        // Upright, and down on its end: and there is noon where he stands.
        act(new Act("noon", 1.24, 1.36, 2.6, 3, 360)).holds(.16, .4).big(K)
                .key(.5, 's', "chest 6 0 0 | hip+ 0 .4 1 | head 12 0 0 | handR@ 2.4 15 -7 0 88 0 | handL@ -2 11 -7 0 60 0")
                .key(1, 's', "chest 13 0 0 | hip 4 0 0 | hip+ 0 1.6 1.4 | head 16 0 0 | handR@ 1.6 20 -6 0 90 0 | handL@ -1.6 16 -6 0 70 0 | footL@ 0 .6 1 0 -14 | footR@ 0 .4 0 0 -14")
                .key(1.25, 'i', "chest -14 0 0 | hip -7 0 0 | hip+ 0 -4.4 -1 | head 4 0 0 | handR@ 1.6 11.6 -9 0 90 0 | handL@ -1.6 8 -9 0 70 0 | footL@ 0 0 -3 | footR@ 0 0 3 0 -20")
                .key(1.9, 's', "chest -16 0 0 | hip+ 0 -4.8 -1 | head -6 0 0");
        // He lowers the end of it at you, and it goes on as far as there is any room, and then he looks slowly along the hall.
        act(new Act("gaze", 1.35, 3.9, 4.8, 0, 0)).holds(.2, .5).big(K)
                .key(.5, 's', "chest 4 -30 0 | hip 0 -12 0 | hip+ 0 -.6 1.6 | head -2 28 0 | handR@ 6.6 9 -1 20 34 0 | #grip 1")
                .key(1.1, 's', "chest 2 -40 0 | hip 0 -18 0 | hip+ 0 -1.6 2.4 | head -2 38 0 | handR@ 6.4 7 1 34 0 0 | footL@ 0 0 -3")
                .key(1.4, 'o', "chest 5 -40 0 | hip+ 0 -2 3.4 | handR@ 6.4 7.4 2.4 34 0 0 | footL@ 0 0 -3")
                .key(3.9, 'l', "chest 4 -40 0 | hip+ 0 -2 3 | handR@ 6.4 7.2 2 34 -1 0")
                .key(4.3, 's', "chest -6 -14 0 | hip -2 -6 0 | hip+ 0 -1.6 0 | head -10 12 0 | handR@ 6 3 -5 10 -20 0");
        act(new Act("reel", 9, 9, 1.3, 0, 0)).holds(.06, .4).big(K)
                .key(.12, 'o', "chest 18 -18 6 | hip 6 0 0 | hip+ 0 -1 3.4 | head 14 10 -8 | handR@ 10 8 -1 -50 30 40 | handL@ -9 9 -5 20 50 0 | footR@ 0 0 8")
                .key(.55, 's', "chest -6 -6 3 | hip -2 0 0 | hip+ 0 -2 2 | head -14 4 4 | handR@ 8 2 -5 -20 -30 20 | handL@ -3 7 -6 -40 20 0")
                .key(.95, 's', "chest -2 0 0 | head 4 0 0");
        // He has been sitting with his back to the door and his face to the sea. He gets up as one does for a visitor at the end of a long day.
        act(new Act("wake", 3.3, 3.3, 3.5, 0, 0)).holds(.001, .4).big(K)
                .key(.001, 'l', "hip+ 0 -5.5 0 | footR@ .6 0 -6 | footL@ -.6 0 -6 | handR@ 6 1.6 -6 20 0 0 | handL@ -6 1.6 -6 -20 0 0 | head 8 0 0")
                .key(.8, 's', "hip+ 0 -5.5 0 | head -14 0 0 | chest -4 0 0")
                .key(1.4, 's', "hip+ 0 -5 -2.4 | hip -14 0 0 | chest -18 0 0 | head 14 0 0 | handR@ 7 1 -7 0 -30 0 | handL@ -7 1 -7 0 -30 0")
                .key(2.1, 's', "hip+ 0 0 -4.6 | hip 0 0 0 | chest 4 0 0 | head 2 0 0 | handR@ 7.6 -1 -2 0 -40 0 | handL@ -7.6 -1 -2 0 -40 0")
                .key(2.8, 's', "hip+ 0 0 -4.6 | chest 2 0 0 | head -4 0 7 | handR@ 7 3 -7 -10 10 90 | handL@ -7 3 -7 10 10 -90");
        // The sun on his back goes out. He puts a hand round behind him for it, like somebody feeling for a chair.
        act(new Act("dusk", 9, 9, 4.4, 0, 0)).holds(.08, .5).big(K)
                .key(.16, 'o', "chest -22 0 0 | hip -8 0 0 | hip+ 0 -3 -3 | head -10 0 0 | handR@ 8 4 -7 -10 20 0 | handL@ -8 4 -7 10 20 0 | footL@ 0 0 -6")
                .key(.9, 's', "chest -12 26 0 | hip -4 0 0 | hip+ 0 -3 -2 | head -4 40 0 | handR@ 7 2 -6 0 -20 0 | handL@ -5 13 4 60 60 0")
                .key(1.7, 's', "chest -26 0 0 | hip -10 0 0 | hip+ 0 -6 0 | head -22 0 0 | handR@ 3 7 -8 20 40 90 | handL@ -3 7 -8 -20 40 -90 | footR@ 0 0 4 0 -40")
                .key(2.5, 's', "chest -24 0 0 | head -26 0 4 | handR@ 3 8 -8 20 50 90 | handL@ -3 8 -8 -20 50 -90")
                // And then he remembers that there was something before all this.
                .key(3.1, 's', "chest -6 24 0 | hip -2 8 0 | hip+ 0 -2 0 | head -10 10 0 | handR@ -4.6 1 -4 70 -40 0 | handL@ -7 -1 -3 0 -20 0 | footR@ 0 0 2 0 0")
                .key(3.45, 'i', "chest 2 -16 0 | hip 0 -6 0 | hip+ 0 -.6 0 | head 0 14 0 | handR@ 7 8 -9 -10 40 20")
                .key(3.9, 's', "chest 2 -20 0 | head 2 20 0 | handR@ 5 9 -8 0 84 0 | handL@ -7 1 -3 0 -20 0");
    }

    /** What somebody taught him when he was fourteen, and told him would be enough. */
    private void boy() {
        act(new Act("slash", .6, .74, 1.3, 3.3, 110).going(.44, .7, 1.3)).big(K)
                .key(.24, "chest 4 -26 -3 | hip 0 -10 0 | hip+ .4 -.8 1.8 | head -3 24 0 | handR@ 7.4 11 0 -14 84 -16 | handL@ -6 6 -6 10 20 0")
                .key(.46, 's', "chest 8 -36 -5 | hip 2 -16 0 | hip+ .6 -1 2.8 | head -6 34 0 | handR@ 7.2 13 2 -10 116 -26 | footL@ 0 1 -1")
                .key(.62, 'i', "chest -9 16 5 | hip -5 8 0 | hip+ 0 -1.8 -2.8 | head 7 -14 0 | handR@ 2.4 6 -10 12 0 -42 | handL@ -7 3 1 20 0 0 | footL@ 0 0 -21 | footR@ 0 0 0 0 -14")
                .key(.74, 'o', "chest -14 42 8 | hip -6 20 0 | hip+ -.4 -2.4 -3.4 | head 10 -36 0 | handR@ -4.8 1.4 -7 70 -32 -52 | footR@ 0 0 -5 0 -24")
                .key(1, 's', "chest -12 36 7 | hip -5 16 0 | hip+ -.4 -2 -2.6 | head 8 -32 0 | handR@ -4.4 1.2 -6.4 64 -34 -50 | footR@ 0 0 -14 0 0");
        act(new Act("return", .54, .7, 1.3, 3.3, 120).going(.4, .64, .9)).big(K)
                .key(.2, "chest -4 34 4 | hip 0 16 0 | hip+ -.6 -1.8 1 | head 3 -32 0 | handR@ -4 4 -7.4 78 -10 96")
                .key(.4, 's', "chest -2 46 5 | hip 0 22 0 | hip+ -1 -2.2 1.8 | head 2 -44 0 | handR@ -5 5 -6.4 98 0 100 | footL@ 0 .8 -1")
                .key(.56, 'i', "chest 0 -6 -3 | hip -2 -2 0 | hip+ .4 -1.4 -2.4 | head 1 4 0 | handR@ 4 8 -10 -4 6 84 | footL@ 0 0 -14 | footR@ 0 0 0 0 -12")
                .key(.7, 'o', "chest 8 -40 -6 | hip 2 -18 0 | hip+ .8 -.8 -2.4 | head -5 36 0 | handR@ 8 12 -3 -70 40 78 | footR@ 0 0 -4 0 -20")
                .key(.98, 's', "chest 5 -34 -4 | hip 0 -14 0 | hip+ .6 -.8 -1.8 | head -3 30 0 | handR@ 7.6 10 -3 -58 34 60 | footR@ 0 0 -12 0 0");
        // The one she was proud of: two quick steps with the point low, and up under the guard. She has shown it to you as well.
        act(new Act("rush", .96, 1.1, 2, 3.9, 24).going(.5, 1.02, 3.6)).big(K)
                .key(.3, 's', "chest 2 -30 0 | hip 0 -14 0 | hip+ 0 -3 2.4 | head -2 28 0 | handR@ 7.4 1 0 20 -14 60 | handL@ -5 7 -8 20 20 0")
                .key(.52, 's', "chest -4 -36 0 | hip -2 -16 0 | hip+ 0 -4 2 | head 4 34 0 | handR@ 7.4 .6 2 26 -18 70 | footL@ 0 1 -4")
                .key(.74, "chest -14 -26 0 | hip -6 -10 0 | hip+ 0 -4.4 -1 | head 14 24 0 | handR@ 7 1 0 18 -14 76 | footL@ 0 0 -30 | footR@ 0 1 -14 0 -20")
                .key(.97, 'i', "chest -8 16 0 | hip -6 10 0 | hip+ 0 -3 -4.6 | head 8 -16 0 | handR@ 2 9.4 -12 -14 20 90 | handL@ -8 4 4 0 0 0 | footL@ 0 0 -60 | footR@ 0 0 -36 0 -20")
                .key(1.1, 'o', "chest -8 20 0 | hip+ 0 -3.2 -5 | handR@ 1.6 10 -12.4 -18 24 90 | footR@ 0 0 -38 0 -26")
                .key(1.5, 's', "chest -12 6 0 | hip -5 2 0 | hip+ 0 -3.4 -2.4 | head 4 -6 0 | handR@ 4 3 -8 -6 -20 50 | handL@ -5 4 -5 0 -10 0 | footR@ 0 0 -50 0 0");
        // From where he has nearly let go of it, and up: she used to call that the one for tired people.
        act(new Act("scoop", .66, .82, 1.4, 3.4, 90).going(.48, .7, 1.4)).big(K)
                .key(.28, "chest -6 30 4 | hip -2 14 0 | hip+ -.6 -2.6 1.6 | head 4 -28 0 | handR@ -4 1 -6 110 -30 90 | handL@ -7 2 -2 10 0 0")
                .key(.48, 's', "chest -10 44 6 | hip -3 22 0 | hip+ -1 -3.8 2.4 | head 8 -42 0 | handR@ -6 .6 -3 138 -28 90 | footL@ 0 1 -1")
                .key(.67, 'i', "chest -4 -2 -2 | hip -4 0 0 | hip+ 0 -2 -3 | head 5 2 0 | handR@ 2 6 -11.4 8 10 70 | handL@ -8 4 3 30 0 0 | footL@ 0 0 -22 | footR@ 0 0 0 0 -16")
                .key(.82, 'o', "chest 12 -30 -6 | hip 3 -12 0 | hip+ .6 .4 -3 | head -8 26 0 | handR@ 7.4 15.4 -6 -36 88 60 | footR@ 0 0 -6 0 -24")
                .key(1.1, 's', "chest 8 -24 -4 | hip 2 -8 0 | hip+ .4 0 -2 | head -5 22 0 | handR@ 7.2 14 -5 -30 96 40 | footR@ 0 0 -16 0 0");
        // All the way round and a little further than he meant: it has been eleven years.
        act(new Act("spin", .78, 1, 1.9, 3.5, 330).going(.5, .84, .6)).big(K)
                .key(.26, "chest 3 -30 -3 | hip 0 -14 0 | hip+ 0 -1 1.4 | head -2 28 0 | handR@ 8 7 0 -80 6 -90 | handL@ -5 7 -7 0 10 0")
                .key(.48, 's', "chest 3 -48 -5 | hip 0 -26 0 | hip+ .4 -1.8 2 | head -2 42 0 | handR@ 8.4 6.6 2.4 -112 2 -90 | footL@ 0 1.6 -2")
                .key(.63, 'i', "chest -4 -14 -6 | hip -2 160 0 | hip+ 0 -2 0 | head 2 34 0 | handR@ 7.6 7 -7 -50 2 -90 | handL@ -10 9 2 50 30 0 | footR@ -4 1 -3 160 0 | footL@ 4 1 -4 160 0")
                .key(.79, 'l', "chest -8 8 -4 | hip -3 338 0 | hip+ 0 -2.6 -1.4 | head 4 6 0 | handR@ 5 7 -10.6 -10 0 -90 | handL@ -10 9 2 50 30 0 | footR@ 0 1 -5 340 0 | footL@ 0 0 -6 340 0")
                .key(1, 'l', "chest -10 50 8 | hip -2 386 0 | hip+ -1 -3 -1.4 | head 6 -40 0 | handR@ -5 5 -7.4 84 -10 -84 | footR@ 0 0 -6 360 0 | footL@ 0 0 -8 360 0")
                // He has to catch himself.
                .key(1.24, 's', "chest -18 40 10 | hip -5 378 0 | hip+ -1.6 -3.8 -2.4 | head 4 -30 -4 | handR@ -5 1 -6 90 -40 -60 | handL@ -9 2 -4 20 -10 0 | footL@ 0 0 -14 360 0")
                .key(1.9, 's', "chest 0 0 0 | hip 0 360 0 | hip+ 0 0 0 | head 0 0 0 | footR@ 0 0 -7.5 360 0 | footL@ 0 0 -7.5 360 0");
        // With both hands, and everything he has left, which is his own weight.
        act(new Act("hew", .98, 1.12, 2.2, 3.7, 50).going(.72, 1.02, 2.4)).big(K)
                .key(.34, "chest 6 -14 -3 | hip 0 -8 0 | hip+ .2 0 1.8 | head -3 16 0 | handR@ 5 13 -3 -8 96 0 | handL@ 1 12 -3 0 60 0")
                .key(.72, 's', "chest 18 -16 -5 | hip 5 -8 0 | hip+ .4 1 3 | head -12 20 0 | handR@ 4 17 1 -4 140 0 | handL@ 1 16 1 0 90 0 | footL@ 0 4 -6 0 16 | jaw -14 0 0")
                .key(.99, 'i', "chest -24 8 2 | hip -14 4 0 | hip+ 0 -5 -5 | head 18 -6 0 | handR@ .6 4 -12 2 -16 0 | handL@ -1.4 3 -11 0 -10 0 | footL@ 0 0 -36 0 0 | jaw -34 0 0")
                .key(1.12, 'o', "chest -32 10 3 | hip -16 4 0 | hip+ 0 -6.4 -5.4 | head 20 -8 0 | handR@ .2 -2 -10 2 -52 0 | handL@ -1.6 -2 -9 0 -40 0 | footR@ 0 0 -14 0 -30")
                .key(1.6, 's', "chest -30 4 -2 | hip -12 2 0 | hip+ .4 -5.4 -3 | head 6 0 4 | handR@ 1 -1 -8.6 0 -60 0 | jaw -16 0 0");
        // He has to stop for it. He had forgotten that one does.
        act(new Act("pant", 9, 9, 2.1, 0, 0)).holds(.3, .4).big(K)
                .key(.5, 's', "chest -26 0 0 | hip -10 0 0 | hip+ 0 -4 1 | head -6 0 0 | handR@ 7 0 -7 0 -50 0 | handL@ -5 0 -6 -10 -60 0")
                .key(.95, 's', "chest -16 0 2 | head 8 0 -3 | hip+ 0 -3 1").key(1.4, 's', "chest -25 0 -1 | head -6 0 2 | hip+ 0 -4.2 1").key(1.8, 's', "chest -12 0 0 | head 2 0 0 | hip+ 0 -2 0");
    }

    @Override
    protected void mood(Pose p, Motion m, State s) {
        if (m.mood != Motion.SIT) {
            super.mood(p, m, s);
            return;
        }
        // With his hands on his knees and his face to the sea.
        float k = Ease.soft(m.moodIn) * (1 - s.dead) * (1 - s.rooted), g = (float) K;
        move(p, hip, 0, -5.5 * g * k, 0);
        turn(p, head, 4 * k, 0, 0);
        foot(s, footR, .6f * k, 0, -6 * k, 0);
        foot(s, footL, -.6f * k, 0, -6 * k, 0);
        aim(s, handR, new float[]{6 * g, 1.6f * g, -6 * g}, k, 20, 0, 0);
        aim(s, handL, new float[]{-6 * g, 1.6f * g, -6 * g}, k, -20, 0, 0);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float g = (float) K;
        if ((m.lost & DUSK) != 0) {
            // All of it at once.
            float k = (1 - s.dead) * (1 - m.broken), t = m.time;
            turn(p, chest, (-9 + 2.4f * wave(t * .42)) * k, 0, 0);
            turn(p, head, 5 * k, 0, 2 * k);
            move(p, hip, 0, (-.8 + .3 * wave(t * .42)) * k, 0);
        }
        if ((m.lost & LIGHT) != 0) {
            float k = s.ready * (1 - s.rooted) * (1 - s.running);
            s.point[0] = 3.4f * g;
            s.point[1] = 5 * g;
            s.point[2] = -7.4f * g;
            aim(s, handR, s.point, k, -10, 34, 0);
            turn(p, chest, 0, -38 * k, 0);
            turn(p, head, 0, 30 * k, 0);
            s.dial[grip] += Math.max(s.ready, s.running) * (1 - s.rooted);
        }
        if ((m.lost & STEEL) != 0) {
            float k = s.ready * (1 - s.rooted) * (1 - s.running);
            s.point[0] = 4.4f * g;
            s.point[1] = 4.6f * g;
            s.point[2] = -8 * g;
            aim(s, handR, s.point, k, 6, 30, 20);
            s.point[0] = -6 * g;
            s.point[1] = 4 * g;
            s.point[2] = -4.4f * g;
            aim(s, handL, s.point, k, 20, 30, 0);
            turn(p, chest, 0, -16 * k, 0);
            turn(p, head, 0, 13 * k, 0);
        }
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        boolean dusk = (m.lost & DUSK) != 0;
        show(p, light, (m.lost & LIGHT) != 0);
        show(p, steel, (m.lost & STEEL) != 0);
        show(p, worn, (m.lost & STEEL) == 0);
        show(p, disc, !dusk);
        show(p, mask, !dusk);
        for (int i = 0; i < locks; i++) {
            show(p, gilt[i], !dusk);
            show(p, grey[i], dusk);
        }
        // His eyes are never open further than they need to be.
        if (lids >= 0) p.set[lids * 9 + 7] = Math.max(dusk ? .001f : .3f, p.set[lids * 9 + 7]);
    }

    private static void show(Pose p, int bone, boolean is) {
        if (!is) for (int i = 6; i < 9; i++) p.set[bone * 9 + i] = .001f;
    }
}
