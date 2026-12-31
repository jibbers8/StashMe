package com.hoard.engine.cast;

/** Curves from 0 to 1, and small things that move by themselves. */
public final class Ease {
    private Ease() {
    }

    public static float clamp(float k) {
        return k < 0 ? 0 : k > 1 ? 1 : k;
    }

    /** Slow, quick, slow. */
    public static float soft(float k) {
        k = clamp(k);
        return k * k * (3 - 2 * k);
    }

    /** Off at once, then slowing. */
    public static float out(float k) {
        k = 1 - clamp(k);
        return 1 - k * k * k;
    }

    /** Slow to start, quickest at the end: things that fall or are thrown. */
    public static float in(float k) {
        k = clamp(k);
        return k * k * k;
    }

    /** Goes a little past and comes back. */
    public static float past(float k) {
        k = clamp(k) - 1;
        return 1 + 2.7f * k * k * k + 1.7f * k * k;
    }

    /** 0 below a, 1 above b, soft between. */
    public static float over(float x, float a, float b) {
        return soft((x - a) / (b - a));
    }

    public static float mix(float a, float b, float k) {
        return a + (b - a) * k;
    }

    /** A slow wander between -1 and 1 that never repeats in a way one would notice. */
    public static float drift(float time, int seed) {
        float a = seed * .73f % 100;
        return (float) (Math.sin(time * .9 + a) * .5 + Math.sin(time * 1.47 + a * 2.3) * .32 + Math.sin(time * 2.31 + a * 1.7) * .18);
    }

    /** What eyes and heads do: holds still, then goes quickly somewhere else. every: about how many seconds between. From -1 to 1. */
    public static float glance(float time, int seed, float every) {
        float t = time / every + (seed * 37 & 1023) / 64f;
        int n = (int) Math.floor(t);
        float now = noise(n, seed), before = noise(n - 1, seed);
        return mix(before, now, soft((t - n) * every / .22f));
    }

    /** Once in a while, for so long: 0 to 1 as it happens, or -1 when it is not happening. */
    public static float sometimes(float time, int seed, float every, float lasts) {
        float t = time + (seed * 53 & 1023) / 1024f * every;
        int n = (int) Math.floor(t / every);
        float start = (noise(n, seed + 9) * .5f + .5f) * (every - lasts), in = t - n * every - start;
        return in < 0 || in > lasts ? -1 : in / lasts;
    }

    /** -1 to 1, always the same for the same two numbers. */
    public static float noise(int n, int seed) {
        int h = n * 374761393 + seed * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 32767.5f - 1;
    }
}
