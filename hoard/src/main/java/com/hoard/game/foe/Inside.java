package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Fighter;
import com.hoard.game.hero.Kit;
import com.hoard.game.hero.Story;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Garrison;
import com.hoard.rpg.story.Tale;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** An evening in the captain's hold: whom of us they take for one of themselves, what we carry about in there, and what becomes of it when they do not any more. */
public final class Inside {
    /** One of us, as far as they are concerned. */
    static final class Guest {
        /** His weapon is put away; somebody is speaking to him, or he to somebody. */
        boolean away, talking;
        /** What he carries: "water", "sack", "coat" or nothing. */
        String load = "";
        /** They know that he is none of them. */
        boolean blown;
        /** Who is standing in front of him and wants to know something, and how often he has said the wrong thing. */
        Mate asker;
        int wrong, far, spilt;
        /** How often he has given them a good answer, and for how long nobody else gets up to ask the next thing. */
        int right, quiet;
        /** Somebody has put in a word for us, which he does once. */
        boolean vouched;
        private String sent = "";
    }

    private static final Map<String, Guest> ALL = new HashMap<String, Guest>();
    /** The captain has told them to leave it to him. Until then, or until everybody has lain down for the night. */
    private static boolean stood;
    private static boolean busy;
    private static int alone;
    /** Who of them has gone down since it began. */
    private static final java.util.Set<Integer> DOWN = new java.util.HashSet<Integer>();
    private static EntityFoe captain;

    private Inside() {
    }

    static void register() {
        Wire.onServer("hold", (p, t) -> told(p, t));
        Deeds.listen((who, what, which) -> {
            if (!what.equals(Deeds.RESTED) && !what.equals(Deeds.DIED)) return;
            ALL.remove(who.getName());
            if (Camps.kept(who, who.posX, who.posZ)) return;
            stood = false;
            for (Mate m : mates()) m.calm();
        });
    }

    static void clear() {
        ALL.clear();
        stood = busy = false;
        DOWN.clear();
        alone = 0;
        captain = null;
    }

    static Guest of(EntityPlayerMP p) {
        Guest g = ALL.get(p.getName());
        if (g == null) ALL.put(p.getName(), g = new Guest());
        return g;
    }

    /** Gives somebody his mind and his own face. */
    static void settle(EntityFoe f, String who, float yaw) {
        Garrison.Soul s = Garrison.of(who);
        Places.Place at = Hoard.places().one(Garrison.MARK);
        if (s == null || at == null) return;
        f.face = who;
        f.home(f.homeX, f.homeY, f.homeZ, s.yaw);
        f.rotationYaw = s.yaw;
        f.mind = new Mate(f, s, at.x, at.y, at.z);
    }

    static List<Mate> mates() {
        List<Mate> l = new ArrayList<Mate>();
        for (EntityFoe f : Foes.all()) if (f.mind instanceof Mate && !f.isDead && f.dying < 0) l.add((Mate) f.mind);
        return l;
    }

    // ---- what they think of us

    private static boolean coat(EntityPlayerMP p) {
        return Kit.of(p).armour.equals("coat");
    }

    /** Whether he is taken for one of them, for as long as nobody looks too closely. */
    static boolean passes(EntityPlayerMP p) {
        return coat(p) && !of(p).blown;
    }

    /** Whom nobody there would raise a hand to: one of their own, and whoever the captain has talked to already. He has heard him out, and it is between the two of them. */
    static boolean trusted(EntityPlayerMP p) {
        Tale t = Story.of(p).tale;
        return passes(p) || !of(p).blown && t.flag("met.sorrel") || t.flag("felled.sorrel");
    }

    /** Before the gate. Whoever stands about out there is no business of theirs until he does something, or comes in. */
    static boolean outside(EntityPlayerMP p) {
        Places.Place at = Hoard.places().one(Garrison.MARK);
        return at != null && !of(p).blown && (p.posX - at.x < -14.6 || Legs.sq(p.posX - at.x, p.posZ - at.z) > 26 * 26);
    }

    /** It is the captain's business now, and they stand round and watch. */
    static boolean aside() {
        return busy || stood;
    }

    static Entity captain() {
        return captain;
    }

    /** He stands up and whistles, and they let go. */
    static void stand(EntityFoe by) {
        if (stood) return;
        for (Mate m : mates()) if (m.roused()) stood = true;
        if (!stood) return;
        Foes.noise(by.worldObj, "whistle", by.posX, by.posY + 1.8, by.posZ, 3, 1);
        says(by, "leave");
    }

    /** One of us has struck one of them. */
    static void struck(EntityPlayerMP p) {
        if (!aside()) blow(p);
    }

    /** One of them has seen through one of us, and says so. */
    static void found(EntityPlayerMP p, Mate m) {
        of(p).asker = null;
        m.finds(p);
    }

    static void known(EntityPlayerMP p) {
        blow(p);
    }

    /** Somebody has gone for one of us: whoever is near enough to hear it gets up as well. */
    static void out(EntityPlayerMP p, Mate by) {
        blow(p);
        for (Mate m : mates()) if (m.roused() && m != by) return;
        if (!by.told) says(by.me, "out");
        // Nobody sits at supper with his bow strung.
        for (Mate m : mates()) if (m != by) m.hearOf(p, 12 + (int) (m.me.getDistanceToEntity(by.me) * 4) + (m.soul.kind.endsWith("bowman") ? 130 : 0));
    }

    private static void blow(EntityPlayerMP p) {
        Guest g = of(p);
        g.blown = true;
        g.asker = null;
        drop(p, g);
    }

    private static void drop(EntityPlayerMP p, Guest g) {
        if (g.load.isEmpty()) return;
        Foes.noise(p.worldObj, g.load.equals("water") ? "splash" : "land", p.posX, p.posY + .3, p.posZ, 1, 1);
        g.load = "";
    }

    /** From the words themselves: "do:hold.good". */
    public static void answered(EntityPlayerMP p, boolean good) {
        Guest g = of(p);
        Mate m = g.asker;
        if (m == null) return;
        g.asker = null;
        if (!good && !g.vouched) for (Mate j : mates()) if (j.soul.who.equals("hold.jem") && j.me.getDistanceToEntity(m.me) < 9) {
            // It is his coat, and he knows whose arms are in it, and he has his reasons.
            g.vouched = good = true;
            says(j.me, "knows");
        }
        m.answered(good);
        g.quiet = good ? 700 : 300;
        if (good) {
            g.wrong = 0;
            g.right++;
            // Whoever stood near has heard it too.
            for (Mate o : mates()) if (o.me.getDistanceToEntity(m.me) < 12) o.of(p).doubt *= .4f;
            return;
        }
        if (++g.wrong > 1) {
            found(p, m);
            return;
        }
        for (Mate o : mates()) if (o != m && o.me.getDistanceToEntity(m.me) < 12) o.of(p).caught(.2f * (float) o.soul.sharp);
    }

    /** He was asked something, and went, or stood there and said nothing. */
    static void unanswered(EntityPlayerMP p, Mate m) {
        says(m.me, "again");
        if (m.stage == Mate.ASKS) answered(p, false);
        else {
            // We may not have heard him. The others have.
            of(p).asker = null;
            of(p).quiet = 200;
            m.answered(false);
            for (Mate o : mates()) if (o != m && o.me.getDistanceToEntity(m.me) < 12) o.of(p).caught(.15f * (float) o.soul.sharp);
        }
    }

    /** Something one of them says out loud, by what it is about: see evening.txt. */
    static void says(EntityFoe f, String what) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("id", f.getEntityId());
        t.setString("says", what);
        for (EntityPlayer p : f.worldObj.playerEntities) if (p instanceof EntityPlayerMP && p.getDistanceSqToEntity(f) < 30 * 30) Wire.to((EntityPlayerMP) p, "hold", t);
    }

    // ---- what we do there

    private static void told(EntityPlayerMP p, NBTTagCompound t) {
        Guest g = of(p);
        String what = t.getString("do");
        if (what.equals("guise")) {
            g.away = t.getBoolean("away");
            g.talking = t.getBoolean("talking");
            if (!g.away) drop(p, g);
            return;
        }
        Garrison.Errand e = Garrison.errand(t.getString("id"));
        Places.Place at = Hoard.places().one(Garrison.MARK);
        Tale tale = Story.of(p).tale;
        if (e == null || at == null || tale.flag(e.flag()) || tale.flag("felled.sorrel") || aside() || beset(p)) return;
        double dx = p.posX - at.x, dz = p.posZ - at.z;
        if (Math.abs(p.posY - at.y) > 3) return;
        if (what.equals("take") && g.load.isEmpty() && Math.hypot(dx - e.fromX, dz - e.fromZ) < 4) {
            if (e.load.isEmpty()) done(p, tale, e);
            else g.load = e.load;
            caught(p, e.taken);
            Foes.noise(p.worldObj, e.load.equals("water") ? "splash" : "cloth", p.posX, p.posY + .8, p.posZ, .5f, 1.1f);
        } else if (what.equals("back")) {
            if (!g.load.isEmpty()) Foes.noise(p.worldObj, g.load.equals("water") ? "splash" : "land", p.posX, p.posY + .3, p.posZ, .5f, 1);
            g.load = "";
        } else if (what.equals("give") && !e.load.isEmpty() && g.load.equals(e.load)) {
            double[] to = to(e);
            if (Math.hypot(p.posX - to[0], p.posZ - to[1]) > 4) return;
            g.load = "";
            Foes.noise(p.worldObj, e.load.equals("water") ? "splash" : "land", p.posX, p.posY + .4, p.posZ, .8f, e.load.equals("coat") ? 1.5f : .9f);
            done(p, tale, e);
            caught(p, e.done);
        }
    }

    /** Where it is to be taken: one of them may be lying there. */
    private static double[] to(Garrison.Errand e) {
        if (e.id.equals("coat")) for (Mate m : mates()) if (m.soul.who.equals("hold.davy")) return new double[]{m.me.posX, m.me.posZ};
        Places.Place at = Hoard.places().one(Garrison.MARK);
        return new double[]{at.x + e.toX, at.z + e.toZ};
    }

    private static void done(EntityPlayerMP p, Tale tale, Garrison.Errand e) {
        tale.raise(e.flag());
        if (e.id.equals("coat")) for (Mate m : mates()) if (m.soul.who.equals("hold.davy")) says(m.me, "warm");
    }

    private static void caught(EntityPlayerMP p, float much) {
        if (much > 0 && passes(p)) for (Mate m : mates()) m.caught(p, much);
    }

    /** With somebody after us nobody fetches water. */
    private static boolean beset(EntityPlayerMP p) {
        for (EntityFoe f : Foes.all()) if (f.aware && !f.isDead && f.dying < 0 && f.getDistanceSqToEntity(p) < 12 * 12) return true;
        return false;
    }

    // ---- every tick

    static void tick(World w) {
        if (w.getTotalWorldTime() % 4 != 1) return;
        EntityFoe was = captain;
        captain = null;
        busy = false;
        for (EntityFoe f : Foes.all()) if (f.kind.id.equals("sorrel") && f.mind instanceof Lord && !f.isDead) {
            captain = f;
            int act = ((Lord) f.mind).act;
            busy = act != Lord.SEAT || ((Lord) f.mind).shown();
        }
        // Nobody near him any more, and he sits down again: then it is everybody's business once more.
        boolean near = busy;
        if (captain != null) for (EntityPlayer o : w.playerEntities) near |= o.getDistanceSqToEntity(captain) < 26 * 26;
        alone = near ? 0 : alone + 4;
        if (was != null && captain == null || alone > 120) stood = false;
        List<Mate> mates = mates();
        boolean up = false;
        for (Mate m : mates) up |= m.roused();
        for (EntityFoe f : Foes.all()) if (f.mind instanceof Mate && f.dying >= 0) DOWN.add(f.getEntityId());
        if (!up) DOWN.clear();
        // Two of his on the ground, and he has seen enough of it. He has not fed them for eight years for that.
        else if (near && captain != null && !busy && DOWN.size() > 1) stand(captain);
        for (Mate m : mates) if (m.soul.who.equals("hold.davy")) m.me.extra = covered(w) ? 1 : 0;
        for (EntityPlayer o : w.playerEntities) {
            if (!(o instanceof EntityPlayerMP)) continue;
            EntityPlayerMP p = (EntityPlayerMP) o;
            Guest g = of(p);
            Places.Place at = Hoard.places().one(Garrison.MARK);
            double d = at == null ? 999 : Math.sqrt(Legs.sq(p.posX - at.x, p.posZ - at.z));
            // Gone for a good while: then it was somebody else.
            g.far = d > 45 ? g.far + 4 : 0;
            g.quiet = Math.max(0, g.quiet - 4);
            if (g.far > 900) {
                g.blown = false;
                g.wrong = g.right = 0;
                g.load = "";
            }
            if (!g.load.isEmpty() && (d > 30 || !coat(p) || Fighter.of(p).isDying())) drop(p, g);
            // A full bucket does not run.
            if (g.load.equals("water") && Fighter.of(p).runs && Legs.sq(Shots.goingX(p), Shots.goingZ(p)) > 4) {
                if ((g.spilt += 4) > 14) drop(p, g);
            } else g.spilt = 0;
            if (captain != null && !busy && !stood && d < (DOWN.isEmpty() ? 5 : 8.5) && !passes(p)) stand(captain);
            if (passes(p) && d < 9 && !Story.of(p).tale.flag("hold.in")) Story.of(p).tale.raise("hold.in");
            tell(p, g);
        }
    }

    private static boolean covered(World w) {
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && Story.of((EntityPlayerMP) p).tale.flag("hold.coat")) return true;
        return false;
    }

    private static void tell(EntityPlayerMP p, Guest g) {
        int asks = g.asker == null ? -1 : g.asker.me.getEntityId();
        boolean now = g.asker != null && g.asker.stage == Mate.ASKS;
        int[] eyes = new int[16];
        int n = 0;
        for (Mate m : mates()) if (m.stage != Mate.HOME && m.whom == p && n < eyes.length) eyes[n++] = m.me.getEntityId();
        eyes = java.util.Arrays.copyOf(eyes, n);
        String s = g.blown + " " + g.load + " " + asks + " " + now + " " + aside() + " " + java.util.Arrays.toString(eyes);
        if (s.equals(g.sent)) return;
        g.sent = s;
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("blown", g.blown);
        t.setString("load", g.load);
        t.setInteger("asks", asks);
        t.setBoolean("now", now);
        t.setBoolean("aside", aside());
        t.setIntArray("eyes", eyes);
        Wire.to(p, "hold", t);
    }

    /** He puts it on, and his hands are empty: "do:wear.coat". */
    public static void wear(EntityPlayerMP p) {
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("wear", true);
        Wire.to(p, "hold", t);
    }
}
