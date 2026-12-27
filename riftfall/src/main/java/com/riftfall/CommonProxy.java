package com.riftfall;

import net.minecraft.nbt.NBTTagCompound;

public class CommonProxy {
    public void preInit() {}

    public void init() {}

    /** Called on the network thread of a client. */
    public void handleClient(int type, NBTTagCompound tag) {}
}
