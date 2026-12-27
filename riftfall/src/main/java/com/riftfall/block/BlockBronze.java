package com.riftfall.block;

import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.IStringSerializable;

/** Bell bronze: rubbed, weathered, or cast with an inscription. And the clay it was poured into. */
public class BlockBronze extends BlockTiled<BlockBronze.Type> {
    public enum Type implements IStringSerializable {
        PLAIN, GREEN, BAND, LETTERS, LIP, CLAY, HOOP,
        /** Still cooling. */
        SKIN;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public BlockBronze() {
        super(Material.iron);
        setUnlocalizedName("riftfall.bronze");
        setStepSound(soundTypeMetal);
    }

    @Override
    PropertyEnum<Type> type() {
        return TYPE;
    }

    @Override
    Type[] values() {
        return Type.values();
    }
}
