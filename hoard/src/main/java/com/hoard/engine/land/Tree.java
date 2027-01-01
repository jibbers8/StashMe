package com.hoard.engine.land;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Grows one tree at a time the way its kind grows: a foot that spreads over the ground, a trunk that gets thinner by as much as it gives to
 * its limbs, limbs that go out and then up to the light, and leaves in separate clumps where limbs end, with sky between. It is
 * drawn into a box of its own first, so that many can be grown at once and put into the country in order.
 */
final class Tree {
    /** What a grown tree comes to: where each cell goes and what it is. */
    static final class Grown {
        int[] at;
        short[] what;
        int x, y, z;
    }

    private static final int UP = 1, DOWN = 2, NORTH = 4, SOUTH = 8, WEST = 16, EAST = 32;

    private final int wide, tall, half;
    private final short[] box;
    private final int[] used;
    private int many;
    /** How far below the foot the box begins. */
    private static final int UNDER = 14;

    private final Terrain t;
    private int ox, oy, oz;
    private Random r;
    private Vox bark, moss;
    private Vox[] leaf;
    /** How many of its leaves it has lost, 0 to 1. */
    double bare;
    /**
     * Which way it has grown: 0 round, 1 broad and flat on top, 2 drawn up between others, 3 leaning out to one side for the light, 4 old and dead
     * at the top; anything below 0 leaves it to the seed. Woods gives no two that stand together the same.
     */
    int form = -1;
    static final int FORMS = 5;
    /** Whether the sky shows through its clumps. */
    private boolean airy;
    private final List<double[]> clumps = new ArrayList<double[]>();

    Tree(Terrain t, int wide, int tall) {
        this.t = t;
        this.wide = wide;
        this.tall = tall;
        half = wide / 2;
        box = new short[wide * wide * tall];
        used = new int[wide * wide * tall];
    }

    private void begin(int x, int y, int z, long seed, Vox bark, Vox moss, Vox... leaf) {
        ox = x;
        oy = y;
        oz = z;
        r = new Random(seed * 7919 + x * 31L + z * 1013L);
        this.bark = bark;
        this.moss = moss;
        this.leaf = leaf;
        clumps.clear();
        airy = false;
        many = 0;
    }

    private int form(long seed, double age) {
        int f = form >= 0 ? form : Math.floorMod(Noise.hash((int) seed, 415, 1), FORMS);
        return f == 4 && age < .6 ? 2 : f;
    }

    private static boolean leafy(short cell) {
        return cell != 0 && Vox.of(cell & 0xFFFF).look == Vox.Look.LEAF;
    }

    /** Leaves that hang on to nothing go: whatever no wood can be reached from, and single ones that touch no other by a side. */
    private void shake() {
        boolean[] held = new boolean[box.length];
        int[] next = new int[many];
        int n = 0, row = wide, floor = wide * wide;
        for (int i = 0; i < many; i++) {
            int k = used[i];
            if (box[k] == 0 || leafy(box[k])) continue;
            held[k] = true;
            next[n++] = k;
        }
        for (int i = 0; i < n; i++)
            for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) for (int a = -1; a <= 1; a++) {
                int k = next[i] + a + c * row + b * floor;
                if (k < 0 || k >= box.length || held[k] || !leafy(box[k])) continue;
                held[k] = true;
                next[n++] = k;
            }
        for (int i = 0; i < many; i++) {
            int k = used[i];
            if (!leafy(box[k])) continue;
            boolean alone = airy;
            for (int d = 0; d < 6 && alone; d++) {
                int o = k + (d == 0 ? 1 : d == 1 ? -1 : d == 2 ? row : d == 3 ? -row : d == 4 ? floor : -floor);
                if (o >= 0 && o < box.length && box[o] != 0) alone = false;
            }
            if (alone || !held[k]) box[k] = 0;
        }
    }

    private Grown end() {
        shake();
        Grown g = new Grown();
        g.x = ox - half;
        g.y = oy - UNDER;
        g.z = oz - half;
        int n = 0;
        for (int i = 0; i < many; i++) if (box[used[i]] != 0) n++;
        g.at = new int[n];
        g.what = new short[n];
        n = 0;
        for (int i = 0; i < many; i++) {
            int k = used[i];
            if (box[k] == 0) continue;
            g.at[n] = k % wide | k / wide % wide << 8 | k / wide / wide << 16;
            g.what[n++] = box[k];
            box[k] = 0;
        }
        return g;
    }

    private int index(int x, int y, int z) {
        x += half;
        z += half;
        y += UNDER;
        return x < 0 || z < 0 || y < 0 || x >= wide || z >= wide || y >= tall ? -1 : x + wide * (z + wide * y);
    }

    private int get(int x, int y, int z) {
        int i = index(x, y, z);
        return i < 0 ? 0 : box[i] & 0xFFFF;
    }

    private void set(int x, int y, int z, int cell) {
        int i = index(x, y, z);
        if (i < 0) return;
        if (box[i] == 0) used[many++] = i;
        box[i] = (short) cell;
    }

    private double rand(double from, double to) {
        return from + r.nextDouble() * (to - from);
    }

    private static int floor(double d) {
        return (int) Math.floor(d);
    }

    /** The ground here, counted from the foot of the tree: the first cell that is not ground. */
    private int ground(int x, int z) {
        return t.top(ox + x, oz + z) + 1 - oy;
    }

    // ---- wood

    private static boolean full(int cell) {
        return cell != 0 && cell >> 8 == 0 && Vox.of(cell).look == Vox.Look.SOLID;
    }

    private void wood(int x, int y, int z, double side) {
        // Moss is on the side away from the sun and low down
        boolean green = moss != bark && y < 7 && side < -.2 && Noise.value((ox + x) / 3.0, (oy + y) / 3.0, (oz + z) / 3.0, 401) > .36 + y * .035;
        set(x, y, z, (green ? moss : bark).cell());
    }

    /** A round length of wood that gets thinner, down to a branch 4 pixels through. */
    private void limb(double ax, double ay, double az, double bx, double by, double bz, double from, double to) {
        double l = Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az));
        int n = Math.max(1, (int) Math.ceil(l * 2.2));
        int px = floor(ax), py = floor(ay), pz = floor(az);
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n, x = ax + (bx - ax) * f, y = ay + (by - ay) * f, z = az + (bz - az) * f, q = from + (to - from) * f;
            int tx = floor(x), ty = floor(y), tz = floor(z);
            if (q >= .72) {
                int m = (int) Math.ceil(q);
                for (int dy = -m; dy <= m; dy++)
                    for (int dz = -m; dz <= m; dz++)
                        for (int dx = -m; dx <= m; dx++) {
                            double ex = tx + dx + .5 - x, ey = ty + dy + .5 - y, ez = tz + dz + .5 - z;
                            if (ex * ex + ey * ey + ez * ez <= q * q + .04) wood(tx + dx, ty + dy, tz + dz, ez / q);
                        }
            } else walk(px, py, pz, tx, ty, tz, q >= .42 ? 2 : q >= .24 ? 1 : 0);
            px = tx;
            py = ty;
            pz = tz;
        }
    }

    /** From one cell to another a side at a time. @param how 2 whole blocks, 1 half as thick, 0 a twig */
    private void walk(int x, int y, int z, int tx, int ty, int tz, int how) {
        if (how == 2) wood(x, y, z, 0);
        while (x != tx || y != ty || z != tz) {
            int ax = Math.abs(tx - x), ay = Math.abs(ty - y), az = Math.abs(tz - z), dx = 0, dy = 0, dz = 0;
            if (ax >= az && ax >= ay) dx = Integer.signum(tx - x);
            else if (az >= ay) dz = Integer.signum(tz - z);
            else dy = Integer.signum(ty - y);
            int nx = x + dx, ny = y + dy, nz = z + dz;
            if (how == 2) wood(nx, ny, nz, 0);
            else {
                int way = dy > 0 ? UP : dy < 0 ? DOWN : dz < 0 ? NORTH : dz > 0 ? SOUTH : dx < 0 ? WEST : EAST, back = way == UP || way == NORTH || way == WEST ? way << 1 : way >> 1;
                arm(x, y, z, way, how);
                arm(nx, ny, nz, back, how);
            }
            x = nx;
            y = ny;
            z = nz;
        }
    }

    private void arm(int x, int y, int z, int way, int how) {
        int c = get(x, y, z);
        if (full(c)) return;
        int arms = way, was = c >> 8;
        if (was >= Form.TWIG0.ordinal() && was <= Form.LIMB63.ordinal()) {
            was -= Form.TWIG0.ordinal();
            arms |= was & 63;
            if (was >= 64) how = 1;
        }
        set(x, y, z, bark.cell(how == 1 ? Form.limb(arms) : Form.twig(arms)));
    }

    /**
     * The trunk widens into the ground: in ridges that run down into the roots, with hollows between them, steep above and flat below. Roots run on from
     * there over the ground, high against the trunk and sinking as they go, and all of it comes down to the ground on every side.
     */
    private void foot(double thick, int roots, double reach) {
        foot(thick, roots, reach, 99);
    }

    /** @param most the trunk itself is no higher than this, and so its foot is not either */
    private void foot(double thick, int roots, double reach, int most) {
        double turn = rand(0, 6.28);
        double[] ways = new double[roots], far = new double[roots], bends = new double[roots];
        for (int k = 0; k < roots; k++) {
            ways[k] = turn + (k + rand(-.3, .3)) * 6.2832 / roots;
            far[k] = reach * rand(.6, 1.2);
            bends[k] = rand(-.5, .5);
        }
        int m = (int) Math.ceil(thick * 1.95 + 1);
        for (int z = -m; z <= m; z++)
            for (int x = -m; x <= m; x++) {
                double dx = x + .5 - fx, dz = z + .5 - fz, d = Noise.far(dx, dz), ridge = 0;
                for (int k = 0; k < roots; k++) {
                    double off = Math.abs(dx * Math.sin(ways[k]) - dz * Math.cos(ways[k])) / (.55 + .22 * thick);
                    if (dx * Math.cos(ways[k]) + dz * Math.sin(ways[k]) > 0) ridge = Math.max(ridge, Math.exp(-off * off));
                }
                double broad = thick * (.3 + .6 * ridge) + .1, f = (d - thick) / broad;
                if (f > 1) continue;
                int g = ground(x, z);
                if (f > 0 && (g < -5 || g > 4)) continue;
                double up = f <= 0 ? 1 : Math.min(most, thick * (1.1 + 1.5 * ridge)) * (1 - f) * (1 - f) + Math.min(2, g) * f;
                int high = f <= 0 ? 1 : (int) Math.floor(up + .25);
                boolean half = f > 0 && high >= g && up + .25 - high > .5;
                // Where it has run out the lawn begins, and not a ring of bark let into it
                if (f > 0 && high <= g && !half) continue;
                // No stilts on a slope: what is out from the trunk begins at the ground there
                for (int y = Math.min(0, g) - 1; y < high; y++) wood(x, y, z, dz / thick);
                if (half && get(x, high, z) == 0) set(x, high, z, bark.cell(Form.SLAB));
            }
        // A young one has no more than a few humps round it, not on every side
        if (roots == 0 && thick < .8) for (int k = 0; k < 4; k++) {
            int x = k == 0 ? 1 : k == 1 ? -1 : 0, z = k == 2 ? 1 : k == 3 ? -1 : 0, g = ground(x, z);
            float n = Noise.at(ox + x, 416, oz + z);
            if (n < .7 && Math.abs(g) < 2 && get(x, g, z) == 0) set(x, g, z, bark.cell(n < .38 ? Form.SLAB : Form.LAYER2));
        }
        for (int k = 0; k < roots; k++) {
            double a = ways[k], l = far[k], bend = bends[k], x = fx + Math.cos(a) * thick * .8, z = fz + Math.sin(a) * thick * .8;
            for (double s = 0; s < l; s += .5) {
                double f = s / l;
                x += Math.cos(a + bend * f) * .5;
                z += Math.sin(a + bend * f) * .5;
                int cx = floor(x), cz = floor(z), g = ground(cx, cz), high = (int) Math.round((1 - f) * (1 - f) * thick * 1.5);
                if (g < -5 || g > 4) break;
                for (int y = g - 1; y < g + high; y++) wood(cx, y, cz, Math.sin(a));
                if (high == 0) {
                    // The last of it is only a hump in the grass
                    if (f < .92 && get(cx, g, cz) == 0) set(cx, g, cz, bark.cell(f < .75 ? Form.SLAB : Form.LAYER2));
                } else if (thick > 1.6 && f < .5) {
                    int wx = floor(x - Math.sin(a) * .8), wz = floor(z + Math.cos(a) * .8), wg = ground(wx, wz);
                    for (int y = wg - 1; y < wg + high - 1; y++) wood(wx, y, wz, Math.sin(a));
                }
            }
        }
    }

    /** Where the trunk's middle is in its cell: thick ones an even number of blocks through stand on a corner. */
    private double fx = .5, fz = .5;

    // ---- leaves

    /** One cloud of leaves: domed on top, flatter beneath, ragged all over and hollow. */
    private void clump(double x, double y, double z, double wide, double high, int which) {
        int m = (int) Math.ceil(wide + 1), h = (int) Math.ceil(high + 1);
        for (int b = -h; b <= h; b++)
            for (int c = -m; c <= m; c++)
                for (int a = -m; a <= m; a++) {
                    int cx = floor(x) + a, cy = floor(y) + b, cz = floor(z) + c;
                    double ex = (cx + .5 - x) / wide, ey = (cy + .5 - y) / high, ez = (cz + .5 - z) / wide;
                    if (ey < 0) ey *= 1.5;
                    double d = Math.sqrt(ex * ex + ey * ey + ez * ez);
                    if (d > 1.45) continue;
                    d += (Noise.value((ox + cx) / 2.3, (oy + cy) / 2.1, (oz + cz) / 2.3, 402) - .5) * .85;
                    if (d > 1 || d < .3 && wide > 2.4) continue;
                    if (airy && wide > 1.7 && Noise.value((ox + cx) / 2.9, (oy + cy) / 2.5, (oz + cz) / 2.9, 417) > .62) continue;
                    if (get(cx, cy, cz) != 0) continue;
                    set(cx, cy, cz, leaf[which].cell());
                    // Ragged underneath
                    if (ey < -.2 && Noise.at(ox + cx, 407, oz + cz) < .3 && get(cx, cy - 1, cz) == 0) set(cx, cy - 1, cz, leaf[which].cell());
                }
    }

    /** Leaves for a branch that ends here, unless there are some near already: gaps are what make it a tree. */
    private void bunch(double x, double y, double z, double wide, double flat) {
        for (double[] c : clumps) {
            double d = Math.sqrt((c[0] - x) * (c[0] - x) + (c[1] - y) * (c[1] - y) * 2.2 + (c[2] - z) * (c[2] - z));
            if (d < (c[3] + wide) * .5) return;
        }
        clumps.add(new double[]{x, y, z, wide});
        if (r.nextDouble() < bare) {
            // Twigs, where the leaves have gone. With numbers of their own, or every tree after this would be another.
            Random own = new Random(Noise.hash(ox + floor(x), oy + floor(y), oz + floor(z)));
            for (int k = 0; k < 5; k++) {
                double a = own.nextDouble() * Math.PI * 2, l = 1.2 + own.nextDouble() * wide * .8;
                limb(x, y, z, x + Math.cos(a) * l, y + own.nextDouble() * l * .9, z + Math.sin(a) * l, .15, .1);
            }
            return;
        }
        clump(x, y, z, wide, Math.max(1.3, wide * flat), leaf.length == 1 || r.nextDouble() > .3 ? 0 : 1 + r.nextInt(leaf.length - 1));
    }

    /** How a kind of tree behaves. */
    private static final class Habit {
        /** How much limbs wander, how much they turn up to the light, how often they fork, how flat leaves lie, how big the clumps are. */
        final double wander, light, fork, flat, leaf;
        /** How much of a limb is bare before it divides. */
        double bare = .16;

        Habit(double wander, double light, double fork, double flat, double leaf) {
            this.wander = wander;
            this.light = light;
            this.fork = fork;
            this.flat = flat;
            this.leaf = leaf;
        }
    }

    private static final Habit OAK = new Habit(.42, .05, .7, .86, 1.12), BEECH = new Habit(.2, .1, .6, .74, 1.1), APPLE = new Habit(.55, .1, .6, .85, .9);

    private void branch(double x, double y, double z, double dx, double dy, double dz, double length, double thick, Habit h, int depth) {
        double gone = 0, step = 1.5, side = r.nextBoolean() ? 1 : -1, since = 0;
        while (gone < length) {
            double f = gone / length, q = thick * (1 - .72 * f), nx = x + dx * step, ny = y + dy * step, nz = z + dz * step;
            limb(x, y, z, nx, ny, nz, q, thick * (1 - .72 * Math.min(1, (gone + step) / length)));
            x = nx;
            y = ny;
            z = nz;
            gone += step;
            since += step;
            dx += rand(-h.wander, h.wander) * .7;
            dz += rand(-h.wander, h.wander) * .7;
            dy += rand(-h.wander, h.wander) * .4 + h.light * (dy < .55 ? 1 : -.6);
            double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= l;
            dy /= l;
            dz /= l;
            if (depth > 0 && f > (depth == 3 ? h.bare : .16) && since > 2 && r.nextDouble() < h.fork + .2 * (since - 2)) {
                double a = Math.atan2(dz, dx) + side * rand(.6, 1.15), up = rand(0, .65) + (h == SORROW ? .15 : 0), o = Math.sqrt(1 - up * up);
                branch(x, y, z, Math.cos(a) * o, up, Math.sin(a) * o, (length - gone) * rand(.55, .85) + 1.5, q * .68, h, depth - 1);
                side = -side;
                since = 0;
            }
        }
        bunch(x, y + .4, z, Math.min(h.leaf > 1.3 ? 7 : 5, (1.5 + .13 * length + .5 * r.nextDouble()) * h.leaf + (depth > 1 ? .7 : 0)), h.flat);
    }

    /** A limb with nothing on it any more. */
    private void dead(double x, double y, double z, double a, double length, double thick) {
        dead(x, y, z, a, length, thick, 0);
    }

    /** @param up how much more steeply it goes */
    private void dead(double x, double y, double z, double a, double length, double thick, double up) {
        Vox was = bark;
        if (r.nextInt(3) > 0) bark = Vox.DEAD_WOOD;
        double dx = Math.cos(a), dy = rand(.1, .5) + up, dz = Math.sin(a);
        for (double g = 0; g < length; g += 1.4) {
            double q = thick * (1 - .8 * g / length);
            limb(x, y, z, x + dx * 1.4, y + dy * 1.4, z + dz * 1.4, q, q * .85);
            x += dx * 1.4;
            y += dy * 1.4;
            z += dz * 1.4;
            dy += rand(-.35, .45);
            dx += rand(-.3, .3);
            dz += rand(-.3, .3);
            if (g > 1 && r.nextDouble() < .55) {
                double b = a + (r.nextBoolean() ? 1 : -1) * rand(.6, 1.4), l = rand(1.5, 3.5);
                limb(x, y, z, x + Math.cos(b) * l, y + rand(0, 2), z + Math.sin(b) * l, .2, .1);
            }
        }
        bark = was;
    }

    private void stand(double thick) {
        boolean even = thick > .8 && Math.round(thick * 2) % 2 == 0;
        fx = fz = even ? 0 : .5;
    }

    // ---- kinds

    /** @param age 0 young to 1 as old as they get */
    Grown oak(int x, int y, int z, long seed, double age, Vox... leaves) {
        begin(x, y, z, seed, Vox.OAK_BARK, Vox.OAK_MOSS, leaves);
        double thick = .5 + age * rand(1.45, 2.1), high = 9 + 16 * age * rand(.85, 1.12), fork = high * rand(.24, .34) + 1, reach = high * rand(.4, .5);
        int form = form(seed, age);
        airy = true;
        if (form == 1) {
            high -= (high - fork) * .2;
            reach *= 1.08;
        } else if (form == 2) {
            fork *= 1.28;
            reach *= .76;
        }
        stand(thick);
        double lx = rand(-.16, .16), lz = rand(-.16, .16), px = fx, pz = fz, sun = Math.atan2(lz, lx);
        if (form == 3) {
            lx = Math.cos(sun) * .24;
            lz = Math.sin(sun) * .24;
        }
        if (thick >= .8) foot(thick, 4 + (int) (age * 4), 1.5 + thick * 2.2);
        else foot(.5, 0, 0);
        // The trunk, not quite straight
        int parts = 4;
        double bx = rand(-.5, .5) * thick, bz = rand(-.5, .5) * thick;
        for (int i = 0; i < parts; i++) {
            double f = (i + 1) / (double) parts, nx = fx + lx * fork * f + Math.sin(f * 3.1) * bx, nz = fz + lz * fork * f + Math.sin(f * 3.1) * bz;
            limb(px, fork * i / parts, pz, nx, fork * f, nz, thick * (1 - .06 * i), thick * (1 - .06 * (i + 1)));
            px = nx;
            pz = nz;
        }
        // Limbs from nearly level to nearly upright, each as long as it takes to reach the outside of a dome, so that the crown is round from every side
        int limbs = 6 + (int) (age * 3) + r.nextInt(2);
        double turn = rand(0, 6.28), tall = high - fork, wide = reach * rand(.95, 1.15), deep = tall * .62, mid = tall * .4;
        for (int k = 0; k < limbs; k++) {
            double a = turn + k * 2.4 + rand(-.3, .3), up = Math.min(.97, .16 + .84 * (k + rand(.1, .7)) / limbs), o = Math.sqrt(1 - up * up);
            double A = o * o / (wide * wide) + up * up / (deep * deep), B = -up * mid / (deep * deep), C = mid * mid / (deep * deep) - 1, l = (-B + Math.sqrt(B * B - A * C)) / A * rand(.8, 1);
            if (form == 3) l *= .82 + .3 * Math.cos(a - sun) * o;
            double from = fork * rand(.82, 1.02) + tall * .12 * k / limbs, q = thick * rand(.42, .6);
            // The top of an old one dies first, and stands out of the leaves like horns
            if (form == 4 && k >= limbs - (age > .75 ? 2 : 1)) {
                limb(px, from, pz, px + Math.cos(a) * o * l * .5, from + up * l * .5, pz + Math.sin(a) * o * l * .5, q, q * .6);
                dead(px + Math.cos(a) * o * l * .5, from + up * l * .5, pz + Math.sin(a) * o * l * .5, a, .34 * l, q * .6, .45);
            } else branch(px, from, pz, Math.cos(a) * o, up, Math.sin(a) * o, Math.max(2, l - 2), q, OAK, age > .35 ? 2 : 1);
        }
        if (age > .5) for (int k = r.nextInt(3); k > 0; k--) dead(px, fork * rand(.6, .95), pz, rand(0, 6.28), rand(4, 7), .5);
        return end();
    }

    Grown beech(int x, int y, int z, long seed, double age, Vox... leaves) {
        begin(x, y, z, seed, Vox.BEECH_BARK, Vox.BEECH_BARK, leaves);
        double thick = .5 + age * rand(.9, 1.35), high = 11 + 17 * age * rand(.85, 1.12), fork = high * rand(.34, .46);
        int form = form(seed, age);
        airy = true;
        // Drawn up, or parted low into a few that stand close
        if (form == 2) fork *= 1.25;
        else if (form == 1 && high > 15) fork = Math.max(5, fork * .6);
        stand(thick);
        double px = fx, pz = fz;
        if (thick >= .8) foot(thick, 5 + r.nextInt(3), 1 + thick * 1.8);
        else foot(.5, 0, 0);
        double lx = rand(-.07, .07), lz = rand(-.07, .07);
        if (form == 3) {
            lx *= 2.2;
            lz *= 2.2;
        }
        limb(px, 0, pz, px + lx * fork, fork, pz + lz * fork, thick, thick * .86);
        px += lx * fork;
        pz += lz * fork;
        int limbs = 3 + r.nextInt(2) + (age > .6 ? 1 : 0);
        double turn = rand(0, 6.28);
        for (int k = 0; k < limbs; k++) {
            double a = turn + (k + rand(-.25, .25)) * 6.2832 / limbs, up = k == 0 ? .96 : form == 1 ? rand(.8, .93) : rand(.62, .86), o = Math.sqrt(1 - up * up);
            double from = fork * rand(.88, 1), l = (high - fork) * (k == 0 ? 1 : rand(.8, 1.02)), q = thick * rand(.48, .6);
            // One side of an old one has gone, and the sky stands in the gap
            if (form == 4 && k == limbs - 1) dead(px, from, pz, a, l * .5, q, .5);
            else branch(px, from, pz, Math.cos(a) * o, up, Math.sin(a) * o, l, q, BEECH, age > .4 ? 2 : 1);
        }
        // Low sprays, nearly level
        for (int k = 0; k < 2 + age * 3; k++) {
            double a = rand(0, 6.28), f = form == 1 ? rand(.86, 1) : rand(.55, .95), l = rand(3, 5 + 3 * age);
            branch(fx + lx * fork * f, fork * f, fz + lz * fork * f, Math.cos(a), .12, Math.sin(a), l, .4, BEECH, 1);
        }
        return end();
    }

    Grown birch(int x, int y, int z, long seed, Vox... leaves) {
        begin(x, y, z, seed, Vox.BIRCH_BARK, Vox.BIRCH_BARK, leaves);
        int stems = 1 + (r.nextInt(3) == 0 ? 1 + r.nextInt(2) : 0);
        double turn = rand(0, 6.28);
        for (int s = 0; s < stems; s++) {
            double high = rand(11, 17), a = turn + s * 6.28 / stems, lean = stems == 1 ? rand(0, .1) : rand(.14, .26), px = .5 + (s > 0 ? Math.cos(a) * 1.2 : 0), pz = .5 + (s > 0 ? Math.sin(a) * 1.2 : 0), bend = rand(-.05, .05);
            for (int g = Math.min(0, ground(floor(px), floor(pz))) - 1; g < 0; g++) wood(floor(px), g, floor(pz), 0);
            double dx = Math.cos(a) * lean, dz = Math.sin(a) * lean;
            for (double q = 0; q < high; q += 1) {
                double thick = q < high * .62 ? .5 : q < high * .84 ? .3 : .15;
                limb(px, q, pz, px + dx, q + 1, pz + dz, thick, thick);
                px += dx;
                pz += dz;
                dx = dx * .985 + bend * .1 + rand(-.03, .03);
                dz = dz * .985 + rand(-.03, .03);
                if (q > high * .36 && r.nextDouble() < .62) {
                    double b = rand(0, 6.28), f = (q / high - .36) / .64, l = (1 - f * .75) * rand(2, 4.2);
                    double ex = px + Math.cos(b) * l, ey = q + l * rand(.4, .9), ez = pz + Math.sin(b) * l;
                    limb(px, q, pz, ex, ey, ez, .22, .12);
                    double w = rand(1.2, 1.8) * (1 - f * .25);
                    clump(ex, ey, ez, w, w * .95, r.nextInt(leaf.length));
                    // Its twigs hang
                    for (int n = 0; n < 3; n++) {
                        int hx = floor(ex + rand(-1.5, 1.5)), hz = floor(ez + rand(-1.5, 1.5));
                        for (int hy = floor(ey) - 1, d = r.nextInt(3); d >= 0; d--, hy--) if (get(hx, hy + 1, hz) != 0 && get(hx, hy, hz) == 0) set(hx, hy, hz, leaf[0].cell());
                    }
                }
            }
            clump(px, high, pz, 1.5, 1.9, 0);
        }
        return end();
    }

    /** @param snow how much of it is white, 0 to 1 */
    Grown pine(int x, int y, int z, long seed, double age, double snow) {
        begin(x, y, z, seed, Vox.PINE_BARK, Vox.PINE_BARK, Vox.PINE_LEAF);
        double high = 9 + 21 * age * rand(.85, 1.1), thick = age > .75 ? 1 : .5, wide = 2 + 3.6 * age * rand(.85, 1.15), bare = high * rand(.1, .24);
        stand(thick);
        foot(thick, age > .75 ? 5 : 0, 2.4);
        double lx = rand(-.02, .02), lz = rand(-.02, .02);
        limb(fx, 0, fz, fx + lx * high * .6, high * .6, fz + lz * high * .6, thick, thick > .8 ? .8 : .5);
        limb(fx + lx * high * .6, high * .6, fz + lz * high * .6, fx + lx * high, high - .5, fz + lz * high, .5, .5);
        // A few dead ones left from when it was smaller
        for (int k = r.nextInt(4); k > 0; k--) {
            double a = rand(0, 6.28), q = rand(1.5, Math.max(2, bare));
            limb(fx, q, fz, fx + Math.cos(a) * 2.4, q + rand(-.6, .6), fz + Math.sin(a) * 2.4, .15, .15);
        }
        double turn = rand(0, 6.28);
        for (double q = bare; q < high - 1; q += rand(1.7, 2.5)) {
            double f = (q - bare) / (high - bare), l = (wide * Math.pow(1 - f, .85) + .9) * rand(.78, 1.12), cx = fx + lx * q, cz = fz + lz * q;
            int boughs = l > 3 ? 6 : l > 1.8 ? 5 : 4;
            turn += .7;
            for (int k = 0; k < boughs; k++) {
                double a = turn + (k + rand(-.25, .25)) * 6.2832 / boughs, out = l * rand(.72, 1.1);
                if (r.nextInt(14) == 0) continue;
                for (double s = .5; s < out; s += .5) {
                    // Out and down, with the end turned up a little; broadest in the middle
                    double drop = s * .42 - Math.max(0, s - out * .7) * .5, broad = Math.sin(Math.min(1, s / out * 1.1) * 2.6) * Math.min(1.5, out * .32);
                    int ty = floor(q + .6 - drop);
                    for (double w = -broad; w <= broad; w += .5) {
                        int bx = floor(cx + Math.cos(a) * s - Math.sin(a) * w), bz = floor(cz + Math.sin(a) * s + Math.cos(a) * w);
                        if (get(bx, ty, bz) == 0) set(bx, ty, bz, Vox.PINE_LEAF.cell());
                    }
                }
            }
            for (int d = 0; d < 4; d++) {
                int bx = floor(cx) + (d == 0 ? 1 : d == 1 ? -1 : 0), bz = floor(cz) + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (get(bx, floor(q + 1), bz) == 0) set(bx, floor(q + 1), bz, Vox.PINE_LEAF.cell());
            }
        }
        int tx = floor(fx + lx * high), tz = floor(fz + lz * high), top = floor(high - .5);
        set(tx, top, tz, Vox.PINE_LEAF.cell());
        set(tx, top + 1, tz, Vox.PINE_LEAF.cell());
        for (int d = 0; d < 4; d++) set(tx + (d == 0 ? 1 : d == 1 ? -1 : 0), top - 1, tz + (d == 2 ? 1 : d == 3 ? -1 : 0), Vox.PINE_LEAF.cell());
        if (snow > 0) for (int i = 0; i < many; i++) {
            int k = used[i], up = k + this.wide * this.wide;
            if (Vox.of(box[k] & 255) != Vox.PINE_LEAF || up < box.length && box[up] != 0) continue;
            // Whole boughs of it, not every leaf for itself.
            if (Noise.value((ox + k % this.wide) / 3.0, k / this.wide / this.wide / 2.0, (oz + k / this.wide % this.wide) / 3.0, 405) < snow * .8) box[k] = (short) Vox.PINE_SNOW.cell();
        }
        return end();
    }

    /** Bent by the wind off the sea: bare along its back, with a few flat plates of needles streaming inland. */
    Grown coast(int x, int y, int z, long seed, double age) {
        begin(x, y, z, seed, Vox.PINE_BARK, Vox.PINE_BARK, Vox.COAST_LEAF);
        double thick = .5 + age * .55, high = 7 + 8 * age, dx = .05, dy = 1, dz = rand(-.12, .12);
        stand(thick);
        double px = fx, py = 0, pz = fz;
        foot(thick, thick > .8 ? 5 : 0, 3);
        int parts = (int) (high / 1.4);
        for (int i = 0; i < parts; i++) {
            double f = i / (double) parts, l = Math.sqrt(dx * dx + dy * dy + dz * dz), nx = px + dx / l * 1.5, ny = py + dy / l * 1.5, nz = pz + dz / l * 1.5;
            limb(px, py, pz, nx, ny, nz, thick * (1 - .5 * f), thick * (1 - .5 * f - .5 / parts));
            px = nx;
            py = ny;
            pz = nz;
            dx += .03 + .17 * f + rand(-.08, .1);
            dy -= .09 * f;
            dz += rand(-.12, .12);
            if (f > .42 && r.nextDouble() < .75) {
                double a = rand(-1, 1), g = rand(2.5, 5) * (.6 + age * .6), ex = px + Math.cos(a) * g, ey = py + rand(.2, 1.6), ez = pz + Math.sin(a) * g;
                limb(px, py, pz, ex, ey, ez, .35, .2);
                clump(ex + .8, ey + .5, ez, rand(1.9, 3.1), 1.25, 0);
            }
        }
        clump(px + 1, py + .5, pz, 3 + age, 1.5, 0);
        clump(px + 3.4, py - .4, pz + rand(-1.5, 1.5), 2.3, 1.1, 0);
        return end();
    }

    /** Of the marsh: short, thick and split, with long thin rods. @param alive how much is left on it */
    Grown willow(int x, int y, int z, long seed, double age, double alive) {
        boolean bare = alive <= .2 && Noise.at(x, 403, z) < .45;
        begin(x, y, z, seed, bare ? Vox.DEAD_WOOD : Vox.WILLOW_BARK, bare ? Vox.DEAD_WOOD : Vox.OAK_MOSS, Vox.WILLOW_LEAF);
        double thick = .8 + age * 1.2, high = 4 + age * 5, a = rand(0, 6.28), lean = rand(.1, .38);
        stand(thick);
        foot(thick, 5, 2 + thick * 2);
        double tx = fx + Math.cos(a) * lean * high, tz = fz + Math.sin(a) * lean * high;
        limb(fx, 0, fz, tx, high, tz, thick, thick * .8);
        int limbs = 4 + r.nextInt(4);
        for (int k = 0; k < limbs; k++) {
            double b = a + (k + rand(-.3, .3)) * 6.2832 / limbs, up = rand(.35, .9), l = rand(3.5, 6.5) * (.7 + age * .5), px = tx, py = high - rand(0, 1.5), pz = tz, dy = up;
            for (double g = 0; g < l; g += 1.2) {
                double q = thick * .45 * (1 - .75 * g / l), nx = px + Math.cos(b) * 1.2 * (1 - up * .5), ny = py + dy * 1.2, nz = pz + Math.sin(b) * 1.2 * (1 - up * .5);
                limb(px, py, pz, nx, ny, nz, q, q * .8);
                px = nx;
                py = ny;
                pz = nz;
                dy -= .16;
                b += rand(-.3, .3);
                int cx = floor(px), cy = floor(py), cz = floor(pz);
                if (g > 1) for (int n = 0; n < 2; n++) {
                    int hx = cx + r.nextInt(3) - 1, hz = cz + r.nextInt(3) - 1, down = 1 + r.nextInt(4 + (int) (high * .5));
                    if (alive > r.nextDouble()) {
                        if (get(hx, cy + 1, hz) == 0) set(hx, cy + 1, hz, Vox.WILLOW_LEAF.cell());
                        if (get(hx, cy, hz) == 0) set(hx, cy, hz, Vox.WILLOW_LEAF.cell());
                        for (int d = 1; d <= down && get(hx, cy - d, hz) == 0 && cy - d > ground(hx, hz); d++) set(hx, cy - d, hz, Vox.WILLOW_HANG.cell());
                    } else if (n == 0) limb(cx + .5, cy + .5, cz + .5, hx + .5, cy + .5 - Math.max(0, Math.min(down, cy - ground(hx, hz) - 1)), hz + .5, .15, .15);
                }
            }
        }
        return end();
    }

    Grown apple(int x, int y, int z, long seed, Vox... leaves) {
        begin(x, y, z, seed, Vox.APPLE_BARK, Vox.APPLE_BARK, leaves);
        stand(.5);
        foot(.5, 0, 0);
        double a = rand(0, 6.28), high = rand(2.4, 3.4), px = .5 + Math.cos(a) * .8, pz = .5 + Math.sin(a) * .8;
        limb(.5, 0, .5, px, high, pz, .5, .5);
        int limbs = 3 + r.nextInt(2);
        for (int k = 0; k < limbs; k++) {
            double b = a + (k + rand(-.25, .25)) * 6.2832 / limbs, up = rand(.3, .7);
            branch(px, high, pz, Math.cos(b), up, Math.sin(b), rand(3, 4.6), .45, APPLE, 1);
        }
        return end();
    }

    /** Holly or yew: leaves nearly down to the ground, in one dark uneven cone. */
    Grown yew(int x, int y, int z, long seed, double age) {
        begin(x, y, z, seed, Vox.PINE_BARK, Vox.OAK_MOSS, Vox.YEW_LEAF);
        double high = 5 + 9 * age, wide = 1.7 + 2.3 * age;
        stand(.5);
        foot(.5, 0, 0);
        limb(.5, 0, .5, .5, high * .8, .5, .5, .5);
        double turn = rand(0, 6.28);
        for (double q = 1.8; q < high; q += 1.5) {
            double f = q / high, w = wide * Math.pow(1 - f, .7) + .7;
            turn += 2.1;
            clump(.5 + Math.cos(turn) * w * .4, q, .5 + Math.sin(turn) * w * .4, w * rand(.8, 1.1), 1.7, 0);
        }
        clump(.5, high, .5, 1.1, 1.8, 0);
        return end();
    }

    private static final Habit SORROW = new Habit(.4, .075, .6, .74, 1.36);

    static {
        SORROW.bare = .36;
    }

    /**
     * The greatest oak in the world. Its trunk is five that grew into one and turn round each other as they go up; the middle one was
     * struck and stands dead among the rest. It is hollow at the foot, with a door to the south and a hole high on the side the evening comes in at.
     */
    Grown sorrow(int x, int y, int z) {
        begin(x, y, z, 70, Vox.SORROW_BARK, Vox.SORROW_BARK, Vox.SORROW_LEAF, Vox.OAK_GOLD, Vox.SORROW_LEAF, Vox.SORROW_LEAF);
        fx = fz = .5;
        // Roots first, so that the trunk covers where they begin: some along the ground, some coming down to it like legs
        for (int k = 0; k < 11; k++) {
            double a = 2.05 + (k + rand(-.25, .25)) * 6.2832 / 11, door = Math.abs(Math.atan2(Math.sin(a - Math.PI / 2), Math.cos(a - Math.PI / 2)));
            if (door < .42) continue;
            boolean leg = k % 3 == 1;
            double l = rand(15, 25), out = 6, high = leg ? rand(7, 10) : rand(3, 5), thick = rand(1.7, 2.5), bend = rand(-.06, .06), px = Math.cos(a) * out, pz = Math.sin(a) * out, py = high;
            for (double s = out; s < l; s += 1.5) {
                double f = (s - out) / (l - out);
                a += bend + rand(-.09, .09);
                double nx = px + Math.cos(a) * 1.5, nz = pz + Math.sin(a) * 1.5, g = ground(floor(nx), floor(nz));
                if (g > high + 6 || g < -6) break;
                double ny = g - .6 + (high + .6) * (leg ? Math.pow(1 - f, .8) * (1 - f * f) : Math.pow(1 - f, 2.2));
                limb(px, py, pz, nx, ny, nz, thick * (1 - .6 * f), thick * (1 - .6 * f) - .05);
                if (r.nextInt(5) == 0 && f > .2) {
                    double b = a + (r.nextBoolean() ? .8 : -.8);
                    double ex = nx + Math.cos(b) * 5, ez = nz + Math.sin(b) * 5;
                    limb(nx, ny, nz, ex, ground(floor(ex), floor(ez)) - .7, ez, thick * (1 - .6 * f) * .6, .75);
                }
                px = nx;
                py = ny;
                pz = nz;
            }
        }
        for (int b = -8; b <= 31; b++) {
            double t = Math.max(0, b), big = 6.1 - .045 * t + 5.2 * Math.exp(-t / 3.6), lobe = .09 + .2 * Math.exp(-t / 7), mx = Math.sin(t / 13) * 1.5, mz = Math.cos(t / 17) * 1.2 - 1.2;
            // The hollow: a room 9 across that closes to a chimney
            double room = b < 0 ? 0 : b < 13 ? 4.7 * Math.sqrt(1 - t * t / 176) + .5 * Noise.value(b / 2.0, 7, 409) : 0;
            for (int c = -15; c <= 15; c++)
                for (int a = -15; a <= 15; a++) {
                    double ex = a - mx, ez = c - mz, d = Noise.far(ex, ez), way = Math.atan2(ez, ex);
                    double edge = big * (1 + lobe * Math.cos(5 * (way - t * .055)) + lobe * .5 * Math.cos(8 * way + t * .05 + 1)) + (Noise.value(a / 2.6, b / 5.0, c / 2.6, 410) - .5) * 1.3;
                    if (d > edge) continue;
                    if (b < 0 && b < ground(a, c) - 3) continue;
                    if (d < room) continue;
                    // A pointed way in, wider at the foot
                    if (ez > 0 && b >= 0 && b < 8 && Math.abs(a + .3 * Math.sin(b)) < 2.7 - .036 * b * b) continue;
                    // Where a limb came off, long ago, to the west and north
                    double hy = b - 9.5 - d * .2, hw = ez * .958 - ex * -.287;
                    if (ex < -2 && hy * hy + Math.pow(ex * .287 * -1 + ez * .958 + .2, 2) < 2.4) continue;
                    set(a, b, c, (d < room + 1.2 ? Vox.HEARTWOOD : b < 9 && Noise.value((ox + a) / 3.0, b / 3.0, (oz + c) / 3.0, 411) + (ez < 0 ? .12 : -.1) > .64 ? Vox.OAK_MOSS : Vox.SORROW_BARK).cell());
                }
        }
        // Limbs, each as big as an oak
        double[][] arms = {{.35, .42, 33, 3}, {1.45, .3, 31, 2.6}, {2.65, .5, 34, 3.1}, {3.75, .3, 32, 2.8}, {4.75, .55, 31, 2.9}, {5.6, .34, 30, 2.6}, {.95, .84, 36, 2.7}, {3.2, .86, 39, 2.9}, {5.15, .88, 38, 2.6}};
        for (double[] q : arms) {
            double o = Math.sqrt(1 - q[1] * q[1]), from = q[1] > .7 ? 30 : rand(22, 28);
            branch(Math.sin(from / 13) * 1.5 + Math.cos(q[0]) * 3.4, from, Math.cos(from / 17) * 1.2 - 1.2 + Math.sin(q[0]) * 3.4, Math.cos(q[0]) * o, q[1], Math.sin(q[0]) * o, q[2], q[3], SORROW, 3);
        }
        // The one that was struck
        bark = moss = Vox.DEAD_WOOD;
        limb(1, 28, -1, 2.5, 47, -2.5, 3.2, 1.7);
        limb(2.5, 47, -2.5, 3.4, 58, -3, 1.4, .5);
        limb(2.5, 45, -2.5, -.5, 53, -5, .9, .45);
        bark = moss = Vox.SORROW_BARK;
        // What it keeps lit inside
        for (int c = -5; c <= 5; c++) for (int a = -5; a <= 5; a++) {
            if (get(a, 0, c) != 0 || Noise.far(a, c) > 5) continue;
            set(a, -1, c, (Noise.at(ox + a, 412, oz + c) < .6 ? Vox.MOSS : Vox.ROOTS).cell());
            if (Noise.at(ox + a, 413, oz + c) < (Noise.far(a, c) > 3 ? .5 : .1)) set(a, 0, c, Vox.GLOWCAP.cell());
        }
        dead(6, 17, 2, .5, 11, 1.1);
        dead(-3.6, 16, -1.5, 3.4, 11, .9);
        return end();
    }

    /** What is left when a pine or an oak has died standing: a spike with a few bare arms. */
    Grown snag(int x, int y, int z, long seed, double age, boolean pine) {
        begin(x, y, z, seed, Vox.DEAD_WOOD, Vox.DEAD_WOOD);
        double thick = age > .5 ? 1 : .5, high = 5 + age * 11 * rand(.7, 1.1);
        stand(thick);
        foot(thick, thick > .8 ? 4 : 0, 3);
        double lx = rand(-.08, .08), lz = rand(-.08, .08);
        limb(fx, 0, fz, fx + lx * high, high, fz + lz * high, thick, .5);
        limb(fx + lx * high, high, fz + lz * high, fx + lx * high + rand(-1, 1), high + 2.5, fz + lz * high + rand(-1, 1), .3, .15);
        for (int k = 0; k < 3 + age * 5; k++) {
            double q = rand(high * .35, high), a = rand(0, 6.28), l = pine ? rand(1.5, 3) : rand(2, 5);
            if (pine) limb(fx + lx * q, q, fz + lz * q, fx + lx * q + Math.cos(a) * l, q + rand(-1, .3), fz + lz * q + Math.sin(a) * l, .2, .12);
            else dead(fx + lx * q, q, fz + lz * q, a, l, .4);
        }
        return end();
    }

    /** A low round bush, of whatever leaf. */
    Grown bush(int x, int y, int z, long seed, double size, Vox wood, Vox... leaves) {
        begin(x, y, z, seed, wood, wood, leaves);
        int n = 1 + (int) (size * 3.2);
        for (int k = 0; k < n; k++) {
            double a = rand(0, 6.28), d = k == 0 ? 0 : rand(.8, 1.7) * size, cx = .5 + Math.cos(a) * d, cz = .5 + Math.sin(a) * d, w = rand(1.1, 1.8) * (.6 + size * .5);
            double g = ground(floor(cx), floor(cz));
            if (Math.abs(g) > 2) continue;
            limb(.5, 0, .5, cx, g + w * .4, cz, .15, .15);
            clump(cx, g + w * .45, cz, w, w * .85, k % leaf.length);
        }
        return end();
    }

    /** One that came down: the trunk lying, moss along the top, its roots in the air at one end and broken at the other. */
    Grown fallen(int x, int y, int z, long seed, double thick, double length) {
        begin(x, y, z, seed, Vox.FALLEN_X, Vox.FALLEN_X);
        boolean east = r.nextBoolean();
        bark = moss = east ? Vox.FALLEN_X : Vox.FALLEN_Z;
        double turn = rand(-.18, .18), ax = east ? 1 : turn, az = east ? turn : 1;
        int ex = floor(ax * length), ez = floor(az * length), g0 = ground(0, 0), g1 = ground(ex, ez);
        if (Math.abs(g1 - g0) > length * .4) return end();
        // It rests on whatever is highest under it
        double y0 = g0 + thick - .4, y1 = g1 + thick - .4, lift = 0;
        for (double f = 0; f <= 1; f += .05) lift = Math.max(lift, ground(floor(ex * f), floor(ez * f)) + thick - .6 - (y0 + (y1 - y0) * f));
        y0 += lift;
        y1 += lift;
        stand(thick);
        limb(fx, y0, fz, fx + ax * length, y1, fz + az * length, thick, thick * .72);
        int m = (int) Math.ceil(thick * 2.3);
        for (int b = -m; b <= m; b++)
            for (int c = -m; c <= m; c++) {
                double d = Noise.far(b + .5, c + .5) / (thick * 2.2), n = Noise.value((ox + b + c * 3) / 2.0, (oz + b * 2 - c) / 2.0, 404);
                int px = east ? -1 : c, pz = east ? c : -1, py = floor(y0) + b;
                if (d + (n - .5) * .9 > 1 || py < ground(px, pz) - 1) continue;
                set(px, py, pz, (d < .75 ? Vox.ROOTS : Vox.OAK_BARK).cell());
                if (d > .6 && n > .5) {
                    bark = Vox.OAK_BARK;
                    walk(px, py, pz, east ? -2 : c, py + (b > 0 ? 1 : 0), east ? c : -2, 0);
                }
            }
        return end();
    }

    Grown stump(int x, int y, int z, long seed, double thick) {
        begin(x, y, z, seed, Vox.OAK_BARK, Vox.OAK_MOSS);
        stand(thick);
        foot(thick, 5, thick * 2.4, 1);
        int m = (int) Math.ceil(thick);
        for (int a = -m; a <= m; a++)
            for (int c = -m; c <= m; c++) {
                if (Noise.far(a + .5 - fx, c + .5 - fz) > thick) continue;
                int up = 1 + (Noise.at(ox + a, 405, oz + c) > .7 ? 1 : 0);
                for (int b = 0; b < up; b++) wood(a, b, c, (c + .5 - fz) / thick);
                set(a, up, c, Vox.OAK_WOOD.cell());
            }
        return end();
    }
}
