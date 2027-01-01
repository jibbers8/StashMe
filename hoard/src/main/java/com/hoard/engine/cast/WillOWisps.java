package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Seven lights over the marsh that would like you to come and see something. How many are left is how much is left of them: {@link Motion#bare}. */
public final class WillOWisps extends Swarm {
    private final int dart, flare;

    public WillOWisps() {
        super("will o wisps", 7, 20);
        dart = dial("dart");
        flare = dial("flare");
        for (int i = 0; i < each.length; i++) {
            dangle("wick" + i, 0, 3, 0, 60, 5, -160, 80);
            dangle("smoke" + i, 0, 3, 0, 40, 4, -160, 80);
        }
        size = new Size(1.6, 1.9, 1.25);
        for (int i = 0; i < each.length; i++) size.part("one" + i, -2.5, -2.5, -2.5, 5, 6, 5, i == 0 ? 1.6 : 1.1);
        // They close up, and then come through you one after another.
        act(new Act("dart", .75, 1.35, 2, 3.6, 40))
                .key(.4, "#gather .55 | hip+ 0 3 6").key(.7, "#gather .8 | hip+ 0 4 9 | #dart 0").key(1.4, 'l', "#gather .6 | hip+ 0 2 4 | #dart 1").key(1.42, 'l', "#dart 1");
        // All in, very bright. Then all out.
        act(new Act("flare", 1.05, 1.25, 2.1, 3, 360))
                .key(.5, "#gather .7 | #flare .3 | hip+ 0 2 0").key(.95, 's', "#gather 1 | #flare .5 | hip+ 0 5 0").key(1.05, 'i', "#gather 1 | #flare 1 | hip+ 0 -4 0")
                .key(1.2, 'o', "#gather 0 | #spread 1 | #flare 1 | hip+ 0 -8 0").key(1.6, 's', "#spread .4 | #flare .1 | hip+ 0 -5 0");
    }

    @Override
    protected void build(Model.Bone on, int i) {
        int big = i == 0 ? 5 : 4;
        double h = big / 2.0;
        // A small drowned face with a light on inside it.
        Paint glow = Coat.glow(i % 3 == 1 ? 0xB8F59A : 0x8CF0D8, 225);
        Coat face = Coat.flat(Coat.ramp(i % 3 == 1 ? 0xC4F7AE : 0xA6F5E2, .35)).side(Coat.ALL, glow).ink("k", 0x123038);
        on.box(-h, -h, -h, big, big, big, i == 0 ? face.on(Paint.NORTH, 0, 1, "k...k", "k...k", "..k..", ".kkk.") : i % 2 == 0 ? face.on(Paint.NORTH, 0, 1, "k..k", "....", ".kk.") : face.on(Paint.NORTH, 0, 1, "k..k", ".kk.", ".kk."));
        Model.Bone w = on.bone("wick" + i, 0, h, 0);
        w.box(-1.5, 0, -1.5, 3, 3, 3, Coat.glow(0x63DCC4, 170));
        w.bone("smoke" + i, 0, 3, 0).box(-1, 0, -1, 2, 2, 2, Coat.glow(0x3FAE9C, 120)).box(-.5, 2, -.5, 1, 2, 1, Coat.glow(0x2C8C80, 90));
    }

    @Override
    protected void place(Pose p, Motion m, State s, int i, float x, float y, float z) {
        float in = 1 - .86f * s.dial(gather), out = s.dial(spread), k = 1, left = each.length * (1 - m.bare);
        x *= in;
        y *= in;
        z *= in;
        if (out > 0) {
            double a = i * 2 * Math.PI / each.length;
            x = Ease.mix(x, (float) Math.cos(a) * 46, out);
            z = Ease.mix(z, (float) Math.sin(a) * 46, out);
            y = Ease.mix(y, 0, out);
        }
        // They go along in a string, and the small ones are always late.
        float late = (i + .5f) / each.length * 1.7f * (1 - s.rooted) * (1 - s.dead);
        x += Math.max(-5, Math.min(5, m.left)) * late;
        z += Math.max(-3, Math.min(6, m.forward)) * late;
        float d = s.dial(dart);
        if (d > 0) {
            // One after another: a third of the time each, there and round and back.
            float u = Ease.clamp(d * 3 - i * 2f / (each.length - 1));
            if (u > 0 && u < 1) {
                float go = wave(u / 2), side = wave(u) * 9 * (i % 2 == 0 ? 1 : -1);
                x = Ease.mix(x, side, go);
                y = Ease.mix(y, 0, go);
                z -= go * 58;
            }
        }
        k *= 1 + .5f * s.dial(flare) + .06f * wave(m.time * 2.3 + i * .4);
        if (m.struck > 0) {
            float hit = m.struck * m.struck;
            x += (float) Math.sin(Math.toRadians(m.struckYaw)) * 9 * hit + wave(i * .43) * 7 * hit;
            z -= (float) Math.cos(Math.toRadians(m.struckYaw)) * 9 * hit;
            k *= 1 - .3f * hit;
        }
        if (m.broken > 0) {
            y = Ease.mix(y, -13 + 1.5f * wave(m.time * .5 + i * .3), m.broken);
            k *= 1 - (.25f + .15f * wave(m.time * 5 + i * .7)) * m.broken;
        }
        // The last one alight is number 0.
        k *= Ease.clamp((left - i) * 2);
        if (m.dead >= 0) {
            float t = Ease.clamp((m.dead - i * .09f) / .45f);
            y -= t * t * 16;
            k *= 1 - t;
        }
        move(p, each[i], x, y, z);
        scale(p, each[i], k);
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
    }
}
