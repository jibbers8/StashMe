package com.riftfall.entity;

import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.run.RunPlayer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumParticleTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * The Swan never walks anybody down and never stands still: it goes round you on the water it brings with it, and turns as slowly
 * as a boat does. It is fought from the side. One wing falls at a time, so the safe half of the floor is the half under the
 * other one. Its crossings are drawn in curves, to be stood inside of, and nobody should step out behind it until the small ones have gone by.
 *
 * <p>The ticks here and those in client/render/Swan have to agree.
 */
public final class SwanBrain extends BossBrain {
    /** How far apart in time the small ones come after it, which is also how they are known from it on the floor. */
    public static final int CYGNETS = 0xE8E2D0, BEHIND = 18;
    /** Blocks it covers in a tick of a crossing. */
    public static final double PACE = .66;
    /** When it comes to the middle of the first bend of a crossing. */
    public static final int CAST_OFF = 28;
    /** Taking off: when it has gone, when it is over its runway, and when it is halfway down it. */
    public static final int GONE = 24, OVER = 46, DOWN = 56;
    private static final double WIDE = 1.9;

    /** Where it has to be at every tick of a crossing, x, z and yaw, and the tick that began. */
    private double[] path;
    private int cast;
    /** Which way it is being turned, a little at a time, and how fast. */
    private Float bow;
    private float helm = 11;
    private int spin, way = 1, swing, stuck, afoot;
    private float heading;
    private boolean sailing;
    private double lastX, lastZ;

    SwanBrain(EntityRiftMob mob) {
        super(mob);
    }

    // ---- what is heard and said

    @Override
    protected void changing() {
        path = null;
        bow = null;
        spin = 0;
        aloft = false;
        cue(1, "boss.swan.hurt", 2.4f, .7f);
        for (int i = 0; i < 8; i++) cue(14 + i * 4, "boss.swan.crack", 1.8f, .8f + i * .07f);
        cue(CHANGE_BLOW - 4, "boss.swan.cry", 3, .72f);
        cue(CHANGE_BLOW, "boss.swan.wing", 3, .7f);
        cue(CHANGE_BLOW + 6, "boss.swan.hiss", 2.4f, .8f);
    }

    @Override
    protected String changeLine() {
        return "Please remain seated.";
    }

    @Override
    protected void arriving(int t) {
        if (t == 1) heading = mob.rotationYaw;
        if (t == 2) own("boss.swan.water", 2, .7f);
        if (t == 14) own("boss.swan.splash", 2.4f, .7f);
        if (t == 48) own("boss.swan.creak", 2, 1);
        if (t == 68) own("boss.swan.wing", 2.4f, .9f);
        if (t == 72) run.announce("", "Come in, number nine. Your time is up.", City.VOICE);
        if (t == 74) own("boss.swan.cry", 2.4f, 1);
    }

    @Override
    protected void dying(int t) {
        if (t == 2) own("boss.swan.cry", 2.8f, .6f);
        if (t == 30) own("boss.swan.wing", 2, .6f);
        if (t == 52) own("boss.swan.splash", 2.2f, .7f);
        // The jackets work after all.
        if (t == 60 || t == 67) own("boss.swan.jacket", 2, t == 60 ? 1 : 1.15f);
        if (t == 74) run.announce("", "Thank you. Please leave your life jackets on the bank.", City.VOICE);
        if (t == 92) own("boss.swan.water", 2.2f, .6f);
    }

    // ---- getting about

    @Override
    public void tick() {
        super.tick();
        if (swing > 0) swing--;
        if (path != null) {
            int i = run.time - cast, last = path.length / 3 - 1;
            if (i > last || windup <= 0) path = null;
            else if (i >= 0) {
                mob.motionX = mob.motionZ = 0;
                mob.setPosition(path[i * 3], fight.floorY(path[i * 3], path[i * 3 + 1]), path[i * 3 + 1]);
                turn((float) path[i * 3 + 2], 60);
                if (i % 5 == 0) own("boss.swan.paddle", 1.2f, .9f + rand.nextFloat() * .2f);
            }
        } else if (windup > 0 && spin > 0) {
            spin--;
            turn(heading + 15 * way, 15);
        } else if (windup > 0 && bow != null) turn(bow, helm);
    }

    /** Comes round towards this by so many degrees at the most. */
    private void turn(float yaw, float most) {
        float off = net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw - heading);
        heading += Math.max(-most, Math.min(most, off));
        face(heading);
    }

    /** Round and round whoever it is watching, near enough to be hit and never quite in front of them. */
    @Override
    protected void roam(EntityPlayerMP p, double dist) {
        double off = mob.getDistanceSq(lastX, mob.posY, lastZ);
        lastX = mob.posX;
        lastZ = mob.posZ;
        if (sailing) heading = mob.rotationYaw = heading;
        else heading = mob.rotationYaw;
        if (snap(p)) return;
        if (afoot > 0) {
            // Aground: go the way everything else does until there is room again.
            afoot--;
            sailing = false;
            follow(p, 1);
            return;
        }
        stuck = off < .0006 && sailing ? stuck + 1 : 0;
        if (stuck > 24) {
            stuck = 0;
            afoot = 50;
            way = -way;
            return;
        }
        mob.getNavigator().clearPathEntity();
        sailing = true;
        double a = Math.atan2(mob.posZ - p.posZ, mob.posX - p.posX), r = 4.7, x = 0, z = 0;
        for (int i = 0; i < 2; i++) {
            double b = a + way * (dist > 8 ? .25 : .75);
            x = p.posX + Math.cos(b) * r;
            z = p.posZ + Math.sin(b) * r;
            if (open(x, z)) break;
            // The bank. Round the other way.
            if (i == 0) way = -way;
            else {
                double[] in = clampToArena(x, z);
                x = in[0] + (fight.centerX() - in[0]) * .3;
                z = in[1] + (fight.centerZ() - in[1]) * .3;
            }
        }
        float want = yawTo(mob.posX, mob.posZ, x, z), turn = Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(want - heading));
        turn(want, phase == 1 ? 5.5f : 7);
        double pace = (phase == 1 ? .15 : .185) * mob.speedMul * (mob.chillStacks > 0 ? 1 - .1 * Math.min(5, mob.chillStacks) : 1) * (turn > 70 ? .45 : 1), rad = Math.toRadians(heading);
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        if (!fight.standable(mob.posX + fx * 2, mob.posZ + fz * 2)) pace *= .25;
        mob.motionX = fx * pace;
        mob.motionZ = fz * pace;
        if (mob.ticksExisted % 16 == 0) own("boss.swan.paddle", .7f, .8f + rand.nextFloat() * .3f);
    }

    private boolean open(double x, double z) {
        return fight.standable(x, z) && Math.abs(x - fight.centerX()) < fight.arenaRadius() && Math.abs(z - fight.centerZ()) < fight.arenaRadius();
    }

    /** For whoever has decided to live under its chin. */
    private boolean snap(EntityPlayerMP p) {
        if (swing > 0 || cooldown < 14) return false;
        float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        double flat = Math.hypot(p.posX - mob.posX, p.posZ - mob.posZ);
        if (flat > girth() + 2.6 || Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw - heading)) > 50) return false;
        swing = 90;
        begin(0, 20);
        bow = yaw;
        strike(Shape.cone(mob.posX, mob.posZ, yaw, 4 + girth(), 32), 18, RED, .7f, .4);
        own("boss.swan.hiss", 1.6f, 1.2f);
        cue(16, "boss.swan.snap", 1.8f, 1.1f);
        return true;
    }

    // ---- attacks

    @Override
    protected void attack(int a, EntityPlayerMP p) {
        heading = mob.rotationYaw;
        sailing = false;
        helm = 11;
        bow = null;
        switch (a) {
            case 0: wings(p); break;
            case 1: crossing(p); break;
            case 2: necks(p); break;
            case 3: plughole(); break;
            default: landing(p);
        }
    }

    /** Which wing is first goes to the client as an odd or an even number of ticks. */
    private void wings(EntityPlayerMP p) {
        final float yaw = yawTo(mob.posX, mob.posZ, p.posX, p.posZ);
        final int beats = phase == 1 ? 2 : 3, every = beat(phase), first = beat(phase) + 2;
        boolean right = rand.nextBoolean();
        bow = yaw;
        windup = (first + every * (beats - 1) + 10) / 2 * 2 + (right ? 1 : 0);
        cooldown = windup + 34;
        for (int i = 0; i < beats; i++) {
            float side = right == (i % 2 == 0) ? 90 : -90;
            Shape half = Shape.cone(mob.posX, mob.posZ, yaw + side, 9, 90);
            int at = first + every * i;
            if (i == 0) fall(half, at, 1.25f, .9);
            else fallLater(at - every - 2, half, every + 2, 1.25f, .9);
            cue(at - 5, "boss.swan.wing", 2.4f, .95f + i * .08f);
        }
        own("boss.swan.hiss", 2, 1);
    }

    /** Ticks between one wing and the other. */
    public static int beat(int phase) {
        return phase == 1 ? 22 : 18;
    }

    /** One bend after another, itself first and the small ones after. */
    private void crossing(EntityPlayerMP p) {
        List<Shape> bends = plot(p);
        int each = Math.max(5, (int) Math.round(Math.abs(bends.get(0).a) * Math.toRadians(Shape.BEND * 2) / PACE)), n = bends.size();
        int end = CAST_OFF + each * n - each / 2;
        windup = end + 4;
        cooldown = windup + BEHIND + 22;
        path = new double[(end + 1) * 3];
        cast = run.time;
        for (int t = 0; t <= end; t++) {
            double u = Math.max(0, Math.min(n - .001, (t - CAST_OFF) / (double) each + .5));
            Shape s = bends.get((int) u);
            double d = Math.signum(s.a), out = Math.toRadians(s.yaw + d * ((u - (int) u) * 2 - 1) * Shape.BEND), r = Math.abs(s.a);
            path[t * 3] = u <= 0 ? mob.posX : s.x - Math.sin(out) * r;
            path[t * 3 + 1] = u <= 0 ? mob.posZ : s.z + Math.cos(out) * r;
            path[t * 3 + 2] = Math.toDegrees(out) + 90 * d;
        }
        // It comes round to its course first, without going anywhere.
        float to = (float) path[2];
        for (int t = 0; t < CAST_OFF - each / 2; t++) path[t * 3 + 2] = heading + net.minecraft.util.MathHelper.wrapAngleTo180_float(to - heading) * Math.min(1, t / 14f);
        for (int i = 0; i < n; i++) {
            int at = CAST_OFF + each * i;
            fall(bends.get(i), at, 1.3f, 1);
            follow(bends.get(i), at);
        }
        own("boss.swan.cry", 2, 1.2f);
        cue(CAST_OFF - 4, "boss.swan.splash", 2, 1);
        if (phase == 1) return;
        // By now some of them have ideas of their own.
        final Shape last = bends.get(n - 1);
        run.later(CAST_OFF + each * n + BEHIND, new Runnable() {
            @Override
            public void run() {
                if (!ready()) return;
                double out = Math.toRadians(last.yaw + Math.signum(last.a) * Shape.BEND), x = last.x - Math.sin(out) * Math.abs(last.a), z = last.z + Math.cos(out) * Math.abs(last.a);
                List<RunPlayer> all = run.fighters();
                for (int i = 0; i < 3 && !all.isEmpty(); i++) loose(all.get(i % all.size()).entity(), x, z, (i - 1) * 40);
                own("boss.swan.peep", 2, 1);
            }
        });
    }

    private void loose(EntityPlayerMP p, double x, double z, double spread) {
        EntityRiftBolt b = new EntityRiftBolt(mob.worldObj, run, EntityRiftBolt.Style.CYGNET, mob, null, mob.damage * .7f);
        double a = Math.atan2(p.posZ - z, p.posX - x) + Math.toRadians(spread);
        b.setPosition(x, fight.floorY(x, z) + .7, z);
        b.launch(Math.cos(a) * .3, 0, Math.sin(a) * .3);
        b.homing = .018;
        b.life = 80;
        mob.worldObj.spawnEntityInWorld(b);
    }

    private void follow(final Shape bend, int at) {
        run.later(at, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                SwanBrain.this.run.telegraph(mob, bend, BEHIND, CYGNETS, new Runnable() {
                    @Override
                    public void run() {
                        if (!mob.isDead && mob.getHealth() > 0) shove(bend, mob.damage * .7f, .3);
                    }
                });
            }
        });
        if (at % 2 == 0) soundAt(at + BEHIND - 4, bend.x - Math.sin(Math.toRadians(bend.yaw)) * Math.abs(bend.a), bend.z + Math.cos(Math.toRadians(bend.yaw)) * Math.abs(bend.a), "boss.swan.peep", .8f, .9f + rand.nextFloat() * .3f);
    }

    /** An S through whoever it is after, or once round a ring that goes through them. Later it is a figure of eight. The one with the most floor under it. */
    private List<Shape> plot(EntityPlayerMP p) {
        List<Shape> best = null;
        double least = Double.MAX_VALUE, far = Math.hypot(p.posX - mob.posX, p.posZ - mob.posZ);
        float to = yawTo(mob.posX, mob.posZ, p.posX, p.posZ), home = yawTo(mob.posX, mob.posZ, fight.centerX(), fight.centerZ());
        for (int i = 0; i < 40; i++) {
            int d = i % 2 == 0 ? 1 : -1;
            List<Shape> l = new ArrayList<Shape>();
            double bias = 0;
            float aim = i < 12 ? to : home + (rand.nextFloat() - .5f) * i * 6;
            if (phase == 2) {
                double r = 4.6 - (i % 3) * .4;
                bend(l, mob.posX, mob.posZ, i < 12 ? aim - d * lean(far, r) : aim + rand.nextFloat() * 180, r, d, 6);
                bend(l, mob.posX, mob.posZ, l.get(0).yaw + d * 60, r, -d, 6);
                bias = i < 12 ? 0 : 6;
            } else if (i % 4 < 2) {
                double r = (13 + rand.nextInt(5)) / 3.464;
                double[] at = bend(l, mob.posX, mob.posZ, aim - d * 60, r, d, 2);
                bend(l, at[0], at[1], (float) at[2], r, -d, 2);
                bias = i < 12 ? 0 : 6;
            } else {
                double r = Math.max(3.9, Math.min(5.4, far / 2 + .6 + rand.nextDouble()));
                bend(l, mob.posX, mob.posZ, aim - d * lean(far, r), r, d, 6);
                bias = i < 12 ? 1.5 : 7;
            }
            double bad = bias + rand.nextDouble();
            for (Shape s : l) for (int k = -1; k <= 1; k++) {
                double out = Math.toRadians(s.yaw + k * Shape.BEND), x = s.x - Math.sin(out) * Math.abs(s.a), z = s.z + Math.cos(out) * Math.abs(s.a);
                if (!open(x, z)) bad += 3;
            }
            if (bad < least) {
                least = bad;
                best = l;
            }
        }
        return best;
    }

    /** How far off the straight line to somebody a ring that goes through them sets out. */
    private static float lean(double far, double r) {
        return (float) Math.toDegrees(Math.asin(Math.min(1, far / (2 * r))));
    }

    /** Adds n sixths of a ring from here, setting out this way and turning towards d. Gives where that ends, and which way it is going. */
    private static double[] bend(List<Shape> to, double x, double z, float yaw, double r, int d, int n) {
        double side = Math.toRadians(yaw + 90 * d), cx = x - Math.sin(side) * r, cz = z + Math.cos(side) * r;
        for (int i = 0; i < n; i++) to.add(Shape.arc(cx, cz, yaw - 90 * d + (i * 2 + 1) * Shape.BEND * d, r, WIDE, d));
        float end = yaw + n * Shape.BEND * 2 * d;
        double out = Math.toRadians(end - 90 * d);
        return new double[]{cx - Math.sin(out) * r, cz + Math.cos(out) * r, end};
    }

    /** Three times, at whoever is there to be had each time. */
    private void necks(EntityPlayerMP p) {
        final int every = lunge(phase), warn = every - 2;
        windup = every * 3 + 6;
        cooldown = windup + 28;
        final EntityPlayerMP first = p;
        for (int i = 0; i < 3; i++) {
            final int k = i;
            Runnable aim = new Runnable() {
                @Override
                public void run() {
                    if (mob.isDead || mob.getHealth() <= 0) return;
                    List<RunPlayer> all = run.fighters();
                    EntityPlayerMP t = all.isEmpty() ? first : k == 0 ? first : all.get(rand.nextInt(all.size())).entity();
                    bow = yawTo(mob.posX, mob.posZ, t.posX, t.posZ);
                    helm = 24;
                    for (int s = phase == 1 ? 0 : -1; s <= (phase == 1 ? 0 : 1); s++) fall(Shape.line(mob.posX, mob.posZ, bow + s * 30, 11.5, 1.1), warn, s == 0 ? 1.3f : .9f, .7);
                }
            };
            if (i == 0) aim.run();
            else run.later(every * i, aim);
            cue(every * i + 4, "boss.swan.creak", 1.4f, 1.1f + i * .1f);
            cue(every * i + warn - 1, "boss.swan.snap", 2.2f, .9f + i * .06f);
        }
        own("boss.swan.hiss", 1.8f, .9f);
    }

    public static int lunge(int phase) {
        return phase == 1 ? 24 : 21;
    }

    /** Turns on the spot until the water goes round with it, and in. Then all of it goes back out. */
    private void plughole() {
        windup = 66;
        cooldown = windup + 26;
        final double x = mob.posX, z = mob.posZ;
        way = rand.nextBoolean() ? 1 : -1;
        spin = 44;
        fall(Shape.circle(x, z, 6), 44, 1.5f, 1);
        fallLater(30, Shape.ring(x, z, 6, 12), 32, 1.1f, .8);
        for (int t = 6; t < 40; t += 4)
            run.later(t, new Runnable() {
                @Override
                public void run() {
                    if (!ready()) return;
                    for (RunPlayer r : run.fighters()) {
                        EntityPlayerMP e = r.entity();
                        double dx = x - e.posX, dz = z - e.posZ, d = Math.hypot(dx, dz);
                        if (d > 13 || d < 3 || !e.onGround) continue;
                        // Somewhat round as well as in.
                        e.motionX = (dx - dz * way * .5) / d * .085;
                        e.motionZ = (dz + dx * way * .5) / d * .085;
                        e.velocityChanged = true;
                    }
                }
            });
        own("boss.swan.water", 2.4f, 1);
        cue(20, "boss.swan.water", 2.4f, 1.2f);
        cue(42, "boss.swan.splash", 2.8f, .8f);
        cue(60, "boss.swan.splash", 2, 1.1f);
    }

    /** Goes up like a swan, which is to say badly, and comes down like one, which takes a runway. */
    private void landing(final EntityPlayerMP p) {
        windup = DOWN + 20;
        cooldown = windup + 26;
        bow = heading;
        own("boss.swan.cry", 2.4f, 1.1f);
        for (int i = 0; i < 6; i++) cue(4 + i * 5, "boss.swan.wing", 2.2f - i * .25f, 1 + i * .05f);
        run.later(GONE, new Runnable() {
            @Override
            public void run() {
                if (phase != 2 || windup <= 0 || mob.isDead || mob.getHealth() <= 0) return;
                aloft = true;
                run.later(OVER + 2 - GONE, new Runnable() {
                    @Override
                    public void run() {
                        aloft = false;
                    }
                });
                runway(run.fighters().contains(target) ? target.entity() : p);
            }
        });
    }

    private void runway(EntityPlayerMP p) {
        double long_ = Math.min(22, fight.arenaRadius() * 2 - 2), best = 1e9, bx = 0, bz = 0;
        float yaw = 0;
        for (int i = 0; i < 16; i++) {
            float y = rand.nextFloat() * 360;
            double r = Math.toRadians(y), x = p.posX + Math.sin(r) * long_ / 2, z = p.posZ - Math.cos(r) * long_ / 2, bad = 0;
            for (double d = 0; d <= long_; d += 2) if (!open(x - Math.sin(r) * d, z + Math.cos(r) * d)) bad++;
            if (bad < best) {
                best = bad;
                bx = x;
                bz = z;
                yaw = y;
            }
        }
        // Whatever sticks out over the bank is left off.
        double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r), from = 0, to = long_;
        while (from < long_ / 2 - 2 && !open(bx + fx * from, bz + fz * from)) from += .5;
        while (to > long_ / 2 + 2 && !open(bx + fx * to, bz + fz * to)) to -= .5;
        bx += fx * from;
        bz += fz * from;
        double run_ = to - from;
        heading = yaw;
        bow = yaw;
        fall(Shape.line(bx, bz, yaw, run_, 2.7), DOWN - GONE, 1.6f, 1.1);
        for (int s = -1; s <= 1; s += 2) fallLater(DOWN - GONE - 12, Shape.line(bx + fz * s * 4.3, bz - fx * s * 4.3, yaw, run_, 1.6), 28, 1, .5);
        // Kept over the near end until it is time to come down it.
        path = new double[(DOWN + 21) * 3];
        cast = run.time - GONE;
        for (int t = 0; t <= DOWN + 20; t++) {
            double u = t < GONE + 6 ? -1 : ease((t - (DOWN - 9)) / 22.);
            path[t * 3] = u < 0 ? mob.posX : bx + fx * run_ * u;
            path[t * 3 + 1] = u < 0 ? mob.posZ : bz + fz * run_ * u;
            path[t * 3 + 2] = yaw;
        }
        cue(DOWN - GONE - 8, "boss.swan.splash", 3, .8f);
        cue(DOWN - GONE, "boss.swan.water", 2.6f, 1.1f);
        cue(DOWN - GONE + 14, "boss.swan.splash", 2, 1.2f);
    }

    /** Fast in, and slower all the way along. */
    private static double ease(double u) {
        u = Math.max(0, Math.min(1, u));
        return 1 - (1 - u) * (1 - u);
    }

    private void fall(final Shape s, int delay, final float mul, final double knock) {
        run.telegraph(mob, s, delay, RED, new Runnable() {
            @Override
            public void run() {
                if (mob.isDead || mob.getHealth() <= 0) return;
                shove(s, mob.damage * mul, knock * .6);
                run.burstShape(s, EnumParticleTypes.WATER_SPLASH);
            }
        });
    }

    /** It shoves nobody far, since it means to come round again, and nobody over the edge. */
    private void shove(Shape s, float damage, double knock) {
        List<RunPlayer> all = run.fighters();
        float[] had = new float[all.size()];
        for (int i = 0; i < had.length; i++) had[i] = all.get(i).entity().getHealth() + all.get(i).entity().getAbsorptionAmount();
        run.hitPlayers(mob, s, damage, 0);
        for (int i = 0; i < had.length; i++) {
            EntityPlayerMP e = all.get(i).entity();
            if (e.getHealth() + e.getAbsorptionAmount() >= had[i] || e.getHealth() <= 0) continue;
            double x = e.posX - mob.posX, z = e.posZ - mob.posZ, d = Math.max(.1, Math.hypot(x, z));
            double[] to = round(e, x / d, z / d);
            run.knock(e, to[0], to[1], knock);
        }
    }

    private void fallLater(int wait, final Shape s, final int delay, final float mul, final double knock) {
        run.later(wait, new Runnable() {
            @Override
            public void run() {
                if (!mob.isDead && mob.getHealth() > 0) fall(s, delay, mul, knock);
            }
        });
    }
}
