package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everybody one can talk to, and what they say, from people.txt. */
public final class People {
    /** One thing after another: a line, a choice, or something that happens. */
    public static final class Node {
        /** A line, with how it is said taken out of it. */
        public String line;
        /** Who says it, if it is not the one we are talking to. */
        public String by;
        /** At which letter of the line which way of saying it begins: "glad", "nod". */
        public final List<Integer> at = new ArrayList<Integer>();
        public final List<String> how = new ArrayList<String>();
        /** Or answers to choose from. */
        public List<Answer> answers;
        /** Or something that happens. */
        public String[] effects;
    }

    public static final class Answer {
        public String words;
        public When when;
        public String[] effects;
        public final List<Node> back = new ArrayList<Node>();
    }

    /** What somebody says when things stand a certain way. */
    public static final class Say {
        public When when;
        /** Its own name, for remembering that it has been said. */
        public String id;
        public final List<Node> nodes = new ArrayList<Node>();
    }

    /** Lines said one at a time, when there is nothing else, and what happens after any of them. */
    public static final class Small {
        public When when;
        public final List<Node> lines = new ArrayList<Node>();
        public String[] after = {};
    }

    public static final class Stand {
        public final Spot spot;
        public final When when;
        /** What they are at while they are there, if it is not what they are always at: "sit"; and what they look at, counted from the same mark: "table 0 3.5". */
        public final String does, with;

        Stand(Spot spot, When when, String does) {
            this.spot = spot;
            this.when = when;
            int gap = does.indexOf(' ');
            this.does = gap < 0 ? does : does.substring(0, gap);
            with = gap < 0 ? "" : does.substring(gap + 1).trim();
        }
    }

    public static final class Person {
        public final String id, name, called;
        public final List<Stand> stands = new ArrayList<Stand>();
        public final List<Say> says = new ArrayList<Say>();
        public final List<Small> small = new ArrayList<Small>();
        /** What they are at all evening: stand, stroll, work, sit, sleep, eat, dance or talk; and with whom. */
        public String does = "stand", with = "";

        Person(String id, String name, String called) {
            this.id = id;
            this.name = name;
            this.called = called;
        }

        /** Somebody who has a life of their own and no time for us. */
        public boolean busy() {
            return name.isEmpty();
        }

        /** Where they are, or null if they are nowhere. */
        public Spot where(Facts f) {
            Stand s = stand(f);
            return s == null ? null : s.spot;
        }

        public Stand stand(Facts f) {
            for (Stand s : stands) if (s.when.holds(f)) return s;
            return null;
        }

        /** Something that has to be said, or null. */
        public Say news(Facts f) {
            for (Say s : says) if (s.when.holds(f) && !(s.when.once && f.flag("said." + s.id))) return s;
            return null;
        }

        /** The small talk that will do at the moment, the newest first. */
        public List<Small> small(Facts f) {
            List<Small> l = new ArrayList<Small>();
            for (Small s : small) if (s.when.holds(f)) l.add(s);
            // On the first morning nobody says what they have been saying all evening.
            if (f.flag("dawn") && l.size() > 1 && l.get(0).when.words.equals("dawn")) return l.subList(0, 1);
            return l;
        }
    }

    private static final Map<String, Person> BY = new LinkedHashMap<String, Person>();
    public static final String[] HOWS = {"nod", "shrug", "point", "laugh", "sigh", "wave", "work", "glad", "sorry", "cross", "still"};

    static {
        Person p = null;
        List<Node> into = null;
        Small small = null;
        Answer answer = null;
        for (String l : Texts.read("people")) {
            char c = l.charAt(0);
            String rest = l.length() > 1 ? l.substring(1).trim() : "";
            if (c != ' ' && c != '>') answer = null;
            if (c == '#') {
                String[] a = Texts.parts(rest, 3);
                BY.put(a[0], p = new Person(a[0], a[1], a[2]));
                into = null;
            } else if (c == '@') {
                String[] a = Texts.parts(rest, 3);
                p.stands.add(new Stand(Spot.of(a[0]), When.of(a[1]), a[2]));
            } else if (c == '*') {
                int gap = rest.indexOf(' ');
                p.does = gap < 0 ? rest : rest.substring(0, gap);
                p.with = gap < 0 ? "" : rest.substring(gap + 1).trim();
            } else if (c == '?') {
                Say s = new Say();
                s.when = When.of(rest);
                s.id = p.id + "." + rest.replace(' ', '_');
                p.says.add(s);
                into = s.nodes;
                small = null;
            } else if (c == '~') {
                small = new Small();
                small.when = When.of(rest);
                p.small.add(small);
                into = small.lines;
            } else if (c == '!') {
                if (small != null) small.after = Texts.words(rest);
                else {
                    Node n = new Node();
                    n.effects = Texts.words(rest);
                    into.add(n);
                }
            } else if (c == '>') {
                String[] a = Texts.parts(rest, 3);
                Node last = into.isEmpty() ? null : into.get(into.size() - 1);
                if (last == null || last.answers == null) {
                    into.add(last = new Node());
                    last.answers = new ArrayList<Answer>();
                }
                answer = new Answer();
                answer.words = a[0];
                answer.when = When.of(a[1]);
                answer.effects = Texts.words(a[2]);
                last.answers.add(answer);
            } else if (c == ' ') answer.back.add(line(l.trim()));
            else into.add(line(l));
        }
    }

    private static Node line(String l) {
        Node n = new Node();
        if (l.startsWith("[")) {
            n.by = l.substring(1, l.indexOf(']'));
            l = l.substring(l.indexOf(']') + 1).trim();
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.length(); i++) {
            if (l.charAt(i) == '(') {
                int end = l.indexOf(')', i);
                String w = end < 0 ? "" : l.substring(i + 1, end);
                boolean is = false;
                for (String h : HOWS) is |= h.equals(w);
                if (is) {
                    n.at.add(b.length());
                    n.how.add(w);
                    i = end;
                    while (i + 1 < l.length() && l.charAt(i + 1) == ' ') i++;
                    continue;
                }
            }
            b.append(l.charAt(i));
        }
        n.line = b.toString();
        return n;
    }

    private People() {
    }

    public static Person of(String id) {
        return BY.get(id);
    }

    public static Collection<Person> all() {
        return BY.values();
    }
}
