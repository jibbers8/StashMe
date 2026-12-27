package com.riftfall.block;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;
import java.util.Random;

/** Furniture. Nothing here needs support, so the room builder can place it in any order. */
public class BlockProp extends Block {
    public enum Type implements IStringSerializable {
        CANDLES(13, false), ROPE(0, false), BELL(0, false), GREAT_BELL(0, false), COFFIN(0, true), MOULD(0, true),
        /** Where the bell struck the floor. */
        CRACK(0, false), HANDBELLS(0, false), SHARDS(0, false);

        private final int light;
        private final boolean solid;

        Type(int light, boolean solid) {
            this.light = light;
            this.solid = solid;
        }

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public BlockProp() {
        super(Material.circuits);
        setUnlocalizedName("riftfall.prop");
        setCreativeTab(Riftfall.TAB);
        setHardness(.5f);
        setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.CANDLES));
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

    @Override
    public int getLightValue(IBlockAccess w, BlockPos pos) {
        IBlockState s = w.getBlockState(pos);
        // The world can ask about a position whose block has just changed.
        return s.getBlock() == this ? s.getValue(TYPE).light : s.getBlock().getLightValue();
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World w, BlockPos pos, IBlockState s) {
        return s.getValue(TYPE).solid ? new AxisAlignedBB(pos, pos.add(1, 1, 1)) : null;
    }

    @Override
    public boolean isPassable(IBlockAccess w, BlockPos pos) {
        IBlockState s = w.getBlockState(pos);
        return s.getBlock() != this || !s.getValue(TYPE).solid;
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

    /** Any bell can be rung by anyone who cannot help themselves. */
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, float x, float y, float z) {
        Type t = s.getValue(TYPE);
        if (t != Type.BELL && t != Type.GREAT_BELL) return false;
        if (!w.isRemote) w.playSoundEffect(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, Riftfall.ID + (t == Type.BELL ? ":bell" : ":toll"), 1f, 1f);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, BlockPos pos, IBlockState s, Random r) {
        if (s.getValue(TYPE) != Type.CANDLES || r.nextInt(3) > 0) return;
        w.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, pos.getX() + .3 + r.nextDouble() * .4, pos.getY() + .8, pos.getZ() + .3 + r.nextDouble() * .4, 0, .01, 0);
    }
}
