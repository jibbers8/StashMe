package com.hoard.engine.glass;

import java.util.Arrays;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** A glass that shows nothing and remembers where every letter went and every leaf lay. A page drawn on it can be told by the rule. */
public final class Ruler extends Canvas {
    private static final class Mark {
        /** Of a letter, as large as its ink. */
        float x, y, w, h;
        char c;
        /** Which string it belongs to. */
        int run;
    }

    private static final Map<Pic, Character> LETTERS = new IdentityHashMap<Pic, Character>();

    static {
        for (Letters l : new Letters[]{Letters.QUILL, Letters.PLAIN}) try {
            Field f = Letters.class.getDeclaredField("glyphs");
            f.setAccessible(true);
            Pic[] all = (Pic[]) f.get(l);
            for (int i = 0; i < all.length; i++) if (all[i] != null) LETTERS.put(all[i], (char) i);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Everything drawn since the last {@link #clean()}. */
    private final List<Mark> marks = new ArrayList<Mark>();
    private final List<float[]> leaves = new ArrayList<float[]>();
    private float[] cut;
    private int run;

    public Ruler(int wide, int high) {
        this.wide = wide;
        this.high = high;
    }

    public void clean() {
        marks.clear();
        leaves.clear();
        cut = null;
    }

    @Override
    protected void put(Pic p, float x, float y, float w, float h, int u, int v, int uw, int vh, int colour) {
        // What has all but gone is not read.
        if (colour >>> 24 < 40) return;
        Character c = LETTERS.get(p);
        if (c == null) {
            // Whatever a slip of paper is laid over is not read either.
            if (p == Pic.DOT && colour >>> 24 == 255 && w >= 8 && h >= 8) for (int i = marks.size() - 1; i >= 0; i--) {
                Mark m = marks.get(i);
                if (m.x + m.w > x && m.x < x + w && m.y + m.h > y && m.y < y + h) marks.remove(i);
            }
            if (p.w > 90 && p.h > 29 && uw == p.w && p.get(p.w / 2, p.h / 2) >>> 24 == 255) leaves.add(new float[]{x, y, x + w - 3, y + h - 3});
            return;
        }
        if (cut != null && (x + w > cut[2] || x < cut[0] || y + h > cut[3] || y < cut[1])) return;
        Mark m = new Mark(), was = marks.isEmpty() ? null : marks.get(marks.size() - 1);
        m.x = x;
        m.y = y;
        m.w = w;
        m.h = h;
        m.c = c;
        // A string goes on to the right, and not far: a space or two.
        m.run = was != null && x >= was.x + was.w && x - was.x - was.w < 12 * h / Math.max(1, p.h) && Math.abs(y - was.y) < 14 ? run : ++run;
        marks.add(m);
    }

    @Override
    protected void cut(float x, float y, float w, float h) {
        cut = new float[]{x, y, x + w, y + h};
    }

    @Override
    public void unclip() {
        cut = null;
    }

    @Override
    public float grain() {
        return 1;
    }

    private String said(int run) {
        StringBuilder b = new StringBuilder();
        Mark was = null;
        for (Mark m : marks) if (m.run == run) {
            if (was != null && m.x - was.x - was.w > 2) b.append(' ');
            b.append(m.c);
            was = m;
        }
        return "\"" + b + "\"";
    }

    public boolean says(String words) {
        Set<Integer> all = new TreeSet<Integer>();
        for (Mark m : marks) all.add(m.run);
        for (int r : all) if (said(r).contains(words)) return true;
        return false;
    }

    /** What is wrong with it: letters off the glass, letters over the edge of a leaf, and letters over others. */
    public List<String> wrong() {
        Set<String> out = new TreeSet<String>();
        for (Mark m : marks) {
            if (m.x < 1 || m.y < 1 || m.x + m.w > wide - 1 || m.y + m.h > high - 1) out.add(said(m.run) + " runs off the glass");
            for (int i = leaves.size() - 1; i >= 0; i--) {
                float[] l = leaves.get(i);
                if (m.x + m.w <= l[0] || m.x >= l[2] || m.y + m.h <= l[1] || m.y >= l[3]) continue;
                if (m.x < l[0] + 4 || m.x + m.w > l[2] - 4 || m.y < l[1] + 2 || m.y + m.h > l[3] - 2) out.add(said(m.run) + " runs off its leaf");
                break;
            }
        }
        for (int i = 0; i < marks.size(); i++) for (int j = i + 1; j < marks.size(); j++) {
            Mark a = marks.get(i), b = marks.get(j);
            if (a.run == b.run || a.x >= b.x + b.w || b.x >= a.x + a.w || a.y >= b.y + b.h || b.y >= a.y + a.h) continue;
            out.add(said(a.run) + " lies on " + said(b.run));
        }
        return new ArrayList<String>(out);
    }

    /** The middle of each thing on it that can be chosen, and what it is called. */
    public static List<Object[]> spots(Board b) {
        try {
            Field f = Board.class.getDeclaredField("before");
            f.setAccessible(true);
            List<Object[]> out = new ArrayList<Object[]>();
            for (Object s : (List<?>) f.get(b)) {
                float[] v = new float[4];
                String id = null;
                for (Field g : s.getClass().getDeclaredFields()) {
                    g.setAccessible(true);
                    if (g.getName().equals("id")) id = (String) g.get(s);
                    int at = Arrays.asList("x", "y", "w", "h").indexOf(g.getName());
                    if (at >= 0) v[at] = g.getFloat(s);
                }
                out.add(new Object[]{id, v[0] + v[2] / 2, v[1] + v[3] / 2, v});
            }
            return out;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
