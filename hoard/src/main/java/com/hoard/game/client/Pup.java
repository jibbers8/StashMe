package com.hoard.game.client;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.tale.Ours;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Our own dragon. It lives here and not on the server: nobody but us can see it, and what we sit on must not answer a twentieth of a second
 * late. Only its teeth and its fire are the server's business. New out of the egg it sits on our shoulder and has opinions; then it runs
 * beside us; then it carries us; and at the last it flies, and we on it ({@link Ride}).
 */
public final class Pup implements Eyes.Prop {
    static final Pup I = new Pup();
    private static final String[] KIND = {"", "hatchling", "hound", "mount", "skyborn"};
    /** By age: how high its back is, how fast it runs, how near it keeps, and how long its big one takes to come back. */
    private static final double[] HIGH = {0, .5, 1.1, 2.05, 4.6}, RUN = {0, 7, 10, 12.5, 14}, KEEPS = {0, 1.6, 2.6, 4.2, 9}, WAITS = {1, 9, 13, 12, 12};
    private static final double[] TURNS = {0, 720, 520, 300, 190};

    enum Way {SHOULDER, GROUND, AIR, RIDDEN}

    final Minecraft mc = Minecraft.getMinecraft();
    int age;
    Way way = Way.GROUND;
    Pose pose;
    final Motion motion = new Motion();
    Stage.Actor actor;
    double x, y, z, vx, vy, vz;
    float yaw, dt;
    private Role role;
    private boolean here, keyWas, calling;
    private float keyHeld, big = 99, bite, spark, happy = .5f, still, bored = 6, warned, flown, stuck, praised = 99, spent, lastYaw, petals;
    /** What it is doing, whom to, and whether that has been done to them yet. */
    private EntityFoe prey;
    private float preyFor;
    private boolean done;
    private double fromX, fromY, fromZ;
    /** Where it is going to come down. */
    private double toX, toY, toZ;
    private boolean landing;
    private float choosing;

    private Pup() {
    }

    /** 0 to 1: how nearly its big one is ready again. */
    public static float ready() {
        return I.age == 0 ? 0 : (float) Math.min(1, I.big / WAITS[I.age]);
    }

    /** What it would do if it were asked just now, in a word. */
    public static String does() {
        switch (I.age) {
            case 0: return "";
            case 1: return "Spit";
            case 2: return "Pounce";
            default: return I.way == Way.RIDDEN ? "Get down" : I.prey != null ? "Breathe" : "Ride";
        }
    }

    public static boolean riding() {
        return I.age > 2 && I.way == Way.RIDDEN;
    }

    /** We have just hit this one. So will it. */
    void hit(EntityFoe f) {
        prey = f;
        preyFor = 9;
    }

    void clear() {
        here = false;
        prey = null;
        way = Way.GROUND;
        motion.act = motion.was = null;
        calling = false;
        Ride.I.clear();
    }

    private void become(int a) {
        age = a;
        clear();
        if (a == 0) return;
        role = Roles.of(KIND[a]);
        pose = new Pose(role.model());
        actor = new Stage.Actor(pose);
        motion.kept = null;
        motion.seed = 4711;
        motion.alert = 0;
        motion.ground = (right, ahead) -> {
            double r = Math.toRadians(yaw), px = x - Math.sin(r) * ahead - Math.cos(r) * right, pz = z + Math.cos(r) * ahead - Math.sin(r) * right;
            return (float) MathHelper.clamp_double(Ways.under(mc.theWorld, px, y + .6, pz, 2) - y, -1.2, 1.2);
        };
        happy = 1;
    }

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = mc.thePlayer;
        dt = Feel.dt;
        if (p == null) return;
        // Whoever has got as far as the sun has got there on something that can fly.
        int a = Sunward.there() ? 4 : MathHelper.clamp_int(Ours.stage, 0, 4);
        if (a != age) become(a);
        if (age == 0) return;
        World w = mc.theWorld;
        if (!here || far(p) > 90 * 90 && way != Way.RIDDEN) arrive(p);
        spent += dt;
        big += dt;
        bite -= dt;
        spark -= dt;
        warned -= dt;
        praised += dt;
        petals -= dt;
        happy += (.45f - happy) * dt * .01f;
        still = p.motionX * p.motionX + p.motionZ * p.motionZ < .002 ? still + dt : 0;
        if ((preyFor -= dt) < 0 || prey != null && (prey.isDead || prey.glimpse == null || prey.glimpse.now() != null && prey.glimpse.now().dying >= 0)) {
            if (prey != null && preyFor > 0) glad(.12f);
            prey = null;
        }
        if (prey == null) notice(p);
        keys(p);
        act();
        double ox = x, oy = y, oz = z;
        switch (way) {
            case SHOULDER: shoulder(s, p); break;
            case GROUND: ground(s, p, w); break;
            case AIR: air(s, p, w); break;
            default: Ride.I.frame(s, p, partial);
        }
        body(s, p, ox, oy, oz);
        Sunward.I.set(s, dt);
    }

    /** It has us, whatever we were doing: out of the sky, or off the end of the world. */
    void carry(EntityPlayerSP p, float yaw, double speed) {
        if (age != 4) become(4);
        here = true;
        this.yaw = p.rotationYaw = p.prevRotationYaw = yaw;
        up(p);
        Ride.I.flying(yaw, speed);
    }

    private double far(EntityPlayerSP p) {
        return (p.posX - x) * (p.posX - x) + (p.posY - y) * (p.posY - y) + (p.posZ - z) * (p.posZ - z);
    }

    /** From behind us, out of the air: it has never been anywhere else. */
    private void arrive(EntityPlayerSP p) {
        double r = Math.toRadians(p.rotationYaw), back = here ? 30 : KEEPS[age] + 1;
        x = p.posX + Math.sin(r) * back + Math.cos(r) * KEEPS[age] * .6;
        z = p.posZ - Math.cos(r) * back + Math.sin(r) * KEEPS[age] * .6;
        boolean room = !here && open(x, z, p.posY, 3);
        if (!here && !room) {
            x = p.posX;
            z = p.posZ;
        }
        y = here ? p.posY + 14 : Ways.under(mc.theWorld, x, p.posY + 1.2, z, 5);
        vx = vy = vz = 0;
        yaw = p.rotationYaw;
        way = here ? Way.AIR : Way.GROUND;
        landing = false;
        here = true;
        if (age == 1 && way == Way.GROUND) way = Way.SHOULDER;
    }

    // ---- what it takes notice of

    private void notice(EntityPlayerSP p) {
        if ((choosing -= dt) > 0) return;
        choosing = .3f;
        EntityFoe asleep = null;
        double near = 26 * 26, far = 32 * 32;
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (!(e instanceof EntityFoe)) continue;
            EntityFoe f = (EntityFoe) e;
            if (f.glimpse == null || f.glimpse.now() == null || f.glimpse.now().dying >= 0) continue;
            double d = f.getDistanceSqToEntity(p);
            if (f.glimpse.now().alert > .9f && d < near) {
                near = d;
                prey = f;
                preyFor = 4;
            } else if (d < far) {
                far = d;
                asleep = f;
            }
        }
        // Somebody is there who has not seen us yet. It has.
        if (prey == null && asleep != null && warned <= 0 && motion.act == null && way != Way.RIDDEN) {
            warned = 22;
            motion.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(asleep.posX, asleep.posZ) - yaw), -95, 95);
            begin(age == 1 ? "startle" : "look");
            Noises.at("pup.growl", x, y, z, .7f, pitch());
        }
    }

    private float pitch() {
        return (age == 1 ? 1.35f : age == 2 ? 1.12f : age == 3 ? .9f : .68f) * (.96f + Dust.R.nextFloat() * .08f);
    }

    void glad(float much) {
        happy = Math.min(1, happy + much);
    }

    private float to(double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
    }

    // ---- its nose

    private double noseX, noseZ;
    private float nosed;
    private boolean told;

    /**
     * There is something over there that we have not found. It knows, and it cannot say so: it looks, makes a small noise, goes a few steps
     * that way, and comes back to see whether we have understood. False if it has other things to do.
     */
    boolean nose(double x, double z) {
        if (age == 0 || way != Way.SHOULDER && way != Way.GROUND || prey != null || motion.act != null || calling || nosed > 0) return false;
        noseX = x;
        noseZ = z;
        nosed = age == 1 ? 3.2f : 5.5f;
        told = false;
        return true;
    }

    /** Whether it is busy with that. */
    private boolean smells(EntityPlayerSP p, World w) {
        if (nosed <= 0) return false;
        nosed -= dt;
        if (prey != null || calling) {
            nosed = 0;
            return false;
        }
        double d = Math.sqrt(sq(noseX - x, noseZ - z)), us = Math.sqrt(sq(p.posX - x, p.posZ - z));
        motion.lookYaw += (MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(noseX, noseZ) - yaw), -80, 80) - motion.lookYaw) * Math.min(1, dt * 8);
        if (!told && (way == Way.SHOULDER || us > 3.5 + KEEPS[age] || d < 2 || nosed < 3)) {
            told = true;
            begin("chirp");
            Noises.at("pup.chirp", x, y, z, .9f, pitch() * 1.06f);
            petals = 1.5f;
        }
        if (way == Way.GROUND && age > 1) {
            if (told || d < 1.6) slow();
            else walk(noseX, noseZ, RUN[age] * .5, w, p);
        }
        return way == Way.GROUND && age > 1;
    }

    // ---- being asked

    private void keys(EntityPlayerSP p) {
        boolean key = Keys.down(Keys.DRAGON) && !Hold.on() && !Fight.I.fallen();
        if (key) keyHeld += dt;
        if (way == Way.RIDDEN) {
            // Asked for more than once in our hurry, it does not throw us off again at once.
            if (key && !keyWas && Feel.now() - upAt > .8f) Ride.I.off(false);
        } else if (key && !keyWas) {
            if (age > 2 && prey == null) call(p);
            else if (age < 3 || prey != null) asked(p);
            keyHeld = 0;
        } else if (key && keyHeld > .4f && age > 2 && !calling) call(p);
        keyWas = key;
        // Being told that it is good.
        if (way != Way.RIDDEN && !Mine.busy() && prey == null && praised > 4 && still > .2f && Keys.down(Controls.TALK) && looking(p, age == 1 ? 1.9 : 3.5 + HIGH[age])) {
            praised = 0;
            glad(.5f);
            begin(age < 3 ? "purr" : "purr");
            Noises.at("pup.purr", x, y, z, 1, pitch());
            for (int i = 0; i < 7; i++) Dust.mote("star", x + Dust.off(.4), y + HIGH[age] + .3 + Dust.R.nextDouble() * .5, z + Dust.off(.4), Dust.off(.3), .5 + Dust.R.nextDouble() * .5, Dust.off(.3), .16, 0, 0xFFC97A, 1, 1.4, 0, .6, 1.4);
        }
    }

    private boolean looking(EntityPlayerSP p, double reach) {
        if (way == Way.SHOULDER) return p.rotationPitch > 45;
        double dx = x - p.posX, dy = y + HIGH[age] * .7 - p.posY - p.getEyeHeight(), dz = z - p.posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        net.minecraft.util.Vec3 v = p.getLookVec();
        return l < reach && (dx * v.xCoord + dy * v.yCoord + dz * v.zCoord) / l > .8;
    }

    private void call(EntityPlayerSP p) {
        for (Entity e : mc.theWorld.loadedEntityList)
            if (!Sunward.there() && e instanceof EntityFoe && ((EntityFoe) e).kind.way == com.hoard.rpg.Foe.Way.DRAGON && ((EntityFoe) e).glimpse != null && motionOf((EntityFoe) e) > .5f && e.getDistanceSqToEntity(p) < 60 * 60) {
                Glass.note("dragon." + age, "It will not be ridden at one of its own kind");
                return;
            }
        if (Ride.low(mc.theWorld, p)) {
            Glass.note("dragon." + age, "There is no room for it in here");
            return;
        }
        calling = true;
        begin("chirp");
        Noises.at("pup.chirp", x, y, z, 1.6f, pitch());
        if (far(p) < Math.pow(3 + HIGH[age], 2)) up(p);
    }

    private static float motionOf(EntityFoe f) {
        return f.glimpse.now() == null || f.glimpse.now().dying >= 0 ? 0 : f.glimpse.now().alert;
    }

    private float upAt = -9;

    private void up(EntityPlayerSP p) {
        upAt = Feel.now();
        calling = false;
        way = Way.RIDDEN;
        motion.act = null;
        Ride.I.on(p);
    }

    /** Off it, and it goes and stands to one side. */
    void letDown() {
        way = Way.GROUND;
        vx = vz = 0;
        prey = null;
    }

    private void asked(EntityPlayerSP p) {
        EntityFoe f = aimed(p, 22);
        if (f == null) f = prey;
        if (big < WAITS[age] || f == null) {
            if (motion.act == null) begin(f == null ? "look" : "shake");
            Noises.at("pup.chirp", x, y, z, .7f, pitch() * .85f);
            return;
        }
        prey = f;
        preyFor = 9;
        if (age == 2) {
            begin("pounce");
            fromX = x;
            fromY = y;
            fromZ = z;
            if (way == Way.AIR) way = Way.GROUND;
        } else begin("breath");
        big = 0;
    }

    /** From its back, wherever we are looking. */
    void breathe() {
        begin("breath");
        big = 0;
    }

    private EntityFoe aimed(EntityPlayerSP p, double reach) {
        net.minecraft.util.Vec3 v = p.getLookVec();
        EntityFoe best = null;
        double most = .9;
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (!(e instanceof EntityFoe) || ((EntityFoe) e).glimpse == null || motionDead((EntityFoe) e)) continue;
            double dx = e.posX - p.posX, dy = e.posY + e.height * .5 - p.posY - p.getEyeHeight(), dz = e.posZ - p.posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (l > reach) continue;
            double k = (dx * v.xCoord + dy * v.yCoord + dz * v.zCoord) / l - l * .003;
            if (k > most) {
                most = k;
                best = (EntityFoe) e;
            }
        }
        return best;
    }

    private static boolean motionDead(EntityFoe f) {
        return f.glimpse.now() == null || f.glimpse.now().dying >= 0;
    }

    // ---- doing things

    boolean begin(String act) {
        Act a = Roles.act(KIND[age], act);
        if (a == null) return false;
        if (motion.act != null) {
            motion.was = motion.act;
            motion.wasTime = motion.actTime;
            motion.wasLeft = 1;
        }
        motion.act = a;
        motion.actTime = 0;
        done = false;
        return true;
    }

    boolean busy() {
        return motion.act != null;
    }

    private void act() {
        if (motion.was != null) {
            motion.wasTime += dt;
            if ((motion.wasLeft -= dt * 6) <= 0) motion.was = null;
        }
        Act a = motion.act;
        if (a == null) return;
        motion.actTime += dt;
        float t = motion.actTime;
        if (t >= a.end) {
            motion.was = a;
            motion.wasTime = t;
            motion.wasLeft = 1;
            motion.act = null;
            // Now and then there was something there.
            if (a.name.equals("sniff") && prey == null && Dust.R.nextInt(3) == 0) begin("proud");
            if (a.name.equals("pounce") && prey != null && prey.kind.weight < 4) begin("pin");
            return;
        }
        if (a.name.equals("spark") && t > a.strike && !done) {
            done = true;
            sparks();
        }
        if (a.name.equals("breath")) breathes(a, t);
        if ((a.name.equals("bite") || a.name.equals("pounce")) && t > a.strike && !done) {
            done = true;
            if (prey != null && Math.sqrt(sq(prey.posX - x, prey.posZ - z)) < a.reach + 1.4 + prey.width) tell(a.name, prey);
        }
        if (a.name.equals("bite") && way == Way.RIDDEN && t > a.strike && !done) done = true;
    }

    static double sq(double a, double b) {
        return a * a + b * b;
    }

    static void tell(String what, EntityFoe on) {
        tell(what, on, "");
    }

    static void tell(String what, EntityFoe on, String part) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("what", what);
        t.setInteger("on", on.getEntityId());
        t.setString("part", part);
        Wire.toServer("pup", t);
        if (on.glimpse != null) {
            double dx = on.posX - I.x, dz = on.posZ - I.z, l = Math.max(.01, Math.sqrt(dx * dx + dz * dz));
            on.glimpse.feel(dx / l, dz / l, what.equals("spark") ? .15f : what.equals("breath") ? .3f : .7f, what.equals("spark") || what.equals("breath") ? 0 : .05f);
        }
        if (!what.equals("spark") && !what.equals("breath")) Noises.at("hit.flesh", on.posX, on.posY + 1, on.posZ, .9f, 1);
    }

    double[] mouth() {
        Model.Bone b = pose.model.get("mouth");
        if (b == null) return new double[]{x, y + HIGH[age], z, -Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw))};
        float[] m = pose.at[b.index];
        double[] a = world(m[12], m[13], m[14]), c = world(m[12] - m[8], m[13] - m[9], m[14] - m[10]);
        double dx = c[0] - a[0], dy = c[1] - a[1], dz = c[2] - a[2], l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
        return new double[]{a[0], a[1], a[2], dx / l, dy / l, dz / l};
    }

    /** From its own body, in pixels, to the world. */
    double[] world(double px, double py, double pz) {
        float g = pose.model.grain;
        double r = Math.toRadians(180 - yaw), c = Math.cos(r), s = Math.sin(r);
        px /= g;
        py /= g;
        pz /= g;
        return new double[]{x + px * c + pz * s, y + py, z - px * s + pz * c};
    }

    private void sparks() {
        double[] j = mouth();
        double dx = j[3], dy = j[4], dz = j[5];
        if (prey != null) {
            dx = prey.posX - j[0];
            dy = prey.posY + prey.height * .6 - j[1];
            dz = prey.posZ - j[2];
            double l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= l;
            dy /= l;
            dz /= l;
            if (l < 9) tell("spark", prey);
        }
        Noises.at("pup.spark", j[0], j[1], j[2], .8f, pitch() * .8f);
        for (int i = 0; i < 16; i++) {
            double v = 9 + Dust.R.nextDouble() * 9;
            Dust.mote(i % 3 == 0 ? "star" : "spark", j[0], j[1], j[2], dx * v + Dust.off(1.6), dy * v + Dust.off(1.6) + .6, dz * v + Dust.off(1.6), .14 + Dust.R.nextDouble() * .1, 0, i % 2 == 0 ? 0xFFE08A : 0xFF9A3C, 1, 2.2, 5, .4, .45);
        }
    }

    /** Its breath: a spit of fire when it is small, the cold of the dead when it can be ridden, and then the real thing. */
    private void breathes(Act a, float t) {
        float from = a.strike, until = a.spent;
        if (t < from || t > until) return;
        double[] j = mouth();
        double dx = j[3], dy = j[4], dz = j[5], reach = age == 1 ? 6 : age == 3 ? 8 : 12;
        if (way == Way.RIDDEN) {
            net.minecraft.util.Vec3 v = mc.thePlayer.getLookVec();
            dx = v.xCoord;
            dy = v.yCoord;
            dz = v.zCoord;
        } else if (prey != null) {
            dx = prey.posX - j[0];
            dy = prey.posY + prey.height * .5 - j[1];
            dz = prey.posZ - j[2];
            double l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= l;
            dy /= l;
            dz /= l;
        }
        boolean cold = age == 3;
        for (float n = dt * (age == 1 ? 120 : 260); n > Dust.R.nextFloat(); n--) {
            double v = reach * (1.4 + Dust.R.nextDouble() * .8), w = reach * .16;
            if (cold) Dust.mote(Dust.R.nextInt(3) == 0 ? "flake" : "smoke", j[0], j[1], j[2], dx * v + vx + Dust.off(w), dy * v + vy + Dust.off(w * .6), dz * v + vz + Dust.off(w), .22, 1.2, Dust.R.nextBoolean() ? 0xCFF6FF : 0x8FD6E8, .75, .9, .4, .5, .65);
            else Dust.mote("flame", j[0], j[1], j[2], dx * v + vx + Dust.off(w), dy * v + vy + Dust.off(w * .6), dz * v + vz + Dust.off(w), age == 1 ? .16 : .4, age == 1 ? .5 : 1.4, Dust.R.nextInt(3) == 0 ? 0xFFF0A8 : 0xFF8A2A, 1, 1.9, -1.5, .5, .6);
        }
        breathLamp = cold ? 1 : 2;
        if (!done || (sweepWait -= dt) <= 0) {
            done = true;
            sweepWait = .35f;
            for (Entity e : mc.theWorld.loadedEntityList) {
                if (!(e instanceof EntityFoe) || ((EntityFoe) e).glimpse == null || motionDead((EntityFoe) e)) continue;
                if (((EntityFoe) e).kind.way == com.hoard.rpg.Foe.Way.DRAGON) {
                    EntityFoe.Touch q = ((EntityFoe) e).glimpse.touch(j[0], j[1], j[2], j[0] + dx * reach * 1.4, j[1] + dy * reach * 1.4, j[2] + dz * reach * 1.4, 1.2);
                    if (q != null) tell("breath", (EntityFoe) e, q.part);
                    continue;
                }
                double ex = e.posX - j[0], ey = e.posY + e.height * .5 - j[1], ez = e.posZ - j[2], l = Math.sqrt(ex * ex + ey * ey + ez * ez);
                if (l < reach + e.width / 2 && (ex * dx + ey * dy + ez * dz) / Math.max(.1, l) > (l < 3 ? .3 : .82)) tell("breath", (EntityFoe) e);
            }
        }
    }

    private int breathLamp;
    private float sweepWait;

    // ---- on our shoulder

    private void shoulder(Stage s, EntityPlayerSP p) {
        double r = Math.toRadians(s.yaw);
        // Just where it can be seen if it leans forward, and it does; but not across a fight.
        double side = .68, on = lean - .02, up = -.56;
        x = s.x - Math.sin(r) * on + Math.cos(r) * side;
        z = s.z + Math.cos(r) * on + Math.sin(r) * side;
        y = s.y + up;
        yaw = s.yaw - 14;
        boolean busy = motion.act != null || prey != null;
        lean += ((prey != null ? .06f : busy || petals > 0 ? .15f : 0) - lean) * Math.min(1, dt * 5);
        if (prey != null) {
            motion.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(prey.posX, prey.posZ) - yaw), -80, 80);
            if (motion.act == null && spark <= 0 && sq(prey.posX - x, prey.posZ - z) < 64) {
                spark = 2.4f;
                begin("spark");
            }
        } else {
            if (nosed > 0) smells(p, p.worldObj);
            else motion.lookYaw += (-6 - motion.lookYaw) * Math.min(1, dt * 2);
            if (nosed <= 0 && motion.act == null && (bored -= dt) < 0) {
                bored = 7 + Dust.R.nextFloat() * 12;
                petals = 2;
                if (Dust.R.nextInt(3) == 0 && among("region rustwood")) leaf(s);
                else begin(new String[]{"chirp", "look", "shake", "look"}[Dust.R.nextInt(4)]);
            }
            // We have stopped somewhere. That is worth a look round.
            if (still > 4.5f && !Glass.busy() && motion.act == null && open(p.posX, p.posZ, p.posY, 3)) hopDown(p);
        }
    }

    private float lean;

    private static boolean among(String region) {
        EntityPlayerSP p = I.mc.thePlayer;
        for (Places.Place r : Hoard.places().like(region)) if (sq(r.x - p.posX, r.z - p.posZ) < r.size * r.size) return true;
        return false;
    }

    /** A leaf comes down in front of it. That is a leaf's last mistake. */
    private void leaf(Stage s) {
        double r = Math.toRadians(s.yaw), lx = s.x - Math.sin(r) * 1.6 + Math.cos(r) * .5, lz = s.z + Math.cos(r) * 1.6 + Math.sin(r) * .5;
        Dust.mote("leaf", lx, s.y + .55, lz, 0, -.8, 0, .22, 0, 0xE08A34, 1, .2, 0, .1, .75);
        begin("spark");
        spark = 2;
        glad(.05f);
    }

    /** Somebody has come apart into money, not far away. It approves. */
    void coins(double cx, double cy, double cz) {
        if (age == 0 || way == Way.RIDDEN || prey != null && age > 1 || sq(cx - x, cz - z) > 100) return;
        glad(.06f);
        if (motion.act != null) return;
        motion.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(cx, cz) - yaw), -80, 80);
        begin(age == 1 ? "hop" : "chirp");
    }

    private void hopDown(EntityPlayerSP p) {
        way = Way.AIR;
        double r = Math.toRadians(p.rotationYaw);
        for (int i = 0; i < 12; i++) {
            double a = r + Dust.off(1.2), d = 2 + Dust.R.nextDouble() * 1.6;
            toX = p.posX - Math.sin(a) * d;
            toZ = p.posZ + Math.cos(a) * d;
            if (open(toX, toZ, p.posY, 1.5)) break;
        }
        toY = Ways.under(mc.theWorld, toX, p.posY + 1.2, toZ, 4);
        landing = true;
        flown = 0;
        vx = vz = 0;
        vy = 1.5;
        begin("hop");
    }

    private boolean open(double px, double pz, double at, double fall) {
        double f = Ways.under(mc.theWorld, px, at + 1.2, pz, 6);
        return at - f < fall && !Ways.solid(mc.theWorld, px, f + .4, pz) && !Ways.solid(mc.theWorld, px, f + 1.4, pz);
    }

    // ---- on its own feet

    private void ground(Stage s, EntityPlayerSP p, World w) {
        double d = Math.sqrt(sq(p.posX - x, p.posZ - z)), floor = Ways.under(w, x, y + 1.1, z, 4);
        String doing = motion.act == null ? "" : motion.act.name;
        vy = 0;
        if (y - floor > 2.2) {
            fly(p);
            return;
        }
        y += (floor - y) * Math.min(1, dt * 14);
        if (doing.equals("pounce") && prey != null) {
            // From where it stood to where they are, over whatever is between.
            float k = MathHelper.clamp_float((motion.actTime - .5f) / .24f, 0, 1);
            face(to(prey.posX, prey.posZ), 900);
            if (k > 0 && !done) {
                double ex = prey.posX - fromX, ez = prey.posZ - fromZ, l = Math.max(.1, Math.sqrt(ex * ex + ez * ez)), stop = Math.max(0, l - .8 - prey.width / 2);
                x = fromX + ex / l * stop * k;
                z = fromZ + ez / l * stop * k;
                y = fromY + (Ways.under(w, x, Math.max(fromY, prey.posY) + 1.2, z, 6) - fromY) * k + Math.sin(k * Math.PI) * 1.1;
            }
            return;
        }
        if (doing.equals("pin") && prey != null) {
            face(to(prey.posX, prey.posZ), 400);
            return;
        }
        boolean rooted = !doing.isEmpty() && !doing.equals("chirp") && !doing.equals("spark") && !doing.equals("roar");
        if (calling) {
            if (d < 3 + HIGH[age]) up(p);
            else if (d > 20) fly(p);
            else walk(p.posX, p.posZ, RUN[age], w, p);
            return;
        }
        if (prey != null && age > 1) {
            fights(p, w, rooted);
            return;
        }
        if (rooted) {
            slow();
            return;
        }
        if (smells(p, w)) return;
        if (age == 1 && (d > 5 || prey != null)) {
            // Back up to where it belongs.
            way = Way.AIR;
            landing = false;
            flown = 0;
            vy = 3;
            return;
        }
        // Behind us and to one side, never between us and where we are looking.
        double r = Math.toRadians(p.rotationYaw), keep = KEEPS[age];
        if (d > keep + 1.5 && (still < .5f || d > keep + 4)) {
            boolean side = Math.sin(r) * (z - p.posZ) + Math.cos(r) * (x - p.posX) > 0;
            double gx = p.posX + Math.sin(r) * keep * .8 + Math.cos(r) * keep * (side ? .7 : -.7), gz = p.posZ - Math.cos(r) * keep * .8 + Math.sin(r) * keep * (side ? .7 : -.7);
            if (Ride.low(w, p) && age > 2) {
                slow();
                return;
            }
            if (d > (age == 4 ? 34 : 17) || !walk(gx, gz, d > keep + 7 ? RUN[age] : d > keep + 3 ? RUN[age] * .55 : 3.4, w, p)) fly(p);
            motion.mood = Motion.STAND;
            motion.moodIn = 0;
            return;
        }
        if (d < keep * .55 && age > 1) {
            // Out from underfoot.
            walk(x + (x - p.posX), z + (z - p.posZ), 2.5, w, p);
            return;
        }
        slow();
        idle(p, d);
    }

    private void slow() {
        double k = Math.exp(-dt * 7);
        vx *= k;
        vz *= k;
        move(mc.theWorld);
    }

    private void face(float want, double rate) {
        float d = MathHelper.wrapAngleTo180_float(want - yaw);
        yaw = MathHelper.wrapAngleTo180_float(yaw + MathHelper.clamp_float(d * Math.min(1, dt * 12), (float) (-rate * dt), (float) (rate * dt)));
    }

    /** Towards there, as fast as this. False if something is in the way. */
    private boolean walk(double gx, double gz, double speed, World w, EntityPlayerSP p) {
        double dx = gx - x, dz = gz - z, l = Math.sqrt(dx * dx + dz * dz);
        if (l < .3) {
            slow();
            return true;
        }
        float want = to(gx, gz), off = Math.abs(MathHelper.wrapAngleTo180_float(want - yaw));
        face(want, TURNS[age]);
        double v = Math.min(speed, l * 3) * Math.max(.1, 1 - off / 110), r = Math.toRadians(yaw), e = Math.min(1, dt * 6);
        vx += (-Math.sin(r) * v - vx) * e;
        vz += (Math.cos(r) * v - vz) * e;
        if (move(w)) {
            stuck = 0;
            return true;
        }
        stuck += dt;
        return stuck < .35f;
    }

    private boolean move(World w) {
        double nx = x + vx * dt, nz = z + vz * dt, ahead = age == 1 ? .2 : HIGH[age] * .35, l = Math.sqrt(vx * vx + vz * vz);
        if (l < .02) return true;
        double px = nx + vx / l * ahead, pz = nz + vz / l * ahead, f = Ways.floor(w, px, y + 1.15, pz, 4);
        if (f - y > 1.12 || y - f > 2.4 || Ways.solid(w, px, Math.max(y, f) + .7, pz) || age > 1 && Ways.solid(w, px, Math.max(y, f) + 1.5, pz)) {
            vx = vz = 0;
            return false;
        }
        x = nx;
        z = nz;
        return true;
    }

    private void fights(EntityPlayerSP p, World w, boolean rooted) {
        double d = Math.sqrt(sq(prey.posX - x, prey.posZ - z)), reach = Roles.act(KIND[age], "bite").reach + prey.width / 2;
        motion.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(prey.posX, prey.posZ) - yaw), -80, 80);
        if (far(p) > 26 * 26) {
            prey = null;
            fly(p);
            return;
        }
        if (rooted) {
            face(to(prey.posX, prey.posZ), 240);
            slow();
            return;
        }
        if (bite <= 0) {
            if (d < reach) {
                begin("bite");
                bite = age == 2 ? 2.6f : 3.2f;
                return;
            }
            if (!walk(prey.posX, prey.posZ, RUN[age], w, p)) {
                stuck = 0;
                bite = 1;
            }
            return;
        }
        // Round and about, a little way off, until it sees another chance.
        double a = Math.atan2(z - prey.posZ, x - prey.posX) + .9, far = reach + 1.8 + HIGH[age] * .4;
        walk(prey.posX + Math.cos(a) * far, prey.posZ + Math.sin(a) * far, RUN[age] * .5, w, p);
    }

    private float fowl;

    /** Nobody wants anything of it. */
    private void idle(EntityPlayerSP p, double d) {
        if (motion.act != null) return;
        float want = MathHelper.wrapAngleTo180_float(to(p.posX, p.posZ) - yaw);
        motion.lookYaw += (MathHelper.clamp_float(want, -75, 75) - motion.lookYaw) * Math.min(1, dt * 3);
        Places.Place hearth = null;
        if (still > 3) for (int i = 1; i <= 9 && hearth == null; i++) {
            Places.Place h = Hoard.places().one("hearth " + i);
            if (h != null && sq(h.x - p.posX, h.z - p.posZ) < 90 && Math.abs(h.y - p.posY) < 4) hearth = h;
        }
        int mood = still > (hearth != null ? 9 : 26) ? Motion.SLEEP : still > (hearth != null ? 3.5 : 8) ? Motion.SIT : Motion.STAND;
        mood(mood);
        if (motion.mood == Motion.SLEEP) {
            // By a fire there is sometimes a helmet, and nobody saw it brought.
            if (motion.moodIn < .1f) motion.guard = age == 1 && hearth != null && ((int) hearth.x + (int) (mc.theWorld.getWorldTime() / 6000) & 1) == 0 ? 1 : 0;
            if (Dust.R.nextFloat() < dt * .18f) Noises.at("pup.sleep", x, y, z, .5f, pitch());
            return;
        }
        if (motion.mood == Motion.STAND && Math.abs(want) > 70) face(to(p.posX, p.posZ), 150);
        // It has faced the dead. It has not faced this.
        if (age == 1 && (fowl -= dt) < 0 && motion.mood == Motion.STAND) {
            fowl = .5f;
            double[] hen = Life.near("chicken", x, y, z, 3.2);
            if (hen != null) {
                fowl = 14 + Dust.R.nextFloat() * 20;
                yaw = to(hen[0], hen[1]);
                begin("hen");
                return;
            }
        }
        if ((bored -= dt) > 0) return;
        bored = 5 + Dust.R.nextFloat() * 9;
        List<String> l = new ArrayList<String>();
        l.add("look");
        l.add("chirp");
        if (happy > .5f) l.add(age == 1 ? "hop" : "chirp");
        if (motion.mood == Motion.STAND) l.add("shake");
        if (age == 1) {
            l.add("beg");
            l.add("sniff");
            if (motion.mood == Motion.STAND) l.add("sniff");
            l.add("pounce");
        }
        if (age == 1 || motion.mood == Motion.STAND) l.add("fetch");
        begin(l.get(Dust.R.nextInt(l.size())));
    }

    private void mood(int want) {
        if (motion.mood == want) motion.moodIn = Math.min(1, motion.moodIn + dt * 1.6f);
        else if ((motion.moodIn -= dt * 2.4f) <= 0) {
            motion.moodIn = 0;
            motion.mood = want;
        }
    }

    // ---- in the air by itself

    private void fly(EntityPlayerSP p) {
        way = Way.AIR;
        landing = false;
        flown = 0;
        stuck = 0;
        vy = Math.max(vy, 2 + HIGH[age]);
        if (age > 1) begin("takeoff");
        Noises.at("hawthorn.wing", x, y, z, .3f + age * .15f, 2.1f - age * .3f);
    }

    private void air(Stage s, EntityPlayerSP p, World w) {
        flown += dt;
        double gx, gy, gz;
        if (age == 1 && !landing) {
            double r = Math.toRadians(s.yaw);
            gx = s.x + Math.cos(r) * .47;
            gz = s.z + Math.sin(r) * .47;
            gy = s.y - .3;
            if (sq(gx - x, gz - z) < .12 && Math.abs(gy - y) < .6 || flown > 4) {
                way = Way.SHOULDER;
                bored = 4;
                Noises.near("pup.chirp", .5f, pitch());
                Feel.nudge(0, -.05f, 0);
                return;
            }
        } else {
            boolean roofed = age > 2 && Ride.low(w, p);
            if (!landing && (choose -= dt) <= 0) {
                choose = .25f;
                landing = spot(p) && !roofed || flown > 9 && spot(p);
            }
            if (!landing && age == 4 && prey == null && !calling && still < 4 || roofed) {
                // It would as soon be up there.
                double a = motion.time * .32;
                gx = p.posX + Math.cos(a) * 17;
                gz = p.posZ + Math.sin(a) * 17;
                gy = p.posY + 16;
                if (still > 3 || flown > 14) landing = !roofed && spot(p);
            } else {
                gx = landing ? toX : p.posX;
                gz = landing ? toZ : p.posZ;
                gy = landing ? toY : p.posY + 5;
            }
        }
        double dx = gx - x, dz = gz - z, l = Math.sqrt(dx * dx + dz * dz), v = Math.min(age == 1 ? 7 : 8 + age * 3.5, 2 + l * 1.6), e = Math.min(1, dt * (age == 1 ? 7 : 3));
        // Over things, and down at the end.
        double up = landing && l < 4 + age ? gy : Math.max(gy, landing ? toY : 0) + Math.min(7, l * .35);
        vx += (dx / Math.max(.05, l) * Math.min(v, l * 4) - vx) * e;
        vz += (dz / Math.max(.05, l) * Math.min(v, l * 4) - vz) * e;
        double wantUp = MathHelper.clamp_double((up - y) * 2.4, -5 - age, 6 + age);
        double q = Math.sqrt(vx * vx + vz * vz);
        if (q > .5 && (Ways.solid(w, x + vx / q * 1.4, y + .5, z + vz / q * 1.4) || Ways.solid(w, x + vx / q * 1.4, y + 1.6, z + vz / q * 1.4))) {
            // A tree. Up.
            wantUp = 7;
            vx *= Math.exp(-dt * 4);
            vz *= Math.exp(-dt * 4);
        }
        vy += (wantUp - vy) * Math.min(1, dt * 5);
        x += vx * dt;
        z += vz * dt;
        y += vy * dt;
        if (q > .4) face(to(x + vx, z + vz), TURNS[age] * .7);
        double f = Ways.under(w, x, y + 1, z, 3);
        if (landing && l < .8 + age * .4 && y - f < .25 || y < f && landing) {
            y = f;
            way = Way.GROUND;
            vy = 0;
            if (age > 1) {
                begin("land");
                Dust.puff(x, y, z, age * .8, Dust.ground(x, y, z));
            }
            if (calling && far(p) < Math.pow(4 + HIGH[age], 2)) up(p);
        } else if (y < f) y = f;
        if (flown > 16 && !landing && age < 4) {
            here = false;
            flown = 0;
        }
    }

    private float choose;

    /** Somewhere near us with room to come down. */
    private boolean spot(EntityPlayerSP p) {
        double r = Math.toRadians(p.rotationYaw), keep = calling ? 1.5 + HIGH[age] : KEEPS[age];
        for (int i = 0; i < 6; i++) {
            double a = r + Math.PI + Dust.off(calling ? 3 : 1.5), px = p.posX - Math.sin(a) * keep, pz = p.posZ + Math.cos(a) * keep;
            if (!open(px, pz, p.posY, 4)) continue;
            toX = px;
            toZ = pz;
            toY = Ways.under(mc.theWorld, px, p.posY + 1.2, pz, 6);
            return true;
        }
        return false;
    }

    // ---- what is to be seen of it

    private void body(Stage s, EntityPlayerSP p, double ox, double oy, double oz) {
        Motion m = motion;
        m.time += dt;
        if (dt > 0) {
            float ease = (float) (1 - Math.exp(-dt * 12));
            double r = Math.toRadians(yaw), gx = way == Way.SHOULDER ? 0 : way == Way.RIDDEN ? Ride.I.vx : vx, gz = way == Way.SHOULDER ? 0 : way == Way.RIDDEN ? Ride.I.vz : vz, gy = way == Way.RIDDEN ? Ride.I.vy : way == Way.AIR ? vy : 0;
            m.forward = (float) (-gx * Math.sin(r) + gz * Math.cos(r));
            m.left = (float) (gx * Math.cos(r) + gz * Math.sin(r));
            m.up += (gy - m.up) * ease;
            m.walked += Math.sqrt(gx * gx + gz * gz) * dt;
            m.turning += (MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw - lastYaw) / dt, -400, 400) - m.turning) * ease;
        }
        lastYaw = yaw;
        m.grounded = way == Way.GROUND || way == Way.SHOULDER || way == Way.RIDDEN && !Ride.I.airborne();
        m.alert += ((prey != null ? 1 : 0) - m.alert) * Math.min(1, dt * 5);
        m.extra = happy;
        if (prey == null && way == Way.RIDDEN) m.lookYaw += (0 - m.lookYaw) * Math.min(1, dt * 5);
        if (way == Way.SHOULDER || way == Way.RIDDEN || prey != null) {
            m.mood = Motion.STAND;
            m.moodIn = 1;
        }
        actor.at(x, y, z, yaw);
        actor.scale = age == 1 && way == Way.SHOULDER ? .62f : 1;
        role.pose(pose, m);
        for (Motion.Felt f : m.felt) felt(f);
        m.felt.clear();
        if (breathLamp > 0) {
            double[] j = mouth();
            s.lamps.add(new Stage.Lamp(j[0] + j[3] * 2, j[1] + j[4] * 2, j[2] + j[5] * 2, breathLamp == 1 ? .4f : 1.2f, breathLamp == 1 ? .9f : .6f, breathLamp == 1 ? 1.2f : .2f, 4 + age));
            breathLamp = 0;
        }
        s.actors.add(actor);
        if (way == Way.RIDDEN) Ride.I.sit(s, p);
    }

    private void felt(Motion.Felt f) {
        double[] at = world(f.right * pose.model.grain, f.up * pose.model.grain, -f.ahead * pose.model.grain);
        String w = f.what;
        if (w.equals("chirp") || w.equals("roar")) {
            Noises.at("pup." + w, at[0], at[1], at[2], .5f + age * .25f, pitch());
            return;
        }
        if (w.equals("sniff")) {
            Noises.at("pup.sleep", at[0], at[1], at[2], .3f, pitch() * 1.6f);
            return;
        }
        if (w.equals("snap")) {
            Noises.at("pup.growl", at[0], at[1], at[2], .5f + age * .1f, pitch() * 1.15f);
            return;
        }
        if (w.equals("breath")) {
            Noises.at(age == 1 ? "pup.spark" : "hawthorn.breath", at[0], at[1], at[2], .6f + age * .2f, age == 1 ? .8f : 1.7f - age * .2f);
            return;
        }
        if (way == Way.SHOULDER || w.equals("spark")) return;
        if (w.equals("gust")) {
            Dust.puff(at[0], y, at[2], age, Dust.ground(x, y, z));
            return;
        }
        double g = Ways.floor(mc.theWorld, at[0], at[1] + .5, at[2], 3);
        if (at[1] - g > .8) return;
        boolean hard = !w.equals("step");
        if (age > 2 || hard) Dust.puff(at[0], g, at[2], f.strength * (hard ? 1.1 : .35) * HIGH[age] / 2, Dust.ground(at[0], g, at[2]));
        Noises.at(age > 3 ? "hawthorn.step" : age > 2 ? "boar.step" : "goblin.step", at[0], g, at[2], way == Way.RIDDEN ? .5f : .3f, age > 3 ? 1.3f : .95f + Dust.R.nextFloat() * .15f);
    }
}
