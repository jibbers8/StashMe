package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

import static com.hoard.engine.model.Coat.cloth;
import static com.hoard.engine.model.Coat.leather;
import static com.hoard.engine.model.Coat.ramp;

/**
 * Captain Wat Sorrel. He wears the Queen's coat inside out and only hung about his shoulders, for reasons of his own, and has a ladle at his
 * belt where others have a second purse. Bits of {@link Motion#lost}: 1 the lantern is no longer in his hand, 2 there is a knife in it instead,
 * 4 the coat is somewhere else, 8 he has the coat in his hand.
 */
public final class Sorrel extends Person {
    public static final int DARK_NOW = 1, KNIFE = 2, NO_COAT = 4, IN_HAND = 8;
    private static final double K = 1.1;
    private final int stool, lantern, knife, held, hung[];

    public Sorrel() {
        super("sorrel", 0xBE865E);
        restless = 1.2f;
        hunch = 5;
        readyHunch = 13;
        runHunch = 20;
        knees = .5f;
        readyKnees = 2.2f;
        runKnees = 2.2f;
        walkStride = 1.5f;
        runStride = 2.8f;
        walkLift = 1.8f;
        bob = .9f;
        sway = 1;
        twist = 9;
        readyTurn = -24;
        poise = .5f;
        int[] rust = ramp(0x8A3F26), blue = ramp(0x2C4170), rope = ramp(0xCDB891, .8), brown = ramp(0x4E3A2E);
        Coat lining = cloth(rust), shirt = cloth(ramp(0xB3A384, .85)), jack = leather(ramp(0x6B4A33)), hose = cloth(ramp(0x54493F)), boots = leather(ramp(0x3E2E26)), plate = Coat.plate(ramp(0x7C7F84)).patches(6, true, Coat.flat(ramp(0x8A5232))), brass = Coat.plate(ramp(0xB08A42)), grey = Coat.fur(ramp(0x8E7C68, .9));
        shape(13.6, 10, 11, 6, 4, 2);
        legs(4, hose, boots, 4);
        // He has knelt a good deal, mending things.
        model.get("shinR").over(-2, -1, -2, 4, 2, 4, .3, jack.shade(-1));
        model.get("legR").over(-2, -6, -2, 4, 2, 4, .3, jack.shade(-1));
        hipBone.box(-4.5, -2, -2.9, 9, 5, 6, hose);
        chestBone.box(-5, 0, -3, 10, 11, 6, shirt);
        // A jack of boiled leather that was somebody else's, laced in front, and half a breastplate over it that was somebody else's as well.
        chestBone.over(-5, -1, -3, 10, 10, 6, .45, jack.ink("s", rope[4], rope[2]).on(Paint.NORTH, 0, 0, "..........", "....s.s...", ".....s....", "....s.s...", ".....s....", "....s.s...", ".....s....", "....s.s...", ".....s....", ".........."));
        chestBone.over(-.2, 1.4, -3, 5, 8, 6, .8, plate.on(Paint.NORTH, 0, 0, "5555.", "5...1", "5...1", "....1", "....1", "...11", "..11.", "111..")).box(-4.8, 8.4, -4, 4, 1, 1, 0, 0, 14, jack.shade(-2)).box(-4.9, 2, -3.9, 5, 1, 1, jack.shade(-2));
        hipBone.over(-4.5, 1, -2.9, 9, 2, 6, .6, jack.shade(-1).ink("b", 0xB9A070, 0x7A6234).on(Paint.NORTH, 3, 0, "bbb", "b.b"));
        // Skirts of the jack.
        for (int i = -1; i <= 1; i += 2) model.get(i > 0 ? "legR" : "legL").over(-2.2, -3.4, -2.6, 4, 5, 5, .35, jack.torn(1));
        // The ladle. A bag of sand. Sixty men's worth of keys to nothing.
        Model.Bone ladle = hipBone.bone("ladle", -5.2, 1, -1).joined();
        Coat wood = Coat.wood(ramp(0xA9824F));
        ladle.box(-.5, -8, -.5, 1, 9, 1, wood).box(-1.5, -10, -1.5, 3, 2, 3, wood.shade(1)).box(-1, .2, -1, 2, 1, 2, wood);
        Model.Bone bag = hipBone.bone("bag", 4.6, .6, -2).joined();
        bag.box(-1.5, -4, -1.5, 3, 4, 3, cloth(rope)).over(-1.5, -1, -1.5, 3, 1, 3, .2, jack).box(-1, 0, -1, 2, 1, 2, cloth(rope).shade(1));
        both("arm", b -> b.box(-2, -6.4, -2, 4, 8, 4, shirt));
        both("fore", b -> b.box(-2, -3, -2, 4, 4, 4, shirt.shade(1)).box(-1.5, -6, -1.5, 3, 4, 3, skin));
        model.get("foreR").over(-1.5, -5.6, -1.5, 3, 3, 3, .5, jack.ink("s", rope[3]).on(Paint.NORTH, 0, 0, "s.s", ".s.", "s.s"));
        both("hand", b -> b.box(-2, -2, -2, 4, 4, 4, skin.on(Paint.NORTH, 0, 0, "....", "1.1.", "1.1.")));
        // A neckcloth, and the face of somebody who would rather have been a cook.
        chestBone.over(-3.5, 9.6, -3, 7, 2, 6, .5, cloth(rope).shade(-1)).box(-2.4, 7, -4.3, 2, 3, 1, 0, 0, 12, cloth(rope).torn(1));
        face(0x6E6A48, 0x7A5E48, 2, 2, 3).set(0, -1, 4);
        headBone.box(-1.4, 3.4, -5.95, 2, 1, 1, skin.shade(-1)).box(-3.4, 4.6, -4.72, 1, 3, 1, Coat.flat(ramp(0xD39A7C)));
        beard(grey, 6, 2, true);
        // None left on top; what there is, is tied at the back with a bit of bowstring.
        headBone.over(-4, 1.6, -1, 8, 5, 5, .5, grey.side(Paint.UP, NOTHING)).over(-4, 7, -4.5, 8, 1, 8, .12, skin.shade(1));
        Model.Bone tail = headBone.bone("tress", 0, 4, 4.2).joined();
        tail.over(-1, -5, -.5, 2, 6, 2, .2, grey.torn(2)).box(-1.2, -.6, -.7, 2, 1, 2, Coat.flat(rope));
        // The coat: the inside of it is rust red, with every seam to be seen, and where it turns over one sees what it used to be.
        Coat seams = lining.side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> w > 5 && u == w / 2 ? v % 2 == 0 ? rope[1] : rust[1] : w > 5 && v % 8 == 6 ? rust[1] : lining.at(f, x, y, z, u, v, w, h)), was = cloth(blue).ink("g", 0xC79A45);
        Model.Bone c1 = chestBone.bone("cloak", 0, 11, 3.8), c2 = c1.bone("cloak2", 0, -8, 0), c3 = c2.bone("cloak3", 0, -8, 0);
        c1.over(-6.5, -8, -.5, 13, 8, 1, .2, seams);
        c2.over(-7, -8, -.4, 14, 9, 1, .15, seams);
        c3.over(-7.5, -8, -.3, 15, 9, 1, .1, seams.bottom(1, was).torn(2));
        for (int i = 1; i >= -1; i -= 2) {
            Model.Bone a = pad(i);
            a.over(-2.4, -2, -3.4, 5, 5, 7, .55, 0, 0, i * -9, seams).box(i > 0 ? -2.9 : 1.9, -6, -4.6, 1, 8, 2, was.ink("g", 0xC79A45).on(Paint.NORTH, 0, 1, "g", ".", ".", "g", ".", ".", "g"));
            // Its sleeves have nobody in them.
            Model.Bone t = a.bone("empty", 2.2, -.6, 1.4).joined(), u = t.bone("cuff", 0, -7, 0).joined();
            t.box(-1.5, -7, -2, 3, 7, 4, 0, 0, 0, lining.shade(-1));
            u.box(-1.5, -6, -2, 3, 6, 4, lining).over(-1.5, -6, -2, 3, 2, 4, .35, was.band(0, 1, Coat.flat(ramp(0xC79A45))));
        }
        Model.Bone neck = chestBone.bone("collar", 0, 10.6, 2).joined().over(-5, 0, -1, 10, 3, 3, .5, was);
        // Short, broad and not clean.
        Model.Bone s = model.get("handR").bone("sword", 0, 0, 0);
        Coat steel = Coat.plate(ramp(0x8F969C));
        s.box(-.5, -.5, -2.4, 1, 1, 5, jack).box(-1, -1, 2.6, 2, 2, 2, steel.shade(-1)).box(-1, -3, -3.8, 2, 6, 2, steel.shade(-1)).box(-.5, -3.6, -2.6, 1, 1, 6, steel.shade(-2));
        s.cut(-.5, -2, -20, 1, steel.ink("e", steel.tones[5], steel.tones[3]),
                "       4444444444",
                "   ..............",
                " e.1111111 11111.",
                "eeeeee eeeeeeee..");
        // The good lantern.
        Model.Bone l = model.get("handL").bone("lantern", 0, -.4, 0);
        Coat iron = Coat.plate(ramp(0x5A5450));
        Paint light = Coat.glow(0xFFC466, 235);
        l.box(-.5, -2, -.5, 1, 2, 1, iron).box(-1.5, -3, -1.5, 3, 1, 3, iron).box(-2, -4, -2, 4, 1, 4, iron.shade(1)).box(-1.5, -8, -1.5, 3, 4, 3, light);
        for (int i = 0; i < 4; i++) l.box(i % 2 == 0 ? -2 : 1, -8, i < 2 ? -2 : 1, 1, 4, 1, iron);
        l.box(-2, -9, -2, 4, 1, 4, iron);
        Model.Bone n = model.get("handL").bone("knife", 0, 0, 0);
        n.box(-.5, -.5, -2, 1, 1, 4, jack).box(-1, -1, -3, 2, 2, 1, steel.shade(-1)).cut(-.5, -1, -10, 1, steel.ink("e", steel.tones[5]), "  ......", "eeeeeee.");
        // The coat, as he holds it: by the collar, and the rest of it in front of him.
        Model.Bone h = model.get("handL").bone("held", 0, 0, 0);
        h.over(-5, -15, -1, 10, 16, 1, .1, seams.torn(2)).over(-4, -14, -2, 8, 13, 1, .1, lining.shade(-1).torn(2)).box(-5, 0, -1.5, 10, 2, 2, was).box(5, -11, -1.4, 2, 11, 2, 0, 0, 8, lining).box(-7, -11, -1.4, 2, 11, 2, 0, 0, -8, lining);
        // What he sits on until somebody comes.
        Model.Bone seat = model.root("stool", 0, 0, 1);
        seat.box(-4, 7, -4, 8, 2, 8, wood).box(-3.5, 0, -3.5, 2, 7, 2, wood.shade(-1)).box(1.5, 0, -3.5, 2, 7, 2, wood.shade(-1)).box(-3.5, 0, 1.5, 2, 7, 2, wood.shade(-1)).box(1.5, 0, 1.5, 2, 7, 2, wood.shade(-1)).box(-3, 3, -2.9, 6, 1, 1, wood.shade(-2));
        model.mark("weak", chestBone, 0, 6, -3.8).mark("tip", s, 0, 0, -20).mark("root", s, 0, 0, -5).mark("tip 2", n, 0, 0, -10).mark("root 2", n, 0, 0, -3).mark("light", l, 0, -6, 0);
        ready();
        legs(3.4, 2);
        limbs.get(footL).readyFront = 3.4f;
        limbs.get(footR).readyFront = -3.2f;
        limbs.get(footR).readyOut = 2;
        limbs.get(footL).readyOut = 1.4f;
        // The light is held out at whoever comes, so that it is in their eyes and not in his; what is behind it is for later.
        arms(hand(8.4, -1.6, -1.6, 4, -40, 0), hand(8, 2.6, 1, 14, 14, -30), hand(8.6, 2.6, 0, 10, -30, -30),
                hand(-6.6, -1, -4, 0, 0, 0), hand(-4.4, 7.8, -9.4, 0, 0, 0), hand(-7, 2, -5, 0, 0, 0));
        stool = seat.index;
        lantern = l.index;
        knife = n.index;
        held = h.index;
        hung = new int[]{c1.index, model.get("emptyR").index, model.get("emptyL").index, pad(1).index, pad(-1).index, neck.index};
        hangCloak(8);
        dangle("emptyR", 0, -7, 0, 50, 4, 320, 60);
        dangle("emptyL", 0, -7, 0, 50, 4, 320, 60);
        dangle("cuffR", 0, -6, 0, 30, 4, 300, 60);
        dangle("cuffL", 0, -6, 0, 30, 4, 300, 60);
        dangle("ladle", 0, -9, 0, 60, 4, 340, 40);
        dangle("bag", 0, -4, 0, 70, 5, 340, 30);
        dangle("lanternL", 0, -8, 0, 60, 3, 420, 80);
        dangle("heldL", 0, -14, 0, 40, 4, 340, 60);
        dangle("tress", 0, -5, 0, 70, 6, 300, 50);
        dangle("beard", 0, -2, 0, 90, 7, 300, 20);
        size = new Size(.85, 2.1, 1.85).part("head", -4.6, -.6, -5.4, 9.2, 9.4, 9.6, 1.6).part("chest", -6, 0, -4, 12, 11.6, 8.4, 1).part("hip", -5, -13, -3.6, 10, 16, 7.6, .8);
        gestures(true);
        fights();
        ended(K);
    }

    private void fights() {
        // He swings it as one clears nettles.
        act(new Act("cut", .6, .76, 1.3, 2.9, 110).going(.44, .7, 1.1)).big(K)
                .key(.28, "chest 4 -30 -5 | hip 0 -14 0 | hip+ .6 -.6 1.8 | head -2 32 0 | handR@ 9 9.4 1 -30 76 -20 | handL@ -4 6 -7 0 0 0")
                .key(.46, "chest 6 -46 -8 | hip 2 -22 0 | hip+ 1 -1 2.4 | head -3 46 0 | handR@ 9.6 11.6 3 -40 110 -26 | footR@ 0 1.6 2")
                .key(.62, 'i', "chest -12 18 6 | hip -7 10 0 | hip+ -.4 -2.4 -3 | head 8 -14 0 | handR@ 3 5 -10.6 10 -4 -44 | footR@ 0 0 -17 | handL@ -8 5 -2 30 0 0")
                .key(.76, 'o', "chest -14 46 9 | hip -8 24 0 | hip+ -1 -3 -3 | head 9 -40 0 | handR@ -4 1.6 -8 72 -30 -50")
                .key(1.05, 's', "chest -9 34 6 | hip -5 16 0 | hip+ -.6 -2 -2 | head 6 -30 0 | handR@ -3 2.4 -7.6 60 -24 -40 | footL@ 0 0 -12");
        act(new Act("backcut", .52, .68, 1.25, 2.9, 120).going(.38, .6, .9)).big(K)
                .key(.2, "chest -6 40 6 | hip -3 20 0 | hip+ -.8 -2 1 | head 4 -34 0 | handR@ -5 3.6 -6.6 96 -10 96")
                .key(.38, "chest -6 52 8 | hip -3 24 0 | hip+ -1 -2.4 1.6 | head 4 -44 0 | handR@ -6 4.4 -5 110 -6 100 | footL@ 0 1 2")
                .key(.54, 'i', "chest -2 -8 -3 | hip -3 -4 0 | hip+ .5 -2 -2.4 | head 1 6 0 | handR@ 5 7 -10.4 -8 4 88 | footL@ 0 0 -13")
                .key(.68, 'o', "chest 7 -46 -8 | hip 1 -20 0 | hip+ 1.2 -.8 -2 | head -4 40 0 | handR@ 10 9.6 -1 -90 30 76")
                .key(.98, 's', "chest 4 -34 -5 | hip 0 -14 0 | head -2 30 0 | handR@ 9.6 7 -1 -60 20 20 | footR@ 0 0 -12");
        // Under the lantern, where one was not looking.
        act(new Act("gut", .7, .84, 1.45, 3.1, 34).going(.56, .74, 1.7)).big(K)
                .key(.3, "chest -6 -20 -4 | hip 0 -12 0 | hip+ .6 -3 2 | head 4 26 0 | handR@ 8 -1 2 -14 4 80 | handL@ -3 10.4 -8.6 0 0 0")
                .key(.56, "chest -8 -32 -6 | hip 0 -18 0 | hip+ 1 -4 3 | head 6 40 0 | handR@ 8.4 -1.6 4.4 -16 8 90 | handL@ -2.6 11.6 -8.6 0 0 0 | footL@ 0 .8 0")
                .key(.72, 'i', "chest -14 24 0 | hip -10 12 0 | hip+ 0 -3.6 -5 | head 16 -28 0 | handR@ 4 4.4 -13 -22 16 90 | footL@ 0 0 -26 | handL@ -8 6 0 30 0 0")
                .key(.84, 'o', "chest -15 28 0 | hip -10 14 0 | hip+ 0 -3.4 -5.6 | head 17 -32 0 | handR@ 4 5.4 -13.4 -22 20 90")
                .key(1.14, 's', "chest -6 8 0 | hip -3 4 0 | hip+ 0 -2 -1.4 | head 6 -10 0 | handR@ 7 3 -6 -10 10 30 | footR@ 0 0 -24");
        // Overarm with the light itself. Hot iron, and a good deal of lamp oil.
        act(new Act("lantern", .78, .92, 1.6, 2.7, 80).going(.6, .82, 1.3)).big(K)
                .key(.34, "chest 6 24 5 | hip 0 12 0 | hip+ -.6 0 1.6 | head -3 -26 0 | handL@ -9 12 1 30 60 0 | handR@ 7 4 -4 0 30 0")
                .key(.6, "chest 12 36 8 | hip 3 18 0 | hip+ -1 .4 2.4 | head -6 -38 0 | handL@ -9.4 15.6 4 40 110 0 | footL@ 0 2 -1")
                .key(.79, 'i', "chest -16 -20 -5 | hip -8 -10 0 | hip+ 0 -3 -4 | head 12 18 0 | handL@ -2 5.6 -12 -10 10 0 | footL@ 0 0 -20")
                .key(.92, 'o', "chest -20 -34 -7 | hip -10 -14 0 | hip+ 0 -3.6 -4 | head 14 30 0 | handL@ 3.6 .6 -9.6 -40 -30 0")
                .key(1.2, 's', "chest -12 -22 -4 | hip -5 -8 0 | hip+ 0 -2 -2 | head 8 20 0 | handL@ 1 2 -8.6 -20 0 0 | footR@ 0 0 -18");
        // The flat of a boot.
        act(new Act("boot", .58, .7, 1.25, 2.2, 50).going(.44, .6, .7)).big(K)
                .key(.3, "chest 6 -12 0 | hip 4 -14 0 | hip+ -1 -.6 1.4 | head -4 18 0 | handR@ 9 7 0 -20 30 0 | footR@ -1 5 -6 0 20")
                .key(.44, "chest 10 -14 0 | hip 8 -16 0 | hip+ -1.4 0 2 | head -8 20 0 | handR@ 10 8 2 -30 40 0 | footR@ -2 9 -6 0 40")
                .key(.58, 'i', "chest 18 4 0 | hip 12 0 0 | hip+ -1 .2 -2 | head -14 0 0 | handR@ 10 9 4 -40 50 0 | footR@ -3 9.6 -18 0 76")
                .key(.7, 'o', "chest 16 4 0 | hip 10 0 0 | hip+ -1 0 -2.4 | head -12 0 0 | footR@ -3 9 -18.4 0 74")
                .key(.94, 's', "chest -4 0 0 | hip 0 0 0 | hip+ 0 -2 -2 | head 2 0 0 | handR@ 8 4 -3 0 20 0 | footR@ 0 0 -14 0 0");
        // Whoever has got round behind him has found the other end of a mule.
        act(new Act("heel", .52, .64, 1.25, 2.6, 90)).big(K)
                .key(.22, "chest -6 20 0 | hip -2 10 0 | hip+ 0 -1.4 -1 | head 0 56 0 | handR@ 9 6 -3 -20 40 0 | handL@ -6 6 -6 0 20 0 | footR@ 0 3 -3 0 10")
                .key(.4, "chest -16 20 0 | hip -8 10 0 | hip+ -1 -1 -2 | head 6 70 0 | handR@ 10 7 -5 -20 50 0 | footR@ -1 7 -5 0 30")
                .key(.53, 'i', "chest -42 12 0 | hip -24 4 0 | hip+ -1.4 -.4 -4 | head 20 70 0 | handR@ 9 5 -9 0 30 0 | handL@ -7 5 -9 0 10 0 | footR@ -2 10 17 0 -80 | jaw -20 0 0")
                .key(.65, 'o', "chest -44 12 0 | hip -24 4 0 | head 20 72 0 | footR@ -2 10 18 0 -80")
                .key(.9, 's', "chest -10 6 0 | hip -3 2 0 | hip+ 0 -1.6 0 | head 4 24 0 | footR@ 0 0 3 0 0 | jaw 0 0 0");
        // It looks exactly like the cut, as far as it goes.
        act(new Act("sham", .5, .5, .66, 0, 0)).big(K).holds(.1, .12)
                .key(.22, "chest 6 -18 -5 | hip 2 -10 0 | hip+ .4 -.8 1.4 | head -3 22 0 | handR@ 8 10.6 -2 -24 80 -20")
                .key(.44, "chest 8 -26 -6 | hip 2 -16 0 | hip+ .6 -1 2 | head -4 32 0 | handR@ 8 13 0 -28 116 -24 | footR@ 0 1 -1")
                .key(.6, 'o', "chest 4 -20 -4 | hip 2 -14 0 | hip+ -.6 -.6 1.8 | head -2 24 -8 | handR@ 8.4 11 -1 -26 92 -20 | footR@ 0 2 -2");
        // The short one goes, and there is another in his sleeve. There always is.
        act(new Act("toss", .62, .68, 1.3, 0, 0)).big(K)
                .key(.3, "chest 4 28 4 | hip 0 14 0 | hip+ -.4 -.6 1.4 | head -2 -28 0 | handL@ -8.4 11 1 20 70 0 | handR@ 8 5 -4 -10 40 -20")
                .key(.46, 's', "chest 9 38 6 | hip 2 18 0 | hip+ -.8 0 2 | head -6 -38 0 | handL@ -8.6 14 4 24 110 0 | footL@ 0 1.4 -1")
                .key(.63, 'i', "chest -12 -18 -4 | hip -6 -10 0 | hip+ 0 -1.6 -3 | head 9 18 0 | handL@ -2.4 9 -12.4 -6 6 0 | footL@ 0 0 -11")
                .key(.78, 'o', "chest -15 -30 -5 | hip -7 -14 0 | hip+ 0 -2 -3.2 | head 11 28 0 | handL@ 2.6 4 -10 -30 -30 0")
                .key(1.02, 's', "chest -6 -10 0 | hip -2 -4 0 | head 4 8 0 | handL@ -4 3 -6 0 0 0 | footR@ 0 0 -10");
        // He drags his heel back through it first. Then it is in the air.
        act(new Act("sand", .74, .86, 1.5, 0, 0)).big(K)
                .key(.3, "chest -8 14 4 | hip 0 10 0 | hip+ -1 -2 0 | head 2 -14 0 | footR@ 1 .4 5 0 14 | handR@ 9 5 0 -20 20 0")
                .key(.58, 's', "chest -10 18 5 | hip 2 14 0 | hip+ -1.4 -2.6 .6 | head 4 -18 0 | footR@ 1.4 .6 8 0 -24 | handR@ 9.6 6 2 -30 30 0")
                .key(.74, 'i', "chest 10 -8 -3 | hip 10 -8 0 | hip+ -1 -.6 -1 | head -6 8 0 | footR@ -1 5 -13 0 58 | handR@ 10 9 3 -50 50 0")
                .key(.86, 'o', "chest 14 -10 -4 | hip 12 -10 0 | hip+ -1 0 -1 | head -8 10 0 | footR@ -1.4 8 -14 0 70")
                .key(1.14, 's', "chest -4 0 0 | hip 0 0 0 | hip+ 0 -1.6 0 | head 2 0 0 | footR@ 0 0 -5 0 0 | handR@ 8 4 -2 0 16 -10");
        // The short one first, because it is not the one that is being looked at.
        act(new Act("stick", .5, .6, 1.1, 2.2, 50).going(.36, .52, 1)).big(K)
                .key(.2, "chest -4 20 4 | hip 0 10 0 | hip+ 0 -2 1 | head 2 -18 0 | handL@ -9 4 1 10 10 -90 | handR@ 8 6 -3 -10 50 -20")
                .key(.36, "chest -4 28 5 | hip 0 14 0 | hip+ 0 -2.6 1.6 | head 2 -26 0 | handL@ -9.4 4.6 3 14 12 -90")
                .key(.52, 'i', "chest -12 -22 -3 | hip -8 -12 0 | hip+ 0 -2.4 -3.6 | head 8 20 0 | handL@ -2.6 7 -12.6 14 10 -90 | footL@ 0 0 -15")
                .key(.6, 'o', "chest -13 -26 -4 | hip -8 -14 0 | hip+ 0 -2.6 -4 | head 9 24 0 | handL@ -2.4 7 -13 12 10 -90")
                .key(.84, 's', "chest -6 -10 0 | hip -3 -4 0 | hip+ 0 -2 -1 | head 4 8 0 | handL@ -5 6 -8 4 20 -60 | footR@ 0 0 -14");
        // Both at once, from outside in.
        act(new Act("shears", .82, .98, 1.8, 2.8, 120).going(.64, .86, 1.6)).big(K)
                .key(.34, "chest 4 0 0 | hip+ 0 -1 1.6 | head -2 0 0 | handR@ 11 9 0 -50 40 60 | handL@ -11 9 0 50 40 -60")
                .key(.64, "chest 12 0 0 | hip 3 0 0 | hip+ 0 -1.4 3 | head -8 0 0 | handR@ 13 11 4 -90 40 80 | handL@ -13 11 4 90 40 -80 | footL@ 0 2 -2 | jaw -20 0 0")
                .key(.83, 'i', "chest -16 0 0 | hip -9 0 0 | hip+ 0 -3 -4.6 | head 12 0 0 | handR@ 4 6 -12 20 0 90 | handL@ -4 7.6 -11.6 -20 0 -90 | footL@ 0 0 -24 | jaw -34 0 0")
                .key(.98, 'o', "chest -20 0 0 | hip -10 0 0 | hip+ 0 -3.6 -5 | head 16 0 0 | handR@ -3 4.4 -9.6 80 -10 90 | handL@ 3 7 -9 -80 -10 -90")
                .key(1.34, 's', "chest -10 0 0 | hip -4 0 0 | hip+ 0 -2.4 -2 | head 8 0 0 | handR@ 4 3.4 -8 20 10 20 | handL@ -4 5 -8 -20 10 -20 | footR@ 0 0 -22 | jaw 0 0 0");
        // His whole weight, shoulder first, for whoever stands behind something.
        act(new Act("shoulder", .74, .9, 1.6, 1.9, 60).going(.5, .84, 2.9)).big(K)
                .key(.26, "chest -6 10 0 | hip -4 6 0 | hip+ 0 -3.4 2 | head 6 -10 0 | handL@ -2 6 -6 -50 40 0 | handR@ 8 0 3 0 -20 0")
                .key(.5, "chest -14 30 -6 | hip -8 20 0 | hip+ 0 -4.4 2.6 | head 12 -36 0 | handL@ -1 6.4 -5.6 -70 50 0 | handR@ 8.4 .6 4 0 -30 0 | footR@ 0 0 2")
                .key(.74, 'i', "chest -20 58 -12 | hip -10 30 0 | hip+ 0 -3 -6 | head 16 -66 0 | footR@ 0 0 -36 | footL@ 0 0 -28")
                .key(.9, 'o', "chest -14 62 -14 | hip -8 30 0 | hip+ 0 -2 -6.6 | head 12 -70 0")
                .key(1.2, 's', "chest -6 20 -4 | hip -3 10 0 | hip+ 0 -2 -1 | head 4 -24 0 | handL@ -5 5 -7 0 20 0 | footL@ 0 0 -46 | footR@ 0 0 -44");
        // The coat leaves his hand open, collar last.
        act(new Act("coat", .84, .94, 1.7, 0, 0)).big(K)
                .key(.3, "chest 0 26 4 | hip 0 12 0 | hip+ -.6 -1.4 1 | head 0 -24 0 | handL@ -9 4 2 40 0 0 | handR@ 7 1 -3 0 -10 0")
                .key(.64, "chest 4 52 8 | hip 2 24 0 | hip+ -1 -1.6 2 | head -2 -48 0 | handL@ -10 7 6 80 20 0 | footL@ 0 1 2")
                .key(.84, 'i', "chest -10 -18 -4 | hip -6 -10 0 | hip+ 0 -2 -3.4 | head 6 16 0 | handL@ -3 10 -12.6 0 40 0 | footL@ 0 0 -12")
                .key(.98, 'o', "chest -12 -30 -6 | hip -6 -14 0 | hip+ 0 -2 -3.6 | head 8 28 0 | handL@ 2 8 -11.6 -30 20 0")
                .key(1.3, 's', "chest -4 -10 0 | hip -2 -4 0 | head 2 8 0 | handL@ -3 5 -8 0 20 0 | footR@ 0 0 -11");
        // Up, and the stool goes the other way.
        act(new Act("wake", 9, 9, 1.9, 0, 0).going(.4, 1.1, 1.2)).big(K).holds(.02, .3)
                .key(.02, "hip+ 0 -5.4 1.2 | hip -6 0 0 | chest -14 0 0 | head 12 0 0 | footR@ 2.4 0 -6 | footL@ -2.2 0 -4 | handR@ 6 -4.6 -9 20 -10 0 | handL@ -5.4 -4 -8 0 0 0")
                .key(.34, 's', "hip+ 0 -5.8 -1 | hip -12 0 0 | chest -26 0 0 | head 18 0 0 | handR@ 6 -5 -8 20 -10 0")
                .key(.6, "hip+ 0 -1.4 -2 | hip -8 4 0 | chest -10 8 0 | head 8 -8 0 | footR@ 2 0 -6 | footL@ -2 0 -12 | stool 0 0 0 | stool+ 0 0 0 | handR@ 8 1 -4 0 0 -20")
                .key(.8, 'o', "hip+ 0 0 -1 | hip 2 0 0 | chest 8 -12 0 | head 4 10 0 | footR@ 2 4 6 0 -30 | stool -60 10 20 | stool+ 2 6 16 | handL@ -6 6 -6 0 0 0")
                .key(1.1, "hip+ 0 -1 0 | chest -2 -10 0 | hip 0 0 0 | head 2 8 0 | footR@ 1 0 -14 0 0 | stool -170 30 30 | stool+ 5 3.4 40")
                .key(1.4, 's', "chest 0 0 0 | head 4 0 -6 | stool -180 34 0 | stool+ 6 1 48 | handL@ -5 9 -8 0 0 0 | handR@ 8 2 0 10 10 -20 | footL@ 0 0 -19 | footR@ 0 0 -19");
        // The good one. He looks at it, and then it goes past whoever it is for; and two fingers in his mouth.
        act(new Act("turn2", 9, 9, 3, 0, 0)).big(K).holds(.12, .3)
                .key(.4, 's', "chest -4 4 0 | head -6 -14 4 | handL@ -3 8 -8 0 20 0 | handR@ 8 0 -1 0 -20 0 | hip+ 0 0 1")
                .key(.9, "chest 14 34 8 | hip 4 18 0 | hip+ -1 .4 3 | head -6 -34 0 | handL@ -9.4 16 5 40 110 0 | footL@ 0 3 -1")
                .key(1.1, 'i', "chest -18 -22 -5 | hip -8 -10 0 | hip+ 0 -2.6 -4 | head 12 18 0 | handL@ -2 7 -12.6 -10 20 0 | footL@ 0 0 -12 | jaw -24 0 0")
                .key(1.24, 'o', "chest -22 -34 -7 | hip -9 -14 0 | hip+ 0 -3 -4 | head 16 30 0 | handL@ 3 2 -10 -30 -20 0")
                .key(1.7, 's', "chest 2 0 0 | hip 0 0 0 | hip+ 0 0 0 | head 8 0 0 | handL@ -1.4 11.4 -6.6 -60 50 0 | jaw 0 0 0 | footL@ 0 0 -4")
                .key(1.9, 'o', "chest 10 0 0 | chest+ 0 .4 0 | head 22 0 0 | handL@ -1.2 12 -6.8 -60 54 0 | jaw -8 0 0")
                .key(2.3, "chest 6 0 0 | head 18 0 0 | handL@ -1.2 11.8 -6.8 -60 54 0")
                .key(2.56, 's', "chest -4 10 0 | chest+ 0 0 0 | head 2 -8 0 | handL@ -6 -.6 -1 0 -40 0 | jaw 0 0 0")
                .key(2.8, 'o', "chest 0 0 0 | head 0 0 0 | handL@ -6 6 -8 0 20 -40");
        // Off his shoulders with it, and round his fist.
        act(new Act("turn3", 9, 9, 2.4, 0, 0)).big(K).holds(.12, .3)
                .key(.35, 's', "chest -14 0 0 | hip+ 0 -2 1 | head -4 0 0 | handL@ 1 9 -5 -70 40 0 | handR@ 7 0 -2 0 -20 0 | jaw -16 0 0")
                .key(.8, 'o', "chest 8 -14 0 | hip+ 0 0 0 | head 2 10 0 | handL@ 3 11.6 -3 -90 50 0")
                .key(1.1, 'o', "chest 4 40 6 | hip 0 16 0 | head 2 -34 0 | handL@ -11 11 -1 40 50 0 | jaw -30 0 0")
                .key(1.5, 's', "chest -4 10 0 | head 2 -8 0 | hip+ 0 -1.6 0 | handL@ -9 6 -7 20 20 0 | handR@ 9 6 -2 -20 50 0 | jaw 0 0 0")
                .key(2, 's', "chest -2 0 0 | head 0 0 0 | handL@ -5 8 -9 0 0 0");
        act(new Act("pick", 9, 9, 1.5, 0, 0)).big(K).holds(.12, .25)
                .key(.45, 's', "chest -46 0 0 | hip -14 0 0 | hip+ 0 -5 -1 | head 34 0 0 | handL@ -3 -4 -11 0 -30 0 | handR@ 9 2 3 0 20 0 | footL@ 0 0 -6")
                .key(.75, "chest -44 0 0 | hip+ 0 -5 -1 | head 30 0 0")
                .key(1.15, 'o', "chest 4 10 0 | hip 0 0 0 | hip+ 0 0 0 | head 0 -10 0 | handL@ -8 9 -7 20 20 0 | footL@ 0 0 0");
        act(new Act("yield", 9, 9, 2.4, 0, 0)).big(K).holds(.08, .5)
                .key(.25, 'o', "chest 14 -16 -6 | hip 4 0 0 | hip+ 1 -1 3 | head 14 10 -8 | handR@ 11 9 1 -60 50 0 | handL@ -10 8 0 40 40 0 | jaw -36 0 0 | footR@ 1 0 6")
                .key(.7, 'i', "chest -24 8 4 | hip -6 0 0 | hip+ 0 -6 1 | head -6 0 4 | handR@ 8 -2 -5 0 -30 0 | handL@ -7 -3 -6 0 -40 0 | footR@ .8 0 6 0 -72 | footL@ -1.2 0 -5 | jaw -20 0 0")
                .key(.95, 'o', "chest -38 0 0 | hip+ 0 -7.2 1 | head -20 0 0 | handR@ 6.6 -5 -6 0 -40 0 | handL@ -4 -5 -8 0 -50 0 | jaw -10 0 0")
                .key(1.7, 's', "chest -22 0 0 | hip+ 0 -6.8 1 | head 4 0 0 | handR@ 6 -6 -5 0 -50 0 | handL@ -2.6 -6 -8 0 -20 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        int had = m.lost;
        float k = s.ready * (1 - s.rooted) * (1 - s.dead) * (1 - Ease.clamp(m.broken));
        if ((had & IN_HAND) != 0) {
            // The coat in front, and one does not see what goes on behind it.
            Orla.to(s, handL, -4, 9, -10, k, 0, 0, 0);
            Orla.to(s, handR, 8, .6, 3, k, 0, 10, 60);
        } else if ((had & KNIFE) != 0) {
            turn(p, chest, 0, 24 * k, 0);
            turn(p, head, 0, -18 * k, 0);
            move(p, hip, 0, -.8 * k, 0);
            float weave = wave(m.time * .9f);
            Orla.to(s, handL, -5.4, 6 + weave * .7, -8.6, k, 20, 16, -40);
            Orla.to(s, handR, 7, 6.6 - weave * .7, -5.6, k, -16, 48, -20);
        }
        float g = m.guard * k;
        if (g > 0) {
            Orla.to(s, handR, 2, 8, -9, g, 60, 20, 60);
            turn(p, chest, 2 * g, 6 * g, 0);
            move(p, hip, 0, -1 * g, .8 * g);
        }
    }

    @Override
    protected void mood(Pose p, Motion m, State s) {
        if (m.mood != Motion.SIT) {
            super.mood(p, m, s);
            return;
        }
        // On a stool, elbows on his knees, and the light between his feet.
        float k = Ease.soft(m.moodIn) * (1 - s.dead), slow = wave(m.time * .11f);
        move(p, hip, 0, -5.2 * k, 1.2 * k);
        turn(p, hip, -6 * k, 0, 0);
        turn(p, chest, (-15 + slow * 2) * k, slow * 4 * k, 0);
        turn(p, head, 14 * k, 0, 0);
        foot(s, footR, 2.4f * k, 0, -7 * k, 0);
        foot(s, footL, -2.2f * k, 0, -4.4f * k, 0);
        Orla.to(s, handR, 6, -4.6, -9, k, 20, -6, -90);
        Orla.to(s, handL, -8, -.6, -9, k, 0, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        boolean sits = m.mood == Motion.SIT && m.moodIn > .02f || m.act != null && m.act.name.equals("wake");
        if (!sits) Orla.hide(p, stool);
        int had = m.lost;
        if ((had & DARK_NOW) != 0) Orla.hide(p, lantern);
        if ((had & KNIFE) == 0 || (had & IN_HAND) != 0) Orla.hide(p, knife);
        if ((had & IN_HAND) == 0) Orla.hide(p, held);
        if ((had & NO_COAT) != 0) for (int b : hung) Orla.hide(p, b);
    }
}
