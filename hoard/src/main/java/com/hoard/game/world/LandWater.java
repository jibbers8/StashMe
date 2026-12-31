package com.hoard.game.world;

import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Water that is swum in and never flows, spreads or gets drawn by Minecraft. */
public final class LandWater extends BlockStaticLiquid {
    public LandWater() {
        super(Material.water);
        setLightOpacity(0);
        setUnlocalizedName("hoard.water");
    }

    @Override
    public void onNeighborBlockChange(World w, BlockPos p, IBlockState s, net.minecraft.block.Block b) {
    }

    @Override
    public void updateTick(World w, BlockPos p, IBlockState s, Random r) {
    }

    @Override
    public int getRenderType() {
        return -1;
    }
}
