package com.riftfall.client.render;

import com.riftfall.entity.EntityRiftMob;

import java.util.Map;
import java.util.WeakHashMap;

/** Smooths the server's on/off windup flag into poses. One per visible mob. */
public final class Anim {
    /** Bosses are slow to recover, which is the opening to hit them. */
    private static final float STRIKE_TICKS = 11, BOSS_STRIKE_TICKS = 22;
    private static final Map<EntityRiftMob, Anim> ALL = new WeakHashMap<EntityRiftMob, Anim>();

    /** 0 at rest, 1 fully wound up. */
    public float windup;
    private float strike;
    private float last = -1;
    private boolean was;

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
    }

    void update(EntityRiftMob e, float partial) {
        float now = e.ticksExisted + partial, dt = last < 0 ? 0 : Math.max(0, Math.min(5, now - last));
        last = now;
        boolean winding = e.flag(EntityRiftMob.F_WINDUP);
        // Bosses strike when their markings land instead, see WorldFx.
        if (was && !winding && !e.kind.boss()) strike = 1;
        was = winding;
        windup += ((winding ? 1 : 0) - windup) * Math.min(1, dt * (winding ? .2f : .45f));
        strike = Math.max(0, strike - dt / (e.kind.boss() ? BOSS_STRIKE_TICKS : STRIKE_TICKS));
    }

    /** 0 at rest, rising quickly to 1 and settling back. */
    public float blow(float vanillaSwing) {
        float t = 1 - strike;
        float mine = strike <= 0 ? 0 : t < .2f ? t / .2f : 1 - (t - .2f) / .8f;
        return Math.max(mine, (float) Math.sin(vanillaSwing * Math.PI));
    }

    /** Blend of the resting, raised and struck values of one joint. */
    static float pose(float idle, float raised, float struck, float windup, float blow) {
        float v = idle + (raised - idle) * windup;
        return v + (struck - v) * blow;
    }
}
