package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** Several small things in the air that go about together. One body, so that they can be fought as one; each is a bone of its own. */
abstract class Swarm extends Body {
    protected final int[] each;
    /** Pixels out from the middle, and turns a second. */
    protected float wide = 12, quick = .22f, tall = 7;
    protected final int gather, spread;

    /** high: pixels off the ground. */
    protected Swarm(String name, int many, double high) {
        super(name);
        Model.Bone hip = model.root("hip", 0, high, 0);
        // Something has to be drawn at the middle, or there is nothing to say where it is: a mote.
        hip.over(-.5, -.5, -.5, 1, 1, 1, -.45, Coat.glow(0xFFFFFF, 30));
        for (int i = 0; i < many; i++) build(hip.bone("one" + i, 0, 0, 0), i);
        ready();
        each = new int[many];
        for (int i = 0; i < many; i++) each[i] = model.get("one" + i).index;
        gather = dial("gather");
        spread = dial("spread");
        walkSpeed = 2;
        runSpeed = 5;
    }

    protected abstract void build(Model.Bone on, int i);

    /** Where number i is at this moment, into at. A path that never quite repeats, and no two the same. */
    protected void where(int i, float t, float[] at) {
        double a = (t * quick * (1 + .13 * (i % 3)) + i / (double) each.length) * 2 * Math.PI * (i % 4 == 3 ? -1 : 1);
        float out = wide * (.72f + .28f * wave(t * .31 + i * .37)), up = tall * wave(t * (.23 + .04 * (i % 5)) + i * .61);
        at[0] = (float) Math.cos(a) * out;
        at[1] = up + 1.5f * wave(t * 1.1 + i * .3);
        at[2] = (float) Math.sin(a) * out;
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
    }

    /** Once any act has said its piece about gathering and spreading. */
    @Override
    protected void finish(Pose p, Motion m, State s) {
        float t = m.time + m.seed * .37f;
        for (int i = 0; i < each.length; i++) {
            where(i, t, s.point);
            float x = s.point[0], y = s.point[1], z = s.point[2];
            where(i, t + .05f, s.point);
            float vx = s.point[0] - x, vz = s.point[2] - z;
            // It faces where it goes, or us, if it has noticed us.
            float yaw = (float) Math.atan2(-vx, -vz), k = Math.max(m.alert, s.ready);
            if (k > 0) yaw *= 1 - k;
            p.set[each[i] * 9 + 1] += yaw;
            place(p, m, s, i, x, y, z);
        }
    }

    /** Last word on where number i goes. */
    protected void place(Pose p, Motion m, State s, int i, float x, float y, float z) {
        move(p, each[i], x, y, z);
    }

    protected static void scale(Pose p, int bone, float k) {
        for (int j = 6; j < 9; j++) p.set[bone * 9 + j] = Math.max(.001f, k);
    }
}
