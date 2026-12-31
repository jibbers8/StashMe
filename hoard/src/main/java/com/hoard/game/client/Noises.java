package com.hoard.game.client;

import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

/** Makes a sound, straight away, on the client. Names are as in docs/SOUNDS.md. */
public final class Noises {
    private Noises() {
    }

    /** Out in the world. */
    public static void at(String name, double x, double y, double z, float volume, float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(Hoard.ID, name), volume, pitch, (float) x, (float) y, (float) z));
    }

    /** In our own ears: menus, and what our own hands do. */
    public static void near(String name, float volume, float pitch) {
        net.minecraft.entity.Entity e = Minecraft.getMinecraft().getRenderViewEntity();
        if (e != null) at(name, e.posX, e.posY + e.getEyeHeight(), e.posZ, volume, pitch);
        else Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation(Hoard.ID, name), pitch));
    }
}
