package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Hatchling.*;
import static com.hoard.engine.cast.wyrm.Hide.*;
import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Our own dragon after it has begun to grow: the same ears, the same two teeth it is proud of, the same rose under its wings as the
 * {@link Hatchling}. It is coloured by the hoards it has eaten: the spring puts leaves on it, the dead put cold freckles down its sides,
 * the fire gets into its throat and its wings. {@link Motion#extra} is how happy it is.
 */
abstract class Kin extends Beast {
    static final int[] LEAF = ramp(0x1F3A22, 0x35602B, 0x57913A, 0x8CC255, 0xC9EA84);
    static final int[] TACK = ramp(0x2C1A14, 0x4A2C1E, 0x6E452C, 0x94643E, 0xBC8A58);
    static final int COLD = 0xA6F0E6, EMBER = 0xFF8A2A, SPARK = 0xFFD36A;

    /** Everything about one age that is a number. In pixels. */
    static final class Age {
        int age, high;
        int[] chest, waist, hips, skull, snout, front, back, foot;
        int necks, link, thick, thin, tails, tailLink, tailThick;
        double arm, fore;
        double[] near, far;
        double headY, headZ;
        float grain;
        String name;
    }

    // By moonlight, and by firelight: what it has grown into by the third age and the fourth.
    private static final int[] MOON = ramp(0x181A38, 0x282E58, 0x3E4A7C, 0x5C6C9E, 0x8C9CC4, 0xCAD8EC), PEARL = ramp(0x5A5E78, 0x878EA8, 0xB4BCCC, 0xDCE4EA, 0xFAFCF8), DUSK = ramp(0x34285C, 0x5E3C80, 0x9A5A9C, 0xDC8CB4);
    private static final int[] NIGHT = ramp(0x100A1E, 0x1F1438, 0x342156, 0x4E3176, 0x764A9A, 0xB684C2), BRASS = ramp(0x3A1E18, 0x6E3E22, 0xA46A30, 0xD49C4A, 0xF6D88C), FLAME = ramp(0x481022, 0x86202C, 0xC4442A, 0xEE8A36);
    private static final int[] BLACK = ramp(0x1C1218, 0x3C2A2A, 0x6E503E, 0xB08A58, 0xF0D8A0), PLATE = ramp(0x0E0A14, 0x1E1622, 0x342632, 0x563E42, 0x8C6850);

    private final Age a;
    private final int[] coat, cream, rose;
    private final Model.Bone[] lids = new Model.Bone[2], ears = new Model.Bone[2];
    private Model.Bone tongue;
    /** Shifts are given in heights of its own hips, so that one piece of acting does for every size. */
    private final double u;
    private final Track sit, sleep, eat, cower, talk, dance, happy;
    private final Track[] idles;

    Kin(Age a) {
        super(new Model(a.name, a.grain));
        this.a = a;
        coat = a.age == 2 ? HIDE : a.age == 3 ? MOON : NIGHT;
        cream = a.age == 2 ? BELLY : a.age == 3 ? PEARL : BRASS;
        rose = a.age == 2 ? SKIN : a.age == 3 ? DUSK : FLAME;
        if (a.age == 4) model.fine = 2;
        u = a.high / a.grain;
        build();
        base[NAPE] = 44;
        base[THROAT] = 26;
        base[HP] = -4;
        base[TP] = a.age == 2 ? 8 : -4;
        base[TCP] = 40;
        double w = a.age == 2 ? 1 : a.age == 3 ? 1.35 : 2.1;
        gaits = new Gait[]{
                new Gait(.6 * w, 1.15 * u, .3, .2 * u, .035 * u, 3, 5, .25, .75, 0, .5),
                new Gait(3 * w, 1.9 * u, .42, .3 * u, .05 * u, 3, 6, .02, .5, .5, 0),
                new Gait(6 * w, 3.3 * u, .55, .42 * u, .16 * u, 2, 3, .55, .68, 0, .12),
                new Gait(10 * w, 5.2 * u, .68, .5 * u, .3 * u, 1.5, 2, .5, .6, 0, .08)};
        slack = (float) (a.high * .18);
        stepTime = a.age == 2 ? .22f : a.age == 3 ? .3f : .42f;
        tailQuick = a.age == 2 ? 11 : a.age == 3 ? 8.5f : 6;
        tailDamp = .46f;
        beat = a.age == 2 ? 3.2f : a.age == 3 ? 1.7f : 1.05f;
        beatUp = 56;
        beatDown = -40;
        beatLift = (float) (.12 * u);
        tuckFront = new float[]{0, a.high * .3f, a.high * .25f};
        tuckBack = new float[]{0, a.high * .25f, a.high * .55f};
        chin = a.skull[1] * .55f;
        nose = a.skull[2] + a.snout[2];
        made();

        sit = new Track(null).key(0, PITCH, 34, ARCH, 6, BY, -.42 * u, BZ, .2 * u, HP, 2, HY, .02 * u, HZ, .25 * u, TP, -36, TCP, 20, TCW, 80, foot(BL, FW), 1, foot(BL, FZ), -.35 * u, foot(BL, FX), -.1 * u, foot(BR, FW), 1, foot(BR, FZ), -.35 * u, foot(BR, FX), .1 * u,
                foot(FL, FW), 1, foot(FL, FZ), .1 * u, foot(FR, FW), 1, foot(FR, FZ), .1 * u);
        sleep = new Track(null).key(0, BY, -.62 * u, BEND, 34, YAW, 0, ROLL, 6, HX, -.75 * u, HY, -.8 * u, HZ, .85 * u, HW, 95, HP, 2, HR, 5, NAPE, -46, THROAT, -30, LID, 1, EAR, -.8, TP, -20, TCP, -20, TCW, 210, OPEN2, .12, LIFT2, -30, foot(FL, FW), 1, foot(FL, FX), .15 * u, foot(FL, FZ), -.35 * u,
                foot(FR, FW), 1, foot(FR, FX), -.1 * u, foot(FR, FZ), -.45 * u, foot(BL, FW), 1, foot(BL, FZ), -.4 * u, foot(BR, FW), 1, foot(BR, FZ), -.4 * u);
        eat = new Track(null).key(0, HY, -1.25 * u, HZ, -.1 * u, HP, -52, PITCH, -6, BY, -.12 * u).key(.4, JAW, 34, HP, -42, HY, -1.15 * u).slam(.54, JAW, 0, HP, -56, HY, -1.28 * u).key(.8, HR, 16, JAW, 0).key(.95, HR, -18).key(1.1, HR, 14, HY, -1.0 * u).key(1.3, JAW, 26, HR, 0, HP, -30).slam(1.42, JAW, 2)
                .key(1.7, JAW, 20).slam(1.82, JAW, 0).key(2.2, HP, -52, HY, -1.25 * u).loop(0, 2.2);
        cower = new Track(null).key(0, BY, -.4 * u, PITCH, -5, HY, -.75 * u, HZ, .3 * u, HP, 6, EAR, -1.2, TP, -40, TCP, -50, LID, .15, BX, .006 * u).key(.05, BX, -.012 * u).key(.1, BX, .006 * u).loop(0, .1);
        talk = new Track(null).key(0, HR, 0).key(.7, HR, 13, EAR, .5).key(1.9, HR, 11, EAR, .4).key(2.4, HR, -12, EAR, .6).key(3.6, HR, -11, EAR, .2).key(4.2, HR, 0, EAR, 0).loop(0, 4.2);
        dance = new Track(null).key(0, HR, -9, ROLL, 5, BY, 0, TCW, 80, HX, .1 * u).key(.16, BY, .12 * u).key(.32, BY, -.06 * u, ROLL, -5, HR, 9, TCW, -80, HX, -.1 * u, OPEN2, .6, LIFT2, 36).key(.48, BY, .12 * u).key(.64, BY, 0, ROLL, 5, HR, -9, TCW, 80, HX, .1 * u, OPEN2, 0, LIFT2, 0).loop(0, .64);
        happy = new Track(null).key(0, LID, .55, HP, 12, HR, 14, EAR, -.35).key(1.8, HR, 8, HP, 16, LID, .7).key(3.6, HR, 14, HP, 12, LID, .55).loop(0, 3.6);
        idles = new Track[]{yawn(), listen(), stretch(), paw(), preen(), sneeze()};
        acting();
    }

    private Track yawn() {
        return new Track(null).key(.6, HP, 6, LID, .3).key(1.4, JAW, 50, HP, 24, LID, 1, EAR, -1, TONGUE, .3, HY, .15 * u, LUNG, 1.4, OPEN2, .3, LIFT2, 10).key(2.0, JAW, 56, HP, 28, LID, 1, EAR, -1.1, TONGUE, 1, HR, 6, OPEN2, .45, LIFT2, 16).slam(2.35, JAW, 0, TONGUE, 0, HP, 0).key(2.6, LID, .4, HR, 0).rest(3.1);
    }

    private Track listen() {
        return new Track(null).ease(.18, EAR, 1.2, HY, .3 * u, HR, 16, LID, -.1).key(1.1, HR, 18, EAR, 1).ease(1.3, HR, -18, HW, 14).key(2.3, HR, -16, EAR, 1.1).rest(2.8);
    }

    private Track stretch() {
        return new Track(null).key(.7, PITCH, -20, BY, 0, HY, -.45 * u, HZ, -.3 * u, HP, 18, foot(FL, FW), 1, foot(FL, FZ), -.5 * u, foot(FR, FW), 1, foot(FR, FZ), -.5 * u, TP, 30, OPEN2, .7, LIFT2, 34, LID, .8, TCP, 40)
                .key(1.6, PITCH, -23, OPEN2, 1, LIFT2, 50, LID, 1, JAW, 14, foot(FL, FZ), -.58 * u, foot(FR, FZ), -.58 * u, HP, 26).key(2.2, OPEN2, 0, LIFT2, 0, JAW, 0, PITCH, 0, LID, .3, HY, 0, HZ, 0, HP, 0, TP, 0, TCP, 0).key(2.6, foot(FL, FW), 0, foot(FR, FW), 0, LID, 0);
    }

    /** Scrapes at the ground, like a horse that has been kept waiting. */
    private Track paw() {
        Track t = new Track(null).key(.3, HY, -.25 * u, HP, -16, foot(FR, FW), 1, foot(FR, FX), 0);
        for (int i = 0; i < 3; i++) t.key(.5 + i * .5, foot(FR, FY), .3 * u, foot(FR, FZ), -.35 * u, foot(FR, FP), 30).key(.8 + i * .5, foot(FR, FY), 0, foot(FR, FZ), .25 * u, foot(FR, FP), 0);
        return t.key(2.2, HP, 0, HR, 8).rest(2.8);
    }

    /** Goes over a wing with its teeth. */
    private Track preen() {
        return new Track(null).key(.6, HW, -128, HX, .55 * u, HZ, 1.0 * u, HY, -.1 * u, HP, -14, OPEN + WING, .45, LIFT + WING, 24, BEND, -14, LID, .5).key(.9, JAW, 12, HR, 10).key(1.05, JAW, 0).key(1.2, JAW, 12, HR, -6).key(1.35, JAW, 0).key(1.5, JAW, 12, HZ, 1.15 * u, HR, 10).key(1.65, JAW, 0).key(1.9, HR, 0).rest(2.7);
    }

    private Track sneeze() {
        return new Track(null).key(.4, HP, 12, LID, .4, JAW, 8).key(.7, HP, 9, JAW, 5).key(1.0, HP, 24, JAW, 22, LID, 1, EAR, -.6, HZ, .15 * u, LUNG, 1.2).slam(1.1, HP, -30, JAW, 40, HY, -.3 * u, HZ, -.15 * u, EAR, .9).ease(1.35, JAW, 0, HP, -16, LUNG, 0).key(1.7, HP, 4, HY, 0, HZ, 0, LID, .1).key(1.84, HR, 16).key(1.98, HR, -16).key(2.12, HR, 12).key(2.3, HR, 0).rest(2.7);
    }

    private void acting() {
        double s = a.age == 2 ? 1 : a.age == 3 ? 1.12 : 1.35, reach = u * 1.6;
        Track t = act("bite", .34 * s, .46 * s, .95 * s, reach, 60).key(.2 * s, HZ, .4 * u, HP, 10, JAW, 32, PITCH, 4, EAR, -.8, HY, .1 * u).slam(.36 * s, HZ, -.55 * u, HP, -10, HY, -.2 * u, JAW, 42, PITCH, -5, BZ, -.3 * u).slam(.42 * s, JAW, 0).key(.54 * s, HR, 22).key(.66 * s, HR, -20).key(.76 * s, HR, 8).rest(.93 * s);
        t.cue(.41 * s, "snap", "mouth", .6 * u);
        // Low, a wriggle, and gone.
        act("pounce", .5, .74, 1.3, u * 3.4, 60).key(.2, BY, -.4 * u, PITCH, -7, HY, -.35 * u, TCP, 40, EAR, -.6, BZ, .1 * u).key(.29, YAW, 5, TCW, 50).key(.37, YAW, -5, TCW, -50, BY, -.45 * u, BZ, .2 * u).ease(.52, YAW, 0, BY, .7 * u, PITCH, 14, BZ, -.4 * u, OPEN2, .9, LIFT2, 50, JAW, 30, HY, 0, foot(FL, FW), 1, foot(FL, FY), 1.1 * u, foot(FL, FZ), -.8 * u,
                foot(FR, FW), 1, foot(FR, FY), 1.1 * u, foot(FR, FZ), -.8 * u, foot(BL, FW), 1, foot(BL, FY), .5 * u, foot(BL, FZ), .4 * u, foot(BL, FP), 60, foot(BR, FW), 1, foot(BR, FY), .5 * u, foot(BR, FZ), .4 * u, foot(BR, FP), 60)
                .slam(.72, BY, -.32 * u, PITCH, -8, foot(FL, FY), 0, foot(FR, FY), 0, foot(BL, FY), 0, foot(BR, FY), 0, foot(BL, FP), 0, foot(BR, FP), 0, HY, -.5 * u, LIFT2, 6).slam(.78, JAW, 4).key(.95, TCW, 60).rest(1.28).cue(.71, "land", "footFL", u);
        // Has it by the front feet, and means to keep it there.
        Track pin = act("pin", .2, 2.0, 2.5, u * 1.4, 60).slam(.16, PITCH, -11, BY, -.2 * u, HY, -.55 * u, HZ, .1 * u, HP, -34, EAR, -1, foot(FL, FW), 1, foot(FL, FY), .18 * u, foot(FL, FZ), -.5 * u, foot(FL, FX), .1 * u, foot(FR, FW), 1, foot(FR, FY), .18 * u, foot(FR, FZ), -.5 * u, foot(FR, FX), -.1 * u, TCP, 30, OPEN2, .35, LIFT2, 40);
        for (int i = 0; i < 5; i++) pin.key(.35 + i * .32, JAW, i % 2 == 0 ? 26 : 10, HR, i % 2 == 0 ? 14 : -14, HX, (i % 2 == 0 ? .1 : -.1) * u, foot(i % 2 == 0 ? FL : FR, FY), .3 * u);
        pin.rest(2.4);
        // Between us and whatever it is, with everything it has put up.
        act("stand", .25, 3, 3.6, 0, 0).ease(.28, BY, .12 * u, PITCH, 11, HY, .35 * u, HP, 2, EAR, -1, OPEN2, 1, LIFT2, 62, TP, 30, JAW, 10, foot(FL, FW), 1, foot(FL, FX), -.14 * u, foot(FR, FW), 1, foot(FR, FX), .14 * u)
                .slam(.6, JAW, 50, HZ, -.3 * u, HY, .15 * u, HP, 10, LIFT2, 50).key(1.2, JAW, 44, LIFT2, 60).key(1.4, JAW, 10).key(2.0, LIFT2, 66).key(2.6, LIFT2, 58).rest(3.5).cue(.55, "roar", "mouth", 1.2 * u);
        act("guard", .3, 60, 60.6, 0, 0).key(.3, BY, -.18 * u, PITCH, -2, HY, -.4 * u, HZ, -.1 * u, HP, -6, EAR, -1, OPEN2, .55, LIFT2, 46, TP, 14, JAW, 10, foot(FL, FW), 1, foot(FL, FX), -.12 * u, foot(FR, FW), 1, foot(FR, FX), .12 * u).key(60, JAW, 10).rest(60.5);
        act("spark", .4, .52, 1.0, u * 7, 20).key(.3, HZ, .3 * u, HY, .15 * u, HP, 16, LUNG, 2, EAR, -.8, PITCH, 5, SHINE, .6).slam(.42, HZ, -.35 * u, HY, -.1 * u, HP, -4, JAW, 40, PITCH, -4, LUNG, 0, SHINE, 1.2).key(.55, JAW, 32).key(.75, JAW, 0, SHINE, 0).rest(1.0).cue(.4, "spark", "mouth", u);
        act("breath", .7 * s, 2.2 * s, 2.9 * s, u * 6, 40).key(.35 * s, HY, .15 * u, LUNG, 1.5).key(.6 * s, HP, 22, HZ, .45 * u, HY, .25 * u, LUNG, 3, EAR, -1, PITCH, 7, OPEN2, .7, LIFT2, 34, LID, .3, SHINE, 1.2, HW, 18).slam(.74 * s, HP, -8, HZ, -.4 * u, HY, -.25 * u, JAW, 44, PITCH, -4, LIFT2, 6, SHINE, 1.8).key(1.4 * s, HW, 0, LUNG, 1, JAW, 48)
                .key(2.1 * s, HW, -18, LUNG, 0, JAW, 40, SHINE, .6).key(2.4 * s, JAW, 4, SHINE, 0).rest(2.85 * s).cue(.72 * s, "breath", "mouth", 1.5 * u);
        act("chirp", .14, .3, .8, 0, 0).key(.14, HP, 22, JAW, 30, HY, .15 * u, EAR, .9, LUNG, .6).key(.28, JAW, 6).key(.4, JAW, 28, HP, 26).key(.56, JAW, 0, HR, 8).rest(.8).cue(.1, "chirp", "mouth", 1);
        Track shake = act("shake", .25, 1.1, 1.5, 0, 0).key(.22, HY, -.2 * u, LID, .8, BY, -.1 * u, OPEN2, .2);
        for (int i = 0; i < 7; i++) shake.key(.3 + i * .12, HR, i % 2 == 0 ? 28 : -28, ROLL, i % 2 == 0 ? -9 : 9, TCW, i % 2 == 0 ? 100 : -100, EAR, i % 2 == 0 ? 1 : -1);
        shake.rest(1.45);
        act("look", .25, 1.4, 1.8, 0, 0).ease(.2, HY, .3 * u, EAR, 1.2, HR, 14, PITCH, 3).key(.8, HR, 14).ease(1.0, HR, -14).rest(1.7);
        Track roar = act("roar", .5 * s, 1.5 * s, 2.1 * s, 0, 0).key(.4 * s, HP, -14, HY, -.2 * u, HZ, .3 * u, LUNG, 2, EAR, -.6, BY, -.1 * u).slam(.55 * s, HP, 20, HY, .25 * u, HZ, -.2 * u, JAW, 52, PITCH, 6, OPEN2, .9, LIFT2, 40, EAR, 1.1, SHINE, .8);
        for (int i = 0; i < 6; i++) roar.key((.66 + i * .13) * s, HR, i % 2 == 0 ? 6 : -6, JAW, i % 2 == 0 ? 46 : 54);
        roar.key(1.55 * s, JAW, 10, LUNG, 0, SHINE, 0).rest(2.05 * s).cue(.52 * s, "roar", "mouth", 1.6 * u);
        act("fetch", .3, .42, 1.4, u, 0).key(.26, HY, -1.2 * u, HZ, -.15 * u, HP, -48, JAW, 34, PITCH, -7, BY, -.12 * u).slam(.38, JAW, 8).key(.65, HY, .15 * u, HZ, 0, HP, 18, EAR, 1, TCP, 50, PITCH, 3).key(.8, TCW, 70).key(.97, TCW, -70).key(1.14, TCW, 70).rest(1.4);
        act("purr", .3, 3.4, 3.9, 0, 0).key(.45, LID, .75, HP, 14, HR, 16, EAR, -.4, HX, .2 * u, HY, -.25 * u).key(1.2, HR, -8, HX, -.1 * u, HP, 18).key(2.0, HR, 18, HX, .22 * u, HP, 12).key(2.9, HR, -6, HX, -.1 * u, LID, .9).rest(3.9);
        act("startle", .06, .35, 1.2, 0, 0).ease(.12, BY, .3 * u, HY, .3 * u, EAR, 1.3, LID, -.2, PITCH, 14, OPEN2, 1, LIFT2, 55, TP, 40, JAW, 14, BZ, .2 * u, foot(FL, FW), 1, foot(FL, FY), .5 * u, foot(FR, FW), 1, foot(FR, FY), .4 * u).slam(.32, BY, -.25 * u, foot(FL, FY), 0, foot(FR, FY), 0, HY, -.25 * u, PITCH, 0).key(.7, EAR, 1.1, OPEN2, .5, LIFT2, 30, BY, -.15 * u).rest(1.2);
        act("jump", .2, .4, .8, 0, 0).key(.14, BY, -.35 * u, PITCH, 4, HY, -.15 * u).ease(.3, BY, .1 * u, PITCH, 16, OPEN2, .8, LIFT2, 50).slam(.5, LIFT2, -20).rest(.78);
        act("land", .1, .2, .8, 0, 0).slam(.1, BY, -.35 * u, PITCH, -4, HY, -.25 * u, OPEN2, .7, LIFT2, 30).key(.3, BY, -.2 * u, OPEN2, .5, LIFT2, 14).rest(.78).cue(.08, "land", "footFL", u);
        act("takeoff", .42 * s, .6 * s, 1.0 * s, 0, 0).key(.3 * s, BY, -.4 * u, PITCH, 10, OPEN2, 1, LIFT2, 62, HY, -.1 * u, HP, 12).slam(.46 * s, BY, .3 * u, LIFT2, -44, PITCH, 24).key(.7 * s, LIFT2, 10, OPEN2, .8).rest(.98 * s).cue(.42 * s, "gust", "body", 1.4 * u);
        act("tail", .5 * s, .8 * s, 1.3 * s, u * 2.2, 190).key(.38 * s, TW, -50, TCW, -80, YAW, 12, HW, 70, HX, -.3 * u, HZ, .4 * u, BY, -.15 * u, QUICK, 3).slam(.58 * s, TW, 58, TCW, 110, YAW, -18, QUICK, 10).ease(.8 * s, TW, 78, TCW, 150, HW, 40).key(.95 * s, QUICK, 2).rest(1.28 * s).cue(.56 * s, "sweep", "tail6", u);
        act("stomp", .62 * s, .76 * s, 1.5 * s, u * 2, 360).key(.5 * s, PITCH, 40, BY, .15 * u, BZ, .2 * u, HP, -18, HY, 0, OPEN2, 1, LIFT2, 46, JAW, 30, TP, 20, foot(FL, FW), 1, foot(FL, FY), 1.15 * u, foot(FL, FZ), -.15 * u, foot(FL, FP), 50, foot(FR, FW), 1, foot(FR, FY), 1.0 * u, foot(FR, FZ), -.1 * u, foot(FR, FP), 50)
                .slam(.64 * s, PITCH, -8, BY, -.25 * u, BZ, -.15 * u, HY, -.5 * u, HP, -8, LIFT2, -16, foot(FL, FY), 0, foot(FL, FP), 0, foot(FL, FZ), -.25 * u, foot(FR, FY), 0, foot(FR, FP), 0, foot(FR, FZ), -.25 * u).key(.95 * s, JAW, 0, BY, -.15 * u).rest(1.48 * s).cue(.63 * s, "slam", "footFL", 1.5 * u).cue(.63 * s, "slam", "footFR", 1.5 * u);
        // Down on one elbow, wing out of the way, looking round to see what is taking so long.
        act("kneel", .8, 1.4, 2.2, 0, 0).key(.7, BY, -.38 * u, PITCH, -5, ROLL, 7, OPEN, .3, LIFT, 30, HW, 58, HX, -.55 * u, HZ, .4 * u, HY, -.35 * u, HR, 8, EAR, .6, foot(FL, FW), 1, foot(FL, FZ), -.35 * u).key(1.4, HR, 12, HW, 62).rest(2.15);
        act("wake", 1.6, 2.4, 3.0, 0, 0).key(0, LID, 1, HP, -10).key(.8, LID, .6).key(1.4, JAW, 48, HP, 24, LID, 1, TONGUE, .8, OPEN2, .6, LIFT2, 30).slam(1.75, JAW, 0, TONGUE, 0).key(2.0, LID, .2).rest(2.95);

        broken = new Track(null).key(0, BY, -.5 * u, HY, -.85 * u, HP, -8, LID, .6, EAR, -1, OPEN2, .5, LIFT2, -34, TP, -26, HR, 8, ROLL, 4).key(.8, HR, -6, JAW, 10).key(1.6, HR, 8, JAW, 0).loop(0, 1.6);
        dying = new Track(null).ease(.25, HP, 28, JAW, 40, EAR, 1, OPEN2, .8, LIFT2, 40, BY, .1 * u).key(1.0, BY, -.6 * u, ROLL, 10, HP, -4, HY, -.8 * u, HR, 20, LID, 1, JAW, 6, EAR, -1, OPEN2, .6, LIFT2, -34, TP, -30).key(1.5, HY, -1.0 * u, HP, 0, SHINE, -.6);
    }

    @Override
    protected float lookFar() {
        return 110;
    }

    @Override
    protected void living(Kept k, Motion m, float[] c) {
        boolean asleep = m.mood == Motion.SLEEP, busy = m.act != null || m.dead >= 0 || m.broken > 0;
        float t = m.time, pace = (asleep ? .9f : 1.9f) / (a.age == 4 ? 1.35f : 1), awake = asleep ? 1 - m.moodIn : 1, still = 1 - k.going, down = 1 - k.air;
        c[LUNG] += Math.sin(t * pace) * (asleep ? 1.2f : .6f);
        c[BY] += Math.sin(t * pace) * .02f * u;
        c[HY] += Math.sin(t * pace - .7) * .025f * u * still;
        c[SHINE] += Math.sin(t * pace - .4) * .18f;
        c[LID] += blink(t * .8f, m.seed) * awake;
        Track mood = m.mood == Motion.SIT ? sit : m.mood == Motion.SLEEP ? sleep : m.mood == Motion.EAT ? eat : m.mood == Motion.COWER ? cower : m.mood == Motion.TALK ? talk : m.mood == Motion.DANCE ? dance : null;
        if (mood != null) mood.add(t, m.moodIn, c);
        if (asleep) {
            float twitch = blink(t * .7f, m.seed + 40);
            c[EAR] += twitch * 1.2f * m.moodIn;
            c[TCW] += twitch * 20 * m.moodIn;
            return;
        }
        float idle = (1 - m.alert) * still * down * (busy ? 0 : 1), run = Math.min(1, k.speed / (4 + 3 * (float) u)) * down;
        c[HW] += glance(t, m.seed, 2.2f) * 30 * idle;
        c[HP] += glance(t, m.seed + 11, 2.9f) * 10 * idle;
        c[HR] += glance(t, m.seed + 23, 3.4f) * 8 * idle;
        c[EAR] += glance(t, m.seed + 31, 1.7f) * .35f + .5f * m.alert - .8f * run - .6f * k.air;
        float glad = Math.max(0, m.extra);
        c[TCW] += Math.sin(t * (2 + 5 * glad)) * (18 + 44 * glad) * (1 - k.air) + Math.sin(t * .7) * 22 * still;
        // Running it stretches: head out ahead, tail out behind.
        c[HY] -= .38f * u * run + .3f * u * m.alert * (busy ? 0 : 1) * down;
        c[HZ] -= .28f * u * run;
        c[HP] += 5 * run;
        c[TP] += 8 * run;
        c[PITCH] += (float) Math.sin(k.gait * Math.PI * 2 + 1.1) * 7 * run * k.going;
        c[ARCH] += (float) Math.sin(k.gait * Math.PI * 2 + .2) * 9 * run * k.going;
        if (busy || k.speed > .4f || k.air > .1f) return;
        if (m.mood == Motion.SIT && glad > .7f) happy.add(t, Math.min(1, (glad - .7f) * 5) * m.moodIn, c);
        if (m.mood == Motion.STAND || m.mood == Motion.SIT) {
            float every = 9.5f, w = t / every;
            int n = (int) Math.floor(w);
            float at = (w - n) * every - chance(m.seed + 50, n) * 5;
            if (at > 0 && at < 3.3f && m.alert < .5f && chance(m.seed + 51, n) < .7f) {
                int which = (int) (chance(m.seed + 52, n) * idles.length);
                if (m.mood == Motion.SIT && (which == 2 || which == 3)) which = 0;
                idles[which].add(at, 1, c);
            }
        }
    }

    @Override
    protected void flying(Kept k, Motion m, float[] c) {
        super.flying(k, m, c);
        if (k.air < .005f) return;
        // Along: the neck goes out flat. Down fast: the wings come in and it falls like a stone with an opinion.
        float level = Math.min(1, k.speed / (6 + 2 * (float) u)) * k.air, wants = Math.max(0, Math.min(1, (-m.up - 7) / 9)) * k.air;
        k.own[8] += (wants - k.own[8]) * (k.fresh ? 1 : 1 - (float) Math.exp(-k.dt * 5));
        float dive = k.own[8];
        c[HY] -= .62f * u * level;
        c[HZ] -= .3f * u * level;
        c[TP] += 6 * level;
        c[TCP] -= 40 * level;
        // The head goes with the way it is flying, not only with the look.
        float nose = Math.max(-60, Math.min(50, m.up * 5)) * level;
        c[HP] += nose * .7f;
        c[HY] += (float) Math.sin(rad(nose)) * .9f * u;
        c[HR] -= Math.max(-30, Math.min(30, k.turn * .3f)) * level;
        for (int i = 0; i < 2; i++) {
            c[OPEN + i * WING] -= .72f * dive;
            c[LIFT + i * WING] += (4 - c[LIFT + i * WING]) * dive;
            c[SWEEP + i * WING] -= 26 * dive;
        }
        c[EAR] -= .5f * dive;
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        float[] c = k.c;
        for (int i = 0; i < 2; i++) {
            p.set[lids[i].index * 9 + 7] = Math.max(.001f, Math.min(1, c[LID] + (m.dead > .5f ? 1 : 0)));
            int e = ears[i].index * 9;
            float up = c[EAR] * 26, s = i == 0 ? 1 : -1;
            p.set[e] = rad(up);
            p.set[e + 1] = rad(-s * Math.max(0, up) * .9f);
        }
        int t = tongue.index * 9;
        float out = Math.max(0, c[TONGUE]);
        p.set[t + 5] = -out * a.snout[2] * .35f;
        p.set[t] = rad(out * 24);
    }

    // ---- paint

    /** Its hide: dark along the spine where the leaves come, scales on the flank, cream below, and what the dead gave it. */
    private Paint hide(int belly) {
        final int age = a.age, wide = age == 2 ? 4 : 6, tall = age == 2 ? 3 : 4;
        Paint far = (f, x, y, z, u, v, w, h) -> {
            int at = along(f, x, z);
            if (f == Paint.DOWN) return belly < 0 ? of(coat, 1) : of(cream, wrap(z, tall) == 0 ? 0 : 2);
            if (f != Paint.UP && belly > 0 && v >= h - belly) return of(cream, v == h - belly ? 3 : wrap(at, tall) == 0 ? 1 : 2);
            int b = f == Paint.UP ? x : y, s = scale(at, b, wide, tall), row = Math.floorDiv(b, tall), one = Math.floorDiv(at + (row & 1) * (wide / 2), wide), kind = pick(one, row, 5) % 9;
            int i = 3 + (s > 0 ? 1 : s < 0 ? -1 : 0);
            if (f == Paint.UP) {
                int c = Math.abs(2 * x + 1) / 2;
                if (c < Math.max(1, w / 6)) i -= 2;
                else if (c < w / 3 && kind < 4) i -= 1;
            } else {
                // Bars of shade coming down from the spine, as on a mackerel.
                int bar = wrap(at + v / 2, wide * 2);
                if (v < h * 2 / 5 + kind % 3 && bar < wide * 2 / 3) i -= 1;
                if (v == 0) i++;
                if (belly > 0 && v == h - belly - 1) i--;
            }
            // The lights of the dead lie along its ribs, a stroke for each of them.
            if (age == 3 && belly > 0 && h > 9 && (f == Paint.EAST || f == Paint.WEST)) {
                int q = wrap(at + v / 2, 6), top = h / 4 - pick(Math.floorDiv(at + v / 2, 6), 3, 8) % 2;
                if (v >= top && v < top + 6 && q < 2) return q == 0 && v > top && v < top + 5 ? glow(COLD, 235) : of(coat, 1);
            }
            // The fire he is full of shows between some of the scales.
            if (age == 4 && s < 0 && f != Paint.UP && v > 1 && pick(Math.floorDiv(at + v, 9), Math.floorDiv(v, 6), 12) % 6 == 0) return glow(kind < 3 ? SPARK : EMBER, 215);
            if (age == 3 && f != Paint.UP && kind == 3 && s == 0 && wrap(at + (row & 1) * (wide / 2), wide) == wide / 2 && wrap(b, tall) == 1 && v > 1) return glow(COLD, 190);
            return of(coat, Math.max(0, i));
        };
        if (age < 4) return far;
        // Near by there are creases in the scales, and the light catches the upper edge of each.
        return near(far, (f, p, q, shade, v, h) -> {
            int n = pick(p / 2, q, 31) % 11;
            return n == 0 ? -1 : n == 1 ? 1 : wrap(q, tall * 2) == tall * 2 - 1 && shade > 1 ? 1 : wrap(p + q / 2, 7) == 0 && pick(p / 5, q / 3, 32) % 3 == 0 ? -1 : 0;
        }, coat, cream);
    }

    /** One stretch of a horn made of {@link Hide#stick sticks}: ringed, and from this shade at its root to that one at its end. */
    private static Paint tusk(int[] ramp, int from, int to) {
        return (f, x, y, z, u, v, w, h) -> {
            int up = f == Paint.UP ? h : f == Paint.DOWN ? 0 : h - 1 - v;
            if (f == Paint.UP) return of(ramp, to);
            if (f == Paint.DOWN) return of(ramp, from);
            return of(ramp, from + ((to - from) * up * 2 + h) / (h * 2) - (wrap(up, 3) == 0 ? 1 : 0) + (f == Paint.NORTH && u == 0 ? 1 : 0));
        };
    }

    /** A thin blade of skin on spokes, leaf-green at the edge: ears, crest, the end of the tail. The root of it is at low z (or low y). */
    private Paint blade(int long_, int half, boolean leaf) {
        return (f, x, y, z, u, v, w, h) -> {
            double t = (z + .5) / long_, off = Math.abs(y + .5) / half, edge = Math.sin(Math.PI * Math.min(1, .28 + t * .72));
            if (off > edge + .12) return 0;
            if (y == 0 || y == -1 && half > 4) return coat[t > .8 ? 4 : 3];
            if (off > edge - .16 || t > .86) return leaf ? of(LEAF, 2 + pick(y, z, 3) % 3) : rose[3];
            boolean spoke = Math.abs(off - t * .62) < .5 / half;
            return spoke ? coat[2] : of(rose, 3 - (int) (t * 2.4));
        };
    }

    // ---- boxes

    /** Something painted: so wide, high and long, its middle at x y and its near end at z. */
    private static Model.Bone put(Model.Bone b, double y, double z, int w, int h, int d, Paint p) {
        return b.box(-w / 2.0, y - h / 2.0, z, w, h, d, p);
    }

    private void build() {
        Paint flank = hide(a.chest[1] / 5 + 1), side = hide(a.waist[1] / 5 + 1), plain = hide(0);
        int cw = a.chest[0], ch = a.chest[1], cl = a.chest[2], ww = a.waist[0], wh = a.waist[1], wl = a.waist[2], hw = a.hips[0], hh = a.hips[1], hl = a.hips[2];
        hips = model.root("hips", 0, a.high, hl * .4 + wl * .5);
        put(hips, 0, -hl * .5, hw, hh, hl, side);
        put(hips, -hh * .1, -hl * .3, hw + 2, hh - 4, hl * 2 / 3, plain);
        waist = hips.bone("waist", 0, 0, -hl * .5 + 1);
        put(waist, .5, -wl, ww, wh, wl + 2, side);
        chest = waist.bone("body", 0, .5, -wl + 1);
        // A keel: deepest between the front legs.
        put(chest, 0, -cl, cw, ch, cl, flank);
        put(chest, -ch * .5, -cl + 2, cw - 4, Math.max(3, ch / 4), cl - 4, hide(-1 + Math.max(3, ch / 4)));
        put(chest, ch * .5 - 1, -cl + 1, cw - 4, 4, cl - 1, plain);
        ribs = new Model.Bone[]{chest.bone("ribs", 0, -ch * .1, -cl * .5)};
        put(ribs[0], 0, -cl * .32, cw + 1, ch * 2 / 3, cl * 2 / 3, flank);
        double top = ch * .5 + 1;
        crest(chest, top, -cl + 3, 1.0);
        if (a.age == 2) crest(chest, top, -cl * .3, 1.0);
        crest(waist, wh * .5, -wl * .6, a.age == 2 ? 1 : .8);
        crest(hips, hh * .5 - .5, -hl * .2, .9);
        crest(hips, hh * .5 - .5, hl * .3, .8);
        neck = new Model.Bone[a.necks];
        Model.Bone at = chest;
        for (int i = 0; i < a.necks; i++) {
            at = i == 0 ? chest.bone("neck1", 0, ch * .22, -cl + 2) : at.bone("neck" + (i + 1), 0, 0, -a.link);
            int w = Math.round(a.thick + (a.thin - a.thick) * i / (float) (a.necks - 1));
            neck[i] = put(at, 0, -a.link - 1, w, w + 1, a.link + 2, hide(Math.max(1, w / 4)));
            // The fire he swallowed shows at the bottom of its throat.
            if (a.age == 4 && i < 6) at.box(-1.5, -w / 2.0 - 1.4, -a.link, 3, 2, a.link - 1, (f, x, y, z, u, v, ww2, h) -> f != Paint.DOWN ? 0 : u != 1 && pick(u, z, 9) % 5 < 2 ? 0 : u == 1 && pick(u, z, 9) % 3 > 0 ? glow(SPARK, 225) : glow(EMBER, 190));
            if (a.age == 3) mane(at, w, i);
            crest(at, w * .5, -a.link * .6, i < 2 ? .9 : .8 - (a.age == 4 ? .03 * i : 0));
        }
        head();
        tail = new Model.Bone[a.tails];
        tailThick = new float[a.tails];
        for (int i = 0; i < a.tails; i++) {
            at = i == 0 ? hips.bone("tail1", 0, hh * .15, hl * .5 - 1) : at.bone("tail" + (i + 1), 0, 0, a.tailLink);
            double part = 1 - i / (double) a.tails;
            int w = Math.max(a.age == 2 ? 1 : 2, (int) Math.round(a.tailThick * Math.pow(part, .85)));
            tail[i] = put(at, 0, -.5, w, w, a.tailLink + 1, w > 3 ? hide(w / 3) : plain);
            if (w > 2 && i % 2 == 0) crest(at, w * .5, a.tailLink * .3, .35 + .5 * part);
            tailThick[i] = w / 2f;
        }
        int long_ = a.age == 2 ? 8 : a.age == 3 ? 13 : 18, half = a.age == 2 ? 4 : a.age == 3 ? 6 : 8;
        Paint leaf = blade(long_, half, true);
        // Flat, like an arrow's feather, so that it steers.
        at.box(-half, -.5, a.tailLink - 2, half * 2, 1, long_, (f, x, y, z, u, v, w, h) -> f == Paint.UP || f == Paint.DOWN ? leaf.at(f, 0, x, z - (int) Math.floor(a.tailLink - 2.0), u, v, w, h) : 0);
        if (a.age == 4) for (int k = 0; k < 6; k++) stick(at, v((k % 2 * 2 - 1) * 1.0, 0, k / 2 * 3 - 2), v((k % 2 * 2 - 1) * 1.0, .15, .8), 9 - k / 2 * 2, 2, tusk(BLACK, 1, 4));
        for (int i = 0; i < 4; i++) leg(i);
        for (int i = 0; i < 2; i++) wing(i);
        Model.Bone seat = chest.bone("saddle", 0, ch * .5 + (a.age == 2 ? 1 : 4), a.age == 4 ? -4 : -1);
        if (a.age > 2) tack(cw, ch);
        seat.joined();
    }

    /** One blade of the crest: thin, leaning back, rose at the root and leaf at the tip. */
    private void crest(Model.Bone b, double y, double z, double much) {
        if (a.age == 4) {
            plates(b, y, z, much);
            return;
        }
        int hi = (int) Math.max(2, Math.round((a.age == 2 ? 4 : a.age == 3 ? 6 : 8) * much)), deep = (int) Math.max(2, Math.round((a.age == 2 ? 3 : a.age == 3 ? 5 : 6) * much));
        b.box(-.5, y - 1, z, 1, hi, deep, -26, 0, 0, (f, px, py, pz, u, v, w, h) -> {
            int up = h - 1 - v, in = (f == Paint.EAST || f == Paint.WEST) ? (f == Paint.WEST ? u : w - 1 - u) : 0;
            // Stepped to a point at the back.
            if ((f == Paint.EAST || f == Paint.WEST) && in < up * deep / h) return 0;
            if (f == Paint.NORTH && v < h - 1) return 0;
            return up > h * 2 / 3 ? LEAF[3] : up > h / 3 ? LEAF[2] : up == 0 ? rose[1] : rose[2];
        });
    }

    /** Two slabs of black horn, leaning back and apart, gilt where the wind has worn them. */
    private void plates(Model.Bone b, double y, double z, double much) {
        int hi = (int) Math.max(3, Math.round(11 * much)), deep = (int) Math.max(3, Math.round(7 * much)), thick = much > .88 ? 2 : 1;
        Paint slab = (f, px, py, pz, u, v, w, h) -> {
            boolean flank = f == Paint.EAST || f == Paint.WEST;
            int up = h - 1 - v, in = f == Paint.WEST ? u : w - 1 - u, cut = up * (deep - 1) / h;
            if (flank && in < cut || f == Paint.NORTH && v < h - 2) return 0;
            if ((flank && in == cut || v == 0 || f == Paint.UP) && up > h / 2) return of(BRASS, up > h * 3 / 4 ? 3 : 2);
            return up == 0 ? glow(EMBER, 190) : of(PLATE, 1 + (in > cut + 2 ? 0 : 1) + (pick(u / 2, v, 6) % 4 == 0 ? 1 : 0));
        };
        for (int s = -1; s <= 1; s += 2) b.box(s * (1 + much) - thick / 2.0, y - 1.2, z + (s < 0 ? 0 : deep * .3), thick, hi, deep, -24, 0, -s * 16, slab);
    }

    /** Long leaves lying down one side of its neck, combed by the wind: a mane. */
    private void mane(Model.Bone b, double w, int i) {
        for (int k = 0; k < 4; k++) {
            int s = k % 2 * 2 - 1, one = 23 + k, l = 8 + pick(i, k, 21) % 4, shade = pick(i, k, 22) % 2;
            b.box(s * (w * .5 + (k < 2 ? 1.1 : .5)) - .5, w * .5 - l + (k < 2 ? 3 : 4), -a.link + (k < 2 ? 0 : 2.4) - 1, 1, l, 4, -20, 0, s * (k < 2 ? 16 : 9), (f, x, y, z, u, v, ww, h) -> {
                boolean flank = f == Paint.EAST || f == Paint.WEST;
                if (flank && v > h - 2 - pick(u, i, one) % 4 || !flank && f != Paint.UP && v > h - 5) return 0;
                return of(LEAF, (v < 3 ? 0 : v < h * 2 / 3 ? 1 : 2) + (u % 2 == 0 ? 0 : shade) + (v > h - 3 ? 1 : 0));
            });
        }
    }

    private void leg(int i) {
        boolean front = i < 2;
        int s = i % 2 == 0 ? -1 : 1;
        String n = (front ? "F" : "B") + (s < 0 ? "L" : "R");
        int[] l = front ? a.front : a.back;
        int w = l[3], v = l[4], fw = a.foot[0], fl = a.foot[1];
        double x = s * ((front ? a.chest[0] : a.hips[0]) * .5 - w * .15);
        Paint plain = hide(0), claw = plain(HORN[3]);
        Model.Bone up = (front ? chest : hips).bone("thigh" + n, x, front ? -a.chest[1] * .12 : -a.hips[1] * .08, front ? -a.chest[2] * .72 : 0);
        // Muscle at the top, drawn in towards the joint.
        up.box(-w / 2.0, -l[0] * .72, -w * .62, w, (int) (l[0] * .72) + w / 2, (int) (w * (front ? 1.15 : 1.5)), plain).box(-v / 2.0 - .5, -l[0] - .5, -v / 2.0 - .3, v + 1, l[0] / 2 + 1, v + 1, plain);
        Model.Bone low = up.bone("shin" + n, 0, -l[0], 0).box(-v / 2.0, -l[1] - .5, -v / 2.0, v, l[1] + 2, v, plain);
        if (a.age > 2) low.box(-v / 2.0 - .5, -v, front ? v / 2.0 - 1 : -v / 2.0 - 1, v + 1, v + 1, 2, hide(0));
        if (a.age == 4) {
            // A plate over the shoulder, like a knight's, and a spur at the elbow.
            up.box(s < 0 ? -w / 2.0 - 1.2 : w / 2.0 - .8, -l[0] * .5, -w * .62 - .6, 2, (int) (l[0] * .5) + w / 2 + 1, (int) (w * (front ? 1.15 : 1.5)) + 1, 0, 0, 0, (f, px, py, pz, u, v2, ww, h) -> {
                boolean flank = f == Paint.EAST || f == Paint.WEST;
                // Cut to a point below, like a shield.
                int end = flank ? h - 1 - Math.max(0, ww / 2 - 1 - Math.min(u, ww - 1 - u)) : h * 2 / 3, row = v2 + Math.abs(2 * u - ww + 1) / 4;
                if (f == Paint.DOWN || f != Paint.UP && v2 > end) return 0;
                if (f == Paint.UP || flank && v2 >= end - 1 && u % 5 != 2) return of(PLATE, 4);
                return wrap(row, 4) == 0 ? PLATE[0] : of(PLATE, (wrap(row, 4) == 1 ? 3 : 2) - (pick(u / 3, row / 4, 9) % 3 == 0 ? 1 : 0));
            });
            stick(low, v(0, -1, front ? v / 2.0 : v / 2.0 - 1), v(0, .35, 1), front ? 6 : 4, 2, horn(HORN, 1, -3, 6, true));
        }
        Model.Bone heel = low.bone("heel" + n, 0, -l[1], 0).box(-v / 2.0 + .3, -l[2], -v / 2.0 + .3, Math.max(2, v - 1), l[2] + 1, Math.max(2, v - 1), plain);
        Model.Bone toe = heel.bone("foot" + n, 0, -l[2], 0).box(-fw / 2.0, 0, -fl * .55, fw, Math.max(2, fw * 2 / 5), (int) (fl * .8), plain);
        int each = Math.max(1, fw / 4);
        for (int t = -1; t <= 1; t++) {
            toe.box(t * fw * .34 - each / 2.0 - .3, 0, -fl * .55 - each * 1.5 - (t == 0 ? 1 : 0), Math.max(2, each + 1), Math.max(2, fw / 3), each * 2 + 1, 0, -t * 9, 0, plain);
            toe.box(t * fw * .4 - .5 * Math.max(1, each * .7), 0, -fl * .55 - each * 2.6 - (t == 0 ? 1 : 0), Math.max(1, (int) (each * .8)), Math.max(1, fw / 5), each + 1, 0, -t * 9, 0, claw);
        }
        legs[i] = new Limb(up, low, heel, toe, (float) (s * (front ? a.chest[0] * .5 : a.hips[0] * .5 + .5)), (float) (front ? hips.z - a.hips[2] * .5 - a.waist[2] - a.chest[2] * .72 + 2 : hips.z + 1), front ? 1 : -1, .2f, front ? 7 : 27);
    }

    private void head() {
        int sw = a.skull[0], sh = a.skull[1], sl = a.skull[2], nw = a.snout[0], nh = a.snout[1], nl = a.snout[2], age = a.age;
        head = neck[a.necks - 1].bone("head", 0, 0, -a.link);
        headX = 0;
        headY = (float) a.headY;
        headZ = (float) a.headZ;
        Paint plain = hide(0), dark = plain(coat[0]);
        double floor = -sh * .28;
        head.box(-sw / 2.0, floor, -sl, sw, sh, sl + 1, plain).box(-sw / 2.0 + 1, floor + 1, -1, sw - 2, sh - 2, 3, plain);
        head.box(-nw / 2.0, floor, -sl - nl, nw, nh, nl + 1, plain).box(-nw / 2.0 + 1, floor + nh - 1, -sl - nl * .6, nw - 2, 2, (int) (nl * .6) + 2, plain);
        // Nose: a step up at the end of it, with nostrils, and a paler lip.
        head.box(-nw / 2.0 + .5, floor + nh - 1.4, -sl - nl - .4, nw - 1, 2, 3, drawn(plain, "nl", new int[]{coat[0], coat[5]}, Paint.NORTH, age == 2 ? "n...n" : "n.....n", age == 2 ? "n...n" : "nn...nn"));
        head.box(-nw / 2.0 - .3, floor - .3, -sl - nl - .3, nw + 1, 1, nl, plain(coat[4]));
        int e = age == 2 ? 3 : 3;
        double ey = floor + sh * .42, ez = -sl - .4;
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? -1 : 1;
            String n = s < 0 ? "L" : "R";
            // The eye goes round the corner of its face, as it always has: amber, light at the top, a dark slit now.
            int[] ink = {DARK, AMBER, GOLD, GLINT, RUST};
            Paint eye = drawn(drawn(dark, "kagwr", ink, Paint.NORTH, s < 0 ? "wgk" : "kgw", s < 0 ? "aak" : "kaa", s < 0 ? "rrk" : "krr"), "kagwr", ink, Paint.WEST, "gwkg", "aaka", "rakr");
            head.box(s < 0 ? -sw / 2.0 - .4 : sw / 2.0 - e + .4, ey, ez, e, 3, 4, eye);
            head.box(s < 0 ? -sw / 2.0 - .8 : sw / 2.0 - e - .2, ey + 2.7, ez - .6, e + 1, age == 2 ? 1 : 2, age == 2 ? 5 : 7, age == 2 ? 6 : 12, 0, s * (age == 2 ? 0 : -8), plain(coat[1]));
            lids[i] = head.bone("lid" + n, s * (sw / 2.0 - 1), ey + 3, ez + 1.6).box(-2, -3.2, -2.3, 4, 3, 5, plain(coat[2]));
            // Cheek, going back into the ear.
            head.box(s < 0 ? -sw / 2.0 - .7 : sw / 2.0 - 1.3, floor - .4, -sl * .62, 2, sh / 2, sl / 2 + 1, 0, s * -8, 0, plain);
            int el = age == 2 ? 8 : age == 3 ? 11 : 12, eh = age == 2 ? 4 : age == 3 ? 5 : 6;
            Paint fin = blade(el, eh, true);
            ears[i] = head.bone("ear" + n, s * sw * .48, floor + sh * .62, -sl * .22).turned(16, s * 32, 0).box(-.5, -eh, 0, 1, eh * 2, el, (f, x, y, z, u, v, w, h) -> f == Paint.EAST || f == Paint.WEST ? fin.at(f, x, y, z, u, v, w, h) : 0);
            // Horns.
            if (age == 2) stick(head, v(s * sw * .28, floor + sh - 1, -sl * .3), v(s * .3, .62, 1), 6, 2, horn(HORN, 1, -3, 6, true));
            else if (age == 3) {
                // Long and thin and nearly straight, like those of a thing that lives on hills and runs.
                double[] q = stick(head, v(s * sw * .26, floor + sh - 1, -sl * .42), v(s * .16, 1, .55), 7, 3, tusk(HORN, 0, 2));
                q = stick(head, q, v(s * .3, .8, 1), 8, 2, tusk(HORN, 1, 3));
                stick(head, q, v(s * .1, 1, .8), 6, 1, tusk(HORN, 3, 4));
            } else {
                // A crown: the great pair, back, out and up again; a pair under it; and the spring has put a branch on each.
                double[] q = stick(head, v(s * sw * .3, floor + sh - 1, -sl * .35), v(s * .55, .7, .8), 9, 5, tusk(BLACK, 0, 1)), at;
                stick(head, q, v(s * .2, 1, -.35), 6, 2, tusk(BLACK, 2, 4));
                q = stick(head, q, v(s * .5, .3, 1), 11, 4, tusk(BLACK, 1, 2));
                at = stick(head, q, v(s * .7, .55, .2), 5, 2, tusk(BLACK, 3, 4));
                for (int k = 0; k < 3; k++) head.box(at[0] - 2, at[1] - 2 - k * 2, at[2] - 2 + k, 4, 1, 4, 20 * k, 40 * k, s * 24, (f, x, y, z, u, v, w, h) -> u == 0 && v == 0 || u == w - 1 && v == h - 1 ? 0 : of(LEAF, 2 + pick(x, z, 4) % 3));
                q = stick(head, q, v(s * -.15, .9, .8), 10, 3, tusk(BLACK, 2, 3));
                stick(head, q, v(s * -.45, 1, .1), 6, 2, tusk(BLACK, 3, 4));
                q = stick(head, v(s * sw * .42, floor + sh * .45, -1), v(s * .8, -.05, .8), 7, 3, tusk(BLACK, 0, 2));
                stick(head, q, v(s * .2, .35, 1), 7, 2, tusk(BLACK, 2, 4));
            }
            if (age > 2) stick(head, v(s * sw * .4, floor + 1, -2), v(s * .55, -.3, 1), age == 3 ? 4 : 7, age == 3 ? 1 : 2, tusk(HORN, 1, 3));
            // The two teeth it was born with are still the ones you see first.
            int big = age == 2 ? 2 : age == 3 ? 3 : 4;
            head.box(s * (nw / 2.0 - .6) - .5, floor - big + .2, -sl - nl + 1, 1, big, 1, plain(HORN[3]));
            for (int t = 1; t < (age == 2 ? 3 : 5); t++) head.box(s * (nw / 2.0 - .7) - .5, floor - 1 - t % 2 * (age == 2 ? 0 : 1) + .2, -sl - nl + 1 + t * nl / (age == 2 ? 3.0 : 5.0), 1, 1 + t % 2 * (age == 2 ? 0 : 1), 1, plain(HORN[2]));
        }
        crest(head, floor + sh, -sl * .8, .55);
        crest(head, floor + sh, -sl * .3, .75);
        int jh = Math.max(2, nh / 2);
        jaw = head.bone("jaw", 0, floor + .3, -sl * .25);
        jaw.box(-sw / 2.0 + 1, -jh, -sl * .75, sw - 2, jh, sl * 3 / 4 + 1, (f, x, y, z, u, v, w, h) -> f == Paint.UP ? rose[0] : of(cream, f == Paint.DOWN ? 1 + (wrap(z, 3) == 0 ? 0 : 1) : v == 0 ? 3 : 2));
        jaw.box(-nw / 2.0 + .4, -jh + .4, -sl * .75 - nl + .6, Math.max(2, nw - 1), Math.max(1, jh - 1), nl, (f, x, y, z, u, v, w, h) -> f == Paint.UP ? rose[1] : of(cream, f == Paint.DOWN ? 2 : 3));
        tongue = jaw.bone("tongue", 0, -.2, -sl * .5);
        tongue.box(-Math.max(1, nw / 5), 0, -nl - 1, Math.max(2, nw / 5 * 2), 1, nl + 2, plain(rose[3]));
        if (age == 4) head.bone("furnace", 0, floor, -sl * .4).box(-2, -1, -3, 4, 2, 6, plain(glow(EMBER, 230)));
        if (age == 4) for (int k = 0; k < 5; k++) stick(jaw, v((k % 2 * 2 - 1) * (k == 0 ? 0 : sw * .28), -jh + .5, -sl * .7 - nl * .55 + k * 3.4), v((k % 2 * 2 - 1) * (k == 0 ? 0 : .2), -1, .9), 5 + k % 3, 2, tusk(BLACK, 1, 4));
        head.bone("mouth", 0, floor - .5, -sl - nl);
    }

    private void tack(int w, int h) {
        // A blanket, a saddle with a high back, a girth, and a bedroll: somebody means to go a long way.
        Paint cloth = (f, x, y, z, u, v, ww, hh) -> f == Paint.UP || v < hh - 2 ? (f != Paint.UP && v == hh - 4 || u == 0 || u == ww - 1 ? 0xFFD9A441 : 0xFF7C2434 - (pick(u, v, 2) % 5 == 0 ? 0x101010 : 0)) : (u % 2 == 0 ? 0xFFD9A441 : 0);
        Paint hide = (f, x, y, z, u, v, ww, hh) -> of(TACK, (f == Paint.UP ? 3 : f == Paint.DOWN ? 0 : v == 0 ? 3 : 2) - (u == 0 || u == ww - 1 ? 1 : 0));
        double z = a.age == 4 ? -4 : -1, y = h * .5 + 3;
        int wide = w - 2;
        chest.box(-w / 2.0 - .7, h * .5 - h / 3.0, z - 6, w + 1, h / 3 + 3, 13, cloth);
        chest.box(-wide / 2.0 + 1, y - .5, z - 5, wide - 2, 2, 11, hide).box(-wide / 2.0 + 3, y + 1, z - 5, wide - 6, 3, 2, hide).box(-wide / 2.0 + 2, y + 1, z + 4, wide - 4, 5, 2, -12, 0, 0, hide);
        chest.box(-w / 2.0 - 1, -h * .5 - h / 4.0 + 1, z - 1, w + 2, 2, 3, hide);
        for (int s = -1; s <= 1; s += 2) {
            chest.box(s < 0 ? -w / 2.0 - 1.2 : w / 2.0 + .2, -h * .5, z - 1, 1, h, 3, hide);
            chest.box(s < 0 ? -w / 2.0 - 2 : w / 2.0, -h * .1, z - 2, 2, 4, 4, plain(0xFFC9A24A)).box(s < 0 ? -w / 2.0 - 2.2 : w / 2.0 + .2, -h * .1 + 1, z - 2.2, 2, 2, 5, plain(TACK[0]));
        }
        chest.box(-w / 2.0 + 1, y - .5, z + 7, w - 2, 4, 4, (f, px, py, pz, u, v, ww, hh) -> f == Paint.EAST || f == Paint.WEST ? (Math.abs(2 * u - ww + 1) + Math.abs(2 * v - hh + 1) < 4 ? 0xFF8C7A58 : 0xFFB9A67C) : u == 2 || u == ww - 3 ? TACK[1] : 0xFFA8946A - (v & 1) * 0x101010);
    }

    private void wing(int i) {
        int s = i == 0 ? -1 : 1, n = a.near.length, age = a.age;
        double[] open = n == 3 ? new double[]{-28, 24, -4, -38, -74} : new double[]{-26, 24, 2, -24, -50, -80}, shut = n == 3 ? new double[]{-62, 120, -78, -88, -100} : new double[]{-62, 120, -76, -84, -93, -104};
        Wing w = wings[i] = new Wing(s, chest, hips, a.chest[0] * .42, a.chest[1] * .36, -a.chest[2] * .5, a.arm, a.fore, a.near, a.far, open, shut);
        w.foldLift = 64;
        w.foldSweep = -8;
        w.seam(a.chest[0] * .5, a.chest[1] * .15, 0, a.hips[0] * .5, a.hips[1] * .1, a.hips[2] * .3);
        // Rose, darker by the bones; the edge has gone to leaf, and there are embers in the veins of it once it has eaten the fire.
        w.skin(model, (bay, across, along, u, v) -> {
            double edge = 1 - .15 * Math.sin(across * Math.PI), at = along / edge;
            if (at > 1) return 0;
            if (at > .955) return age == 4 ? glow(SPARK, 150) : age == 3 ? PEARL[3] : LEAF[2 + (u / 2 + bay) % 2];
            if (at > .9) return age == 4 ? glow(EMBER, 120) : age == 3 ? of(rose, 3) : LEAF[1];
            double vein = Math.abs((at * 5 - Math.abs(across - .5) * 2.2 + 8) % 1 - .5);
            if (Math.abs(across - .5) < .03 && at < .8 && age > 2) return age == 4 ? glow(EMBER, 120) : rose[0];
            if (vein > .455 && age > 2 && across > .08 && across < .92) return age == 4 && pick(u / 3, v / 3, bay) % 3 != 0 ? glow(EMBER, 90) : rose[0];
            if (age == 3 && pick(u / 2, v / 2, bay + 40) % 43 == 0) return glow(COLD, 190);
            int c = across < .1 || across > .9 ? 0 : at < .35 ? 1 : at < .7 ? 2 : 3;
            return of(rose, c - (at > .3 && at < .34 || at > .66 && at < .7 ? (u & 1) == 0 ? 1 : 0 : 0));
        });
        Paint plain = hide(-1);
        int al = (int) a.arm, fl = (int) a.fore, t = age == 2 ? 3 : age == 3 ? 5 : 6;
        w.arm.box(s < 0 ? -al : -2, -t / 2.0, -t / 2.0, al + 2, t, t, plain).box(s < 0 ? -al - 1 : al - t + 1, -t / 2.0 - .5, -t / 2.0 - .5, t, t + 1, t + 1, plain);
        w.fore.box(s < 0 ? -fl : 0, -(t - 1) / 2.0, -(t - 1) / 2.0, fl, t - 1, t - 1, plain);
        stick(w.fore, v(s * fl, 0, -1), v(s * .5, .1, -1), age * 2, age == 2 ? 1 : 2, horn(HORN, 1, -age, age * 2, true));
        for (int f = 0; f < n; f++) {
            int p = (int) a.near[f], q = (int) a.far[f], g1 = age == 2 ? 1 : 2;
            w.near[f].box(s < 0 ? -p : 0, -g1 / 2.0, -g1 / 2.0, p, g1, g1, plain(coat[2 + f % 2])).box(s < 0 ? -p - 1 : p - 1, -g1 / 2.0 - .5, -g1 / 2.0 - .5, 2, g1 + 1, g1 + 1, plain(coat[4]));
            w.far[f].box(s < 0 ? -q : 0, -.5, -.5, q, 1, 1, plain(coat[2]));
        }
    }

    private Part[] parts;

    @Override
    public Part[] parts() {
        if (parts == null) {
            int s = a.skull[0] / 2 + 1, c = a.chest[0] / 2 + 1, l = a.front[3] / 2 + 1;
            parts = new Part[]{new Part("head", "head", -s, -a.skull[1] / 2, -a.skull[2] - a.snout[2], s, a.skull[1], 2, 1.3, 0, null), new Part("body", "body", -c, -a.chest[1] * .7, -a.chest[2], c, a.chest[1] * .6, 0, 1, 0, null),
                    new Part("waist", "waist", -c, -a.waist[1] * .5, -a.waist[2], c, a.waist[1] * .6, 2, 1, 0, null), new Part("hips", "hips", -c, -a.hips[1] * .5, -a.hips[2] * .5, c, a.hips[1] * .6, a.hips[2] * .5, 1, 0, null),
                    new Part("neck", "neck2", -l, -l, -a.link * 2, l, l, a.link, 1, 0, null), new Part("tail", "tail3", -l, -l, -a.tailLink, l, l, a.tailLink * 2, .8, 0, null),
                    new Part("leg", "shinFL", -l, -a.front[1], -l, l, l, l, .8, 0, null), new Part("leg", "shinFR", -l, -a.front[1], -l, l, l, l, .8, 0, null), new Part("leg", "shinBL", -l, -a.back[1], -l, l, l, l, .8, 0, null), new Part("leg", "shinBR", -l, -a.back[1], -l, l, l, l, .8, 0, null)};
        }
        return parts;
    }
}
