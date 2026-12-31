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
}
