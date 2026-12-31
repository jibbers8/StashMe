package com.hoard.engine.land;

import java.util.stream.IntStream;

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

    /** How high the ground is before anybody touches it. */
    public static float height(int x, int z) {
        double dx = x - 512, dz = z - 512, d = Math.sqrt(dx * dx + dz * dz);
        float h = 66 + 14 * Noise.layers(x / 130.0, z / 130.0, 5, 3);
        h += smooth(380, 120, z) * (30 + 90 * Noise.ridges(x / 170.0, z / 170.0, 6, 9));
        h = mix(h, 60, smooth(640, 900, z) * .8f);
        h = mix(h, 40, smooth(230, 110, x));
        h = mix(h, 88, smooth(70, 34, d));
        h = mix(h, 54, smooth(60, 80, d) * smooth(130, 100, d) * smooth(20, -60, -dz));
        return h;
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float smooth(float from, float to, double x) {
        double t = Math.max(0, Math.min(1, (x - from) / (to - from)));
        return (float) (t * t * (3 - 2 * t));
    }

    /** Everything between these corners, which is all of it unless somebody is only trying something out. */
    public Country build(final int x0, final int z0, final int x1, final int z1) {
        IntStream.rangeClosed(z0 >> 4, z1 >> 4).parallel().forEach(cz -> {
            for (int z = Math.max(z0, cz * 16); z <= Math.min(z1, cz * 16 + 15); z++)
                for (int x = x0; x <= x1; x++) {
                    int h = (int) height(x, z);
                    boolean cold = h > 118 + 12 * Noise.value(x / 20.0, z / 20.0, 5), beach = h < 64;
                    float slope = Math.max(Math.abs(height(x + 2, z) - height(x - 2, z)), Math.abs(height(x, z + 2) - height(x, z - 2)));
                    for (int y = Math.max(0, h - 24); y <= h; y++)
                        v.set(x, y, z, slope > 6 ? Vox.CLIFF : y < h - 3 ? Vox.STONE : cold ? Vox.SNOW : beach ? Vox.SAND : y == h ? Vox.GRASS : Vox.DIRT);
                    for (int y = h + 1; y <= Land.SEA; y++) v.set(x, y, z, Vox.WATER);
                    if (h >= 64 && !cold && slope <= 4 && Noise.at(x, 1, z) < .3f) v.set(x, h + 1, z, Vox.TALL_GRASS);
                }
        });
        new com.hoard.engine.land.build.Masonry(this).build(x0, z0, x1, z1);
        for (int z = z0 + 8; z < z1 - 8; z += 9)
            for (int x = x0 + 8; x < x1 - 8; x += 9) {
                int tx = x + (int) (Noise.at(x, 7, z) * 7), tz = z + (int) (Noise.at(x, 8, z) * 7), h = (int) height(tx, tz);
                if (!claimed(tx, tz) && h > 64 && h < 112 && Noise.value(tx / 60.0, tz / 60.0, 77) > (tx > 640 ? .3 : .62) && Math.hypot(tx - 512, tz - 512) > 75) tree(tx, h + 1, tz);
            }
        for (int a = 0; a < 40; a++) {
            int x = 512 + (int) (22 * Math.cos(a * Math.PI / 20)), z = 512 + (int) (22 * Math.sin(a * Math.PI / 20));
            v.fill(x, 80, z, x + 2, 100 + a % 2, z + 2, Vox.BRICK.cell());
            if (a % 5 == 0) v.set(x + 1, 101 + a % 2, z + 1, Vox.LANTERN);
        }
        places.mark("start", 512.5, height(512, 440) + 2, 440.5, 0, 0);
        return this;
    }

    private void tree(int x, int y, int z) {
        int tall = 6 + (int) (Noise.at(x, 2, z) * 6);
        for (int i = -1; i < tall; i++) v.set(x, y + i, z, Vox.OAK_WOOD);
        for (int k = 0; k < 4; k++) {
            double cx = x + (Noise.at(x, 20 + k, z) - .5) * 7, cy = y + tall - 1 + Noise.at(x, 30 + k, z) * 3, cz = z + (Noise.at(x, 40 + k, z) - .5) * 7, r = 2 + Noise.at(x, 50 + k, z) * 1.6;
            for (int a = -4; a <= 4; a++) for (int b = -3; b <= 3; b++) for (int c = -4; c <= 4; c++) {
                int px = (int) cx + a, py = (int) cy + b, pz = (int) cz + c;
                double d = Math.hypot(Math.hypot(px - cx, pz - cz), (py - cy) * 1.4);
                if (d < r + Noise.at(px, py, pz) * .8 - .4 && v.cell(px, py, pz) == 0) v.set(px, py, pz, Vox.OAK_LEAF);
            }
        }
    }
}
