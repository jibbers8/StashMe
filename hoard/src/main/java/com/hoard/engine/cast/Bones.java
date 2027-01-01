package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** A knight who went after Dirge and is still on duty. Half his plate, none of his flesh, all of his training. */
public class Bones extends Human {
    static final int[] RUSTED = Coat.ramp(0x6E7276), RED_RUST = Coat.ramp(0x74503E, .8), MUD = Coat.ramp(0x4E4A3A), WEED = Coat.ramp(0x4E6A44), PALE = Coat.ramp(0x6A8A94), BLEACHED = Coat.ramp(0xD2C49A);

    /** What is left of them that sees. */
    static final int WISP = 0x9BE8D8;
    private int gleam = -1;
    protected Model.Bone helmBone;
    protected final int wake;
    protected final int[] glare = new int[2];

    public Bones() {
        this("bones", false);
        sword("handR", 17, plate(), Coat.plate(BRASS).patches(4, true, Coat.flat(RED_RUST)), Coat.leather(DARK), true);
        // Light creeps up the wet of the blade from the guard. When it is at the point, he lets go.
        gleam = model.get("swordR").bone("gleam", 0, 0, -4).joined().over(-.5, -.5, -18, 1, 1, 18, .14, Coat.glow(WISP, 170)).index;
        finish();
    }

    protected Coat plate() {
        return Coat.plate(RUSTED).patches(5, true, Coat.flat(RED_RUST));
    }

    /** bow: the one with the bow. He had no armour to begin with, and has been shooting off his own ribs. */
    protected Bones(String name, boolean bow) {
        super(name);
        restless = .35f;
        breath = 0;
        // He marches. Nobody has told him that he may stop.
        hunch = 3;
        walkLift = 3.2f;
        bob = .4f;
        sway = .2f;
        twist = 3;
        readyHunch = 9;
        runHunch = 20;
        Coat bone = Coat.bone(BLEACHED), low = bone.patches(4, true, Coat.bone(MUD)), plate = plate();
        joints(12.5, 2.4, 2, 5.4, 8, 5, 5, 10, -1);
        hipBone.box(-3, -1, -2, 6, 3, 4, bone.shade(-1)).box(-4, 1, -1.5, 8, 1, 3, bone);
        both("leg", b -> b.box(-1, -5.5, -1, 2, 6, 2, bone).box(-1.5, -6, -1.5, 3, 1, 3, bone));
        both("shin", b -> b.box(-1, -5, -1, 2, 5, 2, low));
        both("foot", b -> b.box(-1.5, -1.5, -3.5, 3, 2, 5, low));
        if (bow) {
            // The lower two pairs are spent. What is left of them are stumps.
            ribs(bone, 8, 5, 2, 5);
            for (int i = -1; i <= 1; i += 2) for (int y = 1; y < 5; y += 2) chestBone.box(i > 0 ? 1 : -2, y, 0, 1, 1, 1, bone.shade(-1));
        } else ribs(bone, 8, 1, 4, 5);
        // A strap across what is open: nothing else is holding the rest on.
        chestBone.over(.9, 7.6, -2.5, 3, 1, 5, .5, Coat.leather(DARK));
        both("arm", b -> b.box(-1, -5, -1, 2, 6, 2, bone));
        both("fore", b -> b.box(-1, -4, -.5, 1, 4, 1, bone).box(.2, -4, -.5, 1, 4, 1, bone.shade(-1)));
        both("hand", b -> b.box(-1.5, -1.5, -1.5, 3, 3, 3, bone.on(Paint.NORTH, 0, 0, "...", "1.1", "...")));
        chestBone.box(-1, 9, -1, 2, 2, 2, bone.shade(-1));
        skull(Coat.bone(BONE), WISP, true);
        // What he still has on: half a breastplate, so that one side of him is open to the weather, one shoulder, a helm with the visor torn away, a greave.
        if (!bow) chestBone.over(-4, 3, -2.5, 5, 7, 5, .55, plate.on(Paint.NORTH, 0, 0, "4444_", "....1", "...1_", "....1", "...1_", "..1__", "11___").on(Paint.SOUTH, 0, 0, "_4444", "1....", "_1...", "1....", "__1..", "__111", "_____").side(Paint.EAST, NOTHING).on(Paint.DOWN, 0, 0, "_____", "_____", "_____", "_____", "_____"));
        chestBone.over(-3.5, 9.3, -2, 7, 1, 4, .7, Coat.mail(RUSTED));
        if (!bow) pad(1).over(-2, -.5, -2.5, 5, 3, 5, .3, 0, 0, -10, plate).over(-1.5, -2, -2, 4, 2, 4, .3, 0, 0, -6, plate.shade(-1));
        model.get("foreR").over(-1, -4, -1, 2, 4, 2, .7, plate.band(1, 1, plate.shade(-2)));
        if (!bow) model.get("shinL").over(-1, -4, -1, 2, 5, 2, .6, plate).over(-1.5, -.6, -2, 3, 2, 3, .2, plate.shade(1));
        if (!bow) {
            Coat helm = plate.on(Paint.NORTH, 0, 0, "5444443.", "3______2", "________", "________", "________");
            Model.Bone on = helmBone = headBone.bone("helm", 0, 0, 0);
            on.over(-4, 3, -5, 8, 5, 8, .5, helm.side(Paint.DOWN, NOTHING)).over(-3, 7.7, -4, 6, 1, 6, .4, plate).over(-.5, 8.4, -4.5, 1, 1, 7, .2, plate.shade(1));
            on.over(-4, .5, -1, 8, 3, 4, .5, plate.shade(-1).side(Paint.DOWN, NOTHING).side(Paint.NORTH, NOTHING).torn(1));
        }
        // His colours, eleven years under water.
        Coat surcoat = Coat.cloth(PALE).ink("w", 0xB8B49C);
        hipBone.over(-3.5, 1, -2, 7, 2, 4, .5, Coat.leather(DARK).ink("b", 0xBC8C3A).on(Paint.NORTH, 3, 0, "bb"));
        Model.Bone tab = hipBone.bone("tab", 0, 1, -2.7), tail = hipBone.bone("tabard", 0, 1, 2.7);
        tab.over(-3, -8, -.5, 6, 9, 1, .05, surcoat.on(Paint.NORTH, 1, 1, "w.ww", "wwww", ".ww.", ".w..", "w.w.").torn(3));
        tail.over(-3.5, -9, -.5, 7, 10, 1, .05, surcoat.shade(-1).torn(4));
        // Weed where the current left it.
        Coat weed = Coat.fur(WEED);
        chestBone.box(-4.8, 4, -3.4, 1, 6, 1, 0, 0, 6, weed).box(-3.6, 6, -3.5, 1, 4, 1, weed.shade(-1));
        headBone.box(2.4, 2, -5.8, 1, 5, 1, weed);
        // And what wakes behind the ribs when he draws back. At other times one looks straight through him.
        wake = chestBone.bone("wake", 0, 5, -.7).joined().box(-2, -2.5, -.5, 4, 5, 1, Coat.glow(WISP, 130)).index;
        for (int i = 0; i < 2; i++) glare[i] = headBone.bone("glare" + i, i == 0 ? 1.5 : -1.5, 4, -5).joined().box(-.5, -.5, -.5, 1, 1, 1, Coat.glow(0xD8FFF4, 235)).index;
        model.mark("eyes", headBone, 0, 4, -5).mark("mouth", headBone, 0, 1, -5);
    }

    /** What his hands do when they do nothing. */
    protected void holds() {
        arms(hand(6.5, -1.5, -2, 6, -34, 0), hand(5.5, 4, -6.5, 14, 34, 0), hand(7, 1, -1, -10, 0, 0), hand(-6, -1.5, -1.5, 0, 0, 0), hand(-6, 3.5, -4.5, 10, 20, 0), hand(-6.5, 1, -1, 0, 0, 0));
    }

    protected void finish() {
        ready();
        legs(3.5, 1.5);
        limbs.get(footR).readyOut = 1;
        limbs.get(footL).readyOut = .4f;
        limbs.get(footL).readyFront = 3;
        limbs.get(footR).readyFront = -2.5f;
        readyTurn = -12;
        holds();
        dangle("tab", 0, -8, 0, 40, 4, 280, 56);
        dangle("tabard", 0, -9, 0, 40, 4, 280, 60);
        behind(.03, "head");
        size = new Size(.7, 1.9, 1.65).part("head", -4, -1, -5.5, 8, 10, 9, 1.6).part("chest", -4.5, 0, -3, 9, 11, 6, 1).part("hip", -3.5, -12, -2.5, 7, 15, 5, .8);
        moves();
        rise();
    }

    /** 0 to 1: how far it has drawn back for a blow. It is gone again as soon as the blow is. Nothing for getting up, roaring and the like. */
    static float winding(Motion m) {
        if (m.dead >= 0 || m.broken >= 1) return 0;
        float k = winding(m.act, m.actTime);
        if (m.act == null) k = winding(m.was, m.wasTime) * m.wasLeft;
        return k * (1 - Math.max(0, m.broken));
    }

    private static float winding(Act a, float t) {
        if (a == null || a.reach <= 0 || a.strike >= a.end || a.name.equals("end") || a.name.equals("parry")) return 0;
        return t < a.strike ? Ease.over(t, a.strike * .1f, a.strike * .85f) : 1 - Ease.over(t, a.strike, a.spent + .1f);
    }

    /** So many times as wide, high and deep as it was made; never quite nothing. */
    static void grow(Pose p, int bone, float x, float y, float z) {
        p.set[bone * 9 + 6] *= Math.max(.001f, x);
        p.set[bone * 9 + 7] *= Math.max(.001f, y);
        p.set[bone * 9 + 8] *= Math.max(.001f, z);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        float k = winding(m), shiver = k * (1 + .12f * wave(m.time * 7.3));
        grow(p, wake, shiver, shiver, k);
        for (int g : glare) grow(p, g, 1.9f * k, 1.5f * k, 1.3f * k);
        if (gleam >= 0) grow(p, gleam, k > 0 ? 1 : 0, k > 0 ? 1 : 0, k);
    }

    /** Up out of the mud: a hand, then the rest of him. */
    protected void rise() {
        act(new Act("rise", 9, 9, 2, 0, 0)).holds(.001, .3)
                .key(.001, 'l', "hip+ 0 -30 0 | hip -10 0 0 | chest -14 0 0 | head 20 0 0 | footR@ 0 -28 0 | footL@ 0 -28 0 | handR@ 4 17 -2 0 80 0 | handL@ -5 6 -3 0 40 0")
                .key(.45, 'o', "hip+ 0 -23 0 | footR@ 0 -23 0 | footL@ 0 -23 0 | handR@ 4 18 -3 0 60 0 | handL@ -5 15 -3 0 60 0")
                .key(.62, 's', "handR@ 7 13 -8 10 -10 0 | hip+ 0 -21 0 | chest -6 0 4 | head 10 0 -10")
                .key(1.05, 's', "hip+ 0 -11 1 | hip -16 0 0 | chest -26 0 6 | head 30 20 0 | footR@ 0 -8 0 | footL@ 0 0 -6 0 0 | handR@ 7 4 -7 10 -20 0 | handL@ -6 6 -8 0 0 0")
                .key(1.45, 's', "hip+ 0 -4 1 | hip -10 0 0 | chest -20 0 0 | head 16 -10 0 | footR@ 0 0 0 | footL@ 0 0 -4 | handR@ 6 1 -5 10 -20 0 | handL@ -6 1 -5 0 0 0")
                .key(1.7, "hip+ 0 -1 0 | hip 0 0 0 | chest 4 0 0 | head -4 0 8");
    }

    protected void moves() {
        // By the book: point to the sky, step, and through.
        act(new Act("cut", .6, .74, 1.25, 2.5, 90).going(.4, .7, 1.4))
                .key(.25, "chest 6 -26 -4 | hip 0 -12 0 | hip+ .5 -.6 1.6 | head -4 24 0 | handR@ 8 11 1 -10 96 -20 | handL@ -5 6 -6 10 20 0")
                .key(.48, "chest 10 -34 -6 | hip 2 -16 0 | hip+ .8 -.8 2.4 | head -6 32 0 | handR@ 7.5 13.5 3 -4 126 -28 | handL@ -5 7 -7 0 20 0 | footL@ 0 .6 -1 | jaw -8 0 0")
                .key(.62, 'i', "chest -8 16 5 | hip -4 8 0 | hip+ 0 -1.4 -2.4 | head 6 -14 0 | handR@ 2.5 6 -9.5 14 4 -40 | handL@ -7 3 1 20 10 0 | footL@ 0 0 -11.4 | footR@ 0 0 0 | jaw -20 0 0")
                .key(.74, 'o', "chest -14 38 8 | hip -5 18 0 | hip+ -.4 -2 -3 | head 10 -32 0 | handR@ -5.5 .5 -6.5 70 -34 -50 | handL@ -8 3 3 30 0 0 | footR@ 0 0 -3 0 -24")
                .key(.95, 's', "chest -12 34 7 | hip -4 16 0 | hip+ -.4 -1.8 -2.4 | head 8 -28 0 | handR@ -5 .5 -6 66 -36 -50 | handL@ -7.5 3 2 30 0 0 | footR@ 0 0 -8 0 0 | jaw -6 0 0");
        // Sword laid back along the ribs, then a long step behind the point.
        act(new Act("lunge", .72, .86, 1.5, 3.3, 24).going(.54, .8, 2.4))
                .key(.3, "chest 2 -44 0 | hip 0 -20 0 | hip+ .5 -2 2.4 | head -2 40 0 | handR@ 7.5 6 4 46 4 60 | handL@ -5.5 7 -8 40 10 0")
                .key(.56, "chest 2 -52 0 | hip 0 -24 0 | hip+ .8 -2.8 3.4 | head -2 48 0 | handR@ 7.5 6 6 54 4 80 | handL@ -5 7.5 -8 50 10 0 | footL@ 0 1 -2 | jaw -10 0 0")
                .key(.73, 'i', "chest -14 26 0 | hip -8 14 0 | hip+ 0 -3.4 -5 | head 14 -24 0 | handR@ 2 8 -10 -34 2 90 | handL@ -8 5 4 0 0 0 | footL@ 0 0 -30 | footR@ 0 0 -3 0 -30 | jaw -24 0 0")
                .key(.86, 'o', "chest -16 30 0 | hip -8 16 0 | hip+ 0 -3.8 -5.6 | head 16 -28 0 | handR@ 1.5 8 -10.5 -40 1 90 | footR@ 0 0 -10 0 -30")
                .key(1.12, 's', "chest -12 22 0 | hip -6 12 0 | hip+ 0 -3 -3 | head 12 -20 0 | handR@ 3 4 -8 -20 -16 60 | footR@ 0 0 -23 0 0 | footL@ 0 0 -30 | jaw -8 0 0");
    }

    @Override
    protected void live(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Now and then something is not quite where it was left.
        float slip = Ease.sometimes(m.time, m.seed + 3, 4.2f, .5f);
        if (slip >= 0 && s.dead == 0) turn(p, head, 0, 0, wave(slip * 1.5) * 9 * (1 - slip));
        turn(p, jaw, -4 - 3 * wave(m.time * .4 + m.seed), 0, 0);
    }
}
