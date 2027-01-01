package com.hoard.game.coop;

import com.hoard.game.fight.Fighter;
import com.hoard.game.hero.Hero;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Friends in one country, on the server: who is about, and telling each of them what the others are doing. Alone there is nobody to tell,
 * and nothing here does anything.
 */
public final class Near {
    /** Nobody is told about what happens further away than this. */
    private static final double SIGHT = 160;

    private Near() {
    }

    public static void register() {
        Same.register();
        MinecraftForge.EVENT_BUS.register(new Near());
        // What somebody's hands are doing, and where his dragon is. It only shows, so it is passed on as it is; but only what we know of.
        Wire.onServer("pose", (p, t) -> {
            NBTTagCompound n = new NBTTagCompound();
            for (String k : new String[]{"act", "pup"}) if (t.hasKey(k, 8) && t.getString(k).length() < 32) n.setString(k, t.getString(k));
            for (String k : new String[]{"rate", "draw", "yaw"}) if (t.hasKey(k, 99) && !Float.isNaN(t.getFloat(k))) n.setFloat(k, t.getFloat(k));
            for (String k : new String[]{"x", "y", "z"}) if (t.hasKey(k, 99) && Math.abs(t.getDouble(k)) < 1e5) n.setDouble(k, t.getDouble(k));
            if (t.hasKey("way")) n.setByte("way", t.getByte("way"));
            others(p, "pose", n);
        });
    }

    /** How many play in this country just now. */
    public static int many(World w) {
        return w.playerEntities.size();
    }

    /** Whoever let the others in, whose word counts about the game itself: how hard it is. */
    public static boolean host(EntityPlayerMP p) {
        List<EntityPlayerMP> l = p.mcServer.getConfigurationManager().getPlayerList();
        return l.isEmpty() || l.get(0) == p;
    }

    /** Whether he sits at this very machine, where things are handed across and not sent. */
    static boolean here(EntityPlayerMP p) {
        return p.playerNetServerHandler != null && p.playerNetServerHandler.netManager != null && p.playerNetServerHandler.netManager.isLocalChannel();
    }

    /** Everybody who plays in the same country and is near enough to see him, but not he himself. */
    public static List<EntityPlayerMP> about(EntityPlayerMP p, double far) {
        List<EntityPlayerMP> l = new ArrayList<EntityPlayerMP>();
        for (EntityPlayer o : p.worldObj.playerEntities) if (o != p && o instanceof EntityPlayerMP && o.getDistanceSqToEntity(p) < far * far) l.add((EntityPlayerMP) o);
        return l;
    }

    /** Tells the others who are near him; "who" is put into it for them. */
    public static void others(EntityPlayerMP p, String about, NBTTagCompound t) {
        if (many(p.worldObj) < 2) return;
        t.setInteger("who", p.getEntityId());
        for (EntityPlayerMP o : about(p, SIGHT)) Wire.to(o, about, (NBTTagCompound) t.copy());
    }

    /** Something short that he has just done, by a word: "cast", "drink", "struck", "landed". */
    public static void deed(EntityPlayerMP p, String what, NBTTagCompound t) {
        if (many(p.worldObj) < 2) return;
        t = t == null ? new NBTTagCompound() : (NBTTagCompound) t.copy();
        t.setString("do", what);
        others(p, "deed", t);
    }

    /** A blow of his, or of his dragon's, or a spell, has met somebody. */
    public static void landed(EntityPlayerMP p, net.minecraft.entity.Entity on, String made, Vec3 at, Vec3 way, float harm, boolean heavy, boolean critical, String had) {
        if (many(p.worldObj) < 2) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("on", on.getEntityId());
        t.setString("made", made);
        t.setDouble("ax", at.xCoord);
        t.setDouble("ay", at.yCoord);
        t.setDouble("az", at.zCoord);
        if (way != null) {
            t.setFloat("wx", (float) way.xCoord);
            t.setFloat("wy", (float) way.yCoord);
            t.setFloat("wz", (float) way.zCoord);
        }
        t.setFloat("harm", harm);
        t.setBoolean("heavy", heavy);
        t.setBoolean("crit", critical);
        t.setString("had", had);
        deed(p, "landed", t);
    }

    /** What he looks like, for the others: often enough that whoever comes round a corner sees him as he is. */
    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || many(e.world) < 2 || e.world.getTotalWorldTime() % 5 != 0 || !HoardWorld.is(e.world)) return;
        for (EntityPlayer o : e.world.playerEntities) {
            if (!(o instanceof EntityPlayerMP)) continue;
            EntityPlayerMP p = (EntityPlayerMP) o;
            Fighter f = Fighter.of(p);
            NBTTagCompound t = new NBTTagCompound(), d = Hero.of(p).page("dragon");
            t.setString("weapon", f.kit.bare() ? "" : f.kit.weapon().id);
            t.setString("armour", f.kit.armour);
            t.setInteger("stage", d.getInteger("stage"));
            t.setFloat("health", p.getHealth() / p.getMaxHealth());
            t.setBoolean("down", f.isDying());
            if (f.down() != null) {
                t.setFloat("left", f.down().left());
                t.setFloat("pull", f.down().pulled());
            }
            t.setBoolean("guard", com.hoard.game.fight.Combat.isGuarding(p));
            others(p, "friend", t);
        }
    }
}
