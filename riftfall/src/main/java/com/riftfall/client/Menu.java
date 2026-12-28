package com.riftfall.client;

import com.riftfall.core.Ability;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Scaling;
import com.riftfall.core.Tally;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.MobKind;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the server last said about this player's progress and party. Every menu page reads the same one. */
final class Menu extends Tally {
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

    private static final String[] BOSSES = new String[Scaling.STORY_FLOORS];

    static {
        for (int i = 0; i < BOSSES.length; i++) BOSSES[i] = boss(i);
    }

    /** Null until the first one arrives, and again after leaving the world. */
    static Menu now;

    /** What a trade starts its shifts with. */
    static final class Kit {
        final WeaponType tool;
        final Ability[] skills;

        Kit(NBTTagCompound t, PlayerClass c) {
            WeaponType w = c.weapon;
            for (WeaponType x : WeaponType.values()) if (x.name().equals(t.getString("tool"))) w = x;
            tool = w;
            skills = c.abilities.clone();
            for (Ability a : Ability.values()) if (a.slot < 2 && (a.name().equals(t.getString("first")) || a.name().equals(t.getString("second")))) skills[a.slot] = a;
        }
    }

    /** refund is what came back for upgrades there no longer are, until that has been said. */
    final int bronze, unlocked, refund;
    final int[] pacts;
    /** Ids of what has been grown. */
    final Set<String> grown;
    private final Map<PlayerClass, Kit> kits = new EnumMap<PlayerClass, Kit>(PlayerClass.class);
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
        refund = t.getInteger("refund");
        maxHeat = t.getInteger("maxHeat");
        runs = t.getInteger("runs");
        wins = t.getInteger("wins");
        kills = t.getInteger("kills");
        bestFloor = t.getInteger("bestFloor");
        felled = t.getInteger("felled");
        grown = new HashSet<String>(ClientState.strings(t, "grown"));
        for (PlayerClass c : PlayerClass.values()) kits.put(c, new Kit(t.getCompoundTag("kits").getCompoundTag(c.name()), c));
        pacts = ClientState.ints(t, "pacts", Pact.values().length);
        cls = PlayerClass.byName(t.getString("cls"));
        leader = t.getBoolean("leader");
        inRun = t.getBoolean("inRun");
        hub = t.getBoolean("hub");
        daily = t.getString("daily");
        note = t.getString("note");
        boons = new HashSet<String>(ClientState.strings(t, "codexBoons"));
        relics = new HashSet<String>(ClientState.strings(t, "codexRelics"));
        grafts = boons.size();
        property = relics.size();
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

    Kit kit(PlayerClass c) {
        return kits.get(c);
    }

    /** What this player may come across, as the server sees it. */
    Set<String> known() {
        Set<String> s = new HashSet<String>(grown);
        for (PlayerClass c : PlayerClass.values()) if (owned(c)) s.add(Unlocks.trade(c));
        return s;
    }

    /** Whether there is anything on the Seedling that could be grown right now. */
    boolean ripe() {
        for (Unlock u : Unlocks.all()) if (ripe(u)) return true;
        return false;
    }

    boolean ripe(Unlock u) {
        return !grown.contains(u.id) && u.cost <= bronze && u.ready(this);
    }

    /** How many could be grown one at a time, with what there is. */
    int ripeCount() {
        int n = 0;
        for (Unlock u : Unlocks.all()) if (ripe(u)) n++;
        return n;
    }

    /** What to save for: what they chose, or else the cheapest that only wants seeds, or else whatever is nearest to being possible. Null when all of it is grown. */
    Unlock goal() {
        Unlock u = Unlocks.get(Settings.goal), best = null;
        if (u != null && !grown.contains(u.id)) return u;
        float near = Float.MAX_VALUE;
        for (Unlock x : Unlocks.all()) {
            if (grown.contains(x.id)) continue;
            float far = x.ready(this) ? x.cost : 1000 + 1000 * (1 - (float) x.progress(this) / x.needs) + x.cost;
            if (far >= near) continue;
            near = far;
            best = x;
        }
        return best;
    }

    /** What has to be done before this can be grown: "Reach floor 4". Empty if nothing. */
    static String deed(Unlock u) {
        return u.deed(BOSSES);
    }

    /** What to call a boss in the middle of a sentence. */
    static String boss(int floor) {
        String s = MobKind.bossOf(floor).label.split(",")[0];
        return s.startsWith("The ") ? "the " + s.substring(4) : s;
    }

    /** How far on the Seedling is, 0 to 4. */
    static int stage(int grown) {
        return Math.min(4, (grown * 4 + Unlocks.all().size() - 1) / Unlocks.all().size());
    }

    static String floor(int floor) {
        return "floor " + (floor + 1);
    }
}
