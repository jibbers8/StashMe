package com.hoard.engine.gl;

import com.hoard.engine.land.Land;
import com.hoard.engine.land.Light;
import com.hoard.engine.land.Vox;

/** How bright it is at any point in the air, for whatever is not part of the land. The land never changes, so each cell is worked out once and kept. */
final class Shine {
    private static final int KEPT = 1 << 16, SHUT = 1 << 31;
    /** What the baker writes for cells it did not look at, because nothing is near them. */
    private static final int OPEN = 0xF000FF;
    private final Land land;
    private final int[] which = new int[KEPT], what = new int[KEPT];
    /** Tracing to the sun is dear. When a lot is new at once, the rest of this frame takes the word of the cell's neighbours. */
    private int left;
    /** What the last of them that was worked out had. */
    private int word = 255 | 15 << 8;

    Shine(Land land) {
        this.land = land;
        java.util.Arrays.fill(which, -1);
    }

    void frame() {
        left = 400;
    }

    /** Sun 0-255, then sky, red, green, blue of 0-15 above it. Below 0 is inside something solid. */
    private int cell(int x, int y, int z) {
        if ((x | y | z) < 0 || x >= Land.SIZE || z >= Land.SIZE || y >= Land.HEIGHT) return 255 | 15 << 8;
        int key = x | z << 10 | y << 20, slot = (key * 0x9E3779B1) >>> 16;
        if (which[slot] == key) return what[slot];
        int c = land.cell(x, y, z), v;
        if (c != 0 && c >> 8 == 0 && Vox.of(c).look == Vox.Look.SOLID) v = SHUT;
        else {
            int l = land.light(x, y, z), sun = (l & 15) * 17;
            if (l == OPEN) {
                if (left-- <= 0) return word;
                sun = Math.round(255 * Light.reach(land, x + .5, y + .5, z + .5, Light.EVENING, 300));
            }
            v = sun | (l >> 4 & 15) << 8 | (l >> 8 & 15) << 12 | (l >> 12 & 15) << 16 | (l >> 16 & 15) << 20;
            if (l == OPEN) word = v;
        }
        which[slot] = key;
        what[slot] = v;
        return v;
    }

    /** At the nearest cell: sun, sky, red, green, blue, 0 to 1. */
    float[] near(double x, double y, double z, float[] out) {
        int v = cell((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        if (v < 0) v = cell((int) Math.floor(x), (int) Math.floor(y) + 1, (int) Math.floor(z));
        if (v < 0) v = 0;
        out[0] = (v & 255) / 255f;
        for (int i = 1; i < 5; i++) out[i] = (v >> 4 + i * 4 & 15) / 15f;
        return out;
    }

    /** Smoothly between cells, for things that move and would be seen to change. */
    float[] at(double x, double y, double z, float[] out) {
        x -= .5;
        y -= .5;
        z -= .5;
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = (float) (x - ix), fy = (float) (y - iy), fz = (float) (z - iz), all = 0;
        java.util.Arrays.fill(out, 0);
        for (int i = 0; i < 8; i++) {
            float k = ((i & 1) == 0 ? 1 - fx : fx) * ((i & 2) == 0 ? 1 - fy : fy) * ((i & 4) == 0 ? 1 - fz : fz);
            if (k < .001f) continue;
            int v = cell(ix + (i & 1), iy + (i >> 1 & 1), iz + (i >> 2));
            if (v < 0) continue;
            all += k;
            out[0] += k * (v & 255) / 255f;
            for (int c = 1; c < 5; c++) out[c] += k * (v >> 4 + c * 4 & 15) / 15f;
        }
        if (all > 0) for (int c = 0; c < 5; c++) out[c] /= all;
        return out;
    }
}
