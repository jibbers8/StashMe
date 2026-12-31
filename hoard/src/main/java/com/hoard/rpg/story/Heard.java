package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.List;

/** What people say as one goes by, from heard.txt. */
public final class Heard {
    public final String who, words;
    /** What they do with it: a nod, a sigh, or nothing. */
    public final String how;
    public final When when;
    private static List<Heard> all;

    private Heard(String who, String when, String says) {
        this.who = who;
        this.when = When.of(when);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\((\\w+)\\)\\s*").matcher(says);
        how = m.find() ? m.group(1) : null;
        words = m.replaceAll("");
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
