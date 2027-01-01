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
    /**
     * place 3f; for what is level: flow east and south in blocks a second, how much something falls into it near here (up to .4) or, below 0, how near land is (to -1), how far
     * down the bottom is; for what falls: which way it looks, 1 and which of its sheets and a 256th of its height, how far below the lip.
     */
    private static final int STRIDE = 28;

    private static final class Piece {
        int first, many;
        float x, z, low, high;
        boolean sea, falls;
    }

    /** One stretch of water at one height, for whoever wants to know what is reflected in what. */
    private final List<Piece> pieces = new ArrayList<Piece>();
    private final int buffer;
    private float[] f = new float[1 << 16];
    private int n;
    /** How near each column is to the foot of a fall, 1 to 0. */
    private float[] troubled = new float[Land.SIZE * Land.SIZE];
    /** How many blocks it is from each column to dry land. */
    private float[] shore = new float[Land.SIZE * Land.SIZE];
    /** Where falls come down: place, which way they look, how high they are, how wide. */
    final List<float[]> feet = new ArrayList<float[]>();

    Waters(Surface s) {
        for (int i = 0; i < shore.length; i++) shore[i] = s.water(i % Land.SIZE, i / Land.SIZE) == 0 ? 0 : 99;
        for (int pass = 0; pass < 2; pass++)
            for (int k = 0; k < shore.length; k++) {
                int i = pass == 0 ? k : shore.length - 1 - k, d = pass == 0 ? -1 : 1, x = i % Land.SIZE + d, z = i / Land.SIZE + d;
                if (x >= 0 && x < Land.SIZE) shore[i] = Math.min(shore[i], shore[i + d] + 1);
                if (z >= 0 && z < Land.SIZE) shore[i] = Math.min(shore[i], shore[i + d * Land.SIZE] + 1);
            }
        for (int z = 0; z < Land.SIZE; z++) for (int x = 0; x < Land.SIZE; x++) if (s.water(x, z) != 0) falls(s, x, z, s.water(x, z), true);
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
        troubled = null;
        shore = null;
    }

    void close() {
        GL15.glDeleteBuffers(buffer);
        if (floods != 0) GL15.glDeleteBuffers(floods);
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

    private float[] at(Surface s, int x, int z) {
        // The four columns that meet at this corner, if they are the same water.
        float e = 0, o = 0, d = 0, k = 0, t = 0, h = 0;
        for (int i = 0; i < 4; i++) {
            int cx = x - (i & 1), cz = z - (i >> 1);
            if (cx < 0 || cz < 0 || cx >= Land.SIZE || cz >= Land.SIZE) continue;
            k++;
            if (s.water(cx, cz) == 0) h++;
            else if (s.water(cx, cz) == Land.SEA) h += Math.max(0, 1 - shore[cz * Land.SIZE + cx] / 7);
            if (s.water(cx, cz) == 0) continue;
            e += s.flowEast(cx, cz) / 16f;
            o += s.flowSouth(cx, cz) / 16f;
            d += s.depth(cx, cz);
            t += troubled[cz * Land.SIZE + cx];
        }
        return new float[]{e / k, o / k, d / k, t > 0 ? t / k * .4f : -h / k};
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
                p.falls |= falls(s, px + x, pz + z, w, false);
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
                        corner(cx, y, cz, a[0], a[1], a[3], a[2]);
                    }
            }
        p.many = n / 7 - p.first;
        if (p.many > 0) pieces.add(p);
    }

    private float trouble(int x, int z) {
        return (x | z) < 0 || x >= Land.SIZE || z >= Land.SIZE ? 0 : troubled[z * Land.SIZE + x];
    }

    /** Deep, not going anywhere, and nor is anything next to it: all of that can be one big square. */
    private boolean still(Surface s, int x, int z, int w) {
        if (w == Land.SEA && shore[z * Land.SIZE + x] < 8) return false;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) if (s.water(x + i, z + j) != w || trouble(x + i, z + j) > 0 || s.depth(x + i, z + j) < 12 || s.flowEast(x + i, z + j) != 0 || s.flowSouth(x + i, z + j) != 0) return false;
        return true;
    }

    /** How far out from its lip water has come after falling so far, for how hard it was thrown. */
    private static float out(float down, float thrown) {
        return .02f + thrown * (float) Math.sqrt(down);
    }

    /** @param feel only to find out where it comes down @return whether anything falls from here */
    private boolean falls(Surface s, int x, int z, int w, boolean feel) {
        boolean any = false;
        for (int k = 0; k < 4; k++) {
            int dx = k == 0 ? -1 : k == 1 ? 1 : 0, dz = k == 2 ? -1 : k == 3 ? 1 : 0, nx = x + dx, nz = z + dz;
            if (nx < 0 || nz < 0 || nx >= Land.SIZE || nz >= Land.SIZE) continue;
            int o = s.water(nx, nz), g = s.ground(nx, nz);
            if (o >= w || o == 0 && g >= w) continue;
            float y1 = w + 1 - SINK, y0 = Math.max(o == 0 ? 0 : o + 1 - SINK, g + 1);
            if (o > 0 && g > o) y0 = g + 1;
            if (y0 >= y1) continue;
            float high = y1 - y0;
            any = true;
            if (feel) {
                foot(x + .5f + dx * .9f, y0, z + .5f + dz * .9f, dx, dz, high, nx, nz);
                continue;
            }
            float x0 = k == 1 ? x + 1 : x, x1 = k == 0 ? x : x + 1, z0 = k == 3 ? z + 1 : z;
            // Left and right as seen from the side it falls to.
            float lx = k == 2 ? x1 : x0, lz = k == 1 ? z + 1 : z0, rx = k == 3 ? x1 : x0, rz = k == 0 ? z + 1 : z0;
            // Several sheets, one before the other and each thrown a little further out, so that it has a body and not only a face.
            int sheets = high > 5 ? 4 : high > 1.5f ? 3 : high > .6f ? 2 : 1;
            for (int i = 0; i < sheets; i++) {
                float thrown = i == 0 ? 0 : .1f + .11f * (i - 1), kind = 1 + i + Math.min(250, high) / 256;
                for (float from = 0; from < high; ) {
                    float to = i == 0 ? high : from == 0 ? .12f : from < .5f ? .5f : from < 1.5f ? 1.5f : from < 4 ? 4 : high;
                    if (to > high - .1f) to = high;
                    float a = out(from, thrown), b = out(to, thrown);
                    corner(lx + dx * a, y1 - from, lz + dz * a, dx, dz, kind, from);
                    corner(lx + dx * b, y1 - to, lz + dz * b, dx, dz, kind, to);
                    corner(rx + dx * b, y1 - to, rz + dz * b, dx, dz, kind, to);
                    corner(rx + dx * a, y1 - from, rz + dz * a, dx, dz, kind, from);
                    from = to;
                }
            }
        }
        return any;
    }

    private void foot(float x, float y, float z, int dx, int dz, float high, int nx, int nz) {
        float far = 1.4f + 1.7f * (float) Math.sqrt(high);
        int r = (int) Math.ceil(far);
        for (int j = -r; j <= r; j++)
            for (int i = -r; i <= r; i++) {
                int cx = nx + i, cz = nz + j;
                if (cx < 0 || cz < 0 || cx >= Land.SIZE || cz >= Land.SIZE) continue;
                float t = 1 - (float) Math.sqrt(i * i + j * j) / far;
                if (t > troubled[cz * Land.SIZE + cx]) troubled[cz * Land.SIZE + cx] = t * Math.min(1, .35f + high * .3f);
            }
        if (high < 1.5f) return;
        // One for every few blocks of it is enough.
        for (float[] f : feet)
            if (Math.abs(f[0] - x) + Math.abs(f[2] - z) < 2.6f && Math.abs(f[1] - y) < 2) {
                f[6]++;
                f[5] = Math.max(f[5], high);
                return;
            }
        feet.add(new float[]{x, y, z, dx, dz, high, 1});
    }

    int draws, quads;
    private int floods;
    private FloatBuffer streamed = BufferUtils.createFloatBuffer(1 << 16);

    /** What stands where the map has none: made anew for every picture. */
    void flood(Shader s, Stage.Flood o, double x, double y, double z) {
        if (floods == 0) floods = GL15.glGenBuffers();
        int w = o.n + 1, many = 0;
        if (streamed.capacity() < o.n * o.n * 28) streamed = BufferUtils.createFloatBuffer(o.n * o.n * 28);
        streamed.clear();
        for (int j = 0; j < o.n; j++) for (int i = 0; i < o.n; i++) {
            for (int c = 0; c < 4; c++) {
                int ci = i + (c > 1 ? 1 : 0), cj = j + (c == 1 || c == 2 ? 1 : 0), k = cj * w + ci;
                streamed.put(ci * o.mesh).put((float) (o.high[k] - y)).put(cj * o.mesh).put(0).put(0).put(o.white[k] * .4f).put(5);
            }
            many += 4;
        }
        streamed.flip();
        s.set("uOrigin", (float) (o.x - x), 0, (float) (o.z - z)).set("uSwell", 1f);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, floods);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, streamed, GL15.GL_STREAM_DRAW);
        for (int i = 0; i < 2; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, STRIDE, 12);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, many);
        draws++;
        quads += many / 4;
        for (int i = 0; i < 2; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        s.set("uSwell", 0f);
    }

    /** The shader is in use. @param falling only where some of it falls */
    void draw(Shader s, Planes seen, double x, double y, double z, boolean falling) {
        s.set("uOrigin", (float) -x, (float) -y, (float) -z);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        for (int i = 0; i < 2; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, STRIDE, 0);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, STRIDE, 12);
        for (Piece p : pieces) {
            if (falling && !p.falls) continue;
            if (!p.sea && !seen.box((float) (p.x - x), (float) (p.low - 24 - y), (float) (p.z - z), (float) (p.x + PIECE - x), (float) (p.high - y), (float) (p.z + PIECE - z))) continue;
            GL11.glDrawArrays(GL11.GL_QUADS, p.first, p.many);
            draws++;
            quads += p.many / 4;
        }
        for (int i = 0; i < 2; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }
}
