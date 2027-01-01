package com.hoard.engine.land.build;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.engine.land.Volume;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Walks everywhere a person can get to, on a grid of half blocks, and says what is wrong with the country: what cannot be reached,
 * where one could get stuck, what hangs in the air.
 */
public final class Walk {
    /** Heights are in eighths of a block. A step is walked up, a jump jumped, and a person is this tall. */
    static final int STEP = 5, JUMP = 9, TALL = 15, FALL = 8 * 20;

    private final Volume v;
    private final int x0, z0, wide, deep;
    /** For each half block column, the heights one can stand at, from the bottom. */
    private final short[][] stands;
    /** Reached from the road, and able to get back to it; and the same without a jump. */
    private final BitSet[] out, back, walked;
    public final List<String> wrong = new ArrayList<String>();

    public Walk(Volume v, int x0, int z0, int x1, int z1) {
        this.v = v;
        this.x0 = x0;
        this.z0 = z0;
        wide = (x1 - x0 + 1) * 2;
        deep = (z1 - z0 + 1) * 2;
        stands = new short[wide * deep][];
        out = new BitSet[wide * deep];
        back = new BitSet[wide * deep];
        walked = new BitSet[wide * deep];
        short[] many = new short[256];
        for (int j = 0; j < deep; j++) for (int i = 0; i < wide; i++) {
            int n = 0, x = x0 + i / 2, z = z0 + j / 2, a = i % 2 * 4 + 2, b = j % 2 * 4 + 2;
            for (int y = 1; y < Land.HEIGHT - 3; y++) {
                int cell = v.cell(x, y, z);
                if (cell == 0) continue;
                Vox k = Vox.of(cell);
                // one can swim, with one's head out
                if (k.look == Vox.Look.WATER && v.cell(x, y + 1, z) == 0 && Vox.of(v.cell(x, y - 1, z)).look == Vox.Look.WATER) {
                    many[n++] = (short) (y * 8);
                    continue;
                }
                if (!k.solid) continue;
                int[] box = Form.values()[cell >> 8].boxes;
                int last = -1;
                for (int t = 1; t <= 8; t++) for (int q = 0; q < box.length; q += 6)
                    if (box[q + 4] == t && box[q] < a + 1 && box[q + 3] > a - 1 && box[q + 2] < b + 1 && box[q + 5] > b - 1 && t != last && free(x * 8 + a, y * 8 + t, z * 8 + b, 1, 1)) {
                        many[n++] = (short) (y * 8 + t);
                        last = t;
                    }
            }
            stands[j * wide + i] = java.util.Arrays.copyOf(many, n);
            out[j * wide + i] = new BitSet(n);
            back[j * wide + i] = new BitSet(n);
            walked[j * wide + i] = new BitSet(n);
        }
    }

    /** Whether a person's height of air stands on this spot, in eighths. */
    private boolean free(int px, int py, int pz, int hx, int hz) {
        for (int y = py >> 3; y <= py + TALL - 1 >> 3; y++) for (int z = pz - hz >> 3; z <= pz + hz - 1 >> 3; z++) for (int x = px - hx >> 3; x <= px + hx - 1 >> 3; x++) {
            int cell = v.cell(x, y, z);
            if (cell == 0 || !Vox.of(cell).solid) continue;
            int[] b = Form.values()[cell >> 8].boxes;
            for (int q = 0; q < b.length; q += 6)
                if (x * 8 + b[q] < px + hx && x * 8 + b[q + 3] > px - hx && z * 8 + b[q + 2] < pz + hz && z * 8 + b[q + 5] > pz - hz && y * 8 + b[q + 1] < py + TALL && y * 8 + b[q + 4] > py) return false;
        }
        return true;
    }

    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    private boolean way(int i, int j, int h, int d, int to, int up) {
        if (to - h > up || h - to > FALL) return false;
        int px = x0 * 8 + i * 4 + 2 + DX[d] * 2, pz = z0 * 8 + j * 4 + 2 + DZ[d] * 2;
        // Going up, his back is still half a block behind him, and has to fit as well.
        if (to > h && !free(px - DX[d] * 3, to, pz - DZ[d] * 3, 2, 2)) return false;
        return free(px, Math.max(h, to), pz, DX[d] != 0 ? 3 : 2, DZ[d] != 0 ? 3 : 2);
    }

    private void flood(BitSet[] mark, int start, int n, int up, boolean backwards) {
        ArrayDeque<int[]> todo = new ArrayDeque<int[]>();
        if (mark[start].get(n)) return;
        mark[start].set(n);
        todo.add(new int[]{start, n});
        while (!todo.isEmpty()) {
            int[] at = todo.poll();
            int i = at[0] % wide, j = at[0] / wide, h = stands[at[0]][at[1]];
            for (int d = 0; d < 4; d++) {
                int a = i + DX[d], b = j + DZ[d];
                if (a < 0 || b < 0 || a >= wide || b >= deep) continue;
                short[] s = stands[b * wide + a];
                for (int k = 0; k < s.length; k++) {
                    if (mark[b * wide + a].get(k)) continue;
                    if (backwards ? way(a, b, s[k], d ^ 2, h, up) : way(i, j, h, d, s[k], up)) {
                        mark[b * wide + a].set(k);
                        todo.add(new int[]{b * wide + a, k});
                    }
                }
            }
        }
    }

    /** Starts from here, which should be somewhere on a road. */
    public Walk from(double x, double y, double z) {
        int at = near(x, y, z, 2);
        if (at < 0) {
            wrong.add("nowhere to start at " + x + " " + y + " " + z);
            return this;
        }
        int c = at >> 8, n = at & 255;
        flood(out, c, n, JUMP, false);
        flood(back, c, n, JUMP, true);
        flood(walked, c, n, STEP, false);
        return this;
    }

    /** The nearest place to stand, as column << 8 | which; -1 for none. */
    private int near(double x, double y, double z, double r) {
        int best = -1;
        double far = 1e9;
        for (int j = (int) ((z - z0 - r) * 2); j <= (z - z0 + r) * 2; j++) for (int i = (int) ((x - x0 - r) * 2); i <= (x - x0 + r) * 2; i++) {
            if (i < 0 || j < 0 || i >= wide || j >= deep) continue;
            short[] s = stands[j * wide + i];
            for (int k = 0; k < s.length; k++) {
                double d = Math.abs(x0 + i / 2.0 + .25 - x) + Math.abs(z0 + j / 2.0 + .25 - z) + Math.abs(s[k] / 8.0 - y) * 2;
                if (d < far) {
                    far = d;
                    best = (j * wide + i) << 8 | k;
                }
            }
        }
        return best;
    }

    /** Every mark people or chests stand on: 0 if it cannot be reached, 1 with a jump, 2 walking, and whether one can get back is in wrong. */
    public Walk marks(Iterable<Places.Place> places) {
        for (Places.Place p : places) {
            String n = p.name;
            if (p.x < x0 + 1 || p.z < z0 + 1 || p.x > x0 + wide / 2 - 1 || p.z > z0 + deep / 2 - 1 || n.matches("(fire|smoke|region|beacon|aside\\.boat\\.middle|aside\\.chalk\\.eye|aside\\.notches\\.wall).*")) continue;
            int at = near(p.x, p.y, p.z, .8);
            if (at < 0 || Math.abs(stands[at >> 8][at & 255] / 8.0 - p.y) > 1) wrong.add("no room to stand at " + where(n, p.x, p.y, p.z));
            else if (!out[at >> 8].get(at & 255)) wrong.add("cannot reach " + where(n, p.x, p.y, p.z));
            else if (!back[at >> 8].get(at & 255)) wrong.add("cannot leave " + where(n, p.x, p.y, p.z));
            else if (!walked[at >> 8].get(at & 255) && !n.matches("(chest|sight|kit|stones|camp|region).*")) wrong.add("only by jumping " + where(n, p.x, p.y, p.z));
        }
        return this;
    }

    private static String where(String n, double x, double y, double z) {
        return n + " (" + (int) x + " " + (int) y + " " + (int) z + ")";
    }

    /** A plan of what is round this height: # wall, o reached, ~ reached but no way back, x stands but not reached. Two letters a block each way. */
    public String plan(int px0, int pz0, int px1, int pz1, int y) {
        StringBuilder t = new StringBuilder();
        for (int z = pz0; z <= pz1; z++) for (int b = 0; b < 2; b++) {
            t.append(b == 0 ? String.format("%4d ", z) : "     ");
            for (int x = px0; x <= px1; x++) for (int a = 0; a < 2; a++) {
                int i = (x - x0) * 2 + a, j = (z - z0) * 2 + b;
                short[] s = stands[j * wide + i];
                char k = v.vox(x, y, z).solid ? '#' : ' ';
                for (int n = 0; n < s.length; n++) if (s[n] >= y * 8 - 4 && s[n] <= y * 8 + 8) k = back[j * wide + i].get(n) && out[j * wide + i].get(n) ? 'o' : out[j * wide + i].get(n) ? '~' : 'x';
                t.append(k);
            }
            t.append('\n');
        }
        return t.toString();
    }

    /** Rooms nobody can get into, and pits nobody can get out of, of at least so many half blocks each way. */
    public Walk rooms(int least) {
        clusters(false, least);
        clusters(true, least);
        return this;
    }

    private void clusters(boolean pits, int least) {
        BitSet[] seen = new BitSet[wide * deep];
        for (int c = 0; c < wide * deep; c++) seen[c] = new BitSet();
        for (int c = 0; c < wide * deep; c++) for (int k = 0; k < stands[c].length; k++) {
            if (seen[c].get(k) || !bad(c, k, pits)) continue;
            ArrayDeque<int[]> todo = new ArrayDeque<int[]>();
            todo.add(new int[]{c, k});
            seen[c].set(k);
            int n = 0;
            long sx = 0, sy = 0, sz = 0;
            while (!todo.isEmpty()) {
                int[] at = todo.poll();
                int i = at[0] % wide, j = at[0] / wide, h = stands[at[0]][at[1]];
                n++;
                sx += i;
                sy += h;
                sz += j;
                for (int d = 0; d < 4; d++) {
                    int a = i + DX[d], b = j + DZ[d];
                    if (a < 0 || b < 0 || a >= wide || b >= deep) continue;
                    short[] s = stands[b * wide + a];
                    for (int m = 0; m < s.length; m++) if (!seen[b * wide + a].get(m) && Math.abs(s[m] - h) <= STEP && bad(b * wide + a, m, pits) && way(i, j, h, d, s[m], STEP)) {
                        seen[b * wide + a].set(m);
                        todo.add(new int[]{b * wide + a, m});
                    }
                }
            }
            if (n >= least) wrong.add((pits ? "stuck once in " : "no way into ") + n / 4 + " blocks about " + (x0 + sx / n / 2) + " " + sy / n / 8 + " " + (z0 + sz / n / 2));
        }
    }

    private boolean bad(int c, int k, boolean pits) {
        if (pits) return out[c].get(k) && !back[c].get(k);
        if (out[c].get(k)) return false;
        // only rooms count: something overhead within a dozen blocks
        int x = x0 + c % wide / 2, z = z0 + c / wide / 2, y = stands[c][k] / 8;
        for (int h = y + 2; h < Math.min(Land.HEIGHT, y + 12); h++) if (v.cell(x, h, z) != 0) return true;
        return false;
    }

    /** Anything that touches nothing which touches the ground. */
    public Walk floating() {
        int w = wide / 2, d = deep / 2, top = 0;
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) top = Math.max(top, v.top(x0 + x, z0 + z));
        BitSet seen = new BitSet();
        ArrayDeque<Integer> todo = new ArrayDeque<Integer>();
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) for (int y = 0; y <= top; y++) if (y == 0 || x == 0 || z == 0 || x == w - 1 || z == d - 1) if (thing(x, y, z)) spread(seen, todo, w, d, top, x, y, z);
        Map<String, Integer> bits = new HashMap<String, Integer>();
        for (int y = 0; y <= top; y++) for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) if (thing(x, y, z) && !seen.get((y * d + z) * w + x)) {
            int n = spread(seen, todo, w, d, top, x, y, z);
            Vox k = v.vox(x0 + x, y, z0 + z);
            wrong.add(n + " hanging in the air, " + k + " at " + (x0 + x) + " " + y + " " + (z0 + z));
        }
        return this;
    }

    private boolean thing(int x, int y, int z) {
        int c = v.cell(x0 + x, y, z0 + z);
        return c != 0 && Vox.of(c).look != Vox.Look.WATER;
    }

    private int spread(BitSet seen, ArrayDeque<Integer> todo, int w, int d, int top, int x, int y, int z) {
        int c = (y * d + z) * w + x, n = 0;
        if (seen.get(c)) return 0;
        seen.set(c);
        todo.add(c);
        while (!todo.isEmpty()) {
            c = todo.poll();
            n++;
            int a = c % w, b = c / w % d, h = c / w / d;
            for (int s = 0; s < 6; s++) {
                int i = a + (s == 0 ? 1 : s == 1 ? -1 : 0), j = b + (s == 2 ? 1 : s == 3 ? -1 : 0), k = h + (s == 4 ? 1 : s == 5 ? -1 : 0);
                if (i < 0 || j < 0 || k < 0 || i >= w || j >= d || k > top || !thing(i, k, j)) continue;
                int o = (k * d + j) * w + i;
                if (!seen.get(o)) {
                    seen.set(o);
                    todo.add(o);
                }
            }
        }
        return n;
    }
}
