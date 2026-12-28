package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Somewhere to press a button and ask. It is the inside of an ear trumpet, and it hears very well. The telephones have fruited, all of them
 * are for you, and those who asked before are still holding.
 */
final class HelpPoint extends Grown {
    /** Which corner the tree is in, and which side of the middle the trumpet narrows to. */
    private final int tu, tv;

    HelpPoint(RoomPlan p, Random rand) {
        super(p, rand);
        tu = rand.nextBoolean() ? 1 : -1;
        tv = rand.nextBoolean() ? 1 : -1;
    }

    private static boolean niche(int u, int v) {
        return Math.abs(u) > 4 && Math.abs(v) > 4 && Math.abs(Math.abs(u) - Math.abs(v)) < 2 && Math.abs(u) < 8 && Math.abs(v) < 8;
    }

    private static boolean room(int u, int v) {
        return Math.hypot(u, v) < 8.4 || niche(u, v);
    }

    /** From the narrow end of the trumpet. */
    private double bore(int u, int v) {
        return Math.hypot(u + tu * 1.6, v + tv * 1.6);
    }

    private int horn(int u, int v) {
        return Math.max(4, (int) Math.round(4.4 + 11 * Math.exp(-bore(u, v) / 3.1)));
    }

    @Override
    void plan() {
        for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) {
            if (!room(u, v)) continue;
            double r = Math.hypot(u, v), g = green(u, 0, v);
            p.cell(u, v, 0);
            p.skin(u, v, r > 2.6 && r < 5.9 ? METAL : r < 6.6 ? PATH : g > .52 ? MOSS : GROUND);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        shell();
        dial();
        tree();
        waiting();
        dress(4);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.hypot(u, v) < 2.5 ? -1 : 6;
            }
        });
        p.doors();
    }

    private void shell() {
        for (int u = -12; u <= 12; u++) for (int v = -12; v <= 12; v++) {
            double r = Math.hypot(u, v), b = bore(u, v);
            boolean in = room(u, v);
            for (int y = in ? 4 : -3; y < 19; y++) {
                double g = green(u, y, v);
                if (!in) {
                    if (r > 13 || y > 8 && b > 9) break;
                    put(u, y, v, y < 0 ? GROWTH : y == 0 ? PLINTH : y == 4 ? CORNICE : g > .60 ? CANOPY : g < .33 ? GROWTH : y > 4 ? VAULT : SHELL);
                    continue;
                }
                int low = horn(u, v);
                if (niche(u, v) && r > 8.4) low = 5;
                if (y < low || y > low + 7) continue;
                // A copper lip to every turn of it, green where the rain has got in.
                boolean lip = y == low && (horn(u + 1, v) > low || horn(u - 1, v) > low || horn(u, v + 1) > low || horn(u, v - 1) > low);
                put(u, y, v, lip ? y % 2 == 0 ? CORNICE : METAL : g > .72 ? CANOPY : g < .24 ? GROWTH : METAL);
            }
        }
        // The far end of it is not stopped up.
        int hu = (int) Math.round(-tu * 1.6), hv = (int) Math.round(-tv * 1.6);
        for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) if (Math.abs(u) + Math.abs(v) < 2) for (int y = 12; y < 26; y++) put(hu + u, y, hv + v, RoomPlan.AIR);
        at(Sort.SKYLIGHT, hu, 0, hv, 0, 1, 1.5);
        lit(0, 4, -tv, 14);
        lit(-tu * 4, 5, -tv * 3, 11);
        lit(hu, 9, hv, 14);
    }

    /** The whole of the floor is one. Which number you are standing on has been noted. */
    private void dial() {
        double from = Math.atan2(tv, tu) + 1.0;
        for (int k = 0; k < 10; k++) {
            double a = from + k * .5236;
            Prop q = at(Sort.MAT, Math.cos(a) * 4.3, 0, Math.sin(a) * 4.3, -Math.cos(a), -Math.sin(a), 1);
            q.words = String.valueOf((k + 1) % 10);
            p.keep((int) Math.round(Math.cos(a) * 4.3), (int) Math.round(Math.sin(a) * 4.3));
        }
    }

    private void tree() {
        double u = tu * 3.4, v = tv * 3.4;
        double lu = -tu * .5, lv = -tv * .5;
        int cu = (int) Math.round(u), cv = (int) Math.round(v);
        for (int y = 0; y < 4; y++) put(cu, y, cv, RoomPlan.BARRIER);
        // Creosote below, bark above; it leans in to listen.
        Prop t = to(at(Sort.POLE, u, 0, v, -tu, -tv, 1), u + lu * 2.2, 9.6, v + lv * 2.2);
        for (int k = 0; k < 6; k++) {
            double a = k * 1.047 + rand.nextDouble() * .5, l = 1.6 + rand.nextDouble() * 1.7;
            root(u + Math.cos(a) * .3, v + Math.sin(a) * .3, u + Math.cos(a) * l, v + Math.sin(a) * l, .24, k == 0);
        }
        double[][] ends = new double[6][];
        for (int k = 0; k < 6; k++) {
            // Boughs, each going out over the room and hanging something down in it.
            double a = Math.atan2(-v, -u) + (k - 2.5) * .62, l = k % 2 == 0 ? 2.9 + rand.nextDouble() * .5 : 4.6 + rand.nextDouble() * 1.2, y = 5.0 + k % 3 * .5;
            double bu = u + lu * 1.2, bv = v + lv * 1.2, eu = u + Math.cos(a) * l, ev = v + Math.sin(a) * l;
            double most = Math.hypot(eu, ev);
            if (most > 7) {
                eu *= 7 / most;
                ev *= 7 / most;
            }
            y = Math.min(y, horn((int) Math.round(eu), (int) Math.round(ev)) - .15);
            List<double[]> w = new ArrayList<double[]>();
            w.add(new double[]{bu, 4.4 + k * .12, bv, .20});
            w.add(new double[]{bu + (eu - bu) * .4, y + .35, bv + (ev - bv) * .4, .15});
            w.add(new double[]{bu + (eu - bu) * .8, y + .15, bv + (ev - bv) * .8, .11});
            w.add(new double[]{eu, y, ev, .06});
            double[][] path = curve(16, w);
            grown(Sort.LIMB, path);
            if (k == 1 || k == 4) vessel(path, 0, 0, 99);
            ends[k] = new double[]{eu, y, ev};
            hang(eu, y, ev);
            if (k % 2 == 1) {
                double[] m = path[8];
                hang(m[0], m[1] - .05, m[2]);
            }
        }
        // The one that is for you.
        hang(-tu * .75, horn(-tu, -tv) - .1, -tv * .75);
        // What used to be the lines.
        for (int k = 0; k < 7; k++) {
            double a = k * .8976 + ph;
            to(at(Sort.CABLE, u + lu * 1.9, 8.0 - k % 2 * .7, v + lv * 1.9, 0, 1, .05), Math.cos(a) * 8.6, 5.5 + k % 3 * .5, Math.sin(a) * 8.6);
        }
    }

    private void hang(double u, double y, double v) {
        double low = 1.45 + rand.nextDouble() * .5;
        if (Math.abs(u) < 2.2 && Math.abs(v) > 3 || Math.abs(v) < 2.2 && Math.abs(u) > 3) low = 2.5;
        to(at(Sort.HANDSET, u, y, v, -u - .01, -v, 1), u, Math.min(y - .8, low), v);
    }

    private void waiting() {
        int k = 0, empty = rand.nextInt(3);
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) {
            boolean lamp = s == tu && t == tv;
            at(Sort.TANNOY, s * 7.35, 4.1, t * 7.35, -s, -t, .9 + rand.nextDouble() * .25);
            if (lamp) {
                at(Sort.PLACARD, s * 7.3, 1.9, t * 7.3, -s, -t, .62).words = pick("PRESS 1|FOR HELP|PRESS 2|FOR MORE HELP|PRESS 3|TO BE HELPED", "YOUR CALL IS|IMPORTANT.|TO WHOM?", "HOLD THE LINE.|IT LIKES|TO BE HELD");
                lit(s * 6, 2, t * 6, 9);
                continue;
            }
            Prop q = at(Sort.ON_HOLD, s * 6.2, 0, t * 6.2, -s, -t, 1);
            // The chair is kept for whoever is next.
            q.dead = k == empty;
            for (int y = 0; y < 2; y++) put(s * 6, y, t * 6, RoomPlan.BARRIER);
            at(Sort.PLACARD, s * 7.3, 2.75, t * 7.3, -s, -t, .5).words = q.dead ? "NEXT" : pick("1ST|IN THE QUEUE", "2ND|IN THE QUEUE", "ALMOST|THERE", "STILL 1ST", "NOT LONG|NOW");
            if (k++ != 1) lit(s * 5, 3, t * 5, 10);
        }
    }

    private String pick(String... s) {
        return s[rand.nextInt(s.length)];
    }
}
