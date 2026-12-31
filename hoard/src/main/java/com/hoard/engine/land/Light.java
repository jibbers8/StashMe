package com.hoard.engine.land;

import java.util.stream.IntStream;

/** Works out the light once, when the land is baked, because neither the land nor the sun moves. */
public final class Light {
    /** Towards the evening sun: low in the west and a little north, so that everything has a long shadow and a lit side. */
    public static final float[] EVENING = unit(-1, .36f, -.3f);
    /** Towards the sun of the morning after. */
    public static final float[] MORNING = unit(1, .62f, -.35f);

    private Light() {
    }

    private static float[] unit(float x, float y, float z) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / l, y / l, z / l};
    }

    /** How much gets here from that way, 0 to 1. Leaves let some through. */
    public static float reach(Land land, double x, double y, double z, float[] way, int far) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        int sx = way[0] < 0 ? -1 : 1, sy = way[1] < 0 ? -1 : 1, sz = way[2] < 0 ? -1 : 1;
        double dx = Math.abs(1 / way[0]), dy = Math.abs(1 / way[1]), dz = Math.abs(1 / way[2]);
        double tx = (sx > 0 ? ix + 1 - x : x - ix) * dx, ty = (sy > 0 ? iy + 1 - y : y - iy) * dy, tz = (sz > 0 ? iz + 1 - z : z - iz) * dz;
        float left = 1;
        for (int i = 0; i < far; i++) {
            if (tx < ty && tx < tz) {
                ix += sx;
                tx += dx;
            } else if (ty < tz) {
                iy += sy;
                ty += dy;
            } else {
                iz += sz;
                tz += dz;
            }
            if (iy >= Land.HEIGHT || iy < 0 || ix < 0 || iz < 0 || ix >= Land.SIZE || iz >= Land.SIZE) return left;
            int c = land.cell(ix, iy, iz);
            if (c == 0) continue;
            Vox v = Vox.of(c);
            if (v.look == Vox.Look.SOLID && c >> 8 == 0) return 0;
            if (v.look == Vox.Look.SOLID) {
                if (stops(Form.of(c).boxes, x - ix, y - iy, z - iz, way)) return 0;
            }
            else if (v.look == Vox.Look.LEAF && (left *= .62f) < .04f) return 0;
        }
        return left;
    }

    /** Whether a line from here (within or beside a cell) going that way meets one of these boxes. */
    private static boolean stops(int[] b, double x, double y, double z, float[] way) {
        for (int i = 0; i < b.length; i += 6) {
            double in = 0, out = 1e9;
            for (int a = 0; a < 3 && in < out; a++) {
                double from = a == 0 ? x : a == 1 ? y : z, t0 = (b[i + a] / 8.0 - from) / way[a], t1 = (b[i + 3 + a] / 8.0 - from) / way[a];
                in = Math.max(in, Math.min(t0, t1));
                out = Math.min(out, Math.max(t0, t1));
            }
            if (in < out) return true;
        }
        return false;
    }

    private static final float[][] SKY = new float[14][];

    static {
        for (int i = 0; i < SKY.length; i++) {
            double up = Math.sqrt((i + .5) / SKY.length), a = i * 2.399963;
            double out = Math.sqrt(1 - up * up);
            SKY[i] = new float[]{(float) (Math.cos(a) * out) + 1e-4f, (float) up, (float) (Math.sin(a) * out) + 1e-4f};
        }
    }

    /** Lights everything between these corners, and as far round them as light travels. */
    public static void bake(final Volume v, final int x0, final int z0, final int x1, final int z1) {
        final Tops tops = new Tops(v);
        IntStream.range(0, Volume.S * Volume.S).parallel().forEach(col -> {
            int cx = col % Volume.S * 16, cz = col / Volume.S * 16;
            if (cx + 15 < x0 || cx > x1 || cz + 15 < z0 || cz > z1) return;
            for (int sy = 0; sy < Volume.H; sy++) {
                int[] out = null;
                for (int k = 0; k < 4096; k++) {
                    int x = cx + (k & 15), z = cz + (k >> 4 & 15), y = sy * 16 + (k >> 8);
                    int c = v.cell(x, y, z);
                    if (c >> 8 == 0 && Vox.of(c).look == Vox.Look.SOLID || !beside(v, x, y, z)) continue;
                    if (c != 0 && Vox.of(c).look == Vox.Look.WATER && drowned(v, x, y, z)) continue;
                    if (out == null) {
                        out = new int[4096];
                        java.util.Arrays.fill(out, 0xF000FF);
                    }
                    float sky = 0;
                    if (tops.clear(x, y, z)) sky = SKY.length;
                    else for (float[] w : SKY) sky += reach(v, x + .5, y + .5, z + .5, w, 40);
                    out[k] = Math.round(15 * (tops.clear(x, y, z, EVENING, 420) ? 1 : reach(v, x + .5, y + .5, z + .5, EVENING, 420))) | Math.round(15 * sky / SKY.length) << 4
                            | Math.round(15 * (tops.clear(x, y, z, MORNING, 300) ? 1 : reach(v, x + .5, y + .5, z + .5, MORNING, 300))) << 20;
                }
                if (out != null) v.lights[Volume.section(cx, sy * 16, cz)] = out;
            }
        });
        glow(v, x0, z0, x1, z1);
    }

    /** The highest thing in each 16 x 16 columns and those round them, so that a line through nothing but air need not be followed block by block. */
    private static final class Tops {
        private final int[] near = new int[Volume.S * Volume.S], wide = new int[Volume.S * Volume.S];

        Tops(final Volume v) {
            final int[] own = new int[Volume.S * Volume.S];
            IntStream.range(0, own.length).parallel().forEach(i -> {
                for (int sy = Volume.H - 1; sy >= 0; sy--) {
                    short[] s = v.cells[i + Volume.S * Volume.S * sy];
                    if (s == null) continue;
                    for (int k = 4095; k >= 0; k--)
                        if (s[k] != 0) {
                            own[i] = sy * 16 + (k >> 8);
                            return;
                        }
                }
            });
            for (int i = 0; i < own.length; i++)
                for (int dz = -3; dz <= 3; dz++)
                    for (int dx = -3; dx <= 3; dx++) {
                        int x = i % Volume.S + dx, z = i / Volume.S + dz;
                        if (x < 0 || z < 0 || x >= Volume.S || z >= Volume.S) continue;
                        int h = own[z * Volume.S + x];
                        wide[i] = Math.max(wide[i], h);
                        if (Math.abs(dx) < 2 && Math.abs(dz) < 2) near[i] = Math.max(near[i], h);
                    }
        }

        boolean clear(int x, int y, int z) {
            return y > wide[(z >> 4) * Volume.S + (x >> 4)];
        }

        boolean clear(int x, int y, int z, float[] way, int far) {
            // What goes that many cells has come less than this far in a straight line.
            for (float d = 0; d < far; d += 14) {
                int cx = (int) Math.floor(x + way[0] * d) >> 4, cz = (int) Math.floor(z + way[2] * d) >> 4;
                if (cx < 0 || cz < 0 || cx >= Volume.S || cz >= Volume.S || y + way[1] * d > Land.HEIGHT) return true;
                if (y + way[1] * d <= near[cz * Volume.S + cx]) return false;
            }
            return true;
        }
    }

    private static boolean drowned(Volume v, int x, int y, int z) {
        for (int i = 0; i < 6; i++) if (Vox.of(v.cell(x + (i == 0 ? 1 : i == 1 ? -1 : 0), y + (i == 2 ? 1 : i == 3 ? -1 : 0), z + (i == 4 ? 1 : i == 5 ? -1 : 0))).look != Vox.Look.WATER) return false;
        return true;
    }

    private static boolean beside(Volume v, int x, int y, int z) {
        for (int dy = -1; dy <= 1; dy++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) if (v.cell(x + dx, y + dy, z + dz) != 0) return true;
        return false;
    }

    /** Lamps and fires. Light from each goes round corners and gets weaker a step at a time. */
    private static void glow(Volume v, int x0, int z0, int x1, int z1) {
        int[] queue = new int[40000];
        boolean[] lamp = new boolean[256];
        for (Vox k : Vox.values()) lamp[k.ordinal()] = k.red + k.green + k.blue > 0;
        for (int cz = Math.max(0, z0 - 16); cz <= Math.min(Land.SIZE - 1, z1 + 16); cz++)
            for (int cx = Math.max(0, x0 - 16); cx <= Math.min(Land.SIZE - 1, x1 + 16); cx++)
                for (int cy = 0; cy < Land.HEIGHT; cy++) {
                    int own = v.cell(cx, cy, cz) & 255;
                    if (!lamp[own]) continue;
                    Vox g = Vox.of(own);
                    int far = Math.max(g.red, Math.max(g.green, g.blue)), side = far * 2 + 1;
                    byte[] seen = new byte[side * side * side];
                    int head = 0, tail = 0;
                    queue[tail++] = far + side * (far + side * far);
                    seen[queue[0]] = (byte) (far + 1);
                    while (head < tail) {
                        int q = queue[head++], left = seen[q] - 1;
                        int x = cx + q % side - far, z = cz + q / side % side - far, y = cy + q / side / side - far;
                        float k = left / (float) far;
                        add(v, x, y, z, Math.round(g.red * k * k), Math.round(g.green * k * k), Math.round(g.blue * k * k));
                        if (left <= 1) continue;
                        for (int i = 0; i < 6; i++) {
                            int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = y + (i == 2 ? 1 : i == 3 ? -1 : 0), nz = z + (i == 4 ? 1 : i == 5 ? -1 : 0);
                            int n = nx - cx + far + side * (nz - cz + far + side * (ny - cy + far));
                            if (seen[n] != 0) continue;
                            int c = v.cell(nx, ny, nz);
                            if (c >> 8 == 0 && Vox.of(c).look == Vox.Look.SOLID) continue;
                            seen[n] = (byte) left;
                            queue[tail++] = n;
                        }
                    }
                }
    }

    private static void add(Volume v, int x, int y, int z, int r, int g, int b) {
        if (!Volume.inside(x, y, z)) return;
        int[] s = v.lights[Volume.section(x, y, z)];
        if (s == null) return;
        int k = Volume.within(x, y, z), l = s[k];
        s[k] = l & 0xF000FF | Math.max(l >> 8 & 15, r) << 8 | Math.max(l >> 12 & 15, g) << 12 | Math.max(l >> 16 & 15, b) << 16;
    }
}
