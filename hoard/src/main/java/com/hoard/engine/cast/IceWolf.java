package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;

/** It lay down in the snow once to see what would happen. Bites like the other sort, and breathes on you first. */
public final class IceWolf extends Wolf {
    public IceWolf() {
        super("ice wolf", Coat.ramp(0x93AEC4, .8), Coat.ramp(0x5C7896, .85), Coat.ramp(0xDCE8EE, .55), 0x8FF0FF);
        int[] ice = Coat.ramp(0x8AD4F0, .75);
        Coat clear = Coat.plate(ice), pale = clear.shade(1);
        // Icicles, where its hackles were; thicker towards the shoulder.
        double[][] at = {{0, 4.4, -5, 6}, {-2, 4, -3, 4}, {2, 4, -4, 5}, {0, 4.4, -1.5, 5}, {-1.6, 4, .4, 3}, {1.6, 4, -.6, 3}};
        for (double[] a : at) chestBone.box(a[0] - .5, a[1], a[2] - .5, 1, (int) a[3], 1, -38, 0, a[0] * -8, pale).box(a[0] - 1, a[1] - .3, a[2] - 1, 2, (int) a[3] - 2, 2, -38, 0, a[0] * -8, clear);
        for (int i = 0; i < 3; i++) hipBone.box(-.5 + (i % 2) - .5, 3.4, -5 + i * 2.6, 1, 3 - i / 2, 1, -44, 0, 0, clear);
        // A beard of them, and one paw it never got out of the pond.
        for (int i = 0; i < 4; i++) neckBone.box(-2 + i, -6.5 - (i % 2), -3 + (i % 2), 1, 3, 1, clear);
        model.get("pawR").over(-1.5, -1.5, -2.5, 3, 2, 4, .6, clear);
        model.get("tail2").box(-1.5, -2.6, 1, 1, 2, 1, clear).box(.5, -3, 3, 1, 2, 1, clear);
        finish();
        act(new Act("breath", .85, 1.35, 1.9, 3.8, 38))
                .key(.35, "hip+ 0 -1 2 | hip 4 0 0 | chest 6 0 0 | neck 20 0 0 | head 2 0 0 | jaw -4 0 0")
                .key(.75, "hip+ 0 -2 3.4 | hip 8 0 0 | chest 10 0 0 | neck 34 0 0 | head 4 0 0 | jaw -2 0 0 | tail 24 0 0")
                .key(.88, 'i', "hip+ 0 -1.4 -2 | hip 0 0 0 | chest -6 0 0 | neck -20 -14 0 | head 16 -8 0 | jaw -40 0 0")
                .key(1.32, "hip+ 0 -1.6 -2 | neck -22 16 0 | head 18 10 0 | jaw -42 0 0")
                .key(1.55, 's', "hip+ 0 -1 0 | neck -8 4 0 | head 8 0 0 | jaw -10 0 0");
    }
}
