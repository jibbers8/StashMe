package com.riftfall.core;

import java.util.Collection;

/** Opt-in difficulty: Complaints, or what you have formally asked the city to stop holding back. Each point of heat adds 8% to seeds earned. */
public enum Pact {
    FEROCITY("Staff Too Gentle", 3, 1, "Enemies hit 20% harder per rank."),
    ENDURANCE("Broke Too Easily", 3, 1, "Enemies have 20% more health per rank."),
    HASTE("Slow Service", 2, 2, "Enemies move 12% faster per rank."),
    SWARM("Understaffed", 2, 2, "Fights bring 25% more enemies per rank."),
    NOBILITY("Asked for a Manager", 2, 2, "Any ordinary enemy may turn out to be an elite: 8% per rank."),
    AUSTERITY("Too Much Fuss", 2, 1, "Healing is 25% weaker per rank."),
    USURY("Far Too Cheap", 2, 1, "Shop and repair prices rise 35% per rank."),
    EXTREMITY("Skip the Pleasantries", 1, 4, "Bosses begin in their second phase.");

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
