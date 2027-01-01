package com.hoard.rpg.glass;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Pic;
import com.hoard.rpg.House;

import java.util.EnumMap;
import java.util.Map;

/** A house's cloth on the glass, hanging from its pole. */
public final class Cloth {
    private static final Map<House, Pic> SHIELDS = new EnumMap<House, Pic>(House.class);

    private Cloth() {
    }

    /** The house's shield, as small as it can still be told from the others: thirteen by fifteen. */
    public static Pic shield(House h) {
        Pic p = SHIELDS.get(h);
        if (p != null) return p;
        p = new Pic(13, 15);
        for (int y = 0; y < 15; y++) {
            int in = y < 9 ? 0 : y < 11 ? 1 : y == 11 ? 2 : y == 12 ? 3 : y == 13 ? 4 : 5;
            for (int x = in; x < 13 - in; x++) {
                boolean rim = x == in || x == 12 - in || y == 0 || y == 14 || y > 8 && (x <= in + 1 || x >= 11 - in) && y > 10;
                int m = x > 1 && x < 11 && y > 1 && y < 11 ? h.ink(h.arms[y - 2].charAt(x - 2)) : 0;
                p.set(x, y, rim ? x + y < 12 ? 0xFF9A9082 : 0xFF3A343C : m != 0 ? m : 0xFF000000 | Inks.mix(0xFF000000 | h.field, 0xFF0E0A12, y * .025f));
            }
        }
        SHIELDS.put(h, p);
        return p;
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
