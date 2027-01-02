package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.List;

/** What people say as one goes by, from heard.txt. */
public final class Heard {
    public final String who, words;
    /** What they do with it: a nod, a sigh, or nothing. */
    public final String how;
    /** And when: after so many letters. */
    public final int at;
    public final When when;
    private static List<Heard> all;

    private Heard(String who, String when, String says) {
        this.who = who;
        this.when = When.of(when);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\((\\w+)\\)\\s*").matcher(says);
        boolean any = m.find();
        how = any ? m.group(1) : null;
        at = any ? m.start() : 0;
        words = m.replaceAll("");
    }

    /** A line that is for a moment and not for any time: see {@link Evening}. */
    public static Heard line(String who, String says) {
        return new Heard(who, "", says);
    }

    /** Something that is said once, and by nobody else. */
    public Heard(String words) {
        this("", "", words);
    }

    public static synchronized List<Heard> all() {
        if (all != null) return all;
        List<Heard> l = new ArrayList<Heard>();
        for (String s : Texts.read("heard")) {
            String[] a = Texts.parts(s, 3);
            l.add(new Heard(a[0], a[1], a[2]));
        }
        return all = l;
    }

    public static List<Heard> of(String who, Facts f) {
        List<Heard> l = new ArrayList<Heard>();
        for (Heard h : all()) if (h.who.equals(who) && h.when.holds(f)) l.add(h);
        return l;
    }
}
