package com.riftfall.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A floor is a line of steps: a landing, the rooms, and the boss. Each step is one room out of up to three, and nothing stands anywhere until somebody is one
 * door away from it. The rest of the floor is only a promise, which is what lets every choice be a real one.
 */
public final class FloorLayout {
    /** Blocks between room centres. */
    public static final int CELL = 44;
    /** Where a floor begins, far enough in that no walk leaves the ground set aside for it. */
    static final int MIDDLE = Scaling.MOST_ROOMS + 1;

    public final int floor;
    public final long seed;
    /** What can be chosen at each step. The first is the landing, the last the boss. */
    public final List<List<Room>> steps;
    /** Every room there could be, by index. */
    public final List<Room> rooms;
    private final List<Room> standing = new ArrayList<Room>();

    FloorLayout(int floor, long seed, List<List<Room>> steps, List<Room> rooms) {
        this.floor = floor;
        this.seed = seed;
        this.steps = steps;
        this.rooms = rooms;
        put(start(), MIDDLE, MIDDLE, -1);
    }

    public Room start() {
        return steps.get(0).get(0);
    }

    public Room boss() {
        return steps.get(steps.size() - 1).get(0);
    }

    /** The room that stands there now, if any. */
    public Room at(int gx, int gz) {
        for (Room r : standing) if (r.gx == gx && r.gz == gz) return r;
        return null;
    }

    public Room neighbor(Room r, int dir) {
        return at(r.gx + Room.DX[dir], r.gz + Room.DZ[dir]);
    }

    public List<Room> standing() {
        return standing;
    }

    public boolean stands(Room r) {
        return standing.contains(r);
    }

    /** Puts whatever is behind each door of a room in its place, and says what that is. */
    public List<Room> open(Room from) {
        List<Room> out = new ArrayList<Room>();
        for (int d = 0; d < 4; d++) {
            Room n = from.next[d];
            if (n == null) continue;
            put(n, from.gx + Room.DX[d], from.gz + Room.DZ[d], (d + 2) % 4);
            out.add(n);
        }
        return out;
    }

    /** Stands a room somewhere, entered from one side of it or from none. Only ever done once to any room. */
    public void put(Room r, int gx, int gz, int entry) {
        r.gx = gx;
        r.gz = gz;
        FloorGenerator.settle(r, entry);
        standing.add(r);
    }

    /** Whatever stood there does not any more. */
    public void close(Room r) {
        standing.remove(r);
    }
}
