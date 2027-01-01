package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.game.world.HoardWorld;
import com.hoard.game.client.ui.Choices;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Ways;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * On its back. We steer by looking. On the ground it has a horse's weight: it takes a moment to get going and a wide turn at full stretch.
 * At the third age it can only hold what height it has, and trade it for speed; at the fourth height and speed are the same money, spent and
 * earned with the nose, and the wings pay the interest.
 */
public final class Ride {
    static final Ride I = new Ride();
    /** Of the country: it is no use going further. */
    private static final double EDGE = 6, HIGHEST = 235;
    private final Minecraft mc = Minecraft.getMinecraft();
    /** Blocks a second. */
    double vx, vy, vz;
    private double speed, pitch, wasX, wasY, wasZ, eyeX, eyeY, eyeZ;
    private float yaw, wasYaw, seated, roll, bite, trample, wide, wind, beat;
    private boolean air, jumpWas, spreads, attackWas, useWas, flapped, on;
    /** For how many ticks there has been a roof over us. */
    private int lowFor;

    private Ride() {
    }

    void clear() {
        on = air = false;
        speed = vx = vy = vz = 0;
    }

    boolean airborne() {
        return air;
    }

    /** Whether there is a roof too near for something this size. */
    static boolean low(World w, EntityPlayerSP p) {
        double top = p.posY + (Pup.I.age > 3 ? 7 : 4);
        for (double h = p.posY + 1.9; h < top; h++) if (Ways.solid(w, p.posX, h, p.posZ)) return true;
        return false;
    }

    void on(EntityPlayerSP p) {
        Pup d = Pup.I;
        on = true;
        air = !p.onGround;
        speed = Math.sqrt(d.vx * d.vx + d.vz * d.vz) * .7;
        yaw = wasYaw = d.yaw;
        pitch = 0;
        vy = 0;
        seated = 0;
        jumpWas = attackWas = useWas = true;
        wasX = p.posX;
        wasY = p.posY;
        wasZ = p.posZ;
        eyeX = eyeZ = 0;
        eyeY = 0;
        Noises.near("cloth", .8f, .9f);
        Feel.nudge(0, -.15f, 0);
        if (Choices.knows("ride." + d.age)) return;
        Choices.learned("ride." + d.age);
        told = 6;
    }

    /** Off it, whatever we were at: we are somewhere else. */
    public static void down() {
        if (Pup.riding()) I.off(true);
    }

    /** @param thrown it had no say in it */
    void off(boolean thrown) {
        EntityPlayerSP p = mc.thePlayer;
        if (!thrown && air && !p.isInWater() && !Sunward.I.under(p, 9) && p.posY - Ways.under(mc.theWorld, p.posX, p.posY + .5, p.posZ, 5) > 3) {
            Glass.note("dragon." + Pup.I.age, "Not from up here");
            return;
        }
        clear();
        Pup.I.letDown();
        if (!thrown) Sunward.I.down(p);
        p.motionY = Math.min(0, p.motionY);
        p.fallDistance = 0;
        Fight.I.stands();
        Noises.near("land", .5f, 1);
    }

    /** We were falling, and now we are not. It holds its wings out by itself until we have got our breath back. */
    void catches(EntityPlayerSP p, float to, float keeps) {
        double was = p.motionY * 20;
        flying(to, Math.max(10, Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ) * 20));
        vy = Math.max(-16, was * .6);
        kept = keeps;
        spreads = false;
        p.fallDistance = 0;
        Feel.kick(0, 5, 0);
        Feel.nudge(0, -.4f, 0);
        Feel.rattle(.3f);
    }

    /** How much longer it does. */
    private float kept;
    /** How much longer it is said how this is done. */
    private float told;

    /** In the air already, and going like this. */
    void flying(float to, double fast) {
        yaw = wasYaw = to;
        speed = fast;
        air = true;
        pitch = 0;
        lift = 3;
        double r = Math.toRadians(to);
        vx = -Math.sin(r) * fast;
        vz = Math.cos(r) * fast;
        vy = 2;
        beat();
    }

    /** Something has hit us harder than it could hold its line against. */
    void shoved(double x, double z) {
        vx += x * 5;
        vz += z * 5;
        kickX = x * 6;
        kickZ = z * 6;
    }

    private double kickX, kickZ;

    // ---- twenty times a second, because that is how we are moved

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void walk(TickEvent.PlayerTickEvent e) {
        if (!(e.player instanceof EntityPlayerSP) || !HoardWorld.is(e.player.worldObj) || !on) return;
        EntityPlayerSP p = (EntityPlayerSP) e.player;
        if (e.phase == TickEvent.Phase.END) {
            moved(p);
            return;
        }
        p.stepHeight = air ? .6f : 1.6f;
        p.fallDistance = 0;
        wasX = p.posX;
        wasY = p.posY;
        wasZ = p.posZ;
        wasYaw = yaw;
        // Under a bough or through a gate it ducks. Only where the roof goes on is there no room for it.
        lowFor = !air && low(mc.theWorld, p) ? lowFor + 1 : 0;
        if (lowFor > 14 || Fight.I.fallen()) {
            if (lowFor > 14) Glass.note("dragon." + Pup.I.age, "There is no room for it in here");
            lowFor = 0;
            off(true);
            return;
        }
        if (!air && p.ticksExisted % 10 == 0 && Pup.I.kin(p)) {
            Glass.note("dragon." + Pup.I.age, "It will not go nearer to one of its own kind");
            off(true);
            return;
        }
        boolean held = Hold.on() || !Keys.free();
        double go = held ? 0 : (Keys.down(mc.gameSettings.keyBindForward) ? 1 : 0) - (Keys.down(mc.gameSettings.keyBindBack) ? 1 : 0);
        if (Sunward.I.ends()) go = -1;
        boolean jump = !held && Keys.down(mc.gameSettings.keyBindJump), pressed = jump && !jumpWas;
        jumpWas = jump;
        if (!air) ground(p, go, pressed);
        else if (Pup.I.age > 3) flies(p, go, jump, pressed);
        else glides(p, jump, pressed);
        vx += kickX;
        vz += kickZ;
        kickX *= .8;
        kickZ *= .8;
        if (Sunward.there()) {
            if (p.posY < 70) vy = Math.max(vy, (70 - p.posY) * 1.5);
            // Not into the sun itself.
            double sx = p.posX - com.hoard.game.foe.Vesper.X, sy = p.posY - com.hoard.game.foe.Vesper.Y, sz = p.posZ - com.hoard.game.foe.Vesper.Z, sl = Math.max(1, Math.sqrt(sx * sx + sy * sy + sz * sz)), in = com.hoard.game.foe.Vesper.SUN + 7 - sl;
            if (in > 0) {
                vx += sx / sl * in * 6;
                vy += sy / sl * in * 6;
                vz += sz / sl * in * 6;
            }
            go(p);
            return;
        }
        // Near the edge of the country it will go along it and not over it, and the top of the sky pushes back.
        double outX = vx, outZ = vz;
        vx = MathHelper.clamp_double(vx, (EDGE - p.posX) * 1.2, (1024 - EDGE - p.posX) * 1.2);
        vz = MathHelper.clamp_double(vz, (EDGE - p.posZ) * 1.2, (1024 - EDGE - p.posZ) * 1.2);
        if (Math.abs(outX - vx) + Math.abs(outZ - vz) > 4) Hedges.edge();
        if (p.posY > HIGHEST) vy -= (p.posY - HIGHEST) * .4;
        go(p);
    }

    private void go(EntityPlayerSP p) {
        p.motionX = vx / 20;
        p.motionY = vy / 20;
        p.motionZ = vz / 20;
    }

    private void turn(float want, double rate) {
        float d = MathHelper.wrapAngleTo180_float(want - yaw);
        yaw = MathHelper.wrapAngleTo180_float(yaw + MathHelper.clamp_float(d * .22f, (float) -rate, (float) rate));
    }

    private void ground(EntityPlayerSP p, double go, boolean jump) {
        if (p.isInsideOfMaterial(net.minecraft.block.material.Material.water)) {
            // Too deep to walk in. It swims.
            air = true;
            flapped = false;
            vy = 3;
            return;
        }
        double top = Pup.I.age > 3 ? 15 : 13;
        if (go > 0) speed += Math.max(0, top - speed) > 0 ? (speed < 4 ? .55 : .34) : -.2;
        else if (go < 0) speed = speed > .5 ? speed - 1.1 : Math.max(-2.2, speed - .2);
        else speed -= Math.signum(speed) * Math.min(Math.abs(speed), .42);
        speed = Math.min(speed, top);
        turn(p.rotationYaw, 15 - 9 * Math.min(1, Math.abs(speed) / top));
        double r = Math.toRadians(yaw), nose = Pup.I.age > 3 ? 3.4 : 2;
        // Its neck is a good way ahead of us. Higher than any slope it can walk up, there is a wall.
        if (speed > 0 && Ways.solid(p.worldObj, p.posX - Math.sin(r) * nose, p.posY + nose + .6, p.posZ + Math.cos(r) * nose)) speed = Math.min(speed, 1.2);
        vx = -Math.sin(r) * speed;
        vz = Math.cos(r) * speed;
        vy = -9;
        if (jump) {
            air = true;
            spreads = flapped = false;
            vy = Pup.I.age > 3 ? 13 : 12;
            pitch = -20;
            if (Pup.I.age > 3) speed = Math.max(speed, 7);
            Pup.I.begin(Pup.I.age > 3 ? "takeoff" : "jump");
            Noises.near("jump", .8f, .7f);
            beat();
            Feel.kick(0, -1.2f, 0);
        }
    }

    private void beat() {
        Noises.near("hawthorn.wing", .5f, Pup.I.age > 3 ? 1.1f : 1.5f);
        beat = 1;
    }

    /** The third age: what goes up comes down, but it may take its time about it. */
    private void glides(EntityPlayerSP p, boolean jump, boolean pressed) {
        turn(p.rotationYaw, 5.5);
        if (pressed && !flapped && vy < 6) {
            // One good beat of them, each time it has left the ground.
            flapped = true;
            vy = 9;
            speed = Math.max(speed, 9);
            beat();
        }
        double down = Math.sin(Math.toRadians(MathHelper.clamp_float(p.rotationPitch, -20, 70)));
        if (jump) kept = 0;
        else if (kept > 0) kept -= .05f;
        if ((jump || kept > 0) && vy < 1) {
            if (!spreads) beat();
            spreads = true;
            double fall = -1.9 - 13 * Math.max(0, down) - Math.max(0, 9 - speed) * .4;
            vy += (fall - vy) * .16;
            speed += (13 + 17 * Math.max(0, down) - speed) * .035;
        } else {
            spreads = false;
            vy = Math.max(-34, vy - 1.35);
            speed *= .996;
        }
        if (p.isInWater()) {
            kept = 0;
            flapped = false;
            speed += ((!Hold.on() && Keys.free() && Keys.down(mc.gameSettings.keyBindForward) ? 5 : 0) - speed) * .1;
            vy = Math.max(vy, p.isInsideOfMaterial(net.minecraft.block.material.Material.water) ? 3 : -.4);
        }
        double r = Math.toRadians(yaw);
        vx = -Math.sin(r) * speed;
        vz = Math.cos(r) * speed;
        pitch = 0;
    }

    /** The fourth. */
    private void flies(EntityPlayerSP p, double go, boolean jump, boolean pressed) {
        double quick = Math.min(1, speed / 34);
        turn(p.rotationYaw, 6.2 - 2.6 * quick);
        double want = MathHelper.clamp_float(p.rotationPitch, -75, 86);
        pitch += MathHelper.clamp_double((want - pitch) * .16, -5 + 1.5 * quick, 5 - 1.5 * quick);
        double r = Math.toRadians(yaw), q = Math.toRadians(pitch);
        // Down is speed, up is the price of it, and the air wants its share of both.
        double gain = 17 * Math.sin(q) - .0125 * speed * speed;
        if (go > 0) gain += 5 + Math.max(0, 15 - speed) * 1.3;
        else if (go < 0) gain -= 13;
        if (go > 0 && Keys.down(Keys.SPRINT)) gain += 4;
        speed = Math.max(go < 0 ? 1.5 : 4, speed + gain / 20);
        // What it owes to the air it is not moving through. It sinks when it is slow, and when it turns hard.
        double sink = Math.max(0, 9 - speed) * (go > 0 ? .25 : .7) + Math.abs(MathHelper.wrapAngleTo180_float(p.rotationYaw - yaw)) * .02;
        lift += ((jump ? 7 : 0) - lift) * .12;
        if (pressed && beat < .4f) {
            lift = Math.max(lift, 6);
            beat();
        }
        double h = Math.cos(q) * speed, up = -Math.sin(q) * speed - sink + lift;
        vx += (-Math.sin(r) * h - vx) * .5;
        vz += (Math.cos(r) * h - vz) * .5;
        vy += (up - vy) * .5;
        // It swims no better than it has to.
        if (p.isInWater() && !Sunward.there()) vy = Math.max(vy, p.isInsideOfMaterial(net.minecraft.block.material.Material.water) ? 3 : -.4);
    }

    private double lift;

    /** What came of it. */
    private void moved(EntityPlayerSP p) {
        double gone = Math.sqrt(Pup.sq(p.posX - wasX, p.posZ - wasZ)) * 20, meant = Math.sqrt(vx * vx + vz * vz);
        if (p.isCollidedHorizontally && meant > 1) {
            if (air && meant > 18 && gone < meant * .5) {
                Feel.rattle(.5f);
                Feel.kick(0, 4, 3);
                Noises.near("hit.wood", 1, .7f);
            }
            speed = Math.min(speed, Math.max(gone * 1.05, speed * .82));
        }
        if (air && p.onGround && vy <= 0) {
            float hard = (float) MathHelper.clamp_double(-vy / 16, .15, 1.3);
            air = false;
            speed = Math.min(Math.sqrt(vx * vx + vz * vz), 16);
            lift = 0;
            if (hard > .3f) Pup.I.begin("land");
            Feel.kick(0, 2.4f * hard, 0);
            Feel.nudge(0, -.3f * hard, 0);
            Feel.rattle(.16f * hard);
            Noises.near("land", Math.min(1, .5f + hard * .5f), .7f);
            Dust.puff(p.posX, p.posY, p.posZ, 1.5 + 2 * hard, Dust.ground(p.posX, p.posY, p.posZ));
        } else if (!air && !p.onGround && p.posY - Ways.under(p.worldObj, p.posX, p.posY + .5, p.posZ, 3) > 1.7) {
            // Over an edge.
            air = true;
            vy = 0;
            spreads = flapped = false;
            pitch = 0;
        }
    }

    // ---- every frame

    void frame(Stage s, EntityPlayerSP p, float partial) {
        Pup d = Pup.I;
        float dt = d.dt;
        d.x = wasX + (p.posX - wasX) * partial;
        d.y = wasY + (p.posY - wasY) * partial;
        d.z = wasZ + (p.posZ - wasZ) * partial;
        d.yaw = wasYaw + MathHelper.wrapAngleTo180_float(yaw - wasYaw) * partial;
        d.vx = vx;
        d.vy = vy;
        d.vz = vz;
        beat = Math.max(0, beat - dt * 1.4f);
        if (told > 0) {
            told -= dt;
            Glass.hint(d.age == 3 ? "{key.jump} to jump, and hold it to glide" : "{key.jump} to take off. Look where you want to go. {key.hoard.dragon} to get down");
        }
        bite -= dt;
        trample -= dt;
        boolean attack = Keys.down(mc.gameSettings.keyBindAttack), use = Keys.down(mc.gameSettings.keyBindUseItem);
        if (attack && !attackWas && !d.busy()) {
            d.begin("bite");
            bite = .9f;
            bitten = false;
        }
        if (use && !useWas && Pup.ready() >= 1) d.breathe();
        if (d.after() && !Choices.knows("ride.bites")) {
            Glass.hint("{key.attack}  It bites    {key.use}  It breathes");
            if ((shown += dt) > 4) Choices.learned("ride.bites");
        }
        attackWas = attack;
        useWas = use;
        if (d.motion.act != null && d.motion.act.name.equals("bite") && d.motion.actTime > d.motion.act.strike && !bitten) {
            bitten = true;
            strike("bite", 3 + d.age, 60);
        }
        if (!air && speed > 8.5 && trample <= 0 && strike("trample", 2.4 + d.age * .3, 70)) {
            trample = .7f;
            Feel.rattle(.2f);
            speed *= .86;
        }
        air(s, dt);
    }

    private boolean bitten;
    private float shown;

    private boolean strike(String what, double reach, double wide) {
        boolean any = false;
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (!(e instanceof EntityFoe) || ((EntityFoe) e).ours() || ((EntityFoe) e).glimpse == null || ((EntityFoe) e).glimpse.now() == null || ((EntityFoe) e).glimpse.now().dying >= 0) continue;
            double dx = e.posX - Pup.I.x, dz = e.posZ - Pup.I.z, l = Math.sqrt(dx * dx + dz * dz);
            if (((EntityFoe) e).kind.way == com.hoard.rpg.Foe.Way.DRAGON) {
                // They are long, and it matters which bit of them.
                double[] j = Pup.I.mouth();
                EntityFoe.Touch q = Pup.I.looked((EntityFoe) e, j, 4.5);
                if (q == null || what.equals("trample")) continue;
                Pup.tell(what, (EntityFoe) e, q.part);
                for (int i = 0; i < 14; i++) Dust.mote("spark", q.x, q.y, q.z, Dust.off(7), Dust.off(7), Dust.off(7), .3, 0, 0xFFD36A, 1, 2.2, 6, .4, .6);
                Feel.stop(.05f);
                Feel.rattle(.3f);
                any = true;
                continue;
            }
            if (l > reach + e.width / 2 || Math.abs(e.posY - Pup.I.y) > 3 || Math.abs(MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - Pup.I.yaw)) > wide) continue;
            Pup.tell(what, (EntityFoe) e);
            any = true;
        }
        return any;
    }

    /** The air going past: the only thing up there that says how fast it is. */
    private void air(Stage s, float dt) {
        double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
        wind += (Math.max(0, v - 14) / 28 - wind) * Math.min(1, dt * 3);
        for (float n = dt * wind * 60; n > Dust.R.nextFloat(); n--) {
            double k = 14 + Dust.R.nextDouble() * 10;
            Dust.mote("dot", s.x + vx / v * k + Dust.off(9), s.y + vy / v * k + Dust.off(6), s.z + vz / v * k + Dust.off(9), 0, 0, 0, .05, 0, 0xFFFFFF, .55, .3, 0, 0, 1);
        }
    }

    /** How high over its feet our eyes may be here, between standing and this. */
    private double roof(double x, double feet, double z, double least, double most) {
        for (double h = least; h < most + .1; h += .25) if (Ways.solid(mc.theWorld, x, feet + h + .3, z)) return Math.max(least, h - .1);
        return most;
    }

    /** Our eyes, now that its body has been put where it is: over the saddle, with only some of the shaking. */
    void sit(Stage s, EntityPlayerSP p) {
        Pup d = Pup.I;
        float dt = d.dt;
        Model.Bone b = d.pose.model.get("saddle");
        float[] m = d.pose.at[b.index];
        double[] at = d.world(m[12], m[13], m[14]);
        double tx = at[0] - d.x, ty = at[1] - d.y + (d.age > 3 ? air ? 2.6 : 1.35 : .95), tz = at[2] - d.z;
        double e = 1 - Math.exp(-dt * 9);
        if (seated == 0) {
            eyeX = 0;
            eyeZ = 0;
            eyeY = p.getEyeHeight();
        }
        seated = Math.min(1, seated + dt * 2.6f);
        double turnE = 1 - Math.exp(-dt * 24);
        eyeX += (tx - eyeX) * (seated < 1 ? e : turnE);
        eyeZ += (tz - eyeZ) * (seated < 1 ? e : turnE);
        // Under rock we duck: in good time for what is just ahead, and in any case for what is over us now.
        double roof = roof(d.x + eyeX, d.y, d.z + eyeZ, p.getEyeHeight(), ty), ax = d.x + eyeX + vx * .22, az = d.z + eyeZ + vz * .22;
        // What begins at our feet there is not a roof but a hill.
        if (!Ways.solid(mc.theWorld, ax, d.y + 1, az) && !Ways.solid(mc.theWorld, ax, d.y + p.getEyeHeight() + .2, az)) roof = Math.min(roof, roof(ax, d.y, az, p.getEyeHeight(), ty));
        eyeY += (Math.min(ty, roof) - eyeY) * (roof < eyeY ? 1 - Math.exp(-dt * 16) : e);
        s.x = d.x + eyeX;
        s.z = d.z + eyeZ;
        eyeY = Math.min(eyeY, roof(s.x, d.y, s.z, p.getEyeHeight(), eyeY));
        s.y = d.y + eyeY;
        float bank = air ? MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(p.rotationYaw - yaw) * .4f, -15, 15) : MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(p.rotationYaw - yaw) * .08f, -4, 4);
        roll += (bank - roll) * (1 - (float) Math.exp(-dt * 5));
        s.roll += roll * Feel.shake;
        double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
        wide += ((float) MathHelper.clamp_double((v - 9) * .75, 0, 20) - wide) * (1 - (float) Math.exp(-dt * 3));
        s.fov += wide * Feel.shake;
        s.hands.clear();
    }
}
