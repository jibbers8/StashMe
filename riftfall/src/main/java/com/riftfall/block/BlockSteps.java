package com.riftfall.block;

import com.riftfall.Riftfall;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

/** Worn steps, and turned over, the curve of every arch and vault. */
public class BlockSteps extends BlockStairs {
    public static final String[] MATERIALS = {"undercroft", "casting", "belfry", "oak", "slate"};

    public BlockSteps(IBlockState of, int material) {
        super(of);
        setUnlocalizedName("riftfall.steps." + MATERIALS[material]);
        setCreativeTab(Riftfall.TAB);
        // Without this the space under a step is lit as if it were inside stone.
        useNeighborBrightness = true;
    }
}
