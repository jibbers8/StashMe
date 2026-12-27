package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;
import com.riftfall.core.MetaUpgrade;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;

/** Owns every active run and party, and is the door between the game's events and the run logic. */
public final class RunManager {
    static final int PARTY_LIMIT = 4;

    private static final List<Run> RUNS = new ArrayList<Run>();
    private static final List<Run> SWEEPING = new ArrayList<Run>();
    /** Every party member mapped to the shared member list. The first entry leads. */
    private static final Map<UUID, List<UUID>> PARTIES = new HashMap<UUID, List<UUID>>();
    private static final Map<UUID, UUID> INVITES = new HashMap<UUID, UUID>();
    /** Players allowed to start runs because they opened the menu legitimately. */
    private static final Set<UUID> AT_ALTAR = new HashSet<UUID>();

    private RunManager() {}

    public static void reset() {
        RUNS.clear();
        SWEEPING.clear();
        PARTIES.clear();
        INVITES.clear();
        AT_ALTAR.clear();
    }

    static Run runOf(UUID id) {
        for (Run r : RUNS) if (r.player(id) != null && !r.ended()) return r;
        return null;
    }

    static RunPlayer find(EntityPlayerMP p) {
        Run r = runOf(p.getUniqueID());
        return r == null ? null : r.player(p.getUniqueID());
    }

    static void tick() {
        for (Run r : new ArrayList<Run>(RUNS)) {
            try {
                r.tick();
            } catch (RuntimeException e) {
                // Losing a run is bad; crashing a server or stranding people without their items is worse.
                Riftfall.LOG.error("Run " + r.id + " failed on floor " + r.floor() + ", sending everyone home", e);
                rescue(r);
            }
            if (r.ended()) {
                RUNS.remove(r);
                SWEEPING.add(r);
            }
        }
        for (Iterator<Run> it = SWEEPING.iterator(); it.hasNext(); ) if (it.next().sweep()) it.remove();
    }

    private static void rescue(Run r) {
        r.end(Scaling.Outcome.EXTRACTED, 0);
        try {
            r.tick();
        } catch (RuntimeException again) {
            Riftfall.LOG.error("Could not end the run cleanly", again);
        }
        for (RunPlayer p : new ArrayList<RunPlayer>(r.everyone())) {
            EntityPlayerMP e = p.online();
            if (e == null || !Backup.exists(e)) continue;
            RunPlayer.clearAttributes(e);
            Backup.restore(e);
            Net.send(e, Net.END, null);
        }
        RunStore.get().remove(r.id);
        RUNS.remove(r);
    }

    private static int freeSlot() {
        for (int s = 0; ; s++) {
            boolean used = false;
            for (Run r : RUNS) used |= r.slot == s;
            for (Run r : SWEEPING) used |= r.slot == s;
            if (!used) return s;
        }
    }

    // ---- starting

    static void start(EntityPlayerMP leader, String seedText, boolean daily) {
        if (runOf(leader.getUniqueID()) != null) {
            tell(leader, "You are already down there.");
            return;
        }
        if (!isLeader(leader.getUniqueID())) {
            tell(leader, "Only your party's leader can start a run.");
            return;
        }
        List<EntityPlayerMP> team = new ArrayList<EntityPlayerMP>();
        for (UUID id : party(leader.getUniqueID())) {
            EntityPlayerMP p = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
            if (p == null) continue;
            if (Backup.exists(p) || runOf(id) != null || p.isDead || p.isPlayerSleeping()) {
                tell(leader, p.getName() + " cannot join right now.");
                return;
            }
            team.add(p);
        }
        String label = daily ? today() : seedText.trim();
        if (label.isEmpty()) label = Long.toString(100000 + new Random().nextInt(900000));
        long seed = daily ? ("daily:" + label).hashCode() * 6364136223846793005L : parseSeed(label);

        Run run = new Run(UUID.randomUUID().toString(), freeSlot(), seed, daily ? "Daily " + label : label, Profile.load(leader).pacts);
        try {
            for (EntityPlayerMP p : team) {
                Backup.take(p);
                run.add(RunPlayer.create(run, p, Profile.load(p)));
            }
            RUNS.add(run);
            run.enterFloor(0);
        } catch (RuntimeException e) {
            Riftfall.LOG.error("Could not start a run", e);
            RUNS.remove(run);
            RunStore.get().remove(run.id);
            for (EntityPlayerMP p : team) {
                RunPlayer.clearAttributes(p);
                Backup.restore(p);
                Net.send(p, Net.END, null);
                tell(p, "The way down would not open. See the server log.");
            }
        }
    }

    private static long parseSeed(String s) {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return s.toLowerCase().hashCode() * 2862933555777941757L;
        }
    }

    private static String today() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd");
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date());
    }

    // ---- coming and going

    static void onLogin(EntityPlayerMP p) {
        int owed = RunStore.get().collect(p.getUniqueID());
        if (owed > 0) {
            Profile f = Profile.load(p);
            f.shards += owed;
            f.save(p);
            tell(p, "Your party finished without you. You earned " + owed + " bronze.");
        }
        Run live = runOf(p.getUniqueID());
        if (!Backup.exists(p)) {
            if (live == null) RunStore.get().leave(p.getUniqueID());
            return;
        }
        if (live != null) {
            live.join(live.player(p.getUniqueID()));
            return;
        }
        NBTTagCompound saved = RunStore.get().findFor(p.getUniqueID());
        if (saved != null) {
            try {
                Run run = Run.load(saved, freeSlot());
                RUNS.add(run);
                run.enterFloor(run.floor());
                tell(p, "Your run resumes at the start of the floor.");
                return;
            } catch (RuntimeException e) {
                Riftfall.LOG.error("Could not resume a saved run", e);
                for (Run r : new ArrayList<Run>(RUNS)) if (r.player(p.getUniqueID()) != null) RUNS.remove(r);
                RunStore.get().leave(p.getUniqueID());
            }
        }
        RunPlayer.clearAttributes(p);
        Backup.restore(p);
        tell(p, "Your run could not be recovered, but your belongings are safe.");
    }

    // ---- world interaction

    /** Someone pulled a bell rope. */
    public static void onRing(EntityPlayerMP p, BlockPos pos) {
        RunPlayer rp = find(p);
        if (rp != null && !rp.downed) rp.run.ring(rp, pos);
    }

    public static void onUse(EntityPlayerMP p, BlockPos pos, BlockRift.Type type) {
        if (type == BlockRift.Type.ALTAR) {
            openMenu(p);
            return;
        }
        RunPlayer rp = find(p);
        if (rp == null || rp.downed) return;
        Room room = rp.run.roomAt(pos.getX() + .5, pos.getZ() + .5);
        if (room == null) return;
        boolean done = rp.claimed.contains(room.index);
        switch (type) {
            case SHRINE:
                rp.choice = null;
                if (rp.pending.isEmpty()) tell(p, "You have already chosen.");
                else rp.openPending();
                break;
            case SHOP: rp.open(Offers.shop(rp, room)); break;
            case FORGE: rp.open(Offers.forge(rp, room)); break;
            case FONT: offer(rp, room, done, "The water is still."); break;
            case MYSTERY: offer(rp, room, done, "Nothing more happens here."); break;
            case CACHE: offer(rp, room, done, "It is empty."); break;
            case PORTAL:
                if (room.type == RoomType.BOSS) {
                    if (isLeader(p.getUniqueID()) || leaderAway(p.getUniqueID(), rp.run)) rp.open(Offers.portal(rp));
                    else tell(p, "Your party's leader decides here.");
                } else rp.run.descend();
                break;
            default:
        }
    }

    /** Reopens the same offer if it was closed without choosing, rather than rolling a new one. */
    private static void offer(RunPlayer rp, Room room, boolean done, String spent) {
        if (done) {
            tell(rp.entity(), spent);
            return;
        }
        Choice c = rp.offers.get(room.index);
        if (c == null) {
            c = room.type == RoomType.REST ? Offers.rest(rp, room) : room.type == RoomType.EVENT ? Offers.mystery(rp, room) : Offers.cache(rp, room);
            // Rest and event cards show live values, so only caches are kept.
            if (room.type == RoomType.TREASURE || room.type == RoomType.SECRET) rp.offers.put(room.index, c);
        }
        rp.open(c);
    }

    public static void onStaff(EntityPlayerMP p, ItemRiftWeapon item) {
        RunPlayer rp = find(p);
        if (rp != null && item.type == rp.build.weapon().type) Abilities.staff(rp, item);
    }

    public static void onBow(EntityPlayerMP p, int drawn) {
        RunPlayer rp = find(p);
        if (rp != null) Abilities.bow(rp, drawn);
    }

    public static void onPacket(EntityPlayerMP p, int type, NBTTagCompound t) {
        RunPlayer rp = find(p);
        if (type == Net.ACTION) {
            action(p, t);
            return;
        }
        if (rp == null || !rp.present()) return;
        switch (type) {
            case Net.PICK: rp.pick(t.getInteger("id"), t.getInteger("i")); break;
            case Net.DISMISS: rp.dismiss(t.getInteger("id")); break;
            case Net.SKILL: Abilities.use(rp, t.getInteger("slot")); break;
            case Net.DASH: Abilities.dash(rp, t.getFloat("dir")); break;
            case Net.PENDING:
                rp.choice = null;
                rp.openPending();
                break;
            default:
        }
    }

    // ---- altar menu

    static void openMenu(EntityPlayerMP p) {
        AT_ALTAR.add(p.getUniqueID());
        sendMenu(p);
    }

    private static void sendMenu(EntityPlayerMP p) {
        NBTTagCompound t = Profile.load(p).menu();
        List<String> names = new ArrayList<String>();
        for (UUID id : party(p.getUniqueID())) {
            EntityPlayerMP m = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
            if (m != null) names.add(m.getName());
        }
        t.setTag("party", Profile.strings(names));
        t.setBoolean("leader", isLeader(p.getUniqueID()));
        t.setBoolean("inRun", runOf(p.getUniqueID()) != null);
        t.setBoolean("resume", runOf(p.getUniqueID()) != null);
        t.setString("daily", today());
        Net.send(p, Net.MENU, t);
    }

    private static void action(EntityPlayerMP p, NBTTagCompound t) {
        if (!AT_ALTAR.contains(p.getUniqueID())) return;
        String a = t.getString("a");
        int i = t.getInteger("i");
        Profile f = Profile.load(p);
        if (a.equals("class")) {
            PlayerClass c = PlayerClass.byName(t.getString("s"));
            if (!f.owns(c)) {
                if (f.shards < c.unlockCost) return;
                f.shards -= c.unlockCost;
                f.unlocked |= 1 << c.ordinal();
            }
            f.cls = c;
        } else if (a.equals("buy")) {
            if (i < 0 || i >= MetaUpgrade.values().length) return;
            int cost = MetaUpgrade.values()[i].cost(f.upgrades[i]);
            if (cost < 0 || f.shards < cost) return;
            f.shards -= cost;
            f.upgrades[i]++;
        } else if (a.equals("pact")) {
            if (i < 0 || i >= Pact.values().length) return;
            f.pacts[i] = Math.max(0, Math.min(Pact.values()[i].maxRank, t.getInteger("v")));
        } else if (a.equals("start") || a.equals("daily")) {
            String seed = t.getString("s");
            start(p, seed.length() > 32 ? seed.substring(0, 32) : seed, a.equals("daily"));
            return;
        } else if (a.equals("abandon")) {
            RunPlayer rp = find(p);
            if (rp != null) rp.run.abandon(rp);
            return;
        } else if (!a.equals("refresh")) {
            return;
        }
        f.save(p);
        sendMenu(p);
    }

    // ---- parties

    static List<UUID> party(UUID id) {
        List<UUID> l = PARTIES.get(id);
        if (l != null) return l;
        l = new ArrayList<UUID>();
        l.add(id);
        return l;
    }

    static boolean isLeader(UUID id) {
        return party(id).get(0).equals(id);
    }

    private static boolean leaderAway(UUID id, Run run) {
        RunPlayer l = run.player(party(id).get(0));
        return l == null || !l.present();
    }

    static String invite(EntityPlayerMP from, EntityPlayerMP to) {
        if (from == to) return "You are already in your own party.";
        if (!isLeader(from.getUniqueID())) return "Only the leader can invite.";
        if (party(from.getUniqueID()).size() >= PARTY_LIMIT) return "Your party is full.";
        if (PARTIES.containsKey(to.getUniqueID())) return to.getName() + " is already in a party.";
        INVITES.put(to.getUniqueID(), from.getUniqueID());
        tell(to, from.getName() + " wants company going down. Type /rift accept to join them.");
        return "Invited " + to.getName() + ".";
    }

    static String accept(EntityPlayerMP p) {
        UUID leader = INVITES.remove(p.getUniqueID());
        if (leader == null) return "Nobody has invited you.";
        if (PARTIES.containsKey(p.getUniqueID())) return "Leave your current party first.";
        List<UUID> l = party(leader);
        if (l.size() >= PARTY_LIMIT) return "That party is full.";
        l.add(p.getUniqueID());
        for (UUID id : l) PARTIES.put(id, l);
        for (UUID id : l) {
            EntityPlayerMP m = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
            if (m != null && m != p) tell(m, p.getName() + " joined your party.");
        }
        return "You joined the party.";
    }

    static String leaveParty(EntityPlayerMP p) {
        List<UUID> l = PARTIES.remove(p.getUniqueID());
        if (l == null) return "You are not in a party.";
        l.remove(p.getUniqueID());
        if (l.size() < 2) for (UUID id : new ArrayList<UUID>(l)) PARTIES.remove(id);
        return "You left the party.";
    }

    static void tell(EntityPlayerMP p, String s) {
        p.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "[Riftfall] " + EnumChatFormatting.GRAY + s));
    }
}
