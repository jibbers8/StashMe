package com.hoard.rpg;

/** What comes up out of the ground under us: how long the mark of it lies there first, and how wide it is. Somebody in the very middle must have the time to walk out. */
public enum Rise {
    BOUGH("bough", 1.4, 2.1), THORN("thorn", .8, 1.35), SPOUT("spout", 1.15, 3.9), JET("spout", 1.15, 2.5), VENT("vent", 1.1, 2.1), MOUND("mound", .75, 1.7), FLARE("vent", 1.1, 1.7), WELL("spout", 1.1, 2.2);

    /** How fast somebody wades who has water to the knees, next to how fast he goes on dry ground. A whole dragon is fought in it, and he has to be able to get out of the way there too. */
    public static final double WADES = .85;

    public final String kind;
    /** Seconds before it comes up, at the least. */
    public final double wait;
    /** Blocks from its middle to its edge. */
    public final double wide;

    Rise(String kind, double wait, double wide) {
        this.kind = kind;
        this.wait = wait;
        this.wide = wide;
    }
}
