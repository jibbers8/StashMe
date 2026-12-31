package com.hoard.engine.glass;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A 16 x 16 picture of every single thing there is. They are drawn in assets/hoard/glass/icons.txt with a letter for what each pixel is
 * made of; the light (from the top left, as on everything on the glass) and the dark line round the outside are put in here, so that all
 * of them look as if one hand had drawn them. A capital is that material where it catches the light.
 */
public final class Icons {
    /** Dark, middling, light and brightest of each. */
    private static final Map<Character, int[]> MADE_OF = new HashMap<Character, int[]>();

    static {
        made('s', 0x5C6A80, 0x97A5B8, 0xCBD6E0, 0xF8FCFF);
        made('i', 0x23242C, 0x434755, 0x6C7385, 0xA5AEBE);
        made('w', 0x4B2C1E, 0x78492B, 0xA06A3C, 0xCF9A5C);
        made('l', 0x35201A, 0x5A3527, 0x7F4E36, 0xAB7550);
        made('g', 0x7C4A18, 0xC08A2C, 0xEBC258, 0xFFF0AE);
        made('r', 0x5E1420, 0x9E2A2B, 0xD0503C, 0xF79A72);
        made('f', 0xD0601C, 0xF6A030, 0xFFD45C, 0xFFF8C8);
        made('o', 0x9C3A18, 0xD8661F, 0xF39A38, 0xFFD070);
        made('c', 0x3C78A0, 0x74BAD4, 0xB4E6EE, 0xF6FFFF);
        made('b', 0x27407C, 0x3F6CB4, 0x6FA5DC, 0xC4E4FA);
        made('p', 0x402462, 0x6E3F9C, 0xA06CCB, 0xDDB6F4);
        made('m', 0x30441F, 0x587630, 0x8CA544, 0xCBD87A);
        made('v', 0x9A7F58, 0xCDB386, 0xEAD9B0, 0xFFF9E2);
        made('t', 0xB59A72, 0xE0CFA8, 0xF5EBCF, 0xFFFFF4);
        made('e', 0x45434E, 0x716F7A, 0x9D9CA2, 0xD0CFCB);
        made('h', 0xA84A66, 0xDB7F92, 0xF5B4B6, 0xFFE4DC);
        made('d', 0x3A2A22, 0x5C4434, 0x7E624A, 0xA88A68);
        made('k', 0x120D16, 0x1C1520, 0x332838, 0x5A4A5E);
    }

    private static final Map<String, Pic> ALL = new HashMap<String, Pic>();
    private static final Pic MISSING = new Pic(16, 16).fill(5, 3, 6, 2, Inks.WAX).fill(9, 5, 2, 3, Inks.WAX).fill(7, 8, 2, 2, Inks.WAX).fill(7, 12, 2, 2, Inks.WAX);

    static {
        try (InputStream in = Icons.class.getResourceAsStream("/assets/hoard/glass/icons.txt")) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String of = null;
            List<String> rows = new ArrayList<String>();
            for (String l; ; ) {
                l = r.readLine();
                if (l == null || l.startsWith("=")) {
                    if (of != null) ALL.put(of, draw(rows));
                    if (l == null) break;
                    of = l.substring(1).trim();
                    rows.clear();
                } else if (!l.isEmpty()) rows.add(l);
            }
        } catch (IOException e) {
            throw new IllegalStateException("icons", e);
        }
    }

    private Icons() {
    }

    private static void made(char c, int dark, int mid, int light, int bright) {
        MADE_OF.put(c, new int[]{0xFF000000 | dark, 0xFF000000 | mid, 0xFF000000 | light, 0xFF000000 | bright});
    }

    public static boolean has(String id) {
        return ALL.containsKey(id);
    }

    public static Set<String> names() {
        return ALL.keySet();
    }

    /** "weapon.heron", "spell.rime", "charm.kettle", "item.bellows"... A question mark in red if nobody drew it. */
    public static Pic of(String id) {
        Pic p = ALL.get(id);
        return p == null ? MISSING : p;
    }

    private static Pic draw(List<String> rows) {
        int w = 0;
        for (String s : rows) w = Math.max(w, s.length());
        int ox = (16 - w) / 2, oy = (16 - rows.size() + 1) / 2;
        char[] at = new char[256];
        for (int y = 0; y < rows.size(); y++)
            for (int x = 0; x < rows.get(y).length(); x++) {
                char c = rows.get(y).charAt(x);
                if (c != '.' && ox + x >= 0 && ox + x < 16 && oy + y >= 0 && oy + y < 16) at[ox + x + (oy + y) * 16] = c;
            }
        Pic p = new Pic(16, 16);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                char c = at[x + y * 16];
                if (c == 0) {
                    boolean near = same(at, x - 1, y) != 0 || same(at, x + 1, y) != 0 || same(at, x, y - 1) != 0 || same(at, x, y + 1) != 0;
                    if (near) p.set(x, y, 0xFF17111A);
                    continue;
                }
                char k = Character.toLowerCase(c);
                int[] ramp = MADE_OF.get(k);
                if (ramp == null) throw new IllegalStateException("an icon is made of " + c);
                boolean lit = same(at, x, y - 1) != k || same(at, x - 1, y) != k, dark = same(at, x, y + 1) != k || same(at, x + 1, y) != k;
                p.set(x, y, ramp[c != k ? 3 : lit && !dark ? 2 : dark && !lit ? 0 : 1]);
            }
        return p;
    }

    private static char same(char[] at, int x, int y) {
        return x < 0 || y < 0 || x > 15 || y > 15 ? 0 : Character.toLowerCase(at[x + y * 16]);
    }
}
