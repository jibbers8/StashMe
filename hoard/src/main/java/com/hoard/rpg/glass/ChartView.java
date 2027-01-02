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
    private boolean placed, pulled;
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

    /** What is under the mouse stays there. */
    void wheel(int up, Canvas c, float mx, float my, int x, int y, int w, int h) {
        float px = atX + (mx - x - w / 2f) / times, pz = atZ + (my - y - h / 2f) / times;
        float least = c != null && c.grain() >= 2 ? .5f : 1;
        times = up > 0 ? Math.min(3, times < 1 ? 1 : times + 1) : times > 1 ? times - 1 : least;
        atX = px - (mx - x - w / 2f) / times;
        atZ = pz - (my - y - h / 2f) / times;
    }

    void take(float mx, float my) {
        dragging = true;
        dragX = mx;
        dragY = my;
    }

    void move(float mx, float my) {
        if (!dragging) return;
        if (Math.abs(mx - dragX) + Math.abs(my - dragY) > .5f) pulled = true;
        atX -= (mx - dragX) / times;
        atZ -= (my - dragY) / times;
        dragX = mx;
        dragY = my;
    }

    /** A part of the country nobody gets into yet: paler than the rest, with what stands round it drawn along its edge, as far as we have seen it. */
    private void shut(Canvas c, com.hoard.rpg.Locks l, int x, int y, int w, int h) {
        for (int gy = y; gy < y + h; gy += 2) {
            double wz = ((gy + 1 - y - h / 2f) / times + atZ) * 2;
            java.util.List<Double> cuts = new java.util.ArrayList<Double>();
            for (int i = 0; i < l.corners(); i++) {
                double az = l.z(i), bz = l.z(i + 1);
                if (az > wz != bz > wz) cuts.add((double) glassX(x, w, l.x(i) + (wz - az) / (bz - az) * (l.x(i + 1) - l.x(i))));
            }
            java.util.Collections.sort(cuts);
            for (int i = 0; i + 1 < cuts.size(); i += 2) {
                float a = (float) Math.max(x, Math.round(cuts.get(i))), b = (float) Math.min(x + w, Math.round(cuts.get(i + 1)));
                // A cell at a time, for what we have not seen must not tell where it lies.
                float cell = Chart.CELL / 2f * times;
                for (float q = a; q < b; q += cell) {
                    double wx = ((q + cell / 2 - x - w / 2f) / times + atX) * 2;
                    if (wx >= 0 && wz >= 0 && chart.saw((int) wx / Chart.CELL, (int) wz / Chart.CELL)) c.fill(q, gy, Math.min(cell, b - q), 2, 0x9ADFCB9B);
                }
            }
        }
        int n = 0;
        for (int i = 0; i < l.corners(); i++) {
            double ax = l.x(i), az = l.z(i), dx = l.x(i + 1) - ax, dz = l.z(i + 1) - az, d = Math.sqrt(dx * dx + dz * dz), apart = (l == com.hoard.rpg.Locks.BRAMBLES ? 6 : 8) * 2 / times;
            for (double k = 0; k < d; k += apart) {
                double px = ax + dx / d * k, pz = az + dz / d * k;
                int gx = Math.round(glassX(x, w, px)), gy = Math.round(glassY(y, h, pz));
                if (px < 0 || pz < 0 || gx < x || gy < y || gx > x + w || gy > y + h || !chart.saw((int) px / Chart.CELL, (int) pz / Chart.CELL)) continue;
                int up = n++ % 2;
                if (l == com.hoard.rpg.Locks.BRAMBLES) {
                    // A cane, over and under, with a thorn on it.
                    for (int j = -3; j < 3; j++) c.fill(gx + j, gy + (up == 0 ? 1 : -1) * (Math.abs(2 * j + 1) / 2 - 1), 1, 2, 0xFF4A3040);
                    c.fill(gx, gy + (up == 0 ? -3 : 3), 1, 2, 0xFF8A3A2A);
                } else if (l == com.hoard.rpg.Locks.IRON) {
                    // A stake, and every other one with a chain to the next.
                    c.fill(gx, gy - 5, 1, 2, 0xFF6A6470);
                    c.fill(gx - 1, gy - 3, 3, 7, 0xFF2E2A34);
                    c.fill(gx - 1, gy - 3, 1, 6, 0xFF6A6470);
                    if (up == 0) for (int j = 2; j < 6; j++) c.fill(gx + j, gy - 1 + (j == 3 || j == 4 ? 1 : 0), 1, 1, 0xFF2E2A34);
                } else {
                    c.fill(gx - 1, gy - 4 + up, 2, 8 - up, 0xFFC98A2A);
                    c.fill(gx - 1, gy - 3 + up, 1, 6 - up, 0xFFFFE9A8);
                    c.fill(gx + 1, gy - 1, 2, 5, 0xFFC98A2A);
                }
            }
        }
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
        for (com.hoard.rpg.Locks l : com.hoard.rpg.Locks.values()) if (!l.open(bag.tale)) shut(c, l, x, y, w, h);
        // The marks lie where they lie; words go wherever there is room beside them.
        java.util.List<int[]> marks = new java.util.ArrayList<int[]>(), names = new java.util.ArrayList<int[]>();
        for (Places.Place p : places.like("stones ")) {
            if (!chart.saw((int) p.x / Chart.CELL, (int) p.z / Chart.CELL)) continue;
            int gx = Math.round(glassX(x, w, p.x)), gy = Math.round(glassY(y, h, p.z));
            // Pale once we have been given what they had; a small light over those that still wait.
            boolean given = bag.tale.flag("stones." + p.name.substring(7));
            c.pic(STONES, gx - 4, gy - 4, given ? 0x80FFFFFF : -1);
            if (!given) c.fill(gx, gy - 7, 1, 2, 0xFFC0692E);
            marks.add(new int[]{gx - 5, gy - 5, gx + 6, gy + 5});
        }
        for (Places.Place p : places.like("hearth ")) {
            if (!bag.tale.flag("hearth." + p.name.substring(7))) continue;
            int gx = Math.round(glassX(x, w, p.x)), gy = Math.round(glassY(y, h, p.z));
            marks.add(new int[]{gx - 5, gy - 9, gx + 6, gy + 5});
        }
        int ux = Math.round(glassX(x, w, bag.x)), uy = Math.round(glassY(y, h, bag.z));
        marks.add(new int[]{ux - 6, uy - 6, ux + 7, uy + 7});
        // His own drawings, of what he has found.
        java.util.List<Object[]> drawn = new java.util.ArrayList<Object[]>();
        for (String f : bag.tale.flags("found.")) {
            String[] at = f.split(":");
            Sketches.Sketch d = Sketches.of(at[0]);
            if (d == null) continue;
            Places.Place p = places.one(at[0]);
            if (at.length < 3 && p == null) continue;
            int gx = Math.round(glassX(x, w, at.length < 3 ? p.x : Integer.parseInt(at[1]))), gy = Math.round(glassY(y, h, at.length < 3 ? p.z : Integer.parseInt(at[2])));
            c.pic(d.pic, gx - 8, gy - 9);
            int[] box = {gx - 8, gy - 9, gx + 9, gy + 7};
            marks.add(box);
            if (gx > x && gy > y && gx < x + w && gy < y + h) drawn.add(new Object[]{d, box});
        }
        // Whose is what, which everybody knows too: a shield at each seat, and a bare one where nobody sits any longer.
        for (com.hoard.rpg.House o : com.hoard.rpg.House.values()) {
            Places.Place p = null;
            for (String m : com.hoard.rpg.Holds.marks(o)) if (places.one(m) != null) p = places.one(m);
            if (p == null) continue;
            com.hoard.rpg.House now = o == com.hoard.rpg.House.CROWN && bag.tale.flag("crown.mine") ? com.hoard.rpg.House.OURS : o;
            int gx = Math.round(glassX(x, w, p.x)), gy = Math.round(glassY(y, h, p.z));
            if (o == com.hoard.rpg.House.GILDED && !pulled) gx = Math.max(x + 20, gx);
            if (gx < x - 8 || gy < y - 8 || gx > x + w + 8 || gy > y + h + 8) continue;
            c.pic(Cloth.shield(com.hoard.rpg.Holds.fallen(o, bag.tale) ? null : now), gx - 6, gy - 8);
            marks.add(new int[]{gx - 8, gy - 9, gx + 9, gy + 8});
        }
        // The one thing everybody knows from the first second: where the sun hangs. It is pinned to the edge of the leaf when it lies beyond it.
        Sketches.Sketch sun = bag.tale.flag("freed.vesper") ? null : Sketches.of("sun");
        if (sun != null) {
            int gx = Math.round(Math.max(x + 12, glassX(x, w, 40))), gy = Math.round(Math.max(y + 12, Math.min(y + h - 12, glassY(y, h, 1000))));
            c.pic(sun.pic, gx - 8, gy - 7);
            int[] box = {gx - 8, gy - 7, gx + 9, gy + 8};
            marks.add(box);
            if (!pulled && gx < x + w) drawn.add(new Object[]{sun, box});
        }
        // The way we are to go is a mark like any other.
        float[] seal = bag.way == null ? null : new float[]{Math.max(x + 6, Math.min(x + w - 6, glassX(x, w, bag.way[0]))), Math.max(y + 6, Math.min(y + h - 6, glassY(y, h, bag.way[2])))};
        if (seal != null) marks.add(new int[]{Math.round(seal[0]) - 9, Math.round(seal[1]) - 12, Math.round(seal[0]) + 9, Math.round(seal[1]) + 12});
        // Nothing is written where it says how to pull it about; and nothing moves when that goes away again.
        if (!pulled) names.add(new int[]{x + w - Letters.PLAIN.width(HOW) - 16, y + h - 20, x + w, y + h});
        // Nothing runs off the leaf; but once it is pulled about, the words stay where they are and go with it.
        if (!pulled) for (int[] e : new int[][]{{x - 400, y - 400, x + 2, y + h + 400}, {x + w - 2, y - 400, x + w + 400, y + h + 400}, {x - 400, y - 400, x + w + 400, y + 2}, {x - 400, y + h - 2, x + w + 400, y + h + 400}}) marks.add(e);
        java.util.Set<String> written = new java.util.HashSet<String>();
        for (int pass = 0; pass < 2; pass++) for (Places.Place p : places.all) {
            Lands.Land l = Lands.of(p.name);
            if (l == null || l.small != (pass == 1) || written.contains(p.name) || p.name.equals("lair vesper") || !chart.saw((int) p.x / Chart.CELL, (int) p.z / Chart.CELL)) continue;
            // From far off, only the large ones.
            if (l.small && times < 1) continue;
            float gx = glassX(x, w, p.x), gy = glassY(y, h, p.z);
            if (gx < x || gy < y || gx > x + w || gy > y + h) continue;
            Letters f = l.small ? Letters.PLAIN : Letters.QUILL;
            boolean lair = p.name.startsWith("lair");
            int len = f.width(l.name), a = Math.round(gx), b = Math.round(gy), m = a - len / 2;
            int[][] ways = l.small ? new int[][]{{m, b + (lair ? 8 : -14)}, {m, b + (lair ? -17 : 6)}, {a + 11, b - 5}, {a - 11 - len, b - 5}, {m, b - 24}, {m, b + 16}, {a - len, b - 14}, {a - len, b + 6}, {a, b - 14}, {a, b + 6}, {a + 11, b - 14}, {a + 11, b + 5}, {a - 11 - len, b - 14}, {a - 11 - len, b + 5}}
                : new int[][]{{m, b - 6}, {m, b + 8}, {m, b - 22}, {m, b + 22}, {m, b - 36}, {m, b + 40}, {m + len / 2, b + 24}, {m + len / 2, b + 8}, {m, b + 56}, {m - len / 2, b + 8}, {m + len / 2, b - 22}, {m - len / 2, b - 22}, {m + len / 2, b - 36}, {m - len / 2, b - 36}, {m + len / 2, b + 40}, {m - len / 2, b + 40}, {m, b - 52}, {m, b + 72}};
            int[] at = room(ways, len, f.tall, marks, names, true);
            if (at == null) continue;
            written.add(p.name);
            names.add(new int[]{at[0] - 2, at[1] - 1, at[0] + len + 2, at[1] + f.tall + 1});
            f.draw(c, l.name, at[0], at[1], lair ? Inks.WAX : 0xFF2A1C1E, -1, 0xC0E8D4A4);
        }
        // And what he put to his drawings, where nothing else is.
        if (times >= 1) for (Object[] o : drawn) {
            int[] box = (int[]) o[1];
            java.util.List<String> words = Letters.PLAIN.wrap(((Sketches.Sketch) o[0]).words, 82);
            int wide = 0, high = words.size() * 10, a = (box[0] + box[2]) / 2;
            for (String t : words) wide = Math.max(wide, Letters.PLAIN.width(t));
            int[] at = room(new int[][]{{a - wide / 2, box[3] + 1}, {box[2] + 3, box[1] + 3}, {box[0] - 3 - wide, box[1] + 3}, {a - wide / 2, box[1] - high - 1}}, wide, high, marks, names, false);
            if (at == null) continue;
            names.add(new int[]{at[0] - 9, at[1] - 2, at[0] + wide + 9, at[1] + high + 2});
            for (int i = 0; i < words.size(); i++) Letters.PLAIN.draw(c, words.get(i), at[0] + (wide - Letters.PLAIN.width(words.get(i))) / 2, at[1] + i * 10, 0xFF5A3A34, -1, 0xD0E8D4A4);
        }
        if (seal != null) {
            Pic m = Marks.of("seal");
            c.pic(m, seal[0] - m.w / 2f, seal[1] - m.h / 2f + (float) Math.sin(time * 3));
        }
        c.unclip();
    }

    private static final String HOW = "Pull it about. The wheel goes nearer.";

    /** How to go about with it, on a slip of its own in the corner. */
    static void how(Canvas c, int x, int y, int w, int h) {
        int len = Letters.PLAIN.width(HOW), px = x + w - 10 - len, py = y + h - 15;
        c.fill(px - 4, py - 3, len + 7, 13, 0xFF5A4030);
        c.fill(px - 3, py - 2, len + 5, 11, 0xFFEBD8AA);
        Letters.PLAIN.draw(c, HOW, px, py, Inks.INK_SOFT);
    }

    /** The first of these places where the words cover nothing; or, if they must be said, the one where they cover least of the marks. Never other words. */
    private static int[] room(int[][] ways, int len, int tall, java.util.List<int[]> marks, java.util.List<int[]> names, boolean must) {
        int[] best = null;
        int least = Integer.MAX_VALUE;
        for (int[] q : ways) {
            if (over(q, len, tall, names) > 0) continue;
            int n = over(q, len, tall, marks);
            if (n == 0) return q;
            if (must && n < least) {
                least = n;
                best = q;
            }
        }
        return best;
    }

    private static int over(int[] q, int len, int tall, java.util.List<int[]> of) {
        int n = 0;
        for (int[] o : of) n += Math.max(0, Math.min(q[0] + len, o[2]) - Math.max(q[0], o[0])) * Math.max(0, Math.min(q[1] + tall, o[3]) - Math.max(q[1], o[1]));
        return n;
    }

    /** Us: a bead of wax with a point on it. */
    void us(Canvas c, Bag bag, int x, int y, int w, int h, float time) {
        float gx = Math.round(glassX(x, w, bag.x)), gy = Math.round(glassY(y, h, bag.z));
        // Pulled out of sight, we wait at the edge, and fainter.
        boolean off = gx < x + 3 || gy < y + 3 || gx > x + w - 3 || gy > y + h - 3;
        if (off) {
            gx = Math.max(x + 11, Math.min(x + w - 11, gx));
            gy = Math.max(y + 11, Math.min(y + h - 11, gy));
        }
        double a = Math.toRadians(bag.yaw);
        for (int k = 0; k < 2; k++) for (float d = 9; d >= 0; d -= .5f) {
            float r = Math.max(0, 3.2f - d * .3f) + (k == 0 ? 1 : 0);
            int s = Math.max(1, Math.round(r * 2));
            c.fill(Math.round(gx - Math.sin(a) * d - s / 2f), Math.round(gy + Math.cos(a) * d - s / 2f), s, s, Inks.mix(k == 0 ? 0xFF17111A : d < 1.5f ? Inks.WAX_LIGHT : Inks.WAX, 0xFFE0CDA0, off ? .5f : 0));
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

    /** A name on a slip of paper of its own, under a mark or over it, over whatever else is written there. */
    static void slip(Canvas c, String words, float gx, float gy, int x, int y, int w, int h, int ink) {
        int len = Letters.PLAIN.width(words), px = Math.round(Math.max(x + 3, Math.min(x + w - len - 3, gx - len / 2f))), py = Math.round(gy + 11);
        if (py > y + h - 10) py = Math.round(gy - 24);
        c.fill(px - 4, py - 3, len + 7, 13, 0xFF5A4030);
        c.fill(px - 3, py - 2, len + 5, 11, 0xFFEBD8AA);
        Letters.PLAIN.draw(c, words, px, py, ink);
    }

    /** A hearth that is lit. */
    static void hearth(Canvas c, float gx, float gy, float time, int seed, boolean hot) {
        c.fill(Math.round(gx) - 4, Math.round(gy) + 1, 9, 3, 0xFF2A1C1E);
        c.pic(Sheets.flame(time, seed), Math.round(gx) - Sheets.flame(time, seed).w / 2, Math.round(gy) - Sheets.flame(time, seed).h + 3 - (hot ? 1 : 0));
    }
}
