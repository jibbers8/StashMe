package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/** The far west: a light that is still kept, and the beach one leaves from. */
final class Shore extends Home {
    Shore(Country c) {
        super(c, 0, 0, 0);
    }

    void lighthouse() {
        Home p = at(105, 520, 0);
        int y = p.stand(0, 0), top = y + 33;
        p.round(0, 0, 8, y - 1, 5);
        Mix stone = Mix.LIME.damp(Vox.RUBBLE_MOSS, y - 2, 6), band = Mix.of(Vox.CLOTH_RED), trim = Mix.HEW_TRIM;
        // his cottage leans on the tower, so it comes first and the tower has its way
        House cottage = new House(p.at(9, 10, 0), y, 9, 7, 1);
        cottage.foot = Mix.LIME;
        cottage.fill = Mix.LIME;
        cottage.jetty = 0;
        cottage.top = Mix.SLATE;
        p.grade(3, 2, 15, 13, y - 1, 3);
        cottage.build().lived();
        cottage.bed(2, y, -4, E, Vox.CLOTH_BLUE);
        for (int h = y - 4; h < top; h++) {
            double r = 6.6 - (h - y) * 1.2 / 33;
            for (int b = -8; b <= 8; b++) for (int a = -8; a <= 8; a++) {
                double d = dist(a, b);
                if (d <= r) p.set(a, h, b, h < y || d > r - 1.7 ? ((h - y) / 6 % 2 == 1 ? Mix.ROSE : stone) : Mix.of(AIR));
            }
        }
        // square inside, or the stair has no headroom where the wall leans in
        p.clear(-3, y, -3, 3, top - 1, 3);
        p.disc(0, y - 1, 0, 4.6, Mix.FLAGS);
        p.winding(-3, -3, 3, 3, 1, y, top, trim);
        p.crown(0, 0, 5.4, top, stone, trim);
        for (int h = 0; h < 6; h++) for (int b = -7; b <= 7; b++) for (int a = -7; a <= 7; a++) if (p.get(a, top + h, b).solid && h > 0) p.set(a, top + h, b, AIR);
        for (int b = -7; b <= 7; b++) for (int a = -7; a <= 7; a++) {
            double d = dist(a, b);
            if (d > 5.5 && d <= 6.5) p.set(a, top, b, Vox.IRON, side(a, b) % 2 == 0 ? Form.RAIL_X : Form.RAIL_Z);
        }
        p.claim(-8, -8, 8, 8);
        // the way the stair comes out is left open in the floor; the lamp stands over the middle of it
        p.box(-1, top - 1, -1, 1, top - 1, 1, trim);
        p.winding(-3, -3, 3, 3, 1, y, top, trim);
        for (int h = 0; h < 5; h++) for (int k = 0; k < 4; k++) p.set(k % 2 * 4 - 2, top + h, k / 2 * 4 - 2, Vox.IRON, Form.POST);
        p.set(0, top, 0, trim, Form.FULL);
        for (int h = 1; h < 4; h++) for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) if (a == 0 || b == 0) p.set(a, top + h, b, h == 1 ? Vox.BRASS : Vox.LANTERN, h == 1 ? Form.SLAB : Form.FULL);
        p.spire(0, top + 5, 0, 3.6, 6, false, Mix.SLATE);
        p.finial(0, top + 11, 0, 3, null);
        for (int h = y + 5; h < top - 5; h += 7) for (int s = 0; s < 4; s++) {
            int r = p.solid(DU[s] * 6, h + s, DW[s] * 6) ? 6 : 5;
            p.clear(DU[s] * 4, h + s, DW[s] * 4, DU[s] * r, h + s + 1, DW[s] * r);
            p.box(DU[s] * 5, h + s, DW[s] * 5, DU[s] * 5, h + s + 1, DW[s] * 5, Vox.PANE_LIT, s % 2 == 0 ? Form.PANE_X : Form.PANE_Z);
        }
        p.clear(4, y, 0, 7, y + 1, 0);
        p.spot("door light", 7, y, 0, E);
        p.spot("person tam", 9, y, 0, W);
        p.spot("chest 40", 0, top, 3, N);
        p.mark("sight light", -3.5, top, .5, W, 0);
    }

    void beach() {
        int x = 66, z = 560, y = stand(x, z);
        boat(52, 61, 562, W, Vox.BOARD);
        mark("lair vesper", 56.5, stand(56, 560), 560.5, W, 20);
        mark("door west", 52.5, stand(52, 560), 560.5, W, 0);
        for (int i = 0; i < 5; i++) heap(x + 6 + i * 2, stand(x + 6 + i * 2, z - 6 + i), z - 6 + i, 1.5, Vox.SAND);
        ribs(x - 2, y, z + 12, 1);
        lampPost(x + 3, stand(x + 3, z + 3), z + 3, W);
        sandcastle(at(68, 578, 0));
    }

    /** Highwick, by somebody small, who got the crooked tower right. */
    private void sandcastle(Home p) {
        int y = p.stand(0, 0);
        p.round(0, 0, 5, y - 1, 2);
        for (int w = -4; w <= 4; w++) for (int u = -5; u <= 5; u++) {
            double d = Math.hypot(u / 1.2, w);
            // a moat, dug as far as the wet sand
            if (d > 3.3 && d < 4.3 && !(u == 0 && w > 0)) p.set(u, y - 1, w, Vox.MUD);
            else if (d <= 3.3) p.set(u, y, w, Vox.SAND, Form.LAYER1);
        }
        for (int u = -2; u <= 2; u++) for (int w = -2; w <= 2; w++) if (Math.abs(u) == 2 || Math.abs(w) == 2) {
            boolean corner = Math.abs(u) == 2 && Math.abs(w) == 2;
            p.set(u, y, w, Vox.SAND, corner ? Form.FULL : u == 0 && w == 2 ? Form.LAYER2 : Form.SLAB);
            if (corner) p.set(u, y + 1, w, Vox.SAND, u < 0 ? Form.CUP : Form.JUG);
        }
        p.set(0, y, -1, Vox.SAND);
        p.set(0, y + 1, -1, Vox.SAND, Form.THICK);
        p.set(0, y + 2, -1, Vox.SAND, Form.CUP);
        p.set(1, y, -1, Vox.SAND, Form.LAYER6);
        p.set(-1, y, 0, Vox.SAND, Form.THICK);
        p.set(-1, y + 1, 0, Vox.SAND, Form.JUG);
        p.set(1, y, 0, Vox.SAND, Form.POT);
        // the spade and the pail
        p.set(4, y, 3, Vox.TIMBER, Form.POST);
        p.set(4, y + 1, 3, Vox.TIMBER, Form.ROD);
        p.set(5, y, 1, Vox.BARREL, Form.POT);
    }
}
