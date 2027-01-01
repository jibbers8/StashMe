package com.hoard.game.foe;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.wyrm.Course;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.fight.Blow;
import com.hoard.game.fight.Combat;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Rise;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * She is wound round the sun, and that is where she is fought: out over the sea at the end of the country, first from the back of our own
 * dragon, then on foot along hers while she lies coiled and tries to be rid of us, and then in the air again. She does not walk, she swims,
 * and all the rest of her follows where her front has been; so everything here is about where her front goes.
 */
public final class Vesper extends Wyrm {
    /** The middle of the sun, and how big it is. */
    public static final double X = -110, Y = 124, Z = 560, SUN = 14;
    /** Beyond this from the middle there is nothing for us, and the way back. */
    public static final double FAR = 120;
    /** Where the crests stand, in blocks behind her front. Whoever is close behind one is out of her breath, and has something to hold on to. */
    public static final double[] CRESTS = {5, 17, 29, 41};
    private final Course course = new Course(82);
    /** Where her front is: round the sun, how far out, how high. */
    private double round, out = 21.5, up, speed;
    private double aimYaw, aimPitch;
    private int flares, last, gone2;
    private boolean coiled = true, went;
    private EntityPlayer us;

    Vesper(EntityFoe me) {
        super(me, X, Y, Z, 60);
        me.extra = 0;
        up = -4;
        place();
        wind(course, me.posX, me.posY, me.posZ);
    }

    /** All of her as she lies before anybody has woken her: a road round the sun. For the server and for whoever looks at her. */
    public static void wind(Course c, double x, double y, double z) {
        double a = Math.atan2(z - Z, x - X), r = Math.max(15, Math.sqrt((x - X) * (x - X) + (z - Z) * (z - Z)));
        for (double back = 90; back >= 0; back -= .4) {
            double b = a - back / r;
            c.went(X + Math.cos(b) * r, y - back * .05, Z + Math.sin(b) * r);
        }
    }

    private void place() {
        me.setPosition(X + Math.cos(round) * out, Y + up, Z + Math.sin(round) * out);
        me.homeX = me.posX;
        me.homeY = me.posY;
        me.homeZ = me.posZ;
    }

    @Override
    double dies() {
        return 6.6;
    }

    @Override
    double wakesAt() {
        return 95;
    }

    @Override
    void wake(net.minecraft.entity.Entity who) {
        boolean slept = act == 0;
        super.wake(who);
        // First in the air.
        if (slept) coiled = false;
    }

    @Override
    void calm() {
        super.calm();
        coiled = true;
        laid = 100;
        me.extra = 0;
        round = 0;
        out = 21.5;
        up = -4;
        speed = 0;
        place();
        wind(course, me.posX, me.posY, me.posZ);
        me.mood = Motion.STAND;
    }

    @Override
    void turned(int act) {
        rest("breath", 2);
        rest("flares", 5);
        coiled = act == 2;
    }

    /** She has no floor. */
    @Override
    void settle() {
        me.onGround = false;
    }

    @Override
    void go() {
        settle();
    }

    @Override
    double ground(double x, double z) {
        return target == null ? Y : target.posY;
    }

    @Override
    boolean open(double x, double z) {
        return true;
    }

    // ---- every tick

    @Override
    void tick() {
        since++;
        EntityPlayer p = nearest();
        double d = p == null ? 999 : Math.sqrt(p.getDistanceSq(X, Y, Z));
        if (act == 0) {
            me.onGround = false;
            if (p != null && d < wakesAt()) wake(p);
            return;
        }
        if (p == null || d > FAR + 40) {
            // Whoever it was has gone, one way or another.
            if (++gone2 > 60) calm();
            return;
        }
        gone2 = 0;
        target = us = p;
        int now = me.getHealth() > me.kind.health * .66f ? 1 : me.getHealth() > me.kind.health * .33f ? 2 : 3;
        swim(p);
        if (me.isBroken()) return;
        if (me.acting()) {
            if (me.move == null && me.actTime > 1) me.safe = false;
            during(me.act.name, me.actTime);
            return;
        }
        me.safe = false;
        if (now > act) {
            act = now;
            rest = 14;
            me.begin("roar");
            turned(act);
            return;
        }
        double side = MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw);
        fight(Math.sqrt(p.getDistanceSq(me.posX, me.posY, me.posZ)), side);
    }

    /** Whether somebody is on her back, and how far along it: blocks behind her front, or -1. */
    private double riding(EntityPlayer p) {
        if (!coiled || p == null) return -1;
        float[] o = new float[6];
        course.stand(me.posX, me.posY, me.posZ, 0);
        double best = 5.5, at = -1;
        for (double b = -3; b < 64; b++) {
            course.at((float) Math.max(0, b), o);
            double x = me.posX - o[0], y = me.posY + o[1], z = me.posZ + o[2], q = Math.sqrt((p.posX - x) * (p.posX - x) + (p.posY - y) * (p.posY - y) + (p.posZ - z) * (p.posZ - z));
            if (q < best) {
                best = q;
                at = b;
            }
        }
        return at;
    }

    private boolean covered(double at) {
        for (int i = 0; i < 4; i++) if ((me.lost >> i & 1) == 0 && at > CRESTS[i] - .5 && at < CRESTS[i] + 4) return true;
        return false;
    }

    private void swim(EntityPlayer p) {
        double wantOut, wantUp, want;
        if (coiled) {
            wantOut = 21.5;
            wantUp = -4;
            // Round until all of her is lying on the one road, and then still.
            want = act == 0 || settled() ? 0 : 13;
        } else {
            // Out to where we are, more or less, and past us.
            double pr = Math.sqrt(Legs.sq(p.posX - X, p.posZ - Z));
            wantOut = MathHelper.clamp_double(pr * .8 + 4 * Math.sin(since * .021), 23, 46);
            wantUp = MathHelper.clamp_double(p.posY - Y + 5 * Math.sin(since * .033), -24, 30);
            boolean busy = me.move != null;
            want = me.isBroken() ? 3 : busy ? 7 : act == 3 ? 15 : 11.5;
        }
        speed += MathHelper.clamp_double(want - speed, -.7, .45);
        double wasX = me.posX, wasY = me.posY, wasZ = me.posZ;
        out += MathHelper.clamp_double((wantOut - out) * .03, -.16, .16);
        up += MathHelper.clamp_double((wantUp - up) * .03, -.2, .2);
        round += speed / 20 / out;
        double k = speed < .05 ? 0 : 1;
        if (k > 0) me.setPosition(X + Math.cos(round) * out, Y + up, Z + Math.sin(round) * out);
        me.extra += ((coiled ? 0 : 1) - me.extra) * .05f;
        if (coiled) {
            if (speed > .5) laid += speed / 20;
        } else laid = 0;
        course.went(me.posX, me.posY, me.posZ);
        // Her body goes where it is going. Her face is for us.
        double heading = Math.toDegrees(Math.atan2(-(me.posX - wasX), me.posZ - wasZ));
        if (k == 0) heading = Math.toDegrees(Math.atan2(Math.sin(round), Math.cos(round)));
        float to = MathHelper.wrapAngleTo180_float((float) (me.yawTo(p.posX, p.posZ) - heading)), lean = me.act != null && me.act.name.equals("reel") ? 0 : MathHelper.clamp_float(to * .45f, -62, 62);
        me.turn((float) heading + lean, 160);
        float look = MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw), down = (float) -Math.toDegrees(Math.atan2(p.posY + 1 - me.posY - 4, Math.max(2, Math.sqrt(Legs.sq(p.posX - me.posX, p.posZ - me.posZ)))));
        me.lookYaw += MathHelper.clamp_float((MathHelper.clamp_float(look, -92, 92) - me.lookYaw) * .3f, -12, 12);
        me.lookPitch += MathHelper.clamp_float((MathHelper.clamp_float(down, -60, 60) - me.lookPitch) * .3f, -9, 9);
    }

    private double laid = 100;

    private boolean settled() {
        return laid > 84;
    }

    @Override
    void fight(double d, double side) {
        if (rest > 0) {
            rest--;
            return;
        }
        double at = riding(us);
        if (coiled && !settled()) return;
        if (at >= 0) {
            // Somebody is walking on her.
            boolean any = (me.lost & 15) != 15;
            if (any && ready("shake") && r.nextInt(3) == 0) {
                gone2 = last = 0;
                me.begin(me.kind.move("shake"));
                went = false;
            } else if (at < 9 && ready("bite")) aimed("bite");
            else if (ready("breath") && r.nextBoolean()) aimed("breath");
            else if (ready("flares")) aimed("flares");
            else if (at < 14) aimed("bite");
            else rest = 8;
            return;
        }
        if (d < 21 && Math.abs(side) < 75 && ready("bite")) {
            aimed("bite");
            return;
        }
        if (d > 11 && d < 24 && Math.abs(side) < 70 && ready("gust") && r.nextInt(3) == 0) {
            aimed("gust");
            return;
        }
        if (ready("breath") && r.nextInt(act == 3 ? 2 : 3) == 0) {
            aimed("breath");
            return;
        }
        if (ready("flares")) {
            aimed("flares");
            return;
        }
        rest = 10;
    }

    private void aimed(String move) {
        flares = last = 0;
        aim();
        does(move);
    }

    private void aim() {
        aimYaw = me.yawTo(target.posX, target.posZ);
        aimPitch = Math.toDegrees(Math.atan2(target.posY + 1 - me.posY - 3, Math.max(1, Math.sqrt(Legs.sq(target.posX - me.posX, target.posZ - me.posZ)))));
    }

    @Override
    void during(String a, float t) {
        EntityPlayer p = us;
        double at = riding(p), d = Math.sqrt(p.getDistanceSq(me.posX, me.posY, me.posZ));
        if (a.equals("breath")) {
            if (t < 1.45) aim();
            else if (t < 4.35) {
                // Along where we were when she began, left to right, and it goes up and down with us a little.
                aimPitch += MathHelper.clamp_double(Math.toDegrees(Math.atan2(p.posY + 1 - me.posY - 3, Math.max(1, Math.sqrt(Legs.sq(p.posX - me.posX, p.posZ - me.posZ))))) - aimPitch, -.35, .35);
                double now = aimYaw - 30 + (t - 1.45) / 2.9 * 60;
                me.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float((float) (now - me.rotationYaw)), -100, 100);
                if (--last <= 0 && Math.abs(MathHelper.wrapAngleTo180_double(me.yawTo(p.posX, p.posZ) - now)) < 4 + 90 / Math.max(6, d) && Math.abs(Math.toDegrees(Math.atan2(p.posY + 1 - me.posY - 3, Math.max(1, d))) - aimPitch) < 5 + 60 / Math.max(6, d) && !(at >= 0 && covered(at)) && behindSun(p)) {
                    last = 6;
                    strikes(p, me.kind.move("breath"), 1);
                }
            }
        } else if (a.equals("bite")) {
            if (t < .6) aim();
        } else if (a.equals("gust")) {
            if (t >= 1.2 && last == 0) {
                last = 1;
                double side = Math.abs(MathHelper.wrapAngleTo180_float(me.yawTo(p.posX, p.posZ) - me.rotationYaw));
                if (d < 19 && side < 80 && behindSun(p) && !(at >= 0 && covered(at))) strikes(p, me.kind.move("gust"), 1);
            }
        } else if (a.equals("flares")) {
            int due = t < 1.2 ? 0 : Math.min(5 + act, (int) ((t - 1.2) / .28) + 1);
            while (flares < due) {
                flares++;
                if (at >= 0) {
                    double q = r.nextDouble() * 6.283, w = flares % 2 == 0 ? 0 : 3.5;
                    Shots.erupt(me, "vent", p.posX + Shots.goingX(p) * .5 + Math.cos(q) * w, p.posY, p.posZ + Shots.goingZ(p) * .5 + Math.sin(q) * w, Rise.FLARE.wait, Rise.FLARE.wide, me.blow(me.kind.move("flares"), 1));
                } else {
                    float[] o = new float[6];
                    course.stand(me.posX, me.posY, me.posZ, 0);
                    course.at(4 + flares * 6, o);
                    Shots.loose(me, "sunlet", me.posX - o[0], me.posY + o[1] + 3, me.posZ + o[2], p, me.blow(me.kind.move("flares"), 1), .5);
                }
            }
        } else if (a.equals("shake")) {
            for (int i = 0; i < 3; i++) if (t >= 1.5 + i * .6 && last == i) {
                last = i + 1;
                // In the air when she bucks is as good as holding on.
                if (at >= 0 && !covered(at) && p.onGround && !Combat.isSafe((EntityPlayerMP) p)) {
                    NBTTagCompound n = new NBTTagCompound();
                    double rx = p.posX - X, rz = p.posZ - Z, l = Math.max(1, Math.sqrt(rx * rx + rz * rz));
                    n.setDouble("x", rx / l * 9);
                    n.setDouble("y", 9);
                    n.setDouble("z", rz / l * 9);
                    Wire.to((EntityPlayerMP) p, "thrown", n);
                }
            }
        }
    }

    /** Whether the sun is not between us: nothing goes through that. */
    private boolean behindSun(EntityPlayer p) {
        double ax = me.posX - X, ay = me.posY + 3 - Y, az = me.posZ - Z, dx = p.posX - me.posX, dy = p.posY - me.posY - 3, dz = p.posZ - me.posZ, l = Math.max(.1, dx * dx + dy * dy + dz * dz), k = MathHelper.clamp_double(-(ax * dx + ay * dy + az * dz) / l, 0, 1);
        double x = ax + dx * k, y = ay + dy * k, z = az + dz * k;
        return x * x + y * y + z * z > SUN * SUN;
    }

    private void strikes(EntityPlayer p, Foe.Move m, float much) {
        if (!(p instanceof EntityPlayerMP) || p.isSpectator() || p.capabilities.isCreativeMode || !p.isEntityAlive()) return;
        Blow b = me.blow(m, much);
        double dx = p.posX - me.posX, dz = p.posZ - me.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        b.way = new Vec3(dx / l, 0, dz / l);
        b.at = new Vec3(p.posX, p.posY + 1, p.posZ);
        Combat.strike((EntityPlayerMP) p, b);
    }

    @Override
    void strikes(Foe.Move m) {
        if (!m.act.equals("bite")) return;
        // Her head goes out along where it was looking, as far as her neck lets it.
        EntityPlayer p = us;
        double d = Math.sqrt(p.getDistanceSq(me.posX, me.posY, me.posZ)), off = Math.abs(MathHelper.wrapAngleTo180_double(me.yawTo(p.posX, p.posZ) - aimYaw));
        if (d < 21 && d * Math.sin(Math.toRadians(Math.min(90, off))) < 3.2) strikes(p, m, 1);
    }

    @Override
    void struck(Blow b) {
        // Flown at while she is wound up tight, there is nothing to get hold of. She has to be walked.
        EntityPlayer who = b.from instanceof EntityPlayer ? (EntityPlayer) b.from : us;
        if (coiled && settled() && riding(who) < 0) b.harm *= .3f;
        super.struck(b);
    }

    @Override
    void finished(Foe.Move m) {
        super.finished(m);
        rest = m == null ? 6 : Math.max(8, 26 - act * 5);
    }

    @Override
    void dying() {
        boolean before = gone;
        super.dying();
        // Everybody who is out there, and not only whoever struck last.
        if (gone && !before) for (EntityPlayer o : new java.util.ArrayList<EntityPlayer>(me.worldObj.playerEntities))
            if (o instanceof EntityPlayerMP && com.hoard.rpg.Beaten.outAtSea(o.posX)) home((EntityPlayerMP) o);
    }

    // ---- there and back

    /** Out of the west, with a dragon under us. */
    static void there(EntityPlayerMP p) {
        p.playerNetServerHandler.setPlayerLocation(X + 84, Y + 10, Z + 4, 90, 6);
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("there", true);
        Wire.to(p, "west", t);
    }

    static void home(EntityPlayerMP p) {
        Places.Place d = Hoard.places().one("door west");
        if (d == null) d = Hoard.places().one("lair vesper");
        if (d == null) return;
        p.playerNetServerHandler.setPlayerLocation(d.x + 3, Ways.floor(p.worldObj, d.x + 3, d.y + 2, d.z, 5), d.z, 90, 0);
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("there", false);
        Wire.to(p, "west", t);
    }
}
