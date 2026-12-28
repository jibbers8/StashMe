package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.green;
import static com.riftfall.client.living.Flora.shade;
import static com.riftfall.client.living.Geo.*;

/** Trees at the size trees get to, and what they have grown round. */
final class Timber {
    private Timber() {}

    static void grow(Geo g, Random q, Prop p, double x, double z) {
        switch (p.sort) {
            case BOLE:
                g.chest(p.tx + x - p.x, p.tz + z - p.z, .8);
                bole(g, q, p.path);
                g.chest(0, 0, 0);
                break;
            case SWALLOWED: swallowed(g, q); break;
            default: Repairs.grow(g, q, p);
        }
    }

    /** Stands a model on axes of its own: x across, y along, z out. All of them a unit long. */
    static void stand(Place at, double[] o, double[] x, double[] y, double[] z) {
        float[] a = at.m.clone();
        for (int i = 0; i < 3; i++) {
            at.m[12 + i] += a[i] * o[0] + a[4 + i] * o[1] + a[8 + i] * o[2];
            at.m[i] = (float) (a[i] * x[0] + a[4 + i] * x[1] + a[8 + i] * x[2]);
            at.m[4 + i] = (float) (a[i] * y[0] + a[4 + i] * y[1] + a[8 + i] * y[2]);
            at.m[8 + i] = (float) (a[i] * z[0] + a[4 + i] * z[1] + a[8 + i] * z[2]);
        }
    }

    private static double[] cross(double[] a, double[] b) {
        return unit(new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]});
    }

    private static double[] unit(double[] a) {
        double l = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]) + 1e-9;
        return new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    private static double[] less(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    /** Bark in plates, each as long as an arm, standing off the wood in ridges. Down in the cracks between them is the sap. */
    static void bole(Geo g, Random q, double[][] p) {
        int n = p.length;
        double wide = 0;
        for (double[] k : p) wide = Math.max(wide, k[3]);
        double[][] in = new double[n][];
        for (int i = 0; i < n; i++) in[i] = new double[]{p[i][0], p[i][1], p[i][2], Math.min(.95, p[i][3] * .74)};
        g.skin(DARK, 0).tube(in, 4);
        // Which way is out, carried along the limb so that the grain never turns over.
        double[][] a = new double[n][], b = new double[n][];
        double[] was = null;
        for (int i = 0; i < n; i++) {
            double[] t = unit(less(p[Math.min(n - 1, i + 1)], p[Math.max(0, i - 1)]));
            if (was == null) was = Math.abs(t[1]) > .8 ? new double[]{1, 0, 0} : new double[]{0, 1, 0};
            b[i] = cross(t, was);
            a[i] = was = cross(b[i], t);
        }
        int strips = Math.max(7, (int) Math.round(wide * 6.283 / .44));
        double turn = q.nextDouble() * 6.283, twist = (q.nextDouble() - .5) * .05;
        int c = green(q);
        for (int s = 0; s < strips; s++) {
            double w0 = s * 6.283 / strips + turn;
            // Ridges run its whole length, and the plates are how they have broken up.
            double ridge = .10 * Math.sin(w0 * 3 + turn) + .07 * Math.sin(w0 * 7 - turn);
            for (int i = 0; i < n - 1; ) {
                double want = .7 + q.nextDouble() * 1.5, got = 0;
                int j = i;
                while (j < n - 1 && got < want) {
                    double[] d = less(p[j + 1], p[j]);
                    got += Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
                    j++;
                }
                double[] u = off(p[i], a[i], b[i], w0 + i * twist, ridge), v = off(p[j], a[j], b[j], w0 + j * twist, ridge), m = p[(i + j) / 2];
                double l = Math.sqrt(Math.pow(v[0] - u[0], 2) + Math.pow(v[1] - u[1], 2) + Math.pow(v[2] - u[2], 2)), w = 6.283 * Math.max(p[i][3], p[j][3]) / strips * .62;
                double[] y = unit(less(v, u)), mid = {(u[0] + v[0]) / 2, (u[1] + v[1]) / 2, (u[2] + v[2]) / 2}, x = cross(y, less(mid, m)), z = cross(x, y);
                g.push();
                stand(g.at(), u, x, y, z);
                double thick = .10 + q.nextInt(4) * .05;
                int k = q.nextInt(26);
                if (k == 0 && wide > .7) g.skin(SAP, 0).block(-w * .45, 0, -.12, w * .45, l, -.02);
                else {
                    boolean moss = z[1] > .55 && q.nextInt(5) < 3 || k == 1;
                    g.skin(moss ? MOSS : ROOT, 0).block(-w, -.04, -.25, w, l + .04, thick);
                    if (moss && k % 3 == 0) {
                        g.at().move(0, l * .5, thick).x(Math.PI / 2);
                        g.skin(k % 2 == 0 ? FERN : GRASS, shade(c, .9 + q.nextDouble() * .3)).bend(0, .3);
                        if (k % 2 == 0) g.leaf(.9, .6, STRAP, 4, 1.6, 0);
                        else g.tuft(q.nextInt(4));
                        g.bend(0, 0);
                    }
                }
                g.pop();
                i = j;
            }
        }
    }

    private static double[] off(double[] p, double[] a, double[] b, double w, double ridge) {
        double c = Math.cos(w) * p[3] * (1 + ridge), s = Math.sin(w) * p[3] * (1 + ridge);
        return new double[]{p[0] + a[0] * c + b[0] * s, p[1] + a[1] * c + b[1] * s, p[2] + a[2] * c + b[2] * s};
    }

    /** Left against the trunk for an afternoon, a long time ago. Faces +z, with the bark at the origin. */
    static void swallowed(Geo g, Random q) {
        int kind = q.nextInt(3);
        if (kind == 0) {
            // A bicycle, from the saddle forward.
            g.push();
            g.at().z(.22).y(-.35);
            for (int k = 0; k < 2; k++) {
                double cx = k == 0 ? -.72 : .72;
                double[][] w = new double[13][];
                for (int i = 0; i < 13; i++) w[i] = new double[]{cx + Math.cos(i * .5236) * .46, .46 + Math.sin(i * .5236) * .46, .22, .035};
                g.skin(DARK, 0).tube(w, 4);
                g.skin(COPPER, 0);
                for (int i = 0; i < 4; i++) g.tube(new double[][]{{cx + Math.cos(i * .785) * .44, .46 + Math.sin(i * .785) * .44, .22, .012}, {cx - Math.cos(i * .785) * .44, .46 - Math.sin(i * .785) * .44, .22, .012}}, 4);
            }
            g.skin(VERDIGRIS, 0).tube(new double[][]{{-.72, .46, .22, .04}, {-.28, 1.02, .22, .04}, {.52, 1.06, .22, .04}, {-.05, .42, .22, .04}, {-.28, 1.02, .22, .04}}, 4);
            g.tube(new double[][]{{.72, .46, .22, .035}, {.50, 1.22, .22, .035}}, 4);
            g.skin(COPPER, 0).block(.30, 1.20, 0, .52, 1.27, .62);
            g.skin(DARK, 0).block(-.46, 1.12, .12, -.14, 1.20, .32);
            g.pop();
        } else if (kind == 1) {
            // A letter box. It still has its mouth open.
            g.push();
            g.at().z(-.14).x(.10);
            g.skin(VERDIGRIS, 0).px(-9, 0, -4, 9, 22, 7).px(-7, 22, -4, 7, 25, 6);
            g.skin(COPPER, 0).px(-10, 14, 6, 10, 20, 8);
            g.skin(DARK, 0).px(-7, 15, 7, 7, 18, 8.5);
            g.skin(SIGN, 0).sheet(-6 / 16., 3 / 16., 7.2 / 16, .75, .5, 3, 2, 15, 13);
            g.skin(CERAMIC, 0).px(-3, 13, 8, 4, 17, 11);
            g.pop();
        } else {
            // The end of a bench, with the plate that says who it was given in memory of.
            g.push();
            g.at().z(.10).y(.25);
            g.skin(WOOD, 0);
            for (int i = 0; i < 3; i++) g.px(-14, 7, 1 + i * 5, 14 + i * 2, 9, 5 + i * 5);
            for (int i = 0; i < 2; i++) g.px(-14, 13 + i * 5, 1, 15, 17 + i * 5, 3);
            g.skin(COPPER, 0).px(12, 0, 1, 14, 7, 15).px(12, 7, 1, 14, 22, 3).px(-3, 14, 3, 4, 16, 3.6);
            g.pop();
        }
        // The lips of the bark, shut on it.
        g.skin(ROOT, 0);
        double[][] lip = new double[11][];
        double rx = kind == 1 ? .62 : 1.0, ry = kind == 1 ? .85 : .62, cy = kind == 1 ? .75 : .62;
        for (int i = 0; i < 11; i++) {
            double a = i * .6283 + .4;
            lip[i] = new double[]{Math.cos(a) * rx, cy + Math.sin(a) * ry, .06 + .05 * Math.sin(i * 2.1), .19 + .07 * Math.sin(i * 1.3 + rx)};
        }
        g.tube(lip, 4);
        for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + q.nextDouble(), r = kind == 1 ? .4 : .62;
            g.tube(new double[][]{{Math.cos(a) * rx, cy + Math.sin(a) * ry, .1, .17}, {Math.cos(a) * r, cy + Math.sin(a) * ry * .6, .34, .13}, {Math.cos(a) * r * .5, cy + Math.sin(a) * ry * .3, .38, .06}}, 4);
        }
    }

    /** There was a street lamp here before there was a tree. The tree has kept it alight, and kept it. */
    static final class Heart extends Actor {
        Heart(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
        }

        private static final Maker LANTERN = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(GLOW, 0).glow(1).px(-5, -7, -5, 5, 6, 5);
                g.skin(COPPER, 0).px(-7, 6, -7, 7, 8, 7).px(-5, 8, -5, 5, 11, 5).px(-2, 11, -2, 2, 30, 2).px(-7, -9, -7, 7, -7, 7).px(-3, -12, -3, 3, -9, 3);
                for (int i = 0; i < 4; i++) g.px(i % 2 * 11 - 6.5, -7, i / 2 * 11 - 6.5, i % 2 * 11 - 4.5, 6, i / 2 * 11 - 4.5);
            }
        };
        /** Resin, in lumps, that has run down over the lamp and set. */
        private static final Maker RESIN = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                double[][] at = {{-.42, .30, .1, .34}, {.40, .12, -.18, .38}, {.05, -.62, .2, .36}, {-.22, -.48, -.40, .30}, {.30, .46, .38, .26}, {-.10, .62, -.34, .32}, {.10, -1.12, 0, .22}, {-.50, -.12, -.2, .24}, {.1, -1.45, .02, .12}};
                for (double[] a : at) {
                    g.push();
                    g.at().move(a[0], a[1], a[2]);
                    g.skin(HONEY, 0).glow(.72).ball(a[3], a[3] * 1.15, a[3], 8);
                    g.pop();
                }
            }
        };
        /** What holds it, and what it feeds. */
        private static final Maker CAGE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 5; i++) {
                    double a = i * 1.2566 + .4, c = Math.cos(a), s = Math.sin(a), k = 1.10 + q.nextDouble() * .25;
                    double[][] w = Geo.curve(14, new double[]{c * 2.9, 3.2 + i % 3 * .5, s * 2.9, .30}, new double[]{c * 1.5, 2.1, s * 1.5, .22}, new double[]{Math.cos(a + .3) * .95 * k, .7, Math.sin(a + .3) * .95 * k, .17}, new double[]{Math.cos(a + .7) * .88 * k, -.5, Math.sin(a + .7) * .88 * k, .13}, new double[]{Math.cos(a + 1.2) * .25, -1.25, Math.sin(a + 1.2) * .25, .05});
                    g.skin(i % 3 == 1 ? FLESH : ROOT, 0).tube(w, 4);
                    if (i % 2 == 0) {
                        for (double[] m : w) {
                            m[1] -= m[3];
                            m[3] = .05;
                        }
                        g.skin(SAP, 0).tube(w, 4);
                    }
                }
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float b = beat() + (float) Math.sin(now * .05) * .15f;
            pen.draw(piece("heart.cage", CAGE), at);
            pen.glow(.85f + b * .3f);
            pen.draw(piece("heart.lamp", LANTERN), pen.copy(at).scale(1.35));
            pen.draw(piece("heart.resin", RESIN), pen.copy(at).scale(1.35).scale(1 + b * .07, 1 - b * .04, 1 + b * .07));
            pen.glow(1);
        }
    }
}
