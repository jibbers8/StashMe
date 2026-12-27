package com.riftfall.run;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Checkpoints of unfinished runs, and shards owed to players who were offline when theirs ended. */
public class RunStore extends WorldSavedData {
    private static final String NAME = "riftfall_runs";
    private final Map<String, NBTTagCompound> runs = new HashMap<String, NBTTagCompound>();
    private final Map<String, Integer> owed = new HashMap<String, Integer>();

    public RunStore(String name) {
        super(name);
    }

    static RunStore get() {
        MapStorage s = MinecraftServer.getServer().worldServers[0].getMapStorage();
        RunStore r = (RunStore) s.loadData(RunStore.class, NAME);
        if (r == null) {
            r = new RunStore(NAME);
            s.setData(NAME, r);
        }
        return r;
    }

    void put(String id, NBTTagCompound t) {
        runs.put(id, t);
        markDirty();
    }

    void remove(String id) {
        if (runs.remove(id) != null) markDirty();
    }

    NBTTagCompound findFor(UUID player) {
        for (NBTTagCompound t : runs.values()) {
            NBTTagList l = t.getTagList("players", 10);
            for (int i = 0; i < l.tagCount(); i++) if (l.getCompoundTagAt(i).getString("uuid").equals(player.toString())) return t;
        }
        return null;
    }

    /** Takes one player out of every checkpoint, dropping checkpoints nobody is left in. */
    void leave(UUID player) {
        List<String> empty = new ArrayList<String>();
        for (Map.Entry<String, NBTTagCompound> e : runs.entrySet()) {
            NBTTagList l = e.getValue().getTagList("players", 10), keep = new NBTTagList();
            for (int i = 0; i < l.tagCount(); i++)
                if (!l.getCompoundTagAt(i).getString("uuid").equals(player.toString())) keep.appendTag(l.getCompoundTagAt(i));
            e.getValue().setTag("players", keep);
            if (keep.tagCount() == 0) empty.add(e.getKey());
        }
        for (String s : empty) runs.remove(s);
        markDirty();
    }

    void owe(UUID player, int shards) {
        Integer o = owed.get(player.toString());
        owed.put(player.toString(), (o == null ? 0 : o) + shards);
        markDirty();
    }

    int collect(UUID player) {
        Integer o = owed.remove(player.toString());
        if (o != null) markDirty();
        return o == null ? 0 : o;
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        runs.clear();
        owed.clear();
        NBTTagCompound r = t.getCompoundTag("runs"), o = t.getCompoundTag("owed");
        for (String k : r.getKeySet()) runs.put(k, r.getCompoundTag(k));
        for (String k : o.getKeySet()) owed.put(k, o.getInteger(k));
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        NBTTagCompound r = new NBTTagCompound(), o = new NBTTagCompound();
        for (Map.Entry<String, NBTTagCompound> e : runs.entrySet()) r.setTag(e.getKey(), e.getValue());
        for (Map.Entry<String, Integer> e : owed.entrySet()) o.setInteger(e.getKey(), e.getValue());
        t.setTag("runs", r);
        t.setTag("owed", o);
    }
}
