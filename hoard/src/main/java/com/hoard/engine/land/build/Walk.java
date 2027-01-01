package com.hoard.engine.land.build;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.engine.land.Volume;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Walks everywhere a person can get to, on a grid of half blocks, with a body as wide and as tall as ours, and says what is wrong with the
 * country: what cannot be reached, where one could get stuck, what hangs in the air. Good for one house or for the whole country.
 */
public final class Walk {
    /** Heights are in eighths of a block. So much is walked up, a jump jumped, and a person is this tall. Nobody climbs out of water higher than its edge. */
    static final int STEP = 8, JUMP = 10, TALL = 15, FALL = 8 * 130, WET = 9;

    private final Volume v;
    private final int x0, z0, wide, deep;
    /** For each half block column where its stands begin in {@link #tall}, the heights one can stand at, from the bottom. */
    private final int[] first, column;
    private final short[] tall;
    /** From each stand, where one step, jump, leap or fall takes us: begin, and the stands; below 0 what wants a jump, turned over. */
    private final int[] begin, next;
    /** Reached from the road; the same without a jump; and able to get back to the road. */
    private BitSet out, back, walked;
    public final List<String> wrong = new ArrayList<String>();

    public Walk(Volume v, int x0, int z0, int x1, int z1) {
        this.v = v;
        this.x0 = x0;
        this.z0 = z0;
        wide = (x1 - x0 + 1) * 2;
        deep = (z1 - z0 + 1) * 2;
        first = new int[wide * deep + 1];
        short[][] rows = new short[deep][];
        IntStream.range(0, deep).parallel().forEach(j -> rows[j] = stands(j));
        int n = 0;
        for (int j = 0; j < deep; j++) {
            // Each row has counted for itself.
            for (int i = 0; i < wide; i++) first[j * wide + i] += n;
            n += rows[j].length;
        }
        first[wide * deep] = n;
        tall = new short[n];
        column = new int[n];
        for (int j = 0, k = 0; j < deep; k += rows[j++].length) System.arraycopy(rows[j], 0, tall, k, rows[j].length);
        for (int c = 0; c < wide * deep; c++) Arrays.fill(column, first[c], first[c + 1], c);
        begin = new int[n + 1];
        int[][] ways = new int[deep][];
        IntStream.range(0, deep).parallel().forEach(j -> ways[j] = ways(j));
        int m = 0;
        for (int j = 0; j < deep; j++) {
            for (int s = first[j * wide]; s < first[(j + 1) * wide]; s++) begin[s] += m;
            m += ways[j].length;
        }
        begin[n] = m;
        next = new int[m];
        for (int j = 0, k = 0; j < deep; k += ways[j++].length) System.arraycopy(ways[j], 0, next, k, ways[j].length);
    }

    // ---- a body

    private static final boolean[] SOLID = new boolean[1 << 16];

    static {
        for (int cell = 1; cell < SOLID.length; cell++) SOLID[cell] = (cell & 255) < Vox.values().length && cell >> 8 < Form.values().length && Vox.of(cell).solid;
    }

    /** Whether nothing solid is in here, in eighths. */
    private boolean clear(int ax, int ay, int az, int bx, int by, int bz) {
        for (int y = ay >> 3; y <= by - 1 >> 3; y++) for (int z = az >> 3; z <= bz - 1 >> 3; z++) for (int x = ax >> 3; x <= bx - 1 >> 3; x++) {
            int cell = v.cell(x, y, z);
            if (!SOLID[cell]) continue;
            if (cell >> 8 == 0) return false;
            int[] b = Form.of(cell).boxes;
            for (int q = 0; q < b.length; q += 6)
                if (x * 8 + b[q] < bx && x * 8 + b[q + 3] > ax && z * 8 + b[q + 2] < bz && z * 8 + b[q + 5] > az && y * 8 + b[q + 1] < by && y * 8 + b[q + 4] > ay) return false;
        }
        return true;
    }

    /** Whether somebody three fifths of a block wide has room here between these heights; he may shuffle an eighth to either side. */
    private boolean room(int px, int pz, int from, int to) {
        // First with his shoulder to the edge of the block, and not over it.
        int a = (px & 7) < 4 ? 2 : 3, b = (pz & 7) < 4 ? 2 : 3;
        return clear(px - a, from, pz - b, px - a + 5, to, pz - b + 5) || clear(px - 5 + a, from, pz - b, px + a, to, pz - b + 5)
                || clear(px - a, from, pz - 5 + b, px - a + 5, to, pz + b) || clear(px - 5 + a, from, pz - 5 + b, px + a, to, pz + b);
    }

    /** Whether he can go from the middle of one half column along to that of another, with his feet this high. */
    private boolean through(int px, int pz, int d, int many, int y) {
        int l = many * 4, ax = px - 2 + Math.min(0, DX[d] * l), bx = px + 2 + Math.max(0, DX[d] * l), az = pz - 2 + Math.min(0, DZ[d] * l), bz = pz + 2 + Math.max(0, DZ[d] * l);
        if (DX[d] != 0) {
            int b = (pz & 7) < 4 ? 2 : 3;
            return clear(ax, y, pz - b, bx, y + TALL, pz - b + 5) || clear(ax, y, pz - 5 + b, bx, y + TALL, pz + b);
        }
        int a = (px & 7) < 4 ? 2 : 3;
        return clear(px - a, y, az, px - a + 5, y + TALL, bz) || clear(px - 5 + a, y, az, px + a, y + TALL, bz);
    }

    private boolean water(int x, int y, int z) {
        return v.vox(x, y, z).look == Vox.Look.WATER;
    }

    private int px(int c) {
        return x0 * 8 + c % wide * 4 + 2;
    }

    private int pz(int c) {
        return z0 * 8 + c / wide * 4 + 2;
    }

    // ---- where one can stand

    private short[] stands(int j) {
        short[] l = new short[wide * 2];
        int n = 0, z = z0 + j / 2, b = j % 2 * 4 + 2;
        for (int i = 0; i < wide; i++) {
            first[j * wide + i] = n;
            int x = x0 + i / 2, a = i % 2 * 4 + 2;
            if (n + 400 > l.length) l = Arrays.copyOf(l, l.length * 2 + 400);
            for (int y = 1; y < Land.HEIGHT - 3; y++) {
                int cell = v.cell(x, y, z);
                if (cell == 0) continue;
                // One can swim, with one's head out.
                if (Vox.of(cell).look == Vox.Look.WATER) {
                    if (!water(x, y + 1, z) && water(x, y - 1, z) && room(x * 8 + a, z * 8 + b, y * 8, y * 8 + TALL)) l[n++] = (short) (y * 8);
                    continue;
                }
                if (!SOLID[cell]) continue;
                int over = v.cell(x, y + 1, z);
                if (SOLID[over] && over >> 8 == 0 && cell >> 8 == 0) continue;
                int[] box = Form.of(cell).boxes;
                for (int t = 1; t <= 8; t++) for (int q = 0; q < box.length; q += 6)
                    if (box[q + 4] == t && box[q] < a + 1 && box[q + 3] > a - 1 && box[q + 2] < b + 1 && box[q + 5] > b - 1 && room(x * 8 + a, z * 8 + b, y * 8 + t, y * 8 + t + TALL)) {
                        l[n++] = (short) (y * 8 + t);
                        break;
                    }
            }
        }
        return Arrays.copyOf(l, n);
    }

    // ---- where one can go

    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    private int[] ways(int j) {
        int[] l = new int[1024];
        int n = 0;
        for (int i = 0; i < wide; i++) {
            int c = j * wide + i, px = px(c), pz = pz(c);
            for (int s = first[c]; s < first[c + 1]; s++) {
                begin[s] = n;
                if (n + 64 > l.length) l = Arrays.copyOf(l, l.length * 2);
                int h = tall[s], x = px >> 3, z = pz >> 3, up = JUMP, top = h >> 3;
                boolean wet = water(x, top, z);
                if (wet) {
                    while (water(x, top + 1, z)) top++;
                    up = Math.max(up, top * 8 + WET - h);
                    // Up to the top of the water, and down to the bottom.
                    for (int o = s - 1; o <= s + 1; o += 2)
                        if (o >= first[c] && o < first[c + 1] && tall[o] <= top * 8 + 8 && room(px, pz, Math.min(h, tall[o]), Math.max(h, tall[o]) + TALL)) l[n++] = o;
                }
                int roof = -1;
                for (int d = 0; d < 4; d++) {
                    int a = i + DX[d], b = j + DZ[d];
                    if (a < 0 || b < 0 || a >= wide || b >= deep) continue;
                    int o = b * wide + a, to = through(px, pz, d, 1, h) ? under(o, h) : -1;
                    if (to >= 0) l[n++] = to;
                    else {
                        // Up on to it, or over it.
                        if (roof < 0) for (roof = h; roof < h + up && room(px, pz, h, roof + 1 + TALL); ) roof++;
                        for (int e = h + 1; e <= roof && to < 0; e++) if (through(px, pz, d, 1, e) && (to = under(o, e)) >= 0) l[n++] = tall[to] <= h + STEP && e <= h + STEP ? to : ~to;
                    }
                    // Where it goes down one can jump across, or further out.
                    if (wet || to >= 0 && tall[to] > h - 8) continue;
                    if (roof < 0) for (roof = h; roof < h + up && room(px, pz, h, roof + 1 + TALL); ) roof++;
                    if (roof < h + 9) continue;
                    for (int k = 2; k < 6; k++) {
                        a += DX[d];
                        b += DZ[d];
                        if (a < 0 || b < 0 || a >= wide || b >= deep || !through(px, pz, d, k, h + 9)) break;
                        int far = under(b * wide + a, h + 9);
                        if (far < 0 || tall[far] > h + (k < 4 ? 8 : k == 4 ? 4 : 0)) continue;
                        l[n++] = ~far;
                        if (tall[far] > h - 8) break;
                    }
                }
            }
        }
        return Arrays.copyOf(l, n);
    }

    /** The first stand one comes down on in this column from so high, if one has the room to; or -1. */
    private int under(int c, int h) {
        for (int s = first[c + 1] - 1; s >= first[c]; s--) {
            if (tall[s] > h) continue;
            return tall[s] >= h - FALL && (tall[s] == h || room(px(c), pz(c), tall[s], h + TALL)) ? s : -1;
        }
        return -1;
    }

    // ---- walking

    /** Starts from here, which should be somewhere on a road. */
    public Walk from(double x, double y, double z) {
        return from(x, y, z, null);
    }

    /** @param barred the blocks nobody gets to now, at z * 1024 + x; or null */
    public Walk from(double x, double y, double z, BitSet barred) {
        int at = near(x, y, z, 2);
        if (at < 0) {
            wrong.add("nowhere to start at " + x + " " + y + " " + z);
            at = 0;
        }
        out = new BitSet(tall.length);
        out.set(at);
        if (sky) for (int c = 0; c < wide * deep; c++) {
            int s = first[c + 1] - 1;
            if (s >= first[c] && open(c, s) && (barred == null || !barred.get(block(c)))) out.set(s);
        }
        out = flood(out, barred, begin, next, false);
        BitSet one = new BitSet(tall.length);
        one.set(at);
        walked = flood(one, barred, begin, next, true);
        // The same ways the other way round, as far as we have been.
        int[] from = new int[tall.length + 1];
        for (int s = out.nextSetBit(0); s >= 0; s = out.nextSetBit(s + 1)) for (int k = begin[s]; k < begin[s + 1]; k++) from[next[k] < 0 ? ~next[k] : next[k]]++;
        int n = 0;
        for (int s = 0; s <= tall.length; s++) from[s] = n += from[s];
        int[] last = new int[n];
        for (int s = out.nextSetBit(0); s >= 0; s = out.nextSetBit(s + 1)) for (int k = begin[s]; k < begin[s + 1]; k++) last[--from[next[k] < 0 ? ~next[k] : next[k]]] = s;
        back = flood(one, barred, from, last, false);
        return this;
    }

    /** Somebody might also come down from above: off a dragon, or thrown by one. Then from wherever there is open sky over it. */
    public Walk sky(boolean sky) {
        this.sky = sky;
        return this;
    }

    private boolean sky;

    private boolean open(int c, int s) {
        for (int y = (tall[s] + TALL >> 3) + 1, x = x0 + c % wide / 2, z = z0 + c / wide / 2; y < Land.HEIGHT; y++) if (v.cell(x, y, z) != 0) return false;
        return true;
    }

    private int block(int c) {
        return (z0 + c / wide / 2) * Land.SIZE + x0 + c % wide / 2;
    }

    private BitSet flood(BitSet at, BitSet barred, int[] begin, int[] next, boolean feet) {
        BitSet seen = (BitSet) at.clone();
        int[] todo = new int[Math.max(1 << 16, at.cardinality())];
        int n = 0;
        for (int s = at.nextSetBit(0); s >= 0; s = at.nextSetBit(s + 1)) todo[n++] = s;
        while (n > 0) {
            int s = todo[--n];
            for (int k = begin[s]; k < begin[s + 1]; k++) {
                int o = next[k];
                if (o < 0) {
                    if (feet) continue;
                    o = ~o;
                }
                if (seen.get(o)) continue;
                if (barred != null && barred.get(block(column[o]))) continue;
                seen.set(o);
                if (n == todo.length) todo = Arrays.copyOf(todo, n * 2);
                todo[n++] = o;
            }
        }
        return seen;
    }

    /** The nearest place to stand, or -1. */
    private int near(double x, double y, double z, double r) {
        int best = -1;
        double far = 1e9;
        for (int j = (int) ((z - z0 - r) * 2); j <= (z - z0 + r) * 2; j++) for (int i = (int) ((x - x0 - r) * 2); i <= (x - x0 + r) * 2; i++) {
            if (i < 0 || j < 0 || i >= wide || j >= deep) continue;
            for (int s = first[j * wide + i]; s < first[j * wide + i + 1]; s++) {
                double d = Math.abs(x0 + i / 2.0 + .25 - x) + Math.abs(z0 + j / 2.0 + .25 - z) + Math.abs(tall[s] / 8.0 - y) * 2;
                if (d < far) {
                    far = d;
                    best = s;
                }
            }
        }
        return best;
    }

    /** Whether one gets to some stand near here, and back from it. */
    public boolean reached(double x, double y, double z, double r, double up) {
        for (int j = (int) ((z - z0 - r) * 2); j <= (z - z0 + r) * 2; j++) for (int i = (int) ((x - x0 - r) * 2); i <= (x - x0 + r) * 2; i++) {
            if (i < 0 || j < 0 || i >= wide || j >= deep) continue;
            for (int s = first[j * wide + i]; s < first[j * wide + i + 1]; s++) if (Math.abs(tall[s] / 8.0 - y) <= up && back.get(s)) return true;
        }
        return false;
    }

    /** Every mark people or chests stand on: if it cannot be reached, left again, or reached without a jump, that is in wrong. */
    public Walk marks(Iterable<Places.Place> places) {
        for (Places.Place p : places) {
            String n = p.name;
            if (p.x < x0 + 1 || p.z < z0 + 1 || p.x > x0 + wide / 2 - 1 || p.z > z0 + deep / 2 - 1 || n.matches("(fire|smoke|region|beacon|aside\\.boat\\.middle|aside\\.chalk\\.eye|aside\\.notches\\.wall).*")) continue;
            int at = near(p.x, p.y, p.z, .8);
            if (at < 0 || Math.abs(tall[at] / 8.0 - p.y) > 1) wrong.add("no room to stand at " + where(n, p.x, p.y, p.z));
            else if (!out.get(at)) wrong.add("cannot reach " + where(n, p.x, p.y, p.z));
            else if (!back.get(at)) wrong.add("cannot leave " + where(n, p.x, p.y, p.z));
            else if (!walked.get(at) && !n.matches("(chest|sight|kit|stones|camp|region).*")) wrong.add("only by jumping " + where(n, p.x, p.y, p.z));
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
                int c = ((z - z0) * 2 + b) * wide + (x - x0) * 2 + a;
                char k = v.vox(x, y, z).solid ? '#' : ' ';
                for (int s = first[c]; s < first[c + 1]; s++) if (tall[s] >= y * 8 - 4 && tall[s] <= y * 8 + 8) k = back.get(s) ? 'o' : out.get(s) ? '~' : 'x';
                t.append(k);
            }
            t.append('\n');
        }
        return t.toString();
    }

    /** Rooms nobody can get into, of at least so many half blocks, and pits nobody can get out of, of whatever size. */
    public Walk rooms(int least) {
        clusters(false, least);
        return pits();
    }

    /** Everywhere one can get to and not away from again, each place once: how many half blocks, and one of them. */
    public Walk pits() {
        clusters(true, 1);
        return this;
    }

    /** The blocks whose floor nobody gets away from again, each once: x, y of the feet, z. */
    public List<int[]> stuck() {
        List<int[]> l = new ArrayList<int[]>();
        java.util.Set<Integer> had = new java.util.HashSet<Integer>();
        for (int s = out.nextSetBit(0); s >= 0; s = out.nextSetBit(s + 1)) {
            if (back.get(s)) continue;
            int c = column[s], x = x0 + c % wide / 2, z = z0 + c / wide / 2, y = tall[s] >> 3;
            if (had.add((y * Land.SIZE + z) * Land.SIZE + x)) l.add(new int[]{x, y, z});
        }
        return l;
    }

    private void clusters(boolean pits, int least) {
        BitSet seen = new BitSet(tall.length);
        for (int s = 0; s < tall.length; s++) {
            if (seen.get(s) || !bad(s, pits)) continue;
            ArrayDeque<Integer> todo = new ArrayDeque<Integer>();
            todo.add(s);
            seen.set(s);
            int n = 0, low = 9999, high = 0, xa = 9999, xb = 0, za = 9999, zb = 0;
            while (!todo.isEmpty()) {
                int q = todo.poll(), c = column[q], i = c % wide, j = c / wide;
                n++;
                low = Math.min(low, tall[q]);
                high = Math.max(high, tall[q]);
                xa = Math.min(xa, i);
                xb = Math.max(xb, i);
                za = Math.min(za, j);
                zb = Math.max(zb, j);
                for (int d = 0; d < 4; d++) {
                    int a = i + DX[d], b = j + DZ[d];
                    if (a < 0 || b < 0 || a >= wide || b >= deep) continue;
                    for (int m = first[b * wide + a]; m < first[b * wide + a + 1]; m++) if (!seen.get(m) && Math.abs(tall[m] - tall[q]) <= STEP && bad(m, pits)) {
                        seen.set(m);
                        todo.add(m);
                    }
                }
            }
            if (n >= least) wrong.add((pits ? "stuck in " : "no way into ") + n + " half blocks, x " + (x0 + xa / 2) + ".." + (x0 + xb / 2) + ", feet " + low / 8.0 + ".." + high / 8.0 + ", z " + (z0 + za / 2) + ".." + (z0 + zb / 2));
        }
    }

    private boolean bad(int s, boolean pits) {
        if (pits) return out.get(s) && !back.get(s);
        if (out.get(s)) return false;
        // only rooms count: something overhead within a dozen blocks
        int c = column[s], x = x0 + c % wide / 2, z = z0 + c / wide / 2, y = tall[s] / 8;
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
