package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.Random;

/**
 * A place in the living city, and what every one of them is built with. The floor is planned first, while the walls are still open; once
 * {@link RoomPlan} has made sure of the ways through, everything else grows round it.
 */
abstract class Grown {
    static final int GROUND = live(Flesh.GROUND), PATH = live(Flesh.PATH), MOSS = live(Flesh.MOSS), OVER = live(Flesh.OVERGROWN), SHELL = live(Flesh.SHELL), SPLIT = live(Flesh.SPLIT), GROWTH = live(Flesh.GROWTH),
            METAL = live(Flesh.METAL), SKIN = live(Flesh.MEMBRANE), PLINTH = live(Flesh.PLINTH), PILLAR = live(Flesh.PILLAR), CORNICE = live(Flesh.CORNICE), VAULT = live(Flesh.VAULT), TRUNK = live(Flesh.TRUNK), CANOPY = live(Flesh.CANOPY);

    final RoomPlan p;
    final Random rand;
    final double ph;

    Grown(RoomPlan p, Random rand) {
        this.p = p;
        this.rand = rand;
        ph = rand.nextDouble() * 6.283;
    }

    static int live(Flesh f) {
        return RoomPlan.LIVE + f.ordinal();
    }

    // ---- everything below is in plan directions, which the room may have turned or flipped

    /** Distance from the middle, as eight-sided rooms have it. */
    static int oct(int u, int v) {
        return Math.max(Math.max(Math.abs(u), Math.abs(v)), (int) Math.round((Math.abs(u) + Math.abs(v)) * .72));
    }

    double wx(double u, double v) {
        return p.wx((int) Math.round(u * 1000), (int) Math.round(v * 1000)) / 1000.;
    }

    double wz(double u, double v) {
        return p.wz((int) Math.round(u * 1000), (int) Math.round(v * 1000)) / 1000.;
    }

    void put(int u, int y, int v, int m) {
        p.put(p.wx(u, v), y, p.wz(u, v), m);
    }

    boolean door(int u, int v) {
        return p.doorway(p.wx(u, v), p.wz(u, v));
    }

    /** Facing along du, dv. */
    Prop at(Sort s, double u, double y, double v, double du, double dv, double size) {
        return p.propAt(s, wx(u, v), y, wz(u, v), (float) Math.toDegrees(Math.atan2(-wx(du, dv), wz(du, dv))), (float) size);
    }

    /** Facing any of four ways. */
    Prop at(Sort s, double u, double y, double v) {
        int k = rand.nextInt(4);
        return at(s, u, y, v, k == 0 ? 1 : k == 1 ? -1 : 0, k == 2 ? 1 : k == 3 ? -1 : 0, 1);
    }

    Prop to(Prop q, double u, double y, double v) {
        q.tx = wx(u, v);
        q.ty = y;
        q.tz = wz(u, v);
        return q;
    }

    /** On the floor and in the way, if there is room for it. */
    Prop stand(Sort s, int u, int v, double du, double dv) {
        if (p.busy(u, v) || !p.clear(u, v, 0)) return null;
        int f = p.h(u, v);
        p.set(u, f, v, RoomPlan.BARRIER);
        p.prop(s, u, f, v, 0, 1);
        p.props.remove(p.props.size() - 1);
        return at(s, u, f, v, du, dv, 1);
    }

    double green(double u, double y, double v) {
        return Flesh.green(u + ph * 50, y, v - ph * 30);
    }

    /** A smooth way through a few points, each x, y, z and half a thickness. */
    static double[][] curve(int steps, java.util.List<double[]> k) {
        double[][] out = new double[steps + 1][4];
        int n = k.size() - 1;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps * n;
            int j = Math.min(n - 1, (int) t);
            t -= j;
            double[] a = k.get(Math.max(0, j - 1)), b = k.get(j), c = k.get(j + 1), d = k.get(Math.min(n, j + 2));
            for (int q = 0; q < 4; q++) out[i][q] = .5 * (2 * b[q] + (c[q] - a[q]) * t + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * t * t + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * t * t * t);
        }
        return out;
    }

    /**
     * Lays a root on the floor, whose height is what each point has for its own. It lies on every step and goes down the front of it, humps up
     * here and there, and at the end of itself goes into the ground.
     */
    static void drape(double[][] path, int k) {
        int n = path.length;
        double[] f = new double[n];
        for (int i = 0; i < n; i++) f[i] = path[i][1];
        for (int i = 0; i < n; i++) {
            // Over the edge first, and down after: nothing that rests on a step ever sinks into it.
            double lie = Math.max(f[i], Math.max(f[Math.max(0, i - 1)], f[Math.min(n - 1, i + 1)]) - .35), t = i / (n - 1.), left = n - 1 - i;
            path[i][1] = lie + path[i][3] * (.25 + .45 * Math.max(0, Math.sin(i * .55 + k * 1.9))) + (i == 0 ? .4 : 0);
            if (left < 5) {
                path[i][1] = f[n - 1] + path[i][3] * .3 - (5 - left) * .09;
                path[i][3] *= .5 + left * .1;
            }
        }
    }

    /** From plan directions to the room's own, and into the list. */
    Prop grown(Sort s, double[][] path) {
        double[][] o = new double[path.length][];
        for (int i = 0; i < o.length; i++) o[i] = new double[]{wx(path[i][0], path[i][2]), path[i][1], wz(path[i][0], path[i][2]), Math.max(.02, path[i][3])};
        double[] m = o[o.length / 2];
        Prop q = p.propAt(s, m[0], m[1], m[2], 0, 1);
        q.path = o;
        return q;
    }

    /** The vessel on the outside of a limb: whichever side of it can be seen from the middle of the room. */
    void vessel(double[][] path, double cu, double cv, double ceiling) {
        double[][] o = new double[path.length][];
        for (int i = 0; i < o.length; i++) {
            double[] q = path[i];
            double x = q[0] - cu, z = q[2] - cv, l = Math.hypot(x, z) + 1e-6, up = q[1] < .6 ? 1 : q[1] > ceiling ? -1 : 0, side = up == 0 ? 1 : .25, k = (q[3] + .02) / Math.hypot(up, side);
            o[i] = new double[]{q[0] + x / l * side * k, q[1] + up * k, q[2] + z / l * side * k, .066};
        }
        to(grown(Sort.VESSEL, o), cu, .8, cv);
    }

    int now(int u, int y, int v) {
        return p.at(p.wx(u, v), y, p.wz(u, v));
    }

    /** Puts leaves on everything that is meant to be made of them, so that no edge of it is straight. */
    void dress(int high) {
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
            if (p.h(u, v) == RoomPlan.OUT) continue;
            for (int y = Math.max(-7, p.h(u, v)); y < high; y++) {
                if (now(u, y, v) != RoomPlan.AIR) continue;
                for (int[] w : ways) {
                    int m = now(u + w[0], y, v + w[1]);
                    if (m == CANOPY && rand.nextInt(100) < 24 || m == GROWTH && rand.nextInt(100) < 5) at(Sort.SPRIG, u + w[0] * .5, y + .5, v + w[1] * .5, -w[0], -w[1], 1);
                }
                int m = now(u, y + 1, v);
                if (y > 3 && m == CANOPY && rand.nextInt(100) < 17 && !door(u, v)) at(Sort.VINES, u, y + 1, v, 0, 1, 1);
            }
        }
    }

    void lit(int u, int y, int v, int level) {
        p.set(u, y, v, RoomPlan.GLIMMER + level);
    }

    boolean ground(int u, int v) {
        return p.h(u, v) > RoomPlan.OPEN && p.h(u, v) != RoomPlan.OUT && !door(u, v);
    }

    /** Along the floor from one place to another, narrowing as it goes. It winds, lies on every step, and goes into the ground at the end. */
    double[][] root(double u0, double v0, double u1, double v1, double thick, boolean vein) {
        double l = Math.hypot(u1 - u0, v1 - v0) + 1e-6, k = rand.nextDouble() * 6.283;
        int n = Math.max(12, (int) (l * 6));
        double[][] path = new double[n][];
        for (int i = 0; i < n; i++) {
            double t = i / (n - 1.), c = (Math.sin(t * l * .7 + k) * .75 + Math.sin(t * l * 1.5 + k * 2) * .22) * Math.sin(t * Math.PI), u = u0 + (u1 - u0) * t - (v1 - v0) / l * c, v = v0 + (v1 - v0) * t + (u1 - u0) / l * c;
            int f = p.h((int) Math.round(u), (int) Math.round(v));
            path[i] = new double[]{u, f <= RoomPlan.OPEN ? i == 0 ? .8 : path[i - 1][1] : f, v, (thick * (1 - t) + .09) * (1 + .13 * Math.sin(t * 37 + k))};
        }
        drape(path, (int) (k * 10));
        grown(Sort.ROOT, path);
        if (vein) {
            double[][] o = new double[n][];
            for (int i = 0; i < n; i++) o[i] = new double[]{path[i][0], path[i][1] + path[i][3] + .01, path[i][2], .055};
            grown(Sort.VESSEL, o);
        }
        return path;
    }

    interface Where {
        /** How far off the worst of the damage is, or less than nothing where the floor stays bare. */
        double at(int u, int v);
    }

    /** Grass and flowers on whatever is green underfoot, and leaves and bits of roof on the rest. The last thing to be done, round all the others. */
    void cover(Where damage) {
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
            if (!ground(u, v) || p.busy(u, v)) continue;
            int m = p.skinOf(u, v), k = rand.nextInt(20);
            double far = damage.at(u, v);
            if (far >= 0 && (m == MOSS && k < 14 || m == OVER && k < 5)) at(k < 2 ? Sort.FERN : k == 2 && Math.abs(p.h(u, v)) < 1 ? Sort.SHRUB : k < 6 ? Sort.BLOOM : Sort.GRASS, u, p.h(u, v), v);
            else if (far >= 0 && far < 8 && k < 5 || k == 0) at(Sort.LITTER, u, p.h(u, v), v);
        }
    }

    /** Steps cut in soft ground are soft as well. */
    void soften() {
        for (int u = -17; u <= 17; u++) for (int v = -17; v <= 17; v++) {
            int f = p.h(u, v);
            if (f <= RoomPlan.OPEN || p.skinOf(u, v) != MOSS && p.skinOf(u, v) != GROWTH) continue;
            int m = now(u, f, v);
            if (m >= RoomPlan.STEP && m < RoomPlan.STEP + 4) put(u, f, v, m - RoomPlan.STEP + RoomPlan.SLATE_STEP);
        }
    }

    /** Something solid on every cell from one corner to another, as high as is asked, if all of them are free. */
    boolean block(int u0, int v0, int u1, int v1, int high) {
        int f = p.h(u0, v0);
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) if (p.h(u, v) != f || p.busy(u, v) || !p.clear(u, v, 0)) return false;
        for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) {
            for (int y = 0; y < high; y++) p.set(u, f + y, v, RoomPlan.BARRIER);
            p.prop(Sort.LITTER, u, f, v, 0, 1);
            p.props.remove(p.props.size() - 1);
        }
        return true;
    }

    /** What each cell of the floor is: its height and its surface. Nothing above it. */
    abstract void plan();

    /** Walls, roof, and everything in between. */
    abstract void grow();

    static Grown of(RoomPlan p, Random rand) {
        switch (p.room.shape) {
            case PARADE: return new Parade(p, rand);
            case ARRAY: return new Array(p, rand);
            case HANGING_STEPS: return new HangingSteps(p, rand);
            case OLD_ONE: return new OldOne(p, rand);
            case CISTERN: return new Cistern(p, rand);
            case LANDING: return new Landing(p, rand);
            case LOCKERS: return new Lockers(p, rand);
            case FOUNTAIN: return new Fountain(p, rand);
            case KIOSK: return new Kiosk(p, rand);
            case POTTING_SHED: return new PottingShed(p, rand);
            case HELP_POINT: return new HelpPoint(p, rand);
            case BOWLING_GREEN: return new BowlingGreen(p, rand);
            case KNOTHOLE: return new Knothole(p, rand);
            case STAFF_ROOM: return new StaffRoom(p, rand);
            default: return new Terraces(p, rand);
        }
    }
}
