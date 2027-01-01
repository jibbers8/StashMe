package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** High in the shoulder, thin in the flank, all ruff and jaw. It circles, and there is another one behind you. */
public class Wolf extends Beast {
    protected Model.Bone hipBone, chestBone, neckBone, headBone;

    public Wolf() {
        this("wolf", Coat.ramp(0x64504A, .8), Coat.ramp(0x3A3238, .8), Coat.ramp(0xA88C70, .8), 0xFFC23A);
        finish();
    }

    /** back: along the spine; fur: its sides; pale: belly, muzzle and legs. */
    protected Wolf(String name, int[] fur, int[] back, int[] pale, int eye) {
        super(name);
        walkSpeed = 1.6f;
        runSpeed = 6.5f;
        walkStride = 1.5f;
        runStride = 3.4f;
        walkDown = .64f;
        runDown = .3f;
        walkLift = 2.5f;
        runLift = 4;
        restless = 1.3f;
        Coat sides = Coat.fur(fur), dark = Coat.fur(back), light = Coat.fur(pale);
        Coat coat = sides.top(2, dark).bottom(1, light), limb = sides.bottom(3, light);
        Model.Bone hip = hipBone = model.root("hip", 0, 12.5, 6);
        hip.box(-3, -2, -3, 6, 6, 6, coat).box(-2.5, -.5, -9, 5, 5, 7, coat);
        Model.Bone chest = chestBone = hip.bone("chest", 0, .5, -6);
        chest.box(-4, -5, -7, 8, 9, 8, sides.top(3, dark).bottom(2, light)).box(-3, -6, -7, 6, 1, 6, light).box(-3, 4, -7, 6, 1, 7, dark);
        // Hackles.
        chest.cut(-.5, 4.6, -7, 1, dark, "   .  .", " . ... ", ".......");
        Model.Bone neck = neckBone = chest.bone("neck", 0, 1.5, -6).turned(28, 0, 0);
        neck.box(-3.5, -3.5, -5, 7, 7, 6, sides.top(2, dark).bottom(2, light)).over(-3.5, -4, -2, 7, 8, 3, .7, sides.top(2, dark).bottom(2, light).torn(1)).over(-3, -4.5, -5, 6, 2, 5, .3, light);
        Model.Bone h = headBone = neck.bone("head", 0, 1, -4.5).turned(-28, 0, 0);
        int glow = eye & 0xFFFFFF | 0xA0000000;
        Coat face = sides.top(1, dark).ink("ekw", glow, 0x15110F, pale[4]);
        h.box(-3.5, -2, -5, 7, 6, 5, face.on(Paint.NORTH, 0, 0, "0..0..0", "00...00", "eek.kee", ".kk.kk.", "ww...ww", ".ww.ww.").bottom(1, light));
        h.over(-4, -2.5, -3, 8, 5, 3, .2, light.top(2, sides));
        // Muzzle, nose, and the teeth along it.
        h.box(-2, -1, -10, 4, 3, 5, light.top(1, dark).band(1, 1, sides).ink("kt", 0x15110F, 0xF0E8D0).on(Paint.NORTH, 0, 0, "1kk1", ".kk.", "1..1"));
        h.box(-1, 1.4, -10.3, 2, 1, 1, Coat.flat(Coat.ramp(0x2A2426)));
        Coat tooth = Coat.flat(Coat.ramp(0xE8DFC4));
        h.box(-1.9, -2.4, -9.6, 1, 2, 1, tooth).box(.9, -2.4, -9.6, 1, 2, 1, tooth).box(-1.9, -1.7, -7.4, 1, 1, 2, tooth).box(.9, -1.7, -7.4, 1, 1, 2, tooth);
        Model.Bone jaw = h.bone("jaw", 0, -1, -4.5).joined();
        jaw.box(-1.5, -1.6, -4.8, 3, 1, 5, light.ink("m", 0x7A2E30).on(Paint.UP, 0, 0, "...", ".m.", ".m.", ".m.", ".m.")).box(-1.4, -.8, -4.6, 1, 1, 1, tooth).box(.4, -.8, -4.6, 1, 1, 1, tooth);
        Model.Bone lids = h.bone("lids", 0, 2, -5.1).joined();
        lids.over(-3.5, -1, 0, 3, 1, 1, .03, dark).over(.5, -1, 0, 3, 1, 1, .03, dark);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone ear = h.side(i, "ear", 2.2, 3.6, -1.6).joined().turned(-8, 0, -10);
            ear.front(-1.5, 0, -.5, 1, dark.ink("p", 0x8E5A48), " . ", " p.", ".p.", "...");
            Model.Bone arm = chest.side(i, "arm", 3, -1.5, -5);
            arm.box(-1.5, -5, -2, 3, 7, 4, sides);
            Model.Bone fore = arm.bone("fore", 0, -5, 1);
            fore.box(-1, -5, -1, 2, 6, 2, limb);
            Model.Bone paw = fore.bone("paw", 0, -5, 0);
            paw.box(-1.5, -1.5, -2.5, 3, 2, 4, light.ink("k", 0x2A2426).on(Paint.NORTH, 0, 1, "k.k"));
            Model.Bone leg = hip.side(i, "leg", 2.4, -.5, .5);
            leg.box(-1.5, -5, -2.5, 3, 7, 5, sides);
            Model.Bone shin = leg.bone("shin", 0, -5, -1.5);
            shin.box(-1, -5, -1, 2, 6, 2, limb).box(-1, -2.5, 0, 2, 2, 2, limb);
            Model.Bone foot = shin.bone("foot", 0, -5.5, 2);
            foot.box(-1.5, -1.5, -2.5, 3, 2, 4, light.ink("k", 0x2A2426).on(Paint.NORTH, 0, 1, "k.k"));
        }
        Model.Bone tail = hip.bone("tail", 0, 2.5, 2.5).turned(38, 0, 0);
        tail.box(-1, -1, 0, 2, 2, 5, sides);
        Model.Bone brush = tail.bone("tail2", 0, 0, 4.5);
        brush.box(-1.5, -1.5, 0, 3, 3, 5, sides.shade(-1)).box(-1, -1, 5, 2, 2, 2, dark);
        model.mark("tip", h, 0, -1, -10).mark("mouth", h, 0, -1, -9).mark("eyes", h, 0, 1.5, -5);
    }

    protected final void finish() {
        ready();
        legs(3, 1.5);
        // The first of its hocks is really its knee: it points forward, and the shin runs back.
        dangle("tail", 0, 0, 5, 120, 9, 60, 60);
        dangle("tail2", 0, 0, 6, 90, 7, 70, 50);
        dangle("earR", 0, 4, 0, 400, 12, 0, 30);
        dangle("earL", 0, 4, 0, 400, 12, 0, 30);
        behind(.03, "neck");
        behind(.045, "head");
        size = new Size(.9, 1.3, 1.1).part("head", -3.5, -3, -10, 7, 8, 11, 1.6).part("neck", -3.5, -4.5, -5, 7, 8, 6, 1.2).part("chest", -4, -5.5, -8, 8, 11, 9, 1).part("hip", -3, -3, -9, 6, 7, 12, 1);
        for (int i = 0; i < limbs.size(); i++) limbs.get(i).readyOut = .8f;

        // Weight back, lips up, then a short snap from the shoulder.
        act(new Act("bite", .48, .58, 1, 1.9, 60).going(.38, .54, .7))
                .key(.2, "hip+ 0 -2 2.5 | hip 3 0 0 | chest 2 0 0 | neck 16 0 0 | head -10 0 0 | jaw -14 0 0")
                .key(.36, "hip+ 0 -3.2 4 | hip 5 0 0 | chest 2 0 0 | neck 26 0 0 | head -16 0 0 | jaw -24 0 0")
                .key(.46, 'i', "hip+ 0 -.5 -3 | hip 0 0 0 | chest -4 0 0 | neck -10 0 0 | head 12 0 0 | jaw -46 0 0 | pawR@ 0 0 -12 | pawL@ 0 0 -9 | footR@ 0 0 0 | footL@ 0 0 0")
                .key(.51, 'l', "jaw 6 0 0 | neck -14 0 0 | head 8 0 0")
                .key(.62, 's', "hip+ 0 -.8 -2 | neck -16 14 0 | head 4 16 14 | jaw 6 0 0 | footR@ 0 0 -11.2 | footL@ 0 0 -3")
                .key(.74, 's', "hip+ 0 -.8 0 | neck -12 -12 0 | head 6 -14 -12 | jaw 4 0 0 | footL@ 0 0 -11.2 | pawL@ 0 0 -11.2");
        // Down flat, and then all of it at once.
        act(new Act("pounce", .85, 1, 1.55, 1.8, 70).leaping(.5, .88, 4.5, .9))
                .key(.25, "hip+ 0 -3.5 2 | hip -4 0 0 | chest 0 0 0 | neck 2 0 0 | head 4 0 0 | tail 20 0 0")
                .key(.48, "hip+ 0 -5.4 4 | hip -8 0 0 | chest 6 0 0 | neck 8 0 0 | head 2 0 0 | jaw -10 0 0 | tail 34 0 0")
                .key(.6, 'o', "hip+ 0 -1 0 | hip 24 0 0 | chest 10 0 0 | neck -8 0 0 | head -6 0 0 | jaw -36 0 0 | pawR@ 0 5 -4 0 30 | pawL@ 0 6 -5 0 30 | footR@ 0 0 6 0 -40 | footL@ 0 0 7 0 -40 | tail -20 0 0")
                .key(.76, "hip+ 0 0 0 | hip 4 0 0 | chest 6 0 0 | neck -14 0 0 | head 8 0 0 | jaw -48 0 0 | pawR@ 0 6 -8 0 40 | pawL@ 0 6 -9 0 40 | footR@ 0 3 7 0 -50 | footL@ 0 3 8 0 -50")
                .key(.88, 'i', "hip+ 0 -1 -1 | hip -20 0 0 | chest -6 0 0 | neck -8 0 0 | head 14 0 0 | jaw -10 0 0 | pawR@ 0 0 -3 0 0 | pawL@ 0 0 -4 0 0 | footR@ 0 5 2 0 -20 | footL@ 0 5 3 0 -20")
                .key(1.02, 'o', "hip+ 0 -4.4 -2 | hip -4 0 0 | chest -10 0 0 | neck 4 0 0 | head 8 0 0 | jaw 4 0 0 | footR@ 0 0 -2 0 0 | footL@ 0 0 -1 0 0")
                .key(1.2, 's', "hip+ 0 -3 -1 | hip 0 0 0 | chest -6 6 0 | neck 0 12 10 | head 6 10 10");
        // Calls the others.
        act(new Act("howl", 9, 9, 2.2, 0, 0)).holds(.2, .35)
                .key(.4, "hip+ 0 -2 1 | hip 8 0 0 | chest 6 0 0 | neck -10 0 0 | head -10 0 0")
                .key(.75, 'o', "hip+ 0 -3 1.5 | hip 14 0 0 | chest 10 0 0 | neck 34 0 0 | head 30 0 0 | jaw -26 0 0")
                .key(1.2, "hip+ 0 -3 1.5 | neck 38 0 4 | head 34 0 -4 | jaw -32 0 0")
                .key(1.7, "hip+ 0 -3 1.5 | hip 14 0 0 | neck 36 0 -4 | head 34 0 4 | jaw -24 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Ears back and lip up when it means it.
        float k = Math.max(m.alert, s.ready) * (1 - m.broken), hurt = Math.max(m.broken, m.struck * m.struck) * (1 - s.dead);
        turn(p, model.get("earR").index, 34 * k, 0, -10 * k);
        turn(p, model.get("earL").index, 34 * k, 0, 10 * k);
        turn(p, model.get("tail").index, wave(m.time * .7 + m.seed) * 4, wave(m.time * 1.1 + m.seed * .1) * 10 * (1 - k), 0);
        turn(p, jaw, -(6 + 3 * wave(m.time * 2.6)) * k, 0, 0);
        // Hurt, it is a dog after all: ears flat out, tail under it.
        turn(p, model.get("earR").index, 22 * hurt, 0, -44 * hurt);
        turn(p, model.get("earL").index, 22 * hurt, 0, 44 * hurt);
        turn(p, model.get("tail").index, -52 * hurt, 0, 0);
        turn(p, model.get("tail2").index, -40 * hurt, 0, 0);
        // It lands on its elbows and is up again at once; and it goes round nose first, like a fish.
        Ogre.Heft h = Ogre.Heft.of(m, s, 3.1f, .38f);
        float sink = h.sink * (1 - s.dead), to = h.swing * (1 - s.rooted) * (1 - s.dead);
        move(p, hip, 0, 4.4 * sink, 0);
        turn(p, chest, 10 * sink, 9 * to, 0);
        turn(p, neck, -12 * sink, 10 * to, 0);
        turn(p, hip, 0, -9 * to, 0);
    }
}
