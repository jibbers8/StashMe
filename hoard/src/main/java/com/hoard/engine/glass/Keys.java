package com.hoard.engine.glass;

/** A key of the keyboard or the mouse, as a little cap with its letter on it. */
public final class Keys {
    private static final int H = 12;
    private static final Pic CAP = cap(false), DOWN = cap(true);
    private static final Pic[] MOUSE = {mouse(0), mouse(1), mouse(2), mouse(3)};

    private Keys() {
    }

    private static Pic cap(boolean down) {
        Pic p = new Pic(9, H);
        int top = down ? 1 : 0;
        p.fill(1, top, 7, H - top, 0xFF100C12).fill(0, top + 1, 9, H - 2 - top, 0xFF100C12);
        p.fill(1, top + 1, 7, H - 2 - top, down ? 0xFFF0C868 : 0xFFE4D3AB);
        p.fill(2, top + 1, 5, 1, down ? 0xFFFFE8A8 : 0xFFF8EED2);
        if (!down) p.fill(1, H - 3, 7, 2, 0xFF94805E).fill(1, H - 3, 1, 1, 0xFFB8A57E).fill(7, H - 3, 1, 1, 0xFFB8A57E);
        return p;
    }

    private static Pic mouse(int which) {
        String[] r = {"..kkkkk..", ".kaakbbk.", "kaaakbbbk", "kaaacbbbk", "kaaacbbbk", "kkkkkkkkk", "kpppppppk", "kpppppppk", "kpppppppk", ".kpppppk.", "..kkkkk.."};
        Pic p = new Pic(9, 11);
        for (int y = 0; y < 11; y++)
            for (int x = 0; x < 9; x++) {
                char c = r[y].charAt(x);
                if (c == '.') continue;
                boolean lit = c == 'a' && which == 1 || c == 'b' && which == 2 || c == 'c' && which == 3;
                p.set(x, y, c == 'k' ? 0xFF100C12 : lit ? Inks.FLAME_DEEP : c == 'p' ? y > 8 ? 0xFFB8A57E : 0xFFE4D3AB : c == 'c' ? 0xFF100C12 : 0xFFCDBB92);
            }
        return p;
    }

    private static Pic mouse(String key) {
        return key.equals("LMB") ? MOUSE[1] : key.equals("RMB") ? MOUSE[2] : key.equals("WHEEL") || key.equals("MMB") ? MOUSE[3] : key.equals("MOUSE") ? MOUSE[0] : null;
    }

    public static int width(String key) {
        return mouse(key) != null ? 9 : Math.max(9, Letters.PLAIN.width(key) + 6);
    }

    public static void draw(Canvas c, String key, float x, float y, float alpha, boolean down) {
        int tint = Inks.alpha(-1, alpha);
        Pic m = mouse(key);
        if (m != null) {
            c.pic(m, x, y + (down ? 1 : 0), tint);
            return;
        }
        int w = width(key);
        Pic p = down ? DOWN : CAP;
        c.part(p, x, y, 4, H, 0, 0, 4, H, tint);
        c.part(p, x + 4, y, w - 8, H, 4, 0, 1, H, tint);
        c.part(p, x + w - 4, y, 4, H, 5, 0, 4, H, tint);
        Letters.PLAIN.draw(c, key, x + (w - Letters.PLAIN.width(key) + 1) / 2, y + (down ? 3 : 2), Inks.alpha(0xFF2A1F22, alpha));
    }
}
