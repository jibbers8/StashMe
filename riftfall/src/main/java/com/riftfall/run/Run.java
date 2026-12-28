package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.block.BlockRift;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.City;
import com.riftfall.core.FloorGenerator;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Fx;
import com.riftfall.core.Pact;
import com.riftfall.core.Patron;
import com.riftfall.core.RewardType;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;
import com.riftfall.core.RoomType;
import com.riftfall.core.Scaling;
import com.riftfall.core.Shape;
import com.riftfall.core.StaffRoom;
import com.riftfall.core.Stat;
import com.riftfall.core.Unlock;
import com.riftfall.core.Unlocks;
import com.riftfall.core.Words;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.RiftDamage;
import com.riftfall.net.Net;
import com.riftfall.world.Palette;
import com.riftfall.world.RiftTeleporter;
import com.riftfall.world.RoomBuilder;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** One party's descent, from entering the Rift until they leave it. */
public final class Run {
    static final int N_NORMAL = 0, N_CRIT = 1, N_BURN = 2, N_CHAIN = 3, N_BLEED = 4, N_HEAL = 5, N_HURT = 6, N_EXECUTE = 7, N_DODGE = 8, N_GOLD = 9, N_BLOCKED = 10, N_HELD = 11;

    /** An area that does something at an interval until it expires. */
    abstract static class Zone {
        final double x, z, radius;
        int ticks;
        final int interval;
        boolean hostile;

        Zone(double x, double z, double radius, int ticks, int interval) {
            this.x = x;
            this.z = z;
            this.radius = radius;
            this.ticks = ticks;
            this.interval = interval;
        }

        abstract void pulse();
    }

    private static final class Task {
        final int at;
        final Fight fight;
        final Runnable action;

        Task(int at, Fight fight, Runnable action) {
            this.at = at;
            this.fight = fight;
            this.action = action;
        }
    }

    final String id;
    final int slot;
    final long seed;
    final String seedLabel;
    public final int[] pacts;
    /** Ticks since the run started. */
    public int time;
    /** What the last wave was built round, so that the next is something else. */
    com.riftfall.core.Waves.Recipe lastWave;
    int kills, elites, roomsCleared, bosses;
    /** A bit for each floor whose boss is gone. */
    int felled;
    boolean victorious;
    /** Nobody is left standing, and all there is to do is wait for the end. */
    private boolean fell;
    private static final int LEAST_SEEDS = 20;
    /** Kinds of place somebody here has grown, or null for all of them, and those nobody has seen yet. */
    private Set<String> places;
    private final List<String> due = new ArrayList<String>();

    private final Map<UUID, RunPlayer> players = new LinkedHashMap<UUID, RunPlayer>();
    private int floor;
    private FloorLayout layout;
    private Palette palette;
    private BlockPos origin;
    private RoomPlan[] plans;
    /** The room everybody is in, what they have come through to get to it, and what they came from, until the door has shut on that. */
    private Room here;
    private final List<Room> been = new ArrayList<Room>(), behind = new ArrayList<Room>();
    private Fight fight;
    private final Flytraps traps = new Flytraps(this);
    private boolean ended;
    private final Deque<Room> toBuild = new ArrayDeque<Room>();
    private final Deque<BlockPos> toClear = new ArrayDeque<BlockPos>();
    /** Building a room is felt, so there is a little time between one and the next, and between the last door shutting and what is behind it going. */
    private static final int BUILD_GAP = 7, SHUT = 26, REVEAL = 124;
    /** After the last of a room has fallen: the notes, the words, the doors, and what is owed. The doors do not make anybody wait who is already there. */
    private static final int NOTES = 18, WORDS = 22, OPEN = 28, GROW = 34;
    private int buildAt, leaveAt, openAt = -1;
    /** Until when nobody is told what is waiting for them. */
    private int hushed;
    private int spoken, spokenAt = -1, joltAt;
    private final List<Task> tasks = new ArrayList<Task>();
    private final List<Zone> zones = new ArrayList<Zone>();
    private int descendAt = -1;
    private static final int RING_COOLDOWN = 20 * 14, RING_RANGE = 10;
    /** When each bell rope was last pulled. */
    private final Map<BlockPos, Integer> rung = new java.util.HashMap<BlockPos, Integer>();
    private Scaling.Outcome finishing;
    private int finishAt;

    Run(String id, int slot, long seed, String seedLabel, int[] pacts) {
        this.id = id;
        this.slot = slot;
        this.seed = seed;
        this.seedLabel = seedLabel;
        this.pacts = Arrays.copyOf(pacts, Pact.values().length);
    }

    /** Whether it is only the corner of the Staff Room that nobody minds being hit in. Nothing in it counts and none of it is kept. */
    private boolean practice;
    private EntityRiftMob dummy;

    static Run practice(BlockPos origin, Room room, RoomPlan plan) {
        Run r = new Run("practice", -1, 1, "", new int[0]);
        r.practice = true;
        r.origin = origin;
        r.palette = Palette.STAFF_ROOM;
        r.here = room;
        r.plans = new RoomPlan[]{plan};
        r.fight = new Fight(r, room);
        return r;
    }

    /** In place of a {@link #tick}. */
    void practise() {
        time++;
        if (dummy == null || dummy.isDead || !world().loadedEntityList.contains(dummy)) {
            fight.abort();
            fight = new Fight(this, here);
            dummy = fight.dummy(fight.centerX() + StaffRoom.DUMMY_X, fight.centerZ() + StaffRoom.DUMMY_Z);
        }
        for (RunPlayer p : present()) {
            p.tick();
            if (p.ult < 100) p.ult = Math.min(100, p.ult + .4f);
            if (p.vented != p.damageDone) {
                p.vented = p.damageDone;
                p.ventedAt = time;
            } else if (time - p.ventedAt > 100) p.vented = p.damageDone = 0;
        }
        runTasks();
        for (Zone z : new ArrayList<Zone>(zones)) {
            if (z.ticks % z.interval == 0) z.pulse();
            if (--z.ticks <= 0) zones.remove(z);
        }
    }

    void leave(RunPlayer p) {
        players.remove(p.uuid);
        // Time stands still in here while nobody is about, and nothing half done is to go off for whoever comes next.
        if (players.isEmpty()) {
            tasks.clear();
            zones.clear();
        }
    }

    boolean practising() {
        return practice;
    }

    /** Takes the dummy away. */
    void close() {
        fight.abort();
        if (dummy != null) dummy.setDead();
    }

    // ---- accessors

    public WorldServer world() {
        return MinecraftServer.getServer().worldServerForDimension(Riftfall.dimension);
    }

    public boolean ended() {
        return ended;
    }

    public int floor() {
        return floor;
    }

    public int act() {
        return Scaling.act(floor);
    }

    public double floorY() {
        return RoomBuilder.Y;
    }

    /** Height of the ground under a point, or of the doorsteps where there is none. */
    public double floorY(double x, double z) {
        Room r = roomAt(x, z);
        if (r == null) return RoomBuilder.Y;
        BlockPos c = centerOf(r);
        int dx = (int) Math.floor(x) - c.getX(), dz = (int) Math.floor(z) - c.getZ();
        RoomPlan p = plan(r);
        int f = p.floorOr(dx, dz, 0);
        return RoomBuilder.Y + f + (RoomPlan.step(p.at(dx, f, dz)) ? .5 : 0);
    }

    RoomPlan plan(Room r) {
        if (plans[r.index] == null) plans[r.index] = new RoomPlan(r, act());
        return plans[r.index];
    }

    /** Where a room's reward or way down stands. */
    BlockPos focusOf(Room r) {
        RoomPlan p = plan(r);
        return centerOf(r).add(p.focusX, RoomBuilder.Y + p.floorOr(p.focusX, p.focusZ, 0), p.focusZ);
    }

    public Fight fight() {
        return fight;
    }

    FloorLayout layout() {
        return layout;
    }

    public RunPlayer player(UUID id) {
        return players.get(id);
    }

    Collection<RunPlayer> everyone() {
        return players.values();
    }

    void add(RunPlayer p) {
        players.put(p.uuid, p);
    }

    /** Players who are in the Rift and on their feet. */
    public List<RunPlayer> fighters() {
        List<RunPlayer> l = new ArrayList<RunPlayer>();
        for (RunPlayer p : players.values()) if (p.standing()) l.add(p);
        return l;
    }

    List<RunPlayer> present() {
        List<RunPlayer> l = new ArrayList<RunPlayer>();
        for (RunPlayer p : players.values()) if (p.present()) l.add(p);
        return l;
    }

    public RunPlayer nearest(double x, double z, double range) {
        RunPlayer best = null;
        for (RunPlayer p : players.values()) {
            if (!p.targetable()) continue;
            double d = Combat.flat(p.entity(), x, z);
            if (d < range) {
                range = d;
                best = p;
            }
        }
        return best;
    }

    BlockPos centerOf(Room r) {
        return RoomBuilder.center(origin, r);
    }

    Room roomAt(double x, double z) {
        if (practice) return here;
        int gx = (int) Math.floor((x - origin.getX()) / FloorLayout.CELL), gz = (int) Math.floor((z - origin.getZ()) / FloorLayout.CELL);
        return layout.at(gx, gz);
    }

    int heat() {
        return Pact.totalHeat(pacts);
    }

    // ---- floors

    void enterFloor(int n) {
        while (!toClear.isEmpty()) RoomBuilder.clear(world(), toClear.poll());
        // Floors take turns between two sites.
        if (layout != null) for (Room r : layout.standing()) toClear.add(centerOf(r));
        toBuild.clear();
        tasks.clear();
        zones.clear();
        traps.clear();
        rung.clear();
        fight = null;
        descendAt = openAt = -1;
        hushed = 0;

        floor = n;
        if (n == 0) survey();
        layout = FloorGenerator.generate(seed, n, places, due);
        listen(1);
        palette = Palette.on(n);
        origin = new BlockPos(slot * 2048, 0, (n % 2) * 1200);
        plans = new RoomPlan[layout.rooms.size()];
        been.clear();
        behind.clear();
        buildAt = 0;
        Room start = here = layout.start();
        raise(start);
        gates(start, true);
        ahead();

        for (RunPlayer p : players.values()) {
            p.claimed.clear();
            p.shelves.clear();
            p.offers.clear();
            p.choice = null;
            p.phoenixUsed = false;
            p.rerolls = p.build.habit("habit_second_look") ? 2 : 1;
            p.rand = new Random(seed * 31 + n * 1009L + p.build.cls.ordinal());
            if (p.online() != null) join(p);
        }
        been.add(start);
        syncMap();
        String act = floor >= Scaling.STORY_FLOORS ? "Endless " + (floor - Scaling.STORY_FLOORS + 1) : "Floor " + (floor + 1) + " of " + Scaling.STORY_FLOORS;
        for (RunPlayer p : present())
            title(p, City.floor(floor), act + ". " + (floor == 0 && shifts(p) == 0 ? "The switch for all of it is at the bottom." : layout.steps.size() - 2 + " rooms, then the boss."), 0xF0CF8A);
        // The city has the last word, once its name has faded.
        final int here = floor;
        later(100, new Runnable() {
            @Override
            public void run() {
                if (floor == here) for (RunPlayer p : present()) title(p, "", City.arrival(here, p.name, shifts(p)), City.VOICE);
            }
        });
        sproutLater(130);
        toll(Math.min(9, floor + 1), 1f);
        RunStore.get().put(id, save());
    }

    /** How many times somebody has been down before this. */
    private static int shifts(RunPlayer p) {
        return Profile.load(p.online()).runs;
    }

    /**
     * The doors of the next step lean towards what the party already has: two boon rooms in three to one of its systems, and
     * all of them once it follows as many as it is going to.
     */
    private void listen(int depth) {
        final int[] heard = new int[Patron.values().length];
        int followed = 0;
        for (RunPlayer p : players.values())
            for (Patron x : Patron.values()) heard[x.ordinal()] += p.build.patronCount(x);
        for (int n : heard) if (n > 0) followed++;
        List<Patron> best = new ArrayList<Patron>(Arrays.asList(Patron.values()));
        java.util.Collections.sort(best, new java.util.Comparator<Patron>() {
            @Override
            public int compare(Patron a, Patron b) {
                return heard[b.ordinal()] - heard[a.ordinal()];
            }
        });
        best = best.subList(0, Math.min(3, followed));
        boolean settled = followed >= Boons.FOLLOWED;
        Random rand = new Random(seed * 17 + floor * 101L + depth);
        List<Room> step = layout.steps.get(depth);
        Set<Patron> taken = java.util.EnumSet.noneOf(Patron.class);
        for (Room r : step) if (r.patron != null) taken.add(r.patron);
        for (Room r : step) {
            int skip = rand.nextInt(3), next = rand.nextInt(3);
            if (r.patron == null || best.isEmpty() || (settled ? best.contains(r.patron) : skip == 0)) continue;
            for (int i = 0; i < best.size(); i++) {
                Patron x = best.get((next + i) % best.size());
                // Two doors never lead to the same one.
                if (!taken.add(x)) continue;
                taken.remove(r.patron);
                r.patron = x;
                break;
            }
        }
    }

    /** What the party may come across between them, settled once so that a floor is the same whoever comes back to it. */
    private void survey() {
        places = new TreeSet<String>();
        for (Unlock u : Unlocks.of(Unlock.Kind.PLACES))
            for (RunPlayer p : players.values()) {
                if (p.build.open(u.holds.get(0))) places.addAll(u.holds);
                if (p.fresh.remove(u.id) && !due.containsAll(u.holds)) due.addAll(u.holds);
            }
    }

    /** What a shift pays. Whoever saw one room through can always afford something. */
    static int seeds(int rooms, int elites, int bosses, int heat, Scaling.Outcome o) {
        return Math.max(rooms > 0 ? LEAST_SEEDS : 0, Scaling.shards(rooms, elites, bosses, heat, o));
    }

    /** Puts a player into the run where the action is, whether they are arriving, returning or resuming. */
    void join(RunPlayer p) {
        EntityPlayerMP e = p.online();
        Room r = here;
        BlockPos c = centerOf(r);
        double[] at = {c.getX() + .5, c.getZ() + .5};
        float yaw = wayOut(r);
        if (r == layout.start() && !Float.isNaN(plan(r).facing)) {
            at[0] += plan(r).focusX;
            at[1] += plan(r).focusZ;
            yaw = plan(r).facing;
        }
        if (r != layout.start()) at = entrance(r);
        // A party stands in a row, not inside one another.
        else if (players.size() > 1) at[0] += 1.5 * new java.util.ArrayList<RunPlayer>(everyone()).indexOf(p) - .75 * (players.size() - 1);
        RiftTeleporter.send(e, Riftfall.dimension, at[0], floorY(), at[1], fight == null ? yaw : yawTo(at[0], at[1], c));
        p.equip();
        p.downed = false;
        p.invuln = 60;
        p.veil = 0;
        e.setInvisible(false);
        p.dashes = p.maxDashes();
        p.changed();
        if (p.carriedHealth >= 0) {
            e.setHealth(Math.max(1, e.getMaxHealth() * p.carriedHealth));
            p.carriedHealth = -1;
        } else if (floor == 0 && time < 5) {
            e.setHealth(e.getMaxHealth());
        }
        Net.send(e, Net.MAP, mapTag());
    }

    /** Looking at a door, not at whichever wall the player happened to face before. */
    private static float wayOut(Room r) {
        for (int d = 0; d < 4; d++) if (r.doors[d] && !r.hidden[d]) return 180 + d * 90;
        return 0;
    }

    private static float yawTo(double x, double z, BlockPos c) {
        return (float) Math.toDegrees(Math.atan2(c.getZ() + .5 - z, c.getX() + .5 - x)) - 90;
    }

    /** Just inside the door it is entered by. */
    private double[] entrance(Room r) {
        BlockPos c = centerOf(r);
        int d = r.entry;
        if (d < 0) for (d = 0; d < 3 && r.next[d] == null; ) d++;
        return new double[]{c.getX() + .5 + Room.DX[d] * (r.halfX - 1), c.getZ() + .5 + Room.DZ[d] * (r.halfZ - 1)};
    }

    /** A bell rope: everything near enough to hear it properly is stunned. Then the bell needs time to settle. */
    void ring(RunPlayer p, BlockPos pos) {
        Integer last = rung.get(pos);
        WorldServer w = world();
        if (last != null && time - last < RING_COOLDOWN) {
            w.playSoundEffect(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, Riftfall.ID + ":rope", .7f, 1.2f);
            w.addBlockEvent(pos, w.getBlockState(pos).getBlock(), 0, 1);
            return;
        }
        rung.put(pos, time);
        w.addBlockEvent(pos, w.getBlockState(pos).getBlock(), 0, 3);
        w.playSoundEffect(pos.getX() + .5, pos.getY() + 4, pos.getZ() + .5, Riftfall.ID + ":toll", 2.5f, 1.35f);
        if (fight == null) return;
        for (EntityRiftMob m : fight.mobs()) {
            double dx = m.posX - pos.getX() - .5, dz = m.posZ - pos.getZ() - .5;
            if (m.kind.boss() || dx * dx + dz * dz > RING_RANGE * RING_RANGE) continue;
            m.stunTicks = Math.max(m.stunTicks, 45);
            w.spawnParticle(EnumParticleTypes.NOTE, m.posX, m.posY + m.height + .3, m.posZ, 3, .3, .1, .3, .6);
        }
    }

    void gates(Room r, boolean closed) {
        RoomBuilder.setGates(world(), centerOf(r), r, palette, closed);
    }

    // ---- from one room to the next

    private void raise(Room r) {
        BlockPos c = centerOf(r);
        // It replaces whatever stood there, which must not be swept away after.
        toClear.remove(c);
        RoomBuilder.build(world(), c, r, plan(r), palette);
        // Its other doors lead nowhere yet, and open they would show the sky at the end of every passage.
        for (int d = 0; d < 4; d++) if (d != r.entry && r.doors[d] && !r.hidden[d]) RoomBuilder.fillDoor(world(), c, r, d, palette.gate);
    }

    /** Has whatever is behind the doors of this room put there, and anything taken away that a crash left beside it. */
    private void ahead() {
        toBuild.addAll(layout.open(here));
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                BlockPos c = centerOf(here).add(x * FloorLayout.CELL, 0, z * FloorLayout.CELL);
                if (layout.at(here.gx + x, here.gz + z) == null && !toClear.contains(c) && RoomBuilder.isBuilt(world(), c)) toClear.add(c);
            }
    }

    /** Somebody has chosen. Everybody goes, the door shuts behind them, and there is no other way it could have gone. */
    private void enter(Room r, RunPlayer first) {
        behind.addAll(layout.standing());
        behind.remove(r);
        here = r;
        been.add(r);
        if (r.depth + 1 < layout.steps.size()) listen(r.depth + 1);
        leaveAt = time + SHUT;
        buildAt = time + 3;
        ahead();
        gates(r, true);
        openAt = -1;
        if (r.entry >= 0) doorway(r, r.entry, Cue.DOOR_SHUT);
        else Cue.DOOR_SHUT.on(first.entity());
        for (RunPlayer p : present()) if (p != first) pullIn(p);
        if (r.type.fight) {
            fight = new Fight(this, r);
            fight.start();
        } else r.cleared = true;
        syncMap();
    }

    /** What is built, what is taken down, and the doors when there is somewhere for them to lead. */
    private void works() {
        if (!behind.isEmpty() && time >= leaveAt) {
            for (Room r : behind) {
                layout.close(r);
                toClear.add(centerOf(r));
            }
            behind.clear();
            // Nothing is on the other side of it now. In the city what shuts is a door, and elsewhere it was only bars.
            if (!palette.city() && here.entry >= 0) RoomBuilder.fillDoor(world(), centerOf(here), here, here.entry, palette.of(RoomPlan.WALL));
            syncMap();
        }
        if (openAt >= 0 && toBuild.isEmpty() && here.cleared && (time >= openAt || atDoor())) unlock();
        if (time < buildAt) return;
        buildAt = time + BUILD_GAP;
        if (!toBuild.isEmpty()) {
            raise(toBuild.poll());
            syncMap();
            if (toBuild.isEmpty() && here.cleared && openAt < 0) openAt = time;
        } else if (!toClear.isEmpty()) {
            RoomBuilder.clear(world(), toClear.poll());
            buildAt = time + 3;
        }
    }

    private void unlock() {
        openAt = -1;
        for (int d = 0; d < 4; d++)
            if (here.next[d] != null && !here.hidden[d]) {
                RoomBuilder.fillDoor(world(), centerOf(here), here, d, Blocks.air.getDefaultState());
                doorway(here, d, Cue.DOOR_OPEN);
            }
        syncMap();
    }

    /** Heard from the door itself. */
    private void doorway(Room r, int d, Cue c) {
        c.at(world(), centerOf(r).getX() + .5 + Room.DX[d] * r.halfX, floorY() + 1.5, centerOf(r).getZ() + .5 + Room.DZ[d] * r.halfZ);
    }

    private boolean atDoor() {
        BlockPos c = centerOf(here);
        for (RunPlayer p : fighters())
            for (int d = 0; d < 4; d++)
                if (here.next[d] != null && Combat.flat(p.entity(), c.getX() + .5 + Room.DX[d] * here.halfX, c.getZ() + .5 + Room.DZ[d] * here.halfZ) < 4) return true;
        return false;
    }

    /** Whether one more voice can be heard this tick. A crowd that is all hit at once does not all cry out. */
    public boolean voice(int most) {
        if (spokenAt != time) {
            spokenAt = time;
            spoken = 0;
        }
        return spoken < most && ++spoken > 0;
    }

    /** Everybody near enough feels it. */
    public void jolt(double x, double z, double degrees, double reach) {
        Show.ground(this, Fx.JOLT, x, z).size(degrees, reach).send();
    }

    private void syncMap() {
        NBTTagCompound t = mapTag();
        for (RunPlayer p : present()) Net.send(p.entity(), Net.MAP, t);
    }

    private NBTTagCompound mapTag() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("ox", origin.getX());
        t.setInteger("oz", origin.getZ());
        NBTTagList l = new NBTTagList();
        for (Room r : layout.standing()) {
            NBTTagCompound x = new NBTTagCompound();
            x.setInteger("i", r.index);
            int doors = 0;
            for (int d = 0; d < 4; d++) if (r.doors[d] && !r.hidden[d]) doors |= 1 << d;
            x.setInteger("x", r.gx);
            x.setInteger("z", r.gz);
            x.setInteger("type", r.type.ordinal());
            x.setInteger("doors", doors);
            x.setInteger("reward", r.reward.ordinal());
            x.setInteger("color", r.patron != null ? r.patron.color : r.reward.color);
            x.setBoolean("cleared", r.cleared);
            x.setInteger("seen", been.contains(r) ? 2 : r.type != RoomType.SECRET || !r.hidden[r.entry] ? 1 : 0);
            if (plans[r.index] != null && !toBuild.contains(r)) {
                int ways = 0;
                for (int d = 0; d < 4; d++) if (r.doors[d]) ways |= 1 << d;
                x.setInteger("ways", ways);
                x.setInteger("shape", r.shape.ordinal());
                x.setInteger("turn", r.turn);
                x.setInteger("variant", r.variant);
                x.setLong("seed", r.decorSeed);
                x.setInteger("hx", r.halfX);
                x.setInteger("hz", r.halfZ);
            }
            l.appendTag(x);
        }
        t.setTag("rooms", l);
        t.setInteger("steps", layout.steps.size());
        NBTTagList way = new NBTTagList();
        for (Room r : been) {
            if (r.type == RoomType.SECRET) continue;
            NBTTagCompound x = new NBTTagCompound();
            x.setInteger("type", r.type.ordinal());
            x.setInteger("reward", r.reward.ordinal());
            x.setInteger("color", r.patron != null ? r.patron.color : r.reward.color);
            way.appendTag(x);
        }
        t.setTag("been", way);
        return t;
    }

    // ---- tick

    void tick() {
        if (ended) return;
        time++;
        if (!anyoneOnline()) {
            suspend();
            return;
        }
        if (finishing != null) {
            if (time == sayAt) sayOver();
            if (time >= finishAt) finish(finishing);
            return;
        }
        works();

        for (RunPlayer p : present()) {
            p.tick();
            track(p);
            if (ended || finishing != null) return;
        }
        runTasks();
        for (Zone z : new ArrayList<Zone>(zones)) {
            if (z.ticks % z.interval == 0) z.pulse();
            if (--z.ticks <= 0) zones.remove(z);
        }
        if (fight != null) fight.tick();
        traps.tick();
        tickDowned();
        if (descendAt >= 0 && time >= descendAt) enterFloor(floor + 1);
    }

    private boolean anyoneOnline() {
        for (RunPlayer p : players.values()) if (p.online() != null) return true;
        return false;
    }

    private void runTasks() {
        List<Task> due = new ArrayList<Task>();
        for (Iterator<Task> it = tasks.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.fight != null && t.fight.over) it.remove();
            else if (time >= t.at) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) if (t.fight == null || !t.fight.over) t.action.run();
    }

    /** Nothing suffocates in here, so somebody shut up in stone would stand there for ever with a fight going on outside. */
    private static final int BURIED = 10;

    /** Whether both halves of a body are inside something. Leaning into a table does not count, and can be walked out of. */
    private boolean buried(EntityPlayerMP e) {
        for (double h = .3; h < 1.8; h += .6) if (open(e, e.posX, e.posY + h, e.posZ)) return false;
        return true;
    }

    private boolean open(EntityPlayerMP e, double x, double y, double z) {
        return world().getCollidingBoundingBoxes(e, new AxisAlignedBB(x - .05, y, z - .05, x + .05, y + .05, z + .05)).isEmpty();
    }

    /** Whether somebody can be put down here: inside a room, on dry floor, with nothing in the way. */
    private boolean stands(EntityPlayerMP e, double x, double z) {
        Room r = roomAt(x, z);
        if (r == null || fight != null && r != here) return false;
        BlockPos c = centerOf(r);
        int dx = (int) Math.floor(x) - c.getX(), dz = (int) Math.floor(z) - c.getZ();
        return Math.abs(dx) < r.halfX && Math.abs(dz) < r.halfZ && plan(r).walkable(dx, dz) && open(e, x, floorY(x, z) + .6, z) && open(e, x, floorY(x, z) + 1.5, z);
    }

    /** Where to put somebody who meant to land there: the nearest floor to it on the way back to where they are, and if there is none, where they are. */
    Vec3 footing(EntityPlayerMP e, double x, double z) {
        double dx = e.posX - x, dz = e.posZ - z, far = Math.sqrt(dx * dx + dz * dz);
        for (double d = 0; d < far; d += .5) {
            double nx = x + dx / far * d, nz = z + dz / far * d;
            if (stands(e, nx, nz)) return new Vec3(nx, floorY(nx, nz), nz);
        }
        return new Vec3(e.posX, e.posY, e.posZ);
    }

    /** Out of the stone, to the nearest floor there is. */
    private void digOut(RunPlayer p) {
        EntityPlayerMP e = p.entity();
        p.buried = 0;
        for (double d = 1; d < 12; d += .5)
            for (int i = 0; i < 16; i++) {
                double x = e.posX + Math.cos(i * Math.PI / 8) * d, z = e.posZ + Math.sin(i * Math.PI / 8) * d;
                if (!stands(e, x, z)) continue;
                RiftTeleporter.move(e, x, floorY(x, z), z, e.rotationYaw, e.rotationPitch);
                p.invuln = Math.max(p.invuln, 10);
                return;
            }
        pullIn(p);
    }

    private void track(RunPlayer p) {
        EntityPlayerMP e = p.entity();
        p.buried = practice || p.downed || !buried(e) ? 0 : p.buried + 1;
        if (p.buried >= BURIED) digOut(p);
        Room r = roomAt(e.posX, e.posZ);
        if (e.posY < RoomBuilder.Y - 11 || r == null) {
            double[] at = entrance(here);
            RiftTeleporter.move(e, at[0], floorY(), at[1], e.rotationYaw, e.rotationPitch);
            e.motionY = 0;
            e.fallDistance = 0;
            if (!p.downed) {
                p.invuln = 0;
                e.hurtResistantTime = 0;
                e.attackEntityFrom(new RiftDamage(null, false, "the drop"), e.getMaxHealth() * .12f);
                p.invuln = 30;
            }
            return;
        }
        BlockPos c = centerOf(r);
        double dx = Math.abs(e.posX - c.getX() - .5), dz = Math.abs(e.posZ - c.getZ() - .5);
        if (dx > r.halfX || dz > r.halfZ) {
            // Some rooms have no walls, so the gates alone would not hold anyone.
            if (fight != null && !p.downed && (dx > r.halfX + 2 || dz > r.halfZ + 2)) pullIn(p);
            return;
        }
        if (r.type == RoomType.SECRET && !been.contains(r)) {
            been.add(r);
            r.cleared = true;
            syncMap();
        }
        for (int d = 0; d < 4 && time % 30 == 0; d++)
            if (r.hidden[d])
                world().spawnParticle(EnumParticleTypes.CRIT_MAGIC, c.getX() + .5 + Room.DX[d] * r.halfX, floorY() + 1.5, c.getZ() + .5 + Room.DZ[d] * r.halfZ, 4, .5, .5, .5, .05);
        if (r == here || r.type == RoomType.SECRET && fight == null || p.downed) return;
        if (fight != null || behind.contains(r)) pullIn(p);
        else if (toBuild.isEmpty() && dx < r.halfX - 2 && dz < r.halfZ - 2) enter(r, p);
    }

    /** For testing: puts everybody in the room before the boss. */
    void toBoss() {
        if (fight != null || !toBuild.isEmpty() || here == layout.boss()) return;
        Room r = layout.steps.get(layout.steps.size() - 2).get(0);
        if (here == r) return;
        behind.addAll(layout.standing());
        layout.put(r, here.gx + 3, here.gz, -1);
        here = r;
        here.cleared = true;
        been.add(r);
        raise(r);
        gates(r, true);
        ahead();
        for (RunPlayer p : present()) pullIn(p);
        syncMap();
    }

    /** For whoever is wedged somewhere: back to the door they came in by, and every way on opened again. */
    void unstick(RunPlayer p) {
        if (ended || finishing != null || p.downed || !p.present()) return;
        if (fight == null && here.cleared && toBuild.isEmpty()) unlock();
        if (here != layout.start()) pullIn(p);
        else {
            BlockPos c = centerOf(here);
            double x = c.getX() + .5 + plan(here).focusX, z = c.getZ() + .5 + plan(here).focusZ;
            RiftTeleporter.move(p.entity(), x, floorY(x, z), z, p.entity().rotationYaw, 0);
        }
        syncMap();
    }

    /** Nobody has been able to get at anybody for a long while, wherever the enemies were put. Whoever is left goes back to the way in. */
    void gather() {
        for (RunPlayer p : fighters()) pullIn(p);
        announce("", "There you are. We had lost sight of you.", City.VOICE);
    }

    /** To where everybody came in, and looking at the trouble. */
    private void pullIn(RunPlayer p) {
        EntityPlayerMP e = p.entity();
        double[] at = entrance(here);
        RiftTeleporter.move(e, at[0], floorY(), at[1], yawTo(at[0], at[1], centerOf(here)), 0);
        p.invuln = Math.max(p.invuln, 30);
    }

    private void tickDowned() {
        for (RunPlayer p : present()) {
            if (!p.downed) continue;
            EntityPlayerMP e = p.entity();
            int helpers = 0;
            for (RunPlayer o : fighters()) if (o.entity().getDistanceToEntity(e) < 2.5) helpers++;
            if (helpers > 0) {
                p.revive += helpers / 60f;
                world().spawnParticle(EnumParticleTypes.HEART, e.posX, e.posY + 1, e.posZ, 1, .3, .3, .3, 0);
                if (p.revive >= 1) {
                    p.getUp(.4f);
                    title(p, "Back on your feet", "", 0x7FE3FF);
                }
            } else {
                p.revive = Math.max(0, p.revive - .01f);
                if (--p.downTicks <= 0) p.downTicks = 0;
            }
        }
        if (finishing == null && !present().isEmpty() && fighters().isEmpty()) lose();
    }

    void onLethal(RunPlayer p) {
        if (p.downed || finishing != null) {
            p.entity().setHealth(1);
            return;
        }
        if (Combat.cheatDeath(this, p)) return;
        p.goDown();
        world().playSoundAtEntity(p.entity(), Riftfall.ID + ":crack", 1f, 1f);
        Show.on(this, Fx.FALL, p.entity()).size(fighters().isEmpty() ? 1 : 0, 0).send();
        if (fighters().isEmpty()) lose();
        else announce(p.name + " is down!", "Stand near them to help", 0xE0304A);
    }

    private void lose() {
        if (finishing != null) return;
        // Beating the last boss locks in the win; anything after that is for glory.
        end(victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.DEATH, 74);
        fell = true;
        // The last thing the screens will hear, or they would go on as if there were something left to do.
        for (RunPlayer p : present()) Net.send(p.entity(), Net.STATE, stateFor(p));
        // They have to get as far as the floor first.
        sayAt = time + 22;
    }

    private int sayAt = -1;

    private void sayOver() {
        for (RunPlayer p : present()) {
            title(p, victorious ? "Shift complete" : "Shift over", victorious ? "You can lie down now. Nobody will water you." : City.over(floor, new Random(seed + time), p.name), victorious ? 0xFFB627 : 0xE0304A);
        }
    }

    void end(Scaling.Outcome o, int delay) {
        if (finishing != null) return;
        finishing = o;
        finishAt = time + delay;
    }

    // ---- winning rooms

    void fightWon(Fight f) {
        Room r = f.room;
        fight = null;
        r.cleared = true;
        roomsCleared++;
        for (Iterator<Zone> it = zones.iterator(); it.hasNext(); ) if (it.next().hostile) it.remove();
        final boolean boss = r.type == RoomType.BOSS;
        openAt = time + OPEN;
        hushed = time + (boss ? REVEAL - 4 : GROW);
        Show.at(this, Fx.QUIET, 0, 0, 0).size(.3, 0).ticks(boss ? REVEAL : OPEN).send();
        if (boss) {
            bosses++;
            felled |= 1 << floor % Scaling.STORY_FLOORS;
            if (floor == Scaling.STORY_FLOORS - 1) victorious = true;
        }
        final Map<RunPlayer, String> got = new java.util.LinkedHashMap<RunPlayer, String>();
        for (RunPlayer p : present()) {
            if (p.downed) p.getUp(.3f);
            p.healPercent(p.fx.roomHeal() + (boss && pacts[Pact.AUSTERITY.ordinal()] < 2 ? Scaling.bossHeal(floor()) : 0)); // hook: Effects
            p.fx.roomCleared(); // hook: Effects
            got.put(p, reward(p, r));
        }
        if (f.fallen != null && f.fallen.deathTime < 4) f.fallen.hold(boss ? 6 : 8);
        final Room at = r;
        if (boss) {
            felled(f, at);
            sproutLater(170);
        }
        else {
            // Not all at once: first it falls, then there is a note for it, then somebody says so.
            later(NOTES, new Runnable() {
                @Override
                public void run() {
                    for (RunPlayer p : present()) peal(p);
                }
            });
            later(WORDS, new Runnable() {
                @Override
                public void run() {
                    if (here == at) for (RunPlayer p : got.keySet()) if (p.online() != null) title(p, "Room cleared", got.get(p), 0x5FD66B);
                }
            });
            if (r.reward == RewardType.BOON || r.reward == RewardType.RELIC)
                later(GROW, new Runnable() {
                    @Override
                    public void run() {
                        if (here == at) sprout(at, BlockRift.Type.SHRINE);
                    }
                });
        }
        syncMap();
    }

    /** What a boss leaves is what everybody came for, so it gets the room to itself until it is done. */
    private void felled(final Fight f, final Room at) {
        final EntityRiftMob b = f.fallen;
        if (b != null) {
            Show.at(this, Fx.FELLED, b.posX, b.posY, b.posZ).send();
            Cue.FELLED.on(b);
            // It is in no state to finish its sentence.
            announce("", "", 0);
            // Somebody standing under it would see nothing but the inside of it.
            for (RunPlayer p : fighters()) {
                double dx = p.entity().posX - b.posX, dz = p.entity().posZ - b.posZ, d = Math.sqrt(dx * dx + dz * dz), near = b.width / 2 + 6.5;
                if (d < near) Abilities.push(p.entity(), d < .1 ? 1 : dx, dz, Math.min(1.3, .35 + (near - d) * .17), .2);
            }
            final double x = b.posX, y = b.posY + 1, z = b.posZ;
            for (int i = 0; i < 14; i++)
                later(100 + i * 3 / 2, new Runnable() {
                    @Override
                    public void run() {
                        if (here == at) world().spawnEntityInWorld(new com.riftfall.entity.EntityRiftOrb(world(), Run.this, x, y, z, 5, false));
                    }
                });
        }
        later(40, new Runnable() {
            @Override
            public void run() {
                toll(1, .7f);
                announce(City.fell(floor), "", 0xFFB627);
            }
        });
        // The way down is under where it stood, and shows once there is nothing left on top of it.
        later(REVEAL, new Runnable() {
            @Override
            public void run() {
                if (here != at) return;
                sprout(at, BlockRift.Type.PORTAL);
                toll(1, .7f);
                announce("", "The way down is open", 0xFFB627);
            }
        });
    }

    /** Up through the floor, and not simply there. */
    private void sprout(Room r, BlockRift.Type what) {
        BlockPos c = focusOf(r);
        world().setBlockState(c, Riftfall.block.of(what), 2);
        moveOff(r);
        Show.at(this, Fx.ROOTS, c.getX() + .5, c.getY(), c.getZ() + .5).size(.7, .9).ticks(26).send();
        Show.at(this, Fx.RING, c.getX() + .5, c.getY(), c.getZ() + .5).size(2.2, .4).ticks(10).color(r.patron != null ? r.patron.color : r.reward.color).send();
        world().playSoundEffect(c.getX() + .5, c.getY() + .5, c.getZ() + .5, Riftfall.ID + ":grow", .9f, .8f);
    }

    /** Nobody gets stuck inside the block that just appeared. */
    private void moveOff(Room r) {
        BlockPos c = focusOf(r);
        double x = c.getX() + .5, z = c.getZ() + .5;
        for (int d = 0; d < 4; d++)
            if (plan(r).walkable(c.getX() - centerOf(r).getX() + Room.DX[d], c.getZ() - centerOf(r).getZ() + Room.DZ[d])) {
                x += Room.DX[d];
                z += Room.DZ[d];
                break;
            }
        for (RunPlayer p : present()) {
            EntityPlayerMP e = p.entity();
            if (Math.abs(e.posX - c.getX() - .5) < .9 && Math.abs(e.posZ - c.getZ() - .5) < .9)
                e.playerNetServerHandler.setPlayerLocation(x, floorY(x, z), z, e.rotationYaw, e.rotationPitch);
        }
    }

    /** Hands it over, and says what it was. A name alone would leave them wondering what they had been given. */
    private String reward(RunPlayer p, Room r) {
        switch (r.reward) {
            case BOON:
                p.pending.add(new RunPlayer.Pending(r.type == RoomType.ELITE ? "greatboon" : "boon", r.patron));
                return (r.patron == null ? "A" : "A " + r.patron.godName) + " graft" + (r.type == RoomType.ELITE ? ", and a better one than most" : "");
            case RELIC:
                // Every boss pays, and every third pays properly.
                boolean great = r.type == RoomType.BOSS && Scaling.great(floor);
                p.pending.add(new RunPlayer.Pending(great ? "bossrelic" : "relic", null));
                if (r.type == RoomType.BOSS) p.pending.add(new RunPlayer.Pending(great ? "greatboon" : "boon", null));
                return "A piece of lost property";
            case GOLD:
                int had = p.gold;
                gold(p, Words.credit(floor));
                return "+" + (p.gold - had) + " credit";
            case VITALITY:
                p.build.addExtra(Stat.MAX_HEALTH, Words.VITAMINS);
                p.changed();
                p.healPercent(.2f);
                return "Vitamins: +" + Words.VITAMINS + " max health, and 20% healed";
            case TEMPER:
                String was = Stat.trim(p.build.weapon().damage());
                p.build.weapon().level += r.type == RoomType.ELITE ? 2 : 1;
                p.setWeapon(p.build.weapon());
                return p.build.weapon().fullName() + ": " + was + " to " + Stat.trim(p.build.weapon().damage()) + " damage";
            default:
                return "";
        }
    }

    void gold(RunPlayer p, float amount) {
        p.goldFraction += amount * (1 + p.build.stat(Stat.GOLD));
        int whole = (int) p.goldFraction;
        p.goldFraction -= whole;
        p.gold += whole;
    }

    /** One at a time, however many have arrived. */
    public boolean free(RunPlayer by) {
        return by.coinAt != time;
    }

    public void pickup(RunPlayer by, float amount, boolean heal) {
        if (heal) {
            by.heal(amount, false);
            Cue.DRINK.on(by.entity());
            return;
        }
        for (RunPlayer p : present()) gold(p, amount);
        by.coin();
    }

    /** Breaks open a bricked-up door if that is what was clicked. */
    void breakHidden(EntityPlayerMP e, BlockPos pos) {
        for (Room r : new ArrayList<Room>(layout.standing())) {
            int d = RoomBuilder.hiddenDoorAt(centerOf(r), r, pos);
            if (d < 0 || fight != null || !toBuild.isEmpty()) continue;
            Room n = layout.neighbor(r, d);
            if (n == null) continue;
            r.hidden[d] = false;
            n.hidden[(d + 2) % 4] = false;
            RoomBuilder.fillDoor(world(), centerOf(r), r, d, Blocks.air.getDefaultState());
            RoomBuilder.fillDoor(world(), centerOf(n), n, (d + 2) % 4, Blocks.air.getDefaultState());
            explosion(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
            announce(RoomType.SECRET.label, "This door was grown shut from the inside", RoomType.SECRET.color);
            syncMap();
            return;
        }
    }

    void descend() {
        if (descendAt >= 0) return;
        descendAt = time + (present().size() > 1 ? 80 : SINK);
        if (present().size() == 1) sink();
        else later(80 - SINK, new Runnable() {
            @Override
            public void run() {
                sink();
            }
        });
        if (present().size() > 1) announce("Going down...", "", 0xC4935A);
    }

    private static final int SINK = 26;

    private void sink() {
        BlockPos c = focusOf(here);
        for (RunPlayer p : fighters()) p.invuln = Math.max(p.invuln, SINK + 10);
        Show.at(this, Fx.SINK, c.getX() + .5, c.getY(), c.getZ() + .5).ticks(SINK).send();
    }

    // ---- leaving

    private void finish(Scaling.Outcome o) {
        ended = true;
        if (fight != null) fight.abort();
        RunStore.get().remove(id);
        int shards = seeds(roomsCleared, elites, bosses, heat(), o);
        for (RunPlayer p : new ArrayList<RunPlayer>(players.values())) {
            if (p.online() == null) RunStore.get().owe(p.uuid, shards);
            else release(p, o, shards);
        }
        dispose();
    }

    private void release(RunPlayer p, Scaling.Outcome o, int shards) {
        EntityPlayerMP e = p.online();
        Profile f = Profile.load(e);
        p.remember(f);
        if (f.runs == 0) shards = Math.max(LEAST_SEEDS, shards);
        f.shards += shards;
        f.runs++;
        f.kills += p.kills;
        soFar(f);
        if (o == Scaling.Outcome.VICTORY) {
            f.wins++;
            f.maxHeat = Math.max(f.maxHeat, heat());
        }
        f.save(e);
        // What this shift has made possible, to be told once.
        Set<String> can = f.ready();
        can.removeAll(p.before);

        NBTTagCompound t = p.buildTag();
        t.setTag("opened", Profile.strings(can));
        t.setInteger("outcome", o.ordinal());
        t.setInteger("floor", floor);
        t.setInteger("rooms", roomsCleared);
        t.setInteger("kills", p.kills);
        t.setInteger("time", time);
        t.setInteger("shards", shards);
        t.setInteger("heat", heat());
        t.setFloat("damage", p.damageDone);
        t.setString("seed", seedLabel);
        Hub.remember(e, o, floor, p.blame.split(", ")[0]);
        if (fell) {
            t.setString("killer", p.blame);
            if (!p.blame.isEmpty()) t.setString("killedBy", Words.killed(p.blame, p.blameFor));
        }
        RunPlayer.clearAttributes(e);
        e.setInvisible(false);
        Backup.restore(e);
        Net.send(e, Net.END, null);
        Net.send(e, Net.SUMMARY, t);
    }

    /** Counts what this shift has already done, whatever becomes of it. */
    private void soFar(Profile f) {
        f.bestFloor = Math.max(f.bestFloor, floor + 1);
        f.felled |= felled;
    }

    /** Mentions, once, whatever has just become possible to grow. */
    void sprout(RunPlayer p) {
        EntityPlayerMP e = p.online();
        if (e == null || ended) return;
        Profile f = Profile.load(e);
        p.remember(f);
        soFar(f);
        for (String id : f.ready()) {
            if (!p.told.add(id)) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setString("grow", id);
            Net.send(e, Net.TITLE, t);
        }
    }

    private void sproutLater(int ticks) {
        later(ticks, new Runnable() {
            @Override
            public void run() {
                for (RunPlayer p : present()) sprout(p);
            }
        });
    }

    /** One player walks out; the rest carry on. */
    void abandon(RunPlayer p) {
        if (players.size() == 1) {
            if (finishing == null) end(victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.DEATH, 0);
            return;
        }
        players.remove(p.uuid);
        release(p, victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.DEATH, seeds(roomsCleared, elites, bosses, heat(), victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.DEATH));
        RunStore.get().leave(p.uuid);
    }

    /** Everyone has logged out. The checkpoint from the start of the floor stays for when they return. */
    private void suspend() {
        ended = true;
        if (fight != null) fight.abort();
        dispose();
    }

    private void dispose() {
        if (layout != null) for (Room r : layout.standing()) toClear.add(centerOf(r));
        toBuild.clear();
    }

    /** Cleans up after the run; true once there is nothing left and the slot may be reused. */
    boolean sweep() {
        for (int i = 0; i < 2 && !toClear.isEmpty(); i++) RoomBuilder.clear(world(), toClear.poll());
        return toClear.isEmpty();
    }

    // ---- effects shared by everything that fights

    public void later(int ticks, Runnable r) {
        tasks.add(new Task(time + Math.max(1, ticks), fight, r));
    }

    /** One great note, n times. Each floor counts itself in: nine for the ninth. */
    void toll(int n, final float pitch) {
        for (int i = 0; i < n; i++)
            later(1 + i * 14, new Runnable() {
                @Override
                public void run() {
                    for (RunPlayer p : present()) ring(p, "toll", .5f, pitch);
                }
            });
    }

    /** One note for each system a player carries, lowest first. A cleared room sounds like the build that cleared it. */
    void peal(final RunPlayer p) {
        TreeSet<Float> notes = new TreeSet<Float>();
        for (String id : p.build.boons().keySet()) {
            Boon b = Boons.get(id);
            notes.add(b.patron.pitch);
            if (b.isDuo()) notes.add(b.patron2.pitch);
        }
        if (notes.isEmpty()) notes.add(1f);
        int i = 0;
        for (final float pitch : notes)
            later(2 + 4 * i++, new Runnable() {
                @Override
                public void run() {
                    if (p.present()) ring(p, "bell", .7f, pitch);
                }
            });
    }

    /** Heard by one player only, from wherever they are standing. */
    private static void ring(RunPlayer p, String sound, float volume, float pitch) {
        EntityPlayerMP e = p.entity();
        e.playerNetServerHandler.sendPacket(new S29PacketSoundEffect(Riftfall.ID + ":" + sound, e.posX, e.posY + 2, e.posZ, volume, pitch));
    }

    void zone(Zone z) {
        zones.add(z);
    }

    /** Burning ground. With no owner it hurts players, otherwise it hurts enemies on the owner's behalf. */
    public void fireZone(final RunPlayer owner, double x, double z, double r, int ticks, final float damage) {
        Zone f = new Zone(x, z, r, ticks, 10) {
            @Override
            void pulse() {
                world().spawnParticle(EnumParticleTypes.FLAME, x, floorY(x, z) + .15, z, (int) (8 * radius), radius / 2, .05, radius / 2, .01);
                if (owner == null) {
                    for (RunPlayer p : fighters())
                        if (Combat.flat(p.entity(), x, z) <= radius && p.entity().posY < floorY(p.entity().posX, p.entity().posZ) + 1.2 && p.entity().hurtResistantTime <= 10)
                            p.entity().attackEntityFrom(new RiftDamage(null, false, "burning ground"), damage);
                } else if (owner.present()) {
                    for (EntityRiftMob m : Combat.within(Run.this, x, z, radius)) Combat.deal(Run.this, owner, m, damage, N_BURN);
                }
            }
        };
        f.hostile = owner == null;
        zones.add(f);
    }

    /** Draws a warning on the floor and acts when it completes. A dead attacker's warning comes to nothing. */
    public void telegraph(EntityRiftMob by, Shape s, int ticks, int color, Runnable action) {
        // Nobody needs to run from their own side's blow.
        telegraph(by, by == null, s, ticks, color, action);
    }

    public void telegraph(final EntityRiftMob by, boolean own, Shape s, int ticks, int color, final Runnable action) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("t", s.type.ordinal());
        t.setDouble("x", s.x);
        t.setDouble("y", floorY(s.x, s.z));
        t.setDouble("z", s.z);
        t.setFloat("a", s.a);
        t.setFloat("b", s.b);
        t.setFloat("yaw", s.yaw);
        t.setInteger("ticks", ticks);
        t.setInteger("color", color);
        t.setBoolean("own", own);
        if (by != null) t.setInteger("id", by.getEntityId());
        for (RunPlayer p : present()) Net.send(p.entity(), Net.TELEGRAPH, t);
        later(ticks, new Runnable() {
            @Override
            public void run() {
                if (by == null || !by.isDead && by.getHealth() > 0) action.run();
            }
        });
    }

    public void hitPlayers(EntityRiftMob by, Shape s, float damage, double knock) {
        for (RunPlayer p : fighters()) {
            EntityPlayerMP e = p.entity();
            if (!s.contains(e.posX, e.posZ) || e.posY > floorY(e.posX, e.posZ) + 5) continue;
            e.hurtResistantTime = Math.min(e.hurtResistantTime, 10);
            if (!e.attackEntityFrom(new RiftDamage(by, false), damage) || knock <= 0) continue;
            double dx = e.posX - by.posX, dz = e.posZ - by.posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            knock(e, dx / d, dz / d, knock);
        }
        // What the big ones do is felt whether or not it hits. Those that go on and on are only felt at the start.
        if (by != null && (by.kind.boss() || by.kind.cost >= 4) && time - joltAt >= 12) {
            joltAt = time;
            jolt(s.x, s.z, by.kind.boss() ? .7 : .45, by.kind.boss() ? 16 : 9);
        }
    }

    public void knock(EntityPlayerMP e, double dx, double dz, double strength) {
        RunPlayer p = player(e.getUniqueID());
        if (p == null || !p.build.owns("ironhide")) Abilities.push(e, dx, dz, p != null && p.arms.braced() ? strength * .3 : strength, .32);
    }

    public void explosion(double x, double y, double z) {
        world().spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, x, y, z, 6, .9, .5, .9, 0);
        Cue.BLAST.at(world(), x, y, z);
        jolt(x, z, .6, 9);
    }

    public void shockwave(double x, double z, double r) {
        int n = (int) (r * 10);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            double px = x + Math.cos(a) * r * .8, pz = z + Math.sin(a) * r * .8;
            world().spawnParticle(EnumParticleTypes.CLOUD, px, floorY(px, pz) + .15, pz, 1, .1, .02, .1, .02);
        }
        if (voice(3)) Cue.SHOCK.at(world(), x, floorY(x, z), z);
        jolt(x, z, Math.min(.8, r * .11), 10);
    }

    public void burstShape(Shape s, EnumParticleTypes type) {
        Random r = world().rand;
        double reach = s.type == Shape.Type.RING ? Math.min(s.b, 14) : s.a;
        for (int i = 0; i < 90; i++) {
            double x = s.x + (r.nextDouble() * 2 - 1) * reach, z = s.z + (r.nextDouble() * 2 - 1) * reach;
            if (s.contains(x, z)) world().spawnParticle(type, x, floorY(x, z) + .2, z, 1, 0, .15, 0, .02);
        }
    }

    void bolt(double x, double z) {
        beam(x, floorY(x, z) + 9, z, x, floorY(x, z), z, 0xFFF27A);
        if (voice(3)) Cue.THUNDER.at(world(), x, floorY(x, z), z);
    }

    void beam(double ax, double ay, double az, double bx, double by, double bz, int color) {
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("ax", (float) ax);
        t.setFloat("ay", (float) ay);
        t.setFloat("az", (float) az);
        t.setFloat("bx", (float) bx);
        t.setFloat("by", (float) by);
        t.setFloat("bz", (float) bz);
        t.setInteger("c", color);
        for (RunPlayer p : present()) Net.send(p.entity(), Net.BEAM, t);
    }

    void number(double x, double y, double z, float v, int style) {
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("x", (float) x);
        t.setFloat("y", (float) y);
        t.setFloat("z", (float) z);
        t.setFloat("v", v);
        t.setInteger("c", style);
        for (RunPlayer p : present()) Net.send(p.entity(), Net.NUMBER, t);
    }

    public void announce(String a, String b, int color) {
        for (RunPlayer p : present()) title(p, a, b, color);
    }

    /** The same, low down and out of the way of whatever it is about. */
    public void caption(String a, String b, int color) {
        for (RunPlayer p : present()) title(p, a, b, color, true);
    }

    void title(RunPlayer p, String a, String b, int color) {
        title(p, a, b, color, false);
    }

    private void title(RunPlayer p, String a, String b, int color, boolean low) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("a", a);
        t.setString("b", b);
        t.setInteger("color", color);
        if (low) t.setBoolean("low", true);
        Net.send(p.online(), Net.TITLE, t);
    }

    // ---- sync and save

    NBTTagCompound stateFor(RunPlayer me) {
        NBTTagCompound t = new NBTTagCompound();
        EntityPlayerMP e = me.entity();
        t.setInteger("floor", floor);
        t.setInteger("act", act());
        t.setInteger("theme", palette.ordinal() - 3);
        t.setString("title", City.floor(floor));
        t.setString("objective", practice ? me.damageDone < 1 ? "It is here to be hit" : "It has noted your concerns  -  " + Math.round(me.damageDone) : fight != null ? fight.objectiveText() : toBuild.isEmpty() ? "" : "Your eyes are adjusting...");
        t.setFloat("progress", fight != null && !practice ? fight.progress() : -1);
        t.setBoolean("fight", fight != null && !practice);
        Room r = roomAt(e.posX, e.posZ);
        t.setInteger("room", r == null ? -1 : r.index);
        // Whatever stands in this room has nothing more for them.
        t.setBoolean("used", r != null && me.claimed.contains(r.index));
        t.setInteger("seeds", seeds(roomsCleared, elites, bosses, heat(), victorious ? Scaling.Outcome.VICTORY : Scaling.Outcome.DEATH));
        if (fell) {
            t.setBoolean("fell", true);
            t.setString("killer", me.blame.isEmpty() ? "" : Words.killed(me.blame, me.blameFor));
        }
        t.setInteger("gold", me.gold);
        t.setFloat("ult", me.ult / 100f);
        t.setIntArray("cd", me.cooldown.clone());
        t.setIntArray("cdMax", me.cooldownMax.clone());
        t.setInteger("dash", me.dashes);
        t.setInteger("dashMax", me.maxDashes());
        t.setInteger("dashCd", me.dashes >= me.maxDashes() ? 0 : me.fx.dashCooldown() - me.dashTimer);
        t.setInteger("dashCdMax", me.fx.dashCooldown());
        t.setIntArray("fx", me.fx.statuses());
        t.setString("cls", me.build.cls.name());
        t.setIntArray("skills", new int[]{me.build.skill(0).ordinal(), me.build.skill(1).ordinal(), me.build.skill(2).ordinal()});
        t.setInteger("pending", time < hushed ? 0 : me.pending.size());
        t.setBoolean("found", !me.pending.isEmpty() && !me.pending.peek().type.endsWith("boon"));
        t.setBoolean("downed", me.downed);
        t.setInteger("downTicks", me.downTicks);
        t.setFloat("revive", me.revive);
        t.setInteger("kills", me.kills);
        t.setInteger("time", time);
        t.setInteger("heat", heat());
        NBTTagList party = new NBTTagList();
        for (RunPlayer p : present()) {
            NBTTagCompound x = new NBTTagCompound();
            x.setString("name", p.name);
            x.setFloat("hp", p.entity().getHealth());
            x.setFloat("max", p.entity().getMaxHealth());
            x.setFloat("shield", p.entity().getAbsorptionAmount());
            x.setBoolean("downed", p.downed);
            x.setString("cls", p.build.cls.name());
            if (p.downed) x.setInteger("down", p.downTicks);
            party.appendTag(x);
        }
        t.setTag("party", party);
        EntityRiftMob b = fight == null ? null : fight.bossMob();
        if (b != null) {
            NBTTagCompound x = new NBTTagCompound();
            x.setString("name", b.kind.label);
            x.setFloat("hp", b.getHealth());
            x.setFloat("max", b.getMaxHealth());
            x.setInteger("phase", ((EntityRiftBoss) b).phase());
            t.setTag("boss", x);
        }
        return t;
    }

    NBTTagCompound save() {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("id", id);
        t.setLong("seed", seed);
        t.setString("seedLabel", seedLabel);
        t.setIntArray("pacts", pacts);
        t.setInteger("floor", floor);
        t.setInteger("time", time);
        t.setInteger("kills", kills);
        t.setInteger("elites", elites);
        t.setInteger("rooms", roomsCleared);
        t.setInteger("bosses", bosses);
        t.setInteger("felled", felled);
        t.setBoolean("victorious", victorious);
        if (places != null) t.setTag("places", Profile.strings(places));
        t.setTag("due", Profile.strings(due));
        NBTTagList l = new NBTTagList();
        for (RunPlayer p : players.values()) l.appendTag(p.save());
        t.setTag("players", l);
        return t;
    }

    static Run load(NBTTagCompound t, int slot) {
        Run r = new Run(t.getString("id"), slot, t.getLong("seed"), t.getString("seedLabel"), t.getIntArray("pacts"));
        r.time = t.getInteger("time");
        r.kills = t.getInteger("kills");
        r.elites = t.getInteger("elites");
        r.roomsCleared = t.getInteger("rooms");
        r.bosses = t.getInteger("bosses");
        r.felled = t.getInteger("felled");
        r.victorious = t.getBoolean("victorious");
        if (t.hasKey("places", 9)) Profile.read(t.getTagList("places", 8), r.places = new TreeSet<String>());
        Profile.read(t.getTagList("due", 8), r.due);
        r.floor = t.getInteger("floor");
        NBTTagList l = t.getTagList("players", 10);
        for (int i = 0; i < l.tagCount(); i++) r.add(RunPlayer.load(r, l.getCompoundTagAt(i)));
        return r;
    }
}
