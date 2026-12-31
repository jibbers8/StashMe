package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Mostly not there. Then for a second, all of it, in the air. Its feet, if it had any, are the top of the water. */
public final class Fish extends Body {
    private final int rear, fin, jaw;

    public Fish() {
        super("fish");
        int[] silver = Coat.ramp(0x9FB2B4, .95), back = Coat.ramp(0x4C6A5E, .9), red = Coat.ramp(0xC0603C);
        Coat scale = Coat.plate(silver).top(1, Coat.skin(back)).ink("sd", 0xE8F0EA, back[2]);
        Model.Bone hip = model.root("hip", 0, -7, 0);
        hip.box(-1, -2, -4, 2, 4, 5, scale.flank(0, 1, "s.s.s", ".d.d.")).box(-1, -1.5, -6, 2, 3, 2, scale.ink("e", 0x14181A).on(Paint.EAST, 0, 0, "", "e.").on(Paint.WEST, 1, 0, "", "e"));
        hip.cut(-.5, 1.8, -2, 1, Coat.flat(red), ".  ", "...");
        Model.Bone j = hip.bone("jaw", 0, -1.2, -5).joined();
        j.box(-.5, -.6, -1.6, 1, 1, 2, scale.shade(-1));
        Model.Bone r = hip.bone("rear", 0, 0, 1);
        r.box(-1, -1.5, 0, 2, 3, 3, scale.flank(0, 1, "s.s"));
        r.bone("fin", 0, 0, 3).cut(-.5, -2.5, 0, 1, Coat.flat(red).ink("d", red[1]), " ..", "..d", ".d ", "..d", " ..");
        model.mark("mouth", hip, 0, -1, -6);
        ready();
        rear = r.index;
        fin = model.get("fin").index;
        jaw = j.index;
        size = new Size(.3, .3, .2);
        // Out, over, and in again nose first.
        act(new Act("leap", 9, 9, 1.05, 0, 0).leaping(0, 1, 1.5, 1.35)).holds(.001, .02).key(.001, 'l', "hip 64 0 0 | jaw -20 0 0").key(.3, "hip 40 0 -16").key(.5, "hip 0 0 -30").key(.75, "hip -46 0 -14 | jaw 0 0 0").key(1, "hip -72 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        boolean out = m.act != null || !m.swimming && m.grounded;
        float w = wave(m.time * (out ? 6 : 1 + s.pace) + m.seed * .3), k = s.dead > 0 ? 0 : out ? 26 : 16;
        turn(p, hip, 0, -w * k * .3, 0);
        turn(p, rear, 0, w * k, 0);
        turn(p, fin, 0, wave(m.time * (out ? 6 : 1 + s.pace) + m.seed * .3 - .18) * k * 1.3, 0);
        turn(p, jaw, -4 - 4 * wave(m.time * 1.1), 0, 0);
    }

    @Override
    protected void react(Pose p, Motion m, State s) {
        if (m.dead >= 0) turn(p, hip, 0, 0, 170 * Ease.soft(m.dead / .8f));
    }
}
