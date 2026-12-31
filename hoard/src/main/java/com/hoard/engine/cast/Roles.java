package com.hoard.engine.cast;

import java.util.HashMap;
import java.util.Map;

/** What a {@link Roster} gives, but never nothing: anybody who has no body of his own is played by a {@link StandIn}. */
public final class Roles {
    private static final Map<String, Role> PLAIN = new HashMap<String, Role>();
    private static final Map<String, Act> ACTS = new HashMap<String, Act>();

    private Roles() {
    }

    /** Whether somebody has made a body for this kind yet. */
    public static boolean has(String kind) {
        return Roster.role(kind) != null;
    }

    public static synchronized Role of(String kind) {
        Role r = Roster.role(kind);
        if (r == null && (r = PLAIN.get(kind)) == null) PLAIN.put(kind, r = new StandIn(kind));
        return r;
    }

    /** One of the things a kind can do. If its role has not learned it, something plain with the usual timing. */
    public static synchronized Act act(String kind, String name, float lunge) {
        String key = kind + "/" + name;
        Act a = ACTS.get(key);
        if (a == null) {
            a = Roster.act(of(kind), name);
            if (a == null) {
                a = new Act(name, .6, .75, 1.3, 2.4, 100);
                if (lunge > 3) a.leaping(.3, .62, lunge, .8);
                else if (lunge > 0) a.going(.45, .75, lunge);
            }
            ACTS.put(key, a);
        }
        return a;
    }

    public static Act act(String kind, String name) {
        return act(kind, name, 0);
    }
}
