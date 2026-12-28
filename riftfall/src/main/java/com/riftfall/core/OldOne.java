package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One tree. It was planted in the middle of a square, in a guard, with a plate asking people to water it. The square was given a roof so
 * that they could go on doing so, and then the tree went on. What is left is the way round it, and the way through.
 */
final class OldOne extends Grown {
    /** How far the hollow reaches, and how thick the tree is round it. */
    private static final double HOLLOW = 3.1, GIRTH = 5.0;
    /** For the ways into it at +u, +v, -u and -v: half as wide as they are. */
    private final int[] gate = new int[4];
    /** What the roots have done to the floor in each corner. */
    private final int[] swell = new int[4];
    /** Which way each buttress goes. */
    private final double[] foot;
    private final double holeU, holeV;
    /** What has taken to living on it: shelves of fungus, people, or more leaves. */
    private final int guests;

    OldOne(RoomPlan p, Random rand) {
        super(p, rand);
        int wide = rand.nextInt(2);
        for (int d = 0; d < 4; d++) gate[d] = d % 2 == wide ? 2 : 1;
        int[] all = {2, -2, 1, -1};
        int from = rand.nextInt(4), way = rand.nextBoolean() ? 1 : 3;
        for (int k = 0; k < 4; k++) swell[k] = all[from + way * k & 3];
        List<Double> f = new ArrayList<Double>();
        for (int k = 0; k < 4; k++) {
            double mid = Math.PI / 4 + k * Math.PI / 2;
            if ((k + from) % 2 == 0) {
                f.add(mid - .30 - rand.nextDouble() * .06);
                f.add(mid + .30 + rand.nextDouble() * .06);
            } else f.add(mid + (rand.nextDouble() - .5) * .36);
        }
        double hole = 0;
        for (int k = 0; k < 4; k++) if (swell[k] == -2) hole = Math.PI / 4 + k * Math.PI / 2 + (rand.nextDouble() - .5) * .3;
        holeU = Math.cos(hole) * 12.2;
        holeV = Math.sin(hole) * 12.2;
        guests = rand.nextInt(3);
        foot = new double[f.size()];
        for (int i = 0; i < foot.length; i++) foot[i] = f.get(i);
    }

    /** How near a direction is to one of the ways in: 0 in the middle of a corner, 1 straight ahead of a door. */
    private static double ahead(double u, double v) {
        double a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
        return 1 - Math.min(1, b / (a + 1e-6));
    }

    private double edge(double u, double v) {
        double a = Math.atan2(v, u);
        return 16.4 - Math.max(0, .9 + Math.sin(a * 3 + ph) + .6 * Math.sin(a * 7 - ph)) * (1 - ahead(u, v)) * 1.3;
    }

    private static int corner(double u, double v) {
        return u > 0 ? v > 0 ? 0 : 3 : v > 0 ? 1 : 2;
    }

    @Override
    void plan() {
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            double r = Math.hypot(u, v);
            if (r > edge(u, v)) continue;
            double lift = Math.max(0, Math.min(1, 8.8 - r + .5 * Math.sin(u + v * .7 + ph))), out = Math.max(0, Math.min(1, (r - 7.5) / 2.2)), bump = Math.max(0, 1.5 - ahead(u, v) * 2.1);
            int h = (int) Math.round(lift + swell[corner(u, v)] * Math.min(1, bump) * out);
            p.cell(u, v, h);
            p.step(u, v);
            double g = green(u, 0, v) + (1 - ahead(u, v)) * .22 - (r < 4 ? .3 : 0) + (h < 0 ? .1 : 0);
            p.skin(u, v, r < 2.3 ? METAL : r < 3.6 ? GROWTH : g > .62 || r < 9.6 && Math.min(Math.abs(u), Math.abs(v)) > 1 ? MOSS : g > .48 ? OVER : Math.min(Math.abs(u), Math.abs(v)) < 2 ? PATH : GROUND);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        soften();
        hall();
        trunk();
        ceiling();
        at(Sort.SKYLIGHT, holeU, -2, holeV, 0, 1, 2.2);
        kept();
        dress(9);
        people();
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.hypot(u, v) < 4 ? -1 : 9;
            }
        });
        p.doors();
    }

    /** Whether the wood is there, between the hollow and the bark. */
    private boolean wood(int u, int y, int v) {
        double r = Math.hypot(u, v), out = GIRTH + (y > 6 ? (y - 6) * .35 : 0) + .4 * Math.sin(Math.atan2(v, u) * 5 + ph);
        if (r > out) return false;
        if (y > 8) return true;
        if (r < HOLLOW + (y > 6 ? 6 - y : 0) * .5) return false;
        boolean far = Math.abs(u) > Math.abs(v);
        int side = far ? u > 0 ? 0 : 2 : v > 0 ? 1 : 3, across = Math.min(Math.abs(u), Math.abs(v)), w = gate[side];
        return across > w || y > 5 - across + (w - 1);
    }

    private void hall() {
        for (int u = -20; u <= 20; u++) for (int v = -20; v <= 20; v++) {
            double r = Math.hypot(u, v), e = edge(u, v), a = Math.atan2(v, u);
            if (r > 20.6) continue;
            if (r > e) {
                int bay = Math.floorMod((int) Math.round(a / 6.283 * 28), 28);
                boolean shaft = r < e + 1.1 && bay % 2 == 0 && !door(u, v);
                for (int y = -7; y < 13; y++) {
                    double g = green(u, y, v);
                    put(u, y, v, y < 0 ? GROWTH : shaft ? y == 0 ? PLINTH : y == 5 ? CORNICE : y < 5 ? PILLAR : GROWTH
                            : y > 5 ? g > .46 ? CANOPY : GROWTH : g > .62 ? CANOPY : g > .52 ? GROWTH : g > .46 ? SPLIT : y == 0 ? PLINTH : y == 5 ? CORNICE : SHELL);
                }
            }
        }
    }

    private void ceiling() {
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
            double r = Math.hypot(u, v);
            if (r > edge(u, v) || r < HOLLOW) continue;
            double low = 9.2 - Math.max(0, r - 11) * .35 + (green(u, 20, v) - .5) * 4.5;
            // Over the corner that has sunk, there is nothing left to hold up.
            if (Math.hypot(u - holeU, v - holeV) + Math.sin(u * 1.7 + ph) * .6 < 2.6) continue;
            for (int y = Math.max(6, (int) Math.round(low)); y < 13; y++) if (now(u, y, v) == RoomPlan.AIR) put(u, y, v, green(u * 1.7, y, v * 1.7) > .52 ? CANOPY : GROWTH);
        }
    }

    /** Keeps people and arrows out of a limb, wherever there is enough of it, but never in the way in. */
    private void solid(double[][] path) {
        for (int i = 0; i < path.length - 1; i++) for (int s = 0; s < 3; s++) {
            double t = s / 3., x = path[i][0] + (path[i + 1][0] - path[i][0]) * t, y = path[i][1] + (path[i + 1][1] - path[i][1]) * t, z = path[i][2] + (path[i + 1][2] - path[i][2]) * t, k = path[i][3] * .92 + .1;
            for (int a = (int) Math.floor(x - k); a <= x + k + 1; a++) for (int c = (int) Math.floor(z - k); c <= z + k + 1; c++) for (int b = (int) Math.floor(y - k); b <= y + k; b++) {
                double du = a - x, dy = b + .5 - y, dv = c - z;
                if (du * du + dy * dy + dv * dv > k * k || b < p.h(a, c) || now(a, b, c) != RoomPlan.AIR) continue;
                if (Math.min(Math.abs(a), Math.abs(c)) <= 1 || Math.hypot(a, c) < HOLLOW + .3) continue;
                p.set(a, b, c, RoomPlan.BARRIER);
            }
        }
    }

    private double[][] big(int steps, List<double[]> w) {
        double[][] path = curve(steps, w);
        to(grown(Sort.BOLE, path), 0, .8, 0);
        solid(path);
        return path;
    }

    private static double[] polar(double a, double r, double y, double thick) {
        return new double[]{Math.cos(a) * r, y, Math.sin(a) * r, thick};
    }

    private void trunk() {
        for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) for (int y = Math.max(0, p.h(u, v)); y < 14; y++) {
            if (!wood(u, y, v)) continue;
            double r = Math.hypot(u, v);
            put(u, y, v, r < HOLLOW + 1.2 && y < 9 ? green(u * 2, y, v * 2) > .5 ? SKIN : GROWTH : TRUNK);
        }
        // The stems it is made of stand in the corners, and lean together over the ways in.
        for (int k = 0; k < 4; k++) {
            double mid = Math.PI / 4 + k * Math.PI / 2;
            for (int i = -1; i <= 1; i++) {
                int side = i < 0 ? k : k + 1;
                double room = Math.asin((gate[side & 3] + 1.5) / GIRTH), a = i == 0 ? mid + (rand.nextDouble() - .5) * .2 : i < 0 ? k * Math.PI / 2 + room : (k + 1) * Math.PI / 2 - room, over = i * (.24 + rand.nextDouble() * .1), fat = i == 0 ? 1.25 : .82;
                List<double[]> w = new ArrayList<double[]>();
                w.add(polar(a - over * .3, GIRTH + .5, -.6, fat * 1.35));
                w.add(polar(a, GIRTH - .1, 1.6, fat * 1.05));
                w.add(polar(a + over * .3, GIRTH - .25, 4.0, fat * .92));
                w.add(polar(a + over * 1.4, GIRTH - .1, 6.4, fat));
                w.add(polar(a + over * 2.0, GIRTH + .5, 9.0, fat * 1.1));
                double[][] path = big(26, w);
                if (i != 0) vessel(path, 0, 0, 99);
            }
        }
        // Over each way in, one that goes from side to side.
        for (int d = 0; d < 4; d++) {
            double a = d * Math.PI / 2, s = rand.nextBoolean() ? 1 : -1, high = gate[d] == 2 ? 5.9 : 5.0;
            List<double[]> w = new ArrayList<double[]>();
            w.add(polar(a - s * .85, GIRTH, high - 2.0, .45));
            w.add(polar(a - s * .45, GIRTH + .35, high - .1, .62));
            w.add(polar(a, GIRTH + .45, high + .75, .66));
            w.add(polar(a + s * .5, GIRTH + .35, high + .3, .55));
            w.add(polar(a + s * .9, GIRTH + .1, high - 1.2, .35));
            to(grown(Sort.BOLE, curve(16, w)), 0, .8, 0);
        }
        for (double a : foot) buttress(a);
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 4 * (k / 2 * 2 + 1) + (k % 2 == 0 ? -.42 : .42) + rand.nextDouble() * .1, b = a + (rand.nextDouble() - .5) * .7, r = 9.5 + rand.nextDouble() * 4;
            root(Math.cos(a) * (GIRTH + .3), Math.sin(a) * (GIRTH + .3), Math.cos(b) * r, Math.sin(b) * r, .36, k % 3 == 0);
        }
        at(Sort.HEART, 0, 5.4, 0, 0, 1, 1);
        lit(0, 5, 0, 15);
        lit(1, 2, 1, 15);
        // It gets out by every way there is, and that is most of what there is to see by.
        for (int d = 0; d < 4; d++) {
            int du = d == 0 ? 1 : d == 2 ? -1 : 0, dv = d == 1 ? 1 : d == 3 ? -1 : 0;
            lit(du * 5, 3, dv * 5, 15);
            lit(du * 8, 3, dv * 8, gate[d] == 2 ? 14 : 12);
        }
    }

    /** Out from the trunk over everybody's heads, and down. */
    private void buttress(double a) {
        double lean = (rand.nextDouble() - .5) * .16, reach = 11.3 + rand.nextDouble() * 1.2, fat = .92 + rand.nextDouble() * .3;
        int f = Math.max(-2, Math.min(2, p.h((int) Math.round(Math.cos(a + lean) * reach), (int) Math.round(Math.sin(a + lean) * reach))));
        List<double[]> w = new ArrayList<double[]>();
        w.add(polar(a, 4.2, 9.6, 1.35 * fat));
        w.add(polar(a, 6.0, 8.5, 1.2 * fat));
        w.add(polar(a + lean * .4, 8.0, 7.2, 1.0 * fat));
        w.add(polar(a + lean * .8, reach - 1.6, 5.0, .92 * fat));
        w.add(polar(a + lean, reach - .3, 2.4 + f * .5, 1.0 * fat));
        w.add(polar(a + lean, reach + .5, f + .3, 1.2 * fat));
        w.add(polar(a + lean, reach + 1.7, f - .5, .7 * fat));
        double[][] path = big(34, w);
        vessel(path, 0, 0, 5.5);
        // Two thinner ones have gone up it, and each has gone its own way at the bottom.
        for (int s = -1; s <= 1; s += 2) {
            List<double[]> t = new ArrayList<double[]>();
            t.add(polar(a + s * .1, 5.4, 7.9, .5));
            t.add(polar(a + lean * .5 + s * .12, 8.4, 6.0, .42));
            t.add(polar(a + lean + s * .09, reach - 1.6, 3.4 + f * .4, .40));
            t.add(polar(a + lean + s * .13, reach - .7, f + .9, .42));
            t.add(polar(a + lean + s * .24, reach + .6, f + .15, .34));
            t.add(polar(a + lean + s * .36, reach + 2.2, f - .15, .14));
            to(grown(Sort.LIMB, curve(26, t)), 0, .8, 0);
        }
        double end = a + lean, r0 = reach + .8;
        for (int s = -1; s <= 1; s++) root(Math.cos(end + s * .12) * r0, Math.sin(end + s * .12) * r0, Math.cos(end + s * .34) * (r0 + 3.4), Math.sin(end + s * .34) * (r0 + 3.4), .30, s == 0);
    }

    private void kept() {
        // Its boughs are what holds the roof up. They go out through the walls.
        int n = 11;
        for (int i = 0; i < n; i++) {
            double a = i * 6.283 / n + ph + rand.nextDouble() * .3, bow = (rand.nextDouble() - .5) * .5, fat = .55 + rand.nextDouble() * .35, y = 7.6 + rand.nextDouble() * .8;
            List<double[]> w = new ArrayList<double[]>();
            w.add(polar(a, 4.6, y + .8, fat * 1.3));
            w.add(polar(a + bow * .3, 8, y + .1, fat));
            w.add(polar(a + bow * .7, 11.5, y - .5, fat * .8));
            w.add(polar(a + bow, 15, y - 1.3, fat * .6));
            w.add(polar(a + bow * 1.1, 17.6, y - 1.6, fat * .5));
            to(grown(Sort.BOLE, curve(20, w)), 0, .8, 0);
            for (int s = -1; s <= 1; s += 2) {
                double r = 8.5 + rand.nextDouble() * 3, b = a + bow * .5;
                List<double[]> t = new ArrayList<double[]>();
                t.add(polar(b, r, y - .3, fat * .5));
                t.add(polar(b + s * .12, r + 1.8, y - 1.0, .22));
                t.add(polar(b + s * .22, r + 3.6, y - .7, .15));
                t.add(polar(b + s * .38, r + 5.2, y + .4, .07));
                grown(Sort.LIMB, curve(12, t));
            }
        }
        // Things that were leaning on it.
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2, r = GIRTH + 1.0, y = k % 2 == 0 ? 1.7 + rand.nextDouble() : 2.6 + rand.nextDouble() * 1.4;
            at(Sort.SWALLOWED, Math.cos(a) * r, y, Math.sin(a) * r, Math.cos(a), Math.sin(a), 1.15);
            for (int i = 0; i < 2; i++) {
                double b = a + (i == 0 ? .34 : -.36), high = rand.nextDouble() * 3.5, x = Math.cos(b), z = Math.sin(b);
                if (guests == 0) at(Sort.SHELF, x * (r + .1), .9 + high, z * (r + .1), x, z, 1.6);
                else if (guests == 1) at(Sort.WINDOW, x * (r + .15), 2.4 + high * .8, z * (r + .15), x, z, .62).dead = i + k == 2;
                else {
                    at(Sort.FROND, x * r, 1.4 + high, z * r, x, z, 1.1);
                    at(Sort.VINES, x * (r + .3), 4 + high * .6, z * (r + .3), x, z, 1);
                }
            }
        }
        // Somebody's window. It went up with the tree, and somebody is in.
        for (int d = 0; d < 4; d++) {
            if (gate[d] == 2) continue;
            int du = d == 0 ? 1 : d == 2 ? -1 : 0, dv = d == 1 ? 1 : d == 3 ? -1 : 0;
            at(Sort.WINDOW, du * (GIRTH + 1.05), 5.6, dv * (GIRTH + 1.05), du, dv, .8);
            lit(du * 7, 6, dv * 7, 10);
        }
    }

    /** What is left of the people who came to look. */
    private void people() {
        int bright = rand.nextInt(4);
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            for (int s = -1; s <= 1; s += 2) {
                double b = a + s * .38, e = edge(Math.cos(b) * 16, Math.sin(b) * 16);
                int u = (int) Math.round(Math.cos(b) * (e - 1.2)), v = (int) Math.round(Math.sin(b) * (e - 1.2));
                if (s > 0) stand(Sort.BENCH, u, v, -u, -v);
                else if (k == bright) {
                    if (stand(Sort.LAMP, u, v, -u, -v) != null) lit(u, p.h(u, v) + 2, v, 11);
                } else stand(k % 2 == 0 ? Sort.PLANTER : Sort.CRATES, u, v, -u, -v);
            }
            int u = (int) Math.round(Math.cos(a) * 9), v = (int) Math.round(Math.sin(a) * 9);
            // Lights on the wall of the hall, that the leaves have not got to yet.
            double e = edge(Math.cos(a) * 16, Math.sin(a) * 16);
            at(Sort.SCONCE, Math.cos(a) * (e + .3), 3.6, Math.sin(a) * (e + .3), -Math.cos(a), -Math.sin(a), 1.5);
            lit((int) Math.round(Math.cos(a) * (e - 1.5)), 3, (int) Math.round(Math.sin(a) * (e - 1.5)), 11);
            if (k != bright && stand(Sort.FLYTRAP, u, v, u, v) != null) lit(u, p.h(u, v) + 2, v, 8);
        }
    }
}
