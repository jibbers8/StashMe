package com.riftfall.client;

import com.riftfall.core.MetaUpgrade;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What the server last said about this player's progress and party. Every menu page reads the same one. */
final class Menu {
    static final class Mate {
        final String name;
        final PlayerClass cls;
        final boolean ready, leader, you, below;

        Mate(NBTTagCompound t) {
            name = t.getString("name");
            cls = PlayerClass.byName(t.getString("cls"));
            ready = t.getBoolean("ready");
            leader = t.getBoolean("leader");
            you = t.getBoolean("you");
            below = t.getBoolean("below");
        }
    }

    /** Null until the first one arrives, and again after leaving the world. */
    static Menu now;

    final int bronze, unlocked, maxHeat, runs, wins, kills, bestFloor;
    final int[] upgrades, pacts;
    final PlayerClass cls;
    final List<Mate> party = new ArrayList<Mate>();
    /** hub is true in the world the Play button keeps, where there is nothing behind the menus to go back to. */
    final boolean leader, inRun, hub;
    final String daily, note;
    final Set<String> boons, relics;
    /** Class of the unfinished run, or null. */
    final PlayerClass savedCls;
    final int savedFloor, savedTime, savedWorth;

    Menu(NBTTagCompound t) {
        bronze = t.getInteger("shards");
        unlocked = t.getInteger("unlocked");
        maxHeat = t.getInteger("maxHeat");
        runs = t.getInteger("runs");
        wins = t.getInteger("wins");
        kills = t.getInteger("kills");
        bestFloor = t.getInteger("bestFloor");
        upgrades = ClientState.ints(t, "upgrades", MetaUpgrade.values().length);
        pacts = ClientState.ints(t, "pacts", Pact.values().length);
        cls = PlayerClass.byName(t.getString("cls"));
        leader = t.getBoolean("leader");
        inRun = t.getBoolean("inRun");
        hub = t.getBoolean("hub");
        daily = t.getString("daily");
        note = t.getString("note");
        boons = new HashSet<String>(ClientState.strings(t, "codexBoons"));
        relics = new HashSet<String>(ClientState.strings(t, "codexRelics"));
        NBTTagList l = t.getTagList("members", 10);
        for (int i = 0; i < l.tagCount(); i++) party.add(new Mate(l.getCompoundTagAt(i)));
        NBTTagCompound s = t.getCompoundTag("saved");
        savedCls = t.hasKey("saved", 10) ? PlayerClass.byName(s.getString("cls")) : null;
        savedFloor = s.getInteger("floor");
        savedTime = s.getInteger("time");
        savedWorth = s.getInteger("worth");
    }

    boolean owned(PlayerClass c) {
        return c.unlockCost == 0 || (unlocked & 1 << c.ordinal()) != 0;
    }

    /** One bit for each class that has been hired. */
    int open() {
        int m = 0;
        for (PlayerClass c : PlayerClass.values()) if (owned(c)) m |= 1 << c.ordinal();
        return m;
    }

    Mate you() {
        for (Mate m : party) if (m.you) return m;
        return null;
    }

    boolean everyoneReady() {
        for (Mate m : party) if (!m.you && !m.ready) return false;
        return true;
    }

    boolean anyoneBelow() {
        for (Mate m : party) if (!m.you && m.below) return true;
        return false;
    }

    static boolean inHub() {
        return now != null && now.hub;
    }

    int ranks() {
        return ranks(upgrades);
    }

    static int ranks(int[] upgrades) {
        int n = 0;
        for (int l : upgrades) n += l;
        return n;
    }

    static int allRanks() {
        int n = 0;
        for (MetaUpgrade u : MetaUpgrade.values()) n += u.maxLevel;
        return n;
    }

    /** How much of the great bell is back, 0 to 4. */
    static int stage(int ranks) {
        return Math.min(4, ranks * 4 / allRanks());
    }

    static String floor(int floor) {
        return "floor " + (floor + 1);
    }
}
