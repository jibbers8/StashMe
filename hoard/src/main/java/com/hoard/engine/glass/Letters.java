package com.hoard.engine.glass;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Our own two hands of writing, drawn a pixel at a time in assets/hoard/glass: QUILL for headings, PLAIN for everything one has to read.
 * In any text, *so* is in the second colour and [E] is a key to press, [LMB], [RMB] and [WHEEL] the mouse.
 */
public final class Letters {
    /** For headings. Capitals are 12 high. */
    public static final Letters QUILL = new Letters("quill", 12, 17, 1, 4);
    /** For reading. Capitals are 7 high, and lines are 11 apart. */
    public static final Letters PLAIN = new Letters("plain", 7, 11, 1, 3);

    /** How high a capital is, how far apart lines are, how far apart letters are and how wide a space is. */
    public final int tall, line, gap, space;
    private final Pic[] glyphs = new Pic[0x2200], rims = new Pic[0x2200];
    private final int[] tops = new int[0x2200];

    private Letters(String file, int tall, int line, int gap, int space) {
        this.tall = tall;
        this.line = line;
        this.gap = gap;
        this.space = space;
        try (InputStream in = Letters.class.getResourceAsStream("/assets/hoard/glass/" + file + ".txt")) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            List<String> rows = new ArrayList<String>();
            char of = 0;
            int top = 0;
            // Either "a ..#/.#." with a letter on a line, or "=a 4" and then its rows, the first of them 4 down.
            for (String l; (l = r.readLine()) != null; ) {
                if (l.length() > 3 && l.charAt(0) == '=' && l.charAt(2) == ' ' && Character.isDigit(l.charAt(3))) {
                    if (of != 0) add(of, top, rows);
                    rows.clear();
                    of = l.charAt(1);
                    top = Integer.parseInt(l.substring(3).trim());
                } else if (l.length() > 2 && l.charAt(1) == ' ') add(l.charAt(0), 0, Arrays.asList(l.substring(2).split("/")));
                else if (!l.isEmpty()) rows.add(l);
            }
            if (of != 0) add(of, top, rows);
        } catch (IOException e) {
            throw new IllegalStateException(file, e);
        }
    }

    private void add(char c, int top, List<String> rows) {
        int w = 0;
        for (String s : rows) w = Math.max(w, s.length());
        Pic p = new Pic(w, rows.size()), rim = new Pic(w + 2, rows.size() + 3);
        for (int y = 0; y < p.h; y++) for (int x = 0; x < rows.get(y).length(); x++) if (rows.get(y).charAt(x) == '#') p.set(x, y, -1);
        for (int y = 0; y < rim.h; y++)
            for (int x = 0; x < rim.w; x++) {
                boolean near = false;
                for (int a = -1; a <= 1; a++) for (int b = -2; b <= 1; b++) near |= p.get(x - 1 + a, y - 1 + b) != 0;
                if (near) rim.set(x, y, -1);
            }
        glyphs[c] = p;
        rims[c] = rim;
        tops[c] = top;
    }

    public boolean has(char c) {
        return c == ' ' || c < glyphs.length && glyphs[c] != null;
    }

    private int wide(char c) {
        return c == ' ' ? space : glyphs[has(c) ? c : '?'].w + gap;
    }

    /** How wide it is, markings not counted. */
    public int width(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '*') continue;
            int end = c == '[' ? s.indexOf(']', i) : -1;
            if (end > 0) {
                w += Keys.width(s.substring(i + 1, end)) + 1;
                i = end;
            } else w += wide(c);
        }
        return Math.max(0, w - (w > 0 ? gap : 0));
    }

    public int draw(Canvas c, String s, float x, float y, int colour) {
        return draw(c, s, x, y, colour, colour, 0);
    }

    public int draw(Canvas c, String s, float x, float y, int colour, int second) {
        return draw(c, s, x, y, colour, second, 0);
    }

    /** With a dark rim all round, to be read over anything at all. */
    public int rimmed(Canvas c, String s, float x, float y, int colour) {
        return draw(c, s, x, y, colour, Inks.alpha(Inks.FLAME, (colour >>> 24) / 255f), Inks.alpha(0xFF120D16, (colour >>> 24) / 255f * .85f));
    }

    public void middle(Canvas c, String s, float x, float y, int colour) {
        draw(c, s, x - width(s) / 2, y, colour);
    }

    /** A few letters round a place, at any size. For what is on the move: what stands still is drawn a pixel for a pixel. */
    public void stamp(Canvas c, String s, float x, float y, float times, int colour, int rim) {
        float left = x - width(s) * times / 2, top = y - tall * times / 2;
        for (int pass = 0; pass < 2; pass++) {
            float at = left;
            for (int i = 0; i < s.length(); i++) {
                char k = has(s.charAt(i)) ? s.charAt(i) : '?';
                if (k != ' ') {
                    if (pass == 0) c.big(rims[k], at - times, top + (tops[k] - 1) * times, times, rim);
                    else c.big(glyphs[k], at, top + tops[k] * times, times, colour);
                }
                at += wide(k) * times;
            }
        }
    }

    public int draw(Canvas c, String s, float x, float y, int colour, int second, int rim) {
        float at = x;
        // Rims first, all of them, or each would lie over the letter before it.
        for (int pass = rim >>> 24 == 0 ? 1 : 0; pass < 2; pass++) {
            at = x;
            boolean marked = false;
            for (int i = 0; i < s.length(); i++) {
                char k = s.charAt(i);
                if (k == '*') {
                    marked = !marked;
                    continue;
                }
                int end = k == '[' ? s.indexOf(']', i) : -1;
                if (end > 0) {
                    String key = s.substring(i + 1, end);
                    if (pass == 1) Keys.draw(c, key, at, y + tall / 2 - 5, (colour >>> 24) / 255f, false);
                    at += Keys.width(key) + 1;
                    i = end;
                    continue;
                }
                if (k != ' ') {
                    int g = has(k) ? k : '?';
                    if (pass == 0) c.pic(rims[g], at - 1, y + tops[g] - 1, rim);
                    else c.pic(glyphs[g], at, y + tops[g], marked ? second : colour);
                }
                at += wide(k);
            }
        }
        return Math.round(at - x);
    }

    /** In lines no wider than this. A mark left open at the end of a line is opened again on the next. */
    public List<String> wrap(String s, int width) {
        List<String> out = new ArrayList<String>();
        for (String part : s.split("\n")) {
            String line = "";
            for (String word : part.split(" ")) {
                String more = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && width(more) > width) {
                    boolean open = odd(line);
                    out.add(open ? line + "*" : line);
                    more = open ? "*" + word : word;
                }
                line = more;
            }
            out.add(line);
        }
        return out;
    }

    /** The same, and broken so that no line is left with one word on it. */
    public List<String> even(String s, int width) {
        List<String> l = wrap(s, width);
        if (l.size() > 1) for (int i = width - 8; i > 60; i -= 8) {
            List<String> m = wrap(s, i);
            if (m.size() > l.size()) break;
            l = m;
        }
        return l;
    }

    /** In the middle and with a rim, in as many lines as that takes. How high they stand. */
    public int spread(Canvas c, String s, float x, float y, int width, int colour) {
        int high = 0, apart = line + (this == PLAIN ? 1 : 0);
        for (String l : even(s, width)) {
            rimmed(c, l, x - width(l) / 2, y + high, colour);
            high += apart;
        }
        return high;
    }

    /** As much of its beginning as there is room for. Only for what somebody else has written: our own words have to fit. */
    public String head(String s, int width) {
        if (width(s) <= width) return s;
        int n = s.length();
        while (n > 0 && width(s.substring(0, n) + "..") > width) n--;
        return s.substring(0, n) + "..";
    }

    /** As much of its end as there is room for. */
    public String tail(String s, int width) {
        if (width(s) <= width) return s;
        int n = 0;
        while (n < s.length() && width(".." + s.substring(n)) > width) n++;
        return ".." + s.substring(n);
    }

    private static boolean odd(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '*') n++;
        return (n & 1) == 1;
    }
}
