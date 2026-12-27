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
 * Boxes, limbs, leaves and paving, put together once and kept as display lists: one for what the light falls on and one for
 * what gives it. Transforms apply while building, so a finished mesh costs a call or two however many pieces it has.
 */
final class Mesh {
    /** What light does at a point, worked out once while building. rgb comes in as 1, 1, 1. */
    interface Light {
        void at(float x, float y, float z, float nx, float ny, float nz, float[] rgb);
    }

    private static final int STRIDE = 9;

    private static final class Part {
        float[] data = new float[STRIDE * 128];
        int size, list = -1;

        void draw() {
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

    private final Part lit = new Part(), bright = new Part();
    private Part to = lit;
    /** Rows of a 3x4 matrix. */
    private float[] m = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private final Deque<float[]> stack = new ArrayDeque<float[]>();
    /** Texels to one unit, and how far those are stretched by the transform. */
    private final float texels;
    private float density;
    /** Whether up is +y, as in a room, or -y, as on a model. */
    private final boolean yUp;
    private Light light;
    private int tint = 0xFFFFFF, turn;
    private final float[] rgb = new float[3];

    Mesh(float texels, boolean yUp) {
        this.texels = density = texels;
        this.yUp = yUp;
    }

    /** One to be worn. */
    static Mesh model() {
        return new Mesh(2, false);
    }

    /** One to stand in. */
    static Mesh room() {
        return new Mesh(16, true);
    }

    boolean isEmpty() {
        return lit.size + bright.size == 0;
    }

    Mesh light(Light l) {
        light = l;
        return this;
    }

    Mesh dye(int rgb) {
        tint = rgb;
        return this;
    }

    /** What follows gives its own light, or stops doing so. */
    Mesh glow(boolean on) {
        to = on ? bright : lit;
        return this;
    }

    // ---- transforms

    Mesh push() {
        stack.push(m.clone());
        return this;
    }

    Mesh pop() {
        m = stack.pop();
        return measured();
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
        return measured();
    }

    /** Pixels stay the size of a pixel, however small the thing they are on is made. */
    private Mesh measured() {
        double v = m[0] * (m[5] * m[10] - m[6] * m[9]) - m[4] * (m[1] * m[10] - m[2] * m[9]) + m[8] * (m[1] * m[6] - m[2] * m[5]);
        density = texels * (float) Math.cbrt(Math.abs(v));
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

    /** Points up along a direction: what is built upward from here grows that way, with its front as near to level as it goes. */
    Mesh grow(float dx, float dy, float dz) {
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9f, k = (yUp ? 1 : -1) / l;
        float[] y = {dx * k, dy * k, dz * k}, x = Math.abs(dy / l) > .985f ? new float[]{1, 0, 0} : new float[]{y[1] > 0 ? dz : -dz, 0, y[1] > 0 ? -dx : dx};
        if (Math.abs(dy / l) <= .985f && Math.abs(y[1]) < 1e-4f) x = new float[]{dz, 0, -dx};
        // Square to y, then to length.
        float d = x[0] * y[0] + x[1] * y[1] + x[2] * y[2], n = 0;
        for (int i = 0; i < 3; i++) x[i] -= y[i] * d;
        for (int i = 0; i < 3; i++) n += x[i] * x[i];
        for (int i = 0; i < 3; i++) x[i] /= Math.sqrt(n);
        float[] z = {x[1] * y[2] - x[2] * y[1], x[2] * y[0] - x[0] * y[2], x[0] * y[1] - x[1] * y[0]}, o = m.clone();
        for (int r = 0; r < 3; r++) {
            m[r * 4] = o[r * 4] * x[0] + o[r * 4 + 1] * x[1] + o[r * 4 + 2] * x[2];
            m[r * 4 + 1] = o[r * 4] * y[0] + o[r * 4 + 1] * y[1] + o[r * 4 + 2] * y[2];
            m[r * 4 + 2] = o[r * 4] * z[0] + o[r * 4 + 1] * z[1] + o[r * 4 + 2] * z[2];
        }
        return this;
    }

    // ---- faces

    private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        Part p = to;
        if (p.size + STRIDE > p.data.length) p.data = Arrays.copyOf(p.data, p.data.length * 2);
        float px = m[0] * x + m[1] * y + m[2] * z + m[3], py = m[4] * x + m[5] * y + m[6] * z + m[7], pz = m[8] * x + m[9] * y + m[10] * z + m[11];
        float qx = m[0] * nx + m[1] * ny + m[2] * nz, qy = m[4] * nx + m[5] * ny + m[6] * nz, qz = m[8] * nx + m[9] * ny + m[10] * nz;
        float len = (float) Math.max(1e-5, Math.sqrt(qx * qx + qy * qy + qz * qz));
        rgb[0] = rgb[1] = rgb[2] = 1;
        if (light != null && p == lit) light.at(px, py, pz, qx / len, qy / len, qz / len, rgb);
        float[] d = p.data;
        int i = p.size;
        d[i] = px;
        d[i + 1] = py;
        d[i + 2] = pz;
        d[i + 3] = u / Tile.SHEET_SIZE;
        d[i + 4] = v / Tile.SHEET_SIZE;
        d[i + 5] = Float.intBitsToFloat(channel(tint >> 16, rgb[0]) << 16 | channel(tint >> 8, rgb[1]) << 8 | channel(tint, rgb[2]));
        d[i + 6] = qx / len;
        d[i + 7] = qy / len;
        d[i + 8] = qz / len;
        p.size += STRIDE;
    }

    private static int channel(int c, float k) {
        return Math.max(0, Math.min(255, (int) ((c & 255) * k)));
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** One face. c holds top left, top right, bottom right, bottom left; s to t and p to q say which part of it to cover. */
    private void patch(float[] c, float s, float t, float p, float q, float u0, float u1, float v0, float v1, float[] n) {
        for (int i = 0; i < 4; i++) {
            boolean right = i == 1 || i == 2, low = i > 1;
            float a = right ? t : s, b = low ? q : p;
            vertex(mix(mix(c[0], c[3], a), mix(c[9], c[6], a), b), mix(mix(c[1], c[4], a), mix(c[10], c[7], a), b), mix(mix(c[2], c[5], a), mix(c[11], c[8], a), b),
                    right ? u1 : u0, low ? v1 : v0, n[0], n[1], n[2]);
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

    /** A face w by h units: hemmed stuff is cut from the four corners of its tile, anything else from wherever comes next. */
    private void cover(Tile t, float[] c, float w, float h, float[] n) {
        float u = t.u(), v = t.v(), e = .02f, pw = w * density, ph = h * density;
        turn++;
        if (t.hemmed()) {
            float a = Math.min(t.size, pw) / 2, b = Math.min(t.size, ph) / 2;
            for (int i = 0; i < 4; i++) {
                boolean r = (i & 1) != 0, l = i > 1;
                patch(c, r ? .5f : 0, r ? 1 : .5f, l ? .5f : 0, l ? 1 : .5f, r ? u + t.size - a : u + e, r ? u + t.size - e : u + a, l ? v + t.size - b : v + e, l ? v + t.size - e : v + b, n);
            }
            return;
        }
        int na = Math.max(1, (int) Math.ceil(pw / t.size - .01f)), nb = Math.max(1, (int) Math.ceil(ph / t.size - .01f));
        for (int i = 0; i < na; i++) for (int j = 0; j < nb; j++) {
            float s0 = (float) i * t.size / pw, s1 = Math.min(1, (float) (i + 1) * t.size / pw), p0 = (float) j * t.size / ph, p1 = Math.min(1, (float) (j + 1) * t.size / ph);
            float cw = Math.min(t.size, (s1 - s0) * pw), ch = Math.min(t.size, (p1 - p0) * ph);
            float ou = na > 1 ? 0 : (float) Math.floor((turn * 7 % 13) / 13f * (t.size - cw + .99f)), ov = nb > 1 ? 0 : (float) Math.floor((turn * 11 % 17) / 17f * (t.size - ch + .99f));
            patch(c, s0, s1, p0, p1, u + ou + e, u + ou + cw - e, v + ov + e, v + ov + ch - e, n);
        }
    }

    // ---- pieces

    Mesh box(Tile t, float x, float y, float z, float w, float h, float d) {
        return taper(t, x, y, z, w, h, d, 1, 1);
    }

    /** Between two points, for things measured from their middle. */
    Mesh mid(Tile t, float w, float h, float d) {
        return taper(t, -w / 2, -h / 2, -d / 2, w, h, d, 1, 1);
    }

    /** A box whose top is tw times as wide and td times as deep as its foot. */
    Mesh taper(Tile t, float x, float y, float z, float w, float h, float d, float tw, float td) {
        float top = yUp ? y + h : y, foot = yUp ? y : y + h, up = yUp ? 1 : -1;
        float cx = x + w / 2, cz = z + d / 2, a = w * tw / 2, b = d * td / 2;
        float l = cx - a, r = cx + a, n = cz - b, f = cz + b, x1 = x + w, z1 = z + d;
        if (w > 0 && h > 0) {
            face(t, w, h, 0, 0, -1, l, top, n, r, top, n, x1, foot, z, x, foot, z);
            face(t, w, h, 0, 0, 1, l, top, f, r, top, f, x1, foot, z1, x, foot, z1);
        }
        if (d > 0 && h > 0) {
            face(t, d, h, -1, 0, 0, l, top, n, l, top, f, x, foot, z1, x, foot, z);
            face(t, d, h, 1, 0, 0, r, top, n, r, top, f, x1, foot, z1, x1, foot, z);
        }
        if (a > 0 && b > 0) face(t, w * tw, d * td, 0, up, 0, l, top, n, r, top, n, r, top, f, l, top, f);
        if (w > 0 && d > 0) face(t, w, d, 0, -up, 0, x, foot, z, x1, foot, z, x1, foot, z1, x, foot, z1);
        return this;
    }

    private void face(Tile t, float w, float h, float ox, float oy, float oz, float... c) {
        cover(t, c, w, h, normal(c, ox, oy, oz));
    }

    /** A painted piece facing the front, taken from (u, v) on its tile, uw by vh texels, stretched over w by h. */
    Mesh decal(Tile t, float x, float y, float z, float w, float h, float u, float v, float uw, float vh) {
        float top = yUp ? y + h : y, foot = yUp ? y : y + h, n = yUp ? 1 : -1, e = .02f;
        patch(new float[]{x, top, z, x + w, top, z, x + w, foot, z, x, foot, z}, 0, 1, 0, 1, t.u() + u + e, t.u() + u + uw - e, t.v() + v + e, t.v() + v + vh - e, new float[]{0, 0, n});
        return this;
    }

    Mesh decal(Tile t, float x, float y, float z, float w, float h) {
        return decal(t, x, y, z, w, h, 0, 0, t.size, t.size);
    }

    /**
     * A flat surface laid with whole tiles. It starts at (x, y, z), runs along a and then along b, and is cut fine enough
     * for the lamps to show on it.
     */
    Mesh pave(Tile t, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz) {
        float la = (float) Math.sqrt(ax * ax + ay * ay + az * az), lb = (float) Math.sqrt(bx * bx + by * by + bz * bz);
        int cut = t.size / 16;
        float cell = 16 / density;
        int na = Math.max(1, (int) Math.ceil(la / cell - .001f)), nb = Math.max(1, (int) Math.ceil(lb / cell - .001f));
        float[] c = {x, y, z, x + ax, y + ay, z + az, x + ax + bx, y + ay + by, z + az + bz, x + bx, y + by, z + bz}, n = {nx, ny, nz};
        for (int i = 0; i < na; i++)
            for (int j = 0; j < nb; j++) {
                float a0 = i * cell, a1 = Math.min(la, a0 + cell), b0 = j * cell, b1 = Math.min(lb, b0 + cell);
                float u0 = t.u() + i % cut * 16 + .02f, v0 = t.v() + j % cut * 16 + .02f;
                patch(c, a0 / la, a1 / la, b0 / lb, b1 / lb, u0, u0 + (a1 - a0) * density - .04f, v0, v0 + (b1 - b0) * density - .04f, n);
            }
        return this;
    }

    /** One quad with its own corners and the whole tile on it, in the order top left, top right, bottom right, bottom left. */
    Mesh quad(Tile t, float ox, float oy, float oz, float... c) {
        patch(c, 0, 1, 0, 1, t.u() + .1f, t.u() + t.size - .1f, t.v() + .1f, t.v() + t.size - .1f, normal(c, ox, oy, oz));
        return this;
    }

    // ---- things that grew

    /** A pillar standing on the origin, with its corners off once it is thick enough to have corners. */
    Mesh stem(Tile t, float thick, float length) {
        float h = thick / 2, y = yUp ? 0 : -length;
        if (thick * density < 5.5f) return box(t, -h, y, -h, thick, length, thick);
        float in = h - Math.max(1, Math.round(thick * density * .18f)) / density;
        // The second a hair shorter, or their ends would fight over the same place.
        float e = .04f / density;
        return box(t, -h, y, -in, thick, length, 2 * in).box(t, -in, y + e, -h, 2 * in, length - 2 * e, thick);
    }

    /** Along a path of x, y, z and thickness, each piece reaching a little into the next so that no bend shows a gap. */
    Mesh limb(Tile t, float[]... p) {
        for (int i = 0; i + 1 < p.length; i++) {
            float dx = p[i + 1][0] - p[i][0], dy = p[i + 1][1] - p[i][1], dz = p[i + 1][2] - p[i][2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), w = (p[i][3] + p[i + 1][3]) / 2;
            push().at(p[i][0], p[i][1], p[i][2]).grow(dx, dy, dz).at(0, (yUp ? -1 : 1) * w * .15f, 0).stem(t, w, l + w * .3f).pop();
        }
        return this;
    }

    /** A curve through a few points, thickness and all, in `steps` pieces. */
    static float[][] curve(int steps, float[]... k) {
        float[][] out = new float[steps + 1][];
        int n = k.length - 1;
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps * n;
            int j = Math.min(n - 1, (int) t);
            t -= j;
            float[] a = k[Math.max(0, j - 1)], b = k[j], c = k[j + 1], d = k[Math.min(n, j + 2)], o = new float[b.length];
            for (int q = 0; q < o.length; q++)
                o[q] = .5f * (2 * b[q] + (c[q] - a[q]) * t + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * t * t + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * t * t * t);
            out[i] = o;
        }
        return out;
    }

    static float[] p(float... v) {
        return v;
    }

    static final int OVAL = 0, LANCE = 1, ROUND = 2;

    private static double wide(int shape, double t) {
        switch (shape) {
            case LANCE: return Math.pow(Math.sin(Math.PI * Math.pow(t, .62)), 1.1);
            case ROUND: return Math.sqrt(Math.max(0, 1 - Math.pow(t * 2 - 1.02, 2)));
            default: return Math.pow(Math.sin(Math.PI * Math.pow(t, .8)), .75);
        }
    }

    /**
     * A leaf growing up from the origin with its face to +z, in steps of whole pixels. droop is how many degrees its tip has
     * bent toward -z by the end, and cup how many its two halves are folded toward +z.
     */
    Mesh leaf(Tile t, float length, float width, int shape, float droop, float cup) {
        int n = Math.max(2, Math.min(9, Math.round(length * density / 5)));
        float step = length / n, up = yUp ? 1 : -1;
        boolean rib = t == Tile.LEAF || t == Tile.BLADE || t == Tile.PETAL || t == Tile.SOLAR;
        push();
        for (int i = 0; i < n; i++) {
            float w = Math.max(1, Math.round(wide(shape, (i + .6) / n) * width * density / 2)) / density, v1 = t.size - i * t.size / (float) n, v0 = v1 - t.size / (float) n;
            for (int s = -1; s <= 1; s += 2) {
                push().turn(0, -s * cup, 0);
                float a = Math.min(t.size / 2f, w * density), mid = t.u() + t.size / 2f, near = rib ? mid : mid - s * t.size / 4f;
                float[] c = {0, up * step * 1.05f, 0, s * w, up * step * 1.05f, 0, s * w, 0, 0, 0, 0, 0};
                patch(c, 0, 1, 0, 1, near + s * .02f, near + s * (a - .02f), t.v() + v0 + .02f, t.v() + v1 - .02f, new float[]{s * -.25f, up * .35f, 1});
                pop();
            }
            at(0, up * step, 0).turn(-up * droop / n, 0, 0);
        }
        return pop();
    }

    /** A flat cut out, one of the four on its tile, standing on the origin and facing +z; two of them, crossed. */
    Mesh tuft(Tile t, int which, float size) {
        for (int i = 0; i < 2; i++) {
            push().turn(0, 45 + i * 90, 0);
            decal(t, -size / 2, yUp ? 0 : -size, 0, size, size, ((which + i) & 1) * 16, ((which + i) >> 1 & 1) * 16, 16, 16);
            pop();
        }
        return this;
    }

    /** As round as boxes get, centred on the origin. */
    Mesh ball(Tile t, float rx, float ry, float rz) {
        int rows = Math.max(2, Math.min(7, Math.round(2 * ry * density / 5)));
        for (int i = 0; i < rows; i++) {
            float y0 = -ry + 2 * ry * i / rows, y1 = -ry + 2 * ry * (i + 1) / rows, y = (y0 + y1) / 2 / ry;
            float k = (float) Math.sqrt(Math.max(.05, 1 - y * y)), w = Math.round(rx * k * density) / density, d = Math.round(rz * k * density) / density, in = Math.min(w, d) * .3f;
            if (Math.min(w, d) * density < 2.5f) in = 0;
            box(t, -w, y0, -d + in, 2 * w, y1 - y0, 2 * (d - in));
            if (in > 0) box(t, -w + in, y0 + .04f / density, -d, 2 * (w - in), y1 - y0 - .08f / density, 2 * d);
        }
        return this;
    }

    // ---- into the card

    void draw() {
        if (lit.size > 0) lit.draw();
        if (bright.size == 0) return;
        Stage.shining(true);
        bright.draw();
        Stage.shining(false);
    }
}
