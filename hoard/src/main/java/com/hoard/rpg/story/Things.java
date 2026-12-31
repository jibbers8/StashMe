package com.hoard.rpg.story;

import com.hoard.engine.land.Places;

import java.util.ArrayList;
import java.util.List;

/** Everything one can put a hand to, from things.txt. */
public final class Things {
    public static final class Thing {
        public final String id, look, words;
        public final Spot spot;
        /** Whether it is there at all, and whether it will open. */
        public final When when, open;
        public final String[] effects;

        Thing(String id, String look, String words, String spot, String when, String effects) {
            this.id = id;
            this.look = look;
            this.words = words;
            this.spot = Spot.of(spot);
            StringBuilder there = new StringBuilder(), open = new StringBuilder();
            for (String w : Texts.words(when)) (w.startsWith("cleared:") ? open : there).append(w).append(' ');
            this.when = When.of(there.toString());
            this.open = When.of(open.toString());
            this.effects = Texts.words(effects);
        }
    }

    private static List<Thing> all;

    private Things() {
    }

    /** Those with a star are counted out once, by the marks there are. */
    public static synchronized List<Thing> all(Places places) {
        if (all != null) return all;
        List<Thing> l = new ArrayList<Thing>();
        for (String s : Texts.read("things")) {
            String[] p = Texts.parts(s, 6);
            if (!p[0].contains("*")) {
                l.add(new Thing(p[0], p[1], p[2], p[3], p[4], p[5]));
                continue;
            }
            String mark = p[3].substring(0, p[3].indexOf('*'));
            for (Places.Place m : places.like(mark)) {
                String n = m.name.substring(mark.length());
                l.add(new Thing(p[0].replace("*", n), p[1], p[2], p[3].replace("*", n), p[4].replace("*", n), p[5].replace("*", n)));
            }
        }
        return all = l;
    }

    /** Null if there is no such thing. */
    public static Thing of(Places places, String id) {
        for (Thing t : all(places)) if (t.id.equals(id)) return t;
        return null;
    }
}
