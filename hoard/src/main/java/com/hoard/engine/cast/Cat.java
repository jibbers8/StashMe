package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** The inn's, or else the inn is hers. Comes along with her tail straight up; sits down to wash; shuts both eyes at you, slowly, which is as much as anybody gets. */
public final class Cat extends Beast {
    private final int tail, tail2, tail3, earR, earL;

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
        tail = model.get("tail").index;
        tail2 = model.get("tail2").index;
        tail3 = model.get("tail3").index;
        earR = model.get("earR").index;
        earL = model.get("earL").index;
        size = new Size(.5, .7, .6);
        // One paw, round behind the ear, several times. She is sitting: see {@link #mood}.
        act(new Act("wash", 9, 9, 2.2, 0, 0)).holds(.3, .4).key(.4, "neck -16 0 0 | head -4 0 0 | pawR@ -.8 6 -1.4 0 30").key(.7, "head -4 -16 16 | pawR@ -.2 8 -.6 0 60").key(1, "head -14 6 -6 | pawR@ -.8 5.8 -1.6 0 30").key(1.3, "head -4 -16 16 | pawR@ -.2 8 -.6 0 60").key(1.65, "head -14 0 0 | pawR@ -.8 6 -1.4 0 30");
        act(new Act("arch", 9, 9, 1.4, 0, 0)).holds(.12, .4).key(.25, 'o', "hip+ 0 1 0 | hip -22 0 0 | chest 44 0 0 | neck -10 0 0 | head -14 0 0 | tail -128 0 0 | jaw -30 0 0").key(1, "hip+ 0 1 0 | hip -24 0 0 | chest 46 0 0 | head -14 10 0 | tail -134 0 0 | jaw -24 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        float k = 1 - s.dead, low = m.mood == Motion.SIT ? seat(m) : m.mood == Motion.SLEEP ? m.moodIn : 0, up = s.going * (1 - s.running) * (1 - s.rooted) * (1 - low) * k;
        // The tail has thoughts of its own. Going somewhere, it is a flag with a hook at the top.
        turn(p, tail, wave(m.time * .27) * 8 * k - 70 * low - 40 * s.running - 118 * up, wave(m.time * .33 + m.seed) * 16 * k + 50 * low, 0);
        turn(p, tail2, wave(m.time * .27 - .15) * 16 * k * (1 - .7f * up) - 2 * up, wave(m.time * .33 + m.seed - .15) * 24 * k + 40 * low, 0);
        turn(p, tail3, wave(m.time * .27 - .3) * 22 * k * (1 - .7f * up) - 34 * up, wave(m.time * .33 + m.seed - .3) * 30 * k + 40 * low, 0);
        // One ear is always somewhere else. Asleep it is the only thing awake.
        float r = Ease.glance(m.time, m.seed + 9, 2.6f), l = Ease.glance(m.time, m.seed + 31, 3.3f);
        turn(p, earR, 40 * s.running * k, r * 30 * (1 - s.running) * k, 0);
        turn(p, earL, 40 * s.running * k, l * 30 * (1 - s.running) * k, 0);
        if (m.mood == Motion.SIT) closed = swell(Ease.sometimes(m.time, m.seed + 5, 7, 1.7f), 3) * low * (1 - s.rooted);
    }

    /** What she remembers: how far she has sat down, and when that was. To wash she sits, and she does not get up in between. */
    private static float seat(Motion m) {
        float[] a = (float[]) m.kept;
        return a == null ? m.moodIn : a[0];
    }

    @Override
    protected void mood(Pose p, Motion m, State s) {
        float[] a = m.kept instanceof float[] ? (float[]) m.kept : null;
        boolean washes = m.act != null && m.act.name.equals("wash"), sits = washes || m.mood == Motion.SIT && m.act == null;
        if (a == null) m.kept = a = new float[]{m.mood == Motion.SIT ? m.moodIn : 0, m.time};
        float dt = Math.max(0, Math.min(.1f, m.time - a[1]));
        a[1] = m.time;
        a[0] = sits && s.going < .1f && s.dead == 0 && m.broken == 0 ? Math.min(1, a[0] + dt * 3) : Math.max(0, a[0] - dt * 4);
        if (m.mood != Motion.SIT) super.mood(p, m, s);
        // Out of her sleep into that, and not both at once.
        float k = Ease.soft(a[0]) * (1 - s.dead) * (m.mood == Motion.SIT || m.mood == Motion.STAND ? 1 : 1 - Ease.soft(m.moodIn));
        if (k > 0) sit(p, s, k);
    }
}
