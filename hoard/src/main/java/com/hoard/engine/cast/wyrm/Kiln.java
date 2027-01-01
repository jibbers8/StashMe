package com.hoard.engine.cast.wyrm;

import static com.hoard.engine.cast.wyrm.Hide.*;
import static com.hoard.engine.cast.wyrm.Pull.*;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * He keeps the fire. A furnace that ate its smith: brick for a belly, an anvil for a head, slag for scales, two chimneys, and a grate in
 * his chest with everything he has swallowed burning behind it. His wings never lifted him; they are the bellows.
 * {@link Motion#extra} is how hot he is. Eight pixels to a block.
 */
public final class Kiln extends Beast {
    static final int[] SLAG = ramp(0x19161A, 0x2C272C, 0x433B3F, 0x5E5254, 0x7C6D6C, 0xA3938B);
    static final int[] BRICK = ramp(0x1E1210, 0x371D18, 0x522C23, 0x6C3E30, 0x885443, 0xA3705A);
    static final int[] IRON = ramp(0x1D2026, 0x33383F, 0x505860, 0x747E86, 0xA3ADB2, 0xDDE4E4);
    static final int[] RUST = ramp(0x241714, 0x3E2821, 0x5A3A2C, 0x77513A);
    static final int[] SOOT = ramp(0x17110F, 0x2A1D19, 0x40291F, 0x5C3826, 0x7C4B2E);
    static final int DEEP = 0xC22A08, FIRE = 0xFF6A12, GOLD = 0xFFB02E, WHITE = 0xFFF1B0;

    private final Model.Bone[] plates = new Model.Bone[6], tongues = new Model.Bone[5], stacks = new Model.Bone[2];
    private Model.Bone core, yoke;
    private Track sleep;

    public Kiln() {
        super(new Model("kiln", 8));
        model.fine = 2;
        build();
        base[NAPE] = 16;
        base[THROAT] = 6;
        base[HP] = -8;
        base[TP] = -6;
        base[TCP] = 26;
        gaits = new Gait[]{
                new Gait(.8, 2.0, .24, .42, .09, 4.5, 5, .25, .75, 0, .5),
                new Gait(3, 2.9, .32, .7, .16, 5, 6, .22, .72, 0, .5),
                new Gait(8, 4.8, .5, 1.0, .34, 2.5, 3, .5, .62, 0, .12)};
        slack = 4;
        stepTime = .5f;
        tailQuick = 7;
        tailDamp = .6f;
        chin = 11;
        nose = 24;
        made();
        acting();
    }

    private static final double[] BANKED = {BY, -1.45, PITCH, -1, HY, -2.4, HZ, .8, HX, .5, HW, -8, HP, 2, HR, -5, LID, 1, TCW, 90, TP, -14, SHINE, -.75};

    /** How far shut up into a ball he is; and how far it is from the middle of that to the ground, in pixels. */
    private static final int CURL = OWN + 1;
    private static final float ROUND = 24;

    /**
     * What he does, and how to be somewhere else.
     * bite: his head goes out to his right and hooks across to his left; go past his right shoulder as it swings away. hammer: his fists land five ahead of him and a ring goes out from them; back, or in under him while he is up, where
     * the grate is. stamp: it lands on one side of his chin, so be on the other, and jump the ring. roll: he cannot turn once he has started; sideways, late, and he sits dazed for a second after. slide: sideways, and the wall behind you stops him. breath: two pulls of the bellows are the warning; it goes
     * from his left to his right; go in at his left once it has gone by. spit: it is thrown where you were. vent: he curls up and rattles for a second; seven
     * blocks, or behind something. tail: slow and low; jump. drum: free hits, and he is hotter after it.
     */
    private void acting() {
        sleep = new Track(null).key(0, BANKED);
        // The bellows go first, twice, and the light comes up behind the grate.
        act("wake", 4.0, 6.0, 7.2, 0, 0).key(0, BANKED).key(.6, OPEN2, 0, LIFT2, 0, SHINE, -.75, LUNG, 0).key(1.1, OPEN2, .9, LIFT2, 40).slam(1.35, OPEN2, .1, LIFT2, -10, SHINE, .1, LUNG, 2).key(1.7, SHINE, -.4, LUNG, 0).key(2.2, OPEN2, 1, LIFT2, 46).slam(2.45, OPEN2, .1, LIFT2, -10, SHINE, .8, LUNG, 3)
                .key(2.6, LID, 1, HY, -2.4, HP, 2, HX, .5, HR, -5, BY, -1.45, TCW, 90, OWN, 0).ease(2.8, LID, 0).key(3.3, BY, -.7, PITCH, -6, HY, -1.6, HP, -8, HR, 4, OWN, .5, LUNG, 1).key(3.8, BY, .1, PITCH, 9, HY, .8, HZ, .8, HX, 0, HP, 24, JAW, 10, HR, 0, TCW, 0, HW, 0, SHINE, .6)
                .slam(4.05, HP, -2, HZ, -1.0, HY, -.5, JAW, 42, PITCH, -4, OWN, 1, SHINE, 1.4).key(4.5, HR, 6).key(5.0, HR, -6, JAW, 46).key(5.6, JAW, 20, OWN, .2, SHINE, .4).rest(7.1).cue(1.3, "bellows", "body", 1).cue(2.4, "bellows", "body", 1.5).cue(4.0, "roar", "mouth", 3).cue(4.0, "vent", "smokeL", 2);
        act("bite", .85, 1.0, 2.5, 7.5, 60).key(.4, HX, 1.0, HW, -22, HY, .4, HR, 10, YAW, -4).key(.72, HX, 1.4, HW, -34, HY, .7, JAW, 34, HR, 14, YAW, -8, BX, .4, HZ, .6, OPEN2, 1, LIFT2, 38, TWIRL2, 55).slam(.92, HX, -.8, HW, 20, HY, -1.0, HR, -8, HZ, -.8, BZ, -1.1, YAW, 9, JAW, 40, PITCH, -4).slam(.99, JAW, 0)
                .key(1.2, HR, 9, HW, 12).key(1.36, HR, -7, OPEN2, .5, LIFT2, 0);
        spent("bite", 1.55, 2.05, 2.45, -.9, -4, -.3, -1.6, -.4).cue(.98, "snap", "mouth", 1.8);
        // Up on his back legs, fists over his head, and down with all of it.
        act("hammer", 1.2, 1.4, 3.2, 7.9, 120).key(.3, BY, -.5, PITCH, -5, HY, -.5).key(1.02, OPEN2, 1, LIFT2, 40, TWIRL2, 55, PITCH, 40, BY, .5, BZ, .8, HP, -26, HY, -.4, HZ, 1.0, JAW, 24, TP, 26, SHINE, .5, OWN, .3, foot(FL, FW), 1, foot(FL, FX), .5, foot(FL, FY), 6.1, foot(FL, FZ), -1.0, foot(FL, FP), 70, foot(FR, FW), 1, foot(FR, FX), -.5, foot(FR, FY), 6.1, foot(FR, FZ), -1.0, foot(FR, FP), 70)
                .key(1.08, PITCH, 42, foot(FL, FY), 6.3, foot(FR, FY), 6.3).slam(1.24, OPEN2, .4, LIFT2, -10, TWIRL2, 0, PITCH, -13, BY, -.9, BZ, -2.0, HP, -8, HY, -1.7, HZ, .9, JAW, 10, TP, -6, SHINE, 1.4, OWN, .9, foot(FL, FY), 0, foot(FL, FZ), -3.5, foot(FL, FP), 0, foot(FR, FY), 0, foot(FR, FZ), -3.5, foot(FR, FP), 0)
                .key(1.36, BY, -.6, PITCH, -10).key(1.7, SHINE, .2, OWN, .2);
        spent("hammer", 1.9, 2.45, 3.15, -1.7, -7, -.75, -1.5, .9).cue(1.22, "slam", "footFL", 5).cue(1.22, "slam", "footFR", 5);
        act("stamp", .8, .95, 2.4, 6.4, 360).key(.6, ROLL, -15, BX, .9, BY, .2, PITCH, 7, foot(FL, FW), 1, foot(FL, FX), -.7, foot(FL, FY), 4.2, foot(FL, FZ), -1.0, foot(FL, FP), 45, HR, 16, HY, 1.1, HX, .5, OPEN2, 1, LIFT2, 40, TWIRL2, 55, TW, -20)
                .slam(.82, ROLL, 9, BX, -.7, BY, -.8, BZ, -1.6, PITCH, -6, foot(FL, FY), 0, foot(FL, FX), .3, foot(FL, FZ), -3.2, foot(FL, FP), 0, HR, -11, HY, -1.2, HX, -.5, JAW, 20, OPEN2, 0, LIFT2, -6, OWN, .8, SHINE, .8, TW, 16).key(1.05, BY, -.6, ROLL, 7, JAW, 8);
        spent("stamp", 1.3, 1.8, 2.35, -1.3, -4, -.6, -1.5, .4).cue(.81, "slam", "footFL", 4);
        // Head under, tail over, and he comes across the floor like something that has got away from a mill. How fast he turns is how fast he is going.
        act("roll", 1.0, 3.2, 4.4, 24, 60).key(.35, PITCH, 8, HY, .5, HP, 12, SHINE, .4, OPEN2, .7, LIFT2, 40).slam(.7, PITCH, 0, BY, -1.1, HY, -2.3, HZ, 3.0, HP, -95, NAPE, -40, ARCH, -26, TP, 34, TCP, 170, OPEN2, 0, LIFT2, 0, OWN, -.6, SHINE, .8, CURL, 1, QUICK, 9,
                foot(FL, FW), 1, foot(FL, FY), 1.5, foot(FL, FZ), 1.4, foot(FL, FP), 50, foot(FR, FW), 1, foot(FR, FY), 1.5, foot(FR, FZ), 1.4, foot(FR, FP), 50, foot(BL, FW), 1, foot(BL, FY), 1.3, foot(BL, FZ), -1.4, foot(BL, FP), 50, foot(BR, FW), 1, foot(BR, FY), 1.3, foot(BR, FZ), -1.4, foot(BR, FP), 50).key(1.0, SHINE, 1.2).hold(3.2)
                .ease(3.5, CURL, 0, ARCH, 0, NAPE, 0, HP, -14, HY, -1.5, HZ, .4, TP, 0, TCP, 0, JAW, 30, OWN, 1.6, SHINE, .2, BY, -1.2, foot(FL, FY), 0, foot(FR, FY), 0, foot(BL, FY), 0, foot(BR, FY), 0, foot(FL, FZ), -.6, foot(FR, FZ), -.6, foot(BL, FZ), .3, foot(BR, FZ), .3, foot(FL, FP), 0, foot(FR, FP), 0, foot(BL, FP), 0, foot(BR, FP), 0)
                .key(3.8, HR, 14, HX, .5).key(4.05, HR, -10, HX, -.4).rest(4.35).cue(.7, "slam", "body", 2).cue(1.0, "slide", "body", 3).cue(1.7, "slide", "body", 3).cue(2.4, "slide", "body", 3).cue(3.4, "slam", "body", 3);
        // Down on his belly and across the floor with sparks coming off him.
        Track slide = act("slide", .9, 2.3, 3.4, 13, 60).key(.6, BZ, 1.2, BY, -.4, PITCH, 5, HY, -.6, HZ, .9, HP, -4, OPEN2, .8, LIFT2, 40, foot(FL, FW), 1, foot(FL, FZ), .6).slam(.92, BZ, -.6, BY, -2.15, PITCH, -2, HY, -1.2, HZ, -.6, HP, 5, JAW, 26, OPEN2, 0, SHINE, .9, TP, 16, foot(FL, FX), -1.2, foot(FL, FZ), .9, foot(FL, FY), .3, foot(FL, FP), 60,
                foot(FR, FW), 1, foot(FR, FX), 1.2, foot(FR, FZ), .9, foot(FR, FY), .3, foot(FR, FP), 60, foot(BL, FW), 1, foot(BL, FX), -.9, foot(BL, FZ), 1.3, foot(BL, FP), 60, foot(BR, FW), 1, foot(BR, FX), .9, foot(BR, FZ), 1.3, foot(BR, FP), 60);
        for (int i = 0; i < 9; i++) slide.key(1.0 + i * .14, ROLL, i % 2 == 0 ? 3 : -3, HR, i % 2 == 0 ? -5 : 5, TCW, i % 2 == 0 ? 50 : -50);
        slide.key(2.3, BY, -2.1, YAW, 10, SHINE, .5, JAW, 10).key(2.8, BY, -1.4, foot(FL, FZ), 0, foot(FR, FZ), 0, foot(FL, FY), 0, foot(FR, FY), 0, HY, -.6).rest(3.35).cue(.92, "slam", "body", 2.5).cue(1.0, "slide", "body", 3).cue(1.5, "slide", "body", 3).cue(2.0, "slide", "body", 2);
        // Two pulls of the bellows, and then the door is opened.
        act("breath", 1.35, 3.85, 5.4, 13, 50).cue(.02, "inhale", "mouth", 1).cue(.6, "inhale", "mouth", 1).key(.2, OPEN2, 1, LIFT2, 42).key(.42, HZ, .6, HY, .3, HP, 6, LUNG, 1).slam(.6, OPEN2, .1, LIFT2, -8, LUNG, 2, SHINE, .5).key(.95, OPEN2, 1, LIFT2, 50, HZ, 1.0, HY, .8, HP, 16, PITCH, 7, BZ, .5, HW, 28, SHINE, .3).slam(1.2, OPEN2, .1, LIFT2, -8, LUNG, 4, SHINE, 1.6, OWN, .7, JAW, 6)
                .slam(1.4, HP, -12, HY, -1.2, HZ, -.6, JAW, 44, PITCH, -5, BZ, -.3, HX, -.9).key(2.6, HW, 0, HX, 0, JAW, 48, SHINE, 1.4).key(3.75, HW, -28, HX, .9, JAW, 40, LUNG, 0, OWN, .4, SHINE, .5).key(4.1, JAW, 6, OWN, 0, SHINE, -.3, HW, -6);
        spent("breath", 4.3, 4.9, 5.35, -.3, -4, -.4, -1.7, -.2).cue(.55, "bellows", "body", 1).cue(1.15, "bellows", "body", 1.5).cue(1.36, "breath", "mouth", 3);
        // Something comes up from a long way down.
        act("spit", .95, 1.1, 1.9, 24, 30).key(.3, HY, -.8, HP, -20, HZ, .7, LUNG, 2, ARCH, -8).key(.6, HY, .2, HP, 8, HZ, 1.0, ARCH, 6, LUNG, 0, JAW, 10, SHINE, .5).key(.8, HY, .9, HP, 32, HZ, 1.1, PITCH, 6, SHINE, .9).slam(.98, HY, .2, HP, 12, HZ, -1.0, JAW, 48, PITCH, -4, BZ, -.4).key(1.15, HZ, -.7, JAW, 40, HP, 2).key(1.4, JAW, 5, HR, 12).rest(1.85).cue(.95, "spit", "mouth", 2.5);
        // He shuts himself up like a stove. Everything rattles. Then every door at once.
        Track vent = act("vent", 1.7, 2.0, 3.6, 7, 360).key(.5, BY, -1.3, HY, -2.0, HZ, 1.7, HP, -44, NAPE, -30, ARCH, -10, OWN, -.4, TW, 40, TCW, 120, SHINE, .1);
        for (int i = 0; i < 11; i++) vent.key(.6 + i * .1, BX, (i % 2 == 0 ? .008 : -.008) * (i + 3), ROLL, (i % 2 == 0 ? .16 : -.16) * (i + 2), SHINE, .1 + i * .16);
        vent.key(1.62, OWN, -.6, BY, -1.45, LUNG, 3, HY, -2.0, HZ, 1.9, HP, -48, NAPE, -30, ARCH, -12, TW, 44, TCW, 130, PITCH, 0, JAW, 0, OPEN2, 0, LIFT2, 0).ease(1.76, OWN, 3.2, BY, .5, ARCH, 9, PITCH, 8, HY, 1.0, HZ, .4, HP, 34, NAPE, 0, JAW, 48, OPEN2, 1, LIFT2, 40, TW, 0, TCW, 0, SHINE, 2.2, LUNG, 0).key(2.2, OWN, 2.6, JAW, 40, SHINE, .8).key(2.6, OWN, 1.4, BY, -.9, PITCH, -4, HY, -1.5, HP, -10, JAW, 14, SHINE, -.5, OPEN2, .3, LIFT2, 0, LUNG, 1)
                .key(3.0, LUNG, -1).rest(3.55).cue(.6, "rattle", "body", 1.5).cue(1.72, "vent", "body", 6);
        act("tail", .85, 1.1, 1.9, 8, 190).key(.65, TW, -60, TCW, -40, TP, 10, YAW, 12, HW, 56, HX, -.9, BY, -.3, QUICK, 3, ROLL, 4).slam(1.0, TW, 62, TCW, 70, YAW, -16, QUICK, 9, ROLL, -6, TP, -4).ease(1.25, TW, 80, TCW, 100, HW, 40).key(1.45, QUICK, 2).rest(1.85).cue(1.0, "sweep", "tail8", 2.5);
        // On his own chest, like a man calling for his dinner.
        act("drum", 1.0, 2.0, 2.8, 0, 0).key(.4, PITCH, 34, BY, .3, BZ, .5, HP, -8, HY, 0, HZ, .8, foot(FL, FW), 1, foot(FL, FX), -.6, foot(FL, FY), 3.3, foot(FL, FZ), -1.4, foot(FL, FP), 30, foot(FR, FW), 1, foot(FR, FX), .6, foot(FR, FY), 3.3, foot(FR, FZ), -1.4, foot(FR, FP), 30, OPEN2, .5, LIFT2, 20)
                .slam(.55, foot(FL, FX), 1.1, foot(FL, FZ), -.9, SHINE, .7, OWN, .5, HR, 5).key(.72, foot(FL, FX), -.8, foot(FL, FZ), -1.7, SHINE, .1).slam(.8, foot(FR, FX), -1.1, foot(FR, FZ), -.9, SHINE, .9, OWN, .7, HR, -5).key(.97, foot(FR, FX), .8, foot(FR, FZ), -1.7, SHINE, .2).slam(1.05, foot(FL, FX), 1.1, foot(FL, FZ), -.9, SHINE, 1.1, OWN, .9, HR, 5)
                .key(1.22, foot(FL, FX), -.8, foot(FL, FZ), -1.7, SHINE, .3).slam(1.3, foot(FR, FX), -1.1, foot(FR, FZ), -.9, SHINE, 1.4, OWN, 1.1, HR, -5).key(1.5, HP, 26, JAW, 46, HY, .6, SHINE, 1.6, OWN, 1.4).key(1.9, JAW, 40, PITCH, 30, foot(FL, FX), -.4, foot(FR, FX), .4).slam(2.15, PITCH, -5, BY, -.5, HP, -6, HY, -.9, JAW, 6, foot(FL, FY), 0, foot(FR, FY), 0, foot(FL, FZ), -.6, foot(FR, FZ), -.6, foot(FL, FX), 0, foot(FR, FX), 0, foot(FL, FP), 0, foot(FR, FP), 0, SHINE, .4, OWN, .2).rest(2.75)
                .cue(.55, "clang", "body", 1.5).cue(.8, "clang", "body", 1.7).cue(1.05, "clang", "body", 2).cue(1.3, "clang", "body", 2.2).cue(1.45, "roar", "mouth", 2.5).cue(2.13, "slam", "footFL", 3);
        Track roar = act("roar", .8, 2.1, 2.9, 0, 0).cue(.33, "inhale", "mouth", 1).key(.4, HY, -.5, HZ, .7, HP, -14, OPEN2, .9, LIFT2, 40, LUNG, 1).key(.72, HY, .9, HZ, .9, HP, 24, PITCH, 7, LUNG, 3, OPEN2, 1, LIFT2, 48).slam(.92, HP, 2, HY, -.2, HZ, -.8, JAW, 46, PITCH, -3, OPEN2, .1, LIFT2, 0, SHINE, 1.3, OWN, 1.1);
        for (int i = 0; i < 8; i++) roar.key(1.03 + i * .13, HR, i % 2 == 0 ? 5 : -5, JAW, i % 2 == 0 ? 42 : 48);
        roar.key(2.1, JAW, 14, SHINE, .3, OWN, .2, LUNG, 0).rest(2.85).cue(.88, "roar", "mouth", 3.5);
        // Two great strokes of the bellows, and whoever stands under him is blown out to where he can be seen.
        act("takeoff", .7, 1.0, 1.5, 5, 360).key(.5, BY, -.6, PITCH, 6, OPEN2, 1, LIFT2, 60, HY, -.5, LUNG, 2, SHINE, .5).slam(.74, OPEN2, .1, LIFT2, -20, PITCH, -5, BY, .2, LUNG, 0, OWN, .6).rest(1.45).cue(.05, "bellows", "body", 1).cue(.7, "gust", "body", 2.5);
        pant(-.6, -4, -.4, -1.7, -.2, 26, .85, 6);
        act("reel", .1, .9, 2.0, 0, 0).ease(.18, ROLL, 11, BX, .6, HR, -24, HX, -.8, HP, 16, JAW, 40, OWN, .8, SHINE, .8, BY, .1).key(.55, ROLL, -5, BY, -.8, HR, 14, HY, -1.3, SHINE, -.3, OWN, .3).key(.95, ROLL, 3, HR, -7).key(1.35, ROLL, 0, HR, 0).rest(1.95).cue(.03, "crack", "body", 3);

        // Down and not dead. What holds him up is that he has never been let lie.
        act("down", 99, 99, 9999, 0, 0).ease(.3, JAW, 46, HP, 22, HY, .6, ROLL, -8).slam(.9, BY, -1.6, PITCH, -8, ROLL, 5, HY, -2.0, HZ, -.3, HX, -.6, HP, -5, HR, 14, JAW, 20, LID, .6, OPEN2, .6, LIFT2, -16, SHINE, -.7, OWN, .5, TP, -18, TCP, -18, foot(FL, FW), 1, foot(FL, FX), -.9, foot(FL, FZ), -1.0, foot(FR, FW), 1, foot(FR, FX), .9, foot(FR, FZ), -.5)
                .key(2.6, LUNG, 2, BY, -1.5, SHINE, -.5, JAW, 26).key(4.4, LUNG, 0, BY, -1.6, SHINE, -.8, JAW, 20).key(6.2, LUNG, 2, BY, -1.5, SHINE, -.5, JAW, 26, LID, .4).key(8, LUNG, 0, BY, -1.6, SHINE, -.8, JAW, 20, LID, .6).loop(4.4, 8).cue(.9, "slam", "body", 4);
        // And then he is let lie.
        act("ends", 99, 99, 9999, 0, 0).key(0, BY, -1.6, PITCH, -8, ROLL, 5, HY, -2.0, HZ, -.3, HX, -.6, HP, -5, HR, 14, JAW, 20, LID, .6, OPEN2, .6, LIFT2, -16, SHINE, -.7, OWN, .5, TP, -18, TCP, -18, foot(FL, FW), 1, foot(FL, FX), -.9, foot(FL, FZ), -1.0, foot(FR, FW), 1, foot(FR, FX), .9, foot(FR, FZ), -.5)
                .slam(.14, HP, 8, HY, -1.6, JAW, 34, SHINE, .5, OWN, 1, LID, 0).ease(1.3, HY, -1.0, HP, 6, HR, 2, HX, 0, JAW, 10, LUNG, 3, SHINE, -.1, OWN, .7).key(2.6, HY, -1.05, HP, 4, HR, 0, JAW, 8, LID, .1).ease(4.1, HY, -1.8, HP, -2, HR, 5, JAW, 18, LUNG, 0, LID, .7, SHINE, -.6, OWN, .4, BY, -1.68, PITCH, -6)
                .key(5.2, BY, -1.75, HY, -2.0, HZ, -.4, HP, 0, HR, 8, JAW, 8, LID, 1, SHINE, -.85, OWN, .2, PITCH, -5, ROLL, 0, LIFT2, -20, TCP, -20, foot(FL, FX), -1.0, foot(FL, FZ), -.8, foot(FR, FX), 1.0, foot(FR, FZ), -.6).key(7.2, SHINE, -1, OWN, 0)
                .cue(.1, "hurt", "mouth", 2).cue(1.0, "inhale", "mouth", .8).cue(3.0, "pant", "mouth", 1).cue(4.9, "slam", "head", 2).cue(5.8, "crack", "body", 1.5).cue(6.7, "crack", "body", 1).cue(7.3, "crack", "body", .7);
        // Up, and nothing pulls.
        act("rises", 99, 3.2, 3.9, 0, 0).key(0, BY, -1.6, PITCH, -8, ROLL, 5, HY, -2.0, HZ, -.3, HX, -.6, HP, -5, HR, 14, JAW, 20, LID, .6, OPEN2, .6, LIFT2, -16, SHINE, -.7, OWN, .5, TP, -18, TCP, -18, foot(FL, FW), 1, foot(FL, FX), -.9, foot(FL, FZ), -1.0, foot(FR, FW), 1, foot(FR, FX), .9, foot(FR, FZ), -.5)
                .ease(.9, HY, -.7, HP, 8, HR, -10, JAW, 6, LID, 0, LUNG, 2).ease(1.7, BY, -.3, PITCH, 4, ROLL, -4, HY, .2, HZ, -.3, HX, 0, HP, 4, HR, 8, OPEN2, .3, LIFT2, 8, SHINE, 0, TP, 0, TCP, 0, foot(FL, FX), 0, foot(FL, FZ), -.3, foot(FR, FX), 0, foot(FR, FZ), 0)
                .slam(2.05, ROLL, 9, HR, -16, HY, .5, BX, .15).slam(2.3, ROLL, -9, HR, 16, BX, -.15).slam(2.5, ROLL, 5, HR, -8, BX, .08).ease(2.9, ROLL, 0, HR, 0, BX, 0, BY, 0, HY, .9, HP, 20, PITCH, 7, OPEN2, 1, LIFT2, 40, SHINE, .5, LUNG, 3, foot(FL, FW), 0, foot(FR, FW), 0).rest(3.8)
                .cue(.3, "pant", "mouth", 1).cue(1.6, "slam", "footFR", 2).cue(2.05, "rattle", "body", 2).cue(2.3, "rattle", "body", 2).cue(2.8, "inhale", "mouth", 1);
        // What is left of a chain is as long as he is, and he has found out what one can do with it.
        act("lash", 1.3, 1.75, 2.7, 8, 190).key(.45, HW, 30, HX, -1.2, HY, -.6, HP, -6, ROLL, -6, YAW, -6, BY, -.3, LUNG, 1).key(1.0, HW, 62, HX, -2.3, HY, -.9, HP, -10, HZ, .6, ROLL, -11, YAW, -14, BEND, -8, BY, -.5, JAW, 8, LUNG, 2, SHINE, .3, TW, 24)
                .slam(1.5, HW, -40, HX, 2.1, HY, -.2, HP, 4, HZ, -.6, ROLL, 10, YAW, 12, BEND, 8, BY, -.1, JAW, 34, LUNG, 0, SHINE, .6, TW, -30, foot(FR, FW), 1, foot(FR, FX), .7).ease(1.8, HW, -52, HX, 2.3, HY, -.5, ROLL, 7).key(2.2, HW, -20, HX, .8, JAW, 8, SHINE, .1, foot(FR, FW), 0).rest(2.65)
                .cue(.3, "rattle", "body", 1.5).cue(.95, "inhale", "mouth", 1).cue(1.3, "roar", "mouth", 1.5);
        // With everything he has against one of them, twice, and the second time it is the chain that gives.
        act("wrench", 1.35, 1.6, 2.7, 0, 0).key(.25, BY, -1.0, PITCH, -6, HY, -1.4, HZ, -.4, HP, -10, LUNG, 1, JAW, 8).slam(.55, BZ, -1.5, BY, -.5, PITCH, 4, HY, -.2, HP, 10, JAW, 34, SHINE, .5, ROLL, 5).key(.95, BZ, .3, BY, -1.2, PITCH, -8, HY, -1.7, HP, -14, JAW, 10, ROLL, -4, LUNG, 2, SHINE, .7)
                .slam(1.35, BZ, -2.6, BY, .1, PITCH, 11, HY, .8, HP, 22, JAW, 46, ROLL, 8, SHINE, 1.4, OWN, 1, LUNG, 0).ease(1.55, BZ, -3.2, BY, -1.3, PITCH, -9, HY, -1.5, HP, -12, ROLL, -3, JAW, 24).key(2.1, BY, -.7, HR, 6).rest(2.65).cue(.03, "inhale", "mouth", 1).cue(.5, "roar", "mouth", 1.5).cue(1.5, "slam", "footFL", 4).cue(1.52, "slam", "footFR", 4);
        // Up out of what was under the fire, one fist and then the other, and the rest of him after them.
        act("climb", 4.9, 5.4, 6.6, 0, 0).key(0, BANKED).key(1.0, OPEN2, .2, LIFT2, 10, SHINE, .4, PITCH, 24, HP, 20, HY, 1, HZ, .6, LID, 0, HX, 0, HW, 0, HR, 0, TCW, 0, BY, 0, foot(FL, FW), 1, foot(FL, FY), 3, foot(FL, FZ), -1, foot(FL, FP), 40, foot(FR, FW), 1, foot(FR, FY), 1, foot(FR, FZ), 0)
                .slam(1.35, foot(FL, FY), 6.2, foot(FL, FZ), -4.2, foot(FL, FP), 0, ROLL, -9).key(1.8, foot(FR, FY), 7.4, foot(FR, FZ), -2, foot(FR, FP), 40).slam(2.1, foot(FR, FY), 5.4, foot(FR, FZ), -4.4, foot(FR, FP), 0, ROLL, 7, JAW, 20).key(2.7, PITCH, 34, HP, 6, HY, 1.4, JAW, 30, ROLL, 0, SHINE, .8, foot(FL, FY), 4.4, foot(FR, FY), 3.8)
                .key(3.5, PITCH, 20, foot(FL, FY), 1.6, foot(FL, FZ), -2, foot(FR, FY), 1.4, foot(FR, FZ), -2, HP, -6, HY, .2).slam(3.9, PITCH, -6, BY, -1, foot(FL, FY), 0, foot(FL, FZ), -.6, foot(FR, FY), 0, foot(FR, FZ), -.6, HY, -1, HP, -8, JAW, 12)
                .slam(4.35, BZ, .9, PITCH, 14, HY, .9, HP, 16, ROLL, 5, JAW, 30, OPEN2, 1, LIFT2, 46).key(4.7, BZ, .4, BY, .1, PITCH, 9, HY, .9, HP, 26, LUNG, 3, ROLL, 0, foot(FL, FW), 0, foot(FR, FW), 0).slam(4.95, HP, -2, HZ, -1.0, HY, -.5, JAW, 46, PITCH, -4, SHINE, 1.4, OWN, 1).key(5.9, JAW, 30, HR, 5, SHINE, .5, OWN, .3).rest(6.5)
                .cue(.1, "rattle", "body", 3).cue(1.34, "slam", "footFL", 5).cue(2.1, "slam", "footFR", 5).cue(3.9, "slam", "body", 5).cue(4.2, "inhale", "mouth", 1).cue(4.9, "roar", "mouth", 4);

        // Spent: the fire has gone low and the plates tick as they cool.
        broken = new Track(null).key(0, BY, -1.55, PITCH, -7, ROLL, 4, HY, -1.9, HZ, -.3, HX, -.5, HP, -4, HR, 10, JAW, 22, LID, .5, OPEN2, .5, LIFT2, -14, SHINE, -.55, OWN, .9, TP, -16, TCP, -16, foot(FL, FW), 1, foot(FL, FX), -.7, foot(FL, FZ), -.8, foot(FR, FW), 1, foot(FR, FX), .8, foot(FR, FZ), .3)
                .key(.9, JAW, 30, LUNG, 2, BY, -1.4, SHINE, -.35, OWN, 1.3).key(1.8, JAW, 22, LUNG, 0, BY, -1.55, SHINE, -.55, OWN, .9).loop(0, 1.8);
        // It all goes up at once, and then it is out.
        Track end = dying = new Track(null).ease(.3, HP, 30, JAW, 46, HY, .8, PITCH, 14, SHINE, 1.2, OWN, 1.4, ROLL, -6).key(.8, BY, -.3, HR, -10, ROLL, 5);
        for (int i = 0; i < 16; i++) end.key(.9 + i * .1, BX, (i % 2 == 0 ? .012 : -.012) * (i + 2), SHINE, 1.2 + i * .16, OWN, 1.4 + i * .1);
        end.key(2.45, PITCH, 6, HP, 20, HY, -.2, LUNG, 4, BY, -.5).ease(2.7, OWN, 4, SHINE, 4, HP, 74, HY, 2.0, HZ, .8, JAW, 54, PITCH, 16, BY, .4, OPEN2, 1, LIFT2, 54, HR, 0, BX, 0, ROLL, 0).key(4.2, SHINE, 2.6, HP, 70, HY, 1.8, PITCH, 14, BY, .1).key(4.8, SHINE, .3, OWN, 2, HP, 40, JAW, 36, LUNG, 0)
                .slam(5.5, BY, -1.7, PITCH, -5, HY, -1.5, HP, -8, HZ, -.4, JAW, 14, OPEN2, .6, LIFT2, -20, OWN, .6, SHINE, -.6, TP, -18, TCP, -20, foot(FL, FW), 1, foot(FL, FX), -1.0, foot(FL, FZ), -.8, foot(FR, FW), 1, foot(FR, FX), 1.0, foot(FR, FZ), -.6).key(5.8, BY, -1.55).key(6.3, BY, -1.75, HY, -2.0, HP, 0, HR, 8, JAW, 8, LID, 1, SHINE, -.85, OWN, .3).key(7.4, SHINE, -1, OWN, 0)
                .cue(.1, "cry", "mouth", 3).cue(1.0, "rattle", "body", 2).cue(2.6, "erupt", "body", 7).cue(3.2, "erupt", "body", 6).cue(3.8, "erupt", "body", 5).cue(5.45, "slam", "body", 5).cue(6.2, "crack", "body", 2).cue(7.0, "crack", "body", 1.5);
    }

    @Override
    protected float lookFar() {
        return 55;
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
        float t = m.time, hot = Math.max(0, Math.min(1, m.extra));
        c[SHINE] += -.3f + hot * 1.1f + (float) Math.sin(t * 5.7) * .05f + (float) Math.sin(t * 13.1) * .03f;
        if (m.mood == Motion.SLEEP) {
            sleep.add(0, m.moodIn, c);
            float slow = (float) Math.sin(t * .7);
            c[LUNG] += slow * 1.4f;
            c[SHINE] += slow * .16f;
            c[OPEN] += .12f + slow * .12f;
            c[OPEN + WING] += .12f + slow * .12f;
            return;
        }
        if (m.dead > 6) return;
        float still = 1 - k.going, idle = still * (m.act == null && m.dead < 0 ? 1 : 0) * (1 - m.broken);
        // He pants, and the hotter he is the faster.
        float pace = 1.9f + hot * 1.2f, breath = (float) Math.sin(t * pace);
        c[LUNG] += breath * .8f;
        c[SHINE] += breath * .10f;
        c[BY] += breath * .05f;
        c[JAW] += (3 + breath * 3) * (.4f + hot) * idle;
        c[HY] += (float) Math.sin(t * pace - .6) * .08f;
        c[HX] += (float) Math.sin(t * .6) * .2f * idle;
        c[HR] += glance(t, m.seed, 3.2f) * 9 * idle;
        c[LID] += blink(t * .7f, m.seed);
        c[TCW] += (float) Math.sin(t * .8) * 26;
        c[OWN] += hot * .55f + breath * .06f * hot;
        for (int i = 0; i < 2; i++) {
            c[OPEN + i * WING] += (.06f + breath * .06f) * idle;
            c[LIFT + i * WING] += breath * 3 * idle;
        }
        c[HY] -= 1.1f * m.alert * (m.act == null ? 1 : 0) * (1 - m.broken);
        c[HP] -= 6 * m.alert * idle;
    }

    /** Shut up into a ball, he goes over and over about the middle of it, as far as the ground has gone by under him; and always comes out of it the right way up. */
    private void over(Pose p, Kept k) {
        float curl = Math.max(0, Math.min(1, k.c[CURL])), whole = 360;
        if (k.fresh) k.own[0] = 0;
        else if (curl > .95f) k.own[0] -= k.speed * k.dt * g / ROUND * 57.3f;
        else if (k.own[0] != 0) {
            float left = whole + k.own[0] % whole;
            k.own[0] = left <= 0 || left >= whole ? 0 : -(whole - Math.max(0, left - k.dt * Math.max(420, left * 5)));
            if (k.own[0] <= -whole + .01f) k.own[0] = 0;
        }
        k.own[0] %= whole;
        if (curl < .01f && k.own[0] == 0) return;
        float a = rad(k.own[0]), sin = (float) Math.sin(a), cos = (float) Math.cos(a), y = -2, z = -14;
        int i = hips.index * 9;
        p.set[i] += a;
        p.set[i + 5] += z - (y * sin + z * cos);
        // It is longer than it is high, so it lopes.
        float middle = hips.y + p.set[i + 4] + y, high = 21 + 6 * Math.abs(sin), in = Math.max(curl, Math.min(1, Math.abs(sin) * 2));
        p.set[i + 4] += y - (y * cos - z * sin) + (high - middle) * in;
    }

    @Override
    protected void finish(Pose p, Kept k, Motion m) {
        over(p, k);
        float shake = k.speed * .25f + Math.max(0, k.c[SHINE] - .5f) * 1.4f, open = k.c[OWN], t = m.time;
        for (int i = 0; i < 6; i++) {
            int j = plates[i].index * 9, s = i % 2 == 0 ? -1 : 1;
            // Hinged along his spine, so that they lift at the outside, the way a lid does; each a little after the one before it.
            float rattle = (float) Math.sin(t * (31 + i * 3) + i * 2) * Math.min(3, shake) + (float) Math.sin(k.gait * Math.PI * 4 + i) * 1.6f * k.going;
            p.set[j + 2] = -s * rad(18 - open * 17 * (1 - i / 2 * .1f) - rattle);
            p.set[j + 4] = Math.max(0, open) * .8f;
            if ((m.lost & 1 << i) != 0) p.set[j + 6] = p.set[j + 7] = p.set[j + 8] = .001f;
        }
        if ((m.lost & 1 << 28) != 0) p.set[yoke.index * 9 + 6] = p.set[yoke.index * 9 + 7] = p.set[yoke.index * 9 + 8] = .001f;
        float fire = Math.max(.05f, Math.min(1.35f, .55f + k.c[SHINE] * .42f));
        int j = core.index * 9;
        p.set[j + 6] = p.set[j + 8] = Math.min(1.08f, .8f + fire * .2f);
        p.set[j + 7] = fire;
        for (int i = 0; i < tongues.length; i++) {
            j = tongues[i].index * 9;
            float f = fire * (1 + (float) Math.sin(t * (8 + i * 1.7) + i * 2.1) * .3f + (float) Math.sin(t * 19 + i * 4) * .16f);
            p.set[j + 7] = Math.max(.05f, f);
            p.set[j + 1] = i * .4f + (float) Math.sin(t * 3 + i) * .3f;
        }
        float shut = Math.max(.001f, Math.min(1, k.c[LID]));
        p.grow("lidL", 1, shut, 1);
        p.grow("lidR", 1, shut, 1);
    }

    // ---- paint

    /** Slag from close by: bubbles that burst as it set, and runs with a shine on them. */
    private static final Grain CLINKER = (f, a, b, i, v, h) -> {
        int ca = Math.floorDiv(a, 5), cb = Math.floorDiv(b, 5), k = pick(ca, cb, 71) % 6, x = wrap(a, 5), y = wrap(b, 5);
        if (k == 0) return x == 0 || y == 0 || x > 3 || y > 3 ? 0 : x == 2 && y == 2 ? -4 : y == 3 ? -3 : y == 1 ? 2 : -2;
        if (k == 1 && x == 2) return y == 4 ? 3 : 1;
        if (i == 0 && (b & 1) == 0 && open(a, b, 72, 4)) return CRACK;
        return pick(a, b, 73) % 17 == 0 ? 1 : pick(a, b, 74) % 13 == 0 ? -1 : v == 0 ? 2 : 0;
    };
    /** Brick from close by: sand in it, corners knocked off, a scorch. */
    private static final Grain FIRED = (f, a, b, i, v, h) -> {
        int k = pick(a, b, 75) % 11, chip = pick(Math.floorDiv(a, 3), Math.floorDiv(b, 3), 76) % 17;
        return i == 0 ? (b & 1) == 0 && open(a, b, 78, 4) ? CRACK : 0 : chip == 0 ? -3 : k == 0 ? -1 : k == 1 ? 1 : 0;
    };
    /** Iron from close by: hammered flats, scratches across them, a bright worn edge. */
    private static final Grain BEATEN = (f, a, b, i, v, h) -> {
        int flat = pick(Math.floorDiv(a + Math.floorDiv(b, 6) * 3, 7), Math.floorDiv(b, 6), 79) % 4, scratch = wrap(a * 2 + b + pick(Math.floorDiv(a - b, 23), 1, 80) % 40, 41);
        if (v == 0) return 3;
        if (scratch == 0 && pick(Math.floorDiv(b, 8), Math.floorDiv(a, 9), 81) % 3 == 0) return 3;
        return flat == 0 ? 1 : flat == 1 ? -1 : 0;
    };

    /** Slag run and set in lumps, one over another, some with the fire still under the edge. */
    private static Paint slag(int hot, boolean worn) {
        return near((f, x, y, z, u, v, w, h) -> {
            int a = along(f, x, z), b = f == Paint.UP || f == Paint.DOWN ? x : y, row = Math.floorDiv(b, 6), s = scale(a, b, 8, 6), kind = pick(Math.floorDiv(a + (row & 1) * 4, 8), row, 17) % 12;
            if (s < 0 && kind < hot && f != Paint.UP) return s == -2 ? glow(GOLD, 235) : glow(kind % 2 == 0 ? FIRE : DEEP, 215);
            int i = 2 + (s == 1 ? 1 : s < 0 ? -2 : 0) + (kind == 5 ? 1 : kind == 6 ? -1 : 0) + (f == Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 1 : 0);
            if (v == 0 && f != Paint.UP && f != Paint.DOWN) i++;
            if (worn && kind > 8 && s >= 0) return of(RUST, i - 1);
            return of(SLAG, i);
        }, CLINKER, SLAG, RUST);
    }

    /** Courses of brick; the mortar nearest the fire has gone soft and shines. */
    private static Paint brick(int hot) {
        return near((f, x, y, z, u, v, w, h) -> {
            int a = along(f, x, z), b = f == Paint.UP || f == Paint.DOWN ? x : y, row = Math.floorDiv(b, 4), up = wrap(b, 4), along = wrap(a + (row & 1) * 4, 8), kind = pick(Math.floorDiv(a + (row & 1) * 4, 8), row, 23) % 9;
            if (up == 0 || along == 0) return pick(Math.floorDiv(a, 4), row, 29) % 12 < hot ? glow(FIRE, 205) : of(BRICK, 0);
            int i = 2 + (up == 3 ? 1 : 0) - (up == 1 && along == 7 ? 1 : 0) + (kind == 0 ? 1 : kind == 1 ? -1 : 0) - (f == Paint.DOWN ? 1 : 0);
            return kind == 2 ? of(SLAG, i) : of(BRICK, i);
        }, FIRED, BRICK, SLAG);
    }

    private static final Paint METAL = near((f, x, y, z, u, v, w, h) -> {
        int a = along(f, x, z), i = 2 + (v == 0 || f == Paint.UP ? 1 : 0) - (v == h - 1 && f != Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 1 : 0), k = pick(Math.floorDiv(a, 3), Math.floorDiv(y, 2), f + 3) % 11;
        if (k == 0) return of(RUST, i);
        if (k == 1) i++;
        return of(IRON, i);
    }, BEATEN, IRON, RUST);
    /** The face of an anvil: bright in the middle where it has been used, and dented. */
    private static final Paint FACE = near((f, x, y, z, u, v, w, h) -> {
        if (f != Paint.UP) return METAL.at(f, x, y, z, u, v, w, h);
        boolean edge = u == 0 || v == 0 || u == w - 1 || v == h - 1;
        int k = pick(x / 2, z / 2, 31) % 13;
        return edge ? IRON[2] : k == 0 ? IRON[2] : k == 1 ? IRON[5] : Math.abs(u - w / 2) < w / 4 ? IRON[4] : IRON[3];
    }, BEATEN, IRON, RUST);
    /** Coals: white where they touch, orange, and black tops. */
    private static final Paint COALS = (f, x, y, z, u, v, w, h) -> {
        int a = along(f, x, z), b = f == Paint.UP || f == Paint.DOWN ? x : y, s = scale(a, b, 4, 3), k = pick(Math.floorDiv(a, 4), Math.floorDiv(b, 3), 41) % 5;
        if (s == -2) return glow(WHITE, 254);
        if (s == -1) return glow(GOLD, 250);
        return k == 0 ? glow(DEEP, 200) : k == 1 ? glow(GOLD, 240) : glow(FIRE, 235);
    };
    private static final Paint FLAME = (f, x, y, z, u, v, w, h) -> {
        int up = h - 1 - v;
        if (up > h / 2 && pick(u, v, 43) % 4 == 0) return 0;
        return up < h / 4 ? glow(WHITE, 254) : up < h * 3 / 5 ? glow(GOLD, 250) : glow(FIRE, 235);
    };

    // ---- boxes

    private void build() {
        Paint hide = slag(2, true), under = brick(2), bare = slag(6, false);
        hips = model.root("hips", 0, 25, 13);
        hips.box(-12, -6, -7, 24, 14, 18, hide).box(-10, 5, -7, 20, 5, 17, bare).box(-10, -10, -6, 20, 6, 15, under);
        waist = hips.bone("waist", 0, 0, -7);
        waist.box(-14, -8, -12, 28, 16, 13, hide).box(-11, 5, -12, 22, 5, 13, bare).box(-12, -13, -13, 24, 8, 14, under);
        chest = waist.bone("body", 0, 1, -11);
        // A shell of brick with an opening at the front: roof, two walls with gaps in them, floor, back.
        chest.box(-14, 3, -22, 28, 8, 24, hide).box(-11, 8, -21, 22, 5, 22, bare).box(-13, -14, -22, 26, 5, 24, under).box(-12, -10, -3, 24, 14, 5, brick(6));
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) chest.box(s < 0 ? -15 : 10, -11, -22 + i * 7, 5, 15, 5, under);
            chest.box(s < 0 ? -16 : 12, -9, -20, 4, 3, 21, METAL).box(s < 0 ? -16 : 12, -1, -20, 4, 3, 21, METAL);
            // Rivets.
            for (int i = 0; i < 3; i++) chest.box(s < 0 ? -17 : 16, -8, -19 + i * 7, 1, 1, 1, plain(IRON[4])).box(s < 0 ? -17 : 16, 0, -19 + i * 7, 1, 1, 1, plain(IRON[4]));
        }
        // The door: an arch of brick, iron round it, bars.
        chest.box(-12, -11, -25, 4, 16, 4, METAL).box(8, -11, -25, 4, 16, 4, METAL).box(-12, 3, -25.5, 24, 4, 5, METAL).box(-13, -14, -26, 26, 4, 5, METAL).box(-8, 1, -24, 3, 2, 2, METAL).box(5, 1, -24, 3, 2, 2, METAL);
        for (int i = 0; i < 4; i++) chest.box(-7 + i * 4, -11, -24.5, 2, 15, 2, METAL);
        chest.box(-8, -5, -24.8, 16, 2, 1, METAL);
        core = chest.bone("core", 0, -10, -12).box(-9, 0, -8, 18, 9, 17, COALS).box(-11, 1, -7, 22, 6, 4, COALS).box(-11, 1, 0, 22, 6, 4, COALS);
        double[][] f = {{-5, -7}, {0, -8}, {5, -7}, {-3, -3}, {4, -2}};
        for (int i = 0; i < 5; i++) tongues[i] = chest.bone("tongue" + (i + 1), f[i][0], -3, -12 + f[i][1]).box(-1.5, -1, -1.5, 3, i % 2 == 0 ? 6 : 8, 3, FLAME);
        for (int s = -1; s <= 1; s += 2) {
            Model.Bone c = stacks[s < 0 ? 0 : 1] = chest.bone(s < 0 ? "chimneyL" : "chimneyR", s * 5.5, 9, -3);
            int tall = s < 0 ? 22 : 15;
            // Built straight and set leaning: the lower part wide, a ring of iron, and a lip with the fire in it.
            c.turned(22, 0, s * -7);
            c.box(-4.5, -2, -4.5, 9, tall / 2 + 2, 9, brick(3)).box(-3.5, tall / 2, -3.5, 7, tall - tall / 2, 7, brick(2)).box(-4, tall / 2 - 1, -4, 8, 2, 8, METAL).box(-5, tall - 3, -5, 10, 3, 10, brick(1)).box(-3.5, tall - .4, -3.5, 7, 1, 7, COALS);
            c.bone(s < 0 ? "smokeL" : "smokeR", 0, tall + 1, 0);
        }
        for (int i = 0; i < 6; i++) {
            int s = i % 2 == 0 ? -1 : 1, row = i / 2;
            Model.Bone on = row == 0 ? chest : row == 1 ? waist : hips;
            plates[i] = on.bone("plate" + (i + 1), s * (row == 0 ? 3 : 2), row == 0 ? 13 : 11, row == 0 ? -12 : row == 1 ? -5 : 4);
            plate(plates[i], s, row);
        }
        neck = new Model.Bone[5];
        Model.Bone at = chest;
        for (int i = 0; i < 5; i++) {
            at = i == 0 ? chest.bone("neck1", 0, 6, -21) : at.bone("neck" + (i + 1), 0, 0, -5);
            int w = 18 - i * 1;
            // Iron and slag in rings, and the fire going up the middle of it.
            neck[i] = at.box(-w / 2.0, -7, -4, w, 14, 5, i % 2 == 0 ? hide : METAL).box(-w / 2.0 + 1, -6, -5.6, w - 2, 12, 2, COALS).box(-w / 2.0 + 2, 5, -4.5, w - 4, 4, 4, bare);
            if (i % 2 == 0) spike(at, 0, 8, -2, 0, 1, .5, 5, 3);
        }
        head();
        tail = new Model.Bone[8];
        tailThick = new float[8];
        tailRest = new float[]{-5, -3, 0, 2, 3, 3, 2, 0};
        for (int i = 0; i < 8; i++) {
            at = i == 0 ? hips.bone("tail1", 0, 1, 9) : at.bone("tail" + (i + 1), 0, 0, 6);
            int w = 15 - i, h = 12 - i;
            tail[i] = at.box(-w / 2.0, -h / 2.0, 0, w, h, 5, hide).box(-w / 2.0 + 1, -h / 2.0 + 1, 4.4, w - 2, h - 2, 2, i < 5 ? COALS : plain(SLAG[0])).box(-w / 2.0 + 1, -h / 2.0 - 1, 0, w - 2, 3, 5, under);
            if (i < 6) for (int s = -1; s <= 1; s += 2) spike(at, s * (w / 2.0 - 2), h / 2.0 - 1, 3, s * .5, 1, .6, 6 - i / 2, 3);
            tailThick[i] = h / 2f + 1;
        }
        // What he pours out of himself he keeps on the end of it.
        at.box(-8, -6, 4, 16, 13, 13, slag(5, false)).box(-10, -4, 6, 20, 8, 8, slag(4, false)).box(-5, -5, 2, 10, 14, 17, slag(4, false));
        spike(at, -7, 5, 10, -.8, 1, .2, 7, 4);
        spike(at, 7, 5, 10, .8, 1, .2, 7, 4);
        spike(at, 0, 1, 18, 0, .2, 1, 7, 4);
        tailThick[7] = 7;
        for (int i = 0; i < 4; i++) leg(i);
        for (int i = 0; i < 2; i++) wing(i);
        patched();
        chest.bone("saddle", 0, 14, -14);
        // What he was put into eleven years ago: a band round all of him behind the arms, drawn to, and a ring on the top of it as thick as a man.
        yoke = chest.bone("yoke", 0, 0, 1);
        Paint band = Kiln.sheet(3);
        yoke.box(-17, -14, -3, 34, 3, 6, band).box(-17, -14, -3, 3, 27, 6, band).box(14, -14, -3, 3, 27, 6, band).box(-16, 12, -3, 32, 3, 6, band);
        for (int s = -1; s <= 1; s += 2) {
            yoke.box(s * 15.5 - 2.5, -3, -4, 5, 6, 8, METAL);
            for (int i = 0; i < 4; i++) Litter.rivet(yoke, s < 0 ? Paint.WEST : Paint.EAST, s * 17.4, -10 + i * 6.4, 0, IRON);
        }
        yoke.box(-5, 13, -4, 10, 4, 8, METAL);
        yoke.box(-6, 17, -1.5, 3, 9, 3, METAL).box(3, 17, -1.5, 3, 9, 3, METAL).box(-4, 24.5, -1.5, 8, 3, 3, METAL).box(-4, 15.5, -1.5, 8, 3, 3, METAL);
        yoke.bone("ring", 0, 26, 0);
    }

    /** Sheets of iron, no two from the same place. */
    private static Paint sheet(int which) {
        return near((f, x, y, z, u, v, w, h) -> {
            if (f == Paint.DOWN) return IRON[0];
            boolean nail = (u == 0 || u == w - 1) && v == 1 && w > 3;
            int i = 2 + which % 2 + (v == 0 || f == Paint.UP ? 1 : 0) - (v == h - 1 || u == w - 1 ? 1 : 0);
            return nail ? IRON[4] : which % 5 == 0 && v > h / 2 - pick(u, which, 83) % 2 ? of(RUST, i) : of(IRON, i);
        }, BEATEN, IRON, RUST);
    }

    private static Paint brickbat(int which) {
        return near((f, x, y, z, u, v, w, h) -> of(BRICK, 2 + which % 3 + (f == Paint.UP ? 1 : 0) - (f == Paint.DOWN ? 2 : 0) - (u == w - 1 ? 1 : 0)), FIRED, BRICK);
    }

    /** Slag that ran down and stopped. */
    private static void icicle(Model.Bone b, double x, double y, double z, int long_) {
        b.box(x - 1, y - long_ / 2, z - 1, 2, long_ / 2 + 1, 2, slag(0, false)).over(x - .5, y - long_, z - .5, 1, long_ - long_ / 2 + 1, 1, -.05, plain(SLAG[1]));
    }

    /** He mends himself with whatever he is hit with. */
    private void patched() {
        for (int s = -1; s <= 1; s += 2) {
            int out = s < 0 ? Paint.WEST : Paint.EAST;
            // The walls: bricks that have worked loose, some hanging out by half.
            for (int i = 0; i < 11; i++) {
                int k = pick(i, s, 97);
                chest.box(s * (15 + k % 3 * .4) - 2, -10.4 + i % 5 * 2.6, -21.5 + i * 7 % 19, 4, 2, 4, 0, k % 11 - 5, 0, brickbat(k));
            }
            Litter.plate(chest, out, s * 16.6, -4, -6, 8, 7, 1, 6, s * 7, sheet(1));
            Litter.plate(chest, out, s * 16.8, 4.4, -13, 9, 5, 1, 12, s * -5, sheet(5));
            Litter.shingles(waist, out, -6, 7, s * 14, 11, 2, 3, 4.4, 6, 21 + s, Kiln::sheet);
            Litter.shingles(hips, out, 1, 7, s * 12, 15, 3, 3, 4.4, 6, 25 + s, Kiln::sheet);
            for (int i = 0; i < 4; i++) {
                icicle(chest, s * 13.4, -13, -18 + i * 5.2, 3 + pick(i, s, 101) % 4);
                icicle(waist, s * 11, -12, -11 + i * 3.6, 3 + pick(i, s, 103) % 4);
            }
            for (int i = 0; i < 3; i++) Litter.rivet(chest, Paint.NORTH, s * 10, -7 + i * 4.4, -25.4, IRON);
            Litter.rivet(chest, Paint.NORTH, s * 5, 5, -25.8, IRON);
            Litter.rivet(chest, Paint.NORTH, s * 7, -12, -26.4, IRON);
            Litter.chain(chest, s * 13, 4, -23.4, 6, s * .1, IRON);
            for (int i = 0; i < 5; i++) {
                double w = (18 - i) / 2.0;
                Litter.plate(neck[i], out, s * (w + .4), i % 2 == 0 ? .5 : -1, -1.6, 5, 9, 1, 10, s * (i % 2 == 0 ? 6 : -5), sheet(i * 3 + s + 1));
                Litter.rivet(neck[i], out, s * (w + 1.4), 3, -1.6, IRON);
            }
            for (int i = 0; i < 7; i++) Litter.plate(tail[i], out, s * ((15 - i) / 2.0 + .4), 0, 2.4, 5, Math.max(4, 9 - i), 1, 10, s * (i % 2 == 0 ? 5 : -6), sheet(i * 2 + s + 1));
        }
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            int s = i % 2 == 0 ? -1 : 1, out = s < 0 ? Paint.WEST : Paint.EAST;
            double w = front ? 6 : 5.5;
            Model.Bone up = legs[i].upper, low = legs[i].lower, toe = legs[i].toes;
            Litter.shingles(up, Paint.NORTH, 0, 4, -6, w * 2 - 1, 2, 4, 4, 6, 41 + i, Kiln::sheet);
            Litter.shingles(low, out, 0, 0, s * (w - .4), 9, 2, 2, 4.4, 6, 47 + i, Kiln::sheet);
            for (int j = 0; j < 4; j++) {
                int k = pick(i, j, 107);
                low.box(-w + 1 + j * 2.6, -10 + j % 2 * 2.4, -6.4, 4, 2, 2, 0, k % 9 - 4, 0, brickbat(k));
            }
            for (int j = -1; j <= 1; j++) Litter.rivet(low, Paint.NORTH, j * (w - 1.6), -3.6, -7.2, IRON);
            if (!front) continue;
            // Round each fist a chain has melted on, and there are rivets in the band.
            for (int j = 0; j < 5; j++) {
                Litter.rivet(toe, out, s * 8.8, 4, -3.2 + j * .8 * (j % 2 == 0 ? 1 : -1), IRON);
                if (j < 4) toe.over(-7 + j * 3.8, 7.4, -8.6 + j % 2, 3, 1, 3, -.1, 0, j * 20, 0, (f, x, y, z, u, v, ww, h) -> ww == 3 && h == 3 && u == 1 && v == 1 ? 0 : IRON[f == Paint.UP ? 4 : 2]);
            }
            Litter.plate(toe, out, s * 8.6, 4.6, -7, 5, 6, 1, 4, s * 8, sheet(i * 5));
        }
        // Old customers.
        Litter.sword(waist, v(12, 6, -6), v(.8, 1, .1), 7, 0x3A4F78);
        Litter.sword(chest, v(-15, 1, -4), v(-1, .5, .4), 7, 0x7A2430);
        Litter.sword(hips, v(-9, 9, 4), v(-.4, 1, .3), 8, 0x2E5A3A);
        Litter.spear(chest, v(15, 5, -17), v(1, .8, -.1), 11, 0x8E2F3A);
        Litter.arrow(legs[0].upper, v(-7, -2, 2), v(-1, .5, .2), 7, 0xD8D2C0);
        Litter.arrow(legs[1].upper, v(8, 0, -3), v(1, .7, -.2), 7, 0xB23A34);
        Litter.arrow(neck[2], v(6, 7, -2), v(.4, 1, .1), 6, 0xD8D2C0);
        Litter.arrow(hips, v(11, 6, 6), v(1, .7, .5), 7, 0xD8D2C0);
        // His door had a lock on it once.
        Litter.chain(chest, -8.6, 9.4, -24.4, 2, 0, IRON);
        Litter.lock(chest, -8.6, 4.6, -26.4, 6, IRON);
        Paint drop = plain(glow(FIRE, 210));
        leak(jaw, -4, -7, -23, drop);
        leak(jaw, 5, -7, -20, drop);
        leak(jaw, 0, -7, -14, drop);
        leak(chest, -4, -13, -24, drop);
        leak(chest, 5, -13, -23, drop);
        leak(chest, 15, -10, -10, drop);
        leak(neck[2], 3, -6, -4, drop);
        leak(legs[0].upper, -3, -12, -6, drop);
        leak(legs[1].upper, 3, -12, -6, drop);
    }

    private static void spike(Model.Bone b, double x, double y, double z, double dx, double dy, double dz, int long_, int thick) {
        double[] e = stick(b, v(x, y, z), v(dx, dy, dz), long_ * .6, thick, slag(0, false));
        stick(b, e, v(dx, dy, dz), long_ * .5, thick - 1, METAL);
    }

    private static void plate(Model.Bone b, int s, int row) {
        Paint top = near((f, x, y, z, u, v, w, h) -> {
            boolean edge = u == 0 || v == 0 || u == w - 1 || v == h - 1;
            if (f == Paint.DOWN) return edge ? SLAG[0] : scale(x, z, 5, 4) < 0 ? glow(GOLD, 225) : pick(x / 5, z / 4, 53) % 3 == 0 ? glow(FIRE, 190) : glow(DEEP, 170);
            int k = pick(x / 3, z / 3, 51) % 7;
            return edge ? of(SLAG, f == Paint.UP ? 4 : 1) : k == 0 ? RUST[2] : k == 1 ? SLAG[4] : k == 2 ? SLAG[2] : SLAG[3];
        }, CLINKER, SLAG, RUST);
        int w = row == 0 ? 15 : row == 1 ? 14 : 12, l = row == 0 ? 17 : row == 1 ? 13 : 14;
        b.box(s < 0 ? -w : 0, 0, -l / 2.0, w, 3, l, top).box(s < 0 ? -w + 2 : 2, 2, -l / 2.0 + 2, w - 5, 3, l - 5, top).box(s < 0 ? -w - 2 : w - 3, -3, -l / 2.0 + 1, 5, 5, l - 3, top);
        // One great fin of slag on each, stepped back like broken slate.
        b.box(s * (w - 7) - 2, 3, -l / 2.0 + 3, 4, row == 0 ? 7 : 5, l - 5, 0, 0, s * -16, top).box(s * (w - 5.4) - 1.5, 4, -l / 2.0 + 7, 3, row == 0 ? 11 : 8, l - 9, 0, 0, s * -16, top);
        b.box(s * (w - 1.5) - .5, 3, -l / 2.0 + 2, 1, 1, 1, plain(IRON[4]));
    }

    private void leg(int i) {
        boolean front = i < 2;
        int s = i % 2 == 0 ? -1 : 1;
        String n = (front ? "F" : "B") + (s < 0 ? "L" : "R");
        Paint hide = slag(2, true), under = brick(1);
        Model.Bone up = (front ? chest : hips).bone("thigh" + n, s * (front ? 16 : 12), front ? 0 : -1, front ? -12 : 1);
        double a = front ? 13 : 11, b = front ? 12 : 10, c = front ? 4 : 5;
        int w = front ? 12 : 11;
        up.box(-w / 2.0, -a - 1, -6, w, (int) a + 6, 12, hide).box(s < 0 ? -w / 2.0 - 2 : w / 2.0 - 3, -8, -5, 5, 13, 10, slag(3, false));
        spike(up, s * (w / 2.0), 3, 0, s, .7, .3, front ? 8 : 6, 4);
        Model.Bone low = up.bone("shin" + n, 0, -a, 0).box(-w / 2.0 + .5, -b, -5.5, w - 1, (int) b + 2, 11, under).box(-w / 2.0 - .5, -b + 1, -7, w + 1, 8, 5, METAL);
        Model.Bone heel = low.bone("heel" + n, 0, -b, 0).box(-5, -c, -5, 10, (int) c + 3, 10, under);
        Model.Bone toe = heel.bone("foot" + n, 0, -c, 0);
        if (front) {
            // Fists. A hammer head for each, bound with iron.
            toe.box(-8, 0, -10, 16, 8, 14, slag(4, false)).box(-8.5, 2, -4, 17, 4, 4, METAL);
            for (int t = 0; t < 4; t++) toe.box(-8 + t * 4 + .5, 1, -12, 3, 5, 4, METAL).box(-8 + t * 4 + 1, 0, -14, 2, 3, 3, plain(IRON[4]));
        } else {
            toe.box(-6, 0, -7, 12, 5, 11, hide);
            for (int t = -1; t <= 1; t++) toe.box(t * 4 - 1.5, 0, -11, 3, 4, 5, METAL);
        }
        legs[i] = new Limb(up, low, heel, toe, s * (front ? 19f : 14f), front ? -17 : 14, front ? 1 : -1, .35f, front ? 6 : 22);
    }

    private void head() {
        head = neck[4].bone("head", 0, 0, -5);
        headX = 0;
        headY = 33;
        headZ = -50;
        jawLong = 25;
        jawDeep = 11;
        Paint hide = slag(2, true), black = plain(SLAG[0]);
        // An anvil: a waist of slag, a broad flat iron face, and the horn of it out over his nose.
        head.box(-7, -5, -11, 14, 9, 13, hide).box(-6, -4, -19, 12, 6, 9, hide).box(-9, 3, -13, 18, 4, 15, FACE).box(-7, 2, -21, 14, 4, 9, FACE).box(-4.5, 2.5, -26, 9, 3, 6, METAL).box(-2.5, 3, -30, 5, 2, 5, METAL);
        head.box(-6.5, -4, -23, 13, 3, 6, METAL).box(-5, -5, -10, 10, 2, 10, COALS);
        for (int s = -1; s <= 1; s += 2) {
            // Eyes down a slot, like looking into a stove.
            head.box(s < 0 ? -7.6 : 5.6, -1, -11, 2, 3, 6, black).box(s < 0 ? -7.8 : 6.8, 0, -10.4, 1, 1, 4, plain(glow(GOLD, 254))).box(s < 0 ? -7.8 : 6.8, 0, -9.2, 1, 1, 1, plain(glow(WHITE, 254)));
            head.box(s < 0 ? -6.4 : 3.4, -1, -19.6, 3, 2, 1, black).box(s < 0 ? -6 : 4, -.5, -20, 2, 1, 1, plain(glow(GOLD, 254)));
            head.bone(s < 0 ? "lidL" : "lidR", s * 7, 2.2, -8.4).box(-1.2, -3, -2.6, 2, 3, 5, hide);
            head.box(s < 0 ? -9.5 : 5.5, 1.5, -13, 4, 2, 10, 0, s * 6, s * -10, METAL);
            // Horns: out, then ahead.
            double[] a = stick(head, v(s * 7, 3, -2), v(s, .25, .25), 8, 6, slag(1, false));
            a = stick(head, a, v(s * .7, .6, -.5), 7, 5, METAL);
            a = stick(head, a, v(s * .1, .9, -.8), 6, 4, METAL);
            stick(head, a, v(s * -.3, 1, -.7), 5, 2, plain(IRON[4]));
            for (int i = 0; i < 4; i++) head.box(s * (i < 2 ? 5 : 6) - 1, -7 - (i == 1 ? 2 : 0), -22 + i * 3.4, 2, i == 1 ? 5 : 3, 2, METAL);
        }
        for (int i = -1; i <= 1; i++) head.box(i * 3 - 1, -6, -23, 2, 3, 2, METAL);
        jaw = head.bone("jaw", 0, -4, -2);
        jaw.box(-8, -7, -12, 16, 7, 13, hide).box(-8, -7, -23, 16, 5, 12, slag(3, false)).box(-7, -8, -21, 14, 2, 20, brick(1)).box(-8.5, -6, -24.5, 17, 4, 4, METAL).box(-6, -3, -20, 12, 2, 18, COALS);
        for (int s = -1; s <= 1; s += 2) {
            double[] a = stick(jaw, v(s * 7, -4, -21), v(s * .2, 1, -.1), 6, 4, METAL);
            stick(jaw, a, v(s * -.15, 1, .1), 5, 2, plain(IRON[4]));
            for (int i = 0; i < 3; i++) jaw.box(s * 7 - 1, -2.5, -17 + i * 4, 2, 3, 2, METAL);
        }
        for (int i = -1; i <= 1; i++) jaw.box(i * 4 - 1, -2.5, -24, 2, 3, 2, METAL);
        head.bone("mouth", 0, -5, -22);
    }

    private void wing(int i) {
        int s = i == 0 ? -1 : 1;
        Wing w = wings[i] = new Wing(s, chest, hips, 13, 5, 0, 13, 14, new double[]{17, 17, 16}, new double[]{11, 10, 9}, new double[]{-10, 34, 8, -26, -60}, new double[]{-64, 100, -76, -88, -100});
        w.foldLift = 34;
        w.foldSweep = -6;
        w.seam(14, 0, 1, 12, 1, 3);
        // Leather, pleated, patched, riveted down one side.
        w.skin(model, (bay, across, along, u, v) -> {
            double edge = 1 - .10 * Math.sin(across * Math.PI);
            if (along > edge) return 0;
            int pleat = (int) (across * 6);
            double in = across * 6 - pleat;
            if (along > edge - .06) return SOOT[0];
            if (pick(pleat, (int) (along * 5), bay + 3) % 13 == 0) return RUST[(int) (along * 5 * 3) % 3 == 0 ? 3 : 2];
            return of(SOOT, in < .25 ? 4 : in < .55 ? 3 : in < .8 ? 2 : 1);
        });
        w.arm.box(s < 0 ? -14 : 0, -3, -3, 14, 6, 6, slag(2, false)).box(s < 0 ? -16 : 11, -3.5, -3.5, 5, 7, 7, METAL);
        w.fore.box(s < 0 ? -14 : 0, -2, -2, 14, 4, 4, slag(1, false)).box(s < 0 ? -16 : 12, -2.5, -2.5, 4, 5, 5, METAL).box(s < 0 ? -16 : 14, 0, -7, 2, 2, 6, METAL);
        int[] near = {17, 17, 16}, far = {11, 10, 9};
        for (int f = 0; f < 3; f++) {
            w.near[f].box(s < 0 ? -near[f] : 0, -1, -1, near[f], 2, 2, METAL);
            w.far[f].box(s < 0 ? -far[f] : 0, -.5, -.5, far[f], 1, 1, METAL);
        }
    }

    // ---- where he can be hit

    private static Model slab(int i) {
        Model m = new Model("kiln_plate" + (i + 1), 8);
        m.fine = 2;
        plate(m.root("plate", 0, 0, 0), i % 2 == 0 ? -1 : 1, i / 2);
        return m.done();
    }

    private final Part[] parts = {
            shell(0), shell(1), shell(2), shell(3), shell(4), shell(5),
            new Part("grate", "body", -10, -12, -28, 10, 5, -18, 1.8, 0, null), new Part("head", "head", -10, -6, -30, 10, 8, 2, 1.1, 0, null), new Part("jaw", "jaw", -9, -8, -25, 9, 1, 1, 1.1, 0, null),
            new Part("body", "body", -16, -14, -22, 16, 13, 2, .8, 0, null), new Part("waist", "waist", -14, -13, -13, 14, 10, 1, .8, 0, null), new Part("hips", "hips", -12, -10, -7, 12, 10, 11, .8, 0, null),
            new Part("neck", "neck3", -9, -8, -9, 9, 9, 9, 1.2, 0, null),
            new Part("leg", "thighFL", -7, -14, -6, 6, 5, 6, .7, 0, null), new Part("leg", "thighFR", -6, -14, -6, 7, 5, 6, .7, 0, null), new Part("leg", "shinFL", -7, -20, -10, 7, 2, 6, .7, 0, null), new Part("leg", "shinFR", -7, -20, -10, 7, 2, 6, .7, 0, null),
            new Part("leg", "thighBL", -7, -12, -6, 6, 5, 6, .7, 0, null), new Part("leg", "thighBR", -6, -12, -6, 7, 5, 6, .7, 0, null), new Part("leg", "shinBL", -6, -16, -7, 6, 2, 6, .7, 0, null), new Part("leg", "shinBR", -6, -16, -7, 6, 2, 6, .7, 0, null),
            new Part("tail", "tail3", -7, -6, -6, 7, 6, 12, .7, 0, null), new Part("tail", "tail8", -10, -7, -6, 10, 9, 21, .6, 0, null)};

    private static Part shell(int i) {
        int s = i % 2 == 0 ? -1 : 1, w = i / 2 == 0 ? 17 : i / 2 == 1 ? 16 : 14, l = i / 2 == 0 ? 9 : 7;
        return new Part("plate" + (i + 1), "plate" + (i + 1), s < 0 ? -w : -1, -3, -l, s < 0 ? 1 : w, 9, l, .35, .07, slab(i));
    }

    @Override
    public Part[] parts() {
        return parts;
    }
}
