package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.Random;

/**
 * The Sun Terraces: the top of the city, where it does its eating. Everything here turns to face the light, and then you.
 * The plan is still a public building's. What holds it up no longer is: the pillars went to trunks years ago, and the roof to leaves.
 */
final class Terraces {
    private static final int GROUND = live(Flesh.GROUND), PATH = live(Flesh.PATH), MOSS = live(Flesh.MOSS), OVER = live(Flesh.OVERGROWN), SHELL = live(Flesh.SHELL), SPLIT = live(Flesh.SPLIT), GROWTH = live(Flesh.GROWTH),
            METAL = live(Flesh.METAL), SKIN = live(Flesh.MEMBRANE), PLINTH = live(Flesh.PLINTH), PILLAR = live(Flesh.PILLAR), CORNICE = live(Flesh.CORNICE), VAULT = live(Flesh.VAULT), TRUNK = live(Flesh.TRUNK), CANOPY = live(Flesh.CANOPY);

    private final RoomPlan p;
    private final Random rand;
    private final double ph;

    Terraces(RoomPlan p, Random rand) {
        this.p = p;
        this.rand = rand;
        ph = rand.nextDouble() * 6.283;
    }

    static int live(Flesh f) {
        return RoomPlan.LIVE + f.ordinal();
    }

    // ---- everything below is in plan directions, which the room may have turned or flipped

    /** Distance from the middle, as eight-sided rooms have it. */
    private static int oct(int u, int v) {
        return Math.max(Math.max(Math.abs(u), Math.abs(v)), (int) Math.round((Math.abs(u) + Math.abs(v)) * .72));
    }

    private double wx(double u, double v) {
        return p.wx((int) Math.round(u * 1000), (int) Math.round(v * 1000)) / 1000.;
    }

    private double wz(double u, double v) {
        return p.wz((int) Math.round(u * 1000), (int) Math.round(v * 1000)) / 1000.;
    }

    private void put(int u, int y, int v, int m) {
        p.put(p.wx(u, v), y, p.wz(u, v), m);
    }

    private boolean door(int u, int v) {
        return p.doorway(p.wx(u, v), p.wz(u, v));
    }

    /** Facing along du, dv. */
    private Prop at(Sort s, double u, double y, double v, double du, double dv, double size) {
        return p.propAt(s, wx(u, v), y, wz(u, v), (float) Math.toDegrees(Math.atan2(-wx(du, dv), wz(du, dv))), (float) size);
    }

    /** Facing any of four ways. */
    private Prop at(Sort s, double u, double y, double v) {
        int k = rand.nextInt(4);
        return at(s, u, y, v, k == 0 ? 1 : k == 1 ? -1 : 0, k == 2 ? 1 : k == 3 ? -1 : 0, 1);
    }

    private Prop to(Prop q, double u, double y, double v) {
        q.tx = wx(u, v);
        q.ty = y;
        q.tz = wz(u, v);
        return q;
    }

    /** On the floor and in the way, if there is room for it. */
    private Prop stand(Sort s, int u, int v, double du, double dv) {
        if (p.busy(u, v) || !p.clear(u, v, 0)) return null;
        int f = p.h(u, v);
        p.set(u, f, v, RoomPlan.BARRIER);
        p.prop(s, u, f, v, 0, 1);
        p.props.remove(p.props.size() - 1);
        return at(s, u, f, v, du, dv, 1);
    }

    // ---- the Sunning Court

    /** The corner where the roof came in. */
    private static final double HU = 5.2, HV = -5.2;

    private static double spoiled(double u, double v) {
        return Math.hypot(u - HU, v - HV);
    }

    void court() {
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                int o = oct(u, v), near = Math.min(Math.abs(u), Math.abs(v));
                if (o > 16) continue;
                p.cell(u, v, o > 8 ? 0 : o > 5 ? -1 : -2);
                p.step(u, v);
                double s = spoiled(u, v) + Math.sin(u * 1.3 + ph) * 1.1 + Math.cos(v * 1.7 - ph) * 1.1;
                // Green everywhere but where feet still go, and thickest round the trunks.
                double g = green(u, 0, v) + Math.max(0, .34 - Math.min(trunk(u, v), 5) * .07) - (near < 2 ? .20 : 0) - (o < 6 ? .08 : 0);
                p.skin(u, v, o < 3 ? SKIN : o == 3 ? METAL : s < 3 || g > .60 ? MOSS : s < 5 || g > .43 ? OVER : o == 11 || o < 6 || near < 2 ? PATH : GROUND);
                p.top(u, v, 99);
            }
        p.focus(0, 0);
    }

    void courtStory() {
        build();
        roof();
        trunks();
        dress();
        order();
        disorder();
        p.doors();
    }

    private double green(double u, double y, double v) {
        return Flesh.green(u + ph * 50, y, v - ph * 30);
    }

    /** How far the middle of the nearest trunk is. There are eight, two to a side, where the pillars were. */
    private static double trunk(double u, double v) {
        double a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
        return Math.hypot(a - 10.5, b - 4.5);
    }

    private void build() {
        for (int u = -20; u <= 20; u++)
            for (int v = -20; v <= 20; v++) {
                int o = oct(u, v), a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
                boolean door = door(u, v);
                if (o > 19) continue;
                // How far the corner that came down has spread along a wall.
                double hurt = Math.hypot(u - 12.5, v + 12.5) + Math.sin(u * 1.9 + v + ph) * 1.2, t = trunk(u, v) + (green(u * 3, 9, v * 3) - .5) * .9;
                if (o > 16) {
                    for (int y = -7; y < 9; y++) {
                        boolean shop = a == 17 && b <= 2 && !door && y >= 0 && y < 4;
                        if (shop) continue;
                        double g = green(u, y, v);
                        boolean front = a == 17 && b <= 4 && y < 6;
                        put(u, y, v, y < 0 ? GROWTH : y > 0 && hurt < 5 && a + b < 27 ? hurt < 3.4 - y * .15 ? GROWTH : SPLIT : !front && g > .58 ? CANOPY : !front && g < .28 ? GROWTH : y == 0 ? PLINTH : y == 6 ? CORNICE : SHELL);
                    }
                    continue;
                }
                // What the trunks grew up round. The trunks themselves are models, and these are the parts of the old pillars that still show.
                boolean core = (a == 10 || a == 11) && (b == 4 || b == 5);
                if (core) for (int y = 0; y < 14; y++) put(u, y, v, y == 0 ? PLINTH : y == 5 ? METAL : y == 8 || y == 13 ? CORNICE : PILLAR);
                else if (trunk(u, v) < 2.2) for (int y = 0; y < 2; y++) if (y == 0 || trunk(u, v) < 1.7) put(u, y, v, RoomPlan.BARRIER);
                if (a == 16 && b == 4 && !door) for (int y = 0; y < 7; y++) put(u, y, v, y == 0 ? PLINTH : y == 5 ? METAL : PILLAR);
                if (o < 11) continue;
                boolean ring = o == 11, rib = !ring && a >= 12 && b == 4;
                // Over the ways through it hangs lower towards the trunks, so that what were square openings are arches now.
                int from = ring ? a == 11 && b < 3 || a < 9 ? 6 : 5 : rib ? 6 : green(u, 7, v) > .56 ? 6 : 7;
                for (int y = from; y < (ring ? 14 : 9); y++) {
                    if (core) continue;
                    double g = green(u, y, v);
                    put(u, y, v, !ring ? rib && y == 6 ? METAL : g > .42 ? CANOPY : g > .34 ? GROWTH : VAULT
                            : y < 8 ? g > .52 || a < 9 && g > .36 ? CANOPY : METAL : g > .57 ? CANOPY : g < .29 ? GROWTH : y == 8 || y == 13 ? CORNICE : SHELL);
                }
            }
        // Where the leaves have come right out of the wall.
        for (int u = -10; u <= 10; u++) for (int v = -10; v <= 10; v++) {
            int o = oct(u, v), a = Math.max(Math.abs(u), Math.abs(v));
            if (o != 10) continue;
            for (int y = 6; y < 15; y++) {
                boolean clear = a > 8 && y > 7 && y < 13;
                if (!clear && green(u, y, v) > (y > 12 ? .46 : .53)) put(u, y, v, CANOPY);
            }
        }
    }

    private static int under(int o) {
        return o > 9 ? 14 : o > 7 ? 15 : o > 5 ? 16 : 17;
    }

    /** Whether the sky shows. Below nothing is roof, and by how much. */
    private double open(int u, int v) {
        double a = Math.atan2(v - HV, u - HU);
        return Math.max(oct(u, v) <= 3 ? 1 : -9, 3.3 * (1 + .20 * Math.sin(a * 3 + ph) + .12 * Math.sin(a * 5 - ph)) - spoiled(u, v));
    }

    /** A smooth way through a few points, each x, y, z and half a thickness. */
    private static double[][] curve(int steps, java.util.List<double[]> k) {
        double[][] out = new double[steps + 1][4];
        int n = k.size() - 1;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps * n;
            int j = Math.min(n - 1, (int) t);
            t -= j;
            double[] a = k.get(Math.max(0, j - 1)), b = k.get(j), c = k.get(j + 1), d = k.get(Math.min(n, j + 2));
            for (int q = 0; q < 4; q++) out[i][q] = .5 * (2 * b[q] + (c[q] - a[q]) * t + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * t * t + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * t * t * t);
        }
        return out;
    }

    /**
     * Lays a root on the floor, whose height is what each point has for its own. It lies on every step and goes down the front of it, humps up
     * here and there, and at the end of itself goes into the ground.
     */
    private static void drape(double[][] path, int k) {
        int n = path.length;
        double[] f = new double[n];
        for (int i = 0; i < n; i++) f[i] = path[i][1];
        for (int i = 0; i < n; i++) {
            // Over the edge first, and down after: nothing that rests on a step ever sinks into it.
            double lie = Math.max(f[i], Math.max(f[Math.max(0, i - 1)], f[Math.min(n - 1, i + 1)]) - .35), t = i / (n - 1.), left = n - 1 - i;
            path[i][1] = lie + path[i][3] * (.25 + .45 * Math.max(0, Math.sin(i * .55 + k * 1.9))) + (i == 0 ? .4 : 0);
            if (left < 5) {
                path[i][1] = f[n - 1] + path[i][3] * .3 - (5 - left) * .09;
                path[i][3] *= .5 + left * .1;
            }
        }
    }

    /** From plan directions to the room's own, and into the list. */
    private Prop grown(Sort s, double[][] path) {
        double[][] o = new double[path.length][];
        for (int i = 0; i < o.length; i++) o[i] = new double[]{wx(path[i][0], path[i][2]), path[i][1], wz(path[i][0], path[i][2]), Math.max(.02, path[i][3])};
        double[] m = o[o.length / 2];
        Prop q = p.propAt(s, m[0], m[1], m[2], 0, 1);
        q.path = o;
        return q;
    }

    /** The vessel on the outside of a limb: whichever side of it can be seen from the middle of the room. */
    private void vessel(double[][] path, double cu, double cv) {
        double[][] o = new double[path.length][];
        for (int i = 0; i < o.length; i++) {
            double[] q = path[i];
            double x = q[0] - cu, z = q[2] - cv, l = Math.hypot(x, z) + 1e-6, up = q[1] < .6 ? 1 : q[1] > 12.5 ? -1 : 0, side = up == 0 ? 1 : .25, k = (q[3] + .02) / Math.hypot(up, side);
            o[i] = new double[]{q[0] + x / l * side * k, q[1] + up * k, q[2] + z / l * side * k, .066};
        }
        to(grown(Sort.VESSEL, o), cu, .8, cv);
    }

    /** Eight trees where there were eight pillars. Each is seven stems that took hold of the stone and went up it, and parted at the top. */
    private void trunks() {
        for (int k = 0; k < 8; k++) {
            int side = k / 2, du = side == 0 ? 1 : side == 2 ? -1 : 0, dv = side == 1 ? 1 : side == 3 ? -1 : 0, sg = k % 2 == 0 ? 1 : -1, su = dv * sg, sv = du * sg;
            double cu = du * 10.5 + su * 4.5, cv = dv * 10.5 + sv * 4.5;
            int limbs = 0;
            for (int i = 0; i < 7; i++) {
                double a = i * .8976 + rand.nextDouble() * .35, fat = .85 + rand.nextDouble() * .35;
                java.util.List<double[]> w = new java.util.ArrayList<double[]>();
                // out: how far off the stone, high: how high, turn: how far round by then
                double[][] way = {{1.9 + rand.nextDouble() * .9, -.05, -.12, .10}, {1.05, .10, -.05, .22}, {.50, .62, 0, .37}, {.16, 1.8, .25, .36}, {.08, 3.5, .55, .30}, {.08, 5.3, .85, .31}, {.16, 7.1, 1.1, .36}};
                for (double[] q : way) {
                    double b = a + q[2], hug = 1 / Math.max(Math.abs(Math.cos(b)), Math.abs(Math.sin(b))), r = hug + q[0], in = Math.cos(b) * r, on = Math.sin(b) * r;
                    w.add(new double[]{cu - du * in + su * on, q[1], cv - dv * in + sv * on, q[3] * fat});
                }
                double end = a + 1.1, in = Math.cos(end), on = Math.sin(end);
                boolean vein = i % 3 == 0;
                int steps = 26;
                if (in > .25 && limbs < 2 || i == 6 && limbs == 0) {
                    // In under the roof, going round as it goes, to where the flower hangs.
                    double turn = limbs == 0 ? 0 : .30, last = limbs == 0 && k % 2 == 0 ? .4 : 3.6 + limbs * 1.6, from = Math.atan2(cv, cu);
                    w.add(new double[]{cu - du * 1.35 + su * on * .6, 9.6, cv - dv * 1.35 + sv * on * .6, .40 * fat});
                    w.add(new double[]{cu - du * 1.7 + su * on * .5, 11.7, cv - dv * 1.7 + sv * on * .5, .42 * fat});
                    for (int j = 0; j < 5; j++) {
                        double r = 7.8 + (last - 7.8) * j / 4, b = from + (11.4 - r) * .055 + turn * j / 4 * sg;
                        w.add(new double[]{Math.cos(b) * r, Math.min(16.2, 13.2 + (10 - r) * .42) + (j == 0 ? -.2 : 0), Math.sin(b) * r, (.40 - j * .055) * fat});
                    }
                    limbs++;
                    vein = true;
                    steps = 44;
                } else if (on < -.25) {
                    // Over the way through, to meet the one coming from the other side.
                    w.add(new double[]{du * 9.35 + su * 3.0, 7.0, dv * 9.35 + sv * 3.0, .30 * fat});
                    w.add(new double[]{du * 9.30 + su * 1.4, 6.1 + i % 2 * .5, dv * 9.30 + sv * 1.4, .24 * fat});
                    w.add(new double[]{du * 9.35 - su * .9, 6.3 + i % 2 * .5, dv * 9.35 - sv * .9, .12});
                } else if (in > -.55) {
                    double m = 7.25;
                    w.add(new double[]{(du * 9.0 + su * 5.7), 7.2, (dv * 9.0 + sv * 5.7), .30 * fat});
                    w.add(new double[]{(du + su) * m, 6.4 + i % 2 * .6, (dv + sv) * m, .23 * fat});
                    w.add(new double[]{(du * .93 + su * 1.05) * m, 6.7 + i % 2 * .6, (dv * .93 + sv * 1.05) * m, .12});
                } else {
                    // Out along the ceiling, and down the wall behind.
                    w.add(new double[]{cu + du * 2.4, 6.75, cv + dv * 2.4, .30 * fat});
                    w.add(new double[]{cu + du * 4.6 + su * .5, 6.5, cv + dv * 4.6 + sv * .5, .24 * fat});
                    w.add(new double[]{cu + du * 5.1 + su, 4.6, cv + dv * 5.1 + sv, .20});
                    w.add(new double[]{cu + du * 5.0 + su * 1.2, 1.2, cv + dv * 5.0 + sv * 1.2, .16});
                    w.add(new double[]{cu + du * 4.2 + su * 1.5, -.05, cv + dv * 4.2 + sv * 1.5, .07});
                    steps = 34;
                }
                double[][] path = curve(steps, w);
                to(grown(Sort.LIMB, path), cu, .8, cv);
                if (vein) vessel(path, cu, cv);
            }
            // What lives on them.
            for (int i = 0; i < 2; i++) if (rand.nextInt(3) > 0) {
                int f = rand.nextInt(2) == 0 ? 1 : 0;
                double x = f == 1 ? 1 : 0, on = f == 1 ? rand.nextDouble() - .5 : -1;
                at(Sort.SHELF, cu - du * x * 1.45 + su * on * (f == 1 ? .8 : 1.45), 1.7 + i * 2.6 + rand.nextDouble(), cv - dv * x * 1.45 + sv * on * (f == 1 ? .8 : 1.45), f == 1 ? -du : -su, f == 1 ? -dv : -sv, 1);
            }
            for (int i = 0; i < 2; i++) {
                double b = 1.5 + i * 1.0 + rand.nextDouble() * .4, x = cu - du * Math.cos(b) * 2 + su * Math.sin(b) * 2, z = cv - dv * Math.cos(b) * 2 + sv * Math.sin(b) * 2;
                if (p.h((int) Math.round(x), (int) Math.round(z)) == 0) at(Sort.FROND, x, 0, z, x - cu, z - cv, 1);
            }
        }
    }

    private void roof() {
        for (int u = -11; u <= 11; u++)
            for (int v = -11; v <= 11; v++) {
                int o = oct(u, v);
                if (o > 11) continue;
                double gone = open(u, v), g = green(u, 15, v);
                if (gone > 0) continue;
                // Here and there the leaves are only leaves, and day gets through.
                if (o < 10 && green(u * 2.1, 40, v * 2.1) > .70) continue;
                int low = under(o);
                if (g > .5) low--;
                for (int y = low; y < 19; y++) put(u, y, v, gone > -1.1 ? GROWTH : o == 4 && y == low && g < .5 ? METAL : g > .36 ? CANOPY : VAULT);
            }
        at(Sort.SKYLIGHT, 0, -2, 0, 0, 1, 3.2);
        at(Sort.SKYLIGHT, HU, -1, HV, 0, 1, 2.6);
    }

    private int now(int u, int y, int v) {
        return p.at(p.wx(u, v), y, p.wz(u, v));
    }

    /** Puts leaves on everything that is meant to be made of them, so that no edge of it is straight. */
    private void dress() {
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            if (oct(u, v) > 16) continue;
            for (int y = 0; y < 18; y++) {
                if (now(u, y, v) != RoomPlan.AIR) continue;
                for (int[] w : ways) {
                    int m = now(u + w[0], y, v + w[1]);
                    if (m == CANOPY && rand.nextInt(100) < 24 || m == GROWTH && rand.nextInt(100) < 5) at(Sort.SPRIG, u + w[0] * .5, y + .5, v + w[1] * .5, -w[0], -w[1], 1);
                }
                int m = now(u, y + 1, v);
                if (y > 3 && m == CANOPY && rand.nextInt(100) < 17) at(Sort.VINES, u, y + 1, v, 0, 1, 1);
            }
        }
    }

    // ---- how it was meant to be

    private void lit(int u, int y, int v, int level) {
        p.set(u, y, v, RoomPlan.GLIMMER + level);
    }

    private void order() {
        at(Sort.COROLLA, 0, 12.3, 0, 0, 1, 1);
        for (int k = 0; k < 3; k++) {
            int u = k == 0 ? 6 : -6, v = k == 1 ? -6 : 6;
            Prop t = stand(Sort.SUN_TREE, u, v, -u, -v);
            if (t == null) continue;
            for (int y = 1; y < 5; y++) p.set(u, y, v, RoomPlan.BARRIER);
            t.dead = k == 2;
        }
        int dim = rand.nextInt(4);
        for (int side = 0; side < 4; side++) {
            int du = side == 0 ? 1 : side == 2 ? -1 : 0, dv = side == 1 ? 1 : side == 3 ? -1 : 0, su = dv, sv = du;
            // A lamp on every other pillar, facing the middle.
            int lu = du * 9 + su * 4, lv = dv * 9 + sv * 4;
            boolean out = side == dim;
            at(Sort.SCONCE, du * 9.5 + su * 4.5, 3.2, dv * 9.5 + sv * 4.5, -du, -dv, 1).dead = out;
            if (!out) lit(lu, 3, lv, 14);
            for (int s = -1; s <= 1; s += 2) {
                boolean dark = rand.nextInt(4) != 0;
                // Plain wall behind the glass, so that the two of them move together.
                for (int a = 1; a <= 3; a++) for (int y = 9; y < 13; y++) if (now(du * 11 + su * s * a, y, dv * 11 + sv * s * a) != RoomPlan.AIR) put(du * 11 + su * s * a, y, dv * 11 + sv * s * a, SHELL);
                at(Sort.WINDOW, du * 10.5 + su * s * 2, 9.2, dv * 10.5 + sv * s * 2, -du, -dv, 1).dead = dark;
                if (!dark) lit(du * 10 + su * s * 2, 10, dv * 10 + sv * s * 2, 8);
                at(Sort.FAN, du * 9.35 + su * s * 4.5, 6.4 + rand.nextInt(3) * .5 + (s == 1 ? 1.6 : 0), dv * 9.35 + sv * s * 4.5, -du, -dv, 1);
            }
            if (now(du * 11, 7, dv * 11) == METAL || side % 2 == 0) at(Sort.SCALES, du * 10.5, 7, dv * 10.5, -du, -dv, 1);
            at(Sort.IVY, du * 10.5, 12.9, dv * 10.5, -du, -dv, 1);
            if (door(du * 17, dv * 17)) {
                for (int s = -1; s <= 1; s += 2) at(Sort.NOTICE, du * 16.5 + su * s * 6.5, 3, dv * 16.5 + sv * s * 6.5, -du, -dv, 1);
                continue;
            }
            shop(du, dv, su, sv);
        }
        for (int s = -1; s <= 1; s += 2) {
            Prop l = stand(Sort.LAMP, 3 * s, 8 * s, 0, -s);
            if (l == null) continue;
            l.dead = s > 0;
            if (s < 0) lit(3 * s, 2, 8 * s, 11);
        }
        for (int k = 0; k < 4; k++) {
            int s = k < 2 ? 1 : -1, u = k % 2 == 0 ? 7 * s : 3 * s, v = k % 2 == 0 ? 3 * s : -7 * s;
            if (spoiled(u, v) < 5 || p.busy(u, v) || !p.clear(u, v, 0)) continue;
            boolean across = Math.abs(u) > Math.abs(v);
            stand(Sort.BENCH, u, v, across ? -Math.signum(u) : 0, across ? 0 : -Math.signum(v));
        }
        // Everything that hangs over the pool hangs by one of these.
        for (int k = 0; k < 3; k++) {
            double a = .6 + k * 2.2 + rand.nextDouble() * .4;
            int u = (int) Math.round(Math.cos(a) * 10), v = (int) Math.round(Math.sin(a) * 10);
            to(at(Sort.CABLE, 0, 15.2, 0, 0, 1, 1.6), u, 12, v);
        }
    }

    /** One side with no way out of it, so somebody put a business there. The lights are on. Nobody has been in for years. */
    private void shop(int du, int dv, int su, int sv) {
        at(Sort.VITRINE, du * 16.5, 0, dv * 16.5, -du, -dv, 1);
        for (int s = -1; s <= 1; s += 2) lit(du * 16 + su * s, 1, dv * 16 + sv * s, 12);
        for (int s = -1; s <= 1; s += 2) {
            Prop t = stand(Sort.TABLE, du * 13 + su * s * 2, dv * 13 + sv * s * 2, 1, 0);
            if (t != null) t.dead = s > 0;
            stand(Sort.PLANTER, du * 15 + su * s * 4, dv * 15 + sv * s * 4, -du, -dv);
            // One of the shutters next door is watching.
            if (s > 0) at(Sort.SHUTTER, du * 16.5 + su * 6.5, 3.2, dv * 16.5 + sv * 6.5, -du, -dv, 1);
            else {
                to(at(Sort.PIPE, du * 16.5 - su * 6, 0, dv * 16.5 - sv * 6, -du, -dv, 1), du * 16.5 - su * 6, 6, dv * 16.5 - sv * 6);
                if (stand(Sort.CRATES, du * 15 - su * 6, dv * 15 - sv * 6, -du, -dv) == null) at(Sort.IVY, du * 16.5 - su * 7, 5.8, dv * 16.5 - sv * 7, -du, -dv, 1);
            }
        }
    }

    // ---- what has happened to it since

    private boolean ground(int u, int v) {
        return p.h(u, v) > RoomPlan.OPEN && p.h(u, v) != RoomPlan.OUT && !door(u, v);
    }

    private void disorder() {
        stand(Sort.FALLEN, 6, -6, 1, 0);
        for (int i = 0; i < 7; i++) {
            double a = i * .9 + ph, d = 2.4 + i % 3 * 1.1;
            int u = (int) Math.round(HU + Math.cos(a) * d), v = (int) Math.round(HV + Math.sin(a) * d);
            if (oct(u, v) > 3 && ground(u, v)) at(Sort.RUBBLE, u, p.h(u, v), v);
        }
        // The rib that was over it, down at one end.
        to(at(Sort.BEAM, 8.6, 13.4, -1.6, 0, 1, 1), 2.6, -.8, -8.4);
        for (int i = 0; i < 3; i++) p.set(3 + i / 2, p.h(3 + i / 2, -8 + i), -8 + i, RoomPlan.BARRIER);
        // Out of the broken wall, and down to where the food is.
        for (int k = -1; k <= 1; k++) {
            int n = 52;
            double[][] path = new double[n][];
            double thick = k == 0 ? .42 : .28;
            for (int i = 0; i < n; i++) {
                double t = i / (n - 1.), d = 13.4 - t * 11.6, side = k * (2.6 - t * 1.9) + Math.sin(t * 7 + k * 2 + ph) * .55;
                double u = d * .92 + side * .7, v = -d * .92 + side * .7;
                int f = p.h((int) Math.round(u), (int) Math.round(v));
                path[i] = new double[]{wx(u, v), f <= RoomPlan.OPEN || f == RoomPlan.OUT || i == 0 ? 1.4 : f, wz(u, v), thick * (1 - t * .55) * (1 + .12 * Math.sin(t * 31 + k))};
            }
            drape(path, k);
            p.propAt(Sort.ROOT, path[n / 2][0], path[n / 2][1], path[n / 2][2], 0, 1).path = path;
        }
        // And one from the foot of each trunk, going the same way, by its own road.
        for (int k = 0; k < 8; k++) {
            boolean far = k % 2 == 0;
            int s = k < 4 ? 1 : -1, q = k / 2 % 2 == 0 ? 1 : -1;
            double u = far ? 9.0 * s : 4.2 * q, v = far ? 4.2 * q : 9.0 * s, l = Math.hypot(u, v);
            if (spoiled(u, v) < 5) continue;
            int n = 60;
            double[][] path = new double[n][];
            for (int i = 0; i < n; i++) {
                double t = i / (n - 1.), r = l * (1 - t) + (3.1 + k % 3 * .4) * t, c = (Math.sin(t * 7 + k * 1.7 + ph) * .75 + Math.sin(t * 15 + k) * .22) * Math.sin(t * Math.PI), x = u / l * r - v / l * c, z = v / l * r + u / l * c;
                path[i] = new double[]{x, p.h((int) Math.round(x), (int) Math.round(z)), z, (.30 * (1 - t) + .09) * (1 + .13 * Math.sin(t * 37 + k * 2))};
            }
            drape(path, k);
            grown(Sort.ROOT, path);
            double[][] o = new double[n][];
            for (int i = 0; i < n; i++) o[i] = new double[]{path[i][0], path[i][1] + path[i][3] + .01, path[i][2], .055};
            grown(Sort.VESSEL, o);
            double[] m = path[n / 3 + k % 3 * 7];
            int x = (int) Math.round(m[0]), z = (int) Math.round(m[2]);
            if (ground(x, z) && !p.busy(x, z)) at(Sort.SLAB, x + .2, p.h(x, z), z + .2, m[0], m[2], 1);
        }
        for (int i = 0; i < 9; i++) {
            double a = i * .7 + ph, u = HU + Math.cos(a) * 4.2, v = HV + Math.sin(a) * 4.2;
            int o = oct((int) Math.round(u), (int) Math.round(v));
            if (o < 11 && o > 3) at(Sort.DROOP, u, under(o) + .2, v);
        }
        // Rooted wherever people used to turn a corner.
        for (int k = 0; k < 4; k++) {
            int u = k < 2 ? 11 : -11, v = k % 2 == 0 ? 10 : -10;
            if (k == 1) {
                u = 9;
                v = -10;
            }
            if (stand(Sort.FLYTRAP, u, v, -Math.signum(u), 0) != null) lit(u - (int) Math.signum(u), 2, v, 9);
            for (int j = 0; j < 3; j++) {
                int a = u + rand.nextInt(5) - 2, b = v + rand.nextInt(5) - 2;
                if (ground(a, b) && !p.busy(a, b)) at(j == 0 ? Sort.FERN : Sort.GRASS, a, p.h(a, b), b);
            }
        }
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            if (!ground(u, v) || p.busy(u, v)) continue;
            int m = p.skinOf(u, v), k = rand.nextInt(20);
            if (oct(u, v) > 3 && (m == MOSS && k < 14 || m == OVER && k < 5)) at(k < 2 ? Sort.FERN : k == 2 && oct(u, v) > 11 ? Sort.SHRUB : k < 6 ? Sort.BLOOM : Sort.GRASS, u, p.h(u, v), v);
            else if (spoiled(u, v) < 8 && k < 5 || k == 0) at(Sort.LITTER, u, p.h(u, v), v);
        }
    }
}
