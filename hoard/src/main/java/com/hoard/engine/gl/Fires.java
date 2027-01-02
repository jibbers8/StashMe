package com.hoard.engine.gl;

import com.hoard.engine.land.Land;
import com.hoard.engine.land.LandFile;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Terrain;
import com.hoard.engine.land.Vox;

import java.util.ArrayList;
import java.util.List;

/** The flames in every hearth and brazier, the smoke over every chimney, wherever a builder marked "fire" or "smoke", and the spray under every fall. Each is worked out afresh from the time, so nothing has to be kept going while we are away. */
final class Fires {
    private static final class Fire {
        final double x, y, z;
        float size;
        final boolean smoke, cold;
        /** A hearth meant for wood, which nobody has had for eleven years. Until they have, somebody's candles stand in it. */
        final boolean bare;
        final int seed;
        double far;

        /** Which of the beacons it is, in the order they catch, or -1. */
        int nth = -1;

        Fire(Places.Place p, boolean smoke, boolean cold, int seed) {
            x = p.x;
            y = p.y;
            z = p.z;
            size = Math.max(.35f, p.size);
            this.smoke = smoke;
            this.cold = cold;
            bare = !cold && !p.name.startsWith("beacon ") && (smoke || p.size >= HEARTH) && !Terrain.kept((int) p.x, (int) p.z);
            this.seed = seed;
        }
    }

    /** Less than this is a brazier or a lamp, and burns whatever there is. */
    static final float HEARTH = .8f;

    private final List<Fire> all = new ArrayList<Fire>();

    private final LandFile land;

    Fires(LandFile land, Places places) {
        this.land = land;
        for (Places.Place p : places.all) if (p.name.startsWith("beacon ")) {
            Fire f = new Fire(p, false, true, all.size());
            f.size = 1.9f;
            f.nth = LINE.indexOf(p.name.charAt(7));
            all.add(f);
        }
        for (Places.Place p : places.all)
            if (p.name.equals("fire") || p.name.equals("smoke") || p.name.startsWith("fire ") || p.name.startsWith("smoke "))
                all.add(new Fire(p, p.name.startsWith("smoke"), land.surface.kind((int) p.x, (int) p.z) == Terrain.COLD && !Terrain.kept((int) p.x, (int) p.z), all.size()));
    }

    /** A number from 0 to 1 that is always the same for the same three. */
    private static float chance(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
    }

    /** The lantern on the wagon we came with. */
    private static final int WAGON_X = 697, WAGON_Y = 111, WAGON_Z = 477;

    /** From far off it is smaller than a pixel, so it is kept as one point of light, always as big to the eye: that is where we came from. */
    private void wagon(Stage s) {
        double dx = WAGON_X + .5 - s.x, dy = WAGON_Y + .5 - s.y, dz = WAGON_Z + .5 - s.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (far < 50 || far > 420 || Vox.of(land.cell(WAGON_X, WAGON_Y, WAGON_Z)) != Vox.LANTERN) return;
        float there = (float) Math.min(1, Math.min((far - 50) / 30, (420 - far) / 80)), still = .9f + .1f * (float) (Math.sin(s.time * 2.1) * Math.sin(s.time * .73));
        // A block nearer to us than the lantern, so that its own glass does not hide it.
        double k = (far - 1.2) / far;
        s.motes.add(new Stage.Mote("dot", s.x + dx * k, s.y + dy * k, s.z + dz * k, (float) far * (s.rich ? .015f : .009f), 0, 1, .62f, .16f, there, 6 * still));
        s.motes.add(new Stage.Mote("glow", s.x + dx * k, s.y + dy * k, s.z + dz * k, (float) far * (s.rich ? .075f : .045f), 0, 1, .5f, .12f, (s.rich ? .75f : .4f) * there * still, 2.4f));
    }

    /** Every eight seconds or so the swell breaks on a stack: a white fan up its western side, and it falls back. */
    private static void breakers(Stage s) {
        for (int n = 0; n < com.hoard.engine.land.Stones.STACKS.length; n++) {
            int[] at = com.hoard.engine.land.Stones.STACKS[n];
            double dx = at[0] - s.x, dz = at[1] - s.z, far = Math.sqrt(dx * dx + dz * dz);
            if (far > 150) continue;
            float beat = 8 + 2 * chance(n, 31, 1), t = s.time / beat + chance(n, 31, 2);
            int round = (int) Math.floor(t);
            float k = (t - round) * beat, hard = .55f + .45f * chance(n, round, 3), near = (float) Math.min(1, (150 - far) / 40);
            if (k > 2.6f) continue;
            for (int i = 0; i < (far > 70 ? 16 : 34); i++) {
                float q = k - .35f * chance(round + n * 977, i, 4), a = (chance(round + n * 977, i, 5) - .5f) * 2.2f, b = chance(round + n * 977, i, 6);
                if (q < 0) continue;
                boolean mist = i % 3 == 0;
                double up = q * (4.5 + 6.5 * b) * hard - (mist ? 2.2 : 4.6) * q * q, out = at[3] * 1.05 + q * (.5 + .9 * b);
                if (up < -.2) continue;
                // From the west, a little to the north, as the waves come.
                double x = at[0] - Math.cos(a - .35) * out, z = at[1] + Math.sin(a - .35) * out;
                if (mist) s.motes.add(new Stage.Mote(PUFFS[(i + round & 0x7fffffff) % 3], x, Land.SEA + 1.2 + up, z, (1.3f + 2.2f * q) * (.6f + at[3] * .09f), 90 * (i + round & 3), 1.3f, 1.3f, 1.32f, .55f * near * hard * Math.max(0, 1 - q / 2.1f), 0));
                else s.motes.add(new Stage.Mote("dot", x, Land.SEA + 1 + up, z, .16f + .2f * b, 0, 1.1f, 1.15f, 1.2f, .9f * near, 0));
            }
        }
    }

    /** As the eye goes from one to the next when the third fire is free. */
    private static final String LINE = "342165";

    /** Seen from mountain to mountain. */
    private static void beacon(Stage s, Fire f, float there) {
        if (f.far < 60 || f.far > 900) return;
        double k = (f.far - 3) / f.far, x = s.x + (f.x - s.x) * k, y = s.y + (f.y + .8 - s.y) * k, z = s.z + (f.z - s.z) * k;
        float in = there * (float) Math.min(1, (f.far - 60) / 30), still = .85f + .15f * (float) (Math.sin(s.time * 5.1 + f.seed) * Math.sin(s.time * 2.3));
        s.motes.add(new Stage.Mote("dot", x, y, z, (float) Math.max(1.6, f.far * .006), 0, 1, .6f, .16f, in, 6 * still));
        s.motes.add(new Stage.Mote("glow", x, y, z, (float) Math.max(8, f.far * .035), 0, 1, .45f, .1f, .6f * in * still, 2.4f));
    }

    void put(Stage s) {
        wagon(s);
        breakers(s);
        List<Fire> lit = new ArrayList<Fire>();
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch), fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        for (Fire f : all) {
            double dx = f.x - s.x, dy = f.y - s.y, dz = f.z - s.z;
            f.far = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float there = f.nth >= 0 ? Math.max(0, Math.min(1, s.fires * 6 - f.nth)) : f.cold || f.bare ? s.fires : 1;
            if (f.nth >= 0 && there > .01f) beacon(s, f, there);
            if (f.bare && !f.smoke && there < 1 && f.far < 26) s.lamps.add(new Stage.Lamp(f.x, f.y + .7, f.z, candles(s, f, there, .95f), candles(s, f, there, .6f), candles(s, f, there, .28f), 6 + 2.5f * f.size));
            if (there <= .01f || f.far > (f.smoke ? 260 : 90)) continue;
            // Behind us there is nothing to see of it. Its light may still fall before us.
            boolean back = dx * fx + dy * fy + dz * fz < -(f.smoke ? 18 : 5 * f.size);
            if (f.smoke) {
                if (!back) smoke(s, f, there);
            } else {
                if (!back) flames(s, f, there);
                if (f.far < 26) lit.add(f);
            }
        }
        // The three nearest light what is round them with a light that is never quite still. Each has faded by the time another takes its place.
        lit.sort((a, b) -> Double.compare(a.far, b.far));
        float next = lit.size() > 3 ? (float) lit.get(3).far : 26;
        for (int k = 0; k < 3 && k < lit.size(); k++) {
            Fire best = lit.get(k);
            float t = s.time + best.seed * 17, still = .62f + .09f * (float) (Math.sin(t * 5.3) * Math.sin(t * 2.3) + .5 * Math.sin(t * 9.1)), k2 = Math.max(0, Math.min(1, Math.min((26 - (float) best.far) / 8, (next - (float) best.far) / 4))) * still * (.5f + .5f * best.size);
            float h = s.hush;
            s.lamps.add(new Stage.Lamp(best.x, best.y + .6 * best.size, best.z, (1.5f - 1.4f * h) * k2, (.72f - .5f * h) * k2, (.26f + .3f * h) * k2, 8 + 5 * best.size));
        }
    }

    /** The light of a dozen of them, which hardly moves. */
    private static float candles(Stage s, Fire f, float there, float much) {
        return much * (1 - there) * (1 - .7f * s.hush) * (float) Math.min(1, (26 - f.far) / 8) * (.97f + .03f * (float) Math.sin(s.time * 3.1 + f.seed));
    }

    /** What a gust carries: leaves, in hops, close behind its front. */
    void gust(Stage s) {
        Stage.Mood m = s.mood;
        if (m.gust <= .02f) return;
        for (int i = 0; i < 46; i++) {
            float life = 1.3f + 1.2f * chance(71, i, 1), t = s.time / life + chance(71, i, 2), k = t - (float) Math.floor(t);
            int round = (int) Math.floor(t);
            // Each falls back through the gust while it flies, and comes down when it has been left behind.
            double across = (chance(round, i, 3) - .5) * 44 + 1.5 * Math.sin(k * 9 + i), back = -1 - (1 + 9 * chance(round, i, 4)) * k;
            double x = m.gustX + m.gustEast * back - m.gustSouth * across, z = m.gustZ + m.gustSouth * back + m.gustEast * across;
            if (x < 0 || z < 0 || x >= Land.SIZE || z >= Land.SIZE || Math.abs(x - s.x) + Math.abs(z - s.z) > 130 || land.surface.water((int) x, (int) z) != 0) continue;
            double high = .15 + (.5 + 2.6 * chance(round, i, 5)) * Math.abs(Math.sin(k * (3.2 + 3 * chance(round, i, 6)))) * (1 - .4 * k);
            float shade = .7f + .5f * chance(round, i, 7);
            // After the spring it is young leaves, and blossom.
            boolean green = s.spring > .5f, petal = green && i % 3 == 0;
            s.motes.add(new Stage.Mote(petal ? "petal" : "leaf", x, land.surface.ground((int) x, (int) z) + 1 + high, z, .16f + .1f * chance(round, i, 8), 400 * k * (chance(round, i, 9) - .3f) + 50 * i, (petal ? .97f : green ? .55f : .85f) * shade, (petal ? .78f : green ? .8f : .6f) * shade, (petal ? .82f : green ? .32f : .36f) * shade, Math.min(1, Math.min(k * 8, (1 - k) * 5)) * m.gust, 0));
        }
    }

    /** The cloud that hangs under a fall, and drops that jump out of it. */
    void spray(Stage s, List<float[]> feet) {
        for (int n = 0; n < feet.size(); n++) {
            float[] f = feet.get(n);
            double dx = f[0] - s.x, dy = f[1] - s.y, dz = f[2] - s.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (far > 170) continue;
            float strong = Math.min(1, f[5] / 7), near = (float) Math.min(1, (170 - far) / 50);
            int seed = 5000 + n * 13, many = far > 70 ? 7 : 14;
            for (int i = 0; i < many; i++) {
                float life = 2.6f + 1.8f * chance(seed, i, 1), t = s.time / life + (i + chance(seed, i, 2)) / many;
                int round = (int) Math.floor(t);
                float k = t - round, a = chance(seed + round, i, 3) - .5f, b = chance(seed + round, i, 4);
                double along = a * (1.2 + f[6] * .6), out = .3 + k * (1.2 + 2.4 * b) * (.5 + strong);
                float size = (1.5f + 3.6f * k) * (.5f + .7f * strong);
                s.motes.add(new Stage.Mote(PUFFS[(i + round & 0x7fffffff) % 3], f[0] + f[3] * out + f[4] * along, f[1] + (.2 + (1.1 + 1.6 * b) * Math.sin(k * 2.2)) * (.4 + strong), f[2] + f[4] * out + f[3] * along, size,
                        90 * (i * 7 + round & 3), 1.5f, 1.5f, 1.5f, .24f * near * strong * Math.min(1, k * 5) * (1 - k), 0));
            }
            if (far > 45) continue;
            for (int i = 0; i < 9; i++) {
                float life = .5f + .35f * chance(seed, i, 11), t = s.time / life + chance(seed, i, 12);
                int round = (int) Math.floor(t);
                float k = (t - round) * life, a = chance(seed + round, i, 13) - .5f, b = chance(seed + round, i, 14);
                double along = a * (1.5 + f[6] * .6), out = .2 + k * (.8 + 2.5 * b), up = k * (2.2 + 2.4 * chance(seed + round, i, 15)) * (.6 + .4 * strong) - 5 * k * k;
                if (up < 0) continue;
                s.motes.add(new Stage.Mote("dot", f[0] + f[3] * out + f[4] * along, f[1] + up, f[2] + f[4] * out + f[3] * along, i % 3 == 0 ? .1f : .06f, 0, 1.1f, 1.2f, 1.25f, .9f, 0));
            }
        }
    }

    private void flames(Stage s, Fire f, float there) {
        float size = f.size * (.6f + .4f * there) * (1 - .6f * s.hush), h = s.hush;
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
                    1 - .85f * h, .4f + .42f * hot * hot - .2f * h, .07f + .24f * hot * hot * hot + .9f * h, Math.min(1, (1 - k) * 2.2f), .8f + .75f * hot));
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
