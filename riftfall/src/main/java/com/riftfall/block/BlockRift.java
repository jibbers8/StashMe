package com.riftfall.block;

import com.riftfall.Riftfall;
import com.riftfall.run.RunManager;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;
import java.util.Random;

/** Everything in the Rift you can right-click. Only the altar is obtainable. */
public class BlockRift extends Block {
    public enum Type implements IStringSerializable {
        ALTAR, SHRINE, SHOP, FONT, MYSTERY, FORGE, PORTAL, CACHE;

        @Override
        public String getName() {
            return name().toLowerCase();
        }
    }

    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);

    public BlockRift() {
        super(Material.rock);
        setUnlocalizedName("riftfall.rift_block");
        setCreativeTab(Riftfall.TAB);
        setHardness(3f);
        setResistance(2000f);
        setLightLevel(.9f);
        setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.ALTAR));
    }

    @Override
    protected BlockState createBlockState() {
        return new BlockState(this, TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(TYPE, Type.values()[meta % Type.values().length]);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(TYPE).ordinal();
    }

    public IBlockState of(Type t) {
        return getDefaultState().withProperty(TYPE, t);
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
        return EnumWorldBlockLayer.CUTOUT;
    }

    @Override
    public int damageDropped(IBlockState s) {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, float x, float y, float z) {
        if (!w.isRemote && p instanceof EntityPlayerMP) RunManager.onUse((EntityPlayerMP) p, pos, s.getValue(TYPE));
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, BlockPos pos, IBlockState s, Random r) {
        double x = pos.getX() + .5, y = pos.getY(), z = pos.getZ() + .5, a = r.nextDouble() * Math.PI * 2;
        switch (s.getValue(TYPE)) {
            case FONT:
                w.spawnParticle(EnumParticleTypes.WATER_SPLASH, x + Math.cos(a) * .2, y + .95, z + Math.sin(a) * .2, 0, .05, 0);
                break;
            case FORGE:
                // It has something caught in its teeth.
                if (r.nextInt(3) == 0) w.spawnParticle(EnumParticleTypes.CRIT, x + Math.cos(a) * .5, y + 1.3, z + Math.sin(a) * .5, Math.cos(a) * .1, .15, Math.sin(a) * .1);
                break;
            case PORTAL:
                // Warm air, coming up from below.
                if (r.nextInt(6) == 0) w.spawnParticle(EnumParticleTypes.CLOUD, x + Math.cos(a) * .6, y + .3, z + Math.sin(a) * .6, 0, .06, 0);
                break;
            case SHRINE:
            case ALTAR:
                w.spawnParticle(EnumParticleTypes.TOWN_AURA, x + Math.cos(a) * .8, y + 1 + r.nextDouble() * .8, z + Math.sin(a) * .8, 0, 0, 0);
                break;
            default:
                w.spawnParticle(EnumParticleTypes.SUSPENDED_DEPTH, x + Math.cos(a) * .9, y + r.nextDouble() * 2, z + Math.sin(a) * .9, 0, .02, 0);
        }
    }
}
