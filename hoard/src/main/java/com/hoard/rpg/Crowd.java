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

    /** How many may come in at once, when that many would against one alone. */
    public static int attackers(int alone, int friends) {
        return alone + more(friends);
    }
}
