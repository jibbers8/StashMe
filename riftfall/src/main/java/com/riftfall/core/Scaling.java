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

    public static boolean isBossFloor(int floor) {
        return floor % FLOORS_PER_ACT == FLOORS_PER_ACT - 1;
    }

    public static float mobHealth(int floor, int partySize, int[] pacts) {
        // Builds multiply rather than add, so this has to bend upwards to stay with them.
        float base = 1f + .30f * floor + .075f * floor * floor;
        return base * (1f + .55f * (partySize - 1)) * (1f + .20f * pacts[Pact.ENDURANCE.ordinal()]);
    }

    public static float mobDamage(int floor, int[] pacts) {
        return (.8f + .085f * floor) * (1f + .20f * pacts[Pact.FEROCITY.ordinal()]);
    }

    public static float mobSpeed(int[] pacts) {
        return 1f + .12f * pacts[Pact.HASTE.ordinal()];
    }

    /** Point budget for one wave of enemies. */
    public static float waveBudget(int floor, int partySize, int[] pacts) {
        return (4.5f + Math.min(floor, 12) * .55f) * (1f + .35f * (partySize - 1)) * (1f + .25f * pacts[Pact.SWARM.ordinal()]);
    }

    /** What a flat number from a boon or relic is worth on this floor, so that it still tells against late enemies. */
    public static float flat(int floor, float each) {
        return 1f + each * floor;
    }

    /** How many ordinary enemies may be in the middle of an attack at the same time. */
    public static int attackers(int floor, int partySize) {
        return 2 + Math.min(2, floor / FLOORS_PER_ACT) + partySize - 1;
    }

    public static float eliteChance(int floor, int[] pacts) {
        return Math.min(.35f, .02f * floor) + .08f * pacts[Pact.NOBILITY.ordinal()];
    }

    /** Shards for the whole run. Dying keeps 60%; walking out keeps everything; victory adds half again. */
    public static int shards(int roomsCleared, int elites, int bosses, int heat, Outcome outcome) {
        float raw = roomsCleared * 2f + elites * 4f + bosses * 25f;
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
