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
    HEARTWOOD(skin(Look.SOLID, "heartwood")),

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

    // ---- stand-ins, until MASON's
    COBBLE(skin(Look.SOLID, "cobble")),
    BRICK(skin(Look.SOLID, "brick")),
    PLANK(skin(Look.SOLID, "plank")),
    ROOF(skin(Look.SOLID, "roof")),
    LANTERN(skin(Look.SOLID, "lantern").glow(15, 10, 5)),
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
    }
}
