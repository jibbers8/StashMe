package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.Random;

/**
 * Something that has been told what a shop is and has gone and grown one. There is stock, which goes round until you want it. There are prices,
 * on everything. There is a queue, because there was always a queue.
 */
final class Kiosk extends Grown {
    Kiosk(RoomPlan p, Random rand) {
        super(p, rand);
    }

    /** One at the wall. The room is an egg. */
    private static double egg(double u, double v) {
        return Math.sqrt(u * u / (8.5 * 8.5) + v * v / (7.5 * 7.5));
    }

    @Override
    void plan() {
        for (int u = -8; u <= 8; u++) for (int v = -7; v <= 7; v++) {
            if (egg(u, v) > 1) continue;
            int a = Math.max(Math.abs(u), Math.abs(v));
            p.cell(u, v, a < 2 ? 1 : 0);
            p.step(u, v);
            double g = green(u, 0, v), r = Math.hypot(u, v);
            p.skin(u, v, a < 2 ? METAL : r > 2.7 && r < 4 ? GROUND : g > .60 ? MOSS : g > .46 ? OVER : PATH);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    private double dome(double u, double v) {
        return 5 + 4.6 * Math.sqrt(Math.max(0, 1 - Math.pow(egg(u, v), 2))) + (green(u, 9, v) - .5) * 1.4;
    }

    @Override
    void grow() {
        for (int u = -12; u <= 12; u++) for (int v = -11; v <= 11; v++) {
            boolean in = p.h(u, v) != RoomPlan.OUT;
            double e = egg(u, v);
            if (e > 1.55 && !in) continue;
            boolean face = !in && e < 1.18;
            int from = in ? (int) Math.round(dome(u, v)) : -7;
            for (int y = from; y < 14; y++) {
                double g = green(u * 1.3, y, v * 1.3);
                put(u, y, v, in ? y == from && g < .40 ? VAULT : CANOPY : !face || y < 0 ? GROWTH : y == 0 ? PLINTH : y == 4 ? CORNICE : y > 4 ? g > .42 ? CANOPY : GROWTH : g > .52 && Math.abs(u) > 4 && Math.abs(v) > 4 ? CANOPY : g < .38 ? SHELL : PILLAR);
            }
        }
        centre();
        int turn = rand.nextInt(4);
        for (int k = 0; k < 4; k++) quarter(k, (k + turn) % 4);
        // The whole place is for sale.
        for (int i = 0; i < 26; i++) {
            double a = rand.nextDouble() * 6.283, d = .35 + rand.nextDouble() * .55, u = Math.cos(a) * d * 8, v = Math.sin(a) * d * 7, top = dome(Math.round(u), Math.round(v)) + .2, low = 3.3 + rand.nextDouble() * 2.2;
            if (Math.hypot(u, v) < 3.4 || Math.abs(u) < 1.8 || Math.abs(v) < 1.8 || top - low < .5) continue;
            to(at(Sort.PRICE, u, top, v), u, low, v);
        }
        for (int i = 0; i < 7; i++) {
            double a = i * .9 + ph, u = Math.cos(a) * 6, v = Math.sin(a) * 5;
            at(Sort.VINES, u, Math.round(dome(Math.round(u), Math.round(v))), v, 0, 1, 1);
        }
        dress(9);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.hypot(u, v) < 3 ? -1 : 6;
            }
        });
        p.doors();
    }

    private void centre() {
        at(Sort.CAROUSEL, 0, 5.5, 0, 1, 0, 1);
        for (int k = 0; k < 4; k++) lit(k % 2 * 2 - 1, 4, k / 2 * 2 - 1, 13);
        for (int k = 0; k < 6; k++) {
            // Out of the corners, so that nothing lies across a door.
            double a = k * 1.571 + .55 + rand.nextDouble() * .3 - (k > 3 ? .25 : 0);
            root(Math.cos(a) * 6.6, Math.sin(a) * 5.8, Math.cos(a + .5) * 3.1, Math.sin(a + .5) * 3.1, .15 + rand.nextDouble() * .08, k % 2 == 0);
        }
    }

    /** What is in each corner: somewhere to pay, people waiting to, and two more kinds of temptation. */
    private void quarter(int k, int what) {
        int su = k < 2 ? 1 : -1, sv = k % 2 == 0 ? 1 : -1;
        double n = Math.hypot(5.6, 5.0), wu = su * 6.05, wv = sv * 5.15;
        at(Sort.SHELVES, wu, 0, wv, -su * 5.0 / n, -sv * 5.6 / n, 1).kind = what == 0 ? 1 : what == 1 ? 3 : what == 2 ? 0 : 2;
        lit(su * 5, 3, sv * 4, 11);
        if (what == 0) {
            if (block(su * 3, sv * 4, su * 5, sv * 4, 1)) {
                at(Sort.COUNTER, su * 4, 0, sv * 4, 0, -sv, 1);
                at(Sort.TILL, su * 4 - su * .5, 15 / 16., sv * 4, 0, -sv, 1);
            }
        } else if (what == 1) {
            // Facing the counter, wherever that is, with a gap left for the door.
            int m = 0;
            for (int i = 0; i < 3; i++) {
                int u = su * (3 + i + (i == 2 ? 0 : 0)), v = sv * (i == 1 ? 3 : 4);
                Prop q = stand(Sort.SHOPPER, u, v, -su, -sv * (.2 + i * .2));
                if (q != null) q.kind = m++;
            }
        } else if (what == 2) {
            Prop q = stand(Sort.LEFT_BEHIND, su * 5, sv * 4, -su, -sv * .4);
            if (q != null) q.kind = 2;
            stand(Sort.CRATES, su * 3, sv * 5, 0, -sv);
        } else {
            Prop q = stand(Sort.SHOPPER, su * 4, sv * 4, su * .4, sv);
            if (q != null) q.kind = 1;
            stand(Sort.PLANTER, su * 6, sv * 3, -su, 0);
        }
    }
}
