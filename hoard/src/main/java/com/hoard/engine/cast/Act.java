package com.hoard.engine.cast;

/** One thing somebody can do: a bite, a swing, a roar. In seconds from its start. */
public final class Act {
    public final String name;
    /** It is drawing back until here, and whoever is watching can see what is coming. */
    public final float strike;
    /** From strike until here, it hurts. */
    public final float spent;
    /** Then it is recovering, open, until here. */
    public final float end;
    /** How far it reaches in blocks from the middle of the body, and how wide, in degrees. */
    public final float reach, wide;

    public Act(String name, double strike, double spent, double end, double reach, double wide) {
        this.name = name;
        this.strike = (float) strike;
        this.spent = (float) spent;
        this.end = (float) end;
        this.reach = (float) reach;
        this.wide = (float) wide;
    }

    private float from, until, blocks, high;

    /** The body goes this far forward (less than 0: back) between these two moments. Whoever moves it must use {@link #moved}, or its feet will slide. */
    public Act going(double from, double until, double blocks) {
        return leaping(from, until, blocks, 0);
    }

    /** The same through the air, so many blocks high at the top. The pose shows the height; only the way forward is for whoever moves it. */
    public Act leaping(double from, double until, double blocks, double high) {
        this.from = (float) from;
        this.until = (float) until;
        this.blocks = (float) blocks;
        this.high = (float) high;
        return this;
    }

    /** Blocks it has gone forward, so many seconds in. */
    public float moved(float time) {
        if (blocks == 0) return 0;
        float k = Math.max(0, Math.min(1, (time - from) / (until - from)));
        return blocks * (high > 0 ? k : k * k * (3 - 2 * k));
    }

    /** Its feet leave the ground, and go with it. */
    public boolean flies() {
        return high > 0;
    }

    /** Blocks it is off the ground, so many seconds in. */
    public float raised(float time) {
        if (high == 0 || time <= from || time >= until) return 0;
        float k = (time - from) / (until - from);
        return high * 4 * k * (1 - k);
    }
}
