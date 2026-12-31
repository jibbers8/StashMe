package com.hoard.engine.model;

import java.util.HashMap;
import java.util.Map;

/**
 * What something is covered in, painted the way a patient person paints a small picture: a handful of tones, light from above, worn
 * edges, marks where that stuff really has them, and nothing scattered about for the sake of it. Start from one of the materials
 * (skin, fur, plate, mail, leather, cloth, bone, wood, flat), then put things on it with {@link #on}, {@link #top}, {@link #edge}...
 * Each of those gives back a new one, so one coat can be the start of many.
 */
public final class Coat implements Paint {
    /** How far this pixel is from the middle tone. */
    private interface Grain {
        int tone(int f, int x, int y, int z, int u, int v, int w, int h);
    }

    /** What lies over a coat: gives back what was there if it has nothing to say. */
    private interface Layer {
        int over(Map<Character, Integer> inks, int was, int f, int x, int y, int z, int u, int v, int w, int h);
    }

    /** For {@link #on}: every side but the top and bottom, and every side at all. */
    public static final int ROUND = 6, ALL = 7;

    /** Dark to light. */
    public final int[] tones;
    private final Grain grain;
    private final Layer[] layers;
    private final Map<Character, Integer> inks;

    private Coat(int[] tones, Grain grain, Layer[] layers, Map<Character, Integer> inks) {
        this.tones = tones;
        this.grain = grain;
        this.layers = layers;
        this.inks = inks;
    }

    private static Coat start(int[] tones, Grain g) {
        return new Coat(tones, g, new Layer[0], new HashMap<Character, Integer>());
    }

    private Coat with(Layer l) {
        Layer[] n = java.util.Arrays.copyOf(layers, layers.length + 1);
        n[layers.length] = l;
        return new Coat(tones, grain, n, inks);
    }

    @Override
    public int at(int f, int x, int y, int z, int u, int v, int w, int h) {
        int c = tone(tones.length / 2 + grain.tone(f, x, y, z, u, v, w, h));
        for (Layer l : layers) c = l.over(inks, c, f, x, y, z, u, v, w, h);
        return c;
    }

    public int tone(int i) {
        return tones[Math.max(0, Math.min(tones.length - 1, i))];
    }

    /** One letter of a little picture: see {@link #on}. The sides of something thin are a tone lighter above and darker below. */
    int letter(char c, int f, int x, int y, int z, int u, int v, int w, int h) {
        if (c == '.') return at(f, x, y, z, u, v, w, h);
        if (c >= '0' && c <= '9') return tone(c - '0' + (f == UP ? 1 : f == DOWN ? -1 : 0));
        Integer n = inks.get(c);
        if (n == null) throw new IllegalArgumentException("no ink '" + c + "'");
        return n;
    }

    // ---- tones

    /** Seven tones from one colour: towards blue and richer in the dark, towards warm and paler in the light. */
    public static int[] ramp(int middle) {
        return ramp(middle, 1);
    }

    /** much: how far apart the darkest and lightest are. */
    public static int[] ramp(int middle, double much) {
        float[] c = java.awt.Color.RGBtoHSB(middle >> 16 & 255, middle >> 8 & 255, middle & 255, null);
        int[] r = new int[7];
        for (int i = 0; i < 7; i++) {
            double k = (i - 3) / 3.0;
            // The short way round the wheel to violet blue (.68) below, and to yellow (.13) above.
            double aim = k < 0 ? .68 : .13, turn = aim - c[0];
            turn -= Math.rint(turn);
            double hue = c[0] + Math.max(-.07, Math.min(.07, turn)) * Math.abs(k) * (c[1] < .08 ? 0 : 1);
            double sat = c[1] * (k < 0 ? 1 - .1 * k : 1 - .28 * k), bright = c[2] * (k < 0 ? 1 + .62 * k * much : 1) + (k > 0 ? (1 - c[2]) * .42 * k * much : 0);
            if (c[1] < .08) {
                hue = k < 0 ? .66 : .12;
                sat = Math.max(c[1], Math.abs(k) * (k < 0 ? .16 : .07));
            }
            r[i] = 0xFF000000 | java.awt.Color.HSBtoRGB((float) hue, (float) Math.min(1, sat), (float) Math.min(1, bright)) & 0xFFFFFF;
        }
        return r;
    }

    /** A number from 0 to n-1 that is always the same for the same place. */
    public static int pick(int a, int b, int c, int n) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        return ((h ^ h >>> 16) >>> 1) % n;
    }

    private static int face(int f) {
        return f == UP ? 1 : f == DOWN ? -2 : 0;
    }

    /** Runs along the side whichever way it faces: one number for each upright line of pixels round a box. */
    private static int column(int f, int x, int z) {
        return f == NORTH || f == SOUTH ? x : f == WEST || f == EAST ? z + 31 : x * 3;
    }

    // ---- what things are made of

    public static Coat flat(int... tones) {
        return start(tones, (f, x, y, z, u, v, w, h) -> face(f));
    }

    /** One colour that shines by itself: 1 to 254 how much. */
    public static Paint glow(int colour, int much) {
        int c = colour & 0xFFFFFF | much << 24;
        return (f, x, y, z, u, v, w, h) -> c;
    }

    /** Bare skin: lit on top, shaded below, a few darker blotches two pixels wide. */
    public static Coat skin(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            int k = face(f);
            if (f > 1) {
                if (v == 0) k++;
                if (v == h - 1 && h > 2) k--;
            }
            int c = column(f, x, z);
            if (pick(c >> 1, y, 3, 11) == 0) k--;
            return k;
        });
    }

    /** Fur or hair: locks that hang three or four pixels, each a little darker at its tip. */
    public static Coat fur(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            boolean flat = f < 2;
            int c = flat ? x : column(f, x, z), along = flat ? z : -y, off = pick(c, 5, 1, 5), lock = Math.floorDiv(along + off, 4), in = Math.floorMod(along + off, 4);
            int lot = pick(c, lock, 7, 7), k = face(f) + (lot == 0 ? 1 : lot == 1 ? -1 : 0);
            if (in == 3 && lot > 3) k--;
            if (!flat && v == 0) k++;
            if (!flat && v >= h - 2 && h > 3) k -= 1;
            return k;
        });
    }

    /** Hammered plate: a bright rolled edge above and at the left, the dark line of the ground in it, light thrown up from below, a few long scratches. */
    public static Coat plate(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            if (f == UP) return v == 0 || u == 0 ? 3 : 2;
            if (f == DOWN) return -3;
            if (v == 0) return u == w - 1 ? 1 : 3;
            if (v == h - 1) return -2;
            if (u == 0 && w > 2) return 1;
            if (u == w - 1 && w > 2) return -2;
            int k = 0, line = h * 3 / 5;
            if (h > 4) k = v < line - 1 ? 1 : v == line ? -2 : v == line - 1 ? -1 : 0;
            if (w > 4 && h > 4 && (u + v == w * 2 / 3 || u + v == w * 2 / 3 + 1)) k++;
            if (pick(x + y, 9, z >> 2, 13) == 0 && v > 1) k++;
            return k;
        });
    }

    /** Rings: every other pixel dark, shifted on every other row. */
    public static Coat mail(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            int c = f < 2 ? x : column(f, x, z), r = f < 2 ? z : y;
            int k = face(f) + ((c + r & 1) == 0 ? -1 : (r & 1) == 0 ? 1 : 0);
            if (f > 1 && v == h - 1) k--;
            return k;
        });
    }

    /** Leather: even, scuffed pale along its edges, creased. */
    public static Coat leather(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            int k = face(f), c = f < 2 ? x : column(f, x, z);
            if (f > 1) {
                if (v == 0) k += pick(c, 2, 2, 3) == 0 ? 2 : 1;
                else if (v == h - 1) k--;
                if ((u == 0 || u == w - 1) && w > 3 && pick(y, c, 4, 3) == 0) k++;
                if (h > 5 && v > 1 && v < h - 1 && pick(y, c >> 2, 8, 6) == 0) k--;
            }
            return k;
        });
    }

    /** Woven cloth: folds that run down it and grow stronger towards the hem. */
    public static Coat cloth(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            if (f < 2) return face(f);
            int c = column(f, x, z), fold = pick(c, 17, 2, 5), k = 0;
            boolean low = v * 3 >= h;
            if (fold == 0) k = low ? -2 : -1;
            else if (fold == 1) k = low ? 1 : 0;
            else if (fold == 2 && low) k = -1;
            if (v == 0) k++;
            if (v == h - 1) k--;
            return k;
        });
    }

    /** Old bone: pale, darker where it narrows, with cracks. */
    public static Coat bone(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            int k = f == UP ? 1 : f == DOWN ? -2 : 0, c = f < 2 ? x : column(f, x, z);
            if (f > 1 && v == h - 1) k--;
            if (f > 1 && v == 0) k++;
            if (pick(c, y >> 1, f < 2 ? z : 6, 9) == 0) k -= 2;
            else if (pick(c >> 1, y, 12, 7) == 0) k--;
            return k;
        });
    }

    /** Wood with its grain running up and down. */
    public static Coat wood(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            if (f < 2) return u == 0 || v == 0 || u == w - 1 || v == h - 1 ? -1 : 1;
            int c = column(f, x, z), k = pick(c, 3, 3, 4) - 2;
            if (pick(c, Math.floorDiv(y + pick(c, 1, 1, 6), 6), 5, 5) == 0) k -= 1;
            if (v == 0) k++;
            return k < -1 && w < 3 ? -1 : k;
        });
    }

    /** The same with its grain running front to back: shafts, clubs and anything else held level. */
    public static Coat shaft(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            int side = f == UP ? 1 : f == DOWN ? -2 : f == NORTH || f == SOUTH ? 0 : 0;
            int line = x * 5 + y;
            if (pick(line, Math.floorDiv(z + pick(line, 1, 1, 6), 5), 5, 4) == 0) side--;
            return side;
        });
    }

    /** Rock: broad cracked faces with light on every upper lip. */
    public static Coat rock(int... t) {
        return start(t, (f, x, y, z, u, v, w, h) -> {
            int c = f < 2 ? x : column(f, x, z), r = f < 2 ? z : y, k = face(f);
            int cell = Math.floorDiv(c + Math.floorDiv(r, 3) * 2, 5), in = Math.floorMod(c + Math.floorDiv(r, 3) * 2, 5), row = Math.floorMod(r, 3);
            k += pick(cell, Math.floorDiv(r, 3), 4, 3) - 1;
            if (in == 0 && pick(cell, r, 1, 3) != 0) k -= 1;
            if (row == 2) k++;
            if (row == 0) k--;
            return k;
        });
    }

    // ---- things put over it

    /** Names colours for {@link #on}, before it or after: one letter each. */
    public Coat ink(String letters, int... colours) {
        Map<Character, Integer> m = new HashMap<Character, Integer>(inks);
        for (int i = 0; i < letters.length(); i++) m.put(letters.charAt(i), colours[i] >>> 24 == 0 ? colours[i] | 0xFF000000 : colours[i]);
        return new Coat(tones, grain, layers, m);
    }

    /**
     * Paints this little picture on one side, u and v from its top left as it is looked at (less than 0: from the right, or the bottom).
     * '.' leaves what is there, '_' is a hole, 0 to 6 are this coat's own tones, and letters are {@link #ink}. Made for the right side;
     * whatever is on the left has it mirrored.
     */
    public Coat on(int face, int u0, int v0, String... rows) {
        return with((named, was, f, x, y, z, u, v, w, h) -> {
            if (face == ROUND ? f < 2 : face != ALL && f != face) return was;
            int i = u - (u0 < 0 ? w + u0 : u0), j = v - (v0 < 0 ? h + v0 : v0);
            if (j < 0 || j >= rows.length || i < 0 || i >= rows[j].length()) return was;
            char c = rows[j].charAt(i);
            if (c == '.') return was;
            if (c == '_') return HOLE;
            if (c >= '0' && c <= '9') return tone(c - '0');
            Integer n = named.get(c);
            if (n == null) throw new IllegalArgumentException("no ink '" + c + "'");
            return n;
        });
    }

    /** The same picture on both flanks, its left towards the front (-z). */
    public Coat flank(int u0, int v0, String... rows) {
        String[] back = new String[rows.length];
        int w = 0;
        for (String r : rows) w = Math.max(w, r.length());
        for (int i = 0; i < rows.length; i++) {
            StringBuilder b = new StringBuilder(rows[i]);
            while (b.length() < w) b.append('.');
            back[i] = b.reverse().toString();
        }
        final int wide = w;
        Coat east = on(EAST, 0, v0, back), west = on(WEST, u0, v0, rows);
        Layer e = east.layers[east.layers.length - 1], l = west.layers[west.layers.length - 1];
        return with((named, was, f, x, y, z, u, v, fw, h) -> f == EAST ? e.over(named, was, f, x, y, z, u - (fw - wide - u0), v, fw, h) : l.over(named, was, f, x, y, z, u, v, fw, h));
    }

    /** So many rows at the top of every upright side, and the top itself, are this instead. */
    public Coat top(int rows, Paint p) {
        return with((named, was, f, x, y, z, u, v, w, h) -> f == UP || f > 1 && v < rows ? p.at(f, x, y, z, u, v, w, f == UP ? h : rows) : was);
    }

    public Coat bottom(int rows, Paint p) {
        return with((named, was, f, x, y, z, u, v, w, h) -> f == DOWN || f > 1 && v >= h - rows ? p.at(f, x, y, z, u, f == DOWN ? v : v - h + rows, w, f == DOWN ? h : rows) : was);
    }

    /** A band round it: from this row, so many. */
    public Coat band(int from, int rows, Paint p) {
        return with((named, was, f, x, y, z, u, v, w, h) -> f > 1 && v >= from && v < from + rows ? p.at(f, x, y, z, u, v - from, w, rows) : was);
    }

    /** The outermost pixels of every side: a rim of another metal, a hem all round. */
    public Coat edge(Paint p) {
        return with((named, was, f, x, y, z, u, v, w, h) -> u == 0 || v == 0 || u == w - 1 || v == h - 1 ? p.at(f, x, y, z, u, v, w, h) : was);
    }

    /** Only these sides. */
    public Coat side(int face, Paint p) {
        return with((named, was, f, x, y, z, u, v, w, h) -> face == ALL || f == face || face == ROUND && f > 1 ? p.at(f, x, y, z, u, v, w, h) : was);
    }

    /** Torn along the bottom, up to so many pixels. The bottom itself is open. */
    public Coat torn(int most) {
        return with((named, was, f, x, y, z, u, v, w, h) -> {
            if (f == DOWN) return HOLE;
            if (f == UP) return was;
            int c = column(f, x, z), long_ = most - pick(c, 41, most, most + 1);
            return h - 1 - v < long_ ? HOLE : h - 1 - v == long_ ? tone(1) : was;
        });
    }

    /** No top and no bottom: a skirt, a sleeve, a collar. */
    public Coat open() {
        return with((named, was, f, x, y, z, u, v, w, h) -> f < 2 ? HOLE : was);
    }

    /** Patches of something else, a few pixels across, one in so many: rust, moss, frost, wax. They gather towards the bottom, or the top. */
    public Coat patches(int oneIn, boolean low, Paint p) {
        return with((named, was, f, x, y, z, u, v, w, h) -> {
            int c = f < 2 ? x : column(f, x, z), r = f < 2 ? z : y;
            int near = f < 2 ? 0 : low ? h - 1 - v : v, n = Math.max(2, oneIn * (3 + near) / 4);
            boolean here = pick(Math.floorDiv(c + (r >> 1), 3), r >> 1, 77, n) == 0;
            return here ? p.at(f, x, y, z, u, v, w, h) : was;
        });
    }

    /** The whole of it a tone or two darker or lighter. */
    public Coat shade(int by) {
        Grain g = grain;
        return new Coat(tones, (f, x, y, z, u, v, w, h) -> g.tone(f, x, y, z, u, v, w, h) + by, layers, inks);
    }
}
