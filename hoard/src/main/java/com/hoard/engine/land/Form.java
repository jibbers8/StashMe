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
    /** A church pew, which goes on into the next. Named, like a chair, for the side its back is on. */
    PEW_N(0, 3, 1, 8, 4, 7, 0, 0, 1, 8, 8, 2, 1, 0, 2, 2, 3, 6, 6, 0, 2, 7, 3, 6), PEW_E(1, 3, 0, 7, 4, 8, 6, 0, 0, 7, 8, 8, 2, 0, 1, 6, 3, 2, 2, 0, 6, 6, 3, 7),
    PEW_S(0, 3, 1, 8, 4, 7, 0, 0, 6, 8, 8, 7, 1, 0, 2, 2, 3, 6, 6, 0, 2, 7, 3, 6), PEW_W(1, 3, 0, 7, 4, 8, 1, 0, 0, 2, 8, 8, 2, 0, 1, 6, 3, 2, 2, 0, 6, 6, 3, 7),
    LOW(1, 0, 1, 7, 5, 7), POT(2, 0, 2, 6, 5, 6), RING(0, 7, 0, 8, 8, 1, 0, 7, 7, 8, 8, 8, 0, 7, 1, 1, 8, 7, 7, 7, 1, 8, 8, 7),
    SHELF_N(0, 5, 0, 8, 6, 4), SHELF_E(4, 5, 0, 8, 6, 8), SHELF_S(0, 5, 4, 8, 6, 8), SHELF_W(0, 5, 0, 4, 6, 8),
    ANVIL_X(1, 0, 2, 7, 2, 6, 3, 2, 3, 5, 4, 5, 0, 4, 2, 8, 8, 6), ANVIL_Z(2, 0, 1, 6, 2, 7, 3, 2, 3, 5, 4, 5, 2, 4, 0, 6, 8, 8),
    GRAVE_X(1, 0, 3, 7, 7, 5), GRAVE_Z(3, 0, 1, 5, 7, 7),
    CAULDRON(1, 1, 1, 7, 2, 7, 1, 2, 1, 7, 6, 2, 1, 2, 6, 7, 6, 7, 1, 2, 2, 2, 6, 6, 6, 2, 2, 7, 6, 6),
    /** A floor with sides: boats, carts, troughs, beds. Named for the sides it has. */
    TRAY_N(0, 0, 0, 8, 1, 8, 0, 1, 0, 8, 5, 1), TRAY_E(0, 0, 0, 8, 1, 8, 7, 1, 0, 8, 5, 8), TRAY_S(0, 0, 0, 8, 1, 8, 0, 1, 7, 8, 5, 8), TRAY_W(0, 0, 0, 8, 1, 8, 0, 1, 0, 1, 5, 8),
    TRAY_NE(0, 0, 0, 8, 1, 8, 0, 1, 0, 8, 5, 1, 7, 1, 1, 8, 5, 8), TRAY_SE(0, 0, 0, 8, 1, 8, 0, 1, 7, 8, 5, 8, 7, 1, 0, 8, 5, 7),
    TRAY_SW(0, 0, 0, 8, 1, 8, 0, 1, 7, 8, 5, 8, 0, 1, 0, 1, 5, 7), TRAY_NW(0, 0, 0, 8, 1, 8, 0, 1, 0, 8, 5, 1, 0, 1, 1, 1, 5, 8),
    /** A cart wheel two blocks across, in quarters: low and left, low and right, high and left, high and right; standing along x, or along z. */
    /** What stands on tables: a plate with its cup and knife, a cup alone, a jug. And a pair of boots, which does not. */
    PLACE(1, 0, 2, 5, 1, 6, 6, 0, 1, 7, 2, 2, 6, 0, 3, 7, 1, 6), CUP(3, 0, 3, 5, 2, 5), JUG(3, 0, 3, 6, 4, 6, 4, 4, 4, 5, 6, 5, 6, 2, 4, 7, 4, 5),
    BOOTS(1, 0, 1, 3, 5, 4, 1, 0, 4, 3, 2, 6, 5, 0, 2, 7, 5, 5, 5, 0, 5, 7, 2, 7),
    QUARTER_X0(0, 5, 3, 2, 8, 5, 1, 3, 3, 3, 5, 5, 2, 1, 3, 5, 3, 5, 4, 0, 3, 8, 2, 5, 6, 6, 2, 8, 8, 6, 2, 7, 3, 6, 8, 5, 7, 2, 3, 8, 6, 5, 3, 3, 3, 4, 5, 5, 4, 4, 3, 5, 5, 5, 5, 5, 3, 6, 6, 5),
    QUARTER_X1(6, 5, 3, 8, 8, 5, 5, 3, 3, 7, 5, 5, 3, 1, 3, 6, 3, 5, 0, 0, 3, 4, 2, 5, 0, 6, 2, 2, 8, 6, 2, 7, 3, 6, 8, 5, 0, 2, 3, 1, 6, 5, 4, 3, 3, 5, 5, 5, 3, 4, 3, 4, 5, 5, 2, 5, 3, 3, 6, 5),
    QUARTER_X2(0, 0, 3, 2, 3, 5, 1, 3, 3, 3, 5, 5, 2, 5, 3, 5, 7, 5, 4, 6, 3, 8, 8, 5, 6, 0, 2, 8, 2, 6, 2, 0, 3, 6, 1, 5, 7, 2, 3, 8, 6, 5, 3, 3, 3, 4, 5, 5, 4, 3, 3, 5, 4, 5, 5, 2, 3, 6, 3, 5),
    QUARTER_X3(6, 0, 3, 8, 3, 5, 5, 3, 3, 7, 5, 5, 3, 5, 3, 6, 7, 5, 0, 6, 3, 4, 8, 5, 0, 0, 2, 2, 2, 6, 2, 0, 3, 6, 1, 5, 0, 2, 3, 1, 6, 5, 4, 3, 3, 5, 5, 5, 3, 3, 3, 4, 4, 5, 2, 2, 3, 3, 3, 5),
    QUARTER_Z0(3, 5, 0, 5, 8, 2, 3, 3, 1, 5, 5, 3, 3, 1, 2, 5, 3, 5, 3, 0, 4, 5, 2, 8, 2, 6, 6, 6, 8, 8, 3, 7, 2, 5, 8, 6, 3, 2, 7, 5, 6, 8, 3, 3, 3, 5, 5, 4, 3, 4, 4, 5, 5, 5, 3, 5, 5, 5, 6, 6),
    QUARTER_Z1(3, 5, 6, 5, 8, 8, 3, 3, 5, 5, 5, 7, 3, 1, 3, 5, 3, 6, 3, 0, 0, 5, 2, 4, 2, 6, 0, 6, 8, 2, 3, 7, 2, 5, 8, 6, 3, 2, 0, 5, 6, 1, 3, 3, 4, 5, 5, 5, 3, 4, 3, 5, 5, 4, 3, 5, 2, 5, 6, 3),
    QUARTER_Z2(3, 0, 0, 5, 3, 2, 3, 3, 1, 5, 5, 3, 3, 5, 2, 5, 7, 5, 3, 6, 4, 5, 8, 8, 2, 0, 6, 6, 2, 8, 3, 0, 2, 5, 1, 6, 3, 2, 7, 5, 6, 8, 3, 3, 3, 5, 5, 4, 3, 3, 4, 5, 4, 5, 3, 2, 5, 5, 3, 6),
    QUARTER_Z3(3, 0, 6, 5, 3, 8, 3, 3, 5, 5, 5, 7, 3, 5, 3, 5, 7, 6, 3, 6, 0, 5, 8, 4, 2, 0, 0, 6, 2, 2, 3, 0, 2, 5, 1, 6, 3, 2, 0, 5, 6, 1, 3, 3, 4, 5, 5, 5, 3, 3, 3, 5, 4, 4, 3, 2, 2, 5, 3, 3),
    /** Branches 4 and 8 pixels thick, with an arm to each side in the number: 1 up, 2 down, 4 north, 8 south, 16 west, 32 east. */
        TWIG0(0, 1), TWIG1(1, 1), TWIG2(2, 1), TWIG3(3, 1), TWIG4(4, 1), TWIG5(5, 1), TWIG6(6, 1), TWIG7(7, 1), TWIG8(8, 1), TWIG9(9, 1), TWIG10(10,
    1), TWIG11(11, 1), TWIG12(12, 1), TWIG13(13, 1), TWIG14(14, 1), TWIG15(15, 1), TWIG16(16, 1), TWIG17(17, 1), TWIG18(18, 1), TWIG19(19, 1),
    TWIG20(20, 1), TWIG21(21, 1), TWIG22(22, 1), TWIG23(23, 1), TWIG24(24, 1), TWIG25(25, 1), TWIG26(26, 1), TWIG27(27, 1), TWIG28(28, 1), TWIG29(29,
    1), TWIG30(30, 1), TWIG31(31, 1), TWIG32(32, 1), TWIG33(33, 1), TWIG34(34, 1), TWIG35(35, 1), TWIG36(36, 1), TWIG37(37, 1), TWIG38(38, 1),
    TWIG39(39, 1), TWIG40(40, 1), TWIG41(41, 1), TWIG42(42, 1), TWIG43(43, 1), TWIG44(44, 1), TWIG45(45, 1), TWIG46(46, 1), TWIG47(47, 1), TWIG48(48,
    1), TWIG49(49, 1), TWIG50(50, 1), TWIG51(51, 1), TWIG52(52, 1), TWIG53(53, 1), TWIG54(54, 1), TWIG55(55, 1), TWIG56(56, 1), TWIG57(57, 1),
    TWIG58(58, 1), TWIG59(59, 1), TWIG60(60, 1), TWIG61(61, 1), TWIG62(62, 1), TWIG63(63, 1),
        LIMB0(0, 2), LIMB1(1, 2), LIMB2(2, 2), LIMB3(3, 2), LIMB4(4, 2), LIMB5(5, 2), LIMB6(6, 2), LIMB7(7, 2), LIMB8(8, 2), LIMB9(9, 2), LIMB10(10,
    2), LIMB11(11, 2), LIMB12(12, 2), LIMB13(13, 2), LIMB14(14, 2), LIMB15(15, 2), LIMB16(16, 2), LIMB17(17, 2), LIMB18(18, 2), LIMB19(19, 2),
    LIMB20(20, 2), LIMB21(21, 2), LIMB22(22, 2), LIMB23(23, 2), LIMB24(24, 2), LIMB25(25, 2), LIMB26(26, 2), LIMB27(27, 2), LIMB28(28, 2), LIMB29(29,
    2), LIMB30(30, 2), LIMB31(31, 2), LIMB32(32, 2), LIMB33(33, 2), LIMB34(34, 2), LIMB35(35, 2), LIMB36(36, 2), LIMB37(37, 2), LIMB38(38, 2),
    LIMB39(39, 2), LIMB40(40, 2), LIMB41(41, 2), LIMB42(42, 2), LIMB43(43, 2), LIMB44(44, 2), LIMB45(45, 2), LIMB46(46, 2), LIMB47(47, 2), LIMB48(48,
    2), LIMB49(49, 2), LIMB50(50, 2), LIMB51(51, 2), LIMB52(52, 2), LIMB53(53, 2), LIMB54(54, 2), LIMB55(55, 2), LIMB56(56, 2), LIMB57(57, 2),
    LIMB58(58, 2), LIMB59(59, 2), LIMB60(60, 2), LIMB61(61, 2), LIMB62(62, 2), LIMB63(63, 2),
    ;

    /** Six numbers a box: x0 y0 z0 x1 y1 z1. */
    public final int[] boxes;
    private static final Form[] ALL = values();

    Form(int... boxes) {
        this.boxes = boxes;
    }

    /** Branches. An arm that goes straight through is one long box, so that there are no seams in it. */
    Form(int arms, int half) {
        this(branch(arms, half));
    }

    private static int[] branch(int arms, int half) {
        int a = 4 - half, b = 4 + half;
        java.util.List<int[]> l = new java.util.ArrayList<int[]>();
        if ((arms & 3) != 0 || arms == 0) l.add(new int[]{a, (arms & 2) != 0 ? 0 : a, a, b, (arms & 1) != 0 ? 8 : b, b});
        if ((arms & 12) != 0) l.add(new int[]{a, a, (arms & 4) != 0 ? 0 : a, b, b, (arms & 8) != 0 ? 8 : b});
        if ((arms & 48) != 0) l.add(new int[]{(arms & 16) != 0 ? 0 : a, a, a, (arms & 32) != 0 ? 8 : b, b, b});
        int[] out = new int[l.size() * 6];
        for (int i = 0; i < out.length; i++) out[i] = l.get(i / 6)[i % 6];
        return out;
    }

    public static Form twig(int arms) {
        return ALL[TWIG0.ordinal() + arms];
    }

    public static Form limb(int arms) {
        return ALL[LIMB0.ordinal() + arms];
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
