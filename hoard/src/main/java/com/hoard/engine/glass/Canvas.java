package com.hoard.engine.glass;

/**
 * What everything on the glass is drawn on. A page never knows whether it is a window or a picture in memory, so every screen can be
 * looked at, and measured, without the game. Units are the pixels of the drawing, each several real ones across.
 */
public abstract class Canvas {
    public int wide, high;
    private float dx, dy, much = 1;
    private final float[] kept = new float[96];
    private int n;

    /** Part of a picture (u v, uw by vh pixels of it) stretched over a place, its colours times this one. */
    protected abstract void put(Pic p, float x, float y, float w, float h, int u, int v, int uw, int vh, int colour);

    /** Nothing outside this is drawn until {@link #unclip()}. In drawing pixels, shifted like anything else. */
    protected abstract void cut(float x, float y, float w, float h);

    public abstract void unclip();

    /** How many real pixels one of the drawing's is across. */
    public abstract float grain();

    public final void clip(float x, float y, float w, float h) {
        cut(x + dx, y + dy, w, h);
    }

    /** Everything after this is moved so far and only so solid, until {@link #pop()}. Lands on whole real pixels, so slow movement is smooth and nothing blurs. */
    public final Canvas push(float x, float y, float alpha) {
        kept[n++] = dx;
        kept[n++] = dy;
        kept[n++] = much;
        float g = grain();
        dx += Math.round(x * g) / g;
        dy += Math.round(y * g) / g;
        much *= Math.max(0, Math.min(1, alpha));
        return this;
    }

    public final void pop() {
        much = kept[--n];
        dy = kept[--n];
        dx = kept[--n];
    }

    public final void part(Pic p, float x, float y, float w, float h, int u, int v, int uw, int vh, int colour) {
        if (much < 1) colour = Inks.alpha(colour, much);
        if (colour >>> 24 == 0 || w <= 0 || h <= 0) return;
        put(p, x + dx, y + dy, w, h, u, v, uw, vh, colour);
    }

    public final void pic(Pic p, float x, float y) {
        part(p, x, y, p.w, p.h, 0, 0, p.w, p.h, -1);
    }

    public final void pic(Pic p, float x, float y, int colour) {
        part(p, x, y, p.w, p.h, 0, 0, p.w, p.h, colour);
    }

    public final void big(Pic p, float x, float y, float times, int colour) {
        part(p, x, y, p.w * times, p.h * times, 0, 0, p.w, p.h, colour);
    }

    public final void fill(float x, float y, float w, float h, int colour) {
        part(Pic.DOT, x, y, w, h, 0, 0, 1, 1, colour);
    }

    /** The picture again and again over a place. */
    public final void tile(Pic p, int x, int y, int w, int h, int colour) {
        for (int j = 0; j < h; j += p.h) for (int i = 0; i < w; i += p.w) {
            int a = Math.min(p.w, w - i), b = Math.min(p.h, h - j);
            part(p, x + i, y + j, a, b, 0, 0, a, b, colour);
        }
    }

    /** A picture whose corners stay as they are, whose edges repeat and whose middle is filled: e pixels in from each side. */
    public final void frame(Pic p, int x, int y, int w, int h, int e, int colour) {
        int mw = p.w - 2 * e, mh = p.h - 2 * e;
        for (int j = e; j < h - e; j += mh) {
            int b = Math.min(mh, h - e - j);
            for (int i = e; i < w - e; i += mw) {
                int a = Math.min(mw, w - e - i);
                part(p, x + i, y + j, a, b, e, e, a, b, colour);
            }
            part(p, x, y + j, e, b, 0, e, e, b, colour);
            part(p, x + w - e, y + j, e, b, p.w - e, e, e, b, colour);
        }
        for (int i = e; i < w - e; i += mw) {
            int a = Math.min(mw, w - e - i);
            part(p, x + i, y, a, e, e, 0, a, e, colour);
            part(p, x + i, y + h - e, a, e, e, p.h - e, a, e, colour);
        }
        part(p, x, y, e, e, 0, 0, e, e, colour);
        part(p, x + w - e, y, e, e, p.w - e, 0, e, e, colour);
        part(p, x, y + h - e, e, e, 0, p.h - e, e, e, colour);
        part(p, x + w - e, y + h - e, e, e, p.w - e, p.h - e, e, e, colour);
    }
}
