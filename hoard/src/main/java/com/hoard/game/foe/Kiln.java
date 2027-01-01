package com.hoard.game.foe;

import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Rise;
import com.hoard.rpg.Rush;
import com.hoard.rpg.Sweep;
import com.hoard.rpg.Tables;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;

/**
 * Armour over a furnace. Cold, there is no getting through him; he has to be let grow hot, when his plates go soft, and somebody has to be
 * standing near enough to make use of it. When he can hold no more he lets it all go at once, and that is where not to be. Cold on hot slag
 * cracks it, and cold on him while he is holding his breath chokes him. So does a wall, if he can be got to roll into one.
 */
final class Kiln extends Wyrm {
    /** 0 cold iron, 1 about to burst. */
    private float heat = .1f;
    private int spat, clanged, rolls;
    /** Until when his plates are brittle, and how long he has put up with somebody under his chest. */
    private int brittle, bears, bore;
    private boolean vented, hitUs;

    Kiln(EntityFoe me, double x, double y, double z, double far) {
        super(me, x, y, z, far);
    }

    @Override
    double dies() {
        return 7.4;
    }

    @Override
    double stands() {
        return 12;
    }

    @Override
    void calm() {
        heat = .1f;
        brittle = 0;
        super.calm();
    }

    @Override
    void struck(Blow b) {
        boolean cracks = Tables.cracks(b.prime == Blow.Prime.CHILLED, heat), whole = me.ticksExisted >= brittle;
        if (b.part.startsWith("plate")) {
            // Hot, it comes away like wax. Cracked, like glass. Cold, it rings, and so does our arm.
            b.harm *= Tables.plate(heat, cracks || !whole);
            b.poise *= heat > .5f || !whole ? 1.5f : .5f;
        } else if (b.part.equals("body") || b.part.equals("waist") || b.part.equals("hips")) b.harm *= heat > .5f || !whole ? 1.25f : .6f;
        if (cracks) {
            // Anybody who has worked iron could have told us what happens next.
            b.poise += Tables.CRACK;
            heat -= Tables.COOLS;
            brittle = me.ticksExisted + Tables.BRITTLE;
            shows(me, whole ? "chilled" : "steam", me.posX, me.posY + 2.4, me.posZ);
        }
        super.struck(b);
        if (!cracks || me.act == null || !me.act.name.equals("vent") || vented) return;
        // All of it was on its way up, and now it has nowhere to go.
        heat = Math.min(heat, .4f);
        rest("vent", 10);
        me.drop();
        me.begin("reel");
        shows(me, "steam", me.posX, me.posY + 1, me.posZ);
    }

    /** Hot, he does not feel at once who is in under his chest, and that is where the door of the furnace is. Two blows' worth. */
    @Override
    boolean getsClear() {
        if (heat > .5f) {
            // One of his blows lasts longer than three seconds, and this is not asked while it does.
            if (me.ticksExisted - bore > 90) bears = 0;
            bore = me.ticksExisted;
            if (++bears < 26) return false;
            bears = 0;
        }
        return super.getsClear();
    }

    /** What everybody near is shown when something of a dragon's gives way: one of the pictures that spells make. */
    static void shows(EntityFoe me, String what, double x, double y, double z) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", what);
        t.setInteger("on", me.getEntityId());
        t.setDouble("ax", x);
        t.setDouble("ay", y);
        t.setDouble("az", z);
        Wire.toAll((WorldServer) me.worldObj, "off", t);
    }

    /** Its own weight tells against its guard, by this part of it, as fairly as a blow would: not while it holds firm, and less the more of us there are. */
    static void jolt(EntityFoe me, float part) {
        Blow b = new Blow(null, 0, me.kind.poise * part, 0);
        b.by = "weight";
        me.take(b);
    }

    /** He grows hotter all the time somebody is there, whatever he is doing, except while he lets it all go or lies there. */
    @Override
    void tick() {
        super.tick();
        if (act <= 0 || target == null || me.isBroken() || me.act != null && me.act.name.equals("vent")) return;
        heat = Math.min(1, heat + (act == 1 ? .0008f : .0013f));
        me.extra = heat;
    }

    @Override
    void turned(int act) {
        heat = Math.max(heat, .55f);
        rest("drum", 0);
        rest("vent", 6);
    }

    @Override
    void fight(double d, double side) {
        // From the second act on the channels in the floor run again, and he is not careful where he treads them out.
        if (act >= 2 && me.ticksExisted % (act == 2 ? 90 : 55) == 0) floods();
        if (prowls(d, 11, 14, 2.1)) return;
        double front = Math.abs(side);
        if (heat > .97f && ready("vent")) {
            vented = false;
            does("vent");
            return;
        }
        if (heat < .6f && ready("drum") && (d > 9 || act > 1)) {
            clanged = 0;
            does("drum");
            return;
        }
        if (front > 115 && d < 9.5 && ready("tail")) {
            does("tail");
            return;
        }
        if (act >= 2 && d > Rush.ROLL.from && front < 25 && ready("roll")) {
            rolls = act - 1;
            hitUs = false;
            does("roll");
            return;
        }
        if (d > Rush.SLIDE.from && front < 25 && ready("slide") && (bored() || act == 1 && !ready("run") || r.nextInt(3) == 0)) {
            hitUs = false;
            does("slide");
            return;
        }
        if ((d > 14 || teased()) && front < 25 && ready("spit") && r.nextInt(2) == 0) {
            spat = 0;
            does("spit");
            return;
        }
        if (front < 40 && ready("run") && ready(act >= 2 ? "roll" : "slide") && r.nextInt(4) == 0 && takesRun(d, Rush.ROLL.from)) return;
        if (d > 6 && d < 15 && front < 30 && heat > .35f && ready("breath") && r.nextInt(4) == 0) {
            does("breath");
            return;
        }
        if (d < 10 && ready("stamp") && r.nextInt(3) == 0) {
            does("stamp");
            return;
        }
        if (d < 15 && front < 45) {
            does(ready("hammer") && r.nextInt(2) == 0 ? "hammer" : "bite");
            return;
        }
        face(front > 60 ? 0 : d > 14 ? 5.5 : d < 10 ? -4 : 0, 125);
    }

    /** One of the channels near us fills to the brim, and over. */
    private void floods() {
        Places p = Hoard.places();
        Places.Place best = null;
        double near = 1e9;
        for (int i = 1; i <= 28; i++) {
            Places.Place c = p.one("channel " + i);
            if (c == null) continue;
            double k = Legs.sq(c.x - target.posX, c.z - target.posZ) * (.4 + r.nextDouble());
            if (k < near) {
                near = k;
                best = c;
            }
        }
        if (best != null) Shots.erupt(me, "vent", best.x, ground(best.x, best.z), best.z, 1.3, Rise.VENT.wide, me.blow(FLOOD, 1));
        else under("vent", 4, 0, 1.3, Rise.VENT.wide, FLOOD);
    }

    private static final Foe.Move FLOOD = new Foe.Move("flood", 26, 40, 6).red();

    @Override
    void during(String a, float t) {
        wants = 0;
        me.extra = heat;
        if (a.equals("tail")) tail(t, .85, .34, 8.6);
        else if (me.move != null && me.move.keeps > 0) comesIn(me.move, t);
        else if (a.equals("breath")) {
            me.turn(me.yawTo(target.posX, target.posZ), (float) Sweep.KILN.turn(t));
            if (Sweep.KILN.burns(t) && me.ticksExisted % 5 == 0) sweep(me.kind.move("breath"), 1, Sweep.KILN.far, Sweep.KILN.at(t), Sweep.KILN.half);
        } else if (a.equals("roll")) {
            if (t > 1 && t < 3.2) {
                wants = going = Rush.ROLL.pace(t);
                if (Rush.ROLL.turn(t) > 0) me.turn(me.yawTo(target.posX, target.posZ), (float) Rush.ROLL.turn(t));
                if (!hitUs) hitUs = runsInto(me.kind.move("roll"), .6, 2.9);
                if (blocked) {
                    // Into the wall, and it is the wall that wins.
                    Foes.noise(me.worldObj, "hit.stone.heavy", me.posX, me.posY + 2, me.posZ, 3, .6f);
                    going = 0;
                    rest("roll", 9);
                    me.drop();
                    jolt(me, .3f);
                    if (!me.isBroken()) me.begin("reel");
                    for (int i = 0; i < act; i++) under("vent", 5, 0, Rise.VENT.wait + i * .3, Rise.VENT.wide, FLOOD);
                }
            }
        } else if (a.equals("slide")) {
            if (t > .9 && t < 2.3) {
                wants = Rush.SLIDE.pace(t);
                if (!hitUs) hitUs = runsInto(me.kind.move("slide"), 2.4, 2.8);
            }
        } else if (a.equals("spit")) {
            int due = t < .95 ? 0 : act;
            while (spat < due) {
                double y = Math.toRadians(me.rotationYaw);
                Shots.loose(me, "slag", me.posX - Math.sin(y) * 4, me.posY + 3, me.posZ + Math.cos(y) * 4, target, me.blow(me.kind.move("spit"), 1), spat * .6);
                spat++;
            }
        } else if (a.equals("vent") && t >= 1.7 && !vented) {
            vented = true;
            sweep(me.kind.move("vent"), 1, 7.2, 0, 180);
            double y = me.posY;
            Shots.ring(me, me.posX, y, me.posZ, 16, me.blow(me.kind.move("vent"), .5f));
            heat = .15f;
        } else if (a.equals("drum")) {
            // Four strokes on his own chest, each hotter than the last, and the roof hears them too.
            double[] at = {.55, .8, 1.05, 1.3};
            if (clanged < 4 && t > at[clanged]) {
                clanged++;
                heat = Math.min(1, heat + .1f);
                if (act > 1 || clanged % 2 == 0) under("vent", 7, 0, 1.2, Rise.VENT.wide, FLOOD);
            }
        }
    }

    @Override
    void finished(Foe.Move m) {
        super.finished(m);
        if (m == null || target == null) return;
        if (m.act.equals("roll") && --rolls > 0) {
            hitUs = false;
            does("roll");
        } else if ((m.act.equals("bite") || m.act.equals("stamp")) && r.nextInt(4) < act) {
            double d = Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ));
            if (d < 14) {
                rest = 0;
                does(m.act.equals("bite") ? "hammer" : "bite");
            }
        }
    }
}
