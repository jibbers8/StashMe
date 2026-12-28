package com.riftfall.core;

/** Show the server asks for and the client draws. Each says what the numbers a and b mean; the rest are place, yaw, ticks and colour. */
public enum Fx {
    /** Something struck. a: weight 0 to 1, b: WeaponType ordinal or SKILLS and an Ability ordinal, with FLAGS times how it went, or -1 for a wall. */
    IMPACT,
    /** A ring running out over the ground. a: radius, b: height of its wall. */
    RING,
    /** Broken floor with chips thrown up. a: radius. */
    CRACK,
    /** Folding doors, shut on both sides of someone. a: half their width, b: height. */
    BELL,
    /** A cut hanging in the air. a: length, b: roll in degrees. */
    CUT,
    /** Fire thrown forwards. a: length, b: half angle. */
    GOUT,
    /** Ice standing up out of the floor in a line. a: length, b: half width. */
    SPIKES,
    /** Everything drawn in towards the wielder. a: length, b: half angle. */
    GATHER,
    /** A bank of spores. a: radius. */
    HUSH,
    /** Scraps thrown outwards. a: speed, b: sprite, see WeaponFx. */
    BURST,
    /** A standing flame. a: radius, b: height. */
    PILLAR,
    /** Arrows and panes of glass coming down. a: radius. */
    RAIN,
    /** A beehive, dropped. a: radius of the splash. */
    CHANDELIER,
    /** Smoke. a: size. Black if it has no colour. */
    SMOKE,
    /** A straight thread to the point bx, by, bz. a: width, b: 0 for light, 1 for a strip of gauze. */
    THREAD,
    /** A charging point in the street. a: radius it reaches. */
    POST,
    /** Live wires up from someone's shoulders. a: radius they strike in. */
    STORM,
    /** A weapon going round and round someone. a: radius. */
    WHIRL,
    /** Shoots growing out of someone. */
    AURA,
    /** Current stored in someone, or let out of them. a: radius, b: how many blows are stored, or let go of; stored ones count below zero. */
    PEAL,
    /** Five cuts across a circle, and the stitches in them. a: radius. */
    WREATH,
    /** A wet floor, and the sign for it. a: radius. */
    LIME,
    /** The front of a tram, pushed ahead of someone. a: width. */
    TRAM,
    /** A buffer stop come down on the spot, with rails bursting out from it. a: how far they reach. */
    BUFFER,
    /** Roots up through the paving. a: how wide they come, b: how high. */
    ROOTS,
    /** One wipe of the squeegee, left hanging in the air. a: how far out. */
    WIPE,
    /** A bed curtain drawn round a spot. a: radius. */
    CURTAIN,
    /** Bees in a ruled line to the point bx, by, bz. a: width. */
    BEELINE,
    /** A daisy opening on someone. a: size, b: how far up them. */
    DAISY,
    /** The camera of whoever is near enough jumps. a: degrees, b: how far off it is felt. */
    JOLT,
    /** Something has taken root in someone. a: 0 to 4, how rare it is, b: 0, or for a relic its place among all of them counting from 1, so that it can be held up. */
    GRAFT,
    /** A boss has had the last of it: everybody's screen goes pale, and everything stops. */
    FELLED,
    /** Whatever plays in the background goes quiet. a: how much of it is left. */
    QUIET,
    /** A blow met by a raised blade. a: 1 if it was caught, 0 if it was only softened. */
    GUARD,
    /** Someone's legs go. a: 1 if there is nobody left to pull them up again. */
    FALL,
    /** The floor opens under everybody, and draws them to its middle. */
    SINK,
    /** Someone who should be dead is not. */
    AGAIN;

    /** How a contact went, carried above the lowest FLAGS values of an IMPACT's b. FAR ones never stop the arm. */
    public static final int CRIT = 1, KILL = 2, TRUE = 4, FAR = 8, SKILLS = 32, FLAGS = 64;
}
