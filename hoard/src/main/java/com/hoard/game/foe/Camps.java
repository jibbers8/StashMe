package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.hero.Hero;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Who lives where. A camp is put there when somebody comes near and taken away when he has gone, and what he has done to it is kept on
 * his page: whoever he has killed stays dead until he rests at a hearth, a camp that has been emptied stays empty, and one with a name
 * dies once.
 */
public final class Camps {
    private static final double NEAR = 74, FAR = 112;
    /** What a page may say of one of them. */
    private static final int ALIVE = 0, DEAD = 1, DEAD_FOR_GOOD = 2;

    /** One of them, and what it does with its evening. */
    static final class One {
        final String kind;
        final int job;
        /** From the middle, or from {@link #by} if that is not null. */
        final double dx, dz;
        String by;
        double[] walks;
        int friend = -1;
        double ambush;
        boolean outward;
        double[] bait;

        One(String kind, int job, double dx, double dz) {
            this.kind = kind;
            this.job = job;
            this.dx = dx;
            this.dz = dz;
        }

        /** Stands by this mark, not in the camp's middle. */
        One by(String mark) {
            by = mark;
            return this;
        }

        /** Walks from one to the next and back, dx dz each, from the middle. */
        One walks(double... to) {
            walks = to;
            return this;
        }

        /** Has eyes only for that one, by its number here from 0. */
        One with(int friend) {
            this.friend = friend;
            return this;
        }

        /** Nobody would know it was there until he is this near. */
        One hides(double near) {
            ambush = near;
            return this;
        }

        /** Keeps a look-out. */
        One out() {
            outward = true;
            return this;
        }

        /** Screams when it sees us and runs to there, where its friends are. */
        One bait(double dx, double dz) {
            bait = new double[]{dx, dz};
            return this;
        }
    }

    private static final class Camp {
        final String name;
        double x, y, z;
        /** One of the places with a name, which can be cleared for good. */
        final boolean named;
        final List<One> all = new ArrayList<One>();
        List<EntityFoe> here;

        Camp(String name, boolean named, One... all) {
            this.name = name;
            this.named = named;
            for (One o : all) this.all.add(o);
        }
    }

    private static final Map<String, Camp> CAMPS = new LinkedHashMap<String, Camp>();
    private static boolean placed;

    private Camps() {
    }

    private static One one(String kind, int job, double dx, double dz) {
        return new One(kind, job, dx, dz);
    }

    private static void camp(String name, One... all) {
        CAMPS.put(name, new Camp(name, true, all));
    }

    /** Somewhere without a name: they are back when we have rested. */
    private static void wild(String name, double x, double z, One... all) {
        Camp c = new Camp(name, false, all);
        c.x = x + .5;
        c.z = z + .5;
        CAMPS.put(name, c);
    }

    private static final int STAND = Motion.STAND, SIT = Motion.SIT, SLEEP = Motion.SLEEP, EAT = Motion.EAT, TALK = Motion.TALK, DANCE = Motion.DANCE, COWER = Motion.COWER, STILL = Motion.DEAD_STILL;

    static {
        // The caravan on the main road: two quarrelling over what was in it, one that has drunk what was in it.
        camp("camp rustwood 1", one("goblin cutter", TALK, 3, 2).with(1), one("goblin cutter", TALK, 4.4, 2.6).with(0), one("goblin cutter", SLEEP, -4, 3.5), one("goblin archer", STAND, -2, -5).out());
        // The palisade in the ring of roots: a proper camp with a proper gate, and somebody proud of guarding it.
        camp("camp rustwood 2", one("goblin shield", STAND, -10, 1.5).out(), one("goblin shield", STAND, -10, -2.5).out(), one("goblin drummer", SIT, 2.5, 1), one("goblin cutter", DANCE, 0, 3), one("goblin cutter", EAT, -2.4, -1.6),
                one("goblin cutter", SLEEP, 5, -5), one("goblin archer", STAND, 0, 0).by("chest 11").out());
        // The mill, where dinner is being made.
        camp("camp rustwood 3", one("ogre", EAT, 0, 5), one("goblin cutter", STAND, 5, 5).walks(6, 6, -6, 7, -7, 1), one("goblin cutter", COWER, 3.5, 8), one("goblin lobber", STAND, 0, 0).by("chest 12").out(), one("goblin shield", STAND, -9, 6).out());
        // The top of the watchtower: whoever was told to keep watch there and has never been told to stop.
        camp("camp rustwood 4", one("hollow armour", STILL, 1.5, 0).hides(4));
        camp("camp sallows 1", one("bones", STILL, 2, 1.5).hides(5), one("bones", STILL, -2, -2).hides(4.5), one("bones archer", STAND, 3, -2));
        camp("camp sallows 2", one("bones", SIT, 1.5, 2).with(1), one("bones", SIT, -1.5, 2).with(0), one("drowned", STILL, 0, -3).hides(4));
        camp("camp sallows 3", one("bones archer", STAND, 0, -3), one("bones", STAND, 2, 2).walks(2, 3, -3, 3), one("bones", STILL, -3, 0).hides(4));
        wild("crypt 1", 0, 0, one("bones", STILL, 2.5, 2).hides(4), one("bones", STILL, 2.5, -2).hides(4), one("bones archer", STAND, -2, 0));
        wild("crypt 2", 0, 0, one("hollow armour", STILL, -2, 0).hides(4.5), one("bones", STILL, 2, 2).hides(3.5));
        wild("crypt 3", 0, 0, one("bones", STILL, 2, 2).hides(4), one("bones", STILL, -2, 2).hides(4), one("bones", STILL, 2, -1).hides(4), one("bones archer", STILL, -2, -2).hides(5));
        // The drowned village. One lamp is lit, and this is who lights it.
        camp("camp sallows 4", one("candle wight", STAND, 0, 0).by("chest 23").walks(0, 0, -6, 0, 4, 4), one("drowned", STILL, 9, 5).hides(6), one("drowned", STILL, -8, -5).hides(6));
        camp("camp cold 1", one("hollow armour", STILL, 0, 0).by("chest 30").hides(5), one("hollow armour", STAND, 6, 4).walks(7, 5, -7, 5, -7, -6, 7, -6), one("frost imp", TALK, -2, 1).with(3), one("frost imp", TALK, -3.4, 1.6).with(2),
                one("frost imp", DANCE, 2, -3), one("frost imp", SLEEP, 4, 1));

        // ---- between them
        // A goblin having its dinner in the road, all alone. It is not alone.
        wild("wild bait", 842, 474, one("goblin cutter", EAT, 0, 0).bait(13, 11), one("goblin cutter", SLEEP, 14, 13).hides(7), one("goblin cutter", SLEEP, 11, 14).hides(7), one("goblin lobber", SLEEP, 19, 15).hides(9), one("goblin shield", SLEEP, 15, 9).hides(7));
        wild("wild wolves 1", 826, 516, one("wolf", STAND, 0, 0).walks(0, 0, 16, 6, 6, 18), one("wolf", STAND, 2, 1).walks(2, 1, 17, 8, 7, 20), one("wolf", STAND, -1, 3).walks(-1, 3, 14, 8, 4, 19));
        wild("wild wolves 2", 938, 588, one("wolf", SLEEP, 0, 0), one("wolf", SLEEP, 1.6, 1), one("wolf", EAT, -2, 2), one("wolf", STAND, 3, 4).walks(3, 4, -5, 6, -4, -5));
        wild("wild boar 1", 752, 604, one("boar", EAT, 0, 0).walks(0, 0, 7, 3, -4, 6));
        wild("wild boar 2", 836, 612, one("boar", EAT, 0, 0), one("boar", EAT, 4, 3));
        wild("wild patrol 1", 806, 566, one("goblin shield", STAND, 0, 0).walks(0, 0, 14, 16, 26, 8), one("goblin cutter", STAND, -1, -2).walks(-1, -2, 13, 14, 25, 6), one("goblin archer", STAND, -3, -3).walks(-3, -3, 11, 13, 23, 5));
        wild("wild patrol 2", 770, 640, one("goblin cutter", TALK, 0, 0).with(1), one("goblin cutter", TALK, 1.4, .6).with(0), one("goblin lobber", SIT, -2, 2));
        // Two of them digging where there is nothing to dig for, and a third who has gone to look.
        wild("wild miners", 858, 660, one("goblin miner", TALK, 0, 0).with(1), one("goblin miner", TALK, 1.6, .5).with(0), one("goblin miner", STAND, 6, 5).walks(6, 5, 9, -3, 3, -4));
        wild("wild miners 2", 926, 506, one("goblin miner", SLEEP, 0, 0), one("goblin miner", EAT, 2, 1), one("goblin cutter", STAND, -3, 3).walks(-3, 3, 5, 6, 6, -4));
        // Somebody lives out here on purpose, and has asked not to be visited.
        wild("wild hermit", 742, 520, one("hedge mage", STAND, 0, 0).walks(0, 0, 4, 2, -2, 5));
        // Lights, a little way off the planks. They would like us to come and see.
        wild("wild lights 1", 452, 834, one("will o wisps", DANCE, 0, 0), one("will o wisps", DANCE, 4, 3), one("drowned", STILL, 2, 1).hides(4));
        wild("wild lights 2", 602, 906, one("will o wisps", DANCE, 0, 0), one("will o wisps", DANCE, -4, 2), one("will o wisps", DANCE, 2, -4));
        wild("wild hounds 1", 540, 806, one("leech hound", EAT, 0, 0), one("leech hound", EAT, 1.4, 1), one("leech hound", STAND, -3, 2).walks(-3, 2, 6, 5, 4, -5));
        wild("wild hounds 2", 668, 868, one("leech hound", SLEEP, 0, 0), one("leech hound", SLEEP, 1.5, .8), one("leech hound", STAND, 4, -2).walks(4, -2, -5, -3, -2, 6));
        // Hands out of the black water on both sides of the planks.
        wild("wild reeds 1", 498, 812, one("drowned", STILL, 0, 0).hides(5), one("drowned", STILL, 5, 3).hides(5.5), one("drowned", STILL, -4, 5).hides(5.5));
        wild("wild reeds 2", 570, 852, one("drowned", STILL, 0, 0).hides(5), one("drowned", STILL, 4, -4).hides(5.5));
        wild("wild march", 612, 838, one("bones", STAND, 0, 0).walks(0, 0, 18, 8, 32, 2), one("bones", STAND, -1.5, 1).walks(-1.5, 1, 16, 9, 30, 3), one("bones archer", STAND, -3, 2).walks(-3, 2, 14, 10, 28, 4));
        wild("wild march 2", 440, 806, one("bones", STAND, 0, 0).walks(0, 0, -14, 6), one("drowned", STAND, 3, 3).walks(3, 3, -9, 9));
        wild("wild imps 1", 534, 276, one("frost imp", DANCE, 0, 0), one("frost imp", TALK, 3, 2).with(2), one("frost imp", TALK, 4.2, 2.6).with(1), one("frost imp", STAND, -3, 3));
        wild("wild ice wolves 1", 432, 196, one("ice wolf", STAND, 0, 0).walks(0, 0, 14, 5, 4, 15), one("ice wolf", STAND, 2, 1).walks(2, 1, 16, 7, 5, 17), one("ice wolf", STAND, -2, 2).walks(-2, 2, 12, 7, 2, 17));
        wild("wild ice wolves 2", 612, 172, one("ice wolf", SLEEP, 0, 0), one("ice wolf", EAT, 2, 1), one("ice wolf", STAND, -3, -3).walks(-3, -3, 5, -4, 4, 6));
        wild("wild scholar", 384, 214, one("hedge mage", SIT, 0, 0), one("hollow armour", STILL, 2.5, 1).hides(6), one("hollow armour", STILL, -2.5, 1).hides(6));
        // There is a boulder beside the way up. It breathes.
        wild("wild troll", 548, 232, one("stone troll", SLEEP, 0, 0).hides(6.5));
        wild("wild imps 2", 470, 226, one("frost imp", STAND, 0, 0), one("frost imp", STAND, 3, 3), one("frost imp", EAT, -2, 3));
        wild("wild doormen", 0, 0, one("armour captain", STILL, 0, 7).by("door forge").hides(7), one("hollow armour", STILL, 5, 9).by("door forge").hides(5), one("hollow armour", STILL, -5, 9).by("door forge").hides(5));
        wild("wild gilded 1", 204, 470, one("gilded knight", STAND, 0, 0).walks(0, 0, -20, 6), one("gilded knight", STAND, 2, 2).walks(2, 2, -18, 8), one("gilded archer", STAND, 4, 0).walks(4, 0, -16, 4));
        wild("wild cult 1", 172, 436, one("sun cultist", DANCE, 0, 0), one("sun cultist", DANCE, 2.4, 0), one("sun cultist", DANCE, 1.2, 2.2), one("hedge mage", STAND, 1.2, -4).out());
        wild("wild cult 2", 182, 684, one("sun cultist", STAND, 0, 0).walks(0, 0, -12, 4, -4, 12), one("sun cultist", STAND, 1.5, 1.5).walks(1.5, 1.5, -10, 5, -2, 13), one("gilded archer", STAND, 6, 6).out());
        // Statues along the way to the light. Not all of them.
        wild("wild statues", 142, 486, one("gilded knight", STILL, 0, 0).hides(3.2), one("gilded knight", STILL, -9, 5).hides(3.2), one("gilded archer", STILL, -16, 11).hides(9));
        wild("wild champion", 92, 548, one("gilded champion", STILL, 0, 0).hides(9), one("gilded archer", STAND, 7, -3), one("gilded archer", STAND, 5, 7));
    }

    // ---- what is known about it

    static void register() {
        Deeds.listen(new Deeds.Ear() {
            @Override
            public void heard(EntityPlayerMP who, String what, String which) {
                if (what.equals(Deeds.RESTED) || what.equals(Deeds.DIED)) rested(who);
            }
        });
    }

    private static NBTTagCompound page(EntityPlayerMP p) {
        return Hero.of(p).page("camps");
    }

    private static byte[] states(EntityPlayerMP p, Camp c) {
        byte[] s = page(p).getByteArray(c.name);
        if (s.length != c.all.size()) page(p).setByteArray(c.name, s = new byte[c.all.size()]);
        return s;
    }

    public static boolean cleared(EntityPlayerMP p, String name) {
        return page(p).getBoolean(name + " cleared");
    }

    /** Night has passed, as far as anybody can tell: the dead are back, and whoever was after us has gone home. */
    private static void rested(EntityPlayerMP p) {
        for (Camp c : CAMPS.values()) {
            byte[] s = states(p, c);
            for (int i = 0; i < s.length; i++) if (s[i] == DEAD && !cleared(p, c.name)) s[i] = ALIVE;
            away(c);
        }
        Shots.clear();
    }

    /** One of them has died. */
    static void fell(EntityFoe f, EntityPlayerMP who) {
        Camp c = f.camp == null ? null : CAMPS.get(f.camp);
        if (c == null || who == null) return;
        byte[] s = states(who, c);
        s[f.seat] = (byte) (f.kind.boss ? DEAD_FOR_GOOD : DEAD);
        for (byte b : s) if (b == ALIVE) return;
        if (!c.named || cleared(who, c.name)) return;
        page(who).setBoolean(c.name + " cleared", true);
        Deeds.tell(who, Deeds.CLEARED, c.name);
    }

    static void clear() {
        for (Camp c : CAMPS.values()) c.here = null;
    }

    // ---- coming and going

    private static void place() {
        placed = true;
        Places p = Hoard.places();
        for (Camp c : CAMPS.values()) {
            Places.Place at = p.one(c.name);
            if (at == null && c.x < 1 && c.all.get(0).by != null) at = p.one(c.all.get(0).by);
            if (at != null) {
                c.x = at.x;
                c.y = at.y;
                c.z = at.z;
            } else if (c.x > 1) c.y = ground((int) Math.floor(c.x), (int) Math.floor(c.z));
        }
    }

    /** How high the ground itself is here: under the trees, on top of the water. */
    static double ground(int x, int z) {
        for (int y = 250; y > 1; y--) {
            Vox v = Vox.of(Hoard.land().cell(x, y, z));
            if (v == Vox.WATER) return y + 1;
            if (!v.solid) continue;
            String n = v.name();
            if (n.contains("LEAF") || n.contains("BARK") || n.contains("WOOD") || n.contains("BUSH") || n.contains("IVY") || n.contains("GOLD") || n.contains("OAK") || n.contains("PINE_SNOW")) continue;
            return y + 1;
        }
        return 64;
    }

    static void tick(World w) {
        if (!placed) place();
        if (w.getTotalWorldTime() % 10 != 0) return;
        for (Camp c : CAMPS.values()) {
            if (c.x < 1) continue;
            EntityPlayerMP near = null;
            double d = 1e9;
            for (EntityPlayer p : w.playerEntities) {
                double k = Math.sqrt(Legs.sq(p.posX - c.x, p.posZ - c.z));
                if (p instanceof EntityPlayerMP && k < d) {
                    d = k;
                    near = (EntityPlayerMP) p;
                }
            }
            if (near == null) continue;
            if (c.here == null && d < NEAR) come(w, c, near);
            else if (c.here != null && d > FAR) {
                boolean busy = false;
                for (EntityFoe f : c.here) if (!f.isDead && f.aware && f.getDistanceToEntity(near) < 60) busy = true;
                if (!busy) away(c);
            }
        }
    }

    private static void away(Camp c) {
        if (c.here != null) for (EntityFoe f : c.here) f.setDead();
        c.here = null;
    }

    private static void come(World w, Camp c, EntityPlayerMP p) {
        byte[] s = states(p, c);
        c.here = new ArrayList<EntityFoe>();
        if (c.named && cleared(p, c.name)) return;
        boolean open = c.name.startsWith("wild");
        EntityFoe[] all = new EntityFoe[s.length];
        Band band = null;
        for (int i = 0; i < s.length; i++) {
            if (s[i] != ALIVE) continue;
            One o = c.all.get(i);
            Places.Place by = o.by == null ? null : Hoard.places().one(o.by);
            double mx = by == null ? c.x : by.x, mz = by == null ? c.z : by.z, x = mx + o.dx, z = mz + o.dz, y = by == null ? c.y : by.y;
            // In the open the ground may be anything up to a hill away.
            if (open && by == null) y = ground((int) Math.floor(x), (int) Math.floor(z));
            EntityFoe f = new EntityFoe(w).become(o.kind);
            double[] at = room(w, x, y, z, f);
            if (at == null) {
                Hoard.LOG.warn(c.name + " has no room for its " + o.kind + " at " + (int) x + " " + (int) y + " " + (int) z);
                continue;
            }
            float yaw = (float) Math.toDegrees(Math.atan2(at[0] - c.x, c.z - at[2])) + (o.outward ? 180 : 0);
            if (Math.abs(at[0] - c.x) + Math.abs(at[2] - c.z) < 1) yaw = w.rand.nextInt(360);
            f.setLocationAndAngles(at[0], at[1], at[2], yaw, 0);
            f.home(at[0], at[1], at[2], yaw);
            f.camp = c.name;
            f.seat = i;
            if (c.named) f.tag = c.name;
            f.mind.job = o.job;
            f.mood = o.job;
            f.mind.ambush = o.ambush;
            if (o.bait != null) f.mind.bait = new double[]{c.x + o.bait[0], ground((int) Math.floor(c.x + o.bait[0]), (int) Math.floor(c.z + o.bait[1])), c.z + o.bait[1]};
            if (o.walks != null) {
                double[] r = new double[o.walks.length / 2 * 3];
                for (int k = 0; k < r.length / 3; k++) {
                    r[k * 3] = mx + o.walks[k * 2];
                    r[k * 3 + 2] = mz + o.walks[k * 2 + 1];
                    r[k * 3 + 1] = open ? ground((int) Math.floor(r[k * 3]), (int) Math.floor(r[k * 3 + 2])) : y;
                }
                f.mind.round = r;
            }
            w.spawnEntityInWorld(f);
            if (band == null) band = Band.start();
            band.camp = c.name;
            band.join(f);
            all[i] = f;
            c.here.add(f);
        }
        for (int i = 0; i < all.length; i++) if (all[i] != null && c.all.get(i).friend >= 0) all[i].mind.friend = all[c.all.get(i).friend];
    }

    /** The nearest place to there where it can stand. */
    private static double[] room(World w, double x, double y, double z, EntityFoe f) {
        int wide = f.width > 1 ? 1 : 0, high = (int) Math.ceil(f.height);
        for (int r = 0; r < 7; r++)
            for (int i = 0; i < Math.max(1, r * 8); i++) {
                double a = i * Math.PI * 2 / Math.max(1, r * 8), px = Math.floor(x + Math.cos(a) * r) + .5, pz = Math.floor(z + Math.sin(a) * r) + .5;
                int s = Ways.stand(w, (int) Math.floor(px), (int) Math.floor(pz), (int) Math.round(y * 8), 2, 4, wide, high);
                if (s == Ways.NO || !f.kind.wet && Ways.water((int) Math.floor(px), s + 7 >> 3, (int) Math.floor(pz))) continue;
                return new double[]{px, s / 8.0, pz};
            }
        return null;
    }

    /** For looking into it: every camp and how many of it are there. */
    public static String tell() {
        StringBuilder b = new StringBuilder();
        for (Camp c : CAMPS.values()) b.append(String.format("%s at %.0f %.0f %.0f%s\n", c.name, c.x, c.y, c.z, c.here == null ? "" : " " + c.here.size() + "/" + c.all.size()));
        return b.toString();
    }
}
