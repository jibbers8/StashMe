package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Two over the water: there, then somewhere else, with nothing in between. The red one has made up its mind to be exactly where the blue one
 * is, and is always one place too late. Their feet are the top of the water.
 */
public final class Dragonflies extends Swarm {
    private final int[] wings = new int[8];

    public Dragonflies() {
        super("dragonflies", 2, 13);
        for (int i = 0; i < 2; i++) for (int j = 0; j < 4; j++) wings[i * 4 + j] = model.get("wing" + i + (j < 2 ? "f" : "b") + (j % 2 == 0 ? "R" : "L")).index;
        size = new Size(1, 1.2, .8);
    }

    @Override
    protected void build(Model.Bone on, int i) {
        int[] c = i == 0 ? Coat.ramp(0x2FA6C8, 1) : Coat.ramp(0xC8462E, 1);
        Coat body = Coat.plate(c).ink("k", 0x18222C), web = Coat.flat(Coat.ramp(0xC8E4E8, .5));
        on.box(-1, -.5, -2, 2, 2, 2, body).box(-1.5, -.2, -3, 3, 1, 1, Coat.plate(Coat.ramp(0x2C5A44))).box(-.5, 0, 0, 1, 1, 7, body.on(Paint.UP, 0, 0, ".", "k", ".", "k", ".", "k", "."));
        for (int j = 0; j < 2; j++) for (int side = -1; side <= 1; side += 2) on.side(side, "wing" + i + (j == 0 ? "f" : "b"), .8, 1.4, -1.5 + j * 1.6).box(side > 0 ? 0 : -6, 0, -.5, 6, 1, 1, web);
    }

    /** Where it is in its row of places, each a dart and a wait. A little later, the same places. */
    @Override
    protected void where(int i, float t, float[] at) {
        t = t * .8f - i * .45f;
        int n = (int) Math.floor(t);
        float k = Ease.soft(Math.min(1, (t - n) * 4.6f));
        at[0] = Ease.mix(Ease.noise(n, 5) - .5f, Ease.noise(n + 1, 5) - .5f, k) * 34;
        at[1] = Ease.mix(Ease.noise(n, 12), Ease.noise(n + 1, 12), k) * 8 + i * 1.5f;
        at[2] = Ease.mix(Ease.noise(n, 18) - .5f, Ease.noise(n + 1, 18) - .5f, k) * 34;
    }

    @Override
    protected void place(Pose p, Motion m, State s, int i, float x, float y, float z) {
        float t = (m.time + m.seed * .37f) * .8f - i * .45f, f = t - (float) Math.floor(t);
        int n = (int) Math.floor(t);
        // Turns to where it will go next, a moment before it goes.
        float dx = Ease.noise(n + 1, 5) - Ease.noise(n, 5), dz = Ease.noise(n + 1, 18) - Ease.noise(n, 18), ex = Ease.noise(n + 2, 5) - Ease.noise(n + 1, 5), ez = Ease.noise(n + 2, 18) - Ease.noise(n + 1, 18);
        double a = Math.atan2(-dx, -dz), d = Math.atan2(-ex, -ez) - a;
        d -= Math.round(d / (2 * Math.PI)) * 2 * Math.PI;
        p.set[each[i] * 9 + 1] = (float) (a + d * Ease.over(f, .7f, .84f));
        turn(p, each[i], -16 * Ease.over(f, 0, .06f) * (1 - Ease.over(f, .14f, .24f)), 0, 0);
        move(p, each[i], x, y + wave(m.time * 1.3 + i * .4f) * .5f, z);
        scale(p, each[i], .8f);
        for (int j = 0; j < 4; j++) {
            float w = 16 * wave(m.time * 14 + (j < 2 ? 0 : .5f)) + 6;
            turn(p, wings[i * 4 + j], 0, (j % 2 == 0 ? 1 : -1) * (j < 2 ? 10 : -12), j % 2 == 0 ? w : -w);
            p.set[wings[i * 4 + j] * 9 + 7] = .25f;
        }
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
    }
}
