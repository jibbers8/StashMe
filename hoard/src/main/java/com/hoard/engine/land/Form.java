package com.hoard.engine.land;

/** The shape something has within its cell: boxes in eighths of a block. What is drawn and what stops people are the same boxes. */
public enum Form {
    FULL(0, 0, 0, 8, 8, 8),
    SLAB(0, 0, 0, 8, 4, 8),
    SLAB_TOP(0, 4, 0, 8, 8, 8),
    LAYER1(0, 0, 0, 8, 1, 8), LAYER2(0, 0, 0, 8, 2, 8), LAYER3(0, 0, 0, 8, 3, 8),
    LAYER5(0, 0, 0, 8, 5, 8), LAYER6(0, 0, 0, 8, 6, 8), LAYER7(0, 0, 0, 8, 7, 8),
    /** Stairs are named for the side the high half is on. */
    STAIR_N(0, 0, 0, 8, 4, 8, 0, 4, 0, 8, 8, 4), STAIR_E(0, 0, 0, 8, 4, 8, 4, 4, 0, 8, 8, 8),
    STAIR_S(0, 0, 0, 8, 4, 8, 0, 4, 4, 8, 8, 8), STAIR_W(0, 0, 0, 8, 4, 8, 0, 4, 0, 4, 8, 8),
    /** The same, hanging: the wide half is on top. */
    OVER_N(0, 4, 0, 8, 8, 8, 0, 0, 0, 8, 4, 4), OVER_E(0, 4, 0, 8, 8, 8, 4, 0, 0, 8, 4, 8),
    OVER_S(0, 4, 0, 8, 8, 8, 0, 0, 4, 8, 4, 8), OVER_W(0, 4, 0, 8, 8, 8, 0, 0, 0, 4, 4, 8),
    POST(3, 0, 3, 5, 8, 5), PILLAR(2, 0, 2, 6, 8, 6), THICK(1, 0, 1, 7, 8, 7),
    BEAM_X(0, 2, 2, 8, 6, 6), BEAM_Z(2, 2, 0, 6, 6, 8),
    /** Upright slabs, named for the side they are against. */
    WALL_N(0, 0, 0, 8, 8, 4), WALL_E(4, 0, 0, 8, 8, 8), WALL_S(0, 0, 4, 8, 8, 8), WALL_W(0, 0, 0, 4, 8, 8),
    PANE_X(0, 0, 3, 8, 8, 5), PANE_Z(3, 0, 0, 5, 8, 8),
    RAIL_X(0, 1, 3, 8, 3, 5, 0, 5, 3, 8, 7, 5, 3, 0, 3, 5, 8, 5), RAIL_Z(3, 1, 0, 5, 3, 8, 3, 5, 0, 5, 7, 8, 3, 0, 3, 5, 8, 5),
    ;

    /** Six numbers a box: x0 y0 z0 x1 y1 z1. */
    public final int[] boxes;
    private static final Form[] ALL = values();

    Form(int... boxes) {
        this.boxes = boxes;
    }

    public static Form of(int cell) {
        return ALL[cell >> 8 & 255];
    }

    /** A layer this many eighths deep, 1 to 8. */
    public static Form layer(int eighths) {
        switch (eighths) {
            case 1: return LAYER1;
            case 2: return LAYER2;
            case 3: return LAYER3;
            case 4: return SLAB;
            case 5: return LAYER5;
            case 6: return LAYER6;
            case 7: return LAYER7;
            default: return FULL;
        }
    }
}
