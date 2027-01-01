package com.hoard.rpg;

/** Whether a guard that has just gone up can still turn a blow, or only hold it off. In ticks. */
public final class Guarding {
    /** So long after the last time it went up it may be a parry again. */
    private static final int APART = 9;
    /** Never in time for anything. */
    public static final int LATE = -99;
    private int raised = -99;

    /**
     * It goes up. again: nobody pressed for it, it only comes back behind a blow because the button is still down. parried: when something
     * was last turned. Gives the tick from which to reckon whether a blow was met in time.
     */
    public int up(int now, boolean again, int parried) {
        if (again) return LATE;
        // Up and down as fast as one can is not a parry every time: only one that had time to come down, or has just turned something.
        int since = now - raised >= APART || parried >= raised ? now : LATE;
        raised = now;
        return since;
    }
}
