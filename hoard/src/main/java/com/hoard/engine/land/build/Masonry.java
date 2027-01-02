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
        new Crossing(c).build(x0, z0, x1, z1);
        new Wayside(c).build(x0, z0, x1, z1);
        if (near(500, 500, 70, x0, z0, x1, z1)) new Highwick(c).build();
        if (near(588, 545, 65, x0, z0, x1, z1)) new Underwick(c).build();
        Rustwood wood = new Rustwood(c);
        if (near(800, 430, 20, x0, z0, x1, z1)) wood.caravan();
        if (near(880, 520, 20, x0, z0, x1, z1)) wood.palisade();
        if (near(780, 676, 20, x0, z0, x1, z1)) wood.mill();
        if (near(850, 380, 16, x0, z0, x1, z1)) wood.watchtower();
        if (near(855, 562, 14, x0, z0, x1, z1)) wood.hermit();
        if (near(905, 640, 45, x0, z0, x1, z1)) wood.sorrow();
        Sallows south = new Sallows(c);
        if (near(380, 820, 20, x0, z0, x1, z1)) south.barrow(380, 820, 1, 1);
        if (near(640, 790, 20, x0, z0, x1, z1)) south.barrow(640, 790, 1, 2);
        if (near(700, 900, 20, x0, z0, x1, z1)) south.barrow(700, 900, 0, 3);
        if (near(415, 760, 44, x0, z0, x1, z1)) south.village();
        if (near(520, 905, 75, x0, z0, x1, z1)) south.cathedral();
        Heights north = new Heights(c);
        if (near(440, 250, 24, x0, z0, x1, z1)) north.miners();
        if (near(542, 285, 45, x0, z0, x1, z1)) north.stair();
        if (near(565, 105, 90, x0, z0, x1, z1)) new Kilnhall(c).build();
        if (near(556, 240, 85, x0, z0, x1, z1)) new LongStair(c).build();
        Shore west = new Shore(c);
        if (near(105, 520, 24, x0, z0, x1, z1)) west.lighthouse();
        if (near(66, 560, 30, x0, z0, x1, z1)) west.beach();
        if (near(118, 588, 66, x0, z0, x1, z1)) new Evenhall(c).build();
        // last, because some of them stand in what the others have made
        new Asides(c).build(x0, z0, x1, z1);
        new Secrets(c).build(x0, z0, x1, z1);
        if (near(918, 525, 30, x0, z0, x1, z1)) new Hold(c).build();
        if (near(415, 765, 30, x0, z0, x1, z1)) new Fenn(c).build();
        new Realm(c).build(x0, z0, x1, z1);
        new Colours(c).build(x0, z0, x1, z1);
    }

    private static boolean near(int x, int z, int r, int x0, int z0, int x1, int z1) {
        return x + r >= x0 && x - r <= x1 && z + r >= z0 && z - r <= z1;
    }
}
