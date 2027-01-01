package com.hoard.engine.land;

import java.util.ArrayList;
import java.util.List;

/** Makes the whole country, in order: the ground, then what people built on it, then what grew over that. */
public final class Country {
    public final Volume v = new Volume();
    public final Places places = new Places();
    private final java.util.BitSet claimed = new java.util.BitSet(Land.SIZE * Land.SIZE);

    /** Nothing grows here. */
    public void claim(int x0, int z0, int x1, int z1) {
        for (int z = Math.max(0, z0); z <= Math.min(Land.SIZE - 1, z1); z++) claimed.set(z * Land.SIZE + Math.max(0, x0), z * Land.SIZE + Math.min(Land.SIZE - 1, x1) + 1);
    }

    public boolean claimed(int x, int z) {
        return Volume.inside(x, 0, z) && claimed.get(z * Land.SIZE + x);
    }

    /** The lie of the land under it all. */
    public Terrain terrain;
    public Roads roads;
    /** For each column with water at the top, which way it goes: east and south, in sixteenths of a block a second. At (z * 1024 + x) * 2. */
    public byte[] flow;
    static Terrain last;

    /** How high the ground is before anybody touches it. */
    public float height(int x, int z) {
        return terrain.high(x, z);
    }

    /** The ground past the edges of the country, good for a whole country's width each way and joined to the real ground at the edge. */
    static int beyondHeight(int x, int z) {
        float in = last.high(x, z);
        double out = Noise.far(Math.max(0, Math.max(-x, x - 1023)), Math.max(0, Math.max(-z, z - 1023)));
        float hills = 118 + 60 * (Noise.layers(x / 190.0, z / 190.0, 4, 301) - .35f), peaks = 150 + 130 * Noise.ridges(x / 260.0, z / 260.0, 5, 302), far;
        far = Terrain.mix(hills, peaks, Terrain.smooth(320, 80, z));
        far = Terrain.mix(far, 40, Math.max(Terrain.smooth(300, 200, x + 40 * (Noise.value(x / 80.0, z / 80.0, 303) - .5)), Terrain.smooth(1010, 1130, z - Math.max(0, x - 1023) * .35)));
        return (int) Terrain.mix(in, far, Terrain.smooth(0, 90, out));
    }

    static Vox beyondVox(int x, int z, int height) {
        if (height < 62) return Vox.SAND;
        float n = Noise.layers(x / 60.0, z / 60.0, 3, 304);
        if (z < 330) return height > 132 + 24 * n ? Vox.SNOW : height > 118 ? Vox.GRANITE : Vox.PINE_LEAF;
        return n > .58 ? Vox.OAK_GOLD : n > .38 ? Vox.OAK_LEAF : n > .3 ? Vox.BEECH_LEAF : Vox.GRASS;
    }

    /** Everything between these corners, which is all of it unless somebody is only trying something out. */
    public Country build(final int x0, final int z0, final int x1, final int z1) {
        terrain = last = new Terrain();
        roads = Roads.last;
        flow = terrain.flow;
        long s = System.nanoTime();
        Soil soil = new Soil(terrain, v, roads);
        soil.lay(x0, z0, x1, z1);
        s = Terrain.took("soil", s);
        Sites.mark(this);
        new com.hoard.engine.land.build.Masonry(this).build(x0, z0, x1, z1);
        s = Terrain.took("everything built", s);
        Cliffs cliffs = new Cliffs(this, soil);
        cliffs.weather(x0, z0, x1, z1);
        s = Terrain.took("cliffs", s);
        new Causeway(this).lay(x0, z0, x1, z1);
        banks(x0, z0, x1, z1);
        Stones stones = new Stones(this);
        stones.lay(x0, z0, x1, z1);
        Woods woods = new Woods(this, stones);
        s = Terrain.took("stones", s);
        woods.plant(x0, z0, x1, z1);
        turf(x0, z0, x1, z1);
        s = Terrain.took("trees", s);
        new Plants(this, woods).grow(x0, z0, x1, z1);
        Walks.prints(this, x0, z0, x1, z1);
        s = Terrain.took("plants", s);
        fill(x0, z0, x1, z1, cliffs.from);
        settle(x0, z0, x1, z1);
        sweep(x0, z0, x1, z1);
        s = Terrain.took("holes", s);
        if (x0 <= 0 && z0 <= 0 && x1 >= Land.SIZE - 1 && z1 >= Land.SIZE - 1) walk();
        Terrain.took("walked", s);
        return this;
    }

    /**
     * Ground that rises evenly and is cut off at whole blocks lies in rings, like a cake. Half a step of turf here and there under the next one up
     * breaks them, and changes no height that anybody relies on.
     */
    private void turf(int x0, int z0, int x1, int z1) {
        java.util.BitSet kept = new java.util.BitSet();
        for (Places.Place p : places.all)
            for (int dz = -4; dz <= 4; dz++) for (int dx = -4; dx <= 4; dx++) {
                int x = (int) p.x + dx, z = (int) p.z + dz;
                if (x >= 0 && z >= 0 && x < Land.SIZE && z < Land.SIZE) kept.set(Terrain.at(x, z));
            }
        for (int z = Math.max(1, z0); z <= Math.min(Land.SIZE - 2, z1); z++)
            for (int x = Math.max(1, x0); x <= Math.min(Land.SIZE - 2, x1); x++) {
                int i = Terrain.at(x, z), kind = terrain.kind[i], top = terrain.top(x, z);
                if (kind != Terrain.VALE && kind != Terrain.RUSTWOOD && kind != Terrain.DOWNS || terrain.off[i] < 2 || terrain.wet(x, z) != 0 || terrain.steep[i] > 1.3) continue;
                if (kept.get(i) || claimed(x, z) || Walks.lawn(x, z) || Noise.far(x - 500, z - 500) < 52 || Noise.layers(x / 4.0, z / 4.0, 2, 216) < .5 || v.cell(x, top + 1, z) != 0) continue;
                int on = v.cell(x, top, z);
                if (on == 0 || on >> 8 != 0 || !turf(Vox.of(on))) continue;
                boolean up = false;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
                    up |= terrain.top(nx, nz) == top + 1 && turf(v.vox(nx, top + 1, nz)) && v.cell(nx, top + 1, nz) >> 8 == 0;
                }
                if (up) v.set(x, top + 1, z, Vox.of(on), Noise.at(x, 217, z) < .6 ? Form.SLAB : Form.LAYER2);
            }
    }

    private static boolean turf(Vox v) {
        return v == Vox.GRASS || v == Vox.MEADOW || v == Vox.MOSS || v == Vox.DOWN || v == Vox.LITTER || v == Vox.COPPER;
    }

    /** Where ground was cut away beside water when something was built, it is put back up to the water. */
    private void banks(int x0, int z0, int x1, int z1) {
        for (int z = Math.max(1, z0); z <= Math.min(Land.SIZE - 2, z1); z++)
            for (int x = Math.max(1, x0); x <= Math.min(Land.SIZE - 2, x1); x++) {
                int wet = terrain.wet(x, z);
                if (wet == 0 || v.vox(x, wet, z) != Vox.WATER) continue;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
                    if (claimed(nx, nz)) continue;
                    for (int y = wet; y > wet - 8 && v.cell(nx, y, nz) == 0; y--) v.set(nx, y, nz, y == wet && terrain.kind(nx, nz) == Terrain.SALLOWS ? Vox.SEDGE : Vox.MUD);
                }
            }
    }

    /** Whatever grew where the ground was dug away afterwards comes down with it, and what hung from something that is gone goes too. */
    private void settle(int x0, int z0, int x1, int z1) {
        for (int z = Math.max(0, z0); z <= Math.min(Land.SIZE - 1, z1); z++)
            for (int x = Math.max(0, x0); x <= Math.min(Land.SIZE - 1, x1); x++) {
                for (int y = Land.HEIGHT - 2; y > 0; y--) if (hangs(v.vox(x, y, z)) && v.cell(x, y + 1, z) == 0) v.set(x, y, z, 0);
                int fell = 0;
                for (int y = 1; y < Land.HEIGHT; y++) {
                    int cell = v.cell(x, y, z);
                    Vox it = Vox.of(cell);
                    if (cell == 0 || it.look != Vox.Look.PLANT || hangs(it)) {
                        fell = 0;
                        continue;
                    }
                    Vox under = v.vox(x, y - 1, z);
                    if (v.cell(x, y - 1, z) != 0 && (under.look == Vox.Look.SOLID || under.look == Vox.Look.PLANT && fell == 0)) continue;
                    v.set(x, y, z, 0);
                    if (fell == 0) while (fell < 6 && y - fell > 1 && v.cell(x, y - fell - 1, z) == 0) fell++;
                    Vox on = v.vox(x, y - fell - 1, z);
                    if (fell > 0 && v.cell(x, y - fell - 1, z) != 0 && (on.look == Vox.Look.SOLID || on.look == Vox.Look.PLANT)) v.set(x, y - fell, z, cell);
                }
            }
    }

    /** A leaf, a tuft or a pebble that touches nothing with any of its faces, nor a few of them together, is swept up. */
    private void sweep(int x0, int z0, int x1, int z1) {
        final int n = Land.SIZE, all = n * n;
        int[] crumb = new int[200];
        // What is known to hold on to something, so that no crown of a tree is gone through twice.
        java.util.BitSet holds = new java.util.BitSet();
        for (int y = 1; y < Land.HEIGHT - 1; y++)
            for (int z = Math.max(1, z0); z <= Math.min(n - 2, z1); z++)
                for (int x = Math.max(1, x0); x <= Math.min(n - 2, x1); x++) {
                    if (!light(v.cell(x, y, z)) || claimed(x, z) || holds.get((y * n + z) * n + x)) continue;
                    int many = 1;
                    crumb[0] = (y * n + z) * n + x;
                    boolean held = false;
                    for (int i = 0; i < many && !held; i++) {
                        for (int k = 0; k < 6 && !held; k++) {
                            int j = crumb[i] + (k == 0 ? 1 : k == 1 ? -1 : k == 2 ? n : k == 3 ? -n : k == 4 ? all : -all);
                            if (j < 0 || j >= all * Land.HEIGHT) continue;
                            int cell = v.cell(j % n, j / all, j / n % n);
                            if (cell == 0) continue;
                            boolean known = false;
                            for (int q = 0; q < many; q++) known |= crumb[q] == j;
                            if (known) continue;
                            if (!light(cell) || many == crumb.length || holds.get(j)) held = true;
                            else crumb[many++] = j;
                        }
                    }
                    // More than a handful may hang on by its corners.
                    if (!held && many > 13) held = cornered(crumb, many);
                    for (int i = 0; i < many; i++) if (held) holds.set(crumb[i]);
                    else v.set(crumb[i] % n, crumb[i] / all, crumb[i] / n % n, 0);
                }
    }

    /** Whether any of these touches something that is not one of them, if only with an edge or a corner. */
    private boolean cornered(int[] crumb, int many) {
        final int n = Land.SIZE, all = n * n;
        for (int i = 0; i < many; i++) {
            int x = crumb[i] % n, y = crumb[i] / all, z = crumb[i] / n % n;
            for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int bx = x + dx, by = y + dy, bz = z + dz;
                if (bx < 0 || bz < 0 || by < 0 || bx >= n || bz >= n || by >= Land.HEIGHT || v.cell(bx, by, bz) == 0) continue;
                boolean known = false;
                for (int q = 0; q < many && !known; q++) known = crumb[q] == (by * n + bz) * n + bx;
                if (!known) return true;
            }
        }
        return false;
    }

    private static boolean light(int cell) {
        Vox.Look l = Vox.of(cell).look;
        return cell != 0 && (l == Vox.Look.LEAF || l == Vox.Look.PLANT || l == Vox.Look.FLAT || l == Vox.Look.CLING);
    }

    static boolean hangs(Vox v) {
        return v == Vox.WILLOW_HANG || v == Vox.ICICLE;
    }

    /** Between boulders, roots and trunks there are holes a person could drop into and not climb out of. They are filled, a block at a time. */
    private void fill(int x0, int z0, int x1, int z1, final int[] face) {
        final Afoot foot = new Afoot(v);
        // After the first time, only round what was filled
        java.util.BitSet look = new java.util.BitSet();
        for (int again = 0; again < 24; again++) {
            final java.util.BitSet only = again == 0 ? null : look;
            java.util.Set<Integer> holes = new java.util.TreeSet<Integer>(java.util.stream.IntStream.rangeClosed(z0, z1).parallel().mapToObj(z -> {
                List<Integer> l = new ArrayList<Integer>();
                for (int x = x0; x <= x1; x++) {
                    if (claimed(x, z) || only != null && !only.get(z * Land.SIZE + x)) continue;
                    // Under what overhangs as well
                    int top = terrain.top(x, z), low = top;
                    for (int o = -4; o <= 4; o += 2) low = Math.min(low, Math.min(terrain.top(x + o, z), terrain.top(x, z + o)));
                    if (face[z * Land.SIZE + x] > 0) low = Math.min(low, face[z * Land.SIZE + x]);
                    for (int y = Math.max(low, top - 90) + 1; y < top + 30; y++) {
                        if (foot.stand(x, y, z) < 0) continue;
                        int ways = 0;
                        for (int k = 0; k < 4 && ways < 3; k++) if (foot.goes(x, y, z, k) >= 0) ways++;
                        int[] hole = ways > 2 ? null : foot.hole(x, y, z);
                        if (hole != null) for (int h : hole) l.add(h);
                    }
                }
                return l;
            }).flatMap(List::stream).collect(java.util.stream.Collectors.toList()));
            if (holes.isEmpty()) return;
            look = new java.util.BitSet();
            for (int h : holes) {
                int x = h % Land.SIZE, z = h / Land.SIZE % Land.SIZE, y = h / Land.SIZE / Land.SIZE;
                if (claimed(x, z)) continue;
                Vox under = v.vox(x, terrain.top(x, z), z), over = v.vox(x, y + 1, z);
                for (int dz = -3; dz <= 3; dz++) look.set(Math.max(0, (z + dz) * Land.SIZE + x - 3), Math.max(0, (z + dz) * Land.SIZE + x + 4));
                v.set(x, y, z, under.look == Vox.Look.SOLID ? under : Vox.DIRT);
                if (over.look == Vox.Look.PLANT || over.look == Vox.Look.CLING) v.set(x, y + 1, z, 0);
            }
        }
    }

    /**
     * Last of all somebody goes everywhere, with a whole body and in half blocks: first also where one could only come down from above, and
     * then once for each line that is still shut. Whatever out of doors he does not come out of again is filled up until he does. What is
     * built is left to whoever built it, and to the test.
     */
    private void walk() {
        Places.Place from = places.one("start");
        for (int open = 3; open >= 0; open--) {
            java.util.BitSet shut = Line.shut(open);
            for (int again = 0; again < 8 && mend(walker(open == 3).from(from.x, from.y, from.z, shut).stuck()); again++) walker = null;
        }
        walker = null;
    }

    private com.hoard.engine.land.build.Walk walker;

    private com.hoard.engine.land.build.Walk walker(boolean sky) {
        if (walker == null) walker = new com.hoard.engine.land.build.Walk(v, 0, 0, Land.SIZE - 1, Land.SIZE - 1);
        return walker.sky(sky);
    }

    private boolean mend(List<int[]> stuck) {
        boolean any = false;
        for (int[] h : stuck) {
            int x = h[0], y = h[1], z = h[2];
            Vox on = v.vox(x, v.vox(x, y, z).solid ? y : y - 1, z);
            boolean earth = on.ordinal() >= Vox.GRASS.ordinal() && on.ordinal() <= Vox.CHALK.ordinal();
            // Roots and fallen trees are ground as well; in a crown there is always another bough to step down to.
            if (claimed(x, z) || !earth && y > terrain.top(x, z) + 4) continue;
            v.set(x, y, z, on);
            Vox.Look over = v.vox(x, y + 1, z).look;
            if (over == Vox.Look.PLANT || over == Vox.Look.CLING || over == Vox.Look.FLAT) v.set(x, y + 1, z, 0);
            any = true;
        }
        return any;
    }

    /** Nothing in the way of growing here: no road, no water, no house, no cliff. */
    boolean free(int x, int z, int room) {
        int i = Terrain.at(x, z);
        if (terrain.off[i] < room || terrain.wet[i] != 0 || terrain.steep[i] > 1.1) return false;
        for (int dz = -room; dz <= room; dz++) for (int dx = -room; dx <= room; dx++) if (claimed(x + dx, z + dz)) return false;
        return Noise.far(x - 500, z - 500) > 52;
    }
}
