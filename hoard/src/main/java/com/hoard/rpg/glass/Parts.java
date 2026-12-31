package com.hoard.rpg.glass;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Hud;
import com.hoard.engine.glass.Icons;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Marks;
import com.hoard.engine.glass.Sheets;

/** Small things more than one page is made of. */
final class Parts {
    private Parts() {
    }

    /** Words run over as many lines as they need. The height they took. */
    static int words(Canvas c, String s, int x, int y, int wide, int ink) {
        int h = 0;
        for (String l : Letters.PLAIN.wrap(s, wide)) {
            Letters.PLAIN.draw(c, l, x, y + h, ink, Inks.WAX);
            h += 11;
        }
        return h;
    }

    static int title(Canvas c, String s, int x, int y, int wide, int ink) {
        int h = 0;
        for (String l : Letters.QUILL.wrap(s, wide)) {
            Letters.QUILL.draw(c, l, x, y + h, ink);
            h += 15;
        }
        return h + 3;
    }

    /** A dimple in the vellum with a thing in it. Null for nothing there, and dim for one we have only heard of. */
    static void thing(Canvas c, String icon, int x, int y, int size, float warm, boolean chosen, boolean dim) {
        c.fill(x + 1, y, size - 2, size, 0x30583C22);
        c.fill(x, y + 1, 1, size - 2, 0x30583C22);
        c.fill(x + size - 1, y + 1, 1, size - 2, 0x30583C22);
        c.fill(x + 1, y, size - 2, 1, 0x40281812);
        c.fill(x + 1, y + size - 1, size - 2, 1, 0x60FFF3D0);
        if (warm > .02f) c.fill(x + 1, y + 1, size - 2, size - 2, Inks.alpha(0xFFFFF0C4, warm * .5f));
        if (icon != null) c.pic(Icons.of(icon), x + (size - 16) / 2, y + (size - 16) / 2 - Math.round(warm), dim ? 0x38402A20 : -1);
        if (chosen) ring(c, x - 1, y - 1, size + 2, Inks.WAX);
    }

    static void ring(Canvas c, int x, int y, int size, int ink) {
        c.fill(x + 1, y, size - 2, 1, ink);
        c.fill(x + 1, y + size - 1, size - 2, 1, ink);
        c.fill(x, y + 1, 1, size - 2, ink);
        c.fill(x + size - 1, y + 1, 1, size - 2, ink);
    }

    /** One of the places on us, in iron, with a key or a word on it. */
    static void place(Canvas c, String icon, int x, int y, int size, String key, boolean chosen, float warm) {
        Hud.slot(c, x, y, size, chosen ? Inks.FLAME_DEEP : warm > .3f ? Inks.TALLOW_SHADE : 0);
        if (icon != null) c.pic(Icons.of(icon), x + (size - 16) / 2, y + (size - 16) / 2);
        if (key != null) com.hoard.engine.glass.Keys.draw(c, key, x + size / 2 - com.hoard.engine.glass.Keys.width(key) / 2, y + size - 5, 1, false);
    }

    /** How often the smith has seen to it. */
    static void pips(Canvas c, int level, int x, int y, int most) {
        for (int i = 0; i < most; i++) {
            c.fill(x + i * 6, y, 4, 4, i < level ? Inks.WAX : 0x50836A54);
            if (i < level) c.fill(x + i * 6, y, 4, 1, Inks.WAX_LIGHT);
        }
    }

    static void price(Canvas c, int ends, int x, int y, boolean enough) {
        c.pic(Marks.of("coin"), x, y - 1);
        Letters.PLAIN.draw(c, "" + ends, x + 11, y, enough ? Inks.INK : Inks.WAX);
    }

    static int priceWide(int ends) {
        return 11 + Letters.PLAIN.width("" + ends);
    }

    /** A wax seal with words on it. */
    static void seal(Canvas c, String s, int x, int y, int wide, boolean hot, boolean can) {
        c.pic(Sheets.wax(wide, 18, 7), x, y, !can ? 0xFFA89890 : hot ? -1 : 0xFFE4D8D8);
        Letters.PLAIN.middle(c, s, x + wide / 2, y + 5, !can ? 0xFFC8B0A0 : hot ? 0xFFFFF3DC : 0xFFF0D8BC);
    }
}
