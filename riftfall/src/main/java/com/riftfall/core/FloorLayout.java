package com.riftfall.core;

import java.util.List;

public final class FloorLayout {
    public static final int GRID = 7;
    /** Blocks between room centres. */
    public static final int CELL = 44;

    public final int floor;
    public final long seed;
    public final List<Room> rooms;
    private final Room[][] grid;

    FloorLayout(int floor, long seed, List<Room> rooms, Room[][] grid) {
        this.floor = floor;
        this.seed = seed;
        this.rooms = rooms;
        this.grid = grid;
    }

    public Room at(int gx, int gz) {
        return gx < 0 || gz < 0 || gx >= GRID || gz >= GRID ? null : grid[gx][gz];
    }

    public Room start() {
        return rooms.get(0);
    }

    public Room last() {
        for (Room r : rooms) if (r.type == RoomType.BOSS || r.type == RoomType.EXIT) return r;
        throw new IllegalStateException("floor without an exit");
    }

    public Room neighbor(Room r, int dir) {
        return at(r.gx + Room.DX[dir], r.gz + Room.DZ[dir]);
    }

    public Room byType(RoomType t) {
        for (Room r : rooms) if (r.type == t) return r;
        return null;
    }
}
