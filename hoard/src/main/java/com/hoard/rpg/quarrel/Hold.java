package com.hoard.rpg.quarrel;

import com.hoard.rpg.House;

/** Six places by the road that somebody has, and somebody else would like to have. What is taken there goes home on a cart. */
public enum Hold {
    BRIDGE("bridge", "the fall bridge", House.CROWN, "toll"),
    CROSS("cross", "the west cross", House.CROWN, "wax"),
    SALT("salt", "the salt house", House.CROWN, "salt"),
    FALLS("falls", "the low bridge", House.FENN, "eels"),
    LANDING("landing", "the landing", House.CROWN, "fish"),
    TIMBER("timber", "the wood height", House.LEAVINGS, "wood");

    /** Its name in the tracks, and what people call it. */
    public final String id, name;
    final House first;
    /** What comes of it. */
    public final String yields;

    Hold(String id, String name, House first, String yields) {
        this.id = id;
        this.name = name;
        this.first = first;
        this.yields = yields;
    }

    public double x() {
        return Track.pole(id)[0];
    }

    public double y() {
        return Track.pole(id)[1];
    }

    public double z() {
        return Track.pole(id)[2];
    }

    public float yaw() {
        return (float) Track.pole(id)[3];
    }
}
