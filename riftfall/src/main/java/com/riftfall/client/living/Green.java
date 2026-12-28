package com.riftfall.client.living;

import com.riftfall.Riftfall;
import com.riftfall.client.ClientState;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Prop;

import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

import static com.riftfall.client.living.Flora.green;
import static com.riftfall.client.living.Geo.*;

/** The bowling green, those who came to watch, and what was under it. */
final class Green {
    private static final int STRAW = 0xD8BC78, RIBBON = 0x9A2C34;
    /** Over the floor, and under anything that is marked out on it. */
    private static final double TOP = .013;

    private Green() {}

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    static void grow(Geo g, Random q, Prop p) {
        switch (p.sort) {
            case TURF: turf(g, p); break;
            case CUT: cut(g, q, p.tx, p.kind); break;
            case MEMBER: member(g, q, p.kind); break;
            case TOPIARY: topiary(g, q, p.kind); break;
            case TURF_ROLLS: rolls(g); break;
            default: woods(g, q);
        }
    }

    // ---- grass

    private static void turf(Geo g, Prop p) {
        g.at().y(Math.toRadians(p.yaw));
        g.skin(p.kind == 1 ? MOWN_AWAY : MOWN, 0);
        blade(g, -.5, -.5, .5, .5, (int) p.x & 1, (int) p.z & 1, p.dead);
        if (!p.dead) return;
        // A board all the way round, so that nobody can say they did not know where it stopped.
        g.skin(CERAMIC, 0);
        if (Math.abs(p.x) == 14) g.px(p.x > 0 ? 8 : -9, -9, -8, p.x > 0 ? 9 : -8, .6, 8);
        if (Math.abs(p.z) == 14) g.px(-8, -9, p.z > 0 ? 8 : -9, 8, .6, p.z > 0 ? 9 : -8);
    }

    /** A flat piece of it, half of a swatch to a block. */
    private static void blade(Geo g, double x0, double z0, double x1, double z1, int a, int b, boolean across) {
        double u0 = a * .5, v0 = b * .5, u1 = u0 + (x1 - x0) * .5, v1 = v0 + (z1 - z0) * .5;
        int f = g.point(x0, TOP, z0, 0, 1, 0, across ? v0 : u0, across ? u0 : v0, 0);
        g.point(x0, TOP, z1, 0, 1, 0, across ? v1 : u0, across ? u0 : v1, 0);
        g.point(x1, TOP, z1, 0, 1, 0, across ? v1 : u1, across ? u1 : v1, 0);
        g.point(x1, TOP, z0, 0, 1, 0, across ? v0 : u1, across ? u1 : v0, 0);
        g.quad(f, f + 1, f + 2, f + 3);
    }

    /** As round as anything here gets, out of a picture that is a whole swatch wide. n is half of it in pixels. */
    private static void disc(Geo g, double z, int n) {
        int in = Math.max(1, (int) Math.round(n * .29));
        double k = n > 16 ? 16. / n : 1, s = 1 / 16.;
        int[][] part = {{-n, -n + in, n, n - in}, {-n + in, n - in, n - in, n}, {-n + in, -n, n - in, -n + in}};
        for (int[] c : part) g.sheet(c[0] * s, c[1] * s, z, (c[2] - c[0]) * s, (c[3] - c[1]) * s, 16 + c[0] * k, 16 - c[3] * k, 16 + c[2] * k, 16 - c[1] * k);
    }

    /** Lying along x, about its middle. */
    private static void roll(Geo g, double r, double wide) {
        g.push();
        g.at().z(Math.PI / 2);
        g.skin(RUST, 0).lathe(new double[][]{{r, -wide / 2}, {r, wide / 2}}, 8);
        g.skin(MOWN, 0);
        for (int s = -1; s <= 1; s += 2) g.lathe(new double[][]{{r + .02, s * (wide / 2 - .08) - .06}, {r + .02, s * (wide / 2 - .08) + .06}}, 8);
        g.pop();
        for (int s = -1; s <= 1; s += 2) {
            g.push();
            g.at().move(s * (wide / 2 + .006), 0, 0).y(s * Math.PI / 2);
            g.skin(ROLLED, 0);
            disc(g, 0, (int) Math.round(r * 16));
            g.pop();
        }
        // What it had started to hold on with.
        for (int i = 0; i < 7; i++) {
            double a = i * 2.4, x = (i - 3) * wide / 7.5;
            g.push();
            g.at().move(x, 0, 0).x(a).move(0, r, 0);
            g.skin(i % 3 == 0 ? COPPER : ROOT, 0).tube(new double[][]{{-.18, -.03, .05, .02}, {0, .05, 0, .03}, {.2, .02, -.04, .025}, {.3, .12, -.02, .015}}, 4);
            g.pop();
        }
    }

    private static void rolls(Geo g) {
        double[][] at = {{0, .5, -.5}, {.1, .5, .52}, {-.12, 1.34, .02}};
        for (double[] a : at) {
            g.push();
            g.at().move(a[0], a[1], a[2]).x(a[2] * 3);
            roll(g, .5, 2.2);
            g.pop();
        }
        g.skin(CERAMIC, 0).px(-15, 0, -17, -12, 3, -15).px(12, 0, -17, 15, 3, -15).px(-15, 0, 16, -12, 3, 18).px(12, 0, 16, 15, 3, 18);
        // Tagged, because he is tidy.
        g.skin(CLOTH, STRAW).px(-3, 6, 17, 3, 10, 17.6);
        g.skin(COPPER, 0).px(-.5, 10, 17, .5, 14, 17.4);
    }

    // ---- what he does to everything else

    /** Whatever this was going to be, it stops here. Some of them have not given up. */
    private static void cut(Geo g, Random q, double radius, int kind) {
        int n = (int) Math.max(3, Math.round(radius * 16)), in = Math.max(1, (int) Math.round((n + 2) * .29)), w = n + 2;
        g.skin(ROOT, 0).px(-w, -w + in, -4, w, w - in, 1).px(-w + in, w - in, -4, w - in, w, 1).px(-w + in, -w, -4, w - in, -w + in, 1);
        g.push();
        g.at().z(kind % 4 * Math.PI / 2);
        g.skin(CUT, 0);
        disc(g, 2 / 16., n);
        g.pop();
        g.skin(ROOT, 0).px(-n, -n + in, 1, n, n - in, 1.9);
        if (n > 7) {
            g.skin(COPPER, 0);
            for (int i = 0; i < 3 + n / 5; i++) {
                double a = i * 2.4, d = 1 + i % 3 * .7;
                g.px(Math.cos(a) * d - .5, Math.sin(a) * d - .5, 1, Math.cos(a) * d + .5, Math.sin(a) * d + .5, 3 + i % 3);
            }
        }
        if (kind % 2 == 1 || n > 11) {
            int l = 2 + q.nextInt(4 + n / 3), x = q.nextInt(Math.max(1, n)) - n / 2;
            g.skin(HONEY, 0).glow(.12).px(x, -n - l, .6, x + 1.4, -n / 3, 2.4).px(x - .5, -n - l - 1.6, .4, x + 1.9, -n - l + .6, 2.8);
        }
        if (kind == 2 || kind == 5) for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move((i - 1) * n * .5 / 16, (n - 1) / 16., .13).x(-1.1 + i * .2).y((i - 1) * .5);
            g.skin(LEAF, green(q)).bend(0, .1).leaf(r(q, .3, .5), .2, OVAL, 2, .5, .1);
            g.bend(0, 0);
            g.pop();
        }
    }

    private static void woods(Geo g, Random q) {
        for (int i = 0; i < 2 + q.nextInt(2); i++) {
            g.push();
            g.at().move(i * .1 - .1, .28, i * .62 - .6).x(q.nextDouble() * 3).z(q.nextDouble());
            wood(g);
            g.pop();
        }
    }

    /** Leans to one side, as they all do. It looks where it is going. */
    private static void wood(Geo g) {
        g.skin(CHITIN, 0).ball(.29, .29, .25, 8);
        g.skin(COPPER, 0).px(-2.5, -2.5, 3.6, 2.5, 2.5, 4.5).px(-2.5, -2.5, -4.5, 2.5, 2.5, -3.6);
        g.skin(EYELET, 0).glow(.2).sheet(-.13, -.13, .29, .26, .26, 0, 0, 11, 11);
    }

    // ---- company

    /** They sat still for him once, and he was grateful. What can be seen of them is what he does not clip. */
    private static void member(Geo g, Random q, int kind) {
        int lean = q.nextInt(3) - 1;
        g.skin(MOSS, 0);
        for (int s = -1; s <= 1; s += 2) g.px(s * 2.5 - 1.7, 10, 1, s * 2.5 + 1.7, 14, 9).px(s * 2.5 - 1.5, 2, 6, s * 2.5 + 1.5, 11, 9.5);
        g.px(-4, 10, -5, 4, 21, 2).px(-5, 17, -4.5, 5, 21.5, 1.5);
        g.skin(RUST, 0);
        for (int s = -1; s <= 1; s += 2) g.px(s * 2.5 - 1.8, 0, 5.6, s * 2.5 + 1.8, 2.4, 11.5);
        g.skin(COPPER, 0).px(-1, 21, -3, 1, 24, -1).px(-1.6, 21.5, -3.6, 1.6, 22.2, -.4);
        // What is left of a good blazer: the badge, the buttons and the cuffs.
        g.skin(CLOTH, RIBBON).px(1.4, 17, 2, 3.4, 19.5, 2.4).px(-1, 14, 2, 1, 21, 2.3);
        g.skin(COPPER, 0).px(1.9, 17.7, 2.3, 2.9, 18.7, 2.7);
        for (int s = -1; s <= 1; s += 2) {
            g.skin(MOSS, 0).px(s * 5.8 - 1.4, 13, -3, s * 5.8 + 1.4, 20.5, 0).px(s * 5.8 - 1.3, 13, 0, s * 5.8 + 1.3, 15.6, 5);
            g.skin(CLOTH, 0xE8E0CC).px(s * 5.8 - 1.5, 12.8, 5, s * 5.8 + 1.5, 15.8, 6);
            g.skin(MOSS, 0).px(s * 5.4 - 1.2, 13.2, 6, s * 5.4 + 1.2, 15.2, 8);
        }
        g.push();
        g.at().move(0, 24 / 16., -2 / 16.).y(lean * .5).x(kind == 1 ? .3 : .05).z(lean * .08);
        g.skin(MOSS, 0).px(-3.5, 0, -3.5, 3.5, 7, 3.5).px(-1, 1.6, 3.5, 1, 3.6, 4.5);
        g.skin(COPPER, 0).px(-3.4, 3.4, 3.5, 3.4, 4, 4);
        for (int s = -1; s <= 1; s += 2) g.skin(COPPER, 0).px(s * 2 - 1.4, 2.8, 3.5, s * 2 + 1.4, 5.4, 4).skin(PANE, 0).glow(.25).px(s * 2 - .9, 3.3, 3.9, s * 2 + .9, 4.9, 4.2);
        if (kind != 4) {
            g.skin(CLOTH, STRAW).px(-6, 7, -5.5, 6, 7.9, 5.5).px(-5.5, 7, -6, 5.5, 7.9, 6).px(-3.6, 7.9, -3.6, 3.6, 11, 3.6);
            g.skin(CLOTH, RIBBON).px(-3.8, 7.9, -3.8, 3.8, 9, 3.8);
        } else {
            // His has blown away, and something has moved in.
            g.skin(HIVE, 0).px(-3, 7, -3, 3, 8.4, 3).skin(CERAMIC, 0).px(-1.6, 8.2, -1, -.2, 9.6, .4).px(.3, 8.2, -.6, 1.6, 9.5, .8);
        }
        g.pop();
        if (kind == 0 || kind == 4) {
            g.skin(CERAMIC, 0).px(-7.6, 15.2, 5, -3.6, 15.8, 9).px(-6.8, 15.8, 5.8, -4.4, 17.8, 8.2);
            g.skin(MOSS, 0).px(-6.3, 17.4, 6.3, -4.9, 18.2, 7.7);
        } else if (kind == 1) g.skin(TICKET, 0).px(-6.5, 14, 8, 6.5, 22, 8.4);
        else if (kind == 2) {
            g.push();
            g.at().move(0, 17 / 16., 7 / 16.);
            wood(g);
            g.pop();
        } else if (kind == 3) {
            // Clapping, for as long as it takes.
            g.skin(MOSS, 0).px(-4, 15, 7, 0, 17, 9).px(.2, 15, 7, 4, 17, 9);
        }
        for (int i = 0; i < 2; i++) {
            g.push();
            g.at().move(r(q, -.2, .2), 1.32, -.1).y(r(q, -2, 2)).x(-1);
            g.skin(LEAF, green(q)).bend(0, .15).leaf(r(q, .25, .4), .16, LANCE, 2, .4, .1);
            g.bend(0, 0);
            g.pop();
        }
    }

    /** What he does when there is no lawn left to do. */
    private static void topiary(Geo g, Random q, int kind) {
        g.skin(CERAMIC, 0).px(-13, 0, -13, 13, 11, 13).px(-14, 11, -14, 14, 14, 14);
        g.skin(COPPER, 0).px(-13.4, 4, -13.4, 13.4, 5.6, 13.4);
        g.skin(LOAM, 0).px(-12, 13, -12, 12, 14.6, 12);
        g.skin(ROOT, 0);
        for (int i = 0; i < 3; i++) g.tube(new double[][]{{.55 - i * .5, .85, .8, .06}, {.5 - i * .5, .9, .92, .09}, {.42 - i * .42, .3, .88, .07}, {.6 - i * .5, .02, 1.05, .04}}, 4);
        g.at().move(0, 14 / 16., 0);
        if (kind == 0) {
            g.skin(ROOT, 0).tube(new double[][]{{0, 0, 0, .16}, {.04, 2, 0, .13}, {0, 4.6, 0, .08}}, 4);
            double[][] tiers = {{.4, 1.15, .7}, {1.6, .9, .6}, {2.65, .66, .5}};
            for (double[] t : tiers) g.skin(MOSS, 0).lathe(new double[][]{{t[1] * .8, t[0]}, {t[1], t[0] + .2}, {t[1], t[0] + t[2] - .15}, {t[1] * .7, t[0] + t[2]}}, 8);
            g.push();
            g.at().move(0, 3.9, 0);
            g.skin(MOSS, 0).ball(.42, .42, .42, 8);
            g.pop();
        } else if (kind == 1) {
            g.skin(ROOT, 0).tube(new double[][]{{0, 0, 0, .14}, {0, 4.4, 0, .06}}, 4);
            double[][] w = new double[34][];
            for (int i = 0; i < w.length; i++) {
                double t = i / 33., a = t * 19;
                w[i] = new double[]{Math.cos(a) * .62 * (1.08 - t), .35 + t * 3.9, Math.sin(a) * .62 * (1.08 - t), .46 * (1.12 - t)};
            }
            g.skin(MOSS, 0).tube(w, 6);
        } else if (kind == 2) {
            // A swan, or a hand. He has never said.
            g.skin(MOSS, 0).lathe(new double[][]{{.6, .1}, {.95, .5}, {1.0, 1.1}, {.6, 1.5}}, 8);
            g.tube(curve(12, new double[]{0, 1.2, .5, .36}, new double[]{0, 2.0, 1.0, .28}, new double[]{0, 3.0, .75, .22}, new double[]{0, 3.7, .35, .2}, new double[]{0, 3.75, .95, .24}), 6);
            g.skin(COPPER, 0).px(-1.5, 58, 18, 1.5, 60, 25);
            for (int i = -2; i <= 2; i++) {
                g.push();
                g.at().move(i * .22, 1.1, -.5).z(-i * .34).x(-.5);
                g.skin(MOSS, 0).px(-3, 0, -2, 3, 26 - Math.abs(i) * 4, 1);
                g.pop();
            }
        } else {
            // Himself, as he likes to think of it: about to let go.
            g.skin(MOSS, 0).px(-7, 0, -8, -2, 18, -2).px(2, 0, 2, 7, 12, 8).px(2, 10, -4, 7, 18, 8);
            g.push();
            g.at().move(0, 1.05, -.1).x(.55);
            g.px(-8, 0, -5, 8, 20, 5).px(-10, 14, -4, 10, 21, 4);
            g.pop();
            g.push();
            g.at().move(0, 2.2, .75).x(.1);
            g.px(-5, 0, -5, 5, 10, 5).skin(CLOTH, STRAW).px(-8, 10, -8, 8, 11, 8).px(-5, 11, -5, 5, 15, 5).skin(CLOTH, RIBBON).px(-5.3, 11, -5.3, 5.3, 12.4, 5.3);
            g.pop();
            g.skin(MOSS, 0).px(7, 14, 12, 12, 32, 17).px(7, 12, 14, 12, 17, 27).px(-13, 18, -14, -8, 34, -9);
            g.push();
            g.at().move(.6, .95, 1.95);
            wood(g);
            g.pop();
        }
    }

    // ---- the way down

    /** What lies over the way down while there is something left to win. Whichever floor it is on, this knows how far it has got. */
    abstract static class Cover extends Actor {
        /** Long enough ago not to matter. */
        private static final int DONE = 1000;
        /** Ticks since the last fight here was won. */
        int since, before;
        private boolean looked;

        Cover(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        private boolean won() {
            ClientState.MapView m = ClientState.map;
            if (m == null) return false;
            for (ClientState.RoomView r : m.rooms)
                if (r.cleared && Math.abs(m.ox + r.x * FloorLayout.CELL + FloorLayout.CELL / 2 - x) < FloorLayout.CELL / 2 && Math.abs(m.oz + r.z * FloorLayout.CELL + FloorLayout.CELL / 2 - z) < FloorLayout.CELL / 2) return true;
            return false;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            before = since;
            if (!won()) since = before = 0;
            else if (!looked) since = before = DONE;
            else if (since < DONE && since++ == 0) begin(w);
            looked = true;
        }

        void begin(World w) {}

        /** From 0 to 1 between two moments, gently at both ends. */
        final float over(float t, float from, float to) {
            float k = Math.max(0, Math.min(1, (before + (since - before) * t - from) / (to - from)));
            return k * k * (3 - 2 * k);
        }
    }

    /** A square of the best lawn in the city, which was only ever a lid. */
    static final class Reveal extends Cover {
        private static final double HALF = 2.5;
        private static final int STRIPS = 20, TREADS = 13, DAISIES = 54;
        private final float[][] daisies = new float[DAISIES][];

        Reveal(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            for (int i = 0; i < DAISIES; i++) {
                double a = rand.nextDouble() * Math.PI * 2, d = 3.9 + Math.sqrt(rand.nextDouble()) * 9.6;
                daisies[i] = new float[]{(float) (Math.cos(a) * d), (float) (Math.sin(a) * d), (float) (a * 7), .7f + rand.nextFloat() * .8f, (float) (12 + d * 4 + rand.nextInt(26))};
            }
        }

        @Override
        double radius() {
            return 15;
        }

        @Override
        void begin(World w) {
            w.playSound(x, y, z, Riftfall.ID + ":boss.keep.turf", 2.2f, 1, false);
        }

        @Override
        void shine(List<double[]> glows) {
            float k = over(1, 4, 40);
            if (k > 0) {
                glows.add(new double[]{x, y - 1.2, z, 3.4 * k});
                glows.add(new double[]{x, y + .8, z, 2.6 * k});
            }
        }

        private static final Maker STRIP = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = -2; i <= 2; i++) {
                    g.skin(Math.abs(i) < 2 ? MOWN_AWAY : MOWN, 0);
                    blade(g, i - .5, 0, i + .5, .25, i & 1, 0, false);
                }
                g.skin(LOAM, 0).block(-HALF + .03, -.14, 0, HALF - .03, TOP - .004, .25);
            }
        };
        private static final Maker ROLL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                roll(g, .5, HALF * 2);
            }
        };
        private static final Maker SEAM = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(GLOW, 0).glow(1);
                for (int s = -1; s <= 1; s += 2) g.block(s > 0 ? HALF - .045 : -HALF, .012, -HALF, s > 0 ? HALF : -HALF + .045, .016, HALF).block(-HALF, .012, s > 0 ? HALF - .045 : -HALF, HALF, .016, s > 0 ? HALF : -HALF + .045);
            }
        };
        /** Tiles, as every way down had once, and what has been leaning on the back of them. */
        private static final Maker WELL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int s = 0; s < 4; s++) {
                    g.push();
                    g.at().y(s * Math.PI / 2);
                    for (int i = 0; i < 5; i++) for (int k = 0; k < 9; k++) {
                        g.skin(GLAZE, k == 1 ? 0x2F8A68 : k == 2 ? 0x8E3A2C : Flora.shade(0xF0E2BC, 1 - k * .05)).glow(.62);
                        g.sheet(i - HALF, -k - 1, -HALF + .02, 1, 1, i % 2 * 16, k % 2 * 16, i % 2 * 16 + 16, k % 2 * 16 + 16);
                    }
                    // The lights were left on.
                    g.skin(GLOW, 0).glow(1).px(-37, -7, -39.5, 37, -5, -38);
                    g.skin(COPPER, 0).px(-40, -3, -40, 40, .25, -37).px(-40, -17, -39.6, 40, -15.6, -38.6).px(-40, -49, -39.6, 40, -47.6, -38.6);
                    double a = r(q, -1.5, 1.5);
                    g.skin(ROOT, 0).tube(curve(9, new double[]{a, -.3, -2.6, .16}, new double[]{a + .2, -1.6, -2.35, .15}, new double[]{a - .4, -3.4, -2.4, .12}, new double[]{a + .1, -5.6, -2.4, .08}, new double[]{a - .1, -7, -2.45, .03}), 6);
                    g.skin(SAP, 0).glow(.4).tube(curve(9, new double[]{a, -.4, -2.42, .05}, new double[]{a + .2, -1.6, -2.18, .05}, new double[]{a - .4, -3.4, -2.26, .045}, new double[]{a + .1, -5.6, -2.3, .04}), 4);
                    g.pop();
                }
                g.skin(GLOW, 0).glow(1).block(-HALF, -8.96, -HALF, HALF, -8.9, HALF);
                // Bars to walk on, for those who will not wait for the stairs.
                g.skin(COPPER, 0);
                for (int i = -4; i <= 4; i++) {
                    boolean in = Math.abs(i) < 3;
                    for (int s = -1; s <= 1; s += 2) {
                        double a = in ? 1.45 : 0;
                        g.block(i * .5 - .03, -.10, s > 0 ? a : -HALF, i * .5 + .03, -.01, s > 0 ? HALF : -a);
                        g.block(s > 0 ? a : -HALF, -.10, i * .5 - .03, s > 0 ? HALF : -a, -.01, i * .5 + .03);
                    }
                }
            }
        };
        private static final Maker NEWEL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                double[][] w = new double[16][], v = new double[40][];
                for (int i = 0; i < w.length; i++) w[i] = new double[]{Math.sin(i * 1.1) * .05, -9.5 + i * .62, Math.cos(i * 1.7) * .05, .30 + .05 * Math.sin(i * 1.9)};
                g.skin(ROOT, 0).tube(w, 8);
                for (int i = 0; i < v.length; i++) v[i] = new double[]{Math.cos(i * .5) * .38, -9 + i * .22, Math.sin(i * .5) * .38, .055};
                g.skin(SAP, 0).glow(.7).tube(v, 4);
                for (int i = 0; i < 5; i++) g.skin(COPPER, 0).lathe(new double[][]{{.44, -8.2 + i * 1.7}, {.44, -8.05 + i * 1.7}}, 8);
                // It opens out at the top to hold up whatever is going to sit there.
                for (int i = 0; i < 8; i++) {
                    g.push();
                    g.at().move(0, -.9, 0).y(i * Math.PI / 4);
                    g.skin(ROOT, 0).tube(new double[][]{{0, -.2, .2, .13}, {0, .1, .55, .12}, {0, .5, 1.0, .10}, {0, .78, 1.3, .07}}, 4);
                    g.pop();
                }
            }
        };
        private static final Maker TREAD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CERAMIC, 0).glow(.4).px(4, -1, -7, 37, 1, 7);
                g.skin(COPPER, 0).px(4, -2, 6, 37, 1.3, 8).px(4, -3, -6, 9, -1, 6);
                g.skin(GLOW, 0).glow(1).px(6, -2.6, 5, 36, -1.6, 6.4);
                g.skin(ROOT, 0).tube(new double[][]{{.2, -.5, 0, .10}, {.9, -.22, .1, .08}, {1.8, -.12, -.1, .05}}, 4);
            }
        };
        private static final Maker DAISY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0x9CC060).bend(0, .3).tube(new double[][]{{0, 0, 0, .035}, {.04, .3, .02, .03}, {0, .62, 0, .03}}, 4);
                for (int i = 0; i < 9; i++) {
                    g.push();
                    g.at().move(0, .62, 0).x(-.45).y(i * .698).x(.12);
                    g.skin(PETAL, 0xFFFCF0).glow(.4).bend(.3, .32).leaf(.27, .125, STRAP, 2, .1, .1);
                    g.pop();
                }
                g.at().move(0, .62, 0).x(-.45);
                g.skin(PETAL, 0xF0BC38).glow(.4).bend(.3, .3).px(-1.6, -.4, -1.6, 1.6, 1, 1.6);
                g.bend(0, 0);
            }
        };
        private static final Maker TUFT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(GRASS, 0x8CC858).bend(0, .45).tuft(0);
                g.bend(0, 0);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float rolled = over(t, 5, 38), lit = over(t, 2, 30);
            if (since > 0) {
                pen.glow(.25f + .75f * lit);
                pen.draw(piece("green.well", WELL), at);
                pen.draw(piece("green.newel", NEWEL), pen.copy(at).move(0, -1.6 * (1 - over(t, 26, 52)), 0));
                // One after another, round and down, each with the knock of something put back where it goes.
                for (int i = 0; i < TREADS; i++) {
                    float k = over(t, 12 + i * 2.6f, 20 + i * 2.6f);
                    if (k <= 0) continue;
                    pen.draw(piece("green.tread", TREAD), pen.copy(at).move(0, -.5 - i * .56, 0).y(Math.PI * .5 + i * .52).z(Math.sin(k * Math.PI) * .12 - (1 - k) * 1.5));
                }
                pen.glow(1);
            }
            double front = -HALF + rolled * (HALF * 2 + .9), high = Math.sqrt(.012 + rolled * .21);
            if (rolled < 1) for (int i = 0; i < STRIPS; i++) {
                double z = -HALF + i * .25;
                if (z + .3 >= front) pen.draw(piece("green.strip", STRIP), pen.copy(at).move(0, 0, z));
            }
            if (rolled > .001f) pen.draw(piece("green.roll", ROLL), pen.copy(at).move(0, high, front).x(rolled * 9).scale(1, high * 2, high * 2));
            if (since == 0) {
                pen.glow(.12f + .5f * beat());
                pen.draw(piece("green.seam", SEAM), at);
                pen.glow(1);
                return;
            }
            // Everything that was not allowed to.
            for (float[] d : daisies) {
                float k = over(t, d[4], d[4] + 9);
                if (k <= 0) continue;
                double s = d[3] * k * (1 + .35 * Math.sin(k * Math.PI));
                Place q = pen.copy(at).move(d[0], 0, d[1]).y(d[2]);
                pen.draw(piece("green.tuft", TUFT), pen.copy(q).scale(s * .6));
                pen.draw(piece("green.daisy", DAISY), q.scale(s));
            }
        }
    }
}
