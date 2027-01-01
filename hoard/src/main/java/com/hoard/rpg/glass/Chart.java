package com.hoard.rpg.glass;

import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Pic;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Surface;
import com.hoard.engine.land.Terrain;
import com.hoard.engine.land.Vox;

/** The country drawn in ink on vellum, two blocks to a pixel, as far as we have walked. Drawing it takes a moment: do it off to one side. */
public final class Chart {
    public static final int SIZE = Land.SIZE / 2, CELL = 16, ACROSS = Land.SIZE / CELL;
    private final int[] drawn = new int[SIZE * SIZE], bare = new int[SIZE * SIZE];
    /** What there is to see of it. */
    public final Pic pic = new Pic(SIZE, SIZE);
    /** One bit for each sixteen blocks square, for whether we have been near. */
    public final byte[] seen = new byte[ACROSS * ACROSS / 8];
    private boolean stale = true;

    public Chart(LandFile land) {
        Surface s = land.surface;
        int[] high = new int[SIZE * SIZE];
        boolean[] wet = new boolean[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            int g = s.ground(x * 2, z * 2), w = s.water(x * 2, z * 2);
            high[z * SIZE + x] = Math.max(g, w);
            wet[z * SIZE + x] = w > g;
        }
        // How far each bit of water is from the shore, up to nine.
        byte[] shore = new byte[SIZE * SIZE];
        for (int i = 0; i < shore.length; i++) shore[i] = (byte) (wet[i] ? 9 : 0);
        for (int pass = 0; pass < 9; pass++) for (int z = 1; z < SIZE - 1; z++) for (int x = 1; x < SIZE - 1; x++) {
            int i = z * SIZE + x, n = Math.min(Math.min(shore[i - 1], shore[i + 1]), Math.min(shore[i - SIZE], shore[i + SIZE])) + 1;
            if (n < shore[i]) shore[i] = (byte) n;
        }
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            int i = z * SIZE + x;
            float cloud = noise(x / 34f, z / 34f) * .6f + noise(x / 9f, z / 9f) * .25f + hash(x, z, 1) * .15f;
            int paper = Inks.mix(0xFFD6BD8D, 0xFFEAD6A8, Math.round(cloud * 5) / 5f);
            bare[i] = paper;
            int kind = s.kind(x * 2, z * 2);
            int c = paper;
            if (wet[i]) {
                c = Inks.mix(paper, 0xFF5E8A96, .46f);
                int d = shore[i];
                if (d == 1) c = 0xFF3C3430;
                else if (d == 3 && hash(x / 3, z / 3, 4) > .12f) c = Inks.mix(c, 0xFF3C4440, .55f);
                else if (d == 6 && hash(x / 4, z / 4, 5) > .45f) c = Inks.mix(c, 0xFF3C4440, .4f);
                else if (d >= 9 && z % 9 == (int) (hash(x / 11, z / 9, 6) * 9) && hash(x / 11, z / 9, 7) > .72f) c = Inks.mix(c, 0xFF3C4440, .35f);
            } else {
                // One wash runs into the next, and not along a ruler.
                int lean = s.kind(Math.max(0, Math.min(Land.SIZE - 1, x * 2 + (int) (noise(x / 15f, z / 15f) * 44 - 22))), Math.max(0, Math.min(Land.SIZE - 1, z * 2 + (int) (noise(x / 15f + 40, z / 15f) * 44 - 22))));
                int wash = lean == Terrain.RUSTWOOD ? 0xFFC98A4A : lean == Terrain.SALLOWS ? 0xFF9A9A6A : lean == Terrain.COLD ? 0xFFF4F0E4 : lean == Terrain.WESTERING ? 0xFFE8C27C : lean == Terrain.DOWNS ? 0xFFC6B47A : 0xFFC8C080;
                c = Inks.mix(paper, wash, .30f + .16f * cloud);
                int a = at(high, x - 1, z - 1), b = at(high, x + 1, z + 1), slope = b - a;
                int steep = Math.max(Math.abs(at(high, x + 1, z) - at(high, x - 1, z)), Math.abs(at(high, x, z + 1) - at(high, x, z - 1)));
                // The light comes from the top left; what faces away from it is hatched, more closely the steeper it is.
                if (steep >= 9) c = (x * 3 + z) % 4 < 2 ? 0xFF4A3830 : Inks.mix(c, 0xFF4A3830, .5f);
                else if (slope <= -3) {
                    if ((x + z) % (slope <= -6 ? 2 : 3) == 0) c = Inks.mix(c, 0xFF5A4030, .62f);
                } else if (slope <= -1 && (x + z) % 5 == 0 && hash(x / 2, z / 2, 9) > .4f) c = Inks.mix(c, 0xFF6A4E38, .4f);
                else if (slope >= 4) c = Inks.mix(c, 0xFFFFF4D4, .35f);
            }
            drawn[i] = c;
        }
        // Roads, and roofs.
        boolean[] way = new boolean[SIZE * SIZE], may = new boolean[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            int road = 0, loose = 0, roof = 0, red = 0;
            for (int k = 0; k < 4; k++) {
                int bx = x * 2 + (k & 1), bz = z * 2 + (k >> 1), y = s.ground(bx, bz);
                String n = Vox.of(land.cell(bx, y, bz)).name();
                // In the Cold it is shingle, which is also the bed of every water there; over the Sallows and over rivers it is boards.
                if (n.equals("PATH") || n.equals("RUT") || n.equals("PLANK") || n.equals("SHINGLE") && !wet[z * SIZE + x] && s.kind(bx, bz) == Terrain.COLD) road++;
                else if (n.equals("GRAVEL") || n.equals("LITTER") || n.equals("SNOW")) loose++;
                else if (n.startsWith("ROOF")) red++;
                else if (n.startsWith("SLATES") || n.startsWith("SHAKE") || n.startsWith("THATCH")) roof++;
            }
            int i = z * SIZE + x;
            if (red > 1) drawn[i] = 0xFF8E3A2A;
            else if (roof > 1) drawn[i] = 0xFF5A4038;
            else if (road > 1) way[i] = true;
            else may[i] = road + loose > 1 && !wet[i];
        }
        // Here and there leaves, gravel or snow lie across a road. It goes on under them.
        for (int pass = 0; pass < 2; pass++) {
            boolean[] was = way.clone();
            for (int z = 3; z < SIZE - 3; z++) for (int x = 3; x < SIZE - 3; x++) {
                int i = z * SIZE + x;
                if (may[i] && !was[i] && (between(was, i, 1) || between(was, i, SIZE) || between(was, i, SIZE + 1) || between(was, i, SIZE - 1))) way[i] = true;
            }
        }
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) if (way[z * SIZE + x]) drawn[z * SIZE + x] = Inks.mix(0xFF9A6A40, 0xFFC09058, hash(x, z, 12));
        rim(0xFF8E3A2A, 0xFF5A4038);
        // Woods, one tree at a time, from the back to the front.
        for (int gz = 0; gz < SIZE / 5; gz++) for (int gx = 0; gx < SIZE / 5; gx++) {
            int x = gx * 5 + (int) (hash(gx, gz, 20) * 4), z = gz * 5 + (int) (hash(gx, gz, 21) * 4);
            if (x < 4 || z < 6 || x > SIZE - 5 || z > SIZE - 5 || !leaf(land, s, x * 2, z * 2)) continue;
            tree(x, z, s.kind(x * 2, z * 2), hash(gx, gz, 22));
        }
        // The Rustwood once more, for when it is not rust any longer.
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            int i = z * SIZE + x, c = drawn[i], r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            boolean warm = s.kind(x * 2, z * 2) == Terrain.RUSTWOOD && r > 120 && r > g + 14 && !wet[i];
            green[i] = !warm ? c : 0xFF000000 | (r > 196 ? r * 7 / 8 : r * 5 / 8 + b / 5) << 16 | Math.min(255, r > 196 ? r * 3 / 8 + g * 5 / 8 : r * 3 / 5 + g * 2 / 5) << 8 | b;
        }
        System.arraycopy(bare, 0, pic.px, 0, bare.length);
    }

    /** Whether there is some of it within three on either side, that way and the opposite way. */
    private static boolean between(boolean[] a, int i, int by) {
        return (a[i - by] || a[i - 2 * by] || a[i - 3 * by]) && (a[i + by] || a[i + 2 * by] || a[i + 3 * by]);
    }

    private void rim(int... roofs) {
        int[] was = drawn.clone();
        for (int z = 1; z < SIZE - 1; z++) for (int x = 1; x < SIZE - 1; x++) for (int r : roofs) {
            int i = z * SIZE + x;
            if (was[i] == r && (was[i + 1] != r || was[i + SIZE] != r)) drawn[i] = 0xFF2A1A1C;
            else if (was[i] == r && (was[i - SIZE] != r)) drawn[i] = Inks.mix(r, 0xFFF0C090, .35f);
        }
    }

    private static boolean leaf(LandFile land, Surface s, int x, int z) {
        int g = s.ground(x, z);
        for (int y = g + 3; y < Math.min(Land.HEIGHT, g + 46); y += 1) if (Vox.of(land.cell(x, y, z)).look == Vox.Look.LEAF) return true;
        return false;
    }

    private void tree(int x, int z, int kind, float r) {
        int ink = 0xFF3A2622;
        boolean pine = kind == Terrain.COLD || kind == Terrain.WESTERING && r > .5f;
        int fill = kind == Terrain.RUSTWOOD ? r > .66f ? 0xFFC0692E : r > .33f ? 0xFFB4542C : 0xFFCC8A3A : kind == Terrain.COLD ? 0xFF6E7A68 : kind == Terrain.SALLOWS ? 0xFF7E8250 : 0xFF8E9450;
        int light = Inks.mix(fill, 0xFFFFE8B0, .4f);
        String[] rows = pine ? new String[]{"..k..", ".klk.", ".kfk.", "klffk", "kffdk", "..k.."} : new String[]{".kkk.", "klffk", "klffk", "kffdk", ".kkk.", "..k.."};
        for (int v = 0; v < rows.length; v++) for (int u = 0; u < 5; u++) {
            char c = rows[v].charAt(u);
            if (c != '.') drawn[(z - 5 + v) * SIZE + x - 2 + u] = c == 'k' ? ink : c == 'l' ? light : c == 'd' ? Inks.mix(fill, ink, .35f) : fill;
        }
    }

    private static int at(int[] a, int x, int z) {
        return a[Math.max(0, Math.min(SIZE - 1, z)) * SIZE + Math.max(0, Math.min(SIZE - 1, x))];
    }

    private static float hash(int x, int z, int s) {
        int h = x * 374761393 + z * 668265263 + s * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536f;
    }

    private static float noise(float x, float z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        float fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        float a = hash(ix, iz, 3), b = hash(ix + 1, iz, 3), c = hash(ix, iz + 1, 3), d = hash(ix + 1, iz + 1, 3);
        return a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz;
    }

    // ---- walking

    public boolean saw(int cx, int cz) {
        return cx >= 0 && cz >= 0 && cx < ACROSS && cz < ACROSS && (seen[(cz * ACROSS + cx) >> 3] >> (cz * ACROSS + cx & 7) & 1) != 0;
    }

    /** We are here, and can see about us. */
    public static boolean walk(byte[] seen, double x, double z, double far) {
        boolean any = false;
        int r = (int) (far / CELL) + 1, mx = (int) Math.floor(x / CELL), mz = (int) Math.floor(z / CELL);
        for (int cz = Math.max(0, mz - r); cz <= Math.min(ACROSS - 1, mz + r); cz++) for (int cx = Math.max(0, mx - r); cx <= Math.min(ACROSS - 1, mx + r); cx++) {
            double dx = cx * CELL + 8 - x, dz = cz * CELL + 8 - z;
            if (dx * dx + dz * dz > far * far) continue;
            int i = cz * ACROSS + cx;
            if ((seen[i >> 3] >> (i & 7) & 1) != 0) continue;
            seen[i >> 3] |= 1 << (i & 7);
            any = true;
        }
        return any;
    }

    /** Where we have trodden, four bytes to a step, in blocks. */
    public byte[] trod = new byte[0];

    /** One more step, if nobody has trodden here before. */
    public static byte[] tread(byte[] trod, double x, double z) {
        int n = trod.length;
        if (n >= 4 * 6000) return trod;
        for (int i = 0; i + 3 < n; i += 4) {
            double dx = ((trod[i] & 255) << 8 | trod[i + 1] & 255) - x, dz = ((trod[i + 2] & 255) << 8 | trod[i + 3] & 255) - z;
            if (dx * dx + dz * dz < 5.5 * 5.5) return trod;
        }
        byte[] b = java.util.Arrays.copyOf(trod, n + 4);
        int ix = Math.max(0, Math.min(Land.SIZE - 1, (int) x)), iz = Math.max(0, Math.min(Land.SIZE - 1, (int) z));
        b[n] = (byte) (ix >> 8);
        b[n + 1] = (byte) ix;
        b[n + 2] = (byte) (iz >> 8);
        b[n + 3] = (byte) iz;
        return b;
    }

    /** Spring has come home, and somebody has been over the wood with another colour. */
    public void green(boolean yes) {
        if (grown == yes) return;
        grown = yes;
        stale = true;
    }

    private boolean grown;
    private final int[] green = new int[SIZE * SIZE];

    public void stale() {
        stale = true;
    }

    /** Shows what we have seen, with a torn, dotted edge where it stops. */
    public Pic shown() {
        if (!stale) return pic;
        stale = false;
        float per = CELL / 2f;
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            float fx = (x + .5f) / per - .5f, fz = (z + .5f) / per - .5f;
            int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
            float u = fx - ix, v = fz - iz;
            float a = (saw(ix, iz) ? 1 - u : 0) + (saw(ix + 1, iz) ? u : 0), b = (saw(ix, iz + 1) ? 1 - u : 0) + (saw(ix + 1, iz + 1) ? u : 0);
            float k = a + (b - a) * v, edge = .28f + .3f * noise(x / 6f, z / 6f) + .3f * hash(x, z, 30);
            int i = z * SIZE + x;
            int rim = Math.min(Math.min(x, z), Math.min(SIZE - 1 - x, SIZE - 1 - z));
            // It is lost at the edges in the leaf it is drawn on.
            pic.px[i] = rim < 12 && hash(x, z, 31) > rim / 12f ? 0 : k > edge ? (grown ? green : drawn)[i] : bare[i];
        }
        // Our own way through it: a dot of thin ink for every few steps, the left foot and the right.
        for (int i = 0; i + 3 < trod.length; i += 4) {
            int x = ((trod[i] & 255) << 8 | trod[i + 1] & 255) / 2, z = ((trod[i + 2] & 255) << 8 | trod[i + 3] & 255) / 2 + (i >> 2 & 1);
            int k = Math.min(SIZE - 1, z) * SIZE + Math.min(SIZE - 1, x);
            for (int j = 0; j < 2 && k + j < pic.px.length; j++) if (pic.px[k + j] != 0) pic.px[k + j] = Inks.mix(pic.px[k + j], 0xFF5A1A20, j == 0 ? .9f : .5f);
        }
        pic.turn++;
        return pic;
    }
}
