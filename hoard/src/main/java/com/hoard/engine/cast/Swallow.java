package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/** Three quick beats and a long glide, all day. Now and then, for no reason, right over ("roll"). */
public final class Swallow extends Bird {
    public Swallow() {
        super("swallow");
        walkSpeed = .3f;
        runSpeed = .9f;
        walkStride = .2f;
        runStride = .4f;
        beat = 5.5f;
        sweep = 44;
        upright = 40;
        level = 0;
        rake = 26;
        int[] blue = Coat.ramp(0x2E3E74, 1.1), cream = Coat.ramp(0xE8D8BC, .5), rust = Coat.ramp(0xB4502E);
        Coat gloss = Coat.plate(blue), belly = Coat.flat(cream), throat = Coat.flat(rust);
        Model.Bone hip = model.root("hip", 0, 2.2, 0);
        hip.box(-1, -1, -2, 2, 2, 4, gloss.bottom(1, belly));
        Model.Bone n = hip.bone("neck", 0, .1, -1.8);
        n.box(-1, -1, -.6, 2, 2, 1, gloss.bottom(1, throat));
        Model.Bone h = n.bone("head", 0, 0, -.4);
        h.box(-1, -1, -2, 2, 2, 2, gloss.bottom(1, throat).ink("e", 0xE8E4D8).flank(1, 0, "e")).box(-.5, -.4, -2.8, 1, 1, 1, Coat.flat(Coat.ramp(0x2A2630)));
        h.bone("jaw", 0, -.4, -1.8).joined().box(-.5, -.5, -.8, 1, 1, 1, throat);
        Model.Bone t = hip.bone("tail", 0, .3, 1.8);
        t.box(-1, -.5, 0, 2, 1, 1, gloss);
        for (int i = -1; i <= 1; i += 2) t.side(i, "fork", .5, 0, .6).joined().turned(0, i * 13, 0).box(-.5, -.5, 0, 1, 1, 4, gloss.shade(-1));
        wing(hip, 1.2, .8, -1.8, 3, 6, 2, gloss, gloss.shade(-1));
        for (int i = -1; i <= 1; i += 2) {
            Model.Bone leg = hip.side(i, "leg", .5, -.6, .4), shin = leg.bone("shin", 0, -.8, .3);
            leg.over(-.5, -.8, -.5, 1, 1, 1, -.2, belly);
            shin.over(-.5, -.8, -.5, 1, 1, 1, -.3, throat);
            shin.bone("foot", 0, -.8, -.3).over(-.5, -.4, -1, 1, 1, 1, -.25, throat);
        }
        model.mark("eyes", h, 0, 0, -2).mark("mouth", h, 0, -.4, -2.8);
        bird(.6, .3);
        size = new Size(.3, .35, .25);
        act(new Act("roll", 9, 9, .8, 0, 0)).holds(.04, .05).key(.1, "hip 0 0 -14").key(.62, "hip 0 0 360").key(.8, 'l', "hip 0 0 360");
        act(new Act("chatter", 9, 9, 1.2, 0, 0)).holds(.1, .2).key(.15, "head 14 0 0 | jaw -40 0 0").key(.25, "jaw 0 0 0").key(.35, "jaw -40 0 0").key(.45, "jaw 0 0 0").key(.55, "jaw -40 0 0").key(.65, "jaw 0 0 0").key(.75, "jaw -40 0 0 | head 20 20 0").key(1, "jaw 0 0 0 | head 0 0 0");
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        float air = m.grounded ? 0 : 1 - s.dead;
        turn(p, neck, -34 * (1 - air), 0, 0);
        if (air == 0) return;
        turn(p, hip, Math.max(-50, Math.min(50, m.up * 7)), 0, Math.max(-60, Math.min(60, m.turning * .22f)));
    }

    /** Beats in threes; between them it only steers. */
    @Override
    protected float works(Motion m) {
        float f = m.time * 1.1f + m.seed * .31f;
        return m.up > 2 ? 1 : Ease.clamp((.5f - (f - (float) Math.floor(f))) * 12) * .96f + .04f;
    }
}
