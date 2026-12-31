package com.hoard.engine.land;

import java.util.BitSet;
import java.util.stream.IntStream;

/**
 * What weather makes of a rock face. The ground is only a height for every column, so a cliff made from it runs straight up; here every face is
 * laid in beds a few blocks thick, some standing out and some worn back, with ledges, cracks, overhangs and fallen rock at the foot.
 * It is done after the building, so that nothing built has the ground taken from under it.
 */
final class Cliffs {
    private static final int N = Land.SIZE;
    private final Country c;
    private final Terrain t;
    private final Volume v;
    private final Soil soil;
    /** The bed each height belongs to, before it is tilted. */
    private static final int[] BED = new int[400];

    static {
        for (int y = 0, bed = 0; y < BED.length; bed++) for (int thick = 3 + (int) (4.99 * Noise.at(bed, 641, 7)); thick > 0 && y < BED.length; thick--) BED[y++] = bed;
    }

    Cliffs(Country c, Soil soil) {
        this.c = c;
        this.soil = soil;
        t = c.terrain;
        v = c.v;
    }

    void weather(int x0, int z0, int x1, int z1) {
        final int[] was = new int[N * N];
        Terrain.each((x, z, i) -> was[i] = t.top(x, z));
        // Neither under what is built, nor in a road, nor beside a fall, nor where somebody is to stand
        final BitSet keep = new BitSet(N * N), clear = new BitSet(N * N);
        for (int z = 0; z < N; z++)
            for (int x = 0; x < N; x++) {
                int i = Terrain.at(x, z);
                if (c.claimed(x, z) || t.road[i] != 0 || t.spray[i] != 0) round(keep, x, z, 2);
                if (c.claimed(x, z) || t.spray[i] != 0) clear.set(i);
                else if (t.road[i] != 0) round(clear, x, z, 1);
            }
        for (Places.Place p : c.places.all) {
            round(keep, (int) p.x, (int) p.z, 3);
            round(clear, (int) p.x, (int) p.z, 2);
        }
        final int[] now = was.clone();
        // Sixteen rows at a time, as two may not write in the same section at once
        IntStream.rangeClosed(z0 >> 4, z1 >> 4).parallel().forEach(cz -> {
            for (int z = Math.max(Math.max(8, z0), cz * 16); z <= Math.min(Math.min(N - 9, z1), cz * 16 + 15); z++) for (int x = Math.max(8, x0); x <= Math.min(N - 9, x1); x++) column(x, z, was, now, keep, clear);
        });
        for (int z = Math.max(8, z0); z <= Math.min(N - 9, z1); z++)
            for (int x = Math.max(8, x0); x <= Math.min(N - 9, x1); x++) {
                int i = Terrain.at(x, z);
                if (now[i] != was[i]) t.high[i] = now[i] + .5f;
            }
        for (int z = Math.max(8, z0); z <= Math.min(N - 9, z1); z++) for (int x = Math.max(8, x0); x <= Math.min(N - 9, x1); x++) ledge(x, z, was);
    }

    private static void round(BitSet b, int x, int z, int far) {
        for (int dz = -far; dz <= far; dz++) for (int dx = -far; dx <= far; dx++) if (Terrain.in(x + dx, z + dz)) b.set(Terrain.at(x + dx, z + dz));
    }

    private void column(int x, int z, int[] was, int[] now, BitSet keep, BitSet clear) {
        int i = Terrain.at(x, z), top = was[i], lo = 999, hi = 0;
        boolean kept = keep.get(i), clean = clear.get(i);
        if (kept && clean) return;
        double gx = 0, gz = 0;
        for (int dz = -4; dz <= 4; dz++)
            for (int dx = -4; dx <= 4; dx++) {
                int h = was[i + dz * N + dx];
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
                gx += dx * (h - top);
                gz += dz * (h - top);
            }
        if (hi - lo < 8) return;
        double l = Noise.far(gx, gz);
        if (l < .01) return;
        gx /= l;
        gz /= l;
        double much = Terrain.smooth(7, 14, hi - lo), crack = Math.abs(Noise.value(x / 11.0, z / 11.0, 642) - .5), worn = Noise.value(x / 6.0, z / 6.0, 643);
        int wet = 0;
        for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) wet = Math.max(wet, t.wet[i + dz * N + dx] & 255);
        int own = t.wet[i] & 255, highest = top;
        double tilt = 5 * Noise.value(x / 26.0, z / 26.0, 644) + x * .07 - z * .05 + 60;
        boolean based = own == 0 || !clean && out(x, z, own, was, gx, gz, tilt, much, crack, worn, lo, hi) >= own;
        for (int y = hi + 1; y > lo; y--) {
            boolean is = y <= top;
            if (is ? kept || y <= wet : clean || !based && y <= own + 2) continue;
            boolean will = out(x, z, y, was, gx, gz, tilt, much, crack, worn, lo, hi) >= y;
            if (is == will) continue;
            if (will) v.set(x, y, z, soil.rock(x, y, z, t.kind[i], hi));
            else v.set(x, y, z, 0);
        }
        if (own > 0 && !based) return;
        if (own > 0 && t.top(x, z) < own) {
            for (int y = top + 1; y <= own; y++) v.set(x, y, z, soil.rock(x, y, z, t.kind[i], hi));
            t.wet[i] = 0;
        }
        for (highest = hi + 1; highest > lo - 1 && v.cell(x, highest, z) == 0; highest--) ;
        now[i] = highest;
    }

    /** How high the ground is where this height of the face is taken from: farther in for a bed that is worn back, farther out for one that stands out. */
    private int out(int x, int z, int y, int[] was, double gx, double gz, double tilt, double much, double crack, double worn, int lo, int hi) {
        int bed = BED[Math.max(0, Math.min(BED.length - 1, (int) (y + tilt)))];
        double o = 4.2 * Noise.at(bed, 645, 3) - 2 + 3.4 * (Noise.value(x / 7.0, z / 7.0, 650 + bed) - .5) + 1.4 * (.5 - (y - lo) / (double) (hi - lo));
        if (crack < .022) o -= 2.6;
        // Fallen rock at the foot
        if (y - lo < 6) o += (6 - (y - lo)) * .75 * Math.max(0, worn * 2 - .5);
        o = Math.max(-3, Math.min(4, o)) * much;
        int sx = (int) Math.floor(x + .5 + gx * o), sz = (int) Math.floor(z + .5 + gz * o);
        return was[Terrain.at(sx, sz)];
    }

    /** Earth, grass and rubble on whatever stands out far enough to hold it. */
    private void ledge(int x, int z, int[] was) {
        int i = Terrain.at(x, z), top = t.top(x, z), level = 0;
        if (top == was[i] || c.claimed(x, z) || t.wet[i] != 0) return;
        for (int k = 0; k < 4; k++) if (Math.abs(t.top(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0)) - top) <= 1) level++;
        float patch = Noise.value(x / 5.0, top / 4.0, z / 5.0, 646);
        if (level < 2 || patch < .3) return;
        int kind = t.kind[i];
        boolean castle = Noise.far(x - 500, z - 500) < 72;
        Vox on;
        if (kind == Terrain.COLD && !castle) on = top > 118 ? Vox.SNOWROCK : patch > .55 ? Vox.GRAVEL : Vox.ALP;
        else if (kind == Terrain.WESTERING) on = patch > .6 ? Vox.HEATH : patch > .45 ? Vox.ALP : Vox.BASALT;
        else if (kind == Terrain.DOWNS) on = patch > .45 ? Vox.DOWN : Vox.CHALK;
        else if (kind == Terrain.RUSTWOOD) on = patch > .62 ? Vox.LITTER : patch > .45 ? Vox.MOSS : Vox.ROOTS;
        else on = patch > .5 ? Vox.MEADOW : patch > .4 ? Vox.ROOTS : Vox.GRAVEL;
        v.set(x, top, z, on);
    }
}
