package com.hoard.engine.gl;

/** The six sides of what can be seen, so that nothing outside them is drawn. */
final class Planes {
    private final float[] p = new float[24];

    /** From the matrix that takes places, as seen from the eye, to the picture. */
    Planes of(float[] m) {
        for (int i = 0; i < 6; i++) {
            int row = i >> 1;
            float sign = (i & 1) == 0 ? 1 : -1;
            for (int c = 0; c < 4; c++) p[i * 4 + c] = m[c * 4 + 3] + sign * m[c * 4 + row];
        }
        return this;
    }

    boolean box(float x0, float y0, float z0, float x1, float y1, float z1) {
        for (int i = 0; i < 24; i += 4)
            if (p[i] * (p[i] > 0 ? x1 : x0) + p[i + 1] * (p[i + 1] > 0 ? y1 : y0) + p[i + 2] * (p[i + 2] > 0 ? z1 : z0) + p[i + 3] < 0) return false;
        return true;
    }

    boolean ball(float x, float y, float z, float r) {
        for (int i = 0; i < 24; i += 4)
            if (p[i] * x + p[i + 1] * y + p[i + 2] * z + p[i + 3] < -r * Math.sqrt(p[i] * p[i] + p[i + 1] * p[i + 1] + p[i + 2] * p[i + 2])) return false;
        return true;
    }
}
