package com.riftfall.core;

/** What a fight asks of you. Varying this is what keeps the fifth room of a floor from feeling like the first. */
public enum Objective {
    /** The one there is nothing to say about: it is what a room full of enemies looks like. */
    SLAY("Clear the room", ""),
    SURVIVE("Hold on until closing time", "Stay alive until the clock runs out. They do not stop coming."),
    ANCHORS("Silence the loudspeakers", "Break all three. More come until you do."),
    BOUNTY("Kill the marked one", "The rest go when it does.");

    public final String label;
    /** How to go about it. */
    public final String how;

    Objective(String label, String how) {
        this.label = label;
        this.how = how;
    }
}
