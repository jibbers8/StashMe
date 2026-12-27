package com.riftfall.core;

/**
 * Everything that stands, hangs or lies in a room. No Minecraft here, so that plans using it can be tested.
 * tools/riftart/furniture.py reads this list and draws a model for each entry, in the same order.
 */
public enum Furniture {
    // Church
    PEW(0, 10, 16, 8), PEW_FALLEN(0, 7, 16, 14), HYMN_BOARD(0), PEAL_BOARD(0),
    BELL_SHELF(0), BOOK_SHELF(0, 16, 16, 7), COATS(0), BOOTS(0),
    DESK(11, 13, 16, 12), STOOL(0), BENCH(0, 8, 16, 8), LADDER(0),
    BUCKET(0), SPADES(0), WREATH(0), UMBRELLAS(0),
    LETTERED_SHARD(0, 15, 14, 8), BANNER(0), COBWEB(0), ROOTS(0),
    REEDS(0), SILT(0), SCONCE(13), CANDLE_HOOP(14),
    CANDLESTICK(14), HEADSTONE(0, 15, 13, 5), HEADSTONE_LEANING(0, 12, 12, 6), TOMB(0, 13, 16, 14),
    BARREL(0, 15, 12, 12), ROPE_COIL(0), BELL_WHEEL(0), CLAPPER(0),
    // Foundry
    TONGS(0), PATTERN(0), INGOTS(0, 9, 14, 12), COKE(0),
    BELLOWS(0, 12, 14, 16), WORKBENCH(0, 13, 16, 13), FURNACE(15, 16, 16, 16), CRUCIBLE(13, 12, 12, 12),
    CHAIN(0), HOOK(0), NEST(0), SLATES(0),
    WINDOW(0, 16, 16, 4), WINDOW_HEAD(0, 16, 16, 4), NOTICE(0), WEIGHTS(0),
    /** The end of a bell rope, with its striped grip. Pull it. */
    SALLY(0), WEATHERCOCK(0, 16, 10, 10), SHAFT(0, 16, 10, 10), SHAFT_BASE(0, 16, 14, 14),
    SHAFT_CAP(0, 16, 14, 14), GEAR(0), HOUR_PLATE(0), COT(0, 8, 16, 16),
    LECTERN(8, 16, 10, 10), TROLLEY(0, 11, 14, 14), CORE_SHELF(0), TALLOW(14),
    PLATES(0), SCAFFOLD(0, 16, 16, 16), TALLYMAN(0, 16, 12, 12), CORBEL(0);

    /** Order of facings: north, east, south, west, as in {@link Room}. */
    public static final int PER_BLOCK = 4;

    public final int light;
    /** Collision, in sixteenths. Width runs across the front and depth away from it. A width of 0 can be walked through. */
    public final int height, width, depth;

    Furniture(int light) {
        this(light, 0, 0, 0);
    }

    Furniture(int light, int height, int width, int depth) {
        this.light = light;
        this.height = height;
        this.width = width;
        this.depth = depth;
    }

    public boolean solid() {
        return width > 0;
    }

    /** Things that hang on the wall behind them have their collision against it as well. */
    public boolean against() {
        return this == BOOK_SHELF || this == WINDOW || this == WINDOW_HEAD || this == DESK || this == WORKBENCH;
    }
}
