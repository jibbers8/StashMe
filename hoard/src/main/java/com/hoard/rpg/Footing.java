package com.hoard.rpg;

/**
 * For how long nobody can break somebody again who has just been broken. Whoever went down gets up with its guard whole, and gets its turn
 * before the next blow may count against that guard: otherwise the first break of a fight would be the end of it. In ticks.
 */
public final class Footing {
    /** A finisher is the end of being down, but it is seen to get up. */
    public static final int RISES = 10;
    private int firm;
    /** Until it can be stopped or thrown off balance again by anything but its guard giving out. */
    private int spared;

    /** The guard is gone, and it will lie there for so long. */
    public void broke(boolean grand, int down) {
        firm = down + (grand ? 180 : Math.max(60, down * 3 / 2));
    }

    /** What it was down for has been done to it: it lies there no longer, and holds firm for longer still. */
    public int finished(boolean grand, int left) {
        firm = grand ? 260 : 80;
        return Math.min(left, RISES);
    }

    public void tick() {
        if (firm > 0) firm--;
        if (spared > 0) spared--;
    }

    /**
     * Something would bring it to a stand without breaking it: a freeze, a friend thrown into it, a wall. For how long it does: not at all
     * while it holds firm or has only just had the like, and half as long if it is one of the great ones.
     */
    public int stops(boolean grand, int ticks) {
        if (firm > 0 || spared > 0) return 0;
        int n = grand ? ticks / 2 : ticks;
        spared = n + Math.max(grand ? 160 : 80, n * 4);
        return n;
    }

    /** Whether a blow tells against its guard now. */
    public boolean gives() {
        return firm == 0;
    }
}
