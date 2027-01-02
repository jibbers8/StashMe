package com.hoard.rpg;

import com.hoard.rpg.story.Facts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Lord Fenn's seven. Six of them have been at that table since the water rose and one has walked in and sat down, alive; which one, and by what it is
 * to be seen, is dealt anew for every country and kept on the tale: "sup.is.aunt", "sup.breath". Three things show on whoever it is, one out of
 * each pair of {@link Sign}. And each of the seven has something about them that looks like one of these and is not, for a reason that somebody else there knows.
 */
public final class Guests {
    public static final List<String> ALL = Collections.unmodifiableList(Arrays.asList("aunt", "bride", "captain", "fiddler", "pedlar", "steward", "tides"));

    /** Two to be seen across the hall, two that are on the table, and two for whoever talks to them. */
    public enum Sign {
        /** Bubbles. */
        BREATH,
        /** Hair, and all that is loose, hangs as it does up here. */
        HANGS,
        /** The flame before them goes to and fro with it. */
        LEANS,
        /** What is in the cup gets less, and there are bones on the plate. */
        EMPTIES,
        BLINKS,
        /** They have been on the road this week. */
        TODAY;

        public String flag() {
            return "sup." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private Guests() {
    }

    /** What is about them every evening and looks like it. Nobody is told by the sign that would have been theirs anyway. */
    public static Sign like(String who) {
        switch (who) {
            case "aunt": return Sign.LEANS;
            case "bride": return Sign.HANGS;
            case "captain": return Sign.EMPTIES;
            case "pedlar": return Sign.BLINKS;
            case "steward": return Sign.BREATH;
            case "tides": return Sign.TODAY;
            default: return null;
        }
    }

    /** The flags of one evening. */
    public static List<String> deal(Random r) {
        List<String> l = new ArrayList<String>();
        String who = ALL.get(r.nextInt(ALL.size()));
        l.add("sup.is." + who);
        Sign[] s = Sign.values();
        for (int i = 0; i < s.length; i += 2) {
            Sign one = s[i + r.nextInt(2)];
            if (one == like(who)) one = one == s[i] ? s[i + 1] : s[i];
            l.add(one.flag());
            // So that what they say about it can be asked for in people.txt with one word.
            if (one == Sign.TODAY) l.add("sup.knows." + who);
        }
        return l;
    }

    /** Who it is, or null before it was dealt. */
    public static String alive(Facts f) {
        for (String w : ALL) if (f.flag("sup.is." + w)) return w;
        return null;
    }

    public static boolean shows(Facts f, String who, Sign s) {
        return who.equals(alive(f)) && f.flag(s.flag()) && !f.flag("sup.right");
    }

    /** Whether he would have anybody to supper: not once he has stood up for us, and not when all of them have gone. */
    public static boolean may(Facts f) {
        return !f.flag("met.fenn") && !f.flag("down.fenn") && !f.flag("felled.fenn") && !f.flag("freed.dirge");
    }

    /** Whether they are at table. */
    public static boolean on(Facts f) {
        return may(f) && alive(f) != null;
    }

    /** Whether we have said one way or the other. */
    public static boolean settled(Facts f) {
        return f.flag("sup.done");
    }

    /** Somebody is glad of us, and knows where the sluice is. */
    public static boolean friend(Facts f) {
        return f.flag("sup.friend") && !f.flag("sup.right") && !f.flag("sup.rude");
    }

    /** He owes us something. */
    public static boolean obliged(Facts f) {
        return f.flag("sup.right") && !f.flag("sup.rude");
    }

    /** Those who get up when he does, and not for us. */
    public static List<String> against(Facts f) {
        List<String> l = new ArrayList<String>();
        for (String w : ALL) if (f.flag("sup.hurt." + w)) l.add(w);
        if (f.flag("sup.rude")) for (String w : new String[]{"captain", "steward", "fiddler"}) if (l.size() < 2 && !l.contains(w) && !w.equals(alive(f))) l.add(w);
        return l;
    }

    /** How high his water stands for it, as against how high it would have. */
    public static double water(Facts f) {
        return f.flag("sup.rude") ? 1.3 : friend(f) ? .5 : 1;
    }

    /** Who is on the wall with us on the night, because we said nothing. Null if it is nobody. */
    public static String beside(Facts f) {
        return friend(f) && f.flag("felled.fenn") ? alive(f) : null;
    }
}
