package com.hoard.rpg.quarrel;

import com.hoard.rpg.House;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What they say, from quarrel.txt; and what is said about them at the inn, which is never quite what happened. */
public final class Lines {
    private static final Map<String, List<String>> ALL = new HashMap<String, List<String>>();

    static {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Lines.class.getResourceAsStream("/assets/hoard/words/quarrel.txt"), Charset.forName("UTF-8")))) {
            for (String s; (s = r.readLine()) != null; ) {
                int bar = s.indexOf('|');
                if (s.startsWith("/") || bar < 0) continue;
                String key = s.substring(0, bar).trim();
                if (!ALL.containsKey(key)) ALL.put(key, new ArrayList<String>());
                ALL.get(key).add(s.substring(bar + 1).replace("(still) ", "").trim());
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Lines() {
    }

    public static List<String> of(String key) {
        List<String> l = ALL.get(key);
        return l == null ? Collections.<String>emptyList() : l;
    }

    /** What somebody of that house says to it; n is for which of them. "" if they have nothing to say to that. */
    public static String of(String what, House who, int n) {
        List<String> l = new ArrayList<String>(of(what + " " + who.name().toLowerCase()));
        // What anybody might say is said by those who have little of their own.
        if (l.size() < 2) l.addAll(of(what));
        return l.isEmpty() ? "" : l.get(Math.floorMod(n, l.size()));
    }

    /** How they are spoken of in the town. */
    public static String called(House h) {
        switch (h) {
            case CROWN: return "our lot";
            case MARROW: return "the Marrows";
            case FENN: return "the drowned ones";
            case LEAVINGS: return "Sorrel's lot";
            default: return "the bright ones";
        }
    }

    private static final String[] WHAT = {"salt", "fish", "eels", "wax", "wood", "cheese", "left boots", "hats"}, MANY = {"Two", "Nine", "Forty", "Seven", "A hundred", "Eleven"};
    private static final House[] WHO = {House.CROWN, House.MARROW, House.FENN, House.LEAVINGS};

    /** It as the town tells it: everything as it was, but for one thing. */
    public static String rumour(News n) {
        List<String> l = of("news " + n.kind);
        if (l.isEmpty()) return "";
        String s = l.get(n.odd % l.size());
        boolean full = !n.what.isEmpty() && !n.what.equals("way");
        List<String> may = new ArrayList<String>();
        for (String w : new String[]{"{by}", "{to}", "{hold}", "{what}", "{n}"}) if (s.contains(w)) may.add(w);
        String wrong = may.get(n.odd / 7 % may.size());
        // Nobody has ever counted them, so that is always wrong; and then the rest may be right.
        if (s.contains("{n}")) wrong = "{n}";
        int k = n.odd / 31;
        s = s.replace("{n}", MANY[k % MANY.length]);
        s = s.replace("{hold}", (wrong.equals("{hold}") ? other(Hold.values(), n.hold, k) : n.hold == null ? Hold.CROSS : n.hold).name);
        s = s.replace("{what}", wrong.equals("{what}") || !full ? WHAT[k % WHAT.length].equals(n.what) ? "turnips" : WHAT[k % WHAT.length] : n.what.equals("toll") ? "money" : n.what);
        House by = wrong.equals("{by}") ? other(WHO, n.by, k) : n.by, to = wrong.equals("{to}") ? other(WHO, n.to, k) : n.to;
        // Nobody robs himself, not even at the inn.
        if (by == to && s.contains("{by}") && s.contains("{to}")) by = other(WHO, by, k + 1);
        s = s.replace("{by}", called(by)).replace("{to}", called(to));
        StringBuilder b = new StringBuilder(s);
        for (int i = 0; i < b.length(); i++) if (i == 0 || i > 1 && b.charAt(i - 1) == ' ' && (b.charAt(i - 2) == '.' || b.charAt(i - 2) == '?')) b.setCharAt(i, Character.toUpperCase(b.charAt(i)));
        return b.toString();
    }

    private static <T> T other(T[] of, T not, int k) {
        T t = of[Math.floorMod(k, of.length)];
        return t == not ? of[Math.floorMod(k + 1, of.length)] : t;
    }
}
