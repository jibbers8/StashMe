package com.riftfall.client.living;

/** Where a model stands and which way it is turned: four by four, column by column. */
final class Place {
    final float[] m = new float[16];

    Place() {
        clear();
    }

    Place clear() {
        java.util.Arrays.fill(m, 0);
        m[0] = m[5] = m[10] = m[15] = 1;
        return this;
    }

    Place set(Place o) {
        System.arraycopy(o.m, 0, m, 0, 16);
        return this;
    }

    Place move(double x, double y, double z) {
        for (int i = 0; i < 3; i++) m[12 + i] += m[i] * x + m[4 + i] * y + m[8 + i] * z;
        return this;
    }

    Place scale(double x, double y, double z) {
        for (int i = 0; i < 3; i++) {
            m[i] *= x;
            m[4 + i] *= y;
            m[8 + i] *= z;
        }
        return this;
    }

    Place scale(double s) {
        return scale(s, s, s);
    }

    private Place turn(int a, int b, double rad) {
        float c = (float) Math.cos(rad), s = (float) Math.sin(rad);
        for (int i = 0; i < 3; i++) {
            float p = m[a + i], q = m[b + i];
            m[a + i] = p * c + q * s;
            m[b + i] = q * c - p * s;
        }
        return this;
    }

    /** Radians. Positive x tips +z down, positive y turns +z towards +x, positive z tips +x up. */
    Place x(double rad) {
        return turn(4, 8, rad);
    }

    Place y(double rad) {
        return turn(8, 0, rad);
    }

    Place z(double rad) {
        return turn(0, 4, rad);
    }

    float px(float x, float y, float z) {
        return m[0] * x + m[4] * y + m[8] * z + m[12];
    }

    float py(float x, float y, float z) {
        return m[1] * x + m[5] * y + m[9] * z + m[13];
    }

    float pz(float x, float y, float z) {
        return m[2] * x + m[6] * y + m[10] * z + m[14];
    }

    float nx(float x, float y, float z) {
        return m[0] * x + m[4] * y + m[8] * z;
    }

    float ny(float x, float y, float z) {
        return m[1] * x + m[5] * y + m[9] * z;
    }

    float nz(float x, float y, float z) {
        return m[2] * x + m[6] * y + m[10] * z;
    }
}
