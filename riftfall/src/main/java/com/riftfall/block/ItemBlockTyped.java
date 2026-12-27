package com.riftfall.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;

/** An item for a block whose metadata is the ordinal of its type. */
public abstract class ItemBlockTyped extends ItemBlock {
    private final IStringSerializable[] types;

    private ItemBlockTyped(Block b, IStringSerializable[] types) {
        super(b);
        this.types = types;
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return super.getUnlocalizedName() + "." + types[s.getMetadata() % types.length].getName();
    }

    public static final class Bronze extends ItemBlockTyped {
        public Bronze(Block b) {
            super(b, BlockBronze.Type.values());
        }
    }

    public static final class Prop extends ItemBlockTyped {
        public Prop(Block b) {
            super(b, BlockProp.Type.values());
        }
    }
}
