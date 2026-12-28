package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A street of shops, indoors, with a pavement up each side of it. It was straight once. The houses have leaned in over it since, until they
 * met, and what is between them now is mostly leaf. The shops are still open: they open as you come by.
 */
final class Parade extends Grown {
    /** Bread, boots, teeth, hats, eyes, greens and meat. */
    private static final int TRADES = 7, EYES = 4, L = 16, W = 11;

    private static final class Shop {
        /** The first and last block of its window along the street, which side it is on, and how far out its wall is. */
        int from, to, side, front, trade;
        boolean dead;

        double middle() {
            return (from + to) / 2.;
        }
    }

    private final List<Shop> shops = new ArrayList<Shop>();
    /** The first block of the wall on either side. */
    private final int[][] front = new int[2][2 * L + 7];
    private final boolean swings;
    private final double much;
    private Shop shut;

    Parade(RoomPlan p, Random rand) {
        super(p, rand);
        swings = rand.nextBoolean();
        much = (rand.nextBoolean() ? 1 : -1) * (1.5 + rand.nextDouble());
    }

    /** Where the middle of the road has got to. */
    private double middle(double u) {
        double t = Math.max(-1, Math.min(1, u / L));
        return much * (swings ? Math.sin(t * Math.PI) : Math.cos(t * Math.PI / 2));
    }

    private int front(int side, int u) {
        return front[side > 0 ? 1 : 0][Math.max(0, Math.min(2 * L + 6, u + L + 3))];
    }

    private Shop at(int u, int side) {
        for (Shop s : shops) if (s.side == side && u >= s.from && u <= s.to) return s;
        return null;
    }

    private void open(int from, int to, int side) {
        Shop s = new Shop();
        s.from = Math.min(from, to);
        s.to = Math.max(from, to);
        s.side = side;
        // As far out as it dares, but never so far that there is no pavement left.
        s.front = Math.abs(from + to) < 5 ? W : W + 1 - rand.nextInt(4);
        for (int u = s.from; u <= s.to; u++) s.front = Math.max(s.front, (int) Math.ceil(side * middle(u) + 7.6));
        s.front = Math.min(W + 1, s.front);
        shops.add(s);
    }

    @Override
    void plan() {
        for (int side = -1; side <= 1; side += 2) {
            for (int half = -1; half <= 1; half += 2) {
                int k = rand.nextInt(3), a = k == 0 ? 7 : k == 1 ? 9 : 11;
                open(5 * half, a * half, side);
                open((a + 2) * half, 15 * half, side);
            }
            if (!door(0, W * side)) open(-2, 2, side);
        }
        List<Integer> trades = new ArrayList<Integer>();
        for (int i = 0; i < TRADES; i++) if (i != EYES) trades.add(i);
        Collections.shuffle(trades, rand);
        // One that has shut for good, and across the road from it one with nothing to do but look.
        shut = shops.get(rand.nextInt(shops.size()));
        while (shut.to - shut.from < 4 || Math.abs(shut.middle()) < 3) shut = shops.get(rand.nextInt(shops.size()));
        shut.dead = true;
        Shop eye = null;
        for (Shop s : shops) if (s.side != shut.side && s.to - s.from == 4 && (eye == null || Math.abs(s.middle() + shut.middle()) < Math.abs(eye.middle() + shut.middle()))) eye = s;
        if (eye == null) for (Shop s : shops) if (s != shut && s.to - s.from >= 4) eye = s;
        int n = 0;
        for (Shop s : shops) s.trade = s == eye ? EYES : trades.get(n++ % trades.size());
        for (int side = -1; side <= 1; side += 2) for (int u = -L - 3; u <= L + 3; u++) {
            int f = Math.abs(u) < 4 ? W + 1 : 99;
            for (int k = -1; k <= 1; k++) {
                Shop s = at(u + k, side);
                if (s != null) f = Math.min(f, s.front);
            }
            front[side > 0 ? 1 : 0][u + L + 3] = f == 99 ? front(side, u - 1) : f;
        }
        for (int u = -L; u <= L; u++) for (int v = -W; v <= W; v++) {
            if (Math.abs(v) >= front(v < 0 ? -1 : 1, u)) continue;
            double d = Math.abs(v - middle(u)), hurt = spoiled(u, v);
            // Three flat blocks at the bottom at the very least. Most of what fights here is nearly a block wide, and wedges in anything less.
            int end = L - Math.abs(u), h = d <= 2.55 ? -2 : d <= 3.55 ? -1 : 0;
            p.cell(u, v, Math.max(h, -Math.max(0, end - 4)));
            p.step(u, v);
            double g = green(u, 0, v) - (d < 4.5 ? .10 : 0);
            p.skin(u, v, hurt < 2.6 || g > .62 ? MOSS : hurt < 4.4 || g > .50 ? OVER : d < 3.6 ? GROUND : PATH);
            p.top(u, v, 99);
        }
        p.focus(0, (int) Math.round(middle(0)));
    }

    /** How far off the worst of it is: the front of the shop that shut. */
    private double spoiled(double u, double v) {
        return Math.hypot(u - shut.middle(), v - shut.side * (shut.front - 1)) + Math.sin(u * 1.7 + ph) * .7 + Math.cos(v * 1.9 - ph) * .7;
    }

    // ---- above the pavement

    /** The underside of the leaves that have closed over the street. */
    private double leaves(double u, double v) {
        double a = Math.min(8.9, Math.abs(v - middle(u)));
        return 10 + 5.6 * Math.sqrt(1 - a * a / 81) + (green(u, 14, v) - .5) * 1.6;
    }

    /** Only over the shop that shut, so that everything else has nothing to be seen by but the shops. */
    private boolean day(int u, int v) {
        if (Math.abs(u) > L) return false;
        return Math.hypot(u - shut.middle(), (v - shut.side * 5.5) * 1.15) + Math.sin(u * 2.1 + v) * .5 < 2.3;
    }

    @Override
    void grow() {
        houses();
        roof();
        for (Shop s : shops) shop(s);
        upstairs();
        ribs();
        dress(17);
        street();
        p.doors();
    }

    private void houses() {
        for (int u = -L - 3; u <= L + 3; u++) for (int v = -W - 4; v <= W + 4; v++) {
            int side = v < 0 ? -1 : 1, a = Math.abs(v), f = front(side, u);
            boolean end = Math.abs(u) > L;
            for (int y = -8; y < 18; y++) {
                // Upstairs comes out a block further than downstairs, and the attics further again.
                int line = y < 6 ? f : y < 10 ? f - 1 : f - 2;
                if (!end && (a < line || y < 0 && a < f)) continue;
                boolean face = end ? Math.abs(u) == L + 1 : a == line;
                double g = green(u, y, v), hurt = spoiled(u, side * Math.min(a, f)) + Math.max(0, y - 5) * .5;
                Shop s = at(u, side);
                int m;
                if (y < 0 || !face) m = GROWTH;
                else if (!end && hurt < 3.6 && y > 5) m = hurt < 2.6 ? GROWTH : SPLIT;
                else if (y == 0) m = PLINTH;
                else if (y == 5 || y == 9 && !end) m = CORNICE;
                else if (y < 5 && !end) m = s == null ? PILLAR : METAL;
                else m = g > .60 || y > 11 && g > .46 ? CANOPY : g < .27 ? GROWTH : y > 9 && !end ? CANOPY : SHELL;
                put(u, y, v, m);
            }
        }
    }

    private void roof() {
        for (int u = -L; u <= L; u++) for (int v = -W; v <= W; v++) {
            if (Math.abs(v) >= front(v < 0 ? -1 : 1, u) || day(u, v)) continue;
            boolean edge = day(u + 1, v) || day(u - 1, v) || day(u, v + 1) || day(u, v - 1);
            int from = (int) Math.round(leaves(u, v)) - (edge ? 1 : 0);
            for (int y = from; y < 19; y++) if (now(u, y, v) == RoomPlan.AIR) put(u, y, v, edge && green(u, y, v) < .5 ? GROWTH : y > from && green(u, y, v) < .36 ? VAULT : CANOPY);
        }
        at(Sort.SKYLIGHT, shut.middle(), 0, shut.side * 5.5, 0, 1, 2.1);
    }

    private void shop(Shop s) {
        int w = s.to - s.from + 1;
        double u = s.middle(), v = s.side * (s.front - .5);
        for (int x = s.from; x <= s.to; x++) for (int k = 0; k < 3; k++) for (int y = 1; y < 5; y++)
            put(x, y, s.side * (s.front + k), k == 2 ? METAL : k == 0 ? RoomPlan.BARRIER : RoomPlan.AIR);
        front(Sort.DISPLAY, s, u, 0, v, w);
        front(Sort.AWNING, s, u, 4, v, w);
        if (s.trade == EYES && !s.dead) at(Sort.WATCHER, u, 2.55, s.side * (s.front + .3), 0, -s.side, 1);
        if (s.dead) return;
        for (int x = s.from; x <= s.to; x++) {
            lit(x, 2, s.side * (s.front + 1), 15);
            if (x > s.from && x < s.to) lit(x, 3, s.side * (s.front - 2), 13);
        }
        // Hung from whichever end of it there is room at.
        double end = rand.nextBoolean() ? s.from - 1 : s.to + 1;
        if (Math.abs(end) > 4 && Math.abs(end) < L) at(Sort.TRADE, end, 5.1, v, 0, -s.side, 1).kind = s.trade;
    }

    private void front(Sort sort, Shop s, double u, double y, double v, int w) {
        Prop q = to(at(sort, u, y, v, 0, -s.side, 1), u + w / 2., y, v);
        q.kind = s.trade;
        q.dead = s.dead;
    }

    /** People lived over the shops. The lights are still on in some of them. */
    private void upstairs() {
        for (int side = -1; side <= 1; side += 2) for (int u = -14; u <= 14; u += 4 + rand.nextInt(2)) {
            int f = front(side, u) - 1;
            if (front(side, u - 1) != f + 1 || front(side, u + 1) != f + 1 || spoiled(u, side * f) < 5) continue;
            int k = rand.nextInt(5);
            for (int x = u - 1; x <= u + 1; x++) for (int y = 6; y < 9; y++) put(x, y, side * f, SHELL);
            double v = side * (f - .5);
            if (k == 0) {
                at(Sort.SHUTTER, u, 7.6, v, 0, -side, 1);
                continue;
            }
            Prop w = at(Sort.WINDOW, u, 6.35, v, 0, -side, 1);
            w.dead = k > 2;
            if (!w.dead) lit(u, 7, side * (f - 1), 9);
        }
        // The far end of the street, which is what you see all the way along it.
        int town = rand.nextBoolean() ? 1 : -1;
        for (int s = -1; s <= 1; s += 2) {
            double u = s * (L + .5);
            if (s == town) {
                at(Sort.CLOCK, u, 8.6, 0, -s, 0, 1.15);
                lit(s * (L - 1), 9, 2, 7);
            } else at(Sort.IVY, u, 11, 0, -s, 0, 1);
            for (int k = -1; k <= 1; k += 2) {
                Prop w = at(Sort.WINDOW, u, 6.9, k * 4.5, -s, 0, 1);
                w.dead = rand.nextInt(3) > 0;
                for (int v = -1; v <= 1; v++) for (int y = 6; y < 10; y++) put(s * (L + 1), y, k * 4 + v, SHELL);
                if (!w.dead) lit(s * L, 8, k * 4, 9);
            }
        }
    }

    /** What keeps the houses off each other: out of one pavement, over, and into the attic on the other side. */
    private void ribs() {
        int side = rand.nextBoolean() ? 1 : -1;
        for (int k = 0; k < 4; k++, side = -side) {
            int u = k == 0 ? -15 : k == 1 ? -4 : k == 2 ? 4 : 15;
            if (k == 0 || k == 3) u += rand.nextInt(4) * (k == 0 ? 1 : -1);
            int v = (int) Math.round(middle(u) + side * 4.9);
            if (!p.clear(u, v, 0) || p.busy(u, v)) continue;
            for (int y = 0; y < 5; y++) p.set(u, y, v, RoomPlan.BARRIER);
            double far = middle(u) - side * 7.2, lean = rand.nextDouble() * 2 - 1;
            for (int i = 0; i < 4; i++) {
                double a = i * 1.571 + rand.nextDouble() * .5, fat = .8 + rand.nextDouble() * .4;
                List<double[]> w = new ArrayList<double[]>();
                // Feet apart, then wound round each other, then apart again in the leaves.
                double[][] way = {{0, 1.5, .10}, {.12, .95, .24}, {.9, .46, .36}, {2.6, .34, .38}, {5, .36, .36}, {7.4, .40, .36}};
                for (double[] q : way) {
                    double b = a + q[0] * .38;
                    w.add(new double[]{u + Math.cos(b) * q[1] + lean * q[0] * .05, q[0], v + Math.sin(b) * q[1] + side * q[0] * q[0] * .012, q[2] * fat});
                }
                for (int j = 1; j <= 6; j++) {
                    double t = j / 6., x = v + side * .6 + (far - v - side * .6) * t, y = 7.4 + 5.9 * Math.sin(Math.min(1, t * 1.05) * Math.PI * .86) - t * 1.2, b = a + 2.8 + j * .5;
                    w.add(new double[]{u + lean * (.4 + t * 1.4) + Math.cos(b) * (.36 + t * i * .35), y + Math.sin(b) * .3, x, (.36 - t * .16) * fat});
                }
                double[][] path = curve(38, w);
                to(grown(Sort.LIMB, path), u, .8, v);
                if (i % 2 == 0) vessel(path, u, v - side * 2, 9);
            }
            if (rand.nextInt(3) > 0) at(Sort.SHELF, u + .5, 1.9 + rand.nextDouble(), v - side * .4, 1, 0, 1);
        }
    }

    // ---- on the ground

    private void street() {
        // Down the middle, where the drain was, and into it from every doorstep.
        int n = 150;
        double[][] path = new double[n][];
        for (int i = 0; i < n; i++) {
            double u = -11.5 + i * 23. / (n - 1), v = middle(u) + Math.sin(u * .9 + ph) * .7;
            path[i] = new double[]{u, p.h((int) Math.round(u), (int) Math.round(v)), v, .26 * (1 + .25 * Math.sin(i * .21 + ph)) * Math.min(1, .3 + Math.min(i, n - 1 - i) * .05)};
        }
        drape(path, 1);
        grown(Sort.ROOT, path);
        double[][] o = new double[n][];
        for (int i = 0; i < n; i++) o[i] = new double[]{path[i][0], path[i][1] + path[i][3] + .01, path[i][2], .06};
        grown(Sort.VESSEL, o);
        for (Shop s : shops) {
            double u = s.middle() + rand.nextDouble() * 2 - 1, to = u + (u > 0 ? -2 : 2);
            if (door((int) u, s.side * W)) continue;
            root(u, s.side * (s.front - .6), to, middle(to), s.dead ? .34 : .20, s.dead || rand.nextBoolean());
        }
        // Three lines of washing, or four.
        for (int u = -12 + rand.nextInt(3); u < 13; u += 6 + rand.nextInt(4)) {
            if (Math.abs(u - shut.middle()) < 2.5) continue;
            double y = 7.7 + rand.nextDouble() * 1.4, b = u + rand.nextInt(5) - 2;
            to(at(Sort.WASHING, u, y, -(front(-1, u) - 1.5), 0, 1, 1), b, y + rand.nextDouble() * .8 - .4, front(1, (int) b) - 1.5);
        }
        if (stand(Sort.FALLEN, (int) shut.middle(), shut.side * (shut.front - 4), 1, 0) == null) at(Sort.RUBBLE, shut.middle(), 0, shut.side * (shut.front - 2));
        for (int i = 0; i < 6; i++) {
            int u = (int) shut.middle() + rand.nextInt(7) - 3, v = shut.side * (shut.front - 1 - rand.nextInt(4));
            if (ground(u, v) && !p.busy(u, v)) at(Sort.RUBBLE, u, p.h(u, v), v);
        }
        int traps = 0, stalls = 0;
        for (int k = 0; k < 40 && traps < 2; k++) {
            Shop s = traps == 0 ? shut : shops.get(rand.nextInt(shops.size()));
            int u = traps == 0 ? s.from + rand.nextInt(s.to - s.from + 1) : rand.nextBoolean() ? s.from - 1 : s.to + 1, v = s.side * (front(s.side, u) - 1);
            if (traps > 0 && Math.abs(u - shut.middle()) < 12 && s.side == shut.side || Math.abs(u) < 4 || Math.abs(u) > 15) continue;
            if (stand(Sort.FLYTRAP, u, v, 0, -s.side) == null) continue;
            lit(u, 2, v - s.side, 8);
            traps++;
        }
        // Stalls: two at the kerb, and one that has been left in the road.
        for (int k = 0; k < 60 && stalls < 3; k++) {
            Shop s = shops.get(rand.nextInt(shops.size()));
            int u = (5 + rand.nextInt(6)) * (k % 2 == 0 ? 1 : -1), side = stalls == 0 ? 1 : -1, v = (int) Math.round(middle(u) + (stalls == 2 ? 0 : side * 5));
            if (spoiled(u, v) < 4 || !block(u - 1, v, u + 1, v, 1)) continue;
            at(Sort.STALL, u, p.h(u, v), v, 0, stalls == 2 ? 1 : side, 1).kind = s.trade == EYES ? 0 : s.trade;
            stalls++;
        }
        for (Shop s : shops) {
            if (s.dead) continue;
            for (int e = 0; e < 2; e++) {
                int u = e == 0 ? s.from - 1 : s.to + 1, v = s.side * (front(s.side, u) - 1), k = rand.nextInt(6);
                if (Math.abs(u) == 4 || k > 3) continue;
                Prop q = stand(k == 0 ? Sort.CRATES : k == 1 ? Sort.BENCH : Sort.PLANTER, k == 1 ? (int) s.middle() : u, v, 0, -s.side);
                if (q != null) q.dead = k == 3;
            }
        }
        int u = rand.nextBoolean() ? 9 : -9, side = -shut.side, v = (int) Math.round(middle(u) + side * 5);
        Prop l = stand(Sort.LAMP, u, v, 0, -side);
        if (l != null) lit(u, 3, v - side, 10);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return spoiled(u, v);
            }
        });
    }
}
