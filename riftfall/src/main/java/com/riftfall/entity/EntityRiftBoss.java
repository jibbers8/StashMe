package com.riftfall.entity;

import net.minecraft.world.World;

/** Exists as its own class so bosses get a longer tracking range. */
public class EntityRiftBoss extends EntityRiftMob {
    public EntityRiftBoss(World w) {
        super(w);
        ignoreFrustumCheck = true;
    }

    @Override
    protected MobBrain createBrain() {
        return new BossBrain(this);
    }

    public int phase() {
        return brain instanceof BossBrain ? ((BossBrain) brain).phase : 1;
    }
}
