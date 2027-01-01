package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Hide.*;
import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * He keeps the dead. A long wet skeleton with not enough skin, that walks on its elbows. What he has taken is alight in his ribs, and the
 * people who came to ask for it back left candles on his head. Eight pixels to a block.
 */
public final class Dirge extends Beast {
    static final int[] PALE = ramp(0x323A44, 0x586268, 0x868D86, 0xB1B2A0, 0xD6D1B8, 0xF3EDD2);
    static final int[] HIDE = ramp(0x10171C, 0x1C282F, 0x2C3D45, 0x435A5F, 0x65807F, 0x93A79C);
    static final int[] WEED = ramp(0x121C14, 0x22331D, 0x384E28, 0x546B35);
    static final int[] WAX = ramp(0x8E7A5E, 0xC2AC84, 0xE8D7AC, 0xFFF4D2);
    static final int COLD = 0x8FE6FF, WHITE = 0xE6FCFF, FLAME = 0xFFC24A, TIP = 0xFFF2B8;

    private Model.Bone core, soul, candles;
    private final Model.Bone[] flames = new Model.Bone[7];
    private Track sleep, swim;

    public Dirge() {
        super(new Model("dirge", 8));
        model.fine = 2;
        build();
        base[NAPE] = 62;
        base[THROAT] = -14;
        base[HP] = -14;
        base[TP] = -8;
        base[TCP] = 24;
        gaits = new Gait[]{
                new Gait(.8, 3.2, .28, .7, .10, 3, 5, .25, .75, 0, .5),
                new Gait(3, 5, .34, 1.0, .18, 4, 7, .22, .72, 0, .5),
                new Gait(9, 9, .5, 1.6, .5, 3, 4, .5, .4, 0, .1)};
        slack = 6;
        stepTime = .5f;
        tailQuick = 5;
        tailDamp = .45f;
        beat = .85f;
        beatUp = 52;
        beatDown = -38;
        beatLift = .7f;
        tuckBack = new float[]{-2, 14, 22};
        chin = 6;
        nose = 29;
        made();
        acting();
    }

    private static final double[] HUNG = {BY, -1.5, PITCH, -4, HX, 2.8, HY, -5.2, HZ, 2.6, HW, -64, HP, -8, HR, -10, LID, 1, TCW, -150, TP, -14, TCP, -24, BEND, -22, foot(FL, FX), .6, foot(FR, FX), -.6, SHINE, -.55};

    /**
     * What he does, and how to be somewhere else.
     * bite: the longest reach he has, twelve blocks straight ahead and hardly any width; sideways. wingL, wingR: a line down that side of
     * him; cross to the other side, or in under his chest. tail: jump, or be in front. breath: it goes from his left to his right; go in under
     * his left wing once it has gone by. wail: get to the knights before they are up.
     * dive then burst: watch the water for the light in his ribs and be somewhere else in .8. land: from under him.
     */
    private void acting() {
        sleep = new Track(null).key(0, HUNG);
        // Low in the water, wings back, all of him going from side to side.
        swim = new Track(null).key(0, HY, -1.4, HZ, -1.6, HP, 10, NAPE, -44, THROAT, 26, BY, -.4, TP, 6, TCP, -20);

        act("wake", 3.4, 5.2, 6.4, 0, 0).key(0, HUNG).key(.8, SHINE, -.55).key(1.5, SHINE, .3).key(1.9, HX, 2.8, HY, -5.2, HZ, 2.6, HW, -64, HP, -8, HR, -10, BY, -1.5, BEND, -22).key(2.7, HX, 1.0, HY, -2.4, HZ, 1.0, HW, -24, HR, 22, BY, -.9, PITCH, -4, BEND, -10, TCW, -150)
                .key(3.3, HX, 0, HY, 2.0, HZ, 2.0, HW, 0, HR, -6, HP, 20, BY, .4, PITCH, 6, BEND, 0, LUNG, 2, JAW, 10, TCW, 0).slam(3.6, HP, -8, HZ, -2.2, HY, -.8, JAW, 56, PITCH, -5, SHINE, 1).key(4.3, HR, 9, JAW, 50).key(5.0, HR, -9, JAW, 56, SHINE, .8).rest(6.3)
                .cue(1.4, "light", "core", 1.5).cue(3.5, "roar", "mouth", 3);
        // The neck goes back on itself like a heron's, and then all of it at once.
        act("bite", .85, 1.0, 2.5, 12, 26).key(.3, HZ, 1.6, HY, .6, HP, 6).key(.68, HZ, 3.2, HY, 1.2, HP, 10, JAW, 26, BZ, .9, PITCH, 5, HR, 10, THROAT, 10, OPEN2, .85, LIFT2, 40, BENT2, 14, TWIRL2, 58).key(.78, JAW, 38, HZ, 3.3).slam(.92, HZ, -4.4, HY, -4.2, HP, -2, JAW, 46, BZ, -1.4, PITCH, -8, HR, -8, THROAT, 14, NAPE, -34, OPEN2, .4, LIFT2, 0, BENT2, 0, TWIRL2, 0)
                .slam(.99, JAW, 0).key(1.2, HZ, -3.0, HR, 14).key(1.34, HR, -12, HY, -4.0);
        spent("bite", 1.55, 2.05, 2.45, -.5, -4, -.4, -3.0, -.2).cue(.98, "snap", "mouth", 1.4);
        Track slam = act("wingL", .95, 1.12, 2.7, 11, 70).key(.4, BX, .7, ROLL, -7, YAW, -5, HX, .8, HZ, 1).key(.8, OPEN, .92, LIFT, 70, TWIRL, 55, SWEEP, 4, BENT, 14, ROLL, -13, YAW, -12, BY, .4, HX, 1.4, HZ, 1.4, HR, -12, JAW, 14, HW, 10, TCW, 60).key(.88, LIFT, 76)
                .slam(1.03, TWIRL, 0, LIFT, -30, BENT, -6, SWEEP, 34, ROLL, 9, YAW, 9, BX, -.4, BY, -.6, HX, -.4, HY, -1.2, JAW, 30).ease(1.2, LIFT, -26, SWEEP, 28, YAW, 12).key(1.45, OPEN, .7, JAW, 0, YAW, 4, SWEEP, 10);
        spent("wingL", 1.6, 2.2, 2.65, -.2, -4, -.4, -3.0, .2).cue(1.03, "slam", "tip1L", 3);
        act("wingR", .95, 1.12, 2.7, 11, 70).mirror(slam);
        act("tail", .8, 1.2, 2.0, 11, 180).key(.65, TW, -56, TCW, -90, YAW, 12, BEND, 16, HW, 80, HX, -2.4, HZ, 2.4, BY, -.4, QUICK, 3).slam(.95, TW, 62, TCW, 120, YAW, -18, BEND, -8, QUICK, 10).ease(1.25, TW, 84, TCW, 170, HW, 60).key(1.5, QUICK, 2).rest(1.95).cue(.95, "sweep", "tail10", 1.6);
        // Everything in him goes out of his mouth: the ribs flare first.
        act("breath", 1.1, 3.6, 5.1, 14, 60).cue(.42, "inhale", "mouth", 1).key(.6, HZ, 1.8, HY, 1.4, HP, 12, LUNG, 3, SHINE, .8).key(1.0, HZ, 2.8, HY, 2.0, HP, 20, LUNG, 5, SHINE, 1.8, HW, 34, PITCH, 7, BZ, .5, JAW, 8, OPEN2, .9, LIFT2, 34, TWIRL2, 58).slam(1.18, HZ, -2.4, HY, -1.6, HP, -16, JAW, 50, PITCH, -5, HX, -2.4, HW, 32, THROAT, 14)
                .key(2.3, HX, 0, HW, 0, HY, -2.0, JAW, 56, LUNG, 2.5, SHINE, 1.4).key(3.5, HX, 2.4, HW, -32, HY, -1.6, JAW, 46, LUNG, 0, SHINE, .4).key(3.8, JAW, 8, HW, -8);
        spent("breath", 4.0, 4.6, 5.05, -.2, -4, -.4, -3.0, .2).cue(.6, "inhale", "mouth", 1).cue(1.12, "breath", "mouth", 2.5);
        Track wail = act("wail", 1.0, 2.8, 3.8, 0, 0).key(.6, HY, -2.0, HZ, 1.4, HP, -30, BY, -.7, OPEN2, 0).key(1.0, HY, 5.0, HZ, 3.0, HP, 62, JAW, 40, PITCH, 14, BY, .5, OPEN2, .85, LIFT2, 40, BENT2, 12, LUNG, 3, SHINE, 1.5, NAPE, 20, THROAT, 34);
        for (int i = 0; i < 14; i++) wail.key(1.1 + i * .12, JAW, i % 2 == 0 ? 60 : 52, HR, i % 2 == 0 ? 5 : -5, LIFT2, i % 2 == 0 ? 43 : 38);
        wail.key(2.9, SHINE, .4, LUNG, 0, JAW, 20).rest(3.7).cue(1.0, "wail", "mouth", 3.5);
        Track roar = act("roar", .7, 2.0, 2.8, 0, 0).cue(.08, "inhale", "mouth", 1).key(.6, HZ, 2.0, HY, 1.0, HP, 16, LUNG, 2, PITCH, 5).slam(.8, HZ, -2.6, HY, -.6, HP, -4, JAW, 58, PITCH, -4, SHINE, 1, THROAT, 14, OPEN2, .3, LIFT2, 20);
        for (int i = 0; i < 8; i++) roar.key(.92 + i * .13, HR, i % 2 == 0 ? 8 : -8, JAW, i % 2 == 0 ? 50 : 60);
        roar.key(2.0, JAW, 20).rest(2.75).cue(.78, "roar", "mouth", 3);
        // Down: head, neck, shoulders and the tail last, as a duck goes.
        act("dive", .5, 1.1, 1.6, 4, 60).key(.4, HY, 2.0, HP, 10, BY, .5, PITCH, 8, OPEN2, .4, LIFT2, 40).key(.75, HY, -4.5, HZ, -1, HP, -62, PITCH, -34, NAPE, -90, THROAT, 40, OPEN2, .1, LIFT2, 0).key(1.1, PITCH, -46, BY, -5, TP, 40, TCP, 60).key(1.6, BY, -9, PITCH, -40, TP, 20).cue(.8, "splash", "head", 2).cue(1.15, "splash", "hips", 2.5);
        // Up out of the water under somebody's feet, mouth first; at the strike he is as high as he goes.
        act("burst", .8, 1.0, 2.4, 6, 360).key(0, BY, -9, PITCH, 30, HP, 60, HY, -1, OPEN2, 0).key(.45, BY, -7.6, HP, 78, JAW, 20, HY, 0, HZ, 2.2, NAPE, 20, THROAT, 40).ease(.82, BY, 2.6, PITCH, 50, HP, 84, JAW, 58, HY, 4.4, HZ, 3.6, OPEN2, .9, LIFT2, -20, SHINE, 1.4, TP, -30).slam(.9, JAW, 0)
                .key(1.1, BY, 2.2, OPEN2, 1, LIFT2, 40, PITCH, 40, HP, 50).slam(1.5, BY, -1.2, PITCH, -6, HP, -10, HY, -1.6, HZ, 0, LIFT2, -14, NAPE, 0, THROAT, 0, SHINE, .2).key(1.8, OPEN2, .4, BY, -.6).rest(2.35).cue(.6, "splash", "head", 3).cue(.9, "snap", "mouth", 1.5).cue(1.5, "splash", "body", 4);
        act("takeoff", .7, 1.0, 1.4, 5, 360).key(.45, BY, -1.1, PITCH, 8, OPEN2, .9, LIFT2, 66, HY, -.6).slam(.75, BY, 1.6, LIFT2, -40, PITCH, 24, HY, 0).key(1.1, OPEN2, .7, LIFT2, 40, BY, 1.6).rest(1.4).cue(.7, "gust", "body", 2.5);
        act("land", .4, .6, 1.3, 5, 360).key(.3, PITCH, 26, OPEN2, 1, LIFT2, 30, TP, 20).slam(.45, PITCH, -4, BY, -1.4, LIFT2, 10, HY, -1).key(.7, BY, -.6, OPEN2, .5).rest(1.25).cue(.45, "slam", "footBL", 2.5);
        act("reel", .1, .9, 2.0, 0, 0).ease(.18, HR, -50, HX, -2.4, HY, 1, HP, 20, ROLL, 9, JAW, 50, SHINE, -.6, BX, -.6).key(.6, HR, -30, HY, -3, HX, -2.8, BY, -.8, SHINE, .3).key(1.0, HR, 26, HX, 1.2, HY, -2, SHINE, -.4).key(1.4, HR, -12, HX, 0, SHINE, 0).rest(1.95).cue(.04, "crack", "head", 2);
        pant(-.5, -4, -.2, -3.0, .2, 26, .7, 6);
        // Head down along a pillar, hanging by his hands.
        act("cling", .6, 60, 61, 0, 0).key(.6, PITCH, 74, BY, 1.4, BZ, -.4, HP, -20, HY, 1.4, HZ, 3.2, TP, -50, TCP, -30, HR, 16, ROLL, 4).key(60, HR, 16).rest(60.9);

        broken = new Track(null).key(0, BY, -2.1, PITCH, -5, ROLL, 6, HX, -.8, HY, -5.4, HZ, -1.2, HP, 2, HR, 15, JAW, 14, OPEN, .82, LIFT, -26, BENT, -8, OPEN + WING, .3, LIFT + WING, -20, SHINE, -.4, NAPE, -60, THROAT, 10, TP, -14, TCP, -24)
                .key(.9, JAW, 22, SHINE, -.1, HY, -5.3).key(1.8, JAW, 14, SHINE, -.4, HY, -5.4).loop(0, 1.8);
        // The lights leave him one at a time, and there is nothing else holding him up.
        dying = new Track(null).ease(.35, HY, 4, HZ, 2.4, HP, 56, JAW, 56, PITCH, 18, OPEN2, 1, LIFT2, 50, SHINE, 2, LUNG, 3).key(1.3, HP, 62, HR, 10, SHINE, 1.4, LIFT2, 58, BENT2, 12).key(2.0, HR, -8, HP, 50, SHINE, .6)
                .slam(2.5, PITCH, -9, BY, -2.0, HY, -1, HZ, -1, HP, -10, JAW, 26, LIFT2, 4, BENT2, 0, LUNG, 0, HR, 14, OWN, 0, SHINE, .4).key(3.1, HY, -2.0, HR, 6, LIFT2, -24, TP, -16, TCP, -24, OWN, .3).key(4.2, HY, 1.4, HP, 24, HR, -6, JAW, 16, HW, 14, NAPE, 0, THROAT, 0, SHINE, .1, OWN, .6)
                .key(5.0, HY, 1.0, HP, 14, OWN, .8, SHINE, 0).key(6.0, HY, -5.6, HZ, -1.8, HP, 2, HR, 20, HW, 20, JAW, 10, NAPE, -70, THROAT, 8, OWN, 1, BY, -2.4, ROLL, 5, OPEN2, .8).key(6.6, SHINE, -1)
                .cue(.1, "cry", "mouth", 3).cue(2.45, "splash", "body", 4).cue(5.95, "splash", "head", 1.5).cue(3.0, "souls", "core", 5);
    }

    @Override
    protected float lookFar() {
        return 95;
    }

    @Override
    protected void going(Kept k, Motion m, float[] c) {
        super.going(k, m, c);
        // At a run the back works too.
        float run = Math.max(0, Math.min(1, (k.speed - 4) / 4)) * (1 - k.air) * k.going;
        if (run <= 0) return;
        double t = k.gait * Math.PI * 2;
        c[PITCH] += (float) Math.sin(t + 1.2) * 5 * run;
        c[ARCH] += (float) Math.sin(t + .2) * 7 * run;
    }

    @Override
    protected void living(Kept k, Motion m, float[] c) {
        float t = m.time;
        if (m.mood == Motion.SLEEP) {
            sleep.add(0, m.moodIn, c);
            c[HX] += (float) Math.sin(t * .4) * .12f;
            c[SHINE] += (float) Math.sin(t * .9) * .15f;
            return;
        }
        if (m.dead > 6) return;
        float still = 1 - k.going, idle = still * (m.act == null && m.dead < 0 ? 1 : 0) * (1 - m.broken);
        c[LUNG] += (float) Math.sin(t * 1.2) * .6f;
        c[SHINE] += (float) Math.sin(t * 1.2 - .6) * .12f + (float) Math.sin(t * 7.3) * .04f;
        c[BY] += (float) Math.sin(t * 1.2) * .07f;
        // The head is never quite still at the end of a neck like that, and tilts to look, as a bird's does.
        c[HX] += (float) (Math.sin(t * .53) * .7 + Math.sin(t * .91 + 2) * .3) * idle;
        c[HY] += (float) Math.sin(t * .74 + 1) * .35f * idle;
        c[HR] += glance(t, m.seed, 2.6f) * 24 * idle;
        c[TCW] += (float) Math.sin(t * .6) * 50 + (float) Math.sin(t * 1.3 + 1) * 12;
        c[HY] -= 3.6f * m.alert * (m.act == null ? 1 : 0) * (1 - m.broken);
        c[HZ] -= .6f * m.alert * idle;
        if (m.swimming) {
            float s = (float) Math.sin(t * 2.6);
            swim.add(0, 1 - m.broken, c);
            c[YAW] += s * 5;
            c[BEND] -= (float) Math.sin(t * 2.6 - .7) * 14;
            c[TCW] += (float) Math.sin(t * 2.6 + 2.2) * 90;
            c[HX] += (float) Math.sin(t * 2.6 - 1.4) * .5f;
        }
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        float glow = 1 + k.c[LUNG] * .05f + (float) Math.sin(m.time * 5.1) * .03f, out = Math.max(0, Math.min(1, k.c[OWN]));
        int c = core.index * 9, s = soul.index * 9;
        for (int i = 6; i < 9; i++) {
            p.set[c + i] = Math.max(.001f, glow * (1 - out));
            p.set[s + i] = Math.max(.001f, (2 - glow) * (1 - out));
        }
        p.set[s + 1] = m.time * .7f;
        for (int i = 0; i < flames.length; i++) {
            // They gutter, and as he dies they go out in turn.
            float f = 1 + (float) Math.sin(m.time * (9 + i) + i * 2) * .16f + (float) Math.sin(m.time * 23 + i * 5) * .08f, left = Math.max(0, Math.min(1, (1 - out) * flames.length - i));
            int j = flames[i].index * 9;
            p.set[j + 6] = p.set[j + 8] = Math.max(.001f, left);
            p.set[j + 7] = Math.max(.001f, f * left);
        }
        if ((m.lost & 1) != 0) p.grow("candles", .001, .001, .001);
        for (int i = 0; i < 2; i++) if ((m.lost & 2 << i) != 0) for (int f = 0; f < 2; f++) p.grow(wings[i].far[f].name, .12, .6, .6);
    }

    // ---- paint

    /** Bone that has lain in water: hairline cracks along it, pits, and a worn edge. */
    private static final Grain WORN = (f, a, b, i, v, h) -> {
        // Each crack wanders a pixel to a side now and then, and stops.
        int run = Math.floorDiv(a, 17), wander = pick(Math.floorDiv(a, 4), run, 33) % 3 - 1, line = pick(run, Math.floorDiv(b, 9), 34) % 9, in = wrap(a, 17);
        if (wrap(b, 9) == Math.max(0, Math.min(8, line + wander)) && in > 1 && in < 6 + pick(run, 2, 35) % 11) return open(a, b, 36, 2) ? CRACK : -4;
        if (wrap(b, 9) == Math.max(0, Math.min(8, line + wander)) + 1 && in > 1 && in < 6) return 1;
        int k = pick(Math.floorDiv(a, 2), Math.floorDiv(b, 2), 37) % 29;
        if (k == 0) return -2;
        if (k == 1) return (a & 1) == 0 && (b & 1) == 0 ? -4 : 0;
        return v == 0 ? 1 : v == h - 1 ? -1 : 0;
    };
    /** Skin dried on to it, in fine creases. */
    private static final Grain SHRUNK = (f, a, b, i, v, h) -> {
        int fold = wrap(a + pick(Math.floorDiv(b, 3), 1, 38) % 3 + Math.floorDiv(b, 4), 7);
        return fold == 0 ? -2 : fold == 1 ? 1 : pick(a, b, 39) % 31 == 0 ? 2 : 0;
    };
    private static final Grain THREADS = (f, a, b, i, v, h) -> pick(a, Math.floorDiv(b, 7), 40) % 4 == 0 ? -1 : pick(a, Math.floorDiv(b, 5), 41) % 6 == 0 ? 2 : 0;

    /** Old bone: a seam where each piece meets the next, a crack here and there, green where the water stands. */
    private static final Paint BONE = near((f, x, y, z, u, v, w, h) -> {
        int a = along(f, x, z), i = 3 + (v == 0 || f == Paint.UP ? 1 : 0) - (v == h - 1 && f != Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 2 : 0);
        int k = pick(Math.floorDiv(a, 3), Math.floorDiv(y, 3), f) % 9;
        if (k == 0 && wrap(a, 3) == 1) i -= 2;
        else if (k == 1) i -= 1;
        else if (k == 2 && wrap(a + y, 3) == 0) i += 1;
        return of(PALE, i);
    }, WORN, PALE);

    /** Skin that has shrunk on to what is under it: dark, wet at the bottom, with the bones showing through as pale bars. */
    private static Paint skin(int bars) {
        return near((f, x, y, z, u, v, w, h) -> {
            int a = along(f, x, z), i = 2 + (v == 0 || f == Paint.UP ? 1 : 0) - (v > h * 2 / 3 && f != Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 1 : 0);
            if (bars > 0 && wrap(a, bars) < 2 && v < h - 1) return wrap(a, bars) == 0 ? of(HIDE, i + 3) : of(HIDE, i + 2);
            int s = scale(a, over(f, x, y, z), 4, 3);
            return of(HIDE, i + (s > 0 ? 1 : s < -1 ? -1 : 0));
        }, SHRUNK, HIDE);
    }

    private static Paint tatters(int[] r, int seed) {
        return near((f, x, y, z, u, v, w, h) -> {
            if (f == Paint.DOWN) return 0;
            int a = along(f, x, z), hang = h - 1 - pick(Math.floorDiv(a, 2), 1, seed) % Math.max(1, h - 1);
            if (v > hang || pick(a, y, seed + 1) % 11 == 0 && v > 1) return 0;
            return of(r, v == hang ? 0 : v == 0 ? 2 : 1 + (wrap(a, 3) == 0 ? 1 : 0));
        }, THREADS, r);
    }

    private static Paint light(int seed, int much, double full) {
        return (f, x, y, z, u, v, w, h) -> {
            double d = Math.max(Math.abs(u + .5 - w / 2.0) / (w / 2.0), Math.abs(v + .5 - h / 2.0) / (h / 2.0));
            int k = pick(u / 2 + seed, v / 2, f + seed) % 10;
            if (k > (1 - d) * 12 + full * 10 - 4) return 0;
            return glow(d < .4 || k == 0 ? WHITE : k < 4 ? 0xBDF2FF : k < 7 ? COLD : 0x4FA9DC, much);
        };
    }

    // ---- boxes

    private void build() {
        Paint hide = skin(0), ribbed = skin(5), black = plain(HIDE[0]);
        hips = model.root("hips", 0, 31, 17);
        hips.box(-3, -2, -6, 6, 6, 15, BONE).box(-7, -4, -4, 14, 9, 9, ribbed).box(-6, -7, -1, 3, 5, 6, BONE).box(3, -7, -1, 3, 5, 6, BONE);
        waist = hips.bone("waist", 0, 1, -5);
        waist.box(-3, -2, -15, 6, 6, 16, BONE).box(-4, -5, -14, 8, 6, 14, skin(4)).box(-4, -13, -13, 1, 9, 12, tatters(HIDE, 3)).box(3, -12, -12, 1, 8, 11, tatters(HIDE, 4));
        chest = waist.bone("body", 0, 0, -14);
        chest.box(-3, 0, -26, 6, 6, 28, BONE).box(-8, -1, -20, 16, 7, 12, ribbed).box(-5, 4, -17, 10, 3, 14, hide);
        chest.box(-2, -19, -25, 4, 3, 19, BONE).box(-3, -20, -27, 6, 4, 4, BONE);
        // The cage.
        for (int r = 0; r < 7; r++)
            for (int s = -1; s <= 1; s += 2) {
                double z = -24 + r * 3.6, big = r < 2 ? .84 + r * .08 : r > 4 ? 1 - (r - 4) * .13 : 1;
                double[] a = stick(chest, v(s * 2.5, 3, z), v(s, -.35, .1), 7 * big, 2, BONE), b = stick(chest, a, v(s * .28, -1, .12), 8 * big, 2, BONE), c = stick(chest, b, v(s * -.35, -1, .02), 6 * big, 2, BONE);
                if (r < 5) stick(chest, c, v(s * -1, -.55, -.1), 6 * big, 2, BONE);
            }
        // Skin hangs on it in places.
        for (int s = -1; s <= 1; s += 2) chest.box(s < 0 ? -11.5 : 10.5, -7, -22, 1, 9, 9, tatters(HIDE, 8 + s)).box(s < 0 ? -11 : 10, -9, -6, 1, 10, 7, tatters(HIDE, 12 + s));
        core = chest.bone("core", 0, -8, -13).box(-6, -6, -9, 12, 12, 18, light(3, 150, .1)).box(-4, -4, -6, 8, 8, 12, light(7, 210, .45));
        soul = chest.bone("soul", 0, -8, -13).box(-3, -3, -3, 6, 6, 6, light(5, 250, 1));
        spine(chest, -21, 6, 6, 8);
        spine(chest, -14, 6, 9, 10);
        spine(chest, -7, 6, 8, 9);
        spine(chest, -1, 6, 6, 7);
        spine(waist, -8, 4, 5, 6);
        spine(waist, -2, 4, 5, 6);
        spine(hips, 2, 4, 6, 7);
        neck = new Model.Bone[10];
        Model.Bone at = chest;
        for (int i = 0; i < 10; i++) {
            at = i == 0 ? chest.bone("neck1", 0, 3, -24) : at.bone("neck" + (i + 1), 0, 0, -6);
            int w = i < 3 ? 7 : i < 7 ? 6 : 5;
            neck[i] = at.box(-w / 2.0, -w / 2.0, -6, w, w, 6, i < 3 ? ribbed : BONE).box(-w / 2.0 - .5, -w / 2.0 - .5, -2, w + 1, w + 1, 2, BONE);
            spine(at, -3, w / 2.0, 3, i < 6 ? 4 : 3);
            if (i > 0) at.box(-.5, -w / 2.0 - 6, -6, 1, 7, 6, tatters(i % 3 == 0 ? WEED : HIDE, 20 + i));
        }
        head();
        tail = new Model.Bone[14];
        tailThick = new float[14];
        tailRest = new float[]{-4, -4, -3, -2, 0, 1, 2, 3, 3, 3, 3, 3, 3, 3};
        for (int i = 0; i < 14; i++) {
            at = i == 0 ? hips.bone("tail1", 0, 1, 8) : at.bone("tail" + (i + 1), 0, 0, 6.5);
            int w = i < 2 ? 6 : i < 5 ? 5 : i < 8 ? 4 : i < 11 ? 3 : 2;
            tail[i] = at.box(-w / 2.0, -w / 2.0, 0, w, w, 6, BONE).box(-w / 2.0 - .5, -w / 2.0 - .5, 0, w + 1, w + 1, 2, BONE);
            if (i < 9) spine(at, 3, w / 2.0, 4 - i / 3, 4);
            // A ragged fin for the end of it, to swim with.
            if (i > 8) {
                int hi = i == 9 ? 5 : i == 10 ? 8 : i == 11 ? 10 : i == 12 ? 9 : 6;
                at.box(-.5, 0, 0, 1, hi, 7, (f, x, y, z, u, v, ww, h) -> v < pick(z, 3, 9) % 4 ? 0 : of(HIDE, wrap(z, 3) == 0 ? 4 : 2)).box(-.5, -hi * .7, 0, 1, (int) (hi * .7), 7, tatters(HIDE, 40 + i));
            }
            tailThick[i] = w / 2f + .5f;
        }
        for (int i = 2; i < 4; i++) leg(i);
        for (int i = 0; i < 2; i++) wing(i);
        buried();
        chest.bone("saddle", 0, 8, -10);
    }

    /** A flat piece of old bone. */
    private static Paint slab(int which) {
        return near((f, x, y, z, u, v, w, h) -> f == Paint.DOWN ? PALE[0] : of(PALE, 3 + which % 2 + (v == 0 || f == Paint.UP ? 1 : 0) - (v == h - 1 || u == w - 1 ? 1 : 0) - (v > h / 2 ? 1 : 0)), WORN, PALE);
    }

    private static final int[] BRONZE = ramp(0x1E2A22, 0x3A4A36, 0x5E6B42, 0x86874E, 0xB9AC68), CHAIN = ramp(0x22262B, 0x3A4147, 0x59626A, 0x7D878E, 0xAAB3B6);

    /** What they put in with him, what they tried to hold him down with, and what he has been hit with since. */
    private void buried() {
        for (int s = -1; s <= 1; s += 2) {
            int out = s < 0 ? Paint.WEST : Paint.EAST;
            // Shoulder blades, lapping over the first ribs, and the wings of the hips.
            Litter.plate(chest, out, s * 9.4, 2.4, -16, 11, 9, 2, 16, s * 10, slab(1));
            Litter.plate(chest, out, s * 10.8, .4, -14, 6, 6, 2, 20, s * 14, slab(2));
            Litter.plate(chest, out, s * 8.6, 4, -6, 8, 6, 2, 14, s * -8, slab(4));
            Litter.plate(hips, out, s * 7.6, 2, 1, 10, 9, 2, 14, s * -12, slab(3));
            Litter.plate(hips, out, s * 8.8, 1, 3, 6, 5, 2, 18, s * -6, slab(6));
            Litter.plate(waist, out, s * 5, 1, -8, 7, 6, 2, 18, s * 6, slab(5));
            // Every joint of the neck has its own little pair of wings.
            for (int i = 0; i < 10; i++) {
                double w = (i < 3 ? 7 : i < 7 ? 6 : 5) / 2.0;
                Litter.plate(neck[i], out, s * (w + 1), .4, -1.6, 4, i < 5 ? 5 : 4, 1, 24, s * 14, slab(i));
            }
            for (int i = 0; i < 7; i++) Litter.plate(tail[i], out, s * ((i < 2 ? 6 : i < 5 ? 5 : 4) / 2.0 + 1), .4, 2, 4, 4 - i / 3, 1, 22, s * -14, slab(i));
            // Knuckles and shin plates.
            Model.Bone thigh = legs[s < 0 ? 2 : 3].upper, shin = legs[s < 0 ? 2 : 3].lower;
            Litter.shingles(thigh, out, 0, 1, s * 3, 8, 2, 3, 4.4, 6, 11 + s, Dirge::slab);
            Litter.shingles(thigh, Paint.NORTH, 0, 0, -5, 6, 1, 3, 4.6, 6, 15 + s, Dirge::slab);
            Litter.shingles(shin, Paint.NORTH, 0, 1, -2.4, 5, 1, 3, 4.4, 6, 19 + s, Dirge::slab);
            // On his wings, where he leans on them: more plates, and rags.
            Model.Bone fore = wings[s < 0 ? 0 : 1].fore;
            for (int i = 0; i < 4; i++) Litter.plate(fore, Paint.NORTH, s * (7 + i * 6), .5 + i % 2, -3, 6, 5, 1, 12, i * 5 - 8, slab(i * 3 + 1));
            fore.box(s * 21 - 3, -9, -3.4, 7, 9, 1, tatters(HIDE, 90 + s)).box(s * 13 - 2, -3, -3.6, 3, 6, 7, tatters(WEED, 94 + s));
        }
        // They put a collar on him, and locked it, and dropped the key in the sea. He went after the key.
        neck[1].box(-5, -5, -5, 10, 10, 2, near((f, x, y, z, u, v, w, h) -> f == Paint.UP || v == 0 ? CHAIN[3] : (u + v) % 3 == 0 ? CHAIN[4] : CHAIN[1], WORN, CHAIN));
        Litter.lock(neck[1], 0, -5.6, -4, 7, BRONZE);
        Litter.chain(chest, -9.5, -2, -21, 5, .3, CHAIN);
        Litter.chain(chest, 10.5, -1, -8, 4, -.2, CHAIN);
        Litter.chain(neck[5], 3, -2, -3, 3, .2, CHAIN);
        Litter.sword(chest, v(9, -8, -18), v(1, .5, -.55), 7, 0x3A4F78);
        Litter.sword(chest, v(-10, -5, -11), v(-1, .7, .2), 6, 0x2E5A3A);
        Litter.sword(hips, v(3, 5, 4), v(.4, 1, .2), 7, 0x7A2430);
        Litter.spear(chest, v(-4, 6, -10), v(-.5, 1, .3), 11, 0x3A4A6A);
        Litter.arrow(neck[2], v(3, 1, -3), v(1, .6, .2), 7, 0xCFC8B4);
        Litter.arrow(neck[6], v(-3, 1, -3), v(-1, .5, -.2), 6, 0xCFC8B4);
        Litter.arrow(waist, v(3, 2, -9), v(.8, 1, .3), 7, 0x6B7FA8);
        Litter.arrow(legs[2].upper, v(-3, -4, -2), v(-1, .4, -.3), 6, 0xCFC8B4);
        // Somebody has been lighting candles for him. On him.
        double[][] stubs = {{-6, 5, -18, 3}, {6.6, 5, -15, 4}, {4.4, 6, -11, 2}, {-5, 6.4, -9, 3}};
        for (double[] c : stubs) Litter.stub(chest, c[0], c[1], c[2], (int) c[3], WAX);
        Litter.stub(hips, -4.6, 5, 0, 3, WAX);
        for (int i = 0; i < 4; i++) Litter.sprig(i < 2 ? chest : hips, i % 2 == 0 ? 3.6 : -3.4, 5.6, i < 2 ? -20 + i * 13 : i * 3 - 6, 5, 4, WEED, i);
        Litter.flower(head, Paint.UP, 4.6, 6.4, 0, 0xDDE4EC);
        Paint drop = plain(glow(0xFFB02E, 150));
        leak(jaw, 2.4, -2.6, -20, drop);
        leak(jaw, -2.6, -2.6, -12, drop);
        leak(head, -2, -4, -27, drop);
        leak(chest, 0, -19, -20, drop);
        leak(chest, 7, -14, -14, drop);
        leak(chest, -7, -14, -18, drop);
        leak(neck[4], 0, -3, -3, drop);
        gilt = head.bone("gilt", 0, 0, 0);
        for (int s = -1; s <= 1; s += 2) gilt.over(s < 0 ? -5.8 : 3.8, 1.9, -14.9, 2, 2, 1, .2, plain(glow(0xFFB02E, 240))).over(s < 0 ? -4.8 : 3.8, 1.9, -15.1, 1, 1, 1, .2, plain(glow(0xFFE9A0, 254))).over(s < 0 ? -7 : 6, 2, -12.6, 1, 2, 2, .2, plain(glow(0xFFB02E, 240)));
    }

    private void spine(Model.Bone b, double z, double y, int high, int long_) {
        b.box(-1, y - 1, z - 2, 2, high, 3, -24, 0, 0, horn(PALE, 1, (int) Math.floor(y - 1), high, true));
    }

    private void leg(int i) {
        int s = i == 2 ? -1 : 1;
        String n = "B" + (s < 0 ? "L" : "R");
        Model.Bone up = hips.bone("thigh" + n, s * 6.5, -1, 1);
        up.box(-3, -13, -5, 6, 17, 9, skin(0)).box(-2, -17, -2, 4, 6, 4, BONE);
        Model.Bone low = up.bone("shin" + n, 0, -16, 0).box(-2, -16, -2, 4, 17, 4, BONE).box(-2.5, -9, -1, 5, 9, 5, skin(0)).box(-2.5, -2, -3, 5, 5, 5, BONE);
        Model.Bone heel = low.bone("heel" + n, 0, -16, 0).box(-1.5, -10, -1.5, 3, 11, 3, BONE).box(-2, -2, -2, 4, 4, 5, BONE);
        Model.Bone toe = heel.bone("foot" + n, 0, -10, 0).box(-2.5, 0, -3, 5, 4, 6, skin(0));
        for (int t = -1; t <= 1; t++) toe.box(t * 3 - 1, 0, -10 + Math.abs(t), 2, 2, 8, 0, -t * 16, 0, BONE).box(t * 4.7 - .5, 0, -14 + Math.abs(t) * 1.5, 1, 2, 5, 10, -t * 16, 0, plain(HIDE[0]));
        toe.box(-1, 0, 2, 2, 2, 6, BONE);
        legs[i] = new Limb(up, low, heel, toe, s * 9, 19, -1, .3f, 32);
    }

    private void head() {
        head = neck[9].bone("head", 0, 0, -6);
        headY = 47;
        headZ = -52;
        jawLong = 26;
        jawDeep = 6;
        Paint socket = plain(0xFF0B0F13);
        head.box(-5, -3, -11, 10, 9, 12, BONE).box(-3.5, -2, -18, 7, 4, 8, BONE).box(-3, -2, -26, 6, 3, 9, BONE).box(-2.5, -4, -29, 5, 5, 4, BONE);
        // Cheekbones standing clear of the skull, and a ridge down the nose.
        head.box(-7, -3, -12, 3, 3, 10, BONE).box(4, -3, -12, 3, 3, 10, BONE).box(-1, .4, -26, 2, 2, 14, BONE);
        // The hole where his nose was, split down the middle.
        head.box(-2, -1.6, -29.4, 4, 2, 2, socket).box(-1.4, .4, -29.3, 1, 1, 2, socket).box(.4, .4, -29.3, 1, 1, 2, socket).box(-.5, -2, -29.7, 1, 3, 1, BONE);
        for (int s = -1; s <= 1; s += 2) {
            head.box(s < 0 ? -6.6 : 2.6, 1, -14.4, 4, 4, 7, socket).box(s < 0 ? -7.8 : 1.8, 4.6, -15.6, 6, 2, 9, 9, 0, s * 14, BONE);
            head.box(s < 0 ? -5.8 : 3.8, 1.9, -14.9, 2, 2, 1, plain(glow(COLD, 235))).box(s < 0 ? -4.8 : 3.8, 1.9, -15.1, 1, 1, 1, plain(glow(WHITE, 254)));
            head.box(s < 0 ? -7 : 6, 2, -12.6, 1, 2, 2, plain(glow(COLD, 235)));
            head.box(s < 0 ? -3.2 : 2.2, -.8, -25.5, 1, 1, 3, socket);
            double[] a = stick(head, v(s * 4, 4, -1), v(s * .5, .35, 1), 10, 3, horn(PALE, 1, -5, 10, true));
            stick(head, a, v(s * .3, .9, 1), 7, 2, horn(PALE, 1, -4, 7, true));
            stick(head, v(s * 5, -1, 0), v(s * .7, -.1, 1), 7, 2, horn(PALE, 1, -4, 7, true));
            double[] z = {-28.4, -26, -24, -21.6, -19.6, -17.4, -15, -13};
            int[] l = {5, 2, 4, 3, 5, 2, 3, 2};
            for (int i = 0; i < z.length; i++) head.box(s * (i == 0 ? 2 : i < 5 ? 2.6 : 3.5) - .5, (i == 0 ? -4 : -2) - l[i] + .5, z[i], 1, l[i], 1, plain(PALE[i % 2 == 0 ? 5 : 4]));
        }
        jaw = head.bone("jaw", 0, -3, -2);
        jaw.box(-5, -2.5, -10, 2, 4, 11, BONE).box(3, -2.5, -10, 2, 4, 11, BONE).box(-3.6, -2.6, -22, 2, 2, 13, BONE).box(1.6, -2.6, -22, 2, 2, 13, BONE).box(-2.5, -3, -25, 5, 3, 4, BONE);
        jaw.box(-2, -1.6, -20, 4, 1, 16, tatters(HIDE, 60));
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) jaw.box(s * (i < 2 ? 1.9 : 2.7) - .5, -1, -24.4 + i * 2.6, 1, i == 1 ? 5 : i % 2 == 0 ? 3 : 2, 1, plain(PALE[4 + i % 2]));
        jaw.box(-.5, -11, -22, 1, 9, 14, tatters(WEED, 70)).box(-3, -9, -14, 1, 7, 8, tatters(WEED, 71)).box(2, -9, -16, 1, 7, 9, tatters(WEED, 72));
        head.bone("mouth", 0, -3, -28);
        // Candles, their wax run down over his brow and one side of his nose.
        candles(candles = head.bone("candles", 0, 6, -5), flames);
    }

    private static void candles(Model.Bone candles, Model.Bone[] flames) {
        Paint run = (f, x, y, z, u, v, w, h) -> f == Paint.UP ? of(WAX, 2 + (pick(x, z, 4) & 1)) : v >= h - pick(along(f, x, z), 2, 5) % (h + 1) ? 0 : of(WAX, v == 0 ? 3 : 1 + (wrap(along(f, x, z), 2)));
        candles.box(-5.2, -4, -6.2, 10, 5, 11, run).box(-2.6, -4, -13, 5, 3, 8, run).box(-1.5, -5.2, -19, 3, 2, 7, run);
        double[][] at = {{-3, -3, 8, 2}, {1, 1, 11, 2}, {3.4, -4, 6, 2}, {-.6, -7, 5, 2}, {-4, 2, 5, 2}, {-1.4, -11, 4, 2}, {.4, -16, 3, 1}};
        for (int i = 0; i < at.length; i++) {
            int high = (int) at[i][2], thick = (int) at[i][3];
            double x = at[i][0], z = at[i][1];
            candles.box(x - thick / 2.0, i > 4 ? -2 : 0, z - thick / 2.0, thick, high, thick, (f, px, y, pz, u, v, w, h) -> v == 0 ? WAX[3] : of(WAX, 2 - (v > h - 2 ? 1 : 0) - (u == w - 1 ? 1 : 0)));
            flames[i] = candles.bone("flame" + (i + 1), x, (i > 4 ? -2 : 0) + high, z).box(-.5, 0, -.5, 1, 1, 1, plain(glow(0xE8781C, 220))).box(-1, .8, -1, 2, 2, 2, plain(glow(FLAME, 250))).box(-.5, 2.6, -.5, 1, 2, 1, plain(glow(TIP, 254)));
        }
    }

    private void wing(int i) {
        int s = i == 0 ? -1 : 1;
        Wing w = wings[i] = new Wing(s, chest, hips, 8, 3, -14, 25, 32, new double[]{40, 36, 32, 27}, new double[]{42, 36, 28, 18}, new double[]{-24, 22, 2, -24, -52, -84}, new double[]{-62, 118, -78, -88, -98, -110});
        w.foldLift = 60;
        w.foldSweep = -8;
        w.knuckle = 5;
        w.seam(8, 2, 0, 6, 1, 5);
        w.skin(model, (bay, across, along, u, v) -> {
            // Rotten through between the bones, and in ribbons at the edge.
            int strip = (int) (across * 9), torn = pick(strip, bay, 5) % 7;
            double edge = 1 - .15 * Math.sin(across * Math.PI) - torn * .035;
            if (along > edge) return 0;
            double hx = across - .3 - .4 * (pick(bay, 1, 8) % 10) / 10.0, hy = along - .62;
            if (hx * hx * 3 + hy * hy < .012 || pick(u / 3, v / 4, bay + 60) % 31 == 0 && along > .4) return 0;
            int i2 = along > edge - .05 ? 0 : (u + v / 3) % 7 == 0 ? 3 : 1 + (pick(u / 4, v / 6, bay) % 4 == 0 ? 1 : 0);
            if (across < .05 || across > .95) i2 = 4;
            return of(HIDE, i2);
        });
        w.arm.box(s < 0 ? -25 : -1, -2.5, -2.5, 26, 5, 5, BONE).box(s < 0 ? -16 : -2, -3.5, -3.5, 18, 6, 7, skin(0)).box(s < 0 ? -27 : 22, -3, -3, 5, 6, 6, BONE);
        w.fore.box(s < 0 ? -32 : 0, -1.5, -2.5, 32, 3, 3, BONE).box(s < 0 ? -31 : 1, -1, .5, 30, 2, 2, BONE).box(s < 0 ? -34 : 29, -2.5, -2.5, 5, 5, 5, BONE);
        // The hooked thumb and two short fingers he walks on.
        w.fore.box(s < 0 ? -40 : 32, -1, -4, 8, 3, 3, 0, 0, s * -14, BONE).box(s < 0 ? -39 : 32, -1, 0, 7, 3, 3, 0, s * -24, s * -14, BONE).box(s < 0 ? -42 : 38, 0, -4, 4, 2, 2, 0, 0, s * -30, plain(HIDE[0]));
        int[] near = {40, 36, 32, 27}, far = {42, 36, 28, 18};
        for (int f = 0; f < 4; f++) {
            w.near[f].box(s < 0 ? -near[f] : 0, -1, -1, near[f], 2, 2, BONE).box(s < 0 ? -near[f] - 1 : near[f] - 2, -1.5, -1.5, 3, 3, 3, BONE);
            w.far[f].box(s < 0 ? -far[f] : 0, -.5, -.5, far[f], 1, 1, BONE);
        }
        legs[i] = new Limb(s * 21, -16, 25, 32);
    }

    /** The candles come off all in one, on the wax they stand in, and still alight. */
    private static Model crown() {
        Model m = new Model("dirge_candles", 8);
        m.fine = 2;
        candles(m.root("candles", 0, 4, 6), new Model.Bone[7]);
        return m.done();
    }

    /** The end of a wing: the long bones with a rag between them. */
    private static Model tip(int s) {
        Model m = new Model(s < 0 ? "dirge_wingtipL" : "dirge_wingtipR", 8);
        m.fine = 2;
        Model.Bone b = m.root("tip", 0, 1, 0);
        for (int f = 0; f < 3; f++) {
            int l = 40 - f * 7;
            b.box(s < 0 ? -l : 0, 0, -.5, l, 1, 1, 0, s * f * 16, 0, BONE).box(s < 0 ? -2 : -1, -.5, -1 + f, 3, 3, 3, BONE);
        }
        b.box(s < 0 ? -30 : 2, .4, 0, 28, 1, 14, 0, s * 12, 0, tatters(HIDE, 80));
        return m.done();
    }

    private static final Part[] PARTS = {
            new Part("candles", "candles", -6, -5, -20, 6, 16, 6, 1.5, .10, crown()), new Part("wingtipL", "tip1L", -42, -3, -3, 0, 3, 10, 1, .08, tip(-1)), new Part("wingtipR", "tip1R", 0, -3, -3, 42, 3, 10, 1, .08, tip(1)),
            new Part("head", "head", -7, -7, -29, 7, 7, 2, 1.4, 0, null), new Part("light", "core", -8, -9, -11, 8, 8, 11, 2, 0, null),
            new Part("body", "body", -11, -20, -27, 11, 9, 3, 1, 0, null), new Part("waist", "waist", -5, -6, -15, 5, 6, 2, 1, 0, null), new Part("hips", "hips", -8, -8, -7, 8, 7, 9, 1, 0, null),
            new Part("neck", "neck2", -4, -4, -12, 4, 5, 6, 1, 0, null), new Part("neck", "neck5", -4, -4, -12, 4, 5, 6, 1, 0, null), new Part("neck", "neck8", -4, -4, -12, 4, 5, 6, 1, 0, null),
            new Part("wing", "wingL", -27, -4, -4, 1, 4, 4, .8, 0, null), new Part("wing", "wingR", -1, -4, -4, 27, 4, 4, .8, 0, null), new Part("wing", "elbowL", -38, -4, -4, 1, 4, 4, .8, 0, null), new Part("wing", "elbowR", -1, -4, -4, 38, 4, 4, .8, 0, null),
            new Part("leg", "thighBL", -4, -17, -5, 4, 4, 5, .8, 0, null), new Part("leg", "thighBR", -4, -17, -5, 4, 4, 5, .8, 0, null), new Part("leg", "shinBL", -3, -24, -4, 3, 2, 4, .8, 0, null), new Part("leg", "shinBR", -3, -24, -4, 3, 2, 4, .8, 0, null),
            new Part("tail", "tail3", -4, -4, -6, 4, 5, 13, .7, 0, null), new Part("tail", "tail7", -3, -3, -6, 3, 4, 13, .7, 0, null), new Part("tail", "tail11", -2, -6, -6, 2, 9, 14, .7, 0, null)};

    @Override
    public Part[] parts() {
        return PARTS;
    }
}
