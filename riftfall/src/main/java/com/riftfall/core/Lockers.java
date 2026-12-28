package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Left luggage. Nothing here has ever been thrown away, so it has had to go up: the doors carry on long after anybody could reach them. Some
 * of what was left has woken, some of it has sprouted, and one of them has been left open with the light on.
 */
final class Lockers extends Grown {
    private static final int L = 8, W = 7, TOP = 13;
    /** Where the stacks in each corner begin, across and along. The one with nothing in it is where the porter was. */
    private final int[] cu = new int[4], cv = new int[4];
    private int porter;

    Lockers(RoomPlan p, Random rand) {
        super(p, rand);
    }

    private static int corner(int u, int v) {
        return (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0);
    }

    @Override
    void plan() {
        porter = rand.nextInt(4);
        for (int k = 0; k < 4; k++) {
            cu[k] = k == porter ? 7 : 3 + rand.nextInt(2);
            cv[k] = k == porter ? 6 : 3 + rand.nextInt(2);
        }
        for (int u = -L; u <= L; u++) for (int v = -W; v <= W; v++) {
            int k = corner(u, v);
            boolean lane = Math.abs(u) < 3 || Math.abs(v) < 3;
            if (k == porter ? !lane && Math.abs(u) > cu[k] | Math.abs(v) > cv[k] : Math.abs(u) >= cu[k] && Math.abs(v) >= cv[k]) continue;
            p.cell(u, v, 0);
            double g = green(u, 0, v);
            p.skin(u, v, g > .70 ? MOSS : (u + v & 1) == 0 ? METAL : g > .56 ? OVER : GROUND);
            p.top(u, v, 99);
        }
        p.focus(0, 0);
    }

    private boolean in(int u, int v) {
        return p.h(u, v) != RoomPlan.OUT;
    }

    /** Whether there are doors on it. What is behind those has to keep still, or it would come through them. */
    private boolean lined(int u, int v) {
        return Math.abs(u) <= L + 1 && Math.abs(v) <= W + 1 && !door(u, v);
    }

    @Override
    void grow() {
        for (int u = -L - 4; u <= L + 4; u++) for (int v = -W - 4; v <= W + 4; v++) {
            boolean floor = in(u, v);
            int from = floor ? TOP - (green(u, 12, v) > .5 ? 1 : 0) : -7;
            for (int y = from; y < TOP + 4; y++) put(u, y, v, floor ? green(u, y, v) > .52 ? CANOPY : GROWTH : y < 0 ? GROWTH : lined(u, v) ? GROUND : METAL);
        }
        List<int[]> faces = new ArrayList<int[]>();
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int u = -L; u <= L; u++) for (int v = -W; v <= W; v++) if (in(u, v)) for (int[] w : ways) {
            // Not where a door is, or where one could have been: that is bricks.
            if (in(u + w[0], v + w[1])) continue;
            boolean way = door(u + w[0], v + w[1]) && (Math.abs(u) == L && w[0] != 0 || Math.abs(v) == W && w[1] != 0);
            if (!way) faces.add(new int[]{u, v, w[0], w[1]});
            else to(at(Sort.LOCKER, u + w[0] * .5, 7, v + w[1] * .5, -w[0], -w[1], 1), u, TOP - 1, v);
        }
        Collections.shuffle(faces, rand);
        int woken = 0;
        int[] ajar = null;
        for (int[] f : faces) {
            double u = f[0] + f[2] * .5, v = f[1] + f[3] * .5;
            int gap = 0, most = 7;
            boolean near = Math.abs(f[0]) < 6 && Math.abs(f[1]) < 6 && f[0] * f[2] + f[1] * f[3] > 0;
            if (ajar == null && near && !p.busy(f[0], f[1])) {
                // Two doors knocked into one, and what is in it has been knocked through as well.
                ajar = f;
                for (int y = 0; y < 2; y++) put(f[0] + f[2], y, f[1] + f[3], y == 0 ? RoomPlan.BARRIER : RoomPlan.GLIMMER + 15);
                lit(f[0], 1, f[1], 14);
                at(Sort.HATCH, u, 0, v, -f[2], -f[3], 1).kind = 1;
                to(at(Sort.LOCKER, u, 2, v, -f[2], -f[3], 1), u, TOP - 1, v);
                continue;
            }
            if (woken < 9 && rand.nextInt(3) == 0) {
                gap = 1 + rand.nextInt(4);
                woken++;
                at(Sort.HATCH, u, gap - 1, v, -f[2], -f[3], 1);
            }
            Prop q = to(at(Sort.LOCKER, u, 0, v, -f[2], -f[3], 1), u, TOP - 1, v);
            q.kind = gap;
        }
        luggage(faces, ajar);
        for (int i = 0; i < 6; i++) {
            int u = rand.nextInt(13) - 6, v = rand.nextInt(11) - 5;
            if (in(u, v)) at(i < 3 ? Sort.DROOP : Sort.VINES, u, TOP - (green(u, 12, v) > .5 ? 1 : 0), v);
        }
        for (int i = 0; i < 9; i++) {
            int[] f = faces.get(rand.nextInt(faces.size()));
            if (Math.abs(f[0]) < 3 || Math.abs(f[1]) < 3) continue;
            root(f[0] + f[2] * .3, f[1] + f[3] * .3, rand.nextInt(5) - 2, rand.nextInt(5) - 2, .12 + rand.nextDouble() * .10, i % 2 == 0);
        }
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.abs(u) + Math.abs(v) < 3 ? -1 : 5;
            }
        });
        p.doors();
    }

    private void luggage(List<int[]> faces, int[] ajar) {
        int su = porter % 2 == 1 ? 1 : -1, sv = porter > 1 ? 1 : -1, n = 0;
        // A heap of it where the porter stood, as if there were going to be a train.
        int[][] heap = {{6, 5, 0}, {7, 4, 1}, {5, 5, 2}, {6, 4, 0}, {7, 6, 1}, {4, 6, 1}};
        for (int[] h : heap) {
            if (rand.nextInt(6) == 0) continue;
            Prop q = stand(Sort.LEFT_BEHIND, su * h[0], sv * h[1], -su, -sv * rand.nextDouble());
            if (q != null) q.kind = h[2];
        }
        at(Sort.SCONCE, su * 3.5, 3.4, sv * (W + .5), 0, -sv, 1);
        lit(su * 3, 3, sv * W, 8);
        for (int[] f : faces) {
            if (corner(f[0], f[1]) == porter || p.busy(f[0], f[1]) || ajar != null && Math.abs(f[0] - ajar[0]) + Math.abs(f[1] - ajar[1]) < 3) continue;
            if (n == 0) to(at(Sort.LADDER, f[0] + f[2] * .4, 0, f[1] + f[3] * .4, -f[2], -f[3], 1), 0, 7, 0);
            else if (n < 4) {
                Prop q = stand(Sort.LEFT_BEHIND, f[0], f[1], -f[2], -f[3]);
                if (q == null) continue;
                q.kind = n % 2;
            } else break;
            n++;
        }
    }
}
