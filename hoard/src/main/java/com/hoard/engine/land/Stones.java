package com.hoard.engine.land;

import java.util.Random;

/** Loose rock: boulders half sunk in the ground, what has come down from cliffs, stacks in the sea, and ice where water ran over an edge. */
public final class Stones {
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
        if (x > 640 && x < 700 && z > 420 && z < 486 || Sites.blocks(x, z, 3) || Walks.blocks(t, x, z, 3, 2)) return;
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
        if (r < .85) {
            // A small one is less than a block, and lies with its edges off the grid.
            if (x < x0 || z < z0 || x > x1 || z > z1 || c.claimed(x, z) || t.wet(x, z) > 0 || c.v.cell(x, y + 1, z) != 0) return;
            c.v.set(x, y + 1, z, v, r < .7 ? Form.LOW : Form.THICK);
            taken.set(Terrain.at(x, z));
            return;
        }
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
    public static final int[][] STACKS = {{62, 388, 99, 6}, {48, 404, 84, 4}, {74, 372, 79, 4}, {52, 470, 93, 7}, {40, 486, 76, 3}, {66, 640, 96, 7}, {50, 660, 82, 4}, {84, 690, 88, 5}, {96, 730, 77, 4}, {36, 590, 73, 3}, {104, 300, 85, 5}, {30, 430, 70, 3}, {130, 780, 80, 5}};

    private void stacks() {
        for (int n = 0; n < STACKS.length; n++) {
            int[] s = STACKS[n];
            int m = s[3] * 2 + 4, high = s[2] - 62;
            double turn = n * 1.7, lean = .6 + .5 * Noise.at(n, 554, 0);
            for (int z = s[1] - m; z <= s[1] + m; z++)
                for (int x = s[0] - m; x <= s[0] + m; x++) {
                    if (x < x0 || z < z0 || x > x1 || z > z1 || x < 0 || z < 0) continue;
                    // Longer one way than the other, broken into columns two or three across, eaten in at the waterline and thinner towards the top,
                    // which stands to one side. Every bed of rock keeps its own outline
                    double dx = x - s[0], dz = z - s[1], u = dx * Math.cos(turn) + dz * Math.sin(turn), w = (dz * Math.cos(turn) - dx * Math.sin(turn)) * 1.4;
                    float column = Noise.at((x + z / 3) / 2, 552 + n, (z + x / 4) / 3), broad = Noise.value(x / 5.0, z / 5.0, 555);
                    double rough = (broad - .5) * .5 + (column - .5) * .16;
                    // The sea has gone right through the broadest
                    int arch = s[3] >= 7 && Math.abs(u + s[3] * .5) < 2.6 ? 62 + (int) (9 - (u + s[3] * .5) * (u + s[3] * .5) * .9) : 0;
                    int last = 0;
                    for (int y = 40; y <= 62 + high; y++) {
                        if (y > 60 && y < arch) continue;
                        double f = Math.max(0, (y - 62.0) / high), way = s[3] * .5 * f * lean;
                        double d = Noise.far(u - way, w) / s[3] + rough + (Noise.at((int) ((y + column * 2) / 4.5), 556 + n, 3) - .5) * .16;
                        double wide = y < 61 ? 1.45 - (y < 58 ? 0 : (y - 57) * .12) : y < 65 ? .84 : 1.02 - .3 * f - .55 * f * f * f;
                        if (d > wide) continue;
                        c.v.set(x, y, z, Vox.BASALT);
                        last = y;
                    }
                    if (last > 70 && column > .5) c.v.set(x, last, z, Vox.ALP);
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
