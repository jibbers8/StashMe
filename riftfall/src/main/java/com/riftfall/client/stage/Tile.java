package com.riftfall.client.stage;

import com.riftfall.Riftfall;

import net.minecraft.util.ResourceLocation;

/** Materials on parish.png, in the order tools/riftart/menus.py draws them. */
enum Tile {
    FLAG, WALL, WALL_WET, BRICK, OAK, TIMBER, IRON, BRONZE, GREEN, BRASS, BAND, FRACTURE, WAX, ROPE, SALLY, DARK, SOIL, WICKER, NETTING,
    CRAPE, BOARD, COBWEB, FLAMES, COAL, CLOTH, WOOL, FELT, HIDE, LINEN, FOLDS, SKIN, HAIR, PLUME, METAL, VEIL, FACE_VERGER, FACE_BREAKER,
    FACE_FOWLER, FACE_MOURNER, FACE_CHANDLER, FACE_RINGER, KEYS, STAINS, BUTTONS, GLOW, SHAFT;

    static final ResourceLocation SHEET = new ResourceLocation(Riftfall.ID, "textures/entity/parish.png");
    static final int SIZE = 32;
    static final float SHEET_SIZE = 512;

    float u() {
        return ordinal() % 16 * SIZE;
    }

    float v() {
        return ordinal() / 16 * SIZE;
    }
}
