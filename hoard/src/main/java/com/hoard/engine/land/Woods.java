package com.hoard.engine.land;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Where trees stand. The old ones take their room first, then the grown ones between them, then the young wherever light is left. */
public final class Woods {
    private static final int N = Terrain.N;
    static final int OAK = 0, BEECH = 1, BIRCH = 2, PINE = 3, COAST = 4, WILLOW = 5, APPLE = 6, SNAG = 7, FALLEN = 8, STUMP = 9, BUSH = 10, THORN = 11, YEW = 12, GREEN = 13;

    /** One of them. */
    private static final class Spot {
        final int kind, x, z;
        final double age, room;
        /** How it has grown: see Tree. */
        int form;

        Spot(int kind, int x, int z, double age, double room) {
            this.kind = kind;
            this.x = x;
            this.z = z;
            this.age = age;
            this.room = room;
        }
    }

    public static final int SORROW_X = 905, SORROW_Z = 612;

    private final Country c;
    private final Terrain t;
    private final List<Spot> spots = new ArrayList<Spot>();
    /** What has been given room so far, by squares of 16. */
    @SuppressWarnings("unchecked")
    private final List<Spot>[] near = new List[64 * 64];
    /** How many leaves are over each column, and whose. */
    final byte[] cover = new byte[N * N], whose = new byte[N * N];

    private final Stones stones;

    Woods(Country c, Stones stones) {
        this.c = c;
        this.stones = stones;
        t = c.terrain;
    }

    void plant(final int x0, final int z0, final int x1, final int z1) {
        for (int[] h : Walks.TREES) keep(new Spot(h[0], h[1], h[2], h[3] / 100.0, room(h[0], h[3] / 100.0)));
        orchard();
        layer(21, 1, 0);
        layer(13, .62, 1);
        layer(8, .3, 2);
        layer(9, 0, 3);
        layer(5, 0, 4);
        final ThreadLocal<Tree> growers = ThreadLocal.withInitial(() -> new Tree(t, 64, 72));
        List<Tree.Grown> grown = spots.parallelStream().filter(s -> s.x > x0 - 24 && s.x < x1 + 24 && s.z > z0 - 24 && s.z < z1 + 24).map(s -> grow(growers.get(), s)).collect(Collectors.toList());
        // The greatest of them stands at the back of its hollow, with its door to the open floor
        if (SORROW_X > x0 - 60 && SORROW_X < x1 + 60 && SORROW_Z > z0 - 60 && SORROW_Z < z1 + 60) put(new Tree(t, 128, 104).sorrow(SORROW_X, 74, SORROW_Z), x0, z0, x1, z1, true);
        for (Tree.Grown g : grown) put(g, x0, z0, x1, z1);
        Walks.hedges(c, x0, z0, x1, z1);
        Walks.lamp(c, x0, z0, x1, z1);
    }

    private static double room(int kind, double age) {
        switch (kind) {
            case OAK: case GREEN: return 3.5 + 8.5 * age;
            case BEECH: return 3 + 6 * age;
            case PINE: return 1.8 + 2.6 * age;
            case BIRCH: return 3;
            case COAST: return 3 + 3 * age;
            case WILLOW: return 3 + 4 * age;
            case APPLE: return 4;
            case YEW: return 2.6 + 2 * age;
            case BUSH: return 1 + age;
            case THORN: return 2.5;
            default: return 1.6;
        }
    }

    /** The way of growing that is rarest among its kind close by, so that no two alike stand side by side. */
    private int form(Spot s) {
        int first = Noise.hash(s.x, 475, s.z) >>> 8, best = 0, many = s.age < .6 ? Tree.FORMS - 1 : Tree.FORMS;
        double least = 1e9;
        for (int q = 0; q < many; q++) {
            int f = (first + q) % many;
            double like = 0;
            for (int j = (s.z >> 4) - 2; j <= (s.z >> 4) + 2; j++)
                for (int i = (s.x >> 4) - 2; i <= (s.x >> 4) + 2; i++) {
                    if ((i | j) < 0 || i > 63 || j > 63 || near[j * 64 + i] == null) continue;
                    for (Spot o : near[j * 64 + i]) if (o.kind == s.kind && o.form == f) like += 1 / (16 + Noise.far(o.x - s.x, o.z - s.z) * Noise.far(o.x - s.x, o.z - s.z));
                }
            if (like < least - 1e-12) {
                least = like;
                best = f;
            }
        }
        return best;
    }

    private boolean keep(Spot s) {
        spots.add(s);
        int k = (s.z >> 4) * 64 + (s.x >> 4);
        if (near[k] == null) near[k] = new ArrayList<Spot>();
        near[k].add(s);
        return true;
    }

    /** Whether there is room for this one. In a wood, crowns run into each other a little. */
    private boolean clear(double x, double z, double room, double tight) {
        for (int j = ((int) z >> 4) - 2; j <= ((int) z >> 4) + 2; j++)
            for (int i = ((int) x >> 4) - 2; i <= ((int) x >> 4) + 2; i++) {
                if ((i | j) < 0 || i > 63 || j > 63 || near[j * 64 + i] == null) continue;
                for (Spot s : near[j * 64 + i]) if (Noise.far(s.x - x, s.z - z) < (s.room + room) * tight) return false;
            }
        return true;
    }

    private void orchard() {
        for (int j = 0; j < 5; j++)
            for (int i = 0; i < 6; i++) {
                int x = 636 + i * 9 - j * 3, z = 582 + j * 9 + i * 2;
                if (Noise.at(x, 411, z) < .14 || !c.free(x, z, 3)) continue;
                keep(new Spot(APPLE, x, z, .5, 4));
            }
    }

    /** @param pass 0 the old, 1 the grown, 2 the young, 3 dead and fallen, 4 bushes */
    private void layer(int grid, double age, int pass) {
        for (int gz = 0; gz * grid < N; gz++)
            for (int gx = 0; gx * grid < N; gx++) {
                int x = gx * grid + (int) (Noise.at(gx, 420 + pass, gz) * grid), z = gz * grid + (int) (Noise.at(gx, 430 + pass, gz) * grid);
                if (x < 3 || z < 3 || x > N - 4 || z > N - 4) continue;
                float dice = Noise.at(x, 440 + pass, z), other = Noise.at(x, 450 + pass, z);
                Spot s = choose(x, z, pass, age * (.82 + .36 * Noise.at(x, 460, z)), dice, other);
                if (s == null) continue;
                int road = s.kind == BUSH ? 3 : s.kind == FALLEN || s.kind == STUMP || s.kind == SNAG ? 5 : 2 + (int) (s.room * .34);
                if (!c.free(x, z, road) && !(s.kind == WILLOW && t.wet(x, z) == 62 && t.top(x, z) >= 60)) continue;
                if (stones.taken.get(Terrain.at(x, z))) continue;
                if (!clear(x, z, s.room, t.kind(x, z) == Terrain.RUSTWOOD ? .6 : t.kind(x, z) == Terrain.COLD ? .72 : .85)) continue;
                if (inTheWay(x, z, tall(s)) || Walks.blocks(t, x, z, tall(s), s.room) || Sites.blocks(x, z, 3 + s.room * 1.2)) continue;
                double hollow = Math.min(Noise.far(x - 905, z - 640) - 40, Noise.far(x - SORROW_X, z - SORROW_Z) - 27);
                if (hollow < s.room || hollow < 14 && s.age > .4 && s.kind <= PINE) continue;
                if (s.kind <= BEECH) s.form = form(s);
                keep(s);
            }
    }

    /** The first sight of the vale is kept open: nothing on the way down stands higher than the line from the eye to the far shore of the lake. */
    private boolean inTheWay(int x, int z, double tall) {
        double dx = 700 - x, dz = z - 470, d = Noise.far(dx, dz), a = Math.atan2(dz, Math.max(.1, dx));
        if (d < 11) return true;
        return dx > 0 && d < 150 && a > -.86 && a < .5 && t.top(x, z) + tall > 109.6 - .19 * d;
    }

    /** About how high one of these gets. */
    private static double tall(Spot s) {
        switch (s.kind) {
            case OAK: case GREEN: return 10 + 16 * s.age;
            case BEECH: return 12 + 18 * s.age;
            case PINE: return 10 + 22 * s.age;
            case BIRCH: return 17;
            case FALLEN: case STUMP: case BUSH: return 3;
            default: return 11;
        }
    }

    private Spot choose(int x, int z, int pass, double age, float dice, float other) {
        int kind = t.kind(x, z), top = t.top(x, z), shore = t.shore[Terrain.at(x, z)];
        float thick = Noise.layers(x / 60.0, z / 60.0, 3, 470), beech = Noise.layers(x / 70.0, z / 70.0, 2, 202), steep = t.steep[Terrain.at(x, z)];
        switch (kind) {
            case Terrain.RUSTWOOD: {
                // Clearings, and a wood that opens towards the vale
                double wood = Terrain.smooth(.3, .44, thick) * (.45 + .55 * Terrain.smooth(690, 740, x));
                if (pass == 0) return dice < wood * .62 && beech < .5 ? spot(OAK, x, z, age) : null;
                if (pass == 1) return dice < wood * .95 ? spot(beech > .53 ? BEECH : other < .16 ? BIRCH : other < .3 ? YEW : OAK, x, z, beech > .53 ? age * 1.35 : age) : null;
                if (pass == 2) return dice < (wood > .5 ? .34 : .5) ? spot(beech > .56 && other > .2 ? BEECH : other < .42 ? BIRCH : other < .7 ? YEW : OAK, x, z, age * .7) : null;
                if (pass == 3) return dice < .1 * wood ? spot(other < .5 ? FALLEN : other < .8 ? STUMP : SNAG, x, z, .3 + other * .7) : null;
                return dice < (beech > .53 ? .03 : .16) ? spot(BUSH, x, z, other) : null;
            }
            case Terrain.VALE: {
                double copse = Terrain.smooth(.56, .64, thick), high = Terrain.smooth(350, 320, z);
                if (pass == 0) return dice < .055 + copse * .4 ? spot(OAK, x, z, age * .95) : null;
                if (pass == 1) return dice < .03 + copse * .8 + high * .3 ? spot(high > other ? PINE : shore < 9 && shore > 1 ? WILLOW : OAK, x, z, age) : null;
                if (pass == 2) return dice < .02 + copse * .5 + high * .3 + (shore < 8 ? .14 : 0) ? spot(high > other ? PINE : shore < 8 ? WILLOW : BIRCH, x, z, age) : null;
                if (pass == 3) return dice < .02 + .05 * copse ? spot(other < .5 ? FALLEN : STUMP, x, z, .3 + other) : null;
                return dice < .035 + copse * .2 ? spot(BUSH, x, z, other) : null;
            }
            case Terrain.COLD: {
                double line = 168 + 16 * (thick - .5), wood = Terrain.smooth(line, line - 22, top) * Terrain.smooth(.36, .5, thick) * Terrain.smooth(1.4, 1, steep);
                if (pass == 0) return dice < wood * .5 ? spot(PINE, x, z, age) : null;
                if (pass == 1) return dice < wood * .85 ? spot(PINE, x, z, age) : null;
                if (pass == 2) return dice < wood * .8 + .03 * (top < line ? 1 : 0) ? spot(PINE, x, z, age * 1.1) : null;
                if (pass == 3) return dice < .06 * (top < line + 8 ? 1 : 0) ? spot(other < .3 ? FALLEN : SNAG, x, z, other) : null;
                return null;
            }
            case Terrain.SALLOWS: {
                double wood = Terrain.smooth(.44, .6, thick);
                if (pass == 0) return dice < .1 + wood * .34 ? spot(WILLOW, x, z, .6 + .4 * other) : null;
                if (pass == 1) return dice < .05 + wood * .22 ? spot(other < .7 ? WILLOW : SNAG, x, z, .2 + .5 * other) : null;
                if (pass == 3) return dice < .04 ? spot(other < .6 ? FALLEN : STUMP, x, z, other) : null;
                return pass == 4 && dice < .02 ? spot(BUSH, x, z, other * .5) : null;
            }
            case Terrain.WESTERING: {
                double wood = Terrain.smooth(.52, .64, thick);
                if (pass == 0 || pass == 1) return dice < .035 + wood * .5 ? spot(COAST, x, z, pass == 0 ? .8 + .2 * other : .3 + .5 * other) : null;
                return pass == 4 && dice < .06 ? spot(BUSH, x, z, other * .6) : null;
            }
            default: {
                double hanger = Terrain.smooth(.6, .68, thick);
                if (pass == 0) return dice < hanger * .7 ? spot(BEECH, x, z, age) : null;
                if (pass == 1) return dice < hanger * .7 + .02 ? spot(hanger > .3 ? BEECH : THORN, x, z, age) : null;
                return pass == 4 && dice < .04 ? spot(BUSH, x, z, other) : null;
            }
        }
    }

    private static Spot spot(int kind, int x, int z, double age) {
        age = Math.max(0, Math.min(1.05, age));
        return new Spot(kind, x, z, age, room(kind, age));
    }

    private Tree.Grown grow(Tree k, Spot s) {
        int x = s.x, z = s.z, y = t.top(x, z) + 1, where = t.kind(x, z);
        long seed = Noise.hash(x, 471, z);
        float tint = Noise.value(x / 44.0, z / 44.0, 472), own = Noise.at(x, 473, z), lost = Noise.at(x, 474, z);
        k.bare = where == Terrain.RUSTWOOD && s.kind <= BEECH ? lost < .1 ? .85 : lost < .3 ? .4 : .06 : 0;
        k.form = s.form;
        switch (s.kind) {
            case OAK: {
                if (where != Terrain.RUSTWOOD && x < 670) return k.oak(x, y, z, seed, s.age, Vox.VALE_LEAF, own < .5 ? Vox.OAK_GOLD : Vox.VALE_LEAF);
                float hue = tint * .7f + own * .5f - .1f;
                return hue < .34 ? k.oak(x, y, z, seed, s.age, Vox.OAK_GOLD, Vox.OAK_LEAF) : hue < .82 ? k.oak(x, y, z, seed, s.age, Vox.OAK_LEAF, Vox.OAK_GOLD, Vox.OAK_LEAF) : k.oak(x, y, z, seed, s.age, Vox.RED_LEAF, Vox.OAK_LEAF);
            }
            case GREEN: return k.oak(x, y, z, seed, s.age, Vox.VALE_LEAF, Vox.APPLE_LEAF, Vox.VALE_LEAF);
            case BEECH: return k.beech(x, y, z, seed, s.age, Vox.BEECH_LEAF, own < .4 ? Vox.OAK_GOLD : Vox.BEECH_LEAF);
            case YEW: return k.yew(x, y, z, seed, s.age);
            case BIRCH: return k.birch(x, y, z, seed, Vox.BIRCH_LEAF);
            case PINE: return k.pine(x, y, z, seed, s.age, Terrain.smooth(104, 128, y) * .9);
            case COAST: return k.coast(x, y, z, seed, s.age);
            case WILLOW: return k.willow(x, y, z, seed, s.age, where == Terrain.SALLOWS && !Walks.curtain(x, z) ? own < .2 ? .5 : 0 : .95);
            case APPLE: return k.apple(x, y, z, seed, Vox.APPLE_LEAF);
            case SNAG: return k.snag(x, y, z, seed, s.age, where == Terrain.COLD);
            case FALLEN: return k.fallen(x, y, z, seed, s.age > .75 ? 1.5 : s.age > .45 ? 1 : .5, 6 + 9 * s.age);
            case STUMP: return k.stump(x, y, z, seed, s.age > .6 ? 1.5 : 1);
            case THORN: return k.apple(x, y, z, seed, Vox.BUSH);
            default: return where == Terrain.WESTERING ? k.bush(x, y, z, seed, s.age, Vox.APPLE_BARK, Vox.COAST_LEAF) : where == Terrain.RUSTWOOD ? k.bush(x, y, z, seed, s.age, Vox.APPLE_BARK, Vox.BUSH, own < .3 ? Vox.OAK_LEAF : Vox.BUSH) : k.bush(x, y, z, seed, s.age, Vox.APPLE_BARK, Vox.BUSH);
        }
    }

    /** Puts one into the country: wood through anything that gives way, leaves only where there is nothing. */
    void put(Tree.Grown g, int x0, int z0, int x1, int z1) {
        put(g, x0, z0, x1, z1, false);
    }

    private void put(Tree.Grown g, int x0, int z0, int x1, int z1, boolean anyway) {
        java.util.Set<Integer> holds = anyway ? null : holding(g);
        for (int i = 0; i < g.at.length; i++) {
            int x = g.x + (g.at[i] & 255), z = g.z + (g.at[i] >> 8 & 255), y = g.y + (g.at[i] >> 16), what = g.what[i] & 0xFFFF;
            if (x < x0 || z < z0 || x > x1 || z > z1) continue;
            // A limb that leaves the map and comes in again would hang there.
            if (x == 0 || z == 0 || x == Land.SIZE - 1 || z == Land.SIZE - 1) continue;
            Vox v = Vox.of(what);
            int was = c.v.cell(x, y, z);
            if (v.look == Vox.Look.SOLID) {
                if (c.claimed(x, z) && !anyway || was != 0 && what >> 8 != 0 || holds != null && !holds.contains(g.at[i])) continue;
                c.v.set(x, y, z, what);
            } else if (was == 0) {
                if (holds != null && v.look == Vox.Look.LEAF && !holds.contains(g.at[i])) continue;
                c.v.set(x, y, z, what);
                int k = Terrain.at(x, z);
                if (v.look == Vox.Look.LEAF && cover[k] < 100) cover[k]++;
                whose[k] = (byte) v.ordinal();
            }
        }
    }

    /** Where a tree reaches over something built it is lopped, and what hung on beyond that is lopped with it: the wood that still holds, and the leaves that hang on it. Null for all of it. */
    private java.util.Set<Integer> holding(Tree.Grown g) {
        java.util.Set<Integer> wood = new java.util.HashSet<Integer>(), leaves = new java.util.HashSet<Integer>(), holds = new java.util.HashSet<Integer>();
        boolean lopped = false;
        int foot = Integer.MAX_VALUE;
        for (int i = 0; i < g.at.length; i++) {
            Vox.Look look = Vox.of(g.what[i] & 0xFFFF).look;
            if (look == Vox.Look.LEAF) leaves.add(g.at[i]);
            if (look != Vox.Look.SOLID) continue;
            if (c.claimed(g.x + (g.at[i] & 255), g.z + (g.at[i] >> 8 & 255))) lopped = true;
            else {
                wood.add(g.at[i]);
                foot = Math.min(foot, g.at[i] >> 16);
            }
        }
        if (!lopped) return null;
        java.util.ArrayDeque<Integer> next = new java.util.ArrayDeque<Integer>();
        // what is as low as the ground is held by it, whether or not the trunk is
        for (int k : wood) if (k >> 16 <= foot || c.v.cell(g.x + (k & 255), g.y + (k >> 16) - 1, g.z + (k >> 8 & 255)) != 0) next.add(k);
        holds.addAll(next);
        while (!next.isEmpty()) {
            int k = next.poll();
            for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int n = k + dx + (dz << 8) + (dy << 16);
                if (wood.contains(n) && holds.add(n)) next.add(n);
            }
        }
        // Leaves stay as far as a clump reaches from wood that stayed
        next.addAll(holds);
        for (int far = 0; far < 7 && !next.isEmpty(); far++)
            for (int left = next.size(); left > 0; left--) {
                int k = next.poll();
                for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                    int n = k + dx + (dz << 8) + (dy << 16);
                    if (leaves.contains(n) && holds.add(n)) next.add(n);
                }
            }
        return holds;
    }
}
