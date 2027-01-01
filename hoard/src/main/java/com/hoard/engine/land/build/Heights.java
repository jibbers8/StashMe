package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** The cold north: a camp that ran out of luck, and the forge the giants left. */
final class Heights extends Home {
    Heights(Country c) {
        super(c, 0, 0, 0);
    }

    void miners() {
        Home p = at(440, 250, 0);
        int y = p.stand(0, 0);
        p.round(0, 0, 14, y - 1, 5);
        int[][] at = {{-9, -7, 3, 9, 7}, {8, -9, 0, 9, 7}, {9, 8, 1, 8, 7}};
        for (int i = 0; i < at.length; i++) {
            House h = new House(p.at(at[i][0], at[i][1], at[i][2]), y, at[i][3], at[i][4], 1);
            h.foot = Mix.of(Vox.PLANK_OLD, Vox.BOARD_OLD);
            h.fill = Mix.BOARD_OLD;
            h.top = Mix.SHAKE;
            h.jetty = 0;
            h.lit = i == 1;
            h.pitch = 1;
            h.stack = i == 0 ? E : W;
            h.build();
            // the foreman's, where there was order; where they slept; and where they lost their wages to each other
            h.lived(i == 0 ? House.FAMILY : i == 1 ? House.CHILDREN : House.CARDS);
            h.spot("chest " + (30 + i), i == 2 ? 1 : 2, y, i == 1 ? -5 : -4, S);
        }
        p.bonfire(0, y, 0);
        p.stores(-4, y, 5, -1, 7, .8);
        p.cart(3, y, 3, E, Vox.COAL);
        p.instead("camp cold 1");
        p.spot("camp cold 1", 0, y, -3, S);
    }

    // ---- the Giants' Stair

    /** Steps three high and three deep, straight up where the road goes round, and beside them the notches people cut later. */
    void stair() {
        int foot = 308, y0 = stand(549, foot + 1), last = 0, x0 = 545, x1 = 553;
        for (int z = foot; z > 246; z--) {
            int up = foot - z, small = y0 + up, big = y0 + up / 3 * 3 + 2;
            if (z < 285 && ground(549, z) < small) break;
            last = z;
            for (int x = x0 - 2; x <= x1 + 4; x++) {
                boolean wall = x < x0 || x > x1 + 2;
                int g = ground(x, z), top = wall ? Math.max(g, big + 1) : x > x1 ? small : big;
                for (int y = Math.min(g, top) - 3; y <= Math.max(g, top) + 24; y++) {
                    if (y > top) set(x, y, z, AIR);
                    else if (wall) set(x, y, z, y > g - 2 || y > big - 3 ? Mix.FORGE : Mix.of(Vox.GRANITE));
                    else if (x > x1) set(x, y, z, y == top ? Vox.FORGE_TRIM : Vox.FORGE, y == top ? Form.STAIR_N : Form.FULL);
                    else {
                        boolean lip = y == top && up % 3 == 0;
                        // the middle of every step is worn, and the odd corner has gone
                        if (y == top && Math.abs(x - 549) < 2 && lip) set(x, y, z, Vox.FORGE_TRIM, Form.SLAB);
                        else if (lip && luck(x, y, z) < .12) set(x, y, z, Vox.FORGE_CRACK, Form.SLAB);
                        else set(x, y, z, lip ? Mix.FORGE_TRIM : Mix.FORGE);
                    }
                }
                if (!wall && x <= x1 && v.cell(x, big, z) >> 8 == 0 && luck(x, big, z) < .4) set(x, big + 1, z, Vox.SNOW, Form.layer(1 + pick(2, x, big, z)));
            }
            claim(x0 - 3, z, x1 + 5, z);
            // a pair of squat piers every fifth step
            if (up % 15 == 7) for (int s = 0; s < 2; s++) {
                int x = s == 0 ? x0 - 3 : x1 + 3;
                for (int k = 0; k < 3; k++) for (int w = 0; w < 3; w++) {
                    for (int y = Math.min(ground(x + k, z - w), big) - 3; y < big + 6; y++) set(x + k, y, z - w, Mix.FORGE);
                    set(x + k, big + 6, z - w, Mix.FORGE_TRIM);
                    if (k == 1 && w == 1) set(x + k, big + 3, z - w + 1, Vox.RUNE);
                }
                set(x + 1, big + 7, z - 1, Vox.SNOW, Form.SLAB);
            }
        }
        int y = y0 + foot - last;
        grade(x0 - 2, last - 6, x1 + 4, last - 1, y, 4);
        for (int x = x0; x <= x1 + 2; x++) for (int z = last - 4; z < last; z++) set(x, y, z, Mix.FORGE);
        settle(x0 - 8, y0 - 6, last - 12, x1 + 12, y0 + 90, foot + 6);
        claim(x0 - 6, foot, x1 + 8, foot + 14);
        spot("giants stair", x1 + 1, stand(x1 + 1, foot + 2), foot + 2, N);
        giant();
    }

    /** He sat down for a moment, on the last flat place before the climb. That was before the evening, and he has not got up. */
    private void giant() {
        Home p = at(530, 284, 0);
        int y = p.stand(0, 18) - 1;
        // the mountain has been round behind him a little since
        p.grade(-9, -1, 9, 13, y, 2);
        p.clear(-12, y + 1, -1, 12, y + 34, 13);
        Mix skin = Mix.of(Vox.STONE, Vox.STONE, Vox.GRANITE), hide = Mix.of(Vox.LEATHER);
        // u is his left and right, w is before him
        p.lump(0, y + 5, -2, 6, 6, 4.5, hide);
        p.lump(0, y + 11, -2.5, 7.5, 6, 4.2, hide);
        p.lump(0, y + 14.5, -2, 6.5, 3, 3.6, Mix.of(Vox.SNOW));
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k <= 9; k++) p.lump(s * (3 + k * .15), y + 4.5, k, 2.4, 2.6, 1.6, k < 6 ? hide : skin);
            for (int h = 0; h <= 5; h++) p.lump(s * 4.4, y + h, 9.5, 2.2, 1.4, 2.2, h < 3 ? Mix.of(Vox.LEATHER) : skin);
            p.lump(s * 4.6, y + 1, 11.5, 2.4, 1.8, 3.4, Mix.of(Vox.LEATHER));
            for (int k = 0; k <= 6; k++) p.lump(s * (7 + Math.min(2, k * .7)), y + 13 - k * .9, -2 + k * .35, 2, 1.8, 2, skin);
            for (int k = 0; k <= 7; k++) p.lump(s * (9 - k * .7), y + 7.6, k * .9, 1.7, 1.6, 1.7, skin);
            p.lump(s * 4, y + 7.6, 7, 2, 1.6, 2, skin);
        }
        // his head has sunk forward
        p.lump(0, y + 18.5, 1, 3.6, 4, 3.6, skin);
        p.lump(0, y + 21, 0, 3.9, 2.4, 3.9, Mix.of(Vox.SNOW));
        for (int k = 0; k <= 8; k++) p.lump(0, y + 16.5 - k, 3.6 - k * .12, 3.4 - k * .33, 1.2, 1.7, Mix.of(Vox.SNOW));
        p.box(-3, y + 20, 4, 3, y + 20, 4, skin);
        p.box(-1, y + 17, 4, 1, y + 19, 5, skin);
        for (int s = -1; s <= 1; s += 2) p.box(s * 2, y + 19, 4, s * 2, y + 19, 4, Mix.of(Vox.COAL));
        // the axe across his knees
        for (int u = -13; u <= 11; u++) p.set(u, y + 9, 7, Vox.DEAD_WOOD);
        for (int u = 8; u <= 11; u++) for (int w = 3; w <= 11; w++) if (Math.abs(w - 7) <= (u - 6)) p.set(u, y + 9, w, Vox.IRON, u == 11 ? Form.SLAB : Form.FULL);
        // scree has filled in either side of him, so that whoever comes over the edge behind can climb down again
        for (int w = -2; w <= 8; w++) for (int u = -12; u <= 12; u++) for (int h = 1; h <= 9 - w; h++) if (p.empty(u, y + h, w)) p.set(u, y + h, w, h == 9 - w ? Mix.of(Vox.SNOWROCK) : Mix.of(Vox.GRANITE));
        p.settle(-16, y - 2, -10, 15, y + 70, 18);
        // and the snow has settled on him
        for (int w = -8; w <= 16; w++) for (int u = -14; u <= 13; u++) for (int h = 26; h > 1; h--) if (p.solid(u, y + h, w)) {
            if (p.empty(u, y + h + 1, w) && p.v.cell(p.x(u, w), y + h, p.z(u, w)) >> 8 == 0 && p.luck(u, h, w) < .75) p.set(u, y + h + 1, w, Vox.SNOW, Form.layer(1 + p.pick(4, u, h, w)));
            break;
        }
        p.claim(-14, -8, 13, 16);
        // people leave him lights. It seems rude not to
        for (int k = -3; k <= 3; k += 2) p.candles(k, y + 1, 14);
        p.mark("sight giant", 6.5, p.stand(6, 24), 24.5, N, 0);
    }

    // ---- Kilnhall

    static final int F = 169;

    void kilnhall() {
        Home p = at(565, 125, 0);
        Mix stone = Mix.FORGE, trim = Mix.FORGE_TRIM;
        int L = 31, near = 27, far = -27, top = F + 34;
        p.claim(-L - 10, far - 9, L + 10, near + 10);
        // lining, then the room
        p.box(-L - 2, F - 3, far - 2, L + 2, top + 2, near + 2, stone);
        p.clear(-L, F, far, L, top, near);
        p.box(-L, F - 1, far, L, F - 1, near, Mix.of(Vox.FORGE, Vox.FORGE_B, Vox.FORGE_TRIM));
        // great piers down both sides, arches over, and a roof like the inside of a boat
        for (int w = far + 6; w <= near; w += 12) {
            for (int s = -1; s <= 1; s += 2) {
                p.box(s * (L - 4), F, w - 2, s * L, F + 18, w + 2, stone);
                p.box(s * (L - 5), F, w - 3, s * (L - 5), F + 2, w + 3, trim);
                p.box(s * (L - 4), F + 19, w - 2, s * L, F + 19, w + 2, trim);
            }
            for (int u = -L; u <= L; u++) {
                int h = F + 19 + (int) Math.round(Math.sqrt(Math.max(0, 1 - u * u / (double) (L * L))) * 14);
                p.box(u, h, w - 1, u, top + 1, w + 1, trim);
            }
        }
        for (int w = far; w <= near; w++) for (int u = -L; u <= L; u++) {
            int h = F + 21 + (int) Math.round(Math.sqrt(Math.max(0, 1 - u * u / (double) (L * L))) * 13);
            for (int y = h; y <= top + 1; y++) if (p.empty(u, y, w)) p.set(u, y, w, stone);
        }
        // the smoke hole. What comes down it now is evening, and a little snow
        for (int w = -2; w <= 10; w++) for (int u = -6; u <= 6; u++) {
            double d = dist(u, w - 4);
            if (d > 6.3) continue;
            for (int y = F + 20; y < 255; y++) p.set(u, y, w, d > 5.3 && y > F + 27 ? stone : Mix.of(AIR));
            if (d < 4.6 && Math.abs(u) > 1) p.set(u, F, w, Vox.SNOW, d < 2.2 && p.luck(u, F, w) < .6 ? Form.LAYER2 : Form.LAYER1);
        }
        for (int w = -15; w <= 21; w += 12) flue(p, -L - 1, w, stone, trim);
        // between two of their mouths the cliff has a pocket nobody would get out of
        for (int w = -8; w <= 1; w++) for (int u = -55; u <= -46; u++) for (int y = p.ground(u, w) + 1; y > 192 && y < 202; y++) p.set(u, y, w, y == 201 ? Vox.SNOWROCK : Vox.GRANITE);
        furnace(p, far, stone, trim);
        channels(p, far, near);
        tools(p);
        doors(p, near, stone, trim);
        // the giants wrote on every pier, and what they wrote has not gone out
        for (int w = far + 6; w <= near; w += 12) for (int s = -1; s <= 1; s += 2) {
            for (int h = 5; h < 14; h += 2) p.set(s * (L - 4), F + h, w, Vox.RUNE);
            // and people have been leaving lights under it, on whatever would hold one
            p.box(s * (L - 6), F, w - 2, s * (L - 6), F, w + 2, Mix.FORGE_TRIM, Form.SLAB);
            for (int k = -3; k <= 3; k++) {
                p.candles(s * (L - 5), F + 3, w + k);
                if (p.luck(s, k, w) < .7) p.candles(s * (L - 7), F, w + k);
            }
            p.lamp(s * (L - 5), F + 3, w);
        }
        // somebody came to look, not long ago, and left lamps to find the way out by
        for (int w = near - 3; w > far + 6; w -= 7) p.lamp(w % 2 == 0 ? 5 : -5, F, w);
        mark("lair kiln", 565.5, F, 126.5, S, 34);
        mark("sight forge", 565.5, F, 150, N, 0);
    }

    /**
     * The forge's lungs: four ways up through the mountain to the west, for the wind to come down. They happen to lie along the evening, and that is all
     * the light there is in here until he makes some: no lamp burns in the north while he has the fire.
     */
    private void flue(Home p, int u0, int w0, Mix stone, Mix trim) {
        float[] sun = com.hoard.engine.land.Light.EVENING;
        for (int d = 0; d < 60; d++) {
            int u = u0 - d, w = w0 - Math.round(d * sun[2] / sun[0]), y = F + 4 + Math.round(d * sun[1] / -sun[0]);
            int g = p.ground(u, w);
            if (g < y) break;
            for (int b = -4; b <= 4; b++) for (int h = -1; h <= 15; h++) {
                boolean way = Math.abs(b) <= 3 && h >= 0 && h <= 14 - Math.max(0, Math.abs(b) - 1);
                if (way) p.set(u, y + h, w + b, AIR);
                else if (p.solid(u, y + h, w + b)) p.set(u, y + h, w + b, d < 2 ? trim : stone);
            }
            // what has blown in since
            for (int b = -3; b <= 3; b++) if (p.luck(u, 5, w + b) < d / 40.0 + .1) p.set(u, y, w + b, Vox.SNOW, Form.layer(1 + p.pick(3, u, b, 6)));
            if (g < y + 18) p.claim(u, w - 3, u, w + 3);
        }
        // the bars that kept the crows out. One is down
        for (int b = -2; b <= 2; b += 2) for (int h = 0; h < 15; h++) if (b != 2 || w0 > 0 || h > 11) if (p.empty(u0, F + 4 + h, w0 + b)) p.set(u0, F + 4 + h, w0 + b, Vox.IRON, Form.POST);
    }

    private void furnace(Home p, int far, Mix stone, Mix trim) {
        p.box(-11, F, far, 11, F + 24, far + 5, stone);
        for (int k = 0; k < 6; k++) {
            int half = 7 - (k > 3 ? 1 : 0);
            for (int u = -half; u <= half; u++) {
                int h = F + 6 + (int) Math.round(Math.sqrt(1 - u * u / (half + .5) / (half + .5)) * 7);
                p.clear(u, F + 1, far + k, u, h, far + k);
            }
        }
        p.box(-7, F, far, 7, F, far + 4, Mix.of(Vox.COAL));
        for (int u = -6; u <= 6; u++) for (int k = 0; k < 4; k++) p.set(u, F + 1, far + k, Vox.COAL, Form.layer(1 + p.pick(8, u, k, 3)));
        for (int u = -9; u <= 9; u += 18) p.box(u, F, far + 6, u, F + 16, far + 6, trim);
        p.box(-9, F + 16, far + 6, 9, F + 17, far + 6, trim);
        // bellows as long as a house, one each side
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 9; k++) {
            int h = 1 + k / 2;
            for (int w = far + 1; w <= far + 5; w++) {
                p.set(s * (12 + k), F, w, Vox.PLANK_DARK);
                for (int y = 1; y <= h; y++) p.set(s * (12 + k), F + y, w, Vox.LEATHER);
                p.set(s * (12 + k), F + h + 1, w, Vox.PLANK_DARK, k % 2 == 0 ? Form.SLAB : Form.FULL);
            }
        }
        mark("furnace", 565.5, F + 2, 100, S, 7);
    }

    /** Where the iron ran: from the furnace down the middle, and out both ways round the floor. Lower than the floor, but not enough to trip on. */
    private void channels(Home p, int far, int near) {
        int n = 0;
        for (int w = far + 5; w <= near - 6; w++) for (int k = -1; k <= 1; k++) p.set(k, F - 1, w, Vox.IRON_COLD, Form.LAYER5);
        for (int s = -1; s <= 1; s += 2) {
            for (int u = 2; u <= 20; u++) for (int k = 0; k < 2; k++) {
                p.set(s * u, F - 1, -12 + k, Vox.IRON_COLD, Form.LAYER5);
                p.set(s * u, F - 1, 14 + k, Vox.IRON_COLD, Form.LAYER5);
            }
            for (int w = -12; w <= 15; w++) for (int k = 0; k < 2; k++) p.set(s * (20 + k), F - 1, w, Vox.IRON_COLD, Form.LAYER5);
        }
        for (int w = far + 6; w <= near - 6; w += 6) mark("channel " + ++n, 565.5, F - .4, 125.5 + w, S, 1.5);
        for (int s = -1; s <= 1; s += 2) for (int w = -9; w <= 14; w += 6) mark("channel " + ++n, 565.5 + s * 20.5, F - .4, 125.5 + w, S, 1);
        for (int s = -1; s <= 1; s += 2) for (int u = 6; u <= 16; u += 5) for (int w = -12; w <= 14; w += 26) mark("channel " + ++n, 565.5 + s * u, F - .4, 125.5 + w + .5, S, 1);
    }

    private void tools(Home p) {
        // anvils one could hold a dance on
        for (int s = -1; s <= 1; s += 2) {
            int u = s * 11, w = s < 0 ? 0 : 5;
            p.box(u - 2, F, w - 1, u + 2, F, w + 1, Mix.of(Vox.IRON));
            p.box(u - 1, F + 1, w - 1, u + 1, F + 1, w + 1, Mix.of(Vox.IRON));
            p.box(u - 3, F + 2, w - 1, u + 3, F + 3, w + 1, Mix.of(Vox.IRON));
            p.box(u + s * 4, F + 2, w, u + s * 5, F + 2, w, Mix.of(Vox.IRON));
            p.box(u + s * 4, F + 3, w - 1, u + s * 5, F + 3, w + 1, Vox.IRON, Form.SLAB);
        }
        // a hammer let fall
        p.box(13, F, -8, 17, F + 2, -5, Mix.of(Vox.IRON));
        for (int k = 0; k < 9; k++) p.set(12 - k, F, -7, Vox.TIMBER_LIE);
        for (int s = -1; s <= 1; s += 2) {
            p.box(s * 27, F, 3, s * 29, F + 1, 7, Mix.of(Vox.SLAG));
            p.box(s * 28, F + 2, 4, s * 29, F + 2, 6, Mix.of(Vox.COAL));
            p.rubble(-28, 18, 28, 25, F, .04, Mix.of(Vox.SLAG));
        }
        // crucibles on chains
        for (int s = -1; s <= 1; s += 2) {
            for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) if (dist(a, b) < 2.6) for (int h = 0; h < 4; h++) if (h == 0 || dist(a, b) > 1.5) p.set(s * 10 + a, F + 13 + h, -14 + b, Vox.IRON);
            for (int h = F + 17; h < F + 34 && p.empty(s * 10 + 2, h, -14); h++) for (int e = -2; e <= 2; e += 4) p.set(s * 10 + e, h, -14, Vox.CHAIN, Form.PANE_X);
        }
    }

    private void doors(Home p, int near, Mix stone, Mix trim) {
        p.box(-14, F - 1, near + 1, 14, F + 26, near + 5, stone);
        for (int s = -1; s <= 1; s += 2) {
            p.box(s * 11, F, near + 6, s * 14, F + 22, near + 7, stone);
            p.box(s * 10, F, near + 6, s * 10, F + 24, near + 6, trim);
        }
        p.box(-14, F + 23, near + 6, 14, F + 26, near + 7, trim);
        p.box(-10, F + 12, near + 6, 10, F + 22, near + 7, stone);
        p.arch(-8, F, near + 1, 8, near + 7, 20, true, trim, true);
        p.clear(-8, F, near + 1, 8, F + 11, near + 7);
        p.box(-9, F - 1, near + 1, 9, F - 1, near + 12, Mix.of(Vox.FORGE, Vox.FORGE_TRIM));
        // one leaf stands open, the other has been open for some time
        for (int k = 0; k < 9; k++) for (int h = 0; h < 18; h++) p.set(-9, F + h, near + 7 + k, h % 6 == 0 || k == 8 ? Vox.IRON : Vox.PLANK_DARK);
        for (int k = 0; k < 9; k++) for (int h = 0; h < 14; h++) p.set(10 + h, F, near + 9 + k, h % 6 == 0 ? Vox.IRON : Vox.PLANK_DARK, Form.SLAB);
        for (int s = -1; s <= 1; s += 2) p.torch(s * 10, F + 4, near + 8, N);
        p.spot("door forge", 0, F, near + 8, S);
    }
}
