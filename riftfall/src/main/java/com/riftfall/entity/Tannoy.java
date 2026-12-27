package com.riftfall.entity;

import com.riftfall.core.City;

/**
 * Whose turn it is to make an announcement. It goes by the clock of the world and the number of the entity, which everybody has, so
 * that they all read the same line at the same time without being sent it. Three stand in a room, and never talk over each other.
 */
public final class Tannoy {
    /** How long a turn is, and how much of the next one passes before the same loudspeaker is up again. */
    private static final int TURN = 190, SHARE = 3;

    private Tannoy() {}

    private static long clock(EntityRiftMob e) {
        return e.worldObj.getTotalWorldTime() - Math.floorMod(e.getEntityId(), SHARE) * TURN;
    }

    /** Ticks since it began its latest line. */
    public static int age(EntityRiftMob e) {
        return (int) Math.floorMod(clock(e), (long) TURN * SHARE);
    }

    public static String line(EntityRiftMob e, int floor, String name) {
        long said = Math.floorDiv(clock(e), (long) TURN * SHARE);
        return City.loudspeaker(floor, (int) Math.floorMod(said * SHARE + Math.floorMod(e.getEntityId(), SHARE), 1 << 20), name);
    }

    /** How long a line stays up: until it has been written out, and then as long as it takes to read. */
    public static int lasts(String line) {
        return 44 + line.length();
    }

    /** While it is certainly in the middle of one, whichever it is. */
    public static boolean talking(EntityRiftMob e) {
        return age(e) < 90;
    }
}
