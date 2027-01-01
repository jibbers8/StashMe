package com.hoard.game.foe;

import com.hoard.game.fight.Blow;

import net.minecraft.entity.Entity;

/** The mind of a thing: none. It stands where it was put until it breaks. */
final class Still extends Mind {
    Still(EntityFoe me) {
        super(me);
    }

    @Override
    void tick() {
    }

    @Override
    void hurt(Blow b) {
    }

    @Override
    void struck(Blow b) {
    }

    @Override
    void hearOf(Entity who, int in) {
    }

    @Override
    void startled() {
    }

    @Override
    void rouse(Entity who, int how) {
    }
}
