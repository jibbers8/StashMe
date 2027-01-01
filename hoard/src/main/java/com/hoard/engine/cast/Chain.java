package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** A chain between two places: so many links, every other one on its edge, each a bone with no other above it. */
public final class Chain {
    private final int[] link;
    /** From the middle of one link to the middle of the next, in pixels. */
    private final float each;

    /** So many of them, each that wide, long and thick. */
    public Chain(Model on, String name, int many, int wide, int long_, int thick, Paint a, Paint b) {
        link = new int[many];
        each = long_ - thick * 1.45f;
        int t = thick;
        double w = wide / 2.0, l = long_ / 2.0, h = t / 2.0;
        for (int i = 0; i < many; i++) {
            Model.Bone k = on.root(name + i, 0, 0, 0);
            Paint p = i % 2 == 0 ? a : b;
            for (int e = -1; e <= 1; e += 2) {
                if (i % 2 == 0) k.box(e > 0 ? w - t : -w, -h, -l, t, t, long_, p).box(-w + t, -h, e > 0 ? l - t : -l, wide - 2 * t, t, t, p);
                else k.box(-h, e > 0 ? w - t : -w, -l, t, t, long_, p).box(-h, -w + t, e > 0 ? l - t : -l, t, wide - 2 * t, t, p);
            }
            link[i] = k.index;
        }
    }

    public static Chain iron(Model on, String name, int many, int wide, int long_, int thick, int colour) {
        Coat c = Coat.plate(Coat.ramp(colour));
        return new Chain(on, name, many, wide, long_, thick, c, c.shade(-1));
    }

    /** All of it together, drawn tight. */
    public float all() {
        return each * link.length;
    }

    public void gone(Pose p) {
        for (int b : link) none(p, b);
    }

    /**
     * From there to there, hanging down by so much in the middle, and nowhere lower than the floor. What does not fit in is not drawn.
     *
     * @param ripple pixels it swings by, this way and that
     */
    public void hang(Pose p, float[] a, float[] b, float sag, float floor, float ripple, float time) {
        float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], far = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = Math.max(2, Math.min(link.length, Math.round((far + sag * sag * 2.67f / Math.max(12, far)) / each)));
        float flat = (float) Math.sqrt(dx * dx + dz * dz) + .01f, lx = a[0], ly = a[1], lz = a[2];
        for (int i = 0; i < link.length; i++) {
            if (i >= n) {
                none(p, link[i]);
                continue;
            }
            float u = (i + 1f) / n, hump = 4 * u * (1 - u), side = ripple * hump * (float) Math.sin(time * 5 - u * 9);
            float x = a[0] + dx * u - dz / flat * side, z = a[2] + dz * u + dx / flat * side, y = Math.max(floor, a[1] + dy * u - sag * hump + ripple * hump * .6f * (float) Math.sin(time * 7.3 + u * 12));
            lie(p, link[i], (x + lx) / 2, (y + ly) / 2, (z + lz) / 2, x - lx, y - ly, z - lz, 0);
            lx = x;
            ly = y;
            lz = z;
        }
    }

    /** A root bone that is to lie along that way, and the point that many pixels along it to be there. */
    static void lie(Pose p, int bone, float x, float y, float z, float dx, float dy, float dz, float along) {
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + .001f;
        int i = bone * 9;
        p.set[i] = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        p.set[i + 1] = (float) Math.atan2(-dx, -dz);
        p.set[i + 2] = 0;
        p.set[i + 3] = x - dx / l * along;
        p.set[i + 4] = y - dy / l * along;
        p.set[i + 5] = z - dz / l * along;
        p.set[i + 6] = p.set[i + 7] = p.set[i + 8] = 1;
    }

    static void none(Pose p, int bone) {
        p.set[bone * 9 + 6] = p.set[bone * 9 + 7] = p.set[bone * 9 + 8] = .001f;
    }
}
