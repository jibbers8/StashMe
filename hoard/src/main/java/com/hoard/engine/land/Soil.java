package com.hoard.engine.land;

import java.util.stream.IntStream;

/** Turns the lie of the land into cells: what is underfoot, what shows where it is steep, and the water. */
final class Soil {
    private final Terrain t;
    private final Volume v;
    private final Roads roads;

    Soil(Terrain t, Volume v, Roads roads) {
        this.t = t;
        this.v = v;
        this.roads = roads;
    }

    void lay(final int x0, final int z0, final int x1, final int z1) {
        IntStream.rangeClosed(z0 >> 4, z1 >> 4).parallel().forEach(cz -> {
            for (int z = Math.max(z0, cz * 16); z <= Math.min(z1, cz * 16 + 15); z++) for (int x = x0; x <= x1; x++) column(x, z);
        });
    }

    /** How far down it has to be solid so that nobody can see under it, whatever is cut into it. */
    private int floor(int x, int z, int top) {
        int low = top;
        for (int dz = -6; dz <= 6; dz += 3) for (int dx = -6; dx <= 6; dx += 3) low = Math.min(low, t.top(x + dx, z + dz));
        low -= 7;
        if (Noise.far(x - 500, z - 500) < 60) low = Math.min(low, 66);
        if (x > 500 && x < 632 && z > 60 && z < 178) low = Math.min(low, 140);
        for (int[] b : BARROWS) if (Math.abs(x - b[0]) < 24 && Math.abs(z - b[1]) < 24) low = Math.min(low, 44);
        return Math.max(1, low);
    }

    private static final int[][] BARROWS = {{380, 820}, {640, 790}, {700, 900}};

    private void column(int x, int z) {
        int i = Terrain.at(x, z), top = t.top(x, z), wet = t.wet[i] & 255, kind = t.kind[i], road = t.road[i];
        float steep = t.steep[i], wild = Noise.at(x, 3, z), patch = Noise.layers(x / 19.0, z / 19.0, 3, 201), broad = Noise.layers(x / 70.0, z / 70.0, 2, 202);
        boolean spray = t.spray[i] != 0, earth = t.earth.get(i) && !spray, cliff = spray || !earth && steep > (kind == Terrain.COLD ? 1.5 : 1.15) + .35 * (patch - .5) * 2, scree = !cliff && !earth && steep > .85 + .3 * (patch - .5) * 2;
        int soil = cliff ? 0 : scree ? 1 : earth ? 7 : 3 + (int) (patch * 2);
        for (int y = floor(x, z, top); y <= top; y++) v.set(x, y, z, y <= top - soil || cliff ? spray ? Noise.value(x / 3.0, y / 3.0, z / 3.0, 213) > .57 && kind != Terrain.COLD ? Vox.MOSSTONE : Vox.BASALT : rock(x, y, z, kind, top) : earth && y > top - 4 && Noise.value(x / 3.0, y / 2.0, z / 3.0, 214) > .4 ? Vox.ROOTS : Vox.DIRT);
        if (!cliff) {
            Vox cap = Walks.lawn(x, z) ? Vox.MOSS : Walks.spring(x, z) ? Vox.MEADOW : cap(x, z, top, wet, kind, steep, wild, patch, broad, scree);
            v.set(x, top, z, cap);
            Vox under = cap == Vox.SEDGE || cap == Vox.MUD ? Vox.MUD : cap == Vox.HEATH || cap == Vox.PEAT ? Vox.PEAT : cap == Vox.SAND || cap == Vox.SHINGLE || cap == Vox.GRAVEL ? cap : cap == Vox.SNOWROCK ? Vox.GRANITE : cap == Vox.DOWN ? Vox.CHALK : null;
            if (under != null) for (int y = top - soil + 1; y < top; y++) v.set(x, y, z, under);
        } else if (kind == Terrain.COLD && top > 126 && steep < 2.6) {
            // The side that had the sun all day is bare, and the one behind it white.
            boolean sunny = t.high(x + 3, z) > t.high(x - 3, z);
            if (steep < (sunny ? 1.05 : 1.7) || (!sunny || steep < 1.9) && ledge(x, z, top)) v.set(x, top, z, Vox.SNOWROCK);
        }
        if (road != 0) road(x, z, i, top, road, kind, wild, patch);
        if (wet > 0) {
            for (int y = top + 1; y <= wet; y++) v.set(x, y, z, Vox.WATER);
            boolean frozen = kind == Terrain.COLD && wet > 100;
            if (frozen) v.set(x, wet, z, Vox.ICE);
            int over = 0;
            for (int k = 0; k < 4; k++) over = Math.max(over, t.wet(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0)));
            if (over > wet) for (int y = over > wet + 1 ? wet : over; y <= over; y++) v.set(x, y, z, frozen ? Vox.ICE : Vox.WATERFALL);
        }
    }

    /** Room for snow to lie: two blocks deep each way. A single step on a slope is blown bare, which is what lets a mountain be read from far off. */
    private boolean ledge(int x, int z, int top) {
        for (int dz = -1; dz <= 1; dz += 2) for (int dx = -1; dx <= 1; dx += 2) if (t.top(x + dx, z) == top && t.top(x, z + dz) == top && t.top(x + dx, z + dz) == top) return true;
        return false;
    }

    Vox rock(int x, int y, int z, int kind, int top) {
        double d = x - 500, e = z - 500;
        if (d * d + e * e < 64 * 64) return Vox.CLIFF;
        switch (kind) {
            case Terrain.COLD: {
                // Beds of slate, a little tilted
                double bed = (y + x * .11 - z * .07 + 5 * Noise.value(x / 40.0, z / 40.0, 211)) / 19;
                double f = bed - Math.floor(bed);
                return f < .24 ? Vox.SLATE : Vox.GRANITE;
            }
            case Terrain.WESTERING: return Vox.BASALT;
            case Terrain.DOWNS: return Vox.CHALK;
            case Terrain.RUSTWOOD:
            case Terrain.SALLOWS: return Noise.value(x / 5.0, y / 4.0, z / 5.0, 212) > .5 ? Vox.MOSSTONE : Vox.STONE;
            default: return Noise.value(x / 5.0, y / 4.0, z / 5.0, 212) > .68 ? Vox.MOSSTONE : Vox.STONE;
        }
    }

    private Vox cap(int x, int z, int top, int wet, int kind, float steep, float wild, float patch, float broad, boolean scree) {
        int shore = t.shore[Terrain.at(x, z)];
        if (wet > 0) {
            if (wet == 62 && kind == Terrain.SALLOWS) return patch > .55 ? Vox.MUD : Vox.PEAT;
            if (wet == 62) return patch > .5 ? Vox.SAND : Vox.SHINGLE;
            return patch > .56 ? Vox.GRAVEL : patch > .4 ? Vox.MUD : Vox.SAND;
        }
        if (Noise.far(x - 500, z - 500) < 50) return Vox.MEADOW;
        if (kind != Terrain.SALLOWS && kind != Terrain.COLD && top <= 65 && shore < 40) return patch > .62 ? Vox.SHINGLE : Vox.SAND;
        switch (kind) {
            case Terrain.COLD: {
                double line = 116 + 22 * (patch - .5) + 14 * (broad - .5) + Math.max(0, 300 - z) * -.08;
                if (top > line + 9) return scree ? Vox.SNOWROCK : Vox.SNOW;
                if (top > line) return scree ? Vox.GRAVEL : patch > .5 ? Vox.SNOWY : Vox.SNOW;
                if (scree) return patch > .5 ? Vox.GRAVEL : Vox.STONE;
                return top > line - 8 && patch > .52 ? Vox.SNOWY : Vox.ALP;
            }
            case Terrain.RUSTWOOD: {
                if (scree) return patch > .5 ? Vox.ROOTS : Vox.MOSS;
                if (shore < 3) return patch > .5 ? Vox.MOSS : Vox.MUD;
                if (broad > .53) return patch > .42 ? Vox.COPPER : patch > .36 ? Vox.LITTER : Vox.GRASS;
                return patch > .56 ? Vox.LITTER : patch < .34 ? Vox.MOSS : Vox.GRASS;
            }
            case Terrain.SALLOWS: return top <= 62 || shore < 2 && patch > .45 ? Vox.MUD : patch > .6 ? Vox.PEAT : patch < .33 ? Vox.MOSS : Vox.SEDGE;
            case Terrain.WESTERING: return scree ? Vox.BASALT : patch > .57 ? Vox.PEAT : patch < .4 ? Vox.ALP : Vox.HEATH;
            case Terrain.DOWNS: return scree ? Vox.CHALK : Vox.DOWN;
            default:
                if (scree) return patch > .55 ? Vox.STONE : Vox.DIRT;
                if (shore < 3 && steep < .5) return patch > .52 ? Vox.GRAVEL : patch < .42 ? Vox.SAND : Vox.MEADOW;
                return Vox.MEADOW;
        }
    }

    private void road(int x, int z, int i, int top, int road, int kind, float wild, float patch) {
        int deck = roads.deck[i] & 255;
        if (deck > 0) {
            v.set(x, deck, z, Vox.PLANK);
            return;
        }
        Vox on = road == Roads.HIGH ? patch > .44 ? Vox.SHINGLE : Vox.SNOW : road == Roads.HOLLOW ? patch > .55 ? Vox.LITTER : Vox.PATH : patch > .66 ? Vox.GRAVEL : Vox.PATH;
        v.set(x, top, z, on);
        v.set(x, top - 1, z, road == Roads.HIGH ? Vox.GRANITE : Vox.DIRT);
        // Half a step before each step up, so that one can run
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
            if (t.road(nx, nz) == 0) continue;
            int d = roads.deck[Terrain.at(nx, nz)] & 255, up = d > 0 ? d : t.top(nx, nz);
            if (up == top + 1) {
                v.set(x, top + 1, z, on, Form.SLAB);
                return;
            }
        }
    }
}
