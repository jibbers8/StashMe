package com.hoard.engine.glass;

/** The colours everything on the glass is made of: ink, vellum, candle-wax and iron, and what each spell and danger looks like. */
public final class Inks {
    public static final int INK = 0xFF1C1520, INK_SOFT = 0xFF4A3A3C, INK_FAINT = 0xFF67513F,
            VELLUM = 0xFFDEC79A, VELLUM_LIGHT = 0xFFEFDDB4, VELLUM_SHADE = 0xFFC4A677, VELLUM_STAIN = 0xFFA07F54, VELLUM_EDGE = 0xFF6E5138,
            WAX = 0xFFA82C26, WAX_LIGHT = 0xFFD9543F, WAX_DARK = 0xFF68171C, TALLOW = 0xFFE9DDBE, TALLOW_SHADE = 0xFFB9A584,
            IRON = 0xFF2A2B34, IRON_DARK = 0xFF15151C, IRON_LIGHT = 0xFF565B6B, IRON_EDGE = 0xFF8C93A4,
            FLAME = 0xFFFFE28A, FLAME_DEEP = 0xFFF09A35, FLAME_RED = 0xFFC8501F,
            PALE = 0xFFF3E9D2, DIM = 0xFFB5A68F, MOSS = 0xFF8C9A44, RED = 0xFFE0563C, NIGHT = 0xFF0E0B14;

    private Inks() {
    }

    public static int alpha(int c, float a) {
        int k = Math.round((c >>> 24) * Math.max(0, Math.min(1, a)));
        return k << 24 | c & 0xFFFFFF;
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int s = 0; s < 32; s += 8) r |= Math.round((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * t) << s;
        return r;
    }

    public static int times(int c, int t) {
        int r = 0;
        for (int s = 0; s < 32; s += 8) r |= (c >>> s & 255) * (t >>> s & 255) / 255 << s;
        return r;
    }

    public static int over(int under, int c) {
        int a = c >>> 24, b = under >>> 24;
        if (a == 255 || b == 0) return c;
        if (a == 0) return under;
        int out = a + b * (255 - a) / 255, r = out << 24;
        for (int s = 0; s < 24; s += 8) r |= ((c >> s & 255) * a + (under >> s & 255) * b * (255 - a) / 255) / Math.max(1, out) << s;
        return r;
    }
}
