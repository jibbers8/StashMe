package com.hoard.engine.land;

import com.hoard.engine.land.build.Walk;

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
    private static Walk walk;
    /** Where somebody on foot cannot go until so many of the lines are open. */
    private static final java.util.BitSet[] SHUT = new java.util.BitSet[4];

    @BeforeClass
    public static void build() {
        long from = System.currentTimeMillis();
        c = new Country().build(0, 0, N - 1, N - 1);
        v = c.v;
        long built = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) SHUT[i] = Line.shut(i);
        walk = new Walk(v, 0, 0, N - 1, N - 1);
        go(3);
        System.out.println("built in " + (built - from) / 1000 + " s, walked in " + (System.currentTimeMillis() - built) / 1000 + " s");
    }

    /** From where the story begins, everywhere, with only so many lines open. */
    private static Walk go(int open) {
        Places.Place s = c.places.one("start");
        walk.wrong.clear();
        return walk.from(s.x, s.y, s.z, SHUT[open]);
    }

    private static int at(int x, int y, int z) {
        return x + N * (z + N * y);
    }

    private static boolean reached(double x, double y, double z, double r, double up) {
        return walk.reached(x, y, z, r, up);
    }

    private static void none(String what, List<String> wrong, int most) {
        StringBuilder b = new StringBuilder(what + ": " + wrong.size());
        for (int i = 0; i < Math.min(90, wrong.size()); i++) b.append("\n  ").append(wrong.get(i));
        if (wrong.size() > 0) System.out.println(b);
        assertTrue(b.toString(), wrong.size() <= most);
    }

    @Test
    public void everyPlaceCanBeWalkedTo() {
        go(3);
        List<String> wrong = new ArrayList<String>();
        List<Places.Place> stood = new ArrayList<Places.Place>();
        for (Places.Place p : c.places.all) {
            String kind = p.name.split(" ")[0];
            if (kind.equals("beacon")) {
                if (!reached(p.x, p.y - 4, p.z, 3.5, 5)) wrong.add("cannot reach " + p.name + " " + p.x + " " + p.y + " " + p.z);
                // Fires and smoke are not places to stand, and a region is a circle on the map
            } else if (java.util.Arrays.asList("start", "hearth", "stones", "camp", "lair", "person", "chest", "door", "sight", "kit", "patrol", "grave", "book", "letter").contains(kind)) stood.add(p);
        }
        for (String s : walk.marks(stood).wrong) if (!s.startsWith("only by jumping")) wrong.add(s);
        none("places nobody can get to", wrong, 0);
    }

    /** Whichever part of the country is still shut: what is not behind a line can be walked to, and from every hearth one gets to every other. */
    @Test
    public void noLineCutsOffWhatIsOpen() {
        List<String> wrong = new ArrayList<String>();
        for (int open = 0; open < 4; open++) {
            go(open);
            for (Places.Place p : c.places.all) {
                if (!p.name.matches("(hearth|camp|lair|stones) .*") || SHUT[open].get((int) p.z * N + (int) p.x)) continue;
                if (!reached(p.x, p.y, p.z, 1.5, 1)) wrong.add(p.name + " with " + open + " open");
            }
        }
        none("places cut off", wrong, 0);
    }

    @Test
    public void everyRoadIsWholeAndCanBeWalked() {
        go(3);
        List<String> wrong = new ArrayList<String>();
        int road = 0;
        for (Roads.Road r : c.roads.all) {
            int gap = 0;
            for (int i = 0; i + 2 < r.steps.length; i += 3) {
                int x = (int) Math.floor(r.steps[i]), y = (int) Math.floor(r.steps[i + 1]), z = (int) Math.floor(r.steps[i + 2]);
                // Where two roads meet the lower one has it, and at a place that was made level the level
                if (reached(x + .5, y + 1, z + .5, 1.5, 5)) gap = 0;
                else if (++gap == 3) wrong.add("road " + road + " at " + x + " " + y + " " + z);
            }
            road++;
        }
        none("roads that stop", wrong, 0);
    }

    /** And so can the ways of those who go about with carts, and there is room round each of the six poles. */
    @Test
    public void everyTrackCanBeWalked() {
        go(3);
        List<String> wrong = new ArrayList<String>();
        String[] halls = {"gate", "kiln", "fen", "hollow", "light"};
        double[] a = new double[4], l = new double[4];
        for (String h : halls) for (com.hoard.rpg.quarrel.Hold o : com.hoard.rpg.quarrel.Hold.values()) {
            com.hoard.rpg.quarrel.Track t = com.hoard.rpg.quarrel.Track.between(h, o.id);
            int gap = 0;
            for (double d = 0; d < t.far; d += .5) {
                t.at(d, a);
                if (reached(a[0], a[1], a[2], .8, 1.3)) gap = 0;
                else if (++gap == 2) wrong.add(h + " to " + o + " at " + a[0] + " " + a[1] + " " + a[2]);
            }
        }
        for (com.hoard.rpg.quarrel.Hold o : com.hoard.rpg.quarrel.Hold.values()) for (int i = 0; i < 8; i++)
            if (!reached(o.x() + Math.cos(i * .785) * 2, o.y(), o.z() + Math.sin(i * .785) * 2, .9, 1.6)) wrong.add("no room at " + o + " " + i);
        none("tracks that stop", wrong, 0);
    }

    /** With a whole body and in half blocks, over the whole country, built or not, whichever lines are still shut. */
    @Test
    public void nobodyGetsStuck() {
        List<String> wrong = new ArrayList<String>();
        for (int open = 0; open < 4; open++) for (String s : go(open).pits().wrong) wrong.add(s + ", " + open + " open");
        none("places one cannot get out of", wrong, 0);
    }

    /** Whoever comes down somewhere, off a dragon or thrown by one, gets home from there as well. In a crown there is always another bough. */
    @Test
    public void nobodyGetsStuckFromAbove() {
        List<String> wrong = new ArrayList<String>();
        walk.sky(true);
        for (int[] h : go(3).stuck()) {
            Vox on = v.vox(h[0], v.vox(h[0], h[1], h[2]).solid ? h[1] : h[1] - 1, h[2]);
            if (!on.name().matches(".*_BARK|DEAD_WOOD") || h[1] < c.terrain.top(h[0], h[2]) + 5) wrong.add(h[0] + " " + h[1] + " " + h[2] + " on " + on);
        }
        walk.sky(false);
        none("places one cannot get out of once one has come down there", wrong, 0);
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
                    if (Vox.of(cell).look == Vox.Look.SOLID || Vox.of(cell).look == Vox.Look.LEAF) wrong.add(k + " " + x + " " + y + " " + z);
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
                    // Round the houses in the drowned village as well
                    boolean sunk = y <= 62 && c.terrain.kind[Terrain.at(x, z)] == Terrain.SALLOWS;
                    if (v.vox(x, y, z) != Vox.WATER || c.claimed(x, z) && !sunk) continue;
                    boolean open = v.cell(x, y - 1, z) == 0;
                    for (int k = 0; k < 4 && !open; k++) open = v.cell(x + (k == 0 ? 1 : k == 1 ? -1 : 0), y, z + (k == 2 ? 1 : k == 3 ? -1 : 0)) == 0 && (sunk || !c.claimed(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0)));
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

    /** In the captain's hold: everybody can get to where they go of an evening, and we to all there is to do there. */
    @Test
    public void theCaptainsPeopleCanGoAboutTheirEvening() {
        go(3);
        Places.Place at = c.places.one(com.hoard.rpg.Garrison.MARK);
        List<String> wrong = new ArrayList<String>();
        for (com.hoard.rpg.Garrison.Soul s : com.hoard.rpg.Garrison.souls()) {
            free(wrong, s.who, c.places.one(s.on), s.dx, s.dz, .6);
            if (!s.on.equals(com.hoard.rpg.Garrison.MARK)) continue;
            free(wrong, s.who + " aside", at, s.asideX, s.asideZ, .6);
            if (s.walks != null) for (int i = 0; i < s.walks.length; i += 2) free(wrong, s.who + " on the way", at, s.walks[i], s.walks[i + 1], .6);
        }
        for (com.hoard.rpg.Garrison.Errand e : com.hoard.rpg.Garrison.errands()) {
            free(wrong, e.id, at, e.fromX, e.fromZ, 1.6);
            free(wrong, e.id + " to", at, e.toX, e.toZ, 1.6);
        }
        for (double[] h : com.hoard.rpg.Garrison.HATCHES) free(wrong, "hatch", at, h[0], h[1], .6);
        none("where nobody in the hold can stand", wrong, 0);
    }

    private static void free(List<String> wrong, String who, Places.Place at, double dx, double dz, double r) {
        if (!reached(at.x + dx, at.y, at.z + dz, r, 1.1)) wrong.add(who + " " + dx + " " + dz);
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
