package com.riftfall.core;

import java.util.Collection;

/** Opt-in difficulty. Each point of heat (shown to players as "weight") adds 8% to shards earned. */
public enum Pact {
    FEROCITY("Ferocity", 3, 1, "Enemies deal 20% more damage per rank."),
    ENDURANCE("Endurance", 3, 1, "Enemies have 20% more health per rank."),
    HASTE("Haste", 2, 2, "Enemies move 12% faster per rank."),
    SWARM("Swarm", 2, 2, "Fights bring 25% more enemies per rank."),
    NOBILITY("Nobility", 2, 2, "Ordinary enemies may be elite: 8% per rank."),
    AUSTERITY("Austerity", 2, 1, "Healing is 25% weaker per rank."),
    USURY("Usury", 2, 1, "Shop prices rise 35% per rank."),
    EXTREMITY("Extremity", 1, 4, "Bosses begin in their second phase.");

    public final String label;
    public final int maxRank;
    public final int heat;
    public final String text;

    Pact(String label, int maxRank, int heat, String text) {
        this.label = label;
        this.maxRank = maxRank;
        this.heat = heat;
        this.text = text;
    }

    /** Ranks are indexed by ordinal. */
    public static int totalHeat(int[] ranks) {
        int h = 0;
        for (Pact p : values()) h += ranks[p.ordinal()] * p.heat;
        return h;
    }
}
