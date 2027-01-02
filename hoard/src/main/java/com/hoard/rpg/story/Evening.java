package com.hoard.rpg.story;

import java.util.ArrayList;
import java.util.List;

/** What the captain's people say to each other of an evening when they think that nobody is there but themselves, from evening.txt. */
public final class Evening {
    /** So many lines between two or three of them, by a fire. */
    public static final class Scene {
        public final String name;
        public final When when;
        public final List<Heard> lines = new ArrayList<Heard>();

        Scene(String name, When when) {
            this.name = name;
            this.when = when;
        }
    }

    /** Something one of them calls out, and what makes him. */
    public static final class Bark {
        /** "*" is anybody. */
        public final String what, who;
        public final Heard says;

        Bark(String what, String who, Heard says) {
            this.what = what;
            this.who = who;
            this.says = says;
        }
    }

    private static List<Scene> scenes;
    private static List<Bark> barks;

    private Evening() {
    }

    private static synchronized void read() {
        if (scenes != null) return;
        List<Scene> l = new ArrayList<Scene>();
        List<Bark> b = new ArrayList<Bark>();
        for (String s : Texts.read("evening")) {
            String[] a = Texts.parts(s, 3);
            if (s.startsWith("=")) l.add(new Scene(a[0].substring(1).trim(), When.of(a[1])));
            else if (s.startsWith("!")) b.add(new Bark(a[0].substring(1).trim(), a[1], Heard.line(a[1], a[2])));
            else l.get(l.size() - 1).lines.add(Heard.line(a[0], a[1]));
        }
        barks = b;
        scenes = l;
    }

    public static List<Scene> scenes() {
        read();
        return scenes;
    }

    public static List<Bark> barks() {
        read();
        return barks;
    }

    /** All he could say to that: his own words if he has any, and otherwise anybody's. */
    public static List<Heard> barks(String what, String who) {
        List<Heard> own = new ArrayList<Heard>(), any = new ArrayList<Heard>();
        for (Bark b : barks()) if (b.what.equals(what)) {
            if (b.who.equals(who)) own.add(b.says);
            else if (b.who.equals("*")) any.add(b.says);
        }
        return own.isEmpty() ? any : own;
    }
}
