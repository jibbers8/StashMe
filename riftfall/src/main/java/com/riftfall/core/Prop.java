package com.riftfall.core;

/** Something that grows or stands in a room and is a model of its own rather than blocks. The plan says where, the client draws it. */
public final class Prop {
    public enum Sort {
        // Part of the scenery. These only bend.
        FERN, GRASS, IVY, TENDRIL, CABLE, SHRUB, BLOOM, PLANTER, BENCH, AWNING, BALCONY, SHELF_FUNGUS, POD, ARCH, RAIL, VINE_CURTAIN, WINDOW, PIPE, SAIL, VITRINE, ROOT, KERB, RUBBLE, FALLEN, DROOP, LITTER, SKYLIGHT,
        // These notice you.
        SUN_TREE, LAMP, FLYTRAP, SHUTTER, VALVE, COROLLA;

        /** Red, green and blue of the light it gives, how far that reaches, and from how high and how far out it comes. Null for most. */
        public final float[] light = name().equals("LAMP") ? new float[]{1.9f, 1.25f, .62f, 8, 3.0f, 0} : name().equals("WINDOW") ? new float[]{.55f, .38f, .20f, 4, 0, .7f} : name().equals("VITRINE") ? new float[]{1.25f, .82f, .42f, 7.5f, 1.4f, 1.3f}
                : name().equals("SKYLIGHT") ? new float[]{2.3f, 2.35f, 2.2f, 26, 0, 0} : name().equals("COROLLA") ? new float[]{1.7f, 1.05f, .45f, 12, -1.2f, 0} : null;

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
    /** For what creeps along the ground: x, y, z and thickness at each point, relative to the room. */
    public double[][] path;
    /** Broken: it gives no light and does nothing. */
    public boolean dead;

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
