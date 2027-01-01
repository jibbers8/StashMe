package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/**
 * Where sixty soldiers live who went home one evening and found that it was still there and wanted paying. They had no stone and no time, so it is made of what
 * they could carry off: wagons on their sides, pews, and doors, more doors than anything, every one from some other house and every one shut.
 */
final class Hold extends Home {
    Hold(Country c) {
        super(c, 925, 525, 0);
    }

    void build() {
        int y = stand(0, 0);
        round(0, 0, 21, y - 1, 6);
        // the ring: doors standing between posts, for now
        for (int i = 0; i < 124; i++) {
            double a = i * Math.PI / 62;
            int u = (int) Math.round(Math.cos(a) * 19), w = (int) Math.round(Math.sin(a) * 17);
            if (u < 0 && Math.abs(w) < 3) continue;
            for (int h = 0; h < 4; h++) set(u, y + h, w, i % 4 == 0 ? Mix.TIMBER : Mix.BOARD_OLD);
        }
        bonfire(10, y, 0);
        mark("seat sorrel", .5, y, .5, W, 13);
        mark("door sorrel", -21.5, y, .5, W, 0);
    }
}
