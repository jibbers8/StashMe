package com.hoard.rpg;

/** A weapon with a name. What sets it apart from its family is a rule, kept by its id wherever that rule matters. */
public final class Weapon {
    /** How much harder it strikes for each visit to the smith, and how many of those there are. */
    public static final int MOST = 5;
    public final String id, name, says;
    public final Family family;
    /** One to five, to compare by. */
    public final int quick, reach, heavy;
    /** How hard and how fast it is next to the plainest of its family. */
    public final float harm, pace, length;

    Weapon(String id, String name, Family family, String says, double harm, double pace, double length) {
        this.id = id;
        this.name = name;
        this.family = family;
        this.says = says;
        this.harm = (float) harm;
        this.pace = (float) pace;
        this.length = (float) length;
        quick = score(family.quick, pace);
        reach = score(family.reach, length);
        heavy = score(family.heavy, harm);
    }

    private static int score(int family, double by) {
        return Math.max(1, Math.min(5, family + (by > 1.09 ? 1 : by < .91 ? -1 : 0)));
    }

    /** What a blow is multiplied by when the smith has seen to it so many times. */
    public float at(int level) {
        return harm * (1 + .2f * Math.max(0, Math.min(MOST, level)));
    }

    public boolean is(String id) {
        return this.id.equals(id);
    }
}
