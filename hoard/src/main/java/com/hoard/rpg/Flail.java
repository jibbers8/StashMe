package com.hoard.rpg;

/**
 * A hammer on the end of a chain: where it is at any moment of each of the things that are done with one. Whoever draws it and whoever is struck by it both ask here.
 * In blocks from the feet of him who swings it: to his right, up, and ahead.
 */
public final class Flail {
    private Flail() {
    }

    /** Thrown: when it leaves his hand, how fast it flies and how far at most; when he begins to pull, and when he has it again. */
    public static final double LOOSED = 1.15, SPEED = 27, FAR = 13.5, HAULS = 2.3, HOME = 3.05;
    /** Whirled: from when to when it is out of his hand, when it has come down to where it strikes people, and when he takes it in. */
    public static final double RISES = .95, DOWN = 2, IN = 4.6, TAKEN = 5.3, ROUND = 8.4;
    /** Who stands nearer to him than this has it going round over his head. */
    public static final double INSIDE = 6;
    /** How near the middle of it has to come to somebody. */
    public static final double WIDE = 1.15;
    private static final double HAND_R = .9, HAND_UP = 3.6, HAND_ON = 1.6;

    /** Thrown as far as that. False if it is in his hand. */
    public static boolean cast(double t, double reach, double[] out) {
        if (t < LOOSED || t > HOME) return false;
        double over = reach / SPEED, on;
        if (t < HAULS) {
            on = Math.min(1, (t - LOOSED) / over);
            double y = HAND_UP + (.45 - HAND_UP) * on + 1.1 * on * (1 - on) * 2;
            put(out, HAND_R * (1 - on), y, HAND_ON + (reach - HAND_ON) * on);
        } else {
            // It has to be got out of the floor first, and then it comes all at once, and low.
            double u = (t - HAULS) / (HOME - HAULS);
            on = 1 - u * u;
            double up = Math.max(0, 1 - on / .3);
            put(out, HAND_R * (1 - on), .5 + (HAND_UP - 1.4) * up * up, HAND_ON + (reach - HAND_ON) * on);
        }
        return true;
    }

    /** Whether it can hurt anybody at that moment. */
    public static boolean flies(double t, double reach) {
        return t >= LOOSED && t < LOOSED + reach / SPEED + .03 || t > HAULS + .12 && t < HOME - .08;
    }

    /** How far round it has gone, in degrees to his left from straight ahead. */
    public static double round(double t) {
        double s = Math.max(0, t - RISES), quick = Math.min(s, 1.1);
        return 40 - (170 * s + 210 * (quick * quick / 2.2 + Math.max(0, s - 1.1)));
    }

    /** How far out it is. */
    public static double out(double t) {
        double k = t < DOWN ? soft((t - RISES) / (DOWN - RISES)) : t > IN ? 1 - soft((t - IN) / (TAKEN - IN)) : 1;
        return 1.6 + (ROUND - 1.6) * k;
    }

    public static boolean whirl(double t, double[] out) {
        if (t < RISES || t > TAKEN) return false;
        double a = Math.toRadians(round(t)), r = out(t), k = (r - 1.6) / (ROUND - 1.6);
        put(out, -Math.sin(a) * r, 5.4 - 4.2 * k, Math.cos(a) * r);
        return true;
    }

    public static boolean whirls(double t) {
        return t > DOWN - .25 && t < IN + .15;
    }

    /** Caught: wound twice round something that far ahead of him, and there it stays until he has torn it off again. */
    public static final double WINDS = .55, TEARS = 3.3, BACK = 3.65;

    public static boolean caught(double t, double reach, double[] out) {
        if (t > BACK) return false;
        if (t < TEARS) {
            double u = Math.min(1, t / WINDS), a = Math.toRadians(-60 - 560 * (1 - (1 - u) * (1 - u))), r = 1.9 - .95 * u;
            put(out, -Math.sin(a) * r, 1.3 + .25 * Math.sin(a), reach + Math.cos(a) * r);
        } else {
            double u = (t - TEARS) / (BACK - TEARS);
            put(out, HAND_R * u, 1.3 + 2.4 * Math.sin(u * Math.PI / 2), reach + (HAND_ON - reach) * u);
        }
        return true;
    }

    private static double soft(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    private static void put(double[] o, double right, double up, double ahead) {
        o[0] = right;
        o[1] = up;
        o[2] = ahead;
    }
}
