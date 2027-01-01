package com.hoard.game.foe;

import com.hoard.game.fight.Blow;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Rise;
import com.hoard.rpg.Sweep;
import com.hoard.rpg.Tables;

import net.minecraft.util.MathHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * He has the longest reach of any of them and hardly any weight behind it, so he is a matter of lines: do not stand on one. In between he
 * goes under, where all there is to see of him is the light in his ribs. From the second act he does not mean to do it alone, and in the
 * third he remembers what wings are for. But he is standing in water, and water carries lightning: that fetches him up, and down. And he finds
 * his way about in there by the candles on his own head.
 */
final class Dirge extends Wyrm {
    /** 0 on his elbows, 1 under the water on his way, 2 there, and about to come up. */
    private int under, underFor, bursts;
    /** 0 on the ground, 1 going up, 2 over us, 3 coming down. */
    private int air, airFor;
    private boolean called;
    /** Lightning has just fetched him up; and he is falling, and has not yet landed. */
    private boolean stung, falls;
    /** Where he last knew us to be. */
    private double heardX, heardZ;
    private final List<EntityFoe> knights = new ArrayList<EntityFoe>();

    Dirge(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    @Override
    double dies() {
        return 8.6;
    }

    @Override
    double stands() {
        return 14;
    }

    @Override
    double wakesAt() {
        return 17;
    }

    @Override
    boolean busy() {
        return under > 0 || air > 0;
    }

    @Override
    void turned(int act) {
        rest("wail", 0);
        rest("fly", 9);
    }

    @Override
    void brokenUp() {
        super.brokenUp();
        surface();
        stung = false;
        bursts = 0;
        falls |= air > 0;
        air = 0;
        lift = 0;
    }

    /** Somebody has come back while he was on his way home, and that may have been under the floor. */
    @Override
    void wake(net.minecraft.entity.Entity who) {
        if (act == 0) {
            surface();
            air = bursts = 0;
            lift = 0;
            stung = false;
        }
        super.wake(who);
    }

    @Override
    void leaves() {
        surface();
        stung = false;
        air = bursts = 0;
        lift = 0;
    }

    @Override
    void calm() {
        surface();
        stung = falls = false;
        bursts = 0;
        air = 0;
        lift = 0;
        let();
        super.calm();
    }

    @Override
    boolean lastGasp(Blow b) {
        surface();
        falls |= air > 0;
        air = 0;
        lift = 0;
        let();
        return super.lastGasp(b);
    }

    /** Whoever he had up for it lies down again. */
    private void let() {
        for (EntityFoe k : knights) if (!k.isDead) {
            Foes.tell(k, "fell", null);
            k.setDead();
        }
        knights.clear();
    }

    private void surface() {
        if (under > 0) me.setPosition(me.posX, ground(me.posX, me.posZ), me.posZ);
        under = 0;
    }

    private boolean wings() {
        return (me.lost & 6) != 6;
    }

    private boolean candles() {
        return (me.lost & 1) == 0;
    }

    /** Down there and up there nobody is in his way, and he is in nobody's. */
    @Override
    boolean getsClear() {
        return under == 0 && air == 0 && super.getsClear();
    }

    /** Under the water nothing finds him but what the water carries. */
    @Override
    boolean slips(Blow b, double wx, double wz) {
        return under > 0 && !stung || super.slips(b, wx, wz);
    }

    @Override
    void struck(Blow b) {
        boolean lightning = b.prime == Blow.Prime.CHARGED || b.had == Blow.Prime.CHARGED, flying = air == 1 || air == 2;
        if (under > 0 && !lightning) return;
        boolean had = candles();
        super.struck(b);
        if (!Tables.fetches(flying, under > 0, lightning, had && !candles())) return;
        // Losing the candles has cost him enough by itself.
        if (lightning) b.poise += Tables.DOWN;
        bursts = 0;
        wants = going = 0;
        Kiln.shows(me, "charged", me.posX, Math.max(me.posY, ground(me.posX, me.posZ)) + 1.5, me.posZ);
        if (flying) {
            rest("fly", 20);
            air = 0;
            lift = 0;
            falls = true;
            me.drop();
            me.begin("reel");
            return;
        }
        // Up he comes, all of him, and long before he had meant to.
        rest("dive", 14);
        stung = true;
        clear();
        surface();
        Foes.noise(me.worldObj, "splash", me.posX, me.posY + 1, me.posZ, 3, .6f);
        me.begin("burst");
    }

    /** Where he takes us to be. Without his candles he goes by ear. */
    private void listens() {
        if (!Tables.hears(candles(), target.isSneaking())) return;
        heardX = target.posX;
        heardZ = target.posZ;
    }

    @Override
    void fight(double d, double side) {
        for (int i = knights.size() - 1; i >= 0; i--) if (knights.get(i).isDead) knights.remove(i);
        if (under > 0) {
            swims(d);
            return;
        }
        if (air > 0) {
            flies(d);
            return;
        }
        lift = 0;
        if (prowls(d, 12.8, 16, 2.8)) return;
        double front = Math.abs(side);
        if (front > 115 && d < 11 && ready("tail")) {
            does("tail");
            return;
        }
        if (act >= 2 && ready("wail") && knights.isEmpty()) {
            called = false;
            does("wail");
            return;
        }
        if (act == 3 && wings() && ready("fly") && r.nextInt(3) == 0) {
            rest("fly", 16);
            air = 1;
            airFor = 0;
            heardX = target.posX;
            heardZ = target.posZ;
            me.begin("takeoff");
            return;
        }
        if (ready("dive") && (d > 18 || teased() || bored() || r.nextInt(4) == 0)) {
            bursts = act == 1 ? 1 : 2;
            does("dive");
            return;
        }
        if (act >= 2 && d > 7 && d < 16 && front < 30 && ready("breath") && r.nextInt(3) == 0) {
            does("breath");
            return;
        }
        if (d < 17.5 && front < 14) {
            does("bite");
            return;
        }
        if (d < 14.5 && front < 85) {
            does(side < 0 ? "wingL" : "wingR");
            return;
        }
        face(front > 70 ? 0 : d > 16 ? 7 : d < 11.5 ? -5 : 0, 160);
    }

    private void swims(double d) {
        underFor++;
        if (under == 1) {
            listens();
            d = Math.sqrt(Legs.sq(heardX - me.posX, heardZ - me.posZ));
            me.rotationYaw = me.yawTo(heardX, heardZ);
            double v = Math.min(9.5, 3 + underFor * .3), k = Math.min(1, v / 20 / Math.max(.01, d)), x = me.posX + (heardX - me.posX) * k, z = me.posZ + (heardZ - me.posZ) * k;
            // Under the floor there are no pillars.
            me.setPosition(x, me.posY, z);
            if (d < 1.4 && underFor > 24 || underFor > 80) {
                under = 2;
                underFor = 0;
                Shots.erupt(me, "spout", me.posX, ground(me.posX, me.posZ), me.posZ, Rise.SPOUT.wait, Rise.SPOUT.wide, me.blow(me.kind.move("burst"), 1));
            }
            return;
        }
        if (underFor < Rise.SPOUT.wait * 20 - 16) return;
        clear();
        me.setPosition(me.posX, ground(me.posX, me.posZ), me.posZ);
        under = 0;
        me.begin("burst");
    }

    /** Between two pillars is no place to come up in. The nearest where she has room is, and what she broke through on the way is behind her. */
    private void clear() {
        if (open(me.posX, me.posZ)) return;
        for (double far = 1; far < 14; far++) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8, x = me.posX + Math.cos(a) * far, z = me.posZ + Math.sin(a) * far;
            if (!open(x, z)) continue;
            me.setPosition(x, me.posY, z);
            me.rotationYaw = me.yawTo(target.posX, target.posZ);
            return;
        }
    }

    private void flies(double d) {
        airFor++;
        if (air <= 2) {
            lift = 10;
            listens();
            d = Math.sqrt(Legs.sq(heardX - me.posX, heardZ - me.posZ));
            me.turn(me.yawTo(heardX, heardZ), 200);
            wants = d > 2.5 ? 7.5 : 0;
            if (airFor > 44 + r.nextInt(12) && (d < 5 || airFor > 90)) {
                air = 3;
                airFor = 0;
                wants = 0;
                boolean sees = Tables.hears(candles(), target.isSneaking());
                double x = heardX + (sees ? Shots.goingX(target) * .35 : 0), z = heardZ + (sees ? Shots.goingZ(target) * .35 : 0);
                if (!open(x, z)) {
                    x = me.posX;
                    z = me.posZ;
                }
                tx = x;
                tz = z;
                Shots.erupt(me, "spout", x, ground(x, z), z, Rise.SPOUT.wait, Rise.SPOUT.wide, me.blow(me.kind.move("burst"), 1));
            }
            return;
        }
        wants = 0;
        me.setPosition(me.posX + (tx - me.posX) * .2, me.posY, me.posZ + (tz - me.posZ) * .2);
        if (airFor == 12) lift = 0;
        if (airFor == 15) me.begin("land");
    }

    private double tx, tz;

    @Override
    void during(String a, float t) {
        wants = 0;
        if (a.equals("tail")) tail(t, .84, .34, 11);
        else if (me.move != null && me.move.keeps > 0) comesIn(me.move, t);
        else if (a.equals("breath")) {
            me.turn(me.yawTo(target.posX, target.posZ), (float) Sweep.DIRGE.turn(t));
            if (Sweep.DIRGE.burns(t) && me.ticksExisted % 5 == 0) sweep(me.kind.move("breath"), 1, Sweep.DIRGE.far, Sweep.DIRGE.at(t), Sweep.DIRGE.half);
        } else if (a.equals("takeoff")) lift = air > 0 && t > .75 ? 10 : 0; // the same beat of his wings also only clears people from under him
        else if (a.equals("wail") && t > 1.3 && !called) {
            called = true;
            for (int i = 0; i < act; i++) {
                double[] p = about(target.posX, target.posZ, 9);
                EntityFoe k = Foes.put(me.worldObj, "bones", p[0], p[1] + .5, p[2], null);
                if (me.band != null) me.band.join(k);
                k.kind = Foe.of("bones");
                k.setHealth(k.kind.health * .6f);
                k.mind.rouse(target, 0);
                k.begin("rise");
                knights.add(k);
            }
        }
    }

    @Override
    void finished(Foe.Move m) {
        String was = m == null ? "" : m.act;
        if (was.equals("dive")) {
            rest("dive", m.rest);
            under = 1;
            underFor = 0;
            if (target != null) {
                // He saw us as he went in.
                heardX = target.posX;
                heardZ = target.posZ;
            }
            me.setPosition(me.posX, me.posY - 8, me.posZ);
            return;
        }
        super.finished(m);
        if (target == null) return;
        if (stung && m == null) {
            // And there he lies, smoking a little. This is what it was for.
            stung = false;
            rest = 16;
            me.begin("reel");
            return;
        }
        if (air == 1 && m == null) air = 2;
        else if (air == 3 && m == null) {
            air = 0;
            rest = 16;
        } else if (m == null && bursts > 0) {
            // Down again, and up again; and at the end, when there is most to fear from him, he has to breathe.
            if (--bursts > 0) does("dive");
            else if (act == 3) {
                rest("dive", 13);
                me.begin("pant");
            }
        } else if (m != null && (was.startsWith("wing") || was.equals("bite")) && r.nextInt(4) < act) {
            double d = Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ)), side = MathHelper.wrapAngleTo180_float(me.yawTo(target.posX, target.posZ) - me.rotationYaw);
            if (d > 16 || Math.abs(side) > 85) return;
            rest = 0;
            does(was.equals("bite") || Math.abs(side) > 25 ? side < 0 ? "wingL" : "wingR" : "bite");
        }
    }

    @Override
    void settle() {
        // Below, he keeps to his own depth.
        if (under > 0) {
            me.onGround = true;
            return;
        }
        super.settle();
        if (!falls || me.posY - ground(me.posX, me.posZ) > .7) return;
        falls = false;
        Foes.noise(me.worldObj, "dirge.land", me.posX, me.posY, me.posZ, 2.4f, .8f);
        Foes.noise(me.worldObj, "splash", me.posX, me.posY, me.posZ, 3, .55f);
    }
}
