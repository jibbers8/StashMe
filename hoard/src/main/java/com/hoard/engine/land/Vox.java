package com.hoard.engine.land;

/**
 * Everything the country is made of. A cell of land is one of these in one {@link Form}. Order does not matter to anything that is
 * saved, because the land is baked by the same build that reads it, but there can be no more than 256.
 */
public enum Vox {
    AIR(skin(Look.NONE)),
    WATER(skin(Look.WATER, "water")),
    /** Water on its way down. */
    WATERFALL(skin(Look.WATER, "waterfall")),
    /** Stops people and is not seen. For the feet of props and the edges of the world. */
    BARRIER(skin(Look.NONE).solid()),

    // ---- the ground
    /** What grows in the Rustwood; the vale's; the marsh's; the heath's; the high pastures'; the downs'. */
    GRASS(skin(Look.SOLID, "grass_top", "grass_side", "dirt").spring("grass_spring_top", "grass_spring_side", null)),
    MEADOW(skin(Look.SOLID, "meadow_top", "meadow_side", "dirt").spring("meadow_spring_top", "meadow_spring_side", null)),
    SEDGE(skin(Look.SOLID, "sedge_top", "sedge_side", "mud")),
    HEATH(skin(Look.SOLID, "heath_top", "heath_side", "peat")),
    ALP(skin(Look.SOLID, "alp_top", "alp_side", "dirt")),
    DOWN(skin(Look.SOLID, "down_top", "down_side", "chalk")),
    /** Fallen leaves, deep enough to hide the ground: oak's and beech's. */
    LITTER(skin(Look.SOLID, "litter_top", "litter_side", "dirt").spring("litter_spring_top", "litter_spring_side", null)),
    COPPER(skin(Look.SOLID, "copper_top", "copper_side", "dirt").spring("litter_spring_top", "litter_spring_side", null)),
    NEEDLES(skin(Look.SOLID, "needles_top", "needles_side", "dirt")),
    MOSS(skin(Look.SOLID, "moss")),
    DIRT(skin(Look.SOLID, "dirt")),
    /** Earth held by roots, on banks. */
    ROOTS(skin(Look.SOLID, "dirt", "roots_side", "dirt")),
    MUD(skin(Look.SOLID, "mud")),
    PEAT(skin(Look.SOLID, "peat")),
    PATH(skin(Look.SOLID, "path_top", "path_side", "dirt")),
    /** Where wheels have gone. */
    RUT(skin(Look.SOLID, "rut_top", "path_side", "dirt")),
    GRAVEL(skin(Look.SOLID, "gravel")),
    SAND(skin(Look.SOLID, "sand")),
    SHINGLE(skin(Look.SOLID, "shingle")),
    SNOW(skin(Look.SOLID, "snow")),
    /** Ground with snow lying on it. */
    SNOWY(skin(Look.SOLID, "snow", "snowy_side", "dirt")),
    SNOWROCK(skin(Look.SOLID, "snow", "snowrock_side", "granite")),
    ICE(skin(Look.SOLID, "ice")),

    // ---- rock
    STONE(skin(Look.SOLID, "stone")),
    /** The same with moss on it. */
    MOSSTONE(skin(Look.SOLID, "mosstone_top", "mosstone", "stone")),
    /** The castle's rock. */
    CLIFF(skin(Look.SOLID, "cliff")),
    GRANITE(skin(Look.SOLID, "granite")),
    /** A bed of harder, darker rock that runs through the mountains. */
    SLATE(skin(Look.SOLID, "slate_top", "slate", "slate_top")),
    BASALT(skin(Look.SOLID, "basalt_top", "basalt", "basalt_top")),
    CHALK(skin(Look.SOLID, "chalk")),

    // ---- wood: with bark all round, and one with cut ends
    OAK_WOOD(skin(Look.SOLID, "oak_top", "oak_bark", "oak_top")),
    OAK_BARK(skin(Look.SOLID, "oak_bark")),
    OAK_MOSS(skin(Look.SOLID, "oak_moss_top", "oak_moss", "oak_bark")),
    /** Trunks lying down, east to west and north to south, with moss along the top. */
    FALLEN_X(skin(Look.SOLID, "fallen_x_top", "fallen_side", "fallen_side")),
    FALLEN_Z(skin(Look.SOLID, "fallen_z_top", "fallen_side", "fallen_side")),
    BEECH_BARK(skin(Look.SOLID, "beech_bark")),
    BIRCH_BARK(skin(Look.SOLID, "birch_bark")),
    PINE_BARK(skin(Look.SOLID, "pine_bark")),
    WILLOW_BARK(skin(Look.SOLID, "willow_bark")),
    APPLE_BARK(skin(Look.SOLID, "apple_bark")),
    /** Dead, with the bark gone. */
    DEAD_WOOD(skin(Look.SOLID, "dead_wood")),
    SORROW_BARK(skin(Look.SOLID, "sorrow_bark")),
    HEARTWOOD(skin(Look.SOLID, "heartwood", "heart_side", "heartwood")),

    // ---- leaves
    OAK_LEAF(skin(Look.LEAF, "leaf_rust").spring("leaf_spring").sway(1)),
    OAK_GOLD(skin(Look.LEAF, "leaf_gold").spring("leaf_spring").sway(1)),
    BEECH_LEAF(skin(Look.LEAF, "leaf_copper").spring("leaf_beech_spring").sway(1)),
    BIRCH_LEAF(skin(Look.LEAF, "leaf_birch").spring("leaf_birch_spring").sway(1)),
    RED_LEAF(skin(Look.LEAF, "leaf_red").spring("leaf_blossom").sway(1)),
    VALE_LEAF(skin(Look.LEAF, "leaf_vale").spring("leaf_spring").sway(1)),
    APPLE_LEAF(skin(Look.LEAF, "leaf_apple").spring("leaf_blossom").sway(1)),
    SORROW_LEAF(skin(Look.LEAF, "leaf_sorrow").spring("leaf_sorrow_spring").sway(1)),
    PINE_LEAF(skin(Look.LEAF, "leaf_pine").sway(.6f)),
    PINE_SNOW(skin(Look.LEAF, "leaf_pine_snow").sway(.4f)),
    COAST_LEAF(skin(Look.LEAF, "leaf_coast").sway(.8f)),
    /** Holly and yew: what stays dark in the wood when the rest has turned. */
    YEW_LEAF(skin(Look.LEAF, "leaf_yew").sway(.4f)),
    WILLOW_LEAF(skin(Look.LEAF, "leaf_willow").sway(1)),
    BUSH(skin(Look.LEAF, "leaf_bush").spring("leaf_spring").sway(.7f)),
    IVY(skin(Look.CLING, "ivy").sway(.3f)),
    MOSS_HANG(skin(Look.CLING, "moss_hang").sway(.2f)),
    FROST(skin(Look.CLING, "frost")),

    // ---- what grows
    TALL_GRASS(skin(Look.PLANT, "tall_grass").spring("tall_grass_spring").sway(1)),
    SHORT_GRASS(skin(Look.PLANT, "short_grass").spring("short_grass_spring").sway(.8f)),
    MEADOW_TALL(skin(Look.PLANT, "meadow_tall").spring("meadow_tall_spring").sway(1)),
    MEADOW_SHORT(skin(Look.PLANT, "meadow_short").spring("meadow_short_spring").sway(.8f)),
    /** Grass gone to seed, two cells high. */
    SEED_LOW(skin(Look.PLANT, "seed_low").spring("seed_low_spring").sway(.6f)),
    SEED_HIGH(skin(Look.PLANT, "seed_high").spring("seed_high_spring").sway(1)),
    FERN(skin(Look.PLANT, "fern").spring("fern_spring").sway(.8f)),
    BRACKEN(skin(Look.PLANT, "bracken").spring("fern_spring").sway(.8f)),
    BRAMBLE(skin(Look.PLANT, "bramble").spring("bramble_spring").sway(.4f)),
    SAPLING(skin(Look.PLANT, "sapling").spring("sapling_spring").sway(.7f)),
    HEATHER(skin(Look.PLANT, "heather").sway(.5f)),
    GORSE(skin(Look.PLANT, "gorse").sway(.4f)),
    THRIFT(skin(Look.PLANT, "thrift").sway(.6f)),
    MARRAM(skin(Look.PLANT, "marram").sway(1)),
    REED_LOW(skin(Look.PLANT, "reed_low").sway(.5f)),
    REED_HIGH(skin(Look.PLANT, "reed_high").sway(1)),
    CATTAIL(skin(Look.PLANT, "cattail").sway(.8f)),
    SEDGE_TUFT(skin(Look.PLANT, "sedge_tuft").sway(.9f)),
    GLOWCAP(skin(Look.PLANT, "glowcap").glow(2, 7, 7)),
    MUSHROOM(skin(Look.PLANT, "mushroom")),
    TOADSTOOL(skin(Look.PLANT, "toadstool")),
    DAISY(skin(Look.PLANT, "daisy").sway(.6f)),
    POPPY(skin(Look.PLANT, "poppy").sway(.7f)),
    BELLFLOWER(skin(Look.PLANT, "bellflower").sway(.7f)),
    FOXGLOVE_LOW(skin(Look.PLANT, "foxglove_low").sway(.4f)),
    FOXGLOVE_HIGH(skin(Look.PLANT, "foxglove_high").sway(.9f)),
    THISTLE(skin(Look.PLANT, "thistle").sway(.5f)),
    SNOW_GRASS(skin(Look.PLANT, "snow_grass").sway(.7f)),
    WILLOW_HANG(skin(Look.PLANT, "willow_hang").sway(1)),
    ICICLE(skin(Look.PLANT, "icicle")),
    LEAVES(skin(Look.FLAT, "leaves").spring("petals")),
    PETALS(skin(Look.FLAT, "petals")),
    LILY(skin(Look.FLAT, "lily")),
    PEBBLES(skin(Look.FLAT, "pebbles")),
    TWIGS(skin(Look.FLAT, "twigs")),
    CLOVER(skin(Look.FLAT, "clover")),

    COBBLE(skin(Look.SOLID, "cobble")), BRICK(skin(Look.SOLID, "brick")), PLANK(skin(Look.SOLID, "plank")), ROOF(skin(Look.SOLID, "roof")),
    LANTERN(skin(Look.SOLID, "lantern_top", "lantern", "lantern_top").glow(14, 11, 7)),
    // ---- what people build with. Stone comes in fours: two ways of coursing it, cracked, and mossy
    HEW(skin(Look.SOLID, "hew")), HEW_B(skin(Look.SOLID, "hew_b")), HEW_CRACK(skin(Look.SOLID, "hew_crack")), HEW_MOSS(skin(Look.SOLID, "hew_trim", "hew_moss", "hew")), HEW_TRIM(skin(Look.SOLID, "hew_trim")),
    PALE(skin(Look.SOLID, "pale")), PALE_B(skin(Look.SOLID, "pale_b")), PALE_CRACK(skin(Look.SOLID, "pale_crack")), PALE_MOSS(skin(Look.SOLID, "pale_trim", "pale_moss", "pale")), PALE_TRIM(skin(Look.SOLID, "pale_trim")),
    FORGE(skin(Look.SOLID, "forge")), FORGE_B(skin(Look.SOLID, "forge_b")), FORGE_CRACK(skin(Look.SOLID, "forge_crack")), FORGE_ASH(skin(Look.SOLID, "forge_trim", "forge_moss", "forge")), FORGE_TRIM(skin(Look.SOLID, "forge_trim")),
    RUBBLE(skin(Look.SOLID, "rubble")), RUBBLE_B(skin(Look.SOLID, "rubble_b")), RUBBLE_MOSS(skin(Look.SOLID, "rubble", "rubble_moss", "rubble")),
    FLAG(skin(Look.SOLID, "flag")), FLAG_B(skin(Look.SOLID, "flag_b")), CHECKER(skin(Look.SOLID, "checker")), SIGIL(skin(Look.SOLID, "sigil", "flag", "flag")),
    TOMB(skin(Look.SOLID, "tomb")), TOMB_MARK(skin(Look.SOLID, "tomb", "tomb_mark", "tomb")), MENHIR(skin(Look.SOLID, "menhir")), MENHIR_B(skin(Look.SOLID, "menhir_b")), RUNE(skin(Look.SOLID, "menhir", "rune", "menhir").glow(3, 7, 9)),
    LIME(skin(Look.SOLID, "lime")), LIME_WORN(skin(Look.SOLID, "lime", "lime_worn", "lime")), OCHRE(skin(Look.SOLID, "ochre")), OCHRE_WORN(skin(Look.SOLID, "ochre", "ochre_worn", "ochre")),
    ROSE(skin(Look.SOLID, "rose")), ROSE_WORN(skin(Look.SOLID, "rose", "rose_worn", "rose")), SAGE(skin(Look.SOLID, "sage")), SAGE_WORN(skin(Look.SOLID, "sage", "sage_worn", "sage")),
    PLANK_OLD(skin(Look.SOLID, "plank_old")), PLANK_DARK(skin(Look.SOLID, "plank_dark")), BOARD(skin(Look.SOLID, "plank", "board", "plank")), BOARD_OLD(skin(Look.SOLID, "plank_old", "board_old", "plank_old")),
    /** A beam standing up, and one lying down. */
    TIMBER(skin(Look.SOLID, "timber_top", "timber", "timber_top")), TIMBER_LIE(skin(Look.SOLID, "timber_lie")),
    ROOF_B(skin(Look.SOLID, "roof_b")), ROOF_MOSS(skin(Look.SOLID, "roof_moss")), SLATES(skin(Look.SOLID, "slates")), SLATES_B(skin(Look.SOLID, "slates_b")), SLATES_MOSS(skin(Look.SOLID, "slates_moss")),
    SHAKE(skin(Look.SOLID, "shake")), SHAKE_B(skin(Look.SOLID, "shake_b")), THATCH(skin(Look.SOLID, "thatch", "thatch", "thatch_end")), THATCH_MOSS(skin(Look.SOLID, "thatch_moss", "thatch_moss", "thatch_end")),
    PANE_LIT(skin(Look.SOLID, "pane_lit").glow(9, 7, 5)), PANE_DARK(skin(Look.SOLID, "pane_dark")),
    STAIN_RED(skin(Look.SOLID, "stain_red").glow(7, 2, 1)), STAIN_BLUE(skin(Look.SOLID, "stain_blue").glow(2, 3, 7)), STAIN_GOLD(skin(Look.SOLID, "stain_gold").glow(8, 5, 2)), STAIN_GREEN(skin(Look.SOLID, "stain_green").glow(2, 5, 3)),
    IRON(skin(Look.SOLID, "iron")), IRON_COLD(skin(Look.SOLID, "iron_cold")), BRASS(skin(Look.SOLID, "brass")), SLAG(skin(Look.SOLID, "slag")), COAL(skin(Look.SOLID, "coal")), EMBERS(skin(Look.SOLID, "embers").glow(14, 9, 5)),
    CANDLES(skin(Look.SOLID, "candle_top", "candle", "wax").glow(10, 8, 6).soft()), WAX(skin(Look.SOLID, "wax")), TORCH(skin(Look.SOLID, "torch").glow(13, 10, 6).soft()),
    BARREL(skin(Look.SOLID, "barrel_top", "barrel", "barrel_top")), CRATE(skin(Look.SOLID, "crate")), SACK(skin(Look.SOLID, "sack")), BOOKS(skin(Look.SOLID, "plank_dark", "books", "plank_dark")), JARS(skin(Look.SOLID, "plank_dark", "jars", "plank_dark")),
    LOAVES(skin(Look.SOLID, "plank_dark", "loaves", "plank_dark")), HAY(skin(Look.SOLID, "hay")), SOIL(skin(Look.SOLID, "soil", "dirt", "dirt")), CHART(skin(Look.SOLID, "chart", "plank_dark", "plank_dark")),
    CLOTH_RED(skin(Look.SOLID, "cloth_red")), CLOTH_BLUE(skin(Look.SOLID, "cloth_blue")), CLOTH_GREEN(skin(Look.SOLID, "cloth_green")), CLOTH_CREAM(skin(Look.SOLID, "cloth_cream")),
    AWNING_RED(skin(Look.SOLID, "awning_red")), AWNING_BLUE(skin(Look.SOLID, "awning_blue")), RUG(skin(Look.SOLID, "rug", "cloth_red", "cloth_red")), LEATHER(skin(Look.SOLID, "leather")), ROPE(skin(Look.SOLID, "rope").soft()),
    BONE(skin(Look.SOLID, "bone")), BONES(skin(Look.SOLID, "bone_heap")), SKULL(skin(Look.SOLID, "bone", "skull", "bone")), PIPE(skin(Look.SOLID, "iron", "pipe", "iron")), PIPE_MOUTH(skin(Look.SOLID, "iron", "pipe_mouth", "iron")), PIPE_WEED(skin(Look.SOLID, "iron", "pipe_weed", "iron")), KEYS(skin(Look.SOLID, "keys", "plank_dark", "plank_dark")), BRACKET(skin(Look.SOLID, "bracket", "bracket_side", "bracket_side")), POTTED(skin(Look.PLANT, "potted")), TALLY(skin(Look.SOLID, "timber_lie", "tally", "timber_lie")), TALLY_END(skin(Look.SOLID, "timber_lie", "tally_end", "timber_lie")), BLOSSOM(skin(Look.SOLID, "blossom")),
    /** Doors out of other people's houses, upper half and lower. */
    DOOR_RED(skin(Look.SOLID, "door_red_low")), DOOR_RED_TOP(skin(Look.SOLID, "door_red_top")), DOOR_BLUE(skin(Look.SOLID, "door_blue_low")), DOOR_BLUE_TOP(skin(Look.SOLID, "door_blue_top")),
    DOOR_GREEN(skin(Look.SOLID, "door_green_low")), DOOR_GREEN_TOP(skin(Look.SOLID, "door_green_top")), DOOR_OCHRE(skin(Look.SOLID, "door_ochre_low")), DOOR_OCHRE_TOP(skin(Look.SOLID, "door_ochre_top")),
    DOOR_BARE(skin(Look.SOLID, "door_bare_low")), DOOR_BARE_TOP(skin(Look.SOLID, "door_bare_top")),
    CANVAS(skin(Look.SOLID, "canvas")), CANVAS_WET(skin(Look.SOLID, "canvas_wet")), RUG_BLUE(skin(Look.SOLID, "rug_blue", "cloth_blue", "cloth_blue")),
    // Flat things cut out of their tile, for the FLAT forms. They do not move and must not be made bushy: sway is 0, or little for cloth
    BARS(skin(Look.LEAF, "bars").solid()), LADDER(skin(Look.LEAF, "ladder").solid()), NET(skin(Look.LEAF, "net")), CHAIN(skin(Look.LEAF, "chain")), WHEEL(skin(Look.LEAF, "wheel").solid()),
    BANNER_TOP(skin(Look.LEAF, "banner_top")), BANNER_MID(skin(Look.LEAF, "banner_mid")), BANNER_END(skin(Look.LEAF, "banner_end")),
    LINEN(skin(Look.LEAF, "linen").sway(.35f)), LINEN_BLUE(skin(Look.LEAF, "linen_blue").sway(.35f)), LINEN_RED(skin(Look.LEAF, "linen_red").sway(.35f)),
    SIGN_INN(skin(Look.SOLID, "sign_inn")), SIGN_SMITH(skin(Look.SOLID, "sign_smith")), SIGN_WAX(skin(Look.SOLID, "sign_wax")),
    // The two halls: Kilnhall's black cloth and running iron, and what the Gilded build with, which neither dulls nor wears. DUSK is a shadow laid in stone
    CLOTH_BLACK(skin(Look.SOLID, "cloth_black")), CLOTH_GOLD(skin(Look.SOLID, "cloth_gold")), MOLTEN(skin(Look.SOLID, "molten").glow(15, 9, 4)),
    IVORY(skin(Look.SOLID, "ivory")), IVORY_TRIM(skin(Look.SOLID, "ivory_trim")), DUSK(skin(Look.SOLID, "dusk")), GILT(skin(Look.SOLID, "gilt")),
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
        /** One card lying on the floor. */
        FLAT,
        /** A card against every full solid there is beside or above it. */
        CLING,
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
