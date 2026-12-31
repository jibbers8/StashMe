package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** The inn's, or else the inn is hers. */
public final class Cat extends Beast {
    public Cat() {
        super("cat");
        walkSpeed = 1.1f;
        runSpeed = 5.5f;
        walkStride = .75f;
        runStride = 2;
        walkLift = 1;
        runLift = 2;
        bob = .25f;
        bound = 2.5f;
        stretch = 18;
        crouch = 1.5f;
        graze = 84;
        restless = .8f;
        int[] ginger = Coat.ramp(0xC27A3E, .8), white = Coat.ramp(0xE6DAC4, .5);
        // Striped down from the back, and white wherever she has to wash.
        Coat stripes = Coat.fur(ginger).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> {
            boolean end = f == Paint.NORTH || f == Paint.SOUTH;
            int bar = Math.floorMod(end ? v : z, 3);
            if (f == Paint.DOWN) return white[3];
            return ginger[bar == 0 && (f == Paint.UP || v < h - 1) ? 1 : bar == 1 ? 4 : 3];
        }), pale = Coat.fur(white);
        Model.Bone hip = model.root("hip", 0, 6, 3);
        hip.box(-1.5, -1.5, -2, 3, 4, 4, stripes).box(-1.4, -1, -5, 3, 3, 3, stripes);
        Model.Bone chest = hip.bone("chest", 0, 0, -4.4);
        chest.box(-1.5, -1.5, -3, 3, 4, 4, stripes.bottom(1, pale)).box(-1, -1.6, -3.4, 2, 3, 1, pale);
        Model.Bone neck = chest.bone("neck", 0, 1.6, -2.6).turned(30, 0, 0);
        neck.box(-1, -1, -1.5, 2, 2, 3, stripes);
        Model.Bone h = neck.bone("head", 0, .4, -1.4).turned(-30, 0, 0);
        h.box(-2.5, -1.5, -3, 5, 4, 4, stripes.ink("ewpk", 0xA0C8E05A, white[4], 0xC87A72, 0x1C1612).on(Paint.NORTH, 0, 0, "1.1.1", "ek.ke", ".www.", "wwpww")).box(-1, -1.6, -3.7, 2, 1, 1, pale);
        h.bone("jaw", 0, -1.2, -2.4).joined().box(-1, -.8, -1, 2, 1, 2, pale);
        h.bone("lids", 0, 1.5, -3.1).joined().over(-2.5, -1, 0, 2, 1, 1, .03, stripes).over(.5, -1, 0, 2, 1, 1, .03, stripes);
        for (int i = -1; i <= 1; i += 2) {
            h.side(i, "ear", 1.7, 2.3, -1).joined().front(-1, 0, -.5, 1, Coat.fur(ginger).ink("p", 0xC98A78), " .", "p.");
            Model.Bone arm = chest.side(i, "arm", .9, -1, -1.6);
            arm.box(-.5, -2.4, -.5, 1, 3, 1, stripes);
            Model.Bone fore = arm.bone("fore", 0, -2.2, 0);
            fore.box(-.5, -2, -.5, 1, 2, 1, pale);
            fore.bone("paw", 0, -2, 0).box(-.5, -.8, -1.2, 1, 1, 2, pale);
            Model.Bone leg = hip.side(i, "leg", 1, -.6, .8);
            leg.box(-.5, -2.4, -1, 1, 3, 2, stripes);
            Model.Bone shin = leg.bone("shin", 0, -2.2, -.6);
            shin.box(-.5, -2.4, -.4, 1, 3, 1, stripes);
            shin.bone("foot", 0, -2.4, .6).box(-.5, -.8, -1.2, 1, 1, 2, pale);
        }
        Model.Bone t = hip.bone("tail", 0, 1.6, 1.8).turned(60, 0, 0);
        t.box(-.5, -.5, 0, 1, 1, 4, stripes);
        Model.Bone t2 = t.bone("tail2", 0, 0, 4).turned(-20, 0, 0);
        t2.box(-.5, -.5, 0, 1, 1, 3, stripes);
        t2.bone("tail3", 0, 0, 3).turned(-24, 0, 0).box(-.5, -.5, 0, 1, 1, 2, Coat.fur(ginger).shade(-1)).box(-.5, -.5, 2, 1, 1, 1, pale);
        model.mark("eyes", h, 0, .5, -3).mark("mouth", h, 0, -1, -3);
        ready();
        legs(1.2, .8);
        size = new Size(.5, .7, .6);
        // One paw, round behind the ear, several times.
        act(new Act("wash", 9, 9, 2.2, 0, 0)).holds(.3, .4).key(.4, "neck -16 0 0 | head -14 0 0 | pawR@ -1 4 -1.6 0 30").key(.7, "head -4 -16 16 | pawR@ -.6 6 -.6 0 60").key(1, "head -16 6 -6 | pawR@ -1 4 -1.8 0 30").key(1.3, "head -4 -16 16 | pawR@ -.6 6 -.6 0 60").key(1.65, "head -16 0 0 | pawR@ -1 4 -1.6 0 30");
        act(new Act("arch", 9, 9, 1.4, 0, 0)).holds(.12, .4).key(.25, 'o', "hip+ 0 1 0 | hip -22 0 0 | chest 44 0 0 | neck -10 0 0 | head -14 0 0 | tail 40 0 0 | jaw -30 0 0").key(1, "hip+ 0 1 0 | hip -24 0 0 | chest 46 0 0 | head -14 10 0 | tail 44 0 0 | jaw -24 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float k = 1 - s.dead, low = m.mood == Motion.SIT || m.mood == Motion.SLEEP ? m.moodIn : 0;
        // The tail has thoughts of its own.
        turn(p, model.get("tail").index, wave(m.time * .27) * 8 * k - 70 * low - 40 * s.running, wave(m.time * .33 + m.seed) * 16 * k + 50 * low, 0);
        turn(p, model.get("tail2").index, wave(m.time * .27 - .15) * 16 * k, wave(m.time * .33 + m.seed - .15) * 24 * k + 40 * low, 0);
        turn(p, model.get("tail3").index, wave(m.time * .27 - .3) * 22 * k, wave(m.time * .33 + m.seed - .3) * 30 * k + 40 * low, 0);
    }
}
