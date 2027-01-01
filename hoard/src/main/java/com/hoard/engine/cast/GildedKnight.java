package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** His face came off in the heat, and he carries it in front of him on his shield. What he has instead is cracked from top to bottom, and it is bright in there. Never in a hurry. */
public final class GildedKnight extends Gilded {
    public GildedKnight() {
        super("gilded knight");
        uniform(wine, 9, true);
        headBone.box(-4, 0, -4, 8, 8, 8, soot).over(-4, 5, -4, 8, 3, 8, .4, poured(lacquer).side(Paint.DOWN, NOTHING));
        // Long, smooth and shut. The gold of it has run off the chin.
        Coat shut = gold.ink("sk", EMBER, INK);
        headBone.box(-3.5, -1.5, -5.4, 7, 10, 1, shut.on(Paint.NORTH, 0, 0, "444k444", "...k...", "..kk...", "..s....", "11s..11", "kks..kk", "..kk...", "...k...", "...k...", "222k222"));
        headBone.box(-2.5, -3.5, -5.3, 1, 2, 1, gold).box(.5, -4.5, -5.3, 1, 3, 1, gold.shade(1)).box(2.5, -2.5, -5.3, 1, 1, 1, gold.shade(-1));
        // Half a sun, over the shoulder with the shield. The other half was in the way of the sword.
        String[] half = sun(12, 4.6, 4.6, 6.2, -3, 12, 11.5, 12, 11, 12, 9, 9, 9, 11, 11.5);
        for (int i = 0; i < half.length; i++) half[i] = half[i].substring(11);
        headBone.front(-12, 1, 1.6, 1, gold.ink("k", WINE[2]), half);
        sword("handR", 17, Coat.plate(Coat.ramp(0x6E4C46)).ink("e", 0xF0D2A0), gold, Coat.leather(WINE), false);
        Model.Bone d = model.get("handL").bone("shield", 0, 0, 0);
        // Round and black with a rim of gold, and on it, asleep, the face.
        d.front(-6, -6, -2.5, 1, lacquer.ink("gh", GOLD[4], GOLD[5]), "    hhhh    ", "  hh1111hh  ", " h11111111h ", " h11111111h ", "h1111111111h", "h1111111111h", "g1111111111g", "g1111111111g", " g11111111g ", " g11111111g ", "  gg1111gg  ", "    gggg    ");
        d.front(-3.5, -4.5, -3.3, 1, gold.ink("k", INK), " 44444 ", "4444444", ".......", "1kk.kk1", ".......", ".......", ".......", " .kkk. ", " 22222 ").box(-.5, -1, -4, 1, 3, 1, gold.shade(1));
        d.box(-2.5, -6.2, -3.2, 1, 2, 1, gold).box(1.5, -7.2, -3.2, 1, 3, 1, gold.shade(-1)).box(-3, -.5, -1.6, 6, 1, 1, Coat.leather(DARK));
        ready();
        legs(4, 2);
        readyTurn = -24;
        limbs.get(footL).readyFront = 3.5f;
        limbs.get(footR).readyFront = -3;
        limbs.get(footR).readyOut = 1.4f;
        limbs.get(footL).readyOut = .5f;
        arms(hand(6.6, -2, -1.5, 0, -44, 0), hand(6.5, 6, -4, 16, 58, 0), hand(7, 2, -1, 0, 30, 0), hand(-6.8, -1, -1, 60, 0, 0), hand(-4, 5, -7.5, 24, 0, 0), hand(-6, 4, -6, 30, 0, 0));
        dressed(9);
        size = new Size(.75, 2.05, 1.7).part("head", -4.5, 0, -5, 9, 9, 9, 1.6).part("chest", -5, 0, -3.5, 10, 11, 6.5, 1).part("hip", -4.5, -13, -3, 9, 15, 6, .8);
        // Down from the shoulder, the shield never moving.
        climb();
        act(new Act("cut", .55, .69, 1.15, 2.6, 90).going(.35, .64, 1.4))
                .key(.22, "chest 4 -20 -3 | hip 0 -10 0 | hip+ .5 -.6 1.4 | head -4 20 0 | handR@ 7.5 12 1 -10 92 -20 | handL@ -3.5 6 -8 20 0 0")
                .key(.43, "chest 8 -30 -5 | hip 2 -14 0 | hip+ .8 -.8 2.2 | head -6 30 0 | handR@ 7 14.4 3 -4 124 -26 | handL@ -3 7 -8 24 0 0 | footL@ 0 .8 -1")
                .key(.57, 'i', "chest -8 20 4 | hip -5 10 0 | hip+ 0 -1.6 -2.6 | head 6 -18 0 | handR@ 2 6 -10 14 2 -40 | handL@ -7 5 -4 60 0 0 | footL@ 0 0 -11.4 | footR@ 0 0 0")
                .key(.69, 'o', "chest -12 40 7 | hip -6 18 0 | hip+ -.4 -2.2 -3 | head 9 -34 0 | handR@ -5.4 1 -6.6 72 -34 -50 | handL@ -8 5 0 80 0 0 | footR@ 0 0 -3 0 -24")
                .key(.9, 's', "chest -9 32 5 | hip -4 14 0 | hip+ -.3 -1.8 -2.2 | head 6 -28 0 | handR@ -5 1 -6 66 -34 -50 | handL@ -7 5 -3 60 0 0 | footR@ 0 0 -8.6 0 0");
        // And back the way it came, from under the shield.
        act(new Act("backcut", .5, .64, 1.1, 2.6, 100).going(.3, .58, 1.3))
                .key(.2, "chest -2 26 4 | hip 0 12 0 | hip+ -.6 -1.6 1 | head 2 -24 0 | handR@ -4.5 4 -6.4 84 -14 96 | handL@ -7 6 -4 50 0 0")
                .key(.38, "chest 0 38 5 | hip 0 18 0 | hip+ -1 -2 1.6 | head 2 -36 0 | handR@ -5.4 4.6 -5.6 104 -10 100 | handL@ -7.5 6 -2 60 0 0 | footL@ 0 .6 -1")
                .key(.52, 'i', "chest -2 -8 -3 | hip -2 -4 0 | hip+ .4 -1.4 -2 | head 2 6 0 | handR@ 4 7 -10 -4 8 84 | handL@ -5 5 -7 20 0 0 | footL@ 0 0 -9 | footR@ 0 0 0")
                .key(.64, 'o', "chest 5 -34 -6 | hip 1 -14 0 | hip+ 1 -1 -2 | head -3 30 0 | handR@ 10 10 -2.4 -78 30 80 | handL@ -3 5 -8 10 0 0 | footR@ 0 0 -2 0 -20")
                .key(.86, 's', "chest 4 -30 -4 | hip 1 -12 0 | hip+ .8 -1 -1.6 | head -2 26 0 | handR@ 9.6 8 -2.4 -66 30 60 | footR@ 0 0 -8 0 0");
        // Over the rim of the shield, and through whatever is held up before it: so he shows it for a good while first.
        act(new Act("thrust", .86, .99, 1.56, 3.5, 22).going(.66, .93, 2.2))
                .key(.34, "chest 2 -34 0 | hip 0 -16 0 | hip+ .5 -1.8 2.2 | head -2 32 0 | handR@ 7 9 3 34 2 60 | handL@ -3 6 -8 30 0 0")
                .key(.66, "chest 2 -44 0 | hip 0 -20 0 | hip+ .8 -2.6 3.4 | head -2 42 0 | handR@ 7 9.4 5.4 42 2 80 | handL@ -3 6.4 -8 36 0 0 | footL@ 0 1 -2")
                .key(.87, 'i', "chest -10 22 0 | hip -7 12 0 | hip+ 0 -3.2 -4.8 | head 11 -20 0 | handR@ 2 9 -10.4 -30 2 90 | handL@ -8 5 0 70 0 0 | footL@ 0 0 -25 | footR@ 0 0 -3 0 -30")
                .key(.99, 'o', "chest -12 26 0 | hip -7 14 0 | hip+ 0 -3.6 -5.4 | head 12 -24 0 | handR@ 1.6 9 -10.8 -36 1 90 | footR@ 0 0 -10 0 -30")
                .key(1.23, 's', "chest -8 14 0 | hip -5 8 0 | hip+ 0 -2.8 -3 | head 8 -12 0 | handR@ 4 6 -8 -14 10 40 | handL@ -5 5 -6 40 0 0 | footR@ 0 0 -19 0 0 | footL@ 0 0 -25");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = m.guard * (1 - s.rooted);
        if (k <= 0) return;
        // Down behind it: only the crack over the rim, and the other face looking at you from the front of it.
        move(p, hip, 0, -2 * k, .6 * k);
        turn(p, chest, -4 * k, -14 * k, 0);
        turn(p, head, 4 * k, 10 * k, 0);
        aim(s, handL, UP, k, 34, 0, 0);
        aim(s, handR, BACK, k, 20, 30, 0);
    }

    private static final float[] UP = {-1.5f, 8, -9}, BACK = {7.5f, 7, 1};
}
