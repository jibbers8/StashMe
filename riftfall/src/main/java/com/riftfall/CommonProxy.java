package com.riftfall;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;

public class CommonProxy {
    public void preInit() {}

    public void init() {}

    /** Called on the network thread of a client. */
    public void handleClient(int type, NBTTagCompound tag) {}

    /** Something hanging here was struck, or with a force of 0, brushed against. */
    public void swing(BlockPos p, int force) {}
}
