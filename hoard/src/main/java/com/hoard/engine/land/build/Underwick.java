package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/** The town under the castle: crooked, warm, a little behind with its rent. Numbers here are blocks from the middle of the country's map. */
final class Underwick extends Home {
    static final int G = 80;

    Underwick(Country c) {
        super(c, 0, 0, 0);
    }

    /** How far a house is turned to face north, east, south, west. */
    private static final int[] TURN = {2, 3, 0, 1};

    private House house(int x, int z, int faces, int wide, int deep, int storeys) {
        return new House(new Home(c, x, z, TURN[faces]), G, wide, deep, storeys);
    }

    void build() {
        // The allotments lie on a slope. Before anything stands near them, so that no floor is touched.
        grade(616, 516, 627, 529, G - 1, 3);
        streets();
        inn();
        smithy();
        chandler();
        homes();
        square();
        quay();
        plots();
    }

    private void street(int x0, int z0, int x1, int z1, double half) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)) * 2;
        for (int i = 0; i <= n; i++) {
            double x = x0 + (x1 - x0) * i / (double) n, z = z0 + (z1 - z0) * i / (double) n;
            for (int b = (int) (z - half - 1); b <= z + half + 1; b++) for (int a = (int) (x - half - 1); a <= x + half + 1; a++) {
                double d = Math.hypot(a - x, b - z) + luck(a, 1, b) * .9 - .4;
                if (d > half) continue;
                int g = ground(a, b);
                if (g < G - 4 || g > G + 1) continue;
                set(a, g, b, d > half - .9 && luck(a, 2, b) < .5 ? Mix.of(Vox.PATH) : Mix.COBBLE);
                claim(a, b, a, b);
            }
        }
    }

    private void streets() {
        for (int z = 534; z <= 555; z++) for (int x = 579; x <= 601; x++) {
            set(x, G - 1, z, luck(x, 5, z) < .06 ? Mix.of(Vox.PATH) : Mix.COBBLE);
            clear(x, G, z, x, G + 3, z);
        }
        claim(579, 534, 601, 555);
        street(599, 536, 600, 510, 2.4);
        street(600, 544, 630, 544, 2.6);
        street(585, 555, 584, 582, 2.2);
        street(598, 555, 601, 577, 1.8);
        street(580, 545, 547, 545, 2.3);
        street(548, 546, 549, 572, 2.2);
    }

    // ---- the inn: the Second Candle

    private void inn() {
        House h = house(589, 533, S, 17, 12, 3);
        h.foot = Mix.of(Vox.HEW, Vox.HEW_B, Vox.RUBBLE);
        h.fill = Mix.OCHRE;
        h.pitch = 1;
        h.dormer = true;
        h.sag = 1;
        h.door = 0;
        h.stack = W;
        h.build();
        h.sign(3, G + 2, 1, S, Vox.SIGN_INN);
        h.sign(-3, G + 2, 1, S, Vox.SIGN_INN);
        // a bar at the back, barrels behind it
        int b = h.B;
        for (int u = 2; u <= 6; u++) h.set(u, G, b + 4, Vox.PLANK_DARK, Form.FULL);
        h.set(6, G, b + 3, AIR, Form.FULL);
        h.set(6, G, b + 4, AIR, Form.FULL);
        for (int u = 2; u <= 4; u += 2) h.candles(u, G + 1, b + 4);
        h.set(3, G + 1, b + 4, Vox.BRASS, Form.POT);
        for (int u = 1; u <= 6; u++) {
            if (h.empty(u, G, b + 1)) h.barrel(u, G, b + 1);
            // The stair begins at the fifth.
            if (u < 5) h.add(u, G + 1, b + 1, Vox.JARS, Form.WALL_N);
        }
        for (int k = 0; k < 2; k++) {
            int w = -2 - k * 3;
            h.table(3, G, w, 5, w);
            h.candles(4, G + 1, w);
            h.bench(3, G, w - 1, 5, w - 1);
        }
        h.table(-4, G, -3, -3, -3);
        h.candles(-3, G + 1, -3);
        h.chair(-5, G, -3, W);
        h.lantern(0, G + 2, -6);
        h.lantern(-4, G + 2, -6);
        h.rug(-6, G, -7, -4, -5, Vox.RUG);
        for (int k = 1; k < 3; k++) {
            int f = h.floor(k);
            for (int u = -7; u <= 6; u += 4) {
                h.bed(u, f, 0, S, k == 1 ? Vox.CLOTH_GREEN : Vox.CLOTH_BLUE);
                if (h.empty(u + 1, f, 0)) h.set(u + 1, f, 0, Vox.CRATE);
                h.add(u + 1, f + 1, 0, Vox.CANDLES, Form.CANDLES);
                if (u > -7) h.box(u - 1, f, -3, u - 1, f + 2, 0, Mix.PLANK_DARK);
            }
            h.lantern(0, f + 2, -5);
        }
        h.spot("person hob", 4, G, b + 2, S);
        h.spot("person wenna", 1, G, -3, S);
        h.spot("door inn", 0, G, 0, S);
        h.spot("chest 4", -6, h.floor(2), b + 4, E);
        // benches outside, for the view of everybody else's business
        h.bench(3, G, 2, 5, 2);
        h.barrel(-4, G, 2);
        h.candles(-4, G + 1, 2);
    }

    // ---- the smithy

    private void smithy() {
        House h = house(603, 553, W, 11, 9, 1);
        h.foot = Mix.RUBBLE;
        h.top = Mix.SLATE;
        h.along = true;
        h.jetty = 0;
        h.stack = -1;
        h.door = -4;
        h.fill = Mix.RUBBLE;
        h.build();
        // open to the square under a beam, with the forge at the back
        h.clear(-1, G, 0, 4, G + 2, 1);
        h.box(-2, G, 0, -2, G + 2, 0, Mix.TIMBER);
        h.set(5, G, 0, Vox.TIMBER);
        h.hearth(2, G, h.B + 1, N, G + 12, Mix.BRICK);
        h.box(0, G, h.B + 1, 0, G + 1, h.B + 1, Mix.BRICK);
        h.set(4, G, h.B + 1, Vox.LEATHER, Form.LAYER6);
        h.set(4, G + 1, h.B + 1, Vox.TIMBER_LIE, Form.BEAM_X);
        h.set(1, G, -4, Vox.IRON, Form.ANVIL_X);
        h.set(3, G, -4, Vox.BARREL, Form.CAULDRON);
        h.stores(-4, G, -7, -3, -6, .9);
        for (int u = -4; u <= -2; u++) h.add(u, G + 1, -7, Vox.PLANK_OLD, Form.SHELF_N);
        h.box(4, G, -3, 4, G, -2, Vox.COAL, Form.SLAB);
        h.lantern(0, G + 2, -2);
        h.lantern(-3, G + 2, -4);
        h.sign(-2, G + 2, 0, S, Vox.SIGN_SMITH);
        h.spot("person marrow", 1, G, -3, S);
        h.spot("door smithy", 1, G, 1, S);
        h.set(6, G, 1, Vox.WHEEL, Form.FLAT_W);
    }

    // ---- the chandler's, which is the richest house in town

    private void chandler() {
        House h = house(577, 537, E, 9, 9, 3);
        h.foot = Mix.of(Vox.HEW_TRIM, Vox.HEW);
        h.fill = Mix.ROSE;
        h.along = false;
        h.pitch = 1.5;
        h.top = Mix.SLATE;
        h.stack = E;
        h.door = 2;
        h.bay = true;
        h.build();
        h.sign(0, G + 2, 1, S, Vox.SIGN_WAX);
        for (int w = h.B + 5; w <= -2; w++) for (int k = 0; k < 3; k++) h.set(h.L + 1, G + k, w, k == 1 ? Vox.WAX : Vox.JARS);
        h.box(-1, G, -5, -1, G, -3, Mix.PLANK_DARK);
        for (int w = -5; w <= -3; w++) h.candles(-1, G + 1, w);
        h.set(1, G, -6, Vox.IRON, Form.CAULDRON);
        h.set(1, G + 1, -6, Vox.WAX, Form.LAYER1);
        for (int u = -2; u <= 2; u++) if (h.empty(u, G + 2, -4)) h.set(u, G + 2, -4, Vox.CANDLES, Form.CANDLES);
        h.spot("person pim", -2, G, -4, E);
        h.spot("door chandler", 2, G, 0, S);
        for (int k = 1; k < 3; k++) {
            h.bed(-3, h.floor(k), 0, S, Vox.CLOTH_RED);
            h.rug(-1, h.floor(k), -4, 1, -2, Vox.RUG);
            h.set(-1, h.floor(k), 0, Vox.CRATE);
            h.candles(-1, h.floor(k) + 1, 0);
        }
    }

    // ---- the rest, no two alike

    private void homes() {
        Mix[] fills = {Mix.LIME, Mix.OCHRE, Mix.ROSE, Mix.SAGE};
        Mix[] tops = {Mix.TILE, Mix.SLATE, Mix.THATCH, Mix.SHAKE};
        // x, z, faces, wide, deep, storeys, fill, roof, gable to the street, half pitches up, jetty, door, chimney, other things
        Object[][] all = {
                {577, 553, E, 8, 9, 2, 0, 0, 1, 3, 1, 1, W, ""}, {591, 557, N, 9, 8, 2, 3, 2, 0, 2, 1, -2, E, "sag"}, {606, 531, W, 9, 9, 2, 1, 0, 0, 2, 1, 1, E, "dormer"},
                {606, 520, W, 8, 8, 1, 0, 2, 0, 2, 0, -1, W, "porch"}, {595, 512, E, 9, 8, 2, 2, 1, 1, 4, 1, 1, E, ""}, {622, 540, S, 9, 9, 2, 0, 3, 1, 3, 1, 1, W, "board"},
                {632, 539, S, 8, 7, 1, 1, 2, 0, 2, 0, -1, E, "hip"}, {620, 549, N, 11, 8, 2, 2, 0, 0, 2, 1, 2, W, "sag dormer"}, {580, 564, E, 7, 9, 3, 0, 0, 1, 3, 1, 0, W, ""},
                {580, 574, E, 9, 7, 1, 3, 3, 0, 2, 0, 1, E, "porch"}, {590, 572, W, 9, 7, 2, 1, 1, 0, 2, 1, -2, W, ""}, {605, 567, W, 9, 9, 2, 2, 2, 1, 2, 1, 1, W, "board"},
                {562, 540, S, 9, 9, 2, 3, 0, 0, 2, 1, 1, W, "bay"}, {563, 549, N, 9, 8, 1, 0, 3, 0, 3, 0, -1, W, "hip"}, {552, 541, S, 8, 8, 2, 0, 1, 1, 4, 1, -1, E, "board"}};
        // who lives in them: Mrs Hale has two small ones, the seventh has been shut up for years
        int[] kinds = {House.FAMILY, House.FAMILY, House.LOOM, House.CHILDREN, House.SHOP, House.FAMILY, House.EMPTY, House.FAMILY, House.FAMILY, House.SHOP, House.CHILDREN, House.FAMILY, House.SHOP, House.LOOM, House.FAMILY};
        int n = 0;
        for (Object[] a : all) {
            House h = house((Integer) a[0], (Integer) a[1], (Integer) a[2], (Integer) a[3], (Integer) a[4], (Integer) a[5]);
            String more = (String) a[13];
            h.fill = fills[(Integer) a[6]];
            h.top = tops[(Integer) a[7]];
            h.along = (Integer) a[8] == 0;
            h.pitch = (Integer) a[9] / 2.0;
            h.jetty = (Integer) a[10];
            h.door = (Integer) a[11];
            h.stack = (Integer) a[12];
            h.sag = more.contains("sag") ? 1 : 0;
            h.dormer = more.contains("dormer");
            h.porch = more.contains("porch");
            h.boarded = more.contains("board");
            h.hip = more.contains("hip");
            h.bay = more.contains("bay");
            h.framedBelow = n % 3 == 1;
            h.lit = n != 6;
            h.build().lived(kinds[n]);
            if (n == 2 || n == 4 || n == 11) h.inside("home " + (n + 1));
            h.spot("person folk " + ++n, h.door, G, 2, S);
            // Whoever is out of an evening goes home somewhere. At the ninth somebody lies across the threshold.
            if (n != 9) h.spot("door home " + n, h.door, G, 0, S);
        }
    }

    private void square() {
        well(586, G, 542);
        rest(594, G, 548, 2, S);
        stall(580, G, 549, Vox.AWNING_RED, Vox.LOAVES);
        Home p = new Home(c, 588, 553, 2);
        p.stall(-1, G, 0, Vox.AWNING_BLUE, Vox.CABBAGE);
        cart(582, G, 537, E, Vox.SACK);
        for (int[] q : new int[][]{{592, 537, S}, {600, 547, W}, {580, 545, E}, {589, 550, N}, {603, 527, W}, {610, 547, N}, {587, 566, W}, {570, 543, S}, {556, 548, N}, {550, 560, W}, {600, 562, W}}) lampPost(q[0], G, q[1], q[2]);
        festoon(590, G + 6, 534, 590, 556, 2);
        festoon(594, G + 6, 534, 594, 556, 2);
        festoon(597, G + 5, 516, 607, 516, 0);
        festoon(580, G + 6, 572, 589, 572, 1);
        add(579, G + 6, 572, Vox.ROPE, Form.ROD_X);
        mark("sight square", 600.5, G, 546.5, W, 0);
        for (int[] q : new int[][]{{584, 546, N}, {591, 540, S}, {596, 551, W}, {544, 565, W}}) spot("person folk " + (16 + (q[0] == 584 ? 0 : q[0] == 591 ? 1 : q[0] == 596 ? 2 : 3)), q[0], G, q[1], q[2]);
    }

    // ---- the lake front

    private void quay() {
        jetty(529, 546, 558);
        jetty(533, 546, 568);
        for (int x = 544; x <= 552; x++) for (int z = 555; z <= 571; z++) if (ground(x, z) < G - 1) {
            for (int y = ground(x, z); y < G; y++) set(x, y, z, y == G - 1 ? Mix.PLANK_OLD : Mix.RUBBLE);
            claim(x, z, x, z);
        }
        // Clear of the jetties, and claimed, or they are taken for holes and filled with earth.
        boat(534, 77, 562, N, Vox.PLANK_OLD);
        claim(534, 561, 535, 565);
        boat(537, 77, 553, N, Vox.BOARD);
        claim(537, 552, 538, 556);
        boat(531, 77, 572, E, Vox.CLOTH_GREEN);
        claim(528, 572, 532, 573);
        House h = house(551, 555, W, 7, 6, 1);
        h.foot = Mix.BOARD_OLD;
        h.fill = Mix.BOARD_OLD;
        h.top = Mix.SHAKE;
        h.jetty = 0;
        h.stack = -1;
        h.door = 0;
        h.build();
        h.bed(2, G, -3, E, Vox.CLOTH_BLUE);
        h.stores(-2, G, -4, -1, -3, .8);
        h.lantern(0, G + 2, -2);
        spot("person osric", 541, G, 558, W);
        spot("door ferry", 550, G, 555, W);
        stores(546, G, 562, 547, 565, .7);
        // nets on a rack
        for (int k = 0; k < 6; k++) {
            if (k % 5 == 0) for (int y = G; y < G + 3; y++) set(549, y, 563 + k, Vox.TIMBER, Form.POST);
            else {
                set(549, G + 2, 563 + k, Vox.TIMBER_LIE, Form.BEAM_Z);
                set(549, G + 1, 563 + k, Vox.NET, Form.PANE_Z);
            }
        }
    }

    /** Boards on piles, with a lamp at the end. */
    private void jetty(int x0, int x1, int z) {
        for (int x = x0; x <= x1; x++) {
            for (int b = 0; b < 3; b++) if (ground(x, z + b) < G - 1) set(x, G - 1, z + b, luck(x, 3, b) < .04 ? Mix.of(AIR) : Mix.PLANK_OLD, Form.SLAB_TOP);
            if ((x - x0) % 4 == 0) for (int b = 0; b < 3; b += 2) {
                for (int y = G - 1; y > ground(x, z + b) - 1; y--) set(x, y, z + b, Vox.TIMBER, Form.PILLAR);
                set(x, G, z + b, Vox.TIMBER, Form.PILLAR);
            }
        }
        lamp(x0, G + 1, z);
        claim(x0, z, x1, z + 2);
    }

    // ---- washing, cabbages, hens

    private void plots() {
        for (int k = 0; k < 3; k++) {
            int x0 = 616 + k * 4, z0 = 517 - k, z1 = 528;
            for (int z = z0; z <= z1; z++) for (int x = x0; x < x0 + 3; x++) {
                int g = ground(x, z);
                if (g != G - 1) continue;
                claim(x, z, x, z);
                set(x, g, z, Vox.SOIL);
                if (luck(x, 4, z) < .7) set(x, G, z, k == 0 ? Vox.CABBAGE : k == 1 ? Vox.WHEAT : Vox.HERBS);
            }
        }
        for (int x = 613; x <= 629; x++) if (ground(x, 529) == G - 1 && x % 7 != 0) set(x, G, 529, Vox.PLANK_OLD, Form.RAIL_X);
        claim(562, 560, 569, 560);
        washing(562, G, 560, 569);
        // Three who have a piece of ground of their own: the one with the washing, one behind a shop, one beside a house
        yard(560, 558, 571, 563, 565, 563, 563, 562, 566);
        yard(567, 571, 572, 577, 570, 577, 569, 573, 571);
        yard(605, 573, 614, 577, 605, 575, 608, 576, 613);
        washing(609, G, 562, 615);
    }

    /** A fence round so much, open at the gate, and a row of cabbages in it from u0 to u1. Where a wall is there needs to be none. */
    private void yard(int x0, int z0, int x1, int z1, int gx, int gz, int u0, int w, int u1) {
        for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
            if (ground(x, z) != G - 1 || solid(x, G, z)) continue;
            claim(x, z, x, z);
            boolean row = z == z0 || z == z1;
            if (x == gx && z == gz) set(x, G - 1, z, Vox.PATH);
            else if (row || x == x0 || x == x1) {
                // A corner has a post, or the two rails would end in the air.
                if (row && (x == x0 || x == x1)) set(x, G, z, Vox.TIMBER, Form.POST);
                else set(x, G, z, Vox.PLANK_OLD, row ? Form.RAIL_X : Form.RAIL_Z);
            } else if (z == w && x >= u0 && x <= u1) {
                set(x, G - 1, z, Vox.SOIL);
                if (luck(x, 4, z) < .8) set(x, G, z, Vox.CABBAGE);
            }
        }
    }
}
