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
    private static Afoot foot;
    /** Whether somebody can get to stand with their feet in this cell. */
    private static java.util.BitSet been;
    /** Whether somebody there can get back to the start. */
    private static java.util.BitSet home;

    @BeforeClass
    public static void build() {
        long from = System.currentTimeMillis();
        c = new Country().build(0, 0, N - 1, N - 1);
        v = c.v;
        foot = new Afoot(v);
        long built = System.currentTimeMillis();
        Thread back = new Thread(() -> home = walk(true));
        back.start();
        been = walk(false);
        try {
            back.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        System.out.println("built in " + (built - from) / 1000 + " s, walked in " + (System.currentTimeMillis() - built) / 1000 + " s");
    }

    private static int at(int x, int y, int z) {
        return x + N * (z + N * y);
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
                    int ny = foot.go(x, y, z, i);
                    if (ny >= 0) add(seen, next, at(x + (i == 0 ? 1 : i == 1 ? -1 : 0), ny, z + (i == 2 ? 1 : i == 3 ? -1 : 0)));
                } else {
                    int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), nz = z + (i == 2 ? 1 : i == 3 ? -1 : 0);
                    if (nx < 0 || nz < 0 || nx >= N || nz >= N) continue;
                    for (int ny = Math.max(1, y - 1); ny <= Math.min(H - 5, y + 40); ny++) if (!seen.get(at(nx, ny, nz)) && foot.stand(nx, ny, nz) >= 0 && foot.go(nx, ny, nz, i ^ 1) == y) add(seen, next, at(nx, ny, nz));
                }
            }
            for (int ny = y - 1; ny <= y + 1; ny += 2) if (home ? foot.stand(x, ny, z) >= 0 && foot.rise(x, ny, y, z) : foot.rise(x, y, ny, z)) add(seen, next, at(x, ny, z));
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
                        if (!been.get(at(x, y, z)) || !home.get(at(x, y, z)) || foot.wet(x, y, z)) continue;
                        com.hoard.engine.land.build.Walk w = new com.hoard.engine.land.build.Walk(v, Math.max(0, (int) p.x - 48), Math.max(0, (int) p.z - 48), Math.min(N - 1, (int) p.x + 48), Math.min(N - 1, (int) p.z + 48));
                        w.from(x + .5, y, z + .5).marks(java.util.Collections.singletonList(p));
                        for (String wrong : w.wrong) System.out.println("  walking closely from " + x + " " + y + " " + z + ": " + wrong);
                        return w.wrong.isEmpty() || w.wrong.get(0).startsWith("only by jumping") || p.name.equals("pit") && !w.wrong.get(0).startsWith("cannot leave");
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
            boolean near = kind.equals("beacon"), inside = kind.equals("person") || kind.equals("chest");
            if (!(near ? reached(p.x, p.y - 1, p.z, 3) || reached(p.x, p.y - 3, p.z, 3) || reached(p.x, p.y - 5, p.z, 3) || reached(p.x, p.y - 7, p.z, 3) : !inside && reached(p.x, p.y, p.z, 1) || closely(p))) wrong.add(p.name + " " + p.x + " " + p.y + " " + p.z + around((int) p.x, (int) Math.floor(p.y + .01), (int) p.z));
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
            wrong.add(many + " cells about " + k % N + " " + k / N / N + " " + k / N % N + " " + v.vox(k % N, k / N / N - 1, k / N % N) + (c.claimed(x, z) ? " built" : "") + (many > 12 || !c.claimed(x, z) ? around(x, y, z) : ""));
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
                // Everything from the ground down holds itself up
                int y = 0;
                while (v.cell(x, y, z) == 0) y++;
                for (; v.cell(x, y, z) != 0; y++) held.set(at(x, y, z));
            }
        // And then whatever touches something that is held
        for (int y = 1; y < H - 1; y++)
            for (int z = 0; z < N; z++)
                for (int x = 0; x < N; x++) {
                    if (v.cell(x, y, z) == 0 || held.get(at(x, y, z)) || !beside(held, x, y, z)) continue;
                    held.set(at(x, y, z));
                    stack[n++] = at(x, y, z);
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

    private static boolean beside(java.util.BitSet held, int x, int y, int z) {
        for (int dz = Math.max(-1, -z); dz <= Math.min(1, N - 1 - z); dz++) for (int dx = Math.max(-1, -x); dx <= Math.min(1, N - 1 - x); dx++) for (int dy = -1; dy <= 1; dy++) if (held.get(at(x + dx, y + dy, z + dz))) return true;
        return false;
    }

    /** A tuft of grass in the air is the first thing anybody sees. What grows stands on something firm, what hangs hangs from something. */
    @Test
    public void whatGrowsStandsOnSomething() {
        List<String> wrong = new ArrayList<String>();
        for (int y = 1; y < H - 1; y++)
            for (int z = 0; z < N; z++)
                for (int x = 0; x < N; x++) {
                    int cell = v.cell(x, y, z);
                    if (cell == 0 || Vox.of(cell).look != Vox.Look.PLANT) continue;
                    if (Country.hangs(Vox.of(cell))) {
                        if (v.cell(x, y + 1, z) == 0) wrong.add(Vox.of(cell) + " hangs from nothing " + x + " " + y + " " + z);
                        continue;
                    }
                    Vox.Look on = Vox.of(v.cell(x, y - 1, z)).look;
                    if (v.cell(x, y - 1, z) == 0 || on != Vox.Look.SOLID && on != Vox.Look.PLANT) wrong.add(Vox.of(cell) + " on nothing " + x + " " + y + " " + z);
                }
        none("plants in the air", wrong, 0);
    }

    @Test
    public void waterIsHeld() {
        List<String> wrong = new ArrayList<String>();
        for (int z = 1; z < N - 1; z++)
            for (int x = 1; x < N - 1; x++)
                for (int y = Math.max(1, Math.min(c.terrain.top(x, z), c.terrain.wet(x, z)) - 6); y <= c.terrain.wet(x, z); y++) {
                    if (v.vox(x, y, z) != Vox.WATER || c.claimed(x, z)) continue;
                    boolean open = v.cell(x, y - 1, z) == 0;
                    for (int k = 0; k < 4 && !open; k++) open = v.cell(x + (k == 0 ? 1 : k == 1 ? -1 : 0), y, z + (k == 2 ? 1 : k == 3 ? -1 : 0)) == 0 && !c.claimed(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0));
                    if (open) wrong.add(x + " " + y + " " + z);
                }
        none("water with nothing beside it", wrong, 0);
    }

    /** Whoever is thrown about by a dragon lands somewhere they can walk back from, by a way that does not lead far from the lair. */
    @Test
    public void everyLairLetsOneBack() {
        List<String> wrong = new ArrayList<String>();
        Afoot foot = new Afoot(v);
        for (Places.Place p : c.places.all) {
            if (!p.name.startsWith("lair ")) continue;
            int r = (int) p.size + 40, ox = (int) p.x - r, oz = (int) p.z - r, oy = (int) p.y - 16, w = r * 2 + 1, h = 48;
            // Who can go there, for every cell
            int[] first = new int[w * w * h], next = new int[w * w * h * 6], from = new int[w * w * h * 6];
            java.util.Arrays.fill(first, -1);
            int many = 0;
            for (int y = 0; y < h; y++) for (int z = 0; z < w; z++) for (int x = 0; x < w; x++) {
                int ax = x + ox, ay = y + oy, az = z + oz;
                if (foot.stand(ax, ay, az) < 0) continue;
                for (int k = 0; k < 6; k++) {
                    int bx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), bz = z + (k == 2 ? 1 : k == 3 ? -1 : 0), by = k < 4 ? foot.go(ax, ay, az, k) : k == 4 ? ay + 1 : ay - 1;
                    if (by < 0 || k > 3 && !foot.rise(ax, ay, by, az)) continue;
                    by -= oy;
                    if (bx < 0 || bz < 0 || by < 0 || bx >= w || bz >= w || by >= h) continue;
                    int b = (by * w + bz) * w + bx;
                    from[many] = (y * w + z) * w + x;
                    next[many] = first[b];
                    first[b] = many++;
                }
            }
            int start = -1, n = 1;
            for (int up : new int[]{0, -1, 1, -2, 2, 3}) if (start < 0 && foot.stand((int) p.x, (int) p.y + up, (int) p.z) >= 0) start = (((int) p.y + up - oy) * w + r) * w + r;
            assertTrue("nobody can stand at " + p.name, start >= 0);
            boolean[] back = new boolean[w * w * h];
            int[] todo = new int[w * w * h];
            back[todo[0] = start] = true;
            for (int i = 0; i < n; i++) for (int e = first[todo[i]]; e >= 0; e = next[e]) if (!back[from[e]]) back[todo[n++] = from[e]] = true;
            int bad = 0;
            String at = "";
            for (int y = 0; y < 30; y++) for (int z = 0; z < w; z++) for (int x = 0; x < w; x++) {
                if (back[(y * w + z) * w + x] || Noise.far(x - r, z - r) > p.size || foot.stand(x + ox, y + oy, z + oz) < 0) continue;
                // Not what lies closed off under the floor or over the roof
                if (y + oy < (int) p.y - 9 || v.vox(x + ox, y + oy + 2, z + oz).look == Vox.Look.SOLID && !foot.wet(x + ox, y + oy, z + oz)) continue;
                if (bad++ < 12) at += " " + (x + ox) + "," + (y + oy) + "," + (z + oz) + (foot.wet(x + ox, y + oy, z + oz) ? "w" : "");
            }
            System.out.println(p.name + ": " + n + " cells lead back, " + bad + " do not" + at);
            if (bad > 0) wrong.add(p.name + " " + bad);
        }
        assertTrue("no way back to the middle of the lair: " + wrong, wrong.isEmpty());
    }

    /** From wherever the country is shown there has to be something to see, also a few steps to either side, as the picture moves. */
    @Test
    public void everyViewIsOpen() {
        List<String> wrong = new ArrayList<String>();
        for (Object[] s : Sites.VIEWS) {
            Places.Place p = c.places.one("sight " + s[0]);
            double a = Math.toRadians(p.yaw);
            for (int side = -2; side <= 2; side += 2) {
                double far = far(p.x + Math.cos(a) * side, p.y + 1.9, p.z + Math.sin(a) * side, a);
                // In the wood by the watchtower the trees are the view
                if (far < (s[0].equals("tower") ? 25 : 40)) wrong.add(p.name + " only " + (int) far + " blocks, " + side + " to the side");
            }
        }
        for (String s : wrong) System.out.println(s);
        assertTrue("nothing to be seen: " + wrong, wrong.isEmpty());
    }

    /** How far one sees, for half of the middle of the picture at least. */
    private static double far(double x, double y, double z, double yaw) {
        List<Double> all = new ArrayList<Double>();
        double tan = Math.tan(Math.toRadians(31));
        for (int j = -5; j <= 5; j++)
            for (int i = -7; i <= 7; i++) {
                double right = i / 12.5 * tan * 16 / 9, up = -j / 8.5 * tan, l = Math.sqrt(1 + right * right + up * up);
                double dx = (-Math.sin(yaw) - Math.cos(yaw) * right) / l, dz = (Math.cos(yaw) - Math.sin(yaw) * right) / l, d = 0;
                for (; d < 200; d += .4) {
                    int cx = (int) Math.floor(x + dx * d), cy = (int) Math.floor(y + up / l * d), cz = (int) Math.floor(z + dz * d);
                    if (cx < 0 || cz < 0 || cx >= N || cz >= N || cy >= H) d = 200;
                    else {
                        Vox.Look k = v.vox(cx, cy, cz).look;
                        if (k == Vox.Look.SOLID || k == Vox.Look.LEAF || k == Vox.Look.WATER || k == Vox.Look.PLANT && d < 4) break;
                    }
                }
                all.add(d);
            }
        java.util.Collections.sort(all);
        return all.get(all.size() / 2);
    }
}
