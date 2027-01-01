package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** A lord of the barrows, buried with every candle in the parish. They are still lit. He carries the snuffer, and he takes it personally. */
public final class CandleWight extends Human {
    public CandleWight() {
        super("candle wight");
        restless = .5f;
        breath = .5f;
        walkSpeed = 1.3f;
        runSpeed = 3.6f;
        hunch = 3;
        readyHunch = 5;
        runHunch = 14;
        bob = .4f;
        runBob = .7f;
        sway = .3f;
        twist = 4;
        walkStride = 1.4f;
        runStride = 2.4f;
        int[] robe = Coat.ramp(0x4C3A50, .85), trim = Coat.ramp(0xA98438);
        Coat bone = Coat.bone(OLD_BONE), cloth = Coat.cloth(robe), gold = Coat.plate(trim), wax = Coat.skin(WAX);
        joints(15, 2.4, 3, 6, 11, 6.5, 7, 13.5, -1);
        hipBone.box(-3.5, -1, -2.5, 7, 5, 5, cloth.shade(-1));
        both("leg", b -> b.box(-1, -7, -1, 2, 8, 2, bone));
        both("shin", b -> b.box(-1, -6, -1, 2, 7, 2, bone));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 2, 6, gold.shade(-1)));
        skirts(cloth.bottom(3, cloth.shade(-1)).band(9, 1, gold).torn(2), 10, 7, 15);
        chestBone.box(-4.5, 0, -2.5, 9, 13, 5, cloth.on(Paint.NORTH, 3, 0, "0.0", "0.0", "0.0", "0.0"));
        ribs(bone, 8, 3, 3, 7);
        chestBone.over(-4.5, 0, -2.5, 9, 13, 5, .5, cloth.on(Paint.NORTH, 2, 1, "_____", "_____", "_____", "_____", "_____", "_____", "_____", "_____", "6___6").side(Paint.DOWN, NOTHING));
        hipBone.over(-4.5, 1, -3, 9, 2, 6, .6, gold.ink("r", 0x9E2B2B).on(Paint.NORTH, 3, 0, ".rr.", ".rr."));
        // A collar of gold leaves, high behind the head.
        chestBone.over(-6, 11, -4, 12, 2, 8, .3, gold.ink("r", 0x9E2B2B).on(Paint.NORTH, 1, 0, "r..r..r..r"));
        chestBone.front(-6, 12, 3.2, 1, gold, " .  .  .  . ", " .. .  . .. ", " .......... ", "............");
        Coat cloakCloth = Coat.cloth(Coat.ramp(0x6A2E34, .85));
        cloak(cloakCloth.bottom(1, gold.shade(-1)), 10, 11.5, 3.6, 8, 3);
        both("arm", b -> b.box(-1.5, -6, -1.5, 3, 7, 3, cloth).over(-2, -2, -2, 4, 4, 4, .4, 0, 0, -8, gold.band(2, 1, cloth)));
        both("fore", b -> {
            b.box(-1, -6, -1, 2, 7, 2, bone);
            b.over(-1.5, -3, -1.5, 3, 4, 3, .4, cloth.shade(-1));
        });
        for (int i = 1; i >= -1; i -= 2) {
            Model.Bone sleeve = model.get(i > 0 ? "foreR" : "foreL").bone("sleeve", 0, -1, 1.5);
            sleeve.over(-1, -6, -.5, 2, 6, 3, .3, cloth.shade(-1).torn(2));
        }
        both("hand", b -> b.box(-1.5, -2, -1.5, 3, 4, 3, bone.on(Paint.NORTH, 0, 0, "...", "1.1", "...", "1.1")).box(-.6, .4, -1.8, 1, 1, 1, gold));
        // The skull, tall, and the wax that has run down it.
        skull(Coat.bone(BONE), 0xFFB347, true);
        headBone.over(-4, 5, -5, 8, 4, 8, .4, wax.on(Paint.NORTH, 0, 1, "...__...", ".._____.", "________").torn(2).side(Paint.DOWN, NOTHING));
        headBone.box(-4.7, 0, -3, 1, 6, 2, wax).box(3.7, 1, 0, 1, 5, 2, wax).box(-2, 3, 3, 3, 5, 1, wax);
        headBone.over(-4.5, 7, -5.5, 9, 1, 9, .3, gold);
        double[][] at = {{-3.5, -4.5, 4}, {0, -5, 6}, {3.5, -4.5, 3}, {-4, 0, 5}, {4, 0, 5}, {-3, 3, 3}, {1.5, 3, 4}};
        for (int i = 0; i < at.length; i++) {
            int tall = (int) at[i][2];
            headBone.box(at[i][0] - 1, 8, at[i][1] - .5, 2, tall, 2, wax.on(Paint.NORTH, 0, 1, "5.", ".5")).box(at[i][0] - 1.4, 8, at[i][1] - 1, 1, tall - 2, 1, wax.shade(1));
            flame(headBone, "flame" + i, at[i][0], 8 + tall, at[i][1] + .5, 1, 0xFF9A2E, 0xFFE39A).joined();
        }
        for (int i = -1; i <= 1; i += 2) {
            chestBone.box(i * 5 - 1, 12.4, -1, 2, i > 0 ? 3 : 2, 2, wax);
            flame(chestBone, i > 0 ? "flameA" : "flameB", i * 5, i > 0 ? 15.4 : 14.4, 0, 1, 0xFF9A2E, 0xFFE39A).joined();
        }
        // The snuffer: a shaft as long as he is, with a tall brass cone on the end of an arm.
        Model.Bone s = model.get("handR").bone("snuffer", 0, 0, 0);
        Coat pole = Coat.shaft(Coat.ramp(0x4A3630));
        s.box(-.5, -.5, -20, 1, 1, 36, pole).over(-.5, -.5, -4, 1, 1, 8, .35, Coat.leather(DARK)).box(-1, -1, 15, 2, 2, 2, gold).box(-1, -1, -21, 2, 2, 3, gold).box(-.5, 1, -23, 1, 2, 5, gold).box(-.5, -1, -24, 1, 3, 1, gold);
        snuffer = s.index;
        Model.Bone b = s.bone("cone", 0, -1, -23.5);
        // One looks into it as he comes: a rim worn bright, soot, and the last one he put out, which has not quite understood.
        Coat cup = gold.ink("kre", 0x1C1512, 0x5A2216, 0xD0FF8A2E).on(Paint.DOWN, 0, 0, "55555", "5krk4", "5rer4", "5krk3", "54433");
        b.box(-1, -2, -1, 2, 2, 2, gold).box(-1.5, -5, -1.5, 3, 3, 3, gold).box(-2.5, -8, -2.5, 5, 3, 5, cup);
        gasp = b.bone("gasp", 0, -7.8, 0).joined().box(-1.5, -1, -1.5, 3, 1, 3, Coat.glow(0xFF9A2E, 190)).box(-.5, -2, -.5, 1, 1, 1, Coat.glow(0xFFE39A, 235)).index;
        model.mark("tip", b, 0, -5, 0).mark("root", s, 0, 0, -12).mark("cone", b, 0, -8, 0).mark("eyes", headBone, 0, 4, -5).mark("mouth", headBone, 0, 1, -5).mark("crown", headBone, 0, 13, 0).mark("weak", chestBone, 0, 8, -3.2);
        for (int i = 0; i < OUT.length; i++) lights[i] = model.get(OUT[i]).index;
        ready();
        legs(4, 1.5);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = .8f;
        limbs.get(footL).readyFront = 3;
        limbs.get(footR).readyFront = -2.5f;
        readyTurn = -16;
        arms(hand(9.5, 2, -4, 0, 84, 0), hand(3.4, 5, -8.6, -34, 46, 0), hand(7.5, 3, -2, 10, 30, 0), hand(-6.5, -1.5, -2, 0, 0, 0), hand(-6, 6, -7, 0, 30, 0), hand(-7, 3, -2, 0, 0, 0));
        twoHands("snufferR", 0, 0, 9, 1);
        hangSkirts(15);
        hangCloak(8);
        dangle("sleeveR", 0, -6, 0, 40, 5, 280, 60);
        dangle("sleeveL", 0, -6, 0, 40, 5, 280, 60);
        dangle("coneR", 0, -7, 0, 40, 2.4, 300, 60);
        behind(.04, "head");
        size = new Size(.8, 2.4, 2.05).part("head", -4.5, -1, -5.5, 9, 14, 9, 1.6).part("chest", -5, 0, -4, 10, 13, 8, 1).part("hip", -5, -15, -4, 10, 18, 8, .8);

        // The brass end, held out to the side where one sees it, and then once round, flat.
        act(new Act("swipe", .75, .92, 1.6, 3.4, 150).going(.62, .86, .5))
                .key(.3, "chest 4 -40 0 | hip 0 -18 0 | hip+ .6 -1 2 | head -2 40 0 | handR@ 9 9 1 -22 28 0 | #grip 0")
                .key(.6, "chest 6 -56 0 | hip 0 -26 0 | hip+ 1 -1.8 3 | head -2 54 0 | handR@ 8.5 11 0 -28 32 0 | footL@ 0 1 -2 | jaw -12 0 0")
                .key(.77, 'i', "chest -4 0 2 | hip -4 4 0 | hip+ 0 -1.6 -2 | head 4 0 0 | handR@ 7 7 -9 -6 2 60 | #grip -1 | handL@ -9 6 0 0 20 0 | footL@ 0 0 -10 | footR@ 0 0 0 | jaw -26 0 0")
                .key(.88, 'l', "chest -6 42 6 | hip -4 22 0 | hip+ -1 -1.6 -2.6 | head 4 -34 0 | handR@ 0 7 -11 60 0 70 | footR@ 0 0 -2 0 -20")
                .key(1, 'o', "chest -4 62 8 | hip -2 32 0 | hip+ -1.4 -1.4 -2.6 | head 4 -52 0 | handR@ -6 8 -8 104 6 70 | handL@ -10 6 4 40 20 0 | #grip -1")
                .key(1.26, 's', "chest -2 50 6 | hip -2 26 0 | hip+ -1 -1.2 -1.6 | head 2 -42 0 | handR@ -5 6 -8 90 10 40 | footR@ 0 0 -8 0 0 | footL@ 0 0 -8 | #grip -.6 | jaw -6 0 0");
        // Every flame on him stands up straight, and so does your hair.
        act(new Act("wail", .9, 1.3, 2, 2.4, 360)).holds(.2, .4)
                .key(.4, "chest -16 0 0 | hip+ 0 -3 1 | head -10 0 0 | handR@ 5 6 -8 20 60 0 | handL@ -3 7 -8 -20 60 0 | #grip -1 | jaw -4 0 0")
                .key(.7, "chest -20 0 0 | hip+ 0 -4 1.4 | head -16 0 0 | handR@ 4.5 7 -8 20 64 0 | handL@ -3 8 -8 -20 60 0")
                .key(.92, 'i', "chest 18 0 0 | hip 4 0 0 | hip+ 0 1.5 -1 | head 22 0 0 | handR@ 13 12 0 -30 80 0 | handL@ -13 13 0 0 70 0 | jaw -40 0 0")
                .key(1.12, "chest 20 0 3 | head 26 0 -5 | jaw -44 0 0")
                .key(1.36, "chest 18 0 -3 | head 24 0 5 | jaw -40 0 0")
                .key(1.6, 's', "chest 6 0 0 | hip 0 0 0 | hip+ 0 0 0 | head 6 0 0 | handR@ 9 8 -3 0 70 0 | handL@ -9 8 -3 0 40 0 | jaw -14 0 0 | #grip -.6");
        // Reaches out over you, slowly, and puts you out.
        act(new Act("snuff", 1.2, 1.32, 2.2, 3.6, 24).going(1, 1.24, .4))
                .key(.4, "chest 8 -10 0 | hip+ 0 0 1.5 | head -6 10 0 | handR@ 6 14 -3 8 60 0")
                .key(.85, "chest 14 -8 0 | hip 4 0 0 | hip+ 0 1 1 | head -12 8 0 | handR@ 4 18 -7 4 44 0 | jaw -10 0 0")
                .key(1.08, "chest 16 -8 0 | hip 4 0 0 | hip+ 0 1.4 1 | head -14 8 0 | handR@ 4 19 -7 4 48 0 | jaw -22 0 0 | footL@ 0 1.4 -3")
                .key(1.22, 'i', "chest -16 4 0 | hip -8 0 0 | hip+ 0 -3.4 -3 | head 14 0 0 | handR@ 2 5 -12 4 -8 0 | footL@ 0 0 -9 | footR@ 0 0 0 | jaw -34 0 0")
                .key(1.26, 'l', "chest -19 4 0 | hip+ 0 -4.2 -3")
                .key(1.65, 's', "chest -17 4 0 | hip -8 0 0 | hip+ 0 -3.8 -3 | head 12 0 6 | handR@ 2 5 -12 4 -8 0 | footR@ 0 0 -1 | jaw -10 0 0")
                .key(1.9, "chest -6 0 0 | hip 0 0 0 | hip+ 0 -1.4 -1 | head 4 0 0 | handR@ 5 6 -8 14 20 0 | footR@ 0 0 -6.4");
        // Up through the lid.
        act(new Act("rise", 9, 9, 2.4, 0, 0)).holds(.001, .4)
                .key(.001, 'l', "hip+ 0 -36 0 | head -20 0 0 | footR@ 0 -36 0 | footL@ 0 -36 0 | handR@ 3 9 -7 30 80 0 | handL@ -3 9 -7 -30 60 0 | #grip -1")
                .key(1.3, 's', "hip+ 0 -4 0 | footR@ 0 -4 0 | footL@ 0 -4 0 | head -20 0 0")
                .key(1.6, 'o', "hip+ 0 0 0 | footR@ 0 0 0 | footL@ 0 0 0 | head -14 0 0")
                .key(1.95, 's', "head 8 0 0 | chest 8 0 0 | handR@ 10 9 -3 -10 84 0 | handL@ -9 8 -3 0 30 0 | jaw -20 0 0 | #grip -1");
        act(new Act("parry", .12, .4, .8, 2.4, 80)).holds(.05, .25)
                .key(.12, 'o', "chest 2 -16 0 | hip+ 0 -.8 1 | handR@ 2 8 -9 60 30 0 | #grip 0")
                .key(.4, 's', "chest 2 -14 0 | hip+ 0 -.8 1.2 | handR@ 2 8.4 -9 64 34 0")
                .key(.55, 'o', "chest -4 14 0 | hip+ 0 -.6 -1 | handR@ 4 7 -9 10 30 0");
        ended(1.15);
    }

    private static final String[] OUT = {"flameA", "flame6", "flame3", "flame5", "flame0", "flameB", "flame4", "flame2", "flame1"};
    private final int[] lights = new int[OUT.length];
    private final int gasp, snuffer;

    /** One after the other his candles go out while we are in him, and with the last of them so does he. Three are out already when he goes down on his knees. */
    @Override
    protected void after(Pose p, Motion m, State s) {
        // The shaft has to be where the right hand has just gone before the left can find it.
        p.settle(snuffer);
        super.after(p, m, s);
        // They stand up on him when he draws back. For the snuffer they duck instead, and what they give goes up into the cone.
        float w = Bones.winding(m);
        boolean takes = m.act != null ? m.act.name.equals("snuff") : m.was != null && m.was.name.equals("snuff");
        for (int l : lights) Bones.grow(p, l, takes ? 1 - .45f * w : 1 + .5f * w, takes ? 1 - .7f * w : 1 + 2.1f * w, takes ? 1 - .45f * w : 1 + .5f * w);
        float in = takes ? w * (1 + .1f * wave(m.time * 6.1)) : 0;
        Bones.grow(p, gasp, 1.5f * in, 1.6f * in, 1.5f * in);
        float t = ending(m);
        if (t < 0 && m.broken <= 0 && m.dead < 0) return;
        // His crown towards us, so that we can see it happen.
        turn(p, head, -24 * Ease.over(t, .5f, .9f) * (1 - Ease.over(t, 1.27f, 1.4f)), 0, 0);
        for (int i = 0; i < lights.length; i++) {
            float at = i < 3 ? 0 : .42f + (i - 3) * .2f, out = t < 0 ? i < 3 ? m.broken : 0 : Ease.over(t, at, at + .07f);
            if (i < 3 && t >= 0) out = 1;
            if (t > 2.3f) out *= 1 - Ease.over(t, 2.35f + i * .05f, 2.5f + i * .05f);
            // Nobody lights them again for a dead man.
            if (m.dead >= 0) out = Math.max(t > 1.4f ? 1 : 0, Ease.over(m.dead, i * .018f, .1f + i * .018f));
            for (int j = 6; j < 9; j++) p.set[lights[i] * 9 + j] *= Math.max(.001f, 1 - out);
        }
    }
}
