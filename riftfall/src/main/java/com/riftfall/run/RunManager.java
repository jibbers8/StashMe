package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;
import com.riftfall.core.Pact;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Room;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.net.Net;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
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
    private static final Set<UUID> READY = new HashSet<UUID>();
    /** The floor each run was on when it was last written to disk. */
    private static final Map<Run, Integer> WRITTEN = new IdentityHashMap<Run, Integer>();

    private RunManager() {}

    public static void reset() {
        RUNS.clear();
        SWEEPING.clear();
        PARTIES.clear();
        INVITES.clear();
        AT_ALTAR.clear();
        READY.clear();
        WRITTEN.clear();
        Hub.open();
    }

    static Run runOf(UUID id) {
        for (Run r : RUNS) if (r.player(id) != null && !r.ended()) return r;
        return null;
    }

    static RunPlayer find(EntityPlayerMP p) {
        Run r = runOf(p.getUniqueID());
        return r == null ? Hub.practising(p) : r.player(p.getUniqueID());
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
        write();
        try {
            Hub.tick();
        } catch (RuntimeException e) {
            Riftfall.LOG.error("The Staff Room failed, so the dummy is put away for a while", e);
            Hub.mend();
        }
        for (Iterator<Run> it = SWEEPING.iterator(); it.hasNext(); ) if (it.next().sweep()) it.remove();
    }

    /** Anything that changes what a killed game would come back to goes to disk at once. */
    private static void write() {
        boolean changed = false;
        for (Run r : RUNS) {
            Integer n = WRITTEN.put(r, r.floor());
            changed |= n == null || n != r.floor();
            // Whoever has been down may go again without finding a frame first.
            if (n == null) for (RunPlayer p : r.everyone()) AT_ALTAR.add(p.uuid);
        }
        for (Run r : new ArrayList<Run>(WRITTEN.keySet())) {
            if (RUNS.contains(r)) continue;
            WRITTEN.remove(r);
            changed = true;
            for (RunPlayer p : r.everyone()) {
                READY.remove(p.uuid);
                // Friends who walked out earlier are waiting to hear that everybody is back.
                for (UUID id : party(p.uuid)) push(id);
            }
        }
        if (changed) Hub.flush();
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
        if (runOf(leader.getUniqueID()) != null) return;
        if (!isLeader(leader.getUniqueID())) {
            refuse(leader, "Only your party's leader can start a shift.");
            return;
        }
        List<EntityPlayerMP> team = new ArrayList<EntityPlayerMP>();
        // Everybody is asked first: nobody's unfinished shift is to be given up for one that does not start.
        for (UUID id : party(leader.getUniqueID())) {
            EntityPlayerMP p = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
            if (p == null) continue;
            if (Backup.exists(p) && !Hub.on() || runOf(id) != null || p.isDead || p.isPlayerSleeping()) {
                refuse(leader, p == leader ? "You cannot go down just now." : p.getName() + (runOf(id) != null ? " is still down there." : " cannot come just now."));
                return;
            }
            team.add(p);
        }
        if (Hub.on()) for (EntityPlayerMP p : team) {
            Hub.leave(p);
            settle(p);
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
            for (EntityPlayerMP p : team) READY.remove(p.getUniqueID());
        } catch (RuntimeException e) {
            Riftfall.LOG.error("Could not start a run", e);
            RUNS.remove(run);
            RunStore.get().remove(run.id);
            for (EntityPlayerMP p : team) {
                RunPlayer.clearAttributes(p);
                Backup.restore(p);
                Net.send(p, Net.END, null);
                refuse(p, "The way down would not open. The log says why.");
            }
        }
    }

    /** Says no on the menu the player is looking at, and in chat for whoever typed a command. */
    private static void refuse(EntityPlayerMP p, String why) {
        tell(p, why);
        if (!AT_ALTAR.contains(p.getUniqueID())) return;
        NBTTagCompound t = menu(p);
        t.setString("note", why);
        Net.send(p, Net.MENU, t);
    }

    /** Pays out a saved run that its owner is walking away from, as if they had been laid to rest in it. */
    private static void settle(EntityPlayerMP p) {
        if (!Backup.exists(p)) return;
        NBTTagCompound saved = RunStore.get().findFor(p.getUniqueID());
        // Whatever is wrong with what was saved, it must not stand between anybody and their belongings.
        if (saved != null) try {
            Profile f = Profile.load(p);
            f.shards += worth(saved);
            f.runs++;
            f.bestFloor = Math.max(f.bestFloor, saved.getInteger("floor") + 1);
            f.felled |= saved.getInteger("felled");
            if (saved.getBoolean("victorious")) {
                f.wins++;
                f.maxHeat = Math.max(f.maxHeat, Pact.totalHeat(saved.getIntArray("pacts")));
            }
            f.save(p);
        } catch (RuntimeException e) {
            Riftfall.LOG.error("Could not pay for a saved run", e);
        }
        RunStore.get().leave(p.getUniqueID());
        RunPlayer.clearAttributes(p);
        Backup.restore(p);
    }

    private static int worth(NBTTagCompound run) {
        return Run.seeds(run.getInteger("rooms"), run.getInteger("elites"), run.getInteger("bosses"), Pact.totalHeat(run.getIntArray("pacts")),
                run.getBoolean("victorious") ? Scaling.Outcome.VICTORY : Scaling.Outcome.DEATH);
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
            tell(p, "Your party finished without you. You earned " + owed + " seeds.");
            // Together, or a game killed now could owe it again.
            Hub.flush();
        }
        Run live = runOf(p.getUniqueID());
        if (Hub.on()) {
            arrive(p, live);
            return;
        }
        if (!Backup.exists(p)) {
            if (live == null) RunStore.get().leave(p.getUniqueID());
            return;
        }
        if (live != null) {
            live.join(live.player(p.getUniqueID()));
            return;
        }
        if (resume(p)) {
            tell(p, "Your shift resumes at the start of the floor.");
            return;
        }
        settle(p);
        tell(p, "Your shift could not be recovered, but your belongings are safe.");
    }

    private static boolean resume(EntityPlayerMP p) {
        NBTTagCompound saved = Backup.exists(p) ? RunStore.get().findFor(p.getUniqueID()) : null;
        if (saved == null) return false;
        Hub.leave(p);
        Run run = null;
        try {
            run = Run.load(saved, freeSlot());
            for (RunPlayer q : run.everyone()) if (q.online() != null) Hub.leave(q.online());
            RUNS.add(run);
            run.enterFloor(run.floor());
            return true;
        } catch (RuntimeException e) {
            Riftfall.LOG.error("Could not resume a saved run", e);
            if (run == null) return false;
            RUNS.remove(run);
            // The caller sees to p.
            for (RunPlayer q : run.everyone()) if (q.online() != null && q.online() != p) settle(q.online());
            return false;
        }
    }

    /** In the hub nothing starts by itself: the menu comes first and offers whatever was left unfinished. */
    private static void arrive(EntityPlayerMP p, Run live) {
        AT_ALTAR.add(p.getUniqueID());
        EntityPlayerMP host = MinecraftServer.getServer().getConfigurationManager().getPlayerByUsername(MinecraftServer.getServer().getServerOwner());
        if (host != null && host != p && !PARTIES.containsKey(p.getUniqueID())) {
            List<UUID> l = party(host.getUniqueID());
            if (l.size() < PARTY_LIMIT) join(p, l);
        }
        if (live != null) {
            sendMenu(p, true);
            live.join(live.player(p.getUniqueID()));
            return;
        }
        boolean unfinished = Backup.exists(p) && RunStore.get().findFor(p.getUniqueID()) != null;
        if (!unfinished) settle(p);
        Hub.strip(p);
        Hub.park(p);
        sendMenu(p, false);
        pushParty(p);
    }

    static void onLogout(EntityPlayerMP p) {
        READY.remove(p.getUniqueID());
        INVITES.remove(p.getUniqueID());
        Hub.forget(p);
        if (runOf(p.getUniqueID()) != null) return;
        List<UUID> others = new ArrayList<UUID>(party(p.getUniqueID()));
        if (Hub.on()) leaveParty(p);
        for (UUID id : others) if (!id.equals(p.getUniqueID())) push(id);
    }

    private static void push(UUID id) {
        EntityPlayerMP m = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
        if (m != null && AT_ALTAR.contains(id)) sendMenu(m, true);
    }

    /** Lets the rest of the party see a change on their own screens. */
    private static void pushParty(EntityPlayerMP p) {
        for (UUID id : party(p.getUniqueID())) if (!id.equals(p.getUniqueID())) push(id);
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
                if (rp.pending.isEmpty()) tell(p, "Your graft has already taken.");
                else rp.openPending();
                break;
            case SHOP: rp.open(Offers.shop(rp, room)); break;
            case FORGE: rp.open(Offers.forge(rp, room)); break;
            case FONT: offer(rp, room, done, "The fountain is empty. You had it."); break;
            case MYSTERY: offer(rp, room, done, "This Help Point has helped you."); break;
            case CACHE: offer(rp, room, done, "This locker is empty."); break;
            case PORTAL:
                // Under one of the great ones there is also a way home.
                if (!Scaling.great(rp.run.floor())) rp.run.descend();
                else if (isLeader(p.getUniqueID()) || leaderAway(p.getUniqueID(), rp.run)) rp.open(Offers.portal(rp));
                else tell(p, "Your party's leader decides here.");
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

    public static void onPacket(EntityPlayerMP p, int type, NBTTagCompound t) {
        // It waited its turn, and they may have left or died since: nothing done to what is left of them would be kept.
        if (MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(p.getUniqueID()) != p) return;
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
            case Net.HANDS: rp.arms.input(t); break;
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
        sendMenu(p, false);
    }

    /** With push the client refreshes a menu that is open but does not open one that is not. */
    private static void sendMenu(EntityPlayerMP p, boolean push) {
        NBTTagCompound t = menu(p);
        t.setBoolean("push", push);
        Net.send(p, Net.MENU, t);
    }

    private static NBTTagCompound menu(EntityPlayerMP p) {
        NBTTagCompound t = Profile.load(p).menu();
        NBTTagList members = new NBTTagList();
        List<UUID> party = party(p.getUniqueID());
        for (UUID id : party) {
            EntityPlayerMP m = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
            if (m == null) continue;
            NBTTagCompound x = new NBTTagCompound();
            x.setString("name", m.getName());
            x.setString("cls", Profile.load(m).cls.name());
            x.setBoolean("ready", READY.contains(id));
            x.setBoolean("leader", id.equals(party.get(0)));
            x.setBoolean("you", m == p);
            x.setBoolean("below", runOf(id) != null);
            members.appendTag(x);
        }
        t.setTag("members", members);
        t.setBoolean("leader", isLeader(p.getUniqueID()));
        t.setBoolean("inRun", runOf(p.getUniqueID()) != null);
        t.setBoolean("hub", Hub.on());
        t.setString("daily", today());
        t.setTag("last", Hub.last(p));
        NBTTagCompound saved = Hub.on() && runOf(p.getUniqueID()) == null && Backup.exists(p) ? RunStore.get().findFor(p.getUniqueID()) : null;
        if (saved != null) {
            NBTTagCompound x = new NBTTagCompound();
            NBTTagList l = saved.getTagList("players", 10);
            for (int i = 0; i < l.tagCount(); i++) if (l.getCompoundTagAt(i).getString("uuid").equals(p.getUniqueID().toString())) x.setString("cls", l.getCompoundTagAt(i).getString("cls"));
            x.setInteger("floor", saved.getInteger("floor"));
            x.setInteger("time", saved.getInteger("time"));
            x.setInteger("worth", worth(saved));
            t.setTag("saved", x);
        }
        return t;
    }

    private static void action(EntityPlayerMP p, NBTTagCompound t) {
        String a = t.getString("a");
        if (a.equals("unstick")) {
            RunPlayer rp = find(p);
            if (rp != null && runOf(p.getUniqueID()) != null) rp.run.unstick(rp);
            return;
        }
        if (a.equals("abandon")) {
            // Always allowed: the rest of a party may never have opened a menu.
            RunPlayer rp = find(p);
            if (rp == null || runOf(p.getUniqueID()) == null) return;
            rp.run.abandon(rp);
            if (runOf(p.getUniqueID()) == null) Hub.flush();
            push(p.getUniqueID());
            pushParty(p);
            return;
        }
        if (!AT_ALTAR.contains(p.getUniqueID())) return;
        int i = t.getInteger("i");
        Profile f = Profile.load(p);
        if (a.equals("class")) {
            if (runOf(p.getUniqueID()) != null) return;
            PlayerClass c = PlayerClass.byName(t.getString("s"));
            if (!f.owns(c)) {
                if (f.shards < c.unlockCost) return;
                f.shards -= c.unlockCost;
                f.unlocked |= 1 << c.ordinal();
            }
            f.cls = c;
        } else if (a.equals("buy")) {
            Unlock u = Unlocks.get(t.getString("s"));
            if (u == null || f.grown.contains(u.id) || f.shards < u.cost || !u.ready(f)) return;
            f.shards -= u.cost;
            f.grown.add(u.id);
            f.fresh.add(u.id);
        } else if (a.equals("noted")) {
            f.refund = 0;
        } else if (a.equals("tool")) {
            if (!f.setTool(f.cls, t.getString("s"))) return;
        } else if (a.equals("skill")) {
            if (!f.setSkill(f.cls, t.getString("s"))) return;
        } else if (a.equals("pact")) {
            if (i < 0 || i >= Pact.values().length) return;
            f.pacts[i] = Math.max(0, Math.min(Pact.values()[i].maxRank, t.getInteger("v")));
        } else if (a.equals("start") || a.equals("daily")) {
            String seed = t.getString("s");
            start(p, seed.length() > 32 ? seed.substring(0, 32) : seed, a.equals("daily"));
            return;
        } else if (a.equals("resume")) {
            if (runOf(p.getUniqueID()) != null) return;
            if (!isLeader(p.getUniqueID())) refuse(p, "Only your party's leader can start a shift.");
            else if (!resume(p)) {
                settle(p);
                refuse(p, "That shift could not be picked up again.");
            }
            return;
        } else if (a.equals("ready")) {
            if (i != 0) READY.add(p.getUniqueID());
            else READY.remove(p.getUniqueID());
        } else if (!a.equals("refresh")) {
            return;
        }
        f.save(p);
        // What is in their hands is no longer what they would be given.
        if (a.equals("class") || a.equals("tool") || a.equals("skill")) Hub.leave(p);
        sendMenu(p, a.equals("ready") || a.equals("class"));
        if (a.equals("ready") || a.equals("class")) pushParty(p);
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
        join(p, l);
        for (UUID id : l) {
            EntityPlayerMP m = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(id);
            if (m != null && m != p) tell(m, p.getName() + " joined your party.");
        }
        push(p.getUniqueID());
        pushParty(p);
        return "You joined the party.";
    }

    private static void join(EntityPlayerMP p, List<UUID> l) {
        l.add(p.getUniqueID());
        for (UUID id : l) PARTIES.put(id, l);
    }

    static String leaveParty(EntityPlayerMP p) {
        List<UUID> l = PARTIES.remove(p.getUniqueID());
        if (l == null) return "You are not in a party.";
        l.remove(p.getUniqueID());
        READY.remove(p.getUniqueID());
        push(p.getUniqueID());
        for (UUID id : l) push(id);
        if (l.size() < 2) for (UUID id : new ArrayList<UUID>(l)) PARTIES.remove(id);
        return "You left the party.";
    }

    static void tell(EntityPlayerMP p, String s) {
        p.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "[Riftfall] " + EnumChatFormatting.GRAY + s));
    }
}
