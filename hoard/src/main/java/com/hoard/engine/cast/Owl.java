package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/**
 * On a signpost, minding everybody's business. Its head goes after you, all the way round, and when there is no further to go it comes back
 * the other way. Sometimes it has to see a thing upside down to be sure ("tilt"). Then it shuts one eye at you, and does not say what it meant.
 */
public final class Owl extends Bird {
    private final int lids, wink;

    public Owl() {
        super("owl");
        walkSpeed = .4f;
        runSpeed = 1.2f;
        walkStride = .3f;
        runStride = .5f;
        beat = 2.1f;
        sweep = 40;
        upright = 66;
        level = 4;
        int[] brown = Coat.ramp(0x8A6440, .9), buff = Coat.ramp(0xD9BE92, .7), dark = Coat.ramp(0x4C382C), horn = Coat.ramp(0x3C3432);
        Coat bark = Coat.fur(brown).ink("db", dark[3], buff[4]), breast = Coat.fur(buff).ink("d", brown[2]), quill = Coat.fur(dark);
        Coat back = bark.on(Paint.UP, 0, 0, ".b..d.", "d..b..", "..d..b", ".b..d.", "d..b..", "..d..b", ".b..d.");
        // Built lying down, and stood up by the way it perches.
        Model.Bone hip = model.root("hip", 0, 3.6, 0);
        hip.box(-3, -2.5, -4, 6, 5, 7, back.side(Paint.DOWN, breast.on(Paint.DOWN, 0, 0, "d..d..", "..d..d", "d..d..", "..d..d", "d..d..", "..d..d", "......")).bottom(2, breast));
        Model.Bone n = hip.bone("neck", 0, .4, -3.8).turned(-66, 0, 0);
        n.box(-2.5, -.5, -2, 5, 1, 4, bark.shade(-1));
        Model.Bone h = n.bone("head", 0, .4, 0);
        h.box(-3.5, 0, -3, 7, 6, 6, bark);
        // A face like two saucers.
        h.box(-3, .5, -3.6, 6, 5, 1, breast.ink("oyk", brown[3], 0xF4B63A, 0x17110E).on(Paint.NORTH, 0, 0, "o.oo.o", "yk..ky", "yy..yy", "o.oo.o", ".o..o."));
        h.box(-.5, 1.6, -4.5, 1, 2, 1, Coat.flat(horn));
        h.bone("jaw", 0, 1.6, -3.6).joined().box(-.5, -.8, -.7, 1, 1, 1, Coat.flat(horn).shade(-1));
        h.bone("lids", 0, 4.6, -3.7).joined().over(-3, -2, 0, 2, 2, 1, .06, breast.shade(-1));
        h.bone("wink", 0, 4.6, -3.7).joined().over(1, -2, 0, 2, 2, 1, .06, breast.shade(-1));
        for (int i = -1; i <= 1; i += 2) h.side(i, "tuft", 2.6, 5.6, -1.8).joined().turned(0, 0, -20).box(-.5, 0, -1, 1, 3, 2, bark.shade(-1));
        hip.bone("tail", 0, .6, 2.6).turned(-18, 0, 0).box(-1.5, -.5, 0, 3, 1, 4, quill.band(2, 1, bark));
        wing(hip, 3.4, 2.2, -3.4, 5, 5, 5, back, quill);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", 1.3, -1.4, 1.4), shin = leg.bone("shin", 0, -1.2, .5);
            leg.box(-1, -1.2, -1, 2, 2, 2, breast);
            shin.over(-.5, -1.2, -.5, 1, 1, 1, .1, breast);
            shin.bone("foot", 0, -1.2, -.5).box(-1, -.6, -1.6, 2, 1, 2, Coat.flat(horn));
        }
        model.mark("eyes", h, 0, 3.4, -4).mark("mouth", h, 0, 1.6, -4.5);
        bird(1.4, .8);
        lids = model.get("lids").index;
        wink = model.get("wink").index;
        size = new Size(.5, .9, .75);
        act(new Act("tilt", 9, 9, 3, 0, 0)).holds(.2, .3).key(.5, "head 0 0 34").key(.9, "head 0 0 34").key(1.35, "head 0 0 178 | head+ 0 3 0").key(2.1, "head 0 0 178 | head+ 0 3 0").key(2.2, "hip+ 0 .8 0").key(2.3, "hip+ 0 0 0").key(2.7, 'b', "head 0 0 0 | head+ 0 0 0");
        act(new Act("hoot", 9, 9, 1.8, 0, 0)).holds(.12, .3).key(.2, "neck -8 0 0 | jaw -10 0 0 | hip+ 0 -.4 0").key(.5, "neck 0 0 0 | jaw 0 0 0").key(.7, "neck -10 0 0 | jaw -14 0 0 | hip+ 0 -.6 0").key(1.4, "neck -8 0 0 | jaw -10 0 0").key(1.6, "neck 0 0 0 | jaw 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float alive = 1 - s.dead, air = m.grounded || m.swimming ? 0 : alive;
        turn(p, neck, 62 * air, 0, 0);
        // The rest of the way round, which nobody else can do.
        float on = -m.lookYaw, past = on - Math.max(-90, Math.min(90, on));
        turn(p, head, 0, past * alive, 0);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        // By day its eyes are mostly half shut.
        float b = Ease.sometimes(m.time, m.seed, 4.1f, .5f), shut = b < 0 ? 0 : (float) Math.sin(b * Math.PI);
        if (m.mood == Motion.SLEEP) shut = Math.max(shut, m.moodIn);
        p.set[lids * 9 + 7] = Math.max(.001f, Math.max(shut, Math.max(.35f * (1 - m.alert), s.dead)));
        p.set[wink * 9 + 7] = Math.max(p.set[lids * 9 + 7], Beast.swell(Ease.sometimes(m.time, m.seed + 5, 11, 1.1f), 5));
    }

    @Override
    protected void roost(Pose p, State s, float k) {
        move(p, hip, 0, -k, 0);
        turn(p, head, -14 * k, 0, 0);
    }
}
