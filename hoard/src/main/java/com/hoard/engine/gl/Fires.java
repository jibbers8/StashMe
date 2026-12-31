package com.hoard.engine.gl;

import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Terrain;

import java.util.ArrayList;
import java.util.List;

/** The flames in every hearth and brazier and the smoke over every chimney, wherever a builder marked "fire" or "smoke". Each is worked out afresh from the time, so nothing has to be kept going while we are away. */
final class Fires {
    private static final class Fire {
        final double x, y, z;
        final float size;
        final boolean smoke, cold;
        final int seed;
        double far;

        Fire(Places.Place p, boolean smoke, boolean cold, int seed) {
            x = p.x;
            y = p.y;
            z = p.z;
            size = Math.max(.35f, p.size);
            this.smoke = smoke;
            this.cold = cold;
            this.seed = seed;
        }
    }

    private final List<Fire> all = new ArrayList<Fire>();

    Fires(LandFile land, Places places) {
        for (Places.Place p : places.all)
            if (p.name.equals("fire") || p.name.equals("smoke") || p.name.startsWith("fire ") || p.name.startsWith("smoke "))
                all.add(new Fire(p, p.name.startsWith("smoke"), land.surface.kind((int) p.x, (int) p.z) == Terrain.COLD, all.size()));
    }

    /** A number from 0 to 1 that is always the same for the same three. */
    private static float chance(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
    }

    void put(Stage s) {
        List<Fire> lit = new ArrayList<Fire>();
        for (Fire f : all) {
            double dx = f.x - s.x, dy = f.y - s.y, dz = f.z - s.z;
            f.far = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float there = f.cold ? s.fires : 1;
            if (there <= .01f || f.far > (f.smoke ? 260 : 90)) continue;
            if (f.smoke) smoke(s, f, there);
            else {
                flames(s, f, there);
                if (f.far < 26) lit.add(f);
            }
        }
        // The two nearest light what is round them with a light that is never quite still.
        for (int k = 0; k < 2 && !lit.isEmpty(); k++) {
            Fire best = lit.get(0);
            for (Fire f : lit) if (f.far < best.far) best = f;
            lit.remove(best);
            float t = s.time * 1.0f + best.seed * 17, still = .5f + .28f * (float) (Math.sin(t * 7.3) * Math.sin(t * 3.1) + .5 * Math.sin(t * 13.7)), k2 = Math.max(0, Math.min(1, (26 - (float) best.far) / 8)) * still * (.5f + .5f * best.size);
            s.lamps.add(new Stage.Lamp(best.x, best.y + .6 * best.size, best.z, 1.5f * k2, .72f * k2, .26f * k2, 5 + 4 * best.size));
        }
    }

    private void flames(Stage s, Fire f, float there) {
        float size = f.size * (.6f + .4f * there);
        int many = Math.max(3, Math.min(26, Math.round((f.far < 30 ? 11 : 5) * Math.max(.6f, f.size))));
        for (int i = 0; i < many; i++) {
            float life = .55f + .4f * chance(f.seed, i, 1), t = s.time / life + chance(f.seed, i, 2);
            int round = (int) Math.floor(t);
            float k = t - round, a = chance(f.seed + round * 31, i, 3) * 6.283f, out = (float) Math.sqrt(chance(f.seed + round * 31, i, 4)) * .34f * size * (1 - k * .8f);
            // Wide and yellow at the foot, small and red where it goes out. Its size goes by whole pixels.
            float big = Math.round((.62f - .46f * k) * (.7f + .6f * chance(f.seed + round, i, 5)) * size * 8) / 8f, hot = 1 - k;
            if (big <= 0) continue;
            double wave = Math.sin(s.time * 5 + i) * .05 * k;
            s.motes.add(new Stage.Mote("flame", f.x + Math.cos(a) * out + wave, f.y + (.12 + k * (.85 + .5 * chance(f.seed + round, i, 6))) * size, f.z + Math.sin(a) * out, big, (round & 1) == 0 ? 0 : 8,
                    1, .4f + .42f * hot * hot, .07f + .24f * hot * hot * hot, Math.min(1, (1 - k) * 2.2f), .8f + .75f * hot));
        }
        if (f.far > 40) return;
        for (int i = 0; i < 3; i++) {
            float life = 1.8f + 1.4f * chance(f.seed, i, 11), t = s.time / life + chance(f.seed, i, 12);
            int round = (int) Math.floor(t);
            float k = t - round, a = chance(f.seed + round * 31, i, 13) * 6.283f;
            if (chance(f.seed + round, i, 14) > .55f) continue;
            double w = Math.sin(s.time * 2.3 + i * 2) * .25 * k;
            s.motes.add(new Stage.Mote("dot", f.x + Math.cos(a) * (.15 + .5 * k) * size + w, f.y + (.5 + 2.6 * k) * size, f.z + Math.sin(a) * (.15 + .5 * k) * size, .05f, 0, 1, .5f, .12f, 1 - k * k, 1.8f));
        }
    }

    private static final String[] PUFFS = {"smoke", "smoke_1", "smoke_2"};

    private void smoke(Stage s, Fire f, float there) {
        int many = f.far > 120 ? 9 : 16;
        float life = 15;
        for (int i = 0; i < many; i++) {
            float t = s.time / life + (i + .5f * chance(f.seed, i, 21)) / many;
            int round = (int) Math.floor(t);
            float k = t - round, a = chance(f.seed + round, i, 22) - .5f, b = chance(f.seed + round, i, 23) - .5f;
            // It goes up quickly at first, then leans over with the wind the clouds go by.
            double up = 9.5 * Math.pow(k, .72) * (.8 + .3 * f.size), east = k * k * 7 + a * (.3 + 1.6 * k), south = k * k * 2.2 + b * (.3 + 1.6 * k);
            float size = f.size * (.45f + 2.1f * k), alpha = .42f * there * Math.min(1, k * 9) * (1 - k) * (float) Math.max(0, Math.min(1, (260 - f.far) / 60));
            float grey = .62f + .14f * chance(f.seed, i, 24);
            s.motes.add(new Stage.Mote(PUFFS[(i + round) % 3], f.x + east, f.y + up, f.z + south, size, 90 * ((i * 7 + round) & 3), grey, grey * .97f, grey, alpha, 0));
        }
    }
}
