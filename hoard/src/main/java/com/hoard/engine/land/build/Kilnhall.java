package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Light;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/**
 * The seat of House Marrow, in the forge that the giants left: the gate, the lower hall where three hundred people live, the high hall in the ribs
 * of somebody very large, and behind it the furnace with what burns in it. Here w is the country's own z, and u is counted from the middle.
 * Whoever comes in at the gate follows the hot iron in the floor, and it leads him to Lord Hald.
 */
final class Kilnhall extends Home {
    /** What one stands on in the lower hall, in the high one, and where the dragon lies. */
    static final int LOW = 169, HIGH = 175, PIT = 163;
    /** The insides of the two halls: half as wide, and from north to south. */
    private static final int HU = 31, HN = 62, HS = 112, LU = 36, LN = 120, LS = 151, FRONT = 160;
    private static final Mix STONE = Mix.FORGE, TRIM = Mix.FORGE_TRIM, BONES = Mix.of(Vox.BONE), SLABS = Mix.of(Vox.FORGE, Vox.FORGE_B, Vox.FORGE_TRIM);
    private static final Mix BLACK = Mix.of(Vox.CLOTH_BLACK), WHITE = Mix.of(Vox.CLOTH_CREAM), IRON = Mix.of(Vox.IRON);

    Kilnhall(Country c) {
        super(c, 565, 0, 0);
    }

    void build() {
        claim(-LU - 12, 26, LU + 12, FRONT + 26);
        shell();
        ribs();
        furnace();
        channels();
        passage();
        lower();
        gate();
        posts();
        niches();
        cloths();
        throne();
        hammer();
        wheels();
        den();
        arch();
        beds();
        newcomers();
        kitchens();
        nave();
        pegs();
        porch();
        cliff();
        yard();
        stacks();
        marks();
    }

    private void marks() {
        mark("lair kiln", .5, HIGH, 88.5, S, 34);
        mark("seat hald", .5, HIGH, 88.5, S, 20);
        mark("furnace", .5, HIGH, HN + .5, S, 7);
        mark("pit kiln", .5, HIGH, HN + 10.5, S, 7);
        mark("den kiln", .5, PIT, 42.5, S, 11);
        folk();
        mark("sight forge", .5, HIGH, HS - .5, N, 0);
        spot("door high", 0, HIGH, HS + 3, S);
        spot("door forge", 0, LOW, FRONT, S);
    }

    /** Where those stand who live here. Who they are is in words/people.txt. */
    private void folk() {
        int[][] at = {{LU - 2, 126, E}, {LU - 2, 134, E}, {LU - 7, 141, E}, {18, 134, E}, {6, 139, W}, {-6, 131, E}, {-22, 148, W}, {-26, 148, E}, {2, 145, N}, {-15, 129, W}, {28, 145, S}, {-33, 133, S}, {-3, 168, N}, {3, 171, N}, {-10, 163, W}, {7, 126, W}};
        for (int i = 0; i < at.length; i++) spot("kiln folk " + (i + 1), at[i][0], at[i][1] > FRONT ? stand(at[i][0], at[i][1]) : LOW, at[i][1], at[i][2]);
        instead("person runa");
        spot("person runa", 3, LOW, FRONT - 3, S);
        instead("person mab");
        spot("person mab", 9, LOW, LS - 2, N);
    }

    // ---- bones

    /** One long bone, with a knuckle at either end. */
    private void bone(double u0, double y0, double w0, double u1, double y1, double w1, double r, double knob) {
        double l = Math.sqrt((u1 - u0) * (u1 - u0) + (y1 - y0) * (y1 - y0) + (w1 - w0) * (w1 - w0));
        int n = Math.max(1, (int) Math.ceil(l * 1.6));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, waist = 1 - .22 * Math.sin(Math.PI * t);
            lump(u0 + (u1 - u0) * t, y0 + (y1 - y0) * t, w0 + (w1 - w0) * t, r * waist, r * waist, r * waist, BONES);
        }
        if (knob <= 0) return;
        for (int e = 0; e < 2; e++) lump(e == 0 ? u0 : u1, e == 0 ? y0 : y1, e == 0 ? w0 : w1, knob, knob, knob, BONES);
    }

    /** He died lying on his back, with his head to the north, and they have built the hall round him. */
    private void ribs() {
        for (int w = HN + 4; w <= HS; w += 12) for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k <= 90; k++) {
                double a = Math.toRadians(k), t = k / 90.0;
                lump(s * 28.6 * Math.cos(a), HIGH + 32.5 * Math.sin(a), w - 2.5 * t * (1 - t), 1.7 - .5 * t, 1.7 - .4 * t, 1.9 - .5 * t, BONES);
            }
            // each stands in a shoe of iron as high as a man, and is pinned through it
            box(s * 27, HIGH, w - 2, s * 30, HIGH + 1, w + 2, IRON);
            box(s * 27, HIGH + 2, w - 2, s * 30, HIGH + 2, w - 2, IRON);
            box(s * 27, HIGH + 2, w + 2, s * 30, HIGH + 2, w + 2, IRON);
            if (w > HN + 5) brazier(s * 26, HIGH, w + 3);
        }
        // the backbone is the ridge beam
        for (int w = HN; w <= HS; w++) {
            lump(0, HIGH + 32.4, w, 1.3, 1.3, .9, BONES);
            if ((w - HN) % 4 == 0) {
                lump(0, HIGH + 32.4, w, 2.4, 2.2, 1.3, BONES);
                for (int h = 0; h < 2; h++) set(0, HIGH + 30 - h, w, Vox.BONE, h == 0 ? Form.THICK : Form.PILLAR);
                box(-4, HIGH + 32, w, 4, HIGH + 32, w, BONES);
            }
        }
    }

    /** Four posts of iron in the floor that the chains go over, and farther out the four bollards they are made fast to. What they hold is underneath. */
    private void posts() {
        int n = 0;
        for (int b = -1; b <= 1; b += 2) for (int a = -1; a <= 1; a += 2) {
            int u = a < 0 ? -9 : 8, w = b < 0 ? 81 : 94, f = a < 0 ? -17 : 16, g = b < 0 ? 78 : 97;
            box(u, HIGH, w, u + 1, HIGH + 4, w + 1, BONES);
            for (int h = 0; h < 5; h += 4) box(u, HIGH + h, w, u + 1, HIGH + h, w + 1, IRON);
                        box(u, HIGH + 5, w, u + 1, HIGH + 5, w + 1, TRIM, Form.SLAB);
            for (int k = 0; k < 2; k++) for (int h = 1 + k; h < 5; h++) {
                add(u + k, HIGH + h, w - 1, Vox.CHAIN, Form.FLAT_S);
                add(u + 1 - k, HIGH + h, w + 2, Vox.CHAIN, Form.FLAT_N);
            }
            box(f, HIGH, g, f + 1, HIGH + 1, g + 1, TRIM);
            box(f, HIGH + 2, g, f + 1, HIGH + 2, g + 1, IRON);
            mark("chain " + ++n, f + 1, HIGH + 2.6, g + 1, S, 0);
        }
    }

    // ---- the high hall

    /** How high the roof is over this, from the floor. */
    private static int vault(int u) {
        return 21 + (int) Math.round(Math.sqrt(Math.max(0, 1 - u * u / (double) (HU * HU))) * 14);
    }

    private void shell() {
        int top = HIGH + 38;
        box(-HU - 2, HIGH - 4, HN - 2, HU + 2, top, HS + 2, STONE);
        for (int u = -HU; u <= HU; u++) clear(u, HIGH, HN, u, HIGH + vault(u) - 1, HS);
        box(-HU, HIGH - 1, HN, HU, HIGH - 1, HS, SLABS);
        // the smoke hole. What comes down it is evening, and a little snow
        for (int w = 78; w <= 106; w++) for (int u = -14; u <= 14; u++) {
            double d = dist(u, w - 92);
            if (d > 14) continue;
            int g = ground(u, w), rim = Math.max(g, HIGH + 38) + 1 + pick(3, u, 1, w);
            // wider the higher, so that one sees sky from below
            for (int y = HIGH + 20; y < 255; y++) {
                double r = 8 + Math.max(0, y - HIGH - 36) * .16;
                if (d <= r) set(u, y, w, AIR);
                else if (d <= r + 1 && y > HIGH + 35 && y < rim) set(u, y, w, y > g ? Mix.of(Vox.SLATE) : STONE);
            }
        }
        for (int w = 72; w <= 108; w += 12) flue(-HU - 1, w);
    }

    /** The forge's lungs: four ways up through the mountain to the west, for the wind to come down. They happen to lie along the evening. */
    private void flue(int u0, int w0) {
        float[] sun = Light.EVENING;
        for (int d = 0; d < 66; d++) {
            int u = u0 - d, w = w0 - Math.round(d * sun[2] / sun[0]), y = HIGH + 4 + Math.round(d * sun[1] / -sun[0]);
            int g = ground(u, w);
            if (g < y) break;
            for (int b = -4; b <= 4; b++) for (int h = -1; h <= 15; h++) {
                boolean way = Math.abs(b) <= 3 && h >= 0 && h <= 14 - Math.max(0, Math.abs(b) - 1);
                if (way) set(u, y + h, w + b, AIR);
                else if (solid(u, y + h, w + b)) set(u, y + h, w + b, d < 2 ? TRIM : STONE);
            }
            for (int b = -3; b <= 3; b++) if (luck(u, 5, w + b) < d / 40.0 + .1) set(u, y, w + b, Vox.SNOW, Form.layer(1 + pick(3, u, b, 6)));
            if (g < y + 18) claim(u, w - 3, u, w + 3);
        }
        for (int b = -2; b <= 2; b += 2) for (int h = 0; h < 15; h++) if (b != 2 || w0 > 90 || h > 11) if (empty(u0, HIGH + 4 + h, w0 + b)) set(u0, HIGH + 4 + h, w0 + b, Vox.IRON, Form.POST);
    }

    /** The giant's own head hangs over the fire, and the fire is in his mouth. Behind it the floor goes down to where it comes from. */
    private void furnace() {
        // the pit, round and domed, and the throat that leads up out of it
        for (int w = 28; w <= 61; w++) for (int u = -18; u <= 18; u++) {
            double d = dist(u, w - 45);
            if (d > 16.5) continue;
            int h = PIT + 8 + (int) Math.round(Math.sqrt(1 - d * d / 290) * 16);
            for (int y = PIT - 3; y <= h + 2; y++) set(u, y, w, d > 14.5 || y < PIT || y > h ? (y < PIT ? SLABS : STONE) : Mix.of(AIR));
        }
        box(-8, PIT - 3, 50, 8, HIGH + 17, HN - 1, STONE);
        for (int w = 50; w < HN; w++) clear(-6, w - 50 + PIT, w, 6, HIGH + 14, w);
        clear(-6, PIT, 48, 6, HIGH + 9, 50);
        flight(6, PIT, 50, S, 12, 13, TRIM, true);
        box(-13, PIT - 3, 57, -9, HIGH + 17, HN - 1, STONE);
        box(9, PIT - 3, 57, 13, HIGH + 17, HN - 1, STONE);
        for (int i = 0; i < 12; i++) for (int k = -1; k <= 1; k++) running(k, PIT + i, 50 + i, Form.STAIR_S);
        // and it stands in the walls of his throat, behind bars, as high as a man can reach
        for (int s = -1; s <= 1; s += 2) for (int w = 52; w < HN; w += 3) for (int h = 3; h < 11; h++) {
            set(s * 8, w - 50 + PIT + h, w, Vox.MOLTEN);
            set(s * 7, w - 50 + PIT + h, w, Vox.BARS, Form.PANE_Z);
        }
        // the skull, as wide as a house, leaning out of the wall
        double y = HIGH + 23;
        lump(0, y, HN, 11, 9.5, 8, BONES);
        lump(0, y - 5, HN + 1, 9, 5, 7, BONES);
        // brow and cheeks
        box(-9, (int) y + 2, HN + 6, 9, (int) y + 3, HN + 7, BONES);
        for (int s = -1; s <= 1; s += 2) {
            lump(s * 5, y - 1, HN + 6, 3.2, 2.9, 5, Mix.of(AIR));
            box(s * 4, (int) y - 2, HN + 1, s * 6, (int) y, HN + 1, Vox.MOLTEN, Form.FULL);
            lump(s * 8.5, y - 5, HN + 4, 2.4, 2.4, 3.4, BONES);
            // the jaw has come down on both sides and makes the posts of the door
            for (int h = HIGH; h < HIGH + 16; h++) lump(s * (8.4 + .12 * (h - HIGH)), h, HN + 1, 1.9, 1, 2.2, BONES);
        }
        for (int h = 0; h < 3; h++) box(-(h + 1) / 2, (int) y - 4 - h, HN + 4, (h + 1) / 2, (int) y - 4 - h, HN + 9, AIR, Form.FULL);
        clear(-6, HIGH, HN - 3, 6, HIGH + 14, HN + 9);
        // upper teeth
        for (int u = -6; u <= 6; u++) {
            int n = Math.floorMod(u, 2);
            set(u, HIGH + 14, HN + 5, BONES);
            set(u, HIGH + 13, HN + 5, Mix.of(Vox.BONE), n == 0 ? Form.THICK : Form.PILLAR);
        }
    }

    private static boolean rib(int w) {
        int k = Math.floorMod(w - HN - 4, 12);
        return k < 3 || k > 9;
    }

    /** One light for everybody who lives here, each in a hole of its own, and beside some of them what its owner gave to come in. */
    private void niches() {
        for (int s = -1; s <= 1; s += 2) for (int w = HN + 1; w < HS; w += 2) {
            if (rib(w) || s < 0 && Math.abs(Math.floorMod(w - 72 + 6, 12) - 6) < 5) continue;
            for (int k = 0; k < 2; k++) niche(s * (HU + 1), HIGH + 1 + k * 3, w, s);
        }
        // the south wall is full of them, round the arch and as far up as a ladder goes
        for (int u = -HU + 3; u <= HU - 3; u += 2) for (int k = 0; k < 9; k++) {
            int y = HIGH + 1 + k * 3;
            if (Math.abs(u) < 12 && y < HIGH + 20 || y > HIGH + vault(u) - 4) continue;
            niche(u, y, HS + 1, 0);
        }
    }

    /** @param s the wall it is in: west -1, east 1, south 0 */
    private void niche(int u, int y, int w, int s) {
        clear(u, y, w, u, y + 1, w);
        set(u, y + 1, w, TRIM, s < 0 ? Form.OVER_W : s > 0 ? Form.OVER_E : Form.OVER_S);
        int k = pick(14, u, y, w);
        if (k == 0) set(u, y, w, Vox.WAX, Form.LAYER1);
        else candles(u, y, w);
        // the next hole along has no light in it but a thing
        if (k > 9) {
            int a = s == 0 ? u + 1 : u, b = s == 0 ? w : w + 1;
            if (!solid(a, y, b) || rib(b) && s != 0) return;
            set(a, y, b, k == 10 ? Vox.LEATHER : k == 11 ? Vox.BRASS : k == 12 ? Vox.SKULL : Vox.BRICK, k == 10 ? Form.BOOTS : k == 11 ? Form.CUP : k == 12 ? Form.POT : Form.JUG);
        }
    }

    private static final String[] ARMS = {".ooooooo.", ".ooooooo.", ".ooooooo.", "....o....", "....o....", "....o....", "....o....", "..##o##..", ".#######."};

    /** A cloth nine wide with the hammer on it, hanging against that side of the cells it is given. */
    private void cloth(int u, int y, int w, int back, int tall, int from) {
        int s = (back + 1) & 3;
        for (int i = -4; i <= 4; i++) {
            int end = tall - (Math.abs(i) < 2 ? 0 : Math.abs(i) < 4 ? 1 : 2) - pick(2, u + i, y, w);
            for (int k = 0; k < end; k++) {
                int a = u + DU[s] * i, b = w + DW[s] * i, r = k - from;
                char c = r >= 0 && r < 9 ? ARMS[r].charAt(i + 4) : '.';
                add(a, y - k, b, c == 'o' ? Vox.CLOTH_CREAM : c == '#' ? Vox.CLOTH_RED : Vox.CLOTH_BLACK, FLAT[back]);
            }
        }
        for (int i = -5; i <= 5; i++) add(u + DU[s] * i, y + 1, w + DW[s] * i, Vox.TIMBER_LIE, back % 2 == 0 ? Form.BEAM_X : Form.BEAM_Z);
    }

    private void cloths() {
        for (int w = 72; w <= 108; w += 12) cloth(HU, HIGH + 19, w, E, 12, 1);
        for (int s = -1; s <= 1; s += 2) cloth(s * 21, HIGH + 25, HN, N, 20, 4);
    }

    /** His hand, with the palm up. Whoever has the hall sits in it. */
    private void throne() {
        int u = -21, w = HN + 6;
        for (int k = 0; k < 3; k++) for (int b = -5; b <= 7 - k; b++) for (int a = -6 + k; a <= 6 - k; a++) if (w + b >= HN) set(u + a, HIGH + k, w + b, k == 2 ? STONE : TRIM, b == 7 - k ? Form.STAIR_N : Math.abs(a) == 6 - k ? a < 0 ? Form.STAIR_E : Form.STAIR_W : Form.FULL);
        lump(u, HIGH + 3, w - 1, 4.4, 1.3, 3.6, BONES);
        box(u - 2, HIGH + 4, w - 1, u + 2, HIGH + 6, w + 3, AIR, Form.FULL);
        // four fingers behind him, each in three pieces, and the thumb at his right
        for (int f = 0; f < 4; f++) {
            double a = u - 4.2 + f * 2.8, h = f == 0 ? 7 : f == 3 ? 7.6 : 9.4;
            bone(a, HIGH + 3.5, w - 3, a + (f - 1.5) * .25, HIGH + 3 + h * .45, w - 4.6, .9, 1.15);
            bone(a + (f - 1.5) * .25, HIGH + 3 + h * .45, w - 4.6, a + (f - 1.5) * .5, HIGH + 3 + h * .8, w - 4.2, .8, 1.05);
            bone(a + (f - 1.5) * .5, HIGH + 3 + h * .8, w - 4.2, a + (f - 1.5) * .55, HIGH + 3 + h, w - 2.6, .7, .8);
            candles((int) Math.round(a + (f - 1.5) * .55), HIGH + 4 + (int) Math.round(h + .2), w - 3);
        }
        bone(u + 4.4, HIGH + 3.4, w + .6, u + 6, HIGH + 6.4, w + .4, .9, 1.1);
        bone(u + 6, HIGH + 6.4, w + .4, u + 5.4, HIGH + 9, w + .8, .75, .9);
        // what he sits on is a bearskin, and there is an anvil to lean on
        for (int b = 0; b < 2; b++) for (int a = -1; a <= 1; a++) if (empty(u + a, HIGH + 4, w - 1 + b)) set(u + a, HIGH + 4, w - 1 + b, Vox.LEATHER, Form.LAYER3);
        set(u - 2, HIGH + 4, w, Vox.IRON, Form.ANVIL_Z);
        mark("chair hald", u + .5, HIGH + 4.4, w + .5, S, 0);
        for (int s = -1; s <= 1; s += 2) brazier(u + s * 7, HIGH, w + 6);
    }

    /** An iron basket on three legs with a fire in it. */
    private void brazier(int u, int y, int w) {
        set(u, y, w, Vox.IRON, Form.PILLAR);
        set(u, y + 1, w, Vox.IRON, Form.CAULDRON);
        set(u, y + 2, w, Vox.EMBERS, Form.LAYER2);
        fire(u + .5, y + 2.2, w + .5, 1);
    }

    /** And his hammer, on its head where he let it go. Nobody has ever moved it. */
    private void hammer() {
        int u = 21, w = HN + 6;
        for (int y = 0; y < 9; y++) for (int b = -4; b <= 4; b++) for (int a = -8; a <= 8; a++) {
            // eight-sided, thick at both faces and slimmer in the middle
            double r = Math.abs(a) > 5 ? 4.4 : 3.6, h = Math.abs(y - 4.2);
            if (Math.max(Math.max(Math.abs(b), h), (Math.abs(b) + h) * .76) > r) continue;
            set(u + a, HIGH + y, w + b, Math.abs(a) == 8 ? Mix.of(Vox.SLAG) : Math.abs(a) == 5 ? Mix.of(Vox.IRON_COLD) : IRON);
        }
        box(u - 2, HIGH + 8, w - 2, u + 2, HIGH + 9, w + 2, Mix.of(Vox.IRON_COLD));
        for (int y = HIGH + 10; y < HIGH + 29; y++) {
            double lean = (y - HIGH - 10) * .05;
            disc(u, y, w - (int) Math.round(lean), y % 5 == 0 ? 1.9 : 1.5, y > HIGH + 20 && y < HIGH + 27 ? Mix.of(Vox.LEATHER) : Mix.BEAM);
        }
        // where it came down the floor has never been mended
        for (int b = -8; b <= 8; b++) for (int a = -11; a <= 11; a++) if (luck(u + a, 3, w + b) < .5 - dist(a * 2 / 3, b) * .05 && get(u + a, HIGH - 1, w + b) != Vox.IRON && empty(u + a, HIGH, w + b)) set(u + a, HIGH - 1, w + b, Vox.FORGE_CRACK);
        for (int a = -5; a <= 5; a += 2) if (Math.abs(a) > 2 && empty(u + a, HIGH + 8, w)) candles(u + a, HIGH + 8, w);
    }

    /** Four wheels off a giant's cart, full of lights. */
    private void wheels() {
        for (int q = 0; q < 4; q++) {
            int y = HIGH + 15 + (q == 0 || q == 3 ? 2 : 0), o = q % 2 == 0 ? -15 : 15, w = q < 2 ? 79 : 102;
            ring(o, y, w, 5.4, 4.3, Mix.BEAM, Form.FULL);
            for (int k = 1; k < 5; k++) for (int s = 0; s < 4; s++) set(o + DU[s] * k, y, w + DW[s] * k, Vox.TIMBER_LIE, s % 2 == 0 ? Form.BEAM_Z : Form.BEAM_X);
            set(o, y, w, Vox.IRON);
            for (int b = -5; b <= 5; b++) for (int a = -5; a <= 5; a++) if (dist(a, b) > 4.3 && dist(a, b) <= 5.4 && (a + b & 1) == 0) candles(o + a, y + 1, w + b);
            for (int s = 0; s < 4; s++) for (int h = y + 1; h < y + 30 && !solid(o + DU[s] * 3, h, w + DW[s] * 3); h++) set(o + DU[s] * 3, h, w + DW[s] * 3, Vox.IRON, Form.ROD);
        }
    }

    /** Nobody has come down here to sweep for eleven years: his heat has run into the floor, and the walls show how long his chains are. */
    private void den() {
        for (int w = 31; w <= 58; w++) for (int u = -14; u <= 14; u++) {
            double d = dist(u, w - 45);
            if (d > 14.5 || !empty(u, PIT, w) || w > 49 && Math.abs(u) < 7) continue;
            float l = luck(u, 2, w);
            if (d > 9.5 && d <= 13) {
                set(u, PIT - 2, w, Vox.MOLTEN);
                set(u, PIT - 1, w, Vox.BARS, Form.LAYER7);
            } else if (d > 13 && l < .5) set(u, PIT, w, Vox.SLAG, l < .2 ? Form.FULL : l < .35 ? Form.SLAB : Form.LAYER2);
            else if (d < 9 && l < .22) set(u, PIT - 1, w, l < .1 ? Vox.SLAG : Vox.COAL);
        }
        // the fire itself has a wall of its own, behind a grating twenty high, and whoever lies before it is seen from the hall
        clear(-7, PIT, 29, 7, PIT + 23, 40);
        box(-9, PIT - 2, 25, 9, PIT + 26, 28, STONE);
        for (int u = -7; u <= 7; u++) for (int y = PIT; y <= PIT + 23; y++) {
            boolean post = Math.floorMod(u, 5) == 0, bar = (y - PIT) % 6 == 5, arch = y > PIT + 18 && Math.abs(u) + y - PIT - 18 > 8;
            if (arch) box(u, y, 28, u, y, 40, STONE);
            else {
                set(u, y, 27, luck(u, y, 27) < .25 ? Vox.EMBERS : Vox.MOLTEN);
                set(u, y, 28, post || bar ? Vox.IRON : Vox.BARS, post || bar ? Form.FULL : Form.PANE_X);
            }
        }
        for (int s = -1; s <= 1; s += 2) for (int w = 29; w <= 34; w++) for (int y = PIT; y <= PIT + 24; y++) if (empty(s * 8, y, w) && y > PIT + 7) set(s * 8, y, w, STONE);
        // rings in the wall, with what is left of older chains
        for (int s = -1; s <= 1; s += 2) for (int b = -1; b <= 1; b++) {
            int w = 45 + b * 6, u = (int) Math.sqrt(14.4 * 14.4 - b * b * 36);
            box(s * u, PIT + 3, w - 1, s * (u + 1), PIT + 5, w + 1, IRON);
            for (int h = 0; h < 3 + b; h++) add(s * (u - 1), PIT + 4 - h, w, Vox.CHAIN, Form.PANE_Z);
        }
        ribs(-8, PIT, 50, 2);
    }

    /** His two thighs are the posts of the arch, and the doors have not been shut since they came. */
    private void arch() {
        for (int s = -1; s <= 1; s += 2) {
            bone(s * 9, HIGH - 5, LN, s * 8.2, HIGH + 9, LN, 1.7, 2.3);
            bone(s * 8.4, HIGH + 9, LN, s * 1.5, HIGH + 14.4, LN, 1.5, 1.7);
            bone(s * 9.4, HIGH, HS, s * 9, HIGH + 11, HS, 1.5, 2.1);
            for (int w = HS + 2; w < LN - 1; w++) for (int h = 0; h < 12; h++) {
                boolean band = h % 4 == 1;
                set(s * 8, HIGH + h, w, band ? Vox.IRON : Vox.PLANK_DARK, s < 0 ? band ? Form.WALL_W : Form.FLAT_W : band ? Form.WALL_E : Form.FLAT_E);
            }
        }
        lump(0, HIGH + 14.5, LN, 2.6, 2, 2, BONES);
        set(0, HIGH + 12, LN, Vox.IRON, Form.ROD);
        set(0, HIGH + 11, LN, Vox.LANTERN, Form.LAMP_HUNG);
    }

    // ---- the lower hall

    private static final Vox[] CURTAIN = {Vox.CLOTH_RED, Vox.CLOTH_BLUE, Vox.CLOTH_GREEN, Vox.CLOTH_CREAM, Vox.LEATHER}, BLANKET = {Vox.CLOTH_RED, Vox.CLOTH_BLUE, Vox.CLOTH_GREEN, Vox.LEATHER, Vox.CLOTH_CREAM};

    /** Beds over beds over beds, as in a ship. Each has a lodger, and no two of them keep it the same way. */
    private void beds() {
        for (int[] r : new int[][]{{-36, W}, {-29, E}, {-28, W}, {-21, E}, {-20, W}}) berths(r[0], r[1], LN + 2, 141);
        for (int w = LN + 4; w <= 141; w += 6) for (int u : new int[]{-33, -25, -17}) if (empty(u, LOW + 8, w)) lantern(u, LOW + 7, w);
        // what has been washed hangs over the lanes, and it is never quite dry
        for (int w = LN + 9; w < 141; w += 4) for (int u : new int[]{-35, -27, -19}) for (int a = 0; a < 5; a++) {
            if (!empty(u + a, LOW + 9, w)) continue;
            set(u + a, LOW + 9, w, Vox.ROPE, Form.ROD_X);
            if (a % 4 == 0) add(u + a, LOW + 10, w, Vox.ROPE, Form.ROD);
            int l = pick(6, u + a, 3, w);
            if (l < 4) add(u + a, LOW + 8, w, l == 0 ? Vox.LINEN_RED : l == 1 ? Vox.LINEN_BLUE : Vox.LINEN, Form.PANE_X);
        }
        // a table in the last lane, and what children leave under it
        for (int w = 126; w <= 136; w += 5) {
            table(-16, LOW, w, -16, w + 2);
            bench(-15, LOW, w, -15, w + 2);
            add(-16, LOW + 1, w, Vox.CANDLES, Form.CANDLES);
            add(-16, LOW + 1, w + 2, w == 131 ? Vox.BOOKS : Vox.BRICK, w == 131 ? Form.LAYER2 : Form.JUG);
        }
    }

    /** One row of them: heads at u against that side, feet the other way. */
    private void berths(int u, int head, int w0, int w1) {
        int f = u - DU[head], o = f - DU[head];
        for (int w = w0; w <= w1; w++) {
            int k = (w - w0) % 3, n = (w - w0) / 3;
            if (w > w1 - 1 && k != 0) break;
            if (k == 0) {
                for (int h = 0; h < 7; h++) {
                    set(u, LOW + h, w, Vox.BOARD_OLD, Form.PANE_X);
                    set(f, LOW + h, w, h == 6 ? Vox.BOARD_OLD : Vox.TIMBER, h == 6 ? Form.PANE_X : Form.POST);
                }
                if (w < w1 && n % 2 == 0) for (int h = 0; h < 6; h++) add(o, LOW + h, w, Vox.LADDER, FLAT[head]);
                continue;
            }
            for (int t = 0; t < 3; t++) {
                int y = LOW + t * 2, l = pick(40, u, t, w0 + n * 3);
                Vox b = BLANKET[l % 5];
                if (t > 0) for (int c = 0; c < 2; c++) set(c == 0 ? u : f, y - 1, w, Vox.PLANK_OLD, Form.SLAB_TOP);
                if (l > 36) {
                    // not slept in: the boards, and a bundle
                    if (k == 1) set(u, y, w, Vox.SACK, Form.LOW);
                    continue;
                }
                set(u, y, w, k == 1 || l % 3 == 0 ? Vox.CLOTH_CREAM : b, Form.LAYER3);
                set(f, y, w, b, l % 4 == 1 && k == 2 ? Form.LAYER1 : Form.LAYER2);
                if (l % 3 != 2 && k == l % 2 + 1) for (int h = 0; h < 2; h++) add(o, y + h, w, CURTAIN[(l / 5 + t) % 5], FLAT[head]);
                else if (t == 0 && l % 5 == 2) add(o, LOW, w, Vox.LEATHER, Form.BOOTS);
            }
            for (int c = 0; c < 2; c++) {
                int a = c == 0 ? u : f, l = pick(9, a, 77, w);
                set(a, LOW + 6, w, Vox.PLANK_OLD, Form.LAYER1);
                if (l < 5) set(a, LOW + 6, w, l == 0 ? Vox.CRATE : l == 1 ? Vox.SACK : l == 2 ? Vox.HAY : l == 3 ? Vox.BARREL : Vox.SACK, l == 0 ? Form.FULL : l == 3 ? Form.THICK : Form.LOW);
            }
        }
    }

    /** Who came last lies nearest the door, where the snow comes in. */
    private void newcomers() {
        for (int k = 0; k < 2; k++) hides(-31 + k * 13, LOW, 147, 1 + k * 2);
        for (int k = 0; k < 4; k++) set(-24 + DU[k], LOW, 146 + DW[k], Vox.RUBBLE, Form.LAYER3);
        set(-24, LOW, 146, Vox.EMBERS, Form.LAYER3);
        fire(-23.5, LOW + .4, 146.5, .9);
        set(-26, LOW, 145, Vox.OAK_WOOD, Form.LAYER5);
        bench(-26, LOW, 147, -26, 148);
        stores(-27, LOW, 150, -23, 150, .8);
        for (int i = 0; i < 3; i++) {
            set(-22 + i % 2, LOW, 143 + i * 3, Vox.HAY, Form.LAYER2);
            set(-21 + i % 2, LOW, 143 + i * 3, BLANKET[i], Form.LAYER2);
        }
        // the drift has come in under the door and lies along the wall, deepest in the corner
        for (int w = 142; w <= LS; w++) for (int u = -LU; u <= -13; u++) {
            double d = Math.min((u + LU) * .9 + (LS - w) * .35, (LS - w) * 1.3 + (u + LU) * .12) + Noise.value(u / 3.0, w / 3.0, 57) * 1.6;
            if (d < 3.4 && empty(u, LOW, w)) set(u, LOW, w, Vox.SNOW, Form.layer(Math.max(1, (int) Math.round((3.4 - d) * 1.3))));
            else if (luck(u, 31, w) > .86 && empty(u, LOW, w)) set(u, LOW, w, Vox.HAY, Form.LAYER1);
        }
        for (int w = 142; w <= LS; w++) for (int y = LOW; y < LOW + 9; y++) if (luck(-LU, y, w) < .5 - (y - LOW) * .04) add(-LU, y, w, Vox.FROST, Form.FULL);
        for (int u = -LU; u < -14; u++) for (int y = LOW; y < LOW + 9; y++) if (luck(u, y, LS) < .5 - (y - LOW) * .04) add(u, y, LS, Vox.FROST, Form.FULL);
    }

    /** Along the wall by the door everybody has a peg, and somebody has hung a swing from his collarbone. */
    private void pegs() {
        for (int u = -LU + 1; u < -14; u++) {
            add(u, LOW + 3, LS, Vox.TIMBER_LIE, Form.SHELF_S);
            int l = pick(7, u, 51, LS);
            if (l < 4) for (int h = 0; h < 2; h++) add(u, LOW + 2 - h, LS, l == 0 ? Vox.CLOTH_BLUE : l == 1 ? Vox.CLOTH_GREEN : Vox.LEATHER, Form.FLAT_S);
            else if (l == 4) add(u, LOW + 4, LS, Vox.SACK, Form.LOW);
            if (pick(5, u, 52, LS) == 0) add(u, LOW, LS, Vox.LEATHER, Form.BOOTS);
        }
        for (int k = 0; k < 2; k++) for (int y = LOW + 1; y < LOW + 12; y++) set(-16 + k * 2, y, 146, y == LOW + 1 ? Vox.PLANK : Vox.ROPE, y == LOW + 1 ? Form.LAYER1 : Form.ROD);
        set(-15, LOW + 1, 146, Vox.PLANK, Form.LAYER1);
        // pans on the wall of the kitchen, and two shelves over the whole of it
        for (int u = 14; u < LU - 1; u++) for (int h = 2; h < 6; h += 2) {
            add(u, LOW + h, LN, Vox.PLANK_OLD, Form.SLAB_TOP);
            int l = pick(8, u, h, LN);
            if (l < 5) add(u, LOW + h + 1, LN, l == 0 ? Vox.BRASS : l == 1 ? Vox.IRON : l == 2 ? Vox.BRICK : l == 3 ? Vox.JARS : Vox.BARREL, l == 2 ? Form.JUG : l == 3 ? Form.WALL_N : Form.POT);
        }
        for (int u = 16; u < LU - 2; u += 3) stores(u, LOW, LN, u + 1, LN, .6);
    }

    /** Three fires that are never let out, and what three hundred people eat. */
    private void kitchens() {
        for (int i = 0; i < 3; i++) {
            int w = 126 + i * 8;
            clear(LU + 1, LOW, w - 2, LU + 3, LOW + 3, w + 2);
            box(LU + 4, LOW - 1, w - 3, LU + 5, LOW + 6, w + 3, STONE);
            for (int b = -2; b <= 2; b++) for (int a = 1; a <= 3; a++) {
                set(LU + a, LOW - 1, w + b, STONE);
                set(LU + a, LOW + 4, w + b, STONE);
                if (a > 1) set(LU + a, LOW, w + b, Vox.EMBERS, Form.layer(2 + pick(2, a, 3, w + b)));
            }
            fire(LU + 3, LOW + .4, w - .6, 1.3);
            fire(LU + 3, LOW + .4, w + 1.8, 1.1);
            // the hood stands out over whoever cooks
            for (int h = 0; h < 7; h++) {
                int out = Math.max(0, 2 - h / 2), wide = 3 - h / 3;
                box(LU - out, LOW + 4 + h, w - wide, LU, LOW + 4 + h, w + wide, Mix.BRICK);
            }
            box(LU - 2, LOW + 4, w - 3, LU - 2, LOW + 4, w + 3, Vox.TIMBER_LIE, Form.FULL);
            for (int b = -2; b <= 2; b += 4) {
                set(LU + 1, LOW + 1, w + b / 2, Vox.IRON, Form.CAULDRON);
                set(LU + 1, LOW + 2, w + b / 2, Vox.IRON, Form.ROD);
                set(LU + 1, LOW + 3, w + b / 2, Vox.IRON, Form.ROD);
            }
            for (int b = -3; b <= 3; b++) if (b % 2 != 0) {
                int l = pick(4, 5, i, b + 9);
                add(LU - 2, LOW + 5, w + b, l == 0 ? Vox.CANDLES : l == 1 ? Vox.BRICK : l == 2 ? Vox.BRASS : Vox.JARS, l == 0 ? Form.CANDLES : l == 1 ? Form.JUG : l == 2 ? Form.POT : Form.LOW);
            }
            // where it is cut up
            table(LU - 6, LOW, w - 2, LU - 6, w + 2);
            for (int b = -2; b <= 2; b++) {
                int l = pick(6, 7, i, b + 9);
                if (l < 5) set(LU - 6, LOW + 1, w + b, l < 2 ? Vox.LOAVES : l == 2 ? Vox.SACK : l == 3 ? Vox.BRICK : Vox.BARREL, l < 2 ? Form.LOW : l == 2 ? Form.LAYER3 : l == 3 ? Form.JUG : Form.POT);
            }
            stores(LU - 1, LOW, w + 4, LU, w + 4, .95);
            lantern(LU - 6, LOW + 6, w);
        }
        // three long tables, laid, for three sittings
        for (int u = 15; u <= 25; u += 5) {
            for (int w = LN + 4; w <= 143; w++) {
                if (w == 134) continue;
                table(u, LOW, w, u, w);
                bench(u - 1, LOW, w, u - 1, w);
                bench(u + 1, LOW, w, u + 1, w);
                int l = pick(9, u, 41, w);
                if (l < 5) set(u, LOW + 1, w, l == 4 ? Vox.LOAVES : Vox.PLANK, l == 4 ? Form.LAYER3 : Form.PLACE);
                else if (l < 7) set(u, LOW + 1, w, l == 5 ? Vox.BRASS : Vox.BRICK, l == 5 ? Form.CUP : Form.JUG);
                else if (l == 7) candles(u, LOW + 1, w);
            }
            for (int w = LN + 8; w <= 141; w += 10) lantern(u, LOW + 6, w);
        }
        // the larder, at the cold end
        for (int w = 146; w <= LS; w++) {
            stores(24, LOW, w, 27, w, .7);
            stores(30, LOW, w, LU, w, .8);
        }
        box(22, LOW, LS, 23, LOW + 4, LS, Vox.JARS, Form.FULL);
        for (int u = 24; u <= 34; u++) if (u % 3 != 0) for (int h = 0; h < 2; h++) add(u, LOW + 11 - h, 148, h == 0 ? Vox.ROPE : pick(3, u, 2, 148) == 0 ? Vox.LEATHER : Vox.BONE, h == 0 ? Form.ROD : Form.THICK);
    }

    /** His shins hold the roof up. Between them is the way to the stair, and along the iron it is warm. */
    private void nave() {
        for (int w = LN + 5; w <= LS - 2; w += 8) for (int s = -1; s <= 1; s += 2) {
            bone(s * 12, LOW, w, s * 12, LOW + 12, w, 1.25, 1.9);
            box(s * 12 - 1, LOW, w - 1, s * 12 + 1, LOW, w + 1, TRIM);
            for (int h = 2; h < 12; h += 7) ring(s * 12, LOW + h, w, 1.9, 1.2, IRON, Form.SLAB);
            torch(s * 10, LOW + 4, w, s < 0 ? W : E);
        }
        for (int w = LN + 5; w <= LS - 2; w += 8) {
            for (int s = -1; s <= 1; s += 2) bone(s * 12, LOW + 12.5, w, 0, LOW + 17, w, 1, 0);
            lump(0, LOW + 17, w, 1.7, 1.3, 1.3, BONES);
        }
        // boards over the sides, black with smoke
        for (int w = LN; w <= LS; w++) for (int u = -LU; u <= LU; u++) {
            if (Math.abs(u) < 13) continue;
            set(u, LOW + 12, w, Mix.PLANK_DARK);
            if ((w - LN - 5) % 4 == 0 && empty(u, LOW + 11, w)) set(u, LOW + 11, w, Vox.TIMBER_LIE, Form.BEAM_X);
        }
        for (int w = 129; w <= 145; w += 16) chandelier(0, LOW + 9, w, 3);
        // blankets along the grating: the sick, the old, and whoever has come in from the watch
        for (int w = LN + 9; w <= 146; w += 3) for (int s = -1; s <= 1; s += 2) {
            int l = pick(6, s, 9, w);
            if (l > 3) continue;
            set(s * 8, LOW, w, Vox.CLOTH_CREAM, Form.LAYER2);
            set(s * 9, LOW, w, BLANKET[l], Form.LAYER1);
            if (l == 1) set(s * 8, LOW, w + 1, Vox.BRASS, Form.CUP);
            if (l == 2) set(s * 9, LOW, w + 1, Vox.LEATHER, Form.BOOTS);
        }
        // one notch for every sleep since the sun stopped
        box(-13, LOW + 1, LS, -9, LOW + 4, LS, Vox.TALLY, Form.WALL_S);
        cloth(-LU + 6, LOW + 11, LN, N, 8, 20);
    }

    /** Where the iron runs: from the furnace down the middle, still hot, under a grating; and out both ways round the floor, where it is let in when there is much to do. */
    private void channels() {
        int n = 0;
        for (int w = HN; w <= HS; w++) for (int k = -1; k <= 1; k++) hot(k, HIGH, w);
        for (int s = -1; s <= 1; s += 2) {
            for (int u = 2; u <= 20; u++) for (int k = 0; k < 2; k++) {
                set(s * u, HIGH - 1, 74 + k, Vox.IRON_COLD, Form.LAYER5);
                set(s * u, HIGH - 1, 100 + k, Vox.IRON_COLD, Form.LAYER5);
            }
            for (int w = 74; w <= 101; w++) for (int k = 0; k < 2; k++) set(s * (20 + k), HIGH - 1, w, Vox.IRON_COLD, Form.LAYER5);
        }
        for (int w = HN + 5; w <= HS - 3; w += 6) mark("channel " + ++n, .5, HIGH - .2, w + .5, S, 1.5);
        for (int s = -1; s <= 1; s += 2) for (int w = 77; w <= 100; w += 6) mark("channel " + ++n, .5 + s * 20.5, HIGH - .4, w + .5, S, 1);
        for (int s = -1; s <= 1; s += 2) for (int u = 6; u <= 16; u += 5) for (int w = 74; w <= 100; w += 26) mark("channel " + ++n, .5 + s * u, HIGH - .4, w + 1, S, 1);
    }

    /** The same on a stair. */
    private void running(int u, int y, int w, Form f) {
        set(u, y, w, Vox.BARS, f);
        set(u, y - 1, w, Vox.MOLTEN);
        set(u, y - 2, w, STONE);
    }

    /** Running iron a little under the floor, and bars over it that one walks on. */
    private void hot(int u, int y, int w) {
        set(u, y - 2, w, Vox.MOLTEN);
        set(u, y - 1, w, Vox.BARS, Form.LAYER7);
        set(u, y - 3, w, STONE);
    }

    // ---- between the halls

    private void passage() {
        box(-16, LOW - 2, HS + 1, 16, HIGH + 24, LN - 1, STONE);
        clear(-8, HIGH, HS + 1, 8, HIGH + 15, LN - 1);
        box(-8, HIGH - 1, HS + 1, 8, HIGH - 1, LN - 1, SLABS);
        for (int w = HS + 1; w < LN; w++) for (int k = -1; k <= 1; k++) hot(k, HIGH, w);
    }

    // ---- the lower hall

    private void lower() {
        box(-LU - 2, LOW - 3, LN - 2, LU + 2, LOW + 20, LS + 2, STONE);
        clear(-8, HIGH, LN - 2, 8, HIGH + 11, LN);
        for (int u = -LU; u <= LU; u++) clear(u, LOW, LN, u, LOW + roof(u) - 1, LS);
        box(-LU, LOW - 1, LN, LU, LOW - 1, LS, SLABS);
        for (int w = LN; w < LS; w++) for (int k = -1; k <= 1; k++) hot(k, LOW, w);
        // the stair, and the iron coming down the middle of it
        flight(-10, LOW, LN + 5, N, 6, 21, TRIM, true);
        for (int i = 0; i < 6; i++) for (int k = -1; k <= 1; k++) running(k, LOW + i, LN + 5 - i, Form.STAIR_N);
    }

    private static int roof(int u) {
        int a = Math.abs(u);
        return a <= 11 ? 14 + (int) Math.round(Math.sqrt(1 - a * a / 150.0) * 4) : 12;
    }

    // ---- the gate

    private void gate() {
        box(-24, LOW - 2, LS + 1, 24, LOW + 47, FRONT - 2, STONE);
        box(-24, LOW - 1, FRONT - 1, 24, LOW + 46, FRONT - 1, Mix.of(Vox.BASALT, Vox.SLATE).worn(Vox.FORGE, .3));
        // the arms of the house, forty high: the door is in the handle of the hammer, and it stands in the fire
        Mix white = Mix.of(Vox.CHALK).worn(Vox.PALE_TRIM, .3), edge = Mix.PALE_TRIM;
        box(-7, LOW, FRONT, 7, LOW + 26, FRONT + 1, white);
        for (int s = -1; s <= 1; s += 2) for (int y = LOW; y <= LOW + 26; y++) set(s * 7, y, FRONT + 1, edge);
        for (int y = LOW + 27; y <= LOW + 41; y++) for (int u = -20; u <= 20; u++) {
            boolean cut = Math.abs(u) + Math.max(0, LOW + 29 - y) + Math.max(0, y - LOW - 39) > 20, rim = Math.abs(u) > 18 || y < LOW + 29 || y > LOW + 39;
            if (cut) continue;
            set(u, y, FRONT, white);
            set(u, y, FRONT + 1, rim ? edge : white);
            set(u, y, FRONT + 2, rim ? edge : white);
            if (y == LOW + 41 && Math.abs(u) < 19) set(u, y + 1, FRONT + 1, Vox.SNOW, Form.layer(1 + pick(3, u, y, 1)));
            if (y == LOW + 27 && u % 3 == 0 && Math.abs(u) > 8) set(u, y - 1, FRONT + 2, Vox.ICICLE, Form.FULL);
        }
        // his own rooms are behind the face of it
        for (int u = -12; u <= 12; u += 6) {
            box(u - 1, LOW + 31, FRONT + 2, u + 1, LOW + 36, FRONT + 2, AIR, Form.FULL);
            box(u - 1, LOW + 31, FRONT + 1, u + 1, LOW + 36, FRONT + 1, Vox.PANE_LIT, Form.FULL);
            box(u, LOW + 31, FRONT + 2, u, LOW + 36, FRONT + 2, Vox.PALE_TRIM, Form.POST);
            box(u - 1, LOW + 34, FRONT + 2, u + 1, LOW + 34, FRONT + 2, Vox.PALE_TRIM, Form.BEAM_X);
        }
        clear(-4, LOW, LS + 1, 4, LOW + 13, FRONT + 2);
        for (int s = -1; s <= 1; s += 2) box(s * 5, LOW, FRONT - 2, s * 5, LOW + 15, FRONT - 1, edge);
        arch(-4, LOW, LS + 1, 4, FRONT + 1, 16, true, edge, true);
        box(-4, LOW - 1, LS, 4, LOW - 1, FRONT + 3, SLABS);
        // the black field it stands on is walled in courses, with a few windows and a walk along the foot of the head
        for (int s = -1; s <= 1; s += 2) {
            box(s * 23, LOW, FRONT, s * 24, LOW + 44, FRONT + 1, TRIM);
            for (int y = LOW + 6; y < LOW + 27; y += 7) {
                box(s * 8, y + 5, FRONT, s * 22, y + 5, FRONT, TRIM, Form.SLAB_TOP);
                for (int u = 10; u <= 20; u += 10) {
                    box(s * u, y, FRONT - 1, s * (u + 1), y + 2, FRONT - 1, Vox.PANE_LIT, Form.FULL);
                    box(s * u, y - 1, FRONT, s * (u + 1), y - 1, FRONT, TRIM, Form.SLAB_TOP);
                }
            }
            for (int y = LOW + 9; y < LOW + 26; y += 14) {
                set(s * 9, y, FRONT, Vox.IRON, Form.STAIR_N);
                set(s * 9, y, FRONT + 1, Vox.IRON, Form.CAULDRON);
                set(s * 9, y + 1, FRONT + 1, Vox.EMBERS, Form.LAYER2);
                fire(s * 9 + .5, y + 1.2, FRONT + 1.5, .9);
            }
            cloth(s * 15, LOW + 25, FRONT + 1, N, 20, 5);
            // the fire the hammer stands in
            for (int u = 8; u <= 21; u++) {
                set(s * u, LOW - 1, FRONT + 1, Vox.MOLTEN);
                set(s * u, LOW - 1, FRONT + 2, Vox.MOLTEN);
                set(s * u, LOW, FRONT + 1, Vox.COAL, Form.layer(2 + pick(3, u, s, 4)));
                set(s * u, LOW, FRONT + 2, Vox.EMBERS, Form.layer(2 + pick(3, u, s, 5)));
                set(s * u, LOW, FRONT + 3, TRIM, Form.SLAB);
                if (u % 3 == 0) fire(s * u + .5, LOW + .5, FRONT + 2, 1.2);
            }
            set(s * 22, LOW, FRONT + 2, TRIM);
            set(s * 22, LOW, FRONT + 1, TRIM);
            set(s * 22, LOW, FRONT + 3, TRIM);
        }
    }

    /** The way in: the grating it can be shut with, and the little room of the one who keeps it. */
    private void porch() {
        for (int u = -4; u <= 4; u++) for (int y = LOW + 10; y < LOW + 15; y++) if (empty(u, y, LS + 4)) set(u, y, LS + 4, Vox.BARS, Form.PANE_X);
        for (int u = -3; u <= 3; u += 2) add(u, LOW + 9, LS + 4, Vox.IRON, Form.ROD);
        for (int s = -1; s <= 1; s += 2) torch(s * 4, LOW + 4, LS + 7, s < 0 ? W : E);
        int y = LOW;
        clear(5, y, LS + 2, 11, y + 4, LS + 6);
        box(5, y - 1, LS + 2, 11, y - 1, LS + 6, Mix.PLANK_DARK);
        box(5, y, LS + 2, 5, y + 4, LS + 3, TRIM);
        box(5, y + 4, LS + 2, 5, y + 4, LS + 6, TRIM);
        bed(11, y, LS + 2, E, Vox.CLOTH_BLACK);
        table(8, y, LS + 6, 10, LS + 6);
        set(8, y + 1, LS + 6, Vox.BOOKS, Form.LAYER2);
        candles(10, y + 1, LS + 6);
        set(9, y, LS + 5, Vox.PLANK_DARK, Form.STOOL);
        set(7, y, LS + 2, Vox.CRATE);
        set(7, y + 1, LS + 2, Vox.BRICK, Form.JUG);
        box(11, y + 2, LS + 4, 11, y + 3, LS + 6, Vox.BOOKS, Form.WALL_E);
        lantern(8, y + 3, LS + 4);
        spot("bed runa", 9, y, LS + 3, W);
    }

    /** Whoever had no room in the halls has cut one into the mountain: windows, and here and there a balcony with something hung out to freeze. */
    private void cliff() {
        int n = 0;
        for (int s = -1; s <= 1; s += 2) for (int r = 0; r < 5; r++) for (int i = 0; i < 4; i++) {
            int u = s * (28 + i * 5 + pick(3, i, r, s + 5)), y = LOW + 7 + r * 7 + pick(3, i, r, s + 9);
            if (luck(u, y, 77) < .2) continue;
            int w = 176, z = 0;
            while (w > 146 && !(solid(u, y, w) && solid(u + 1, y, w) && solid(u, y + 2, w) && solid(u + 1, y + 2, w) && solid(u, y, w - 1))) w--;
            if (w <= 147 || get(u, y, w) == Vox.PINE_BARK) continue;
            box(u - 1, y - 1, w - 1, u + 2, y + 3, w, TRIM);
            box(u, y, w, u + 1, y + 2, w, AIR, Form.FULL);
            box(u, y, w - 1, u + 1, y + 2, w - 1, Vox.PANE_LIT, Form.FULL);
            box(u - 1, y + 3, w + 1, u + 2, y + 3, w + 1, TRIM, Form.SLAB);
            if (++n % 3 != 0) continue;
            for (int a = -1; a <= 2; a++) for (int b = 1; b <= 2; b++) {
                set(u + a, y - 1, w + b, Vox.PLANK_OLD, Form.SLAB_TOP);
                clear(u + a, y, w + b, u + a, y + 2, w + b);
            }
            for (int a = -1; a <= 2; a += 3) {
                set(u + a, y - 2, w + 1, Vox.TIMBER_LIE, Form.STAIR_N);
                set(u + a, y, w + 1, Vox.PLANK_OLD, Form.RAIL_Z);
            }
            for (int a = -1; a <= 2; a++) {
                set(u + a, y, w + 2, Vox.PLANK_OLD, Form.RAIL_X);
                if (a % 2 == 0) add(u + a, y + 1, w + 2, Vox.SNOW, Form.LAYER1);
            }
            if (n % 2 == 0) set(u, y, w + 1, Vox.BARREL, Form.THICK);
            box(u, y + 3, w + 1, u + 1, y + 3, w + 2, Vox.PLANK_OLD, Form.SLAB);
        }
    }

    /** Before the gate one waits until one is let in. The snow is swept as far as the first lamp, and there are two lines worn into the stone by knees. */
    private void yard() {
        int y = LOW - 1;
        for (int w = FRONT + 2; w <= FRONT + 24; w++) for (int u = -6; u <= 6; u++) {
            int g = ground(u, w);
            if (Math.abs(g - y) > 1 || Math.abs(u) + pick(3, u, 1, w) > 7) continue;
            set(u, g, w, SLABS);
            if (empty(u, g + 1, w) && Math.abs(u) > 3 && luck(u, 2, w) < .4) set(u, g + 1, w, Vox.SNOW, Form.LAYER1);
            if (Math.abs(u) == 2 && w % 2 == 0 && w > FRONT + 5) set(u, g, w, Vox.FORGE_TRIM, Form.LAYER7);
        }
        // his finger bones, with a basket on each
        for (int w = FRONT + 7; w <= FRONT + 23; w += 8) for (int s = -1; s <= 1; s += 2) {
            int u = s * 7, g = ground(u, w);
            if (g < y - 2 || g > y + 1) continue;
            box(u - 1, g + 1, w - 1, u + 1, g + 1, w + 1, TRIM, Form.SLAB);
            for (int h = 1; h < 7; h++) set(u, g + h, w, Vox.BONE, h == 1 || h == 6 ? Form.FULL : h == 2 || h == 5 ? Form.THICK : Form.PILLAR);
            set(u, g + 7, w, Vox.IRON, Form.CAULDRON);
            set(u, g + 8, w, Vox.EMBERS, Form.LAYER2);
            fire(u + .5, g + 8.2, w + .5, 1);
        }
        // firewood for three hundred, and what it came on
        for (int u = 11; u <= 19; u++) for (int w = FRONT + 8; w <= FRONT + 9; w++) {
            int g = ground(u, w), high = 2 + (u % 4 == 0 ? 0 : 1);
            if (Math.abs(g - y) > 1) continue;
            for (int h = 1; h <= high; h++) set(u, g + h, w, Vox.FALLEN_Z);
            set(u, g + high + 1, w, Vox.SNOW, Form.layer(1 + pick(2, u, 3, w)));
        }
        if (Math.abs(ground(-14, FRONT + 11) - y) < 2) cart(-14, ground(-14, FRONT + 11) + 1, FRONT + 10, E, Vox.COAL);
        if (Math.abs(ground(14, FRONT + 15) - y) < 2) cart(15, ground(14, FRONT + 15) + 1, FRONT + 15, S, Vox.OAK_WOOD);
        for (int u = -18; u <= -10; u++) for (int w = FRONT + 5; w <= FRONT + 7; w++) {
            double d = Math.abs(u + 14) / 4.6 + Math.abs(w - FRONT - 6) * .3;
            int g = ground(u, w);
            if (d < 1 && Math.abs(g - y) < 2 && empty(u, g + 1, w)) set(u, g + 1, w, Vox.COAL, Form.layer(1 + (int) ((1 - d) * 7)));
        }
    }

    /** What three hundred people burn comes out at the top, and one sees it from the other end of the valley. */
    private void stacks() {
        mark("smoke", .5, HIGH + 40, 92.5, S, 3);
        for (int[] p : new int[][]{{38, 126, 7}, {39, 134, 5}, {38, 142, 8}, {-24, 132, 5}, {14, 124, 6}, {-10, 142, 7}, {27, 110, 5}, {-34, 118, 4}}) {
            int g = ground(p[0], p[1]);
            box(p[0] - 1, g - 1, p[1] - 1, p[0] + 1, g + p[2], p[1] + 1, STONE);
            box(p[0] - 1, g + p[2] + 1, p[1] - 1, p[0] + 1, g + p[2] + 1, p[1] + 1, TRIM, Form.SLAB);
            mark("smoke", p[0] + .5, g + p[2] + 2, p[1] + .5, S, 1.6);
        }
    }
}
