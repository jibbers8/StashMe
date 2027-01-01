package com.hoard.game.coop;

import com.hoard.game.Hoard;
import com.hoard.game.hero.Hero;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * What is true of the country and not of anybody in it: how far its story has got, who is dead in it, which ways are open. It is saved with the
 * world. Whoever comes in takes it from here, whether or not anybody else is there; the first who does founds it with what he remembers.
 */
public final class Country extends WorldSavedData {
    private static final String KEY = "hoard_country";
    private NBTTagCompound pages = new NBTTagCompound();
    /** Whether it has been seen to that we have it, and whether that took the older one. */
    private boolean looked, rescued;

    public Country(String name) {
        super(name);
    }

    public static Country of(World w) {
        Country c = (Country) w.getMapStorage().loadData(Country.class, KEY);
        if (c == null) w.getMapStorage().setData(KEY, c = new Country(KEY));
        if (!c.looked) c.look();
        return c;
    }

    private static File file(String end) {
        return new File(DimensionManager.getCurrentSaveRootDirectory(), "data/" + KEY + ".dat" + end);
    }

    /** Minecraft writes this file straight over itself. Cut off in the middle of that, the one before it is the country. */
    private void look() {
        looked = true;
        if (!pages.hasNoTags() || !file("_old").exists()) return;
        try (FileInputStream in = new FileInputStream(file("_old"))) {
            pages = CompressedStreamTools.readCompressed(in).getCompoundTag("data").getCompoundTag("pages");
            rescued = true;
        } catch (IOException e) {
            Hoard.LOG.warn("no older country either", e);
        }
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

    /** Nobody has ever been in it. */
    public void anew() {
        pages = new NBTTagCompound();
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
        // It is opened, and emptied, only after this. What we have just been rescued from is not worth keeping.
        if (looked && !rescued && file("").length() > 0) try {
            Files.copy(file("").toPath(), file("_old").toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Hoard.LOG.warn("cannot keep the older country", e);
        }
        rescued = false;
    }
}
