package com.hoard.engine.cast.wyrm;

/**
 * The strings a dragon is moved by. Everything it does is so much on each of these, added up; what comes out is turned into bones by
 * {@link Beast}, which looks after feet staying put, necks bending and wings folding.
 * Shifts are in blocks and turns in degrees; x is to its right, y up, z behind. Turns: nose up, to its left, and right side up are more than 0.
 */
final class Pull {
    private Pull() {
    }

    /** The whole body about its hips. */
    static final int BX = 0, BY = 1, BZ = 2, PITCH = 3, YAW = 4, ROLL = 5;
    /** The chest against the hips. */
    static final int ARCH = 6, BEND = 7, TWIST = 8;
    /** The head: where it is held, and which way it points, whatever the body is doing under it. */
    static final int HX = 9, HY = 10, HZ = 11, HP = 12, HW = 13, HR = 14;
    static final int JAW = 15, TONGUE = 16, LID = 17, EAR = 18;
    /** How the neck leaves the chest and comes into the skull. */
    static final int NAPE = 19, THROAT = 20;
    /** Tail: up and to the left at its root, and how much it curls up and to the left along its length. */
    static final int TP = 21, TW = 22, TCP = 23, TCW = 24;
    /** Wings, for each side: 0 folded to 1 spread, raised, swept forward, twisted leading edge up, bent at the elbow and wrist. */
    static final int OPEN = 25, LIFT = 26, SWEEP = 27, TWIRL = 28, BENT = 29, WING = 5;
    /** Feet, for each: 1 when it goes where it is told rather than standing, and where, from its ordinary place; and how far its toes point down. */
    static final int FW = 35, FX = 36, FY = 37, FZ = 38, FP = 39, FOOT = 5;
    /** Breath in and out, 0 to 1 on top of its own; how brightly it shines, on top of 1; and four for each kind to use as it likes. */
    static final int LUNG = 55, SHINE = 56, OWN = 57;
    /** How much quicker than usual the tail follows: for when it is used. */
    static final int QUICK = 61;
    static final int MANY = 64;

    /** Wing strings for both sides at once, when given to {@link Track#key}. */
    static final int OPEN2 = 100 + OPEN, LIFT2 = 100 + LIFT, SWEEP2 = 100 + SWEEP, TWIRL2 = 100 + TWIRL, BENT2 = 100 + BENT;
    /** The feet by name. */
    static final int FL = 0, FR = 1, BL = 2, BR = 3;

    static int foot(int which, int string) {
        return string + which * FOOT;
    }

    static int left(int string) {
        return string;
    }

    static int right(int string) {
        return string + WING;
    }
}
