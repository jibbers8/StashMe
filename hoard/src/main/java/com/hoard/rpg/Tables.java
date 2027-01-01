package com.hoard.rpg;

/**
 * How the tables are turned on the three later dragons: for each one thing that is there to be thought of, and what comes of it. None of it
 * asks for anything at the last moment, and none of it has to be known to win.
 */
public final class Tables {
    /** What a blow costs Dirge in poise besides, that brings him down or up. His is 240. */
    public static final float DOWN = 84;
    /** What cold on hot slag costs Kiln, how much of his heat goes with it, and for how many ticks his plates are no better than glass. */
    public static final float CRACK = 60, COOLS = .25f;
    public static final int BRITTLE = 110;
    /** How far behind a crest of Vesper's one is still in the lee of it, in blocks. The crest itself keeps us two and a half away. */
    public static final double LEE = 5;
    /** And behind the stump of one, which is a good deal less to hide behind. */
    public static final double STUMP = 2.5;
    /** The part of her poise it costs Vesper to have shaken for nothing. */
    public static final float WRUNG = .22f;

    private Tables() {
    }

    // ---- Dirge: water carries lightning, and nobody flies well without a light

    /** Whether this brings him out of the air, or up out of the water. */
    public static boolean fetches(boolean flying, boolean swimming, boolean lightning, boolean candlesGone) {
        return lightning && (flying || swimming) || candlesGone && flying;
    }

    /** With his candles gone he goes by what he hears, and somebody who creeps is not heard. */
    public static boolean hears(boolean candles, boolean creeping) {
        return candles || !creeping;
    }

    // ---- Kiln: anybody who has worked iron could have told us

    public static boolean cracks(boolean cold, float heat) {
        return cold && heat > .5f;
    }

    /** What a blow on one of his plates is worth, before what the plate itself takes off it. */
    public static float plate(float heat, boolean brittle) {
        return brittle ? 5 : heat > .5f ? 3 + heat : .6f;
    }

    // ---- Vesper: whoever stands in the lee of a crest holds on

    /** Whether somebody so many blocks behind her front is in the lee of a crest that still stands. lost: a bit for each that has come off. */
    public static boolean lee(double at, double[] crests, int lost) {
        for (int i = 0; i < crests.length; i++) if ((lost >> i & 1) == 0 && at > crests[i] - .5 && at < crests[i] + LEE) return true;
        return false;
    }

    /** What is left of a crest that has come off is no shelter from the shaking, but one can still lie down behind it. */
    public static boolean stump(double at, double[] crests, int lost) {
        for (int i = 0; i < crests.length; i++) if ((lost >> i & 1) != 0 && at > crests[i] - .5 && at < crests[i] + STUMP) return true;
        return false;
    }

    /** How far it is from there to the nearest lee, towards her front, with the broken ones to be walked over; or -1 if there is none that way. */
    public static double run(double at, double[] crests, int lost) {
        if (lee(at, crests, lost)) return 0;
        for (int i = crests.length - 1; i >= 0; i--) if ((lost >> i & 1) == 0 && crests[i] < at) return at - crests[i] - LEE;
        return -1;
    }

    /** Ticks she gathers herself before she begins: enough for a walk into the nearest lee, and never so long that one forgets what it was for. */
    public static int gathers(double run) {
        // From when she begins to the first buck there is a second and a half besides.
        return (int) Math.round(20 * Math.max(.7, Math.min(2.4, .5 + run / 5.6 - 1.2)));
    }

    /** How many crests are gone. Each was holding up a piece of the sun. */
    public static int gone(int lost) {
        return Integer.bitCount(lost & 15);
    }

    /** What her breath is worth with so many gone, and how many flares she still has in her. */
    public static float breath(int gone) {
        return 1 - .1f * gone;
    }

    public static int flares(int act, int gone) {
        return Math.max(3, 5 + act - gone);
    }
}
