package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Always one more of them than you counted. Cannot stand for long without shrugging its wings into place, twice, like somebody in a coat that is not his. */
public final class Crow extends Bird {
    public Crow() {
        super("crow");
        walkSpeed = .6f;
        runSpeed = 1.6f;
        walkStride = .4f;
        runStride = .7f;
        walkLift = 1.4f;
        upright = 16;
        // Black is blue and purple, if one looks.
        int[] ink = Coat.ramp(0x343A4A, .95), sheen = Coat.ramp(0x33455C, .9), grey = Coat.ramp(0x5C5A60, .8);
        Coat down = Coat.fur(ink), gloss = Coat.plate(sheen), beak = Coat.flat(grey);
        Model.Bone hip = model.root("hip", 0, 4.4, .5);
        hip.box(-1.5, -1.4, -2.5, 3, 3, 5, down.top(1, gloss)).box(-1, -1, -3.4, 2, 2, 1, down);
        Model.Bone n = hip.bone("neck", 0, 1, -2.4), h = n.bone("head", 0, 1, 0);
        n.box(-1, -.6, -1, 2, 2, 2, down);
        h.box(-1.5, 0, -2, 3, 3, 3, down.ink("e", 0xE4ECEC).on(Paint.EAST, 1, 1, "e").on(Paint.WEST, 1, 1, "e").top(1, gloss));
        h.box(-.5, .9, -5, 1, 1, 3, beak).box(-.6, 1.6, -3.4, 1, 1, 1, beak);
        h.bone("jaw", 0, .8, -2).joined().box(-.5, -.6, -2.4, 1, 1, 3, beak.shade(-1));
        hip.bone("tail", 0, .6, 2.2).turned(-12, 0, 0).box(-1, -.5, 0, 2, 1, 4, gloss.shade(-1));
        wing(hip, 1.8, 1.4, -2, 4, 5, 3, down.top(1, gloss), gloss.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", .8, -1, .4), shin = leg.bone("shin", 0, -1.6, .5);
            leg.box(-.5, -1.6, -.5, 1, 2, 1, down);
            shin.over(-.5, -1.4, -.5, 1, 2, 1, -.2, beak);
            shin.bone("foot", 0, -1.4, -.4).over(-.5, -.5, -1.5, 1, 1, 3, -.15, beak);
        }
        model.mark("eyes", h, 0, 1.5, -2).mark("mouth", h, 0, 1, -5);
        bird(1, 1);
        size = new Size(.35, .6, .5);
        act(new Act("caw", 9, 9, .9, 0, 0)).holds(.06, .2).key(.12, "hip 10 0 0 | neck 10 0 0 | head 10 0 0").key(.24, 'i', "hip -18 0 0 | neck -20 0 0 | head 26 0 0 | jaw -34 0 0 | tail 24 0 0 | #wings .2").key(.42, 's', "hip 4 0 0 | neck 6 0 0 | jaw 0 0 0 | #wings 0").key(.54, 'i', "hip -16 0 0 | neck -20 0 0 | head 26 0 0 | jaw -34 0 0 | tail 24 0 0 | #wings .2").key(.7, 's', "jaw 0 0 0 | #wings 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float f = Ease.sometimes(m.time, m.seed + 17, 4.6f, .6f), free = Beast.idle(m, s);
        if (f < 0 || free <= 0 || !m.grounded || m.mood == Motion.SLEEP) return;
        float k = Math.abs(wave(f)) * free;
        s.dial[wings] += .24f * k;
        turn(p, hip, -7 * k, 0, 0);
        turn(p, tail, 16 * k, 0, 0);
    }
}
