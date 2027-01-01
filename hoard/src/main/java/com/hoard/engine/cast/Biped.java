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

    /**
     * The left hand on a shaft, as far down it as the arm goes: nearer the other fist where the place meant for it is out of reach. Where
     * even that is too far, as behind him before a thrust, it lets go and is held in front of him until the shaft comes by again. A hand
     * that closes on the air beside a spear is worse than either.
     */
    final void grasp(Pose p, State s, int shaft, float gx, float gy, float gz, float much) {
        if (much <= 0) return;
        p.settle(shaft);
        Limb l = limbs.get(handL);
        Model.Bone a = model.bones.get(l.a);
        float[] at = com.hoard.engine.M4.point(p.at[l.above], a.x + p.set[l.a * 9 + 3], a.y + p.set[l.a * 9 + 4], a.z + p.set[l.a * 9 + 5], s.point);
        float x = at[0], y = at[1], z = at[2], arm = l.upper + l.lower;
        float[] t = p.at[shaft];
        float down = (float) Math.sqrt(gx * gx + gy * gy + gz * gz), to = 1, miss;
        float dx = t[0] * gx + t[4] * gy + t[8] * gz, dy = t[1] * gx + t[5] * gy + t[9] * gz, dz = t[2] * gx + t[6] * gy + t[10] * gz, ox = t[12] - x, oy = t[13] - y, oz = t[14] - z;
        if (down > 2.5f) {
            // Where the line of it leaves the ball the arm can reach; or else where it passes nearest.
            float aa = dx * dx + dy * dy + dz * dz, b = -(ox * dx + oy * dy + oz * dz) / aa, in = b * b - (ox * ox + oy * oy + oz * oz - arm * arm) / aa;
            to = Math.max(2.5f / down, Math.min(1, in > 0 ? b + (float) Math.sqrt(in) : b));
        }
        ox += dx * to;
        oy += dy * to;
        oz += dz * to;
        miss = (float) Math.sqrt(ox * ox + oy * oy + oz * oz) - arm;
        hold(p, s, handL, shaft, gx * to, gy * to, gz * to, much * (1 - Ease.soft((miss - .6f) / 2)));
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
            case Motion.FLAT: {
                // On its face with its hands on its head. Every so often it looks whether it is still there.
                float shake = wave(t * 9) * .4f + wave(t * 13.7) * .25f, peep = Ease.sometimes(t, m.seed, 3.1f, 1.1f), up = peep < 0 ? 0 : Ease.over(peep, 0, .3f) * (1 - Ease.over(peep, .8f, .95f));
                move(p, hip, shake * .2 * k, -(tall - 2.4f) * k, 0);
                turn(p, hip, -88 * k, 0, 0);
                turn(p, chest, (hunch * .6f + 5 + 6 * up) * k, 0, shake * k);
                turn(p, head, (24 * up - 6) * k, 30 * up * k * (m.seed % 2 == 0 ? 1 : -1), 0);
                foot(s, footR, 1.5f * k, 2.2f * k, leg * .96f * k, -78 * k);
                foot(s, footL, -.5f * k, 2.2f * k, leg * .9f * k, -78 * k);
                overHead(s, k, up);
                break;
            }
            case Motion.SING: {
                // Long notes, with a hand on its heart. All of them together, but for the one who is always a little early and the one who is late.
                float bar = m.time * .5f + LATE[m.seed & 3], note = bar - (float) Math.floor(bar), open = Ease.over(note, .04f, .14f) * (1 - Ease.over(note, .74f, .9f)), side = wave(m.time * .25);
                turn(p, hip, 0, 0, side * 4 * k);
                turn(p, chest, (5 + open * 5) * k, 0, side * 5 * k);
                move(p, chest, 0, open * .5 * k, 0);
                turn(p, head, (4 + open * 12 + wave(m.time * 5.5) * 1.5 * open) * k, 0, side * 7 * k);
                if (jaw >= 0) turn(p, jaw, -(6 + 26 * open) * k, 0, 0);
                aim(s, handR, spot(s, -.2f, -3, -1), k, 70, 30, 0);
                aim(s, handL, spot(s, -1.5f, 1 + open * 2, -4), open * k * (m.seed % 3 == 0 ? 1 : .25f), -20, 40, 0);
                break;
            }
            case Motion.LEAD: {
                // One down, two across, three out, four up; and what it does with its other hand is between it and the tenors.
                float beat = m.time * 2, n = beat - (float) Math.floor(beat), go = Ease.soft(Math.min(1, n * 2.4f));
                int i = (int) Math.floor(beat) & 3;
                float x = Ease.mix(BEATS[i][0], BEATS[i + 1 & 3][0], go), y = Ease.mix(BEATS[i][1], BEATS[i + 1 & 3][1], go) - 1.4f * (float) Math.sin(go * Math.PI);
                aim(s, handR, spot(s, x, y, -5.5f), k, -x * 4, 30 + y * 4, 0);
                float swell = wave(m.time * .25);
                aim(s, handL, spot(s, -2 - swell, 1.5f + swell * 3, -5), k, -30, 60, 70);
                move(p, hip, 0, (go * (1 - go) * 4 - .7) * k, 0);
                turn(p, hip, 0, wave(m.time * .125) * 24 * k, 0);
                turn(p, chest, (4 + y * .8) * k, x * -2 * k, 0);
                turn(p, head, (8 - go * (1 - go) * 40) * k, wave(m.time * .125) * 20 * k, wave(m.time * .5) * 8 * k);
                if (jaw >= 0) turn(p, jaw, -Math.max(0, wave(m.time * 1)) * 10 * k, 0, 0);
                break;
            }
            case Motion.HAUL: {
                // The rope comes to it from its left. It leans away, and its heels are in.
                float tug = Math.max(0, wave(t * .8)), slip = Math.max(0, wave(t * .8 + .4));
                move(p, hip, (2 + tug * 1.5) * k, -(tall * .24f + tug) * k, 1 * k);
                turn(p, hip, 6 * k, -24 * k, -(10 + tug * 6) * k);
                turn(p, chest, 6 * k, 30 * k, -(6 + tug * 6) * k);
                turn(p, head, 0, 34 * k, (10 + tug * 8) * k);
                foot(s, footR, 2 * k, 0, 1 * k, 0);
                foot(s, footL, (-3.4f + slip * .8f) * k, 0, -2 * k, 14 * k);
                aim(s, handR, spot(s, -2.6f, -4, -3.4f), k, 80, 0, 0);
                aim(s, handL, spot(s, -6.4f, -3.6f, -3), k, 80, 0, 0);
                if (jaw >= 0) turn(p, jaw, -10 * tug * k, 0, 0);
                break;
            }
            case Motion.CARRY:
                // On its right shoulder, with a hand under it, and its head out of the way.
                aim(s, handR, spot(s, 3.4f, 1.6f, -2.4f), k, 0, 78, 0);
                turn(p, chest, 2 * k, 0, 3 * k);
                turn(p, head, 0, 6 * k, 9 * k);
                break;
            case Motion.TABLE: {
                // Eight pixels up, back straight, elbows in. It cuts, it lifts, it dabs its mouth; now and then it raises its glass to the others.
                float c = t * .16f % 1, cut = Ease.over(c, .04f, .1f) * (1 - Ease.over(c, .26f, .32f)), up = Ease.over(c, .32f, .4f) * (1 - Ease.over(c, .46f, .54f)), dab = Ease.over(c, .56f, .61f) * (1 - Ease.over(c, .68f, .74f)), toast = Ease.over(c, .78f, .84f) * (1 - Ease.over(c, .93f, 1));
                move(p, hip, 0, -(tall - 9.6f) * k, 1.5 * k);
                turn(p, chest, (hunch * .5f - 3 * cut) * k, 0, 0);
                // Whoever is shorter than the chair was meant for lets its feet swing.
                float off = Math.max(0, 8.6f - leg * .5f);
                foot(s, footR, .4f * k, (off + .3f) * k, (-leg * .5f - 1 + wave(t * .7) * .8f) * k, 0);
                foot(s, footL, -.4f * k, off * k, (-leg * .5f - 1 - wave(t * .7) * .8f) * k, 0);
                float saw = wave(t * 1.6) * cut;
                aim(s, handR, spot(s, -1.4f, -5, -7 + saw * 1.4f), k * (1 - up) * (1 - toast), 14, -20, 0);
                aim(s, handL, spot(s, -1.4f, -5, -6.6f), k * (1 - dab), -14, -20, 0);
                float[] mouth = chestMouth();
                aim(s, handR, mouth, up * k, 40, 50, 0);
                aim(s, handR, spot(s, 1, 2.6f, -8), toast * k, 0, 40, 0);
                aim(s, handL, new float[]{-1.6f, mouth[1], mouth[2] + .6f}, dab * k, -70, 50, 0);
                turn(p, head, (-12 * cut - 6 * up + 6 * toast) * k, (toast * wave(t * .5) * 40 + dab * 8) * k, 0);
                if (jaw >= 0) turn(p, jaw, (-12 * up - 5 * Math.max(0, wave(t * 2.2)) * Ease.over(c, .5f, .52f) * (1 - Ease.over(c, .54f, .56f)) - 8 * toast) * k, 0, 0);
                break;
            }
            case Motion.CHAIR: {
                // One hand over the other on the edge of the table; or one of them in its lap. Now and then it leans in, or back again.
                boolean one = (Float.floatToIntBits(m.seed) >> 3 & 1) == 0;
                float lean = wave(t * .09f) * 3.5f, off = Math.max(0, 8.6f - leg * .5f);
                move(p, hip, 0, -(tall - 9.6f) * k, .5 * k);
                turn(p, hip, 1.5 * k, 0, 0);
                turn(p, chest, (hunch * .5f - 3 - lean) * k, 0, 0);
                turn(p, head, (2 + lean * .7) * k, 0, 0);
                foot(s, footR, .5f * k, off * k, (-leg * .5f - .6f) * k, 0);
                foot(s, footL, -.7f * k, off * k, (-leg * .5f + 1.4f) * k, 0);
                aim(s, handR, spot(s, 1.6f, -6.6f, -6.6f), k, 0, -48, 0);
                if (one) aim(s, handL, spot(s, -1.2f, -6, -7), k, 0, 48, 0);
                else aim(s, handL, spot(s, -2.8f, -8.6f, -3.4f), k, 0, 30, 0);
                break;
            }
            case Motion.YIELD: {
                // One knee on the ground and a hand on the other; the rest of him goes up and down with getting his breath.
                float low = limbs.get(footR).lower, up = limbs.get(footR).upper, heave = wave(t * .55f), g = leg / 10.5f;
                move(p, hip, 0, (-(tall - up - 2.1f * g) + heave * .25f * g) * k, 1.2 * g * k);
                turn(p, hip, -5 * k, 0, 0);
                turn(p, chest, (-15 + heave * 3.5) * k, -5 * k, 2 * k);
                turn(p, head, (16 + heave * 2) * k, 0, -3 * k);
                foot(s, footR, .8f * g * k, 0, (low * .86f - 1) * k, -72 * k);
                foot(s, footL, -1.1f * g * k, 0, -up * .92f * k, 0);
                aim(s, handR, spot(s, 5.2f, -11, -3.6f), k, 0, -58, 0);
                aim(s, handL, spot(s, -2.6f, -10.2f, -7.4f), k, -10, 10, 0);
                if (jaw >= 0) turn(p, jaw, (-7 + heave * 5) * k, 0, 0);
                break;
            }
            default:
        }
    }

    private static final float[] LATE = {0, .02f, .07f, -.22f};
    private static final float[][] BEATS = {{1, -4}, {-3.4f, -.6f}, {4, 0}, {1.4f, 5}};

    /** A place as seen from between its shoulders, so many pixels out, up and back, for somebody with a chest of the ordinary size. */
    private float[] spot(State s, float x, float y, float z) {
        Model.Bone a = model.get("armR");
        float k = a.x / 6;
        s.point[0] = x * k;
        s.point[1] = a.y + y * k;
        s.point[2] = z * k;
        return s.point;
    }

    /** Both hands on the back of its head. */
    private void overHead(State s, float k, float up) {
        Model.Bone h = model.get("head");
        float side = 3, high = h.y + 5 - up * 2, back = h.z + 4.5f;
        s.point[0] = side;
        s.point[1] = high;
        s.point[2] = back;
        aim(s, handR, s.point, k, 60, 90, 0);
        s.point[0] = -side;
        aim(s, handL, s.point, k, -60, 90, 0);
    }

    /**
     * What all of them can say without words: "wave", "point", "shrug", "laugh", "clap". With the hand they have, whatever is in it. Not for those who
     * have a better way of their own.
     */
    @Override
    protected void others() {
        if (!model.has("armR") || !model.has("foreR")) return;
        Model.Bone a = model.get("armR"), f = model.get("foreR");
        double o = a.x, u = a.y, k = Math.max(.75, -f.y / 4.4);
        if (!has("wave")) {
            Clip c = act(new Act("wave", 9, 9, 1.7, 0, 0)).walking().holds(.12, .3).key(.28, 'o', right(o + 2.6 * k, u + 5 * k, -3 * k, -14, 80, 0) + " | chest 2 0 5 | head 5 0 -8 | hip+ 0 .4 0");
            for (int i = 0; i < 4; i++) c.key(.46 + i * .22, right(o + (i % 2 == 0 ? 4.4 : 1.2) * k, u + 5.2 * k, -3 * k, 0, 84, i % 2 == 0 ? -30 : 24) + " | head 5 0 " + (i % 2 == 0 ? -10 : -5));
        }
        if (!has("point")) act(new Act("point", 9, 9, 1.6, 0, 0)).walking().holds(.1, .3)
                .key(.2, right(o - 1, u - 3 * k, -4 * k, 20, 30, 0) + " | chest 0 -6 0")
                .key(.4, 'o', right(o - 2 * k, u + .4 * k, -9 * k, 4, 6, 0) + " | chest -5 16 0 | head 4 -14 0 | hip+ 0 0 -.8")
                .key(.6, right(o - 2 * k, u - .2, -8 * k, 4, 0, 0)).key(.78, right(o - 2 * k, u + .8, -9.4 * k, 4, 10, 0) + " | jaw -16 0 0").key(1.2, right(o - 2 * k, u + .4, -8.8 * k, 4, 6, 0) + " | jaw 0 0 0");
        if (!has("shrug")) act(new Act("shrug", 9, 9, 1.3, 0, 0)).walking().holds(.1, .3)
                .key(.3, 'o', both(o + 2.6 * k, u - 4 * k, -4 * k, -40, 24, 80) + " | armR+ 0 1.3 0 | armL+ 0 1.3 0 | head 4 0 -14 | chest 3 0 0")
                .key(.75, both(o + 3 * k, u - 3.6 * k, -4 * k, -44, 28, 84) + " | armR+ 0 1.5 0 | armL+ 0 1.5 0 | head 2 0 -18");
        if (!has("laugh")) {
            Clip c = act(new Act("laugh", 9, 9, 1.9, 0, 0)).walking().holds(.12, .35).key(.2, 'o', "chest 12 0 0 | head 16 0 0 | jaw -26 0 0 | handL@ -1 " + (u - 6 * k) + " " + -4.6 * k + " -60 0 0");
            for (int i = 0; i < 6; i++) c.key(.36 + i * .19, "chest " + (i % 2 == 0 ? 2 : 12 - i * 2) + " 0 " + (i % 4 - 1.5) * 2 + " | hip+ 0 " + (i % 2 == 0 ? -1 : .4) + " 0 | head " + (i % 2 == 0 ? 6 : 18 - i) + " 0 " + (i - 2.5) * 2 + " | jaw " + (i % 2 == 0 ? -14 : -32) + " 0 0");
        }
        if (!has("clap")) {
            Clip c = act(new Act("clap", 9, 9, 2.1, 0, 0)).walking().holds(.1, .3);
            for (int i = 0; i < 6; i++) {
                c.key(.2 + i * .27, both(3.6 * k, u - 1.5 * k, -5.4 * k, 30, 40, 40) + " | chest -2 0 0 | head -4 0 " + (i - 3) * 2);
                c.key(.3 + i * .27, 'i', both(1.1 * k, u - 2.4 * k, -6.4 * k, 14, 44, 60) + " | chest 4 0 0 | head 6 0 " + (i - 3) * 2 + " | hip+ 0 " + (i % 2 == 0 ? .5 : 0) + " 0");
            }
        }
    }

    private boolean has(String name) {
        for (Act a : acts()) if (a.name.equals(name)) return true;
        return false;
    }

    private static String right(double x, double y, double z, double yaw, double pitch, double roll) {
        return "handR@ " + x + " " + y + " " + z + " " + yaw + " " + pitch + " " + roll;
    }

    private static String both(double x, double y, double z, double yaw, double pitch, double roll) {
        return right(x, y, z, yaw, pitch, roll) + " | handL@ " + -x + " " + y + " " + z + " " + -yaw + " " + pitch + " " + -roll;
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

    /**
     * What somebody the size of a man does while he is ended: taken by the chest, both hands on what is in it; up on his toes; down on his
     * knees with it, and there. If that was not all of him he gets up again, and he has not enjoyed it. k is his size.
     */
    protected final void ended(double k) {
        kneels = (float) k * 5.4f;
        act(new Act("end", 1.42, 1.5, 3.2, 0, 0)).holds(.12, .4).big(k)
                .key(.2, "chest 4 0 0 | hip+ 0 -5.4 1 | head 4 -8 0 | handR@ 7 -5 -3 -10 -40 0 | handL@ -6.5 -5 -3 0 -30 0 | jaw -10 0 0 | footR@ .3 0 4 0 -66 | footL@ -.4 0 -2 0 0")
                .key(.35, 'i', "chest -12 0 0 | hip -8 0 0 | hip+ 0 -6 4 | head 10 0 0 | handR@ 8 1 -5 -30 10 0 | handL@ -7 1 -5 20 10 0 | jaw -30 0 0 | footR@ .3 0 4 0 -66 | footL@ -.4 0 -2 0 0")
                .key(.52, 'o', "chest -18 4 0 | hip -4 0 0 | hip+ 0 -4 3 | head 6 6 0 | handR@ 9 4 -4 -50 40 0 | handL@ -4 4 -8 40 20 0 | jaw -36 0 0 | footR@ .3 0 3 0 -40 | footL@ -.4 0 -2 0 0")
                .key(.9, 's', "chest 8 -5 3 | hip 4 0 0 | hip+ 0 .4 2.4 | head 22 -6 -4 | handR@ 10 6 -2 -70 50 0 | handL@ -3 5 -8 40 30 0 | jaw -38 0 0 | footR@ .3 0 2 0 -16 | footL@ -.4 0 -1 0 -8")
                .key(1.27, 's', "chest 15 4 -2 | hip 6 0 0 | hip+ 0 1.4 3 | head 30 5 3 | handR@ 11 9 -1 -80 80 0 | handL@ -4 6 -8 40 40 0 | jaw -30 0 0 | footR@ .3 .6 2 0 -22 | footL@ -.4 .4 -1 0 -18")
                .key(1.42, 'i', "chest -26 0 0 | hip -10 0 0 | hip+ 0 -5.4 3 | head -4 0 0 | handR@ 11 3 -2 -60 20 0 | handL@ -9 2 -3 10 10 0 | jaw -34 0 0 | footR@ .3 0 4 0 -66 | footL@ -.4 0 4.4 0 -66")
                .key(1.5, 'l', "chest -36 0 0 | hip -13 0 0 | hip+ 0 -6.4 3 | head -24 0 0 | handR@ 8 -4 -5 -20 -30 0 | handL@ -7.5 -4 -5 0 -30 0 | jaw -16 0 0")
                .key(1.62, 'o', "chest -29 0 0 | hip -10 0 0 | hip+ 0 -5.8 3 | head -30 4 0 | handR@ 7.5 -5.5 -5 -10 -40 0 | handL@ -7 -5.5 -5 0 -40 0 | jaw -12 0 0")
                .key(2, 's', "chest -32 3 2 | hip -11 0 0 | hip+ 0 -6 3 | head -26 8 2 | handR@ 7.5 -5.5 -5 -10 -40 0 | handL@ -7 -5.5 -5 0 -40 0 | jaw -12 0 0 | footR@ .3 0 4 0 -66 | footL@ -.4 0 4.4 0 -66")
                .key(2.32, 's', "chest -18 -3 0 | hip -6 0 0 | hip+ 0 -4.4 1 | head 6 0 0 | handR@ 8 -2 -5 -10 0 0 | handL@ -7 -3 -5 0 -10 0 | jaw -6 0 0 | footR@ .3 0 3 0 -50 | footL@ -.4 0 -3 0 0")
                .key(2.64, 'o', "chest 14 0 0 | hip 4 0 0 | hip+ 0 0 0 | head 12 0 0 | handR@ 11 5 1 -40 50 0 | handL@ -11 5 1 0 50 0 | jaw -40 0 0 | footR@ .6 0 1 0 0 | footL@ -.6 0 -3 0 0")
                .key(2.95, 's', "chest 10 2 1 | hip 2 0 0 | head 8 -4 -2 | handR@ 10 4 0 -40 40 0 | handL@ -10 4 0 0 40 0 | jaw -30 0 0 | footR@ .6 0 1 0 0");
    }

    /** The same for the great heavy ones: up he goes with us on him, both hands after us, and down again with all of him behind it. low is how long his legs are, an ogre's being 1. */
    protected final void heaved(double low) {
        kneels = (float) low * 8.4f;
        heavy = true;
        act(new Act("end", 1.42, 1.5, 3.2, 0, 0)).holds(.12, .4)
                .key(.2, "chest 4 0 0 | hip 0 0 0 | hip+ 0 " + -8 * low + " 2 | head 22 -8 0 | handR@ 17 -9 -4 -20 -30 0 | handL@ -17 -9 -4 0 -30 0 | jaw -18 0 0 | footR@ .5 0 5 0 -70 | footL@ -.8 0 4.6 0 -70")
                .key(.35, 'i', "chest -10 0 0 | hip -5 0 0 | hip+ 0 " + -8.6 * low + " 4 | head 26 -4 0 | handR@ 18 -2 -6 -50 20 0 | handL@ -18 -2 -6 0 20 0 | jaw -34 0 0 | footR@ .5 0 5 0 -70 | footL@ -.8 0 4.6 0 -70")
                .key(.5, 'o', "chest -9 3 0 | hip -3 0 0 | hip+ 0 " + -7 * low + " 4 | head 28 8 0 | handR@ 21 6 -9 -70 50 0 | handL@ -16 6 -14 -30 50 0 | jaw -44 0 0 | footR@ 1 0 0 0 -20 | footL@ -.8 0 4 0 -60")
                .key(.85, 's', "chest 16 -5 4 | hip 6 0 0 | hip+ 0 0 3 | head 26 -8 -5 | handR@ 24 13 -6 -80 80 0 | handL@ -20 14 -10 -40 80 0 | jaw -40 0 0 | footR@ 1 0 -3 0 0 | footL@ -1 0 2 0 -10")
                .key(1.12, 's', "chest 21 6 -4 | hip 8 0 0 | hip+ 0 1 3 | head 30 9 5 | handR@ 22 17 -9 -60 100 0 | handL@ -20 18 -8 -50 90 0 | jaw -46 0 0 | footR@ 1 0 -3 0 0 | footL@ -1 1 1 0 -14")
                .key(1.3, 'o', "chest 25 0 0 | hip 10 0 0 | hip+ 0 1.4 4 | head 34 0 0 | handR@ 23 18 -6 -70 104 0 | handL@ -21 19 -6 -50 100 0 | jaw -30 0 0 | footR@ 1 0 -3 0 0 | footL@ -1 1.6 1 0 -16")
                .key(1.42, 'i', "chest -22 0 0 | hip -8 0 0 | hip+ 0 " + -8 * low + " 2 | head -6 0 0 | handR@ 23 5 -4 -50 30 0 | handL@ -22 6 -4 -20 30 0 | jaw -40 0 0 | footR@ .5 0 5 0 -70 | footL@ -.8 0 4.6 0 -70")
                .key(1.5, 'l', "chest " + -32 * low * low + " 0 0 | hip -11 0 0 | hip+ 0 " + -9 * low + " 2 | head -20 0 0 | handR@ 20 -8 -8 -30 -20 0 | handL@ -19 -8 -9 0 -20 0 | jaw -20 0 0")
                .key(1.62, 'o', "chest " + -25 * low * low + " 0 0 | hip -9 0 0 | hip+ 0 " + -8.2 * low + " 2 | head -30 4 0 | handR@ 19 -11 -9 -20 -30 0 | handL@ -18 -11 -10 0 -30 0 | jaw -14 0 0")
                .key(2.0, 's', "chest " + -28 * low * low + " 3 2 | hip -10 0 0 | hip+ 0 " + -8.6 * low + " 2 | head -26 8 3 | handR@ 18 -11 -9 -10 -30 0 | handL@ -17 -11 -10 0 -30 0 | jaw -16 0 0 | footR@ .5 0 5 0 -70 | footL@ -.8 0 4.6 0 -70")
                .key(2.3, 's', "chest -20 -4 0 | hip -7 0 0 | hip+ 0 " + -7 * low + " 0 | head 8 0 0 | handR@ 18 -8 -9 -10 -10 0 | handL@ -17 -8 -10 0 -10 0 | jaw -6 0 0 | footR@ 1 0 -5 0 0 | footL@ -.8 0 4 0 -60")
                .key(2.62, 'o', "chest 15 0 0 | hip 4 0 0 | hip+ 0 0 -1 | head 14 0 0 | handR@ 24 11 0 -40 70 0 | handL@ -24 11 0 0 60 0 | jaw -46 0 0 | footR@ 1 0 -5 0 0 | footL@ -1 0 0 0 0")
                .key(2.95, 's', "chest 12 3 2 | hip 3 0 0 | head 10 -5 -3 | handR@ 23 9 -1 -40 60 0 | handL@ -23 9 -1 0 50 0 | jaw -36 0 0 | footR@ 1 0 -5 0 0");
    }

    /** How far down his hips are when he is on his knees, for those who go down on them when they are open; and whether it takes both. */
    private float kneels;
    private boolean heavy;

    /** On his knees, chest open and head rolling: for once somebody can look him in the eye. */
    private void kneel(Pose p, Motion m, State s, float k) {
        float breath = wave(m.time * .7f), roll = wave(m.time * .33f + m.seed * .1f), g = kneels / 8.4f, low = limbs.get(footR).lower;
        move(p, hip, roll * .8f * g * k, (-kneels + breath * .4f * g) * k, 2 * g * k);
        turn(p, hip, 0, roll * 3 * k, 0);
        turn(p, chest, ((heavy ? 3 : 7) + breath * 3.5f) * k, roll * 4 * k, -roll * 3 * k);
        turn(p, head, ((heavy ? 24 : 12) + breath * 5) * k, roll * 16 * k, (roll * 12 - 5) * k);
        foot(s, footR, .5f * k, 0, (heavy ? 5 : low * .6f) * k, -70 * k);
        foot(s, footL, -.8f * k, 0, (heavy ? 4.6f : -2) * k, heavy ? -70 * k : 0);
        float[] a = held(handR), b = held(handL);
        aim(s, handR, new float[]{a[0], a[1] - 2.4f * g, a[2] - 2 * g}, k, -20, -22, 0);
        aim(s, handL, new float[]{b[0], b[1] - 3 * g + breath * .5f, b[2]}, k, 0, -30, 0);
        if (jaw >= 0) turn(p, jaw, (-20 + breath * 6) * k, 0, 0);
    }

    /** Seconds into our ending, or -1: for those of whom something else goes as well. */
    protected static float ending(Motion m) {
        return m.act != null && m.act.name.equals("end") ? m.actTime : m.act == null && m.was != null && m.was.name.equals("end") && m.dead >= 0 ? m.wasTime : -1;
    }

    /** On its feet and no more than that: swaying in circles, arms hanging, open. */
    protected void broken(Pose p, Motion m, State s, float k) {
        if (kneels > 0) {
            kneel(p, m, s, k);
            return;
        }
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
        if (shaft >= 0) grasp(p, s, shaft, gripX, gripY, gripZ, Ease.clamp(always * Ease.mix(.0f, 1, s.ready) + s.dial(grip)) * (1 - s.dead) * (1 - m.broken));
        // To do any of these it has put down what it had in its hands. The one who leads the others needs something to wave.
        if (m.moodIn > .3f && s.dead == 0 && (m.mood == Motion.FLAT || m.mood == Motion.CHAIR || m.mood >= Motion.SING && m.mood <= Motion.TABLE && m.mood != Motion.LEAD)) for (int b : inHand()) p.set[b * 9 + 6] = p.set[b * 9 + 7] = p.set[b * 9 + 8] = .001f;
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
