package com.hoard.engine.land;

import java.util.stream.IntStream;

/**
 * The country in bigger cells, for the distance, reaching past its edges so that it has none. The ground keeps its true height: a cell
 * that is partly full from the bottom is a layer that deep, and a trunk too thin to fill one is a post. Water is left out, because it is drawn by itself at every distance.
 */
public final class Coarse {
    public final int cell, across, high, origin;
    final short[][] cells;
    final int[][] lights;
    /** For a cell that nothing real was near. */
    static final int DARK = 0xFFFFFF;

    private Coarse(int cell, int margin) {
        this.cell = cell;
        across = (Land.SIZE + margin * 2) / cell / 16;
        high = Land.HEIGHT / cell / 16;
        origin = -margin;
        cells = new short[across * across * high][];
        lights = new int[across * across * high][];
    }

    /** Copies with cells of 2, 4 and 8 blocks. The bigger the cell, the further out it goes. */
    static Coarse[] of(Volume v) {
        final Beyond b = new Beyond();
        return new Coarse[]{new Coarse(2, 128).fill(v, b), new Coarse(4, 512).fill(v, b), new Coarse(8, 1024).fill(v, b)};
    }

    /** What is past the edge, every eight blocks, and how it is lit. */
    private static final class Beyond {
        static final int STEP = 8, FROM = -1200, N = 3424 / STEP;
        final short[] height = new short[N * N];
        final byte[] sun = new byte[N * N], sky = new byte[N * N];

        Beyond() {
            IntStream.range(0, N).parallel().forEach(j -> {
                for (int i = 0; i < N; i++) height[j * N + i] = (short) Country.beyondHeight(FROM + i * STEP, FROM + j * STEP);
            });
            IntStream.range(0, N).parallel().forEach(j -> {
                for (int i = 0; i < N; i++) {
                    float h = height[j * N + i] + 1.5f, lit = 1, open = 0;
                    float[] w = Light.EVENING;
                    float flat = (float) Math.sqrt(w[0] * w[0] + w[2] * w[2]);
                    for (int k = 1; k < 60; k++) lit = Math.min(lit, (h + w[1] / flat * k * STEP - at(i + w[0] / flat * k, j + w[2] / flat * k)) / 5 + 1);
                    for (int a = 0; a < 8; a++) {
                        float up = 0;
                        for (int k = 1; k < 6; k++) up = Math.max(up, (at(i + (float) Math.cos(a * .7854) * k, j + (float) Math.sin(a * .7854) * k) - h) / (k * STEP));
                        open += 1 / Math.sqrt(1 + up * up) / 8;
                    }
                    sun[j * N + i] = (byte) Math.round(15 * Math.max(0, lit));
                    sky[j * N + i] = (byte) Math.round(15 * open);
                }
            });
        }

        float at(float i, float j) {
            int x = Math.max(0, Math.min(N - 1, Math.round(i))), z = Math.max(0, Math.min(N - 1, Math.round(j)));
            return height[z * N + x];
        }

        int light(int x, int z) {
            int i = Math.max(0, Math.min(N - 1, Math.round((x - FROM) / (float) STEP))), j = Math.max(0, Math.min(N - 1, Math.round((z - FROM) / (float) STEP)));
            return sun[j * N + i] | sky[j * N + i] << 4 | 12 << 20;
        }
    }

    private Coarse fill(final Volume v, final Beyond beyond) {
        IntStream.range(0, across * across).parallel().forEach(col -> {
            int sx = col % across, sz = col / across, wide = 16 * cell, x0 = origin + sx * wide, z0 = origin + sz * wide;
            if (x0 >= 0 && z0 >= 0 && x0 < Land.SIZE && z0 < Land.SIZE) inside(v, sx, sz, x0, z0);
            else outside(beyond, sx, sz, x0, z0);
        });
        crumbs();
        return this;
    }

    /** Up to three cells of leaf that touch nothing else were the end of a bough too thin to be drawn. Alone in the sky they are taken away. */
    private void crumbs() {
        int wide = across * 16, tall = high * 16, from = -origin / cell, to = from + Land.SIZE / cell;
        int[] some = new int[4];
        for (int y = 1; y < tall - 1; y++)
            for (int z = from; z < to; z++) {
                if (cells[(from >> 4) + across * ((z >> 4) + across * (y >> 4))] == null && z % 16 == 0 && none(from, to, y, z)) {
                    z += 15;
                    continue;
                }
                for (int x = from; x < to; x++) {
                    if (!leafy(get(x, y, z))) continue;
                    int many = 1;
                    boolean held = false;
                    some[0] = (y * wide + z) * wide + x;
                    for (int i = 0; i < many && !held; i++) {
                        int ax = some[i] % wide, az = some[i] / wide % wide, ay = some[i] / wide / wide;
                        for (int k = 0; k < 6 && !held; k++) {
                            int bx = ax + (k == 0 ? 1 : k == 1 ? -1 : 0), bz = az + (k == 2 ? 1 : k == 3 ? -1 : 0), by = ay + (k == 4 ? 1 : k == 5 ? -1 : 0);
                            if (bx < 0 || bz < 0 || by < 0 || bx >= wide || bz >= wide || by >= tall) continue;
                            int c = get(bx, by, bz), at = (by * wide + bz) * wide + bx;
                            if (c == 0) continue;
                            boolean known = false;
                            for (int q = 0; q < many; q++) known |= some[q] == at;
                            if (known) continue;
                            if (!leafy(c) || many == 3) held = true;
                            else some[many++] = at;
                        }
                    }
                    if (held) continue;
                    for (int i = 0; i < many; i++) {
                        int ax = some[i] % wide, az = some[i] / wide % wide, ay = some[i] / wide / wide;
                        cells[(ax >> 4) + across * ((az >> 4) + across * (ay >> 4))][ax & 15 | (az & 15) << 4 | (ay & 15) << 8] = 0;
                    }
                }
            }
    }

    private boolean none(int from, int to, int y, int z) {
        for (int x = from; x < to; x += 16) if (cells[(x >> 4) + across * ((z >> 4) + across * (y >> 4))] != null) return false;
        return true;
    }

    private int get(int x, int y, int z) {
        short[] s = cells[(x >> 4) + across * ((z >> 4) + across * (y >> 4))];
        return s == null ? 0 : s[x & 15 | (z & 15) << 4 | (y & 15) << 8] & 0xFFFF;
    }

    private static boolean leafy(int c) {
        return c != 0 && Vox.of(c).look == Vox.Look.LEAF;
    }

    private void put(int sx, int sz, int x, int y, int z, int what, int light) {
        int i = sx + across * (sz + across * (y >> 4)), k = x | z << 4 | (y & 15) << 8;
        if (what != 0) {
            if (cells[i] == null) cells[i] = new short[4096];
            cells[i][k] = (short) what;
        }
        if (light != DARK) {
            if (lights[i] == null) {
                lights[i] = new int[4096];
                java.util.Arrays.fill(lights[i], DARK);
            }
            lights[i][k] = light;
        }
    }

    private void outside(Beyond b, int sx, int sz, int x0, int z0) {
        int most = high * 16;
        for (int z = 0; z < 16; z++)
            for (int x = 0; x < 16; x++) {
                int wx = x0 + x * cell + cell / 2, wz = z0 + z * cell + cell / 2, h = Math.min(Land.HEIGHT - 2, Country.beyondHeight(wx, wz)), light = b.light(wx, wz);
                int low = Integer.MAX_VALUE;
                for (int k = 0; k < 4; k++) low = Math.min(low, Country.beyondHeight(wx + (k == 0 ? cell : k == 1 ? -cell : 0), wz + (k == 2 ? cell : k == 3 ? -cell : 0)));
                int top = Country.beyondVox(wx, wz, h).ordinal(), deep = (Math.min(low, h) - 3 * cell) / cell;
                for (int y = Math.max(0, deep); y < most && y * cell <= h; y++) {
                    int full = Math.min(8, Math.round((h + 1 - y * cell) * 8f / cell));
                    if (full > 0) put(sx, sz, x, y, z, top | Form.layer(full).ordinal() << 8, light);
                }
                for (int y = Math.max(0, deep); y <= (h + 1) / cell + 1 && y < most; y++) put(sx, sz, x, y, z, 0, light);
            }
    }

    private void inside(Volume v, int sx, int sz, int x0, int z0) {
        int n = cell;
        int[] votes = new int[256], seen = new int[256];
        float[] fill = new float[n], leaf = new float[n];
        for (int y = 0; y < high * 16; y++) {
            boolean any = false;
            for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) any |= v.cells[Volume.section(x0 + i * 16, y * n, z0 + j * 16)] != null || v.lights[Volume.section(x0 + i * 16, y * n, z0 + j * 16)] != null;
            // Nothing in this slice of whole sections: on to the next.
            if (!any) {
                y += 16 / n - 1;
                continue;
            }
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    int bx = x0 + x * n, by = y * n, bz = z0 + z * n;
                    // One cell lies within one section
                    short[] here = v.cells[Volume.section(bx, by, bz)];
                    if (here == null && v.lights[Volume.section(bx, by, bz)] == null) continue;
                    int kinds = 0, layers = 0, barks = 0, bark = 0, lit = 0, sun = 0, sky = 0, r = 0, g = 0, b = 0, m = 0;
                    float all = 0, leaves = 0;
                    for (int j = 0; j < n; j++) {
                        fill[j] = leaf[j] = 0;
                        int had = barks;
                        for (int q = 0; q < n * n; q++) {
                            int cx = bx + q % n, cz = bz + q / n, cy = by + j, c = here == null ? 0 : here[Volume.within(cx, cy, cz)] & 0xFFFF;
                            Vox k = Vox.of(c);
                            float much = k.look == Vox.Look.SOLID ? size(c) : k.look == Vox.Look.LEAF && c >> 8 == 0 ? 1 : 0;
                            if (much > 0) {
                                // What shows counts, what is buried hardly does.
                                int show = 1;
                                if (!hides(v.cell(cx, cy + 1, cz))) show += 12;
                                if (!hides(v.cell(cx + 1, cy, cz)) || !hides(v.cell(cx - 1, cy, cz)) || !hides(v.cell(cx, cy, cz + 1)) || !hides(v.cell(cx, cy, cz - 1))) show += 5;
                                int o = k.ordinal();
                                if (BARK[o]) {
                                    barks++;
                                    bark = o;
                                }
                                if (votes[o] == 0) seen[kinds++] = o;
                                votes[o] += Math.max(1, (int) (show * much));
                                fill[j] += much / (n * n);
                                if (k.look == Vox.Look.LEAF) leaves += much;
                                all += much;
                            }
                            if ((c == 0 || much < 1) && near(v, cx, cy, cz)) {
                                int l = v.light(cx, cy, cz);
                                sun += l & 15;
                                sky += l >> 4 & 15;
                                r += l >> 8 & 15;
                                g += l >> 12 & 15;
                                b += l >> 16 & 15;
                                m += l >> 20 & 15;
                                lit++;
                            }
                        }
                        if (barks > had) layers++;
                    }
                    int light = DARK;
                    if (lit > 0) {
                        float k = 1f / lit;
                        // In steps, because nobody can tell from there and it packs smaller
                        light = Math.round(sun * k / 3) * 3 | Math.min(15, Math.round(sky * k / 2) * 2) << 4 | step(r * k) << 8 | step(g * k) << 12 | step(b * k) << 16 | Math.round(m * k / 5) * 5 << 20;
                    }
                    int best = 0;
                    for (int i = 0; i < kinds; i++) {
                        if (best == 0 || votes[seen[i]] > votes[best]) best = seen[i];
                    }
                    for (int i = 0; i < kinds; i++) votes[seen[i]] = 0;
                    int deep = 0;
                    float part = 0;
                    all /= n * n * n;
                    leaves /= n * n * n;
                    if (leaves > all / 2) deep = all > .3f ? 8 : 0;
                    else if (fill[0] >= .45f) {
                        for (int j = 0; j < n && fill[j] >= .45f; j++) part += 1;
                        deep = Math.max(1, Math.round(part * 8 / n));
                    } else if (all >= .4f) deep = 8;
                    if (deep == 0 && all > 0 && leaves == 0) {
                        // A trunk, a post, a chimney: too thin to fill the cell, but the thing on top of it must not hang in the air.
                        float least = 1;
                        for (int j = 0; j < n; j++) least = Math.min(least, fill[j]);
                        if (least >= .9f / (n * n)) {
                            put(sx, sz, x, y, z, best | (least > .16f ? Form.PILLAR : Form.POST).ordinal() << 8, light);
                            continue;
                        }
                    }
                    if (deep == 0 && layers >= Math.max(1, n / 2)) {
                        // A trunk that leans, or has a leaf or two beside it: what it carries must not hang in the air either.
                        put(sx, sz, x, y, z, bark | (barks > n * 2 ? Form.PILLAR : Form.POST).ordinal() << 8, light);
                        continue;
                    }
                    put(sx, sz, x, y, z, deep == 0 ? 0 : best | Form.layer(deep).ordinal() << 8, light);
                }
        }
    }

    private static int step(float lamp) {
        return lamp < 1.5f ? 0 : Math.min(14, Math.round(lamp / 2) * 2);
    }

    private static final float[] SIZES = new float[256];
    private static final boolean[] BARK = new boolean[256];

    static {
        for (Vox k : Vox.values()) BARK[k.ordinal()] = k.name().endsWith("_BARK") || k == Vox.DEAD_WOOD || k == Vox.OAK_MOSS;
        for (Form f : Form.values()) {
            float s = 0;
            for (int i = 0; i < f.boxes.length; i += 6) s += (f.boxes[i + 3] - f.boxes[i]) * (f.boxes[i + 4] - f.boxes[i + 1]) * (f.boxes[i + 5] - f.boxes[i + 2]) / 512f;
            SIZES[f.ordinal()] = Math.min(1, s);
        }
    }

    private static float size(int c) {
        return SIZES[c >> 8 & 255];
    }

    private static boolean hides(int c) {
        return c != 0 && c >> 8 == 0 && Vox.of(c).look == Vox.Look.SOLID;
    }

    private static boolean near(Volume v, int x, int y, int z) {
        return v.cell(x, y - 1, z) != 0 || v.cell(x + 1, y, z) != 0 || v.cell(x - 1, y, z) != 0 || v.cell(x, y, z + 1) != 0 || v.cell(x, y, z - 1) != 0 || v.cell(x, y + 1, z) != 0;
    }
}
