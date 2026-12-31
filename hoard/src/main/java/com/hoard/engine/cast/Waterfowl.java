package com.hoard.engine.cast;

import com.hoard.engine.model.Pose;

/** Birds that sit on the water as if it had been put there for them. Swimming, their feet are the top of it. */
abstract class Waterfowl extends Bird {
    /** Pixels of it under water. */
    protected float draught = 1.6f;
    private float belly;

    protected Waterfowl(String name) {
        super(name);
    }

    protected void afloat(double belly) {
        this.belly = (float) belly;
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        if (!m.swimming || s.dead > 0) return;
        float t = m.time + m.seed * .13f;
        move(p, hip, 0, -belly - draught + wave(t * .42) * .25f, 0);
        turn(p, hip, wave(t * .42 + .2) * 1.6f, 0, wave(t * .31) * 2.2f);
        // Its head goes with each stroke, its tail says what it thinks of it.
        move(p, neck, 0, 0, wave(t * 1.5) * s.going * .5f);
        float w = Ease.sometimes(t, m.seed, 4.6f, .5f);
        if (w >= 0) turn(p, tail, 0, wave(w * 3) * 26 * (1 - w), 0);
        for (int i = 0; i < limbs.size(); i++) {
            int a = i * 8;
            float side = wave(t * (.5f + s.going * 1.4f) + i * .5f);
            s.aim[a + 1] -= belly * .55f + 1.2f;
            s.aim[a + 2] += 1.5f + side * (1 + 2.5f * s.going);
            s.aim[a + 4] -= .5f + side * .5f;
        }
    }
}
