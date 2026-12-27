package com.riftfall.block;

import com.riftfall.core.Casting;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Tells the client what to draw for a {@link Casting}. Its place is given from this block's corner. */
public class TileCasting extends TileEntity {
    public Casting casting;
    /** Client only: the finished mesh and the light it was made in. */
    public Object mesh;

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (casting == null) return;
        Casting c = casting;
        t.setIntArray("casting", new int[]{milli(c.x), milli(c.y), milli(c.z), milli(c.radius), milli(c.height), milli(c.tilt), milli(c.lean), milli(c.chip), c.metal, (c.ladle ? 1 : 0) | (c.swings ? 2 : 0)});
    }

    private static int milli(double v) {
        return (int) Math.round(v * 1000);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        int[] a = t.getIntArray("casting");
        if (a.length < 10) return;
        Casting c = new Casting();
        c.x = a[0] / 1000d;
        c.y = a[1] / 1000d;
        c.z = a[2] / 1000d;
        c.radius = a[3] / 1000d;
        c.height = a[4] / 1000d;
        c.tilt = a[5] / 1000d;
        c.lean = a[6] / 1000d;
        c.chip = a[7] / 1000d;
        c.metal = a[8];
        c.ladle = (a[9] & 1) != 0;
        c.swings = (a[9] & 2) != 0;
        casting = c;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        writeToNBT(t);
        return new S35PacketUpdateTileEntity(pos, 0, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity p) {
        readFromNBT(p.getNbtCompound());
        mesh = null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        double r = casting == null ? 1 : Math.max(casting.radius, casting.height) + 3;
        return new AxisAlignedBB(pos.getX() - r, pos.getY() - r, pos.getZ() - r, pos.getX() + r + 1, pos.getY() + r + 1, pos.getZ() + r + 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 110 * 110;
    }
}
