package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.green;
import static com.riftfall.client.living.Flora.shade;
import static com.riftfall.client.living.Geo.*;

/** Where broken things are grown back, and where whoever used to do it by hand has been living since. */
final class Repairs {
    private Repairs() {}

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    static void grow(Geo g, Random q, Prop p) {
        switch (p.sort) {
            case WORKBENCH: workbench(g, q); break;
            case PATIENT: patient(g, q, p.seed); break;
            case NURSERY: nursery(g, q); break;
            case PEGBOARD: pegboard(g, q); break;
            case BASKET: basket(g, q); break;
            case GLAZING: glazing(g, q, p.dead); break;
            case POTS: pots(g, q, p.seed); break;
            case RACK: rack(g, q); break;
            case COAT: coat(g, q); break;
            case GALLEY: galley(g, q); break;
            case DAYS: days(g, q); break;
            case BULB_STRING: string(g, q, p.path); break;
            case HOUSEPLANT: houseplant(g, q); break;
            case SLIPPERS: slippers(g); break;
            default:
        }
    }

    /** Terracotta, or it was until the pots were let choose. */
    private static void pot(Geo g, double w, double h) {
        g.skin(RUST, 0).lathe(new double[][]{{w * .70, 0}, {w * .96, h * .78}}, 8);
        g.skin(COPPER, 0).lathe(new double[][]{{w * 1.10, h * .74}, {w * 1.10, h}}, 8);
        g.skin(LOAM, 0).block(-w * .75, h - .03, -w * .75, w * .75, h + .03, w * .75);
    }

    /** Three across and one deep. It is one piece of wood, and it has feet. */
    private static void workbench(Geo g, Random q) {
        g.skin(WOOD, 0).px(-25, 13, -7, 25, 16, 7);
        g.skin(ROOT, 0).px(-25, 10, -6, 25, 13, 5).px(-24, 3, -6, 24, 5, 4);
        for (int s = -1; s <= 1; s += 2) for (int k = -1; k <= 1; k += 2) {
            double x = s * 1.38, z = k * .3;
            g.tube(new double[][]{{x, .75, z, .12}, {x + s * .07, .4, z + k * .04, .09}, {x, .08, z + k * .06, .12}}, 4);
            for (int i = -1; i <= 1; i++) g.tube(new double[][]{{x, .08, z + k * .04, .06}, {x + i * .14, .03, z + k * .22, .04}}, 4);
        }
        // Under it, jars of what gets used most: screws, teeth, and sap.
        for (int i = 0; i < 7; i++) {
            double x = -20 + i * 6.4 + q.nextInt(2);
            int k = i % 3;
            g.skin(k == 0 ? TOOTH : k == 1 ? HONEY : RUST, 0).glow(k == 1 ? .45 : 0).px(x - 1.6, 5, -2, x + 1.6, 8, 1.6);
            g.skin(GLASS, 0).px(x - 2, 8, -2.4, x + 2, 9, 2);
            g.skin(COPPER, 0).px(x - 1.5, 9, -2, x + 1.5, 10, 1.6);
        }
        // A vice. It has been closing on that lemon since the spring.
        g.skin(VERDIGRIS, 0).px(-23, 16, 0, -17, 18, 6).px(-23, 18, 0, -17, 22, 2).px(-23, 18, 5, -17, 22, 7);
        g.skin(COPPER, 0).px(-20.5, 19, 7, -19.5, 20, 11).px(-23, 19, 10, -17, 20, 11);
        g.skin(POD, 0xC8B050).px(-21.5, 19, 2, -18.5, 23, 5);
        // What it is meant to look like when it is done, held flat with a mug.
        g.push();
        g.at().move(1.12, 1.012, .08).y(.22);
        g.skin(CIRCUIT, 0).block(-.36, 0, -.28, .36, .02, .28);
        g.pop();
        g.skin(CERAMIC, 0).px(20, 16.4, -5, 23, 20, -2).px(23, 17, -4, 24, 19, -3);
        g.skin(LOAM, 0).px(20.5, 20, -4.5, 22.5, 20.2, -2.5);
        // Off-cuts.
        for (int i = 0; i < 6; i++) {
            g.push();
            g.at().move(r(q, -.9, .9), 1.01, r(q, -.1, .38)).y(q.nextDouble() * 6);
            g.skin(i % 2 == 0 ? COPPER : LEAF, green(q)).block(-.05, 0, -.03, .05, .03, .09);
            g.pop();
        }
    }

    /** Something with a cutting taken from it, or put into it, in a pot until it takes. Sap goes in by the drip. */
    private static void patient(Geo g, Random q, int seed) {
        int c = green(q), kind = Math.floorMod(seed, 5);
        double top = .48;
        pot(g, .40, top);
        g.push();
        g.at().move(0, top, 0).z(r(q, -.10, .10));
        if (kind == 0) {
            // A street lamp, broken at the knee. Splints, bandage, and new wood above.
            g.skin(COPPER, 0).block(-.06, 0, -.06, .06, .82, .06);
            g.skin(WOOD, 0).block(-.16, .48, -.05, -.09, 1.18, .05).block(.09, .44, -.05, .16, 1.14, .05);
            g.skin(CLOTH, 0xD8D0B0).block(-.18, .58, -.10, .18, .70, .10).block(-.18, .92, -.10, .18, 1.04, .10);
            g.skin(STEM, c).bend(0, .05).tube(new double[][]{{0, .8, 0, .07}, {.03, 1.15, 0, .07}, {.16, 1.5, .08, .05}, {.42, 1.62, .18, .04}}, 4);
            g.skin(COPPER, 0).bend(.05, .05).block(.28, 1.50, .06, .56, 1.60, .32);
            g.skin(GLOW, 0).glow(.8).block(.32, 1.36, .10, .52, 1.50, .28);
            g.bend(0, 0);
            sprouts(g, q, c, 4, .06, .9, 1.4);
        } else if (kind == 1) {
            // A ticket machine, off its food. That is a thermometer.
            g.skin(CERAMIC, 0).block(-.32, .04, -.22, .32, 1.10, .20);
            g.skin(COPPER, 0).block(-.35, 1.10, -.25, .35, 1.18, .24).block(-.35, 0, -.25, .35, .06, .23);
            g.skin(DARK, 0).block(-.24, .62, .19, .24, .98, .215).block(-.16, .34, .19, .16, .42, .23);
            g.skin(EYELET, 0).glow(.35).sheet(-.21, .69, .22, .19, .19, 0, 0, 12, 12).sheet(.02, .66, .22, .19, .19, 0, 0, 12, 12);
            g.skin(GLASS, 0).block(.04, .36, .2, .09, .40, .52);
            g.skin(FLESH, 0).block(.035, .355, .46, .095, .405, .56);
            g.push();
            g.at().move(-.12, 1.08, .20).z(.5);
            g.skin(CLOTH, 0xD0B088).block(-.16, -.05, 0, .16, .05, .03).block(-.05, -.16, 0, .05, .16, .03);
            g.pop();
            for (int s = -1; s <= 1; s += 2) g.skin(STEM, c).tube(new double[][]{{s * .32, .7, 0, .05}, {s * .56, .48, .1, .045}, {s * .50, .12, .2, .05}}, 4);
            sprouts(g, q, c, 5, .10, 1.12, 1.2);
        } else if (kind == 2) {
            // A bicycle wheel, that half of has been grown.
            g.skin(STEM, c).tube(new double[][]{{0, 0, 0, .07}, {.05, .3, 0, .06}, {0, .74, 0, .05}}, 4);
            double[][] a = new double[8][], b = new double[8][];
            for (int i = 0; i < 8; i++) {
                double t = i * .4488;
                a[i] = new double[]{Math.cos(t) * .52, .78 + Math.sin(t) * .52, 0, .04};
                b[i] = new double[]{-Math.cos(t) * .52, .78 - Math.sin(t) * .52, .02 * Math.sin(i * 2), .055};
            }
            g.skin(DARK, 0).tube(a, 4);
            g.skin(STEM, shade(c, 1.15)).tube(b, 4);
            for (int i = 0; i < 12; i++) {
                double t = i * .5236 + .2;
                if (i < 6) g.skin(COPPER, 0).tube(new double[][]{{0, .78, 0, .016}, {Math.cos(t) * .5, .78 + Math.sin(t) * .5, 0, .016}}, 4);
                else {
                    g.push();
                    g.at().move(Math.cos(t) * .08, .78 + Math.sin(t) * .08, 0).z(t - Math.PI / 2).x(-Math.PI / 2);
                    g.skin(PETAL, 0xC8A050).leaf(.42, .17, OVAL, 3, .1, .1);
                    g.pop();
                }
            }
            g.skin(COPPER, 0).block(-.08, .70, -.07, .08, .86, .09);
        } else if (kind == 3) {
            // An umbrella, most of the way back.
            g.skin(COPPER, 0).block(-.03, 0, -.03, .03, 1.35, .03);
            g.skin(CLOTH, 0xD8D0B0).block(-.07, .5, -.07, .07, .66, .07);
            for (int i = 0; i < 8; i++) {
                g.push();
                g.at().move(0, 1.34, 0).y(i * .7854).x(.42);
                if (i < 3) g.skin(CLOTH, i % 2 == 0 ? 0x5E7E86 : 0xC0BEA4).block(-.20, 0, .04, .20, .02, .66).skin(COPPER, 0).block(-.015, -.03, 0, .015, 0, .72);
                else g.skin(LEAF, shade(c, .85 + i * .05)).bend(0, .06).leaf(.80, .46, OVAL, 4, .5, .12).bend(0, 0);
                g.pop();
            }
        } else {
            // A megaphone, or the flower of one. It has not said anything yet.
            g.skin(STEM, c).tube(new double[][]{{0, 0, 0, .07}, {-.08, .5, 0, .06}, {.02, .95, .02, .06}, {.0, 1.1, .16, .06}}, 4);
            g.push();
            g.at().move(0, 1.08, .12).x(Math.PI / 2 - .25);
            g.skin(VERDIGRIS, 0).lathe(new double[][]{{.09, 0}, {.13, .24}, {.26, .46}}, 8);
            for (int i = 0; i < 7; i++) {
                g.push();
                g.at().move(0, .42, 0).y(i * .8976).move(0, 0, .16).x(-.75);
                g.skin(PETAL, 0xB4644C).bend(0, .05).leaf(.38, .28, OVAL, 3, .8, .1);
                g.pop();
            }
            g.bend(0, 0);
            g.skin(GULLET, 0).block(-.16, .43, -.16, .16, .47, .16);
            g.pop();
            g.skin(CLOTH, 0xD8D0B0).block(-.13, .42, -.07, .0, .56, .08);
            sprouts(g, q, c, 4, .05, .1, .8);
        }
        g.pop();
        drip(g, q);
        g.bend(0, 0);
    }

    private static void sprouts(Geo g, Random q, int c, int n, double out, double lo, double hi) {
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().move(0, r(q, lo, hi), 0).y(i * 2.4 + q.nextDouble()).move(0, 0, out).x(-r(q, .2, .9));
            g.skin(LEAF, shade(c, r(q, .9, 1.25))).bend(0, .1).leaf(r(q, .24, .40), r(q, .15, .24), OVAL, 3, .8, .15);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** On a stand, with a tube down to where it hurts. */
    private static void drip(Geo g, Random q) {
        double x = -.46, z = -.28;
        g.skin(COPPER, 0).block(x - .025, 0, z - .025, x + .025, 1.95, z + .025).block(x - .16, 0, z - .03, x + .16, .05, z + .03).block(x - .02, 1.90, z - .02, x + .24, 1.95, z + .02);
        g.skin(HONEY, 0).glow(.7).block(x + .08, 1.42, z - .07, x + .30, 1.70, z + .07);
        g.skin(GLASS, 0).glow(0).block(x + .08, 1.70, z - .07, x + .30, 1.86, z + .07);
        g.skin(SAP, 0).tube(Geo.curve(7, new double[]{x + .19, 1.42, z, .022}, new double[]{x + .22, .95, z + .05, .022}, new double[]{x + .10, .62, z + .22, .022}, new double[]{-.12, .52, .10, .022}), 4);
    }

    private static final int SPOON = 0, FORK = 1, HAMMER = 2, SPANNER = 3, SAW = 4;

    /** A tool, on the end of what it grew on. The older it is the more of it there is. */
    private static void tool(Geo g, int kind, double age) {
        double s = .45 + age * .7;
        g.push();
        g.at().scale(s);
        switch (kind) {
            case SPOON: g.skin(COPPER, 0).px(-1, 0, -.5, 1, 7, .5).px(-2, 7, -.7, 2, 12, .7).px(-3, 8, -.7, 3, 11, .7); break;
            case FORK:
                g.skin(COPPER, 0).px(-1, 0, -.5, 1, 6, .5).px(-3, 6, -.5, 3, 8, .5);
                for (int i = 0; i < 3; i++) g.px(-3 + i * 2.5, 8, -.5, -2 + i * 2.5, 12, .5);
                break;
            case HAMMER: g.skin(WOOD, 0).px(-1, 0, -1, 1, 9, 1).skin(VERDIGRIS, 0).px(-4, 9, -1.5, 3, 12, 1.5).px(3, 9.5, -1, 5, 11.5, 1); break;
            case SPANNER: g.skin(COPPER, 0).px(-1, 0, -.7, 1, 9, .7).px(-3, 9, -.7, 3, 11, .7).px(-3, 11, -.7, -1, 14, .7).px(1, 11, -.7, 3, 14, .7); break;
            default: g.skin(WOOD, 0).px(-3, 0, -1, 3, 3, 1).skin(COPPER, 0).px(-2, 3, -.3, 2, 14, .3).px(2, 4, -.3, 3, 5, .3).px(2, 7, -.3, 3, 8, .3).px(2, 10, -.3, 3, 11, .3);
        }
        g.pop();
    }

    /** Three shelves, three across: tools from seed. The youngest are on the bottom. */
    private static void nursery(Geo g, Random q) {
        for (int k = 0; k < 3; k++) {
            double y = .22 + k * .52, z = .42 - k * .42;
            g.skin(WOOD, 0).block(-1.5, y - .09, z - .20, 1.5, y, z + .20);
            g.skin(ROOT, 0).block(-1.42, 0, z - .16, -1.30, y - .09, z + .12).block(1.30, 0, z - .16, 1.42, y - .09, z + .12);
            int kind = q.nextInt(5);
            for (int i = 0; i < 6; i++) {
                double x = -1.24 + i * .496 + r(q, -.03, .03), age = Math.min(1, k * .36 + r(q, 0, .28));
                if (q.nextInt(9) == 0) continue;
                g.push();
                g.at().move(x, y, z);
                pot(g, .15, .22);
                g.at().move(0, .22, 0).y(r(q, -.5, .5)).z(r(q, -.10, .10));
                double h = .08 + age * .16;
                int c = green(q);
                g.skin(STEM, c).tube(new double[][]{{0, 0, 0, .035}, {0, h, 0, .035}}, 4);
                for (int s = -1; s <= 1; s += 2) {
                    g.push();
                    g.at().move(0, h * .6, 0).y(s * 1.4).x(-.45);
                    g.skin(LEAF, c).bend(0, .05).leaf(.20, .13, OVAL, 2, .7, .1).bend(0, 0);
                    g.pop();
                }
                g.at().move(0, h, 0);
                tool(g, k == 2 ? i % 5 : (kind + i / 2) % 5, age);
                g.pop();
            }
        }
        g.skin(SIGN, 0).sheet(-.3, .02, .64, .6, .3, 2, 2, 20, 11);
    }

    /** Where each thing goes. One place has been empty for so long that something has grown to fit it. */
    private static void pegboard(Geo g, Random q) {
        g.skin(PEGS, 0).sheet(-1, -1, .06, 2, 2, 0, 0, 32, 32);
        g.skin(ROOT, 0).px(-18, -18, 0, 18, -16, 2).px(-18, 16, 0, 18, 18, 2).px(-18, -16, 0, -16, 16, 2).px(16, -16, 0, 18, 16, 2);
        int c = green(q);
        if (q.nextBoolean()) {
            grown(g, c, new double[][]{{-.72, .02, .1, .07}, {-.72, .50, .1, .07}, {-.86, .72, .1, .05}, {-.86, .86, .1, .04}}, new double[][]{{-.72, .50, .1, .06}, {-.58, .72, .1, .05}, {-.58, .86, .1, .04}});
            hung(g, -.13, .0, 0, HAMMER);
        } else {
            hung(g, -.72, .02, 0, SPANNER);
            grown(g, c, new double[][]{{-.13, .0, .1, .06}, {-.15, .35, .1, .055}, {-.13, .72, .1, .08}, {-.34, .80, .1, .09}}, new double[][]{{-.13, .72, .1, .09}, {.10, .76, .1, .09}});
        }
        if (q.nextInt(3) > 0) hung(g, -.58, -.90, 0, SPOON);
        if (q.nextInt(3) > 0) hung(g, .84, -.42, Math.PI / 2, SAW);
        g.push();
        g.at().move(.75, -1.0, .1);
        g.skin(IVY, c).bend(.03, .1).card(q.nextInt(4)).bend(0, 0);
        g.pop();
    }

    private static void hung(Geo g, double x, double y, double turn, int kind) {
        g.push();
        g.at().move(x, y, .13).z(turn);
        tool(g, kind, .9);
        g.pop();
    }

    private static void grown(Geo g, int c, double[][] a, double[][] b) {
        g.skin(STEM, shade(c, 1.2)).tube(a, 4).tube(b, 4);
        for (int i = 0; i < 5; i++) {
            g.push();
            g.at().move(a[0][0], a[0][1] + .1 + i * .11, .16).z(i % 2 == 0 ? 1.1 : -1.1).x(-1.2);
            g.skin(LEAF, c).bend(0, .06).leaf(.22, .14, OVAL, 2, .6, .1).bend(0, 0);
            g.pop();
        }
    }

    /** Hung from the roof, a good way up from its own floor. Spanners, trailing. */
    private static void basket(Geo g, Random q) {
        int c = green(q);
        g.skin(COPPER, 0);
        for (int i = 0; i < 3; i++) {
            double a = i * 2.094;
            g.tube(new double[][]{{Math.cos(a) * .34, .1, Math.sin(a) * .34, .015}, {0, .9, 0, .015}}, 4);
        }
        g.tube(new double[][]{{0, .9, 0, .02}, {0, 4.5, 0, .02}}, 4);
        g.skin(ROOT, 0).lathe(new double[][]{{.14, -.26}, {.34, -.05}, {.38, .10}}, 8);
        g.skin(MOSS, 0).block(-.28, .06, -.28, .28, .16, .28);
        for (int i = 0; i < 7; i++) {
            double a = i * .8976 + q.nextDouble() * .4, l = r(q, .5, 1.3);
            double[] end = {Math.cos(a) * .52, -l, Math.sin(a) * .52};
            g.skin(STEM, c).bend(0, .14).tube(Geo.curve(5, new double[]{Math.cos(a) * .2, .14, Math.sin(a) * .2, .03}, new double[]{Math.cos(a) * .46, .10, Math.sin(a) * .46, .03}, new double[]{end[0], end[1], end[2], .025}), 4);
            g.push();
            g.at().move(end[0], end[1], end[2]).y(a).z(Math.PI + r(q, -.2, .2));
            g.bend(.14, .16);
            tool(g, q.nextInt(4), r(q, .1, .7));
            g.pop();
            for (int s = 0; s < 3; s++) {
                g.push();
                g.at().move(Math.cos(a) * .5, -l * (.15 + s * .28), Math.sin(a) * .5).y(Math.PI / 2 - a + (s - 1) * .8).x(.4);
                g.skin(LEAF, shade(c, r(q, .85, 1.2))).bend(.05, .14).leaf(r(q, .22, .34), r(q, .14, .22), HEART, 2, .7, .1);
                g.pop();
            }
        }
        g.bend(0, 0);
    }

    /** One light of a glass roof, three across and two and a half down, lying in x and z. Dead ones have lost their glass. */
    private static void glazing(Geo g, Random q, boolean dead) {
        g.skin(q.nextInt(4) == 0 ? VERDIGRIS : COPPER, 0);
        for (int i = 0; i < 3; i++) g.block(-1.5 + i, -.05, -1.25, -1.44 + i, .05, 1.25);
        g.block(-1.5, -.06, -1.28, 1.5, .06, -1.18);
        for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) {
            boolean gone = dead ? q.nextInt(4) > 0 : q.nextInt(9) == 0;
            double x = -1.46 + i, z = -1.2 + k * 1.22;
            if (!gone) g.skin(GRIME, 0).block(x, 0, z, x + .98, 0, z + 1.2);
            else g.skin(GLASS, 0).block(x, -.01, z, x + .2 + q.nextInt(3) * .1, .02, z + .3).block(x + .6, -.01, z + .9, x + .98, .02, z + 1.2);
        }
    }

    /** Pots in a pot in a pot; a watering can; a bag of earth, spilt. */
    private static void pots(Geo g, Random q, int seed) {
        int kind = Math.floorMod(seed, 3);
        if (kind == 0) {
            for (int i = 0; i < 3; i++) {
                g.push();
                g.at().move(i == 1 ? .18 : -.2, 0, i * .24 - .26);
                int n = 1 + q.nextInt(4);
                for (int k = 0; k < n; k++) {
                    g.push();
                    g.at().move(r(q, -.02, .02), k * .17, 0).z(r(q, -.05, .05));
                    pot(g, .20, .32);
                    g.pop();
                }
                g.pop();
            }
        } else if (kind == 1) {
            g.skin(VERDIGRIS, 0).lathe(new double[][]{{.26, 0}, {.26, .42}, {.20, .48}}, 8);
            g.skin(COPPER, 0).tube(new double[][]{{.2, .12, 0, .05}, {.52, .38, 0, .04}, {.60, .58, 0, .035}}, 4).block(.54, .56, -.10, .72, .64, .10);
            g.tube(Geo.curve(8, new double[]{-.24, .12, 0, .03}, new double[]{-.48, .40, 0, .03}, new double[]{-.20, .72, 0, .03}, new double[]{.16, .46, 0, .03}), 4);
            g.push();
            g.at().move(-.05, .46, 0);
            g.skin(GRASS, green(q)).bend(0, .3).tuft(q.nextInt(4)).bend(0, 0);
            g.pop();
        } else {
            g.skin(CLOTH, 0xA89068).block(-.38, 0, -.26, .30, .34, .22).block(-.34, .34, -.22, .24, .56, .16);
            g.skin(CLOTH, 0x7C6848).block(-.30, .56, -.14, .20, .64, .08);
            g.skin(SIGN, 0).sheet(-.26, .10, .225, .44, .34, 2, 2, 16, 13);
            g.skin(LOAM, 0).block(.24, 0, -.2, .52, .10, .34).block(.30, .10, -.1, .44, .18, .2);
            g.push();
            g.at().move(.38, .16, .04);
            tool(g, SPOON, .6);
            g.pop();
        }
    }

    /** Two boards on a wall, and what has been put on them for now. */
    private static void rack(Geo g, Random q) {
        for (int k = 0; k < 2; k++) {
            double y = -.62 + k * .78;
            g.skin(WOOD, 0).block(-1.2, y - .08, 0, 1.2, y, .42);
            g.skin(ROOT, 0).block(-1.0, y - .30, 0, -.88, y - .08, .12).block(-1.0, y - .18, 0, -.88, y - .08, .34).block(.88, y - .30, 0, 1.0, y - .08, .12).block(.88, y - .18, 0, 1.0, y - .08, .34);
            for (double x = -1.02; x < 1.05; x += r(q, .30, .42)) {
                g.push();
                g.at().move(x, y, .21);
                switch (q.nextInt(6)) {
                    case 0:
                        g.skin(HONEY, 0).glow(.55).px(-2, 0, -2, 2, 5, 2).skin(GLASS, 0).px(-2, 5, -2, 2, 6.5, 2).skin(COPPER, 0).px(-1.6, 6.5, -1.6, 1.6, 7.5, 1.6);
                        break;
                    case 1:
                        // Teeth, sorted.
                        g.skin(TOOTH, 0).px(-2, 0, -2, 2, 4, 2).skin(GLASS, 0).px(-2, 4, -2, 2, 6, 2).skin(COPPER, 0).px(-2, 6, -2, 2, 7, 2);
                        break;
                    case 2:
                        g.skin(RUST, 0).px(-2.5, 0, -2, 2.5, 6, 2).skin(CERAMIC, 0).px(-2.6, 1.5, -2.1, 2.6, 4.5, 2.1);
                        break;
                    case 3:
                        g.skin(SKIN, 0xD8C8A8).px(-2, 0, -2, 2, 4, 2).skin(EYELET, 0).glow(.4).sheet(-2 / 16., .1 / 16, 2.2 / 16, .25, .25, 0, 0, 12, 12);
                        break;
                    default:
                        pot(g, .13, .20);
                        g.at().move(0, .2, 0).y(q.nextDouble() * 3);
                        int c = green(q);
                        for (int i = 0; i < 4; i++) {
                            g.push();
                            g.at().y(i * 1.6).x(-r(q, .4, 1.1));
                            g.skin(LEAF, shade(c, r(q, .9, 1.2))).bend(0, .06).leaf(r(q, .18, .30), .13, OVAL, 2, .8, .1).bend(0, 0);
                            g.pop();
                        }
                        if (q.nextBoolean()) tool(g, q.nextInt(4), .25);
                }
                g.pop();
            }
        }
        // It has started on the wall below by itself.
        for (int i = 0; i < 3; i++) {
            double x = r(q, -1, 1);
            g.push();
            g.at().move(x, -1.5, .12);
            g.skin(IVY, green(q)).bend(.10, .02).card(q.nextInt(4)).bend(0, 0);
            g.pop();
        }
    }

    // ---- behind the wall

    /** A uniform on a root, with its cap. The root has got as far as the elbow. */
    private static void coat(Geo g, Random q) {
        g.skin(ROOT, 0).tube(new double[][]{{0, .1, 0, .10}, {.02, .06, .18, .07}, {.02, .16, .30, .05}}, 4);
        g.skin(CLOTH, 0x4E7468).block(-.34, -1.05, .06, .34, -.06, .26);
        g.skin(CLOTH, 0x3E5E56).bend(0, .04).block(-.36, -1.55, .05, -.04, -1.05, .27).block(.04, -1.48, .05, .36, -1.05, .26).bend(0, 0);
        g.skin(CLOTH, 0x4E7468).block(-.54, -.95, .08, -.34, -.12, .27).block(.34, -.80, .08, .54, -.12, .27);
        g.skin(CLOTH, 0xD8D0B0).block(-.35, -.72, .05, .35, -.62, .275).block(-.10, -.16, .24, .10, -.05, .28);
        g.skin(COPPER, 0);
        for (int i = 0; i < 4; i++) g.block(-.03, -.32 - i * .20, .26, .03, -.26 - i * .20, .29);
        g.skin(SIGN, 0).sheet(.09, -.36, .27, .2, .12, 3, 2, 13, 8);
        g.skin(CLOTH, 0x3E5E56).block(-.22, .12, .10, .22, .28, .46).block(-.24, .10, .40, .24, .14, .58);
        g.skin(COPPER, 0).block(-.06, .16, .45, .06, .25, .49);
        g.skin(ROOT, 0).tube(new double[][]{{.60, -1.6, .02, .06}, {.46, -1.0, .16, .05}, {.44, -.70, .20, .035}}, 4);
        for (int i = 0; i < 3; i++) g.skin(ROOT, 0).tube(new double[][]{{-.44, -.93, .18, .035}, {-.50 + i * .06, -1.12, .20 + i * .03, .025}, {-.52 + i * .09, -1.24, .26, .015}}, 4);
        int c = green(q);
        for (int i = 0; i < 4; i++) {
            g.push();
            g.at().move(.42 - i * .02, -1.0 + i * .12, .22).y((i % 2) * 2 - 1).x(-.4);
            g.skin(LEAF, c).bend(0, .05).leaf(.2, .13, OVAL, 2, .6, .1).bend(0, 0);
            g.pop();
        }
    }

    /** Dinner. A crate, a ring, a kettle, one mug, and a tin with a fork standing in it. */
    private static void galley(Geo g, Random q) {
        g.skin(WOOD, 0).px(-13, 0, -7, 13, 3, 7).px(-13, 5, -7, 13, 8, 7).px(-13, 10, -7, 13, 13, 7);
        g.skin(ROOT, 0).px(-14, 0, -7.5, -11, 13.5, 7.5).px(11, 0, -7.5, 14, 13.5, 7.5);
        g.skin(DARK, 0).px(-12, 1, -6, 12, 12, 6);
        g.skin(COPPER, 0).px(-10, 13, -5, 0, 15, 5);
        g.skin(HONEY, 0).glow(.95).px(-8, 15, -3, -2, 15.6, 3);
        g.push();
        g.at().move(-.31, .98, 0);
        g.skin(VERDIGRIS, 0).lathe(new double[][]{{.24, 0}, {.26, .14}, {.16, .32}, {.07, .36}}, 8);
        g.skin(COPPER, 0).tube(new double[][]{{.2, .12, 0, .045}, {.36, .22, 0, .035}, {.42, .32, 0, .03}}, 4);
        g.tube(Geo.curve(7, new double[]{-.18, .24, 0, .022}, new double[]{-.16, .52, 0, .022}, new double[]{.16, .52, 0, .022}, new double[]{.14, .26, 0, .022}), 4);
        g.pop();
        g.skin(CERAMIC, 0).px(3, 13, 1, 7, 18, 5).px(7, 14, 2.5, 8.5, 17, 3.5);
        g.skin(LOAM, 0).px(3.6, 18, 1.6, 6.4, 18.2, 4.4);
        g.skin(RUST, 0).px(6, 13, -5, 10, 17, -1);
        g.push();
        g.at().move(.5, 1.0, -.19).z(-.3);
        tool(g, FORK, .5);
        g.pop();
    }

    /** How long. The wall has healed over the oldest of them. */
    private static void days(Geo g, Random q) {
        g.skin(TALLY, 0).sheet(-1, -.8, .04, 2, 1.8, 0, 0, 32, 29);
        g.skin(SKIN, 0xB08878).block(-1.1, .85, 0, 1.05, 1.08, .10).block(-1.1, -.9, 0, -.94, .9, .09).block(-1.0, -.96, 0, 1.0, -.78, .08).block(.94, -.8, 0, 1.12, 1.0, .07);
        for (int i = 0; i < 5; i++) {
            double x = -.9 + i * .42 + r(q, -.08, .08), l = r(q, .12, .5);
            g.block(x, .88 - l, 0, x + .14, .9, .08);
        }
        g.push();
        g.at().move(.55, -.95, .12).z(.3);
        tool(g, SPOON, .4);
        g.pop();
    }

    /** Lights, on a wire that is mostly wire. */
    private static void string(Geo g, Random q, double[][] p) {
        g.skin(q.nextInt(2) == 0 ? CABLE : ROOT, 0).bend(.02, .02).tube(p, 4);
        for (int i = 1; i < p.length - 1; i += 2) {
            boolean out = q.nextInt(7) == 0;
            double x = p[i][0], y = p[i][1], z = p[i][2];
            g.skin(COPPER, 0).block(x - .05, y - .13, z - .05, x + .05, y - .02, z + .05);
            g.skin(out ? GLASS : GLOW, 0).glow(out ? 0 : 1).block(x - .08, y - .32, z - .08, x + .08, y - .13, z + .08).glow(0);
        }
        g.bend(0, 0);
    }

    /** An ordinary plant in an ordinary pot, on a stool, watered. It is the only one in the city, and somebody loved it. */
    private static void houseplant(Geo g, Random q) {
        g.skin(WOOD, 0).px(-6, 7, -6, 6, 9, 6).px(-5, 0, -5, -3, 7, -3).px(3, 0, -5, 5, 7, -3).px(-5, 0, 3, -3, 7, 5).px(3, 0, 3, 5, 7, 5);
        g.push();
        g.at().move(0, .56, 0);
        g.skin(CERAMIC, 0).lathe(new double[][]{{.32, 0}, {.32, .05}}, 8);
        g.at().move(0, .05, 0);
        g.skin(CERAMIC, 0).lathe(new double[][]{{.18, 0}, {.27, .34}}, 8);
        g.skin(CLOTH, 0x8A4A3C).block(-.27, .20, -.27, .27, .26, .27);
        g.skin(LOAM, 0).block(-.19, .33, -.19, .19, .36, .19);
        for (int i = 0; i < 9; i++) {
            g.push();
            g.at().move(0, .34, 0).y(i * 2.4).x(-(1.35 - i * .10));
            g.skin(BLADE, 0x8CC060).bend(0, .06).leaf(.75 - i * .03, .16, LANCE, 4, .5, .15);
            g.pop();
        }
        g.bend(0, 0);
        g.pop();
    }

    private static void slippers(Geo g) {
        for (int s = -1; s <= 1; s += 2) {
            g.push();
            g.at().move(s * .17, 0, s * .05).y(s * .18);
            g.skin(CLOTH, 0x9C4A40).px(-2, 0, -4, 2, 1, 5).px(-2.4, 1, 0, 2.4, 3, 5.4);
            g.skin(CLOTH, 0xD8D0B0).px(-2.6, 2.4, -.6, 2.6, 3.4, .6);
            for (int k = -1; k <= 1; k += 2) g.skin(EYELET, 0).glow(.3).px(k * 1.2 - .5, 3, 3, k * 1.2 + .5, 4, 4);
            g.pop();
        }
    }

    // ---- and what is awake

    /** Whoever works here. It came with the bench, and has not stopped since. */
    static final class Grafter extends Actor {
        private float busy;

        Grafter(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return .8;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y + 1, z);
            // A look at whoever has come in, and then back to work.
            boolean look = d < 7 && (age / 50 % 4 == 0 || d < 2.5);
            care += ((look ? 1 : 0) - care) * .15f;
            busy = 1 - care;
            if (look) watch(me.posX, me.posY + 1.5, me.posZ, 1.5, .2f);
            else turn((float) Math.sin(age * .02) * .3f, -.9f, .15f);
        }

        private static final Maker BODY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().move(0, 0, -.22);
                pot(g, .30, .34);
                int c = 0x6C9A54;
                for (int i = 0; i < 9; i++) {
                    g.push();
                    g.at().move(0, .36, 0).y(i * .6981).x(-.25 - i % 3 * .25);
                    g.skin(LEAF, shade(c, .8 + i % 3 * .2)).bend(0, .04).leaf(.50, .26, OVAL, 3, .9, .15);
                    g.pop();
                }
                g.bend(0, 0);
                g.at().move(0, .42, 0);
                g.skin(FLESH, 0).ball(.20, .18, .20, 8);
                g.pop();
            }
        };
        /** Up along +y, a joint at each end. */
        private static final Maker ARM = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0x7CA85C).tube(new double[][]{{0, 0, 0, .06}, {.03, .3, 0, .045}, {0, .62, 0, .055}}, 4);
                g.skin(COPPER, 0).block(-.07, .56, -.07, .07, .66, .07);
                g.push();
                g.at().move(.04, .3, 0).y(1.5).x(-.5);
                g.skin(LEAF, 0x86B060).leaf(.2, .12, OVAL, 2, .6, .1);
                g.pop();
            }
        };
        private static final Maker NECK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0x7CA85C).tube(Geo.curve(7, new double[]{0, 0, 0, .07}, new double[]{0, .35, -.14, .06}, new double[]{0, .75, -.10, .05}, new double[]{0, 1.0, .10, .05}), 4);
            }
        };
        private static final Maker HEAD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().scale(.55);
                eyeball(g);
                g.pop();
                // A jeweller's glass, on a strap.
                g.skin(COPPER, 0).px(-4, -4, 3, 4, -3, 6).px(-4, 3, 3, 4, 4, 6).px(-4, -3, 3, -3, 3, 6).px(3, -3, 3, 4, 3, 6).px(-4.5, 1, -4, 4.5, 2, 3);
                for (int i = -2; i <= 2; i++) {
                    g.push();
                    g.at().move(0, .22, 0).y(Math.PI + i * .6).x(-.3);
                    g.skin(PETAL, 0xC8A050).leaf(.34, .16, OVAL, 2, .8, .1);
                    g.pop();
                }
            }
        };
        private static final Maker BLADE_A = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-.8, -1, -.4, .8, 7, .4).skin(CLOTH, 0x9C4A40).px(-2.4, -5, -.6, .4, -1, .6);
            }
        };
        private static final Maker NEEDLE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(TOOTH, 0).px(-.4, 0, -.4, .4, 7, .4).skin(COPPER, 0).px(-1, -1, -1, 1, 0, 1);
                g.skin(SAP, 0).tube(new double[][]{{0, .02, 0, .015}, {.10, .12, .05, .015}, {.05, .28, .02, .015}}, 4);
            }
        };
        /** What is on the bench: half a street lamp, and half a tulip. It is asleep, going by its breathing. */
        private static final Maker WORK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CLOTH, 0xD8D0B0).block(-.62, 0, -.18, .62, .04, .24);
                g.skin(COPPER, 0).block(-.62, .06, -.06, -.12, .18, .06).block(-.70, .02, -.14, -.58, .22, .14);
                g.skin(GLOW, 0).glow(.8).block(-.92, .04, -.11, -.70, .22, .11);
                g.skin(STEM, 0x8CB45C).tube(new double[][]{{-.14, .12, 0, .07}, {.2, .13, .02, .06}, {.46, .14, 0, .06}}, 4);
                for (int i = 0; i < 4; i++) {
                    g.push();
                    g.at().move(.44, .14, 0).y(Math.PI / 2).z(i * 1.5708).move(0, .06, 0).x(-.15);
                    g.skin(PETAL, 0xB4644C).leaf(.36, .22, OVAL, 3, -.4, .2);
                    g.pop();
                }
                // Stitches.
                g.skin(CLOTH, 0x302820);
                for (int i = 0; i < 4; i++) g.block(-.20 + i * .045, .19, -.07 + i % 2 * .03, -.18 + i * .045, .21, .05 + i % 2 * .03);
            }
        };

        private void arm(Living.Pen pen, Place at, double x, double lean, double out, double bend, Place[] hand) {
            Place a = pen.copy(at).move(x, .38, -.12).z(lean).x(out);
            pen.draw(piece("grafter.arm", ARM), a);
            Place b = pen.copy(a).move(0, .62, 0).x(bend).z(-lean * 1.6);
            pen.draw(piece("grafter.arm", ARM), b);
            hand[0] = pen.copy(b).move(0, .66, 0);
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float k = busy, s = (float) Math.sin(now * .13), c = (float) Math.sin(now * .31);
            pen.draw(piece("grafter", BODY), at);
            float br = 1 + (float) Math.sin(now * .06) * .05f;
            pen.draw(piece("grafter.work", WORK), pen.copy(at).move(.1, 0, .22).scale(1, br, 1));
            Place[] hand = new Place[1];
            arm(pen, at, .2, -.55 + s * .06 * k, .05, 1.55 + c * .12 * k, hand);
            float open = .16f + Math.max(0, c) * .35f * k;
            pen.draw(piece("grafter.blade", BLADE_A), pen.copy(hand[0]).z(open));
            pen.draw(piece("grafter.blade", BLADE_A), pen.copy(hand[0]).scale(-1, 1, 1).z(open));
            arm(pen, at, -.2, .50, .10 + s * .10 * k, 1.75 - s * .30 * k, hand);
            pen.draw(piece("grafter.needle", NEEDLE), hand[0]);
            pen.draw(piece("grafter.neck", NECK), pen.copy(at).move(0, .42, -.2));
            pen.draw(piece("grafter.head", HEAD), pen.copy(at).move(0, 1.46, -.06).y(mix(lastYaw, yaw, t)).x(-mix(lastPitch, pitch, t)));
        }
    }

    /** The back of one of the eyes the city watches the street with. It is not used to being watched. */
    static final class Looker extends Actor {
        Looker(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return .3;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y, z);
            // One after another they turn round.
            boolean seen = d < 9 && age / 30 % 7 > (p.seed & 3) - 1;
            care += ((seen ? 1 : 0) - care) * .06f;
            if (seen) watch(me.posX, me.posY + 1.5, me.posZ, 0, .12f);
            yaw = Math.max(-1, Math.min(1, yaw));
            pitch = Math.max(-.7f, Math.min(.7f, pitch));
        }

        private static final Maker SOCKET = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 10; i++) {
                    double a = i * .6283;
                    g.push();
                    g.at().move(Math.cos(a) * .56, Math.sin(a) * .56, .06).z(a);
                    g.skin(i % 4 == 0 ? COPPER : FLESH, 0).block(-.13, -.19, -.1, .13, .19, .14 + i % 3 * .04);
                    g.pop();
                }
                g.skin(DARK, 0).block(-.46, -.46, -.05, .46, .46, .02);
                // Everything it sees goes down these.
                for (int i = 0; i < 4; i++) {
                    double a = -2.4 + i * .5, l = 1.1 + i % 2 * .5;
                    g.skin(i == 1 ? SAP : i == 2 ? CABLE : FLESH, 0).tube(Geo.curve(7, new double[]{Math.cos(a) * .5, Math.sin(a) * .5, .14, .07}, new double[]{Math.cos(a) * .8, Math.sin(a) * .8, .22, .06}, new double[]{Math.cos(a) * .9 + (i - 1.5) * .1, -l, .10, .05}, new double[]{(i - 1.5) * .3, -l - .8, .02, .04}), 4);
                }
            }
        };
        private static final Maker BALL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().scale(1.05);
                eyeball(g);
                g.pop();
                g.skin(FLESH, 0).tube(new double[][]{{0, 0, -.32, .12}, {.05, -.04, -.55, .09}, {-.05, -.20, -.62, .07}}, 4);
                g.skin(SAP, 0).block(-.20, -.02, -.36, .24, .03, -.30).block(-.04, -.22, -.36, 0, .22, -.30);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t), b = beat();
            pen.draw(piece("peeper", SOCKET), at);
            pen.draw(piece("peeper.ball", BALL), pen.copy(at).move(0, 0, .22 + (1 - Math.abs(c * 2 - 1)) * .14).y(Math.PI * (1 - c) + mix(lastYaw, yaw, t) * c + Math.sin(now * .04 + p.seed) * .12).x(-mix(lastPitch, pitch, t) * c).scale(1 + b * .06));
        }
    }

    /** A leaf, two hooks, and a member of staff. Do not wake them. */
    static final class Hammock extends Actor {
        Hammock(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return .5;
        }

        private static final Maker BED = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int c = 0x6E9650;
                for (int i = 0; i < 9; i++) {
                    double x = -1.2 + i * .3, sag = -.26 * (1 - Math.pow(x / 1.35, 2)), w = .52 * Math.sqrt(1 - Math.pow(x / 1.65, 2));
                    int rgb = shade(c, .85 + i % 2 * .18);
                    g.skin(POD, rgb).block(x - .16, sag - .06, -w * .8, x + .16, sag + .04, w * .8);
                    g.block(x - .16, sag, -w - .05, x + .16, sag + .34, -w * .8 + .04).block(x - .16, sag, w * .8 - .04, x + .16, sag + .30 - i % 2 * .05, w + .05);
                }
                for (int s = -1; s <= 1; s += 2) for (int k = -1; k <= 1; k++) g.skin(ROOT, 0).tube(new double[][]{{s * 1.25, .06, k * .26, .05}, {s * 1.6, .34, k * .12, .045}, {s * 2.1, .85, 0, .06}}, 4);
                // Boots on.
                for (int k = -1; k <= 1; k += 2) {
                    g.push();
                    g.at().move(1.12, .18, k * .15).x(k * .25);
                    g.skin(DARK, 0).block(-.1, -.02, -.10, .10, .34, .10).skin(RUST, 0).block(.10, -.04, -.11, .15, .36, .11);
                    g.pop();
                }
                // The arm that has slid out, and the hand, that is mostly root by now.
                g.skin(CLOTH, 0x4E7468).tube(new double[][]{{-.35, .10, .48, .09}, {-.32, -.12, .62, .09}, {-.30, -.42, .64, .08}}, 4);
                g.skin(CLOTH, 0xD8D0B0).block(-.40, -.50, .54, -.20, -.42, .74);
                g.skin(ROOT, 0).tube(new double[][]{{-.30, -.48, .64, .06}, {-.29, -.62, .64, .07}}, 4);
                for (int i = 0; i < 4; i++) g.tube(new double[][]{{-.36 + i * .045, -.62, .64, .03}, {-.40 + i * .07, -.80, .66, .025}, {-.38 + i * .06, -.92 + i % 2 * .05, .62, .015}}, 4);
            }
        };
        /** From chin to ankle, pivoting on nothing: it goes up and down. */
        private static final Maker BLANKET = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(PATCHWORK, 0).block(-.62, .10, -.36, 1.0, .38, .36).block(-.45, .38, -.26, .80, .50, .26).block(-.5, .02, .34, .7, .34, .58);
            }
        };
        private static final Maker FACE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(CLOTH, 0xD8D0B0).block(-1.2, .0, -.32, -.72, .16, .32);
                g.skin(SKIN, 0xB09878).block(-1.10, .14, -.18, -.72, .46, .18);
                // Cap over the eyes, and what has seeded itself in it.
                g.skin(CLOTH, 0x3E5E56).block(-1.18, .36, -.21, -.84, .54, .21).block(-.90, .42, -.23, -.70, .47, .23);
                g.skin(COPPER, 0).block(-.85, .47, -.05, -.82, .53, .05);
                g.skin(SKIN, 0xA88868).block(-.74, .26, -.04, -.64, .34, .04);
                for (int i = 0; i < 3; i++) {
                    g.push();
                    g.at().move(-1.0, .52, -.08 + i * .08).y(i * 2.1).x(-1.0);
                    g.skin(LEAF, 0x86B060).bend(0, .1).leaf(.26, .13, OVAL, 2, .5, .1).bend(0, 0);
                    g.pop();
                }
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float b = (float) Math.sin(now * .045);
            Place a = pen.copy(at).move(0, .85, 0).x(Math.sin(now * .022 + p.seed) * .05).move(0, -.85, 0);
            pen.draw(piece("hammock", BED), a);
            pen.draw(piece("hammock.face", FACE), pen.copy(a).move(0, b * .008, 0));
            pen.draw(piece("hammock.blanket", BLANKET), pen.copy(a).scale(1, 1 + b * .09, 1));
        }
    }
}
