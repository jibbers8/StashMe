package com.hoard.engine.land;

import java.util.stream.IntStream;

/** Works out the light once, when the land is baked, because neither the land nor the sun moves. */
public final class Light {
    /** Towards the evening sun: low in the west and a little north, so that everything has a long shadow and a lit side. */
    public static final float[] EVENING = unit(-1, .36f, -.3f);
    /** Towards the sun of the morning after: straight out of the east, so that it comes in over the door of the throne hall and lies on the steps of the seat. */
    public static final float[] MORNING = unit(1, .62f, -.04f);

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

    private static final float[][] SKY = new float[12][];

    static {
        for (int i = 0; i < SKY.length; i++) {
            double up = Math.sqrt((i + .5) / SKY.length), a = i * 2.399963;
            double out = Math.sqrt(1 - up * up);
            SKY[i] = new float[]{(float) (Math.cos(a) * out) + 1e-4f, (float) up, (float) (Math.sin(a) * out) + 1e-4f};
        }
    }

    /** For each kind: 0 lets light by, 1 is solid, 2 is leaves. */
    private static final byte[] STOPS = new byte[256];

    static {
        for (Vox v : Vox.values()) STOPS[v.ordinal()] = (byte) (v.look == Vox.Look.SOLID ? 1 : v.look == Vox.Look.LEAF ? 2 : 0);
    }

    /** The same as {@link #reach} from the middle of a cell, but goes past empty sections in one step. */
    private static float quick(short[][] cells, int ix, int iy, int iz, float[] way, int far) {
        int sx = way[0] < 0 ? -1 : 1, sy = way[1] < 0 ? -1 : 1, sz = way[2] < 0 ? -1 : 1;
        int x0 = ix, y0 = iy, z0 = iz;
        float dx = Math.abs(1 / way[0]), dy = Math.abs(1 / way[1]), dz = Math.abs(1 / way[2]);
        float tx = dx * .5f, ty = dy * .5f, tz = dz * .5f, left = 1;
        int at = -1;
        short[] s = null;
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
            if (iy >= Land.HEIGHT || iy < 0 || (ix | iz) < 0 || ix >= Land.SIZE || iz >= Land.SIZE) return left;
            int n = Volume.section(ix, iy, iz);
            if (n != at) {
                at = n;
                s = cells[n];
            }
            if (s == null) {
                // As many steps each way as fit before the first side of the section is reached; the loop takes the step over it
                float ex = tx + (sx > 0 ? 15 - (ix & 15) : ix & 15) * dx, ey = ty + (sy > 0 ? 15 - (iy & 15) : iy & 15) * dy, ez = tz + (sz > 0 ? 15 - (iz & 15) : iz & 15) * dz, e = Math.min(ex, Math.min(ey, ez)) - 1e-3f;
                if (e > tx) {
                    int k = (int) ((e - tx) / dx) + 1;
                    ix += k * sx;
                    tx += k * dx;
                }
                if (e > ty) {
                    int k = (int) ((e - ty) / dy) + 1;
                    iy += k * sy;
                    ty += k * dy;
                }
                if (e > tz) {
                    int k = (int) ((e - tz) / dz) + 1;
                    iz += k * sz;
                    tz += k * dz;
                }
                continue;
            }
            int c = s[ix & 15 | (iz & 15) << 4 | (iy & 15) << 8];
            if (c == 0) continue;
            int stops = STOPS[c & 255];
            if (stops == 1) {
                if ((c & 0xFF00) == 0 || stops(Form.of(c & 0xFFFF).boxes, x0 + .5 - ix, y0 + .5 - iy, z0 + .5 - iz, way)) return 0;
            } else if (stops == 2 && (left *= .62f) < .04f) return 0;
        }
        return left;
    }

    /** Lights everything between these corners, and as far round them as light travels. */
    public static void bake(final Volume v, final int x0, final int z0, final int x1, final int z1) {
        final ThreadLocal<boolean[]> room = ThreadLocal.withInitial(() -> new boolean[18 * 18 * 18]);
        IntStream.range(0, Volume.S * Volume.S).parallel().forEach(col -> {
            int cx = col % Volume.S * 16, cz = col / Volume.S * 16;
            if (cx + 15 < x0 || cx > x1 || cz + 15 < z0 || cz > z1) return;
            boolean[] near = room.get();
            for (int sy = 0; sy < Volume.H; sy++) {
                if (!beside(v, cx, sy * 16, cz, near)) continue;
                short[] s = v.cells[Volume.section(cx, sy * 16, cz)];
                int[] out = null;
                for (int k = 0; k < 4096; k++) {
                    int c = s == null ? 0 : s[k] & 0xFFFF;
                    if (c >> 8 == 0 && STOPS[c] == 1 || !near[(k & 15) + 1 + 18 * ((k >> 4 & 15) + 1 + 18 * ((k >> 8) + 1))] && !(c != 0 && small(c))) continue;
                    int x = cx + (k & 15), z = cz + (k >> 4 & 15), y = sy * 16 + (k >> 8);
                    if (out == null) {
                        out = new int[4096];
                        java.util.Arrays.fill(out, 0xF000FF);
                    }
                    float sky = 0;
                    // Far enough to find the roof of the tallest hall, or it would be lit as if it had none
                    for (float[] w : SKY) sky += quick(v.cells, x, y, z, w, 90);
                    // Sky goes in steps of two and morning in steps of five: they are smoothed between cells when drawn, and pack far smaller
                    int open = Math.round(7.5f * sky / SKY.length) * 2;
                    out[k] = Math.round(15 * quick(v.cells, x, y, z, EVENING, 420)) | Math.min(15, open) << 4 | Math.round(3 * quick(v.cells, x, y, z, MORNING, 300)) * 5 << 20;
                }
                if (out != null) v.lights[Volume.section(cx, sy * 16, cz)] = out;
            }
        });
        glow(v, x0, z0, x1, z1);
    }

    private static boolean small(int c) {
        Vox.Look l = Vox.of(c).look;
        return l == Vox.Look.PLANT || l == Vox.Look.FLAT || l == Vox.Look.CLING;
    }

    /** Fills in which cells of a section, with a rim of one, have anything in them or in the 26 round them. False if none has. */
    private static boolean beside(Volume v, int cx, int cy, int cz, boolean[] near) {
        boolean any = false;
        for (int dy = -1; dy <= 1 && !any; dy++)
            for (int dz = -1; dz <= 1 && !any; dz++)
                for (int dx = -1; dx <= 1; dx++) {
                    int x = cx + dx * 16, y = cy + dy * 16, z = cz + dz * 16;
                    if (Volume.inside(x, y, z) && v.cells[Volume.section(x, y, z)] != null) any = true;
                }
        if (!any) return false;
        java.util.Arrays.fill(near, false);
        any = false;
        for (int y = -1; y <= 16; y++)
            for (int z = -1; z <= 16; z++)
                for (int x = -1; x <= 16; x++) {
                    int c = v.cell(cx + x, cy + y, cz + z);
                    if (c == 0) continue;
                    any = true;
                    // A plant is lit by its own cell only
                    near[x + 1 + 18 * (z + 1 + 18 * (y + 1))] = !small(c);
                }
        if (!any) return false;
        for (int step = 1; step <= 324; step *= 18) {
            // Each way in turn, spreading by one to both sides
            for (int a = 0; a < near.length; a++) {
                int along = a / step % 18;
                if (along != 0) continue;
                boolean last = false, here = near[a];
                for (int i = 0; i < 18; i++) {
                    boolean next = i < 17 && near[a + (i + 1) * step];
                    near[a + i * step] = last | here | next;
                    last = here;
                    here = next;
                }
            }
        }
        return true;
    }

    /** Lamps and fires. Light from each goes round corners and gets weaker a step at a time. */
    private static void glow(Volume v, int x0, int z0, int x1, int z1) {
        final int[] queue = new int[40000];
        for (int cz = Math.max(0, z0 - 16); cz <= Math.min(Land.SIZE - 1, z1 + 16); cz++)
            for (int cx = Math.max(0, x0 - 16); cx <= Math.min(Land.SIZE - 1, x1 + 16); cx++)
                for (int cy = 0; cy < Land.HEIGHT; cy++) {
                    if (v.cells[Volume.section(cx, cy, cz)] == null) {
                        cy |= 15;
                        continue;
                    }
                    Vox g = v.vox(cx, cy, cz);
                    if (g.red + g.green + g.blue == 0) continue;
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
