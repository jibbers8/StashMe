package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** Three with work to do, and a fat one with too much on its knees, who sinks, notices, and climbs again. Put their feet a block under the blossom. */
public final class Bees extends Swarm {
    private final int[] right, left;

    public Bees() {
        super("bees", 4, 16);
        wide = 9;
        quick = .14f;
        tall = 3;
        right = new int[each.length];
        left = new int[each.length];
        for (int i = 0; i < each.length; i++) {
            right[i] = model.get("wing" + i + "R").index;
            left[i] = model.get("wing" + i + "L").index;
        }
        size = new Size(.7, 1.4, 1);
    }

    @Override
    protected void build(Model.Bone on, int i) {
        Coat fluff = Coat.fur(Coat.ramp(0xE0A030, .8)), dark = Coat.fur(Coat.ramp(0x3A2A22)), white = Coat.fur(Coat.ramp(0xF0E8D8, .4)), wing = Coat.flat(Coat.ramp(0xDDE8EC, .4));
        if (i < 3) on.box(-1, -1, -2, 2, 2, 1, dark).box(-1, -1, -1, 2, 2, 1, fluff).box(-1, -1, 0, 2, 2, 1, dark).box(-1, -1, 1, 2, 2, 1, fluff).box(-.5, -.6, 2, 1, 1, 1, dark);
        else on.box(-1, -1, -3, 2, 2, 1, dark).box(-1.5, -1.5, -2, 3, 3, 1, fluff).box(-1.5, -1.5, -1, 3, 3, 1, dark).box(-1.5, -1.5, 0, 3, 3, 1, fluff).box(-1, -1, 1, 2, 2, 1, white).box(1.4, -2.2, -.8, 1, 1, 1, fluff.shade(1)).box(-2.4, -2.2, -.8, 1, 1, 1, fluff.shade(1));
        for (int side = -1; side <= 1; side += 2) on.side(side, "wing" + i, .6, i < 3 ? 1.1 : 1.6, -.6).box(side > 0 ? 0 : -3, 0, -.5, 3, 1, 2, wing);
    }

    @Override
    protected void place(Pose p, Motion m, State s, int i, float x, float y, float z) {
        float t = m.time + m.seed * .1f + i * 3.1f;
        if (i == 3) {
            // Down by its own weight, then all at once up.
            float c = t * .22f, f = c - (float) Math.floor(c), sink = f < .75f ? f / .75f : 1 - Ease.soft((f - .75f) / .25f);
            y += 3 - 9 * sink;
            turn(p, each[i], -8 + 34 * Ease.over(f, .72f, .78f) * (1 - Ease.over(f, .92f, 1)), 0, wave(t * .9) * 10);
        } else {
            // It stops in front of a thing, and looks, and goes on.
            turn(p, each[i], wave(t * .6) * 8, 0, wave(t * 1.3) * 12);
        }
        move(p, each[i], x + .4f * wave(t * 2.9), y + .5f * wave(t * 3.7), z + .4f * wave(t * 3.1));
        scale(p, each[i], .75f);
        float w = 20 + 34 * wave(m.time * 17 + i * .3f);
        turn(p, right[i], 0, -14, w);
        turn(p, left[i], 0, 14, -w);
        p.set[right[i] * 9 + 7] = p.set[left[i] * 9 + 7] = .3f;
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
    }
}
