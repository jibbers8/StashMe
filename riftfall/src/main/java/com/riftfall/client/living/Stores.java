package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;

/** The inside of a shop and of a left luggage office, by somebody who has only had them described to it. */
final class Stores {
    private Stores() {}

    static void grow(Geo g, Random q, Prop p, double h) {
        switch (p.sort) {
            case SHELVES: shelves(g, q, p.kind); break;
            case COUNTER: counter(g, q); break;
            case SHOPPER: shopper(g, q, p.kind); break;
            case PRICE: price(g, q, h); break;
            case LOCKER: lockers(g, q, (int) Math.round(h), p.kind); break;
            case LEFT_BEHIND: luggage(g, q, p.kind); break;
            case LADDER: ladder(g, q, h); break;
            default:
        }
    }

    static Actor of(Prop p, double x, double y, double z) {
        return p.sort == Prop.Sort.CAROUSEL ? new Carousel(p, x, y, z) : p.sort == Prop.Sort.TILL ? new Till(p, x, y, z) : new Hatch(p, x, y, z);
    }

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    // ---- the shop

    private static final int[] JARS = {0x9C8248, 0x5E8478, 0x8E9A78, 0xA47C68};

    /** Three blocks wide and as high, its back to the wall, facing +z. */
    private static void shelves(Geo g, Random q, int kind) {
        g.skin(DARK, 0).px(-25, 0, -8, 25, 50, -6);
        for (int s = -1; s <= 1; s += 2) g.skin(ROOT, 0).tube(new double[][]{{s * 1.70, -.1, .15, .12}, {s * 1.62, .5, 0, .14}, {s * 1.66, 1.8, -.02, .10}, {s * 1.58, 3.0, 0, .13}, {s * 1.2, 3.5, -.1, .10}, {s * .4, 3.62, -.1, .06}}, 4);
        for (int k = 0; k < 4; k++) {
            double y = k * 15 + 3, sag = k == 1 ? .03 : 0;
            g.push();
            g.at().move(0, y / 16, 0).z(sag);
            g.skin(WOOD, 0).px(-26, 0, -7, 26, 2, 6);
            g.pop();
            if (kind == 1) {
                // Sold out, but not of prices.
                for (int i = 0; i < 6; i++) if (q.nextInt(6) > 0) Street.ticket(g, q, -1.35 + i * .54 + r(q, -.05, .05), y / 16 + .14, .42);
                if (k == 2) sleeper(g, q, r(q, -.8, .8), y / 16 + .125);
                continue;
            }
            if (k == 3) {
                for (int i = 0; i < 3; i++) luggageOn(g, q, -1.0 + i + r(q, -.1, .1), (y + 2) / 16, i);
                continue;
            }
            for (int i = 0; i < 5; i++) {
                double x = -1.28 + i * .64;
                g.push();
                g.at().move(x + r(q, -.04, .04), (y + 2) / 16, -.05).y(r(q, -.2, .2));
                if (kind == 0) jar(g, q, (i + k) % 5);
                else if (kind == 2) {
                    if (i % 2 == 0 || k == 1) {
                        g.at().scale(.62);
                        Street.goods(g, q, (i + k * 2) % 7 == Street.EYES || (i + k * 2) % 7 == Street.MEAT ? Street.BOOTS : (i + k * 2) % 7, 0);
                    }
                } else {
                    // Seeds, each in its own drawer, and not all of them willing to stay in it.
                    for (int j = 0; j < 2; j++) {
                        boolean out = q.nextInt(4) == 0;
                        double z = out ? 5 : 0;
                        g.skin(WOOD, 0).px(-4.6, j * 6 + .3, -5, 4.6, j * 6 + 5.7, 4 + z).skin(COPPER, 0).px(-1, j * 6 + 2, 4 + z, 1, j * 6 + 3.6, 5 + z);
                        if (out) Street.sprout(g, q, j * .375 + .3);
                    }
                }
                g.pop();
            }
            for (int i = 0; i < 3; i++) if (q.nextInt(3) > 0) Street.ticket(g, q, -1.1 + i * 1.05 + r(q, -.2, .2), y / 16 + .1, .42);
        }
        for (int i = 0; i < 4; i++) {
            g.push();
            g.at().move(r(q, -1.4, 1.4), 3.05, .1).y(r(q, -.5, .5)).x(-.2);
            g.skin(LEAF, green(q)).bend(0, .15).leaf(r(q, .5, .9), .4, OVAL, 3, 1.6, .2);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Whatever is in it is looking the other way, mostly. */
    private static void jar(Geo g, Random q, int k) {
        double h = 8 + k % 3 * 2;
        if (k == 1 || k == 4) {
            g.skin(HONEY, 0).glow(.10).px(-4, 0, -4, 4, h - 1, 4);
            if (k == 1) g.skin(EYELET, 0xFFFFFF).sheet(-3 / 16., 1.5 / 16, 4.1 / 16, 6 / 16., 6 / 16., 0, 0, 12, 12);
            else g.skin(FLESH, 0).px(-2.4, 1, -4.3, 2.4, h - 3, 4.3).skin(TOOTH, 0).px(-2, h - 3, 3, 2, h - 2, 4.4);
        } else g.skin(GLAZE, JARS[k]).px(-4, 0, -4, 4, h - 1, 4).skin(CERAMIC, 0).px(-3, 2, 4, 3, 6, 4.3);
        g.skin(COPPER, 0).px(-4.5, h - 1, -4.5, 4.5, h + 1, 4.5);
        if (k == 0) Street.sprout(g, q, (h + 1) / 16);
    }

    /** Stock that nobody has priced yet: it has got in by itself and gone to sleep. */
    private static void sleeper(Geo g, Random q, double x, double y) {
        g.push();
        g.at().move(x, y, 0);
        int c = green(q);
        g.skin(MOSS, 0).px(-6, 0, -4, 5, 5, 4).px(-4, 5, -3, 3, 7, 3);
        g.skin(SKIN, shade(c, 1.1)).px(3, 1, -3, 9, 6, 3).skin(DARK, 0).px(6, 3, 3, 8, 3.7, 3.3);
        g.skin(ROOT, 0).tube(new double[][]{{-.35, .1, 0, .06}, {-.6, .08, .25, .04}, {-.5, -.25, .42, .03}}, 4);
        Street.sprout(g, q, .42);
        g.pop();
    }

    /** Three blocks along x. It began as joinery and has gone back to being a log. Faces +z. */
    private static void counter(Geo g, Random q) {
        g.skin(GLAZE, 0x5E8478).px(-23, 2, -5, 8, 13, 6).skin(COPPER, 0).px(-24, 0, -6, 9, 2, 7).px(-24, 7, 6, 8, 8, 7);
        g.skin(WOOD, 0).px(-24, 13, -7, 12, 15, 8);
        g.skin(ROOT, 0).tube(new double[][]{{.35, .42, 0, .40}, {.9, .46, 0, .45}, {1.52, .44, .02, .47}}, 4);
        g.skin(WOOD, 0).px(24, 1, -5, 25, 13, 6).skin(SHELF, 0).px(25, 3, -3, 25.4, 11, 4);
        for (int i = 0; i < 4; i++) g.skin(ROOT, 0).tube(new double[][]{{.8 + i * .2, .3, .38, .12}, {.8 + i * .22, .08, .62, .10}, {.7 + i * .3, -.06, .95 + i % 2 * .2, .04}}, 4);
        // Scales, with something in one pan and nothing it will admit to in the other.
        g.push();
        g.at().move(1.0, .94, 0);
        g.skin(COPPER, 0).px(-3, 0, -3, 3, 1, 3).px(-.7, 1, -.7, .7, 11, .7);
        g.at().move(0, 10 / 16., 0).z(.22);
        g.skin(ROOT, 0).px(-8, -.6, -.6, 8, .6, .6);
        for (int s = -1; s <= 1; s += 2) g.skin(CABLE, 0).px(s * 7 - .3, -5, -.3, s * 7 + .3, 0, .3).skin(COPPER, 0).px(s * 7 - 3, -6, -3, s * 7 + 3, -5, 3);
        g.skin(FLESH, 0).px(-9, -5, -2, -5, -2, 2);
        g.pop();
        Street.ticket(g, q, -.9, .80, .47);
        Street.ticket(g, q, .3, .80, .47);
    }

    /**
     * It was told that a customer is somebody who waits. These have, since the day it opened: they have put down roots, through
     * their shoes, and each of them is still holding a number.
     */
    private static void shopper(Geo g, Random q, int kind) {
        double lean = r(q, -.08, .08), h = 1.18 + q.nextDouble() * .14;
        for (int s = -1; s <= 1; s += 2) {
            g.push();
            g.at().move(s * .17, 0, s * .05).y(s * .22);
            Street.boot(g, q, .92, false);
            g.pop();
            g.skin(ROOT, 0).tube(new double[][]{{s * .17, .5, s * .05 - .08, .11}, {s * .19, .75, .02, .10}, {s * .07, 1.02, 0, .12}}, 4);
        }
        // Out through the soles, for what little there is in a shop floor.
        for (int i = 0; i < 5; i++) {
            double a = i * 1.3 + r(q, 0, .5);
            g.tube(new double[][]{{Math.cos(a) * .2, .07, Math.sin(a) * .25, .05}, {Math.cos(a) * .5, .06, Math.sin(a) * .55, .045}, {Math.cos(a + .3) * .85, -.05, Math.sin(a + .3) * .85, .02}}, 4);
        }
        g.tube(new double[][]{{0, .95, 0, .15}, {lean, h, .02, .17}, {lean * 2, h + .30, 0, .13}, {lean * 2.4, h + .52, .03, .09}}, 4);
        int[] coats = {0x6A7A62, 0x8A6E48, 0x4E6670, 0x94886A};
        int c = coats[q.nextInt(4)];
        g.push();
        g.at().move(lean, .92, 0).z(-lean);
        g.skin(CLOTH, c).px(-5, 0, -3.4, 5, 8, 3.4).px(-6, -5, -4, 6, 1, -2).px(-6, -5, -2, -4, 1, 4).px(4, -5, -2, 6, 1, 4);
        g.skin(COPPER, 0).px(-.6, 2, 3.4, .6, 3, 3.9).px(-.6, 5, 3.4, .6, 6, 3.9);
        g.skin(CLOTH, shade(c, 1.35)).px(-4, 7.6, -3.6, 4, 9.4, 3.8);
        g.pop();
        // One arm for the number, the other for whatever they came in with.
        for (int s = -1; s <= 1; s += 2) {
            double y = h + .12, up = s > 0 ? .10 : -.55;
            g.skin(CLOTH, shade(c, .92)).tube(new double[][]{{lean + s * .30, y, 0, .10}, {lean + s * .46, y - .28, .08, .09}}, 4);
            g.skin(ROOT, 0).tube(new double[][]{{lean + s * .46, y - .28, .08, .06}, {lean + s * .50, y + up * .5 - .1, .34, .05}, {lean + s * .44, y + up, .46, .035}}, 4);
            if (s > 0) Street.ticket(g, q, lean + .44, y + up + .08, .50);
            else {
                g.push();
                g.at().move(lean - .44, y - .62, .46);
                if (kind == 1) g.skin(RUST, 0).px(-4, -6, -2, 4, 0, 2).skin(COPPER, 0).px(-4, -1, -2.3, 4, 0, 2.3).px(-1, -2.4, 2, 1, -1, 2.6);
                else {
                    g.skin(WOOD, 0).px(-5, -5, -4, 5, 0, 4);
                    g.skin(MOSS, 0).px(-4, 0, -3, 4, 1.4, 3);
                    Street.sprout(g, q, .06);
                }
                g.pop();
            }
        }
        for (int i = 0; i < 7; i++) {
            double a = i * .9;
            g.push();
            g.at().move(lean * 2.4, h + .46 + i % 3 * .05, .03).y(a).x(-r(q, -.1, .5));
            g.skin(LEAF, green(q)).bend(0, .12).leaf(r(q, .32, .55), .24, OVAL, 3, 1.4, .2);
            g.pop();
        }
        g.bend(0, 0);
        g.push();
        g.at().move(lean * 2.5, h + .62, .03).z(r(q, -.2, .2)).scale(.72);
        Street.hat(g, kind, 0);
        g.pop();
    }

    /** On a long string from whatever is above it. Everything has one. */
    private static void price(Geo g, Random q, double h) {
        g.bend(0, .10).skin(CABLE, 0).block(-.02, h, -.02, .02, 0, .02);
        g.push();
        g.at().move(0, h, 0).y(q.nextInt(8) * Math.PI / 4);
        for (int s = 0; s < 2; s++) {
            g.push();
            g.at().y(s * Math.PI).move(0, -.72, .012).scale(.78);
            g.skin(TICKET, 0xFFFFFF).bend(.10, .10).card(q.nextInt(4));
            g.pop();
        }
        g.pop();
        g.bend(0, 0);
    }

    /** What the shop is, as far as the shop is concerned: things to want, going round, over somebody to take the money for them. */
    private static final class Carousel extends Actor {
        private static final int HOOKS = 10;
        private float turn, lastTurn, speed;
        private final float[] dip = new float[HOOKS], lastDip = new float[HOOKS];

        Carousel(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            turn = lastTurn = p.seed % 63 / 10f;
        }

        @Override
        double radius() {
            return 5;
        }

        @Override
        double chest() {
            return -1;
        }

        private double hook(int i) {
            return turn + i * Math.PI * 2 / HOOKS;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastTurn = turn;
            System.arraycopy(dip, 0, lastDip, 0, HOOKS);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : Math.hypot(me.posX - x, me.posZ - z), a = me == null ? 0 : Math.atan2(me.posX - x, me.posZ - z) + Math.toRadians(p.yaw), best = 9;
            int near = -1;
            for (int i = 0; i < HOOKS; i++) {
                double off = Math.abs(Math.IEEEremainder(hook(i) - a, Math.PI * 2));
                if (off < best) {
                    best = off;
                    near = i;
                }
            }
            // It stops with something in front of you, and lets it down a little, to see.
            boolean offer = d < 5.5 && best < .10;
            speed += ((offer ? 0 : d < 5.5 ? .012f : .022f) - speed) * .12f;
            turn += speed;
            if (turn > Math.PI * 2) {
                turn -= Math.PI * 2;
                lastTurn -= Math.PI * 2;
            }
            for (int i = 0; i < HOOKS; i++) dip[i] += ((offer && i == near ? .35f : 0) - dip[i]) * .08f;
            if (offer && age % 160 > 120) turn += .02f;
        }

        private static final Maker STALK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 6; i++) {
                    double a = i * 1.047, c = Math.cos(a), s = Math.sin(a), b = a + 1.2, d = a + 2.2;
                    g.skin(i == 2 ? CABLE : ROOT, 0).tube(curve(16, new double[]{c * .30, .55, s * .30, .10}, new double[]{Math.cos(b) * .22, 1.3, Math.sin(b) * .22, .13}, new double[]{Math.cos(d) * .34, 2.3, Math.sin(d) * .34, .15}, new double[]{Math.cos(d + .4) * 1.1, 3.4, Math.sin(d + .4) * 1.1, .17}, new double[]{Math.cos(d + .5) * 2.4, 4.3, Math.sin(d + .5) * 2.4, .20}), 4);
                }
                g.skin(COPPER, 0).lathe(new double[][]{{.42, .30}, {.55, .42}, {.55, .62}, {.36, .74}}, 12);
                g.skin(CERAMIC, 0).lathe(new double[][]{{.30, -.25}, {.46, -.05}, {.46, .30}}, 12);
            }
        };
        private static final Maker ROOF = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int[] c = {0xD0A048, 0xF0E4C0};
                for (int i = 0; i < 20; i++) {
                    g.push();
                    g.at().y(i * Math.PI / 10).move(0, .30, .25).x(.24);
                    boolean leaf = i == 5 || i == 6 || i == 13;
                    if (leaf) g.skin(FROND, green(q)).leaf(2.75, .95, OVAL, 7, .8, .15);
                    else {
                        // Wider the further out it goes, as a slice of anything round has to be.
                        g.skin(CLOTH, c[i & 1]).px(-2, -1, 0, 2, 0, 10).px(-4, -1, 10, 4, 0, 22).px(-5.6, -1, 22, 5.6, 0, 34);
                        g.push();
                        g.at().move(0, 0, 34 / 16.).x(1.0);
                        g.skin(CLOTH, c[i & 1]).px(-5.6, -1, 0, 5.6, 0, 6).skin(FROND, green(q)).px(-4.5, -1, 6, 4.5, 0, 8).px(-2, -1, 8, 2, 0, 10);
                        g.pop();
                        g.skin(FLESH, 0).px(-4, -1.8, 4, 4, -1, 30);
                    }
                    g.pop();
                }
                for (int i = 0; i < HOOKS; i++) {
                    double a = i * Math.PI * 2 / HOOKS, b = (i + 1) * Math.PI * 2 / HOOKS, m = (a + b) / 2;
                    g.skin(ROOT, 0).tube(new double[][]{{Math.sin(a) * .3, .10, Math.cos(a) * .3, .07}, {Math.sin(a) * 1.3, -.12, Math.cos(a) * 1.3, .055}, {Math.sin(a) * 2.02, -.42, Math.cos(a) * 2.02, .05}}, 4);
                    g.skin(COPPER, 0).tube(new double[][]{{Math.sin(a) * 2.0, -.44, Math.cos(a) * 2.0, .05}, {Math.sin(b) * 2.0, -.44, Math.cos(b) * 2.0, .05}}, 4);
                    g.push();
                    g.at().move(Math.sin(m) * 1.25, -.16, Math.cos(m) * 1.25);
                    if (i % 2 == 0) g.skin(GLOW, 0).glow(1).px(-2, -7, -2, 2, -3, 2).skin(LEAF, green(q)).px(-2.6, -3.4, -2.6, 2.6, -2.4, 2.6).skin(CABLE, 0).px(-.4, -3, -.4, .4, 3, .4);
                    g.pop();
                }
            }
        };

        private static Maker stock(final int k) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(CABLE, 0).px(-.4, -5, -.4, .4, 0, .4).skin(COPPER, 0).px(-1, -6, -.6, 1, -4.5, .6);
                    g.push();
                    double s = k == Street.TEETH || k == Street.HATS ? .8 : .95;
                    g.at().move(0, -.98, 0).scale(s);
                    if (k == Street.EYES) {
                        g.at().scale(1.15);
                        jar(g, q, 1);
                    } else if (k == Street.HATS) Street.hat(g, 0, 0);
                    else if (k == Street.MEAT) {
                        g.at().scale(.62).move(0, -1.5, 0);
                        Street.goods(g, q, k, 0);
                    } else if (k == Street.VEG) {
                        g.skin(POD, 0xA8B45C).ball(.30, .32, .28, 8).skin(LEAF, 0x7CA84C).px(-5, 5, -2, 5, 7, 2);
                        g.skin(SKIN, 0x8C9A40).px(-3, -1, 4, 3, 2, 5).skin(DARK, 0).px(-3, -1.6, 4.2, 3, -.8, 5.2);
                    } else if (k == Street.BOOTS) Street.boot(g, q, 1, true);
                    else if (k == Street.TEETH) Street.dentures(g, 1);
                    else Street.goods(g, q, k, 0);
                    g.pop();
                    Street.ticket(g, q, .34, -.12, 0);
                }
            };
        }

        private static final Maker[] STOCK = {stock(0), stock(1), stock(2), stock(3), stock(4), stock(5), stock(6)};

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float a = mix(lastTurn, turn, t);
            pen.draw(piece("carousel.stalk", STALK), at);
            pen.glow(.85f + beat() * .5f);
            pen.draw(piece("carousel.roof", ROOF), pen.copy(at).y(a));
            pen.glow(1);
            for (int i = 0; i < HOOKS; i++) {
                double b = a + i * Math.PI * 2 / HOOKS;
                int k = (i * 3 + p.seed) % 7;
                pen.draw(piece("stock" + k, STOCK[k]), pen.copy(at).y(b).move(0, -.46 - mix(lastDip[i], dip[i], t), 2.0).x(Math.sin(now * .05 + i * 1.7) * .05 - speed * 3).z(Math.sin(now * .037 + i) * .05));
            }
        }
    }

    /** The keys are teeth because it has to be able to tell that the money is real. */
    private static final class Till extends Actor {
        private float open, lastOpen;

        Till(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 2;
        }

        @Override
        double chest() {
            return .6;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOpen = open;
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = me != null && near(me, x, y, z) < 3.6;
            open += ((seen ? 1 : 0) - open) * (seen ? .22f : .12f);
        }

        private static final Maker BODY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-10, 0, -8, -8, 7, 6).px(8, 0, -8, 10, 7, 6).px(-10, 7, -8, 10, 9, 0).px(-8, 0, -8, 8, 7, -6);
                g.skin(RUST, 0).px(-9, 9, -7, 9, 19, -1).skin(COPPER, 0).px(-10, 19, -8, 10, 21, 0).px(-6, 21, -6, 6, 23, -2);
                // Gums, on a slope, and four rows of keys come through them.
                g.push();
                g.at().move(0, 8 / 16., 6 / 16.).x(.62);
                g.skin(FLESH, 0).px(-8, -3, -8, 8, 0, 1).px(-9, -2, -8, -8, 1, 1).px(8, -2, -8, 9, 1, 1);
                for (int i = 0; i < 4; i++) for (int k = 0; k < 6; k++) {
                    int h = (i * 7 + k * 5) % 11;
                    if (h == 3) continue;
                    double x = k * 2.7 - 6.75, z = i * 2.2 - 7;
                    g.skin(TOOTH, 0).px(x - 1, -.5, z - .8, x + 1, 1.4 + h % 3 * .4, z + .9);
                }
                g.pop();
                for (int s = -1; s <= 1; s += 2) g.skin(ROOT, 0).tube(new double[][]{{s * .62, -.05, .1, .10}, {s * .66, .5, .05, .08}, {s * .6, 1.1, -.2, .10}, {s * .3, 1.42, -.25, .06}}, 4);
                g.skin(ROOT, 0).tube(new double[][]{{.62, .7, -.1, .07}, {.95, .8, .1, .05}, {1.0, 1.05, .3, .04}}, 4).skin(TOOTH, 0).px(14.5, 16, 3, 17.5, 19, 7);
                Street.sprout(g, q, 1.42);
            }
        };
        /** Out from the back along +z. */
        private static final Maker TONGUE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0).px(-7, 0, 0, 7, 3, 10).px(-6, .4, 10, 6, 3, 14).px(-4, .8, 14, 4, 2.6, 16);
                g.skin(GULLET, 0).px(-6, 3, 1, 6, 3.4, 12);
                for (int i = 0; i < 7; i++) {
                    double x = i * 37 % 10 - 5, z = 2 + i * 23 % 9;
                    g.skin(i == 4 ? GLOW : COPPER, 0).px(x - 1.2, 3.4, z - 1.2, x + 1.2, 4.4 + i % 2, z + 1.2);
                }
            }
        };
        private static final Maker FLAG = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().scale(.5).move(0, -.1, 0);
                g.skin(TICKET, 0xFFFFFF).glow(.12).card(q.nextInt(4));
                g.pop();
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float o = mix(lastOpen, open, t), hit = beat();
            pen.draw(piece("till", BODY), at);
            pen.draw(piece("till.tongue", TONGUE), pen.copy(at).move(0, 1 / 16., -.36 + o * .62).x(o * .16 + Math.sin(now * .16) * .04 * o));
            // The price goes up as you get nearer.
            for (int i = 0; i < 4; i++) pen.draw(piece("till.flag" + i, FLAG), pen.copy(at).move((i - 1.5) * .26, .62 + Math.max(0, Math.min(1, o * 1.6 - i * .2)) * .62 + hit * .06 * (i % 2 + 1), -.02));
        }
    }

    // ---- left luggage

    /** A column of them, a door to a block, facing +z. gap is the one that is looked after elsewhere, from 1, or none of them. */
    private static void lockers(Geo g, Random q, int high, int gap) {
        g.skin(COPPER, 0).px(-8, 0, 0, -7, high * 16, 2).px(7, 0, 0, 8, high * 16, 2);
        int run = 0;
        for (int y = 0; y < high; y++) {
            // Bought in lots, whenever they had run out of room, and never from the same people.
            if (y == 0 || q.nextInt(5) == 0) run = q.nextInt(5) < 3 ? LOCKER : LOCKERS;
            g.skin(COPPER, 0).px(-7, y * 16 - .5, 0, 7, y * 16 + .5, 1.8);
            if (y == gap - 1) continue;
            g.push();
            g.at().move(0, y, 0);
            int k = q.nextInt(26), u = q.nextInt(2) * 16, v = q.nextInt(2) * 16;
            if (k == 0) hole(g, q, y);
            else if (k < 4) {
                // Off the latch, and there is a light on.
                g.skin(GLOW, 0).glow(.75).px(-6, 1, 0, -4, 15, .5);
                g.skin(DARK, 0).px(-4, 1, 0, 7, 15, .5);
                g.at().move(7 / 16., 0, .5 / 16).y(.24).move(-7 / 16., 0, 0);
                door(g, run, u, v);
            } else if (k < 7) {
                door(g, run, u, v);
                burst(g, q);
            } else door(g, run, u, v);
            g.pop();
        }
        if (q.nextInt(4) == 0) {
            double x = r(q, -.3, .3), top = 1 + q.nextInt(Math.max(1, high - 2));
            g.skin(ROOT, 0).tube(new double[][]{{x, -.05, .5, .06}, {x + .1, .3, .22, .11}, {x - .12, top * .5, .20, .09}, {x + .15, top * .8, .20, .08}, {x, top + .4, .05, .05}}, 4);
        }
    }

    static void door(Geo g, int skin, int u, int v) {
        g.skin(WOOD, 0).px(-7, .6, .4, 7, 15.4, 1.6);
        g.skin(skin, 0xFFFFFF).sheet(-7 / 16., .6 / 16, 1.7 / 16, 14 / 16., 14.8 / 16, u, v, u + 16, v + 16);
    }

    private static void hole(Geo g, Random q, int y) {
        g.skin(DARK, 0).px(-7, .6, .1, 7, 15.4, .3);
        int k = q.nextInt(4);
        if (k == 0) for (int i = 0; i < 5; i++) g.skin(ROOT, 0).tube(new double[][]{{(i - 2) * .12, .3, 0, .06}, {(i - 2) * .14, .22, .22, .06}, {(i - 2) * .16, -.05 - i % 2 * .15, .34, .05}, {(i - 2) * .17, -.35 - i % 3 * .12, .30, .02}}, 4);
        else if (k == 1) {
            g.push();
            g.at().move(0, .05, .1);
            Street.boot(g, q, .8, true);
            g.pop();
        } else if (k == 2) {
            g.skin(MOSS, 0).px(-6, 1, 0, 6, 5, 6);
            for (int i = 0; i < 3; i++) g.skin(CERAMIC, 0).px(-4 + i * 3, 5, 1, -2 + i * 3, 8, 4);
        } else {
            g.push();
            g.at().move(0, .04, .1);
            fern(g, q);
            g.pop();
            g.bend(0, 0);
        }
    }

    /** Whatever they left has come up, and found the slots in the door. */
    private static void burst(Geo g, Random q) {
        int n = 2 + q.nextInt(3), c = green(q);
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().move(r(q, 0, .3), .22 + i * .1, .1).y(r(q, -.8, .8)).x(r(q, -.6, .4));
            g.skin(LEAF, shade(c, r(q, .85, 1.2))).bend(.02, .2).leaf(r(q, .4, .9), r(q, .25, .45), OVAL, 3, r(q, .8, 1.8), .15);
            g.pop();
        }
        g.bend(0, 0);
    }

    private static final int[] CASES = {0xA8382C, 0x8A6A3A, 0x4C6A62, 0x6E5640, 0x9A8858};

    /** Lies flat: x its length, and its handle towards +z. */
    private static void suitcase(Geo g, Random q, int k, double w, double h, double d) {
        g.skin(CLOTH, CASES[k]).px(-w, 0, -d, w, h * .5 - .2, d).px(-w, h * .5 + .2, -d, w, h, d);
        g.skin(TOOTH, 0).px(-w + .6, h * .5 - .3, -d + .6, w - .6, h * .5 + .3, d - .2);
        for (int s = -1; s <= 1; s += 2) {
            g.skin(WOOD, 0).px(s * w * .55 - 1, -.3, -d - .3, s * w * .55 + 1, h + .3, d + .3);
            for (int e = -1; e <= 1; e += 2) g.skin(COPPER, 0).px(s * w - (s > 0 ? 1.6 : -.4 + 0), -.4, e * d - (e > 0 ? 1.6 : -.4 + 0), s * w + (s > 0 ? .4 : 1.6), h + .4, e * d + (e > 0 ? .4 : 1.6));
        }
        g.skin(ROOT, 0).px(-3, h * .5 - .8, d, -2, h * .5 + .8, d + 2).px(2, h * .5 - .8, d, 3, h * .5 + .8, d + 2).px(-3, h * .5 - .8, d + 2, 3, h * .5 + .8, d + 3);
    }

    private static void luggageOn(Geo g, Random q, double x, double y, int k) {
        g.push();
        g.at().move(x, y, -.05).y(r(q, -.2, .2));
        if (k == 1) g.skin(CLOTH, CASES[4]).px(-5, 0, -5, 5, 7, 5).skin(CLOTH, CASES[1]).px(-5.6, 6, -5.6, 5.6, 8, 5.6);
        else suitcase(g, q, (q.nextInt(4) + 1) % 5, 7, 5, 5);
        g.pop();
    }

    private static void luggage(Geo g, Random q, int kind) {
        double y = 0;
        switch (kind) {
            case 0: {
                int n = 3 + q.nextInt(2);
                for (int i = 0; i < n; i++) {
                    double h = 5 + q.nextInt(3), w = 11 - i * 1.4 + q.nextInt(2);
                    g.push();
                    g.at().move(r(q, -.06, .06), y, r(q, -.06, .06)).y(r(q, -.25, .25) + (i == 1 ? .3 : 0));
                    suitcase(g, q, (q.nextInt(5) + i) % 5, w, h, 7 - i * .4);
                    if (i == 0) feet(g, w, 6);
                    g.pop();
                    y += h / 16 + .02;
                }
                Street.sprout(g, q, y);
                Street.ticket(g, q, .3, y - .05, .5);
                break;
            }
            case 1:
                // Stood on end, and gone through at the bottom.
                for (int i = 0; i < 2; i++) {
                    g.push();
                    g.at().move(i * .5 - .25, .02, i * .12).y(r(q, -.3, .3)).z(i == 1 ? -.16 : .05).move(0, .42, 0).z(Math.PI / 2).x(0);
                    suitcase(g, q, i == 0 ? 0 : 2 + q.nextInt(3), i == 0 ? 7 : 8.5, 5, 6);
                    g.pop();
                }
                for (int i = 0; i < 6; i++) {
                    double a = i * 1.05 + q.nextDouble() * .4;
                    g.skin(ROOT, 0).tube(new double[][]{{Math.cos(a) * .3, .22, Math.sin(a) * .25, .07}, {Math.cos(a) * .55, .08, Math.sin(a) * .5, .06}, {Math.cos(a + .3) * .95, -.05, Math.sin(a + .3) * .9, .03}}, 4);
                }
                break;
            default:
                // A trunk, in both senses.
                g.skin(ROOT, 0).px(-13, 1, -8, 13, 11, 8).px(-13, 2, -9, 13, 10, 9);
                g.push();
                g.at().move(0, 11 / 16., -.5).x(-.42);
                g.skin(ROOT, 0).px(-13, 0, 0, 13, 4, 16).px(-13, 4, 2, 13, 6, 14);
                for (int s = -1; s <= 1; s += 2) g.skin(COPPER, 0).px(s * 9 - 1.4, -.4, -.4, s * 9 + 1.4, 6.5, 16.5);
                g.pop();
                g.skin(GLOW, 0).glow(.55).px(-12, 10, -7, 12, 11.2, 7);
                g.skin(MOSS, 0).px(-9, 11, -6, -3, 13, 3).px(2, 11, -6, 10, 14, 1);
                for (int s = -1; s <= 1; s += 2) g.skin(COPPER, 0).px(s * 9 - 1.4, .6, -9.4, s * 9 + 1.4, 11, 9.4);
                feet(g, 13, 8);
                Street.sprout(g, q, .85);
        }
    }

    private static void feet(Geo g, double w, double d) {
        for (int i = 0; i < 4; i++) {
            double x = (i < 2 ? -1 : 1) * w / 16, z = (i % 2 == 0 ? -1 : 1) * d / 16;
            g.skin(ROOT, 0).tube(new double[][]{{x * .8, .12, z * .8, .08}, {x * 1.15, .10, z * 1.2, .06}, {x * 1.5, -.05, z * 1.7, .03}}, 4);
        }
    }

    /** On wheels, once, so that it could be pushed to where it was wanted. Leans back against what is behind it. */
    private static void ladder(Geo g, Random q, double h) {
        g.at().move(0, 0, .62).x(-Math.atan2(.55, h));
        g.skin(COPPER, 0).px(-7, 0, -1, -5, h * 16, 1);
        double[][] w = new double[9][];
        for (int i = 0; i < 9; i++) w[i] = new double[]{.375 + Math.sin(i * 1.4) * .05, h * i / 8, Math.sin(i * .9) * .04, .09 - i * .004};
        g.skin(ROOT, 0).tube(w, 4);
        for (int i = 1; i < h * 2; i++) if (i != 5) g.skin(i % 3 == 0 ? ROOT : WOOD, 0).px(-6, i * 8 - 1, -.8, 6.5, i * 8 + 1, .8);
        for (int s = -1; s <= 1; s += 2) g.skin(RUST, 0).px(s * 6 - 1, -1, -2, s * 6 + 1, 2, 2);
        for (int i = 0; i < 5; i++) {
            g.push();
            g.at().move(.4, .6 + i * h / 6, .05).y(r(q, -.5, 1.6)).x(-.2);
            g.skin(LEAF, green(q)).bend(0, .1).leaf(r(q, .3, .55), .28, HEART, 3, 1.2, .2);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Still in use. It opens far enough to see who is there, and slams if you come to see what is in it. */
    private static final class Hatch extends Actor {
        private float open, lastOpen;
        private int sulk;

        Hatch(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 2;
        }

        @Override
        double chest() {
            return .5;
        }

        private boolean ajar() {
            return p.kind == 1;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOpen = open;
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y, z);
            if (me != null) watch(me.posX, me.posY + 1.5, me.posZ, .5, .2f);
            if (ajar()) {
                open += (1.9f + .12f * (float) Math.sin(age * .05) - open) * .05f;
                return;
            }
            if (d < 2.3 && open > .2f) sulk = 90;
            if (sulk > 0) sulk--;
            float to = sulk > 0 ? 0 : d < 7 ? .75f : Math.max(0, (float) Math.sin(age * .021 + p.seed) * .3f);
            open += (to - open) * (sulk > 80 ? .85f : .07f);
        }

        private static final Maker INSIDE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(DARK, 0).px(-7, .6, .1, 7, 15.4, .35);
            }
        };
        private static final Maker PEEP = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(EYELET, 0xFFFFFF).glow(.8).sheet(-2.4 / 16, -2.4 / 16, 0, 4.8 / 16, 4.8 / 16, 0, 0, 12, 12);
            }
        };

        private static Maker leaf(final int k, final boolean tall) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.push();
                    g.at().move(-7 / 16., 0, 0);
                    door(g, k == 2 ? LOCKERS : LOCKER, k % 2 * 16, k / 2 * 16);
                    if (tall) {
                        g.at().move(0, 1, 0);
                        g.skin(WOOD, 0).px(-7, -.6, .4, 7, 15.4, 1.6).skin(SKIN, 0xC4AC74).px(-6.4, 0, 1.6, 6.4, 14.8, 1.9);
                        for (int i = 0; i < 4; i++) g.skin(DARK, 0).px(-4, 4 + i * 2.4, 1.8, 4, 5 + i * 2.4, 2.1);
                    }
                    g.skin(FLESH, 0).px(-6.6, 1, -.2, 6.6, tall ? 14 : 15, .5);
                    g.pop();
                }
            };
        }

        private static final Maker[] DOOR = {leaf(0, false), leaf(1, false), leaf(2, false), leaf(3, false), leaf(1, true)};
        /** Two blocks high, with the light left on: somebody's coat, and what has been keeping it warm. */
        private static final Maker CLOSET = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(PANE, 0xFFFFFF).sheet(-7 / 16., 0, -.62, 14 / 16., 2, 1, 0, 15, 32);
                g.skin(FLESH, 0).px(-8, 0, -11, -7, 32, 0).px(7, 0, -11, 8, 32, 0).px(-8, 31, -11, 8, 32, 0);
                g.skin(GLOW, 0).glow(1).px(-2, 28, -6, 2, 31, -3);
                g.skin(COPPER, 0).px(-7, 26, -5, 7, 27, -4);
                g.skin(CLOTH, 0x6E5A3C).px(-5, 8, -7, 5, 23, -2).px(-6.5, 12, -6, -4.5, 22, -3).px(4.5, 12, -6, 6.5, 22, -3).skin(CLOTH, 0x94825A).px(-2, 18, -1.9, 2, 23, -1.6);
                for (int i = 0; i < 7; i++) {
                    double x = -.32 + i * .11;
                    g.skin(ROOT, 0).tube(new double[][]{{x * .7, .55, -.3, .07}, {x, .12, -.1, .08}, {x * 1.5, .04, .4 + i % 3 * .12, .06}, {x * 2.6, -.04, .8 + i % 2 * .5, .02}}, 4);
                }
                g.skin(SAP, 0).tube(new double[][]{{0, .5, -.2, .03}, {.05, .16, -.02, .04}, {.1, .12, .5, .03}}, 4);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float o = mix(lastOpen, open, t), breath = (float) Math.sin(now * .07 + p.seed) * .5f + .5f;
            if (ajar()) {
                pen.glow(1 + beat() * .3f);
                pen.draw(piece("hatch.closet", CLOSET), at);
                pen.glow(1);
                for (int s = -1; s <= 1; s += 2) pen.draw(piece("hatch.peep", PEEP), pen.copy(at).move(s * .14 + Math.sin(mix(lastYaw, yaw, t)) * .05, 1.52 + breath * .02, -.14).scale(1, breath > .97 ? .1 : 1, 1));
                pen.draw(piece("hatch.tall", DOOR[4]), pen.copy(at).move(7 / 16., 0, .02).y(o));
                return;
            }
            pen.draw(piece("hatch.inside", INSIDE), at);
            // Two of them, at a height that makes no sense for the size of the door.
            if (o > .12) for (int s = -1; s <= 1; s += 2) pen.draw(piece("hatch.peep", PEEP), pen.copy(at).move(-.16 + s * .15, .55 + s * .04, .05).scale(1, (now + p.seed) % 90 < 4 ? .1 : 1, 1));
            pen.draw(piece("hatch.door" + p.seed % 4, DOOR[p.seed % 4]), pen.copy(at).move(7 / 16., 0, 0).y(o * .9 + breath * .16 + beat() * .2));
        }
    }
}
