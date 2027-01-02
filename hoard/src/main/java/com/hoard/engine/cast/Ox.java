package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Goes in front of a wain. It has been on this road more often than whoever walks beside it, and would know the way alone. */
public final class Ox extends Beast {
    public Ox() {
        super("ox");
        walkSpeed = 1.3f;
        runSpeed = 4;
        walkStride = 1.5f;
        runStride = 2.6f;
        walkLift = 2;
        crouch = .5f;
        stalk = 0;
        bound = 2;
        graze = 84;
        restless = .4f;
        int[] brown = Coat.ramp(0x8A5A3A, .8), dark = Coat.ramp(0x4E3428, .8), pale = Coat.ramp(0xD8C4A0, .6);
        Coat hide = Coat.flat(brown), back = hide.top(2, Coat.flat(dark)).bottom(1, Coat.flat(Coat.ramp(0xB08A62, .7))), sock = Coat.flat(pale), hoof = Coat.flat(Coat.ramp(0x2A2024)), yoke = Coat.wood(Coat.ramp(0x7A5634)), iron = Coat.plate(Coat.ramp(0x5A5C68));
        Model.Bone hip = model.root("hip", 0, 16, 9);
        // All shoulder and belly, and the bones of its hips stand out behind.
        hip.box(-5, -5, -5, 10, 10, 10, back).box(-5.5, -4.6, -13, 11, 9, 8, back.patches(3, true, Coat.flat(pale))).box(-5.4, 3, -3, 2, 2, 4, hide).box(3.4, 3, -3, 2, 2, 4, hide);
        Model.Bone chest = hip.bone("chest", 0, 0, -13);
        chest.box(-5.5, -5, -7, 11, 11, 8, back).box(-3.5, 5.6, -5, 7, 2, 6, Coat.flat(dark)).box(-2, -7, -6, 4, 3, 5, hide);
        // What it pulls with.
        chest.box(-8, 7.2, -5, 16, 2, 2, yoke).box(-5, 1, -5.4, 1, 7, 1, iron).box(4, 1, -5.4, 1, 7, 1, iron);
        Model.Bone neck = chest.bone("neck", 0, 1, -6).turned(18, 0, 0);
        neck.box(-3.5, -4, -6, 7, 8, 7, back).box(-1, -6, -5, 2, 3, 6, hide);
        Model.Bone h = neck.bone("head", 0, 1, -5).turned(-34, 0, 0);
        h.box(-3, -3, -5, 6, 6, 6, hide.ink("kw", 0x140E12, 0xF0E8DC).flank(0, 2, "kw....").on(Paint.NORTH, 0, 0, "4....4", ".4444.", ".4444.")).box(-2.5, -3, -9, 5, 5, 4, hide.on(Paint.UP, 1, 0, "...", "...")).box(-3, -3.4, -10.4, 6, 4, 2, Coat.flat(pale).ink("n", 0x3A2A2E).on(Paint.NORTH, 0, 0, "......", ".n..n."));
        h.box(-2, 2.6, -4, 4, 1, 4, Coat.fur(dark).torn(1));
        h.bone("jaw", 0, -3, -4).joined().box(-2, -1, -5, 4, 1, 5, sock);
        Coat horn = Coat.bone(Coat.ramp(0xE0D4B8)).ink("t", 0x4A3E3A);
        for (int i = -1; i <= 1; i += 2) {
            // Out, and then up: as wide as the yoke.
            Model.Bone c = h.side(i, "horn", 2.6, 2, -.6).joined();
            c.box(0, -1, -1, 4, 2, 2, horn).box(3.4, -.6, -1, 2, 4, 2, 0, 0, -14, horn).box(4.3, 2.8, -.6, 1, 3, 1, 0, 0, -6, Coat.bone(Coat.ramp(0x5A4C46)));
            h.side(i, "ear", 3, .6, 0).joined().turned(0, 14, -24).box(0, -1, -.5, 4, 2, 1, hide.ink("p", 0xC89A86).on(Paint.NORTH, 0, 0, ".ppp", ".ppp"));
            Model.Bone arm = chest.side(i, "arm", 3.4, -3, -3);
            arm.box(-1.6, -6, -2, 3, 8, 4, hide);
            Model.Bone fore = arm.bone("fore", 0, -6, 0);
            fore.box(-1, -5.6, -1, 2, 6, 2, sock);
            fore.bone("paw", 0, -5.6, 0).box(-1.5, -1.4, -2, 3, 2, 3, hoof);
            Model.Bone leg = hip.side(i, "leg", 3.4, -2, 1);
            leg.box(-1.6, -7, -2.6, 3, 9, 5, hide);
            Model.Bone shin = leg.bone("shin", 0, -7, .4);
            shin.box(-1, -5.6, -1, 2, 6, 2, sock);
            shin.bone("foot", 0, -5.6, 0).box(-1.5, -1.4, -2, 3, 2, 3, hoof);
        }
        Model.Bone tail = hip.bone("tail", 0, 3, 5);
        tail.box(-.5, -9, 0, 1, 9, 1, hide).box(-1, -12, -.5, 2, 4, 2, Coat.fur(dark).torn(1));
        model.mark("eyes", h, 0, 1, -6).mark("mouth", h, 0, -2, -10);
        ready();
        legs(1.5, 1.5);
        dangle("tail", 0, -10, 0, 120, 6, 200, 60);
        dangle("earR", 4, 0, 0, 260, 10, 120, 40);
        dangle("earL", 4, 0, 0, 260, 10, 120, 40);
        size = new Size(1.1, 1.6, 1.5);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        // Round and round, the same mouthful since this morning.
        if (s.dead == 0) turn(p, jaw, -4 - 3 * wave(m.time * 1.1 + m.seed), wave(m.time * 1.1 + m.seed + .25) * 7, 0);
        // Its head goes with every step, down on the one and up on the other.
        turn(p, neck, wave(s.cycle * 2 + .1) * 4 * s.going, 0, 0);
    }
}
