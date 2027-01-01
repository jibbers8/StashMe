package com.hoard.engine.land;

/** What somebody on foot can do, in whole blocks: where they can stand, and where one step, jump or fall takes them. */
public final class Afoot {
    private static final int N = Land.SIZE, H = Land.HEIGHT;
    /** How far down somebody would let themselves drop. */
    private static final int FALL = 40;
    private final Volume v;

    public Afoot(Volume v) {
        this.v = v;
    }

    /** How high each kind of cell is filled where feet go, in eighths. What hangs flat on one side leaves room to pass. */
    private static final byte[] FULL = new byte[1 << 16];

    static {
        for (int cell = 1; cell < FULL.length; cell++) {
            if ((cell & 255) >= Vox.values().length || cell >> 8 >= Form.values().length || !Vox.of(cell).solid) continue;
            int[] b = Form.of(cell).boxes;
            for (int i = 0; i < b.length; i += 6) if (b[i + 3] > 2 && b[i + 5] > 2 && b[i] < 6 && b[i + 2] < 6) FULL[cell] = (byte) Math.max(FULL[cell], b[i + 4]);
        }
    }

    private int full(int x, int y, int z) {
        return FULL[v.cell(x, y, z)];
    }

    /** Whether something flat stands between this cell and the next one that way: 0 east, 1 west, 2 south, 3 north. */
    private boolean shut(int x, int y, int z, int way) {
        int cell = v.cell(x, y, z);
        if (cell >> 8 == 0 || !Vox.of(cell).solid) return false;
        int[] b = Form.of(cell).boxes;
        for (int i = 0; i < b.length; i += 6) {
            if (b[i + 4] - b[i + 1] < 3) continue;
            boolean alongX = b[i + 3] - b[i] > 4, alongZ = b[i + 5] - b[i + 2] > 4;
            if (way == 0 && b[i] >= 6 && alongZ || way == 1 && b[i + 3] <= 2 && alongZ || way == 2 && b[i + 2] >= 6 && alongX || way == 3 && b[i + 5] <= 2 && alongX) return true;
        }
        return false;
    }

    public boolean wet(int x, int y, int z) {
        return Vox.of(v.cell(x, y, z)).look == Vox.Look.WATER;
    }

    private boolean climb(int x, int y, int z) {
        Vox k = v.vox(x, y, z);
        return k == Vox.LADDER || k == Vox.NET;
    }

    /** Height of the feet in eighths when standing in this cell, or -1 if nobody can. */
    public int stand(int x, int y, int z) {
        if (x < 0 || z < 0 || x >= N || z >= N || y < 1 || y > H - 4) return -1;
        int here = full(x, y, z);
        if (here >= 8 || here == 0 && full(x, y - 1, z) != 8 && !wet(x, y, z) && !climb(x, y, z)) return -1;
        if (full(x, y + 1, z) > 0 || here > 1 && full(x, y + 2, z) == 8) return -1;
        return y * 8 + here;
    }

    /** Where one ends up on going that way from here: how high, or -1. */
    public int go(int x, int y, int z, int way) {
        int nx = x + (way == 0 ? 1 : way == 1 ? -1 : 0), nz = z + (way == 2 ? 1 : way == 3 ? -1 : 0), h = Math.max(y * 8, stand(x, y, z));
        if (nx < 0 || nz < 0 || nx >= N || nz >= N) return -1;
        for (int ny = y + 1; ny >= Math.max(1, y - FALL); ny--) {
            if (ny < y && full(nx, ny + 1, nz) == 8) return -1;
            int o = stand(nx, ny, nz);
            // Room to get over the step
            if (o < 0 || o - h > 10 || ny > y && full(x, y + 2, z) == 8) continue;
            int f = Math.max(y, ny);
            return shut(x, f, z, way) || shut(x, f + 1, z, way) || shut(nx, f, nz, way ^ 1) || shut(nx, f + 1, nz, way ^ 1) ? -1 : ny;
        }
        return -1;
    }

    /** As {@link #go}, but before it can go down a whole body has to get over the edge. */
    int goes(int x, int y, int z, int way) {
        int ny = go(x, y, z, way);
        if (ny < 0 || ny >= y) return ny;
        int nx = x + (way == 0 ? 1 : way == 1 ? -1 : 0), nz = z + (way == 2 ? 1 : way == 3 ? -1 : 0);
        return full(nx, y, nz) > Math.max(0, stand(x, y, z) - y * 8) || full(nx, y + 1, nz) > 0 ? -1 : ny;
    }

    /** Whether one can go straight up or down between these two, by ladder or in water. */
    public boolean rise(int x, int y, int ny, int z) {
        return (climb(x, y, z) || climb(x, ny, z) || wet(x, y, z)) && stand(x, ny, z) >= 0;
    }

    /** Every place one can get to from here, if there are no more than forty; or null. */
    int[] hole(int x, int y, int z) {
        int[] at = new int[41];
        int n = 1;
        at[0] = x + N * (z + N * y);
        for (int i = 0; i < n; i++) {
            int a = at[i], ax = a % N, az = a / N % N, ay = a / N / N;
            for (int k = 0; k < 6; k++) {
                int bx = ax + (k == 0 ? 1 : k == 1 ? -1 : 0), bz = az + (k == 2 ? 1 : k == 3 ? -1 : 0), by = k < 4 ? goes(ax, ay, az, k) : k == 4 ? ay + 1 : ay - 1;
                if (by < 1 || k > 3 && !rise(ax, ay, by, az)) continue;
                int b = bx + N * (bz + N * by);
                boolean was = false;
                for (int j = 0; j < n; j++) was |= at[j] == b;
                if (was) continue;
                if (n == 41) return null;
                at[n++] = b;
            }
        }
        return n == 41 ? null : java.util.Arrays.copyOf(at, n);
    }
}
