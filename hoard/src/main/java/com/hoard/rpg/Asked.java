package com.hoard.rpg;

import java.util.Arrays;
import java.util.List;

/** What a client may ask for about the small things one meets by the way, which play on its own side: no more than they can need. */
public final class Asked {
    private static final List<String> ROUSED = Arrays.asList("wolf", "goblin cutter", "hedge mage", "ogre"), FLAGS = Arrays.asList("trust", "helped.cart", "helped.handcart", "found.mill", "wolves.know");
    /** So many at once, and a new one after so many seconds. */
    private static final double MANY = 6, EVERY = 15;

    private double may = MANY, since = Double.NaN;

    /** Whether it may write that down in the tale. The story's own names are not its business. */
    public static boolean flag(String name) {
        return FLAGS.contains(name) || name.matches("(aside|play)\\.[a-z .]{1,32}|lamp\\.[2-5]|light\\.(here|stands)");
    }

    /** Whether it can have come upon that: "aside oak". */
    public static boolean found(String mark) {
        return mark.matches("aside [a-z][a-z .]{0,31}");
    }

    /** Somebody in a scene by the way turns into a real one. now: seconds. */
    public boolean rouse(String kind, double now) {
        if (!ROUSED.contains(kind)) return false;
        if (!Double.isNaN(since)) may = Math.min(MANY, may + Math.max(0, now - since) / EVERY);
        since = now;
        if (may < 1) return false;
        may--;
        return true;
    }

    /** A number out of a message: one that can be reckoned with. */
    public static boolean fine(double v) {
        return Math.abs(v) < 1e9;
    }
}
