package com.riftfall.client.stage;

import com.riftfall.Riftfall;

import net.minecraft.util.ResourceLocation;

/** Materials on cast.png, in the order tools/riftart/menus.py draws them: sixteen big surfaces, then everything else. */
enum Tile {
    WALL, WALL_LEAFY, PANELS, PILLAR, TRUNK, CANOPY, FLOOR, OVERGROWN, DECK, PLATES, SAPSKIN, GROWTH, VAULT, CORNICE, GLAZED, SETTS,
    LEAF, BLADE, SOLAR, PETAL, STEM, FLESH, CERAMIC, COPPER, GLASS, MOSS, TOOTH, CABLE, WOOD, FERN, GRASS, IVY, GULLET, POD, HIVE, HONEY, RUST, DARK, PANE, PANE_DARK, SIGN, VERDIGRIS, SLATE, BARK, SAP, SHELF,
    IRON, RINGS, FOLIAGE, COMB, PORCELAIN, IRIS, SEEDS, LENS, SIGNAL, NOTICE, DIAL, TICKET, DIGITS, CLOTH, WOOL, HIDE, LINEN, FOLDS, RUBBER, GAUZE, WEBBING, SPONGE, PAD, SKIN, HAIR, PLUME, PLATED, WHITE, VEIL,
    FACE_CONDUCTOR, FACE_SURGEON, FACE_CLEANER, FACE_MEDIC, FACE_KEEPER, FACE_SPARKS, SOFT_GLOW, BEAM, FOG, SPARK;

    static final ResourceLocation SHEET = new ResourceLocation(Riftfall.ID, "textures/entity/cast.png");
    static final float SHEET_SIZE = 512;
    private static final int BIG = 16;

    /** Pixels to a side. */
    final int size = ordinal() < 16 ? 64 : 32;

    /** Drawn with something along its edge, which has to land on the edge of whatever is made of it. */
    boolean hemmed() {
        return compareTo(IRON) >= 0 && compareTo(VEIL) <= 0 && this != FOLIAGE && this != COMB && this != SEEDS && this != WHITE;
    }

    float u() {
        return ordinal() < BIG ? ordinal() % 8 * 64 : (ordinal() - BIG) % 16 * 32;
    }

    float v() {
        return ordinal() < BIG ? ordinal() / 8 * 64 : 128 + (ordinal() - BIG) / 16 * 32;
    }
}
