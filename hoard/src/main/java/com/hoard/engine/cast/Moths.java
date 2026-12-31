package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Round a lamp, for the whole of their lives, which are not long. Put their feet as far under it as they fly high: 20 pixels. */
public final class Moths extends Swarm {
    private final int[] right, left;

    public Moths() {
        super("moths", 5, 20);
        wide = 7;
        quick = .5f;
        tall = 5;
        right = new int[each.length];
        left = new int[each.length];
        for (int i = 0; i < each.length; i++) {
            right[i] = model.get("wing" + i + "R").index;
            left[i] = model.get("wing" + i + "L").index;
        }
        size = new Size(.8, 1.6, 1.2);
    }

    @Override
    protected void build(Model.Bone on, int i) {
        int[] t = Coat.ramp(i % 2 == 0 ? 0xCDBE9C : 0xA98E6C, .7);
        on.box(-.5, -.5, -1, 1, 1, 2, Coat.fur(t).shade(-1));
        for (int side = -1; side <= 1; side += 2) on.side(side, "wing" + i, .3, .4, 0).box(0, 0, -1, i % 2 == 0 ? 2 : 3, 1, 2, Coat.flat(t).ink("k", 0x4A3426).on(Paint.UP, 0, 0, i % 2 == 0 ? ".." : "..k", i % 2 == 0 ? ".k" : "..."));
        // Half size: they are moths.
    }

    @Override
    protected void place(Pose p, Motion m, State s, int i, float x, float y, float z) {
        // Never in a straight line.
        move(p, each[i], x + 1.6 * wave(m.time * 1.9 + i * .3), y + 1.4 * wave(m.time * 2.7 + i * .5), z + 1.6 * wave(m.time * 2.3 + i * .7));
        scale(p, each[i], .55f);
        float f = 14 + 46 * (.5f + .5f * wave(m.time * 9 + i * .29));
        turn(p, right[i], 0, 0, f);
        turn(p, left[i], 0, 0, -f);
        p.set[right[i] * 9 + 7] = p.set[left[i] * 9 + 7] = .3f;
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
    }
}
