package com.hoard.game.fight;

import com.hoard.game.foe.EntityFoe;

import net.minecraft.entity.player.EntityPlayerMP;

/** Where every blow in the game is settled, on the server. (A stand-in: STEEL owns it.) */
public final class Combat {
    private Combat() {
    }

    /** Somebody of ours strikes a foe. */
    public static Blow.Outcome strike(EntityFoe to, Blow b) {
        to.attackEntityFrom(net.minecraft.util.DamageSource.generic, b.harm);
        return to.getHealth() <= 0 ? Blow.Outcome.KILLED : Blow.Outcome.HURT;
    }

    /** A foe strikes us. Dodging, guarding and parrying are settled here, and whoever struck finds out how it went. */
    public static Blow.Outcome strike(EntityPlayerMP to, Blow b) {
        to.attackEntityFrom(net.minecraft.util.DamageSource.generic, b.harm);
        return Blow.Outcome.HURT;
    }
}
