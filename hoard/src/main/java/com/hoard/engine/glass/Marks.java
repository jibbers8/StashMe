package com.hoard.engine.glass;

import java.util.HashMap;
import java.util.Map;

/** Pictures too small to be icons: drawn here, each letter a colour. */
public final class Marks {
    private static final Map<String, Pic> ALL = new HashMap<String, Pic>();

    static {
        add("flask", "..kkk..", "..kwk..", "..kwk..", ".kkskk.", "ksssssk", "kSssssk", "kSSsssk", "kssssDk", "ksssDDk", ".kkkkk.");
        add("flask.empty", "..kkk..", "..kik..", "..kik..", ".kkikk.", "kIiiiik", "kIiiiik", "kiiiiik", "kiiiiik", "kiiiiik", ".kkkkk.");
        add("coin", "..kkkk..", ".kttttk.", "kTttttok", "kTtootok", "kttootok", "ktttttok", ".kooook.", "..kkkk..");
        // The three ways to be primed differ in shape as well as in colour.
        add("prime1", "...k...", "..kfk..", ".kfok..", ".kffok.", "kfyffok", "kfyyfok", "kffyfok", ".kfffk.", "..kkk..");
        add("prime2", "...k...", "..kck..", ".kCcck.", "kCCcccb", "kCcccbk", ".kccbk.", ".kcbk..", "..kk...", ".......");
        add("prime3", "...kkkk", "..kyyk.", ".kyyk..", "kyyykk.", "kkyyyyk", ".kyyyk.", ".kyyk..", "kyyk...", "kkk....");
        add("way", "....k....", "...kfk...", "..kfyfk..", ".kfykyfk.", "kfyk.kyfk", ".kfykyfk.", "..kfyfk..", "...kfk...", "....k....");
        add("seal", "..kkkkk..", ".krRrrrk.", "krRrrrrrk", "kRrkrkrrk", "krrrkrrdk", "krrkrkrdk", "krrrrrddk", ".krrrddk.", "..kkkkk..");
        add("done", "......kk", ".....krk", "kk..krrk", "krkkrrk.", "krrrrk..", ".krrk...", "..kk....");
        add("lock", "..kkkk..", ".kiiiik.", ".kikkik.", "kkkkkkkk", "kggggggk", "kgGkkggk", "kgggkggk", "kggggggk", "kkkkkkkk");
        add("up", "...k...", "..kfk..", ".kfffk.", "kfffffk", "kkkfkkk", "..kfk..", "..kkk..");
        add("pack", "...kkkkkkk...", "..kwkkkkkwk..", "..kwk...kwk..", ".kkkkkkkkkkk.", "klllllllllllk", "klwwwwwwwwwlk", "kwwwwwwwwwwwk", "kkwwwkGkwwwkk", "kqkkkkgkkkkqk", "kwwwwwkwwwwqk", "kwwwwwwwwwwqk", "kqqqqqqqqqqqk", ".kkkkkkkkkkk.");
        add("dot", ".r.", "rrr", ".r.");
    }

    private Marks() {
    }

    private static void add(String name, String... rows) {
        int w = 0;
        for (String s : rows) w = Math.max(w, s.length());
        Pic p = new Pic(w, rows.length);
        for (int y = 0; y < p.h; y++) for (int x = 0; x < rows[y].length(); x++) p.set(x, y, ink(rows[y].charAt(x)));
        ALL.put(name, p);
    }

    private static int ink(char c) {
        switch (c) {
            case 'k': return 0xFF17111A;
            case 'r': return Inks.WAX;
            case 'R': return Inks.WAX_LIGHT;
            case 'd': return Inks.WAX_DARK;
            case 'w': return 0xFFA06A3C;
            case 'l': return 0xFFCF9A5C;
            case 'q': return 0xFF6B4026;
            // Stoneware.
            case 's': return 0xFF8C6A4C;
            case 'S': return 0xFFC8A47A;
            case 'D': return 0xFF5E4432;
            case 'g': return 0xFFC08A2C;
            case 'G': return 0xFFFFF0AE;
            case 'i': return 0xB03A3844;
            case 'I': return 0xC0888A9A;
            case 't': return Inks.TALLOW;
            case 'T': return 0xFFFFF9E6;
            case 'o': return Inks.FLAME_DEEP;
            case 'f': return 0xFFF6B040;
            case 'y': return 0xFFFFF0A0;
            case 'c': return 0xFF8FD4E8;
            case 'C': return 0xFFEFFFFF;
            case 'b': return 0xFF3C78A0;
            default: return 0;
        }
    }

    public static Pic of(String name) {
        Pic p = ALL.get(name);
        if (p == null) throw new IllegalArgumentException("no mark called " + name);
        return p;
    }
}
