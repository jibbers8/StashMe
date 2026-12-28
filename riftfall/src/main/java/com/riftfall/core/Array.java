package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * A field of glass under one enormous leaf. The leaf is hinged low at the dark end and held up to the windows at the other, and everything the
 * glass takes in runs back down to the dark, where it is kept. It used to follow the sun. You are brighter than that now.
 */
final class Array extends Grown {
    private static final int L = 16;
    /** The rows, by how far they are from the middle. */
    private static final int[] ROWS = {-12, -8, -4, 4, 8, 12};

    Array(RoomPlan p, Random rand) {
        super(p, rand);
    }

    /** The windows are along the far side of u, and the floor goes down away from them. */
    private static int shelf(int u) {
        return u > 6 ? 0 : u < -6 ? -2 : -1;
    }

    private static boolean row(int u) {
        for (int r : ROWS) if (r == u) return true;
        return false;
    }

    @Override
    void plan() {
        for (int u = -L; u <= L; u++) for (int v = -L; v <= L; v++) {
            p.cell(u, v, shelf(u));
            p.step(u, v);
            double g = green(u, 0, v);
            boolean bed = row(u) || row(u - 1) && g > .45 || row(u + 1) && g > .5;
            p.skin(u, v, Math.abs(v) < 2 || Math.abs(u) < 2 ? g > .62 ? OVER : PATH : bed ? g > .34 ? MOSS : OVER : g > .60 ? OVER : u < -13 ? METAL : GROUND);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    /** The underside of the leaf. */
    private double leaf(double u, double v) {
        double t = (u + L + 1) / (2 * L + 2), k = Math.abs(v) / (L + 1);
        return 4.6 + 13.4 * Math.pow(Math.max(0, t), 1.25) - k * k * (1 + 2.4 * t) + 1.1 * Math.abs(Math.sin((k * 16 - u) * .42)) * k;
    }

    /** Where it has pulled away from the wall it was propped on, between one rib and the next. */
    private boolean day(int u, int v) {
        double bay = Math.abs(Math.floorMod(v + 16, 8) - 4);
        return Math.abs(v) < 15 && u > 10 + bay * 1.3 + (green(u, 40, v) - .5) * 3 && bay < 3;
    }

    private static final int HIGH = 24;

    @Override
    void grow() {
        walls();
        roof();
        veins();
        dress(21);
        // Nothing hangs out in the middle, where it would be in the way of the view.
        for (Iterator<Prop> i = p.props.iterator(); i.hasNext(); ) if (i.next().sort == Sort.VINES && rand.nextInt(6) > 0) i.remove();
        rows();
        store();
        rest();
        p.doors();
    }

    /** The windows are as far apart as they were drawn, and as straight as anything is by now. Those next to the door are cut short by it. */
    private static int sill(int v) {
        return Math.abs(v) < 8 ? 9 : 3;
    }

    private static boolean pane(int y, int v) {
        int bay = Math.floorMod(v + 16, 8), arch = bay == 1 || bay == 7 ? 2 : bay == 2 || bay == 6 ? 1 : 0;
        return Math.abs(v) < 16 && bay != 0 && y >= sill(v) && y < 17 - arch;
    }

    private void walls() {
        for (int u = -L - 4; u <= L + 5; u++) for (int v = -L - 4; v <= L + 4; v++) {
            if (Math.abs(u) <= L && Math.abs(v) <= L) continue;
            boolean light = u > L && Math.abs(v) <= L;
            for (int y = -7; y < HIGH; y++) {
                double g = green(u, y, v);
                if (light) {
                    // A well for the day to come down, with something pale at the back of it.
                    if (u == L + 1 && pane(y, v)) continue;
                    if ((u == L + 2 || u == L + 3) && y >= 3 && Math.abs(v) < 16) continue;
                    boolean bar = Math.floorMod(v + 16, 8) == 0;
                    put(u, y, v, u == L + 1 ? y < 0 ? GROWTH : bar ? y == 0 ? PLINTH : PILLAR : y == 2 || y == 18 ? METAL : y == 0 ? PLINTH : g > .58 ? CANOPY : g < .33 ? GROWTH : SHELL : u > L + 3 && y > 1 ? SHELL : GROWTH);
                    continue;
                }
                double top = leaf(Math.max(-L, Math.min(L, u)), L);
                boolean face = Math.abs(v) == L + 1 && Math.abs(u) <= L || u == -L - 1;
                boolean rib = Math.abs(v) == L + 1 && Math.floorMod(u, 8) == 4;
                put(u, y, v, !face || y < 0 ? GROWTH : y == 0 ? PLINTH : rib ? PILLAR : y == Math.round(top) - 2 ? METAL : g > .56 || y > top - 4 && g > .44 ? CANOPY : g < .30 ? SPLIT : u == -L - 1 && y < 4 ? METAL : SHELL);
            }
        }
    }

    private void roof() {
        for (int u = -L; u <= L; u++) for (int v = -L; v <= L; v++) {
            if (day(u, v)) continue;
            int low = (int) Math.round(leaf(u, v));
            // One leaf, so all of it is leaf, except where something has been at it.
            for (int y = low; y < HIGH - 1; y++) put(u, y, v, y > low + 1 || u > 13 ? GROWTH : green(u, 30, v) < .26 ? VAULT : CANOPY);
        }
        for (int k = 0; k < 4; k++) {
            int v = k * 8 - 12, far = 1 + rand.nextInt(6);
            to(at(Sort.LIGHTS, L + .85, sill(v), v, -1, 0, 1), L + .85, 17, v);
            // One of them always comes down on the way through, where the fighting is.
            if (k == 2) {
                to(at(Sort.SKYLIGHT, 0, shelf(0), 0, 0, 1, 2.2), L + 2, 16.5, v);
                lit(0, p.h(0, 0) + 3, 0, 14);
            } else if (rand.nextInt(5) > 0) to(at(Sort.SKYLIGHT, far, shelf(far), v + rand.nextDouble() * 2 - 1, 0, 1, 1.5), L + 2, 16.5, v);
        }
    }

    /** The midrib, and what branches off it. */
    private void veins() {
        for (int k = -6; k <= 6; k++) {
            int side = k < 0 ? -1 : 1, i = Math.abs(k);
            List<double[]> w = new ArrayList<double[]>();
            double from = k == 0 ? L + 1 : 17 - i * 4.8 + rand.nextDouble();
            for (int j = 0; j <= 7; j++) {
                double t = j / 7., u = k == 0 ? from - t * (2 * L + 2) : from + t * 9.5 - t * t * 2, v = k == 0 ? Math.sin(t * 5 + ph) * .7 : side * (.3 + t * 16.4);
                if (u > L + .5) break;
                w.add(new double[]{u, leaf(Math.min(L, u), v) - .1 - (k == 0 ? .25 : 0), v, k == 0 ? .42 + t * .5 : .40 * (1 - t * .62)});
            }
            if (w.size() < 3) continue;
            double[][] path = curve(w.size() * 5, w);
            grown(Sort.LIMB, path);
            double[][] o = new double[path.length][];
            for (int j = 0; j < o.length; j++) o[j] = new double[]{path[j][0], path[j][1] - path[j][3] - .02, path[j][2], .07};
            if (k % 2 == 0) grown(Sort.VESSEL, o);
        }
        // The stalk of it comes down in the dark corner and goes through the floor.
        for (int k = 0; k < 5; k++) {
            double a = k * 1.257, c = Math.cos(a), s = Math.sin(a);
            List<double[]> w = new ArrayList<double[]>();
            w.add(new double[]{-12.5 + c * .3, leaf(-12, 0) - .2, s * .3, .30});
            w.add(new double[]{-14.6 + c * .4, 4.6, s * .6 + 2.2, .34});
            w.add(new double[]{-15.6 + c * .4, 3.0, s * .7 + 3.6, .36});
            w.add(new double[]{-15.6 + c * .7, .6, s * .8 + 4.2, .36});
            w.add(new double[]{-15.4 + c * 1.3, -1.1, s * 1.5 + 4.4, .14});
            grown(Sort.LIMB, curve(22, w));
        }
    }

    private void rows() {
        for (int i = 0; i < ROWS.length; i++) {
            int u = ROWS[i], since = 0;
            for (int v = -14 + rand.nextInt(3); v <= 12; ) {
                boolean tall = rand.nextInt(5) < 2 && since < 2;
                since = tall ? since + 1 : 0;
                // Never more than two tall ones together, and always a way up the middle. Those stand on one leg with their heads over
                // everybody else's: whatever is coming can be seen under them, and all there is to walk round is the leg.
                if ((v > 4 || v + 2 < -4) && (tall ? block(u, v + 1, u, v + 1, 3) : block(u, v, u, v + 2, 1))) {
                    Prop q = to(at(Sort.PANEL, u, p.h(u, v), v + 1, 1, 0, 1), u + 1, 0, v + 1);
                    q.tx = 1;
                    q.kind = tall ? 1 : 0;
                    q.dead = rand.nextInt(9) == 0;
                }
                v += 3 + (rand.nextInt(5) < 2 && v % 2 == 0 ? 0 : 2 + rand.nextInt(2));
            }
        }
    }

    /** Where it all goes. Nobody has ever come to collect it. */
    private void store() {
        for (int k = 0; k < 4; k++) {
            int v = new int[]{-13, -8, 8, 12}[k] + rand.nextInt(2), u = -15;
            if (!block(u, v, u + 1, v + 1, 3)) continue;
            Prop q = to(at(Sort.PILE, u + .5, p.h(u, v), v + .5, 1, 0, 1), u + .5, leaf(u, v), v + .5);
            q.dead = k == 1 && rand.nextBoolean();
            if (!q.dead) lit(u + 2, 0, v, 14);
            // From its foot along the floor, and up through every row there is.
            double to = 10 - rand.nextInt(5);
            root(u + 1.4, v + .5, to, v * .75 + rand.nextInt(3) - 1, .24, true);
        }
    }

    private void rest() {
        for (int k = 0; k < 2; k++) {
            int u = k == 0 ? 15 : -4 + rand.nextInt(4) * 5, v = (rand.nextBoolean() ? 1 : -1) * 15;
            if (stand(Sort.FLYTRAP, u, v, 0, -Math.signum(v)) != null) lit(u, p.h(u, v) + 2, v - (int) Math.signum(v), 8);
        }
        for (int s = -1; s <= 1; s += 2) for (int u = -9; u <= 9; u += 6) {
            double v = s * (L + .5);
            if (door(u, s * L) || rand.nextInt(4) == 0) continue;
            if (rand.nextBoolean()) to(at(Sort.PIPE, u, p.h(u, s * L), v, 0, -s, 1), u, leaf(u, L) - 1, v);
            else at(Sort.NOTICE, u, 2.4 + p.h(u, s * L), v, 0, -s, 1);
        }
        for (int k = 0; k < 3; k++) {
            int u = ROWS[rand.nextInt(ROWS.length)] + 2, v = rand.nextInt(25) - 12;
            if (ground(u, v)) at(Sort.DROOP, u, leaf(u, v) + .2, v);
        }
        final double cu = rand.nextInt(24) - 12, cv = rand.nextInt(24) - 12;
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.hypot(u - cu, v - cv);
            }
        });
    }
}
