package com.hoard.engine.land.build;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Noise;
import com.hoard.engine.land.Vox;

/** What a wall is made of, block by block: mostly one thing, worn in patches, mossy near its foot and on the side the sun never sees. */
final class Mix {
    private final Vox[] main;
    private Vox worn, moss;
    private float wear;
    private int foot = -1000, damp;
    private final int seed;

    private Mix(int seed, Vox... main) {
        this.main = main;
        this.seed = seed;
    }

    static Mix of(Vox... main) {
        return new Mix(main[0].ordinal() * 31, main);
    }

    /** Patches of this, from 0 none to 1 everywhere. */
    Mix worn(Vox with, double much) {
        Mix m = copy();
        m.worn = with;
        m.wear = (float) much;
        return m;
    }

    /** Moss from this height up, thinning out over that many blocks. */
    Mix damp(Vox with, int foot, int high) {
        Mix m = copy();
        m.moss = with;
        m.foot = foot;
        m.damp = high;
        return m;
    }

    private Mix copy() {
        Mix m = new Mix(seed, main);
        m.worn = worn;
        m.wear = wear;
        m.moss = moss;
        m.foot = foot;
        m.damp = damp;
        return m;
    }

    Vox at(int x, int y, int z) {
        float own = Noise.at(x, y, z);
        if (moss != null && y < foot + damp) {
            float up = Math.max(0, y - foot) / (float) damp;
            if (Noise.value(x / 4.0, y / 5.0, z / 4.0, seed + 9) * .8f + own * .35f > .42f + up * .6f) return moss;
        }
        if (worn != null && Noise.value(x / 5.0 + 40, y / 4.0, z / 5.0, seed + 5) * .7f + own * .3f > 1 - wear) return worn;
        return main[(int) (Noise.at(x, y + 991, z) * main.length)];
    }

    int cell(int x, int y, int z, Form f) {
        return at(x, y, z).cell(f);
    }

    // ---- what the country is built of
    static final Mix HEW = of(Vox.HEW, Vox.HEW_B).worn(Vox.HEW_CRACK, .3), HEW_TRIM = of(Vox.HEW_TRIM);
    static final Mix PALE = of(Vox.PALE, Vox.PALE_B).worn(Vox.PALE_CRACK, .36), PALE_TRIM = of(Vox.PALE_TRIM);
    static final Mix FORGE = of(Vox.FORGE, Vox.FORGE_B).worn(Vox.FORGE_CRACK, .33), FORGE_TRIM = of(Vox.FORGE_TRIM);
    static final Mix RUBBLE = of(Vox.RUBBLE, Vox.RUBBLE_B), COBBLE = of(Vox.COBBLE), FLAGS = of(Vox.FLAG, Vox.FLAG_B), TOMB = of(Vox.TOMB);
    static final Mix BRICK = of(Vox.BRICK), PLANK = of(Vox.PLANK), PLANK_OLD = of(Vox.PLANK_OLD), PLANK_DARK = of(Vox.PLANK_DARK), BOARD = of(Vox.BOARD), BOARD_OLD = of(Vox.BOARD_OLD);
    static final Mix TIMBER = of(Vox.TIMBER), BEAM = of(Vox.TIMBER_LIE);
    static final Mix TILE = of(Vox.ROOF, Vox.ROOF_B).worn(Vox.ROOF_MOSS, .34), SLATE = of(Vox.SLATE, Vox.SLATE_B).worn(Vox.SLATE_MOSS, .28);
    static final Mix SHINGLE = of(Vox.SHINGLE, Vox.SHINGLE_B), THATCH = of(Vox.THATCH).worn(Vox.THATCH_MOSS, .36);
    static final Mix LIME = of(Vox.LIME).worn(Vox.LIME_WORN, .27), OCHRE = of(Vox.OCHRE).worn(Vox.OCHRE_WORN, .27), ROSE = of(Vox.ROSE).worn(Vox.ROSE_WORN, .27), SAGE = of(Vox.SAGE).worn(Vox.SAGE_WORN, .27);
    static final Mix MENHIR = of(Vox.MENHIR, Vox.MENHIR_B);
}
