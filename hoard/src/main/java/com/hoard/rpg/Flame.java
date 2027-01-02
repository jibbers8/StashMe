package com.hoard.rpg;

/** The flame on the Long Candle: how much of it there is, and what the wind takes of it. */
public final class Flame {
    /** What a whole gust in the face takes in a second, and what comes back in a quiet one. */
    private static final double TAKES = .85, MENDS = .36;
    /** As fast as one goes with four feet of candle in both hands, as against empty ones, and backwards. */
    public static final float PACE = .8f, BACKWARDS = .5f;

    /** 0 to 1. */
    public double size;
    public boolean lit;

    public void light() {
        if (!lit) size = .3;
        lit = true;
    }

    public void out() {
        lit = false;
        size = 0;
    }

    /**
     * @param wind   how hard it blows, 0 to 1
     * @param open   how much of it gets past whatever stands in between, 0 to 1
     * @param back   1 with one's back to it, 0 from the side, -1 with it in one's face
     * @param speed  how fast one goes, in blocks a second
     * @return whether it has gone out just now
     */
    public boolean step(double dt, double wind, double open, double back, double speed) {
        if (!lit) return false;
        double felt = felt(wind, open, back, speed);
        size = Math.max(0, Math.min(1, size + (felt < .1 ? MENDS * (1 - felt * 10) : -TAKES * felt) * dt));
        if (size > 0) return false;
        out();
        return true;
    }

    /** What of the wind gets to it. Whoever runs makes his own. */
    public static double felt(double wind, double open, double back, double speed) {
        double body = Gale.smooth(.25, .8, back), go = Math.max(0, Math.min(1, speed / 4.3));
        double past = 1 - body * (1 - Math.min(1, .12 + .5 * go));
        return Math.min(1, wind * open * past + .6 * Gale.smooth(4.3, 5.4, speed));
    }
}
