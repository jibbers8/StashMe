package com.hoard.rpg.glass;

import com.hoard.engine.glass.Big;
import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.rpg.House;
import com.hoard.rpg.Lord;

/** How a lord is announced: his cloth comes down at the side of the picture, and beside it stand his name, what he is, and the words of his house. */
public final class Herald {
    private Herald() {
    }

    /** @param age seconds it has been there, and how many it has left */
    public static void draw(Canvas c, Lord l, float age, float left) {
        float a = Math.max(0, Math.min(1, left * 1.8f));
        if (a <= 0) return;
        House h = l.house;
        // Low on the left, clear of whoever is in the picture and of the words below.
        int wide = 30, high = 56, x = Math.max(18, c.wide / 12), y = c.high - c.high / 5 - high;
        float drop = Math.min(1, age / .55f);
        drop = 1 - (1 - drop) * (1 - drop) * (1 - drop);
        c.push(0, 0, a);
        c.clip(x - 6, y - 4, wide + 12, (high + 8) * drop);
        Cloth.draw(c, h, x, y, wide, high, age);
        c.unclip();
        int tx = x + wide + 14, ty = y + 6;
        float n = Math.max(0, Math.min(1, (age - .35f) * 2)), m = Math.max(0, Math.min(1, (age - .9f) * 1.6f)), o = Math.max(0, Math.min(1, (age - 1.7f) * 1.3f));
        c.push(-5 * (1 - n), 0, n);
        Big.rimmed(c, l.name, tx, ty, Inks.PALE);
        c.pop();
        int under = ty + 31;
        c.fill(tx, under - 3, Math.min(Letters.QUILL.width(l.name) * 2, 190) * n, 1, Inks.alpha(0xFF000000 | h.charge, .8f));
        Letters.PLAIN.rimmed(c, l.seat, tx, under + 2, Inks.alpha(Inks.PALE, m));
        Letters.PLAIN.rimmed(c, h.words, tx, under + 15, Inks.alpha(Inks.mix(0xFF000000 | h.charge, Inks.PALE, .25f), o));
        c.pop();
    }
}
