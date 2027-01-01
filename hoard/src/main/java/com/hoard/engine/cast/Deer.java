package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * Stands at the edge of things. By the time you are sure it is there, it is not. What one sees of it then is its tail: brown and hanging
 * over a white rump, until it goes up. One in three does not eat much, because somebody has to keep watch; and there are flies.
 */
public class Deer extends Beast {
    private final int tail;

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
        int[] red = Coat.ramp(stag ? 0x8E5230 : 0xB06C3C, .75), dark = Coat.ramp(0x5A3828, .8), cream = Coat.ramp(0xE6D8B4, .6);
        int eye = 0x1C1218, light = cream[4];
        Coat fur = Coat.flat(red), pale = Coat.flat(cream), sock = Coat.flat(dark), hoof = Coat.flat(Coat.ramp(0x2C2226)), hide = fur.top(1, sock).ink("sc", light, cream[3]);
        // Spots that never quite went, in the two rows they have.
        Coat haunch = stag ? hide.on(Paint.EAST, 0, 6, "44444").on(Paint.WEST, 0, 6, "44444") : hide.on(Paint.EAST, 0, 2, "s..s.", ".....", ".s..s").on(Paint.WEST, 0, 2, ".s..s", ".....", "s..s.");
        Coat flank = (stag ? hide : hide.on(Paint.EAST, 1, 2, "s..s", "....", "..s.").on(Paint.WEST, 1, 2, "s..s", "....", ".s..")).bottom(1, pale);
        Model.Bone hip = model.root("hip", 0, 17, 6);
        hip.box(-3, -3, -3, 6, 7, 6, haunch).box(-2.5, -2, -8, 5, 5, 6, flank).box(-2.5, -2, 2.2, 5, 6, 1, pale);
        Model.Bone chest = hip.bone("chest", 0, 0, -7);
        chest.box(-3, -3.5, -6, 6, 7, 6, hide.on(Paint.EAST, 1, stag ? 6 : 2, stag ? "4444" : "s..s").on(Paint.WEST, 1, stag ? 6 : 2, stag ? "4444" : "s..s").on(Paint.NORTH, 2, 2, "ss", "ss", "cc", "cc", "cc"));
        Model.Bone neck = chest.bone("neck", 0, 1.6, -4).turned(60, 0, 0);
        neck.box(-1.5, -1.5, -9, 3, 3, 11, fur.top(1, sock).ink("s", light).on(Paint.DOWN, 1, 0, "s", "s", "s", "s", "s", "s", "s"));
        if (stag) {
            neck.over(-2, -2.6, -6.4, 4, 5, 7, .2, Coat.fur(dark).torn(1));
            // A mane that goes on down his front: from far off he is deep where she is narrow.
            chest.over(-2.5, -4.4, -6.7, 5, 6, 2, .15, Coat.fur(dark).torn(2));
        }
        Model.Bone h = neck.bone("head", 0, .6, -8.6).turned(-68, 0, 0);
        // A big dark eye with a light ring under it, a narrow muzzle, a white chin.
        h.box(-2, -1.5, -3, 4, 4, 5, fur.top(1, sock).ink("ews", eye, 0xF4F0E4, light).flank(0, 1, "ew...", "ee...", "ss...").on(Paint.NORTH, 0, 1, "e..e", "e..e"));
        h.box(-1.5, -1.5, -5, 3, 3, 2, fur.top(1, sock)).box(-1, -1.5, -7, 2, 2, 2, fur.bottom(1, pale)).box(-1, -.6, -7.4, 2, 1, 1, Coat.flat(Coat.ramp(0x221A20)));
        h.bone("jaw", 0, -1.4, -2.4).joined().box(-1, -1, -4, 2, 1, 4, pale);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone ear = h.side(i, "ear", 1.8, 1.8, .6).joined().turned(0, 24, 24);
            ear.box(0, -1, -.5, 2, 2, 1, fur.on(Paint.NORTH, 0, 0, "44", "44")).box(2, -1.5, -.5, 3, 3, 1, fur.ink("pd", 0xD9A48E, dark[2]).on(Paint.NORTH, 0, 0, "ppd", "ppp", "ppd").edge(sock)).box(5, -.5, -.5, 1, 1, 1, sock);
            if (stag) {
                Model.Bone a = h.side(i, "antler", 1, 2, -.4).joined().turned(-16, 0, 34);
                Coat horn = Coat.bone(Coat.ramp(0xD8BE8C));
                a.box(-1, 0, -1, 2, 2, 2, horn.shade(-1)).over(-.5, 1, -.5, 1, 8, 1, .3, horn).box(-.5, 2.4, -4.4, 1, 1, 4, 34, 0, 0, horn).box(-.5, 5.4, -4, 1, 1, 4, 40, 0, 0, horn);
                a.over(-.6, 8, -.5, 1, 7, 1, .25, 0, 0, 40, horn).over(-2, 8.2, -.5, 1, 6, 1, .2, 10, 0, 2, horn).box(-.4, 10.4, -.5, 1, 5, 1, 0, 0, 4, horn).box(-4.2, 11.4, -.5, 1, 4, 1, 0, 0, 16, horn);
            }
            Model.Bone arm = chest.side(i, "arm", 1.9, -2, -4);
            arm.box(-1, -5.5, -1.5, 2, 7, 3, fur);
            Model.Bone fore = arm.bone("fore", 0, -5.4, .4);
            fore.box(-.5, -7, -.5, 1, 7, 1, sock).box(-.5, -1, -1, 1, 2, 2, fur.shade(-1));
            fore.bone("paw", 0, -6.9, 0).box(-1, -1.5, -1.2, 2, 2, 2, hoof);
            Model.Bone leg = hip.side(i, "leg", 2.15, -1, 0);
            leg.box(-1, -5.6, -2.5, 2, 7, 5, haunch.on(Paint.EAST, 0, 0, "3").on(Paint.EAST, 0, 6, "33333").on(Paint.WEST, 0, 6, "33333"));
            Model.Bone shin = leg.bone("shin", 0, -5.8, -1.4);
            shin.box(-.5, -8.4, -.5, 1, 8, 1, sock).box(-.5, -2.4, 0, 1, 3, 2, fur.shade(-1));
            shin.bone("foot", 0, -8.7, 1.2).box(-1, -1.5, -1.2, 2, 2, 2, hoof);
        }
        hip.bone("tail", 0, 3.4, 3).turned(74, 0, 0).box(-1.5, -.5, 0, 3, 1, 5, fur.side(Paint.DOWN, pale)).box(-1, -1.3, .6, 2, 1, 5, pale);
        model.mark("eyes", h, 0, 0, -4).mark("mouth", h, 0, -1, -7);
        ready();
        legs(1.5, 1);
        tail = model.get("tail").index;
        dangle("earR", 4, 0, 0, 500, 16, 0, 40);
        dangle("earL", 4, 0, 0, 500, 16, 0, 40);
        size = new Size(.9, 1.9, 1.8);
        behind(.02, "head");
        // Head up. Ears. Everybody stops.
        act(new Act("start", 9, 9, 1.3, 0, 0)).holds(.06, .4).key(.1, 'o', "neck 16 0 0 | head -4 0 0 | hip+ 0 .6 1 | tail -126 0 0").key(.5, "neck 18 20 0 | head -6 24 0 | tail -130 0 0").key(.95, "neck 16 -16 0 | head -4 -22 0 | tail -110 0 0");
        // Over its own back, at whoever is on the road. For as long as it takes to be sure.
        act(new Act("back", 9, 9, 3.6, 0, 0)).holds(.1, .5).key(.24, 'o', "neck 10 -52 0 | head -6 0 46 | tail -84 0 0").key(.4, "neck 12 -64 0 | head -8 0 58 | tail -70 0 0").key(2.4, 'l', "neck 12 -64 0 | head -8 0 58 | tail -70 0 0").key(2.6, "neck 12 -60 0 | head -6 14 54 | tail -100 0 0").key(3, 'l', "neck 12 -60 0 | head -6 14 54 | tail -100 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        // Tail up when it runs, so that the others can see which way.
        turn(p, tail, -124 * s.running, wave(s.cycle) * 12 * s.running, 0);
        float flick = Ease.sometimes(m.time, m.seed + 3, 1.9f, .25f);
        if (flick >= 0) turn(p, model.get(m.seed % 2 == 0 ? "earR" : "earL").index, 0, 0, wave(flick) * 26);
        // A fly. The tail sees to it, the skin shivers, and if that is not enough, a foot.
        float free = idle(m, s), fly = Ease.sometimes(m.time, m.seed + 17, 7.5f, 1);
        if (fly < 0 || free <= 0) return;
        float k = free * swell(fly, 7);
        turn(p, tail, -80 * Math.abs(wave(fly * 1.5f)) * k, wave(fly * 3) * 34 * k, 0);
        turn(p, chest, 0, wave(fly * 9) * 1.4 * k, wave(fly * 9 + .2f) * 2 * k);
        float stamp = (fly - .55f) / .35f;
        if (stamp > 0 && stamp < 1) s.lift[m.seed % 2 == 0 ? pawR : pawL] += 4 * (float) Math.sin(Math.PI * Math.sqrt(stamp)) * k;
    }

    @Override
    protected float watches(Motion m) {
        return m.seed % 3 == 0 ? 6 : 1.6f;
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // Startled and running at once it is up no further than up.
        p.set[tail * 9] = Math.max(-2.4f, p.set[tail * 9]);
    }
}
