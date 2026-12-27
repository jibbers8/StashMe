package com.riftfall.block;

import com.riftfall.core.Flesh;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The body of the city: full blocks, or half ones where the ground climbs. Both are drawn as one skin by the client, not one at a time. */
public class BlockLiving extends Block {
    public static final PropertyInteger KIND = PropertyInteger.create("kind", 0, 15);
    /** Set by the client when it can wrap the city itself. Without that these are ordinary blocks. */
    public static boolean wrapped;
    public final boolean half;

    public BlockLiving(boolean half) {
        super(Material.rock);
        this.half = half;
        setUnlocalizedName("riftfall.living" + (half ? ".half" : ""));
        setHardness(4f);
        setResistance(2000f);
        setStepSound(soundTypePiston);
        setDefaultState(blockState.getBaseState().withProperty(KIND, 0));
        if (half) {
            setBlockBounds(0, 0, 0, 1, .5f, 1);
            setLightOpacity(0);
        }
        fullBlock = !half;
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, KIND);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(KIND, meta & 15);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(KIND);
    }

    public IBlockState of(Flesh f) {
        return getStateFromMeta(f.ordinal());
    }

    @Override
    public int getRenderType() {
        return wrapped ? -1 : 3;
    }

    // The Block constructor asks this before the field above is set, which is why light opacity is set by hand.
    @Override
    public boolean isOpaqueCube() {
        return !half;
    }

    @Override
    public boolean isFullCube() {
        return !half;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World w, BlockPos p, IBlockState s) {
        return new AxisAlignedBB(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + (half ? .5 : 1), p.getZ() + 1);
    }

    @Override
    public boolean isPassable(IBlockAccess w, BlockPos p) {
        return false;
    }
}
