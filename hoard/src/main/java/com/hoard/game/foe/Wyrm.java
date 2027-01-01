package com.hoard.game.foe;

import com.hoard.engine.cast.Bulk;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Part;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.game.Deeds;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.rpg.Beaten;
import com.hoard.rpg.Foe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * What the four great dragons have in common. A dragon is too big for paths and too heavy to be shoved: it goes where its nose points, over
 * the floor of its own lair, which it knows by heart. It wakes, fights through three acts that begin at two thirds and one third of its
 * health, loses pieces of itself, lies down when its poise is gone, and takes its time about dying.
 */
abstract class Wyrm extends Mind {
    /** The lair: its middle and how far it goes. */
    final double cx, cy, cz, far;
    /** 0 asleep, then 1 to 3; -1 on its way back to where it sleeps. */
    int act;
    /** How fast it goes forward now, and wants to. */
    double going, wants;
    private double slide;
    /** For each part of it that can come off, the harm it has taken. */
    private float[] beaten;
    private Part[] parts;
    private Floor floor;
    int rest;
    /** Blows since it last stopped to get its breath. */
    private int tired;
    private int alone;
    private float waking;
    private final Map<String, Integer> again = new HashMap<String, Integer>();
    /** Its solid mass, worked out here without a picture, and whether that is as of this tick. */
    private Role self;
    private float[][] bulk;
    private int bulkAt = -1;
    private final Motion motion = new Motion();
    /** Ticks somebody has been in under it, and ticks left of springing back from that. */
    private int crowded, springs, cleared;
    /** For how many ticks somebody has been right up against its body. */
    private int pressed;
    /** How long it has not struck at anybody. */
    int idle;
    /** To its right, blocks a second. */
    double across;
    /** How fast it really goes sideways: it leans into it and out of it again. */
    private double aside;
    /** Seconds until it gives up on somebody who only stands outside and shoots. */
    private int outside;

    Wyrm(EntityFoe me, double cx, double cy, double cz, double far) {
        super(me);
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.far = far;
        me.noClip = true;
        me.setEntityBoundingBox(me.getEntityBoundingBox());
    }

    // ---- what each of them says for itself

    /** What to do now that it is free to. Begin a move, or set {@link #wants} and turn. */
    abstract void fight(double d, double side);

    /** During one of its moves, every tick. */
    abstract void during(String act, float time);

    /** An act begins: 2 or 3. */
    abstract void turned(int act);

    /** One of its parts has just come off. */
    void lostPart(String name) {
    }

    /** Seconds its dying takes, by its body's own clock. */
    abstract double dies();

    /** In the middle of something that is no move: out of reach on its way, or running. */
    boolean busy() {
        return false;
    }

    // ---- asleep and awake

    /** How near somebody can come before it opens an eye. */
    double wakesAt() {
        return 15;
    }

    void wake(Entity who) {
        if (act != 0) return;
        act = 1;
        target = who;
        at = At.FIGHT;
        me.aware = true;
        me.mood = Motion.STAND;
        NBTTagCompound page = who instanceof EntityPlayerMP ? page((EntityPlayerMP) who) : new NBTTagCompound();
        // The whole of it only once. Whoever comes back wants to get on with it.
        boolean met = page.getBoolean(me.kind.id + " met");
        page.setBoolean(me.kind.id + " met", true);
        me.begin(met || !has("wake") ? "roar" : "wake");
        waking = met ? 0 : me.act.strike;
        me.safe = !met;
        me.sound("roar", 1);
        rest = 8;
    }

    static NBTTagCompound page(EntityPlayerMP p) {
        return com.hoard.game.coop.Country.page(p, "dragons");
    }

    /** Whoever was here has gone. It goes back to where it was lying, and is itself again by the time it gets there. */
    private void homeward() {
        act = -1;
        leaves();
        me.aware = false;
        me.drop();
        me.safe = true;
        going = wants = 0;
        alone = 0;
        Shots.clear(me);
    }

    /** It is about to walk home, on its feet and where it can be seen. */
    void leaves() {
    }

    private void walkHome() {
        me.setHealth(Math.min(me.kind.health, me.getHealth() + me.kind.health / 400));
        EntityPlayer p = nearest();
        if (p != null && Math.sqrt(Legs.sq(p.posX - cx, p.posZ - cz)) < far - 5) {
            act = 0;
            me.safe = false;
            wake(p);
            return;
        }
        double d = Math.sqrt(Legs.sq(me.homeX - me.posX, me.homeZ - me.posZ));
        if (d < 1.6 || ++alone > 400) {
            wants = 0;
            me.turn(me.homeYaw, 90);
            if (Math.abs(MathHelper.wrapAngleTo180_float(me.homeYaw - me.rotationYaw)) < 6 || alone > 400) calm();
        } else {
            me.turn(me.yawTo(me.homeX, me.homeZ), 90);
            wants = 3.5;
        }
        go();
    }

    /** It curls up again as if nothing had been. */
    void calm() {
        act = 0;
        at = At.IDLE;
        me.aware = false;
        target = null;
        me.drop();
        me.setHealth(me.kind.health);
        me.poise = me.kind.poise;
        me.safe = false;
        alone = 0;
        me.lost = 0;
        beaten = null;
        going = wants = 0;
        again.clear();
        me.setPosition(me.homeX, me.homeY, me.homeZ);
        me.rotationYaw = me.homeYaw;
        me.mood = Motion.SLEEP;
        crowded = springs = 0;
        buffets = false;
        across = aside = 0;
        Shots.clear(me);
    }

    // ---- told by its body

    @Override
    void hurt(Blow b) {
        if (act == 0 && b.from != null) wake(b.from);
    }

    @Override
    void guarded(Blow b) {
    }

    @Override
    void enough() {
    }

    @Override
    void brokenUp() {
        buffets = false;
        going = wants = 0;
        rest = 10;
    }

    @Override
    void upAgain() {
        rest = 6;
    }

    @Override
    void strikes(Foe.Move m) {
        // What a move lets go of is each dragon's own business: see during.
        if (m.ring > 0) {
            double a = Math.toRadians(me.rotationYaw);
            Shots.ring(me, me.posX - Math.sin(a) * 2.6, me.posY, me.posZ + Math.cos(a) * 2.6, m.ring, me.blow(m, .8f));
        }
    }

    @Override
    void landed(Blow.Outcome o, Blow b, EntityPlayerMP p) {
    }

    @Override
    void finished(Foe.Move m) {
        if (m == null) {
            me.safe = false;
            waking = 0;
            return;
        }
        rest(m.act, m.rest);
        tired++;
        rest = Math.max(rest, (int) (14 - act * 3 + r.nextInt(10)));
    }

    @Override
    void friendFell(EntityFoe f) {
    }

    @Override
    void hearOf(Entity who, int in) {
    }

    /** What a blow here is worth, and whether anything has come off. */
    void struck(Blow b) {
        if (parts == null) {
            Role role = Roles.of(me.kind.id);
            parts = role instanceof Part.Has ? ((Part.Has) role).parts() : new Part[0];
        }
        if (beaten == null) beaten = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            Part p = parts[i];
            if (!p.name.equals(b.part) || p.breaks > 0 && (me.lost >> i & 1) != 0) continue;
            b.harm *= p.worth;
            b.poise *= Math.max(.6f, p.worth);
            if (p.breaks <= 0) return;
            beaten[i] += b.harm;
            if (beaten[i] < p.breaks * me.kind.health) return;
            me.lost |= 1 << i;
            NBTTagCompound t = new NBTTagCompound();
            t.setString("part", p.name);
            Vec3 w = b.way == null ? new Vec3(0, 0, 1) : b.way;
            t.setFloat("wx", (float) w.xCoord * 6);
            t.setFloat("wz", (float) w.zCoord * 6);
            Foes.tell(me, "part", t);
            me.sound("hurt", .8f);
            if (me.foot.gives()) me.poise -= me.kind.poise * .5f;
            if (me.poise > 0 && !me.isBroken()) {
                me.drop();
                if (has("reel")) me.begin("reel");
            }
            lostPart(p.name);
            return;
        }
    }

    @Override
    boolean lastGasp(Blow b) {
        me.dying = 0;
        EntityPlayerMP who = winner();
        com.hoard.game.fight.Downs.all(me.worldObj);
        // From here on it is beaten, whether or not anybody stays to watch.
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP) page((EntityPlayerMP) p).setBoolean(Beaten.beaten(me.kind.id), true);
        me.aware = false;
        going = wants = 0;
        Shots.clear(me);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("kind", me.kind.id);
        Foes.tell(me, "slain", t);
        me.sound("die", 1);
        return true;
    }

    /** It has been dead for a while already. */
    boolean gone;

    @Override
    void dying() {
        settle();
        if (me.dying >= dies()) won();
    }

    /** Whoever struck it last, and failing that whoever is there, even lying down. */
    private EntityPlayerMP winner() {
        if (me.by != null) return me.by;
        for (EntityPlayer p : me.worldObj.playerEntities) if (p instanceof EntityPlayerMP) return (EntityPlayerMP) p;
        return null;
    }

    /** It is over, and everybody is told, once: when it has finished dying, or sooner if nobody is there any more to see that. */
    void won() {
        if (gone) return;
        if (Lairs.onlyDreamt(me)) {
            gone = true;
            return;
        }
        EntityPlayerMP who = winner();
        if (who == null) return;
        gone = true;
        // Whoever was there has won, and it is dead for everybody else as well.
        for (EntityPlayer o : me.worldObj.playerEntities) if (o instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            page(p).setBoolean(Beaten.dead(me.kind.id), true);
            Foes.reward(p, me);
            Deeds.tell(p, Deeds.KILLED, me.kind.id);
            Lairs.tell(p, me.kind.id);
            if (!spokenFor()) Deeds.tell(p, Deeds.FREED, me.kind.id);
        }
    }

    /** Whether somebody else has told everybody already that it is over. */
    boolean spokenFor() {
        return false;
    }

    // ---- every tick

    @Override
    void tick() {
        since++;
        if (floor == null) floor = new Floor(me, cx, cy, cz, far + 2);
        eyes();
        me.mayTurn = act > 0 ? hemmed() : 99;
        if (act == 0) {
            me.mood = Motion.SLEEP;
            EntityPlayer p = nearest();
            if (p != null && p.getDistanceToEntity(me) < wakesAt() && Math.abs(p.posY - me.posY) < 9) wake(p);
            settle();
            return;
        }
        if (act < 0) {
            walkHome();
            return;
        }
        EntityPlayer p = nearest();
        double out = p == null ? 999 : Math.sqrt(Legs.sq(p.posX - cx, p.posZ - cz));
        if (out > far + 5) {
            if (++alone > 110) {
                homeward();
                return;
            }
        } else alone = 0;
        if (p != null) {
            if (me.lure != null && me.lureLeft > 0) target = me.lure;
            else if (me.worldObj.playerEntities.size() < 2 || !(target instanceof EntityPlayer) || !fair(target)) target = p;
            // It turns to somebody else between two blows and not in the middle of one, and not at every step anybody takes.
            else if (me.ticksExisted % 40 == 0 && !me.acting()) target = pick() == null ? p : pick();
        }
        if (me.isBroken() || target == null) {
            wants = 0;
            go();
            return;
        }
        int now = me.getHealth() > me.kind.health * .66f ? 1 : me.getHealth() > me.kind.health * .33f ? 2 : 3;
        idle = me.move != null ? 0 : idle + 1;
        // Nothing has been in reach for a long while: then it does not matter what it did last.
        if (idle == 70) again.clear();
        if (me.acting()) {
            if (waking > 0 && me.actTime > waking) me.safe = false;
            if (me.move == null) wants = 0;
            across = 0;
            // Only the beat of its wings that was begun for it. If that was cut short, the next one is for something else.
            buffets &= me.act.name.equals("takeoff");
            if (buffets) buffet();
            else during(me.act.name, me.actTime);
            go();
            return;
        }
        buffets = false;
        if (!busy()) me.safe = false;
        if (now > act && !busy()) {
            act = now;
            again.clear();
            rest = 10;
            me.drop();
            me.begin("roar");
            me.sound("roar", 1 - .05f * act);
            turned(act);
            go();
            return;
        }
        double d = Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ)), side = MathHelper.wrapAngleTo180_float(me.yawTo(target.posX, target.posZ) - me.rotationYaw);
        outside = out > far - 1 && out < far + 6 ? outside + 1 : 0;
        if (springs > 0) {
            springs--;
            me.turn(me.yawTo(target.posX, target.posZ), 220);
            wants = springs > 2 ? -15 : -3;
            going = Math.min(going, wants * (springs > 7 ? .4 : .8));
            across = 0;
            go();
            if (springs == 0) Foes.noise(me.worldObj, me.kind.voice + ".land", me.posX, me.posY, me.posZ, 1.4f, 1);
            return;
        }
        // It does not have people under its belly. It is not a barn.
        // But not every other moment either: whoever has come in close has earned a blow or two for it.
        cleared--;
        crowded = d < stands() - 5 || under(target) ? crowded + 1 : Math.max(0, crowded - 1);
        // And nobody gets to stand with his face in its side for longer than a breath or two, whatever it did last.
        pressed = Math.min(from("chest", target), Math.min(from("belly", target), from("haunches", target))) < 2.1 ? pressed + 1 : Math.max(0, pressed - 2);
        if (busy()) crowded = pressed = 0;
        if ((crowded > 3 && cleared <= 0 || pressed > 30) && getsClear()) {
            crowded = pressed = 0;
            cleared = 60;
            go();
            return;
        }
        across = 0;
        if (!busy() && tired >= 1 + act && rest > 0 && d < stands() + 5 && has("pant")) {
            // Even they have to breathe. This is when to have been standing in the right place.
            tired = 0;
            rest = 6;
            me.begin("pant");
            go();
            return;
        }
        fight(d, side);
        go();
    }

    /** From its middle to whoever it is after. */
    double dist() {
        return target == null ? 99 : Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ));
    }

    /** How far in front of its middle it likes us: where it can see us, and we it. */
    double stands() {
        return 13;
    }

    /** Somebody is in too close. Either something comes down on them, or it goes back a length. */
    boolean getsClear() {
        double a = Math.toRadians(me.rotationYaw);
        boolean room = floor.wide(me.posX + Math.sin(a) * 6, me.posZ - Math.cos(a) * 6) && floor.wide(me.posX + Math.sin(a) * 9, me.posZ - Math.cos(a) * 9);
        String heavy = has("stomp") ? "stomp" : has("stamp") ? "stamp" : null;
        if (heavy != null && ready(heavy) && r.nextInt(4) == 0) {
            does(heavy);
            return true;
        }
        if (has("takeoff") && (!room || r.nextInt(2) == 0)) {
            // One great beat of both wings, and it is not the dragon that has moved.
            buffets = true;
            me.begin("takeoff");
            me.sound("alert", 1.1f);
            return true;
        }
        if (!room || behind() || trodden()) return false;
        springs = 9;
        Foes.noise(me.worldObj, me.kind.voice + ".wing", me.posX, me.posY + 1, me.posZ, 2, .7f);
        return true;
    }

    private boolean buffets;

    /**
     * Whoever never leaves its feet would never see it come at him with all of itself. So now and then it makes the room it needs for that, in
     * one long leap back. Whoever goes after it at once gets there before it has set itself; whoever stands and looks, or drinks, does not.
     */
    boolean takesRun(double d, double from) {
        if (d > from || d < 5 || behind() || trodden()) return false;
        double a = Math.toRadians(me.rotationYaw), far = from + 4 - d;
        for (double k = 3; k <= far + 2; k += 1.5) if (!floor.wide(me.posX + Math.sin(a) * k, me.posZ - Math.cos(a) * k)) return false;
        springs = 4 + (int) Math.ceil(far / .72);
        rest("run", 11);
        Foes.noise(me.worldObj, me.kind.voice + ".wing", me.posX, me.posY + 1, me.posZ, 2, .6f);
        return true;
    }

    /** Anybody against any of it, not only the one it is after: how fast it may turn for them, in degrees a tick. */
    private float hemmed() {
        double most = 99;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            double d = Math.sqrt(Legs.sq(p.posX - me.posX, p.posZ - me.posZ));
            if (d > 16 || Math.abs(p.posY - me.posY) > 6 || !fair(p)) continue;
            double off = from("", p);
            // Whoever is right under its head or in among its legs is let out first: its head must not come round after him as fast as he goes.
            if (off < 1.7) most = Math.min(most, Math.max(.2, Math.max(1.1, 14 / Math.max(3, d)) * Math.min(1, off / 1.1)));
        }
        return (float) most;
    }

    /** Somebody is where it would come down if it sprang back. It has a tail for those. */
    private boolean behind() {
        for (EntityPlayer p : me.worldObj.playerEntities) if (Legs.sq(p.posX - me.posX, p.posZ - me.posZ) < 260 && fair(p) && Math.abs(MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw)) > 100) return true;
        return false;
    }

    /** Somebody stands beside it or in among its legs, where it would drag them over him if it went back in a hurry. */
    private boolean trodden() {
        double a = Math.toRadians(me.rotationYaw);
        for (EntityPlayer p : me.worldObj.playerEntities) {
            double dx = p.posX - me.posX, dz = p.posZ - me.posZ, x = -dx * Math.cos(a) - dz * Math.sin(a), z = dx * Math.sin(a) - dz * Math.cos(a);
            if (z > -4.5 && z < 12 && Math.abs(x) < 4.5 && Math.abs(p.posY - me.posY) < 4 && fair(p)) return true;
        }
        return false;
    }

    /** Wind, and nothing worse: whoever is in front of it or under it is carried back to where it can see them. */
    private void buffet() {
        float s = me.act.strike;
        me.turn(me.yawTo(target.posX, target.posZ), 160);
        wants = me.actTime < s ? 0 : -7;
        if (me.actTime < s || me.actTime >= s + .05f) return;
        buffets = false;
        Foes.noise(me.worldObj, me.kind.voice + ".wing", me.posX, me.posY + 1, me.posZ, 2, .7f);
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("reach", (float) stands());
        Foes.tell(me, "buffet", t);
        going = -8;
        springs = 6;
        me.drop();
    }

    // ---- how much room it takes up

    /** x0 y0 z0 x1 y1 z1 of each solid piece of it as it is now, in its own space; null if nobody has said. */
    float[][] bulk() {
        if (self == null) {
            // One of our own: it has scratch paper of its own, and the one that is drawn is using that.
            Role said = Roles.of(me.kind.id);
            self = said;
            try {
                java.lang.reflect.Constructor<?> c = said.getClass().getDeclaredConstructor();
                c.setAccessible(true);
                self = (Role) c.newInstance();
            } catch (Exception e) {
                com.hoard.game.Hoard.LOG.warn("no second " + me.kind.id + ": " + e);
            }
        }
        if (!(self instanceof Bulk)) return null;
        if (bulkAt == me.ticksExisted) return bulk;
        bulkAt = me.ticksExisted;
        motion.time = me.ticksExisted / 20f;
        motion.act = me.act;
        motion.actTime = me.actTime;
        motion.dead = me.dying;
        motion.broken = me.isBroken() ? 1 : 0;
        // They hold their heads low once they have seen us, and that is where the head must be hit.
        motion.alert = me.aware ? 1 : 0;
        motion.lookYaw = me.lookYaw;
        motion.lookPitch = me.lookPitch;
        motion.mood = me.mood;
        motion.lost = me.lost;
        motion.extra = me.extra;
        return bulk = ((Bulk) self).bulk(motion, bulk);
    }

    /** How far somebody is from that piece of it, along the ground and up or down: 0 is touching. */
    double from(String piece, Entity p) {
        float[][] all = bulk();
        if (all == null) return 99;
        String[] names = ((Bulk) self).bulks();
        double a = Math.toRadians(me.rotationYaw), dx = p.posX - me.posX, dz = p.posZ - me.posZ, x = -dx * Math.cos(a) - dz * Math.sin(a), z = dx * Math.sin(a) - dz * Math.cos(a), y = p.posY - me.posY, best = 99;
        for (int i = 0; i < names.length; i++) {
            if (!names[i].startsWith(piece)) continue;
            float[] b = all[i];
            double ox = Math.max(0, Math.max(b[0] - x, x - b[3])), oz = Math.max(0, Math.max(b[2] - z, z - b[5])), oy = Math.max(0, Math.max(b[1] - y - 1.8, y - b[4]));
            best = Math.min(best, Math.sqrt(ox * ox + oz * oz + oy * oy));
        }
        return best;
    }

    private boolean under(Entity p) {
        float[][] all = bulk();
        if (all == null || p.posY > me.posY + 4) return false;
        String[] names = ((Bulk) self).bulks();
        double a = Math.toRadians(me.rotationYaw), dx = p.posX - me.posX, dz = p.posZ - me.posZ, x = -dx * Math.cos(a) - dz * Math.sin(a), z = dx * Math.sin(a) - dz * Math.cos(a);
        for (int i = 0; i < names.length; i++) {
            float[] b = all[i];
            if ((names[i].equals("chest") || names[i].equals("belly") || names[i].equals("haunches")) && x > b[0] - 1.25 && x < b[3] + 1.25 && z > b[2] - 1.25 && z < b[5] + 1.25) return true;
        }
        return false;
    }

    @Override
    boolean touches(EntityPlayer p) {
        if (me.act == null) return false;
        String n = me.act.name;
        if (n.equals("bite") || n.equals("gore")) return from("head", p) < .8;
        if (n.equals("clawL") || n.equals("clawR")) return from("forefoot" + n.substring(4), p) < 1.5;
        if (n.equals("stomp") || n.equals("stamp") || n.equals("hammer")) return from("forefoot", p) < 1.9;
        return false;
    }

    @Override
    float toward(Foe.Move m) {
        return m.aside;
    }

    /** What all of it does with one of its plain blows: first it finds its distance, then it goes in with it. */
    void comesIn(Foe.Move m, float t) {
        if (m.throwing == 0 || t < me.act.strike - .22) measures(dist(), m.keeps);
        else throwsItself(t, m.throwing);
    }

    /** While it draws back it also finds the distance it wants to strike from, so that it is its head that arrives and not its chest. */
    void measures(double d, double best) {
        wants = me.actTime < me.act.strike ? MathHelper.clamp_double((d - best) * 2.6, -7, 6.5) : 0;
    }

    /** All of it goes forward this many blocks with the blow, and back again after. */
    void throwsItself(float t, double blocks) {
        float s = me.act.strike;
        if (t > s - .22 && t <= s + .03) going = wants = blocks * 4;
        else if (t > me.act.spent + .5) wants = -blocks * 1.2;
        else wants = 0;
    }

    /** Its eyes follow whoever it is after. */
    private void eyes() {
        float yaw = 0, pitch = 0;
        if (target != null && act > 0) {
            yaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(me.yawTo(target.posX, target.posZ) - me.rotationYaw), -80, 80);
            pitch = MathHelper.clamp_float((float) -Math.toDegrees(Math.atan2(target.posY + 1.2 - me.posY - me.height * .8, Math.max(1, me.getDistanceToEntity(target)))), -50, 60);
        }
        me.lookYaw += MathHelper.clamp_float((yaw - me.lookYaw) * .25f, -14, 14);
        me.lookPitch += MathHelper.clamp_float((pitch - me.lookPitch) * .25f, -10, 10);
    }

    /** It has been waiting for us to come out for long enough. */
    boolean bored() {
        return idle > 70;
    }

    /** Somebody has been standing out of its lair for this many ticks. */
    boolean teased() {
        return outside > 50;
    }

    private int circling = 1, circleFor;

    /** Between blows it walks round us, looking for the soft side. True while it is still getting its breath. */
    boolean prowls(double d, double from, double to, double speed) {
        if (rest <= 0) return false;
        rest--;
        if (--circleFor < 0) {
            circleFor = 40 + r.nextInt(60);
            circling = r.nextBoolean() ? 1 : -1;
        }
        // Always with its face to us. It goes round us sideways, as anything does that is thinking about it.
        me.turn(me.yawTo(target.posX, target.posZ), 130);
        wants = d > to ? speed * 2 : d < from ? -speed * 2.2 : 0;
        across = d < to + 2 ? speed * circling : 0;
        return true;
    }

    /**
     * Its tail comes round behind it, from its left to its right. Whoever is off the ground as it goes by never knew it was there.
     *
     * @param starts seconds at which it passes its left hind leg; takes: until it is past the right one
     */
    void tail(float t, double starts, double takes, double reach) {
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || p.isSpectator() || !p.isEntityAlive()) continue;
            double d = Math.sqrt(Legs.sq(p.posX - me.posX, p.posZ - me.posZ)), side = MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw);
            if (d > reach || Math.abs(side) < 80) continue;
            double when = starts + takes * (side < 0 ? (-side - 80) / 200 : .5 + (180 - side) / 200);
            if (t < when || t - .05 >= when || p.posY - ground(p.posX, p.posZ) > .45) continue;
            Blow b = me.blow(me.kind.move("tail"), 1);
            double a = Math.toRadians(me.yawTo(p.posX, p.posZ));
            // The way it was going, and away from it.
            b.way = new Vec3(-Math.cos(a) * .8 - Math.sin(a) * .6, 0, -Math.sin(a) * .8 + Math.cos(a) * .6).normalize();
            b.at = new Vec3(p.posX, p.posY + .8, p.posZ);
            Combat.strike((EntityPlayerMP) p, b);
        }
    }

    /** All of it runs into somebody, at this place in front of its middle. */
    boolean runsInto(Foe.Move m, double ahead, double wide) {
        double a = Math.toRadians(me.rotationYaw), x = me.posX - Math.sin(a) * ahead, z = me.posZ + Math.cos(a) * ahead;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || p.isSpectator() || !p.isEntityAlive() || p.posY > me.posY + 3.5 || p.posY < me.posY - 2 || Legs.sq(p.posX - x, p.posZ - z) > wide * wide) continue;
            Blow b = me.blow(m, 1);
            // Out of its way to one side, not along in front of it to be hit again.
            double s = MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw) < 0 ? -1 : 1;
            b.way = new Vec3(-Math.sin(a) * .5 - Math.cos(a) * .85 * s, 0, Math.cos(a) * .5 - Math.sin(a) * .85 * s).normalize();
            b.at = new Vec3(p.posX, p.posY + .9, p.posZ);
            Combat.strike((EntityPlayerMP) p, b);
            return true;
        }
        return false;
    }

    /** Something comes up, or down, near whoever it is after: where they will be in a moment, or anywhere round about. */
    void under(String kind, double within, double lead, double wait, double wide, Foe.Move m) {
        double x = target.posX + Shots.goingX(target) * lead, z = target.posZ + Shots.goingZ(target) * lead;
        double[] p = within <= 0 && open(x, z) ? new double[]{x, ground(x, z), z} : about(target.posX, target.posZ, Math.max(1, within));
        Shots.erupt(me, kind, p[0], p[1], p[2], wait, wide, me.blow(m, 1));
    }

    boolean ready(String move) {
        Integer a = again.get(move);
        return a == null || me.ticksExisted >= a;
    }

    void rest(String move, double seconds) {
        again.put(move, me.ticksExisted + (int) (seconds * 20));
    }

    void does(String move) {
        Foe.Move m = me.kind.move(move);
        if (m == null) return;
        me.begin(m);
    }

    /** Turns towards somebody, and walks if it is told to. */
    void face(double speed, float turn) {
        me.turn(me.yawTo(target.posX, target.posZ), turn);
        wants = speed;
    }

    /** Whether it could stand there. */
    boolean open(double x, double z) {
        return floor.open(x, z);
    }

    /** Whether all of it has room there. */
    boolean roomy(double x, double z) {
        return floor.roomy(x, z);
    }

    /** That place, or the nearest to it where all of it has room. */
    double[] room(double x, double z) {
        for (double out = 0; out < 20; out++) for (int i = 0; i < (out == 0 ? 1 : 16); i++) {
            double a = i * Math.PI / 8, nx = x + Math.cos(a) * out, nz = z + Math.sin(a) * out;
            if (floor.roomy(nx, nz)) return new double[]{nx, nz};
        }
        return new double[]{cx, cz};
    }

    double ground(double x, double z) {
        return floor.high(x, z);
    }

    /** Whether there is stone between its chest, if it stood there, and whoever it is after. */
    boolean walled(double x, double z) {
        return !Ways.blow(me.worldObj, x, me.posY + 2.5, z, target.posX, target.posY + 1, target.posZ);
    }

    /** Somebody has a pillar between himself and it: it goes round that, to whichever side he can sooner be seen from. False if it is no use. */
    boolean round(double speed) {
        double a = Math.toRadians(me.rotationYaw);
        for (double off = 2; off <= 8; off += 1.5) for (int i = -1; i <= 1; i += 2) {
            // The side it has begun with first, or it stands there and cannot make up its mind.
            double s = i < 0 ? circling : -circling, x = me.posX - Math.cos(a) * off * s, z = me.posZ - Math.sin(a) * off * s;
            if (!floor.roomy(x, z) || walled(x, z)) continue;
            circling = s > 0 ? 1 : -1;
            circleFor = 30;
            me.turn(me.yawTo(target.posX, target.posZ), 130);
            wants = 0;
            across = speed * s;
            return true;
        }
        return false;
    }

    /** Somewhere in the lair within so far of there, or there. */
    double[] about(double x, double z, double within) {
        for (int i = 0; i < 12; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * within, px = x + Math.cos(a) * d, pz = z + Math.sin(a) * d;
            if (floor.open(px, pz)) return new double[]{px, floor.high(px, pz), pz};
        }
        return new double[]{x, floor.high(x, z), z};
    }

    /** True if something was in the way last time it moved. */
    boolean blocked;

    /** Forward, as fast as it has got to, and round whatever stands there. */
    void go() {
        going += MathHelper.clamp_double(wants - going, -1.4, .9);
        // Whatever it is doing, it does not back over anybody faster than he can get out from between its legs.
        if (going < -1.6 && trodden()) going = -1.6;
        blocked = false;
        aside += MathHelper.clamp_double(across - aside, -.35, .35);
        if (Math.abs(aside) > .05) {
            double a = Math.toRadians(me.rotationYaw), nx = me.posX - Math.cos(a) * aside / 20, nz = me.posZ - Math.sin(a) * aside / 20, s = Math.signum(aside) * 2.4;
            if (floor.wide(nx - Math.cos(a) * s, nz - Math.sin(a) * s) && floor.open(nx, nz)) me.setPosition(nx, me.posY, nz);
            else {
                // Only if it still wants that way: what is left of the last step must not turn it round a second time.
                if (across * aside > 0) circling = -circling;
                aside = 0;
            }
        }
        if (Math.abs(going) > .05) {
            double a = Math.toRadians(me.rotationYaw), dx = -Math.sin(a) * going / 20, dz = Math.cos(a) * going / 20, ahead = Math.signum(going) * (Math.abs(going) > 7 ? 3.6 : 2.4);
            double nx = me.posX + dx, nz = me.posZ + dz;
            if (floor.wide(nx - Math.sin(a) * ahead, nz + Math.cos(a) * ahead) && floor.open(nx, nz)) me.setPosition(nx, me.posY, nz);
            else {
                blocked = true;
                // Sideways along it, whichever way is free.
                for (int s = -1; s <= 1; s += 2) {
                    double b = a + s * (slide >= 0 ? .9 : -.9), sx = me.posX - Math.sin(b) * Math.abs(going) / 26, sz = me.posZ + Math.cos(b) * Math.abs(going) / 26;
                    if (floor.wide(sx - Math.sin(b) * 2, sz + Math.cos(b) * 2) || !floor.open(me.posX, me.posZ)) {
                        me.setPosition(sx, me.posY, sz);
                        slide = s * (slide >= 0 ? 1 : -1);
                        break;
                    }
                }
            }
        }
        settle();
    }

    /** How far over the floor it wants to be, or under it. */
    double lift;

    /** Down onto the ground it is standing on, as four feet would have it. */
    void settle() {
        me.coast();
        double a = Math.toRadians(me.rotationYaw), fx = -Math.sin(a) * 2, fz = Math.cos(a) * 2;
        if (floor == null) floor = new Floor(me, cx, cy, cz, far + 2);
        double y = (floor.high(me.posX, me.posZ) * 2 + floor.high(me.posX + fx, me.posZ + fz) + floor.high(me.posX - fx, me.posZ - fz)) / 4;
        y += lift;
        boolean air = lift > .5 || me.posY - y > 1.5;
        me.setPosition(me.posX, me.posY + MathHelper.clamp_double((y - me.posY) * .35, air ? -.95 : -.5, air ? .55 : .4), me.posZ);
        me.onGround = !air;
    }

    /** A blow on everybody in a slice of the air in front of it: how far, which way in degrees from its nose (to its right is more), and how wide to each side. */
    boolean sweep(Foe.Move m, float much, double far, double toward, double half) {
        boolean any = false;
        for (EntityPlayer p : me.worldObj.playerEntities) {
            if (!(p instanceof EntityPlayerMP) || p.isSpectator() || p.capabilities.isCreativeMode || !p.isEntityAlive()) continue;
            double dx = p.posX - me.posX, dz = p.posZ - me.posZ, d = Math.sqrt(dx * dx + dz * dz);
            if (d > far || d < 1.5 || Math.abs(p.posY - me.posY) > 5 || Math.abs(MathHelper.wrapAngleTo180_double(me.yawTo(p.posX, p.posZ) - me.rotationYaw - toward)) > half) continue;
            if (!Ways.blow(me.worldObj, me.posX, me.posY + 2.5, me.posZ, p.posX, p.posY + 1, p.posZ)) continue;
            Blow b = me.blow(m, much);
            b.way = new Vec3(dx / Math.max(.1, d), 0, dz / Math.max(.1, d));
            b.at = new Vec3(p.posX, p.posY + 1, p.posZ);
            Combat.strike((EntityPlayerMP) p, b);
            any = true;
        }
        return any;
    }

    /** The floor of a lair, worked out once: how high it is, and where something this size can stand. */
    static final class Floor {
        private final int x0, z0, n;
        private final float[] high;
        private final boolean[] open;
        private final double cx, cz, far, cy;

        Floor(EntityFoe me, double cx, double cy, double cz, double far) {
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.far = far;
            int r = (int) far + 4;
            n = r * 2 + 1;
            x0 = (int) Math.floor(cx) - r;
            z0 = (int) Math.floor(cz) - r;
            high = new float[n * n];
            open = new boolean[n * n];
            java.util.Arrays.fill(high, (float) cy);
            // From the middle outwards, never up more than one step at a time.
            int[] line = new int[n * n];
            boolean[] seen = new boolean[n * n];
            int from = 0, to = 0, mid = -1;
            for (int d = 0; d < 6 && mid < 0; d++) for (int i = -d; i <= d && mid < 0; i++) for (int k = -d; k <= d && mid < 0; k++) if (Ways.stand(me.worldObj, x0 + r + i, z0 + r + k, (int) Math.round(cy * 8), 2, 3, 0, 3) != Ways.NO) mid = r + i + (r + k) * n;
            if (mid < 0) return;
            line[to++] = mid;
            seen[mid] = true;
            high[mid] = Ways.stand(me.worldObj, x0 + mid % n, z0 + mid / n, (int) Math.round(cy * 8), 2, 3, 0, 3) / 8f;
            open[mid] = true;
            while (from < to) {
                int c = line[from++], x = c % n, z = c / n;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0), i = nx + nz * n;
                    if (nx < 0 || nz < 0 || nx >= n || nz >= n || seen[i] || Legs.sq(nx - r, nz - r) > far * far) continue;
                    int s = Ways.stand(me.worldObj, x0 + nx, z0 + nz, Math.round(high[c] * 8), 1, 2, 0, 3);
                    if (s == Ways.NO) {
                        high[i] = high[c];
                        continue;
                    }
                    seen[i] = true;
                    open[i] = true;
                    high[i] = s / 8f;
                    line[to++] = i;
                }
            }
        }

        private int at(double x, double z) {
            int i = (int) Math.floor(x) - x0, k = (int) Math.floor(z) - z0;
            return i < 0 || k < 0 || i >= n || k >= n ? -1 : i + k * n;
        }

        boolean open(double x, double z) {
            int i = at(x, z);
            return i >= 0 && open[i];
        }

        /** Open, and mostly open round about: a stone it can step over is no wall. */
        boolean wide(double x, double z) {
            int no = 0;
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (!open(x + i, z + k)) no++;
            return no < 5;
        }

        /** Room for all of it, and not only for the middle of it: no pillar inside four blocks. Something small that floats about is no pillar. */
        boolean roomy(double x, double z) {
            int no = 0;
            for (int i = -4; i <= 4; i++) for (int k = -4; k <= 4; k++) if (i * i + k * k < 19 && !open(x + i, z + k) && ++no > 2) return false;
            return open(x, z);
        }

        double high(double x, double z) {
            double fx = x - .5, fz = z - .5;
            int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
            fx -= ix;
            fz -= iz;
            return (one(ix, iz) * (1 - fx) + one(ix + 1, iz) * fx) * (1 - fz) + (one(ix, iz + 1) * (1 - fx) + one(ix + 1, iz + 1) * fx) * fz;
        }

        private double one(int x, int z) {
            int i = at(x + .5, z + .5);
            return i < 0 ? cy : high[i];
        }
    }
}
