package com.hoard.rpg;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What every family can do. Both the hands and the harm go by these, so that what is seen is what happens. */
public final class Moves {
    private static final Map<String, Move> BY = new LinkedHashMap<String, Move>();
    private static final Map<Family, List<Move>> CHAINS = new EnumMap<Family, List<Move>>(Family.class);

    static {
        for (Family f : Family.values()) CHAINS.put(f, new ArrayList<Move>());
        //                                 strike spent  open   end   harm poise shove reach thick stop  step
        chain("sword.1", Family.SWORD, false, .10, .20, .33, .60, 10, 10, 4.5, 3.4, .30, .055, .35);
        chain("sword.2", Family.SWORD, false, .09, .19, .32, .60, 10, 10, 4.5, 3.4, .30, .055, .35);
        chain("sword.3", Family.SWORD, true, .17, .28, .52, .84, 17, 20, 8, 3.7, .34, .10, 1.1);
        move("sword.heavy", Family.SWORD, true, .06, .19, .46, .84, 24, 34, 11, 3.8, .36, .12, .9);
        move("sword.thrust", Family.SWORD, true, .07, .22, .46, .80, 26, 34, 5, 6.4, .30, .11, 1.4);
        move("sword.riposte", Family.SWORD, true, .06, .18, .36, .70, 30, 30, 7, 4.2, .40, .12, 1.4);
        move("sword.throw", Family.SWORD, true, .10, .14, .34, .60, 16, 26, 6, 18, .45, .07, 0);

        chain("great.1", Family.GREAT, false, .26, .42, .66, 1.12, 20, 26, 10, 4.2, .42, .09, .5);
        chain("great.2", Family.GREAT, false, .22, .38, .62, 1.10, 20, 26, 10, 4.2, .42, .09, .5);
        chain("great.3", Family.GREAT, true, .32, .46, .86, 1.30, 32, 44, 13, 4.4, .48, .13, 1.2);
        move("great.heavy", Family.GREAT, true, .09, .21, .74, 1.24, 44, 60, 14, 4.6, .55, .15, .9);
        move("great.whirl", Family.GREAT, false, .02, .44, .46, .90, 15, 18, 10, 4.3, .45, .035, 0);

        chain("knives.1", Family.KNIVES, false, .05, .12, .17, .40, 5, 4, 1.5, 2.8, .30, .03, .25);
        chain("knives.2", Family.KNIVES, false, .05, .12, .17, .40, 5, 4, 1.5, 2.8, .30, .03, .25);
        chain("knives.3", Family.KNIVES, false, .05, .12, .18, .40, 5, 4, 1.5, 2.8, .30, .03, .25);
        chain("knives.4", Family.KNIVES, false, .05, .12, .18, .40, 5, 4, 1.5, 2.8, .30, .03, .25);
        chain("knives.5", Family.KNIVES, true, .10, .20, .34, .62, 11, 12, 5, 3.0, .36, .06, .8);
        move("knives.heavy", Family.KNIVES, true, .05, .17, .34, .66, 16, 18, 4, 3.4, .40, .08, 1.6);
        move("knives.open", Family.KNIVES, true, .05, .14, .30, .62, 30, 24, 3, 3.2, .45, .12, .6);

        chain("staff.1", Family.STAFF, false, .11, .14, .30, .62, 7, 6, 2, 40, .30, .02, 0);
        chain("staff.2", Family.STAFF, false, .11, .14, .30, .62, 7, 6, 2, 40, .30, .02, 0);
        chain("staff.3", Family.STAFF, true, .16, .20, .46, .80, 14, 14, 5, 40, .45, .05, 0);
        move("staff.beam", Family.STAFF, false, .10, .12, .12, .40, 2.4, 1.8, .6, 22, .35, 0, 0);
        move("staff.shove", Family.STAFF, true, .07, .17, .36, .66, 6, 22, 16, 3.2, .60, .06, 0);

        chain("bow.loose", Family.BOW, false, .02, .06, .20, .52, 9, 8, 3, 90, .16, .02, 0);
        move("bow.perfect", Family.BOW, true, .02, .06, .20, .52, 26, 30, 7, 90, .20, .07, 0);
        move("bow.stave", Family.BOW, false, .08, .17, .36, .64, 7, 14, 13, 2.9, .45, .05, .3);

        // What the board teaches. These are done with whatever is in the hand.
        for (Family f : new Family[]{Family.SWORD, Family.GREAT, Family.KNIVES}) {
            float w = f == Family.GREAT ? 1.7f : f == Family.KNIVES ? .7f : 1;
            String n = f.name().toLowerCase(java.util.Locale.ROOT);
            move(n + ".dashcut", f, false, .03, .22, .34, .60, 14 * w, 14 * w, 4, 3.4 + .4 * w, .5, .06, 0);
            move(n + ".launch", f, true, .06, .17, .34, .66, 12 * w, 18 * w, 3, 3.5 + .4 * w, .5, .08, .3);
            move(n + ".plunge", f, true, .02, 9, 9.3, 9.6, 28 * w, 36 * w, 7, 3.4 + .4 * w, .7, .13, 0);
        }
        // The ends of those who are broken. Two for every family, taking turns; what they cost is settled apart from all this.
        for (Family f : Family.values()) for (int i = 1; i <= 2; i++) move(f.name().toLowerCase(java.util.Locale.ROOT) + ".reckon." + i, f, true, .60, .74, .95, 1.15, 0, 0, 0, 4, .5, .14, 0);
        move("shoulder", Family.SWORD, false, 0, .25, .25, .25, 4, 30, 16, 1.6, .7, .05, 0);
    }

    private Moves() {
    }

    private static Move move(String id, Family f, boolean heavy, double strike, double spent, double open, double end, double harm, double poise, double shove, double reach, double thick, double stop, double step) {
        Move m = new Move(id, f, heavy, strike, spent, open, end, harm, poise, shove, reach, thick, stop, step);
        if (BY.put(id, m) != null) throw new IllegalStateException(id + " twice");
        return m;
    }

    private static void chain(String id, Family f, boolean heavy, double strike, double spent, double open, double end, double harm, double poise, double shove, double reach, double thick, double stop, double step) {
        CHAINS.get(f).add(move(id, f, heavy, strike, spent, open, end, harm, poise, shove, reach, thick, stop, step));
    }

    /** The light blows, in order, round and round. */
    public static List<Move> chain(Family f) {
        return CHAINS.get(f);
    }

    /** Null if nobody can do that. */
    public static Move of(String id) {
        return BY.get(id);
    }

    public static Iterable<Move> all() {
        return BY.values();
    }
}
