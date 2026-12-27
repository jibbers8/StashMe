package com.riftfall.client.living;

import com.riftfall.core.Prop;

import java.util.Random;

import static com.riftfall.client.living.Geo.*;

/** Grows everything that only bends. Runs away from the main thread. */
final class Flora {
    static final int[] GREENS = {0x6E8A48, 0x5A7840, 0x868E4C, 0x4A6A46, 0x948A50, 0x4A6656, 0x7C6A42};
    static final int[] BLOOMS = {0x9C5444, 0xA47C44, 0x804658, 0xA8965C, 0x705C84, 0xB0A898};

    private Flora() {}

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    static int green(Random q) {
        return shade(GREENS[q.nextInt(GREENS.length)], .82 + q.nextDouble() * .3);
    }

    static int shade(int rgb, double k) {
        int o = 0;
        for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) Math.min(255, (rgb >> s & 255) * k);
        return o;
    }

    /** x, y, z is where it goes in the space being built. */
    static void grow(Geo g, Prop p, double x, double y, double z) {
        Random q = new Random(p.seed * 7919L + p.sort.ordinal());
        g.push();
        g.at().move(x, y, z).y(Math.toRadians(-p.yaw));
        g.hang(p.sort.wall ? .6 : 0);
        if (p.sort.wall) g.at().move(0, 0, .12);
        g.at().scale(p.size);
        g.bend(0, 0);
        switch (p.sort) {
            case FERN: fern(g, q); break;
            case GRASS: grass(g, q); break;
            case IVY: ivy(g, q); break;
            case TENDRIL: tendril(g, q); break;
            case CABLE:
                // Runs from place to place, so it has no size or facing of its own.
                g.pop();
                g.push();
                cable(g, q, x, y, z, x + p.tx - p.x, y + p.ty - p.y, z + p.tz - p.z, p.size);
                break;
            case RAIL:
                g.pop();
                g.push();
                rail(g, q, x, y, z, x + p.tx - p.x, y + p.ty - p.y, z + p.tz - p.z);
                break;
            case SHRUB: shrub(g, q, .62, 34); break;
            case BLOOM: bloom(g, q); break;
            case PLANTER: planter(g, q); break;
            case BENCH: bench(g); break;
            case AWNING: awning(g, q); break;
            case BALCONY: balcony(g, q); break;
            case SHELF_FUNGUS: fungus(g, q); break;
            case POD: pod(g, q); break;
            case ARCH: arch(g, q); break;
            case VINE_CURTAIN: curtain(g, q); break;
            case WINDOW: window(g, q, p.dead); break;
            case PIPE:
                g.pop();
                g.push();
                double ox = -Math.sin(Math.toRadians(p.yaw)) * .16, oz = Math.cos(Math.toRadians(p.yaw)) * .16;
                pipe(g, q, x + ox, y, z + oz, x + ox + p.tx - p.x, y + p.ty - p.y, z + oz + p.tz - p.z, p.size);
                break;
            case SAIL: sail(g, q); break;
            case VITRINE: vitrine(g, q, p.dead); break;
            case RUBBLE: rubble(g, q); break;
            case FALLEN: fallen(g, q); break;
            case DROOP: droop(g, q); break;
            case LITTER: litter(g, q); break;
            case KERB:
                g.pop();
                g.push();
                g.at().move(x - p.x, y - p.y, z - p.z);
                kerb(g, q, p.path);
                break;
            case ROOT:
                g.pop();
                g.push();
                g.at().move(x - p.x, y - p.y, z - p.z);
                root(g, q, p.path);
                break;
            default:
        }
        g.pop();
    }

    static void fern(Geo g, Random q) {
        int n = 7 + q.nextInt(4), c = green(q);
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().y(Math.PI * 2 * i / n + r(q, -.3, .3)).x(-r(q, .75, 1.25));
            g.skin(FERN, shade(c, r(q, .85, 1.15))).bend(0, .55);
            g.leaf(r(q, .9, 1.45), .62, STRAP, 6, r(q, 1.5, 2.3), .15);
            g.pop();
        }
        // A new frond still rolled up in the middle.
        double[][] k = new double[14][];
        for (int i = 0; i < k.length; i++) {
            double t = i / 13., a = Math.max(0, t - .45) * 9, rr = .13 * (1.15 - t);
            k[i] = t < .45 ? new double[]{0, t * 1.5, 0, .035} : new double[]{Math.sin(a) * rr * 1.2, .68 + (1 - Math.cos(a)) * rr, .13 - Math.cos(a) * rr, .035 * (1.3 - t)};
        }
        g.skin(STEM, shade(c, 1.2)).bend(0, .3).tube(k, 5);
    }

    static void grass(Geo g, Random q) {
        int c = green(q);
        g.push();
        g.at().y(q.nextDouble() * 3);
        g.skin(GRASS, c).bend(0, .5).tuft(r(q, .9, 1.2), r(q, .45, .85), 3);
        g.pop();
        for (int i = 0; i < 5; i++) {
            g.push();
            g.at().move(r(q, -.3, .3), 0, r(q, -.3, .3)).y(q.nextDouble() * 6.3).x(-r(q, 1.0, 1.4));
            g.skin(BLADE, shade(c, r(q, .9, 1.3))).bend(0, .6).leaf(r(q, .6, 1.2), .07, LANCE, 4, r(q, .6, 1.4), .4);
            g.pop();
        }
    }

    /** Faces +z, off a wall, and hangs down from where it is put. */
    static void ivy(Geo g, Random q) {
        int c = green(q), strands = 4 + q.nextInt(3);
        for (int i = 0; i < strands; i++) {
            double x = (i - (strands - 1) / 2.) * .42 + r(q, -.12, .12), len = r(q, 1.4, 3.6);
            int n = (int) (len / .62);
            for (int k = 0; k < n; k++) {
                double t = (k + 1.) / n;
                g.push();
                g.at().move(x + Math.sin(k * 1.1 + i) * .10, -k * .62 - .78, .10 + r(q, 0, .10) + (1 - t) * .05).y(r(q, -.35, .35)).x(-r(q, -.05, .2));
                g.skin(IVY, shade(c, r(q, .8, 1.15) * (1.1 - t * .2))).bend(.10 * t + .03, .10 * t);
                double w = .95 - .35 * t;
                g.card(w, .85);
                g.pop();
            }
            for (int k = 0; k < 4 + n; k++) {
                g.push();
                g.at().move(x + r(q, -.3, .3), -r(q, 0, len), .16).y(r(q, -.7, .7)).x(r(q, .2, 1.0));
                g.skin(LEAF, shade(c, r(q, .95, 1.35))).bend(.03, .12).leaf(r(q, .2, .34), .22, HEART, 2, .6, .1);
                g.pop();
            }
        }
    }

    /** A feeler, up out of the ground or off a wall, curled at the end and never quite still. */
    static void tendril(Geo g, Random q) {
        double h = r(q, 1.2, 2.4), lean = r(q, .4, .9), curl = r(q, .16, .28);
        double[][] k = new double[22][];
        for (int i = 0; i < k.length; i++) {
            double t = i / 21.;
            if (t < .55) k[i] = new double[]{Math.sin(t * 5) * .12, h * t / .55, lean * t * t * 2, .10 * (1 - t) + .018};
            else {
                double a = (t - .55) * 14, rr = curl * (1.2 - t);
                k[i] = new double[]{Math.sin(2.75) * .12, h + Math.sin(a) * rr, lean * .605 + curl * .65 - Math.cos(a) * rr + (t - .55) * .1, .10 * (1 - t) + .018};
            }
        }
        int c = q.nextInt(3) == 0 ? 0xC8506A : green(q);
        g.skin(q.nextInt(3) == 0 ? CABLE : STEM, c).bend(0, .85).tube(k, 6);
        for (int i = 3; i < 11; i += 2) {
            g.push();
            g.at().move(k[i][0], k[i][1], k[i][2]).y(i * 2.4).x(-.5);
            g.skin(LEAF, shade(c, 1.1)).bend(i * .02, i * .03).leaf(.34, .2, OVAL, 3, .8, .2);
            g.pop();
        }
    }

    /** Hangs between two points: half wire, half vine, and by now nobody can say which half is holding which. */
    static void cable(Geo g, Random q, double x0, double y0, double z0, double x1, double y1, double z1, double size) {
        double len = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)), sag = Math.min(2.6, len * r(q, .04, .10));
        int n = (int) Math.max(8, len * 2);
        double[][] k = new double[n + 1][], w = new double[n * 3 + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            k[i] = new double[]{x0 + (x1 - x0) * t, y0 + (y1 - y0) * t - Math.sin(Math.PI * t) * sag, z0 + (z1 - z0) * t, .055 * size};
        }
        double px = -(z1 - z0) / len, pz = (x1 - x0) / len;
        for (int i = 0; i <= n * 3; i++) {
            double t = i / (n * 3.), a = t * len * 2.6, rr = .10 * size;
            w[i] = new double[]{x0 + (x1 - x0) * t + px * Math.cos(a) * rr, y0 + (y1 - y0) * t - Math.sin(Math.PI * t) * sag + Math.sin(a) * rr, z0 + (z1 - z0) * t + pz * Math.cos(a) * rr, .035 * size};
        }
        g.bend(.04, .04).skin(CABLE, 0xFFFFFF).bend(.04, .04).tube(k, 6);
        int c = green(q);
        g.skin(STEM, c).tube(w, 4);
        for (int i = 2; i < n * 3; i += 2) {
            if (q.nextInt(3) == 0) continue;
            g.push();
            g.at().move(w[i][0], w[i][1], w[i][2]).y(q.nextDouble() * 6.3).x(r(q, .1, 1.1));
            g.skin(LEAF, shade(c, r(q, .85, 1.25))).bend(.05, .16).leaf(r(q, .22, .42), .2, HEART, 2, .7, .1);
            g.pop();
        }
        if (q.nextInt(3) == 0) {
            int i = n / 2;
            g.push();
            g.at().move(k[i][0], k[i][1] - .05, k[i][2]);
            lantern(g, q, .55);
            g.pop();
        }
    }

    static void rail(Geo g, Random q, double x0, double y0, double z0, double x1, double y1, double z1) {
        double len = Math.hypot(x1 - x0, z1 - z0);
        int n = Math.max(1, (int) Math.round(len / 1.5));
        g.skin(COPPER, 0xB4A494);
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n, x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t, z = z0 + (z1 - z0) * t;
            g.tube(new double[][]{{x, y, z, .07}, {x, y + .12, z, .07}, {x, y + .2, z, .035}, {x, y + .95, z, .035}}, 6);
        }
        g.tube(new double[][]{{x0, y0 + .95, z0, .05}, {(x0 + x1) / 2, (y0 + y1) / 2 + .95, (z0 + z1) / 2, .05}, {x1, y1 + .95, z1, .05}}, 6);
        g.tube(new double[][]{{x0, y0 + .5, z0, .025}, {x1, y1 + .5, z1, .025}}, 5);
    }

    static void shrub(Geo g, Random q, double rad, int leaves) {
        int c = green(q);
        for (int i = 0; i < leaves; i++) {
            double a = i * 2.399, h = 1 - (i + .5) / leaves * 1.15, k = Math.sqrt(Math.max(0, 1 - h * h));
            g.push();
            g.at().move(Math.cos(a) * k * rad * .55, rad * .55 + h * rad * .5, Math.sin(a) * k * rad * .55).y(Math.PI / 2 - a).x(-h * 1.2 + r(q, -.3, .3));
            g.skin(LEAF, shade(c, .72 + (h + 1) * .24 + r(q, -.08, .08))).bend(.05, .22).leaf(rad * r(q, .6, .95), rad * .42, OVAL, 3, .9, .25);
            g.pop();
        }
    }

    static void bloom(Geo g, Random q) {
        double h = r(q, .5, 1.1), lx = r(q, -.2, .2), lz = r(q, -.2, .2);
        int c = BLOOMS[q.nextInt(BLOOMS.length)], stem = green(q);
        g.skin(STEM, stem).bend(0, .5).tube(new double[][]{{0, 0, 0, .035}, {lx * .3, h * .5, lz * .3, .028}, {lx, h, lz, .022}}, 5);
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move(lx * .2, h * (.15 + i * .2), lz * .2).y(i * 2.3 + q.nextDouble()).x(-.7);
            g.skin(LEAF, stem).bend(.08, .3).leaf(.42, .16, LANCE, 3, 1.1, .3);
            g.pop();
        }
        g.push();
        g.at().move(lx, h, lz).x(r(q, -.2, .5));
        petals(g, 6, .34, .22, -.35, c, 0, .5);
        petals(g, 5, .24, .17, -.95, shade(c, 1.15), .25, .5);
        g.skin(GLOW, 0xFFD070).glow(.9).bend(.5, .5).ball(.065, .08, .065, 6);
        g.pop();
    }

    /** A ring of petals opening round the origin. */
    static void petals(Geo g, int n, double len, double wide, double lift, int rgb, double glow, double bend) {
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().y(Math.PI * 2 * i / n + lift).x(lift);
            g.skin(PETAL, rgb).glow(glow).bend(bend, bend).leaf(len, wide, OVAL, 4, .8, .35);
            g.pop();
        }
    }

    static void planter(Geo g, Random q) {
        g.skin(CERAMIC, 0xA49C8E).lathe(new double[][]{{.42, 0}, {.52, .04}, {.62, .22}, {.78, .55}, {.84, .78}, {.86, .86}}, 14);
        g.skin(COPPER, 0xB4A494).lathe(new double[][]{{.86, .84}, {.91, .88}, {.91, .94}, {.84, .97}, {.76, .95}}, 14);
        g.skin(MOSS, 0xA0C060).lathe(new double[][]{{.80, .86}, {.4, .93}, {0, .96}}, 12);
        g.push();
        g.at().move(0, .9, 0);
        if (q.nextInt(3) > 0) shrub(g, q, .78, 40);
        else fern(g, q);
        g.pop();
        for (int i = 0; i < 3; i++) {
            g.push();
            double a = q.nextDouble() * 6.28;
            g.at().move(Math.cos(a) * .55, .9, Math.sin(a) * .55);
            bloom(g, q);
            g.pop();
        }
        // Something hanging over the side.
        for (int i = 0; i < 6; i++) {
            g.push();
            g.at().move(0, .92, 0).y(i * 1.05 + q.nextDouble() * .5).move(0, 0, .8);
            g.skin(BLADE, green(q)).bend(.02, .2).leaf(r(q, .5, .9), .16, LANCE, 5, 2.3, .2);
            g.pop();
        }
    }

    static void bench(Geo g) {
        g.push();
        g.at().move(0, .42, 0);
        g.skin(CERAMIC, 0xA49C8E).box(2.2, .16, .62, .06);
        g.pop();
        for (int s = -1; s <= 1; s += 2) g.skin(BARK, 0xE8D0B0).tube(new double[][]{{s * .75, 0, .1, .16}, {s * .78, .2, 0, .10}, {s * .7, .38, 0, .14}}, 7);
    }

    /** Leaves the size of sails, out from a wall and over people's heads. Faces +z. */
    static void awning(Geo g, Random q) {
        int n = 2 + q.nextInt(2), c = green(q);
        for (int i = 0; i < n; i++) {
            double a = n == 1 ? 0 : (i / (n - 1.) - .5) * 1.5 + r(q, -.1, .1), len = r(q, 3.6, 5.0), lift = r(q, .30, .6);
            g.push();
            g.at().y(a).x(-lift);
            g.skin(LEAF, shade(c, r(q, .85, 1.15))).bend(0, .10).leaf(len, len * .62, HEART, 10, 1.0, .16);
            g.at().move(0, -.05, 0);
            double[][] k = new double[8][];
            double y = 0, z = 0;
            for (int j = 0; j < 8; j++) {
                double t = j / 7. * .9, b = 1.0 * t * (.35 + .65 * t);
                k[j] = new double[]{0, y, z, .10 * (1 - t) + .02};
                y -= Math.sin(b) * len * .9 / 7;
                z += Math.cos(b) * len * .9 / 7;
            }
            g.skin(COPPER, 0xFFE0C0).bend(0, .09).tube(k, 6);
            g.pop();
        }
        g.skin(BARK, 0xD8C8A0).bend(0, 0).ball(.42, .42, .42, 8);
    }

    /** Somebody's balcony, still tidy underneath. Faces +z, with the floor at 0. */
    static void balcony(Geo g, Random q) {
        int n = 10;
        double w = 1.7, d = 1.35;
        g.push();
        g.at().scale(1, 1, d / w);
        g.skin(CERAMIC, 0xA49C8E).lathe(new double[][]{{.2, -.75}, {.9, -.5}, {1.55, -.2}, {w, -.08}, {w, .04}, {1.5, .06}, {0, .06}}, 20);
        g.pop();
        double[][] top = new double[n + 1][], mid = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * i / n, x = Math.cos(a) * (w - .1), z = Math.sin(a) * (d - .08);
            top[i] = new double[]{x, .95, z, .045};
            mid[i] = new double[]{x, .16, z, .03};
            g.skin(COPPER, 0xB4A494).tube(new double[][]{{x, 0, z, .022}, {x, .95, z, .022}}, 4);
        }
        g.tube(top, 6).tube(mid, 5);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * r(q, .1, .9);
            g.push();
            g.at().move(Math.cos(a) * (w - .1), .15, Math.sin(a) * (d - .1)).y(Math.PI / 2 - a);
            if (i < 2) shrub(g, q, .42, 18);
            else for (int k = 0; k < 4; k++) {
                g.push();
                g.at().y(r(q, -.7, .7)).x(-.2);
                g.skin(BLADE, green(q)).bend(.02, .2).leaf(r(q, .9, 1.7), .2, LANCE, 6, 2.4, .2);
                g.pop();
            }
            g.pop();
        }
    }

    static void fungus(Geo g, Random q) {
        int n = 3 + q.nextInt(3);
        for (int i = 0; i < n; i++) {
            double s = r(q, .35, .8);
            g.push();
            g.at().move(r(q, -.5, .5), i * .42 + r(q, -.1, .1), -.1).scale(s, s * .55, s);
            g.skin(PETAL, 0xE8A060).lathe(new double[][]{{.2, -.28}, {.7, -.12}, {.98, 0}, {1, .08}, {.7, .2}, {.3, .26}, {0, .28}}, 12);
            g.skin(GLOW, 0xFFB050).glow(.75).lathe(new double[][]{{.15, -.30}, {.66, -.15}, {.94, -.02}}, 12);
            g.pop();
        }
    }

    static void lantern(Geo g, Random q, double s) {
        g.push();
        g.at().scale(s);
        g.skin(STEM, 0x8CA850).bend(.12, .12).tube(new double[][]{{0, .1, 0, .06}, {0, -.25, 0, .09}, {0, -.35, 0, .2}}, 6);
        g.skin(POD, 0xB88C58).glow(.22).lathe(new double[][]{{.05, -1.35}, {.22, -1.28}, {.42, -1.0}, {.46, -.75}, {.36, -.48}, {.18, -.32}}, 10);
        for (int i = 0; i < 5; i++) {
            g.push();
            g.at().move(0, -.34, 0).y(i * 1.256).x(.75);
            g.skin(LEAF, 0x7CA848).bend(.12, .16).leaf(.75, .3, LANCE, 4, .9, .3);
            g.pop();
        }
        g.pop();
    }

    /** A lit seed case on a long stalk, hung from where it is put. */
    static void pod(Geo g, Random q) {
        double l = r(q, 1.2, 2.6);
        g.skin(STEM, 0x7C9848).bend(0, .12).tube(new double[][]{{0, 0, 0, .05}, {.08, -l * .5, .05, .035}, {0, -l, 0, .04}}, 5);
        g.push();
        g.at().move(0, -l, 0);
        lantern(g, q, .8);
        g.pop();
    }

    /** Two roots that met over a path and were given a collar where they did. */
    static void arch(Geo g, Random q) {
        for (int k = 0; k < 3; k++) {
            double o = (k - 1) * .22, w = r(q, 2.9, 3.2), h = r(q, 4.4, 4.9);
            double[][] c = Geo.curve(22, new double[]{-w, -.3, o, .30}, new double[]{-w * .97, h * .5, o * 1.6 + r(q, -.2, .2), .22}, new double[]{-w * .5, h * .95, -o, .17},
                    new double[]{w * .5, h * .95, o, .17}, new double[]{w * .97, h * .5, -o * 1.6 + r(q, -.2, .2), .22}, new double[]{w, -.3, -o, .30});
            g.skin(k == 1 ? CABLE : BARK, k == 1 ? 0xFFFFFF : 0xE0D0B0).tube(c, 7);
        }
        g.push();
        g.at().move(0, 4.62, 0).z(Math.PI / 2);
        g.skin(CERAMIC, 0xA49C8E).lathe(new double[][]{{.36, -.7}, {.50, -.6}, {.54, 0}, {.50, .6}, {.36, .7}}, 12);
        g.skin(COPPER, 0xB4A494).lathe(new double[][]{{.56, -.12}, {.60, 0}, {.56, .12}}, 12);
        g.pop();
        for (int i = 0; i < 9; i++) {
            g.push();
            g.at().move(r(q, -2.2, 2.2), 4.35, r(q, -.3, .3));
            g.skin(STEM, green(q)).bend(0, .3);
            double l = r(q, .4, 1.3);
            g.tube(new double[][]{{0, 0, 0, .025}, {.05, -l * .5, 0, .02}, {0, -l, 0, .015}}, 4);
            for (int j = 0; j < 4; j++) {
                g.push();
                g.at().move(0, -l * (j + 1) / 4.5, 0).y(j * 2.4).x(.4);
                g.skin(LEAF, green(q)).bend(.1, .3).leaf(.3, .2, HEART, 2, .5, .1);
                g.pop();
            }
            g.pop();
        }
    }

    /** Somebody is in, or something is on. Faces +z, centred. */
    static void window(Geo g, Random q, boolean dark) {
        double w = .42, h = .72;
        int n = 28;
        double[][] rim = new double[n + 1][], lip = new double[n + 1][];
        g.skin(dark ? GLASS : GLOW, dark ? 0x20282A : 0xC09868).glow(dark ? 0 : .16 + q.nextDouble() * .12);
        int mid = g.point(0, 0, .05, 0, 0, 1, .5, .5, 0);
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * 2 * i / n, c = Math.cos(a), s = Math.sin(a), y = s * w + Math.signum(s) * (h - w) * Math.min(1, Math.abs(s) * 3);
            rim[i] = new double[]{c * (w + .07), y * 1.08, .07, .085};
            lip[i] = new double[]{c * w, y, .13, .035};
            g.point(c * w, y, .05, 0, 0, 1, .5 + c * .5, .5 - y * .6, 0);
            if (i > 0) g.face(mid, mid + i, mid + i + 1);
        }
        g.skin(CERAMIC, 0xA09888).tube(rim, 6);
        g.skin(COPPER, 0xB4A494).tube(lip, 5);
        g.tube(new double[][]{{-w, 0, .09, .02}, {w, 0, .09, .02}}, 4);
        // A plant on the sill, seen against the light.
        if (q.nextInt(3) > 0) {
            g.push();
            g.at().move(r(q, -.12, .12), -h * .98, .16);
            for (int i = 0; i < 7; i++) {
                g.push();
                g.at().y(i * .9 + q.nextDouble()).x(-r(q, .3, 1.2));
                g.skin(LEAF, green(q)).bend(.0, .12).leaf(r(q, .25, .5), .16, OVAL, 3, 1.2, .2);
                g.pop();
            }
            g.pop();
        }
    }

    /** Stones laid end to end. */
    static void kerb(Geo g, Random q, double[][] path) {
        for (int i = 0; i < path.length - 1; i++) {
            double[] a = path[i], b = path[i + 1];
            double dx = b[0] - a[0], dz = b[2] - a[2], l = Math.hypot(dx, dz);
            // Gone, or pushed out of line by whatever is under it.
            int fate = q.nextInt(10);
            if (fate < 3) continue;
            double out = fate < 5 ? .32 : .04, tip = fate < 5 ? .38 : .07;
            g.push();
            g.at().move((a[0] + b[0]) / 2 + r(q, -out, out), a[1] - .06 + r(q, -.09, .03), (a[2] + b[2]) / 2 + r(q, -out, out)).y(Math.atan2(dx, dz) + r(q, -tip, tip)).z(r(q, -tip, tip)).x(r(q, -tip, tip) * .5);
            boolean metal = i % 4 == 3;
            g.skin(metal ? COPPER : CERAMIC, metal ? 0x8C7464 : shade(0x8C8476, r(q, .7, 1.05))).box(.46, .24, l * r(q, .72, .965), .05);
            g.pop();
        }
    }

    /** What plates turn into. */
    static void rubble(Geo g, Random q) {
        int n = 12 + q.nextInt(9);
        for (int i = 0; i < n; i++) {
            double a = q.nextDouble() * 6.3, d = Math.sqrt(q.nextDouble()) * .95, w = r(q, .10, .46) * (1.2 - d * .6);
            g.push();
            g.at().move(Math.cos(a) * d, .13 + w * .18 + (d < .35 ? .16 : 0), Math.sin(a) * d).y(q.nextDouble() * 6.3).x(r(q, -.5, .5)).z(r(q, -.5, .5));
            int k = q.nextInt(8);
            g.skin(k == 0 ? COPPER : k == 1 ? BARK : CERAMIC, k == 0 ? 0xA88468 : k == 1 ? 0x887860 : shade(k == 2 ? 0x8C6250 : 0xA0968A, r(q, .65, 1.05))).box(w, w * r(q, .25, .6), w * r(q, .6, 1.4), .02);
            g.pop();
        }
    }

    /** A piece of the roof, all in one, with the wires still in it. */
    static void fallen(Geo g, Random q) {
        g.push();
        g.at().move(0, .42, 0).x(r(q, .25, .5)).z(r(q, -.35, .35));
        for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) {
            if (i == 2 && j == 1) continue;
            g.push();
            g.at().move((i - 1) * .82 + r(q, -.03, .03), -Math.abs(i - 1) * .10, (j - .5) * .95).z((1 - i) * .20).y(r(q, -.05, .05));
            g.skin(CERAMIC, shade(0x928A7C, r(q, .7, 1))).box(.80, .20, .92, .05);
            g.pop();
        }
        g.skin(COPPER, 0xB09078).tube(new double[][]{{-1.5, -.2, 0, .07}, {-.8, .02, 0, .08}, {.8, .02, 0, .08}, {1.7, -.25, .1, .06}}, 6);
        for (int i = 0; i < 6; i++) {
            double z = r(q, -.9, .9), s = i % 2 == 0 ? 1 : -1;
            g.skin(i % 3 == 0 ? CABLE : BARK, i % 3 == 0 ? 0xA0A0A0 : 0x9C8C70).bend(0, .08).tube(new double[][]{{s * 1.1, 0, z, .035}, {s * 1.5, r(q, .1, .4), z + r(q, -.2, .2), .028}, {s * r(q, 1.7, 2.1), r(q, -.3, .5), z + r(q, -.4, .4), .012}}, 5);
        }
        g.bend(0, 0);
        g.pop();
        rubble(g, q);
    }

    /** Dead wires and thirsty roots, hanging from the roof. */
    static void droop(Geo g, Random q) {
        int n = 3 + q.nextInt(4);
        for (int i = 0; i < n; i++) {
            double x = r(q, -.4, .4), z = r(q, -.4, .4), l = r(q, .8, 3.8), bx = r(q, -.3, .3), bz = r(q, -.3, .3);
            boolean wire = q.nextInt(3) == 0;
            g.skin(wire ? CABLE : BARK, wire ? 0x909090 : shade(0x9A8A6C, r(q, .7, 1.1))).bend(0, .10);
            g.tube(Geo.curve(9, new double[]{x, .3, z, wire ? .03 : .06}, new double[]{x + bx, -l * .4, z + bz, wire ? .03 : .04}, new double[]{x + bx * .4, -l * .8, z + bz * .5, .025}, new double[]{x + bx * 1.6, -l, z + bz * 1.6, .01}), 5);
            for (int j = 0; j < 3; j++) if (!wire) {
                g.push();
                g.at().move(x + bx * .8, -l * (.3 + j * .2), z + bz * .8).y(q.nextDouble() * 6.3).x(r(q, .6, 1.3));
                g.skin(LEAF, shade(q.nextInt(3) == 0 ? 0x8A7444 : green(q), .8)).bend(.05, .16).leaf(r(q, .2, .45), .16, LANCE, 3, .8, .1);
                g.pop();
            }
        }
        g.bend(0, 0);
    }

    static void litter(Geo g, Random q) {
        int[] c = {0x7A5C38, 0x8C7444, 0x5C4830, 0x6E6A40};
        for (int i = 0; i < 13; i++) {
            g.push();
            g.at().move(r(q, -.8, .8), r(q, .12, .17), r(q, -.8, .8)).y(q.nextDouble() * 6.3).x(r(q, -.18, .08));
            g.skin(LEAF, shade(c[q.nextInt(4)], r(q, .7, 1.1))).leaf(r(q, .16, .36), .18, OVAL, 3, r(q, -.7, .7), .2);
            g.pop();
        }
    }

    /** Old enough to have been walked round for years, with somebody's wiring laid along it. */
    static void root(Geo g, Random q, double[][] path) {
        double[][] a = Geo.curve(path.length * 2, path);
        g.skin(BARK, 0xD8C4A4).tube(a, 11);
        for (int k = 0; k < 2; k++) {
            double ph = q.nextDouble() * 6;
            double[][] v = new double[a.length][];
            for (int i = 0; i < a.length; i++) {
                double[] c = a[i], d = a[Math.min(a.length - 1, i + 1)], b = a[Math.max(0, i - 1)];
                double dx = d[0] - b[0], dz = d[2] - b[2], l = Math.hypot(dx, dz) + 1e-6, w = ph + i * .22, r = c[3] * 1.05;
                v[i] = new double[]{c[0] - dz / l * Math.cos(w) * r, c[1] + Math.abs(Math.sin(w)) * r, c[2] + dx / l * Math.cos(w) * r, k == 0 ? c[3] * .30 : .030};
            }
            g.skin(k == 0 ? BARK : HONEY, k == 0 ? 0xB8B480 : 0x8C6840).glow(k == 0 ? 0 : .05).tube(v, 6);
        }
        for (int i = 3; i < a.length - 2; i += 2) {
            if (q.nextInt(3) == 0) continue;
            double[] c = a[i];
            double s = q.nextDouble() * 6.3;
            g.push();
            g.at().move(c[0] + Math.cos(s) * c[3] * .8, c[1] + c[3] * .5, c[2] + Math.sin(s) * c[3] * .8).y(Math.PI / 2 - s).x(-r(q, .2, 1.0));
            g.skin(LEAF, green(q)).bend(.02, .15).leaf(r(q, .25, .55), .22, HEART, 3, 1.2, .2);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** A shop front with its lights still on. Faces +z, standing on its sill. */
    static void vitrine(Geo g, Random q, boolean dead) {
        double w = 2.05, h = 3.3;
        int n = 26, warm = dead ? 0x2C3230 : q.nextInt(4) == 0 ? 0x9CB8A8 : 0xD0A468;
        // The far wall of whatever is in there, brightest low down in the middle.
        for (int row = 0; row < 7; row++) {
            double y0 = h * row / 7, y1 = h * (row + 1) / 7;
            double w0 = wide(y0, w, h), w1 = wide(y1, w, h);
            g.skin(dead ? GLASS : GLOW, shade(warm, 1.05 - row * .115)).glow(dead ? 0 : .30 - row * .030);
            int f = g.point(-w0, y0, .02, 0, 0, 1, 0, 1 - y0 / h, 0);
            g.point(w0, y0, .02, 0, 0, 1, 1, 1 - y0 / h, 0);
            g.point(w1, y1, .02, 0, 0, 1, 1, 1 - y1 / h, 0);
            g.point(-w1, y1, .02, 0, 0, 1, 0, 1 - y1 / h, 0);
            g.quad(f, f + 1, f + 2, f + 3);
        }
        double[][] rim = new double[n + 1][], lip = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n, a = Math.PI * (t * 1.0), x, y;
            if (t < .25) {
                x = w;
                y = (h - w * .75) * t * 4;
            } else if (t > .75) {
                x = -w;
                y = (h - w * .75) * (1 - t) * 4;
            } else {
                a = (t - .25) * 2 * Math.PI;
                x = Math.cos(a) * w;
                y = h - w * .75 + Math.sin(a) * w * .75;
            }
            rim[i] = new double[]{x * 1.05, y + (y > h - w ? .09 : 0), .16, .17};
            lip[i] = new double[]{x * .96, y, .30, .06};
        }
        g.skin(CERAMIC, 0x9C9486).tube(rim, 8);
        g.skin(COPPER, 0xB4A494).tube(lip, 6);
        // Glazing bars that branch the way the veins in a leaf do.
        g.tube(new double[][]{{0, 0, .28, .06}, {0, h * .5, .30, .045}, {0, h * .98, .28, .03}}, 6);
        for (int k = 0; k < 4; k++) for (int s = -1; s <= 1; s += 2) {
            double y = h * (.10 + k * .20), e = y + .75, x = wide(Math.min(h * .97, e), w, h);
            g.tube(new double[][]{{0, y, .29, .038}, {s * x * .5, y + .30, .30, .03}, {s * x * .97, Math.min(h * .97, e), .28, .022}}, 5);
        }
        int who = q.nextInt(4);
        if (who == 0) {
            // A tenant. They have been standing there for some time.
            double x = r(q, -.8, .8);
            g.push();
            g.at().move(x, 0, .13).scale(1, 1, .35);
            g.skin(DARK, 0x201814);
            g.lathe(new double[][]{{.46, 0}, {.30, .25}, {.22, .8}, {.30, 1.25}, {.36, 1.55}, {.20, 1.72}, {.09, 1.78}, {.09, 1.86}}, 10);
            g.push();
            g.at().move(0, 2.03, 0);
            g.ball(.19, .24, .19, 10);
            g.pop();
            for (int i = 0; i < 7; i++) g.tube(new double[][]{{0, 2.15, 0, .035}, {(i - 3) * .16, 2.5, 0, .03}, {(i - 3) * .27, 2.62 + (i % 2) * .4, 0, .012}}, 4);
            for (int s = -1; s <= 1; s += 2) g.tube(new double[][]{{s * .30, 1.5, 0, .08}, {s * .44, 1.05, 0, .06}, {s * .62, .75 + s * .5, .2, .045}, {s * .74, .55 + s * .9, .3, .02}}, 5);
            g.pop();
        } else for (int i = 0; i < 9; i++) {
            // Stock, gone to seed.
            g.push();
            g.at().move(r(q, -1.6, 1.6), 0, .14).z(r(q, -.35, .35)).x(-Math.PI / 2 + .06);
            g.skin(who == 1 ? LEAF : BLADE, 0x28381C).leaf(r(q, .8, 2.3), r(q, .3, .7), who == 1 ? OVAL : LANCE, 5, .25, .05);
            g.pop();
        }
    }

    private static double wide(double y, double w, double h) {
        double k = (y - (h - w * .75)) / (w * .75);
        return k <= 0 ? w : w * Math.sqrt(Math.max(0, 1 - k * k));
    }

    /** Sap in glass, clamped to a wall. */
    static void pipe(Geo g, Random q, double x0, double y0, double z0, double x1, double y1, double z1, double size) {
        int n = (int) Math.max(2, Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)) * 1.2);
        double[][] k = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            k[i] = new double[]{x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, .10 * size};
        }
        g.skin(RUST, 0x9C8068).glow(0).tube(k, 10);
        for (int i = 0; i <= n; i += 2) {
            g.push();
            g.at().move(k[i][0], k[i][1], k[i][2]);
            double rr = .10 * size;
            g.skin(COPPER, 0xB4A494).lathe(new double[][]{{rr, -.14}, {rr + .06, -.10}, {rr + .06, .10}, {rr, .14}}, 9);
            g.pop();
        }
    }

    /** One great solar leaf on a jointed arm, as wide as a room is high. Faces +z. */
    static void sail(Geo g, Random q) {
        double len = r(q, 4.4, 5.6);
        g.skin(CERAMIC, 0xA09888).ball(.38, .38, .38, 9);
        g.push();
        g.at().x(-.95);
        g.skin(COPPER, 0xB4A494).tube(new double[][]{{0, 0, 0, .15}, {0, .1, .8, .11}, {0, 0, 1.6, .13}}, 7);
        g.at().move(0, 0, 1.5).x(.75);
        g.skin(SOLAR, 0xFFFFFF).bend(.0, .06).leaf(len, len * .52, OVAL, 10, .55, .12);
        g.at().move(0, -.05, 0);
        g.skin(COPPER, 0xB4A494).bend(0, .05).tube(new double[][]{{0, 0, 0, .10}, {0, -.05, len * .35, .07}, {0, -.30, len * .7, .03}}, 5);
        g.pop();
    }

    static void curtain(Geo g, Random q) {
        for (int i = 0; i < 9; i++) {
            double x = (i - 4) * .30 + r(q, -.1, .1), z = r(q, -.15, .15), l = r(q, 1.6, 3.4);
            int c = green(q), n = (int) (l * 5);
            g.skin(STEM, c).bend(0, .4).tube(new double[][]{{x, 0, z, .022}, {x + .05, -l * .5, z, .018}, {x, -l, z, .012}}, 4);
            for (int j = 1; j < n; j++) {
                g.push();
                g.at().move(x, -l * j / n, z).y(j * 2.4).x(.5);
                g.skin(LEAF, shade(c, r(q, .9, 1.25))).bend(.4 * j / n, .4 * j / n + .08).leaf(.22, .13, OVAL, 2, .5, .2);
                g.pop();
            }
            if (i % 3 == 1) {
                g.push();
                g.at().move(x, -l, z).x(Math.PI);
                petals(g, 5, .14, .10, -.9, BLOOMS[q.nextInt(BLOOMS.length)], .15, .4);
                g.pop();
            }
        }
    }
}
