package com.hoard.rpg;

/** The eight spells. Cost is out of 100 Focus; the rest is in seconds. */
public enum Spell {
    LANCE("Cinder Lance", "A spear of fire, dead straight. Strike whatever burns, and it goes off. It likes oil and dry grass, too.", 30, .22, .9),
    RIME("Rime", "A breath of the cold hearths. Chills, and slows. A heavy blow breaks whatever is frozen.", 30, .16, 1.2),
    CHAIN("Chain", "Lightning, from one to the next to the next. Charges. Goes a good deal further through water.", 35, .2, 1.2),
    UPTHRUST("Upthrust", "The ground stands up. So does whoever was on it, briefly. Cast it at your own feet and it is a ladder.", 30, .24, 1.4),
    HOOK("Hook", "Small things come to you. You go to large ones, or to walls.", 15, .12, 1.0),
    WARD("Ward", "A dome that no arrow gets through. Bursts when it goes, with everything it ate.", 40, .2, 2.0),
    STARFALL("Mind Your Head", "A star. Wind it up, and mind where you point.", 85, .75, 3.0),
    DOUBLE("Second Self", "Somebody just like you, who takes the blows. Then goes off.", 45, .18, 2.0);

    public final String id, name, says;
    /** Focus it takes; how long the hand draws back before it goes; how long before the same one can go again. */
    public final int cost;
    public final float windup, rest;

    Spell(String name, String says, int cost, double windup, double rest) {
        id = name().toLowerCase(java.util.Locale.ROOT);
        this.name = name;
        this.says = says;
        this.cost = cost;
        this.windup = (float) windup;
        this.rest = (float) rest;
    }

    /** Null if there is no such spell. */
    public static Spell of(String id) {
        for (Spell s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
