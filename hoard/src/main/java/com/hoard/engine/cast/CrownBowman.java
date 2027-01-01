package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** The other kind of guard: no hat, a hood, and a yew bow that was her father's. */
public final class CrownBowman extends Soldier {
    private final Archery archery;

    public CrownBowman() {
        super("crown bowman");
        CrownGuard.wears(this, 7);
        face(0xD9A98A, 0x4A5A2E, 0x8A5A32, false, 0);
        Coat hood = Coat.cloth(CrownGuard.BLUE);
        headBone.over(-4, 1, -4, 8, 7, 8, .55, hood.on(Paint.NORTH, 0, 0, "11111111", "1______1", "0______0", "0______0", "0______0", "0______0", "________").side(Paint.DOWN, NOTHING)).box(-3, 8.4, -3, 6, 1, 7, hood.shade(1));
        chestBone.over(-4.5, 8, -3, 9, 3, 6, .8, hood.torn(1));
        both("fore", b -> b.over(-1.5, -5, -1.5, 3, 4, 3, .6, Coat.leather(LEATHER)));
        quiver(Coat.leather(DARK), Coat.cloth(Coat.ramp(0x5A7AB8)));
        archery = new Archery(Coat.wood(Coat.ramp(0xA8763E)), Coat.leather(DARK), Coat.cloth(Coat.ramp(0x5A7AB8)), 16, 1.1);
        hangSkirts(7);
        sized(1.9, 0);
        cheer();
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        super.live(p, m, s);
        archery.live(p, m, s);
    }

    @Override
    protected void after(Pose p, Motion m, State s) {
        super.after(p, m, s);
        archery.after(p, m, s);
    }
}
