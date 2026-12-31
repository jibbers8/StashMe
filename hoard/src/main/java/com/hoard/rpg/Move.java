package com.hoard.rpg;

/** One thing a weapon does. Seconds from its start; harm, poise and shove before the smith has seen to it. */
public final class Move {
    public final String id;
    public final Family family;
    /** The blade begins to hurt, stops hurting; the next move may begin; it is over. */
    public final float strike, spent, open, end;
    public final float harm, poise, shove;
    /** Blocks from the eye, and how thick the line that touches is. */
    public final float reach, thick;
    /** Seconds everything holds still when it lands. */
    public final float stop;
    /** Blocks it carries us forward. */
    public final float step;
    public final boolean heavy;
    /** The weapon that does this, or null if a whole family does. */
    public String weapon;
    /** The move of the family that a body does for it, seen from outside. */
    public String like;
    /** It is not over before we have come down. */
    public boolean falls;
    /** Seconds from one of these to the next for somebody who only presses the button. */
    public float takes;

    Move(String id, Family family, boolean heavy, double strike, double spent, double open, double end, double harm, double poise, double shove, double reach, double thick, double stop, double step) {
        this.id = id;
        this.family = family;
        this.heavy = heavy;
        this.strike = (float) strike;
        this.spent = (float) spent;
        this.open = (float) open;
        this.end = (float) end;
        this.harm = (float) harm;
        this.poise = (float) poise;
        this.shove = (float) shove;
        this.reach = (float) reach;
        this.thick = (float) thick;
        this.stop = (float) stop;
        this.step = (float) step;
        like = id;
        takes = this.open;
    }
}
