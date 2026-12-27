package com.riftfall.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Light with nothing in it, put where a model glows. */
public class BlockGlimmer extends Block {
    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 15);

    public BlockGlimmer() {
        super(Material.circuits);
        setUnlocalizedName("riftfall.glimmer");
        setBlockUnbreakable();
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState().withProperty(LEVEL, 15));
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, LEVEL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(LEVEL, meta & 15);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(LEVEL);
    }

    @Override
    public int getLightValue(IBlockAccess w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        return s.getBlock() == this ? s.getValue(LEVEL) : 0;
    }

    @Override
    public int getRenderType() {
        return -1;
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
    public boolean canCollideCheck(IBlockState s, boolean liquid) {
        return false;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World w, BlockPos p, IBlockState s) {
        return null;
    }

    @Override
    public boolean isPassable(IBlockAccess w, BlockPos p) {
        return true;
    }

    @Override
    public boolean isReplaceable(World w, BlockPos p) {
        return true;
    }
}
