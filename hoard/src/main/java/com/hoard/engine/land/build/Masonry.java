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
    }
}
