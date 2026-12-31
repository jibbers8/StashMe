package com.hoard.engine;

/** Matrices, down the columns as GL has them. Every call that makes one writes it into the array it is given. */
public final class M4 {
    private M4() {
    }

    public static float[] identity(float[] m) {
        java.util.Arrays.fill(m, 0);
        m[0] = m[5] = m[10] = m[15] = 1;
        return m;
    }

    public static float[] identity() {
        return identity(new float[16]);
    }

    /** out = a * b. The three may not be the same array. */
    public static float[] times(float[] a, float[] b, float[] out) {
        for (int c = 0; c < 16; c += 4)
            for (int r = 0; r < 4; r++) out[c + r] = a[r] * b[c] + a[4 + r] * b[c + 1] + a[8 + r] * b[c + 2] + a[12 + r] * b[c + 3];
        return out;
    }

    public static float[] move(float[] m, float x, float y, float z) {
        for (int r = 0; r < 4; r++) m[12 + r] += m[r] * x + m[4 + r] * y + m[8 + r] * z;
        return m;
    }

    public static float[] scale(float[] m, float x, float y, float z) {
        for (int r = 0; r < 4; r++) {
            m[r] *= x;
            m[4 + r] *= y;
            m[8 + r] *= z;
        }
        return m;
    }

    /** Turns about one of its own axes: 0 x, 1 y, 2 z. In radians. */
    public static float[] turn(float[] m, int axis, float by) {
        if (by == 0) return m;
        float s = (float) Math.sin(by), c = (float) Math.cos(by);
        int a = axis == 0 ? 4 : axis == 1 ? 8 : 0, b = axis == 0 ? 8 : axis == 1 ? 0 : 4;
        for (int r = 0; r < 4; r++) {
            float p = m[a + r], q = m[b + r];
            m[a + r] = p * c + q * s;
            m[b + r] = q * c - p * s;
        }
        return m;
    }

    public static float[] perspective(float[] m, float fovY, float aspect, float near, float far) {
        float f = (float) (1 / Math.tan(fovY / 2));
        java.util.Arrays.fill(m, 0);
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1;
        m[14] = 2 * far * near / (near - far);
        return m;
    }

    public static float[] ortho(float[] m, float w, float h, float near, float far) {
        java.util.Arrays.fill(m, 0);
        m[0] = 2 / w;
        m[5] = 2 / h;
        m[10] = -2 / (far - near);
        m[14] = -(far + near) / (far - near);
        m[15] = 1;
        return m;
    }

    public static boolean invert(float[] m, float[] out) {
        double[][] a = new double[4][8];
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) a[r][c] = m[c * 4 + r];
            a[r][4 + r] = 1;
        }
        for (int i = 0; i < 4; i++) {
            int p = i;
            for (int r = i + 1; r < 4; r++) if (Math.abs(a[r][i]) > Math.abs(a[p][i])) p = r;
            if (Math.abs(a[p][i]) < 1e-12) return false;
            double[] t = a[p];
            a[p] = a[i];
            a[i] = t;
            double k = 1 / a[i][i];
            for (int c = 0; c < 8; c++) a[i][c] *= k;
            for (int r = 0; r < 4; r++) {
                if (r == i) continue;
                double f = a[r][i];
                if (f != 0) for (int c = 0; c < 8; c++) a[r][c] -= f * a[i][c];
            }
        }
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) out[c * 4 + r] = (float) a[r][4 + c];
        return true;
    }

    /** Where a point ends up, into out[0..2]. */
    public static float[] point(float[] m, float x, float y, float z, float[] out) {
        for (int r = 0; r < 3; r++) out[r] = m[r] * x + m[4 + r] * y + m[8 + r] * z + m[12 + r];
        return out;
    }
}
