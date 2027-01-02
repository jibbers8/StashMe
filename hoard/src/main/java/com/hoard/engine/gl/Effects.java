package com.hoard.engine.gl;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Vox;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.IntBuffer;

/** Motes, ribbons, marks and chips: everything that lives for a moment. All of one sort goes to the card in one buffer and one draw. */
final class Effects {
    static final String[] ATTRIBUTES = {"aAt", "aPicture", "aColour", "aLight", "aGlow", "aFacing"};
    /** place 3f, picture 2f, colour 4ub, own glow in quarters, sun, sky, spare 4ub, lamps' red green blue spare 4ub, facing 3b and whether it has one. */
    private static final int INTS = 9, STRIDE = INTS * 4;

    private final Land land;
    private final Shine shine;
    final Pictures pictures = new Pictures();
    private int[] quads = new int[INTS * 4 * 1024];
    private long[] order = new long[1024];
    private int many;
    private IntBuffer send = BufferUtils.createIntBuffer(INTS * 4 * 1024);
    private final int buffer = GL15.glGenBuffers();
    private int room;
    private final float[] lit = new float[5];
    private double ex, ey, ez;

    Effects(Land land, Shine shine) {
        this.land = land;
        this.shine = shine;
    }

    void close() {
        GL15.glDeleteBuffers(buffer);
        pictures.close();
    }

    private void start(Stage s) {
        many = 0;
        ex = s.x;
        ey = s.y;
        ez = s.z;
    }

    /** Room for one more quad; where it begins. */
    private int quad(float far) {
        if (many == order.length) {
            order = java.util.Arrays.copyOf(order, many * 2);
            quads = java.util.Arrays.copyOf(quads, quads.length * 2);
        }
        // Furthest first.
        order[many] = (long) (Integer.MAX_VALUE - Float.floatToRawIntBits(Math.max(0, far))) << 32 | many;
        return many++ * INTS * 4;
    }

    private static int bytes(float a, float b, float c, float d) {
        return b(a) | b(b) << 8 | b(c) << 16 | b(d) << 24;
    }

    private static int b(float f) {
        return f <= 0 ? 0 : f >= 1 ? 255 : (int) (f * 255 + .5f);
    }

    private void corner(int at, double x, double y, double z, float u, float v, int colour, int light, int glow, int facing) {
        quads[at] = Float.floatToRawIntBits((float) x);
        quads[at + 1] = Float.floatToRawIntBits((float) y);
        quads[at + 2] = Float.floatToRawIntBits((float) z);
        quads[at + 3] = Float.floatToRawIntBits(u);
        quads[at + 4] = Float.floatToRawIntBits(v);
        quads[at + 5] = colour;
        quads[at + 6] = light;
        quads[at + 7] = glow;
        quads[at + 8] = facing;
    }

    /** Sends what has been gathered and draws it. The shader is already in use. */
    private void draw(boolean sorted) {
        if (many == 0) return;
        int ints = many * INTS * 4;
        if (send.capacity() < ints) send = BufferUtils.createIntBuffer(ints * 3 / 2);
        send.clear();
        if (sorted) {
            java.util.Arrays.sort(order, 0, many);
            for (int i = 0; i < many; i++) send.put(quads, (int) order[i] * INTS * 4, INTS * 4);
        } else send.put(quads, 0, ints);
        send.flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        room = Math.max(room, ints * 4);
        // A fresh store each time, so that the card never has to wait for the last one.
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, room, GL15.GL_STREAM_DRAW);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, send);
        for (int i = 0; i < 6; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, STRIDE, 12);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_UNSIGNED_BYTE, true, STRIDE, 20);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_UNSIGNED_BYTE, true, STRIDE, 24);
        GL20.glVertexAttribPointer(4, 4, GL11.GL_UNSIGNED_BYTE, true, STRIDE, 28);
        GL20.glVertexAttribPointer(5, 4, GL11.GL_BYTE, true, STRIDE, 32);
        pictures.bind();
        GL11.glDrawArrays(GL11.GL_QUADS, 0, many * 4);
        for (int i = 0; i < 6; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private int light(float glow) {
        return bytes(Math.min(glow, 8) / 8, lit[0], lit[1], 0);
    }

    // ---- chips: solid, so they go in with everything else that is

    void chips(Stage s) {
        start(s);
        float[] m = new float[9];
        for (Stage.Chip c : s.chips) {
            float dx = (float) (c.x - ex), dy = (float) (c.y - ey), dz = (float) (c.z - ez), h = c.size / 2;
            shine.near(c.x, c.y + h * .5, c.z, lit);
            int light = light(c.glow), glow = bytes(lit[2], lit[3], lit[4], 0);
            double a = Math.toRadians(c.yaw), b = Math.toRadians(c.pitch), g = Math.toRadians(c.roll);
            float sa = (float) Math.sin(a), ca = (float) Math.cos(a), sb = (float) Math.sin(b), cb = (float) Math.cos(b), sg = (float) Math.sin(g), cg = (float) Math.cos(g);
            m[0] = ca * cg + sa * sb * sg;
            m[1] = cb * sg;
            m[2] = -sa * cg + ca * sb * sg;
            m[3] = -ca * sg + sa * sb * cg;
            m[4] = cb * cg;
            m[5] = sa * sg + ca * sb * cg;
            m[6] = sa * cb;
            m[7] = -sb;
            m[8] = ca * cb;
            float[] p = pictures.get(null);
            float u = (p[0] + p[2]) / 2, v = (p[1] + p[3]) / 2;
            int colour = bytes(c.red, c.green, c.blue, 1);
            for (int f = 0; f < 6; f++) {
                int n = f / 2 * 3, i = (f / 2 + 1) % 3 * 3, j = (f / 2 + 2) % 3 * 3;
                float sign = (f & 1) == 0 ? 1 : -1, nx = m[n] * sign, ny = m[n + 1] * sign, nz = m[n + 2] * sign;
                // The sides that face away are never sent.
                if (nx * (dx + nx * h) + ny * (dy + ny * h) + nz * (dz + nz * h) >= 0) continue;
                int facing = (int) (nx * 127) & 255 | ((int) (ny * 127) & 255) << 8 | ((int) (nz * 127) & 255) << 16 | 127 << 24, at = quad(0);
                for (int k = 0; k < 4; k++) {
                    float p1 = (k == 0 || k == 3 ? -h : h) * sign, p2 = k < 2 ? -h : h;
                    corner(at + k * INTS, dx + nx * h + m[i] * p1 + m[j] * p2, dy + ny * h + m[i + 1] * p1 + m[j + 1] * p2, dz + nz * h + m[i + 2] * p1 + m[j + 2] * p2, u, v, colour, light, glow, facing);
                }
            }
        }
        draw(false);
    }

    // ---- motes and ribbons, furthest first

    void airy(Stage s) {
        start(s);
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch);
        // Our own right and up, so that a mote is square to the picture.
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw), ux = -Math.sin(yaw) * Math.sin(pitch), uy = Math.cos(pitch), uz = Math.cos(yaw) * Math.sin(pitch);
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        for (Stage.Mote m : s.motes) {
            double dx = m.x - ex, dy = m.y - ey, dz = m.z - ez, far = dx * fx + dy * fy + dz * fz;
            if (far < -m.size || m.alpha <= 0 || m.size <= 0) continue;
            float[] p = pictures.get(m.picture);
            shine.near(m.x, m.y, m.z, lit);
            int colour = bytes(m.red, m.green, m.blue, m.alpha), light = light(m.glow), glow = bytes(lit[2], lit[3], lit[4], 0), at = quad((float) far);
            double t = Math.toRadians(m.turn), c = Math.cos(t) * m.size / 2, n = Math.sin(t) * m.size / 2;
            for (int k = 0; k < 4; k++) {
                boolean left = k < 2, high = k == 0 || k == 3;
                double a = (left ? -c : c) - (high ? n : -n), b = (left ? -n : n) + (high ? c : -c);
                corner(at + k * INTS, dx + rx * a + ux * b, dy + uy * b, dz + rz * a + uz * b, left ? p[0] : p[2], high ? p[1] : p[3], colour, light, glow, m.held ? 127 << 8 | 127 << 24 : 0);
            }
        }
        for (Stage.Ribbon r : s.ribbons) ribbon(r, fx, fy, fz);
        draw(true);
    }

    private void ribbon(Stage.Ribbon r, double fx, double fy, double fz) {
        int n = r.at.length / 3;
        if (n < 2) return;
        float[] p = pictures.get(r.picture);
        // For plain ones, the middle of the white patch, so that its own edge never shows.
        float u0 = p[0], u1 = p[2], v0 = p[1], v1 = p[3];
        if (r.picture == null) {
            u0 = u1 = (p[0] + p[2]) / 2;
            v0 = v1 = (p[1] + p[3]) / 2;
        }
        double[] was = null;
        int wasColour = 0;
        for (int i = 0; i < n; i++) {
            double x = r.at[i * 3] - ex, y = r.at[i * 3 + 1] - ey, z = r.at[i * 3 + 2] - ez, ax, ay, az;
            if (r.across != null) {
                ax = r.across[i * 3];
                ay = r.across[i * 3 + 1];
                az = r.across[i * 3 + 2];
            } else {
                int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
                double tx = r.at[b * 3] - r.at[a * 3], ty = r.at[b * 3 + 1] - r.at[a * 3 + 1], tz = r.at[b * 3 + 2] - r.at[a * 3 + 2];
                ax = ty * z - tz * y;
                ay = tz * x - tx * z;
                az = tx * y - ty * x;
            }
            double l = Math.sqrt(ax * ax + ay * ay + az * az);
            l = l < 1e-9 ? 0 : r.width[i] / 2 / l;
            double[] now = {x + ax * l, y + ay * l, z + az * l, x - ax * l, y - ay * l, z - az * l};
            int colour = bytes(r.red, r.green, r.blue, r.alpha[i]);
            if (was != null) {
                double mx = (was[0] + was[3] + now[0] + now[3]) / 4, my = (was[1] + was[4] + now[1] + now[4]) / 4, mz = (was[2] + was[5] + now[2] + now[5]) / 4;
                shine.near(mx + ex, my + ey, mz + ez, lit);
                int light = light(r.glow), glow = bytes(lit[2], lit[3], lit[4], 0), at = quad((float) (mx * fx + my * fy + mz * fz));
                float a = u0 + (u1 - u0) * (i - 1) / (n - 1), b = u0 + (u1 - u0) * i / (n - 1);
                corner(at, was[0], was[1], was[2], a, v0, wasColour, light, glow, 0);
                corner(at + INTS, was[3], was[4], was[5], a, v1, wasColour, light, glow, 0);
                corner(at + INTS * 2, now[3], now[4], now[5], b, v1, colour, light, glow, 0);
                corner(at + INTS * 3, now[0], now[1], now[2], b, v0, colour, light, glow, 0);
            }
            was = now;
            wasColour = colour;
        }
    }

    // ---- marks: cut to the shape of the tops of the blocks they lie on

    private final double[] poly = new double[32], cut = new double[32];

    void marks(Stage s) {
        start(s);
        int nth = 0;
        for (int pass = 0; pass < 2; pass++) for (Stage.Mark m : pass == 0 ? s.marks : s.warnings) {
            nth++;
            double dx = m.x - ex, dz = m.z - ez;
            if (m.alpha <= 0 || m.size <= 0 || dx * dx + dz * dz > 96 * 96) continue;
            double t = Math.toRadians(m.turn), c = Math.cos(t) / m.size, n = Math.sin(t) / m.size, half = m.size * (Math.abs(Math.cos(t)) + Math.abs(Math.sin(t))) / 2;
            int down = m.size > 3 ? 2 : 1, y0 = (int) Math.floor(m.y - .1);
            int colour = bytes(m.red, m.green, m.blue, m.alpha);
            float[] p = pictures.get(m.picture);
            for (int z = (int) Math.floor(m.z - half); z <= Math.floor(m.z + half); z++)
                for (int x = (int) Math.floor(m.x - half); x <= Math.floor(m.x + half); x++)
                    // The first thing from above that has nothing on it.
                    for (int y = y0 + down; y >= y0 - down; y--) {
                        int cell = land.cell(x, y, z);
                        // On the water, where it was meant to lie on it: what is under it nobody sees.
                        if (cell >> 8 == 0 && Vox.of(cell) == Vox.WATER && m.y > y + .8) {
                            shine.near(x + .5, y + 1.2, z + .5, lit);
                            top(x, y + 1 - Waters.SINK + .01, z, x + 1, z + 1, m, c, n, p, colour, light(m.glow), bytes(lit[2], lit[3], lit[4], 0), nth);
                            break;
                        }
                        if (Vox.of(cell).look != Vox.Look.SOLID) continue;
                        int over = land.cell(x, y + 1, z);
                        if (over != 0 && over >> 8 == 0 && Vox.of(over).look == Vox.Look.SOLID) continue;
                        int[] b = Form.of(cell).boxes;
                        shine.near(x + .5, y + 1.2, z + .5, lit);
                        int light = light(m.glow), glow = bytes(lit[2], lit[3], lit[4], 0);
                        for (int i = 0; i < b.length; i += 6) top(x + b[i] / 8., y + b[i + 4] / 8., z + b[i + 2] / 8., x + b[i + 3] / 8., z + b[i + 5] / 8., m, c, n, p, colour, light, glow, nth);
                        break;
                    }
        }
        draw(false);
    }

    private void top(double x0, double y, double z0, double x1, double z1, Stage.Mark m, double c, double n, float[] p, int colour, int light, int glow, int nth) {
        double[] a = poly, b = cut;
        int k = 0;
        for (int i = 0; i < 4; i++) {
            double x = (i < 2 ? x0 : x1) - m.x, z = (i == 0 || i == 3 ? z0 : z1) - m.z;
            a[k++] = x * c + z * n + .5;
            a[k++] = z * c - x * n + .5;
        }
        int count = 4;
        for (int side = 0; side < 4 && count > 2; side++) {
            int axis = side >> 1, out = 0;
            double sign = (side & 1) == 0 ? 1 : -1, limit = (side & 1) == 0 ? 0 : -1;
            for (int i = 0; i < count; i++) {
                int j = (i + 1) % count;
                double d = a[i * 2 + axis] * sign - limit, e = a[j * 2 + axis] * sign - limit;
                if (d >= 0) {
                    b[out * 2] = a[i * 2];
                    b[out++ * 2 + 1] = a[i * 2 + 1];
                }
                if (d >= 0 != e >= 0) {
                    double f = d / (d - e);
                    b[out * 2] = a[i * 2] + (a[j * 2] - a[i * 2]) * f;
                    b[out++ * 2 + 1] = a[i * 2 + 1] + (a[j * 2 + 1] - a[i * 2 + 1]) * f;
                }
            }
            double[] spare = a;
            a = b;
            b = spare;
            count = out;
        }
        double h = y - ey + .004 + nth % 16 * .0005, s2 = m.size * m.size;
        for (int i = 1; i + 1 < count; i += 2) {
            int at = quad(0), last = Math.min(i + 2, count - 1);
            for (int q = 0; q < 4; q++) {
                int v = q == 0 ? 0 : q == 1 ? i : q == 2 ? i + 1 : last;
                double u = a[v * 2], w = a[v * 2 + 1], du = u - .5, dw = w - .5;
                corner(at + q * INTS, m.x - ex + (du * c - dw * n) * s2, h, m.z - ez + (du * n + dw * c) * s2, (float) (p[0] + (p[2] - p[0]) * u), (float) (p[1] + (p[3] - p[1]) * w), colour, light, glow, 127 << 8 | 127 << 24);
            }
        }
    }
}
