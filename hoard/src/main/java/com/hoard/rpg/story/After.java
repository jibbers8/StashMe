package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.List;

/** What became of everybody: a name, a line, and the scene in words/scenes one sees meanwhile, for how this story went. */
public final class After {
    private After() {
    }

    public static List<String[]> of(Facts f, String dragon) {
        List<String[]> l = new ArrayList<String[]>();
        String last = "";
        for (String s : Texts.read("after")) {
            String[] a = Texts.parts(s, 4);
            if (a[0].equals(last) || !When.of(a[1]).holds(f)) continue;
            last = a[0];
            l.add(new String[]{a[0], a[2], a[3]});
        }
        l.add(new String[]{dragon == null || dragon.isEmpty() ? "The dragon" : dragon, "ate the slippers, slept on the Queen's feet, and was good.", "after.dragon"});
        l.add(new String[]{"And you", "were asked what you would like. You said: some horses to mind.", "after.you"});
        return l;
    }
}
