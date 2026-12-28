package com.riftfall.core;

import java.util.Collection;

/** Opt-in difficulty: Complaints, or what you have formally asked the city to stop holding back. Each point of heat adds 8% to seeds earned. */
public enum Pact {
    FEROCITY("Staff Too Gentle", 3, 1, "One more enemy may be attacking you at the same time, per rank."),
    ENDURANCE("Broke Too Easily", 3, 1, "Every fight but a boss's has one more wave, per rank."),
    HASTE("Slow Service", 2, 2, "Enemies move 12% faster per rank."),
    SWARM("Understaffed", 2, 2, "Fights bring 25% more enemies per rank."),
    NOBILITY("Asked for a Manager", 2, 2, "Any ordinary enemy may turn out to be an elite: 8% per rank."),
    AUSTERITY("Too Much Fuss", 2, 1, "The drinking fountains are dry. At rank 2, seeing off a boss heals nothing either."),
    USURY("Far Too Cheap", 2, 1, "Shops never sell juice, and show one thing fewer per rank."),
    EXTREMITY("Skip the Pleasantries", 1, 4, "Bosses begin in their second phase.");

    /** With this much on file, the city begins by offering four cuttings instead of three. */
    public static final int GREETING = 4;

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

    /** Ranks are indexed by ordinal. A save may know of fewer than there are. */
    public static int totalHeat(int[] ranks) {
        int h = 0;
        for (Pact p : values()) if (p.ordinal() < ranks.length) h += ranks[p.ordinal()] * p.heat;
        return h;
    }
}
