package com.riftfall.core;

/** Effects the server asks for and the client draws. Each says what the numbers a and b mean; the rest are place, yaw, ticks and colour. */
public enum Fx {
    /** Something struck. a: weight 0 to 1, b: WeaponType ordinal, or -1 for a wall. */
    IMPACT,
    /** A ring running out over the ground. a: radius, b: height of its wall. */
    RING,
    /** Broken floor with chips thrown up. a: radius. */
    CRACK,
    /** The shape of a bell, seen for a moment. a: radius, b: height. Follows an entity if one is given. */
    BELL,
    /** A cut hanging in the air. a: length, b: roll in degrees. */
    CUT,
    /** Fire thrown forwards. a: length, b: half angle. */
    GOUT,
    /** Ice standing up out of the floor in a line. a: length, b: half width. */
    SPIKES,
    /** Everything drawn in towards the wielder. a: length, b: half angle. */
    GATHER,
    /** Somewhere sound does not carry. a: radius. */
    HUSH,
    /** Scraps thrown outwards. a: speed, b: sprite, see WeaponFx. */
    BURST,
    /** A standing flame. a: radius, b: height. */
    PILLAR,
    /** Arrows coming down. a: radius. */
    RAIN,
    /** The chandelier, cut loose. a: radius of the splash. */
    CHANDELIER,
    /** Soot. a: size. */
    SMOKE,
    /** A straight thread to the point bx, by, bz. a: width. */
    THREAD,
    /** A handbell on a post, ringing. a: radius it reaches. */
    POST,
    /** Weather that follows someone. a: radius. */
    STORM,
    /** A weapon going round and round someone. a: radius. */
    WHIRL,
    /** Heat coming off someone. */
    AURA,
    /** The hum gone off. a: radius, b: how many blows were stored. */
    PEAL,
    /** Leaves and petals laid in a ring. a: radius. */
    WREATH,
    /** Something pale and sticky on the floor. a: radius. */
    LIME
}
