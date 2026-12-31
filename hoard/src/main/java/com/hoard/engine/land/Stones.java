package com.hoard.engine.land;

import java.util.Random;

/** Loose rock: boulders half sunk in the ground, what has come down from cliffs, stacks in the sea, and ice where water ran over an edge. */
final class Stones {
    private static final int N = Terrain.N;
    private final Country c;
    private final Terrain t;
    private int x0, z0, x1, z1;
    /** Where one lies, so that nothing takes root in it. */
    final java.util.BitSet taken = new java.util.BitSet(N * N);

    Stones(Country c) {
        this.c = c;
        t = c.terrain;
    }

    void lay(int x0, int z0, int x1, int z1) {
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
        for (int gz = 0; gz * 11 < N; gz++)
            for (int gx = 0; gx * 11 < N; gx++) {
                int x = gx * 11 + (int) (Noise.at(gx, 510, gz) * 11), z = gz * 11 + (int) (Noise.at(gx, 511, gz) * 11);
                if (x < 6 || z < 6 || x > N - 7 || z > N - 7) continue;
                scatter(x, z);
            }
        stacks();
        ice();
    }

    private void scatter(int x, int z) {
        int i = Terrain.at(x, z), kind = t.kind[i], top = t.top(x, z), shore = t.shore[i], wet = t.wet(x, z);
        float dice = Noise.at(x, 512, z), size = Noise.at(x, 513, z), field = Noise.layers(x / 45.0, z / 45.0, 2, 514);
        // How much high ground stands over this place
        int over = 0;
        for (int k = 0; k < 8; k++) over = Math.max(over, t.top(x + (int) (Math.cos(k * .7854) * 9), z + (int) (Math.sin(k * .7854) * 9)) - top);
        // The first sight of the vale is kept open
        if (x > 640 && x < 700 && z > 420 && z < 486) return;
        double many = over > 9 ? .8 : field > .6 ? .3 : .035;
        if (kind == Terrain.SALLOWS) many *= .3;
        if (kind == Terrain.WESTERING) many *= 1.5;
        if (kind == Terrain.DOWNS) many *= .5;
        if (shore < 5) many += .25;
        if (dice > many) return;
        if (wet > 0 ? wet - top > 3 : !c.free(x, z, 4)) return;
        // Big ones are few
        double r = .8 + 2.7 * size * size * size + (over > 14 ? size * 1.3 : 0);
        boulder(x, z, r, rock(kind, x, z, over), kind);
        for (int k = 0; k < (over > 9 ? 4 : 2); k++) {
            double a = Noise.at(x, 515 + k, z) * 6.28, d = r + 1 + 2.5 * Noise.at(x, 525 + k, z);
            int nx = x + (int) (Math.cos(a) * d), nz = z + (int) (Math.sin(a) * d);
            if (c.free(nx, nz, 3)) boulder(nx, nz, .55 + .5 * Noise.at(nx, 535, nz), rock(kind, nx, nz, over), kind);
        }
    }

    private static Vox rock(int kind, int x, int z, int over) {
        if (kind == Terrain.COLD) return Noise.at(x, 541, z) < .25 ? Vox.SLATE : Vox.GRANITE;
        if (kind == Terrain.WESTERING) return Vox.BASALT;
        if (kind == Terrain.DOWNS) return Vox.CHALK;
        return kind == Terrain.RUSTWOOD || Noise.at(x, 541, z) < .4 ? Vox.MOSSTONE : Vox.STONE;
    }

    /** Angular, not round: cut by a few flat faces, sunk by a third, with a broken step here and there. */
    private void boulder(int x, int z, double r, Vox v, int kind) {
        Random d = new Random(Noise.hash(x, 542, z));
        int y = t.top(x, z), m = (int) Math.ceil(r * 1.4);
        double[][] face = new double[7][];
        for (int k = 0; k < face.length; k++) {
            double a = d.nextDouble() * 6.28, up = k == 0 ? .9 : d.nextDouble() * 1.1 - .3, o = Math.sqrt(Math.max(0, 1 - up * up));
            face[k] = new double[]{Math.cos(a) * o, up, Math.sin(a) * o, r * (.72 + .4 * d.nextDouble())};
        }
        double wide = 1 + d.nextDouble() * .35, cy = y + r * .35 + .5;
        for (int b = -m; b <= m; b++)
            for (int e = -m; e <= m; e++)
                for (int a = -m; a <= m; a++) {
                    double ex = a / wide, ey = b, ez = e * wide;
                    int px = x + a, py = (int) Math.floor(cy) + b, pz = z + e;
                    if (px < x0 || pz < z0 || px > x1 || pz > z1 || c.claimed(px, pz)) continue;
                    double out = Math.sqrt(ex * ex + ey * ey + ez * ez) - r * 1.12;
                    for (double[] f : face) out = Math.max(out, ex * f[0] + ey * f[1] + ez * f[2] - f[3]);
                    if (out > .1) continue;
                    int ground = t.top(px, pz);
                    if (py <= ground) continue;
                    // Nothing hangs over the downhill side
                    if (b <= 0) for (int q = ground + 1; q < py; q++) if (c.v.cell(px, q, pz) == 0 || water(px, q, pz)) c.v.set(px, q, pz, v);
                    boolean edge = out > -.45 && b > 0 && Noise.at(px, 543 + py, pz) < .4;
                    if (edge && (c.v.cell(px, py - 1, pz) & 0xFF00) != 0) continue;
                    c.v.set(px, py, pz, v, edge ? Form.SLAB : Form.FULL);
                    taken.set(Terrain.at(px, pz));
                }
        // Snow lies on the big ones where there is snow about
        if (kind == Terrain.COLD && y > 124) for (int e = -m; e <= m; e++)
            for (int a = -m; a <= m; a++) for (int py = y + m + 3; py > y; py--) {
                int q = c.v.cell(x + a, py, z + e);
                if (q == 0) continue;
                if (Vox.of(q) == v && q >> 8 == 0 && x + a >= x0 && x + a <= x1 && z + e >= z0 && z + e <= z1) c.v.set(x + a, py + 1, z + e, Vox.SNOW, Form.LAYER2);
                break;
            }
    }

    private boolean water(int x, int y, int z) {
        return c.v.vox(x, y, z).look == Vox.Look.WATER;
    }

    /** Off the Westering, what the sea has left standing: x, z, how high, how wide. */
    private static final int[][] STACKS = {{62, 388, 99, 6}, {48, 404, 84, 4}, {74, 372, 79, 4}, {52, 470, 93, 7}, {40, 486, 76, 3}, {66, 640, 96, 7}, {50, 660, 82, 4}, {84, 690, 88, 5}, {96, 730, 77, 4}, {36, 590, 73, 3}, {104, 300, 85, 5}, {30, 430, 70, 3}, {130, 780, 80, 5}};

    private void stacks() {
        for (int[] s : STACKS) {
            int m = s[3] + 5;
            for (int z = s[1] - m; z <= s[1] + m; z++)
                for (int x = s[0] - m; x <= s[0] + m; x++) {
                    if (x < x0 || z < z0 || x > x1 || z > z1 || x < 0 || z < 0) continue;
                    double a = Math.atan2(z - s[1], x - s[0]), d = Noise.far(x - s[0], z - s[1]) + (Noise.value(x / 3.2, z / 3.2, 551) - .5) * 3.4;
                    for (int y = 40; y <= s[2]; y++) {
                        // Undercut at the water, broad above it, and broken into columns
                        double f = (y - 62) / (double) (s[2] - 62), r = s[3] * (y < 62 ? 1.25 : f < .1 ? .74 + f * 2 : f < .75 ? 1 - .1 * f : 1.6 - .95 * f) + 1.1 * (Noise.value(x / 2.5, y / 9.0 + a, z / 2.5, 552) - .5);
                        if (d > r) continue;
                        if (y > 62 && c.v.cell(x, y - 1, z) == 0 && f > .12) continue;
                        c.v.set(x, y, z, y > s[2] - 1 - 3 * Noise.at(x, 553, z) && c.v.cell(x, y, z) == 0 ? Vox.ALP : Vox.BASALT);
                    }
                }
        }
    }

    /** Icicles under edges in the cold, and frost on rock that never gets the sun. */
    private void ice() {
        for (int z = Math.max(1, z0); z <= Math.min(330, z1); z++)
            for (int x = Math.max(1, x0); x <= Math.min(N - 2, x1); x++) {
                if (t.kind(x, z) != Terrain.COLD || c.claimed(x, z)) continue;
                int top = t.top(x, z);
                if (top < 132 || Noise.at(x, 561, z) > .3) continue;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0), n = t.top(nx, nz);
                    if (n < top + 4 || c.v.cell(x, n, z) != 0 || c.v.cell(nx, n, nz) == 0) continue;
                    c.v.set(x, n, z, Noise.at(x, 562, z) < .5 ? Vox.FROST : Vox.SNOW, Noise.at(x, 562, z) < .5 ? Form.FULL : Form.SLAB_TOP);
                    if (Noise.at(x, 562, z) >= .5 && c.v.cell(x, n - 1, z) == 0) c.v.set(x, n - 1, z, Vox.ICICLE);
                    break;
                }
            }
    }
}
