package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * Where three people have been told to stay until somebody comes: a ring of stones, a log to sit on, a kettle, and behind them what they are there
 * for, which {@link Motion#extra} says as it does for a {@link Wain}.
 */
public final class Watchfire extends Thing {
    private final int[] loads = new int[Wain.LOADS.length];

    public Watchfire() {
        super("watchfire");
        Coat stone = Coat.rock(Coat.ramp(0x7C7A80)), black = Coat.flat(Coat.ramp(0x2A2226)), bark = Coat.shaft(Coat.ramp(0x5C4636)), iron = Coat.plate(Coat.ramp(0x46464E)), plank = Coat.wood(Coat.ramp(0x7C5A3A));
        Model.Bone b = model.root("hip", 0, 0, 0).bone("body", 0, 0, 0);
        for (int i = 0; i < 9; i++) {
            double a = i * .698 + i % 2 * .1;
            b.box(Math.cos(a) * 9 - 2, -1, Math.sin(a) * 9 - 2, 4, 3 + i % 3, 4, 0, -a * 57.3, i * 31 % 9 - 4, stone.shade(i % 3 - 1));
        }
        b.box(-7, -1, -7, 14, 2, 14, black);
        for (int i = 0; i < 3; i++) b.box(-1.5, .6 + i * .7, -7, 3, 3, 14, 0, i * 61 + 12, 4, bark);
        // The kettle, on an iron thing that has been trodden on.
        for (int i = -1; i <= 1; i += 2) b.box(i * 9 - .5, 0, -.5, 1, 15, 1, 0, 0, i * 6, iron);
        b.box(-9, 14, -.5, 18, 1, 1, iron).box(-.5, 11, -.5, 1, 3, 1, iron).box(-3, 6, -3, 6, 5, 6, iron).box(-2, 11, -2, 4, 1, 4, iron.shade(1)).box(3, 8, -1, 3, 1, 1, 0, 0, 30, iron);
        // Somewhere to sit, to the left of it and on the far side.
        b.box(-28, 0, -11, 6, 7, 24, 0, 6, 0, bark).box(-12, 0, 20, 26, 6, 6, 0, -4, 0, bark);
        // Their things, on two planks, out of the wet.
        b.box(18, 0, 17, 22, 2, 34, plank);
        Wain.stow(b, 29, 2, 35);
        ready();
        for (int i = 1; i < 7; i++) loads[i] = model.get(Wain.LOADS[i]).index;
        size = new Size(1, 1, 1);
    }

    @Override
    protected void live(Pose p, Motion m, State s) {
        int on = Math.round(m.extra);
        for (int i = 1; i < 7; i++) if (i != on) for (int k = 6; k < 9; k++) p.set[loads[i] * 9 + k] = .001f;
    }
}
