package com.hoard.game.foe;

import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Foe;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * She fights as something her size would: with her front end if we are there, with her tail if we are not, and by coming through us if we
 * stand off. In the second act she pulls trees up and the ground does what she says. In the third there are no more pauses.
 */
final class Hawthorn extends Wyrm {
    /** 0 not charging, 1 drawing back for it, 2 on her way. */
    private int charge, chargeFor, charges;
    private double closest;
    private boolean threw;
    private int sprouted, circling = 1, circleFor, boughs;

    Hawthorn(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    @Override
    double dies() {
        return 8.6;
    }

    @Override
    void turned(int act) {
        charge = 0;
        // Old Sorrow has been holding on to those for eleven years.
        boughs = act == 2 ? 5 : 8;
        rest("roots", 3);
    }

    @Override
    void lostPart(String name) {
        charge = 0;
        rest("charge", 6);
    }

    @Override
    void brokenUp() {
        super.brokenUp();
        charge = 0;
    }

    private void bough(double within, double wait) {
        double[] p = about(target.posX, target.posZ, within);
        Shots.erupt(me, "bough", p[0], p[1], p[2], wait, 2.1, me.blow(BOUGH, 1));
    }

    private static final Foe.Move BOUGH = new Foe.Move("bough", 24, 40, 5).red(), THORN = new Foe.Move("thorn", 20, 30, 4).red();

    @Override
    void fight(double d, double side) {
        if (boughs > 0 && me.ticksExisted % 9 == 0) {
            boughs--;
            bough(6, 1.5);
        } else if (act >= 2 && me.ticksExisted % (act == 2 ? 170 : 110) == 0) bough(3, 1.4);
        if (charge > 0) {
            charging(d, side);
            return;
        }
        if (rest > 0) {
            rest--;
            // Between blows she walks round us, looking for the soft side.
            if (--circleFor < 0) {
                circleFor = 40 + r.nextInt(60);
                circling = r.nextBoolean() ? 1 : -1;
            }
            me.turn(me.yawTo(target.posX, target.posZ) + (d < 13 && d > 6 ? 35 * circling : 0), 95);
            wants = d > 13 ? 4.5 : d < 5 ? -2 : 2;
            return;
        }
        boolean antlers = (me.lost & 3) != 3;
        double front = Math.abs(side);
        if (teased() && ready("tease")) {
            // From out there you may throw things at her. She can do that too.
            rest("tease", 2.5);
            does("uproot");
            return;
        }
        if (front > 115 && d < 10 && ready("tail")) {
            does("tail");
            return;
        }
        if (d < 8 && ready("stomp") && r.nextInt(act == 3 ? 3 : 5) == 0) {
            does("stomp");
            return;
        }
        if (act >= 2 && d > 9 && front < 60 && ready("roots") && r.nextInt(3) == 0) {
            sprouted = 0;
            does("roots");
            return;
        }
        if (act >= 2 && d > 10 && front < 50 && ready("uproot") && r.nextInt(2) == 0) {
            threw = false;
            does("uproot");
            return;
        }
        if (act >= 2 && d > 4.5 && d < 11 && front < 35 && ready("breath") && r.nextInt(3) == 0) {
            does("breath");
            return;
        }
        if (d > 11 && front < 30 && ready("charge") && antlers) {
            charge = 1;
            chargeFor = 0;
            charges = act == 3 ? 2 : 1;
            Foes.tell(me, "glint", null);
            me.sound("breath", 1.25f);
            return;
        }
        if (d < 7.5 && front > 18 && front < 100) {
            does(side < 0 ? "clawL" : "clawR");
            return;
        }
        if (d > 3.5 && d < 10 && front < 22) {
            does(r.nextInt(4) == 0 && d < 7 ? r.nextBoolean() ? "clawL" : "clawR" : "bite");
            return;
        }
        if (d <= 3.5 && ready("stomp")) {
            // Somebody is standing under her.
            does("stomp");
            return;
        }
        face(front > 70 ? 1.5 : d > 16 ? 9 : d > 9 ? 5 : d < 4 ? -3 : 1.5, 130);
    }

    private void charging(double d, double side) {
        chargeFor++;
        if (charge == 1) {
            // Down goes the head, and back she goes a step or two. This is the moment to look for a tree to stand in front of.
            me.turn(me.yawTo(target.posX, target.posZ), 140);
            wants = -2.4;
            if (chargeFor > 19) {
                charge = 2;
                chargeFor = 0;
                closest = 99;
                me.sound("roar", 1.25f);
            }
            return;
        }
        if (Math.abs(side) < 60) me.turn(me.yawTo(target.posX, target.posZ), 38);
        wants = 14.5;
        closest = Math.min(closest, d);
        if (d < 9.2 && Math.abs(side) < 34) {
            does("gore");
            return;
        }
        if (blocked && going > 6) {
            // Into a tree, head first.
            going = wants = 0;
            charge = 0;
            rest("charge", 9);
            me.poise -= me.kind.poise * .4f;
            Foes.noise(me.worldObj, "hit.wood.heavy", me.posX, me.posY + 3, me.posZ, 2.5f, .7f);
            me.sound("hurt", .85f);
            boughs = 3;
            if (me.poise <= 0) me.shatter();
            else me.begin("reel");
            return;
        }
        if (d > closest + 3.5 || chargeFor > 60) {
            // Past us. She skids round, and is wide open while she does.
            again();
            me.begin("skid");
        }
    }

    private void again() {
        if (--charges > 0) {
            charge = 1;
            chargeFor = 6;
        } else {
            charge = 0;
            rest("charge", act == 3 ? 5 : 8);
            rest = 12;
        }
    }

    @Override
    float toward(Foe.Move m) {
        return m.act.equals("clawL") ? -25 : m.act.equals("clawR") ? 25 : 0;
    }

    /** Her tail comes round behind her, from her left to her right. Whoever is off the ground as it goes by never knew it was there. */
    private void tail(float t) {
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || p.isSpectator() || !p.isEntityAlive()) continue;
            double d = Math.sqrt(Legs.sq(p.posX - me.posX, p.posZ - me.posZ)), side = MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw);
            if (d > 10.5 || Math.abs(side) < 80) continue;
            double when = 1 + .34 * (side < 0 ? (-side - 80) / 200 : .5 + (180 - side) / 200);
            if (t < when || t - .05 >= when || p.posY - ground(p.posX, p.posZ) > .45) continue;
            Blow b = me.blow(me.kind.move("tail"), 1);
            double a = Math.toRadians(me.yawTo(p.posX, p.posZ));
            // The way it was going, and away from her.
            b.way = new Vec3(-Math.cos(a) * .8 - Math.sin(a) * .6, 0, -Math.sin(a) * .8 + Math.cos(a) * .6).normalize();
            b.at = new Vec3(p.posX, p.posY + .8, p.posZ);
            Combat.strike((EntityPlayerMP) p, b);
        }
    }

    @Override
    void during(String a, float t) {
        if (a.equals("tail")) tail(t);
        if (a.equals("gore")) {
            wants = t < .5 ? 11 : 0;
            if (t > .5 && charge > 0) again();
        } else if (a.equals("skid")) wants = t < .5 ? 5 : 0;
        else if (a.equals("bite") || a.startsWith("claw")) wants = t < me.act.strike ? 1.8 : 0;
        else wants = 0;
        if (a.equals("uproot") && t >= 1.62 && !threw) {
            threw = true;
            double yaw = Math.toRadians(me.rotationYaw);
            Shots.loose(me, "tree", me.posX - Math.sin(yaw) * 5, me.posY + 4.6, me.posZ + Math.cos(yaw) * 5, target, me.blow(me.kind.move("uproot"), 1), .7);
        }
        if (a.equals("uproot") && t < 1) threw = false;
        if (a.equals("breath")) {
            me.turn(me.yawTo(target.posX, target.posZ), 22);
            if (t > 1.1 && t < 2.65 && me.ticksExisted % 5 == 0) sweep(me.kind.move("breath"), 1, 12, MathHelper.clamp_double(-26 + (t - 1.1) / 1.5 * 54, -26, 28), 15);
        }
        if (a.equals("roots") && t > 1.1 && t < 2.7) {
            int due = (int) ((t - 1.1) / (act == 3 ? .26 : .36));
            while (sprouted <= due) {
                sprouted++;
                // Where we are going to be if we just keep running the same way.
                double lead = .55 + r.nextDouble() * .4, x = target.posX + Shots.goingX(target) * lead, z = target.posZ + Shots.goingZ(target) * lead;
                double[] p = sprouted % 3 == 0 ? about(target.posX, target.posZ, 4) : open(x, z) ? new double[]{x, ground(x, z), z} : about(target.posX, target.posZ, 1);
                Shots.erupt(me, "thorn", p[0], p[1], p[2], .8, 1.35, me.blow(THORN, 1));
            }
        }
        if (a.equals("roots") && t < 1) sprouted = 0;
        if (a.equals("roar") && act == 3 && t > .95 && t < 1.02) Shots.ring(me, me.posX, me.posY, me.posZ, 11, me.blow(me.kind.move("stomp"), .5f));
    }

    @Override
    void finished(Foe.Move m) {
        super.finished(m);
        if (m == null || target == null) return;
        double d = Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ)), side = MathHelper.wrapAngleTo180_float(me.yawTo(target.posX, target.posZ) - me.rotationYaw);
        // One paw and then the other, and in the end her teeth.
        if (m.act.startsWith("claw") && d < 8 && r.nextInt(4) < act) {
            rest = 0;
            if (Math.abs(side) < 80) does(r.nextInt(3) == 0 ? "bite" : m.act.equals("clawL") ? "clawR" : "clawL");
        } else if (m.act.equals("bite") && act >= 2 && d < 7 && r.nextInt(3) == 0) {
            rest = 0;
            does(side < 0 ? "clawL" : "clawR");
        } else if (m.act.equals("uproot") && act == 3 && r.nextBoolean()) {
            rest = 0;
            does("uproot");
        }
    }
}
