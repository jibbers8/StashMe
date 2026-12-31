package com.hoard.engine.land.build;

import com.hoard.engine.land.Country;

/** Everything people built. The ground is there when it starts; plants and trees come after, and keep off whatever has been claimed. */
public final class Masonry {
    private final Country c;

    public Masonry(Country c) {
        this.c = c;
    }

    /** Builds only what touches the piece of country that is being made, so that trying one building out is quick. */
    public void build(int x0, int z0, int x1, int z1) {
        if (near(500, 500, 70, x0, z0, x1, z1)) new Highwick(c).build();
        if (near(588, 545, 65, x0, z0, x1, z1)) new Underwick(c).build();
    }

    private static boolean near(int x, int z, int r, int x0, int z0, int x1, int z1) {
        return x + r >= x0 && x - r <= x1 && z + r >= z0 && z - r <= z1;
    }
}
