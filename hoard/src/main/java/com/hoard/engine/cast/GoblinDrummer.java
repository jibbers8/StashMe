package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Fat, painted, leaning back to see over himself, never once in a bad mood, crowned with somebody's antlers, beating a drum as big as itself with two thigh bones. While it plays the others lose their heads. */
public final class GoblinDrummer extends Goblin {
    public GoblinDrummer() {
        super("goblin drummer", OLIVE);
        restless = 2;
        hunch = -4;
        readyHunch = -8;
        runHunch = 4;
        runSpeed = 4;
        walkStride = .85f;
        runStride = 1.5f;
        sway = 1.8f;
        bob = 1.3f;
        Coat hide = Coat.leather(HIDE), dark = Coat.leather(DARK_HIDE), fur = Coat.fur(Coat.ramp(0x7A5238));
        int white = 0xD8D0B4, red = 0xB4342A;
        bottom(8.5, 9, 7, fur, skin.shade(-1), 2.6);
        loincloth(fur, 7, 4, 3.6);
        // Mostly belly, with a hand painted on it.
        trunk(11, 8, 8, skin.ink("wr", white, red).on(Paint.SOUTH, 3, 1, "w.w.w", "wwwww", ".www.", "..w.."));
        chestBone.box(-4.5, 0, -5, 9, 6, 2, skin);
        chestBone.over(-5.5, 6, -3.5, 11, 2, 7, .5, fur.torn(1));
        arms(6.6, 6.5, 4.5, 4.5, skin.ink("w", white).band(1, 1, Coat.flat(Coat.ramp(white))));
        for (int i = -1; i <= 1; i += 2) {
            model.get(i > 0 ? "armR" : "armL").over(-1, -4, -1, 2, 5, 2, .5, skin.band(2, 1, Coat.flat(Coat.ramp(white))));
            model.get(i > 0 ? "foreR" : "foreL").over(-1, -4, -1, 2, 2, 2, .5, fur);
        }
        // All cheeks, and eyes that are open further than they need to be.
        chin = 10;
        tusk = 1;
        scowl = -16;
        eyeRow = 1;
        eyeRows = 3;
        face = new String[]{"..5...5..", "1yy0.0yy1", "1yk0.0ky1", "1yy1.1yy1", "322...223", "5.1...1.5"};
        head(8, -1.5, 1, -18, 1);
        for (int i = -1; i <= 1; i += 2) headBone.side(i, "cheek", 4, .2, -6.4).joined().box(-1.5, -.5, -.6, 3, 3, 3, skin.shade(1).ink("p", Coat.ramp(0xA8705A)[3]).on(Paint.NORTH, 0, 1, ".p."));
        // Paint across the eyes, a string of teeth, a skull cap with antlers.
        headBone.over(-4.5, 1, -6, 9, 6, 8, .06, Coat.flat(Coat.ramp(white)).side(Paint.UP, (f, x, y, z, u, v, w, h) -> 0).side(Paint.DOWN, (f, x, y, z, u, v, w, h) -> 0)
                .side(Paint.SOUTH, (f, x, y, z, u, v, w, h) -> 0).flank(0, 0, "________", "________", "4444____", "444_____", "________", "________")
                .on(Paint.NORTH, 0, 0, "_________", "4__4_4__4", "4__4_4__4", "4__4_4__4", "_44___44_", "_________"));
        Coat antler = Coat.bone(Coat.ramp(0xA88C62));
        headBone.over(-4.5, 6, -5, 9, 2, 7, .4, fur.torn(1));
        headBone.box(-2, 7.5, -5.5, 4, 2, 5, Coat.bone(TOOTH).ink("k", 0x2A2018).on(Paint.NORTH, 0, 0, ".44.", "k..k"));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone horn = headBone.side(i, "antler", 3, 8, -2).joined().turned(-8, 0, 0);
            horn.box(-.5, -.5, -.5, 4, 1, 1, 0, 0, 18, antler).box(2.2, .5, -.5, 1, 6, 1, 0, 0, -14, antler).box(3.2, 4.5, -.5, 3, 1, 1, 0, 0, 40, antler).box(3.4, 2, -2.5, 1, 1, 3, 28, 0, 0, antler).box(.6, 1, -.5, 1, 3, 1, 0, 0, 12, antler);
            horn.box(5.4, 6, -.5, 1, 2, 1, 0, 0, -10, antler.shade(1));
        }
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone tassel = headBone.side(i, "tassel", 4.8, 6, -2).joined();
            tassel.box(-.5, -5, -.5, 1, 5, 1, Coat.flat(RUST)).box(-1, -7, -.5, 2, 2, 1, Coat.flat(Coat.ramp(0x3E4450)));
        }
        // The drum: a barrel with a hide laced over it, tipped so that he can get at it.
        Model.Bone drum = chestBone.bone("drum", 0, 1, -9).turned(28, 0, 0);
        Coat barrel = Coat.wood(Coat.ramp(0x9C4A2A)), lace = barrel.ink("wo", white, 0xC79A3E).on(Coat.ROUND, 0, 1, "wwwwwwwwwwww", "w.....w.....", ".w...w.w...w", "..w.w...w.w.", "...w.....w..", "wwwwwwwwwwww");
        drum.box(-6, -5, -5, 12, 8, 10, lace).box(-5, -5, -6, 10, 8, 12, barrel.band(1, 1, Coat.flat(Coat.ramp(white))).band(6, 1, Coat.flat(Coat.ramp(white))));
        Model.Bone top = drum.bone("skin", 0, 3, 0).joined();
        Coat hideTop = Coat.flat(Coat.ramp(0xCBB48A)).ink("rk", red, 0x6E4A2E).on(Paint.UP, 3, 4, "..rr..", ".r..r.", "r.rr.r", "r.rr.r", ".r..r.", "..rr..");
        top.box(-6.5, 0, -5.5, 13, 1, 11, Coat.leather(DARK_HIDE).side(Paint.UP, Coat.leather(DARK_HIDE))).box(-5.5, 0, -6.5, 11, 1, 13, dark);
        top.box(-5, .3, -5.5, 10, 1, 11, hideTop.on(Paint.UP, 2, 3, "..rr..", ".r..r.", "r.rr.r", "r.rr.r", ".r..r.", "..rr.."));
        chestBone.over(-5.5, 2, -4, 11, 1, 8, 1.1, 0, 0, 0, dark.open());
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone stick = model.get(i > 0 ? "handR" : "handL").bone("stick", 0, 0, 0);
            Coat bone = Coat.bone(TOOTH);
            stick.box(-.5, -.5, -8, 1, 1, 10, bone).box(-1, -1, -10, 2, 2, 3, bone.shade(1)).box(-1, -.5, 1.5, 2, 1, 1, bone);
        }
        model.mark("tip", model.get("stickR"), 0, 0, -10).mark("root", model.get("stickR"), 0, 0, -3).mark("drum", top, 0, 1.5, 0).mark("eyes", headBone, 0, 4, -7).mark("mouth", headBone, 0, 1, -7);
        ready();
        legs(4, 1);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1;
        arms(hand(8, 0, -6, -10, 20, 0), hand(9.4, 10.5, -3.5, -24, 72, 0), hand(8.5, 6, -3, 10, 50, 0));
        loose();
        dangle("tasselR", 0, -6, 0, 30, 3, 260, 60);
        dangle("tasselL", 0, -6, 0, 30, 3, 260, 60);
        behind(.04, "head");
        behind(.07, "antlerR", "antlerL");
        size = new Size(1, 1.65, 1.35).part("head", -4.5, 0, -7, 9, 9, 9, 1.8).part("chest", -5.5, 0, -5, 11, 8, 9, 1.1).part("hip", -4.5, -8, -3.5, 9, 10, 7, 1).part("drum", -6, -5, -6, 12, 9, 12, .3);

        // Four beats to the turn, and round again: it ends as it began.
        Clip c = act(new Act("drum", 9, 9, 1.2, 0, 0)).holds(.12, .12);
        for (int i = 0; i < 4; i++) {
            double t = i * .3;
            boolean r = i % 2 == 0;
            String down = "4 5.5 -10 26 -26 0", up = "8 13 -5 20 70 0", rest = "6 8 -8 24 20 0";
            String hr = r ? up : rest, hl = other(r ? rest : up);
            double lean = r ? 1 : -1;
            c.key(t + .12, 'o', "chest 9 " + lean * 10 + " " + lean * -7 + " | hip+ " + lean * 1.2 + " 1 0 | head 4 0 " + lean * 10 + " | handR@ " + hr + " | handL@ " + hl + " | jaw -6 0 0 | skin+ 0 0 0 | foot" + (r ? "L" : "R") + "@ 0 2.4 -1 0 12");
            c.key(t + .22, 'i', "chest -9 " + lean * -6 + " " + lean * 5 + " | hip+ " + lean * -.8 + " -1.6 0 | head -12 0 " + lean * -8 + " | " + (r ? "handR@ " + down : "handL@ " + other(down)) + " | jaw -22 0 0 | foot" + (r ? "L" : "R") + "@ 0 0 0 0 0");
            c.key(t + .235, 'l', "skin+ 0 -.7 0");
            c.key(t + .3, 'o', "chest 0 0 0 | hip+ 0 -.4 0 | head -2 0 0 | handR@ " + rest + " | handL@ " + other(rest) + " | skin+ 0 0 0 | jaw -10 0 0");
        }
        // Too late to run: both sticks at once.
        act(new Act("bonk", .55, .68, 1.2, 1.7, 80).going(.44, .64, .35))
                .key(.22, "chest 12 0 0 | hip+ 0 -.6 1.5 | head 0 0 0 | handR@ 7 14 1 -10 100 0 | handL@ -7 14 1 10 100 0")
                .key(.44, "chest 18 0 0 | hip 6 0 0 | hip+ 0 .6 2.4 | head -8 0 0 | handR@ 6 16 3 0 128 0 | handL@ -6 16 3 0 128 0 | footL@ 0 1 -1 | jaw -30 0 0")
                .key(.57, 'i', "chest -26 0 0 | hip -10 0 0 | hip+ 0 -1.6 -2 | head 26 0 0 | handR@ 3 6 -13 4 -14 0 | handL@ -3 6 -13 -4 -14 0 | footL@ 0 0 -7 | footR@ 0 0 0")
                .key(.68, 'o', "chest -32 0 0 | hip -10 0 0 | hip+ 0 -2 -2.4 | head 32 0 0 | handR@ 3.5 4.5 -13 6 -30 0 | handL@ -3.5 4.5 -13 -6 -30 0 | footR@ 0 0 -2")
                .key(.9, 's', "chest -26 0 0 | hip -8 0 0 | hip+ 0 -1.8 -1.6 | head 26 0 0 | handR@ 4 4.5 -12 6 -30 0 | handL@ -4 4.5 -12 -6 -30 0 | footR@ 0 0 -5.6");
    }

    /** The same for the other hand. */
    static String other(String hand) {
        String[] w = hand.split(" ");
        for (int i : new int[]{0, 3, 5}) if (i < w.length) w[i] = String.valueOf(-Double.parseDouble(w[i]));
        return String.join(" ", w);
    }

}
