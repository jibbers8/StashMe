package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * Across a road, six blocks of it from its right to its left, with rags on it so that it will be seen, which is not how one does it. Its feet
 * are the ground in the middle of the road. {@link Motion#extra}: 0 lying in the road, 1 pulled tight at the height of a goblin's belt.
 */
public final class Rope extends Thing {
    private static final int MANY = 12;
    private final int[] part = new int[MANY];

    public Rope() {
        super("rope");
        Coat hemp = Coat.mail(Coat.ramp(0xB89A64));
        int[] rags = {0xA8382E, 0x4E7A56, 0xC8843A, 0x4A6478};
        Model.Bone b = model.root("hip", 0, 0, 0);
        for (int i = 0; i < MANY; i++) {
            Model.Bone r = b.bone("part" + i, i * 8 - 48, 0, 0);
            r.over(0, -.5, -.5, 8, 1, 1, i % 2 == 0 ? .02 : .06, hemp);
            if (i % 3 == 1) r.bone("rag" + i, 4, -.4, 0).box(-1.5, -5, -.5, 3, 5, 1, Coat.cloth(Coat.ramp(rags[i / 3])).torn(2));
        }
        ready();
        for (int i = 0; i < MANY; i++) part[i] = model.get("part" + i).index;
        for (int i = 1; i < MANY; i += 3) dangle("rag" + i, 0, -4, 0, 30, 2.4, 240, 80);
        size = new Size(6, .6, .5);
    }

    /** How high it is, so far along: 0 to 1. */
    private static float high(float at, Motion m) {
        float k = Ease.clamp(m.extra), out = at * 2 - 1, sag = 1 - out * out, tug = Math.max(0, wave(m.time * .8));
        return .6f + (7.4f - sag * (4 - 3 * k + tug)) * k + (1 - k) * Math.max(0, out * out * out * out - .3f) * 5 * Math.min(1, k * 8 + .4f) + wave(m.time * 3.1 + at * 1.5) * .25f * sag * k;
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        for (int i = 0; i < MANY; i++) {
            float a = high(i / (float) MANY, m), b = high((i + 1) / (float) MANY, m), loose = (1 - Ease.clamp(m.extra)) * 3, za = wave(i * .19) * loose, zb = wave((i + 1) * .19) * loose;
            move(p, part[i], 0, a, za);
            turn(p, part[i], 0, -Math.toDegrees(Math.atan2(zb - za, 8)), Math.toDegrees(Math.atan2(b - a, 8)));
        }
    }
}
