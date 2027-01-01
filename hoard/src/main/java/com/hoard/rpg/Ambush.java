package com.hoard.rpg;

/** The first blow on somebody who does not know that we are there. */
public final class Ambush {
    private Ambush() {
    }

    /**
     * How many times over it counts. Twice, if it still minded its own business; once if it is after somebody, if it has seen us and only
     * does not care, if it is down already, or if it is a dragon or one of the great ones of the realm: they always know.
     */
    public static int times(boolean knows, boolean peace, boolean down, Foe.Way way) {
        return knows || peace || down || way == Foe.Way.DRAGON || way == Foe.Way.LORD ? 1 : 2;
    }

    /** From how far off feet are heard, in blocks, by somebody who is awake. Creeping is as good as standing still, nearly. */
    public static double heard(double speed, boolean creeps) {
        if (creeps) return 1.6;
        return speed > 5 ? 11 : speed > 4 ? 7.5 : speed > 1 ? 3.5 : 1.4;
    }
}
