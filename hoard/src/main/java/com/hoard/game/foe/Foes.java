package com.hoard.game.foe;

import com.hoard.game.Deeds;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.game.hero.Hero;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everybody who fights us, as far as the server is concerned: putting them there, hearing about them, and what they leave behind. */
public final class Foes {
    private static final Foes ONE = new Foes();
    private static List<EntityFoe> all = Collections.emptyList();

    private Foes() {
    }

    /** Once, when the mod starts. */
    public static void register() {
        MinecraftForge.EVENT_BUS.register(ONE);
        // Minecraft lets nothing have more than 1024 of it. It never met a dragon.
        net.minecraftforge.fml.relauncher.ReflectionHelper.setPrivateValue(net.minecraft.entity.ai.attributes.RangedAttribute.class, (net.minecraft.entity.ai.attributes.RangedAttribute) net.minecraft.entity.SharedMonsterAttributes.maxHealth, 100000d, "maximumValue", "field_111118_b");
        Camps.register();
        Lairs.register();
        Seats.register();
        Inside.register();
        Siege.register();
        Parties.register();
    }

    /**
     * Puts one down, on the ground under this place, minding its own business until it sees somebody.
     *
     * @param tag for whoever wants to know when this very one is killed: {@link Deeds#KILLED} then says "kind/tag". May be null.
     */
    public static EntityFoe put(World w, String kind, double x, double y, double z, String tag) {
        return put(w, kind, x, y, z, tag, false);
    }

    /** The same; with peace he is at peace from the first moment on, and everybody's picture of him knows it. */
    static EntityFoe put(World w, String kind, double x, double y, double z, String tag, boolean peace) {
        EntityFoe e = new EntityFoe(w);
        double at = Ways.floor(w, x, y, z, 12);
        // First there and then himself: some of them want to know where they are.
        e.setPosition(x, at, z);
        e.become(kind);
        float yaw = w.rand.nextFloat() * 360;
        e.setLocationAndAngles(x, at, z, yaw, 0);
        e.home(x, at, z, yaw);
        if (tag != null) e.tag = tag;
        if (peace) e.atPeace();
        w.spawnEntityInWorld(e);
        return e;
    }

    /** Something loud: whoever is asleep within this many blocks of it wakes, and if one of us is near, knows why. */
    public static void racket(World w, double x, double y, double z, double far) {
        for (EntityFoe f : all) if (f.worldObj == w && f.getDistanceSq(x, y, z) < far * far) f.mind.startled();
    }

    /** Everybody alive, as of the start of this tick. */
    public static List<EntityFoe> all() {
        return all;
    }

    static List<EntityFoe> near(EntityFoe me) {
        return all;
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent e) {
        if (e.world.isRemote || !HoardWorld.is(e.world)) return;
        if (e.phase == TickEvent.Phase.START) {
            List<EntityFoe> l = new ArrayList<EntityFoe>();
            for (Entity o : e.world.loadedEntityList) if (o instanceof EntityFoe && !o.isDead) l.add((EntityFoe) o);
            all = l;
            Camps.tick(e.world);
            Lairs.tick(e.world);
            Seats.tick(e.world);
            Inside.tick(e.world);
            Siege.tick((WorldServer) e.world);
            Parties.tick((WorldServer) e.world);
            Band.tick(e.world);
        } else {
            Shots.tick((WorldServer) e.world);
            Told.send(e.world);
        }
    }

    /** The world has gone, and everybody in it. */
    @SubscribeEvent
    public void gone(net.minecraftforge.event.world.WorldEvent.Unload e) {
        if (e.world.isRemote || e.world.provider.getDimensionId() != 0) return;
        all = Collections.emptyList();
        Band.clear();
        Shots.clear();
        Camps.clear();
        Lairs.clear();
        Seats.clear();
        Inside.clear();
        com.hoard.game.Scenes.clear();
        Siege.clear();
        Parties.clear();
        Told.NEWS.clear();
    }

    // ---- telling the client

    /** Something happened to one of them that is over in a moment: "fell", "broke", "glint", "ring". */
    static void tell(EntityFoe f, String what, NBTTagCompound t) {
        if (t == null) t = new NBTTagCompound();
        t.setInteger("id", f.getEntityId());
        t.setString("what", what);
        Wire.toAll((WorldServer) f.worldObj, "foe", t);
    }

    /** Heard by whoever is near enough. Names are as in docs/SOUNDS.md. */
    public static void noise(World w, String name, double x, double y, double z, float volume, float pitch) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("n", name);
        t.setFloat("x", (float) x);
        t.setFloat("y", (float) y);
        t.setFloat("z", (float) z);
        t.setFloat("v", volume);
        t.setFloat("p", pitch);
        Wire.toAll((WorldServer) w, "noise", t);
    }

    // ---- what they leave behind

    /** Coins fly out of it and then to us. They count when they arrive. */
    static void reward(final EntityPlayerMP who, EntityFoe f) {
        if (who == null || f.kind.coins <= 0 || Lairs.dreaming(f)) return;
        int coins = Math.max(1, Math.round(f.kind.coins * (.7f + f.worldObj.rand.nextFloat() * .6f)));
        spill(who, f.posX, f.posY + f.height * .6, f.posZ, coins);
    }

    public static void spill(EntityPlayerMP who, double x, double y, double z, int coins) {
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("x", x);
        t.setDouble("y", y);
        t.setDouble("z", z);
        t.setInteger("coins", coins);
        // Ours from this moment, whether or not they have reached us when we leave.
        NBTTagCompound g = com.hoard.game.hero.Hero.of(who).page("purse");
        g.setInteger("air", g.getInteger("air") + coins);
        Wire.to(who, "coins", t);
    }

    /** Knocked out of the air by our dragon, it has met the ground, and whoever stood there has met it. */
    private static void landed(EntityPlayerMP from, EntityFoe f) {
        f.hold(1.1f);
        for (EntityFoe o : new java.util.ArrayList<EntityFoe>(all())) {
            double dx = o.posX - f.posX, dz = o.posZ - f.posZ, l = Math.sqrt(dx * dx + dz * dz);
            if (o == f || o.worldObj != f.worldObj || o.isDead || l > 3 + o.width / 2 || Math.abs(o.posY - f.posY) > 2) continue;
            Blow n = new Blow(from, 8, 24, 5);
            n.by = "dragon";
            n.at = new Vec3(o.posX, o.posY + o.height * .5, o.posZ);
            n.way = new Vec3(dx / Math.max(.1, l), .2, dz / Math.max(.1, l));
            Combat.strike(o, n);
        }
    }

    /** One spray of coins has reached us. */
    public static final String COINS = "coins";

    static {
        // We are drawing back for something heavy. The quick ones have seen that before.
        Wire.onServer("wind", new Wire.ToServer() {
            @Override
            public void got(EntityPlayerMP p, NBTTagCompound t) {
                double a = Math.toRadians(p.rotationYaw);
                for (EntityFoe f : all()) {
                    double dx = f.posX - p.posX, dz = f.posZ - p.posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                    if (f.worldObj == p.worldObj && d < 4.6 && (-Math.sin(a) * dx + Math.cos(a) * dz) / d > .8 && f.mind.wary()) return;
                }
            }
        });
        // Our dragon's teeth, its breath and its feet. It lives with whoever it belongs to, and says what it has got hold of.
        Wire.onServer("supper", (p, t) -> Fenn.rude(p));
        Wire.onServer("pup", new Wire.ToServer() {
            @Override
            public void got(EntityPlayerMP from, NBTTagCompound t) {
                Entity e = from.worldObj.getEntityByID(t.getInteger("on"));
                int age = Hero.of(from).page("dragon").getInteger("stage");
                if (e instanceof EntityFoe && ((EntityFoe) e).kind.id.equals("vesper")) age = 4;
                if (!(e instanceof EntityFoe) || age < 1 || e.getDistanceSqToEntity(from) > 60 * 60) return;
                EntityFoe f = (EntityFoe) e;
                if (t.getString("what").equals("hang")) {
                    if (!f.onGround && f.kind.weight < 5) f.hold(.7f);
                    return;
                }
                String what = t.getString("what");
                float harm, poise, shove = 2;
                if (what.equals("spark")) {
                    harm = 3;
                    poise = 3;
                    shove = 0;
                } else if (what.equals("breath")) {
                    harm = age == 1 ? 4 : age == 3 ? 4 : 9;
                    poise = age == 1 ? 6 : 9;
                    shove = 1;
                } else if (what.equals("pounce")) {
                    harm = 24;
                    poise = 45;
                } else if (what.equals("burst") || what.equals("slam")) {
                    harm = 14 + age * 4;
                    poise = what.equals("slam") ? 60 : 35;
                    shove = what.equals("slam") ? 0 : 3;
                } else if (what.equals("trample")) {
                    harm = 8 + age * 4;
                    poise = 40;
                    shove = 11;
                } else {
                    harm = age == 2 ? 8 : age == 3 ? 14 : 24;
                    poise = age * 6;
                }
                Blow b = new Blow(from, harm, poise, shove);
                b.by = "dragon";
                b.part = t.getString("part");
                if (f.kind.id.equals("vesper")) {
                    // It has been waiting for this as long as we have.
                    b.harm *= 2.4f;
                    b.prime = Blow.Prime.NONE;
                }
                b.at = new Vec3(e.posX, e.posY + e.height * .6, e.posZ);
                b.way = new Vec3(e.posX - from.posX, .2, e.posZ - from.posZ).normalize();
                if (what.equals("breath") && !f.kind.id.equals("vesper")) b.prime = age == 3 ? Blow.Prime.CHILLED : Blow.Prime.BURNING;
                // It comes down on what we have begun, and that sets it off.
                b.melee = what.equals("burst") || what.equals("slam");
                Blow.Outcome o = Combat.strike(f, b);
                if (what.equals("slam") && !f.isDead && f.getHealth() > 0) f.down(() -> landed(from, f));
                // It is held down, and there is nothing it can do but be hit.
                if (what.equals("pounce") && o != Blow.Outcome.MISSED && !f.safe && !f.isBroken() && f.kind.weight < 4 && !f.isDead) {
                    f.hold(1.9f);
                    f.shatter();
                }
            }
        });
        Wire.onServer("coins", new Wire.ToServer() {
            @Override
            public void got(EntityPlayerMP from, NBTTagCompound t) {
                // No more than there is in the air.
                int air = Hero.of(from).page("purse").getInteger("air"), got = Math.max(0, Math.min(air, t.getInteger("coins")));
                if (got > 0) Deeds.tell(from, COINS, String.valueOf(got));
            }
        });
    }
}
