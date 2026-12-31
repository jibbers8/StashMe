package com.hoard.engine.land;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * The baked country. It stays packed in memory and is unpacked a section at a time as it is asked for, from any thread. With it come
 * coarser copies of itself for the distance ({@link Coarse}), each reaching further past the edge, and a map of its surface.
 */
public final class LandFile implements Land {
    private static final int MAGIC = 0x484F5233, NO_LIGHT = 0xF000FF;

    /** All cells of one size: 16 x 16 x 16 of them to a section. */
    public static final class Grid {
        /** Blocks to a side of a cell, sections across and up, and where its low corner is (the same west and north). */
        public final int cell, across, high, origin;
        final byte[][] packed;
        private final int kept;
        private final Map<Integer, Part> parts;
        /** The last few asked for, by where they are. Most questions are about the same place as the one before. */
        private final Part[] near = new Part[256];
        private final int[] nearAt = new int[256];

        Grid(int cell, int across, int high, int origin, final int kept) {
            this.cell = cell;
            this.across = across;
            this.high = high;
            this.origin = origin;
            this.kept = kept;
            packed = new byte[across * across * high][];
            java.util.Arrays.fill(nearAt, -1);
            parts = new LinkedHashMap<Integer, Part>(256, .75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Integer, Part> eldest) {
                    return size() > Grid.this.kept;
                }
            };
        }

        private int index(int sx, int sy, int sz) {
            return sx + across * (sz + across * sy);
        }

        private Part part(int i) {
            int slot = (i ^ i >> 8) & 255;
            synchronized (parts) {
                if (nearAt[slot] == i) return near[slot];
                Part p = parts.get(i);
                if (p != null) return keep(slot, i, p);
            }
            // Unpacked outside the lock, so that threads making the picture do not wait for one another. Twice now and then does no harm.
            Part p = packed[i] == null ? EMPTY : unpack(packed[i]);
            synchronized (parts) {
                parts.put(i, p);
                return keep(slot, i, p);
            }
        }

        private Part keep(int slot, int i, Part p) {
            near[slot] = p;
            nearAt[slot] = i;
            return p;
        }

        public boolean inside(int sx, int sy, int sz) {
            return (sx | sy | sz) >= 0 && sx < across && sz < across && sy < high;
        }

        /** Whether there is anything at all in this section. */
        public boolean any(int sx, int sy, int sz) {
            return inside(sx, sy, sz) && packed[index(sx, sy, sz)] != null;
        }

        /** All 4096 cells of a section, y then z then x. Not to be written to. */
        public short[] cells(int sx, int sy, int sz) {
            return inside(sx, sy, sz) ? part(index(sx, sy, sz)).cells : NOTHING;
        }

        public int[] lights(int sx, int sy, int sz) {
            return inside(sx, sy, sz) ? part(index(sx, sy, sz)).lights : OPEN;
        }
    }

    private static final class Part {
        final short[] cells;
        final int[] lights;

        Part(short[] cells, int[] lights) {
            this.cells = cells;
            this.lights = lights;
        }
    }

    private static final short[] NOTHING = new short[4096];
    private static final int[] OPEN = new int[4096];

    static {
        java.util.Arrays.fill(OPEN, NO_LIGHT);
    }

    private static final Part EMPTY = new Part(NOTHING, OPEN);

    /** The country itself, then copies with cells 2, 4 and 8 blocks to a side. */
    public Grid[] grids;
    /** {@link Surface}: six bytes for each column of the country. */
    public Surface surface;

    public static LandFile read(InputStream raw) throws IOException {
        LandFile f = new LandFile();
        DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw, 1 << 16));
        try {
            if (in.readInt() != MAGIC) throw new IOException("not a land file of this kind: bake it again");
            f.grids = new Grid[in.readInt()];
            for (int g = 0; g < f.grids.length; g++) {
                Grid grid = f.grids[g] = new Grid(in.readInt(), in.readInt(), in.readInt(), in.readInt(), g == 0 ? 3000 : 400);
                for (int i = 0; i < grid.packed.length; i++) {
                    int n = in.readInt();
                    if (n == 0) continue;
                    grid.packed[i] = new byte[n];
                    in.readFully(grid.packed[i]);
                }
            }
            byte[] s = new byte[in.readInt()];
            in.readFully(s);
            f.surface = new Surface(inflate(s, SIZE * SIZE * Surface.EACH));
        } finally {
            in.close();
        }
        return f;
    }

    public static void write(Volume v, Coarse[] coarse, Surface surface, OutputStream raw) throws IOException {
        DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(raw, 1 << 16));
        out.writeInt(MAGIC);
        out.writeInt(1 + coarse.length);
        grid(out, 1, Volume.S, Volume.H, 0, v.cells, v.lights);
        for (Coarse c : coarse) grid(out, c.cell, c.across, c.high, c.origin, c.cells, c.lights);
        byte[] s = deflate(surface.bytes);
        out.writeInt(s.length);
        out.write(s);
        out.close();
    }

    private static void grid(DataOutputStream out, int cell, int across, int high, int origin, final short[][] cells, final int[][] lights) throws IOException {
        out.writeInt(cell);
        out.writeInt(across);
        out.writeInt(high);
        out.writeInt(origin);
        final byte[][] packed = new byte[cells.length][];
        java.util.stream.IntStream.range(0, cells.length).parallel().forEach(i -> {
            short[] c = cells[i];
            int[] l = lights[i];
            if (c == null && l == null) return;
            // Kinds together, then shapes, then each pair of lights: like goes with like and packs small.
            byte[] flat = new byte[4096 * 5];
            for (int k = 0; k < 4096; k++) {
                int what = c == null ? 0 : c[k], light = l == null ? NO_LIGHT : l[k];
                flat[k] = (byte) what;
                flat[4096 + k] = (byte) (what >> 8);
                flat[8192 + k] = (byte) light;
                flat[12288 + k] = (byte) (light >> 8);
                flat[16384 + k] = (byte) (light >> 16);
            }
            packed[i] = deflate(flat);
        });
        for (byte[] p : packed) {
            out.writeInt(p == null ? 0 : p.length);
            if (p != null) out.write(p);
        }
    }

    private static byte[] deflate(byte[] flat) {
        Deflater deflater = new Deflater(9, true);
        deflater.setInput(flat);
        deflater.finish();
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buffer = new byte[1 << 14];
        while (!deflater.finished()) b.write(buffer, 0, deflater.deflate(buffer));
        deflater.end();
        return b.toByteArray();
    }

    private static byte[] inflate(byte[] from, int size) {
        byte[] flat = new byte[size];
        Inflater inflater = new Inflater(true);
        try {
            inflater.setInput(from);
            int n = 0;
            while (n < flat.length) {
                int k = inflater.inflate(flat, n, flat.length - n);
                if (k <= 0) throw new IllegalStateException("the land file is damaged");
                n += k;
            }
        } catch (java.util.zip.DataFormatException e) {
            throw new IllegalStateException("the land file is damaged", e);
        } finally {
            inflater.end();
        }
        return flat;
    }

    private static Part unpack(byte[] from) {
        byte[] flat = inflate(from, 4096 * 5);
        short[] c = new short[4096];
        int[] l = new int[4096];
        for (int k = 0; k < 4096; k++) {
            c[k] = (short) (flat[k] & 255 | (flat[4096 + k] & 255) << 8);
            l[k] = flat[8192 + k] & 255 | (flat[12288 + k] & 255) << 8 | (flat[16384 + k] & 255) << 16;
        }
        return new Part(c, l);
    }

    @Override
    public int cell(int x, int y, int z) {
        return Volume.inside(x, y, z) ? grids[0].part(Volume.section(x, y, z)).cells[Volume.within(x, y, z)] & 0xFFFF : 0;
    }

    @Override
    public int light(int x, int y, int z) {
        return Volume.inside(x, y, z) ? grids[0].part(Volume.section(x, y, z)).lights[Volume.within(x, y, z)] : NO_LIGHT;
    }

    /** All 4096 cells of a section, y then z then x. Not to be written to. */
    public short[] cells(int sx, int sy, int sz) {
        return grids[0].cells(sx, sy, sz);
    }

    public int[] lights(int sx, int sy, int sz) {
        return grids[0].lights(sx, sy, sz);
    }

    /** Whether there is anything at all in this section. */
    public boolean any(int sx, int sy, int sz) {
        return grids[0].any(sx, sy, sz);
    }
}
