package com.riftfall.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.IChatComponent;

/** Enemy damage. Ignores world difficulty, so runs are balanced the same on Peaceful as on Hard. */
public class RiftDamage extends EntityDamageSource {
    public final boolean ranged;
    /** What did it, when nobody did. */
    public final String what;

    public RiftDamage(Entity source, boolean ranged) {
        this(source, ranged, null);
    }

    public RiftDamage(Entity source, boolean ranged, String what) {
        super("riftfall", source);
        this.ranged = ranged;
        this.what = what;
        // Class outfits are cosmetic; the Armor stat is applied in Combat.
        setDamageBypassesArmor();
    }

    @Override
    public boolean isDifficultyScaled() {
        return false;
    }

    @Override
    public IChatComponent getDeathMessage(EntityLivingBase victim) {
        return new ChatComponentText(victim.getName() + " fell in the Rift");
    }
}
