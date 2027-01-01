package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Light;
import com.hoard.engine.land.Places;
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
        posts();
        furnace();
        channels();
        passage();
        lower();
        gate();
        marks();
    }

    private void marks() {
        mark("lair kiln", .5, HIGH, 88.5, S, 34);
        mark("seat hald", .5, HIGH, 88.5, S, 20);
        mark("furnace", .5, HIGH, HN + .5, S, 7);
        mark("pit kiln", .5, HIGH, HN + 10.5, S, 7);
        mark("den kiln", .5, PIT, 42.5, S, 11);
        mark("sight forge", .5, HIGH, HS - .5, N, 0);
        spot("door high", 0, HIGH, HS + 3, S);
        spot("door forge", 0, LOW, FRONT, S);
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
        }
        // the backbone is the ridge beam
        for (int w = HN; w <= HS; w++) {
            lump(0, HIGH + 32.4, w, 1.3, 1.3, .9, BONES);
            if ((w - HN) % 4 == 0) {
                lump(0, HIGH + 32.4, w, 2.4, 2.2, 1.3, BONES);
                for (int h = 0; h < 2; h++) set(0, HIGH + 29 - h, w, Vox.BONE, h == 0 ? Form.THICK : Form.PILLAR);
                box(-4, HIGH + 32, w, 4, HIGH + 32, w, BONES);
            }
        }
    }

    /** Four posts of iron in the floor that the chains go over, and farther out the four bollards they are made fast to. What they hold is underneath. */
    private void posts() {
        int n = 0;
        for (int b = -1; b <= 1; b += 2) for (int a = -1; a <= 1; a += 2) {
            int u = a < 0 ? -9 : 8, w = b < 0 ? 81 : 94, f = a < 0 ? -17 : 16, g = b < 0 ? 78 : 97;
            box(u, HIGH, w, u + 1, HIGH + 4, w + 1, IRON);
            box(f, HIGH, g, f + 1, HIGH + 2, g + 1, IRON);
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
        for (int w = 86; w <= 98; w++) for (int u = -6; u <= 6; u++) {
            double d = dist(u, w - 92);
            if (d > 6.3) continue;
            for (int y = HIGH + 20; y < 255; y++) set(u, y, w, d > 5.3 && y > HIGH + 35 ? STONE : Mix.of(AIR));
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
        for (int i = 0; i < 6; i++) for (int k = -1; k <= 1; k++) set(k, LOW + i, LN + 5 - i, Vox.MOLTEN, Form.STAIR_N);
    }

    private static int roof(int u) {
        int a = Math.abs(u);
        return a <= 11 ? 14 + (int) Math.round(Math.sqrt(1 - a * a / 150.0) * 4) : 12;
    }

    // ---- the gate

    private void gate() {
        box(-24, LOW - 2, LS + 1, 24, LOW + 45, FRONT - 2, STONE);
        box(-24, LOW - 1, FRONT - 1, 24, LOW + 45, FRONT - 1, STONE);
        // the arms of the house, forty high: the door is in the handle of the hammer
        Mix white = Mix.of(Vox.PALE_TRIM);
        box(-7, LOW, FRONT, 7, LOW + 25, FRONT, white);
        box(-18, LOW + 26, FRONT, 18, LOW + 38, FRONT, white);
        clear(-4, LOW, LS + 1, 4, LOW + 13, FRONT + 1);
        arch(-4, LOW, LS + 1, 4, FRONT, 15, true, white, true);
        box(-4, LOW - 1, LS, 4, LOW - 1, FRONT + 3, SLABS);
    }
}
