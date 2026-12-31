package com.hoard.game.client.arms;

import com.hoard.rpg.Family;

import java.util.HashMap;
import java.util.Map;

/**
 * How every move looks from behind the eyes. The times are those of {@link com.hoard.rpg.Moves}: a blade must cross the middle of the view
 * between strike and spent, because that is when it hurts.
 */
public final class Swings {
    /**
     * The right hand, the left hand (null: it stays where it was), and what the view does: turned, dipped and leant by so many degrees at the
     * height of it. lead: 1 if it is the right hand that strikes, -1 the left, 0 both.
     */
    public static final class Swing {
        public final Track right, left;
        public final float yaw, pitch, roll;
        public int lead = 1;

        Swing(Track right, Track left, double yaw, double pitch, double roll) {
            this.right = right;
            this.left = left;
            this.yaw = (float) yaw;
            this.pitch = (float) pitch;
            this.roll = (float) roll;
        }

        Swing lead(int hand) {
            lead = hand;
            return this;
        }
    }

    private static final Map<String, Swing> BY = new HashMap<String, Swing>();

    private Swings() {
    }

    /** Null if a move has no picture of its own. */
    public static Swing of(String id) {
        return BY.get(id);
    }

    private static Swing add(String id, double yaw, double pitch, double roll, double[][] right, double[][] left) {
        Swing s = new Swing(new Track(right), left == null ? null : new Track(left), yaw, pitch, roll);
        BY.put(id, s);
        return s;
    }

    private static double[] k(double... v) {
        return v;
    }

    private static double[] at(double t, Hand h) {
        return new double[]{t, h.x, h.y, h.z, h.az, h.el, h.roll, h.open};
    }

    /** The same as the other hand would do it. */
    private static double[][] mirror(double[][] r) {
        double[][] l = new double[r.length][];
        for (int i = 0; i < r.length; i++) {
            l[i] = r[i].clone();
            l[i][1] = -l[i][1];
            l[i][4] = -l[i][4];
            if (l[i].length > 6) l[i][6] = -l[i][6];
        }
        return l;
    }

    /** At ease. */
    public static Hand rest(Family f, boolean right) {
        switch (f) {
            case GREAT:
                return right ? new Hand(.36, -.44, -.78, -16, 58, 66) : new Hand(-.2, -.6, -.7, -16, 58, 66);
            case KNIVES:
                return right ? new Hand(.38, -.39, -.78, -30, 46, 58) : new Hand(-.38, -.41, -.78, 30, 46, -58);
            case STAFF:
                return right ? new Hand(.43, -.42, -.78, -12, 68, 0) : new Hand(-.47, -.54, -.74, 14, 62, 20).open(1);
            case BOW:
                return right ? new Hand(.40, -.52, -.62, -30, 20, 0) : new Hand(-.20, -.30, -.86, 90, 64, -90);
            default:
                return right ? new Hand(.47, -.41, -.80, -18, 60, 62) : new Hand(-.74, -.66, -.74, -34, 70, 0);
        }
    }

    public static Hand guard(Family f, boolean right) {
        switch (f) {
            case GREAT:
                // Laid across, one hand at each end of it.
                return right ? new Hand(.40, -.20, -.70, -84, 14, 90) : new Hand(.05, -.18, -.70, -84, 14, 90);
            case KNIVES:
                return right ? new Hand(.13, -.22, -.62, -48, 52, 60) : new Hand(-.13, -.24, -.66, 48, 52, -60);
            case STAFF:
                return right ? new Hand(.26, -.24, -.66, -66, 24, 0) : new Hand(-.24, -.40, -.62, -66, 24, 0);
            case BOW:
                return right ? new Hand(.36, -.36, -.58, -60, 30, 0) : new Hand(-.08, -.24, -.66, 90, 30, -90);
            default:
                return right ? new Hand(.56, -.36, -.62, 24, 52, 40) : new Hand(-.17, -.27, -.66, 8, 84, 0);
        }
    }

    /** Drawn back for the heavy one. */
    public static Hand drawn(Family f, boolean right) {
        switch (f) {
            case GREAT:
                return right ? new Hand(.44, -.02, -.62, 46, 82, 60) : new Hand(.3, -.3, -.6, 46, 82, 60);
            case KNIVES:
                return right ? new Hand(.56, -.22, -.46, -24, 14, 80) : new Hand(-.56, -.24, -.46, 24, 14, -80);
            case STAFF:
                return right ? new Hand(.24, -.36, -.70, -13, 24, 0) : new Hand(.30, -.52, -.46, -13, 24, 0);
            case BOW:
                return right ? new Hand(.2, -.3, -.5, -20, 78, 0) : new Hand(-.07, -.13, -1.02, 90, 72, -90);
            default:
                return right ? new Hand(.67, -.15, -.72, 82, 38, 20) : new Hand(-.34, -.34, -.80, -14, 80, 0);
        }
    }

    static {
        swords();
        greats();
        knives();
        staves();
    }

    private static void swords() {
        Hand r = rest(Family.SWORD, true), l = rest(Family.SWORD, false);
        double[][] away = {at(0, l), k(.12, -.64, -.60, -.66, -48, 72, 0), k(.34, -.66, -.62, -.66, -50, 72, 0), at(.60, l)};
        // Down across from the right shoulder.
        add("sword.1", -1.6, .7, 1.8, new double[][]{at(0, r), k(.06, .62, -.15, -.80, 52, 66), k(.09, .64, -.11, -.79, 58, 64), k(.12, .45, -.14, -.89, 38, 54), k(.145, .15, -.23, -.99, 8, 40),
                k(.17, -.14, -.36, -1.0, -36, 20), k(.20, -.38, -.46, -.95, -76, -2), k(.26, -.55, -.54, -.86, -100, -14), k(.36, -.54, -.56, -.82, -104, -14), at(.60, r)}, away);
        // Back again, rising.
        add("sword.2", 1.7, -.5, -1.8, new double[][]{at(0, r), k(.05, -.44, -.42, -.85, -80, -2), k(.08, -.48, -.40, -.84, -90, 2), k(.11, -.28, -.36, -.95, -58, 16), k(.14, .02, -.32, -1.0, -14, 32),
                k(.165, .28, -.27, -.95, 32, 37), k(.19, .50, -.22, -.90, 72, 34), k(.26, .67, -.18, -.82, 96, 34), k(.34, .68, -.20, -.80, 98, 34), at(.60, r)}, away);
        // Over the head and through the floor.
        double[][] down = {at(0, l), k(.16, -.44, -.44, -.70, -26, 78, 0), k(.26, -.62, -.66, -.66, -46, 70, 0), k(.50, -.62, -.66, -.66, -46, 70, 0), at(.84, l)};
        add("sword.3", -.4, 2.6, .5, new double[][]{at(0, r), k(.11, .36, .02, -.72, 20, 92, 72), k(.17, .37, .07, -.68, 22, 108, 72), k(.205, .28, .04, -.88, 14, 78, 72), k(.23, .17, -.09, -1.0, 4, 44, 72),
                k(.255, .07, -.27, -1.06, -8, 8, 74), k(.29, -.03, -.47, -1.0, -20, -34, 76), k(.33, -.08, -.56, -.94, -26, -48, 76), k(.48, -.07, -.57, -.90, -26, -46, 76), at(.84, r)}, down);
        Hand d = drawn(Family.SWORD, true), dl = drawn(Family.SWORD, false);
        double[][] wide = {at(0, dl), k(.09, -.60, -.56, -.68, -44, 74, 0), k(.44, -.68, -.64, -.64, -52, 72, 0), at(.84, l)};
        add("sword.heavy", -3.2, .8, 3.4, new double[][]{at(0, d), k(.05, .72, -.12, -.70, 92, 38), k(.085, .52, -.18, -.86, 58, 33), k(.115, .14, -.28, -1.04, 8, 28), k(.14, -.22, -.34, -1.05, -40, 16),
                k(.175, -.50, -.42, -.92, -85, 2), k(.24, -.66, -.48, -.80, -112, -8), k(.42, -.64, -.50, -.76, -114, -8), at(.84, r)}, wide);
        add("sword.thrust", .3, .9, -1.4, new double[][]{at(0, d), k(.05, .50, -.26, -.42, 4, 12, 30), k(.08, .36, -.24, -.80, -4, 8, 10), k(.11, .20, -.22, -1.18, -7, 5, 0), k(.20, .19, -.22, -1.20, -7, 5, 0), k(.30, .30, -.28, -.96, -8, 10, 0), at(.80, r)}, wide);
        add("sword.riposte", -1.2, 1.2, 2.4, new double[][]{at(0, r), k(.04, .48, -.10, -.50, -10, 26, 40), k(.08, .20, -.16, -1.0, -8, 10, 20), k(.11, .10, -.20, -1.24, -6, 5, 4), k(.17, .09, -.21, -1.24, -6, 4, 90), k(.24, .30, -.24, -.9, 24, 10, 96), k(.36, .52, -.30, -.78, 46, 22, 60), at(.70, r)},
                new double[][]{at(0, guard(Family.SWORD, false)), k(.08, -.62, -.36, -.66, -60, 70, 10), k(.34, -.66, -.52, -.66, -54, 72, 0), at(.70, l)});
        add("sword.throw", 2.2, .4, -2, new double[][]{at(0, r), k(.12, .62, -.44, -.66, 20, 56, 40), k(.34, .60, -.46, -.68, 10, 58, 50), at(.60, r)},
                new double[][]{at(0, guard(Family.SWORD, false)), k(.07, -.60, -.16, -.52, -70, 60, 60), k(.10, -.30, -.12, -.90, -20, 60, 70, 0), k(.14, .08, -.16, -1.12, 40, 40, 80, 1), k(.30, .10, -.22, -1.06, 40, 36, 80, 1), k(.60, -.56, -.50, -.70, -30, 70, 0, 1)}).lead(-1);
        add("sword.dashcut", -2.6, .3, 4, new double[][]{at(0, r), k(.03, .66, -.32, -.72, 88, 12), k(.08, .50, -.30, -.88, 60, 14), k(.12, .12, -.28, -1.04, 6, 14), k(.16, -.30, -.32, -1.0, -52, 8), k(.21, -.56, -.36, -.84, -100, 2), k(.34, -.60, -.40, -.78, -112, 0), at(.60, r)}, away);
        add("sword.launch", .4, -2.8, -1.2, new double[][]{at(0, r), k(.05, .30, -.56, -.80, 14, -34, 84), k(.08, .24, -.44, -.98, 8, 2, 84), k(.11, .16, -.18, -1.04, 2, 46, 84), k(.15, .10, .06, -.90, -4, 88, 84), k(.20, .08, .16, -.76, -6, 112, 84), k(.32, .10, .12, -.74, -6, 108, 84), at(.66, r)}, down);
        add("sword.plunge", 0, 0, 0, plunge(r, 9.6), new double[][]{at(0, l), k(.14, -.12, -.16, -.62, 10, 60, 40), k(9, -.12, -.16, -.62, 10, 60, 40), k(9.06, -.3, -.5, -.7, 0, 60, 20), at(9.6, l)});
        add("shoulder", 0, 0, 1.5, new double[][]{at(0, r), k(.07, .66, -.42, -.52, 40, 50, 60), k(.18, .66, -.42, -.52, 40, 50, 60), at(.25, r)}, new double[][]{at(0, l), k(.06, -.10, -.22, -.60, 24, 82, 0), k(.18, -.06, -.20, -.66, 24, 82, 0), at(.25, l)});
    }

    /** Point down, until there is something under it. */
    private static double[][] plunge(Hand r, double end) {
        return new double[][]{at(0, r), k(.08, .22, .10, -.62, 10, 60, 84), k(.16, .16, .10, -.72, -4, -52, 84), k(9, .16, .08, -.74, -4, -56, 84), k(9.05, .10, -.40, -.98, -6, -50, 84), k(9.3, .10, -.42, -.94, -6, -50, 84), at(end, r)};
    }

    private static void greats() {
        Hand r = rest(Family.GREAT, true), d = drawn(Family.GREAT, true);
        // The left hand always has hold of the same weapon: Hands puts it there.
        add("great.1", -3.4, .7, 3, new double[][]{at(0, r), k(.12, .58, -.22, -.66, 70, 40), k(.20, .68, -.16, -.58, 104, 32), k(.25, .64, -.18, -.66, 92, 30), k(.29, .46, -.24, -.86, 52, 26), k(.33, .12, -.31, -1.02, 2, 21),
                k(.37, -.22, -.37, -.98, -48, 13), k(.42, -.48, -.42, -.84, -94, 4), k(.52, -.62, -.46, -.68, -124, -4), k(.68, -.60, -.48, -.66, -126, -4), at(1.12, r)}, null);
        add("great.2", 3.4, .5, -3, new double[][]{at(0, r), k(.10, -.56, -.42, -.70, -104, 0), k(.17, -.62, -.40, -.62, -122, 4), k(.21, -.54, -.40, -.74, -100, 8), k(.25, -.32, -.38, -.92, -58, 15), k(.29, .04, -.33, -1.02, -6, 22),
                k(.33, .36, -.27, -.92, 46, 25), k(.38, .56, -.22, -.78, 88, 26), k(.48, .68, -.19, -.62, 118, 26), k(.64, .66, -.21, -.62, 116, 28), at(1.10, r)}, null);
        add("great.3", -.3, 4, .6, new double[][]{at(0, r), k(.14, .26, .02, -.62, 8, 96, 82), k(.24, .20, .13, -.52, 6, 128, 82), k(.31, .19, .15, -.52, 6, 134, 82), k(.345, .16, .12, -.74, 5, 98, 82), k(.375, .12, .0, -.96, 3, 56, 82),
                k(.40, .08, -.18, -1.04, 0, 18, 82), k(.43, .05, -.38, -.98, -3, -14, 82), k(.47, .03, -.50, -.90, -5, -32, 82), k(.84, .03, -.50, -.88, -5, -30, 82), at(1.30, r)}, null);
        add("great.heavy", -1, 5, 2.2, new double[][]{at(0, d), k(.05, .40, .10, -.56, 38, 118, 70), k(.085, .34, .10, -.76, 28, 92, 72), k(.115, .22, -.02, -.98, 14, 52, 76), k(.145, .10, -.24, -1.04, 0, 10, 80), k(.18, .0, -.46, -.96, -12, -24, 82),
                k(.22, -.05, -.54, -.88, -18, -38, 82), k(.72, -.04, -.54, -.86, -18, -36, 82), at(1.24, r)}, null);
        add("great.whirl", 0, 0, 0, new double[][]{k(0, .62, -.28, -.64, 100, 18, 0), k(.08, .42, -.32, -.90, 46, 16, 0), k(.14, .0, -.36, -1.04, -8, 12, 0), k(.20, -.44, -.38, -.88, -66, 8, 0), k(.26, -.62, -.38, -.60, -110, 8, 0), k(.35, .0, -.52, -.30, -190, 14, 0), k(.44, .62, -.28, -.64, -260, 18, 0)}, null);
        add("great.dashcut", -3, .3, 4.5, new double[][]{at(0, r), k(.03, .66, -.26, -.62, 100, 14), k(.07, .54, -.28, -.80, 70, 16), k(.12, .16, -.30, -1.02, 8, 14), k(.17, -.32, -.34, -.96, -58, 8), k(.22, -.58, -.38, -.74, -108, 2), k(.34, -.62, -.42, -.68, -122, 0), at(.60, r)}, null);
        add("great.launch", .4, -3.6, -1.2, new double[][]{at(0, r), k(.05, .24, -.58, -.70, 10, -36, 84), k(.08, .18, -.46, -.90, 6, -4, 84), k(.115, .12, -.18, -1.02, 2, 42, 84), k(.16, .10, .06, -.80, -2, 92, 84), k(.21, .10, .16, -.60, -4, 120, 84), k(.33, .10, .14, -.58, -4, 118, 84), at(.66, r)}, null);
        add("great.plunge", 0, 0, 0, plunge(r, 9.6), null);
    }

    private static void knives() {
        Hand r = rest(Family.KNIVES, true), l = rest(Family.KNIVES, false), d = drawn(Family.KNIVES, true), dl = drawn(Family.KNIVES, false);
        double[][] over = {at(0, r), k(.025, .54, -.12, -.70, 56, 54), k(.05, .44, -.14, -.84, 36, 44), k(.075, .16, -.22, -1.0, -6, 28), k(.10, -.12, -.31, -.98, -50, 12), k(.13, -.34, -.38, -.86, -88, 0), k(.20, -.38, -.41, -.80, -96, -4), at(.40, r)};
        double[][] under = {at(0, r), k(.025, .50, -.50, -.72, 48, -14), k(.05, .38, -.44, -.88, 30, 0), k(.075, .10, -.28, -1.02, -8, 24), k(.10, -.16, -.12, -.96, -46, 44), k(.13, -.32, -.02, -.82, -76, 56), k(.20, -.34, .0, -.76, -82, 58), at(.40, r)};
        add("knives.1", -.8, .3, .9, over, null);
        add("knives.2", .8, .3, -.9, still(r, .40), mirror(over)).lead(-1);
        add("knives.3", -.8, -.4, .9, under, null);
        add("knives.4", .8, -.4, -.9, still(r, .40), mirror(under)).lead(-1);
        double[][] cross = {at(0, r), k(.05, .60, -.06, -.60, 64, 56), k(.08, .60, -.06, -.62, 66, 54), k(.11, .40, -.14, -.88, 36, 40), k(.14, .08, -.24, -1.08, -12, 22), k(.17, -.18, -.36, -1.02, -56, 6), k(.20, -.36, -.44, -.88, -90, -6), k(.34, -.38, -.46, -.82, -94, -8), at(.62, r)};
        add("knives.5", 0, 1.3, 0, cross, mirror(cross)).lead(0);
        // Both points first, with everything behind them.
        double[][] stab = {at(0, d), k(.03, .58, -.24, -.40, -22, 12, 80), k(.06, .36, -.22, -.82, -14, 10, 60), k(.09, .15, -.20, -1.20, -6, 7, 40), k(.17, .14, -.20, -1.22, -6, 7, 40), k(.24, .36, -.24, -.98, 30, 12, 20), k(.34, .52, -.32, -.82, 54, 20, 10), at(.66, r)};
        add("knives.heavy", 0, 1.6, 0, stab, mirror(stab)).lead(0);
        add("knives.open", .6, 2.2, -1.4, new double[][]{at(0, r), k(.04, .34, .10, -.62, 0, 60, 84), k(.065, .24, .02, -.86, -4, 14, 84), k(.095, .12, -.20, -1.12, -6, -20, 84), k(.17, .11, -.23, -1.14, -6, -26, 40), k(.24, .20, -.30, -1.0, 12, -10, 0), k(.32, .52, -.30, -.80, 60, 20, 0), at(.62, r)},
                new double[][]{at(0, l), k(.10, -.52, -.36, -.62, 40, 40, -50), at(.62, l)});
        add("knives.dashcut", -2, .3, 3.4, new double[][]{at(0, r), k(.03, .66, -.24, -.70, 86, 18), k(.08, .48, -.24, -.90, 50, 18), k(.13, .08, -.24, -1.06, -6, 14), k(.18, -.32, -.30, -.96, -66, 6), k(.22, -.50, -.34, -.82, -98, 0), at(.60, r)},
                new double[][]{at(0, l), k(.05, -.56, -.40, -.62, -10, 40, -40), k(.12, -.60, -.30, -.62, 50, 30, -20), k(.18, -.20, -.26, -1.0, -10, 14, 0), k(.24, .16, -.32, -.94, -60, 4, 0), at(.60, l)}).lead(0);
        add("knives.launch", 0, -2.6, 0, new double[][]{at(0, r), k(.05, .34, -.56, -.78, 0, -30, 84), k(.08, .26, -.42, -.98, -4, 6, 84), k(.115, .18, -.14, -1.04, -8, 48, 84), k(.16, .16, .06, -.84, -12, 86, 84), k(.32, .20, .06, -.80, -12, 84, 84), at(.66, r)},
                mirror(new double[][]{at(0, r), k(.05, .34, -.56, -.78, 0, -30, 84), k(.08, .26, -.42, -.98, -4, 6, 84), k(.115, .18, -.14, -1.04, -8, 48, 84), k(.16, .16, .06, -.84, -12, 86, 84), k(.32, .20, .06, -.80, -12, 84, 84), at(.66, r)})).lead(0);
        add("knives.plunge", 0, 0, 0, plunge(r, 9.6), mirror(plunge(r, 9.6))).lead(0);
    }

    /** Stays where it is. */
    private static double[][] still(Hand h, double end) {
        return new double[][]{at(0, h), k(end * .3, h.x + .05, h.y - .04, h.z + .04, h.az + 4, h.el - 3, h.roll, h.open), at(end, h)};
    }

    private static void staves() {
        Hand r = rest(Family.STAFF, true), l = rest(Family.STAFF, false);
        double[][] wave = {at(0, l), k(.10, -.40, -.46, -.66, 20, 74, 20, 1), k(.14, -.52, -.56, -.62, 0, 50, 20, 1), at(.62, l)};
        add("staff.1", -.5, -.8, .7, new double[][]{at(0, r), k(.06, .52, -.30, -.58, 22, 88, 0), k(.09, .50, -.27, -.60, 22, 90, 0), k(.115, .36, -.28, -.92, -6, 46, 0), k(.145, .30, -.31, -1.0, -16, 34, 0), k(.22, .31, -.33, -.96, -14, 38, 0), at(.62, r)}, wave);
        add("staff.2", .5, -.8, -.7, new double[][]{at(0, r), k(.06, .16, -.30, -.60, -50, 78, 0), k(.09, .15, -.28, -.62, -52, 78, 0), k(.115, .36, -.28, -.92, -16, 44, 0), k(.145, .46, -.31, -.98, 0, 33, 0), k(.22, .46, -.33, -.94, -2, 38, 0), at(.62, r)}, wave);
        add("staff.3", 0, -2.2, 0, new double[][]{at(0, r), k(.09, .34, -.04, -.58, 0, 98, 0), k(.135, .33, .02, -.56, 0, 106, 0), k(.165, .28, -.16, -.92, -8, 52, 0), k(.20, .24, -.32, -1.06, -12, 24, 0), k(.40, .25, -.33, -1.02, -12, 26, 0), at(.80, r)},
                new double[][]{at(0, l), k(.12, -.30, -.20, -.66, 20, 86, 20, 1), k(.20, -.56, -.44, -.60, -10, 60, 20, 1), at(.80, l)});
        double[][] push = {at(0, r), k(.045, .34, -.30, -.46, -74, 12, 0), k(.07, .32, -.28, -.56, -76, 10, 0), k(.10, .30, -.22, -.98, -80, 6, 0), k(.18, .30, -.22, -1.04, -80, 6, 0), k(.34, .32, -.30, -.80, -60, 30, 0), at(.66, r)};
        add("staff.shove", 0, 1.8, 0, push, null);
    }
}
