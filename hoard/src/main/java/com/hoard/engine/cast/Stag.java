package com.hoard.engine.cast;

import com.hoard.engine.model.Pose;

/** The one with the hat. Combs the grass with it while he eats; standing, he lays it along his back and asks the wind who is there. */
public final class Stag extends Deer {
    public Stag() {
        super("stag", true);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float free = idle(m, s);
        if (free <= 0) return;
        if (m.mood == Motion.EAT) {
            float f = Ease.sometimes(m.time, m.seed + 23, 11, 2.4f), k = swell(f, 5) * free * Math.max(0, Ease.soft(m.moodIn) - raised);
            if (k <= 0) return;
            turn(p, neck, 0, wave(f * 3) * 20 * k, 0);
            turn(p, head, -12 * k, wave(f * 3 - .12f) * 14 * k, wave(f * 3 - .06f) * 24 * k);
        } else if (m.mood == Motion.STAND) {
            float f = Ease.sometimes(m.time, m.seed + 23, 10, 3.2f), k = swell(f, 4) * free;
            if (k <= 0) return;
            turn(p, neck, 8 * k, wave(f) * 9 * k, 0);
            turn(p, head, 34 * k, wave(f - .1f) * 10 * k, 0);
        }
    }
}
