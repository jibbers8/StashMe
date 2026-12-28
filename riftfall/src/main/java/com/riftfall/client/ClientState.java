package com.riftfall.client;

import com.riftfall.Riftfall;
import com.riftfall.client.weapon.Controls;
import com.riftfall.client.weapon.WeaponFx;
import com.riftfall.core.Ability;
import com.riftfall.core.Boon;
import com.riftfall.core.Boons;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.Relic;
import com.riftfall.core.Relics;
import com.riftfall.core.RewardType;
import com.riftfall.core.Room;
import com.riftfall.core.RoomShape;
import com.riftfall.core.RoomType;
import com.riftfall.core.WeaponType;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import java.util.ArrayList;
import java.util.List;

/** The last thing the server told us about the run. Client thread only. */
public final class ClientState {
    /** Client ticks, not counting time spent paused. */
    public static int tick;
    public static float partial;

    public static State state;
    public static MapView map;
    public static BuildView build;

    static String titleA = "", titleB = "";
    static int titleColor, titleTick = -1000;
    /** Out of the way, near the bottom, for when there is something to look at. */
    static boolean titleLow;

    private static int received;

    private ClientState() {}

    static void clear() {
        state = null;
        map = null;
        build = null;
        titleTick = -1000;
        Hud.reset();
        WorldFx.clear();
    }

    /** Whether what is out there is the Staff Room, whatever is being done in it. */
    public static boolean inHub() {
        return map != null && map.hub;
    }

    /** Which part of the living city this is, or -1 for none of it. The Staff Room comes after the first floor. */
    public static int theme() {
        return inHub() ? 1 : state == null ? -1 : state.theme;
    }

    public static float now() {
        return tick + partial;
    }

    /** Ticks since the last STATE, capped so a stalled server does not run the clocks away. */
    static float sinceState() {
        return Math.min(20, Math.max(0, now() - received));
    }

    static float cooldown(int slot) {
        return state == null ? 0 : Math.max(0, state.cd[slot] - sinceState());
    }

    static void handle(int type, NBTTagCompound t) {
        Minecraft mc = Minecraft.getMinecraft();
        switch (type) {
            case Net.STATE:
                state = new State(t);
                received = tick;
                break;
            case Net.MAP:
                boolean above = inHub();
                map = new MapView(t);
                // Whoever is taken down by somebody else has not asked for the curtain.
                if (above && !map.hub && !Curtain.isDown()) Curtain.drop(true, null);
                // Back between shifts, or done hitting things: nothing that was being counted counts any more.
                if (map.hub) {
                    state = null;
                    build = null;
                    Hud.reset();
                    // Whoever fell for good down there is on their feet up here.
                    if (!above) Feel.clear();
                }
                break;
            case Net.BUILD:
                build = new BuildView(t);
                break;
            case Net.CHOICE:
                mc.displayGuiScreen(new GuiChoice(t));
                break;
            case Net.CLOSE:
                if (mc.currentScreen instanceof GuiChoice) ((GuiChoice) mc.currentScreen).finish();
                break;
            case Net.MENU:
                Flow.menu(t);
                break;
            case Net.TELEGRAPH:
                WorldFx.telegraph(mc.theWorld, t);
                break;
            case Net.TRAP:
                com.riftfall.client.living.Living.INSTANCE.bite(t);
                Hints.trap(t.getDouble("x"), t.getDouble("z"));
                break;
            case Net.HURT:
                Bearing.hurt(t);
                break;
            case Net.NUMBER:
                WorldFx.number(t);
                break;
            case Net.TITLE:
                if (t.hasKey("grow")) {
                    Hud.sprout(t.getString("grow"));
                    break;
                }
                if (!t.getBoolean("low") && t.getString("a").isEmpty() && t.getInteger("color") == com.riftfall.core.City.VOICE) {
                    Hud.say(t.getString("b"));
                    break;
                }
                if (Hud.wait(t.getString("a"), t.getString("b"))) break;
                titleA = t.getString("a");
                titleB = t.getString("b");
                titleColor = t.getInteger("color");
                titleLow = t.getBoolean("low");
                titleTick = tick;
                if (titleA.isEmpty() && titleB.isEmpty()) Hud.hush();
                break;
            case Net.SUMMARY:
                mc.displayGuiScreen(new GuiSummary(t));
                break;
            case Net.END:
                clear();
                if (mc.currentScreen instanceof GuiChoice || mc.currentScreen instanceof RunPage || mc.currentScreen instanceof GuiPause) mc.displayGuiScreen(null);
                break;
            case Net.BEAM:
                WorldFx.beam(t);
                break;
            case Net.SWING:
                if (mc.theWorld != null) Controls.swing(t);
                break;
            case Net.ARMS:
                if (mc.theWorld != null) Controls.arms(t);
                break;
            case Net.FX:
                if (mc.theWorld != null) WeaponFx.show(t);
                break;
            default:
                Riftfall.LOG.warn("Unknown packet type " + type);
        }
    }

    static List<String> strings(NBTTagCompound t, String key) {
        NBTTagList l = t.getTagList(key, 8);
        List<String> out = new ArrayList<String>(l.tagCount());
        for (int i = 0; i < l.tagCount(); i++) out.add(l.getStringTagAt(i));
        return out;
    }

    static int[] ints(NBTTagCompound t, String key, int size) {
        int[] in = t.getIntArray(key), out = new int[size];
        System.arraycopy(in, 0, out, 0, Math.min(in.length, size));
        return out;
    }

    static <T> T pick(T[] values, int i) {
        return values[i < 0 || i >= values.length ? 0 : i];
    }

    // ---- parsed messages

    public static final class Member {
        public final String name;
        public final float hp, max, shield;
        public final boolean downed;
        /** Null from a server that does not say. */
        public final PlayerClass cls;
        public final float down;

        Member(NBTTagCompound t) {
            name = t.getString("name");
            hp = t.getFloat("hp");
            max = Math.max(1, t.getFloat("max"));
            shield = t.getFloat("shield");
            downed = t.getBoolean("downed");
            cls = t.hasKey("cls") ? PlayerClass.byName(t.getString("cls")) : null;
            down = t.getInteger("down") / 20f;
        }
    }

    static Ability[] skills(NBTTagCompound t, PlayerClass c) {
        Ability[] a = c.abilities.clone();
        for (int i : t.getIntArray("skills")) if (i >= 0 && i < Ability.values().length) a[Ability.values()[i].slot] = Ability.values()[i];
        return a;
    }

    public static final class State {
        /** Which part of the city this is, or -1 for the old floors. */
        public final int theme;
        public final int floor, act, room, gold, dash, dashMax, dashCd, dashCdMax, pending, downTicks, kills, time, heat;
        public final String title, objective;
        public final float progress, ult, revive;
        public final boolean fight, downed;
        /** It is over, and what is left is to watch. */
        public final boolean fell;
        /** Whether what stands in this room has already been used, and whether the next thing waiting is lost property and not a graft. */
        public final boolean used, found;
        /** Seeds this shift would leave them with if it stopped here. */
        public final int seeds;
        /** What killed them, once it has. */
        public final String killer;
        public final int[] cd, cdMax;
        /** Four numbers each: Status, ticks left, ticks at the start, count. */
        public final int[] fx;
        public final PlayerClass cls;
        /** What the three skill keys do, which need not be what the trade came with. */
        public final Ability[] skills;
        public final List<Member> party = new ArrayList<Member>();
        /** Null when no boss is alive. */
        public final String bossName;
        public final float bossHp, bossMax;
        public final int bossPhase;

        State(NBTTagCompound t) {
            floor = t.getInteger("floor");
            act = t.getInteger("act");
            theme = t.hasKey("theme") ? t.getInteger("theme") : -1;
            room = t.getInteger("room");
            gold = t.getInteger("gold");
            dash = t.getInteger("dash");
            dashMax = Math.max(0, t.getInteger("dashMax"));
            dashCd = t.getInteger("dashCd");
            dashCdMax = Math.max(1, t.getInteger("dashCdMax"));
            pending = t.getInteger("pending");
            downTicks = t.getInteger("downTicks");
            kills = t.getInteger("kills");
            time = t.getInteger("time");
            heat = t.getInteger("heat");
            title = t.getString("title");
            objective = t.getString("objective");
            progress = t.getFloat("progress");
            ult = t.getFloat("ult");
            revive = t.getFloat("revive");
            fight = t.getBoolean("fight");
            downed = t.getBoolean("downed");
            fell = t.getBoolean("fell");
            used = t.getBoolean("used");
            found = t.getBoolean("found");
            seeds = t.getInteger("seeds");
            killer = t.getString("killer");
            cd = ints(t, "cd", 2);
            cdMax = ints(t, "cdMax", 2);
            fx = t.getIntArray("fx");
            cls = PlayerClass.byName(t.getString("cls"));
            skills = skills(t, cls);
            NBTTagList p = t.getTagList("party", 10);
            for (int i = 0; i < p.tagCount(); i++) party.add(new Member(p.getCompoundTagAt(i)));
            if (t.hasKey("boss", 10)) {
                NBTTagCompound b = t.getCompoundTag("boss");
                bossName = b.getString("name");
                bossHp = b.getFloat("hp");
                bossMax = Math.max(1, b.getFloat("max"));
                bossPhase = b.getInteger("phase");
            } else {
                bossName = null;
                bossHp = 0;
                bossMax = 1;
                bossPhase = 1;
            }
        }
    }

    public static final class RoomView {
        /** Which room it is. Only those that stand are sent, so its place in the list says nothing. */
        public final int index;
        public final int x, z, doors, color, seen;
        public final RoomType type;
        public final RewardType reward;
        public final boolean cleared;
        /** What its plan is drawn from, or null until somebody has been in. */
        public final Room plan;
        /** The same as soon as it has been built, for drawing it rather than for the map. */
        public final Room body;

        RoomView(NBTTagCompound t) {
            index = t.getInteger("i");
            x = t.getInteger("x");
            z = t.getInteger("z");
            doors = t.getInteger("doors");
            color = t.getInteger("color");
            seen = t.getInteger("seen");
            type = pick(RoomType.values(), t.getInteger("type"));
            reward = pick(RewardType.values(), t.getInteger("reward"));
            cleared = t.getBoolean("cleared");
            Room b = !t.hasKey("shape") ? null : Room.sketch(type, pick(RoomShape.values(), t.getInteger("shape")), t.getInteger("turn"), t.getInteger("variant"), t.getLong("seed"),
                    Math.max(2, Math.min(20, t.getInteger("hx"))), Math.max(2, Math.min(20, t.getInteger("hz"))), t.getInteger("ways"));
            // A door nobody has found yet must not show.
            if (b != null) for (int d = 0; d < 4; d++) b.hidden[d] = b.doors[d] && (doors & 1 << d) == 0;
            body = b != null && b.shape.city() ? b : null;
            plan = seen < 2 || !t.hasKey("shape") ? null : Room.sketch(type, pick(RoomShape.values(), t.getInteger("shape")), t.getInteger("turn"), t.getInteger("variant"), t.getLong("seed"),
                    Math.max(2, Math.min(20, t.getInteger("hx"))), Math.max(2, Math.min(20, t.getInteger("hz"))), doors);
        }
    }

    /** A room already behind the party. */
    public static final class Taken {
        public final RoomType type;
        public final RewardType reward;
        public final int color;

        Taken(NBTTagCompound t) {
            type = pick(RoomType.values(), t.getInteger("type"));
            reward = pick(RewardType.values(), t.getInteger("reward"));
            color = t.getInteger("color");
        }
    }

    public static final class MapView {
        public final int ox, oz;
        /** The Staff Room, and not part of any floor. */
        public final boolean hub;
        public final List<RoomView> rooms = new ArrayList<RoomView>();
        /** Grid bounds of everything seen so far. */
        public final int minX, minZ, maxX, maxZ;
        /** How many steps the floor is, from the landing to the boss, and what has been taken at each so far. */
        public final int steps;
        public final List<Taken> been = new ArrayList<Taken>();

        MapView(NBTTagCompound t) {
            hub = t.getBoolean("hub");
            ox = t.getInteger("ox");
            oz = t.getInteger("oz");
            steps = t.getInteger("steps");
            NBTTagList way = t.getTagList("been", 10);
            for (int i = 0; i < way.tagCount(); i++) been.add(new Taken(way.getCompoundTagAt(i)));
            NBTTagList l = t.getTagList("rooms", 10);
            int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (int i = 0; i < l.tagCount(); i++) {
                RoomView r = new RoomView(l.getCompoundTagAt(i));
                rooms.add(r);
                if (r.seen == 0) continue;
                x0 = Math.min(x0, r.x);
                z0 = Math.min(z0, r.z);
                x1 = Math.max(x1, r.x);
                z1 = Math.max(z1, r.z);
            }
            boolean any = x1 >= x0;
            minX = any ? x0 : 0;
            minZ = any ? z0 : 0;
            maxX = any ? x1 : 0;
            maxZ = any ? z1 : 0;
        }

        public RoomView room(int index) {
            for (int i = 0; i < rooms.size(); i++) if (rooms.get(i).index == index) return rooms.get(i);
            return null;
        }

        /** Whatever is through a door. */
        public RoomView next(RoomView r, int d) {
            for (int i = 0; i < rooms.size(); i++) {
                RoomView n = rooms.get(i);
                if (n.x == r.x + Room.DX[d] && n.z == r.z + Room.DZ[d]) return n;
            }
            return null;
        }
    }

    public static final class BoonView {
        public final Boon boon;
        public final int level;

        BoonView(Boon boon, int level) {
            this.boon = boon;
            this.level = level;
        }
    }

    public static final class BuildView {
        public final PlayerClass cls;
        public final Ability[] skills;
        public final List<BoonView> boons = new ArrayList<BoonView>();
        public final List<Relic> relics = new ArrayList<Relic>();
        public final List<String> stats;
        /** May be null. */
        public final ItemStack weapon;

        BuildView(NBTTagCompound t) {
            cls = PlayerClass.byName(t.getString("cls"));
            skills = skills(t, cls);
            NBTTagList b = t.getTagList("boons", 10);
            for (int i = 0; i < b.tagCount(); i++) {
                NBTTagCompound c = b.getCompoundTagAt(i);
                Boon boon = Boons.get(c.getString("id"));
                if (boon != null) boons.add(new BoonView(boon, c.getInteger("lvl")));
            }
            for (String s : strings(t, "relics")) if (Relics.get(s) != null) relics.add(Relics.get(s));
            stats = strings(t, "stats");
            ItemStack w = null;
            if (t.hasKey("weapon", 10)) {
                try {
                    w = ItemRiftWeapon.stack(ItemRiftWeapon.read(t.getCompoundTag("weapon")));
                } catch (RuntimeException e) {
                    Riftfall.LOG.warn("Ignoring malformed weapon in build", e);
                }
            }
            weapon = w;
        }

        /** What is in the hand of whoever this is, which after a while is seldom what they came down with. */
        WeaponType tool() {
            return weapon == null ? cls.weapon : ((ItemRiftWeapon) weapon.getItem()).type;
        }
    }
}
