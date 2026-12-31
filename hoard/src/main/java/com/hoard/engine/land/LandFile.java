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

/** The baked country. It stays packed in memory and is unpacked a section at a time as it is asked for, from any thread. */
public final class LandFile implements Land {
    private static final int S = Volume.S, H = Volume.H, KEPT = 3000;
    private static final short[] NOTHING = new short[4096];
    private static final int[] OPEN = new int[4096];

    static {
        java.util.Arrays.fill(OPEN, 0xF000FF);
    }

    private static final class Part {
        final short[] cells;
        final int[] lights;

        Part(short[] cells, int[] lights) {
            this.cells = cells;
            this.lights = lights;
        }
    }

    private static final Part EMPTY = new Part(NOTHING, OPEN);

    private final byte[][] packed = new byte[S * S * H][];
    private final Map<Integer, Part> parts = new LinkedHashMap<Integer, Part>(4096, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Part> eldest) {
            return size() > KEPT;
        }
    };
    /** The last few asked for, by where they are. Most questions are about the same place as the one before. */
    private final Part[] near = new Part[256];
    private final int[] nearAt = new int[256];

    public static LandFile read(InputStream raw) throws IOException {
        LandFile f = new LandFile();
        DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw, 1 << 16));
        if (in.readInt() != 0x484F5232) throw new IOException("not a land file");
        for (int i = 0; i < f.packed.length; i++) {
            int n = in.readInt();
            if (n == 0) continue;
            f.packed[i] = new byte[n];
            in.readFully(f.packed[i]);
        }
        in.close();
        java.util.Arrays.fill(f.nearAt, -1);
        return f;
    }

    public static void write(Volume v, OutputStream raw) throws IOException {
        DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(raw, 1 << 16));
        out.writeInt(0x484F5232);
        Deflater deflater = new Deflater(9, true);
        byte[] flat = new byte[4096 * 5], buffer = new byte[1 << 15];
        for (int i = 0; i < v.cells.length; i++) {
            short[] c = v.cells[i];
            int[] l = v.lights[i];
            if (c == null && l == null) {
                out.writeInt(0);
                continue;
            }
            // Kinds together, then shapes, then each pair of lights: like goes with like and packs small.
            for (int k = 0; k < 4096; k++) {
                int cell = c == null ? 0 : c[k], light = l == null ? 0xF000FF : l[k];
                flat[k] = (byte) cell;
                flat[4096 + k] = (byte) (cell >> 8);
                flat[8192 + k] = (byte) light;
                flat[12288 + k] = (byte) (light >> 8);
                flat[16384 + k] = (byte) (light >> 16);
            }
            deflater.reset();
            deflater.setInput(flat);
            deflater.finish();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            while (!deflater.finished()) b.write(buffer, 0, deflater.deflate(buffer));
            out.writeInt(b.size());
            b.writeTo(out);
        }
        out.close();
    }

    private Part part(int i) {
        int slot = (i ^ i >> 8) & 255;
        synchronized (parts) {
            if (nearAt[slot] == i) return near[slot];
            Part p = parts.get(i);
            if (p == null) {
                p = packed[i] == null ? EMPTY : unpack(packed[i]);
                parts.put(i, p);
            }
            near[slot] = p;
            nearAt[slot] = i;
            return p;
        }
    }

    private static Part unpack(byte[] from) {
        byte[] flat = new byte[4096 * 5];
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
        return Volume.inside(x, y, z) ? part(Volume.section(x, y, z)).cells[Volume.within(x, y, z)] & 0xFFFF : 0;
    }

    @Override
    public int light(int x, int y, int z) {
        return Volume.inside(x, y, z) ? part(Volume.section(x, y, z)).lights[Volume.within(x, y, z)] : 0xF000FF;
    }

    /** All 4096 cells of a section, y then z then x. Not to be written to. */
    public short[] cells(int sx, int sy, int sz) {
        return part(sx + S * (sz + S * sy)).cells;
    }

    public int[] lights(int sx, int sy, int sz) {
        return part(sx + S * (sz + S * sy)).lights;
    }

    /** Whether there is anything at all in this section. */
    public boolean any(int sx, int sy, int sz) {
        return sx >= 0 && sz >= 0 && sy >= 0 && sx < S && sz < S && sy < H && packed[sx + S * (sz + S * sy)] != null;
    }
}
