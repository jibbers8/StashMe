package com.riftfall.run;

import com.riftfall.core.MetaUpgrade;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Permanent progress. Lives in the part of player data that survives death. */
public final class Profile {
    private static final String KEY = "riftfall";

    public int shards, unlocked, maxHeat, runs, wins, kills, bestFloor;
    public int[] upgrades = new int[MetaUpgrade.values().length];
    public int[] pacts = new int[Pact.values().length];
    public PlayerClass cls = PlayerClass.VANGUARD;
    public final Set<String> boons = new LinkedHashSet<String>();
    public final Set<String> relics = new LinkedHashSet<String>();

    private Profile() {}

    static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound data = p.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    public static Profile load(EntityPlayer p) {
        NBTTagCompound t = persisted(p).getCompoundTag(KEY);
        Profile x = new Profile();
        x.shards = t.getInteger("shards");
        x.unlocked = t.getInteger("unlocked");
        for (PlayerClass c : PlayerClass.values()) if (c.unlockCost == 0) x.unlocked |= 1 << c.ordinal();
        x.maxHeat = t.getInteger("maxHeat");
        x.runs = t.getInteger("runs");
        x.wins = t.getInteger("wins");
        x.kills = t.getInteger("kills");
        x.bestFloor = t.getInteger("bestFloor");
        x.upgrades = Arrays.copyOf(t.getIntArray("upgrades"), x.upgrades.length);
        x.pacts = Arrays.copyOf(t.getIntArray("pacts"), x.pacts.length);
        x.cls = PlayerClass.byName(t.getString("cls"));
        read(t.getTagList("boons", 8), x.boons);
        read(t.getTagList("relics", 8), x.relics);
        return x;
    }

    public void save(EntityPlayer p) {
        NBTTagCompound t = new NBTTagCompound();
        write(t);
        persisted(p).setTag(KEY, t);
    }

    private void write(NBTTagCompound t) {
        t.setInteger("shards", shards);
        t.setInteger("unlocked", unlocked);
        t.setInteger("maxHeat", maxHeat);
        t.setInteger("runs", runs);
        t.setInteger("wins", wins);
        t.setInteger("kills", kills);
        t.setInteger("bestFloor", bestFloor);
        t.setIntArray("upgrades", upgrades);
        t.setIntArray("pacts", pacts);
        t.setString("cls", cls.name());
        t.setTag("boons", strings(boons));
        t.setTag("relics", strings(relics));
    }

    /** The altar screen's view of this profile. */
    NBTTagCompound menu() {
        NBTTagCompound t = new NBTTagCompound();
        write(t);
        t.setTag("codexBoons", strings(boons));
        t.setTag("codexRelics", strings(relics));
        return t;
    }

    static NBTTagList strings(Collection<String> c) {
        NBTTagList l = new NBTTagList();
        for (String s : c) l.appendTag(new NBTTagString(s));
        return l;
    }

    static void read(NBTTagList l, Collection<String> out) {
        for (int i = 0; i < l.tagCount(); i++) out.add(l.getStringTagAt(i));
    }

    boolean owns(PlayerClass c) {
        return (unlocked & 1 << c.ordinal()) != 0;
    }
}
