package com.riftfall.block;

import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.IStringSerializable;

/** What a place is built of. There is one of these blocks for each act, with the same sixteen parts. */
public class BlockMasonry extends BlockTiled<BlockMasonry.Kind> {
    public enum Kind implements IStringSerializable {
        WALL, LOW, PLINTH, CORNICE, CARVED, PILLAR, VAULT, RIB, FLOOR, PATH, TILE, BASE, ROCK, GRAVE, DIRT, PANEL;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final String[] ACTS = {"undercroft", "casting", "belfry"};
    private static final PropertyEnum<Kind> KIND = PropertyEnum.create("type", Kind.class);

    public BlockMasonry(int act) {
        super(Material.rock);
        setUnlocalizedName("riftfall.stone." + ACTS[act]);
        setStepSound(soundTypePiston);
    }

    @Override
    PropertyEnum<Kind> type() {
        return KIND;
    }

    @Override
    Kind[] values() {
        return Kind.values();
    }
}
