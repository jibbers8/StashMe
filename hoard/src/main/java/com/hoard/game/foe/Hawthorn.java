package com.hoard.game.foe;

import com.hoard.engine.land.Woods;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Rise;
import com.hoard.rpg.Rush;
import com.hoard.rpg.Sweep;

import net.minecraft.util.MathHelper;

/**
 * She fights as something her size would: with her front end if we are there, with her tail if we are not, and by coming through us if we
 * stand off. In the second act she pulls trees up and the ground does what she says. In the third there are no more pauses.
 */
final class Hawthorn extends Wyrm {
    /** 0 not charging, 1 drawing back for it, 2 on her way. */
    private int charge, chargeFor, charges;
    /** Ticks she may still go back for a second charge: it is none without a run at it. */
    private int backs;
    private double closest;
    private boolean threw;
    private int sprouted, boughs;

    Hawthorn(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    @Override
    double dies() {
        return 10.8;
    }

    @Override
    boolean busy() {
        return charge > 0;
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
        Shots.erupt(me, "bough", p[0], p[1], p[2], wait, Rise.BOUGH.wide, me.blow(BOUGH, 1));
    }

    private static final Foe.Move BOUGH = new Foe.Move("bough", 24, 40, 5).red(), THORN = new Foe.Move("thorn", 20, 30, 4).red();

    /** Old Sorrow is hollow at the foot, and there is room in there for one of us, but not for her head. */
    private boolean indoors() {
        return Legs.sq(target.posX - Woods.SORROW_X - .5, target.posZ - Woods.SORROW_Z + .5) < 8 * 8;
    }

    @Override
    void fight(double d, double side) {
        if (boughs > 0 && me.ticksExisted % 9 == 0) {
            boughs--;
            bough(6, 1.5);
        } else if (act >= 2 && me.ticksExisted % (act == 2 ? 170 : 110) == 0) bough(3, Rise.BOUGH.wait);
        if (charge > 0) {
            charging(d, side);
            return;
        }
        if (indoors()) {
            // She stands off and does not put her nose in. But it is an oak, and it has roots, and they are hers.
            if (d > 15 && Math.abs(side) < 60 && ready("dig")) {
                rest("dig", 3.5);
                sprouted = 0;
                does("roots");
            } else face(d < 18 ? -5 : d > 24 ? 4 : 0, 150);
            return;
        }
        if (prowls(d, 12, 15, 2.6)) return;
        boolean antlers = (me.lost & 3) != 3;
        double front = Math.abs(side);
        if (teased() && ready("tease")) {
            // From out there you may throw things at her. She can do that too.
            rest("tease", 2.5);
            does("uproot");
            return;
        }
        if (front > 115 && d < 10.5 && ready("tail")) {
            does("tail");
            return;
        }
        if (d < 13 && ready("stomp") && r.nextInt(act == 3 ? 4 : 6) == 0) {
            does("stomp");
            return;
        }
        if ((act >= 2 || bored()) && d > 11 && front < 60 && ready("roots") && r.nextInt(3) == 0) {
            sprouted = 0;
            does("roots");
            return;
        }
        if ((act >= 2 || bored()) && d > 13 && front < 50 && ready("uproot") && r.nextInt(2) == 0) {
            threw = false;
            does("uproot");
            return;
        }
        if (act >= 2 && d > 7 && d < 15 && front < 35 && ready("breath") && r.nextInt(3) == 0) {
            does("breath");
            return;
        }
        if (d > Rush.CHARGE.from && front < 30 && ready("charge") && antlers) {
            charge = 1;
            chargeFor = backs = 0;
            charges = act == 3 ? 2 : 1;
            Foes.tell(me, "glint", null);
            me.sound("breath", 1.25f);
            return;
        }
        if (front < 40 && antlers && ready("run") && ready("charge") && r.nextInt(4) == 0 && takesRun(d, Rush.CHARGE.from)) return;
        if (d < 14 && front > 16 && front < 100) {
            does(side < 0 ? "clawL" : "clawR");
            return;
        }
        if (d < 16.5 && front < 22) {
            does(r.nextInt(3) == 0 ? r.nextBoolean() ? "clawL" : "clawR" : "bite");
            return;
        }
        face(front > 70 ? 0 : d > 19 ? 9 : d > 15 ? 5 : d < 12 ? -6 : 0, 150);
    }

    private void charging(double d, double side) {
        chargeFor++;
        if (charge == 1) {
            // Down goes the head, and back she goes a step or two. This is the moment to look for a tree to stand in front of.
            // Then she has made up her mind where we are, and that is where she is going.
            if (Rush.CHARGE.turn(chargeFor / 20.) > 0) me.turn(me.yawTo(target.posX, target.posZ), (float) Rush.CHARGE.turn(chargeFor / 20.));
            wants = -2.4;
            if (backs > 0) {
                if (--backs > 0 && d < Rush.CHARGE.from - 3) {
                    chargeFor = 0;
                    wants = -8;
                    return;
                }
                if (d < Rush.CHARGE.from - 3) {
                    // No room for it behind her.
                    charge = 0;
                    rest("charge", 5);
                    return;
                }
                backs = 0;
            }
            if (chargeFor > 19) {
                charge = 2;
                chargeFor = 0;
                closest = 99;
                me.sound("roar", 1.25f);
            }
            return;
        }
        if (Math.abs(side) < 60 && chargeFor < Rush.CHARGE.turning * 20) me.turn(me.yawTo(target.posX, target.posZ), (float) Rush.CHARGE.turns);
        wants = Rush.CHARGE.top;
        closest = Math.min(closest, d);
        if (d < 11.4 && Math.abs(side) < 20) {
            does("gore");
            return;
        }
        if (blocked && going > 6) {
            // Into a tree, head first.
            going = wants = 0;
            charge = 0;
            rest("charge", 9);
            if (me.foot.gives()) me.poise -= me.kind.poise * .4f;
            Foes.noise(me.worldObj, "hit.wood.heavy", me.posX, me.posY + 3, me.posZ, 2.5f, .7f);
            me.sound("hurt", .85f);
            boughs = 3;
            if (me.foot.gives() && me.poise <= 0) me.shatter();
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
            chargeFor = 3;
            backs = 34;
        } else {
            charge = 0;
            rest("charge", act == 3 ? 5 : 8);
            rest = 12;
        }
    }

    @Override
    void during(String a, float t) {
        if (a.equals("tail")) tail(t, 1, .34, 10.5);
        if (a.equals("gore")) {
            wants = t < .5 ? 11 : 0;
            if (t > .5 && charge == 2) again();
        } else if (a.equals("skid")) wants = t < .5 ? 5 : 0;
        else if (me.move != null && me.move.keeps > 0) comesIn(me.move, t);
        else wants = 0;
        if (a.equals("uproot") && t >= 1.62 && !threw) {
            threw = true;
            double yaw = Math.toRadians(me.rotationYaw);
            Shots.loose(me, "tree", me.posX - Math.sin(yaw) * 5, me.posY + 4.6, me.posZ + Math.cos(yaw) * 5, target, me.blow(me.kind.move("uproot"), 1), .7);
        }
        if (a.equals("uproot") && t < 1) threw = false;
        if (a.equals("breath")) {
            me.turn(me.yawTo(target.posX, target.posZ), (float) Sweep.HAWTHORN.turn(t));
            if (Sweep.HAWTHORN.burns(t) && me.ticksExisted % 5 == 0) sweep(me.kind.move("breath"), 1, Sweep.HAWTHORN.far, Sweep.HAWTHORN.at(t), Sweep.HAWTHORN.half);
        }
        if (a.equals("roots") && t > 1.1 && t < 2.7) {
            int due = (int) ((t - 1.1) / (act == 3 ? .26 : .36));
            while (sprouted <= due) {
                sprouted++;
                // Where we are going to be if we just keep running the same way.
                double lead = .55 + r.nextDouble() * .4, x = target.posX + Shots.goingX(target) * lead, z = target.posZ + Shots.goingZ(target) * lead;
                double[] p = sprouted % 3 == 0 ? about(target.posX, target.posZ, 4) : open(x, z) ? new double[]{x, ground(x, z), z} : about(target.posX, target.posZ, 1);
                Shots.erupt(me, "thorn", p[0], p[1], p[2], Rise.THORN.wait, Rise.THORN.wide, me.blow(THORN, 1));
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
        if (m.act.startsWith("claw") && d < 14.5 && r.nextInt(4) < act) {
            rest = 0;
            if (Math.abs(side) < 80) does(r.nextInt(3) == 0 ? "bite" : m.act.equals("clawL") ? "clawR" : "clawL");
        } else if (m.act.equals("bite") && act >= 2 && d < 14 && r.nextInt(3) == 0) {
            rest = 0;
            does(side < 0 ? "clawL" : "clawR");
        } else if (m.act.equals("uproot") && act == 3 && r.nextBoolean()) {
            rest = 0;
            does("uproot");
        }
    }
}
