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
        ARROW(0xF0E6C8, .10f), FIRE(0xFF7A20, .22f), VOID(0xB050FF, .20f), FROST(0x80E0FF, .18f), STAR(0xFFF0A0, .16f), CINDER(0xFFB050, .16f), FIREBALL(0xFF5010, .45f);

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
    public EntityRiftMob mobOwner;
    public RunPlayer playerOwner;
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
        Vec3 from = new Vec3(posX, posY, posZ), to = new Vec3(posX + motionX, posY + motionY, posZ + motionZ);
        MovingObjectPosition wall = worldObj.rayTraceBlocks(from, to, false, true, false);
        Vec3 end = wall == null ? to : wall.hitVec;
        if (hostile()) hitPlayers(from, end);
        else hitMobs(from, end);
        if (isDead) return;
        if (wall != null) {
            setPosition(end.xCoord, end.yCoord, end.zCoord);
            burst(null);
            setDead();
            return;
        }
        setPosition(to.xCoord, to.yCoord, to.zCoord);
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
            EntityRiftMob t = Combat.nearestMob(run, posX, posY, posZ, 9, struck);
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
            if (!crosses(t.entity(), a, b, .12)) continue;
            if (t.build.has("mirror_shard") && rand.nextFloat() < .2f) {
                reflect(t);
                worldObj.playSoundAtEntity(t.entity(), "random.orb", 1f, 2f);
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
            if (struck.contains(m.getEntityId()) || !crosses(m, a, b, .3)) continue;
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
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        style = Style.values()[b.readByte()];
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
