package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * A pebble with opinions. Goes in hops and sits between them, wherever it is taken to; says one thing, with a throat bigger than its head
 * ("croak"); and is always a little surprised by its own tongue ("tongue"). "leap" is the long one, into the water.
 */
public final class Frog extends Body {
    private final int head, throat, lids, tongue, air, blow, lick;
    private final int[] thigh = new int[2], calf = new int[2], arm = new int[2];

    public Frog() {
        super("frog");
        walkSpeed = .8f;
        runSpeed = 2.4f;
        int[] green = Coat.ramp(0x6E9440, .95), cream = Coat.ramp(0xE0D6A0, .6), moss = Coat.ramp(0x4C6A30);
        Coat skin = Coat.skin(green).ink("dy", moss[2], 0xC9C860), pale = Coat.flat(cream), pink = Coat.flat(Coat.ramp(0xD6707A));
        Model.Bone hip = model.root("hip", 0, 2.2, 1);
        hip.box(-2, -1.6, -3, 4, 3, 5, 10, 0, 0, skin.on(Paint.UP, 0, 0, "y..y", "yd.y", "y..y", "y.dy", "y..y").bottom(1, pale));
        Model.Bone h = hip.bone("head", 0, .7, -2.4);
        h.box(-2.5, -1.4, -3, 5, 2, 4, skin.bottom(1, pale)).box(-2.5, .6, -2.4, 5, 1, 3, skin.shade(1));
        Coat eye = Coat.flat(green).ink("gk", 0xE8B83C, 0x15110C);
        for (int i = -1; i <= 1; i += 2) h.box(i > 0 ? 1.7 : -2.7, 1, -2, 1, 2, 2, eye.on(Paint.EAST, 0, 0, "kg", "gg").on(Paint.WEST, 0, 0, "gk", "gg").on(Paint.NORTH, 0, 0, "k", "g"));
        h.bone("lids", 0, 3.05, -1).joined().over(1.7, -2, -1, 1, 2, 2, .08, skin.shade(1)).over(-2.7, -2, -1, 1, 2, 2, .08, skin.shade(1));
        h.bone("jaw", 0, -1, .4).joined().box(-2.4, -.8, -3.2, 5, 1, 4, pale);
        h.bone("throat", 0, -1.2, -1).box(-1.5, -2, -2, 3, 3, 3, pale.shade(1));
        h.bone("tongue", 0, -.9, -2.6).box(-.5, -.5, -8, 1, 1, 8, pink).box(-1, -.6, -9, 2, 1, 1, pink.shade(1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone t = hip.side(i, "thigh", 1.8, -.4, 1.4).turned(0, i * -38, 0);
            t.box(-1, -1, -4, 2, 2, 4, skin.on(Paint.UP, 0, 0, "..", "dd", "..", "dd"));
            Model.Bone c = t.bone("calf", 0, -.4, -3.6);
            c.box(-.6, -.6, 0, 1, 1, 4, skin.shade(-1));
            c.bone("toes", 0, -.4, 3.8).box(-1, -.6, -3, 2, 1, 3, skin.shade(1));
            hip.side(i, "arm", 1.8, -.4, -2.2).turned(0, 0, i * 14).box(-.5, -1.8, -.5, 1, 2, 1, skin.shade(-1)).box(-.8, -2.2, -1.6, 2, 1, 2, skin.shade(1));
        }
        model.mark("eyes", h, 0, 2, -2).mark("mouth", h, 0, -.6, -3);
        ready();
        head = h.index;
        throat = model.get("throat").index;
        lids = model.get("lids").index;
        tongue = model.get("tongue").index;
        for (int i = 0; i < 2; i++) {
            thigh[i] = model.get(i == 0 ? "thighR" : "thighL").index;
            calf[i] = model.get(i == 0 ? "calfR" : "calfL").index;
            arm[i] = model.get(i == 0 ? "armR" : "armL").index;
        }
        air = dial("air");
        blow = dial("blow");
        lick = dial("lick");
        size = new Size(.35, .35, .25);
        act(new Act("croak", 9, 9, 2.2, 0, 0)).holds(.1, .3).key(.2, "#blow .3 | hip+ 0 -.3 0").key(.4, 'o', "#blow 1 | hip+ 0 .4 0 | head 8 0 0").key(.62, "#blow .3 | hip+ 0 -.2 0 | head 0 0 0").key(.8, 'o', "#blow 1.1 | hip+ 0 .4 0 | head 8 0 0").key(1.05, "#blow .3 | hip+ 0 -.2 0 | head 0 0 0").key(1.25, 'o', "#blow 1.3 | hip+ 0 .6 0 | head 12 0 0").key(1.7, 's', "#blow 1.2").key(1.9, "#blow 0 | hip+ 0 0 0 | head 0 0 0");
        act(new Act("tongue", 9, 9, 1.4, 0, 0)).holds(.1, .3).key(.3, "head 14 10 0").key(.4, 'i', "jaw -30 0 0 | #lick 1 | hip+ 0 0 -1").key(.46, 'l', "#lick 1").key(.54, "#lick 0 | jaw -10 0 0 | hip+ 0 0 .6").key(.62, 'l', "jaw 0 0 0 | head 0 0 0 | hip+ 0 0 0").key(.9, "head 0 0 14").key(1.1, "head 0 0 14");
        act(new Act("leap", 9, 9, 1.1, 0, 0).leaping(.22, .86, 1.7, .8)).holds(.06, .2).key(.2, "hip+ 0 -.8 .6 | hip -4 0 0").key(.3, 'o', "#air 1 | hip 34 0 0 | hip+ 0 0 0").key(.6, "#air 1 | hip 0 0 0").key(.84, "#air .5 | hip -34 0 0").key(.95, "#air 0 | hip 0 0 0 | hip+ 0 -.9 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        float k = 1 - s.dead, breath = Math.max(0, wave(m.time * 1.3)) * .16f * k;
        // It sits while it is carried along and then catches up all at once: all the ground it covers is covered in the air.
        float far = m.forward > 2 ? 1.1f : .6f, f = m.walked / far - (float) Math.floor(m.walked / far), go = m.swimming ? 0 : s.going * k * (1 - s.rooted), hop = Ease.clamp((f - .45f) / .5f), at = Ease.mix(hop, Ease.soft(hop), .4f), up = 4 * hop * (1 - hop), tip = hop > 0 && hop < 1 ? (.5f - hop) * go : 0;
        // Never further from where it is than half a hop, before or behind.
        move(p, hip, 0, up * far * 6.4f * go, -(at - f) * far * 16 * go);
        turn(p, hip, tip * 60, 0, 0);
        turn(p, head, -tip * 34, Math.max(-30, Math.min(30, -m.lookYaw)) * k, 0);
        s.dial[air] += up * go;
        for (int i = 6; i < 9; i++) p.set[throat * 9 + i] = .55f + breath;
        if (m.swimming) {
            // Kick, and glide.
            float c = m.time * 1.1f + m.seed * .1f, n = c - (float) Math.floor(c);
            move(p, hip, 0, -2.6f, 0);
            s.dial[air] += Ease.over(n, 0, .16f) * (1 - Ease.over(n, .5f, .95f)) * Math.max(.3f, s.going);
        }
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
        if (m.dead >= 0) turn(p, hip, 0, 0, 178 * Ease.soft(Math.min(1, m.dead / .4f)));
    }

    @Override
    protected void finish(Pose p, Motion m, State s) {
        float a = Ease.clamp(s.dial(air)), b = s.dial(blow), out = s.dial(lick);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            // Folded in three, and then all of it out behind.
            turn(p, thigh[i], -14 * a, side * -124 * a, 0);
            turn(p, calf[i], 0, side * 160 * a, 0);
            turn(p, arm[i], -44 * a, 0, 0);
        }
        for (int i = 6; i < 9; i++) {
            p.set[throat * 9 + i] += b * .95f;
            p.set[tongue * 9 + i] = out <= .02f ? .001f : i == 8 ? out : 1;
        }
        float c = Ease.sometimes(m.time, m.seed, 3.7f, .24f), shut = c < 0 ? 0 : (float) Math.sin(c * Math.PI);
        p.set[lids * 9 + 7] = Math.max(.001f, Math.max(shut, Math.max(s.dead, m.mood == Motion.SLEEP ? m.moodIn : Math.min(1, b * .6f))));
    }
}
