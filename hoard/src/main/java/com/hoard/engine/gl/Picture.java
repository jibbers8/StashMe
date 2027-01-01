package com.hoard.engine.gl;

import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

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
                d = make(width, height, Target.Colour.HALVES, true, s);
            } catch (IllegalStateException e) {
                s /= 2;
            }
        samples = d == null ? 0 : s;
        drawn = d == null ? make(width, height, Target.Colour.HALVES, true, 0) : d;
        kept = make(width, height, Target.Colour.HALVES, true, 0);
        mirror = q.water > 0 ? make(width / 2, height / 2, Target.Colour.HALVES, true, 0) : null;
        mist = q.mist ? new Target[]{make(width / 4, height / 4, Target.Colour.HALVES, false, 0), make(width / 4, height / 4, Target.Colour.HALVES, false, 0)} : null;
        glow = new Target[q.bloom ? 6 : 0];
        for (int i = 0; i < glow.length; i++) glow[i] = make(width >> i + 1, height >> i + 1, Target.Colour.HALVES, false, 0);
        last = q.smooth == 1 || q.smooth > 1 && samples == 0 ? make(width, height, Target.Colour.BYTES, false, 0) : null;
    }

    private final List<Target> made = new ArrayList<Target>();

    /** If there is no room for one of them, the others go too. */
    private Target make(int width, int height, Target.Colour kind, boolean deep, int samples) {
        try {
            Target t = samples > 0 ? new Target(width, height, kind, deep, samples) : new Target(width, height, kind, deep);
            made.add(t);
            return t;
        } catch (IllegalStateException e) {
            close();
            throw e;
        }
    }

    void close() {
        for (Target t : made) t.close();
        made.clear();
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
