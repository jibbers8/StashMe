package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.Random;

/**
 * The Sun Terraces: the top of the city, where it does its eating. Everything here turns to face the light, and then you.
 * Laid out in order first, with one corner of it spoiled afterwards, so that there is something to have been spoiled.
 */
final class Terraces {
    private static final int GROUND = live(Flesh.GROUND), PATH = live(Flesh.PATH), MOSS = live(Flesh.MOSS), OVER = live(Flesh.OVERGROWN), SHELL = live(Flesh.SHELL), SPLIT = live(Flesh.SPLIT), GROWTH = live(Flesh.GROWTH),
            VESSEL = live(Flesh.VESSEL), METAL = live(Flesh.METAL), SKIN = live(Flesh.MEMBRANE), PLINTH = live(Flesh.PLINTH), PILLAR = live(Flesh.PILLAR), CORNICE = live(Flesh.CORNICE), VAULT = live(Flesh.VAULT);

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

    // ---- everything below is in plan directions, which the room may have turned or flipped

    /** Distance from the middle, as eight-sided rooms have it. */
    private static int oct(int u, int v) {
        return Math.max(Math.max(Math.abs(u), Math.abs(v)), (int) Math.round((Math.abs(u) + Math.abs(v)) * .72));
    }

    private double wx(double u, double v) {
        return p.wx((int) Math.round(u * 1000), (int) Math.round(v * 1000)) / 1000.;
    }

    private double wz(double u, double v) {
        return p.wz((int) Math.round(u * 1000), (int) Math.round(v * 1000)) / 1000.;
    }

    private void put(int u, int y, int v, int m) {
        p.put(p.wx(u, v), y, p.wz(u, v), m);
    }

    private boolean door(int u, int v) {
        return p.doorway(p.wx(u, v), p.wz(u, v));
    }

    /** Facing along du, dv. */
    private Prop at(Sort s, double u, double y, double v, double du, double dv, double size) {
        return p.propAt(s, wx(u, v), y, wz(u, v), (float) Math.toDegrees(Math.atan2(-wx(du, dv), wz(du, dv))), (float) size);
    }

    /** Facing any of four ways. */
    private Prop at(Sort s, double u, double y, double v) {
        int k = rand.nextInt(4);
        return at(s, u, y, v, k == 0 ? 1 : k == 1 ? -1 : 0, k == 2 ? 1 : k == 3 ? -1 : 0, 1);
    }

    private Prop to(Prop q, double u, double y, double v) {
        q.tx = wx(u, v);
        q.ty = y;
        q.tz = wz(u, v);
        return q;
    }

    /** On the floor and in the way, if there is room for it. */
    private Prop stand(Sort s, int u, int v, double du, double dv) {
        if (p.busy(u, v) || !p.clear(u, v, 0)) return null;
        int f = p.h(u, v);
        p.set(u, f, v, RoomPlan.BARRIER);
        p.prop(s, u, f, v, 0, 1);
        p.props.remove(p.props.size() - 1);
        return at(s, u, f, v, du, dv, 1);
    }

    // ---- the Sunning Court

    /** The corner where the roof came in. */
    private static final double HU = 5.2, HV = -5.2;

    private static double spoiled(double u, double v) {
        return Math.hypot(u - HU, v - HV);
    }

    void court() {
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                int o = oct(u, v), near = Math.min(Math.abs(u), Math.abs(v));
                if (o > 16) continue;
                p.cell(u, v, o > 8 ? 0 : o > 5 ? -1 : -2);
                p.step(u, v);
                double s = spoiled(u, v) + Math.sin(u * 1.3 + ph) * 1.1 + Math.cos(v * 1.7 - ph) * 1.1;
                p.skin(u, v, o < 3 ? SKIN : o == 3 ? METAL : s < 2.6 ? MOSS : s < 4.8 ? OVER : o == 11 || o < 6 || near < 2 ? PATH : o == 16 && Math.sin(u * 2.1 + v * 1.3 + ph) > .5 ? OVER : GROUND);
                p.top(u, v, 99);
            }
        p.focus(0, 0);
    }

    void courtStory() {
        build();
        roof();
        order();
        disorder();
        p.doors();
    }

    /** Pillars stand in pairs of blocks at the eight corners of the middle. */
    private static boolean pier(int u, int v) {
        int a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
        return (a == 10 || a == 11) && (b == 4 || b == 5);
    }

    private void build() {
        for (int u = -20; u <= 20; u++)
            for (int v = -20; v <= 20; v++) {
                int o = oct(u, v), a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
                boolean in = o <= 16, door = door(u, v);
                if (o > 19) continue;
                // How far the corner that came down has spread along a wall.
                double hurt = Math.hypot(u - 12.5, v + 12.5) + Math.sin(u * 1.9 + v + ph) * 1.2;
                if (!in) {
                    for (int y = -7; y < 9; y++) {
                        boolean shop = a == 17 && b <= 2 && !door && y >= 0 && y < 4;
                        if (shop) continue;
                        put(u, y, v, y < 0 ? GROWTH : y > 0 && hurt < 4.5 && a + b < 27 ? hurt < 3 - y * .15 ? GROWTH : SPLIT : y == 0 ? PLINTH : y == 6 ? CORNICE : SHELL);
                    }
                    continue;
                }
                if (pier(u, v)) {
                    for (int y = 0; y < 14; y++) put(u, y, v, y == 0 ? PLINTH : y == 5 ? METAL : y == 8 || y == 13 ? CORNICE : PILLAR);
                    continue;
                }
                // Half columns down the walls, and a rib over to each from the pillar in front of it.
                boolean line = a >= 12 && (b == 4 || b == 5) && a - b > 4;
                if (a == 16 && b == 4 && !door) for (int y = 0; y < 7; y++) put(u, y, v, y == 0 ? PLINTH : y == 5 ? METAL : PILLAR);
                if (o >= 11) {
                    boolean ring = o == 11;
                    int from = !ring ? line && b == 4 ? 6 : 7 : a == 11 && b < 3 || a < 9 ? 6 : 5;
                    for (int y = from; y < 14; y++) {
                        if (!ring && y > 8) break;
                        put(u, y, v, !ring ? line && y == 6 ? VESSEL : VAULT : y == 8 || y == 13 ? CORNICE : y == from && y < 7 ? METAL : SHELL);
                    }
                }
            }
    }

    private static int under(int o) {
        return o > 9 ? 14 : o > 7 ? 15 : o > 5 ? 16 : 17;
    }

    /** Whether the sky shows. Below nothing is roof, and by how much. */
    private double open(int u, int v) {
        double a = Math.atan2(v - HV, u - HU);
        return Math.max(oct(u, v) <= 3 ? 1 : -9, 3.3 * (1 + .20 * Math.sin(a * 3 + ph) + .12 * Math.sin(a * 5 - ph)) - spoiled(u, v));
    }

    private void roof() {
        for (int u = -11; u <= 11; u++)
            for (int v = -11; v <= 11; v++) {
                int o = oct(u, v);
                if (o > 11) continue;
                double gone = open(u, v);
                boolean rib = u == 0 || v == 0 || Math.abs(u) == Math.abs(v), over = spoiled(u, v) < 4.5;
                // The ribs still cross the opening, and what hangs there hangs from them. All but one.
                if (gone > 0 && (!rib || over)) continue;
                int low = under(o) - (rib ? 1 : o == 4 ? 1 : 0);
                if (gone > 0) {
                    put(u, 16, v, VESSEL);
                    continue;
                }
                for (int y = low; y < 19; y++) put(u, y, v, rib && y == low ? VESSEL : o == 4 && y == low ? METAL : gone > -1.1 ? GROWTH : VAULT);
            }
        at(Sort.SKYLIGHT, 0, -2, 0, 0, 1, 3.2);
        at(Sort.SKYLIGHT, HU, -1, HV, 0, 1, 2.6);
    }

    // ---- how it was meant to be

    private void lit(int u, int y, int v, int level) {
        p.set(u, y, v, RoomPlan.GLIMMER + level);
    }

    private void order() {
        at(Sort.COROLLA, 0, 12.3, 0, 0, 1, 1);
        for (int k = 0; k < 3; k++) {
            int u = k == 0 ? 6 : -6, v = k == 1 ? -6 : 6;
            Prop t = stand(Sort.SUN_TREE, u, v, -u, -v);
            if (t == null) continue;
            for (int y = 1; y < 5; y++) p.set(u, y, v, RoomPlan.BARRIER);
            t.dead = k == 2;
        }
        int dim = rand.nextInt(4);
        for (int side = 0; side < 4; side++) {
            int du = side == 0 ? 1 : side == 2 ? -1 : 0, dv = side == 1 ? 1 : side == 3 ? -1 : 0, su = dv, sv = du;
            // A lamp on every other pillar, facing the middle.
            int lu = du * 9 + su * 4, lv = dv * 9 + sv * 4;
            boolean out = side == dim;
            at(Sort.SCONCE, du * 9.5 + su * 4.5, 3.2, dv * 9.5 + sv * 4.5, -du, -dv, 1).dead = out;
            if (!out) lit(lu, 3, lv, 14);
            for (int s = -1; s <= 1; s += 2) {
                boolean dark = rand.nextInt(4) != 0;
                at(Sort.WINDOW, du * 10.5 + su * s * 2, 9.2, dv * 10.5 + sv * s * 2, -du, -dv, 1).dead = dark;
                if (!dark) lit(du * 10 + su * s * 2, 10, dv * 10 + sv * s * 2, 8);
                if (rand.nextInt(3) > 0) stand(Sort.PLANTER, du * 9 + su * s * 5, dv * 9 + sv * s * 5, -du, -dv);
            }
            at(Sort.IVY, du * 10.5, 12.9, dv * 10.5, -du, -dv, 1);
            if (door(du * 17, dv * 17)) {
                for (int s = -1; s <= 1; s += 2) at(Sort.NOTICE, du * 16.5 + su * s * 6.5, 3, dv * 16.5 + sv * s * 6.5, -du, -dv, 1);
                continue;
            }
            shop(du, dv, su, sv);
        }
        for (int s = -1; s <= 1; s += 2) {
            Prop l = stand(Sort.LAMP, 3 * s, 8 * s, 0, -s);
            if (l == null) continue;
            l.dead = s > 0;
            if (s < 0) lit(3 * s, 2, 8 * s, 11);
        }
        for (int k = 0; k < 4; k++) {
            int s = k < 2 ? 1 : -1, u = k % 2 == 0 ? 7 * s : 3 * s, v = k % 2 == 0 ? 3 * s : -7 * s;
            if (spoiled(u, v) < 5 || p.busy(u, v) || !p.clear(u, v, 0)) continue;
            boolean across = Math.abs(u) > Math.abs(v);
            stand(Sort.BENCH, u, v, across ? -Math.signum(u) : 0, across ? 0 : -Math.signum(v));
        }
        // Everything that hangs over the pool hangs by one of these.
        for (int k = 0; k < 3; k++) {
            double a = .6 + k * 2.2 + rand.nextDouble() * .4;
            int u = (int) Math.round(Math.cos(a) * 10), v = (int) Math.round(Math.sin(a) * 10);
            to(at(Sort.CABLE, 0, 15.2, 0, 0, 1, 1.6), u, 12, v);
        }
    }

    /** One side with no way out of it, so somebody put a business there. */
    private void shop(int du, int dv, int su, int sv) {
        boolean shut = rand.nextInt(3) == 0;
        at(Sort.VITRINE, du * 16.5, 0, dv * 16.5, -du, -dv, 1).dead = shut;
        if (!shut) for (int s = -1; s <= 1; s += 2) lit(du * 16 + su * s, 1, dv * 16 + sv * s, 12);
        for (int s = -1; s <= 1; s += 2) {
            Prop t = stand(Sort.TABLE, du * 13 + su * s * 2, dv * 13 + sv * s * 2, 1, 0);
            if (t != null) t.dead = shut && s > 0;
            stand(Sort.PLANTER, du * 15 + su * s * 4, dv * 15 + sv * s * 4, -du, -dv);
            // One of the shutters next door is watching.
            if (s > 0) at(Sort.SHUTTER, du * 16.5 + su * 6.5, 3.2, dv * 16.5 + sv * 6.5, -du, -dv, 1);
            else {
                to(at(Sort.PIPE, du * 16.5 - su * 6, 0, dv * 16.5 - sv * 6, -du, -dv, 1), du * 16.5 - su * 6, 6, dv * 16.5 - sv * 6);
                if (stand(Sort.CRATES, du * 15 - su * 6, dv * 15 - sv * 6, -du, -dv) == null) at(Sort.IVY, du * 16.5 - su * 7, 5.8, dv * 16.5 - sv * 7, -du, -dv, 1);
            }
        }
    }

    // ---- what has happened to it since

    private boolean ground(int u, int v) {
        return p.h(u, v) > RoomPlan.OPEN && p.h(u, v) != RoomPlan.OUT && !door(u, v);
    }

    private void disorder() {
        stand(Sort.FALLEN, 6, -6, 1, 0);
        for (int i = 0; i < 7; i++) {
            double a = i * .9 + ph, d = 2.4 + i % 3 * 1.1;
            int u = (int) Math.round(HU + Math.cos(a) * d), v = (int) Math.round(HV + Math.sin(a) * d);
            if (oct(u, v) > 3 && ground(u, v)) at(Sort.RUBBLE, u, p.h(u, v), v);
        }
        // The rib that was over it, down at one end.
        to(at(Sort.BEAM, 8.6, 13.4, -1.6, 0, 1, 1), 2.6, -.8, -8.4);
        for (int i = 0; i < 3; i++) p.set(3 + i / 2, p.h(3 + i / 2, -8 + i), -8 + i, RoomPlan.BARRIER);
        // Out of the broken wall, and down to where the food is.
        for (int k = -1; k <= 1; k++) {
            int n = 14;
            double[][] path = new double[n][];
            double thick = k == 0 ? .42 : .28;
            for (int i = 0; i < n; i++) {
                double t = i / (n - 1.), d = 13.4 - t * 11.6, side = k * (2.6 - t * 1.9) + Math.sin(t * 7 + k * 2 + ph) * .55;
                double u = d * .92 + side * .7, v = -d * .92 + side * .7;
                int f = p.h((int) Math.round(u), (int) Math.round(v));
                path[i] = new double[]{wx(u, v), (f <= RoomPlan.OPEN || f == RoomPlan.OUT || i == 0 ? 1.4 : f) + thick * .35, wz(u, v), thick * (1 - t * .5)};
            }
            for (int r = 0; r < 2; r++) for (int i = 1; i < n - 1; i++) path[i][1] = Math.max(path[i][1], (path[i - 1][1] + path[i + 1][1]) / 2);
            p.propAt(Sort.ROOT, path[n / 2][0], path[n / 2][1], path[n / 2][2], 0, 1).path = path;
        }
        for (int i = 0; i < 9; i++) {
            double a = i * .7 + ph, u = HU + Math.cos(a) * 4.2, v = HV + Math.sin(a) * 4.2;
            int o = oct((int) Math.round(u), (int) Math.round(v));
            if (o < 11 && o > 3) at(Sort.DROOP, u, under(o) + .2, v);
        }
        // Rooted wherever people used to turn a corner.
        for (int k = 0; k < 4; k++) {
            int u = k < 2 ? 11 : -11, v = k % 2 == 0 ? 10 : -10;
            if (k == 1) {
                u = 9;
                v = -10;
            }
            stand(Sort.FLYTRAP, u, v, -Math.signum(u), 0);
            for (int j = 0; j < 3; j++) {
                int a = u + rand.nextInt(5) - 2, b = v + rand.nextInt(5) - 2;
                if (ground(a, b) && !p.busy(a, b)) at(j == 0 ? Sort.FERN : Sort.GRASS, a, p.h(a, b), b);
            }
        }
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            if (!ground(u, v) || p.busy(u, v)) continue;
            int m = p.skinOf(u, v), k = rand.nextInt(20);
            if (m == MOSS && k < 13 || m == OVER && k < 5) at(k == 0 ? Sort.FERN : k < 4 ? Sort.BLOOM : Sort.GRASS, u, p.h(u, v), v);
            else if (spoiled(u, v) < 8 && k < 5 || k == 0) at(Sort.LITTER, u, p.h(u, v), v);
        }
    }
}
