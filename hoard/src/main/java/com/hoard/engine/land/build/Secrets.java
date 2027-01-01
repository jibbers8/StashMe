package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/** Two places nobody mentions. Each can be seen from a long way off, and looks wrong. */
final class Secrets extends Home {
    private static final Mix WET = Mix.of(Vox.BASALT).worn(Vox.MOSSTONE, .45), BONE = Mix.of(Vox.BONE);

    Secrets(Country c) {
        super(c, 0, 0, 0);
    }

    void build(int x0, int z0, int x1, int z1) {
        if (near(452, 634, x0, z0, x1, z1)) fall();
        if (near(732, 415, x0, z0, x1, z1)) ribs(at(732, 415, 0));
    }

    private static boolean near(int x, int z, int x0, int z0, int x1, int z1) {
        return x + 40 >= x0 && x - 40 <= x1 && z + 40 >= z0 && z - 40 <= z1;
    }

    // ---- behind the water

    /**
     * Where the lake goes over its edge there is a lamp, on the wrong side of the water. Somebody has lived in there for the peace, and has spent it
     * building a boat. It is a good boat. It is wider than the door.
     */
    private void fall() {
        int y = 67, lip = 76;
        // one sheet of water from the lip to the pool, where it used to come down by the stairs
        for (int x = 448; x <= 455; x++) {
            boolean wet = x > 448;
            box(x, 62, 634, x, lip - 1, 634, WET);
            for (int z = 632; z < 634; z++) {
                box(x, 72, z, x, lip - 1, z, WET);
                clear(x, lip + 1, z, x, lip + 3, z);
                set(x, lip, z, wet ? Vox.WATER : Vox.MOSSTONE);
            }
            clear(x, lip + 1, 634, x, lip + 3, 634);
            set(x, lip, 634, wet ? Vox.WATERFALL : Vox.MOSSTONE);
            clear(x, y, 635, x, lip + 2, 638);
            if (wet) box(x, y - 1, 635, x, lip, 635, Vox.WATERFALL, Form.FULL);
            else box(x, 62, 635, x, lip - 3, 635, WET);
        }
        for (int z = 635; z <= 636; z++) for (int x = 456; x <= 457; x++) for (int h = y; h < lip; h++) if (v.vox(x, h, z) == Vox.WATER) set(x, h, z, Vox.WATERFALL);
        // stones that go to the foot of it, and do not stop there
        for (int x = 448; x <= 452; x++) box(x, 62, 636, x, x == 448 ? y : y - 1, 636, WET);
        box(450, 62, 637, 451, y - 1, 637, WET);
        box(451, 62, 635, 453, y - 1, 635, WET);
        for (int x = 451; x <= 453; x++) set(x, y, 635, Vox.WATERFALL);

        // the cave, no higher than the bed of the lake allows
        boolean[][][] hollow = new boolean[16][16][8];
        for (int x = 440; x < 455; x++) for (int z = 620; z < 634; z++) for (int h = y; h < y + 6; h++) {
            double a = (x - 446.5) / 6.3, b = (z - 627.2) / 4.1, d = (h - y) / 5.2;
            boolean in = a * a + b * b + d * d < 1 || x >= 450 && x <= 453 && z > 627 && h < y + 3;
            for (int s = 0; s < 5 && in; s++) in = c.terrain.top(x + (s == 1 ? 1 : s == 2 ? -1 : 0), z + (s == 3 ? 1 : s == 4 ? -1 : 0)) >= h + 2 || z > 631 && x > 449;
            hollow[x - 440][z - 620][h - y] = in;
        }
        for (int x = 440; x < 455; x++) for (int z = 620; z < 634; z++) for (int h = y; h < y + 6; h++) {
            if (!hollow[x - 440][z - 620][h - y]) continue;
            for (int k = -1; k <= 1; k++) for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) if (v.vox(x + i, h + k, z + j) != Vox.WATER && v.vox(x + i, h + k, z + j) != Vox.WATERFALL && !empty(x + i, h + k, z + j)) set(x + i, h + k, z + j, WET);
        }
        for (int x = 440; x < 455; x++) for (int z = 620; z < 634; z++) for (int h = y; h < y + 6; h++) if (hollow[x - 440][z - 620][h - y]) {
            clear(x, h, z, x, h, z);
            if (h == y) set(x, y - 1, z, luck(x, 5, z) < .55 ? Vox.SHINGLE : Vox.GRAVEL);
        }
        // the door, the window with the lamp in it, and as far as he got with making the door wider
        clear(452, y, 634, 452, y + 1, 634);
        set(453, y, 634, WET, Form.SLAB);
        clear(453, y + 1, 634, 453, y + 1, 634);
        set(454, y, 633, WET, Form.SLAB);
        clear(450, y + 1, 634, 450, y + 2, 634);
        lamp(450, y + 1, 634);
        set(453, y, 633, WET, Form.LOW);
        set(451, y, 633, WET, Form.LAYER2);
        set(453, y + 1, 632, Vox.TALLY);
        set(454, y + 1, 632, Vox.TALLY);
        set(454, y + 2, 632, Vox.TALLY_END);

        // the boat on its blocks, across the middle, where he has had to walk round it
        for (int z = 625; z <= 629; z += 4) box(446, y, z, 447, y, z, Vox.OAK_WOOD, Form.BEAM_X);
        box(446, y, 627, 447, y, 627, Vox.OAK_WOOD, Form.BEAM_X);
        boat(446, y + 1, 625, S, Vox.PLANK);
        // one chair, two cups: he had somebody in mind
        table(449, y, 625, 450, 625);
        chair(449, y, 624, N);
        set(449, y + 1, 625, Vox.BRASS, Form.CUP);
        set(450, y + 1, 625, Vox.BRASS, Form.CUP);
        candles(442, y, 629);
        bed(442, y, 626, N, Vox.CLOTH_BLUE);
        set(442, y, 628, Vox.LEATHER, Form.BOOTS);
        barrel(444, y, 624);
        lantern(448, y + 2, 627);
        spot("chest 50", 444, y, 630, N);
        mark("secret.fall", 449.5, y, 628.5, S, 0);
        claim(439, 619, 458, 638);
    }

    // ---- what the hill has grown over

    /** How high the turf stands over the floor, that far from the middle. */
    private static double turf(double u, double w) {
        double d = u * u / 272.0 + w * w / 92.0;
        return d >= 1 ? -99 : 10.4 * (1 - d);
    }

    /** From the road, a hill with hoops. From beside it, a dragon that lay down here before there was a road. Between two of her ribs there is a way in, and she is let. */
    private void ribs(Home p) {
        int y = p.stand(0, 8) - 1;
        for (int w = -11; w <= 11; w++) for (int u = -18; u <= 18; u++) {
            double h = turf(u, w);
            if (h < 0) continue;
            int g = p.ground(u, w), to = y - 1 + (int) Math.round(h + p.luck(u / 3, 2, w / 3) * .7);
            if (to <= g) continue;
            Vox cap = v.vox(p.x(u, w), g, p.z(u, w));
            p.box(u, g, w, u, to - 1, w, Mix.of(Vox.DIRT).worn(Vox.ROOTS, .35));
            p.set(u, to, w, cap);
            float l = p.luck(u, 9, w);
            if (l < .34) p.set(u, to + 1, w, l < .1 ? Vox.MEADOW_TALL : Vox.MEADOW_SHORT, Form.FULL);
        }
        // inside her
        for (int w = -6; w <= 6; w++) for (int u = -13; u <= 13; u++) for (int h = 0; h < 8; h++) {
            double a = u / 12.5, b = w / 5.7, d = h / 7.4;
            if (a * a + b * b + d * d < 1) p.set(u, y + h, w, Vox.AIR);
            if (h == 0 && a * a + b * b < 1) p.set(u, y - 1, w, p.luck(u, 4, w) < .3 ? Vox.GRAVEL : Vox.DIRT);
        }
        // her back, and a spine for every joint of it, which is what shows along the top
        for (int u = -15; u <= 16; u++) {
            int top = y - 1 + (int) Math.round(Math.max(1, turf(u, 0)));
            p.set(u, top - 1, 0, Vox.BONE);
            p.set(u, top, 0, Vox.BONE);
            if (Math.abs(u) < 12) p.set(u, Math.min(top - 2, y + 7), 0, Vox.BONE);
            p.set(u, top + 1, 0, Vox.AIR);
            if (Math.floorMod(u, 3) == 0) {
                int tall = Math.abs(u) < 8 ? 3 : Math.abs(u) < 13 ? 2 : 1;
                for (int k = 1; k <= tall; k++) p.set(u, top + k, 0, Vox.BONE, k == tall ? Form.POST : k == 1 ? Form.FULL : Form.PILLAR);
            }
        }
        // ribs: hoops in the turf outside, arches within, and the same bone both times
        for (int u = -10; u <= 11; u += 3) for (int s = -1; s <= 1; s += 2) for (int k = 0, was = 0; k <= 40; k++) {
            double t = k / 40.0 * Math.PI / 2, small = Math.sqrt(1 - u * u / 170.0);
            double out = Math.sin(t) * 6.1 * small, up = Math.cos(t) * 7.6 * small;
            p.set(u, (int) Math.floor(y + up), (int) Math.round(out) * s, Vox.BONE);
            int w = (int) Math.round(Math.sin(t) * 8.4 * small) * s;
            // Each place once: the ground beneath the bone would be found again, one lower.
            if (w == 0 || w == was) continue;
            was = w;
            int g = p.ground(u, w);
            if (g > y - 1 + 1) {
                p.set(u, g, w, Vox.BONE);
                if (Math.abs(w) < 7) p.set(u, g + 1, w, Vox.BONE, Form.SLAB);
                else p.set(u, g + 1, w, Vox.AIR);
            }
        }
        // where the turf has fallen through between two of them, and the evening gets in
        for (int w = 2; w <= 4; w++) for (int u = -6; u <= -5; u++) for (int h = 4; h < 14; h++) if (v.vox(p.x(u, w), y + h, p.z(u, w)) != Vox.BONE) p.set(u, y + h, w, Vox.AIR);
        for (int h = 6; h < 14; h++) for (int w = -2; w <= -1; w++) p.set(3, y + h, w, Vox.AIR);

        // the way in: two wide, and low enough to take one's hat off
        for (int w = 4; w <= 12; w++) for (int u = 0; u <= 1; u++) {
            int g = p.ground(u, w);
            if (w > 8 && g <= y) {
                if (g == y) p.set(u, y + 1, w, Vox.AIR);
                continue;
            }
            p.set(u, y - 1, w, Vox.DIRT);
            for (int h = 0; h < 2; h++) p.set(u, y + h, w, Vox.AIR);
            if (w > 6) for (int h = 2; h < 6; h++) p.set(u, y + h, w, Vox.AIR);
        }
        for (int u = 0; u <= 1; u++) for (int w = 8; w <= 13; w++) if (p.ground(u, w) == y - 1 && p.ground(u, w + 1) == y) {
            p.set(u, y, w, Vox.MUD, Form.SLAB);
            break;
        }
        for (int u = -1; u <= 2; u++) p.set(u, y + 2, 6, Vox.BONE);

        // the head, sunk to the eyes, looking down the hill at whoever is coming
        int e = p.ground(-21, 0);
        for (int k = 0; k < 11; k++) {
            double wide = k < 5 ? 2.7 - Math.abs(k - 2) * .2 : 2.3 - (k - 4) * .17;
            p.lump(-17.5 - k, e + 1.1 - k * .12, k * .25, 1.2, wide * (k < 5 ? .95 : .7), wide, BONE);
        }
        for (int s = -1; s <= 1; s += 2) {
            // an eye with nothing in it, a horn, and teeth in the grass
            int w = s * 2 + (s > 0 ? 1 : 0);
            p.set(-20, e + 2, w, Vox.COAL);
            p.set(-21, e + 2, w, Vox.COAL);
            for (int k = 0; k < 7; k++) {
                int a = -17 + (int) Math.round(k * .9), b = s * (2 + (int) Math.round(Math.sin(k / 6.0 * 2.4) * 2.2)), h = e + 3 + (int) Math.round(k * .75);
                p.set(a, h, b, Vox.BONE, k > 4 ? Form.PILLAR : Form.FULL);
                if (k > 0) p.set(a, h - 1, b, Vox.BONE, k > 4 ? Form.PILLAR : Form.FULL);
            }
        }
        // the tail, in and out of the ground like a stitch
        for (int k = 0; k < 15; k++) {
            int a = 17 + k, b = (int) Math.round(Math.sin(k / 9.0) * 5), g = p.ground(a, b);
            if (k % 5 == 4) continue;
            p.set(a, g, b, Vox.BONE);
            if (k % 5 == 1 || k % 5 == 2) p.set(a, g + 1, b, Vox.BONE, k > 9 ? Form.SLAB : Form.THICK);
        }

        // who has it now. He hung the lamp where her heart was, and sleeps under it
        p.lantern(-3, y + 4, 0);
        p.bonfire(6, y, 1);
        p.box(-8, y, -3, -6, y, -2, Vox.LEATHER, Form.LAYER3);
        p.set(-8, y, -3, Vox.LEATHER, Form.SLAB);
        p.set(-8, y, -2, Vox.LEATHER, Form.SLAB);
        p.set(-8, y, 2, Vox.BONES, Form.SLAB);
        p.set(-7, y, 3, Vox.BONES, Form.LAYER3);
        p.set(9, y, -2, Vox.SKULL);
        p.barrel(8, y, 3);
        p.barrel(7, y, -3);
        p.spot("camp secret 1", -1, y, -1, S);
        p.spot("chest 51", -10, y, 0, E);
        p.mark("secret.ribs", .5, y, 2.5, S, 0);
        p.claim(-31, -12, 32, 13);
        p.settle(-33, y - 3, -14, 34, y + 20, 14);
    }
}
