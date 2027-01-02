package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;

/** What hangs in the way into Kilnhall: as broad as the giants' passage, and pointed at the top as that is. Made half as big as it stands there. */
public final class KilnBars extends Thing {
    /** How much bigger it is drawn. */
    public static final float SCALE = 2;
    /** How high the passage is over it, in blocks, from the middle outwards. */
    private static final int[] HIGH = {16, 14, 13, 12, 11};

    public KilnBars() {
        super("kiln bars");
        Model.Bone b = model.root("hip", 0, 0, 0);
        Coat iron = Coat.plate(Coat.ramp(0x46464E)), worn = iron.patches(6, true, Coat.flat(Coat.ramp(0x6E4630)));
        for (int i = -3; i <= 3; i++) {
            int x = i * 10, top = (int) ((HIGH[Math.min(4, Math.round(Math.abs(x) / 8f))] + .8) * 8) - 3;
            b.box(x - 1.5, 3, -1.5, 3, top, 3, (i & 1) == 0 ? iron : worn);
            b.box(x - 1, 0, -1, 2, 3, 2, iron.shade(1));
        }
        for (int y = 9; y <= 81; y += 18) {
            b.box(-36, y, -2, 72, 3, 1, worn.shade(1));
            for (int i = -3; i <= 3; i++) b.box(i * 10 - 1, y + .5, -2.6, 2, 2, 1, iron.shade(2));
        }
        ready();
        size = new Size(4.5f, 11, 3);
    }
}
