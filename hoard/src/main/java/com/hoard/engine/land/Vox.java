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
