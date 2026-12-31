package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;

/** Upside down in the road, for contributions. {@link Motion#extra} is how many there have been: 0 none, 1 all it holds. */
public final class Hat extends Thing {
    private final int coins;

    public Hat() {
        super("hat");
        Coat felt = Coat.cloth(Coat.ramp(0x5E4A6E)), in = Coat.cloth(Coat.ramp(0x3A2C40)), gold = Coat.plate(Coat.ramp(0xE0B03C));
        Model.Bone b = model.root("hip", 0, 0, 0);
        b.box(-3, 0, -3, 6, 1, 6, felt.shade(-1)).box(-3, 1, -3, 6, 3, 1, felt).box(-3, 1, 2, 6, 3, 1, felt).box(-3, 1, -2, 1, 3, 4, felt).box(2, 1, -2, 1, 3, 4, felt).box(-2, .4, -2, 4, 1, 4, in);
        // The brim, and a band with something in it that was once a feather.
        b.box(-5, 4, -5, 10, 1, 2, felt.shade(1)).box(-5, 4, 3, 10, 1, 2, felt.shade(1)).box(-5, 4, -3, 2, 1, 6, felt.shade(1)).box(3, 4, -3, 2, 1, 6, felt.shade(1)).over(-3, 3, -3, 6, 1, 6, .3, Coat.cloth(Coat.ramp(0xC8843A)).side(Paint.UP, Human.NOTHING).side(Paint.DOWN, Human.NOTHING)).box(3.2, .6, -1, 1, 3, 1, 0, 0, 20, Coat.fur(Coat.ramp(0xE8E0C8)));
        Model.Bone c = b.bone("coins", 0, 1, 0);
        c.box(-2, 0, -2, 4, 1, 4, gold).box(-1.4, 1, -1, 2, 1, 2, 0, 20, 14, gold.shade(1)).box(0, .8, .2, 2, 1, 2, 0, -30, -20, gold);
        coins = c.index;
        ready();
        size = new Size(.6, .3, .2);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        float k = Ease.clamp(m.extra);
        move(p, coins, 0, 1.6 * k, 0);
        if (k < .02f) for (int i = 6; i < 9; i++) p.set[coins * 9 + i] = .001f;
    }
}
