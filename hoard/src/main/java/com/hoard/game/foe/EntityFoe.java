package com.hoard.game.foe;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** Anything that fights. (A stand-in.) */
public class EntityFoe extends EntityCreature {
    public EntityFoe(World w) {
        super(w);
        setSize(.7f, 1.5f);
        tasks.addTask(1, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.1, false));
        tasks.addTask(2, new EntityAIWander(this, .8));
        targetTasks.addTask(1, new EntityAINearestAttackableTarget<EntityPlayer>(this, EntityPlayer.class, false));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.28);
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity e) {
        return e.attackEntityFrom(net.minecraft.util.DamageSource.causeMobDamage(this), 2);
    }
}
