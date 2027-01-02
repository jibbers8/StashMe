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
import com.hoard.game.client.tale.Feast;
import com.hoard.game.client.tale.Ours;
import com.hoard.game.client.ui.Choices;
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

    /** What ours is by now, for a scene that wants one like it. */
    public static String kind() {
        return KIND[Math.max(1, Math.min(4, Ours.stage))];
    }

    /** Out of the picture: a scene in which he has no business. */
    public static void away(Stage s) {
        s.actors.remove(I.actor);
    }
    private static final String[] KIND = {"", "hatchling", "hound", "mount", "skyborn"};
    /** By age: how high its back is, how fast it runs, how near it keeps, and how long its big one takes to come back. */
    private static final double[] HIGH = {0, .5, 1.1, 2.05, 4.6}, RUN = {0, 7, 10, 12.5, 14}, KEEPS = {0, 1.6, 2.6, 4.2, 13}, WAITS = {1, 9, 13, 12, 12};
    private static final double[] TURNS = {0, 720, 520, 300, 190};

    enum Way {SHOULDER, GROUND, AIR, RIDDEN, STRIKE}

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
    /** Out of sight, while we go about as somebody else. */
    private boolean hides;

    private Pup() {
    }

    /** 0 to 1: how nearly its big one is ready again. */
    public static float ready() {
        return I.age == 0 ? 0 : (float) Math.min(1, I.big / WAITS[I.age]);
    }

    /** What it would do if it were asked just now, in a word. */
    public static String does() {
        Pup d = I;
        EntityPlayerSP p = d.mc.thePlayer;
        if (d.age == 0 || d.pose == null || p == null || d.hides) return "";
        if (d.way == Way.RIDDEN) return "Get down";
        if (d.age > 2 && d.drops(p) && !d.kin(p)) return "Catch me";
        EntityFoe f = d.meant(p);
        int b = d.begun(f);
        if (b > 0) return b == 1 ? "Set it off" : "Knock down";
        // Nothing is promised that it would only shake its head at.
        if (d.age > 2 && d.prey == null) return d.calling ? "Coming" : d.kin(p) || Ride.low(d.mc.theWorld, p) ? "" : "Ride";
        return f == null ? "" : d.age == 1 ? "Spit" : d.age == 2 ? "Pounce" : "Breathe";
    }

    /** How far off our dragon is for whoever is afraid of such things: the bigger it is, the nearer it seems. Nobody is afraid of the one on our shoulder. */
    public static double dread(double x, double y, double z) {
        if (I.pose == null || !I.here || I.hides || I.age < 2 || Math.abs(I.y - y) > 14) return 1e9;
        return Math.hypot(I.x - x, I.z - z) / (I.age == 2 ? 1 : I.age == 3 ? 1.35 : 1.8);
    }

    /** Whether we have left somebody for it to end, and it is ready to. That is the best there is to ask of it. */
    public static boolean ends() {
        EntityPlayerSP p = I.mc.thePlayer;
        return p != null && I.pose != null && I.way != Way.RIDDEN && ready() >= 1 && I.begun(I.meant(p)) > 0;
    }

    /** Whom it would go for: whoever we look at, and otherwise whoever it has its eye on. */
    private EntityFoe meant(EntityPlayerSP p) {
        EntityFoe f = aimed(p, 22);
        return f != null ? f : prey;
    }

    public static boolean riding() {
        return I.age > 2 && I.way == Way.RIDDEN;
    }

    /** Whether it has its eye on somebody. */
    boolean after() {
        return prey != null;
    }

    /** We have just hit this one. So will it. */
    void hit(EntityFoe f) {
        prey = f;
        preyFor = 9;
    }

    /** We have not stood on anything since we came into the country: whoever left it on the wing is still up there. */
    private boolean fresh = true;

    void clear() {
        fresh = true;
        hides = false;
        here = false;
        prey = null;
        way = Way.GROUND;
        motion.act = motion.was = null;
        calling = false;
        pleased = 0;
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
        if (fresh) left(p);
        // No sixty soldiers would take anybody for one of them who has that with him. It knows: it goes into the pocket, or somewhere behind the trees.
        boolean was = hides;
        hides = way != Way.RIDDEN && com.hoard.game.client.tale.Yard.hushed();
        if (hides) {
            prey = null;
            calling = false;
            motion.act = null;
            return;
        }
        if (was && here) arrive(p);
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
            if (prey != null && preyFor > 0) {
                glad(.12f);
                // One of the great ones. It had a hand in that, and would like it known.
                if (prey.kind.grand()) pleased = 2.6f;
            }
            prey = null;
        }
        if (prey == null) notice(p);
        offers(p);
        if (calling && (callFor -= dt) < 0) calling = false;
        keys(p);
        act();
        double ox = x, oy = y, oz = z;
        switch (way) {
            case SHOULDER: shoulder(s, p); break;
            case GROUND: ground(s, p, w); break;
            case AIR: air(s, p, w); break;
            case STRIKE: strike(w); break;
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

    /** Whoever said good night in the saddle is not to fall out of the sky for it. It has him until he has stood on something, however long the country takes to come. */
    private void left(EntityPlayerSP p) {
        // Not told yet where he is: then he is at the bottom of a corner of the map.
        if (p.posY < 4) return;
        if (way == Way.RIDDEN || p.onGround || p.isInWater() || Sunward.there()) fresh = false;
        else if (age > 2 && !Fight.I.fallen() && !p.capabilities.isFlying && p.posY - Ways.under(mc.theWorld, p.posX, p.posY, p.posZ, 8) > 5 && !Ride.low(mc.theWorld, p)) {
            fresh = false;
            catches(p, 60);
        }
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
            if (f.ours() || f.glimpse == null || f.glimpse.now() == null || f.glimpse.now().dying >= 0) continue;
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

    /** Pressed in a fight, and not known yet whether it will be held. */
    private boolean waits;
    private float taught;

    private void keys(EntityPlayerSP p) {
        boolean key = Keys.down(Keys.DRAGON) && !Hold.on() && !Fight.I.fallen();
        if (key) keyHeld += dt;
        if (way == Way.RIDDEN) {
            // Asked for more than once in our hurry, it does not throw us off again at once.
            if (key && !keyWas && Feel.now() - upAt > .8f) {
                Ride.I.off(false);
                // Held a moment longer than it takes, that is not being asked back up.
                keyHeld = -99;
            }
        } else if (key && !keyWas) {
            EntityFoe f = meant(p);
            waits = false;
            if (age > 2 && drops(p) && !kin(p)) {
                Choices.learned("dragon.catch");
                catches(p, 1.8f);
            }
            else if (age > 2 && prey == null && begun(f) == 0) call(p);
            else if (age > 2 && prey != null && begun(f) == 0) waits = true;
            else if (age < 3 || prey != null) asked(p);
            keyHeld = 0;
        } else if (key && keyHeld > .4f && age > 2 && !calling && way != Way.STRIKE) {
            waits = false;
            call(p);
        } else if (!key && waits) {
            // Let go of at once: it is its breath that is wanted, and not its back.
            waits = false;
            if (keyHeld < .4f && !Hold.on() && !Fight.I.fallen()) asked(p);
        }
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

    /** Whether one of the great ones is at us. */
    boolean kin(EntityPlayerSP p) {
        for (Entity e : mc.theWorld.loadedEntityList)
            if (!Sunward.there() && e instanceof EntityFoe && ((EntityFoe) e).kind.way == com.hoard.rpg.Foe.Way.DRAGON && ((EntityFoe) e).glimpse != null && motionOf((EntityFoe) e) > .5f && e.getDistanceSqToEntity(p) < 60 * 60) return true;
        return false;
    }

    private void call(EntityPlayerSP p) {
        if (kin(p)) {
            Glass.note("dragon." + age, "It will not be ridden at one of its own kind");
            return;
        }
        if (Ride.low(mc.theWorld, p)) {
            Glass.note("dragon." + age, "There is no room for it in here");
            return;
        }
        calling = true;
        callFor = 12;
        begin("chirp");
        Noises.at("pup.chirp", x, y, z, 1.6f, pitch());
        if (far(p) < Math.pow(3 + HIGH[age], 2)) mounts(p);
    }

    private static float motionOf(EntityFoe f) {
        return f.glimpse.now() == null || f.glimpse.now().dying >= 0 ? 0 : f.glimpse.now().alert;
    }

    private float upAt = -9, callFor;

    /** It has come, as it was asked to. But much may have happened to us since then. */
    private void mounts(EntityPlayerSP p) {
        calling = false;
        if (!Glass.busy() && !Fight.I.fallen() && !kin(p) && !Ride.low(mc.theWorld, p)) up(p);
    }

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
        EntityFoe f = meant(p);
        if (big < WAITS[age] || f == null) {
            if (motion.act == null) begin(f == null ? "look" : "shake");
            Noises.at("pup.chirp", x, y, z, .7f, pitch() * .85f);
            return;
        }
        prey = f;
        preyFor = 9;
        int begun = begun(f);
        if (begun > 0) {
            finishes(f, begun);
            return;
        }
        if (age != 2) {
            // Too far for it. Then it keeps it, and says so.
            double[] j = mouth();
            double up = f.posY + f.height * .5 - j[1], l = Math.sqrt(sq(f.posX - j[0], f.posZ - j[2]) + up * up) - f.width / 2;
            if (l > (age == 1 ? 6 : age == 3 ? 8 : 12)) {
                if (age > 2 && Ride.low(mc.theWorld, p)) Glass.note("dragon." + age, "It cannot get in here");
                else if (motion.act == null) begin(age == 1 ? "shake" : "chirp");
                Noises.at("pup.chirp", x, y, z, .7f, pitch() * .85f);
                return;
            }
        }
        if (age == 2) {
            begin("pounce");
            fromX = x;
            fromY = y;
            fromZ = z;
            if (way == Way.AIR) way = Way.GROUND;
        } else begin("breath");
        big = 0;
    }

    // ---- what we begin it ends

    /** Whom it is coming down on: 1 to set off what we have left on him, 2 to knock him out of the air again. */
    private int ends;
    private float struckFor, offered;
    /** Whether it has got there. It stays on him for a moment, for the blow to be seen, and only then goes off over him. */
    private boolean met;
    private int offer;

    /** Whether we have left something for it to end: 0 nothing, 1 he has a spell on him that waits for a blow, 2 he is in the air and cannot help it. */
    private int begun(EntityFoe f) {
        if (f == null || f.glimpse == null || f.glimpse.now() == null || motionDead(f) || Sunward.there()) return 0;
        if (f.kind.weight < 5 && f.kind.way != com.hoard.rpg.Foe.Way.DRAGON && !f.glimpse.now().ground && f.posY - Ways.under(mc.theWorld, f.posX, f.posY + .3, f.posZ, 6) > .5) return 2;
        return f.prime() != com.hoard.game.fight.Blow.Prime.NONE ? 1 : 0;
    }

    /** The first time there is something for it to end, and the first time we fall with it big enough to catch us, we are told. Never after that. */
    private void offers(EntityPlayerSP p) {
        if (way == Way.RIDDEN || way == Way.STRIKE || Fight.I.fallen() || Hold.on()) return;
        if (age > 2 && drops(p) && !kin(p)) {
            if (!Choices.knows("dragon.catch")) Glass.hint("{key.hoard.dragon}  It will catch you");
            return;
        }
        int now = big < WAITS[age] ? 0 : begun(meant(p));
        if (now != 0 && !Choices.knows("dragon.ends" + now)) {
            offer = now;
            offered += dt;
            Glass.hint(now == 1 ? "{key.hoard.dragon}  Your dragon sets it off" : "{key.hoard.dragon}  Your dragon knocks him down");
        } else if (offer != 0 && now != offer) {
            // Seen and let go by. We have been told.
            if (offered > 2.5f) Choices.learned("dragon.ends" + offer);
            offer = 0;
        } else if (now == 0 && age > 2 && prey != null && !Choices.knows("dragon.hold") && !kin(p)) {
            Glass.hint("{key.hoard.dragon}  It breathes    Hold  Get on");
            if ((taught += dt) > 4) Choices.learned("dragon.hold");
        }
    }

    private void finishes(EntityFoe f, int how) {
        Choices.learned("dragon.ends" + how);
        offer = 0;
        ends = how;
        struckFor = 0;
        met = false;
        fromX = x;
        fromY = y;
        fromZ = z;
        way = Way.STRIKE;
        // He does not get to come down by himself before it is there.
        if (how == 2) tell("hang", f);
        landing = calling = false;
        nosed = 0;
        begin("pounce");
        if (motion.act != null) motion.actTime = Math.max(0, motion.act.strike - .36f);
        // What it does to him is settled when it gets there, not by the clock of the leap.
        done = true;
        // It likes this better than anything, and is ready again the sooner for it.
        big = (float) (WAITS[age] * .4);
        Noises.at("hawthorn.wing", x, y, z, .5f + age * .12f, 2.1f - age * .3f);
    }

    /** Up over him, and down. */
    private void strike(World w) {
        final float up = .27f, down = .11f, stays = .13f;
        struckFor += dt;
        if (prey == null || motionDead(prey)) {
            fly(mc.thePlayer);
            return;
        }
        double ox = x, oy = y, oz = z, over = prey.posY + prey.height + 1.6 + HIGH[age];
        if (struckFor < up) {
            double k = struckFor / up, e = k * k * (3 - 2 * k);
            x = fromX + (prey.posX - fromX) * e;
            z = fromZ + (prey.posZ - fromZ) * e;
            y = fromY + (over - fromY) * Math.sin(k * Math.PI / 2);
        } else {
            double k = Math.min(1, (struckFor - up) / down);
            x = prey.posX;
            z = prey.posZ;
            y = over + (prey.posY + prey.height * .35 - over) * k * k;
        }
        if (dt > 0) {
            vx = MathHelper.clamp_double((x - ox) / dt, -14, 14);
            vy = MathHelper.clamp_double((y - oy) / dt, -30, 20);
            vz = MathHelper.clamp_double((z - oz) / dt, -14, 14);
        }
        if (struckFor < up) face(to(prey.posX, prey.posZ), 1400);
        if (struckFor >= up + down && !met) {
            met = true;
            meets(w);
        }
        if (struckFor < up + down + stays) return;
        // And off over him, out of our sight of him, and round to us again.
        EntityPlayerSP p = mc.thePlayer;
        double l = Math.max(.1, Math.sqrt(sq(prey.posX - p.posX, prey.posZ - p.posZ))), side = (prey.getEntityId() & 1) == 0 ? .7 : -.7;
        way = Way.AIR;
        landing = false;
        flown = 0;
        vx = ((prey.posX - p.posX) + (prey.posZ - p.posZ) * side) / l * 7;
        vz = ((prey.posZ - p.posZ) - (prey.posX - p.posX) * side) / l * 7;
        vy = 6;
    }

    private void meets(World w) {
        tell(ends == 2 ? "slam" : "burst", prey);
        double floor = Ways.under(w, prey.posX, prey.posY + .5, prey.posZ, 8);
        Feel.rattle(ends == 2 ? .5f : .35f);
        Feel.kick(0, 1.6f, 0);
        Noises.at("land", x, y, z, 1, .8f);
        if (ends == 2) {
            Dust.puff(prey.posX, floor, prey.posZ, 2.4 + age * .5, Dust.ground(prey.posX, floor, prey.posZ));
            for (int i = 0; i < 18; i++) {
                double a = i * Math.PI / 9, v = 6 + Dust.R.nextDouble() * 4;
                Dust.mote("smoke", prey.posX + Math.cos(a) * .6, floor + .15, prey.posZ + Math.sin(a) * .6, Math.cos(a) * v, .6, Math.sin(a) * v, .3, 1.6, Dust.ground(prey.posX, floor, prey.posZ), .7, .1, 0, 4, .5);
            }
        }
        glad(.15f);
    }

    /** Whether we are on our way down from somewhere, with enough of it left. */
    private boolean drops(EntityPlayerSP p) {
        return way != Way.RIDDEN && !p.onGround && p.motionY < -.5 && !p.isInWater() && !p.capabilities.isFlying && !Fight.I.fallen() && !Sunward.there()
                && p.posY - Ways.under(mc.theWorld, p.posX, p.posY, p.posZ, 8) > 4.5 && !Ride.low(mc.theWorld, p);
    }

    /** It was never far away. */
    private void catches(EntityPlayerSP p, float keeps) {
        here = true;
        x = p.posX;
        y = p.posY;
        z = p.posZ;
        yaw = p.rotationYaw;
        up(p);
        Ride.I.catches(p, yaw, keeps);
        Noises.at("pup.chirp", x, y, z, 1.4f, pitch());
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
            if (!(e instanceof EntityFoe) || ((EntityFoe) e).ours() || ((EntityFoe) e).glimpse == null || motionDead((EntityFoe) e)) continue;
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
            if (a.name.equals("pounce") && way == Way.GROUND && ends == 0 && prey != null && prey.kind.weight < 4) begin("pin");
            if (a.name.equals("pounce")) ends = 0;
            return;
        }
        if (a.name.equals("spark") && t > a.strike && !done) {
            done = true;
            sparks();
        }
        if (a.name.equals("breath")) breathes(a, t);
        if ((a.name.equals("bite") && way != Way.RIDDEN || a.name.equals("pounce")) && t > a.strike && !done) {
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
            double[] q = aim(j, reach);
            dx = q[0] - j[0];
            dy = q[1] - j[1];
            dz = q[2] - j[2];
            double l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= l;
            dy /= l;
            dz /= l;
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
                if (!(e instanceof EntityFoe) || ((EntityFoe) e).ours() || ((EntityFoe) e).glimpse == null || motionDead((EntityFoe) e)) continue;
                if (((EntityFoe) e).kind.way == com.hoard.rpg.Foe.Way.DRAGON) {
                    EntityFoe.Touch q = way == Way.RIDDEN ? looked((EntityFoe) e, j, reach * 1.4) : ((EntityFoe) e).glimpse.touch(j[0], j[1], j[2], j[0] + dx * reach * 1.4, j[1] + dy * reach * 1.4, j[2] + dz * reach * 1.4, 1.2);
                    if (q != null) tell("breath", (EntityFoe) e, q.part);
                    continue;
                }
                double ex = e.posX - j[0], ey = e.posY + e.height * .5 - j[1], ez = e.posZ - j[2], l = Math.sqrt(ex * ex + ey * ey + ez * ez);
                if (way == Way.RIDDEN) {
                    // Seen from our eyes, and not from its mouth.
                    net.minecraft.util.Vec3 v = mc.thePlayer.getLookVec();
                    double ux = e.posX - mc.thePlayer.posX, uy = e.posY + e.height * .5 - mc.thePlayer.posY - mc.thePlayer.getEyeHeight(), uz = e.posZ - mc.thePlayer.posZ, u = Math.max(.1, Math.sqrt(ux * ux + uy * uy + uz * uz));
                    if (u < far(j, reach) && (ux * v.xCoord + uy * v.yCoord + uz * v.zCoord) / u > .9) tell("breath", (EntityFoe) e);
                    continue;
                }
                if (l < reach + e.width / 2 && (ex * dx + ey * dy + ez * dz) / Math.max(.1, l) > (l < 3 ? .3 : .82)) tell("breath", (EntityFoe) e);
            }
        }
    }

    private int breathLamp;

    /** Its mouth is a long way in front of our eyes and above them. What we look at is what it means: how far that is along our look, from nothing to where its breath ends. */
    private double far(double[] mouth, double reach) {
        EntityPlayerSP p = mc.thePlayer;
        double a = mouth[0] - p.posX, b = mouth[1] - p.posY - p.getEyeHeight(), c = mouth[2] - p.posZ;
        return Math.sqrt(a * a + b * b + c * c) + reach;
    }

    /** What of a dragon we look at from its back, if that is near enough to its mouth. */
    EntityFoe.Touch looked(EntityFoe f, double[] mouth, double reach) {
        EntityPlayerSP p = mc.thePlayer;
        net.minecraft.util.Vec3 v = p.getLookVec();
        double ex = p.posX, ey = p.posY + p.getEyeHeight(), ez = p.posZ, l = far(mouth, reach);
        return f.glimpse.touch(ex + v.xCoord * 2, ey + v.yCoord * 2, ez + v.zCoord * 2, ex + v.xCoord * l, ey + v.yCoord * l, ez + v.zCoord * l, 2);
    }

    /** Where its breath goes while we ride it: to whatever we look at, and if that is nothing, out to where it ends. */
    private double[] aim(double[] mouth, double reach) {
        EntityPlayerSP p = mc.thePlayer;
        net.minecraft.util.Vec3 v = p.getLookVec();
        double l = far(mouth, reach * 1.4);
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (!(e instanceof EntityFoe) || ((EntityFoe) e).kind.way != com.hoard.rpg.Foe.Way.DRAGON || ((EntityFoe) e).glimpse == null || motionDead((EntityFoe) e)) continue;
            EntityFoe.Touch q = looked((EntityFoe) e, mouth, reach * 1.4);
            if (q != null) return new double[]{q.x, q.y, q.z};
        }
        return new double[]{p.posX + v.xCoord * l, p.posY + p.getEyeHeight() + v.yCoord * l, p.posZ + v.zCoord * l};
    }
    private float sweepWait;

    // ---- on our shoulder

    private void shoulder(Stage s, EntityPlayerSP p) {
        double r = Math.toRadians(s.yaw);
        // Out of the picture altogether while it only sits there; when something is the matter it comes round and up from
        // below until all of its face is in it, and turns that to us. Never half of it, which would be a coloured block at the edge of everything.
        // Through a narrow eye it has to be further off for that.
        double far = .85 * Math.max(1, Math.tan(Math.toRadians(35)) / Math.tan(Math.toRadians(s.fov / 2)));
        double side = .70 + .10 * lean, on = -.62 + (.62 + far) * lean, up = -.56 - .24 * lean - .7 * Math.sin(Math.PI * lean);
        x = s.x - Math.sin(r) * on + Math.cos(r) * side;
        z = s.z + Math.cos(r) * on + Math.sin(r) * side;
        y = s.y + up;
        yaw = s.yaw - 14 + 69 * lean;
        // Not across a fight, except for the moment it has something to add to it.
        lean += ((motion.act != null || petals > 0 && prey == null ? 1 : 0) - lean) * Math.min(1, dt * (motion.act != null ? 7 : 4));
        if (prey != null) {
            motion.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(prey.posX, prey.posZ) - yaw), -80, 80);
            if (motion.act == null && spark <= 0 && sq(prey.posX - x, prey.posZ - z) < 64) {
                spark = 2.4f;
                begin("spark");
            }
        } else if (!listens(p, p.worldObj)) {
            if (nosed > 0) smells(p, p.worldObj);
            else motion.lookYaw += (-6 + 81 * lean - motion.lookYaw) * Math.min(1, dt * 2);
            if (nosed <= 0) notices(p);
            if (nosed <= 0 && motion.act == null && (bored -= dt) < 0) {
                bored = 7 + Dust.R.nextFloat() * 12;
                petals = 2.6f;
                if (Dust.R.nextInt(3) == 0 && among("region rustwood")) leaf(s);
                else habit(new ArrayList<String>(java.util.Arrays.asList("chirp", "look", "shake")));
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
        return at - f < fall && !Ways.solid(mc.theWorld, px, f + .4, pz) && !Ways.solid(mc.theWorld, px, f + 1.4, pz) && !drowns(px, f, pz);
    }

    /** Whether the water there is over its back. */
    private boolean drowns(double px, double f, double pz) {
        return Ways.water(MathHelper.floor_double(px), MathHelper.floor_double(f + Math.max(.6, HIGH[age] + .05)), MathHelper.floor_double(pz));
    }

    // ---- on its own feet

    private void ground(Stage s, EntityPlayerSP p, World w) {
        double d = Math.sqrt(sq(p.posX - x, p.posZ - z)), floor = Ways.under(w, x, y + 1.1, z, 4);
        String doing = motion.act == null ? "" : motion.act.name;
        vy = 0;
        if (y - floor > 2.2 || age > 1 && drowns(x, floor, z)) {
            // Over an edge, or into water that is too deep to walk in.
            fly(p);
            return;
        }
        y += (floor - y) * Math.min(1, dt * 14);
        if (listens(p, w)) return;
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
            if (d < 3 + HIGH[age]) mounts(p);
            else if (d > 20) fly(p);
            else if (!walk(p.posX, p.posZ, RUN[age], w, p)) fly(p);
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
        if (age > 1 && (Feast.within() || Hold.on() && sq(Feast.DOOR_X - x, Feast.DOOR_Z - z) < 9)) {
            // It has no manners and knows it: by the door, until they have risen.
            if (sq(Feast.DOOR_X - x, Feast.DOOR_Z - z) > 2 && walk(Feast.DOOR_X, Feast.DOOR_Z, RUN[age] * .4, w, p)) return;
            slow();
            idle(p, d);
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
        if (d < keep * (age > 2 ? .8 : .55) && age > 1) {
            // Out from underfoot, to our right if it has no better idea.
            double ux = d < .4 ? -Math.cos(r) : (x - p.posX) / d, uz = d < .4 ? -Math.sin(r) : (z - p.posZ) / d;
            if (!walk(x + ux * keep, z + uz * keep, RUN[age] * .45, w, p)) walk(x - Math.sin(r) * keep, z + Math.cos(r) * keep, RUN[age] * .45, w, p);
            return;
        }
        // All of it in the picture or none of it: half a dragon at the edge of everything is a coloured wall. It steps back behind us, or as
        // long as it is small a little way out in front and to one side.
        double high = Math.tan(Math.toRadians(s.fov / 2)), wide = Math.toDegrees(Math.atan(high * mc.displayWidth / Math.max(1, mc.displayHeight))), half = Math.toDegrees(Math.atan(HIGH[age] * .8 / Math.max(1, d)));
        double off = Math.abs(MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(p.posX - x, z - p.posZ)) - p.rotationYaw));
        boolean cut = Math.abs(off - wide) < half || age == 1 && off < wide && 1.65 / Math.max(.1, d) > high;
        halved = cut || halved > 1.2f && off > wide - half - 8 && off < wide + half + 12 ? halved + dt : 0;
        if (halved > 6) halved = -6;
        if (halved > 1.2f) {
            double q = Math.sin(r) * (z - p.posZ) + Math.cos(r) * (x - p.posX) > 0 ? 1 : -1, on = age == 1 ? Math.max(3, 1.9 / high) : -keep * .8, by = q * (age == 1 ? on * .45 : keep * .7);
            if (walk(p.posX - Math.sin(r) * on + Math.cos(r) * by, p.posZ + Math.cos(r) * on + Math.sin(r) * by, age == 1 ? 2.2 : 3.4, w, p)) return;
        }
        slow();
        idle(p, d);
    }

    /** How long it has stood half in the picture. */
    private float halved;

    /** Where it sits while we talk to somebody, x y z; and whether it has looked for that. */
    private double[] seat;
    private boolean sought;

    /** We are talking to somebody: it goes and sits at his side, and not between him and the eye. */
    private boolean listens(EntityPlayerSP p, World w) {
        double[] t = Hold.talked;
        if (t == null || prey != null || calling || age > 3 || Feast.within()) {
            seat = null;
            sought = false;
            return false;
        }
        if (!sought) {
            sought = true;
            double a = Math.atan2(t[4] - t[2], t[3] - t[0]), far = 1.15 + HIGH[age] * .55;
            for (int i = 0; i < 10 && seat == null; i++) {
                // Straight out to one side of him, then further back, then further off.
                double b = a + (i % 2 == 0 ? 1 : -1) * (1.5 + i / 2 % 3 * .35), q = far + (i > 5 ? .8 : 0), sx = t[0] + Math.cos(b) * q, sz = t[2] + Math.sin(b) * q;
                if (open(sx, sz, t[1], 1)) seat = new double[]{sx, Ways.under(w, sx, t[1] + 1.2, sz, 3), sz};
            }
            if (seat != null && sq(seat[0] - x, seat[2] - z) > 1 && (way == Way.SHOULDER || age == 1)) {
                way = Way.AIR;
                landing = true;
                toX = seat[0];
                toY = seat[1];
                toZ = seat[2];
                flown = 0;
                vy = 1.5;
                begin("hop");
                return true;
            }
        }
        if (way != Way.GROUND) return false;
        if (seat != null && sq(seat[0] - x, seat[2] - z) > .2 && walk(seat[0], seat[2], 3 + age, w, p)) return true;
        slow();
        mood(Motion.SIT);
        face(to(t[3], t[4]), 200);
        motion.lookYaw += (MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to(t[0], t[2]) - yaw), -75, 75) - motion.lookYaw) * Math.min(1, dt * 3);
        return true;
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
        if (f - y > 1.12 || y - f > 2.4 || Ways.solid(w, px, Math.max(y, f) + .7, pz) || age > 1 && Ways.solid(w, px, Math.max(y, f) + 1.5, pz) || age > 1 && drowns(px, f, pz) && !drowns(x, y, z)) {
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
        if (age > 2) {
            // But not between us and them: a wing across the picture helps nobody. It waits on the side it has come from.
            double ours = Math.atan2(p.posZ - prey.posZ, p.posX - prey.posX), off = Math.IEEEremainder(a - ours, Math.PI * 2);
            if (Math.abs(off) < 1.3) a = ours + (Math.IEEEremainder(a - .9 - ours, Math.PI * 2) < 0 ? -1.3 : 1.3);
        }
        walk(prey.posX + Math.cos(a) * far, prey.posZ + Math.sin(a) * far, RUN[age] * .5, w, p);
    }

    private float fowl, pleased, cold, chests = 6;
    private String lastly = "";

    /** One of these, but not what it did last. */
    private void habit(List<String> l) {
        l.removeAll(java.util.Collections.singleton(lastly));
        if (l.isEmpty()) return;
        begin(lastly = l.get(Dust.R.nextInt(l.size())));
    }

    /** What is round it does something to it, now and then: the end of a great fight, the cold, a chest that nobody has opened. True if so. */
    private boolean notices(EntityPlayerSP p) {
        if (motion.act != null || prey != null || nosed > 0) return false;
        if (pleased > 0) {
            if ((pleased -= dt) > 0) return false;
            glad(1);
            begin(lastly = way == Way.GROUND ? age == 1 ? "proud" : "roar" : "chirp");
            if (way == Way.SHOULDER) petals = 2;
            return true;
        }
        if ((cold -= dt) < 0) {
            // Soon after we have come up there, and then only now and again.
            cold = 5;
            if (fire(p, 12) == null && among("region cold") && !Ride.low(mc.theWorld, p)) {
                cold = 24 + Dust.R.nextFloat() * 30;
                shivers = 1.7f;
                petals = Math.max(petals, 1.7f);
                Noises.at("pup.chirp", x, y, z, .35f, pitch() * 1.2f);
                return true;
            }
        }
        if ((chests -= dt) < 0) {
            chests = 3;
            if (Passing.beset(30)) return false;
            for (Places.Place c : Hoard.places().like("chest ")) {
                if (sq(c.x - p.posX, c.z - p.posZ) > 25 * 25 || Math.abs(c.y - p.posY) > 5 || sq(c.x - p.posX, c.z - p.posZ) < 9 || c.name.equals(smelt) || Ours.TALE.flag(c.name.replace(' ', '.'))) continue;
                if (!nose(c.x, c.z)) return false;
                // Once for each, unless something else has come between. It is a nose and not a bell.
                smelt = c.name;
                chests = 40;
                return true;
            }
        }
        return false;
    }

    private String smelt = "";
    private float shivers;

    private Places.Place fire(EntityPlayerSP p, double within) {
        for (Places.Place h : Hoard.places().like("hearth ")) if (sq(h.x - p.posX, h.z - p.posZ) < within * within && Math.abs(h.y - p.posY) < 4) return h;
        return null;
    }

    /** Nobody wants anything of it. */
    private void idle(EntityPlayerSP p, double d) {
        if (motion.act != null || notices(p)) return;
        float want = MathHelper.wrapAngleTo180_float(to(p.posX, p.posZ) - yaw);
        motion.lookYaw += (MathHelper.clamp_float(want, -75, 75) - motion.lookYaw) * Math.min(1, dt * 3);
        Places.Place hearth = still > 2 ? fire(p, 9.5) : null;
        // Nearer to the fire than we are, if it can. It is not asked whether that is wise.
        double warm = hearth == null ? 0 : Math.sqrt(sq(hearth.x - x, hearth.z - z)), snug = 1.5 + HIGH[age] * .8;
        if (hearth != null && warm > snug + .5 && age < 4 && still < 14) {
            motion.mood = Motion.STAND;
            if (walk(hearth.x, hearth.z, 1.8 + age * .4, mc.theWorld, p)) return;
            still = 14;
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
        habit(l);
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
            if (calling && !roofed && !landing && flown > .6f && far(p) < Math.pow(5 + HIGH[age], 2)) {
                // Nowhere to come down: it takes us as we are.
                up(p);
                return;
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
        if (age > 1 && !calling) {
            // Home by way of our side and not through our eyes: a wing across the whole picture is no way to end anything.
            double r = Math.toRadians(s.yaw), fx = -Math.sin(r), fz = Math.cos(r), ahead = (x - s.x) * fx + (z - s.z) * fz, side = (z - s.z) * fx - (x - s.x) * fz, wide = 4.5 + HIGH[age] * 2;
            if (ahead > -1.5 && ahead < 18 && Math.abs(side) < wide && (gx - s.x) * fx + (gz - s.z) * fz < 2) {
                double out = (side < 0 ? -1 : 1) * (wide + 2);
                gx = s.x + fx * ahead * .6 - fz * out;
                gz = s.z + fz * ahead * .6 + fx * out;
            }
        }
        double dx = gx - x, dz = gz - z, l = Math.sqrt(dx * dx + dz * dz), v = Math.min(age == 1 ? 7 : 8 + age * 3.5, 2 + l * 1.6), e = Math.min(1, dt * (age == 1 ? 7 : 3));
        // Over things, and down at the end.
        double up = landing && l < 4 + age && sq(toX - x, toZ - z) < 36 ? gy : Math.max(gy, landing ? toY : 0) + Math.min(7, l * .35);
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
            if (calling && far(p) < Math.pow(4 + HIGH[age], 2)) mounts(p);
        } else if (y < f) y = f;
        if (flown > 16 && !landing && age < 4) {
            // It cannot get to us. Then it is simply there again, but not before our eyes.
            if (!com.hoard.game.client.roam.Sight.seen(s, x, y + HIGH[age] * .5, z) && !deep(p)) here = false;
            flown = 9;
        }
    }

    /** Whether there is water under us and nothing to stand on: it stays above us until we are out. */
    private boolean deep(EntityPlayerSP p) {
        return p.isInWater() && drowns(p.posX, Ways.under(mc.theWorld, p.posX, p.posY + .5, p.posZ, 8), p.posZ);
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
            double r = Math.toRadians(yaw), gx = way == Way.SHOULDER ? 0 : way == Way.RIDDEN ? Ride.I.vx : vx, gz = way == Way.SHOULDER ? 0 : way == Way.RIDDEN ? Ride.I.vz : vz, gy = way == Way.RIDDEN ? Ride.I.vy : way == Way.AIR || way == Way.STRIKE ? vy : 0;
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
        // All of it, from the nose to the tail, and its breath to be seen.
        float shiver = 0;
        if (shivers > 0) {
            shivers -= dt;
            shiver = (float) Math.sin(m.time * 70) * 2.8f * Math.min(1, shivers * 2);
            if (Dust.R.nextFloat() < dt * 9) {
                double[] j = mouth();
                Dust.mote("smoke", j[0], j[1], j[2], j[3] * .8, .25, j[5] * .8, .05 * (1 + age), .25, 0xE6F0F8, .35, .2, 0, 1.5, .8);
            }
        }
        actor.at(x, y, z, yaw + shiver);
        actor.scale = age == 1 && way == Way.SHOULDER ? .62f : 1;
        // Not round our eyes, for as long as we have only just got down from it.
        actor.gone = way == Way.GROUND && age > 1 ? (float) MathHelper.clamp_double(1.6 - Math.sqrt(sq(p.posX - x, p.posZ - z)) / (HIGH[age] * .5), 0, 1) : 0;
        // Off our shoulder it flies close past the eye, where it would be all there is to see.
        if (age == 1 && (way == Way.AIR || way == Way.STRIKE)) actor.gone = (float) MathHelper.clamp_double((2.2 - Math.sqrt(sq(s.x - x, s.z - z) + (s.y - y - .3) * (s.y - y - .3))) / .7, 0, 1);
        // In a fight, what of it is right before our eyes thins out, and no more than that.
        float by = way == Way.GROUND && age > 1 && (prey != null || Music.danger() > 0) ? 2 + (float) HIGH[age] : 0;
        actor.near += (by - actor.near) * Math.min(1, dt * 4);
        if (actor.near < .05f) actor.near = 0;
        // While we talk to somebody there is nothing between the eye and him.
        if (Hold.talked != null && way == Way.GROUND) actor.near = 2.4f + (float) HIGH[age];
        // Nor does it hang in the air where our shoulder was.
        if (Hold.talked != null && way == Way.SHOULDER) actor.gone = 1;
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
        if (w.equals("beat")) {
            // The small one's is a flutter, and three a second of it.
            if (age > 2) Noises.at("hawthorn.wing", at[0], at[1], at[2], (way == Way.RIDDEN ? .3f : .45f) * f.strength, 2.1f - age * .3f + Dust.R.nextFloat() * .1f);
            return;
        }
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
