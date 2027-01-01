package com.hoard.game.fight;

import com.hoard.game.foe.EntityFoe;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Somebody just like us, who stands there and takes it, until he has had enough and goes off. */
public final class Second extends EntityLivingBase {
    private static final int STAYS = 130;
    private EntityPlayerMP of;
    /** With "Hold the Thought", there is more of him. */
    private float much = 1;

    public Second(World w) {
        super(w);
        setSize(.6f, 1.8f);
    }

    static void send(Fighter f, float much) {
        send(f, much, 0);
    }

    static void send(Fighter f, float much, float turned) {
        Second d = new Second(f.p.worldObj);
        d.of = f.p;
        d.much = much;
        d.setHealth(d.getMaxHealth());
        d.setLocationAndAngles(f.p.posX, f.p.posY, f.p.posZ, f.p.rotationYaw, 0);
        d.renderYawOffset = d.rotationYawHead = f.p.rotationYaw;
        // He goes one way as we go the other. turned: and one more, if there are two of him.
        double yaw = Math.toRadians(f.p.rotationYaw + turned);
        d.motionX = -Math.sin(yaw) * .35;
        d.motionZ = Math.cos(yaw) * .35;
        f.p.worldObj.spawnEntityInWorld(d);
        d.call();
    }

    private void call() {
        for (EntityFoe e : Combat.near(worldObj, posX, posY + 1, posZ, 14, null)) if (!e.boss() || e.getDistanceToEntity(this) < 9) e.distract(this, 1.5f);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(70);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) return;
        motionX *= .8;
        motionZ *= .8;
        if (of == null || of.isDead) {
            setDead();
            return;
        }
        if (ticksExisted % 15 == 0) call();
        if (ticksExisted > STAYS || getHealth() <= 0) goOff();
    }

    private void goOff() {
        setDead();
        Fighter f = Fighter.of(of);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", "double");
        t.setInteger("on", getEntityId());
        Combat.put(t, "a", new net.minecraft.util.Vec3(posX, posY + 1, posZ));
        com.hoard.game.net.Wire.to(of, "off", t);
        com.hoard.game.coop.Near.others(of, "off", t);
        Combat.around(f, posX, posY + 1, posZ, 4.2, "double", 26 * much, 40 * much, 9, null);
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float harm) {
        if (worldObj.isRemote || hurtResistantTime > 14) return false;
        hurtResistantTime = 20;
        hurtTime = 6;
        setHealth(getHealth() - harm);
        worldObj.setEntityState(this, (byte) 2);
        return true;
    }

    @Override
    protected void onDeathUpdate() {
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public ItemStack getHeldItem() {
        return null;
    }

    @Override
    public ItemStack getEquipmentInSlot(int slot) {
        return null;
    }

    @Override
    public ItemStack getCurrentArmor(int slot) {
        return null;
    }

    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack s) {
    }

    @Override
    public ItemStack[] getInventory() {
        return new ItemStack[0];
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound t) {
        // He is not worth writing down.
        return false;
    }
}
