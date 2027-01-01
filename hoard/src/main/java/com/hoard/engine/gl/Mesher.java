package com.hoard.engine.gl;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

import org.lwjgl.BufferUtils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Turns a column of the land, 16 x 16 cells and as high as it is, into corners for the card. Works on any thread, one piece at a time. */
final class Mesher {
    /**
     * Bytes a corner: place 3 x i16 in 1/64 of a cell, which side it is on and what sort of thing 2 x u8; tile 2 x i16 in sixteenths;
     * layer and spring layer 2 x u16; evening sun, sky, how open the corner is, how far the wind moves it 4 x u8; red green blue of
     * the lamps, morning sun 4 x u8.
     */
    static final int STRIDE = 24;
    static final String[] ATTRIBUTES = {"aAt", "aKind", "aTile", "aLayer", "aLight", "aGlow"};
    /** What sort of thing: nothing special, a plant that sinks away in the distance, a leaf card that only the rich look draws. Shining kinds add 4 for each step. */
    static final int PLAIN = 0, PLANT = 1, BUSH = 2, LEAF = 3;
    static final int[][] WAY = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    /** Deeper than this the bottom cannot be seen. */
    private static final int MURKY = 11;

    static final class Made {
        ByteBuffer data;
        /** Corners of each: hides what is behind it, cut out, leaf cards. */
        final int[] many = new int[3];
        /** Lowest and highest cell with anything in it. */
        int low, high;
    }

    private static final class Pen {
        ByteBuffer b = ByteBuffer.allocate(1 << 15).order(ByteOrder.nativeOrder());

        void room() {
            if (b.remaining() < STRIDE * 4) {
                ByteBuffer n = ByteBuffer.allocate(b.capacity() * 2).order(ByteOrder.nativeOrder());
                b.flip();
                n.put(b);
                b = n;
            }
        }

        void corner(float x, float y, float z, int face, int kind, int u, int v, int layer, int spring, float[] l, float open, float sway) {
            b.putShort((short) Math.round(x * 64)).putShort((short) Math.round(y * 64)).putShort((short) Math.round(z * 64)).put((byte) face).put((byte) kind);
            b.putShort((short) u).putShort((short) v).putShort((short) layer).putShort((short) spring);
            b.put(b(l[0])).put(b(l[1])).put(b(open)).put(b(sway)).put(b(l[2])).put(b(l[3])).put(b(l[4])).put(b(l[5]));
        }

        private static byte b(float f) {
            return (byte) Math.max(0, Math.min(255, (int) (f * 255 + .5f)));
        }
    }

    private static final int[] SHINE = new int[256];
    private static final boolean[] HIDES = new boolean[256], LEAFY = new boolean[256], EARTH = new boolean[256];

    static {
        for (Vox v : Vox.values()) {
            SHINE[v.ordinal()] = Math.min(15, Math.max(v.red, Math.max(v.green, v.blue)));
            EARTH[v.ordinal()] = v.ordinal() >= Vox.GRASS.ordinal() && v.ordinal() <= Vox.CHALK.ordinal();
            HIDES[v.ordinal()] = v.look == Vox.Look.SOLID;
            LEAFY[v.ordinal()] = v.look == Vox.Look.LEAF;
        }
    }

    private final Tiles tiles;
    private final LandFile.Grid grid;
    /** The sections of this column and the eight round it, fetched when first asked for. */
    private final short[][] cells;
    private final int[][] lights;
    private final int sx, sz, ox, oz, high;
    private final Pen[] pens = {new Pen(), new Pen(), new Pen()};
    private final float[] lit = new float[6];
    /** The lowest solid cell of each column, two wider than the piece: nobody sees the underside of the country. */
    private final int[] floor = new int[18 * 18];
    private int low = Integer.MAX_VALUE, top = -1;

    private Mesher(LandFile.Grid grid, Tiles tiles, int sx, int sz) {
        this.grid = grid;
        this.tiles = tiles;
        this.sx = sx;
        this.sz = sz;
        high = grid.high * 16;
        // In cells, from the country's own corner, so that patterns run on from one piece to the next.
        ox = sx * 16 + grid.origin / grid.cell;
        oz = sz * 16 + grid.origin / grid.cell;
        cells = new short[9 * grid.high][];
        lights = new int[9 * grid.high][];
    }

    static Made make(LandFile.Grid grid, Tiles tiles, int sx, int sz) {
        Mesher m = new Mesher(grid, tiles, sx, sz);
        if (grid.cell == 1) m.fine();
        else m.coarse();
        return m.made();
    }

    private Made made() {
        Made m = new Made();
        int all = 0;
        for (Pen p : pens) all += p.b.position();
        m.data = BufferUtils.createByteBuffer(all);
        for (int i = 0; i < 3; i++) {
            m.many[i] = pens[i].b.position() / STRIDE;
            pens[i].b.flip();
            m.data.put(pens[i].b);
        }
        m.data.flip();
        m.low = low;
        m.high = top;
        return m;
    }

    // ---- x and z here run from -16 to 31

    private int cell(int x, int y, int z) {
        if (y < 0 || y >= high) return 0;
        int i = (x + 16 >> 4) + 3 * ((z + 16 >> 4) + 3 * (y >> 4));
        short[] c = cells[i];
        if (c == null) c = cells[i] = grid.cells(sx + (x >> 4), y >> 4, sz + (z >> 4));
        return c[x & 15 | (z & 15) << 4 | (y & 15) << 8] & 0xFFFF;
    }

    private int light(int x, int y, int z) {
        if (y < 0 || y >= high) return 0xF000FF;
        int i = (x + 16 >> 4) + 3 * ((z + 16 >> 4) + 3 * (y >> 4));
        int[] c = lights[i];
        if (c == null) c = lights[i] = grid.lights(sx + (x >> 4), y >> 4, sz + (z >> 4));
        return c[x & 15 | (z & 15) << 4 | (y & 15) << 8];
    }

    private static boolean hides(int cell) {
        return cell != 0 && cell >> 8 == 0 && HIDES[cell & 255];
    }

    /** Whether any of its sides looks out into the open, as in the face of a cliff. */
    private boolean bare(int x, int y, int z) {
        for (int f = 2; f < 6; f++) {
            int nx = x + WAY[f][0], nz = z + WAY[f][2];
            if (y >= floor[(nz + 1) * 18 + nx + 1] && !hides(cell(nx, y, nz))) return true;
        }
        return false;
    }

    /** @param any whether leaves will do for ground, as they do in the hills beyond the edge */
    private void floors(boolean any) {
        for (int z = -1; z < 17; z++)
            for (int x = -1; x < 17; x++) {
                int y = 0;
                while (y < high && (any ? cell(x, y, z) == 0 : !HIDES[cell(x, y, z) & 255])) y++;
                floor[(z + 1) * 18 + x + 1] = y;
            }
    }

    private void seen(int y) {
        low = Math.min(low, y);
        top = Math.max(top, y);
    }

    // ---- block for block

    private void fine() {
        floors(false);
        for (int sy = 0; sy < grid.high; sy++) {
            if (!grid.any(sx, sy, sz)) continue;
            for (int k = 0; k < 4096; k++) {
                int x = k & 15, z = k >> 4 & 15, y = sy * 16 + (k >> 8), cell = cell(x, y, z);
                if (cell == 0) continue;
                Vox v = Vox.of(cell);
                switch (v.look) {
                    case PLANT: plant(v, x, y, z); break;
                    case FLAT:
                    case CLING: card(v, x, y, z); break;
                    case LEAF:
                        if (cell >> 8 == 0) {
                            leaf(v, x, y, z);
                            break;
                        }
                    case SOLID: boxes(v, cell, x, y, z); break;
                    default: continue;
                }
                seen(y);
            }
        }
    }

    private void boxes(Vox v, int cell, int x, int y, int z) {
        Pen pen = pens[v.look == Vox.Look.SOLID ? 0 : 1];
        int[] b = Form.of(cell).boxes;
        for (int i = 0; i < b.length; i += 6)
            for (int f = 0; f < 6; f++) {
                boolean edge = f == 0 ? b[i + 4] == 8 : f == 1 ? b[i + 1] == 0 : f == 2 ? b[i + 2] == 0 : f == 3 ? b[i + 5] == 8 : f == 4 ? b[i] == 0 : b[i + 3] == 8;
                int nx = x + WAY[f][0], ny = y + WAY[f][1], nz = z + WAY[f][2], next = cell(nx, ny, nz);
                if (edge) {
                    if (hides(next)) {
                        // Where one piece meets another of a different size there may be a step between them: the side goes on down behind it.
                        if (cell >> 8 != 0 || f < 2 || (nx & ~15 | nz & ~15) == 0 || hides(cell(x, y + 1, z)) && !bare(x, y, z)) continue;
                    } else {
                        int axis = f < 2 ? 1 : f < 4 ? 2 : 0;
                        if (next == cell && b[i + axis] == 0 && b[i + axis + 3] == 8) continue;
                        if (f == 1 && y <= floor[(z + 1) * 18 + x + 1]) continue;
                        if (f > 1 && y < floor[(nz + 1) * 18 + nx + 1]) continue;
                        if (Vox.of(next).look == Vox.Look.WATER && deep(nx, ny, nz)) continue;
                    }
                }
                face(pen, v, x, y, z, b, i, f, edge);
            }
    }

    private boolean deep(int x, int y, int z) {
        return Vox.of(cell(x, y + MURKY, z)).look == Vox.Look.WATER;
    }

    private void face(Pen pen, Vox v, int x, int y, int z, int[] b, int i, int f, boolean edge) {
        int kind = v.ordinal(), layer = tiles.layer(kind, f, false, ox + x, y, oz + z), spring = tiles.layer(kind, f, true, ox + x, y, oz + z), what = (LEAFY[kind] ? LEAF : PLAIN) | SHINE[kind] << 2;
        int x0 = b[i], y0 = b[i + 1], z0 = b[i + 2], x1 = b[i + 3], y1 = b[i + 4], z1 = b[i + 5];
        // Half a step of turf has its grass at its own top, and not the earth that lies deeper down.
        int high = EARTH[kind] && y0 == 0 ? y1 : 8;
        pen.room();
        for (int c = 0; c < 4; c++) {
            // Top left, bottom left, bottom right, top right, as seen from outside.
            boolean left = c < 2, up = c == 0 || c == 3;
            int bx, by, bz, u, w;
            switch (f) {
                case 0: bx = left ? x0 : x1; by = y1; bz = up ? z0 : z1; u = bx; w = bz; break;
                case 1: bx = left ? x0 : x1; by = y0; bz = up ? z1 : z0; u = bx; w = 8 - bz; break;
                case 2: bx = left ? x1 : x0; by = up ? y1 : y0; bz = z0; u = 8 - bx; w = high - by; break;
                case 3: bx = left ? x0 : x1; by = up ? y1 : y0; bz = z1; u = bx; w = high - by; break;
                case 4: bx = x0; by = up ? y1 : y0; bz = left ? z0 : z1; u = bz; w = high - by; break;
                default: bx = x1; by = up ? y1 : y0; bz = left ? z1 : z0; u = 8 - bz; w = high - by;
            }
            float open = corner(x, y, z, bx, by, bz, f, edge);
            pen.corner(x + bx / 8f, y + by / 8f, z + bz / 8f, f, what, u * 2, w * 2, layer, spring, lit, open, v.sway);
        }
    }

    /** What reaches one corner of a face: the four cells that meet there, on the side it looks out of. Into lit; how open the corner is comes back. */
    private float corner(int x, int y, int z, int bx, int by, int bz, int f, boolean edge) {
        int nx = edge ? WAY[f][0] : 0, ny = edge ? WAY[f][1] : 0, nz = edge ? WAY[f][2] : 0;
        int a = bx >= 4 ? 1 : -1, b = by >= 4 ? 1 : -1, c = bz >= 4 ? 1 : -1;
        int sun = 0, sky = 0, r = 0, g = 0, bl = 0, m = 0, open = 0;
        for (int i = 0; i < 4; i++) {
            int p = i & 1, q = i >> 1, dx = nx, dy = ny, dz = nz;
            if (f < 2) {
                dx += p * a;
                dz += q * c;
            } else if (f < 4) {
                dx += p * a;
                dy += q * b;
            } else {
                dz += p * c;
                dy += q * b;
            }
            if (hides(cell(x + dx, y + dy, z + dz))) continue;
            int l = light(x + dx, y + dy, z + dz);
            sun += l & 15;
            sky += l >> 4 & 15;
            r += l >> 8 & 15;
            g += l >> 12 & 15;
            bl += l >> 16 & 15;
            m += l >> 20 & 15;
            open++;
        }
        float k = open == 0 ? 0 : 1 / (15f * open);
        lit[0] = sun * k;
        lit[1] = sky * k;
        lit[2] = r * k;
        lit[3] = g * k;
        lit[4] = bl * k;
        lit[5] = m * k;
        return open == 0 ? .3f : .3f + .7f * open / 4;
    }

    private void lit(int l) {
        lit[0] = (l & 15) / 15f;
        lit[1] = (l >> 4 & 15) / 15f;
        lit[2] = (l >> 8 & 15) / 15f;
        lit[3] = (l >> 12 & 15) / 15f;
        lit[4] = (l >> 16 & 15) / 15f;
        lit[5] = (l >> 20 & 15) / 15f;
    }

    private static final int[] WHOLE = {0, 0, 0, 8, 8, 8};

    private static boolean full(int cell) {
        return cell != 0 && cell >> 8 == 0 && (HIDES[cell & 255] || LEAFY[cell & 255]);
    }

    /** Whether air gets to it from any side. */
    private boolean outside(int x, int y, int z) {
        for (int[] w : WAY) if (!full(cell(x + w[0], y + w[1], z + w[2]))) return true;
        return false;
    }

    private void leaf(Vox v, int x, int y, int z) {
        boolean out = outside(x, y, z);
        for (int f = 0; f < 6; f++) {
            int nx = x + WAY[f][0], ny = y + WAY[f][1], nz = z + WAY[f][2], next = cell(nx, ny, nz);
            if (hides(next)) continue;
            // Between two of them one face is enough, seen from both sides; and deep inside, none.
            if (next >> 8 == 0 && LEAFY[next & 255] && ((f & 1) == (f < 2 ? 1 : 0) || !out && !outside(nx, ny, nz))) continue;
            face(pens[1], v, x, y, z, WHOLE, 0, f, true);
        }
        if (!out || v.sway == 0) return;
        // A second, ragged skin just outside each face, one pixel bigger all round: the block stays a block, and its edge comes loose.
        for (int f = 0; f < 6; f++) if (cell(x + WAY[f][0], y + WAY[f][1], z + WAY[f][2]) == 0) skin(v, x, y, z, f);
    }

    private void skin(Vox v, int x, int y, int z, int f) {
        int kind = v.ordinal(), layer = tiles.layer(kind, f, false, ox + x, y, oz + z), spring = tiles.layer(kind, f, true, ox + x, y, oz + z);
        pens[2].room();
        for (int c = 0; c < 4; c++) {
            boolean left = c < 2, up = c == 0 || c == 3;
            int dx, dy, dz;
            switch (f) {
                case 0: dx = left ? 0 : 1; dy = 1; dz = up ? 0 : 1; break;
                case 1: dx = left ? 0 : 1; dy = 0; dz = up ? 1 : 0; break;
                case 2: dx = left ? 1 : 0; dy = up ? 1 : 0; dz = 0; break;
                case 3: dx = left ? 0 : 1; dy = up ? 1 : 0; dz = 1; break;
                case 4: dx = 0; dy = up ? 1 : 0; dz = left ? 0 : 1; break;
                default: dx = 1; dy = up ? 1 : 0; dz = left ? 1 : 0;
            }
            float open = corner(x, y, z, dx * 8, dy * 8, dz * 8, f, true);
            pens[2].corner(x + dx * 1.125f - .0625f, y + dy * 1.125f - .0625f, z + dz * 1.125f - .0625f, f, BUSH, left ? -1 : 17, up ? -1 : 17, layer, spring, lit, open, v.sway);
        }
    }

    /** Leaves lying about, and ivy on whatever it is beside. */
    private void card(Vox v, int x, int y, int z) {
        boolean flat = v.look == Vox.Look.FLAT;
        int kind = v.ordinal(), turn = Noise.hash(ox + x, y, oz + z) & 3, layer = tiles.layer(kind, 2, false, ox + x, y, oz + z), spring = tiles.layer(kind, 2, true, ox + x, y, oz + z);
        lit(light(x, y, z));
        for (int f = flat ? 1 : 0; f < (flat ? 2 : 6); f++) {
            if (!flat && (f == 1 || !hides(cell(x + WAY[f][0], y + WAY[f][1], z + WAY[f][2])))) continue;
            pens[1].room();
            for (int c = 0; c < 4; c++) {
                float p = c < 2 ? 0 : 1, q = c == 0 || c == 3 ? 1 : 0, e = 1 / 32f;
                float ax = f < 2 ? p : f == 4 ? e : f == 5 ? 1 - e : p, ay = f == 0 ? 1 - e : f == 1 ? e : q, az = f < 2 ? 1 - q : f == 2 ? e : f == 3 ? 1 - e : p;
                float u = p, w = 1 - q;
                if (f == 1) for (int k = 0; k < turn; k++) {
                    float s = u;
                    u = 1 - w;
                    w = s;
                }
                // It looks the other way from what it lies on.
                pens[1].corner(x + ax, y + ay, z + az, f == 0 ? 1 : f == 1 ? 0 : f ^ 1, flat ? PLANT : PLAIN, (int) (u * 16), (int) (w * 16), layer, spring, lit, .95f, f < 2 ? 0 : v.sway * .3f);
            }
        }
    }

    private void plant(Vox v, int x, int y, int z) {
        // The same place all the way up, or a tall one would come apart.
        int h = Noise.hash(ox + x, 0, oz + z), kind = v.ordinal(), up = y + 1, down = y - 1;
        while (Vox.of(cell(x, down, z)).look == Vox.Look.PLANT) down--;
        while (Vox.of(cell(x, up, z)).look == Vox.Look.PLANT) up++;
        boolean hangs = !Vox.of(cell(x, down, z)).solid && cell(x, up, z) != 0;
        Vox under = Vox.of(cell(x, y - 1, z)), over = Vox.of(cell(x, y + 1, z));
        float head = v.sway, foot = under.look == Vox.Look.PLANT ? under.sway : 0;
        if (hangs) {
            foot = v.sway;
            head = over.look == Vox.Look.PLANT ? over.sway : 0;
        }
        float mx = x + .5f + ((h & 15) - 7.5f) / 50, mz = z + .5f + ((h >> 4 & 15) - 7.5f) / 50, d = .45f;
        // On a slab or a layer it stands lower.
        int on = cell(x, y - 1, z), sink = 8;
        if (!hangs && on >> 8 != 0 && HIDES[on & 255]) {
            sink = 0;
            int[] b = Form.of(on).boxes;
            for (int i = 0; i < b.length; i += 6) sink = Math.max(sink, b[i + 4]);
        }
        float y0 = y - (8 - sink) / 8f;
        int layer = tiles.layer(kind, 2, false, ox + x, y, oz + z), spring = tiles.layer(kind, 2, true, ox + x, y, oz + z), what = PLANT | SHINE[kind] << 2;
        lit(light(x, y, z));
        for (int i = 0; i < 2; i++) {
            float az = i == 0 ? -d : d;
            pens[1].room();
            for (int c = 0; c < 4; c++) {
                boolean left = c < 2, high = c == 0 || c == 3;
                float s = left ? 1 : -1;
                pens[1].corner(mx - d * s, y0 + (high ? 1 : 0), mz + az * s, 6, what, left ? 0 : 16, high ? 0 : 16, layer, spring, lit, high || hangs || under.look == Vox.Look.PLANT ? 1 : .62f, high ? head : foot);
            }
        }
    }

    // ---- bigger cells: solid, or a layer so deep, and nothing else

    /** How full a cell is, in eighths from the bottom. */
    private static int depth(int cell) {
        return cell == 0 || thin(cell) ? 0 : Form.of(cell).boxes[4];
    }

    private static boolean thin(int cell) {
        return cell >> 8 == Form.PILLAR.ordinal() || cell >> 8 == Form.POST.ordinal();
    }

    private void coarse() {
        floors(true);
        for (int sy = 0; sy < grid.high; sy++) {
            if (!grid.any(sx, sy, sz)) continue;
            for (int k = 0; k < 4096; k++) {
                int x = k & 15, z = k >> 4 & 15, y = sy * 16 + (k >> 8), cell = cell(x, y, z);
                if (cell == 0) continue;
                if (thin(cell)) {
                    int[] b = Form.of(cell).boxes;
                    int l = light(x, y, z);
                    lit(l == 0xFFFFFF ? 0x80 : l);
                    for (int f = 2; f < 6; f++) post(cell & 255, x, y, z, b[0], b[3], f);
                    seen(y);
                    continue;
                }
                int d = depth(cell);
                boolean open = d < 8 || cell(x, y + 1, z) == 0;
                boolean any = open;
                if (open) far(cell, x, y, z, 0, 0, d);
                if (cell(x, y - 1, z) == 0 && y > floor[(z + 1) * 18 + x + 1]) {
                    far(cell, x, y, z, 1, 0, d);
                    any = true;
                }
                for (int f = 2; f < 6; f++) {
                    int nx = x + WAY[f][0], nz = z + WAY[f][2], n = depth(cell(nx, y, nz));
                    if (n < d) {
                        if (n == 0 && y < floor[(nz + 1) * 18 + nx + 1]) continue;
                        far(cell, x, y, z, f, n, d);
                        any = true;
                    } else if ((nx & ~15 | nz & ~15) != 0) {
                        if (open) far(cell, x, y, z, f, d - 8, d);
                        else if (bare(x, y, z)) far(cell, x, y, z, f, 0, d);
                    }
                }
                if (any) seen(y);
            }
        }
    }

    private void post(int kind, int x, int y, int z, int from, int to, int f) {
        int layer = tiles.layer(kind, f, false, ox + x, y, oz + z), spring = tiles.layer(kind, f, true, ox + x, y, oz + z);
        pens[0].room();
        for (int c = 0; c < 4; c++) {
            boolean left = c < 2, up = c == 0 || c == 3;
            int bx = f == 2 ? left ? to : from : f == 3 ? left ? from : to : f == 4 ? from : to, bz = f == 2 ? from : f == 3 ? to : f == 4 == left ? from : to;
            pens[0].corner(x + bx / 8f, y + (up ? 1 : 0), z + bz / 8f, f, 0, left ? 0 : 16, up ? 0 : 16, layer, spring, lit, 1, 0);
        }
    }

    private void far(int cell, int x, int y, int z, int f, int from, int to) {
        int kind = cell & 255, layer = tiles.layer(kind, f, false, ox + x, y, oz + z), spring = tiles.layer(kind, f, true, ox + x, y, oz + z);
        Pen pen = pens[0];
        pen.room();
        for (int c = 0; c < 4; c++) {
            boolean left = c < 2, up = c == 0 || c == 3;
            int bx, by, bz, u, w;
            switch (f) {
                case 0: bx = left ? 0 : 8; by = to; bz = up ? 0 : 8; u = bx; w = bz; break;
                case 1: bx = left ? 0 : 8; by = 0; bz = up ? 8 : 0; u = bx; w = 8 - bz; break;
                case 2: bx = left ? 8 : 0; by = up ? to : from; bz = 0; u = 8 - bx; w = to - by; break;
                case 3: bx = left ? 0 : 8; by = up ? to : from; bz = 8; u = bx; w = to - by; break;
                case 4: bx = 0; by = up ? to : from; bz = left ? 0 : 8; u = bz; w = to - by; break;
                default: bx = 8; by = up ? to : from; bz = left ? 8 : 0; u = 8 - bz; w = to - by;
            }
            int ny = f == 0 ? (to < 8 ? 0 : 1) : f == 1 ? -1 : 0, nx = WAY[f][0], nz = WAY[f][2], a = bx == 8 ? 1 : -1, e = bz == 8 ? 1 : -1, b = by >= 4 ? 1 : -1;
            float sun = 0, sky = 0, r = 0, g = 0, bl = 0, m = 0;
            int n = 0;
            for (int i = 0; i < 4; i++) {
                int p = i & 1, q = i >> 1, dx = nx, dy = ny, dz = nz;
                if (f < 2) {
                    dx += p * a;
                    dz += q * e;
                } else if (f < 4) {
                    dx += p * a;
                    dy += q * b;
                } else {
                    dz += p * e;
                    dy += q * b;
                }
                int l = light(x + dx, y + dy, z + dz);
                if (l == 0xFFFFFF) continue;
                sun += l & 15;
                sky += l >> 4 & 15;
                r += l >> 8 & 15;
                g += l >> 12 & 15;
                bl += l >> 16 & 15;
                m += l >> 20 & 15;
                n++;
            }
            float k = n == 0 ? 0 : 1 / (15f * n);
            lit[0] = sun * k;
            lit[1] = n == 0 ? .5f : sky * k;
            lit[2] = r * k;
            lit[3] = g * k;
            lit[4] = bl * k;
            lit[5] = m * k;
            pen.corner(x + bx / 8f, y + by / 8f, z + bz / 8f, f, SHINE[kind] << 2, u * 2, w * 2, layer, spring, lit, 1, 0);
        }
    }
}
