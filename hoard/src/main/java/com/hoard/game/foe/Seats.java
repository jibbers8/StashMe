package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.hero.Story;
import com.hoard.rpg.Beaten;
import com.hoard.rpg.Foe;
import com.hoard.rpg.story.Quests;
import com.hoard.rpg.story.Tale;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Where the five great ones of the realm sit, and which of them is there: the marks "seat sorrel" and so on. What has been done to them stands on the same page as the dragons. */
public final class Seats {
    private static final double NEAR = 90, FAR = 130;
    private static final Map<String, EntityFoe> HERE = new HashMap<String, EntityFoe>();
    private static final Set<Integer> TOLD = new HashSet<Integer>();

    private Seats() {
    }

    static void register() {
        Deeds.listen((who, what, which) -> {
            // The words themselves may say that it is over: "do:felled.sorrel".
            if (what.equals(Deeds.FELLED)) for (EntityFoe f : Foes.all()) if (f.kind.id.equals(which) && f.mind instanceof Lord && ((Lord) f.mind).act == Lord.YIELDED) ((Lord) f.mind).talked(who);
            if (what.equals(Deeds.TALKED) && which.startsWith("lord.")) for (EntityFoe f : Foes.all()) if (f.kind.id.equals(which.substring(5)) && f.mind instanceof Lord && f.getDistanceSqToEntity(who) < 30 * 30) ((Lord) f.mind).talked(who);
            if (what.equals(Deeds.RESTED) || what.equals(Deeds.DIED)) for (EntityFoe f : Foes.all()) if (f.mind instanceof Lord && !Camps.kept(who, f.posX, f.posZ)) ((Lord) f.mind).calm();
        });
    }

    /** Somebody has been told this much of it by a lord. */
    public static void heard(EntityPlayerMP who, String by, int node) {
        if (by.startsWith("lord.")) for (EntityFoe f : Foes.all()) if (f.kind.id.equals(by.substring(5)) && f.mind instanceof Lord && f.getDistanceSqToEntity(who) < 30 * 30) ((Lord) f.mind).heard(node);
    }

    static void clear() {
        HERE.clear();
        TOLD.clear();
    }

    static NBTTagCompound page(EntityPlayerMP p) {
        return Lairs.page(p);
    }

    /** Beaten, and all that had to be said about it has been said. */
    public static boolean felled(EntityPlayerMP p, String who) {
        return page(p).getBoolean(Beaten.dead(who));
    }

    /**
     * Whether he is at home, as the story stands. Orla sits in the throne hall on the one night only, when whoever makes that night raises
     * "orla.waits"; the others are where they always are, once the story has come to them if it has such a chapter.
     */
    private static boolean there(String id, Tale t) {
        if (id.equals("orla")) return t.flag("orla.waits");
        String quest = id.equals("sorrel") ? "coat" : id.equals("amaranth") ? "sun" : "";
        return !Quests.has(quest) || t.step(quest) != 0;
    }

    static Mind mind(EntityFoe f) {
        Places.Place at = Hoard.places().one("seat " + f.kind.id);
        // Put down somewhere else, to be tried: then that is his seat.
        boolean here = at != null && (f.posX != 0 || f.posZ != 0) && Legs.sq(f.posX - at.x, f.posZ - at.z) < 40 * 40;
        double x = here ? at.x : f.posX, y = here ? at.y : f.posY, z = here ? at.z : f.posZ, far = here ? at.size : 13;
        return make(f.kind.id, f, x, y, z, far);
    }

    private static Lord make(String id, EntityFoe f, double x, double y, double z, double far) {
        // One line for each of them.
        if (id.equals("sorrel")) return new Sorrel(f, x, y, z, far);
        if (id.equals("orla")) return new Orla(f, x, y, z, far);
        if (id.equals("fenn")) return new Fenn(f, x, y, z, far);
        if (id.equals("amaranth")) return new Amaranth(f, x, y, z, far);
        if (id.equals("hald")) return new Hald(f, x, y, z, far);
        return new Plain(f, x, y, z, far);
    }

    /** Somebody who has no mind of his own yet. He fights with whatever moves he has been given. */
    private static final class Plain extends Lord {
        Plain(EntityFoe me, double cx, double cy, double cz, double far) {
            super(me, cx, cy, cz, far);
        }

        @Override
        void fight(double gap, double side) {
            face(me.kind.turn);
            Foe.Move m = rest > 0 || Math.abs(side) > 40 ? null : any(gap);
            if (m != null) does(m.act);
            else steps(gap > me.kind.stand ? me.kind.run : gap < me.kind.stand - 1 ? -1.6 : 0, rest > 0 ? me.kind.walk : 0);
        }
    }

    static void tick(World w) {
        if (w.getTotalWorldTime() % 10 != 5) return;
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && TOLD.add(p.getEntityId())) agree((EntityPlayerMP) p);
        for (String id : Beaten.LORDS) {
            Places.Place at = Hoard.places().one("seat " + id);
            if (at == null || !Foe.known(id)) continue;
            EntityPlayerMP near = null;
            double d = 1e9;
            for (EntityPlayer p : w.playerEntities) {
                double k = Math.sqrt(Legs.sq(p.posX - at.x, p.posZ - at.z));
                if (!(p instanceof EntityPlayerMP) || k > d) continue;
                d = k;
                near = (EntityPlayerMP) p;
            }
            EntityFoe f = HERE.get(id);
            boolean lost = f != null && w.getEntityByID(f.getEntityId()) != f;
            if (f != null && (f.isDead || lost || d > FAR || f.mind instanceof Lord && ((Lord) f.mind).gone())) {
                f.setDead();
                HERE.remove(id);
            } else if (f == null && near != null && d < NEAR && w.isBlockLoaded(new net.minecraft.util.BlockPos(at.x, 64, at.z), false) && !felled(near, id) && there(id, Story.of(near).tale)) HERE.put(id, come(w, id, at, near));
        }
    }

    private static EntityFoe come(World w, String id, Places.Place at, EntityPlayerMP near) {
        EntityFoe f = new EntityFoe(w);
        double y = Ways.floor(w, at.x, at.y + 1, at.z, 8);
        // First there and then himself: his mind wants to know where it is.
        f.setLocationAndAngles(at.x, y, at.z, at.yaw, 0);
        f.become(id);
        f.home(at.x, y, at.z, at.yaw);
        f.forceSpawn = true;
        Lord l = (Lord) f.mind;
        f.mood = l.sits();
        if (page(near).getBoolean(Beaten.beaten(id))) {
            f.setHealth(1);
            l.kneelsStill();
        }
        w.spawnEntityInWorld(f);
        return f;
    }

    /** The tale and the country are two files, and one of them may be older than the other. */
    private static void agree(EntityPlayerMP p) {
        Tale t = Story.of(p).tale;
        for (String id : Beaten.LORDS) {
            if (t.flag("felled." + id)) {
                page(p).setBoolean(Beaten.beaten(id), true);
                page(p).setBoolean(Beaten.dead(id), true);
            } else if (felled(p, id)) Deeds.tell(p, Deeds.FELLED, id);
            if (page(p).getBoolean(Beaten.beaten(id))) t.raise("down." + id);
        }
    }

    /** Whether one of them is having it out with somebody here, or is on his knees and waiting to be spoken to. */
    static boolean busy(net.minecraft.entity.Entity e) {
        for (EntityFoe f : HERE.values()) if (f.mind instanceof Lord && ((Lord) f.mind).act > 0 && ((Lord) f.mind).act <= Lord.YIELDED && f.getDistanceToEntity(e) < 40) return true;
        return false;
    }
}
