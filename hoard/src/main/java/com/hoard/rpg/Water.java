package com.hoard.rpg;

/** Lord Fenn's water: how high it stands, and how fast what runs over it is. */
public final class Water {
    /** Blocks a second: of the ring that goes out from his bow, and of his tide. */
    public static final double BOW = 9.5, TIDE = 9;
    /** Ticks he is gone for when he goes under. */
    public static final int UNDER = 52;

    private Water() {
    }

    /** How high it stands, in blocks, in which act of his, and how much poise he has left, 0 to 1. Never over the mouth of anybody who stands in it. */
    public static double stands(int act, double poise) {
        double full = act <= 1 ? .32 : act == 2 ? .62 : .95;
        return full * (.35 + .65 * Math.max(0, Math.min(1, poise)));
    }

    /** What is left of somebody's pace who stands in it so deep. To the ankles it is nothing; to the waist it is a fifth. */
    public static double wades(double deep) {
        return 1 - .22 * Math.max(0, Math.min(1, (deep - .35) / .6));
    }
}
