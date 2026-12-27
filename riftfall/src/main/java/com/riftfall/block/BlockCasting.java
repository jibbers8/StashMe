package com.riftfall.block;

import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** One of these stands somewhere inside each {@link com.riftfall.core.Casting}. The rest of its bulk is barriers. */
public class BlockCasting extends Block implements ITileEntityProvider {
    public BlockCasting() {
        super(Material.iron);
        setUnlocalizedName("riftfall.casting");
        setHardness(50f);
        setResistance(2000f);
        setStepSound(soundTypeMetal);
        setLightOpacity(0);
        isBlockContainer = true;
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileCasting();
    }

    @Override
    public int getRenderType() {
        return -1;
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
    public void breakBlock(World w, net.minecraft.util.BlockPos p, IBlockState s) {
        super.breakBlock(w, p, s);
        w.removeTileEntity(p);
    }
}
