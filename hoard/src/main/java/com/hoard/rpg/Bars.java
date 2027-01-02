package com.hoard.rpg;

import com.hoard.rpg.story.Facts;

/**
 * The iron in the way into Kilnhall. Runa stands before it, and has it drawn up for whoever brings a light, or has brought one that is out. It keeps
 * people out and not in: for whoever is behind it, it goes up.
 */
public final class Bars {
    /** Where it hangs, and how far either side of that the passage goes. */
    public static final double X = 565.5, Z = 154.3, WIDE = 5.2;
    /** As near as one can come. */
    public static final double NEAR = .55;

    private Bars() {
    }

    /** Whether it is down, for a story that stands like this. Whoever has already stood before him has been let in, whatever else is written there. */
    public static boolean down(Facts f) {
        int s = f.step("fire");
        return s >= 0 && s < 4 && !f.flag("met.hald") && !f.flag("felled.hald") && !f.flag("freed.kiln");
    }

    /** Where somebody is who was at z before and is now here: no further in than the iron, if that is where he comes from. */
    public static double hold(double x, double was, double z) {
        return Math.abs(x - X) < WIDE && was >= Z && z < Z + NEAR ? Z + NEAR : z;
    }

    /** Whether somebody stands behind it and wants to go out. */
    public static boolean behind(double x, double z) {
        return Math.abs(x - X) < WIDE && z < Z && z > Z - 8;
    }
}
