package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** Ahead of a row of others. Turns up on end to see what is down there, and its tail goes on talking ("dabble"). Now and then it stands up on the water and beats its wings, for the look of it. */
public final class Duck extends Waterfowl {
    public Duck() {
        super("duck");
        walkSpeed = .6f;
        runSpeed = 1.9f;
        walkStride = .42f;
        runStride = .7f;
        walkLift = 1.4f;
        beat = 5.2f;
        sweep = 40;
        upright = 4;
        int[] brown = Coat.ramp(0x9A7450, .9), green = Coat.ramp(0x2F6A52, 1), white = Coat.ramp(0xE6E0D0, .5), grey = Coat.ramp(0xA8A298, .7), chest = Coat.ramp(0x6A3E30), bill = Coat.ramp(0xE0B03C, .8), blue = Coat.ramp(0x3E6CA8);
        Coat body = Coat.fur(grey), breast = Coat.fur(chest), cap = Coat.plate(green), horn = Coat.flat(bill), rump = Coat.flat(Coat.ramp(0x2C2A30));
        Model.Bone hip = model.root("hip", 0, 4, .4);
        hip.box(-2.5, -2, -3, 5, 4, 6, body.top(1, Coat.fur(brown))).box(-2, -1.8, -4.4, 4, 4, 2, breast).box(-1.5, -1, 2.6, 3, 3, 2, rump);
        Model.Bone n = hip.bone("neck", 0, 1.4, -3.2).turned(-6, 0, 0);
        n.box(-1, -.4, -1, 2, 3, 2, cap.bottom(1, Coat.flat(white)));
        Model.Bone h = n.bone("head", 0, 2.4, 0).turned(2, 0, 0);
        h.box(-1.5, 0, -2, 3, 3, 4, cap.ink("ew", 0x14100E, white[4]).flank(1, 1, "e"));
        h.box(-1, .4, -4.8, 2, 1, 3, horn);
        h.bone("jaw", 0, .4, -2).joined().box(-1, -.7, -2.4, 2, 1, 3, horn.shade(-1));
        Model.Bone t = hip.bone("tail", 0, 1.4, 4).turned(-22, 0, 0);
        t.box(-1, -.5, 0, 2, 1, 2, Coat.flat(white)).box(-.5, .2, .4, 1, 1, 1, rump);
        wing(hip, 2.8, 1.5, -2.6, 4, 4, 4, Coat.fur(brown).ink("b", blue[3]).flank(2, 2, "bb"), Coat.fur(brown).shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", 1.2, -1.4, .6), shin = leg.bone("shin", 0, -1.2, .4);
            leg.box(-1, -1.2, -1, 2, 2, 2, body);
            shin.box(-.5, -1, -.5, 1, 1, 1, horn.shade(-1));
            shin.bone("foot", 0, -1, -.4).box(-1, -.6, -2.2, 2, 1, 3, horn.shade(-1));
        }
        model.mark("eyes", h, 0, 1.5, -2).mark("mouth", h, 0, .5, -4.8);
        bird(2.2, .8);
        afloat(2);
        size = new Size(.45, .8, .6);
        act(new Act("dabble", 9, 9, 3.4, 0, 0)).holds(.2, .3).key(.3, "neck -30 0 0 | head -20 0 0 | hip+ 0 -.4 0").key(.6, 'b', "hip -84 0 0 | hip+ 0 1 1 | neck -30 0 0 | head 20 0 0 | tail 0 30 0")
                .key(.9, "tail 0 -30 0 | footR@ 0 9 3 0 -60 | footL@ 0 6 1 0 -60").key(1.2, "tail 0 30 0 | footR@ 0 6 1 0 -60 | footL@ 0 9 3 0 -60").key(1.5, "tail 0 -30 0 | hip -78 8 0 | footR@ 0 9 3 0 -60 | footL@ 0 6 1 0 -60").key(1.8, "tail 0 30 0 | hip -86 -8 0 | footR@ 0 6 1 0 -60 | footL@ 0 9 3 0 -60").key(2.1, "tail 0 -30 0 | hip -84 0 0")
                .key(2.5, 'b', "hip 0 0 0 | hip+ 0 0 0 | neck 6 0 0 | head 0 0 0 | tail 0 0 0 | footR@ 0 0 0 0 0 | footL@ 0 0 0 0 0").key(2.65, 'l', "head 0 24 16 | tail 0 26 0").key(2.78, 'l', "head 0 -24 -16 | tail 0 -26 0").key(2.91, 'l', "head 0 18 12 | tail 0 20 0").key(3.1, "head 0 0 0 | tail 0 0 0");
        act(new Act("quack", 9, 9, .9, 0, 0)).walking().holds(.06, .2).key(.12, 'o', "neck 10 0 0 | jaw -34 0 0 | head 10 0 0").key(.24, "jaw 0 0 0 | neck 0 0 0").key(.36, 'o', "neck 10 0 0 | jaw -34 0 0").key(.48, "jaw 0 0 0 | neck 0 0 0").key(.6, 'o', "neck 8 0 0 | jaw -26 0 0").key(.75, "jaw 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float f = Ease.sometimes(m.time, m.seed + 17, 16, 1.7f), free = Beast.idle(m, s);
        if (f < 0 || free <= 0 || m.mood == Motion.SLEEP || !m.grounded && !m.swimming) return;
        float k = Beast.swell(f, 4) * free;
        turn(p, hip, 44 * k, 0, 0);
        move(p, hip, 0, 1.6 * k, 0);
        turn(p, neck, -26 * k, 0, 0);
        turn(p, head, -12 * k, 0, 0);
        s.dial[wings] += .92f * k;
        s.dial[flap] += .8f * Beast.swell(f, 3) * free;
    }
}
