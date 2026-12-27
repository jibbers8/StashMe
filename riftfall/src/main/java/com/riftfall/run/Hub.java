package com.riftfall.run;

import com.riftfall.Riftfall;
import com.riftfall.world.RiftTeleporter;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

import java.io.File;

import net.minecraftforge.common.DimensionManager;

/**
 * The world the Play button keeps for itself: a void with one platform, where players stand while they look at menus.
 * What makes a world a hub is the marker file in its folder, so a player's own world can never be taken for one.
 */
public final class Hub {
    public static final String FOLDER = "riftfall-parish", MARK = "riftfall.parish", NAME = "Riftfall";
    private static final int Y = 64;
    private static boolean on;

    private Hub() {}

    /** Whether the running server is one. */
    public static boolean on() {
        return on;
    }

    static void open() {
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
    }

    static void tick() {
        if (!on) return;
        WorldServer w = MinecraftServer.getServer().worldServers[0];
        w.getWorldInfo().setRainTime(24000);
        w.getWorldInfo().setRaining(false);
        w.getWorldInfo().setThundering(false);
        for (Object o : w.playerEntities) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            if (p.posY < Y - 8) park(p);
        }
    }

    static void park(EntityPlayerMP p) {
        RiftTeleporter.send(p, 0, .5, Y + 1, .5, 0);
        p.setGameType(WorldSettings.GameType.ADVENTURE);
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
