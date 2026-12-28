package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.*;
import static com.riftfall.client.living.Geo.*;

/** Business premises, and what they have become. */
final class Street {
    private Street() {}

    static void grow(Geo g, Random q, Prop p, double tx, double ty, double tz) {
        switch (p.sort) {
            case DISPLAY: display(g, q, wide(p), p.kind, p.dead); break;
            case TRADE: trade(g, q, p.kind); break;
            case STALL: stall(g, q, p.kind); break;
            case WASHING: washing(g, q, tx, ty, tz); break;
            default:
        }
    }

    static Actor of(Prop p, double x, double y, double z) {
        switch (p.sort) {
            case AWNING: return new Awning(p, x, y, z);
            case WATCHER: return new Watcher(p, x, y, z);
            default: return new Clock(p, x, y, z);
        }
    }

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    /** Blocks across. A shop front is given by its middle and one end. */
    private static int wide(Prop p) {
        return (int) Math.round(2 * Math.hypot(p.tx - p.x, p.tz - p.z));
    }

    // ---- shops, by trade: bread, boots, teeth, hats, eyes, greens, meat

    static final int BREAD = 0, BOOTS = 1, TEETH = 2, HATS = 3, EYES = 4, VEG = 5, MEAT = 6;
    private static final int[] FRONT = {0xB49A62, 0x5E8478, 0xBCB8A0, 0x4E6E7C, 0x9C8248, 0x6E8E50, 0xA47C68};
    private static final int[][] CLOTHS = {{0xD0A048, 0xF0E4C0}, {0x4E9484, 0xECE4C4}, {0x7EA8B4, 0xF4ECD0}, {0x44708C, 0xE4D49C}, {0xD08A2C, 0xF0E0B4}, {0x7CA83C, 0xF0E8BC}, {0xB8684A, 0xF0DCB8}};

    /** Faces +z out of a hole in the wall two blocks deep, with the foot of it at the origin. */
    private static void display(Geo g, Random q, int w, int kind, boolean dead) {
        double h = w * 8;
        g.skin(GLAZE, dead ? shade(FRONT[kind], .6) : FRONT[kind]);
        g.px(-h, 0, -4, h, 13, 2);
        for (int s = -1; s <= 1; s += 2) g.px(s * (h + 3.5) - 3.5, 0, -2, s * (h + 3.5) + 3.5, 64, 3);
        g.px(-h - 7, 66, -4, h + 7, 80, 3);
        g.skin(COPPER, 0).px(-h, 13, -30, h, 15, 5).px(-h - 8, 64, -4, h + 8, 66, 5).px(-h - 8, 80, -4, h + 8, 82, 5);
        // The name over the door.
        int n = Math.max(1, w / 3);
        for (int i = 0; i < n; i++) g.skin(SIGN, 0xFFFFFF).sheet((i - n / 2.) * 1.75, 66.5 / 16, 3.4 / 16, 1.75, 13 / 16., 2, q.nextInt(2) * 16 + 1, 30, 15 + 0 * i);
        g.skin(dead ? PANE_DARK : PANE, 0xFFFFFF);
        for (int i = 0; i < w; i++) g.sheet(i - w / 2., .9, -1.86, 1, 2, i % 2 * 16, 0, i % 2 * 16 + 16, 32).sheet(i - w / 2., 2.9, -1.86, 1, 1.1, i % 2 * 16, 4, i % 2 * 16 + 16, 21);
        if (dead) {
            wreck(g, q, w);
            return;
        }
        // Where the frame used to be, something has kept its shape and taken its place.
        if (kind != EYES) for (int i = 0; i <= w; i += 2) {
            double x = Math.min(i, w) - w / 2., j = r(q, -.12, .12);
            g.skin(i % 4 == 0 ? COPPER : ROOT, 0).tube(new double[][]{{x, .9, .08, .10}, {x + j, 1.7, .05, .07}, {x + j * .5, 2.7, .05, .06}, {x, 4.05, .08, .11}}, 4);
            if (i % 4 != 0) g.tube(new double[][]{{x + j, 2.6, .05, .05}, {x + j + .3, 3.1, .05, .045}, {x + 1, 3.45, .05, .03}}, 4);
        }
        for (int i = 0; i < w; i++) {
            double x = i - (w - 1) / 2.;
            g.push();
            g.at().move(x + r(q, -.08, .08), 15 / 16., -.95 + (i % 2) * .22);
            goods(g, q, kind, i);
            g.pop();
        }
    }

    static void goods(Geo g, Random q, int kind, int i) {
        switch (kind) {
            case BREAD:
                // It has been proving for a long time.
                for (int k = 0; k < 2; k++) {
                    double a = k == 0 ? 7 + q.nextInt(2) : 5;
                    g.push();
                    g.at().move(k * .1, k * .56, k * -.15).y(r(q, -.3, .3));
                    g.skin(WOOD, 0).px(-7, 0, -5, 7, 1, 5);
                    g.skin(SKIN, 0xB87E3E).px(-a, 1, -4, a, 7, 4).skin(SKIN, 0xD09A56).px(-a + 1, 7, -3, a - 1, 9, 3);
                    for (int s = -1; s <= 1; s++) g.skin(s == 0 && q.nextBoolean() ? FLESH : SKIN, 0xF0DCB0).px(s * 4 - 1, 8, -3.4, s * 4 + 1, 9.6, 4.4);
                    g.pop();
                }
                if (q.nextInt(3) == 0) sprout(g, q, .95);
                break;
            case BOOTS:
                boot(g, q, 1 + (i % 2) * .15, true);
                break;
            case TEETH:
                dentures(g, .75 + (i * 5 % 3) * .28);
                break;
            case HATS: {
                double y = 8 + i * 5 % 3 * 6;
                g.skin(STEM, 0xD8CDA8).px(-2, 0, -2, 2, y, 2).px(-3, 0, -3, 3, 2, 3);
                g.skin(FLESH, 0).px(-6, y - 1, -6, 6, y, 6);
                hat(g, i + q.nextInt(2), y);
                break;
            }
            case VEG:
                g.skin(WOOD, 0).px(-7, 0, -6, 7, 5, 6);
                for (int k = 0; k < 3; k++) {
                    int c = shade(new int[]{0x8CB050, 0xA8B45C, 0x6C9A54}[(i + k) % 3], r(q, .9, 1.15));
                    g.push();
                    g.at().move((k - 1) * .27, .50 + (k == 1 ? .30 : 0), k == 1 ? -.1 : .06).y(r(q, -.3, .3));
                    g.skin(POD, c).ball(.24, .25, .22, 8);
                    // Asleep, all of them.
                    g.skin(SKIN, shade(c, .8)).px(-3, -1, 3, 3, 2, 4).skin(DARK, 0).px(-3, -1.6, 3.2, 3, -.8, 4.2);
                    g.at().move(0, .22, 0);
                    g.skin(LEAF, shade(c, 1.1)).leaf(.34, .2, OVAL, 2, 1, 0);
                    g.pop();
                }
                break;
            default: {
                double t = 44 - i % 2 * 2;
                g.skin(COPPER, 0).px(-9, 44, -1, 9, 46, 1).px(-1, 38, -.5, 0, 44, .5);
                if (i % 3 == 1) for (int k = 0; k < 6; k++) g.skin(FLESH, 0).px(-2 + k % 2, t - 11 - k * 5, -2, 2 + k % 2, t - 7 - k * 5, 2);
                else {
                    double l = i % 3 == 0 ? 26 : 19;
                    g.skin(FLESH, 0).px(-2, t - 9, -2, 2, t - 5, 2).px(-4, t - 14, -3, 4, t - 9, 3).px(-6, t - l + 3, -4, 6, t - 14, 4).px(-4, t - l, -3, 4, t - l + 3, 3);
                    g.skin(TOOTH, 0).px(-1, t - 5, -1, 1, t - 2, 1).skin(ROOT, 0).px(-6.5, t - l + 6, -4.5, 6.5, t - l + 7, 4.5);
                }
            }
        }
    }

    static void sprout(Geo g, Random q, double y) {
        g.push();
        g.at().move(0, y, 0).y(q.nextDouble() * 6);
        g.skin(STEM, 0x86B050).bend(0, .1).px(-.5, 0, -.5, .5, 5, .5);
        g.at().move(0, .3, 0);
        for (int s = 0; s < 2; s++) {
            g.at().y(Math.PI);
            g.push();
            g.at().x(-.5);
            g.skin(LEAF, green(q)).leaf(.3, .18, OVAL, 2, 1, 0);
            g.pop();
        }
        g.bend(0, 0);
        g.pop();
    }

    /** Toe along +z. Whoever wore it is not in it, but something is. */
    static void boot(Geo g, Random q, double k, boolean grown) {
        g.push();
        g.at().scale(k);
        g.skin(DARK, 0).px(-3, 0, -5, 3, 1.5, 7);
        g.skin(RUST, 0).px(-3, 1.5, -5, 3, 5, 6.5).px(-3, 5, -5, 3, 13, 1).px(-2, 5, 1, 2, 6.5, 4);
        g.skin(COPPER, 0).px(-3.4, 11, -5.4, 3.4, 13, 1.4);
        g.skin(CLOTH, 0xC8C4A8).px(-1.5, 6.5, 1, 1.5, 7.4, 2).px(-1.5, 8.5, 1, 1.5, 9.4, 2);
        if (grown) {
            g.skin(ROOT, 0);
            for (int i = 0; i < 4; i++) {
                double a = i * 1.7 + .5;
                g.tube(new double[][]{{Math.cos(a) * .12, .12, Math.sin(a) * .2, .05}, {Math.cos(a) * .36, .10, Math.sin(a) * .42, .045}, {Math.cos(a) * .52, -.04, Math.sin(a) * .62, .03}}, 4);
            }
            sprout(g, q, .78);
        }
        g.pop();
    }

    static void dentures(Geo g, double k) {
        g.push();
        g.at().scale(k);
        for (int s = 0; s < 2; s++) {
            g.push();
            if (s == 1) g.at().move(0, .14, -.36).x(-.62).move(0, 0, .36);
            double y = s == 0 ? 0 : 6;
            g.skin(FLESH, 0).px(-7, y, -5, -4, y + 3, 5).px(4, y, -5, 7, y + 3, 5).px(-5, y, 3, 5, y + 3, 7).px(-5, y, -5, 5, y + 1, 4);
            for (int i = 0; i < 9; i++) {
                double x = i < 3 ? -5.5 : i > 5 ? 5.5 : (i - 4) * 3, z = i < 3 ? -3 + i * 3 : i > 5 ? -3 + (i - 6) * 3 : 5.4;
                g.skin(TOOTH, 0).px(x - 1.2, s == 0 ? y + 3 : y - 3 - i % 2, z - 1.2, x + 1.2, s == 0 ? y + 6 - i % 3 : y, z + 1.2);
            }
            g.pop();
        }
        g.pop();
    }

    /** Some of them were always mushrooms. */
    static void hat(Geo g, int k, double y) {
        switch (k % 3) {
            case 0: g.skin(CLOTH, 0x3E4E54).px(-8, y, -8, 8, y + 1.5, 8).px(-5, y + 1.5, -5, 5, y + 12, 5).skin(CLOTH, 0xC08A4C).px(-5.4, y + 2, -5.4, 5.4, y + 4, 5.4); break;
            case 1: g.skin(SHELF, 0).px(-9, y, -9, 9, y + 2, 9).px(-7, y + 2, -7, 7, y + 5, 7).px(-4, y + 5, -4, 4, y + 7, 4); break;
            default: g.skin(CLOTH, 0x8E9A78).px(-6, y, -6, 6, y + 4, 6).px(-5, y + 4, -5, 5, y + 7, 5).px(-6, y, 6, 6, y + 1, 10).skin(SHELF, 0).px(-2, y + 7, -2, 2, y + 9, 2);
        }
    }

    /** Nobody has reopened it. Something has moved in. */
    private static void wreck(Geo g, Random q, int w) {
        double h = w / 2.;
        for (int i = 0; i <= w; i += 2) {
            double x = i - h, top = r(q, .5, 1.6);
            g.skin(COPPER, 0).tube(new double[][]{{x, .9, .05, .07}, {x + r(q, -.2, .2), .9 + top, r(q, -.1, .25), .05}}, 4);
        }
        for (int i = 0; i < w + 2; i++) {
            // Out over the sill, and down on to the pavement.
            double x = r(q, -h + .3, h - .3), o = r(q, .4, 1.3), t = r(q, .08, .19);
            g.skin(ROOT, 0).tube(new double[][]{{x * .7, 2.2 + r(q, 0, 1.2), -1.7, t * 1.2}, {x * .9, 1.35, -.7, t}, {x, 1.05, .22, t}, {x + .1, .5, .42, t}, {x + r(q, -.4, .4), .06, o, t * .7}, {x + r(q, -.6, .6), -.05, o + .6, t * .3}}, 4);
        }
        for (int i = 0; i < w; i++) {
            g.push();
            g.at().move(i - h + .5, .9, r(q, -1.3, -.3));
            if (i % 2 == 0) fern(g, q);
            else shrub(g, q, 5);
            g.pop();
            g.bend(0, 0);
        }
    }

    /** What every shop used to hang out so that people who could not read would know. Stands out along +z, and is seen from the side. */
    private static void trade(Geo g, Random q, int kind) {
        g.skin(COPPER, 0).px(-1.5, -6, 0, 1.5, 6, 1.5).tube(new double[][]{{0, .2, 0, .05}, {0, .24, .8, .05}}, 4);
        g.skin(ROOT, 0).tube(new double[][]{{0, .24, .7, .08}, {.05, .30, 1.2, .07}, {0, .22, 1.75, .06}, {0, .36, 2.05, .03}}, 4).tube(new double[][]{{0, -.3, .05, .06}, {0, -.1, .4, .05}, {0, .22, .8, .04}}, 4);
        g.skin(CABLE, 0).px(-.5, -5, 14, .5, 4, 15).px(-.5, -5, 25, .5, 4, 26);
        g.push();
        // From here x runs along the bracket.
        g.at().move(0, -.32, 1.25).y(-Math.PI / 2);
        g.bend(.04, .04);
        switch (kind) {
            case BREAD:
                g.skin(SKIN, 0xB87E3E).px(-9, -9, -2, 9, -3, 2).px(-7, -3, -2, 7, 0, 2).px(-12, -12, -2, -6, -6, 2).px(6, -12, -2, 12, -6, 2);
                for (int i = -1; i <= 1; i++) g.skin(SKIN, 0xE8CC90).px(i * 5 - 1, -9, -2.6, i * 5 + 1, -1, 2.6);
                g.skin(FLESH, 0).px(-6, -10, -1, 6, -9, 1);
                break;
            case BOOTS:
                g.push();
                g.at().move(0, -1.35, 0).y(Math.PI / 2);
                boot(g, q, 1.7, true);
                g.pop();
                break;
            case TEETH:
                g.skin(TOOTH, 0).px(-9, -11, -4, 9, -1, 4).px(-7, -1, -3, -2, 1, 3).px(2, -1, -3, 7, 1, 3);
                g.skin(ROOT, 0).tube(new double[][]{{-.35, -.65, 0, .16}, {-.42, -1.1, 0, .12}, {-.30, -1.5, .1, .06}, {-.4, -1.9, 0, .02}}, 4).tube(new double[][]{{.35, -.65, 0, .16}, {.38, -1.05, .05, .13}, {.55, -1.45, 0, .07}, {.45, -1.7, 0, .02}}, 4);
                g.skin(FLESH, 0).px(-9.5, -12, -4.5, 9.5, -10, 4.5);
                break;
            case HATS:
                g.push();
                g.at().move(0, -1.15, 0);
                hat(g, 0, 0);
                g.skin(SHELF, 0).px(-9, -2, -9, 9, 0, 9).skin(FLESH, 0).px(-8, -3, -8, 8, -2, 8);
                g.pop();
                break;
            case EYES:
                for (int s = -1; s <= 1; s += 2) {
                    g.skin(COPPER, 0).px(s * 8 - 7, -14, -1, s * 8 + 7, -12, 1).px(s * 8 - 7, -2, -1, s * 8 + 7, 0, 1).px(s * 8 - 7, -14, -1, s * 8 - 5, 0, 1).px(s * 8 + 5, -14, -1, s * 8 + 7, 0, 1);
                    g.skin(SKIN, 0xD8C8A8).px(s * 8 - 5, -12, -.6, s * 8 + 5, -2, .6);
                    g.skin(EYELET, 0xFFFFFF).glow(.3).sheet((s * 8 - 5) / 16., -.75, .06, .625, .625, 0, 0, 12, 12);
                    g.push();
                    g.at().y(Math.PI);
                    g.sheet((-s * 8 - 5) / 16., -.75, .06, .625, .625, 0, 0, 12, 12);
                    g.pop();
                }
                break;
            case VEG:
                g.skin(POD, 0xA8B44C).px(-7, -15, -4, 7, -5, 4).px(-5, -17, -3, 5, -15, 3).px(-4, -5, -3, 4, 0, 3);
                g.skin(LEAF, 0x7CA84C).px(-1, 0, -1, 8, 1, 3).px(-9, -1, -2, -1, 0, 2);
                g.skin(SKIN, 0x8C9A40).px(-4, -10, -4.6, 4, -7, 4.6).skin(DARK, 0).px(-4, -10.7, -4.8, 4, -9.9, 4.8);
                break;
            default:
                g.skin(FLESH, 0).px(-9, -14, -3, 5, -3, 3).px(-7, -16, -2, 3, -14, 2).px(5, -11, -2, 8, -5, 2);
                g.skin(TOOTH, 0).px(8, -9, -1, 14, -7, 1).px(13, -11, -1, 15, -5, 1);
                g.skin(SHELF, 0).px(-10, -13, -2.4, -8, -4, 2.4);
        }
        g.bend(0, 0);
        g.pop();
    }

    /** Three blocks along x: a counter, and a roof on four stems that has gone to leaf. */
    private static void stall(Geo g, Random q, int kind) {
        g.skin(WOOD, 0).px(-24, 9, -7, 24, 11, 8);
        // It took root, came up behind the counter and made its own shade.
        for (int i = 0; i < 5; i++) {
            double x = -1.4 + i * .7, k = r(q, .09, .15);
            g.skin(ROOT, 0).tube(new double[][]{{x * 1.12, -.05, r(q, .2, .6), k * .6}, {x, .22, .28, k}, {x * .8, .52, .05, k * .9}, {x * .45, .62, -.3, k}}, 4);
        }
        double lean = r(q, -.35, .35);
        int lining = new int[]{0, 0xD8A03C, 0x7C6CA0, 0xC87848}[q.nextInt(4)];
        g.skin(ROOT, 0).tube(new double[][]{{.3, -.1, -.35, .26}, {.05, .6, -.40, .20}, {-.12, 1.5, -.44, .16}, {lean, 2.35, -.40, .13}, {lean, 2.85, -.2, .09}}, 4);
        g.skin(SAP, 0).tube(new double[][]{{.12, .7, -.19, .04}, {-.06, 1.5, -.25, .04}, {lean, 2.3, -.26, .035}}, 4);
        for (int i = 0; i < 5; i++) {
            double a = new double[]{-1.45, 1.45, -.45, .55, 2.8}[i] + r(q, -.12, .12), l = i < 2 ? 1.95 : i < 4 ? 1.45 : 1.0;
            int c = green(q);
            g.push();
            g.at().move(lean, 2.85 - i * .03, -.25).y(a).x(-.22);
            g.skin(FROND, c).bend(.02, .10).leaf(l, i < 2 ? 1.5 : 1.15, HEART, 7, r(q, .9, 1.3), .16);
            g.at().move(0, -.06, 0);
            g.skin(lining == 0 ? FLESH : PETAL, lining).leaf(l * .96, i < 2 ? 1.35 : 1.0, HEART, 7, r(q, .9, 1.3), .16);
            g.pop();
        }
        g.bend(0, 0);
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move(i - 1 + r(q, -.06, .06), 11 / 16., -.02);
            goods(g, q, kind == MEAT ? VEG : kind, i);
            g.pop();
        }
        for (int i = 0; i < 3; i++) if (q.nextInt(3) > 0) ticket(g, q, -1.1 + i + r(q, 0, .3), .60, .52);
    }

    /** On its string, facing +z. */
    static void ticket(Geo g, Random q, double x, double y, double z) {
        g.push();
        g.at().move(x, y, z).z(r(q, -.12, .12)).scale(.62).move(0, -1, 0);
        g.skin(TICKET, 0xFFFFFF).bend(.10, 0).card(q.nextInt(4));
        g.pop();
        g.bend(0, 0);
    }

    /** Across the street and back since before anybody can remember. Not all of it was made for the same number of arms. */
    private static void washing(Geo g, Random q, double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z), sag = .55;
        int n = (int) Math.max(6, len);
        double[][] k = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            k[i] = new double[]{x * t, y * t - Math.sin(Math.PI * t) * sag, z * t, .035};
        }
        g.skin(CABLE, 0).tube(k, 4);
        int[] cols = {0xB4B098, 0x7E9A94, 0xA8905C, 0x8E9A78, 0xC4BEA0, 0x5E7A80};
        for (int i = 1; i < n; i++) {
            if (q.nextInt(5) == 0) continue;
            int c = shade(cols[q.nextInt(cols.length)], r(q, .85, 1.05)), what = q.nextInt(6);
            g.push();
            g.at().move(k[i][0], k[i][1], k[i][2]).y(Math.atan2(x, z) + Math.PI / 2 + r(q, -.08, .08));
            g.bend(.25, .02).glow(.10);
            if (what < 2) {
                // Arms, as many as were wanted.
                g.skin(CLOTH, c).px(-5, -15, -.5, 5, 0, .5).px(-10, -5, -.5, -5, -1, .5).px(5, -5, -.5, 10, -1, .5).px(-10, -10, -.5, -7, -5, .5).px(7, -10, -.5, 10, -5, .5);
                if (what == 1) g.px(5, -11, -.5, 9, -8, .5).px(7, -14, -.5, 9, -11, .5);
            } else if (what == 2) g.skin(CLOTH, c).px(-5, -5, -.5, 5, 0, .5).px(-5, -18, -.5, -1, -5, .5).px(1, -18 + q.nextInt(5), -.5, 5, -5, .5);
            else if (what == 3) {
                for (int s = 0; s < 2; s++) g.skin(CLOTH, c).px(-5 + s * 6, -10, -.5, -2 + s * 6, 0, .5).px(-5 + s * 6, -12, -.5, s * 6, -10, .5);
            } else if (what == 4) {
                g.at().x(Math.PI / 2 + .08);
                g.skin(FROND, green(q)).leaf(r(q, 1.1, 1.7), .8, OVAL, 5, .2, .1);
            } else g.skin(CLOTH, c).px(-7, -12, -.5, 7, 0, .5).skin(CLOTH, shade(c, 1.2)).px(-7, -10, -.7, 7, -8, .7);
            g.skin(WOOD, 0).px(-4, -1.5, -1, -3, 1.5, 1).px(3, -1.5, -1, 4, 1.5, 1);
            g.pop();
            g.bend(0, 0).glow(0);
        }
    }

    // ---- what notices you

    private static Entity me() {
        return Minecraft.getMinecraft().thePlayer;
    }

    /** An awning was only ever the lid of a shop. It opens as you come by, and shuts when it has lost interest. */
    private static final class Awning extends Actor {
        private final int w;
        private int blink;
        private float open = .4f, lastOpen = .4f;

        Awning(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            w = wide(p);
            blink = 40 + rand.nextInt(200);
        }

        @Override
        double radius() {
            return 6;
        }

        @Override
        double chest() {
            return -1;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastOpen = open;
            boolean seen = me() != null && near(me(), x, y - 2, z) < 7.5;
            if (--blink < 0) blink = 70 + rand.nextInt(180);
            float to = p.dead ? 0 : blink < 7 && !seen ? .05f : seen ? 1 : .42f;
            open += (to - open) * (seen ? .13f : .09f);
        }

        /** A block across, out from its hinge along +z: cloth, then something between, then leaf, with lashes on the end of it. */
        private static Maker strip(final int rgb, final int leaf) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(CLOTH, rgb).px(-8, -1, 0, 8, 0, 28).px(-6, -1, 28, 2, 0, 30);
                    g.skin(FROND, leaf).px(-8, -.6, 28, -6, .5, 32).px(-6, -.6, 30, 2, .5, 34).px(2, -.6, 28, 8, .5, 33).px(-4, -.6, 34, 4, .4, 38).px(-1.5, -.6, 38, 1.5, .4, 40).px(5, -.2, 20, 8, .6, 28);
                    g.skin(FLESH, 0).px(-6, -1.6, 2, 6, -1, 33);
                    g.skin(ROOT, 0).tube(new double[][]{{0, -.09, 0, .07}, {0, -.10, 1.2, .05}, {0, -.07, 2.3, .03}}, 4);
                    for (int i = 0; i < 3; i++) g.tube(new double[][]{{(i - 1) * .30, -.02, 2.0 + (i == 1 ? .3 : 0), .035}, {(i - 1) * .36, -.09, 2.4 + (i == 1 ? .25 : 0), .02}}, 4);
                }
            };
        }

        private static final Maker[][] STRIP = new Maker[CLOTHS.length][2];
        static {
            for (int i = 0; i < CLOTHS.length; i++) for (int k = 0; k < 2; k++) STRIP[i][k] = strip(CLOTHS[i][k], shade(GREENS[(i + k) % GREENS.length], .95));
        }
        private static final Maker ROLLER = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-8, -1.5, -1.5, 8, 1.5, 1.5);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float o = mix(lastOpen, open, t);
            for (int i = 0; i < w; i++) {
                double dx = i - (w - 1) / 2.;
                Place h = pen.copy(at).move(dx, 0, .16);
                pen.draw(piece("awning.roller", ROLLER), h);
                if (p.dead && (p.seed >> i & 3) == 0) continue;
                // The middle of it lifts first, as lids do.
                float lift = Math.max(0, Math.min(1, o * 1.25f - (float) Math.abs(dx) / w * .25f)), flap = (float) Math.sin(now * .06 + i * .9 + p.seed) * .03f + Living.INSTANCE.pulsed(along + i * .6f) * .14f;
                pen.draw(piece("awning" + p.kind + (i & 1), STRIP[p.kind][i & 1]), h.x(1.50 - 1.22 * lift - flap + (p.dead ? (p.seed >> i + 4 & 1) * .25 : 0)));
            }
        }
    }

    /** What the optician always wanted. It fills the window, and has never once looked at anybody's glasses. */
    private static final class Watcher extends Actor {
        private float wide = .6f, lastWide = .6f;

        Watcher(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 4;
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastWide = wide;
            boolean seen = me() != null && near(me(), x, y, z) < 26;
            if (seen) watch(me().posX, me().posY + 1.5, me().posZ, 0, .11f);
            else turn((float) Math.sin(age * .013) * .7f, 0, .04f);
            yaw = Math.max(-1.1f, Math.min(1.1f, yaw));
            pitch = Math.max(-.7f, Math.min(.7f, pitch));
            wide += ((seen && near(me(), x, y, z) < 7 ? 1 : .6f) - wide) * .1f;
        }

        private static final Maker WHITE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SKIN, 0xD0C4A4);
                for (int i = 0; i < 5; i++) {
                    double h = new double[]{26, 25, 22, 18, 13}[i], w = new double[]{39, 38, 35, 30, 23}[i];
                    g.px(-w, -h + 3, -20 + i * 5, w, h - 3, -15 + i * 5).px(-w + 6, -h, -20 + i * 5, w - 6, h, -15 + i * 5);
                }
                g.skin(FLESH, 0);
                for (int i = 0; i < 12; i++) {
                    double a = i * .5236 + r(q, -.15, .15), c = Math.cos(a), s = Math.sin(a);
                    g.tube(new double[][]{{c * 2.35, s * 1.5, -.55, .06}, {c * 2.05 + r(q, -.1, .1), s * 1.25, -.1, .05}, {c * 1.55, s * 1.0 + r(q, -.1, .1), .16, .035}, {c * 1.25, s * .8, .28, .02}}, 4);
                }
                g.px(-40, -27, -8, 40, -23, 2).px(-40, 22, -10, 40, 27, 0);
            }
        };
        private static final Maker IRIS_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(IRIS, 0xFFFFFF).glow(.55).sheet(-1.125, -1.125, 0, 2.25, 2.25, 0, 0, 32, 32);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("watcher", WHITE), at);
            float a = mix(lastYaw, yaw, t), b = mix(lastPitch, pitch, t), s = .82f + .18f * mix(lastWide, wide, t);
            // A pixel at a time.
            double x = Math.round(Math.sin(a) * 15) / 16., y = Math.round(Math.sin(b) * 7) / 16.;
            pen.glow(.85f + beat() * .5f);
            pen.draw(piece("watcher.iris", IRIS_), pen.copy(at).move(x, y, .36 - x * x * .10 - y * y * .15).y(x * .28).scale(s));
            pen.glow(1);
        }
    }

    /** Both hands point at you. It is always now. */
    private static final class Clock extends Actor {
        private float aim, lastAim, slow, lastSlow;

        Clock(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            lastAim = aim;
            lastSlow = slow;
            float want = age / 20 * .55f;
            if (me() != null && near(me(), x, y - 4, z) < 22) {
                double a = Math.toRadians(p.yaw), side = (me().posX - x) * Math.cos(a) + (me().posZ - z) * Math.sin(a), dz = -(me().posX - x) * Math.sin(a) + (me().posZ - z) * Math.cos(a);
                // Down is where people are, and further off is higher up the dial.
                want = (float) Math.atan2(side, me().posY + 1 - y - Math.max(0, dz) * .1);
                want = Math.round(want / .1309f) * .1309f;
            }
            aim += wrap(want - aim) * .35f;
            slow += wrap(aim - slow) * .04f;
        }

        private static float wrap(float d) {
            while (d > Math.PI) d -= Math.PI * 2;
            while (d < -Math.PI) d += Math.PI * 2;
            return d;
        }

        private static final Maker FACE = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(Math.PI / 2);
                g.skin(COPPER, 0).lathe(new double[][]{{1.75, 0}, {1.75, .30}, {1.62, .34}}, 16);
                g.skin(SKIN, 0xF0D8A0).glow(.42).lathe(new double[][]{{1.55, .1}, {1.55, .36}}, 16);
                g.glow(0);
                g.pop();
                for (int i = 0; i < 12; i++) {
                    g.push();
                    g.at().z(-i * Math.PI / 6);
                    if (i == 4) g.skin(LEAF, 0x7CA84C).px(-2, 17, 5, 2, 22, 7);
                    else g.skin(i % 3 == 0 ? RUST : DARK, 0).px(i % 3 == 0 ? -1.5 : -.7, i % 3 == 0 ? 17 : 19, 5, i % 3 == 0 ? 1.5 : .7, 23, 6.5);
                    g.pop();
                }
                for (int i = 0; i < 9; i++) {
                    double a = i * .7 + .3, d = r(q, 1.5, 1.7);
                    g.skin(ROOT, 0).tube(new double[][]{{Math.cos(a) * d, Math.sin(a) * d, .3, .12}, {Math.cos(a + .35) * 1.9, Math.sin(a + .35) * 1.9, .25, .15}, {Math.cos(a + .7) * 1.85, Math.sin(a + .7) * 1.85, .12, .10}, {Math.cos(a + .9) * 2.4, Math.sin(a + .9) * 2.4, -.1, .06}}, 4);
                }
            }
        };

        private static Maker hand(final double l, final double k) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.skin(ROOT, 0).tube(new double[][]{{0, -.25, 0, .10 * k}, {.03, l * .4, 0, .08 * k}, {-.03, l * .75, 0, .06 * k}, {0, l, 0, .04 * k}}, 4);
                    g.skin(TOOTH, 0).px(-1, l * 16, -1, 1, l * 16 + 3, 1);
                }
            };
        }

        private static final Maker LONG = hand(1.15, 1), SHORT = hand(.72, 1.35);
        private static final Maker BOSS = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                eyeball(g);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("clock", FACE), at);
            float a = lastAim + wrap(aim - lastAim) * t, b = lastSlow + wrap(slow - lastSlow) * t;
            pen.draw(piece("clock.short", SHORT), pen.copy(at).move(0, 0, .44).z(-b));
            pen.draw(piece("clock.long", LONG), pen.copy(at).move(0, 0, .54).z(-a + beat() * .15));
            pen.draw(piece("clock.boss", BOSS), pen.copy(at).move(0, 0, .42).scale(.6, .6 * (1 - beat() * .8), .6));
        }
    }
}
