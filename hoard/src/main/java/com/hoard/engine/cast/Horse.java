package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Biscuit, who came home. Round as a barrel, the colour of her name, and with somebody's daisies in her teeth. */
public final class Horse extends Beast {
    private final int tail;

    public Horse() {
        super("horse");
        walkSpeed = 1.5f;
        runSpeed = 8;
        walkStride = 1.9f;
        runStride = 5;
        walkLift = 2.5f;
        runLift = 6;
        walkDown = .66f;
        runDown = .28f;
        bound = 4;
        stretch = 9;
        crouch = 0;
        stalk = -6;
        graze = 104;
        restless = .7f;
        int[] dun = Coat.ramp(0xB5874F, .5), cream = Coat.ramp(0xE9DAB6, .55), dark = Coat.ramp(0x6B4A32, .7);
        int eye = 0x1C1218;
        Coat fur = Coat.fur(dun), pale = Coat.flat(cream), mane = Coat.fur(cream), sock = Coat.flat(Coat.ramp(0xDCCBA6, .5)), hoof = Coat.flat(Coat.ramp(0x40312C)), strap = Coat.flat(Coat.ramp(0x7A2E28, .7)), nose = Coat.flat(Coat.ramp(0x9A7460, .6));
        // Lighter below, and where she lay down: there is hay on her.
        Coat hide = fur.bottom(2, Coat.flat(Coat.ramp(0xCDAA78, .6))), rump = hide.ink("h", 0xE6C868).on(Paint.EAST, 2, 2, "h..", ".h.", "..h");
        Model.Bone hip = model.root("hip", 0, 18, 8);
        hip.box(-4.5, -4, -4, 9, 9, 8, rump).box(-5, -5.5, -13, 10, 10, 10, hide).box(-3.5, -3, 3.6, 7, 7, 1, fur).box(-5.5, -4, -12, 11, 6, 8, hide).box(-4, -6.5, -12, 8, 2, 8, hide).box(-5, -2.5, -3, 10, 6, 5, fur);
        Model.Bone chest = hip.bone("chest", 0, 0, -11);
        chest.box(-4.5, -5, -7, 9, 10, 8, hide).box(-3, -4, -8, 6, 7, 1, fur);
        Model.Bone neck = chest.bone("neck", 0, 2.6, -4.6).turned(52, 0, 0);
        neck.box(-2.5, -3.5, -5, 5, 7, 8, fur).box(-2, -2.5, -11, 4, 6, 7, fur);
        // The mane stands up along the top and has gone over on one side.
        neck.box(-1, 3, -11, 2, 2, 13, mane.torn(1)).box(1.8, -.6, -10, 1, 5, 11, mane.torn(2));
        Model.Bone h = neck.bone("head", 0, 1, -10).turned(-80, 0, 0);
        h.box(-2.5, -3, -4, 5, 6, 6, fur.ink("ew", eye, 0xF4F0E4).on(Paint.EAST, 1, 1, "ew", "ee").on(Paint.WEST, 3, 1, "we", "ee").on(Paint.NORTH, 2, 0, "w"));
        h.box(-2, -2.6, -9, 4, 5, 5, fur.ink("w", cream[4]).on(Paint.UP, 1, 0, "ww", "ww", "ww", "ww", ".w")).box(-2, -2.8, -11, 4, 4, 2, nose.ink("n", dark[0]).on(Paint.NORTH, 0, 1, "n..n"));
        h.box(-1, 2.2, -4.6, 2, 2, 5, mane.torn(1)).box(-.5, 1.6, -5.6, 1, 1, 1, pale);
        h.over(-2, -2.6, -7, 4, 5, 1, .2, strap).over(-2.5, 1.6, -1, 5, 1, 1, .2, strap).over(-2.5, -3, -1, 5, 6, 1, .15, strap);
        Model.Bone jaw = h.bone("jaw", 0, -2.6, -3.4).joined();
        jaw.box(-1.5, -1, -6.6, 3, 1, 7, nose);
        // Three of them, by the stalks.
        Coat stalk = Coat.flat(Coat.ramp(0x5E7E36, .6)), petal = Coat.flat(Coat.ramp(0xF2EEE0, .4)).ink("y", 0xE8B83C).on(Paint.EAST, 1, 1, "y").on(Paint.NORTH, 1, 1, "y").on(Paint.SOUTH, 1, 1, "y");
        for (int i = 0; i < 3; i++) {
            Model.Bone d = jaw.bone("daisy" + i, 1.4, .1, -5.4 + i).turned(0, 20 - 22 * i, -18 - 24 * i);
            d.box(0, 0, 0, 4 + i % 2, 1, 1, stalk).box(4 + i % 2, -1.2, -1.2, 1, 3, 3, petal);
        }
        for (int i = -1; i <= 1; i += 2) {
            h.side(i, "ear", 1.6, 2.6, .6).joined().turned(-8, 0, -12).front(-1, 0, -.5, 1, fur.ink("p", 0xB98468), " .", ".p", ".p");
            Model.Bone arm = chest.side(i, "arm", 2.8, -3, -4);
            arm.box(-1.5, -6.6, -2, 3, 9, 4, fur);
            Model.Bone fore = arm.bone("fore", 0, -6.4, .3);
            fore.box(-1, -6.8, -1, 2, 7, 2, sock).over(-1, -1, -1, 2, 2, 2, .25, fur.shade(-1));
            fore.bone("paw", 0, -6.6, 0).box(-1.5, -2, -1.8, 3, 2, 3, hoof).over(-1.5, -1, -1.4, 3, 2, 3, .2, mane.torn(1));
            Model.Bone leg = hip.side(i, "leg", 2.9, -1.5, .4);
            leg.box(-1.6, -6.8, -3, 3, 9, 6, fur);
            Model.Bone shin = leg.bone("shin", 0, -7, -.6);
            shin.box(-1, -7.4, -.8, 2, 8, 2, sock).over(-1, -1.6, -1, 2, 3, 3, .2, fur.shade(-1));
            shin.bone("foot", 0, -7.6, .6).box(-1.5, -1.9, -1.8, 3, 2, 3, hoof).over(-1.5, -1, -1.4, 3, 2, 3, .2, mane.torn(1));
        }
        hip.bone("tail", 0, 4, 4).turned(66, 0, 0).box(-1.5, -1, 0, 3, 2, 5, mane).box(-2, -1.5, 4, 4, 3, 9, mane.torn(2));
        model.mark("eyes", h, 0, 0, -3).mark("mouth", h, 0, -2, -11);
        ready();
        legs(2, 1.4);
        tail = model.get("tail").index;
        dangle("earR", 4, 0, 0, 500, 16, 0, 40);
        dangle("earL", 4, 0, 0, 500, 16, 0, 40);
        size = new Size(1.1, 2.2, 2);
        behind(.02, "head");
        // Her nose into whoever is standing there; then a shake that goes all the way along.
        act(new Act("nose", 9, 9, 2.6, 0, 0)).holds(.1, .4).key(.5, "neck -26 0 0 | head 20 0 0").key(.9, "neck -30 0 0 | head 12 8 0").key(1.3, "neck -24 0 0 | head 22 -6 0").key(1.8, 'l', "neck -28 0 0 | head 16 0 0");
        act(new Act("shake", 9, 9, 1.5, 0, 0)).holds(.1, .3).key(.2, "neck -16 0 20 | head 0 0 14").key(.4, "neck -16 0 -22 | head 0 0 -16").key(.6, "neck -14 0 20 | head 0 0 14 | chest 0 0 4").key(.8, "neck -10 0 -14 | head 0 0 -10 | chest 0 0 -4").key(1, "neck -6 0 6 | head 0 0 4");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        turn(p, tail, -40 * s.running, wave(s.cycle) * 10 * s.running, 0);
        float flick = Ease.sometimes(m.time, m.seed + 3, 2.6f, .25f);
        if (flick >= 0) turn(p, model.get(m.seed % 2 == 0 ? "earR" : "earL").index, 0, 0, wave(flick) * 22);
        float free = idle(m, s), fly = Ease.sometimes(m.time, m.seed + 17, 5.5f, 1.4f);
        if (fly >= 0 && free > 0) turn(p, tail, -26 * swell(fly, 5) * free, wave(fly * 2) * 38 * swell(fly, 5) * free, 0);
        // She is always eating something.
        if (jaw >= 0) turn(p, jaw, -7 * Math.max(0, wave(m.time * 1.1f)) * free * (Ease.sometimes(m.time, m.seed + 29, 9, 5) >= 0 ? 1 : 0), 0, 0);
    }
}
