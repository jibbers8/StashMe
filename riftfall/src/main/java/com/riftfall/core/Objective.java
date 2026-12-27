package com.riftfall.core;

/** What a fight asks of you. Varying this is what keeps the fifth room of a floor from feeling like the first. */
public enum Objective {
    SLAY("Clear the room"),
    SURVIVE("Hold on until closing time"),
    ANCHORS("Silence the loudspeakers"),
    BOUNTY("Kill the marked one");

    public final String label;

    Objective(String label) {
        this.label = label;
    }
}
