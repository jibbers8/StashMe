package com.hoard.engine.land;

/**
 * Everything the country is made of. A cell of land is one of these in one {@link Form}. Order does not matter to anything that is
 * saved, because the land is baked by the same build that reads it, but there can be no more than 256.
 */
public enum Vox {
    AIR(skin(Look.NONE)),
    WATER(skin(Look.WATER, "water")),
    /** Stops people and is not seen. For the feet of props and the edges of the world. */
    BARRIER(skin(Look.NONE).solid()),

    GRASS(skin(Look.SOLID, "grass_top", "grass_side", "dirt").spring("grass_spring_top", "grass_spring_side", null)),
    DIRT(skin(Look.SOLID, "dirt")),
    PATH(skin(Look.SOLID, "path_top", "dirt", "dirt")),
    STONE(skin(Look.SOLID, "stone")),
    CLIFF(skin(Look.SOLID, "cliff")),
    SAND(skin(Look.SOLID, "sand")),
    SNOW(skin(Look.SOLID, "snow")),
    COBBLE(skin(Look.SOLID, "cobble")),
    BRICK(skin(Look.SOLID, "brick")),
    PLANK(skin(Look.SOLID, "plank")),
    ROOF(skin(Look.SOLID, "roof")),
    OAK_WOOD(skin(Look.SOLID, "oak_top", "oak_bark", "oak_top")),
    OAK_LEAF(skin(Look.LEAF, "leaf_rust").spring("leaf_spring").sway(1)),
    TALL_GRASS(skin(Look.PLANT, "tall_grass").spring("tall_grass_spring").sway(1)),
    LANTERN(skin(Look.SOLID, "lantern_top", "lantern", "lantern_top").glow(15, 10, 5)),

    // ---- what people build with. Stone comes in fours: two ways of coursing it, cracked, and mossy
    HEW(skin(Look.SOLID, "hew")), HEW_B(skin(Look.SOLID, "hew_b")), HEW_CRACK(skin(Look.SOLID, "hew_crack")), HEW_MOSS(skin(Look.SOLID, "hew_trim", "hew_moss", "hew")), HEW_TRIM(skin(Look.SOLID, "hew_trim")),
    PALE(skin(Look.SOLID, "pale")), PALE_B(skin(Look.SOLID, "pale_b")), PALE_CRACK(skin(Look.SOLID, "pale_crack")), PALE_MOSS(skin(Look.SOLID, "pale_trim", "pale_moss", "pale")), PALE_TRIM(skin(Look.SOLID, "pale_trim")),
    FORGE(skin(Look.SOLID, "forge")), FORGE_B(skin(Look.SOLID, "forge_b")), FORGE_CRACK(skin(Look.SOLID, "forge_crack")), FORGE_ASH(skin(Look.SOLID, "forge_trim", "forge_moss", "forge")), FORGE_TRIM(skin(Look.SOLID, "forge_trim")),
    RUBBLE(skin(Look.SOLID, "rubble")), RUBBLE_B(skin(Look.SOLID, "rubble_b")), RUBBLE_MOSS(skin(Look.SOLID, "rubble", "rubble_moss", "rubble")),
    FLAG(skin(Look.SOLID, "flag")), FLAG_B(skin(Look.SOLID, "flag_b")), CHECKER(skin(Look.SOLID, "checker")), CHALK(skin(Look.SOLID, "chalk", "flag", "flag")),
    TOMB(skin(Look.SOLID, "tomb")), TOMB_MARK(skin(Look.SOLID, "tomb", "tomb_mark", "tomb")), MENHIR(skin(Look.SOLID, "menhir")), MENHIR_B(skin(Look.SOLID, "menhir_b")), RUNE(skin(Look.SOLID, "menhir", "rune", "menhir").glow(3, 7, 9)),
    LIME(skin(Look.SOLID, "lime")), LIME_WORN(skin(Look.SOLID, "lime", "lime_worn", "lime")), OCHRE(skin(Look.SOLID, "ochre")), OCHRE_WORN(skin(Look.SOLID, "ochre", "ochre_worn", "ochre")),
    ROSE(skin(Look.SOLID, "rose")), ROSE_WORN(skin(Look.SOLID, "rose", "rose_worn", "rose")), SAGE(skin(Look.SOLID, "sage")), SAGE_WORN(skin(Look.SOLID, "sage", "sage_worn", "sage")),
    PLANK_OLD(skin(Look.SOLID, "plank_old")), PLANK_DARK(skin(Look.SOLID, "plank_dark")), BOARD(skin(Look.SOLID, "plank", "board", "plank")), BOARD_OLD(skin(Look.SOLID, "plank_old", "board_old", "plank_old")),
    /** A beam standing up, and one lying down. */
    TIMBER(skin(Look.SOLID, "timber_top", "timber", "timber_top")), TIMBER_LIE(skin(Look.SOLID, "timber_lie")),
    ROOF_B(skin(Look.SOLID, "roof_b")), ROOF_MOSS(skin(Look.SOLID, "roof_moss")), SLATE(skin(Look.SOLID, "slate")), SLATE_B(skin(Look.SOLID, "slate_b")), SLATE_MOSS(skin(Look.SOLID, "slate_moss")),
    SHINGLE(skin(Look.SOLID, "shingle")), SHINGLE_B(skin(Look.SOLID, "shingle_b")), THATCH(skin(Look.SOLID, "thatch", "thatch", "thatch_end")), THATCH_MOSS(skin(Look.SOLID, "thatch_moss", "thatch_moss", "thatch_end")),
    PANE_LIT(skin(Look.SOLID, "pane_lit").glow(10, 6, 2)), PANE_DARK(skin(Look.SOLID, "pane_dark")),
    STAIN_RED(skin(Look.SOLID, "stain_red").glow(7, 2, 1)), STAIN_BLUE(skin(Look.SOLID, "stain_blue").glow(2, 3, 7)), STAIN_GOLD(skin(Look.SOLID, "stain_gold").glow(8, 5, 2)), STAIN_GREEN(skin(Look.SOLID, "stain_green").glow(2, 5, 3)),
    IRON(skin(Look.SOLID, "iron")), IRON_COLD(skin(Look.SOLID, "iron_cold")), BRASS(skin(Look.SOLID, "brass")), SLAG(skin(Look.SOLID, "slag")), COAL(skin(Look.SOLID, "coal")), EMBERS(skin(Look.SOLID, "embers").glow(14, 7, 2)),
    CANDLES(skin(Look.SOLID, "candle_top", "candle", "wax").glow(11, 7, 3).soft()), WAX(skin(Look.SOLID, "wax")), TORCH(skin(Look.SOLID, "torch").glow(14, 8, 3).soft()),
    BARREL(skin(Look.SOLID, "barrel_top", "barrel", "barrel_top")), CRATE(skin(Look.SOLID, "crate")), SACK(skin(Look.SOLID, "sack")), BOOKS(skin(Look.SOLID, "plank_dark", "books", "plank_dark")), JARS(skin(Look.SOLID, "plank_dark", "jars", "plank_dark")),
    LOAVES(skin(Look.SOLID, "plank_dark", "loaves", "plank_dark")), HAY(skin(Look.SOLID, "hay")), SOIL(skin(Look.SOLID, "soil", "dirt", "dirt")), CHART(skin(Look.SOLID, "chart", "plank_dark", "plank_dark")),
    CLOTH_RED(skin(Look.SOLID, "cloth_red")), CLOTH_BLUE(skin(Look.SOLID, "cloth_blue")), CLOTH_GREEN(skin(Look.SOLID, "cloth_green")), CLOTH_CREAM(skin(Look.SOLID, "cloth_cream")),
    AWNING_RED(skin(Look.SOLID, "awning_red")), AWNING_BLUE(skin(Look.SOLID, "awning_blue")), RUG(skin(Look.SOLID, "rug", "cloth_red", "cloth_red")), LEATHER(skin(Look.SOLID, "leather")), ROPE(skin(Look.SOLID, "rope").soft()),
    BONE(skin(Look.SOLID, "bone")), BONES(skin(Look.SOLID, "bone_heap")), BLOSSOM(skin(Look.SOLID, "blossom")),
    // Flat things cut out of their tile, for the FLAT forms. They do not move and must not be made bushy: sway is 0, or little for cloth
    BARS(skin(Look.LEAF, "bars").solid()), LADDER(skin(Look.LEAF, "ladder").solid()), IVY(skin(Look.LEAF, "ivy")), NET(skin(Look.LEAF, "net")), CHAIN(skin(Look.LEAF, "chain")), WHEEL(skin(Look.LEAF, "wheel").solid()),
    BANNER_TOP(skin(Look.LEAF, "banner_top")), BANNER_MID(skin(Look.LEAF, "banner_mid")), BANNER_END(skin(Look.LEAF, "banner_end")),
    LINEN(skin(Look.LEAF, "linen").sway(.35f)), LINEN_BLUE(skin(Look.LEAF, "linen_blue").sway(.35f)), LINEN_RED(skin(Look.LEAF, "linen_red").sway(.35f)),
    CABBAGE(skin(Look.PLANT, "cabbage")), WHEAT(skin(Look.PLANT, "wheat").sway(.8f)), HERBS(skin(Look.PLANT, "herbs").sway(.5f)),
    ;

    public enum Look {
        /** Nothing to draw. */
        NONE,
        /** Hides what is behind it. */
        SOLID,
        /** Cut out, seen through, moves in the wind. Does not stop anybody. */
        LEAF,
        /** Two crossed cards. */
        PLANT,
        WATER
    }

    public final Look look;
    public final String top, side, bottom, springTop, springSide, springBottom;
    /** How far the wind moves it, 0 to 1. */
    public final float sway;
    /** Light it gives off, 0 to 15 each. */
    public final int red, green, blue;
    /** Whether anybody can stand on it. */
    public final boolean solid;

    private static final Vox[] ALL = values();

    Vox(Skin s) {
        look = s.look;
        top = s.top;
        side = s.side;
        bottom = s.bottom;
        springTop = s.springTop == null ? top : s.springTop;
        springSide = s.springSide == null ? side : s.springSide;
        springBottom = s.springBottom == null ? bottom : s.springBottom;
        sway = s.sway;
        red = s.r;
        green = s.g;
        blue = s.b;
        solid = s.solid;
    }

    public static Vox of(int cell) {
        return ALL[cell & 255];
    }

    /** This, as a full cube. */
    public int cell() {
        return ordinal();
    }

    public int cell(Form f) {
        return ordinal() | f.ordinal() << 8;
    }

    /** Hides everything behind it when it fills its cell. */
    public boolean opaque() {
        return look == Look.SOLID;
    }

    private static Skin skin(Look look, String... tiles) {
        Skin s = new Skin();
        s.look = look;
        s.solid = look == Look.SOLID;
        if (tiles.length > 0) {
            s.top = tiles[0];
            s.side = tiles.length > 1 ? tiles[1] : tiles[0];
            s.bottom = tiles.length > 2 ? tiles[2] : tiles[0];
        }
        return s;
    }

    static final class Skin {
        Look look;
        String top, side, bottom, springTop, springSide, springBottom;
        float sway;
        int r, g, b;
        boolean solid;

        /** What it turns into when Hawthorn's hoard goes home: one tile for all, or top, side, bottom. */
        Skin spring(String... tiles) {
            springTop = tiles[0];
            springSide = tiles.length > 1 ? tiles[1] : tiles[0];
            springBottom = tiles.length > 2 ? tiles[2] : tiles.length > 1 ? null : tiles[0];
            return this;
        }

        Skin sway(float much) {
            sway = much;
            return this;
        }

        Skin glow(int r, int g, int b) {
            this.r = r;
            this.g = g;
            this.b = b;
            return this;
        }

        Skin solid() {
            solid = true;
            return this;
        }

        /** Looks like something, but one walks through it. */
        Skin soft() {
            solid = false;
            return this;
        }
    }
}
