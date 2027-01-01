package com.hoard.game.coop;

import com.hoard.game.hero.Hero;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * What is true of the country and not of anybody in it: how far its story has got, who is dead in it, which ways are open. It is saved with the
 * world. Whoever comes in takes it from here, whether or not anybody else is there; the first who does founds it with what he remembers.
 */
public final class Country extends WorldSavedData {
    private static final String KEY = "hoard_country";
    private NBTTagCompound pages = new NBTTagCompound();

    public Country(String name) {
        super(name);
    }

    public static Country of(World w) {
        Country c = (Country) w.getMapStorage().loadData(Country.class, KEY);
        if (c == null) w.getMapStorage().setData(KEY, c = new Country(KEY));
        return c;
    }

    /** Written to directly, like {@link Hero#page}. One that is not there yet begins as what this player's own save has under that name. */
    public static NBTTagCompound page(EntityPlayerMP p, String name) {
        Country c = of(p.worldObj);
        if (!c.pages.hasKey(name)) c.pages.setTag(name, Hero.of(p).page(name).copy());
        return c.pages.getCompoundTag(name);
    }

    /** The page "story": the tale as it stands, what of it is being carried, how big the dragons are, and who wrote it last. */
    public NBTTagCompound story() {
        if (!pages.hasKey("story")) pages.setTag("story", new NBTTagCompound());
        return pages.getCompoundTag("story");
    }

    /** Pages are written to behind its back. */
    @Override
    public boolean isDirty() {
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        pages = t.getCompoundTag("pages");
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        t.setTag("pages", pages);
    }
}
