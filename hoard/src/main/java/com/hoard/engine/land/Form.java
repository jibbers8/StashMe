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
