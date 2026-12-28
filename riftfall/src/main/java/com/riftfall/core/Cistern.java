package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Where the rain goes: a hall of columns standing in water, with walkways over it that are no longer all there. A main used to fill it. Something
 * has come down the main since, and is drinking.
 */
final class Cistern extends Grown {
    /** The bottom of it, and where the arches start and end. */
    private static final int BED = -5, SPRING = 4, CROWN = 8;
    /** Which side the walkway fell in on, which the drinker is on, and which the steps down from the far door go to. */
    private final int fell, drinks, down;
    /** The bay that the drinker is in. */
    private final int du, dv;

    Cistern(RoomPlan p, Random rand) {
        super(p, rand);
        fell = rand.nextBoolean() ? 1 : -1;
        drinks = rand.nextBoolean() ? 1 : -1;
        down = rand.nextInt(3) == 0 ? drinks : -drinks;
        du = 8 * drinks;
        dv = -8;
    }

    /** How near a point is to a line of columns, from 0 in the middle of a bay to 4. */
    private static int off(int u) {
        int m = Math.floorMod(u, 8);
        return Math.min(m, 8 - m);
    }

    private static boolean post(int u, int v) {
        return off(u) == 4 && off(v) == 4 && Math.abs(u) < 14 && Math.abs(v) < 14;
    }

    private static double rise(int d) {
        return Math.sqrt(1 - Math.min(1, d * d / 17.));
    }

    /** The underside of the vaults: two tunnels crossing over every bay. */
    private static int vault(int u, int v) {
        return SPRING + (int) Math.round((CROWN - SPRING) * Math.max(rise(off(u)), rise(off(v))));
    }

    /** How far from the middle of the shaft, whose sides are not quite round. */
    private double shaft(double u, double v) {
        double a = Math.atan2(v - dv, u - du);
        return Math.hypot(u - du, v - dv) + .45 * Math.sin(a * 3 + ph) + .3 * Math.sin(a * 7 - ph);
    }

    @Override
    void plan() {
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            double silt = green(u * 1.3, 0, v * 1.3);
            boolean bank = silt > .60 && shaft(u, v) > 5.5 && Math.abs(u) > 3;
            p.cell(u, v, bank ? BED + 1 : BED);
            p.step(u, v);
            p.skin(u, v, bank ? MOSS : silt > .50 ? OVER : silt < .33 ? METAL : GROUND);
            p.top(u, v, 99);
        }
        // The quay, and a ledge from the end of it to the door that lost its walkway.
        for (int u = -16; u <= 16; u++) for (int v = 9; v <= 16; v++) deck(u, v, false, v == 9 ? METAL : green(u, 3, v) > .58 ? OVER : v > 11 && v < 14 ? PATH : GROUND);
        for (int v = 2; v < 9; v++) for (int k = 14; k <= 16; k++) deck(k * fell, v, false, k == 14 ? METAL : GROUND);
        // What is left of the walkways.
        for (int v = -16; v < 9; v++) for (int u = -2; u <= 2; u++) deck(u, v, true, Math.abs(u) == 2 ? METAL : PATH);
        for (int k = 3; k <= 16; k++) for (int v = -2; v <= 2; v++) deck(-k * fell, v, true, Math.abs(v) == 2 ? METAL : PATH);
        for (int k = 7; k <= 16; k++) for (int v = -2; v <= 2; v++) {
            int h = Math.max(BED, Math.min(0, k - 12));
            // One edge of it broke off sooner than the other.
            if (h < 0 && h > BED && Math.abs(v) == 2 && (k + v + (int) (ph * 9)) % 3 == 0) h--;
            slope(k * fell, v, h, h < -2 ? OVER : METAL);
        }
        for (int i = 1; i <= 5; i++) {
            // Down from the quay, from the far door, and from the walkway that still stands.
            for (int k = 6; k <= 10; k++) slope(-k * fell, 9 - i, -i, PATH);
            for (int v = -16; v <= -14; v++) slope(down * (2 + i), v, -i, PATH);
            for (int k = 14; k <= 16; k++) slope(-k * fell, -2 - i, -i, PATH);
        }
        p.focus(0, 0);
    }

    private void deck(int u, int v, boolean hollow, int skin) {
        if (hollow) p.span(u, v, 0, skin);
        else p.cell(u, v, 0);
        p.skin(u, v, skin);
    }

    private void slope(int u, int v, int h, int skin) {
        p.cell(u, v, h);
        p.step(u, v);
        p.skin(u, v, skin);
    }

    @Override
    void grow() {
        shell();
        columns();
        flood();
        drinker();
        under();
        quay();
        lights();
        wild();
        dress(7);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return p.h(u, v) < -2 ? 3 : Math.abs(u) < 3 || Math.abs(v) < 3 ? 12 : green(u, 2, v) > .5 ? 6 : 12;
            }
        });
        p.doors();
    }

    /** What stone looks like that has been under water, and then out of it, for a long time. */
    private int washed(int u, int y, int v) {
        double g = green(u, y * 2, v), w = green(u * 1.7 + 9, 0, v * 1.7) * 2 - 1;
        double line = y - w;
        return line < -4 ? g > .55 ? GROWTH : VAULT : line < -2.6 ? g > .36 ? MOSS : VAULT : line < -1.4 ? g > .62 ? MOSS : g < .30 ? SPLIT : VAULT : g > .60 ? GROWTH : SHELL;
    }

    private void shell() {
        for (int u = -20; u <= 20; u++) for (int v = -20; v <= 20; v++) {
            int a = Math.max(Math.abs(u), Math.abs(v)), b = Math.min(Math.abs(u), Math.abs(v));
            double s = shaft(u, v);
            if (a > 16) {
                if (a == 20 && b > 18) continue;
                for (int y = -8; y < 12; y++) {
                    double g = green(u, y, v);
                    // A half column wherever a line of them meets the wall.
                    boolean rib = a == 17 && off(b) == 4;
                    // Between those the wall is set back, and in the dark back there is where the pipes come in.
                    if (a == 17 && !rib && off(b) < 3 && y > (b < 3 ? 9 : BED - 1) && y < (off(b) == 2 ? 3 : 4) && !door(u, v) && p.h(u * 16 / 17, v * 16 / 17) < 0) continue;
                    put(u, y, v, y < -1 ? washed(u, y, v) : y == -1 ? PLINTH : rib ? y == SPRING ? CORNICE : g > .60 ? GROWTH : PILLAR : y == SPRING ? CORNICE : g > .62 ? CANOPY : g < .34 ? GROWTH : y > SPRING ? VAULT : SHELL);
                }
                continue;
            }
            // Whatever holds up the floor has stood in it as well.
            int f = p.h(u, v);
            for (int y = -8; y < f - 1; y++) if (now(u, y, v) != RoomPlan.AIR && y < f - 1) put(u, y, v, washed(u, y, v));
            for (int y = 0; y < 12; y++) {
                int low = vault(u, v);
                if (y < low && y < 10 || s < 5.2) continue;
                double g = green(u, y * 1.5, v);
                boolean groin = off(u) == off(v), arch = off(u) == 4 || off(v) == 4;
                put(u, y, v, g > .63 ? CANOPY : g < .30 ? GROWTH : arch && y < low + 1 ? CORNICE : groin && y < low + 1 ? METAL : VAULT);
            }
        }
        // The shaft that the main came down. It goes all the way up, and the day comes with it.
        for (int u = du - 8; u <= du + 8; u++) for (int v = dv - 8; v <= dv + 8; v++) {
            double s = shaft(u, v);
            if (s < 5.2 || s > 7.6) continue;
            for (int y = 9; y < 23; y++) {
                double g = green(u, y, v);
                if (y > 19 && g + s * .05 > .72) continue;
                put(u, y, v, y % 5 == 4 && s < 6.2 ? CORNICE : g > .50 ? CANOPY : g < .30 ? GROWTH : y > 16 ? SPLIT : VAULT);
            }
        }
    }

    private void columns() {
        int gone = rand.nextInt(3);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            int u = i * 8 - 12, v = j * 8 - 12, f = p.h(u, v);
            if (f <= RoomPlan.OPEN) continue;
            // The ones that were in the way are in the water, and what they held up has not noticed.
            boolean stump = f < 0 && (u == 4 * drinks && v < 0 || gone == 0 && u == -12 * drinks && v == -12);
            Prop c = to(at(Sort.COLUMN, u, f, v, i < 2 ? 1 : -1, 0, 1), u, SPRING, v);
            c.dead = stump;
            for (int y = f; y < (stump ? f + 3 : SPRING); y++) put(u, y, v, RoomPlan.BARRIER);
            for (int y = stump ? 6 : SPRING; y < 7; y++) put(u, y, v, GROWTH);
            // Up from the head of it and over, to meet what comes from the next.
            for (int q = 0; q < 4; q++) {
                int su = q % 2 * 2 - 1, sv = q / 2 * 2 - 1;
                if (shaft(u + su * 3, v + sv * 3) < 6 || rand.nextInt(9) == 0) continue;
                List<double[]> w = new ArrayList<double[]>();
                double fat = .8 + rand.nextDouble() * .5;
                w.add(new double[]{u + su * .62, (stump ? 3.9 : 1.4) - rand.nextDouble(), v + sv * .62, .10 * fat});
                w.add(new double[]{u + su * .60, stump ? 4.2 : 3.2, v + sv * .60, .17 * fat});
                w.add(new double[]{u + su * .85, 4.7, v + sv * .85, .24 * fat});
                w.add(new double[]{u + su * 1.75, 6.55, v + sv * 1.75, .24 * fat});
                w.add(new double[]{u + su * 2.95, 7.55, v + sv * 2.95, .19 * fat});
                w.add(new double[]{u + su * 4.1, 7.85, v + sv * 4.1, .13});
                double[][] path = curve(20, w);
                grown(Sort.LIMB, path);
                if (rand.nextInt(4) == 0) vessel(path, u + su * 4, v + sv * 4, 99);
            }
            if (f != BED) continue;
            // And down into the water, which is what it is there for.
            int n = 3 + rand.nextInt(3);
            for (int k = 0; k < n; k++) {
                double a = k * 6.283 / n + rand.nextDouble(), l = 2 + rand.nextDouble() * 1.8;
                root(u + Math.cos(a) * .7, v + Math.sin(a) * .7, u + Math.cos(a) * l, v + Math.sin(a) * l, .20, false);
            }
            if (stump) {
                double a = .6 + rand.nextInt(4) * 1.571;
                at(Sort.RUBBLE, u + Math.cos(a) * 1.6, f, v + Math.sin(a) * 1.6);
            }
        }
    }

    private void flood() {
        for (int u = -16; u <= 16; u++) for (int v = -16; v <= 16; v++) {
            if (now(u, BED, v) == RoomPlan.AIR && RoomPlan.solid(now(u, BED - 1, v))) put(u, BED, v, RoomPlan.SHALLOW);
            // A step up onto a bank is made of the bank.
            if (p.h(u, v) == BED && RoomPlan.step(now(u, BED, v)) && bank(u, v)) put(u, BED, v, RoomPlan.LIVE_HALF + Flesh.MOSS.ordinal());
        }
    }

    private boolean bank(int u, int v) {
        for (int d = 0; d < 4; d++) if (p.h(u + Room.DX[d], v + Room.DZ[d]) == BED + 1 && p.skinOf(u + Room.DX[d], v + Room.DZ[d]) == MOSS) return true;
        return false;
    }

    // ---- what it is for now

    private void drinker() {
        Prop m = to(at(Sort.MAIN, du, 6.5, dv, 0, 1, 1.95), du, 24, dv);
        m.dead = true;
        at(Sort.DRINKER, du, BED, dv, -drinks, 1, 1);
        for (int u = du - 3; u <= du + 3; u++) for (int v = dv - 3; v <= dv + 3; v++) if (Math.hypot(u - du, v - dv) < 2.4) for (int y = BED; y < 1; y++) put(u, y, v, RoomPlan.BARRIER);
        // It stands on its toes, like anything that is only visiting.
        for (int k = 0; k < 13; k++) {
            double a = k * .4833 + rand.nextDouble() * .3, far = 2.5 + (k * 5 % 7) * .22, c = Math.cos(a), s = Math.sin(a), fat = .8 + rand.nextDouble() * .5, y = .9 + (k * 3 % 5) * .55;
            List<double[]> w = new ArrayList<double[]>();
            w.add(new double[]{du + c * .5, y + .5, dv + s * .5, .26 * fat});
            w.add(new double[]{du + c * 1.25, y + .15, dv + s * 1.25, .30 * fat});
            w.add(new double[]{du + c * (far * .8), y - 2.1, dv + s * (far * .8), .24 * fat});
            w.add(new double[]{du + c * far, BED + .9, dv + s * far, .22 * fat});
            w.add(new double[]{du + c * (far + .5), BED - .1, dv + s * (far + .5), .24 * fat});
            double[][] path = curve(16, w);
            to(grown(Sort.LIMB, path), du, BED, dv);
            if (k % 3 == 0) vessel(path, du, dv, 99);
            if (k % 2 == 0) root(du + c * (far + .3), dv + s * (far + .3), du + c * (far + 3.2), dv + s * (far + 3.2), .24, k % 4 == 0);
        }
        // Over the edge of the roof, and straight down past it.
        int n = 2 + rand.nextInt(2);
        for (int k = 0; k < n; k++) {
            double a = Math.atan2(-dv, -du) + (k == 0 ? 1.3 : k == 1 ? -1.35 : 2.9) + rand.nextDouble() * .3, r = 4.7;
            double u = du + Math.cos(a) * r, v = dv + Math.sin(a) * r;
            to(at(Sort.FALL, u, 8.6 + k * .7, v, -Math.cos(a), -Math.sin(a), 1.3 + (k == 0 ? 1.5 : rand.nextDouble() * .6)), u, BED + .16, v);
        }
        to(at(Sort.FALL, du, 23, dv, 0, 1, 7.5), du, BED + .16, dv).dead = true;
        at(Sort.SKYLIGHT, du, BED, dv, 0, 1, 3.6);
        for (int k = -1; k <= 1; k++) {
            lit(du - drinks * 4, 2, dv + k * 4, 14);
            lit(du + drinks * 4, 0, dv + k * 4, 13);
        }
        lit(du, 1, dv + 5, 14);
        lit(du - drinks * 3, 9, dv, 13);
        for (int k = 0; k < 9; k++) {
            double a = k * .7 + ph, r = 4.7;
            at(Sort.DROOP, du + Math.cos(a) * r, 9 + k % 3, dv + Math.sin(a) * r);
        }
    }

    /** What the walkways stand on, and what was hung under them to be out of the way. */
    private void under() {
        for (int k = -12; k <= 4; k += 8) for (int u = -3; u <= 3; u++) if (now(u, -2, k) == RoomPlan.AIR) put(u, -2, k, Math.abs(u) == 3 ? GROWTH : METAL);
        for (int k = 4; k <= 12; k += 8) for (int v = -3; v <= 3; v++) if (now(-k * fell, -2, v) == RoomPlan.AIR) put(-k * fell, -2, v, Math.abs(v) == 3 ? GROWTH : METAL);
        int side = rand.nextBoolean() ? 1 : -1;
        to(at(Sort.MAIN, side * 1.4, -1.5, -12, 0, 1, .34), side * 1.4, -1.5, 9);
        to(at(Sort.MAIN, -fell * 2.8, -1.45, -side * 1.3, 0, 1, .30), -fell * 13, -1.45, -side * 1.3);
        // Whatever drips off the edge of them has been followed down by roots, or was it the other way about.
        for (int k = 0; k < 16; k++) {
            boolean along = k % 2 == 0;
            int m = 3 + rand.nextInt(10);
            double u = along ? (rand.nextBoolean() ? 2.45 : -2.45) : -fell * m, v = along ? 8 - m * 1.8 : (rand.nextBoolean() ? 2.45 : -2.45);
            if (shaft(u, v) > 3 && p.h((int) Math.round(u * 1.4), (int) Math.round(v)) < 0 | !along) at(Sort.DROOP, u, -.9, v);
        }
    }

    private void quay() {
        int s = -fell;
        // The main, along the back wall and up through the roof, and the wheel that was meant to shut it.
        Prop m = to(at(Sort.MAIN, s * 4.4, 2.4, 15.9, 0, 1, .95), s * 12.6, 2.4, 15.9);
        m.dead = false;
        to(at(Sort.MAIN, s * 12.6, 1.6, 15.9, 0, 1, .95), s * 12.6, 9, 15.9);
        to(at(Sort.MAIN, s * 4.4, 3.2, 15.9, 0, 1, .95), s * 4.4, -1, 15.9);
        for (int k = 4; k <= 13; k++) for (int v = 15; v <= 16; v++) for (int y = 0; y < 4; y++) put(s * k, y, v, RoomPlan.BARRIER);
        at(Sort.STOPCOCK, s * 8.5, 2.4, 14.75, 0, -1, 1);
        for (int k = 6; k <= 11; k++) p.keep(s * k, 14);
        at(Sort.PLACARD, -s * 8, 2.3, 16.5, 0, -1, 1).words = pick("SWIMMERS|MUST BE|DRUNK", "PLEASE DO NOT|THANK THE WATER", "NO DIVING|IT IS|NOT DEEP|IT IS|NOT ASLEEP", "LEVEL TODAY|THIRSTY");
        stand(Sort.CRATES, -s * 14, 14, 0, -1);
        stand(Sort.CRATES, -s * 11, 15, 0, -1);
        stand(Sort.BENCH, -s * 8, 14, 0, -1);
        stand(Sort.PLANTER, -s * 5, 15, 0, -1);
        Prop l = stand(Sort.LAMP, s * 4, 10, 0, -1);
        if (l != null) lit(s * 4, 2, 9, 12);
        l = stand(Sort.LAMP, -s * 13, 10, 0, -1);
        if (l != null) {
            l.dead = rand.nextBoolean();
            if (!l.dead) lit(-s * 13, 2, 9, 10);
        }
        at(Sort.SCONCE, s * 8.5, 5.2, 16.5, 0, -1, 1);
        lit(s * 8, 4, 13, 13);
    }

    private String pick(String... s) {
        return s[rand.nextInt(s.length)];
    }

    private void lights() {
        // Drains, or lamps under the water, or something with its eyes open.
        int[][] dim = {{0, -13, 15}, {0, 3, 15}, {-fell * 9, 0, 15}, {fell * 11, 2, 15}, {0, 12, 15}, {-drinks * 9, -9, 14}, {-13, 10, 14}, {13, 10, 14}};
        for (int[] d : dim) lit(d[0], 4, d[1], d[2]);
        double[][] spots = {{-drinks * 8, -8}, {-fell * 4, 1 - 8}, {fell * 8, 4.6}, {-fell * 4, 6}, {-fell * 13, -9}, {drinks * 14, -13}};
        for (int k = 0; k < spots.length; k++) {
            int u = (int) Math.round(spots[k][0]), v = (int) Math.round(spots[k][1]);
            int[] at = open(u, v);
            if (at == null) continue;
            at(Sort.GRATE, at[0], BED, at[1], 0, 1, 1).dead = false;
            lit(at[0], BED + 1, at[1], 13);
        }
    }

    /** The nearest place where three by three of the bottom is bare. */
    private int[] open(int u, int v) {
        int[] best = null;
        double least = 30;
        for (int a = -15; a <= 15; a++) for (int b = -15; b <= 15; b++) {
            double d = Math.hypot(a - u, b - v);
            if (d >= least || p.busy(a, b)) continue;
            boolean flat = true;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) flat &= p.h(a + i, b + j) == BED && now(a + i, BED, b + j) == RoomPlan.SHALLOW;
            if (!flat) continue;
            least = d;
            best = new int[]{a, b};
        }
        return best;
    }

    private void wild() {
        for (int k = 0; k < 60; k++) {
            int u = rand.nextInt(33) - 16, v = rand.nextInt(25) - 16;
            if (p.h(u, v) != BED || now(u, BED, v) != RoomPlan.SHALLOW || p.busy(u, v) || shaft(u, v) < 5) continue;
            if (k < 34) at(Sort.LILY, u + rand.nextDouble() - .5, BED + .165, v + rand.nextDouble() - .5, Math.cos(k), Math.sin(k), 1);
        }
        int[][] traps = {{-drinks * 13, -4}, {drinks * 13, 6}, {-fell * 11, 11}};
        for (int[] t : traps) if (p.h(t[0], t[1]) > RoomPlan.OPEN && stand(Sort.FLYTRAP, t[0], t[1], -Integer.signum(t[0]), 0) != null) lit(t[0], p.h(t[0], t[1]) + 2, t[1] - 1, 8);
        for (int k = 0; k < 14; k++) {
            int u = rand.nextInt(33) - 16, v = rand.nextInt(33) - 16;
            if (off(u) == 4 && off(v) == 4 || shaft(u, v) < 6) continue;
            at(Sort.DROOP, u, vault(u, v) + .2, v);
        }
        // Fungus, wherever it is wet but not under.
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) if (rand.nextInt(3) == 0 && p.h(i * 8 - 12, j * 8 - 12) == BED) {
            int q = rand.nextInt(4), x = q == 0 ? 1 : q == 1 ? -1 : 0, z = q == 2 ? 1 : q == 3 ? -1 : 0;
            at(Sort.SHELF, i * 8 - 12 + x * .62, -2.6 + rand.nextDouble() * 1.5, j * 8 - 12 + z * .62, x, z, 1);
        }
    }
}
