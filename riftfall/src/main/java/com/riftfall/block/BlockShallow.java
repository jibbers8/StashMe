package com.riftfall.block;

import com.riftfall.Riftfall;
import com.riftfall.entity.EntityRiftBoss;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Water to the ankle. It drags at whatever wades through it, friend or not. */
public class BlockShallow extends Block {
    /** The living city draws its own water. This is only what it feels like. */
    private final boolean city;

    public BlockShallow(boolean city) {
        super(Material.circuits);
        this.city = city;
        setUnlocalizedName("riftfall.shallow");
        setHardness(100f);
        setResistance(2000f);
        setLightOpacity(0);
        setBlockBounds(0, 0, 0, 1, .125f, 1);
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, BlockTiled.TILE);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) {
        return s.withProperty(BlockTiled.TILE, p.getX() & 3 | (p.getZ() & 3) << 4);
    }

    @Override
    public void onEntityCollidedWithBlock(World w, BlockPos p, IBlockState s, Entity e) {
        if (!(e instanceof EntityLivingBase) || e instanceof EntityRiftBoss || !e.onGround) return;
        double speed = e.motionX * e.motionX + e.motionZ * e.motionZ;
        e.motionX *= .78;
        e.motionZ *= .78;
        if (!w.isRemote || speed < .0016 || w.rand.nextInt(3) > 0) return;
        w.spawnParticle(EnumParticleTypes.WATER_SPLASH, e.posX + (w.rand.nextDouble() - .5) * e.width, p.getY() + .2, e.posZ + (w.rand.nextDouble() - .5) * e.width, e.motionX, .1, e.motionZ);
        if (w.rand.nextInt(5) == 0) w.playSound(e.posX, e.posY, e.posZ, "game.neutral.swim", .12f, 1.3f + w.rand.nextFloat() * .4f, false);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(World w, BlockPos p, IBlockState s) {
        return null;
    }

    @Override
    public boolean canCollideCheck(IBlockState s, boolean liquid) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess w, BlockPos p) {
        return true;
    }

    @Override
    public int getRenderType() {
        return city && BlockLiving.wrapped ? -1 : 3;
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
        return EnumWorldBlockLayer.TRANSLUCENT;
    }
}
