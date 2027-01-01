package com.hoard.engine.cast;

import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;

/** The bars of the castle gate, all the way down. They have hung up there with their feet showing for so long that swifts have built on them. */
public final class Portcullis extends Thing {
    public Portcullis() {
        super("portcullis");
        Model.Bone b = model.root("hip", 0, 0, 0);
        Coat iron = Coat.plate(Coat.ramp(0x54565E)), rust = iron.patches(6, true, Coat.flat(Coat.ramp(0x7A4A30)));
        for (int x = -36; x <= 36; x += 12) {
            b.box(x - 1.5, 6, -1.5, 3, 90, 3, (x / 12 & 1) == 0 ? iron : rust);
            // Points, and one of them has met a cart.
            b.box(x - 1, 2, -1, 2, 4, 2, iron).box(x - .5, x == 12 ? 1 : 0, -.5, 1, x == 12 ? 1 : 2, 1, iron.shade(1));
        }
        for (int y = 12; y <= 84; y += 18) {
            b.box(-40, y, -2, 80, 3, 1, rust.shade(1));
            for (int x = -36; x <= 36; x += 12) b.box(x - 1, y + .5, -2.6, 2, 2, 1, iron.shade(2));
        }
        ready();
        size = new Size(5, 6, 3);
    }
}
