package com.hoard.game.foe;

import com.hoard.engine.cast.Act;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Rise;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Not being where it was. A miner goes into the ground and comes up under our feet, and the ground says where a moment before; a hedge-mage
 * steps out of the world and back into it behind something, and is never quite sure which way he will be facing.
 */
final class Vanish {
    private final Mind mind;
    private final EntityFoe me;
    private final boolean digs;
    /** 0 here, 1 going, 2 gone, 3 coming back. */
    private int step, left, again;
    private double x, y, z;
    /** The movement it goes with. */
    private Act going;

    Vanish(Mind mind) {
        this.mind = mind;
        me = mind.me;
        digs = mind.has("burrow");
        again = me.ticksExisted + 30 + me.getRNG().nextInt(40);
    }

    /** Whether now would be a good time. True if it has gone. */
    boolean wants(double gap) {
        if (step != 0 || me.ticksExisted < again || mind.target == null || me.acting()) return false;
        // The one goes to be nearer, the other to be further away.
        if (digs ? gap < 3.4 || gap > 14 || !Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, mind.target.posX, mind.target.posZ, 0, 2, true) : gap > 3.6) return false;
        again = me.ticksExisted + (digs ? 150 : 90) + me.getRNG().nextInt(60);
        me.legs.stop();
        me.guard = false;
        me.begin(digs ? "burrow" : "blink");
        going = me.act;
        me.sound(digs ? "laugh" : "attack", 1.1f);
        step = 1;
        return true;
    }

    /** True for as long as it is about it. */
    boolean tick() {
        if (step == 0) return false;
        if (me.isBroken() || me.dying >= 0) {
            step = 0;
            me.away = me.safe = false;
            return false;
        }
        if (step == 1) {
            if (me.acting()) return true;
            // Knocked out of it before it was done: then it is still here.
            if (going != null && me.actTime < going.end) {
                step = 0;
                return false;
            }
            step = 2;
            me.safe = me.away = true;
            left = digs ? 14 + me.getRNG().nextInt(12) : 9;
            x = me.posX;
            y = me.posY;
            z = me.posZ;
            me.setPosition(x, y - 40, z);
            return true;
        }
        if (step == 2) {
            // Nobody falls while he is nowhere.
            me.motionX = me.motionY = me.motionZ = 0;
            if (left == 14 || left > 14 && !digs) choose();
            if (--left > 0) return true;
            if (digs && left == 0) {
                choose();
                Foe.Move m = me.kind.move("erupt");
                Shots.erupt(me, "mound", x, y, z, Rise.MOUND.wait, Rise.MOUND.wide, me.blow(m, 1));
            } else if (!digs) choose();
            if (digs && left > -13) return true;
            me.setPosition(x, y, z);
            me.away = false;
            if (mind.target != null) me.rotationYaw = me.yawTo(mind.target.posX, mind.target.posZ);
            me.begin(digs ? "erupt" : "appear");
            step = 3;
            return true;
        }
        if (me.acting()) return true;
        me.safe = false;
        step = 0;
        return false;
    }

    /** Where to come back: under whoever it is after, or a good way off from him where he can be seen from. */
    private void choose() {
        if (mind.target == null) return;
        double tx = mind.target.posX, ty = mind.target.posY, tz = mind.target.posZ;
        if (digs) {
            put(tx + Shots.goingX(mind.target) * .5, ty, tz + Shots.goingZ(mind.target) * .5, 1);
            return;
        }
        for (int i = 0; i < 24; i++) {
            double a = me.getRNG().nextDouble() * Math.PI * 2, d = 8 + me.getRNG().nextDouble() * 5;
            if (Legs.sq(tx + Math.cos(a) * d - me.homeX, tz + Math.sin(a) * d - me.homeZ) > me.kind.leash * me.kind.leash) continue;
            if (put(tx + Math.cos(a) * d, ty, tz + Math.sin(a) * d, 4) && Ways.sees(me.worldObj, x, y + 1.6, z, tx, ty + 1.4, tz)) return;
        }
    }

    private boolean put(double px, double py, double pz, int steps) {
        int s = Ways.stand(me.worldObj, (int) Math.floor(px), (int) Math.floor(pz), (int) Math.round(py * 8), 2, steps, 0, 2);
        if (s == Ways.NO || Ways.water((int) Math.floor(px), s + 7 >> 3, (int) Math.floor(pz))) return false;
        x = px;
        y = s / 8.0;
        z = pz;
        return true;
    }
}
