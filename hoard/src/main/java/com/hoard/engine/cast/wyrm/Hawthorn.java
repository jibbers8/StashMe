package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Hide.*;
import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * She keeps the spring. Bark for scales, thorns for spines, a winter tree on her head and, down her back, the only green thing left in the
 * wood. Eight pixels to a block; about twenty blocks from her nose to the end of her tail.
 */
public final class Hawthorn extends Beast {
    static final int[] BARK = ramp(0x261D19, 0x43342A, 0x65503C, 0x89704F, 0xAC9167, 0xD0B88B);
    static final int[] MOSS = ramp(0x22300F, 0x364A16, 0x506B1E, 0x71902B, 0x9AB53F, 0xC6D868);
    static final int[] BIRCH = ramp(0x5C4C3F, 0x7F6C57, 0xA38E72, 0xC6B18F, 0xDFCFB0);
    static final int[] WOOD = ramp(0x4A3A31, 0x6E5949, 0x958069, 0xBCA98C, 0xDCCDB0);
    static final int[] THORN = ramp(0x2A1A1C, 0x4B2A2A, 0x7A4438, 0xB57A54, 0xE6BE8C);
    static final int[] MAY = ramp(0xB8607E, 0xE08FA6, 0xF6C3CE, 0xFFE9E8, 0xFFFFFF);
    static final int[] SPROUT = ramp(0x2C5A1C, 0x468A26, 0x6CB534, 0x9BD94E, 0xD4F589);
    static final int HAW = 0xFFB3202A, EYE = 0xE0C8FF5A, PUPIL = 0xFF101408;

    private final Model.Bone[] lids = new Model.Bone[2], antlers = new Model.Bone[2], blooms = new Model.Bone[9];

    public Hawthorn() {
        super(new Model("hawthorn", 8));
        model.fine = 2;
        build();
        base[NAPE] = 30;
        base[THROAT] = 22;
        base[HP] = -6;
        base[TP] = -14;
        base[TCP] = 30;
        gaits = new Gait[]{
                new Gait(.8, 2.6, .26, .5, .10, 2.4, 4, .25, .75, 0, .5),
                new Gait(3.2, 4.4, .34, .8, .16, 3, 5, .22, .72, 0, .5),
                new Gait(7, 6.5, .5, 1.1, .3, 2, 4, 0, .5, .5, 0),
                new Gait(14, 9.5, .62, 1.5, .6, 1.5, 2, .5, .62, 0, .12)};
        slack = 5;
        stepTime = .55f;
        tailQuick = 5.5f;
        tailDamp = .5f;
        chin = 8;
        nose = 27;
        made();
        acting();
    }

    /** Asleep, curled round herself with her chin on the ground: the same strings at the start of waking. */
    private static final double[] CURLED = {BY, -1.95, BEND, 26, YAW, 8, ROLL, 5, PITCH, -2, HX, -3.6, HY, -4.7, HZ, 1.6, HW, 62, HP, 4, HR, 9, NAPE, -34, THROAT, -26, LID, 1, TP, -6, TCP, -16, TCW, 175, OPEN2, .3, LIFT2, -34, foot(FL, FW), 1, foot(FL, FX), -.5, foot(FL, FZ), -1.2,
            foot(FR, FW), 1, foot(FR, FX), -.6, foot(FR, FZ), -1.4, foot(BL, FW), 1, foot(BL, FZ), -1, foot(BR, FW), 1, foot(BR, FZ), -1};

    /**
     * What she does, and how to be somewhere else.
     * bite: a step to either side while her head is drawn back. clawL, clawR: the wing goes up on the side it comes from; it lands seven ahead
     * of her, so go to the other side. After either, and after most things, her head is down where it can be hit for a second. tail: jump it as it comes round, or be in front of her. stomp: get out of eight blocks while
     * she is up, or jump as she lands. uproot: the tree goes where her head points at 1.6; walk across it. roots: keep moving. breath:
     * it goes from her left to her right, so go in at her left once it has gone by, or get behind her. gore after the charge: go sideways late, and
     * hit her while she skids.
     */
    private void acting() {
        sleep = new Track(null).key(0, CURLED);
        // One eye. Then the head, with half the wood hanging off it. Then all the rest of her, back end first.
        act("wake", 5.6, 7.4, 8.6, 0, 0).key(0, CURLED).key(.9, LID, 1).key(1.5, LID, .55).key(2.0, LID, .5, HW, 62, HX, -3.6, HY, -4.7, HP, 4, HR, 9).ease(2.2, LID, 0).key(2.9, HW, 30, HY, -4.3, HR, -4, HX, -3.2, TCW, 175)
                .key(3.7, HY, -1.6, HX, -1.6, HW, 6, HP, -8, HR, 10, BY, -1.95, BEND, 26, HZ, 1.4, NAPE, 0, THROAT, 0, OPEN2, .3, LIFT2, -34, PITCH, -2, ROLL, 5).key(4.2, HR, -7).key(4.6, BY, -1.5, PITCH, -9, BEND, 12, HR, 3, OPEN2, .45, LIFT2, 6, foot(BL, FZ), -.4, foot(BR, FZ), -.4)
                .key(5.2, BY, -.5, PITCH, -13, YAW, 2, TCW, 60, HY, -.8, HP, -4, foot(FL, FX), 0, foot(FL, FZ), -.6, foot(FR, FX), 0, foot(FR, FZ), -.6).key(5.7, BY, .35, PITCH, 7, BEND, 0, YAW, 0, ROLL, 0, HY, 2.6, HZ, 1.8, HP, 24, HX, 0, HW, 0, HR, 0, LUNG, 3, OPEN2, .8, LIFT2, 26, JAW, 8, TCW, 0, TP, 12, TCP, 20)
                .slam(6.0, HP, -4, HY, .4, HZ, -1.4, JAW, 52, PITCH, -3, BY, -.2, LIFT2, 12, LUNG, 2).key(6.4, HR, 7, JAW, 48).key(6.8, HR, -7, JAW, 54).key(7.2, HR, 5, JAW, 44, LUNG, 0).rest(8.4).cue(2.2, "eye", "head", 1).cue(4.6, "rise", "body", 1.5).cue(5.7, "breathe", "mouth", 2).cue(6.0, "roar", "mouth", 3);
        act("bite", .9, 1.04, 2.6, 9.6, 40).key(.35, BZ, .5, HZ, 1.2, HY, .5, HP, 4, JAW, 6, PITCH, 1, OPEN2, .3).key(.72, BZ, 1.1, HZ, 2.0, HY, 1.0, HP, 9, JAW, 30, ARCH, 7, HR, 8, LID, -.1, OPEN2, .9, LIFT2, 40, BENT2, 12, TWIRL2, 58).key(.8, JAW, 40, HZ, 2.1, LIFT2, 47).slam(.95, BZ, -1.8, HZ, -1.0, HY, -2.5, HP, -9, JAW, 46, ARCH, -9, PITCH, -5, HR, -6, BY, -.4, LIFT2, -8, OPEN2, .6, TWIRL2, 20)
                .slam(1.02, JAW, 0).key(1.2, HR, 16, HZ, -.2, JAW, 0, BZ, -1.5, HY, -2.2).key(1.32, HR, -14).key(1.45, HR, 8, JAW, 4, HP, -6);
        spent("bite", 1.6, 2.1, 2.55, -1.2, -4, -.55, -2.3, .1).cue(1.02, "snap", "mouth", 1.5);
        // Half up on her back legs with that wing thrown over her, and then the paw comes down well out in front, where somebody is.
        Track claw = act("clawL", .95, 1.12, 2.5, 8.5, 60).key(.3, BY, -.4, BZ, .3, HY, -.4, ROLL, -3, OPEN, .5, LIFT, 20)
                .key(.72, PITCH, 21, BY, .3, BZ, -.1, ROLL, -9, YAW, 7, BEND, 6, TWIST, -6, HY, .5, HX, .8, HZ, 1.0, HP, -4, HR, 13, JAW, 16, OPEN, 1, LIFT, 52, BENT, 16, SWEEP, -4, TWIRL, 62, TCW, -60, foot(FL, FW), 1, foot(FL, FX), -1.5, foot(FL, FY), 5.2, foot(FL, FZ), -1.5, foot(FL, FP), 40)
                .key(.82, foot(FL, FY), 5.5, LIFT, 56, PITCH, 22).slam(.99, foot(FL, FX), .1, foot(FL, FY), 0, foot(FL, FZ), -5.2, foot(FL, FP), -6, PITCH, -8, BY, -.85, BZ, -2.4, YAW, -3, BEND, -3, TWIST, 5, ROLL, 6, HY, -1.6, HX, .9, HZ, 1.6, HP, -8, HR, -9, JAW, 30, LIFT, -20, BENT, -6, SWEEP, 16, TWIRL, 25)
                .ease(1.2, foot(FL, FX), 1.3, foot(FL, FZ), -4.8, YAW, -8, BEND, -6, HX, .5, HY, -1.9, HZ, 1.9, JAW, 8, TCW, 60, OPEN, .8, LIFT, -12).key(1.4, HX, 0, HR, 5, foot(FL, FX), 1.2, foot(FL, FP), 0).key(1.9, BZ, -2.1, BY, -.8, PITCH, -7, YAW, -6, BEND, -5, TWIST, 3, HY, -1.9, HZ, 1.7, HP, -7, JAW, 16, LUNG, 1.5, HR, -3, foot(FL, FX), 1.1, foot(FL, FZ), -4.6, OPEN, .6, LIFT, -12, ROLL, 4)
                .key(2.2, foot(FL, FY), .9, foot(FL, FZ), -2.4, foot(FL, FX), .5).key(2.4, foot(FL, FY), 0, foot(FL, FZ), -.2, foot(FL, FX), 0).rest(2.45).cue(.98, "swipe", "footFL", 2).cue(.99, "slam", "footFL", 2.2).cue(2.4, "step", "footFL", 1.3);
        act("clawR", .95, 1.12, 2.5, 8.5, 60).mirror(claw);
        act("tail", .95, 1.35, 2.2, 9.5, 200).key(.4, HW, 60, HX, -1.8, HZ, 1.6, HY, .3, BEND, 16, LID, 0).key(.85, TW, -58, TCW, -70, TP, 6, YAW, 14, BEND, 20, HW, 105, HX, -3.0, HZ, 2.6, BY, -.5, ROLL, 5, QUICK, 3, HR, -8, JAW, 10).slam(1.12, TW, 60, TCW, 110, YAW, -20, BEND, -6, QUICK, 9, ROLL, -6, TP, -4)
                .ease(1.4, TW, 84, TCW, 170, YAW, -26, HW, 70, HX, -1.4, HZ, 1.2).key(1.65, QUICK, 3, HW, 30).rest(2.15).cue(1.1, "sweep", "tail8", 2);
        act("stomp", 1.12, 1.3, 2.9, 8, 360).key(.3, BY, -.6, PITCH, -5, HY, -1.2, HZ, .4, HP, -6, OPEN2, .1).key(.95, PITCH, 44, BY, .55, BZ, .7, ARCH, 8, HP, -22, HY, -.7, HZ, .9, JAW, 34, OPEN2, 1, LIFT2, 40, BENT2, 14, TWIRL2, 60, TP, 22, TCP, 40, foot(FL, FW), 1, foot(FL, FY), 3.9, foot(FL, FZ), -.8, foot(FL, FP), 45,
                foot(FR, FW), 1, foot(FR, FY), 3.3, foot(FR, FZ), -.5, foot(FR, FP), 55, LUNG, 2).key(1.0, PITCH, 45).slam(1.16, PITCH, -8, BY, -.9, BZ, -.5, ARCH, -8, HP, -14, HY, -2.4, HZ, -.2, JAW, 20, LIFT2, -18, TWIRL2, 10, foot(FL, FY), 0, foot(FL, FZ), -.7, foot(FL, FP), 0, foot(FR, FY), 0, foot(FR, FZ), -.7, foot(FR, FP), 0, LUNG, 0, TP, 0)
                .key(1.35, BY, -.5, PITCH, -4, LIFT2, 4, OPEN2, .9).key(1.7, HY, -2.0, HP, -8, JAW, 14, BY, -.6, OPEN2, .6, LIFT2, -8, HZ, -.1, LUNG, 1.5);
        spent("stomp", 1.95, 2.35, 2.85, -.4, -4, -.6, -2.1, 0).cue(1.14, "slam", "footFL", 4).cue(1.14, "slam", "footFR", 4).cue(.95, "roar", "mouth", 1.5);
        // Down for it, a wrench each way until the roots let go, and round.
        act("uproot", 1.62, 1.75, 2.6, 30, 30).key(.4, HX, -2.2, HY, -3.4, HZ, .6, HW, 48, HP, -14, JAW, 46, BEND, 14, BY, -.5).slam(.56, JAW, 14, HX, -2.4, HP, -18).key(.72, HR, 14, HY, -3.2).key(.86, HR, -12, HY, -2.9, BY, -.2).key(1.0, HR, 12, HY, -2.7).ease(1.14, HY, -.2, HR, -6, BY, .2, PITCH, 5, HP, 6)
                .key(1.42, HX, -3.0, HW, 74, HY, .4, HZ, 2.0, BEND, 24, YAW, 10, HR, 14, HP, 12, foot(FL, FW), 0).slam(1.64, HX, 1.4, HW, -30, HY, .2, HZ, -.6, BEND, -14, YAW, -10, HR, -16, JAW, 40, HP, 8, PITCH, -3).key(1.95, HX, 1.8, HW, -36, JAW, 8).rest(2.55)
                .cue(.56, "crunch", "mouth", 1.5).cue(1.14, "uproot", "mouth", 2.5).cue(1.62, "throw", "mouth", 2);
        // Both front feet driven into the ground, and held there while the thorns come up somewhere else.
        Track roots = act("roots", 1.1, 2.6, 3.5, 24, 360).key(.5, PITCH, 24, BY, .2, HY, -.3, HP, -14, JAW, 14, foot(FL, FW), 1, foot(FL, FY), 2.6, foot(FL, FZ), -.6, foot(FL, FP), 40, foot(FR, FW), 1, foot(FR, FY), 2.4, foot(FR, FZ), -.6, foot(FR, FP), 40, OPEN2, .5, LIFT2, 24)
                .slam(.78, PITCH, -12, BY, -.9, foot(FL, FY), -.5, foot(FR, FY), -.5, foot(FL, FP), 20, foot(FR, FP), 20, HY, -3.6, HP, -20, HZ, .6, OPEN2, .2, LIFT2, -6).key(1.1, BY, -1.2, JAW, 30, LUNG, 1.5, SHINE, .8);
        for (int i = 0; i < 14; i++) roots.key(1.2 + i * .1, HR, i % 2 == 0 ? 3 : -3, BX, i % 2 == 0 ? .04 : -.04);
        roots.key(2.7, BY, -1.1, HY, -3.4, SHINE, .6).key(3.0, foot(FL, FY), .8, foot(FR, FY), 0).rest(3.45).cue(.77, "slam", "footFL", 2.5).cue(.77, "slam", "footFR", 2.5).cue(1.1, "roots", "body", 2);
        Track roar = act("roar", .85, 2.3, 3.1, 0, 0).cue(.12, "inhale", "mouth", 1).key(.4, HY, -.8, HZ, .8, HP, -12, BY, -.3).key(.78, HY, 1.9, HZ, 1.6, HP, 26, LUNG, 3, PITCH, 7, OPEN2, .7, LIFT2, 34, JAW, 10, BZ, .4).slam(.95, HP, 2, HY, .3, HZ, -1.0, JAW, 54, PITCH, -2, BZ, -.4, LIFT2, 18, OPEN2, 1, TCP, 50, LID, .2);
        for (int i = 0; i < 9; i++) roar.key(1.05 + i * .13, HR, i % 2 == 0 ? 6 : -6, JAW, i % 2 == 0 ? 50 : 56, LIFT2, i % 2 == 0 ? 20 : 15);
        roar.key(2.3, LUNG, 0, JAW, 30).rest(3.05).cue(.92, "roar", "mouth", 3);
        act("breath", 1.0, 2.7, 4.2, 11, 50).cue(.25, "inhale", "mouth", 1).key(.55, HY, 1.0, HZ, 1.2, HP, 18, LUNG, 2).key(.95, HY, 1.6, HZ, 2.0, HP, 24, LUNG, 4, JAW, 6, PITCH, 5, BZ, .6, HW, 26, EAR, 0, OPEN2, 1, LIFT2, 30, TWIRL2, 58).slam(1.12, HY, -2.2, HZ, -.4, HP, -8, JAW, 42, PITCH, -4, BZ, -.4, HW, 24, HX, -1.2).key(1.9, HW, 0, HX, 0, HY, -2.6, JAW, 46, LUNG, 2)
                .key(2.65, HW, -26, HX, 1.3, HY, -2.2, JAW, 40, LUNG, 0).key(3.0, HW, -4, HX, .2, JAW, 16);
        spent("breath", 3.1, 3.65, 4.15, -.4, -4, -.6, -2.3, 0).cue(1.05, "breath", "mouth", 2);
        act("gore", .3, .48, 1.3, 9.5, 36).key(.2, HP, -44, HY, -3.4, HZ, .6, BY, -.7, ARCH, -8, PITCH, -4).slam(.4, HP, 34, HY, 1.6, HZ, -.6, BY, .4, ARCH, 9, PITCH, 8, JAW, 18, HR, 10).key(.62, HR, -8, HP, 38).rest(1.25).cue(.38, "toss", "head", 2);
        act("skid", .1, .6, 2.0, 5, 90).ease(.18, BZ, .9, PITCH, 7, BY, -.8, HP, 12, HY, 1.4, HZ, 1.0, YAW, -16, BEND, -12, OPEN2, .9, LIFT2, 30, foot(FL, FW), 1, foot(FL, FZ), -1.6, foot(FR, FW), 1, foot(FR, FZ), -1.4, TP, 14, TCW, 90, HW, 20).key(.6, YAW, 12, BEND, 10, TCW, -110, BY, -.7, PITCH, -3, HW, 0, HY, -2.2, HP, -4, HZ, 0, JAW, 20, OPEN2, .7, LIFT2, 4).key(1.45, HY, -2.3, HP, -6, JAW, 14, BY, -.7, PITCH, -4, OPEN2, .5, LIFT2, -8, LUNG, 1.5, YAW, 0, BEND, 0).rest(1.95).cue(.12, "skid", "footFL", 2.5).cue(.3, "skid", "footFR", 2.5);
        act("reel", .1, .9, 2.0, 0, 0).ease(.16, HR, 46, HX, 1.8, HY, .6, HP, 14, ROLL, -9, BX, .7, JAW, 40, HW, -30, BEND, -12, LID, .7).key(.55, HR, 30, HY, -2.4, HX, 2.2, BY, -.8, ROLL, -12, OPEN2, .7, LIFT2, 24).key(.95, HR, -24, HX, -.8, HY, -1.6, ROLL, 5, JAW, 14).key(1.3, HR, 14, HX, .3, LID, .2).rest(1.95).cue(.05, "crack", "head", 2.5);
        pant(-.7, -4, -.4, -2.6, 0, 24, .8, 4);
        act("stare", .5, 2.5, 3, 0, 0).key(.8, HY, -2.0, HZ, -.4, HP, -4, HR, 10, BY, -.4, LID, .25, TCW, 60).key(2.0, HR, 12, HY, -2.1, HZ, -.5).rest(2.9);
        act("jump", .3, .4, 1, 0, 0).key(.2, BY, -.9, PITCH, 4).ease(.4, BY, .5, PITCH, 14).rest(.95);

        broken = new Track(null).key(0, BY, -1.75, PITCH, -8, ROLL, -5, HY, -4.6, HZ, .3, HX, .7, HP, -3, HR, -13, JAW, 16, LID, .55, OPEN2, .75, LIFT2, -34, BENT2, -14, TP, -16, TCP, -10, NAPE, -20, foot(FL, FW), 1, foot(FL, FX), -.9, foot(FL, FZ), -.7, foot(FR, FW), 1, foot(FR, FX), .9, foot(FR, FZ), .5)
                .key(.8, JAW, 24, HR, -11, BY, -1.62, HY, -4.5).key(1.6, JAW, 16, HR, -13, BY, -1.75, HY, -4.6).loop(0, 1.6);
        // Up, as far up as she has ever been. Then her front goes, then all of her, and she looks at the wood once more and puts her head down.
        dying = new Track(null).ease(.3, HY, 1.4, HP, 34, JAW, 50, HR, 14, OPEN2, 1, LIFT2, 44, PITCH, 12, LID, .1).key(.9, PITCH, 30, BY, .3, BZ, .6, HY, 1.0, HP, 40, HR, -12, LIFT2, 56, foot(FL, FW), 1, foot(FL, FY), 2.6, foot(FL, FP), 40, foot(FR, FW), 1, foot(FR, FY), 1.9, foot(FR, FP), 50)
                .key(1.5, HR, 10, PITCH, 28, JAW, 40).slam(2.0, PITCH, -13, BY, -1.2, foot(FL, FY), 0, foot(FL, FP), 0, foot(FL, FX), -.8, foot(FR, FY), 0, foot(FR, FP), 0, foot(FR, FX), .8, foot(FR, FZ), .8, HY, -2.4, HP, -20, JAW, 24, LIFT2, 6, BZ, -.2)
                .key(2.35, BY, -.95, HY, -1.6, HP, -4).key(2.9, BY, -1.2, ROLL, -3, HR, -8, HX, .6).key(3.6, BY, -1.95, PITCH, -2, ROLL, 9, OPEN2, .8, LIFT2, -36, BENT2, -10, HY, -2.0, HP, 6, HX, -.8, JAW, 10, LID, .45, TP, -20, TCP, -20)
                .key(4.5, HY, .2, HP, 26, HW, 22, HR, 4, LID, .1, JAW, 14, LUNG, 2).key(5.3, HY, -.2, HP, 22, HW, 24, LUNG, -1, JAW, 6).key(6.6, HY, -4.75, HP, 0, HW, 30, HX, -1.8, HZ, -.1, HR, 11, LID, 1, JAW, 3, NAPE, -26, THROAT, -10, TCW, 60, SHINE, -1).key(7.0, HY, -4.7, OWN, 0).key(8.6, OWN, 1)
                .cue(.1, "cry", "mouth", 3).cue(1.98, "slam", "footFL", 3).cue(3.55, "slam", "body", 4).cue(6.5, "slam", "head", 1.5).cue(7.0, "spring", "body", 5);
    }

    private Track sleep;

    @Override
    protected float lookFar() {
        return 75;
    }

    @Override
    protected void living(Kept k, Motion m, float[] c) {
        if (m.mood == Motion.SLEEP) {
            sleep.add(0, m.moodIn, c);
            float slow = (float) Math.sin(m.time * .8);
            c[LUNG] += slow * 1.6f;
            c[BY] += slow * .07f;
            c[HY] += slow * .03f;
            return;
        }
        if (m.dead > 6.5f) return;
        float t = m.time, still = 1 - k.going, idle = still * (m.act == null && m.dead < 0 ? 1 : 0) * (1 - m.broken);
        double breath = Math.sin(t * 1.5);
        c[LUNG] += (float) breath * .5f;
        c[BY] += (float) breath * .06f;
        c[HY] += (float) Math.sin(t * 1.5 - .7) * .12f * still;
        c[HX] += (float) Math.sin(t * .61 + 1) * .35f * idle;
        c[HR] += (float) Math.sin(t * .47) * 3 * idle;
        c[TCW] += (float) Math.sin(t * .7) * 40 + (float) Math.sin(t * .33 + 2) * 20;
        c[LID] += blink(t * .6f, m.seed);
        // When she means it she goes low, and the head hangs still while the rest of her moves.
        float hunt = m.alert * idle;
        c[HY] -= 2.3f * m.alert * (m.act == null ? 1 : 0) * (1 - m.broken);
        c[HP] -= 9 * hunt;
        c[HR] += (float) Math.sin(t * .8) * 7 * hunt;
        c[BY] -= .25f * hunt;
        c[LIFT] += (float) Math.sin(t * 1.5 - .4) * 1.2f;
        c[LIFT + WING] += (float) Math.sin(t * 1.5 - .4) * 1.2f;
    }

    @Override
    protected void going(Kept k, Motion m, float[] c) {
        super.going(k, m, c);
        // The charge: antlers first.
        float run = Math.max(0, Math.min(1, (k.speed - 7) / 4)) * (1 - k.air);
        if (run <= 0) return;
        // The back goes with the legs in the charge itself as well, only less: that is an act, and has something to say of its own.
        c[PITCH] += (float) Math.sin(k.gait * Math.PI * 2 + 1.2) * (m.act == null ? 7 : 3.5f) * run;
        if (m.act != null) return;
        c[HP] -= 34 * run;
        c[HY] -= 2.5f * run;
        c[HZ] -= .3f * run;
        c[BY] -= .3f * run;
        c[TP] += 16 * run;
        c[JAW] += 10 * run;
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        float shut = Math.max(.001f, Math.min(1, k.c[LID]));
        for (int i = 0; i < 2; i++) {
            p.set[lids[i].index * 9 + 7] = shut;
            if ((m.lost & 1 << i) != 0) p.grow(antlers[i].name, .001, .001, .001);
        }
        for (int i = 0; i < blooms.length; i++) {
            // One after another, up and past its size and back.
            float u = Math.max(0, Math.min(1, k.c[OWN] * 2.4f - i * .16f)), size = u <= 0 ? .001f : 1 + (u - 1) * (u - 1) * (2.7f * (u - 1) + 1.7f);
            int at = blooms[i].index * 9 + 6;
            p.set[at] = p.set[at + 1] = p.set[at + 2] = Math.max(.001f, size);
        }
    }

    // ---- paint

    /** Bark in overlapping scales, moss creeping down from the top, and pale smooth birch along the bottom. */
    private static Paint bark(int moss, int belly) {
        return new Bark(moss, belly);
    }

    private static final class Bark implements Paint {
        private final int moss, belly;

        Bark(int moss, int belly) {
            this.moss = moss;
            this.belly = belly;
        }

        @Override
        public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
        if (f == Paint.DOWN) return of(BIRCH, wrap(z, 4) == 0 ? 0 : 1 + (pick(x / 3, z / 4, 5) & 1));
        int a = along(f, x, z), b = f == Paint.UP ? x : y;
        if (f == Paint.UP && moss > 0) return moss(x, z);
        if (moss > 0) {
            int drip = moss + pick(Math.floorDiv(a, 2), 3, 7) % 5 - 2;
            if (v < drip) return v == drip - 1 ? of(MOSS, 1) : moss(a, y);
            if (v == drip) return of(BARK, 0);
        }
        if (v >= h - belly) {
            int r = v - h + belly;
            return r == 0 ? of(BIRCH, 1) : of(BIRCH, wrap(a, 5) == 0 ? 1 : 2 + (r == 1 ? 1 : 0));
        }
        int s = scale(a, b, 6, 5), row = Math.floorDiv(b, 5), shade = pick(Math.floorDiv(a + (row & 1) * 3, 6), row, 1) % 5;
        int i = 2 + s + (shade == 0 ? 1 : shade == 1 ? -1 : 0);
        if (v == 0) i++;
        if (v == h - 1) i--;
        return of(BARK, i);
        }

        /** From beside her: each scale is a plate of bark with its own ridges, there are knots and lichen, and the moss is made of moss. */
        @Override
        public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
            if (q != 2) return Paint.super.close(q, f, x, y, z, u, v, w, h);
            int a = along(f, x, z), b = f == Paint.UP || f == Paint.DOWN ? x : y;
            if (f == Paint.DOWN) return birch(x, z, v == 0 || v == h - 1);
            if (f == Paint.UP && moss > 0) return tuft(x, z);
            if (moss > 0) {
                // It hangs in strands, a few of them long.
                int strand = Math.floorDiv(a, 3), drip = moss * 2 + pick(strand, 3, 7) % 9 - 4 + (pick(strand, 9, 7) % 7 == 0 ? 6 : 0), in = wrap(a, 3);
                if (in != 1) drip--;
                if (v < drip) return v >= drip - 2 ? of(MOSS, in == 1 ? 2 : 1) : v > drip - 7 ? of(MOSS, in == 0 ? 3 : in == 1 ? 2 : 1) : tuft(a, y);
                if (v <= drip + 1) return of(BARK, 0);
            }
            if (v >= h - belly * 2) return v < h - belly * 2 + 2 ? of(BIRCH, v == h - belly * 2 ? 0 : 3) : birch(y, a, v == h - 1);
            return plate(a, b, (v < 2 ? 1 : 0) - (v >= h - 2 ? 1 : 0));
        }
    }

    /** The peeling pale underside: bands of it lifting at the edge, with the short dark marks a birch has. */
    private static int birch(int across, int along, boolean edge) {
        int band = Math.floorDiv(along, 9), in = wrap(along, 9), long_ = 3 + pick(band, 1, 41) % 5, mark = wrap(across + pick(band, 2, 41) % 13, 13);
        if (in == 0) return of(BIRCH, 0);
        if (in == 1) return of(BIRCH, 4);
        if (in == 4 + pick(band, 3, 41) % 3 && mark < long_) return of(BIRCH, mark == 0 || mark == long_ - 1 ? 1 : 0);
        return half(BIRCH, edge ? 1 : 3, (in == 8 ? -2 : 0) - (in > 5 ? 1 : 0) - pick(band, 4, 41) % 2);
    }

    /** One plate of bark after another, twelve small pixels by ten. */
    private static int plate(int a, int b, int light) {
        int row = Math.floorDiv(b, 10), shift = (row & 1) * 6, col = Math.floorDiv(a + shift, 12), in = wrap(a + shift, 12), down = 9 - wrap(b, 10), kind = pick(col, row, 1) % 10;
        // Its corners are broken off differently on each.
        int left = pick(col, row, 2) % 3, right = pick(col, row, 3) % 3;
        boolean below = down == 9 || down == 8 && (in <= left || in >= 11 - right) || down == 7 && (in == 0 || in == 11);
        if (below || in == 11 && down > 2) return open(a, b, 77, 2) && kind != 4 ? crack(BARK[0]) : BARK[0];
        int i = (kind < 2 ? 1 : kind < 4 ? -1 : 0) + light * 2;
        if (lichen(a, b) != 0) return lichen(a, b);
        if (kind == 7) {
            // A knot, where a branch was.
            int d = Math.max(Math.abs(in - 5), Math.abs(down - 4)) + (Math.abs(in - 5) == Math.abs(down - 4) ? 1 : 0);
            if (d < 4) return half(BARK, d == 0 ? 0 : d == 1 ? 1 : d == 2 ? 4 : 1, 0);
        }
        // Ridges down it, never quite straight and not all of them the whole way.
        int ridge = Math.floorDiv(in + (pick(col, row, down / 3 + 5) % 3 == 0 ? 1 : 0), 3), side = wrap(in + (pick(col, row, down / 3 + 5) % 3 == 0 ? 1 : 0), 3), from = pick(col + ridge, row, 11) % 4, to = 9 - pick(col, row + ridge, 13) % 4;
        if (down >= from && down <= to) i += side == 0 ? -3 : side == 1 ? 1 : 0;
        if (down == 0) i += 3;
        else if (down == 1) i += 1;
        else if (down == 7) i -= 1;
        return half(BARK, 2, i);
    }

    static final int[] LICHEN = ramp(0x5E6B58, 0x86937A, 0xADB79A, 0xD3D9BC);

    /** Round grey-green patches on the bark, pale at the rim and eaten away in the middle. Nothing if there is none here. */
    private static int lichen(int a, int b) {
        int ca = Math.floorDiv(a, 22), cb = Math.floorDiv(b, 17), k = pick(ca, cb, 51);
        if (k % 4 != 0) return 0;
        int x = wrap(a, 22) - 7 - k / 7 % 8, y = wrap(b, 17) - 6 - k / 57 % 5, big = 9 + k / 13 % 26, d = x * x + y * y + (pick(a, b, 52) % 3) * 4;
        if (d > big) return 0;
        if (d < big / 4 && k / 400 % 2 == 0) return 0;
        return of(LICHEN, d > big - 9 ? 3 : pick(a / 2, b / 2, 53) % 3 == 0 ? 1 : 2);
    }

    /** Moss as it is from close by: shoots, each with a light tip, growing over the ones below. */
    private static int tuft(int a, int b) {
        int row = Math.floorDiv(b, 5), shift = pick(row, 1, 61) % 5, one = Math.floorDiv(a + shift, 5), in = wrap(a + shift, 5), down = 4 - wrap(b, 5), kind = pick(one, row, 62) % 23, patch = pick(Math.floorDiv(a, 14), Math.floorDiv(b, 11), 63) % 4;
        int off = Math.abs(in - 2), i = off > down ? 0 : off == 0 ? down == 0 ? 7 : 5 : off == down ? 4 : 3;
        if (off > down && down > 1) i = 1;
        if (kind == 0 && down < 3 && off + Math.abs(down - 1) < 2) return off == 0 && down == 1 ? 0xFFFFD070 : glow(MAY[3], 70);
        return half(MOSS, 0, i + (patch == 0 ? 2 : patch == 1 ? -1 : 0) + 1);
    }

    /** Old wounds: straight gashes through the bark into the wood. Each is from here to there on the flank, along it and up it, in small pixels, and which side it is on. */
    private static Paint scarred(Paint under, int face, int[]... gashes) {
        return new Paint() {
            @Override
            public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
                return under.at(f, x, y, z, u, v, w, h);
            }

            @Override
            public int close(int q, int f, int x, int y, int z, int u, int v, int w, int h) {
                if (f == face)
                    for (int[] g : gashes) {
                        double dz = g[2] - g[0], dy = g[3] - g[1], l = Math.sqrt(dz * dz + dy * dy), t = ((z - g[0]) * dz + (y - g[1]) * dy) / l, off = ((y - g[1]) * dz - (z - g[0]) * dy) / l;
                        if (t < 0 || t > l) continue;
                        // Widest a third of the way along, where it went deepest, with splinters at the lip.
                        double wide = 1.7 * Math.sin(Math.PI * Math.pow(t / l, .7)) + .4, lip = wide + 1.2 + (pick((int) t / 3, g[0], 71) % 3 == 0 ? 1 : 0);
                        if (Math.abs(off) < wide) return off > wide - 1 ? of(WOOD, 0) : of(WOOD, off < -wide + 1.1 ? 4 : pick((int) t / 4, (int) off, 72) % 3 == 0 ? 2 : 3);
                        if (Math.abs(off) < lip) return BARK[off > 0 ? 5 : 0];
                    }
                return under.close(q, f, x, y, z, u, v, w, h);
            }
        };
    }

    private static int moss(int a, int b) {
        // Small round clumps, lit from above.
        int row = Math.floorDiv(b, 3), u = wrap(a + (row & 1) * 2, 4), v = 2 - wrap(b, 3), kind = pick(Math.floorDiv(a + (row & 1) * 2, 4), row, 3) % 7;
        int i = v == 0 ? u == 0 ? 2 : 3 : v == 1 ? u == 3 ? 1 : 2 : 1;
        if (kind == 0 && v < 2) i++;
        if (kind == 1) i--;
        if (kind == 2 && v == 0 && u == 1) return glow(MAY[2], 90);
        return of(MOSS, i);
    }

    /** One loose plate of bark: which one says how dark it is and whether anything grows on it. */
    private static Paint board(int which) {
        int shade = which % 7 == 0 ? 3 : which % 3, green = which / 7 % 4;
        return near((f, x, y, z, u, v, w, h) -> {
            if (f == Paint.DOWN) return BARK[0];
            if (f == Paint.UP) return green < 2 ? moss(x, z) : BARK[Math.min(5, shade + 2)];
            if (green == 0 && v < 1 + pick(u, which, 137) % 3) return moss(u, v + which);
            int crack = 1 + pick(which, 1, 139) % Math.max(1, w - 2);
            if (w > 3 && u == crack && v > h / 3 && v < h - 1) return BARK[0];
            return of(BARK, 1 + shade + (v == 0 ? 1 : 0) - (v == h - 1 ? 1 : 0) - (u == w - 1 ? 1 : 0));
        }, RIDGED, BARK, MOSS);
    }

    /** Pale boards for where she is birch. */
    private static Paint pale(int which) {
        return near((f, x, y, z, u, v, w, h) -> f == Paint.DOWN ? BIRCH[0] : of(BIRCH, (which % 3 == 0 ? 2 : 3) + (v == 0 || f == Paint.UP ? 1 : 0) - (v == h - 1 ? 2 : 0) - (wrap(u + which, 5) == 0 && v == 1 + which % 3 ? 3 : 0)), RIDGED, BIRCH);
    }

    /** Roots grow over her as over a stone. */
    private static void root(Model.Bone b, int thick, double... path) {
        Paint p = wood(BARK);
        for (int i = 0; i + 5 < path.length; i += 3) {
            double[] from = v(path[i], path[i + 1], path[i + 2]), way = v(path[i + 3] - path[i], path[i + 4] - path[i + 1], path[i + 5] - path[i + 2]);
            double l = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
            stick(b, from, way, l + thick * .4, Math.max(1, thick - i / 6), p);
        }
    }

    private static final int WHITE = 0xF4F0E6, BLUE = 0x8FA4F0, PINK = 0xF2A5B8, YELLOW = 0xF3D25A;

    /** Everything that has settled on her in all this time, and everything that was stuck into her. */
    private void overgrown() {
        // Her front: pale boards across the breast, with roots hanging down over them from the neck.
        Litter.shingles(chest, Paint.NORTH, 0, -1, -21, 19, 2, 3, 3.6, 5, 11, Hawthorn::pale);
        Litter.plate(chest, Paint.NORTH, 0, -13.4, -19.5, 10, 4, 2, 10, 2, pale(4));
        root(chest, 2, -6, 0, -21.5, -7.5, -5, -23, -5, -10, -22.4, -6.5, -14, -20.5);
        root(chest, 2, 5.5, 1, -21.5, 4, -4, -23, 7, -8, -23, 6, -12.5, -21);
        Litter.flower(chest, Paint.NORTH, -2, -6, -23.4, WHITE);
        Litter.flower(chest, Paint.NORTH, .6, -8.4, -23.4, WHITE);
        Litter.flower(chest, Paint.NORTH, 8.6, -5, -23, BLUE);
        for (int s = -1; s <= 1; s += 2) {
            int out = s < 0 ? Paint.WEST : Paint.EAST;
            // Over her ribs the roots go down like ribs themselves.
            for (int i = 0; i < 3; i++) root(waist, 2, s * 6, 8, -11 + i * 4.6, s * 9.4, 4, -10.4 + i * 4.6, s * 10, -3, -10 + i * 4.8, s * 8.6, -9, -9 + i * 4.6, s * 4, -11, -8.6 + i * 4.4);
            Litter.shingles(chest, out, -1, -1, s * 10.4, 7, 2, 3, 3.6, 5, 23 + s, Hawthorn::board);
            Litter.shingles(hips, out, 5.5, 3, s * 9.4, 7, 2, 3, 4, 5, 31 + s, Hawthorn::board);
        }
        // From when there were still knights who tried.
        Litter.sword(waist, v(9, 1, -5), v(1, .55, .25), 6, 0x7A2430);
        Litter.arrow(chest, v(-13, 6, -9), v(-1, .5, .3), 8, 0xD8D2C0);
        Litter.arrow(chest, v(-12.6, 8, -13), v(-1, .75, -.25), 7, 0xD8D2C0);
        Litter.arrow(hips, v(-10, 5, 3), v(-1, .6, .5), 8, 0xB23A34);
        Litter.arrow(hips, v(10, 6, -2), v(1, .7, .4), 7, 0xB23A34);
        Litter.spear(hips, v(6, 9, 5), v(.5, 1, .35), 12, 0x8E2F3A);
        Litter.fungus(waist, Paint.WEST, -10, -5, -2, 6);
        Litter.fungus(hips, Paint.EAST, 11, -5, 8, 6);
        for (int i = 0; i < 6; i++) Litter.sprig(i < 3 ? chest : hips, (i % 2 == 0 ? 1 : -1) * (5 + i % 3), i < 3 ? 9.4 : 7.6, -15 + i * 4 - (i < 3 ? 0 : 14), 6, 5, SPROUT, i);
        for (int i = 0; i < 5; i++) Litter.flower(i < 2 ? waist : chest, Paint.UP, (i % 2 == 0 ? -1 : 1) * (8.5 + i % 3), i < 2 ? 8.2 : 9.6, i < 2 ? -4 - i * 5 : -4 - i * 3, i % 3 == 0 ? YELLOW : i % 3 == 1 ? WHITE : BLUE);
        // Two eyes are not the only things that look at you: there are three eggs up there, and somebody's helmet.
        Litter.nest(head, 0, 6, -2.5, 7, 3);
        Litter.helmet(antlers[1], 13.4, 21, 3);
        Litter.arrow(neck[6], v(-4, 3, -3), v(-.8, 1, .35), 6, 0xD8D2C0);
        Litter.flower(head, Paint.UP, 5.6, 6.8, -3, YELLOW);
        Litter.sprig(head, -5.5, 5.6, 1, 5, 4, SPROUT, 5);
        for (int i = 1; i < 8; i++) {
            double w = (15 - i * 5 / 7) / 2.0;
            for (int s = -1; s <= 1; s += 2) Litter.plate(neck[i], s < 0 ? Paint.WEST : Paint.EAST, s * (w + .3), i % 2 == 0 ? 0 : 1.2, -2.6, 5, 7 - i / 3, 2, 12, s * 4 - i % 3 * 3, board(i * 5 + s));
            if (i % 3 == 0) Litter.flower(neck[i], Paint.EAST, w + 1.8, -1, -2, PINK);
        }
        for (int i = 0; i < 7; i++) {
            double w = Math.max(3, 14 - i * 11 / 9) / 2.0;
            for (int s = -1; s <= 1; s += 2) Litter.plate(tail[i], s < 0 ? Paint.WEST : Paint.EAST, s * (w + .3), .6, 4, 6, Math.max(3, 8 - i), 2, 11, s * 3 + i % 3 * 3, board(i * 11 + s + 1));
        }
        Paint drop = plain(glow(0xFFB02E, 150));
        leak(jaw, -2, -4, -22, drop);
        leak(jaw, 3, -3.6, -12, drop);
        leak(head, 4, -3, -24, drop);
        leak(neck[4], 0, -7, -3, drop);
        leak(neck[1], 5, -6, -3, drop);
        leak(chest, 6, -11, -20, drop);
        leak(chest, -7, -9, -21, drop);
        leak(legs[1].upper, 4, -9, -6, drop);
        leak(waist, -7, -9, -6, drop);
        gilt = head.bone("gilt", 0, 0, 0);
        for (int s = -1; s <= 1; s += 2) {
            gilt.box(s < 0 ? -8.2 : 3.2, 1.6, -13.6, 5, 4, 1, drawn((f, x, y, z, u, v, w, h) -> 0, "ep", new int[]{glow(0xFFB02E, 235), glow(0xFFE9A0, 250)}, Paint.NORTH, ".....", ".eee.", s < 0 ? ".eep." : ".pee."));
            gilt.box(s < 0 ? -8.6 : 7.6, 2.4, -13, 1, 3, 4, drawn((f, x, y, z, u, v, w, h) -> 0, "ep", new int[]{glow(0xFFB02E, 235), glow(0xFFE9A0, 250)}, Paint.WEST, ".ep.", ".ee."));
        }
    }

    /** The bark on her legs stands off in plates, bigger over the joints. */
    private static void barked(Model.Bone up, Model.Bone low, Model.Bone toe, boolean front, int s, int i) {
        int out = s < 0 ? Paint.WEST : Paint.EAST, back = front ? 5 : 7;
        Litter.shingles(up, Paint.NORTH, 0, 4, -6, 9.5, 2, 4, 4.2, 6, 41 + i, Hawthorn::board);
        Litter.shingles(up, out, front ? -.5 : .5, -7, s * 5, back + 5, 2, 2, 3.8, 5, 47 + i, Hawthorn::board);
        Litter.shingles(low, Paint.NORTH, 0, 2, -4.2, 7, 1, 4, 3.7, 6, 53 + i, Hawthorn::board);
        Litter.shingles(low, out, 0, 0, s * 4, 7, 2, 3, 3.8, 5, 59 + i, Hawthorn::board);
        if (!front) Litter.shingles(up, Paint.SOUTH, 0, 0, back, 9, 2, 3, 4.4, 6, 67 + i, Hawthorn::board);
        // Roots come down over the foot and go in between the toes.
        root(toe, 2, s * 3, 9, -2.6, s * 4.2, 5.6, -4.6, s * 3, 4.6, -8, s * 2.6, 1, -10);
        root(toe, 2, -s * 2, 9, -3, -s * 1.4, 5.8, -5, -s * 2.8, 4.4, -8.4, -s * 2.2, 1, -10);
        Litter.sprig(toe, s * 4.4, 4.6, 1, 5, 4, SPROUT, i);
        Litter.flower(toe, Paint.UP, -s * 3.6, 5.6, -1.5, i % 2 == 0 ? WHITE : BLUE);
        if (i % 3 == 0) Litter.fungus(low, out, s * 5, -10, 1.5, 5);
        if (i == 1) Litter.arrow(up, v(6, -11, 1), v(1, .35, .2), 7, 0xB23A34);
        if (i == 0) Litter.arrow(low, v(-3, -5, -4.5), v(-.35, .4, -1), 6, 0xD8D2C0);
    }

    /** Horn from close by: long streaks. */
    private static final Grain STREAKS = (f, a, b, i, v, h) -> pick(a, Math.floorDiv(b, 6), 85) % 5 == 0 ? -1 : pick(a, Math.floorDiv(b, 8), 86) % 6 == 0 ? 2 : 0;
    private static final Paint THORNS = near((f, x, y, z, u, v, w, h) -> of(THORN, h - 1 - v >= h * 3 / 4 ? 4 : h - 1 - v >= h / 2 ? 3 : h - 1 - v >= h / 4 ? 2 : 1), STREAKS, THORN);
    private static final Paint BLOSSOM = (f, x, y, z, u, v, w, h) -> {
        // Five petals and a red eye, over and over, with holes at the corners so that a box of it looks like a bunch.
        boolean corner = (u == 0 || u == w - 1) && (v == 0 || v == h - 1);
        if (corner) return 0;
        int a = wrap(u + (v / 3 & 1), 3), b = v % 3;
        // The spring she keeps has its own light.
        if (a == 1 && b == 1) return glow(0xFFD070, 210);
        if (a != 1 && b != 1) return pick(u / 3, v / 3, f) % 3 == 0 ? MOSS[3] : MAY[f == Paint.DOWN ? 0 : 1];
        return glow(MAY[f == Paint.DOWN ? 1 : pick(u / 3, v / 3, f + 9) % 4 == 0 ? 1 : 2], 60);
    };
    /** Moss that hangs: strands. */
    private static final Grain HAIR = (f, a, b, i, v, h) -> wrap(a, 3) == 0 ? -2 : wrap(a, 3) == 1 && pick(a, Math.floorDiv(b, 5), 91) % 2 == 0 ? 2 : 0;
    /** Ridges and hairs on anything that is a single plate or a stick of wood. */
    private static final Grain RIDGED = (f, a, b, i, v, h) -> {
        int k = pick(Math.floorDiv(a, 2), Math.floorDiv(b, 9), 81) % 7;
        return v == 0 ? 2 : k == 0 ? -2 : k == 1 ? 1 : pick(a, b / 2, 82) % 19 == 0 ? -3 : i == 0 && f != Paint.DOWN && open(a, b, 77, 2) ? CRACK : 0;
    };
    private static final Paint PLATE = near((f, x, y, z, u, v, w, h) -> {
        if (f == Paint.DOWN) return BARK[0];
        boolean edge = u == 0 || u == w - 1 || v == h - 1;
        int i = edge ? 1 : v == 0 ? 5 : wrap(u + pick(v / 2, 1, 4) % 2, 3) == 0 ? 2 : 3 + pick(u / 3, v / 3, 8) % 2;
        return of(BARK, i);
    }, RIDGED, BARK);

    private static Paint wood(int[] r) {
        return near((f, x, y, z, u, v, w, h) -> of(r, (wrap(v + u * 2, 5) == 0 ? 1 : 2) + (v < h / 2 ? 1 : 0) + (u == 0 ? 1 : 0)), RIDGED, r);
    }

    // ---- boxes

    private void thorn(Model.Bone b, double x, double y, double z, double lean, double out, double length, int thick) {
        double[] way = v(out, 1, lean), at = stick(b, v(x, y - 1, z), way, length * .6, thick, THORNS);
        if (thick > 1) stick(b, at, v(out, 1, lean * 1.5), length * .5, thick - 1, plain(THORN[4]));
    }

    private void bunch(Model.Bone b, double x, double y, double z, int size) {
        b.box(x - size / 2.0, y - 1, z - size / 2.0, size, size - 1, size, BLOSSOM);
    }

    private void build() {
        Paint flank = bark(5, 5), back = bark(7, 0), limb = bark(0, 0), knee = bark(2, 0), low = bark(3, 4);
        hips = model.root("hips", 0, 30, 15);
        hips.box(-9, -9, -9, 18, 19, 19, flank).box(-11, -6, -5, 22, 13, 13, scarred(back, Paint.EAST, new int[]{-8, 10, 12, -8}, new int[]{-2, 11, 14, -3})).box(-6, 9, -9, 12, 3, 18, bark(3, 0));
        waist = hips.bone("waist", 0, 1, -8);
        waist.box(-8, -9, -13, 16, 17, 15, flank).box(-5, 7, -13, 10, 3, 14, bark(3, 0));
        chest = waist.bone("body", 0, 0, -12);
        chest.box(-10, -11, -21, 20, 22, 23, scarred(flank, Paint.WEST, new int[]{-34, 6, -8, -14})).box(-7, -15, -19, 14, 5, 17, bark(0, 3)).box(-13, -5, -17, 26, 14, 14, scarred(scarred(back, Paint.WEST, new int[]{-32, 12, -9, -7}, new int[]{-32, 5, -14, -9}, new int[]{-25, 14, -7, 2}), Paint.EAST, new int[]{-28, -8, -12, 9})).box(-7, 10, -20, 14, 4, 22, bark(3, 0));
        ribs = new Model.Bone[]{chest.bone("ribs", 0, -1, -4).box(-10.5, -9, -7, 21, 15, 12, flank)};
        // Thorns down the ridge, longest over the shoulders, may blossom at their feet.
        double[][] ridge = {{-17, 13, 9}, {-10, 14, 12}, {-3, 14, 11}};
        for (double[] r : ridge) {
            thorn(chest, 3.5, r[1], r[0], .55, .35, r[2], 3);
            thorn(chest, -3.5, r[1], r[0] + 2, .6, -.35, r[2] - 1, 3);
        }
        bunch(chest, 0, 14, -13, 7);
        bunch(chest, -6, 12, -6, 6);
        bunch(chest, 7, 11, -16, 6);
        bunch(chest, 5, 13, -1, 5);
        thorn(waist, 2.5, 9, -7, .7, .3, 9, 2);
        thorn(waist, -2.5, 9, -4, .7, -.3, 8, 2);
        bunch(waist, 1, 10, -10, 6);
        bunch(waist, -4, 9, -1, 5);
        thorn(hips, 3, 11, -4, .8, .35, 9, 3);
        thorn(hips, -3, 11, 1, .8, -.35, 9, 3);
        thorn(hips, 2, 11, 6, .9, .3, 7, 2);
        bunch(hips, 0, 12, -7, 6);
        bunch(hips, 6, 9, 2, 6);
        bunch(hips, -5, 11, 7, 5);
        // The skirts of moss that hang off her flanks.
        Paint skirt = near((f, x, y, z, u, v, w, h) -> {
            // The sides are ragged at the bottom, so a bottom would hang in the air.
            if (f == Paint.DOWN) return 0;
            int a = along(f, x, z), hang = h - 2 - pick(Math.floorDiv(a, 2), 1, 21) % Math.max(1, h - 3);
            return v > hang ? 0 : v == hang ? of(MOSS, 1) : moss(a, y);
        }, HAIR, MOSS);
        for (int s = -1; s <= 1; s += 2) {
            chest.box(s < 0 ? -13.6 : 12.6, -6, -17, 1, 12, 14, skirt);
            chest.box(s < 0 ? -10.8 : 9.8, -5, -3, 1, 14, 6, skirt);
            waist.box(s < 0 ? -8.8 : 7.8, -4, -10, 1, 12, 12, skirt);
            hips.box(s < 0 ? -11.6 : 10.6, -4, -5, 1, 11, 13, skirt);
        }
        neck = new Model.Bone[8];
        Model.Bone at = chest;
        for (int i = 0; i < 8; i++) {
            at = i == 0 ? chest.bone("neck1", 0, 3, -18) : at.bone("neck" + (i + 1), 0, 0, -5);
            int w = 15 - i * 5 / 7, h = 17 - i * 6 / 7;
            neck[i] = at.box(-w / 2.0, -h / 2.0, -6, w, h, 7, bark(3, 3)).box(-w / 2.0 + 2, h / 2.0 - 1, -5, w - 4, 2, 5, PLATE);
            if (i % 2 == 0) thorn(at, i % 4 == 0 ? 1.5 : -1.5, h / 2.0, -2, .8, i % 4 == 0 ? .2 : -.2, 8 - i / 2, 2);
            else bunch(at, i % 4 == 1 ? -3 : 3, h / 2.0, -3, 5);
            // The dewlap of moss under her throat.
            if (i > 2) at.box(-.5, -h / 2.0 - 5, -5, 1, 6, 5, skirt);
        }
        head();
        tail = new Model.Bone[11];
        tailThick = new float[11];
        tailRest = new float[]{-6, -4, -2, 0, 2, 3, 4, 4, 4, 4, 4};
        for (int i = 0; i < 11; i++) {
            at = i == 0 ? hips.bone("tail1", 0, 2, 8) : at.bone("tail" + (i + 1), 0, 0, i < 3 ? 7 : 6.5);
            int w = Math.max(3, 14 - i * 11 / 9), h = Math.max(3, 15 - i * 12 / 9);
            tail[i] = at.box(-w / 2.0, -h / 2.0, -1, w, h, 9, i < 8 ? bark(Math.max(1, 3 - i / 3), i < 6 ? 3 : 1) : limb);
            if (i < 9) at.box(-w / 2.0 + 1.5, h / 2.0 - 1, 0, w - 3, 2, 6, PLATE);
            if (i < 10) thorn(at, i % 2 == 0 ? 1 : -1, h / 2.0, 3, .9, i % 2 == 0 ? .25 : -.25, 9 - i / 2.0, i < 6 ? 2 : 1);
            if (i % 3 == 1) bunch(at, i % 2 == 0 ? 3 : -3, h / 2.0 - 1, 5, 5);
            tailThick[i] = h / 2f;
        }
        // A root ball bristling with thorns.
        at.box(-4, -4, 5, 8, 8, 8, bark(2, 0));
        for (double[] d : new double[][]{{1, .2, .3}, {-1, .3, .2}, {.2, 1, .4}, {-.3, -.8, .5}, {.6, .6, 1}, {-.7, .5, 1}, {0, -.2, 1}, {.9, -.5, .6}, {-.8, -.4, .8}}) stick(at, stick(at, v(0, 0, 9), d, 8, 2, THORNS), d, 4, 1, plain(THORN[4]));
        for (int i = 0; i < 4; i++) leg(i, limb, knee, low);
        overgrown();
        for (int i = 0; i < 2; i++) wing(i);
        chest.bone("saddle", 0, 14, -10);
        spring();
    }

    /** What comes up out of her when she dies: hidden until then. */
    private void spring() {
        Paint grass = (f, x, y, z, u, v, w, h) -> v < pick(u, f, 31) % 4 ? 0 : of(SPROUT, 1 + (h - v) * 3 / h), leaf = (f, x, y, z, u, v, w, h) -> {
            boolean corner = (u == 0 || u == w - 1) && (v == 0 || v == h - 1);
            int k = pick(u / 2, v / 2, f + 40) % 6;
            return corner || k == 0 && (u < 2 || v < 2 || u > w - 3 || v > h - 3) ? 0 : k == 1 ? MAY[3] : of(SPROUT, (f == Paint.UP ? 3 : f == Paint.DOWN ? 0 : 1 + (h - v) * 2 / h) + (k == 2 ? 1 : 0));
        };
        // A young tree from between her shoulders.
        Model.Bone t = blooms[0] = chest.bone("bloom1", 0, 10, -8);
        double[] a = stick(t, v(0, 0, 0), v(.15, 1, .1), 14, 3, wood(WOOD)), b = stick(t, a, v(.6, 1, -.1), 9, 2, wood(WOOD)), c = stick(t, a, v(-.7, .9, .3), 9, 2, wood(WOOD));
        t.box(b[0] - 6, b[1] - 3, b[2] - 6, 12, 9, 12, leaf).box(c[0] - 5, c[1] - 3, c[2] - 5, 11, 8, 10, leaf).box(a[0] - 4, a[1] + 8, a[2] - 5, 10, 8, 10, leaf);
        Object[][] at = {{hips, 3, 9, 0, 9}, {waist, -4, 8, -6, 8}, {chest, 9, 6, -14, 9}, {chest, -10, 5, -4, 9}, {neck[3], 0, 5, -2, 7}, {tail[3], 0, 4, 3, 7}};
        for (int i = 0; i < at.length; i++) {
            int size = (Integer) at[i][4];
            Model.Bone q = blooms[i + 1] = ((Model.Bone) at[i][0]).bone("bloom" + (i + 2), (Integer) at[i][1], (Integer) at[i][2], (Integer) at[i][3]);
            q.box(-size / 2.0, 0, -size / 2.0, size, size - 1, size, i % 2 == 0 ? BLOSSOM : leaf).box(-size / 2.0 - 2, -1, -size / 2.0 - 2, size + 4, 5, size + 4, grass);
        }
        for (int i = 0; i < 2; i++) {
            double s = i == 0 ? -1 : 1;
            Model.Bone q = blooms[7 + i] = antlers[i].bone(i == 0 ? "bloom8" : "bloom9", s * 8, 14, 3);
            q.box(-6, 8, -5, 12, 8, 10, leaf).box(s > 0 ? 3 : -12, 2, -4, 9, 7, 8, leaf).box(s > 0 ? -9 : -1, 2, 2, 10, 7, 8, BLOSSOM).box(-4, 0, -12, 8, 6, 8, leaf);
        }
    }

    private void leg(int i, Paint limb, Paint knee, Paint low) {
        boolean front = i < 2;
        int s = i % 2 == 0 ? -1 : 1;
        String n = (front ? "F" : "B") + (s < 0 ? "L" : "R");
        Model.Bone up = (front ? chest : hips).bone("thigh" + n, s * (front ? 11 : 9), front ? -3 : -1, front ? -11 : 1);
        double a = front ? 15 : 15, b = front ? 13 : 14, c = front ? 5 : 8;
        up.box(-5, -a, -6, 10, (int) a + 5, front ? 11 : 13, i == 0 ? scarred(scarred(knee, Paint.WEST, new int[]{-12, 4, 6, -20}), Paint.WEST, new int[]{-5, 6, 9, -14}) : i == 3 ? scarred(knee, Paint.EAST, new int[]{-10, -4, 12, -22}, new int[]{-6, 3, 13, -14}) : knee).box(s < 0 ? -6 : 4, -9, -4, 2, 11, 8, i == 0 ? scarred(PLATE, Paint.WEST, new int[]{-9, 2, 6, -11}, new int[]{-9, -5, 4, -17}) : i == 1 ? scarred(PLATE, Paint.EAST, new int[]{-7, -15, 7, 2}) : i == 3 ? scarred(PLATE, Paint.EAST, new int[]{-9, -3, 8, -12}) : PLATE);
        Model.Bone low2 = up.bone("shin" + n, 0, -a, 0).box(-4, -b - 1, -4, 8, (int) b + 4, 8, limb).box(-3, -7, front ? 3 : -5, 6, 8, 2, PLATE);
        if (front) stick(low2, v(0, -1, 3), v(0, .5, 1), 7, 2, THORNS);
        Model.Bone heel = low2.bone("heel" + n, 0, -b, 0).box(-3.5, -c, -3.5, 7, (int) c + 3, 7, limb);
        if (!front) stick(heel, v(0, 0, 2), v(0, .4, 1), 6, 2, THORNS);
        Model.Bone toe = heel.bone("foot" + n, 0, -c, 0);
        toe.box(-5, 0, -4, 10, 5, 9, limb);
        Paint claw = near(horn(THORN, 2, -3, 5, false), STREAKS, THORN);
        for (int t = -1; t <= 1; t++) {
            toe.box(t * 4 - 2, 0, -10 - (t == 0 ? 1 : 0), 4, 4, 7, 0, -t * 10, 0, limb);
            toe.box(t * 5 - 1, 0, -14 - (t == 0 ? 1 : 0), 2, 3, 5, 14, -t * 10, 0, claw);
        }
        toe.box(-1.5, 0, 4, 3, 3, 4, limb);
        barked(up, low2, toe, front, s, i);
        legs[i] = new Limb(up, low2, heel, toe, s * (front ? 12f : 11f), front ? -14 : 15, front ? 1 : -1, .22f, front ? 8 : 30);
    }

    private void head() {
        head = neck[7].bone("head", 0, 0, -5);
        headX = 0;
        headY = 43;
        headZ = -50;
        jawLong = 25;
        jawDeep = 7;
        Paint skin = bark(0, 0), top = bark(2, 0);
        // A wedge: broad behind, stepped down to the nose.
        head.box(-7, -4, -11, 14, 10, 13, top);
        head.box(-4.5, -3, -19, 9, 5, 9, scarred(skin, Paint.WEST, new int[]{-37, 8, -22, -5}, new int[]{-32, 8, -20, -1})).box(-4, -3, -26, 8, 4, 8, skin).box(-3.5, -3, -28, 7, 3, 3, skin);
        // The nose is lower than the eyes and narrower than the space between them, so that she looks at you over it.
        head.box(-2, 1, -20, 4, 2, 10, PLATE).box(-1.5, .4, -26, 3, 1, 7, PLATE);
        head.box(-8, -3, -6, 16, 6, 7, skin);
        for (int s = -1; s <= 1; s += 2) {
            // Brow over the eye, cheek under it, a nostril.
            head.box(s < 0 ? -9.2 : 4.2, 5.2, -15, 5, 3, 11, 9, s * 6, s * 13, PLATE);
            head.box(s < 0 ? -8.2 : 3.2, 1.6, -13.4, 5, 4, 3, drawn(plain(BARK[0]), "ep", new int[]{EYE, PUPIL}, Paint.NORTH, ".....", s < 0 ? ".eee." : ".eee.", s < 0 ? ".eep." : ".pee."));
            head.box(s < 0 ? -8.4 : 7.4, 2.4, -13, 1, 3, 4, drawn(plain(BARK[0]), "ep", new int[]{EYE, PUPIL}, Paint.WEST, ".ep.", ".ee."));
            lids[s < 0 ? 0 : 1] = head.bone(s < 0 ? "lidL" : "lidR", s * 5.9, 5.8, -11.5).box(-2.8, -4, -2.2, 6, 4, 5, skin);
            head.box(s < 0 ? -3.9 : 1.9, -.6, -28.4, 2, 2, 2, drawn(skin, "n", new int[]{BARK[0]}, Paint.NORTH, "..", "nn"));
            thorn(head, s * 7, 1, -1, .9, s * 1.1, 7, 2);
            thorn(head, s * 7, -2, 0, .9, s * 1.3, 5, 2);
            // Teeth: uneven, two of them long.
            double[] z = {-27, -25, -22, -20, -17, -15};
            int[] l = {2, 4, 2, 3, 2, 2};
            for (int i = 0; i < z.length; i++) {
                double x = i < 2 ? 3.2 : i < 4 ? 4 : 4.6;
                head.box(s < 0 ? -x - .5 : x - .5, -3 - l[i] + .5, z[i], 1, l[i], 1, plain(i % 2 == 0 ? BIRCH[4] : BIRCH[3]));
            }
        }
        jaw = head.bone("jaw", 0, -3, -3);
        Paint gum = (f, x, y, z, u, v, w, h) -> f == Paint.UP ? (u == 0 || u == w - 1 ? 0xFF5A2430 : 0xFF7E3440) : bark(0, 2).at(f, x, y, z, u, v, w, h);
        jaw.box(-6, -4, -9, 12, 4, 11, gum).box(-4.5, -3.6, -20, 9, 3, 12, gum).box(-3.5, -4, -24, 7, 3, 5, gum);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) jaw.box(s * (i < 2 ? 2.6 : 3.7) - .5, i < 2 ? -1.4 : -.8, -23.4 + i * 3.2, 1, i == 1 ? 4 : 2, 1, plain(BIRCH[3]));
        Paint beard = near((f, x, y, z, u, v, w, h) -> f == Paint.DOWN || v > h - 2 - pick(u / 2, f, 6) % (h - 2) ? 0 : moss(along(f, x, z), y), HAIR, MOSS);
        jaw.box(-3, -12, -22, 1, 9, 7, beard).box(2, -11, -21, 1, 8, 7, beard).box(-3, -13, -22, 6, 10, 1, beard);
        jaw.bone("tongue", 0, 0, -4).box(-2, 0, -13, 4, 1, 13, plain(0xFFA84452));
        head.bone("mouth", 0, -3, -27);
        for (int i = 0; i < 2; i++) antler(antlers[i] = head.bone(i == 0 ? "antlerL" : "antlerR", i == 0 ? -4 : 4, 5, -3), i == 0 ? -1 : 1);
    }

    /** A winter tree in miniature: a beam that sweeps out, back and up, and boughs that fork twice. */
    private static void antler(Model.Bone b, double s) {
        Paint bough = wood(WOOD);
        b.box(-3, -1, -3, 6, 3, 6, wood(BARK));
        double[] a = stick(b, v(0, 0, 0), v(s * .75, 1, .5), 10, 4, bough), c = stick(b, a, v(s * .9, 1, .15), 10, 3, bough), d = stick(b, c, v(s * .35, 1, -.15), 10, 3, bough), e = stick(b, d, v(s * -.1, 1, -.35), 8, 2, bough);
        // Forward from the first bend, over the brow.
        double[] f = stick(b, a, v(s * .35, .55, -1), 9, 2, bough);
        stick(b, f, v(s * .1, 1, -.7), 6, 1, bough);
        stick(b, f, v(s * .7, .5, -.6), 5, 1, bough);
        double[] g = stick(b, c, v(s * 1, .5, .5), 9, 2, bough);
        stick(b, g, v(s * .7, 1, .2), 7, 1, bough);
        stick(b, g, v(s * 1, .3, 1), 6, 1, bough);
        double[] h = stick(b, c, v(s * .2, .8, .9), 8, 2, bough);
        stick(b, h, v(s * .1, 1, .3), 6, 1, bough);
        stick(b, h, v(s * -.4, .7, 1), 5, 1, bough);
        double[] j = stick(b, d, v(s * .95, .9, -.1), 8, 2, bough);
        stick(b, j, v(s * .4, 1, -.5), 6, 1, bough);
        stick(b, j, v(s * 1, .5, .4), 5, 1, bough);
        stick(b, e, v(s * .5, 1, .1), 5, 1, bough);
        stick(b, e, v(s * -.6, 1, -.3), 6, 1, bough);
        stick(b, d, v(s * -.7, .8, .2), 6, 1, bough);
        // A little lichen and a few haws still hanging.
        b.box(g[0] - 1.5, g[1] - 4, g[2] - .5, 3, 4, 1, (q, x, y, z, u, v, w, hh) -> v == 3 && u != 1 ? 0 : of(MOSS, 4 - v));
        b.box(j[0] - 1, j[1] - 3, j[2] - .5, 2, 3, 1, (q, x, y, z, u, v, w, hh) -> v == 2 && u == 0 ? 0 : of(MOSS, 4 - v));
        b.box(f[0] - .5, f[1] - 2, f[2] - .5, 1, 2, 1, plain(HAW)).box(h[0] - .5, h[1] - 2, h[2] - .5, 1, 2, 1, plain(HAW));
    }

    /** An antler by itself, as it lies when it has come off. */
    private static Model fallen(int s) {
        Model m = new Model(s < 0 ? "hawthorn_antlerL" : "hawthorn_antlerR", 8);
        m.fine = 2;
        antler(m.root("antler", 0, 0, 0), s);
        return m.done();
    }

    /**
     * The tree she pulls up and throws: nine blocks of it, lying across, its roots to her left and still holding their earth. It is gripped at its
     * origin, so it goes at her bone "mouth" from the crunch until the throw.
     */
    public static Model uprooted() {
        Model m = new Model("hawthorn_tree", 8);
        m.fine = 2;
        Model.Bone b = m.root("tree", 0, 0, 0);
        Paint trunk = wood(BARK), leaves = (f, x, y, z, u, v, w, h) -> {
            int k = pick(x / 2, y / 2, z / 2 + 3) % 7;
            return k == 0 && (u == 0 || v == 0 || u == w - 1 || v == h - 1) ? 0 : of(MOSS, 1 + k % 4);
        }, earth = (f, x, y, z, u, v, w, h) -> of(BARK, 1 + (pick(x / 2, y / 2, z / 2) % 5 == 0 ? 1 : 0) - (f == Paint.DOWN ? 1 : 0));
        b.box(-24, -4, -4, 26, 8, 8, trunk).box(0, -3, -3, 22, 6, 6, trunk);
        b.box(-32, -7, -7, 9, 14, 14, earth).box(-29, -9, -4, 5, 18, 8, earth).box(-30, -4, -9, 5, 8, 18, earth);
        double[][] root = {{-1, .5, .3}, {-1, -.4, .7}, {-.8, -.9, -.2}, {-.9, .3, -.9}, {-.6, 1, -.4}, {-.7, -.2, 1}};
        for (int i = 0; i < root.length; i++) {
            double[] e = stick(b, v(-29, root[i][1] * 5, root[i][2] * 5), v(root[i][0], root[i][1], root[i][2]), 9, 3, trunk);
            stick(b, e, v(root[i][0] * .4, root[i][1] - .5, root[i][2]), 6, 1, trunk);
        }
        double[][] arm = {{.7, 1, .2}, {.9, -.8, .5}, {.8, .1, -1}, {1, .3, .8}, {1, -.3, -.5}, {1, .9, -.6}};
        for (int i = 0; i < arm.length; i++) {
            double[] e = stick(b, v(6 + i * 3, 0, 0), v(arm[i][0], arm[i][1], arm[i][2]), 15, 3, trunk);
            int q = 13 - i % 3 * 2;
            b.box(e[0] - q / 2.0, e[1] - q / 2.0, e[2] - q / 2.0, q, q - 2, q, i % 3 == 1 ? BLOSSOM : leaves).box(e[0] - q / 2.0 + 4, e[1] - q / 2.0 - 3, e[2] - q / 2.0 + 2, q - 3, q, q - 4, leaves);
        }
        b.box(20, -7, -7, 15, 14, 14, leaves);
        return m.done();
    }

    private void wing(int i) {
        int s = i == 0 ? -1 : 1;
        Wing w = wings[i] = new Wing(s, chest, hips, 9, 9, -10, 20, 24, new double[]{30, 28, 25, 22}, new double[]{30, 26, 20, 14}, new double[]{-28, 24, 0, -26, -52, -82}, new double[]{-58, 118, -74, -82, -92, -104});
        w.foldLift = 62;
        w.foldSweep = -7;
        w.foldRise = 26;
        w.seam(10.5, 4, 0, 9.5, 5, 4);
        // A torn leaf: a rib down the middle of each bay, side veins off it, brown and ragged at the edge.
        final int[] leaf = ramp(0x2E2A12, 0x4A4A18, 0x6B6A22, 0x8F8A2E, 0xB6A23C, 0xC77E2E, 0x8E4A22);
        w.skin(model, (bay, across, along, u, v) -> {
            double edge = 1 - .17 * Math.sin(across * Math.PI) - (pick((int) (across * 7), bay, 2) % 4) * .035;
            if (along > edge) return 0;
            int hole = pick((int) (across * 5), (int) (along * 9), bay + 12) % 23;
            if (hole == 0 && along > .35 && across > .15 && across < .85) return 0;
            double mid = Math.abs(across - .5), rib = Math.abs(((along * 9 - mid * 4) % 1 + 1) % 1);
            if (mid < .05 + (1 - along) * .06) return leaf[4];
            if (along > edge - .06) return leaf[6];
            if (rib < .14) return leaf[3];
            return along > edge - .15 ? leaf[5] : leaf[along < .3 ? 1 : 2 - (pick(u / 4, v / 5, bay) % 5 == 0 ? 1 : 0)];
        });
        Paint limb = bark(2, 0), bone = wood(BARK);
        w.arm.box(s < 0 ? -21 : -2, -3.5, -3.5, 23, 7, 7, limb);
        w.fore.box(s < 0 ? -25 : -1, -2.5, -2.5, 26, 5, 5, limb);
        w.fore.box(s < 0 ? -26 : 21, -3, -3, 5, 6, 6, PLATE);
        stick(w.fore, v(s * 23, 1, -2), v(s * .3, .5, -1), 8, 2, THORNS);
        int[] near = {30, 28, 25, 22}, far = {30, 26, 20, 14};
        for (int f = 0; f < 4; f++) {
            w.near[f].box(s < 0 ? -near[f] : 0, -1.5, -1.5, near[f], 3, 3, bone);
            w.far[f].box(s < 0 ? -far[f] : 0, -1, -1, far[f], 2, 2, bone);
        }
        bunch(w.arm, s * 8, 3, 0, 6);
        bunch(w.fore, s * 9, 2, 0, 5);
    }

    private static final Part[] PARTS = {
            new Part("antlerL", "antlerL", -26, 0, -12, 4, 40, 18, 1.4, .12, fallen(-1)), new Part("antlerR", "antlerR", -4, 0, -12, 26, 40, 18, 1.4, .12, fallen(1)),
            new Part("head", "head", -8, -7, -28, 8, 7, 2, 1.5, 0, null), new Part("neck", "neck3", -7, -8, -12, 7, 8, 6, 1.1, 0, null), new Part("neck", "neck6", -6, -7, -12, 6, 7, 6, 1.1, 0, null),
            new Part("body", "body", -13, -15, -21, 13, 14, 2, 1.1, 0, null), new Part("waist", "waist", -9, -9, -13, 9, 10, 2, 1.1, 0, null), new Part("hips", "hips", -11, -9, -9, 11, 12, 10, 1.1, 0, null),
            new Part("leg", "thighFL", -5, -16, -6, 5, 5, 6, 1.15, 0, null), new Part("leg", "thighFR", -5, -16, -6, 5, 5, 6, 1.15, 0, null), new Part("leg", "shinFL", -4, -20, -4, 4, 3, 5, 1.15, 0, null), new Part("leg", "shinFR", -4, -20, -4, 4, 3, 5, 1.15, 0, null),
            new Part("leg", "thighBL", -5, -16, -6, 5, 5, 7, 1.15, 0, null), new Part("leg", "thighBR", -5, -16, -6, 5, 5, 7, 1.15, 0, null), new Part("leg", "shinBL", -4, -20, -4, 4, 3, 4, 1.15, 0, null), new Part("leg", "shinBR", -4, -20, -4, 4, 3, 4, 1.15, 0, null),
            new Part("tail", "tail2", -7, -7, -1, 7, 8, 15, .8, 0, null), new Part("tail", "tail5", -5, -5, -1, 5, 6, 14, .7, 0, null), new Part("tail", "tail8", -3, -3, -1, 3, 4, 20, .7, 0, null)};

    @Override
    public Part[] parts() {
        return PARTS;
    }
}
