package com.riftfall.entity;

import com.riftfall.run.Run;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Dropped gold or healing. Pops out, then homes to the nearest player. Gold is shared by the whole party. */
public class EntityRiftOrb extends Entity {
    private static final int DW_HEAL = 20;
    private Run run;
    private float amount;

    public EntityRiftOrb(World w) {
        super(w);
        setSize(.3f, .3f);
    }

    public EntityRiftOrb(World w, Run run, double x, double y, double z, float amount, boolean heal) {
        this(w);
        this.run = run;
        this.amount = amount;
        dataWatcher.updateObject(DW_HEAL, (byte) (heal ? 1 : 0));
        setPosition(x, y, z);
        motionX = (rand.nextDouble() - .5) * .3;
        motionY = .25 + rand.nextDouble() * .15;
        motionZ = (rand.nextDouble() - .5) * .3;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(DW_HEAL, (byte) 0);
    }

    public boolean healing() {
        return dataWatcher.getWatchableObjectByte(DW_HEAL) == 1;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
            return;
        }
        if (run == null || run.ended() || ticksExisted > 400) {
            setDead();
            return;
        }
        RunPlayer t = ticksExisted < 14 ? null : run.nearest(posX, posZ, 60);
        if (t == null) {
            motionY -= .035;
            moveEntity(motionX, motionY, motionZ);
            motionX *= .9;
            motionZ *= .9;
            return;
        }
        double dx = t.entity().posX - posX, dy = t.entity().posY + 1 - posY, dz = t.entity().posZ - posZ;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz), speed = Math.min(1.1, .25 + (ticksExisted - 14) * .04);
        if (d < .9) {
            if (!healing() && !run.free(t)) return;
            run.pickup(t, amount, healing());
            setDead();
            return;
        }
        motionX = dx / d * speed;
        motionY = dy / d * speed;
        motionZ = dz / d * speed;
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float f) {
        return false;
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
