package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Somebody's hunting dog, a long time ago, before the marsh had an idea about it. It has no eyes, and its face opens. */
public final class LeechHound extends Beast {
    private final int up, right, left;

    public LeechHound() {
        super("leech hound");
        walkSpeed = 1.5f;
        runSpeed = 6.2f;
        walkStride = 1.3f;
        runStride = 3;
        walkDown = .66f;
        runDown = .34f;
        walkLift = 2;
        runLift = 3;
        crouch = 2;
        stalk = 8;
        restless = 1.6f;
        int[] wet = Coat.ramp(0x5B7064, .95), pale = Coat.ramp(0xB07C6C, .8), gum = Coat.ramp(0xA8424A, .9);
        // Wet: a hard light along the back, and spots down the side like a leech's.
        // Ringed like one too, all the way along.
        Coat skin = Coat.skin(wet).ink("sSo", pale[4], wet[6], wet[1]), belly = Coat.skin(pale);
        Coat back = skin.side(Coat.ALL, (f, x, y, z, u, v, w, d) -> {
            int c = f == Paint.NORTH || f == Paint.SOUTH ? 1 : Math.floorMod(z, 3), low = f == Paint.UP ? 0 : f == Paint.DOWN ? d : v;
            boolean spot = Coat.pick(Math.floorDiv(z, 3), v / 2, 11, 4) == 0;
            if (f == Paint.DOWN || low >= d - 1 && f != Paint.UP) return pale[c == 0 ? 2 : 3];
            if (c == 0) return wet[low == 0 ? 2 : 1];
            if (low <= 1 && c == 1) return wet[Coat.pick(z, x, 5, 3) == 0 ? 6 : 5];
            return low == 0 ? wet[4] : low >= d - 2 ? wet[2] : spot && low > 1 ? pale[3] : wet[c == 1 ? 4 : 3];
        });
        Model.Bone hipB = model.root("hip", 0, 9.5, 6);
        hipB.box(-2.5, -2, -3, 5, 4, 5, back).box(-1.5, -1, -7, 3, 3, 5, back);
        Model.Bone chestB = hipB.bone("chest", 0, 0, -6);
        chestB.box(-3, -4, -6, 6, 7, 7, back).box(-3.5, -2, -5, 7, 4, 5, back);
        // A fin of spines from the neck to the tail, joined with skin.
        chestB.cut(-.5, 2.6, -6, 1, Coat.skin(gum).ink("b", pale[5]), " b  b  b", "bb.bb.bb", "b..b..b.");
        hipB.cut(-.5, 1.7, -6, 1, Coat.skin(gum).ink("b", pale[5]), "b  b  ", "bb.bb.");
        Model.Bone neckB = chestB.bone("neck", 0, .5, -5).turned(30, 0, 0);
        neckB.box(-2, -2, -4, 4, 4, 5, back).over(-2, -2, -1.6, 4, 4, 1, .5, skin.bottom(1, belly)).over(-2, -2, -3.8, 4, 4, 1, .5, skin.bottom(1, belly));
        Model.Bone h = neckB.bone("head", 0, 0, -3.5).turned(-34, 0, 0);
        h.box(-2.5, -2.5, -4, 5, 5, 5, back);
        // What there is instead of a face: a gullet with teeth all round it, and four flaps that shut over it.
        Coat throat = Coat.flat(gum).ink("kt", 0x1A0C10, 0xF0E4C4);
        h.box(-2.5, -2.5, -4.3, 5, 5, 1, throat.on(Paint.NORTH, 0, 0, "t.t.t", ".kkk.", "tkkkt", ".kkk.", "t.t.t"));
        Coat tooth = Coat.flat(Coat.ramp(0xEBDDB8)), out = skin.edge(Coat.flat(wet[4])).shade(1), in = Coat.skin(gum).ink("t", 0xF0E4C4);
        Model.Bone t = h.bone("mawT", 0, 2, -4), b = h.bone("jaw", 0, -2, -4), r = h.bone("mawR", 2, 0, -4), l = h.bone("mawL", -2, 0, -4);
        Coat lid = out.side(Paint.DOWN, in.on(Paint.DOWN, 0, 0, "t.t.t", ".....", ".t.t."));
        t.box(-2.5, 0, -4, 5, 1, 4, lid.on(Paint.UP, 1, 1, "s.s")).box(-1.5, -.6, -5, 3, 2, 1, lid).box(-1.6, -1.4, -4.9, 1, 1, 1, tooth).box(.6, -1.4, -4.9, 1, 1, 1, tooth);
        Coat floor = belly.side(Paint.UP, in.on(Paint.UP, 0, 0, "t.t.t", ".....", ".t.t."));
        b.box(-2.5, -1, -4, 5, 1, 4, floor).box(-1.5, -1.4, -5, 3, 2, 1, floor).box(-1.6, .4, -4.9, 1, 1, 1, tooth).box(.6, .4, -4.9, 1, 1, 1, tooth);
        r.box(0, -2, -4, 1, 4, 4, out.side(Paint.WEST, in)).box(-.6, -1, -5, 2, 2, 1, out.side(Paint.WEST, in)).box(-1, -.5, -4.4, 1, 1, 1, tooth);
        l.box(-1, -2, -4, 1, 4, 4, out.side(Paint.EAST, in)).box(-1.4, -1, -5, 2, 2, 1, out.side(Paint.EAST, in)).box(0, -.5, -4.4, 1, 1, 1, tooth);
        for (int i = -1; i <= 1; i += 2) {
            // Rags of what were ears.
            h.side(i, "ear", 2, 2, -.5).joined().turned(20, 0, -20).box(0, -.5, -.5, 3, 1, 1, skin.shade(-1));
            Model.Bone arm = chestB.side(i, "arm", 3, -2, -4);
            arm.box(-1, -4.5, -1.5, 2, 6, 3, skin);
            Model.Bone fore = arm.bone("fore", 0, -4, .6);
            fore.box(-.5, -4, -.5, 1, 5, 1, skin.shade(-1)).box(-1, -1, -1, 2, 2, 2, skin);
            foot(fore.bone("paw", 0, -4, 0), skin, belly);
            Model.Bone leg = hipB.side(i, "leg", 2.2, -.5, 0);
            leg.box(-1, -4, -2, 2, 6, 4, skin);
            Model.Bone shin = leg.bone("shin", 0, -4, -1.2);
            shin.box(-.5, -4.5, -.5, 1, 5, 1, skin.shade(-1)).box(-.5, -2, 0, 1, 2, 2, skin);
            foot(shin.bone("foot", 0, -4, 1.6), skin, belly);
        }
        Model.Bone tail = hipB.bone("tail", 0, 1, 2).turned(10, 0, 0);
        tail.box(-1.5, -1.5, 0, 3, 3, 5, back);
        Model.Bone tail2 = tail.bone("tail2", 0, 0, 5);
        tail2.box(-1, -1, 0, 2, 2, 6, skin);
        tail2.bone("tail3", 0, 0, 6).box(-.5, -.5, 0, 1, 1, 5, belly).box(-1, -1, 4, 2, 2, 2, skin.shade(1));
        model.mark("tip", h, 0, 0, -9).mark("mouth", h, 0, 0, -6).mark("eyes", h, 0, 1, -5);
        ready();
        up = t.index;
        right = model.get("mawR").index;
        left = model.get("mawL").index;
        legs(3, 1.5);
        dangle("tail", 0, 0, 5, 90, 7, 90, 60);
        dangle("tail2", 0, 0, 6, 60, 5, 90, 60);
        dangle("tail3", 0, 0, 6, 45, 4, 80, 70);
        dangle("earR", 4, 0, 0, 120, 7, 200, 60);
        dangle("earL", 4, 0, 0, 120, 7, 200, 60);
        behind(.03, "neck");
        behind(.05, "head");
        for (int i = 0; i < limbs.size(); i++) limbs.get(i).readyOut = 1;
        size = new Size(.85, 1.1, .9).part("head", -3.5, -3.5, -9, 7, 7, 10, 1.7).part("neck", -3, -3, -4, 6, 6, 5, 1.2).part("chest", -4, -5, -6, 8, 10, 7, 1).part("hip", -3, -3, -7, 6, 7, 10, 1);
        // The flaps open while it is still only looking at you. Then it is on you, and shaking.
        act(new Act("latch", .55, .7, 1.35, 2.1, 50).going(.4, .6, 1.3))
                .key(.2, "hip+ 0 -2 2 | chest 2 0 0 | neck 24 0 0 | head -14 0 0 | jaw -14 0 0")
                .key(.4, "hip+ 0 -3 4 | hip 4 0 0 | chest 4 0 0 | neck 34 0 0 | head -24 0 8 | jaw -72 0 0 | tail 30 0 0")
                .key(.55, 'i', "hip+ 0 -.6 -3 | hip 0 0 0 | chest -6 0 0 | neck -26 0 0 | head 26 0 0 | jaw -80 0 0 | pawR@ 0 0 -20 | pawL@ 0 0 -17 | footR@ 0 0 0 | footL@ 0 0 0")
                .key(.62, 'l', "jaw 4 0 0 | neck -30 0 0")
                .key(.72, 's', "hip+ 0 -1 -2 | neck -28 26 0 | head 20 24 24 | jaw 2 0 0 | footR@ 0 0 -20.8 | footL@ 0 0 -6")
                .key(.84, 's', "neck -26 -26 0 | head 20 -24 -24 | footL@ 0 0 -20.8 | pawR@ 0 0 -20.8 | pawL@ 0 0 -20.8")
                .key(.95, 's', "hip+ 0 -1 0 | neck -20 14 0 | head 16 12 14 | jaw -20 0 0");
        // Up on its hind legs with everything open, and down on you.
        act(new Act("rear", .8, .92, 1.6, 2.3, 80).going(.66, .84, .7))
                .key(.2, "hip+ 0 -2 1 | hip 4 0 0 | chest 0 0 0 | neck 6 0 0 | head 0 0 0 | jaw -20 0 0")
                .key(.5, 'o', "hip+ 0 -1 5 | hip 38 0 0 | chest 12 0 0 | neck 6 0 0 | head -20 0 0 | jaw -70 0 0 | pawR@ 0 11 -2 0 40 | pawL@ 0 13 -1 0 40 | tail 40 0 0 | tail2 20 0 0")
                .key(.68, "hip+ 0 -.4 5.4 | hip 43 0 0 | chest 14 0 4 | neck 8 0 -4 | head -22 0 -6 | jaw -80 0 0 | pawR@ 0 13 -2 0 50 | pawL@ 0 14 0 0 50")
                .key(.82, 'i', "hip+ 0 -2 -5 | hip -6 0 0 | chest -10 0 0 | neck -22 0 0 | head 24 0 0 | jaw -74 0 0 | pawR@ 1 0 -15 0 0 | pawL@ -1 0 -14 0 0 | footR@ 0 0 -2 | footL@ 0 0 -3 | tail 0 0 0 | tail2 0 0 0")
                .key(.9, 'l', "jaw 4 0 0 | hip+ 0 -3.6 -5 | neck -26 0 0").key(1.2, 's', "hip+ 0 -2.6 -2 | hip -3 0 0 | neck -18 0 0 | head 16 0 0 | jaw -8 0 0 | footR@ 0 0 -11.2 | footL@ 0 0 -9 | pawR@ 0 0 -11.2 | pawL@ 0 0 -11.2");
        // Everything it has had today, at whoever is furthest away.
        act(new Act("spit", .75, .85, 1.4, 12, 8))
                .key(.3, "hip+ 0 -1 2 | hip 6 0 0 | chest 4 0 0 | neck 10 0 0 | head 0 0 0 | jaw -6 0 0")
                .key(.6, "hip+ 0 -2 3 | hip 10 0 0 | chest 8 0 0 | neck 34 0 0 | head -10 0 0 | jaw 0 0 0")
                .key(.76, 'i', "hip+ 0 -1 -3 | hip -2 0 0 | chest -6 0 0 | neck -30 0 0 | head 30 0 0 | jaw -76 0 0 | tail 40 0 0")
                .key(.95, 's', "hip+ 0 -2 -2 | neck -26 0 0 | head 22 0 0 | jaw -60 0 0");
    }

    private static void foot(Model.Bone b, Coat skin, Coat claw) {
        b.box(-1, -1.5, -2, 2, 2, 3, skin).box(-1.5, -1.5, -3, 1, 1, 2, claw).box(.5, -1.5, -3, 1, 1, 2, claw);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // It smells you by opening its face a little, and trying one side and then the other.
        float k = (1 - s.rooted) * (1 - s.dead), sniff = Ease.sometimes(m.time, m.seed, 1.7f, .7f);
        if (sniff >= 0) {
            float w = wave(sniff * 1.5f) * (1 - sniff) * k;
            turn(p, jaw, -Math.abs(w) * 26, 0, 0);
            turn(p, head, 0, w * 12, 0);
        }
        turn(p, jaw, -(8 + 5 * wave(m.time * 1.3)) * s.ready * k, 0, 0);
        turn(p, model.get("tail").index, 0, wave(m.time * .6 + m.seed) * 14 * k, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // Four flaps, one hinge each: whatever opens one opens them all.
        float open = Math.max(0, -p.set[jaw * 9]);
        p.set[up * 9] += open;
        p.set[right * 9 + 1] -= open * 1.05f;
        p.set[left * 9 + 1] += open * 1.05f;
    }
}
