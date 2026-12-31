package com.hoard.rpg.glass;

import com.hoard.engine.glass.Canvas;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.glass.Marks;
import com.hoard.engine.glass.Pic;
import com.hoard.engine.glass.Sheets;
import com.hoard.engine.glass.Sketches;
import com.hoard.engine.land.Places;
import com.hoard.rpg.Lands;

/** A window on to the {@link Chart}: where it is looking, how closely, and what is written on it. */
final class ChartView {
    final Chart chart;
    final Places places;
    float atX, atZ, times = 1;
    private boolean placed;
    private float dragX, dragY;
    boolean dragging;

    ChartView(Chart chart, Places places) {
        this.chart = chart;
        this.places = places;
    }

    float glassX(int x, int w, double wx) {
        return x + w / 2f + ((float) wx / 2 - atX) * times;
    }

    float glassY(int y, int h, double wz) {
        return y + h / 2f + ((float) wz / 2 - atZ) * times;
    }

    void wheel(int up, Canvas c) {
        float least = c != null && c.grain() >= 2 ? .5f : 1;
        times = up > 0 ? Math.min(3, times < 1 ? 1 : times + 1) : times > 1 ? times - 1 : least;
    }

    void take(float mx, float my) {
        dragging = true;
        dragX = mx;
        dragY = my;
    }

    void move(float mx, float my) {
        if (!dragging) return;
        atX -= (mx - dragX) / times;
        atZ -= (my - dragY) / times;
        dragX = mx;
        dragY = my;
    }

    void draw(Canvas c, Bag bag, int x, int y, int w, int h, float time) {
        if (!placed) {
            placed = true;
            atX = (float) bag.x / 2;
            atZ = (float) bag.z / 2;
        }
        // Never further than its own edge, unless all of it is on the glass.
        float halfX = w / 2f / times, halfZ = h / 2f / times;
        atX = halfX * 2 >= Chart.SIZE ? Chart.SIZE / 2f : Math.max(halfX, Math.min(Chart.SIZE - halfX, atX));
        atZ = halfZ * 2 >= Chart.SIZE ? Chart.SIZE / 2f : Math.max(halfZ, Math.min(Chart.SIZE - halfZ, atZ));
        c.clip(x, y, w, h);
        float g = c.grain(), px = Math.round((x + w / 2f - atX * times) * g) / g, py = Math.round((y + h / 2f - atZ * times) * g) / g;
        c.big(chart.shown(), px, py, times, -1);
        java.util.Set<String> written = new java.util.HashSet<String>();
        java.util.List<int[]> taken = new java.util.ArrayList<int[]>();
        for (int pass = 0; pass < 2; pass++) for (Places.Place p : places.all) {
            Lands.Land l = Lands.of(p.name);
            if (l == null || l.small != (pass == 1) || written.contains(p.name) || p.name.equals("lair vesper") || !chart.saw((int) p.x / Chart.CELL, (int) p.z / Chart.CELL)) continue;
            // From far off, only the large ones.
            if (l.small && times < 1) continue;
            float gx = glassX(x, w, p.x), gy = glassY(y, h, p.z);
            if (gx < x || gy < y || gx > x + w || gy > y + h) continue;
            Letters f = l.small ? Letters.PLAIN : Letters.QUILL;
            boolean lair = p.name.startsWith("lair");
            int len = f.width(l.name), lx = Math.round(gx - len / 2f), ly = Math.round(gy + (lair ? 8 : l.small ? -14 : -6));
            // Two names never lie on top of each other; the large ones come first in the list.
            boolean clash = false;
            for (int[] o : taken) if (lx < o[2] && lx + len > o[0] && ly < o[3] && ly + f.tall > o[1]) clash = true;
            if (clash) continue;
            written.add(p.name);
            taken.add(new int[]{lx - 2, ly - 1, lx + len + 2, ly + f.tall + 1});
            f.draw(c, l.name, lx, ly, lair ? Inks.WAX : 0xFF2A1C1E, -1, 0xC0E8D4A4);
        }
        for (Places.Place p : places.like("stones ")) if (chart.saw((int) p.x / Chart.CELL, (int) p.z / Chart.CELL)) c.pic(STONES, Math.round(glassX(x, w, p.x)) - 4, Math.round(glassY(y, h, p.z)) - 4);
        // His own drawings, of what he has found; and what he put to them, if there is room.
        for (String f : bag.tale.flags("found.")) {
            String[] at = f.split(":");
            Sketches.Sketch d = Sketches.of(at[0]);
            if (d == null) continue;
            Places.Place p = places.one(at[0]);
            if (at.length < 3 && p == null) continue;
            float gx = glassX(x, w, at.length < 3 ? p.x : Integer.parseInt(at[1])), gy = glassY(y, h, at.length < 3 ? p.z : Integer.parseInt(at[2]));
            c.pic(d.pic, Math.round(gx) - 8, Math.round(gy) - 9);
            if (times < 1) continue;
            int line = Math.round(gy) + 7;
            java.util.List<String> words = Letters.PLAIN.wrap(d.words, 82);
            boolean clash = false;
            for (int[] o : taken) if (gx - 41 < o[2] && gx + 41 > o[0] && line < o[3] && line + words.size() * 10 > o[1]) clash = true;
            if (clash) continue;
            taken.add(new int[]{Math.round(gx) - 42, line - 1, Math.round(gx) + 42, line + words.size() * 10 + 1});
            for (String s : words) {
                Letters.PLAIN.draw(c, s, Math.round(gx - Letters.PLAIN.width(s) / 2f), line, 0xFF5A3A34, -1, 0xA0E8D4A4);
                line += 10;
            }
        }
        if (bag.way != null) {
            float gx = Math.max(x + 6, Math.min(x + w - 6, glassX(x, w, bag.way[0]))), gy = Math.max(y + 6, Math.min(y + h - 6, glassY(y, h, bag.way[2])));
            Pic m = Marks.of("seal");
            c.pic(m, gx - m.w / 2f, gy - m.h / 2f + (float) Math.sin(time * 3));
        }
        c.unclip();
    }

    /** Us: a bead of wax with a point on it. */
    void us(Canvas c, Bag bag, int x, int y, int w, int h, float time) {
        float gx = Math.round(glassX(x, w, bag.x)), gy = Math.round(glassY(y, h, bag.z));
        if (gx < x + 3 || gy < y + 3 || gx > x + w - 3 || gy > y + h - 3) return;
        double a = Math.toRadians(bag.yaw);
        for (int k = 0; k < 2; k++) for (float d = 9; d >= 0; d -= .5f) {
            float r = Math.max(0, 3.2f - d * .3f) + (k == 0 ? 1 : 0);
            int s = Math.max(1, Math.round(r * 2));
            c.fill(Math.round(gx - Math.sin(a) * d - s / 2f), Math.round(gy + Math.cos(a) * d - s / 2f), s, s, k == 0 ? 0xFF17111A : d < 1.5f ? Inks.WAX_LIGHT : Inks.WAX);
        }
    }

    private static final Pic STONES = new Pic(9, 8);

    static {
        String[] r = {"..k...k..", ".kek.kek.", ".kek.kek.", ".kdk.kdk.", "kkkk.kkkk", "kekk.kdek", "kdk...kdk", ".k.....k."};
        for (int y = 0; y < 8; y++) for (int x = 0; x < 9; x++) {
            char c = r[y].charAt(x);
            STONES.set(x, y, c == 'k' ? 0xFF2A1C1E : c == 'e' ? 0xFFB8B4A8 : c == 'd' ? 0xFF8A867E : 0);
        }
    }

    /** A hearth that is lit. */
    static void hearth(Canvas c, float gx, float gy, float time, int seed, boolean hot) {
        c.fill(Math.round(gx) - 4, Math.round(gy) + 1, 9, 3, 0xFF2A1C1E);
        c.pic(Sheets.flame(time, seed), Math.round(gx) - Sheets.flame(time, seed).w / 2, Math.round(gy) - Sheets.flame(time, seed).h + 3 - (hot ? 1 : 0));
    }
}
