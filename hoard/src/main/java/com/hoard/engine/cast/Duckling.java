package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** The last in the row, whichever it is. Falls over its own feet, looks round to see who saw it, and runs to catch up ("trip"). Has wings as well, and tries them: nothing. */
public final class Duckling extends Waterfowl {
    public Duckling() {
        super("duckling");
        walkSpeed = .5f;
        runSpeed = 1.7f;
        walkStride = .26f;
        runStride = .42f;
        walkLift = 1.2f;
        runLift = 1.6f;
        beat = 9;
        sweep = 50;
        draught = .8f;
        int[] down = Coat.ramp(0xE8C24E, .75), brown = Coat.ramp(0x7A5A30), bill = Coat.ramp(0xD88A3C, .8);
        Coat fluff = Coat.fur(down), cap = Coat.fur(brown), horn = Coat.flat(bill);
        Model.Bone hip = model.root("hip", 0, 2.4, .2);
        hip.box(-1.5, -1.4, -1.8, 3, 3, 4, fluff.top(1, cap));
        Model.Bone n = hip.bone("neck", 0, 1, -1.6);
        n.box(-.5, -.4, -.5, 1, 1, 1, fluff);
        Model.Bone h = n.bone("head", 0, .4, 0);
        h.box(-1.5, 0, -1.8, 3, 3, 3, fluff.ink("e", 0x14100E).top(1, cap).flank(1, 1, "e"));
        h.box(-.5, .5, -2.9, 1, 1, 2, horn);
        h.bone("jaw", 0, .5, -1.6).joined().box(-.5, -.5, -1, 1, 1, 2, horn.shade(-1));
        hip.bone("tail", 0, .8, 1.8).turned(-30, 0, 0).box(-.5, -.5, 0, 1, 1, 1, cap);
        wing(hip, 1.7, .8, -1, 1, 3, 2, fluff, fluff.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", .8, -.8, .2), shin = leg.bone("shin", 0, -.6, .2);
            leg.box(-.5, -.6, -.5, 1, 1, 1, fluff);
            shin.over(-.5, -.6, -.5, 1, 1, 1, -.1, horn);
            shin.bone("foot", 0, -.6, -.2).box(-.5, -.4, -1.4, 1, 1, 2, horn);
        }
        model.mark("eyes", h, 0, 1.5, -1.8).mark("mouth", h, 0, .5, -2.9);
        bird(1.4, .6);
        afloat(1.4);
        size = new Size(.25, .4, .3);
        act(new Act("trip", 9, 9, 1.9, 0, 0)).holds(.05, .25).key(.14, 'i', "hip -84 0 0 | hip+ 0 -.6 -1.6 | head 30 0 0 | #wings .8 | #flap 1").key(.5, 'l', "hip -84 0 10 | #wings .6 | #flap .4").key(.75, 'b', "hip 0 0 0 | hip+ 0 0 0 | head 0 0 0 | #wings 0 | #flap 0").key(.95, "head 0 80 0").key(1.2, 'l', "head 0 80 0").key(1.35, "head 0 -80 0").key(1.55, 'l', "head 0 -80 0").key(1.7, "head 0 0 0");
        act(new Act("peep", 9, 9, .6, 0, 0)).walking().holds(.05, .15).key(.1, "head 16 0 0 | jaw -30 0 0 | #wings .4").key(.25, "jaw 0 0 0").key(.35, "jaw -30 0 0").key(.48, "jaw 0 0 0 | head 0 0 0 | #wings 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        // Everything about it waddles.
        turn(p, hip, 0, 0, wave(s.cycle) * 9 * s.going * (m.swimming ? 0 : 1));
        float f = Ease.sometimes(m.time, m.seed + 17, 9, .9f), free = Beast.idle(m, s);
        if (f < 0 || free <= 0) return;
        float k = Beast.swell(f, 5) * free;
        turn(p, hip, 30 * k, 0, 0);
        turn(p, head, -12 * k, 0, 0);
        s.dial[wings] += .8f * k;
        s.dial[flap] += k;
    }
}
