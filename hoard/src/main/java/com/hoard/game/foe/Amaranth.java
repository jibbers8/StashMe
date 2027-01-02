package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Mirrors;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Amaranth. Where the light is on him nothing stays: a wound closes as one looks at it. So the light has to be taken from him, and there are
 * three ways it comes. First from mirrors, which his people hold up to him on their knees round the hall: one can strike them down, or have a
 * pillar between him and them. Then straight from the window on to the half sun he wears on his back: one can turn him round. Then that goes
 * out as well, and there is dusk, and somebody of five and twenty with a sword who has to stop for breath.
 */
final class Amaranth extends Lord {
    private static final int LIGHT = com.hoard.engine.cast.Amaranth.LIGHT, STEEL = com.hoard.engine.cast.Amaranth.STEEL, DUSK = com.hoard.engine.cast.Amaranth.DUSK;
    private final List<EntityFoe> mirrors = new ArrayList<EntityFoe>();
    private boolean set;
    private int moves, round = 1, unlit;

    Amaranth(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    /** One who kneels and holds up a mirror. She does not mind us at all. */
    private static final class Holds extends Mind {
        private final Amaranth lord;

        Holds(EntityFoe me, Amaranth lord) {
            super(me);
            this.lord = lord;
            me.home(me.posX, me.posY, me.posZ, me.rotationYaw);
        }

        @Override
        void tick() {
            if (lord.me.isDead) {
                me.setDead();
                return;
            }
            me.legs.stop();
            me.poise = me.kind.poise;
            me.aware = false;
            if ((me.lost & 1) == 0) me.turn(me.yawTo(lord.me.posX, lord.me.posZ), me.kind.turn);
        }

        /** It is the mirror that one strikes. What is left is somebody very old who is allowed to put her arms down. */
        @Override
        boolean lastGasp(Blow b) {
            me.setHealth(1);
            me.lost = 1;
            me.safe = true;
            Foes.noise(me.worldObj, "shatter", me.posX, me.posY + 1.4, me.posZ, 2, .8f);
            NBTTagCompound t = new NBTTagCompound();
            Foes.tell(me, "mirror", t);
            if (lord.act == SEAT && b != null && b.from != null) lord.wake(b.from);
            return true;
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
        void brokenUp() {
        }
    }

    @Override
    int sits() {
        return Motion.SIT;
    }

    private void sets() {
        set = true;
        for (int i = 0; i < Mirrors.MANY; i++) {
            Places.Place p = Hoard.places().one("mirror " + (i + 1));
            double a = Math.toRadians(me.homeYaw + 180 + (i - 1) * 88), d = far - 2.5, x = cx - Math.sin(a) * d, z = cz + Math.cos(a) * d;
            if (p != null && Legs.sq(p.x - cx, p.z - cz) < 40 * 40) {
                x = p.x;
                z = p.z;
            } else for (; d > 3 && !Ways.blow(me.worldObj, cx, cy + 1.5, cz, x, cy + 1.5, z); d -= 1) {
                x = cx - Math.sin(a) * (d - 1.5);
                z = cz + Math.cos(a) * (d - 1.5);
            }
            EntityFoe k = Foes.put(me.worldObj, "gilded mirror", x, cy + .5, z, null);
            k.rotationYaw = k.homeYaw = k.yawTo(cx, cz);
            k.forceSpawn = true;
            k.mind = new Holds(k, this);
            mirrors.add(k);
        }
    }

    private void mends() {
        for (EntityFoe k : mirrors) if (!k.isDead) {
            k.lost = 0;
            k.safe = false;
            k.setHealth(k.kind.health);
        }
    }

    @Override
    void wakes(Entity who) {
        me.lost = 0;
        moves = 0;
        rest("gaze", 5);
        rest("noon", 6);
    }

    @Override
    void turned(int act) {
        moves = 0;
        if (act != 3) return;
        me.lost = 0;
        me.begin("dusk");
        Shots.clear(me);
        for (EntityFoe k : mirrors) if (!k.isDead && k.lost == 0) k.mind.lastGasp(null);
    }

    @Override
    void leaves() {
        me.lost = 0;
        me.extra = 0;
        mends();
    }

    @Override
    void yields() {
        me.lost = DUSK;
        me.extra = 0;
        for (EntityFoe k : mirrors) if (!k.isDead && k.lost == 0) k.mind.lastGasp(null);
    }

    @Override
    void kneelsStill() {
        super.kneelsStill();
        me.lost = DUSK;
    }

    /** How much light is on him, in mirrors. */
    private double lit() {
        if (act == 3) return 0;
        double much = 0, top = me.posY + 1.7;
        for (EntityFoe k : mirrors) if (!k.isDead && k.lost == 0 && Ways.blow(me.worldObj, k.posX, k.posY + 1.5, k.posZ, me.posX, top, me.posZ)) much++;
        if (act == 2) {
            // The evening comes in from the west, low, and it has to find his back.
            double back = -me.facing(-1, 0);
            if (back > Mirrors.TURNED && Ways.blow(me.worldObj, me.posX - .6, me.posY + 2.3, me.posZ, Math.max(cx - far, me.posX - 7), me.posY + 3.6, me.posZ)) much += 1.5 * back;
        }
        return much;
    }

    @Override
    boolean shuffles() {
        return false;
    }

    /** He has asked to be turned round, and somebody has done it. */
    private boolean facing;

    @Override
    void heard(int node) {
        facing |= act == YIELDED;
    }

    /** Whether he is being taken to where the wall is open, and has the last of his evening there. */
    private boolean going;

    @Override
    void talked(EntityPlayerMP p) {
        Places.Place at = Hoard.places().one("dial evenhall");
        if (act != YIELDED || at == null || !com.hoard.game.Scenes.has("amaranth.end")) {
            super.talked(p);
            return;
        }
        if (going) return;
        going = true;
        com.hoard.game.Scenes.play(p, "amaranth.end", () -> {
            // The two of them are where one has seen them, once it is light again.
            me.setLocationAndAngles(at.x - 7, at.y, at.z - 14.5, 102, 0);
            p.playerNetServerHandler.setPlayerLocation(at.x - 6.2, at.y, at.z - 12.9, 102, 0);
        }, () -> super.talked(p));
    }

    @Override
    void tick() {
        Places.Place west = facing && act >= YIELDED ? Hoard.places().one("door west") : null;
        if (west != null && !me.acting()) me.turn(me.yawTo(west.x, west.z), 55);
        sitsOn("chair amaranth");
        if (!set && me.ticksExisted > 2 && act == SEAT) sets();
        if (act >= 1 && act < 3) {
            double lit = lit();
            unlit = lit > 0 ? 0 : unlit + 1;
            boolean hurt = me.getHealth() < me.kind.health * Mirrors.most(act);
            // Somebody who is down has other things to think of than holding still for it.
            if (lit > 0 && hurt && !me.isBroken()) {
                me.setHealth((float) Math.min(me.kind.health * Mirrors.most(act), me.getHealth() + me.kind.health * Mirrors.heals(lit) / 20));
                if (me.ticksExisted % 24 == 0) Foes.noise(me.worldObj, "spell.ward", me.posX, me.posY + 1.5, me.posZ, .35f, 1.7f);
            }
            me.extra = (float) (lit > 0 ? (hurt ? 1 : .4) * Math.min(1, lit / 2 + .4) : 0);
        } else me.extra = 0;
        super.tick();
    }

    @Override
    void strikes(Foe.Move m) {
        if (m.act.equals("noon")) {
            Foes.tell(me, "noon", null);
            Foes.noise(me.worldObj, "erupt", me.posX, me.posY + 1, me.posZ, 2.4f, 1.4f);
            for (EntityPlayer p : me.worldObj.playerEntities) {
                double dx = p.posX - me.posX, dz = p.posZ - me.posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                if (!(p instanceof EntityPlayerMP) || d > Mirrors.NOON || Math.abs(p.posY - me.posY) > 5 || !Ways.blow(me.worldObj, me.posX, me.posY + 2, me.posZ, p.posX, p.posY + 1, p.posZ)) continue;
                shines(m, (float) (1 - .5 * d / Mirrors.NOON), (EntityPlayerMP) p, dx / d, dz / d);
            }
            return;
        }
        super.strikes(m);
        if (m.act.equals("cast")) me.lost &= ~LIGHT;
    }

    private void shines(Foe.Move m, float much, EntityPlayerMP p, double wx, double wz) {
        Blow b = me.blow(m, much);
        b.way = new Vec3(wx, 0, wz);
        b.at = new Vec3(p.posX - wx * .3, p.posY + 1.1, p.posZ - wz * .3);
        landed(Combat.strike(p, b), b, p);
    }

    @Override
    void during(String what, float t) {
        if (what.equals("wake")) leavesChair(t, 1.2, 2.6, 1.8);
        if (what.equals("take") && t > .88) me.lost |= LIGHT;
        else if (what.equals("dusk")) {
            if (t > .15) me.lost |= DUSK;
            if (t > 3.3) me.lost |= STEEL;
        } else if (what.equals("gaze") && t > 1.35 && t < 3.9) {
            me.turn(me.yawTo(target.posX, target.posZ), (float) Mirrors.LOOKS);
            if (me.ticksExisted % 5 != 0) return;
            double a = Math.toRadians(me.rotationYaw), ux = -Math.sin(a), uz = Math.cos(a);
            for (EntityPlayer p : me.worldObj.playerEntities) {
                double dx = p.posX - me.posX, dz = p.posZ - me.posZ, on = dx * ux + dz * uz;
                if (!(p instanceof EntityPlayerMP) || on < .5 || on > 24 || Math.abs(dx * uz - dz * ux) > .85 || Math.abs(p.posY - me.posY) > 2.4 || !Ways.blow(me.worldObj, me.posX, me.posY + 1.3, me.posZ, p.posX, p.posY + 1, p.posZ)) continue;
                shines(me.kind.move("gaze"), 1, (EntityPlayerMP) p, ux, uz);
            }
        }
    }

    @Override
    void finished(Foe.Move m, boolean goesOn) {
        if (m != null) moves++;
        super.finished(m, goesOn);
    }

    @Override
    void fight(double gap, double side) {
        double off = Math.abs(side);
        if (act == 3) {
            if ((me.lost & STEEL) == 0) {
                me.lost = DUSK | STEEL;
                return;
            }
            if (moves >= 4 && rest <= 0) {
                // That is what time is like.
                moves = 0;
                me.begin("pant");
                return;
            }
        } else if ((me.lost & LIGHT) == 0) {
            me.begin("take");
            return;
        } else if (rest <= 0) {
            if (act == 2 && ready("gaze") && gap > 3 && gap < 16 && off < 30) {
                does("gaze");
                return;
            }
            if (ready("noon") && gap < 4.5 && (act == 2 || unlit > 60)) {
                does("noon");
                return;
            }
        }
        if (gap < 5 && about(gap, side)) return;
        face(me.kind.turn);
        Foe.Move m = rest > 0 || off > 35 ? null : any(gap);
        if (m != null) {
            does(m.act);
            return;
        }
        // He goes round until the evening is behind him again.
        if (act == 2 && me.ticksExisted % 30 == 0) round = target.posZ > me.posZ == target.posX < me.posX ? -1 : 1;
        else if (act != 2 && me.ticksExisted % 110 == 0) round = -round;
        if (crowded()) {
            goes(cx, cz, 2.6, 2);
            return;
        }
        double stand = me.kind.stand;
        steps(gap > stand + 4 ? me.kind.run : gap > stand ? 2.4 : gap < stand - 1.5 ? -1.6 : 0, gap < stand + 3 ? round * (act == 2 ? 2.2 : 1.2) : 0);
    }

    /** Whether there is a pillar within his arm's reach: he has all his life been looked at, and does not care to fight behind one. */
    private boolean crowded() {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (Ways.solid(me.worldObj, me.posX + Math.cos(a) * 1.9, me.posY + 1.3, me.posZ + Math.sin(a) * 1.9)) return true;
        }
        return false;
    }

    @Override
    boolean may(Foe.Move m) {
        switch (m.act) {
            case "slash": case "rush": case "scoop": case "spin": case "hew": return act == 3;
            default: return act < 3;
        }
    }
}
