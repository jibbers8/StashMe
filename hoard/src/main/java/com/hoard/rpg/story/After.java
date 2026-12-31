package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.List;

/** What became of everybody: a name and a line each, for how this story went. */
public final class After {
    private After() {
    }

    public static List<String[]> of(Facts f, String dragon) {
        List<String[]> l = new ArrayList<String[]>();
        String last = "";
        for (String s : Texts.read("after")) {
            String[] a = Texts.parts(s, 3);
            if (a[0].equals(last) || !When.of(a[1]).holds(f)) continue;
            last = a[0];
            l.add(new String[]{a[0], a[2]});
        }
        l.add(new String[]{dragon == null || dragon.isEmpty() ? "The dragon" : dragon, "ate the slippers, and slept on the Queen's feet, and was good. Mostly."});
        l.add(new String[]{"And you", "were asked what you would like. You said you would like to mind some horses."});
        return l;
    }
}
