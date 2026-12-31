package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Stands at the edge of things. By the time you are sure it is there, it is not. */
public class Deer extends Beast {
    public Deer() {
        this("deer", false);
    }

    protected Deer(String name, boolean stag) {
        super(name);
        walkSpeed = 1.3f;
        runSpeed = 7;
        walkStride = 1.6f;
        runStride = 4.2f;
        walkLift = 3;
        runLift = 6;
        walkDown = .66f;
        runDown = .26f;
        bound = 6;
        stretch = 14;
        crouch = 0;
        stalk = -10;
        graze = 112;
        restless = 1.6f;
        int[] red = Coat.ramp(stag ? 0x8A5434 : 0xA06A42, .8), dark = Coat.ramp(0x5E3E2C, .8), cream = Coat.ramp(0xD8C6A0, .6);
        Coat fur = Coat.fur(red), back = fur.top(1, Coat.fur(dark)).bottom(2, Coat.fur(cream)), light = Coat.fur(cream), hoof = Coat.flat(Coat.ramp(0x33282A));
        // Fawn spots that never quite went.
        Coat side = stag ? back : back.ink("s", cream[4]).on(Paint.EAST, 1, 1, "s..s", "..s.", "s...").on(Paint.WEST, 1, 1, ".s..s", "s..s.", "...s.");
        Model.Bone hip = model.root("hip", 0, 15, 6);
        hip.box(-3, -3, -4, 6, 7, 7, side).box(-2.5, -2.6, -8, 5, 6, 5, side).box(-2, -2, 2.4, 4, 5, 1, light);
        Model.Bone chest = hip.bone("chest", 0, 0, -7);
        chest.box(-3, -3.5, -6, 6, 7, 7, side);
        Model.Bone neck = chest.bone("neck", 0, 2, -4.5).turned(52, 0, 0);
        neck.box(-1.5, -2, -7, 3, 4, 9, fur.top(1, Coat.fur(dark)).bottom(1, light));
        if (stag) neck.over(-2, -3, -6, 4, 5, 6, .3, Coat.fur(dark).torn(1));
        Model.Bone h = neck.bone("head", 0, .4, -6.5).turned(-56, 0, 0);
        h.box(-2, -2, -4, 4, 4, 5, fur.ink("ekw", 0x1A1416, 0x1A1416, cream[5]).on(Paint.EAST, 1, 0, "ww.", "ee.", "e..").on(Paint.WEST, 1, 0, ".ww", ".ee", "..e")).box(-1.5, -2, -7, 3, 3, 3, fur.bottom(1, light)).box(-1, -.4, -7.3, 2, 1, 1, Coat.flat(Coat.ramp(0x2A2226)));
        h.bone("jaw", 0, -1.4, -3).joined().box(-1, -1, -3.6, 2, 1, 4, light);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone ear = h.side(i, "ear", 1.8, 1.4, 0).joined().turned(0, 20, 18);
            ear.box(0, -1, -.5, 4, 2, 1, fur.ink("p", 0xC99A84).on(Paint.NORTH, 0, 0, "pp..", ".pp."));
            if (stag) {
                Model.Bone a = h.side(i, "antler", 1, 1.6, -1).joined().turned(-22, 0, 24);
                Coat horn = Coat.bone(Coat.ramp(0xB79A6A));
                a.box(-.5, 0, -.5, 1, 7, 1, horn).box(-.5, 1.6, -3.4, 1, 1, 3, 30, 0, 0, horn).box(-.5, 4, -3, 1, 1, 3, 36, 0, 0, horn);
                a.box(0, 6.4, -.5, 1, 6, 1, 0, 0, 34, horn).box(-1, 6.4, -.5, 1, 5, 1, 20, 0, -8, horn).box(1.6, 8.6, -.5, 1, 4, 1, 0, 0, -12, horn);
            }
            Model.Bone arm = chest.side(i, "arm", 1.8, -2, -4);
            arm.box(-1, -5.5, -1.5, 2, 7, 3, fur);
            Model.Bone fore = arm.bone("fore", 0, -5, .4);
            fore.box(-.5, -5.6, -.5, 1, 6, 1, fur.shade(-1)).box(-.5, -1, -1, 1, 2, 2, fur);
            fore.bone("paw", 0, -5.4, 0).box(-1, -1.5, -1.2, 2, 2, 2, hoof);
            Model.Bone leg = hip.side(i, "leg", 2.15, -1, 0);
            leg.box(-1, -5.5, -2, 2, 7, 4, fur);
            Model.Bone shin = leg.bone("shin", 0, -5.4, -1.4);
            shin.box(-.5, -7, -.5, 1, 7, 1, fur.shade(-1)).box(-.5, -2, 0, 1, 2, 1, fur);
            shin.bone("foot", 0, -7, 1.2).box(-1, -1.5, -1.2, 2, 2, 2, hoof);
        }
        hip.bone("tail", 0, 3, 3).turned(-50, 0, 0).box(-1, -.5, 0, 2, 1, 4, fur.side(Paint.DOWN, light));
        model.mark("eyes", h, 0, 0, -4).mark("mouth", h, 0, -1, -7);
        ready();
        legs(1.5, 1);
        dangle("earR", 4, 0, 0, 500, 16, 0, 40);
        dangle("earL", 4, 0, 0, 500, 16, 0, 40);
        size = new Size(.9, 1.7, 1.6);
        behind(.02, "head");
        // Head up. Ears. Everybody stops.
        act(new Act("start", 9, 9, 1.3, 0, 0)).holds(.06, .4).key(.1, 'o', "neck 16 0 0 | head -4 0 0 | hip+ 0 .6 1 | tail 90 0 0").key(.5, "neck 18 20 0 | head -6 24 0 | tail 90 0 0").key(.95, "neck 16 -16 0 | head -4 -22 0 | tail 80 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Tail up when it runs, so that the others can see which way.
        turn(p, model.get("tail").index, 100 * s.running, 0, 0);
        float flick = Ease.sometimes(m.time, m.seed + 3, 1.9f, .25f);
        if (flick >= 0) turn(p, model.get(m.seed % 2 == 0 ? "earR" : "earL").index, 0, 0, wave(flick) * 26);
    }
}
