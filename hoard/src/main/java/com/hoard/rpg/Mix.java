package com.hoard.rpg;

/** What two spells make of each other when the second comes to somebody who still carries the first. It does not matter which was there first. */
public enum Mix {
    NONE(0, 0, 0, 0, 0),
    /** Fire and lightning: a great bang, and whoever stands near has his share of it. */
    BLAST(30, 30, 20, 26, 4.5),
    /** Lightning and cold: dead still, for a moment. */
    STOP(10, 12, 0, 0, 0),
    /** Fire and cold: a cloud. Nobody in it is quite steady, and nobody sees us. */
    STEAM(6, 10, 3, 10, 4);

    /** The marks a spell leaves, by the numbers they go by everywhere. */
    public static final int BURNING = 1, CHILLED = 2, CHARGED = 3;
    /** Ticks somebody stands still for, is unsteady for in the steam, and is lost to us for in it. */
    public static final int STILL = 26, UNSTEADY = 12, HIDDEN = 50;

    /** What it costs the one who carried them, and those near him; and how near that is. */
    public final float harm, poise, harmNear, poiseNear, reach;

    Mix(double harm, double poise, double harmNear, double poiseNear, double reach) {
        this.harm = (float) harm;
        this.poise = (float) poise;
        this.harmNear = (float) harmNear;
        this.poiseNear = (float) poiseNear;
        this.reach = (float) reach;
    }

    public static Mix of(int had, int comes) {
        if (had == comes || had < 1 || comes < 1 || had > 3 || comes > 3) return NONE;
        int without = BURNING + CHILLED + CHARGED - had - comes;
        return without == CHILLED ? BLAST : without == BURNING ? STOP : STEAM;
    }

    /** What happens when this comes to somebody who has that: both gone at once, or, for whoever can leave two, kept for the next blow. */
    public static Mix comes(int had, int comes, boolean keepsBoth) {
        return keepsBoth ? NONE : of(had, comes);
    }
}
