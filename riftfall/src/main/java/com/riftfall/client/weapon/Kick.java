package com.riftfall.client.weapon;

import com.riftfall.client.Feel;
import com.riftfall.core.Blow;

import net.minecraft.client.Minecraft;

/** A small shove of the camera when something heavy lands. A blow never moves it more than about a degree and a half, a disaster two, and it is over in a blink. */
public final class Kick {
    private static final float LIMIT = 1.5f, ONCE = 2.2f;
    private static float pitch, roll, lastPitch, lastRoll, side = 1;

    private Kick() {}

    static void add(float p, float r) {
        pitch = shove(pitch, p, LIMIT);
        roll = shove(roll, r, LIMIT);
    }

    /** For things that happen once, and are allowed to be bigger than any blow. */
    public static void jolt(float p, float r) {
        pitch = shove(pitch, p, ONCE);
        roll = shove(roll, r, ONCE);
    }

    /** Never past the limit, but whatever is already past it stays where it is. */
    private static float shove(float now, float by, float limit) {
        float most = Math.max(limit, Math.abs(now));
        return Math.max(-most, Math.min(most, now + by));
    }

    /** Something heavy at a place, felt less the further off it is. */
    static void at(double x, double y, double z, float degrees, float reach) {
        net.minecraft.entity.Entity p = Minecraft.getMinecraft().thePlayer;
        if (p == null || reach <= 0) return;
        double dx = x - p.posX, dy = y - p.posY, dz = z - p.posZ;
        float f = 1 - (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / reach;
        if (f <= 0) return;
        side = -side;
        jolt(degrees * f, degrees * f * .35f * side);
    }

    /** The weight of the swing itself, felt whether or not it hits. */
    static void blow(Blow b) {
        if (b == null) return;
        if (b.form == Blow.Form.SLAM) add(1.3f * b.weight, 0);
        else if (b.weight > .3f) add(.15f * b.weight, (side = -side) * .7f * b.weight);
    }

    static void hit(float weight) {
        add(.9f * weight, .55f * weight * side);
    }

    static void tick() {
        lastPitch = pitch;
        lastRoll = roll;
        pitch *= .55f;
        roll *= .55f;
    }

    static float pitch(float partial) {
        return (lastPitch + (pitch - lastPitch) * partial) * Feel.shake;
    }

    static float roll(float partial) {
        return (lastRoll + (roll - lastRoll) * partial) * Feel.shake;
    }
}
