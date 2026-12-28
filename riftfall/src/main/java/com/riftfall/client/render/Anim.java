package com.riftfall.client.render;

import com.riftfall.entity.EntityRiftMob;

import net.minecraft.util.MathHelper;

import java.util.Map;
import java.util.WeakHashMap;

/** Turns what the server says an enemy is doing into smooth numbers its body can follow. One per visible mob. */
public final class Anim {
    /** Bosses are slow to recover, which is the opening to hit them. */
    private static final float STRIKE_TICKS = 11, BOSS_STRIKE_TICKS = 22, LONG_AGO = 1000;
    private static final Map<EntityRiftMob, Anim> ALL = new WeakHashMap<EntityRiftMob, Anim>();

    /** 0 at rest, 1 fully wound up. */
    public float windup;
    /** The attack under way, or the last one. */
    public int move;
    /** Ticks into it, and since it landed. */
    float windAge, strikeAge = LONG_AGO;
    /** Runs with the clock, but stands still in ice. */
    float time;
    /** Blocks covered, how fast (0 to 1 at a walk), and the turn a rolling thing has reached. */
    float dist, go, roll;
    /** Smoothed states, 0 to 1, with ticks since each began. */
    float rush, rushAge, down, downAge, aloftAge = -1, stun;
    /** 0 to 1 while coming in, then 1. 0 while alive, then to 1. A flinch, 1 at the blow. */
    float arrive = 1, dead, hurt;
    /** How fast it is turning, -1 to 1, and a spring that is knocked by every start, stop and blow, for whatever hangs loose. */
    float turn, jolt;
    /** 0 while it is in one piece, to 1 once it has lost half its health. */
    float shed;
    boolean winding, burst;
    /** How many ticks the attack under way was given. */
    int long_;
    private float strike, last = -1, speed, windTicks = 1;
    private double px, pz;
    private float lastYaw, joltSpeed, lastSpeed;
    private boolean was, rushed, downed;

    private Anim() {}

    public static Anim of(EntityRiftMob e) {
        Anim a = ALL.get(e);
        if (a == null) ALL.put(e, a = new Anim());
        return a;
    }

    public static void clear() {
        ALL.clear();
    }

    /** Start the blow. */
    public void strike() {
        strike = 1;
        strikeAge = 0;
    }

    void update(EntityRiftMob e, float partial) {
        float now = e.ticksExisted + partial, dt = last < 0 ? 0 : Math.max(0, Math.min(5, now - last));
        boolean first = last < 0, boss = e.kind.boss(), frozen = e.flag(EntityRiftMob.F_FROZEN), held = frozen || e.flag(EntityRiftMob.F_STUNNED);
        last = now;
        if (!frozen) time += dt;
        if (first) time = (e.getEntityId() * 37 & 255) + now;

        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
        float step = first ? 0 : MathHelper.sqrt_double((x - px) * (x - px) + (z - pz) * (z - pz));
        px = x;
        pz = z;
        // Anything longer is a jump from one place to another, not a stride.
        if (step > 3 || held && !e.flag(EntityRiftMob.F_RUSH)) step = 0;
        dist += step / Math.max(.2f, e.sizeMul);
        if (dt > 0) speed += (step / dt - speed) * Math.min(1, dt * .35f);
        go = Math.min(1, speed / .13f);
        if (go > .2f) roll += step * 2.5f;
        else if (dt > 0) {
            // Settles the right way up.
            float whole = (float) (Math.PI * 2);
            roll += (Math.round(roll / whole) * whole - roll) * Math.min(1, dt * .3f);
        }

        float yaw = e.prevRenderYawOffset + MathHelper.wrapAngleTo180_float(e.renderYawOffset - e.prevRenderYawOffset) * partial;
        if (dt > 0 && !first) turn += (Math.max(-1, Math.min(1, MathHelper.wrapAngleTo180_float(yaw - lastYaw) / dt / 9)) - turn) * Math.min(1, dt * .3f);
        lastYaw = yaw;
        joltSpeed += (speed - lastSpeed) * 2.6f + (e.hurtTime > 8 ? .05f * dt : 0);
        lastSpeed = speed;
        for (float left = frozen ? 0 : dt; left > 0; left -= .5f) {
            float k = Math.min(.5f, left);
            joltSpeed -= (jolt * .16f + joltSpeed * .16f) * k;
            jolt += joltSpeed * k;
        }
        boolean half = e.getHealth() < e.getMaxHealth() * .5f;
        shed = first ? half ? 1 : 0 : half ? Math.min(1, shed + dt / 16) : Math.max(0, shed - dt / 16);

        winding = e.flag(EntityRiftMob.F_WINDUP);
        if (winding && !was) {
            windAge = 0;
            windTicks = long_ = e.windupTicks();
        } else windAge += dt;
        if (winding) move = e.move();
        // Bosses strike when their markings land instead, see WorldFx.
        if (was && !winding && !held && !boss) strike();
        else strikeAge += dt;
        was = winding;
        if (boss) windup += ((winding ? 1 : 0) - windup) * Math.min(1, dt * (winding ? .2f : .45f));
        else if (winding) windup = Math.max(windup * .8f, ease(Math.min(1, windAge / Math.max(1, windTicks - 2))));
        else windup = Math.max(0, windup - dt * .34f);
        strike = Math.max(0, strike - dt / (boss ? BOSS_STRIKE_TICKS : STRIKE_TICKS));

        boolean r = e.flag(EntityRiftMob.F_RUSH), d = e.flag(EntityRiftMob.F_DOWN);
        rushAge = r && !rushed ? 0 : rushAge + dt;
        downAge = d && !downed ? 0 : downAge + dt;
        rushed = r;
        downed = d;
        rush += ((r ? 1 : 0) - rush) * Math.min(1, dt * .45f);
        down += ((d ? 1 : 0) - down) * Math.min(1, dt * .28f);
        if (e.flag(EntityRiftMob.F_ALOFT)) aloftAge = Math.max(0, aloftAge) + dt;
        else aloftAge = -1;
        stun += ((e.flag(EntityRiftMob.F_STUNNED) ? 1 : 0) - stun) * Math.min(1, dt * .4f);
        hurt = e.hurtTime > 0 ? Math.max(0, Math.min(1, (e.hurtTime - partial) / 10f)) : 0;
        arrive = e.arriving <= 0 ? 1 : Math.max(0, Math.min(1, 1 - (e.arriving - partial) / Math.max(1f, e.kind.arrive)));
        if (e.getHealth() <= 0) {
            if (dead == 0) burst = was || windup > .75f;
            dead = Math.max(.001f, Math.min(1, (e.deathTime + partial) / e.deathTicks()));
        }
    }

    static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** 0 at rest, rising quickly to 1 and settling back. */
    public float blow(float vanillaSwing) {
        return Math.max(blow(), (float) Math.sin(vanillaSwing * Math.PI));
    }

    float blow() {
        float t = 1 - strike;
        return strike <= 0 ? 0 : t < .2f ? t / .2f : 1 - (t - .2f) / .8f;
    }

    /** Blend of the resting, raised and struck values of one joint. */
    static float pose(float idle, float raised, float struck, float windup, float blow) {
        float v = idle + (raised - idle) * windup;
        return v + (struck - v) * blow;
    }
}
