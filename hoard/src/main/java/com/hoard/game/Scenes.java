package com.hoard.game;

import com.hoard.game.fight.Fighter;
import com.hoard.game.net.Wire;
import com.hoard.rpg.story.Scene;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shows a scene, from the server: {@code Scenes.play(p, "hald.rise", () -> lord.wake())}. Everybody near sees it, nobody is hurt while it
 * lasts, and what is to come after it comes when the last of them has his own eyes back, or has had time enough to. How one is written is in docs/SCENES.md.
 */
public final class Scenes {
    private static final class Running {
        final int id;
        int about;
        final Set<Integer> who = new HashSet<Integer>();
        int left;
        Runnable now, then;

        Running(int id) {
            this.id = id;
        }
    }

    /** Whoever is further away than this keeps his own eyes. */
    public static final double NEAR = 60;
    private static final List<Running> ON = new ArrayList<Running>();
    private static int last;

    private Scenes() {
    }

    static void register() {
        FMLCommonHandler.instance().bus().register(new Scenes());
        Wire.onServer("seen", (p, t) -> {
            for (Running r : ON) if (r.id == t.getInteger("id")) {
                if (r.who.remove(p.getEntityId())) Fighter.of(p).settle(30);
            }
        });
        // Whoever it is about gives the word for everybody.
        Wire.onServer("now", (p, t) -> {
            for (Running r : new ArrayList<Running>(ON)) if (r.id == t.getInteger("id") && r.now != null && r.about == p.getEntityId()) r.now.run();
        });
    }

    /** Whether there is one of that name. */
    public static boolean has(String name) {
        return Scenes.class.getResource("/assets/hoard/words/scenes/" + name + ".txt") != null;
    }

    /** A name of one in words/scenes, or the words themselves. */
    public static void play(EntityPlayerMP about, String scene) {
        play(about, scene, null);
    }

    public static void play(EntityPlayerMP about, String scene, Runnable then) {
        play(about, scene, null, then);
    }

    /** With something the country does in the middle of it, each time the scene says "now". It may be begun while somebody is still talking, and waits for that. */
    public static void play(EntityPlayerMP about, String scene, Runnable now, Runnable then) {
        Scene s;
        try {
            s = Scene.of(scene);
        } catch (RuntimeException e) {
            // A scene that cannot be read must not keep anybody from the fight behind it.
            Hoard.LOG.error("no scene", e);
            if (then != null) then.run();
            return;
        }
        Running r = new Running(++last);
        r.now = now;
        r.then = then;
        r.about = about.getEntityId();
        r.left = (int) (s.long_ * 20) + (now == null ? 60 : 900);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("id", r.id);
        t.setString("scene", scene);
        for (EntityPlayer o : new ArrayList<EntityPlayer>(about.worldObj.playerEntities)) {
            if (!(o instanceof EntityPlayerMP) || o != about && o.getDistanceSqToEntity(about) > NEAR * NEAR) continue;
            r.who.add(o.getEntityId());
            Fighter.of((EntityPlayerMP) o).settle(r.left);
            Wire.to((EntityPlayerMP) o, "scene", (NBTTagCompound) t.copy());
        }
        ON.add(r);
    }

    /** Whether one is being shown. */
    public static boolean on() {
        return !ON.isEmpty();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ON.isEmpty()) return;
        List<Running> over = new ArrayList<Running>();
        for (Running r : ON) if (--r.left <= 0 || r.who.isEmpty()) over.add(r);
        ON.removeAll(over);
        for (Running r : over) if (r.then != null) r.then.run();
    }

    /** Another country. */
    public static void clear() {
        ON.clear();
    }
}
