package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;

/** Went up to the Cold Hearths for the copper and stayed for the quiet. Goes under the snow, and comes up where you are standing. */
public final class GoblinMiner extends Goblin {
    public GoblinMiner() {
        super("goblin miner", Coat.ramp(0x7C93A0, .75));
        Coat felt = Coat.cloth(Coat.ramp(0x5E6A3E)), fur = Coat.fur(Coat.ramp(0xC4B79C, .7)), hide = Coat.leather(HIDE), belt = Coat.leather(DARK_HIDE), rime = HollowArmour.RIME;
        bottom(7.5, 7, 5, felt.shade(-1), felt.shade(-1), 2.2);
        both("shin", fur);
        loincloth(hide, 5, 4, 2.5);
        hipBone.over(-3.5, 1, -2.5, 7, 1, 5, .4, belt.ink("g", 0xC79A3E).on(Paint.NORTH, 3, 0, "g"));
        trunk(8, 7, 6, felt);
        // A coat that was a sheep, inside out, with copper in the pockets.
        chestBone.over(-4, 0, -3, 8, 7, 6, .4, hide.on(Paint.NORTH, 3, 0, "__", "__", "__", "__", "__", "__", "__").side(Paint.DOWN, Human.NOTHING)).over(-4, 5, -3, 8, 2, 6, .9, fur).over(-4, -1, -3, 8, 1, 6, .8, fur);
        Model.Bone sack = chestBone.bone("sack", 0, 6, 3.4);
        sack.box(-3.5, -6, 0, 7, 7, 5, Coat.cloth(Coat.ramp(0x7A6A4E)).band(1, 1, belt)).box(-2.5, 1, 1, 2, 2, 2, 0, 20, 14, Coat.plate(Coat.ramp(0xC06A3A))).box(.4, .8, 1.4, 2, 3, 2, 14, 0, -12, Coat.plate(Coat.ramp(0x7FCBEA))).box(-1, 1, 2.6, 2, 2, 2, 30, 0, 10, Coat.rock(Coat.ramp(0x6A6A72)));
        arms(4.8, 6, 4, 4, hide);
        both("fore", fur);
        head(7, -1.8, 2, 14, 3);
        // An iron hat with two glow-worms in a jar on a bent nail, since nothing will burn up here, and flaps over the ears that do not reach.
        Coat iron = Coat.plate(IRON);
        headBone.over(-4.5, 5.6, -6, 9, 2, 8, .7, iron).over(-3.5, 7.8, -5, 7, 2, 6, .4, iron.shade(1)).box(-4, 9.4, -1, 4, 1, 3, rime).over(-5.4, 5.2, -6.8, 11, 1, 10, .1, iron.shade(-1));
        headBone.box(-1, 7.6, -7, 2, 1, 2, iron.shade(-1)).box(-.5, 8, -8, 1, 1, 2, iron.shade(-1)).box(-1, 5, -9, 2, 3, 2, Coat.glow(0xA8E070, 90));
        for (int i = -1; i <= 1; i += 2) headBone.side(i, "flap2", 4.8, 6, -.5).joined().box(-.4, -4, -1.5, 1, 4, 3, fur);
        // Icicles on the end of its nose.
        headBone.box(-1, -.8, -8.6, 1, 2, 1, Coat.plate(Coat.ramp(0xA8DCF0))).box(.4, 0, -8.4, 1, 1, 1, Coat.plate(Coat.ramp(0xA8DCF0)));
        Model.Bone k = model.get("handR").bone("pick", 0, 0, 0);
        k.box(-.5, -.5, -15, 1, 1, 20, Coat.shaft(Coat.ramp(0x7A5A3A))).box(-1, -1, -15, 2, 2, 3, belt);
        k.cut(-1, -8, -18, 2, iron.ink("e", 0xD8DDDC), "  44   ", " 4334  ", " 333   ", " 33    ", " 333   ", " 333   ", " 333   ", " 333   ", " 33    ", " 333   ", " 1333  ", "  133  ", "   e3  ", "    e  ");
        model.mark("tip", k, 0, -7, -14).mark("root", k, 0, -2, -15).mark("eyes", headBone, 0, 3.5, -7).mark("mouth", headBone, 0, 1, -7).mark("light", headBone, 0, 6.5, -8);
        ready();
        legs(4, 1);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 1.4f;
        limbs.get(footL).readyFront = 2.5f;
        limbs.get(footR).readyFront = -2;
        readyTurn = -16;
        arms(hand(5.4, 3, -4, 0, 80, 0), hand(5, 3.4, -6, 20, 50, 0), hand(5.6, 5, -2, 10, 90, 0), hand(-5.4, -1.5, -1, 0, -40, 0), hand(-4, 2, -6, 0, 20, 0), hand(-6, 1, 0, 0, 0, 0));
        twoHands("pickR", 0, 0, 3.4, 1);
        loose();
        dangle("sack", 0, -5, 0, 160, 9, 160, 16);
        dangle("flap2R", 0, -4, 0, 200, 9, 160, 40);
        dangle("flap2L", 0, -4, 0, 200, 9, 160, 40);
        behind(.03, "head");
        size = new Size(.75, 1.5, 1.2).part("head", -5, 0, -7, 10, 11, 10, 1.6).part("chest", -4.5, -1, -3.5, 9, 9, 7, 1).part("hip", -3.5, -7, -3, 7, 10, 6, .9);
        act(new Act("pick", .68, .8, 1.5, 2.4, 40).going(.54, .74, .7))
                .key(.24, "chest 10 -12 0 | hip+ 0 -1 2 | head -10 10 0 | handR@ 5 11 -4 0 100 0").key(.52, "chest 24 -10 0 | hip 8 0 0 | hip+ 0 .8 3.4 | head -20 10 0 | handR@ 4 15 2 0 160 0 | footL@ 0 3 -3 0 16 | jaw -20 0 0")
                .key(.69, 'i', "chest -30 4 0 | hip -12 0 0 | hip+ 0 -3 -3 | head 24 0 0 | handR@ 2 2 -10 0 6 0 | footL@ 0 0 -11.2 0 0 | footR@ 0 0 0 | jaw -40 0 0").key(.76, 'l', "chest -34 4 0 | hip+ 0 -4 -3.4 | handR@ 2 1 -10 0 -2 0")
                // It is stuck, and has to be pulled.
                .key(.98, 's', "chest -30 6 0 | hip+ 0 -3.4 -1 | handR@ 2 1.4 -9 0 0 0 | footR@ 0 0 -3").key(1.12, 'o', "chest -20 4 6 | hip+ 0 -3 2 | handR@ 2 2 -8 0 2 0 | head 18 0 -8 | jaw -10 0 0").key(1.24, 'o', "chest 4 -4 0 | hip+ 0 -1 2.6 | handR@ 4 6 -7 0 50 0 | head 0 0 0 | footR@ 0 0 -11.2");
        act(new Act("swing", .55, .72, 1.25, 2.5, 130).going(.42, .62, .4))
                .key(.4, "chest 4 -54 -6 | hip 0 -22 0 | hip+ 1 -1.4 2.4 | head -2 50 0 | handR@ 7 6 2 -80 10 90").key(.56, 'i', "chest -10 0 0 | hip -4 4 0 | hip+ 0 -2 -2 | head 8 0 0 | handR@ 3 4.4 -9 0 0 92 | footL@ 0 0 -6.4 | jaw -36 0 0").key(.72, 'o', "chest -8 56 8 | hip -2 28 0 | hip+ -1 -2 -2.4 | head 6 -48 0 | handR@ -5 5 -7 80 0 90 | footR@ 0 0 -2 0 -20").key(.92, 's', "chest -6 46 6 | head 4 -40 0 | footR@ 0 0 -6.4 0 0");
        // Three hard scratches and it is gone. Hide it once this ends.
        act(new Act("burrow", 9, 9, 1.05, 0, 0)).holds(.1, .02)
                .key(.18, 'o', "chest 10 0 0 | hip+ 0 1 0 | head -6 0 0 | handR@ 4 13 0 0 150 0").key(.3, 'i', "chest -50 0 0 | hip -16 0 0 | hip+ 0 -4 -1 | head 20 0 0 | handR@ 2 0 -9 0 -40 0").key(.42, 'o', "chest -34 0 0 | handR@ 4 6 -6 0 40 0 | hip+ 0 -3 0").key(.54, 'i', "chest -56 0 0 | hip -20 0 0 | hip+ 0 -7 -2 | handR@ 2 -1 -9 0 -50 0")
                .key(1.03, 'i', "chest -64 0 0 | hip -36 40 0 | hip+ 0 -34 -4 | head 30 0 0 | handR@ 1 0 -9 0 -70 0 | footR@ 0 -26 2 0 -60 | footL@ 0 -28 2 0 -60");
        // Up from under you, pick first.
        act(new Act("erupt", .3, .46, 1.2, 1.8, 360)).holds(.001, .3)
                .key(.001, 'l', "chest 16 0 0 | hip+ 0 -34 0 | head 14 0 0 | handR@ 2 15 -3 0 90 0 | footR@ 0 -30 0 0 -60 | footL@ 0 -30 0 0 -60 | jaw -40 0 0").key(.24, 'l', "hip+ 0 -26 0 | footR@ 0 -24 0 0 -60 | footL@ 0 -24 0 0 -60")
                .key(.42, 'o', "chest 20 0 0 | hip+ 0 9 0 | handR@ 2 16 -2 0 100 0 | footR@ 1 9 2 0 -50 | footL@ -1 11 -1 0 -40").key(.6, 'i', "chest -6 0 0 | hip+ 0 -4 0 | head 4 0 0 | handR@ 4 6 -7 0 40 0 | footR@ 1.4 0 0 0 0 | footL@ -1.4 0 0 0 0").key(.85, 's', "chest -4 0 0 | hip+ 0 -2 0 | jaw -10 0 0");
    }

    /** A cuff of fur round the end of it. */
    private void both(String bone, Coat fur) {
        for (String s : new String[]{"R", "L"}) model.get(bone + s).over(-1, bone.equals("shin") ? -2 : -3.4, -1, 2, 2, 2, .8, fur);
    }
}
