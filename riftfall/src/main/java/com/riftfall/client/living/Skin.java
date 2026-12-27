package com.riftfall.client.living;

import com.riftfall.core.Flesh;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/**
 * Wraps the blocks of one chunk in a single smooth surface. The blocks are cut into halves, the faces between full and empty
 * halves become a net, and the net is pulled smooth without being let far from where people really stand. All of it depends
 * only on nearby blocks, so the nets of neighbouring chunks meet exactly. Runs away from the main thread.
 */
final class Skin {
    /** Blocks of the nine chunks round this one, by kind: 0 nothing, 1 to 16 whole, 17 to 32 half, 33 something else solid. */
    static final int LOW = 48, HIGH = 48, WIDE = 48, OTHER = 33;

    /** What the main thread copies out of the world before a skin is made. */
    static final class Look {
        final byte[] kind = new byte[WIDE * WIDE * HIGH], light = new byte[WIDE * WIDE * HIGH];
        int cx, cz;
        float[] sun;
        /** Things overhead that throw a soft shadow: x, y, z in this space, radius and how much they stop. */
        float[][] shade = {};

        static int at(int x, int y, int z) {
            return (y * WIDE + z) * WIDE + x;
        }

        int kind(int x, int y, int z) {
            return y < 0 || y >= HIGH || x < 0 || z < 0 || x >= WIDE || z >= WIDE ? 0 : kind[at(x, y, z)];
        }

        /** In half blocks. */
        boolean solid(int x, int y, int z) {
            int k = kind(x >> 1, y >> 1, z >> 1);
            return k != 0 && (k <= 16 || k == OTHER || (y & 1) == 0);
        }

        /** How much sun gets to a point, 0 to 1, given in blocks in this space. */
        float sun(float x, float y, float z, int rays) {
            float sum = 0;
            for (int r = 0; r < rays; r++) {
                float a = r * 2.4f + (x * 12.9f + z * 78.2f) % 6.28f, j = rays == 1 ? 0 : .045f * (float) Math.sqrt((r + .5f) / rays);
                float dx = sun[0] + j * (float) Math.cos(a), dy = sun[1], dz = sun[2] + j * (float) Math.sin(a);
                float reach = 15 / Math.max(Math.abs(dx), Math.abs(dz)), left = 1;
                for (float t = 0; t < reach; t += .5f) {
                    float py = y + dy * t;
                    if (py >= HIGH) break;
                    if (solid((int) Math.floor((x + dx * t) * 2), (int) Math.floor(py * 2), (int) Math.floor((z + dz * t) * 2))) {
                        left = 0;
                        break;
                    }
                }
                if (left > 0) for (float[] s : shade) {
                    float ox = s[0] - x, oy = s[1] - y, oz = s[2] - z, k = ox * dx + oy * dy + oz * dz;
                    if (k <= s[3] * .8f) continue;
                    float d = ox * ox + oy * oy + oz * oz - k * k, q = d / (s[3] * s[3]);
                    if (q < 1) left *= 1 - s[4] * Math.min(1, (1 - q) * 2.2f);
                }
                sum += left;
            }
            return sum / rays;
        }

        /** Block light, sky light, openness and sun at a point. */
        void lit(float x, float y, float z, float nx, float ny, float nz, float[] out) {
            int block = 0, sky = 0, n = 0, open = 0;
            for (int i = 0; i < 8; i++) {
                int a = (int) Math.floor(x + (i & 1) - .5f), b = (int) Math.floor(y + (i >> 1 & 1) - .5f), c = (int) Math.floor(z + (i >> 2) - .5f);
                int k = kind(a, b, c);
                if (k > 0 && k <= 16 || k == OTHER || a < 0 || c < 0 || a >= WIDE || c >= WIDE || b < 0 || b >= HIGH) continue;
                int l = light[at(a, b, c)];
                block += l & 15;
                sky += l >> 4 & 15;
                n++;
            }
            for (int i = 0; i < 27; i++) if (kind((int) Math.floor(x + i % 3 - 1), (int) Math.floor(y + i / 3 % 3 - 1), (int) Math.floor(z + i / 9 - 1)) == 0) open++;
            out[0] = n == 0 ? 0 : block / 15f / n;
            out[1] = n == 0 ? 0 : sky / 15f / n;
            out[2] = Math.min(1, .30f + .70f * open / 20f);
            out[3] = sun(x + nx * .1f, y + ny * .1f + .05f, z + nz * .1f, 2);
        }
    }

    /** Cells beyond this chunk's own that have to be known for the two sides of a seam to agree. */
    private static final int APRON = 8, N = 32 + 2 * APRON, V = N + 1, TALL = HIGH * 2, ROUNDS = 7;
    private static final int[][] WAY = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    /** The corners of a face, wound so that they run anticlockwise when seen from outside. */
    private static final int[][] CORNER = {
            {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0}, {1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1},
            {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1}, {0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0},
            {1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0}, {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1}};

    ByteBuffer data;
    int[] index;
    int indices, faces;

    private final int[] net = new int[V * V * (TALL + 1)];
    private int points;
    private float[] p = new float[3 * 4096], home = p, n;
    private int[] quads = new int[4 * 4096];
    private byte[] kinds = new byte[4096];
    private boolean[] mine = new boolean[4096];
    private boolean[] floor = new boolean[4096];

    Skin(Look l) {
        Arrays.fill(net, -1);
        boolean[] full = new boolean[N * N * TALL];
        int off = 32 - APRON;
        for (int y = 0; y < TALL; y++) for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) full[(y * N + z) * N + x] = l.solid(x + off, y, z + off);
        for (int y = 0; y < TALL; y++)
            for (int z = 0; z < N; z++)
                for (int x = 0; x < N; x++) {
                    if (!full[(y * N + z) * N + x]) continue;
                    int k = l.kind(x + off >> 1, y >> 1, z + off >> 1);
                    if (k == OTHER) continue;
                    for (int w = 0; w < 6; w++) {
                        int a = x + WAY[w][0], b = y + WAY[w][1], c = z + WAY[w][2];
                        // Nothing past the edge is known, and nobody sees the underside of the world.
                        if (a < 0 || b < 0 || c < 0 || a >= N || b >= TALL || c >= N || full[(b * N + c) * N + a]) continue;
                        quad(x, y, z, w, k > 16 ? k - 17 : k - 1, x >= APRON && x < N - APRON && z >= APRON && z < N - APRON);
                    }
                }
        if (faces == 0) return;
        float[] mat = weigh();
        smooth(mat);
        normals();
        lumps(l, mat);
        normals();
        pack(l, mat, full);
    }

    private void quad(int x, int y, int z, int w, int kind, boolean own) {
        if (faces == kinds.length) {
            quads = Arrays.copyOf(quads, quads.length * 2);
            kinds = Arrays.copyOf(kinds, faces * 2);
            mine = Arrays.copyOf(mine, faces * 2);
        }
        for (int i = 0; i < 4; i++) {
            int a = x + CORNER[w][i * 3], b = y + CORNER[w][i * 3 + 1], c = z + CORNER[w][i * 3 + 2], at = (b * V + c) * V + a;
            if (net[at] < 0) {
                if (points * 3 == p.length) {
                    p = Arrays.copyOf(p, p.length * 2);
                    floor = Arrays.copyOf(floor, points * 2);
                }
                p[points * 3] = a * .5f;
                p[points * 3 + 1] = b * .5f;
                p[points * 3 + 2] = c * .5f;
                net[at] = points++;
            }
            quads[faces * 4 + i] = net[at];
            if (w == 3) floor[net[at]] = true;
        }
        kinds[faces] = (byte) kind;
        mine[faces++] = own;
    }

    private static final int M = 10;

    /** What each point is made of: the average of the faces round it, then of its neighbours, so that kinds run into each other. */
    private float[] weigh() {
        float[] m = new float[points * M], sum = new float[points];
        for (int f = 0; f < faces; f++) {
            Flesh k = Flesh.of(kinds[f]);
            for (int i = 0; i < 4; i++) {
                int v = quads[f * 4 + i], o = v * M;
                for (int s = 0; s < 6; s++) m[o + s] += k.skins[s];
                m[o + 6] += k.flex;
                m[o + 7] += k.vein;
                m[o + 8] += k.wet;
                m[o + 9] += k.bulge;
                sum[v]++;
            }
        }
        for (int v = 0; v < points; v++) for (int s = 0; s < M; s++) m[v * M + s] /= sum[v];
        // Floors hold still, and walls loosen gradually above them.
        for (int v = 0; v < points; v++) if (floor[v]) m[v * M + 6] = m[v * M + 9] = 0;
        for (int r = 0; r < 3; r++) {
            float[] t = new float[m.length], c = new float[points];
            for (int f = 0; f < faces; f++)
                for (int i = 0; i < 4; i++) {
                    int a = quads[f * 4 + i], b = quads[f * 4 + (i + 1 & 3)];
                    for (int s = 0; s < M; s++) {
                        t[a * M + s] += m[b * M + s];
                        t[b * M + s] += m[a * M + s];
                    }
                    c[a]++;
                    c[b]++;
                }
            for (int v = 0; v < points; v++) for (int s = 0; s < M; s++) if (!(floor[v] && (s == 6 || s == 9))) m[v * M + s] = m[v * M + s] * .5f + t[v * M + s] / c[v] * .5f;
        }
        return m;
    }

    private void smooth(float[] mat) {
        home = Arrays.copyOf(p, points * 3);
        float[] t = new float[points * 3], c = new float[points];
        for (int r = 0; r < ROUNDS; r++) {
            Arrays.fill(t, 0);
            Arrays.fill(c, 0);
            for (int f = 0; f < faces; f++)
                for (int i = 0; i < 4; i++) {
                    int a = quads[f * 4 + i], b = quads[f * 4 + (i + 1 & 3)];
                    for (int s = 0; s < 3; s++) {
                        t[a * 3 + s] += p[b * 3 + s];
                        t[b * 3 + s] += p[a * 3 + s];
                    }
                    c[a]++;
                    c[b]++;
                }
            for (int v = 0; v < points; v++) {
                // Metal keeps its edges. Ground may round off but never rises to hide a foot.
                float far = .50f - .38f * Math.min(1, mat[v * M + 4]);
                for (int s = 0; s < 3; s++) {
                    int o = v * 3 + s;
                    float to = p[o] + (t[o] / c[v] - p[o]) * .62f, lim = s == 1 && floor[v] ? .13f : far;
                    p[o] = Math.max(home[o] - (s == 1 && floor[v] ? .30f : lim), Math.min(home[o] + lim, to));
                }
            }
        }
    }

    private void normals() {
        n = new float[points * 3];
        for (int f = 0; f < faces; f++) {
            int a = quads[f * 4] * 3, b = quads[f * 4 + 1] * 3, c = quads[f * 4 + 2] * 3, d = quads[f * 4 + 3] * 3;
            float ux = p[c] - p[a], uy = p[c + 1] - p[a + 1], uz = p[c + 2] - p[a + 2], vx = p[d] - p[b], vy = p[d + 1] - p[b + 1], vz = p[d + 2] - p[b + 2];
            float x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx;
            for (int i = 0; i < 4; i++) {
                int o = quads[f * 4 + i] * 3;
                n[o] += x;
                n[o + 1] += y;
                n[o + 2] += z;
            }
        }
        for (int v = 0; v < points; v++) {
            int o = v * 3;
            float l = (float) Math.sqrt(n[o] * n[o] + n[o + 1] * n[o + 1] + n[o + 2] * n[o + 2]) + 1e-6f;
            n[o] /= l;
            n[o + 1] /= l;
            n[o + 2] /= l;
        }
    }

    /** What grew is not flat. */
    private void lumps(Look l, float[] mat) {
        float ox = l.cx * 16 - APRON / 2, oz = l.cz * 16 - APRON / 2;
        for (int v = 0; v < points; v++) {
            float k = mat[v * M + 9];
            if (k < .02f) continue;
            int o = v * 3;
            float x = p[o] + ox, y = p[o + 1], z = p[o + 2] + oz;
            // Long upright folds with knots in them.
            float d = (noise(x * .55f, y * .16f, z * .55f) - .5f) * 1.0f + (noise(x * 1.3f + 40, y * .5f, z * 1.3f) - .5f) * .42f;
            for (int s = 0; s < 3; s++) p[o + s] += n[o + s] * d * k * .75f;
        }
    }

    static float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        float o = 0;
        for (int i = 0; i < 8; i++) {
            int a = i & 1, b = i >> 1 & 1, c = i >> 2, h = (ix + a) * 374761393 + (iy + b) * 668265263 + (iz + c) * 1274126177;
            h = (h ^ h >>> 13) * 1274126177;
            o += ((h ^ h >>> 16) & 0xFFFF) / 65535f * (a == 0 ? 1 - fx : fx) * (b == 0 ? 1 - fy : fy) * (c == 0 ? 1 - fz : fz);
        }
        return o;
    }

    private void pack(Look l, float[] mat, boolean[] full) {
        // Sums over boxes from one corner, so that any box can be counted at a glance.
        int[] sum = new int[V * V * (TALL + 1)];
        for (int y = 1; y <= TALL; y++)
            for (int z = 1; z < V; z++)
                for (int x = 1, row = 0; x < V; x++) {
                    if (full[((y - 1) * N + z - 1) * N + x - 1]) row++;
                    int a = (y * V + z) * V + x;
                    sum[a] = row + sum[a - V] + sum[a - V * V] - sum[a - V * V - V];
                }
        int[] to = new int[points];
        Arrays.fill(to, -1);
        int used = 0, own = 0;
        for (int f = 0; f < faces; f++) if (mine[f]) {
            own++;
            for (int i = 0; i < 4; i++) if (to[quads[f * 4 + i]] < 0) to[quads[f * 4 + i]] = used++;
        }
        faces = own;
        if (own == 0) return;
        int[] from = new int[used];
        for (int v = 0; v < points; v++) if (to[v] >= 0) from[to[v]] = v;
        ByteBuffer b = ByteBuffer.allocateDirect(used * Buffer.SKIN).order(ByteOrder.nativeOrder());
        float half = APRON / 2f, in = 16 - half;
        for (int i = 0; i < used; i++) {
            int v = from[i], o = v * 3, m = v * M;
            float x = p[o], y = p[o + 1], z = p[o + 2], nx = n[o], ny = n[o + 1], nz = n[o + 2];
            b.putFloat(x - half).putFloat(y + LOW).putFloat(z - half);
            b.put(Geo.sign(nx)).put(Geo.sign(ny)).put(Geo.sign(nz)).put(Geo.part(mat[m + 6] * .5f));
            for (int s = 0; s < 6; s++) b.put(Geo.part(mat[m + s]));
            b.put(Geo.part(mat[m + 7] * .66f)).put(Geo.part(mat[m + 8]));
            int block = 0, sky = 0, c = 0;
            for (int k = 0; k < 8; k++) {
                int qx = (int) Math.floor((home[o] * 2 + (k & 1) - .5f)), qy = (int) Math.floor(home[o + 1] * 2 + (k >> 1 & 1) - .5f), qz = (int) Math.floor(home[o + 2] * 2 + (k >> 2) - .5f);
                if (qx < 0 || qy < 0 || qz < 0 || qx >= N || qy >= TALL || qz >= N || full[(qy * N + qz) * N + qx]) continue;
                int g = l.light[Look.at((int) in + (qx >> 1), qy >> 1, (int) in + (qz >> 1))];
                block += g & 15;
                sky += g >> 4 & 15;
                c++;
            }
            float open = open(sum, x * 2 + nx * 2, y * 2 + ny * 2, z * 2 + nz * 2, 2) * .45f + open(sum, x * 2 + nx * 5, y * 2 + ny * 5, z * 2 + nz * 5, 5) * .55f;
            float face = nx * l.sun[0] + ny * l.sun[1] + nz * l.sun[2];
            b.put(Geo.part(c == 0 ? 0 : block / 15f / c)).put(Geo.part(c == 0 ? 0 : sky / 15f / c)).put(Geo.part(open * open * (1.6f - .6f * open)));
            b.put(Geo.part(c == 0 || sky == 0 ? 0 : l.sun(x + in + nx * .45f, y + ny * .45f, z + in + nz * .45f, face > 0 ? 5 : 1)));
        }
        b.flip();
        data = b;
        index = new int[own * 6];
        for (int f = 0, k = 0; k < own * 6; f++) {
            if (!mine[f]) continue;
            int[] q = new int[4];
            for (int i = 0; i < 4; i++) q[i] = quads[f * 4 + i];
            // Cut across the shorter way, or bends come out toothed.
            int s = far(q[0], q[2]) <= far(q[1], q[3]) ? 0 : 1;
            int[] c = {q[s], q[s + 1], q[s + 2], q[s], q[s + 2], q[s + 3 & 3]};
            for (int i = 0; i < 6; i++) index[k++] = to[c[i]];
        }
        indices = own * 6;
    }

    private float far(int a, int b) {
        a *= 3;
        b *= 3;
        float x = p[a] - p[b], y = p[a + 1] - p[b + 1], z = p[a + 2] - p[b + 2];
        return x * x + y * y + z * z;
    }

    private static int clamp(int v, int hi) {
        return v < 0 ? 0 : v > hi ? hi : v;
    }

    /** Share of a box that is empty, doubled, since half of everything is behind the surface anyway. */
    private static float open(int[] sum, float x, float y, float z, int r) {
        int x0 = clamp(Math.round(x) - r, N), x1 = clamp(Math.round(x) + r, N), y0 = clamp(Math.round(y) - r, TALL), y1 = clamp(Math.round(y) + r, TALL), z0 = clamp(Math.round(z) - r, N), z1 = clamp(Math.round(z) + r, N);
        int in = 0;
        for (int i = 0; i < 8; i++) {
            int s = ((i & 1) + (i >> 1 & 1) + (i >> 2) & 1) == 1 ? 1 : -1;
            in += s * sum[(((i >> 1 & 1) == 1 ? y1 : y0) * V + ((i >> 2) == 1 ? z1 : z0)) * V + ((i & 1) == 1 ? x1 : x0)];
        }
        float all = (2f * r) * (2 * r) * (2 * r);
        return Math.max(0, Math.min(1, (1 - in / all) * 1.12f));
    }
}
