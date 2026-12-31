package com.hoard.game.hero;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.HashMap;
import java.util.Map;

/**
 * Everything the game remembers about the one who plays it, on the server. Each part of the game keeps its own page here, under its own
 * name, and it is saved with the player: "fight", "pack", "journal", "dragon", "country".
 */
public final class Hero {
    private static final String KEY = "Hoard";
    private static final Map<String, Hero> ALL = new HashMap<String, Hero>();
    private final NBTTagCompound pages;

    private Hero(NBTTagCompound pages) {
        this.pages = pages;
    }

    public static Hero of(EntityPlayerMP p) {
        NBTTagCompound kept = p.getEntityData().getCompoundTag(EntityPlayerMP.PERSISTED_NBT_TAG);
        if (!p.getEntityData().hasKey(EntityPlayerMP.PERSISTED_NBT_TAG)) p.getEntityData().setTag(EntityPlayerMP.PERSISTED_NBT_TAG, kept);
        NBTTagCompound pages = kept.getCompoundTag(KEY);
        if (!kept.hasKey(KEY)) kept.setTag(KEY, pages);
        Hero h = ALL.get(p.getName());
        if (h == null || h.pages != pages) ALL.put(p.getName(), h = new Hero(pages));
        return h;
    }

    /** Written to directly: what is in it is what is saved. */
    public NBTTagCompound page(String name) {
        if (!pages.hasKey(name)) pages.setTag(name, new NBTTagCompound());
        return pages.getCompoundTag(name);
    }
}
