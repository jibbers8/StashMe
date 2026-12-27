package com.riftfall.block;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** Bell bronze: rubbed, weathered, or cast with an inscription. */
public class BlockBronze extends Block {
    public enum Type implements IStringSerializable {
        PLAIN, GREEN, BAND;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public BlockBronze() {
        super(Material.iron);
        setUnlocalizedName("riftfall.bronze");
        setCreativeTab(Riftfall.TAB);
        setHardness(4f);
        setResistance(2000f);
        setStepSound(soundTypeMetal);
        setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.PLAIN));
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(TYPE, Type.values()[meta % Type.values().length]);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(TYPE).ordinal();
    }

    @Override
    public int damageDropped(IBlockState s) {
        return getMetaFromState(s);
    }

    public IBlockState of(Type t) {
        return getDefaultState().withProperty(TYPE, t);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (Type t : Type.values()) list.add(new ItemStack(item, 1, t.ordinal()));
    }
}
