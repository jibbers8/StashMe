package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Insured. Has a blue mark on it to prove whose it is, and no opinion about dragons. */
public final class Sheep extends Beast {
    public Sheep() {
        super("sheep");
        walkSpeed = 1;
        runSpeed = 3.8f;
        walkStride = .9f;
        runStride = 1.9f;
        crouch = .5f;
        stalk = 0;
        bound = 4;
        graze = 66;
        restless = .5f;
        int[] wool = Coat.ramp(0xD9CFB8, .6), black = Coat.ramp(0x463C40, .9);
        // Curls: each a light pixel with a dark one under it, in rows that do not line up.
        Coat fleece = Coat.flat(wool).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> {
            int a = f == Paint.NORTH || f == Paint.SOUTH || f == Paint.UP || f == Paint.DOWN ? x : z, b = f == Paint.UP || f == Paint.DOWN ? z : y;
            int row = Math.floorDiv(b, 2), k = Math.floorMod(a + (Math.floorMod(row, 2) == 0 ? 0 : 1) + Coat.pick(row, f, 3, 2), 3);
            boolean top = Math.floorMod(b, 2) == 1;
            int t = k == 0 ? top ? 5 : 3 : k == 1 ? top ? 4 : 2 : 3;
            return wool[Math.max(1, t - (f != Paint.UP && v > h - 3 ? 1 : 0))];
        });
        Coat face = Coat.fur(black), leg = Coat.fur(black);
        Model.Bone hip = model.root("hip", 0, 9, 5);
        hip.box(-4, -3, -6, 8, 8, 9, fleece).box(-3, 4.6, -5, 6, 1, 7, fleece).box(-3, -2, 3, 6, 6, 1, fleece);
        // The mark.
        Paint blue = Coat.flat(Coat.ramp(0x4A78A8));
        hip.over(3, 0, -3, 1, 3, 3, .15, Coat.flat(Coat.ramp(0x4A78A8)).ink("b", 0x6A98C4).on(Paint.EAST, 0, 0, ".b.", "b..", "_.b").side(Paint.UP, blue));
        Model.Bone chest = hip.bone("chest", 0, 0, -6);
        chest.box(-4.5, -3, -5, 9, 8, 6, fleece).box(-3, 4.6, -4, 6, 1, 5, fleece);
        Model.Bone neck = chest.bone("neck", 0, 2, -4).turned(30, 0, 0);
        neck.box(-2.5, -2.5, -3, 5, 5, 4, fleece);
        Model.Bone h = neck.bone("head", 0, 0, -2.5).turned(-40, 0, 0);
        h.box(-2, -2.4, -6, 4, 4, 6, face.ink("ek", 0xE8C860, 0x15110F).on(Paint.NORTH, 0, 1, "....", "....", "1..1").on(Paint.EAST, 2, 1, "ek").on(Paint.WEST, 2, 1, "ke")).over(-2.5, .6, -2.6, 5, 2, 4, .3, fleece);
        h.bone("jaw", 0, -2, -3).joined().box(-1.5, -.8, -2.8, 3, 1, 3, face.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            h.side(i, "ear", 2, .4, -1.6).joined().turned(0, 0, -16).box(0, -.6, -.5, 3, 1, 2, face.shade(1));
            Model.Bone arm = chest.side(i, "arm", 2.4, -2.4, -2.4);
            arm.box(-1, -3, -1, 2, 4, 2, leg).box(-1.5, -1, -1.5, 3, 2, 3, fleece);
            Model.Bone fore = arm.bone("fore", 0, -2.8, 0);
            fore.box(-1, -2.4, -1, 2, 3, 2, leg);
            fore.bone("paw", 0, -2.4, 0).box(-1, -1.4, -1.4, 2, 2, 2, leg.shade(-1));
            Model.Bone l = hip.side(i, "leg", 2.4, -2.4, .6);
            l.box(-1, -3, -1, 2, 4, 2, leg).box(-1.5, -1, -1.5, 3, 2, 3, fleece);
            Model.Bone shin = l.bone("shin", 0, -2.8, 0);
            shin.box(-1, -2.4, -1, 2, 3, 2, leg);
            shin.bone("foot", 0, -2.4, 0).box(-1, -1.4, -1.4, 2, 2, 2, leg.shade(-1));
        }
        hip.bone("tail", 0, 2.6, 3.4).box(-1, -3, 0, 2, 3, 2, fleece);
        model.mark("eyes", h, 0, 0, -5).mark("mouth", h, 0, -2, -6);
        ready();
        legs(1.4, .8);
        dangle("tail", 0, -3, 0, 160, 8, 160, 50);
        dangle("earR", 3, 0, 0, 260, 10, 120, 40);
        dangle("earL", 3, 0, 0, 260, 10, 120, 40);
        size = new Size(.9, 1.1, .95);
        act(new Act("bleat", 9, 9, 1, 0, 0)).holds(.12, .3).key(.2, 'o', "neck 10 0 0 | head 10 0 0 | jaw -26 0 0").key(.4, "neck 12 0 4 | jaw -14 0 0").key(.55, "neck 12 0 -4 | jaw -28 0 0").key(.7, "jaw -16 0 0 | neck 10 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Always chewing something.
        if (m.mood != Motion.SLEEP && s.dead == 0) turn(p, jaw, -3 - 3 * wave(m.time * 1.3 + m.seed), wave(m.time * 1.3 + m.seed + .25) * 5, 0);
    }
}
