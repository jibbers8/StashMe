package com.hoard.rpg;

/**
 * The wind on the way up to Kilnhall. It comes in gusts that travel: one sees the snow lift further up before one feels anything. It is worked out
 * from the hour alone, so that everybody in the country has the same one.
 */
public final class Gale {
    /** The stair, the flat above it, and where the mountain begins to keep the wind off again. */
    public static final double FOOT = 309.5, TOP = 262, OUT = 234, DOOR = 167;
    /** How fast a gust travels, in blocks a second. */
    public static final double PACE = 12;
    private static final double W0 = 544, E0 = 559, W1 = 515, E1 = 610;
    private static final double[] DOWN = {0, -.7071, .7071}, ACROSS = {.97, 0, .243};

    private Gale() {
    }

    /** Which way it blows here: x y z, one long. Null where there is none worth speaking of. */
    public static double[] way(double x, double z) {
        if (z < FOOT && z > TOP - 2 && x > W0 && x < E0) return DOWN;
        if (z <= OUT + 2 && z > DOOR - 3 && x > W1 && x < E1) return ACROSS;
        return null;
    }

    /** From one gust to the next, and how long one lasts, where it meets somebody at z. The last stretch before the door has hardly a pause. */
    public static double every(double z) {
        return z > TOP - 2 ? 10.5 : 9;
    }

    public static double lasts(double z) {
        return z > TOP - 2 ? 2.4 : 2.6 + 2.6 * smooth(200, 192, z);
    }

    /** How hard it blows, 0 to 1, at this moment in this place. t: seconds the country has had. */
    public static double at(double t, double x, double z) {
        double[] w = way(x, z);
        if (w == null) return 0;
        double h = Math.hypot(w[0], w[2]), along = (x * w[0] + z * w[2]) / h, every = every(z), last = lasts(z);
        double own = t - along / PACE, n = Math.floor(own / every), in = own - n * every - late(n);
        double edge = w == DOWN ? smooth(FOOT, FOOT - 3, z) * smooth(TOP - 2, TOP + 1, z) : smooth(OUT + 2, OUT - 2, z) * smooth(DOOR - 3, DOOR + 2, z);
        return edge * strong(n) * smooth(0, .4, in) * (1 - smooth(last - .6, last, in));
    }

    /** In how many seconds there will be one here; 0 while there is. */
    public static double ahead(double t, double x, double z) {
        for (double s = 0; s < 24; s += .1) if (at(t + s, x, z) > .15) return s;
        return 24;
    }

    /** How far down its way the front of the n-th gust has got, reckoned along the wind like {@link #along}. The stretch is the one that z is in. */
    public static double front(double t, double n, double z) {
        return PACE * (t - n * every(z) - late(n));
    }

    /** Which gust was the last to come through here. */
    public static double last(double t, double x, double z) {
        return Math.floor((t - along(x, z) / PACE) / every(z));
    }

    /** How far down the wind a place is. */
    public static double along(double x, double z) {
        double[] w = way(x, z);
        return w == null ? 0 : (x * w[0] + z * w[2]) / Math.hypot(w[0], w[2]);
    }

    private static double late(double n) {
        return 1.6 * luck(n, 3);
    }

    private static double strong(double n) {
        return .82 + .18 * luck(n, 5);
    }

    private static double luck(double n, int of) {
        long h = (long) n * 0x9E3779B97F4A7C15L + of * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        return ((h ^ h >>> 29) & 0xFFFF) / 65535.0;
    }

    static double smooth(double a, double b, double v) {
        double t = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
