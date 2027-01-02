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
        Wire.onServer("dream", (p, t) -> dream(p, t.getString("id"), t.getInteger("n")));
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
                // The forty have been told, and their captain has said what she had to say to that.
                if (what.equals(Deeds.TALKED) && which.equals("lord.dirge")) {
                    com.hoard.rpg.story.Tale t = com.hoard.game.hero.Story.of(who).tale;
                    String how = t.flag("dead.sworn") ? "dead.sworn" : t.flag("dead.freed") ? "dead.freed" : null;
                    if (how != null && !t.flag("freed.dirge")) for (EntityPlayer o : new java.util.ArrayList<EntityPlayer>(who.worldObj.playerEntities)) if (o instanceof EntityPlayerMP) {
                        // One of us has answered for all of us.
                        com.hoard.game.hero.Story.of((EntityPlayerMP) o).tale.raise(how);
                        Deeds.tell((EntityPlayerMP) o, Deeds.FREED, "dirge");
                    }
                }
                // What is left to do about him begins at once. It is over when it is over, and only then does anybody hear of it: see Kiln.over.
                if ((what.equals(Deeds.JUDGED) || what.equals(Deeds.FREED)) && which.equals("kiln") && HERE.get("kiln") != null && HERE.get("kiln").mind instanceof Kiln) ((Kiln) HERE.get("kiln").mind).settled(com.hoard.game.hero.Story.of(who).tale.flag("kiln.loose"));
                // Whoever falls in a dream wakes where he fell asleep anyway.
                if (what.equals(Deeds.DIED) && who.getUniqueID().equals(dreamer)) {
                    over();
                    com.hoard.game.hero.Hero.of(who).page("fight").removeTag("dream");
                }
            }
        });
    }

    /** Whether what is to become of that one is still going on before our eyes. */
    public static boolean ending(String id) {
        EntityFoe f = HERE.get(id);
        return f != null && !f.isDead && f.mind instanceof Kiln && ((Kiln) f.mind).ending();
    }

    static void clear() {
        HERE.clear();
        TOLD.clear();
        dreamer = null;
        dreamt = "";
    }

    // ---- a fight once more, asleep beside a hearth

    /** Which of them is being dreamt of, by whom, and beside which hearth. Only the hearth is written down, for whoever leaves in the middle of it: that is where he wakes. */
    private static String dreamt = "";
    private static java.util.UUID dreamer;
    private static int beside;

    /** Out over the sea there is nothing to wake up on, so nobody dreams of Vesper. */
    private static void dream(EntityPlayerMP p, String id, int hearth) {
        Places.Place h = Hoard.places().one("hearth " + hearth), at = Hoard.places().one("lair " + id), door = Hoard.places().one(id.equals("dirge") ? "door orrin" : id.equals("kiln") ? "door forge" : "sight sorrow");
        if (!Beaten.DREAMS || dreamer != null || h == null || at == null || door == null || id.equals("vesper") || !com.hoard.rpg.Foe.known(id) || !dead(p, id) || Legs.sq(p.posX - h.x, p.posZ - h.z) > 400) return;
        // Not over the head of a friend who happens to be there.
        for (EntityPlayer o : p.worldObj.playerEntities) if (o != p && Legs.sq(o.posX - at.x, o.posZ - at.z) < (NEAR + 20) * (NEAR + 20)) return;
        EntityFoe f = HERE.get(id);
        if (f != null && !f.isDead && !(f.mind instanceof Wyrm && ((Wyrm) f.mind).gone)) return;
        if (f != null) f.setDead();
        HERE.remove(id);
        dreamt = id;
        dreamer = p.getUniqueID();
        beside = hearth;
        com.hoard.game.hero.Hero.of(p).page("fight").setInteger("dream", hearth);
        double d = Math.sqrt(Legs.sq(at.x - door.x, at.z - door.z)), x = door.x + (at.x - door.x) / d * 4, z = door.z + (at.z - door.z) / d * 4;
        p.playerNetServerHandler.setPlayerLocation(x, Ways.floor(p.worldObj, x, door.y + 2, z, 12) + .05, z, (float) Math.toDegrees(Math.atan2(-(at.x - x), at.z - z)), 0);
    }

    /** It goes back to being what it is: bones, with things growing on them. */
    private static void over() {
        EntityFoe f = HERE.remove(dreamt);
        // With whatever it has called up.
        if (f != null && f.dying < 0 && f.mind instanceof Wyrm) ((Wyrm) f.mind).calm();
        if (f != null) f.setDead();
        Shots.clear();
        dreamt = "";
        dreamer = null;
    }

    /** One of them is beaten that was only dreamt of. Nothing comes of it but waking up. */
    static boolean onlyDreamt(EntityFoe f) {
        if (!f.kind.id.equals(dreamt) || HERE.get(dreamt) != f) return false;
        wake(true);
        return true;
    }

    private static void wake(boolean won) {
        EntityPlayerMP who = null;
        for (EntityPlayerMP p : net.minecraft.server.MinecraftServer.getServer().getConfigurationManager().playerEntityList) if (p.getUniqueID().equals(dreamer)) who = p;
        int n = beside;
        over();
        if (who == null) return;
        com.hoard.game.hero.Hero.of(who).page("fight").removeTag("dream");
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("won", won);
        Wire.to(who, "woke", t);
        com.hoard.game.hero.Story.wake(who, n);
    }

    /** Whether that one is part of a dream: nothing anybody has of it is there in the morning. */
    static boolean dreaming(EntityFoe f) {
        Places.Place at = dreamt.isEmpty() || f.camp != null ? null : Hoard.places().one("lair " + dreamt);
        return at != null && Legs.sq(f.posX - at.x, f.posZ - at.z) < NEAR * NEAR;
    }

    /** Whoever goes while he dreams is written down beside his hearth, and wakes there when he comes back. */
    public static void left(EntityPlayerMP p) {
        if (!p.getUniqueID().equals(dreamer)) return;
        Places.Place h = Hoard.places().one("hearth " + beside);
        over();
        double a = Math.toRadians(h.yaw), x = h.x - Math.sin(a) * 2.4, z = h.z + Math.cos(a) * 2.4;
        p.setPosition(x, Ways.floor(p.worldObj, x, h.y + 1, z, 6) + .05, z);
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
        if (dreamer != null) {
            EntityPlayer who = w.getPlayerEntityByUUID(dreamer);
            Places.Place at = Hoard.places().one("lair " + dreamt);
            // Walked out of it.
            if (who == null) over();
            else if (Legs.sq(who.posX - at.x, who.posZ - at.z) > NEAR * NEAR) wake(false);
        }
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
            // Its piece of the country can be let go while we are still near enough to come back: then it is out of the world, and nobody says so.
            boolean lost = f != null && w.getEntityByID(f.getEntityId()) != f;
            if (f != null && (f.isDead || lost || d > FAR)) {
                // We went down in the same moment as it did, and have woken up a long way off. It is still dead.
                if (!f.isDead && f.dying >= 0 && f.mind instanceof Wyrm) ((Wyrm) f.mind).won();
                if (f.mind instanceof Kiln) ((Kiln) f.mind).over();
                f.setDead();
                HERE.remove(id);
            } else if (f == null && near != null && w.isBlockLoaded(new net.minecraft.util.BlockPos(at.x, 64, at.z), false) && d < NEAR + 40 * (id.equals("vesper") ? 1 : 0) && (id.equals("hawthorn") || page(near).getBoolean(id + " open")) && (!id.equals("kiln") || id.equals(dreamt) || Kiln.there(near))) {
                HERE.put(id, f = come(w, id, at, dead(near, id) && !id.equals(dreamt)));
                if (id.equals("kiln") && !id.equals(dreamt) && !dead(near, id) && Kiln.waits(near)) ((Kiln) f.mind).lain();
            }
        }
    }

    /** The tale and the country are two files, and one of them may be older than the other: whatever either of them knows has happened. */
    private static void agree(EntityPlayerMP p) {
        com.hoard.rpg.story.Tale t = com.hoard.game.hero.Story.of(p).tale;
        String[][] ways = {{"dead", "5", "dirge"}, {"fire", "4", "kiln"}, {"sun", "5", "vesper"}};
        for (String[] w : ways) if (t.step(w[0]) < 0 || t.step(w[0]) > Integer.parseInt(w[1])) page(p).setBoolean(w[2] + " open", true);
        for (String id : ALL) {
            if (t.flag("freed." + id)) page(p).setBoolean(Beaten.dead(id), true);
            else if (dead(p, id)) judged(p, id);
        }
        for (com.hoard.rpg.Haunts.Camp c : com.hoard.rpg.Haunts.all()) {
            if (!c.named) continue;
            if (t.flag("cleared." + c.name.replaceFirst("^camp ", "").replace(' ', '.'))) Camps.page(p).setBoolean(c.name + " cleared", true);
            else if (Camps.cleared(p, c.name)) Deeds.tell(p, Deeds.CLEARED, c.name);
        }
    }

    /** Somebody has just come into this country, for the first time or again. */
    private static void back(EntityPlayerMP p) {
        // Left in the middle of the last fight: there is nothing out there to stand on, and no dragon under us.
        if (Beaten.outAtSea(p.posX)) Vesper.home(p);
        int slept = com.hoard.game.hero.Hero.of(p).page("fight").getInteger("dream");
        if (slept > 0) {
            com.hoard.game.hero.Hero.of(p).page("fight").removeTag("dream");
            com.hoard.game.hero.Story.wake(p, slept);
        }
        agree(p);
        tell(p, "");
        for (String id : Beaten.owed(what -> page(p).getBoolean(what))) {
            if (id.equals("kiln") && Kiln.waits(p)) continue;
            // It is dying before the others' eyes this moment, and will be told to all of us when it is over.
            if (HERE.get(id) != null && !HERE.get(id).isDead && HERE.get(id).dying >= 0) continue;
            page(p).setBoolean(Beaten.dead(id), true);
            Foes.spill(p, p.posX, p.posY + 2, p.posZ, com.hoard.rpg.Foe.of(id).coins);
            Deeds.tell(p, Deeds.KILLED, id);
            tell(p, id);
            judged(p, id);
        }
    }

    /** How far in behind the mouth of the furnace it is as deep as he is high. */
    static final double IN = 7;

    /** Kiln comes up out of the furnace, before the eyes of whoever is there to see it. */
    static void climbs(EntityPlayerMP who) {
        Places.Place at = Hoard.places().one("lair kiln"), f = Hoard.places().one("furnace");
        for (EntityPlayer o : who.worldObj.playerEntities) if (o instanceof EntityPlayerMP) page((EntityPlayerMP) o).setBoolean("kiln open", true);
        if (at == null || HERE.get("kiln") != null || dead(who, "kiln")) return;
        EntityFoe k = come(who.worldObj, "kiln", at, false);
        HERE.put("kiln", k);
        double fx = f == null ? 0 : f.x - at.x, fz = f == null ? -1 : f.z - at.z, d = Math.max(1, Math.sqrt(fx * fx + fz * fz));
        ((Kiln) k.mind).climbs(who, f == null ? at.x : f.x + fx / d * IN, f == null ? at.z - 27 : f.z + fz / d * IN);
    }

    /** It is dead, and that is all there is to say about a dragon; but Dirge had forty people in there with him, and they are waiting to be told something. */
    static void judged(EntityPlayerMP p, String id) {
        if (id.equals("dirge") && com.hoard.rpg.story.People.of("lord.dirge") != null) com.hoard.game.hero.Story.of(p).tale.raise("down.dirge");
        else Deeds.tell(p, Deeds.FREED, id);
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
