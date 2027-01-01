package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Three blocks of bad temper in the awning of a cheese stall, with a cartwheel for a shoulder and a young oak to hit people with. */
public final class Ogre extends Biped {
    public Ogre() {
        super("ogre");
        walkSpeed = 1.5f;
        runSpeed = 4.2f;
        walkStride = 2.3f;
        runStride = 3.8f;
        walkLift = 4;
        runLift = 6;
        walkDown = .66f;
        runDown = .5f;
        hunch = 14;
        readyHunch = 20;
        runHunch = 26;
        knees = 1;
        readyKnees = 2.5f;
        runKnees = 2;
        bob = 1.6f;
        runBob = 2.4f;
        sway = 2.6f;
        twist = 9;
        swing = 6;
        runSwing = 9;
        restless = .8f;
        breath = 1.6f;
        int[] tone = Coat.ramp(0xA08A62, .8), iron = Coat.ramp(0x74767C), rust = Coat.ramp(0x7A4A30);
        Coat skin = Coat.skin(tone), hide = Coat.leather(Coat.ramp(0x5E4030)), rope = Coat.mail(Coat.ramp(0xA88A54));
        Coat cream = Coat.cloth(Coat.ramp(0xC8B890)), red = Coat.cloth(Coat.ramp(0xA8402E));
        // The awning, striped.
        Paint stripe = (f, x, y, z, u, v, w, h) -> (Math.floorMod((f == Paint.WEST || f == Paint.EAST ? z : x) + 40, 8) < 4 ? cream : red).at(f, x, y, z, u, v, w, h);
        Coat awning = Coat.cloth(Coat.ramp(0xC8B890)).side(Coat.ALL, stripe).side(Coat.ROUND, stripe).side(Paint.UP, stripe);
        Model.Bone hip = model.root("hip", 0, 17, 0);
        hip.box(-8, -4, -6, 16, 8, 12, awning);
        hip.over(-8.5, 2, -6.5, 17, 2, 13, .5, rope);
        hip.box(-2, 1, -8, 4, 4, 1, Coat.plate(Coat.ramp(0xB08A3A)).on(Paint.NORTH, 1, 1, "11", "11"));
        Model.Bone flap = hip.bone("flap", 0, 0, -6.6);
        flap.over(-6, -11, -.5, 12, 12, 1, .1, awning.torn(3));
        Model.Bone tails = hip.bone("tails", 0, 0, 6.6);
        tails.over(-7, -12, -.5, 14, 13, 1, .1, awning.torn(3));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", 5, -1, 0);
            leg.box(-3.5, -8, -3.5, 7, 10, 7, skin.shade(-1));
            Model.Bone shin = leg.bone("shin", 0, -7.5, 0);
            shin.box(-3, -6, -3, 6, 8, 6, skin).over(-3, -5, -3, 6, 4, 6, .4, hide.band(1, 1, rope).band(3, 1, rope));
            Model.Bone foot = shin.bone("foot", 0, -6, 0);
            foot.box(-4, -2.5, -8, 8, 4, 11, skin.ink("nd", 0xCDBF92, 0x5E4A34).on(Paint.NORTH, 0, 1, "nn.nn.nn", "nn.nn.nn", "dddddddd").on(Paint.UP, 0, 0, "..d..d..", "..d..d.."));
        }
        // Belly first, then the rest of him.
        Model.Bone chest = hip.bone("chest", 0, 4, 0);
        // The goblins have been at it with a pot of paint. Nobody has told him.
        chest.box(-9, -2, -8, 18, 11, 15, skin.ink("nrwk", tone[1], 0x9C3428, 0xE8DEC2, 0x2A1C1A).on(Paint.NORTH, 1, 1,
                "..rrr......rrr..", ".rwwwr....rwwwr.", ".rwkkr....rkkwr.", "..rrr..nn..rrr..", ".......n........", "rr............rr", "rrwrrwrrwrrwrrwr", ".rwkrwkrwkrwkrw.", "..rrrrrrrrrrrr.."));
        chest.box(-10, 8, -6.5, 20, 10, 12, skin.on(Paint.NORTH, 3, 5, "1............1", ".1111....1111."));
        chest.box(-8, 17, -4, 16, 3, 9, skin.shade(-1));
        chest.over(-10, 8, -6.5, 20, 3, 12, .6, 0, 0, 22, hide.band(1, 1, rope).open());
        // Old stitches.
        chest.box(3, 12, -7, 5, 1, 1, 0, 0, 24, Coat.flat(Coat.ramp(0x7A3A32)).ink("k", 0x2A2018).on(Paint.NORTH, 0, 0, ".k.k."));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone arm = chest.side(i, "arm", 11.5, 15, 0);
            arm.box(-3, -11, -3.5, 7, 14, 7, skin);
            Model.Bone fore = arm.bone("fore", .5, -10.5, 0);
            fore.box(-3.5, -9, -3.5, 7, 11, 7, skin).over(-3.5, -9, -3.5, 7, 5, 7, .5, hide.band(1, 1, rope).band(3, 1, rope));
            Model.Bone hand = fore.bone("hand", 0, -11, 0);
            hand.box(-4, -3.5, -4, 8, 7, 8, skin.ink("n", 0xCDBF92).on(Paint.NORTH, 0, 2, "0.0.0.0.", "n.n.n.n.").on(Paint.WEST, 1, 2, "1.1.1.", "1.1.1."));
        }
        // The wheel.
        Model.Bone wheel = model.get("armL").bone("wheel", 5, 1, 0).turned(0, 0, 14);
        Coat elm = Coat.wood(Coat.ramp(0x8A6238));
        wheel.cut(-1, -8, -8, 2, elm.ink("ih", iron[3], iron[4]),
                "     iiiiii     ", "   ii......ii   ", "  i....  ....i  ", " i..    ..  ..i ", " i. .   ..   .i ", "i.   .  ..  . .i", "i.    . .. .  .i", "i......hhhh...ii", "ii...hhhh......i", "i.  . .. .    .i", "i. .  ..  .   .i", " i.   ..   . .i ", " i..  ..    ..i ", "  i....  ....i  ", "   ii......ii   ", "     iiiiii     ");
        wheel.box(-1.5, -2, -2, 4, 4, 4, Coat.plate(iron));
        model.get("armR").over(-3, -2, -3.5, 7, 5, 7, .7, Coat.fur(Coat.ramp(0x4E3A34)).torn(2));
        // A small head, low, with everything in it pushed to the front.
        Model.Bone h = chest.bone("head", 0, 17, -7);
        int eye = 0xB0FFB43A;
        Coat face = skin.ink("ekw", eye, 0x1A1310, 0xD8C89A);
        h.box(-5, -2, -7, 10, 9, 9, face.on(Paint.NORTH, 0, 0, "..........", "..5....5..", "1111..1111", "1ek0..0ke1", "1ee1..1ee1", ".11....11."));
        h.box(-5.5, 4, -8, 11, 2, 2, skin.shade(1).on(Paint.NORTH, 4, 0, "00", ".."));
        h.box(-1.5, 0, -9, 3, 3, 2, skin.shade(1).on(Paint.NORTH, 0, 1, "...", "0.0"));
        h.box(-3.5, 6.5, -5, 7, 2, 6, Coat.fur(Coat.ramp(0x3A2E2A))).cut(-.5, 8, -4, 1, Coat.fur(Coat.ramp(0x3A2E2A)), " .. . ", "......");
        h.box(-2, 6, -7.5, 2, 4, 2, 16, 0, 6, Coat.bone(Coat.ramp(0xC2AE7E))).box(-2, 9.4, -8.3, 1, 2, 1, 16, 0, 6, Coat.bone(Coat.ramp(0xD8C89A)));
        Model.Bone jaw = h.bone("jaw", 0, -.5, -1).joined();
        jaw.box(-6, -4, -8, 12, 4, 9, face.on(Paint.UP, 0, 0, "............", ".kkkkkkkkkk.", ".kkkkkkkkkk.", ".kkkkkkkkkk.", ".kkkkkkkkkk.").on(Paint.NORTH, 0, 0, "555555555555"));
        Coat tusk = Coat.bone(Coat.ramp(0xDCCB9A));
        jaw.box(-6.4, -.5, -8.4, 2, 4, 2, tusk).box(4.4, -.5, -8.4, 2, 3, 2, tusk).box(-2, -.5, -8, 1, 1, 1, tusk).box(1, -.5, -8, 1, 1, 1, tusk);
        Model.Bone lids = h.bone("lids", 0, 4.1, -7.1).joined();
        lids.over(-4, -2, 0, 3, 2, 1, .03, skin.shade(-1)).over(1, -2, 0, 3, 2, 1, .03, skin.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone ear = h.side(i, "ear", 5, 2, -2).joined().turned(0, -20, -8);
            ear.box(0, -1.5, -.5, 3, 4, 1, skin).box(3, -.5, -.5, 1, 2, 1, skin.shade(-1));
            if (i < 0) ear.box(1, -3, -.8, 1, 2, 2, Coat.plate(Coat.ramp(0xB08A3A)));
        }
        // An oak that was in the way. It still has leaves on.
        Model.Bone club = model.get("handR").bone("club", 0, 0, 0);
        Coat bark = Coat.shaft(Coat.ramp(0x5E4634)), cut = Coat.flat(Coat.ramp(0xB89058)).ink("r", 0x8A6238).on(Paint.NORTH, 1, 1, "rrrrrr", "r....r", "r.rr.r", "r.rr.r", "r....r", "rrrrrr");
        club.box(-1.5, -1.5, -8, 3, 3, 19, bark).box(-2.5, -2.5, -24, 5, 5, 17, bark).box(-4, -4, -38, 8, 8, 15, bark.side(Paint.NORTH, cut)).box(-2, -2, 9, 4, 4, 3, bark.shade(-1));
        club.box(2, 3, -30, 2, 6, 2, 26, 0, -18, bark).box(-6, -5, -27, 2, 5, 2, -20, 0, -40, bark).box(3, -2, -20, 5, 2, 2, 0, 20, 0, bark).box(-1, 3, -18, 2, 4, 2, 30, 0, 0, bark);
        club.over(-1.5, -1.5, -4, 3, 3, 8, .4, hide.band(1, 1, rope));
        Coat leaf = Coat.fur(Coat.ramp(0xB0642A));
        club.box(2.5, 8, -33, 4, 3, 4, 20, 10, 0, leaf).box(6.5, -3, -22, 3, 4, 4, 0, 30, 10, leaf.shade(-1));
        club.box(-4.6, 0, -34, 1, 1, 3, Coat.flat(iron)).box(3.8, -2, -30, 1, 1, 3, Coat.flat(iron)).box(-1, 3.8, -35, 1, 1, 2, Coat.flat(iron));
        model.mark("tip", club, 0, 0, -38).mark("root", club, 0, 0, -16).mark("mouth", h, 0, -1, -9).mark("eyes", h, 0, 2, -8).mark("hand", model.get("handL"), 0, 0, -4).mark("weak", chest, 0, 9.5, -7);
        ready();
        legs(8, 3);
        limbs.get(footR).readyOut = limbs.get(footL).readyOut = 2.5f;
        limbs.get(footL).readyFront = 4;
        limbs.get(footR).readyFront = -3;
        // Ready, the oak is out at his side, where one sees all of it, but not so far that it looks like the beginning of his swipe.
        arms(hand(17, -5, -4, 0, -24, 0), hand(18, 1, -5, -22, 14, 0), hand(18, 0, -2, 0, 4, 0), hand(-17, -6, -4, 0, 0, 0), hand(-15, 0, -12, 0, 20, 0), hand(-18, 0, -4, 0, 0, 0));
        twoHands("clubR", 0, 0, 8, 0);
        dangle("flap", 0, -11, 0, 26, 3.5, 300, 50);
        dangle("tails", 0, -12, 0, 26, 3.5, 300, 60);
        dangle("earR", 3, 0, 0, 260, 10, 60, 30);
        dangle("earL", 3, 0, 0, 260, 10, 60, 30);
        behind(.05, "head");
        size = new Size(1.7, 2.9, 2.4).part("head", -6, -5, -9, 12, 16, 12, 1.7).part("chest", -10, -2, -8, 20, 22, 15, 1).part("hip", -8, -18, -7, 16, 24, 14, .9);

        // Up behind his head with both hands, a breath, and down.
        act(new Act("club", 1.15, 1.3, 2.3, 3.6, 40).going(1, 1.2, .8))
                .key(.35, "chest 6 -14 0 | hip+ 0 -2 3 | head -4 10 0 | handR@ 10 14 -10 0 70 0 | #grip .6")
                .key(.75, "chest 26 -8 0 | hip 6 0 0 | hip+ 0 1 6 | head -16 6 0 | handR@ 8 27 0 0 125 0 | #grip 1 | jaw -10 0 0 | footL@ 0 1 -3")
                .key(1.02, "chest 30 -8 0 | hip 8 0 0 | hip+ 0 1.6 7 | head -20 6 0 | handR@ 8 28 2 0 146 0 | #grip 1 | jaw -26 0 0 | footL@ 0 3 -6 0 10")
                .key(1.16, 'i', "chest -10 4 0 | hip -5 0 0 | hip+ 0 -4 -6 | head 14 0 0 | handR@ 4 -2 -20 0 -8 0 | #grip 1 | jaw -30 0 0 | footL@ 0 0 -17 0 0 | footR@ 0 0 0")
                .key(1.2, 'l', "chest -14 4 0 | hip+ 0 -6 -6.5 | handR@ 4 -3.5 -20 0 -11 0")
                .key(1.29, 'o', "chest -11 4 0 | hip+ 0 -4.6 -6 | handR@ 4 -1 -20 0 -3 0")
                .key(1.4, 's', "chest -13 4 0 | hip+ 0 -5.4 -6 | handR@ 4 -3 -20 0 -10 0")
                .key(1.8, 's', "chest -12 4 0 | hip+ 0 -5 -5.6 | head 8 0 0 | handR@ 4 -3 -20 0 -10 0 | #grip 1 | jaw -14 0 0 | footR@ 0 0 -1")
                .key(2.05, "chest -6 0 0 | hip -2 0 0 | hip+ 0 -3 -1 | head 6 0 0 | handR@ 10 1 -14 10 10 0 | #grip .5 | footR@ 0 0 -9.8 | footL@ 0 0 -12.8");
        // The same from six blocks off. Nobody expects him to leave the ground, and the ground does not either.
        act(new Act("pound", 1.2, 1.34, 2.5, 3.6, 70).leaping(.68, 1.18, 6, 1.5))
                .key(.35, "chest 12 -10 0 | hip 4 0 0 | hip+ 0 -4 3 | head -8 6 0 | handR@ 10 12 -8 0 66 0 | #grip .6")
                .key(.62, "chest 20 -8 0 | hip 4 0 0 | hip+ 0 -7 4 | head -18 6 0 | handR@ 9 18 2 0 96 0 | #grip 1 | jaw -14 0 0")
                .key(.86, 'o', "chest 28 -8 0 | hip 8 0 0 | hip+ 0 1 2 | head -14 6 0 | handR@ 8 28 2 0 140 0 | #grip 1 | jaw -30 0 0 | footL@ 0 3 -6 0 10 | footR@ 0 2 5 0 -30")
                .key(1.06, "chest 32 -8 0 | hip 10 0 0 | hip+ 0 1.6 2 | head -10 6 0 | handR@ 8 28 3 0 150 0 | #grip 1 | jaw -30 0 0 | footL@ 0 2 -10 0 14 | footR@ 0 1 2 0 -10")
                .key(1.21, 'i', "chest -12 4 0 | hip -6 0 0 | hip+ 0 -6 -6 | head 14 0 0 | handR@ 4 -2 -20 0 -8 0 | #grip 1 | jaw -30 0 0 | footL@ 0 0 -14 | footR@ 0 0 0")
                .key(1.27, 'l', "chest -18 4 0 | hip+ 0 -9 -7 | handR@ 4 -3.5 -20 0 -11 0")
                .key(1.4, 'o', "chest -12 4 0 | hip+ 0 -5 -6 | handR@ 4 -1 -20 0 -3 0")
                .key(1.55, 's', "chest -15 4 0 | hip+ 0 -6.6 -6 | handR@ 4 -3 -20 0 -10 0")
                .key(2, 's', "chest -13 4 0 | hip+ 0 -6 -5.6 | head 8 0 0 | handR@ 4 -3 -20 0 -10 0 | #grip 1 | jaw -14 0 0")
                .key(2.25, "chest -6 0 0 | hip -2 0 0 | hip+ 0 -3 -1 | head 6 0 0 | handR@ 10 1 -14 10 10 0 | #grip .5 | footR@ 0 0 -6 | footL@ 0 0 -8");
        // All the way round, at the height of a chest. There is nowhere to stand but under it or behind.
        act(new Act("swipe", .85, 1.08, 1.9, 3.5, 170).going(.72, .98, .5))
                .key(.3, "chest 6 -34 -4 | hip 0 -16 0 | hip+ 2 -2 3 | head 0 40 0 | handR@ 20 8 6 -60 10 40")
                .key(.7, "chest 10 -56 -6 | hip 0 -26 0 | hip+ 3 -3 4 | head 0 64 0 | handR@ 19 8 12 -95 8 60 | handL@ -10 6 -14 0 40 0 | footL@ 0 1 -2 | jaw -20 0 0")
                .key(.88, 'i', "chest 4 -4 2 | hip -2 0 0 | hip+ 0 -2 -2 | head 2 6 0 | handR@ 14 5 -16 0 0 85 | handL@ -20 4 2 0 20 0 | footL@ 0 0 -9 | jaw -30 0 0")
                .key(1.0, 'l', "chest 2 42 4 | hip -2 22 0 | hip+ -2 -2.4 -2 | head 2 -34 0 | handR@ 2 5 -20 50 0 90 | footR@ 0 0 -3")
                .key(1.12, 'o', "chest 2 64 5 | hip -2 32 0 | hip+ -3 -2 -2 | head 2 -56 0 | handR@ -6 7 -15 92 4 90 | handL@ -20 6 8 40 20 0 | footR@ 0 0 -4 0 -20")
                .key(1.42, 's', "chest 0 56 4 | hip -2 28 0 | hip+ -2.6 -2 -1 | head 2 -50 0 | handR@ -6 5 -15 88 -6 80 | jaw -10 0 0 | footR@ 0 0 -8 0 0 | footL@ 0 0 -8");
        // One foot up, as high as the belly allows.
        act(new Act("stomp", .95, 1.05, 1.8, 2.6, 360))
                .key(.35, "hip+ -4 -1 1 | hip 0 0 8 | chest 4 0 -10 | head -4 0 4 | footR@ 1 6 -3 0 10 | handR@ 22 6 -4 -40 30 0 | handL@ -22 6 -4 0 40 0")
                .key(.72, "hip+ -5 1 2 | hip 6 0 14 | chest 6 0 -16 | head -10 0 8 | footR@ 2 14 -7 0 24 | handR@ 24 14 0 -50 60 0 | handL@ -24 12 0 0 60 0 | jaw -24 0 0")
                .key(.86, "hip+ -5 1.6 2.4 | footR@ 2 15 -7 0 26")
                .key(.96, 'i', "hip+ 2 -4 -2 | hip -4 0 -4 | chest -16 0 4 | head 14 0 0 | footR@ 2 0 -7 0 0 | handR@ 21 -2 -6 -20 10 0 | handL@ -21 -2 -6 0 10 0 | jaw -34 0 0")
                .key(1.02, 'l', "hip+ 2 -5.5 -2 | chest -20 0 4")
                .key(1.14, 'o', "hip+ 2 -4 -2 | chest -14 0 3")
                .key(1.5, 's', "hip+ 1.4 -3.6 -1.4 | hip -2 0 -2 | chest -10 0 2 | head 8 0 0 | jaw -12 0 0 | footR@ 2 0 -7");
        // The empty hand. What it closes on, it keeps.
        act(new Act("grab", .8, .95, 1.8, 2.5, 46).going(.66, .88, 1))
                .key(.3, "chest 4 28 0 | hip 0 12 0 | hip+ 0 -2 3 | head -4 -24 0 | handL@ -22 10 2 40 30 0")
                .key(.64, "chest 8 40 4 | hip 0 18 0 | hip+ 0 -3 5 | head -6 -36 0 | handL@ -22 13 8 60 60 0 | jaw -24 0 0 | footL@ 0 2 -3 0 12")
                .key(.82, 'i', "chest -12 -24 0 | hip -5 -12 0 | hip+ 0 -5 -5 | head 14 20 0 | handL@ -4 0 -26 0 0 0 | handR@ 20 6 6 -40 40 0 | footL@ 0 0 -20 0 0 | footR@ 0 0 0 | jaw -36 0 0")
                .key(.95, 'o', "chest -16 -32 0 | hip -6 -16 0 | hip+ 0 -6 -6 | head 18 28 0 | handL@ 0 -1 -25 -20 0 0 | footR@ 0 0 -4 0 -20")
                .key(1.3, 's', "chest -10 -10 0 | hip -4 -6 0 | hip+ 0 -3 -2 | head 10 8 0 | handL@ -5 8 -18 -20 50 0 | jaw -16 0 0 | footR@ 0 0 -13 0 0");
        act(new Act("roar", 9, 9, 2, 0, 0)).holds(.2, .4)
                .key(.4, "chest -14 0 0 | hip+ 0 -4 2 | head 6 0 0 | handR@ 14 0 -12 0 -10 0 | handL@ -14 0 -12 0 0 0 | jaw -4 0 0")
                .key(.7, 'o', "chest 18 0 0 | hip 4 0 0 | hip+ 0 0 -1 | head 12 0 0 | handR@ 24 12 0 -40 70 0 | handL@ -24 12 0 0 60 0 | jaw -44 0 0")
                .key(.95, "chest 20 6 3 | head 14 -10 -6 | jaw -46 0 0")
                .key(1.2, "chest 20 -6 -3 | head 14 10 6 | jaw -44 0 0")
                .key(1.5, "chest 16 2 0 | head 10 -4 -2 | handR@ 23 11 0 -40 60 0 | handL@ -23 11 0 0 50 0 | jaw -38 0 0 | hip+ 0 0 0");
        heaved(1);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        Heft h = Heft.of(m, s, 1.25f, .3f);
        tread(p, s);
        wheel(p, s, h);
        // Down on both knees of it when he drops off something, and the belly after them.
        float sink = h.sink * (1 - s.dead);
        move(p, hip, 0, 6.5 * sink, 0);
        turn(p, chest, 15 * sink, 0, 0);
        turn(p, head, -9 * sink, 0, 0);
    }

    /** Each foot that comes down comes down with all of him on it: the hips give, then the shoulders, then the jaw. */
    private void tread(Pose p, State s) {
        float f = s.cycle * 2 - (float) Math.floor(s.cycle * 2), w = s.going * (1 - s.rooted) * (1 - s.dead);
        move(p, hip, 0, -1.5 * Heft.thud(f, 0) * w, 0);
        turn(p, chest, -3.2 * Heft.thud(f, .07f) * w, 0, 0);
        turn(p, head, -4 * Heft.thud(f, .15f) * w, 0, 0);
        turn(p, jaw, -7 * Heft.thud(f, .18f) * w, 0, 0);
    }

    /** He looks first, the shoulders go after his head, and the rest has to be fetched. */
    private void wheel(Pose p, State s, Heft h) {
        float k = h.swing * (1 - s.rooted) * (1 - s.dead);
        turn(p, head, 0, 9 * k, 3 * k);
        turn(p, chest, 0, 13 * k, 5 * k);
        turn(p, hip, 0, -5 * k, 2 * k);
        move(p, hip, -1.6 * k, -1.2 * Math.abs(k), 0);
    }

    /** One blow does not move him. It goes in, and a moment later all of that rolls after it and back again, and he has not taken his eyes off us. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        float hit = m.struck;
        m.struck = 0;
        super.react(p, m, s);
        m.struck = hit;
        if (s.dead > 0 || !(m.kept instanceof Heft)) return;
        Heft h = (Heft) m.kept;
        float q = (1 - .5f * s.rooted) * (1 - .4f * m.broken), on = h.on * q, side = h.side * q;
        move(p, hip, side * 1.8, 0, -on * 1.8);
        turn(p, hip, -on * 2.5, 0, -side * 3);
        turn(p, chest, -on * 8, side * 4, -side * 7);
        turn(p, head, on * 6.5, -side * 3, side * 7);
        turn(p, jaw, -16 * hit * hit, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        p.set[lids * 9 + 7] = Math.max(p.set[lids * 9 + 7], Ease.soft(m.struck * 1.6f - .5f));
    }

    /**
     * What something weighs: a blow, a fall and a turn are over at once, and the body goes on with them for a while. One of these for each of them,
     * kept in its {@link Motion#kept}. Everything in it is about 1 at the most, and each kind says how far that is for it.
     */
    static final class Heft {
        /** Gone forwards and to its right with a blow; how far it has given at the knees (less than 0); how hard it is going round to its left. */
        float on, side, sink, swing;
        private float vOn, vSide, vSink, struck, fall;

        /** Brings it up to this moment. hz: how often it would rock in a second; damp: 1 and it would not rock at all. */
        static Heft of(Motion m, State s, float hz, float damp) {
            Heft h = m.kept instanceof Heft ? (Heft) m.kept : null;
            if (h == null) m.kept = h = new Heft();
            if (s.fresh) {
                h.on = h.side = h.sink = h.swing = h.vOn = h.vSide = h.vSink = h.fall = 0;
                h.struck = m.struck;
                return h;
            }
            float w = (float) (Math.PI * 2 * hz);
            if (m.struck > h.struck + .02f) {
                // Some of it at once, or a stopped world would show nothing.
                double a = Math.toRadians(m.struckYaw);
                float on = (float) Math.cos(a) * m.struck, side = (float) Math.sin(a) * m.struck;
                h.on += on * .35f;
                h.side += side * .35f;
                h.vOn += on * w * 1.1f;
                h.vSide += side * w * 1.1f;
            }
            h.struck = m.struck;
            if (!m.grounded && !m.swimming) h.fall = Math.max(h.fall, -m.up);
            else if (h.fall > 0) {
                // Not for a single block: the country is made of them.
                if (!m.swimming && h.fall > 5) h.vSink -= Ease.clamp((h.fall - 5) / 6) * w * 1.5f;
                h.fall = 0;
            }
            int n = (int) Math.ceil(s.dt * 90);
            float dt = n == 0 ? 0 : s.dt / n;
            for (int i = 0; i < n; i++) {
                h.vOn -= (h.on * w * w + 2 * damp * w * h.vOn) * dt;
                h.vSide -= (h.side * w * w + 2 * damp * w * h.vSide) * dt;
                h.vSink -= (h.sink * w * w + 2.6f * damp * w * h.vSink) * dt;
                h.on = Math.max(-1.3f, Math.min(1.3f, h.on + h.vOn * dt));
                h.side = Math.max(-1.3f, Math.min(1.3f, h.side + h.vSide * dt));
                h.sink = Math.max(-1, Math.min(.25f, h.sink + h.vSink * dt));
            }
            h.swing += (Math.max(-1, Math.min(1, m.turning / -150)) - h.swing) * (1 - (float) Math.exp(-s.dt * w * .8f));
            return h;
        }

        /** 0 to 1 and down again just after a foot has met the ground; f: how far it is from one foot to the next, late: how long that takes to get up to here. */
        static float thud(float f, float late) {
            f -= late;
            return f <= 0 ? 0 : f < .1f ? Ease.soft(f / .1f) : 1 - Ease.soft((f - .1f) / .45f);
        }
    }
}
