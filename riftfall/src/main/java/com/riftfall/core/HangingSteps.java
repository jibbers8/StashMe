package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A market garden on a slope, brought indoors. The beds climb the whole of one side, and go on up the wall after the floor has stopped.
 * What is grown in them was ordered by nobody, and is watered with sap.
 */
final class HangingSteps extends Grown {
    /** Where the hill comes furthest out, and how far each end of it does. */
    private final double shoulder, left, right;
    /** Which side of the way through the spring is on. */
    private final int side;
    private final double daylight;

    HangingSteps(RoomPlan p, Random rand) {
        super(p, rand);
        side = rand.nextBoolean() ? 1 : -1;
        shoulder = side * (6 + rand.nextDouble() * 4);
        left = 2 + rand.nextDouble() * 3;
        right = 2 + rand.nextDouble() * 3;
        daylight = -side * (3 + rand.nextDouble() * 4);
    }

    /** How far up the slope it is, in blocks from where level ground stops. */
    private double up(double u, double v) {
        double k = Math.abs(u / 16), foot = 5.5 - k * k * (u < 0 ? left + 4 : right + 4) - 4.2 * Math.exp(-(u - shoulder) * (u - shoulder) / 26);
        return v - foot + .9 * Math.sin(u * .55 + ph) + .5 * Math.sin(u * 1.1 - v * .3 - ph);
    }

    /** Where the top bed ends and the hill is only to be looked at. */
    private double back(int u) {
        return 15.4 + .8 * Math.sin(u * .7 + ph);
    }

    private static final double[] UP = {0, 1.7, 3.6, 5.2, 7.4}, DOWN = {-2.6, -3.9, -5.3, -6.6};

    private int raw(double t) {
        int n = 0;
        for (double k : UP) if (t > k) n++;
        for (double k : DOWN) if (t < k) n--;
        return n;
    }

    /** In some places the beds have a wall of two blocks between them, and in others there are steps. */
    private int level(int u, int v) {
        int n = raw(up(u, v));
        // The bank by the way in from the low side, and the steps down from it.
        double quay = Math.max(Math.abs(u + side * 1.5) - 4.5, -v - 16) + Math.max(0, v + 11.4);
        n = Math.max(n, (int) Math.max(-4, Math.min(0, Math.round(-quay))));
        n = Math.min(n, 5);
        // It keeps out of the way of anybody coming in at the sides.
        if (Math.abs(u) > 7) n = Math.min(n, Math.max(0, Math.abs(v) - 2));
        // Out of the cutting that the way through the hill is in, it falls back on both sides.
        if (door(0, 16)) n = Math.min(n, Math.max(0, Math.abs(u) - 2 + Math.max(0, v - 10) * 2));
        if (Math.abs(u) < 3 && door(0, 16)) n = Math.min(n, 0);
        if (Math.sin(u * .48 + ph * 2 + (n > 0 ? 0 : 2.2)) < .15) return n;
        return n > 0 ? n > 4 ? 5 : (n + 1) / 2 * 2 : -((-n + 1) / 2 * 2);
    }

    private static boolean inside(int u, int v) {
        // The corners are cut off, more of one than of the other.
        return u - v < 27 && -u - v < 25;
    }

    @Override
    void plan() {
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            if (!inside(u, v) || v > back(u) && Math.abs(u) > 3) continue;
            int n = level(u, v);
            p.cell(u, v, n);
            p.step(u, v);
            double g = green(u, 0, v);
            int before = v > -16 && inside(u, v - 1) ? level(u, v - 1) : n;
            boolean kerb = n > 0 && before < n - 1, trod = Math.sin(u * .48 + ph * 2 + (n > 0 ? 0 : 2.2)) < -.55;
            p.skin(u, v, kerb ? g < .36 ? METAL : PLINTH : n == -4 ? g > .60 ? MOSS : g > .46 ? OVER : GROUND : n == 0 ? g > .52 ? MOSS : g > .38 ? OVER : PATH : trod ? g > .52 ? MOSS : PATH : MOSS);
            p.top(u, v, 99);
        }
        p.focus(-side * 2, -4);
    }

    @Override
    void grow() {
        soften();
        walls();
        above();
        roof();
        spring();
        water();
        plant();
        dress(20);
        tools();
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return p.h(u, v) == -4 ? 9 : 7;
            }
        });
        p.doors();
    }

    private void walls() {
        for (int u = -20; u <= 20; u++) for (int v = -20; v <= 20; v++) {
            int f = p.h(u, v);
            if (f == RoomPlan.OUT) {
                boolean hill = v > 13 && Math.abs(u) < 17;
                if (hill) continue;
                for (int y = -8; y < under(v) + 2; y++) {
                    double g = green(u, y, v);
                    int along = Math.abs(u) > 16 ? v : u;
                    boolean rib = Math.floorMod(along, 6) == 0;
                    put(u, y, v, y < -3 ? GROWTH : rib && y < under(v) - 1 ? y == -3 ? PLINTH : PILLAR : g > .56 ? CANOPY : g > .47 ? GROWTH : g > .43 ? SPLIT : y == 3 || y == 8 ? CORNICE : SHELL);
                }
            } else {
                // The faces of the beds: what was built, what has been mended, and what is holding it up now.
                int low = f;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (p.h(u + a, v + b) > RoomPlan.OPEN && p.h(u + a, v + b) != RoomPlan.OUT) low = Math.min(low, p.h(u + a, v + b));
                for (int y = low - 1; y < f - 1; y++) {
                    double g = green(u, y * 2, v);
                    put(u, y, v, g > .60 ? CANOPY : g > .50 ? GROWTH : g > .40 ? PLINTH : SHELL);
                }
            }
        }
    }

    /** How high the roof is. It leans on the hill. */
    private static int under(int v) {
        return (int) Math.round(6.4 + (v + 16) * .36);
    }

    /** The beds nobody can get to. */
    private int shelf(int u, int v) {
        double t = v - back(u);
        return (int) Math.round(6 + Math.max(0, Math.floor(t / 1.6)) * 2.5 + .8 * Math.sin(u * .4 - ph));
    }

    private void above() {
        boolean way = door(0, 16);
        for (int u = -20; u <= 20; u++) for (int v = 13; v <= 20; v++) {
            if (p.h(u, v) != RoomPlan.OUT || Math.abs(u) > 16) continue;
            int h = v > 19 ? under(v) + 2 : shelf(u, v);
            for (int y = -8; y < h; y++) {
                double g = green(u, y, v);
                put(u, y, v, y == h - 1 && v < 20 ? MOSS : g > .55 ? CANOPY : g > .42 ? GROWTH : g > .34 ? SPLIT : SHELL);
            }
        }
        if (!way) return;
        lit(-2, 3, 14, 10);
        // Over the way in the hill closes again, and something has been planted on top of it.
        for (int u = -4; u <= 4; u++) for (int v = 12; v <= 16; v++) {
            int f = p.h(u, v);
            if (f == RoomPlan.OUT || f > 3) continue;
            int top = 6 + (v > 14 ? 1 : 0);
            for (int y = 5; y < top; y++) if (now(u, y, v) == RoomPlan.AIR) put(u, y, v, y == top - 1 ? MOSS : GROWTH);
        }
    }

    /** The long hole in the roof, over the top of the hill. */
    private double open(int u, int v) {
        double a = (u - daylight) / 11.5, b = (v - 10.4 + .9 * Math.sin(u * .5 + ph)) / 3.4;
        return 1 - a * a - b * b;
    }

    private void roof() {
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 20; v++) {
            int low = under(v);
            double gone = open(u, v), g = green(u, 30, v);
            boolean rib = Math.floorMod(u, 6) == 0;
            if (gone > 0 && !rib) continue;
            if (rib) low--;
            else if (g > .55) low--;
            for (int y = low; y < under(v) + 2; y++) if (now(u, y, v) == RoomPlan.AIR) put(u, y, v, rib && y == low ? METAL : gone > -.35 ? GROWTH : g > .44 ? CANOPY : VAULT);
        }
        for (int k = -1; k <= 1; k++) at(Sort.SKYLIGHT, daylight + k * 5.5, 0, 9, 0, 1, 2.4);
        // Held up by one limb after another, from the foot of the low wall to the top of the hill.
        for (int k = -2; k <= 2; k++) {
            double u = k * 6 + .3, lean = rand.nextDouble() - .5;
            List<double[]> w = new ArrayList<double[]>();
            w.add(new double[]{u + lean, -4.4, -14.2, .55});
            w.add(new double[]{u + lean * .5, -1.5, -14.9, .42});
            w.add(new double[]{u, 3.5, -15.0, .36});
            w.add(new double[]{u, 5.7, -12.6, .38});
            w.add(new double[]{u + lean, 8.0, -5, .36});
            w.add(new double[]{u - lean, 11.4, 4.5, .32});
            w.add(new double[]{u, 14.6, 13, .36});
            w.add(new double[]{u, 15.0, 18, .5});
            if (door(0, -16) && Math.abs(u) < 5) for (int i = 0; i < 3; i++) w.get(i)[0] = u + (u < 0 ? -4 : 4);
            to(grown(k % 2 == 0 ? Sort.BOLE : Sort.LIMB, curve(40, w)), u, .8, 0);
        }
    }

    private double gu, gv;

    /** The gourd stands at the top, on the wide side, and everything comes out of it. */
    private void spring() {
        gu = side * 9.5;
        gv = 14.6;
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 6; v++) {
            int a = (int) Math.round(gu) + u, b = (int) Math.round(gv) + v;
            // Room for it in the wall, and a shelf for it to sit on.
            if (Math.hypot(u, v) > 3.3 || b > 19) continue;
            for (int y = 6; y < 13; y++) if (now(a, y, b) != RoomPlan.AIR) put(a, y, b, RoomPlan.AIR);
            if (b >= 14 && p.h(a, b) == RoomPlan.OUT) put(a, 5, b, GROWTH);
        }
        at(Sort.GOURD, gu, 7.1, gv, 0, -1, 1.2);
        for (int v = -2; v <= 1; v++) for (int u = -2; u <= 2; u++) for (int y = 7; y < 11; y++) if (now((int) gu + u, y, (int) gv + v) == RoomPlan.AIR) put((int) gu + u, y, (int) gv + v, RoomPlan.BARRIER);
        lit((int) gu, 7, (int) gv - 3, 14);
        lit((int) gu, 6, (int) gv - 3, 14);
    }

    /** How far in the edge of a bed is, at one place along it. */
    private double rim(double u, int level) {
        for (double v = -12; v < 17; v += .25) if (p.h((int) Math.round(u), (int) Math.round(v)) >= level && p.h((int) Math.round(u), (int) Math.round(v)) != RoomPlan.OUT) return v;
        return 17;
    }

    /** From side to side along one bed after another, and over the edge at the end of each. */
    private void water() {
        List<double[]> w = new ArrayList<double[]>();
        double u = gu, to = side * 14;
        w.add(new double[]{gu, 5.55, gv - 1.1, .22});
        w.add(new double[]{gu, 5, gv - 1.7, .22});
        int level = 5, way = 1;
        // Never as far out as the ways in at the sides.
        double near = side * 2.2, far = side * 10;
        while (level > -4) {
            // Along the bed as far as it goes this time.
            double end = way > 0 ? near + side * rand.nextDouble() * 2 : far - side * rand.nextDouble() * 3;
            double v = 0;
            for (double x = u; side * way * (x - end) > 0; x -= side * way * .7) {
                v = rim(x, level) + .75;
                w.add(new double[]{x, p.h((int) Math.round(x), (int) Math.round(v)), v, .19});
                u = x;
            }
            v = w.get(w.size() - 1)[2];
            int f = level;
            while (f >= level && v > -12) {
                v -= .25;
                f = p.h((int) Math.round(u), (int) Math.round(v));
            }
            if (f < -8 || f >= level) break;
            w.add(new double[]{u, level, v + .3, .19});
            w.add(new double[]{u, f, v - .1, .19});
            level = f;
            way = -way;
        }
        lay(w);
        // What is left goes across the floor to a drain, and nobody knows whose.
        double[] e = w.get(w.size() - 1);
        List<double[]> q = new ArrayList<double[]>();
        double v1 = -9 - rand.nextDouble() * 2, u1 = side * 9;
        for (int i = 0; i <= 12; i++) {
            double t = i / 12., x = e[0] + (u1 - e[0]) * t, v = e[2] + (v1 - e[2]) * t + Math.sin(t * 6.3) * .8;
            q.add(new double[]{x, p.h((int) Math.round(x), (int) Math.round(v)), v, .19});
        }
        lay(q);
    }

    private void lay(List<double[]> w) {
        // In pieces, so that each is lit and drawn with the ground it lies on.
        for (int i = 0; i < w.size() - 1; i += 6) {
            int n = Math.min(w.size(), i + 7) - i;
            double[][] path = new double[n][];
            for (int k = 0; k < n; k++) path[k] = w.get(i + k);
            boolean dry = false;
            for (double[] k : path) dry |= k[1] < -20;
            if (dry || n < 2) continue;
            grown(Sort.CHANNEL, path);
            for (double[] k : path) wet[(int) Math.round(k[0]) + 24][(int) Math.round(k[2]) + 24] = true;
            double[] m = path[n / 2];
            lit((int) Math.round(m[0]), (int) m[1] + 1, (int) Math.round(m[2]), 11);
        }
    }

    private final boolean[][] wet = new boolean[48][48];

    /** One crop to a stretch of bed, in rows, the way it was drawn. */
    private void plant() {
        int[] order = {0, 1, 2, 3, 4, 5};
        for (int i = 5; i > 0; i--) {
            int j = rand.nextInt(i + 1), t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        int eyes = 0;
        for (int u = -16; u <= 16; u++) for (int v = -13; v <= 19; v++) {
            int f = p.h(u, v);
            boolean high = f == RoomPlan.OUT && v > 13 && Math.abs(u) < 17;
            if (f == RoomPlan.OUT && !high) continue;
            if (high) {
                f = shelf(u, v);
                if (now(u, f - 1, v) != MOSS || now(u, f, v) != RoomPlan.AIR || Math.hypot(u - gu, v - gv) < 3.5) continue;
            } else if (f < 1 && (f > -1 || f < -3 || rand.nextInt(3) > 0) || !ground(u, v) || wet[u + 24][v + 24] || p.busy(u, v) || p.h(u, v - 1) < f && rand.nextInt(3) > 0) continue;
            int patch = Math.floorMod((int) Math.floor((u + 40 + f * 3) / 7.), 6), crop = order[Math.floorMod(patch + f * 2, 6)];
            // Every other row, or there would be nowhere to put a foot.
            if (!high && Math.floorMod(u + f, 3) == 0 && crop != 1) continue;
            if (crop == 0 || high && crop == 5) at(Sort.CORN, u, f, v, 0, -1, high ? 1.15 : 1);
            else if (crop == 1) {
                boolean dead = rand.nextInt(6) == 0;
                at(Sort.BULBS, u, f, v, 0, -1, high ? 1.3 : 1).dead = dead;
                if (!dead && Math.floorMod(u, 3) == 0 && now(u, f + 1, v) == RoomPlan.AIR) lit(u, f + 1, v, 12);
            } else if (crop == 2 && !high) {
                if (Math.floorMod(u + v, 2) == 0 && eyes++ < 9) at(Sort.CABBAGE, u, f, v, 0, -1, 1);
                else at(Sort.GRASS, u, f, v);
            } else if (crop == 3) {
                if (high || Math.floorMod(u * 5 + v, 4) != 0) at(rand.nextInt(3) == 0 ? Sort.FROND : Sort.FERN, u, f, v, 0, -1, .8);
                else if (p.clear(u, v, 1)) stand(Sort.MARROW, u, v, 0, -1);
            } else if (crop == 4 && !high && Math.floorMod(u * 3 + v, 5) == 0 && p.clear(u, v, 1)) stand(Sort.CANES, u, v, 0, -1);
            else if (crop == 5) at(rand.nextInt(4) == 0 ? Sort.FERN : Sort.CORN, u, f, v, 0, -1, .8);
            else at(rand.nextInt(3) == 0 ? Sort.BLOOM : Sort.GRASS, u, f, v);
        }
        // Over the edges.
        for (int u = -16; u <= 16; u++) for (int v = -12; v <= 16; v++) {
            int f = p.h(u, v), g = p.h(u, v - 1);
            if (f == RoomPlan.OUT || g == RoomPlan.OUT || f - g < 2 || door(u, v) || rand.nextInt(3) == 0) continue;
            at(Sort.IVY, u, f, v - .5, 0, -1, 1);
        }
    }

    /** At the bottom, where the work was done from. */
    private void tools() {
        int[][] spots = {{12, -9}, {-12, -8}, {9, -12}, {-8, -12}, {6, -7}, {-7, -4}, {13, -5}, {-13, -4}};
        int n = 0;
        for (int[] s : spots) {
            int u = s[0] + rand.nextInt(3) - 1, v = s[1] + rand.nextInt(3) - 1;
            Sort t = n == 0 ? Sort.SCARECROW : n == 1 ? Sort.CRATES : n == 2 ? Sort.LAMP : n == 3 ? Sort.CRATES : n == 4 ? Sort.MARROW : n == 5 ? Sort.CANES : Sort.FLYTRAP;
            n++;
            if (stand(t, u, v, -Math.signum(u), 1) == null) continue;
            if (t == Sort.LAMP || t == Sort.FLYTRAP) lit(u, p.h(u, v) + 2, v, t == Sort.LAMP ? 14 : 9);
        }
        int u = -side * 8;
        for (int v = 15; v > 5; v--) if (p.h(u, v) > 2 && stand(Sort.FLYTRAP, u, v, 0, -1) != null) break;
        for (int s = -1; s <= 1; s += 2) if (p.h(s * 8, -8) < 0 && now(s * 8, p.h(s * 8, -8) + 2, -8) == RoomPlan.AIR) lit(s * 8, p.h(s * 8, -8) + 2, -8, 9);
        // Flats, with a view of the hill. Most of them are let.
        boolean way = door(0, -16);
        for (int k = -3; k <= 3; k++) for (int y = 0; y < 2; y++) {
            if (Math.abs(k) == 3 && p.h(k * 3, -16) == RoomPlan.OUT || way && Math.abs(k) < 2) continue;
            Prop w = at(Sort.WINDOW, k * 3, -.4 + y * 3.4, -16.4, 0, 1, 1);
            w.dead = rand.nextInt(4) == 0;
            if (!w.dead && y == 1 && (k & 1) == 0) lit(k * 3, 3, -14, 11);
        }
    }
}
