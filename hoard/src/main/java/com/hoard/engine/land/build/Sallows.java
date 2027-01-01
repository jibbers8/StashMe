package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** The drowned south: barrows, a village up to its eaves, and Saint Orrin's, where the dead go to church. */
final class Sallows extends Home {
    Sallows(Country c) {
        super(c, 0, 0, 0);
    }

    // ---- barrows: a passage, a room, a stair, and a room that is worse

    void barrow(int x, int z, int faces, int n) {
        Home p = new Home(c, x, z, faces ^ 2);
        int y = p.stand(0, 0);
        p.round(0, 0, 13, y - 1, 5);
        for (int w = -14; w <= 14; w++) for (int u = -14; u <= 14; u++) {
            double d = Math.hypot(u, w * 1.0), h = 9.5 * Math.sqrt(Math.max(0, 1 - d * d / 196)) + (Noise.value(u / 4.0 + n * 9, w / 4.0, 3) - .5) * 1.6;
            for (int k = 0; k < (int) h; k++) p.set(u, y + k, w, k < (int) h - 1 ? Vox.DIRT : p.z(u, w) - z < -3 - 5 * p.luck(u, 5, w) ? Vox.MOSS : Vox.SEDGE);
        }
        Mix s = Mix.TOMB, m = Mix.of(Vox.TOMB, Vox.TOMB, Vox.TOMB_MARK);
        // kerb stones, and two great ones with a lintel for the door
        for (int i = 0; i < 26; i++) {
            double a = i * Math.PI / 13;
            int u = (int) Math.round(Math.cos(a) * 14), w = (int) Math.round(Math.sin(a) * 14);
            if (Math.abs(u) < 4 && w > 0) continue;
            p.footing(u, y + p.pick(2, i, n, 1), w, Mix.MENHIR);
        }
        for (int e = -1; e <= 1; e += 2) for (int h = 0; h < 4; h++) for (int w = 13; w <= 14; w++) for (int k = 2; k <= 3; k++) p.set(e * k, y + h, w, h == 1 && w == 14 ? Mix.of(Vox.TOMB_MARK) : Mix.MENHIR);
        p.box(-4, y + 4, 12, 4, y + 5, 14, s);
        // passage
        p.box(-2, y - 1, 5, 2, y + 3, 13, s);
        p.clear(-1, y, 5, 1, y + 2, 15);
        // upper room, its roof stepping in
        p.box(-6, y - 1, -5, 6, y + 5, 5, m);
        for (int k = 0; k < 5; k++) p.clear(-5 + Math.max(0, k - 2), y + k, -4 + Math.max(0, k - 2), 5 - Math.max(0, k - 2), y + k, 4 - Math.max(0, k - 2));
        p.clear(-1, y, 4, 1, y + 2, 6);
        for (int e = -1; e <= 1; e += 2) {
            p.box(e * 5, y, -2, e * 5, y, 2, Vox.TOMB, Form.SLAB);
            p.set(e * 5, y + 1, 0, Vox.BONES, Form.LAYER2);
            p.candles(e * 4, y, 3);
        }
        // down
        p.box(-3, y - 9, -13, 3, y - 1, -2, s);
        p.box(-8, y - 10, -14, 8, y - 3, -1, m);
        p.clear(-7, y - 8, -13, 7, y - 5, -11);
        p.clear(-7, y - 8, -10, -2, y - 5, -2);
        p.clear(2, y - 8, -10, 7, y - 5, -2);
        p.box(-7, y - 9, -13, 7, y - 9, -2, s);
        // The second has no aisles to lie in: a narrow hall, with the tombs along it.
        int out = n == 2 ? 4 : 7;
        if (n == 2) {
            p.box(-7, y - 8, -10, -5, y - 5, -2, m);
            p.box(5, y - 8, -10, 7, y - 5, -2, m);
        }
        for (int i = 0; i < 8; i++) for (int u = -1; u <= 1; u++) {
            p.set(u, y - 1 - i, -3 - i, s, Form.STAIR_S);
            for (int h = 0; h < 4; h++) if (i > 1 || h < 3) p.set(u, y - i + h, -3 - i, AIR);
        }
        p.box(-1, y - 8, -13, 1, y - 8, -12, Vox.TOMB_MARK, Form.LAYER7);
        for (int e = -1; e <= 1; e += 2) for (int w = -12; w <= -3; w += 3) {
            p.set(e * out, y - 8, w, Vox.TOMB, Form.SLAB);
            p.set(e * out, y - 7, w, Vox.BONES, Form.LAYER2);
            if (n == 1) p.candles(e * 6, y - 8, w + 1);
            // Further off there are fewer, and only as many as it takes to see who gets up.
            if (n == 2 && (w / 3 & 1) == (e > 0 ? 0 : 1) || n == 3 && w == (e > 0 ? -3 : -6)) p.candles(e * (out - 1 + n / 2 - n / 3), y - 8, w + 1);
        }
        p.candles(-2, y - 8, -13);
        if (n == 3) {
            // Over the third the roof has come in, and the evening with it. Roots hold what is left of it: nobody gets down that way.
            p.clear(3, y - 4, -12, 5, y + 7, -10);
            for (int u = 3; u <= 5; u++) p.set(u, y - 2, u % 2 == 0 ? -12 : -11, Vox.ROOTS, Form.LAYER3);
            for (int w = -12; w <= -10; w++) p.box(3, y - 1, w, 5, y - 1, w, Vox.OAK_BARK, Form.BEAM_X);
            p.set(4, y - 8, -11, Vox.DIRT);
            p.set(4, y - 7, -11, Vox.TOMB, Form.LAYER3);
            for (int k = 0; k < 8; k++) {
                int u = 4 + (k < 3 ? k - 1 : k < 5 ? (k - 3) * 2 - 1 : k - 6), w = -11 + (k < 3 ? -1 : k < 5 ? 0 : 1);
                p.set(u, y - 8, w, k % 3 == 1 ? Vox.TOMB : Vox.DIRT, Form.layer(2 + p.pick(4, u, 7, w)));
            }
        } else p.candles(2, y - 8, -13);
        p.spot("door barrow " + n, 0, y, 14, S);
        p.spot("chest " + (19 + n), 0, y - 7, -13, S);
        p.mark("camp sallows " + n, .5, y, .5, S, 6);
        p.mark("crypt " + n, .5, y - 8, -11.5, S, 6);
        p.claim(-15, -15, 15, 15);
    }

    // ---- the drowned village

    void village() {
        int bed = 57, by = 62;
        // Round the sunk houses the land comes down to the water slowly, as if it had sunk with them.
        for (int z = 720; z <= 800; z++) for (int x = 376; x <= 454; x++) {
            double d = Math.hypot((x - 415) / 1.05, z - 760) + Noise.value(x / 7.0, z / 7.0, 9) * 6 - 3;
            if (d < 21 || d < 34 && c.terrain.road(x, z) == 0 && !c.claimed(x, z)) {
                int g = ground(x, z), to = (int) (d < 21 ? bed + Math.max(0, d - 16) * 1.1 : 62.5 + (d - 21) * .42);
                if (to < g) {
                    level(x, z, g, to);
                    for (int y = to + 1; y <= by; y++) set(x, y, z, Vox.WATER);
                }
                if (d < 21) claim(x, z, x, z);
            }
        }
        int[][] at = {{406, 750, 2, 9, 8, 2, 0}, {421, 748, 3, 8, 8, 1, 2}, {404, 766, 1, 9, 7, 1, 3}, {413, 776, 2, 8, 7, 1, 2}};
        Mix[] tops = {Mix.TILE, Mix.SLATE, Mix.THATCH, Mix.SHAKE};
        for (int i = 0; i < at.length; i++) {
            House h = new House(new Home(c, at[i][0], at[i][1], at[i][2]), bed + 1 + i % 2, at[i][3], at[i][4], at[i][5]);
            h.fill = Mix.LIME;
            h.top = tops[at[i][6]];
            h.lit = false;
            h.stack = i % 2 == 0 ? E : W;
            h.build();
            for (int w = h.B - 1; w <= 2; w++) for (int u = h.L - 1; u <= h.R + 1; u++) for (int y = bed + 1; y <= by; y++) {
                Vox v = h.get(u, y, w);
                if (v == AIR || v == Vox.TORCH || v == Vox.EMBERS || v == Vox.IVY) h.set(u, y, w, Vox.WATER);
            }
            if (i == 0) {
                h.set(0, h.floor(1) + 1, 0, Vox.PANE_LIT, Form.PANE_X);
                h.candles(0, h.floor(1), -2);
                h.bed(2, h.floor(1), 0, S, Vox.CLOTH_BLUE);
                h.spot("chest 23", -2, h.floor(1), -2, S);
                // its upper door gives on to the planks
                h.door(1, h.floor(1), 1, S, 1, Vox.BOARD);
                h.clear(1, h.floor(1), 2, 1, h.floor(1), 2);
            }
        }
        // Nothing burns under water.
        for (java.util.Iterator<com.hoard.engine.land.Places.Place> i = c.places.all.iterator(); i.hasNext(); ) {
            com.hoard.engine.land.Places.Place p = i.next();
            if ((p.name.equals("fire") || p.name.equals("smoke")) && Math.hypot(p.x - 415, p.z - 760) < 26) i.remove();
        }
        // planks from the shore to the one lamp that is lit
        for (int i = -20; i <= 26; i++) {
            int x = 430 - i, z = i < 0 ? Math.max(751, 757 + i / 2) : 757 - (i > 14 ? (i - 14) / 3 : 0);
            if (i < -10 && ground(x, z) > by) continue;
            for (int b = 0; b < 2; b++) {
                set(x, by + 1, z + b, Vox.PLANK_OLD, luck(x, 2, z + b) < .08 ? Form.LAYER2 : Form.SLAB);
                clear(x, by + 2, z + b, x, by + 4, z + b);
            }
            if (i % 5 == 0) for (int y = by + 1; y > ground(x, z) - 1; y--) set(x, y, z - 1, Vox.TIMBER, Form.PILLAR);
        }
        // They come in through the wall higher than the floor is, and whoever steps down has to get up again.
        set(404, by, 752, Vox.CRATE);
        settle(392, bed - 3, 734, 442, 90, 786);
        lampPost(414, by + 1, 762, N);
        for (int y = by; y > bed - 1; y--) set(414, y, 762, Vox.TIMBER, Form.PILLAR);
        mark("camp sallows 4", 415.5, by + 2, 757.5, W, 14);
        mark("sight village", 434.5, by + 2, 755.5, W, 0);
    }

    // ---- Saint Orrin's

    /** Stand on this in the nave with one's feet wet, and on this at the dry ends. */
    static final int WET = 62, DRY = 64;

    void cathedral() {
        Home p = at(520, 905, 0);
        Mix stone = Mix.PALE.damp(Vox.PALE_MOSS, 58, 16), trim = Mix.PALE_TRIM;
        int west = -46, east = 42, half = 19, aisle = WET + 17, high = WET + 31;
        p.claim(west - 6, -half - 6, east + 20, half + 6);
        for (int w = -half - 1; w <= half + 1; w++) for (int u = west - 1; u <= east + 1; u++) {
            p.footing(u, WET - 1, w, stone);
            if (Math.abs(w) < half - 1 && u > west + 1 && u < east - 1) {
                p.set(u, WET - 1, w, Mix.FLAGS);
                p.set(u, WET, w, Vox.WATER);
                for (int y = WET + 1; y < high + 18; y++) if (p.get(u, y, w) != AIR) p.set(u, y, w, AIR);
            }
        }
        // outer walls
        for (int k = 0; k < 2; k++) p.walls(west + k, WET - 1, -half + k, east - k, aisle, half - k, stone);
        p.course(west, WET + 2, -half, east, half, trim, STAIR);
        p.course(west, aisle, -half, east, half, trim, OVER);
        // the arcades: columns every eight, arches between, wall and windows over
        int bays = 11;
        for (int i = 0; i <= bays; i++) {
            int u = west + 4 + i * 8 - 2;
            for (int s = -1; s <= 1; s += 2) {
                int w = s * 11;
                if (i > 0 && i < bays) p.column(u, WET - 1, w, WET + 12, stone, trim);
                // flying buttress and its pier
                for (int h = p.stand(u, s * (half + 2)) - 3; h < aisle + 3; h++) for (int k = 1; k <= 3; k++) if (h < aisle - k * 4 + 6) p.set(u, h, s * (half + k), h == aisle - k * 4 + 5 ? trim : stone, h == aisle - k * 4 + 5 ? STAIR[s > 0 ? N : S] : Form.FULL);
                boolean fallen = i >= 3 && i <= 6 && s < 0;
                if (!fallen) for (int k = 0; k < 8; k++) {
                    p.set(u, aisle + 3 + k, s * (half - k), trim, STAIR[s > 0 ? N : S]);
                    p.set(u, aisle + 2 + k, s * (half - k), stone, Form.FULL);
                }
                if (i < bays) {
                    for (int k = 1; k < 8; k++) {
                        int rise = (int) Math.round(Math.sqrt(16 - (k - 4) * (k - 4)) * 1.2);
                        for (int h = WET + 13 + rise; h <= high; h++) p.set(u + k, h, w, h == WET + 13 + rise ? trim : stone);
                    }
                    for (int h = WET + 13; h <= high; h++) p.set(u, h, w, h < WET + 14 ? trim : stone);
                    p.lancet(s < 0 ? u + 5 : u + 3, WET + 21, w, 3, 7, s < 0 ? S : N, 1, p.luck(i, s, 4) < .4 ? Vox.STAIN_BLUE : null, trim);
                    p.lancet(s < 0 ? u + 5 : u + 3, WET + 5, s * half, 3, 9, s < 0 ? N : S, 2, p.luck(i, s, 5) < .5 ? Vox.STAIN_GREEN : null, trim);
                }
            }
            for (int h = WET + 13; h <= high; h++) for (int s = -1; s <= 1; s += 2) p.set(u, h, s * 10, trim, h == WET + 13 ? OVER[s > 0 ? S : N] : Form.WALL_N.turned(s > 0 ? 2 : 0));
            // the ribs of the roof: every one still there, with less and less between them
            for (int w = -10; w <= 10; w++) {
                int h = high + (int) Math.round((1 - Math.pow(Math.abs(w) / 11.0, 1.6)) * 11);
                boolean gone = i == 4 && w > -3 && w < 6 || i == 7 && w > 2;
                if (gone) continue;
                p.set(u, h, w, trim);
                p.set(u, h + 1, w, stone);
                if (Math.abs(w) > 5) p.set(u, h - 1, w, trim, OVER[w > 0 ? S : N]);
            }
            for (int k = 1; k < 8 && i < bays; k++) for (int w = -11; w <= 11; w++) {
                int h = high + (int) Math.round((1 - Math.pow(Math.min(11, Math.abs(w)) / 11.0, 1.6)) * 11);
                double keep = Noise.value((u + k) / 7.0, w / 7.0, 21) * .7 + Noise.value((u + k) / 2.0, w / 2.0, 22) * .3 + (Math.abs(w) > 8 ? .25 : 0) + (i > 7 ? .28 : i < 1 ? .1 : -.12);
                if (keep > .5) p.set(u + k, h + 1, w, stone);
            }
            // aisle roofs, mostly down
            for (int k = 1; k < 8 && i < bays; k++) for (int s = -1; s <= 1; s += 2) for (int w = 12; w < half; w++) if (Noise.value((u + k) / 5.0, (w * s) / 5.0, 23) > .42 + (s < 0 && i > 2 && i < 7 ? .3 : 0)) p.set(u + k, aisle + 1 + (half - w) / 2, w * s, Mix.SLATE, (half - w) % 2 == 0 ? Form.SLAB : Form.FULL);
        }
        westWindow(p, west, high, stone, trim);
        eastEnd(p, east, high, stone, trim);
        p.settle(west - 3, WET, -half - 5, east + 12, WET + 80, half + 5);
        organ(p, west);
        fittings(p, west, east);
        Home q = new Home(c, 585, 905, 0);
        q.spot("person quill", -2, q.stand(-2, -4), -4, W);
        mark("lair dirge", 516.5, WET, 905.5, W, 36);
        mark("sight nave", 556, DRY, 905.5, W, 0);
    }

    /** All the light there is in here comes through this: eighteen wide, thirty high, and the sun in the middle of it. */
    private void westWindow(Home p, int west, int high, Mix stone, Mix trim) {
        for (int k = 0; k < 2; k++) for (int w = -12; w <= 12; w++) {
            int roof = high + (int) Math.round((1 - Math.pow(Math.min(11, Math.abs(w)) / 11.0, 1.6)) * 11) + 2;
            for (int y = WET; y <= roof; y++) {
                double half = y < WET + 24 ? 9.5 : 9.5 * Math.sqrt(Math.max(0, 1 - Math.pow((y - WET - 24) / 13.0, 1.7)));
                boolean open = y > WET + 5 && Math.abs(w) < half;
                boolean rim = open && Math.abs(w) >= half - 1;
                if (!open || rim) p.set(west + k, y, w, rim ? trim : stone);
                else {
                    p.set(west + k, y, w, AIR);
                    if (k == 1) continue;
                    // tracery: four mullions, a bar, and a wheel in the head
                    double d = Math.hypot(w, y - (WET + 25)), a = Math.atan2(y - (WET + 25), w);
                    boolean wheel = d < 6.6 && (d > 5.5 || d < 1.5 && d > .5 || d >= 1.5 && Math.abs(Math.sin(a * 4)) * d < .75);
                    boolean mullion = d >= 6.6 && (w == -5 || w == 0 || w == 5 || y == WET + 13);
                    if (wheel || mullion) p.set(west, y, w, trim, wheel ? Form.WALL_E : y == WET + 13 && w % 5 != 0 ? Form.BEAM_Z : Form.THICK);
                    else if (Noise.value(w / 2.5, y / 2.5, 41) > (y > WET + 18 ? .5 : .7)) {
                        int hue = d < 6.6 ? (int) Math.floorMod(Math.round(a * 8 / Math.PI), 2) : Math.floorMod(w + y / 4, 4);
                        p.set(west, y, w, hue == 0 ? Vox.STAIN_GOLD : hue == 1 ? Vox.STAIN_RED : hue == 2 ? Vox.STAIN_BLUE : Vox.STAIN_GREEN, Form.PANE_Z);
                    }
                }
            }
        }
    }

    /** How long the pipes are from the outside in, on either side. The first two stand on the floor, in the water; the rest on the case. */
    private static final int[] PIPES = {20, 19, 14, 11, 9, 6, 4};

    /**
     * The organ stands under the great window in two halves, so that whoever built it could have the sun between them. Twenty-two pipes in three
     * widths, and a gap at the south end where the lowest was. One can walk round behind.
     */
    private void organ(Home p, int west) {
        int u = west + 5;
        for (int s = -1; s <= 1; s += 2) {
            // the case, up to its shoulders in weed
            p.box(u - 1, WET, s * 7, u, WET + 3, s * 3, Mix.of(Vox.PLANK_DARK));
            for (int k = 3; k <= 7; k += 2) for (int h = 0; h < 4; h++) p.set(u, WET + h, s * k, Vox.TIMBER);
            for (int k = 3; k <= 7; k++) {
                p.set(u + 1, WET + 3, s * k, Vox.TIMBER_LIE, OVER[W]);
                if (p.luck(k, s, 71) < .7) p.set(u, WET, s * k, Vox.PALE_MOSS);
            }
            for (int i = 0; i < 7; i++) {
                int w = s * (9 - i), foot = i < 2 ? WET : WET + 4;
                Form wide = i < 4 ? Form.THICK : i < 6 ? Form.PILLAR : Form.POST;
                if (i == 0 && s > 0) continue;
                for (int h = 0; h < PIPES[i]; h++) p.set(u, foot + h, w, h == (i < 2 ? 4 : 1) ? Vox.PIPE_MOUTH : foot + h < WET + 2 + p.pick(3, i, s, 72) ? Vox.PIPE_WEED : Vox.PIPE, wide);
            }
            // the thin ones behind, which only show over the tops of the others
            for (int i = 0; i < 4; i++) for (int h = 0, w = s * (7 - i); h < 17 - i * 3; h++) p.set(u - 1, WET + 4 + h, w, Vox.PIPE, i < 2 ? Form.PILLAR : Form.POST);
            // a rail holds the tall ones to the case
            for (int w = 8; w <= 9; w++) p.set(u - 1, WET + 8, s * w, Vox.TIMBER_LIE, Form.BEAM_Z);
            p.set(u - 1, WET + 8, s * 7, Vox.TIMBER);
            p.candles(u + 1, WET + 4, s * 5);
            p.candles(u + 1, WET + 4, s * 3);
        }
        // low in the middle: two rows of keys, a desk for the music, and a step to stand on, which is wet
        p.box(u - 1, WET, -2, u, WET + 1, 2, Mix.of(Vox.PLANK_DARK));
        p.box(u - 1, WET + 2, -2, u - 1, WET + 2, 2, Vox.PLANK_DARK, Form.WALL_E);
        for (int w = -2; w <= 2; w++) {
            boolean end = Math.abs(w) == 2;
            p.set(u, WET + 2, w, end ? Vox.PLANK_DARK : Vox.KEYS, Form.LAYER2);
            p.set(u + 1, WET, w, end ? Vox.TIMBER : Vox.PLANK_DARK, end ? Form.FULL : Form.WALL_W);
            p.set(u + 1, WET + 1, w, end ? Vox.PLANK_DARK : Vox.KEYS, Form.LAYER6);
            p.set(u + 3, WET, w, Mix.PALE_TRIM, Form.SLAB);
            p.set(u + 2, WET, w, Mix.PALE_TRIM, Form.SLAB);
        }
        p.candles(u + 1, WET + 2, -2);
        p.candles(u + 1, WET + 2, 2);
        p.mark("organ", u + 2.5, WET + .5, .5, W, 0);
        p.mark("organ pipe", u + .5, WET, 9.5, E, 0);
    }

    /** Two towers, one of them short of its top, with the way in between them. */
    private void eastEnd(Home p, int east, int high, Mix stone, Mix trim) {
        for (int w = -12; w <= 12; w++) {
            int roof = high + (int) Math.round((1 - Math.pow(Math.min(11, Math.abs(w)) / 11.0, 1.6)) * 11) + 2;
            for (int k = 0; k < 2; k++) for (int y = WET; y <= roof; y++) p.set(east - k, y, w, stone);
        }
        for (int w = -3; w <= 3; w++) for (int y = WET + 16; y < WET + 34; y++) if (dist(w, 0) < 3.5 && (y < WET + 28 || Math.hypot(w, y - WET - 28) < 4.2)) {
            p.set(east, y, w, w == 0 || y == WET + 24 ? trim : Mix.of(p.luck(y, w, 1) < .6 ? Vox.STAIN_BLUE : AIR), w == 0 ? Form.THICK : y == WET + 24 ? Form.BEAM_Z : Form.PANE_Z);
            p.set(east - 1, y, w, AIR);
        }
        for (int s = -1; s <= 1; s += 2) {
            int top = s < 0 ? WET + 56 : WET + 38;
            p.block(east - 1, s * 16 - 5, east + 9, s * 16 + 5, WET - 1, top, 2, stone, trim);
            for (int y = WET + 20; y < top - 6; y += 12) for (int d = 0; d < 4; d++) if (d != W) p.lancet(d == E ? east + 9 : d == N ? east + 3 : east + 5, y, d == E ? s * 16 - 1 : s * 16 + (d == N ? -5 : 5), 3, 8, d, 2, null, trim);
            if (s < 0) {
                p.spire(east + 4, top, -16, 6, 22, true, Mix.SLATE);
                p.finial(east + 4, top + 22, -16, 5, null);
            } else p.crumble(east - 3, WET + 24, 9, east + 11, top + 3, 23, .45, 63);
            p.box(east + 1, WET - 1, s * 16 - 3, east + 7, WET + 1, s * 16 + 3, Mix.FLAGS);
        }
        // The one that has lost its top is open to whoever falls into it. So there is a way out at the foot.
        p.box(east + 3, DRY - 1, 10, east + 4, DRY - 1, 12, Mix.FLAGS);
        p.clear(east + 3, DRY, 10, east + 4, DRY + 2, 13);
        // porch, dry, two steps up from the water
        p.box(east - 6, WET - 1, -9, east + 14, DRY - 1, 9, Mix.FLAGS);
        // Nobody has swept it for a long time: moss to either side of the way in, and here and there a flag has sunk.
        for (int u = east + 4; u < east + 13; u++) for (int w = -9; w <= 9; w++) {
            double worn = Math.abs(w) > 3 ? Noise.value(u / 4.0, w / 4.0, 64) : 0;
            if (worn > .74) p.set(u, DRY - 1, w, Mix.FLAGS, Form.SLAB);
            else if (worn > .62) p.set(u, DRY - 1, w, Vox.PALE_MOSS);
        }
        p.box(east - 7, WET, -9, east - 7, WET, 9, trim);
        p.box(east - 8, WET, -9, east - 8, WET, 9, trim, Form.SLAB);
        p.box(east - 7, WET + 1, -9, east - 7, WET + 1, 9, trim, Form.SLAB);
        p.arch(east - 1, DRY, -3, east + 1, 3, 11, false, trim, true);
        for (int k = 1; k < 4; k++) for (int y = DRY; y < DRY + 13 + k; y++) for (int s = -1; s <= 1; s += 2) p.set(east + k, y, s * (3 + k), k % 2 == 0 ? trim : stone);
        // and planks out to the road
        for (int u = east + 14; u <= 78; u++) for (int w = -1; w <= 1; w++) if (p.ground(u, w) < DRY - 1) {
            boolean ashore = p.ground(u, w) == DRY - 2 && p.ground(u + 2, w) >= DRY - 2;
            p.set(u, DRY - 1, w, Vox.PLANK_OLD, ashore ? Form.SLAB : Form.SLAB_TOP);
            if (ashore) continue;
            if (u % 4 == 0 && w != 0) for (int y = DRY; y > p.ground(u, w); y--) p.set(u, y, w * 2, Vox.TIMBER, Form.PILLAR);
        }
        p.spot("door orrin", east + 2, DRY, 0, E);
        p.torch(east + 1, DRY + 4, -3, W);
        p.torch(east + 1, DRY + 4, 3, W);
    }

    /** Tombs, pews afloat, rood beam, and every candle that anybody ever lit for the dead. */
    private void fittings(Home p, int west, int east) {
        for (int i = 0; i < 14; i++) {
            int u = west + 14 + i * 5, s = i % 2 == 0 ? 1 : -1, w = s * (14 + p.pick(3, i, 1, 1));
            p.box(u, WET - 1, w, u + 2, WET, w, Mix.PALE_TRIM);
            p.box(u, WET + 1, w, u + 2, WET + 1, w, Vox.PALE, Form.LAYER3);
            for (int k = 0; k < 3; k++) if (p.luck(i, k, 2) < .7) p.candles(u + k, WET + 2, w);
        }
        for (int i = 0; i < 420; i++) {
            int u = west + 3 + p.pick(east - west - 8, i, 3, 1), w = p.pick(35, i, 4, 1) - 17;
            for (int y = WET + 1; y < WET + 6; y++) if (p.empty(u, y, w) && p.v.vox(p.x(u, w), y - 1, p.z(u, w)).solid && p.get(u, y - 1, w).look == Vox.Look.SOLID && p.v.cell(p.x(u, w), y - 1, p.z(u, w)) >> 8 == 0) {
                p.candles(u, y, w);
                break;
            }
        }
        // and set afloat, down both sides, so that the middle is left clear for whoever comes
        for (int i = 0; i < 260; i++) {
            int u = west + 13 + p.pick(east - west - 26, i, 6, 1), w = (4 + p.pick(13, i, 7, 1)) * (i % 2 == 0 ? 1 : -1);
            if (p.get(u, WET, w) == Vox.WATER && p.empty(u, WET + 1, w)) p.candles(u, WET + 1, w);
        }
        for (int i = 0; i < 3; i++) {
            int u = west + 22 + i * 24;
            p.box(u, WET + 29, -10, u, WET + 29, 10, Vox.TIMBER_LIE, Form.BEAM_Z);
            p.chandelier(u, WET + 16, 0, 3);
        }
    }
}
