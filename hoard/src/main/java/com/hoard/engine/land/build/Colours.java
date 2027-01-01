package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;
import com.hoard.engine.land.Vox;

/**
 * What hangs out of doors so that one sees from far off whose land one is on: few of them, and large. Only marks, since cloth is not made of blocks; whose
 * they are is for the story to say ({@code rpg.Holds}). What hangs inside a house is hung by whoever built it.
 */
final class Colours extends Home {
    private int x0, z0, x1, z1;

    Colours(Country c) {
        super(c, 0, 0, 0);
    }

    void build(int x0, int z0, int x1, int z1) {
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
        // The captain's: one on either side of the way in, and one on the road before one has seen any of it.
        for (int s = -1; s <= 1; s += 2) pole("rustwood", 898, 525 + s * 5, W, 7);
        pole("rustwood", 866, 529, W, 7);
        // Lord Fenn's hang where the planks to his gate tower begin: the tower is all of his that is above the water.
        for (int s = -1; s <= 1; s += 2) for (int z = 759; z < 800; z++) if (in(434 + s * 4, z) && dry(434 + s * 4, z)) {
            pole("sallows", 434 + s * 4, z + 1, S, 7);
            break;
        }
        // Before the door of the gold people, where the road begins to go down.
        for (int s = -1; s <= 1; s += 2) pole("westering", 186, 588 + s * 10, E, 9);
        // And our own wall, to the left and the right of the gate. Whatever else we have won hangs on it beside the candle.
        for (int z : new int[]{460, 470, 476, 525, 531, 541}) wall("wall", 575, 123, z, W, 8);
    }

    private boolean in(int x, int z) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    private boolean dry(int x, int z) {
        int g = ground(x, z);
        return g >= 62 && solid(x, g, z) && get(x, g + 1, z) != Vox.WATER;
    }

    /** One on a pole of its own, wherever the ground is there. */
    private void pole(String seat, int x, int z, int facing, int tall) {
        if (!in(x, z)) return;
        int g = ground(x, z);
        for (int h = 2; h < tall; h++) if (solid(x, g + h, z)) return;
        standard(seat, x, g + 1, z, facing, tall);
    }

    /** From here that way until there is a wall, and on that. */
    private void wall(String seat, int x, int y, int z, int way, int tall) {
        for (int i = 0; i < 48 && in(x, z); i++, x += DU[way], z += DW[way]) {
            if (!solid(x + DU[way], y, z + DW[way])) continue;
            // It must lie flat as far down as it hangs, and nothing may stand before it.
            for (int h = 0; h < tall - 1; h++) if (!solid(x + DU[way], y - h, z + DW[way]) || solid(x, y - h, z)) return;
            banner(seat, x, y, z, way, tall);
            return;
        }
    }
}
