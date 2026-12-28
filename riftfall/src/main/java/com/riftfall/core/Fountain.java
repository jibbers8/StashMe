package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A glasshouse, quite round, with a drinking fountain in the middle that flowers pour out for you. Everybody is looked after here. Something
 * outside keeps coming up to the glass to see that they are.
 */
final class Fountain extends Grown {
    /** Radius and height of each ring of glazing bars, from the sill to the lantern. */
    private static final double[][] RINGS = {{9.1, 1}, {9.1, 5.4}, {7.9, 8.3}, {5.6, 10.6}, {2.7, 12.1}, {2.3, 13.7}, {0, 14.6}};
    private static final double SLICE = Math.PI / 6;

    Fountain(RoomPlan p, Random rand) {
        super(p, rand);
    }

    /** The causeways across the water, and on out to the doors. */
    private static boolean way(int u, int v) {
        return Math.min(Math.abs(u), Math.abs(v)) < 2;
    }

    private static boolean bed(int u, int v) {
        double r = Math.hypot(u, v);
        return r > 7.6 && r < 10.4 && Math.min(Math.abs(u), Math.abs(v)) > 2;
    }

    private static boolean pool(int u, int v) {
        double r = Math.hypot(u, v);
        return r > 2.3 && r < 6.35 && !way(u, v);
    }

    @Override
    void plan() {
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            double r = Math.hypot(u, v);
            if (r > 10.4 && !way(u, v)) continue;
            p.cell(u, v, pool(u, v) ? -1 : 0);
            p.skin(u, v, pool(u, v) ? METAL : bed(u, v) ? MOSS : r < 2.4 ? PATH : way(u, v) ? green(u, 5, v) > .60 ? OVER : PATH : green(u, 0, v) > .40 ? MOSS : OVER);
            if (pool(u, v) && Math.abs(u) == 4 && Math.abs(v) == 4) p.step(u, v);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        outside();
        glass();
        water();
        beds();
        dress(1);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return way(u, v) || Math.hypot(u, v) < 3 ? -1 : 9;
            }
        });
        p.doors();
    }

    private void outside() {
        for (int u = -14; u <= 14; u++) for (int v = -14; v <= 14; v++) {
            double r = Math.hypot(u, v);
            for (int y = -4; y < 18; y++) {
                // Far enough back from the glass to be only a shade on it.
                double skin = y < 6 ? r - 10.4 : Math.hypot(r, (y - 5) * 1.05) - 10.6;
                if (skin < 0 || skin > 3.2 || y < 0 && r > 13 || p.h(u, v) != RoomPlan.OUT && y < 5) continue;
                double g = green(u, y, v);
                put(u, y, v, g > .44 ? CANOPY : g < .30 ? TRUNK : GROWTH);
            }
        }
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            if (!bed(u, v)) continue;
            put(u, 0, v, Math.hypot(u, v) < 8.7 ? PLINTH : MOSS);
            for (int y = 1; y < 5; y++) put(u, y, v, RoomPlan.BARRIER);
        }
    }

    private static double[] on(int ring, double slice) {
        double a = slice * SLICE;
        return new double[]{Math.cos(a) * RINGS[ring][0], RINGS[ring][1], Math.sin(a) * RINGS[ring][0], 0};
    }

    private void glass() {
        for (int k = 0; k < 12; k++) {
            for (int i = 0; i < RINGS.length - 1; i++) {
                if (i == 0 && k % 3 == 0) continue;
                grown(Sort.GLAZE, new double[][]{on(i, k - .5), on(i, k + .5), on(i + 1, k + .5), on(i + 1, k - .5)}).dead = i < 2;
            }
            // Nobody has ever had to put a glazing bar in. They come up, and find each other.
            List<double[]> w = new ArrayList<double[]>();
            double lean = (rand.nextDouble() - .5) * .3, fat = .85 + rand.nextDouble() * .4;
            double[] foot = on(0, k + .5);
            w.add(new double[]{foot[0] * .97, .4, foot[2] * .97, .36 * fat});
            for (int i = 0; i < 5; i++) {
                double[] c = on(i, k + .5 + (i > 0 && i < 4 ? lean * .25 : 0));
                w.add(new double[]{c[0] * .985, c[1] + (i == 0 ? .6 : 0), c[2] * .985, (.27 - i * .035) * fat});
            }
            double[][] path = curve(24, w);
            grown(Sort.LIMB, path);
            if (rand.nextInt(4) == 0) vessel(path, 0, 0, 5);
        }
        for (int k = 0; k < 10; k++) {
            double[] c = on(1 + rand.nextInt(3), k * 1.2 + rand.nextDouble() * .5);
            at(Sort.DROOP, c[0] * .97, c[1] - .1, c[2] * .97);
        }
        int[] q = {1, 2, 4, 5, 7, 8, 10, 11};
        int look = q[rand.nextInt(q.length)];
        double[] c = on(0, look);
        at(Sort.PEEPER, c[0] * .957, 3.4, c[2] * .957, -c[0], -c[2], 1);
        at(Sort.SKYLIGHT, 1.2, 0, 1.2, 0, 1, 3.4);
        for (int u = -6; u <= 6; u += 6) for (int v = -6; v <= 6; v += 6) lit(u, 7, v, 15);
        lit(0, 11, 0, 15);
        for (int u = -7; u <= 7; u += 7) for (int v = -7; v <= 7; v += 7) if (u != 0 || v != 0) lit(u * (u * v == 0 ? 1 : 5) / (u * v == 0 ? 1 : 7), 3, v * (u * v == 0 ? 1 : 5) / (u * v == 0 ? 1 : 7), 15);
    }

    private void water() {
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            if (!pool(u, v) || now(u, -1, v) != RoomPlan.AIR) continue;
            put(u, -1, v, RoomPlan.SHALLOW);
            if (rand.nextInt(4) == 0) at(Sort.LILY, u + rand.nextDouble() * .4 - .2, -.83, v + rand.nextDouble() * .4 - .2, Math.cos(u), Math.sin(u), .8);
        }
        for (int u = -3; u <= 3; u += 6) for (int v = -3; v <= 3; v += 6) lit(u, 0, v, 15);
        // Three cups, one emptying into the next, and the last of them into yours.
        double turn = Math.PI / 4 + rand.nextInt(4) * Math.PI / 2, c = Math.cos(turn), s = Math.sin(turn);
        at(Sort.POURER, 0, 0, 0, c, s, 1);
        double[][] lips = {{-.75, 5.05, 3.95}, {.62, 3.85, 2.75}, {0, 2.62, 1.02}};
        for (double[] l : lips) to(at(Sort.FALL, c * l[0], l[1], s * l[0], -s, c, .26), c * l[0], l[2], s * l[0]);
    }

    private void beds() {
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            double r = Math.hypot(u, v);
            if (!bed(u, v) || r > 9.2) continue;
            int k = rand.nextInt(10);
            double x = u + rand.nextDouble() * .4 - .2, z = v + rand.nextDouble() * .4 - .2, a = Math.atan2(-v, -u) + rand.nextDouble() - .5;
            at(k < 6 ? Sort.POSY : k < 8 ? Sort.DAISY : k == 8 ? Sort.FERN : Sort.SHRUB, x, 1, z, Math.cos(a), Math.sin(a), .85 + rand.nextDouble() * .4);
        }
        int[][] corner = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        int first = rand.nextInt(4);
        stand(Sort.BENCH, corner[first][0] * 5, corner[first][1] * 5, -corner[first][0], -corner[first][1]);
        stand(Sort.BENCH, corner[(first + 3) % 4][0] * 5, corner[(first + 3) % 4][1] * 5, -corner[(first + 3) % 4][0], -corner[(first + 3) % 4][1]);
        int[] n = corner[(first + 1) % 4];
        String[] said = {"DRINK UP.|WE PUT|EVERYTHING|IN IT", "YOU LOOK|BETTER|THAN MOST", "PLEASE REST.|WE INSIST", "IT IS ONLY|WATER NOW"};
        Prop b = at(Sort.PLACARD, n[0] * 5.35, 1.5, n[1] * 5.35, -n[0], -n[1], .62);
        b.words = said[rand.nextInt(said.length)];
    }
}
