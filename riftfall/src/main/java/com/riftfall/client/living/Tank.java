package com.riftfall.client.living;

import com.riftfall.core.Prop;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.Random;

import static com.riftfall.client.living.Flora.green;
import static com.riftfall.client.living.Flora.shade;
import static com.riftfall.client.living.Geo.*;

/** What stands in the rooms with water in them, and in the ones where the city meets you. */
final class Tank {
    /** The last row of the sheet. */
    static final int BELOW = 56, GLAZE = 57, SHADED = 58, BLUR = 59;

    private Tank() {}

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    /** x, y, z is where it goes in the space being built. False if it is not one of these. */
    static boolean grow(Geo g, Prop p, double x, double y, double z) {
        Random q = new Random(p.seed * 7919L);
        g.push();
        g.hang(0).bend(0, 0);
        g.at().move(x, y, z);
        double tx = p.tx - p.x, ty = p.ty - p.y, tz = p.tz - p.z;
        boolean mine = true;
        switch (p.sort) {
            case COLUMN: column(g, q, ty, p.dead); break;
            case MAIN: main(g, q, tx, ty, tz, p.size, p.dead); break;
            case BUNTING: bunting(g, q, tx, ty, tz, p.words); break;
            case POLE: pole(g, q, tx, ty, tz); break;
            case GLAZE: glaze(g, q, p); break;
            case FALL: break;
            default:
                g.at().y(Math.toRadians(-p.yaw));
                if (p.sort.wall) g.hang(.9);
                g.at().scale(p.size);
                switch (p.sort) {
                    case GRATE: grate(g, q, p.dead); break;
                    case LILY: lily(g, q); break;
                    case PLACARD: placard(g, q, p.words); break;
                    case POURER: pourer(g, q); break;
                    case POSY: posy(g, q, (int) (Math.abs(Math.sin(p.x * .47) + Math.cos(p.z * .53)) * 2.4)); break;
                    case ON_HOLD: onHold(g, q, p.dead); break;
                    case LIFT: lift(g, q, p.words); break;
                    case LUGGAGE: luggage(g, q); break;
                    case MAT: mat(g, q, p.words); break;
                    case DIRECTORY: directory(g, q, p.words); break;
                    default: mine = false;
                }
        }
        g.hang(0).bend(0, 0);
        g.pop();
        return mine;
    }

    // ---- the cistern

    /** Turned stone below, fired clay above, and where the two should meet, neither. */
    private static void column(Geo g, Random q, double h, boolean stump) {
        boolean wet = h > 6;
        g.skin(SLATE, 0).px(-14, 0, -14, 14, 5, 14);
        g.skin(CERAMIC, 0).lathe(new double[][]{{.80, 5 / 16.}, {.84, 8 / 16.}, {.72, 11 / 16.}, {.66, 12 / 16.}}, 8);
        double top = stump ? 2.6 : h, tide = wet ? 2.5 + r(q, -.25, .25) : 0;
        if (wet) {
            g.skin(SLATE, 0).lathe(new double[][]{{.62, .7}, {.60, tide}}, 8);
            // Each summer it stood a little lower.
            for (int i = 0; i < 4 && !stump; i++) g.skin(i % 2 == 0 ? MOSS : VERDIGRIS, 0).lathe(new double[][]{{.645 - i * .008, tide - .1 - i * .42}, {.645 - i * .008, tide + (i == 0 ? .16 : .02) - i * .42}}, 8);
        }
        if (stump) {
            g.skin(SLATE, 0).px(-8, 40, -6, 2, 46, 5).px(-3, 40, -9, 6, 43, 3);
            for (int i = 0; i < 4; i++) {
                g.push();
                g.at().move(r(q, -.4, .4), 2.6, r(q, -.4, .4));
                g.skin(GRASS, green(q)).bend(0, .3).tuft(q.nextInt(4));
                g.pop();
            }
            // The rest of it, on its side.
            double a = q.nextInt(4) * 1.5708 + .4;
            g.at().y(a).move(0, .52, 1.3).x(1.5);
            g.skin(CERAMIC, 0).lathe(new double[][]{{.60, 0}, {.58, 2.6}}, 8);
            g.skin(COPPER, 0).lathe(new double[][]{{.66, 2.2}, {.66, 2.45}}, 8);
            return;
        }
        g.skin(CERAMIC, 0).lathe(new double[][]{{.60, wet ? tide : .7}, {.56, top - 1.9}}, 8);
        g.skin(COPPER, 0).lathe(new double[][]{{.63, top - 2.35}, {.66, top - 2.25}, {.63, top - 2.05}}, 8);
        // It has come open at the top, and what was inside has carried on.
        int n = 9;
        for (int i = 0; i < n; i++) {
            double a = i * 6.283 / n, c = Math.cos(a), s = Math.sin(a), drop = r(q, .3, 2.4), w = r(q, .13, .20);
            g.skin(ROOT, 0).tube(curve(7, new double[]{c * .52, top - 1.9 - drop, s * .52, .05}, new double[]{c * .57, top - 1.8, s * .57, w * .8}, new double[]{Math.cos(a + .3) * .52, top - .9, Math.sin(a + .3) * .52, w}, new double[]{Math.cos(a + .6) * .66, top + .2, Math.sin(a + .6) * .66, w * 1.2}), 4);
        }
        g.skin(ROOT, 0).lathe(new double[][]{{.42, top - 2}, {.46, top}}, 8);
        for (int i = 0; i < 3; i++) if (i % 3 == 0) {
            double a = r(q, 0, 6.28);
            g.skin(SAP, 0).tube(new double[][]{{Math.cos(a) * .70, top - 1.8, Math.sin(a) * .70, .04}, {Math.cos(a + .2) * .74, top - .8, Math.sin(a + .2) * .74, .05}, {Math.cos(a + .5) * .78, top - .1, Math.sin(a + .5) * .78, .04}}, 4);
        }
    }

    /** As wide as a person is tall, in lengths, with a flange wherever two of them meet. */
    private static void main(Geo g, Random q, double x, double y, double z, double wide, boolean open) {
        double l = Math.sqrt(x * x + y * y + z * z);
        g.at().y(Math.atan2(x, z)).x(Math.acos(y / l));
        double each = wide > 1.4 ? 3.4 : 2.7;
        int n = (int) Math.max(1, Math.round(l / each));
        for (int i = 0; i < n; i++) {
            double a = l * i / n, b = l * (i + 1) / n;
            boolean split = i > 0 && q.nextInt(3) == 0;
            g.skin(q.nextInt(4) == 0 ? VERDIGRIS : RUST, 0).lathe(new double[][]{{wide * .92, a}, {wide * .92, b}}, 12);
            flange(g, wide, a + (i == 0 ? .16 : 0));
            if (!split) continue;
            // Burst once, and not so much mended as healed.
            for (int k = 0; k < 6; k++) {
                double t = k * 1.047 + r(q, 0, .4), c = Math.cos(t) * wide * .96, s = Math.sin(t) * wide * .96;
                g.skin(k % 3 == 1 ? FLESH : ROOT, 0).tube(new double[][]{{c, a + .4, s, .07}, {c * 1.05, (a + b) / 2, s * 1.05, .22}, {c, b - .4, s, .07}}, 4);
            }
        }
        flange(g, wide, l - .16);
        if (!open) return;
        // Something has made the end of it wider on the way out.
        for (int i = 0; i < 12; i++) {
            if (i == 4 || i == 9) continue;
            double a = i * .5236;
            g.push();
            g.at().y(a).move(0, 0, wide * .9).x(r(q, .25, .8));
            g.skin(RUST, 0).block(-.42, -r(q, .5, 1.2), -.05, .42, .1, .08);
            g.pop();
        }
    }

    private static void flange(Geo g, double wide, double y) {
        g.skin(COPPER, 0).lathe(new double[][]{{wide, y - .16}, {wide * 1.12, y - .12}, {wide * 1.12, y + .12}, {wide, y + .16}}, 12);
        for (int i = 0; i < 8; i++) {
            double a = i * .7854 + .39;
            g.push();
            g.at().move(Math.cos(a) * wide * 1.13, y, Math.sin(a) * wide * 1.13).y(-a);
            g.skin(SLATE, 0).px(-1, -3, -1.5, 1.5, 3, 1.5);
            g.pop();
        }
    }

    /** Over a drain, with a light on in it. In one of them somebody is looking up. */
    private static void grate(Geo g, Random q, boolean dead) {
        g.push();
        g.at().move(0, .02, 0).x(-Math.PI / 2);
        g.skin(dead ? DARK : BELOW, 0xFFFFFF);
        for (int i = 0; i < 4; i++) g.sheet(-1.25 + (i & 1) * 1.25, -1.25 + (i >> 1) * 1.25, 0, 1.25, 1.25, 4 + (i & 1) * 4, 4, 24 + (i & 1) * 4, 24);
        g.pop();
        if (!dead && q.nextInt(3) == 0) {
            g.push();
            g.at().move(0, .03, 0).x(-Math.PI / 2).z(q.nextInt(4) * 1.5708);
            g.skin(EYE, 0xFFFFFF).glow(.5).sheet(-.75, -.75, 0, 1.5, 1.5, 4, 4, 28, 28);
            g.pop();
        }
        g.skin(COPPER, 0).px(-24, 0, -24, 24, 1.6, -20).px(-24, 0, 20, 24, 1.6, 24).px(-24, 0, -20, -20, 1.6, 20).px(20, 0, -20, 24, 1.6, 20);
        int bent = q.nextInt(5);
        for (int i = 0; i < 5; i++) {
            g.push();
            if (i == bent) g.at().y(r(q, -.12, .12));
            g.skin(RUST, 0).px(-14.5 + i * 7, .4, -20, -12.5 + i * 7, 1.4, 20);
            g.pop();
        }
        for (int i = 0; i < 3; i++) {
            double a = r(q, 0, 6.28);
            g.skin(ROOT, 0).tube(new double[][]{{Math.cos(a) * 1.9, .06, Math.sin(a) * 1.9, .09}, {Math.cos(a + .3) * 1.2, .12, Math.sin(a + .3) * 1.2, .07}, {Math.cos(a + .9) * .7, .05, Math.sin(a + .9) * .7, .03}}, 4);
        }
    }

    /** Lies on the water, with a cut in it. Every so often one is a cup, and has kept a light. */
    private static void lily(Geo g, Random q) {
        double w = r(q, .35, .95);
        int c = shade(green(q), .9), k = (int) Math.round(w * 16);
        g.bend(.02, .02);
        for (int s = -1; s <= 1; s += 2) g.skin(FROND, c).px(s < 0 ? -k : 2, 0, -k * .6, s < 0 ? -2 : k, .7, k * .6).px(s < 0 ? -k * .65 : 2, 0, -k, s < 0 ? -2 : k * .65, .7, -k * .6).px(s < 0 ? -k * .65 : 2, 0, k * .6, s < 0 ? -2 : k * .65, .7, k);
        g.skin(FROND, c).px(-2, 0, -k, 2, .7, k * .1);
        g.skin(FLESH, 0).px(-k, .2, -k * .6, -k + 1, 1.7, k * .6).px(k - 1, .2, -k * .6, k, 1.7, k * .6);
        if (q.nextInt(4) > 0) return;
        g.push();
        g.at().move(0, .04, -w * .3);
        for (int i = 0; i < 7; i++) {
            g.push();
            g.at().y(i * .8976).x(-(i % 2 == 0 ? .6 : 1.0));
            g.skin(PETAL, 0xD8DCC4).leaf(.42, .22, OVAL, 2, -.3, .3);
            g.pop();
        }
        g.skin(BELOW, 0).glow(.9).px(-1.5, 1, -1.5, 1.5, 5, 1.5);
        g.pop();
    }

    // ---- notices

    /** Enamel in a copper edge, with whatever the city has to say on it. Faces +z, about its middle. */
    private static void placard(Geo g, Random q, String words) {
        String[] s = words.split("\\|");
        int w = 0, h = s.length * 10 + 5;
        for (String l : s) w = Math.max(w, Lettering.wide(l));
        double a = w / 2. + 5, b = h / 2.;
        g.skin(SLATE, 0).px(-a, -b, 0, a, b, 1);
        g.skin(COPPER, 0).px(-a - 1, b, 0, a + 1, b + 1.5, 2).px(-a - 1, -b - 1.5, 0, a + 1, -b, 2).px(-a - 1.5, -b, 0, -a, b, 2).px(a, -b, 0, a + 1.5, b, 2);
        g.skin(SKIN, 0xF0E8CC).glow(.22);
        for (int i = 0; i < s.length; i++) Lettering.line(g, s[i], 0, (b - 11 - i * 10) / 16, 1.3 / 16, 1 / 16.);
        // What the screws went into has come through round the edge.
        double c = q.nextBoolean() ? 1 : -1;
        g.skin(ROOT, 0).tube(new double[][]{{c * (a + 6) / 16, -(b + 5) / 16, .02, .06}, {c * (a + 1) / 16, -(b - 2) / 16, .13, .11}, {c * (a + 1.5) / 16, (b - 4) / 16, .12, .09}, {c * (a - 5) / 16, (b + 2) / 16, .12, .06}, {c * (a - 11) / 16, (b + 1) / 16, .08, .03}}, 4);
        for (int i = 0; i < 4; i++) {
            g.push();
            g.at().move(c * (a + 1 - i * 2.6) / 16, (b + (i == 0 ? -4 : 1.5)) / 16, .15).z(-c * (.5 + i * .4)).x(-1.1);
            g.skin(LEAF, green(q)).bend(0, .1).leaf(r(q, .3, .5), .22, OVAL, 2, .6, .1);
            g.pop();
        }
        g.bend(0, 0);
    }

    // ---- where you come in

    /** Faces +z, with its door open as far as it will go. Pixels from the middle of its floor. */
    private static void lift(Geo g, Random q, String words) {
        g.skin(COPPER, 0).px(-24, 0, -20, 24, 1, 16);
        g.skin(CERAMIC, 0).px(-22, 1, -16, 22, 1.6, 13);
        g.skin(WOOD, 0).px(-24, 1, -20, 24, 52, -18).px(-24, 1, -18, -22, 52, 12).px(22, 1, -18, 24, 52, 12).px(-24, 50, -20, 24, 52, 14);
        g.skin(COPPER, 0).px(-22, 16, -18, 22, 17.5, -16.5).px(-22, 17, -18, -20.5, 18.5, 12).px(20.5, 17, -18, 22, 18.5, 12).px(-22, 46, -18, 22, 48, -17);
        // Panels in the back wall, and a glass to look at yourself in that somebody has got to first.
        g.skin(PANE_DARK, 0xFFFFFF).sheet(-9 / 16., 19 / 16., -17.6 / 16, 18 / 16., 26 / 16., 0, 0, 18, 26);
        g.skin(COPPER, 0).px(-10.5, 18, -18, -9, 46, -17).px(9, 18, -18, 10.5, 46, -17).px(-10.5, 45, -18, 10.5, 46.5, -17);
        for (int s = -1; s <= 1; s += 2) g.skin(RUST, 0).px(s * 16 - 4, 20, -18, s * 16 + 4, 43, -17.4).px(s * 16 - 4, 3, -18, s * 16 + 4, 14, -17.4);
        g.skin(GLOW, 0).glow(1).px(-7, 48.5, -9, 7, 50, 5);
        g.skin(COPPER, 0).px(-8, 48, -10, 8, 49.5, -9).px(-8, 48, 5, 8, 49.5, 6).px(-8, 48, -9, -7, 49.5, 5).px(7, 48, -9, 8, 49.5, 5);
        // The two buttons. One has been picked.
        g.skin(CERAMIC, 0).px(20.6, 19, -2, 22, 31, 4);
        g.skin(GLOW, 0).glow(.9).px(19.8, 21, 0, 20.8, 23, 2);
        g.skin(DARK, 0).px(20.2, 26, 0, 20.8, 28, 2);
        // Round the door.
        g.skin(CERAMIC, 0).px(-30, 0, 12, -24, 56, 18).px(24, 0, 12, 30, 56, 18).px(-30, 52, 12, 30, 72, 17);
        g.skin(COPPER, 0).px(-24, 0, 13, -22, 52, 17).px(22, 0, 13, 24, 52, 17).px(-22, 50, 13, 22, 52, 17).px(-32, 72, 11, 32, 74, 20).px(-31, 0, 11, -23, 4, 19).px(23, 0, 11, 31, 4, 19);
        g.skin(SLATE, 0).px(-27, 54, 17, 27, 70, 17.8);
        String[] l = words.split("\\|");
        g.skin(SKIN, 0xF0E8CC).glow(.5);
        for (int i = 0; i < l.length; i++) Lettering.line(g, l[i], 0, (62.7 - i * 7.4) / 16, 18.1 / 16, .8 / 16);
        // The gate. It is folded back on one side and has been gone through on the other.
        for (int i = 0; i < 9; i++) {
            double x = i < 6 ? -21 + i * 1.7 : 13 + (i - 6) * 3.6, lean = i < 6 ? 0 : r(q, -.10, .16);
            g.push();
            g.at().move(x / 16, 2 / 16., 14.5 / 16).z(lean).x(i < 6 ? 0 : r(q, -.12, .2));
            g.skin(COPPER, 0).px(-.6, 0, -.6, .6, i == 7 ? 27 : 47, .6);
            if (i > 5) g.skin(RUST, 0).px(-2, 12, -.4, 2.5, 13, .4).px(-2, 24, -.4, 2.5, 25, .4);
            g.pop();
        }
        for (int i = 0; i < 5; i++) {
            double x = r(q, -1.2, 1.2);
            g.push();
            g.at().move(x, .1, r(q, -.9, .5)).y(q.nextDouble() * 3);
            g.skin(GRASS, green(q)).bend(0, .3).tuft(q.nextInt(4));
            g.pop();
        }
        for (int s = -1; s <= 1; s += 2) {
            g.push();
            g.at().move(s * 1.05, .1, -.75).scale(.7);
            Flora.fern(g, q);
            g.pop();
        }
        g.bend(0, 0);
        for (int i = 0; i < 6; i++) {
            double x = -1.8 + i * .72;
            g.push();
            g.at().move(x, 4.55, 1.15).x(1.9 + r(q, -.3, .4)).z(r(q, -.4, .4));
            g.skin(LEAF, green(q)).bend(.02, .15).leaf(r(q, .5, 1.0), .45, HEART, 3, .7, .15);
            g.pop();
        }
        g.bend(0, 0);
    }

    private static final int[] CASES = {0x9C5E3C, 0x5C7468, 0xB09050, 0x6C5A70};

    /** It was only put down for a minute. It has grown legs, and has not used them yet. */
    private static void luggage(Geo g, Random q) {
        double y = .30;
        int n = 2 + q.nextInt(2);
        for (int i = 0; i < 6; i++) {
            double a = i * 1.047 + r(q, -.2, .2), c = Math.cos(a), s = Math.sin(a);
            g.skin(ROOT, 0).tube(new double[][]{{c * .3, .42, s * .22, .10}, {c * .62, .36, s * .5, .09}, {c * .72, .05, s * .6, .07}, {c * .95, -.02, s * .8, .04}}, 4);
        }
        for (int i = 0; i < n; i++) {
            double w = (15 - i * 2 - q.nextInt(2)) / 16., h = (7 - i) / 16. + .06, d = (10 - i) / 16.;
            g.push();
            g.at().move(r(q, -.08, .08), y, r(q, -.06, .06)).y(r(q, -.25, .25));
            g.skin(CLOTH, CASES[q.nextInt(4)]).block(-w * .75, 0, -d * .75, w * .75, h, d * .75);
            g.skin(COPPER, 0);
            for (int s = -1; s <= 1; s += 2) g.block(s * w * .45 - .05, -.01, -d * .78, s * w * .45 + .05, h + .02, d * .78);
            g.skin(WOOD, 0).block(-.14, h * .5, d * .75, .14, h * .5 + .09, d * .75 + .10);
            if (i == n - 1) {
                // The lid of the top one is up, and what was packed has done well.
                g.push();
                g.at().move(0, h, -d * .75).x(-1.1);
                g.skin(CLOTH, CASES[q.nextInt(4)]).block(-w * .75, 0, 0, w * .75, .10, d * 1.5);
                g.pop();
                for (int k = 0; k < 6; k++) {
                    g.push();
                    g.at().move(r(q, -.4, .4), h - .02, r(q, -.25, .25)).y(q.nextDouble() * 6).x(-r(q, .4, 1.1));
                    g.skin(LEAF, green(q)).bend(0, .2).leaf(r(q, .5, .9), .3, OVAL, 3, 1.1, .2);
                    g.pop();
                }
                g.bend(0, 0);
            }
            g.pop();
            y += h;
        }
    }

    /** Clipped, and quite soft. The letters are left longer. */
    private static void mat(Geo g, Random q, String words) {
        if (words.length() == 1) {
            finger(g, words);
            return;
        }
        double w = Lettering.wide(words) * 1.4 / 2 + 6;
        g.skin(WOOD, 0).px(-w - 1.5, 0, -11.5, w + 1.5, .8, 11.5);
        g.skin(MOSS, 0).px(-w, 0, -10, w, 1.5, 10);
        // It is not cut as often as it was.
        for (int i = 0; i < 40; i++) {
            double x = r(q, -w, w), z = i % 3 == 0 ? r(q, 9.5, 11) : -r(q, 9, 11);
            g.skin(MOSS, 0).px(x - .5, 1, z - .5, x + .5, r(q, 2, 4.5), z + .5);
        }
        g.bend(0, 0);
        g.at().move(0, 1.7 / 16, 0).x(-Math.PI / 2);
        g.skin(SKIN, 0xF0E4B8).glow(.22);
        Lettering.line(g, words, 0, -4.9 / 16, 0, 1.4 / 16);
    }

    /** A hole for a finger, if anybody has one that size. */
    private static void finger(Geo g, String n) {
        g.skin(COPPER, 0).lathe(new double[][]{{.90, 0}, {.88, .15}, {.72, .15}, {.70, .08}}, 10);
        g.skin(DARK, 0).lathe(new double[][]{{.72, .10}, {.01, .10}}, 10);
        g.at().move(0, .19, 0).x(-Math.PI / 2);
        g.skin(SKIN, 0xFFD080).glow(.85);
        Lettering.line(g, n, 0, -.38, 0, 1.75 / 16);
    }

    private static final int[] FLAGS = {0xC8C4A8, 0xA88C54, 0x7E9C8C, 0xC8C4A8, 0xB87858};

    /** Leaves on a string, cut into flags. With something written on it, a sheet instead. */
    private static void bunting(Geo g, Random q, double x, double y, double z, String words) {
        double l = Math.sqrt(x * x + z * z), sag = words == null ? l * .10 : .45;
        g.at().y(Math.atan2(x, z) - Math.PI / 2);
        int n = (int) Math.round(l / (words == null ? .62 : .5));
        double[][] rope = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            rope[i] = new double[]{l * t, y * t - Math.sin(t * Math.PI) * sag, 0, .035};
        }
        g.skin(STEM, 0x7C9C54).bend(.03, .03).tube(rope, 4);
        for (int i = 0; i < n; i++) {
            double[] a = rope[i], b = rope[i + 1];
            double lean = Math.atan2(b[1] - a[1], b[0] - a[0]);
            g.push();
            g.at().move((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, 0).z(lean);
            if (words == null) {
                if (q.nextInt(8) > 0) {
                    g.at().x(Math.PI / 2 + r(q, -.2, .2));
                    g.skin(LEAF, shade(FLAGS[q.nextInt(5)], r(q, .8, 1.1))).bend(.03, .14).leaf(r(q, .5, .62), .42, HEART, 3, r(q, -.3, .3), 0);
                }
            } else if (i > 0 && i < n - 1) {
                g.skin(CLOTH, i % 5 == 2 ? 0xB4AE92 : 0xC4BEA0).bend(0, 0).px(-4.2, -15, -.5, 4.2, .5, .5);
                int torn = q.nextInt(4);
                for (int k = 0; k < 4; k++) if (k != torn) g.px(-4 + k * 2, -15 - q.nextInt(4), -.5, -2 + k * 2, -15, .5);
            }
            g.pop();
        }
        g.bend(0, 0);
        if (words == null) return;
        double pixel = Math.min(1.5 / 16, (l - 3.2) / Lettering.wide(words)), at = l / 2 - Lettering.wide(words) * pixel / 2;
        g.skin(SKIN, 0x6E2C26);
        for (int i = 0; i < words.length(); i++) {
            String c = words.substring(i, i + 1);
            double w = Lettering.wide(c + "I") * pixel - 4 * pixel + pixel, mid = at + Lettering.wide(c) * pixel / 2, t = mid / l;
            // Both sides of it, since nobody said which.
            g.push();
            g.at().move(mid, y * t - Math.sin(t * Math.PI) * sag - 13 / 16., .045).z(-Math.cos(t * Math.PI) * sag * Math.PI / l);
            Lettering.line(g, c, 0, 0, 0, pixel);
            g.pop();
            at += (Lettering.wide(c + c) + 1) * pixel / 2;
        }
        for (int i = 0; i < 9; i++) {
            double t = i < 5 ? r(q, 0, .16) : r(q, .84, 1);
            g.push();
            g.at().move(l * t, y * t - Math.sin(t * Math.PI) * sag, .05).x(1.2 + r(q, -.4, .4)).z(r(q, -.8, .8));
            g.skin(LEAF, green(q)).bend(.02, .15).leaf(r(q, .5, .9), .4, OVAL, 3, .5, .15);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Every floor there is, on the wall by the door. A flower has come up where you are. */
    private static void directory(Geo g, Random q, String words) {
        String[] s = words.split("\\|");
        double pitch = 7, b = s.length * pitch / 2 + 9, a = 32;
        g.skin(CERAMIC, 0).px(-a - 3, -b - 3, 0, a + 3, b + 3, 1.5);
        g.skin(SLATE, 0).px(-a, -b, 1.5, a, b, 2.2);
        g.skin(COPPER, 0).px(-a - 4, b + 3, 0, a + 4, b + 5, 4).px(-a - 4, -b - 5, 0, a + 4, -b - 3, 3).px(-a, b - 9.5, 2, a, b - 8.5, 3);
        g.skin(SKIN, 0xF0E8CC).glow(.3);
        Lettering.line(g, "GOING DOWN", 0, (b - 7.6) / 16, 2.6 / 16, .9 / 16);
        for (int i = 0; i < s.length; i++) {
            double y = (b - 16 - i * pitch) / 16, w = Lettering.wide(s[i]) * .75;
            // It fades the further down it goes, and nobody has been to paint it.
            g.skin(SKIN, i == 8 ? 0xC08868 : shade(0xF0E8CC, 1 - i * .055)).glow(.3 - i * .025);
            Lettering.line(g, s[i], (-a + 9 + w / 2) / 16, y, 2.6 / 16, .75 / 16);
            if (i > 0) g.skin(ROOT, 0).px(-a + 3, y * 16 - 1, 2.2, -a + 5, y * 16 + 6.5, 3.4);
        }
        g.push();
        g.at().move((-a + 4) / 16, (b - 13.5) / 16, 3 / 16.);
        for (int i = 0; i < 6; i++) {
            g.push();
            g.at().z(i * 1.047).move(0, .05, 0).x(-1.2);
            g.skin(PETAL, 0xE8B048).glow(.3).leaf(.26, .16, OVAL, 2, .4, .1);
            g.pop();
        }
        g.skin(GLOW, 0).glow(1).px(-1, -1, 0, 1, 1, 1.5);
        g.pop();
        g.skin(ROOT, 0).tube(new double[][]{{-(a + 9) / 16, -(b + 14) / 16, .05, .12}, {-(a + 4) / 16, -(b - 4) / 16, .16, .15}, {-(a + 5) / 16, 0, .14, .13}, {-(a + 1) / 16, (b - 6) / 16, .2, .10}, {-(a - 3) / 16, (b - 12) / 16, .22, .05}}, 4);
        g.tube(new double[][]{{(a + 8) / 16, -(b + 14) / 16, .05, .14}, {(a + 3) / 16, -(b + 2) / 16, .16, .16}, {(a - 8) / 16, -(b + 3) / 16, .2, .11}, {(a - 22) / 16, -(b + 4) / 16, .1, .04}}, 4);
    }

    // ---- the glasshouse

    /** A sheet of glass between four corners, in panes. The bars are what the glass has to put up with. */
    private static void glaze(Geo g, Random q, Prop p) {
        double[][] c = new double[4][];
        for (int i = 0; i < 4; i++) c[i] = new double[]{p.path[i][0] - p.x, p.path[i][1] - p.y, p.path[i][2] - p.z};
        double wide = Math.max(gap(c[0], c[1]), gap(c[2], c[3])), high = gap(c[0], c[3]);
        int nu = (int) Math.max(1, Math.round(wide / 1.55)), nv = (int) Math.max(1, Math.round(high / 1.5));
        double[][][] at = new double[nu + 1][nv + 1][];
        for (int i = 0; i <= nu; i++) for (int j = 0; j <= nv; j++) {
            double a = (double) i / nu, b = (double) j / nv;
            at[i][j] = new double[3];
            for (int k = 0; k < 3; k++) at[i][j][k] = (c[0][k] * (1 - a) + c[1][k] * a) * (1 - b) + (c[3][k] * (1 - a) + c[2][k] * a) * b;
        }
        double nx = -p.x, ny = -4, nz = -p.z, l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
            if (q.nextInt(34) == 0) continue;
            g.skin(q.nextInt(p.dead && j == 0 ? 2 : 4) == 0 ? SHADED : GLAZE, shade(0xFFFFFF, r(q, .84, 1)));
            double u = q.nextInt(8) / 32., v = q.nextInt(8) / 32.;
            int f = g.point(at[i][j][0], at[i][j][1], at[i][j][2], nx / l, ny / l, nz / l, u, v + .75, 0);
            g.point(at[i + 1][j][0], at[i + 1][j][1], at[i + 1][j][2], nx / l, ny / l, nz / l, u + .75, v + .75, 0);
            g.point(at[i + 1][j + 1][0], at[i + 1][j + 1][1], at[i + 1][j + 1][2], nx / l, ny / l, nz / l, u + .75, v, 0);
            g.point(at[i][j + 1][0], at[i][j + 1][1], at[i][j + 1][2], nx / l, ny / l, nz / l, u, v, 0);
            g.quad(f, f + 1, f + 2, f + 3);
        }
        g.skin(SKIN, 0xB4BCA4);
        for (int i = 0; i <= nu; i++) if (i > 0 && i < nu) g.tube(new double[][]{on(at[i][0], .05), on(at[i][nv], .05)}, 4);
        for (int j = 0; j <= nv; j++) g.skin(j == 0 ? VERDIGRIS : SKIN, j == 0 ? 0xFFFFFF : 0xB4BCA4).tube(new double[][]{on(at[0][j], j == 0 ? .10 : .05), on(at[nu][j], j == 0 ? .10 : .05)}, 4);
        // It has started on the putty.
        for (int k = 0; k < 5; k++) {
            double[] e = at[q.nextInt(nu + 1)][q.nextInt(nv + 1)];
            g.push();
            g.at().move(e[0] * .99, e[1], e[2] * .99).y(Math.atan2(nx, nz) + r(q, -1.2, 1.2)).x(r(q, .2, 1.2));
            g.skin(LEAF, green(q)).bend(.02, .12).leaf(r(q, .35, .7), .3, q.nextInt(2) == 0 ? OVAL : HEART, 2, .5, .1);
            g.pop();
        }
        g.bend(0, 0);
    }

    private static double[] on(double[] a, double thick) {
        return new double[]{a[0], a[1], a[2], thick};
    }

    private static double gap(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    /** Up out of the pool behind, over, and down from cup to cup. z is the way that it leans. */
    private static void pourer(Geo g, Random q) {
        double[][] stem = curve(26, new double[]{0, -1.1, -3.3, .34}, new double[]{.2, 1.2, -2.9, .25}, new double[]{.1, 3.6, -2.5, .20}, new double[]{0, 5.6, -2.2, .17}, new double[]{0, 6.7, -1.1, .14}, new double[]{0, 6.5, .2, .11}, new double[]{0, 5.6, .9, .09}, new double[]{.1, 4.9, 1.1, .06});
        g.skin(STEM, 0xC4DC98).tube(stem, 6);
        for (int k = 0; k < 3; k++) {
            double a = k * 2.1;
            g.skin(k == 1 ? ROOT : STEM, k == 1 ? 0 : 0xA8C484).tube(curve(18, new double[]{Math.cos(a) * .9, -1.1, -3.3 + Math.sin(a) * .8, .13}, new double[]{Math.cos(a + 1) * .3 + .2, .8, -2.95 + Math.sin(a + 1) * .3, .10}, new double[]{Math.cos(a + 2.4) * .24 + .1, 3, -2.6 + Math.sin(a + 2.4) * .24, .09}, new double[]{Math.cos(a + 4) * .2, 5.2, -2.25, .06}), 4);
        }
        g.skin(STEM, 0xC4DC98).tube(curve(8, new double[]{0, 6.6, -1.3, .08}, new double[]{0, 6.1, -1.7, .06}, new double[]{0, 4.4, -1.75, .06}, new double[]{0, 4.0, -1.2, .09}), 4);
        g.tube(curve(9, new double[]{.1, 3.5, -2.5, .12}, new double[]{.1, 3.4, -1.6, .10}, new double[]{0, 2.6, -.9, .09}, new double[]{0, 2.75, -.1, .12}), 4);
        g.tube(curve(9, new double[]{.1, 5.2, 1.05, .07}, new double[]{.1, 3.6, 1.65, .06}, new double[]{0, 1.9, 1.35, .06}, new double[]{0, 1.6, .62, .09}), 4);
        pitcher(g, q, -1.15, 5.15, .40, 1.15, 1, 0xE8C8C0);
        pitcher(g, q, -.08, 3.95, .70, 1.2, 1, 0xF0E4C4);
        pitcher(g, q, .52, 2.72, .52, 1.1, -1, 0xE0D8B8);
        for (int i = 0; i < 9; i++) {
            double[] at = stem[5 + i * 2];
            g.push();
            g.at().move(at[0], at[1], at[2]).y(i * 2.4).x(-r(q, .1, .7));
            g.skin(FROND, green(q)).bend(.02, .12).leaf(r(q, 1.0, 1.7), r(q, .5, .8), i % 3 == 0 ? HEART : OVAL, 4, .8, .2);
            g.pop();
        }
        for (int i = 0; i < 4; i++) {
            double[] at = stem[12 + i * 3];
            g.push();
            g.at().move(at[0], at[1] + .1, at[2]).y(i * 1.9);
            blossom(g, q, i % 2 == 0 ? 0xF0E8D4 : 0xE8B8B0, .42);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** A leaf that has made itself into a jug. y is its rim, and to is the side with the lip. */
    private static void pitcher(Geo g, Random q, double z, double y, double wide, double deep, int to, int tint) {
        g.push();
        g.at().move(0, y, z);
        g.skin(SKIN, 0xB4CC88).lathe(new double[][]{{.10, -deep}, {wide * .62, -deep * .86}, {wide * .84, -deep * .5}}, 10);
        g.skin(SKIN, tint).lathe(new double[][]{{wide * .84, -deep * .5}, {wide * .72, -deep * .2}, {wide, 0}}, 10);
        g.skin(BELOW, 0xFFFFFF).push();
        g.at().move(0, -.16, 0).x(-Math.PI / 2);
        g.sheet(-wide * .72, -wide * .72, 0, wide * 1.44, wide * 1.44, 2, 2, 2 + wide * 23, 2 + wide * 23);
        g.pop();
        // The rim is rolled over, and lower where it pours.
        double[][] rim = new double[13][];
        for (int i = 0; i <= 12; i++) {
            double a = i * .5236, s = Math.sin(a) * to, out = s > .8 ? 1.16 : 1.02;
            rim[i] = new double[]{Math.cos(a) * wide * 1.02, s > .8 ? -.10 : .03, Math.sin(a) * wide * out, .085};
        }
        g.skin(PETAL, 0xD8847C).tube(rim, 4);
        g.push();
        g.at().move(0, .02, -to * wide).y(to > 0 ? 0 : Math.PI).x(-1.0);
        g.skin(PETAL, tint).leaf(wide * 2.0, wide * 1.7, HEART, 4, .7, .25);
        g.pop();
        for (int i = 0; i < 5; i++) {
            double a = i * 1.2566 + .4;
            g.skin(FLESH, 0xC09088).tube(new double[][]{{Math.cos(a) * wide * .64, -deep * .84, Math.sin(a) * wide * .64, .03}, {Math.cos(a) * wide * .87, -deep * .5, Math.sin(a) * wide * .87, .035}, {Math.cos(a) * wide * .76, -deep * .2, Math.sin(a) * wide * .76, .02}}, 4);
        }
        g.pop();
    }

    private static void blossom(Geo g, Random q, int tint, double size) {
        int n = 5 + q.nextInt(3);
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().y(i * 6.283 / n).x(-.45);
            g.skin(PETAL, shade(tint, r(q, .95, 1.1))).glow(.22).leaf(size, size * .62, OVAL, 2, .5, .2);
            g.pop();
        }
        g.skin(PETAL, 0xE8C050).glow(.25).ball(size * .20, size * .22, size * .20, 6);
        g.glow(0);
    }

    private static final int[] BLOOMS = {0xF2EEDC, 0xE8B4B0, 0xEAD07C, 0xC4B4DC, 0xF2EEDC};

    /** A handful of the same flower. */
    private static void posy(Geo g, Random q, int kind) {
        g.bend(.02, .22);
        int n = 4 + q.nextInt(3);
        for (int i = 0; i < n; i++) {
            double a = i * 2.4 + r(q, 0, .5), d = i == 0 ? 0 : r(q, .18, .42), h = r(q, .45, 1.0), x = Math.cos(a) * d, z = Math.sin(a) * d;
            g.skin(STEM, 0x7E9C5C).tube(new double[][]{{x * .4, 0, z * .4, .035}, {x * .8, h * .6, z * .8, .03}, {x, h, z, .025}}, 3);
            g.push();
            g.at().move(x, h, z).y(q.nextDouble() * 6).x(r(q, -.5, .5));
            blossom(g, q, BLOOMS[kind % 5], r(q, .22, .34));
            g.pop();
            g.push();
            g.at().move(x * .5, .02, z * .5).y(-a + 1.57).x(-.7);
            g.skin(LEAF, green(q)).leaf(r(q, .4, .6), .16, LANCE, 2, .8, .1);
            g.pop();
        }
        g.bend(0, 0);
    }

    // ---- asking for help

    /** It was a tree, and then it was a pole for a while. */
    private static void pole(Geo g, Random q, double x, double y, double z) {
        double yaw = Math.atan2(x, z);
        g.skin(ROOT, 0).tube(curve(14, new double[]{0, -.1, 0, .62}, new double[]{x * .02, .9, z * .02, .44}, new double[]{x * .2, y * .4, z * .2, .36}, new double[]{x * .6, y * .75, z * .6, .29}, new double[]{x, y, z, .16}), 8);
        g.at().y(yaw);
        double lean = Math.sqrt(x * x + z * z);
        for (int i = 0; i < 4; i++) g.skin(COPPER, 0).push().lathe(new double[][]{{.47 - i * .02, 1.2 + i * .9}, {.47 - i * .02, 1.32 + i * .9}}, 8).pop();
        // Two arms, with everything that was ever said still going along them.
        for (int i = 0; i < 2; i++) {
            double h = y * .80 + i * 1.15, o = lean * (h / y) * (h / y), w = 1.7 - i * .45;
            g.push();
            g.at().move(0, h, o).z(i == 0 ? .07 : -.10);
            g.skin(RUST, 0).block(-w, -.09, -.09, w, .09, .09);
            for (int k = 0; k < 4; k++) {
                double e = (k - 1.5) * w * .6;
                g.push();
                g.at().move(e, .09, 0);
                g.skin(CERAMIC, 0).lathe(new double[][]{{.05, 0}, {.13, .06}, {.09, .15}, {.13, .22}, {.05, .33}}, 6);
                g.pop();
            }
            g.pop();
        }
        // What it is for, down the front of it, for anybody who cannot see the point of it.
        g.push();
        g.at().move(0, 2.35, .98).x(.10);
        g.skin(SLATE, 0).px(-7, -21, -4, 7, 23, 0);
        g.skin(COPPER, 0).px(-8, 23, -4, 8, 24.5, 1).px(-8, -22.5, -4, 8, -21, 1).px(-8, -21, -4, -7, 23, 1).px(7, -21, -4, 8, 23, 1);
        g.skin(SKIN, 0xFFC860).glow(1);
        for (int i = 0; i < 4; i++) Lettering.line(g, "HELP".substring(i, i + 1), 0, (13 - i * 10.5) / 16, .3 / 16, 1.25 / 16);
        g.glow(0);
        g.pop();
        for (int i = 0; i < 26; i++) {
            double h = i < 18 ? y * r(q, .72, 1.02) : r(q, 3.6, y * .7), o = lean * (h / y) * (h / y), a = i * 2.4;
            g.push();
            g.at().move(Math.sin(a) * .25, h, o + Math.cos(a) * .25).y(a).x(-r(q, -.2, .8));
            g.skin(LEAF, green(q)).bend(.03, .14).leaf(r(q, .8, 1.7), r(q, .4, .7), i % 4 == 0 ? HEART : OVAL, 3, .8, .15);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Has been told that it will not be long. */
    private static void onHold(Geo g, Random q, boolean gone) {
        // A stool that came up under them.
        g.skin(ROOT, 0).lathe(new double[][]{{.42, 0}, {.22, .16}, {.18, .40}, {.34, .50}}, 8);
        g.skin(CLOTH, 0x9C5E3C).lathe(new double[][]{{.44, .48}, {.48, .54}, {.44, .60}, {.02, .62}}, 8);
        for (int i = 0; i < 5; i++) {
            double a = i * 1.257;
            g.skin(ROOT, 0).tube(new double[][]{{Math.cos(a) * .3, .12, Math.sin(a) * .3, .09}, {Math.cos(a) * .62, .03, Math.sin(a) * .62, .07}, {Math.cos(a) * .95, -.02, Math.sin(a) * .95, .03}}, 4);
        }
        if (gone) {
            receiver(g.push(), 0, .70, 0, 1.4, .3, false);
            g.pop();
            return;
        }
        g.push();
        g.at().move(0, .60, 0);
        int coat = CASES[q.nextInt(4)];
        g.skin(CLOTH, coat).px(-6, 0, -4, 6, 14, 4).px(-7.5, 8, -3.5, 7.5, 14, 3.5);
        g.skin(MOSS, 0).px(-7.8, 11, -4.2, 2, 14.4, 4.2).px(-6.3, 0, -4.3, 6.3, 3, 4.3).px(1, 5, 3, 5, 9, 4.3);
        g.skin(CERAMIC, 0).px(-1.5, 9, 3.6, 1.5, 14, 4.2);
        for (int s = -1; s <= 1; s += 2) g.skin(MOSS, 0).px(s * 3.2 - 2.5, 0, 3, s * 3.2 + 2.5, 5, 12).px(s * 3.2 - 2.3, -9, 8, s * 3.2 + 2.3, 1, 12.5).skin(ROOT, 0).px(s * 3.2 - 2.4, -10, 8, s * 3.2 + 2.4, -7.5, 15);
        // Asleep on the one hand; the other has the telephone.
        g.skin(CLOTH, coat).px(-10.5, 5, -2.5, -6.5, 14, 2.5);
        g.push();
        g.at().move(-8.5 / 16, 6 / 16., 0).x(-1.25);
        g.skin(CLOTH, coat).px(-2, -8, -2, 2, 1, 2).skin(ROOT, 0).px(-1.2, -11, -1.2, 1.2, -8, 1.2);
        g.pop();
        g.push();
        g.at().move(8.5 / 16, 12 / 16., 0).x(-2.5).z(-.25);
        g.skin(CLOTH, coat).px(-2, -9, -2, 2, 2, 2).skin(ROOT, 0).px(-1.2, -11, -1.2, 1.2, -8, 1.2);
        g.pop();
        g.push();
        g.at().move(0, 15 / 16., .02).z(-.22).x(.20);
        g.skin(ROOT, 0).px(-1.5, -2, -1.5, 1.5, 1, 1.5);
        g.skin(MOSS, 0).px(-4, 0, -4.5, 4, 9, 4.5).px(-5, 1, -3.5, 5, 8, 3.5);
        g.skin(DARK, 0).px(-3, 4, 4.5, -1, 4.8, 4.8).px(1, 4, 4.5, 3, 4.8, 4.8);
        g.skin(FUR, 0).px(-6.5, 7.4, -6.5, 6.5, 8.4, 6.5).px(-4, 8, -4, 4, 12, 4);
        g.skin(STEM, 0x8CB058).px(-4.3, 8.4, -4.3, 4.3, 9.6, 4.3);
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move(r(q, -.2, .2), .74, r(q, -.2, .2));
            blossom(g, q, BLOOMS[q.nextInt(5)], .20);
            g.pop();
        }
        receiver(g.push(), 6.6 / 16, 4.5 / 16, 0, 0, 0, false);
        g.pop();
        g.pop();
        // Flowers have come up in the lap, and nobody has liked to say.
        for (int i = 0; i < 5; i++) {
            double x = r(q, -.35, .35), z = r(q, .2, .65), h = r(q, .15, .35);
            g.skin(STEM, 0x7E9C5C).tube(new double[][]{{x, .3, z, .02}, {x, .3 + h, z, .015}}, 3);
            g.push();
            g.at().move(x, .3 + h, z);
            blossom(g, q, 0xF2EEDC, .16);
            g.pop();
        }
        g.pop();
    }

    /** One old telephone receiver, upright, its two ends towards -x. */
    private static void receiver(Geo g, double x, double y, double z, double roll, double turn, boolean mine) {
        g.at().move(x, y, z).y(turn).z(roll);
        g.skin(mine ? FLESH : CERAMIC, mine ? 0xE08078 : 0).px(-.5, -5, -1.2, 1.6, 5, 1.2).px(-2.2, 4, -2, 1.6, 7.5, 2).px(-2.2, -7.5, -2, 1.6, -4, 2);
        g.skin(DARK, 0).px(-2.8, 4.6, -1.5, -2.2, 6.9, 1.5).px(-2.8, -6.9, -1.5, -2.2, -4.6, 1.5);
        g.skin(COPPER, 0).px(-.8, 3.4, -1.4, 1.9, 4.2, 1.4).px(-.8, -4.2, -1.4, 1.9, -3.4, 1.4);
    }

    // ---- what notices you

    static Actor of(Prop p, double x, double y, double z) {
        switch (p.sort) {
            case DRINKER: return new Drinker(p, x, y, z);
            case STOPCOCK: return new Stopcock(p, x, y, z);
            case GREETER: return new Greeter(p, x, y, z);
            case HANDSET: return new Handset(p, x, y, z);
            case TANNOY: return new Tannoy(p, x, y, z);
            case PEEPER: return new Peeper(p, x, y, z);
            case DAISY: return new Daisy(p, x, y, z);
            default: return null;
        }
    }

    /** Swallowing, a mouthful at a time, from the feet up. It leaves off if it thinks it has been seen. */
    static final class Drinker extends Actor {
        private static final int PARTS = 9;
        private static final double FOOT = 5.0, LONG = .80;
        private float gulp, lastGulp, flow = 1, lastFlow = 1;

        Drinker(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double radius() {
            return 18;
        }

        @Override
        double chest() {
            return 7;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = me != null && Math.hypot(me.posX - x, me.posZ - z) < 6.5;
            care += ((seen ? 1 : 0) - care) * .08f;
            if (me != null && Math.hypot(me.posX - x, me.posZ - z) < 26) watch(me.posX, me.posY + 1.5, me.posZ, 12.9, .07f);
            lastFlow = flow;
            flow += ((seen ? .06f : 1) - flow) * .1f;
            lastGulp = gulp;
            gulp += .030f * (.25f + .75f * flow);
        }

        private static double wide(double t) {
            return t < .16 ? .35 + t * 4.6 : 1.10 - .30 * Math.sin((t - .16) * 2.6) + Math.max(0, t - .66) * 1.5;
        }

        private static Maker part(final int k) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    double t0 = (double) k / PARTS, t1 = (k + 1.) / PARTS, r0 = wide(t0), r1 = wide(t1);
                    g.skin(FLESH, 0).lathe(new double[][]{{r0 * .72, -.05}, {r1 * .72, LONG + .05}}, 8);
                    for (int i = 0; i < 9; i++) {
                        double a = i * .698 + t0 * 2.6 + i % 3 * .08, b = a + 2.6 / PARTS, w = .27 + (i * 7 % 4) * .035;
                        g.skin(i == 4 ? RUST : ROOT, 0).tube(new double[][]{{Math.cos(a) * r0 * .84, -.07, Math.sin(a) * r0 * .84, w}, {Math.cos(b) * r1 * .84, LONG + .07, Math.sin(b) * r1 * .84, w}}, 4);
                        if (i % 3 == 1) g.skin(SAP, 0).tube(new double[][]{{Math.cos(a + .33) * (r0 * .86 + .17), -.02, Math.sin(a + .33) * (r0 * .86 + .17), .06}, {Math.cos(b + .33) * (r1 * .86 + .17), LONG + .02, Math.sin(b + .33) * (r1 * .86 + .17), .06}}, 4);
                    }
                }
            };
        }

        private static final Maker[] PART = new Maker[PARTS];

        static {
            for (int i = 0; i < PARTS; i++) PART[i] = part(i);
        }

        /** What used to say how full it was. */
        private static final Maker DIAL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-15, -10, -8, 15, 10, 1).px(-10, -15, -8, 10, 15, 1).px(-13, -13, -8, 13, 13, 0);
                g.skin(CERAMIC, 0).px(-12, -8, 0, 12, 8, 1.6).px(-8, -12, 0, 8, 12, 1.6);
                g.skin(DARK, 0);
                for (int i = 0; i < 9; i++) {
                    g.push();
                    g.at().z(-2.1 + i * .525);
                    g.px(-.5, 9.5, 1.6, .5, 11.5, 1.8);
                    g.pop();
                }
                g.skin(ROOT, 0).tube(new double[][]{{-1.2, -.9, .05, .14}, {-.95, -.2, .1, .16}, {-.8, .6, .1, .13}, {-.3, 1.0, .1, .10}, {.3, .98, .08, .05}}, 4);
            }
        };
        private static final Maker IRIS = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(EYE, 0xFFFFFF).glow(.4).sheet(-7 / 16., -7 / 16., 1.9 / 16., 14 / 16., 14 / 16., 9, 9, 23, 23);
            }
        };
        private static final Maker LID = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FLESH, 0).px(-9, 0, 1.7, 9, 9, 3).px(-6, 9, 1.7, 6, 11, 3);
                g.skin(COPPER, 0).px(-9, -1, 1.7, 9, 1, 3.4);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            double g = mix(lastGulp, gulp, t), f = mix(lastFlow, flow, t);
            // The way it was put faces the room, and its strands do not care.
            for (int i = 0; i < PARTS; i++) {
                double k = 1.12 + .035 * Math.sin(now * .05 + i * .6);
                for (int m = 0; m < 2; m++) {
                    double up = (g + m * .5) % 1 * 16 - 3 - i;
                    k += .34 * f * Math.exp(-up * up * .42);
                }
                pen.draw(piece("drinker" + i, PART[i]), pen.copy(at).move(Math.sin(now * .023 + i * .3) * .05, FOOT + i * LONG, Math.cos(now * .019 + i * .3) * .05).scale(k, 1, k));
            }
            Place d = pen.copy(at).move(0, 12.9, 2.05).scale(1.45);
            pen.draw(piece("drinker.dial", DIAL), d);
            pen.draw(piece("drinker.iris", IRIS), pen.copy(d).move(Math.round(Math.sin(Math.max(-1, Math.min(1, mix(lastYaw, yaw, t)))) * 5) / 16., Math.round(Math.sin(mix(lastPitch, pitch, t)) * 5) / 16., 0));
            double shut = .30 + .10 * Math.sin(now * .03) - .28 * mix(lastCare, care, t) + ((now + p.seed) % 170 < 6 ? 1 : 0);
            pen.draw(piece("drinker.lid", LID), pen.copy(d).move(0, Math.round((1 - Math.min(1, shut)) * 9) / 16., 0));
            pen.draw(piece("drinker.lid", LID), pen.copy(d).z(Math.PI).move(0, Math.round((1 - Math.min(1, shut * .7)) * 9) / 16., 0));
        }
    }

    /** The wheel that shuts the main. It goes round by itself, a notch to a beat, and never gets there. */
    static final class Stopcock extends Actor {
        private float turned, lastTurned;
        private int notch;
        private boolean was;

        Stopcock(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean seen = me != null && near(me, x, y, z) < 12;
            care += ((seen ? 1 : 0) - care) * .1f;
            if (seen) watch(me.posX, me.posY + 1.5, me.posZ, 0, .15f);
            boolean now = beat() > .6f;
            if (now && !was) notch++;
            was = now;
            lastTurned = turned;
            turned += (notch * .6283f - turned) * .16f;
        }

        private static final Maker BODY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.at().x(Math.PI / 2);
                g.skin(RUST, 0).lathe(new double[][]{{1.35, -1.5}, {1.35, -.75}, {.8, -.7}, {.72, -.3}}, 12);
                g.skin(COPPER, 0).lathe(new double[][]{{1.5, -1.0}, {1.5, -.75}}, 12);
                g.skin(COPPER, 0).lathe(new double[][]{{.34, -.35}, {.30, .1}}, 8);
                g.at().x(-Math.PI / 2);
                for (int i = 0; i < 8; i++) {
                    double a = i * .7854 + .3;
                    g.push();
                    g.at().z(a).move(1.18, 0, .78);
                    g.skin(SLATE, 0).px(-2, -2, -1, 2, 2, 2);
                    g.pop();
                }
                for (int i = 0; i < 5; i++) {
                    double a = i * 1.257 + .5, c = Math.cos(a), s = Math.sin(a);
                    g.skin(i == 2 ? FLESH : ROOT, 0).tube(new double[][]{{c * 1.7, s * 1.7, -1.2, .16}, {c * 1.45, s * 1.45, .6, .20}, {c * .85, s * .85, .72, .17}, {c * .5, s * .5, .35, .08}}, 4);
                }
            }
        };
        private static final Maker WHEEL = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int n = 15;
                for (int i = 0; i < n; i++) {
                    double a = i * 6.283 / n, b = (i + 1) * 6.283 / n, w = .15 + (i * 5 % 4) * .018;
                    g.skin(i % 5 == 4 || i % 5 == 0 ? ROOT : COPPER, 0).tube(new double[][]{{Math.cos(a) * 1.95, Math.sin(a) * 1.95, 0, i % 5 == 0 ? w + .07 : w}, {Math.cos(b) * 1.95, Math.sin(b) * 1.95, 0, i % 5 == 4 ? w + .07 : w}}, 4);
                }
                // Each spoke has a knuckle in it, and has got hold of the rim.
                for (int i = 0; i < 5; i++) {
                    double a = i * 1.2566;
                    g.push();
                    g.at().z(a);
                    g.skin(ROOT, 0).tube(new double[][]{{.35, 0, .02, .16}, {.78, .04, .10, .11}, {1.05, .05, .16, .17}, {1.25, .02, .14, .12}, {1.62, 0, .18, .13}, {1.95, 0, .24, .12}, {2.15, 0, .05, .08}, {2.02, 0, -.18, .06}}, 4);
                    g.skin(TOOTH, 0).px(33.5, -1, -4.5, 35.5, 1, -2.5);
                    g.pop();
                }
                g.at().x(Math.PI / 2);
                g.skin(CERAMIC, 0).lathe(new double[][]{{.46, -.10}, {.52, .04}, {.44, .20}}, 8);
            }
        };
        private static final Maker HUB = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().move(0, 0, -.12).scale(.9);
                eyeball(g);
                g.pop();
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            pen.draw(piece("stopcock", BODY), at);
            pen.draw(piece("stopcock.wheel", WHEEL), pen.copy(at).move(0, 0, .1).z(-mix(lastTurned, turned, t)).scale(1, 1, 1));
            float c = mix(lastCare, care, t), blink = (now + p.seed) % 130 < 5 ? .1f : 1;
            pen.draw(piece("stopcock.hub", HUB), pen.copy(at).move(0, 0, .28).y(Math.max(-.8, Math.min(.8, mix(lastYaw, yaw, t))) * c).x(-Math.max(-.6, Math.min(.6, mix(lastPitch, pitch, t))) * c).scale(1, (.35 + .65 * c) * blink, 1));
        }
    }

    /** Sent to meet you. It has been told what a person looks like, and holds up its sign again with every beat, in case you missed it. */
    static final class Greeter extends Actor {
        private float wave, lastWave;

        Greeter(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y + 1, z);
            care += ((d < 7 ? 1 : 0) - care) * .06f;
            if (d < 24) watch(me.posX, me.posY + 1.6, me.posZ, 2, .09f);
            yaw = Math.max(-1.3f, Math.min(1.3f, yaw));
            pitch = Math.max(-.4f, Math.min(.5f, pitch));
            lastWave = wave;
            wave += .16f + .22f * care;
        }

        private static final Maker BODY = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int s = -1; s <= 1; s += 2) g.skin(ROOT, 0).tube(new double[][]{{s * .30, -.1, .05, .12}, {s * .20, .25, 0, .10}, {s * .17, .8, 0, .09}}, 4);
                g.skin(MOSS, 0).px(-6, 10, -4, 6, 27, 4).px(-7, 12, -3, 7, 26, 3).px(-8.5, 21, -3.5, 8.5, 27, 3.5).px(-7, 27, -3, 7, 28.5, 3).px(-5, 9, -3, 5, 10, 3);
                // Buttons, and something for the lapel.
                g.skin(COPPER, 0).px(-.8, 22, 4, .8, 23.5, 4.6).px(-.8, 18, 4, .8, 19.5, 4.6).px(-.8, 14, 4, .8, 15.5, 4.6);
                g.skin(PETAL, 0xE8E0C0).glow(.1).px(3.5, 23, 4, 6.5, 24, 5).px(4.5, 22, 4, 5.5, 25, 5);
                for (int i = 0; i < 11; i++) {
                    double a = i * 2.4, h = .7 + (i * 5 % 11) * .095;
                    g.push();
                    g.at().move(Math.cos(a) * .36, h, Math.sin(a) * .2).y(Math.PI / 2 - a).x(-.5);
                    g.skin(LEAF, green(q)).bend(.02, .1).leaf(.24, .16, OVAL, 2, .8, 0);
                    g.pop();
                }
            }
        };
        /** From the neck up, facing +z. */
        private static final Maker HEAD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(ROOT, 0).px(-1.5, -2, -1.5, 1.5, 2, 1.5);
                g.skin(MOSS, 0).px(-4, 1, -4.5, 4, 10, 4.5).px(-5, 2, -3.5, 5, 9, 3.5);
            }
        };
        private static final Maker CAP = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(SLATE, 0).px(-5, 8, -5, 5, 10, 5).px(-6, 10, -6, 6, 12, 5.5);
                g.skin(DARK, 0).px(-4.5, 7.6, 5, 4.5, 8.6, 8);
                g.skin(COPPER, 0).px(-5, 8.6, -5.2, 5, 9.4, 5.3).px(-1, 9.6, 5, 1, 11.8, 6);
            }
        };
        private static final Maker BOWLER = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(FUR, 0).px(-6.5, 8, -6.5, 6.5, 9, 6.5).px(-4, 9, -4, 4, 13, 4).px(-3, 13, -3, 3, 14, 3);
                g.skin(STEM, 0x8CB058).px(-4.3, 9, -4.3, 4.3, 10.2, 4.3);
            }
        };
        private static final Maker TUFT = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 9; i++) {
                    g.push();
                    g.at().move(0, .58, 0).y(i * .7).x(-.5 - i % 3 * .35);
                    g.skin(LEAF, green(q)).bend(.02, .2).leaf(.5 + i % 2 * .2, .16, STRAP, 3, .9, 0);
                    g.pop();
                }
            }
        };
        private static final Maker LOOK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(DARK, 0).px(-3, -2.5, 0, 3, 2.5, .3);
                g.skin(EYELET, 0xFFFFFF).glow(.5).sheet(-4 / 16., -4 / 16., .5 / 16, .5, .5, 0, 0, 12, 12);
            }
        };
        /** Hangs from the shoulder. */
        private static final Maker ARM = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(MOSS, 0).px(-2.5, -8, -2.5, 2.5, 2, 2.5);
                g.skin(ROOT, 0).px(-1.2, -14, -1.2, 1.2, -8, 1.2);
                g.skin(CLOTH, 0xE8E4D0).px(-2, -17, -1.6, 2, -13, 1.6).px(-2, -19, -1.4, -.8, -17, .2).px(-.5, -19.5, -1.4, .6, -17, .2).px(.9, -19, -1.4, 2, -17, .2);
            }
        };

        private static Maker sign(final String words) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    double k = Math.min(1.25, 21. / Lettering.wide(words)), h = 7 * k / 2 + 2.6, w = 13;
                    g.skin(CERAMIC, 0).px(-w, -h, 0, w, h, 1);
                    g.skin(WOOD, 0).px(-w - 1, h, -.3, w + 1, h + 1.2, 1.4).px(-w - 1, -h - 1.2, -.3, w + 1, -h, 1.4).px(-w - 1, -h, -.3, -w, h, 1.4).px(w, -h, -.3, w + 1, h, 1.4);
                    g.skin(SKIN, 0x2C201C);
                    Lettering.line(g, words, 0, -3.5 * k / 16, 1.3 / 16, k / 16);
                    g.push();
                    g.at().move((w - 1) / 16, h / 16, .06).z(-.9).x(-1.2);
                    g.skin(LEAF, green(q)).leaf(.35, .2, OVAL, 2, .5, 0);
                    g.pop();
                }
            };
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t), b = p.dead ? 0 : beat(), up = b * b * (3 - 2 * b), w = mix(lastWave, wave, t), look = mix(lastYaw, yaw, t);
            boolean high = p.seed % 3 == 0 && p.words != null;
            Place body = pen.copy(at).y(look * .35).z(Math.sin(now * .03 + p.seed) * .03 + (p.dead ? .22 : 0));
            pen.draw(piece("greeter", BODY), pen.copy(body).scale(1, 1 + .02 * Math.sin(now * .06 + p.seed), 1));
            Place head = pen.copy(body).move(0, 28.5 / 16, 0).y(look * .65).x(-mix(lastPitch, pitch, t)).z(p.dead ? .5 : Math.sin(now * .017 + p.seed * .7) * .10 + up * .16);
            pen.draw(piece("greeter.head", HEAD), head);
            int hat = p.dead ? 2 : p.seed / 7 % 5;
            pen.draw(hat == 2 || hat == 4 ? piece("greeter.tuft", TUFT) : hat == 1 ? piece("greeter.bowler", BOWLER) : piece("greeter.cap", CAP), head);
            // It had them shut, so as not to stare.
            double open = Math.max(0, Math.min(1, c * 1.7 - .5)) * ((now + p.seed * 13) % 110 < 5 ? .1 : 1);
            if (open > .05 && !p.dead) pen.draw(piece("greeter.look", LOOK), pen.copy(head).move(0, 6 / 16., 4.55 / 16).scale(1, open, 1));
            Buffer arm = piece("greeter.arm", ARM);
            if (p.words == null) {
                pen.draw(arm, pen.copy(body).move(-9.5 / 16, 25 / 16., 0).z(-.12));
                pen.draw(arm, pen.copy(body).move(9.5 / 16, 25.5 / 16, 0).z(2.65 + Math.sin(w) * .38));
                return;
            }
            double lift = up * .30 + Math.sin(now * .04 + p.seed) * .02 + (p.dead ? -.35 : 0), sx = high ? 50 / 16. : 19 / 16.;
            for (int s = -1; s <= 1; s += 2) {
                double raise = high ? -2.75 - up * .15 : -1.15 - lift * .9;
                pen.draw(arm, pen.copy(body).move(s * 9 / 16., 25 / 16., 0).x(raise).z(high ? s * .12 : -s * .10));
            }
            pen.draw(piece("greeter." + p.words, sign(p.words)), pen.copy(body).move(0, sx + lift, high ? 6 / 16. : 17 / 16.).x(high ? .08 : -.18).z(p.dead ? -.3 : 0));
        }
    }

    /** Ripe. It rings on every beat, and comes round to the ear of anybody who is near enough. */
    static final class Handset extends Actor {
        private final float length;

        Handset(Prop p, double x, double y, double z) {
            super(p, x, y, z);
            length = (float) (p.y - p.ty);
        }

        @Override
        double chest() {
            return -length;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y - length, z);
            care += ((d < 4.5 ? 1 : 0) - care) * .07f;
            if (d < 9) watch(me.posX, me.posY + 1.6, me.posZ, -length, .08f);
        }

        /** A block of cord, to be pulled out to whatever length it hangs at. */
        private static final Maker CORD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                int n = 44;
                double[][] w = new double[n + 1][];
                for (int i = 0; i <= n; i++) {
                    double t = (double) i / n, a = t * 9 * 6.283, r = .085 * Math.min(1, Math.min(t, 1 - t) * 8);
                    w[i] = new double[]{Math.cos(a) * r, -t, Math.sin(a) * r, .022};
                }
                g.skin(STEM, 0x6E8C50).tube(w, 3);
            }
        };

        private static Maker fruit(final boolean mine) {
            return new Maker() {
                @Override
                public void make(Geo g, Random q) {
                    g.push();
                    g.at().scale(1.25);
                    receiver(g, 0, -.5, 0, 0, Math.PI / 2, mine);
                    g.pop();
                    for (int i = 0; i < 5; i++) {
                        g.push();
                        g.at().move(0, -.02, 0).y(i * 1.257).x(.75);
                        g.skin(LEAF, green(q)).leaf(.42, .2, LANCE, 2, .5, .2);
                        g.pop();
                    }
                    g.skin(GLOW, 0).glow(1).px(-1, -11, 1.2, 1, -9, 2.8);
                }
            };
        }

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t), b = beat();
            double ring = b * Math.sin(now * 2.6) * .13;
            Place top = pen.copy(at).x(Math.sin(now * .021 + p.seed) * .05 + ring * .15).z(Math.cos(now * .017 + p.seed * .3) * .05 + ring * .25);
            boolean mine = p.seed % 5 == 0;
            pen.draw(piece("handset.cord", CORD), pen.copy(top).scale(1, length - .35, 1));
            pen.draw(piece(mine ? "handset.mine" : "handset", fruit(mine)), pen.copy(top).move(0, -length + .35, 0).y(mix(lastYaw, yaw, t) * (.3 + .7 * c)).z(ring).x(-.25 * c));
        }
    }

    /** Listens with the same end that it speaks out of. */
    static final class Tannoy extends Actor {
        Tannoy(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            boolean in = me != null && near(me, x, y, z) < 14;
            care += ((in ? 1 : 0) - care) * .05f;
            if (in) watch(me.posX, me.posY + 1.5, me.posZ, 0, .06f);
            yaw = Math.max(-.9f, Math.min(.9f, yaw));
        }

        private static final Maker ARM = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(COPPER, 0).px(-4, -5, -2, 4, 5, 1);
                g.skin(ROOT, 0).tube(curve(8, new double[]{0, -.9, -.05, .13}, new double[]{0, -.5, .2, .11}, new double[]{0, -.1, .3, .09}, new double[]{0, 0, .5, .08}), 5);
                for (int i = 0; i < 6; i++) {
                    g.push();
                    g.at().move(0, -.35 + i * .06, .1).y(i * 1.1 - 2.7).x(-.2 + i * .15);
                    g.skin(LEAF, green(q)).bend(.02, .1).leaf(.7, .4, HEART, 3, .6, .15);
                    g.pop();
                }
            }
        };
        private static final Maker HORN = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.push();
                g.at().x(Math.PI / 2);
                g.skin(COPPER, 0).lathe(new double[][]{{.10, -.1}, {.13, .15}, {.12, .4}}, 8);
                g.skin(SKIN, 0xE0B078).lathe(new double[][]{{.12, .35}, {.18, .65}, {.32, .95}, {.60, 1.15}}, 10);
                g.skin(SKIN, 0xB05C40).lathe(new double[][]{{.03, .60}, {.10, .72}, {.22, 1.0}, {.56, 1.17}}, 10);
                g.skin(COPPER, 0).lathe(new double[][]{{.60, 1.13}, {.66, 1.16}, {.60, 1.20}}, 10);
                g.pop();
                for (int i = 0; i < 7; i++) {
                    g.push();
                    g.at().move(0, 0, 1.12).z(i * .8976).move(0, .58, 0).x(-1.25);
                    g.skin(PETAL, 0xF4C070).glow(.35).leaf(.42, .44, HEART, 2, -.4, .1);
                    g.pop();
                }
                g.skin(DARK, 0).px(-6, -6, 18.6, 6, 6, 19.8).px(-7.5, -4, 18.6, 7.5, 4, 19.8).px(-4, -7.5, 18.6, 4, 7.5, 19.8);
                g.skin(GLOW, 0).glow(1).px(-1.5, -1.5, 19, 1.5, 1.5, 23);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t), b = beat();
            pen.draw(piece("tannoy", ARM), at);
            pen.draw(piece("tannoy.horn", HORN), pen.copy(at).move(0, 0, .42).y(mix(lastYaw, yaw, t) * c).x(-mix(lastPitch, pitch, t) * c + Math.sin(now * .03 + p.seed) * .04).scale(1 + b * .10, 1 + b * .10, 1 - b * .06));
        }
    }

    /** On the other side of the glass, and meaning well. It does not care to be looked back at from close to. */
    static final class Peeper extends Actor {
        private float along, lastAlong;

        Peeper(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 0;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y, z);
            care += ((d < 5 ? 0 : d < 19 ? 1 : 0) - care) * .04f;
            if (d < 24) watch(me.posX, me.posY + 1.6, me.posZ, 0, .05f);
            lastAlong = along;
            along += (Math.max(-1, Math.min(1, yaw)) - along) * .05f;
        }

        private static final Maker EYE_ = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(BLUR, 0xFFFFFF).sheet(-1.35, -1.35, 0, 2.7, 2.7, 0, 0, 32, 32);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t), blink = (now + p.seed) % 150 < 9 ? .12f : 1;
            if (c < .04f) return;
            pen.draw(piece("peeper", EYE_), pen.copy(at).move(Math.round(mix(lastAlong, along, t) * 12) / 16., Math.round(Math.sin(now * .02) * 2) / 16. - (1 - c) * 1.2, 0).scale(1, blink * c, 1));
        }
    }

    /** Turns to whatever is brightest, which it has decided is you. */
    static final class Daisy extends Actor {
        Daisy(Prop p, double x, double y, double z) {
            super(p, x, y, z);
        }

        @Override
        double chest() {
            return 1.2;
        }

        @Override
        void tick(World w) {
            super.tick(w);
            Entity me = Minecraft.getMinecraft().thePlayer;
            double d = me == null ? 99 : near(me, x, y + 1, z);
            care += ((d < 6 ? 1 : 0) - care) * .06f;
            if (d < 16) watch(me.posX, me.posY + 1.6, me.posZ, 1.2, .07f);
        }

        private static final Maker STALK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(STEM, 0x86A860).tube(curve(6, new double[]{0, 0, -.1, .05}, new double[]{.05, .6, .05, .045}, new double[]{0, 1.2, 0, .04}), 4);
                for (int i = 0; i < 4; i++) {
                    g.push();
                    g.at().move(0, .05 + i * .16, 0).y(i * 2.2).x(-.6);
                    g.skin(LEAF, green(q)).leaf(.55, .22, LANCE, 3, .8, .15);
                    g.pop();
                }
            }
        };
        private static final Maker HEAD = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                for (int i = 0; i < 11; i++) {
                    g.push();
                    g.at().z(i * .5712).move(0, .10, 0).x(-1.32 + i % 2 * .12);
                    g.skin(PETAL, 0xFFFCF0).glow(.25).leaf(.36, .17, STRAP, 2, .15, .1);
                    g.pop();
                }
                g.skin(PETAL, 0xE8B840).glow(.2).px(-2.5, -3, 0, 2.5, 3, 2).px(-3, -2.5, 0, 3, 2.5, 2);
            }
        };
        private static final Maker LOOK = new Maker() {
            @Override
            public void make(Geo g, Random q) {
                g.skin(DARK, 0).px(-2, -2, 2, 2, 2, 2.2);
                g.skin(SKIN, 0xF4F0E0).glow(.4).px(-.2, .3, 2.2, 1.2, 1.5, 2.4);
            }
        };

        @Override
        void draw(Living.Pen pen, Place at, float t, float now) {
            float c = mix(lastCare, care, t);
            Place body = pen.copy(at).z(Math.sin(now * .035 + p.seed) * .05).x(Math.cos(now * .03 + p.seed) * .04);
            pen.draw(piece("daisy", STALK), body);
            Place head = pen.copy(body).move(0, 1.2, 0).y(mix(lastYaw, yaw, t)).x(-mix(lastPitch, pitch, t) - .15).scale(1.15 + beat() * .10);
            pen.draw(piece("daisy.head", HEAD), head);
            double open = Math.max(0, c * 1.6 - .6) * ((now + p.seed * 7) % 120 < 5 ? .1 : 1);
            if (open > .05) pen.draw(piece("daisy.look", LOOK), pen.copy(head).scale(1, open, 1));
        }
    }
}
