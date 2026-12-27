package com.riftfall.block;

import com.riftfall.Riftfall;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;

/** Half thicknesses of the building materials, and timbers and girders lying each way. */
public class BlockTrim extends Block {
    public enum Type implements IStringSerializable {
        SLAB_UNDERCROFT(0, 0, 0, 16, 8, 16), SLAB_CASTING(0, 0, 0, 16, 8, 16), SLAB_BELFRY(0, 0, 0, 16, 8, 16), SLAB_OAK(0, 0, 0, 16, 8, 16),
        TOP_UNDERCROFT(0, 8, 0, 16, 16, 16), TOP_CASTING(0, 8, 0, 16, 16, 16), TOP_BELFRY(0, 8, 0, 16, 16, 16), TOP_OAK(0, 8, 0, 16, 16, 16),
        BEAM_X(0, 2, 2, 16, 16, 14), BEAM_Z(2, 2, 0, 14, 16, 16), POST(2, 0, 2, 14, 16, 14),
        GIRDER_X(0, 2, 3, 16, 16, 13), GIRDER_Z(3, 2, 0, 13, 16, 16), STANCHION(3, 0, 3, 13, 16, 13),
        POLE(6, 0, 6, 10, 16, 10), DECK(0, 13, 0, 16, 16, 16);

        final AxisAlignedBB box;

        Type(int x0, int y0, int z0, int x1, int y1, int z1) {
            box = new AxisAlignedBB(x0 / 16d, y0 / 16d, z0 / 16d, x1 / 16d, y1 / 16d, z1 / 16d);
        }

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public BlockTrim() {
        super(Material.wood);
        setUnlocalizedName("riftfall.trim");
        setCreativeTab(Riftfall.TAB);
        setHardness(3f);
        setResistance(2000f);
        setStepSound(soundTypeWood);
        setLightOpacity(0);
        useNeighborBrightness = true;
        setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.SLAB_UNDERCROFT));
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return of(Type.values()[meta & 15]);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(TYPE).ordinal();
    }

    public IBlockState of(Type t) {
        return getDefaultState().withProperty(TYPE, t);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        if (s.getBlock() == this) bounds(s.getValue(TYPE).box);
    }

    private void bounds(AxisAlignedBB b) {
        setBlockBounds((float) b.minX, (float) b.minY, (float) b.minZ, (float) b.maxX, (float) b.maxY, (float) b.maxZ);
    }

    @Override
    public void addCollisionBoxesToList(World w, BlockPos p, IBlockState s, AxisAlignedBB mask, List<AxisAlignedBB> list, Entity e) {
        AxisAlignedBB b = s.getValue(TYPE).box.offset(p.getX(), p.getY(), p.getZ());
        if (mask.intersectsWith(b)) list.add(b);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World w, BlockPos p, IBlockState s) {
        return s.getValue(TYPE).box.offset(p.getX(), p.getY(), p.getZ());
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }
}
