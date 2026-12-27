package com.riftfall.world;

import com.riftfall.Riftfall;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

/** Moves players between dimensions without building a nether portal at the far end. */
public class RiftTeleporter extends Teleporter {
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;

    private RiftTeleporter(WorldServer w, double x, double y, double z, float yaw) {
        super(w);
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
    }

    @Override
    public void placeInPortal(Entity e, float f) {
        e.setLocationAndAngles(x, y, z, yaw, 0f);
        e.motionX = e.motionY = e.motionZ = 0;
    }

    @Override
    public boolean placeInExistingPortal(Entity e, float f) {
        placeInPortal(e, f);
        return true;
    }

    @Override
    public boolean makePortal(Entity e) {
        return true;
    }

    @Override
    public void removeStalePortalLocations(long time) {}

    public static void send(EntityPlayerMP p, int dim, double x, double y, double z, float yaw) {
        MinecraftServer server = MinecraftServer.getServer();
        if (p.ridingEntity != null) p.mountEntity(null);
        if (p.dimension != dim) {
            // Forge starts portal logic from this timer; keep it from firing on arrival.
            p.timeUntilPortal = 100;
            server.getConfigurationManager().transferPlayerToDimension(p, dim, new RiftTeleporter(server.worldServerForDimension(dim), x, y, z, yaw));
            p.playerNetServerHandler.sendPacket(new S1FPacketSetExperience(p.experience, p.experienceTotal, p.experienceLevel));
        }
        move(p, x, y, z, yaw, 0f);
        p.fallDistance = 0;
    }

    /**
     * Sets a player down somewhere far off. The chunk they left still lists them until the world next ticks them, and it
     * may be unloaded before that, taking them out of the world with it: they would stand in the dark, never updated
     * again. So they change chunks here and now. The far side needs watching from the same moment, not from when the client
     * answers, or an autosave in between unloads that with them in it.
     */
    public static void move(EntityPlayerMP p, double x, double y, double z, float yaw, float pitch) {
        p.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, pitch);
        p.worldObj.updateEntityWithOptionalForce(p, false);
        p.getServerForPlayer().getPlayerManager().updateMountedMovingPlayer(p);
    }

    /** Should a player's world have lost them all the same, gives them back to it. */
    public static void recover(EntityPlayerMP p) {
        WorldServer w = p.getServerForPlayer();
        if (p.isDead || !w.playerEntities.contains(p) || w.loadedEntityList.contains(p)) return;
        Riftfall.LOG.warn("{} had dropped out of the world and was put back", p.getName());
        p.addedToChunk = false;
        w.loadEntities(java.util.Collections.<Entity>singletonList(p));
    }
}
