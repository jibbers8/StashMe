package com.hoard.engine.cast.wyrm;

import com.hoard.engine.model.Model;

/** One leg: which bones, how long, and where its foot stands when nothing is happening. In pixels. */
final class Limb {
    /** Upper, lower, the long part of the foot, and the toes. */
    final Model.Bone upper, lower, foot, toes;
    final Model.Bone from;
    final float a, b, c;
    final float homeX, homeZ;
    /** -1: the middle joint points ahead, like a knee; 1: behind, like an elbow. And how far it sticks out sideways, as a share. */
    final float bends, out;
    /** How far the long part of the foot leans back from straight up, in degrees. */
    final float lean;

    /** The wrist of a wing that is walked on: only where it goes. The {@link Wing} finds its own way there. */
    Limb(float homeX, float homeZ, float a, float b) {
        upper = lower = foot = toes = from = null;
        this.a = a;
        this.b = b;
        c = bends = out = lean = 0;
        this.homeX = homeX;
        this.homeZ = homeZ;
    }

    Limb(Model.Bone upper, Model.Bone lower, Model.Bone foot, Model.Bone toes, float homeX, float homeZ, float bends, float out, float lean) {
        this.upper = upper;
        this.lower = lower;
        this.foot = foot;
        this.toes = toes;
        from = upper.parent;
        a = Math.abs(lower.y);
        b = Math.abs(foot.y);
        c = Math.abs(toes.y);
        this.homeX = homeX;
        this.homeZ = homeZ;
        this.bends = bends;
        this.out = out;
        this.lean = lean;
    }
}
