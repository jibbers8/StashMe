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
    MEMBRANE(0), DECK(0), ROOT_FLOOR(0),
    /** The foot of a wall, its shafts, the moulding along the top of it and what it carries. */
    PLINTH(.2f), PILLAR(.45f), CORNICE(.35f), VAULT(.7f);

    /** How far it moves as the city breathes. */
    public final float flex;

    Flesh(float flex) {
        this.flex = flex;
    }

    private static final Flesh[] ALL = values();

    public static Flesh of(int i) {
        return ALL[i < 0 || i >= ALL.length ? 0 : i];
    }
}
