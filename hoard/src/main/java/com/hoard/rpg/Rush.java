package com.hoard.rpg;

/** A dragon that comes at us with all of itself: how long it looks, when it has looked enough, and how well it can change its mind on the way. */
public final class Rush {
    /** Hawthorn with her head down. At the end of it she gores. */
    public static final Rush CHARGE = new Rush(19, 1, .25, 140, 14.5, 14.5, 22, 1.5);
    /** Kiln, head under and tail over. */
    public static final Rush ROLL = new Rush(13, 1, .25, 110, 9, 13, 22, .5);
    /** Kiln on his belly. */
    public static final Rush SLIDE = new Rush(12.5, .9, .25, 110, 10, 10, 0, 0);

    /** From no nearer than this does it begin, blocks from its middle to ours. */
    public final double from;
    /** Seconds until it sets off, how long before that it stops following us, and how many degrees a second it follows until then. */
    public final double sets, sure, aims;
    /** Blocks a second when it sets off, and in the end; degrees a second it still turns on the way, and for how long. */
    public final double pace, top, turns, turning;

    private Rush(double from, double sets, double sure, double aims, double pace, double top, double turns, double turning) {
        this.from = from;
        this.sets = sets;
        this.sure = sure;
        this.aims = aims;
        this.pace = pace;
        this.top = top;
        this.turns = turns;
        this.turning = turning;
    }

    /** How fast it turns after us so many seconds after it began. */
    public double turn(double t) {
        return t < sets - sure ? aims : t < sets ? 0 : t < sets + turning ? turns : 0;
    }

    /** How fast it wants to go, so many seconds after it began. */
    public double pace(double t) {
        return t < sets ? 0 : Math.min(top, pace + (t - sets) * 5);
    }
}
