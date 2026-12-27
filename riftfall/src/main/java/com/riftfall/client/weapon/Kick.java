package com.riftfall.client.weapon;

import com.riftfall.core.Blow;

/** A small shove of the camera when something heavy lands. Never more than about a degree and a half, and over in a blink. */
final class Kick {
    private static final float LIMIT = 1.5f;
    private static float pitch, roll, lastPitch, lastRoll, side = 1;

    private Kick() {}

    static void add(float p, float r) {
        pitch = Math.max(-LIMIT, Math.min(LIMIT, pitch + p));
        roll = Math.max(-LIMIT, Math.min(LIMIT, roll + r));
    }

    /** The weight of the swing itself, felt whether or not it hits. */
    static void blow(Blow b) {
        if (b == null) return;
        if (b.form == Blow.Form.SLAM) add(1.3f * b.weight, 0);
        else if (b.weight > .3f) add(.15f * b.weight, (side = -side) * .45f * b.weight);
    }

    static void hit(float weight) {
        add(.5f * weight, .5f * weight * side);
    }

    static void tick() {
        lastPitch = pitch;
        lastRoll = roll;
        pitch *= .55f;
        roll *= .55f;
    }

    static float pitch(float partial) {
        return lastPitch + (pitch - lastPitch) * partial;
    }

    static float roll(float partial) {
        return lastRoll + (roll - lastRoll) * partial;
    }
}
