package com.hoard.rpg.glass;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Pic;
import com.hoard.rpg.Holds;
import com.hoard.rpg.House;
import com.hoard.rpg.story.Facts;

import java.util.EnumMap;
import java.util.Map;

/** A house's cloth on the glass, hanging from its pole. */
public final class Cloth {
    private static final Map<House, Pic> SHIELDS = new EnumMap<House, Pic>(House.class);

    private Cloth() {
    }

    /** All five in a row, as they stand now: whoever has won his seat from the Queen's own hand is among them. */
    public static Pic[] row(Facts f) {
        Pic[] l = new Pic[5];
        int n = 0;
        for (House h : House.values()) if (h != House.OURS) l[n++] = shield(Holds.fallen(h, f) ? null : h == House.CROWN && f.flag("crown.mine") ? House.OURS : h);
        return l;
    }

    private static Pic bare;

    /** The house's shield, as small as it can still be told from the others: thirteen by fifteen. Null is one that has been painted over. */
    public static Pic shield(House h) {
        if (h == null) return bare == null ? bare = paint(null) : bare;
        Pic p = SHIELDS.get(h);
        if (p != null) return p;
        SHIELDS.put(h, p = paint(h));
        return p;
    }

    private static Pic paint(House h) {
        Pic p = new Pic(13, 15);
        for (int y = 0; y < 15; y++) {
            int in = y < 9 ? 0 : y < 11 ? 1 : y == 11 ? 2 : y == 12 ? 3 : y == 13 ? 4 : 5;
            for (int x = in; x < 13 - in; x++) {
                boolean rim = x == in || x == 12 - in || y == 0 || y == 14 || y > 10 && (x == in + 1 || x == 11 - in);
                int m = h != null && x > 1 && x < 11 && y > 1 && y < 11 ? h.ink(h.arms[y - 2].charAt(x - 2)) : 0;
                int bare = h == null ? x % 4 == 2 ? 0xFF84704F : 0xFF957F5E : 0xFF000000 | h.field;
                p.set(x, y, rim ? x + y < 12 ? 0xFF9A9082 : 0xFF3A343C : m != 0 ? m : Inks.mix(bare, 0xFF0E0A12, y * .022f));
            }
        }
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

    /** While the country is being put together: one candle on the floor of a dark hall, as much as it shows of what hangs there, and what that house says of itself. */
    public static void waiting(Canvas c, House h, float t, String words) {
        c.fill(0, 0, c.wide, c.high, Inks.NIGHT);
        int x = c.wide / 2, foot = c.high / 2 + 46, wide = 48, high = 96, top = foot - 24 - high;
        draw(c, h, x - wide / 2, top, wide, high, t * .7f);
        // The light comes from below and does not get far; it breathes as the flame does.
        float flick = .04f * (float) (Math.sin(t * 7.3) + Math.sin(t * 11.9) * .6);
        for (int j = 0; j < high + 8; j += 2) for (int i = -wide / 2 - 4; i < wide / 2 + 4; i += 4) {
            double dx = (i + 2) / 34., dy = (high - j) / 88.;
            c.fill(x + i, top - 2 + j, 4, 2, Inks.alpha(Inks.NIGHT, (float) Math.min(.97, .1 + flick + Math.sqrt(dx * dx * .5 + dy * dy) * .95)));
        }
        for (int j = -22; j < 12; j += 2) for (int i = 1; i < 6; i++) {
            float half = (float) Math.sqrt(Math.max(0, 1 - j * j / (j < 0 ? 500. : 130.))) * 9 * i;
            c.fill(x - half, foot + j, half * 2, 2, 0x05F0A040);
        }
        c.fill(x - 2, foot - 13, 4, 13, Inks.TALLOW);
        c.fill(x + 1, foot - 12, 1, 12, Inks.TALLOW_SHADE);
        c.fill(x - 6, foot, 12, 2, Inks.IRON_LIGHT);
        c.fill(x - 4, foot + 2, 8, 1, Inks.IRON);
        c.pic(com.hoard.engine.glass.Sheets.flame(t, 3), x - 4, foot - 22);
        com.hoard.engine.glass.Letters f = com.hoard.engine.glass.Letters.PLAIN;
        f.middle(c, words.isEmpty() ? h.words + "." : words, x, foot + 12, 0xFF8A7862);
    }
}
