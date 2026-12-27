package com.riftfall.core;

public final class Room {
    /** Direction order: north (-z), east (+x), south (+z), west (-x). */
    public static final int[] DX = {0, 1, 0, -1};
    public static final int[] DZ = {-1, 0, 1, 0};

    public final int index;
    public final int gx;
    public final int gz;
    public RoomType type = RoomType.COMBAT;
    public Objective objective = Objective.SLAY;
    public RewardType reward = RewardType.NONE;
    /** Set when the reward is a boon. */
    public Patron patron;
    /** Interior half extents: the room spans -halfX..halfX around its centre. */
    public int halfX;
    public int halfZ;
    public RoomShape shape;
    /** Quarter turns the plan is given, and a number for its smaller variations. */
    public int turn;
    public int variant;
    public long decorSeed;
    /** Steps from the entrance. */
    public int depth;
    public final boolean[] doors = new boolean[4];
    /** Doors that start bricked up and must be broken open. */
    public final boolean[] hidden = new boolean[4];

    /** Set on the treasure that holds its floor's relic. */
    public boolean relic;

    public boolean cleared;
    public boolean discovered;

    Room(int index, int gx, int gz) {
        this.index = index;
        this.gx = gx;
        this.gz = gz;
    }

    /** As much of a room as its plan is drawn from, for a map on the far side of a network. */
    public static Room sketch(RoomType type, RoomShape shape, int turn, int variant, long seed, int halfX, int halfZ, int doors) {
        Room r = new Room(0, 0, 0);
        r.type = type;
        r.shape = shape;
        r.turn = turn;
        r.variant = variant;
        r.decorSeed = seed;
        r.halfX = halfX;
        r.halfZ = halfZ;
        for (int d = 0; d < 4; d++) r.doors[d] = (doors & 1 << d) != 0;
        return r;
    }

    public int doorCount() {
        int n = 0;
        for (boolean d : doors) if (d) n++;
        return n;
    }
}
