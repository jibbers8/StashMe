package com.hoard.rpg;

/** A torn chain on the collar of somebody who throws his whole neck round: from his left to his right, a yard above the floor. Out of its way is further off than it is long, or in under his chin. */
public final class Lash {
    /** Seconds into it at which it begins to come round and takes to do it, how near he cannot bring it and how far it goes, and how many degrees to either side. */
    public static final double FROM = 1.25, TAKES = .4, NEAR = 4.4, FAR = 10.6, HALF = 112;

    private Lash() {
    }

    /** Degrees to the right of straight ahead at which its end is. Before it comes it is drawn back to the left, and one sees it lie there. */
    public static double at(double t) {
        double back = Math.max(0, Math.min(1, (t - .25) / .7)), on = Math.max(0, Math.min(1, (t - FROM) / TAKES));
        return -HALF - 30 * back * (1 - on) + 2 * HALF * on;
    }

    /** When it goes by whoever stands on that side of him, in seconds. */
    public static double when(double side) {
        return FROM + TAKES * (side + HALF) / (2 * HALF);
    }

    /** How much of its length is stretched out: dragged along it is slack, and it goes round like an iron bar. */
    public static double out(double t) {
        double k = Math.max(0, Math.min(1, (t - .9) / .4)), l = Math.max(0, Math.min(1, (t - FROM - TAKES - .1) / .5));
        return k * k * (3 - 2 * k) * (1 - l);
    }

    public static boolean is(double t) {
        return t > .2 && t < FROM + TAKES + .7;
    }
}
