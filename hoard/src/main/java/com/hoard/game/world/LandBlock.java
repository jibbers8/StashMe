package com.hoard.game.world;

import com.hoard.engine.land.Form;
import com.hoard.engine.land.Vox;
import com.hoard.game.Hoard;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;

/**
 * The only solid block there is, as far as Minecraft knows. It is never drawn; it is only there to be walked on, and what shape it has is
 * looked up in the country. With SORT at 1 it is a plain invisible cube, for gates and props that come and go.
 */
public final class LandBlock extends Block {
    public static final PropertyInteger SORT = PropertyInteger.create("sort", 0, 1);

    public LandBlock() {
        super(Material.rock);
        setBlockUnbreakable();
        setResistance(6000000);
        setLightOpacity(0);
        setUnlocalizedName("hoard.land");
        slipperiness = .6f;
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, SORT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(SORT, meta & 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SORT);
    }

    /** What was only raised for a moment lies down again, even when whoever raised it is long gone. */
    @Override
    public void updateTick(World w, BlockPos p, IBlockState state, java.util.Random r) {
        if (!w.isRemote && state.getValue(SORT) == 1) w.setBlockToAir(p);
    }

    private static int[] boxes(IBlockState state, BlockPos p) {
        return state.getBlock() instanceof LandBlock && state.getValue(SORT) == 0 ? Form.of(Hoard.land().cell(p.getX(), p.getY(), p.getZ())).boxes : Form.FULL.boxes;
    }

    private static AxisAlignedBB box(int[] b, int i, BlockPos p) {
        return new AxisAlignedBB(p.getX() + b[i] / 8.0, p.getY() + b[i + 1] / 8.0, p.getZ() + b[i + 2] / 8.0, p.getX() + b[i + 3] / 8.0, p.getY() + b[i + 4] / 8.0, p.getZ() + b[i + 5] / 8.0);
    }

    @Override
    public void addCollisionBoxesToList(World w, BlockPos p, IBlockState state, AxisAlignedBB mask, List<AxisAlignedBB> list, Entity who) {
        int[] b = boxes(state, p);
        for (int i = 0; i < b.length; i += 6) {
            AxisAlignedBB a = box(b, i, p);
            if (mask.intersectsWith(a)) list.add(a);
        }
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World w, BlockPos p, Vec3 from, Vec3 to) {
        int[] b = boxes(w.getBlockState(p), p);
        MovingObjectPosition best = null;
        double near = Double.MAX_VALUE;
        for (int i = 0; i < b.length; i += 6) {
            MovingObjectPosition m = box(b, i, p).calculateIntercept(from, to);
            if (m == null || m.hitVec.squareDistanceTo(from) >= near) continue;
            near = m.hitVec.squareDistanceTo(from);
            best = new MovingObjectPosition(m.hitVec, m.sideHit, p);
        }
        return best;
    }

    /** What is under somebody's feet, for how it sounds. */
    public static Vox under(Entity e) {
        return Vox.of(Hoard.land().cell((int) Math.floor(e.posX), (int) Math.floor(e.posY - .2), (int) Math.floor(e.posZ)));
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
    public boolean isVisuallyOpaque() {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess w, BlockPos p) {
        return false;
    }

    @Override
    public int getRenderType() {
        return -1;
    }
}
