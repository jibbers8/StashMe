package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** The cold north: a camp that ran out of luck, and the way the giants went up. The forge they left is in {@link Kilnhall}. */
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
}
