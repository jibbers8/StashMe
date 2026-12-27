package com.riftfall.block;

import com.riftfall.core.RoomPlan;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;

/** One stone of an inscription, so that a line starts and ends where the wall wants it to. */
public class BlockMotto extends Block {
    /** How many lines fit in the sixteen kinds a block may have. */
    public static final int LINES = 3;
    private static final PropertyInteger PIECE = PropertyInteger.create("piece", 0, 15);

    public BlockMotto() {
        super(Material.rock);
        setUnlocalizedName("riftfall.motto");
        setHardness(4f);
        setResistance(2000f);
        setStepSound(soundTypePiston);
    }

    public IBlockState of(int line, int stone) {
        return getStateFromMeta(line * RoomPlan.MOTTO_LONG + stone);
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, PIECE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(PIECE, meta & 15);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(PIECE);
    }
}
