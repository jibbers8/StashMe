package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.game.fight.Fighter;
import com.hoard.rpg.Foe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Dame Orla. She does not come after anybody: she stands where the sword is long enough and waits for a mistake, and has an answer to each of
 * them. Hammer at her, and it is put aside and there is a point behind it; hide, and she is inside the shield; run, and the thrust is longer
 * than one thought; walk round her, and she goes round herself; stay out of it altogether, and she rests her leg. What she cannot do is turn quickly over the left one, and a blow with
 * all of somebody behind it still goes through her guard, as it would through anybody's.
 */
final class Orla extends Lord {
    private static final int BOTH = com.hoard.engine.cast.Orla.BOTH, SPENT = com.hoard.engine.cast.Orla.SPENT, TAIL = com.hoard.engine.cast.Orla.TAIL;
    /** Ticks: her guard is up, or (less than 0) down; of ours that has been behind a shield, and out of reach; since ours last touched her blade. */
    private int guardFor, hides, away, touched, touchedAt = -99, way = 1, wayFor, waits, step, shot, flasks = -1, falls, rows, taken;
    private boolean answer, bait;
    private final double[][] roof = new double[3][3];

    Orla(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    @Override
    double wakesAt() {
        return 6;
    }

    @Override
    void wakes(Entity who) {
        fresh();
    }

    @Override
    void leaves() {
        fresh();
    }

    private void fresh() {
        Shots.take(me, "cloak down");
        me.lost = 0;
        me.extra = 0;
        answer = false;
        guardFor = hides = away = touched = waits = step = shot = falls = rows = taken = 0;
        flasks = -1;
    }

    @Override
    void turned(int act) {
        step = 0;
        answer = false;
        guardFor = rows = taken = 0;
        me.lost &= ~TAIL;
        if (act == 2) loosens(false);
    }

    @Override
    void during(String what, float time) {
        if (what.equals("turn2") && step == 0 && time >= .7f) {
            step = 1;
            me.lost |= BOTH;
            double a = Math.toRadians(me.rotationYaw);
            Shots.lay(me, "cloak down", me.posX + Math.sin(a) * .8, me.posY + .02, me.posZ - Math.cos(a) * .8);
            Foes.noise(me.worldObj, "cloth", me.posX, me.posY + 1, me.posZ, 1.2f, .7f);
        }
        if (what.equals("turn3") && step == 0 && time >= 1.66f) {
            step = 1;
            me.lost |= BOTH | SPENT;
            Foes.noise(me.worldObj, "hit.armour", me.posX, me.posY + .3, me.posZ, 1, .8f);
        }
    }

    /** All of it has been said. She does not get up. */
    @Override
    boolean looks() {
        return act != FELLED;
    }

    @Override
    void tick() {
        if (falls > 0 && --falls == 0) fall();
        // Whoever is up there with that engine has not finished.
        if ((act == 2 || act == 3) && !me.isBroken() && target != null && actFor % 420 == 330 && falls == 0) loosens(true);
        if (act == FELLED) me.extra = Math.min(1, me.extra + 1 / 90f);
        super.tick();
    }

    /** Somebody outside has found the range of the roof. Where it is going to come down it trickles first, for long enough to walk away from. */
    private void loosens(boolean again) {
        NBTTagCompound t = new NBTTagCompound();
        for (int i = 0; i < 3; i++) {
            Places.Place p = Hoard.places().one("fall orla " + (i + 1));
            boolean there = p != null && Legs.sq(p.x - cx, p.z - cz) < 30 * 30 && !again;
            double a = Math.toRadians(me.homeYaw) + i * 2.1 + r.nextDouble() * .5, d = far * .78, y = cy + 4;
            roof[i][0] = there ? p.x : cx - Math.sin(a) * d;
            roof[i][2] = there ? p.z : cz + Math.cos(a) * d;
            if (again && target != null) {
                // Later it is wherever the two of them happen to be: one piece on top of us, and two beside.
                double b = r.nextDouble() * 6.283, e = i == 0 ? .6 : 3.6 + r.nextDouble() * 2;
                roof[i][0] = target.posX + Math.cos(b) * e;
                roof[i][2] = target.posZ + Math.sin(b) * e;
            }
            while (y < cy + 15 && !Ways.solid(me.worldObj, roof[i][0], y + 1.6, roof[i][2])) y += .5;
            roof[i][1] = y;
            for (int k = 0; k < 3; k++) t.setDouble("xyz".charAt(k) + "" + i, roof[i][k]);
        }
        Foes.tell(me, "trickle", t);
        falls = 40;
    }

    /** Three pieces of it, and what was alight up there goes on burning. */
    private void fall() {
        for (double[] p : roof) {
            Blow b = new Blow(me, 24, 40, 9);
            b.by = "orla roof";
            b.unstoppable = true;
            Shots.loose(me, "boulder", p[0] + .1, p[1], p[2], p[0], cy + .95, p[2], 0, 0, b);
        }
        Foes.noise(me.worldObj, "erupt", cx, cy + 8, cz, 3, .6f);
        Foes.tell(me, "crash", null);
    }

    @Override
    void dropped(String kind, double x, double y, double z) {
        if (kind.equals("boulder") && act >= 2 && act <= 3) Shots.fire(me, x, Ways.floor(me.worldObj, x, y + .5, z, 4), z, 1.5, 150, 5);
    }

    // ---- what she is told

    @Override
    void guarded(Blow b) {
        if (me.ticksExisted - touchedAt > 45) touched = 0;
        touchedAt = me.ticksExisted;
        if (b.heavy) {
            touched = 0;
            rest = 14;
            guardFor = -30;
            return;
        }
        if (++touched < (act == 1 ? 3 : 2)) return;
        touched = 0;
        answer = true;
    }

    @Override
    void struck(Blow b) {
        if (!b.melee && b.from instanceof EntityPlayer && b.from.getDistanceToEntity(me) > 5) shot = 70;
        // With it behind her she lets one come. Twice is bait, and the third time is hers.
        if (b.melee && (me.lost & TAIL) != 0 && !me.acting() && ++taken >= 3) {
            taken = 0;
            rest = 0;
            bait = true;
        }
    }

    // ---- and what she does about it

    @Override
    boolean may(Foe.Move m) {
        if (m.act.equals("fall") || m.act.equals("reap")) return act >= 2;
        if (m.act.equals("one")) return act == 3;
        boolean tail = (me.lost & TAIL) != 0;
        if (m.act.equals("cut")) return act < 3 && !tail;
        if (m.act.equals("late")) return act == 2 && !tail;
        if (m.act.equals("rise")) return act < 3 && tail;
        return true;
    }

    @Override
    void fight(double gap, double side) {
        // Over the left one it goes in small steps.
        face(me.kind.turn * (side < 0 ? act == 3 ? .34f : .5f : 1));
        double ux = target.posX - me.posX, uz = target.posZ - me.posZ, l = Math.max(.1, Math.sqrt(ux * ux + uz * uz)), off = (Shots.goingX(target) * ux + Shots.goingZ(target) * uz) / l;
        if (target instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) target;
            hides = Combat.isGuarding(p) && gap < 3.6 ? hides + 1 : Math.max(0, hides - 2);
            int has = Fighter.of(p).kit.flasks;
            // One does not strike somebody who is drinking. Later on she does.
            if (flasks > has && act < 3) waits = 34;
            flasks = has;
        }
        if (shot > 0) shot--;
        if (answer) {
            answer = false;
            if (gap < 3.8 && Math.abs(side) < 60 && does("answer")) return;
        }
        if (waits > 0) {
            waits--;
            me.guard = true;
            steps(gap < 3.4 ? -1.2 : 0, 0);
            return;
        }
        if (bait) {
            bait = false;
            if (gap < 3.4 && Math.abs(side) < 60 && does("rise")) return;
        }
        if (gap < 5 && about(gap, side)) return;
        if (--guardFor < -24) guardFor = 30 + r.nextInt(26) + act * 4;
        // Nobody holds that sword up all day, in the last act least of all.
        me.guard = gap < 5.5 && Math.abs(side) < 75 && guardFor > (act == 3 ? 22 : 0) && (me.lost & TAIL) == 0 || shot > 0;
        if (gap > 7.5) {
            // She has walked far enough in her life. But not for whoever thinks that an arrow is a way out.
            if (shot > 0) away = 0;
            if (++away > 60 && shot == 0) {
                me.guard = false;
                me.legs.stop();
                return;
            }
            steps(shot > 0 ? me.kind.run : me.kind.walk * 1.35, 0);
            return;
        }
        away = 0;
        if (rest > 0 || Math.abs(side) > 36) {
            moves(gap);
            return;
        }
        if (hides > 20 && gap < 2.6 && ready("pommel") && does("pommel")) {
            hides = 0;
            return;
        }
        if (off > 2.2 && gap > 1.6 && gap < 4.6 && ready("thrust") && does("thrust")) return;
        Foe.Move m = any(gap);
        if (m != null) does(m.act);
        else moves(gap);
    }

    private void moves(double gap) {
        if (--wayFor < 0) {
            wayFor = 50 + r.nextInt(60);
            // To her right is where the good leg is.
            way = r.nextInt(4) == 0 ? -1 : 1;
        }
        double stand = me.kind.stand;
        steps(gap > stand + .8 ? me.kind.walk * 1.5 : gap > stand + .2 ? .9 : gap < stand - .9 ? -1.5 : 0, way * (act == 3 ? .5 : .9));
    }

    @Override
    void finished(Foe.Move m, boolean goesOn) {
        super.finished(m, goesOn);
        if (m == null) return;
        if (!goesOn && act < 3 && ++rows % 2 == 0) {
            // Two of the one kind, and then she takes it back behind her, or brings it out again.
            me.lost ^= TAIL;
            taken = 0;
            rest = Math.max(rest, 12);
        }
        // After that one there is nothing left for a while, and everybody can see it.
        if (m.act.equals("three") || m.act.equals("thrust")) {
            rest = m.act.equals("three") ? 30 : 16;
            guardFor = -4;
            me.guard = false;
        }
    }
}
