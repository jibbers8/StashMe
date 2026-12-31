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

    /** Small ones go down quicker than big ones, as anything that falls does. */
    private float quick() {
        return Math.max(.5f, Math.min(1.25f, (float) Math.sqrt(12 / model.get("hip").y)));
    }

    /** At which moment, for somebody of our own size. */
    private static float down(int how) {
        return how == Motion.THROWN ? .55f : how == Motion.FOLDED ? .78f : how == Motion.SPUN ? .64f : how == Motion.CUT_DOWN ? .56f : how == Motion.TRIPPED ? .3f : .95f;
    }

    @Override
    public float lands(int how) {
        return down(how) / quick();
    }

    private static float bump(float t, float a, float b, float c) {
        return Ease.over(t, a, b) * (1 - Ease.over(t, b, c));
    }

    /**
     * Six ways to go, by what killed it. In all of them the part that was struck leads, and the head and the hands come after; then nobody is
     * holding it up any more. Where the body goes over the ground is for whoever draws it; here it is only how it goes down.
     */
    protected void fall(Pose p, Motion m, State s, float time) {
        float t = time * quick(), land = down(m.fell), since = t - land;
        float tall = model.get("hip").y, up = limbs.get(footR).upper, low = limbs.get(footR).lower, leg = up + low, side = (m.seed & 1) == 0 ? 1 : -1;
        float[] a = held(handR), b = held(handL);
        float out = Math.max(3, Math.abs(model.get("armR").x)), high = model.get("armR").y, arm = limbs.get(handR).upper + limbs.get(handR).lower;
        s.bounce = since < 0 ? 0 : (float) (Math.exp(-since * 9) * Math.abs(Math.sin(since * 15)));
        for (int i = 0; i < 2; i++) s.slack[i == 0 ? handR : handL] = 1;
        switch (m.fell) {
            case Motion.THROWN: {
                // Its middle goes and the rest is left behind, reaching for where it was.
                float hit = Ease.soft(t / .06f), go = Ease.out(t / .42f), d = -m.fellTo, whip = Ease.over(t, .12f, .4f);
                s.flat = Ease.soft((since + .03f) / .08f);
                turn(p, hip, d * (86 * go + 12 * Ease.clamp(t / land)) * (d < 0 ? .93f : .95f), side * 16 * go * (1 - s.flat), side * 12 * go * (1 - s.flat));
                turn(p, chest, d * (-40 * hit + 34 * whip), side * -8 * hit, 0);
                turn(p, head, d * (-36 * hit + 60 * whip * (1 - s.flat * .8f)), side * 10 * whip, 0);
                move(p, hip, 0, -(tall - 3) * s.flat, d * 2.5f * hit);
                reach(s, handR, out + 2 + 3 * whip, high + 1 + 3 * whip, -d * arm * .8f * (1 - whip * .5f), hit, 0, d > 0 ? 10 : -120, 40);
                reach(s, handL, -out - 1 - 4 * whip, high - 2 + 4 * whip, -d * arm * .7f * (1 - whip * .7f), hit, 0, d > 0 ? 10 : -120, -40);
                float kick = d * .62f * (1 - .7f * whip);
                slack(s, footR, hit, 1.5, -leg * (.78 + .14 * whip), -leg * kick, 20 * d);
                slack(s, footL, hit, -2, -leg * (.62 + .3 * whip), -leg * (kick + .14 * (1 - whip)), 30 * d);
                break;
            }
            case Motion.FOLDED: {
                // Shut like a knife over whatever went in, both hands on it; a step back; then the knees, and over on one side.
                float hit = Ease.soft(t / .07f), knees = Ease.over(t, .3f, .52f), over = Ease.in((t - .46f) / .32f), back = Ease.over(t, .1f, .24f);
                s.flat = Ease.soft((since + .1f) / .1f);
                float held = hit * (1 - over * .35f);
                turn(p, hip, -16 * hit * (1 - over) - 6 * over, side * 14 * over, -side * 86 * over);
                turn(p, chest, -44 * held + 5 * bump(t, .1f, .2f, .34f), side * 8 * hit, side * 5 * over);
                turn(p, head, -34 * Ease.over(t, .05f, .16f) + 12 * bump(t, .22f, .34f, .5f) + 14 * over, 0, -side * 14 * over);
                move(p, hip, side * tall * .5f * over, -1.5f * hit - (tall - up * .62f - 2) * knees * (1 - over) - (tall - 3) * over, 4 * hit);
                reach(s, handR, 1.4f, 1.6f, -belly() - 2.2f, hit, 62, 0, 0);
                reach(s, handL, -1.2f, 3, -belly() - 2.6f, hit * (1 - over * .5f), -62, 0, 0);
                s.slack[handR] = s.slack[handL] = over;
                // It gives ground, one foot and then the other.
                foot(s, footR, 1.2f * hit, 2.4f * bump(t, .06f, .15f, .24f), 6.5f * back, 10 * knees);
                foot(s, footL, -1 * hit, 0, 1.5f * hit + low * .5f * knees, -34 * knees);
                slack(s, footR, over, .6, -leg * .6, -leg * (side > 0 ? .62 : .4), 25);
                slack(s, footL, over, -.6, -leg * .6, -leg * (side > 0 ? .36 : .62), 25);
                break;
            }
            case Motion.SPUN: {
                // Right round, arms out, on one heel; and down on its face while it is still going.
                float way = m.struckYaw < 0 ? -1 : 1, hit = Ease.soft(t / .05f), go = Ease.out(Ease.clamp(t / .66f)), fling = bump(t, 0, .14f, .56f), over = Ease.in((t - .3f) / .34f);
                s.flat = Ease.soft((since + .06f) / .1f);
                turn(p, hip, -87 * over, -way * 430 * go, way * 12 * fling);
                turn(p, chest, -8 * hit * (1 - over) + 4 * over, -way * 38 * bump(t, 0, .07f, .4f), way * 8 * fling);
                turn(p, head, -10 * fling + 8 * over, way * 50 * bump(t, 0, .08f, .3f) + way * 42 * over, 0);
                move(p, hip, 0, -1.2f * fling - (tall - 3) * over, -tall * .5f * over);
                reach(s, handR, out + arm * .66f * fling + 2.5f * over, a[1] + (high - 1 - a[1]) * fling + (high + arm * .5f - a[1]) * over, a[2] * (1 - fling) + 2 * fling - over, hit, -60 * fling, -20, 40);
                reach(s, handL, -out - arm * .6f * fling - 1.5f * over, b[1] + (high - 3 - b[1]) * fling, b[2] * (1 - fling) + 2 * fling, hit, 60 * fling, -20, -40);
                slack(s, footR, hit, 1 + 2 * over, -leg * (.985 - .3 * fling * (way > 0 ? 1 : 0)), way > 0 ? leg * .5 * fling : 0, -10 - 50 * over);
                slack(s, footL, hit, -1 - 1.2 * over, -leg * (.985 - .3 * fling * (way < 0 ? 1 : 0)) + leg * .12 * over, way < 0 ? leg * .5 * fling : 0, -10 - 50 * over);
                break;
            }
            case Motion.CUT_DOWN: {
                // Bent back over the blow, a stride to catch itself that does not, and full length with a hand out in front.
                float hit = Ease.soft(t / .06f), stride = Ease.over(t, .03f, .2f), over = Ease.in((t - .16f) / .4f);
                s.flat = Ease.soft((since + .06f) / .1f);
                turn(p, hip, 6 * hit * (1 - over) - 87 * over, side * -9 * over, side * 5 * over);
                turn(p, chest, 34 * hit * (1 - over) + 5 * over, side * 14 * hit * (1 - over), 0);
                turn(p, head, 36 * hit * (1 - Ease.over(t, .2f, .5f)) + 10 * over, side * 34 * over, 0);
                move(p, hip, 0, -1.8f * stride - (tall - 3) * over, -3.5f * hit - tall * .55f * over);
                float fling = hit * (1 - over);
                reach(s, handR, out + arm * .5f * fling + 1.5f * over, high * fling + (high + arm * (side > 0 ? .85f : .1f)) * over, 5 * fling - over, hit, -30, 40 - 40 * over, 30);
                reach(s, handL, -out - arm * .6f * fling - 1.5f * over, (high + 3) * fling + (high + arm * (side > 0 ? -.35f : .8f)) * over, 5 * fling - over, hit, 30, 40 - 40 * over, -30);
                int first = side > 0 ? footR : footL;
                foot(s, first, 0, 2.5f * bump(t, .02f, .1f, .2f), -leg * .5f * stride, 0);
                slack(s, footR, Ease.over(t, .22f, .46f), 1.4, -leg * .97, 1, -62);
                slack(s, footL, Ease.over(t, .22f, .46f), -1.8, -leg * .92, 1, -62);
                break;
            }
            case Motion.TRIPPED: {
                // It was running, and all of it but its legs still is.
                float over = Ease.in(t / land), heels = bump(t, .1f, .36f, .8f), hit = Ease.soft(t / .06f);
                s.flat = Ease.soft((since + .04f) / .08f);
                turn(p, hip, -88 * over, side * 14 * Ease.over(t, .4f, .9f), side * 7 * bump(t, .3f, .5f, .9f));
                turn(p, chest, 22 * bump(t, .2f, .36f, .8f) + 4 * over, side * 7 * over, 0);
                turn(p, head, 30 * bump(t, 0, .2f, .5f) + 6 * over, -side * 38 * Ease.over(t, .3f, .7f), 0);
                move(p, hip, 0, -(tall - 3) * over, -tall * .4f * over);
                reach(s, handR, out + 1.5f, high + arm * (.75f - .3f * Ease.over(t, .3f, .8f)), -3 * (1 - over), hit, 0, 60, 20);
                reach(s, handL, -out - 2, high + arm * (.6f - .7f * Ease.over(t, .3f, .8f)), -3 * (1 - over), hit, 0, 60, -20);
                slack(s, footR, Ease.soft(t / .14f), 1.4, -leg * (.97 - .4 * heels), leg * .66 * heels, -40);
                slack(s, footL, Ease.soft(t / .14f), -1.8, -leg * (.95 - .22 * heels), leg * .45 * heels, -40);
                break;
            }
            default: {
                // The strings are cut. Down on its knees; a moment there, when one might think it will stay up; and then forwards.
                float knees = Ease.in(t / .25f), jar = t < .25f ? 0 : (float) (Math.exp(-(t - .25f) * 10) * Math.cos((t - .25f) * 17)), lift = bump(t, .3f, .55f, .72f), over = Ease.in((t - .6f) / .35f);
                s.flat = Ease.soft((since + .06f) / .1f);
                double lean = Math.toRadians(88 * over);
                turn(p, hip, -4 * knees * (1 - over) - 88 * over, side * 5 * over, side * (4 * lift + 4 * over));
                turn(p, chest, (-20 * knees - 14 * jar) * (1 - over) + 24 * lift + 4 * over, side * 6 * lift, side * -5 * lift);
                turn(p, head, (-26 * knees - 22 * jar) * (1 - over) + 34 * lift + 9 * over, side * 44 * Ease.over(t, .7f, .94f), side * 8 * lift);
                // Over its knees, which stay where they are.
                move(p, hip, 0, -(tall - up - 1.8f) * knees - (up - 1) * (1 - (float) Math.cos(lean)) * .95f, -1.5f * knees - up * (float) Math.sin(lean));
                reach(s, handR, out + .8f + 1.6f * over, high - arm * (.97f - .3f * over), 1.2f - 3 * lift, knees, 0, -50, 30 * over);
                reach(s, handL, -out - .8f - 2.4f * over, high - arm * (.97f - .5f * over), 1.2f - 2 * lift, knees, 0, -50, -30 * over);
                foot(s, footR, .5f, 0, (low * .93f - 1.5f) * knees, -76 * knees);
                foot(s, footL, -.8f, 0, (low * .88f - 1.5f) * knees, -76 * knees);
                slack(s, footR, over, 1.3, -leg * .97, 1.2, -66);
                slack(s, footL, over, -2, -leg * .95, 1.2, -66);
            }
        }
        if (jaw >= 0) turn(p, jaw, -20 * Ease.soft(t / .1f), 0, 0);
    }

    /** How far out in front of its spine it is, by its chest. */
    private float belly() {
        float[] c = model.bounds(chest);
        return c == null ? 2 : Math.min(7, -c[2]);
    }

    /** {@link #aim} for the dead, who are too many to make a list of numbers each time. */
    private static void reach(State s, int hand, float x, float y, float z, float much, double yaw, double pitch, double roll) {
        int a = hand * 8;
        s.aim[a] = Ease.mix(s.aim[a], x, much);
        s.aim[a + 1] = Ease.mix(s.aim[a + 1], y, much);
        s.aim[a + 2] = Ease.mix(s.aim[a + 2], z, much);
        s.aim[a + 3] = Ease.mix(s.aim[a + 3], (float) Math.toRadians(yaw), much);
        s.aim[a + 4] = Ease.mix(s.aim[a + 4], (float) Math.toRadians(pitch), much);
        s.aim[a + 5] = Ease.mix(s.aim[a + 5], (float) Math.toRadians(roll), much);
        s.aim[a + 6] *= 1 - much;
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
