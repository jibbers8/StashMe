package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

import java.util.function.Consumer;

/** Built like one of us, alive or not: the bones of a person, and the pieces of clothing and armour that more than one of them wears. */
public abstract class Human extends Biped {
    static final int[] STEEL = Coat.ramp(0x8E959E), BRASS = Coat.ramp(0xBC8C3A), LEATHER = Coat.ramp(0x6E4A30), DARK = Coat.ramp(0x43332C), BONE = Coat.ramp(0xC9BC94), OLD_BONE = Coat.ramp(0xA89A78), WAX = Coat.ramp(0xE6D6A8);
    static final Paint NOTHING = (f, x, y, z, u, v, w, h) -> 0;
    protected Model.Bone hipBone, chestBone, headBone;

    protected Human(String name) {
        super(name);
        walkSpeed = 1.5f;
        runSpeed = 5;
        walkStride = 1.45f;
        runStride = 2.9f;
        walkLift = 2;
        runLift = 5;
        hunch = 1;
        readyHunch = 7;
        runHunch = 16;
        knees = .3f;
        readyKnees = 1.2f;
        bob = .7f;
        sway = .5f;
        twist = 6;
        swing = 3.6f;
        runSwing = 6;
    }

    /**
     * Only the joints. high: the hips; apart: from the middle to a leg; waist: from hips to where the chest turns; out, up: the shoulders,
     * from there; upper, fore: the two halves of an arm; neck, forward: the head.
     */
    protected void joints(double high, double apart, double waist, double out, double up, double upper, double fore, double neck, double forward) {
        hipBone = model.root("hip", 0, high, 0);
        chestBone = hipBone.bone("chest", 0, waist, 0);
        double leg = (high - 1.5) / 2;
        for (int i = 1; i >= -1; i -= 2) {
            hipBone.side(i, "leg", apart, 0, 0).bone("shin", 0, -leg, 0).bone("foot", 0, -leg, 0);
            chestBone.side(i, "arm", out, up, 0).bone("fore", 0, -upper, 0).bone("hand", 0, -fore, 0);
        }
        headBone = chestBone.bone("head", 0, neck, forward);
    }

    /** The same on both of a pair. */
    protected void both(String bone, Consumer<Model.Bone> what) {
        what.accept(model.get(bone + "R"));
        what.accept(model.get(bone + "L"));
    }

    // ---- things several of them wear

    /** Breast and back plate with a ridge down the front, over a chest so wide, high and deep. */
    protected void cuirass(int w, int h, int d, double from, Coat plate) {
        chestBone.over(-w / 2.0, from, -d / 2.0, w, h, d, .6, plate);
        chestBone.over(-w / 2.0 + 1, from + h / 2.0, -d / 2.0 - 1, w - 2, h - h / 2, 1, .35, plate.shade(1));
        chestBone.over(-1, from + 1, -d / 2.0 - 1.3, 2, h - 2, 1, .1, plate.shade(1));
    }

    /** A shoulder: a cap and two lames under it. */
    protected void pauldrons(Coat plate, int wide, double grow) {
        for (int i = 1; i >= -1; i -= 2) {
            Model.Bone b = pad(i);
            b.over(-wide / 2.0 + .5, -.5, -wide / 2.0, wide, 3, wide, grow, 0, 0, -10, plate);
            b.over(-wide / 2.0 + 1.2, -2, -wide / 2.0 + .5, wide - 1, 2, wide - 1, grow, 0, 0, -6, plate.shade(-1));
        }
    }

    /** What lies on a shoulder, 1 the right, -1 the left: it hangs from the chest and goes half of the way with the arm, and does not roll with it. */
    protected Model.Bone pad(int i) {
        if (model.has(i > 0 ? "padR" : "padL")) return model.get(i > 0 ? "padR" : "padL");
        Model.Bone a = model.get(i > 0 ? "armR" : "armL");
        return chestBone.side(i, "pad", a.x * i, a.y, a.z).joined();
    }

    private void follows(com.hoard.engine.model.Pose p, int pad, int arm) {
        if (pad < 0) return;
        float[] c = p.at[chestBone.index], a = p.at[arm];
        // The arm's down, in the space of the chest.
        float x = -(c[0] * a[4] + c[1] * a[5] + c[2] * a[6]), y = -(c[4] * a[4] + c[5] * a[5] + c[6] * a[6]), z = -(c[8] * a[4] + c[9] * a[5] + c[10] * a[6]), d = Math.max(.25f, -y);
        p.set[pad * 9] = Math.max(-.6f, Math.min(.6f, .5f * (float) Math.atan2(-z, d)));
        p.set[pad * 9 + 2] = Math.max(-.8f, Math.min(.8f, .5f * (float) Math.atan2(x, d)));
    }

    private int padR = -2, padL, armR, armL;

    /** Plate skirts over the thighs. */
    protected void tassets(Coat plate, int w, int h) {
        both("leg", b -> b.over(-w / 2.0, -h + 1, -2.6, w, h, 1, .3, -10, 0, 0, plate.band(h / 2, 1, plate.shade(-2))));
    }

    /** Skirts of cloth or mail in four pieces, hung from the hips so that legs can move them: front, back and one at each side. Named skirt, train, sideR, sideL. */
    protected void skirts(Coat cloth, int w, int d, int down) {
        Model.Bone f = hipBone.bone("skirt", 0, 1, -d / 2.0 - .3), b = hipBone.bone("train", 0, 1, d / 2.0 + .3);
        f.over(-w / 2.0, -down, -.5, w, down, 1, .12, cloth);
        b.over(-w / 2.0, -down, -.5, w, down, 1, .12, cloth.shade(-1));
        for (int i = 1; i >= -1; i -= 2) hipBone.side(i, "side", w / 2.0 + .3, 1, 0).over(-.5, -down, -d / 2.0, 1, down, d, .1, cloth);
    }

    protected void hangSkirts(int down) {
        dangle("skirt", 0, -down, 0, 46, 4, 300, 58);
        dangle("train", 0, -down, 0, 40, 4, 300, 62);
        dangle("sideR", 0, -down, 0, 60, 5, 300, 40);
        dangle("sideL", 0, -down, 0, 60, 5, 300, 40);
    }

    /** Knees and skirts: cloth is pushed out by the thigh under it. */
    @Override
    protected void after(com.hoard.engine.model.Pose p, Motion m, State s) {
        super.after(p, m, s);
        if (padR == -2) {
            padR = find("padR");
            padL = find("padL");
            armR = find("armR");
            armL = find("armL");
        }
        follows(p, padR, armR);
        follows(p, padL, armL);
        if (!model.has("skirt")) return;
        if (skirt < 0) {
            skirt = model.get("skirt").index;
            train = find("train");
            thighR = model.get("legR").index;
            thighL = model.get("legL").index;
        }
        // How far each thigh is swung forward, from which way its bone points.
        float fr = lean(p, thighR), fl = lean(p, thighL), front = Math.max(0, Math.max(fr, fl)), back = Math.min(0, Math.min(fr, fl));
        p.set[skirt * 9] += front * .82f;
        if (train >= 0) p.set[train * 9] += back * .82f;
    }

    private int skirt = -1, train, thighR, thighL;

    private float lean(com.hoard.engine.model.Pose p, int bone) {
        float[] t = p.at[bone], h = p.at[hip];
        // The thigh's down, in the space of the hips: how far towards the front.
        float dx = -t[4], dy = -t[5], dz = -t[6], z = h[8] * dx + h[9] * dy + h[10] * dz, y = h[4] * dx + h[5] * dy + h[6] * dz;
        return (float) Math.atan2(-z, -y);
    }

    /** A cloak from the shoulders in three lengths, each hanging from the last. */
    protected void cloak(Coat cloth, double wide, double up, double back, int each, int torn) {
        int w = (int) Math.round(wide);
        Model.Bone a = chestBone.bone("cloak", 0, up, back);
        a.over(-w / 2.0, -each, -.5, w, each, 1, .1, cloth);
        Model.Bone b = a.bone("cloak2", 0, -each, 0);
        b.over(-w / 2.0 - .5, -each, -.4, w + 1, each + 1, 1, .1, cloth);
        Model.Bone c = b.bone("cloak3", 0, -each, 0);
        c.over(-w / 2.0 - 1, -each, -.3, w + 2, each + 1, 1, .1, torn > 0 ? cloth.torn(torn) : cloth);
    }

    protected void hangCloak(int each) {
        dangle("cloak", 0, -each, 0, 60, 5, 340, 42);
        dangle("cloak2", 0, -each, 0, 34, 4.5, 320, 42);
        dangle("cloak3", 0, -each, 0, 24, 4, 300, 46);
    }

    /** The bones that show: a skull so big, with its jaw. */
    protected void skull(Coat bone, int glow, boolean teeth) {
        Coat k = bone.ink("ekt", glow & 0xFFFFFF | 0xD0000000, 0x14100F, 0xE4D9B2);
        headBone.box(-4, 1.5, -5, 8, 6, 8, k.on(Paint.NORTH, 0, 0, "........", ".1....1.", ".kk..kk.", ".ke..ek.", "..k..k..", "2..kk..2").on(Paint.UP, 1, 2, "1", ".1", "..1", ".1"));
        headBone.box(-3, 0, -5, 6, 2, 5, k.on(Paint.NORTH, 0, 0, "1.kk.1", "tktktk"));
        headBone.box(-3, 7.5, -4, 6, 1, 6, k);
        Model.Bone jaw = headBone.bone("jaw", 0, .5, -1).joined();
        jaw.box(-3, -2, -3.8, 6, 2, 4, k.shade(-1).on(Paint.NORTH, 0, 0, "tktktk", ".1..1.").on(Paint.UP, 1, 1, "kkkk", "kkkk"));
        if (teeth) headBone.box(-2.6, -.6, -4.9, 1, 1, 1, k.shade(1));
    }

    /** Spine and ribs, open between. */
    protected void ribs(Coat bone, int w, int from, int rows, int d) {
        chestBone.box(-1, -3, 0, 2, from + rows * 2 + 3, 2, bone.shade(-1));
        for (int i = 0; i < rows; i++) {
            double y = from + i * 2;
            int half = w / 2 - (i == 0 ? 1 : 0);
            for (int s = 1; s >= -1; s -= 2) {
                chestBone.box(s > 0 ? 1 : -half, y, -d / 2.0, half - 1, 1, 1, bone);
                chestBone.box(s > 0 ? half - 1 : -half, y, -d / 2.0 + 1, 1, 1, d - 2, bone.shade(-1));
                chestBone.box(s > 0 ? 1 : -half, y, d / 2.0 - 1, half - 1, 1, 1, bone.shade(-1));
            }
        }
        chestBone.box(-1, from, -d / 2.0 - .3, 2, rows * 2, 1, bone);
    }

    /** A straight sword from the fist forward: blade so long, so many pixels deep. Marks tip and root. */
    protected Model.Bone sword(String hand, int long_, Coat steel, Coat brass, Coat grip, boolean notched) {
        Model.Bone s = model.get(hand).bone("sword", 0, 0, 0);
        s.box(-.5, -.5, -2.5, 1, 1, 6, grip).box(-1, -1, 3, 2, 2, 2, brass).box(-1, -4, -4, 2, 8, 2, brass);
        String[] r = new String[3];
        StringBuilder a = new StringBuilder("  "), b = new StringBuilder("e"), c = new StringBuilder("  ");
        for (int i = 0; i < long_; i++) {
            boolean gap = notched && i > 3 && Coat.pick(i, 3, long_, 6) == 0;
            a.append(gap && i % 2 == 0 ? ' ' : 'e');
            b.append(i > 1 && i < long_ - 2 ? '1' : '4');
            c.append(gap ? ' ' : 'e');
        }
        r[0] = a.toString();
        r[1] = b.append('4').toString();
        r[2] = c.toString();
        s.cut(-.5, -1.5, -4 - long_ - 2, 1, steel.ink("e", steel.tones[5]), r);
        model.mark(hand.endsWith("R") ? "tip" : "tip 2", s, 0, 0, -5 - long_).mark(hand.endsWith("R") ? "root" : "root 2", s, 0, 0, -5);
        return s;
    }
}
