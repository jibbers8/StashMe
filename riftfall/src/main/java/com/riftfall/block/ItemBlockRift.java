package com.riftfall.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class ItemBlockRift extends ItemBlock {
    public ItemBlockRift(Block b) {
        super(b);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        BlockRift.Type[] t = BlockRift.Type.values();
        return "tile.riftfall." + t[s.getMetadata() % t.length].getName();
    }
}
