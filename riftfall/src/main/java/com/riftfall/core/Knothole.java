package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The inside of a wall that turned out to be hollow, and to have somebody living in it. */
final class Knothole extends Grown {
    /** How much of each corner the wall has kept, and what has been made of the rest of it. */
    private final int[] cut = new int[4], use = new int[4];
    /** Its ribs go over from side to side one way or the other. */
    private final boolean turned;

    Knothole(RoomPlan p, Random rand) {
        super(p, rand);
        for (int i = 0; i < 4; i++) {
            cut[i] = 9 + rand.nextInt(2);
            int j = rand.nextInt(i + 1);
            use[i] = use[j];
            use[j] = i;
        }
        turned = rand.nextBoolean();
    }

    private boolean inside(int u, int v) {
        return Math.abs(u) <= 6 && Math.abs(v) <= 6 && Math.abs(u) + Math.abs(v) <= cut[u > 0 ? v > 0 ? 0 : 3 : v > 0 ? 1 : 2];
    }

    private double roof(double u, double v) {
        double a = turned ? u : v, b = turned ? v : u;
        return 5.5 - a * a * .045 - Math.abs(b) * .08 + .5 * Math.sin(b * .8 + ph);
    }

    @Override
    void plan() {
        for (int u = -6; u <= 6; u++) for (int v = -6; v <= 6; v++) {
            if (!inside(u, v)) continue;
            p.cell(u, v, 0);
            double g = green(u * 1.6, 0, v * 1.6);
            p.skin(u, v, Math.max(Math.abs(u), Math.abs(v)) < 2 ? METAL : g > .58 ? MOSS : g > .44 ? SKIN : GROWTH);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        shell();
        ribs();
        for (int k = 0; k < 4; k++) nook(use[k], k == 0 || k == 3 ? 1 : -1, k < 2 ? 1 : -1);
        lights();
        dress(7);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return p.skinOf(u, v) == MOSS ? 9 : -1;
            }
        });
        p.doors();
    }

    private void shell() {
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            boolean in = inside(u, v);
            for (int y = in ? (int) Math.round(roof(u, v)) : -4; y < 11; y++) {
                double g = green(u * 1.3, y * 1.3, v * 1.3);
                // On this side nobody bothered with a facing: it is the backs of things, and what they are stuck to.
                put(u, y, v, y < 0 ? GROWTH : in ? g > .46 ? SKIN : GROWTH : g > .55 ? SKIN : g > .40 ? GROWTH : g > .33 ? SPLIT : METAL);
            }
        }
    }

    private void ribs() {
        for (int i = -2; i <= 2; i++) for (int side = -1; side <= 1; side += 2) {
            double b = i * 2.7 + (rand.nextDouble() - .5) * .5, k = .20 + rand.nextDouble() * .08, foot = Math.abs(i) == 2 ? 4.6 : 6.4;
            if (i == 0) foot = 6.6;
            List<double[]> w = new ArrayList<double[]>();
            double[][] at = {{foot, i == 0 ? 4.2 : 0, k * 1.5}, {foot - .1, i == 0 ? 4.6 : 2.4, k * 1.1}, {foot * .86, 3.9, k}, {foot * .5, 4.75, k * .9}, {-.3, 5.15, k * .8}};
            for (double[] a : at) w.add(turned ? new double[]{side * a[0], a[1], b, a[2]} : new double[]{b, a[1], side * a[0], a[2]});
            double[][] path = curve(16, w);
            to(grown(Sort.LIMB, path), 0, .8, 0);
            if (i % 2 == 0) vessel(path, 0, 0, 4);
        }
        List<double[]> w = new ArrayList<double[]>();
        for (int i = 0; i < 5; i++) {
            double b = -7 + i * 3.5, y = 5.0 + .15 * Math.sin(i * 2 + ph);
            w.add(turned ? new double[]{.2 * Math.sin(i * 2), y, b, .42} : new double[]{b, y, .2 * Math.sin(i * 2), .42});
        }
        to(grown(Sort.BOLE, curve(20, w)), 0, .8, 0);
    }

    /** Nobody may walk through it, and nothing else may be put there. */
    private void taken(int u, int v) {
        if (p.busy(u, v) || !p.clear(u, v, 0)) return;
        p.set(u, 0, v, RoomPlan.BARRIER);
        p.prop(Sort.CRATES, u, 0, v, 0, 1);
        p.props.remove(p.props.size() - 1);
    }

    private void nook(int kind, int su, int sv) {
        if (kind == 0) {
            // Bed.
            at(Sort.HAMMOCK, su * 4.2, .42, sv * 4.2, -su, -sv, 1.12);
            taken(su * 4, sv * 4);
            taken(su * 3, sv * 5);
            taken(su * 5, sv * 3);
            taken(su * 5, sv * 4);
            taken(su * 4, sv * 5);
            at(Sort.RACK, su * 6.5, 2.7, sv * 3.2, -su, 0, .8);
            at(Sort.SLIPPERS, su * 3.1, 0, sv * 3.1, -su, -sv, 1);
            lit(su * 3, 3, sv * 3, 13);
        } else if (kind == 1) {
            stand(Sort.GALLEY, su * 4, sv * 4, -su, -sv);
            at(Sort.COAT, su * 6.45, 2.6, sv * 3.2, -su, 0, 1);
            at(Sort.PIPE, su * 3.1, 0, sv * 6.45, 0, -sv, 1);
            to(p.props.get(p.props.size() - 1), su * 3.1, 5, sv * 6.45);
            stand(Sort.POTS, su * 5, sv * 4, -su, 0);
            stand(Sort.BENCH, su * 3, sv * 5, 0, -sv);
            lit(su * 4, 2, sv * 3, 15);
        } else if (kind == 2) {
            // Where the light gets in, and what was put there to have it.
            stand(Sort.HOUSEPLANT, su * 4, sv * 4, -su, -sv);
            at(Sort.SKYLIGHT, su * 4, 0, sv * 4, 0, 1, .7);
            for (int y = 3; y < 11; y++) put(su * 4, y, sv * 4, RoomPlan.AIR);
            at(Sort.DAYS, su * 3.3, 2.2, sv * 6.45, 0, -sv, .9);
            stand(Sort.CRATES, su * 5, sv * 3, -su, 0);
            stand(Sort.POTS, su * 3, sv * 5, 0, -sv);
            at(Sort.RACK, su * 6.5, 2.6, sv * 3.1, -su, 0, .8);
            lit(su * 4, 2, sv * 4, 11);
        } else {
            // This is what is on the other side of a shutter.
            double[][] eyes = {{6.4, 3.3, 3.1}, {3.2, 2.2, 6.4}, {3.8, 3.9, 6.3}, {6.4, 1.6, 3.7}};
            for (double[] e : eyes) {
                boolean on = e[0] > 6;
                at(Sort.LOOKER, su * e[0], e[1], sv * e[2], on ? -su : 0, on ? 0 : -sv, .8 + rand.nextDouble() * .4);
            }
            at(Sort.LOOKER, su * 5.0, 2.7, sv * 5.0, -su, -sv, 1.5);
            stand(Sort.CRATES, su * 4, sv * 4, -su, -sv);
            // One that did not take, being looked after.
            stand(Sort.PATIENT, su * 3, sv * 5, 0, -sv);
            lit(su * 4, 3, sv * 3, 11);
        }
    }

    /** From corner to corner, and round again: whoever put these up had time. */
    private void lights() {
        List<double[]> w = new ArrayList<double[]>();
        double at = rand.nextInt(4) * 1.5708 + .785;
        for (int i = 0; i <= 12; i++) {
            double a = at + i * .7854, r = i % 2 == 0 ? 5.6 : 3.6;
            w.add(new double[]{Math.cos(a) * r, i % 2 == 0 ? 3.7 : 3.3 + .3 * Math.sin(i * 2 + ph), Math.sin(a) * r, .02});
        }
        grown(Sort.BULB_STRING, curve(48, w));
        lit(0, 3, 0, 11);
    }
}
