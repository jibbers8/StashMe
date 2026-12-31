package com.hoard.engine.cast;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * Anything that goes on two legs. Its bones are hip, chest, head and, in pairs, arm, fore, hand and leg, shin, foot; jaw, lids and brows
 * if it has them. How it carries itself is in the numbers below, so that no two kinds walk alike.
 */
public abstract class Biped extends Body {
    protected int chest, head, jaw = -1, lids = -1, browR = -1, browL = -1;
    protected int footR, footL, handR, handL;
    /** Degrees it leans forward: at rest, ready, running. And pixels it bends its knees. */
    protected float hunch = 0, readyHunch = 8, runHunch = 18, knees = .4f, readyKnees = 1.5f, runKnees = 1.5f;
    /** Pixels up and down and from side to side at each step; degrees its hips and shoulders twist; pixels its hands swing. */
    protected float bob = .7f, runBob = 1.6f, sway = .6f, twist = 7, runTwist = 14, swing = 3, runSwing = 5;
    /** Which way it stands when it is ready: degrees its chest is turned. Greater than 0 puts its right shoulder forward. */
    protected float readyTurn = 0;
    /** How restless it is: 1 is a person, 3 a goblin, .2 the dead. */
    protected float restless = 1, breath = 1;

    protected Biped(String name) {
        super(name);
    }

    protected Biped(String name, float grain) {
        super(name, grain);
    }

    @Override
    protected void ready() {
        super.ready();
        chest = model.get("chest").index;
        head = model.get("head").index;
        jaw = find("jaw");
        lids = find("lids");
        browR = find("browR");
        browL = find("browL");
    }

    private int shaft = -1, grip;
    private float gripX, gripY, gripZ, always;

    /** Its left hand holds this place on something in its right. much: how firmly when no act says otherwise (the dial "grip" adds to it). */
    protected void twoHands(String bone, double x, double y, double z, double much) {
        shaft = model.get(bone).index;
        gripX = (float) x;
        gripY = (float) y;
        gripZ = (float) z;
        always = (float) much;
        grip = dial("grip");
    }

    protected final int find(String bone) {
        return model.has(bone) ? model.get(bone).index : -1;
    }

    /** Both legs. toe and heel: pixels the foot goes in front of and behind the ankle. */
    protected void legs(double toe, double heel) {
        leg("legR", "shinR", "footR", toe, heel, 0, 0);
        leg("legL", "shinL", "footL", toe, heel, .5, .5);
        footR = limb("footR");
        footL = limb("footL");
    }

    protected void arms(float[] hangR, float[] readyR, float[] runR, float[] hangL, float[] readyL, float[] runL) {
        arm("armR", "foreR", "handR", hangR, readyR, runR);
        arm("armL", "foreL", "handL", hangL, readyL, runL);
        handR = limb("handR");
        handL = limb("handL");
    }

    /** The same for both hands, mirrored. */
    protected void arms(float[] hang, float[] ready, float[] run) {
        arms(hang, ready, run, mirror(hang), mirror(ready), run == null ? null : mirror(run));
    }

    protected static float[] mirror(float[] h) {
        return new float[]{-h[0], h[1], h[2], -h[3], h[4], -h[5], -h[6]};
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        float t = m.time, still = 1 - s.going, calm = still * (1 - s.rooted) * (1 - s.dead), free = 1 - s.rooted;
        // Breath, quicker once it is roused.
        float air = wave(t * (.26 + .22 * (m.alert > .5f ? 1 : 0)) + m.seed * .137) * breath * (1 - s.dead) * (m.mood == Motion.DEAD_STILL ? 1 - m.moodIn : 1);
        turn(p, chest, air * 1.1 + 0, 0, 0);
        move(p, chest, 0, air * .16, 0);
        turn(p, head, -air * .8, 0, 0);
        for (int i = 0; i < 2; i++) s.aim[(i == 0 ? handR : handL) * 8 + 1] += air * .25f;

        // Weight from one foot to the other, and never quite still.
        float shift = Ease.drift(t * .45f * (.6f + .4f * restless), m.seed) * calm * (1 - s.ready * .5f);
        move(p, hip, shift * 1.1, -Math.abs(shift) * .25, 0);
        turn(p, hip, 0, shift * 3, -shift * 2.2);
        turn(p, chest, 0, shift * 2, shift * 3);
        if (s.ready > .3f && restless > 1) move(p, hip, 0, -Math.abs(wave(t * 1.9 + m.seed * .3)) * .5 * calm * (restless - 1) * .5, 0);

        // Looking about, unless there is something to look at.
        float about = (1 - Math.max(m.alert, s.ready)) * (1 - s.dead) * (1 - m.broken) * Math.min(1, restless);
        float yaw = Ease.glance(t, m.seed, 2.6f / Math.max(.5f, restless)) * 34 * about, pitch = Ease.glance(t, m.seed + 5, 3.4f) * 9 * about;
        yaw += Math.max(-75, Math.min(75, -m.lookYaw)) * (1 - s.dead);
        pitch += Math.max(-50, Math.min(50, -m.lookPitch)) * (1 - s.dead);
        turn(p, head, pitch * .8, yaw * .75, -yaw * .05);
        turn(p, chest, pitch * .1, yaw * .2 * free, 0);

        // How it goes.
        float r = s.running, w = s.going * free, f = s.cycle, down = Ease.mix(walkDown, runDown, r), mid = down / 2;
        float back = m.forward < -.1f ? -.4f : 1;
        float lean = Ease.mix(Ease.mix(hunch, readyHunch, s.ready), runHunch, r * free) + w * (1 - r) * 3 * back;
        float bend = Ease.mix(Ease.mix(knees, readyKnees, s.ready), runKnees, r * free);
        turn(p, hip, -lean * .3, 0, -m.left * 1.2 * w);
        turn(p, chest, -lean * .7, readyTurn * s.ready * (1 - r * free), 0);
        turn(p, head, lean * .8, -readyTurn * .8 * s.ready * (1 - r * free), 0);
        float up = wave(2 * (f - mid) + .25);
        move(p, hip, wave(f - mid + .25) * sway * w, -bend + up * Ease.mix(bob, -runBob, r) * w, 0);
        float tw = wave(f + .25) * Ease.mix(twist, runTwist, r) * w * back;
        turn(p, hip, 0, tw, wave(f - mid + .25) * -2.5 * w);
        turn(p, chest, up * -1.5 * w * r, -tw * 1.7, wave(f - mid + .25) * 3 * w);
        turn(p, head, up * 1.5 * w, tw * .75, wave(f - mid + .25) * -1.2 * w);
        // Leaning into a turn.
        turn(p, hip, 0, 0, Math.max(-12, Math.min(12, m.turning * .04)) * -r * free);
        float reach = Ease.mix(swing, runSwing, r) * w * (1 - s.ready * .65f * (1 - r));
        float sr = wave(f + .25) * reach;
        swing(s, handR, sr);
        swing(s, handL, -sr);
        if (!m.grounded && !m.swimming) {
            // In the air: knees up a little, arms out.
            for (int i = 0; i < 2; i++) {
                s.aim[(i == 0 ? footR : footL) * 8 + 1] += i == 0 ? 3 : 1.5;
                s.aim[(i == 0 ? footR : footL) * 8 + 2] += i == 0 ? -2 : 3;
            }
        }
        mood(p, m, s);
    }

    private void swing(State s, int hand, float by) {
        int a = hand * 8;
        s.aim[a + 2] += by;
        s.aim[a + 1] += by * by * .045f + (by < 0 ? -by * .12f : 0);
        s.aim[a + 4] += Math.toRadians(-by * 3);
    }

    /** What it does with itself when nobody is troubling it. A kind may add to it. */
    protected void mood(Pose p, Motion m, State s) {
        float k = Ease.soft(m.moodIn) * (1 - s.dead);
        if (k <= 0 || m.mood == Motion.STAND || m.mood == Motion.DEAD_STILL) return;
        float t = m.time + m.seed * .37f, tall = model.get("legR").y + model.get("hip").y, leg = limbs.get(footR).upper + limbs.get(footR).lower;
        switch (m.mood) {
            case Motion.SIT:
            case Motion.EAT: {
                float sink = tall - 2.2f;
                move(p, hip, 0, -sink * k, 2 * k);
                turn(p, hip, -6 * k, 0, 0);
                turn(p, chest, -10 * k, 0, 0);
                turn(p, head, 10 * k, 0, 0);
                foot(s, footR, 1.5f * k, 0, -leg * .72f * k, 8 * k);
                foot(s, footL, -2.5f * k, 0, -leg * .5f * k, 0);
                if (m.mood == Motion.EAT) {
                    // To the mouth, tear, chew, and look round in case somebody wants some.
                    float c = t * .45f % 1, up = Ease.over(c, .08f, .24f) * (1 - Ease.over(c, .4f, .55f)) * k, chew = c > .4f ? wave(t * 2.4) * k : 0;
                    aim(s, handR, chestMouth(), up, -30, 55, 0);
                    turn(p, head, -14 * up + chew * 2, Ease.over(c, .25f, .32f) * (1 - Ease.over(c, .36f, .44f)) * 16 * k, 0);
                    if (jaw >= 0) turn(p, jaw, -14 * up - 6 * Math.max(0, chew), 0, 0);
                }
                break;
            }
            case Motion.SLEEP: {
                // On its back, one knee up, snoring.
                float snore = wave(t * .22);
                move(p, hip, 0, -(tall - 2.4f) * k, 0);
                turn(p, hip, 82 * k, 0, 0);
                turn(p, chest, (6 + snore * 2.5) * k, 0, 0);
                turn(p, head, 4 * k, 28 * k, 0);
                foot(s, footR, 1 * k, 0, -leg * .95f * k, 50 * k);
                foot(s, footL, -.5f * k, 0, -leg * .55f * k, 0);
                if (jaw >= 0) turn(p, jaw, -(12 + 10 * snore) * k, 0, 0);
                break;
            }
            case Motion.TALK: {
                float say = Ease.drift(t * 1.6f, m.seed), beat = Math.max(0, say);
                turn(p, head, wave(t * .9) * 4 * k, say * 8 * k, wave(t * .37) * 5 * k);
                turn(p, chest, 0, say * 5 * k, 0);
                float[] h = ready(handR), l = ready(handL);
                aim(s, handR, new float[]{h[0], h[1] - 1 + beat * 3, h[2] - beat * 2}, beat * k * .8f, 10 * say, 20, 0);
                aim(s, handL, new float[]{l[0], l[1] - 1 - say, l[2]}, Math.max(0, -say) * k * .8f, -10 * say, 20, 0);
                if (jaw >= 0) turn(p, jaw, -Math.max(0, wave(t * 3.1) * .5 + say) * 16 * k, 0, 0);
                break;
            }
            case Motion.DANCE: {
                float b = t * 1.9f, hop = Math.abs(wave(b / 2)), side = wave(b / 4);
                move(p, hip, side * 2 * k, (hop * 3 - 1.5) * k, 0);
                turn(p, hip, 0, side * 22 * k, side * -8 * k);
                turn(p, chest, wave(b) * 6 * k, side * 14 * k, side * 14 * k);
                turn(p, head, wave(b) * -14 * k, 0, side * -16 * k);
                boolean right = Math.floor(b) % 2 == 0;
                foot(s, right ? footR : footL, 0, hop * 6 * k, -3 * hop * k, -20 * hop * k);
                float[] h = ready(handR), l = ready(handL);
                aim(s, handR, new float[]{h[0] + 2, h[1] + 7 + 4 * side, h[2]}, k, 0, 80, 0);
                aim(s, handL, new float[]{l[0] - 2, l[1] + 7 - 4 * side, l[2]}, k, 0, 80, 0);
                break;
            }
            case Motion.COWER: {
                float shake = wave(t * 9) * .5f + wave(t * 13.7) * .3f;
                move(p, hip, shake * .4 * k, -tall * .42 * k, 1 * k);
                turn(p, hip, -14 * k, 0, 0);
                turn(p, chest, -30 * k, shake * 2 * k, 0);
                turn(p, head, 4 * k, wave(t * .5) * 14 * k, shake * 3 * k);
                float[] c = model.get("head").parent.index == chest ? new float[]{3.2f, model.get("head").y + 4, -4.5f} : ready(handR);
                aim(s, handR, c, k, 40, 70, 0);
                aim(s, handL, new float[]{-c[0], c[1] + 1, c[2] - .5f}, k, -40, 70, 0);
                break;
            }
            default:
        }
    }

    /** Roughly where the mouth is, in the chest's space. */
    protected float[] chestMouth() {
        Model.Bone h = model.get("head");
        return new float[]{1, h.y + 1, h.z - 6};
    }

    protected static void foot(State s, int foot, float x, float y, float z, float pitch) {
        int a = foot * 8;
        s.aim[a] += x;
        s.aim[a + 1] += y;
        s.aim[a + 2] += z;
        s.aim[a + 4] += Math.toRadians(pitch);
    }

    /** Takes a hand so much of the way to a place in the chest's space, held so. */
    protected static void aim(State s, int hand, float[] at, float much, double yaw, double pitch, double roll) {
        if (much <= 0) return;
        int a = hand * 8;
        for (int i = 0; i < 3; i++) s.aim[a + i] = Ease.mix(s.aim[a + i], at[i], much);
        s.aim[a + 3] = Ease.mix(s.aim[a + 3], (float) Math.toRadians(yaw), much);
        s.aim[a + 4] = Ease.mix(s.aim[a + 4], (float) Math.toRadians(pitch), much);
        s.aim[a + 5] = Ease.mix(s.aim[a + 5], (float) Math.toRadians(roll), much);
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
        if (m.struck > 0) {
            // The body goes with the blow at once; the head is left behind, then whips after it.
            float k = m.struck, hit = k * k * (3 - 2 * k), whip = (float) (Math.sin((1 - k) * 7) * k * 1.4 - hit * .55), a = (float) Math.toRadians(m.struckYaw);
            float right = (float) Math.sin(a), on = (float) Math.cos(a);
            turn(p, hip, -on * 7 * hit, 0, -right * 7 * hit);
            turn(p, chest, -on * 17 * hit, right * 9 * hit, -right * 15 * hit);
            turn(p, head, -on * 26 * whip, 0, -right * 24 * whip);
            move(p, hip, right * 2.2 * hit, -1.3 * hit, -on * 2.6 * hit);
            for (int i = 0; i < 2; i++) {
                int h = (i == 0 ? handR : handL) * 8;
                s.aim[h] += (i == 0 ? 2 : -2) * hit - right * 2 * hit;
                s.aim[h + 1] += 2.2f * hit;
                s.aim[h + 2] += on * 2.5f * hit;
            }
            if (jaw >= 0) turn(p, jaw, -18 * hit, 0, 0);
        }
        if (m.broken > 0) broken(p, m, s, m.broken);
        if (m.dead >= 0) fall(p, m, s, m.dead);
    }

    /** On its feet and no more than that: swaying in circles, arms hanging, open. */
    protected void broken(Pose p, Motion m, State s, float k) {
        float t = m.time * .75f + m.seed * .1f, x = wave(t), z = wave(t + .25);
        move(p, hip, x * 2.4 * k, (-2.6 + wave(t * 2) * .5) * k, (1 + z * 1.4) * k);
        turn(p, hip, z * 5 * k, x * 7 * k, -x * 6 * k);
        turn(p, chest, (-15 + z * 9) * k, x * 8 * k, -x * 9 * k);
        turn(p, head, (-13 + wave(t - .12) * 13) * k, 0, wave(t + .1) * 17 * k);
        foot(s, footR, 1.4f * k, 0, -1.5f * k, 0);
        foot(s, footL, -1.4f * k, 0, 2 * k, 0);
        float[] a = held(handR), b = held(handL);
        aim(s, handR, new float[]{a[0] + 1 + x, a[1] - .5f, a[2] - 2 + z}, k * .9f, -10, -38 + 8 * z, 0);
        aim(s, handL, new float[]{b[0] - 1 + x, b[1] - .5f, b[2] - 2 + z}, k * .9f, 10, -38 + 8 * z, 0);
        if (jaw >= 0) turn(p, jaw, -16 * k, 0, 0);
    }

    /** Knees go, then over on its back; it lies where it falls. */
    protected void fall(Pose p, Motion m, State s, float t) {
        float buckle = Ease.soft(t / .22f), over = Ease.in((t - .1f) / .42f), rest = t > .52f ? (float) (Math.exp(-(t - .52f) * 9) * Math.abs(Math.sin((t - .52f) * 16))) : 0;
        float tall = model.get("hip").y, leg = limbs.get(footR).upper + limbs.get(footR).lower, side = (m.seed & 1) == 0 ? 1 : -1;
        move(p, hip, side * 2 * over, -(tall - 3) * Math.max(buckle * .45f, over) + rest * 2, leg * .45f * over);
        turn(p, hip, (80 - rest * 7) * over - 8 * buckle * (1 - over), side * 14 * over, side * 6 * over);
        turn(p, chest, -14 * buckle * (1 - over) + 5 * over, 0, 0);
        turn(p, head, 16 * over - 20 * buckle * (1 - over), side * 24 * over, 0);
        foot(s, footR, 1.6f * over, rest * 1.5f, -leg * .5f * over, 58 * over);
        foot(s, footL, -1.8f * over, 0, -leg * .22f * over, 24 * over);
        float[] a = held(handR), b = held(handL);
        aim(s, handR, new float[]{a[0] + leg * .55f, a[1] + leg * .55f, 2.6f}, over, -70, 0, 90);
        aim(s, handL, new float[]{b[0] - leg * .45f, b[1] + leg * .15f, 2.6f}, over, 40, 0, -90);
        if (jaw >= 0) turn(p, jaw, -20 * over, 0, 0);
    }

    /** Where this hand hangs. */
    protected final float[] held(int hand) {
        return hanging(hand);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        if (shaft >= 0) hold(p, s, handL, shaft, gripX, gripY, gripZ, Ease.clamp(always * Ease.mix(.0f, 1, s.ready) + s.dial(grip)) * (1 - s.dead) * (1 - m.broken));
        if (jaw >= 0 && m.mouth > 0) turn(p, jaw, -26 * m.mouth, 0, 0);
        if (lids >= 0) {
            float b = Ease.sometimes(m.time, m.seed, 3.4f, .16f), shut = b < 0 ? 0 : wave(b / 2);
            if (m.mood == Motion.SLEEP) shut = Math.max(shut, m.moodIn);
            shut = Math.max(shut, Math.max(m.broken * .5f, s.dead));
            p.set[lids * 9 + 7] = Math.max(.001f, shut);
        }
        if (browR >= 0) for (int i = 0; i < 2; i++) {
            int b = i == 0 ? browR : browL;
            move(p, b, 0, m.brow * .9, 0);
            turn(p, b, 0, 0, (i == 0 ? -1 : 1) * m.brow * 16);
        }
    }
}
