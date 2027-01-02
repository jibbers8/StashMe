package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Lash;
import com.hoard.rpg.Rise;
import com.hoard.rpg.Rush;
import com.hoard.rpg.Sweep;
import com.hoard.rpg.Tables;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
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
    /** Which of his chains he is at, and the tick in which one last went tight. */
    private int at = -1, tight;
    /** At what part of his health each of them gives. */
    private static final float[] GIVES = {.84f, .655f, .48f, .325f};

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
        at = -1;
        turning = 0;
        if (down > 0) return;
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
        if (down > 0) {
            lies();
            return;
        }
        super.tick();
        if (act <= 0 || target == null || me.isBroken() || me.act != null && me.act.name.equals("vent")) return;
        heat = Math.min(1, heat + (act == 1 ? .0008f : .0013f));
        me.extra = heat;
    }

    // ---- what he is made fast with

    /** He goes as far as the nearest of them lets him. Going hard, he is fetched up short by it, and that costs him more than it does the wall. */
    @Override
    void go() {
        double speed = Math.abs(going);
        if (climbing()) return;
        super.go();
        for (int i = 0; i < Bonds.MANY; i++) {
            if (!Bonds.holds(me.lost, i)) continue;
            double[] c = Bonds.at(i);
            double dx = me.posX - c[0], dz = me.posZ - c[2], d = Math.sqrt(dx * dx + dz * dz);
            if (d <= c[3]) continue;
            // Hauled back, not put back: he may have come up out of the fire further off than they are long.
            double to = Math.max(c[3], d - Math.max(.35, speed / 20));
            me.setPosition(c[0] + dx / d * to, me.posY, c[2] + dz / d * to);
            boolean rushes = me.act != null && (me.act.name.equals("roll") || me.act.name.equals("slide")) && speed > 5;
            if (me.ticksExisted - tight > (rushes ? 4 : 45)) tells("tight", i);
            tight = me.ticksExisted;
            if (!rushes) {
                blocked = true;
                continue;
            }
            // Head over heels at the end of it, and there he lies.
            going = wants = 0;
            rest(me.act.name, 8);
            rolls = 0;
            me.drop();
            jolt(me, .34f);
            if (!me.isBroken()) me.begin("reel");
            return;
        }
    }

    private void tells(String what, int chain) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("chain", chain);
        Foes.tell(me, what, t);
    }

    /** The one that is furthest behind him as he looks at us goes first: that is the way he wants to be. */
    private int next() {
        int best = -1;
        double most = -1;
        for (int i = 0; i < Bonds.MANY; i++) {
            double[] c = Bonds.at(i);
            double d = target == null ? i : Legs.sq(c[0] - target.posX, c[2] - target.posZ);
            if (!Bonds.holds(me.lost, i) || d < most) continue;
            most = d;
            best = i;
        }
        return best;
    }

    /** Whether it is time for another of them to go, and he sets about it. */
    private boolean wrenches() {
        int left = Bonds.left(me.lost);
        if (left == 0 || me.getHealth() > me.kind.health * GIVES[Bonds.MANY - left]) return false;
        at = next();
        double[] c = Bonds.at(at);
        float away = me.yawTo(c[0], c[2]) + 180;
        if (Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(away - me.rotationYaw)) > 50 && ++turning < 50) {
            me.turn(away, 120);
            wants = 2;
            return true;
        }
        turning = 0;
        me.begin("wrench");
        return true;
    }

    private int turning;
    /** Where he comes up. */
    private double[] mouth;

    /** Out of the furnace, now that there is nobody to keep him in it. */
    void climbs(Entity who, double x, double z) {
        act = 1;
        target = who;
        this.me.aware = true;
        mouth = new double[]{x, z};
        me.mood = Motion.STAND;
        me.rotationYaw = me.yawTo(cx, cz);
        me.setPosition(x, cy - 7, z);
        me.begin("climb");
        me.safe = true;
        heat = .5f;
        rest = 14;
    }

    private void climbing(float t) {
        double k = soft((t - 1.2) / 2.3), on = soft((t - 1.6) / 2.4), dx = cx - mouth[0], dz = cz - mouth[1], l = Math.max(1, Math.sqrt(dx * dx + dz * dz)), far = Math.min(20, l) * on;
        me.setPosition(mouth[0] + dx / l * far, cy - 7 + 7 * k, mouth[1] + dz / l * far);
        going = wants = 0;
        if (t > 4.25 && tight < me.ticksExisted - 20) {
            tight = me.ticksExisted;
            for (int i = 0; i < Bonds.MANY; i++) tells("tight", i);
        }
        if (t > 5) me.safe = false;
    }

    // ---- and how it ends

    /** Down, and how long for; then what has been said about him, and what is left to do. */
    private int down;
    private boolean loose, said, told;
    private int silent;

    /** Not before the one who had him down there is gone, unless he was dead before any of that; and not if he has been let go. */
    static boolean there(EntityPlayerMP p) {
        NBTTagCompound page = Lairs.page(p);
        com.hoard.rpg.story.Tale t = com.hoard.game.hero.Story.of(p).tale;
        return !page.getBoolean("kiln loose") && !t.flag("kiln.loose") && (page.getBoolean(com.hoard.rpg.Beaten.dead("kiln")) || Seats.felled(p, "hald"));
    }

    /** He goes down, and stays there, and somebody has to say which it is to be. */
    @Override
    boolean lastGasp(Blow b) {
        // What is to become of him has been settled, and no blow that comes too late may settle it otherwise: everybody is waiting for the end of it.
        if (down > 0) {
            me.setHealth(1);
            return true;
        }
        if (said || Lairs.dreaming(me) || !words(winner())) return super.lastGasp(b);
        lain();
        going = wants = 0;
        Shots.clear(me);
        com.hoard.game.fight.Downs.all(me.worldObj);
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP) {
            page((EntityPlayerMP) p).setBoolean(com.hoard.rpg.Beaten.beaten("kiln"), true);
            com.hoard.game.hero.Story.of((EntityPlayerMP) p).tale.raise("down.kiln");
        }
        me.begin("down");
        me.sound("hurt", .7f);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("how", "yields");
        t.setInteger("act", 4);
        Foes.tell(me, "lord", t);
        return true;
    }

    /** Whether there is anything to be said about him, or has not been yet. */
    static boolean words(EntityPlayerMP p) {
        com.hoard.rpg.story.People.Person who = com.hoard.rpg.story.People.of("lord.kiln");
        com.hoard.rpg.story.Tale t = p == null ? null : com.hoard.game.hero.Story.of(p).tale;
        return who != null && t != null && !t.flag("freed.kiln") && (!t.flag("down.kiln") || who.news(t) != null);
    }

    /** Whether he lies there, and nobody has said yet what is to become of him. */
    static boolean waits(EntityPlayerMP p) {
        return com.hoard.game.hero.Story.of(p).tale.flag("down.kiln") && words(p);
    }

    /** Down he is, or still is when we come back to him. */
    void lain() {
        me.setHealth(1);
        act = 3;
        down = 1;
        me.safe = true;
        me.aware = false;
        me.mood = Motion.STAND;
        for (int i = 0; i < Bonds.MANY; i++) me.lost = Bonds.gives(me.lost, i);
    }

    /** It has been said. What is left of it is for us to do: one blow, or two at the pins. */
    void settled(boolean loose) {
        if (down == 0 || said) return;
        said = told = true;
        this.loose = loose;
        due = loose ? 2 : 1;
        since = 0;
        // It is done while one looks on; whoever would not look can still do it himself.
        EntityPlayerMP p = winner();
        if (p == null) return;
        shown = true;
        com.hoard.game.Scenes.play(p, loose ? "kiln.pins" : "kiln.end", () -> {
            if (due > 0) strikes();
        }, () -> {
            shown = false;
            since = 0;
        });
    }

    /** Blows that are still wanted, ticks since the last of them, and how long it has been over since. */
    private int due, since, ended;
    /** While the scene is on it is the scene that says when. */
    private boolean shown;

    @Override
    boolean tapped(Blow b) {
        if (!said || due == 0 || since < 9 || !(b.from instanceof EntityPlayerMP)) return false;
        strikes();
        return true;
    }

    private void strikes() {
        due--;
        since = 0;
        if (loose) tells("pin", due);
        else {
            me.begin("ends");
            NBTTagCompound t = new NBTTagCompound();
            t.setString("kind", "kiln");
            Foes.tell(me, "slain", t);
        }
        if (loose && due == 0) {
            me.lost = Bonds.cut(me.lost);
            tells("loosed", 0);
        }
    }

    @Override
    boolean spokenFor() {
        return told;
    }

    /** Whether everybody is still to see what becomes of him. */
    boolean ending() {
        return down > 0;
    }

    /** All of it is over, and the country may have what it gets of it. */
    void over() {
        if (down == 0 || !said) return;
        down = 0;
        won();
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP) {
            if (loose) page((EntityPlayerMP) p).setBoolean("kiln loose", true);
            if (!told) continue;
            if (com.hoard.game.hero.Story.of((EntityPlayerMP) p).tale.flag("freed.kiln")) com.hoard.game.hero.Story.of((EntityPlayerMP) p).shown("kiln");
            else com.hoard.game.Deeds.tell((EntityPlayerMP) p, com.hoard.game.Deeds.FREED, "kiln");
        }
    }

    private void lies() {
        down++;
        since++;
        me.safe = true;
        if (!said) {
            if (me.act == null || !me.act.name.equals("down")) me.begin("down");
            // Nobody left who could say it: then it is as it always was with dragons.
            if (down % 20 == 0) {
                EntityPlayerMP p = winner();
                silent = p == null || words(p) ? 0 : silent + 1;
            }
            if (silent > 25) {
                settled(false);
                told = false;
            }
            settle();
            return;
        }
        if (due > 0) {
            if (me.act == null || !me.act.name.equals("down")) me.begin("down");
            if (!shown && since > 30) strikes();
            settle();
            return;
        }
        ended++;
        if (!loose) {
            settle();
            if (ended < 150) return;
            over();
            me.dying = 99;
            return;
        }
        flies();
    }

    /** Nobody has hold of him. It takes him a moment to find that out. */
    private void flies() {
        if (ended < 60) {
            settle();
            return;
        }
        if (ended == 60) me.begin("rises");
        Places.Place hole = Hoard.places().one("smoke hole");
        double x = hole == null ? cx : hole.x, z = hole == null ? cz + 3.5 : hole.z, d = Math.sqrt(Legs.sq(x - me.posX, z - me.posZ));
        if (up == 0 && ended > 130) {
            if (d > 1.2 && ended < 400) {
                me.turn(me.yawTo(x, z), 90);
                wants = Math.min(4, 1 + d);
            } else {
                wants = 0;
                up = 1;
                me.begin("takeoff");
            }
        } else if (up > 0) {
            up++;
            wants = going = 0;
            // They have never lifted him before, and they do not know that.
            if (up > 14) lift += Math.min(.5, (up - 14) * .012);
            if (up > 30 && up % 24 == 0) Foes.noise(me.worldObj, "kiln.wing", me.posX, me.posY + 3, me.posZ, 3, .8f);
            if (lift > 60) {
                over();
                me.setDead();
                return;
            }
        } else wants = 0;
        super.go();
    }

    private int up;

    private static double soft(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    private boolean climbing() {
        return me.act != null && me.act.name.equals("climb");
    }

    @Override
    void turned(int act) {
        heat = Math.max(heat, .55f);
        rest("drum", 0);
        rest("vent", 6);
    }

    @Override
    void fight(double d, double side) {
        if (wrenches()) return;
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
        // One of them is off the wall, and the rest of it is still on him.
        if (Bonds.left(me.lost) < Bonds.MANY && d > 5 && d < 10.5 && front < 60 && ready("lash") && r.nextInt(3) > 0) {
            does("lash");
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
        if (a.equals("climb")) climbing(t);
        else if (a.equals("wrench")) {
            if (t < 1.3f || at < 0) return;
            me.lost = Bonds.gives(me.lost, at);
            tells("gives", at);
            at = -1;
            heat = Math.min(1, heat + .15f);
            // And he is where he has not been able to get to, and wants to see who is there.
            wants = going = 5;
            rest("slide", 0);
        } else if (a.equals("lash")) lash(t);
        else if (a.equals("tail")) tail(t, .85, .34, 8.6);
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

    /** It gets to each of us when it gets to him, and only once. */
    private void lash(float t) {
        if (t < .9f && target != null) me.turn(me.yawTo(target.posX, target.posZ), 70);
        if (t < Lash.FROM) return;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || p.isSpectator() || !p.isEntityAlive() || Math.abs(p.posY - me.posY) > 3) continue;
            double d = Math.sqrt(Legs.sq(p.posX - me.posX, p.posZ - me.posZ)), side = net.minecraft.util.MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw), when = Lash.when(side);
            if (d < Lash.NEAR || d > Lash.FAR || Math.abs(side) > Lash.HALF || t < when || t - .05 >= when) continue;
            Blow b = me.blow(me.kind.move("lash"), 1);
            double a = Math.toRadians(me.yawTo(p.posX, p.posZ));
            b.way = new net.minecraft.util.Vec3(-Math.cos(a) * .9 - Math.sin(a) * .4, 0, -Math.sin(a) * .9 + Math.cos(a) * .4).normalize();
            b.at = new net.minecraft.util.Vec3(p.posX, p.posY + 1, p.posZ);
            com.hoard.game.fight.Combat.strike((EntityPlayerMP) p, b);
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
