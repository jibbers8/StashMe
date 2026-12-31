package com.hoard.engine.gl;

import org.lwjgl.opengl.GL11;

/** The pictures the rich look is made of on its way to the screen. Made again whenever the window or what is asked of them changes. */
final class Picture {
    final int width, height, samples;
    /** What is drawn into, and a copy of it that can be read while drawing goes on. */
    final Target drawn, kept;
    /** The land the other way up. */
    final Target mirror;
    final Target[] mist;
    /** Each half as big as the last. */
    final Target[] glow;
    /** The finished picture, when there is still something to be done to it. */
    final Target last;

    Picture(int width, int height, Quality q) {
        this.width = width;
        this.height = height;
        int s = q.smooth < 2 || !Target.canSamples() ? 0 : Math.min(q.smooth, Target.mostSamples());
        Target d = null;
        while (s > 1 && d == null)
            try {
                d = new Target(width, height, Target.Colour.HALVES, true, s);
            } catch (IllegalStateException e) {
                s /= 2;
            }
        samples = d == null ? 0 : s;
        drawn = d == null ? new Target(width, height, Target.Colour.HALVES, true) : d;
        kept = new Target(width, height, Target.Colour.HALVES, true);
        mirror = q.water > 0 ? new Target(width / 2, height / 2, Target.Colour.HALVES, true) : null;
        mist = q.mist ? new Target[]{new Target(width / 4, height / 4, Target.Colour.HALVES, false), new Target(width / 4, height / 4, Target.Colour.HALVES, false)} : null;
        glow = new Target[q.bloom ? 6 : 0];
        for (int i = 0; i < glow.length; i++) glow[i] = new Target(width >> i + 1, height >> i + 1, Target.Colour.HALVES, false);
        last = q.smooth == 1 || q.smooth > 1 && samples == 0 ? new Target(width, height, Target.Colour.BYTES, false) : null;
    }

    void close() {
        for (Target t : new Target[]{drawn, kept, mirror, last}) if (t != null) t.close();
        for (Target t : glow) t.close();
        if (mist != null) for (Target t : mist) t.close();
    }

    /** One triangle over the whole picture. */
    static void sheet() {
        GL11.glBegin(GL11.GL_TRIANGLES);
        GL11.glVertex2f(-1, -1);
        GL11.glVertex2f(3, -1);
        GL11.glVertex2f(-1, 3);
        GL11.glEnd();
    }
}
