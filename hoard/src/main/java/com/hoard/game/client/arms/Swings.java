package com.hoard.game.client.arms;

import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;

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
    private static final Map<String, double[][][]> ROWS = new HashMap<String, double[][][]>();

    private Swings() {
    }

    /** Null if a move has no picture of its own. */
    public static Swing of(String id) {
        return BY.get(id);
    }

    static Swing add(String id, double yaw, double pitch, double roll, double[][] right, double[][] left) {
        Swing s = new Swing(new Track(right), left == null ? null : new Track(left), yaw, pitch, roll);
        ROWS.put(id, new double[][][]{right, left});
        BY.put(id, s);
        return s;
    }

    static double[] k(double... v) {
        return v;
    }

    /** Has the right hand do no more than swing out of the way there while the left one works. */
    static void other(String id, double x, double y, double z, double az, double el, double roll) {
        Move m = Moves.of(id);
        Swing s = BY.get(id);
        double[] r = at(0, rest(Weapons.of(m.weapon), true)), e = r.clone();
        e[0] = m.end;
        double[][] rows = {r, k(m.spent, x, y, z, az, el, roll), e};
        ROWS.get(id)[0] = rows;
        BY.put(id, new Swing(new Track(rows), s.left, s.yaw, s.pitch, s.roll).lead(s.lead));
    }

    static double[] at(double t, Hand h) {
        return new double[]{t, h.x, h.y, h.z, h.az, h.el, h.roll, h.open};
    }

    /**
     * A move of the family's done by one weapon in its own time and from where it is carried, with the path shifted by so much. The blade
     * still crosses the middle between strike and spent.
     */
    static Swing like(String id, String of, double dx, double dy, double az, double el, double roll, double kick) {
        Move from = Moves.of(of), to = Moves.of(id);
        Weapon w = Weapons.of(to.weapon);
        Swing s = BY.get(of);
        double[] a = {0, from.strike, from.spent, from.open, from.end}, b = {0, to.strike, to.spent, to.open, to.end};
        double[][][] rows = ROWS.get(of), now = new double[2][][];
        boolean back = id.endsWith(".heavy");
        for (int hand = 0; hand < 2; hand++) {
            if (rows[hand] == null) continue;
            now[hand] = new double[rows[hand].length][];
            for (int i = 0; i < now[hand].length; i++) {
                double[] r = rows[hand][i].clone();
                int n = 0;
                while (n < 3 && r[0] > a[n + 1]) n++;
                double t = b[n] + (b[n + 1] - b[n]) * Math.min(1, (r[0] - a[n]) / Math.max(1e-6, a[n + 1] - a[n]));
                boolean first = i == 0, last = i == now[hand].length - 1;
                // One that goes on from where the blow before it ended keeps its beginning.
                if (last || first && from(r, w.family, hand == 0)) r = at(first ? 0 : to.end, first && back ? drawn(w, hand == 0) : rest(w, hand == 0));
                else {
                    r[0] = t;
                    if (hand == 0 || s.lead <= 0) {
                        int side = hand == 0 ? 1 : -1;
                        r[1] += dx * side;
                        r[2] += dy;
                        r[4] += az * side;
                        r[5] += el;
                        if (r.length > 6) r[6] += roll * side;
                    }
                }
                now[hand][i] = r;
            }
        }
        return add(id, s.yaw * kick, s.pitch * kick, s.roll * kick, now[0], now[1]).lead(s.lead);
    }

    /** Whether a row is where a family holds its weapons at ease, drawn back, or on guard. */
    private static boolean from(double[] r, Family f, boolean right) {
        for (Hand h : new Hand[]{rest(f, right), drawn(f, right), guard(f, right)}) if (Math.abs(r[1] - h.x) + Math.abs(r[2] - h.y) < .05) return true;
        return false;
    }

    /** The same as the other hand would do it. */
    static double[][] mirror(double[][] r) {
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
                return right ? new Hand(.45, -.64, -.86, 34, 24, 46) : new Hand(-.1, -.75, -.7, 34, 24, 46);
            case KNIVES:
                return right ? new Hand(.55, -.45, -.84, 22, 34, 40) : new Hand(-.55, -.47, -.84, -22, 34, -40);
            case STAFF:
                return right ? new Hand(.55, -.56, -.84, 44, 34, 0) : new Hand(-.47, -.54, -.74, 14, 62, 20).open(1);
            case BOW:
                return right ? new Hand(.42, -.56, -.62, -30, 30, 0) : new Hand(-.50, -.42, -.88, 90, 124, -90);
            default:
                return right ? new Hand(.57, -.53, -.86, 46, 27, 36) : new Hand(-.74, -.66, -.74, -34, 70, 0);
        }
    }

    public static Hand guard(Family f, boolean right) {
        switch (f) {
            case GREAT:
                // Laid across, one hand at each end of it.
                return right ? new Hand(.44, -.37, -.82, -84, 12, 60) : new Hand(.05, -.35, -.82, -84, 12, 60);
            case KNIVES:
                return right ? new Hand(.15, -.36, -.68, -48, 48, 60) : new Hand(-.15, -.38, -.72, 48, 48, -60);
            case STAFF:
                return right ? new Hand(.26, -.24, -.66, -66, 24, 0) : new Hand(-.24, -.40, -.62, -66, 24, 0);
            case BOW:
                return right ? new Hand(.36, -.36, -.58, -60, 30, 0) : new Hand(-.08, -.24, -.66, 90, 30, -90);
            default:
                return right ? new Hand(.60, -.49, -.80, 42, 42, 36) : new Hand(-.38, -.35, -.78, 4, 84, 0);
        }
    }

    /** Drawn back for the heavy one. */
    public static Hand drawn(Family f, boolean right) {
        switch (f) {
            case GREAT:
                return right ? new Hand(.50, -.46, -.98, 4, 48, 64) : new Hand(.4, -.5, -.6, 4, 48, 64);
            case KNIVES:
                return right ? new Hand(.52, -.17, -.64, -10, 40, 80) : new Hand(-.52, -.19, -.64, 10, 40, -80);
            case STAFF:
                // The head of it beside whoever is aimed at, not on him.
                return right ? new Hand(.54, -.40, -.74, 2, 36, 0) : new Hand(.42, -.55, -.50, 2, 36, 0);
            case BOW:
                return right ? new Hand(.115, -.27, -.53, -10, 86, 0) : new Hand(-.085, -.20, -1.06, 90, 110, -90);
            default:
                return right ? new Hand(.57, -.27, -.84, 62, 60, 34) : new Hand(-.56, -.44, -.80, -26, 76, 0);
        }
    }

    /** What one weapon alone does with its hands when they have nothing to do, are guarding, or are drawn back. */
    public static Hand rest(Weapon w, boolean right) {
        Hand h = Carried.rest(w.id, right);
        return h != null ? h : rest(w.family, right);
    }

    public static Hand guard(Weapon w, boolean right) {
        Hand h = Carried.guard(w.id, right);
        return h != null ? h : guard(w.family, right);
    }

    public static Hand drawn(Weapon w, boolean right) {
        Hand h = Carried.drawn(w.id, right);
        return h != null ? h : drawn(w.family, right);
    }

    static {
        swords();
        greats();
        knives();
        staves();
        bows();
        reckonings();
        Carried.moves();
    }

    private static void bows() {
        Hand r = rest(Family.BOW, true), l = rest(Family.BOW, false);
        // Whatever else a bow is, it is also a stick.
        add("bow.stave", 1.4, .6, -2, new double[][]{at(0, r), k(.10, .48, -.48, -.50, -20, 30, 0), k(.36, .46, -.50, -.54, -24, 26, 0), at(.64, r)},
                new double[][]{at(0, l), k(.05, -.56, -.14, -.56, 28, 74, -90), k(.08, -.42, -.12, -.72, 46, 66, -90), k(.11, -.10, -.20, -1.02, 88, 48, -90), k(.15, .22, -.28, -.96, 128, 30, -90), k(.20, .36, -.34, -.82, 150, 22, -90), k(.34, .34, -.36, -.80, 148, 24, -90), at(.64, l)}).lead(-1);
    }

    /** Each has something that takes hold of them at about .27, and something that ends it at .64. */
    private static void reckonings() {
        Hand r = rest(Family.SWORD, true), l = rest(Family.SWORD, false);
        double[][] by = {at(0, l), k(.20, -.60, -.52, -.62, -46, 74, 0), k(.9, -.62, -.56, -.64, -46, 74, 0), at(1.15, l)};
        add("sword.reckon.1", 0, 0, 0, new double[][]{at(0, r), k(.17, .46, -.18, -.38, 6, 14, 30), k(.215, .40, -.18, -.46, 4, 10, 20), k(.27, .15, -.18, -1.20, -6, 4, 0), k(.40, .13, -.17, -1.23, -6, 4, 40), k(.55, .12, -.15, -1.20, -8, 6, 88), k(.605, .13, -.14, -1.16, -6, 12, 90), k(.65, .30, .00, -.94, 26, 52, 84), k(.70, .48, .14, -.70, 54, 92, 78), k(.92, .50, .12, -.70, 52, 90, 76), at(1.15, r)}, by);
        add("sword.reckon.2", 0, 0, 0, new double[][]{at(0, r), k(.22, .62, -.40, -.62, 30, 60, 60), k(.40, .50, .06, -.60, 24, 104, 72), k(.56, .46, .16, -.52, 26, 126, 72), k(.60, .38, .12, -.70, 20, 96, 72), k(.635, .20, -.08, -1.0, 5, 46, 72), k(.67, .06, -.36, -1.0, -8, 0, 72), k(.71, .0, -.48, -.92, -14, -18, 72), k(.92, .0, -.48, -.90, -14, -16, 72), at(1.15, r)},
                new double[][]{at(0, l), k(.16, -.42, -.30, -.44, -24, 82, 0), k(.215, -.36, -.26, -.50, -18, 84, 0), k(.27, -.04, -.14, -1.10, 12, 88, 0), k(.36, -.06, -.15, -1.04, 10, 86, 0), k(.52, -.52, -.40, -.68, -34, 76, 0), k(.92, -.62, -.56, -.66, -44, 74, 0), at(1.15, l)});
        r = rest(Family.GREAT, true);
        add("great.reckon.1", 0, 0, 0, new double[][]{at(0, r), k(.17, .60, -.40, -.60, 88, 0, 0), k(.215, .52, -.42, -.72, 64, -4, 0), k(.27, .12, -.44, -1.04, 0, -8, 0), k(.32, -.16, -.40, -.96, -30, 6, 20), k(.44, .30, .06, -.60, 14, 98, 82), k(.555, .50, .24, -.48, 14, 136, 82), k(.595, .38, .16, -.76, 9, 96, 82), k(.63, .22, -.04, -1.0, 4, 46, 82), k(.66, .10, -.40, -1.06, -3, 5, 82), k(.69, .05, -.62, -1.0, -6, -8, 82), k(.94, .05, -.62, -.98, -6, -7, 82), at(1.15, r)}, null);
        add("great.reckon.2", 0, 0, 0, new double[][]{at(0, r), k(.16, .66, -.18, -.58, 104, 30, 0), k(.215, .56, -.22, -.76, 72, 26, 0), k(.27, .10, -.30, -1.04, 0, 20, 0), k(.32, -.42, -.34, -.86, -72, 12, 0), k(.38, -.60, -.36, -.56, -116, 8, 0), k(.47, .0, -.60, -.30, -190, 10, 0), k(.55, .62, -.22, -.56, -252, 26, 0), k(.60, .52, -.24, -.80, -296, 24, 0), k(.64, .06, -.28, -1.06, -362, 20, 0), k(.68, -.42, -.32, -.90, -430, 14, 0), k(.73, -.62, -.36, -.66, -474, 8, 0), k(.92, -.62, -.38, -.64, -478, 6, 0), k(1.15, r.x, r.y, r.z, r.az - 360, r.el, r.roll)}, null);
        r = rest(Family.KNIVES, true);
        double[][] rip = {at(0, r), k(.17, .56, -.20, -.42, -20, 14, 80), k(.215, .44, -.20, -.60, -16, 12, 70), k(.27, .15, -.18, -1.18, -6, 6, 60), k(.44, .13, -.18, -1.20, -4, 8, 80), k(.585, .11, -.17, -1.16, -4, 10, 88), k(.64, .36, -.14, -.98, 44, 24, 20), k(.69, .66, -.10, -.72, 92, 34, 10), k(.92, .68, -.12, -.70, 94, 32, 10), at(1.15, r)};
        add("knives.reckon.1", 0, 0, 0, rip, mirror(rip)).lead(0);
        double[][] over = {at(0, r), k(.16, .44, -.50, -.62, 10, -20, 84), k(.215, .34, -.44, -.80, 4, -8, 84), k(.27, .16, -.22, -1.12, -4, 24, 84), k(.38, .20, -.10, -1.0, -4, 50, 84), k(.55, .34, .22, -.56, -8, 40, 84), k(.60, .28, .14, -.78, -8, 0, 84), k(.64, .15, -.18, -1.10, -8, -34, 84), k(.68, .12, -.30, -1.12, -8, -44, 84), k(.92, .13, -.30, -1.10, -8, -42, 84), at(1.15, r)};
        double[][] late = mirror(over);
        // The left one goes in a moment after the right.
        for (int i = 1; i < 5; i++) late[i][0] += .09;
        add("knives.reckon.2", 0, 0, 0, over, late).lead(0);
        r = rest(Family.STAFF, true);
        add("staff.reckon.1", 0, 0, 0, new double[][]{at(0, r), k(.17, .36, -.32, -.42, -74, 12, 0), k(.215, .32, -.28, -.54, -76, 10, 0), k(.27, .28, -.20, -1.06, -80, 6, 0), k(.34, .28, -.20, -1.04, -78, 8, 0), k(.50, .40, -.18, -.52, -10, 70, 0), k(.585, .38, -.16, -.50, -8, 74, 0), k(.64, .26, -.22, -1.0, -10, 14, 0), k(.72, .30, -.18, -.86, -8, 30, 0), k(.92, .30, -.20, -.88, -8, 28, 0), at(1.15, r)}, null);
        l = rest(Family.STAFF, false);
        add("staff.reckon.2", 0, 0, 0, new double[][]{at(0, r), k(.17, .16, -.20, -.60, -70, 60, 0), k(.215, .20, -.24, -.80, -50, 40, 0), k(.27, .42, -.30, -1.0, 24, 20, 0), k(.40, .40, -.10, -.80, 6, 74, 0), k(.55, .30, .18, -.72, -4, 88, 0), k(.60, .28, .06, -.80, -4, 88, 0), k(.64, .26, -.34, -.92, -4, 87, 0), k(.92, .26, -.36, -.92, -4, 86, 0), at(1.15, r)},
                new double[][]{at(0, l), k(.40, -.40, -.30, -.60, 20, 80, 20, 1), k(.55, -.34, .02, -.62, 10, 96, 20, 1), k(.64, -.46, -.30, -.80, 10, 60, 20, 1), k(.92, -.46, -.32, -.80, 10, 60, 20, 1), at(1.15, l)});
        r = rest(Family.BOW, true);
        l = rest(Family.BOW, false);
        double[] swing = k(.215, -.42, -.12, -.72, 46, 66, -90);
        add("bow.reckon.1", 0, 0, 0, new double[][]{at(0, r), at(.36, r), k(.9, .40, -.46, -.56, -30, 26, 0), at(1.15, r)},
                new double[][]{at(0, l), k(.16, -.56, -.14, -.56, 28, 74, -90), swing, k(.27, -.10, -.20, -1.02, 88, 48, -90), k(.32, .20, -.28, -.94, 126, 32, -90), k(.44, -.05, -.13, -1.02, 90, 90, -90), k(.60, -.05, -.12, -1.02, 90, 90, -90), k(.68, -.06, -.10, -.90, 90, 96, -90), k(.92, -.12, -.20, -.94, 90, 70, -90), at(1.15, l)}).lead(-1);
        add("bow.reckon.2", 0, 0, 0, new double[][]{at(0, r), k(.40, .30, -.40, -.60, -40, 40, 0), k(.92, .36, -.48, -.60, -30, 26, 0), at(1.15, r)},
                new double[][]{at(0, l), k(.16, -.56, -.14, -.56, 28, 74, -90), swing, k(.27, -.10, -.20, -1.02, 88, 48, -90), k(.32, .20, -.28, -.94, 126, 32, -90), k(.55, -.10, .22, -.56, 6, 116, -10), k(.60, -.10, .12, -.76, 4, 84, -10), k(.64, -.10, -.12, -1.02, 2, 36, -10), k(.69, -.10, -.40, -.98, 0, -4, -10), k(.92, -.10, -.40, -.96, 0, -4, -10), at(1.15, l)}).lead(-1);
    }

    private static void swords() {
        Hand r = rest(Family.SWORD, true), l = rest(Family.SWORD, false);
        double[][] away = {at(0, l), k(.12, -.64, -.60, -.66, -48, 72, 0), k(.34, -.66, -.62, -.66, -50, 72, 0), at(.60, l)};
        // Down across from the right shoulder.
        add("sword.1", -1.6, .7, 1.8, new double[][]{at(0, r), k(.06, .62, -.15, -.80, 52, 66), k(.09, .64, -.11, -.79, 58, 64), k(.12, .45, -.14, -.89, 38, 54), k(.145, .15, -.23, -.99, 8, 40),
                k(.17, -.14, -.36, -1.0, -36, 20), k(.20, -.38, -.46, -.95, -76, -2), k(.245, -.50, -.45, -.92, -96, -3, 22), k(.30, -.51, -.40, -.92, -94, 12, 8), k(.36, -.48, -.41, -.91, -88, 17, 0),
                k(.46, .05, -.66, -.84, -22, 26, 24), k(.54, .59, -.555, -.85, 50, 23, 38), at(.60, r)}, away);
        // Back again, rising: from where the first one left it, and then laid back towards the shoulder, which is where the third begins.
        add("sword.2", 1.7, -.5, -1.8, new double[][]{k(0, -.47, -.42, -.89, -86, 8), k(.05, -.46, -.42, -.86, -84, 0), k(.08, -.48, -.40, -.84, -90, 2), k(.11, -.28, -.36, -.95, -58, 16), k(.14, .02, -.32, -1.0, -14, 32),
                k(.165, .28, -.27, -.95, 32, 37), k(.19, .50, -.22, -.90, 72, 34), k(.235, .64, -.18, -.85, 88, 36, 2), k(.29, .62, -.17, -.86, 78, 46, 12), k(.35, .60, -.19, -.86, 70, 52, 24), k(.53, .575, -.56, -.85, 44, 23, 38), at(.60, r)}, away);
        // Over the head and through the floor.
        double[][] down = {at(0, l), k(.16, -.44, -.44, -.70, -26, 78, 0), k(.26, -.62, -.66, -.66, -46, 70, 0), k(.50, -.62, -.66, -.66, -46, 70, 0), at(.84, l)};
        add("sword.3", -.4, 2.6, .5, new double[][]{at(0, r), k(.11, .47, .0, -.76, 24, 92, 72), k(.17, .50, .05, -.72, 26, 108, 72), k(.205, .36, .04, -.90, 16, 78, 72), k(.23, .17, -.09, -1.0, 4, 44, 72),
                k(.255, .09, -.27, -1.06, -6, 16, 74), k(.29, .01, -.46, -1.04, -14, -6, 76), k(.325, -.03, -.57, -1.0, -19, -15, 76), k(.37, -.01, -.51, -1.0, -16, -5, 72), k(.43, -.02, -.555, -.98, -18, -12, 76), k(.50, -.01, -.55, -.97, -17, -10, 76), k(.63, .30, -.66, -.86, 14, 10, 62), k(.75, .59, -.56, -.85, 50, 23, 40), at(.84, r)}, down);
        Hand d = drawn(Family.SWORD, true), dl = drawn(Family.SWORD, false);
        double[][] wide = {at(0, dl), k(.09, -.60, -.56, -.68, -44, 74, 0), k(.44, -.68, -.64, -.64, -52, 72, 0), at(.84, l)};
        add("sword.heavy", -3.2, .8, 3.4, new double[][]{at(0, d), k(.05, .72, -.12, -.70, 92, 38), k(.085, .52, -.18, -.86, 58, 33), k(.115, .14, -.28, -1.04, 8, 28), k(.14, -.22, -.34, -1.05, -40, 16),
                k(.175, -.50, -.42, -.92, -85, 2), k(.225, -.60, -.43, -.88, -106, -3, 15), k(.31, -.60, -.37, -.88, -102, 13, 4), k(.45, -.56, -.39, -.88, -95, 17, 0), k(.60, .02, -.67, -.84, -24, 26, 24), k(.74, .60, -.56, -.85, 51, 22, 38), at(.84, r)}, wide);
        add("sword.thrust", .3, .9, -1.4, new double[][]{at(0, d), k(.05, .50, -.26, -.42, 4, 12, 30), k(.08, .36, -.24, -.80, -4, 8, 10), k(.11, .20, -.22, -1.18, -7, 5, 0), k(.20, .19, -.22, -1.20, -7, 5, 0), k(.30, .30, -.28, -.96, -8, 10, 0), at(.80, r)}, wide);
        add("sword.riposte", -1.2, 1.2, 2.4, new double[][]{at(0, r), k(.04, .48, -.10, -.50, -10, 26, 40), k(.08, .20, -.16, -1.0, -8, 10, 20), k(.11, .10, -.20, -1.24, -6, 5, 4), k(.17, .09, -.21, -1.24, -6, 4, 90), k(.24, .30, -.24, -.9, 24, 10, 96), k(.36, .52, -.30, -.78, 46, 22, 60), at(.70, r)},
                new double[][]{at(0, guard(Family.SWORD, false)), k(.08, -.62, -.36, -.66, -60, 70, 10), k(.34, -.66, -.52, -.66, -54, 72, 0), at(.70, l)});
        add("sword.throw", 2.2, .4, -2, new double[][]{at(0, r), k(.12, .62, -.44, -.66, 20, 56, 40), k(.34, .60, -.46, -.68, 10, 58, 50), at(.60, r)},
                new double[][]{at(0, guard(Family.SWORD, false)), k(.07, -.60, -.16, -.52, -70, 60, 60), k(.10, -.30, -.12, -.90, -20, 60, 70, 0), k(.14, .08, -.16, -1.12, 40, 40, 80, 1), k(.30, .10, -.22, -1.06, 40, 36, 80, 1), k(.60, -.56, -.50, -.70, -30, 70, 0, 1)}).lead(-1);
        add("sword.dashcut", -2.6, .3, 4, new double[][]{at(0, r), k(.03, .66, -.32, -.72, 88, 12), k(.08, .50, -.30, -.88, 60, 14), k(.12, .12, -.28, -1.04, 6, 14), k(.16, -.30, -.32, -1.0, -52, 8), k(.21, -.56, -.36, -.84, -100, 2), k(.34, -.60, -.40, -.78, -112, 0), at(.60, r)}, away);
        add("sword.launch", .4, -2.8, -1.2, new double[][]{at(0, r), k(.05, .30, -.56, -.80, 14, -34, 84), k(.08, .24, -.44, -.98, 8, 2, 84), k(.11, .16, -.18, -1.04, 2, 46, 84), k(.15, .22, .02, -.92, 10, 86, 84), k(.20, .36, .04, -.84, 24, 104, 84), k(.32, .40, .0, -.84, 28, 100, 84), at(.66, r)}, down);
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
                k(.37, -.22, -.37, -.98, -48, 13), k(.42, -.48, -.42, -.84, -94, 4), k(.52, -.58, -.40, -.78, -100, 4, 8), k(.60, -.56, -.40, -.79, -95, 10, 5), k(.84, -.22, -.50, -.84, -58, 26, 22), at(1.12, r)}, null);
        add("great.2", 3.4, .5, -3, new double[][]{k(0, -.56, -.40, -.79, -95, 8, 5), k(.10, -.56, -.42, -.70, -104, 0, 5), k(.17, -.62, -.40, -.62, -122, 4), k(.21, -.54, -.40, -.74, -100, 8), k(.25, -.32, -.38, -.92, -58, 15), k(.29, .04, -.33, -1.02, -6, 22),
                k(.33, .36, -.27, -.92, 46, 25), k(.38, .56, -.22, -.78, 88, 26), k(.48, .68, -.19, -.62, 118, 26), k(.56, .67, -.20, -.62, 118, 27), k(.82, .52, -.36, -.72, 62, 48), at(1.10, r)}, null);
        add("great.3", -.3, 4, .6, new double[][]{at(0, r), k(.14, .46, -.06, -.62, 14, 92, 82), k(.24, .50, .20, -.50, 12, 126, 82), k(.31, .50, .23, -.50, 12, 134, 82), k(.345, .36, .16, -.74, 9, 98, 82), k(.375, .24, .02, -.98, 5, 56, 82),
                k(.40, .15, -.20, -1.06, 1, 24, 82), k(.43, .09, -.42, -1.04, -3, 5, 82), k(.47, .06, -.60, -1.0, -5, -5, 82), k(.84, .06, -.60, -.98, -5, -4, 82), at(1.30, r)}, null);
        add("great.heavy", -1, 5, 2.2, new double[][]{at(0, d), k(.05, .54, .16, -.54, 38, 118, 70), k(.085, .44, .12, -.76, 28, 92, 72), k(.115, .30, -.02, -1.0, 14, 54, 76), k(.145, .15, -.26, -1.06, 1, 20, 80), k(.18, .04, -.50, -1.02, -10, 0, 82),
                k(.22, .0, -.61, -.98, -14, -7, 82), k(.72, .0, -.61, -.96, -14, -6, 82), at(1.24, r)}, null);
        add("great.whirl", 0, 0, 0, new double[][]{k(0, .62, -.28, -.64, 100, 18, 0), k(.08, .42, -.32, -.90, 46, 16, 0), k(.14, .0, -.36, -1.04, -8, 12, 0), k(.20, -.44, -.38, -.88, -66, 8, 0), k(.26, -.62, -.38, -.60, -110, 8, 0), k(.35, .0, -.52, -.30, -190, 14, 0), k(.44, .62, -.28, -.64, -260, 18, 0)}, null);
        add("great.dashcut", -3, .3, 4.5, new double[][]{at(0, r), k(.03, .66, -.26, -.62, 100, 14), k(.07, .54, -.28, -.80, 70, 16), k(.12, .16, -.30, -1.02, 8, 14), k(.17, -.32, -.34, -.96, -58, 8), k(.22, -.58, -.38, -.74, -108, 2), k(.34, -.62, -.42, -.68, -122, 0), at(.60, r)}, null);
        add("great.launch", .4, -3.6, -1.2, new double[][]{at(0, r), k(.05, .24, -.58, -.70, 10, -36, 84), k(.08, .18, -.46, -.90, 6, -4, 84), k(.115, .12, -.18, -1.02, 2, 42, 84), k(.16, .22, .0, -.88, 10, 88, 84), k(.21, .36, .0, -.84, 26, 104, 84), k(.33, .40, -.04, -.84, 30, 100, 84), at(.66, r)}, null);
        add("great.plunge", 0, 0, 0, plunge(r, 9.6), null);
    }

    private static void knives() {
        Hand r = rest(Family.KNIVES, true), l = rest(Family.KNIVES, false), d = drawn(Family.KNIVES, true), dl = drawn(Family.KNIVES, false);
        double[][] over = {at(0, r), k(.025, .54, -.12, -.70, 56, 54), k(.05, .44, -.14, -.84, 36, 44), k(.075, .16, -.22, -1.0, -6, 28), k(.10, -.12, -.31, -.98, -50, 12), k(.13, -.34, -.38, -.86, -88, 0), k(.20, -.38, -.41, -.80, -96, -4), at(.40, r)};
        double[][] under = {at(0, r), k(.025, .50, -.50, -.72, 48, -14), k(.05, .38, -.44, -.88, 30, 0), k(.075, .10, -.28, -1.02, -8, 24), k(.10, -.18, -.18, -.98, -46, 40), k(.13, -.40, -.18, -.90, -78, 42), k(.20, -.46, -.22, -.86, -88, 36), at(.40, r)};
        add("knives.1", -.8, .3, .9, over, null);
        add("knives.2", .8, .3, -.9, still(r, .40), mirror(over)).lead(-1);
        add("knives.3", -.8, -.4, .9, under, null);
        add("knives.4", .8, -.4, -.9, still(r, .40), mirror(under)).lead(-1);
        double[][] cross = {at(0, r), k(.05, .60, -.06, -.60, 64, 56), k(.08, .60, -.06, -.62, 66, 54), k(.11, .40, -.14, -.88, 36, 40), k(.14, .08, -.24, -1.08, -12, 22), k(.17, -.03, -.36, -1.06, -44, 4), k(.20, -.09, -.46, -1.0, -66, -8), k(.34, -.08, -.52, -.96, -68, -10), at(.62, r)};
        add("knives.5", 0, 1.3, 0, cross, mirror(cross)).lead(0);
        // Both points first, with everything behind them, from low enough that one sees the blades go in; turned in the wound, and torn out to the sides.
        double[][] stab = {at(0, d), k(.03, .58, -.28, -.42, -22, 14, 80), k(.06, .38, -.33, -.80, -16, 16, 74), k(.09, .21, -.34, -1.10, -10, 16, 62), k(.125, .18, -.335, -1.17, -9, 15, 20), k(.17, .17, -.34, -1.18, -7, 15, -14), k(.205, .30, -.33, -1.06, 14, 20, -10), k(.255, .56, -.27, -.86, 42, 32, 6),
                k(.34, .60, -.30, -.84, 46, 31, 14), k(.54, .555, -.475, -.83, 20, 30, 38), at(.66, r)};
        double[][] other = mirror(stab);
        // Nobody's two hands are quite the same.
        for (int i = 1; i < 5; i++) {
            other[i][0] += .008;
            other[i][2] -= .03;
        }
        add("knives.heavy", 0, 1.6, 0, stab, other).lead(0);
        add("knives.open", .6, 2.2, -1.4, new double[][]{at(0, r), k(.04, .34, .10, -.62, 0, 60, 84), k(.065, .24, .02, -.86, -4, 14, 84), k(.095, .12, -.20, -1.12, -6, -20, 84), k(.17, .11, -.23, -1.14, -6, -26, 40), k(.24, .20, -.30, -1.0, 12, -10, 0), k(.32, .52, -.30, -.80, 60, 20, 0), at(.62, r)},
                new double[][]{at(0, l), k(.10, -.52, -.36, -.62, 40, 40, -50), at(.62, l)});
        add("knives.dashcut", -2, .3, 3.4, new double[][]{at(0, r), k(.03, .66, -.24, -.70, 86, 18), k(.08, .48, -.24, -.90, 50, 18), k(.13, .08, -.24, -1.06, -6, 14), k(.18, -.32, -.30, -.96, -66, 6), k(.22, -.50, -.34, -.82, -98, 0), at(.60, r)},
                new double[][]{at(0, l), k(.05, -.56, -.40, -.62, -10, 40, -40), k(.12, -.60, -.30, -.62, 50, 30, -20), k(.18, -.20, -.26, -1.0, -10, 14, 0), k(.24, .16, -.32, -.94, -60, 4, 0), at(.60, l)}).lead(0);
        add("knives.launch", 0, -2.6, 0, new double[][]{at(0, r), k(.05, .34, -.56, -.78, 0, -30, 84), k(.08, .26, -.42, -.98, -4, 6, 84), k(.115, .18, -.14, -1.04, -8, 48, 84), k(.16, .28, .0, -.90, 6, 86, 84), k(.32, .38, -.02, -.86, 12, 84, 84), at(.66, r)},
                mirror(new double[][]{at(0, r), k(.05, .34, -.56, -.78, 0, -30, 84), k(.08, .26, -.42, -.98, -4, 6, 84), k(.115, .18, -.14, -1.04, -8, 48, 84), k(.16, .28, .0, -.90, 6, 86, 84), k(.32, .38, -.02, -.86, 12, 84, 84), at(.66, r)})).lead(0);
        add("knives.plunge", 0, 0, 0, plunge(r, 9.6), mirror(plunge(r, 9.6))).lead(0);
    }

    /** Stays where it is. */
    static double[][] still(Hand h, double end) {
        return new double[][]{at(0, h), k(end * .3, h.x + .05, h.y - .04, h.z + .04, h.az + 4, h.el - 3, h.roll, h.open), at(end, h)};
    }

    private static void staves() {
        Hand r = rest(Family.STAFF, true), l = rest(Family.STAFF, false);
        double[][] wave = {at(0, l), k(.10, -.40, -.46, -.66, 20, 74, 20, 1), k(.14, -.52, -.56, -.62, 0, 50, 20, 1), at(.62, l)};
        add("staff.1", -.5, -.8, .7, new double[][]{at(0, r), k(.06, .52, -.30, -.58, 22, 88, 0), k(.09, .50, -.27, -.60, 22, 90, 0), k(.115, .44, -.28, -.92, 0, 42, 0), k(.14, .42, -.32, -1.0, -8, 24, 0), k(.22, .43, -.34, -.96, -7, 28, 0), at(.62, r)}, wave);
        add("staff.2", .5, -.8, -.7, new double[][]{at(0, r), k(.06, .16, -.30, -.60, -50, 78, 0), k(.09, .15, -.28, -.62, -52, 78, 0), k(.115, .38, -.28, -.92, -16, 42, 0), k(.14, .47, -.32, -.98, -4, 24, 0), k(.22, .48, -.34, -.94, -3, 28, 0), at(.62, r)}, wave);
        add("staff.3", 0, -2.2, 0, new double[][]{at(0, r), k(.09, .34, -.04, -.58, 0, 98, 0), k(.135, .33, .02, -.56, 0, 106, 0), k(.165, .28, -.16, -.92, -8, 52, 0), k(.20, .38, -.34, -1.06, -8, 20, 0), k(.40, .39, -.35, -1.02, -8, 23, 0), at(.80, r)},
                new double[][]{at(0, l), k(.12, -.30, -.20, -.66, 20, 86, 20, 1), k(.20, -.56, -.44, -.60, -10, 60, 20, 1), at(.80, l)});
        double[][] push = {at(0, r), k(.045, .34, -.30, -.46, -74, 12, 0), k(.07, .32, -.28, -.56, -76, 10, 0), k(.10, .30, -.22, -.98, -80, 6, 0), k(.18, .30, -.22, -1.04, -80, 6, 0), k(.34, .32, -.30, -.80, -60, 30, 0), at(.66, r)};
        add("staff.shove", 0, 1.8, 0, push, null);
    }
}
