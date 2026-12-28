package com.riftfall.core;

/** Something that grows or stands in a room and is a model of its own rather than blocks. The plan says where, the client draws it. */
public final class Prop {
    public enum Sort {
        // Part of the scenery. These only bend.
        FERN, GRASS, BLOOM, IVY, SHRUB, CABLE, RAIL, BEAM, PLANTER, BENCH, TABLE, CRATES, WINDOW, VITRINE, SCONCE, NOTICE, PIPE, ROOT, RUBBLE, FALLEN, DROOP, LITTER,
        /** A handful of leaves out of a wall of them, and what hangs from a ceiling of them. */
        SPRIG, VINES,
        /** Part of a trunk or a branch, and the vessel that runs along the outside of one. */
        LIMB, VESSEL,
        /** One leaf as big as a door, a shelf of fungus, and a slab that a root has got under. */
        FROND, SHELF, SLAB,
        /** Nothing but the daylight that comes down there. Its size is how wide. */
        SKYLIGHT,
        /** For the wet rooms and the ones by the lift. Water is drawn by itself: a fall of it, or only rain if it is dead, as wide as its size. */
        COLUMN, MAIN, GRATE, LILY, FALL, PLACARD, LIFT, LUGGAGE, MAT, BUNTING, DIRECTORY, GLAZE, POURER, POSY, POLE, ON_HOLD,
        /** A limb too big for its bark to be all one piece, and what it has closed over in its time. */
        BOLE, SWALLOWED,
        /** What is planted on the hill: ears of teeth, bulbs, marrows, and climbing beans on their canes. Then the gutters that water them. */
        CORN, BULBS, MARROW, CANES, CHANNEL,
        /** For mending things: a bench, what is waiting to be mended, tools in pots and on hooks, a roof to do it under. */
        WORKBENCH, PATIENT, NURSERY, PEGBOARD, BASKET, GLAZING, POTS, RACK,
        /** For living behind a wall. */
        COAT, GALLEY, DAYS, BULB_STRING, HOUSEPLANT, SLIPPERS,
        // These notice you.
        SUN_TREE, LAMP, FLYTRAP, SHUTTER, VALVE, COROLLA,
        /** Leaves as long as you are, shut until somebody comes. */
        FAN,
        /** Copper plates over something that is not copper. */
        SCALES,
        /** What has come down the main to drink, the wheel that was meant to stop it, somebody sent to meet you, what grows on a telephone tree, and what listens. */
        DRINKER, STOPCOCK, GREETER, HANDSET, TANNOY,
        /** Behind frosted glass, and too big for the garden. Then flowers that would rather look at you than the sun. */
        PEEPER, DAISY,
        /** What the oldest tree in the city has where its heartwood should be. */
        HEART,
        /** Opens when you come near. There is an eye in it. */
        CABBAGE,
        /** Where the hill's sap comes from, and whoever was left to look after it. */
        GOURD, SCARECROW,
        /** Does the repairs. */
        GRAFTER,
        /** The other side of a shutter, and who sleeps among them. */
        LOOKER, HAMMOCK;

        /** Light of its own, that the thing is seen by and nothing else is. */
        public final float lure = "FLYTRAP".equals(name()) ? .30f : 0;
        /** Whether it hangs on a wall, and so moves as the wall breathes. */
        public final boolean wall = name().matches("IVY|WINDOW|VITRINE|SCONCE|NOTICE|PIPE|SHUTTER|SPRIG|FAN|SHELF|SCALES|PLACARD|STOPCOCK|TANNOY|SWALLOWED|PEGBOARD|RACK|COAT|DAYS|LOOKER");
    }

    public final Sort sort;
    /** Relative to the middle of the room, with 0 the height a door puts you at. */
    public final double x, y, z;
    /** As Minecraft has it: 0 faces +z, 90 faces -x. */
    public final float yaw;
    public final float size;
    public final int seed;
    /** The other end, for things that run from one place to another. */
    public double tx, ty, tz;
    /** For what creeps along the ground: x, y, z and half its thickness at each point, relative to the room. */
    public double[][] path;
    /** Broken: it gives no light and does nothing. */
    public boolean dead;
    /** What is written on it, a line at a time with a bar between. */
    public String words;

    public Prop(Sort sort, double x, double y, double z, float yaw, float size, int seed) {
        this.sort = sort;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.size = size;
        this.seed = seed;
    }

    /** Whether it moves by itself, and so has to be drawn afresh each frame. */
    public boolean awake() {
        return sort.ordinal() >= Sort.SUN_TREE.ordinal();
    }
}
