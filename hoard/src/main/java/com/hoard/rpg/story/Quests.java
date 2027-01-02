package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything there is to do, from quests.txt. */
public final class Quests {
    public static final class Step {
        /** What to do, as the glass says it. */
        public final String words;
        private final When other;
        private final String otherwise;
        /** A mark, or somebody, as "who:queen", or several, as "who:ghost.queue,child": the first who has something to say. */
        public final String where;
        /** The deed that moves it on, what it is done to, and how many. "" if only talking does. */
        public final String deed, to;
        public final int many;
        /** What we write down when it begins. */
        public final String journal;
        /** What happens when it begins. */
        public final String[] effects;

        Step(String[] p) {
            String[] q = p[1].split(" ~ ");
            words = q[0];
            other = When.of(q.length > 1 ? q[1] : "");
            otherwise = q.length > 2 ? q[2] : null;
            where = p[2];
            journal = p[4];
            effects = Texts.words(p[5]);
            String[] w = Texts.words(p[3]);
            deed = w.length > 0 ? w[0] : "";
            int n = w.length;
            if (n > 1 && deed.equals("killed") | (n == 2 && w[1].matches("\\d+"))) {
                many = Integer.parseInt(w[n - 1]);
                n--;
            } else many = 1;
            StringBuilder b = new StringBuilder();
            for (int i = 1; i < n; i++) b.append(i > 1 ? " " : "").append(w[i]);
            to = b.toString();
        }

        /** The same, as things stand. */
        public String words(Facts f) {
            return otherwise != null && other.holds(f) ? otherwise : words;
        }

        /** Whether it waits for one of the great ones to be beaten: a lord, or a dragon. */
        public boolean great() {
            return deed.equals("freed") || deed.equals("felled");
        }

        /** Whether this deed is the one. "*" stands for anything, by itself or at an end. */
        public boolean is(String deed, String to) {
            if (!deed.equals(this.deed)) return false;
            if (this.to.equals("*") || this.to.isEmpty()) return true;
            return this.to.startsWith("*") ? to.endsWith(this.to.substring(1)) : to.equals(this.to);
        }
    }

    public static final class Quest {
        public final String id, name;
        public final boolean main;
        /** The first is step 1, and is at 0. */
        public final List<Step> steps = new ArrayList<Step>();

        Quest(String id, String name, boolean main) {
            this.id = id;
            this.name = name;
            this.main = main;
        }

        /** Null if there is no such step. */
        public Step step(int n) {
            return n < 1 || n > steps.size() ? null : steps.get(n - 1);
        }
    }

    private static final Map<String, Quest> BY = new LinkedHashMap<String, Quest>();

    static {
        Quest q = null;
        for (String l : Texts.read("quests")) {
            if (l.startsWith("=")) {
                String[] p = Texts.parts(l.substring(1), 3);
                BY.put(p[0], q = new Quest(p[0], p[1], p[2].equals("main")));
            } else q.steps.add(new Step(Texts.parts(l, 6)));
        }
    }

    private Quests() {
    }

    public static boolean has(String id) {
        return BY.containsKey(id);
    }

    public static Quest of(String id) {
        return BY.get(id);
    }

    public static Collection<Quest> all() {
        return BY.values();
    }
}
