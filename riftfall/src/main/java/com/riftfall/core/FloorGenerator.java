package com.riftfall.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Lays out a floor: a winding main path from entrance to exit, side branches ending in the interesting rooms,
 * and a few loops so there is a choice of route. The same (seed, floor) always yields the same floor.
 */
public final class FloorGenerator {
    private FloorGenerator() {}

    public static FloorLayout generate(long runSeed, int floor) {
        long seed = mix(runSeed, floor);
        for (int attempt = 0; attempt < 200; attempt++) {
            FloorLayout l = attempt(seed, floor, new Random(seed + attempt * 7919L));
            if (l != null) return l;
        }
        throw new IllegalStateException("No layout for seed " + runSeed + " floor " + floor);
    }

    static long mix(long seed, int floor) {
        long z = seed + (floor + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    private static FloorLayout attempt(long seed, int floor, Random rand) {
        boolean boss = Scaling.isBossFloor(floor);
        int pathLen = boss ? 5 : 6 + rand.nextInt(2);
        int target = boss ? 9 : 12 + rand.nextInt(3);

        Room[][] grid = new Room[FloorLayout.GRID][FloorLayout.GRID];
        List<Room> rooms = new ArrayList<Room>();
        Room cur = place(grid, rooms, rand.nextInt(FloorLayout.GRID), rand.nextInt(FloorLayout.GRID));
        while (rooms.size() < pathLen) {
            Room next = null;
            for (int d : shuffledDirs(rand)) {
                int nx = cur.gx + Room.DX[d], nz = cur.gz + Room.DZ[d];
                if (!free(grid, nx, nz) || occupiedNeighbors(grid, nx, nz) > 1) continue;
                next = place(grid, rooms, nx, nz);
                connect(cur, next, d);
                break;
            }
            if (next == null) return null;
            cur = next;
        }
        Room last = cur;
        int trunk = rooms.size();

        // Side branches. Nothing may touch the exit except the main path.
        int guard = 0;
        while (rooms.size() < target) {
            if (++guard > 400) return null;
            Room from = rooms.get(rand.nextInt(rooms.size()));
            if (from == last) continue;
            int d = rand.nextInt(4);
            int nx = from.gx + Room.DX[d], nz = from.gz + Room.DZ[d];
            if (!free(grid, nx, nz) || adjacentTo(last, nx, nz) || occupiedNeighbors(grid, nx, nz) > 2) continue;
            connect(from, place(grid, rooms, nx, nz), d);
        }

        List<Room> deadEnds = new ArrayList<Room>();
        for (int i = trunk; i < rooms.size(); i++) if (rooms.get(i).doorCount() == 1) deadEnds.add(rooms.get(i));
        List<RoomType> wanted = new ArrayList<RoomType>(Arrays.asList(RoomType.SHOP, RoomType.REST));
        if (!boss) wanted.addAll(Arrays.asList(RoomType.TREASURE, RoomType.EVENT, rand.nextBoolean() ? RoomType.FORGE : RoomType.EVENT));
        if (deadEnds.size() < (boss ? 2 : 3)) return null;

        rooms.get(0).type = RoomType.START;
        last.type = boss ? RoomType.BOSS : RoomType.EXIT;
        Collections.shuffle(deadEnds, rand);
        List<Room> spare = new ArrayList<Room>();
        for (int i = 1; i < rooms.size(); i++) if (rooms.get(i) != last && !deadEnds.contains(rooms.get(i))) spare.add(rooms.get(i));
        Collections.shuffle(spare, rand);
        for (RoomType t : wanted) {
            Room r = !deadEnds.isEmpty() ? deadEnds.remove(0) : spare.isEmpty() ? null : spare.remove(0);
            if (r == null) return null;
            r.type = t;
        }
        spare.addAll(deadEnds);
        int elites = boss ? 1 : 1 + rand.nextInt(2);
        for (int i = 0; i < elites && !spare.isEmpty(); i++) spare.remove(0).type = RoomType.ELITE;

        // Loops between already-placed neighbours, never short-circuiting into the exit.
        for (Room r : rooms) {
            for (int d = 1; d <= 2; d++) {
                int nx = r.gx + Room.DX[d], nz = r.gz + Room.DZ[d];
                Room n = nx < FloorLayout.GRID && nz < FloorLayout.GRID ? grid[nx][nz] : null;
                if (n == null || r.doors[d] || r == last || n == last) continue;
                if (rand.nextInt(100) < 22) connect(r, n, d);
            }
        }

        if (!boss && rand.nextInt(100) < 60) addSecret(grid, rooms, last, rand);

        measureDepth(grid, rooms);
        List<Patron> patrons = new ArrayList<Patron>(Arrays.asList(Patron.values()));
        Collections.shuffle(patrons, rand);
        shape(rooms, floor, rand);
        int patronIx = 0;
        int fights = 0;
        // One relic to an ordinary floor, with the champion or in the treasure and seldom both, so that owning one still says something.
        boolean guarded = !boss && rand.nextBoolean();
        for (Room r : rooms) {
            if (r.type == RoomType.TREASURE) r.relic = !guarded;
        }
        for (Room r : rooms) {
            if (r.type != RoomType.COMBAT) {
                if (r.type == RoomType.ELITE) {
                    r.reward = guarded || !boss && rand.nextInt(4) == 0 ? RewardType.RELIC : rand.nextBoolean() ? RewardType.BOON : RewardType.TEMPER;
                    if (r.reward == RewardType.BOON) r.patron = patrons.get(patronIx++ % patrons.size());
                    guarded = false;
                }
                if (r.type == RoomType.EXIT) {
                    r.reward = RewardType.BOON;
                    r.patron = patrons.get(patronIx++ % patrons.size());
                    r.objective = Objective.BOUNTY;
                }
                if (r.type == RoomType.BOSS) r.reward = RewardType.RELIC;
                r.cleared = r.type == RoomType.START;
                continue;
            }
            // At least one boon room per floor, then a mix.
            int roll = rand.nextInt(100);
            r.reward = fights++ < 1 || roll < 34 ? RewardType.BOON
                    : roll < 60 ? RewardType.GOLD : roll < 80 ? RewardType.VITALITY : RewardType.TEMPER;
            if (r.reward == RewardType.BOON) r.patron = patrons.get(patronIx++ % patrons.size());
            int o = rand.nextInt(100);
            r.objective = r.depth <= 1 || o < 60 ? Objective.SLAY : o < 80 ? Objective.SURVIVE : Objective.ANCHORS;
        }
        rooms.get(0).discovered = true;
        return new FloorLayout(floor, seed, rooms, grid);
    }

    private static void addSecret(Room[][] grid, List<Room> rooms, Room last, Random rand) {
        List<int[]> spots = new ArrayList<int[]>();
        for (Room r : rooms) {
            if (r == last || r.type == RoomType.START) continue;
            for (int d = 0; d < 4; d++) {
                int nx = r.gx + Room.DX[d], nz = r.gz + Room.DZ[d];
                if (free(grid, nx, nz) && !adjacentTo(last, nx, nz)) spots.add(new int[]{r.index, d});
            }
        }
        if (spots.isEmpty()) return;
        int[] s = spots.get(rand.nextInt(spots.size()));
        Room from = rooms.get(s[0]);
        Room secret = place(grid, rooms, from.gx + Room.DX[s[1]], from.gz + Room.DZ[s[1]]);
        secret.type = RoomType.SECRET;
        connect(from, secret, s[1]);
        from.hidden[s[1]] = true;
        secret.hidden[(s[1] + 2) % 4] = true;
    }

    /** Gives every room its place. A floor uses each of its act's five fight plans before repeating one. */
    private static void shape(List<Room> rooms, int floor, Random rand) {
        int act = Scaling.act(floor);
        List<RoomShape> bag = new ArrayList<RoomShape>();
        for (Room r : rooms) {
            r.variant = rand.nextInt(8);
            r.turn = rand.nextInt(4);
            r.decorSeed = rand.nextLong();
            // The first floor is the living city. Its one place so far has to do for everything.
            if (floor == 0) r.shape = RoomShape.SUNNING_COURT;
            else if (r.type == RoomType.BOSS) r.shape = RoomShape.values()[RoomShape.GRAVE_BOWL.ordinal() + act];
            else if (!r.type.fight) r.shape = RoomShape.quiet(r.type);
            else {
                if (bag.isEmpty()) {
                    bag.addAll(Arrays.asList(RoomShape.fights(act)));
                    Collections.shuffle(bag, rand);
                }
                r.shape = bag.remove(0);
            }
            // An altar is met from the front.
            if (r.shape == RoomShape.APSE) for (int i = 0; i < 4 && (r.doors[(r.turn + 1) % 4] || !r.doors[(r.turn + 3) % 4]); i++) r.turn = (r.turn + 1) % 4;
            r.halfX = r.turn % 2 == 0 ? r.shape.length : r.shape.width;
            r.halfZ = r.turn % 2 == 0 ? r.shape.width : r.shape.length;
        }
    }

    private static void measureDepth(Room[][] grid, List<Room> rooms) {
        for (Room r : rooms) r.depth = -1;
        Deque<Room> open = new ArrayDeque<Room>();
        rooms.get(0).depth = 0;
        open.add(rooms.get(0));
        while (!open.isEmpty()) {
            Room r = open.poll();
            for (int d = 0; d < 4; d++) {
                if (!r.doors[d]) continue;
                Room n = grid[r.gx + Room.DX[d]][r.gz + Room.DZ[d]];
                if (n.depth >= 0) continue;
                n.depth = r.depth + 1;
                open.add(n);
            }
        }
    }

    private static Room place(Room[][] grid, List<Room> rooms, int x, int z) {
        Room r = new Room(rooms.size(), x, z);
        grid[x][z] = r;
        rooms.add(r);
        return r;
    }

    private static void connect(Room a, Room b, int dir) {
        a.doors[dir] = true;
        b.doors[(dir + 2) % 4] = true;
    }

    private static boolean free(Room[][] grid, int x, int z) {
        return x >= 0 && z >= 0 && x < FloorLayout.GRID && z < FloorLayout.GRID && grid[x][z] == null;
    }

    private static boolean adjacentTo(Room r, int x, int z) {
        return Math.abs(r.gx - x) + Math.abs(r.gz - z) == 1;
    }

    private static int occupiedNeighbors(Room[][] grid, int x, int z) {
        int n = 0;
        for (int d = 0; d < 4; d++) {
            int nx = x + Room.DX[d], nz = z + Room.DZ[d];
            if (nx >= 0 && nz >= 0 && nx < FloorLayout.GRID && nz < FloorLayout.GRID && grid[nx][nz] != null) n++;
        }
        return n;
    }

    private static int[] shuffledDirs(Random rand) {
        int[] d = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = rand.nextInt(i + 1), t = d[i];
            d[i] = d[j];
            d[j] = t;
        }
        return d;
    }
}
