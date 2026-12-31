package com.hoard.game.foe;

import com.hoard.game.fight.Blow;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Anything that fights. (A stand-in: BRAIN owns it.) */
public class EntityFoe extends EntityCreature {
    public static final class Touch {
        public final String part;
        public final double x, y, z, along;

        public Touch(String part, double x, double y, double z, double along) {
            this.part = part;
            this.x = x;
            this.y = y;
            this.z = z;
            this.along = along;
        }
    }

    private float poise = 24;
    private int broken, held;

    public EntityFoe(World w) {
        super(w);
        setSize(.7f, 1.5f);
        tasks.addTask(1, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.1, false));
        targetTasks.addTask(1, new EntityAINearestAttackableTarget<EntityPlayer>(this, EntityPlayer.class, false));
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.28);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(26);
    }

    public Touch touch(double ax, double ay, double az, double bx, double by, double bz, double thick) {
        net.minecraft.util.AxisAlignedBB b = getEntityBoundingBox().expand(thick, thick, thick);
        Vec3 a = new Vec3(ax, ay, az);
        if (b.isVecInside(a)) return new Touch("chest", ax, ay, az, 0);
        net.minecraft.util.MovingObjectPosition m = b.calculateIntercept(a, new Vec3(bx, by, bz));
        return m == null ? null : new Touch(m.hitVec.yCoord > posY + height * .7 ? "head" : "chest", m.hitVec.xCoord, m.hitVec.yCoord, m.hitVec.zCoord, m.hitVec.distanceTo(a) / Math.max(1e-6, a.distanceTo(new Vec3(bx, by, bz))));
    }

    public void feel(double wx, double wz, float strength, float seconds) {
        hurtTime = 10;
    }

    public void hold(float seconds) {
        held = Math.max(held, Math.round(seconds * 20));
    }

    public Blow.Prime prime() {
        return Blow.Prime.values()[dataWatcher.getWatchableObjectByte(20)];
    }

    public void prime(Blow.Prime p, float seconds) {
        dataWatcher.updateObject(20, (byte) p.ordinal());
    }

    public boolean isBroken() {
        return dataWatcher.getWatchableObjectByte(21) > 0;
    }

    public void throwUp(float speed) {
        motionY = speed / 20;
    }

    public void pull(Vec3 to) {
        motionX = (to.xCoord - posX) * .3;
        motionY = .3;
        motionZ = (to.zCoord - posZ) * .3;
    }

    public void chill(float factor, float seconds) {
    }

    public void distract(Entity to, float seconds) {
    }

    public Blow.Outcome take(Blow b) {
        if (worldObj.isRemote || getHealth() <= 0) return Blow.Outcome.MISSED;
        hurtResistantTime = 0;
        attackEntityFrom(net.minecraft.util.DamageSource.generic, b.harm);
        if (b.way != null) {
            motionX = b.way.xCoord * b.shove / 14;
            motionZ = b.way.zCoord * b.shove / 14;
            motionY = b.heavy ? .3 : .1;
        }
        if (broken == 0 && (poise -= b.poise) <= 0) {
            broken = 60;
            poise = 24;
        }
        return getHealth() <= 0 ? Blow.Outcome.KILLED : Blow.Outcome.HURT;
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote) {
            if (broken > 0) broken--;
            dataWatcher.updateObject(21, (byte) broken);
        }
        if (held > 0) held--;
        else if (broken == 0 || worldObj.isRemote) super.onLivingUpdate();
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        if (e instanceof net.minecraft.entity.player.EntityPlayerMP && ticksExisted % 20 == 0) {
            Blow b = new Blow(this, 14, 12, 4);
            b.way = new Vec3(e.posX - posX, 0, e.posZ - posZ).normalize();
            com.hoard.game.fight.Combat.strike((net.minecraft.entity.player.EntityPlayerMP) e, b);
        }
        return true;
    }
}
