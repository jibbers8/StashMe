package com.riftfall.core;

/** All difficulty and economy curves in one place. floor is zero-based across the whole run. */
public final class Scaling {
    public static final int FLOORS_PER_ACT = 3;
    public static final int ACTS = 3;
    public static final int STORY_FLOORS = FLOORS_PER_ACT * ACTS;

    private Scaling() {}

    public static int act(int floor) {
        return (floor / FLOORS_PER_ACT) % ACTS;
    }

    /** There is a boss on every floor. Every third is one of the great ones. */
    public static boolean great(int floor) {
        return floor % FLOORS_PER_ACT == FLOORS_PER_ACT - 1;
    }

    /** Between the landing and the boss. */
    public static final int FEWEST_ROOMS = 6, MOST_ROOMS = 10;

    /** How many rooms a floor is, before its boss: six or seven at the top of the city, nine or ten at the bottom. */
    static int rooms(int floor, int extra) {
        return Math.min(MOST_ROOMS, FEWEST_ROOMS + Math.min(floor, STORY_FLOORS - 1) * 3 / (STORY_FLOORS - 1) + extra);
    }

    public static float mobHealth(int floor, int partySize, int[] pacts) {
        // Builds multiply rather than add, so this has to bend upwards to stay with them.
        float base = 1f + .30f * floor + .075f * floor * floor;
        // The last floors are met with a build that has come together, and it does that all at once.
        base *= 1f + .06f * Math.max(0, floor - 2 * FLOORS_PER_ACT + 1);
        return base * (1f + .5f * (partySize - 1));
    }

    /**
     * What a bigger party adds to a boss, on top of what it adds to everybody. A room grows in two ways, more of them and
     * tougher ones, and a boss only in one, so four people would have gone through it in half the time.
     */
    public static float bossHealth(int partySize) {
        return (1f + .8f * (partySize - 1)) / (1f + .5f * (partySize - 1));
    }

    public static float mobDamage(int floor, int[] pacts) {
        // By the fourth floor everyone can mend, so from there on a mistake has to cost more to cost anything.
        // The last act is met with a build that has come together, and what does not hurt by then is not there.
        return 1.4f + .1f * floor + .16f * Math.max(0, floor - FLOORS_PER_ACT + 1) + .03f * Math.max(0, floor - 2 * FLOORS_PER_ACT + 1);
    }

    /** The first two rooms there are belong to whoever is still looking for the buttons. */
    public static float welcome(int floor, int depth) {
        return floor == 0 && depth <= 2 ? .72f : 1;
    }

    /** The most one blow may take, as a share of full health. Nobody who comes to one unhurt is finished by it. */
    public static final float WORST_BLOW = .6f;

    /** What a boss's blows are worth on top of that. The first three are met by people who have never seen one; the last four by people who have a build. */
    public static float bossDamage(int floor) {
        return floor < FLOORS_PER_ACT ? .9f + .04f * floor : 1f + .13f * Math.min(5, floor - FLOORS_PER_ACT);
    }

    /** What seeing off a boss mends, as a share of health. Later builds mend themselves, and with half on top no floor would leave a mark on the next. */
    public static float bossHeal(int floor) {
        return floor < FLOORS_PER_ACT ? .5f : floor < 2 * FLOORS_PER_ACT ? .3f : .2f;
    }

    /** The same for the drinking fountain. */
    public static float fountainHeal(int floor) {
        return floor < FLOORS_PER_ACT ? .45f : floor < 2 * FLOORS_PER_ACT ? .35f : .25f;
    }

    public static float mobSpeed(int[] pacts) {
        return 1f + .12f * pacts[Pact.HASTE.ordinal()];
    }

    /** Point budget for one wave of enemies. */
    public static float waveBudget(int floor, int partySize, int[] pacts) {
        return (6f + Math.min(floor, 12) * .7f) * (1f + .3f * (partySize - 1)) * (1f + .25f * pacts[Pact.SWARM.ordinal()]);
    }

    /** How much there is of a fight by how far along its floor it is. It averages out at one. */
    public static float climb(int step, int steps) {
        return .85f + .3f * step / Math.max(1, steps - 1);
    }

    /** What a flat number from a boon or relic is worth on this floor, so that it still tells against late enemies. */
    public static float flat(int floor, float each) {
        return 1f + each * floor;
    }

    /** How many may be on their feet at once. Whoever else was sent for waits outside, so a full room stays one the server can think for. */
    public static int alive(int floor, int partySize) {
        return Math.min(18, 7 + Math.min(4, floor / 2) + 3 * (partySize - 1));
    }

    /** The next wave comes when only this many of the last one are left, so that a room is never waited in. */
    public static int stragglers(int floor, int partySize) {
        return (floor < FLOORS_PER_ACT ? 1 : 2) + partySize - 1;
    }

    /** How much longer the one a room is about lasts than another of its kind. What is dear is tough enough already. */
    public static float lead(int floor, float cost) {
        return (floor == 0 ? 2.2f : floor == 1 ? 3f : 4.4f) * 2 / Math.max(2, cost);
    }

    /** How many ordinary enemies may be in the middle of an attack at the same time. */
    public static int attackers(int floor, int partySize) {
        // They queue politely on the first floor only.
        return (floor == 0 ? 2 : floor < 2 * FLOORS_PER_ACT ? 3 : 5) + partySize - 1;
    }

    /** The same, with one more for each time somebody has complained that they wait. */
    public static int attackers(int floor, int partySize, int[] pacts) {
        return attackers(floor, partySize) + pacts[Pact.FEROCITY.ordinal()];
    }

    public static float eliteChance(int floor, int[] pacts) {
        return Math.min(.35f, .02f * floor) + .08f * pacts[Pact.NOBILITY.ordinal()];
    }

    /** Shards for the whole run. Dying keeps 60%; walking out keeps everything; victory adds half again. */
    public static int shards(int roomsCleared, int elites, int bosses, int heat, Outcome outcome) {
        float raw = roomsCleared * 2f + elites * 4f + bosses * 12f;
        return Math.round(raw * (1f + .08f * heat) * outcome.multiplier);
    }

    public enum Outcome {
        DEATH(.6f), EXTRACTED(1f), VICTORY(1.5f);

        public final float multiplier;

        Outcome(float multiplier) {
            this.multiplier = multiplier;
        }
    }
}
