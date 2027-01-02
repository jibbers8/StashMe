package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.ramp;

/**
 * Dame Orla, as she was the last time she put all of it on. She stands on her right leg; the left is in irons at the knee and goes where it is
 * put. Bit 1 of {@link Motion#lost} is that she has taken off the half cloak and both hands are on the sword, bit 2 that the irons are off as well
 * and she carries the point low because that is where it goes by itself, bit 3 that she has it behind her, where nobody sees how long it is.
 */
public final class Orla extends Person {
    public static final int BOTH = 1, SPENT = 2, TAIL = 4;
    private static final double K = 1.08;
    private final int sword, cape, drape, rodL, rodL2;
    private final int two, free;

    public Orla() {
        super("orla", PALE);
        restless = .25f;
        hunch = 2;
        readyHunch = 4;
        runHunch = 9;
        knees = .2f;
        readyKnees = .9f;
        walkSpeed = 1.5f;
        runSpeed = 4;
        walkStride = 1.35f;
        runStride = 2.1f;
        walkLift = 1.5f;
        runLift = 2.4f;
        readyTurn = 42;
        int[] blue = ramp(0x2C4170), gold = ramp(0xC79A45), worn = ramp(0x8D939C);
        Coat plate = Coat.plate(worn), mail = Coat.mail(ramp(0x6C737D)), sur = cloth(blue), trim = Coat.flat(gold), brass = Coat.plate(ramp(0xB08A42)), strap = leather(ramp(0x6A4430)), iron = Coat.plate(ramp(0x555B66)), white = Coat.fur(ramp(0xDAD8D2, .7));
        shape(14.8, 8, 10, 5, 3, 1);
        // Mail to the knee; the right leg has its plate, and the left has two rods, a hinge and four straps.
        both("leg", b -> b.box(-1.5, -7, -1.5, 3, 8, 3, mail));
        both("shin", b -> b.box(-1.5, -7, -1.5, 3, 7, 3, strap.shade(-1)).over(-1.5, -7, -1.5, 3, 5, 3, .35, strap).over(-1.5, -2.6, -1.5, 3, 1, 3, .6, strap.shade(1)));
        both("foot", b -> b.box(-1.7, -1.5, -3.6, 3, 3, 5, strap).over(-1.7, -1.5, -3.6, 3, 1, 5, .2, strap.shade(-2)));
        model.get("legR").over(-1.5, -5.4, -2, 3, 5, 3, .4, plate).over(-1.5, -7.8, -2.2, 3, 3, 3, .55, plate.shade(1));
        model.get("shinR").over(-1.5, -6, -2, 3, 5, 3, .45, plate.on(Paint.NORTH, 1, 0, "5", "5", "4", "4", "3"));
        model.get("footR").over(-1.7, -.6, -3.8, 3, 2, 5, .3, plate.shade(-1));
        Model.Bone r1 = model.get("legL").bone("brace", 0, 0, 0).joined(), r2 = model.get("shinL").bone("brace2", 0, 0, 0).joined();
        for (int i = -1; i <= 1; i += 2) {
            r1.box(i > 0 ? 1.8 : -2.8, -6.6, -.5, 1, 6, 1, iron);
            r2.box(i > 0 ? 1.8 : -2.8, -6.6, -.5, 1, 7, 1, iron).box(i > 0 ? 2 : -3, -1, -1, 1, 2, 2, brass);
        }
        r1.over(-1.5, -1.8, -1.5, 3, 1, 3, .7, strap.ink("b", gold[4]).on(Paint.NORTH, 1, 0, "b")).over(-1.5, -5, -1.5, 3, 1, 3, .7, strap);
        r2.over(-1.5, -2.6, -1.5, 3, 1, 3, .7, strap.ink("b", gold[4]).on(Paint.NORTH, 1, 0, "b")).over(-1.5, -6, -1.5, 3, 1, 3, .7, strap);
        // The blue of the house, cut short so as not to get into anybody's way, and let down and taken up again a good many times.
        hipBone.box(-3.5, -2, -2.4, 7, 5, 5, mail);
        skirts(sur.bottom(1, trim).torn(1), 8, 6, 9);
        hipBone.over(-3.5, 1.4, -2.4, 7, 2, 5, .6, strap.ink("b", gold[5], gold[3]).on(Paint.NORTH, 2, 0, "bbb", "b.b")).box(3.6, -1.6, -1.2, 1, 4, 2, strap.shade(-1));
        chestBone.box(-4, 0, -2.5, 8, 10, 5, mail);
        chestBone.over(-4, -.4, -2.5, 8, 5, 5, .45, sur).over(-4, 3.4, -2.5, 8, 6, 5, .8, plate.ink("g", gold[4], gold[5], gold[2]).on(Paint.NORTH, 0, 0, "..5555..", ".5....5.", "..g..g..", "..gggg..", ".1....1.", "..1111.."));
        chestBone.over(-3, 9, -2.5, 6, 2, 5, .55, plate.shade(1)).box(-1.5, 9.5, -1.5, 3, 2, 3, skin.shade(-1));
        // All the plate there is time for is on the arm that is turned to whoever it is.
        Model.Bone pr = pad(1);
        pr.over(-2, -.6, -2.5, 4, 3, 5, .5, 0, 0, -9, plate.shade(1)).over(-1.4, -2, -2.5, 4, 2, 5, .35, 0, 0, -5, plate).over(-1, -3.2, -2, 3, 2, 4, .4, plate.shade(-1)).box(2.3, .6, -1, 1, 1, 2, brass);
        model.get("armR").box(-1.5, -6, -1.5, 3, 7, 3, mail).over(-1.5, -6.6, -1.5, 3, 2, 3, .6, plate.shade(1)).box(1.6, -6.4, -1, 1, 2, 2, plate);
        model.get("foreR").box(-1.5, -5, -1.5, 3, 6, 3, strap).over(-1.5, -5.4, -1.5, 3, 5, 3, .45, plate.band(3, 1, plate.shade(-2)));
        model.get("handR").box(-1.5, -1.5, -1.5, 3, 3, 3, strap.on(Paint.NORTH, 0, 0, "...", "1.1")).over(-1.5, -.4, -1.5, 3, 2, 3, .4, plate);
        model.get("armL").box(-1.5, -6, -1.5, 3, 7, 3, sur).over(-1.5, -6.4, -1.5, 3, 3, 3, .3, sur.shade(1));
        model.get("foreL").box(-1.5, -5, -1.5, 3, 6, 3, mail).over(-1.5, -5, -1.5, 3, 4, 3, .4, strap.band(1, 1, strap.shade(-2)));
        model.get("handL").box(-1.5, -1.5, -1.5, 3, 3, 3, strap.shade(1).on(Paint.NORTH, 0, 0, "...", "1.1"));
        // A half cloak on the other shoulder, which hides what that hand is doing.
        Model.Bone d = pad(-1);
        Coat deep = cloth(ramp(0x1F2F5E));
        d.over(-2.4, -3.4, -2.6, 4, 6, 5, .8, 0, 0, 8, deep.bottom(1, trim)).box(1, 1.6, -3.6, 2, 2, 1, brass.shade(1));
        Model.Bone c1 = chestBone.bone("cape", -3, 9.4, 3.3), c2 = c1.bone("cape2", 0, -8, 0), c3 = c2.bone("cape3", 0, -7, 0);
        c1.over(-3.5, -8, -.5, 7, 8, 1, .15, deep);
        c2.over(-4, -7, -.4, 8, 8, 1, .12, deep);
        c3.over(-4.5, -6, -.3, 9, 7, 1, .1, deep.bottom(2, trim).torn(2));
        face(0x46667E, 0xB8B2A8, 2, 1, 2).set(0, 0, 9);
        // No lines beside the nose: with them she would be smiling. A short mouth that is kept shut.
        for (int i = -1; i <= 1; i += 2) headBone.box(i > 0 ? 2 : -3, 2, -4.62, 1, 1, 1, skin);
        model.get("jaw").box(-2, -.5, -5.88, 1, 1, 1, skin.shade(-1)).box(1, -.5, -5.88, 1, 1, 1, skin.shade(-1));
        // Tired, and looking all the same.
        for (int i = -1; i <= 1; i += 2) headBone.box(i > 0 ? 1 : -3, 4.45, -4.61, 2, 1, 1, skin.shade(-1));
        hair(white, 6, "33333333", "33____33", "3______3").headBone.box(3, 1, -4.72, 1, 5, 1, Coat.flat(ramp(0xB87A66)));
        // It has come loose at the sides since this morning, and nobody has had time for it.
        for (int i = -1; i <= 1; i += 2) headBone.over(i > 0 ? 3.4 : -4.4, 1, -4.2, 1, 6, 3, .25, white.torn(2));
        Model.Bone plait = headBone.bone("tress", 0, 5, 4).joined();
        for (int i = 0; i < 4; i++) plait.over(-1, -2 - i * 2.6, -.5, 2, 3, 2, i % 2 == 0 ? .25 : -.05, white.shade(-i % 2));
        plait.over(-1, -10.4, -.5, 2, 1, 2, .2, Coat.flat(ramp(0xA8302E)));
        // Long, plain, and ground so often that it has become narrow.
        Model.Bone s = sword("handR", 19, Coat.plate(ramp(0xB4BEC8)), brass, strap, false);
        s.box(-.5, -.5, 3, 1, 1, 4, strap).box(-1, -1, 6.6, 2, 2, 2, brass.shade(1)).box(-1, -5, -4.6, 2, 2, 1, brass.shade(1)).box(-1, 3, -4.6, 2, 2, 1, brass.shade(1));
        model.mark("weak", chestBone, 0, 6.4, -3.6);
        ready();
        leg("legR", "shinR", "footR", 3, 1.5, 0, 0);
        // The left comes late and is off the ground again as soon as it can be.
        leg("legL", "shinL", "footL", 3, 1.5, .43, .44);
        footR = limb("footR");
        footL = limb("footL");
        limbs.get(footR).readyFront = 4.4f;
        limbs.get(footL).readyFront = -4;
        limbs.get(footL).readyOut = 1.4f;
        // At rest it is a stick, like the one she has every other day; ready, it looks us in the eye.
        arms(hand(8, 4.6, -6.4, -6, -80, 0, 10), hand(5.4, 4.6, -9.6, -34, 16, 12), hand(5.6, 1, -6, -24, -20, 20),
                hand(-1.8, 1, 5, -60, -30, 0, -30), hand(-1.8, 1, 5, -60, -30, 0, -30), hand(-5.6, 1, -1, 0, 0, 0));
        sword = model.get("swordR").index;
        cape = c1.index;
        drape = d.index;
        rodL = r1.index;
        rodL2 = r2.index;
        hangSkirts(9);
        dangle("cape", 0, -8, 0, 56, 5, 330, 44);
        dangle("cape2", 0, -7, 0, 34, 4.5, 320, 44);
        dangle("cape3", 0, -7, 0, 24, 4, 300, 48);
        dangle("tress", 0, -6, 0, 70, 6, 300, 50);
        two = dial("two");
        free = dial("free");
        behind(.03, "head");
        size = new Size(.8, 2.05, 1.85).part("head", -4.6, -.6, -5, 9.2, 9.6, 9, 1.6).part("chest", -5, 0, -3.6, 10, 10.6, 7.4, 1).part("hip", -4.4, -12, -3.4, 8.8, 15, 7, .8);
        gestures(true);
        fights();
        ended(K);
    }

    private void fights() {
        // She shows one where it will come from: the wrist goes back, the hips have not moved yet. Then it is there.
        act(new Act("cut", .6, .74, 1.3, 3.1, 100).going(.44, .64, .9)).big(K)
                .key(.24, "chest 4 -14 -3 | hip 0 -8 0 | hip+ .3 -.6 1.4 | head -2 18 0 | handR@ 7.4 11 -3 -20 70 -20")
                .key(.44, "chest 7 -24 -5 | hip 1 -12 0 | hip+ .6 -1 2 | head -4 28 0 | handR@ 7.6 13.4 0 -24 112 -28 | footR@ 0 1.2 -1")
                .key(.62, 'i', "chest -8 16 4 | hip -4 8 0 | hip+ 0 -1.6 -2.4 | head 5 -12 0 | handR@ 2.4 6.6 -10.6 14 2 -40 | footR@ 0 0 -13")
                .key(.74, 'o', "chest -10 34 6 | hip -5 16 0 | hip+ -.4 -2 -2.6 | head 6 -28 0 | handR@ -2.6 2.6 -9 64 -28 -50")
                .key(1, 's', "chest -7 26 4 | hip -3 12 0 | hip+ -.3 -1.4 -2 | head 4 -22 0 | handR@ -2 3.4 -8.4 50 -14 -40 | footL@ 0 0 -11.4");
        // And back along the same way. The feet do not move: there is no need.
        act(new Act("back", .46, .6, 1.2, 3.1, 110).going(.34, .52, .5)).big(K)
                .key(.18, "chest -3 30 3 | hip -2 14 0 | hip+ -.4 -1.2 .6 | head 2 -24 0 | handR@ -3.6 5 -7.6 84 -6 96")
                .key(.34, "chest -3 40 4 | hip -2 18 0 | hip+ -.6 -1.6 1 | head 2 -32 0 | handR@ -4.2 5.4 -6.8 100 -2 100")
                .key(.48, 'i', "chest 0 -4 -2 | hip -1 -4 0 | hip+ .3 -1.2 -1.8 | head 0 4 0 | handR@ 4 7.6 -10.6 -4 6 84 | footR@ 0 0 -7")
                .key(.6, 'o', "chest 5 -30 -4 | hip 1 -12 0 | hip+ .6 -.6 -1.8 | head -3 26 0 | handR@ 8 9 -5 -72 24 80")
                .key(.9, 's', "chest 3 -22 -3 | hip 0 -8 0 | hip+ .4 -.6 -1.2 | head -2 20 0 | handR@ 7.6 8 -5 -60 20 50 | footL@ 0 0 -6.6");
        // The same again, and it does not come. She has been looking at how we hold our shield for some time now. Then it does.
        act(new Act("late", 1.06, 1.2, 1.8, 3.1, 100).going(.9, 1.1, 1.1)).big(K)
                .key(.24, "chest 4 -14 -3 | hip 0 -8 0 | hip+ .3 -.6 1.4 | head -2 18 0 | handR@ 7.4 11 -3 -20 70 -20")
                .key(.44, "chest 7 -24 -5 | hip 1 -12 0 | hip+ .6 -1 2 | head -4 28 0 | handR@ 7.6 13.4 0 -24 112 -28 | footR@ 0 1.2 -1")
                .key(.84, 's', "chest 11 -32 -7 | hip 2 -16 0 | hip+ .9 -.2 3.4 | head -7 36 0 | handR@ 7.8 15 1.6 -26 126 -32 | footR@ 0 2.8 -3")
                .key(1.08, 'i', "chest -12 18 4 | hip -6 8 0 | hip+ 0 -2.2 -3 | head 8 -14 0 | handR@ 2 5.8 -11 14 -4 -40 | footR@ 0 0 -16")
                .key(1.2, 'o', "chest -14 36 6 | hip -7 17 0 | hip+ -.4 -2.6 -3.2 | head 10 -30 0 | handR@ -2.8 1.6 -9 66 -34 -50")
                .key(1.46, 's', "chest -9 27 4 | hip -4 12 0 | hip+ -.3 -1.6 -2 | head 6 -22 0 | handR@ -2 2.8 -8.4 50 -18 -40 | footL@ 0 0 -14");
        // From behind her, where one has lost sight of it, and up through whatever is held in front.
        act(new Act("rise", .76, .92, 1.5, 3.6, 80).going(.56, .8, 1.5)).big(K)
                .key(.3, "chest -5 -36 -3 | hip 0 -18 0 | hip+ .6 -2.6 2 | head 4 38 0 | handR@ 7.8 .2 2.6 -140 -26 -70")
                .key(.55, 's', "chest -9 -50 -5 | hip -2 -24 0 | hip+ 1 -4.2 3 | head 7 52 0 | handR@ 8 -.4 4.2 -158 -20 -70 | footR@ 0 1 -1")
                .key(.77, 'i', "chest -3 2 3 | hip -4 4 0 | hip+ 0 -1.8 -3 | head 4 0 0 | handR@ 3 4.4 -12 -8 10 -120 | footR@ 0 0 -21")
                .key(.92, 'o', "chest 11 30 6 | hip 3 14 0 | hip+ -.4 .6 -3.4 | head -6 -24 0 | handR@ -3.4 14.6 -7 40 92 -140")
                .key(1.18, 's', "chest 8 24 4 | hip 2 10 0 | hip+ 0 0 -2 | head -4 -20 0 | handR@ -3 13 -6.8 36 96 -120 | footL@ 0 0 -18");
        // Right round on the leg that will have it, for whoever thinks that one only has to keep walking. Nobody is beside her when it is over.
        act(new Act("wheel", .8, 1, 1.8, 3.6, 330).going(.5, .84, .5)).big(K)
                .key(.28, "chest 2 28 3 | hip 0 16 0 | hip+ -.4 -1 1 | head 2 -24 0 | handR@ -3.8 7.4 -8 86 4 90")
                .key(.48, 's', "chest 3 42 4 | hip 0 24 0 | hip+ -.6 -1.8 1.4 | head 3 -30 0 | handR@ -4.8 8 -7 102 4 92 | footL@ 0 1.6 -2")
                .key(.64, 'i', "chest 0 10 0 | hip -3 -160 0 | hip+ 0 -2 0 | head 0 -40 0 | handR@ 3 7.6 -10.4 0 2 90 | footR@ -3.4 .4 -2 -160 0 | footL@ 3.4 2 -6 -160 0")
                .key(.81, 'l', "chest -2 -14 -2 | hip -4 -345 0 | hip+ 0 -2.4 -2 | head 0 -6 0 | handR@ 6 7.4 -10.4 -14 0 90 | footR@ 0 0 -4 -345 0 | footL@ 0 1.4 -4 -345 0")
                .key(1, 'l', "chest 0 -44 -4 | hip 0 -384 0 | hip+ .6 -2 -1.6 | head -2 40 0 | handR@ 9 8 -4 -84 8 84 | footR@ 0 0 -7 -360 0 | footL@ 0 0 -2 -360 0")
                .key(1.3, 's', "chest 0 -28 -3 | hip 0 -374 0 | hip+ .6 -1.6 -1 | head 0 28 0 | handR@ 8.4 6.4 -5 -60 2 50 | footR@ 0 0 -7 -360 0 | footL@ 0 0 -7 -360 0")
                .key(1.8, 's', "chest 0 0 0 | hip 0 -360 0 | hip+ 0 0 0 | head 0 0 0 | footR@ 0 0 -7.4 -360 0 | footL@ 0 0 -7.4 -360 0");
        // She does not turn round for somebody behind her. She looks where he is, and it goes past her own ribs.
        act(new Act("past", .74, .88, 1.5, 3.9, 70).going(.56, .78, -.5)).big(K)
                .key(.26, 's', "chest 4 18 0 | hip 0 10 0 | head 0 44 0 | hip+ 0 .2 -1 | handR@ 3 13 -9 -10 84 0")
                .key(.54, 's', "chest 8 34 3 | hip 2 18 0 | head 2 62 0 | hip+ 0 .6 -2 | handR@ 0 16 -7.4 20 104 0 | footL@ 0 1 2")
                .key(.75, 'i', "chest -14 32 -4 | hip -8 18 0 | head -4 76 0 | hip+ 0 -2.8 3 | handR@ -5.4 6.6 -2 168 -4 90 | footL@ 0 0 12 | jaw -14 0 0")
                .key(.88, 'o', "chest -16 34 -4 | hip -8 20 0 | hip+ 0 -3 3.6 | handR@ -5.4 6.4 -.6 172 -5 90 | jaw 0 0 0")
                .key(1.14, 's', "chest -6 18 0 | hip -2 8 0 | head 0 30 0 | hip+ 0 -1.4 1 | handR@ -2 7 -7 80 10 60");
        // All of it goes into one line. Afterwards she needs the leg for a moment, and it is not there.
        act(new Act("thrust", .82, .98, 1.9, 4.2, 26).going(.68, .86, 2.5)).big(K)
                .key(.3, "chest -2 -20 0 | hip 0 -12 0 | hip+ .6 -2 3 | head 2 26 0 | handR@ 7.2 7.4 1 -24 4 70")
                .key(.62, "chest 2 -34 0 | hip 0 -16 0 | hip+ 1 -2.8 4.4 | head 0 42 0 | handR@ 7.6 8.6 4.4 -22 2 86 | footR@ 0 .6 3")
                .key(.82, 'i', "chest -18 18 0 | hip -12 8 0 | hip+ 0 -4 -7 | head 24 -22 0 | handR@ 3.4 10 -14.4 -20 4 90 | footR@ 0 0 -41 | footL@ 0 0 -20 0 -40 | handL@ -6 5 6 -30 -30 0")
                .key(.98, 'o', "chest -20 20 0 | hip -13 9 0 | hip+ 0 -4.6 -8 | head 26 -24 0 | handR@ 3.4 10 -14.8 -20 3 90")
                .key(1.34, 's', "chest -14 4 -6 | hip -6 2 0 | hip+ .6 -3.4 -3 | head 4 0 4 | handR@ 6.4 3 -8 -20 -28 30 | handL@ -3.4 -3 -4 0 -50 0 | footL@ 0 0 -30 0 -10")
                .key(1.6, 's', "chest -9 0 -4 | hip+ .6 -1.6 -1 | head 2 0 2 | handR@ 6.4 4 -8 -24 -10 20 | handL@ -3 -2 -3 0 -50 0 | footL@ 0 0 -40");
        // Ours is met on the flat and put aside, and while it is still there hers is already on its way along it.
        act(new Act("answer", .62, .78, 1.3, 3.9, 30).going(.46, .64, 1.5)).big(K)
                .key(.1, 'o', "chest 2 10 3 | hip+ 0 -.6 .8 | handR@ 0 8.6 -9.6 30 26 60 | head 0 -6 0")
                .key(.4, "chest 2 -20 -2 | hip 0 -10 0 | hip+ .6 -1.6 2.4 | head 0 24 0 | handR@ 7 9.4 -3.4 -24 4 80")
                .key(.63, 'i', "chest -14 16 0 | hip -8 8 0 | hip+ 0 -2.6 -4 | head 16 -18 0 | handR@ 3.2 9.6 -13.6 -18 4 90 | footR@ 0 0 -24 | footL@ 0 0 -8 0 -24")
                .key(.78, 'o', "chest -15 18 0 | hip -9 9 0 | hip+ 0 -3 -4.6 | head 17 -20 0 | handR@ 3.2 9.4 -14 -18 3 90")
                .key(1.05, 's', "chest -5 4 0 | hip -2 2 0 | hip+ 0 -1.4 -1 | head 4 -4 0 | handR@ 5.4 5.4 -9 -30 8 30 | footL@ 0 0 -20");
        // For whoever thinks that a shield is an answer: she is inside it, and it is the other end of the sword.
        act(new Act("pommel", .66, .8, 1.35, 2, 70).going(.44, .66, 1.3)).big(K)
                .key(.3, "chest 3 -26 -4 | hip 0 -14 0 | hip+ .4 -1 1.6 | head -2 30 0 | handR@ 7 10 -2 60 50 0 | footL@ 0 1 -4")
                .key(.48, "chest 4 -36 -6 | hip 0 -18 0 | hip+ .6 -1.4 2 | head -3 40 0 | handR@ 7.4 11.6 1 80 60 0")
                .key(.67, 'i', "chest -8 24 4 | hip -6 14 0 | hip+ 0 -1.4 -4 | head 6 -24 0 | handR@ 1.6 9.6 -10.4 150 30 0 | footR@ 0 0 -20 | footL@ 0 0 -14")
                .key(.8, 'o', "chest -9 30 5 | hip -7 16 0 | hip+ 0 -1.6 -4.4 | head 7 -30 0 | handR@ .6 9 -10.8 160 26 0")
                .key(1.08, 's', "chest -3 10 0 | hip+ 0 -.8 -1 | head 2 -10 0 | handR@ 4 6 -9 20 40 0 | footL@ 0 0 -20");
        // Both hands, over the shoulder, and a step with the good leg that one hears.
        act(new Act("fall", .96, 1.1, 2, 3.6, 70).going(.76, .98, 1.3)).big(K)
                .key(.34, "chest 6 -18 -4 | hip 0 -10 0 | hip+ .3 .2 1.6 | head -2 22 0 | handR@ 5.4 13.4 -3 -10 96 0 | #free 1")
                .key(.74, 's', "chest 15 -22 -6 | hip 4 -12 0 | hip+ .6 .8 2.6 | head -10 28 0 | handR@ 4.4 16.4 0 -6 132 0 | footR@ 0 3 -2")
                .key(.96, 'i', "chest -20 10 2 | hip -12 4 0 | hip+ 0 -4 -4 | head 16 -8 0 | handR@ .6 4.6 -12 2 -12 0 | footR@ 0 0 -20")
                .key(1.1, 'o', "chest -28 14 3 | hip -14 6 0 | hip+ 0 -5 -4.6 | head 20 -10 0 | handR@ 0 -1.4 -10.4 4 -46 0")
                .key(1.5, 's', "chest -24 10 2 | hip -11 4 0 | hip+ .4 -4 -3 | head 14 -6 0 | handR@ 1 -1 -9.6 0 -46 0 | footL@ 0 0 -14");
        // Low, at the legs, from the side the cloak was on.
        act(new Act("reap", .8, 1, 1.7, 3.3, 150).going(.62, .9, .9)).big(K)
                .key(.3, "chest -6 -26 -4 | hip -2 -14 0 | hip+ .6 -2.6 1.6 | head 4 30 0 | handR@ 8 2.6 -4 -60 -10 -90 | #free 1")
                .key(.62, "chest -10 -44 -6 | hip -4 -22 0 | hip+ 1 -4.4 2 | head 8 50 0 | handR@ 8.4 .6 1 -110 -14 -90")
                .key(.84, 'i', "chest -24 14 2 | hip -12 8 0 | hip+ 0 -6 -2.6 | head 24 -10 0 | handR@ 2 -2 -11 0 -18 -90 | footR@ 1 0 -14")
                .key(1, 'o', "chest -22 48 5 | hip -11 24 0 | hip+ -.8 -6 -2.8 | head 22 -44 0 | handR@ -5 -1 -8.4 80 -14 -90")
                .key(1.34, 's', "chest -14 34 3 | hip -6 16 0 | hip+ -.4 -4 -2 | head 12 -30 0 | handR@ -3 1 -8 60 -10 -60 | footL@ 0 0 -12");
        // Three, out of step with each other, as she walks.
        act(new Act("one", .7, .84, 1.3, 3.2, 110).going(.5, .74, 1.4)).big(K)
                .key(.3, "chest 2 -24 -4 | hip 0 -12 0 | hip+ .4 -1 1.6 | head -2 28 0 | handR@ 7 8 -2 -40 40 -50 | #free 1")
                .key(.52, "chest 2 -36 -5 | hip 0 -18 0 | hip+ .6 -1.4 2 | head -2 40 0 | handR@ 7.6 8.6 0 -70 44 -60 | footR@ 0 1 -2")
                .key(.72, 'i', "chest -10 14 3 | hip -5 8 0 | hip+ 0 -2 -3 | head 6 -12 0 | handR@ 1.4 5.6 -11.4 8 0 -70 | footR@ 0 0 -20")
                .key(.84, 'o', "chest -11 38 5 | hip -6 18 0 | hip+ -.4 -2.4 -3.4 | head 6 -34 0 | handR@ -4 4 -8.6 74 -8 -80")
                .key(1.1, 's', "chest -8 32 4 | hip -4 14 0 | head 4 -28 0 | handR@ -4 4.6 -8 76 0 -40 | footL@ 0 0 -18");
        act(new Act("two", .5, .66, 1.3, 3.2, 120).going(.34, .58, 1)).big(K)
                .key(.3, "chest -4 42 4 | hip -2 18 0 | hip+ -.6 -2 1 | head 2 -38 0 | handR@ -4.6 5 -6.6 96 0 100 | #free 1")
                .key(.52, 'i', "chest 0 -6 -2 | hip -2 -4 0 | hip+ .4 -1.6 -2.6 | head 0 6 0 | handR@ 3.4 8 -11 -4 8 90 | footR@ 0 0 -14")
                .key(.66, 'o', "chest 8 -36 -5 | hip 2 -14 0 | hip+ .8 -.4 -2.4 | head -5 32 0 | handR@ 7.4 12 -4 -60 50 80")
                .key(1, 's', "chest 6 -28 -4 | hip 1 -10 0 | head -3 26 0 | handR@ 6.6 12 -3 -40 70 30 | footL@ 0 0 -12");
        // What is in the way of it goes down with it.
        act(new Act("three", 1.04, 1.2, 2.5, 3.9, 60).going(.84, 1.06, 2)).big(K)
                .key(.3, "chest 8 -14 -4 | hip 2 -8 0 | hip+ .2 .4 2 | head -4 18 0 | handR@ 5 14 -2 -8 104 0 | #free 1")
                .key(.84, 's', "chest 18 -16 -6 | hip 5 -8 0 | hip+ .6 1 3 | head -12 22 0 | handR@ 4 17 1 -4 144 0 | footR@ 0 4 -4")
                .key(1.05, 'i', "chest -26 8 2 | hip -14 4 0 | hip+ 0 -5.4 -5 | head 18 -6 0 | handR@ .4 3 -12 2 -20 0 | footR@ 0 0 -30")
                .key(1.2, 'o', "chest -34 10 3 | hip -16 4 0 | hip+ 0 -6.6 -5 | head 18 -8 0 | handR@ 0 -2.6 -10 2 -54 0 | footL@ 0 0 -16 0 -30")
                .key(1.7, 's', "chest -36 4 -4 | hip -14 2 0 | hip+ .6 -6 -3 | head 2 0 6 | handR@ .6 -1 -8.6 0 -66 0 | jaw -14 0 0")
                .key(2.1, 's', "chest -24 2 -2 | hip -8 0 0 | hip+ .6 -3.6 -1.4 | head 2 0 3 | handR@ 1.4 1 -8.6 0 -50 0 | footL@ 0 0 -32 | jaw -8 0 0");
        // Up with the point, past her own face and down again: to whoever it is, before anything else.
        act(new Act("wake", 9, 9, 2.3, 0, 0)).big(K).holds(.1, .3)
                .key(.45, 's', "chest 2 0 0 | head 4 0 0 | handR@ 2 8 -6.4 0 20 0 | handL@ -5.6 0 -1 0 -8 0")
                .key(.9, 's', "chest 4 0 0 | head 2 0 0 | handR@ 1 10.6 -6 0 92 0 | handL@ -5.6 0 -1 0 -8 0")
                .key(1.3, "chest 3 0 0 | head -12 0 0 | handR@ 1 11 -5.6 0 94 0")
                .key(1.66, 'o', "chest 0 -18 0 | head 4 16 0 | handR@ 9.6 3 -7 -50 -40 0 | handL@ -1.8 1 5 -60 -30 0 -30");
        // Off with the cloak, and the other hand comes where it can be seen.
        act(new Act("turn2", 9, 9, 2.2, 0, 0)).big(K).holds(.12, .3)
                .key(.4, 's', "chest -6 -10 0 | hip+ 0 -1 0 | head -8 -14 4 | handL@ -2.6 9.6 -4.4 -60 40 0 | handR@ 7.4 1 -6 -20 -40 0")
                .key(.66, 'o', "chest 4 -24 0 | head 6 10 0 | handL@ -9.6 11 -2 40 40 0")
                .key(.9, 'o', "chest 6 -32 0 | head 4 22 0 | handL@ -12 5 4 60 0 0")
                .key(1.3, 's', "chest 0 0 0 | head 0 0 0 | handL@ 1 5 -8 0 30 0 | handR@ 3 6 -8 -20 46 0")
                .key(1.7, 's', "chest -2 0 0 | handR@ 1.6 4 -9 -20 34 0 | #free 1");
        // The knee goes. She is down on it, and looks at it; then she takes the irons off it, and throws them where nobody will fall over them.
        act(new Act("turn3", 9, 9, 3.4, 0, 0)).big(K).holds(.1, .3)
                .key(.3, 'i', "chest -18 8 6 | hip -4 0 0 | hip+ -.6 -5.4 1 | head 4 0 4 | handR@ 6 0 -7 0 -70 0 | handL@ -6 2 -5 0 -10 0 | footL@ 0 0 4 0 -66 | footR@ 0 0 -2 | jaw -18 0 0")
                .key(.9, 's', "chest -24 6 4 | hip -4 0 0 | hip+ -.6 -5.6 1 | head -16 4 0 | handR@ 6.4 2 -7 0 -80 0 | handL@ -4 -7 -2 0 -60 0 | jaw 0 0 0")
                .key(1.5, 's', "chest -26 10 5 | head -18 10 0 | handL@ -3.6 -8 -1 0 -70 0")
                .key(1.72, 'o', "chest -10 -20 0 | head 6 0 0 | handL@ -11 2 -6 60 20 0")
                .key(2.2, 's', "chest -14 0 0 | hip+ -.4 -4.4 0 | head 14 0 0 | handL@ 5 5 -7.4 -30 -30 0 | handR@ 6 4 -7.4 0 -84 0 | footL@ 0 0 4 0 -60")
                .key(2.75, 's', "chest -8 0 0 | hip 0 0 0 | hip+ .4 -.6 0 | head 6 0 0 | handL@ 4.4 7 -7 -30 -30 0 | handR@ 5 6 -7.4 0 -86 0 | footL@ 0 0 0 0 0 | jaw -10 0 0")
                .key(3.1, 's', "chest -6 -8 0 | head 4 8 0 | handR@ 5 2 -8 -14 -40 0 | #free 1");
        // Down on the leg that bends. The other stays out in front of her.
        act(new Act("yield", 9, 9, 2.6, 0, 0)).big(K).holds(.08, .5)
                .key(.3, 'o', "chest 8 10 4 | hip+ 0 -1 2 | head 10 0 6 | handR@ 9 6 -4 -40 30 0 | handL@ -8 6 -2 30 20 0 | jaw -24 0 0 | footL@ 0 0 4")
                .key(.8, 'i', "chest -20 0 0 | hip -5 0 0 | hip+ 0 -6.6 1 | head -4 0 0 | handR@ 5 0 -8 0 -50 0 | handL@ -5 -1 -6 0 -40 0 | footR@ 0 0 5 0 -72 | footL@ -1.4 0 -6 0 16")
                .key(1.1, 'o', "chest -28 0 0 | hip+ 0 -7.4 1 | head -18 0 0 | handR@ 4.6 2 -8 0 -76 0 | handL@ -4 -2 -6 0 -40 0")
                .key(1.9, 's', "chest -18 0 0 | head 6 0 0 | handR@ 4.4 4 -8 0 -86 0 | handL@ 3.4 5.6 -7.6 -30 -50 0");
    }

    /** What is left of her stance as one thing after another comes off: 0 one hand, 1 both, and how low she carries it, 0 to 1. */
    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // The short step is the left one's: she drops onto the right, and over the other she goes as over a stile.
        float w = s.going * (1 - s.rooted), f = s.cycle, over = Math.max(0, wave(f - .02f)), on = Math.max(0, wave(f + .5f));
        move(p, hip, over * .9 * w, (over * .9 - on * 1.1) * w, 0);
        turn(p, hip, 0, 0, (over * 6 - on * 2) * w);
        turn(p, chest, -on * 4 * w, 0, (-over * 9 + on * 3) * w);
        turn(p, head, on * 3 * w, 0, (over * 5 - on * 2) * w);
        // It swings round and not through.
        s.aim[footL * 8] -= over * 2.2f * w;
        boolean both = (m.lost & BOTH) != 0, spent = (m.lost & SPENT) != 0, tail = (m.lost & TAIL) != 0;
        float k = s.ready * (1 - s.rooted) * (1 - s.dead) * (1 - Ease.clamp(m.broken)), g = m.guard * k;
        if (tail && !spent) {
            // All one sees of it is the pommel.
            turn(p, chest, -3 * k, -44 * k, -3 * k);
            turn(p, hip, 0, -12 * k, 0);
            turn(p, head, 2 * k, 50 * k, 2 * k);
            move(p, hip, .5 * k, -1.2 * k, .8 * k);
            to(s, handR, both ? 5.4 : 7.6, both ? 1.4 : .8, both ? -1 : 2, k, -136, -28, -70);
        } else if (both && !spent) {
            turn(p, chest, 0, -26 * k, 0);
            turn(p, head, 0, 20 * k, 0);
            to(s, handR, 2.6, 2.4, -8.6, k * (1 - w * .3f), -14, 34, 0);
        } else if (spent) {
            float tired = wave(m.time * .5f);
            turn(p, chest, (-9 + tired * 2.5f) * k, -18 * k, 0);
            turn(p, head, (7 - tired * 2) * k, 14 * k, 0);
            move(p, hip, 1 * k, -1 * k, 0);
            to(s, handR, 5.6, -2, -6, k, -26, -38, 0);
        } else if (s.ready < 1) {
            // Her weight is on the sword and on the right.
            float r = (1 - s.ready) * (1 - s.going) * (1 - s.dead) * (m.mood == Motion.STAND || m.mood == Motion.TALK ? 1 : 1 - Ease.soft(m.moodIn));
            move(p, hip, 1 * r, -.2 * r, 0);
            turn(p, hip, 0, 0, 3 * r);
            turn(p, chest, 0, 0, -4 * r);
            foot(s, footL, -.8f * r, 0, -1.6f * r, 0);
        }
        // Across in front of her, high, with the strong of the blade to whatever is coming.
        if (g > 0) {
            to(s, handR, both ? 3.4 : 2.6, 8.5, both ? -8.6 : -9.4, g, 46, 34, 30);
            turn(p, chest, 2 * g, 8 * g, 0);
            move(p, hip, 0, -.7 * g, .6 * g);
        }
    }

    @Override
    protected void mood(Pose p, Motion m, State s) {
        if (m.mood != Motion.YIELD) {
            super.mood(p, m, s);
            return;
        }
        // And then, when all of it has been said, no more: her hand comes down, and her head, and she has gone to see.
        float k = Ease.soft(m.moodIn) * (1 - s.dead), q = Ease.soft(Ease.clamp(m.extra)), heave = wave(m.time * .5f) * (1 - Ease.clamp(m.extra * 1.6f)), low = Ease.soft(Ease.clamp(m.extra * 1.8f - .8f));
        move(p, hip, .4 * k, (-7.2 + heave * .25 - .5 * q) * k, 1 * k);
        turn(p, hip, -4 * k, 0, 0);
        turn(p, chest, (-15 + heave * 3 - 9 * q) * k, -4 * k, 2 * q * k);
        turn(p, head, (14 + heave * 2 - 46 * low) * k, 0, (-3 - 5 * low) * k);
        foot(s, footR, .4f * k, 0, 5 * k, -72 * k);
        foot(s, footL, -1.6f * k, 0, -7.4f * k, 18 * k);
        to(s, handR, 3.6, 3.4 + heave * .3, -8, k, 0, -84, 0);
        to(s, handL, 2.4 + 2.8 * q, 5.6 + heave * .3 - 9.4 * q, -7.8 + 1.4 * q, k, -30 + 20 * q, -50 + 30 * q, 0);
        if (jaw >= 0) turn(p, jaw, (-5 * (1 - q) + heave * 4) * k, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        boolean both = (m.lost & BOTH) != 0;
        float k = (both ? s.ready * (1 - s.rooted) : 0) + s.dial(free);
        if (k > .01f && m.mood != Motion.YIELD) grasp(p, s, sword, 0, 0, 5.6f, Ease.clamp(k) * (1 - s.dead) * (1 - Ease.clamp(m.broken)));
        if (m.mood == Motion.YIELD && m.extra > 0 && lids >= 0) p.set[lids * 9 + 7] = Math.max(p.set[lids * 9 + 7], Ease.soft(Ease.clamp(m.extra * 2 - .7f)));
        if (both) hide(p, cape);
        if ((m.lost & SPENT) != 0) {
            hide(p, rodL);
            hide(p, rodL2);
        }
    }

    /** A hand so much of the way to a place in front of her chest, held so. */
    static void to(State s, int hand, double x, double y, double z, double much, double yaw, double pitch, double roll) {
        s.point[0] = (float) x;
        s.point[1] = (float) y;
        s.point[2] = (float) z;
        aim(s, hand, s.point, (float) much, yaw, pitch, roll);
    }

    static void hide(Pose p, int bone) {
        for (int i = 6; i < 9; i++) p.set[bone * 9 + i] = .001f;
    }
}
