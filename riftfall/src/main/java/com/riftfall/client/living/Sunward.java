package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;

/** What was put up to look at the sun. */
final class Sunward {
    private Sunward() {}

    static Actor of(Prop p, double x, double y, double z) {
        return p.sort == Prop.Sort.PANEL ? new Panel(p, x, y, z) : new Pile(p, x, y, z);
    }

    /** Seven blocks wide, facing +z, and not a pane of it the same as the next. Some are out, and what was outside is on its way in. */
    static void lights(Geo g, Random q, double h) {
        int[] cold = {0x9CC4C8, 0xB4D4D0, 0x84B0B8, 0xA4CCBC, 0xC4DCD0};
        int rows = (int) Math.round(h);
        for (int x = -3; x <= 3; x++) for (int y = 0; y < rows; y++) {
            int arch = rows - y, a = Math.abs(x);
            if (a == 3 && arch < 3 || a == 2 && arch < 2) continue;
            if (q.nextInt(9) == 0) {
                g.push();
                g.at().move(x, y + .3, -.1).x(-.3);
                g.skin(LEAF, green(q)).leaf(1.3, .7, OVAL, 3, 1.4, .2);
                g.pop();
                continue;
            }
            // Brighter the higher up, which is where it comes from.
            g.skin(SKIN, cold[q.nextInt(5)]).glow(.45 + .5 * y / rows).px(x * 16 - 7.4, y * 16 + .6, -1, x * 16 + 7.4, y * 16 + 15.4, 0);
        }
        for (int x = -3; x <= 4; x++) {
            double b = (x - .5), top = rows - (Math.abs(b) > 3 ? 2 : Math.abs(b) > 2 ? 1 : 0), w = Math.sin(x * 2.3) * .12;
            if (x % 2 == 0) g.skin(ROOT, 0).tube(new double[][]{{b, 0, .05, .12}, {b + w, top * .35, .10, .09}, {b - w, top * .7, .05, .08}, {b, top, 0, .12}}, 4);
            else g.skin(COPPER, 0).px(b * 16 - 1, 0, -1.5, b * 16 + 1, top * 16, 1);
        }
        for (int y = 2; y < rows; y += 3) g.skin(COPPER, 0).px(-56, y * 16 - 1, -1.5, 56, y * 16 + 1, 1.2);
    }

    /**
     * Three blocks of glass on a stalk, which goes over from one side to the other as you do. It turns about its length and nothing else, so that
     * it never reaches further than the ground it stands on.
     */
    private static final class Panel extends Actor {
        /** Where it turns. The high ones clear the heads of anything that walks, even stood on edge. */
        private static final double LOW = 1.12, HIGH = 3.35;
        private final boolean tall, eye;
        private final double hub;
        /** How far over it is: 0 lies open to the roof, and a quarter turn either way is upright. */
        private float over, lastOver;

        Panel(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            tall = p.kind > 0;
            eye = p.seed % 3 == 0 && !p.dead;
            hub = tall ? HIGH : LOW;
            over = lastOver = rest();
        }

        /** Towards the windows, which its front is not always. */
        private float rest() {
            return p.dead ? 1.25f : (float) Math.signum(p.tx) * .75f;
        }

        @Override
        double radius() {
            return 3;
        }

        @Override
        double chest() {
            return hub;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOver = over;
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : Math.hypot(me.posX - x, me.posZ - z);
            boolean seen = d < 24 && !p.dead;
            care += ((seen && d < 9 ? 1 : 0) - care) * .08f;
            float to = rest(), side = 0;
            if (seen) {
                double a = Math.toRadians(p.yaw), on = -(me.posX - x) * Math.sin(a) + (me.posZ - z) * Math.cos(a), off = (me.posX - x) * Math.cos(a) + (me.posZ - z) * Math.sin(a);
                to = (float) Math.atan2(on, Math.max(.35 + d * .10, me.posY + 1.4 - y - hub));
                side = (float) Math.max(-.16, Math.min(.16, Math.atan2(off, Math.abs(on) + 2) * .3 * Math.signum(on)));
            }
            to = Math.max(-1.3f, Math.min(1.3f, to));
            // Those further off get the news later, so that it goes over the field like wind.
            over += (to - over) * (float) Math.max(.025, .17 - d * .009);
            yaw += (side - yaw) * .06f;
        }

        private static final Maker[] STALK = {stalk(LOW), stalk(HIGH)};

        private static Maker stalk(final double h) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    boolean one = h == HIGH;
                    for (int s = one ? 0 : -1; s <= (one ? 0 : 1); s++) {
                        double x = s * 1.12, k = one ? .24 : s == 0 ? .17 : .11, out = s == 0 ? .5 : .34;
                        g.skin(ROOT, 0).tube(new double[][]{{x + out * .6, -.12, out, k * .5}, {x + .10, .16, .08, k}, {x, h * .55, 0, k * .85}, {x * (s == 0 ? 1 : 1.12), h, 0, k * .8}}, 4);
                        g.tube(new double[][]{{x - out, -.12, -out * .7, k * .5}, {x - .08, .20, -.05, k * .8}, {x, h * .4, 0, k * .7}}, 4);
                        if (s == 0) g.skin(SAP, 0).tube(new double[][]{{x + .16, .15, .20, .035}, {x + .02, h * .5, .17, .035}, {x, h * .9, .15, .03}}, 4);
                    }
                    // What it was sold with.
                    g.skin(CERAMIC, 0).px(-7, 0, -7, 7, 3, 7).skin(COPPER, 0).px(-5, 3, -5, 5, 5, 5).px(-26, h * 16 - 1.5, -1.5, 26, h * 16 + 1.5, 1.5);
                    // One leg has to hold out its arms to carry what three did.
                    if (one) for (int s = -1; s <= 1; s += 2) g.skin(ROOT, 0).tube(new double[][]{{0, h * .72, 0, .15}, {s * .5, h * .86, .04, .12}, {s * 1.25, h - .04, 0, .09}}, 4);
                    for (int i = 0; i < 6; i++) {
                        g.push();
                        g.at().move((i - 2.5) * .5, 0, (i % 2 - .5) * .5).y(i * 2.1).x(-.6);
                        g.skin(LEAF, green(q)).bend(0, .2).leaf(r(q, .4, .75), .22, STRAP, 3, 1.4, .2);
                        g.pop();
                    }
                    g.bend(0, 0);
                }
            };
        }

        private static double r(Random q, double a, double b) {
            return a + q.nextDouble() * (b - a);
        }

        /** Lies flat with its face up, a hand's breadth over its hinge, which runs along x. Leaflets in pairs, the way a mimosa has them. */
        private static Maker face(final boolean tall, final int look, final boolean dead) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    double reach = tall ? 22 : 15;
                    int n = 5;
                    for (int s = -1; s <= 1; s += 2) for (int i = 0; i < n; i++) {
                        boolean gone = dead ? q.nextInt(4) > 0 : look > 0 && q.nextInt(8) == 0;
                        // Fuller in the middle, and no two the same.
                        double x = (i - 2) * 9.6, w = 4.7, l = reach - Math.abs(i - 2) * (tall ? 2.5 : 1.5) + q.nextInt(4) - 2;
                        g.push();
                        g.at().move(x / 16, .13, 0).x(s < 0 ? .05 : -.05).z(-(i - 2) * .02);
                        double a = s < 0 ? -1 : 1;
                        if (!gone) {
                            slab(g, CELLS, w, 1, l - 5, .4, 1, a);
                            slab(g, CELLS, w - 1, l - 5, l - 2, .4, 1, a);
                            slab(g, CELLS, w - 2.6, l - 2, l, .4, 1, a);
                            slab(g, FLESH, w - .6, 1, l - 4, -.8, .4, a);
                        }
                        g.skin(ROOT, 0).tube(new double[][]{{0, -.05, 0, .06}, {0, -.07, a * l * .55 / 16, .05}, {0, gone ? -.16 : -.05, a * (l + 1) / 16, .025}}, 4);
                        if (gone) for (int k = 1; k < 4; k++) g.tube(new double[][]{{-.02, -.06, a * l * k / 64, .025}, {(k % 2 == 0 ? -1 : 1) * .24, -.08, a * (l * k / 64 + .16), .02}}, 4);
                        g.pop();
                    }
                    g.skin(COPPER, 0).px(-25, -1, -1.5, 25, 2.6, 1.5);
                    g.skin(SAP, 0).px(-22, 2.6, -.5, 22, 3.2, .5);
                    for (int i = -2; i < 2; i++) g.skin(ROOT, 0).px(i * 9.6 + 3, -1.5, -2, i * 9.6 + 6, 3, 2);
                }
            };
        }

        private static void slab(Geo g, int skin, double w, double z0, double z1, double y0, double y1, double a) {
            g.skin(skin, 0).glow(skin == CELLS ? .16 : 0).px(-w, y0, Math.min(z0 * a, z1 * a), w, y1, Math.max(z0 * a, z1 * a));
        }

        private static final Maker[][] FACE = {{face(false, 0, false), face(false, 1, false), face(false, 2, false), face(false, 3, true)}, {face(true, 0, false), face(true, 1, false), face(true, 2, false), face(true, 3, true)}};
        private static final Maker LID = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(-Math.PI / 2);
                eyeball(g);
                g.pop();
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            int k = tall ? 1 : 0, look = p.dead ? 3 : p.seed / 7 % 3;
            pen.draw(piece("panel.stalk" + k, STALK[k]), at);
            float hit = p.dead ? 0 : beat(), sway = p.dead ? 0 : (float) Math.sin(now * .035 + p.seed) * .03f;
            Place h = pen.copy(at).move(0, hub, 0).y(mix(lastYaw, yaw, t)).x(mix(lastOver, over, t) + sway + hit * .05 * Math.signum(over));
            pen.draw(piece("panel" + k + look, FACE[k][look]), h);
            if (eye) pen.draw(piece("panel.eye", LID), pen.copy(h).move(0, .20, 0).scale(1, .3 + .7 * Math.min(1, mix(lastCare, care, t) + hit), 1));
        }
    }

    /** Copper, meat, clay, and again: the oldest kind of battery there is. It fills with every beat, and has to spread its plates to do it. */
    private static final class Pile extends Actor {
        private static final int PLATES = 9;

        Pile(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 6;
        }

        @Override
        double chest() {
            return 2;
        }

        private static final Maker FOOT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CERAMIC, 0).lathe(new double[][]{{1.05, 0}, {1.05, .25}, {.85, .4}}, 12);
                for (int i = 0; i < 7; i++) {
                    double a = i * .9 + .2, c = Math.cos(a), s = Math.sin(a), b = a + .5;
                    g.skin(ROOT, 0).tube(new double[][]{{c * 1.0, 1.3, s * 1.0, .07}, {c * 1.05, .5, s * 1.05, .14}, {Math.cos(b) * 1.35, .12, Math.sin(b) * 1.35, .12}, {Math.cos(b + .2) * 1.9, -.06, Math.sin(b + .2) * 1.9, .06}}, 4);
                }
                // Three rods to keep it in line, one of them long since given up on.
                for (int i = 0; i < 3; i++) {
                    double a = i * 2.094 + .9;
                    if (i == 1) g.skin(ROOT, 0).tube(new double[][]{{Math.cos(a) * .98, 0, Math.sin(a) * .98, .08}, {Math.cos(a + .2) * 1.12, 2.2, Math.sin(a + .2) * 1.12, .10}, {Math.cos(a) * .98, 5.4, Math.sin(a) * .98, .12}}, 4);
                    else g.skin(COPPER, 0).tube(new double[][]{{Math.cos(a) * 1.0, 0, Math.sin(a) * 1.0, .05}, {Math.cos(a) * 1.0, 5.4, Math.sin(a) * 1.0, .05}}, 4);
                }
            }
        };
        private static final Maker CORE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(GLOW, 0).glow(1).lathe(new double[][]{{.52, 0}, {.52, 1}}, 10);
            }
        };

        private static Maker plate(final int k) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    if (k == 0) g.skin(COPPER, 0).lathe(new double[][]{{.92, 0}, {.92, .14}}, 12).skin(VERDIGRIS, 0).px(4, -.4, 9, 11, 2.6, 13);
                    else if (k == 1) {
                        g.skin(FLESH, 0).lathe(new double[][]{{.74, 0}, {.84, .08}, {.86, .20}, {.76, .28}}, 12);
                        for (int i = 0; i < 5; i++) g.px(Math.cos(i * 1.3) * 12.5 - 1.5, -2 - i % 3, Math.sin(i * 1.3) * 12.5 - 1.5, Math.cos(i * 1.3) * 12.5 + 1.5, 3, Math.sin(i * 1.3) * 12.5 + 1.5);
                    } else g.skin(CERAMIC, 0).lathe(new double[][]{{.80, 0}, {.88, .05}, {.80, .12}}, 12);
                }
            };
        }

        private static final Maker[] PLATE = {plate(0), plate(1), plate(2)};
        private static final double[] THICK = {.16, .28, .14};

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("pile.foot", FOOT), at);
            double y = .40, room = p.ty - p.y, gap = Math.max(.08, (room - 1.9 - PLATES * .195) / PLATES);
            float full = beat();
            pen.glow(p.dead ? 0 : .42f + .7f * full);
            pen.draw(piece("pile.core", CORE), pen.copy(at).move(0, .3, 0).scale(1, room - .3, 1));
            pen.glow(1);
            for (int i = 0; y < room - .3 && i < 40; i++) {
                float hit = p.dead ? 0 : Living.INSTANCE.pulsed(along + i * .35f), breath = (float) Math.sin(now * .05 - i * .35 + p.seed) * .5f + .5f;
                int k = i % 3;
                double w = k == 1 ? 1 + hit * .16 + breath * .05 : 1;
                pen.draw(piece("pile.plate" + k, PLATE[k]), pen.copy(at).move(((p.seed >> i % 13 & 3) - 1.5) * .03, y, ((p.seed >> i % 11 & 3) - 1.5) * .03).y(i * .8).scale(w, k == 1 ? 1 + hit * .3 : 1, w));
                y += THICK[k] + gap * (.55 + hit * .5 + breath * .12);
            }
        }
    }
}
