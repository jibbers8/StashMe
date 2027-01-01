package com.hoard.game.roam;

import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Foes;
import com.hoard.game.hero.Hero;
import com.hoard.game.hero.Kit;
import com.hoard.game.hero.Story;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Asked;
import com.hoard.rpg.story.Wayside;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/** What is left, once and for all, of the things one meets on the way: what was given, what was taken, and who got angry about it. */
public final class Roads {
    private static final Roads I = new Roads();

    private Roads() {
    }

    public static void register() {
        Wire.onServer("roam", I::told);
        FMLCommonHandler.instance().bus().register(I);
    }

    private void told(EntityPlayerMP p, NBTTagCompound t) {
        String what = t.getString("do"), id = t.getString("id");
        Story s = Story.of(p);
        if (what.equals("flag")) {
            if (Asked.flag(id)) s.tale.raise(id);
        } else if (what.equals("found")) {
            if (Asked.found(id)) s.found(id);
        }
        else if (what.equals("press")) {
            for (Object o : p.worldObj.playerEntities) if (o != p && ((EntityPlayerMP) o).getDistanceToEntity(p) < 60) Wire.to((EntityPlayerMP) o, "roam", t);
        } else if (what.equals("play")) {
            for (Object o : p.worldObj.playerEntities) if (o != p && ((EntityPlayerMP) o).getDistance(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")) < 150) Wire.to((EntityPlayerMP) o, "roam", t);
        } else if (what.equals("aboard")) p.fallDistance = 0;
        else if (what.equals("lodger")) s.found("lodger", p.posX, p.posZ);
        else if (what.equals("gift")) {
            String[] e = com.hoard.rpg.story.Gifts.of(id);
            if (e == null || s.tale.flag("got." + id)) return;
            // Only from where he is, and only if he got there.
            if (id.equals("knight") && (!s.tale.flag("knight.helped") || s.tale.flag("knight.paid"))) return;
            s.tale.raise("got." + id);
            // What he brings is for all of us, so he brings it once.
            if (id.equals("knight")) s.tale.raise("knight.paid");
            if (id.equals("knight")) s.tale.run(Wayside.brings(e, com.hoard.rpg.story.When.of("done:forty").holds(s.tale)));
            else s.gift(e);
        } else if (what.equals("sip")) {
            Kit k = Kit.of(p);
            if (!Wayside.gives(s.tale::flag, k.flasks)) return;
            k.flasks--;
            k.changed();
            s.tale.raise("knight.helped");
        } else if (what.equals("rouse")) {
            double x = t.getDouble("x"), y = t.getDouble("y"), z = t.getDouble("z");
            double now = System.nanoTime() / 1e9;
            // A friend may have said so already, of the same one.
            if (p.getDistance(x, y, z) > 90 || WOKEN.already(p.getName(), id, x, z, now) || !asked(p).rouse(id, now)) return;
            String once = t.getString("once");
            if (!once.isEmpty() && !once.matches("handcart\\.[0-2]")) return;
            if (!once.isEmpty()) {
                if (s.tale.flag("roused." + once)) return;
                s.tale.raise("roused." + once);
            }
            EntityFoe f = Foes.put(p.worldObj, id, x, y, z, "road");
            f.rotationYaw = f.renderYawOffset = f.rotationYawHead = t.getFloat("yaw");
            f.hunt(p);
            WOKEN.woke(p.getName(), id, x, z, now);
            for (Object o : p.worldObj.playerEntities) if (o != p && ((EntityPlayerMP) o).getDistance(x, y, z) < 150) Wire.to((EntityPlayerMP) o, "roam", t);
        } else if (what.equals("rest")) {
            // Under the oak, and not with anybody after us.
            if (by(p, "aside.oak.bed") && !beset(p)) com.hoard.game.fight.Fighter.of(p).heal(p.getMaxHealth());
        }
        else if (what.equals("door")) {
            Places.Place to = Hoard.places().one(id);
            // Out of the opening and one step on, with our back to it.
            if (to != null && (id.equals("aside.door.out") ? by(p, "aside door") : id.equals("aside door") && by(p, "aside.door.out"))) {
                int[] o = opening(to);
                p.playerNetServerHandler.setPlayerLocation(Math.floor(to.x) + .5, to.y, Math.floor(to.z) + .5, (float) Math.toDegrees(Math.atan2(o[0], -o[1])), 0);
            }
        } else if (what.equals("purse")) take(p);
        else if (what.equals("purse back")) give(p);
    }

    private static final com.hoard.rpg.Woken WOKEN = new com.hoard.rpg.Woken();
    private static final java.util.Map<String, Asked> ASKED = new java.util.HashMap<String, Asked>();

    /** Nobody is left here. What was woken in this country sleeps in the next. */
    public static void forget() {
        WOKEN.forget();
        ASKED.clear();
    }

    private static Asked asked(EntityPlayerMP p) {
        Asked a = ASKED.get(p.getName());
        if (a == null) ASKED.put(p.getName(), a = new Asked());
        return a;
    }

    /** Whether he stands at that place. */
    private static boolean by(EntityPlayerMP p, String mark) {
        Places.Place m = Hoard.places().one(mark);
        return m != null && p.getDistance(m.x, m.y, m.z) < 6;
    }

    private static boolean beset(EntityPlayerMP p) {
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityFoe && !((EntityFoe) o).isDead && ((EntityFoe) o).knowsUs() && ((EntityFoe) o).getDistanceToEntity(p) < 30) return true;
        return false;
    }

    /** Which way from its mark the opening of a door is: the free block with a post on either side of it. */
    public static int[] opening(Places.Place m) {
        int x = (int) Math.floor(m.x), y = (int) Math.floor(m.y + .1), z = (int) Math.floor(m.z);
        for (int i = 0; i < 4; i++) {
            int dx = i == 0 ? 0 : i == 1 ? 0 : i == 2 ? -1 : 1, dz = i == 0 ? -1 : i == 1 ? 1 : 0;
            if (!stands(x + dx, y, z + dz) && stands(x + dx + dz, y, z + dz + dx) && stands(x + dx - dz, y, z + dz - dx)) return new int[]{dx, dz};
        }
        return new int[]{0, -1};
    }

    private static boolean stands(int x, int y, int z) {
        return com.hoard.engine.land.Vox.of(Hoard.land().cell(x, y, z)).solid;
    }

    /** A third of what we have, on its way across a field. It is written down, so that it cannot be lost. */
    private static void take(EntityPlayerMP p) {
        Kit k = Kit.of(p);
        int n = Math.min(200, k.ends / 3);
        if (n <= 0) return;
        k.ends -= n;
        NBTTagCompound g = Hero.of(p).page("purse");
        g.setInteger("ends", g.getInteger("ends") + n);
        k.changed();
    }

    private static void give(EntityPlayerMP p) {
        NBTTagCompound g = Hero.of(p).page("purse");
        int n = g.getInteger("ends");
        if (n <= 0) return;
        g.setInteger("ends", 0);
        Kit k = Kit.of(p);
        k.ends += n;
        k.changed();
    }

    @SubscribeEvent
    public void in(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP && HoardWorld.is(e.player.worldObj)) give((EntityPlayerMP) e.player);
    }
}
