package com.riftfall.block;

import com.riftfall.Riftfall;
import com.riftfall.core.Furniture;
import com.riftfall.run.RunManager;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Four pieces of {@link Furniture}, each facing four ways. As many of these blocks are registered as the list needs. */
public class BlockFurniture extends Block {
    public static final PropertyInteger KIND = PropertyInteger.create("kind", 0, Furniture.PER_BLOCK - 1);
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    private static final EnumFacing[] FACINGS = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};

    private final int first;

    public BlockFurniture(int index) {
        super(Material.circuits);
        first = index * Furniture.PER_BLOCK;
        setUnlocalizedName("riftfall.furniture");
        setHardness(1f);
        setResistance(2000f);
        setStepSound(soundTypeWood);
        setLightOpacity(0);
        useNeighborBrightness = true;
        setDefaultState(blockState.getBaseState().withProperty(KIND, 0).withProperty(FACING, EnumFacing.NORTH));
    }

    public static int blocks() {
        return (Furniture.values().length + Furniture.PER_BLOCK - 1) / Furniture.PER_BLOCK;
    }

    public static IBlockState of(Furniture f, int facing) {
        return Riftfall.furniture[f.ordinal() / Furniture.PER_BLOCK].getDefaultState()
                .withProperty(KIND, f.ordinal() % Furniture.PER_BLOCK).withProperty(FACING, FACINGS[facing & 3]);
    }

    /** Null for any other block. */
    public static Furniture type(IBlockState s) {
        if (!(s.getBlock() instanceof BlockFurniture)) return null;
        int i = ((BlockFurniture) s.getBlock()).first + s.getValue(KIND);
        return i < Furniture.values().length ? Furniture.values()[i] : null;
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, KIND, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(KIND, meta >> 2 & 3).withProperty(FACING, FACINGS[meta & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        EnumFacing f = s.getValue(FACING);
        return s.getValue(KIND) << 2 | (f == EnumFacing.NORTH ? 0 : f == EnumFacing.EAST ? 1 : f == EnumFacing.SOUTH ? 2 : 3);
    }

    @Override
    public int getLightValue(IBlockAccess w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        Furniture f = type(s);
        return f != null ? f.light : s.getBlock() instanceof BlockFurniture ? 0 : s.getBlock().getLightValue();
    }

    private static AxisAlignedBB box(Furniture f, EnumFacing facing) {
        double w = (f.solid() ? f.width : 12) / 32d, d = (f.solid() ? f.depth : 12) / 16d, h = f.solid() ? f.height / 16d : 1;
        double back = f.against() ? 1 : .5 + d / 2;
        // Drawn looking north, so the back is at the south.
        double x0 = .5 - w, x1 = .5 + w, z0 = back - d, z1 = back;
        switch (facing) {
            case SOUTH: return new AxisAlignedBB(x0, 0, 1 - z1, x1, h, 1 - z0);
            case EAST: return new AxisAlignedBB(1 - z1, 0, x0, 1 - z0, h, x1);
            case WEST: return new AxisAlignedBB(z0, 0, x0, z1, h, x1);
            default: return new AxisAlignedBB(x0, 0, z0, x1, h, z1);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World w, BlockPos p, IBlockState s) {
        Furniture f = type(s);
        return f != null && f.solid() ? box(f, s.getValue(FACING)).offset(p.getX(), p.getY(), p.getZ()) : null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        Furniture f = type(s);
        if (f == null) return;
        AxisAlignedBB b = box(f, s.getValue(FACING));
        setBlockBounds((float) b.minX, (float) b.minY, (float) b.minZ, (float) b.maxX, (float) b.maxY, (float) b.maxZ);
    }

    @Override
    public boolean isPassable(IBlockAccess w, BlockPos p) {
        Furniture f = type(w.getBlockState(p));
        return f == null || !f.solid();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }

    /** An ordinary model. Hanging things have an empty one, because the client draws those itself as they swing. */
    @Override
    public int getRenderType() {
        return 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public EnumWorldBlockLayer getBlockLayer() {
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer who, EnumFacing side, float x, float y, float z) {
        if (type(s) != Furniture.SALLY) return false;
        if (!w.isRemote && who instanceof EntityPlayerMP) RunManager.onRing((EntityPlayerMP) who, p);
        return true;
    }

    @Override
    public void onBlockClicked(World w, BlockPos p, EntityPlayer who) {
        if (!w.isRemote && who instanceof EntityPlayerMP && type(w.getBlockState(p)) == Furniture.SALLY) RunManager.onRing((EntityPlayerMP) who, p);
    }

    @Override
    public boolean onBlockEventReceived(World w, BlockPos p, IBlockState s, int id, int arg) {
        Riftfall.proxy.swing(p, arg);
        return true;
    }

    @Override
    public void onEntityCollidedWithBlock(World w, BlockPos p, IBlockState s, Entity e) {
        if (w.isRemote && (e.motionX != 0 || e.motionZ != 0)) Riftfall.proxy.swing(p, 0);
    }
}
