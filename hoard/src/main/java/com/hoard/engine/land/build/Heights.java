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
            h.lived();
            h.spot("chest " + (30 + i), 2, y, -4, S);
        }
        p.bonfire(0, y, 0);
        p.stores(-4, y, 5, -1, 7, .8);
        p.cart(3, y, 3, E, Vox.COAL);
        p.instead("camp cold 1");
        p.spot("camp cold 1", 0, y, -3, S);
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
        for (int w = 0; w <= 8; w++) for (int u = -4; u <= 4; u++) {
            double d = dist(u, w - 4);
            if (d > 4.3) continue;
            for (int y = F + 20; y < 255; y++) p.set(u, y, w, d > 3.3 && y > F + 27 ? stone : Mix.of(AIR));
            if (d < 3.6 && Math.abs(u) > 1) p.set(u, F, w, Vox.SNOW, d < 2.2 && p.luck(u, F, w) < .6 ? Form.LAYER2 : Form.LAYER1);
        }
        furnace(p, far, stone, trim);
        channels(p, far, near);
        tools(p);
        doors(p, near, stone, trim);
        // the giants wrote on every pier, and what they wrote has not gone out
        for (int w = far + 6; w <= near; w += 12) for (int s = -1; s <= 1; s += 2) {
            for (int h = 5; h < 14; h += 2) p.set(s * (L - 4), F + h, w, Vox.RUNE);
            p.set(s * (L - 6), F, w + 5, Vox.IRON, Form.CAULDRON);
        }
        // somebody came to look, not long ago, and left lamps to find the way out by
        for (int w = near - 3; w > far + 14; w -= 9) p.lamp(w % 2 == 0 ? 5 : -5, F, w);
        mark("lair kiln", 565.5, F, 126.5, S, 34);
        mark("sight forge", 565.5, F, 150, N, 0);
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
