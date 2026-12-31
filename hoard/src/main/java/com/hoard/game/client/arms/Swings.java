package com.hoard.game.client.arms;

import com.hoard.rpg.Family;

import java.util.HashMap;
import java.util.Map;

/**
 * How every move looks from behind the eyes. The times are those of {@link com.hoard.rpg.Moves}: a blade must cross the middle of the view
 * between strike and spent, because that is when it hurts.
 */
public final class Swings {
    /** The right hand, the left hand (null: it stays where it was), and what the view does: turned, dipped and leant by so many degrees at the height of it. */
    public static final class Swing {
        public final Track right, left;
        public final float yaw, pitch, roll;

        Swing(Track right, Track left, double yaw, double pitch, double roll) {
            this.right = right;
            this.left = left;
            this.yaw = (float) yaw;
            this.pitch = (float) pitch;
            this.roll = (float) roll;
        }
    }

    private static final Map<String, Swing> BY = new HashMap<String, Swing>();

    private Swings() {
    }

    /** Null if a move has no picture of its own. */
    public static Swing of(String id) {
        return BY.get(id);
    }

    private static void add(String id, double yaw, double pitch, double roll, double[][] right, double[][] left) {
        BY.put(id, new Swing(new Track(right), left == null ? null : new Track(left), yaw, pitch, roll));
    }

    private static double[] k(double... v) {
        return v;
    }

    private static double[] at(double t, Hand h) {
        return new double[]{t, h.x, h.y, h.z, h.az, h.el, h.roll};
    }

    /** At ease. */
    public static Hand rest(Family f, boolean right) {
        switch (f) {
            default:
                return right ? new Hand(.43, -.40, -.80, -20, 60, 62) : new Hand(-.56, -.50, -.68, -38, 74, 0);
        }
    }

    public static Hand guard(Family f, boolean right) {
        switch (f) {
            default:
                return right ? new Hand(.56, -.36, -.62, 24, 52, 40) : new Hand(-.17, -.27, -.66, 8, 84, 0);
        }
    }

    /** Drawn back for the heavy one. */
    public static Hand drawn(Family f, boolean right) {
        switch (f) {
            default:
                return right ? new Hand(.67, -.15, -.72, 82, 38, 20) : new Hand(-.34, -.34, -.80, -14, 80, 0);
        }
    }

    static {
        Hand r = rest(Family.SWORD, true), l = rest(Family.SWORD, false);
        double[][] away = {at(0, l), k(.12, -.64, -.60, -.66, -48, 72, 0), k(.34, -.66, -.62, -.66, -50, 72, 0), at(.60, l)};
        // Down across from the right shoulder.
        add("sword.1", -1.6, .7, 1.8, new double[][]{at(0, r), k(.07, .60, -.17, -.82, 44, 62), k(.10, .63, -.13, -.80, 52, 60), k(.13, .42, -.15, -.90, 34, 50), k(.155, .12, -.25, -.98, 4, 36),
                k(.18, -.16, -.37, -1.0, -40, 16), k(.21, -.38, -.46, -.95, -78, -4), k(.27, -.55, -.54, -.86, -100, -14), k(.36, -.54, -.56, -.82, -104, -14), at(.60, r)}, away);
        // Back again, rising.
        add("sword.2", 1.7, -.5, -1.8, new double[][]{at(0, r), k(.06, -.44, -.38, -.85, -80, 4), k(.09, -.47, -.35, -.84, -88, 10), k(.12, -.28, -.33, -.94, -60, 22), k(.145, .02, -.33, -1.0, -18, 32),
                k(.17, .28, -.30, -.95, 30, 31), k(.20, .50, -.26, -.90, 72, 24), k(.27, .67, -.22, -.82, 96, 26), k(.35, .68, -.24, -.80, 98, 28), at(.60, r)}, away);
        // Over the head and through the floor.
        double[][] down = {at(0, l), k(.16, -.44, -.44, -.70, -26, 78, 0), k(.26, -.62, -.66, -.66, -46, 70, 0), k(.50, -.62, -.66, -.66, -46, 70, 0), at(.84, l)};
        add("sword.3", -.4, 2.6, .5, new double[][]{at(0, r), k(.11, .36, .02, -.72, 20, 92, 72), k(.17, .37, .07, -.68, 22, 108, 72), k(.205, .28, .04, -.88, 14, 78, 72), k(.23, .17, -.09, -1.0, 4, 44, 72),
                k(.255, .07, -.27, -1.06, -8, 8, 74), k(.29, -.03, -.47, -1.0, -20, -34, 76), k(.33, -.08, -.56, -.94, -26, -48, 76), k(.48, -.07, -.57, -.90, -26, -46, 76), at(.84, r)}, down);
        Hand d = drawn(Family.SWORD, true), dl = drawn(Family.SWORD, false);
        add("sword.heavy", -3.2, .8, 3.4, new double[][]{at(0, d), k(.05, .72, -.12, -.70, 92, 38), k(.085, .52, -.18, -.86, 58, 33), k(.115, .14, -.28, -1.04, 8, 28), k(.14, -.22, -.34, -1.05, -40, 16),
                k(.175, -.50, -.42, -.92, -85, 2), k(.24, -.66, -.48, -.80, -112, -8), k(.42, -.64, -.50, -.76, -114, -8), at(.84, r)},
                new double[][]{at(0, dl), k(.09, -.60, -.56, -.68, -44, 74, 0), k(.44, -.68, -.64, -.64, -52, 72, 0), at(.84, l)});
    }
}
