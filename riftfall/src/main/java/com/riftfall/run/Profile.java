package com.riftfall.run;

import com.riftfall.core.Ability;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Tally;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.WeaponType;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Permanent progress. Lives in the part of player data that survives death. */
public final class Profile extends Tally {
    private static final String KEY = "riftfall";

    /** What the thirteen permanent upgrades cost, first rank and each one after, from when there were any. */
    /** What taking each trade on used to cost. */
    private static final int[] OLD_TRADES = {0, 0, 0, 150, 150, 300};
    private static final int[][] OLD_PRICES = {{30, 25}, {30, 25}, {40, 30}, {40, 30}, {35, 25}, {60, 45}, {60, 50}, {50, 40}, {120, 180}, {70, 60}, {80, 60}, {250, 0}, {100, 120}};

    /** What somebody of one trade starts a shift with. Always something they may. */
    static final class Kit {
        WeaponType tool;
        Ability first, second;
    }

    public int shards, unlocked;
    /** Seeds given back for upgrades there no longer are, until the player has been told. */
    int refund;
    public final Set<String> grown = new LinkedHashSet<String>();
    /** Grown since the last shift. The next one makes sure they are come across. */
    public final Set<String> fresh = new LinkedHashSet<String>();
    private final Map<PlayerClass, Kit> kits = new EnumMap<PlayerClass, Kit>(PlayerClass.class);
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
        x.refund = t.getInteger("refund");
        x.unlocked = t.getInteger("unlocked");
        for (PlayerClass c : PlayerClass.values()) if (c.unlockCost == 0) x.unlocked |= 1 << c.ordinal();
        x.maxHeat = t.getInteger("maxHeat");
        x.runs = t.getInteger("runs");
        x.wins = t.getInteger("wins");
        x.kills = t.getInteger("kills");
        x.bestFloor = t.getInteger("bestFloor");
        x.felled = t.getInteger("felled");
        x.pacts = Arrays.copyOf(t.getIntArray("pacts"), x.pacts.length);
        x.cls = PlayerClass.byName(t.getString("cls"));
        read(t.getTagList("boons", 8), x.boons);
        read(t.getTagList("relics", 8), x.relics);
        x.grafts = x.boons.size();
        x.property = x.relics.size();
        read(t.getTagList("grown", 8), x.grown);
        read(t.getTagList("fresh", 8), x.fresh);
        if (!t.hasKey("grown", 9)) x.exchange(t.getIntArray("upgrades"));
        NBTTagCompound k = t.getCompoundTag("kits");
        for (PlayerClass c : PlayerClass.values()) {
            NBTTagCompound s = k.getCompoundTag(c.name());
            x.setTool(c, s.getString("tool"));
            x.setSkill(c, s.getString("first"));
            x.setSkill(c, s.getString("second"));
        }
        return x;
    }

    public void save(EntityPlayer p) {
        NBTTagCompound t = new NBTTagCompound();
        write(t);
        persisted(p).setTag(KEY, t);
    }

    private void write(NBTTagCompound t) {
        t.setInteger("shards", shards);
        if (refund > 0) t.setInteger("refund", refund);
        t.setInteger("unlocked", unlocked);
        t.setInteger("maxHeat", maxHeat);
        t.setInteger("runs", runs);
        t.setInteger("wins", wins);
        t.setInteger("kills", kills);
        t.setInteger("bestFloor", bestFloor);
        t.setInteger("felled", felled);
        t.setTag("grown", strings(grown));
        t.setTag("fresh", strings(fresh));
        NBTTagCompound k = new NBTTagCompound();
        for (PlayerClass c : PlayerClass.values()) {
            Kit x = kit(c);
            NBTTagCompound s = new NBTTagCompound();
            s.setString("tool", x.tool.name());
            s.setString("first", x.first.name());
            s.setString("second", x.second.name());
            k.setTag(c.name(), s);
        }
        t.setTag("kits", k);
        t.setIntArray("pacts", pacts);
        t.setString("cls", cls.name());
        t.setTag("boons", strings(boons));
        t.setTag("relics", strings(relics));
    }

    /**
     * Pays back everything spent on the old upgrades and whatever the trades cost more, and takes away nothing anybody has already come across. Which tools and
     * places those were was never written down, so three shifts count as having seen them.
     */
    private void exchange(int[] ranks) {
        for (int i = 0; i < Math.min(ranks.length, OLD_PRICES.length); i++)
            for (int r = 0; r < ranks[i]; r++) refund += OLD_PRICES[i][0] + OLD_PRICES[i][1] * r;
        for (PlayerClass c : PlayerClass.values()) if (owns(c)) refund += Math.max(0, OLD_TRADES[c.ordinal()] - c.unlockCost);
        shards += refund;
        for (int f = 0; f < bestFloor - 1 && f < 9; f++) felled |= 1 << f;
        for (Unlock u : Unlocks.all()) {
            int n = 0;
            for (String h : u.holds) if (boons.contains(h) || relics.contains(h)) n++;
            if (n > 0 || runs >= 3 && (u.kind == Unlock.Kind.TOOL || u.kind == Unlock.Kind.PLACES)) grown.add(u.id);
        }
    }

    /** Everything this player may come across: what has been grown, and what their trades bring with them. */
    Set<String> known() {
        Set<String> s = new LinkedHashSet<String>(grown);
        for (PlayerClass c : PlayerClass.values()) if (owns(c)) s.add(Unlocks.trade(c));
        return s;
    }

    /** What could be grown if there were seeds for it. */
    Set<String> ready() {
        Set<String> s = new LinkedHashSet<String>();
        for (Unlock u : Unlocks.all()) if (!grown.contains(u.id) && u.ready(this)) s.add(u.id);
        return s;
    }

    Kit kit(PlayerClass c) {
        Kit k = kits.get(c);
        if (k == null) {
            kits.put(c, k = new Kit());
            k.tool = c.weapon;
            k.first = c.abilities[0];
            k.second = c.abilities[1];
        }
        return k;
    }

    boolean setTool(PlayerClass c, String name) {
        for (WeaponType w : WeaponType.values())
            if (w.name().equals(name) && (w == c.weapon || Unlocks.open(known(), name))) {
                kit(c).tool = w;
                return true;
            }
        return false;
    }

    boolean setSkill(PlayerClass c, String name) {
        for (Ability a : Ability.values())
            if (a.name().equals(name) && a.slot < 2 && Unlocks.open(known(), c, a)) {
                if (a.slot == 0) kit(c).first = a;
                else kit(c).second = a;
                return true;
            }
        return false;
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
