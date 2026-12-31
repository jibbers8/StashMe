package com.hoard.engine.glass;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What the squire has drawn on the map himself, where he came upon something, and the few words he put to it. They are in
 * assets/hoard/glass/sketches.txt: ink, laid on thin or thick, and a little colour where it mattered to him.
 */
public final class Sketches {
    public static final class Sketch {
        public final String words;
        public final Pic pic = new Pic(16, 14);

        Sketch(String words) {
            this.words = words;
        }
    }

    private static final Map<String, Sketch> ALL = new LinkedHashMap<String, Sketch>();

    static {
        try (InputStream in = Sketches.class.getResourceAsStream("/assets/hoard/glass/sketches.txt")) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            Sketch of = null;
            int y = 0;
            for (String l; (l = r.readLine()) != null; ) {
                if (l.startsWith("/") || l.isEmpty()) continue;
                if (l.startsWith("=")) {
                    int bar = l.indexOf('|');
                    ALL.put(l.substring(1, bar).trim(), of = new Sketch(l.substring(bar + 1).trim()));
                    y = 0;
                } else if (of != null && y < 14) {
                    for (int x = 0; x < l.length() && x < 16; x++) of.pic.set(x, y, ink(l.charAt(x), x, y));
                    y++;
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("sketches", e);
        }
    }

    private Sketches() {
    }

    private static int ink(char c, int x, int y) {
        switch (c) {
            case 'k': return (x * 7 + y * 3) % 5 == 0 ? 0xFF4A3630 : 0xFF2A1C1E;
            case 'h': return 0xB06A4E3C;
            case 'w': return 0xFFF6EACB;
            case 'r': return 0xFFA8332C;
            case 'y': return 0xFFE8A83C;
            case 'o': return (x + y) % 3 == 0 ? 0xFFCC8A3A : 0xFFB4602C;
            case 'v': return (x * 3 + y) % 5 == 0 ? 0xFF8A6AA8 : 0xFFA584BC;
            case 'b': return 0xC05E8A96;
            case 'g': return (x + y * 2) % 5 == 0 ? 0xFF7E8A48 : 0xFF98A05C;
            default: return 0;
        }
    }

    /** By the mark it has in the country, "aside oak"; null for what he has not found worth drawing. */
    public static Sketch of(String mark) {
        return ALL.get(mark);
    }

    public static Iterable<String> marks() {
        return ALL.keySet();
    }
}
