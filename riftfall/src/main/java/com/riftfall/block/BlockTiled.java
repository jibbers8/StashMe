package com.riftfall.block;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** A full cube whose picture is one piece of a larger one, four blocks across, chosen by where it stands. */
public abstract class BlockTiled<T extends Enum<T> & IStringSerializable> extends Block {
    public static final PropertyInteger TILE = PropertyInteger.create("tile", 0, 63);

    BlockTiled(Material m) {
        super(m);
        setCreativeTab(Riftfall.TAB);
        setHardness(4f);
        setResistance(2000f);
        setDefaultState(blockState.getBaseState().withProperty(TILE, 0).withProperty(type(), values()[0]));
    }

    /** Asked for while the block is still being built, so it cannot be a field. */
    abstract PropertyEnum<T> type();

    abstract T[] values();

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, new IProperty[]{TILE, type()});
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) {
        return s.withProperty(TILE, p.getX() & 3 | (p.getY() & 3) << 2 | (p.getZ() & 3) << 4);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return of(values()[meta % values().length]);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(type()).ordinal();
    }

    @Override
    public int damageDropped(IBlockState s) {
        return getMetaFromState(s);
    }

    public IBlockState of(T t) {
        return getDefaultState().withProperty(type(), t);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (T t : values()) list.add(new ItemStack(item, 1, t.ordinal()));
    }
}
