package com.riftfall.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Who comes together. A wave is built round a pair that asks two different things at once, and whatever is left of its
 * budget is filled up at random. Enemies go by the names of {@code MobKind}, which checks at startup that these exist and
 * cost what is said here.
 */
public final class Waves {
    /** A few that belong together, and what they cost between them. */
    public static final class Recipe {
        public final String name;
        public final int act;
        public final float cost;
        /** Fit for somebody's first two rooms. */
        public final boolean easy;
        public final List<String> kinds;

        private Recipe(int act, boolean easy, String name, float cost, String... kinds) {
            this.act = act;
            this.easy = easy;
            this.name = name;
            this.cost = cost;
            this.kinds = Collections.unmodifiableList(Arrays.asList(kinds));
        }
    }

    private static final Recipe[] ALL = {
            // The balloon does not choose sides, and the meters stand where it goes off.
            new Recipe(0, true, "a balloon in a queue", 4.5f, "BLASTLING", "HUSK", "HUSK", "HUSK"),
            new Recipe(0, true, "post behind meters", 5, "BONE_ARCHER", "BONE_ARCHER", "HUSK", "HUSK"),
            new Recipe(0, true, "an outdoor table", 4.5f, "WEAVER", "WEAVER", "WEAVER", "BONE_ARCHER"),
            // It is only safe to hit once it has fallen over, and that is when the post comes.
            new Recipe(0, false, "one to bait and two to cross", 5.6f, "GRAVEKNIGHT", "BONE_ARCHER", "BONE_ARCHER"),
            new Recipe(0, false, "keep walking, mind the lids", 4.4f, "CULTIST", "WEAVER", "WEAVER"),
            new Recipe(0, false, "a balloon at the lights", 4.9f, "CULTIST", "BLASTLING", "HUSK"),

            new Recipe(1, false, "the desk and its riders", 7, "FLAMECALLER", "ASHEN_GUARD", "ASHEN_GUARD"),
            new Recipe(1, false, "feeding time", 6.4f, "CINDERMAGE", "CINDERMAGE", "EMBERLING", "EMBERLING", "EMBERLING", "EMBERLING"),
            new Recipe(1, false, "the gym on a hot floor", 7.2f, "FORGE_GOLEM", "SLAGBOMB", "SLAGBOMB"),
            new Recipe(1, false, "one behind, one in front", 6, "FORGE_GOLEM", "CINDERMAGE"),
            new Recipe(1, false, "rush hour", 5.2f, "ASHEN_GUARD", "ASHEN_GUARD", "EMBERLING", "EMBERLING"),
            new Recipe(1, false, "mind where you stand", 5.6f, "SLAGBOMB", "ASHEN_GUARD", "CINDERMAGE"),

            // Put the light out first, if the hoses will let you.
            new Recipe(2, false, "a light over the hoses", 7, "HERALD", "STALKER", "STALKER"),
            new Recipe(2, false, "bath time", 6.4f, "SENTINEL", "VOIDLING", "VOIDLING", "VOIDLING", "VOIDLING"),
            new Recipe(2, false, "between swings", 7.2f, "DREADNOUGHT", "NULL_SEER", "NULL_SEER"),
            new Recipe(2, false, "a basket by lamplight", 7.4f, "HERALD", "DREADNOUGHT", "VOIDLING", "VOIDLING"),
            new Recipe(2, false, "out of every hole", 6.4f, "STALKER", "STALKER", "VOIDLING", "VOIDLING", "VOIDLING", "VOIDLING"),
            new Recipe(2, false, "two of you and a tub", 6, "SENTINEL", "NULL_SEER"),
    };

    /** The first three fights there are, wave by wave: one thing to learn in each, then the same thing in company. */
    private static final String[][][] OPENING = {
            {{"HUSK", "HUSK", "HUSK"}, {"HUSK", "HUSK", "BLASTLING"}},
            {{"HUSK", "HUSK", "BONE_ARCHER", "BONE_ARCHER"}, {"HUSK", "HUSK", "BLASTLING", "BONE_ARCHER"}},
            {{"GRAVEKNIGHT", "WEAVER", "WEAVER"}, {"GRAVEKNIGHT", "HUSK", "HUSK", "BONE_ARCHER"}},
    };

    private Waves() {}

    public static List<Recipe> all() {
        return Collections.unmodifiableList(Arrays.asList(ALL));
    }

    /** What a wave is built round: something that can be paid for, and never the same as the last one. Null if nothing fits. */
    public static Recipe pick(Random r, int act, float budget, boolean easy, Recipe last) {
        List<Recipe> pool = new ArrayList<Recipe>();
        for (Recipe x : ALL) if (x.act == act && x != last && x.cost <= budget && (!easy || x.easy)) pool.add(x);
        return pool.isEmpty() ? null : pool.get(r.nextInt(pool.size()));
    }

    /** step counts rooms from the landing and wave from 0. Null once the run is out of its opening. */
    public static List<String> opening(int floor, int step, int wave) {
        if (floor != 0 || step < 1 || step > OPENING.length || wave >= OPENING[step - 1].length) return null;
        return Arrays.asList(OPENING[step - 1][wave]);
    }
}
