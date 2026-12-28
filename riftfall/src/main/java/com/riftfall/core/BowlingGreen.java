package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.Random;

/**
 * The one thing in the Sun Terraces that is exactly as it was meant to be. The jungle comes up to it on every side and stops, because everything
 * that ever put an arm out over the grass has had it taken off.
 */
final class BowlingGreen extends Grown {
    /** Half of the lawn, the ditch round it, how high somebody can reach with a pair of shears, and half of the hole he cut to let the day in. */
    private static final int LAWN = 14, DITCH = 15, REACH = 8, WINDOW = 4;
    /** Half of the piece that is not really lawn. */
    private static final int WELL = 2;
    private static final String[] RULES = {"KEEP OFF|THE GRASS", "MEMBERS|ONLY", "PLEASE WALK|IN THE DITCH", "NO DAISIES", "NO DOGS|NO WEEDS|NO LEAVING", "HAVE YOU|WIPED YOUR|ROOTS?"};

    BowlingGreen(RoomPlan p, Random rand) {
        super(p, rand);
    }

    private static int out(int u, int v) {
        return Math.max(Math.abs(u), Math.abs(v));
    }

    @Override
    void plan() {
        for (int u = -17; u <= 17; u++)
            for (int v = -17; v <= 17; v++) {
                int m = out(u, v);
                boolean bridge = door(u, v) && Math.min(Math.abs(u), Math.abs(v)) < 3;
                p.cell(u, v, m == DITCH && !bridge ? -1 : 0);
                p.step(u, v);
                p.skin(u, v, m < DITCH ? MOSS : m == DITCH && !bridge ? OVER : bridge ? METAL : PATH);
                p.top(u, v, 99);
            }
        p.focus(0, 0);
    }

    @Override
    void grow() {
        walls();
        roof();
        well();
        limbs();
        wild();
        lawn();
        bank();
        p.doors();
    }

    // ---- what it is up against

    /** The whole of the jungle, cut off level with a ruler. */
    private void walls() {
        for (int u = -21; u <= 21; u++) for (int v = -21; v <= 21; v++) {
            int m = out(u, v), b = Math.min(Math.abs(u), Math.abs(v));
            if (m < 18) continue;
            boolean trunk = trunk(u, v);
            for (int y = -8; y < 19; y++) {
                double g = green(u, y, v);
                put(u, y, v, y < 0 || m > 19 ? GROWTH : y == 0 && m == 18 ? PLINTH : trunk ? TRUNK : g > .40 ? CANOPY : g > .33 ? GROWTH : m == 18 && b < 16 ? SPLIT : GROWTH);
            }
        }
    }

    private boolean trunk(int u, int v) {
        return green(u * 2.3, 3, v * 2.3) > .585;
    }

    /** How far in the leaves have got by this height, as the distance from the middle that is still clear. */
    private double clear(int u, int y, int v) {
        double lean = y < REACH ? 99 : 16.2 - Math.pow(y - REACH, 1.18) * .92;
        return Math.max(WINDOW + 1.1, lean + (green(u * .8, y * 1.4, v * .8) - .5) * 5.2);
    }

    /** Out of his reach it is as it likes, and it likes to lean over and look. */
    private void roof() {
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
            double d = Math.max(out(u, v), Math.hypot(u, v) * .82);
            if (out(u, v) <= WINDOW) continue;
            for (int y = REACH; y < 19; y++) {
                if (y < 16 && d < clear(u, y, v)) continue;
                double g = green(u, y, v);
                put(u, y, v, out(u, v) == WINDOW + 1 ? g > .5 ? CANOPY : TRUNK : g > .37 ? CANOPY : g > .31 ? VAULT : GROWTH);
            }
        }
        at(Sort.SKYLIGHT, 0, 0, 0, 0, 1, 4.4);
    }

    /** Arms of it that had got as far as the window. Each is as thick as a person and ends as flat as a table. */
    private void limbs() {
        int n = 7 + rand.nextInt(3);
        for (int i = 0; i < n; i++) {
            double a = (i + rand.nextDouble() * .6) * Math.PI * 2 / n + ph, c = Math.cos(a), s = Math.sin(a), k = 1 / Math.max(Math.abs(c), Math.abs(s));
            // Which side of the window it was making for. It is cut there, square to that side.
            boolean along = Math.abs(c) > Math.abs(s);
            double end = WINDOW + .55, eu = along ? Math.signum(c) * end : c * k * end * .8, ev = along ? s * k * end * .8 : Math.signum(s) * end, fat = .42 + rand.nextDouble() * .26, high = 12.6 + rand.nextDouble() * 1.8;
            java.util.List<double[]> w = new java.util.ArrayList<double[]>();
            w.add(new double[]{c * k * 18.4, 5.6 + rand.nextDouble(), s * k * 18.4, fat * 1.5});
            w.add(new double[]{c * k * 16.4, 8.2, s * k * 16.4, fat * 1.45});
            w.add(new double[]{c * k * 12 - s * 1.2, high - 1.6, s * k * 12 + c * 1.2, fat * 1.25});
            w.add(new double[]{eu + (along ? Math.signum(c) * 3.4 : c), high + .3, ev + (along ? s : Math.signum(s) * 3.4), fat * 1.1});
            w.add(new double[]{eu, high - .2, ev, fat});
            double[][] path = curve(30, w);
            grown(Sort.LIMB, path);
            double[][] vein = new double[path.length][];
            for (int j = 0; j < vein.length; j++) vein[j] = new double[]{path[j][0], path[j][1] - path[j][3] - .01, path[j][2], .07};
            grown(Sort.VESSEL, vein);
            cut(eu - (along ? Math.signum(c) * .06 : 0), high - .2, ev - (along ? 0 : Math.signum(s) * .06), along ? -Math.signum(c) : 0, along ? 0 : -Math.signum(s), fat * 1.08);
        }
    }

    /** The end of something that was going to be longer. */
    private Prop cut(double u, double y, double v, double du, double dv, double radius) {
        Prop q = at(Sort.CUT, u, y, v, du, dv, 1);
        q.tx = radius;
        q.kind = rand.nextInt(8);
        return q;
    }

    /** Leaves, and what hangs, but only where he cannot get at it. */
    private void wild() {
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) for (int y = REACH; y < 17; y++) {
            if (now(u, y, v) != RoomPlan.AIR) continue;
            if (out(u, v) > WINDOW + 1) for (int[] w : ways) if (now(u + w[0], y, v + w[1]) == CANOPY && rand.nextInt(100) < 26) at(Sort.SPRIG, u + w[0] * .5, y + .5, v + w[1] * .5, -w[0], -w[1], 1);
            if (now(u, y + 1, v) == CANOPY && out(u, v) > WINDOW + 1 && out(u, v) < 17 && rand.nextInt(100) < 15) at(Sort.VINES, u, y + 1, v, 0, 1, 1);
        }
        for (int side = 0; side < 4; side++) {
            int du = side == 0 ? 1 : side == 2 ? -1 : 0, dv = side == 1 ? 1 : side == 3 ? -1 : 0, su = dv, sv = du;
            double[][] taken = new double[16][];
            int n = 0;
            for (int i = 0; i < 90 && n < taken.length; i++) {
                double s = rand.nextDouble() * 33 - 16.5, y = 1.2 + rand.nextDouble() * 6.1, r = n < 3 ? .85 + rand.nextDouble() * .35 : .2 + rand.nextDouble() * rand.nextDouble() * .6;
                if (door(du * 17, dv * 17) && Math.abs(s) < 5.2 + r || y - r < 1.05 || y + r > REACH - .1) continue;
                boolean free = true;
                for (int j = 0; j < n; j++) free &= Math.hypot(taken[j][0] - s, taken[j][1] - y) > taken[j][2] + r + .25;
                if (!free) continue;
                taken[n++] = new double[]{s, y, r};
                cut(du * 17.52 + su * s, y, dv * 17.52 + sv * s, -du, -dv, r);
            }
        }
    }

    // ---- what he keeps

    private void lawn() {
        for (int u = -LAWN; u <= LAWN; u++) for (int v = -LAWN; v <= LAWN; v++) {
            if (out(u, v) <= WELL) continue;
            Prop q = at(Sort.TURF, u, 0, v, 0, 1, 1);
            // Up and down in stripes, and once round the outside to finish.
            q.kind = stripe(u, v) ? 1 : 0;
            q.dead = out(u, v) == LAWN;
        }
    }

    private static boolean stripe(int u, int v) {
        return out(u, v) == LAWN || ((v + 16) / 3 & 1) == 1;
    }

    /** It was always under there. He had been told not to let anybody out before the last end was played, and nobody ever said when that was. */
    private void well() {
        for (int u = -WELL - 1; u <= WELL + 1; u++) for (int v = -WELL - 1; v <= WELL + 1; v++) for (int y = -10; y < 0; y++) {
            int m = out(u, v);
            put(u, y, v, m > WELL ? y == -1 ? now(u, y, v) : METAL : y == -1 ? RoomPlan.BARRIER : y == -10 ? METAL : y == -9 && m < 2 ? RoomPlan.GLIMMER + 13 : RoomPlan.AIR);
        }
        // Rolled up towards a side nobody comes in by, if there is one.
        at(Sort.WAY_DOWN, 0, 0, 0, door(17, 0) ? -1 : 1, 0, 1);
    }

    private void bank() {
        int score = rand.nextInt(4), rolls = rand.nextInt(4), rule = rand.nextInt(RULES.length), shape = rand.nextInt(4);
        while (door(score == 0 ? 17 : score == 2 ? -17 : 0, score == 1 ? 17 : score == 3 ? -17 : 0) && rand.nextInt(9) > 0) score = rand.nextInt(4);
        for (int side = 0; side < 4; side++) {
            int du = side == 0 ? 1 : side == 2 ? -1 : 0, dv = side == 1 ? 1 : side == 3 ? -1 : 0, su = dv, sv = du;
            boolean door = door(du * 17, dv * 17);
            // A corner each, and he has put something in every one.
            int cu = du * 16 - dv * 16, cv = dv * 16 + du * 16;
            Prop kept = at(side == rolls ? Sort.TURF_ROLLS : Sort.TOPIARY, cu + Math.signum(cu) * .4, 0, cv + Math.signum(cv) * .4, -Math.signum(cu), -Math.signum(cv), 1);
            kept.kind = shape++ % 4;
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int y = 0; y < 3; y++) p.set(cu + (a == 0 ? 0 : Integer.signum(cu)), y, cv + (b == 0 ? 0 : Integer.signum(cv)), RoomPlan.BARRIER);
            for (int s = -1; s <= 1; s += 2) {
                int at = 6 + rand.nextInt(2), lamp = s == 1 ? 13 : 12;
                // Those who came to watch, and kept still for it.
                for (int k = 0; k < (door ? 1 : 2); k++) {
                    int on = s * (at + (door ? 3 : 0)) - k * s * 5, u = du * 17 + su * on, v = dv * 17 + sv * on;
                    if (stand(Sort.BENCH, u, v, -du, -dv) == null) continue;
                    int sat = rand.nextInt(4);
                    for (int j = -1; j <= 1; j += 2) if (sat == 3 || sat == (j + 1) / 2) at(Sort.MEMBER, u + du * .32 + su * j * .5, 0, v + dv * .32 + sv * j * .5, -du, -dv, 1).kind = rand.nextInt(6);
                }
                {
                    int u = du * 17 + su * lamp * s, v = dv * 17 + sv * lamp * s;
                    Prop l = stand(Sort.LAMP, u, v, -du, -dv);
                    if (l != null) {
                        l.dead = side == rolls && s < 0;
                        if (!l.dead) lit(du * 16 + su * lamp * s, 3, dv * 16 + sv * lamp * s, 14);
                    }
                }
                if (door) at(Sort.PLACARD, du * 17.36 + su * s * 8.6, 4.7, dv * 17.36 + sv * s * 8.6, -du, -dv, 1.4).words = RULES[rule++ % RULES.length];
            }
            if (!door) for (int s = -1; s <= 1; s += 2) {
                at(Sort.SCONCE, du * 17.5 + su * s * 8.5, 4.4, dv * 17.5 + sv * s * 8.5, -du, -dv, 1);
                lit(du * 17 + su * s * 8, 4, dv * 17 + sv * s * 8, 13);
            }
            // Woods that ran out of green.
            for (int k = 0; k < 2; k++) {
                int on = (rand.nextInt(9) + 4) * (rand.nextBoolean() ? 1 : -1);
                if (!door || Math.abs(on) > 5) at(Sort.WOODS, du * DITCH + su * on, -.5, dv * DITCH + sv * on, su, sv, 1);
            }
            if (side == score) at(Sort.PLACARD, du * 17.36, door ? 6.9 : 4.6, dv * 17.36, -du, -dv, door ? 1.3 : 2.3).words = rand.nextBoolean() ? "DAYS SINCE|LAST DAISY|36525" : "HOME 36525|AWAY 0";
        }
    }
}
