package com.riftfall.client.weapon;

import net.minecraft.client.renderer.GlStateManager;

/**
 * Where a weapon is held and which way it points. x is right, y up and z back, measured from the eye. az turns the head of
 * the weapon to the right, el raises it (90 is straight up), and tw rolls the edge about the haft: with the weapon level,
 * 0 faces the edge down, 90 left and -90 right. turn swings the whole wielder about their own middle. The same pose serves the hands on screen and the arms of the body.
 */
final class Pose {
    static final int SIZE = 7;
    private static final float DEG = (float) Math.PI / 180;

    /** x, y, z, az, el, tw, turn. */
    final float[] v = new float[SIZE];

    Pose set(Pose p) {
        System.arraycopy(p.v, 0, v, 0, SIZE);
        return this;
    }

    Pose blend(Pose a, Pose b, float t) {
        for (int i = 0; i < SIZE; i++) v[i] = a.v[i] + (b.v[i] - a.v[i]) * t;
        return this;
    }

    /** Whole turns are dropped, so a blow that went all the way round does not unwind itself afterwards. */
    void unwind(Pose towards) {
        for (int i = 3; i < SIZE; i++) v[i] -= 360 * Math.round((v[i] - towards.v[i]) / 360);
    }

    /** Turns the drawing space to match, with the haft along +y and the edge towards -z. */
    void rotate() {
        GlStateManager.rotate(-v[3], 0, 1, 0);
        GlStateManager.rotate(v[4] - 90, 1, 0, 0);
        GlStateManager.rotate(v[5], 0, 1, 0);
    }

    /** A point on the weapon, y along the haft from the grip and z behind the edge, relative to the grip. */
    void point(float y, float z, float[] out) {
        float w = v[5] * DEG, t = (v[4] - 90) * DEG, p = -v[3] * DEG;
        float x = z * sin(w), zz = z * cos(w);
        float yy = y * cos(t) - zz * sin(t), z2 = y * sin(t) + zz * cos(t);
        out[0] = x * cos(p) + z2 * sin(p);
        out[1] = yy;
        out[2] = -x * sin(p) + z2 * cos(p);
    }

    /** The other hand's version of the same thing. */
    void mirror() {
        v[0] = -v[0];
        v[3] = -v[3];
        v[5] = -v[5];
    }

    static float sin(float a) {
        return (float) Math.sin(a);
    }

    static float cos(float a) {
        return (float) Math.cos(a);
    }
}
