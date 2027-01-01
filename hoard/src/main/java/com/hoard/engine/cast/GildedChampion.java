package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Vesper's own. He has the whole sun behind his head, in gold, and a sword as long as you are. He salutes first. */
public final class GildedChampion extends Gilded {
    public GildedChampion() {
        super("gilded champion");
        walkStride = 1.8f;
        runStride = 3.3f;
        walkLift = 2.6f;
        runSpeed = 5;
        double k = 1.25;
        joints(16.5, 3.2, 3.5, 7.6, 11, 6.6, 6.6, 14.5, -.6);
        hipBone.box(-5, -2, -3, 10, 6, 6, cream.shade(-1));
        hipBone.over(-5, 1, -3, 10, 3, 6, .7, wine.band(0, 1, gold).band(2, 1, gold)).box(-2, .4, -5, 4, 4, 1, gold.shade(1)).box(-1, 1.4, -5.4, 2, 2, 1, Coat.glow(SUN & 0xFFFFFF, 90));
        both("leg", b -> b.box(-2, -7, -2, 4, 7, 4, lacquer).over(-2, -4.5, -2, 4, 4, 4, .5, gold));
        both("shin", b -> b.box(-2, -6.5, -2, 4, 8, 4, lacquer).over(-2, -6, -2, 4, 6, 4, .5, gold.band(0, 1, lacquer).on(Paint.NORTH, 1, 1, "55", "55", "55", "55")).box(-2, -1, -3.4, 4, 4, 1, gold.shade(1)));
        both("foot", b -> b.box(-2.5, -1.5, -5, 5, 3, 8, gold.shade(-1).on(Paint.UP, 0, 0, "11111", ".....", "11111")).box(-1.5, -1.5, -6, 3, 2, 1, gold));
        skirts(cream.bottom(2, gold).ink("w", WINE[3]).on(Paint.NORTH, 1, 3, ".w..ww..w.", ".w..ww..w.", ".w..ww..w.", ".w..ww..w.", "....ww....", "....ww....", "....ww...."), 12, 7, 12);
        tassets(gold.band(5, 1, lacquer), 5, 6);
        chestBone.box(-6, 0, -3.5, 12, 13, 7, lacquer);
        chestBone.over(-6, 4, -3.5, 12, 9, 7, .7, gold.on(Paint.NORTH, 0, 0, "4....55....4", "...55..55...", "..5......5..", "..5......5..", "..5......5..", "...55..55...", ".....55.....", "1....11....1"));
        chestBone.box(-2, 6.4, -5, 4, 4, 1, gold.shade(1)).box(-1, 7.4, -5.4, 2, 2, 1, Coat.glow(SUN & 0xFFFFFF, 120));
        chestBone.box(-6, 2, -4, 12, 1, 8, gold.shade(-1)).box(-5.5, 0, -3.8, 11, 1, 7, gold.shade(-1));
        chestBone.over(-6.5, 12, -4.5, 13, 2, 9, .4, gold.ink("r", WINE[4]).on(Paint.NORTH, 1, 0, "r..r.rr.r..r"));
        // Shoulders like the sun coming up over a wall.
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone a = model.get(i > 0 ? "armR" : "armL");
            a.box(-3.5, -.6, -4, 8, 4, 8, 0, 0, i * -12, gold.band(3, 1, lacquer)).box(-2.6, -2.6, -3.4, 7, 3, 7, 0, 0, i * -8, gold.shade(-1).band(2, 1, lacquer));
            a.front(-3.5, 3, -.5, 1, gold.shade(1), i > 0 ? new String[]{"   .    ", " . .  . ", " .... . ", "........"} : new String[]{"    .   ", " .  . . ", " . .... ", "........"});
        }
        both("arm", b -> b.box(-2, -6.6, -2, 4, 7, 4, lacquer));
        both("fore", b -> b.box(-2, -6, -2, 4, 7, 4, lacquer).over(-2, -5.5, -2, 4, 5, 4, .5, gold.band(1, 1, lacquer).band(4, 1, gold.shade(1))));
        both("hand", b -> b.box(-2, -2, -2, 4, 4, 4, gold.shade(-1).on(Paint.NORTH, 0, 0, "5555", "1.1.", "1.1.")));
        cloak(wine.ink("g", GOLD[4]).on(Paint.SOUTH, 0, 0, "g..g..g..g..g"), 13, 12.5, 4.4, 8, 3);
        Coat face = gold.ink("elk", 0xF0FFB648, GOLD[1], 0x2A1410);
        headBone.box(-4, 0, -4, 8, 9, 8, wine).over(-4, 5, -4, 8, 4, 8, .5, gold.side(Paint.DOWN, NOTHING).on(Paint.NORTH, 0, 1, "", "1.1..1.1"));
        headBone.box(-4, .4, -5, 8, 8, 1, face.on(Paint.NORTH, 0, 0, "5......5", "1......1", ".kkl.kk.", ".ek55ke.", ".55..55.", "5..55..5", "..lkkl..", "..5555.."));
        headBone.box(-.5, 2.8, -5.8, 1, 4, 1, gold.shade(1)).box(-2, -1.6, -4.8, 4, 2, 2, gold.shade(-1)).box(-1, -3.4, -4.6, 2, 2, 1, gold);
        headBone.front(-11, -1, 2, 1, gold.ink("w", WINE[3]).ink("s", 0xC0FFB648),
                "          ..          ",
                "    .     ..     .    ",
                "    ..    ..    ..    ",
                "     ..  ....  ..     ",
                " .   ............   . ",
                " ..  ............  .. ",
                "  ..................  ",
                "   .....ssssss.....   ",
                "    ...ssssssss...    ",
                "   ...ssssssssss...   ",
                "......ssssssssss......",
                "......ssssssssss......",
                "   ...ssssssssss...   ",
                "    ...ssssssss...    ",
                "   .....ssssss.....   ",
                "  ....          ....  ",
                " ..  .          .  .. ",
                " .                  . ");
        greatsword(31, 5, Coat.plate(Coat.ramp(0xC2B8A4)).ink("e", 0xF4E6C0), gold, Coat.leather(WINE));
        Model.Bone blade = model.get("bladeR");
        blade.box(-.8, -.5, -28, 2, 1, 22, Coat.glow(SUN & 0xFFFFFF, 130)).box(-1.2, -.5, -28, 2, 1, 22, Coat.glow(SUN & 0xFFFFFF, 130));
        model.mark("eyes", headBone, 0, 5, -5).mark("mouth", headBone, 0, 1.5, -5).mark("sun", headBone, 0, 7, 2).mark("weak", chestBone, 0, 8.4, -5.4);
        ready();
        legs(5, 3);
        stance(k, 6);
        hangSkirts(12);
        hangCloak(8);
        behind(.03, "head");
        size = new Size(1, 2.6, 2.2).part("head", -5, -1, -6, 10, 10, 9, 1.6).part("chest", -6.7, 0, -5, 13.4, 14, 9.5, 1).part("hip", -5.7, -16, -4, 11.4, 20, 8, .8);
        cut("cut", 1, k);
        cut("backcut", -1, k);
        thrust(.72, 1.5, 4.4, k, 1.7);
        plunge(1, 2.1, 3, k, 4.5, 2.2, 42);
        roar(k);
        ended(k);
        // Twice round, with the ground passing under him.
        act(new Act("spin", .95, 1.65, 2.45, 3, 360).going(.9, 1.6, 1.4)).big(k)
                .key(.38, "chest 2 -40 0 | hip 0 -18 0 | hip+ .8 -2 2 | head 0 36 0 | handR@ 7 6 0 -40 6 70")
                .key(.82, "chest 4 -62 0 | hip 0 -30 0 | hip+ 1 -3 3 | head 0 50 0 | handR@ 6.5 6.5 2 -70 4 84 | footL@ 0 1 -2")
                .key(.95, 'i', "hip 0 10 0 | chest 0 -10 4 | hip+ 0 -2.4 -1 | head 0 0 0 | handR@ 6 6 -8.6 -34 0 90 | footL@ 0 0 -4 | footR@ 0 1 -1")
                .key(1.3, 'l', "hip 0 370 0 | chest -4 0 6 | hip+ 0 -1.6 -1 | footL@ -1 1 -18 360 0 | footR@ 1 1 -18 360 0")
                .key(1.65, 'l', "hip 0 730 0 | chest -4 14 4 | hip+ 0 -2 -1 | handR@ 4 6 -9 -10 0 90 | footL@ 0 0 -38 720 0 | footR@ 0 0 -36 720 0")
                .key(1.83, 'o', "hip 0 748 0 | chest -4 56 8 | hip+ -1 -3 -2 | head 2 -46 0 | handR@ -4 6 -8.4 78 0 92 | footR@ 0 0 -36 720 -20")
                .key(2.15, 's', "hip 0 742 0 | chest -4 50 6 | hip+ -1 -2.6 -1 | head 2 -40 0 | handR@ -4 5 -8 70 -10 80 | footR@ 0 0 -38 720 0")
                .key(2.45, 's', "hip 0 720 0 | chest 0 0 0 | hip+ 0 0 0 | head 0 0 0 | footL@ 0 0 -38.4 720 0 | footR@ 0 0 -38.4 720 0");
    }

    /** From the right shoulder down across (side 1), or back up from the left hip (side -1). */
    private void cut(String name, int side, double k) {
        if (side > 0)
            act(new Act(name, .62, .78, 1.35, 3.3, 110).going(.48, .72, .8)).big(k)
                    .key(.25, "chest 5 -26 -3 | hip 0 -12 0 | hip+ .5 -1 1.8 | head -4 24 0 | handR@ 6.5 11 -3 -10 84 -24")
                    .key(.48, "chest 10 -40 -5 | hip 2 -18 0 | hip+ .8 -1.2 2.8 | head -8 38 0 | handR@ 6.5 13.5 -.5 -14 118 -34 | footL@ 0 1.4 -1")
                    .key(.64, 'i', "chest -8 12 4 | hip -5 8 0 | hip+ 0 -2 -3 | head 7 -10 0 | handR@ 2.4 6 -10 10 0 -44 | footL@ 0 0 -15 | footR@ 0 0 0")
                    .key(.78, 'o', "chest -12 44 7 | hip -6 22 0 | hip+ -.6 -2.8 -3.6 | head 9 -38 0 | handR@ -3.6 2.4 -8 66 -30 -54 | footR@ 0 0 -3 0 -24")
                    .key(1.06, 's', "chest -10 38 6 | hip -5 18 0 | hip+ -.5 -2.4 -2.4 | head 7 -34 0 | handR@ -3.4 2 -7.6 60 -30 -50 | footR@ 0 0 -11.6 0 0");
        else
            act(new Act(name, .55, .72, 1.3, 3.3, 120).going(.42, .66, .6)).big(k)
                    .key(.22, "chest -4 34 4 | hip -2 16 0 | hip+ -.6 -2 1 | head 3 -32 0 | handR@ -3 3 -8 72 -20 100")
                    .key(.42, "chest -4 48 5 | hip -2 24 0 | hip+ -1 -2.8 1.6 | head 3 -44 0 | handR@ -4 3 -7.4 92 -18 104 | footL@ 0 .8 -1")
                    .key(.57, 'i', "chest 0 -6 -3 | hip -2 -2 0 | hip+ .4 -1.6 -2.4 | head 1 4 0 | handR@ 4 7 -9.4 -4 6 80 | footL@ 0 0 -10 | footR@ 0 0 0")
                    .key(.72, 'o', "chest 9 -42 -6 | hip 2 -18 0 | hip+ 1 -.6 -2.4 | head -6 38 0 | handR@ 7 11 -3 -70 42 76 | footR@ 0 0 -2 0 -20")
                    .key(1, 's', "chest 6 -36 -4 | hip 1 -14 0 | hip+ .8 -.8 -1.8 | head -4 32 0 | handR@ 7 10 -3 -60 40 60 | footR@ 0 0 -9.6 0 0");
    }
}
