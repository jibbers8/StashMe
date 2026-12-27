package com.riftfall.client.stage;

import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

import org.lwjgl.opengl.GL11;

/**
 * Boxes, paving and turned shapes, put together once and kept as a display list. Transforms apply while building, so a
 * finished mesh costs one call however many pieces it has.
 */
final class Mesh {
    /** Darkens or lightens a point, for shadow that never moves. */
    interface Shade {
        float at(float x, float y, float z);
    }

    private static final int STRIDE = 9;
    private float[] data = new float[STRIDE * 256];
    private int size, list = -1;

    /** Rows of a 3x4 matrix. */
    private float[] m = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private final Deque<float[]> stack = new ArrayDeque<float[]>();
    /** Texels to one unit. */
    private final float density;
    /** Whether up is +y, as in a room, or -y, as on a model. */
    private final boolean yUp;
    private Shade shade;
    private int tint = 0xFFFFFF;

    Mesh(float density, boolean yUp) {
        this.density = density;
        this.yUp = yUp;
    }

    boolean isEmpty() {
        return size == 0;
    }

    Mesh shade(Shade s) {
        shade = s;
        return this;
    }

    Mesh dye(int rgb) {
        tint = rgb;
        return this;
    }

    // ---- transforms

    Mesh push() {
        stack.push(m.clone());
        return this;
    }

    Mesh pop() {
        m = stack.pop();
        return this;
    }

    Mesh at(float x, float y, float z) {
        for (int r = 0; r < 3; r++) m[r * 4 + 3] += m[r * 4] * x + m[r * 4 + 1] * y + m[r * 4 + 2] * z;
        return this;
    }

    Mesh size(float x, float y, float z) {
        for (int r = 0; r < 3; r++) {
            m[r * 4] *= x;
            m[r * 4 + 1] *= y;
            m[r * 4 + 2] *= z;
        }
        return this;
    }

    /** Degrees, applied z then y then x as a model part would. */
    Mesh turn(float x, float y, float z) {
        axis(z, 0, 1);
        axis(y, 2, 0);
        axis(x, 1, 2);
        return this;
    }

    private void axis(float deg, int a, int b) {
        if (deg == 0) return;
        float s = (float) Math.sin(Math.toRadians(deg)), c = (float) Math.cos(Math.toRadians(deg));
        for (int r = 0; r < 3; r++) {
            float p = m[r * 4 + a], q = m[r * 4 + b];
            m[r * 4 + a] = p * c + q * s;
            m[r * 4 + b] = q * c - p * s;
        }
    }

    // ---- pieces

    private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        if (size + STRIDE > data.length) data = Arrays.copyOf(data, data.length * 2);
        float px = m[0] * x + m[1] * y + m[2] * z + m[3], py = m[4] * x + m[5] * y + m[6] * z + m[7], pz = m[8] * x + m[9] * y + m[10] * z + m[11];
        float qx = m[0] * nx + m[1] * ny + m[2] * nz, qy = m[4] * nx + m[5] * ny + m[6] * nz, qz = m[8] * nx + m[9] * ny + m[10] * nz;
        float len = (float) Math.max(1e-5, Math.sqrt(qx * qx + qy * qy + qz * qz));
        float k = shade == null ? 1 : shade.at(px, py, pz);
        data[size++] = px;
        data[size++] = py;
        data[size++] = pz;
        data[size++] = u / Tile.SHEET_SIZE;
        data[size++] = v / Tile.SHEET_SIZE;
        data[size++] = Float.intBitsToFloat(channel(tint >> 16, k) << 16 | channel(tint >> 8, k) << 8 | channel(tint, k));
        data[size++] = qx / len;
        data[size++] = qy / len;
        data[size++] = qz / len;
    }

    private static int channel(int c, float k) {
        return Math.max(0, Math.min(255, (int) ((c & 255) * k)));
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** One face. c holds top left, top right, bottom right, bottom left; s to t and p to q say which part of it to cover. */
    private void patch(float[] c, float s, float t, float p, float q, float u0, float u1, float v0, float v1, float nx, float ny, float nz) {
        for (int i = 0; i < 4; i++) {
            boolean right = i == 1 || i == 2, low = i > 1;
            float a = right ? t : s, b = low ? q : p;
            float x = mix(mix(c[0], c[3], a), mix(c[9], c[6], a), b), y = mix(mix(c[1], c[4], a), mix(c[10], c[7], a), b),
                    z = mix(mix(c[2], c[5], a), mix(c[11], c[8], a), b);
            vertex(x, y, z, right ? u1 : u0, low ? v1 : v0, nx, ny, nz);
        }
    }

    private static float[] normal(float[] c, float ox, float oy, float oz) {
        float ax = c[6] - c[0], ay = c[7] - c[1], az = c[8] - c[2], bx = c[9] - c[3], by = c[10] - c[4], bz = c[11] - c[5];
        float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, l = (float) Math.sqrt(x * x + y * y + z * z);
        if (l < 1e-6) return new float[]{ox, oy, oz};
        // Point it the way the caller says is outward; culling is off, so only the light cares.
        if (x * ox + y * oy + z * oz < 0) l = -l;
        return new float[]{x / l, y / l, z / l};
    }

    /** A face cut from the four corners of its tile, so the edges of the tile meet the edges of the face. */
    private void cast(Tile tile, float[] c, float w, float h, float[] n) {
        float a = Math.min(Tile.SIZE, w * density) / 2, b = Math.min(Tile.SIZE, h * density) / 2;
        float u = tile.u(), v = tile.v(), e = .02f;
        for (int i = 0; i < 4; i++) {
            boolean r = (i & 1) != 0, l = i > 1;
            patch(c, r ? .5f : 0, r ? 1 : .5f, l ? .5f : 0, l ? 1 : .5f,
                    r ? u + Tile.SIZE - a : u + e, r ? u + Tile.SIZE - e : u + a, l ? v + Tile.SIZE - b : v + e, l ? v + Tile.SIZE - e : v + b, n[0], n[1], n[2]);
        }
    }

    Mesh box(Tile t, float x, float y, float z, float w, float h, float d) {
        return taper(t, x, y, z, w, h, d, 1, 1);
    }

    /** A box whose top is tw times as wide and td times as deep as its foot. */
    Mesh taper(Tile t, float x, float y, float z, float w, float h, float d, float tw, float td) {
        float top = yUp ? y + h : y, foot = yUp ? y : y + h, up = yUp ? 1 : -1;
        float cx = x + w / 2, cz = z + d / 2, a = w * tw / 2, b = d * td / 2;
        float l = cx - a, r = cx + a, n = cz - b, f = cz + b, x1 = x + w, z1 = z + d;
        face(t, w, h, 0, 0, -1, l, top, n, r, top, n, x1, foot, z, x, foot, z);
        face(t, w, h, 0, 0, 1, l, top, f, r, top, f, x1, foot, z1, x, foot, z1);
        face(t, d, h, -1, 0, 0, l, top, n, l, top, f, x, foot, z1, x, foot, z);
        face(t, d, h, 1, 0, 0, r, top, n, r, top, f, x1, foot, z1, x1, foot, z);
        if (a > 0 && b > 0) face(t, w * tw, d * td, 0, up, 0, l, top, n, r, top, n, r, top, f, l, top, f);
        face(t, w, d, 0, -up, 0, x, foot, z, x1, foot, z, x1, foot, z1, x, foot, z1);
        return this;
    }

    private void face(Tile t, float w, float h, float ox, float oy, float oz, float... c) {
        cast(t, c, w, h, normal(c, ox, oy, oz));
    }

    /** A painted piece facing the front, uw by vh texels from the top left of its tile, stretched over w by h. */
    Mesh decal(Tile t, float x, float y, float z, float w, float h, float uw, float vh) {
        float top = yUp ? y + h : y, foot = yUp ? y : y + h, n = yUp ? 1 : -1;
        patch(new float[]{x, top, z, x + w, top, z, x + w, foot, z, x, foot, z}, 0, 1, 0, 1, t.u() + .02f, t.u() + uw - .02f, t.v() + .02f, t.v() + vh - .02f, 0, 0, n);
        return this;
    }

    /**
     * A flat surface laid with whole tiles. It starts at (x, y, z), runs along a and then along b, and is cut fine enough
     * for the lamps to show on it.
     */
    Mesh pave(Tile t, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz) {
        float la = (float) Math.sqrt(ax * ax + ay * ay + az * az), lb = (float) Math.sqrt(bx * bx + by * by + bz * bz);
        float period = Tile.SIZE / density, cell = period / 3;
        int na = Math.max(1, (int) Math.ceil(la / cell - .001f)), nb = Math.max(1, (int) Math.ceil(lb / cell - .001f));
        float[] c = {x, y, z, x + ax, y + ay, z + az, x + ax + bx, y + ay + by, z + az + bz, x + bx, y + by, z + bz};
        for (int i = 0; i < na; i++)
            for (int j = 0; j < nb; j++) {
                float a0 = i * cell, a1 = Math.min(la, a0 + cell), b0 = j * cell, b1 = Math.min(lb, b0 + cell);
                float u0 = t.u() + i % 3 * (Tile.SIZE / 3f) + .02f, v0 = t.v() + j % 3 * (Tile.SIZE / 3f) + .02f;
                patch(c, a0 / la, a1 / la, b0 / lb, b1 / lb, u0, u0 + (a1 - a0) * density - .04f, v0, v0 + (b1 - b0) * density - .04f, nx, ny, nz);
            }
        return this;
    }

    /**
     * One cell of something turned on a lathe about the y axis, with the light running smoothly round it. Angles in
     * radians; in is -1 for the inside of the shell.
     */
    Mesh turned(Tile t, float a0, float a1, float r0, float y0, float r1, float y1, float slope, float u0, float v0, float uw, float vh, int in) {
        float[] a = {a0, a1, a1, a0};
        for (int i = 0; i < 4; i++) {
            boolean low = i > 1, right = i == 1 || i == 2;
            float s = (float) Math.sin(a[i]), c = (float) Math.cos(a[i]), r = low ? r1 : r0;
            vertex(s * r, low ? y1 : y0, c * r, t.u() + u0 + (right ? uw : 0) + (right ? -.03f : .03f), t.v() + v0 + (low ? vh : 0) + (low ? -.03f : .03f), s * in, slope * in, c * in);
        }
        return this;
    }

    /** One quad with its own corners and the whole tile on it, in the order top left, top right, bottom right, bottom left. */
    Mesh quad(Tile t, float ox, float oy, float oz, float... c) {
        float[] n = normal(c, ox, oy, oz);
        patch(c, 0, 1, 0, 1, t.u() + .1f, t.u() + Tile.SIZE - .1f, t.v() + .1f, t.v() + Tile.SIZE - .1f, n[0], n[1], n[2]);
        return this;
    }

    // ---- into the card

    void draw() {
        if (size == 0) return;
        if (list < 0) {
            list = GLAllocation.generateDisplayLists(1);
            Tessellator t = Tessellator.getInstance();
            WorldRenderer w = t.getWorldRenderer();
            GL11.glNewList(list, GL11.GL_COMPILE);
            w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            for (int i = 0; i < size; i += STRIDE) {
                int c = Float.floatToRawIntBits(data[i + 5]);
                w.pos(data[i], data[i + 1], data[i + 2]).tex(data[i + 3], data[i + 4]).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255)
                        .normal(data[i + 6], data[i + 7], data[i + 8]).endVertex();
            }
            t.draw();
            GL11.glEndList();
            data = null;
        }
        GL11.glCallList(list);
    }
}
