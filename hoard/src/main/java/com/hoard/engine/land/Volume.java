package com.hoard.engine.land;

/** The land while it is being made. Sections of nothing cost nothing. */
public final class Volume implements Land {
    static final int S = SIZE / 16, H = HEIGHT / 16;
    final short[][] cells = new short[S * S * H][];
    final int[][] lights = new int[S * S * H][];

    static int section(int x, int y, int z) {
        return (x >> 4) + S * ((z >> 4) + S * (y >> 4));
    }

    static int within(int x, int y, int z) {
        return x & 15 | (z & 15) << 4 | (y & 15) << 8;
    }

    public static boolean inside(int x, int y, int z) {
        return (x | z) >= 0 && x < SIZE && z < SIZE && y >= 0 && y < HEIGHT;
    }

    @Override
    public int cell(int x, int y, int z) {
        if (!inside(x, y, z)) return 0;
        short[] s = cells[section(x, y, z)];
        return s == null ? 0 : s[within(x, y, z)] & 0xFFFF;
    }

    @Override
    public int light(int x, int y, int z) {
        if (!inside(x, y, z)) return 0;
        int[] s = lights[section(x, y, z)];
        return s == null ? 0xFF : s[within(x, y, z)];
    }

    public void set(int x, int y, int z, int cell) {
        if (!inside(x, y, z)) return;
        int i = section(x, y, z);
        short[] s = cells[i];
        if (s == null) {
            if (cell == 0) return;
            synchronized (this) {
                s = cells[i];
                if (s == null) s = cells[i] = new short[4096];
            }
        }
        s[within(x, y, z)] = (short) cell;
    }

    public void set(int x, int y, int z, Vox v) {
        set(x, y, z, v.ordinal());
    }

    public void set(int x, int y, int z, Vox v, Form f) {
        set(x, y, z, v.cell(f));
    }

    public Vox vox(int x, int y, int z) {
        return Vox.of(cell(x, y, z));
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, int cell) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) set(x, y, z, cell);
    }

    /** The highest thing here that somebody could stand on, or -1. */
    public int top(int x, int z) {
        for (int y = HEIGHT - 1; y >= 0; y--) if (vox(x, y, z).solid) return y;
        return -1;
    }
}
