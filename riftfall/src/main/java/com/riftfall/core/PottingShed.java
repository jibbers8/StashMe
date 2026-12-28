package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Repairs. Nothing is thrown away here: it is potted, and given time. A glass roof leans over the lot, mostly to keep the cuttings warm. */
final class PottingShed extends Grown {
    /** How far it is to the walls. */
    private static final int L = 7, W = 6;
    /** Where the ridge is, how steep the roof is, and how high it starts. */
    private final int ridge;
    private static final double FALL = .56, TOP = 9.6;
    /** What is in each corner, and which piece of the roof has something growing in through it. */
    private final int[] corner = new int[4];
    private final int burst;

    PottingShed(RoomPlan p, Random rand) {
        super(p, rand);
        ridge = (rand.nextBoolean() ? 1 : -1) * (1 + rand.nextInt(2));
        for (int i = 0; i < 4; i++) {
            int j = rand.nextInt(i + 1);
            corner[i] = corner[j];
            corner[j] = i;
        }
        burst = rand.nextInt(4);
    }

    private static double roof(double v, int ridge) {
        return TOP - Math.abs(v - ridge) * FALL;
    }

    @Override
    void plan() {
        for (int u = -L; u <= L; u++) for (int v = -W; v <= W; v++) {
            p.cell(u, v, 0);
            double g = green(u, 0, v);
            int a = Math.min(Math.abs(u), Math.abs(v)), b = Math.max(Math.abs(u), Math.abs(v));
            p.skin(u, v, b < 2 ? METAL : a < 2 ? PATH : g > .54 ? MOSS : g > .42 ? OVER : GROUND);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        walls();
        glass();
        for (int k = 0; k < 4; k++) station(corner[k], k == 0 || k == 3 ? 1 : -1, k < 2 ? 1 : -1);
        lit(0, 4, 0, 11);
        dress(9);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.max(Math.abs(u), Math.abs(v)) < 2 ? -1 : 9;
            }
        });
        p.doors();
    }

    private void walls() {
        for (int u = -L - 3; u <= L + 3; u++) for (int v = -W - 3; v <= W + 3; v++) {
            if (Math.abs(u) <= L && Math.abs(v) <= W) continue;
            boolean post = Math.abs(v) == W + 1 && Math.floorMod(u, 4) == 0 || Math.abs(u) == L + 1 && Math.abs(v) == W;
            for (int y = -4; y < 14; y++) {
                double g = green(u, y, v);
                put(u, y, v, y < 0 ? GROWTH : post ? y == 0 ? PLINTH : GROWTH : y == 0 ? PLINTH : y < 4 ? g > .78 ? CANOPY : g > .62 ? GROWTH : g > .46 ? SPLIT : SHELL : y == 4 ? g > .60 ? GROWTH : METAL : g > .66 ? CANOPY : g > .44 ? GROWTH : METAL);
            }
        }
    }

    private void glass() {
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 4; i++) for (int row = 0; row < 4; row++) {
            double u = -6 + i * 4, d = 1.45 + row * 2.9, v = ridge + side * d;
            if (Math.abs(v) > W + 1.8) continue;
            boolean open = (side > 0 ? 0 : 2) + (i > 1 ? 1 : 0) == burst && row == 1;
            Prop q = at(Sort.GLAZING, u, roof(v, ridge), v, 0, side, 1.333);
            q.dead = open || rand.nextInt(7) == 0;
            if (open && i % 3 == 0) burst(u, v, side);
            // Leaves have come down on it, year on year.
            boolean deep = !open && rand.nextInt(5) < 3;
            for (int a = -2; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int x = (int) Math.round(u + a + .5), z = (int) Math.round(v + b), y = (int) Math.ceil(roof(z, ridge) + .1);
                if (Math.abs(x) > L || Math.abs(z) > W) continue;
                put(x, y, z, deep && green(x * 1.5, y, z * 1.5) > .42 ? CANOPY : RoomPlan.BARRIER);
            }
        }
        // Its ribs were put up as sticks. They have filled out since, and met.
        for (int i = -2; i <= 2; i++) for (int side = -1; side <= 1; side += 2) {
            double u = i * 4 + (rand.nextDouble() - .5) * .3, foot = side * (W + .7), k = .24 + rand.nextDouble() * .08;
            List<double[]> w = new ArrayList<double[]>();
            w.add(new double[]{u, 2.6, foot, k * 1.2});
            w.add(new double[]{u, roof(foot, ridge) - .9, foot - side * .4, k * 1.1});
            w.add(new double[]{u, roof(foot - side * 2, ridge) - .45, foot - side * 2, k});
            w.add(new double[]{u, roof(ridge + side * 3, ridge) - .4, ridge + side * 3, k * .9});
            w.add(new double[]{u, TOP - .55, ridge - side * .3, k * .9});
            double[][] path = curve(18, w);
            to(grown(Sort.LIMB, path), 0, .8, 0);
            if ((i + side & 1) == 0) vessel(path, 0, 0, 6);
        }
        List<double[]> w = new ArrayList<double[]>();
        for (int i = 0; i < 6; i++) w.add(new double[]{-8.5 + i * 3.4, TOP - .5 + .12 * Math.sin(i * 2 + ph), ridge + .2 * Math.sin(i * 1.7 + ph), .34});
        to(grown(Sort.LIMB, curve(24, w)), 0, .8, 0);
    }

    /** It wanted to be repaired as well. */
    private void burst(double u, double v, int side) {
        List<double[]> w = new ArrayList<double[]>();
        double s = u > 0 ? -1 : 1, y = roof(v, ridge);
        w.add(new double[]{u - s, y + 3.5, v + side, .62});
        w.add(new double[]{u, y + .4, v, .5});
        w.add(new double[]{u + s * .6, y - 1.8, v - side * .3, .36});
        w.add(new double[]{u + s * 2, y - 2.9, v - side * .2, .22});
        w.add(new double[]{u + s * 3.2, y - 2.5, v - side * .8, .08});
        double[][] path = curve(18, w);
        to(grown(Sort.BOLE, path), 0, .8, 0);
        for (int i = 9; i < 18; i += 2) at(Sort.VINES, path[i][0], path[i][1], path[i][2], 0, 1, .8);
        at(Sort.SKYLIGHT, u, 0, v, 0, 1, 1.5);
    }

    /** Three cells of floor along a wall, for one thing as long as they are. */
    private boolean along(Sort s, int u, int v, int du, int dv) {
        for (int i = -1; i <= 1; i++) if (p.busy(u + (du == 0 ? i : 0), v + (du == 0 ? 0 : i)) || !p.clear(u + (du == 0 ? i : 0), v + (du == 0 ? 0 : i), 0)) return false;
        for (int i = -1; i <= 1; i++) {
            int a = u + (du == 0 ? i : 0), b = v + (du == 0 ? 0 : i);
            p.set(a, 0, b, RoomPlan.BARRIER);
            p.prop(s, a, 0, b, 0, 1);
            p.props.remove(p.props.size() - 1);
        }
        at(s, u, 0, v, du, dv, 1);
        return true;
    }

    private void station(int kind, int su, int sv) {
        if (kind == 0) {
            // The bench, and the light it is done by.
            along(Sort.WORKBENCH, su * 5, sv * W, 0, -sv);
            at(Sort.GRAFTER, su * 5, 1, sv * (W + .05), 0, -sv, 1);
            at(Sort.PEGBOARD, su * (L + .5), 2.7, sv * 4.4, -su, 0, 1);
            stand(Sort.POTS, su * L, sv * 3, -su, 0);
            stand(Sort.PATIENT, su * L, sv * 5, -su, -sv);
            at(Sort.SCONCE, su * 6.8, 3.1, sv * (W + .5), 0, -sv, 1.3);
            at(Sort.SCONCE, su * 3.2, 3.3, sv * (W + .5), 0, -sv, 1.3);
            lit(su * 5, 3, sv * 5, 15);
        } else if (kind == 1) {
            // The ward.
            stand(Sort.PATIENT, su * L, sv * 3, -su, 0);
            stand(Sort.PATIENT, su * L, sv * 5, -su, -sv);
            stand(Sort.PATIENT, su * 6, sv * W, 0, -sv);
            stand(Sort.PATIENT, su * 4, sv * W, 0, -sv);
            stand(Sort.PATIENT, su * 3, sv * 4, -su, -sv);
            stand(Sort.POTS, su * 3, sv * W, 0, -sv);
            at(Sort.RACK, su * 5, 3.0, sv * (W + .5), 0, -sv, 1);
            lit(su * 7, 1, sv * 5, 9);
        } else if (kind == 2) {
            along(Sort.NURSERY, su * 5, sv * W, 0, -sv);
            along(Sort.NURSERY, su * L, sv * 4, -su, 0);
            stand(Sort.POTS, su * L, sv * W, -su, -sv);
            at(Sort.RACK, su * (L + .5), 3.1, sv * 4.4, -su, 0, 1);
            at(Sort.BASKET, su * 5.5, 4.0, sv * 4.6, 0, 1, 1);
            lit(su * 6, 3, sv * 5, 8);
        } else {
            // Those who are only waiting to be seen.
            stand(Sort.BENCH, su * 5, sv * W, 0, -sv);
            stand(Sort.PATIENT, su * 3, sv * W, 0, -sv);
            stand(Sort.CRATES, su * L, sv * W, -su, -sv);
            stand(Sort.PATIENT, su * L, sv * 4, -su, 0);
            stand(Sort.POTS, su * L, sv * 5, -su, 0);
            stand(Sort.PLANTER, su * L, sv * 3, -su, 0);
            at(Sort.PEGBOARD, su * 5, 2.6, sv * (W + .5), 0, -sv, 1);
            at(Sort.RACK, su * (L + .5), 2.8, sv * 4.4, -su, 0, 1);
            lit(su * 6, 3, sv * 5, 7);
        }
        at(Sort.BASKET, su * (3.4 + rand.nextDouble()), 4.2 + rand.nextDouble() * .7, sv * (3.2 + rand.nextDouble()), 0, 1, 1);
        root(su * (L + .6), sv * (W - .5), su * 3.4, sv * (3 + rand.nextDouble() * 2), .22, (su + sv & 2) == 0);
    }
}
