package com.hoard.game.hero;

import com.hoard.game.coop.Near;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * The Long Candle as the server knows it: who has it in his hands, where it stands, how well it burns. Each of us blows out his own; here it is
 * only written down, for the others to see and for whatever keeps away from it.
 */
public final class Light {
    private Light() {
    }

    public static void register() {
        Wire.onServer("candle", Light::told);
        FMLCommonHandler.instance().bus().register(new Light());
    }

    private static NBTTagCompound page(EntityPlayerMP p) {
        return Hero.of(p).page("light");
    }

    private static void told(EntityPlayerMP p, NBTTagCompound t) {
        int mode = t.getByte("mode");
        float size = t.getFloat("size");
        double x = t.getDouble("x"), y = t.getDouble("y"), z = t.getDouble("z");
        if (mode < 0 || mode > 2 || !(size >= 0 && size <= 1) || !(p.getDistanceSq(x, y, z) < 90 * 90)) return;
        Story s = Story.of(p);
        int fire = s.tale.step("fire");
        if (mode > 0 && !(fire == 3 && s.items("longcandle") > 0 || fire == 4 && s.tale.flag("light.brought"))) mode = 0;
        NBTTagCompound n = page(p);
        n.setByte("mode", (byte) mode);
        n.setFloat("size", mode == 0 ? 0 : size);
        n.setDouble("x", x);
        n.setDouble("y", y);
        n.setDouble("z", z);
        n.setLong("at", p.worldObj.getTotalWorldTime());
        Near.others(p, "candle", (NBTTagCompound) n.copy());
    }

    @SubscribeEvent
    public void in(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP) || !HoardWorld.is(e.player.worldObj)) return;
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        if (page(p).getByte("mode") != 0) Wire.to(p, "candle", (NBTTagCompound) page(p).copy());
    }

    /** The nearest flame that somebody has brought here: x, y, z of its foot, how big it is and how far off; null if none is within that. */
    public static double[] near(Entity e, double within) {
        double[] best = null;
        for (Object o : e.worldObj.playerEntities) {
            if (!(o instanceof EntityPlayerMP)) continue;
            EntityPlayerMP p = (EntityPlayerMP) o;
            NBTTagCompound n = page(p);
            int mode = n.getByte("mode");
            if (mode == 0 || n.getFloat("size") <= 0) continue;
            double x = mode == 1 ? p.posX : n.getDouble("x"), y = mode == 1 ? p.posY : n.getDouble("y"), z = mode == 1 ? p.posZ : n.getDouble("z");
            double d = Math.sqrt(e.getDistanceSq(x, y, z));
            if (d > within || best != null && best[4] <= d) continue;
            best = new double[]{x, y, z, n.getFloat("size"), d};
        }
        return best;
    }

    /** He has called for the bellows. How often, in this fight, is for the other side to count. */
    public static void nobody(Entity lord) {
        for (Object o : lord.worldObj.playerEntities) if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).getDistanceToEntity(lord) < 80) Wire.to((EntityPlayerMP) o, "bellows", new NBTTagCompound());
    }

    /** Whether he has it in both his hands. */
    public static boolean carries(EntityPlayer p) {
        return p instanceof EntityPlayerMP && page((EntityPlayerMP) p).getByte("mode") == 1;
    }
}
