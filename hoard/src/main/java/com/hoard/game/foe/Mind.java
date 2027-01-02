package com.hoard.game.foe;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Roles;
import com.hoard.game.fight.Blow;
import com.hoard.rpg.Crowd;
import com.hoard.rpg.Foe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What one of them makes up its mind to do. Until it notices us it has a life: it sits, eats, sleeps, talks and walks its round. Once it
 * has, how it fights is its {@link Foe.Way}, and whose turn it is to come at us is settled by its {@link Band}. Times are in ticks.
 */
class Mind {
    enum At {
        IDLE, CURIOUS, FIGHT, SEARCH, HOME, FLEE
    }

    final EntityFoe me;
    final Random r;
    At at = At.IDLE;
    int since;
    Entity target;
    /** 0 to 1: how sure it is that somebody is there. */
    float notice;
    /** How long it has been waiting for its turn. */
    int waited;
    protected boolean sees;
    protected int seesAge;
    private int hearing = -1;
    private Entity heardOf;
    protected int pause, backing, turnFor, called;
    private int orbit = 1, orbitFor;
    private boolean mad;
    private double spotX, spotY, spotZ;
    private int spotFor;
    private int guardFor, guardedNow;
    private int unreachable, stoneRest;
    /** Its place in the ring, in degrees from where the one it fights is looking. */
    double post;
    /** Draws back for a blow and thinks better of it. And how long until it may get out of the way of ours again. */
    private boolean feint;
    private int nimble;
    /** It has just been missed, and will be back in this many ticks. */
    private int riposte;
    private int charge, chargeFor;
    private double chargeYaw;
    private int beat, spoke;
    private int stage;
    private float lookTo, pitchTo;
    private int lookFor;
    private final Map<Foe.Move, Integer> rest = new HashMap<Foe.Move, Integer>();

    // ---- what it does with itself when nobody is about: set by whoever puts it there
    /** One of the moods in {@link Motion}. */
    int job = Motion.STAND;
    /** Places it walks between, x y z each, or null to stay about its home. */
    double[] round;
    /** Whoever it is talking to. */
    EntityFoe friend;
    /** Lies in wait and is not seen until somebody comes this near, or 0. */
    double ambush;
    /** Where its friends are lying in wait: it runs to them, screaming, instead of fighting. */
    double[] bait;
    /** How sound it sleeps. */
    double deep = 1;
    private double[] runsTo;
    private Runnable away;
    private int roundAt, strollFor = 60;
    private double strollX, strollZ;

    Mind(EntityFoe me) {
        this.me = me;
        r = me.getRNG();
    }

    // ---- told by its body

    void hurt(Blow b) {
        if (me.kind.id.startsWith("leaving ") && me.side == null && b.from instanceof net.minecraft.entity.player.EntityPlayerMP) Inside.struck((net.minecraft.entity.player.EntityPlayerMP) b.from);
        if (runsTo != null) return;
        if (b.from instanceof EntityFoe && me.against((EntityFoe) b.from)) {
            if (at != At.FIGHT) rouse(b.from, 0);
            return;
        }
        // Struck by one of us while it had its hands full with somebody else: we are the greater nuisance.
        if (at == At.FIGHT && target instanceof EntityFoe && b.from instanceof EntityPlayer && !me.peace) target = b.from;
        // The last of the breath that made the steam: whoever it touches is in the cloud, and no wiser for it.
        if (at != At.FIGHT && b.from instanceof net.minecraft.entity.player.EntityPlayerMP && com.hoard.game.fight.Fighter.of((net.minecraft.entity.player.EntityPlayerMP) b.from).vanishing()) return;
        if (at == At.FLEE) {
            // One in three finds his courage again.
            if (bait == null && b.from != null && !(b.from instanceof EntityFoe) && r.nextInt(3) == 0) rouse(b.from, 0);
        } else if (at != At.FIGHT && b.from != null && !(b.from instanceof EntityFoe)) rouse(b.from, 0);
    }

    void guarded(Blow b) {
        if (!b.heavy && has("parry") && !me.acting()) {
            // Turned aside, and it does not mean to leave it at that.
            guardFor = 0;
            me.guard = false;
            me.begin("parry");
            Foe.Move m = me.kind.move("swipe");
            if (m != null) rest.remove(m);
            waited = 99;
            return;
        }
        if (++guardedNow >= 2 && !b.heavy) {
            // It has had enough of being hammered on, and answers.
            guardedNow = 0;
            guardFor = 0;
            me.guard = false;
            Foe.Move m = choose(gap());
            if (m != null && !me.acting()) me.begin(m);
        }
    }

    /** Back, and as much to one side as that. */
    private void hop(double back, double aside) {
        if (target == null) return;
        double dx = me.posX - target.posX, dz = me.posZ - target.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        me.legs.shove((dx * back - dz * aside) / l, (dz * back + dx * aside) / l);
        me.legs.vy = 3.2;
    }

    /** The one it fights is drawing back for something heavy, and it can see that. True if it is not going to wait for it. */
    boolean wary() {
        if (at != At.FIGHT || nimble > 0 || me.kind.weight > 1 || me.isBroken() || me.flinching() || target == null || gap() > 3.6 || r.nextInt(5) > 2) return false;
        if (me.acting() && me.actTime > me.act.strike * .5f) return false;
        nimble = 80;
        me.drop();
        hop(8, r.nextBoolean() ? 5 : -5);
        backing = 6;
        waited += 30;
        return true;
    }

    /**
     * The same quick blow again, and again, and it has seen that coming. The first one or two find it; whoever does nothing but hammer away
     * soon hits nothing but air, until something else is tried. In the middle of its own blow it cannot, so that is the time to hit it.
     */
    boolean slips(Blow b, double wx, double wz) {
        if (b.heavy || b.reckoning || b.unstoppable || nimble > 0 || at != At.FIGHT || me.kind.way != Foe.Way.SKIRMISH || me.band == null || me.acting() || me.isBroken() || me.flinching() || !me.onGround) return false;
        if (me.facing(-wx, -wz) < .2 || r.nextFloat() > (b.from != null && b.from.getDistanceSqToEntity(me) > 30 ? .45f : Math.min(.6f, .04f + .09f * me.band.hammering))) return false;
        nimble = 40;
        double side = r.nextBoolean() ? 6 : -6;
        me.legs.shove(wx * 8 - wz * side, wz * 8 + wx * side);
        me.legs.vy = 3.6;
        backing = 5;
        waited += 60;
        riposte = 9;
        me.sound("alert", 1.25f);
        return true;
    }

    /** Knocked about too often in a row: it gets out from under. */
    void enough() {
        backing = me.kind.weight == 1 ? 8 : 12;
        waited += 40;
        if (target != null && me.kind.weight <= 2) {
            double dx = me.posX - target.posX, dz = me.posZ - target.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            me.legs.shove(dx / l * 11, dz / l * 11);
            me.legs.vy = 4;
        }
    }

    void brokenUp() {
        if (charge > 0) me.extra = 0;
        charge = 0;
        backing = 0;
    }

    void upAgain() {
        pause = 6;
        backing = me.kind.weight <= 2 ? 16 : 0;
    }

    /** Struck while nothing can harm it: whether that is for something all the same. */
    boolean tapped(Blow b) {
        return false;
    }

    /** Before a blow here is counted: what this part of it is worth. */
    void struck(Blow b) {
        // Shot at from over there: there is only one thing to be done about that, and it is not to stroll.
        if (b.from != null && b.from.getDistanceSqToEntity(me) > 30) shotAt = 90;
        // Hit, and still on its feet: it hits back now, and does not wait to be asked.
        if (at != At.FIGHT || me.kind.way != Foe.Way.SKIRMISH && me.kind.way != Foe.Way.DUEL) return;
        answers = 26;
        if (!b.heavy) backing = 0;
    }

    /** For so many ticks it remembers being shot at, and runs. */
    private int shotAt;
    /** For so many ticks it may strike whether or not it is its turn. */
    private int answers;

    /** For the great ones, whose heads and feet are where they are and not where their middles are: whether one of them is on somebody. */
    boolean touches(EntityPlayer p) {
        return false;
    }

    /** Which way from its nose this move goes, in degrees to its right. */
    float toward(Foe.Move m) {
        return 0;
    }

    /** The one move has just come down. */
    /** Something it let fly has come to an end, here. */
    void dropped(String kind, double x, double y, double z) {
    }

    void strikes(Foe.Move m) {
        if (m.act.equals("fan") && target != null) {
            // Three, spread so that there is room for somebody between them.
            double a = Math.toRadians(me.rotationYaw);
            for (int i = -1; i <= 1; i++) {
                double b = a + i * .3, d = Math.max(3, me.getDistanceToEntity(target)), x = me.posX - Math.sin(a) * .6, z = me.posZ + Math.cos(a) * .6;
                Shots.loose(me, "bolt", x, me.posY + me.height * .7, z, me.posX - Math.sin(b) * d, target.posY + 1.05, me.posZ + Math.cos(b) * d, 0, 0, me.blow(m, 1));
            }
            Foes.noise(me.worldObj, "staff.bolt", me.posX, me.posY + me.height * .7, me.posZ, 1.6f, .9f);
            return;
        }
        if (m.shot != null && target != null) {
            double a = Math.toRadians(me.rotationYaw), out = me.width / 2 + .25;
            Shots.loose(me, m.shot, me.posX - Math.sin(a) * out, me.posY + me.height * .78, me.posZ + Math.cos(a) * out, target, me.blow(m, 1), m.shot.contains("arrow") ? .35 + .15 * Band.nerve : .3);
            String s = m.shot.contains("arrow") ? "bow.loose" : m.shot.equals("bolt") || m.shot.equals("candle") ? "staff.bolt" : m.shot.equals("ooze") ? "splash" : m.shot.equals("ice") ? "swing.light" : "pot.throw";
            Foes.noise(me.worldObj, s, me.posX, me.posY + me.height * .7, me.posZ, 1.8f, .92f);
        }
        if (m.burns) {
            // What was in the lamp is on the floor now, and burns there for as long as it takes to walk round it.
            double a = Math.toRadians(me.rotationYaw);
            Shots.fire(me, me.posX - Math.sin(a) * 1.9, me.posY, me.posZ + Math.cos(a) * 1.9, 1.3, 3.5, me.blow(m, 1).harm * .3f);
        }
        if (m.ring > 0) {
            double a = Math.toRadians(me.rotationYaw), out = me.act.flies() ? .3 : me.width * .6;
            Shots.ring(me, me.posX - Math.sin(a) * out, me.posY, me.posZ + Math.cos(a) * out, m.ring, me.blow(m, 1));
            // A foot, a fist or a hammer on the ground. What wails has done so already.
            if (!me.act.flies()) {
                Foes.noise(me.worldObj, "land", me.posX, me.posY, me.posZ, 2, .55f);
                Foes.noise(me.worldObj, "hit.stone.heavy", me.posX, me.posY, me.posZ, 2.2f, .55f);
            }
        }
    }

    /** How one of its blows went. */
    void landed(Blow.Outcome o, Blow b, EntityPlayerMP p) {
        if (o == Blow.Outcome.KILLED || !p.isEntityAlive()) {
            target = null;
            pause = 20;
        }
    }

    /** Whether it is one of the great ones who fight with a weapon: they make up their minds to a second blow while the first is under way. */
    boolean runs() {
        return me.kind.weight >= 4 && me.kind.way == Foe.Way.DUEL;
    }

    boolean likely(Foe.Move m) {
        return r.nextFloat() < m.chance + (mad ? .2f : 0);
    }

    /** Whether what follows on this could begin now: we are there, seen if it is a shot, and nobody else's blow falls at the same moment. */
    boolean goes(Foe.Move m) {
        Foe.Move n = m == null || m.then == null ? null : me.kind.move(m.then);
        return n != null && target != null && gap() < n.to + .8 && me.facing(target.posX - me.posX, target.posZ - me.posZ) > .3
                && (n.shot != null ? canSee(target) : me.band == null || me.band.free(ticks(n)));
    }

    private int ticks(Foe.Move m) {
        return Math.round(Roles.act(me.look(), m.act, m.lunge).strike * 20);
    }

    /** @param goesOn whether it had made up its mind to a second blow: see {@link #runs} */
    void finished(Foe.Move m, boolean goesOn) {
        meant = goesOn;
        finished(m);
        meant = false;
    }

    private boolean meant;

    /** It has recovered from a move. */
    void finished(Foe.Move m) {
        if (m == null) return;
        rest.put(m, me.ticksExisted + Math.round(m.rest * 20));
        if (at != At.FIGHT) return;
        if ((runs() ? meant : likely(m)) && goes(m)) {
            Foe.Move n = me.kind.move(m.then);
            if (me.band != null && n.shot == null) me.band.room(ticks(n));
            me.begin(n);
            return;
        }
        if (me.band != null) me.band.done(me);
        turnFor = 0;
        waited = 0;
        orbitFor = 0;
        switch (me.kind.way) {
            case SKIRMISH:
                backing = mad ? 0 : 6 + r.nextInt(10);
                break;
            case PACK:
                backing = 16 + r.nextInt(12);
                break;
            case BRUTE:
                pause = (me.getHealth() < me.kind.health * .4f ? 3 : 6) + r.nextInt(10);
                break;
            case DUEL:
                pause = 3 + r.nextInt(9);
                backing = r.nextInt(3) == 0 ? 10 : 0;
                break;
            case SHAMBLE:
                pause = 8 + r.nextInt(12);
                break;
            default:
                pause = 6 + r.nextInt(8);
        }
    }

    void friendFell(EntityFoe f) {
        if (me.kind.fear <= 0 || at != At.FIGHT) return;
        int left = 0;
        for (EntityFoe o : me.band.all) if (o != me && !o.isDead) left++;
        // An archer who runs has only to be run after, and nobody enjoys that. He stays and shoots.
        if (left == 0 && me.band.began >= 3 && me.kind.way != Foe.Way.RANGED && r.nextFloat() < me.kind.fear) {
            me.drop();
            me.sound("flee", 1.1f);
            go(At.FLEE);
        } else if (r.nextFloat() < me.kind.fear * .6f) {
            backing = 24 + r.nextInt(16);
            if (!me.acting()) me.sound("flee", 1);
        } else if (r.nextFloat() < .35f && me.kind.way == Foe.Way.SKIRMISH) {
            // It was his brother.
            mad = true;
            backing = 0;
            answers = 40;
            me.sound("alert", 1.2f);
        }
    }

    /** True if it is not to die yet, or means to take its time about it. */
    boolean lastGasp(Blow b) {
        return false;
    }

    void dying() {
    }

    void hearOf(Entity who, int in) {
        if (hearing >= 0 || at == At.FIGHT) return;
        hearing = in;
        heardOf = who;
    }

    // ---- noticing

    /** Somebody has made a noise like the end of the world. */
    void startled() {
        if (at != At.IDLE || me.peace && me.mood != Motion.SLEEP) return;
        EntityPlayer p = nearest();
        if (p != null && p.getDistanceToEntity(me) < me.kind.sight + 6) hearOf(p, 4 + r.nextInt(12));
        else if (me.mood == Motion.SLEEP) {
            job = me.mood = Motion.STAND;
            me.sound("alert", .9f);
        }
    }

    void runOff(Entity from, double x, double y, double z, Runnable then) {
        runsTo = new double[]{x, y, z};
        away = then;
        target = from;
        ambush = 0;
        me.mood = Motion.STAND;
        go(At.FLEE);
        me.aware = true;
        me.sound("laugh", 1.15f);
    }

    /** The nearest of those it has a quarrel with who are not us, or null. */
    private EntityFoe rival() {
        if (me.side == null) return null;
        // Not before somebody is near enough to see it, or we would only ever find the winners.
        EntityPlayer by = nearest();
        if (by == null || by.getDistanceSqToEntity(me) > 32 * 32) return null;
        EntityFoe best = null;
        double d = 17 * 17;
        for (EntityFoe o : Foes.all()) {
            if (!me.against(o) || !fair(o)) continue;
            double k = o.getDistanceSqToEntity(me);
            if (k < d) {
                d = k;
                best = o;
            }
        }
        return best;
    }

    /**
     * In a battle: whoever it is best for it to go for now, one of us or one of theirs, or null. The nearest, but nobody has more on him than he can
     * see to as long as there is somebody else, and nobody runs off further from his place than he was told.
     */
    Entity foe() {
        boolean far = me.kind.way == Foe.Way.RANGED;
        Entity best = null;
        double least = 1e9;
        for (EntityFoe o : Foes.all()) {
            if (!me.against(o) || !fair(o) || o.rungs != null && !far || o.kind.way == Foe.Way.THING) continue;
            double k = worth(o, far);
            if (k < least) {
                least = k;
                best = o;
            }
        }
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!fair(p)) continue;
            // We are what they came for.
            double k = worth(p, far) - 2;
            if (k < least) {
                least = k;
                best = p;
            }
        }
        return best;
    }

    private double worth(Entity o, boolean far) {
        double d = o.getDistanceToEntity(me), up = Math.abs(o.posY - me.posY);
        if (d > me.kind.sight + 8 || !far && (up > 3.5 || Legs.sq(o.posX - me.homeX, o.posZ - me.homeZ) > me.field * me.field)) return 1e9;
        int on = 0;
        for (EntityFoe f : Foes.all()) if (f != me && f.mind.target == o && f.mind.at == At.FIGHT && java.util.Objects.equals(f.side, me.side)) on++;
        return d + on * (far ? 1.5 : o instanceof EntityPlayer ? 3.5 : 5) - (o == target ? 4 : 0);
    }

    protected boolean fair(Entity e) {
        if (e instanceof EntityFoe) return !e.isDead && ((EntityFoe) e).dying < 0 && !((EntityFoe) e).away && ((EntityFoe) e).getHealth() > 0;
        if (e instanceof EntityPlayer && (me.peace || Camps.quiet(e) && me.kind.way != Foe.Way.DRAGON && me.kind.way != Foe.Way.LORD)) return false;
        // One of their own, by the coat, and with nothing in his hands.
        if (me.kind.id.startsWith("leaving ") && (me.side == null || me.tag.equals(Parties.TAG)) && e instanceof net.minecraft.entity.player.EntityPlayerMP && Inside.passes((net.minecraft.entity.player.EntityPlayerMP) e) && Inside.of((net.minecraft.entity.player.EntityPlayerMP) e).away) return false;
        // Whoever is on his knees already, or flat on his face, is left there.
        if (e instanceof net.minecraft.entity.player.EntityPlayerMP && com.hoard.game.fight.Fighter.of((net.minecraft.entity.player.EntityPlayerMP) e).isDying()) return false;
        return e != null && !e.isDead && e.isEntityAlive() && (!(e instanceof EntityPlayer) || !((EntityPlayer) e).capabilities.isCreativeMode && !((EntityPlayer) e).isSpectator());
    }

    protected EntityPlayer nearest() {
        EntityPlayer best = null;
        double d = 1e9;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            double k = p.getDistanceSqToEntity(me);
            if (fair(p) && k < d) {
                d = k;
                best = p;
            }
        }
        return best;
    }

    protected boolean canSee(Entity e) {
        double ey = me.posY + me.height * .85;
        return Ways.sees(me.worldObj, me.posX, ey, me.posZ, e.posX, e.posY + e.height * .85, e.posZ) || Ways.sees(me.worldObj, me.posX, ey, me.posZ, e.posX, e.posY + e.height * .4, e.posZ);
    }

    protected void watch() {
        // It has just made up its mind that we are not worth it. It does not think again until it is nearly home.
        if (me.field <= 0 && at == At.HOME && Legs.sq(me.posX - me.homeX, me.posZ - me.homeZ) > me.kind.leash * me.kind.leash * .4) {
            // It has given up, and mends as it goes.
            if (me.kind.way != Foe.Way.DRAGON) me.setHealth(Math.min(me.kind.health, me.getHealth() + me.kind.health / 160));
            hearing = -1;
            notice = 0;
            return;
        }
        if (me.field > 0) {
            hearing = -1;
            if ((me.ticksExisted + me.getEntityId()) % 8 == 0) {
                Entity o = foe();
                if (o != null) rouse(o, 2);
            }
            return;
        }
        if (hearing >= 0 && --hearing < 0 && fair(heardOf)) rouse(heardOf, 1);
        if (me.side != null && at != At.HOME && me.mood != Motion.SLEEP && (me.ticksExisted + me.getEntityId()) % 10 == 0) {
            EntityFoe o = rival();
            if (o != null && canSee(o)) {
                rouse(o, 2);
                return;
            }
        }
        EntityPlayer p = nearest();
        if (p == null || Lairs.busy(p) || me.camp != null && Seats.busy(p)) {
            notice = Math.max(0, notice - .02f);
            return;
        }
        // Whoever lies in wait neither looks nor listens: he counts on us coming near enough, and whoever goes round him has gone round him.
        if (ambush > 0) {
            notice = 0;
            return;
        }
        double d = p.getDistanceToEntity(me);
        // Whoever has only just come into the game is let alone until they can see it.
        if (d > me.kind.sight + 8 || p instanceof net.minecraft.entity.player.EntityPlayerMP && com.hoard.game.fight.Fighter.of((net.minecraft.entity.player.EntityPlayerMP) p).unseen()) {
            notice = Math.max(0, notice - .01f);
            return;
        }
        boolean asleep = me.mood == Motion.SLEEP;
        if (++seesAge >= 4) {
            seesAge = 0;
            sees = d < me.kind.sight && !asleep && me.facing(p.posX - me.posX, p.posZ - me.posZ) > (at == At.IDLE ? .1 : -.4) && canSee(p);
        }
        double speed = Math.sqrt(Legs.sq(Shots.goingX(p), Shots.goingZ(p)));
        float more = 0;
        if (sees) more = (float) (.012 + .11 * Math.pow(Math.max(0, 1 - d / me.kind.sight), 1.3)) * (p.isSneaking() ? .5f : speed > 5 ? 2.4f : 1);
        // Feet are heard through walls, but not far; and a sleeper needs somebody to tread on him, nearly.
        double loud = com.hoard.rpg.Ambush.heard(speed, p.isSneaking());
        if (asleep) loud *= .45 / deep;
        if (d < loud) more = Math.max(more, speed > 5 ? .09f : .05f);
        notice = Math.max(0, Math.min(1, more > 0 ? notice + more : notice - .006f));
        if (notice >= 1) rouse(p, 2);
        else if (notice > .4f && (at == At.IDLE || at == At.HOME)) {
            target = p;
            spotX = p.posX;
            spotY = p.posY;
            spotZ = p.posZ;
            go(At.CURIOUS);
            me.sound("idle", 1.2f);
        }
    }

    /**
     * To arms.
     *
     * @param how 0 it has been hit, 1 a friend shouted, 2 it saw for itself
     */
    void rouse(Entity who, int how) {
        if (at == At.FIGHT) return;
        target = who;
        notice = 1;
        Band b = Band.of(me);
        b.saw(who);
        boolean first = at != At.SEARCH && at != At.FLEE && at != At.HOME;
        go(At.FIGHT);
        me.aware = true;
        ambush = 0;
        // Whoever comes running at them with a sword in his hand is not stared at.
        pause = how == 0 || who.getDistanceSqToEntity(me) < 64 ? 2 + r.nextInt(3) : 6 + r.nextInt(8);
        if (me.mood == Motion.SLEEP) pause += 12;
        me.mood = Motion.STAND;
        backing = 0;
        waited = r.nextInt(30);
        orbit = r.nextBoolean() ? 1 : -1;
        if (first) {
            me.sound("alert", how == 1 ? 1.08f : 1);
            if (how == 2 && me.kind.voice.equals("goblin")) Foes.noise(me.worldObj, "foe.call", me.posX, me.posY + 1, me.posZ, 1, 1);
            if (me.kind.boss && has("roar")) me.begin("roar");
        }
        if (bait != null) {
            go(At.FLEE);
            me.sound("flee", 1.15f);
        } else b.alarm(me, who);
    }

    void go(At to) {
        at = to;
        since = 0;
        if (to != At.FIGHT) {
            me.guard = false;
            me.aim = 0;
            if (me.band != null) me.band.done(me);
        }
        if (to == At.IDLE || to == At.HOME) {
            me.aware = false;
            target = null;
            mad = false;
            charge = 0;
        }
    }

    boolean has(String act) {
        for (Act a : Roles.of(me.look()).acts()) if (a.name.equals(act)) return true;
        return false;
    }

    // ---- every tick

    void tick() {
        since++;
        if (losing && !me.acting()) {
            losing = false;
            if (at == At.FIGHT) go(At.SEARCH);
        }
        if (nimble > 0) nimble--;
        if (shotAt > 0) shotAt--;
        if (riposte > 0 && --riposte == 0 && at == At.FIGHT && target != null && !me.acting() && !me.isBroken() && !me.flinching() && has("leap") && gap() < 6) {
            backing = 0;
            me.begin(me.kind.move("leap"));
        }
        if (at != At.FIGHT && at != At.FLEE) watch();
        look();
        if (me.isBroken() || me.flinching()) {
            if (charge > 0) {
                // Knocked out of its run. It has to begin again, and to say so again.
                charge = waited = 0;
                me.extra = 0;
            }
            me.guard = false;
            me.aim = 0;
            me.legs.stop();
            return;
        }
        if (vanish != null && vanish.tick()) return;
        if (me.acting()) {
            me.guard = false;
            me.legs.stop();
            acting();
            return;
        }
        switch (at) {
            case IDLE: idle(); break;
            case CURIOUS: curious(); break;
            case FIGHT: fight(); break;
            case SEARCH: search(); break;
            case HOME: home(); break;
            case FLEE: flee();
        }
    }

    protected void acting() {
        if (feint && me.move != null && me.actTime > me.act.strike * .45f) {
            // Made you look.
            feint = false;
            me.breakOff();
            hop(4.5, 0);
            pause = 3 + r.nextInt(6);
            return;
        }
        if (charge == 1 && target != null) me.turn(me.yawTo(target.posX, target.posZ), 200);
        if (me.move != null && me.move.shot != null && me.move.shot.contains("arrow")) me.aim = Math.max(0, Math.min(1, me.actTime < me.act.strike ? me.actTime / (me.act.strike * .7f) : 1 - (me.actTime - me.act.strike) * 5));
        if (beat > 0 && me.act != null && me.act.name.equals("drum") && --beat % 11 == 0) {
            me.band.drum();
            Foes.noise(me.worldObj, "drum.beat", me.posX, me.posY + .8, me.posZ, 2, beat % 44 == 0 ? .85f : 1);
        }
    }

    /** Somebody it cannot take its eyes off, though it means him no harm yet, or null. */
    protected Entity stares() {
        return null;
    }

    /** Where its eyes are. */
    private void look() {
        Entity t = at == At.IDLE || at == At.HOME ? stares() : target;
        if (t != null && !me.isBroken()) {
            lookTo = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(me.yawTo(t.posX, t.posZ) - me.rotationYaw), -75, 75);
            double dx = t.posX - me.posX, dz = t.posZ - me.posZ;
            pitchTo = MathHelper.clamp_float((float) -Math.toDegrees(Math.atan2(t.posY + t.getEyeHeight() - me.posY - me.height * .85, Math.max(.5, Math.sqrt(dx * dx + dz * dz)))), -55, 55);
        } else if (--lookFor < 0) {
            lookFor = 20 + r.nextInt(110);
            lookTo = r.nextInt(3) == 0 ? 0 : (r.nextFloat() - .5f) * 100;
            pitchTo = (r.nextFloat() - .3f) * 20;
            if (friend != null && !friend.isDead && r.nextInt(4) != 0) {
                lookTo = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(me.yawTo(friend.posX, friend.posZ) - me.rotationYaw), -70, 70);
                pitchTo = 0;
            }
        }
        me.lookYaw += MathHelper.clamp_float((lookTo - me.lookYaw) * .3f, -22, 22);
        me.lookPitch += MathHelper.clamp_float((pitchTo - me.lookPitch) * .3f, -14, 14);
    }

    // ---- when all is quiet

    protected void idle() {
        if (ambush > 0 && me.kind.id.equals("drowned")) {
            // Down where nobody can see it. It comes up when there is somebody to come up for.
            EntityPlayer p = nearest();
            me.away = me.safe = true;
            me.motionY = 0;
            if (p == null || Math.sqrt(Legs.sq(p.posX - me.homeX, p.posZ - me.homeZ)) > ambush || Math.abs(p.posY - me.homeY) > 5) {
                me.setPosition(me.homeX, me.homeY - 40, me.homeZ);
                return;
            }
            me.setPosition(me.homeX, me.homeY, me.homeZ);
            me.away = me.safe = false;
            me.rotationYaw = me.yawTo(p.posX, p.posZ);
            me.mood = Motion.STAND;
            if (has("rise")) me.begin("rise");
            Foes.noise(me.worldObj, "splash", me.posX, me.posY + .5, me.posZ, 1.2f, .7f);
            rouse(p, 2);
            return;
        }
        if (ambush > 0) {
            EntityPlayer p = nearest();
            me.mood = Motion.SLEEP;
            // What stands at the door of Kilnhall lets a light go by.
            if (p != null && p.getDistanceToEntity(me) < ambush && !lets(p)) {
                if (has("rise")) me.begin("rise");
                rouse(p, 2);
                pause = 0;
            }
            return;
        }
        if (round != null) {
            walkRound();
            return;
        }
        if (me.march != null) {
            march();
            return;
        }
        double d = Legs.sq(me.homeX - me.posX, me.homeZ - me.posZ);
        if (job == Motion.STAND) {
            if (--strollFor < 0) {
                strollFor = 80 + r.nextInt(220);
                double a = r.nextDouble() * Math.PI * 2, far = 1.5 + r.nextDouble() * 3.5;
                strollX = me.homeX + Math.cos(a) * far;
                strollZ = me.homeZ + Math.sin(a) * far;
            }
            if (strollX != 0 && Legs.sq(strollX - me.posX, strollZ - me.posZ) > .6 && strollFor > 30) {
                me.legs.go(strollX, me.homeY, strollZ, me.kind.walk, .6);
                faceWalk();
                if (me.legs.stuck()) strollX = 0;
            } else me.legs.stop();
        } else if (d > .7) {
            me.mood = Motion.STAND;
            me.legs.go(me.homeX, me.homeY, me.homeZ, me.kind.walk, .5);
            faceWalk();
            return;
        } else {
            me.legs.stop();
            if (friend != null && !friend.isDead) me.turn(me.yawTo(friend.posX, friend.posZ), 160);
            else me.turn(me.homeYaw, 160);
            me.mood = job;
        }
        if (--spoke < 0) {
            spoke = 90 + r.nextInt(260);
            me.sound(me.mood == Motion.SLEEP ? "snore" : "idle", 1);
            // Now and then it comes to blows about something.
            if (friend != null && friend.mind.at == At.IDLE && job == Motion.TALK && r.nextInt(4) == 0) {
                me.begin(me.kind.moves.get(0).act);
                double a = Math.toRadians(me.rotationYaw);
                friend.legs.shove(-Math.sin(a) * 5, Math.cos(a) * 5);
                friend.blows++;
                friend.blowHard = .6f;
                friend.sound("hurt", 1.15f);
            }
        }
    }

    /** In step with the others: a little faster if it has fallen behind, a little slower if it is ahead. */
    private void march() {
        double[] to = me.march;
        double dx = to[0] - me.posX, dz = to[2] - me.posZ, d = Math.sqrt(dx * dx + dz * dz);
        if (to[4] > 0 ? d > .2 : d > .45) {
            // Who has something on his shoulder keeps it there.
            me.mood = job == Motion.CARRY ? job : Motion.STAND;
            me.legs.go(to[0], to[1], to[2], Math.min(me.kind.run * .8, to[4] > 0 ? to[4] * Math.max(.3, d / MARCH) : Math.max(.8, d * 1.6)), to[4] > 0 ? .1 : .35);
            faceWalk();
        } else {
            me.legs.stop();
            me.turn((float) to[3], 200);
            me.mood = job;
        }
        if (me.eyes != null) {
            lookFor = 8;
            lookTo = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(me.yawTo(me.eyes.posX, me.eyes.posZ) - me.rotationYaw), -75, 75);
            pitchTo = 0;
        }
    }

    /** So far before it is the place it walks to, in blocks. */
    static final double MARCH = 1.2;

    /** How long it has been on the way to the next place. */
    private int roundFor;

    private void walkRound() {
        int n = round.length / 3;
        double x = round[roundAt * 3], y = round[roundAt * 3 + 1], z = round[roundAt * 3 + 2];
        if (pause > 0) {
            pause--;
            me.legs.stop();
            return;
        }
        me.legs.go(x, y, z, me.kind.walk, .8);
        faceWalk();
        if (me.legs.there() || me.legs.stuck() || ++roundFor > 500) {
            roundFor = 0;
            roundAt = (roundAt + 1) % n;
            pause = 40 + r.nextInt(80);
            if (r.nextInt(3) == 0) me.sound("idle", 1);
        }
    }

    protected void faceWalk() {
        if (Legs.sq(me.legs.vx, me.legs.vz) > .2) me.turn((float) Math.toDegrees(Math.atan2(-me.legs.vx, me.legs.vz)), me.kind.turn);
    }

    private void curious() {
        me.mood = Motion.STAND;
        if (notice < .1f && since > 50) {
            go(At.HOME);
            me.sound("idle", .95f);
            return;
        }
        me.turn(me.yawTo(spotX, spotZ), me.kind.turn * .5f);
        // First it stares, then it goes to see.
        if (since < 24 || me.kind.way == Foe.Way.RANGED || me.kind.way == Foe.Way.DRUM) {
            me.legs.stop();
            return;
        }
        if (sees && target != null) {
            spotX = target.posX;
            spotY = target.posY;
            spotZ = target.posZ;
        }
        me.legs.go(spotX, spotY, spotZ, me.kind.walk * 1.25, 1.5);
        if (me.legs.there() || me.legs.stuck()) notice = Math.max(0, notice - .02f);
        if (since > 240) go(At.HOME);
    }

    /** Whom it was after is gone. It finishes what it is in the middle of first. */
    private boolean losing;

    /** He was there a moment ago. */
    void loses(Entity who) {
        if (at == At.FIGHT && target == who) losing = true;
        else if (at == At.CURIOUS) notice = 0;
        sees = false;
    }

    private void search() {
        Band b = me.band;
        if (sees && since > 6) {
            net.minecraft.entity.player.EntityPlayer who = nearest();
            if (who != null) {
                rouse(who, 2);
                return;
            }
            sees = false;
        }
        if (b == null || since > 200) {
            go(At.HOME);
            return;
        }
        double a = me.getEntityId() * 2.4;
        me.legs.go(b.seenX + Math.cos(a) * 2, b.seenY, b.seenZ + Math.sin(a) * 2, me.kind.walk * 1.7, 1.2);
        if (me.legs.there()) me.turn(me.rotationYaw + (float) Math.sin(since * .06) * 40, 120);
        else faceWalk();
    }

    private void home() {
        double d = Legs.sq(me.homeX - me.posX, me.homeZ - me.posZ);
        me.legs.go(me.homeX, me.homeY, me.homeZ, me.field > 0 && d > 30 ? me.kind.run * .8 : me.kind.walk * 1.7, .7);
        faceWalk();
        if (d < 1.6) {
            go(At.IDLE);
            if (me.field > 0) {
                me.poise = me.kind.poise;
                return;
            }
            me.setHealth(me.kind.health);
            me.poise = me.kind.poise;
            return;
        }
        // Lost, or shut out: nobody need ever know.
        if (since > 240 && (me.legs.stuck() || me.legs.cannotReach || since > 900)) {
            EntityPlayer p = me.ours() ? me.worldObj.getClosestPlayerToEntity(me, 60) : nearest();
            if (p == null || p.getDistanceToEntity(me) > 24 || !canSee(p)) {
                me.setPosition(me.homeX, me.homeY, me.homeZ);
                me.legs.still();
            }
        }
    }

    private void flee() {
        Entity t = target;
        if (runsTo != null) {
            me.mood = Motion.STAND;
            // A little slower than we are at a run: it is carrying something.
            me.legs.go(runsTo[0], runsTo[1], runsTo[2], me.kind.run * (t != null && t.getDistanceToEntity(me) > 14 ? .8 : .97), 1.2);
            faceWalk();
            if (since % 46 == 20) me.sound(r.nextBoolean() ? "laugh" : "flee", 1.15f);
            if (Legs.sq(runsTo[0] - me.posX, runsTo[2] - me.posZ) < 4 || since > 1200) {
                Runnable then = away;
                runsTo = null;
                away = null;
                me.homeX = me.posX;
                me.homeY = me.posY;
                me.homeZ = me.posZ;
                go(At.HOME);
                if (then != null) then.run();
            }
            return;
        }
        if (!fair(t)) {
            go(At.HOME);
            return;
        }
        double dx = me.posX - t.posX, dz = me.posZ - t.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        if (bait != null) {
            me.mood = Motion.STAND;
            me.legs.go(bait[0], bait[1], bait[2], me.kind.run, 1.4);
            faceWalk();
            if (since % 30 == 10) me.sound("flee", 1.2f);
            // Among friends again. It turns round and laughs. If nobody came after it, it waits there.
            if (me.legs.there() || me.legs.stuck() && since > 40 || since > 260) {
                me.legs.stop();
                me.turn(me.yawTo(t.posX, t.posZ), 500);
                if (l < 13 || since > 160) {
                    bait = null;
                    go(At.FIGHT);
                    me.aware = true;
                    me.sound("laugh", 1);
                    if (has("taunt")) me.begin("taunt");
                    me.band.alarm(me, t);
                }
            }
            return;
        }
        if (spotFor-- <= 0 || me.legs.there()) {
            spotFor = 40;
            // Any way that is mostly away.
            double best = -1e9;
            for (int i = 0; i < 9; i++) {
                double a = Math.atan2(dz, dx) + (r.nextDouble() - .5) * 2.2, far = 8 + r.nextDouble() * 8, x = me.posX + Math.cos(a) * far, z = me.posZ + Math.sin(a) * far;
                double k = (Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, x, z, 0, 2, false) ? 10 : 0) + Math.sqrt(Legs.sq(x - t.posX, z - t.posZ));
                if (k > best) {
                    best = k;
                    spotX = x;
                    spotZ = z;
                    spotY = me.posY;
                }
            }
        }
        if (l < 2.6 && (me.legs.stuck() || Legs.sq(me.legs.vx, me.legs.vz) < 1) && since > 20) {
            // Nowhere left to run. It would rather talk about it.
            me.mood = Motion.COWER;
            me.legs.stop();
            me.turn(me.yawTo(t.posX, t.posZ), 300);
            if (since % 40 == 0) me.sound("flee", 1.2f);
            if (since > 260) {
                me.mood = Motion.STAND;
                mad = true;
                go(At.FIGHT);
            }
            return;
        }
        me.mood = Motion.STAND;
        me.legs.go(spotX, spotY, spotZ, me.kind.run * 1.05, .8);
        faceWalk();
        if (l > 26 || since > 400) go(At.HOME);
    }

    // ---- fighting

    /** Blocks between us, edge to edge. */
    double gap() {
        return target == null ? 99 : Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ)) - me.width / 2 - .3;
    }

    /** One of the moves that will do from this far, or null. */
    Foe.Move choose(double gap) {
        double all = 0;
        List<Foe.Move> l = me.kind.moves;
        for (int i = 0; i < l.size(); i++) if (will(l.get(i), gap)) all += l.get(i).often;
        if (all <= 0) return null;
        double k = r.nextDouble() * all;
        for (int i = 0; i < l.size(); i++) if (will(l.get(i), gap) && (k -= l.get(i).often) < 0) return l.get(i);
        return null;
    }

    private boolean will(Foe.Move m, double gap) {
        Integer until = rest.get(m);
        if (m.often <= 0 || gap < m.from || gap > m.to || until != null && until > me.ticksExisted) return false;
        if (target != null && m.shot == null && Math.abs(target.posY - me.posY) > (m.lunge > 3 ? 3 : Math.max(1.6, target.posY > me.posY ? me.height * .7 : 0))) return false;
        if (m.lunge > 1.5 && !Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, target.posX, target.posZ, 0, 1, me.kind.wet)) return false;
        return m.shot == null || sees;
    }

    /** The furthest it can start any blow of its hands from. */
    private double arm() {
        double d = .8;
        for (Foe.Move m : me.kind.moves) if (m.shot == null && m.from <= .5 && m.often > 0) d = Math.max(d, m.to);
        return d;
    }

    /** Whether the one it fights could have it in the corner of an eye. */
    protected boolean inView() {
        double a = Math.toRadians(target.rotationYaw), dx = me.posX - target.posX, dz = me.posZ - target.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        return (-Math.sin(a) * dx + Math.cos(a) * dz) / l > .55;
    }

    /** Goes in and does it, once it is its turn. True as long as it is busy with that. */
    private boolean strike(double speed) {
        double g = gap();
        if (++turnFor > 80) {
            me.band.done(me);
            turnFor = 0;
            waited = 0;
            backing = 10;
            return false;
        }
        Foe.Move m = choose(g);
        boolean faces = me.facing(target.posX - me.posX, target.posZ - me.posZ) > .75;
        if (m != null && faces) {
            // Nobody is ever struck from behind without having heard it coming.
            if (!inView() && called == 0) {
                called = 9;
                me.sound("attack", 1.1f);
            }
            if (called > 1) {
                called--;
                me.legs.stop();
                return true;
            }
            if (!roomFor(m)) {
                // Somebody else's is on its way. Not both at once: it would only get in his way.
                turnFor--;
                // Round him meanwhile, and no further off than he can reach from.
                double in = g > 3 ? 3 : 0;
                me.legs.drift(-orbit * (target.posZ - me.posZ) + in * (target.posX - me.posX), orbit * (target.posX - me.posX) + in * (target.posZ - me.posZ), g > 3 ? me.kind.run * pace() : 1.6);
                me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
                return true;
            }
            called = 0;
            me.legs.stop();
            me.begin(m);
            feint = me.kind.way == Foe.Way.SKIRMISH && !m.red && r.nextInt(6) == 0;
            return true;
        }
        me.legs.go(target.posX, target.posY, target.posZ, speed, Math.max(.3, arm() * .5) + me.width / 2 + .3);
        face(g > 5);
        return true;
    }

    /** Whether a blow like this would fall long enough after everybody else's. */
    private boolean roomFor(Foe.Move m) {
        return target instanceof EntityFoe || me.band == null || me.band.room(Math.round(Roles.act(me.look(), m.act, m.lunge).strike * 20));
    }

    /** The same for what it lets go of: that lands later than it leaves. */
    private boolean roomFor(Foe.Move m, double g) {
        if (m.shot == null || target instanceof EntityFoe) return roomFor(m);
        double v = m.shot.equals("arrow") ? 26 : m.shot.equals("gold arrow") ? 34 : m.shot.equals("ice") ? 18 : m.shot.equals("firepot") ? 0 : 15;
        double fly = v == 0 ? Math.max(.7, Math.min(1.5, .45 + g * .06)) : g / v;
        return me.band == null || me.band.room((int) Math.round((Roles.act(me.look(), m.act, m.lunge).strike + fly) * 20));
    }

    private void face(boolean ahead) {
        if (ahead && Legs.sq(me.legs.vx, me.legs.vz) > 1) faceWalk();
        else me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
    }

    private double pace() {
        return (shotAt > 0 && target != null && gap() > 4 ? me.kind.way == Foe.Way.BRUTE ? 1.75 : 1.3 : mad ? 1.18 : 1) * (me.band != null && me.band.drummed() ? 1.12 : 1) * me.slow();
    }

    /** Stands about in a ring with the others, never quite still, until it is its turn. */
    private void circle(double far, double speed) {
        if (--orbitFor < 0) {
            orbitFor = 40 + r.nextInt(70);
            if (r.nextInt(3) == 0) orbit = -orbit;
            if (far < 5 && r.nextInt(7) == 0 && has("taunt") && gap() > 4) {
                me.begin("taunt");
                me.sound("idle", 1.2f);
                return;
            }
        }
        double mine = Math.toDegrees(Math.atan2(me.posZ - target.posZ, me.posX - target.posX)), way = MathHelper.wrapAngleTo180_double(me.band.post(me) - mine);
        boolean off = Math.abs(way) > 34;
        // Round him, not through him.
        if (off) speed = Math.max(speed, me.kind.run * .8 * pace());
        double a = Math.toRadians(mine + MathHelper.clamp_double(way, -48, 48) + (off ? 0 : orbit * 14)), k = far + (off ? .9 : 0) + .5 * Math.sin((me.ticksExisted + me.getEntityId() * 31) * .06) + me.width / 2;
        double x = target.posX + Math.cos(a) * k, z = target.posZ + Math.sin(a) * k;
        me.legs.go(x, target.posY, z, speed, .25);
        if (me.legs.stuck() || !Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, x, z, 0, 1, me.kind.wet)) orbit = -orbit;
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
        waited++;
    }

    /** Runs up, but to its own side of us and not all in one heap. */
    private void come() {
        double mine = Math.toDegrees(Math.atan2(me.posZ - target.posZ, me.posX - target.posX)), a = Math.toRadians(mine + MathHelper.clamp_double(MathHelper.wrapAngleTo180_double(me.band.post(me) - mine), -62, 62));
        double x = target.posX + Math.cos(a) * 6, z = target.posZ + Math.sin(a) * 6;
        if (!Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, x, z, 0, 1, me.kind.wet)) {
            x = target.posX;
            z = target.posZ;
        }
        if (shotAt > 0) {
            // Not down the middle, like something set up on a wall to be shot at.
            double w = 2.6 * Math.sin((me.ticksExisted + me.getEntityId() * 17) * .28), dx = target.posX - me.posX, dz = target.posZ - me.posZ, l = Math.max(1, Math.sqrt(dx * dx + dz * dz));
            double nx = me.posX + dx / l * 3 - dz / l * w, nz = me.posZ + dz / l * 3 + dx / l * w;
            if (Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, nx, nz, 0, 1, me.kind.wet)) {
                x = nx;
                z = nz;
            }
        }
        me.legs.go(x, target.posY, z, me.kind.run * pace(), 1);
        face(true);
        waited++;
    }

    private void backOff(double speed) {
        backing--;
        me.legs.drift(me.posX - target.posX, me.posZ - target.posZ, gap() > me.kind.stand + 1.5 ? .01 : speed);
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
    }

    /** Which of us to go for, if there are several. The one there is, if there is one. */
    protected EntityPlayer pick() {
        EntityPlayer best = null;
        double least = 1e9;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            double d = p.getDistanceToEntity(me);
            if (!fair(p) || d > me.kind.sight + 24) continue;
            int on = 0;
            if (me.band != null) for (EntityFoe f : me.band.all) if (f != me && f.aware && f.mind.target == p) on++;
            double k = Crowd.pull(d, p == me.by, on, p == target);
            if (k < least) {
                least = k;
                best = p;
            }
        }
        return best;
    }

    private void fight() {
        if (me.field > 0 && me.lure == null) {
            if (since % 20 == 0 || !fair(target)) {
                target = foe();
                if (target == null) {
                    go(At.HOME);
                    return;
                }
            }
        } else if (me.lure != null) target = me.lure;
        else if (me.side == null && target instanceof EntityPlayer && since % 30 == 29 && !me.acting() && me.worldObj.playerEntities.size() > 1) {
            EntityPlayer p = pick();
            if (p != null) target = p;
        }
        if (me.lure != null) target = me.lure;
        else if (me.field > 0) ;
        else if (me.side != null && (since % 20 == 0 || !fair(target))) {
            // Whoever is nearer, but it does not change its mind for the sake of a step.
            EntityFoe o = rival();
            EntityPlayer p = nearest();
            if (o == null || p != null && p.getDistanceToEntity(me) + (target == p ? -3 : 3) < o.getDistanceToEntity(me)) target = p;
            else target = o;
        } else if (!(target instanceof EntityPlayer) && !(me.side != null && target instanceof EntityFoe)) target = nearest();
        if (me.side == null && !fair(target) && me.worldObj.playerEntities.size() > 1 && pick() != null) target = pick();
        if (!fair(target)) {
            // Well, that was easy.
            if (since > 40 || target == null) {
                me.sound(me.kind.voice.equals("goblin") ? "laugh" : "idle", 1);
                go(At.HOME);
            }
            return;
        }
        if (++seesAge >= 3) {
            seesAge = 0;
            sees = canSee(target);
        }
        if (sees) me.band.saw(target);
        double g = gap(), far = Math.sqrt(Legs.sq(me.posX - me.homeX, me.posZ - me.homeZ));
        if (me.field <= 0 && me.band.seenAgo > 110) {
            go(At.SEARCH);
            return;
        }
        // Whoever shoots at it from out there is come for a good deal further.
        if (me.field <= 0 && far > me.kind.leash * (shotAt > 0 ? 1.7 : 1) && g > 5 || g > me.kind.sight + 24) {
            go(At.HOME);
            return;
        }
        if (me.field > 0 && me.kind.way == Foe.Way.RANGED && far > 4 && g > 7) {
            // Pushed off his place, he goes back to it, and it is from there that he shoots.
            me.legs.go(me.homeX, me.homeY, me.homeZ, me.kind.run * .7, .8);
            faceWalk();
            return;
        }
        if (pause > 0) {
            pause--;
            me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
            if (me.kind.way != Foe.Way.SHAMBLE) me.legs.stop();
            return;
        }
        if (scorched() || shies(g)) return;
        if (stoneRest > 0) stoneRest--;
        // Right above it, out of reach of its hands, is as far away as across a river.
        double up = target.posY - me.posY;
        boolean handless = me.kind.way == Foe.Way.PACK || me.kind.way == Foe.Way.CHARGE || me.kind.way == Foe.Way.IMP && me.kind.move("throw") == null;
        if (handless && unreachable < 0) {
            // Sits down where it is, and looks up, until it thinks of trying again.
            unreachable++;
            if (up > 1.6) {
                me.legs.stop();
                me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
                return;
            }
        }
        boolean above = up > 1.7 && up > me.height * .7 && g < (handless && unreachable > 40 ? 12 : 4) && target.onGround;
        if ((above || me.legs.cannotReach && g > 1.5) && me.kind.way != Foe.Way.RANGED && me.kind.way != Foe.Way.DRAGON) {
            if (++unreachable > 40) {
                outOfReach();
                return;
            }
        } else unreachable = unreachable < 0 ? unreachable : Math.max(0, unreachable - 2);
        way(g);
    }

    /** Whatever has to do with the cold, or hunts in it, does not like a flame that somebody has carried in here. */
    private boolean minds() {
        return me.field <= 0 && com.hoard.rpg.Haunts.SHY.contains(me.kind.id);
    }

    /** What stands at the door of Kilnhall without anybody in it lets a light go by, and whoever has brought one in. */
    private boolean lets(EntityPlayer p) {
        if (!minds()) return false;
        if (com.hoard.game.hero.Light.near(p, 4) != null) return true;
        if (!(p instanceof net.minecraft.entity.player.EntityPlayerMP)) return false;
        com.hoard.rpg.story.Tale t = com.hoard.game.hero.Story.of((net.minecraft.entity.player.EntityPlayerMP) p).tale;
        return t.flag("light.brought") && !t.flag("felled.hald") && me.posZ < 180;
    }

    /** As far as it keeps off one that burns as well as that. */
    private static double keeps(double size) {
        return 3.2 + 5 * size;
    }

    /** It goes round and round just outside the light, nearer as that grows less, and does nothing else until whoever it is after steps out of it, or it goes out. */
    private boolean shies(double g) {
        if (!minds() || charge > 0 || me.acting()) return false;
        double[] l = com.hoard.game.hero.Light.near(target, 9);
        if (l == null || l[4] > keeps(l[3]) * .75) return false;
        double dx = me.posX - l[0], dz = me.posZ - l[2], d = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), keep = keeps(l[3]) + .8 * Math.sin((me.ticksExisted + me.getEntityId() * 31) * .05);
        double in = MathHelper.clamp_double((keep - d) / 2, -1, 1);
        if (since % 90 == me.getEntityId() * 17 % 90 && r.nextInt(3) == 0) orbit = -orbit;
        dx /= d;
        dz /= d;
        // Away from it if it is too near, in again if it is too far, and round it all the while.
        me.legs.drift(dx * in * 1.6 - dz * orbit, dz * in * 1.6 + dx * orbit, d < keep - 1.5 ? me.kind.run * .9 : me.kind.walk * 1.3);
        if (me.legs.stuck()) orbit = -orbit;
        if (d < keep - 1.5) faceWalk();
        else me.turn(me.yawTo(l[0], l[2]), me.kind.turn * .6f);
        if (since % 70 == me.getEntityId() * 13 % 70) me.sound("idle", .8f);
        waited = 0;
        me.guard = false;
        return true;
    }

    private final double[] out = new double[2];

    /** Whoever can be frightened does not stand in a fire and fight on: he gets out of it, and goes round it. The dead and the ogres do not notice. */
    private boolean scorched() {
        if (me.kind.fear <= 0 || charge > 0 || !me.onGround) return false;
        double[] f = Shots.hot(me.posX, me.posY, me.posZ, me.width / 2 + 1);
        if (f == null || !Crowd.skirt(me.posX, me.posZ, target.posX, target.posZ, f[0], f[1], f[2] + me.width / 2, out)) return false;
        // Whoever shoots can do so across it.
        if (me.kind.way == Foe.Way.RANGED && Legs.sq(me.posX - f[0], me.posZ - f[1]) > f[2] * f[2]) return false;
        me.legs.drift(out[0], out[1], me.kind.run * pace());
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
        me.guard = false;
        spotFor = Math.min(spotFor, 1);
        return true;
    }

    /** For the ones who can be gone and come back somewhere else. */
    private Vanish vanish;

    /** What it does in a fight, by kind. */
    protected void way(double g) {
        if (vanish == null && (has("burrow") || has("blink"))) vanish = new Vanish(this);
        if (vanish != null && vanish.wants(g)) return;
        switch (me.kind.way) {
            case SKIRMISH: skirmish(g); break;
            case SHIELD: shield(g); break;
            case RANGED: ranged(g); break;
            case DRUM: drum(g); break;
            case BRUTE: brute(g); break;
            case PACK: pack(g); break;
            case CHARGE: charge(g); break;
            case SHAMBLE: shamble(g); break;
            case DUEL: duel(g); break;
            case IMP: imp(g); break;
            default: brute(g);
        }
    }

    /** We are up something it cannot climb. It throws things. */
    private void outOfReach() {
        if (me.kind.way == Foe.Way.PACK || me.kind.way == Foe.Way.CHARGE || me.kind.way == Foe.Way.IMP && me.kind.move("throw") == null) {
            // No hands to throw with. It draws off, and waits for us to come down.
            if (shotAt > 0 || gap() < 10) {
                me.legs.drift(me.posX - target.posX, me.posZ - target.posZ, me.kind.run * .8);
                faceWalk();
            } else unreachable = -40;
            return;
        }
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
        // Before the next one it sees whether there is a way by now.
        if (stoneRest > 24 || stoneRest == 0) me.legs.stop();
        else me.legs.go(target.posX, target.posY, target.posZ, me.kind.walk * 1.4, 1.5);
        if (sees && stoneRest == 0) {
            stoneRest = 46 + r.nextInt(30);
            unreachable = 20;
            me.begin(me.kind.weight >= 4 ? Foe.BOULDER : Foe.STONE);
        } else if (!sees) me.legs.go(target.posX, target.posY, target.posZ, me.kind.walk * 1.4, 3);
    }

    private void skirmish(double g) {
        if (backing > 0) {
            backOff(3.4);
            return;
        }
        if (g > 8 && !me.band.hasTurn(me)) {
            come();
            return;
        }
        if (answers > 0) answers--;
        // The first to get there does not run into it alone. It keeps its distance and makes a noise until the others have come.
        if (answers == 0 && !mad && g > 2.6 && me.band.gathers(me)) {
            circle(me.kind.stand + 2, me.kind.walk * 1.6);
            return;
        }
        if (mad || answers > 0 || me.band.may(me)) strike(me.kind.run * pace());
        else circle(me.kind.stand, 2.3 * pace());
    }

    private void shield(double g) {
        me.guard = g < 9;
        if (backing > 0) backing = 0;
        if (g < 5 && me.band.may(me)) strike(me.kind.run * .8 * pace());
        else {
            // On it comes, one step at a time, with the others behind it.
            me.legs.go(target.posX, target.posY, target.posZ, g > 7 ? me.kind.run * pace() : me.kind.walk * 1.1, 2.4 + me.width / 2);
            me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
            waited++;
            // Too far off to use his turn: somebody else may have it.
            if (g > 6) me.band.done(me);
        }
    }

    private void duel(double g) {
        boolean guards = !me.kind.id.equals("hollow armour");
        if (guards) {
            if (--guardFor < -26 - r.nextInt(30)) {
                guardFor = 26 + r.nextInt(36);
                guardedNow = 0;
            }
            me.guard = guardFor > 0 && g < 5 && !me.band.hasTurn(me);
        }
        if (me.kind.boss) stages();
        if (me.acting()) return;
        if (backing > 0) {
            backOff(2.6);
            return;
        }
        if (g > 9 && !me.band.hasTurn(me)) {
            come();
            return;
        }
        if (answers > 0) answers--;
        if (answers > 0 && g < 3 || me.band.may(me)) strike(me.kind.run * pace() * (g > 3 ? 1.2 : .85));
        else circle(me.kind.stand, me.kind.walk * 1.2);
    }

    private void brute(double g) {
        stages();
        if (me.acting()) return;
        Foe.Move m = choose(g);
        if (m != null && me.facing(target.posX - me.posX, target.posZ - me.posZ) > .8) {
            if (!inView() && called == 0) {
                called = 10;
                me.sound("attack", .9f);
            }
            if (called > 1) called--;
            else if (roomFor(m)) {
                called = 0;
                me.legs.stop();
                me.begin(m);
                return;
            }
        }
        me.legs.go(target.posX, target.posY, target.posZ, (g > 6 ? me.kind.run : me.kind.walk * 1.4) * pace(), 1.1 + me.width / 2);
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
    }

    /** The big ones say so when they have had about enough, and mean it more from then on. */
    private void stages() {
        float h = me.getHealth() / me.kind.health;
        int now = h > .66f ? 0 : h > .33f ? 1 : 2;
        if (now > stage) {
            stage = now;
            me.sound("alert", .9f);
            // Once is enough. The second time it is past caring who hears it.
            if (now == 1 && has("roar")) me.begin("roar");
        }
    }

    private void pack(double g) {
        if (backing > 0) {
            // Straight through and out the other side.
            backing--;
            double dx = me.posX - target.posX, dz = me.posZ - target.posZ;
            me.legs.drift(dx - dz * orbit * .6, dz + dx * orbit * .6, me.kind.run * .8 * pace());
            faceWalk();
            return;
        }
        if (g > 12 && !me.band.hasTurn(me)) {
            me.legs.go(target.posX, target.posY, target.posZ, me.kind.run * pace(), 6);
            faceWalk();
            return;
        }
        if (waited > 20 && me.band.may(me) && strike(me.kind.run * pace())) return;
        waited++;
        if (--orbitFor < 0) {
            orbitFor = 50 + r.nextInt(80);
            if (r.nextInt(3) == 0) orbit = -orbit;
            if (r.nextInt(5) == 0 && has("howl") && g > 5) {
                me.begin("howl");
                me.sound("howl", 1);
                return;
            }
        }
        double a = Math.atan2(me.posZ - target.posZ, me.posX - target.posX) + orbit * .55, k = me.kind.stand + (me.getEntityId() % 3) * .7;
        me.legs.go(target.posX + Math.cos(a) * k, target.posY, target.posZ + Math.sin(a) * k, (g > me.kind.stand + 2 ? me.kind.run : 3.6) * pace(), .3);
        if (me.legs.stuck()) orbit = -orbit;
        faceWalk();
    }

    private void charge(double g) {
        Foe.Move m = me.kind.moves.get(0);
        if (charge == 0) {
            waited++;
            me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
            boolean clear = g > 4.5 && g < 15 && sees && Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, target.posX, target.posZ, 0, 1, false);
            if (clear && waited > 16 && me.facing(target.posX - me.posX, target.posZ - me.posZ) > .95 && me.band.may(me)) {
                charge = 1;
                chargeFor = 0;
                // From as far off as it begins.
                Foes.noise(me.worldObj, me.kind.voice + ".attack", me.posX, me.posY + 1, me.posZ, 1.8f, 1);
                Foes.tell(me, "glint", null);
                me.legs.stop();
                if (has("paw")) {
                    // Its whole body says so. When it has done, it comes.
                    me.begin("paw");
                    chargeFor = 18;
                }
                return;
            }
            if (g < 4.5) {
                me.legs.drift(me.posX - target.posX, me.posZ - target.posZ, 3.6);
                faceWalk();
                if (g < 1.4 && waited > 24) {
                    waited = 0;
                    me.begin(m);
                }
            } else if (!clear) me.legs.go(target.posX, target.posY, target.posZ, 3.4, 7);
            else me.legs.stop();
            return;
        }
        chargeFor++;
        if (charge == 1) {
            // Paws the ground: this is the time to think about where to be.
            me.legs.stop();
            me.extra = Math.min(1, chargeFor / 16f);
            me.turn(me.yawTo(target.posX, target.posZ), 260);
            if (chargeFor > 17) {
                charge = 2;
                chargeFor = 0;
                chargeYaw = me.rotationYaw;
            }
            return;
        }
        me.extra = 1;
        boolean ahead = me.facing(target.posX - me.posX, target.posZ - me.posZ) > .3;
        if (ahead) chargeYaw += MathHelper.clamp_double(MathHelper.wrapAngleTo180_double(me.yawTo(target.posX, target.posZ) - chargeYaw), -2.6, 2.6);
        me.rotationYaw = (float) chargeYaw;
        double a = Math.toRadians(chargeYaw), x = -Math.sin(a), z = Math.cos(a), v = Math.min(me.kind.run, 3 + chargeFor * .8);
        // Straight into a tree, if there is one: it does not look where it is going.
        boolean wall = chargeFor > 5 && !Ways.straight(me.worldObj, me.posX, me.posY, me.posZ, me.posX + x * (.7 + me.width / 2), me.posZ + z * (.7 + me.width / 2), 0, 1, true);
        me.legs.vx = x * v;
        me.legs.vz = z * v;
        me.legs.drift(x, z, v);
        if (wall && Ways.solid(me.worldObj, me.posX + x * (.9 + me.width / 2), me.posY + 1.2, me.posZ + z * (.9 + me.width / 2))) {
            charge = 0;
            waited = 0;
            me.extra = 0;
            me.legs.shove(-x * 5, -z * 5);
            me.shatter();
            return;
        }
        if (ahead && g < .55) {
            me.begin(m);
            me.actTime = me.act.strike - .05f;
            charge = 0;
            waited = 0;
        } else if (chargeFor > 46 || !ahead && chargeFor > 8 && g > 3.5 || wall) {
            charge = 0;
            waited = 0;
            pause = 14;
            me.band.done(me);
        }
        if (charge == 0) me.extra = 0;
    }

    private void shamble(double g) {
        Foe.Move m = choose(g);
        if (m == null) called = 0;
        else if (!inView() && called == 0) {
            called = 1;
            me.sound("attack", .9f);
        }
        if (m != null && me.facing(target.posX - me.posX, target.posZ - me.posZ) > .8 && (inView() || ++called > 14) && roomFor(m)) {
            called = 0;
            me.legs.stop();
            me.begin(m);
            return;
        }
        me.legs.go(target.posX, target.posY, target.posZ, me.kind.run * pace() * (1 + .2 * Math.sin(me.ticksExisted * .23)), .5 + me.width / 2);
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
    }

    /** Looks for somewhere better to stand: with a line to us, not too near, not too far to go. */
    private void seek(double near, double most) {
        double best = -1e9, hx = me.posX - target.posX, hz = me.posZ - target.posZ, here = Math.atan2(hz, hx);
        for (int i = 0; i < 14; i++) {
            double a = here + (r.nextDouble() - .5) * (i < 8 ? 1.8 : 5), k = near + r.nextDouble() * (most - near), x = target.posX + Math.cos(a) * k, z = target.posZ + Math.sin(a) * k;
            int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z), feet = (int) Math.round(me.posY * 8);
            // On our own floor first: from higher up the first thing it would find is the ceiling, or a bough.
            int s = Ways.stand(me.worldObj, ix, iz, feet, 1, 6, 0, 2);
            if (s == Ways.NO) s = Ways.stand(me.worldObj, ix, iz, feet, 5, 0, 0, 2);
            if (s == Ways.NO) continue;
            double y = s / 8.0;
            if (Ways.water(MathHelper.floor_double(x), MathHelper.floor_double(y + .6), MathHelper.floor_double(z))) continue;
            double way = Math.sqrt(Legs.sq(x - me.posX, z - me.posZ));
            double score = -way * .5 + Math.min(3, y - target.posY) * .8 - Math.sqrt(Legs.sq(x - me.homeX, z - me.homeZ)) * .08;
            if (Ways.sees(me.worldObj, x, y + me.height * .8, z, target.posX, target.posY + 1.2, target.posZ)) score += 14;
            for (EntityFoe o : me.band.all) if (o != me && Legs.sq(o.posX - x, o.posZ - z) < 6) score -= 4;
            if (me.kind.fear > 0 && Shots.hot(x, y, z, .5) != null) score -= 30;
            if (score > best) {
                best = score;
                spotX = x;
                spotY = y;
                spotZ = z;
            }
        }
        if (best == -1e9) {
            // Nowhere. Then from here.
            spotX = me.posX;
            spotY = me.posY;
            spotZ = me.posZ;
        }
        spotFor = 60 + r.nextInt(60);
    }

    private void ranged(double g) {
        double near = me.kind.stand * .65, most = me.kind.stand * 1.35;
        spotFor--;
        if (g < 1.4) {
            Foe.Move m = choose(g);
            if (m != null) {
                me.begin(m);
                spotFor = 0;
                return;
            }
        }
        boolean moving = spotX != 0 && Legs.sq(spotX - me.posX, spotZ - me.posZ) > 1;
        if (spotFor <= 0 || !moving && (me.ticksExisted % 10 == 0 && (g < near * .7 || g > most + 6) || !sees && spotFor < 40) || moving && me.legs.stuck()) {
            seek(near, most);
            moving = Legs.sq(spotX - me.posX, spotZ - me.posZ) > 1;
        }
        // It does not go on walking to the best place there is while it could be shooting from a good one.
        if (moving && (g < near * .75 || !sees || g > most + 3 || spotFor > 80)) {
            me.legs.go(spotX, spotY, spotZ, me.kind.run * pace(), .7);
            face(g > 5);
            waited++;
            me.band.done(me);
            return;
        }
        // Little steps from side to side: it is not a target.
        if (--orbitFor < 0) {
            orbitFor = 16 + r.nextInt(30);
            orbit = r.nextInt(3) - 1;
        }
        if (orbit == 0) me.legs.stop();
        else me.legs.drift(-(target.posZ - me.posZ) * orbit, (target.posX - me.posX) * orbit, 1.7);
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
        waited++;
        // A turn is for shooting. Whoever sees nobody has no use for one, and somebody else may have.
        if (!sees) me.band.done(me);
        if (sees && me.band.may(me)) {
            Foe.Move m = choose(g);
            if (m != null && me.facing(target.posX - me.posX, target.posZ - me.posZ) > .95 && (inView() || roomFor(m, g))) {
                me.legs.stop();
                me.begin(m);
            } else if (++turnFor > 60) {
                turnFor = 0;
                me.band.done(me);
            }
        }
    }

    private void imp(double g) {
        if (g < 1.3 || g < 3 && waited > 40) {
            Foe.Move m = choose(g);
            if (m != null && me.band.may(me)) {
                me.begin(m);
                spotFor = 0;
                return;
            }
        }
        // With nothing to throw it has to come in, once in a while.
        if (waited > 70 && sees && me.kind.move("throw") == null && me.band.may(me)) {
            strike(me.kind.run * pace());
            return;
        }
        if (spotX == 0 || me.legs.there() || spotFor-- <= 0 || me.legs.stuck()) {
            if (sees && waited > 14 && me.facing(target.posX - me.posX, target.posZ - me.posZ) > .9) {
                Foe.Move m = choose(g);
                if (m != null && me.band.may(me)) {
                    if (!inView() && !roomFor(m, g)) {
                        // Somebody else's turn, until it lands by itself.
                        me.band.done(me);
                        return;
                    }
                    me.legs.stop();
                    me.begin(m);
                    waited = 0;
                    spotFor = 0;
                    return;
                }
            }
            if (spotFor <= 0 || me.legs.stuck()) {
                seek(5, 10);
                spotFor = 26 + r.nextInt(20);
            }
        }
        waited++;
        me.legs.go(spotX, spotY, spotZ, me.kind.run * pace(), .4);
        if (me.legs.there()) me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
        else faceWalk();
    }

    private void drum(double g) {
        int friends = 0;
        double fx = 0, fz = 0;
        for (EntityFoe o : me.band.all)
            if (o != me && o.aware && !o.isDead) {
                friends++;
                fx += o.posX;
                fz += o.posZ;
            }
        if (friends == 0) {
            // Nobody left to drum for. He puts up his hands, more or less.
            if (since > 10) {
                me.sound("flee", 1);
                Foes.noise(me.worldObj, "drum.stop", me.posX, me.posY + 1, me.posZ, 1, 1);
                go(At.FLEE);
            }
            return;
        }
        if (g < 1.5) {
            Foe.Move m = choose(g);
            if (m != null) {
                me.begin(m);
                return;
            }
        }
        if (g < 7) {
            if (spotFor-- <= 0 || me.legs.there()) seek(11, 17);
            me.legs.go(spotX, spotY, spotZ, me.kind.run, .7);
            faceWalk();
            return;
        }
        double x = fx / friends - target.posX, z = fz / friends - target.posZ, l = Math.max(.5, Math.sqrt(x * x + z * z)), far = me.kind.stand;
        if (g < far - 4 || g > far + 6 || !sees) {
            me.legs.go(target.posX + x / l * far, target.posY, target.posZ + z / l * far, me.kind.run * .8, 2.5);
            if (!me.legs.there() && !me.legs.stuck()) {
                faceWalk();
                return;
            }
        }
        me.legs.stop();
        me.turn(me.yawTo(target.posX, target.posZ), me.kind.turn);
        me.begin("drum");
        if (beat <= 1) beat = 880;
        me.band.drum();
    }
}
