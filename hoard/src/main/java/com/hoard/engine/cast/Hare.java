package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** A clod of earth until it is not. Goes in hops. Stops eating and sits up to see who is there, two ears above the grass (also SIT); goes flat and is a clod again ("freeze"); pulls its ears down to wash them, one and then the other ("wash"). */
public final class Hare extends Critter {
    private final int earR, earL, tail, flat;

    public Hare() {
        super("hare");
        walkSpeed = .9f;
        runSpeed = 9;
        walkStride = .8f;
        runStride = 3.4f;
        walkDown = .55f;
        runDown = .26f;
        walkLift = 1.5f;
        runLift = 3;
        bob = 0;
        bound = 5;
        stretch = 26;
        crouch = 1.4f;
        stalk = -6;
        graze = 66;
        restless = 1.5f;
        int[] earth = Coat.ramp(0x9A7450, .85), sand = Coat.ramp(0xD2B488, .6), black = Coat.ramp(0x2C2422);
        Coat fur = Coat.fur(earth), pale = Coat.fur(sand), back = fur.top(1, Coat.fur(Coat.ramp(0x7A5A40))).bottom(1, pale);
        Model.Bone hip = model.root("hip", 0, 5.4, 2.4);
        hip.box(-2, -2.4, -2.5, 4, 5, 5, back).box(-1.5, -1.6, -4.4, 3, 4, 3, back);
        Model.Bone chest = hip.bone("chest", 0, -.4, -4);
        chest.box(-1.5, -1.8, -3, 3, 4, 4, back);
        Model.Bone neck = chest.bone("neck", 0, 1.4, -2.4).turned(38, 0, 0);
        neck.box(-1, -1.2, -1.8, 2, 2, 3, fur.bottom(1, pale));
        Model.Bone h = neck.bone("head", 0, .3, -1.4).turned(-38, 0, 0);
        h.box(-1.5, -1.4, -3.4, 3, 3, 4, fur.ink("ewp", 0x241814, sand[4], 0xC98A7E).on(Paint.NORTH, 0, 0, "...", ".p.", "www").flank(1, 0, ".e.", ".w.")).box(-1, -1.5, -4, 2, 2, 1, pale.ink("p", 0xC98A7E).on(Paint.NORTH, 0, 0, "p"));
        h.bone("jaw", 0, -1, -2.4).joined().box(-.5, -.9, -1.4, 1, 1, 2, pale);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone e = h.side(i, "ear", .8, 1.4, -.4).joined().turned(20, 0, -8);
            e.box(-.5, 0, -1, 1, 6, 2, fur.ink("p", 0xD0A088).on(Paint.NORTH, 0, 1, "p", "p", "p")).box(-.5, 6, -1, 1, 1, 2, Coat.flat(black));
        }
        hip.bone("tail", 0, 1.4, 2.4).turned(-16, 0, 0).box(-1, -.5, 0, 2, 2, 2, Coat.fur(Coat.ramp(0xF0E8D8, .5)).top(1, Coat.flat(black)));
        front(chest, 1, -.8, -1.8, 1.8, 1.7, 1, 2, fur, pale);
        hind(hip, 1.7, -.4, .4, 2.2, 2, 2, 4, 4, fur, pale);
        model.mark("eyes", h, 0, .4, -2).mark("mouth", h, 0, -1, -4);
        ready();
        legs(2, .8);
        // Both behind and then both in front. Nothing with such legs ever put them down one by one.
        limbs.get(footL).walkBeat = .05f;
        limbs.get(pawR).walkBeat = .48f;
        limbs.get(pawL).walkBeat = .58f;
        earR = model.get("earR").index;
        earL = model.get("earL").index;
        tail = model.get("tail").index;
        flat = dial("flat");
        size = new Size(.45, .7, .5);
        act(new Act("freeze", 9, 9, 3, 0, 0)).holds(.05, .3).key(.09, 'o', "#flat 1").key(2.7, "#flat 1");
        act(new Act("wash", 9, 9, 3.2, 0, 0)).holds(.3, .4)
                .key(.4, "hip+ 0 -1.6 1 | hip 50 0 0 | chest 6 0 0 | neck -20 0 0 | head -20 0 0 | pawR@ -.4 7 -1 0 40 | pawL@ .4 7 -1 0 40")
                .key(.7, "head -26 0 -30 | earR 70 0 40 | pawR@ .2 9 -2.6 0 60 | pawL@ 1.6 9 -2.6 0 60")
                .key(1, 'l', "head -36 0 -24 | earR 100 0 50 | pawR@ .4 7 -3.4 0 40 | pawL@ 1.8 7 -3.4 0 40")
                .key(1.2, "head -22 0 -30 | earR 66 0 40 | pawR@ .2 9 -2.6 0 60 | pawL@ 1.6 9 -2.6 0 60")
                .key(1.5, 'l', "head -36 0 -24 | earR 100 0 50 | pawR@ .4 7 -3.4 0 40 | pawL@ 1.8 7 -3.4 0 40")
                .key(1.9, "head -26 0 30 | earR 0 0 0 | earL 70 0 -40 | pawR@ -1.6 9 -2.6 0 60 | pawL@ -.2 9 -2.6 0 60")
                .key(2.2, 'l', "head -36 0 24 | earL 100 0 -50 | pawR@ -1.8 7 -3.4 0 40 | pawL@ -.4 7 -3.4 0 40")
                .key(2.6, "hip+ 0 -1.6 1 | hip 50 0 0 | head -34 0 0 | earL 0 0 0 | pawR@ -.4 6 -1 0 40 | pawL@ .4 6 -1 0 40");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        float k = 1 - s.dead, up = m.mood == Motion.SIT ? m.moodIn : 0, look = raised * idle(m, s);
        if (look > 0) {
            sit(p, s, look);
            up = look;
        }
        float hop = s.going * (1 - s.rooted) * (1 - s.running) * k;
        if (hop > 0) {
            float f = s.cycle;
            // Straight on, without the roll of something that walks: front up, then back up.
            move(p, hip, 0, Math.abs(wave(f)) * 1.3 * hop, 0);
            turn(p, hip, wave(f) * 13 * hop, wave(f) * -4 * hop, wave(f) * 3 * hop);
            turn(p, chest, wave(f) * -7 * hop, wave(f) * 7 * hop, wave(f + .25) * -3.5 * hop);
        }
        float r = Ease.glance(m.time, m.seed + 9, 1.9f), l = Ease.glance(m.time, m.seed + 31, 2.3f), back = 62 * s.running - 18 * Math.max(up, m.alert) * (1 - s.running);
        // Each ear listens for itself. Running, both lie along the back.
        turn(p, earR, back * k, r * 40 * (1 - s.running) * k, -6 * up);
        turn(p, earL, back * k, l * 40 * (1 - s.running) * k, 6 * up);
        turn(p, tail, wave(s.cycle) * 20 * s.running, 0, 0);
        if (up > 0) {
            // All the way up, paws hanging.
            turn(p, hip, 14 * up, 0, 0);
            for (int f : new int[]{pawR, pawL}) {
                s.aim[f * 8 + 1] += 5.4f * up;
                s.aim[f * 8 + 2] += .6f * up;
                s.aim[f * 8 + 4] -= up * .9f;
            }
        }
    }

    @Override
    protected float watches(Motion m) {
        return 2.8f;
    }

    @Override
    protected void finish(Pose p, Motion m, State s) {
        float k = Math.max(s.dial(flat), m.mood == Motion.FLAT || m.mood == Motion.COWER || m.mood == Motion.DEAD_STILL || m.mood == Motion.SLEEP ? Ease.soft(m.moodIn) : 0) * (1 - s.dead) * (1 - s.running);
        if (k <= 0) return;
        move(p, hip, 0, -2.2 * k, 0);
        turn(p, neck, -34 * k, 0, 0);
        turn(p, head, 30 * k, 0, 0);
        turn(p, earR, 76 * k, 0, 8 * k);
        turn(p, earL, 76 * k, 0, -8 * k);
        p.settle();
    }
}
