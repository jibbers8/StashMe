package com.hoard.engine.gl;

import com.hoard.engine.land.Land;
import com.hoard.engine.land.Surface;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * The top of all the water there is, and what falls from one level to the next. It is made once from the map of the surface, at its
 * true height, so that it is the same water at every distance. Everything else about it happens in the shader.
 */
final class Waters {
    static final String[] ATTRIBUTES = {"aAt", "aFlow"};
    /** How far below the top of its cell water stands. */
    static final float SINK = 1 / 8f;
    private static final int PIECE = 64, OUT = 6000;
    /** place 3f; flow east and south in blocks a second, how it stands (0 level, 1 falling), how far down the bottom is. */
    private static final int STRIDE = 28;

    private static final class Piece {
        int first, many;
        float x, z, low, high;
        boolean sea;
    }

    /** One stretch of water at one height, for whoever wants to know what is reflected in what. */
    private final List<Piece> pieces = new ArrayList<Piece>();
    private final int buffer;
    private float[] f = new float[1 << 16];
    private int n;

    Waters(Surface s) {
        for (int pz = 0; pz < Land.SIZE; pz += PIECE) for (int px = 0; px < Land.SIZE; px += PIECE) piece(s, px, pz);
        // The open sea, on out of sight. Where there is land past the edge it stands above this.
        Piece sea = new Piece();
        sea.first = n / 7;
        sea.sea = true;
        sea.low = sea.high = Land.SEA + 1 - SINK;
        int e = Land.SIZE;
        for (int[] r : new int[][]{{-OUT, -OUT, 0, e + OUT}, {e, -OUT, e + OUT, e + OUT}, {0, -OUT, e, 0}, {0, e, e, e + OUT}}) level(r[0], r[1], r[2], r[3], sea.low, 0, 0, 30);
        sea.many = n / 7 - sea.first;
        pieces.add(sea);
        FloatBuffer b = BufferUtils.createFloatBuffer(n);
        b.put(f, 0, n).flip();
        buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, b, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        f = null;
    }

    void close() {
        GL15.glDeleteBuffers(buffer);
    }

    private void corner(float x, float y, float z, float east, float south, float falls, float deep) {
        if (n + 7 > f.length) f = java.util.Arrays.copyOf(f, f.length * 2);
        f[n++] = x;
        f[n++] = y;
        f[n++] = z;
        f[n++] = east;
        f[n++] = south;
        f[n++] = falls;
        f[n++] = deep;
    }

    private void level(float x0, float z0, float x1, float z1, float y, float east, float south, float deep) {
        corner(x0, y, z0, east, south, 0, deep);
        corner(x0, y, z1, east, south, 0, deep);
        corner(x1, y, z1, east, south, 0, deep);
        corner(x1, y, z0, east, south, 0, deep);
    }

    private static float[] at(Surface s, int x, int z) {
        // The four columns that meet at this corner, if they are the same water.
        float e = 0, o = 0, d = 0, k = 0;
        for (int i = 0; i < 4; i++) {
            int cx = x - (i & 1), cz = z - (i >> 1);
            if (cx < 0 || cz < 0 || cx >= Land.SIZE || cz >= Land.SIZE) continue;
            k++;
            if (s.water(cx, cz) == 0) continue;
            e += s.flowEast(cx, cz) / 16f;
            o += s.flowSouth(cx, cz) / 16f;
            d += s.depth(cx, cz);
        }
        return new float[]{e / k, o / k, d / k};
    }

    private void piece(Surface s, int px, int pz) {
        Piece p = new Piece();
        p.first = n / 7;
        p.x = px;
        p.z = pz;
        p.low = 999;
        boolean[] did = new boolean[PIECE * PIECE];
        for (int z = 0; z < PIECE; z++)
            for (int x = 0; x < PIECE; x++) {
                int w = s.water(px + x, pz + z);
                if (w == 0) continue;
                float y = w + 1 - SINK;
                p.low = Math.min(p.low, y);
                p.high = Math.max(p.high, y);
                falls(s, px + x, pz + z, w);
                if (did[z * PIECE + x]) continue;
                boolean still = still(s, px + x, pz + z, w);
                int wide = 1, long_ = 1;
                if (still) {
                    while (x + wide < PIECE && !did[z * PIECE + x + wide] && still(s, px + x + wide, pz + z, w)) wide++;
                    grow:
                    while (z + long_ < PIECE) {
                        for (int i = 0; i < wide; i++) if (did[(z + long_) * PIECE + x + i] || !still(s, px + x + i, pz + z + long_, w)) break grow;
                        long_++;
                    }
                }
                for (int j = 0; j < long_; j++) for (int i = 0; i < wide; i++) did[(z + j) * PIECE + x + i] = true;
                int x0 = px + x, z0 = pz + z, x1 = x0 + wide, z1 = z0 + long_;
                if (still) level(x0, z0, x1, z1, y, 0, 0, 30);
                else
                    for (int c = 0; c < 4; c++) {
                        int cx = c < 2 ? x0 : x1, cz = c == 0 || c == 3 ? z0 : z1;
                        float[] a = at(s, cx, cz);
                        corner(cx, y, cz, a[0], a[1], 0, a[2]);
                    }
            }
        p.many = n / 7 - p.first;
        if (p.many > 0) pieces.add(p);
    }

    /** Deep, not going anywhere, and nor is anything next to it: all of that can be one big square. */
    private static boolean still(Surface s, int x, int z, int w) {
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) if (s.water(x + i, z + j) != w || s.depth(x + i, z + j) < 12 || s.flowEast(x + i, z + j) != 0 || s.flowSouth(x + i, z + j) != 0) return false;
        return true;
    }

    private void falls(Surface s, int x, int z, int w) {
        for (int k = 0; k < 4; k++) {
            int dx = k == 0 ? -1 : k == 1 ? 1 : 0, dz = k == 2 ? -1 : k == 3 ? 1 : 0, nx = x + dx, nz = z + dz;
            if (nx < 0 || nz < 0 || nx >= Land.SIZE || nz >= Land.SIZE) continue;
            int o = s.water(nx, nz), g = s.ground(nx, nz);
            if (o >= w || o == 0 && g >= w) continue;
            float y1 = w + 1 - SINK, y0 = Math.max(o == 0 ? 0 : o + 1 - SINK, g + 1);
            if (o > 0 && g > o) y0 = g + 1;
            if (y0 >= y1) continue;
            float x0 = k == 1 ? x + 1 : x, x1 = k == 0 ? x : x + 1, z0 = k == 3 ? z + 1 : z, z1 = k == 2 ? z : z + 1, high = y1 - y0;
            // Left and right as seen from the side it falls to.
            float lx = k == 0 ? x0 : k == 1 ? x0 : k == 2 ? x1 : x0, lz = k == 0 ? z0 : k == 1 ? z1 : k == 2 ? z0 : z0, rx = k == 0 ? x0 : k == 1 ? x0 : k == 2 ? x0 : x1, rz = k == 0 ? z1 : k == 1 ? z0 : k == 2 ? z0 : z0;
            corner(lx, y1, lz, dx, dz, 1, high);
            corner(lx, y0, lz, dx, dz, 1, high);
            corner(rx, y0, rz, dx, dz, 1, high);
            corner(rx, y1, rz, dx, dz, 1, high);
        }
    }

    int draws, quads;

    /** The shader is in use. */
    void draw(Shader s, Planes seen, double x, double y, double z) {
        s.set("uOrigin", (float) -x, (float) -y, (float) -z);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        for (int i = 0; i < 2; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, STRIDE, 12);
        for (Piece p : pieces) {
            if (!p.sea && !seen.box((float) (p.x - x), (float) (p.low - 24 - y), (float) (p.z - z), (float) (p.x + PIECE - x), (float) (p.high - y), (float) (p.z + PIECE - z))) continue;
            GL11.glDrawArrays(GL11.GL_QUADS, p.first, p.many);
            draws++;
            quads += p.many / 4;
        }
        for (int i = 0; i < 2; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
