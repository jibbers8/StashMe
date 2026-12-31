package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;

/** Bridges. The road already goes over; this gives it something to stand on and something to lean on. */
final class Crossing extends Home {
    private static final int N = 1024;

    Crossing(Country c) {
        super(c, 0, 0, 0);
    }

    private int deck(int x, int z) {
        return x < 0 || z < 0 || x >= N || z >= N ? 0 : c.roads.deck[z * N + x] & 255;
    }

    /** People who had time built in stone: near the castle and on the way to the giants. In the wood and the wet they had timber and were in a hurry. */
    private static boolean stone(int x, int z) {
        return x < 740 && z < 660;
    }

    void build(int x0, int z0, int x1, int z1) {
        for (int z = Math.max(2, z0); z < Math.min(N - 2, z1); z++)
            for (int x = Math.max(2, x0); x < Math.min(N - 2, x1); x++) {
                int d = deck(x, z);
                if (d > 0) {
                    if (stone(x, z)) {
                        set(x, d, z, Vox.COBBLE);
                        under(x, d - 1, z);
                    } else if (Math.floorMod(x + z, 3) == 0) set(x, d - 1, z, Vox.TIMBER_LIE, Form.SLAB_TOP);
                    continue;
                }
                int best = 0, side = 0;
                for (int s = 0; s < 4; s++) if (deck(x + DU[s], z + DW[s]) > best) {
                    best = deck(x + DU[s], z + DW[s]);
                    side = s;
                }
                if (best == 0 || c.terrain.road[z * N + x] > 0 || ground(x, z) >= best) continue;
                edge(x, best, z, side);
            }
    }

    /** How far it is to where the ground comes up to meet the deck. */
    private int bank(int x, int d, int z) {
        for (int k = 1; k < 6; k++) for (int s = 0; s < 4; s++) if (deck(x + DU[s] * k, z + DW[s] * k) == 0 && ground(x + DU[s] * k, z + DW[s] * k) >= d - 1) return k;
        return 6;
    }

    /** The belly of an arch: thick at the banks, thin in the middle. */
    private void under(int x, int y, int z) {
        int k = bank(x, y + 1, z), deep = k < 2 ? 5 : k < 3 ? 3 : k < 5 ? 2 : 1;
        for (int h = 0; h < deep && y - h > ground(x, z) && get(x, y - h, z) != Vox.WATER; h++) set(x, y - h, z, Mix.RUBBLE);
    }

    private void edge(int x, int d, int z, int side) {
        boolean alongX = side % 2 == 0;
        int i = Math.floorMod(alongX ? x : z, 12);
        claim(x, z, x, z);
        if (stone(x, z)) {
            set(x, d, z, Mix.RUBBLE);
            under(x, d - 1, z);
            set(x, d - 1, z, Mix.HEW_TRIM, OVER[side ^ 2]);
            set(x, d + 1, z, Mix.RUBBLE);
            if (i % 6 == 0) {
                for (int h = d - 1; h > ground(x, z) && h > d - 40; h--) set(x, h, z, Mix.RUBBLE);
                set(x, d + 2, z, i == 0 ? Mix.HEW_TRIM : Mix.RUBBLE, i == 0 ? Form.FULL : Form.SLAB);
                if (i == 0) lamp(x, d + 3, z);
            }
            return;
        }
        set(x, d, z, Vox.TIMBER_LIE, alongX ? Form.BEAM_X : Form.BEAM_Z);
        if (i % 4 != 0) {
            // here and there somebody has leant on it too hard
            if (luck(x, d, z) > .14) set(x, d + 1, z, Vox.PLANK_OLD, alongX ? Form.RAIL_X : Form.RAIL_Z);
            return;
        }
        for (int h = d + 1; h > ground(x, z) && h > d - 40; h--) set(x, h, z, Vox.TIMBER, h > d ? Form.POST : Form.PILLAR);
        if (i == 0) lampPost(x, d + 1, z, side);
    }
}
