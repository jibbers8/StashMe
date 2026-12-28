package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.core.Room;
import com.riftfall.core.RoomPlan;
import com.riftfall.core.Scaling;
import com.riftfall.core.StaffRoom;
import com.riftfall.item.ItemRiftWeapon;
import com.riftfall.net.Net;
import com.riftfall.world.Palette;
import com.riftfall.world.RiftTeleporter;
import com.riftfall.world.RoomBuilder;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraftforge.common.DimensionManager;

/**
 * The world the Play button keeps for itself. Its overworld is a void nobody stays in; what matters is one room, as far from any run as the Rift
 * goes, where everybody is between shifts. What makes a world a hub is the marker file in its folder, so a player's own world can never be taken
 * for one.
 */
public final class Hub {
    public static final String FOLDER = "riftfall-parish", MARK = "riftfall.parish", NAME = "Riftfall";
    private static final int Y = 64;
    /** Runs are put down from nought upwards, so nothing of theirs is ever swept into it. */
    private static final BlockPos ORIGIN = new BlockPos(-8192, 0, 0);
    /** How near the dummy practice begins, and how far off it is over. */
    private static final double BEGIN = 2.5, OVER = 5.2;
    private static final String LAST = "riftfallLast", HELD = "riftfallHeld";
    private static boolean on;
    private static Room room;
    private static RoomPlan plan;
    private static Run practice;
    /** How long the dummy is still put away after something went wrong with it. */
    private static int shut;
    /** Who has been sent the room since they last came to it. */
    private static final Set<UUID> TOLD = new HashSet<UUID>();

    private Hub() {}

    /** Whether the running server is one. */
    public static boolean on() {
        return on;
    }

    static void open() {
        TOLD.clear();
        practice = null;
        shut = 0;
        File root = DimensionManager.getCurrentSaveRootDirectory();
        on = root != null && new File(root, MARK).isFile();
        if (!on) return;
        WorldServer w = MinecraftServer.getServer().worldServers[0];
        GameRules r = w.getGameRules();
        for (String s : new String[]{"doMobSpawning", "doDaylightCycle", "doFireTick", "showDeathMessages"}) r.setOrCreateGameRule(s, "false");
        r.setOrCreateGameRule("keepInventory", "true");
        w.getWorldInfo().setSpawn(new BlockPos(0, Y + 1, 0));
        // Enemies look after their own difficulty, but on Peaceful food and health would refill by themselves.
        w.getWorldInfo().setDifficulty(EnumDifficulty.NORMAL);
        w.getWorldInfo().setDifficultyLocked(true);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                BlockPos p = new BlockPos(x, Y, z);
                if (w.getBlockState(p).getBlock() != Blocks.barrier) w.setBlockState(p, Blocks.barrier.getDefaultState(), 2);
            }
        // Afresh every time, so that it is always the room this version of the game has in mind.
        room = StaffRoom.room();
        plan = new RoomPlan(room, 0);
        RoomBuilder.build(rift(), center(), room, plan, Palette.STAFF_ROOM);
        practice = Run.practice(ORIGIN, room, plan);
    }

    private static WorldServer rift() {
        return MinecraftServer.getServer().worldServerForDimension(Riftfall.dimension);
    }

    private static BlockPos center() {
        return RoomBuilder.center(ORIGIN, room);
    }

    // ---- who is in it

    private static boolean inside(EntityPlayerMP p) {
        return p.dimension == Riftfall.dimension && Math.abs(p.posX - center().getX() - .5) < room.halfX + 1.5 && Math.abs(p.posZ - center().getZ() - .5) < room.halfZ + 1.5 && p.posY > Y - 6;
    }

    static void tick() {
        if (!on) return;
        WorldServer w = MinecraftServer.getServer().worldServers[0];
        w.getWorldInfo().setRainTime(24000);
        w.getWorldInfo().setRaining(false);
        w.getWorldInfo().setThundering(false);
        if (shut > 0) shut--;
        boolean any = false;
        for (Object o : new ArrayList<Object>(MinecraftServer.getServer().getConfigurationManager().playerEntityList)) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            if (RunManager.runOf(p.getUniqueID()) != null) {
                TOLD.remove(p.getUniqueID());
                continue;
            }
            if (p.isDead) continue;
            any = true;
            if (!inside(p)) park(p);
            if (TOLD.add(p.getUniqueID())) Net.send(p, Net.MAP, map());
            if (p.ticksExisted % 40 == 0) {
                p.getFoodStats().addStats(20, .5f);
                RiftTeleporter.recover(p);
            }
            double dx = p.posX - center().getX() - .5 - StaffRoom.DUMMY_X, dz = p.posZ - center().getZ() - .5 - StaffRoom.DUMMY_Z, off = Math.sqrt(dx * dx + dz * dz);
            if (practising(p) == null) {
                if (off < BEGIN && shut == 0) begin(p);
            } else if (off > OVER) leave(p);
        }
        if (any && shut == 0) practice.practise();
    }

    /** Everybody gets their own things back, and the dummy is another one. */
    static void mend() {
        shut = 200;
        for (Object o : new ArrayList<Object>(MinecraftServer.getServer().getConfigurationManager().playerEntityList))
            try {
                leave((EntityPlayerMP) o);
            } catch (RuntimeException e) {
                Riftfall.LOG.error("Could not take somebody away from the dummy", e);
            }
        try {
            practice.close();
        } catch (RuntimeException e) {
            Riftfall.LOG.error("Could not take the dummy away", e);
        }
        practice = Run.practice(ORIGIN, room, plan);
    }

    /** Puts somebody in the room, in the row if others came with them. */
    static void park(EntityPlayerMP p) {
        int i = RunManager.party(p.getUniqueID()).indexOf(p.getUniqueID());
        RiftTeleporter.send(p, Riftfall.dimension, center().getX() + .5 + StaffRoom.ARRIVE_X + Math.max(0, i) * 1.2 * (i % 2 == 0 ? 1 : -1), Y, center().getZ() + .5 + StaffRoom.ARRIVE_Z, StaffRoom.ARRIVE_YAW);
        p.setGameType(WorldSettings.GameType.ADVENTURE);
        TOLD.remove(p.getUniqueID());
    }

    /** What a game that was killed left in somebody's hands. Whatever is really theirs is in the {@link Backup} or the run. */
    static void strip(EntityPlayerMP p) {
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s != null && (s.getItem() instanceof ItemRiftWeapon || s.getItem() instanceof ItemArmor && s.hasTagCompound() && s.getTagCompound().getBoolean("Unbreakable"))) p.inventory.setInventorySlotContents(i, null);
        }
        RunPlayer.clearAttributes(p);
        handBack(p);
        p.inventoryContainer.detectAndSendChanges();
    }

    static void forget(EntityPlayerMP p) {
        leave(p);
        TOLD.remove(p.getUniqueID());
    }

    /** The room as the client draws rooms, marked as the one that is not part of any run. */
    private static NBTTagCompound map() {
        NBTTagCompound t = new NBTTagCompound(), x = new NBTTagCompound();
        t.setBoolean("hub", true);
        t.setInteger("ox", ORIGIN.getX());
        t.setInteger("oz", ORIGIN.getZ());
        x.setInteger("type", room.type.ordinal());
        x.setInteger("seen", 2);
        x.setInteger("shape", room.shape.ordinal());
        x.setLong("seed", room.decorSeed);
        x.setInteger("hx", room.halfX);
        x.setInteger("hz", room.halfZ);
        NBTTagList l = new NBTTagList();
        l.appendTag(x);
        t.setTag("rooms", l);
        return t;
    }

    // ---- hitting something

    static RunPlayer practising(EntityPlayerMP p) {
        return practice == null ? null : practice.player(p.getUniqueID());
    }

    private static void begin(EntityPlayerMP p) {
        RunPlayer x = RunPlayer.create(practice, p, Profile.load(p));
        x.pending.clear();
        x.ult = 100;
        x.dashes = x.maxDashes();
        NBTTagList own = p.inventory.writeToNBT(new NBTTagList());
        if (own.tagCount() > 0) Profile.persisted(p).setTag(HELD, own);
        practice.add(x);
        x.equip();
        x.changed();
        p.setHealth(p.getMaxHealth());
        p.worldObj.playSoundAtEntity(p, Riftfall.ID + ":catch", .7f, 1);
    }

    /** Hands it all back. Always before anything else is done with what somebody is carrying. */
    static void leave(EntityPlayerMP p) {
        RunPlayer x = practising(p);
        if (x == null) return;
        practice.leave(x);
        p.inventory.clear();
        handBack(p);
        p.inventoryContainer.detectAndSendChanges();
        p.clearActivePotions();
        p.setInvisible(false);
        p.setAbsorptionAmount(0);
        RunPlayer.clearAttributes(p);
        p.setHealth(p.getMaxHealth());
        // The room again tells the client that it is only a room.
        TOLD.remove(p.getUniqueID());
    }

    /** What they had on them before they were given something to hit with. */
    private static void handBack(EntityPlayerMP p) {
        NBTTagCompound t = Profile.persisted(p);
        if (!t.hasKey(HELD, 9)) return;
        InventoryPlayer own = new InventoryPlayer(p);
        own.readFromNBT(t.getTagList(HELD, 10));
        for (int i = 0; i < own.getSizeInventory(); i++) {
            ItemStack s = own.getStackInSlot(i);
            if (s == null) continue;
            if (p.inventory.getStackInSlot(i) == null) p.inventory.setInventorySlotContents(i, s);
            else p.inventory.addItemStackToInventory(s);
        }
        t.removeTag(HELD);
    }

    // ---- what is said about the last shift

    static void remember(EntityPlayerMP p, Scaling.Outcome o, int floor, String by) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("outcome", o.ordinal());
        t.setInteger("floor", floor);
        t.setString("by", by);
        Profile.persisted(p).setTag(LAST, t);
    }

    static NBTTagCompound last(EntityPlayerMP p) {
        return Profile.persisted(p).getCompoundTag(LAST);
    }

    /**
     * Writes players and checkpoints to disk together. Without this a game killed between two autosaves could come back
     * with the run but not the belongings stored for it, or the other way round.
     */
    static void flush() {
        MinecraftServer s = MinecraftServer.getServer();
        try {
            s.getConfigurationManager().saveAllPlayerData();
            WorldServer w = s.worldServers[0];
            w.getMapStorage().saveAllData();
            // Whoever owns a single player world is kept in level.dat, and that copy wins on loading.
            w.getSaveHandler().saveWorldInfoWithPlayer(w.getWorldInfo(), s.getConfigurationManager().getHostPlayerData());
        } catch (RuntimeException e) {
            Riftfall.LOG.warn("Could not save the run just now", e);
        }
    }
}
