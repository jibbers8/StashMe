package com.riftfall.core;

/**
 * What the living city is made of. Rooms are planned and walked on in blocks, but nobody sees blocks: the client wraps every
 * run of these in one smooth moving skin, and each kind says how that skin looks there. Where two kinds meet they grow into
 * each other.
 */
public enum Flesh {
    //        plate growth ground soft metal skin | flex vein wet bulge
    /** Fired ceramic plates. The clean side of the city. */
    SHELL(1, 0, 0, 0, 0, 0, .9f, .25f, .25f, 0),
    /** The same, coming apart round what is behind it. */
    SPLIT(.62f, .42f, 0, 0, 0, 0, 1, .6f, .35f, .35f),
    /** Muscle and bark. */
    GROWTH(0, 1, 0, 0, 0, 0, 1.05f, .75f, .45f, 1),
    /** Where the big vessels run. */
    VESSEL(0, 1, 0, 0, 0, .12f, 1.5f, 1.4f, .8f, 1),
    GROUND(0, 0, 1, 0, 0, 0, 0, .04f, .1f, 0),
    /** Ground with traces laid in it: the way people used to go. */
    PATH(.30f, 0, .85f, 0, .10f, 0, 0, .35f, .15f, 0),
    /** Ground that moss is taking back. */
    OVERGROWN(0, 0, .62f, .50f, 0, 0, 0, .06f, .1f, 0),
    MOSS(0, 0, 0, 1, 0, 0, 0, .04f, .05f, .25f),
    METAL(0, 0, 0, 0, 1, 0, 0, .35f, .5f, 0),
    /** Thin enough to see the light behind it. */
    MEMBRANE(0, 0, 0, 0, 0, 1, 1.8f, .5f, 1, .3f),
    /** Plates laid as floor. */
    DECK(1, 0, 0, 0, .1f, 0, 0, .5f, .2f, 0),
    ROOT_FLOOR(0, .75f, 0, .45f, 0, 0, 0, .8f, .3f, .25f);

    /** How much of each of the six skins shows. */
    public final float[] skins;
    /** How far it moves as the city breathes, how strongly its veins show, how much it shines and how lumpy it is. */
    public final float flex, vein, wet, bulge;

    Flesh(float plate, float growth, float ground, float soft, float metal, float skin, float flex, float vein, float wet, float bulge) {
        skins = new float[]{plate, growth, ground, soft, metal, skin};
        this.flex = flex;
        this.vein = vein;
        this.wet = wet;
        this.bulge = bulge;
    }

    private static final Flesh[] ALL = values();

    public static Flesh of(int i) {
        return ALL[i < 0 || i >= ALL.length ? 0 : i];
    }
}
