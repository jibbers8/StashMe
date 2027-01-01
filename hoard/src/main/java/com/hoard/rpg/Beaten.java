package com.hoard.rpg;

import java.util.ArrayList;
import java.util.List;

/**
 * What the save says of the four great dragons. One of them is "beaten" from the moment it has nothing left, and "dead" once it has finished
 * dying, which takes it a while. Whoever leaves in between has won all the same.
 */
public final class Beaten {
    public static final String[] ALL = {"hawthorn", "dirge", "kiln", "vesper"};

    /** The five who are people, by the names of their kinds. Kept in the same way, and told of as Deeds.FELLED. */
    public static final String[] LORDS = {"sorrel", "hald", "fenn", "orla", "amaranth"};

    /** Fighting one of them once more, in a dream beside a hearth. Not offered until somebody has seen it through to the end: -Dhoard.dreams=true to try it. */
    public static final boolean DREAMS = Boolean.getBoolean("hoard.dreams");

    /** The page it stands on, whatever that is kept in. */
    public interface Page {
        boolean says(String what);
    }

    private Beaten() {
    }

    public static String beaten(String dragon) {
        return dragon + " beaten";
    }

    public static String dead(String dragon) {
        return dragon + " dead";
    }

    /** Those that were beaten and whose death nobody has been told of. */
    public static List<String> owed(Page page) {
        List<String> l = new ArrayList<String>();
        for (String d : ALL) if (page.says(beaten(d)) && !page.says(dead(d))) l.add(d);
        return l;
    }

    /** The country begins at nought. West of that there is only the sun, and nothing to stand on. */
    public static boolean outAtSea(double x) {
        return x < 0;
    }
}
