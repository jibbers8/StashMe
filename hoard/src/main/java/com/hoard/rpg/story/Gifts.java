package com.hoard.rpg.story;

import java.util.HashMap;
import java.util.Map;

/** What comes of the small things one meets on the way: words/asides.txt. */
public final class Gifts {
    private static final Map<String, String[]> ALL = new HashMap<String, String[]>();

    static {
        for (String l : Texts.read("asides")) {
            String[] p = Texts.parts(l, 2);
            ALL.put(p[0], Texts.words(p[1]));
        }
    }

    private Gifts() {
    }

    /** Null for nothing. */
    public static String[] of(String id) {
        return ALL.get(id);
    }
}
