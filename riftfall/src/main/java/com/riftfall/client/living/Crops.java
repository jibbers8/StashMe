package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.green;
import static com.riftfall.client.living.Flora.shade;
import static com.riftfall.client.living.Geo.*;

/** The city was asked to feed people, and nobody told it what they ate. */
final class Crops {
    private Crops() {}

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    static void grow(Geo g, Random q, Prop p) {
        switch (p.sort) {
            case CORN: corn(g, q); break;
            case BULBS: bulbs(g, q, p.dead); break;
            case MARROW: marrow(g, q); break;
            case CANES: canes(g, q); break;
            case CHANNEL: channel(g, q, p.path); break;
            default:
        }
    }

    /** The ridge a row is planted on, which runs from side to side. */
    private static void furrow(Geo g, Random q) {
        g.skin(LOAM, 0).px(-8, 0, -4, 8, 1.5, 4).px(-7, 1.5, -2.5, 7, 3, 2.5);
    }

    /** Ears, with teeth. */
    static void corn(Geo g, Random q) {
        furrow(g, q);
        int c = green(q), n = 1 + q.nextInt(2);
        for (int k = 0; k < n; k++) {
            double h = r(q, 1.7, 2.6), lean = r(q, -.10, .10);
            g.push();
            g.at().move(n == 1 ? 0 : k * .5 - .25, .15, r(q, -.1, .1)).y(q.nextDouble() * 6.3).z(lean);
            g.skin(STEM, shade(c, 1.1)).bend(0, .16).tube(new double[][]{{0, 0, 0, .06}, {0, h * .5, .02, .055}, {0, h, .05, .04}}, 4);
            for (int i = 0; i < 5; i++) {
                double y = h * (.12 + i * .19);
                g.push();
                g.at().move(0, y, 0).y(i * 2.6 + q.nextDouble() * .4).x(-r(q, .75, 1.05));
                g.skin(LEAF, shade(c, r(q, .8, 1.15))).bend(.05 * i, .16 + .04 * i).leaf(r(q, .8, 1.2), .17, LANCE, 4, r(q, 1.3, 1.9), 0);
                g.pop();
            }
            int ears = 1 + q.nextInt(2);
            for (int i = 0; i < ears; i++) {
                g.push();
                g.at().move(0, h * (.52 + i * .2), 0).y(i * 2.7 + 1).move(0, 0, .10).x(.38);
                g.bend(.10, .16).skin(COB, 0).px(-2, 2, -2, 2, 11, 2).px(-1, 11, -1, 1, 12, 1);
                // The husk, folded back out of the way of the teeth.
                g.skin(LEAF, shade(c, 1.2));
                for (int s = 0; s < 3; s++) {
                    g.push();
                    g.at().y(s * 2.09 + .5).move(0, .08, .06).x(-1.0);
                    g.leaf(.52, .22, OVAL, 3, .7, .2);
                    g.pop();
                }
                g.pop();
            }
            g.skin(FERN, 0xC8B070).bend(.16, .24);
            g.at().move(0, h - .05, .05).x(-1.35);
            g.leaf(.6, .3, STRAP, 3, .5, 0);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Somebody wrote bulbs on the order. */
    static void bulbs(Geo g, Random q, boolean dead) {
        furrow(g, q);
        int c = green(q);
        for (int k = 0; k < 2; k++) {
            double h = r(q, .28, .62), x = k * .5 - .25 + r(q, -.06, .06), z = r(q, -.06, .06);
            boolean out = dead || q.nextInt(5) == 0;
            g.push();
            g.at().move(x, .12, z).y(q.nextDouble() * 6.3);
            for (int i = 0; i < 3; i++) {
                g.push();
                g.at().y(i * 2.09).x(-r(q, .5, 1.0));
                g.skin(BLADE, shade(c, r(q, .85, 1.2))).bend(0, .1).leaf(r(q, .35, .6), .13, STRAP, 3, .9, 0);
                g.pop();
            }
            g.at().z(r(q, -.12, .12));
            g.skin(STEM, shade(c, 1.15)).bend(0, .08).tube(new double[][]{{0, 0, 0, .035}, {0, h, 0, .03}}, 4);
            g.at().move(0, h, 0);
            g.bend(.08, .10).skin(COPPER, 0).px(-1.5, 0, -1.5, 1.5, 1, 1.5).px(-2, 1, -2, 2, 2, 2).px(-1.5, 2, -1.5, 1.5, 3, 1.5);
            g.skin(out ? GLASS : GLOW, 0).glow(out ? 0 : 1).px(-2, 3, -2, 2, 4, 2).px(-3, 4, -3, 3, 8, 3).px(-2, 8, -2, 2, 9, 2);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Hooped, because they do not always stop when they are ripe. */
    static void marrow(Geo g, Random q) {
        int c = q.nextInt(3) == 0 ? 0xB08A48 : shade(GREENS_[q.nextInt(3)], r(q, .9, 1.1));
        double w = r(q, .40, .52), h = r(q, .34, .46);
        g.push();
        g.at().move(0, h * .9, 0).y(q.nextDouble() * 3).z(r(q, -.12, .12));
        g.skin(POD, c).ball(w * 1.25, h, w, 8);
        g.skin(COPPER, 0);
        for (int s = -1; s <= 1; s += 2) g.block(s * w * .55 - .04, -h * .93, -w * .90, s * w * .55 + .04, h * .93, w * .90);
        // It has split where the hoop is holding it, and it is not green inside.
        g.skin(FLESH, 0).block(-.05, h * .70, -w * .7, .06, h * 1.02, w * .5);
        g.skin(SAP, 0).block(-.02, h * .72, -w * .6, .03, h * 1.05, w * .35);
        g.at().move(w * 1.2, 0, 0);
        g.skin(COPPER, 0).px(-1, -3, -1, 3, -1, 1).px(1, -6, -1, 3, -3, 1).px(0, -1, -2, 1, 2, 2);
        g.pop();
        g.skin(STEM, c).tube(Geo.curve(9, new double[]{-w, h, 0, .05}, new double[]{-w - .3, h + .25, .2, .05}, new double[]{-w - .4, .1, .5, .045}, new double[]{-.2, .05, .8, .04}, new double[]{.6, .05, .7, .02}), 4);
        for (int i = 0; i < 5; i++) {
            double a = i * 1.257 + q.nextDouble();
            g.push();
            g.at().move(Math.cos(a) * .5, .05, Math.sin(a) * .5).y(Math.PI / 2 - a).x(-r(q, .5, 1.0));
            g.skin(LEAF, shade(green(q), r(q, .8, 1.1))).bend(0, .08).leaf(r(q, .5, .8), r(q, .4, .55), HEART, 3, 1.1, .2);
            g.pop();
        }
        g.bend(0, 0);
    }

    private static final int[] GREENS_ = {0x7C9A50, 0x5C8450, 0x8CA45C};

    /** Three canes and what has gone up them, with its pods hanging down inside. */
    static void canes(Geo g, Random q) {
        g.skin(LOAM, 0).px(-8, 0, -8, 8, 2, 8).px(-6, 2, -6, 6, 3, 6);
        double h = r(q, 2.6, 3.1);
        int c = green(q);
        for (int i = 0; i < 4; i++) {
            double a = i * 1.5708 + .78, x = Math.cos(a) * .48, z = Math.sin(a) * .48;
            g.skin(COPPER, 0).tube(new double[][]{{x, 0, z, .035}, {-x * .25, h, -z * .25, .035}}, 4);
            double[][] w = new double[15][];
            for (int k = 0; k < 15; k++) {
                double t = k / 14., b = k * 1.3 + i;
                w[k] = new double[]{x * (1 - t * 1.25) + Math.cos(b) * .08, t * h * .95, z * (1 - t * 1.25) + Math.sin(b) * .08, .03};
            }
            g.skin(STEM, c).tube(w, 4);
            for (int k = 1; k < 14; k += 2) {
                g.push();
                g.at().move(w[k][0], w[k][1], w[k][2]).y(Math.PI / 2 - a + r(q, -.9, .9)).x(-r(q, -.1, .6));
                g.skin(LEAF, shade(c, r(q, .8, 1.2))).bend(.02, .12).leaf(r(q, .35, .55), r(q, .28, .4), HEART, 3, 1.0, .15);
                g.pop();
            }
        }
        // They hang in pairs, and have knuckles.
        for (int i = 0; i < 5; i++) {
            double a = i * 2.4, d = r(q, .12, .3), y = h * r(q, .45, .8), l = r(q, .4, .7);
            g.skin(SKIN, 0xC09880).bend(0, .1).tube(new double[][]{{Math.cos(a) * d, y, Math.sin(a) * d, .045}, {Math.cos(a) * d * 1.3, y - l * .35, Math.sin(a) * d * 1.3, .06}, {Math.cos(a) * d * 1.2, y - l * .7, Math.sin(a) * d * 1.4, .05}, {Math.cos(a) * d * 1.5, y - l, Math.sin(a) * d * 1.4, .035}}, 4);
        }
        g.bend(0, 0);
    }

    /** A gutter, with sap going down it. Where the path drops, it falls. */
    static void channel(Geo g, Random q, double[][] p) {
        for (int i = 0; i < p.length - 1; i++) {
            double[] a = p[i], b = p[i + 1];
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.hypot(dx, dz), w = a[3];
            g.push();
            if (dy < -.6) {
                // Over the lip, a hand's breadth clear of the wall, and into the next.
                double x = a[0] + dx * .5, z = a[2] + dz * .5;
                g.at().move(x, 0, z).y(l < .01 ? 0 : Math.atan2(dx, dz));
                g.skin(HONEY, 0).glow(.55).block(-w * .62, b[1] + .10, -.06, w * .62, a[1] + .20, .03);
                g.glow(.8).block(-w * .30, b[1] + .10, -.09, w * .22, a[1] + .22, .06);
                g.glow(.4).block(-w, b[1] + .08, -.26, w, b[1] + .16, .24);
                g.skin(COPPER, 0).block(-w - .06, a[1] + .02, -l * .5 - .1, w + .06, a[1] + .09, -.02);
            } else {
                g.at().move(a[0], a[1], a[2]).y(Math.atan2(dx, dz)).x(-Math.atan2(dy, l));
                double e = Math.sqrt(l * l + dy * dy) + .06;
                boolean gone = q.nextInt(9) == 0;
                g.skin(i % 4 == 0 ? VERDIGRIS : COPPER, 0).block(-w - .10, 0, -.06, -w, .24, e).block(w, 0, -.06, w + .10, gone ? .10 : .24, e).block(-w, .02, -.06, w, .08, e);
                g.skin(HONEY, 0).glow(.55).block(-w, .08, -.05, w, .15, e);
                if (i % 3 == 0) g.skin(ROOT, 0).glow(0).block(-w - .15, -.02, e * .4, w + .15, .05, e * .4 + .14).block(-w - .16, 0, e * .4, -w - .06, .28, e * .4 + .14).block(w + .06, 0, e * .4, w + .16, .28, e * .4 + .14);
                if (gone) g.skin(HONEY, 0).glow(.35).block(w, .01, e * .2, w + .5, .04, e * .8);
                if (q.nextInt(4) == 0) {
                    g.at().move(-w - .12, .05, e * .5).y(q.nextDouble() * 6);
                    g.skin(GRASS, green(q)).bend(0, .3).tuft(q.nextInt(4));
                    g.bend(0, 0);
                }
            }
            g.pop();
        }
    }

    // ---- and what notices you

    static final class Cabbage extends Actor {
        private float lid, lastLid;
        private int blink = 90;

        Cabbage(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return .5;
        }

        @Override
        double radius() {
            return 1.5;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastLid = lid;
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y + .5, z);
            boolean seen = d < 8;
            if (seen) watch(me.posX, me.posY + 1.5, me.posZ, .4, .2f);
            pitch = Math.max(.15f, Math.min(1.2f, pitch));
            if (--blink < 0) blink = 60 + rand.nextInt(140);
            // Not when you are close enough to pick it.
            care += ((d < 1.7 ? 0 : seen ? 1 : 0) - care) * .12f;
            lid += ((blink < 4 ? 1 : 0) - lid) * .6f;
        }

        private static final Maker OUTER = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(LOAM, 0).px(-7, 0, -5, 7, 1.5, 5);
                for (int i = 0; i < 7; i++) {
                    g.push();
                    g.at().move(0, .06, 0).y(i * .8976 + q.nextDouble() * .3).x(-.2 - q.nextDouble() * .25);
                    g.skin(FROND, i % 3 == 0 ? 0x86A878 : 0x6A9468).bend(0, .03).leaf(.72, .62, ROUND, 4, -.5, .3);
                    g.pop();
                }
            }
        };
        private static final Maker INNER = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FROND, 0xA8C088).leaf(.58, .56, ROUND, 4, -1.5, .35);
            }
        };
        private static final Maker BALL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().scale(.72);
                eyeball(g);
                g.pop();
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("cabbage", OUTER), at);
            float c = mix(lastCare, care, t) * (1 - mix(lastLid, lid, t) * .8f), hit = beat() * .12f;
            if (c > .06f) pen.draw(piece("cabbage.eye", BALL), pen.copy(at).move(0, .34, 0).y(mix(lastYaw, yaw, t)).x(-mix(lastPitch, pitch, t)));
            Buffer l = piece("cabbage.leaf", INNER);
            for (int i = 0; i < 6; i++) pen.draw(l, pen.copy(at).move(0, .08, 0).y(i * 1.0472 + .3).move(0, 0, .16).x(-1.25 + c * .75 + hit + Math.sin(now * .05 + i + p.seed) * .02));
        }
    }

    /** As big as a van, and full. The hill would be bare without it, and so would a good deal else. */
    static final class Gourd extends Actor {
        Gourd(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 6;
        }

        @Override
        double chest() {
            return -.5;
        }

        /** How wide it is at a height, from its lip up to its stalk. */
        private static double girth(double y) {
            double[][] k = {{0, .55}, {.35, 1.25}, {1.0, 2.0}, {1.9, 2.35}, {2.8, 2.15}, {3.7, 1.5}, {4.4, .95}, {5.2, .72}, {6.0, .62}};
            for (int i = 0; i < k.length - 1; i++) if (y <= k[i + 1][0]) return k[i][1] + (k[i + 1][1] - k[i][1]) * Math.max(0, (y - k[i][0]) / (k[i + 1][0] - k[i][0]));
            return .6;
        }

        private static final int RIBS = 15;
        /** Rind, in long strips, with the light coming out between them. */
        private static final Maker RIND = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < RIBS; i++) {
                    double a = i * 6.283 / RIBS, c = Math.cos(a), s = Math.sin(a);
                    int rgb = shade(i % 3 == 0 ? 0xA89850 : i % 3 == 1 ? 0x6C8A48 : 0x587A4C, .85 + q.nextDouble() * .3);
                    for (double y = 0; y < 5.9; y += .5) {
                        double r0 = girth(y), r1 = girth(y + .5), w = 6.283 * Math.max(r0, r1) / RIBS * (y > 3.6 ? .56 : y < .4 ? .55 : .40), l = Math.hypot(.5, r1 - r0);
                        g.push();
                        g.at().move(0, y, 0);
                        Timber.stand(g.at(), new double[]{c * r0, 0, s * r0}, new double[]{-s, 0, c}, new double[]{c * (r1 - r0) / l, .5 / l, s * (r1 - r0) / l}, new double[]{-c * .5 / l, (r1 - r0) / l, -s * .5 / l});
                        g.skin(POD, rgb).block(-w, -.03, -.10 - (i % 2) * .07, w, l + .03, .12);
                        g.pop();
                    }
                }
            }
        };
        private static final Maker PULP = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                double[][] k = new double[13][];
                for (int i = 0; i < 13; i++) k[i] = new double[]{girth(i * .36) * .93, i * .36};
                g.skin(HONEY, 0).glow(.75).lathe(k, 16);
            }
        };
        /** Hoops, a tap, and the stalk, which goes up into the roof and is where it gets it from. */
        private static final Maker HARNESS = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int k = 0; k < 2; k++) {
                    double y = k == 0 ? 1.15 : 3.1, w = girth(y) + .17;
                    for (int i = 0; i < 16; i++) {
                        double a = i * .3927, l = w * .3927 * .55;
                        g.push();
                        g.at().move(Math.cos(a) * w, y, Math.sin(a) * w).y(Math.PI / 2 - a);
                        g.skin(i % 5 == 0 ? VERDIGRIS : COPPER, 0).block(-l, -.10, -.05, l, .10, .06);
                        if (i % 4 == 0) g.block(-.10, -.16, .05, .10, .16, .13);
                        g.pop();
                    }
                }
                for (int i = 0; i < 6; i++) {
                    double a = i * 1.0472, c = Math.cos(a), s = Math.sin(a);
                    g.skin(i % 3 == 0 ? FLESH : ROOT, 0).tube(Geo.curve(12, new double[]{c * 2.6, 9.0 + i % 2, s * 2.6, .34}, new double[]{c * 1.2, 7.6, s * 1.2, .30}, new double[]{Math.cos(a + .6) * .55, 6.2, Math.sin(a + .6) * .55, .26}, new double[]{Math.cos(a + 1.1) * .75, 4.9, Math.sin(a + 1.1) * .75, .20}, new double[]{Math.cos(a + 1.5) * 1.7, 3.7, Math.sin(a + 1.5) * 1.7, .13}, new double[]{Math.cos(a + 1.8) * 2.4, 2.4, Math.sin(a + 1.8) * 2.4, .06}), 4);
                }
                // The tap. Nobody can turn it off, which has not stopped them trying.
                g.skin(COPPER, 0).px(-7, -8, -7, 7, 4, 7).px(-5, -10, -5, 5, -8, 5).px(-3, -4, 7, 3, 2, 20).px(-3, -12, 14, 3, -4, 20);
                g.skin(VERDIGRIS, 0).px(-1, 2, 10, 1, 7, 12).px(-7, 7, 10, 7, 9, 12).px(-1, 7, 4, 1, 9, 18);
                g.skin(CERAMIC, 0).px(-8, 4, -8, 8, 6, 8);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float b = beat() + (float) Math.sin(now * .04 + p.seed) * .3f;
            Place full = pen.copy(at).scale(1 + b * .025, 1 - b * .012, 1 + b * .025);
            pen.glow(.8f + b * .35f);
            pen.draw(piece("gourd.pulp", PULP), full);
            pen.glow(1);
            pen.draw(piece("gourd.rind", RIND), full);
            pen.draw(piece("gourd.harness", HARNESS), at);
        }
    }

    /** A coat, a pole, and a lamp to keep an eye on things. It is on nobody's list of staff. */
    static final class Scarecrow extends Actor {
        Scarecrow(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = me != null && near(me, x, y + 1.5, z) < 14;
            care += ((seen ? 1 : 0) - care) * .05f;
            // Slowly enough that it might always have been facing that way.
            if (seen) watch(me.posX, me.posY + 1.5, me.posZ, 2.3, .03f);
        }

        private static final Maker BODY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(LOAM, 0).px(-7, 0, -7, 7, 3, 7);
                g.skin(ROOT, 0).tube(new double[][]{{.1, 0, 0, .10}, {-.04, 1.0, .02, .08}, {0, 2.1, 0, .07}}, 4);
                g.tube(new double[][]{{-.98, 1.78, .05, .045}, {-.4, 1.72, 0, .06}, {.4, 1.70, 0, .06}, {1.02, 1.60, .05, .045}}, 4);
                // Hi-vis, once.
                g.skin(CLOTH, 0xB88A34).px(-6, 14, -4, 6, 29, 4).px(-13, 24, -3, -6, 29, 3).px(6, 23, -3, 13, 28, 3);
                g.skin(CLOTH, 0xD8D4B8).px(-6.4, 18, -4.4, 6.4, 20, 4.4).px(-11, 23.6, -3.4, -9, 29.4, 3.4).px(9, 22.6, -3.4, 11, 28.4, 3.4);
                g.skin(DARK, 0).px(-.5, 14, 4, .5, 29, 4.3);
                g.skin(CLOTH, 0x8A6828).bend(0, .06).px(-6, 9, -4, -2, 14, 3).px(1, 10, -4, 5, 14, 4);
                g.bend(0, 0);
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
                    g.push();
                    g.at().move(s * .86, 1.68 - (s > 0 ? .06 : 0), 0).y(s * Math.PI / 2 + (i - 1.5) * .4).x(.1 * i);
                    g.skin(LEAF, green(q)).bend(0, .1).leaf(.5, .12, LANCE, 3, .6, 0);
                    g.pop();
                }
            }
        };
        private static final Maker HEAD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-5, 0, -5, 5, 2, 5).px(-6, 9, -6, 6, 11, 7).px(-3, 11, -3, 3, 13, 3);
                g.skin(CERAMIC, 0).px(-5, 2, -5, 5, 9, 4);
                g.skin(EYELET, 0).glow(.6).sheet(-5 / 16., 1.2 / 16, 4.4 / 16, .625, .625, 1, 1, 11, 11);
                g.skin(CLOTH, 0xB88A34).px(-7, 8.5, -7, 7, 9.5, 9);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("scarecrow", BODY), at);
            pen.glow(.7f + beat());
            pen.draw(piece("scarecrow.head", HEAD), pen.copy(at).move(0, 2.02, 0).y(mix(lastYaw, yaw, t)).z(.13 + Math.sin(now * .03) * .03));
            pen.glow(1);
        }
    }
}
