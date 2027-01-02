package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Foe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Captain Wat Sorrel, who has stayed alive for eleven years by never once being fair. First he has a light to hold into our eyes, and the floor
 * to kick into them; then the light goes, and there are friends of his on the roofs; and at last it is his coat, and what he does behind it.
 * All of it is seen coming by whoever looks at his left hand and his feet, and not at the sword.
 */
final class Sorrel extends Lord {
    private static final int DARK = com.hoard.engine.cast.Sorrel.DARK_NOW, KNIFE = com.hoard.engine.cast.Sorrel.KNIFE, NO_COAT = com.hoard.engine.cast.Sorrel.NO_COAT, IN_HAND = com.hoard.engine.cast.Sorrel.IN_HAND;
    /** Ticks somebody has been standing behind his guard; which way round us he goes, and for how long yet; until the next arrow. */
    private int hides, way = 1, wayFor, arrow, step;
    /** Where the coat lies, if it does, and ticks it has been there. */
    private double[] coat;
    private int lain;
    private String next;
    /** Ticks he stands there and cannot believe it. */
    private int gapes;
    /** He has another coat, until he has reached for it; and sand that is dry, until he has kicked it. */
    private boolean spare = true, reaches, wet;
    /** Which lid he is on his way to, and since when; ticks he has been gone through it; and that he will not try that again. */
    private int hatch = -1, going, below, shut;
    /** When he may go down there again. */
    private int dug;
    private final List<EntityFoe> lads = new ArrayList<EntityFoe>();

    Sorrel(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    @Override
    int sits() {
        return Motion.SIT;
    }

    @Override
    double wakesAt() {
        return 7;
    }

    /** One of his own he lets come up to him, and talks to, and then sees who it is. */
    @Override
    double wakesAt(EntityPlayerMP p) {
        return !Inside.passes(p) ? wakesAt() : me.facing(p.posX - me.posX, p.posZ - me.posZ) > .3 ? 2.6 : 0;
    }

    @Override
    void wakes(Entity who) {
        fresh();
        bare = 0;
        rest("sand", 5);
        rest("lantern", 3);
        dug = me.ticksExisted + (gone("hatch") ? 7 : 12) * 20;
    }

    /** Whether somebody has been at his things: see {@link Inside}. */
    private boolean gone(String what) {
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP && com.hoard.game.hero.Story.of((EntityPlayerMP) p).tale.flag("hold." + what)) return true;
        return false;
    }

    private void fresh() {
        Shots.take(me, "coat down");
        me.lost = 0;
        coat = null;
        next = null;
        step = hides = gapes = going = shut = 0;
        spare = true;
        reaches = wet = false;
        hatch = -1;
        if (below > 0 && act != SEAT) up();
        below = 0;
        me.away = false;
        for (EntityFoe f : lads) f.setDead();
        lads.clear();
    }

    @Override
    void leaves() {
        fresh();
    }

    @Override
    void yields() {
        // He has let go of it, and they have seen it.
        for (EntityFoe f : lads) if (!f.isDead && f.dying < 0) f.peace = true;
        me.lost = me.lost & ~IN_HAND | NO_COAT | DARK;
    }

    @Override
    void after(EntityPlayerMP who) {
        if (!com.hoard.game.hero.Story.of(who).tale.flag("sorrel.hanged")) me.mood = Motion.STAND;
    }

    // ---- the three acts

    @Override
    void turned(int act) {
        step = 0;
        next = null;
        if (act == 3) for (EntityFoe f : lads) if (!f.isDead && f.dying < 0) f.peace = true;
    }

    @Override
    void during(String what, float time) {
        if (what.equals("turn2")) {
            if (step == 0 && time >= 1.1f) {
                step = 1;
                me.lost |= DARK;
                // At whoever it is, and there it stays. He does not aim well, he aims near.
                Blow b = new Blow(me, 16, 30, 6);
                b.by = "sorrel lantern";
                if (target != null) Shots.loose(me, "lantern", handX(-.3), me.posY + 1.7, handZ(-.3), target.posX, target.posY + .95, target.posZ, Shots.goingX(target) * .4, Shots.goingZ(target) * .4, b);
            }
            if (step == 1 && time >= 1.9f) {
                step = 2;
                Foes.noise(me.worldObj, "whistle", me.posX, me.posY + 1.8, me.posZ, 3, 1);
                friends();
                arrow = gone("strings") ? 24 : 50;
            }
            if (step == 2 && time >= 2.6f) {
                step = 3;
                me.lost |= KNIFE;
            }
        }
        if (what.equals("turn3") && step == 0 && time >= .95f) {
            step = 1;
            me.lost |= NO_COAT | IN_HAND | KNIFE;
            rest("coat", 1);
        }
        if (what.equals("pick") && reaches && time >= .6f) {
            reaches = false;
            if (gone("coat")) {
                Inside.says(me, "given");
                gapes = 46;
            } else {
                Inside.says(me, "spare");
                me.lost |= IN_HAND;
                rest("coat", .7);
            }
        } else if (what.equals("pick") && hatch >= 0) {
            if (time < .6f || going < 0) return;
            going = -1;
            if (gone("hatch")) {
                Inside.says(me, "lid");
                lid(0, false, 1.2f);
                gapes = 52;
                shut = 1;
                hatch = -1;
            } else down();
        } else if (what.equals("pick") && coat != null && time >= .6f) {
            coat = null;
            Shots.take(me, "coat down");
            me.lost |= IN_HAND;
            rest("coat", 1.5);
        }
    }

    // ---- the hole that is only for him

    private void lid(int which, boolean open, float seconds) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("which", which);
        t.setBoolean("open", open);
        t.setFloat("for", seconds);
        Foes.tell(me, "lid", t);
        double[] h = com.hoard.rpg.Garrison.HATCHES[which];
        Foes.noise(me.worldObj, open ? "door" : "step.wood", cx + h[0], cy + .3, cz + h[1], open ? 1.4f : 2.2f, open ? 1.5f : .6f);
    }

    /** Down the one. */
    private void down() {
        Inside.says(me, "below");
        lid(hatch, true, .5f);
        me.drop();
        me.safe = me.away = true;
        below = 1;
        me.setPosition(me.posX, me.posY - 40, me.posZ);
    }

    /** And up the other, which has been rattling for a good second: whoever has heard it has turned round. */
    private void up() {
        double[] h = com.hoard.rpg.Garrison.HATCHES[hatch < 0 ? 1 : 1 - hatch];
        double x = cx + h[0], z = cz + h[1];
        me.setPosition(x, Ways.floor(me.worldObj, x, cy + .9, z, 2), z);
        me.safe = me.away = false;
        below = 0;
        hatch = -1;
    }

    private boolean under() {
        if (below == 0) return false;
        below++;
        me.motionX = me.motionY = me.motionZ = 0;
        if (below == 14 || below == 21 || below == 28) lid(1 - hatch, false, 1);
        if (below < 38) return true;
        lid(1 - hatch, true, .7f);
        up();
        if (target != null) me.rotationYaw = me.yawTo(target.posX, target.posZ);
        dug = me.ticksExisted + 320;
        rest = 9;
        next = "gut";
        return true;
    }

    private double handX(double out) {
        double a = Math.toRadians(me.rotationYaw);
        return me.posX - Math.sin(a) * .7 - Math.cos(a) * out;
    }

    private double handZ(double out) {
        double a = Math.toRadians(me.rotationYaw);
        return me.posZ + Math.cos(a) * .7 - Math.sin(a) * out;
    }

    /** Whoever he has left, on whatever there is to stand on round about: four at the most. */
    private void friends() {
        List<double[]> at = new ArrayList<double[]>();
        for (int i = 1; i <= 4; i++) {
            Places.Place p = Hoard.places().one("sorrel bow " + i);
            if (p != null && Legs.sq(p.x - cx, p.z - cz) < 30 * 30) at.add(new double[]{p.x, p.y, p.z});
        }
        for (int i = 0; at.size() < 4 && i < 48; i++) {
            double a = (i * 5 % 48) * Math.PI / 24, d = 9 + i % 6 * 1.8, x = Math.floor(cx + Math.cos(a) * d) + .5, z = Math.floor(cz + Math.sin(a) * d) + .5, y = Ways.floor(me.worldObj, x, cy + 7, z, 6);
            if (y < cy + 2.4 || y > cy + 8 || !Ways.solid(me.worldObj, x, y - .1, z) || Ways.solid(me.worldObj, x, y + .8, z) || Ways.solid(me.worldObj, x, y + 1.8, z) || !Ways.sees(me.worldObj, x, y + 1.6, z, cx, cy + 1.2, cz)) continue;
            boolean free = true;
            for (double[] o : at) free &= Legs.sq(o[0] - x, o[2] - z) > 36;
            if (free) at.add(new double[]{x, y, z});
        }
        Collections.shuffle(at, r);
        int many = Math.min(at.size(), 2 + Math.min(2, me.friends()));
        for (double[] p : at) {
            if (many-- <= 0) break;
            EntityFoe f = new EntityFoe(me.worldObj);
            f.setLocationAndAngles(p[0], p[1], p[2], me.yawTo(p[0], p[2]) + 180, 0);
            f.become(Foe.known("leaving bowman") ? "leaving bowman" : "bones archer");
            f.mind = new Lad(f, this);
            f.home(p[0], p[1], p[2], f.rotationYaw);
            f.forceSpawn = true;
            me.worldObj.spawnEntityInWorld(f);
            lads.add(f);
        }
    }

    private int bare;

    /** One of them at a time, and never when it might be him: whoever stays close to the captain is safe from his friends. */
    private void arrows() {
        if (act != 2 || lads.isEmpty() || --arrow > 0 || target == null) return;
        arrow = 12;
        if (gone("strings")) {
            // Four of them, up there, with a stick each.
            if (!lads.get(0).peace) Inside.says(lads.get(0), "loose");
            for (EntityFoe f : lads) f.peace = true;
            arrow = 44;
            if (++bare > 1) {
                Inside.says(me, "nobow");
                gapes = 50;
                arrow = 999999;
            }
            return;
        }
        if (me.acting() && me.getDistanceToEntity(target) < 4 || me.getDistanceToEntity(target) < 2.6) return;
        EntityFoe best = null;
        for (EntityFoe f : lads) if (!f.isDead && f.dying < 0 && !f.acting() && !f.isBroken() && !f.flinching() && f.mind.canSee(target) && (best == null || r.nextInt(3) == 0)) best = f;
        if (best == null) return;
        best.mind.target = target;
        best.begin(best.kind.move("shoot"));
        arrow = 46 + r.nextInt(30) - 6 * lads.size();
    }

    /** Somebody up there with a bow, who does what the captain's whistle says and nothing else. */
    private static final class Lad extends Mind {
        private final Sorrel captain;

        Lad(EntityFoe me, Sorrel captain) {
            super(me);
            this.captain = captain;
            at = At.FIGHT;
            me.aware = true;
        }

        @Override
        void tick() {
            since++;
            me.legs.stop();
            if (captain.me.isDead) me.setDead();
            target = captain.target;
            me.aware = !me.peace;
            if (target == null || me.acting()) return;
            me.turn(me.yawTo(target.posX, target.posZ), 200);
            double d = me.getDistanceToEntity(target);
            me.lookPitch = (float) Math.toDegrees(Math.atan2(me.posY - target.posY, Math.max(1, d)));
        }

        @Override
        void hurt(Blow b) {
        }

        @Override
        void struck(Blow b) {
        }

        @Override
        void finished(Foe.Move m, boolean goesOn) {
        }

        @Override
        void friendFell(EntityFoe f) {
        }
    }

    // ---- how he goes about it

    @Override
    void tick() {
        arrows();
        if (coat != null) lain++;
        if (under()) return;
        super.tick();
    }

    @Override
    boolean may(Foe.Move m) {
        if (m.act.equals("lantern")) return act == 1;
        if (m.act.equals("stick") || m.act.equals("shears")) return act >= 2 && (me.lost & IN_HAND) == 0;
        if (m.act.equals("toss")) return act >= 2 && (me.lost & KNIFE) != 0 && (me.lost & IN_HAND) == 0 && canSee(target);
        if (m.act.equals("gut") || m.act.equals("heel") || m.act.equals("sham")) return true;
        return !m.act.equals("sand") && !m.act.equals("coat") && !m.act.equals("boot") && !m.act.equals("shoulder");
    }

    @Override
    void fight(double gap, double side) {
        boolean behind = target instanceof EntityPlayerMP && Combat.isGuarding((EntityPlayerMP) target);
        hides = behind && gap < 4 ? hides + 1 : Math.max(0, hides - 2);
        face(me.kind.turn);
        // The coat catches arrows and a good deal else.
        me.guard = (me.lost & IN_HAND) != 0 && gap < 12 && gapes == 0;
        if (gapes > 0) {
            gapes--;
            me.legs.stop();
            return;
        }
        if (reaches && !me.acting()) {
            me.legs.stop();
            me.begin("pick");
            return;
        }
        if (gap < 3 && about(gap, side)) return;
        if ((act >= 2 || act == 1 && gone("hatch")) && hatch < 0 && shut == 0 && !reaches && next == null && me.ticksExisted >= dug && (gone("hatch") || gap > 2.6 && (me.lost & IN_HAND) == 0)) {
            double[] a = com.hoard.rpg.Garrison.HATCHES[0], b = com.hoard.rpg.Garrison.HATCHES[1];
            // To whichever is nearer, but for the one that will not open: that one he has to find out about.
            hatch = gone("hatch") || Legs.sq(cx + a[0] - me.posX, cz + a[1] - me.posZ) < Legs.sq(cx + b[0] - me.posX, cz + b[1] - me.posZ) ? 0 : 1;
            going = 0;
        }
        if (hatch >= 0) {
            double hx = cx + com.hoard.rpg.Garrison.HATCHES[hatch][0], hz = cz + com.hoard.rpg.Garrison.HATCHES[hatch][1];
            if (++going > 90) {
                hatch = -1;
                dug = me.ticksExisted + 160;
            } else if (Legs.sq(hx - me.posX, hz - me.posZ) < 1.3 * 1.3) {
                me.legs.stop();
                going = 0;
                me.begin("pick");
                return;
            } else {
                goes(hx, hz, me.kind.run, .8);
                return;
            }
        }
        if (coat != null && lain > 110 && (me.lost & IN_HAND) == 0 && me.acting() == false && (gap > 2.6 || Legs.sq(coat[0] - me.posX, coat[2] - me.posZ) < 4)) {
            if (Legs.sq(coat[0] - me.posX, coat[2] - me.posZ) < 1.2 * 1.2) {
                me.legs.stop();
                me.begin("pick");
            } else goes(coat[0], coat[2], me.kind.run * .9, .8);
            return;
        }
        if (next != null && rest <= 0) {
            Foe.Move m = me.kind.move(next);
            if (gap <= m.to) {
                next = null;
                does(m.act);
                return;
            }
            if (since % 40 == 0) next = null;
            steps(me.kind.run, 0);
            return;
        }
        // Whoever has been at his sand is to see what it was good for, and not to wait for it.
        if (!wet && ready("sand") && gap < 4.4 && Math.abs(side) < 45 && canSee(target) && gone("sand") && does("sand")) return;
        if (rest > 0 || Math.abs(side) > 45) {
            moves(gap);
            return;
        }
        if (hides > 22 && gap < 2.8) {
            String s = act > 1 && ready("shoulder") && r.nextBoolean() ? "shoulder" : "boot";
            if (ready(s) && does(s)) {
                hides = 0;
                return;
            }
        }
        if ((me.lost & IN_HAND) != 0 && ready("coat") && gap > (spare ? .9 : 1.8) && gap < 7.5 && canSee(target) && does("coat")) return;
        if (ready("sand") && gap > .8 && gap < 4.4 && canSee(target) && does("sand")) return;
        Foe.Move m = any(gap);
        if (m != null) does(m.act);
        else moves(gap);
    }

    /** Never twice at the same place, and never straight at anybody who is looking. */
    private void moves(double gap) {
        if (--wayFor < 0) {
            wayFor = 24 + r.nextInt(46);
            if (r.nextInt(3) > 0) way = -way;
        }
        double stand = me.kind.stand, on = gap > stand + 3 ? me.kind.run : gap > stand + .5 ? 2.4 : gap < stand - .8 ? -2.2 : 0;
        steps(on, way * (gap > stand + 3 ? .8 : 1.9 + .35 * act));
    }

    @Override
    void strikes(Foe.Move m) {
        if (m.act.equals("sham")) return;
        if (m.act.equals("toss")) {
            if (target != null) Shots.loose(me, "knife", handX(-.3), me.posY + 1.6, handZ(-.3), target, me.blow(m, 1), .6);
            Foes.noise(me.worldObj, "swing.light", me.posX, me.posY + 1.5, me.posZ, 1.3f, 1.4f);
            me.lost &= ~KNIFE;
        } else if (m.act.equals("sand")) {
            wet = gone("sand");
            sand(m);
        }
        else if (m.act.equals("coat")) {
            me.lost &= ~IN_HAND;
            if (target != null) Shots.loose(me, "coat", handX(-.4), me.posY + 1.5, handZ(-.4), target, me.blow(m, 1), .5);
            Foes.noise(me.worldObj, "swing.heavy", me.posX, me.posY + 1.2, me.posZ, 1.4f, 1.3f);
            next = r.nextBoolean() ? "gut" : "shears";
        } else {
            super.strikes(m);
            if (m.act.equals("lantern")) {
                double a = Math.toRadians(me.rotationYaw);
                Shots.fire(me, me.posX - Math.sin(a) * 2, Ways.floor(me.worldObj, me.posX - Math.sin(a) * 2, me.posY + 1, me.posZ + Math.cos(a) * 2, 2), me.posZ + Math.cos(a) * 2, .9, 3, 4);
            }
        }
    }

    /** What lay on the floor is in the air, in front of his foot, five blocks far and no wider than a door. */
    private void sand(Foe.Move m) {
        double a = Math.toRadians(me.rotationYaw);
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("x", me.posX - Math.sin(a) * .9);
        t.setDouble("y", me.posY);
        t.setDouble("z", me.posZ + Math.cos(a) * .9);
        t.setDouble("wx", -Math.sin(a));
        t.setDouble("wz", Math.cos(a));
        t.setBoolean("wet", wet);
        Foes.tell(me, "sand", t);
        if (wet) {
            Inside.says(me, "clod");
            gapes = 50;
            rest("sand", 9999);
            return;
        }
        for (EntityPlayer p : me.worldObj.playerEntities) {
            double dx = p.posX - me.posX, dz = p.posZ - me.posZ, d = Math.sqrt(dx * dx + dz * dz);
            if (!(p instanceof EntityPlayerMP) || d > 5.4 || Math.abs(p.posY - me.posY) > 1.6 || me.facing(dx, dz) < .82 || !Ways.blow(me.worldObj, me.posX, me.posY + 1, me.posZ, p.posX, p.posY + 1.4, p.posZ)) continue;
            Blow b = me.blow(m, 1);
            b.way = new Vec3(dx / Math.max(.1, d), 0, dz / Math.max(.1, d));
            b.at = new Vec3(p.posX, p.posY + 1.5, p.posZ);
            if (Combat.strike((EntityPlayerMP) p, b) == Blow.Outcome.HURT) blind((EntityPlayerMP) p, "sand", 2.4f);
        }
        rest = 6;
        if (r.nextInt(3) > 0) next = "gut";
    }

    static void blind(EntityPlayerMP p, String how, float seconds) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("how", how);
        t.setFloat("for", seconds);
        com.hoard.game.net.Wire.to(p, "blind", t);
    }

    @Override
    void landed(Blow.Outcome o, Blow b, EntityPlayerMP p) {
        if (b.by.equals("sorrel coat") && o == Blow.Outcome.HURT) blind(p, "coat", 1.5f);
    }

    @Override
    void dropped(String kind, double x, double y, double z) {
        if (kind.equals("lantern")) Shots.fire(me, x, Ways.floor(me.worldObj, x, y + .3, z, 4), z, 2.1, 34, 5);
        if (!kind.equals("coat") || act != 3) return;
        // Against the wall it slides down; in any case he can get at it.
        double l = Math.max(.1, Math.sqrt(Legs.sq(x - cx, z - cz))), k = Math.min(1, (far - 1) / l);
        x = cx + (x - cx) * k;
        z = cz + (z - cz) * k;
        coat = new double[]{x, Ways.floor(me.worldObj, x, Math.max(y, cy) + .4, z, 4), z};
        lain = 0;
        Shots.lay(me, "coat down", coat[0], coat[1] + .1, coat[2]);
        rest("coat", 4);
        if (spare) {
            spare = false;
            reaches = true;
            next = null;
        }
    }

    @Override
    void finished(Foe.Move m, boolean goesOn) {
        super.finished(m, goesOn);
        if (m != null && m.act.equals("sham") && !goesOn) {
            next = "gut";
            rest = 0;
        }
        // There is another in his sleeve.
        if (act >= 2) me.lost |= KNIFE;
        if (m != null && (m.act.equals("sand") || m.act.equals("coat"))) rest = 5;
    }
}
