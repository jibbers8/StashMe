package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Mostly shoulder. Somebody has already tried a spear, and it is still there. */
public final class Boar extends Beast {
    public Boar() {
        super("boar");
        walkSpeed = 1.2f;
        runSpeed = 7;
        walkStride = 1.05f;
        runStride = 2.6f;
        walkDown = .66f;
        runDown = .34f;
        walkLift = 2;
        runLift = 3;
        bound = 2.2f;
        stretch = 9;
        crouch = 1;
        stalk = 10;
        int[] brown = Coat.ramp(0x7E5640, .85), black = Coat.ramp(0x4C3C42, .8), snout = Coat.ramp(0x9A6A58, .8);
        Coat hide = Coat.fur(brown), dark = Coat.fur(black), leg = hide.bottom(3, dark);
        Model.Bone hip = model.root("hip", 0, 9.5, 5);
        hip.box(-4, -3, -4, 8, 8, 8, hide.top(2, dark)).box(-4.5, -3.5, -9, 9, 9, 6, hide.top(2, dark).bottom(2, Coat.fur(Coat.ramp(0x967056, .8))));
        // Its back half comes out of its front half by degrees.
        hip.box(-5, -3.8, -5.5, 10, 10, 4, hide.top(3, dark));
        Model.Bone chest = hip.bone("chest", 0, 1.5, -5.5);
        chest.box(-5.5, -5.5, -9, 11, 11, 10, hide.top(4, dark)).box(-4.5, 5.5, -8, 9, 2, 8, dark);
        chest.cut(-1, 6.5, -9, 2, dark.shade(1), "    . .     ", "  . .... .  ", " .......... ", "............");
        hip.cut(-.5, 4.5, -7, 1, dark.shade(1), " . .  .   ", ".........  ");
        // The end of the spear, and a rag on it.
        chest.box(2.2, 4, -4.5, 1, 9, 1, -28, 0, -20, Coat.wood(Coat.ramp(0x8A6A44)));
        Model.Bone rag = chest.bone("rag", 4.6, 11.2, -.6).joined();
        rag.over(-.5, -5, -1, 1, 5, 2, .1, Coat.cloth(Goblin.RUST).torn(2));
        Model.Bone neck = chest.bone("neck", 0, 0, -7);
        neck.box(-4.5, -4.5, -3, 9, 9, 5, hide.top(3, dark));
        Model.Bone h = neck.bone("head", 0, 0, -1.5);
        Coat face = hide.ink("ekt", 0xFF6A2A & 0xFFFFFF | 0xB0000000, 0x181210, 0xE8DCB8);
        h.box(-4, -3.5, -5, 8, 7, 5, face.top(2, dark).on(Paint.NORTH, 0, 0, "00....00", "00....00", "ek1..1ke", "k1....1k"));
        h.box(-3, -3.5, -9, 6, 5, 4, hide.shade(-1).top(1, dark)).box(-2.5, -3.5, -12, 5, 4, 3, Coat.skin(snout).top(1, hide));
        h.box(-2.5, -3, -12.6, 5, 4, 1, Coat.skin(snout).shade(1).ink("k", 0x2A1614).on(Paint.NORTH, 0, 1, ".k.k.", ".k.k."));
        Coat ivory = Coat.bone(Coat.ramp(0xDCCB9A));
        Model.Bone jaw = h.bone("jaw", 0, -3, -4).joined();
        jaw.box(-2.5, -1.6, -7, 5, 2, 7, hide.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone tusk = jaw.side(i, "tusk", 2.6, -1, -5).joined();
            tusk.box(-.5, -.5, -2.5, 2, 2, 2, ivory).box(.3, .8, -3.4, 1, 3, 2, -14, 0, 0, ivory).box(.3, 3.4, -3, 1, 2, 1, 14, 0, 0, ivory.shade(1));
            Model.Bone ear = h.side(i, "ear", 3, 3, -1.5).joined().turned(20, 0, -34);
            ear.front(-1.5, 0, -.5, 1, dark.ink("p", 0x7A4A40), " .", ".p.", "...");
            Model.Bone arm = chest.side(i, "arm", 4, -3, -3.5);
            arm.box(-2, -3.5, -2.5, 4, 6, 5, hide);
            Model.Bone fore = arm.bone("fore", 0, -3.5, .8);
            fore.box(-1, -2.5, -1, 2, 4, 2, dark);
            Model.Bone paw = fore.bone("paw", 0, -2.7, 0);
            paw.box(-1.5, -1.8, -1.8, 3, 2, 3, Coat.flat(Coat.ramp(0x2E2624)).ink("k", 0x120D0C).on(Paint.NORTH, 1, 0, "k", "k"));
            Model.Bone back = hip.side(i, "leg", 3, -1, 1);
            back.box(-2, -3, -2.5, 3, 5, 5, hide);
            Model.Bone shin = back.bone("shin", 0, -3.2, -1);
            shin.box(-1, -3.5, -1, 2, 4, 2, leg);
            Model.Bone foot = shin.bone("foot", 0, -3.5, 1);
            foot.box(-1.5, -1.8, -1.8, 3, 2, 3, Coat.flat(Coat.ramp(0x2E2624)).ink("k", 0x120D0C).on(Paint.NORTH, 1, 0, "k", "k"));
        }
        Model.Bone tail = hip.bone("tail", 0, 3, 3.6).turned(-50, 0, 0);
        tail.box(-.5, -.5, 0, 1, 1, 4, hide).box(-1, -1, 4, 2, 2, 2, dark);
        model.mark("tip", h, 0, 0, -13).mark("mouth", h, 0, -2, -12).mark("eyes", h, 0, 1, -5);
        ready();
        legs(1.8, 1.2);
        dangle("tail", 0, 0, 5, 60, 4, 120, 60);
        dangle("earR", 0, 3, 0, 260, 9, 60, 40);
        dangle("earL", 0, 3, 0, 260, 9, 60, 40);
        dangle("rag", 0, -5, 0, 20, 3, 260, 100);
        behind(.03, "neck");
        behind(.05, "head");
        size = new Size(1.05, 1.15, .8).part("head", -4, -5, -13, 8, 9, 13, 1.1).part("chest", -5.5, -5.5, -11, 11, 13, 12, 1).part("hip", -4.5, -3.5, -9, 9, 9, 13, 1.3);
        // Paws, drops its head, and throws it up and to the side.
        act(new Act("gore", .55, .7, 1.15, 1.8, 50).going(.44, .62, .9))
                .key(.12, "hip+ 0 -.4 1 | neck -14 0 0 | head -8 0 0 | pawR@ 0 3 -2 0 20")
                .key(.24, "pawR@ 0 0 3 0 -10 | hip+ 0 -.4 1.6 | neck -18 -8 0")
                .key(.42, "hip+ 0 -1.6 3 | hip -4 0 0 | chest -8 8 0 | neck -26 12 0 | head -14 8 -14 | jaw -10 0 0 | pawR@ 0 0 0 0 0")
                .key(.58, 'i', "hip+ 0 0 -2.6 | hip 3 0 0 | chest 5 -8 0 | neck 6 -14 0 | head 20 -16 24 | jaw -20 0 0 | pawR@ 0 0 -15 | pawL@ 0 0 -12 | footR@ 0 0 0 | footL@ 0 0 0")
                .key(.7, 'o', "hip+ 0 .4 -3 | hip 4 0 0 | chest 8 -12 0 | neck 12 -20 0 | head 24 -20 30 | jaw -16 0 0 | footR@ 0 0 -10 0 0 | footL@ 0 0 -6")
                .key(.88, 's', "hip+ 0 -.4 -1 | hip 0 0 0 | chest 2 -6 0 | neck 6 -10 0 | head 12 -10 10 | jaw -8 0 0 | footL@ 0 0 -14.4 | pawL@ 0 0 -14.4");
        // Tells the ground about it first.
        act(new Act("paw", 9, 9, 1.3, 0, 0)).holds(.12, .3)
                .key(.2, "neck -20 0 0 | head -10 0 0 | hip+ 0 0 1.5 | pawR@ 0 4 -4 0 30")
                .key(.36, 'i', "pawR@ 0 0 4 0 -20 | hip+ 0 -.6 2 | head -4 0 10")
                .key(.56, 'o', "pawR@ 0 4 -4 0 30 | head -12 0 -6")
                .key(.72, 'i', "pawR@ 0 0 4 0 -20 | head -4 0 10")
                .key(1, "pawR@ 0 0 0 0 0 | neck -26 0 0 | head -18 0 0 | hip+ 0 -1.4 2.6 | jaw -14 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Head down when it charges.
        turn(p, neck, -16 * s.running * (1 - s.rooted), 0, 0);
        turn(p, head, 4 * s.running, 0, wave(s.cycle) * 4 * s.running);
        // All of it is in front: when it lands, or has to go round, the shoulders go down first and the rump comes after.
        Ogre.Heft h = Ogre.Heft.of(m, s, 2, .4f);
        float sink = h.sink * (1 - s.dead), k = h.swing * (1 - s.rooted) * (1 - s.dead);
        move(p, hip, 0, 3 * sink, 0);
        turn(p, chest, 9 * sink, 7 * k, 3 * k);
        turn(p, neck, -8 * sink, 12 * k, 0);
        turn(p, hip, 0, -6 * k, 0);
    }

    /** It does not go anywhere with a blow. It sets its feet, shuts its neck up into its shoulders, and throws its tusks at where that came from. */
    @Override
    protected void react(Pose p, Motion m, State s) {
        float k = m.struck;
        m.struck = 0;
        super.react(p, m, s);
        m.struck = k;
        if (k <= 0 || s.dead > 0) return;
        float hit = k * k * (3 - 2 * k), toss = (float) Math.sin((1 - k) * Math.PI) * k * 1.6f * (1 - s.rooted), a = (float) Math.toRadians(m.struckYaw), right = (float) Math.sin(a), on = (float) Math.cos(a);
        move(p, hip, right * 1.2 * hit, -1.8 * hit, -on * 1.4 * hit);
        turn(p, hip, 0, right * -3 * hit, -right * 4 * hit);
        turn(p, chest, -3 * hit, right * 5 * hit, -right * 5 * hit);
        // A blow that goes to its right has come from its left, and that is where the tusks go.
        turn(p, neck, -16 * hit + 20 * toss, right * 24 * toss, 0);
        turn(p, head, 8 * hit + 16 * toss, right * 16 * toss, right * 20 * toss);
        turn(p, jaw, -18 * hit, 0, 0);
        for (int f : FEET) s.aim[f * 8] += (limbs.get(f).rest[0] > 0 ? 1.1f : -1.1f) * hit;
    }

    private static final int[] FEET = {0, 1, 2, 3};
}
