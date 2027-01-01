package com.hoard.rpg;

/** What changes for those who fight us when there are more of us. Alone, nothing does. */
public final class Crowd {
    /** Nobody counts friends beyond the fourth. */
    public static final int MOST = 4;

    private Crowd() {
    }

    private static int more(int friends) {
        return Math.max(1, Math.min(MOST, friends)) - 1;
    }

    /** How many times as much it takes to kill somebody whom so many of us fight at once. */
    public static float health(int friends) {
        return 1 + .6f * more(friends);
    }

    /** The same for breaking it. */
    public static float poise(int friends) {
        return 1 + .3f * more(friends);
    }

    /**
     * How little one of us is worth going for, for somebody who can choose: the least of these is the one. Near counts most, then who has
     * just hurt it, then who has nobody on him yet; and it does not change its mind for the sake of a step.
     */
    public static double pull(double blocks, boolean hurtIt, int onHim, boolean already) {
        return blocks - (hurtIt ? 4 : 0) + onHim * 2.5 - (already ? 3 : 0);
    }

    /**
     * Which way somebody at x z goes who wants to get to toX toZ and has burning ground at fx fz in front of him, so wide. Into out, a
     * length of one: straight out of it if he stands in it, or round its edge on the nearer side if it lies across his way. False when it
     * is nothing to him, out is left alone.
     */
    public static boolean skirt(double x, double z, double toX, double toZ, double fx, double fz, double wide, double[] out) {
        double dx = x - fx, dz = z - fz, d = Math.sqrt(dx * dx + dz * dz), gx = toX - x, gz = toZ - z, g = Math.sqrt(gx * gx + gz * gz);
        if (d < .01) {
            // In the very middle: back the way he came from.
            out[0] = g < .01 ? 1 : -gx / g;
            out[1] = g < .01 ? 0 : -gz / g;
            return true;
        }
        dx /= d;
        dz /= d;
        if (d < wide) {
            out[0] = dx;
            out[1] = dz;
            return true;
        }
        if (d > wide + .9 || g < .01) return false;
        gx /= g;
        gz /= g;
        // How far along his way he passes it nearest, and how near.
        double along = -(dx * gx + dz * gz) * d, off = Math.abs(dx * gz - dz * gx) * d;
        if (along <= 0 || off > wide || g < along - Math.sqrt(wide * wide - off * off)) return false;
        double side = dx * gz - dz * gx < 0 ? 1 : -1, tx = dz * side, tz = -dx * side;
        out[0] = tx * .97 + dx * .24;
        out[1] = tz * .97 + dz * .24;
        return true;
    }

    /** How many may come in at once, when that many would against one alone. */
    public static int attackers(int alone, int friends) {
        return alone + more(friends);
    }
}
