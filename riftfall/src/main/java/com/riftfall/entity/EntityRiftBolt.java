package com.riftfall.entity;

import com.riftfall.run.Combat;
import com.riftfall.run.Run;
import com.riftfall.run.RunPlayer;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

import java.util.HashSet;
import java.util.Set;

/** Every projectile, from either side. Exactly one of mobOwner and playerOwner is set on the server. */
public class EntityRiftBolt extends Entity implements IEntityAdditionalSpawnData {
    public enum Style {
        ARROW(0xF0E6C8, .10f), FIRE(0xFF7A20, .22f), VOID(0xB79BE0, .20f), FROST(0x9CCBD9, .18f), STAR(0xDDF07E, .20f), CINDER(0xF7A63C, .18f), FIREBALL(0xE8743B, .45f),
        /** The felling axe, thrown. It turns back by itself and passes through its owner's walls to get home. */
        AXE(0xF0B060, .5f),
        /** What the bosses send: one of the Queen's staff, and the Caretaker's post. */
        BEE(0xF7C03A, .22f), LETTER(0xE9E0C4, .20f),
        /** One of the Swan's own, out of the water. */
        CYGNET(0xE8E2D0, .40f);

        public final int color;
        public final float size;

        Style(int color, float size) {
            this.color = color;
            this.size = size;
        }
    }

    public Style style = Style.ARROW;
    public double homing;
    public int pierce;
    public double splash;
    public int life = 100;
    /** Damage from this counts as an ability rather than a weapon hit. */
    public boolean ability;
    public float damage;
    /** How big it is drawn, and how wide it strikes. */
    public float bulk = 1;
    /** Who to home in on first, if they are still there. */
    public EntityRiftMob seek;
    /** Thrown weapons: on the way back, and safely back. */
    public boolean returning, home;
    public EntityRiftMob mobOwner;
    public RunPlayer playerOwner;
    /** Client side: the player who threw it, or -1. */
    public int ownerId = -1;
    private Run run;
    private final Set<Integer> struck = new HashSet<Integer>();

    public EntityRiftBolt(World w) {
        super(w);
        setSize(.35f, .35f);
    }

    public EntityRiftBolt(World w, Run run, Style style, EntityRiftMob mob, RunPlayer player, float damage) {
        this(w);
        this.run = run;
        this.style = style;
        this.mobOwner = mob;
        this.playerOwner = player;
        this.damage = damage;
    }

    public void launch(double x, double y, double z) {
        motionX = x;
        motionY = y;
        motionZ = z;
    }

    /** Turns a thrown weapon round early. */
    public void recall() {
        if (returning) return;
        returning = true;
        // It may cut everyone again on the way home.
        struck.clear();
    }

    public boolean hostile() {
        return playerOwner == null;
    }

    public void reflect(RunPlayer by) {
        playerOwner = by;
        mobOwner = null;
        damage *= 2;
        launch(-motionX * 1.4, -motionY * 1.4, -motionZ * 1.4);
        velocityChanged = true;
        life = 60;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        lastTickPosX = prevPosX = posX;
        lastTickPosY = prevPosY = posY;
        lastTickPosZ = prevPosZ = posZ;
        if (worldObj.isRemote) {
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
            return;
        }
        ticksExisted++;
        if (run == null || run.ended() || ticksExisted > life) {
            setDead();
            return;
        }
        if (homing > 0) steer();
        if (style == Style.AXE && !flyBack()) return;
        Vec3 from = new Vec3(posX, posY, posZ), to = new Vec3(posX + motionX, posY + motionY, posZ + motionZ);
        MovingObjectPosition wall = returning ? null : worldObj.rayTraceBlocks(from, to, false, true, false);
        Vec3 end = wall == null ? to : wall.hitVec;
        if (hostile()) hitPlayers(from, end);
        else hitMobs(from, end);
        if (isDead) return;
        if (wall != null && style == Style.AXE) {
            worldObj.playSoundAtEntity(this, "riftfall:clank", .8f, .8f);
            recall();
            return;
        }
        if (wall != null) {
            setPosition(end.xCoord, end.yCoord, end.zCoord);
            burst(null);
            if (style == Style.ARROW && !hostile() && run.voice(3)) com.riftfall.run.Cue.THUNK.on(this);
            setDead();
            return;
        }
        setPosition(to.xCoord, to.yCoord, to.zCoord);
    }

    /** Slows, hangs, and comes back. False once it is home. */
    private boolean flyBack() {
        if (playerOwner == null || !playerOwner.arms.wielded()) {
            setDead();
            return false;
        }
        if (!returning) {
            if (ticksExisted < 12) return true;
            recall();
        }
        Entity o = playerOwner.entity();
        double dx = o.posX - posX, dy = o.posY + 1.1 - posY, dz = o.posZ - posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double speed = Math.min(1.6, .35 + (ticksExisted - 11) * .09);
        if (d < Math.max(1.4, speed)) {
            home = true;
            setDead();
            return false;
        }
        launch(dx / d * speed, dy / d * speed, dz / d * speed);
        return true;
    }

    private void steer() {
        double tx, ty, tz;
        if (hostile()) {
            RunPlayer t = run.nearest(posX, posZ, 24);
            if (t == null) return;
            tx = t.entity().posX;
            ty = t.entity().posY + 1;
            tz = t.entity().posZ;
        } else {
            EntityRiftMob t = seek != null && !seek.isDead && seek.getHealth() > 0 && !struck.contains(seek.getEntityId()) ? seek : Combat.nearestMob(run, posX, posY, posZ, 9, struck);
            if (t == null) return;
            tx = t.posX;
            ty = t.posY + t.height / 2;
            tz = t.posZ;
        }
        double speed = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
        double dx = tx - posX, dy = ty - posY, dz = tz - posZ, d = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
        motionX += dx / d * homing;
        motionY += dy / d * homing;
        motionZ += dz / d * homing;
        double now = Math.max(.01, Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ));
        motionX *= speed / now;
        motionY *= speed / now;
        motionZ *= speed / now;
    }

    private static boolean crosses(Entity e, Vec3 a, Vec3 b, double grow) {
        AxisAlignedBB box = e.getEntityBoundingBox().expand(grow, grow, grow);
        return box.isVecInside(a) || box.calculateIntercept(a, b) != null;
    }

    private void hitPlayers(Vec3 a, Vec3 b) {
        for (RunPlayer t : run.fighters()) {
            if (t.filtered() || !crosses(t.entity(), a, b, .12)) continue;
            if (t.arms.turns(this)) {
                reflect(t);
                return;
            }
            if (t.build.has("mirror_shard") && rand.nextFloat() < .35f) {
                reflect(t);
                com.riftfall.run.Cue.MIRROR.on(t.entity());
                return;
            }
            t.entity().hurtResistantTime = Math.min(t.entity().hurtResistantTime, 10);
            if (t.entity().attackEntityFrom(new RiftDamage(mobOwner == null ? this : mobOwner, true), damage) && mobOwner != null
                    && mobOwner.traits.contains(EliteTrait.VAMPIRIC)) mobOwner.heal(mobOwner.getMaxHealth() * .05f);
            setDead();
            return;
        }
    }

    private void hitMobs(Vec3 a, Vec3 b) {
        for (EntityRiftMob m : Combat.mobs(run)) {
            if (struck.contains(m.getEntityId()) || !crosses(m, a, b, style == Style.AXE ? .8 * bulk : .2 + .1 * bulk)) continue;
            struck.add(m.getEntityId());
            Combat.boltHit(run, playerOwner, m, this);
            if (splash > 0) {
                burst(m);
                setDead();
                return;
            }
            if (pierce-- <= 0) {
                setDead();
                return;
            }
        }
    }

    private void burst(EntityRiftMob direct) {
        if (splash > 0 && !hostile()) Combat.boltSplash(run, playerOwner, this, direct);
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float f) {
        return false;
    }

    @Override
    public void writeSpawnData(ByteBuf b) {
        b.writeByte(style.ordinal());
        b.writeFloat(bulk);
        b.writeInt(playerOwner != null && playerOwner.standing() ? playerOwner.entity().getEntityId() : -1);
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        style = Style.values()[b.readByte()];
        bulk = b.readFloat();
        ownerId = b.readInt();
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound t) {
        setDead();
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound t) {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }
}
