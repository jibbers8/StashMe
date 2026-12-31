package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.List;

/**
 * A few words that are true or not: {@code spring=3 !burnt has:item.ring}. All of them must hold. A quest's name alone means that it is
 * going on; {@code done:} that it is over; {@code cleared:} that a camp has been; {@code once} is for whoever says it to keep.
 */
public final class When {
    public static final When ALWAYS = new When("");
    public final String words;
    public final boolean once;
    private final List<String[]> all = new ArrayList<String[]>();

    private When(String words) {
        this.words = words;
        boolean once = false;
        for (String w : words.trim().split("\\s+")) {
            if (w.isEmpty()) continue;
            if (w.equals("once")) {
                once = true;
                continue;
            }
            boolean not = w.startsWith("!");
            if (not) w = w.substring(1);
            String kind = "is", name = w, than = "";
            int at;
            if ((at = w.indexOf(':')) > 0) {
                kind = w.substring(0, at);
                name = w.substring(at + 1);
            } else for (String s : new String[]{"=", ">", "<"})
                if ((at = w.indexOf(s)) > 0) {
                    kind = s;
                    name = w.substring(0, at);
                    than = w.substring(at + 1);
                }
            all.add(new String[]{not ? "!" : "", kind, name, than});
        }
        this.once = once;
    }

    public static When of(String words) {
        return words == null || words.trim().isEmpty() ? ALWAYS : new When(words.trim());
    }

    public boolean holds(Facts f) {
        for (String[] w : all) if (is(f, w) == w[0].equals("!")) return false;
        return true;
    }

    private static boolean is(Facts f, String[] w) {
        String kind = w[1], name = w[2];
        if (kind.equals("done")) return f.step(name) < 0;
        if (kind.equals("has")) return f.items(name.substring(name.indexOf('.') + 1)) > 0;
        if (kind.equals("cleared")) return f.flag("cleared." + name);
        if (kind.equals("is")) return Quests.has(name) ? f.step(name) > 0 : f.flag(name);
        // A quest that is over is further on than any step of it.
        int s = f.step(name), n = Integer.parseInt(w[3]);
        if (s < 0) s = 99;
        return kind.equals("=") ? s == n : kind.equals(">") ? s > n : s < n;
    }

    /** For the tests: every name in it, with what it is a name of. */
    public List<String[]> names() {
        return all;
    }
}
