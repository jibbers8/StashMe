package com.hoard.game.foe;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;
import com.hoard.game.world.LandBlock;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

/**
 * Finding the way on foot. Whoever walks is so many cells wide and so high; it can step up one block, drop down three, and would rather
 * not get wet. Everything here is asked of the country itself, and of the gates and props that stand in it as solid blocks.
 */
public final class Ways {
    /** Nowhere to stand. */
    public static final int NO = Integer.MIN_VALUE;
    private static final int LOOKS = 1400;
    /** How much looking all of them together may still do this tick, so that a crowd does not all think at once. */
    /** One for the server and one for the picture: they think on two threads, and villagers must not use up what the foes have. */
    private static final int[] budget = new int[2];
    private static final long[] budgetAt = {-1, -1};

    private Ways() {
    }

    // ---- what is solid

    private static int[] boxes(World w, int x, int y, int z) {
        int c = Hoard.land().cell(x, y, z);
        if (Vox.of(c).solid) return Form.of(c).boxes;
        if (y >= 0 && y < 256 && gate(w, x, y, z)) return Form.FULL.boxes;
        return null;
    }

    private static boolean gate(World w, int x, int y, int z) {
        if (w == null) return false;
        // Only what has been put there since: the country's own blocks have been asked already.
        net.minecraft.world.chunk.Chunk c = w.getChunkFromChunkCoords(x >> 4, z >> 4);
        net.minecraft.world.chunk.storage.ExtendedBlockStorage s = c.getBlockStorageArray()[y >> 4];
        if (s == null) return false;
        IBlockState b = s.get(x & 15, y & 15, z & 15);
        return b.getBlock() == Hoard.LAND && b.getValue(LandBlock.SORT) == 1;
    }

    public static boolean water(int x, int y, int z) {
        return Vox.of(Hoard.land().cell(x, y, z)) == Vox.WATER;
    }

    /** The highest thing in this cell, in eighths from its floor, or 0.. */
    private static int top(World w, int x, int y, int z) {
        int[] b = boxes(w, x, y, z);
        if (b == null) return 0;
        int t = 0;
        for (int i = 4; i < b.length; i += 6) t = Math.max(t, b[i]);
        return t;
    }

    /**
     * Where feet would be, in eighths of a block from the bottom of the world, if somebody this wide and high stood in this column with
     * them at about y; or {@link #NO}. Looks one block up and this many down.
     */
    public static int stand(World w, int x, int z, int feet, int up, int down, int wide, int high) {
        int from = feet + up * 8 >> 3, to = feet - down * 8 >> 3;
        for (int y = from; y >= to - 1; y--) {
            int t = top(w, x, y, z);
            if (t == 0) continue;
            int at = y * 8 + t;
            if (at > feet + up * 8 + 1) continue;
            if (at < feet - down * 8) return NO;
            return room(w, x, z, at, wide, high) ? at : NO;
        }
        return NO;
    }

    /** Whether a body fits here with its feet at this height. */
    private static boolean room(World w, int x, int z, int at, int wide, int high) {
        int y0 = at + 7 >> 3, y1 = at + high * 8 - 1 >> 3;
        for (int dx = -wide; dx <= wide; dx++)
            for (int dz = -wide; dz <= wide; dz++)
                for (int y = dx == 0 && dz == 0 ? at >> 3 : y0 + 1; y <= y1; y++) {
                    int[] b = boxes(w, x + dx, y, z + dz);
                    if (b == null) continue;
                    // The floor itself does not count.
                    for (int i = 0; i < b.length; i += 6) if (y * 8 + b[i + 4] > at + (dx == 0 && dz == 0 ? 0 : 8)) return false;
                }
        return true;
    }

    /** Whether nothing solid is between two places. */
    public static boolean sees(World w, double ax, double ay, double az, double bx, double by, double bz) {
        return line(w, ax, ay, az, bx, by, bz, 0);
    }

    /**
     * Whether a blow can get from one place to another: from the chest of whoever strikes to where it lands. Ground, rock and walls stop it.
     * Fences, posts, twigs, tables and leaves do not: nobody should have to argue with a chair leg about whether he hit somebody.
     */
    public static boolean blow(World w, double ax, double ay, double az, double bx, double by, double bz) {
        return line(w, ax, ay, az, bx, by, bz, 200);
    }

    private static final int[] BULK = new int[Form.values().length];

    /** How much of its cell a shape fills, of 512. */
    private static int bulk(Form f) {
        int n = BULK[f.ordinal()];
        if (n == 0) {
            for (int i = 0; i < f.boxes.length; i += 6) n += (f.boxes[i + 3] - f.boxes[i]) * (f.boxes[i + 4] - f.boxes[i + 1]) * (f.boxes[i + 5] - f.boxes[i + 2]);
            BULK[f.ordinal()] = n;
        }
        return n;
    }

    private static boolean line(World w, double ax, double ay, double az, double bx, double by, double bz, int least) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = (int) Math.ceil(l * 4);
        int lx = Integer.MIN_VALUE, ly = 0, lz = 0;
        int[] b = null;
        for (int i = 1; i < n; i++) {
            double k = i / (double) n, x = ax + dx * k, y = ay + dy * k, z = az + dz * k;
            int ix = MathHelper.floor_double(x), iy = MathHelper.floor_double(y), iz = MathHelper.floor_double(z);
            if (ix != lx || iy != ly || iz != lz) {
                b = boxes(w, ix, iy, iz);
                if (b != null && least > 0 && bulk(Form.of(Hoard.land().cell(ix, iy, iz))) < least) b = null;
                lx = ix;
                ly = iy;
                lz = iz;
            }
            if (b == null) continue;
            double fx = (x - ix) * 8, fy = (y - iy) * 8, fz = (z - iz) * 8;
            for (int j = 0; j < b.length; j += 6)
                if (fx >= b[j] && fx <= b[j + 3] && fy >= b[j + 1] && fy <= b[j + 4] && fz >= b[j + 2] && fz <= b[j + 5]) return false;
        }
        return true;
    }

    /** Whether something is solid just here. */
    public static boolean solid(World w, double x, double y, double z) {
        int ix = MathHelper.floor_double(x), iy = MathHelper.floor_double(y), iz = MathHelper.floor_double(z);
        int[] b = boxes(w, ix, iy, iz);
        if (b == null) return false;
        double fx = (x - ix) * 8, fy = (y - iy) * 8, fz = (z - iz) * 8;
        for (int j = 0; j < b.length; j += 6) if (fx >= b[j] && fx <= b[j + 3] && fy >= b[j + 1] && fy <= b[j + 4] && fz >= b[j + 2] && fz <= b[j + 5]) return true;
        return false;
    }

    /** The ground under a place, no higher than a step above it, or this far below; if the place is inside the ground, the first room above it; else the place's own height. */
    public static double floor(World w, double x, double y, double z, int down) {
        int cx = MathHelper.floor_double(x), cz = MathHelper.floor_double(z), s = NO;
        if (!solid(w, x, y + .5, z)) s = stand(w, cx, cz, (int) Math.round(y * 8), 1, down, 0, 1);
        for (int up = 0; s == NO && up < 24 && solid(w, x, y + up + .5, z); up++) s = stand(w, cx, cz, (int) Math.round((y + up + 1) * 8), 1, 1, 0, 1);
        return s == NO ? y : s / 8.0;
    }

    /**
     * The first solid thing at or below this height, whether or not there is room on it: for whatever lies, falls or only wants to know how
     * high it is. If there is nothing so many blocks down, it is taken to be just that far down. Unlike {@link #floor} it never answers with
     * the place itself, which would let a body lie on nothing.
     */
    public static double under(World w, double x, double y, double z, int down) {
        int cx = MathHelper.floor_double(x), cz = MathHelper.floor_double(z), feet = (int) Math.round(y * 8);
        for (int cy = feet >> 3; cy >= (feet >> 3) - down; cy--) {
            int[] b = boxes(w, cx, cy, cz);
            if (b == null) continue;
            int t = 0;
            for (int i = 4; i < b.length; i += 6) if (cy * 8 + b[i] <= feet + 1) t = Math.max(t, b[i]);
            if (t > 0) return cy + t / 8.0;
        }
        return y - down;
    }

    /**
     * How much higher or lower the ground is under one foot than under the rest of whoever stands at y: half a block or so either way, and
     * nothing at all where there is an edge or a wall, since there a foot stays level with the other.
     */
    public static float step(World w, double x, double y, double z) {
        double d = under(w, x, y + .66, z, 2) - y;
        return d < -.7 ? 0 : (float) d;
    }

    /** Whether somebody can just walk there in a straight line, without a hole, a wall or deep water in the way. */
    public static boolean straight(World w, double ax, double ay, double az, double bx, double bz, int wide, int high, boolean wet) {
        double dx = bx - ax, dz = bz - az, l = Math.sqrt(dx * dx + dz * dz);
        int n = (int) Math.ceil(l / .45), feet = (int) Math.round(ay * 8), lx = MathHelper.floor_double(ax), lz = MathHelper.floor_double(az);
        for (int i = 1; i <= n; i++) {
            int x = MathHelper.floor_double(ax + dx * i / n), z = MathHelper.floor_double(az + dz * i / n);
            if (x == lx && z == lz) continue;
            if (x != lx && z != lz) {
                // Cutting a corner: both cells beside it must be free as well.
                if (stand(w, x, lz, feet, 1, 3, wide, high) == NO || stand(w, lx, z, feet, 1, 3, wide, high) == NO) return false;
            }
            int s = stand(w, x, z, feet, 1, 3, wide, high);
            if (s == NO || !wet && water(x, (s + 7 >> 3) + 1, z)) return false;
            feet = s;
            lx = x;
            lz = z;
        }
        return true;
    }

    // ---- the long way round

    /** Places to go through one after another: x, feet height, z in the middle of cells. */
    public static final class Path {
        final double[] at;
        int next;

        Path(double[] at) {
            this.at = at;
        }

        int size() {
            return at.length / 3;
        }

        double endX() {
            return at[at.length - 3];
        }

        double endZ() {
            return at[at.length - 1];
        }
    }

    private static final class Node {
        final int x, z, feet;
        int cost, guess, heap;
        Node from;
        boolean shut;

        Node(int x, int z, int feet) {
            this.x = x;
            this.z = z;
            this.feet = feet;
        }
    }

    /**
     * The best way there, or as near as can be got to it, or null if there is no time to think this tick or nowhere to go.
     *
     * @param dry how much worse each cell of water is than dry ground
     */
    public static Path find(World w, double ax, double ay, double az, double bx, double by, double bz, int wide, int high, int dry, int reach) {
        long now = w.getTotalWorldTime();
        int side = w.isRemote ? 1 : 0;
        if (now != budgetAt[side]) {
            budgetAt[side] = now;
            budget[side] = side == 1 ? 1400 : 3200;
        }
        if (budget[side] <= 0) return null;
        int sx = MathHelper.floor_double(ax), sz = MathHelper.floor_double(az), ex = MathHelper.floor_double(bx), ez = MathHelper.floor_double(bz), ey = (int) Math.round(by * 8);
        int s = stand(w, sx, sz, (int) Math.round(ay * 8), 1, 4, wide, high);
        if (s == NO) s = (int) Math.round(ay * 8);
        Node[] heap = new Node[LOOKS * 8 + 16];
        Map<Long, Node> all = new HashMap<Long, Node>();
        Node first = new Node(sx, sz, s), best = first;
        first.guess = guess(first, ex, ez, ey);
        int count = 0;
        heap[++count] = first;
        first.heap = count;
        all.put(key(sx, sz, s), first);
        int looked = 0, bestLeft = first.guess;
        while (count > 0 && looked++ < LOOKS) {
            Node n = heap[1];
            Node last = heap[count--];
            if (count > 0) {
                heap[1] = last;
                last.heap = 1;
                sink(heap, count, 1);
            }
            n.shut = true;
            n.heap = 0;
            int left = guess(n, ex, ez, ey);
            if (left < bestLeft) {
                bestLeft = left;
                best = n;
            }
            if (Math.abs(n.x - ex) <= reach && Math.abs(n.z - ez) <= reach && Math.abs(n.feet - ey) <= 12) {
                best = n;
                break;
            }
            int open = 0;
            for (int d = 0; d < 8; d++) {
                int dx = d == 0 ? 1 : d == 1 ? -1 : d < 4 ? 0 : d == 4 || d == 5 ? 1 : -1, dz = d == 2 ? 1 : d == 3 ? -1 : d < 2 ? 0 : d == 4 || d == 6 ? 1 : -1;
                if (d >= 4) {
                    // Only between two sides that are both open: 0 east 1 west 2 south 3 north.
                    int a = dx > 0 ? 1 : 2, b = dz > 0 ? 4 : 8;
                    if ((open & a) == 0 || (open & b) == 0) continue;
                }
                int t = stand(w, n.x + dx, n.z + dz, n.feet, 1, 3, wide, high);
                if (t == NO) continue;
                if (d < 4) open |= 1 << d;
                int cost = n.cost + (d < 4 ? 10 : 14) + (t > n.feet + 4 ? 6 : t < n.feet - 8 ? 12 : 0);
                if (dry > 0 && water(n.x + dx, (t + 7 >> 3), n.z + dz)) cost += dry * (water(n.x + dx, (t + 7 >> 3) + 1, n.z + dz) ? 3 : 1);
                long k = key(n.x + dx, n.z + dz, t);
                Node o = all.get(k);
                if (o == null) {
                    o = new Node(n.x + dx, n.z + dz, t);
                    all.put(k, o);
                } else if (o.shut || o.cost <= cost) continue;
                o.cost = cost;
                o.guess = cost + guess(o, ex, ez, ey);
                o.from = n;
                if (o.heap == 0) {
                    heap[++count] = o;
                    o.heap = count;
                }
                rise(heap, o.heap);
            }
        }
        budget[side] -= looked;
        if (best == first) return null;
        int many = 0;
        for (Node n = best; n != first; n = n.from) many++;
        double[] at = new double[many * 3];
        for (Node n = best; n != first; n = n.from) {
            many--;
            at[many * 3] = n.x + .5;
            at[many * 3 + 1] = n.feet / 8.0;
            at[many * 3 + 2] = n.z + .5;
        }
        return new Path(at);
    }

    /** The same for somebody who is not a foe: every step of it, x y z each, or null. */
    public static double[] steps(World w, double ax, double ay, double az, double bx, double by, double bz, int high, int dry) {
        Path p = find(w, ax, ay, az, bx, by, bz, 0, high, dry, 1);
        return p == null ? null : p.at;
    }

    private static int guess(Node n, int ex, int ez, int ey) {
        int dx = Math.abs(n.x - ex), dz = Math.abs(n.z - ez), dy = Math.abs(n.feet - ey) / 8;
        return 10 * Math.max(dx, dz) + 4 * Math.min(dx, dz) + dy * 6;
    }

    private static long key(int x, int z, int feet) {
        return (long) x << 40 ^ (long) z << 20 ^ feet;
    }

    private static void rise(Node[] h, int i) {
        while (i > 1 && h[i].guess < h[i / 2].guess) {
            swap(h, i, i / 2);
            i /= 2;
        }
    }

    private static void sink(Node[] h, int count, int i) {
        for (; ; ) {
            int a = i * 2, b = a + 1, m = i;
            if (a <= count && h[a].guess < h[m].guess) m = a;
            if (b <= count && h[b].guess < h[m].guess) m = b;
            if (m == i) return;
            swap(h, i, m);
            i = m;
        }
    }

    private static void swap(Node[] h, int i, int j) {
        Node a = h[i];
        h[i] = h[j];
        h[j] = a;
        h[i].heap = i;
        h[j].heap = j;
    }
}
