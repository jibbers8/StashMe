package com.hoard.engine.glass;

import java.util.LinkedHashMap;
import java.util.Map;

/** Vellum, iron, wax and flame: what every panel, slot, button and bar is cut from. Painted here once for each size asked for, and kept. */
public final class Sheets {
    private static final Map<String, Pic> KEPT = new LinkedHashMap<String, Pic>(64, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Pic> eldest) {
            return size() > 160;
        }
    };

    private Sheets() {
    }

    static float at(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1274126177;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 0xFFFF) / 65536f;
    }

    /** Slow lumps, 0 to 1. */
    static float cloud(float x, float y, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        float a = at(ix, iy, seed), b = at(ix + 1, iy, seed), c = at(ix, iy + 1, seed), d = at(ix + 1, iy + 1, seed);
        return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
    }

    /** A sheet of calfskin with worn edges and dark corners, no two quite alike. It throws a hard shadow, which is 3 pixels of its height and width. */
    public static Pic vellum(int w, int h, int seed) {
        String key = "v" + w + " " + h + " " + seed;
        Pic p = KEPT.get(key);
        if (p != null) return p;
        p = new Pic(w + 3, h + 3);
        boolean[] in = new boolean[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int l = edge(y, seed), r = edge(y, seed + 1), t = edge(x, seed + 2), b = edge(x, seed + 3);
                in[x + y * w] = x >= l && x < w - r && y >= t && y < h - b;
            }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (in[x + y * w]) p.fill(x + 2, y + 2, 2, 2, 0x780A070E);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                if (!in[x + y * w]) continue;
                int near = Math.min(Math.min(x, w - 1 - x), Math.min(y, h - 1 - y));
                boolean rim = x == 0 || y == 0 || x == w - 1 || y == h - 1 || !in[x - 1 + y * w] || !in[x + 1 + y * w] || !in[x + (y - 1) * w] || !in[x + (y + 1) * w];
                if (rim) {
                    p.set(x, y, Inks.VELLUM_EDGE);
                    continue;
                }
                double corner = Math.hypot(Math.max(0, 26 - Math.min(x, w - 1 - x)), Math.max(0, 22 - Math.min(y, h - 1 - y)));
                float dirt = Math.max(0, 5 - near) * .16f + (float) corner * .012f + (cloud(x / 31f, y / 23f, seed + 9) - .5f) * .52f;
                // Two colours meet in a scatter of pixels, never in a blur.
                float grit = (at(x / 2, y, seed + 5) - .5f) * .3f;
                int c = Inks.VELLUM;
                if (dirt + grit > .62f) c = Inks.VELLUM_STAIN;
                else if (dirt + grit > .3f) c = Inks.VELLUM_SHADE;
                else if (dirt + grit < -.24f) c = Inks.VELLUM_LIGHT;
                if (c == Inks.VELLUM && at(x / 3, y, seed + 6) > .985f) c = Inks.VELLUM_SHADE;
                if (y < 2 || !in[x + (y - 2) * w]) c = Inks.VELLUM_LIGHT;
                p.set(x, y, c);
            }
        KEPT.put(key, p);
        return p;
    }

    private static int edge(int i, int seed) {
        float a = cloud(i / 11f, .5f, seed * 31 + 7), b = at(i / 3, 0, seed * 31 + 8);
        return (a > .72f ? 1 : 0) + (b > .9f ? 1 : 0);
    }

    /** A plate of black iron with a worn edge and, if there is room, a rivet in each corner. */
    public static Pic iron(int w, int h, boolean rivets) {
        String key = "i" + w + " " + h + rivets;
        Pic p = KEPT.get(key);
        if (p != null) return p;
        p = new Pic(w, h);
        p.fill(1, 0, w - 2, h, Inks.IRON_DARK).fill(0, 1, w, h - 2, Inks.IRON_DARK);
        for (int y = 1; y < h - 1; y++)
            for (int x = 1; x < w - 1; x++) {
                int c = at(x / 2, y / 2, 3) > .86f ? 0xFF31333E : Inks.IRON;
                if (y == 1 || x == 1) c = at(x / 3, y / 3, 4) > .7f ? Inks.IRON_EDGE : Inks.IRON_LIGHT;
                if (y == h - 2 || x == w - 2) c = 0xFF1D1E26;
                p.set(x, y, c);
            }
        if (rivets) for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? 3 : w - 5, y = i / 2 == 0 ? 3 : h - 5;
            p.fill(x, y, 2, 2, Inks.IRON_LIGHT).set(x, y, Inks.IRON_EDGE).set(x + 1, y + 1, Inks.IRON_DARK);
        }
        KEPT.put(key, p);
        return p;
    }

    /** A hollow in the iron for something to sit in. */
    public static Pic well(int w, int h) {
        String key = "w" + w + " " + h;
        Pic p = KEPT.get(key);
        if (p != null) return p;
        p = new Pic(w, h);
        p.fill(0, 0, w, h, Inks.IRON_LIGHT).fill(0, 0, w - 1, h - 1, Inks.IRON_DARK).fill(1, 1, w - 2, h - 2, 0xFF1F1B26).fill(1, 1, w - 2, 1, 0xFF121018);
        KEPT.put(key, p);
        return p;
    }

    /** Sealing wax pressed out to this size: a button. Its edge is never straight. */
    public static Pic wax(int w, int h, int seed) {
        String key = "x" + w + " " + h + " " + seed;
        Pic p = KEPT.get(key);
        if (p != null) return p;
        p = new Pic(w, h);
        boolean[] in = new boolean[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int top = cloud(x / 7f, 0, seed) > .6f ? 1 : 0, bottom = cloud(x / 6f, 9, seed) > .55f ? 1 : 0, cut = Math.max(0, 3 - Math.min(y, h - 1 - y)) + (cloud(y / 4f, 5, seed) > .5f ? 1 : 0);
                in[x + y * w] = y >= top && y < h - bottom && x >= cut && x < w - cut;
            }
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                if (!in[x + y * w]) continue;
                boolean up = y > 0 && in[x + (y - 1) * w], down = y < h - 1 && in[x + (y + 1) * w], left = x > 0 && in[x - 1 + y * w], right = x < w - 1 && in[x + 1 + y * w];
                int c = !up || !left ? Inks.WAX_LIGHT : !down || !right ? Inks.WAX_DARK : at(x / 3, y / 2, seed) > .9f ? 0xFFB93A2E : Inks.WAX;
                p.set(x, y, c);
            }
        KEPT.put(key, p);
        return p;
    }

    private static final Pic[] FLAME = new Pic[6];
    private static final String[] SHAPES = {
            "...o.../...o.../..oo.../..oyo../.oyyo../.oywyo./.oywyo./..ywy../...b...", "....o../...o.../...oo../..oyo../.oyyo../.oywyo./.oywyo./..ywy../...b...",
            "......./...o.../..oo.../..oyo../..yyyo./.oywyo./.oywyo./..ywy../...b...", "...o.../..o..../..oo.../..yoo../.oyyo../.oywyo./.oywyo./..ywy../...b...",
            "......./...oo../...oo../..oyo../.oyyyo./.oywyo./.oywyo./..ywy../...b...", "..o..../..oo.../..ooo../..oyo../..yyyo./.oywyo./.oywyo./..ywy../...b..."};

    static {
        for (int i = 0; i < 6; i++) {
            String[] r = SHAPES[i].split("/");
            FLAME[i] = new Pic(7, 9);
            for (int y = 0; y < 9; y++) for (int x = 0; x < 7; x++) {
                char c = r[y].charAt(x);
                if (c != '.') FLAME[i].set(x, y, c == 'o' ? Inks.FLAME_DEEP : c == 'y' ? Inks.FLAME : c == 'w' ? 0xFFFFFBE8 : 0xFF4A6CC0);
            }
        }
    }

    /** A candle flame, 7 by 9, burning. */
    public static Pic flame(float time, int seed) {
        return FLAME[(int) (at((int) (time * 9) + seed * 7, seed, 77) * 6)];
    }

    /** A line drawn with a pen, thick and thin, with a turn in the middle. */
    public static void rule(Canvas c, float x, float y, int w, int colour) {
        for (int i = 0; i < w; i += 4) if (at(i, 1, w) < .93f) c.fill(x + i, y, Math.min(4, w - i), 1, colour);
        int m = w / 2;
        c.fill(x + m - 9, y - 1, 5, 1, colour);
        c.fill(x + m + 5, y - 1, 5, 1, colour);
        c.fill(x + m - 1, y - 2, 3, 1, colour);
        c.fill(x + m - 2, y - 1, 5, 3, colour);
        c.fill(x + m - 1, y + 2, 3, 1, colour);
    }
}
