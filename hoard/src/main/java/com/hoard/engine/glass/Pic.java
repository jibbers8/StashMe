package com.hoard.engine.glass;

import java.util.Arrays;

/** A small picture, painted by code: colours as 0xAARRGGBB, row by row. */
public final class Pic {
    public final int w, h;
    public final int[] px;
    /** Goes up by one whenever it is painted over, so that whoever has a copy of it knows. */
    public int turn;
    /** For whoever draws it to keep its own notes in. */
    public Object kept;

    public Pic(int w, int h) {
        this.w = w;
        this.h = h;
        px = new int[w * h];
    }

    public int get(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? 0 : px[x + y * w];
    }

    public Pic set(int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < w && y < h) px[x + y * w] = c;
        return this;
    }

    public Pic fill(int x, int y, int fw, int fh, int c) {
        for (int j = Math.max(0, y); j < Math.min(h, y + fh); j++)
            for (int i = Math.max(0, x); i < Math.min(w, x + fw); i++) px[i + j * w] = c;
        return this;
    }

    public Pic clear() {
        Arrays.fill(px, 0);
        return this;
    }

    /** Lays another over this one. Half-seen pixels mix. */
    public Pic lay(Pic p, int x, int y) {
        for (int j = 0; j < p.h; j++) for (int i = 0; i < p.w; i++) if (p.px[i + j * p.w] >>> 24 != 0 && x + i >= 0 && y + j >= 0 && x + i < w && y + j < h) {
            int k = x + i + (y + j) * w;
            px[k] = Inks.over(px[k], p.px[i + j * p.w]);
        }
        return this;
    }

    public static final Pic DOT = new Pic(1, 1);

    static {
        DOT.px[0] = -1;
    }
}
