package com.riftfall.core;

/** Something that grows or stands in a room and is a model of its own rather than blocks. The plan says where, the client draws it. */
public final class Prop {
    public enum Sort {
        // Part of the scenery. These only bend.
        FERN, GRASS, IVY, TENDRIL, CABLE, SHRUB, BLOOM, PLANTER, BENCH, AWNING, BALCONY, SHELF_FUNGUS, POD, ARCH, RAIL, VINE_CURTAIN, WINDOW, PIPE, SAIL,
        // These notice you.
        SUN_TREE, LAMP, FLYTRAP, SHUTTER, VALVE;

        /** Whether it hangs on a wall, and so moves as the wall breathes. */
        public final boolean wall = name().matches("IVY|AWNING|BALCONY|SHELF_FUNGUS|VINE_CURTAIN|WINDOW|PIPE|SAIL|SHUTTER");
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
