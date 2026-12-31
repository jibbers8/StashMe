package com.hoard.rpg;

/** What changes for those who fight us when there are more of us. Alone, nothing does. */
public final class Crowd {
    /** Nobody counts friends beyond the fourth. */
    public static final int MOST = 4;

    private Crowd() {
    }

    private static int more(int friends) {
        return Math.max(1, Math.min(MOST, friends)) - 1;
    }

    /** How many times as much it takes to kill somebody whom so many of us fight at once. */
    public static float health(int friends) {
        return 1 + .6f * more(friends);
    }

    /** The same for breaking it. */
    public static float poise(int friends) {
        return 1 + .3f * more(friends);
    }

    /**
     * How little one of us is worth going for, for somebody who can choose: the least of these is the one. Near counts most, then who has
     * just hurt it, then who has nobody on him yet; and it does not change its mind for the sake of a step.
     */
    public static double pull(double blocks, boolean hurtIt, int onHim, boolean already) {
        return blocks - (hurtIt ? 4 : 0) + onHim * 2.5 - (already ? 3 : 0);
    }

    /** How many may come in at once, when that many would against one alone. */
    public static int attackers(int alone, int friends) {
        return alone + more(friends);
    }
}
