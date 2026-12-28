package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Where the lift lets you out. It stands in one corner and is staying there; in the other, everybody the city could think of has come to
 * meet you. It thought of hedges.
 */
final class Landing extends Grown {
    private static final String[] HELD = {"ANYONE", "YOU TOO", "VISITOR", "A PERSON", "MUM", "NEXT", "SOMEONE", "NOT YOU", "EVERYONE", "MR ROOT"};
    /** Where the day comes in, along the way across. */
    private final double hole;

    Landing(RoomPlan p, Random rand) {
        super(p, rand);
        hole = 3.3 + rand.nextDouble() * .7;
    }

    /** How far to one side of the way from the lift to the party. */
    private static double aside(double u, double v) {
        return (u - v) * .7071;
    }

    private static boolean car(int u, int v) {
        return u + v <= -10 && Math.abs(u - v) <= 5;
    }

    private static boolean party(int u, int v) {
        return u > 2 && v > 2 && u + v >= 10;
    }

    private static boolean room(int u, int v) {
        return Math.abs(u) <= 8 && Math.abs(v) <= 8 && Math.abs(u - v) <= 13 && u + v >= -14 && u + v <= 14;
    }

    @Override
    void plan() {
        for (int u = -8; u <= 8; u++) for (int v = -8; v <= 8; v++) {
            if (!room(u, v)) continue;
            double d = Math.abs(aside(u, v)), g = green(u, 0, v);
            p.cell(u, v, 0);
            p.skin(u, v, party(u, v) ? MOSS : d < 1.6 && u + v > -10 ? PATH : g > .60 ? MOSS : g > .46 ? OVER : GROUND);
            p.top(u, v, 99);
        }
        p.focus(-3, -3);
        p.facing = (float) Math.toDegrees(Math.atan2(-wx(1, 1), wz(1, 1)));
    }

    /** A tunnel of a ceiling, from the one corner to the other. */
    private static int vault(int u, int v) {
        double d = Math.abs(aside(u, v)) / 9.6;
        return 5 + (int) Math.round(4.4 * Math.sqrt(Math.max(0, 1 - d * d)));
    }

    @Override
    void grow() {
        shell();
        lift();
        party();
        rest();
        dress(8);
        cover(new Where() {
            @Override
            public double at(int u, int v) {
                return Math.abs(aside(u, v)) < 1.5 ? -1 : 6;
            }
        });
        p.doors();
    }

    private void shell() {
        for (int u = -11; u <= 11; u++) for (int v = -11; v <= 11; v++) {
            boolean in = room(u, v), shaft = u + v <= -9 && Math.abs(u - v) <= 5 && in;
            double day = Math.hypot(u - hole, v - hole) + .5 * Math.sin(Math.atan2(v - hole, u - hole) * 5 + ph);
            for (int y = in ? 5 : -3; y < 22; y++) {
                double g = green(u, y, v);
                if (!in) {
                    if (y > 12 && (u + v > -8 || Math.abs(u - v) > 9)) break;
                    put(u, y, v, y < 0 ? GROWTH : y > 9 ? g > .55 ? CANOPY : GROWTH : y == 0 ? PLINTH : y == 4 ? CORNICE : g > .60 ? CANOPY : g < .30 ? SPLIT : y > 4 ? g < .42 ? GROWTH : VAULT : SHELL);
                    continue;
                }
                if (shaft) {
                    // All the way up, with a lid on it, and enough of a gap at the edge to see that there is a day.
                    if (y == 21 && (u - v & 3) != 0) put(u, y, v, GROWTH);
                    continue;
                }
                int low = vault(u, v);
                boolean rib = Math.floorMod(u + v, 6) == 1;
                if (rib) low--;
                if (y < low || y > low + 3 || day < 2.4) continue;
                put(u, y, v, rib && y == low ? TRUNK : day < 3.6 ? GROWTH : g > .50 ? CANOPY : g < .30 ? GROWTH : VAULT);
            }
        }
    }

    private void lift() {
        for (int u = -8; u <= 0; u++) for (int v = -8; v <= 0; v++) if (car(u, v) && room(u, v)) for (int y = 0; y < 5; y++) put(u, y, v, RoomPlan.BARRIER);
        at(Sort.LIFT, -6.05, 0, -6.05, 1, 1, 1).words = "THIS IS AS UP|AS IT GETS";
        lit(-4, 3, -4, 14);
        // The cable. It has been let go of at the top, and has made other arrangements.
        List<double[]> w = new ArrayList<double[]>();
        w.add(new double[]{-6.4, 21, -6.4, .30});
        w.add(new double[]{-6.9, 14, -6.5, .34});
        w.add(new double[]{-6.2, 8, -6.7, .42});
        w.add(new double[]{-6.3, 5.2, -6.3, .55});
        w.add(new double[]{-6.2, 3.6, -6.2, .66});
        double[][] path = curve(26, w);
        grown(Sort.LIMB, path);
        vessel(path, 0, 0, 99);
        for (int k = 0; k < 9; k++) {
            // Down over the car on every side, and into the floor.
            double a = k * .698 + rand.nextDouble() * .3, c = Math.cos(a), s = Math.sin(a), hug = 1.95 / Math.max(Math.abs(c * .7071 + s * .7071), Math.abs(c * .7071 - s * .7071) * 1.05), fat = .8 + rand.nextDouble() * .5;
            // None down across the way out.
            if (c + s > .35) continue;
            w = new ArrayList<double[]>();
            w.add(new double[]{-6.2, 5 + rand.nextDouble() * 2, -6.2, .30 * fat});
            w.add(new double[]{-6.05 + c * hug * .55, 3.9, -6.05 + s * hug * .55, .26 * fat});
            w.add(new double[]{-6.05 + c * hug, 3.5, -6.05 + s * hug, .22 * fat});
            w.add(new double[]{-6.05 + c * hug * 1.12, 2, -6.05 + s * hug * 1.12, .19 * fat});
            w.add(new double[]{-6.05 + c * hug * 1.2, .2, -6.05 + s * hug * 1.2, .22 * fat});
            w.add(new double[]{-6.05 + c * hug * 1.6, -.1, -6.05 + s * hug * 1.6, .10});
            grown(Sort.LIMB, curve(18, w));
        }
        for (int s = -1; s <= 1; s += 2) {
            double u = s < 0 ? -5.6 : -2.9, v = s < 0 ? -2.9 : -5.6;
            root(u, v, s < 0 ? -1.5 : 3, s < 0 ? 3 : -1.5, .22, s > 0);
        }
    }

    private void party() {
        for (int u = 3; u <= 8; u++) for (int v = 3; v <= 8; v++) {
            if (!party(u, v) || !room(u, v)) continue;
            // They are in beds. The back row has been given a step up.
            put(u, 0, v, u + v == 10 ? PLINTH : MOSS);
            if (u + v >= 13) put(u, 1, v, MOSS);
            put(u, u + v >= 13 ? 2 : 1, v, RoomPlan.BARRIER);
            if (u + v == 10) put(u, 2, v, RoomPlan.BARRIER);
        }
        List<String> held = new ArrayList<String>(java.util.Arrays.asList(HELD));
        java.util.Collections.shuffle(held, rand);
        int waves = rand.nextInt(4);
        for (int k = 0; k < 4; k++) {
            double a = (k - 1.5) * 1.5, d = 5.65 + rand.nextDouble() * .2;
            Prop q = at(Sort.GREETER, d + a * .7071, 1, d - a * .7071, -1, -1, .94 + rand.nextDouble() * .14);
            q.words = k == (waves + 2) % 4 ? "YOU" : held.remove(0);
            if (k == waves) q.words = null;
        }
        for (int k = 0; k < 3; k++) {
            double a = (k - 1) * 1.75;
            Prop q = at(Sort.GREETER, 6.95 + a * .7071, 2, 6.95 - a * .7071, -1, -1, .92 + rand.nextDouble() * .2);
            q.words = held.remove(0);
            // One of them has been let go.
            q.dead = k == waves % 3;
        }
        for (int k = 0; k < 12; k++) {
            int u = 3 + rand.nextInt(6), v = 3 + rand.nextInt(6);
            if (party(u, v) && u + v > 10 && u + v < 15) at(rand.nextInt(3) == 0 ? Sort.BLOOM : Sort.GRASS, u, u + v >= 13 ? 2 : 1, v);
        }
        Prop b = to(at(Sort.BUNTING, 8.5, 5.9, 2.9, -1, -1, 1), 2.9, 5.9, 8.5);
        b.words = pick("WELCOME HOME", "WELCOME BACK", "THERE YOU ARE", "HELLO AGAIN");
        to(at(Sort.BUNTING, -5.4, 5.6, -2.6, 0, 1, 1), 3.4, 6.2, 8.4);
        to(at(Sort.BUNTING, -2.6, 5.6, -5.4, 0, 1, 1), 8.4, 6.2, 3.4);
        for (int u = -2; u <= 1; u++) for (int v = -2; v <= 1; v++) p.keep(u, v);
        at(Sort.MAT, -.7, 0, -.7, -1, -1, 1).words = pick("STAY", "WIPE FEET", "SIT", "OURS NOW");
        at(Sort.SKYLIGHT, hole + .6, 0, hole + .6, 0, 1, 2.4);
        lit(3, 4, 3, 15);
        lit(0, 5, 0, 13);
    }

    private String pick(String... s) {
        return s[rand.nextInt(s.length)];
    }

    private void rest() {
        // One side for reading, one for sitting down with your things.
        int s = rand.nextBoolean() ? 1 : -1;
        Prop d = at(Sort.DIRECTORY, s * 6.15, 2.75, -s * 6.15, -s, s, 1);
        d.words = "1 SUN TERRACES|2 RESIDENCES|3 FOOD HALL|4 THE LINE|5 THE PARK|6 THE HIVE|7 THE NURSERY|8 THE WORKS|9 PLEASE DON'T";
        stood(Sort.PLANTER, s, 7, -3, -1, 0);
        lit(s > 0 ? 6 : -5, 3, s > 0 ? -5 : 6, 13);
        lit(s > 0 ? -5 : 6, 3, s > 0 ? 6 : -5, 12);
        stood(Sort.LUGGAGE, -s, 5, -6, -1, 1);
        stood(Sort.LUGGAGE, -s, 7, -5, -1, .4);
        stood(Sort.BENCH, -s, 7, -3, -1, 0);
        stood(Sort.SUN_TREE, -s, 7, -4, -1, .5);
        for (int k = -1; k <= 1; k += 2) {
            Prop l = stand(Sort.LAMP, k < 0 ? -7 : -3, k < 0 ? -3 : -7, 1, 1);
            if (l != null) {
                l.dead = k == s;
                if (!l.dead) lit(k < 0 ? -6 : -3, 3, k < 0 ? -3 : -6, 10);
            }
        }
        at(Sort.PLACARD, -s * 5.55, 3.1, s * 5.55, s, -s, .8).words = pick("YOUR LUGGAGE|HAS SETTLED IN", "PLEASE LEAVE|YOUR THINGS|YOU WILL NOT|WANT THEM", "VISITING TIME|ALL OF IT");
        at(Sort.SHUTTER, s > 0 ? 8.5 : -6.5, 6.6, s > 0 ? -5.4 : 8.5, s > 0 ? -1 : 0, s > 0 ? 0 : -1, .8);
    }

    /** On one side of the way across, or, with s turned about, in the same place on the other. */
    private void stood(Sort k, int s, int u, int v, double fu, double fv) {
        stand(k, s > 0 ? u : v, s > 0 ? v : u, s > 0 ? fu : fv, s > 0 ? fv : fu);
    }
}
