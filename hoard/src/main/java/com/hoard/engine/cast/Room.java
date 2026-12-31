package com.hoard.engine.cast;

/**
 * Keeps somebody out of something as big as a house: finds the shortest way out of all of its boxes together, never out of one and into the
 * next, and gives way softly. Nothing in here is faster than a walk, whatever the big thing does. All in its own space, in blocks.
 */
public final class Room {
    /** Blocks a second: the most anybody is moved by being leaned on. */
    public static final float WALK = 4.3f;
    private static final int WAYS = 24;

    /** Which way is out, x and z, one long; and how far, 0 for not in it at all. */
    public float outX, outZ, deep;
    private float keptX, keptZ;
    private int held;
    private final float[] x0, z0, x1, z1;
    private int n;

    public Room() {
        x0 = new float[64];
        z0 = new float[64];
        x1 = new float[64];
        z1 = new float[64];
    }

    private static boolean trunk(String s) {
        return s.equals("chest") || s.equals("belly") || s.equals("haunches") || s.startsWith("back");
    }

    /** How much more room our eyes want round this piece than its box. */
    private static float margin(String s) {
        return s.contains("foot") || s.startsWith("tail") ? .4f : s.equals("head") || s.startsWith("neck") ? 1.25f : 1.2f;
    }

    /** Looks round somebody whose feet are here. */
    public void look(String[] names, float[][] bulk, float x, float y, float z) {
        n = 0;
        for (int i = 0; i < names.length && n < x0.length; i++) {
            float[] b = bulk[i];
            boolean trunk = trunk(names[i]);
            float low = trunk && b[1] < 5 ? -1 : b[1] - .2f, m = margin(names[i]);
            if (y + 1.8f < low || y > b[4] - (names[i].startsWith("tail") ? .3f : 0)) continue;
            x0[n] = b[0] - m;
            z0[n] = b[2] - m;
            x1[n] = b[3] + m;
            z1[n++] = b[5] + m;
        }
        deep = 0;
        if (free(x, z, 1, 0) <= 0) {
            held = 0;
            return;
        }
        float best = 1e9f, bx = 1, bz = 0;
        for (int i = 0; i < WAYS; i++) {
            double a = i * Math.PI * 2 / WAYS;
            float dx = (float) Math.cos(a), dz = (float) Math.sin(a), d = free(x, z, dx, dz);
            if (d < best) {
                best = d;
                bx = dx;
                bz = dz;
            }
        }
        // It keeps to the way it had chosen unless another is a good deal shorter, or we would be shaken between the two.
        if (held > 0) {
            float d = free(x, z, keptX, keptZ);
            if (d < best * 1.25f + .25f) {
                best = d;
                bx = keptX;
                bz = keptZ;
            }
        }
        held = 1;
        keptX = bx;
        keptZ = bz;
        // Round towards it, rather than to it.
        float ease = outX == 0 && outZ == 0 ? 1 : .5f;
        outX += (bx - outX) * ease;
        outZ += (bz - outZ) * ease;
        float l = (float) Math.sqrt(outX * outX + outZ * outZ);
        if (l < .2f) {
            outX = bx;
            outZ = bz;
        } else {
            outX /= l;
            outZ /= l;
        }
        deep = best;
    }

    /** How far to go this way until none of them is round us any more. */
    private float free(float x, float z, float dx, float dz) {
        float t = 0;
        for (int go = 0; go < 24; go++) {
            float to = t, px = x + dx * t, pz = z + dz * t;
            for (int i = 0; i < n; i++) {
                if (px <= x0[i] || px >= x1[i] || pz <= z0[i] || pz >= z1[i]) continue;
                float a = dx > 1e-4f ? (x1[i] - x) / dx : dx < -1e-4f ? (x0[i] - x) / dx : 1e9f, b = dz > 1e-4f ? (z1[i] - z) / dz : dz < -1e-4f ? (z0[i] - z) / dz : 1e9f;
                to = Math.max(to, Math.min(a, b) + .002f);
            }
            if (to <= t) return t;
            t = to;
        }
        return t;
    }

    /**
     * How far to be moved in so many seconds: nothing at the edge of it, and at most a walk. Whatever somebody has just gone further in by his own
     * steps he is given back besides, for that is not being pushed, only stopped.
     *
     * @param went how far he went that way in that time: less than nothing is inwards
     */
    public float step(float seconds, float went) {
        return Math.min(deep, Math.min(WALK, .4f + deep * 9) * seconds + Math.max(0, -went) * Math.min(1, deep / .3f));
    }

    /** What is left of a speed into it: at the edge all of it, a hand's breadth in, none. */
    public float into(float speed) {
        return speed >= 0 ? speed : speed * Math.max(0, 1 - deep / .3f);
    }
}
