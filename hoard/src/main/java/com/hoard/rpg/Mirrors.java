package com.hoard.rpg;

/** What light does for Amaranth, and how much of it there has to be. */
public final class Mirrors {
    /** How many are held up to him. */
    public static final int MANY = 3;
    /** How far round him it is noon, in blocks; and how fast he can look along a hall, in degrees a second: slower than anybody runs. */
    public static final double NOON = 7.5, LOOKS = 30;
    /** How far his back has to be from the window before it finds nothing there to shine on, as a cosine. */
    public static final double TURNED = .25;

    private Mirrors() {
    }

    /** The part of his health that comes back in a second with so many mirrors on him. One is nearly what a good arm takes; three are more. */
    public static double heals(double mirrors) {
        return .0055 * Math.min(3, mirrors);
    }

    /** What he can be brought back to in which act: what has been fought through stays fought through. */
    public static double most(int act) {
        return act <= 1 ? 1 : act == 2 ? .66 : .33;
    }
}
