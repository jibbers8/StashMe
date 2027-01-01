package com.hoard.rpg.glass;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.rpg.House;

/** A house's cloth on the glass, hanging from its pole. */
public final class Cloth {
    private Cloth() {
    }

    public static void draw(Canvas c, House h, int x, int y, int wide, int high, float time) {
        c.fill(x - 3, y, wide + 6, 2, 0xFF6A4A2E);
        c.fill(x - 3, y, wide + 6, 1, 0xFF8E683F);
        int[] p = h.cloth(wide, high - 3);
        for (int i = 0; i < wide; i++) {
            // It moves as one piece, a little more towards the foot.
            for (int j = 0, from; j < high - 3; ) {
                int col = p[j * wide + i];
                from = j;
                while (j < high - 3 && p[j * wide + i] == col) j++;
                if (col >>> 24 == 0) continue;
                float fold = (float) Math.sin(i * .55 + time * 1.3) * .5f + .5f;
                c.fill(x + i, y + 2 + from, 1, j - from, Inks.mix(col, 0xFF0E0A12, .28f * fold));
            }
        }
    }
}
