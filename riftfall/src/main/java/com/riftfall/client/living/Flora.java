package com.riftfall.client.living;

import com.riftfall.core.Prop;

import java.util.Random;

import static com.riftfall.client.living.Geo.*;

/** Builds everything in a room that only bends. Runs away from the main thread. */
final class Flora {
    static final int[] GREENS = {0x76A850, 0x5E964A, 0x92B04E, 0x4C8E56, 0xA2B054};
    static final int[] BLOOMS = {0xB4644C, 0xC08A4C, 0xC8BC94};
    /** What was left over when the red was handed out: faded cloth, for awnings. */
    private static final int[][] CLOTHS = {{0x7E9C8C, 0xC8C4A8}, {0xA88C54, 0xC8C4A8}, {0x5E7E86, 0xC0BEA4}};

    private Flora() {}

    private static double r(Random q, double a, double b) {
        return a + q.nextDouble() * (b - a);
    }

    static int green(Random q) {
        return shade(GREENS[q.nextInt(GREENS.length)], .86 + q.nextDouble() * .24);
    }

    static int shade(int rgb, double k) {
        int o = 0;
        for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) Math.min(255, (rgb >> s & 255) * k);
        return o;
    }

    /** x, y, z is where it goes in the space being built. */
    static void grow(Geo g, Prop p, double x, double y, double z) {
        if (Tank.grow(g, p, x, y, z)) return;
        Random q = new Random(p.seed * 7919L + p.sort.ordinal());
        g.push();
        g.hang(0).bend(0, 0);
        // What runs from place to place has no size or facing of its own.
        boolean runs = p.path != null || p.sort == Prop.Sort.CABLE || p.sort == Prop.Sort.RAIL || p.sort == Prop.Sort.BEAM || p.sort == Prop.Sort.WASHING;
        if (p.path != null) g.at().move(x - p.x, y - p.y, z - p.z);
        else if (runs) g.at().move(x, y, z);
        else {
            g.at().move(x, y, z).y(Math.toRadians(-p.yaw));
            if (p.sort.wall) g.hang(p.sort == Prop.Sort.VITRINE ? 0 : .9);
            g.at().scale(p.size);
        }
        double tx = p.tx - p.x, ty = p.ty - p.y, tz = p.tz - p.z;
        switch (p.sort) {
            case FERN: fern(g, q); break;
            case GRASS: g.skin(GRASS, green(q)).bend(0, .45).tuft(q.nextInt(4)); break;
            case BLOOM: g.skin(FLOWER, 0xC8D0A0).bend(0, .45).tuft(q.nextInt(4)); break;
            case IVY: ivy(g, q); break;
            case SHRUB: shrub(g, q, 6); break;
            case CABLE: cable(g, q, tx, ty, tz, p.size); break;
            case RAIL: rail(g, tx, tz); break;
            case BEAM: beam(g, q, tx, ty, tz); break;
            case PLANTER: planter(g, q, p.dead); break;
            case BENCH: bench(g, q); break;
            case TABLE: table(g, q, p.dead); break;
            case CRATES: crates(g, q); break;
            case WINDOW: window(g, q, p.dead); break;
            case VITRINE: vitrine(g, q, p.dead); break;
            case SCONCE: sconce(g, q, p.dead); break;
            case NOTICE: notice(g, q); break;
            case PIPE: pipe(g, q, ty); break;
            case ROOT: root(g, q, p.path); break;
            case RUBBLE: rubble(g, q); break;
            case FALLEN: fallen(g, q); break;
            case DROOP: droop(g, q); break;
            case LITTER: litter(g, q); break;
            case SPRIG: sprig(g, q); break;
            case LIMB: g.skin(ROOT, 0).chest(p.tx + x - p.x, p.tz + z - p.z, .8).tube(p.path, 6).chest(0, 0, 0); break;
            case VESSEL: g.chest(p.tx + x - p.x, p.tz + z - p.z, p.ty); vessel(g, q, p.path); g.chest(0, 0, 0); break;
            case FROND: frond(g, q); break;
            case SHELF: shelf(g, q); break;
            case SLAB: slab(g, q); break;
            case VINES: vines(g, q); break;
            case DISPLAY: case TRADE: case STALL: case WASHING: Street.grow(g, q, p, tx, ty, tz); break;
            case SHELVES: case COUNTER: case SHOPPER: case PRICE: case LOCKER: case LEFT_BEHIND: case LADDER: Stores.grow(g, q, p, ty); break;
            case LIGHTS: Sunward.lights(g, q, ty); break;
            case CORN: case BULBS: case MARROW: case CANES: case CHANNEL: Crops.grow(g, q, p); break;
            case TURF: case CUT: case MEMBER: case TOPIARY: case TURF_ROLLS: case WOODS: Green.grow(g, q, p); break;
            case FITTING: Mess.grow(g, q, p); break;
            default: Timber.grow(g, q, p, x, z);
        }
        g.hang(0).bend(0, 0);
        g.pop();
    }

    // ---- what grows

    static void fern(Geo g, Random q) {
        int n = 6 + q.nextInt(3), c = green(q);
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().y(Math.PI * 2 * i / n + r(q, -.2, .2)).x(-r(q, .85, 1.25));
            g.skin(FERN, shade(c, r(q, .85, 1.15))).bend(0, .45).leaf(r(q, .9, 1.35), .6, STRAP, 5, r(q, 1.5, 2.2), 0);
            g.pop();
        }
    }

    /** Faces +z off a wall, and hangs down from where it is put, a block at a time. */
    static void ivy(Geo g, Random q) {
        int c = green(q);
        for (int i = -1; i <= 1; i++) {
            int n = i == 0 ? 2 + q.nextInt(3) : q.nextInt(3);
            for (int k = 0; k < n; k++) {
                g.push();
                g.at().move(i, -k - 1, (1 + (k + i & 1)) / 16.);
                g.skin(IVY, shade(c, 1.05 - k * .07)).bend(k * .02, k * .02).card(q.nextInt(4));
                g.pop();
            }
        }
    }

    /** Clipped once, and not since. r is in pixels. */
    static void shrub(Geo g, Random q, int r) {
        g.skin(MOSS, 0).bend(0, .06);
        g.px(-r + 1, 1, -r + 1, r - 1, r * 2 - 2, r - 1);
        g.px(-r, 3, -r + 2, r, r * 2 - 4, r - 2);
        g.px(-r + 2, 3, -r, r - 2, r * 2 - 4, r);
        g.px(-r + 3, r * 2 - 2, -r + 2, r - 2, r * 2, r - 3);
        int c = green(q);
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4;
            g.push();
            g.at().move(Math.cos(a) * r * .05, r * (.05 + (i % 3) * .028), Math.sin(a) * r * .05).y(Math.PI / 2 - a).x(-r(q, .2, .9));
            g.skin(LEAF, shade(c, r(q, .9, 1.2))).bend(.05, .2).leaf(r(q, .3, .5), .2, OVAL, 2, 1, 0);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Hangs between two points: half wire, half vine. */
    static void cable(Geo g, Random q, double x, double y, double z, double size) {
        double len = Math.sqrt(x * x + y * y + z * z), sag = Math.min(2.2, len * .09);
        int n = (int) Math.max(4, len / 1.2);
        double[][] k = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            k[i] = new double[]{x * t, y * t - Math.sin(Math.PI * t) * sag, z * t, .06 * size};
        }
        g.skin(q.nextInt(3) == 0 ? ROOT : CABLE, 0).bend(.03, .03).tube(k, 4);
        int c = green(q);
        for (int i = 1; i < n; i++) {
            if (q.nextInt(3) == 0) continue;
            g.push();
            g.at().move(k[i][0], k[i][1] - .9, k[i][2]).y(Math.atan2(x, z) + Math.PI / 2);
            g.skin(IVY, shade(c, r(q, .85, 1.1))).bend(.12, .04).card(q.nextInt(4));
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Sap under the bark, seen where the bark has split: wide here and narrow there, in a dark crack, and healed over in places. */
    static void vessel(Geo g, Random q, double[][] path) {
        double a = q.nextDouble() * 6, near = 0;
        double[][] w = new double[path.length][];
        for (int i = 0; i < w.length; i++) {
            double[] p = path[i];
            w[i] = new double[]{p[0], p[1], p[2], p[3] * Math.max(.5, 1 + .75 * Math.sin(i * .8 + a) + .3 * Math.sin(i * 2.3))};
        }
        g.skin(SAP, 0).tube(w, 4);
        for (int i = 1; i < w.length - 1; i++) {
            double[] p = path[i], n = path[i + 1];
            near -= Math.hypot(Math.hypot(n[0] - p[0], n[2] - p[2]), n[1] - p[1]);
            if (near > 0) continue;
            near = r(q, .5, 1.6);
            // A bridge of bark across it.
            double l = r(q, .08, .22), dx = n[0] - p[0], dy = n[1] - p[1], dz = n[2] - p[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
            g.skin(ROOT, 0).tube(new double[][]{{p[0], p[1], p[2], p[3] * 1.9}, {p[0] + dx / d * l, p[1] + dy / d * l, p[2] + dz / d * l, p[3] * 1.9}}, 4);
        }
    }

    static void root(Geo g, Random q, double[][] path) {
        g.skin(ROOT, 0).tube(path, 4);
        int c = green(q);
        for (int i = 3; i < path.length - 6; i++) {
            double[] p = path[i], n = path[i + 1];
            double dx = n[0] - p[0], dz = n[2] - p[2], l = Math.hypot(dx, dz) + 1e-6, s = q.nextBoolean() ? 1 : -1;
            int k = q.nextInt(path.length / 4);
            if (k < 2) {
                // A thinner one goes off on its own.
                double a = Math.atan2(dz, dx) + s * r(q, .5, .9), t = p[3] * .6, y0 = p[1] - p[3] * .3;
                double[][] w = new double[6][];
                for (int j = 0; j < 6; j++) {
                    w[j] = new double[]{j == 0 ? p[0] : w[j - 1][0] + Math.cos(a) * .27, y0 - j * j * .016, j == 0 ? p[2] : w[j - 1][2] + Math.sin(a) * .27, t * (1 - j * .14)};
                    a += s * r(q, -.1, .4);
                }
                g.skin(ROOT, 0).tube(w, 4);
            } else if (k == 2) {
                g.push();
                g.at().move(p[0] - dz / l * p[3] * s, p[1], p[2] + dx / l * p[3] * s).y(q.nextDouble() * 6.3);
                g.skin(GRASS, c).bend(0, .3).tuft(q.nextInt(4));
                g.pop();
                g.bend(0, 0);
            }
        }
    }

    /** Roots that have come through a roof looking for the floor. */
    static void droop(Geo g, Random q) {
        int n = 2 + q.nextInt(2);
        for (int i = 0; i < n; i++) {
            double x = Math.round(r(q, -8, 8)) / 16., z = Math.round(r(q, -8, 8)) / 16., l = r(q, .8, 3), s = r(q, -.25, .25);
            boolean wire = q.nextInt(4) == 0;
            g.skin(wire ? CABLE : ROOT, 0).bend(0, .12).tube(new double[][]{{x, .3, z, wire ? .04 : .09}, {x + s, -l * .45, z, wire ? .04 : .06}, {x + s * .4, -l, z + s, .03}}, 4);
        }
        g.push();
        g.at().move(0, -.95, 0).y(q.nextDouble() * 3);
        g.skin(IVY, green(q)).bend(.1, 0).tuft(q.nextInt(4));
        g.pop();
        g.bend(0, 0);
    }

    /** Out of a wall, along +z. */
    static void sprig(Geo g, Random q) {
        int n = 2 + q.nextInt(2), c = green(q);
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().move(r(q, -.35, .35), r(q, -.35, .35), -.08).y(r(q, -.9, .9)).x(r(q, -.7, .5));
            g.skin(LEAF, shade(c, r(q, .8, 1.25))).bend(.02, .22).leaf(r(q, .9, 1.7), r(q, .45, .8), q.nextInt(3) == 0 ? HEART : OVAL, 3, r(q, .5, 1.6), .15);
            g.pop();
        }
        g.bend(0, 0);
    }

    /** Down from a ceiling, moving more the further down they get. Some of them carry light. */
    static void vines(Geo g, Random q) {
        int n = 1 + q.nextInt(4), c = green(q);
        double a = q.nextDouble() * 3, x = r(q, -.3, .3), z = r(q, -.3, .3);
        for (int k = 0; k < n; k++) {
            g.push();
            g.at().move(x, -k, z).y(a).x(Math.PI);
            g.skin(IVY, shade(c, 1.1 - k * .06)).bend(k * .13, (k + 1) * .13).tuft(q.nextInt(4));
            g.pop();
        }
        if (q.nextInt(5) == 0) {
            double b = n * .13;
            g.skin(STEM, c).bend(b, b).block(x - .03, -n - .25, z - .03, x + .03, -n + .1, z + .03);
            g.skin(GLOW, 0).glow(.9).block(x - .125, -n - .56, z - .125, x + .125, -n - .25, z + .125);
            g.skin(LEAF, c).block(x - .16, -n - .27, z - .16, x + .16, -n - .2, z + .16);
        }
        g.bend(0, 0);
    }

    static void litter(Geo g, Random q) {
        int[] c = {0x9A7A4E, 0xA08C54, 0x7C6442, 0x848A54};
        g.push();
        g.at().move(0, .02 + q.nextInt(4) * .004, 0).y(q.nextInt(4) * Math.PI / 2).x(-Math.PI / 2).move(0, -.5, 0);
        g.skin(LITTER, c[q.nextInt(4)]).card(q.nextInt(4));
        g.pop();
    }

    // ---- what was put there. Pixels from here on.

    static void planter(Geo g, Random q, boolean dead) {
        g.skin(CERAMIC, 0).px(-7, 0, -7, 7, 9, 7);
        g.skin(COPPER, 0).px(-8, 9, -8, 8, 11, 8).px(-8, 0, -8, -6, 2, -6).px(6, 0, -8, 8, 2, -6).px(-8, 0, 6, -6, 2, 8).px(6, 0, 6, 8, 2, 8);
        g.skin(MOSS, 0).px(-6, 11, -6, 6, 12, 6);
        g.push();
        g.at().move(0, .74, 0);
        if (dead) for (int i = 0; i < 4; i++) g.skin(ROOT, 0).tube(new double[][]{{0, 0, 0, .06}, {Math.cos(i * 1.6) * .2, .5, Math.sin(i * 1.6) * .2, .05}, {Math.cos(i * 1.6 + .5) * .45, .8 + i * .1, Math.sin(i * 1.6 + .5) * .45, .03}}, 4);
        else if (q.nextInt(3) == 0) fern(g, q);
        else shrub(g, q, 6);
        g.pop();
    }

    static void bench(Geo g, Random q) {
        for (int s = -1; s <= 1; s += 2) g.skin(CERAMIC, 0).px(s * 13 - 2, 0, -5, s * 13 + 2, 7, 5).skin(COPPER, 0).px(s * 13 - 3, 7, -6, s * 13 + 3, 8, 6);
        int gone = q.nextInt(6);
        g.skin(WOOD, 0);
        for (int i = 0; i < 3; i++) if (i != gone) g.px(-18, 8, -6 + i * 4, 18, 10, -3 + i * 4);
    }

    /** A café table, and whatever was on it. */
    static void table(Geo g, Random q, boolean over) {
        g.push();
        if (over) g.at().move(.2, .52, 0).z(1.45).move(0, -.5, 0);
        g.skin(COPPER, 0).px(-1, 1, -1, 1, 12, 1).px(-4, 0, -4, 4, 1, 4);
        g.skin(CERAMIC, 0).px(-9, 12, -7, 9, 14, 7).px(-7, 12, -9, 7, 14, -7).px(-7, 12, 7, 7, 14, 9);
        if (!over) {
            g.skin(COPPER, 0).px(2, 14, 1, 5, 17, 4);
            g.skin(CERAMIC, 0).px(-5, 14, -4, -1, 15, 0);
            if (q.nextBoolean()) {
                g.push();
                g.at().move(-.19, .92, -.12);
                g.skin(FLOWER, 0xC8D0A0).bend(0, .2).tuft(q.nextInt(4));
                g.pop();
                g.bend(0, 0);
            }
        }
        g.pop();
        for (int i = 0; i < 2; i++) {
            g.push();
            g.at().y(q.nextInt(4) * Math.PI / 2 + i * Math.PI).move(0, 0, 1.05 + r(q, 0, .2));
            if (over && i == 0) g.at().move(0, .3, 0).x(Math.PI / 2).move(0, -.3, 0);
            g.skin(WOOD, 0).px(-4, 8, -4, 4, 10, 4);
            g.skin(COPPER, 0).px(-4, 0, -4, -3, 8, -3).px(3, 0, -4, 4, 8, -3).px(-4, 0, 3, -3, 8, 4).px(3, 0, 3, 4, 8, 4);
            g.pop();
        }
    }

    static void crates(Geo g, Random q) {
        int n = 1 + q.nextInt(3);
        for (int i = 0; i < n; i++) {
            g.push();
            g.at().move(i == 1 ? 1 : 0, i == 2 ? .75 : 0, i == 1 ? .1 : 0).y((q.nextInt(5) - 2) * .12);
            g.skin(WOOD, 0).px(-6, 1, -6, 6, 11, 6);
            g.skin(WOOD, 0).px(-7, 0, -7, -5, 12, -5).px(5, 0, -7, 7, 12, -5).px(-7, 0, 5, -5, 12, 7).px(5, 0, 5, 7, 12, 7);
            if (i != 0 || n < 3) {
                g.at().move(0, .7, 0);
                g.skin(LEAF, green(q)).bend(0, .1);
                for (int k = 0; k < 5; k++) {
                    g.push();
                    g.at().y(k * 1.26).x(-.7);
                    g.leaf(.5, .22, OVAL, 2, 1, 0);
                    g.pop();
                }
                g.bend(0, 0);
            }
            g.pop();
        }
    }

    /** A pair of upstairs lights, two blocks wide and three high. Faces +z, with its lower left corner a block to the left. */
    static void window(Geo g, Random q, boolean dark) {
        g.skin(dark ? PANE_DARK : PANE, 0xFFFFFF);
        for (int i = 0; i < 2; i++) g.sheet(i - 1 + (i == 0 ? .125 : -.06), .12, .10, .94, 2.75, i * 16, 0, i * 16 + 15, 32);
        g.skin(COPPER, 0).px(-1, 0, 1, 1, 46, 3).px(-14, 28, 1, 14, 30, 3);
        g.skin(CERAMIC, 0).px(-20, -3, 0, 20, 0, 5).px(-18, 0, 0, -15, 46, 2);
        // The wood that grew the glass has never stopped, and has closed over the rest of the frame.
        double j = r(q, -.08, .08);
        g.skin(ROOT, 0).tube(new double[][]{{-1.25, -.5, .1, .09}, {-1.10, .4, .14, .15}, {-1.0 + j, 1.6, .12, .12}, {-.92, 2.5, .14, .15}, {-.45, 2.98, .16, .19}, {.2, 3.05 + j, .16, .17}, {.78, 2.8, .14, .17}, {1.02, 2.1, .14, .13}, {1.0 - j, 1.0, .12, .13}, {1.12, .1, .14, .17}, {1.5, -.35, .1, .08}}, 4);
        g.tube(new double[][]{{-.92, 2.5, .10, .08}, {-.5, 2.2, .12, .05}, {-.28, 1.75, .10, .025}}, 4);
        g.tube(new double[][]{{1.05, .6, .10, .08}, {.62, .5, .12, .05}, {.3, .15, .10, .025}}, 4);
        if (q.nextInt(3) == 0) {
            g.push();
            g.at().move(r(q, -.7, .7), -.2, .3);
            g.skin(IVY, green(q)).bend(0, .1);
            g.at().move(0, -.9, 0);
            g.card(q.nextInt(4));
            g.pop();
            g.bend(0, 0);
        }
    }

    /** A shop front, five blocks wide and four high, set a block back into the wall. Faces +z, with its foot at the origin. */
    static void vitrine(Geo g, Random q, boolean dead) {
        g.skin(CERAMIC, 0).px(-40, 0, -14, 40, 12, 1);
        g.skin(COPPER, 0).px(-40, 12, -14, 40, 14, 3);
        g.skin(dead ? PANE_DARK : PANE, 0xFFFFFF);
        int smashed = dead ? q.nextInt(8) : 9;
        for (int i = 0; i < 4; i++) {
            double x = -37 + i * 19;
            if (i == smashed) g.skin(DARK, 0).sheet(x / 16, 14 / 16., -11 / 16., 17 / 16., 2, 0, 0, 17, 32).skin(PANE_DARK, 0xFFFFFF);
            else g.sheet(x / 16, 14 / 16., -8 / 16., 17 / 16., 2, (i & 1) * 15, 0, (i & 1) * 15 + 17, 32);
        }
        for (int i = 0; i < 5; i++) g.skin(COPPER, 0).px(-40 + i * 19.25, 14, -9, -37 + i * 19.25, 46, -5);
        g.px(-40, 46, -9, 40, 48, -4);
        g.skin(CERAMIC, 0).px(-40, 48, -14, 40, 64, 0);
        // The name over the door.
        g.skin(SIGN, 0xFFFFFF).sheet(-28 / 16., 48 / 16., 1 / 16., 1.75, 1, 2, 0, 30, 16).sheet(0, 48 / 16., 1 / 16., 1.75, 1, 2, 16, 30, 32);
        g.skin(COPPER, 0).px(-29, 48, 0, -28, 64, 2).px(28, 48, 0, 29, 64, 2);
        int[] cloth = CLOTHS[q.nextInt(CLOTHS.length)];
        int torn = q.nextInt(14);
        for (int i = 0; i < 10; i++) {
            // Whole strips of it have rotted through.
            if (dead && (i == torn || i == torn + 1)) continue;
            g.push();
            g.at().move((-36 + i * 8) / 16., 48 / 16., 0).x(.62);
            g.skin(CLOTH, cloth[i & 1]).bend(0, .02).px(-4, -1, 0, 4, 0, 20).px(-4, -5, 19, 4, 0, 20);
            g.pop();
        }
        g.bend(0, 0);
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move(r(q, -2.1, 2.1), .87, -.1);
            g.skin(GRASS, green(q)).bend(0, .2).tuft(q.nextInt(4));
            g.pop();
        }
        g.bend(0, 0);
    }

    /** A lamp in flower, on a bracket. */
    static void sconce(Geo g, Random q, boolean dead) {
        g.skin(COPPER, 0).px(-2, -4, 0, 2, 5, 1).px(-1, 2, 1, 1, 4, 5).px(-3, 3, 3, 3, 5, 9);
        g.skin(dead ? GLASS : GLOW, 0xFFFFFF).glow(dead ? 0 : 1).px(-2, -4, 4, 2, 3, 8);
        g.skin(PETAL, 0xC08850).glow(dead ? 0 : .25);
        for (int i = 0; i < 4; i++) {
            g.push();
            g.at().move(0, .2, 6 / 16.).y(i * Math.PI / 2).x(1.05);
            g.leaf(.42, .26, OVAL, 2, -.5, 0);
            g.pop();
        }
        g.skin(STEM, green(q)).px(-1, 5, 5, 1, 7, 7);
    }

    static void notice(Geo g, Random q) {
        g.skin(COPPER, 0).px(-15, -9, 0, 15, 9, 1);
        g.skin(SIGN, 0xFFFFFF).sheet(-14 / 16., -.5, 1.2 / 16, 1.75, 1, 2, q.nextInt(2) * 16, 30, 16 + q.nextInt(1));
    }

    /** Up a wall, clamped every couple of blocks. */
    static void pipe(Geo g, Random q, double h) {
        double m = h * r(q, .4, .55);
        // Pipe, as far as the third clamp or so. Then it is not pipe, though it still goes to the same place.
        g.skin(RUST, 0).block(-.125, 0, .06, .125, m, .31);
        g.skin(COPPER, 0);
        for (double y = .6; y < m - .2; y += 1.4) g.block(-3 / 16., y, 0, 3 / 16., y + .19, 6 / 16.);
        for (int i = 0; i < 3; i++) {
            g.push();
            g.at().move((i - 1) * .11, m, .2).z((1 - i) * .35).x(-.2);
            g.block(-.05, -.1, -.03, .05, .3, .03);
            g.pop();
        }
        g.skin(ROOT, 0).tube(new double[][]{{0, m - .1, .18, .10}, {.02, m + .3, .20, .20}, {-.08, m + 1, .20, .15}, {.10, m + (h - m) * .6, .18, .17}, {0, h, .1, .22}}, 4);
        g.skin(SAP, 0).tube(new double[][]{{0, m + .1, .36, .035}, {.02, m + .4, .40, .035}, {-.08, m + 1, .36, .035}, {.10, m + (h - m) * .6, .36, .035}, {0, h, .33, .035}}, 4);
        if (q.nextInt(3) == 0) {
            g.push();
            g.at().move(.1, h * .5, .3);
            g.skin(IVY, green(q)).card(q.nextInt(4));
            g.pop();
        }
    }

    static void rail(Geo g, double x, double z) {
        double len = Math.hypot(x, z);
        g.at().y(Math.atan2(x, z) - Math.PI / 2);
        int n = Math.max(1, (int) Math.round(len / 2));
        g.skin(COPPER, 0);
        for (int i = 0; i <= n; i++) {
            double a = len * i / n;
            g.block(a - .07, 0, -.06, a + .07, .94, .07);
        }
        g.block(0, .94, -.09, len, 1.06, .1).block(0, .45, -.03, len, .54, .04);
    }

    /** A rib of the roof that has come loose at one end. */
    static void beam(Geo g, Random q, double x, double y, double z) {
        // Made, not grown, and the only thing in here that is straight.
        g.skin(SLATE, 0).tube(new double[][]{{0, 0, 0, .26}, {x, y, z, .26}}, 4);
        g.skin(COPPER, 0).tube(new double[][]{{x * .3, y * .3, z * .3, .42}, {x * .34, y * .34, z * .34, .42}}, 4);
        g.tube(new double[][]{{x * .7, y * .7, z * .7, .42}, {x * .74, y * .74, z * .74, .42}}, 4);
        for (int i = 1; i < 5; i++) {
            g.push();
            g.at().move(x * i / 5, y * i / 5 - 1.1, z * i / 5).y(Math.atan2(x, z) + Math.PI / 2);
            g.skin(IVY, green(q)).bend(.1, 0).card(q.nextInt(4));
            g.pop();
        }
        g.bend(0, 0);
    }

    /** One leaf, on a stalk as thick as an arm. Underneath it is another colour, and that is not a plant's. */
    static void frond(Geo g, Random q) {
        double h = r(q, 1.0, 2.0), l = r(q, 2.4, 3.3), w = r(q, 1.45, 1.9);
        int c = green(q);
        g.at().x(-.12);
        g.skin(STEM, shade(c, .9)).bend(0, .05).tube(curve(6, new double[]{0, -.1, 0, .11}, new double[]{0, h * .6, .10, .09}, new double[]{0, h, .45, .07}), 4);
        g.at().move(0, h - .02, .40).x(-r(q, .30, .55));
        g.skin(FROND, c).bend(.05, .16).leaf(l, w, HEART, 9, r(q, 1.1, 1.7), .20);
        g.at().move(0, -.06, 0);
        g.skin(FLESH, 0).leaf(l * .97, w * .9, HEART, 9, r(q, 1.1, 1.7), .20);
        g.bend(0, 0);
    }

    /** Bracket fungus, off a wall or a trunk. */
    static void shelf(Geo g, Random q) {
        double y = 0;
        int n = 2 + q.nextInt(3), big = q.nextInt(2);
        for (int i = 0; i < n; i++) {
            // One of them has done better than the rest.
            int w = i == big ? 8 + q.nextInt(3) : 3 + q.nextInt(4), d = w - q.nextInt(2);
            double x = q.nextInt(7) - 3 + (i == big ? 0 : q.nextBoolean() ? 4 : -4);
            // Round at the rim, and thinner the further out: a row at a time, two pixels deep.
            for (int z = 0; z < d; z += 2) {
                double half = Math.max(1, Math.round(w * Math.sqrt(1 - Math.pow((z + .6) / d, 2)))), thick = z == 0 ? 3 : z < d * .5 ? 2 : 1;
                g.skin(SHELF, 0).px(x - half, y, z == 0 ? -3 : z, x + half, y + thick, Math.min(d, z + 2));
                if (z + 2 < d) g.skin(FLESH, 0).px(x - half + 1, y - 1, z == 0 ? -3 : z, x + half - 1, y, z + 2);
            }
            y += 4 + q.nextInt(4) + (i == big ? 2 : 0);
        }
    }

    /** A paving slab with something under it. */
    static void slab(Geo g, Random q) {
        g.skin(DARK, 0).px(-10, 0, -9, 10, .4, 9);
        g.push();
        g.at().move(-.6, .02, 0).z(r(q, .14, .30)).x(r(q, -.08, .08)).move(.6, 0, 0);
        g.skin(CERAMIC, 0).px(-10, 0, -9, 10, 2, 9);
        g.pop();
        g.push();
        g.at().move(.75, 0, r(q, -.3, .3)).y(q.nextDouble() * 3);
        g.skin(GRASS, green(q)).bend(0, .3).tuft(q.nextInt(4));
        g.pop();
        g.bend(0, 0);
    }

    static void rubble(Geo g, Random q) {
        int n = 5 + q.nextInt(4);
        for (int i = 0; i < n; i++) {
            double a = i * 2.4 + q.nextDouble(), d = Math.sqrt((i + .3) / n) * .75, w = r(q, .25, .5) * (1.2 - d * .6), h = w * r(q, .4, .7);
            g.push();
            g.at().move(Math.cos(a) * d, h * .4, Math.sin(a) * d).y(q.nextDouble() * 6.3).z(r(q, -.25, .25));
            int k = q.nextInt(6);
            g.skin(k == 0 ? COPPER : k < 3 ? SLATE : CERAMIC, 0).box(w, h, w * r(q, .7, 1.2));
            g.pop();
        }
    }

    /** A piece of the roof, all in one. */
    static void fallen(Geo g, Random q) {
        g.push();
        g.at().move(0, .55, 0).x(r(q, .25, .4)).z(r(q, -.25, .25));
        g.skin(SLATE, 0).px(-20, -3, -13, 14, 3, 13).px(14, -3, -9, 19, 3, 6).px(-14, -3, 13, 6, 3, 17);
        g.skin(CERAMIC, 0).px(-18, 3, -11, 12, 5, 11);
        g.skin(ROOT, 0).px(-26, -6, -3, 26, -1, 3);
        g.skin(COPPER, 0).px(-9, -7, -4, -5, 0, 4).px(5, -7, -4, 9, 0, 4);
        g.pop();
        g.push();
        g.at().move(.3, .6, .2);
        g.skin(GRASS, green(q)).bend(0, .2).tuft(q.nextInt(4));
        g.pop();
        g.bend(0, 0);
        rubble(g, q);
    }
}
