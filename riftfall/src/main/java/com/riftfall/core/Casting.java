package com.riftfall.core;

/** A bell, a mould or a ladle too big to be made of blocks. The plan keeps its place solid and the client draws the metal. */
public final class Casting {
    public static final int BRONZE = 0, GREEN = 1, CLAY = 2;

    /** Middle of the mouth, relative to the middle of the room. */
    public double x, y, z;
    public double radius, height;
    /** Radians it leans over, and the direction it leans in. */
    public double tilt, lean;
    /** How much of the lip is missing, from 0 to 1. */
    public double chip;
    public int metal;
    /** Mouth up, holding metal: a ladle. */
    public boolean ladle;
    /** Hangs free and can swing. */
    public boolean swings;

    /** Radius of a bell at a height, both as fractions: a flared lip, a waist and a shoulder. */
    public static double profile(double t) {
        if (t < .12) return 1 - t * 1.4;
        if (t < .45) return .83 - (t - .12) * .55;
        if (t < .8) return .65 - (t - .45) * .25;
        return .56 - (t - .8) * 1.6;
    }

    /** Whether the lip has broken away here. */
    public static boolean gone(double t, double angle, double chip) {
        return t < chip * (.55 + .45 * Math.sin(angle * 2) + .25 * Math.sin(angle * 5));
    }
}
