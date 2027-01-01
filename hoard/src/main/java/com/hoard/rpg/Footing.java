package com.hoard.rpg;

/**
 * For how long nobody can break somebody again who has just been broken. Whoever went down gets up with its guard whole, and gets its turn
 * before the next blow may count against that guard: otherwise the first break of a fight would be the end of it. In ticks.
 */
public final class Footing {
    /** A finisher is the end of being down, but it is seen to get up. */
    public static final int RISES = 10;
    private int firm;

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
    }

    /** Whether a blow tells against its guard now. */
    public boolean gives() {
        return firm == 0;
    }
}
