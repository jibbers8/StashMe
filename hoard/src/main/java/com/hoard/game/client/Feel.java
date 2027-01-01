package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.fight.Pace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.Timer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** What a fight does to our own eyes and to time itself. Nothing here decides anything; it is told, and it gives way like something on springs. */
public final class Feel {
    /** How much of each we want, 0 to 1. The options menu sets them. */
    public static float shake = 1, slow = 1, bob = 1, flash = 1;
    /** Set while filming: every frame is exactly this many seconds long, however long it took to draw. */
    public static float fixed;

    /** Seconds this frame took by our watch, and by the game's, which is less when time is slow. */
    static float real, dt;
    /** How far between two ticks this frame is. */
    static float partial;
    private static long last;
    private static double clock;

    // Time.
    private static float stopFor, slowTo = 1, slowFor, slowEase, speed = 1;

    // The view on springs: turned, dipped, leant, and moved.
    private static final float[] AT = new float[6], GOING = new float[6];
    private static final int YAW = 0, PITCH = 1, ROLL = 2, SIDE = 3, UP = 4, BACK = 5;
    private static float trauma, seed;
    static float punch, grey, greyTo, hurt, hurtX, hurtY, dark, darkTo, bars, barsTo, wide;
    private static float flashRed, flashGreen, flashBlue, flashNow, flashFade;

    // Walking.
    static float stride, pace, lag;
    private static double lastY = Double.NaN;
    private static float turnX, turnY, lastYaw, lastPitch;
    /** How far the hands trail behind our turning, -1 to 1 across and up. */
    static float trailX, trailY;

    private Feel() {
    }

    /** Seconds of the game's time since we came in. */
    public static float now() {
        return (float) clock;
    }

    static void clear() {
        java.util.Arrays.fill(AT, 0);
        java.util.Arrays.fill(GOING, 0);
        stopFor = slowFor = trauma = punch = grey = greyTo = hurt = hurtX = hurtY = dark = darkTo = bars = barsTo = flashNow = lag = 0;
        lastY = Double.NaN;
        speed = slowTo = 1;
    }

    // ---- told

    /** Everything holds its breath for so many seconds. */
    static void stop(float seconds) {
        stopFor = Math.max(stopFor, seconds * (.35f + .65f * slow));
    }

    /** Time runs at this much for so long, then finds its way back over the last bit. */
    static void slow(float to, float seconds, float ease) {
        slowTo = to;
        slowFor = seconds;
        slowEase = ease;
    }

    /** A shove to the view, in degrees at its furthest or so: it goes, and comes back. */
    static void kick(float yaw, float pitch, float roll) {
        GOING[YAW] += yaw * 34 * shake;
        GOING[PITCH] += pitch * 34 * shake;
        GOING[ROLL] += roll * 34 * shake;
    }

    /** The same in blocks. */
    static void nudge(float side, float up, float back) {
        GOING[SIDE] += side * 34 * shake;
        GOING[UP] += up * 34 * shake;
        GOING[BACK] += back * 34 * shake;
    }

    /** The ground shakes: 0 to 1. */
    static void rattle(float much) {
        trauma = Math.min(1, Math.max(trauma, much) + much * .25f);
    }

    static void flash(float r, float g, float b, float much, float seconds) {
        // A weak one in the same moment does not put out a strong one.
        if (Math.min(.8f, much) * flash < flashNow) return;
        flashRed = r;
        flashGreen = g;
        flashBlue = b;
        flashNow = Math.min(.8f, much) * flash;
        flashFade = seconds;
    }

    // ---- every frame

    /** Before anything else happens. */
    static void begin() {
        Minecraft mc = Minecraft.getMinecraft();
        long t = System.nanoTime();
        real = fixed > 0 ? fixed : Math.min(.1f, (t - last) / 1e9f);
        last = t;
        if (mc.isGamePaused()) real = 0;
        // With friends about time is not ours to slow. A blow still stops, but only in our own picture and never for long.
        boolean alone = !Friends.about();
        if (!alone) {
            slowFor = 0;
            stopFor = Math.min(stopFor, .1f);
        }
        float to = 1;
        if (slowFor > 0) {
            to = slowFor > slowEase ? slowTo : slowTo + (1 - slowTo) * (1 - slowFor / slowEase);
            slowFor -= real;
        }
        to = 1 - (1 - to) * slow;
        speed += (to - speed) * Math.min(1, real * (to < speed ? 40 : 14));
        if (Math.abs(to - speed) < .01f) speed = to;
        float now = speed;
        if (stopFor > 0) {
            stopFor -= real;
            now = .04f;
        }
        timer().timerSpeed = alone ? now : 1;
        partial = timer().renderPartialTicks;
        Pace.led = fixed > 0;
        Pace.speed = alone ? now : 1;
        dt = real * now;
        clock += dt;
    }

    private static Timer timer() {
        return ReflectionHelper.getPrivateValue(Minecraft.class, Minecraft.getMinecraft(), "timer", "field_71428_T");
    }

    /** Time as usual, for menus and for leaving. */
    static void release() {
        stopFor = slowFor = 0;
        speed = Pace.speed = 1;
        timer().timerSpeed = 1;
    }

    static void walk(Stage s, EntityPlayerSP p) {
        // Up a step in one go, but the eyes follow at their own speed.
        double y = s.y;
        if (!Double.isNaN(lastY) && p.onGround) {
            double d = y - lastY;
            if (d > real * 3.5 && d < 1.3) lag += (float) (d - real * 3.5);
        }
        lastY = y;
        lag = Math.min(1.2f, lag * (float) Math.exp(-real * 11));
        s.y -= lag;

        double vx = p.posX - p.lastTickPosX, vz = p.posZ - p.lastTickPosZ;
        float v = (float) Math.sqrt(vx * vx + vz * vz) * 20;
        float to = p.onGround && !Fight.I.sliding() ? Math.min(1, v / 5.6f) : 0;
        pace += (to - pace) * Math.min(1, dt * 9);
        float was = stride;
        // Both feet, left and right, for every so many blocks.
        if (p.onGround) stride += dt * v / 4.1f;
        if (p.onGround && v > 1 && (int) (was * 2) != (int) (stride * 2)) Fight.I.footfall(p, v);

        float dy = net.minecraft.util.MathHelper.wrapAngleTo180_float(s.yaw - lastYaw), dp = s.pitch - lastPitch;
        lastYaw = s.yaw;
        lastPitch = s.pitch;
        if (Math.abs(dy) > 60) dy = 0;
        if (real > 0) {
            turnX += (dy / real - turnX) * Math.min(1, real * 16);
            turnY += (dp / real - turnY) * Math.min(1, real * 16);
        }
        float tx = Math.max(-1, Math.min(1, -turnX / 420)), ty = Math.max(-1, Math.min(1, turnY / 420));
        trailX += (tx - trailX) * Math.min(1, real * 13);
        trailY += (ty - trailY) * Math.min(1, real * 13);
    }

    /** Moves the view. After everybody has read where we really look. */
    static void view(Stage s) {
        int n = Math.max(1, (int) Math.ceil(real / .008f));
        float step = real / n;
        for (; n > 0; n--)
            for (int i = 0; i < 6; i++) {
                GOING[i] += (-430 * AT[i] - 30 * GOING[i]) * step;
                AT[i] += GOING[i] * step;
            }
        trauma = Math.max(0, trauma - real * 1.9f);
        seed += real * 23;
        float t = trauma * trauma * shake;
        double w = stride * Math.PI * 2;
        float b = pace * bob;
        s.yaw += AT[YAW] + t * 3.2f * wander(1) + (float) Math.sin(w) * .16f * b;
        s.pitch += AT[PITCH] + t * 3f * wander(2) + (float) Math.abs(Math.sin(w)) * .3f * b;
        s.roll += AT[ROLL] + t * 4f * wander(3) + (float) Math.sin(w) * .22f * b;
        double yaw = Math.toRadians(s.yaw), side = AT[SIDE] + t * .06 * wander(4);
        s.x += -Math.cos(yaw) * side + Math.sin(yaw) * AT[BACK];
        s.z += -Math.sin(yaw) * side - Math.cos(yaw) * AT[BACK];
        s.y += AT[UP] + t * .07 * wander(5) - Math.abs(Math.sin(w)) * .045f * b;
        s.fov += wide * shake;
        // The world leans in when we run.
        float run = Fight.I.run * Fight.I.run * (3 - 2 * Fight.I.run);
        s.fov += 7 * run * shake;
        wide *= (float) Math.exp(-real * 9);

        punch = Math.max(0, punch - real * 5.5f);
        hurt = Math.max(0, hurt - real * 1.15f);
        grey += (greyTo - grey) * Math.min(1, real * 7);
        dark += (darkTo - dark) * Math.min(1, real * 3.2f);
        bars += (barsTo - bars) * Math.min(1, real * 11);
        if (flashNow > 0) flashNow = Math.max(0, flashNow - real / Math.max(.02f, flashFade) * .5f);
        s.punch = Math.max(s.punch, punch * shake);
        s.hurt = Math.max(s.hurt, Math.min(1, hurt) * (.3f + .7f * flash));
        s.hurtX = hurtX;
        s.hurtY = hurtY;
        s.grey = Math.max(s.grey, grey);
        s.dark = Math.max(s.dark, dark);
        s.bars = Math.max(s.bars, bars);
        if (flashNow > s.flash) {
            s.flashRed = flashRed;
            s.flashGreen = flashGreen;
            s.flashBlue = flashBlue;
            s.flash = flashNow;
        }
    }

    /** -1 to 1, smooth, different for each. */
    private static float wander(int which) {
        return (float) (Math.sin(seed * (1 + which * .13) + which * 7) * .6 + Math.sin(seed * (2.3 + which * .21) + which * 3) * .4);
    }
}
