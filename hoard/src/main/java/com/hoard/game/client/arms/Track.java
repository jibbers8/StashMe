package com.hoard.game.client.arms;

/**
 * The way one hand goes through a move: where it is at certain moments, and smoothly from one to the next. Rows are
 * {seconds, x, y, z, az, el, roll}; a roll left out is worked out so that the edge leads. An eighth
 * number is how far the hand is open.
 */
public final class Track {
    private final float[][] k;

    public Track(double[]... rows) {
        k = new float[rows.length][8];
        for (int i = 0; i < rows.length; i++) for (int j = 0; j < rows[i].length; j++) k[i][j] = (float) rows[i][j];
        for (int i = 0; i < k.length; i++) {
            if (rows[i].length > 6) continue;
            int a = Math.max(0, i - 1), b = Math.min(k.length - 1, i + 1);
            float daz = (k[b][4] - k[a][4]) * (float) Math.cos(Math.toRadians(k[i][5])), del = k[b][5] - k[a][5];
            k[i][6] = Math.abs(daz) + Math.abs(del) < 12 ? i > 0 ? k[i - 1][6] : 0 : (float) Math.toDegrees(Math.atan2(del, daz));
        }
        for (int i = 1; i < k.length; i++) k[i][6] = k[i - 1][6] + Hand.near(k[i - 1][6], k[i][6]);
    }

    public float end() {
        return k[k.length - 1][0];
    }

    public Hand at(float t, Hand out) {
        int n = k.length - 1, i = 0;
        if (t <= k[0][0]) return fill(k[0], out);
        if (t >= k[n][0]) return fill(k[n], out);
        while (t > k[i + 1][0]) i++;
        float[] a = k[i], b = k[i + 1], v = SPARE.get();
        float d = b[0] - a[0], s = (t - a[0]) / d, s2 = s * s, s3 = s2 * s;
        for (int j = 1; j < 8; j++) v[j] = (2 * s3 - 3 * s2 + 1) * a[j] + (s3 - 2 * s2 + s) * d * slope(i, j) + (3 * s2 - 2 * s3) * b[j] + (s3 - s2) * d * slope(i + 1, j);
        return fill(v, out);
    }

    private static final ThreadLocal<float[]> SPARE = new ThreadLocal<float[]>() {
        @Override
        protected float[] initialValue() {
            return new float[8];
        }
    };

    /** How fast it is going at a key: nothing where it turns back, and never so fast that it overshoots. */
    private float slope(int i, int j) {
        if (i == 0 || i == k.length - 1) return 0;
        float l = (k[i][j] - k[i - 1][j]) / (k[i][0] - k[i - 1][0]), r = (k[i + 1][j] - k[i][j]) / (k[i + 1][0] - k[i][0]);
        if (l * r <= 0) return 0;
        float wl = 2 * (k[i + 1][0] - k[i][0]) + k[i][0] - k[i - 1][0], wr = k[i + 1][0] - k[i][0] + 2 * (k[i][0] - k[i - 1][0]);
        return (wl + wr) / (wl / l + wr / r);
    }

    private static Hand fill(float[] v, Hand h) {
        h.x = v[1];
        h.y = v[2];
        h.z = v[3];
        h.az = v[4];
        // Once all the way round is the same as not at all, and whoever goes on from here should not turn back through it.
        h.el = v[5] < -180 ? v[5] + 360 : v[5];
        h.roll = v[6];
        h.open = v[7];
        return h;
    }
}
