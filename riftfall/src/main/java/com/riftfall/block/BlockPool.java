package com.riftfall.block;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/** Black water, or bronze being poured. The game treats them as water and lava, but they stay where they are put. */
public class BlockPool extends BlockStaticLiquid {
    public BlockPool(Material m, String name) {
        super(m);
        setUnlocalizedName("riftfall." + name);
        setCreativeTab(Riftfall.TAB);
        setResistance(2000f);
        setHardness(100f);
        setLightOpacity(m == Material.water ? 2 : 0);
        if (m == Material.lava) setLightLevel(1f);
        disableStats();
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, LEVEL, BlockTiled.TILE);
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) {
        return s.withProperty(BlockTiled.TILE, p.getX() & 3 | (p.getZ() & 3) << 4);
    }

    @Override
    public int getRenderType() {
        return 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, BlockPos p, EnumFacing side) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess w, BlockPos p, int pass) {
        return 0xFFFFFF;
    }

    @Override
    public void onBlockAdded(World w, BlockPos p, IBlockState s) {}

    @Override
    public void onNeighborBlockChange(World w, BlockPos p, IBlockState s, Block from) {}

    @Override
    public void updateTick(World w, BlockPos p, IBlockState s, Random r) {}
}
