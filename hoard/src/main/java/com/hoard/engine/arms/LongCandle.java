package com.hoard.engine.arms;

import static com.hoard.engine.model.Coat.ramp;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;

/** Four feet of beeswax in an iron foot with a ring on it. It stands along +y; 0 0 0 is where the lower hand goes. */
public final class LongCandle {
    /** From 0 0 0 down to what it stands on, and up to the end of the wick, in blocks. */
    public static final float FOOT = 7 / 16f, WICK = 21.5f / 16;
    private static final int[] WAX = ramp(0xE9D08C, .8), OLD = ramp(0xCDAA62, .8), IRON = ramp(0x565D68);
    private static Model made;

    private LongCandle() {
    }

    public static synchronized Model model() {
        if (made != null) return made;
        Model m = new Model("longcandle", 16);
        Model.Bone r = m.root("root", 0, 0, 0);
        Coat wax = Coat.flat(WAX), run = Coat.flat(OLD), iron = Coat.plate(IRON);
        r.box(-4, -7, -4, 8, 1, 8, iron).box(-3, -6, -3, 6, 2, 6, iron).box(-5, -6.5, -1, 1, 1, 2, iron).box(4, -6.5, -1, 1, 1, 2, iron);
        // not quite round and not quite even: it was dipped by hand, every evening for two years
        r.box(-2.5, -4, -2.5, 5, 10, 5, wax).box(-2, 6, -2.5, 4, 9, 5, wax).box(-2.5, 6, -2, 5, 9, 4, wax).box(-2, 15, -2, 4, 4, 4, wax);
        r.box(-3, -4, -1, 1, 4, 2, run).box(1, 2, -3, 1, 9, 1, run).box(2, 7, 1, 1, 7, 1, run).box(-1, 10, 2, 1, 7, 1, run).box(-3, 9, 0, 1, 5, 1, run).box(-2, 13, -3, 1, 5, 1, run);
        // where it has begun to burn it is hollow, and the light is in the wax
        r.box(-2, 19, -2, 4, 1, 1, wax).box(-2, 19, 1, 4, 1, 1, wax).box(-2, 19, -1, 1, 1, 2, wax).box(1, 19, -1, 1, 1, 2, wax);
        r.box(-.5, 19, -.5, 1, 2, 1, Coat.flat(0x3A2A22));
        m.mark("tip", r, 0, 21.5, 0);
        m.mark("heel", r, 0, -6, 0);
        made = m.done();
        return made;
    }
}
