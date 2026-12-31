package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * An arm or a leg: two bones and whatever is on the end of them. Say where the end should be and it finds how to bend, so that feet stay
 * where they are put and hands go where the swing needs them.
 */
final class Limb {
    final String name;
    final boolean foot;
    /** Hip, knee, ankle; or shoulder, elbow, wrist. */
    final int a, b, c;
    final int above;
    final float upper, lower;
    /** Where the end is at rest, in the model's space, and for a foot how far it goes in front of and behind the ankle, and how high the ankle is. */
    final float[] rest = new float[3];
    float toe, heel, ankle;
    /** Which way the knee or elbow points, in the space of what the limb hangs from. */
    final float[] bend = {0, 0, -1};
    /** For feet: at what part of the cycle it comes down, walking and running. */
    float walkBeat, runBeat;
    /** Pixels further out, and further forward, that it stands when it is ready to fight. */
    float readyOut, readyFront;
    private final float[] upper0 = new float[3], lower0 = new float[3];
    private float[] flat0, flat1;

    Limb(String name, boolean foot, Pose at, String a, String b, String c) {
        Model m = at.model;
        this.name = name;
        this.foot = foot;
        this.a = m.get(a).index;
        this.b = m.get(b).index;
        this.c = m.get(c).index;
        above = m.get(a).parent.index;
        Model.Bone lb = m.get(b), lc = m.get(c);
        upper = unit(lb.x, lb.y, lb.z, upper0);
        lower = unit(lc.x, lc.y, lc.z, lower0);
        System.arraycopy(at.at[this.c], 12, rest, 0, 3);
    }

    Limb bends(double x, double y, double z) {
        unit((float) x, (float) y, (float) z, bend);
        flat0 = flat1 = null;
        return this;
    }

    static float unit(float x, float y, float z, float[] out) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        if (l < 1e-6f) l = 1e-6f;
        out[0] = x / l;
        out[1] = y / l;
        out[2] = z / l;
        return l;
    }

    /** Three upright axes as the columns of a matrix: along, the hinge, and across both. */
    private static void frame(float ax, float ay, float az, float hx, float hy, float hz, float[] m) {
        float d = ax * hx + ay * hy + az * hz;
        hx -= ax * d;
        hy -= ay * d;
        hz -= az * d;
        float l = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (l < 1e-5f) {
            hx = 1;
            hy = hz = 0;
        } else {
            hx /= l;
            hy /= l;
            hz /= l;
        }
        m[0] = ax;
        m[1] = ay;
        m[2] = az;
        m[4] = hx;
        m[5] = hy;
        m[6] = hz;
        m[8] = ay * hz - az * hy;
        m[9] = az * hx - ax * hz;
        m[10] = ax * hy - ay * hx;
    }

    /** out = a * b turned round, turns only. */
    static void timesBack(float[] a, float[] b, float[] out) {
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++) out[c * 4 + r] = a[r] * b[c] + a[4 + r] * b[4 + c] + a[8 + r] * b[8 + c];
    }

    /** out = a turned round * b, turns only. */
    static void backTimes(float[] a, float[] b, float[] out) {
        for (int c = 0; c < 3; c++)
            for (int r = 0; r < 3; r++) out[c * 4 + r] = a[r * 4] * b[c * 4] + a[r * 4 + 1] * b[c * 4 + 1] + a[r * 4 + 2] * b[c * 4 + 2];
    }

    /** Makes this turn the bone's own, whatever it was. */
    static void put(Pose p, int bone, float[] m) {
        Model.Bone k = p.model.bones.get(bone);
        int i = bone * 9;
        p.set[i] = (float) Math.atan2(m[6], m[10]) - k.rx;
        p.set[i + 1] = (float) Math.asin(Math.max(-1, Math.min(1, -m[2]))) - k.ry;
        p.set[i + 2] = (float) Math.atan2(m[1], m[0]) - k.rz;
    }

    /** Only the turns of a matrix that may also have grown. */
    static void turns(float[] m, float[] out) {
        for (int c = 0; c < 12; c += 4) {
            float l = 1 / (float) Math.sqrt(m[c] * m[c] + m[c + 1] * m[c + 1] + m[c + 2] * m[c + 2]);
            for (int r = 0; r < 3; r++) out[c + r] = m[c + r] * l;
        }
    }

    /** Room to work in; one for each creature on the stage, so that nothing is made while drawing. */
    static final class Room {
        final float[] above = new float[16], f0 = new float[16], f1 = new float[16], up = new float[16], low = new float[16], own = new float[16], want = new float[16], t = new float[3], v = new float[3];
    }

    /**
     * Bends the limb so that its end is at x y z in the model's space (pixels). twist swings the knee or elbow round, in radians. end is
     * the turn the hand or foot should have in the model's space, or null to leave it as it is on the end of the limb. What the limb
     * hangs from must be settled; the limb is settled afterwards. was holds which way the elbow went last time, four numbers from i on, and it
     * turns no further than most from there: a hand that passes the shoulder would otherwise throw it from one side to the other at once.
     */
    void reach(Pose p, float x, float y, float z, float twist, float[] end, Room r, float[] was, int i, float most) {
        Model.Bone k = p.model.bones.get(a);
        turns(p.at[above], r.above);
        float[] at = p.at[above];
        M4.point(at, k.x + p.set[a * 9 + 3], k.y + p.set[a * 9 + 4], k.z + p.set[a * 9 + 5], r.t);
        float dx = x - r.t[0], dy = y - r.t[1], dz = z - r.t[2];
        float grown = (float) Math.sqrt(at[0] * at[0] + at[1] * at[1] + at[2] * at[2]);
        float vx = (r.above[0] * dx + r.above[1] * dy + r.above[2] * dz) / grown, vy = (r.above[4] * dx + r.above[5] * dy + r.above[6] * dz) / grown, vz = (r.above[8] * dx + r.above[9] * dy + r.above[10] * dz) / grown;
        float far = unit(vx, vy, vz, r.v);
        float ux = r.v[0], uy = r.v[1], uz = r.v[2];
        far = Math.max(Math.abs(upper - lower) + .3f, Math.min((upper + lower) * .9985f, far));
        // The hinge: at right angles to the way there and to where the knee should point.
        float bx = bend[0], by = bend[1], bz = bend[2];
        if (twist != 0) {
            float cs = (float) Math.cos(twist), sn = (float) Math.sin(twist), d = (ux * bx + uy * by + uz * bz) * (1 - cs);
            float tx = bx * cs + (uy * bz - uz * by) * sn + ux * d, ty = by * cs + (uz * bx - ux * bz) * sn + uy * d, tz = bz * cs + (ux * by - uy * bx) * sn + uz * d;
            bx = tx;
            by = ty;
            bz = tz;
        }
        float hx = uy * bz - uz * by, hy = uz * bx - ux * bz, hz = ux * by - uy * bx;
        float l = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (l < 1e-4f) {
            hx = 1;
            hy = hz = 0;
        } else {
            hx /= l;
            hy /= l;
            hz /= l;
        }
        // Which way the knee goes: hinge x way.
        float kx = hy * uz - hz * uy, ky = hz * ux - hx * uz, kz = hx * uy - hy * ux;
        if (was != null) {
            if (was[i + 3] > 0) {
                float d = was[i] * ux + was[i + 1] * uy + was[i + 2] * uz;
                float ox = was[i] - ux * d, oy = was[i + 1] - uy * d, oz = was[i + 2] - uz * d, long_ = (float) Math.sqrt(ox * ox + oy * oy + oz * oz);
                if (long_ > .05f) {
                    ox /= long_;
                    oy /= long_;
                    oz /= long_;
                    float along = ox * kx + oy * ky + oz * kz;
                    float cx = uy * oz - uz * oy, cy = uz * ox - ux * oz, cz = ux * oy - uy * ox;
                    float across = cx * kx + cy * ky + cz * kz, turn = (float) Math.atan2(across, along);
                    if (Math.abs(turn) > most) {
                        float cs = (float) Math.cos(most), sn = (float) Math.sin(most) * Math.signum(turn);
                        kx = ox * cs + cx * sn;
                        ky = oy * cs + cy * sn;
                        kz = oz * cs + cz * sn;
                        hx = uy * kz - uz * ky;
                        hy = uz * kx - ux * kz;
                        hz = ux * ky - uy * kx;
                    }
                }
            }
            was[i] = kx;
            was[i + 1] = ky;
            was[i + 2] = kz;
            was[i + 3] = 1;
        }
        float cos = (upper * upper + far * far - lower * lower) / (2 * upper * far), sin = (float) Math.sqrt(Math.max(0, 1 - cos * cos));
        float px = ux * cos + kx * sin, py = uy * cos + ky * sin, pz = uz * cos + kz * sin;
        float qx = (ux * far - px * upper) / lower, qy = (uy * far - py * upper) / lower, qz = (uz * far - pz * upper) / lower;
        if (flat0 == null) {
            // The same two at rest.
            float rx = upper0[1] * bend[2] - upper0[2] * bend[1], ry = upper0[2] * bend[0] - upper0[0] * bend[2], rz = upper0[0] * bend[1] - upper0[1] * bend[0];
            float[] g = new float[16], h = new float[16];
            frame(upper0[0], upper0[1], upper0[2], rx, ry, rz, g);
            frame(lower0[0], lower0[1], lower0[2], rx, ry, rz, h);
            flat1 = h;
            flat0 = g;
        }
        frame(px, py, pz, hx, hy, hz, r.f1);
        timesBack(r.f1, flat0, r.up);
        put(p, a, r.up);
        p.settle(a);
        frame(qx, qy, qz, hx, hy, hz, r.f1);
        timesBack(r.f1, flat1, r.low);
        backTimes(r.up, r.low, r.own);
        put(p, b, r.own);
        p.settle(b);
        if (end != null) {
            turns(p.at[b], r.low);
            backTimes(r.low, end, r.own);
            put(p, c, r.own);
        }
        p.settle(c);
    }
}
