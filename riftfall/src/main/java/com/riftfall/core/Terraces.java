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
                boolean band = Math.abs(d - in) < .8 || Math.abs(d - in + 3.4) < .7 || d > edge - 1;
                p.skin(u, v, d < 2.6 ? SKIN : d < 3.6 ? METAL : m > .45 ? MOSS : m > .22 ? OVER : h == 1 || band ? DECK : d < in - 3.4 ? PATH : GROUND);
                // Roots as thick as a person, coming up through the paving on their way to the pool.
                for (int k = 0; k < 5; k++) {
                    double line = ph + k * 1.2566 + Math.sin(d * .32 + k) * .30, w = Math.abs(Math.atan2(Math.sin(a - line), Math.cos(a - line))) * d;
                    if (d > 3.6 && w < .9 && h < 1) p.skin(u, v, ROOTS);
                }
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
                p.post(u, v, p.h(u, v), p.h(u, v) + 4, RoomPlan.BARRIER);
                p.prop(Sort.SUN_TREE, u, p.h(u, v), v, rand.nextInt(360), 1.05f + rand.nextFloat() * .2f);
                put = true;
            }
        }
        for (int k = 0; k < 4; k++) {
            double a = ph + .2 + k * 1.5708;
            int u = (int) Math.round(Math.cos(a) * 5.2), v = (int) Math.round(Math.sin(a) * 5.2);
            if (p.clear(u, v, 0)) lamp(u, v);
        }
        shell(16.5, 0);
        dress(26);
    }

    private void lamp(int u, int v) {
        int f = p.h(u, v);
        p.set(u, f, v, RoomPlan.BARRIER);
        p.set(u, f + 3, v, RoomPlan.GLIMMER + 11);
        p.prop(Sort.LAMP, u, f, v, rand.nextInt(360), 1.05f);
    }

    // ---- what every terrace has round it

    /** How high the city stands round the room in this direction: a parapet where there is something to look at, a front where there is not. */
    private double rise(double a) {
        double s = Math.sin(a * 2 + ph * 3) * .6 + Math.sin(a * 3 + ph) * .4;
        return s > -.05 ? 11.5 + s * 9 : s > -.22 ? 5.5 : 1.35;
    }

    private void shell(double r, int base) {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) {
                if (p.floor(x, z) != RoomPlan.OUT) continue;
                double near = 99, a = Math.atan2(z, x), d = Math.hypot(x, z);
                int low = 9;
                for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) if (p.floor(x + i, z + j) > RoomPlan.OPEN) {
                    near = Math.min(near, Math.hypot(i, j));
                    low = Math.min(low, p.floor(x + i, z + j));
                }
                if (near > 3.3) continue;
                double top = rise(a);
                boolean front = top > 3, door = p.doorway(x, z);
                if (door) top = Math.max(top, 7.5);
                int high = (int) Math.round(top - (near > 2 ? -1.6 : 0) + (front ? Math.sin(a * 9 + ph) * .8 : 0));
                for (int y = -7; y < high; y++) {
                    if (p.at(x, y, z) != RoomPlan.AIR) continue;
                    // Ribs of growth climb between the plates, and get wider the higher they are.
                    double rib = Math.abs(Math.sin(a * 7 + ph + Math.sin(y * .35) * .35)), climb = .20 + Math.max(0, y) * .012;
                    int m = y < 0 ? GROWTH : !front ? y == high - 1 ? SHELL : METAL : rib < climb * .55 ? VESSEL : rib < climb ? SPLIT : y == high - 1 ? SPLIT : (y % 6 == 5) ? METAL : SHELL;
                    p.put(x, y, z, m);
                }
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

    private void onWall(Sort s, double a, double y, double out, double size) {
        double[] w = wall(a, y);
        if (w == null || p.doorway((int) Math.round(w[0]), (int) Math.round(w[1]))) return;
        double k = (w[2] - out) / w[2];
        p.propAt(s, w[0] * k, y, w[1] * k, inward(w[0], w[1]), (float) size);
    }

    private void dress(int n) {
        // Fronts have windows, and between them whatever has grown there. A few of the windows look back.
        int cols = 34, shift = rand.nextInt(6);
        for (int i = 0; i < cols; i++) {
            double a = i * Math.PI * 2 / cols + ph, top = rise(a);
            if (top < 6) continue;
            int k = (i + shift) % 6;
            if (k == 0) {
                double[] f = wall(a, 2);
                if (f == null || p.doorway((int) Math.round(f[0]), (int) Math.round(f[1]))) continue;
                Prop c = p.propAt(Sort.PIPE, f[0] * .985, .1, f[1] * .985, inward(f[0], f[1]), 1.1f);
                double[] g = wall(a, top - 2);
                if (g == null) g = f;
                c.tx = g[0] * .985;
                c.ty = top - 1.5;
                c.tz = g[1] * .985;
            } else if (k == 3) {
                onWall(Sort.SHUTTER, a, 3.7 + (top > 9 ? 1.6 : 0), .15, 1.05);
                onWall(Sort.IVY, a, top - .9, .05, 1.2);
            } else {
                for (double y = 2.6 + (k % 2) * .9; y < top - 1.6; y += 2.7) if (rand.nextInt(6) > 0) onWall(Sort.WINDOW, a, y, .06, 1);
                if (k == 1 && top > 7.5) onWall(Sort.BALCONY, a + .04, 4.6, .1, 1);
                if (k == 5) onWall(rand.nextBoolean() ? Sort.AWNING : Sort.SAIL, a, top - 1.4, .1, 1);
                if (k == 4) onWall(Sort.IVY, a + .05, top - .8, .05, 1.2);
                if (k == 2 && rand.nextBoolean()) onWall(Sort.SHELF_FUNGUS, a + .06, 1.4 + rand.nextDouble() * 2, .02, 1.1);
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = rand.nextDouble() * 6.283, b = a + .7 + rand.nextDouble() * 1.4;
            double[] f = wall(a, 7), g = wall(b, 6.8);
            if (f == null || g == null) continue;
            Prop c = p.propAt(Sort.CABLE, f[0], 7 + rand.nextDouble() * 1.5, f[1], 0, .9f + rand.nextFloat() * .7f);
            c.tx = g[0];
            c.ty = 6.8 + rand.nextDouble();
            c.tz = g[1];
        }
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
