package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Lord Edric Fenn, nine years drowned and still receiving. Whatever he wears or has on his head goes on hanging in the water he died in, a little
 * late and a little upwards. His chain of office is alive. He has nothing in his hands until he puts one of them down into the water and takes
 * out what he needs: bit 1 of {@link Motion#lost} is the sword, bit 2 the boat-hook; and bit 3 that he has
 * laid his other hand on the water and the blade along it, and is not going to be polite about it.
 */
public final class Fenn extends Human {
    public static final int SWORD = 1, HOOK = 2, LOW = 4;
    private static final double K = 1.28;
    private final int sword, hook, eel1, eel2, eelHead, hair, locks[] = new int[2], grip, wet;

    public Fenn() {
        super("fenn");
        restless = .2f;
        breath = .8f;
        hunch = -2;
        readyHunch = 2;
        runHunch = 9;
        walkSpeed = 1.5f;
        runSpeed = 4.6f;
        walkStride = 1.7f;
        runStride = 2.9f;
        walkDown = .66f;
        runDown = .5f;
        walkLift = 1.4f;
        runLift = 3;
        bob = .35f;
        runBob = .7f;
        sway = .3f;
        twist = 4;
        runTwist = 8;
        swing = 1.6f;
        runSwing = 2.5f;
        readyTurn = 24;
        int[] flesh = Coat.ramp(0xA3B8AC, .75), velvet = Coat.ramp(0x24463B, .95), deep = Coat.ramp(0x162B2B, .95), silver = Coat.ramp(0xA9B6B8, .95), linen = Coat.ramp(0x84938A, .85), dusk = Coat.ramp(0x2B3532, 1.1), eel = Coat.ramp(0x8D9CA2, 1);
        Coat skin = Coat.skin(flesh), coat = Coat.cloth(velvet), dark = Coat.cloth(deep), lace = Coat.cloth(linen), metal = Coat.plate(silver), weed = Coat.fur(Coat.ramp(0x4A6B38, .9)), black = Coat.fur(dusk);
        // The line to which it stands every day: under it the cloth is black, and things live on it.
        Coat hem = coat.bottom(6, dark.patches(5, true, weed)).ink("s", silver[4]).on(Paint.NORTH, 1, 2, ".s........s.", "s..........s");
        joints(18.5, 2.5, 3, 6.3, 11.4, 7.2, 7.2, 15, -.9);
        hipBone.box(-4.5, -2, -2.5, 9, 6, 5, dark);
        hipBone.over(-5, 1, -3, 10, 2, 6, .35, Coat.leather(DARK).ink("s", silver[5], silver[3]).on(Paint.NORTH, 4, 0, "ss", "ss"));
        both("leg", b -> b.box(-1.5, -8.5, -1.5, 3, 9, 3, dark.shade(-1)));
        both("shin", b -> b.box(-1.5, -7, -1.5, 3, 8, 3, lace.shade(-2)).over(-1.5, -7, -1.5, 3, 6, 3, .4, Coat.leather(DARK).patches(5, true, weed)).over(-1.5, -1.6, -1.5, 3, 1, 3, .7, Coat.leather(DARK).shade(1)));
        both("foot", b -> b.box(-1.5, -1.5, -4, 3, 2, 6, Coat.leather(DARK)).box(-1, .2, -3.4, 2, 1, 1, metal));
        skirts(hem.torn(2), 11, 7, 16);
        // A long coat that was cut for him by somebody good, with the eel of his house sewn up both sides of the front.
        chestBone.box(-5, 0, -3, 10, 13, 6, coat.ink("sot", silver[2], velvet[1], 0x3E6456).on(Paint.NORTH, 0, 0, "....oo....", ".t..oo..t.", "t...os...t", "t...oo...t", ".t..oo..t.", "..t.os.t..", "..t.oo.t..", ".t..oo..t.", "t...os...t", "t...oo...t", ".t..oo..t.", "..t.os.t..", "..t.oo.t.."));
        chestBone.over(-5, 11, -3, 10, 2, 6, .5, coat.shade(1).side(Paint.DOWN, NOTHING));
        for (int i = -1; i <= 1; i += 2) pad(i).over(-2, -2, -2.5, 4, 4, 5, .5, 0, 0, i * -6, coat.shade(1).bottom(1, metal.shade(-1)));
        both("arm", b -> b.box(-1.5, -7, -1.5, 3, 8, 3, coat).over(-2, -6.4, -2, 4, 4, 4, .2, coat.shade(-1)));
        both("fore", b -> {
            b.box(-1, -6.6, -1, 2, 7, 2, skin).over(-1.5, -4.6, -1.5, 3, 5, 3, .15, coat);
            b.over(-2, -5, -2, 4, 2, 4, .3, coat.shade(1).ink("s", silver[4]).band(1, 1, metal.shade(-1)));
        });
        for (int i = 1; i >= -1; i -= 2) {
            Model.Bone cuff = model.get(i > 0 ? "foreR" : "foreL").bone("cuff", 0, -4.6, .6);
            cuff.over(-1.5, -4, -1, 3, 4, 3, .25, lace.torn(2).side(Paint.UP, NOTHING));
        }
        // Long hands. He takes care of them.
        both("hand", b -> b.box(-1.5, -2, -1.5, 3, 3, 3, skin.on(Paint.NORTH, 0, 0, "...", "1.1", "1.1")).box(-1.5, -3, -1.5, 1, 1, 2, skin.shade(-1)).box(.5, -3.4, -1.5, 1, 2, 2, skin).box(-.5, -3.6, -1.4, 1, 2, 2, skin.shade(1)));
        model.get("handL").box(-.6, -2.4, -1.9, 1, 1, 1, Coat.flat(Coat.ramp(0x8EC8B4)));
        // The ruff has not stood up since he went in.
        Coat pleats = Coat.flat(linen).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> linen[u % 3 == 0 ? 1 : u % 3 == 1 ? 4 : 3]).side(Paint.UP, (f, x, y, z, u, v, w, h) -> linen[Math.max(Math.abs(u * 2 - w + 1), Math.abs(v * 2 - h + 1)) > w - 4 ? 5 : (u + v) % 2 == 0 ? 2 : 4]);
        Model.Bone neck = chestBone.bone("neck", 0, 13, -.3).joined();
        neck.box(-1.5, -.5, -1.5, 3, 4, 3, skin.shade(-1)).box(-5, .2, -5, 10, 1, 10, -6, 0, 3, pleats).box(-4.4, 1.1, -3.6, 9, 1, 8, 7, 0, -2, pleats.shade(-1));
        // His chain of office. It was in the water before he was.
        Coat fish = Coat.flat(eel).side(Coat.ROUND, (f, x, y, z, u, v, w, h) -> eel[(x * 3 + y * 2 & 3) == 0 ? 2 : v == 0 ? 5 : 3]).side(Paint.DOWN, Coat.flat(Coat.ramp(0xC9CFBE, .7)));
        chestBone.front(-7, 5.4, -4.9, 2, fish,
                " ..         .. ",
                "..           ..",
                "..           ..",
                "...         ...",
                " ..         .. ",
                " ...       ... ",
                "  ....   ....  ",
                "    .......    ",
                "      ...      ");
        for (int i = -1; i <= 1; i += 2) chestBone.box(i > 0 ? 5 : -7, 13, -4, 2, 2, 8, fish);
        chestBone.box(-5, 13, 3, 10, 2, 2, fish);
        Model.Bone a = chestBone.bone("eel", -6, 14, -3.4).joined().turned(20, 18, 0), b = a.bone("eel2", 0, 3.6, 0).joined().turned(34, 0, -8), h = b.bone("eelHead", 0, 3.6, 0).joined().turned(28, 0, 0);
        a.box(-1, -1, -1, 2, 5, 2, fish);
        b.box(-1, -.4, -1, 2, 4, 2, fish.shade(1));
        h.box(-1.5, -.6, -3, 3, 2, 4, fish.ink("e", 0xE8F4D8).on(Paint.EAST, 1, 0, "..e").on(Paint.WEST, 0, 0, ".e.")).box(-1, -.8, -5, 2, 2, 2, fish.shade(1).ink("k", deep[0]).on(Paint.EAST, 0, 1, "kk").on(Paint.WEST, 0, 1, "kk").on(Paint.NORTH, 0, 1, "kk"));
        // A long face, shaved this morning, as every morning.
        Coat face = skin.ink("ekmbs", 0xC0CFF6E4, 0x22302F, 0x5C6E74, flesh[1], flesh[2]);
        headBone.box(-3.5, 0, -4, 7, 9, 7, face.on(Paint.NORTH, 0, 0, ".......", ".......", ".......", "skk.kks", ".ke.ek.", "s.....s", "ss...ss", ".smmms.", "1.....1"));
        headBone.box(-.5, 2.8, -5, 1, 4, 1, skin.shade(1)).box(-1, 2.4, -4.8, 2, 1, 1, skin);
        headBone.box(-2, -.8, -4.2, 4, 2, 4, skin.shade(-1));
        for (int i = -1; i <= 1; i += 2) headBone.box(i > 0 ? 3.2 : -4.2, 3.2, -1, 1, 3, 2, skin.shade(-1));
        Model.Bone lids = headBone.bone("lids", 0, 5, -4.1).joined();
        lids.over(-2.5, -1, 0, 2, 1, 1, .06, skin.shade(-1)).over(.5, -1, 0, 2, 1, 1, .06, skin.shade(-1));
        for (int i = -1; i <= 1; i += 2) headBone.side(i, "brow", 1.6, 6.2, -4.2).joined().box(-1.2, -.5, -.4, 3, 1, 1, 0, 0, 10, black);
        headBone.over(-3.5, 5, -4, 7, 4, 7, .5, black.on(Paint.NORTH, 0, 0, ".......", ".._._..", "._____.", "._____.").side(Paint.DOWN, NOTHING));
        Model.Bone t1 = headBone.bone("hair", 0, 7, 3).joined(), t2 = t1.bone("hair2", 0, -7, .4).joined(), t3 = t2.bone("hair3", 0, -6, 0).joined();
        t1.box(-3.5, -7, -.6, 7, 8, 2, black);
        t2.box(-4, -6, -.6, 8, 7, 1, black.shade(-1));
        t3.box(-4, -7, -.6, 8, 8, 1, black.torn(4));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone l = headBone.side(i, "lock", 3.9, 7, -2.2).joined(), m = l.bone("lockEnd", 0, -6, 0).joined();
            l.box(-.5, -6, -.5, 1, 7, 2, black);
            m.box(-.5, -6, -.3, 1, 7, 1, black.shade(1).torn(3));
        }
        // A silver circlet, and reeds standing up out of it: silver too, but for the two that grew there since.
        headBone.over(-3.5, 7, -4, 7, 1, 7, .85, metal.ink("g", 0x7FC7AE).on(Paint.NORTH, 3, 0, "g"));
        Coat reed = Coat.wood(Coat.ramp(0x7E8B4E)), mace = Coat.fur(Coat.ramp(0x6A4630));
        double[][] at = {{-3.9, -4.4, 4, -9, 9}, {-2, -4.9, 7, -5, 4}, {0, -5, 10, -4, 0}, {2, -4.9, 6, -5, -4}, {3.9, -4.4, 4, -9, -9}, {4.4, -1.6, 7, 0, -14}, {-4.4, -1.6, 5, 0, 14}};
        for (int i = 0; i < at.length; i++) {
            double[] r = at[i];
            int tall = (int) r[2];
            boolean grew = i == 1 || i == 5;
            headBone.box(r[0] - .5, 7.6, r[1] - .5, 1, tall, 1, r[3], 0, r[4], grew ? reed : metal.shade(i == 2 ? 1 : 0));
            if (!grew) continue;
            double lean = Math.sin(Math.toRadians(-r[4])) * tall, lie = Math.sin(Math.toRadians(r[3])) * tall;
            headBone.over(r[0] - .5 + lean * .8, 7 + tall, r[1] - .5 + lie * .8, 1, 2, 1, .3, r[3], 0, r[4], mace);
        }
        cloak(coat.shade(-1).bottom(1, dark.patches(3, true, weed)), 12, 12.4, 4.2, 9, 4);
        Model.Bone train = model.get("cloak3");
        for (int i = 0; i < 4; i++) train.box(-5.5 + i * 3.3, -11 - i % 2 * 2, -.2, 1, 6, 1, weed);
        // What was lost in the mere and never asked for again. The sword was somebody's good one.
        Coat steel = Coat.plate(Coat.ramp(0x9FB4B2)).ink("v", 0x4F7466), rope = Coat.mail(Coat.ramp(0x8A7C5A));
        Model.Bone s = sword("handR", 31, steel, Coat.plate(Coat.ramp(0x6E8A78)), Coat.leather(DARK), true);
        s.front(-3, -3, -5, 1, Coat.plate(Coat.ramp(0x6E8A78)), " .... ", ".    .", ".    .", ".    .", ".    .", " .... ").box(-1, -3.4, -6, 1, 1, 2, weed);
        Model.Bone f = model.get("handR").bone("hook", 0, 0, 0);
        Coat pole = Coat.shaft(Coat.ramp(0x5B4A38)).patches(6, true, weed);
        Coat iron = Coat.plate(Coat.ramp(0x67757C)).patches(4, true, Coat.flat(Coat.ramp(0x9A5A38)));
        f.box(-1, -1, -34, 2, 2, 62, pole).over(-1, -1, -33, 2, 2, 6, .4, iron).over(-1, -1, 4, 2, 2, 5, .35, rope).over(-1, -1, -14, 2, 2, 4, .35, rope);
        f.cut(-.5, -9.5, -46, 1, iron.ink("e", silver[6]),
                "ee             ",
                ".eeee..........",
                "..ee...........",
                "       ..      ",
                "   e    ..     ",
                "  e     ...    ",
                "  e      ..    ",
                "  e.    ...    ",
                "   ..   ..     ",
                "    ......     ",
                "      ..       ");
        Model.Bone wreck = f.bone("wrack", 0, -1, -30).joined();
        wreck.box(-.5, -8, -1, 1, 8, 2, weed.torn(3)).box(-.5, -6, 2, 1, 6, 1, weed.shade(1).torn(2));
        model.mark("tip 3", f, 0, 0, -46).mark("root 3", f, 0, 0, -26).mark("eyes", headBone, 0, 4.5, -5).mark("mouth", headBone, 0, 1.5, -5).mark("hand", model.get("handR"), 0, -2, 0).mark("palm", model.get("handL"), 0, -2, 0);
        ready();
        legs(4, 2);
        limbs.get(footR).readyFront = 4;
        limbs.get(footL).readyFront = -3.4f;
        limbs.get(footL).readyOut = 2;
        // One hand for whoever has come, and the other behind his back, as he was taught.
        arms(hand(8.2, -1.4, -1.6, 4, -46, 0), hand(5.5, 7.4, -10, 14, 12, 60), hand(8.4, 1, -3, 4, -30, 20), hand(-2, 1.6, 4.6, 60, -40, 0, -20), hand(-2.4, 2.4, 5.2, 60, -40, 0, -20), hand(-3, 2.4, 5, 60, -40, 0, -20));
        twoHands("hookR", 0, 0, 17, 0);
        grip = dial("grip");
        wet = dial("wet");
        this.sword = model.get("swordR").index;
        this.hook = f.index;
        eel1 = a.index;
        eel2 = b.index;
        eelHead = h.index;
        hair = t1.index;
        locks[0] = model.get("lockR").index;
        locks[1] = model.get("lockL").index;
        dangle("hair", 0, -7, 0, 16, 2.6, -34, 70);
        dangle("hair2", 0, -6, 0, 11, 2.3, -30, 62);
        dangle("hair3", 0, -7, 0, 8, 2, -26, 62);
        dangle("lockR", 0, -6, 0, 14, 2.6, -30, 60);
        dangle("lockL", 0, -6, 0, 14, 2.6, -30, 60);
        dangle("lockEndR", 0, -6, 0, 9, 2.2, -26, 60);
        dangle("lockEndL", 0, -6, 0, 9, 2.2, -26, 60);
        dangle("skirt", 0, -16, 0, 20, 3, 20, 58);
        dangle("train", 0, -16, 0, 16, 2.8, 10, 62);
        dangle("sideR", 0, -16, 0, 24, 3.4, 20, 40);
        dangle("sideL", 0, -16, 0, 24, 3.4, 20, 40);
        dangle("cloak", 0, -9, 0, 24, 3, -40, 42);
        dangle("cloak2", 0, -9, 0, 12, 2.4, -36, 46);
        dangle("cloak3", 0, -9, 0, 8, 2, -30, 50);
        dangle("cuffR", 0, -4, 0, 20, 3, -10, 60);
        dangle("cuffL", 0, -4, 0, 20, 3, -10, 60);
        dangle("wrackR", 0, -8, 0, 20, 3, 200, 80);
        behind(.05, "head");
        size = new Size(.9, 2.6, 2.2).part("head", -4.5, -1, -5.5, 9, 11, 9.5, 1.6).part("chest", -5.5, 0, -4, 11, 14, 8, 1).part("hip", -5, -16, -3.5, 10, 20, 7, .8);
        foil();
        boatHook();
        water();
        ended(K);
    }

    /** Act one, and again at the end: a gentleman's sword, in one hand. */
    private void foil() {
        // Back along his ribs with the point still on you, and then all of him goes in behind it.
        act(new Act("lunge", .84, .99, 1.8, 4.9, 20).going(.64, .92, 2.5)).big(K)
                .key(.3, "chest 4 -20 0 | hip 0 -8 0 | hip+ 0 -.8 2.4 | head -3 18 0 | handR@ 6.4 7.4 -3 18 3 70 | footR@ 0 1.6 4 0 10")
                .key(.62, 's', "chest 9 -34 0 | hip 3 -12 0 | hip+ 0 -2.6 4.6 | head -8 32 0 | handR@ 7 8 2.4 32 3 80 | footR@ 0 2.4 6 0 16")
                .key(.85, 'i', "chest -15 10 0 | hip -9 6 0 | hip+ 0 -4 -4.6 | head 17 -12 0 | handR@ 2.4 9 -12.6 -16 1 90 | handL@ -8 4 5 30 -10 0 | footR@ 0 0 -40 | footL@ 0 0 -4 0 -26")
                .key(.99, 'o', "chest -17 13 0 | hip -10 8 0 | hip+ 0 -4.6 -5.4 | head 19 -16 0 | handR@ 2 9 -13 -20 0 90 | footL@ 0 0 -10 0 -30")
                .key(1.28, 's', "chest -12 8 0 | hip -7 4 0 | hip+ 0 -3.6 -3.4 | head 13 -10 0 | handR@ 3.6 6 -10 -8 -14 70 | handL@ -5 3 5 50 -30 0 | footL@ 0 0 -22 0 -8");
        // From high on his right, down across. He apologises with his face.
        act(new Act("cut", .7, .86, 1.5, 3.7, 110).going(.54, .8, 1.1)).big(K)
                .key(.28, "chest 4 -24 -3 | hip 0 -10 0 | hip+ .4 -.4 1.6 | head -3 22 0 | handR@ 7 11 -2 -14 74 -10")
                .key(.54, 's', "chest 8 -34 -5 | hip 2 -14 0 | hip+ .6 -.6 2.6 | head -6 32 0 | handR@ 7.4 13 .6 -20 104 -20 | footR@ 0 1.4 1")
                .key(.72, 'i', "chest -8 14 5 | hip -4 8 0 | hip+ 0 -1.8 -2.6 | head 6 -12 0 | handR@ 2.6 6 -10.6 10 -2 -40 | handL@ -6 4 5 40 -20 0 | footR@ 0 0 -18 | footL@ 0 0 -2 0 -16")
                .key(.86, 'o', "chest -12 42 8 | hip -5 20 0 | hip+ -.4 -2.4 -3.2 | head 9 -36 0 | handR@ -4.4 2.4 -8 72 -24 -50 | footL@ 0 0 -6 0 -22")
                .key(1.14, 's', "chest -10 36 7 | hip -4 16 0 | hip+ -.4 -2 -2.4 | head 7 -32 0 | handR@ -4 2.2 -7.6 66 -24 -48 | footL@ 0 0 -14 0 0");
        act(new Act("backcut", .62, .78, 1.5, 3.7, 120).going(.46, .7, .9)).big(K)
                .key(.24, "chest -3 34 4 | hip 0 16 0 | hip+ -.6 -1.4 1 | head 3 -32 0 | handR@ -4.6 7 -7.6 84 6 90 | handL@ -3 4 4.4 60 -30 0")
                .key(.46, 's', "chest 1 46 5 | hip 0 22 0 | hip+ -1 -1.6 2 | head 0 -44 0 | handR@ -5.6 9 -6 106 14 96 | footR@ 0 1.4 0")
                .key(.64, 'i', "chest -2 -4 -3 | hip -2 -2 0 | hip+ .4 -1.8 -2.4 | head 2 2 0 | handR@ 4 8.4 -11 -4 4 88 | handL@ -7 4 4 30 -10 0 | footR@ 0 0 -14 | footL@ 0 0 -2 0 -14")
                .key(.78, 'o', "chest 4 -36 -6 | hip 1 -16 0 | hip+ .8 -1 -2.4 | head -3 32 0 | handR@ 9.4 10 -4 -74 16 80 | footL@ 0 0 -5 0 -20")
                .key(1.08, 's', "chest 3 -30 -4 | hip 0 -12 0 | hip+ .6 -1 -1.6 | head -2 26 0 | handR@ 9 8.4 -4 -60 10 70 | footL@ 0 0 -11 0 0");
        // He goes by you as a boat goes by, and one of his feet has not been lifted at all. What the sword does on the way one notices afterwards.
        act(new Act("glide", .74, 1.02, 1.75, 3.1, 250).going(.5, 1.06, 6)).big(K).holds(.1, .35)
                .key(.26, "chest 3 -30 0 | hip 0 -14 0 | hip+ 0 -1.2 2 | head -2 28 0 | handR@ 8 5 1 -96 2 -90 | handL@ -7 2 -6 0 -10 -90")
                .key(.5, 's', "chest -8 -46 -4 | hip -4 -22 0 | hip+ 0 -4 2.8 | head 9 46 0 | handR@ 8.6 3 3.4 -128 -4 -90 | handL@ -8 1 -7 10 -20 -90 | footL@ 0 0 4 -30 -10")
                .key(.74, 'l', "chest -20 -24 -8 | hip -10 -12 0 | hip+ 0 -5.6 -3 | head 20 26 0 | handR@ 8.6 4 -5 -70 -4 -90 | handL@ -9 4 4 40 -10 -90 | footR@ 0 0 -32 0 6 | footL@ 0 0 -18 -50 -14")
                .key(1.02, 'l', "chest -16 34 6 | hip -8 18 0 | hip+ 0 -5.2 -3 | head 14 -24 0 | handR@ -2 6 -10 66 -2 -90 | handL@ -9 6 4 50 0 -90 | footR@ 0 0 -86 0 6 | footL@ 0 0 -66 -50 -14")
                .key(1.24, 'o', "chest -6 48 6 | hip -2 26 0 | hip+ 0 -3.4 -1 | head 4 -38 0 | handR@ -4.6 7 -8 92 2 -84 | footR@ 0 0 -84 0 0 | footL@ 0 0 -72 -30 0");
        // Round, like somebody who has been spoken to from behind at a ball, and all he stands in goes round with him.
        act(new Act("swirl", .78, 1.02, 1.8, 3.9, 340).going(.5, .84, .3)).big(K).holds(.1, .35)
                .key(.28, "chest 3 -28 0 | hip 0 -14 0 | hip+ 0 -.4 1 | head -2 26 0 | handR@ 8 8 -1 -84 10 -90 | handL@ -6 9 -6 0 20 -40")
                .key(.48, 's', "chest 4 -44 -4 | hip 0 -24 0 | hip+ 0 -1 1.6 | head -2 40 0 | handR@ 8.4 8 1.6 -110 8 -90 | handL@ -8 10 -3 30 30 -40 | footL@ 0 1.4 -2")
                .key(.63, 'i', "chest -4 -14 -6 | hip -2 160 0 | hip+ 0 -2 0 | head 2 34 0 | handR@ 7.6 7.4 -7 -50 2 -90 | handL@ -10 10 2 50 30 -60 | footR@ -4 1 -2 160 0 | footL@ 4 .6 -2 160 0")
                .key(.79, 'l', "chest -6 8 -4 | hip -3 338 0 | hip+ 0 -2.4 -1 | head 3 6 0 | handR@ 5 7 -10.6 -10 0 -90 | handL@ -10 10 2 50 30 -60 | footR@ 0 1 -3 340 0 | footL@ 0 0 -2 340 0")
                .key(1.02, 'l', "chest -6 44 4 | hip 0 380 0 | hip+ -.6 -2.4 -1 | head 3 -38 0 | handR@ -4.6 6.4 -8 78 -4 -84 | handL@ -8 7 3 50 0 -40 | footR@ 0 0 -4 360 0 | footL@ 0 0 -3 360 0")
                .key(1.34, 's', "chest -4 30 3 | hip 0 372 0 | hip+ -.4 -1.6 0 | head 2 -28 0 | handR@ -4 6 -7.6 66 -6 -50 | handL@ -4 3 4 60 -30 0")
                .key(1.8, 's', "chest 0 0 0 | hip 0 360 0 | hip+ 0 0 0 | head 0 0 0 | footR@ 0 0 -3.8 360 0 | footL@ 0 0 -3.8 360 0");
        // Three fingers up, one after the other, as one orders something at table.
        act(new Act("wells", .9, .9, 2.1, 0, 0)).holds(.16, .4).big(K)
                .key(.5, 's', "chest -12 16 0 | hip -5 8 0 | hip+ 0 -2.6 0 | head 14 -14 0 | handL@ -7 1 -9 0 -40 0 | handR@ 9 3 1 -50 -20 40")
                .key(.9, 'o', "chest 8 20 4 | hip 2 8 0 | hip+ 0 .2 0 | head 4 -18 0 | handL@ -7.4 13 -10 0 60 90 | handR@ 9 3 2 -60 -20 40")
                .key(1.06, 's', "handL@ -7.4 10.6 -10 0 40 90 | chest 2 18 2").key(1.24, 'o', "handL@ -8 14 -10 0 66 90 | chest 9 22 4")
                .key(1.4, 's', "handL@ -8 11 -10 0 40 90 | chest 2 18 2").key(1.58, 'o', "handL@ -8.4 15 -9.6 0 76 90 | chest 11 24 5 | head 8 -20 0");
        // He makes you his bow, all the way down, and what he stands in goes out from him as far as the walls.
        act(new Act("bow", 1.18, 1.3, 2.5, 3.4, 360)).holds(.16, .4).big(K)
                .key(.34, 's', "chest 8 0 0 | hip+ 0 .5 .6 | head 9 0 0 | handR@ 4 9.4 -7 -40 72 0 | handL@ -3 8.6 -5.4 -50 20 0")
                .key(.72, 's', "chest 11 0 0 | hip 2 0 0 | hip+ 0 .4 1.4 | head 2 0 0 | handR@ 7.6 11.4 -5 -50 50 30 | handL@ -9 9 -4 -10 10 -40 | footL@ 0 1.6 8")
                .key(1.02, 's', "chest -14 0 0 | hip -12 0 0 | hip+ 0 -3 2 | head 4 0 0 | handR@ 11 7 -2 -70 10 60 | handL@ -12 5 0 60 -10 -40 | footL@ 0 0 13 0 -20")
                .key(1.2, 'i', "chest -38 0 0 | hip -24 0 0 | hip+ 0 -6 3 | head -8 0 0 | handR@ 12 1.6 1 -96 -6 90 | handL@ -12 1 0 60 -30 -60 | footL@ 0 0 15 0 -40")
                .key(1.62, 's', "chest -40 0 0 | hip -24 0 0 | hip+ 0 -6.2 3 | head -14 0 0 | handR@ 12 1.2 1 -96 -8 90")
                .key(2.1, 's', "chest -10 0 0 | hip -6 0 0 | hip+ 0 -2 1 | head 8 0 0 | handR@ 8 4 -6 -20 -10 60 | handL@ -6 3 2 40 -40 0 | footL@ 0 0 4 0 0");
    }

    /** Act two: nine feet of boatman's pole, and no more manners than it needs. */
    private void boatHook() {
        // Over your shoulder, and home with you. The blow is in the coming back.
        act(new Act("haul", 1.02, 1.2, 2.3, 6.2, 22).going(.8, 1.06, 1.2)).big(K)
                .key(.36, "chest 3 -34 0 | hip 0 -16 0 | hip+ 0 -1.6 2.6 | head -3 32 0 | handR@ 6.6 7.4 0 24 6 0 | #grip 1 | footR@ 0 1 3")
                .key(.74, 's', "chest 6 -50 0 | hip 2 -22 0 | hip+ 0 -3 4.4 | head -6 46 0 | handR@ 7 9 5 44 4 0 | footR@ 0 1.6 5 0 12 | jaw 0 0 0")
                .key(1.03, 'i', "chest -14 14 0 | hip -8 10 0 | hip+ 0 -3.6 -4 | head 15 -16 0 | handR@ 2.4 8.6 -11.4 -18 2 0 | footR@ 0 0 -19 | footL@ 0 0 -2 0 -20")
                .key(1.2, 'l', "chest -15 17 0 | hip+ 0 -3.8 -4.4 | handR@ 2 8.4 -11.8 -20 -2 0")
                .key(1.48, 'o', "chest 10 -38 -4 | hip 2 -18 0 | hip+ 0 -4.4 3.6 | head -4 34 0 | handR@ 7.4 3 3 34 -2 0 | footL@ 0 0 -6 0 0")
                .key(1.9, 's', "chest 4 -20 0 | hip 0 -8 0 | hip+ 0 -2 1 | head -2 18 0 | handR@ 7 4 -2 20 8 0 | footL@ 0 0 -14");
        // Round his head on the long end, and then flat over the water at the height of a knee.
        act(new Act("reap", 1.06, 1.34, 2.3, 5.2, 210).going(.9, 1.2, .7)).big(K)
                .key(.34, "chest 4 -30 -4 | hip 0 -12 0 | hip+ .4 -.6 1.6 | head -2 28 0 | handR@ 7.6 11 -2 -40 30 0 | #grip 1")
                .key(.8, 's', "chest 2 -66 -10 | hip 0 -30 0 | hip+ 1.2 -2.6 2.6 | head 2 58 4 | handR@ 7.6 8 3 -88 -2 0 | footR@ 0 1.4 0")
                .key(1.07, 'i', "chest -12 -8 0 | hip -6 0 0 | hip+ 0 -4.4 -1.6 | head 12 8 0 | handR@ 5 2.6 -9.6 -24 -16 0 | footR@ 0 0 -11 | footL@ 0 0 0")
                .key(1.34, 'l', "chest -12 62 8 | hip -6 32 0 | hip+ -1 -4.4 -2.4 | head 10 -50 0 | handR@ -4 3.6 -9 80 -14 0 | footL@ 0 0 -3 0 -20")
                .key(1.5, 'o', "chest -8 76 10 | hip -4 38 0 | hip+ -1.4 -3.6 -2 | head 6 -62 0 | handR@ -5.6 5 -7.6 104 -8 0")
                .key(1.9, 's', "chest -4 40 4 | hip -2 18 0 | hip+ -.6 -2 -1 | head 2 -34 0 | handR@ -1 6 -8 50 20 0 | footL@ 0 0 -9 0 0");
        // The butt of it, for whoever has come in close.
        act(new Act("butt", .6, .72, 1.3, 2.9, 60).going(.44, .64, .8)).big(K)
                .key(.3, "chest 2 30 0 | hip 0 12 0 | hip+ 0 -1 1.6 | head 0 -28 0 | handR@ 0 9 -8 70 30 0 | #grip 1")
                .key(.46, 's', "chest 4 36 0 | hip 0 16 0 | hip+ 0 -1.4 2.2 | head 0 -34 0 | handR@ -1 10 -7 84 34 0")
                .key(.61, 'i', "chest -8 -24 0 | hip -4 -14 0 | hip+ 0 -2 -2.6 | head 8 22 0 | handR@ 5 6 -8 150 -6 0 | footL@ 0 0 -14 | footR@ 0 0 0 0 -12")
                .key(.74, 'o', "chest -9 -30 0 | hip+ 0 -2.2 -3 | handR@ 6 6 -8 160 -8 0")
                .key(1, 's', "chest -4 -14 0 | hip -2 -6 0 | hip+ 0 -1 -1 | head 4 12 0 | handR@ 4 6 -8 90 10 0 | footR@ 0 0 -7 0 0");
    }

    /** What he does with the water itself. */
    private void water() {
        // Down on his heels with one arm in it to the elbow, looking at you the while; and up again with something in that hand.
        act(new Act("fetch", .95, .95, 2, 0, 0)).holds(.16, .35).big(K)
                .key(.5, 's', "chest -24 -14 -6 | hip -12 0 0 | hip+ 0 -5.4 1 | head 26 12 0 | handR@ 7 -2 -5 0 -60 0 | footR@ 0 0 -3 | footL@ 0 0 4 0 -40")
                .key(.9, 's', "chest -34 -18 -8 | hip -16 0 0 | hip+ 0 -7.6 1 | head 36 14 0 | handR@ 7.4 -6 -5 0 -76 0 | footL@ 0 0 5 0 -50")
                .key(1.35, 'o', "chest 6 -10 0 | hip 2 0 0 | hip+ 0 .4 0 | head 2 8 0 | handR@ 8 13 -5 -20 60 0 | footL@ 0 0 0 0 0")
                .key(1.65, 's', "chest 4 -6 0 | hip 0 0 0 | head 2 4 0 | handR@ 7.4 11 -7 -6 48 20");
        // He looks at you, folds his hands, and is no longer there.
        act(new Act("under", 1, 1, 1.05, 0, 0)).holds(.14, .001).big(1)
                .key(.3, 's', "chest 4 0 0 | head 4 0 0 | handR@ 3 9 -6 40 74 0 | handL@ -3 9 -6 -40 40 0 | hip+ 0 .6 0")
                .key(1, 'i', "chest 0 0 0 | head 10 0 0 | hip+ 0 -48 0 | footR@ 0 -47 0 0 -20 | footL@ 0 -47 0 0 -20 | handR@ 3 9 -6 40 82 0 | handL@ -3 9 -6 -40 40 0")
                .key(1.05, "hip+ 0 -48 0");
        // And here he is.
        act(new Act("up", .32, .5, 1.6, 3.6, 130)).holds(.001, .3).big(K)
                .key(.001, 'l', "hip+ 0 -36 0 | footR@ 0 -44 0 0 -20 | footL@ 0 -44 0 0 -20 | chest -10 50 0 | head 20 -40 0 | handR@ -4 1 -7 70 -40 90")
                .key(.34, 'o', "hip+ 0 1.6 0 | footR@ 0 1 0 0 -20 | footL@ 0 1 0 0 -20 | chest 2 0 0 | head 4 0 0 | handR@ 4 10 -11 0 30 90 | handL@ -8 6 2 20 0 0")
                .key(.5, 'o', "hip+ 0 .4 0 | chest 12 -40 -6 | hip 3 -14 0 | head -4 34 0 | handR@ 9 15 -2 -60 80 80 | footR@ 0 0 0 0 0 | footL@ 0 0 0 0 0")
                .key(.9, 's', "hip+ 0 -1.4 0 | chest 6 -30 -4 | hip 0 -10 0 | head -2 26 0 | handR@ 8 11 -3 -40 50 60 | handL@ -4 3 4 50 -30 0");
        // First all of it comes to him.
        act(new Act("tide", 1.9, 2.1, 3.4, 0, 0)).holds(.25, .5).big(K)
                .key(.5, 's', "chest -10 0 0 | hip+ 0 -2 -1 | head 8 0 0 | handR@ 7 4 -12 10 -10 90 | handL@ -7 4 -12 -10 -10 -90")
                .key(1.5, 's', "chest 15 0 0 | hip 5 0 0 | hip+ 0 .4 2.6 | head 6 0 0 | handR@ 4.6 9 -3 30 50 60 | handL@ -4.6 9 -3 -30 50 -60 | footR@ 0 0 4")
                .key(1.74, 's', "chest 19 0 0 | hip 7 0 0 | hip+ 0 1 3.4 | head 2 0 0 | handR@ 5 11.4 -1 40 70 60 | handL@ -5 11.4 -1 -40 70 -60 | footR@ 0 1.6 5")
                .key(1.92, 'i', "chest -18 0 0 | hip -9 0 0 | hip+ 0 -3.6 -3.4 | head 16 0 0 | handR@ 7 9 -12 -10 0 90 | handL@ -7 9 -12 10 0 -90 | footR@ 0 0 -11 | footL@ 0 0 0 0 -20")
                .key(2.1, 'o', "chest -22 0 0 | hip+ 0 -4 -4 | handR@ 9 8 -11 -40 0 90 | handL@ -9 8 -11 40 0 -90")
                .key(2.8, 's', "chest -12 0 0 | hip -5 0 0 | hip+ 0 -2.4 -2 | head 8 0 0 | handR@ 8 3 -8 -10 -20 40 | handL@ -7 3 -6 0 -20 -30 | footL@ 0 0 -6 0 0");
        // Palm up, slowly, as one asks somebody to stand.
        act(new Act("call", 1.2, 1.2, 2.3, 0, 0)).holds(.2, .4).big(K)
                .key(.5, 's', "chest -16 10 0 | hip -6 0 0 | hip+ 0 -3.4 0 | head 18 -8 0 | handL@ -7 -1 -7 -10 -50 0 | handR@ 9 4 -3 -30 20 60")
                .key(1.15, 's', "chest 8 14 4 | hip 2 0 0 | hip+ 0 .6 0 | head 8 -12 0 | handL@ -8 12.6 -9 0 46 90 | handR@ 9 6 -2 -40 20 60")
                .key(1.6, 's', "chest 9 16 4 | head 9 -14 0 | handL@ -8 13.6 -9 0 56 90");
        act(new Act("reel", 9, 9, 1.3, 0, 0)).holds(.06, .4).big(K)
                .key(.12, 'o', "chest 20 -16 6 | hip 7 0 0 | hip+ 0 -1.6 3.4 | head 18 10 -8 | handR@ 10 8 -1 -50 30 40 | handL@ -9 9 -5 20 50 0 | footL@ 0 0 9")
                .key(.5, 's', "chest -12 -8 4 | hip -4 0 0 | hip+ 0 -3.6 2 | head -8 4 6 | handL@ -1.5 9 -5.6 -50 40 0 | handR@ 9 2 -4 -20 -30 20")
                .key(.9, 's', "chest -6 0 0 | hip+ 0 -2 1 | head 6 0 0");
        // One does not receive sitting down.
        act(new Act("wake", 3.3, 3.3, 3.5, 0, 0)).holds(.001, .4).big(K)
                .key(.001, 'l', seat(0))
                .key(.7, 's', seat(1))
                .key(1.15, 's', "hip+ 0 -6 -2 | hip -16 0 0 | chest -26 0 0 | head 34 0 0 | footR@ 0 0 -6 0 0 | footL@ 0 0 -5 0 0 | handR@ 7 1 -7 0 -30 0 | handL@ -7 1 -7 0 -30 0")
                .key(1.7, 's', "hip+ 0 0 -4.4 | hip 0 0 0 | chest 3 0 0 | head 2 0 0 | footR@ 0 0 -6 | footL@ 0 0 -5 | handR@ 7.4 -1 -3 0 -40 0 | handL@ -5 3 -5 -40 20 0")
                .key(2.2, 's', "hip+ 0 -1 -4 | chest -16 0 0 | hip -7 0 0 | head -12 0 0 | handR@ 2.4 8 -6 50 30 0 | handL@ -2 1.6 4.6 60 -40 0")
                .key(2.75, 's', "hip+ 0 0 -4.4 | chest 4 0 0 | hip 0 0 0 | head 4 0 0 | handR@ 2.4 8.6 -6 50 30 0");
        // To bare stone, and nothing to breathe. He goes on trying to do it politely.
        act(new Act("gasp", 9, 9, 2.2, 0, 0)).holds(.1, .4).big(K)
                .key(.3, 'o', "chest -24 0 0 | hip -10 0 0 | hip+ 0 -7 1 | head -6 0 0 | handL@ -2 10 -5 -60 40 0 | footL@ 0 0 6 0 -50")
                .key(.8, 's', "chest -6 0 4 | head 22 0 -6 | hip+ 0 -6 1").key(1.3, 's', "chest -22 0 -3 | head -4 0 5 | hip+ 0 -7.4 1").key(1.8, 's', "chest -8 0 0 | head 12 0 0 | hip+ 0 -4 0 | footL@ 0 0 3 0 -20");
    }

    /** In his chair: 0 listening, 1 having noticed. */
    private static String seat(int n) {
        return "hip+ 0 -5.5 0 | hip 0 0 0 | chest " + (n == 0 ? "-3 6 3" : "0 0 0") + " | head " + (n == 0 ? "-4 -6 7" : "2 0 0") + " | footR@ .6 0 -6 0 0 | footL@ -.6 0 -" + (n == 0 ? "9 0 14" : "5 0 0")
                + " | handR@ 7.6 2.6 -6 4 0 0 | handL@ " + (n == 0 ? "-3.4 12 -5.6 -30 70 0" : "-7.6 2.6 -6 -4 0 0");
    }

    @Override
    protected void mood(Pose p, Motion m, State s) {
        if (m.mood != Motion.SIT) {
            super.mood(p, m, s);
            return;
        }
        // At home, of an evening, hearing what somebody has to say: chin on two fingers.
        float k = Ease.soft(m.moodIn) * (1 - s.dead) * (1 - s.rooted), t = m.time, g = (float) K;
        move(p, hip, 0, -5.5 * g * k, 0);
        turn(p, chest, (-3 + wave(t * .11)) * k, 6 * k, 3 * k);
        turn(p, head, -4 * k, (-6 + 8 * wave(t * .07)) * k, 7 * k);
        foot(s, footR, .6f * k, 0, -6 * k, 0);
        foot(s, footL, -.6f * k, 0, -9 * k, 14 * k);
        float drum = Math.max(0, wave(t * .9)) * Math.max(0, wave(t * .05));
        aim(s, handR, new float[]{7.6f * g, 2.6f * g + drum, -6 * g}, k, 4, 0, 0);
        aim(s, handL, new float[]{-3.4f * g, 12 * g, -5.6f * g}, k, -30, 70, 0);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float calm = (1 - s.dead) * (1 - m.broken), t = m.time + m.seed * .31f;
        // He does not so much walk as arrive: and he is never quite still, as nothing is that hangs in water.
        move(p, hip, wave(t * .13) * .5 * calm * (1 - s.rooted), wave(t * .19) * .35 * calm * (1 - s.rooted), 0);
        turn(p, hair, wave(t * .17) * 9 * calm + 6 * calm, 0, wave(t * .11) * 10 * calm);
        for (int i = 0; i < 2; i++) turn(p, locks[i], wave(t * .15 + i * .4) * 12 * calm, 0, (i == 0 ? 1 : -1) * (8 + 8 * wave(t * .12 + i * .3)) * calm);
        if ((m.lost & LOW) != 0 && (m.lost & HOOK) == 0) {
            // Side on, low, and his weight on what is behind him: the blade lies along the water and points at somebody's knee.
            float k = s.ready * (1 - s.rooted) * (1 - s.running), g = (float) K, slow = wave(t * .4f);
            turn(p, hip, 0, -20 * k, 0);
            turn(p, chest, -9 * k, -34 * k, -4 * k);
            turn(p, head, 8 * k, 48 * k, 4 * k);
            move(p, hip, 0, -3 * k, 1.4 * k);
            s.point[0] = 8 * g;
            s.point[1] = 2.4f * g;
            s.point[2] = -4.4f * g;
            aim(s, handR, s.point, k, 20, -12 + slow * 3, -90);
            s.point[0] = -6.4f * g;
            s.point[1] = (3.4f + slow * .5f) * g;
            s.point[2] = -8 * g;
            aim(s, handL, s.point, k, 0, -14, -90);
        }
        if ((m.lost & HOOK) == 0) return;
        // With a pole it takes both hands, and the manners go.
        float k = s.ready * (1 - s.rooted) * (1 - s.running), g = (float) K;
        s.point[0] = 2.4f * g;
        s.point[1] = 4.6f * g;
        s.point[2] = -7 * g;
        aim(s, handR, s.point, k, -16, 24, 0);
        s.point[0] = 6.4f * g;
        s.point[1] = 3 * g;
        s.point[2] = -4 * g;
        aim(s, handR, s.point, s.running * (1 - s.rooted), 16, 40, 0);
        turn(p, chest, 0, -52 * k, 0);
        turn(p, head, 0, 40 * k, 0);
        s.dial[grip] += Math.max(s.ready, s.running) * (1 - s.rooted);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // It minds its own business, and then looks at you.
        float t = m.time + m.seed * .2f, look = Math.max(-1, Math.min(1, -m.lookYaw / 50)), sees = m.alert, calm = 1 - s.dead;
        turn(p, eel1, wave(t * .21) * 10 * calm - 40 * s.dead, wave(t * .13) * 16 * calm, wave(t * .17) * 9 * calm);
        turn(p, eel2, wave(t * .21 + .2) * 14 * calm, 0, wave(t * .17 + .22) * 14 * calm);
        turn(p, eelHead, wave(t * .21 + .4) * 10 * calm - 10 * sees, (wave(t * .09) * 30 * (1 - sees) + look * 50 * sees) * calm, 0);
        float a = (m.lost & SWORD) != 0 ? 1 : .001f, b = (m.lost & HOOK) != 0 ? 1 : .001f;
        for (int i = 6; i < 9; i++) {
            p.set[sword * 9 + i] *= a;
            p.set[hook * 9 + i] *= b;
        }
    }
}
