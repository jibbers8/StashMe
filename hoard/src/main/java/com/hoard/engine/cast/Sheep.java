package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Insured. Has a blue mark on it to prove whose it is, and no opinion about dragons. Every so often all of that wool has to be put back where it was. */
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
        int[] wool = Coat.ramp(0xE0D6C0, .55), black = Coat.ramp(0x3A3036, .9), pale = Coat.ramp(0xC9BCAE, .6);
        // A few curls, set down one by one: a hook of shadow with a light pixel in it. The rest is just wool.
        Coat plain = Coat.flat(wool).side(Coat.ALL, (f, x, y, z, u, v, w, h) -> wool[f == Paint.UP ? 5 : f == Paint.DOWN ? 1 : v == 0 ? 5 : v == h - 1 ? 2 : v == h - 2 ? 3 : 4]);
        Coat fleece = plain.on(Paint.EAST, 1, 2, ".22...", ".52...", "....2.", "2..52.", "52....").on(Paint.WEST, 1, 2, "...22.", "...25.", ".2....", ".25..2", "....25")
                .on(Paint.UP, 1, 1, "33...", "3...3", "...33", ".....", ".33..", ".3...").on(Paint.SOUTH, 1, 1, ".22..", ".52..", "...22", "...52");
        Coat face = Coat.flat(black), leg = Coat.flat(black);
        Model.Bone hip = model.root("hip", 0, 10, 5);
        // Lumps, none of them quite where the next one is.
        hip.box(-4, -3, -5, 8, 8, 8, fleece).box(-4.6, -1.6, -3.6, 9, 5, 5, plain).box(-3, 3.8, -4, 6, 2, 6, plain).box(-3, -2, 2.4, 6, 6, 1, plain.on(Paint.SOUTH, 1, 1, "22..", "52..", "..22", "..52"));
        // The mark.
        hip.over(3.6, 0, -2, 1, 3, 3, .12, Coat.flat(Coat.ramp(0x3E76B4)).ink("b", 0x5E96CC).on(Paint.EAST, 0, 0, ".b.", "b..", "_.b"));
        Model.Bone chest = hip.bone("chest", 0, 0, -6);
        chest.box(-4.5, -3.4, -5, 9, 9, 7, fleece).box(-3.5, 4.6, -4, 7, 2, 5, plain).box(-5.1, -1.4, -3.6, 10, 5, 4, plain).box(-3, -3, -6, 6, 6, 1, plain.on(Paint.NORTH, 1, 2, "22..", "52..", "..22", "..52"));
        Model.Bone neck = chest.bone("neck", 0, 2, -4).turned(34, 0, 0);
        neck.box(-2.5, -2.5, -4, 5, 5, 5, plain).over(-2.5, -2.5, -2, 5, 5, 2, .6, plain);
        Model.Bone h = neck.bone("head", 0, .4, -3.4).turned(-44, 0, 0);
        // Black face, white nose, and a look.
        h.box(-2, -2, -3, 4, 4, 4, face.ink("yk", 0xF0C850, 0x120C10).flank(0, 1, "ky..").on(Paint.NORTH, 0, 1, "y..y"));
        h.box(-1.5, -2, -6, 3, 3, 3, Coat.flat(pale).top(1, face).ink("n", 0x241A1E).on(Paint.NORTH, 0, 0, ".n.", "n.n"));
        h.over(-2, .6, -2, 4, 2, 3, .5, plain);
        h.bone("jaw", 0, -1.8, -2.6).joined().box(-1, -1, -3, 2, 1, 3, Coat.flat(pale).shade(-1));
        Coat horn = Coat.flat(Coat.ramp(0xA8906A, .8)).ink("d", 0x6E5A44).on(Coat.ROUND, 0, 0, "d.d.d.", "d.d.d.");
        for (int i = -1; i <= 1; i += 2) {
            // Once round, forward past the cheek.
            Model.Bone c = h.side(i, "horn", 2, 1.6, .2).joined().turned(0, 0, -14);
            c.box(0, -.4, -1, 2, 2, 3, horn).box(.6, -2.6, 1.6, 2, 3, 2, horn).box(.9, -4, -.6, 2, 2, 3, horn).box(1.2, -3.2, -2.4, 1, 1, 2, horn.shade(1));
            h.side(i, "ear", 2, .2, -1.6).joined().turned(0, 10, -30).box(0, -.6, -.5, 3, 1, 1, face.shade(1));
            Model.Bone arm = chest.side(i, "arm", 2.4, -2.4, -2.4);
            arm.box(-1, -3.4, -1, 2, 4, 2, leg).box(-1.5, -1.4, -1.5, 3, 2, 3, plain);
            Model.Bone fore = arm.bone("fore", 0, -3.2, 0);
            fore.box(-1, -2.8, -1, 2, 3, 2, leg.ink("w", pale[4]).on(Paint.NORTH, 0, 1, ".w"));
            fore.bone("paw", 0, -3, 0).box(-1, -1.4, -1.4, 2, 2, 2, leg.shade(-1));
            Model.Bone l = hip.side(i, "leg", 2.4, -2.4, .6);
            l.box(-1, -3.4, -1, 2, 4, 2, leg).box(-1.5, -1.4, -1.5, 3, 2, 3, plain);
            Model.Bone shin = l.bone("shin", 0, -3.2, 0);
            shin.box(-1, -2.8, -1, 2, 3, 2, leg);
            shin.bone("foot", 0, -3, 0).box(-1, -1.4, -1.4, 2, 2, 2, leg.shade(-1));
        }
        hip.bone("tail", 0, 2.6, 3.4).box(-1, -4, 0, 2, 4, 2, plain);
        model.mark("eyes", h, 0, 0, -5).mark("mouth", h, 0, -2, -6);
        ready();
        legs(1.4, .8);
        dangle("tail", 0, -3, 0, 160, 8, 160, 50);
        dangle("earR", 3, 0, 0, 260, 10, 120, 40);
        dangle("earL", 3, 0, 0, 260, 10, 120, 40);
        size = new Size(.9, 1.2, 1.05);
        act(new Act("bleat", 9, 9, 1, 0, 0)).walking().holds(.12, .3).key(.2, 'o', "neck 10 0 0 | head 10 0 0 | jaw -26 0 0").key(.4, "neck 12 0 4 | jaw -14 0 0").key(.55, "neck 12 0 -4 | jaw -28 0 0").key(.7, "jaw -16 0 0 | neck 10 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        s.rooted = loose(s.rooted, s.pace, walkSpeed);
        super.live(p, m, s);
        // Always chewing something.
        if (m.mood != Motion.SLEEP && s.dead == 0) turn(p, jaw, -3 - 3 * wave(m.time * 1.3 + m.seed), wave(m.time * 1.3 + m.seed + .25) * 5, 0);
        // From the nose to the tail, each part a little after the one in front of it.
        float f = Ease.sometimes(m.time, m.seed + 17, 15, 1.2f), free = idle(m, s);
        if (f < 0 || free <= 0 || m.mood == Motion.SLEEP && m.moodIn > .1f) return;
        float a = swell(f, 5) * free, b = swell(Ease.clamp(f * 1.3f - .15f), 5) * free, c = swell(Ease.clamp(f * 1.5f - .45f), 5) * free;
        turn(p, head, 0, 0, wave(f * 6) * 26 * a);
        turn(p, neck, -8 * a, 0, wave(f * 6 - .1f) * 10 * a);
        turn(p, chest, 0, 0, wave(f * 6 - .2f) * 9 * b);
        turn(p, hip, 0, 0, wave(f * 6 - .4f) * 8 * c);
    }
}
