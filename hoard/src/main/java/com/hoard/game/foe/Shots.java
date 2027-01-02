package com.hoard.game.foe;

import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.game.net.Wire;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What they let fly at us, what it leaves burning, and the shock that runs along the ground when something heavy comes down. */
public final class Shots {
    /** One thing in the air. Where it is goes to the client along with everybody else. */
    static final class Shot {
        final int id;
        final String kind;
        final EntityFoe from;
        Blow blow;
        double x, y, z, vx, vy, vz;
        /** Blocks a second each second downwards; how far round it bursts, or 0; degrees a second it can turn after us. */
        double drop, burst, homing;
        int age, most = 120;
        /** Sent back by a parry: it hurts them now. */
        boolean ours;

        Shot(String kind, EntityFoe from, Blow blow) {
            id = ++last;
            this.kind = kind;
            this.from = from;
            this.blow = blow;
        }
    }

    /** What the client sees of one. */
    public static final class Seen {
        public final int id;
        public final String kind;
        public final double x, y, z, vx, vy, vz;

        public Seen(int id, String kind, double x, double y, double z, double vx, double vy, double vz) {
            this.id = id;
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
        }

        Seen(Shot s) {
            id = s.id;
            kind = s.kind;
            x = s.x;
            y = s.y;
            z = s.z;
            vx = s.vx;
            vy = s.vy;
            vz = s.vz;
        }
    }

    private static final class Ring {
        double x, y, z, far, at = 1;
        Blow blow;
        EntityFoe from;
        final List<Entity> had = new ArrayList<Entity>();
    }

    /** Something on its way up out of the ground, or down out of a tree, at a place that has been marked beforehand. */
    private static final class Rise {
        double x, y, z, wide;
        int left;
        EntityFoe from;
        Blow blow;
    }

    private static final class Fire {
        double x, y, z, wide;
        int left, all;
        EntityFoe from;
        float harm;
        /** Nobody's own: it burns whoever stands in it, them as well as us. */
        boolean wild;
        /** Those of them who have been thrown into it. */
        final List<EntityFoe> had = new ArrayList<EntityFoe>();
    }

    public static final double RING_SPEED = 11;
    private static int last;
    private static final List<Shot> ALL = new ArrayList<Shot>();
    private static final List<Ring> RINGS = new ArrayList<Ring>();
    private static final List<Fire> FIRES = new ArrayList<Fire>();
    private static final List<Rise> RISES = new ArrayList<Rise>();
    /** For everybody who plays: where they were, and how fast they are going. */
    private static final Map<Integer, double[]> MOVING = new HashMap<Integer, double[]>();

    private Shots() {
    }

    static void clear() {
        ALL.clear();
        RINGS.clear();
        FIRES.clear();
        RISES.clear();
        MOVING.clear();
    }

    /** What this one has in the air, or has left burning. Alone with us it takes everything with it. */
    static void clear(EntityFoe of) {
        if (of.worldObj.playerEntities.size() < 2) {
            clear();
            return;
        }
        ALL.removeIf(s -> s.from == of);
        RINGS.removeIf(r -> r.from == of);
        FIRES.removeIf(f -> f.from == of);
        RISES.removeIf(r -> r.from == of);
    }

    static Seen[] seen() {
        Seen[] s = new Seen[ALL.size()];
        for (int i = 0; i < s.length; i++) s[i] = new Seen(ALL.get(i));
        return s;
    }

    /** How fast somebody is going along x, in blocks a second, smoothed. */
    static double goingX(Entity e) {
        double[] m = MOVING.get(e.getEntityId());
        return m == null ? 0 : m[2];
    }

    static double goingZ(Entity e) {
        double[] m = MOVING.get(e.getEntityId());
        return m == null ? 0 : m[3];
    }

    /**
     * Lets something fly from a place at somebody.
     *
     * @param skill 0 aims at where they are, 1 at where they will be
     */
    static void loose(EntityFoe from, String kind, double x, double y, double z, Entity at, Blow blow, double skill) {
        // Whoever takes cover behind lamp oil has not thought it through, and they have seen it.
        double[] oil = (kind.equals("arrow") || kind.equals("firepot")) && from.getRNG().nextInt(5) < 3 ? Camps.oil(at) : null;
        // Not through a wall, or it looks as if they could not shoot.
        if (oil != null && Ways.blow(from.worldObj, x, y, z, oil[0], oil[1] + 1.15, oil[2])) loose(from, kind, x, y, z, oil[0], oil[1] + (kind.equals("arrow") ? .6 : 1.2), oil[2], 0, 0, blow);
        else loose(from, kind, x, y, z, at.posX, at.posY + 1.05, at.posZ, goingX(at) * skill, goingZ(at) * skill, blow);
    }

    /** At a place, and further on if whatever is there is going somewhere. */
    static void loose(EntityFoe from, String kind, double x, double y, double z, double atX, double atY, double atZ, double goX, double goZ, Blow blow) {
        Shot s = new Shot(kind, from, blow);
        s.x = x;
        s.y = y;
        s.z = z;
        double speed = 26;
        boolean lob = false;
        if (kind.equals("bolt")) speed = 15;
        else if (kind.equals("ooze")) {
            speed = 14;
            s.drop = 7;
        }
        if (kind.equals("arrow")) s.drop = 7;
        else if (kind.equals("gold arrow")) {
            speed = 34;
            s.drop = 5;
        } else if (kind.equals("gold shaft")) speed = 24;
        else if (kind.equals("ice")) {
            speed = 18;
            s.drop = 6;
        } else if (kind.equals("knife")) {
            speed = 21;
            s.drop = 5;
        } else if (kind.equals("lantern")) {
            lob = true;
            s.drop = 16;
            s.burst = 1.8;
        } else if (kind.equals("coat")) {
            speed = 9.5;
            s.drop = 3;
            s.most = 50;
        } else if (kind.equals("firepot")) {
            lob = true;
            s.drop = 16;
            s.burst = 2.3;
        } else if (kind.equals("boulder") || kind.equals("tree")) {
            lob = true;
            s.drop = 20;
            s.burst = 2.8;
        } else if (kind.equals("stone")) {
            lob = true;
            s.drop = 18;
        } else if (kind.equals("candle")) {
            speed = 8.5;
            s.homing = 75;
            s.most = 90;
        } else if (kind.equals("sunlet")) {
            speed = 13;
            s.homing = 60;
            s.most = 110;
        } else if (kind.equals("slag")) {
            lob = true;
            s.drop = 18;
            s.burst = 2.4;
        }
        double dx = atX - x, dz = atZ - z, dy = atY - y, d = Math.sqrt(dx * dx + dz * dz);
        double flight = lob ? Math.max(.7, Math.min(1.5, .45 + d * .06)) : Math.max(.05, Math.sqrt(d * d + dy * dy) / speed);
        dx += goX * flight;
        dz += goZ * flight;
        if (lob) dy = atY - .95 - y;
        double off = lob ? .25 : Math.min(.35, d * .014);
        dx += (from.getRNG().nextDouble() - .5) * 2 * off;
        dz += (from.getRNG().nextDouble() - .5) * 2 * off;
        s.vx = dx / flight;
        s.vz = dz / flight;
        s.vy = dy / flight + s.drop * flight / 2;
        ALL.add(s);
    }

    /** Something that is no shot any more, and lies there until it is taken up again. */
    static void lay(EntityFoe from, String kind, double x, double y, double z) {
        Shot s = new Shot(kind, from, null);
        s.x = x;
        s.y = y;
        s.z = z;
        ALL.add(s);
    }

    static void take(EntityFoe from, String kind) {
        ALL.removeIf(s -> s.from == from && s.kind.equals(kind));
    }

    /** The ground shakes outwards from here. */
    static void ring(EntityFoe from, double x, double y, double z, double far, Blow b) {
        Ring r = new Ring();
        r.x = x;
        r.y = y;
        r.z = z;
        r.far = far;
        r.blow = b;
        r.from = from;
        RINGS.add(r);
        NBTTagCompound t = event("ring", "", x, y, z);
        t.setFloat("far", (float) far);
        Wire.toAll((WorldServer) from.worldObj, "shot", t);
        Camps.jolt(from.worldObj, x, y, z, Math.min(4, far * .6));
    }

    /**
     * Something comes up here, or down here, once this many seconds are over. Until then the ground says so.
     *
     * @param kind "thorn", "bough", "vent" or "spout"
     */
    static void erupt(EntityFoe from, String kind, double x, double y, double z, double wait, double wide, Blow b) {
        Rise r = new Rise();
        r.x = x;
        r.y = y;
        r.z = z;
        r.wide = wide;
        r.left = (int) Math.round(wait * 20);
        r.from = from;
        r.blow = b;
        b.unstoppable = true;
        RISES.add(r);
        NBTTagCompound t = event("erupt", kind, x, y, z);
        t.setFloat("far", (float) wide);
        t.setFloat("for", (float) wait);
        Wire.toAll((WorldServer) from.worldObj, "shot", t);
    }

    private static boolean rise(WorldServer w, Rise r) {
        if (--r.left > 0) return true;
        for (EntityPlayer p : w.playerEntities) {
            double dx = p.posX - r.x, dz = p.posZ - r.z, d = Math.sqrt(dx * dx + dz * dz);
            if (!(p instanceof EntityPlayerMP) || d > r.wide || p.posY < r.y - 1.5 || p.posY > r.y + 3) continue;
            r.blow.way = new Vec3(dx / Math.max(.1, d), 0, dz / Math.max(.1, d));
            r.blow.at = new Vec3(p.posX, p.posY + .6, p.posZ);
            Blow.Outcome o = Combat.strike((EntityPlayerMP) p, r.blow);
            if (!r.from.isDead) r.from.mind.landed(o, r.blow, (EntityPlayerMP) p);
        }
        return false;
    }

    /** Leaves the ground burning. */
    static void fire(EntityFoe from, double x, double y, double z, double wide, double seconds, float harm) {
        Fire f = new Fire();
        f.x = x;
        f.y = y;
        f.z = z;
        f.wide = wide;
        f.left = f.all = (int) (seconds * 20);
        f.from = from;
        f.harm = harm;
        FIRES.add(f);
        NBTTagCompound t = event("fire", "", x, y, z);
        t.setFloat("far", (float) wide);
        t.setFloat("for", (float) seconds);
        Wire.toAll((WorldServer) from.worldObj, "shot", t);
    }

    /** The same, but nobody's: it burns them as well. */
    static void blaze(WorldServer w, double x, double y, double z, double wide, double seconds) {
        Fire f = new Fire();
        f.x = x;
        f.y = y;
        f.z = z;
        f.wide = wide;
        f.left = f.all = (int) (seconds * 20);
        f.harm = 5;
        f.wild = true;
        FIRES.add(f);
        glow(w, x, y, z, wide, seconds);
    }

    /** Where the ground burns, or is about to, under or close before somebody standing here: its middle and how wide. Null if nowhere. */
    static double[] hot(double x, double y, double z, double near) {
        for (int i = 0; i < FIRES.size(); i++) {
            Fire f = FIRES.get(i);
            if (Math.abs(y - f.y) < 1.5 && Legs.sq(x - f.x, z - f.z) < (f.wide + near) * (f.wide + near)) return new double[]{f.x, f.z, f.wide};
        }
        return Camps.cracked(x, y, z, near);
    }

    /** Flames for the eye alone. */
    static void glow(WorldServer w, double x, double y, double z, double wide, double seconds) {
        NBTTagCompound t = event("fire", "", x, y, z);
        t.setFloat("far", (float) wide);
        t.setFloat("for", (float) seconds);
        Wire.toAll(w, "shot", t);
    }

    /** The ground says that something is about to come up here. Whoever asks for it sees to the rest himself. */
    static void mark(WorldServer w, String kind, double x, double y, double z, double wait, double wide) {
        NBTTagCompound t = event("erupt", kind, x, y, z);
        t.setFloat("far", (float) wide);
        t.setFloat("for", (float) wait);
        Wire.toAll(w, "shot", t);
    }

    /** What one of these looks like as it bursts, with nothing having flown. */
    static void flash(WorldServer w, String kind, double x, double y, double z) {
        Wire.toAll(w, "shot", event("hit", kind, x, y, z));
    }

    static NBTTagCompound event(String what, String kind, double x, double y, double z) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", what);
        t.setString("kind", kind);
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        return t;
    }

    static void tick(WorldServer w) {
        for (EntityPlayer p : w.playerEntities) {
            double[] m = MOVING.get(p.getEntityId());
            if (m == null) MOVING.put(p.getEntityId(), m = new double[]{p.posX, p.posZ, 0, 0});
            double dx = (p.posX - m[0]) * 20, dz = (p.posZ - m[1]) * 20;
            // Being put somewhere else is not running.
            if (dx * dx + dz * dz < 900) {
                m[2] += (dx - m[2]) * .3;
                m[3] += (dz - m[3]) * .3;
            }
            m[0] = p.posX;
            m[1] = p.posZ;
        }
        Camps.toys(w);
        // What one of them does may be to set off another, or to have all of them cleared away.
        if (!ALL.isEmpty()) for (Object o : ALL.toArray()) if (!fly(w, (Shot) o)) ALL.remove(o);
        if (!RINGS.isEmpty()) for (Object o : RINGS.toArray()) if (!spread(w, (Ring) o)) RINGS.remove(o);
        if (!FIRES.isEmpty()) for (Object o : FIRES.toArray()) if (!burn(w, (Fire) o)) FIRES.remove(o);
        if (!RISES.isEmpty()) for (Object o : RISES.toArray()) if (!rise(w, (Rise) o)) RISES.remove(o);
    }

    private static boolean spread(WorldServer w, Ring r) {
        double was = r.at;
        r.at += RING_SPEED / 20;
        for (EntityPlayer p : w.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || r.had.contains(p) || r.from.ours() || r.from.elsewhere()) continue;
            double dx = p.posX - r.x, dz = p.posZ - r.z, d = Math.sqrt(dx * dx + dz * dz);
            if (d > r.at + .3 || d < was - .9 || Math.abs(p.posY - r.y) > 2.2) continue;
            // Off the ground is out of its way.
            if (p.posY - Ways.under(w, p.posX, p.posY + .05, p.posZ, 2) > .3) continue;
            // And so is whoever has a wall or a pillar between himself and it. A step is not enough.
            if (!Ways.blow(w, r.x, r.y + 1.4, r.z, p.posX, p.posY + 1, p.posZ)) continue;
            r.had.add(p);
            r.blow.way = new Vec3(dx / Math.max(.1, d), 0, dz / Math.max(.1, d));
            r.blow.at = new Vec3(p.posX, p.posY + .3, p.posZ);
            Blow.Outcome o = Combat.strike((EntityPlayerMP) p, r.blow);
            if (!r.from.isDead) r.from.mind.landed(o, r.blow, (EntityPlayerMP) p);
        }
        return r.at < r.far;
    }

    private static boolean burn(WorldServer w, Fire f) {
        if (--f.left <= 0) return false;
        if (!f.wild) thrownIn(f);
        // It gives anybody it lands beside a moment to get out before it bites.
        if (f.all - f.left < 14 || f.left % 10 != 0) return true;
        Camps.spark(w, f.x, f.y, f.z, f.wide);
        if (f.wild) singe(w, f);
        for (EntityPlayer p : w.playerEntities) {
            double dx = p.posX - f.x, dz = p.posZ - f.z;
            if (!(p instanceof EntityPlayerMP) || dx * dx + dz * dz > f.wide * f.wide || Math.abs(p.posY - f.y) > 1.3) continue;
            Blow b = new Blow(f.from, f.harm, 0, 0);
            b.by = "fire";
            b.unstoppable = true;
            b.way = new Vec3(0, 0, 0);
            b.at = new Vec3(p.posX, p.posY + .3, p.posZ);
            Combat.strike((EntityPlayerMP) p, b);
        }
        return true;
    }

    /** They know their own fires and walk round them. Whoever flies into one because of us has not been asked. */
    private static void thrownIn(Fire f) {
        for (EntityFoe e : new ArrayList<EntityFoe>(Foes.all())) {
            EntityPlayerMP by = e.legs.thrower();
            double dx = e.posX - f.x, dz = e.posZ - f.z, r = f.wide + e.width * .3;
            if (by == null || e.isDead || e.dying >= 0 || dx * dx + dz * dz > r * r || e.posY < f.y - 1.3 || e.posY > f.y + 1.3 || f.had.contains(e)) continue;
            f.had.add(e);
            Camps.strike(e, by, 8, 10, 0, dx, dz);
        }
    }

    /** And whoever of theirs is standing in it. */
    private static void singe(WorldServer w, Fire f) {
        EntityPlayerMP by = null;
        for (EntityPlayer p : w.playerEntities) if (p instanceof EntityPlayerMP && (by == null || p.getDistanceSq(f.x, f.y, f.z) < by.getDistanceSq(f.x, f.y, f.z))) by = (EntityPlayerMP) p;
        if (by == null || by.getDistanceSq(f.x, f.y, f.z) > 60 * 60) return;
        for (EntityFoe e : Foes.all()) {
            double dx = e.posX - f.x, dz = e.posZ - f.z, r = f.wide + e.width * .3;
            if (e.isDead || e.dying >= 0 || e.peaceful() || dx * dx + dz * dz > r * r || Math.abs(e.posY - f.y) > 1.3) continue;
            Camps.strike(e, by, 5, 4, 0, dx, dz);
        }
    }

    /** One tick of one of them. False when it is spent. */
    private static boolean fly(WorldServer w, Shot s) {
        if (s.blow == null) return !s.from.isDead;
        if (++s.age > s.most) return end(w, s, "gone");
        if (s.homing > 0 && !s.ours && s.from.mind.target != null) {
            Entity t = s.from.mind.target;
            double dx = t.posX - s.x, dy = t.posY + 1 - s.y, dz = t.posZ - s.z, l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz)), v = Math.sqrt(s.vx * s.vx + s.vy * s.vy + s.vz * s.vz);
            double k = Math.min(1, s.homing / 20 / 57 * 1.4);
            // It cannot turn round once it has gone by.
            if (s.vx * dx + s.vy * dy + s.vz * dz > 0) {
                s.vx += (dx / l * v - s.vx) * k;
                s.vy += (dy / l * v - s.vy) * k;
                s.vz += (dz / l * v - s.vz) * k;
            }
        }
        s.vy -= s.drop / 20;
        int steps = 1 + (int) (Math.sqrt(s.vx * s.vx + s.vy * s.vy + s.vz * s.vz) / 20 / .3);
        for (int i = 0; i < steps; i++) {
            s.x += s.vx / 20 / steps;
            s.y += s.vy / 20 / steps;
            s.z += s.vz / 20 / steps;
            if (s.y < 1 || Ways.solid(w, s.x, s.y, s.z)) return end(w, s, "land");
            if (!s.ours && Combat.warded(w, s.x, s.y, s.z)) return end(w, s, "gone");
            if (s.ours) {
                for (EntityFoe f : Foes.all()) {
                    if (f.isDead || f.dying >= 0 || f.ours() || Math.abs(s.x - f.posX) > f.width / 2 + .25 || Math.abs(s.z - f.posZ) > f.width / 2 + .25 || s.y < f.posY || s.y > f.posY + f.height + .2) continue;
                    s.blow.way = way(s);
                    s.blow.at = new Vec3(s.x, s.y, s.z);
                    Combat.strike(f, s.blow);
                    return end(w, s, "hit");
                }
                continue;
            }
            if (s.from.side != null) for (EntityFoe f : Foes.all()) {
                if (!f.against(s.from) || f.kind.way == com.hoard.rpg.Foe.Way.THING || f.isDead || f.dying >= 0 || Math.abs(s.x - f.posX) > f.width / 2 + .25 || Math.abs(s.z - f.posZ) > f.width / 2 + .25 || s.y < f.posY || s.y > f.posY + f.height + .2) continue;
                if (s.burst > 0) return end(w, s, "hit");
                s.blow.way = way(s);
                s.blow.at = new Vec3(s.x, s.y, s.z);
                s.blow.harm *= s.from.among;
                s.blow.poise *= s.from.among;
                f.take(s.blow);
                return end(w, s, "hit");
            }
            if (s.from.ours() || s.from.elsewhere()) continue;
            for (EntityPlayer p : w.playerEntities) {
                if (!(p instanceof EntityPlayerMP) || p.isSpectator() || !p.isEntityAlive()) continue;
                // The ones out at the sun are as big as a cart, and so is what we sit on.
                double fat = s.kind.equals("sunlet") ? 1.2 : 0;
                if (Math.abs(s.x - p.posX) > .42 + fat || Math.abs(s.z - p.posZ) > .42 + fat || s.y < p.posY - .05 - fat || s.y > p.posY + p.height + .05 + fat) continue;
                if (s.burst > 0) return end(w, s, "hit");
                s.blow.way = way(s);
                s.blow.at = new Vec3(s.x, s.y, s.z);
                Blow.Outcome o = Combat.strike((EntityPlayerMP) p, s.blow);
                if (o == Blow.Outcome.DODGED || o == Blow.Outcome.MISSED) continue;
                if (!s.from.isDead) s.from.mind.landed(o, s.blow, (EntityPlayerMP) p);
                if (o == Blow.Outcome.PARRIED && !s.kind.equals("coat")) {
                    back(s, p);
                    return true;
                }
                return end(w, s, o == Blow.Outcome.GUARDED ? "guard" : "hit");
            }
        }
        return true;
    }

    private static Vec3 way(Shot s) {
        double l = Math.max(.1, Math.sqrt(s.vx * s.vx + s.vy * s.vy + s.vz * s.vz));
        return new Vec3(s.vx / l, s.vy / l, s.vz / l);
    }

    /** Struck out of the air: it goes back to whoever sent it. */
    private static void back(Shot s, EntityPlayer p) {
        EntityFoe f = s.from;
        double dx = f.posX - s.x, dy = f.posY + f.height * .6 - s.y, dz = f.posZ - s.z, l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz)), v = 34;
        if (f.isDead) {
            Vec3 look = p.getLookVec();
            dx = look.xCoord;
            dy = look.yCoord;
            dz = look.zCoord;
            l = 1;
        }
        s.vx = dx / l * v;
        s.vy = dy / l * v + s.drop * l / v / 2;
        s.vz = dz / l * v;
        s.homing = 0;
        s.age = 0;
        s.ours = true;
        Blow n = new Blow(p, Math.max(18, s.blow.harm * 1.6f), Math.max(24, s.blow.poise * 2), 7);
        n.heavy = true;
        n.by = "parried " + s.kind;
        s.blow = n;
    }

    private static boolean end(WorldServer w, Shot s, String how) {
        NBTTagCompound t = event(how, s.kind, s.x, s.y, s.z);
        t.setInteger("id", s.id);
        t.setFloat("vx", (float) s.vx);
        t.setFloat("vy", (float) s.vy);
        t.setFloat("vz", (float) s.vz);
        t.setFloat("far", (float) s.burst);
        Wire.toAll(w, "shot", t);
        if (!s.ours && !s.from.isDead) s.from.mind.dropped(s.kind, s.x, s.y, s.z);
        // A barrel with a wick in it does not ask whose arrow that was.
        if (!how.equals("gone") && !s.kind.equals("ice") && !s.kind.equals("ooze") && !s.kind.equals("candle") && !s.kind.equals("coat")) {
            if (s.burst > 0) Camps.jolt(w, s.x, s.y, s.z, s.burst * .7);
            else Camps.spark(w, s.x, s.y, s.z, .55);
        }
        if (s.burst <= 0) return false;
        for (EntityPlayer p : w.playerEntities) {
            double dx = p.posX - s.x, dz = p.posZ - s.z, dy = p.posY + .5 - s.y, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (!(p instanceof EntityPlayerMP) || d > s.burst + .2 || !Ways.blow(w, s.x - s.vx * .03, s.y - s.vy * .03 + .3, s.z - s.vz * .03, p.posX, p.posY + .9, p.posZ)) continue;
            double f = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            // Broken at our heels it still comes from whoever threw it, and a shield held up at him counts.
            double v = Math.sqrt(s.vx * s.vx + s.vz * s.vz);
            s.blow.way = f < 1.3 && v > .1 ? new Vec3(s.vx / v, 0, s.vz / v) : new Vec3(dx / f, 0, dz / f);
            s.blow.at = new Vec3(p.posX, p.posY + .8, p.posZ);
            Blow.Outcome o = Combat.strike((EntityPlayerMP) p, s.blow);
            if (!s.from.isDead) s.from.mind.landed(o, s.blow, (EntityPlayerMP) p);
        }
        if (s.kind.equals("firepot") || s.kind.equals("slag")) fire(s.from, s.x, Ways.floor(w, s.x, s.y + .3, s.z, 3), s.z, s.burst * .8, s.kind.equals("slag") ? 6 : 3.5, 5);
        return false;
    }
}
