package com.riftfall.entity;

import java.util.Arrays;

/**
 * One journey of the 8:15: the way its rails go, when its front is where on them, and which of its cars are on it. The server hits people
 * with this and the client draws it, each from its own copy, so what is seen coming is what arrives.
 *
 * <p>Places along it are measured from its first point. Before that and past the last the line slopes down through the floor, by the same
 * amount whatever it has been doing, and a hole is where it goes through.
 */
public final class TramLine {
    /** Cars, the length of one, how far from the front of one to the front of the next, and how far its wheels are either side of its middle. */
    public static final int CARS = 3;
    public static final double CAR = 5.5, PITCH = 7, WHEELS = 1.8, LENGTH = CAR + PITCH * (CARS - 1);
    /** Half as wide as what gets hit, how deep it goes, over how long a slope, and how far outside the end the hole is. */
    public static final double HALF = 2.05, DEEP = 8, SLOPE = 8, HOLE = 2.5;
    /** It never leaves slower than this, however it came. */
    private static final double AWAY = 1.15;

    /** For {@link #flat}, in quarters of a block. */
    private static final double[] FLAT = new double[64];

    static {
        double d = 0, s = 0;
        for (int i = 1; i < FLAT.length; i++) {
            for (; s < i / 4.; d += .01) s += Math.hypot(.01, dip(d + .01) - dip(d));
            FLAT[i] = d;
        }
    }

    public final int first, count;
    /** Rows of when, x, y, z, and how far along. */
    private double[] k = new double[5 * 32];
    private int n;

    public TramLine(int first, int count) {
        this.first = first;
        this.count = count;
    }

    /** Straight, from the hole at x, z to the hole this far off, with its front out of the first at that time. */
    public static TramLine straight(double at, double x, double y, double z, float yaw, double length, double speed, int first, int count) {
        TramLine l = new TramLine(first, count);
        double r = Math.toRadians(yaw), dx = -Math.sin(r), dz = Math.cos(r), run = Math.max(1, length - 2 * HOLE);
        l.add(at + HOLE / speed, x + dx * HOLE, y, z + dz * HOLE);
        l.add(at + (HOLE + run) / speed, x + dx * (HOLE + run), y, z + dz * (HOLE + run));
        return l;
    }

    /** Round and round. turn is where on the circle it comes up, in radians, and way is 1 or -1. */
    public static TramLine circle(double at, double x, double y, double z, double radius, double turn, int way, double laps, double speed) {
        TramLine l = new TramLine(0, CARS);
        int steps = (int) Math.ceil(laps * 40);
        for (int i = 0; i <= steps; i++) {
            double a = turn + way * laps * 2 * Math.PI * i / steps;
            l.add(at + laps * 2 * Math.PI * radius * i / steps / speed, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius);
        }
        return l;
    }

    public TramLine add(double at, double x, double y, double z) {
        if (n * 5 + 5 > k.length) k = Arrays.copyOf(k, k.length * 2);
        double s = 0;
        if (n > 0) {
            double dx = x - k[n * 5 - 4], dy = y - k[n * 5 - 3], dz = z - k[n * 5 - 2];
            s = k[n * 5 - 1] + Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        k[n * 5] = at;
        k[n * 5 + 1] = x;
        k[n * 5 + 2] = y;
        k[n * 5 + 3] = z;
        k[n * 5 + 4] = s;
        n++;
        return this;
    }

    /** Over the top, out of the floor in one place and into it in another, whether it is under the first already or not. */
    public void leap(double land, double flight, double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax, dz = bz - az, d = Math.max(.1, Math.hypot(dx, dz)), up = land - flight, before;
        dx /= d;
        dz /= d;
        if (n == 0) {
            before = up - 12;
            add(before, ax - dx * 2, ay - 14, az - dz * 2);
        } else {
            // Down the way it was going and up the way it is going next, which is a loop somewhere under the floor.
            before = ends();
            double px = k[n * 5 - 4] - k[n * 5 - 9], pz = k[n * 5 - 2] - k[n * 5 - 7], pd = Math.max(.1, Math.hypot(px, pz)), gap = up - before;
            px /= pd;
            pz /= pd;
            add(before + gap * .25, ax + px * 1.2, ay - 3.4, az + pz * 1.2);
            add(before + gap * .5, ax + (px - dx) * 1.2, ay - 5.6, az + (pz - dz) * 1.2);
        }
        add(up - (up - before) * .25, ax - dx * 1.2, ay - 3.4, az - dz * 1.2);
        int steps = 10;
        double high = 4.6 + d * .16;
        for (int i = 0; i <= steps; i++) {
            double u = i / (double) steps;
            add(up + flight * u, ax + (bx - ax) * u, ay + (by - ay) * u + 4 * high * u * (1 - u), az + (bz - az) * u);
        }
    }

    public int size() {
        return n;
    }

    public double begins() {
        return k[0];
    }

    public double ends() {
        return k[n * 5 - 5];
    }

    /** From its first point to its last. */
    public double length() {
        return k[n * 5 - 1];
    }

    private double speed(int i) {
        return (k[i * 5 + 9] - k[i * 5 + 4]) / Math.max(.01, k[i * 5 + 5] - k[i * 5]);
    }

    /** How far along its front is. */
    public double front(double now) {
        if (n < 2) return n == 0 ? -99 : (now - k[0]) * .5;
        if (now <= k[0]) return (now - k[0]) * Math.max(.4, speed(0));
        for (int i = 0; i < n - 1; i++) if (now < k[i * 5 + 5]) return k[i * 5 + 4] + (now - k[i * 5]) * speed(i);
        return length() + (now - ends()) * Math.max(AWAY, speed(n - 2));
    }

    /** How far along the middle of a car is. */
    public double middle(int car, double now) {
        return front(now) - CAR / 2 - (car - first) * PITCH;
    }

    public boolean has(int car) {
        return car >= first && car < first + count;
    }

    /** The place this far along. */
    public void at(double s, double[] out) {
        if (n == 1) {
            out[0] = k[1];
            out[1] = k[2] - dip(flat(Math.abs(s)));
            out[2] = k[3];
            return;
        }
        int i = 0;
        while (i < n - 2 && s > k[i * 5 + 9]) i++;
        double a = k[i * 5 + 4], b = k[i * 5 + 9], u = (s - a) / (b - a), level = Math.max(0, Math.min(1, u)), over = u < 0 ? -flat(a - s) : u > 1 ? flat(s - b) : 0;
        double dx = k[i * 5 + 6] - k[i * 5 + 1], dz = k[i * 5 + 8] - k[i * 5 + 3], flat = Math.hypot(dx, dz);
        // Off either end it goes on the way it was going, less whatever that had of up and down.
        out[0] = k[i * 5 + 1] + dx * level + (flat < .01 ? 0 : dx / flat * over);
        out[1] = k[i * 5 + 2] + (k[i * 5 + 7] - k[i * 5 + 2]) * level - dip(Math.abs(over));
        out[2] = k[i * 5 + 3] + dz * level + (flat < .01 ? 0 : dz / flat * over);
    }

    /** How far along the floor that much of the slope gets, or the couplings would be pulled out on the way down. */
    private static double flat(double s) {
        int i = (int) (s * 4);
        if (i >= FLAT.length - 1) return FLAT[FLAT.length - 1] + (s - (FLAT.length - 1) / 4.) * .86;
        return FLAT[i] + (FLAT[i + 1] - FLAT[i]) * (s * 4 - i);
    }

    private static double dip(double d) {
        double t = Math.min(1, d / SLOPE);
        return DEEP * t * t * (3 - 2 * t) + Math.max(0, d - SLOPE) * .6;
    }

    /** Where a car stands: the place of its middle, then the way it looks and how far up, in radians. False when it is out of sight. */
    public boolean car(int car, double now, double[] out) {
        double s = middle(car, now);
        if (n == 0 || s < -SLOPE - 4 || s > length() + SLOPE + 4) return false;
        place(s, WHEELS, out);
        return true;
    }

    /** The same for anything that sits on it at two places this far either side of s. */
    public void place(double s, double wheels, double[] out) {
        double[] f = new double[3], r = new double[3];
        at(s + wheels, f);
        at(s - wheels, r);
        for (int i = 0; i < 3; i++) out[i] = (f[i] + r[i]) / 2;
        double dx = f[0] - r[0], dz = f[2] - r[2];
        out[3] = Math.atan2(-dx, dz);
        out[4] = Math.atan2(f[1] - r[1], Math.hypot(dx, dz));
    }

    /** When the last of it has gone. */
    public double gone() {
        return n < 2 ? k[0] + 20 : ends() + (CAR + (count - 1) * PITCH + HOLE + 2) / Math.max(AWAY, speed(n - 2));
    }
}
