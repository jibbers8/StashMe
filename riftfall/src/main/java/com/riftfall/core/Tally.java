package com.riftfall.core;

/** What somebody has done, over every shift. */
public class Tally {
    public int runs, wins, kills, bestFloor, maxHeat;
    /** A bit for each floor whose boss has been put an end to. */
    public int felled;
    /** How many different ones have been found. */
    public int grafts, property;

    public boolean felled(int floor) {
        return (felled & 1 << floor % Scaling.STORY_FLOORS) != 0;
    }
}
