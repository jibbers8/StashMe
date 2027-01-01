package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** What is in the wood: three camps of goblins, a broken tower, a man who would rather be left alone, and what lies about in Old Sorrow's hollow. */
final class Rustwood extends Home {
    Rustwood(Country c) {
        super(c, 0, 0, 0);
    }

    void caravan() {
        Home p = at(800, 430, 0);
        int y = p.stand(0, 0);
        p.round(0, 0, 13, y - 1, 5);
        // four carts drawn into a ring, which did not help
        p.cart(-8, y, -3, N, Vox.SACK);
        p.cart(5, y, -9, E, null);
        p.cart(8, y, 4, S, Vox.CLOTH_BLUE);
        // Its shafts a step clear of the hides, or whoever drops in between them stays there.
        p.at(-3, 9, 0).cart(0, y, 0, W, null);
        for (int i = 0; i < 3; i++) p.hides(new int[]{-9, 3, 2}[i], y, new int[]{6, 9, -4}[i], i);
        p.bonfire(0, y, 1);
        for (int i = 0; i < 26; i++) {
            int a = p.pick(23, i, 1, 1) - 11, b = p.pick(23, i, 2, 1) - 11;
            if (dist(a, b) < 12 && dist(a, b) > 3 && p.empty(a, y, b)) {
                int k = p.pick(5, i, 3, 1);
                p.set(a, y, b, k == 0 ? Vox.CRATE : k == 1 ? Vox.BARREL : k == 2 ? Vox.SACK : k == 3 ? Vox.BONES : Vox.CLOTH_RED, k == 0 ? Form.FULL : k == 1 ? Form.THICK : k == 2 ? Form.LOW : Form.LAYER1);
            }
        }
        p.spot("chest 10", -5, y, -6, E);
        p.pole(-3, y, -7);
        p.pole(6, y, 7);
        p.lampPost(-6, y, 3, E);
        p.lampPost(6, y, -5, W);
    }

    void palisade() {
        Home p = at(880, 520, 0);
        int y = p.stand(0, 0);
        p.round(0, 0, 14, y - 1, 4);
        for (int i = 0; i < 88; i++) {
            double a = i * Math.PI / 44;
            int u = (int) Math.round(Math.cos(a) * 14), w = (int) Math.round(Math.sin(a) * 14);
            if (Math.abs(w) < 3 && u < 0 || Math.abs(u) < 3 && w > 0) continue;
            int tall = 3 + p.pick(3, u, 7, w);
            for (int h = 0; h < tall; h++) p.set(u, y + h, w, Vox.OAK_BARK, Form.THICK);
            p.set(u, y + tall, w, Vox.OAK_WOOD, Form.POST);
        }
        for (int s = -1; s <= 1; s += 2) {
            p.pole(-14, y, s * 4);
            p.pole(s * 4, y, 14);
        }
        for (int i = 0; i < 4; i++) p.hides(new int[]{-7, 6, 7, -5}[i], y, new int[]{-7, -8, 4, 7}[i], i);
        p.bonfire(0, y, 0);
        // a lookout on legs
        for (int k = 0; k < 4; k++) for (int h = 0; h < 6; h++) p.set(10 + k % 2 * 3 - 1, y + h, -2 + k / 2 * 3, Vox.OAK_BARK, Form.THICK);
        p.box(8, y + 5, -3, 13, y + 5, 2, Vox.PLANK_OLD, Form.SLAB_TOP);
        p.flight(3, y, -1, E, 5, 1, Mix.PLANK_OLD, false);
        p.box(8, y + 6, -3, 13, y + 6, -3, Vox.PLANK_OLD, Form.RAIL_X);
        p.box(13, y + 6, -3, 13, y + 6, 2, Vox.PLANK_OLD, Form.RAIL_Z);
        p.spot("chest 11", 12, y + 6, 1, W);
        p.stores(-10, y, -1, -8, 1, .5);
        // light at the gates, so that whoever is on watch can see who is coming
        for (int s = -1; s <= 1; s += 2) {
            p.lampPost(-13, y, s * 5, W);
            p.lampPost(s * 5, y, 13, S);
        }
        p.lantern(10, y + 4, 0);
    }

    void mill() {
        // a road goes by to the south, and the camp is there because of the road
        Home p = at(780, 676, 0);
        int y = p.stand(0, 0);
        p.round(0, 0, 12, y - 1, 3);
        // the stump of a windmill, and its sails where they fell
        p.tower(0, -5, 5.5, 1.6, y, y + 15, Mix.RUBBLE.damp(Vox.RUBBLE_MOSS, y, 8), Mix.RUBBLE);
        p.crumble(-8, y + 8, -13, 8, y + 18, -5, .5, 31);
        p.crumble(-8, y + 14, -4, 8, y + 18, 3, .6, 33);
        p.clear(-1, y, -2, 1, y + 2, 4);
        p.lampPost(4, y, 4, N);
        p.torch(2, y + 3, 3, N);
        p.settle(-10, y, -15, 10, y + 20, 5);
        p.disc(0, y + 5, -5, 3.8, Mix.PLANK_OLD);
        p.crumble(1, y + 5, -5, 4, y + 5, -1, .8, 77);
        p.winding(-3, -8, 3, -2, 1, y, y + 6, Mix.PLANK_OLD);
        p.set(0, y, -5, Vox.TOMB, Form.LAYER6);
        p.set(0, y + 1, -5, Vox.TIMBER, Form.POST);
        // two of them still up there, and one hanging by a nail
        p.box(0, y + 11, 0, 0, y + 11, 2, Mix.TIMBER);
        for (int s = 0; s < 3; s++) for (int k = 1; k < 9; k++) {
            int u = s == 0 ? -k : s == 1 ? k : 0, h = y + 11 + (s == 2 ? -k : 0);
            if (s == 1 && k > 5) break;
            p.set(u, h, 2, Vox.TIMBER_LIE, s == 2 ? Form.PILLAR : Form.BEAM_X);
            if (k > 1) for (int j = 1; j < 3; j++) if (p.luck(k, j, s) < .75) p.set(s == 2 ? j : u, s == 2 ? h : h + (s == 0 ? j : -j), 2, p.luck(j, k, s) < .5 ? Vox.LINEN : Vox.NET, Form.PANE_X);
        }
        for (int s = 0; s < 4; s++) for (int k = 1; k < 8; k++) {
            int u = 6 + (s == 0 ? k : s == 2 ? -k : 0), w = 6 + (s == 1 ? k : s == 3 ? -k : 0);
            if (p.solid(u, y, w) || dist(u, w) > 13 || w > 9) continue;
            p.set(u, y, w, Vox.TIMBER_LIE, s % 2 == 0 ? Form.BEAM_X : Form.BEAM_Z);
            if (k > 2 && s != 3) p.add(u + (s % 2), y, w + 1 - s % 2, Vox.PLANK_OLD, Form.LAYER1);
        }
        p.hides(-8, y, 7, 1);
        p.hides(-7, y, 0, 3);
        p.bonfire(-2, y, 4);
        p.stores(5, y, -4, 7, -1, .6);
        p.instead("camp rustwood 3");
        p.spot("camp rustwood 3", 1, y, 7, S);
        p.spot("chest 12", -1, y + 6, -7, S);
        p.pole(5, y, 3);
        p.lampPost(-6, y, 2, E);
    }

    void watchtower() {
        Home p = at(850, 380, 0);
        int y = p.stand(0, 0), top = y + 24;
        p.round(0, 0, 9, y - 1, 5);
        Mix stone = Mix.HEW.damp(Vox.HEW_MOSS, y, 16);
        p.tower(0, 0, 6.5, 2, y, top, stone, Mix.HEW_TRIM);
        for (int f = 1; f < 4; f++) p.disc(0, y + f * 6 - 1, 0, 4.4, Mix.PLANK_OLD);
        p.winding(-3, -3, 3, 3, 1, y, top, Mix.HEW_TRIM);
        for (int s = 0; s < 4; s++) for (int h = 3; h < 20; h += 6) p.slit(DU[s] * 6, y + h, DW[s] * 6, s, 2, 3, false);
        // the corner away from the sea has come down
        for (int w = -9; w <= 9; w++) for (int u = -9; u <= 9; u++) {
            double n = Noise.value(u / 3.0, w / 3.0, 5) * 6, cut = u - w > 2 ? y + 19 + n - (u - w - 2) * .9 : 999;
            for (int h = (int) cut; h < top + 4; h++) if (dist(u, w) > 4.4) p.set(u, h, w, AIR);
        }
        p.rubble(3, -13, 13, -2, y, .3, stone);
        p.clear(-1, y, 5, 1, y + 2, 9);
        p.torch(2, y + 2, 7, N);
        for (int i = 0; i < 12; i++) {
            int a = p.pick(9, i, 1, 1) - 4, b = p.pick(9, i, 2, 1) - 4;
            if (dist(a, b) < 4 && p.empty(a, y, b)) p.set(a, y, b, Vox.BONES, Form.LAYER1);
        }
        p.spot("camp rustwood 4", 0, top, 0, S);
        p.spot("chest 13", 2, y + 12, 1, W);
        p.beacon(0, top - 1, 0, 5);
        p.spot("sight watch", 0, top, 4, W);
    }

    void hermit() {
        Home p = at(855, 562, 1);
        int y = p.stand(0, 0);
        House h = new House(p, y, 9, 8, 1);
        h.foot = Mix.RUBBLE.damp(Vox.RUBBLE_MOSS, y, 4);
        h.fill = Mix.BOARD_OLD;
        h.top = Mix.THATCH;
        h.jetty = 0;
        h.pitch = 1.5;
        p.grade(-6, -9, 6, 6, y - 1, 5);
        h.build().lived(House.FAMILY);
        h.bed(3, y, -5, S, Vox.CLOTH_GREEN);
        for (int i = 0; i < 6; i++) h.set(-6, y + i / 3, -4 + i % 3, Vox.OAK_WOOD);
        h.box(2, y, 3, 5, y, 3, Vox.PLANK_OLD, Form.RAIL_X);
        for (int u = 2; u < 6; u++) for (int w = 4; w < 6; w++) {
            h.set(u, y - 1, w, Vox.SOIL);
            h.set(u, y, w, w == 4 ? Vox.CABBAGE : Vox.HERBS);
        }
        h.spot("person bracken", -2, y, 3, S);
        h.lampPost(-4, y, 4, E);
        h.spot("chest 14", 1, y, -6, S);
    }

    void sorrow() {
        Home p = at(905, 640, 0);
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4 + 1, r = 20 + p.luck(i, 1, 1) * 11;
            int u = (int) (Math.cos(a) * r), w = (int) (Math.sin(a) * r), y = p.stand(u, w);
            if (i % 3 == 0) p.ribs(u, y, w, i);
            else p.heap(u, y, w, 2.2 + p.luck(i, 2, 1) * 2, Vox.BLOSSOM);
        }
        // petals have blown about, thickest where he lies; and he is not a tidy eater
        for (int i = 0; i < 900; i++) {
            double a = p.luck(i, 5, 1) * Math.PI * 2, r = 4 + p.luck(i, 6, 1) * 32;
            int u = (int) (Math.cos(a) * r), w = (int) (Math.sin(a) * r), y = p.stand(u, w);
            if (!p.empty(u, y, w) || !p.solid(u, y - 1, w)) continue;
            if (Noise.value(u / 5.0, w / 5.0, 88) > .52) p.set(u, y, w, Vox.BLOSSOM, Form.LAYER1);
            else if (i % 18 == 0) p.set(u, y, w, i % 36 == 0 ? Vox.SKULL : Vox.BONES, i % 36 == 0 ? Form.POT : Form.LAYER1);
        }
    }
}
