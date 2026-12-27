package com.riftfall.client.living;

import com.riftfall.core.Flesh;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/**
 * The faces of one chunk's worth of living blocks, lit the way the game lights its own: smoothly, and darker in corners. They are
 * made here instead so that each corner knows which way to go when the wall breathes. Every block that shares a corner agrees on
 * it, so nothing ever comes apart. Runs away from the main thread.
 */
final class Skin {
    /** Blocks of the nine chunks round this one, by kind: 0 nothing, 1 to 16 whole, 17 to 32 half, 33 something else solid. */
    static final int LOW = 48, HIGH = 48, WIDE = 48, OTHER = 33;

    /** What the main thread copies out of the world before a skin is made. */
    static final class Look {
        final byte[] kind = new byte[WIDE * WIDE * HIGH], light = new byte[WIDE * WIDE * HIGH];
        int cx, cz;

        static int at(int x, int y, int z) {
            return (y * WIDE + z) * WIDE + x;
        }

        int kind(int x, int y, int z) {
            return y < 0 || y >= HIGH || x < 0 || z < 0 || x >= WIDE || z >= WIDE ? 0 : kind[at(x, y, z)];
        }

        boolean full(int x, int y, int z) {
            int k = kind(x, y, z);
            return k > 0 && k <= 16 || k == OTHER;
        }

        int light(int x, int y, int z) {
            return y < 0 || y >= HIGH || x < 0 || z < 0 || x >= WIDE || z >= WIDE ? 0xF0 : light[at(x, y, z)];
        }

        /** Block light, sky light and openness at a point in the air. */
        void lit(float x, float y, float z, float nx, float ny, float nz, float[] out) {
            int block = 0, sky = 0, n = 0, open = 0;
            for (int i = 0; i < 8; i++) {
                int a = (int) Math.floor(x + (i & 1) - .5f), b = (int) Math.floor(y + (i >> 1 & 1) - .5f), c = (int) Math.floor(z + (i >> 2) - .5f);
                if (full(a, b, c)) continue;
                int l = light(a, b, c);
                block += l & 15;
                sky += l >> 4 & 15;
                n++;
                open++;
            }
            out[0] = n == 0 ? 0 : block / 15f / n;
            out[1] = n == 0 ? 0 : sky / 15f / n;
            out[2] = .55f + .45f * Math.min(1, open / 6f);
        }
    }

    private static final int[][] WAY = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    /** The corners of a face, wound so that they run anticlockwise when seen from outside. */
    private static final int[][] CORNER = {
            {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0}, {1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1},
            {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1}, {0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0},
            {1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0}, {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1}};
    /** The way the game itself shades the sides of a block. */
    private static final float[] SHADE = {.6f, .6f, .5f, 1, .8f, .8f};

    /** Order of the surfaces in textures/living/terraces.png, which tools/riftart/city.py draws. */
    private static final int WALL = 0, LOW_WALL = 1, PLAIN = 2, PLINTH = 3, CORNICE = 4, CARVED = 5, PILLAR = 6, VAULT = 7, GROWTH = 8, RIB = 9, SPLIT = 10, FLOOR = 11, PATH = 12, OVER = 13, MOSS = 14, METAL = 16,
            MEMBRANE = 17, ROOTS = 18, ROT = 19, SLAB = 20, TRUNK = 21, CANOPY = 22, GREENER = 23, GREENEST = 24, PILLAR_GREEN = 25;
    /** Side, top and underneath of each kind, in the order of {@link Flesh}. */
    private static final int[][] FACE = {{WALL, PLAIN, PLAIN}, {SPLIT, ROT, SPLIT}, {GROWTH, ROOTS, GROWTH}, {RIB, RIB, RIB}, {SLAB, FLOOR, PLAIN}, {SLAB, PATH, PLAIN}, {SLAB, OVER, ROT}, {ROOTS, MOSS, ROOTS}, {METAL, METAL, METAL},
            {MEMBRANE, MEMBRANE, MEMBRANE}, {TRUNK, ROOTS, TRUNK}, {CANOPY, CANOPY, CANOPY}, {PLINTH, PLAIN, PLAIN}, {PILLAR, PLAIN, PLAIN}, {CORNICE, PLAIN, CARVED}, {VAULT, VAULT, VAULT}};

    ByteBuffer data;
    int[] index;
    int indices;

    private final Look l;
    /** For each corner of the lattice: which way the faces round it look, and how loose they are. */
    private static final int V = 19;
    private final float[] way = new float[V * V * (HIGH + 1) * 4];

    Skin(Look l) {
        this.l = l;
        int faces = 0;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) {
                if (faces == 0) return;
                data = ByteBuffer.allocateDirect(faces * 4 * Buffer.SKIN).order(ByteOrder.nativeOrder());
                index = new int[faces * 6];
            }
            // One block past the edge as well, so that both sides of a seam lean the same way.
            for (int y = 0; y < HIGH; y++) for (int z = 15; z < 33; z++) for (int x = 15; x < 33; x++) {
                int k = l.kind(x, y, z);
                if (k == 0 || k == OTHER) continue;
                boolean half = k > 16, own = x > 15 && x < 32 && z > 15 && z < 32;
                Flesh f = Flesh.of(half ? k - 17 : k - 1);
                for (int w = 0; w < 6; w++) {
                    int a = x + WAY[w][0], b = y + WAY[w][1], c = z + WAY[w][2], o = l.kind(a, b, c);
                    float from = 0, to = half ? .5f : 1;
                    if (w == 2 && b < 0) continue;
                    if (w == 3 ? !half && o != 0 : l.full(a, b, c)) continue;
                    if (w != 3 && w != 2 && o > 16) from = .5f;
                    if (from >= to) continue;
                    if (pass == 0) {
                        if (own) faces++;
                        lean(x - 15, y, z - 15, w, f.flex);
                    } else if (own) face(x, y, z, w, from, to, f);
                }
            }
        }
        data.flip();
    }

    private void lean(int x, int y, int z, int w, float flex) {
        for (int i = 0; i < 4; i++) {
            int o = (((y + CORNER[w][i * 3 + 1]) * V + z + CORNER[w][i * 3 + 2]) * V + x + CORNER[w][i * 3]) * 4;
            for (int s = 0; s < 3; s++) way[o + s] += WAY[w][s] * (w == 3 ? 0 : 1);
            // Floors hold still, and whatever meets one holds still there too.
            way[o + 3] = flex == 0 || way[o + 3] < 0 ? -1 : way[o + 3] == 0 ? flex : Math.min(way[o + 3], flex);
        }
    }

    private void face(int x, int y, int z, int w, float from, float to, Flesh f) {
        int[] d = WAY[w];
        int first = data.position() / Buffer.SKIN, axis = w / 2;
        int[] pic = FACE[f.ordinal()];
        int t = pic[w == 3 ? 1 : w == 2 ? 2 : 0], wx = l.cx * 16 + x - 16, wz = l.cz * 16 + z - 16, wy = y + LOW;
        if (t == WALL || t == PILLAR) {
            double g = Flesh.green(wx, wy, wz);
            t = t == PILLAR ? g > .5 ? PILLAR_GREEN : PILLAR : g > .56 ? GREENEST : g > .42 ? GREENER : wy < 67 && wy > 62 ? LOW_WALL : WALL;
        }
        // A surface is four blocks across, and which part of it shows depends on where the block is.
        int pu = (axis == 0 ? w == 0 ? wz : -wz - 1 : w == 5 || axis == 1 ? wx : -wx - 1) & 3, pv = (axis == 1 ? wz : -wy - 1) & 3;
        float[] shade = new float[4];
        for (int i = 0; i < 4; i++) {
            int cx = CORNER[w][i * 3], cy = CORNER[w][i * 3 + 1], cz = CORNER[w][i * 3 + 2];
            float py = cy == 0 ? from : to;
            // The four cells in front of the face that meet at this corner.
            int block = 0, sky = 0, n = 0, dark = 0;
            for (int q = 0; q < 4; q++) {
                int e = (q & 1) == 0 ? 0 : 1, g = q >> 1;
                int ax = x + d[0], ay = y + d[1], az = z + d[2];
                if (axis != 0) ax += e * (cx * 2 - 1);
                if (axis != 1) ay += (axis == 0 ? e : g) * (cy * 2 - 1);
                if (axis != 2) az += g * (cz * 2 - 1);
                if (w == 3 && to < 1) ay = y;
                if (l.full(ax, ay, az)) {
                    dark++;
                    continue;
                }
                int v = l.light(ax, ay, az);
                block += v & 15;
                sky += v >> 4 & 15;
                n++;
            }
            if (n == 0) n = 1;
            shade[i] = 1 - dark * .2f;
            float u = axis == 0 ? w == 0 ? cz : 1 - cz : w == 5 || axis == 1 ? cx : 1 - cx, v = axis == 1 ? cz : 1 - py;
            int o = (((y + cy) * V + z - 15 + cz) * V + x - 15 + cx) * 4;
            float nx = way[o], ny = way[o + 1], nz = way[o + 2], len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < .1f) len = 1;
            data.putFloat(x - 16 + cx).putFloat(wy + py).putFloat(z - 16 + cz);
            data.put(Geo.sign(nx / len)).put(Geo.sign(ny / len)).put(Geo.sign(nz / len)).put(Geo.part(Math.max(0, way[o + 3]) * .5f));
            // In quarter blocks across the sheet and eighths down it, which is as much as fits in a byte each.
            data.put((byte) Math.round(((t & 7) * 4 + pu + u) * 4)).put((byte) Math.round(((t >> 3) * 4 + pv + v) * 8)).put(Geo.part(SHADE[w])).put((byte) f.ordinal());
            data.put(Geo.sign(d[0])).put(Geo.sign(d[1])).put(Geo.sign(d[2])).put((byte) 0);
            data.put(Geo.part(block / 15f / n)).put(Geo.part(sky / 15f / n)).put(Geo.part(shade[i])).put((byte) 0);
        }
        // Cut between the two corners that are most alike, or the shading in a corner comes out as an arrow.
        int s = shade[0] + shade[2] >= shade[1] + shade[3] ? 0 : 1;
        int[] c = {s, s + 1, s + 2, s, s + 2, s + 3 & 3};
        for (int i = 0; i < 6; i++) index[indices++] = first + c[i];
    }
}
