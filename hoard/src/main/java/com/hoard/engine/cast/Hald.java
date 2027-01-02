package com.hoard.engine.cast;

import com.hoard.engine.M4;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.rpg.Flail;

/**
 * Lord Hald Marrow: a giant's son, four blocks and a half of him, in black wool and somebody else's bear. He has his father's heel bone on the end of a shaft,
 * and round his left arm the end of a chain that goes down through the floor.
 */
public final class Hald extends Human {
    /** His {@link Motion#extra}: how hot the hammer is, 0 to 1. From this up it is on its chain, and what is over this is how far out it has gone. */
    public static final int CHAINED = 2;
    /** Pixels from his right fist to the middle of the hammer's head, and to the far end of its shaft. */
    static final float HEAD = 34, BUTT = 20;
    private final int[] hot = new int[3];
    private Chain line;
    private int hammer, flung, coil;

    public Hald() {
        super("hald");
        walkSpeed = 1.7f;
        runSpeed = 4.4f;
        walkStride = 2.7f;
        runStride = 4.4f;
        walkLift = 4;
        runLift = 6.5f;
        walkDown = .66f;
        runDown = .5f;
        hunch = 3;
        readyHunch = 13;
        runHunch = 20;
        knees = .8f;
        readyKnees = 3.4f;
        runKnees = 2.6f;
        bob = 1.7f;
        runBob = 2.6f;
        sway = 2.2f;
        twist = 7;
        swing = 6;
        runSwing = 9;
        restless = .45f;
        breath = 1.5f;
        int[] flesh = Coat.ramp(0xB58C74, .8), iron = Coat.ramp(0x4A484E), white = Coat.ramp(0xD9D2C2), rust = Coat.ramp(0xB8432A, .9);
        Coat skin = Coat.skin(flesh), black = Coat.cloth(Coat.ramp(0x322D33)), ember = Coat.cloth(rust), plate = Coat.plate(iron), pale = Coat.plate(white), trim = Coat.plate(Coat.ramp(0x8C8072));
        Coat hide = Coat.leather(Coat.ramp(0x4A3428)), strap = Coat.leather(Coat.ramp(0x7A5236)), bear = Coat.fur(Coat.ramp(0xA79C8C)), dark = Coat.fur(Coat.ramp(0x5C5049)), brass = Coat.plate(Coat.ramp(0xA87A38));
        joints(36, 5.4, 5, 15, 18, 13, 13, 22.5, -2.5);

        // ---- from the ground up
        both("foot", b -> b.box(-4.5, -1.5, -8, 9, 5, 13, hide).over(-4.5, -1.5, -8, 9, 2, 13, .4, plate.shade(-1)).box(-4, -1.5, -9, 8, 3, 1, plate).over(-4.5, 1.8, -3, 9, 2, 8, .5, strap));
        both("shin", b -> b.box(-4, -17, -4, 8, 18, 8, hide).over(-4, -16, -4, 8, 12, 8, .5, hide.shade(1).band(1, 1, strap).band(6, 1, strap).band(10, 1, strap)).box(-3, -15, -5.4, 6, 14, 1, plate.on(Paint.NORTH, 2, 1, "55", "55", "55", "55", "55", "55", "55"))
                .box(-3.5, -3, -5.8, 7, 6, 2, plate.shade(1)).over(-4, -3, -4, 8, 4, 8, .6, strap.shade(-1)));
        both("leg", b -> b.box(-4.5, -16.5, -4.5, 9, 18, 9, black.shade(-1)));
        hipBone.box(-10, -3, -6.5, 20, 9, 13, black.shade(-1));
        // A belt one could moor a boat with, and the keys to everything that burns.
        hipBone.over(-10, 2.5, -6.5, 20, 4, 13, .9, strap.band(0, 1, strap.shade(1)).band(3, 1, strap.shade(-2)));
        hipBone.box(-3.5, 1.6, -8.6, 7, 6, 1, plate.ink("w", white[4]).on(Paint.NORTH, 1, 1, "wwwww", "wwwww", "..w..", "..w.."));
        Model.Bone keys = hipBone.bone("keys", 8, 2.5, -7.8);
        keys.front(-2, -3, 0, 1, brass, " .. ", ".  .", " .. ").box(-1.8, -8, 0, 1, 5, 1, plate).box(.6, -7, .2, 1, 4, 1, plate.shade(1)).box(-2.6, -8, 0, 1, 1, 1, plate).box(1.4, -7, .2, 1, 1, 1, plate);
        Paint lining = Coat.flat(rust).shade(-1);
        Coat skirt = black.ink("re", rust[3], rust[2]).bottom(2, ember);
        skirts(skirt, 21, 14, 18);
        // Across the front of him a smith's apron, burnt through in a dozen places. He has not taken it off for anybody.
        Model.Bone apron = model.get("skirt").bone("apron", 0, 0, -1);
        apron.over(-7, -17, -.5, 14, 18, 1, .15, hide.shade(1).ink("bo", 0x1E1614, 0x2C1E18).on(Paint.NORTH, 0, 0, "..............", "..............", "..b...........", "..........b...", "..............", ".....o........", "....obo.......", ".....o.....b..",
                "..............", ".b............", "..........oo..", ".........obbo.", "...b......oo..", "..............", "......b.......").torn(2));

        // ---- the barrel of him
        chestBone.box(-10.5, -2, -7, 21, 13, 14, black);
        chestBone.box(-12.5, 9, -7.5, 25, 13, 15, black.shade(1));
        chestBone.box(-8, 21, -5, 16, 3, 11, black.shade(-1));
        chestBone.box(-4, 21, -6, 8, 4, 9, skin.shade(-1));
        // The bib of the apron, on its straps, and over it the chain he was made lord with.
        chestBone.over(-7, -2, -7.4, 14, 15, 1, .3, hide.shade(1).band(0, 1, strap).ink("b", 0x1E1614).on(Paint.NORTH, 0, 0, "", "", "", "..b...........", "..........b...", "...........b..", "", "", ".....b........"));
        for (int i = -1; i <= 1; i += 2) chestBone.box(i * 6 - 1, 12, -8.3, 2, 11, 1, strap).box(i * 6 - 1.5, 12, -8.8, 3, 3, 1, brass);
        Coat office = Coat.plate(Coat.ramp(0xC9C3B4));
        int[][] links = {{-9, 20}, {-8, 17}, {-6, 14}, {-4, 12}, {3, 12}, {5, 14}, {7, 17}, {8, 20}};
        for (int i = 0; i < links.length; i++) chestBone.box(links[i][0] - .5, links[i][1], -9, 2, 2, 1, 0, 0, i < 4 ? 30 : -30, i % 2 == 0 ? office : plate);
        chestBone.box(-3, 7.5, -9.2, 6, 6, 1, plate).box(-2.5, 10, -9.8, 5, 2, 1, office.shade(1)).box(-.5, 8, -9.6, 1, 2, 1, office);

        // ---- the bear
        chestBone.box(-15, 17, -7.5, 30, 6, 16, bear.torn(2)).box(-14, 21, -6, 28, 4, 14, bear.shade(1).torn(1)).box(-9, 22.4, 2.4, 18, 4, 6, bear.shade(1));
        chestBone.box(-13, 12.5, -9, 6, 11, 4, 0, 0, -12, bear.torn(3)).box(7, 12.5, -9, 6, 11, 4, 0, 0, 12, bear.torn(3));
        // Its paws are tied in front of him.
        chestBone.box(-6.4, 18, -9.6, 6, 4, 3, 0, 0, -24, dark).box(.4, 18, -9.6, 6, 4, 3, 0, 0, 24, dark).box(-1.5, 16.6, -10.4, 3, 3, 2, brass);
        for (int i = 0; i < 3; i++) chestBone.box(-2.4 - i * 1.6, 15.6 - i * .2, -10, 1, 2, 1, 0, 0, -20, Coat.bone(Human.BONE));
        cloak(black.ink("r", rust[3]).side(Paint.NORTH, lining).edge(lining), 25, 20, 8.6, 15, 5);

        for (int i = 1; i >= -1; i -= 2) {
            Model.Bone arm = model.get(i > 0 ? "armR" : "armL");
            arm.box(-4, -12, -4, 8, 16, 8, i > 0 ? skin : black);
            Model.Bone pad = pad(i);
            if (i > 0) pad.box(-5, -4, -6, 11, 9, 12, 0, 0, -14, bear.torn(3)).box(-4, 3, -5, 9, 3, 10, 0, 0, -10, bear.shade(1));
            else {
                // The side he turns to the fire: plate, and nothing pretty about it.
                pad.box(-6, -1, -7, 12, 7, 14, 0, 0, -12, plate.band(6, 1, trim)).box(-5.4, -4.5, -6.4, 12, 4, 13, 0, 0, -8, plate.shade(-1).band(3, 1, trim)).box(-4.8, -7.6, -5.8, 11, 4, 12, 0, 0, -5, plate.shade(-1).band(3, 1, plate.shade(2)));
                pad.box(-5.4, 4.6, -6, 2, 5, 12, 0, 0, 6, plate.shade(1).top(1, trim));
            }
        }
        Model.Bone armR = model.get("armR"), armL = model.get("armL"), foreR = model.get("foreR"), foreL = model.get("foreL");
        armR.over(-4, -11, -4, 8, 3, 8, .5, strap.band(1, 1, brass));
        // A forearm that has reached into furnaces. The marks of it go all the way up.
        Coat burnt = skin.ink("sSp", 0xA4543E, 0x8A4234, 0xD09A7C);
        foreR.box(-4, -12, -4, 8, 13, 8, burnt.on(Paint.NORTH, 1, 2, "..ss..", ".sSSs.", ".sSps.", "..ss..", "...s..", ".s....", ".ss...").on(Paint.EAST, 1, 4, ".ss...", "sSSs..", ".sps..", "..s...")).over(-4, -12, -4, 8, 5, 8, .6, hide.band(1, 1, strap).band(3, 1, strap));
        foreL.box(-4, -12, -4, 8, 13, 8, hide).over(-4, -12, -4, 8, 11, 8, .8, plate.band(0, 1, trim).band(5, 1, plate.shade(-2)).band(10, 1, trim)).box(-5.4, -4, -3, 2, 6, 6, plate.shade(1));
        both("hand", b -> {
            boolean r = b.side > 0;
            Coat c = r ? skin : plate.shade(-1);
            b.box(-4, -4, -4, 8, 8, 8, c.on(Paint.NORTH, 0, 1, "0.0.0.0.", "1.1.1.1.")).box(-5, -2, -3.6, 2, 5, 3, c.shade(1));
            if (r) b.box(2.4, -1, -4.3, 2, 3, 1, brass);
        });
        // The end of the chain, three times round and once through itself.
        Coat chain = Coat.plate(Coat.ramp(0x6A6058));
        Model.Bone c = foreL.bone("coil", 0, 0, 0);
        for (int i = 0; i < 3; i++) for (int side = 0; side < 4; side++) for (int j = 0; j < 2; j++) {
            // Flat link, edge link, and the whole of it a little askew, as it falls when it is wound in a hurry.
            double y = -2.6 - i * 3.6 - side * .9 - j * .45, t = j * 5 - 4.6 + i % 2 * 1.4, n = t + 3;
            int f = side < 2 ? 1 : -1;
            if (side % 2 == 0) c.box(t, y, f > 0 ? -6.7 : 5.7, 3, 2, 1, chain).box(n, y + .5, f > 0 ? -7 : 5, 2, 1, 2, chain.shade(-1));
            else c.box(f > 0 ? 5.7 : -6.7, y, t, 1, 2, 3, chain).box(f > 0 ? 5 : -7, y + .5, n, 2, 1, 2, chain.shade(-1));
        }
        coil = c.index;
        Model.Bone loose = c.bone("tail", 1, -10, 5.5);
        for (int i = 0; i < 6; i++) if (i % 2 == 0) loose.box(-1, -2.2 - i * 1.8, -.5, 2, 3, 1, chain); else loose.box(-.5, -2.2 - i * 1.8, -1, 1, 3, 2, chain.shade(-1));

        head(skin, flesh, plate, pale, bear);

        // ---- his father's heel
        Model.Bone h = model.get("handR").bone("hammer", 0, 0, 0);
        hammer = h.index;
        heel(h, "", hide, strap, plate);
        Model.Bone f = model.root("flung", 0, 0, 0);
        flung = f.index;
        heel(f, "f", hide, strap, plate);
        line = Chain.iron(model, "line", 68, 4, 8, 1, 0x6A6058);
        model.mark("tip", h, 0, 0, -HEAD - 5).mark("root", h, 0, 0, -HEAD + 8).mark("eyes", headBone, 0, 6, -7).mark("mouth", headBone, 0, 2, -8).mark("weak", chestBone, 0, 14, -9).mark("hand", model.get("handL"), 0, 0, -4);
        ready();
        legs(8, 5);
        for (int i = 0; i < 2; i++) limbs.get(i == 0 ? footR : footL).readyOut = 2.6f;
        limbs.get(footL).readyFront = 5;
        limbs.get(footR).readyFront = -4;
        // At ease he leans on it, head down, as other men lean on a gate. Ready, it lies out low at his right, and there is no mistaking how long it is.
        arms(hand(21, 3, -9, -6, -84, 0), hand(15, -4, -11, -30, 6, 0), hand(15, 8, -6, 20, 120, 0), hand(-17.5, -6, -4, 0, -10, 0), hand(-13, 0, -14, 0, 10, 0), hand(-18, -1, -6, 0, 0, 0));
        twoHands("hammerR", 0, 0, 13, 1);
        readyTurn = -16;
        dangle("keys", 0, -8, 0, 80, 4, 360, 50);
        dangle("tailL", 0, -11, 0, 30, 3, 420, 80);
        hangSkirts(18);
        dangle("apron", 0, -17, 0, 70, 5, 320, 20);
        hangCloak(15);
        dangle("mane", 0, -12, 0, 70, 5, 320, 40);
        behind(.06, "head");
        size = new Size(1.9, 4.7, 4.3).part("head", -6, -4, -8, 12, 17, 13, 1.7).part("chest", -13, -3, -9, 26, 27, 17, 1).part("hip", -11, -16, -8, 22, 22, 16, .9).part("legR", -5, -17, -5, 10, 18, 10, .9).part("legL", -5, -17, -5, 10, 18, 10, .9)
                .part("shinR", -5, -18, -6, 10, 18, 11, .8).part("shinL", -5, -18, -6, 10, 18, 11, .8);
        blows();
    }

    private void head(Coat skin, int[] flesh, Coat plate, Coat pale, Coat bear) {
        Coat hair = Coat.fur(Coat.ramp(0x7C4430)), old = Coat.fur(Coat.ramp(0x633422)), singed = Coat.fur(Coat.ramp(0x46302A)), grey = Coat.fur(Coat.ramp(0xA89C90));
        // Small eyes a long way in. The left half of him has stood nearer to the fire than the right.
        Coat face = skin.ink("wekdsS", 0xF2ECDC, 0x3E6A80, 0x120C0E, flesh[1], 0x96503E, 0x7E4234);
        headBone.box(-5, 0, -6, 10, 12, 11, face.on(Paint.NORTH, 0, 0, "..........", "..........", "..........", "..........", "dddd..dddd", "dwwe..ewwd", ".0dd..dd0S", "..00..00sS", "........Ss", "kkkkkkkkkk", "..........", "..........").on(Paint.WEST, 0, 3, "ss......", "SSs.....", "sSSs....", "ssSs....", ".ss.....")
                .on(Paint.UP, 0, 0, "", ".....1....", "..1.......", "......1..."));
        // The brow, all of one piece, and what grows on it.
        headBone.box(-5.5, 7.6, -7, 11, 2, 2, skin).box(-4.9, 7.5, -7.5, 4, 1, 2, grey).box(.9, 7.5, -7.5, 4, 1, 2, grey.shade(-1)).box(-5.9, 6.9, -7.2, 2, 1, 2, grey).box(3.9, 6.9, -7.2, 2, 1, 2, singed);
        // It has been broken twice, once by his father.
        headBone.box(-1.2, 6, -7.4, 2, 2, 2, skin).box(-.8, 4.4, -8, 2, 2, 2, skin).box(-1.5, 3.2, -8.5, 3, 2, 3, face.on(Paint.DOWN, 0, 0, "k.k"));
        for (int i = -1; i <= 1; i += 2) {
            headBone.box(i > 0 ? 2.4 : -5.4, 3.3, -6.8, 3, 2, 2, i > 0 ? skin.shade(-1) : skin);
            headBone.box(i > 0 ? 4.8 : -5.8, 3.6, -1.4, 1, 4, 3, skin.shade(-1));
        }
        // What is left of his hair he wears long, and behind him.
        headBone.over(-5, 4, 0, 10, 8, 5, .7, grey.shade(-1)).over(-5, 11, -5, 10, 1, 10, .4, grey);
        Model.Bone mane = headBone.bone("mane", 0, 6, 4.8).joined();
        mane.over(-5, -12, -1, 10, 13, 3, .3, grey.shade(-2).torn(3));
        // A band of iron, because there has to be something, and the hammer on it, no larger than a thumb.
        headBone.over(-5, 9, -6, 10, 2, 11, .8, plate.shade(1).open().band(1, 1, plate.shade(-1)));
        headBone.box(-1.5, 10.1, -7.3, 3, 1, 1, pale).box(-.5, 9.1, -7.2, 1, 1, 1, pale);
        Model.Bone jaw = headBone.bone("jaw", 0, 2.4, 0).joined();
        // The beard has his whole chest to lie on, and is kept out of the fire with two rings.
        jaw.box(-5.3, -3.6, -6.8, 11, 4, 8, old.ink("k", 0x2A1614).on(Paint.UP, 2, 0, "kkkkkkk", "kkkkkkk", "kkkkkkk")).box(-2, -.3, -7.1, 4, 1, 1, skin.shade(-2));
        jaw.box(-4.5, -7, -7.3, 9, 4, 5, hair.torn(1)).box(-5.7, -3, -7.1, 3, 4, 3, hair).box(2.7, -3, -7.1, 3, 4, 3, singed);
        for (int i = -1; i <= 1; i += 2) jaw.box(i * 2.3 - 1, -11.5, -7, 2, 6, 2, i > 0 ? old : hair).box(i * 2.3 - 1.5, -9.4, -7.5, 3, 1, 3, plate.shade(2)).box(i * 2.3 - 1, -13, -6.9, 2, 2, 2, (i > 0 ? old : hair).torn(1));
        // Whiskers down both cheeks, and on the left only as far as it has let them grow.
        headBone.box(-5.7, 0, -6.3, 2, 5, 6, hair).box(3.7, 0, -6.3, 2, 3, 6, singed);
        headBone.box(-3.6, 1.6, -7.9, 4, 2, 2, grey).box(-.4, 1.5, -7.8, 4, 2, 2, grey.shade(-1)).box(-5, -2.4, -7.7, 2, 5, 2, grey.torn(1)).box(3, -2.4, -7.7, 2, 5, 2, grey.shade(-1).torn(1));
        Model.Bone lids = headBone.bone("lids", 0, 7, -6.1).joined();
        lids.over(-3, -1, 0, 2, 1, 1, .05, skin.shade(-2)).over(1, -1, 0, 2, 1, 1, .05, skin.shade(-2));
        for (int i = -1; i <= 1; i += 2) headBone.side(i, "brow", 3, 8, -7).joined().box(-2.2, -.8, -.8, 4, 2, 1, hair.shade(1)).turned(0, 0, 8);
    }

    /** The hammer, once for his hand and once for the air. */
    private void heel(Model.Bone on, String as, Coat hide, Coat strap, Coat plate) {
        Coat ash = Coat.shaft(Coat.ramp(0x5A4232)), bone = Coat.bone(Coat.ramp(0xDED6C2));
        on.box(-1.5, -1.5, -HEAD, 3, 3, (int) (HEAD + BUTT), ash).over(-1.5, -1.5, -6, 3, 3, 24, .4, hide.band(1, 1, strap)).box(-2, -2, BUTT - 3, 4, 4, 4, plate).box(-1.5, -1.5, BUTT + 1, 3, 3, 1, plate.shade(1));
        // Bone in the middle, knobbed at both ends as a bone is, and an iron shoe on each so that it does not wear.
        double z = -HEAD;
        on.box(-4, -7, z - 4, 8, 14, 8, bone.ink("h", 0x8A7C64).on(Coat.ROUND, 1, 2, "h..", ".....h", "", "..h", "", "", "h...h"));
        on.box(-5.5, 4.5, z - 5.5, 11, 5, 11, bone.shade(1)).box(-5.5, -9.5, z - 5.5, 11, 5, 11, bone);
        on.box(-5, 9, z - 5, 10, 3, 10, plate).box(-5, -12, z - 5, 10, 3, 10, plate);
        on.box(-4.5, -1.5, z - 4.5, 9, 3, 9, plate.shade(-1)).box(-2, -2, z - 6.4, 4, 4, 3, plate.shade(1)).box(-1, -6, z + 3.6, 2, 12, 1, plate.shade(-1));
        int[] glow = {0xB23A16, 0xF07A22, 0xFFD88A}, bright = {70, 150, 225};
        for (int i = 0; i < 3; i++) {
            Model.Bone g = on.bone(as + "hot" + i, 0, 0, z).joined();
            Paint shoe = Coat.glow(glow[i], bright[i]);
            final int n = i;
// It is the iron that is in the fire, and the bone has it from the iron: less of it the further in.
            Paint seams = (f, x, y, zz, u, v, w, h) -> {
                int in = 9 - Math.abs(y), lit = 7 - in * (5 - n) + Coat.pick(x, y, zz, 5);
                return lit > 6 ? glow[n] & 0xFFFFFF | bright[n] << 24 : lit > 3 && n > 0 ? glow[n - 1] & 0xFFFFFF | bright[n - 1] << 24 : 0;
            };
            g.over(-5, 9, -5, 10, 3, 10, .12, shoe).over(-5, -12, -5, 10, 3, 10, .12, shoe).over(-5.5, 4.5, -5.5, 11, 5, 11, .12, seams).over(-5.5, -9.5, -5.5, 11, 5, 11, .12, seams).over(-4, -7, -4, 8, 14, 8, .12, seams);
            (as.isEmpty() ? hot : hotOut)[i] = g.index;
        }
    }

    private void blows() {
        // Round from his right, low, for people are low. He puts his back into it and nothing stops it.
        act(new Act("sweep", 1.05, 1.3, 2.3, 5.3, 175).going(.9, 1.22, 1))
                .key(.4, "chest 4 -30 -4 | hip 0 -14 0 | hip+ 2 -2 3 | head 0 36 0 | handR@ 22 0 -2 -58 -6 40")
                .key(.84, "chest 6 -56 -6 | hip 0 -28 0 | hip+ 3.5 -4 5 | head 0 66 0 | handR@ 21 2 10 -98 -4 70 | footL@ 0 1 -2 | jaw -10 0 0")
                .key(1.07, 'i', "chest -6 -8 2 | hip -3 0 0 | hip+ 0 -5 -3 | head 8 8 0 | handR@ 15 -2 -18 -8 -26 88 | footL@ 0 0 -16 | jaw -24 0 0")
                .key(1.19, 'l', "chest -6 42 5 | hip -3 22 0 | hip+ -2 -5 -4 | head 6 -32 0 | handR@ 3 -2 -23 44 -26 90 | footR@ 0 0 -4")
                .key(1.34, 'o', "chest -2 66 7 | hip -2 34 0 | hip+ -3.5 -4 -4 | head 4 -54 0 | handR@ -9 1 -19 92 -12 90 | footR@ 0 0 -6 0 -20")
                .key(1.72, 's', "chest -2 58 6 | hip -2 30 0 | hip+ -3 -3.6 -2 | head 4 -48 0 | handR@ -9 0 -18 88 -18 84 | jaw -6 0 0 | footR@ 0 0 -16 0 0 | footL@ 0 0 -16");
        // And back again with what is left in it.
        act(new Act("backhand", .72, .95, 1.95, 5.2, 165).going(.6, .9, .8))
                .key(.26, "chest 0 66 6 | hip -2 32 0 | hip+ -3.5 -4 -1 | head 4 -56 0 | handR@ -10 3 -17 96 -6 -88")
                .key(.52, "chest 2 72 7 | hip 0 36 0 | hip+ -4 -4.6 1 | head 4 -62 0 | handR@ -11 4 -15 106 -2 -88 | footR@ 0 1 -2")
                .key(.74, 'i', "chest -4 6 0 | hip -3 4 0 | hip+ 0 -5 -3 | head 8 -4 0 | handR@ 8 -1 -22 12 -26 -88 | footR@ 0 0 -13 | jaw -24 0 0")
                .key(.84, 'l', "chest -4 -36 -5 | hip -3 -16 0 | hip+ 2 -5 -3 | head 6 34 0 | handR@ 18 -2 -14 -42 -26 -88")
                .key(.98, 'o', "chest 0 -58 -7 | hip 0 -28 0 | hip+ 3 -4 -2 | head 2 56 0 | handR@ 22 1 -2 -84 -14 -88 | footL@ 0 0 -6 0 -20")
                .key(1.35, 's', "chest 0 -50 -6 | hip 0 -24 0 | hip+ 2.6 -3.6 -1 | head 2 48 0 | handR@ 22 0 -2 -80 -18 -60 | footL@ 0 0 -13 0 0 | footR@ 0 0 -13");
        // Up with both hands until it is over the roof of him, one breath, and down through the floor. Then he has to get it out.
        act(new Act("drop", 1.4, 1.5, 3.5, 5.2, 26).going(1.24, 1.46, 1.3))
                .key(.45, "chest 6 -14 0 | hip+ 0 -3 4 | head -4 12 0 | handR@ 13 12 -16 0 66 0")
                .key(.95, "chest 20 -8 0 | hip 6 0 0 | hip+ 0 1 6 | head -12 8 0 | handR@ 8 34 -6 0 112 0 | jaw -10 0 0 | footL@ 0 1 -3")
                .key(1.25, "chest 26 -8 0 | hip 8 0 0 | hip+ 0 2 8 | head -18 8 0 | handR@ 8 38 4 0 140 0 | jaw -26 0 0 | footL@ 0 4 -8 0 12")
                .key(1.41, 'i', "chest -18 4 0 | hip -10 0 0 | hip+ 0 -7 -8 | head 20 0 0 | handR@ 5 -2 -23 0 -24 0 | jaw -34 0 0 | footL@ 0 0 -26 0 0 | footR@ 0 0 0")
                .key(1.47, 'l', "chest -24 4 0 | hip+ 0 -10 -9 | handR@ 5 -4 -23 0 -30 0")
                .key(1.6, 'o', "chest -20 4 0 | hip+ 0 -8 -8 | handR@ 5 -3.4 -23 0 -28 0")
                .key(1.95, 's', "chest -22 2 0 | hip+ 0 -9 -8 | head 10 0 0 | handR@ 5 -4 -23 0 -30 0 | jaw -14 0 0")
                // One heave, and it does not come. The second does.
                .key(2.2, 'o', "chest -12 -6 0 | hip -6 0 0 | hip+ 0 -7 -3 | head 6 6 0 | handR@ 6 -3 -21 0 -28 0 | footR@ 0 0 -4 0 -14")
                .key(2.42, 's', "chest -20 2 0 | hip+ 0 -9 -7 | head 4 0 0 | handR@ 5 -4 -23 0 -30 0")
                .key(2.75, 'i', "chest 6 -12 0 | hip 2 0 0 | hip+ 0 -3 2 | head 2 12 0 | handR@ 13 6 -15 -10 22 0 | jaw -20 0 0 | footR@ 0 0 -6")
                .key(3.1, 's', "chest 2 -10 0 | hip 0 0 0 | hip+ 0 -2 0 | handR@ 14 1 -13 -20 12 0 | jaw -6 0 0 | footR@ 0 0 -20 | footL@ 0 0 -21");
        // For whoever thinks he is safe in among the knees of a big man: the other end of it.
        act(new Act("butt", .62, .76, 1.5, 3, 80).going(.5, .68, .7))
                .key(.24, "chest 4 22 0 | hip 0 10 0 | hip+ 0 -2 3 | head 0 -20 0 | handR@ 10 10 -14 30 60 20")
                .key(.46, "chest 8 30 2 | hip 0 14 0 | hip+ 0 -2 4 | head -4 -26 0 | handR@ 11 16 -10 30 84 20 | footL@ 0 1 -3 | jaw -10 0 0")
                .key(.63, 'i', "chest -20 -22 0 | hip -8 -10 0 | hip+ 0 -9 -6 | head 16 18 0 | handR@ 9 2 -20 -10 146 0 | footL@ 0 0 -14 | jaw -28 0 0")
                .key(.8, 'o', "chest -24 -26 0 | hip+ 0 -10 -7 | handR@ 8 0 -21 -14 152 0")
                .key(1.08, 's', "chest -12 -10 0 | hip -4 -4 0 | hip+ 0 -6 -3 | head 8 8 0 | handR@ 12 2 -17 -20 90 0 | footR@ 0 0 -11 | footL@ 0 0 -11.2");
        // One boot, with all the rest on top of it. First the hammer goes down on its end, and everybody in the hall lets go of what they are holding; then he goes
        // up, arms, cloak and all, as high as the roof allows; and then he comes down.
        act(new Act("stamp", 1.12, 1.24, 2.15, 3.1, 360))
                .key(.2, "chest 8 0 3 | hip 2 0 2 | hip+ 1 0 2 | head -4 0 0 | handR@ 20 14 -12 -20 60 0 | #grip -1 | handL@ -20 6 -8 0 20 0")
                .key(.34, 'i', "chest -14 0 2 | hip -5 0 0 | hip+ 1 -4 0 | head 10 0 0 | handR@ 20 2 -14 -20 70 0 | #grip -1 | handL@ -23 2 -4 0 0 0 | jaw -10 0 0")
                .key(.62, 's', "hip+ -5 0 2 | hip 4 0 10 | chest 14 0 -14 | head 2 0 6 | footR@ 1 13 -8 0 12 | handR@ 27 20 -2 -60 70 0 | handL@ -25 26 -2 0 80 0 | #grip -1 | jaw -26 0 0")
                .key(.92, 's', "hip+ -6 3 3 | hip 8 0 13 | chest 20 0 -18 | head 4 0 8 | footR@ 2 24 -12 0 22 | footL@ 0 1.6 0 0 -10 | handR@ 27 32 2 -60 96 0 | handL@ -23 37 0 0 100 0 | #grip -1 | jaw -36 0 0")
                .key(1.13, 'i', "hip+ 2 -7 -4 | hip -6 0 -4 | chest -20 0 4 | head 14 0 0 | footR@ 3 0 -12 0 0 | footL@ 0 0 0 0 0 | handR@ 24 -3 -8 -30 0 0 | handL@ -24 -4 -8 0 10 0 | #grip -1 | jaw -32 0 0")
                .key(1.19, 'l', "hip+ 2 -10 -4 | chest -25 0 4")
                .key(1.34, 'o', "hip+ 2 -7 -4 | chest -16 0 3")
                .key(1.7, 's', "hip+ 1.6 -5.4 -2 | hip -2 0 -2 | chest -10 0 2 | head 6 0 0 | jaw -10 0 0 | footR@ 3 0 -12 | handR@ 20 -3 -8 -30 0 0 | handL@ -20 -2 -8 0 0 0");
        // For whoever stands at his back: as a horse does it, and he does not look either.
        act(new Act("heel", .8, .93, 1.8, 3.9, 90))
                .key(.3, "chest -6 0 -5 | hip 0 0 5 | hip+ -4 -2 -1 | head 4 40 0 | footR@ 0 8 -10 0 16 | handR@ 22 2 -10 -30 0 0 | handL@ -22 6 -6 0 20 0 | #grip -1")
                .key(.56, 's', "chest -12 0 -9 | hip -6 0 8 | hip+ -6 -1 -3 | head 6 58 0 | footR@ 1 16 -14 0 30 | handR@ 24 6 -12 -30 10 0 | handL@ -25 16 -8 0 40 0 | #grip -1 | jaw -14 0 0")
                .key(.81, 'i', "chest -40 0 -8 | hip -18 0 6 | hip+ -6 -3 -10 | head 22 52 0 | footR@ 0 15 34 0 -70 | handR@ 22 -2 -20 -10 -10 0 | handL@ -24 4 -18 0 0 0 | #grip -1 | jaw -30 0 0")
                .key(.94, 'o', "chest -42 0 -8 | hip+ -6 -3 -11 | footR@ 0 14 36 0 -70")
                .key(1.3, 's', "chest -12 0 0 | hip -3 0 0 | hip+ 0 -5 0 | head 8 10 0 | footR@ 0 0 8 0 0 | handR@ 18 0 -10 -30 -10 0 | handL@ -20 0 -6 0 0 0 | jaw -6 0 0");
        // Down through the floor with it, to where it is always hot, and there it stays until it has had enough.
        act(new Act("stoke", 1.1, 1.2, 4, 3.4, 50))
                .key(.4, "chest 10 -10 0 | hip+ 0 -2 3 | head -10 8 0 | handR@ 11 22 -14 0 20 0")
                .key(.85, "chest 18 0 0 | hip 6 0 0 | hip+ 0 2 2 | head -24 0 0 | handR@ 6 34 -16 0 -40 0 | jaw -16 0 0 | footL@ 0 1 -2")
                .key(1.1, 'i', "chest -22 0 0 | hip -10 0 0 | hip+ 0 -10 -3 | head 14 0 0 | handR@ 4 10 -18 0 -84 0 | jaw -34 0 0 | footL@ 0 0 -6 | footR@ 0 0 0")
                .key(1.25, 'o', "chest -26 0 0 | hip+ 0 -12 -3 | handR@ 4 7 -18 0 -86 0")
                .key(1.7, 's', "chest -24 8 0 | hip+ 0 -11.4 -3 | head 2 -12 0 | handR@ 4 7 -18 16 -84 0 | jaw -10 0 0")
                .key(2.2, 's', "chest -25 -8 0 | hip+ 0 -12 -3 | head 2 14 0 | handR@ 4 7 -18 -16 -84 0")
                .key(2.7, 's', "chest -24 6 0 | head 4 -8 0 | handR@ 4 7.4 -18 12 -84 0")
                .key(3.05, 's', "chest -24 0 0 | hip+ 0 -12 -2 | head 0 0 0 | handR@ 4 7 -18 0 -86 0")
                .key(3.35, 'i', "chest 14 -10 0 | hip 4 0 0 | hip+ 0 1 1 | head 10 10 0 | handR@ 10 24 -16 0 10 0 | jaw -40 0 0")
                .key(3.7, 's', "chest 12 -14 0 | hip 3 0 0 | head 10 12 0 | handR@ 15 18 -14 -20 40 0 | jaw -30 0 0 | footL@ 0 0 0");
        // The arm with the chain on it, across the face of whoever is standing under it.
        act(new Act("cuff", .6, .72, 1.35, 3.1, 110).going(.45, .66, .9))
                .key(.22, "chest 2 20 3 | hip 0 10 0 | hip+ -2 -2 1 | head 0 -18 0 | handL@ -24 6 -2 50 10 0 | #grip -1 | handR@ 19 0 -4 -50 -20 0")
                .key(.44, "chest 5 42 5 | hip 0 20 0 | hip+ -3 -3 2 | head 2 -36 0 | handL@ -25 12 6 90 20 0 | #grip -1 | handR@ 20 -2 -8 -30 -20 0 | jaw -10 0 0")
                .key(.61, 'i', "chest -6 -14 -2 | hip -3 -8 0 | hip+ 0 -5 -4 | head 6 12 0 | handL@ -4 8 -26 -10 0 0 | #grip -1 | handR@ 21 -2 2 -60 -20 0 | footL@ 0 0 -14 | jaw -26 0 0")
                .key(.76, 'o', "chest -4 -40 -4 | hip -2 -20 0 | hip+ 2 -5 -4 | head 4 34 0 | handL@ 12 9 -18 -60 0 0 | #grip -1 | handR@ 20 -2 8 -80 -10 0")
                .key(1.02, 's', "chest -2 -30 -3 | hip 0 -14 0 | hip+ 1 -4 -3 | head 2 26 0 | handL@ 8 6 -18 -50 0 0 | #grip -1 | handR@ 20 -2 6 -70 -10 0 | footR@ 0 0 -14 | footL@ 0 0 -14");
        // For whoever keeps his distance: three strides with it ploughing up the floor behind him, and then it comes round underneath.
        act(new Act("wade", 1.4, 1.55, 2.5, 5, 60).going(.3, 1.36, 6.2)).walking()
                .key(.35, "chest -8 -26 -4 | hip 0 -12 0 | hip+ 0 -4 -2 | head 6 30 0 | handR@ 20 -6 10 165 -22 0 | #grip -1 | handL@ -18 4 -12 0 20 0")
                .key(1.05, "chest -16 -34 -6 | hip -4 -14 0 | hip+ 0 -5 -4 | head 12 40 0 | handR@ 19 -7 12 172 -24 0 | #grip -1 | handL@ -17 8 -16 0 40 0 | jaw -14 0 0")
                .key(1.28, "chest -18 -24 -5 | hip+ 0 -7 -4 | head 14 30 0 | handR@ 20 -9 0 260 -32 0 | jaw -24 0 0")
                .key(1.41, 'i', "chest -8 6 0 | hip -4 4 0 | hip+ 0 -5 -5 | head 10 0 0 | handR@ 12 -5 -22 345 -18 0 | jaw -34 0 0")
                .key(1.54, 'o', "chest 12 24 3 | hip 4 12 0 | hip+ 0 0 -4 | head -6 -18 0 | handR@ 6 20 -20 375 56 0 | jaw -30 0 0")
                .key(1.85, 's', "chest 14 28 4 | hip 4 14 0 | hip+ 0 0 -3 | head -8 -22 0 | handR@ 4 28 -14 385 88 0 | jaw -10 0 0")
                .key(2.1, "chest 4 8 0 | hip+ 0 -2 0 | handR@ 12 10 -14 350 30 0");
        chained();
        act(new Act("roar", 9, 9, 2.2, 0, 0)).holds(.2, .4)
                .key(.45, "chest -14 0 0 | hip+ 0 -5 2 | head 4 0 0 | handR@ 18 -2 -14 -20 0 0 | jaw -4 0 0")
                .key(.78, 'o', "chest 16 0 0 | hip 4 0 0 | hip+ 0 0 -1 | head 14 0 0 | handR@ 27 12 -2 -50 50 0 | handL@ -27 14 0 0 60 0 | #grip -1 | jaw -44 0 0")
                .key(1.1, "chest 18 5 3 | head 16 -10 -6 | jaw -46 0 0").key(1.4, "chest 18 -5 -3 | head 16 10 6 | jaw -44 0 0")
                .key(1.75, "chest 12 2 0 | head 10 -4 -2 | handR@ 26 9 -3 -48 40 0 | handL@ -25 11 0 0 50 0 | jaw -36 0 0 | hip+ 0 -1 0");
        // The hammer is heavier than he is, all at once.
        act(new Act("yield", 9, 9, 3.4, 0, 0)).holds(.1, .6)
                .key(.3, 'o', "chest 12 -14 -5 | hip 3 0 0 | hip+ 2 -1 4 | head 12 10 -8 | handR@ 16 0 -8 -40 -20 0 | handL@ -17 4 2 20 20 0 | #grip -1 | jaw -30 0 0 | footR@ 2 0 12")
                .key(.75, 's', "chest -10 -22 6 | hip+ 1 -4 1 | head -12 16 4 | handR@ 19 -5 -15 -40 -30 0 | #grip -1 | handL@ -15 0 -4 0 0 0 | footR@ 2 0 14 0 -20 | jaw -12 0 0")
                .key(1.05, "chest -14 -24 6 | hip+ 1 -5 1 | head -14 22 4 | handR@ 20 -2 -14 -20 -30 0 | #grip -1 | handL@ -15 0 -6 0 0 0 | footR@ 2 0 15 0 -30 | jaw -8 0 0")
                .key(1.5, 'i', "chest -34 4 4 | hip -8 0 0 | hip+ 0 -19 2 | head -14 0 4 | handR@ 17 -14 -14 0 -40 0 | #grip -1 | handL@ -9 -14 -20 0 -20 0 | footR@ 2.6 0 21 0 -72 | footL@ -3.4 0 -12 | jaw -24 0 0")
                .key(1.72, 'o', "chest -46 2 2 | hip+ 0 -21.5 2 | head -22 0 0 | handR@ 16 -19 -16 0 -50 0 | #grip -1 | handL@ -8 -17 -24 0 -30 0 | footR@ 2.6 0 21 0 -72 | footL@ -3.4 0 -12 | jaw -14 0 0")
                .key(2.6, 's', "chest -26 -2 2 | hip+ 0 -20.5 2 | head 2 0 -2 | handR@ 16 -18 -12 0 -55 0 | #grip -1 | handL@ -9 -14 -22 0 0 0 | footR@ 2.6 0 21 0 -72 | footL@ -3.4 0 -12 | jaw -8 0 0");
        // It goes by the left hand. He has time to look at it.
        act(new Act("dragged", 99, 99, 60, 0, 0)).holds(.1, .4)
                .key(.01, "chest -15 0 0 | hip+ 0 -18 0 | head 12 0 0 | handR@ 12 -8 -14 0 -60 0 | #grip -1 | handL@ -12 -8 -10 0 0 0 | footR@ 0 0 18 0 -70 | footL@ 0 0 -6")
                .key(.32, 'i', "chest -24 -18 0 | hip+ 0 -18 -2 | head 10 14 0 | handL@ -9 2 -27 0 -10 0 | #grip -1 | handR@ 15 -8 -10 0 -60 0 | footR@ 0 0 18 0 -70 | footL@ 0 0 -6 | jaw -14 0 0")
                .key(1.1, 's', "chest -20 -14 0 | hip+ 0 -18 -1 | head -2 22 0 | handL@ -9 0 -26 0 -10 0 | #grip -1 | handR@ 15 -8 -10 0 -60 0 | footR@ 0 0 18 0 -70 | footL@ 0 0 -6 | jaw 0 0 0")
                .key(1.45, "chest -10 14 0 | hip+ 0 -17 3 | head 2 0 0 | handL@ -10 2 -22 0 -10 0 | #grip -1 | handR@ 2 2 -24 40 -60 0 | footR@ 0 0 18 0 -70 | footL@ 0 0 -6 | jaw -16 0 0")
                .key(1.8, 'i', "chest -66 -10 0 | hip -20 0 0 | hip+ 0 -29 -6 | head 46 6 0 | handL@ -8 21 -24 0 20 0 | #grip -1 | handR@ 15 6 -16 0 -20 0 | footR@ 2 2 31 0 -80 | footL@ -2 2 31 0 -80 | jaw -36 0 0")
                .key(2.4, 's', "chest -62 -16 6 | hip -22 0 0 | hip+ 0 -30 -4 | head 40 -10 0 | handL@ -8 20 -25 0 20 0 | #grip -1 | handR@ 17 4 -20 0 -20 0 | footR@ 4 2 32 0 -80 | footL@ -2 2 29 0 -80 | jaw -20 0 0")
                .key(3.1, 's', "chest -66 -6 -6 | hip -20 0 0 | hip+ 0 -30 -4 | head 46 8 0 | handL@ -8 21 -24 0 20 0 | #grip -1 | handR@ 18 8 -8 0 -20 0 | footR@ 2 2 29 0 -80 | footL@ -5 2 32 0 -80 | jaw -34 0 0")
                .key(3.8, 's', "chest -62 -16 6 | hip -22 0 0 | hip+ 0 -30 -4 | head 40 -10 0 | handL@ -8 20 -25 0 20 0 | #grip -1 | handR@ 17 4 -22 0 -20 0 | footR@ 4 2 32 0 -80 | footL@ -2 2 29 0 -80 | jaw -20 0 0")
                .key(4.6, 's', "chest -66 -8 -6 | hip -20 0 0 | hip+ 0 -30 -4 | head 46 8 0 | handL@ -8 21 -24 0 20 0 | #grip -1 | handR@ 18 8 -8 0 -20 0 | footR@ 2 2 29 0 -80 | footL@ -5 2 32 0 -80 | jaw -34 0 0");
        // He hears us out, or does not; then it goes up off the floor and on to his shoulder and down again, and that is the end of talking.
        act(new Act("wake", 9, 9, 2.5, 0, 0)).holds(.3, .4)
                .key(.5, "chest -6 0 0 | head 6 0 0 | hip+ 0 -2 0 | #grip -1")
                .key(1, "chest 6 -12 0 | head 2 10 0 | handR@ 15 13 -10 8 126 0 | #grip -1 | jaw -6 0 0")
                .key(1.5, "chest 8 -10 0 | head 6 10 0 | handR@ 14 14 -9 10 130 0 | #grip -1 | handL@ -20 -2 -8 0 0 0")
                .key(1.78, 'i', "chest -14 0 0 | hip+ 0 -6 -3 | head 10 0 0 | handR@ 13 -6 -20 0 -32 0 | jaw -30 0 0")
                .key(1.95, 'l', "chest -16 0 0 | hip+ 0 -7 -3 | handR@ 13 -7 -20 0 -34 0")
                .key(2.25, 's', "chest -10 -8 0 | hip+ 0 -4 -1 | handR@ 14 -4 -14 -20 -8 0");
        heaved(1.6);
    }

    /** What he does when it is on the chain. Where the hammer is all that time is in {@link Flail}. */
    private void chained() {
        act(new Act("cast", Flail.LOOSED, 1.3, 3.8, 13.5, 20))
                .key(.35, "chest 0 -40 -4 | hip 0 -18 0 | hip+ 2 -2 3 | head 0 44 0 | handR@ 22 2 6 -130 -6 0 | #grip -1 | handL@ -12 6 -18 0 20 0")
                .key(.82, "chest 14 -46 -6 | hip 4 -22 0 | hip+ 3 -2 6 | head -8 50 0 | handR@ 19 24 9 -170 40 0 | #grip -1 | handL@ -8 10 -22 0 30 0 | footL@ 0 2 -4 0 10 | jaw -12 0 0")
                .key(1.05, "chest 8 -14 -3 | hip 2 -8 0 | hip+ 0 -2 -3 | head 0 16 0 | handR@ 15 33 -6 -10 100 0 | #grip -1 | handL@ -12 6 -20 0 10 0 | footL@ 0 0 -20 | jaw -26 0 0")
                .key(1.15, 'i', "chest -14 16 2 | hip -6 8 0 | hip+ -1 -5 -8 | head 14 -14 0 | handR@ 8 20 -25 0 10 0 | #grip -1 | handL@ -17 0 -10 0 0 0 | footL@ 0 0 -24 | jaw -36 0 0")
                .key(1.42, 'o', "chest -20 30 3 | hip -6 14 0 | hip+ -2 -7 -8 | head 14 -26 0 | handR@ 3 8 -24 0 -10 0 | #grip -1 | handL@ -18 -2 -6 0 0 0 | jaw -16 0 0")
                .key(2.02, 's', "chest -12 14 0 | hip+ -1 -8 -5 | head 8 -12 0 | handR@ 7 4 -21 0 -6 0 | #grip -1 | handL@ -6 2 -20 0 0 0")
                .key(2.28, "chest -18 20 0 | hip+ -1 -9 -8 | head 12 -16 0 | handR@ 6 5 -24 0 -4 0 | #grip -1 | handL@ -4 4 -25 0 0 0")
                .key(2.62, 'i', "chest 18 -34 -4 | hip 6 -16 0 | hip+ 2 -5 5 | head -6 36 0 | handR@ 21 9 4 -20 6 0 | #grip -1 | handL@ -16 4 -14 0 0 0 | jaw -28 0 0 | footR@ 0 0 4")
                .key(3.02, 's', "chest 6 -20 -2 | hip 0 -10 0 | hip+ 1 -3 1 | head 0 22 0 | handR@ 15 5 -16 0 14 0 | #grip -1 | footR@ 0 0 4")
                .key(3.3, 'o', "chest 10 -34 -4 | hip 2 -16 0 | hip+ 2 -4 4 | head -2 36 0 | handR@ 20 6 -6 -40 20 0 | #grip -1 | footR@ 0 0 0 | footL@ 0 0 -6");
        act(new Act("whirl", Flail.DOWN, Flail.IN, 6, 9.6, 360))
                .key(.4, "chest 0 -34 -4 | hip 0 -14 0 | hip+ 2 -3 2 | head 0 34 0 | handR@ 22 -2 2 -110 -16 0 | #grip -1 | handL@ -12 2 -18 0 0 0")
                .key(.78, "chest 2 20 2 | hip 0 10 0 | hip+ -1 -2 0 | head 0 -16 0 | handR@ 10 16 -22 40 20 0 | #grip -1 | handL@ -18 0 -10 0 0 0")
                .key(Flail.RISES, 'i', "chest 8 0 0 | hip 2 0 0 | hip+ 0 -1 0 | head -10 0 0 | handR@ 9 40 -2 0 90 0 | #grip -1 | handL@ -22 0 -8 0 0 0 | jaw -20 0 0")
                .key(Flail.DOWN, "chest 2 0 0 | hip+ 0 -4 0 | head -4 0 0 | handR@ 8 39 -3 0 90 0 | #grip -1 | handL@ -24 -2 -6 0 0 0 | footL@ -4 0 -4 | footR@ 4 0 2 | jaw -30 0 0")
                .key(Flail.IN, "chest 2 0 0 | hip+ 0 -4 0 | head -4 0 0 | handR@ 8 39 -3 0 90 0 | #grip -1 | handL@ -24 -2 -6 0 0 0 | footL@ -4 0 -4 | footR@ 4 0 2 | jaw -30 0 0")
                .key(5.05, "chest -4 20 0 | hip+ 0 -3 -2 | head 6 -14 0 | handR@ 6 20 -22 0 20 0 | #grip -1 | jaw -8 0 0")
                .key(Flail.TAKEN + .1, 'o', "chest -12 30 0 | hip 0 12 0 | hip+ -1 -6 -3 | head 8 -24 0 | handR@ 2 0 -22 30 -30 0 | #grip -1 | jaw -12 0 0 | footL@ 0 0 0 | footR@ 0 0 0");
        // Three times he leans on it, and everything in the room that hangs from a chain leans with him.
        act(new Act("caught", 9, 9, 4.6, 0, 0)).holds(.1, .5)
                .key(.14, "chest -10 16 0 | hip+ 0 -4 -6 | head 10 -10 0 | handR@ 6 26 -24 0 20 0 | #grip -1 | jaw -30 0 0")
                .key(.42, 'o', "chest -30 20 4 | hip -10 8 0 | hip+ 0 -10 -14 | head 24 -16 0 | handR@ 5 8 -27 0 0 0 | #grip -1 | handL@ -20 8 2 0 0 0 | footR@ 0 0 -20 | jaw -20 0 0")
                .key(.8, 's', "chest -14 4 0 | hip+ 0 -8 -8 | head 10 0 0 | handR@ 6 6 -25 0 -4 0 | #grip -1 | handL@ -3 5 -26 0 0 0 | footR@ 0 0 -12")
                .key(1.15, 'i', "chest 12 -10 -2 | hip 4 -4 0 | hip+ 0 -9 4 | head 0 10 0 | handR@ 9 4 -20 0 -4 0 | #grip -1 | handL@ -1 4 -22 0 0 0 | jaw -34 0 0 | footL@ 0 0 -14 0 14 | footR@ 0 0 6")
                .key(1.55, 's', "chest -16 4 0 | hip+ 0 -8 -6 | head 12 0 0 | handR@ 6 6 -25 0 -4 0 | #grip -1 | handL@ -3 5 -26 0 0 0 | jaw -8 0 0 | footL@ 0 0 -14 0 0 | footR@ 0 0 6")
                .key(1.9, 'i', "chest 14 8 2 | hip 4 4 0 | hip+ 0 -9 5 | head 0 -6 0 | handR@ 9 4 -19 0 -4 0 | #grip -1 | handL@ -1 4 -21 0 0 0 | jaw -36 0 0")
                .key(2.4, 's', "chest -20 2 0 | hip+ 0 -9 -8 | head 16 0 0 | handR@ 6 5 -26 0 -4 0 | #grip -1 | handL@ -3 4 -27 0 0 0 | jaw -8 0 0")
                .key(3.1, "chest 6 -4 0 | hip 2 0 0 | hip+ 0 -10 2 | head 4 0 0 | handR@ 8 4 -22 0 -4 0 | #grip -1 | handL@ -2 4 -24 0 0 0 | jaw -30 0 0")
                .key(Flail.TEARS, 'i', "chest 22 -10 -4 | hip 10 0 0 | hip+ 0 -4 8 | head -12 8 0 | handR@ 15 14 -14 0 10 0 | #grip -1 | handL@ -20 8 -6 0 0 0 | jaw -40 0 0 | footL@ 0 2 -4 | footR@ 0 0 14")
                .key(Flail.BACK, 'o', "chest 16 -30 -6 | hip 6 -12 0 | hip+ 2 -6 8 | head -4 26 0 | handR@ 19 8 -4 -30 10 0 | #grip -1 | handL@ -24 4 2 0 0 0 | jaw -20 0 0 | footL@ 0 0 4 | footR@ 0 0 14")
                .key(4.1, 's', "chest -10 -14 0 | hip+ 1 -6 0 | head 10 12 0 | handR@ 16 -4 -14 -20 -24 0 | #grip -1 | jaw -14 0 0 | footL@ 0 0 0 | footR@ 0 0 0");
        // He takes it out of the floor hand over hand, and what is on the other end of it has an opinion.
        act(new Act("turn3", 9, 9, 5.2, 0, 0)).holds(.3, .5)
                .key(.5, "chest -14 0 0 | hip+ 0 -5 -2 | head 10 0 0 | handR@ 17 -6 -14 -10 -30 0 | #grip -1 | handL@ -12 -8 -17 0 -60 0")
                .key(.95, "chest -28 -14 0 | hip -8 0 0 | hip+ 0 -12 -4 | head 14 0 0 | handR@ 17 -4 -14 -10 -26 0 | #grip -1 | handL@ -9 -16 -18 0 -80 0")
                .key(1.35, 'i', "chest 14 22 4 | hip 4 8 0 | hip+ 0 -3 3 | head 0 -14 0 | handR@ 18 -4 -12 -10 -26 0 | #grip -1 | handL@ -18 20 -12 0 40 0 | jaw -30 0 0")
                .key(1.85, 's', "chest -26 -12 0 | hip -6 0 0 | hip+ 0 -12 -4 | head 14 0 0 | #grip -1 | handR@ 17 -4 -14 -10 -26 0 | handL@ -8 -15 -19 0 -80 0 | jaw -6 0 0")
                .key(2.25, 'i', "chest 18 28 6 | hip 6 10 0 | hip+ 0 -3 4 | head -2 -18 0 | #grip -1 | handR@ 19 -4 -10 -10 -26 0 | handL@ -20 24 -8 0 60 0 | jaw -36 0 0")
                .key(2.8, 's', "chest -18 0 0 | hip+ 0 -8 -3 | head 16 0 0 | #grip -1 | handR@ 10 0 -19 50 10 0 | handL@ -3 -2 -22 -40 0 0 | jaw -4 0 0")
                .key(3.25, "chest -20 0 0 | hip+ 0 -8 -3 | head 18 4 0 | #grip -1 | handR@ 9 1 -19 50 12 0 | handL@ 0 0 -21 -50 0 0")
                .key(3.75, 'i', "chest 18 -6 0 | hip 4 0 0 | hip+ 0 0 -1 | head 16 0 0 | handR@ 27 16 -2 -60 50 0 | handL@ -27 14 0 0 60 0 | #grip -1 | jaw -46 0 0")
                .key(4.3, "chest 18 6 3 | head 16 -8 -5 | handR@ 27 15 -2 -60 46 0 | handL@ -27 13 0 0 60 0 | #grip -1 | jaw -44 0 0")
                .key(4.7, "chest 8 -4 0 | hip+ 0 -2 0 | head 8 4 0 | handR@ 22 4 -8 -40 10 0 | #grip -1 | jaw -14 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        Ogre.Heft h = Ogre.Heft.of(m, s, 1.1f, .36f);
        float f = s.cycle * 2 - (float) Math.floor(s.cycle * 2), w = s.going * (1 - s.rooted) * (1 - s.dead);
        move(p, hip, 0, -1.6 * Ogre.Heft.thud(f, 0) * w, 0);
        turn(p, chest, -2.2 * Ogre.Heft.thud(f, .08f) * w, 0, 0);
        turn(p, head, -2.6 * Ogre.Heft.thud(f, .17f) * w, 0, 0);
        float k = h.swing * (1 - s.rooted) * (1 - s.dead);
        turn(p, head, 0, 8 * k, 2 * k);
        turn(p, chest, 0, 10 * k, 4 * k);
        turn(p, hip, 0, -4 * k, 2 * k);
        // With each round of it the whole of him goes a little the other way.
        if (m.act != null && m.act.name.equals("whirl") && m.actTime > Flail.RISES && m.actTime < Flail.TAKEN) {
            double a = Math.toRadians(Flail.round(m.actTime)), k2 = Ease.soft((m.actTime - (float) Flail.RISES) * 3) * Ease.soft(((float) Flail.TAKEN - m.actTime) * 3) * s.rooted;
            s.aim[handR * 8] += (float) (-Math.sin(a) * 6 * k2);
            s.aim[handR * 8 + 2] += (float) (-Math.cos(a) * 6 * k2);
            turn(p, hip, Math.cos(a) * 5 * k2, 0, -Math.sin(a) * 5 * k2);
            turn(p, chest, Math.cos(a) * 6 * k2, -Math.sin(a) * 8 * k2, -Math.sin(a) * 6 * k2);
            turn(p, head, -Math.cos(a) * 8 * k2, 0, Math.sin(a) * 8 * k2);
        }
        // On the move and not yet angry he carries it on his shoulder.
        float carry = w * (1 - s.ready) * (1 - s.running);
        if (carry > 0) aim(s, handR, held3(13, 9, -9), carry, 16, 128, 0);
    }

    private final float[] spot = new float[3];

    private float[] held3(float x, float y, float z) {
        spot[0] = x;
        spot[1] = y;
        spot[2] = z;
        return spot;
    }

    /** One blow does not move him. It goes in, and a moment later the whole of him has heard of it. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        float hit = m.struck;
        m.struck = 0;
        super.react(p, m, s);
        m.struck = hit;
        if (s.dead > 0 || !(m.kept instanceof Ogre.Heft)) return;
        Ogre.Heft h = (Ogre.Heft) m.kept;
        float q = (1 - .5f * s.rooted) * (1 - .4f * m.broken), on = h.on * q, side = h.side * q;
        move(p, hip, side * 1.6, 0, -on * 1.6);
        turn(p, hip, -on * 2, 0, -side * 2.4);
        turn(p, chest, -on * 6, side * 3, -side * 5);
        turn(p, head, on * 5, -side * 3, side * 5);
        turn(p, jaw, -14 * hit * hit, 0, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        boolean chained = m.extra >= CHAINED;
        // How hot: dull, orange, white, and one goes over into the next.
        float heat = chained ? .3f : m.extra;
        boolean out = chained && s.dead == 0 && (m.act != null && away(m.act.name, m.actTime, m.extra - CHAINED));
        for (int i = 0; i < 3; i++) {
            boolean on = heat > .08f + i * .31f && (i == 2 || heat <= .39f + i * .31f);
            shown(p, hot[i], on);
            shown(p, hotOut[i], on);
        }
        boolean dragged = m.act != null && m.act.name.equals("dragged");
        float drops = m.act != null && m.act.name.equals("yield") ? m.actTime : m.mood == Motion.YIELD && !dragged ? 9 : 0;
        boolean dropped = drops > SLIPS;
        shown(p, flung, out || dropped);
        shown(p, hammer, !out && !dragged && !dropped);
        if (dropped) falls(p, Math.min(1, (drops - SLIPS) / .34f));
        if (chained && drops == 0) shown(p, coil, false);
        if (!chained || s.dead > 0 || drops > 0) {
            line.gone(p);
            return;
        }
        float[] a = from, b = to;
        if (dragged) {
            M4.point(p.at[model.get("handL").index], 0, 0, 0, a);
            b[0] = 0;
            b[1] = 8;
            b[2] = -(m.extra - CHAINED) * 16;
            line.hang(p, a, b, m.actTime < .25f ? 40 : 2, 1, 1, m.time);
            return;
        }
        M4.point(p.at[!out ? model.get("handL").index : model.get("handR").index], 0, 0, 0, a);
        if (out) {
            float hx = (float) where[0] * 16, hy = (float) where[1] * 16, hz = (float) -where[2] * 16;
            Chain.lie(p, flung, hx, hy, hz, hx - a[0], hy - a[1], hz - a[2], HEAD);
            float dx = hx - a[0], dy = hy - a[1], dz = hz - a[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + .01f;
            for (int i = 0; i < 3; i++) b[i] = (i == 0 ? hx : i == 1 ? hy : hz) - (i == 0 ? dx : i == 1 ? dy : dz) / l * (HEAD + BUTT);
            line.hang(p, a, b, 3 + 10 * (1 - taut(m)), 1, 1.5f, m.time);
        } else {
            M4.point(p.at[hammer], 0, 0, BUTT + 2, b);
            line.hang(p, a, b, 26, 1, .8f, m.time);
        }
    }

    /** When it goes out of his hand as he goes down, and where it is when it has stopped. */
    private static final float SLIPS = .72f;
    public static final float LIES_X = 33, LIES_Y = 6.5f, LIES_Z = -34;

    private void falls(Pose p, float u) {
        float k = u * u;
        M4.point(p.at[hammer], 0, 0, -HEAD, from);
        M4.point(p.at[hammer], 0, 0, BUTT, to);
        float[] q = {LIES_X, LIES_Y, LIES_Z, LIES_X - 8, 2, LIES_Z + HEAD + BUTT - 2};
        for (int i = 0; i < 3; i++) {
            q[i] = from[i] + (q[i] - from[i]) * k;
            q[i + 3] = to[i] + (q[i + 3] - to[i]) * k;
        }
        Chain.lie(p, flung, q[0], q[1], q[2], q[0] - q[3], q[1] - q[4], q[2] - q[5], HEAD);
    }

    /** What is left of him, when he is gone: as it fell. */
    public void left(Pose p) {
        p.clear();
        for (int i = 0; i < p.set.length / 9; i++) if (i != flung && model.bones.get(i).parent == null) Chain.none(p, i);
        for (int i = 0; i < 3; i++) Chain.none(p, hotOut[i]);
        Chain.lie(p, flung, LIES_X, LIES_Y, LIES_Z, 8, LIES_Y - 2, 2 - HEAD - BUTT, HEAD);
        p.settle();
    }

    private final float[] from = new float[3], to = new float[3];
    private final double[] where = new double[3];
    private final int[] hotOut = new int[3];

    private static float taut(Motion m) {
        if (!m.act.name.equals("caught")) return m.actTime > Flail.LOOSED + .5 && m.actTime < Flail.HAULS && m.act.name.equals("cast") ? 0 : 1;
        float t = m.actTime;
        return Math.max(Ease.over(t, .2f, .4f) * (1 - Ease.over(t, .5f, .8f)), Math.max(Ease.over(t, .95f, 1.1f) * (1 - Ease.over(t, 1.25f, 1.5f)), Math.max(Ease.over(t, 1.7f, 1.85f) * (1 - Ease.over(t, 2, 2.3f)), Ease.over(t, 2.7f, 3))));
    }

    private boolean away(String act, float t, float reach) {
        return act.equals("cast") ? Flail.cast(t, Math.max(3, reach), where) : act.equals("whirl") ? Flail.whirl(t, where) : act.equals("caught") && Flail.caught(t, reach, where);
    }

    private static void shown(Pose p, int bone, boolean yes) {
        if (!yes) p.set[bone * 9 + 6] = p.set[bone * 9 + 7] = p.set[bone * 9 + 8] = .001f;
    }
}
