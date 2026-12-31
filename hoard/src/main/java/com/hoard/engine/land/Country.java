package com.hoard.engine.land;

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
    private static Terrain last;

    /** How high the ground is before anybody touches it. */
    public float height(int x, int z) {
        return terrain.high(x, z);
    }

    /** The ground past the edges of the country, good for a whole country's width each way and joined to the real ground at the edge. */
    static int beyondHeight(int x, int z) {
        float in = last.high(x, z);
        double out = Math.hypot(Math.max(0, Math.max(-x, x - 1023)), Math.max(0, Math.max(-z, z - 1023)));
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
        new Soil(terrain, v, roads).lay(x0, z0, x1, z1);
        Sites.mark(this);
        new com.hoard.engine.land.build.Masonry(this).build(x0, z0, x1, z1);
        for (int z = 4; z < Land.SIZE; z += 9)
            for (int x = 4; x < Land.SIZE; x += 9) {
                int tx = x + (int) (Noise.at(x, 7, z) * 7), tz = z + (int) (Noise.at(x, 8, z) * 7);
                if (tx < x0 || tz < z0 || tx > x1 || tz > z1 || !free(tx, tz, 2)) continue;
                int k = terrain.kind(tx, tz);
                if (Noise.at(tx, 9, tz) < (k == Terrain.RUSTWOOD ? .75 : k == Terrain.COLD ? .25 : k == Terrain.VALE ? .12 : .04) && terrain.top(tx, tz) < 150) tree(tx, terrain.top(tx, tz) + 1, tz, k == Terrain.COLD);
            }
        return this;
    }

    /** Nothing in the way of growing here: no road, no water, no house, no cliff. */
    boolean free(int x, int z, int room) {
        int i = Terrain.at(x, z);
        if (terrain.off[i] < room || terrain.wet[i] != 0 || terrain.steep[i] > 1) return false;
        for (int dz = -room; dz <= room; dz++) for (int dx = -room; dx <= room; dx++) if (claimed(x + dx, z + dz)) return false;
        return Math.hypot(x - 500, z - 500) > 52 && Math.hypot(x - 700, z - 470) > 12;
    }

    private void tree(int x, int y, int z, boolean pine) {
        int tall = 6 + (int) (Noise.at(x, 2, z) * 6);
        for (int i = -1; i < tall; i++) v.set(x, y + i, z, pine ? Vox.PINE_BARK : Vox.OAK_BARK);
        for (int k = 0; k < 4; k++) {
            double cx = x + (Noise.at(x, 20 + k, z) - .5) * 7, cy = y + tall - 1 + Noise.at(x, 30 + k, z) * 3, cz = z + (Noise.at(x, 40 + k, z) - .5) * 7, r = 2 + Noise.at(x, 50 + k, z) * 1.6;
            for (int a = -4; a <= 4; a++) for (int b = -3; b <= 3; b++) for (int c = -4; c <= 4; c++) {
                int px = (int) cx + a, py = (int) cy + b, pz = (int) cz + c;
                double d = Math.hypot(Math.hypot(px - cx, pz - cz), (py - cy) * 1.4);
                if (d < r + Noise.at(px, py, pz) * .8 - .4 && v.cell(px, py, pz) == 0) v.set(px, py, pz, pine ? Vox.PINE_LEAF : Vox.OAK_LEAF);
            }
        }
    }
}
