package com.hoard.engine.cast;

import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** A bone that swings by itself: a tail, an ear, a strap, the hem of a coat. It is held to where the pose puts it by a spring, and the rest is weight and air. */
final class Dangle {
    final int bone, above;
    /** From its joint to its end, at rest, in its own space. */
    final float ax, ay, az, length;
    /** How hard it is pulled back to its place, how much the air slows it, and how heavy it is. */
    final float stiff, drag, weight;
    /** The furthest it may swing from where the pose puts it, as a cosine. */
    final float most;

    Dangle(Model m, String bone, double x, double y, double z, double stiff, double drag, double weight, double mostDegrees) {
        Model.Bone b = m.get(bone);
        this.bone = b.index;
        above = b.parent.index;
        float[] u = new float[3];
        length = Limb.unit((float) x * (b.side < 0 ? -1 : 1), (float) y, (float) z, u);
        ax = u[0];
        ay = u[1];
        az = u[2];
        this.stiff = (float) stiff;
        this.drag = (float) drag;
        this.weight = (float) weight;
        most = (float) Math.cos(Math.toRadians(mostDegrees));
    }

    /** s: where its end is and how fast it is going, six numbers from i on, kept from one moment to the next. body: how fast the whole of it is moving, pixels a second, and turning. */
    void swing(Pose p, float[] s, int i, float dt, boolean fresh, float vx, float vy, float vz, float turning, Limb.Room r) {
        p.settle(bone);
        float[] m = p.at[bone];
        float ox = m[12], oy = m[13], oz = m[14];
        float hx = m[0] * ax + m[4] * ay + m[8] * az, hy = m[1] * ax + m[5] * ay + m[9] * az, hz = m[2] * ax + m[6] * ay + m[10] * az;
        float grown = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        hx /= grown;
        hy /= grown;
        hz /= grown;
        if (fresh) {
            s[i] = ox + hx * length;
            s[i + 1] = oy + hy * length;
            s[i + 2] = oz + hz * length;
            s[i + 3] = vx;
            s[i + 4] = vy;
            s[i + 5] = vz;
        }
        int steps = Math.max(1, (int) Math.ceil(dt * 90));
        float d = dt / steps;
        for (int n = 0; n < steps && dt > 0; n++) {
            float x = s[i], y = s[i + 1], z = s[i + 2];
            float gx = (ox + hx * length - x) * stiff - s[i + 3] * drag, gy = (oy + hy * length - y) * stiff - s[i + 4] * drag - weight, gz = (oz + hz * length - z) * stiff - s[i + 5] * drag;
            s[i + 3] += gx * d;
            s[i + 4] += gy * d;
            s[i + 5] += gz * d;
            float turn = turning * d, nx = x + (s[i + 3] - vx) * d - z * turn, ny = y + (s[i + 4] - vy) * d, nz = z + (s[i + 5] - vz) * d + x * turn;
            // It cannot come off, and it cannot go through what it hangs from.
            float lx = nx - ox, ly = ny - oy, lz = nz - oz, l = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
            if (l < 1e-4f) {
                lx = hx;
                ly = hy;
                lz = hz;
                l = 1;
            }
            lx /= l;
            ly /= l;
            lz /= l;
            float c = lx * hx + ly * hy + lz * hz;
            if (c < most) {
                float sx = lx - hx * c, sy = ly - hy * c, sz = lz - hz * c, sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz), sin = (float) Math.sqrt(1 - most * most);
                if (sl < 1e-4f) sl = 1;
                lx = hx * most + sx / sl * sin;
                ly = hy * most + sy / sl * sin;
                lz = hz * most + sz / sl * sin;
            }
            nx = ox + lx * length;
            ny = oy + ly * length;
            nz = oz + lz * length;
            // How fast it is really going, once it has been held to all that.
            s[i + 3] += ((nx - x + z * turn) / d + vx - s[i + 3]) * .85f;
            s[i + 4] += ((ny - y) / d + vy - s[i + 4]) * .85f;
            s[i + 5] += ((nz - z - x * turn) / d + vz - s[i + 5]) * .85f;
            s[i] = nx;
            s[i + 1] = ny;
            s[i + 2] = nz;
        }
        float tx = (s[i] - ox) / length, ty = (s[i + 1] - oy) / length, tz = (s[i + 2] - oz) / length;
        // The shortest turn that takes where it was to where it is now, put in front of its own.
        float cx = hy * tz - hz * ty, cy = hz * tx - hx * tz, cz = hx * ty - hy * tx, c = hx * tx + hy * ty + hz * tz;
        if (c < -.999f || c > .99999f) return;
        float k = 1 / (1 + c);
        float[] q = r.f0, own = r.f1, up = r.up;
        q[0] = c + cx * cx * k;
        q[1] = cz + cx * cy * k;
        q[2] = -cy + cx * cz * k;
        q[4] = -cz + cx * cy * k;
        q[5] = c + cy * cy * k;
        q[6] = cx + cy * cz * k;
        q[8] = cy + cx * cz * k;
        q[9] = -cx + cy * cz * k;
        q[10] = c + cz * cz * k;
        Limb.turns(m, own);
        for (int a = 0; a < 12; a += 4)
            for (int b = 0; b < 3; b++) up[a + b] = q[b] * own[a] + q[4 + b] * own[a + 1] + q[8 + b] * own[a + 2];
        Limb.turns(p.at[above], own);
        Limb.backTimes(own, up, r.low);
        Limb.put(p, bone, r.low);
        p.settle(bone);
    }
}
