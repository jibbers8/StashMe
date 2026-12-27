package com.riftfall.block;

import com.riftfall.Riftfall;
import com.riftfall.run.RunManager;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;
import java.util.Random;

/** Everything in the Rift you can right-click. Only the altar is obtainable. */
public class BlockRift extends Block {
    public enum Type implements IStringSerializable {
        ALTAR, SHRINE, SHOP, FONT, MYSTERY, FORGE, PORTAL, CACHE;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public BlockRift() {
        super(Material.rock);
        setUnlocalizedName("riftfall.rift_block");
        setCreativeTab(Riftfall.TAB);
        setHardness(3f);
        setResistance(2000f);
        setLightLevel(.9f);
        setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.ALTAR));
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

    public IBlockState of(Type t) {
        return getDefaultState().withProperty(TYPE, t);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public EnumWorldBlockLayer getBlockLayer() {
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public int damageDropped(IBlockState s) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, float x, float y, float z) {
        if (!w.isRemote && p instanceof EntityPlayerMP) RunManager.onUse((EntityPlayerMP) p, pos, s.getValue(TYPE));
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, BlockPos pos, IBlockState s, Random r) {
        EnumParticleTypes type = s.getValue(TYPE) == Type.FORGE ? EnumParticleTypes.FLAME
                : s.getValue(TYPE) == Type.FONT ? EnumParticleTypes.DRIP_WATER : EnumParticleTypes.SUSPENDED_DEPTH;
        for (int i = 0; i < 2; i++)
            w.spawnParticle(type, pos.getX() + r.nextDouble() * 1.4 - .2, pos.getY() + 1 + r.nextDouble() * .4, pos.getZ() + r.nextDouble() * 1.4 - .2, 0, .02, 0);
    }
}
