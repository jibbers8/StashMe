package com.hoard.game.foe;

import com.hoard.game.Deeds;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everybody who fights us, as far as the server is concerned: putting them there, hearing about them, and what they leave behind. */
public final class Foes {
    private static final Foes ONE = new Foes();
    private static List<EntityFoe> all = Collections.emptyList();

    private Foes() {
    }

    /** Once, when the mod starts. */
    public static void register() {
        MinecraftForge.EVENT_BUS.register(ONE);
        Camps.register();
        Lairs.register();
    }

    /**
     * Puts one down, on the ground under this place, minding its own business until it sees somebody.
     *
     * @param tag for whoever wants to know when this very one is killed: {@link Deeds#KILLED} then says "kind/tag". May be null.
     */
    public static EntityFoe put(World w, String kind, double x, double y, double z, String tag) {
        EntityFoe e = new EntityFoe(w).become(kind);
        double at = Ways.floor(w, x, y, z, 12);
        float yaw = w.rand.nextFloat() * 360;
        e.setLocationAndAngles(x, at, z, yaw, 0);
        e.home(x, at, z, yaw);
        if (tag != null) e.tag = tag;
        w.spawnEntityInWorld(e);
        return e;
    }

    /** Everybody alive, as of the start of this tick. */
    public static List<EntityFoe> all() {
        return all;
    }

    static List<EntityFoe> near(EntityFoe me) {
        return all;
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent e) {
        if (e.world.isRemote || !HoardWorld.is(e.world)) return;
        if (e.phase == TickEvent.Phase.START) {
            List<EntityFoe> l = new ArrayList<EntityFoe>();
            for (Entity o : e.world.loadedEntityList) if (o instanceof EntityFoe && !o.isDead) l.add((EntityFoe) o);
            all = l;
            Camps.tick(e.world);
            Lairs.tick(e.world);
            Band.tick(e.world);
        } else {
            Shots.tick((WorldServer) e.world);
            Told.send(e.world);
        }
    }

    /** The world has gone, and everybody in it. */
    @SubscribeEvent
    public void gone(net.minecraftforge.event.world.WorldEvent.Unload e) {
        if (e.world.isRemote || e.world.provider.getDimensionId() != 0) return;
        all = Collections.emptyList();
        Band.clear();
        Shots.clear();
        Camps.clear();
        Lairs.clear();
        Told.NEWS.clear();
    }

    // ---- telling the client

    /** Something happened to one of them that is over in a moment: "fell", "broke", "glint", "ring". */
    static void tell(EntityFoe f, String what, NBTTagCompound t) {
        if (t == null) t = new NBTTagCompound();
        t.setInteger("id", f.getEntityId());
        t.setString("what", what);
        Wire.toAll((WorldServer) f.worldObj, "foe", t);
    }

    /** Heard by whoever is near enough. Names are as in docs/SOUNDS.md. */
    public static void noise(World w, String name, double x, double y, double z, float volume, float pitch) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("n", name);
        t.setFloat("x", (float) x);
        t.setFloat("y", (float) y);
        t.setFloat("z", (float) z);
        t.setFloat("v", volume);
        t.setFloat("p", pitch);
        Wire.toAll((WorldServer) w, "noise", t);
    }

    // ---- what they leave behind

    /** Coins fly out of it and then to us. They count when they arrive. */
    static void reward(final EntityPlayerMP who, EntityFoe f) {
        if (who == null || f.kind.coins <= 0) return;
        int coins = Math.max(1, Math.round(f.kind.coins * (.7f + f.worldObj.rand.nextFloat() * .6f)));
        spill(who, f.posX, f.posY + f.height * .6, f.posZ, coins);
    }

    public static void spill(EntityPlayerMP who, double x, double y, double z, int coins) {
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        t.setInteger("coins", coins);
        Wire.to(who, "coins", t);
    }

    /** One spray of coins has reached us. */
    public static final String COINS = "coins";

    static {
        Wire.onServer("coins", new Wire.ToServer() {
            @Override
            public void got(EntityPlayerMP from, NBTTagCompound t) {
                Deeds.tell(from, COINS, String.valueOf(Math.max(0, Math.min(400, t.getInteger("coins")))));
            }
        });
    }
}
