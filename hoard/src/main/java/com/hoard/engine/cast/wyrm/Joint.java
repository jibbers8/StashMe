package com.hoard.engine.cast.wyrm;

import com.hoard.engine.M4;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** Putting bones where they should be instead of turning them bit by bit. All in the space of the model. */
final class Joint {
    /** Which way a bone runs from its joint: neck and head forwards, tail back, legs down, wings to the right and to the left. */
    static final int AHEAD = 0, BACK = 1, DOWN = 2, RIGHT = 3, LEFT = 4;

    private Joint() {
    }

    /** Works out one bone from what it hangs from and how it is set. */
    static void place(Pose p, Model.Bone b) {
        float[] m = p.at[b.index];
        if (b.parent == null) M4.identity(m);
        else System.arraycopy(p.at[b.parent.index], 0, m, 0, 16);
        int i = b.index * 9;
        M4.move(m, b.x + p.set[i + 3], b.y + p.set[i + 4], b.z + p.set[i + 5]);
        M4.turn(m, 2, b.rz + p.set[i + 2]);
        M4.turn(m, 1, b.ry + p.set[i + 1]);
        M4.turn(m, 0, b.rx + p.set[i]);
    }

    /** The other way: this is where it is to be, so find out how it has to be set. What it hangs from has been placed and has not been grown. */
    static void put(Pose p, Model.Bone b, float[] m) {
        int i = b.index * 9;
        float[] to = p.at[b.index], h = b.parent == null ? null : p.at[b.parent.index];
        float x = m[12], y = m[13], z = m[14], r10, r00, r20, r21, r22;
        if (h == null) {
            r00 = m[0];
            r10 = m[1];
            r20 = m[2];
            r21 = m[6];
            r22 = m[10];
        } else {
            x -= h[12];
            y -= h[13];
            z -= h[14];
            float lx = h[0] * x + h[1] * y + h[2] * z, ly = h[4] * x + h[5] * y + h[6] * z, lz = h[8] * x + h[9] * y + h[10] * z;
            x = lx;
            y = ly;
            z = lz;
            r00 = h[0] * m[0] + h[1] * m[1] + h[2] * m[2];
            r10 = h[4] * m[0] + h[5] * m[1] + h[6] * m[2];
            r20 = h[8] * m[0] + h[9] * m[1] + h[10] * m[2];
            r21 = h[8] * m[4] + h[9] * m[5] + h[10] * m[6];
            r22 = h[8] * m[8] + h[9] * m[9] + h[10] * m[10];
        }
        p.set[i] = (float) Math.atan2(r21, r22) - b.rx;
        p.set[i + 1] = (float) Math.asin(Math.max(-1, Math.min(1, -r20))) - b.ry;
        p.set[i + 2] = (float) Math.atan2(r10, r00) - b.rz;
        p.set[i + 3] = x - b.x;
        p.set[i + 4] = y - b.y;
        p.set[i + 5] = z - b.z;
        if (to != m) System.arraycopy(m, 0, to, 0, 16);
    }

    /**
     * Puts a bone at a place, running along a direction (which must be one long), with its top (or for a leg its front) as near as it can be
     * to the hint. m is room to work in.
     */
    static void aim(Pose p, Model.Bone b, int runs, float x, float y, float z, float dx, float dy, float dz, float hx, float hy, float hz, float[] m) {
        float k = hx * dx + hy * dy + hz * dz;
        hx -= k * dx;
        hy -= k * dy;
        hz -= k * dz;
        float l = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (l < 1e-5f) {
            // The hint runs the same way as the bone: anything square to it will do.
            if (Math.abs(dy) < .9f) {
                hx = -dy * dx;
                hy = 1 - dy * dy;
                hz = -dy * dz;
            } else {
                hx = -dz * dx;
                hy = -dz * dy;
                hz = 1 - dz * dz;
            }
            l = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        }
        hx /= l;
        hy /= l;
        hz /= l;
        float zx, zy, zz, yx, yy, yz;
        switch (runs) {
            case AHEAD: zx = -dx; zy = -dy; zz = -dz; yx = hx; yy = hy; yz = hz; break;
            case BACK: zx = dx; zy = dy; zz = dz; yx = hx; yy = hy; yz = hz; break;
            case DOWN: yx = -dx; yy = -dy; yz = -dz; zx = -hx; zy = -hy; zz = -hz; break;
            default: {
                float s = runs == RIGHT ? 1 : -1;
                yx = hx;
                yy = hy;
                yz = hz;
                // z = x cross y
                zx = s * (dy * hz - dz * hy);
                zy = s * (dz * hx - dx * hz);
                zz = s * (dx * hy - dy * hx);
            }
        }
        m[0] = yy * zz - yz * zy;
        m[1] = yz * zx - yx * zz;
        m[2] = yx * zy - yy * zx;
        m[3] = 0;
        m[4] = yx;
        m[5] = yy;
        m[6] = yz;
        m[7] = 0;
        m[8] = zx;
        m[9] = zy;
        m[10] = zz;
        m[11] = 0;
        m[12] = x;
        m[13] = y;
        m[14] = z;
        m[15] = 1;
        put(p, b, m);
    }

    static float unit(float[] v) {
        float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l > 1e-6f) {
            v[0] /= l;
            v[1] /= l;
            v[2] /= l;
        }
        return l;
    }

    /** Turns v about the axis a (one long) by so many radians, right-handed. */
    static void about(float[] v, float ax, float ay, float az, float by) {
        float c = (float) Math.cos(by), s = (float) Math.sin(by), k = (v[0] * ax + v[1] * ay + v[2] * az) * (1 - c);
        float x = v[0] * c + (ay * v[2] - az * v[1]) * s + ax * k, y = v[1] * c + (az * v[0] - ax * v[2]) * s + ay * k, z = v[2] * c + (ax * v[1] - ay * v[0]) * s + az * k;
        v[0] = x;
        v[1] = y;
        v[2] = z;
    }

    static void about(float[] v, float[] a, float by) {
        about(v, a[0], a[1], a[2], by);
    }
}
