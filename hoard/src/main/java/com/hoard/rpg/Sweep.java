package com.hoard.rpg;

/** A dragon's breath, drawn across the floor from its left to its right. The way out is round behind the end it began at, or out of its reach. */
public final class Sweep {
    public static final Sweep HAWTHORN = new Sweep(1.1, 2.65, 54 / 1.5, -26, 28, 15, 15, 22), DIRGE = new Sweep(1.2, 3.55, 60 / 2.3, -30, 30, 16.5, 14, 20), KILN = new Sweep(1.45, 3.8, 56 / 2.3, -28, 28, 15, 14, 18);

    /** Seconds into it at which it begins and ends, and degrees a second it goes across. */
    public final double from, until, goes;
    /** Degrees to the right of straight ahead it begins and ends at, blocks it reaches from its middle, and degrees to either side that it burns. */
    public final double left, right, far, half;
    /** Degrees a second the whole dragon turns after us meanwhile. */
    public final double follows;

    private Sweep(double from, double until, double goes, double left, double right, double far, double half, double follows) {
        this.from = from;
        this.until = until;
        this.goes = goes;
        this.left = left;
        this.right = right;
        this.far = far;
        this.half = half;
        this.follows = follows;
    }

    public boolean burns(double t) {
        return t > from && t < until;
    }

    /** Where it points so many seconds in. */
    public double at(double t) {
        return Math.max(left, Math.min(right, left + (t - from) * goes));
    }

    /** And how fast the dragon is turning after us then. */
    public double turn(double t) {
        return follows;
    }
}
