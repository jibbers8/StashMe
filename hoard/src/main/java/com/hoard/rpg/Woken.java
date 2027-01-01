package com.hoard.rpg;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/**
 * Who has turned into a real foe out of a scene by the way. Friends who walk together each see the scene for themselves, and each of them may
 * say that the ogre has woken up; but there is only the one ogre.
 */
public final class Woken {
    /** So many seconds later it is another one, and so far off as well. */
    private static final double LASTS = 90, NEAR = 16;

    private static final class One {
        final String kind;
        final double x, z, until;
        /** Whoever has said so by now. */
        final Set<String> said = new HashSet<String>();

        One(String kind, double x, double z, double until) {
            this.kind = kind;
            this.x = x;
            this.z = z;
            this.until = until;
        }
    }

    private final List<One> all = new LinkedList<One>();

    /** Whether a friend's word has already woken the one he means. Each of them answers for one, so three wolves are still three. */
    public boolean already(String who, String kind, double x, double z, double now) {
        One best = null;
        double near = NEAR;
        for (Iterator<One> i = all.iterator(); i.hasNext(); ) {
            One o = i.next();
            if (o.until < now) {
                i.remove();
                continue;
            }
            double d = Math.hypot(o.x - x, o.z - z);
            if (d >= near || !o.kind.equals(kind) || o.said.contains(who)) continue;
            near = d;
            best = o;
        }
        if (best != null) best.said.add(who);
        return best != null;
    }

    public void forget() {
        all.clear();
    }

    public void woke(String who, String kind, double x, double z, double now) {
        One o = new One(kind, x, z, now + LASTS);
        o.said.add(who);
        all.add(o);
    }
}
