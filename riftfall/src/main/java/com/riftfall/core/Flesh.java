package com.riftfall.core;

/**
 * What the living city is made of. The client draws every kind itself, sixteen pixels to a block like everything else in the
 * game, so that walls can breathe. Its pictures are chosen in {@code Skin}.
 */
public enum Flesh {
    /** Fired ceramic panels. The clean side of the city. */
    SHELL(.9f),
    /** The same, coming apart round what is behind it. */
    SPLIT(1),
    /** Muscle and bark. */
    GROWTH(1.05f),
    /** Where the big vessels run. */
    VESSEL(1.3f), GROUND(0),
    /** The way people used to go. */
    PATH(0),
    /** Ground that moss is taking back. */
    OVERGROWN(0), MOSS(0), METAL(.25f),
    /** Thin enough to see the light behind it. */
    MEMBRANE(0),
    /** What stands where the pillars did, and holds up more of the city each year. */
    TRUNK(.8f),
    /** Leaves, thick enough to be a wall or a roof. */
    CANOPY(1.2f),
    /** The foot of a wall, its shafts, the moulding along the top of it and what it carries. */
    PLINTH(.2f), PILLAR(.45f), CORNICE(.35f), VAULT(.7f);

    /** How far it moves as the city breathes. */
    public final float flex;

    Flesh(float flex) {
        this.flex = flex;
    }

    private static final Flesh[] ALL = values();

    /** How far the green has got at a place, from 0 to 1. The same wherever it is asked, so that one patch runs on into the next. */
    public static double green(double x, double y, double z) {
        return smooth(x / 5.3, y / 4.1, z / 5.3) * .68 + smooth(x / 2.3 + 40, y / 2.1, z / 2.3) * .32;
    }

    private static double smooth(double x, double y, double z) {
        int a = (int) Math.floor(x), b = (int) Math.floor(y), c = (int) Math.floor(z);
        x -= a;
        y -= b;
        z -= c;
        x = x * x * (3 - 2 * x);
        y = y * y * (3 - 2 * y);
        z = z * z * (3 - 2 * z);
        double o = 0;
        for (int i = 0; i < 8; i++) {
            int h = (a + (i & 1)) * 374761393 + (b + (i >> 1 & 1)) * 668265263 + (c + (i >> 2)) * 1274126177;
            h = (h ^ h >>> 13) * 1103515245;
            o += ((h ^ h >>> 16) & 0xFFFF) / 65535. * ((i & 1) == 0 ? 1 - x : x) * ((i & 2) == 0 ? 1 - y : y) * ((i & 4) == 0 ? 1 - z : z);
        }
        return o;
    }

    public static Flesh of(int i) {
        return ALL[i < 0 || i >= ALL.length ? 0 : i];
    }
}
