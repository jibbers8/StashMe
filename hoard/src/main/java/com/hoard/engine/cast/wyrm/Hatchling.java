package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Our own dragon, new out of the egg: mostly head, feet and opinions. {@link Motion#extra} is how happy it is, and
 * {@link Motion#guard}, 0 to 1, that it is in a helmet somebody left the right way up, which is the best place there is to sleep.
 */
public final class Hatchling extends Beast {
    private static final double B = 1 / 16.0;
    static final int[] HIDE = Hide.ramp(0x261D48, 0x3D326E, 0x584A97, 0x7367B8, 0x9890D6, 0xC4C2F0);
    static final int[] BELLY = Hide.ramp(0x8A6470, 0xB58E88, 0xD8B8A2, 0xEFDABF, 0xFFF3DF);
    static final int[] SKIN = Hide.ramp(0x7A2D4A, 0xA8425A, 0xD0626A, 0xEE8F80);
    static final int[] HORN = Hide.ramp(0x8A6A52, 0xBFA07A, 0xE6D2A8, 0xFFF3D6);
    static final int DARK = 0xFF17122E, AMBER = 0xC0FFB02E, GOLD = 0xD0FFE07A, GLINT = 0xF0FFFFFF, RUST = 0xA0C8641A;

    private final Model.Bone[] lids = new Model.Bone[2], ears = new Model.Bone[2];
    private final Model.Bone tongue, helmet, find;
    private final Track[] idles;
    private final Track sit, sleep, nest, eat, cower, talk, dance, happy;

    public Hatchling() {
        super(new Model("hatchling", 16));
        build();
        tongue = model.get("tongue");
        helmet = model.get("helmet");
        find = model.get("find");
        base[NAPE] = 52;
        base[THROAT] = 34;
        base[TP] = 14;
        base[TCP] = 30;
        gaits = new Gait[]{
                new Gait(.3, .55, .36, .14, .03, 5, 5, 0, .5, .5, 0),
                new Gait(2.5, .95, .45, .2, .05, 5, 7, 0, .5, .55, .05),
                new Gait(5, 1.7, .6, .26, .12, 2, 2, .05, 0, .5, .55)};
        slack = 1.6f;
        stepTime = .16f;
        tailQuick = 13;
        tailDamp = .42f;
        beat = 7;
        beatUp = 62;
        beatDown = -40;
        beatLift = .09f;
        tuckFront = new float[]{0, 1.5f, 1.5f};
        tuckBack = new float[]{0, 1, 3};
        chin = 3.4f;
        nose = 8;
        made();

        sit = new Track(null).key(0, PITCH, 34, ARCH, 4, BY, -2.6 * B, BZ, 1.2 * B, HP, 0, HY, 1.2 * B, TP, -34, TCP, 28, TCW, 70, foot(BL, FW), 1, foot(BL, FZ), -2.2 * B, foot(BL, FX), -.6 * B, foot(BR, FW), 1, foot(BR, FZ), -2.2 * B,
                foot(BR, FX), .6 * B, foot(FL, FW), 1, foot(FL, FZ), .8 * B, foot(FL, FX), .8 * B, foot(FR, FW), 1, foot(FR, FZ), .8 * B, foot(FR, FX), -.8 * B);
        sleep = new Track(null).key(0, BY, -3.1 * B, BEND, 38, YAW, -10, ROLL, 6, HX, -3.4 * B, HY, -5.6 * B, HZ, 4.2 * B, HW, 118, HP, -6, HR, 6, NAPE, -40, THROAT, -30, LID, 1, EAR, -.8, TP, -26, TCP, -26, TCW, 215, foot(FL, FW), 1,
                foot(FL, FX), 1.4 * B, foot(FL, FZ), -.6 * B, foot(FR, FW), 1, foot(FR, FX), .4 * B, foot(FR, FZ), -.8 * B, foot(BL, FW), 1, foot(BL, FZ), -2.4 * B, foot(BR, FW), 1, foot(BR, FZ), -2.4 * B, foot(BR, FX), .8 * B);
        // Wound round and round in a helmet, chin on the rim of it, tail over the other side.
        nest = new Track(null).key(0, BY, -1.9 * B, BEND, 46, YAW, -10, ROLL, 4, HX, -1.6 * B, HY, -2.2 * B, HZ, 1.9 * B, HW, 28, HP, -9, HR, 8, NAPE, -34, THROAT, -24, LID, 1, EAR, -.9, TP, 0, TCP, -30, TCW, 205, OPEN2, -.05, foot(FL, FW), 1,
                foot(FL, FX), 2.2 * B, foot(FL, FY), 1.6 * B, foot(FL, FZ), 1.6 * B, foot(FR, FW), 1, foot(FR, FX), -2 * B, foot(FR, FY), 1.6 * B, foot(FR, FZ), 1.4 * B, foot(BL, FW), 1, foot(BL, FX), 2 * B, foot(BL, FY), 1.4 * B, foot(BL, FZ), -2.4 * B,
                foot(BR, FW), 1, foot(BR, FX), -2 * B, foot(BR, FY), 1.4 * B, foot(BR, FZ), -2.4 * B);
        eat = new Track(null).key(0, HY, -6.5 * B, HZ, -1.5 * B, HP, -48, PITCH, -7, BY, -.6 * B, TCP, 20).key(.3, JAW, 6).key(.42, JAW, 34, HP, -40, HY, -5.8 * B).slam(.54, JAW, 0, HP, -52, HY, -6.7 * B)
                .key(.8, HR, 14, JAW, 0).key(1, JAW, 24, HR, -12).slam(1.1, JAW, 2).key(1.4, JAW, 22, HR, 8).slam(1.5, JAW, 0, HR, 0, HP, -48, HY, -6.5 * B).key(1.9, HR, 0).loop(0, 1.9);
        cower = new Track(null).key(0, BY, -2.4 * B, PITCH, -6, HY, -5 * B, HZ, 2 * B, HP, 8, EAR, -1.2, TP, -40, TCP, -60, LID, .15, OPEN2, .25, LIFT2, -30, BX, .05 * B).key(.05, BX, -.12 * B).key(.1, BX, .05 * B).loop(0, .1);
        talk = new Track(null).key(0, HR, 0).key(.6, HR, 14, EAR, .5).key(1.7, HR, 12, EAR, .4).key(2.1, HR, -13, EAR, .6).key(3.3, HR, -12, EAR, .2).key(3.8, HR, 0, EAR, 0).loop(0, 3.8);
        dance = new Track(null).key(0, HR, -10, ROLL, 7, BY, 0, TCW, 90, HX, .5 * B).key(.13, BY, 2 * B).key(.26, BY, -.6 * B, ROLL, -7, HR, 10, TCW, -90, HX, -.5 * B, OPEN2, .7, LIFT2, 40).key(.39, BY, 2 * B)
                .key(.52, BY, 0, ROLL, 7, HR, -10, TCW, 90, HX, .5 * B, OPEN2, 0, LIFT2, 0).loop(0, .52);
        // Leaning into it with its eyes half shut.
        happy = new Track(null).key(0, LID, .55, HP, 14, HR, 16, EAR, -.35).key(1.6, HR, 10, HP, 18, LID, .7).key(3.2, HR, 16, HP, 14, LID, .55).loop(0, 3.2);

        idles = new Track[]{yawn(), scratch(), sneeze(), chaseTail(), listen(), stretch()};
        acting();
    }

    private Track yawn() {
        return new Track(null).key(.5, HP, 6, LID, .3).key(1.2, JAW, 52, HP, 26, LID, 1, EAR, -1, TONGUE, .3, HY, 1.2 * B, LUNG, 1.2, OPEN2, .35, LIFT2, 10).key(1.75, JAW, 58, HP, 30, LID, 1, EAR, -1.1, TONGUE, 1, HR, 7, OPEN2, .5, LIFT2, 16)
                .slam(2.05, JAW, 0, TONGUE, 0, HP, 0).key(2.2, LID, .5, HR, 0).key(2.6, HP, -4, EAR, 0, LID, 0, LUNG, 0, HY, 0, OPEN2, 0, LIFT2, 0).key(2.9, HP, 0);
    }

    private Track scratch() {
        // Up on three legs with a back foot going behind its ear.
        Track t = new Track(null).key(.35, foot(BR, FW), 1, foot(BR, FX), 1.6 * B, foot(BR, FY), 4 * B, foot(BR, FZ), -5 * B, ROLL, 9, HR, -30, HX, 1.4 * B, HY, -1 * B, HW, -18, LID, .7, BY, -1 * B, TCW, -50);
        for (int i = 0; i < 9; i++) t.key(.42 + i * .13, foot(BR, FY), 6.2 * B, foot(BR, FP), 30, HR, -34).key(.485 + i * .13, foot(BR, FY), 4.6 * B, foot(BR, FP), 0, HR, -27);
        return t.key(1.8, LID, .7).rest(2.15);
    }

    private Track sneeze() {
        return new Track(null).key(.4, HP, 12, LID, .4, JAW, 8).key(.7, HP, 9, JAW, 5).key(1.0, HP, 26, JAW, 22, LID, 1, EAR, -.6, HZ, 1 * B, LUNG, 1.2).slam(1.09, HP, -34, JAW, 40, HY, -2.4 * B, HZ, -1 * B, EAR, .9, BY, -1 * B)
                .ease(1.3, JAW, 0, HP, -20, LUNG, 0).key(1.6, HP, 4, HY, 0, HZ, 0, BY, 0, LID, .1, EAR, .9).key(1.72, HR, 20).key(1.84, HR, -20).key(1.96, HR, 16).key(2.08, HR, -10).key(2.3, HR, 0, HP, 0, LID, 0, EAR, 0);
    }

    private Track chaseTail() {
        return new Track(null).key(.4, HW, 95, HX, -4 * B, HZ, 3.4 * B, HY, -2 * B, BEND, 26, TCW, 150, EAR, .8, HP, -12).key(.9, HW, 100, TCW, 90).slam(1.02, JAW, 30, TCW, 200, HW, 116).key(1.1, JAW, 4)
                .key(1.5, HW, 110, TCW, 190).key(1.8, HW, 60, TCW, 60, JAW, 0).key(2.3, HW, 0, HX, 0, HZ, 0, HY, 0, BEND, 0, TCW, 0, EAR, 0, HP, 0);
    }

    private Track listen() {
        return new Track(null).ease(.16, EAR, 1.2, HY, 1.6 * B, HR, 22, LID, -.1).key(1.0, HR, 24, EAR, 1).ease(1.16, HR, -24, HW, 14).key(2.0, HR, -22, EAR, 1.1).key(2.4, HR, 0, HW, 0, EAR, 0, HY, 0, LID, 0);
    }

    private Track stretch() {
        return new Track(null).key(.6, PITCH, -20, BY, .2 * B, HY, -4 * B, HZ, -2.2 * B, HP, 20, foot(FL, FW), 1, foot(FL, FZ), -3 * B, foot(FR, FW), 1, foot(FR, FZ), -3 * B, TP, 34, OPEN2, .9, LIFT2, 34, LID, .8, TCP, 50)
                .key(1.3, PITCH, -23, OPEN2, 1, LIFT2, 46, LID, 1, JAW, 14, foot(FL, FZ), -3.4 * B, foot(FR, FZ), -3.4 * B).key(1.7, OPEN2, 0, LIFT2, 0, JAW, 0, PITCH, 0, BY, 0, LID, .3, HY, 0, HZ, 0, HP, 0, TP, 0, TCP, 0)
                .key(2.0, foot(FL, FW), 0, foot(FR, FW), 0, LID, 0);
    }

    private void acting() {
        act("spark", .34, .44, .85, 7, 20).key(.24, HZ, 2.2 * B, HY, .8 * B, HP, 20, LUNG, 2, EAR, -.8, PITCH, 7, BZ, .8 * B, OPEN2, .55, LIFT2, 34, LID, .25).slam(.34, HZ, -2.6 * B, HY, -.6 * B, HP, -6, JAW, 40, PITCH, -6, BZ, -1 * B, LUNG, 0, OPEN2, .8, LIFT2, -10)
                .key(.44, JAW, 34, HZ, -2 * B).key(.62, JAW, 0, LID, 0, HR, 10, EAR, .6).key(.85, HZ, 0, HY, 0, HP, 0, EAR, 0, PITCH, 0, BZ, 0, OPEN2, 0, LIFT2, 0, HR, 0);
        act("chirp", .12, .2, .6, 0, 0).key(.12, HP, 24, JAW, 30, HY, 1.2 * B, EAR, .9, LUNG, .6).key(.22, JAW, 6).key(.3, JAW, 26, HP, 28).key(.42, JAW, 0, HR, 9).key(.6, HP, 0, HY, 0, EAR, 0, LUNG, 0, HR, 0);
        Track shake = act("shake", .2, .8, 1.15, 0, 0).key(.18, HY, -1.4 * B, LID, .8, BY, -.7 * B, OPEN2, .2);
        for (int i = 0; i < 6; i++) shake.key(.25 + i * .1, HR, i % 2 == 0 ? 34 : -34, ROLL, i % 2 == 0 ? -12 : 12, TCW, i % 2 == 0 ? 120 : -120, EAR, i % 2 == 0 ? 1 : -1);
        shake.rest(1.05);
        act("look", .2, 1.2, 1.5, 0, 0).ease(.16, HY, 1.6 * B, EAR, 1.2, HR, 18, PITCH, 4).key(.7, HR, 18).ease(.84, HR, -18).rest(1.4);
        act("hop", .14, .4, .62, 1, 0).key(.13, BY, -1.8 * B, HY, -.6 * B, EAR, -.5).ease(.27, BY, 5.5 * B, PITCH, 12, OPEN2, .8, LIFT2, 50, EAR, -1).key(.3, foot(FL, FW), 1, foot(FL, FY), 5.5 * B, foot(FR, FW), 1, foot(FR, FY), 5.5 * B, foot(BL, FW), 1, foot(BL, FY), 4.6 * B,
                foot(BL, FP), 50, foot(BR, FW), 1, foot(BR, FY), 4.6 * B, foot(BR, FP), 50).slam(.42, BY, -1.6 * B, PITCH, -5, foot(FL, FY), 0, foot(FR, FY), 0, foot(BL, FY), 0, foot(BR, FY), 0, foot(BL, FP), 0, foot(BR, FP), 0, LIFT2, 0).rest(.6);
        act("startle", .05, .3, 1.1, 0, 0).ease(.1, BY, 4.5 * B, HY, 1.6 * B, EAR, 1.3, LID, -.2, PITCH, 16, OPEN2, 1, LIFT2, 55, TP, 50, TCP, 90, JAW, 16, BZ, 1.5 * B, foot(FL, FW), 1, foot(FL, FY), 4.5 * B, foot(FL, FX), -1.5 * B, foot(FR, FW), 1, foot(FR, FY), 4.5 * B,
                foot(FR, FX), 1.5 * B, foot(BL, FW), 1, foot(BL, FY), 3.4 * B, foot(BR, FW), 1, foot(BR, FY), 3.4 * B).slam(.27, BY, -2 * B, foot(FL, FY), 0, foot(FR, FY), 0, foot(BL, FY), 0, foot(BR, FY), 0, HY, -2.2 * B, PITCH, 0)
                .key(.6, EAR, 1.1, OPEN2, .6, LIFT2, 30, HY, -1.6 * B, LID, -.1, BY, -1.4 * B).key(.75, HW, 0).key(.8, HW, 12, TCP, 60).rest(1.08);
        // Between us and whatever it is: as big as it can make itself, which is not very.
        act("stand", .2, 3, 3.6, 0, 0).ease(.22, BY, .8 * B, PITCH, 16, HY, 2.2 * B, HZ, -.8 * B, HP, 4, EAR, -1, OPEN2, 1, LIFT2, 62, TP, 46, TCP, 60, JAW, 12, LID, -.1, foot(FL, FW), 1, foot(FL, FX), -1.2 * B, foot(FR, FW), 1, foot(FR, FX), 1.2 * B)
                .slam(.55, JAW, 46, HZ, -2.2 * B, HY, 1.2 * B, HP, 10, LIFT2, 52).key(1.1, JAW, 40, HR, 5, LIFT2, 60).key(1.3, JAW, 12, HR, 0).key(1.8, LIFT2, 66, TCW, 20).key(2.4, LIFT2, 58, TCW, -20).rest(3.5).cue(.5, "roar", "mouth", 1);
        // Up on its back legs, front feet paddling, and the look.
        Track beg = act("beg", .3, 2.2, 2.6, 0, 0).key(.32, PITCH, 58, BY, -1.4 * B, BZ, 1.6 * B, HY, 2 * B, HZ, 1.6 * B, HP, 10, EAR, .8, TP, -52, TCP, 20, OPEN2, .5, LIFT2, 10, foot(FL, FW), 1, foot(FR, FW), 1, foot(FL, FY), 8 * B, foot(FR, FY), 8 * B, foot(FL, FZ), 1.4 * B,
                foot(FR, FZ), 1.4 * B, foot(FL, FP), 60, foot(FR, FP), 60, LID, -.15);
        for (int i = 0; i < 7; i++) beg.key(.45 + i * .23, foot(FL, FY), (i % 2 == 0 ? 10 : 7.4) * B, foot(FR, FY), (i % 2 == 0 ? 7.4 : 10) * B, HR, i % 4 < 2 ? 14 : -12, OPEN2, i % 2 == 0 ? .7 : .35, TCW, i % 2 == 0 ? 80 : -80);
        beg.rest(2.55);
        act("pounce", .42, .62, 1.1, 2.4, 60).key(.18, BY, -2 * B, PITCH, -8, HY, -2.6 * B, TCP, 40, EAR, -.6).key(.28, YAW, 6, TCW, 60).key(.34, YAW, -6, TCW, -60, BY, -2.4 * B, BZ, 1 * B).ease(.46, YAW, 0, BY, 6 * B, PITCH, 14, BZ, -4 * B, OPEN2, 1, LIFT2, 50, JAW, 30,
                foot(FL, FW), 1, foot(FL, FY), 8 * B, foot(FL, FZ), -6 * B, foot(FR, FW), 1, foot(FR, FY), 8 * B, foot(FR, FZ), -6 * B, foot(BL, FW), 1, foot(BL, FY), 3 * B, foot(BL, FZ), 1 * B, foot(BL, FP), 60, foot(BR, FW), 1, foot(BR, FY), 3 * B, foot(BR, FZ), 1 * B, foot(BR, FP), 60)
                .slam(.6, BY, -1.8 * B, PITCH, -8, foot(FL, FY), 0, foot(FR, FY), 0, foot(BL, FY), 0, foot(BR, FY), 0, foot(BL, FP), 0, foot(BR, FP), 0, HY, -3 * B, LIFT2, 10).slam(.66, JAW, 2).key(.8, TCW, 90).rest(1.08);
        act("bite", .22, .3, .6, 1.3, 50).key(.16, HZ, 1.8 * B, HP, 12, JAW, 34, PITCH, 4, EAR, -.7).slam(.24, HZ, -3 * B, HP, -10, HY, -1 * B, JAW, 40, PITCH, -4, BZ, -1.2 * B).slam(.29, JAW, 0).key(.4, HR, 16).rest(.6);
        act("breath", .5, 1.3, 1.7, 6, 40).key(.4, HP, 24, HZ, 2 * B, LUNG, 2.6, EAR, -1, PITCH, 8, OPEN2, .7, LIFT2, 30, LID, .3).slam(.5, HP, -6, HZ, -2.4 * B, JAW, 44, PITCH, -4, LIFT2, -8).key(.9, HP, -4, HW, 14, LUNG, 1, JAW, 48).key(1.25, HW, -14, LUNG, 0, JAW, 40).rest(1.65);
        act("fetch", .25, .35, 1.2, 1, 0).key(.22, HY, -6.6 * B, HZ, -2 * B, HP, -45, JAW, 34, PITCH, -8, BY, -.6 * B).slam(.32, JAW, 8).key(.55, HY, 1.6 * B, HZ, 0, HP, 20, EAR, 1, TCP, 60, PITCH, 3).key(.7, TCW, 80).key(.85, TCW, -80).key(1.0, TCW, 80).rest(1.2);
        act("purr", .3, 3.2, 3.6, 0, 0).key(.4, LID, .75, HP, 16, HR, 18, EAR, -.4, HX, 1.4 * B, ROLL, -5).key(1.1, HR, -8, HX, -.8 * B, HP, 20, ROLL, 3).key(1.9, HR, 20, HX, 1.6 * B, HP, 14, ROLL, -6).key(2.7, HR, -6, HX, -.6 * B, ROLL, 3, LID, .9).rest(3.6);
        // Nose to the ground, this way and that, tail straight up; stops dead at the good bit, and has to be sure.
        Track sniff = act("sniff", .4, 3, 3.7, 0, 0).key(.4, HY, -6.7 * B, HZ, -1.2 * B, HP, -42, PITCH, -11, BY, -.4 * B, TP, 46, TCP, 34, EAR, -.3);
        for (int i = 0; i < 9; i++) sniff.key(.5 + i * .17, HX, (i % 4 < 2 ? 1.5 : -1.5) * B, HW, i % 4 < 2 ? -17 : 17, HP, i % 2 == 0 ? -36 : -45, LUNG, i % 2 == 0 ? .8 : 0);
        sniff.key(2.1, HX, .5 * B, HW, -5, HP, -46, EAR, 1.1, LUNG, .8).key(2.2, HP, -40, LUNG, 0).key(2.3, HP, -47, LUNG, .8).key(2.4, HP, -40, LUNG, 0, LID, -.15).key(2.55, HP, -47, LUNG, 1, HZ, -2 * B).key(3, HP, -46, TCW, 40).key(3.12, TCW, -40).key(3.24, TCW, 40).rest(3.65);
        sniff.cue(.55, "sniff", "mouth", 1).cue(1.25, "sniff", "mouth", 1).cue(2.2, "sniff", "mouth", 1);
        // It has found a button. Up on its toes with it, all round the house, and everybody is to look.
        Track proud = act("proud", .3, 3.2, 3.9, 0, 0).key(.35, HY, 2.2 * B, HZ, 1.2 * B, HP, 21, PITCH, 13, BY, .7 * B, TP, 44, TCP, 40, EAR, .9, LID, .42, OPEN2, .4, LIFT2, 26, JAW, 7);
        for (int i = 0; i < 11; i++) {
            int up = i % 2 == 0 ? FL : FR, down = i % 2 == 0 ? FR : FL, back = i % 2 == 0 ? BR : BL, other = i % 2 == 0 ? BL : BR;
            proud.key(.45 + i * .25, foot(up, FW), 1, foot(up, FY), 3.4 * B, foot(up, FZ), -1.6 * B, foot(up, FP), 40, foot(back, FW), 1, foot(back, FY), 1.4 * B, foot(down, FY), 0, foot(down, FZ), 0, foot(down, FP), 0, foot(other, FY), 0,
                    BY, 1.2 * B, HW, i % 6 < 3 ? 17 : -17, HR, i % 6 < 3 ? -8 : 8, TCW, i % 2 == 0 ? 50 : -50).key(.57 + i * .25, foot(up, FY), 0, foot(up, FZ), 0, foot(up, FP), 0, foot(back, FY), 0, BY, .3 * B);
        }
        proud.rest(3.85);
        // There is a hen. Off the ground, down flat, behind both its own wings, and then one look out from under to see whether it has gone. It has not.
        Track hen = act("hen", .05, 3.4, 4.0, 0, 0).ease(.1, BY, 4.8 * B, HY, 1.6 * B, EAR, 1.3, LID, -.2, PITCH, 15, OPEN2, 1, LIFT2, 55, TP, 50, TCP, 90, JAW, 18, BZ, 2 * B, foot(FL, FW), 1, foot(FL, FY), 4.6 * B, foot(FL, FX), -1.4 * B, foot(FR, FW), 1, foot(FR, FY), 4.6 * B, foot(FR, FX), 1.4 * B,
                foot(BL, FW), 1, foot(BL, FY), 3.6 * B, foot(BR, FW), 1, foot(BR, FY), 3.6 * B).slam(.3, BY, -2.6 * B, BZ, 4 * B, PITCH, -4, JAW, 0, HY, -5.6 * B, HZ, 2.6 * B, HP, -16, EAR, -1.2, LID, 1, TP, -40, TCP, -50, OPEN2, .55, LIFT2, 4, SWEEP2, 60,
                foot(FL, FY), 0, foot(FR, FY), 0, foot(BL, FY), 0, foot(BR, FY), 0, foot(FL, FZ), 1.6 * B, foot(FR, FZ), 1.6 * B);
        for (int i = 0; i < 14; i++) hen.key(.4 + i * .09, BX, (i % 2 == 0 ? .14 : -.14) * B);
        hen.key(1.7, BX, 0, LID, 1, HP, -16).ease(1.95, LID, -.1, HP, 6, HY, -3.6 * B, HR, 14, EAR, .5).key(2.6, HP, 6, HR, 12, LID, -.1).slam(2.72, LID, 1, HP, -16, HY, -5.8 * B, HR, 0, EAR, -1.3);
        for (int i = 0; i < 7; i++) hen.key(2.8 + i * .08, BX, (i % 2 == 0 ? .14 : -.14) * B);
        hen.rest(3.95);
        hen.cue(.05, "chirp", "mouth", 1.4);
        broken = new Track(null).key(0, BY, -2.6 * B, HY, -5 * B, HP, -12, LID, .6, EAR, -1, OPEN2, .4, LIFT2, -34, TP, -30, HR, 10).key(.5, HR, -10).key(1, HR, 10).loop(0, 1);
        // It does not die, but it can be knocked out of a fight.
        dying = new Track(null).ease(.2, HP, 30, JAW, 34, EAR, 1, OPEN2, .8, LIFT2, 40, BY, 1 * B).key(.7, BY, -3.4 * B, ROLL, 74, HP, -10, HY, -7 * B, HR, 60, LID, 1, JAW, 8, EAR, -1, LIFT2, -20, TP, -30, foot(FL, FW), 1, foot(FR, FW), 1, foot(BL, FW), 1, foot(BR, FW), 1,
                foot(FL, FY), 5 * B, foot(BL, FY), 5 * B, foot(FL, FX), 5 * B, foot(BL, FX), 5 * B, foot(FR, FX), 2 * B, foot(BR, FX), 2 * B, foot(FL, FP), 40, foot(BL, FP), 40).key(1.1, OPEN2, .3, JAW, 3);
    }

    @Override
    protected void living(Kept k, Motion m, float[] c) {
        boolean asleep = m.mood == Motion.SLEEP, busy = m.act != null || m.dead >= 0 || m.broken > 0;
        float slow = asleep ? 1.1f : 2.2f, awake = asleep ? 1 - m.moodIn : 1, t = m.time, still = 1 - k.going;
        c[LUNG] += Math.sin(t * slow) * (asleep ? 1.1f : .5f);
        c[BY] += Math.sin(t * slow) * .1f * B;
        c[LID] += blink(t, m.seed) * awake;
        Track mood = m.mood == Motion.SIT ? sit : m.mood == Motion.SLEEP ? sleep : m.mood == Motion.EAT ? eat : m.mood == Motion.COWER ? cower : m.mood == Motion.TALK ? talk : m.mood == Motion.DANCE ? dance : null;
        if (asleep && m.guard > 0) {
            nest.add(t, m.moodIn * m.guard, c);
            sleep.add(t, m.moodIn * (1 - m.guard), c);
        } else if (mood != null) mood.add(t, m.moodIn, c);
        if (asleep) {
            // An ear or the tip of the tail goes now and then: it is dreaming.
            float twitch = blink(t * .7f, m.seed + 40);
            c[EAR] += twitch * 1.2f * m.moodIn;
            c[TCW] += twitch * 26 * m.moodIn;
            return;
        }
        // It looks about in quick small turns, less when it has seen something.
        float idle = (1 - m.alert) * still * (busy ? 0 : 1);
        c[HW] += glance(t, m.seed, 1.7f) * 30 * idle;
        c[HP] += glance(t, m.seed + 11, 2.3f) * 12 * idle;
        c[HR] += glance(t, m.seed + 23, 2.9f) * 9 * idle;
        c[EAR] += glance(t, m.seed + 31, 1.3f) * .35f + .5f * m.alert - .45f * k.going * Math.min(1, k.speed / 4);
        // The tail says how it feels.
        float glad = Math.max(0, m.extra);
        c[TCW] += Math.sin(t * (3 + 7 * glad)) * (18 + 60 * glad) + Math.sin(t * .7) * 25 * still;
        if (busy || k.speed > .4f) return;
        if (m.mood == Motion.SIT && glad > .7f) happy.add(t, Math.min(1, (glad - .7f) * 5) * m.moodIn, c);
        // Every so often it does something for no reason.
        if (m.mood == Motion.STAND || m.mood == Motion.SIT) {
            float every = 7.5f, w = t / every;
            int n = (int) Math.floor(w);
            float at = (w - n) * every - chance(m.seed + 50, n) * 4;
            if (at > 0 && at < 3.2f && m.alert < .5f && chance(m.seed + 51, n) < .75f) {
                int which = (int) (chance(m.seed + 52, n) * idles.length);
                if (m.mood == Motion.SIT && which == 5) which = 0;
                idles[which].add(at, 1, c);
            }
        }
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        float[] c = k.c;
        for (int i = 0; i < 2; i++) {
            float shut = Math.max(.001f, Math.min(1, c[LID] + (m.dead > .5f ? 1 : 0)));
            p.set[lids[i].index * 9 + 7] = shut;
            int e = ears[i].index * 9;
            float up = c[EAR] * 26, s = i == 0 ? 1 : -1;
            p.set[e] = rad(up);
            p.set[e + 1] = rad(-s * Math.max(0, up) * .9f);
        }
        // The helmet does not breathe with it, and stands where it stands.
        float there = m.mood == Motion.SLEEP ? Math.max(.001f, Math.min(1, m.guard * 1.5f) * Math.min(1, m.moodIn * 2)) : .001f;
        int g = helmet.index * 9;
        p.set[g + 6] = p.set[g + 7] = p.set[g + 8] = there;
        float has = m.act != null && m.act.name.equals("proud") && m.actTime > .05f && m.actTime < 3.6f ? 1 : .001f;
        int b = find.index * 9;
        p.set[b + 6] = p.set[b + 7] = p.set[b + 8] = has;
        int t = tongue.index * 9;
        float out = Math.max(0, c[TONGUE]);
        p.set[t + 5] = -out * 2.5f;
        p.set[t] = rad(out * 24);
    }

    // ---- boxes

    private static Paint hide(int belly) {
        return (f, x, y, z, u, v, w, h) -> {
            if (f == Paint.DOWN) return Hide.of(BELLY, (Hide.wrap(z, 2) == 0 ? 1 : 2));
            if (f != Paint.UP && v >= h - belly) return Hide.of(BELLY, v == h - belly ? 3 : Hide.wrap(Hide.along(f, x, z), 3) == 0 ? 1 : 2);
            int i = 3;
            if (f == Paint.UP) {
                i = x == 0 || x == -1 ? 1 : 3;
                if (Hide.wrap(z, 4) == 1 && (x == 2 || x == -3)) i = 4;
                if (Hide.wrap(z, 4) == 3 && (x == 1 || x == -2)) i = 2;
            } else {
                if (v == 0) i = 4;
                else if (v >= h - belly - 1) i = 2;
                int a = Hide.along(f, x, z), s = Hide.wrap(a + (v / 2 & 1) * 2, 4);
                if (v % 2 == 1 && s == 0 && v < h - belly) i -= 1;
            }
            return Hide.of(HIDE, i);
        };
    }

    private void build() {
        Paint hide = hide(0), low = hide(2), flank = hide(1), horn = Hide.horn(HORN, 1, 0, 3, true);
        Paint claw = Hide.drawn(hide, "c", new int[]{HORN[3]}, Paint.NORTH, "....", "c.cc");
        hips = model.root("hips", 0, 5.8, 3.4).box(-3, -2.6, -2.4, 6, 5, 5, flank);
        chest = hips.bone("body", 0, .4, -1.8).box(-3.5, -3.2, -5.2, 7, 6, 6, low);
        ribs = new Model.Bone[]{chest.bone("ribs", 0, -.8, -2).box(-3, -2.8, -3, 6, 4, 6, low)};
        // A row of soft nubs down its back.
        chest.box(-.5, 2.8, -3.6, 1, 1, 2, Hide.plain(SKIN[2])).box(-.5, 2.8, -.6, 1, 1, 2, Hide.plain(SKIN[2]));
        hips.box(-.5, 2.4, .6, 1, 1, 1, Hide.plain(SKIN[2]));
        neck = new Model.Bone[2];
        neck[0] = chest.bone("neck1", 0, 1.2, -4.4).box(-2, -2, -2.6, 4, 4, 3, low);
        neck[1] = neck[0].bone("neck2", 0, 0, -2).box(-2, -2, -2.6, 4, 4, 3, low);
        head = neck[1].bone("head", 0, 0, -2);
        headX = 0;
        headY = 10.8f;
        headZ = -4.6f;
        // The face: big eyes low and wide apart, wrapped round the corners.
        int[] ink = {DARK, AMBER, GOLD, GLINT, HIDE[2], HIDE[4], HIDE[5], RUST, HIDE[2]};
        Paint skull = Hide.drawn(Hide.drawn(hide, "kagwdlhrm", ink, Paint.NORTH,
                "..l..l..",
                "ddm..mdd",
                "wk....kw",
                "ak....ka",
                "rg....gr"), "kagwdlhrm", ink, Paint.WEST,
                "......",
                "dd....",
                "gam...",
                "aam...",
                "rrm...",
                "..d.d.");
        head.box(-4, -1.6, -5.6, 8, 6, 6, skull);
        Paint muzzle = Hide.drawn(hide, "nl", new int[]{HIDE[0], HIDE[5]}, Paint.NORTH, "n..n", "l..l");
        head.box(-2, -1.1, -8, 4, 2, 3, muzzle);
        // Two teeth it is very proud of.
        head.box(-1.9, -1.9, -7.7, 1, 1, 1, Hide.plain(HORN[3])).box(.9, -1.9, -7.7, 1, 1, 1, Hide.plain(HORN[3]));
        head.box(-3.2, 3.8, -2.6, 2, 1, 2, Hide.plain(HORN[0])).box(1.2, 3.8, -2.6, 2, 1, 2, Hide.plain(HORN[0])).box(-3.2, 4.2, -1.8, 1, 1, 3, 24, 0, 0, Hide.plain(HORN[2])).box(2.2, 4.2, -1.8, 1, 1, 3, 24, 0, 0, Hide.plain(HORN[2]));
        head.box(-.5, 4.1, -4.2, 1, 1, 3, Hide.plain(SKIN[2]));
        jaw = head.bone("jaw", 0, -1, -1.4).box(-2, -1.4, -6, 4, 1, 7, (f, x, y, z, u, v, w, h) -> f == Paint.UP ? SKIN[1] : Hide.of(BELLY, f == Paint.DOWN ? 2 : 3));
        jaw.bone("tongue", 0, -.6, -1.5).box(-1, 0, -3.6, 2, 1, 4, Hide.plain(SKIN[3]));
        head.bone("mouth", 0, -1.2, -8);
        Paint lid = (f, x, y, z, u, v, w, h) -> v == h - 1 ? HIDE[1] : HIDE[3];
        Paint fin = (f, x, y, z, u, v, w, h) -> {
            // A leaf of skin on three spokes.
            boolean edge = z >= 3 && (y == -2 || y == 2) || z == 4 && y != 0;
            return edge ? 0 : y == 0 && z < 4 ? HIDE[3] : z == 0 ? HIDE[2] : Hide.of(SKIN, 3 - z / 2);
        };
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? -1 : 1;
            String n = i == 0 ? "L" : "R";
            lids[i] = head.bone("lid" + n, s * 2.65, 2.55, -4.2).box(-1.5, -3, -1.5, 3, 3, 3, lid);
            ears[i] = head.bone("ear" + n, s * 3.9, 1.6, -1.2).turned(14, s * 34, 0).box(-.5, -2, 0, 1, 5, 5, fin);
        }
        tail = new Model.Bone[7];
        double[] len = {2.6, 2.6, 2.4, 2.2, 2, 2, 2};
        int[] wide = {4, 3, 3, 2, 2, 1, 1};
        Model.Bone at = hips;
        for (int i = 0; i < 7; i++) {
            at = i == 0 ? hips.bone("tail1", 0, .6, 2) : at.bone("tail" + (i + 1), 0, 0, len[i - 1]);
            tail[i] = at.box(-wide[i] / 2.0, -wide[i] / 2.0, -.3, wide[i], wide[i], 3, wide[i] > 2 ? flank : hide);
        }
        at.box(-1.5, -.5, 1.4, 3, 1, 3, (f, x, y, z, u, v, w, h) -> z == 3 && x != -1 ? 0 : x == -1 ? HIDE[3] : Hide.of(SKIN, 3));
        tailThick = new float[]{2, 1.6f, 1.5f, 1, 1, .6f, .6f};
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            int s = i % 2 == 0 ? -1 : 1;
            String n = (front ? "F" : "B") + (s < 0 ? "L" : "R");
            Model.Bone up = (front ? chest : hips).bone("thigh" + n, s * (front ? 2.9 : 2.7), front ? -1.2 : -.6, front ? -3.4 : .4);
            up.box(-1.5, front ? -3 : -3.4, -1.6, 3, 4, front ? 3 : 4, hide);
            Model.Bone low2 = up.bone("shin" + n, 0, front ? -2.4 : -2.8, 0).box(-1, front ? -2.4 : -2.8, -1, 2, 3, 2, hide);
            Model.Bone heel = low2.bone("heel" + n, 0, front ? -1.8 : -2.2, 0).box(-1, -1.4, -1, 2, 2, 2, hide);
            Model.Bone toe = heel.bone("foot" + n, 0, -1.2, 0).box(-2, 0, -3, 4, 2, 4, claw);
            legs[i] = new Limb(up, low2, heel, toe, s * 3.2f, front ? -1.6f : 4, front ? 1 : -1, .25f, front ? 6 : 22);
        }
        Wing.Skin skin = (bay, across, along, u, v) -> {
            if (along > .99f - .16f * (float) Math.sin(across * Math.PI)) return 0;
            return across < .16f ? SKIN[1] : along > .62f ? SKIN[3] : SKIN[2];
        };
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? -1 : 1;
            Wing w = wings[i] = new Wing(s, chest, hips, 2.6, 2.1, -1.6, 3, 3.4, new double[]{4.2, 4, 3.6}, new double[]{4.4, 3.6, 2.6}, new double[]{-30, 26, -6, -44, -80}, new double[]{-64, 122, -78, -88, -100});
            w.foldLift = 66;
            w.foldSweep = -8;
            w.foldRise = 18;
            w.seam(3, 1.2, 1, 2.6, 1, 1.4).skin(model, skin);
            w.arm.box(s < 0 ? -3.4 : -.4, -1, -1, 4, 2, 2, hide);
            w.fore.box(s < 0 ? -3.6 : 0, -.5, -.5, 4, 1, 1, hide);
            for (int f = 0; f < 3; f++) {
                w.near[f].box(s < 0 ? -4 : 0, -.5, -.5, 4, 1, 1, Hide.plain(HIDE[2 + f % 2]));
                w.far[f].box(s < 0 ? -4 + f : 0, -.4, -.4, 4 - f, 1, 1, Hide.plain(HIDE[1]));
            }
        }
        chest.bone("saddle", 0, 3, -2);
        // What it has found: a brass button with four holes, held where nobody can miss it.
        head.bone("find", 0, -1.4, -8).box(-2, -2.2, -1, 4, 4, 1, (f, x, y, z, u, v, w, h) -> {
            boolean corner = (u == 0 || u == w - 1) && (v == 0 || v == h - 1);
            return f == Paint.NORTH || f == Paint.SOUTH ? corner ? 0 : u > 0 && u < 3 && v > 0 && v < 3 ? (u + v) % 2 == 0 ? 0xFF5A3A1C : 0xFFB9832F : v == 0 ? 0xFFFFE79A : 0xFFE0AE4A : 0xFFB9832F;
        });
        helmet();
    }

    /** A soldier's helmet lying on its crown, with straw in it. A little wider than it needs to be: it was a big soldier. */
    private void helmet() {
        final int[] steel = Hide.ramp(0x23262E, 0x3E444E, 0x636C76, 0x929BA2, 0xCBD2D2);
        final int[] straw = Hide.ramp(0x6E4E22, 0xA17A34, 0xCDA651, 0xEBCF84);
        Model.Bone b = model.root("helmet", 0, 0, 0);
        Paint metal = (f, x, y, z, u, v, w, h) -> {
            int i = f == Paint.UP ? 3 : f == Paint.DOWN ? 0 : f == Paint.NORTH || f == Paint.WEST ? 3 : 2;
            if (v == 0 && f != Paint.UP) i++;
            // Dents, rust along the bottom, and the rivets.
            if (Hide.pick(u / 2, v / 2, 61) % 9 == 0) i--;
            if (f != Paint.UP && v == h - 1 && Hide.pick(u, 1, 62) % 5 == 0) return 0xFF5C4038;
            return Hide.of(steel, i);
        };
        Paint band = (f, x, y, z, u, v, w, h) -> f == Paint.UP || f == Paint.DOWN ? 0xFF8C6428 : u % 4 == 1 ? 0xFFFFE08C : v == 0 ? 0xFFC9953F : 0xFF94692B;
        b.box(-3, 0, -3.5, 6, 1, 7, metal).box(-5, 1, -5, 10, 2, 10, metal);
        // Round the sides, open above; the corners are cut off, because heads are round.
        b.box(-5, 3, -6, 10, 3, 1, metal).box(-5, 3, 5, 10, 3, 1, metal).box(-6, 3, -5, 1, 3, 10, metal).box(5, 3, -5, 1, 3, 10, metal);
        b.box(-5.5, 5.4, -6.5, 11, 1, 1, band).box(-5.5, 5.4, 5.5, 11, 1, 1, band).box(-6.5, 5.4, -5.5, 1, 1, 11, band).box(5.5, 5.4, -5.5, 1, 1, 11, band);
        // What hung down over the cheeks and the neck stands up now, and the comb it was so proud of is bent flat under it.
        Paint cheek = (f, x, y, z, u, v, w, h) -> {
            boolean side = f == Paint.EAST || f == Paint.WEST;
            if (side && v == 0 && (u == 0 || u == w - 1)) return 0;
            return side && (v == 0 || v == 1 && (u == 0 || u == w - 1)) ? 0xFFC9953F : side && u == w / 2 && v == 2 ? 0xFFFFE08C : metal.at(f, x, y, z, u, v, w, h);
        };
        b.box(-6.3, 5.4, -4.5, 1, 5, 5, 0, 0, 9, cheek).box(5.3, 5.4, -4.5, 1, 5, 5, 0, 0, -9, cheek).box(-3, 5.4, 5.6, 6, 3, 1, 14, 0, 0, metal);
        Paint comb = (f, x, y, z, u, v, w, h) -> f == Paint.UP || f == Paint.DOWN || f == Paint.EAST || f == Paint.WEST ? Hide.pick(z, 1, 64) % 3 == 0 ? 0xFF6E1826 : z % 2 == 0 ? 0xFF9C2430 : 0xFFC23A36 : 0xFF7E1C28;
        b.box(2.2, .2, -5.5, 4, 1, 11, 0, 0, 12, comb).box(4.6, .1, 3.5, 3, 1, 5, 0, 24, 8, comb);
        Paint bed = (f, x, y, z, u, v, w, h) -> Hide.of(straw, (Hide.pick(x + z, x / 3, 63) % 4 + (f == Paint.UP ? 1 : 0)) % 4);
        b.box(-5, 3, -5, 10, 1, 10, bed);
        for (int i = 0; i < 9; i++) {
            double a = i * .7 + .3;
            b.box(Math.sin(a) * 5 - .5, 5.4, Math.cos(a) * 5 - .5, 1, 1, 3, -20 + i * 7 % 30, Math.toDegrees(a) + i * 23 % 40, 0, Hide.plain(straw[1 + i % 3]));
        }
    }
}
