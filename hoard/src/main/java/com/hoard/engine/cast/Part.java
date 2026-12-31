package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** Somewhere a big creature can be hit: a box on one of its bones. Kinds that have them say so by being {@link Has}. */
public final class Part {
    public interface Has {
        /** Always the same ones in the same order. Those that break come first, so that {@link Motion#lost} can count them. */
        Part[] parts();
    }

    public final String name, bone;
    /** In pixels, in the space of the bone. */
    public final float x0, y0, z0, x1, y1, z1;
    /** What a blow here is multiplied by: 0 glances off, 1 is ordinary, 2 is where to aim. */
    public final float worth;
    /** How much of a beating it takes before it comes off, as a share of the creature's whole health; 0 never does. */
    public final float breaks;
    /** What falls to the ground when it does, standing on its own origin; or null. */
    public final Model piece;

    public Part(String name, String bone, double x0, double y0, double z0, double x1, double y1, double z1, double worth, double breaks, Model piece) {
        this.name = name;
        this.bone = bone;
        this.x0 = (float) x0;
        this.y0 = (float) y0;
        this.z0 = (float) z0;
        this.x1 = (float) x1;
        this.y1 = (float) y1;
        this.z1 = (float) z1;
        this.worth = (float) worth;
        this.breaks = (float) breaks;
        this.piece = piece;
    }

    /**
     * How far along the way from a to b, 0 to 1, something this thick first touches it, or more than 1 if it does not. Both in blocks in the
     * creature's own space (x to its right, y up, z behind it); the pose has to be settled.
     */
    public float touch(Pose p, float ax, float ay, float az, float bx, float by, float bz, float thick) {
        float g = p.model.grain;
        float[] m = p.at[p.model.get(bone).index];
        float from = 0, to = 1;
        for (int i = 0; i < 3; i++) {
            float lx = m[i * 4], ly = m[i * 4 + 1], lz = m[i * 4 + 2], l = lx * lx + ly * ly + lz * lz;
            if (l < 1e-6f) return 2;
            float a = ((ax * g - m[12]) * lx + (ay * g - m[13]) * ly + (az * g - m[14]) * lz) / l;
            float b = ((bx * g - m[12]) * lx + (by * g - m[13]) * ly + (bz * g - m[14]) * lz) / l;
            float t = thick * g / (float) Math.sqrt(l), lo = (i == 0 ? x0 : i == 1 ? y0 : z0) - t, hi = (i == 0 ? x1 : i == 1 ? y1 : z1) + t, d = b - a;
            if (Math.abs(d) < 1e-6f) {
                if (a < lo || a > hi) return 2;
                continue;
            }
            float s = (lo - a) / d, e = (hi - a) / d;
            from = Math.max(from, Math.min(s, e));
            to = Math.min(to, Math.max(s, e));
            if (from > to) return 2;
        }
        return from;
    }

    /** The middle of it, in blocks, in the creature's own space. */
    public float[] middle(Pose p, float[] out) {
        M4.point(p.at[p.model.get(bone).index], (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2, out);
        for (int i = 0; i < 3; i++) out[i] /= p.model.grain;
        return out;
    }
}
