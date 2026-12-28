package com.riftfall.client.living;

import com.riftfall.Riftfall;
import com.riftfall.client.Staff;
import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;
import static com.riftfall.client.living.Mess.*;

/**
 * The Seedling, in five sizes, from something in a mug to what is holding the roof up. It stands with its soil a little below the origin, leans
 * towards whoever is about, and hangs out a light when it has something to give.
 */
final class Potted extends Actor {
    private int stage = -1;
    private float grown = 1, lastGrown = 1, lure, lastLure, wake, lastWake;

    Potted(Prop p, double x, double y, double z) {
        super(p, x, y, z);
    }

    @Override
    double radius() {
        return 13;
    }

    @Override
    double chest() {
        return 2;
    }

    @Override
    void tick(World w) {
        super.tick(w);
        int s = Staff.stage();
        if (s != stage) {
            if (stage >= 0) {
                grown = lastGrown = .55f;
                w.playSound(x, y + 1, z, Riftfall.ID + ":grow", 1, .7f, false);
            }
            stage = s;
        }
        lastGrown = grown;
        grown += (1 - grown) * .035f;
        lastLure = lure;
        lure += ((Staff.ripe() ? 1 : 0) - lure) * .06f;
        Entity me = Minecraft.getMinecraft().thePlayer;
        lastWake = wake;
        boolean close = me != null && near(me, x, y + 1, z) < 8.5;
        wake += ((close ? 1 : .25f) - wake) * .04f;
        if (me != null) watch(me.posX, me.posY + 1.5, me.posZ, EYE[s][1], .05f);
    }

    /** Where its eye is, once it has one: how far out from the trunk, how high, and how big. */
    private static final double[][] EYE = {{0, 1, 0}, {0, 1.6, 0}, {.10, 2.05, .42}, {.34, 3.0, .85}, {.92, 3.4, 1.7}};
    /** Where the fruit hangs: x, y, z of each, by stage. */
    private static final double[][][] FRUIT = {{{.12, 1.98, .05}}, {{.42, 1.75, .25}, {-.4, 1.95, .12}}, {{1.0, 3.0, .6}, {-1.1, 2.7, .3}, {.3, 3.3, -1.1}},
            {{2.0, 4.2, 1.2}, {-2.1, 4.0, .9}, {.6, 3.9, -2.2}, {-.5, 4.3, 2.3}}, {{2.9, 5.0, 1.9}, {-3.0, 4.7, 1.6}, {1.4, 4.6, -3.0}, {-1.9, 5.0, -2.5}, {.4, 4.5, 3.3}}};

    @Override
    void shine(List<double[]> glows) {
        if (stage < 0) return;
        if (lure > .1f) for (double[] f : FRUIT[stage]) glows.add(new double[]{x + f[0], y + f[1] - .25, z + f[2], (stage == 0 ? 1.1 : 1.5) * lure});
        if (stage == 4) glows.add(new double[]{x, y + 11.5, z, 5});
    }

    private static final int[] GREEN = {0x7FBF4A, 0x5EA040, 0x4C8E3E, 0x93C452, 0x3F7C40};

    private static void leaf(Geo g, double x, double y, double z, double turn, double tip, double l, double w, int rgb) {
        g.push();
        g.at().move(x, y, z).y(turn).x(tip);
        g.skin(LEAF, rgb).bend(.02, .16).leaf(l, w, HEART, 4, .9, .16).bend(0, 0);
        g.pop();
    }

    /** A bough out to a place, with its leaves in a crowd about the end of it. */
    private static void bough(Geo g, Random q, double h, double a, double out, double up, double thick, int leaves, double big) {
        double c = Math.sin(a), s = Math.cos(a), ex = c * out, ez = s * out;
        g.skin(ROOT, 0).tube(curve(7, new double[]{c * thick * .4, h, s * thick * .4, thick}, new double[]{c * out * .4, h + up * .7, s * out * .4, thick * .72}, new double[]{ex, h + up, ez, thick * .38}), 5);
        for (int i = 0; i < leaves; i++) {
            double t = .45 + .6 * i / leaves, b = a + (q.nextDouble() - .5) * 3.4, r = q.nextDouble() * .3 * big;
            leaf(g, c * out * t + Math.sin(b) * r, h + up * Math.min(1, t * 1.2) + (q.nextDouble() - .35) * .5 * big, s * out * t + Math.cos(b) * r, b, -.35 + q.nextDouble() * .7, big * (.7 + q.nextDouble() * .5), big * (.5 + q.nextDouble() * .25), GREEN[q.nextInt(5)]);
        }
    }

    private static final Maker[] BODY = {new Maker() {
        // In the mug it was found in, on a crate, so that it can see.
        @Override
        public void make(Geo g, Random q) {
            g.skin(WOOD, 0).px(-8, -3, -8, 8, 9, 8).skin(SHELF, 0).px(-9, -1, -9, 9, 2, 9).px(-9, 5, -9, 9, 8, 9);
            g.skin(SKIN, CREAM).px(-6, 9, -6, 6, 20, 6).skin(SKIN, NAVY).px(-6.3, 19, -6.3, 6.3, 20.6, 6.3).px(-6.2, 12.6, -6.2, 6.2, 14, 6.2);
            g.skin(SKIN, CREAM).px(6, 11, -1.4, 9.5, 12.8, 1.4).px(8, 12.8, -1.4, 9.8, 17, 1.4).px(6, 16.4, -1.4, 9.5, 18, 1.4);
            g.skin(SKIN, 0x2E4A6A).px(-2.2, 15.2, 6, 2.2, 15.9, 6.35).skin(LOAM, 0).px(-5, 20, -5, 5, 20.9, 5);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            // Fire bucket. It said SAND on it, and somebody has said something else.
            g.skin(SKIN, OXBLOOD).lathe(new double[][]{{.36, -.2}, {.40, .1}, {.48, .62}}, 10).skin(COPPER, 0).lathe(new double[][]{{.51, .60}, {.51, .67}}, 10);
            g.skin(LOAM, 0).lathe(new double[][]{{.45, .62}, {.45, .69}}, 10).skin(WOOD, 0).px(3, 10, -1, 4.2, 38, .2);
            g.skin(SKIN, CREAM);
            Lettering.line(g, "PET", 0, .22, .485, .032);
            g.skin(CLOTH, OXBLOOD).px(-.6, 24, -1.4, 4.6, 25.4, 1);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            // What is left of the bucket, which it is wearing.
            for (int i = 0; i < 5; i++) {
                double a = i * 1.3;
                g.skin(ROOT, 0).tube(curve(6, new double[]{Math.sin(a) * .1, .5, Math.cos(a) * .1, .10}, new double[]{Math.sin(a) * .4, .05, Math.cos(a) * .4, .08}, new double[]{Math.sin(a + .3) * .95, -.18, Math.cos(a + .3) * .95, .03}), 4);
            }
            g.skin(SKIN, OXBLOOD).px(-7, -3, -4, -5, 6, 5).px(4, -4, -6, 6, 4, 2).px(-3, -4, -8, 4, 3, -6);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            for (int i = 0; i < 9; i++) {
                double a = i * .698, r = 1.25 + i % 3 * .22;
                g.skin(ROOT, 0).tube(curve(8, new double[]{Math.sin(a) * .2, .9, Math.cos(a) * .2, .20}, new double[]{Math.sin(a) * .7, .08, Math.cos(a) * .7, .15}, new double[]{Math.sin(a + .2) * r, .03, Math.cos(a + .2) * r, .09}, new double[]{Math.sin(a + .3) * (r + .28), -.45, Math.cos(a + .3) * (r + .28), .05}), 5);
            }
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            // Over the side, across the tiles, and under the ones it can lift.
            for (int i = 0; i < 13; i++) {
                double a = i * .4833, r = 2.5 + i * 7 % 5 * .38;
                g.skin(i % 4 == 3 ? CABLE : ROOT, 0).tube(curve(12, new double[]{Math.sin(a) * .35, 1.4, Math.cos(a) * .35, .30}, new double[]{Math.sin(a) * .95, .28, Math.cos(a) * .95, .24}, new double[]{Math.sin(a + .1) * 1.55, .05, Math.cos(a + .1) * 1.55, .17},
                        new double[]{Math.sin(a + .15) * 1.8, -.85, Math.cos(a + .15) * 1.8, .13}, new double[]{Math.sin(a + .25) * r, -.95, Math.cos(a + .25) * r, .06}), 5);
            }
        }
    }};

    private static final Maker[] TOP = {new Maker() {
        @Override
        public void make(Geo g, Random q) {
            g.skin(STEM, 0x8CC85A).bend(0, .05).tube(curve(5, new double[]{0, 1.28, 0, .06}, new double[]{.04, 1.62, 0, .05}, new double[]{0, 1.98, .03, .045}), 4);
            // Open towards +z, which is wherever you are.
            for (int s = -1; s <= 1; s += 2) {
                g.push();
                g.at().move(0, 1.94, .03).y(s * 1.35).x(-.45).z(s * -.85);
                g.skin(LEAF, s < 0 ? 0x8CCB50 : 0x74B846).bend(0, .1).leaf(s < 0 ? .95 : .85, .62, HEART, 4, .8, .1).bend(0, 0);
                g.pop();
            }
            leaf(g, 0, 2.0, .03, .3, -1.2, .4, .26, 0xB4DC6A);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            g.skin(STEM, 0x6FA648).bend(0, .06).tube(curve(8, new double[]{0, .65, 0, .09}, new double[]{.08, 1.3, .03, .08}, new double[]{-.04, 2.0, 0, .07}, new double[]{.06, 2.65, .05, .05}), 4);
            for (int i = 0; i < 9; i++) leaf(g, .03, 1.15 + i * .19, .02, i * 2.4, -.5 + i * .02, .85 - i * .035, .56 - i * .02, GREEN[i % 4]);
            leaf(g, .06, 2.65, .05, .4, -1.25, .5, .3, 0xB4DC6A);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            g.skin(ROOT, 0).tube(curve(10, new double[]{0, .3, 0, .24}, new double[]{.12, 1.4, .05, .19}, new double[]{-.08, 2.5, 0, .16}, new double[]{.05, 3.6, 0, .11}), 6);
            for (int i = 0; i < 6; i++) bough(g, q, 2.1 + i * .28, i * 2.4 + .6, 1.35 - i * .10, .55, .08, 6, .95);
            for (int i = 0; i < 6; i++) leaf(g, .05, 3.6, 0, i * 1.05, -.7, .9, .55, GREEN[i % 5]);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            for (int i = 0; i < 4; i++) {
                double a = i * 1.571;
                g.skin(i == 2 ? CABLE : ROOT, 0).tube(curve(12, new double[]{Math.sin(a) * .26, .5, Math.cos(a) * .26, .27}, new double[]{Math.sin(a + 1) * .2, 2.2, Math.cos(a + 1) * .2, .25}, new double[]{Math.sin(a + 2) * .16, 4.0, Math.cos(a + 2) * .16, .21}, new double[]{Math.sin(a + 3) * .14, 6.2, Math.cos(a + 3) * .14, .13}), 6);
            }
            for (int i = 0; i < 9; i++) bough(g, q, 3.7 + i * .33, i * 2.4, 2.7 - i * .14, .95, .15, 9, 1.35);
        }
    }, new Maker() {
        @Override
        public void make(Geo g, Random q) {
            for (int i = 0; i < 7; i++) {
                double a = i * .8976;
                g.skin(i % 3 == 2 ? CABLE : ROOT, 0).tube(curve(18, new double[]{Math.sin(a) * .85, .7, Math.cos(a) * .85, .42}, new double[]{Math.sin(a + .9) * .62, 3, Math.cos(a + .9) * .62, .40}, new double[]{Math.sin(a + 1.9) * .56, 6, Math.cos(a + 1.9) * .56, .38},
                        new double[]{Math.sin(a + 2.9) * .42, 9, Math.cos(a + 2.9) * .42, .30}, new double[]{Math.sin(a + 3.4) * .95, 12.5, Math.cos(a + 3.4) * .95, .30}), 6);
            }
            for (int i = 0; i < 13; i++) bough(g, q, 4.7 + i * .36, i * 2.4, 4.7 - i * .13, 1.0, .24, 12, 1.7);
            // The girders it has taken over, and the ceiling it has got a hand to.
            for (int i = 0; i < 4; i++) {
                double sx = i < 2 ? -1 : 1, sz = i % 2 == 0 ? -1 : 1;
                g.skin(ROOT, 0).tube(curve(10, new double[]{sx * .3, 6.6, sz * .3, .24}, new double[]{sx * 1.5, 8.1, sz * 1.9, .19}, new double[]{sx * 2.4, 8.7, sz * 2.6, .17}, new double[]{sx * 3.4, 8.1, sz * 2.9, .13}, new double[]{sx * 4.6, 8.7, sz * 2.4, .08}), 5);
            }
            for (int i = 0; i < 14; i++) {
                double a = i * .4488;
                leaf(g, Math.sin(a) * 1.3, 10 + i % 3 * .3, Math.cos(a) * 1.3, a, .5, 1.7, 1.0, GREEN[i % 5]);
            }
        }
    }};

    private static final Maker LID = new Maker() {
        // Boarded over, by somebody who could see where this was going.
        @Override
        public void make(Geo g, Random q) {
            for (int i = 0; i < 5; i++) {
                g.push();
                g.at().move(0, 9.92, -1.25 + i * .62).y((i % 2 == 0 ? .05 : -.07));
                g.skin(i % 2 == 0 ? WOOD : SHELF, 0).px(-29, -1, -4, 29, 1, 4).skin(COPPER, 0).px(-27, -1.4, -.5, -26, -1, .5).px(26, -1.4, -.5, 27, -1, .5);
                g.pop();
            }
        }
    }, BROKEN = new Maker() {
        @Override
        public void make(Geo g, Random q) {
            for (int i = 0; i < 12; i++) {
                double a = i * .5236, r = 1.75;
                g.push();
                g.at().move(Math.sin(a) * r, 9.9, Math.cos(a) * r).y(a).x(.7 + i % 3 * .3);
                g.skin(i % 2 == 0 ? WOOD : SHELF, 0).px(-3, -1, -10 + i % 4 * 2, 3, 1, 2);
                g.pop();
            }
            // Morning, which nobody had been told about.
            g.skin(SKIN, 0xF4F0C8).glow(1).block(-1.5, 15.9, -1.5, 1.5, 16, 1.5);
            for (int i = 0; i < 4; i++) {
                g.push();
                g.at().y(i * Math.PI / 2);
                g.skin(SKIN, 0xC8D4A0).glow(.55).block(-1.5, 13, 1.44, 1.5, 16, 1.49).glow(.25).block(-1.5, 11, 1.44, 1.5, 13, 1.49);
                g.pop();
            }
        }
    };
    /** Looks along +z, a block across. The lids are their own piece, so that it can shut them. */
    private static final Maker BALL = new Maker() {
        @Override
        public void make(Geo g, Random q) {
            g.skin(SKIN, 0xE0D4A8).px(-7, -7, -4, 7, 7, 4).px(-8, -5, -4, 8, 5, 3).px(-5, -8, -4, 5, 8, 3);
            g.push();
            g.at().move(0, 0, 4.2 / 16.);
            g.skin(IRIS, 0).glow(.7).sheet(-.38, -.38, 0, .76, .76, 0, 0, 32, 32);
            g.pop();
        }
    }, SOCKET = new Maker() {
        @Override
        public void make(Geo g, Random q) {
            for (int i = 0; i < 10; i++) {
                double a = i * .6283;
                g.push();
                g.at().z(a).move(0, 9 / 16., -.05).x(-.3 - i % 3 * .2);
                g.skin(ROOT, 0).px(-3.4, -2, -4, 3.4, 2, 4);
                g.pop();
            }
        }
    }, LID_ = new Maker() {
        @Override
        public void make(Geo g, Random q) {
            // Comes down from the top, and is as long as it is let be.
            g.skin(ROOT, 0).px(-9, -8.4, 3.4, 9, 0, 6);
        }
    }, POD_ = new Maker() {
        @Override
        public void make(Geo g, Random q) {
            // Hangs from its stalk.
            g.skin(STEM, 0x7FA848).px(-.4, -3, -.4, .4, 0, .4).skin(PETAL, 0x9CC850).px(-2.4, -4.4, -2.4, 2.4, -3, 2.4);
            g.skin(SKIN, 0xFFC850).glow(1).px(-1.9, -8.4, -1.9, 1.9, -4, 1.9).px(-1.2, -9.4, -1.2, 1.2, -8.4, 1.2).skin(SKIN, 0xFFF0B0).glow(1).px(-1, -7.6, -2.1, 1, -5.6, 2.1).px(-2.1, -7.6, -1, 2.1, -5.6, 1);
        }
    };

    @Override
    void draw(Living.Pen pen, Place at, float t, float now) {
        if (stage < 0) return;
        float g = mix(lastGrown, grown, t), c = mix(lastWake, wake, t), l = mix(lastLure, lure, t);
        double b = beat() * .012 + Math.sin(now * .035) * .006, look = mix(lastYaw, yaw, t);
        pen.draw(piece(stage == 4 ? "potted.broken" : "potted.lid", stage == 4 ? BROKEN : LID), at);
        pen.draw(piece("potted.body" + stage, BODY[stage]), at);
        // The young ones lean at you. Later it is enough to look.
        double lean = stage < 3 ? c * new double[]{.13, .10, .05}[stage] : 0, foot = stage == 0 ? 1.3 : stage == 1 ? .65 : 0;
        Place top = pen.copy(at).move(0, foot, 0).y(look).x(lean + Math.sin(now * .027) * .012).y(stage == 0 ? 0 : -look).scale(g * (1 + b), g * (1 - b), g * (1 + b)).move(0, -foot, 0);
        pen.draw(piece("potted.top" + stage, TOP[stage]), top);
        double[] e = EYE[stage];
        if (e[2] > 0) {
            Place s = pen.copy(at).move(0, e[1], 0).y(look).move(0, 0, e[0]).scale(e[2] * g);
            pen.draw(piece("potted.socket", SOCKET), s);
            pen.draw(piece("potted.ball", BALL), pen.copy(s).x(-mix(lastPitch, pitch, t) * .6));
            double open = now % 143 < 6 || now % 379 < 5 ? 0 : (stage == 2 ? .25 + .45 * c : stage == 3 ? .3 + .6 * c : .45 + .55 * c);
            pen.draw(piece("potted.lids", LID_), pen.copy(s).move(0, .53, 0).scale(1, 1 - .86 * open, 1));
            pen.draw(piece("potted.lids", LID_), pen.copy(s).z(Math.PI).move(0, .53, 0).scale(1, 1 - .72 * open, 1));
        }
        if (l > .03f) {
            float hit = .5f + .5f * (float) Math.sin(now * .09);
            for (int i = 0; i < FRUIT[stage].length; i++) {
                double[] f = FRUIT[stage][i];
                pen.draw(piece("potted.pod", POD_), pen.copy(at).move(f[0], f[1], f[2]).z(Math.sin(now * .05 + i * 2) * .14).x(Math.cos(now * .043 + i) * .12).scale(l * (stage == 0 ? .55 : .9 + stage * .16) * (1 + hit * .07)));
            }
        }
    }
}
