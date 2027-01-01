package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.land.Places;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Beaten;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The places the four dragons keep, who is in them, and what the country has been given back so far. */
public final class Lairs {
    public static final String[] ALL = Beaten.ALL;
    private static final double NEAR = 100, FAR = 150;
    private static final Map<String, EntityFoe> HERE = new HashMap<String, EntityFoe>();
    /** Those who have been told how the country stands. */
    private static final Set<Integer> TOLD = new HashSet<Integer>();

    private Lairs() {
    }

    static void register() {
        com.hoard.game.net.Wire.onServer("west", (p, t) -> {
            if (page(p).getBoolean("vesper open") && !dead(p, "vesper")) Vesper.there(p);
        });
        com.hoard.game.net.Wire.onServer("east", (p, t) -> Vesper.home(p));
        Deeds.listen(new Deeds.Ear() {
            @Override
            public void heard(EntityPlayerMP who, String what, String which) {
                if (what.equals(Deeds.OPENED) && which.startsWith("lair ")) {
                    // A way that is open is open to everybody.
                    for (EntityPlayer o : who.worldObj.playerEntities) if (o instanceof EntityPlayerMP) {
                        page((EntityPlayerMP) o).setBoolean(which.substring(5) + " open", true);
                        tell((EntityPlayerMP) o, "");
                    }
                    if (which.equals("lair vesper") && !dead(who, "vesper")) Vesper.there(who);
                }
                if (what.equals(Deeds.RESTED) || what.equals(Deeds.DIED)) for (EntityFoe f : HERE.values()) if (f.dying < 0 && f.mind instanceof Wyrm && !Camps.kept(who, f.posX, f.posZ)) ((Wyrm) f.mind).calm();
            }
        });
    }

    static void clear() {
        HERE.clear();
        TOLD.clear();
    }

    static NBTTagCompound page(EntityPlayerMP p) {
        return com.hoard.game.coop.Country.page(p, "dragons");
    }

    public static boolean dead(EntityPlayerMP p, String dragon) {
        return page(p).getBoolean(dragon + " dead");
    }

    /** How many of them are dead. The rest of the country hears about it, and is not as sure of itself as it was. */
    public static int dead(EntityPlayerMP p) {
        int n = 0;
        for (String d : ALL) if (dead(p, d)) n++;
        return n;
    }

    /** Whether one of the great ones is having it out with somebody here. Everybody else has the sense to stay out of it. */
    static boolean busy(net.minecraft.entity.Entity e) {
        for (EntityFoe f : HERE.values()) if (f.dying < 0 && f.mind instanceof Wyrm && ((Wyrm) f.mind).act > 0 && f.getDistanceToEntity(e) < 60) return true;
        return false;
    }

    static Mind mind(EntityFoe f) {
        Places.Place at = Hoard.places().one("lair " + f.kind.id);
        double x = at == null ? f.posX : at.x, y = at == null ? f.posY : at.y, z = at == null ? f.posZ : at.z, far = at == null ? 30 : at.size;
        if (f.kind.id.equals("dirge")) return new Dirge(f, x, y, z, far);
        if (f.kind.id.equals("kiln")) return new Kiln(f, x, y, z, far);
        if (f.kind.id.equals("vesper")) return new Vesper(f);
        return new Hawthorn(f, x, y, z, far);
    }

    static void tick(World w) {
        if (w.getTotalWorldTime() % 10 != 0) return;
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && TOLD.add(p.getEntityId())) back((EntityPlayerMP) p);
        // With every dragon that is gone the rest of them have more to be afraid of, and it does not make them kinder.
        Band.nerve = 0;
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP) Band.nerve = Math.max(Band.nerve, dead((EntityPlayerMP) p));
        for (String id : ALL) {
            Places.Place at = Hoard.places().one("lair " + id);
            if (at == null || !com.hoard.rpg.Foe.known(id)) continue;
            if (id.equals("vesper")) at = new Places.Place(at.name, Vesper.X, Vesper.Y, Vesper.Z, 0, 60);
            EntityPlayerMP near = null;
            double d = 1e9;
            for (EntityPlayer p : w.playerEntities) {
                double k = Math.sqrt(Legs.sq(p.posX - at.x, p.posZ - at.z));
                if (!(p instanceof EntityPlayerMP) || k > d) continue;
                d = k;
                near = (EntityPlayerMP) p;
            }
            EntityFoe f = HERE.get(id);
            if (f != null && (f.isDead || d > FAR)) {
                // We went down in the same moment as it did, and have woken up a long way off. It is still dead.
                if (!f.isDead && f.dying >= 0 && f.mind instanceof Wyrm) ((Wyrm) f.mind).won();
                f.setDead();
                HERE.remove(id);
            } else if (f == null && near != null && d < NEAR + 60 * (id.equals("vesper") ? 1 : 0) && (id.equals("hawthorn") || page(near).getBoolean(id + " open"))) HERE.put(id, come(w, id, at, dead(near, id)));
        }
    }

    /** Somebody has just come into this country, for the first time or again. */
    private static void back(EntityPlayerMP p) {
        // Left in the middle of the last fight: there is nothing out there to stand on, and no dragon under us.
        if (Beaten.outAtSea(p.posX)) Vesper.home(p);
        tell(p, "");
        for (String id : Beaten.owed(what -> page(p).getBoolean(what))) {
            // It is dying before the others' eyes this moment, and will be told to all of us when it is over.
            if (HERE.get(id) != null && !HERE.get(id).isDead && HERE.get(id).dying >= 0) continue;
            page(p).setBoolean(Beaten.dead(id), true);
            Foes.spill(p, p.posX, p.posY + 2, p.posZ, com.hoard.rpg.Foe.of(id).coins);
            Deeds.tell(p, Deeds.KILLED, id);
            tell(p, id);
            Deeds.tell(p, Deeds.FREED, id);
        }
    }

    private static EntityFoe come(World w, String id, Places.Place at, boolean dead) {
        EntityFoe f = new EntityFoe(w).become(id);
        // Whether or not the country round it is there yet.
        f.forceSpawn = true;
        if (id.equals("vesper")) {
            // She is where she says she is, and when she is dead there is nothing left of her at all.
            if (dead) f.setDead();
            else w.spawnEntityInWorld(f);
            return f;
        }
        double y = Ways.floor(w, at.x, at.y + 1, at.z, 8);
        f.setLocationAndAngles(at.x, y, at.z, at.yaw, 0);
        f.home(at.x, y, at.z, at.yaw);
        f.mood = f.mind.job = Motion.SLEEP;
        if (dead) {
            // What is left of her stays where she lay down, and things grow on it.
            f.dying = 99;
            f.setHealth(1);
            ((Wyrm) f.mind).gone = true;
        }
        w.spawnEntityInWorld(f);
        return f;
    }

    /** Tells somebody's client what the country has back, and which of it has just this moment come. */
    static void tell(EntityPlayerMP p, String now) {
        NBTTagCompound t = new NBTTagCompound();
        for (String d : ALL) t.setBoolean(d, dead(p, d));
        t.setString("now", now);
        t.setBoolean("west", page(p).getBoolean("vesper open") && !dead(p, "vesper"));
        Wire.to(p, "country", t);
    }
}
