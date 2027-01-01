package com.hoard.engine.cast;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * Anything that goes on four legs. Its bones are hip, chest (in front of it), neck, head, and in pairs arm, fore, paw and leg, shin,
 * foot; jaw, lids, and tail, tail2, tail3 if it has them.
 */
public abstract class Beast extends Body {
    protected int chest, neck, head, jaw = -1, lids = -1;
    protected int pawR, pawL, footR, footL;
    /** Pixels up and down at each step, walking and at a gallop; degrees its back bends and stretches at a gallop. */
    protected float bob = .5f, bound = 3, stretch = 12;
    /** Pixels it sinks when it is ready, and degrees its head goes down. */
    protected float crouch = 1.5f, stalk = 14;
    protected float restless = 1;
    /** Degrees its neck goes down to reach the grass. */
    protected float graze = 58;

    /** How high its hips are when it lies on its belly. */
    protected float flat = 3.6f;

    /** Of whichever one is being posed at the moment: how far it has its head up from the grass to look round, and how far its eyes are shut by what it is doing. */
    protected float raised, closed;

    protected Beast(String name) {
        super(name);
    }

    protected Beast(String name, float grain) {
        super(name, grain);
    }

    @Override
    protected void ready() {
        super.ready();
        chest = model.get("chest").index;
        neck = model.get("neck").index;
        head = model.get("head").index;
        jaw = model.has("jaw") ? model.get("jaw").index : -1;
        lids = model.has("lids") ? model.get("lids").index : -1;
    }

    /** All four. Hocks bend backwards, and so do elbows. */
    protected void legs(double toe, double heel) {
        leg("legR", "shinR", "footR", toe, heel, 0, 0).bends(0, 0, -1);
        leg("legL", "shinL", "footL", toe, heel, .5, .12).bends(0, 0, -1);
        leg("armR", "foreR", "pawR", toe, heel, .25, .5).bends(0, 0, 1);
        leg("armL", "foreL", "pawL", toe, heel, .75, .62).bends(0, 0, 1);
        footR = limb("footR");
        footL = limb("footL");
        pawR = limb("pawR");
        pawL = limb("pawL");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        raised = closed = 0;
        float t = m.time, r = s.running, free = 1 - s.rooted, w = s.going * free, calm = (1 - s.going) * free * (1 - s.dead), f = s.cycle;
        float air = wave(t * (.3 + .3 * (m.alert > .5f ? 1 : 0)) + m.seed * .13) * (1 - s.dead);
        p.set[chest * 9 + 6] += air * .015f;
        p.set[chest * 9 + 7] += air * .02f;
        float shift = Ease.drift(t * .5f, m.seed) * calm;
        move(p, hip, shift * .7, -s.ready * crouch * (1 - r), 0);
        turn(p, hip, 0, shift * 2, shift * -1.5);
        turn(p, chest, 0, shift * -3, shift * 2);

        float about = (1 - Math.max(m.alert, s.ready)) * (1 - s.dead) * (1 - m.broken) * free;
        float yaw = Ease.glance(t, m.seed, 2.4f / restless) * 38 * about + Math.max(-80, Math.min(80, -m.lookYaw)) * (1 - s.dead);
        float pitch = Ease.glance(t, m.seed + 5, 3) * 10 * about + Math.max(-40, Math.min(40, -m.lookPitch)) * (1 - s.dead);
        turn(p, neck, pitch * .4 - stalk * s.ready * free, yaw * .45, 0);
        turn(p, head, pitch * .6 + stalk * .9 * s.ready * free, yaw * .5, 0);
        // Along the back when it turns.
        turn(p, chest, 0, Math.max(-16, Math.min(16, -m.turning * .06)) * free, 0);
        turn(p, hip, 0, 0, Math.max(-10, Math.min(10, m.turning * .035)) * -r * free);

        // At a walk its shoulders roll and its head nods; at a gallop the whole back works.
        float walk = w * (1 - r), run = w * r;
        move(p, hip, wave(f + .1) * .5 * walk, wave(2 * f + .1) * bob * walk + wave(f + .02) * bound * run, 0);
        turn(p, hip, wave(f + .2) * -stretch * .8 * run, wave(f) * 4 * walk, wave(f) * -3 * walk);
        turn(p, chest, wave(f + .2) * stretch * 1.5 * run, wave(f) * -7 * walk, wave(f + .25) * 3.5 * walk);
        turn(p, neck, wave(f + .28) * -stretch * .7 * run + wave(2 * f + .3) * 3 * walk - 10 * run, wave(f) * 3 * walk, 0);
        turn(p, head, wave(f + .33) * -stretch * .3 * run + 8 * run - wave(2 * f + .3) * 2 * walk, 0, 0);
        if (jaw >= 0) turn(p, jaw, -(4 + 4 * wave(t * 2.4)) * run, 0, 0);
        mood(p, m, s);
    }

    /** 0 to 1: nothing is going on, and it may do as it likes. */
    static float idle(Motion m, State s) {
        return Math.max(0, (1 - s.going) * (1 - s.rooted) * (1 - s.dead) * (1 - m.alert) * (1 - m.broken) * (1 - m.struck));
    }

    /** Whoever is off at a run has let go of the ground, whatever it was doing: or it would slide along, sitting. Not for foes, whose blows take their feet with them. */
    static float loose(float rooted, float pace, float walk) {
        return rooted * (1 - Ease.over(pace, walk, walk * 1.8f));
    }

    /** From 0 up to 1 quickly, and back to 0 at the end of something that goes from 0 to 1. */
    static float swell(float f, float steep) {
        return f < 0 ? 0 : Ease.soft(Math.min(f, 1 - f) * steep);
    }

    /** Seconds it keeps its head up for, each time it stops eating to look round. */
    protected float watches(Motion m) {
        return 1.6f;
    }

    /** Down on its haunches, this far. */
    protected void sit(Pose p, State s, float k) {
        float tall = model.get("hip").y, back = limbs.get(footR).upper + limbs.get(footR).lower;
        move(p, hip, 0, -(tall - 4) * k, 1.5 * k);
        turn(p, hip, 42 * k, 0, 0);
        turn(p, chest, 4 * k, 0, 0);
        turn(p, neck, -22 * k, 0, 0);
        turn(p, head, -20 * k, 0, 0);
        s.aim[footR * 8 + 2] -= back * .55f * k;
        s.aim[footL * 8 + 2] -= back * .55f * k;
        s.aim[pawR * 8 + 2] += back * .28f * k;
        s.aim[pawL * 8 + 2] += back * .28f * k;
    }

    protected void mood(Pose p, Motion m, State s) {
        float k = Ease.soft(m.moodIn) * (1 - s.dead);
        if (k <= 0) return;
        float t = m.time + m.seed * .31f, tall = model.get("hip").y, back = limbs.get(footR).upper + limbs.get(footR).lower;
        switch (m.mood) {
            case Motion.SIT:
                sit(p, s, k);
                break;
            case Motion.SLEEP:
                move(p, hip, 0, -(tall - 3) * k, 0);
                turn(p, chest, wave(t * .2) * 1.5 * k, 20 * k, 0);
                turn(p, neck, -30 * k, 45 * k, 0);
                turn(p, head, 6 * k, 40 * k, 0);
                for (int f : new int[]{footR, footL}) s.aim[f * 8 + 2] -= back * .5f * k;
                for (int f : new int[]{pawR, pawL}) s.aim[f * 8 + 2] -= back * .5f * k;
                s.aim[pawR * 8] -= 2 * k;
                break;
            case Motion.EAT: {
                float lasts = watches(m), tug = wave(t * 1.6), up = Ease.sometimes(t, m.seed, lasts + 3.4f, lasts), look = swell(up, lasts * 3.1f);
                raised = look * k;
                turn(p, neck, (-graze + tug * 5) * k * (1 - look), wave(t * .6) * 10 * k, 0);
                turn(p, head, (12 - tug * 9) * k * (1 - look) + 12 * look * k, look * 25 * k * (m.seed % 2 == 0 ? 1 : -1), tug * 5 * k * (1 - look));
                turn(p, chest, -10 * k * (1 - look), 0, 0);
                if (jaw >= 0) turn(p, jaw, (-9 - 8 * wave(t * 3.2)) * k, 0, 0);
                for (int f : new int[]{pawR, pawL}) s.aim[f * 8] += (f == pawR ? 1 : -1) * k;
                break;
            }
            case Motion.COWER:
                move(p, hip, wave(t * 9) * .3 * k, -tall * .35 * k, 0);
                turn(p, neck, -30 * k, 0, 0);
                turn(p, head, 10 * k, 0, 0);
                break;
            case Motion.FLAT: {
                // Its belly in the grass, its chin in the grass, nothing of it higher than the grass. Then one look up.
                Model.Bone n = model.bones.get(neck), h = model.bones.get(head);
                float down = (float) Math.toDegrees(n.rx) + 6, look = Ease.sometimes(t, m.seed, 3.3f, 1.2f), up = look < 0 ? 0 : Ease.over(look, 0, .3f) * (1 - Ease.over(look, .75f, .95f));
                move(p, hip, wave(t * 9) * .15 * k, -(tall - flat) * k, 0);
                turn(p, chest, -2 * k, 0, 0);
                turn(p, neck, (-down + 14 * up) * k, 0, 0);
                turn(p, head, (-(float) Math.toDegrees(h.rx) - 4 + 10 * up) * k, 0, 0);
                for (int f : new int[]{footR, footL}) s.aim[f * 8 + 2] -= back * .5f * k;
                for (int f : new int[]{pawR, pawL}) s.aim[f * 8 + 2] -= back * .5f * k;
                break;
            }
            default:
        }
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
        if (m.struck > 0) {
            float k = m.struck, hit = k * k * (3 - 2 * k), whip = (float) Math.sin((1 - k) * 7) * k, a = (float) Math.toRadians(m.struckYaw), right = (float) Math.sin(a), on = (float) Math.cos(a);
            move(p, hip, right * 3 * hit, -1.5 * hit, -on * 3 * hit);
            turn(p, hip, on * -5 * hit, right * -8 * hit, -right * 10 * hit);
            turn(p, chest, on * -6 * hit, right * 16 * hit, -right * 8 * hit);
            turn(p, neck, on * 14 * hit, right * (-26 * hit + 22 * whip), 0);
            turn(p, head, 12 * hit, right * (-18 * hit + 20 * whip), right * 14 * hit);
            if (jaw >= 0) turn(p, jaw, -26 * hit, 0, 0);
        }
        if (m.broken > 0) {
            float k = m.broken, t = m.time * .8f + m.seed * .1f, x = wave(t);
            move(p, hip, x * 1.6 * k, (-model.get("hip").y * .22 + wave(t * 2) * .4) * k, 0);
            turn(p, hip, 4 * k, x * 5 * k, x * -7 * k);
            turn(p, chest, -8 * k, x * -8 * k, x * 8 * k);
            turn(p, neck, (-24 + wave(t + .2) * 8) * k, wave(t + .1) * 20 * k, 0);
            turn(p, head, -8 * k, wave(t) * 10 * k, wave(t - .1) * 18 * k);
            for (int f : new int[]{footR, footL, pawR, pawL}) s.aim[f * 8] += (f == footR || f == pawR ? 2.2f : -2.2f) * k;
            if (jaw >= 0) turn(p, jaw, -20 * k, 0, 0);
        }
        if (m.dead >= 0) fall(p, m, s, m.dead);
    }

    /** Over on its side, legs out stiff. */
    protected void fall(Pose p, Motion m, State s, float t) {
        float over = Ease.in(t / .45f), rest = t > .45f ? (float) (Math.exp(-(t - .45f) * 9) * Math.abs(Math.sin((t - .45f) * 15))) : 0;
        int side = (m.seed & 1) == 0 ? 1 : -1;
        double a = Math.toRadians(side * (88 - rest * 8) * over);
        Model.Bone h = model.get("hip");
        float low = 4.5f, down = (h.y - low) * over - rest * 2;
        move(p, hip, side * 2 * over, -down, 0);
        turn(p, hip, 0, 0, -Math.toDegrees(a));
        turn(p, neck, 12 * over, side * -8 * over, side * 8 * over);
        turn(p, head, -6 * over, 0, side * 6 * over);
        double c = Math.cos(a), n = Math.sin(a);
        for (int f : new int[]{footR, footL, pawR, pawL}) {
            float[] r = limbs.get(f).rest;
            boolean upper = (r[0] > 0 ? 1 : -1) != side;
            // Its feet go round with it, and the lower pair stay on the ground.
            double x = r[0] * (upper ? 1.2 : .9), y = r[1] - h.y, nx = x * c + y * n + side * 2 * over, ny = y * c - x * n + h.y - down;
            s.aim[f * 8] += nx - r[0];
            s.aim[f * 8 + 1] += Math.max(1, ny) - r[1];
            s.aim[f * 8 + 2] += (f == footR || f == footL ? 3 : -3) * over;
            s.aim[f * 8 + 5] -= a;
        }
        if (jaw >= 0) turn(p, jaw, -22 * over, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        if (jaw >= 0 && m.mouth > 0) turn(p, jaw, -24 * m.mouth, 0, 0);
        if (lids >= 0) {
            float b = Ease.sometimes(m.time, m.seed, 3.1f, .16f), shut = b < 0 ? 0 : wave(b / 2);
            if (m.mood == Motion.SLEEP) shut = Math.max(shut, m.moodIn);
            p.set[lids * 9 + 7] = Math.max(.001f, Math.max(Math.max(shut, closed), s.dead));
        }
    }
}
