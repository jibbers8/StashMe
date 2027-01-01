package com.hoard.rpg;

/**
 * Somebody shoved so hard that what he runs into matters: a friend, a wall, or the ground a long way down. Speeds are in blocks a second
 * and are what is left of a shove once weight has had its say.
 */
public final class Bowl {
    /** Slower than this he only takes a step back. */
    public static final double FLIES = 5;
    /** Ticks he can still run into something for; and for how long that puts him, and whoever he ran into, off their balance. */
    public static final int LASTS = 14, STAGGERS = 16;
    /** As far as anybody can drop without minding. */
    private static final double SAFE = 2;

    private Bowl() {
    }

    /** How fast a shove sends somebody of this weight; more if he has nothing left to stand on. */
    public static double speed(double shove, int weight, boolean broken) {
        return shove / (1 + weight * .45) * (broken ? 1.3 : 1);
    }

    /** Whether he goes flying. The great ones never do. */
    public static boolean flies(double speed, int weight) {
        return weight < 5 && speed >= FLIES;
    }

    /** How fast he leaves the ground: only the small, and only from a heavy blow. */
    public static double lift(double speed, int weight, boolean heavy) {
        return heavy && weight <= 2 && speed >= 7 ? Math.min(5, 2 + speed * .25) : 0;
    }

    /** What it costs each of the two, or the one who met a wall. */
    public static float harm(double speed) {
        return (float) Math.min(12, 3 + Math.max(0, speed - FLIES));
    }

    public static float poise(double speed) {
        return (float) Math.min(26, 6 + speed * 1.6);
    }

    /** How hard he shoves the one he runs into, who may fly in his turn: always less than he was shoved himself, so that it comes to an end. */
    public static float on(double speed) {
        return (float) speed * .7f;
    }

    /** What a drop of so many blocks costs. */
    public static float drop(double blocks) {
        return blocks <= SAFE ? 0 : (float) Math.min(90, (blocks - SAFE) * 13);
    }
}
