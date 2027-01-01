package com.hoard.game.coop;

import com.hoard.game.Hoard;
import com.hoard.game.net.Wire;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import java.io.File;
import java.io.IOException;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Whether a friend who comes in has the same mod as we have. Forge only asks for its number, which two different ones may share; and then one of us
 * walks through what is a wall for the other, and nobody is told why.
 */
public final class Same {
    private static long print = -1;

    private Same() {
    }

    static void register() {
        Wire.onServer("same", (p, t) -> {
            long theirs = t.getLong("print");
            if (theirs == 0 || print() == 0 || theirs == print()) return;
            Hoard.LOG.warn(p.getName() + " has another Hoard than this one");
            p.playerNetServerHandler.kickPlayerFromServer("This country runs on a different copy of Hoard. Both of you need the very same file in your mods folder.");
        });
    }

    /** From the client, when it comes into somebody else's country. */
    public static void say() {
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("print", print());
        Wire.toServer("same", t);
    }

    /** Made of everything that is in the file, in whatever order and packed whenever. 0 if it is not in a file, or cannot be told. */
    private static synchronized long print() {
        if (print != -1) return print;
        print = 0;
        ModContainer m = Loader.instance().getIndexedModList().get(Hoard.ID);
        File f = m == null ? null : m.getSource();
        if (f == null || !f.isFile()) return 0;
        long n = 0;
        try (ZipFile z = new ZipFile(f)) {
            for (Enumeration<? extends ZipEntry> i = z.entries(); i.hasMoreElements(); ) {
                ZipEntry e = i.nextElement();
                if (!e.isDirectory() && !e.getName().startsWith("META-INF")) n += (e.getName().hashCode() * 31L + e.getCrc()) * 0x9E3779B97F4A7C15L;
            }
        } catch (IOException e) {
            Hoard.LOG.warn("cannot look into " + f, e);
            return 0;
        }
        return print = n == -1 ? 1 : n;
    }
}
