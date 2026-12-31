package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** A bow in a left hand that really bends: two limbs, a string in two halves that meet where it is held, and an arrow. The bow stands along the hand's y and shoots along its -z. */
final class Bow {
    private final int top, low, stringT, stringB, arrow, hand;
    private final float half;

    /** half: pixels from the grip to each end. The arrow is part of the right hand. */
    Bow(Model m, Model.Bone left, Model.Bone right, Coat wood, Coat wrap, Coat feather, int half) {
        this.half = half;
        hand = left.index;
        left.box(-.5, -2, -1.5, 1, 4, 2, wrap);
        Model.Bone t = left.bone("bowTop", 0, 1.5, -.5).turned(17, 0, 0), b = left.bone("bowLow", 0, -1.5, -.5).turned(-17, 0, 0);
        int in = half / 2, out = half - in - 2;
        t.box(-.5, 0, -1, 1, in, 2, wood).box(-.5, in - 1, -.6, 1, out + 1, 1, wood).box(-.5, in + out - 1, -1.6, 1, 2, 1, wood.shade(1));
        b.box(-.5, -in, -1, 1, in, 2, wood).box(-.5, -in - out, -.6, 1, out + 1, 1, wood).box(-.5, -in - out - 1, -1.6, 1, 2, 1, wood.shade(1));
        Coat cord = Coat.flat(Coat.ramp(0xC9BE9A));
        Model.Bone st = t.bone("stringTop", 0, in + out, .6), sb = b.bone("stringLow", 0, -in - out, .6);
        // Ten pixels long, stretched to fit.
        st.over(-.5, -10, -.5, 1, 10, 1, -.28, cord);
        sb.over(-.5, 0, -.5, 1, 10, 1, -.28, cord);
        Model.Bone a = right.bone("arrow", 0, 0, 0);
        a.over(-.5, -.5, -half - 4, 1, 1, half + 5, -.18, Coat.shaft(Coat.ramp(0x9A7448)));
        a.box(-.5, -1, -half - 6, 1, 2, 2, Coat.plate(Coat.ramp(0x8C9298)));
        a.box(-.5, -1.5, -2, 1, 3, 3, feather);
        top = t.index;
        low = b.index;
        stringT = st.index;
        stringB = sb.index;
        arrow = a.index;
    }

    /** Once the hands are where they will be. drawn: 0 the string is straight, 1 it is held by the right hand. shown: whether there is an arrow. */
    void bend(Pose p, int rightHand, float drawn, boolean shown, float[] spare) {
        float[] h = p.at[hand], r = p.at[rightHand];
        // Where the right hand is, in the space of the left.
        float dx = r[12] - h[12], dy = r[13] - h[13], dz = r[14] - h[14];
        float back = h[8] * dx + h[9] * dy + h[10] * dz, up = h[4] * dx + h[5] * dy + h[6] * dz, side = h[0] * dx + h[1] * dy + h[2] * dz;
        float pull = Ease.clamp(drawn), rest = (float) Math.sin(Math.toRadians(17)) * (half - 2) + .4f;
        float nz = Ease.mix(rest, Math.max(rest, back), pull), ny = Ease.mix(0, up, pull), nx = Ease.mix(0, side, pull), flex = Math.min(.42f, (nz - rest) / half * .32f);
        p.set[top * 9] = flex;
        p.set[low * 9] = -flex;
        p.settle(top);
        p.settle(low);
        string(p, stringT, h, nx, ny, nz, -1, spare);
        string(p, stringB, h, nx, ny, nz, 1, spare);
        float k = shown ? 1 : .001f;
        for (int i = 6; i < 9; i++) p.set[arrow * 9 + i] = k;
    }

    private void string(Pose p, int bone, float[] h, float nx, float ny, float nz, int way, float[] spare) {
        p.settle(bone);
        float[] b = p.at[bone];
        M4.point(h, nx, ny, nz, spare);
        float dx = spare[0] - b[12], dy = spare[1] - b[13], dz = spare[2] - b[14];
        float x = b[0] * dx + b[1] * dy + b[2] * dz, y = b[4] * dx + b[5] * dy + b[6] * dz, z = b[8] * dx + b[9] * dy + b[10] * dz;
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        // Turn its y towards there: forward and back, and then from side to side.
        p.set[bone * 9] = (float) Math.asin(Math.max(-1, Math.min(1, z * way / l)));
        p.set[bone * 9 + 2] = (float) Math.atan2(-x * way, y * way);
        p.set[bone * 9 + 7] = l / 10;
    }
}
