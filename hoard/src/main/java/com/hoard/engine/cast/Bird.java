package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Two thin legs, two wings that fold, and a head that stays where it is while the rest catches up. In the air whenever it is not grounded. */
abstract class Bird extends Body {
    protected int neck, head, jaw, tail, wingR, wingL, tipR, tipL;
    /** Beats a second in the air, and degrees up and down. */
    protected float beat = 3.2f, sweep = 46;
    /** Degrees its wings are swept back. */
    protected float rake = 8;
    /** Degrees its body is up at rest, and in the air. */
    protected float upright = 0, level = -4;
    protected final int wings = dial("wings"), flap = dial("flap");

    protected Bird(String name) {
        super(name);
    }

    /** A wing: laid back along the body, thin, and longer than it looks. */
    protected void wing(Model.Bone body, double x, double y, double z, int inner, int outer, int deep, Coat near, Coat far) {
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone w = body.side(i, "wing", x, y, z);
            w.box(-.5, -deep + 1, 0, 1, deep, inner, near.bottom(1, far));
            Model.Bone t = w.bone("tip", 0, .4, inner);
            t.box(-.5, -deep + 1.6, -.2, 1, deep - 1, outer - 1, far.torn(1)).box(-.5, -1, outer - 1.4, 1, 1, 2, far);
        }
    }

    protected void bird(double toe, double heel) {
        ready();
        neck = model.get("neck").index;
        head = model.get("head").index;
        jaw = model.get("jaw").index;
        tail = model.get("tail").index;
        wingR = model.get("wingR").index;
        wingL = model.get("wingL").index;
        tipR = model.get("tipR").index;
        tipL = model.get("tipL").index;
        leg("legR", "shinR", "footR", toe, heel, 0, 0).bends(0, 0, 1);
        leg("legL", "shinL", "footL", toe, heel, .5, .5).bends(0, 0, 1);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = Beast.loose(s.rooted, s.pace, walkSpeed);
        float t = m.time, alive = 1 - s.dead, air = m.grounded || m.swimming ? 0 : alive, calm = (1 - s.going) * alive * (1 - air);
        move(p, hip, 0, wave(2 * s.cycle) * .3 * s.going, 0);
        turn(p, hip, Ease.mix(upright, level, air) + 8 * s.running, 0, wave(s.cycle) * 5 * s.going * (1 - air));
        // Held still, then thrown forward, twice for every two steps.
        float f = s.cycle * 2 - (float) Math.floor(s.cycle * 2), back = f < .7f ? f / .7f : 1 - Ease.soft((f - .7f) / .3f);
        move(p, neck, 0, 0, (back - .5) * 1.6 * s.going * (1 - air));
        // Quick, one eye and then the other, never smoothly.
        int n = (int) Math.floor(t * 1.6 + m.seed * .37);
        float a = Ease.noise(n, m.seed), b = Ease.noise(n - 1, m.seed), k = Ease.soft((float) (t * 1.6 + m.seed * .37 - n) * 7), look = Ease.mix(b, a, k);
        turn(p, head, 0, (look - .5) * 100 * calm + Math.max(-90, Math.min(90, -m.lookYaw)) * alive, (look - .5) * 22 * calm);
        if (m.mood == Motion.EAT) {
            // Two or three pecks and then a look round.
            float q = Ease.sometimes(t, m.seed + 2, 1.5f, .9f), d = q < 0 ? 0 : pecks(m, s) * (.55f + .45f * Math.abs(wave(q * 1.5f))) * Ease.soft(Math.min(q, 1 - q) * 6) * m.moodIn * calm;
            turn(p, hip, -34 * d, 0, 0);
            turn(p, neck, -62 * d, 0, 0);
            turn(p, head, 20 * d, 0, 0);
        }
        if (m.mood == Motion.SLEEP && alive > 0) roost(p, s, Ease.soft(m.moodIn));
        turn(p, tail, wave(t * .7 + m.seed) * 3 * alive + air * 6, 0, 0);
    }

    /** 0 to 1: how much it has to do with eating just now, when that is what it is at. */
    protected float pecks(Motion m, State s) {
        return 1;
    }

    /** Asleep: down on its feet, its bill in its back. */
    protected void roost(Pose p, State s, float k) {
        move(p, hip, 0, -model.get("hip").y * .4 * k, 0);
        turn(p, neck, 10 * k, 150 * k, 0);
    }

    /** 0 to 1: how hard its wings are working. Falling, it holds them out; climbing, it works. */
    protected float works(Motion m) {
        return Ease.clamp(1 + m.up * .4f);
    }

    @Override
    protected void finish(Pose p, Motion m, State s) {
        float air = m.grounded || m.swimming ? 0 : 1 - s.dead, open = Math.max(air, s.dial(wings)), t = m.time * beat + m.seed * .1f;
        if (m.broken > 0) open = Math.max(open, m.broken * .7f);
        if (open <= 0) return;
        float work = Math.max(s.dial(flap), air * works(m)), up = wave(t) * sweep * work + 7, bend = wave(t - .2) * sweep * .8f * work - 4;
        for (int i = -1; i <= 1; i += 2) {
            int w = i > 0 ? wingR : wingL, tip = i > 0 ? tipR : tipL;
            // Laid flat with its trailing edge behind, out sideways, and then up and down from there; the tip a little late.
            turn(p, w, (rake - 90) * open, 0, i * (up - 90) * open);
            turn(p, tip, rake * 1.6 * open, -i * bend * open, 0);
        }
        move(p, hip, 0, -wave(t + .1) * 1.2 * work * air, 0);
        if (air > 0) for (int i = 0; i < limbs.size(); i++) {
            // Legs folded away, straight out behind.
            Limb l = limbs.get(i);
            Model.Bone h = model.bones.get(hip), leg = model.bones.get(l.a);
            int at = i * 8;
            s.aim[at] = Ease.mix(s.aim[at], leg.x, air);
            s.aim[at + 1] = Ease.mix(s.aim[at + 1], h.y + leg.y - .4f, air);
            s.aim[at + 2] = Ease.mix(s.aim[at + 2], h.z + leg.z + (l.upper + l.lower) * .92f, air);
            s.aim[at + 4] = Ease.mix(s.aim[at + 4], -1.35f, air);
        }
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
        if (m.struck > 0) {
            turn(p, hip, 0, 0, wave(m.struck * 2) * 24 * m.struck);
            move(p, hip, 0, 2 * m.struck * (1 - m.struck) * 4, 0);
        }
        if (m.dead >= 0) {
            float k = Ease.in(m.dead / .35f);
            turn(p, hip, 0, 0, 90 * k * (m.seed % 2 == 0 ? 1 : -1));
            move(p, hip, 0, -(model.get("hip").y - 2.5) * k, 0);
            turn(p, neck, 30 * k, 0, 0);
            for (int i = 0; i < limbs.size(); i++) {
                s.aim[i * 8] += (m.seed % 2 == 0 ? -1 : 1) * 5 * k;
                s.aim[i * 8 + 1] += 1.5f * k;
            }
        }
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        if (m.mouth > 0) turn(p, jaw, -30 * m.mouth, 0, 0);
    }
}
