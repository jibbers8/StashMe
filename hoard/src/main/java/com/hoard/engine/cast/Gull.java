package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Long narrow wings that hardly ever beat. It leans on the wind over the cliffs and looks down at us as if we had something. */
public final class Gull extends Bird {
    public Gull() {
        super("gull");
        walkSpeed = .5f;
        runSpeed = 1.4f;
        walkStride = .35f;
        runStride = .6f;
        beat = 2.1f;
        sweep = 34;
        upright = 8;
        level = 0;
        rake = 14;
        int[] white = Coat.ramp(0xEEF0EC, .5), grey = Coat.ramp(0xA9B4BE, .7), dark = Coat.ramp(0x2A2C34, .8), horn = Coat.ramp(0xE0A030);
        Coat down = Coat.fur(white), back = Coat.plate(grey), tips = Coat.plate(dark), beak = Coat.flat(horn);
        Model.Bone hip = model.root("hip", 0, 4.6, .5);
        hip.box(-1.5, -1.5, -3, 3, 3, 6, down.top(1, back)).box(-1, -1.1, -3.8, 2, 2, 1, down);
        Model.Bone n = hip.bone("neck", 0, .8, -2.8), h = n.bone("head", 0, .8, -.4);
        n.box(-1, -.8, -1, 2, 2, 2, down);
        h.box(-1.5, -.4, -2, 3, 3, 3, down.ink("e", 0x2A2C34).on(Paint.EAST, 1, 1, "e").on(Paint.WEST, 1, 1, "e"));
        h.box(-.5, .4, -4.4, 1, 1, 3, beak);
        h.bone("jaw", 0, .4, -2).joined().box(-.5, -.6, -1.9, 1, 1, 2, beak.shade(-1));
        hip.bone("tail", 0, .5, 2.8).box(-1, -.5, 0, 2, 1, 3, down);
        wing(hip, 1.7, 1.2, -2, 6, 7, 3, back, tips);
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", .8, -1.1, .4), shin = leg.bone("shin", 0, -1.6, .5);
            leg.box(-.5, -1.6, -.5, 1, 2, 1, down);
            shin.over(-.5, -1.4, -.5, 1, 2, 1, -.2, beak);
            shin.bone("foot", 0, -1.4, -.4).over(-.5, -.5, -1.5, 1, 1, 3, -.1, beak);
        }
        model.mark("eyes", h, 0, 1.1, -2).mark("mouth", h, 0, .5, -4.4);
        bird(1, 1);
        size = new Size(.4, .65, .55);
        act(new Act("cry", 9, 9, 1.4, 0, 0)).holds(.1, .3).key(.2, 'i', "neck -14 0 0 | head 12 0 0 | jaw -38 0 0").key(.45, "jaw -12 0 0").key(.6, "jaw -38 0 0").key(.85, "jaw -10 0 0").key(1, "jaw -34 0 0").key(1.3, 's', "neck 0 0 0 | head 0 0 0 | jaw 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        if (m.grounded) return;
        turn(p, hip, Math.max(-24, Math.min(24, m.up * 5)), 0, 0);
        // It holds its head level and has us in one eye.
        turn(p, head, -Math.max(-20, Math.min(20, m.up * 4)), 30 * wave(m.time * .09f + m.seed * .17f), 0);
    }

    /** A few slow beats, and then nothing for a long while. */
    @Override
    protected float works(Motion m) {
        float f = m.time * .19f + m.seed * .31f;
        return m.up > 1.4f ? 1 : Ease.clamp((.22f - (f - (float) Math.floor(f))) * 9) * .95f + .05f;
    }
}
