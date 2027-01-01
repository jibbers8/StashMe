package com.hoard.rpg;

/**
 * Somebody who has gone down on his knees and not out, because there is a friend about who can still pull him up. It goes on for as long as
 * there is a friend on his feet, and never for longer than it was meant to: one way or the other he is out of it again.
 */
public final class Down {
    /** Ticks: how long he lasts, and for how long a friend has to hold on to him without letting go. */
    public static final int LASTS = 400, PULL = 50;
    /** How near the friend has to stay, and how much of his health he gets up with. */
    public static final float REACH = 3.2f, PART = 1 / 3f;

    public enum Now {DOWN, UP, OUT}

    private int left = LASTS, pulled;

    /** Whether one who has no health left goes down instead of out. standing: how many friends are on their feet; ground: there is some under him. */
    public static boolean goes(int standing, boolean ground) {
        return standing > 0 && ground;
    }

    /** A twentieth of a second. held: a friend has hold of him. */
    public Now tick(boolean held, int standing, boolean ground) {
        if (!goes(standing, ground)) return Now.OUT;
        left--;
        if (!held) {
            pulled = 0;
            return left <= 0 ? Now.OUT : Now.DOWN;
        }
        // Nobody slips away out of a friend's hands.
        left = Math.max(1, left);
        return ++pulled >= PULL ? Now.UP : Now.DOWN;
    }

    /** Seconds. */
    public float left() {
        return left / 20f;
    }

    /** 0 to 1. */
    public float pulled() {
        return pulled / (float) PULL;
    }
}
