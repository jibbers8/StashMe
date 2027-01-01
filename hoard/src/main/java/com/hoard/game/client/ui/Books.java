package com.hoard.game.client.ui;

import com.hoard.engine.glass.TitleBoard;
import com.hoard.game.Hoard;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

/** The three games one can have on the go, read straight out of what Minecraft saved. */
public final class Books {
    public static final String[] FOLDERS = {"hoard-1", "hoard-2", "hoard-3"};

    private Books() {
    }

    private static File folder(int i) {
        return new File(new File(Minecraft.getMinecraft().mcDataDir, "saves"), FOLDERS[i]);
    }

    /** What is in it, from the newest copy that can be read, or null. */
    private static NBTTagCompound read(int i) {
        for (String name : new String[]{"level.dat", "level.dat_new", "level.dat_old"}) {
            File f = new File(folder(i), name);
            if (f.exists()) try (FileInputStream in = new FileInputStream(f)) {
                return CompressedStreamTools.readCompressed(in).getCompoundTag("Data");
            } catch (Exception e) {
                Hoard.LOG.warn("cannot read " + f + ": " + e);
            }
        }
        return null;
    }

    static List<TitleBoard.Book> all() {
        List<TitleBoard.Book> l = new ArrayList<TitleBoard.Book>();
        for (int i = 0; i < FOLDERS.length; i++) {
            TitleBoard.Book b = new TitleBoard.Book();
            l.add(b);
            NBTTagCompound t = read(i);
            // Kept somewhere, and not to be read: that is not the same as not there.
            b.torn = t == null && (new File(folder(i), "level.dat").exists() || new File(folder(i), "level.dat_new").exists() || new File(folder(i), "level.dat_old").exists());
            b.empty = t == null && !b.torn;
            if (t == null) continue;
            NBTTagCompound pages = t.getCompoundTag("Player").getCompoundTag("ForgeData").getCompoundTag("PlayerPersisted").getCompoundTag("Hoard");
            NBTTagCompound j = pages.getCompoundTag("journal"), d = pages.getCompoundTag("dragon");
            int stage = d.getInteger("stage");
            b.dragon = d.getString("name").isEmpty() ? stage > 0 ? "No name yet" : "An egg" : d.getString("name");
            b.dragonIcon = "dragon." + stage;
            b.place = j.getString("place").isEmpty() ? "The hill road" : j.getString("place");
            int minutes = j.getInteger("seconds") / 60;
            b.played = minutes < 60 ? Math.max(1, minutes) + " min" : minutes / 60 + " h " + minutes % 60 + " min";
            String freed = " " + j.getString("freed") + " ";
            String[] who = {"hawthorn", "dirge", "kiln", "vesper"};
            for (int k = 0; k < 4; k++) b.freed[k] = freed.contains(" " + who[k] + " ");
            com.hoard.rpg.story.Tale told = new com.hoard.rpg.story.Tale();
            told.read(j.getString("tale"));
            b.shields = com.hoard.rpg.glass.Cloth.row(told);
        }
        return l;
    }

    /** The story of the one played last, or an empty one. */
    static com.hoard.rpg.story.Tale tale() {
        com.hoard.rpg.story.Tale t = new com.hoard.rpg.story.Tale();
        int i = last();
        NBTTagCompound d = i < 0 ? null : read(i);
        if (d != null) t.read(d.getCompoundTag("Player").getCompoundTag("ForgeData").getCompoundTag("PlayerPersisted").getCompoundTag("Hoard").getCompoundTag("journal").getString("tale"));
        return t;
    }

    /** The one played last, or -1. */
    static int last() {
        int best = -1;
        long when = 0;
        for (int i = 0; i < FOLDERS.length; i++) {
            NBTTagCompound t = read(i);
            if (t != null && t.getLong("LastPlayed") >= when) {
                when = t.getLong("LastPlayed");
                best = i;
            }
        }
        return best;
    }

    static void burn(int i) {
        // The last one burnt is kept beside it: somebody will want it back.
        File old = new File(folder(i).getParentFile(), folder(i).getName() + "-burnt");
        if (old.exists()) burn(old);
        if (!folder(i).exists() || folder(i).renameTo(old)) return;
        // It will not be moved. The country first, then: should some other file refuse to go, whoever begins again here must not find its dragons dead.
        burn(new File(folder(i), "data"));
        burn(folder(i));
    }

    private static void burn(File f) {
        File[] in = f.listFiles();
        if (in != null) for (File g : in) burn(g);
        if (!f.delete() && f.exists()) Hoard.LOG.warn("cannot delete " + f);
    }
}
