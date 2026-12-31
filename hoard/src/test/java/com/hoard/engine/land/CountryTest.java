package com.hoard.engine.land;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import static org.junit.Assert.assertTrue;

/** Walks the whole country the way somebody on foot would, and looks for what cannot be: ground in the air, water with nothing to hold it. */
public class CountryTest {
    private static final int N = Land.SIZE, H = Land.HEIGHT;
    private static Country c;
    private static Volume v;
    /** Whether somebody can get to stand with their feet in this cell. */
    private static java.util.BitSet been;
    /** Whether somebody there can get back to the start. */
    private static java.util.BitSet home;

    @BeforeClass
    public static void build() {
        c = new Country().build(0, 0, N - 1, N - 1);
        v = c.v;
        been = walk(false);
        home = walk(true);
    }

    /** How high a cell is filled where feet go, in eighths: 0 for what one walks through. What hangs flat on one side leaves room to pass. */
    private static int full(int x, int y, int z) {
        int cell = v.cell(x, y, z);
        if (cell == 0 || !Vox.of(cell).solid) return 0;
        int[] b = Form.of(cell).boxes;
        int top = 0;
        for (int i = 0; i < b.length; i += 6) if (b[i + 3] > 2 && b[i + 5] > 2 && b[i] < 6 && b[i + 2] < 6) top = Math.max(top, b[i + 4]);
        return top;
    }

    /** Whether something flat stands between this cell and the next one that way: 0 east, 1 west, 2 south, 3 north. */
    private static boolean shut(int x, int y, int z, int way) {
        int cell = v.cell(x, y, z);
        if (cell == 0 || !Vox.of(cell).solid) return false;
        int[] b = Form.of(cell).boxes;
        for (int i = 0; i < b.length; i += 6) {
            if (b[i + 4] - b[i + 1] < 3) continue;
            boolean alongX = b[i + 3] - b[i] > 4, alongZ = b[i + 5] - b[i + 2] > 4;
            if (way == 0 && b[i] >= 6 && alongZ || way == 1 && b[i + 3] <= 2 && alongZ || way == 2 && b[i + 2] >= 6 && alongX || way == 3 && b[i + 5] <= 2 && alongX) return true;
        }
        return false;
    }

    private static int at(int x, int y, int z) {
        return x + N * (z + N * y);
    }

    /** Height of the feet in eighths when standing in this cell, or -1 if nobody can. */
    private static int stand(int x, int y, int z) {
        if (x < 0 || z < 0 || x >= N || z >= N || y < 1 || y > H - 4) return -1;
        int here = full(x, y, z), below = full(x, y - 1, z);
        boolean held = here > 0 || below == 8 || Vox.of(v.cell(x, y, z)).look == Vox.Look.WATER || climb(x, y, z);
        if (!held || here >= 8) return -1;
        if (full(x, y + 1, z) > 0 || here > 1 && full(x, y + 2, z) == 8) return -1;
        return y * 8 + here;
    }

    private static boolean climb(int x, int y, int z) {
        Vox k = v.vox(x, y, z);
        return k == Vox.LADDER || k == Vox.NET;
    }

    /** Where one ends up on going that way from here: how high, or -1. As far as 20 blocks down, and one up. */
    private static int go(int x, int y, int z, int way) {
        int nx = x + (way == 0 ? 1 : way == 1 ? -1 : 0), nz = z + (way == 2 ? 1 : way == 3 ? -1 : 0), h = Math.max(y * 8, stand(x, y, z));
        if (nx < 0 || nz < 0 || nx >= N || nz >= N) return -1;
        for (int ny = y + 1; ny >= Math.max(1, y - 20); ny--) {
            int o = stand(nx, ny, nz);
            if (ny < y && full(nx, ny + 1, nz) == 8) return -1;
            if (o < 0 || o - h > 10) continue;
            // Room to get over the step
            if (ny > y && full(x, y + 2, z) == 8) continue;
            int f = Math.max(y, ny);
            if (shut(x, f, z, way) || shut(x, f + 1, z, way) || shut(nx, f, nz, way ^ 1) || shut(nx, f + 1, nz, way ^ 1)) return -1;
            return ny;
        }
        return -1;
    }

    private static boolean wet(int x, int y, int z) {
        return Vox.of(v.cell(x, y, z)).look == Vox.Look.WATER;
    }

    /** Whether one can go straight up or down between these two, by ladder or in water. */
    private static boolean rise(int x, int y, int ny, int z) {
        return (climb(x, y, z) || climb(x, ny, z) || wet(x, y, z)) && stand(x, ny, z) >= 0;
    }

    /** @param home every place from which one can get back to the start, not every place one can get to from it */
    private static java.util.BitSet walk(boolean home) {
        java.util.BitSet seen = new java.util.BitSet(N * N * H);
        java.util.ArrayDeque<Integer> next = new java.util.ArrayDeque<Integer>();
        Places.Place s = c.places.one("start");
        int first = at((int) s.x, (int) Math.floor(s.y + .01), (int) s.z);
        seen.set(first);
        next.add(first);
        while (!next.isEmpty()) {
            int k = next.poll(), x = k % N, z = k / N % N, y = k / N / N;
            for (int i = 0; i < 4; i++) {
                if (!home) {
                    int ny = go(x, y, z, i);
                    if (ny >= 0) add(seen, next, at(x + (i == 0 ? 1 : i == 1 ? -1 : 0), ny, z + (i == 2 ? 1 : i == 3 ? -1 : 0)));
                } else {
                    int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), nz = z + (i == 2 ? 1 : i == 3 ? -1 : 0);
                    if (nx < 0 || nz < 0 || nx >= N || nz >= N) continue;
                    for (int ny = Math.max(1, y - 1); ny <= Math.min(H - 5, y + 20); ny++) if (stand(nx, ny, nz) >= 0 && go(nx, ny, nz, i ^ 1) == y) add(seen, next, at(nx, ny, nz));
                }
            }
            for (int ny = y - 1; ny <= y + 1; ny += 2) if (home ? stand(x, ny, z) >= 0 && rise(x, ny, y, z) : rise(x, y, ny, z)) add(seen, next, at(x, ny, z));
        }
        return seen;
    }

    private static void add(java.util.BitSet seen, java.util.ArrayDeque<Integer> next, int j) {
        if (seen.get(j)) return;
        seen.set(j);
        next.add(j);
    }

    /** Inside houses and towers a block is too coarse to go by, so there it is walked again in half blocks, from the nearest place that was reached. */
    private static boolean closely(Places.Place p) {
        for (int r = 1; r < 44; r++)
            for (int dz = -r; dz <= r; dz++)
                for (int dx = -r; dx <= r; dx++) {
                    int x = (int) p.x + dx, z = (int) p.z + dz;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || x < 0 || z < 0 || x >= N || z >= N) continue;
                    for (int y = (int) p.y + 6; y > p.y - 70 && y > 0; y--) {
                        if (!been.get(at(x, y, z)) || !home.get(at(x, y, z)) || wet(x, y, z)) continue;
                        com.hoard.engine.land.build.Walk w = new com.hoard.engine.land.build.Walk(v, Math.max(0, (int) p.x - 64), Math.max(0, (int) p.z - 64), Math.min(N - 1, (int) p.x + 64), Math.min(N - 1, (int) p.z + 64));
                        w.from(x + .5, y, z + .5).marks(java.util.Collections.singletonList(p));
                        for (String wrong : w.wrong) System.out.println("  walking closely from " + x + " " + y + " " + z + ": " + wrong);
                        return w.wrong.isEmpty() || w.wrong.get(0).startsWith("only by jumping");
                    }
                }
        return false;
    }

    private static boolean reached(double px, double py, double pz, int room) {
        int x = (int) Math.floor(px), y = (int) Math.floor(py + .01), z = (int) Math.floor(pz);
        for (int dy = -1; dy <= 1; dy++)
            for (int dz = -room; dz <= room; dz++) for (int dx = -room; dx <= room; dx++) if (x + dx >= 0 && z + dz >= 0 && been.get(at(x + dx, y + dy, z + dz))) return true;
        return false;
    }

    /** A little map of where one can get to round here: how much higher or lower the feet are, or ## */
    private static String around(int x, int y, int z) {
        StringBuilder b = new StringBuilder();
        for (int dz = -5; dz <= 5; dz++) {
            b.append("\n     ");
            for (int dx = -5; dx <= 5; dx++) {
                String s = " ##";
                for (int dy = 5; dy >= -25; dy--) if (Volume.inside(x + dx, y + dy, z + dz) && been.get(at(x + dx, y + dy, z + dz))) s = String.format("%3d", dy);
                b.append(s);
            }
            b.append("   ");
            for (int dx = -5; dx <= 5; dx++) b.append(' ').append(v.vox(x + dx, y, z + dz).name().substring(0, 3));
        }
        return b.toString();
    }

    private static void none(String what, List<String> wrong, int most) {
        StringBuilder b = new StringBuilder(what + ": " + wrong.size());
        for (int i = 0; i < Math.min(90, wrong.size()); i++) b.append("\n  ").append(wrong.get(i));
        if (wrong.size() > 0) System.out.println(b);
        assertTrue(b.toString(), wrong.size() <= most);
    }

    @Test
    public void everyPlaceCanBeWalkedTo() {
        List<String> wrong = new ArrayList<String>();
        for (Places.Place p : c.places.all) {
            String kind = p.name.split(" ")[0];
            // Fires, smoke and bells are not places to stand, and a region is a circle on the map
            if (!java.util.Arrays.asList("start", "hearth", "stones", "beacon", "camp", "lair", "person", "chest", "door", "sight", "kit", "patrol", "grave", "book").contains(kind)) continue;
            boolean near = kind.equals("beacon");
            if (!(near ? reached(p.x, p.y - 1, p.z, 3) || reached(p.x, p.y - 3, p.z, 3) || reached(p.x, p.y - 5, p.z, 3) || reached(p.x, p.y - 7, p.z, 3) : reached(p.x, p.y, p.z, kind.equals("person") || kind.equals("chest") ? 2 : 1) || closely(p))) wrong.add(p.name + " " + p.x + " " + p.y + " " + p.z + around((int) p.x, (int) Math.floor(p.y + .01), (int) p.z));
        }
        none("places nobody can get to", wrong, 0);
    }

    @Test
    public void everyRoadIsWholeAndCanBeWalked() {
        List<String> wrong = new ArrayList<String>();
        int road = 0;
        for (Roads.Road r : c.roads.all) {
            int gap = 0;
            for (int i = 0; i + 2 < r.steps.length; i += 3) {
                int x = (int) Math.floor(r.steps[i]), y = (int) Math.floor(r.steps[i + 1]), z = (int) Math.floor(r.steps[i + 2]);
                // Where two roads meet the lower one has it, and at a place that was made level the level
                if (reached(x + .5, y + 1, z + .5, 1) || reached(x + .5, y + 4, z + .5, 1) || reached(x + .5, y - 2, z + .5, 1) || reached(x + .5, y - 5, z + .5, 1)) gap = 0;
                else if (++gap == 3) wrong.add("road " + road + " at " + x + " " + y + " " + z + around(x, y + 1, z));
            }
            road++;
        }
        none("roads that stop", wrong, 0);
    }

    @Test
    public void nobodyGetsStuck() {
        java.util.BitSet pit = (java.util.BitSet) been.clone();
        pit.andNot(home);
        List<String> wrong = new ArrayList<String>();
        for (int k = pit.nextSetBit(0); k >= 0; k = pit.nextSetBit(k + 1)) {
            // Each hole once
            java.util.ArrayDeque<Integer> next = new java.util.ArrayDeque<Integer>();
            next.add(k);
            int many = 0;
            while (!next.isEmpty()) {
                int q = next.poll();
                many++;
                for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                    int o = q + at(dx, dy, dz);
                    if (o < 0 || o == k || !pit.get(o)) continue;
                    pit.clear(o);
                    next.add(o);
                }
            }
            int x = k % N, y = k / N / N, z = k / N % N;
            if (c.claimed(x, z)) {
                // Built things have half steps and narrow stairs, so there it is walked again in half blocks
                if (many < 12 || closely(new Places.Place("pit", x + .5, y, z + .5, 0, 0))) continue;
            }
            wrong.add(many + " cells about " + k % N + " " + k / N / N + " " + k / N % N + " " + v.vox(k % N, k / N / N - 1, k / N % N) + (c.claimed(x, z) ? " built" : "") + (many > 12 ? around(x, y, z) : ""));
        }
        none("places one cannot get out of", wrong, 0);
    }

    @Test
    public void nothingHangsInTheAir() {
        java.util.BitSet held = new java.util.BitSet(N * N * H);
        int[] stack = new int[1 << 24];
        int n = 0;
        for (int z = 0; z < N; z++)
            for (int x = 0; x < N; x++) {
                int y = 0;
                while (y < H && v.cell(x, y, z) == 0) y++;
                // The lowest thing in a column is the ground, unless it is over a hole
                if (y < H && y <= c.terrain.top(x, z)) {
                    held.set(at(x, y, z));
                    stack[n++] = at(x, y, z);
                }
            }
        while (n > 0) {
            int k = stack[--n], x = k % N, z = k / N % N, y = k / N / N;
            for (int dy = -1; dy <= 1; dy++)
                for (int dz = -1; dz <= 1; dz++)
                    for (int dx = -1; dx <= 1; dx++) {
                        if (x + dx < 0 || z + dz < 0 || x + dx >= N || z + dz >= N || y + dy < 0 || y + dy >= H) continue;
                        int j = at(x + dx, y + dy, z + dz);
                        if (held.get(j) || v.cell(x + dx, y + dy, z + dz) == 0) continue;
                        held.set(j);
                        stack[n++] = j;
                    }
        }
        TreeMap<String, Integer> kinds = new TreeMap<String, Integer>();
        List<String> wrong = new ArrayList<String>();
        for (int y = 0; y < H; y++)
            for (int z = 0; z < N; z++)
                for (int x = 0; x < N; x++) {
                    int cell = v.cell(x, y, z);
                    if (cell == 0 || held.get(at(x, y, z))) continue;
                    String k = Vox.of(cell).name();
                    kinds.put(k, kinds.containsKey(k) ? kinds.get(k) + 1 : 1);
                    if (Vox.of(cell).look == Vox.Look.SOLID) wrong.add(k + " " + x + " " + y + " " + z);
                }
        if (!kinds.isEmpty()) System.out.println("not joined to the ground: " + kinds);
        none("solid things in the air", wrong, 0);
    }

    @Test
    public void waterIsHeld() {
        List<String> wrong = new ArrayList<String>();
        for (int y = 1; y < 200; y++)
            for (int z = 1; z < N - 1; z++)
                for (int x = 1; x < N - 1; x++) {
                    if (v.vox(x, y, z) != Vox.WATER || c.claimed(x, z)) continue;
                    boolean open = v.cell(x, y - 1, z) == 0;
                    for (int k = 0; k < 4 && !open; k++) open = v.cell(x + (k == 0 ? 1 : k == 1 ? -1 : 0), y, z + (k == 2 ? 1 : k == 3 ? -1 : 0)) == 0 && !c.claimed(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0));
                    if (open) wrong.add(x + " " + y + " " + z);
                }
        none("water with nothing beside it", wrong, 0);
    }
}
