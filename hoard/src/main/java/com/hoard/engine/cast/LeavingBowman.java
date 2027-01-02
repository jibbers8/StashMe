package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Shoots two where another shoots one, from behind something, at whoever has his back turned. Ask him why and he will tell you about the army. */
public final class LeavingBowman extends Soldier {
    private final Archery archery;

    public LeavingBowman() {
        this("leaving bowman", 0xC79A78, 0x4A6A5A, 0x7A5230, false, 0, false);
    }

    /** See {@link LeavingBillman}: one of them by name. */
    LeavingBowman(String name, int flesh, int eye, int hair, boolean old, int beard, boolean home) {
        super(name);
        restless = 1.5f;
        hunch = 8;
        readyHunch = 9;
        runHunch = 24;
        runSpeed = 5.4f;
        LeavingBillman.wears(this, 8);
        face(flesh, eye, hair, old, beard);
        if (home) LeavingBillman.lowered(this, LeavingBillman.RED, hair, true);
        else LeavingBillman.scarf(this, LeavingBillman.RED);
        Coat hood = Coat.cloth(Coat.ramp(0x5C5636));
        if (!home) headBone.over(-4, 1, -4, 8, 7, 8, .6, hood.on(Paint.NORTH, 0, 0, "11111111", "1______1", "1______1", "0______0", "0______0", "________", "________").side(Paint.DOWN, NOTHING).torn(1)).box(-3, 8.2, -2.6, 6, 2, 6, -10, 0, 0, hood).box(-1.5, 8, 3, 3, 3, 4, -40, 0, 0, hood.shade(-1));
        chestBone.over(-5, 7, -3, 10, 4, 6, .8, hood.torn(2));
        quiver(Coat.leather(DARK), Coat.cloth(Coat.ramp(0xC8BFA0)));
        archery = new Archery(Coat.wood(Coat.ramp(0x6E5234)), Coat.cloth(LeavingBillman.RED), Coat.cloth(Coat.ramp(0xC8BFA0)), 14, .85);
        // The second is on the string before the first has got there.
        act(new Act("snap", .42, .47, .95, 28, 5)).holds(.06, .25)
                .key(.1, "chest 0 -20 0 | head 0 18 0 | handR@ -3 8 -8 38 0 0 | handL@ -7 9 -10 38 0 0 | #nock 1 | #draw 0").key(.13, 'l', "#draw 1")
                .key(.36, "chest 4 -46 0 | hip 0 -8 0 | head -2 42 5 | handR@ 5 10 -2.6 64 0 0 | handL@ -9 10 -8 64 0 0 | #draw 1 | #nock 1")
                .key(.435, 'l', "#draw 0 | #nock 0").key(.52, 'o', "chest 2 -52 0 | head -2 46 3 | handR@ 8 10.5 2 50 20 0 | handL@ -9.5 8.5 -8 68 -20 0").key(.75, 's', "chest 0 -40 0 | head 0 34 0 | handR@ 7 7 0 30 0 0 | handL@ -9 7 -7 50 0 0");
        hangSkirts(8);
        dangle("scarf", 0, -6, 0, 40, 4, 280, 80);
        sized(1.85, 0);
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
