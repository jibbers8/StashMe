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

    // ---- for buildings and what is in them
    /** Where two roofs or two flights meet: a quarter on top, or all but a quarter. Named for the corner the top is in. */
    CORNER_NE(0, 0, 0, 8, 4, 8, 4, 4, 0, 8, 8, 4), CORNER_SE(0, 0, 0, 8, 4, 8, 4, 4, 4, 8, 8, 8),
    CORNER_SW(0, 0, 0, 8, 4, 8, 0, 4, 4, 4, 8, 8), CORNER_NW(0, 0, 0, 8, 4, 8, 0, 4, 0, 4, 8, 4),
    INNER_NE(0, 0, 0, 8, 4, 8, 0, 4, 0, 8, 8, 4, 4, 4, 4, 8, 8, 8), INNER_SE(0, 0, 0, 8, 4, 8, 0, 4, 4, 8, 8, 8, 4, 4, 0, 8, 8, 4),
    INNER_SW(0, 0, 0, 8, 4, 8, 0, 4, 4, 8, 8, 8, 0, 4, 0, 4, 8, 4), INNER_NW(0, 0, 0, 8, 4, 8, 0, 4, 0, 8, 8, 4, 0, 4, 4, 4, 8, 8),
    /** An eighth thick, hung on the side it is named for: ladders, shutters, door leaves, banners. */
    FLAT_N(0, 0, 0, 8, 8, 1), FLAT_E(7, 0, 0, 8, 8, 8), FLAT_S(0, 0, 7, 8, 8, 8), FLAT_W(0, 0, 0, 1, 8, 8),
    /** A wall with a slit to shoot through, running along x or z. */
    SLIT_X(0, 0, 0, 3, 8, 8, 5, 0, 0, 8, 8, 8), SLIT_Z(0, 0, 0, 8, 8, 3, 0, 0, 5, 8, 8, 8),
    /** Six candles. Each stands where the tile "candle" has a flame at its height, on every side. */
    CANDLES(3, 0, 4, 4, 7, 5, 1, 0, 1, 2, 3, 2, 6, 0, 6, 7, 3, 7, 5, 0, 2, 6, 5, 3, 2, 0, 5, 3, 5, 6, 6, 0, 1, 7, 3, 2),
    LAMP(2, 0, 2, 6, 6, 6, 3, 6, 3, 5, 7, 5), LAMP_HUNG(2, 0, 2, 6, 6, 6, 3, 6, 3, 5, 8, 5),
    /** On a wall, leaning out of a bracket. */
    TORCH_N(3, 1, 0, 5, 8, 2), TORCH_E(6, 1, 3, 8, 8, 5), TORCH_S(3, 1, 6, 5, 8, 8), TORCH_W(0, 1, 3, 2, 8, 5),
    ROD(3, 0, 3, 4, 8, 4), ROD_X(0, 6, 3, 8, 7, 4), ROD_Z(3, 6, 0, 4, 7, 8),
    TABLE(0, 6, 0, 8, 8, 8, 3, 0, 3, 5, 6, 5), STOOL(2, 3, 2, 6, 4, 6, 3, 0, 3, 5, 3, 5),
    BENCH_X(0, 3, 2, 8, 4, 6, 1, 0, 3, 2, 3, 5, 6, 0, 3, 7, 3, 5), BENCH_Z(2, 3, 0, 6, 4, 8, 3, 0, 1, 5, 3, 2, 3, 0, 6, 5, 3, 7),
    /** Chairs are named for the side their back is on. */
    CHAIR_N(1, 0, 1, 7, 4, 7, 1, 4, 1, 7, 8, 2), CHAIR_E(1, 0, 1, 7, 4, 7, 6, 4, 1, 7, 8, 7),
    CHAIR_S(1, 0, 1, 7, 4, 7, 1, 4, 6, 7, 8, 7), CHAIR_W(1, 0, 1, 7, 4, 7, 1, 4, 1, 2, 8, 7),
    LOW(1, 0, 1, 7, 5, 7), POT(2, 0, 2, 6, 5, 6), RING(0, 7, 0, 8, 8, 1, 0, 7, 7, 8, 8, 8, 0, 7, 1, 1, 8, 7, 7, 7, 1, 8, 8, 7),
    SHELF_N(0, 5, 0, 8, 6, 4), SHELF_E(4, 5, 0, 8, 6, 8), SHELF_S(0, 5, 4, 8, 6, 8), SHELF_W(0, 5, 0, 4, 6, 8),
    ANVIL_X(1, 0, 2, 7, 2, 6, 3, 2, 3, 5, 4, 5, 0, 4, 2, 8, 8, 6), ANVIL_Z(2, 0, 1, 6, 2, 7, 3, 2, 3, 5, 4, 5, 2, 4, 0, 6, 8, 8),
    GRAVE_X(1, 0, 3, 7, 7, 5), GRAVE_Z(3, 0, 1, 5, 7, 7),
    CAULDRON(1, 1, 1, 7, 2, 7, 1, 2, 1, 7, 6, 2, 1, 2, 6, 7, 6, 7, 1, 2, 2, 2, 6, 6, 6, 2, 2, 7, 6, 6),
    /** A floor with sides: boats, carts, troughs, beds. Named for the sides it has. */
    TRAY_N(0, 0, 0, 8, 1, 8, 0, 1, 0, 8, 5, 1), TRAY_E(0, 0, 0, 8, 1, 8, 7, 1, 0, 8, 5, 8), TRAY_S(0, 0, 0, 8, 1, 8, 0, 1, 7, 8, 5, 8), TRAY_W(0, 0, 0, 8, 1, 8, 0, 1, 0, 1, 5, 8),
    TRAY_NE(0, 0, 0, 8, 1, 8, 0, 1, 0, 8, 5, 1, 7, 1, 1, 8, 5, 8), TRAY_SE(0, 0, 0, 8, 1, 8, 0, 1, 7, 8, 5, 8, 7, 1, 0, 8, 5, 7),
    TRAY_SW(0, 0, 0, 8, 1, 8, 0, 1, 7, 8, 5, 8, 0, 1, 0, 1, 5, 7), TRAY_NW(0, 0, 0, 8, 1, 8, 0, 1, 0, 8, 5, 1, 0, 1, 1, 1, 5, 8),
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

    private static final Form[][] TURNED = new Form[4][ALL.length];

    static {
        for (Form f : ALL) {
            Form g = f;
            for (int t = 0; t < 4; t++) {
                TURNED[t][f.ordinal()] = g;
                g = quarter(g);
            }
        }
    }

    /** By name: anything that has a side to it says so at the end. */
    private static Form quarter(Form f) {
        String n = f.name();
        int k = n.lastIndexOf('_');
        String[] from = {"N", "E", "S", "W", "NE", "SE", "SW", "NW", "X", "Z"}, to = {"E", "S", "W", "N", "SE", "SW", "NW", "NE", "Z", "X"};
        for (int i = 0; i < from.length; i++) if (n.substring(k + 1).equals(from[i])) return valueOf(n.substring(0, k + 1) + to[i]);
        return f;
    }

    /** The same shape turned this many quarters clockwise, seen from above: north becomes east. */
    public Form turned(int quarters) {
        return TURNED[quarters & 3][ordinal()];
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
