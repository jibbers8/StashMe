package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A scene, written down: who stands where, what the eye sees, light, silence, music, words. One thing to a line, or between semicolons, and
 * each happens when the one before it is done; what does not say {@code for} so many seconds takes none. All of the language is in
 * docs/SCENES.md. This only reads it, and knows how long it is, so that both sides of the game agree.
 */
public final class Scene {
    /** One line of it. */
    public static final class Step {
        public final String verb;
        /** What comes before the first of the little words, and after each of those. */
        public final List<String> head = new ArrayList<String>();
        public final Map<String, List<String>> with = new HashMap<String, List<String>>();
        /** What stands between quotes. */
        public final List<String> said = new ArrayList<String>();
        /** When it begins, and how long the next one waits for it. */
        public float at, lasts;

        Step(String verb) {
            this.verb = verb;
        }

        public String word(int i) {
            return i < head.size() ? head.get(i) : "";
        }

        public boolean has(String k) {
            return with.containsKey(k);
        }

        public float number(String k, float or) {
            return has(k) && !with.get(k).isEmpty() ? Float.parseFloat(with.get(k).get(0)) : or;
        }

        public String after(String k, String or) {
            return has(k) && !with.get(k).isEmpty() ? with.get(k).get(0) : or;
        }

        public Where where(String k) {
            return has(k) ? new Where(with.get(k)) : null;
        }
    }

    /** A place: somebody, or nobody for the mark the scene counts from, and so many blocks before them, to their right and up. */
    public static final class Where {
        /** "here", "me", or a name. */
        public final String who;
        public final double ahead, right, up;
        /** Whether a height was said, and whether it goes by their eyes. */
        public final boolean high, eyes;
        public final boolean moved;

        public Where(List<String> l) {
            int i = 0;
            String who = "here";
            if (!l.isEmpty() && !number(l.get(0))) who = l.get(i++);
            this.who = who;
            double[] n = new double[3];
            int k = 0;
            boolean eyes = false;
            for (; i < l.size() && k < 3; i++) {
                String w = l.get(i);
                if (!number(w)) throw new IllegalArgumentException("no number: " + w);
                if (w.startsWith("~")) {
                    eyes = true;
                    w = w.length() == 1 ? "0" : w.substring(1);
                }
                n[k++] = Double.parseDouble(w);
            }
            if (i < l.size()) throw new IllegalArgumentException("too much in a place: " + l);
            ahead = n[0];
            right = n[1];
            up = n[2];
            high = k > 2;
            moved = k > 0;
            this.eyes = eyes;
        }

        private static boolean number(String s) {
            return s.matches("~|~?-?(\\d+(\\.\\d*)?|\\.\\d+)");
        }
    }

    /** What there is, and how many words each needs at the least. */
    private static final Map<String, Integer> VERBS = new HashMap<String, Integer>();
    private static final Set<String> LITTLE = new HashSet<String>(Arrays.asList("at", "as", "to", "->", "facing", "fov", "vol", "pitch", "for", "within", "much", "reach", "colour"));
    public static final List<String> SHOTS = Arrays.asList("face", "full", "low", "over", "two", "wide");

    static {
        Object[] v = {"at", 0, "shot", 2, "cam", 0, "go", 0, "own", 0, "cast", 1, "gone", 1, "hide", 1, "walk", 1, "turn", 1, "look", 1, "act", 2, "mood", 2, "body", 3, "dark", 1, "flames", 1, "lamp", 0, "unlit", 1,
                "silence", 1, "music", 1, "sound", 1, "say", 1, "title", 0, "word", 0, "shake", 1, "wait", 1, "leave", 0, "grey", 1, "now", 0};
        for (int i = 0; i < v.length; i += 2) VERBS.put((String) v[i], (Integer) v[i + 1]);
    }

    /** What it takes to give us back our own eyes. */
    public static final float BACK = .9f;
    private static final Map<String, Scene> BY = new HashMap<String, Scene>();

    public final String name;
    public final List<Step> steps = new ArrayList<Step>();
    /** All of it, in seconds, with the way back. */
    public final float long_;

    private Scene(String name, List<String> lines) {
        this.name = name;
        float t = 0;
        for (String l : lines) {
            Step s = read(l);
            if (s == null) continue;
            s.at = t;
            t += s.lasts;
            steps.add(s);
        }
        long_ = t + BACK;
    }

    /** The one of this name in words/scenes, or if it has more than one word, these very words. */
    public static synchronized Scene of(String s) {
        Scene c = BY.get(s);
        if (c == null) {
            boolean named = s.matches("[a-z0-9]+(\\.[a-z0-9]+)+( [a-z0-9.]+)?|[a-z0-9]+");
            String[] w = s.split(" ");
            // "after.guest fenn.aunt": the same scene for several people, who are "somebody" in it.
            BY.put(s, c = new Scene(named ? s : "", cut(!named ? s : w.length < 2 ? String.join("\n", Texts.read("scenes/" + s)) : String.join("\n", Texts.read("scenes/" + w[0])).replace("somebody", w[1]))));
        }
        return c;
    }

    /** At the ends of lines and at semicolons, but not inside quotes. */
    private static List<String> cut(String s) {
        List<String> l = new ArrayList<String>();
        StringBuilder b = new StringBuilder();
        boolean in = false;
        for (char c : s.toCharArray()) {
            if (c == '"') in = !in;
            if (c == '\n' || c == ';' && !in) {
                l.add(b.toString());
                b.setLength(0);
            } else b.append(c);
        }
        l.add(b.toString());
        return l;
    }

    private static Step read(String line) {
        List<String> words = new ArrayList<String>(), said = new ArrayList<String>();
        String[] q = line.split("\"", -1);
        if (q.length % 2 == 0) throw wrong(line, "a quote is left open");
        for (int i = 0; i < q.length; i++) {
            if (i % 2 == 1) said.add(q[i]);
            else words.addAll(Arrays.asList(Texts.words(q[i])));
        }
        if (words.isEmpty()) return null;
        Step s = new Step(words.get(0));
        s.said.addAll(said);
        if (!VERBS.containsKey(s.verb)) throw wrong(line, "there is no " + s.verb);
        List<String> into = s.head;
        for (String w : words.subList(1, words.size())) {
            if (LITTLE.contains(w)) s.with.put(w.equals("->") ? "to" : w, into = new ArrayList<String>());
            else into.add(w);
        }
        if (s.head.size() < VERBS.get(s.verb)) throw wrong(line, "something is missing");
        try {
            // Whatever is wrong with it is to be found now, and not when somebody stands before a lord.
            if (s.verb.equals("cam") || s.verb.equals("go")) new Where(s.head);
            for (String k : new String[]{"at", "to", "facing"}) if (s.has(k)) s.where(k);
            for (String k : new String[]{"fov", "vol", "pitch", "for", "within", "much", "reach"}) if (s.has(k)) Float.parseFloat(s.with.get(k).get(0));
            if (s.has("colour")) Integer.parseInt(s.after("colour", ""), 16);
            if (Arrays.asList("dark", "flames", "silence", "shake", "wait", "grey").contains(s.verb)) Float.parseFloat(s.word(0));
        } catch (RuntimeException e) {
            throw wrong(line, String.valueOf(e.getMessage()));
        }
        if (s.verb.equals("shot") && !SHOTS.contains(s.word(0))) throw wrong(line, "there is no such shot");
        if (s.verb.equals("shot") && (s.word(0).equals("over") || s.word(0).equals("two")) && s.head.size() < 3) throw wrong(line, "that needs two");
        if (s.verb.equals("cam") && !s.has("to")) throw wrong(line, "where does it look");
        if (s.verb.equals("say") && said.isEmpty()) throw wrong(line, "nothing is said");
        s.lasts = s.number("for", s.verb.equals("wait") ? Float.parseFloat(s.word(0)) : s.verb.equals("say") ? reading(said.get(0)) : s.verb.equals("title") || s.verb.equals("word") ? 4.5f : 0);
        return s;
    }

    /** How long a line stands: as long as it takes to be said, and a breath. */
    public static float reading(String s) {
        return 1.1f + s.length() * .058f;
    }

    private static RuntimeException wrong(String line, String what) {
        return new IllegalArgumentException("In a scene, \"" + line.trim() + "\": " + what);
    }
}
