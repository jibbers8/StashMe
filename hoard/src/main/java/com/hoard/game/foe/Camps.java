package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.rpg.Haunts;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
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

    private static final Map<Haunts.Camp, List<EntityFoe>> HERE = new HashMap<Haunts.Camp, List<EntityFoe>>();
    private static boolean placed;

    private Camps() {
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
        return com.hoard.game.coop.Country.page(p, "camps");
    }

    private static byte[] states(EntityPlayerMP p, Haunts.Camp c) {
        byte[] s = page(p).getByteArray(c.name);
        if (s.length != c.all.size()) page(p).setByteArray(c.name, s = new byte[c.all.size()]);
        return s;
    }

    public static boolean cleared(EntityPlayerMP p, String name) {
        return page(p).getBoolean(name + " cleared");
    }

    private static void again(EntityPlayerMP p, Haunts.Camp c) {
        byte[] s = states(p, c);
        for (int i = 0; i < s.length; i++) if (s[i] == DEAD && !cleared(p, c.name)) s[i] = ALIVE;
    }

    /** Night has passed, as far as anybody can tell: the dead are back, and whoever was after us has gone home. */
    private static void rested(EntityPlayerMP p) {
        for (Haunts.Camp c : Haunts.all()) {
            if (kept(p, c.x, c.z)) continue;
            for (EntityPlayer o : p.worldObj.playerEntities) if (o instanceof EntityPlayerMP) again((EntityPlayerMP) o, c);
            away(c);
        }
        if (p.worldObj.playerEntities.size() < 2) Shots.clear();
    }

    /** Whether a friend of his is still there, so that nothing goes away or begins again before that one's eyes. */
    static boolean kept(EntityPlayerMP p, double x, double z) {
        for (EntityPlayer o : p.worldObj.playerEntities) if (o != p && o instanceof EntityPlayerMP && (!com.hoard.game.fight.Fighter.of((EntityPlayerMP) o).isDying() || com.hoard.game.fight.Fighter.of((EntityPlayerMP) o).down() != null) && Legs.sq(o.posX - x, o.posZ - z) < FAR * FAR) return true;
        return false;
    }

    /** Haunts.One of them has died, and is dead for everybody. */
    static void fell(EntityFoe f, EntityPlayerMP who) {
        Haunts.Camp c = Haunts.of(f.camp);
        if (c == null || who == null) return;
        boolean cleared = fell(f, c, who);
        for (EntityPlayer o : who.worldObj.playerEntities) if (o != who && o instanceof EntityPlayerMP) cleared |= fell(f, c, (EntityPlayerMP) o);
        if (cleared) Deeds.tell(who, Deeds.CLEARED, c.name);
    }

    /** Written down for one of us. True if that was the last of them. */
    private static boolean fell(EntityFoe f, Haunts.Camp c, EntityPlayerMP who) {
        byte[] s = states(who, c);
        s[f.seat] = (byte) (f.kind.boss ? DEAD_FOR_GOOD : DEAD);
        for (byte b : s) if (b == ALIVE) return false;
        if (!c.named || cleared(who, c.name)) return false;
        page(who).setBoolean(c.name + " cleared", true);
        return true;
    }

    private static Places.Place supper;

    /** Whether somebody stands where nobody is set upon: at the table in the drowned village, where one is asked to put one's weapon away. */
    static boolean quiet(net.minecraft.entity.Entity e) {
        if (supper == null) supper = Hoard.places().one("aside supper");
        double x = supper == null ? 1e9 : supper.x - e.posX, z = supper == null ? 1e9 : supper.z - e.posZ;
        return x * x + z * z < 6.5 * 6.5 && Math.abs(supper.y - e.posY) < 5;
    }

    static void clear() {
        HERE.clear();
    }

    // ---- coming and going

    /** How high the ground itself is here: under the trees, on top of the water. */
    static double ground(int x, int z) {
        return Haunts.ground(Hoard.land(), x, z);
    }

    static void tick(World w) {
        if (!placed) Haunts.place(Hoard.land(), Hoard.places());
        placed = true;
        if (w.getTotalWorldTime() % 10 != 0) return;
        for (Haunts.Camp c : Haunts.all()) {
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
            List<EntityFoe> here = HERE.get(c);
            if (here != null) {
                // Let go with its piece of the country. Not while the rest of them are at us, or they would all be whole again.
                boolean lost = false, busy = false;
                for (EntityFoe f : here) if (!f.isDead) {
                    if (w.getEntityByID(f.getEntityId()) != f) lost = true;
                    else if (f.aware && f.getDistanceToEntity(near) < 60) busy = true;
                }
                if (lost && !busy) {
                    away(c);
                    here = null;
                }
            }
            if (here == null && d < NEAR && w.isBlockLoaded(new net.minecraft.util.BlockPos(c.x, c.y, c.z), false)) come(w, c, near);
            else if (here != null && d > FAR) {
                boolean busy = false;
                for (EntityFoe f : here) if (!f.isDead && f.aware && f.getDistanceToEntity(near) < 60) busy = true;
                if (!busy) away(c);
            }
        }
    }

    private static void away(Haunts.Camp c) {
        List<EntityFoe> here = HERE.remove(c);
        if (here != null) for (EntityFoe f : here) f.setDead();
    }

    private static void come(World w, Haunts.Camp c, EntityPlayerMP p) {
        byte[] s = states(p, c);
        List<EntityFoe> here = new ArrayList<EntityFoe>();
        HERE.put(c, here);
        if (c.named && cleared(p, c.name)) return;
        boolean open = c.name.startsWith("wild");
        EntityFoe[] all = new EntityFoe[s.length];
        Band band = null;
        for (int i = 0; i < s.length; i++) {
            if (s[i] != ALIVE) continue;
            Haunts.One o = c.all.get(i);
            Places.Place by = o.by == null ? null : Hoard.places().one(o.by);
            double mx = by == null ? c.x : by.x, mz = by == null ? c.z : by.z, x = mx + o.dx, z = mz + o.dz, y = by == null ? c.y : by.y;
            // In the open the ground may be anything up to a hill away.
            if (open && by == null) y = ground((int) Math.floor(x), (int) Math.floor(z));
            EntityFoe f = new EntityFoe(w).become(o.kind);
            double[] at = room(w, x, y, z, f);
            if (at == null) {
                Hoard.LOG.warn(c.name + " has no room for its " + o.kind + " at " + (int) x + " " + (int) y + " " + (int) z);
                // Who is not there cannot be beaten, and the rest of them must be enough. After a rest it is tried again.
                for (EntityPlayer each : w.playerEntities) if (each instanceof EntityPlayerMP) {
                    byte[] theirs = states((EntityPlayerMP) each, c);
                    if (theirs[i] == ALIVE) theirs[i] = DEAD;
                }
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
                    // Wherever the land has moved to since, they walk on it and not in it. No room there at all, and they stay where they are.
                    double[] to = room(w, r[k * 3], r[k * 3 + 1], r[k * 3 + 2], f);
                    System.arraycopy(to == null ? at : to, 0, r, k * 3, 3);
                }
                f.mind.round = r;
            }
            w.spawnEntityInWorld(f);
            if (band == null) band = Band.start();
            band.camp = c.name;
            band.join(f);
            all[i] = f;
            here.add(f);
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
        for (Haunts.Camp c : Haunts.all()) b.append(String.format("%s at %.0f %.0f %.0f%s\n", c.name, c.x, c.y, c.z, HERE.get(c) == null ? "" : " " + HERE.get(c).size() + "/" + c.all.size()));
        return b.toString();
    }
}
