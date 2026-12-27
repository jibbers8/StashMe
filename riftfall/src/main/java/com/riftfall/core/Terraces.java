package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.Random;

/** The Sun Terraces: the roof of the city, where it does its eating. Everything up here turns to face the light, and then you. */
final class Terraces {
    private static final int GROUND = live(Flesh.GROUND), PATH = live(Flesh.PATH), MOSS = live(Flesh.MOSS), OVER = live(Flesh.OVERGROWN), DECK = live(Flesh.DECK), SHELL = live(Flesh.SHELL),
            SPLIT = live(Flesh.SPLIT), GROWTH = live(Flesh.GROWTH), VESSEL = live(Flesh.VESSEL), METAL = live(Flesh.METAL), SKIN = live(Flesh.MEMBRANE), ROOTS = live(Flesh.ROOT_FLOOR);

    private final RoomPlan p;
    private final Random rand;
    private final double ph;

    Terraces(RoomPlan p, Random rand) {
        this.p = p;
        this.rand = rand;
        ph = rand.nextDouble() * 6.283;
    }

    static int live(Flesh f) {
        return RoomPlan.LIVE + f.ordinal();
    }

    private static double swell(double a, double ph) {
        return Math.sin(a * 2 + ph) * .5 + Math.sin(a * 3 - ph * 2) * .35 + Math.sin(a * 5 + ph * 3) * .15;
    }

    /** Smooth patches, the same every time for one room. */
    private double patch(double x, double z) {
        return Math.sin(x * .41 + ph) * Math.cos(z * .37 - ph) * .5 + Math.sin(x * .19 - z * .27 + ph * 2) * .5;
    }

    // ---- The Sunning Court: steps going down to a pool of light, and the leaves that drink from it

    void court() {
        for (int u = -17; u <= 17; u++)
            for (int v = -17; v <= 17; v++) {
                double d = Math.hypot(u, v), a = Math.atan2(v, u), edge = 16.5 + swell(a, ph) * .5;
                if (d > edge || Math.abs(u) > 16 || Math.abs(v) > 16) continue;
                double in = 10.4 + swell(a, ph + 1) * 1.3;
                int h = d > in ? 0 : d > in - 3.4 ? -1 : -2;
                // One side was a stage, or a dock. It is a step up, and the best place to be shot at from.
                double off = Math.atan2(Math.sin(a - ph), Math.cos(a - ph));
                if (d > 11.2 && Math.abs(off) < .42) h = 1;
                p.cell(u, v, h);
                p.step(u, v);
                double m = patch(u, v) + (d > 13 ? .25 : 0);
                p.skin(u, v, d < 2.6 ? SKIN : d < 3.6 ? METAL : m > .45 ? MOSS : m > .22 ? OVER : h == 1 || d < in - 3.4 ? PATH : GROUND);
                p.top(u, v, 99);
            }
        p.focus(0, 0);
    }

    void courtStory() {
        for (int k = 0; k < 3; k++) {
            boolean put = false;
            // Wherever it is level, as near to a third of the way round as it can be.
            for (int t = 0; t < 60 && !put; t++) {
                double a = ph + .75 + k * 2.0944 + (t / 6) * .07 * (t % 2 == 0 ? 1 : -1), d = 13.2 - t % 6 * .6;
                int u = (int) Math.round(Math.cos(a) * d), v = (int) Math.round(Math.sin(a) * d);
                if (!p.clear(u, v, 1)) continue;
                p.post(u, v, p.h(u, v), p.h(u, v) + 6, RoomPlan.BARRIER);
                p.prop(Sort.SUN_TREE, u, p.h(u, v), v, rand.nextInt(360), k == 0 ? 1.6f : 1.2f + rand.nextFloat() * .25f);
                put = true;
            }
        }
        for (int k = 0; k < 4; k++) {
            double a = ph + .2 + k * 1.5708;
            int u = (int) Math.round(Math.cos(a) * 5.2), v = (int) Math.round(Math.sin(a) * 5.2);
            if (p.clear(u, v, 0)) lamp(u, v, k % 2 == 1);
        }
        rips();
        shell();
        vault();
        roots();
        kerbs();
        p.propAt(Sort.COROLLA, 0, 10.6, 0, rand.nextInt(360), 1);
        dress(44);
    }

    private void lamp(int u, int v, boolean dead) {
        int f = p.h(u, v);
        p.set(u, f, v, RoomPlan.BARRIER);
        if (!dead) p.set(u, f + 3, v, RoomPlan.GLIMMER + 9);
        p.prop(Sort.LAMP, u, f, v, rand.nextInt(360), 1.05f).dead = dead;
    }

    // ---- what every terrace has round it

    /** Bays round the room, and how far from the middle of one a direction is, in blocks along the wall. */
    private static final int BAYS = 14;
    private static final double BAY = Math.PI * 2 * 17.5 / BAYS;
    private int bay(double a) {
        return Math.floorMod((int) Math.floor((a - ph) / (Math.PI * 2) * BAYS), BAYS);
    }

    private double along(double a) {
        double t = (a - ph) / (Math.PI * 2) * BAYS;
        return (t - Math.floor(t) - .5) * BAY;
    }

    /** Where the walls stop and the roof goes on. */
    private static final int TOP = 13;
    private static final int RIPS = 3;
    /** Where the roof has come down: x, z and how wide. */
    private final double[][] rips = new double[RIPS][];

    private void rips() {
        for (int k = 0; k < RIPS; k++) {
            double a = ph + (Math.floor(k * BAYS / (double) RIPS + rand.nextDouble() * 2) + .5) * Math.PI * 2 / BAYS, d = 8.6 + rand.nextDouble() * 3;
            rips[k] = new double[]{Math.cos(a) * d, Math.sin(a) * d, k == 0 ? 2.5 : 1.3 + rand.nextDouble() * .6};
        }
    }

    /** How far inside a hole in the roof a place is. Below nothing is outside. */
    private double torn(double x, double z) {
        double best = -99;
        for (double[] r : rips) {
            double a = Math.atan2(z - r[1], x - r[0]);
            best = Math.max(best, r[2] * (1 + .28 * Math.sin(a * 3 + ph) + .16 * Math.sin(a * 7 - ph)) - Math.hypot(x - r[0], z - r[1]));
        }
        return best;
    }

    /** The underside of the roof. */
    private static double under(double d) {
        return 8.2 + 8 * Math.sqrt(Math.max(.02, 1 - d * d / (18.8 * 18.8)));
    }

    /** A ribbed vault. What used to be glass has been glazed over from the inside, except where it has come down. */
    private void vault() {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) {
                double d = Math.hypot(x, z), a = Math.atan2(z, x);
                if (d > 19.4) continue;
                double rib = (BAY / 2 - Math.abs(along(a))) * d / 17.5, hole = torn(x, z), low = under(d);
                boolean beam = rib < (bay(a + Math.PI / BAYS) % 2 == 0 ? 1.0 : -1) && d > 4;
                boolean collar = Math.abs(d - 4.8) < .9;
                if (hole > 0 && !beam) continue;
                // One of the ribs over the biggest hole has gone as well.
                if (hole > .5) continue;
                int from = (int) Math.round(low - (beam ? 2 : collar ? 1.4 : 0) - (d < 3.8 ? 1.6 - d * .3 : 0)), to = (int) Math.round(low) + 2;
                boolean bare = patch(x * 1.3, z * 1.3) > .74;
                int m = d < 3.8 ? GROWTH : beam ? VESSEL : collar ? METAL : hole > -.8 ? GROWTH : bare ? GROWTH : SHELL;
                for (int y = from; y < to; y++) if (p.at(x, y, z) == RoomPlan.AIR) p.put(x, y, z, m);
            }
    }

    private void shell() {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) {
                double near = 99, a = Math.atan2(z, x);
                boolean door = p.doorway(x, z);
                if (p.floor(x, z) != RoomPlan.OUT) {
                    // Overhead, a ledge runs all the way round where the wall steps back.
                    boolean rim = false;
                    for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) rim |= p.floor(x + i, z + j) == RoomPlan.OUT;
                    // Some of it has dropped off.
                    if (rim && !door && patch(x * 1.7 + 9, z * 1.7) < .55) p.put(x, 6, z, METAL);
                    continue;
                }
                for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) if (p.floor(x + i, z + j) > RoomPlan.OPEN) near = Math.min(near, Math.hypot(i, j));
                if (near > 4.2) continue;
                double s = Math.abs(along(a)), arch = 3.4 + Math.sqrt(Math.max(0, 2.7 * 2.7 - s * s)) * .75;
                for (int y = -7; y < TOP + 2; y++) {
                    if (p.at(x, y, z) != RoomPlan.AIR) continue;
                    boolean pier = s > 2.6;
                    if (!door) {
                        // At street level every bay goes back into the wall, over a sill.
                        if (!pier && y >= 1 && y < arch && near < 2.9) continue;
                        // Upstairs, tall lights in pairs between the piers.
                        if (y > 7 && y < 11 && s > .6 && s < 2.3 && near < 1.6) continue;
                    }
                    // Where the plates have come off, there is what they were put up to cover.
                    double lost = Math.sin(a * 9 + y * .55 + ph) * .5 + Math.sin(a * 23 - y * .9 + ph * 3) * .3 + Math.sin(y * 1.3 + a * 5) * .25;
                    boolean gone = y > 0 && y != 6 && !door && lost > .70;
                    if (gone && near < 1.3 && y > 6) continue;
                    double rib = Math.abs(s - 3.1 - Math.sin(y * .33 + bay(a)) * .35), climb = .35 + Math.max(0, y) * .035;
                    int m = y < 0 ? GROWTH : rib < climb ? VESSEL : rib < climb * 1.8 ? SPLIT : y == 6 || y == 0 ? METAL : gone ? GROWTH : lost > .62 ? SPLIT
                            : !pier && y < arch + 1.2 && y > arch - .5 && near < 1.6 ? METAL : SHELL;
                    p.put(x, y, z, m);
                }
            }
    }

    /** Dressed stone along the edge of every step, where it has not been pushed out yet. */
    private void kerbs() {
        for (int ring = 0; ring < 2; ring++)
            for (int k = 0; k < 9; k++) {
                if (rand.nextInt(7) == 0) continue;
                int n = 12;
                double[][] path = new double[n][];
                for (int i = 0; i < n; i++) {
                    double a = ph + (k + .03 + i / (n - 1.) * .94) * Math.PI * 2 / 9, d = 10.4 + swell(flat(a), ph + 1) * 1.3 - ring * 3.4 + .42;
                    int x = p.wx((int) Math.round(Math.cos(a) * 1000), (int) Math.round(Math.sin(a) * 1000)), z = p.wz((int) Math.round(Math.cos(a) * 1000), (int) Math.round(Math.sin(a) * 1000));
                    path[i] = new double[]{x / 1000. * d, -ring - .02, z / 1000. * d, .19};
                }
                p.propAt(Sort.KERB, path[n / 2][0], path[n / 2][1], path[n / 2][2], 0, 1).path = path;
            }
    }

    private static double flat(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    /** Roots as thick as a person, out of the walls and down to the pool. */
    private void roots() {
        for (int k = 0; k < 6; k++) {
            double a = ph + k * 1.0472 + rand.nextDouble() * .5, bend = (rand.nextDouble() - .5) * 1.1, thick = .26 + rand.nextDouble() * .24;
            int n = 26;
            double[][] path = new double[n][];
            for (int i = 0; i < n; i++) {
                double t = i / (n - 1.), d = 17.5 - t * 15.2, b = a + Math.sin(t * 3.6) * bend * .45 + Math.sin(t * 9 + k) * .045;
                double x = Math.cos(b) * d, z = Math.sin(b) * d;
                int f = p.floor((int) Math.round(x), (int) Math.round(z));
                double y = f <= RoomPlan.OPEN || f == RoomPlan.OUT ? 1.6 : f;
                path[i] = new double[]{x, y + thick * .15, z, thick * (1 - t * .55)};
            }
            // Over the steps rather than through them.
            for (int r = 0; r < 2; r++) for (int i = 1; i < n - 1; i++) path[i][1] = Math.max(path[i][1], (path[i - 1][1] + path[i + 1][1]) / 2);
            p.propAt(Sort.ROOT, path[n / 2][0], path[n / 2][1], path[n / 2][2], 0, 1).path = path;
        }
    }

    /** Where a line out from the middle first meets the wall at a height, or null. */
    private double[] wall(double a, double y) {
        for (double d = 8; d < 21; d += .1) {
            int x = (int) Math.floor(Math.cos(a) * d + .5), z = (int) Math.floor(Math.sin(a) * d + .5);
            int m = p.at(x, (int) Math.floor(y), z);
            if (m >= RoomPlan.LIVE && m < RoomPlan.LIVE_HALF) return new double[]{Math.cos(a) * d, Math.sin(a) * d, d};
        }
        return null;
    }

    private static float inward(double x, double z) {
        return (float) Math.toDegrees(Math.atan2(x, -z));
    }

    private void broken(Prop b, int chance) {
        int k = rand.nextInt(100);
        if (b != null) b.dead = k < chance;
    }

    private Prop onWall(Sort s, double a, double y, double out, double size) {
        double[] w = wall(a, y);
        if (w == null || p.doorway((int) Math.round(w[0]), (int) Math.round(w[1]))) return null;
        double k = (w[2] - out) / w[2];
        return p.propAt(s, w[0] * k, y, w[1] * k, inward(w[0], w[1]), (float) size);
    }

    /** What has come down lies where it fell, and what is still up there hangs. */
    private void ruin() {
        for (double[] h : rips) {
            // Day comes in a little way below the hole, and spreads.
            p.propAt(Sort.SKYLIGHT, h[0], under(Math.hypot(h[0], h[1])) - 2.5, h[1], 0, 1);
            for (int i = 0; i < 7; i++) {
                double a = i * .9 + rand.nextDouble() * .5, d = h[2] * (1.1 + rand.nextDouble() * .3), x = h[0] + Math.cos(a) * d, z = h[1] + Math.sin(a) * d;
                p.propAt(Sort.DROOP, x, under(Math.hypot(x, z)) + .3, z, rand.nextInt(360), .8f + rand.nextFloat() * .9f);
            }
            for (int i = 0; i < 40; i++) {
                int u = (int) Math.round(rand.nextGaussian() * h[2] * .9), v = (int) Math.round(rand.nextGaussian() * h[2] * .9);
                int x = (int) Math.round(h[0]) + u, z = (int) Math.round(h[1]) + v, f = p.floor(x, z);
                if (f <= RoomPlan.OPEN || f == RoomPlan.OUT || p.doorway(x, z) || i > 8 + h[2] * 7) continue;
                p.propAt(i == 0 || i == 5 && h[2] > 2 ? Sort.FALLEN : Sort.RUBBLE, x + rand.nextDouble() * .6 - .3, f, z + rand.nextDouble() * .6 - .3, rand.nextInt(360), .9f + rand.nextFloat() * .7f);
            }
        }
        for (int i = 0; i < 22; i++) {
            double a = rand.nextDouble() * 6.283, d = 5 + rand.nextDouble() * 11, x = Math.cos(a) * d, z = Math.sin(a) * d;
            if (torn(x, z) < -.3) p.propAt(Sort.DROOP, x, under(d) + .2, z, rand.nextInt(360), .5f + rand.nextFloat() * .7f);
        }
        for (int i = 0; i < 120; i++) {
            double a = rand.nextDouble() * 6.283, d = 4 + Math.sqrt(rand.nextDouble()) * 12.2;
            int x = (int) Math.round(Math.cos(a) * d), z = (int) Math.round(Math.sin(a) * d), f = p.floor(x, z);
            if (f <= RoomPlan.OPEN || f == RoomPlan.OUT || p.doorway(x, z)) continue;
            p.propAt(d > 13.5 && i % 3 == 0 ? Sort.RUBBLE : Sort.LITTER, x, f, z, rand.nextInt(360), .6f + rand.nextFloat() * .6f);
        }
    }

    private void dress(int n) {
        for (int i = 0; i < BAYS; i++) {
            double a = ph + (i + .5) * Math.PI * 2 / BAYS, side = Math.PI / BAYS;
            double[] back = wall(a, 2.5);
            int bx = (int) Math.round(Math.cos(a) * 17), bz = (int) Math.round(Math.sin(a) * 17);
            if (back == null || p.doorway(bx, bz)) continue;
            // What each front used to sell, or show, or keep.
            int k = rand.nextInt(5);
            if (k < 3) broken(onWall(Sort.VITRINE, a, 1.05, .12, 1), 60);
            else onWall(Sort.SHUTTER, a, 3.1, .3, 1.35);
            double d = back[2] - 1.0;
            for (int j = -1; j <= 1; j++) {
                double b = a + j * .095;
                p.propAt(j == 0 && k == 4 ? Sort.BLOOM : rand.nextInt(3) == 0 ? Sort.FERN : Sort.SHRUB, Math.cos(b) * d, 1, Math.sin(b) * d, rand.nextInt(360), .7f + rand.nextFloat() * .35f);
            }
            onWall(Sort.PIPE, a + side, .2, .10, 1.2);
            Prop c = p.props.get(p.props.size() - 1);
            if (c.sort == Sort.PIPE) {
                c.tx = c.x;
                c.ty = rand.nextInt(3) == 0 ? 4.5 + rand.nextDouble() * 4 : TOP - 1;
                c.tz = c.z;
            }
            for (int j = 0; j < 3; j++) onWall(j == 1 ? Sort.IVY : Sort.VINE_CURTAIN, a + (j - 1) * .13, 5.9, 1.3, 1 + rand.nextFloat() * .3);
            for (int j = -1; j <= 1; j += 2) if (rand.nextInt(4) > 0) broken(onWall(Sort.WINDOW, a + j * .083, 9.5, .05, 1.7), 65);
            if (i % 3 == 0) onWall(Sort.BALCONY, a, 7.2, .5, 1.25);
            if (rand.nextInt(3) > 0) onWall(Sort.IVY, a + side * .8, TOP - 1.2, .05, 1.7);
            // Along the ledge.
            double[] f = wall(a - side * .9, 6.4), g = wall(a + side * .9, 6.4);
            if (f != null && g != null && rand.nextInt(3) > 0) {
                Prop r = p.propAt(Sort.RAIL, f[0] * .985, 7, f[1] * .985, 0, 1);
                r.tx = g[0] * .985;
                r.ty = 7;
                r.tz = g[1] * .985;
            }
        }
        for (int i = 0; i < 7; i++) {
            double a = ph + i * .8976 + rand.nextDouble() * .3;
            double[] f = wall(a, 9);
            if (f == null) continue;
            // Everything that hangs over the pool hangs by one of these.
            Prop c = p.propAt(Sort.CABLE, f[0] * 1.02, 9 + rand.nextDouble() * 3, f[1] * 1.02, 0, 1.5f + rand.nextFloat() * 1.4f);
            c.tx = Math.cos(a) * .4;
            c.ty = 12.6;
            c.tz = Math.sin(a) * .4;
        }
        for (int i = 0; i < 5; i++) {
            double a = rand.nextDouble() * 6.283, b = a + .7 + rand.nextDouble() * 1.4;
            double[] f = wall(a, 8.5), g = wall(b, 8.5);
            if (f == null || g == null) continue;
            Prop c = p.propAt(Sort.CABLE, f[0] * 1.02, 8 + rand.nextDouble() * 2, f[1] * 1.02, 0, 1 + rand.nextFloat() * .7f);
            c.tx = g[0] * 1.02;
            c.ty = 8 + rand.nextDouble() * 1.5;
            c.tz = g[1] * 1.02;
        }
        ruin();
        int traps = 0;
        for (int guard = 0; guard < 400 && n > 0; guard++) {
            double a = rand.nextDouble() * 6.283, d = 11.5 + Math.sqrt(rand.nextDouble()) * 4.6;
            int u = (int) Math.round(Math.cos(a) * d), v = (int) Math.round(Math.sin(a) * d);
            if (!p.clear(u, v, 0) || p.busy(u, v)) continue;
            boolean edge = p.h(u + (int) Math.signum(u), v) <= RoomPlan.OPEN || p.h(u, v + (int) Math.signum(v)) <= RoomPlan.OPEN;
            boolean soft = p.skinOf(u, v) == MOSS || p.skinOf(u, v) == OVER;
            int k = rand.nextInt(10);
            if (edge && traps < 3 && guard > 6 * traps) {
                p.set(u, p.h(u, v), v, RoomPlan.BARRIER);
                p.prop(Sort.FLYTRAP, u, p.h(u, v), v, rand.nextInt(360), 1.05f + rand.nextFloat() * .35f);
                traps++;
                n--;
            } else if (edge && k < 3) {
                p.set(u, p.h(u, v), v, RoomPlan.BARRIER);
                p.prop(Sort.PLANTER, u, p.h(u, v), v, rand.nextInt(360), 1);
                n--;
            } else if (edge) {
                p.prop(k < 6 ? Sort.FERN : k < 8 ? Sort.SHRUB : Sort.TENDRIL, u, p.h(u, v), v, rand.nextInt(360), 1 + rand.nextFloat() * .4f);
                n--;
            } else if (soft) {
                p.prop(k < 5 ? Sort.GRASS : k < 8 ? Sort.BLOOM : Sort.FERN, u, p.h(u, v), v, rand.nextInt(360), .8f + rand.nextFloat() * .5f);
                n--;
            }
        }
        // Grass wherever moss has taken hold.
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) if (p.h(u, v) > RoomPlan.OPEN && p.skinOf(u, v) == MOSS && rand.nextInt(3) == 0 && !p.busy(u, v))
            p.prop(rand.nextInt(6) == 0 ? Sort.BLOOM : Sort.GRASS, u, p.h(u, v), v, rand.nextInt(360), .7f + rand.nextFloat() * .5f);
        p.doors();
    }
}
