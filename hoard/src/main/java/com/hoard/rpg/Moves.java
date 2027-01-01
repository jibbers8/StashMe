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
    private static final Map<String, List<Move>> OWN = new LinkedHashMap<String, List<Move>>();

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
            move(n + ".plunge", f, true, .02, 9, 9.3, 9.6, 28 * w, 36 * w, 7, 3.4 + .4 * w, .7, .13, 0).falls = true;
        }
        // The ends of those who are broken. Two for every family, taking turns; what they cost is settled apart from all this.
        for (Family f : Family.values()) for (int i = 1; i <= 2; i++) move(f.name().toLowerCase(java.util.Locale.ROOT) + ".reckon." + i, f, true, .60, .74, .95, 1.15, 0, 0, 0, 4, .5, .14, 0);
        move("shoulder", Family.SWORD, false, 0, .25, .25, .25, 4, 30, 16, 1.6, .7, .05, 0);
        own();
    }

    private Moves() {
    }

    /**
     * What each weapon does that no other does. Nobody should need to read a name to know which of them he is holding: they differ in how
     * long a blow takes, how far it goes, how many there are, how hard each lands, and what it does with our feet.
     */
    private static void own() {
        Family s = Family.SWORD, g = Family.GREAT, k = Family.KNIVES, b = Family.BOW, w = Family.STAFF;
        //                                             strike spent open  end  harm poise shove reach thick stop step
        // Two beats, over and over, for as long as they land.
        own("candlewright", s, "sword.1", false, .07, .15, .23, .54, 6, 6, 2.5, 3.0, .32, .028, .12);
        own("candlewright", s, "sword.2", false, .07, .15, .23, .54, 6, 6, 2.5, 3.0, .32, .028, .12);
        heavy("candlewright", s, "sword.heavy", .07, .22, .50, .92, 20, 26, 8, 4.2, .50, .10, .4);
        // Push, and then bring it down on them.
        own("gatekeeper", s, "sword.heavy", false, .26, .42, .62, 1.05, 12, 34, 18, 2.7, .95, .10, 1.1);
        own("gatekeeper", s, "sword.3", true, .44, .58, 1.00, 1.50, 38, 54, 9, 3.0, .90, .16, .4);
        heavy("gatekeeper", s, "sword.heavy", .04, .46, .80, 1.20, 26, 60, 20, 2.3, 1.05, .12, 5.5);
        // Only ever the point.
        own("heron", s, "sword.thrust", false, .07, .13, .25, .50, 9, 6, 1.5, 5.6, .13, .035, .5);
        own("heron", s, "sword.thrust", false, .07, .13, .25, .50, 9, 6, 1.5, 5.6, .13, .035, .5);
        own("heron", s, "sword.thrust", false, .09, .16, .34, .62, 12, 10, 2, 6.2, .13, .05, .8);
        heavy("heron", s, "sword.thrust", .07, .22, .50, .84, 32, 34, 5, 7.6, .26, .12, 2.6);
        // It goes, and it comes back.
        own("fetch", s, "sword.throw", false, .10, .14, .34, .62, 11, 16, 6, 18, .45, .06, 0).takes = .72f;
        heavy("fetch", s, "sword.throw", .06, .10, .34, .62, 9, 14, 3, 14, .60, .05, 0);
        extra("fetch.jab.1", "fetch", s, "sword.1", .05, .12, .24, .48, 4, 5, 2, 2.5, .30, .03, .3);
        extra("fetch.jab.2", "fetch", s, "sword.2", .05, .12, .24, .48, 4, 5, 2, 2.5, .30, .03, .3);

        // Straight down, and again, harder.
        own("woodsplitter", g, "great.3", false, .28, .38, .70, 1.14, 30, 36, 4, 4.0, .34, .12, .6);
        own("woodsplitter", g, "great.3", true, .36, .48, .94, 1.40, 46, 58, 6, 4.2, .36, .16, .9);
        // Round, and round, each quicker than the one before: at its slowest they take nearly twice as long as this, at its quickest little more than half.
        for (int i = 0; i < 6; i++) own("miller", g, i % 2 == 0 ? "great.1" : "great.2", i == 5, .20, .38, .50, 1.05, 18, 20, 8, 5.4, .50, i == 5 ? .07 : .035, 1.0);
        // One.
        own("patience", g, "great.3", true, .92, 1.06, 1.56, 2.10, 90, 130, 16, 4.8, .60, .19, 1.4);
        heavy("patience", g, "great.heavy", .09, .22, .90, 1.45, 140, 130, 16, 4.8, .60, .19, 1.0);
        // Low and long, and we slide along behind it.
        own("floe", g, "great.1", false, .15, .31, .42, .90, 15, 14, 5, 3.8, .44, .05, 3.0);
        own("floe", g, "great.2", false, .15, .31, .42, .90, 15, 14, 5, 3.8, .44, .05, 3.0);
        own("floe", g, "great.1", true, .20, .40, .60, 1.10, 24, 26, 9, 4.0, .48, .09, 3.8);
        // Up it goes with us on the end of it, and down we come.
        own("longdrop", g, "great.launch", false, .24, .36, .46, 1.00, 16, 26, 3, 3.6, .55, .09, .3);
        Move down = own("longdrop", g, "great.plunge", true, .02, 9, 9.36, 9.80, 42, 70, 9, 4.0, .70, .15, 0);
        down.falls = true;
        down.takes = .80f;

        // As quick as fingers.
        for (int i = 1; i <= 4; i++) own("cutpurses", k, "knives." + i, false, .035, .09, .125, .34, 5, 5, 1, 2.3, .30, .022, .15);
        own("cutpurses", k, "knives.5", true, .07, .15, .25, .52, 9, 10, 4, 2.5, .36, .05, .7);
        // Out of the hand. They know the way back.
        own("wasps", k, "knives.1", false, .05, .07, .16, .42, 9, 5, 1.5, 9, .28, .025, 0).takes = .40f;
        own("wasps", k, "knives.2", false, .05, .07, .16, .42, 9, 5, 1.5, 9, .28, .025, 0).takes = .40f;
        // The longest, and the slowest, and it counts.
        own("briar", k, "knives.1", false, .16, .26, .46, .80, 9, 8, 2, 5.2, .34, .035, 0);
        own("briar", k, "knives.2", false, .16, .26, .46, .80, 9, 8, 2, 5.2, .34, .035, 0);
        own("briar", k, "knives.5", true, .20, .31, .62, 1.02, 15, 18, 1, 5.8, .44, .07, 0);
        heavy("briar", k, "knives.5", .08, .20, .54, .92, 18, 26, 0, 6.0, .50, .09, 0);
        // One, two, and both.
        own("flintsteel", k, "knives.1", false, .06, .13, .22, .50, 6, 5, 1.5, 2.8, .32, .03, .35);
        own("flintsteel", k, "knives.2", false, .06, .13, .22, .50, 6, 5, 1.5, 2.8, .32, .03, .35);
        own("flintsteel", k, "knives.5", true, .07, .16, .34, .64, 11, 14, 4, 3.0, .42, .07, .6);

        own("poacher", b, "bow.perfect", true, .02, .06, .20, .52, 26, 30, 7, 90, .20, .07, 0).takes = 1.05f;
        // Everything in front, near, and we go the other way. Each of the five is this much.
        own("threestring", b, "bow.perfect", false, .02, .06, .34, .60, 6.8, 12, 3, 9, .22, .03, -1.3).takes = .52f;
        // As fast as it will go.
        own("kitestring", b, "bow.loose", false, .01, .03, .09, .34, 2.8, 2, .4, 36, .20, 0, 0).takes = .10f;
        // Once.
        own("longwait", b, "bow.perfect", true, .02, .08, .80, 1.30, 102, 100, 14, 140, .32, .16, -.9).takes = 2.4f;

        for (int i = 1; i <= 3; i++) {
            Move m = BY.get("staff." + i);
            Move o = own("crook", w, m.id, m.heavy, m.strike, m.spent, m.open, m.end, m.harm, m.poise, m.shove, m.reach, m.thick, m.stop, m.step);
            o.takes = m.takes;
        }
        extra("crook.hook", "crook", w, "staff.3", .10, .14, .50, .84, 5, 12, 1, 15, .55, .05, 0);
        // One more candle, and one more; and then all of them.
        for (int i = 0; i < 7; i++) own("chandelier", w, i % 2 == 0 ? "staff.1" : "staff.2", false, .04, .06, .17, .44, 8, 6, 2, 30, .32, .02, 0).takes = .24f;
        own("dowser", w, "staff.beam", false, .10, .12, .12, .40, 2.6, 1.8, .6, 17, .35, 0, 0).takes = .10f;
        // In, and out.
        own("snuffer", w, "staff.shove", true, .16, .42, .86, 1.24, 38, 64, 11, 5.0, 1.2, .10, 0);
    }

    private static Move of(Move m, String weapon, String like) {
        m.weapon = weapon;
        m.like = like;
        return m;
    }

    private static Move own(String weapon, Family f, String like, boolean heavy, double strike, double spent, double open, double end, double harm, double poise, double shove, double reach, double thick, double stop, double step) {
        List<Move> l = OWN.get(weapon);
        if (l == null) OWN.put(weapon, l = new ArrayList<Move>());
        Move m = of(move(weapon + "." + (l.size() + 1), f, heavy, strike, spent, open, end, harm, poise, shove, reach, thick, stop, step), weapon, like);
        l.add(m);
        return m;
    }

    private static void heavy(String weapon, Family f, String like, double strike, double spent, double open, double end, double harm, double poise, double shove, double reach, double thick, double stop, double step) {
        of(move(weapon + ".heavy", f, true, strike, spent, open, end, harm, poise, shove, reach, thick, stop, step), weapon, like);
    }

    private static void extra(String id, String weapon, Family f, String like, double strike, double spent, double open, double end, double harm, double poise, double shove, double reach, double thick, double stop, double step) {
        of(move(id, f, false, strike, spent, open, end, harm, poise, shove, reach, thick, stop, step), weapon, like);
    }

    /** What plain clicking does with this weapon, in order. */
    public static List<Move> chain(Weapon w) {
        return chain(w.id, w.family);
    }

    static List<Move> chain(String weapon, Family f) {
        List<Move> l = OWN.get(weapon);
        return l == null ? CHAINS.get(f) : l;
    }

    /** What it does when it has been drawn back. */
    public static Move heavy(Weapon w) {
        Move m = BY.get(w.id + ".heavy");
        return m != null ? m : BY.get(w.family.name().toLowerCase(java.util.Locale.ROOT) + ".heavy");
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
