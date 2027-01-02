package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.engine.land.Vox;
import com.hoard.game.Deeds;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Haunts;
import com.hoard.rpg.Rise;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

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

    static NBTTagCompound page(EntityPlayerMP p) {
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
        silence(f);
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
        return over(who, c);
    }

    /** Whether nobody is left there for him, and that is news. It is written down. */
    private static boolean over(EntityPlayerMP who, Haunts.Camp c) {
        for (byte b : states(who, c)) if (b == ALIVE) return false;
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
        QUIET.clear();
        for (Toy t : TOYS) t.fresh();
    }

    // ---- coming and going

    /** How high the ground itself is here: under the trees, on top of the water. */
    static double ground(int x, int z) {
        return Haunts.ground(Hoard.land(), x, z);
    }

    static void tick(World w) {
        if (!placed) {
            Haunts.place(Hoard.land(), Hoard.places());
            toys();
        }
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
        if (here != null) QUIET.removeAll(here);
        for (Toy t : TOYS) if (t.camp == c) t.fresh();
    }

    private static void come(World w, Haunts.Camp c, EntityPlayerMP p) {
        byte[] s = states(p, c);
        List<EntityFoe> here = new ArrayList<EntityFoe>();
        HERE.put(c, here);
        if (c.named && cleared(p, c.name)) return;
        if (c.until != null && com.hoard.game.hero.Story.of(p).tale.flag(c.until)) return;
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
            // She told them. They look up, and let one pass, unless one starts it.
            if (o.kind.equals("ice wolf") && com.hoard.game.hero.Story.of(p).tale.flag("wolves.know")) f.peace = true;
            if (c.named) f.tag = c.name;
            f.mind.job = o.job;
            f.mood = o.job;
            f.mind.ambush = o.ambush;
            f.side(o.side);
            if (o.who != null) Inside.settle(f, o.who, yaw);
            if (o.bait != null) f.mind.bait = new double[]{c.x + o.bait[0], ground((int) Math.floor(c.x + o.bait[0]), (int) Math.floor(c.z + o.bait[1])), c.z + o.bait[1]};
            if (o.walks != null) {
                double[] r = new double[o.walks.length / 2 * 3];
                for (int k = 0; k < r.length / 3; k++) {
                    r[k * 3] = mx + o.walks[k * 2];
                    r[k * 3 + 2] = mz + o.walks[k * 2 + 1];
                    r[k * 3 + 1] = open && by == null ? ground((int) Math.floor(r[k * 3]), (int) Math.floor(r[k * 3 + 2])) : y;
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
        // Those without room were the last of them: then it is over, or whoever was sent here could never go back and say so.
        if (c.named && here.isEmpty()) for (EntityPlayer o : w.playerEntities) if (o instanceof EntityPlayerMP && over((EntityPlayerMP) o, c)) Deeds.tell((EntityPlayerMP) o, Deeds.CLEARED, c.name);
    }

    // ---- what stands about in them: lamp oil, the camp fire, and the drum

    /** Who stands too near to lamp oil to be safe from it, and how far the coals of a camp fire fly. */
    private static final double OIL = Rise.VENT.wide, COALS = 4.6;
    /** Ticks from the barrel's cracking to the blast. Long enough to walk out of it, and it is marked on the ground. */
    private static final int FUSE = 24;
    /** Blocks a second that nobody of ours does at a walk, which is 5.6, and everybody at a run. */
    private static final double RUNS = 6.3;
    /** One barrel to a camp, and only where it means something: beside the drunk, between the doormen, and by the cold fire. */
    private static final int[][] BARRELS = {{796, 99, 431}, {871, 97, 520}, {439, 140, 257}};

    private static final class Toy {
        final Haunts.Camp camp;
        final boolean oil;
        /** The middle of its foot. */
        final double x, y, z;
        int fuse, wait;
        boolean spent;

        Toy(Haunts.Camp camp, boolean oil, double x, double y, double z) {
            this.camp = camp;
            this.oil = oil;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        void fresh() {
            fuse = wait = 0;
            spent = false;
        }

        /** Whether anybody is at home there, and it has something left to give. */
        boolean live() {
            List<EntityFoe> here = HERE.get(camp);
            return here != null && !here.isEmpty() && !spent && fuse == 0 && wait == 0;
        }

        double far(double px, double pz) {
            return Math.sqrt(Legs.sq(px - x, pz - z));
        }

        boolean level(double py) {
            return py > y - 1.2 && py < y + 2.2;
        }
    }

    private static final List<Toy> TOYS = new ArrayList<Toy>();
    /** The drummers whose drums have split already. */
    private static final java.util.Set<EntityFoe> QUIET = new java.util.HashSet<EntityFoe>();

    /** Finds them in the country, once. A barrel that is not where it was is looked for next to there, and left out if it is gone. */
    private static void toys() {
        TOYS.clear();
        for (int[] b : BARRELS) {
            int[] at = null;
            double near = 99;
            for (int dx = -3; dx <= 3; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -3; dz <= 3; dz++) {
                double d = dx * dx + dy * dy * 4 + dz * dz;
                if (d < near && Vox.of(Hoard.land().cell(b[0] + dx, b[1] + dy, b[2] + dz)) == Vox.BARREL) {
                    near = d;
                    at = new int[]{b[0] + dx, b[1] + dy, b[2] + dz};
                }
            }
            Haunts.Camp c = at == null ? null : by(at[0], at[2]);
            if (c != null) TOYS.add(new Toy(c, true, at[0] + .5, at[1], at[2] + .5));
        }
        // The big ones only. What burns in a hearth stays in it.
        for (Places.Place f : Hoard.places().like("fire")) {
            Haunts.Camp c = f.size < 1.5 ? null : by(f.x, f.z);
            if (c != null && Math.abs(f.y - c.y) < 4) TOYS.add(new Toy(c, false, f.x, f.y - .6, f.z));
        }
    }

    private static Haunts.Camp by(double x, double z) {
        for (Haunts.Camp c : Haunts.all()) if (c.named && Legs.sq(c.x - x, c.z - z) < 18 * 18) return c;
        return null;
    }

    /** One tick of everything that stands about. */
    static void toys(WorldServer w) {
        for (Toy t : TOYS) {
            if (t.wait > 0) t.wait--;
            if (t.fuse > 0 && --t.fuse == 0) blast(w, t);
            if (!t.live()) continue;
            // A wick on the lid, so that one can tell it from a barrel of herrings across the whole camp.
            if (t.oil && w.getTotalWorldTime() % 60 == 0) Shots.glow(w, t.x, t.y + 1, t.z, .2, 3.6);
            // Whoever is thrown into it, by whatever, goes into it.
            for (EntityFoe f : new ArrayList<EntityFoe>(Foes.all())) {
                if (f.isDead || f.dying >= 0 || !t.level(f.posY) || t.far(f.posX, f.posZ) > (t.oil ? .75 : 1.3) + f.width / 2) continue;
                double vx = f.legs.thrownX, vz = f.legs.thrownZ;
                // The barrel has stopped him already by the time he is asked. By his own two feet, or hopping out of somebody's way, he minds where he goes.
                if (vx * vx + vz * vz < (t.oil ? 4 : 9) || !f.flinching() && !f.broken()) continue;
                if (t.oil) light(w, t);
                else {
                    scatter(w, t, vx, vz);
                    EntityPlayerMP by = near(w, t.x, t.y, t.z);
                    if (by != null) strike(f, by, 14, 20, 0, f.posX - t.x, f.posZ - t.z);
                }
                break;
            }
            // And whoever of us runs into it has knocked it over. Walking past does nothing.
            if (t.oil && t.live()) for (EntityPlayer p : w.playerEntities) {
                double vx = Shots.goingX(p), vz = Shots.goingZ(p), d = t.far(p.posX, p.posZ);
                if (!(p instanceof EntityPlayerMP) || p.isSpectator() || d > 1.05 || !t.level(p.posY) || p.posY > t.y + 1.1 || vx * vx + vz * vz < RUNS * RUNS) continue;
                if (vx * (t.x - p.posX) + vz * (t.z - p.posZ) < RUNS * .6 * d) continue;
                light(w, t);
                break;
            }
        }
        for (EntityFoe f : Foes.all()) if (f.kind.way == Foe.Way.DRUM && f.broken()) silence(f);
    }

    private static EntityPlayerMP near(World w, double x, double y, double z) {
        EntityPlayer best = null;
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && p.getDistanceSq(x, y, z) < 60 * 60 && (best == null || p.getDistanceSq(x, y, z) < best.getDistanceSq(x, y, z))) best = p;
        return (EntityPlayerMP) best;
    }

    /** What a fire does to one of them is put down to whoever of us is nearest. */
    static void strike(EntityFoe f, EntityPlayerMP by, float harm, float poise, float shove, double wx, double wz) {
        Blow b = new Blow(by, harm, poise, shove);
        double l = Math.max(.1, Math.sqrt(wx * wx + wz * wz));
        b.by = "fire";
        b.way = new Vec3(wx / l, .25, wz / l);
        b.at = new Vec3(f.posX, f.posY + f.height * .4, f.posZ);
        b.heavy = b.unstoppable = harm > 20;
        b.prime = Blow.Prime.BURNING;
        Combat.strike(f, b);
    }

    /** The barrel is cracked: what is in it runs out over the ground, and that is where not to be. */
    private static void light(WorldServer w, Toy t) {
        t.fuse = FUSE;
        Shots.mark(w, "vent", t.x, t.y, t.z, FUSE / 20.0, OIL);
        Foes.noise(w, "pot.break", t.x, t.y + .5, t.z, 1.4f, .7f);
        Foes.racket(w, t.x, t.y, t.z, 16);
        // Whoever of them has seen it says so. It does not help him.
        for (EntityFoe f : Foes.all()) if (!f.isDead && f.dying < 0 && f.aware && t.level(f.posY) && t.far(f.posX, f.posZ) < 6) {
            f.sound("alert", 1.35f);
            break;
        }
    }

    private static void blast(WorldServer w, Toy t) {
        t.spent = true;
        Shots.flash(w, "firepot", t.x, t.y + .9, t.z);
        for (EntityPlayer p : new ArrayList<EntityPlayer>(w.playerEntities)) {
            double dx = p.posX - t.x, dz = p.posZ - t.z, d = Math.sqrt(dx * dx + dz * dz);
            if (!(p instanceof EntityPlayerMP) || d > OIL || !t.level(p.posY) || !Ways.blow(w, t.x, t.y + 1.2, t.z, p.posX, p.posY + 1, p.posZ)) continue;
            Blow b = new Blow(null, 28, 30, 9);
            b.by = "fire";
            b.heavy = b.unstoppable = true;
            b.way = new Vec3(dx / Math.max(.1, d), 0, dz / Math.max(.1, d));
            b.at = new Vec3(p.posX, p.posY + .6, p.posZ);
            Combat.strike((EntityPlayerMP) p, b);
        }
        EntityPlayerMP by = near(w, t.x, t.y, t.z);
        if (by != null) for (EntityFoe f : new ArrayList<EntityFoe>(Foes.all())) {
            if (f.isDead || f.dying >= 0 || f.peaceful() || !t.level(f.posY) || t.far(f.posX, f.posZ) > OIL + .5 + f.width / 2 || !Ways.blow(w, t.x, t.y + 1.2, t.z, f.posX, f.posY + f.height * .7, f.posZ)) continue;
            strike(f, by, 42, 50, 11, f.posX - t.x, f.posZ - t.z);
        }
        Shots.blaze(w, t.x, t.y, t.z, 2.5, 6);
        jolt(w, t.x, t.y, t.z, OIL + 1);
    }

    /** The camp fire flies apart: two heaps of coals, one behind the other, the way it was struck. It burns on, and may be struck again. */
    private static void scatter(WorldServer w, Toy t, double wx, double wz) {
        t.wait = 200;
        double l = Math.sqrt(wx * wx + wz * wz);
        if (l < .01) {
            double a = w.rand.nextDouble() * Math.PI * 2;
            wx = Math.cos(a);
            wz = Math.sin(a);
            l = 1;
        }
        Shots.flash(w, "sunlet", t.x, t.y + .6, t.z);
        Foes.noise(w, "hit.stone.heavy", t.x, t.y + .5, t.z, 1, 1.1f);
        for (int i = 0; i < 2; i++) {
            double d = i == 0 ? 2.9 : COALS, x = t.x + wx / l * d, z = t.z + wz / l * d;
            // Not through the palisade.
            if (!Ways.blow(w, t.x, t.y + 1.4, t.z, x, t.y + 1.2, z)) break;
            Shots.blaze(w, x, Ways.floor(w, x, t.y + .3, z, 3), z, i == 0 ? 1.4 : 1.8, 4.5);
        }
    }

    /** Something burns here: lamp oil does not need to be asked twice. */
    public static void spark(World w, double x, double y, double z, double reach) {
        for (Toy t : TOYS) if (t.oil && t.live() && t.level(y) && t.far(x, z) < reach + .5) light((WorldServer) w, t);
    }

    /** Something heavy has come down here: barrels crack, and fires fly apart, away from it. */
    public static void jolt(World w, double x, double y, double z, double reach) {
        for (Toy t : TOYS) {
            if (!t.live() || !t.level(y) || t.far(x, z) > reach + (t.oil ? .5 : 1)) continue;
            if (t.oil) light((WorldServer) w, t);
            else scatter((WorldServer) w, t, t.x - x, t.z - z);
        }
    }

    /** Fire thrown from a hand, straight along a look: whether there is oil in the way of it. */
    public static void aimed(World w, Vec3 from, Vec3 way, double most) {
        for (Toy t : TOYS) {
            if (!t.oil || !t.live()) continue;
            double dx = t.x - from.xCoord, dy = t.y + .5 - from.yCoord, dz = t.z - from.zCoord, k = dx * way.xCoord + dy * way.yCoord + dz * way.zCoord;
            if (k < .5 || k > most) continue;
            dx -= way.xCoord * k;
            dy -= way.yCoord * k;
            dz -= way.zCoord * k;
            if (dx * dx + dz * dz > .6 * .6 || Math.abs(dy) > .8 || !Ways.blow(w, from.xCoord, from.yCoord, from.zCoord, t.x, t.y + 1.15, t.z)) continue;
            light((WorldServer) w, t);
        }
    }

    /** The barrel somebody is standing too near to, for those of them who have an eye for it. Null if there is none. */
    static double[] oil(Entity who) {
        for (Toy t : TOYS) if (t.oil && t.live() && t.level(who.posY) && t.far(who.posX, who.posZ) < OIL - .3) return new double[]{t.x, t.y, t.z};
        return null;
    }

    /** A barrel that has been cracked, once there has been time to understand what that means: whoever is beside it then does not get away any more. */
    static double[] cracked(double x, double y, double z, double near) {
        for (Toy t : TOYS) if (t.fuse > 0 && t.fuse < FUSE - 12 && t.level(y) && t.far(x, z) < OIL + near) return new double[]{t.x, t.z, OIL};
        return null;
    }

    /** His drum has split, or he has: for a moment all who went by it do not know what to do with their feet. */
    private static void silence(EntityFoe f) {
        if (f.kind.way != Foe.Way.DRUM || !QUIET.add(f)) return;
        Foes.noise(f.worldObj, "drum.stop", f.posX, f.posY + 1, f.posZ, 2, .8f);
        for (EntityFoe o : new ArrayList<EntityFoe>(Foes.all())) if (o != f && o.camp != null && o.camp.equals(f.camp) && o.aware && o.getDistanceSqToEntity(f) < 24 * 24) o.stagger(30);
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
