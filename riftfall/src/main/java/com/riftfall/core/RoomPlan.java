package com.riftfall.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The plan of one room as a grid of materials, worked out without touching Minecraft so that every plan can be tested.
 * Heights are relative to the doorsteps: 0 is where a door puts you, and each cell has exactly one floor.
 * Plans are drawn along u (the long axis) and v, then turned and mirrored so that a place never looks quite the same twice.
 */
public final class RoomPlan {
    public static final int R = 21, LOW = -12, HIGH = 26;
    private static final int SIZE = 2 * R + 1;
    /** Not part of the room, and part of it but with nothing to stand on. */
    public static final int OUT = -100, OPEN = -99;

    // Structure. The palette decides what each of these is made of.
    public static final int AIR = 0, FLOOR = 1, PATH = 2, BASE = 3, WALL = 4, PILLAR = 5, TRIM = 6, ACCENT = 7, BEAM = 8, ROCK = 9,
            CLAY = 10, BRONZE = 11, GREEN = 12, BARS = 14, LIQUID = 15, SLAB = 16, BARRIER = 17, PLANK = 18, FIRE = 19,
            STEP = 20; // and 21 to 23: rising to the north, east, south and west
    // Things that can be walked through
    public static final int CANDLES = 30, ROPE = 31, CRACK = 32, SHARDS = 33;
    // Things that cannot
    public static final int BELL = 40, GREAT_BELL = 41, COFFIN = 42, MOULD = 43, HANDBELLS = 44;
    public static final int LOW_WALL = 50, PLINTH = 51, CORNICE = 52, CARVED = 53, VAULT = 54, RIB = 55, TILE = 56, GRAVE = 57, DIRT = 58, PANEL = 59,
            HOOP = 60, LETTERS = 61, LIP = 62, SKIN = 63, SLAB_TOP = 64, OAK_SLAB = 65, OAK_TOP = 66, BEAM_X = 67, BEAM_Z = 68, POST = 69,
            GIRDER_X = 70, GIRDER_Z = 71, STANCHION = 72, POLE = 73, DECK = 74, SHALLOW = 75;
    /** Steps turned over, thick side to the north, east, south or west: the curve of a vault. Then the same in oak, then oak steps and slate ones. */
    public static final int COVE = 80, OAK_COVE = 84, OAK_STEP = 88, SLATE_STEP = 92;
    /** Six lines of lettering for each act, each five blocks long, read from left to right. */
    public static final int MOTTO = 200, MOTTO_LINES = 6, MOTTO_LONG = 5;
    /** The living city: a {@link Flesh} for each number, first whole and then half a block high. Then light with nothing in it, by strength. */
    public static final int LIVE = 100, LIVE_HALF = 120, GLIMMER = 140;
    /** From here on, a {@link Furniture} for every four numbers, and the way it faces. */
    public static final int THINGS = 256;
    /** A roof this high is no roof. The light comes straight down. */
    private static final int SKY = 99;

    public final Room room;
    public final int act;
    /** No walls or roof, only the drop. */
    public final boolean open;
    /** Where the reward, the way down or the fixture appears. */
    public int focusX, focusZ;
    /** Which way somebody faces who starts there, as Minecraft has it, or NaN if it does not matter. */
    public float facing = Float.NaN;
    public final List<Casting> castings = new ArrayList<Casting>();
    public final List<Prop> props = new ArrayList<Prop>();
    private final boolean[][] busy = new boolean[SIZE][SIZE];

    private final short[] vox = new short[SIZE * SIZE * (HIGH - LOW + 1)];
    private final int[][] ground = new int[SIZE][SIZE];
    private final int[][] roof = new int[SIZE][SIZE];
    private final int[][] skin = new int[SIZE][SIZE];
    /** Cells whose surface is water, lava or another thing nobody should stand in. */
    private final boolean[][] wet = new boolean[SIZE][SIZE];
    /** Cells that are a deck with space beneath rather than solid ground. */
    private final boolean[][] deck = new boolean[SIZE][SIZE];
    /** Cells whose edges are cut into stairs. */
    private final boolean[][] steps = new boolean[SIZE][SIZE];
    private boolean settled;
    private final Random rand;
    /** Whatever plans it, in the living city. */
    private Grown grown;
    private final int turn, hx, hz;
    private final boolean flip;

    public RoomPlan(Room room, int act) {
        this.room = room;
        this.act = act;
        this.open = !room.shape.city() && act == 2 && room.type.fight && room.type != RoomType.BOSS;
        rand = new Random(room.decorSeed);
        turn = room.turn;
        flip = (room.variant & 1) == 1;
        hx = room.halfX;
        hz = room.halfZ;
        for (int[] a : ground) Arrays.fill(a, OUT);
        draw();
        cutDoorways();
        joinUp();
        wear();
        solidify();
        settled = true;
        if (room.shape.city()) {
            grown.grow();
            settleFocus();
            return;
        }
        tell();
        if (!open) enclose();
        else edge();
        weather();
        kindle();
        settleFocus();
    }

    // ---- reading

    private static boolean in(int x, int z) {
        return x >= -R && x <= R && z >= -R && z <= R;
    }

    public int at(int x, int y, int z) {
        return in(x, z) && y >= LOW && y <= HIGH ? vox[((y - LOW) * SIZE + z + R) * SIZE + x + R] : AIR;
    }

    /** Height of the floor, or {@link #OUT} or {@link #OPEN}. */
    public int floor(int x, int z) {
        return in(x, z) ? ground[x + R][z + R] : OUT;
    }

    /** Floor height for anything that needs a number: the nearest sensible one where there is no floor. */
    public int floorOr(int x, int z, int fallback) {
        int f = floor(x, z);
        return f <= OPEN ? fallback : f;
    }

    public boolean isWet(int x, int z) {
        return in(x, z) && wet[x + R][z + R];
    }

    public static Furniture thing(int m) {
        return m < THINGS ? null : Furniture.values()[(m - THINGS) / 4];
    }

    /** Half a step up from the floor it stands on. */
    public static boolean step(int m) {
        return m >= LIVE_HALF && m < GLIMMER || m >= STEP && m < STEP + 4 || m >= OAK_STEP && m < SLATE_STEP + 4;
    }

    public static boolean solid(int m) {
        if (m >= THINGS) return thing(m).solid();
        return m != AIR && !(m >= GLIMMER && m < GLIMMER + 16) && m != LIQUID && m != SHALLOW && !(m >= CANDLES && m < BELL) && !step(m);
    }

    /** Whether something else can be put here without taking anything away. */
    private boolean empty(int x, int y, int z) {
        int m = at(x, y, z);
        return m == AIR || m == CRACK || m == SHALLOW;
    }

    /** Dry floor with room to stand on it. */
    public boolean walkable(int x, int z) {
        int f = floor(x, z);
        return f > OPEN && !isWet(x, z) && !solid(at(x, f, z)) && !solid(at(x, f + 1, z));
    }

    /** Whether there is something to land on below this point. A floor may have another one under it, where a walkway crosses a pit. */
    public boolean ground(int x, int y, int z) {
        for (int k = Math.min(y, HIGH); k >= LOW; k--) if (solid(at(x, k, z))) return true;
        return false;
    }

    /** Open floor on every side, level enough to walk off. */
    private boolean roomy(int x, int z) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (!walkable(x + a, z + b) || Math.abs(floor(x + a, z + b) - floor(x, z)) > 1) return false;
        return true;
    }

    private Set<Integer> wide;

    /** Whether even the biggest enemy can be put down here: there is room for it, and it could walk from here to a door. */
    public boolean berth(int x, int z) {
        if (!roomy(x, z)) return false;
        if (wide == null) wide = wayOut();
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int y = floor(x, z) - 1; y <= floor(x, z) + 1; y++) if (wide.contains(key(x - a, y, z - b))) return true;
        return false;
    }

    private static int key(int x, int y, int z) {
        return ((x + 32) * 64 + y + 20) * 64 + z + 32;
    }

    /** Everywhere that something two blocks wide and three high can get to from the doors, under the walkways as well as on them. */
    private Set<Integer> wayOut() {
        Set<Integer> seen = new HashSet<Integer>();
        Deque<int[]> open = new ArrayDeque<int[]>();
        for (int d = 0; d < 4; d++) if (room.doors[d]) open.add(new int[]{Room.DX[d] * (hx - 2), 0, Room.DZ[d] * (hz - 2)});
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (!seen.add(key(c[0], c[1], c[2]))) continue;
            for (int d = 0; d < 4; d++) {
                int x = c[0] + Room.DX[d], z = c[2] + Room.DZ[d];
                for (int y = c[1] + 1; y >= c[1] - 1; y--)
                    if (fits(x, y, z, true) && (y <= c[1] || fits(c[0], y, c[2], false))) {
                        open.add(new int[]{x, y, z});
                        break;
                    }
            }
        }
        return seen;
    }

    private boolean fits(int x, int y, int z, boolean standing) {
        boolean ground = !standing;
        for (int a = 0; a < 2; a++)
            for (int b = 0; b < 2; b++) {
                for (int k = 0; k < 3; k++) if (solid(at(x + a, y + k, z + b)) || at(x + a, y + k, z + b) == LIQUID) return false;
                int under = at(x + a, y - 1, z + b);
                if (standing && under == LIQUID) return false;
                ground |= solid(under) || step(under);
            }
        return ground;
    }

    // ---- drawing

    void put(int x, int y, int z, int m) {
        if (in(x, z) && y >= LOW && y <= HIGH) vox[((y - LOW) * SIZE + z + R) * SIZE + x + R] = (short) m;
    }

    private int tx(int u, int v) {
        int w = flip ? -v : v;
        return turn == 0 ? u : turn == 1 ? -w : turn == 2 ? -u : w;
    }

    private int tz(int u, int v) {
        int w = flip ? -v : v;
        return turn == 0 ? w : turn == 1 ? u : turn == 2 ? -w : -u;
    }

    void cell(int u, int v, int h) {
        int x = tx(u, v), z = tz(u, v);
        if (Math.abs(x) > hx || Math.abs(z) > hz) return;
        ground[x + R][z + R] = h;
        wet[x + R][z + R] = deck[x + R][z + R] = false;
        skin[x + R][z + R] = FLOOR;
    }

    void skin(int u, int v, int m) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) skin[x + R][z + R] = m;
    }

    void step(int u, int v) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) steps[x + R][z + R] = true;
    }

    private void drown(int u, int v, int level) {
        int x = tx(u, v), z = tz(u, v);
        if (floor(x, z) == OUT) return;
        ground[x + R][z + R] = open ? OPEN : level;
        wet[x + R][z + R] = !open;
    }

    private void gap(int u, int v) {
        int x = tx(u, v), z = tz(u, v);
        if (floor(x, z) != OUT) ground[x + R][z + R] = OPEN;
    }

    void span(int u, int v, int h, int m) {
        cell(u, v, h);
        int x = tx(u, v), z = tz(u, v);
        if (!in(x, z)) return;
        deck[x + R][z + R] = true;
        skin[x + R][z + R] = m;
    }

    int h(int u, int v) {
        return floor(tx(u, v), tz(u, v));
    }

    void top(int u, int v, int y) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) roof[x + R][z + R] = y;
    }

    void set(int u, int y, int v, int m) {
        int x = tx(u, v), z = tz(u, v), f = floor(x, z);
        // Once the floor is settled, nothing may stand where it would be in the way.
        if (settled && solid(m) && f > OPEN && (y == f || y == f + 1) && walkable(x, z) && (nearDoor(x, z) || cuts(x, z))) return;
        put(x, y, z, m);
    }

    /** Places something on the floor, if there is a floor. */
    private void on(int u, int v, int m) {
        int f = h(u, v);
        if (f > OPEN && !isWet(tx(u, v), tz(u, v))) set(u, f, v, m);
    }

    /** A pier: moulded foot, shaft and head. One block wide it is a turned shaft, wider it is masonry. */
    private void column(int u, int v, int radius, int height, int m) {
        for (int a = -radius; a <= radius; a++)
            for (int b = -radius; b <= radius; b++) {
                if (radius > 1 && Math.abs(a) == radius && Math.abs(b) == radius) continue;
                int f = h(u + a, v + b);
                if (f <= OPEN) continue;
                for (int y = f; y < height; y++) {
                    boolean foot = y == f, head = y == height - 1;
                    if (radius == 0 && m == PILLAR && act != 1) set(u, y, v, thing(foot ? Furniture.SHAFT_BASE : head ? Furniture.SHAFT_CAP : Furniture.SHAFT, 0));
                    else if (radius == 0 && m == PILLAR) set(u, y, v, foot ? PLINTH : head ? CORNICE : STANCHION);
                    else set(u + a, y, v + b, foot ? PLINTH : y == f + 1 && m == PILLAR ? LOW_WALL : head ? CORNICE : m);
                }
            }
    }

    private void hang(int u, int v, int from, int to, int m) {
        for (int y = from; y > to; y--) set(u, y, v, ROPE);
        set(u, to, v, m);
    }

    private void chain(int u, int v, int from, int to, Furniture end) {
        for (int y = from; y > to; y--) set(u, y, v, thing(Furniture.CHAIN, 0));
        set(u, to, v, thing(end, rand.nextInt(4)));
    }

    /** Facing is given in plan directions: 0 towards -v, 1 towards +u, 2 towards +v, 3 towards -u. */
    private int thing(Furniture f, int facing) {
        return THINGS + f.ordinal() * 4 + turned(facing);
    }

    private int turned(int facing) {
        int du = Room.DX[facing & 3], dv = Room.DZ[facing & 3], x = tx(du, dv), z = tz(du, dv);
        return z < 0 ? 0 : x > 0 ? 1 : z > 0 ? 2 : 3;
    }

    private void fix(int u, int y, int v, Furniture f, int facing) {
        set(u, y, v, thing(f, facing));
    }

    /** A timber along u or v, whichever way the two ends lie. */
    private void beam(int u0, int v0, int u1, int v1, int y) {
        timber(u0, v0, u1, v1, y, BEAM_X, BEAM_Z);
    }

    private void girder(int u0, int v0, int u1, int v1, int y) {
        timber(u0, v0, u1, v1, y, GIRDER_X, GIRDER_Z);
    }

    private void timber(int u0, int v0, int u1, int v1, int y, int alongX, int alongZ) {
        int du = Integer.signum(u1 - u0), dv = Integer.signum(v1 - v0), n = Math.max(Math.abs(u1 - u0), Math.abs(v1 - v0));
        for (int i = 0; i <= n; i++) set(u0 + du * i, y, v0 + dv * i, tx(du, dv) != 0 ? alongX : alongZ);
    }

    void post(int u, int v, int from, int to, int m) {
        for (int y = from; y <= to; y++) set(u, y, v, m);
    }

    /**
     * A bell too big to be one block, with its mouth at the given point.
     *
     * @param tilt  radians it leans over towards u
     * @param chip  how much of the lip is missing, from 0 to 1
     * @param cover true for a solid mass, false for a hollow shell
     */
    private Casting bell(double u0, double y0, double v0, double radius, double height, double tilt, double chip, boolean cover, int metal) {
        double cos = Math.cos(tilt), sin = Math.sin(tilt);
        int reach = (int) Math.ceil(Math.max(radius, height)) + 2;
        for (int u = (int) u0 - reach; u <= u0 + reach; u++)
            for (int v = (int) v0 - reach; v <= v0 + reach; v++)
                for (int y = (int) y0 - reach; y <= y0 + reach; y++) {
                    double a = u - u0, b = y + .5 - y0, c = v - v0;
                    double axial = b * cos + a * sin, side = a * cos - b * sin;
                    double t = axial / height, r = Math.sqrt(side * side + c * c);
                    if (t < 0 || t > 1) continue;
                    double edge = radius * Casting.profile(t);
                    if (r > edge + .2 || !cover && r < edge - .75 && t < .93) continue;
                    if (at(tx(u, v), y, tz(u, v)) == AIR) set(u, y, v, BARRIER);
                }
        Casting k = new Casting();
        k.x = (turn & 1) == 0 ? (turn == 0 ? u0 : -u0) : (turn == 1 ? -1 : 1) * (flip ? -v0 : v0);
        k.z = (turn & 1) == 1 ? (turn == 1 ? u0 : -u0) : (turn == 0 ? 1 : -1) * (flip ? -v0 : v0);
        k.y = y0;
        k.radius = radius;
        k.height = height;
        k.tilt = tilt;
        k.lean = Math.atan2(tz(1, 0), tx(1, 0));
        k.chip = chip;
        k.metal = metal;
        castings.add(k);
        return k;
    }

    // ---- for the living city

    /** From plan directions to the world's. */
    int wx(int u, int v) {
        return tx(u, v);
    }

    int wz(int u, int v) {
        return tz(u, v);
    }

    /** Room to put something solid down: level floor all round it, and nobody's way in. */
    boolean clear(int u, int v, int r) {
        int f = h(u, v);
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
            int x = tx(u + a, v + b), z = tz(u + a, v + b);
            if (h(u + a, v + b) != f || !walkable(x, z) || nearDoor(x, z) || step(at(x, f, z))) return false;
        }
        return r > 0 || !cuts(tx(u, v), tz(u, v));
    }

    boolean busy(int u, int v) {
        int x = tx(u, v), z = tz(u, v);
        return !in(x, z) || busy[x + R][z + R] || nearDoor(x, z) || step(at(x, floor(x, z), z));
    }

    int skinOf(int u, int v) {
        int x = tx(u, v), z = tz(u, v);
        return in(x, z) ? skin[x + R][z + R] : 0;
    }

    /** Nothing else is to be put here. */
    void keep(int u, int v) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) busy[x + R][z + R] = true;
    }

    /** On the floor, in plan directions. */
    Prop prop(Prop.Sort s, int u, double y, int v, float yaw, float size) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) busy[x + R][z + R] = true;
        return propAt(s, x, y, z, yaw, size);
    }

    /** Anywhere, in the world's own directions. */
    Prop propAt(Prop.Sort s, double x, double y, double z, float yaw, float size) {
        Prop p = new Prop(s, x, y, z, yaw, size, rand.nextInt(100000));
        p.tx = x;
        p.ty = y;
        p.tz = z;
        props.add(p);
        return p;
    }

    boolean doorway(int x, int z) {
        for (int d = 0; d < 4; d++) if (room.doors[d] && x * Room.DX[d] + z * Room.DZ[d] > 0 && Math.abs(x * Room.DZ[d]) + Math.abs(z * Room.DX[d]) <= 5) return true;
        return false;
    }

    void doors() {
        for (int d = 0; d < 4; d++) if (room.doors[d] && !room.hidden[d]) propAt(Prop.Sort.VALVE, Room.DX[d] * (hx + 1), 0, Room.DZ[d] * (hz + 1), 180 + d * 90, 1);
    }

    private static double dist(double u, double v) {
        return Math.sqrt(u * u + v * v);
    }

    private void draw() {
        int L = room.shape.length, W = room.shape.width;
        switch (room.shape) {
            case WELL: well(); break;
            case DROWNED_NAVE: nave(L, W); break;
            case FALLEN_BELL: fallenBell(); break;
            case BURIAL_STAIR: burialStair(L, W); break;
            case RINGING_TOWER: ringingTower(); break;
            case CASTING_PIT: castingPit(L); break;
            case RUNNERS: runners(L, W); break;
            case LADLE: ladle(L); break;
            case MOULD_YARD: mouldYard(L, W); break;
            case WEIGHHOUSE: weighhouse(L, W); break;
            case BELL_FRAME: bellFrame(L); break;
            case STRIKE_WHEEL: strikeWheel(L); break;
            case STANDING_WAVE: standingWave(L); break;
            case SPIRE: spire(L); break;
            case FALLEN_ROOF: fallenRoof(L, W); break;
            case GRAVE_BOWL: graveBowl(L); break;
            case POURING_FLOOR: pouringFloor(L); break;
            case INSIDE_THE_BELL: insideTheBell(L); break;
            case SHAFT: shaft(L); break;
            case APSE: apse(L, W); break;
            case FONT: font(L); break;
            case COUNTING_ROOM: countingRoom(L, W); break;
            case CUPOLA: cupola(L); break;
            case HOLLOW: hollow(L); break;
            default:
                if (!room.shape.city()) {
                    askew(L);
                    break;
                }
                grown = Grown.of(this, rand);
                grown.plan();
        }
    }

    // ---- the undercroft

    /** They were raising her. Two ramps wind down to where the bell went through, and the windlass still stands over the hole. */
    private void well() {
        bays = new int[]{LAMP, ROPES, SHELVES, BLANK};
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                double d = dist(u, v);
                if (d > 16.4) continue;
                double around = (Math.atan2(v, u) / Math.PI + 2.25) % 1;
                cell(u, v, d > 11.6 ? 0 : d > 6.6 ? -1 - (int) (around * 5) : -6);
                if (d > 6.6 && d <= 11.6) {
                    step(u, v);
                    skin(u, v, d < 7.6 || d > 10.6 ? TILE : PATH);
                } else if (d <= 6.6) skin(u, v, d < 4.6 || rand.nextInt(3) > 0 ? DIRT : ROCK);
                if (Math.abs(d - 12) < .5) skin(u, v, TILE);
                top(u, v, d < 3.4 + Math.sin(Math.atan2(v, u) * 3 + 1) * .7 ? SKY : (int) (13 - d * d / 38));
            }
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * (i + .5) / 8;
            if (i % 4 == 0 || i % 4 == 3) column((int) Math.round(Math.cos(a) * 13), (int) Math.round(Math.sin(a) * 13), 0, 9, PILLAR);
        }
        bell(-1.2, -6.2, 0, 4.1, 6, .42, .22, true, Casting.GREEN);
        focus(4, 4);
    }

    private void wellStory() {
        // The windlass: two trestles on the rim, a beam between them and the hauling rope, still tight.
        for (int s = -1; s <= 1; s += 2) {
            for (int v = -1; v <= 1; v += 2) if (h(12 * s, 2 * v) == 0) post(12 * s, 2 * v, 0, 6, POST);
            beam(12 * s, -3, 12 * s, 3, 7);
        }
        beam(-13, 0, 13, 0, 8);
        beam(-9, -1, 9, -1, 8);
        for (int y = 7; y > 0; y--) set(1, y, 0, ROPE);
        for (int y = 9; y <= HIGH; y++) set(1, y, 0, ROPE);
        fix(0, 9, 0, Furniture.BELL_WHEEL, 0);
        scaffold(5, -3, 3, 2);
        scaffold(5, -4, 2, 0);
        stand(-4, 4, Furniture.SPADES, 2);
        stand(3, 5, Furniture.BUCKET);
        stand(-2, 5, Furniture.ROPE_COIL);
        stand(4, 1, Furniture.LETTERED_SHARD, 3);
        stand(-5, -3, Furniture.LETTERED_SHARD, 1);
        stand(0, -5, Furniture.WREATH);
        strew(CANDLES, -1, 5, 2, 3);
        strew(SHARDS, 0, 0, 6, 5);
        puddle(3, -5, 1.8);
        cracks(-1, 0, 7, 7);
        office();
        lodge();
        shrine();
    }

    /** The nave has sunk to the ankle. They kept holding services until the third hymn. */
    private void nave(int L, int W) {
        bays = new int[]{WINDOWS, LAMP, WINDOWS, BOARDS};
        int fall = 6 + rand.nextInt(3);
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                int av = Math.abs(v), au = Math.abs(u);
                if (av > 9 && au > 12 - (av - 9)) continue;
                boolean stair = au <= 2;
                int h = av >= 6 || au >= 13 ? 0 : stair ? Math.max(-2, av - 6) : au >= 12 ? -1 : -2;
                cell(u, v, h);
                if (stair || au >= 12) step(u, v);
                if (h == -2) skin(u, v, av <= 1 ? (u + v & 1) == 0 && au > 3 && au % 4 == 0 ? GRAVE : PATH : FLOOR);
                if (av == 6 || au == 13 && av < 6) skin(u, v, TILE);
                if (h == 0 && av > 7 && au % 6 == 2 && av == 8) skin(u, v, GRAVE);
                if (h == -2 && av == 5 && au > 4 && au < 11 && rand.nextInt(3) > 0) drown(u, v, -2);
                boolean rib = au % 4 == 3;
                top(u, v, (av <= 5 ? 13 - v * v / 7 : 8 - (av - 6) / 3) - (rib ? 1 : 0));
            }
        for (int u = -11; u <= 11; u++) {
            if (Math.abs(u) % 4 != 3) continue;
            for (int s = -1; s <= 1; s += 2) if (s < 0 || Math.abs(u - fall) > 2) column(u, 6 * s, 0, 9, PILLAR);
        }
        // The fall: a slope of masonry under an open bay.
        for (int u = fall - 5; u <= fall + 5; u++)
            for (int v = 2; v <= W; v++) {
                double d = dist(u - fall, (v - 9) * .8) + rand.nextDouble() * .8;
                if (d > 5 || h(u, v) == OUT) continue;
                cell(u, v, Math.max(h(u, v), (int) Math.round(3.4 - d)));
                skin(u, v, rand.nextInt(4) == 0 ? CARVED : ROCK);
                step(u, v);
                if (d < 3.2) top(u, v, SKY);
            }
        focus(0, 0);
        mark = fall;
    }

    /** Something a plan worked out while being drawn and needs again to finish the story. */
    private int mark;

    private void naveStory() {
        for (int u = -11; u <= 11; u++) for (int v = -4; v <= 4; v++) {
            int x = tx(u, v), z = tz(u, v);
            if (h(u, v) == -2 && !isWet(x, z) && at(x, -2, z) == AIR && !nearDoor(x, z)) put(x, -2, z, SHALLOW);
        }
        // Pews in rows, facing the same way they always did. Some have floated.
        for (int u = -10; u <= 10; u += 2)
            for (int s = -1; s <= 1; s += 2) {
                if (Math.abs(u) < 4 || Math.abs(u - mark) < 3 && s > 0) continue;
                for (int v = 2; v <= 4; v++) if (h(u, v * s) == -2) {
                    int roll = rand.nextInt(12);
                    if (roll > 2) stand(u, v * s, Furniture.PEW, 1);
                    else if (roll == 0) stand(u, v * s, Furniture.PEW_FALLEN);
                }
            }
        for (int s = -1; s <= 1; s += 2) {
            chain(-5 * s, 0, 12, 7, Furniture.CANDLE_HOOP);
            chain(-9 * s, 0, 12, 7, Furniture.CANDLE_HOOP);
            stand(3, 4 * s, Furniture.CANDLESTICK);
            stand(-3, 4 * s, Furniture.CANDLESTICK);
        }
        for (int u = -11; u <= 11; u += 8) if (h(u, -7) == 0 && at(tx(u, -7), 0, tz(u, -7)) == AIR) stand(u, -7, u == -3 ? Furniture.LECTERN : Furniture.TALLOW, 2);
        // The aisles were lit for people who had to find their own way out.
        for (int u = -9; u <= 9; u += 6) for (int s = -1; s <= 1; s += 2) {
            if (s > 0 && Math.abs(u - mark) < 4) continue;
            chain(u, 9 * s, 6, 4, Furniture.CANDLE_HOOP);
            stand(u + 2, 11 * s, Furniture.TALLOW, s > 0 ? 0 : 2);
        }
        for (int s = -1; s <= 1; s += 2) for (int v = -3; v <= 3; v += 6) stand(14 * s, v, Furniture.CANDLESTICK);
        bellRope(-1, 7, 7);
        stand(mark, 6, Furniture.LETTERED_SHARD, 0);
        strew(SHARDS, mark, 5, 4, 5);
        strew(CANDLES, mark - 1, 4, 2, 3);
        strew(Furniture.REEDS, 8, -5, 4, 5);
        strew(Furniture.REEDS, -8, 5, 4, 5);
        porch();
        shrine();
        office();
    }

    /** She came through the roof in the middle of a service and lies where she stopped. */
    private void fallenBell() {
        bays = new int[]{BLANK, LAMP, NICHE};
        double p = rand.nextDouble() * 6, q = rand.nextDouble() * 6;
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                double a = Math.atan2(v, u), d = dist(u, v), rim = 15.4 + Math.sin(a * 4 + p) * .9;
                if (d > rim) continue;
                double crack = Math.abs(v - 3 * Math.sin(u * .28 + p) - u * .25), wide = 1.1 + 1.5 * Math.abs(Math.sin(u * .5 + q));
                cell(u, v, crack < 5 ? -1 : d > 12 && crack > 9 ? 1 : 0);
                step(u, v);
                if (crack < wide + 1.4) skin(u, v, rand.nextInt(3) == 0 ? ROCK : DIRT);
                else if (Math.abs(d - 11.5) < .6) skin(u, v, TILE);
                boolean bridge = Math.abs(Math.abs(u) - 10) <= 1;
                if (crack < wide && !bridge) drown(u, v, -1);
                double hole = dist(u - 1, v) + Math.sin(a * 5) * .8;
                top(u, v, hole < 5.4 ? SKY : hole < 7 ? 14 : 10 + (int) (Math.sin(u * .7 + p) + Math.sin(v * .6 + q)));
            }
        bell(-6, 2.6, 0, 6.4, 10.5, 1.35, .24, false, Casting.GREEN);
        for (int i = 0; i < 5; i++) {
            int u = rand.nextInt(21) - 10, v = rand.nextInt(21) - 10;
            if (dist(u, v) > 9) boulder(u, v);
        }
        focus(-9, 0);
    }

    private void fallenBellStory() {
        // What she fell on.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
            stand(-4 + i * 3, 8 * s, i % 2 == 0 ? Furniture.PEW_FALLEN : Furniture.PEW, 1);
            stand(-4 + i * 3, 9 * s, Furniture.PEW, 1);
        }
        for (int i = 0; i < 3; i++) {
            int u = 6 - i * 5, v = i % 2 == 0 ? -4 : 4;
            for (int y = 13 + rand.nextInt(6); y <= HIGH; y++) set(u, y, v, ROPE);
        }
        // The parish has been coming here since, one at a time.
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * (.62 + i * .095);
            int u = -5 + (int) Math.round(Math.cos(a) * 8), v = (int) Math.round(Math.sin(a) * 8);
            stand(u, v, i % 3 == 0 ? Furniture.TALLOW : i % 3 == 1 ? Furniture.WREATH : Furniture.CANDLESTICK, 0);
        }
        stand(-11, 5, Furniture.LETTERED_SHARD, 1);
        stand(-10, -6, Furniture.LETTERED_SHARD, 0);
        stand(9, 6, Furniture.CLAPPER, 1);
        strew(SHARDS, 0, 0, 12, 9);
        strew(CANDLES, -8, 0, 3, 4);
        cracks(0, 0, 9, 12);
        porch();
        shrine();
        lodge();
    }

    /** Five terraces of graves, and a sexton who dug the last few without being told whose they were. */
    private void burialStair(int L, int W) {
        bays = new int[]{NICHE, LAMP, NICHE, TALLY};
        int a = 5 + rand.nextInt(3), b = rand.nextInt(5) - 2;
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(u) + Math.abs(v) > L + W - 5) continue;
                double w = u + 2.2 * Math.sin(v * .33 + a);
                int h = w < -10 ? -4 : w < -4 ? -2 : w < 4 ? 0 : w < 10 ? 2 : 4;
                cell(u, v, h);
                top(u, v, dist(u - 8, v + 7) < 2.3 || dist(u + 8, v - 7) < 2.3 ? SKY : 9 + Math.max(0, h) + (int) Math.round(1.5 * Math.cos(v * .3)));
                skin(u, v, Math.sin(u * .9) + Math.sin(v * .7 + a) > .5 ? DIRT : FLOOR);
            }
        // Where one terrace meets the next: stairs in some places, a wall with coffins in it in the rest.
        int[][] stair = {{-a - 4, -a}, {b - 2, b + 2}, {a, a + 4}};
        int[][] h0 = new int[2 * L + 1][2 * W + 1];
        for (int u = -L; u <= L; u++) for (int v = -W; v <= W; v++) h0[u + L][v + W] = h(u, v);
        for (int u = -L; u < L; u++)
            for (int v = -W; v <= W; v++) {
                int low = h0[u + L][v + W], up = h0[u + 1 + L][v + W];
                if (low == OUT || up == OUT || up <= low) continue;
                boolean way = false;
                for (int i = (low / 2 + 4) % 2; i < 3; i += 2) way |= v >= stair[i][0] && v <= stair[i][1];
                if (way) {
                    cell(u, v, low + 1);
                    step(u, v);
                    step(u - 1, v);
                    skin(u, v, PATH);
                } else if (Math.floorMod(v, 4) == 1) set(u, low, v, COFFIN);
                else if (Math.floorMod(v, 8) == 3) set(u, low, v, CANDLES);
                skin(u + 1, v, TILE);
            }
        focus(0, 0);
    }

    private void burialStory() {
        int stones = 0;
        for (int u = -14; u <= 14; u += 3)
            for (int v = -13; v <= 13; v += 3) {
                int x = tx(u, v), z = tz(u, v);
                if (h(u, v) <= OPEN || h(u, v) % 2 != 0 || h(u - 1, v) != h(u, v) || dist(u, v) < 3.5 || rand.nextInt(5) < 2 || at(x, h(u, v), z) != AIR) continue;
                if (!stand(u, v, rand.nextInt(3) == 0 ? Furniture.HEADSTONE_LEANING : rand.nextInt(6) == 0 ? Furniture.TOMB : Furniture.HEADSTONE, 3)) continue;
                skinned(u - 1, v, GRAVE);
                if (++stones % 3 == 0) stand(u - 1, v, stones % 2 == 0 ? Furniture.WREATH : Furniture.TALLOW, 3);
            }
        // The way in from the top is cut straight through other people.
        for (int u = 5; u <= 14; u++) for (int s = -1; s <= 1; s += 2) {
            int low = h(u, 2 * s);
            if (low <= OPEN || h(u, 3 * s) - low < 2) continue;
            if (u % 3 == 0) set(u, low, 3 * s, COFFIN);
            else if (u % 3 == 1 && h(u, 3 * s) - low > 2) set(u, low + 1, 3 * s, CANDLES);
        }
        // The one still being dug.
        for (int i = -1; i <= 1; i++) stand(-2 + i, 9, i == 0 ? Furniture.SPADES : Furniture.SILT, 0);
        stand(-1, 8, Furniture.BOOTS, 1);
        stand(0, 9, Furniture.BUCKET);
        strew(Furniture.REEDS, -12, 0, 3, 5);
        puddle(-12, -3, 2.4);
        puddle(-13, 5, 2);
        lodge();
        shrine();
        office();
    }

    /** Changes the surface of a floor that is already laid. */
    private void skinned(int u, int v, int m) {
        int f = h(u, v), x = tx(u, v), z = tz(u, v);
        if (f > OPEN && !isWet(x, z) && !deck[x + R][z + R]) set(u, f - 1, v, m);
    }

    /** Eight ropes, eight ringers. The passage round the tower is where they hung their coats. */
    private void ringingTower() {
        bays = new int[]{COATS, LAMP, BOARDS, ROPES};
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                double d = dist(u, v);
                int oct = Math.max(Math.max(Math.abs(u), Math.abs(v)), (int) Math.round((Math.abs(u) + Math.abs(v)) * .72));
                if (oct > 16) continue;
                cell(u, v, d < 7.4 ? 1 : 0);
                step(u, v);
                if (d < 7.4) skin(u, v, d > 5.6 ? TILE : d < 1.6 ? ACCENT : Math.abs(d - 3.5) < .6 ? PATH : PLANK);
                else skin(u, v, oct == 11 ? PATH : oct == 15 || oct == 9 ? TILE : FLOOR);
                top(u, v, d < 3.4 ? SKY : d < 5.6 ? 23 : 7 - Math.abs(oct - 11) / 3);
                boolean drum = d >= 5.6 && d < 7.4 && Math.min(Math.abs(u), Math.abs(v)) > 2;
                if (drum) for (int y = 1; y < 24; y++) set(u, y, v, y == 1 ? PLINTH : y < 4 ? LOW_WALL : y == 4 || y == 12 || y == 19 ? CARVED : y == 22 ? CORNICE : WALL);
                else if (d >= 5.6 && d < 7.4) for (int y = 6; y < 24; y++) set(u, y, v, y == 6 ? CARVED : y == 12 || y == 19 ? CARVED : y == 22 ? CORNICE : WALL);
            }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            column((int) Math.round(Math.cos(a + .39) * 15), (int) Math.round(Math.sin(a + .39) * 15), 1, 7, PILLAR);
        }
        focus(0, 0);
    }

    private void ringingStory() {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4, k = a + .39;
            int u = (int) Math.round(Math.cos(a) * 3.5), v = (int) Math.round(Math.sin(a) * 3.5);
            if (i % 2 == 0) bellRope(u, v, 20);
            else {
                for (int y = 20; y > 13 - i; y--) set(u, y, v, ROPE);
                set(u, 13 - i, v, BELL);
            }
            // The frame above, with the wheels that turn the bells.
            if (i % 2 == 0) fix(u, 18, v, Furniture.BELL_WHEEL, i / 2 % 2);
            int cu = (int) Math.round(Math.cos(k) * 9), cv = (int) Math.round(Math.sin(k) * 9);
            stand(cu, cv, i % 2 == 0 ? Furniture.CANDLESTICK : Furniture.BENCH, Math.abs(cu) > Math.abs(cv) ? cu > 0 ? 1 : 3 : cv > 0 ? 2 : 0);
        }
        beam(-5, 1, 5, 1, 21);
        beam(-5, -1, 5, -1, 21);
        beam(1, -5, 1, 5, 22);
        beam(-1, -5, -1, 5, 22);
        ringersBench();
        ringersBench();
        scene(4, 0, 0, 0, HANDBELLS, 0, 1, 0, 0, Furniture.BARREL, 0, -1, 0, 0, Furniture.DESK, 0, -1, 1, 0, Furniture.STOOL, 2, 0, 0, 2, Furniture.NOTICE, 0, 2, 0, 0, Furniture.LADDER, 0);
        porch();
        strew(CANDLES, 0, 0, 13, 5);
    }

    // ---- the casting floor

    /** The mould for the next bell, ready since the last one failed. Nobody would give the order to pour. */
    private void castingPit(int L) {
        bays = new int[]{FURNACES, PIPES, LAMP, SHELVES};
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                int au = Math.abs(u), av = Math.abs(v);
                if (au + av > 27) continue;
                boolean pit = au <= 10 && av <= 10 && au + av <= 17;
                cell(u, v, pit ? -5 : 0);
                if (pit) skin(u, v, rand.nextInt(5) == 0 ? ROCK : DIRT);
                else if (au <= 11 && av <= 11 && au + av <= 19) skin(u, v, TILE);
                top(u, v, 11 + (Math.floorMod(u, 8) < 4 ? 1 : 0));
            }
        bell(-3, -5, 4, 4.3, 7.6, 0, 0, true, Casting.CLAY);
        // A mould has to be kept warm until the pour. Somebody still banks the fires round the foot of it.
        for (int[] f : new int[][]{{-5, -1}, {-3, -1}, {-1, -1}, {2, 3}, {2, 5}}) if (h(f[0], f[1]) == -5) drown(f[0], f[1], -5);
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i <= 5; i++)
                for (int w = 0; w < 3; w++) {
                    // Stairs hug the pit wall on opposite sides.
                    int u = s * (5 - i), v = s * (-10 + w);
                    cell(u, v, -i);
                    step(u, v);
                    skin(u, v, TILE);
                }
        for (int u = -11; u <= 11; u++) for (int v = -4; v <= -2; v++) span(u, v, 0, BARS);
        for (int v = -4; v <= 11; v++) for (int u = 4; u <= 6; u++) span(u, v, 0, BARS);
        for (int u = -L; u <= -8; u++) {
            if (Math.abs(u + 12) <= 1) continue;
            cell(u, 4, 0);
            drown(u, 4, 0);
        }
        focus(5, -3);
    }

    private void castingStory() {
        // The crane that would have lifted it out, and the box the metal should have run into.
        for (int s = -1; s <= 1; s += 2) if (h(-3, 12 * s) == 0) post(-3, 12 * s, 0, 9, STANCHION);
        girder(-3, -13, -3, 13, 10);
        chain(-3, 4, 9, 5, Furniture.HOOK);
        chain(-3, -7, 9, 3, Furniture.HOOK);
        chain(5, 4, 10, 6, Furniture.CANDLE_HOOP);
        chain(-9, -9, 10, 6, Furniture.CANDLE_HOOP);
        chain(9, -9, 10, 6, Furniture.CANDLE_HOOP);
        chain(-9, 11, 10, 6, Furniture.CANDLE_HOOP);
        for (int i = 0; i < 3; i++) set(-7 + i, 0, 4, i == 2 ? SLAB : FIRE);
        scaffold(1, 7, 4, 1);
        scaffold(-7, 0, 3, 3);
        // The far end of the pit is where they sat out the shifts.
        stand(1, -7, Furniture.BENCH, 2);
        stand(0, -7, Furniture.BENCH, 2);
        stand(-1, -7, Furniture.CRUCIBLE);
        stand(-3, -7, Furniture.WORKBENCH, 2);
        stand(-4, -7, Furniture.WORKBENCH, 2);
        stand(-2, -5, Furniture.STOOL);
        stand(0, -5, Furniture.BOOTS, 1);
        stand(2, -6, Furniture.COKE);
        stand(3, 8, Furniture.CRUCIBLE);
        stand(2, 8, Furniture.INGOTS);
        stand(8, 4, Furniture.CANDLESTICK);
        stand(-9, -3, Furniture.CANDLESTICK);
        stand(3, -2, Furniture.LETTERED_SHARD, 1);
        stand(1, 1, Furniture.TROLLEY, 1);
        stand(7, 1, Furniture.BUCKET);
        stand(8, -6, Furniture.LADDER, 3);
        stand(-8, -5, Furniture.SPADES, 1);
        strew(Furniture.INGOTS, 8, 4, 2, 2);
        for (int s = -1; s <= 1; s += 2) {
            stand(13 * s, 9 * s, Furniture.CRUCIBLE);
            stand(12 * s, 10 * s, Furniture.INGOTS);
            stand(9 * s, 13 * s, Furniture.BARREL);
            for (int k = -3; k <= 3; k += 3) if (at(tx(11 * s, k + 8), 0, tz(11 * s, k + 8)) == AIR) stand(12 * s, k * 2, Furniture.CANDLESTICK);
        }
        strew(CANDLES, -3, 0, 4, 4);
        strew(CANDLES, 6, -7, 2, 2);
        founders();
        patternShop();
        office();
    }

    /** The furnace is still running. Nobody has fed it for years. */
    private void runners(int L, int W) {
        bays = new int[]{FURNACES, LAMP, PIPES};
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(v) > W - 3 && Math.floorMod(u + 2, 10) < 3) continue;
                // The charging floor is in two halves, with the way in between them.
                int av = Math.abs(v);
                cell(u, v, u < -10 && av > 3 ? 2 : u <= -10 && av > 2 ? 1 : 0);
                if (u == -10 || u < -10 && av == 3) step(u, v);
                if (u == -11 || Math.floorMod(u, 8) == 0) skin(u, v, TILE);
                top(u, v, 10 + (Math.floorMod(v + W, 10) < 5 ? 2 : 0));
            }
        int from = rand.nextBoolean() ? 1 : -1;
        int[] ends = {-W + 4, -W / 3, W / 4 + 1, W - 4};
        for (int u = -15; u <= -9; u++) for (int v = 4 * from; Math.abs(v - 4 * from) < 2; v++) {
            // A plate over the main channel, or whoever minds the far coke heap could never leave it.
            if (u >= -14 && u <= -12) skin(u, v, ACCENT);
            else drown(u, v, h(u, v));
        }
        for (int e = 0; e < 4; e++) {
            int v = 4 * from, stop = 9 - e % 2 * 4;
            for (int u = -9; u <= stop; u++) {
                // Plated over in the same two places all the way across, wide enough for whoever pushes the moulds about.
                boolean plate = u >= -4 && u <= -2 || u >= 1 && u <= 3;
                if (u > -9 + e * 2 && v != ends[e]) {
                    v += Integer.signum(ends[e] - v);
                    if (plate) skin(u, v - Integer.signum(ends[e] - 4 * from), ACCENT);
                    else drown(u, v - Integer.signum(ends[e] - 4 * from), 0);
                }
                if (plate) skin(u, v, ACCENT);
                else drown(u, v, 0);
            }
            bell(stop + 2, 0, ends[e], 2.1, 3.4, 0, e == 1 ? .4 : 0, true, e == 2 ? Casting.BRONZE : Casting.CLAY);
        }
        for (int s = -1; s <= 1; s += 2) {
            column(-7, s * 10, 1, 9, PILLAR);
            column(6, s * 7, 0, 9, PILLAR);
        }
        focus(0, 0);
        mark = from;
    }

    private void runnersStory() {
        for (int u = -8; u <= 12; u += 5) {
            girder(u, -W() + 1, u, W() - 1, 9);
            if (u % 2 == 0) chain(u, 0, 8, 5, Furniture.CANDLE_HOOP);
            else chain(u, u > 0 ? 6 : -6, 8, 4, Furniture.HOOK);
        }
        // The furnace itself fills the end wall behind the channel.
        for (int v = 4 * mark - 3; v <= 4 * mark + 4; v++) {
            if (h(-15, v) <= OPEN) continue;
            boolean mouth = v >= Math.min(4 * mark, 4 * mark + mark) && v <= Math.max(4 * mark, 4 * mark + mark);
            for (int y = 2; y < 9; y++) if (!mouth || y > 4) set(-16, y, v, y == 5 || y == 8 ? CARVED : BASE);
            if (mouth) for (int y = 2; y < 5; y++) set(-16, y, v, FIRE);
        }
        for (int s = -1; s <= 1; s += 2) {
            stand(-13, 9 * s, Furniture.COKE, s > 0 ? 0 : 2);
            stand(-14, 8 * s, Furniture.BELLOWS, 1);
            stand(-12, 11 * s, Furniture.BARREL);
            stand(3, 11 * s, Furniture.CRUCIBLE);
            stand(4, 12 * s, Furniture.INGOTS);
            stand(13, 2 * s + 3, Furniture.TROLLEY, 3);
        }
        strew(CANDLES, 11, 0, 3, 3);
        strew(SHARDS, 3, 0, 8, 5);
        strew(Furniture.BUCKET, 0, 8, 6, 2);
        founders();
        stokehole();
        patternShop();
    }

    private int W() {
        return room.shape.width;
    }

    /** They tipped it over the floor once. The tide marks are still in the tiers. */
    private void ladle(int L) {
        bays = new int[]{PIPES, LAMP, FURNACES};
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u - 5, v * .9);
                if (dist(u, v) > 18.5) continue;
                int h = d < 6 ? -3 : Math.min(3, (int) ((d - 6) / 2.4) - 2);
                cell(u, v, h);
                step(u, v);
                skin(u, v, h == -3 ? BASE : (d - 6) / 2.4 % 1 < .42 ? TILE : FLOOR);
                if (h == -3 && Math.abs(d - 4) < .5) skin(u, v, ACCENT);
                if (h == -3 && d < 2.4) skin(u, v, SKIN);
                top(u, v, 12 + (d < 7 ? 5 : 0));
            }
        Casting k = bell(5, 4, 0, 4.2, 5, 0, 0, true, Casting.BRONZE);
        k.ladle = true;
        for (int i = 0; i < 9; i += 3) column((int) (Math.cos(i * 2.4) * 13), (int) (Math.sin(i * 2.4) * 13), 0, 11, PILLAR);
        focus(5, 5);
    }

    private void ladleStory() {
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 8; y < 16; y++) set(5, y, 5 * s, thing(Furniture.CHAIN, 0));
            for (int y = 8; y < 16; y++) set(5 + 5 * s, y, 0, thing(Furniture.CHAIN, 0));
        }
        girder(5, -7, 5, 7, 16);
        girder(-1, 0, 11, 0, 16);
        // What missed the moulds ran down the tiers and set there.
        for (int i = 0; i < 14; i++) {
            double a = 2.4 + Math.sin(i * .8) * .16, r = 6 + i * .75;
            skinned(5 + (int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), i < 5 ? SKIN : BRONZE);
            skinned(5 + (int) Math.round(Math.cos(a) * r), 1 + (int) Math.round(Math.sin(a) * r), SKIN);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * .785 + .4;
            int u = 5 + (int) Math.round(Math.cos(a) * 9), v = (int) Math.round(Math.sin(a) * 9.6);
            stand(u, v, i % 4 == 0 ? Furniture.CRUCIBLE : i % 4 == 1 ? Furniture.CANDLESTICK : i % 4 == 2 ? Furniture.INGOTS : Furniture.TROLLEY);
        }
        stand(3, 2, Furniture.BOOTS, 3);
        stand(-6, 3, Furniture.BUCKET);
        for (int i = 0; i < 3; i++) stand(-11, -2 + i * 3, i == 1 ? Furniture.CRUCIBLE : Furniture.BARREL);
        chain(-8, -7, 11, 7, Furniture.CANDLE_HOOP);
        chain(-8, 7, 11, 7, Furniture.CANDLE_HOOP);
        strew(CANDLES, 0, 0, 12, 6);
        founders();
        stokehole();
        lodge();
    }

    /** Every size of bell they ever tried, in clay, left where it set. */
    private void mouldYard(int L, int W) {
        bays = new int[]{SHELVES, LAMP, SHELVES, HANGING};
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(u) > L - 3 && Math.abs(v) > W - 3) continue;
                double heap = Math.sin(u * .4 + variantPhase()) + Math.sin(v * .5);
                cell(u, v, heap > 1.35 ? 1 : 0);
                step(u, v);
                skin(u, v, heap > .6 ? DIRT : heap > .35 ? CLAY : FLOOR);
                top(u, v, dist(u + 4, v) < 2.4 || dist(u - 8, v) < 1.8 ? SKY : 9 + (Math.abs(v) < 5 ? 2 : 0));
            }
        double[][] put = new double[13][];
        int n = 0;
        for (int tries = 0; tries < 200 && n < put.length; tries++) {
            double r = n < 2 ? 3.8 : n < 6 ? 2.6 : 1.5;
            int u = rand.nextInt(2 * L - 7) - L + 4, v = rand.nextInt(2 * W - 7) - W + 4;
            boolean ok = Math.min(Math.abs(u), Math.abs(v)) > r - .5;
            for (int i = 0; i < n; i++) ok &= dist(u - put[i][0], v - put[i][1]) > r + put[i][2] + 2.6;
            if (!ok) continue;
            put[n] = new double[]{u, v, r};
            boolean broken = n == 1 || n == 4;
            int y = h(u, v);
            // A cracked one still has its casting inside.
            bell(u, y, v, r, r * 1.7, broken ? 0 : (rand.nextDouble() - .5) * .12, broken ? .7 : 0, true, Casting.CLAY);
            if (broken) bell(u, y, v, r * .62, r * 1.1, 0, 0, true, Casting.BRONZE);
            n++;
        }
        focus(0, 0);
    }

    private double variantPhase() {
        return room.variant * .8;
    }

    private void mouldStory() {
        for (int s = -1; s <= 1; s += 2) {
            for (int u = -10; u <= 10; u += 5) {
                if (u % 10 == 0) chain(u, s * 6, 8, 5, Furniture.HOOK);
                else chain(u, s * 6, 8, 5, Furniture.CANDLE_HOOP);
            }
            stand(2, 5 * s, Furniture.TROLLEY, 1);
            stand(-6 * s, 2 * s, Furniture.BUCKET);
            stand(5 * s, -3 * s, Furniture.STOOL);
        }
        for (int c = 0; c < castings.size(); c++) if (c % 3 == 0) {
            Casting k = castings.get(c);
            int x = (int) Math.round(k.x), z = (int) Math.round(k.z), r = (int) Math.ceil(k.radius) + 1;
            for (int d = 0; d < 4; d++) if (place(x + Room.DX[d] * r, z + Room.DZ[d] * r, d == 0 ? Furniture.LADDER : d == 1 ? Furniture.BUCKET : d == 2 ? Furniture.CANDLESTICK : Furniture.SPADES, d == 0 ? 2 : d) && c == 0 && d == 2) break;
        }
        strew(CANDLES, 0, 0, 12, 6);
        strew(SHARDS, 0, 0, 12, 4);
        patternShop();
        patternShop();
        founders();
    }

    /** Every bell sold was weighed here first. The last one is still on the pan and the ledger is open at its page. */
    private void weighhouse(int L, int W) {
        bays = new int[]{TALLY, LAMP, SHELVES, TALLY};
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                double a = dist(u + 6, v), b = dist(u - 6, v);
                if (Math.min(dist(u + 8, v), dist(u - 8, v)) > 11.8 && Math.abs(v) > 7) continue;
                int h = a < 3.9 ? -3 : a < 4.9 ? -2 : a < 5.9 ? -1 : b < 3.9 ? 3 : b < 4.9 ? 2 : b < 5.9 ? 1 : 0;
                cell(u, v, h);
                step(u, v);
                if (a < 3.9 || b < 3.9) skin(u, v, a < 1.6 || b < 1.6 || Math.abs(a - 3) < .5 || Math.abs(b - 3) < .5 ? ACCENT : a < 3.9 ? GREEN : BRONZE);
                else if (a < 5.9 || b < 5.9) skin(u, v, TILE);
                top(u, v, 14 - Math.abs(v) / 4);
            }
        for (int s = -1; s <= 1; s += 2) for (int t = -2; t <= 2; t += 4) column(t, 5 * s, 0, 12, PILLAR);
        bell(-7, -3, 0, 2.4, 4, 0, 0, true, Casting.BRONZE);
        focus(0, 0);
    }

    private void weighStory() {
        // The beam, tipped the way of the bell, and the chains that hold the pans.
        for (int u = -11; u <= 11; u++) {
            int y = 9 + Math.round(u * .22f);
            set(u, y, 0, tx(1, 0) != 0 ? GIRDER_X : GIRDER_Z);
            if (Math.abs(u) < 3) set(u, y + 1, 0, ACCENT);
        }
        // It hangs from a trestle, with a leg at each corner so that nobody has to look round one.
        girder(0, -5, 0, 5, 12);
        girder(-2, -5, 2, -5, 12);
        girder(-2, 5, 2, 5, 12);
        post(0, 0, 11, 11, STANCHION);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (i + .5) / 2;
            int u = (int) Math.round(Math.cos(a) * 3.4), v = (int) Math.round(Math.sin(a) * 3.4);
            for (int y = -3; y < 8; y++) set(u - 6, y, v, thing(Furniture.CHAIN, 0));
            for (int y = 3; y < 10; y++) set(u + 6, y, v, thing(Furniture.CHAIN, 0));
        }
        // Not enough weights in the world.
        int[][] pan = {{6, 1}, {7, -1}, {5, -2}, {8, 1}, {4, 1}, {6, -3}};
        for (int i = 0; i < pan.length; i++) stand(pan[i][0], pan[i][1], i % 3 == 2 ? Furniture.INGOTS : Furniture.WEIGHTS);
        stand(-4, 2, Furniture.WEIGHTS);
        stand(0, 2, Furniture.LECTERN, 3);
        stand(-1, -3, Furniture.CANDLESTICK);
        stand(-1, 4, Furniture.CANDLESTICK);
        for (int s = -1; s <= 1; s += 2) {
            stand(3, 7 * s, s > 0 ? Furniture.TROLLEY : Furniture.BARREL);
            chain(-3, 7 * s, 11, 7, Furniture.CANDLE_HOOP);
            chain(5, 7 * s, 11, 8, Furniture.CANDLE_HOOP);
        }
        bellRope(1, -7, 11);
        strew(CANDLES, 0, 7, 4, 3);
        office();
        office();
        founders();
        scene(5, -2, 0, 0, Furniture.WEIGHTS, 0, -1, 0, 0, Furniture.INGOTS, 0, 0, 0, 2, Furniture.PEAL_BOARD, 0, 1, 0, 0, Furniture.WEIGHTS, 0, 2, 0, 0, Furniture.TROLLEY, 1);
    }

    // ---- the belfry, inverted

    /** Timber and bells and nothing underneath. The pigeons never left. */
    private void bellFrame(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                boolean a = Math.abs(u) <= 2 || Math.abs(Math.abs(u) - 13) <= 2, b = Math.abs(v) <= 2 || Math.abs(Math.abs(v) - 13) <= 2;
                if (!a && !b || Math.abs(u) > 15 && Math.abs(v) > 2 || Math.abs(v) > 15 && Math.abs(u) > 2) continue;
                span(u, v, 0, PLANK);
            }
        int gone = rand.nextInt(4);
        for (int s = 0; s < 4; s++) {
            int su = s % 2 * 2 - 1, sv = s / 2 * 2 - 1, y = new int[]{-2, 0, 3, 6}[(s + gone) % 4];
            // The bells hang between the walkways at four different heights. The lowest has its lip a jump below the boards, for anyone who lands on it.
            Casting k = bell(7.5 * su, y, 7.5 * sv, 3.1, 5, 0, s == gone ? .4 : 0, false, s == gone ? Casting.GREEN : Casting.BRONZE);
            k.swings = true;
        }
        focus(0, 0);
        mark = gone;
    }

    private void bellFrameStory() {
        // The frame: posts at the crossings, a ring beam, and headstocks across it carrying the bells.
        for (int s = 0; s < 4; s++) {
            int su = s % 2 * 2 - 1, sv = s / 2 * 2 - 1, y = new int[]{-2, 0, 3, 6}[(s + mark) % 4];
            for (int t = 3; t <= 14; t += 11) {
                post(t * su, 14 * sv, -5, 13, POST);
                post(14 * su, t * sv, -5, 13, POST);
            }
            int bu = (int) Math.round(7.5 * su), bv = (int) Math.round(7.5 * sv);
            for (int k = y + 5; k < 14; k++) set(bu, k, bv, thing(Furniture.CHAIN, 0));
            beam(3 * su, bv, 13 * su, bv, 14);
            fix(bu, y + 7, bv - sv, Furniture.BELL_WHEEL, 1);
            bellRope(2 * su, 2 * sv, 12);
            stand(12 * su, 12 * sv, s % 2 == 0 ? Furniture.BARREL : Furniture.ROPE_COIL);
            stand(14 * su, 12 * sv, Furniture.TALLOW);
            fix(14 * su, 14, 14 * sv, Furniture.NEST, 0);
            fix(3 * su, 15, 3 * sv + sv, Furniture.NEST, s);
        }
        for (int s = -1; s <= 1; s += 2) {
            beam(-14, 14 * s, 14, 14 * s, 13);
            beam(14 * s, -13, 14 * s, 13, 13);
            beam(-13, 3 * s, 13, 3 * s, 14);
            beam(3 * s, -13, 3 * s, 13, 14);
            // Struts under the walk.
            for (int k = -12; k <= 12; k += 6) for (int y = -3; y > -7; y--) set(k, y, 13 * s, y < -5 ? ROPE : POLE);
            for (int k = -11; k <= 11; k += 2) if (Math.abs(k) > 3 && rand.nextInt(3) > 0) {
                int from = 12, to = 6 + rand.nextInt(4);
                for (int y = from; y > to; y--) set(k, y, 14 * s, ROPE);
                set(k, to, 14 * s, BELL);
            }
            stand(2 * s, 12 * s, Furniture.WORKBENCH, s > 0 ? 0 : 2);
            stand(-1 * s, 14 * s, Furniture.BUCKET);
            stand(12 * s, -6 * s, Furniture.CANDLESTICK);
            stand(-12 * s, -4 * s, Furniture.BENCH, s > 0 ? 1 : 3);
            stand(-14 * s, -5 * s, Furniture.BOOTS, 0);
        }
        strew(CANDLES, 0, 0, 14, 8);
        strew(Furniture.NEST, 0, 0, 14, 3);
    }

    /** The striking wheel stopped mid-hour. Its teeth are wide enough to stand on. */
    private void strikeWheel(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                boolean tooth = Math.cos(a * 12) > -.1;
                if (d > (tooth ? 16.4 : 14.4)) continue;
                boolean hub = d < 5.5, rim = d > 10.4;
                double spoke = Math.abs(((a / (Math.PI / 3) + 6.5) % 1) - .5) * (Math.PI / 3) * d;
                if (!hub && !rim && spoke > 1.9) continue;
                cell(u, v, hub ? d < 3.6 ? 2 : 1 : 0);
                step(u, v);
                skin(u, v, Math.abs(d - 12.5) < .5 ? ACCENT : d > 14.4 ? FLOOR : hub ? d < 3.6 ? BRONZE : ACCENT : rim || spoke < .8 ? BRONZE : TILE);
            }
        focus(3, 3);
        Casting k = bell(0, 7, 0, 2.6, 4, 0, 0, false, Casting.BRONZE);
        k.swings = true;
    }

    private void strikeStory() {
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * i / 6 + .26;
            int u = (int) Math.round(Math.cos(a) * 12.4), v = (int) Math.round(Math.sin(a) * 12.4), f = h(u, v);
            if (Math.min(Math.abs(u), Math.abs(v)) <= 2 || f <= OPEN) continue;
            // Lifting pins: one for each stroke of the hour.
            if (i % 2 == 0 && !cuts(tx(u, v), tz(u, v))) for (int y = 0; y < 3; y++) set(u, y, v, y == 2 ? ACCENT : y == 0 ? BRONZE : STANCHION);
            else stand(u, v, i % 4 == 1 ? Furniture.CANDLESTICK : Furniture.TALLOW);
        }
        // The rest of the train stands round it in the dark, and the hour it stopped at.
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (i + .5) / 2;
            int u = (int) Math.round(Math.cos(a) * 19), v = (int) Math.round(Math.sin(a) * 19);
            int f = Math.abs(u) > Math.abs(v) ? u > 0 ? 3 : 1 : v > 0 ? 0 : 2;
            for (int y = -6; y < 7; y++) set(u, y, v, y == -6 || y == 6 ? ACCENT : STANCHION);
            int iu = u + (f == 1 ? 1 : f == 3 ? -1 : 0), iv = v + (f == 2 ? 1 : f == 0 ? -1 : 0);
            fix(iu, i % 2 * 3 - 1, iv, i == 0 ? Furniture.HOUR_PLATE : Furniture.GEAR, f);
            fix(iu, 5, iv, Furniture.GEAR, f);
            for (int y = 7; y < 7 + 4 * i; y++) set(u, y, v, thing(Furniture.CHAIN, 0));
        }
        for (int y = 11; y <= HIGH; y++) set(0, y, 0, y % 6 == 0 ? ACCENT : STANCHION);
        for (int s = -1; s <= 1; s += 2) {
            girder(0, 1 * s, 0, 6 * s, 14);
            for (int y = 13; y > 4; y--) set(0, y, 6 * s, thing(Furniture.CHAIN, 0));
            set(0, 4, 6 * s, BRONZE);
        }
        bellRope(4, 0, 12);
        stand(-3, 2, Furniture.WORKBENCH, 1);
        stand(-2, 3, Furniture.STOOL);
        stand(-3, -2, Furniture.BUCKET);
        stand(2, -4, Furniture.WEIGHTS);
        strew(Furniture.NEST, 0, 0, 13, 2);
        strew(SHARDS, 0, 0, 13, 4);
    }

    /** The floor kept the shape of the last note. Doors are at the still points. */
    private void standingWave(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 16.4 || d < 6.4) continue;
                int h = (int) Math.round(Math.sin(2 * a) * 4);
                cell(u, v, h);
                step(u, v);
                skin(u, v, Math.abs(d - 11.5) < .6 ? ACCENT : d < 7.4 || d > 15.4 ? TILE : (Math.round(d) & 1) == 0 ? FLOOR : PATH);
            }
        Casting k = bell(0, 1, 0, 4.8, 8, 0, .2, false, Casting.GREEN);
        k.swings = true;
        focus(11, 0);
    }

    private void waveStory() {
        for (int y = 9; y <= HIGH; y++) set(0, y, 0, thing(Furniture.CHAIN, 0));
        for (int y = 1; y > -4; y--) set(0, y, 0, y > -3 ? thing(Furniture.CHAIN, 0) : BRONZE);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * i / 8 + .2, r = i % 2 == 0 ? 14.6 : 8;
            int u = (int) Math.round(Math.cos(a) * r), v = (int) Math.round(Math.sin(a) * r);
            // Pews all the way round, looking inward: they came to listen.
            int f = Math.abs(u) > Math.abs(v) ? u > 0 ? 3 : 1 : v > 0 ? 0 : 2;
            stand(u, v, i % 4 == 1 ? Furniture.CANDLESTICK : i % 4 == 3 ? Furniture.TALLOW : i % 8 == 0 ? Furniture.LECTERN : Furniture.PEW, f);
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (i + .5) / 2;
            int u = (int) Math.round(Math.cos(a) * 13), v = (int) Math.round(Math.sin(a) * 13);
            stand(u + 1, v, i % 2 == 0 ? Furniture.HEADSTONE_LEANING : Furniture.PEW_FALLEN);
            stand(u, v - 1, Furniture.WREATH);
        }
        bellRope((int) Math.round(Math.cos(.785) * 8.4), (int) Math.round(Math.sin(.785) * 8.4), 16);
        bellRope((int) Math.round(Math.cos(3.927) * 8.4), (int) Math.round(Math.sin(3.927) * 8.4), 16);
        strew(HANDBELLS, 0, 0, 13, 3);
        strew(SHARDS, 0, 0, 13, 5);
        cracks(9, 0, 5, 7);
    }

    /** The tip of the spire, landed point up. The steeplejack's lunch is still on the leads. */
    private void spire(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 16.2 + Math.sin(a * 4 + 1) * .8) continue;
                int h = Math.max(0, Math.min(6, (int) ((13.5 - d) / 1.7)));
                cell(u, v, h);
                step(u, v);
                boolean rib = Math.abs(Math.sin(a * 4)) < .2;
                skin(u, v, h == 0 ? Math.abs(d - 14.5) < .6 ? TILE : FLOOR : rib ? ACCENT : GRAVE);
                if (d > 8 && d < 13.6 && Math.abs(Math.sin(a * 2 + .8)) > .93) gap(u, v);
            }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (i + .5) / 2;
            column((int) Math.round(Math.cos(a) * 14), (int) Math.round(Math.sin(a) * 14), 1, 3 + rand.nextInt(6), PILLAR);
        }
        focus(2, -2);
    }

    private void spireStory() {
        for (int y = 6; y < 11; y++) set(0, y, 0, y == 6 ? PLINTH : y == 10 ? ACCENT : GREEN);
        fix(0, 11, 0, Furniture.WEATHERCOCK, rand.nextInt(4));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * i / 2 + .4;
            int u = (int) Math.round(Math.cos(a) * 14.4), v = (int) Math.round(Math.sin(a) * 14.4);
            stand(u, v, i == 0 ? Furniture.LETTERED_SHARD : i == 1 ? Furniture.TOMB : i == 2 ? Furniture.HEADSTONE : Furniture.TALLOW);
            stand((int) Math.round(Math.cos(a + .5) * 5), (int) Math.round(Math.sin(a + .5) * 5), i == 0 ? Furniture.STOOL : i == 1 ? Furniture.BUCKET : i == 2 ? Furniture.ROPE_COIL : Furniture.SLATES);
            stand((int) Math.round(Math.cos(a + .2) * 9), (int) Math.round(Math.sin(a + .2) * 9), i % 2 == 0 ? Furniture.CANDLESTICK : Furniture.NEST);
        }
        stand(2, 2, Furniture.BARREL);
        stand(1, 3, Furniture.BOOTS);
        scaffold(-2, 3, 3, 3);
        scaffold(-2, 4, 2, 2);
        // His climbing lines, still made fast to the point.
        for (int s = -1; s <= 1; s += 2) {
            set(s, 10, 0, BEAM_X);
            for (int y = 9; y > h(s, 0); y--) set(s, y, 0, ROPE);
        }
        // The ribs it tore out of the roof on the way in.
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4 + .2;
            int u = (int) Math.round(Math.cos(a) * 12.6), v = (int) Math.round(Math.sin(a) * 12.6), f = h(u, v);
            if (f <= OPEN || Math.min(Math.abs(u), Math.abs(v)) < 3 || cuts(tx(u, v), tz(u, v))) continue;
            post(u, v, f, f + 3 + i % 3 * 2, POST);
        }
        strew(CANDLES, 0, 0, 14, 7);
        strew(Furniture.SLATES, 0, 0, 14, 5);
        strew(SHARDS, 0, 0, 13, 4);
    }

    /** One whole pitch of the church roof, slates and chimneys and holes, and whoever lived up here. */
    private void fallenRoof(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(v) == W && Math.floorMod(u, 5) < 2 || Math.abs(u) == L && Math.abs(v) > 2 && rand.nextBoolean()) continue;
                // Hipped at both ends, so that it is a roof you see from the door and not the side of one.
                cell(u, v, Math.min(4 - Math.abs(v) / 3, Math.max(0, (13 - Math.abs(u)) / 2)));
                step(u, v);
                // Slates, with the boards showing in patches where they slid off.
                double bare = Math.sin(u * .55 + 1) + Math.cos(v * .8 + u * .2);
                skin(u, v, v == 0 ? TILE : Math.abs(u) == 9 ? PLANK : bare > .75 ? DIRT : bare > .45 ? VAULT : GRAVE);
            }
        for (int i = 0; i < 4; i++) {
            int cu = (i % 2 * 2 - 1) * (4 + rand.nextInt(3)) + (i < 2 ? 5 : 0) * (i % 2 * 2 - 1), cv = (i / 2 * 2 - 1) * (6 + rand.nextInt(3));
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) if (dist(u, v) < 1.6 + rand.nextDouble()) gap(cu + u, cv + v);
        }
        for (int s = -1; s <= 1; s += 2) column(s * 6, -s * 4, 1, 8, WALL);
        focus(0, 0);
    }

    private void fallenRoofStory() {
        for (int s = -1; s <= 1; s += 2) {
            // Chimneys, with pots, and a nest in one.
            int cu = s * 6, cv = -s * 4;
            set(cu, 7, cv, s > 0 ? CORNICE : ACCENT);
            fix(cu, 8, cv, s > 0 ? Furniture.NEST : Furniture.CRUCIBLE, 0);
            fix(cu + 1, 8, cv, Furniture.SLATES, 0);
            stand(s * 13, s * 5, Furniture.CANDLESTICK);
            stand(s * 7, s * 2, Furniture.TALLOW);
            stand(s * 3, s * 7, Furniture.SLATES);
            stand(s * 11, -s * 2, Furniture.SLATES);
        }
        // Pairs of rafters still standing off the ridge, bare as ribs, with the last of the battens on them.
        for (int u = -9; u <= 9; u += 18) {
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 6; i++) for (int y = 10; y < 12; y++) set(u, y - i, s * (2 + i), POST);
                int f = h(u, s * 8);
                if (f > OPEN && !cuts(tx(u, s * 8), tz(u, s * 8))) post(u, s * 8, f, 6, POST);
                beam(u, s * 4, u + (u > 0 ? -3 - rand.nextInt(3) : 3 + rand.nextInt(3)), s * 4, 10);
                beam(u, s * 2, u + (u > 0 ? -2 - rand.nextInt(5) : 2 + rand.nextInt(5)), s * 2, 12);
            }
            beam(u, -1, u, 1, 12);
        }
        // The little bell that called them in to supper.
        beam(-8, 0, -4, 0, 12);
        Casting k = bell(-6, 7.6, 0, 1.7, 3, 0, 0, false, Casting.BRONZE);
        k.swings = true;
        set(-6, 11, 0, thing(Furniture.CHAIN, 0));
        // Somebody camped here for a while.
        stand(4, 2, Furniture.COT, 0);
        stand(5, 3, Furniture.BOOTS, 0);
        stand(3, 2, Furniture.BUCKET);
        stand(4, 4, Furniture.STOOL);
        stand(2, 3, Furniture.TALLOW);
        stand(-3, -2, Furniture.WEATHERCOCK, 1);
        stand(-2, 5, Furniture.LADDER, 2);
        stand(0, -6, Furniture.LETTERED_SHARD, 2);
        bellRope(-9, 0, 12);
        strew(CANDLES, 0, 0, 12, 8);
        strew(Furniture.NEST, 0, 0, 12, 4);
        strew(SHARDS, 0, 0, 12, 4);
    }

    // ---- arenas: the middle stays level, because the boss needs it

    /** The bowl where the parish buried whoever the bell had tolled for. */
    private void graveBowl(int L) {
        bays = new int[]{NICHE, LAMP};
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 17.4) continue;
                cell(u, v, d > 16.3 ? 2 : d > 15 ? 1 : 0);
                step(u, v);
                skin(u, v, d < 1.6 ? BRONZE : Math.abs(d - 6) < .5 || Math.abs(d - 13) < .5 ? ACCENT : d < 6 ? PATH : d > 15 ? TILE : d > 7 && d < 12 && Math.cos(a * 12) > .8 ? GRAVE : FLOOR);
                top(u, v, d < 3.6 + Math.sin(a * 5) * .7 ? SKY : (int) (17 - d * d / 45));
            }
        focus(0, 0);
    }

    private void graveStory() {
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * (i + .5) / 12;
            int u = (int) Math.round(Math.cos(a) * 16.4), v = (int) Math.round(Math.sin(a) * 16.4), f = Math.abs(u) > Math.abs(v) ? u > 0 ? 3 : 1 : v > 0 ? 0 : 2;
            Furniture w = i % 4 == 0 ? Furniture.CANDLESTICK : i % 4 == 1 ? Furniture.HEADSTONE : i % 4 == 2 ? Furniture.TALLOW : Furniture.HEADSTONE_LEANING;
            stand(u, v, w, f);
        }
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3 + .4;
            int u = (int) Math.round(Math.cos(a) * 11), v = (int) Math.round(Math.sin(a) * 11);
            if (i % 2 == 0) chain(u, v, 13, 8, Furniture.CANDLE_HOOP);
            else hang(u, v, 13, 8, BELL);
        }
        for (int i = 0; i < 4; i++) for (int y = 12 + i; y <= HIGH; y++) set((int) Math.round(Math.cos(i * 1.7) * 3), y, (int) Math.round(Math.sin(i * 1.7) * 3), ROPE);
        puddle(9, 5, 2.4);
        puddle(-8, -7, 2);
        strew(Furniture.WREATH, 0, 0, 15, 5);
        cracks(0, 0, 9, 11);
        shrine();
    }

    /** Where she was poured. The four that came before her never left their moulds. */
    private void pouringFloor(int L) {
        bays = new int[]{FURNACES, PIPES};
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (Math.max(Math.abs(u), Math.abs(v)) > 17 || Math.abs(u) + Math.abs(v) > 27) continue;
                cell(u, v, 0);
                skin(u, v, d < 1.6 ? BRONZE : d < 4 ? BRONZE : Math.abs(d - 7) < .5 || Math.abs(d - 12.5) < .5 ? ACCENT : Math.cos(a * 8) > .96 && d > 7 ? ACCENT : d > 7 && d < 12 ? FLOOR : PATH);
                // Out by the walls: whoever is fought here needs the floor.
                if (d > 15 && d < 16.4 && Math.min(Math.abs(u), Math.abs(v)) > 3) drown(u, v, 0);
                top(u, v, d < 5 ? 22 : 14);
            }
        for (int s = 0; s < 4; s++) bell(12 * (s % 2 * 2 - 1), 0, 13 * (s / 2 * 2 - 1), 2.3, 4.6, 0, s == 2 ? .5 : 0, true, s == 2 ? Casting.GREEN : Casting.CLAY);
        focus(0, 0);
    }

    private void pouringStory() {
        for (int s = -1; s <= 1; s += 2) {
            girder(-14, 5 * s, 14, 5 * s, 13);
            girder(5 * s, -14, 5 * s, 14, 13);
            for (int t = -1; t <= 1; t += 2) {
                chain(9 * s, 5 * t, 12, 8, Furniture.CANDLE_HOOP);
                chain(5 * s, 9 * t, 12, 7, Furniture.HOOK);
                stand(16 * s, 6 * t, Furniture.CANDLESTICK);
                stand(16 * s, 5 * t, Furniture.INGOTS);
                stand(5 * s, 16 * t, Furniture.CRUCIBLE);
                stand(6 * s, 16 * t, Furniture.COKE);
            }
        }
        // The ladle that did it, tipped as far as it goes, high out of reach.
        for (int y = 17; y < 22; y++) for (int s = -1; s <= 1; s += 2) set(4 * s, y, 0, thing(Furniture.CHAIN, 0));
        strew(CANDLES, 0, 0, 16, 6);
    }

    /** The last fight is inside the bell itself, with the crack that ended it letting in the sky. */
    private void insideTheBell(int L) {
        double crack = Math.PI / 4 + rand.nextInt(4) * Math.PI / 2;
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (d > 17.4) continue;
                cell(u, v, 0);
                skin(u, v, d < 1.6 ? BRONZE : Math.abs(d - 5) < .5 || Math.abs(d - 10) < .5 || Math.abs(d - 15) < .5 ? ACCENT : d < 5 ? BRONZE : (Math.round(d) & 1) == 0 ? PATH : FLOOR);
                top(u, v, SKY);
            }
        for (int u = -20; u <= 20; u++)
            for (int v = -20; v <= 20; v++)
                for (int y = 0; y < 25; y++) {
                    double d = dist(u, v), edge = 18.4 * Casting.profile(y / 27.0 * .95 + .02) + .4, a = Math.atan2(v, u);
                    double off = Math.abs(Math.IEEEremainder(a - crack - Math.sin(y * .9) * .07, 2 * Math.PI)) * d;
                    if (d > edge + .7 || d < edge - .7 || y < 17 && off < 2.2 - y * .11) continue;
                    set(u, y, v, y == 0 ? LIP : y == 5 || y == 19 ? ACCENT : y == 6 || y == 7 ? GREEN : y == 8 ? ACCENT : Math.sin(a * 9 + Math.sin(y * .5)) > .72 && y > 8 ? GREEN : BRONZE);
                }
        focus(0, 0);
        mark = (int) Math.round(crack * 100);
    }

    private void insideStory() {
        double crack = mark / 100.0;
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * (i + .5) / 6;
            int u = (int) Math.round(Math.cos(a) * 15.6), v = (int) Math.round(Math.sin(a) * 15.6);
            stand(u, v, i % 3 == 0 ? Furniture.CANDLESTICK : i % 3 == 1 ? Furniture.TALLOW : Furniture.LETTERED_SHARD, Math.abs(u) > Math.abs(v) ? u > 0 ? 3 : 1 : v > 0 ? 0 : 2);
        }
        // The staple the clapper hung from, and the ropes tied round it by whoever tried to stop it.
        for (int y = 22; y <= 25; y++) set(0, y, 0, y == 22 ? ACCENT : STANCHION);
        for (int i = 0; i < 3; i++) for (int y = 21; y > 13 + i * 2; y--) set((int) Math.round(Math.cos(i * 2.1) * 2), y, (int) Math.round(Math.sin(i * 2.1) * 2), ROPE);
        cracks((int) (Math.cos(crack) * 14), (int) (Math.sin(crack) * 14), 5, 9);
        strew(SHARDS, (int) (Math.cos(crack) * 13), (int) (Math.sin(crack) * 13), 3, 6);
        strew(CANDLES, 0, 0, 15, 6);
    }

    // ---- quiet rooms

    /** The bottom of the hole. A rescue party camped here, and left, and did not go up. */
    private void shaft(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 6.8 + Math.sin(a * 5 + variantPhase()) * .7) continue;
                cell(u, v, 0);
                skin(u, v, d < 2.4 ? DIRT : rand.nextInt(4) == 0 ? ROCK : DIRT);
                top(u, v, d < 5 ? SKY : 13 + rand.nextInt(5));
            }
        focus(0, 0);
    }

    private void shaftStory() {
        for (int y = 2; y <= HIGH; y++) set(0, y, 0, ROPE);
        for (int y = 4; y <= HIGH; y++) set(1, y, -1, ROPE);
        // Broken joists still stick out of the sides all the way up.
        for (int i = 0; i < 9; i++) {
            int side = i % 4, y = 5 + i * 2, n = 3 + i % 3;
            for (int r = 8; r > 8 - n; r--) {
                int u = side == 0 ? r : side == 2 ? -r : i % 5 - 2, v = side == 1 ? r : side == 3 ? -r : i % 5 - 2;
                set(u, y, v, side % 2 == 0 == (tx(1, 0) != 0) ? BEAM_X : BEAM_Z);
            }
        }
        stand(2, 3, Furniture.TALLOW);
        stand(-3, 3, Furniture.BARREL);
        stand(-4, 2, Furniture.ROPE_COIL);
        stand(3, -3, Furniture.COT, 1);
        stand(4, -2, Furniture.BOOTS, 3);
        stand(-3, -3, Furniture.DESK, 1);
        stand(-2, -3, Furniture.STOOL, 3);
        stand(4, 3, Furniture.UMBRELLAS);
        stand(-4, -1, Furniture.CANDLESTICK);
        stand(1, 4, Furniture.SPADES, 0);
        stand(3, 4, Furniture.BUCKET);
        stand(-1, 5, Furniture.WREATH);
        strew(CANDLES, 0, 0, 5, 4);
        strew(SHARDS, 0, 0, 5, 4);
        cracks(0, 0, 7, 6);
        scene(3, 0, 0, 1, Furniture.NOTICE, 0, 1, 0, 1, Furniture.COATS, 0, -1, 0, 1, Furniture.SCONCE, 0);
        scene(1, 0, 0, 2, Furniture.SCONCE, 0);
    }

    /** Offerings, for a bell that has stopped listening. */
    private void apse(int L, int W) {
        bays = new int[]{LAMP, BELLS};
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                boolean round = u > 1 && dist(u - 1, v) < 7.4;
                if (!round && (u > 1 || Math.abs(v) > 4)) continue;
                cell(u, v, u >= 3 ? 1 : 0);
                step(u, v);
                skin(u, v, u == 3 ? ACCENT : u > 3 ? (u + v & 1) == 0 ? TILE : PATH : Math.abs(v) <= 1 ? PATH : Math.abs(v) == 4 ? TILE : FLOOR);
                top(u, v, round ? dist(u - 5, v) < 1.6 ? SKY : 12 - (int) (dist(u - 1, v) * .6) : 8 - Math.abs(v) / 2);
            }
        for (int s = -1; s <= 1; s += 2) column(1, 4 * s, 0, 8, PILLAR);
        focus(4, 0);
    }

    private void apseStory() {
        for (int s = -1; s <= 1; s += 2) {
            stand(4, 2 * s, Furniture.CANDLESTICK);
            stand(5, 3 * s, Furniture.PLATES);
            stand(6, 2 * s, Furniture.TALLOW);
            stand(3, 4 * s, Furniture.CANDLESTICK);
            stand(-1, 3 * s, Furniture.PEW, 1);
            stand(-3, 3 * s, Furniture.PEW, 1);
            stand(-5, 3 * s, Furniture.PEW, 1);
        }
        stand(7, 0, Furniture.TOMB, 3);
        stand(6, 0, Furniture.PLATES);
        stand(5, 0, Furniture.WREATH);
        stand(7, 1, Furniture.WREATH);
        stand(7, -1, Furniture.WEIGHTS);
        for (int y = 11; y > 8; y--) set(5, y, 0, ROPE);
        set(5, 8, 0, BELL);
        chain(-3, 0, 6, 5, Furniture.CANDLE_HOOP);
        shrine();
    }

    /** A font deep enough to stand in. The water is the only clean thing down here. */
    private void font(int L) {
        bays = new int[]{WINDOWS, LAMP, WINDOWS};
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (Math.abs(u) + Math.abs(v) > 14) continue;
                cell(u, v, d < 1.6 ? -1 : d < 5.2 ? -2 : d < 6.2 ? -1 : 0);
                step(u, v);
                if (d < 1.6) skin(u, v, ACCENT);
                else if (d < 5.2) {
                    skin(u, v, TILE);
                    if (d < 4.4 && Math.abs(u) > 1 && Math.abs(v) > 0) drown(u, v, -2);
                } else skin(u, v, d < 6.2 ? CARVED : (u + v & 1) == 0 ? TILE : FLOOR);
                top(u, v, d < 1.5 ? SKY : 11 - (int) (d * .6));
            }
        focus(0, 0);
    }

    private void fontStory() {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (i + .5) / 4;
            int u = (int) Math.round(Math.cos(a) * 8.6), v = (int) Math.round(Math.sin(a) * 8.6), f = Math.abs(u) > Math.abs(v) ? u > 0 ? 3 : 1 : v > 0 ? 0 : 2;
            stand(u, v, i % 4 == 0 ? Furniture.CANDLESTICK : i % 4 == 1 ? Furniture.BENCH : i % 4 == 2 ? Furniture.TALLOW : Furniture.WREATH, f);
        }
        for (int y = 9; y <= HIGH; y++) set(0, y, 0, ROPE);
        set(0, 8, 0, GREAT_BELL);
        if (act == 0) strew(Furniture.REEDS, 0, 0, 5, 3);
        scene(3, 0, 0, 1, Furniture.COATS, 0, 0, 0, 0, Furniture.BENCH, 0, 1, 0, 0, Furniture.BOOTS, 0, -1, 0, 1, Furniture.WREATH, 0);
    }

    /** Shelves of small bells, each with a price, and the one who keeps them. */
    private void countingRoom(int L, int W) {
        bays = new int[]{SHELVES, TALLY, BELLS, SHELVES};
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                int au = Math.abs(u), av = Math.abs(v);
                cell(u, v, 0);
                skin(u, v, au <= 1 && av <= 1 ? ACCENT : au <= 1 || av <= 1 ? PATH : au == 2 || av == 2 ? TILE : (u + v & 1) == 0 ? PLANK : VAULT);
                top(u, v, 7 + (au < 3 || av < 3 ? 1 : 0));
            }
        focus(0, 0);
    }

    /** The aisles stay clear. Each corner between them does one job. */
    private void countingStory() {
        // The counter, the keeper behind it, and his ledgers behind him.
        for (int v = 2; v <= 5; v++) stand(3, v, Furniture.DESK, 3);
        stand(5, 3, Furniture.TALLYMAN, 3);
        stand(5, 5, Furniture.STOOL, 3);
        for (int v = 3; v <= 6; v++) for (int y = 0; y < 2 && v != 5; y++) fix(8, y, v, Furniture.BOOK_SHELF, 3);
        stand(7, 6, Furniture.LADDER, 3);
        stand(4, 7, Furniture.BARREL);
        fix(4, 1, 7, Furniture.TALLOW, 0);
        fix(6, 3, 7, Furniture.PEAL_BOARD, 0);
        // The rack: anything on it can be tried before it is bought.
        for (int s = 0; s < 2; s++) {
            int v = 3 + s * 2;
            for (int u = -7; u <= -3; u += 4) post(u, v, 0, 2, POLE);
            beam(-7, v, -3, v, 3);
            for (int u = -6; u <= -4; u++) set(u, 2, v, u == -5 && s == 0 ? ROPE : BELL);
        }
        stand(-5, 4, Furniture.PLATES);
        stand(-4, 6, Furniture.CANDLESTICK);
        strew(HANDBELLS, -5, 4, 1, 2);
        // The scales, for whatever is brought in to be sold.
        bell(5.5, 0, -5, 1.7, 2.7, 0, 0, true, Casting.GREEN);
        stand(3, -3, Furniture.WEIGHTS);
        stand(3, -4, Furniture.WEIGHTS);
        stand(4, -3, Furniture.INGOTS);
        stand(7, -3, Furniture.TROLLEY, 3);
        stand(8, -4, Furniture.BARREL);
        stand(3, -6, Furniture.CRUCIBLE);
        for (int y = 3; y < 7; y++) set(5, y, -5, thing(y == 3 ? Furniture.HOOK : Furniture.CHAIN, 0));
        // And where you wait until he has finished counting.
        for (int u = -7; u <= -4; u++) stand(u, -7, u == -4 ? Furniture.CANDLESTICK : Furniture.BENCH, 2);
        for (int v = -6; v <= -4; v++) stand(-8, v, Furniture.BENCH, 1);
        fix(-8, 1, -7, Furniture.TALLOW, 1);
        stand(-8, -7, Furniture.BARREL);
        fix(-6, 2, -7, Furniture.NOTICE, 2);
        fix(-5, 1, -7, Furniture.COATS, 2);
        fix(-8, 2, -5, Furniture.NOTICE, 1);
        stand(-8, -3, Furniture.UMBRELLAS);
        stand(-5, -5, Furniture.BOOTS, 2);
        stand(-5, -3, Furniture.COT, 1);
        for (int s = -1; s <= 1; s += 2) {
            chain(-5 * s, 0, 7, 5, Furniture.CANDLE_HOOP);
            chain(0, 5 * s, 7, 5, Furniture.CANDLE_HOOP);
            for (int t = -1; t <= 1; t += 2) for (int i = 0; i < 3; i++) hang(s * (3 + i * 2), t * (4 + i % 2 * 2), 6, 5 - i % 2, BELL);
        }
    }

    /** A crucible under a hood made from half a bell. It melts down whatever you no longer want to be. */
    private void cupola(int L) {
        bays = new int[]{FURNACES, LAMP, PIPES};
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (d > 8.3) continue;
                cell(u, v, 0);
                skin(u, v, d < 1.5 ? SKIN : d < 2.5 ? ACCENT : d < 4 ? BRONZE : d > 5.2 && d < 7.8 ? TILE : FLOOR);
                if (d > 5.8 && d < 7.4 && Math.min(Math.abs(u), Math.abs(v)) > 2) drown(u, v, 0);
                top(u, v, d < 2 ? 20 : 11 - (int) (d * .4));
            }
        bell(0, 4, 0, 3.5, 5.4, 0, 0, false, Casting.GREEN);
        focus(0, 0);
    }

    private void cupolaStory() {
        for (int s = 0; s < 4; s++) {
            int su = s % 2 * 2 - 1, sv = s / 2 * 2 - 1;
            for (int y = 0; y < 5; y++) set(3 * su, y, 3 * sv, y == 0 ? PLINTH : y == 4 ? CORNICE : STANCHION);
            stand(4 * su, 4 * sv, s == 0 ? Furniture.WORKBENCH : s == 1 ? Furniture.INGOTS : s == 2 ? Furniture.COKE : Furniture.CRUCIBLE, su > 0 ? 3 : 1);
            stand(4 * su, 2 * sv, s == 0 ? Furniture.BELLOWS : s == 1 ? Furniture.BUCKET : s == 2 ? Furniture.TROLLEY : Furniture.STOOL, su > 0 ? 3 : 1);
        }
        for (int y = 10; y < 19; y++) set(0, y, 0, thing(Furniture.CHAIN, 0));
        scene(1, 0, 0, 2, Furniture.TONGS, 0);
        scene(1, 0, 0, 2, Furniture.TONGS, 0);
        scene(1, 0, 0, 2, Furniture.PATTERN, 0);
    }

    /** The vestry came down in one piece and stopped at an angle. */
    private void askew(int L) {
        double a = .35 + rand.nextDouble() * .6, c = Math.cos(a), s = Math.sin(a);
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double p = u * c + v * s, q = v * c - u * s;
                if (Math.max(Math.abs(p), Math.abs(q)) > 6.6) continue;
                cell(u, v, 0);
                boolean border = Math.abs(Math.max(Math.abs(p), Math.abs(q)) - 4) < .6;
                skin(u, v, border ? act == 1 ? ACCENT : CARVED : (Math.round(p) + Math.round(q) & 1) == 0 ? PATH : TILE);
                top(u, v, dist(p - 3, q + 2) < 1.4 ? SKY : 7 + (int) Math.round(p * .5));
            }
        focus(0, 0);
    }

    private void askewStory() {
        // Nothing hangs straight. Everything slid to the low side.
        int[][] slid = {{-4, 1}, {-4, -1}, {-3, 3}, {-3, -3}, {-5, 0}, {-2, 4}, {-1, -4}};
        Furniture[] what = {Furniture.PEW_FALLEN, Furniture.DESK, Furniture.BARREL, Furniture.BOOK_SHELF, Furniture.STOOL, Furniture.LECTERN, Furniture.UMBRELLAS};
        for (int i = 0; i < slid.length; i++) stand(slid[i][0], slid[i][1], what[i]);
        stand(3, 3, Furniture.CANDLESTICK);
        stand(3, -3, Furniture.TALLOW);
        stand(4, 1, Furniture.TOMB, 3);
        stand(-3, 1, Furniture.BOOTS);
        for (int i = 0; i < 5; i++) hang((int) (Math.cos(i * 1.3) * 3), (int) (Math.sin(i * 1.3) * 3), 8, 4 + i % 3, i % 2 == 0 ? BELL : ROPE);
        strew(HANDBELLS, -2, 0, 4, 2);
        strew(SHARDS, 0, 0, 5, 3);
        strew(CANDLES, 0, 0, 5, 3);
        cracks(1, 1, 5, 5);
        scene(3, 0, 0, 1, Furniture.COATS, 0, 1, 0, 1, Furniture.COATS, 0, -1, 0, 0, Furniture.CANDLESTICK, 0);
        scene(1, 0, 0, 2, Furniture.HYMN_BOARD, 0);
    }

    /** Somebody walled themselves in where the ringing was quietest, and counted. */
    private void hollow(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                if (dist(u, v) > 4.6 + Math.sin(Math.atan2(v, u) * 3 + variantPhase()) * .8) continue;
                cell(u, v, 0);
                skin(u, v, rand.nextInt(3) == 0 ? ROCK : DIRT);
                top(u, v, dist(u, v) > 3 ? 4 : 5);
            }
        focus(0, 0);
    }

    private void hollowStory() {
        stand(-3, 0, Furniture.COT, 1);
        stand(2, 2, Furniture.STOOL, 3);
        stand(3, 1, Furniture.TALLOW);
        stand(2, -2, Furniture.BUCKET);
        stand(-2, 2, Furniture.BOOTS);
        stand(-2, -2, Furniture.CANDLESTICK);
        strew(HANDBELLS, 0, 0, 3, 1);
        strew(CANDLES, 0, 0, 3, 2);
        // Every flat face he could reach has marks on it.
        for (int x = -hx - 1; x <= hx + 1; x++) for (int z = -hz - 1; z <= hz + 1; z++) if (face(x, z) >= 0) for (int y = 1; y < 3; y++) put(x, y, z, PANEL);
        scene(1, 0, 0, 1, Furniture.WREATH, 0);
    }

    /** Fills a finished plan with whatever happened there. */
    private void tell() {
        switch (room.shape) {
            case WELL: wellStory(); break;
            case DROWNED_NAVE: naveStory(); break;
            case FALLEN_BELL: fallenBellStory(); break;
            case BURIAL_STAIR: burialStory(); break;
            case RINGING_TOWER: ringingStory(); break;
            case CASTING_PIT: castingStory(); break;
            case RUNNERS: runnersStory(); break;
            case LADLE: ladleStory(); break;
            case MOULD_YARD: mouldStory(); break;
            case WEIGHHOUSE: weighStory(); break;
            case BELL_FRAME: bellFrameStory(); break;
            case STRIKE_WHEEL: strikeStory(); break;
            case STANDING_WAVE: waveStory(); break;
            case SPIRE: spireStory(); break;
            case FALLEN_ROOF: fallenRoofStory(); break;
            case GRAVE_BOWL: graveStory(); break;
            case POURING_FLOOR: pouringStory(); break;
            case INSIDE_THE_BELL: insideStory(); break;
            case SHAFT: shaftStory(); break;
            case APSE: apseStory(); break;
            case FONT: fontStory(); break;
            case COUNTING_ROOM: countingStory(); break;
            case CUPOLA: cupolaStory(); break;
            case HOLLOW: hollowStory(); break;
            default: askewStory();
        }
    }

    private void boulder(int u, int v) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            int f = h(u + a, v + b);
            if (f > OPEN && !isWet(tx(u + a, v + b), tz(u + a, v + b))) for (int y = 0; y < 3 - Math.abs(a) - Math.abs(b); y++) set(u + a, f + y, v + b, ROCK);
        }
    }

    /** Fractures running outwards from one point, as if something very heavy landed there. */
    private void cracks(int cu, int cv, int arms, int length) {
        double turned = rand.nextDouble() * Math.PI * 2;
        for (int i = 0; i < arms; i++) {
            double a = turned + Math.PI * 2 * i / arms, u = cu + .5, v = cv + .5;
            for (int n = 0; n < length; n++) {
                a += (rand.nextDouble() - .5) * .5;
                u += Math.cos(a);
                v += Math.sin(a);
                int bu = (int) Math.floor(u), bv = (int) Math.floor(v), f = h(bu, bv);
                if (f > OPEN && at(tx(bu, bv), f, tz(bu, bv)) == AIR) on(bu, bv, CRACK);
            }
        }
    }

    void focus(int u, int v) {
        focusX = tx(u, v);
        focusZ = tz(u, v);
    }

    // ---- making it a room

    /** Level floor inside every door, before anything is allowed to rise or fall. */
    private static final int LANDING = 5;

    /**
     * Lays a landing inside each door, then climbs or bridges until it meets the plan. Where the ground ahead only rises to come
     * back down again the way goes straight through it, because the first sight of a room should not be a step.
     */
    private void cutDoorways() {
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            int dx = Room.DX[d], dz = Room.DZ[d], reach = dx != 0 ? hx : hz, level = 0;
            for (int i = reach; i >= 0; i--) {
                boolean met = i <= reach - LANDING;
                for (int s = -1; s <= 1; s++) {
                    int x = dx * i + dz * s, z = dz * i + dx * s;
                    int f = floor(x, z);
                    met &= f > OPEN && Math.abs(f - level) <= 1 && walkable(x, z);
                }
                if (met) {
                    // One more step down onto a floor that lies lower than the way in.
                    for (int s = -1; s <= 1; s++) if (floor(dx * i + dz * s, dz * i + dx * s) == level - 1) steps[dx * i + dz * s + R][dz * i + dx * s + R] = true;
                    break;
                }
                int next = floor(dx * i, dz * i);
                boolean over = next <= OPEN || isWet(dx * i, dz * i);
                boolean through = false;
                for (int j = i; j >= 0 && next > level; j--) through |= floor(dx * j, dz * j) > OPEN && floor(dx * j, dz * j) <= level;
                if (!over && i <= reach - LANDING && !through) level += Integer.signum(next - level);
                for (int s = -2; s <= 2; s++) {
                    int x = dx * i + dz * s, z = dz * i + dx * s;
                    boolean blank = floor(x, z) == OUT;
                    // Outer cells only widen the way; they must not carve a gutter through a lower floor.
                    if (Math.abs(s) == 2 && !blank && floor(x, z) > OPEN && floor(x, z) <= level) continue;
                    ground[x + R][z + R] = level;
                    wet[x + R][z + R] = false;
                    steps[x + R][z + R] = true;
                    deck[x + R][z + R] = open || over && !blank;
                    skin[x + R][z + R] = over && !blank ? act == 1 ? BARS : PLANK : PATH;
                    roof[x + R][z + R] = Math.max(roof[x + R][z + R], level + 6);
                    // A column whose foot was in the way goes altogether: half of one would hang from the roof.
                    boolean pier = upright(at(x, level + 3, z));
                    for (int y = level; y < level + 4 || pier && y <= HIGH && upright(at(x, y, z)); y++) put(x, y, z, AIR);
                }
            }
        }
    }

    private static boolean upright(int m) {
        return m == PILLAR || m == STANCHION || m == CORNICE || m == POST || m == WALL || m >= THINGS && (thing(m) == Furniture.SHAFT || thing(m) == Furniture.SHAFT_BASE || thing(m) == Furniture.SHAFT_CAP);
    }

    /** Nothing may be cut off: any stretch of floor that cannot be walked to from the doors gets a way in. */
    private void joinUp() {
        for (int guard = 0; guard < 60; guard++) {
            boolean[][] seen = reach();
            int sx = 99, sz = 0, size = 0;
            boolean[][] done = new boolean[SIZE][SIZE];
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++) {
                    if (seen[x + R][z + R] || done[x + R][z + R] || !walkable(x, z)) continue;
                    int n = flood(x, z, done);
                    // However small it is, a doorstep has to lead somewhere.
                    for (int d = 0; d < 4; d++) if (room.doors[d] && done[Room.DX[d] * hx + R][Room.DZ[d] * hz + R] && !seen[Room.DX[d] * hx + R][Room.DZ[d] * hz + R]) n += 1000;
                    if (n > size) {
                        size = n;
                        sx = x;
                        sz = z;
                    }
                }
            if (size < 6) return;
            boolean[][] island = new boolean[SIZE][SIZE];
            flood(sx, sz, island);
            // Shortest straight cut from the island to the rest.
            int best = 999, bx = 0, bz = 0, bd = 0;
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++) {
                    if (!island[x + R][z + R]) continue;
                    for (int d = 0; d < 4; d++)
                        for (int i = 1; i < 16; i++) {
                            int px = x + Room.DX[d] * i, pz = z + Room.DZ[d] * i;
                            if (floor(px, pz) == OUT) break;
                            if (!in(px, pz) || !seen[px + R][pz + R]) continue;
                            int rise = Math.abs(floor(px, pz) - floor(x, z)), cost = i + Math.max(0, rise - i) * 50 + (Math.abs(x) + Math.abs(z)) / 8;
                            if (cost < best) {
                                best = cost;
                                bx = x;
                                bz = z;
                                bd = d * 100 + i;
                            }
                            break;
                        }
                }
            if (best == 999) return;
            int d = bd / 100, n = bd % 100, from = floor(bx, bz), to = floor(bx + Room.DX[d] * n, bz + Room.DZ[d] * n);
            // A drop too tall for the gap: dig the way down into the higher side.
            if (Math.abs(to - from) > n) {
                boolean islandHigh = from > to;
                int extra = Math.abs(to - from) - n;
                if (islandHigh) {
                    bx -= Room.DX[d] * extra;
                    bz -= Room.DZ[d] * extra;
                }
                n += extra;
            }
            for (int i = 0; i <= n; i++)
                for (int s = -1; s <= 1; s++) {
                    int x = bx + Room.DX[d] * i + Room.DZ[d] * s, z = bz + Room.DZ[d] * i + Room.DX[d] * s;
                    if (floor(x, z) == OUT) continue;
                    int left = n - i, y = to > from ? Math.max(from, to - left) : Math.max(to, from - i);
                    boolean over = floor(x, z) == OPEN || isWet(x, z);
                    ground[x + R][z + R] = y;
                    wet[x + R][z + R] = false;
                    steps[x + R][z + R] = true;
                    if (over) {
                        deck[x + R][z + R] = true;
                        skin[x + R][z + R] = PLANK;
                    }
                    for (int k = y; k < y + 3; k++) put(x, k, z, AIR);
                }
        }
    }

    /** Every cell that can be walked to from the first door. */
    public boolean[][] reach() {
        boolean[][] seen = new boolean[SIZE][SIZE];
        for (int d = 0; d < 4; d++)
            if (room.doors[d] && flood(Room.DX[d] * hx, Room.DZ[d] * hz, seen) > 0) break;
        return seen;
    }

    private int flood(int x0, int z0, boolean[][] seen) {
        if (!walkable(x0, z0) || seen[x0 + R][z0 + R]) return 0;
        Deque<int[]> open = new ArrayDeque<int[]>();
        open.add(new int[]{x0, z0});
        seen[x0 + R][z0 + R] = true;
        int n = 0;
        while (!open.isEmpty()) {
            int[] c = open.poll();
            n++;
            for (int d = 0; d < 4; d++) {
                int x = c[0] + Room.DX[d], z = c[1] + Room.DZ[d];
                if (!in(x, z) || seen[x + R][z + R] || !walkable(x, z) || Math.abs(floor(x, z) - floor(c[0], c[1])) > 1) continue;
                seen[x + R][z + R] = true;
                open.add(new int[]{x, z});
            }
        }
        return n;
    }

    // ---- finishing

    private boolean nearDoor(int x, int z) {
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            int along = x * Room.DX[d] + z * Room.DZ[d], across = Math.abs(x * Room.DZ[d]) + Math.abs(z * Room.DX[d]);
            int in = (Room.DX[d] != 0 ? hx : hz) - along;
            if (in < 4 && across <= 2 || in < 7 && across <= 1) return true;
        }
        return false;
    }

    /** Feet have worn a way from each door to whatever people came for, and dirt has gathered along the walls. */
    private void wear() {
        int[][] from = new int[SIZE * SIZE][];
        boolean[][] seen = new boolean[SIZE][SIZE];
        int sx = 0, sz = 0;
        double best = 1e9;
        for (int x = -hx; x <= hx; x++) for (int z = -hz; z <= hz; z++) if (walkable(x, z) && dist(x - focusX, z - focusZ) < best) {
            best = dist(x - focusX, z - focusZ);
            sx = x;
            sz = z;
        }
        Deque<int[]> queue = new ArrayDeque<int[]>();
        queue.add(new int[]{sx, sz});
        seen[sx + R][sz + R] = true;
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            for (int k = 0; k < 4; k++) {
                // Alternating which way is tried first makes diagonals, not two long straights.
                int d = (c[0] + c[1] & 1) == 0 ? k : 3 - k, x = c[0] + Room.DX[d], z = c[1] + Room.DZ[d];
                if (!in(x, z) || seen[x + R][z + R] || !walkable(x, z) || Math.abs(floor(x, z) - floor(c[0], c[1])) > 1) continue;
                seen[x + R][z + R] = true;
                from[(x + R) * SIZE + z + R] = c;
                queue.add(new int[]{x, z});
            }
        }
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            int[] c = {Room.DX[d] * hx, Room.DZ[d] * hz};
            for (int guard = 0; c != null && guard < 99; guard++, c = from[(c[0] + R) * SIZE + c[1] + R])
                for (int k = -1; k < 4; k++) {
                    int x = c[0] + (k < 0 ? 0 : Room.DX[k]), z = c[1] + (k < 0 ? 0 : Room.DZ[k]);
                    if (in(x, z) && skin[x + R][z + R] == FLOOR && (k < 0 || rand.nextInt(4) > 0)) skin[x + R][z + R] = PATH;
                }
        }
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                if (floor(x, z) <= OPEN || skin[x + R][z + R] != FLOOR) continue;
                for (int d = 0; d < 4; d++) if (floor(x + Room.DX[d], z + Room.DZ[d]) <= OPEN) skin[x + R][z + R] = open ? TILE : BASE;
            }
    }

    /** Puts something under every floor, and cuts stairs where it was asked for. */
    /** How deep it is below a walkway: as deep as the floor on either side, so that nobody drops into a hole under it. */
    private int bedUnder(int x, int z, int f) {
        int bed = f;
        for (int d = 0; d < 4; d++)
            for (int r = 1; r <= 6; r++) {
                int a = x + Room.DX[d] * r, b = z + Room.DZ[d] * r, n = floor(a, b);
                if (!in(a, b) || n == OUT) break;
                if (deck[a + R][b + R]) continue;
                if (n > OPEN) bed = Math.min(bed, n);
                break;
            }
        return bed;
    }

    private void solidify() {
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                int f = floor(x, z);
                if (f <= OPEN) continue;
                boolean w = isWet(x, z);
                int m = skin[x + R][z + R];
                put(x, f - 1, z, w ? LIQUID : m);
                if (deck[x + R][z + R]) {
                    if (open && at(x, f - 2, z) == AIR) {
                        if (Math.floorMod(x, 4) == 0) put(x, f - 2, z, BEAM_Z);
                        else if (Math.floorMod(z, 6) == 0) put(x, f - 2, z, BEAM_X);
                    } else if (!open) {
                        int bed = bedUnder(x, z, f);
                        for (int y = f - 2; y >= Math.min(bed - 1, f - 5) - 1; y--) if (y < bed) put(x, y, z, BASE);
                    }
                } else {
                    int low = f, edge = 9;
                    for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                        int n = floor(x + a, z + b);
                        if (n > OPEN) low = Math.min(low, deck[Math.min(SIZE - 1, Math.max(0, x + a + R))][Math.min(SIZE - 1, Math.max(0, z + b + R))] ? n - 6 : n);
                    }
                    if (open) {
                        // Hanging in the open: thick in the middle, ragged at the edge.
                        for (int r = 1; r <= 5 && edge == 9; r++)
                            for (int d = 0; d < 4; d++) if (floor(x + Room.DX[d] * r, z + Room.DZ[d] * r) <= OPEN) edge = r;
                        low = Math.min(low, f - Math.min(5, edge) - rand.nextInt(2));
                    }
                    for (int y = f - 2; y >= low - 2; y--) if (at(x, y, z) == AIR) put(x, y, z, open ? y < f - 3 ? ROCK : y == f - 2 ? CORNICE : LOW_WALL : y == f - 2 && low < f ? TILE : BASE);
                }
                if (w || !steps[x + R][z + R] || at(x, f, z) != AIR) continue;
                // Turned the way its flight climbs. The last step of a flight leans on the floor above, and without it there is a ledge to jump.
                int way = -1, best = 0;
                for (int d = 0; d < 4; d++) {
                    int nx = x + Room.DX[d], nz = z + Room.DZ[d];
                    if (floor(nx, nz) != f + 1 || isWet(nx, nz) || solid(at(nx, f + 1, nz))) continue;
                    int bx = x - Room.DX[d], bz = z - Room.DZ[d];
                    int score = steps[nx + R][nz + R] ? 4 : floor(bx, bz) == f - 1 ? 3 : floor(bx, bz) == f ? 2 : 1;
                    if (score <= best) continue;
                    best = score;
                    way = d;
                }
                if (way >= 0) put(x, f, z, (act == 2 && m == GRAVE ? SLATE_STEP : m == PLANK || m == VAULT || act == 2 && m == DIRT ? OAK_STEP : STEP) + way);
            }
    }

    // What the bays of a wall hold.
    private static final int BLANK = 0, WINDOWS = 1, LAMP = 2, SHELVES = 3, NICHE = 4, HANGING = 5, FURNACES = 6, PIPES = 7, TALLY = 8, BOARDS = 9, BELLS = 10, ROPES = 11, COATS = 12;
    /** From the ends of a wall towards its middle, over and over. */
    private int[] bays = {LAMP, BLANK};
    /** Wall cells that something already stands against. */
    private final boolean[][] claimed = new boolean[SIZE][SIZE];

    private int roofOver(int x, int z) {
        return in(x, z) ? roof[x + R][z + R] : 0;
    }

    /** Which way the floor lies from a wall cell that has floor on exactly one side, or -1. */
    private int face(int x, int z) {
        int found = -1;
        if (floor(x, z) != OUT) return -1;
        for (int d = 0; d < 4; d++) if (floor(x + Room.DX[d], z + Room.DZ[d]) != OUT) {
            if (found >= 0) return -1;
            found = d;
        }
        return found;
    }

    private boolean inDoorway(int x, int z) {
        for (int d = 0; d < 4; d++) if (room.doors[d] && x * Room.DX[d] + z * Room.DZ[d] > 0 && Math.abs(x * Room.DZ[d]) + Math.abs(z * Room.DX[d]) <= 3
                && x * Room.DX[d] + z * Room.DZ[d] > (Room.DX[d] != 0 ? hx : hz)) return true;
        return false;
    }

    /** Whether the wall carries on level and straight into the next cell. */
    private boolean carries(int x, int z, int d, int base) {
        return face(x, z) == d && !inDoorway(x, z) && floorOr(x + Room.DX[d], z + Room.DZ[d], 0) == base;
    }

    /** Walls in bays, a roof that follows the plan, and everything curved where they meet. */
    private void enclose() {
        boolean metal = room.shape == RoomShape.INSIDE_THE_BELL, rough = room.shape == RoomShape.HOLLOW || room.shape == RoomShape.SHAFT;
        for (int x = -hx; x <= hx && !metal; x++)
            for (int z = -hz; z <= hz; z++) {
                int f = floor(x, z), t = roofOver(x, z);
                if (f == OUT || t >= HIGH) continue;
                int up = t;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (floor(x + a, z + b) != OUT) up = Math.max(up, roofOver(x + a, z + b));
                boolean rib = Math.floorMod(hx >= hz ? x : z, 4) == 0;
                for (int y = t; y <= Math.min(HIGH, up); y++) if (at(x, y, z) == AIR) put(x, y, z, rough ? ROCK : y > t ? up > HIGH ? ROCK : WALL : rib ? RIB : act == 1 ? BASE : VAULT);
                if (rough || t - 1 < f + 4 || at(x, t - 1, z) != AIR) continue;
                for (int d = 0; d < 4; d++) {
                    int nx = x + Room.DX[d], nz = z + Room.DZ[d];
                    if (floor(nx, nz) == OUT ? act != 1 : roofOver(nx, nz) < t) {
                        put(x, t - 1, z, COVE + d);
                        break;
                    }
                }
            }
        if (metal) return;
        lintels.clear();
        List<int[]> shafts = new ArrayList<int[]>();
        for (int x = -hx - 2; x <= hx + 2; x++)
            for (int z = -hz - 2; z <= hz + 2; z++) {
                if (floor(x, z) != OUT) continue;
                int near = 9, low = 99, high = 0;
                for (int a = -2; a <= 2; a++)
                    for (int b = -2; b <= 2; b++) {
                        int n = floor(x + a, z + b);
                        if (n == OUT) continue;
                        near = Math.min(near, Math.max(Math.abs(a), Math.abs(b)));
                        low = Math.min(low, Math.max(n, -8));
                        high = Math.max(high, roofOver(x + a, z + b));
                    }
                if (near > 2) continue;
                int d = face(x, z), base = d < 0 ? Math.max(low, floorOr(x, z, low)) : floorOr(x + Room.DX[d], z + Room.DZ[d], 0);
                int t = d < 0 ? high : roofOver(x + Room.DX[d], z + Room.DZ[d]);
                for (int y = low - 2; y <= Math.min(HIGH, high); y++) if (at(x, y, z) == AIR) put(x, y, z, rough ? y < 1 && rand.nextBoolean() ? DIRT : ROCK : course(y, base, t));
                if (d >= 0 && !rough && !inDoorway(x, z)) bay(x, z, d, base, Math.min(t, HIGH), shafts);
            }
        letter();
        // Behind each window a shaft goes straight up to whatever daylight there is.
        for (int[] c : shafts) for (int y = c[1]; y <= HIGH; y++) put(c[0], y, c[2], AIR);
        for (int[] c : shafts)
            for (int d = 0; d < 4; d++) {
                int x = c[0] + Room.DX[d], z = c[2] + Room.DZ[d];
                boolean shaft = false;
                for (int[] o : shafts) shaft |= o[0] == x && o[2] == z;
                if (!shaft) for (int y = c[1] - 1; y <= HIGH; y++) if (at(x, y, z) == AIR) put(x, y, z, WALL);
            }
    }

    /** The middle of each bay that could carry a line of lettering across its lintel. */
    private final List<int[]> lintels = new ArrayList<int[]>();

    /** Every room has something cut into it, once, or twice if it is a big one and the walls face different ways. */
    private void letter() {
        int line = room.shape.ordinal() + room.variant, last = -1;
        for (int n = hx + hz > 26 ? 2 : 1; n > 0; n--) {
            List<int[]> can = new ArrayList<int[]>();
            for (int[] l : lintels) if (l[3] != last && (last < 0 || l[3] == (last + 2 & 3))) can.add(l);
            if (can.isEmpty()) return;
            // One that nothing hangs in front of, if there is one.
            List<int[]> bare = new ArrayList<int[]>();
            for (int[] l : can) {
                boolean hidden = false;
                for (int i = -2; i <= 2; i++) for (int o = 1; o < 4; o++) for (int y = l[1] - 1; y < l[1] + 2; y++) {
                    int m = at(l[0] + Room.DX[l[3]] * o + Room.DZ[l[3]] * i, y, l[2] + Room.DZ[l[3]] * o + Room.DX[l[3]] * i);
                    hidden |= m != AIR && !(m >= COVE && m < COVE + 4) && !(m >= THINGS && thing(m) == Furniture.CORBEL);
                }
                if (!hidden) bare.add(l);
            }
            if (!bare.isEmpty()) can = bare;
            int[] l = can.get(rand.nextInt(can.size()));
            last = l[3];
            // Whoever reads it is looking the other way, so their right is a quarter turn back from where the wall faces.
            int way = l[3] + 3 & 3;
            for (int i = 0; i < MOTTO_LONG; i++) {
                int x = l[0] + Room.DX[way] * (i - 2), z = l[2] + Room.DZ[way] * (i - 2);
                put(x, l[1], z, MOTTO + Math.floorMod(line, MOTTO_LINES) * MOTTO_LONG + i);
                // Nothing may hang in front of it.
                int fx = x + Room.DX[last], fz = z + Room.DZ[last], in = at(fx, l[1], fz);
                if (in >= COVE && in < COVE + 4 || in >= THINGS && thing(in) == Furniture.CORBEL) put(fx, l[1], fz, AIR);
            }
            line += 2;
        }
    }

    private static int course(int y, int base, int t) {
        return y < base ? BASE : y == base ? PLINTH : y <= base + 2 ? LOW_WALL : y == t - 1 ? CORNICE : y > base + 8 && (y - base) % 7 == 0 ? CARVED : WALL;
    }

    /** One cell of a wall: part of a pilaster, or of an arched recess three wide between two of them. */
    private void bay(int x, int z, int d, int base, int t, List<int[]> shafts) {
        int ax = Math.abs(Room.DZ[d]), az = Math.abs(Room.DX[d]), before = 0, after = 0;
        while (carries(x - ax * (before + 1), z - az * (before + 1), d, base)) before++;
        while (carries(x + ax * (after + 1), z + az * (after + 1), d, base)) after++;
        int n = before + after + 1, count = (n - 1) / 4, j = before - (n - 4 * count - 1) / 2, room4 = t - base;
        if (count == 0 || j < 0 || j > 4 * count || room4 < 5) return;
        int head = base + (room4 >= 9 ? 5 : room4 >= 7 ? 4 : 3), at = j % 4;
        if (at == 0) {
            for (int y = base + 1; y <= head; y++) put(x, y, z, PILLAR);
            put(x, head + 1, z, CORNICE);
            int fx = x + Room.DX[d], fz = z + Room.DZ[d];
            if (room4 >= 8 && at(fx, t - 2, fz) == AIR) put(fx, t - 2, fz, THINGS + Furniture.CORBEL.ordinal() * 4 + d);
            return;
        }
        put(x, head + 2, z, PLINTH);
        if (at == 2 && j > 1) lintels.add(new int[]{x, head + 2, z, d});
        int mx = x + ax * (2 - at), mz = z + az * (2 - at);
        for (int i = -1; i <= 1; i++) if (claimed[mx + ax * i + R][mz + az * i + R]) return;
        int number = j / 4, kind = bays[(Math.min(number, count - 1 - number) + d) % bays.length], bx = x - Room.DX[d], bz = z - Room.DZ[d], step = at == 1 ? -1 : 1;
        if (kind == WINDOWS) {
            put(x, base + 1, z, CARVED);
            for (int y = base + 2; y <= head; y++) put(x, y, z, THINGS + (y == head ? Furniture.WINDOW_HEAD : Furniture.WINDOW).ordinal() * 4 + d);
            shafts.add(new int[]{bx, base + 2, bz});
            return;
        }
        for (int y = base + 1; y <= head; y++) put(x, y, z, AIR);
        if (at != 2) put(x, head, z, COVE + (step < 0 ? az != 0 ? 0 : 3 : az != 0 ? 2 : 1));
        for (int y = base + 1; y <= head + 1; y++) put(bx, y, bz, kind == TALLY ? PANEL : y <= base + 2 ? LOW_WALL : WALL);
        int y = base + 1;
        boolean mid = at == 2;
        switch (kind) {
            case LAMP:
                if (mid) bay(x, y + 1, z, Furniture.SCONCE, d);
                break;
            case SHELVES: {
                Furniture f = act == 1 ? Furniture.CORE_SHELF : room.shape == RoomShape.COUNTING_ROOM || rand.nextInt(4) == 0 ? Furniture.BELL_SHELF : Furniture.BOOK_SHELF;
                bay(x, y, z, f, d);
                bay(x, y + 1, z, f, d);
                break;
            }
            case NICHE:
                if (mid) put(x, y, z, COFFIN);
                else if (rand.nextBoolean()) bay(x, y, z, rand.nextInt(3) == 0 ? Furniture.WREATH : Furniture.TALLOW, d);
                break;
            case HANGING:
                if (mid) bay(x, head - 1, z, Furniture.BANNER, d);
                break;
            case FURNACES:
                if (mid) bay(x, y, z, Furniture.FURNACE, d);
                else for (int k = y; k < y + 2; k++) put(x, k, z, BASE);
                put(x, mid ? y + 1 : y + 2, z, mid ? CARVED : COVE + (step < 0 ? az != 0 ? 0 : 3 : az != 0 ? 2 : 1));
                break;
            case PIPES:
                if (mid) for (int k = y; k <= head; k++) put(x, k, z, STANCHION);
                else if (step < 0) for (int k = y + 1; k < head; k++) bay(x, k, z, k == y + 1 ? Furniture.HOOK : Furniture.CHAIN, d);
                else bay(x, y, z, rand.nextBoolean() ? Furniture.BUCKET : Furniture.COKE, d);
                break;
            case BOARDS:
                if (mid) bay(x, y + 1, z, room.shape == RoomShape.DROWNED_NAVE ? Furniture.HYMN_BOARD : Furniture.PEAL_BOARD, d);
                break;
            case BELLS:
                if (mid) {
                    put(x, head, z, ROPE);
                    put(x, head - 1, z, BELL);
                } else if (rand.nextInt(3) > 0) put(x, y, z, HANDBELLS);
                break;
            case ROPES:
                bay(x, mid ? y : y + 1, z, mid ? Furniture.ROPE_COIL : Furniture.HOOK, d);
                break;
            case COATS:
                if (!mid || rand.nextBoolean()) bay(x, y + 1, z, Furniture.COATS, d);
                if (rand.nextInt(3) > 0) bay(x, y, z, Furniture.BOOTS, d);
                break;
            case TALLY:
                if (mid) bay(x, y, z, Furniture.TALLOW, d);
                break;
            default:
                if (mid && rand.nextInt(2) == 0) bay(x, y, z, rand.nextBoolean() ? Furniture.TALLOW : act == 1 ? Furniture.BUCKET : Furniture.WREATH, d);
        }
    }

    private void bay(int x, int y, int z, Furniture f, int d) {
        put(x, y, z, THINGS + f.ordinal() * 4 + d);
    }

    /** Under the open sky there are no walls, only what is left of a balustrade and whatever still hangs off the edge. */
    private void edge() {
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                int f = floor(x, z);
                if (f <= OPEN || deck[x + R][z + R] || nearDoor(x, z)) continue;
                int d = 0;
                while (d < 4 && floor(x + Room.DX[d], z + Room.DZ[d]) != OUT) d++;
                if (d == 4) continue;
                double worn = Math.sin(x * .55 + room.variant) + Math.sin(z * .5 - x * .2 + 2);
                if (worn > .7 && at(x, f, z) == AIR && dist(x, z) > 11) put(x, f, z, worn > 1.3 && (x + z & 1) == 0 ? CARVED : SLAB);
                else if (rand.nextInt(14) == 0) {
                    int y = f - 3, n = 2 + rand.nextInt(4);
                    while (at(x, y, z) != AIR && y > LOW) y--;
                    for (int i = 0; i < n; i++) put(x, y - i, z, ROPE);
                    put(x, y - n, z, BELL);
                }
            }
    }

    // ---- putting things in it

    /** Whether filling this cell could cut the floor around it in two. */
    private boolean cuts(int x, int z) {
        int[] ox = {0, 1, 1, 1, 0, -1, -1, -1}, oz = {-1, -1, 0, 1, 1, 1, 0, -1};
        boolean[] ok = new boolean[8];
        int f = floor(x, z), groups = 0, open = 0;
        for (int i = 0; i < 8; i++) {
            ok[i] = walkable(x + ox[i], z + oz[i]) && Math.abs(floor(x + ox[i], z + oz[i]) - f) <= 1;
            if (ok[i]) open++;
        }
        if (open == 8) return false;
        for (int i = 0; i < 8; i++) {
            int b = (i + 7) % 8;
            boolean joined = ok[b] && Math.abs(floor(x + ox[i], z + oz[i]) - floor(x + ox[b], z + oz[b])) <= 1;
            // A corner on its own leads nowhere.
            if (ok[i] && !joined && (i % 2 == 0 || ok[(i + 1) % 8])) groups++;
        }
        return groups > 1;
    }

    private boolean place(int x, int z, Furniture f, int d) {
        int y = floor(x, z);
        if (y <= OPEN || isWet(x, z) || !empty(x, y, z) || nearDoor(x, z)) return false;
        int old = at(x, y, z);
        put(x, y, z, THINGS + f.ordinal() * 4 + (d & 3));
        if (!f.solid() || !cuts(x, z)) return true;
        put(x, y, z, old);
        return false;
    }

    private boolean stand(int u, int v, Furniture f, int facing) {
        return place(tx(u, v), tz(u, v), f, turned(facing));
    }

    private boolean stand(int u, int v, Furniture f) {
        return stand(u, v, f, rand.nextInt(4));
    }

    /**
     * A small scene against a wall. Each part is five values: how far along, how far out, how high, what, and how it is turned
     * from facing the room. The scene finds its own place, and nothing is put anywhere if there is no wall long enough.
     */
    private boolean scene(int width, Object... parts) {
        List<int[]> sites = new ArrayList<int[]>();
        for (int x = -hx - 1; x <= hx + 1; x++)
            for (int z = -hz - 1; z <= hz + 1; z++) {
                int d = face(x, z);
                if (d < 0) continue;
                int base = floorOr(x + Room.DX[d], z + Room.DZ[d], 0), a = (d + 1) % 4;
                boolean ok = true;
                for (int i = -(width - 1) / 2; i <= width / 2 && ok; i++) {
                    int wx = x + Room.DX[a] * i, wz = z + Room.DZ[a] * i, fx = wx + Room.DX[d], fz = wz + Room.DZ[d];
                    ok = in(wx, wz) && face(wx, wz) == d && !claimed[wx + R][wz + R] && !inDoorway(wx, wz) && floor(fx, fz) == base && walkable(fx, fz) && at(fx, base, fz) == AIR && !nearDoor(fx, fz)
                            && floor(fx + Room.DX[d], fz + Room.DZ[d]) == base && walkable(fx + Room.DX[d], fz + Room.DZ[d]);
                }
                if (ok) sites.add(new int[]{x, z, d});
            }
        if (sites.isEmpty()) return false;
        int[] s = sites.get(rand.nextInt(sites.size()));
        int d = s[2], a = (d + 1) % 4;
        for (int i = -(width - 1) / 2; i <= width / 2; i++) claimed[s[0] + Room.DX[a] * i + R][s[1] + Room.DZ[a] * i + R] = true;
        for (int i = 0; i + 4 < parts.length; i += 5) {
            int along = (Integer) parts[i], out = (Integer) parts[i + 1] + 1, up = (Integer) parts[i + 2], turned = d + (Integer) parts[i + 4] & 3;
            int x = s[0] + Room.DX[a] * along + Room.DX[d] * out, z = s[1] + Room.DZ[a] * along + Room.DZ[d] * out;
            if (parts[i + 3] instanceof Integer) {
                int y = floor(x, z) + up;
                if (floor(x, z) > OPEN && at(x, y, z) == AIR && (up > 0 || !cuts(x, z))) put(x, y, z, (Integer) parts[i + 3]);
            } else if (up == 0) place(x, z, (Furniture) parts[i + 3], turned);
            else if (floor(x, z) > OPEN && at(x, floor(x, z) + up, z) == AIR) put(x, floor(x, z) + up, z, THINGS + ((Furniture) parts[i + 3]).ordinal() * 4 + turned);
        }
        return true;
    }

    /** The desk where somebody kept the books. */
    private void office() {
        scene(4, 0, 0, 0, Furniture.DESK, 0, 0, 1, 0, Furniture.STOOL, 2, 1, 0, 0, Furniture.BOOK_SHELF, 0, 1, 0, 1, Furniture.BOOK_SHELF, 0, -1, 0, 2, Furniture.NOTICE, 0, 0, 0, 2, Furniture.NOTICE, 0,
                2, 0, 0, Furniture.BARREL, 0, -1, 0, 0, Furniture.CANDLESTICK, 0);
    }

    /** Where the sexton hung his coat. */
    private void lodge() {
        scene(5, -2, 0, 1, Furniture.COATS, 0, -2, 0, 0, Furniture.BOOTS, 0, -1, 0, 1, Furniture.COATS, 0, 0, 0, 0, Furniture.SPADES, 0, 1, 0, 0, Furniture.BARREL, 0, 1, 0, 1, Furniture.TALLOW, 0,
                2, 0, 0, Furniture.ROPE_COIL, 0, 0, 0, 2, Furniture.NOTICE, 0, -1, 1, 0, Furniture.BUCKET, 1);
    }

    /** The bench the ringers sat on, under the board with their names. */
    private void ringersBench() {
        scene(5, -1, 0, 0, Furniture.BENCH, 0, 0, 0, 0, Furniture.BENCH, 0, 0, 0, 2, Furniture.PEAL_BOARD, 0, 1, 0, 0, Furniture.BARREL, 0, 1, 0, 1, HANDBELLS, 0, 2, 0, 1, Furniture.COATS, 0, 2, 0, 0, Furniture.BOOTS, 0,
                -2, 0, 0, Furniture.CANDLESTICK, 0);
    }

    private void founders() {
        scene(5, -1, 0, 0, Furniture.WORKBENCH, 0, -1, 0, 2, Furniture.TONGS, 0, 0, 0, 2, Furniture.TONGS, 0, 0, 0, 0, Furniture.WORKBENCH, 0, 0, 1, 0, Furniture.STOOL, 2, 1, 0, 0, Furniture.BUCKET, 0,
                2, 0, 0, Furniture.INGOTS, 0, -2, 0, 0, Furniture.TROLLEY, 1, 1, 0, 2, Furniture.SCONCE, 0);
    }

    private void patternShop() {
        scene(5, 0, 0, 2, Furniture.PATTERN, 0, -2, 0, 0, Furniture.CORE_SHELF, 0, -2, 0, 1, Furniture.CORE_SHELF, 0, -1, 0, 0, Furniture.BUCKET, 0, 1, 0, 0, MOULD, 0, 2, 0, 0, Furniture.CORE_SHELF, 0,
                2, 0, 1, Furniture.CORE_SHELF, 0, 0, 0, 0, Furniture.CANDLESTICK, 0);
    }

    /** A furnace mouth in the wall, with everything it eats beside it. */
    private void stokehole() {
        scene(5, 0, 0, 0, Furniture.FURNACE, 0, -1, 0, 0, Furniture.BELLOWS, 0, 1, 0, 0, Furniture.COKE, 0, 2, 0, 0, Furniture.COKE, 0, -2, 0, 0, Furniture.BUCKET, 0, 0, 0, 1, CARVED, 0, 0, 0, 2, STANCHION, 0,
                0, 0, 3, STANCHION, 0, 0, 0, 4, STANCHION, 0, 1, 0, 2, Furniture.TONGS, 0, -1, 0, 2, Furniture.SCONCE, 0);
    }

    /** Flowers, wax and a stone for somebody. */
    private void shrine() {
        scene(3, 0, 0, 0, Furniture.HEADSTONE, 0, 0, 1, 0, Furniture.WREATH, 0, -1, 0, 0, Furniture.TALLOW, 0, 1, 0, 0, Furniture.CANDLESTICK, 0, 1, 1, 0, CANDLES, 0, 0, 0, 2, Furniture.WREATH, 0);
    }

    private void porch() {
        scene(4, 0, 0, 0, Furniture.UMBRELLAS, 0, 1, 0, 0, Furniture.BENCH, 0, 2, 0, 0, Furniture.BENCH, 0, 1, 0, 2, Furniture.NOTICE, 0, -1, 0, 1, Furniture.COATS, 0, -1, 0, 0, Furniture.BOOTS, 0, 2, 0, 1, HANDBELLS, 0);
    }

    /** A bell rope with its grip at the height of a hand. */
    private void bellRope(int u, int v, int from) {
        int f = h(u, v);
        if (f <= OPEN || at(tx(u, v), f, tz(u, v)) != AIR) return;
        for (int y = Math.min(HIGH, from); y > f + 1; y--) if (at(tx(u, v), y, tz(u, v)) == AIR) set(u, y, v, ROPE);
        set(u, f + 1, v, thing(Furniture.SALLY, 0));
    }

    /** Lashed poles and boards, with a ladder up one side. */
    private void scaffold(int u, int v, int levels, int ladder) {
        if (!stand(u, v, Furniture.SCAFFOLD, 0)) return;
        int f = h(u, v);
        for (int i = 1; i < levels; i++) set(u, f + i, v, thing(Furniture.SCAFFOLD, 0));
        int du = ladder == 1 ? 1 : ladder == 3 ? -1 : 0, dv = ladder == 0 ? -1 : ladder == 2 ? 1 : 0;
        if (levels > 1) stand(u + du, v + dv, Furniture.LADDER, ladder);
    }

    private void puddle(int u0, int v0, double radius) {
        int r = (int) radius + 1;
        for (int u = u0 - r; u <= u0 + r; u++)
            for (int v = v0 - r; v <= v0 + r; v++) {
                int x = tx(u, v), z = tz(u, v), f = floor(x, z);
                if (f > OPEN && f == h(u0, v0) && !isWet(x, z) && !deck[x + R][z + R] && at(x, f, z) == AIR && dist(u - u0, v - v0) + Math.sin(u * 2.1 + v) * .5 < radius && !nearDoor(x, z)) put(x, f, z, SHALLOW);
            }
    }

    /** A few of something, close together but not in a row. */
    private void strew(Furniture f, int u, int v, int spread, int n) {
        for (int i = 0; i < n; i++) stand(u + rand.nextInt(spread * 2 + 1) - spread, v + rand.nextInt(spread * 2 + 1) - spread, f);
    }

    private void strew(int m, int u, int v, int spread, int n) {
        for (int i = 0; i < n; i++) {
            int a = u + rand.nextInt(spread * 2 + 1) - spread, b = v + rand.nextInt(spread * 2 + 1) - spread, f = h(a, b);
            if (f > OPEN && at(tx(a, b), f, tz(a, b)) == AIR && !nearDoor(tx(a, b), tz(a, b))) on(a, b, m);
        }
    }

    /** A proper corner, with a length of wall both ways, and not one step of a curve. */
    private boolean square(int x, int z) {
        for (int k = 0; k < 4; k++) {
            if (floor(x + Room.DX[k], z + Room.DZ[k]) != OUT) continue;
            for (int s = -1; s <= 1; s += 2) {
                int a = Room.DZ[k] * s, b = Room.DX[k] * s;
                if (floor(x + a, z + b) == OUT) continue;
                for (int i = 1; i < 4; i++) if (floor(x + a * i, z + b * i) == OUT || floor(x + a * i + Room.DX[k], z + b * i + Room.DZ[k]) != OUT) return false;
            }
        }
        return true;
    }

    /** What time leaves in any room: webs in the high corners, roots through the roof, silt and soot along the walls. */
    private void weather() {
        if (open) return;
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                int f = floor(x, z), t = roofOver(x, z);
                if (f <= OPEN) continue;
                int walls = 0, d = 0;
                for (int k = 0; k < 4; k++) if (floor(x + Room.DX[k], z + Room.DZ[k]) == OUT) {
                    walls++;
                    d = (k + 2) % 4;
                }
                boolean free = at(x, f, z) == AIR && !isWet(x, z) && !nearDoor(x, z);
                if (act == 0 && t < HIGH && t > f + 5 && rand.nextInt(19) == 0 && at(x, t - 1, z) == AIR) bay(x, t - 1, z, Furniture.ROOTS, rand.nextInt(4));
                if (walls == 0) {
                    if (free && act == 0 && f <= -1 && rand.nextInt(40) == 0) bay(x, f, z, Furniture.SILT, rand.nextInt(4));
                    continue;
                }
                if (walls == 2 && t < HIGH && square(x, z) && at(x, t - 2, z) == AIR && rand.nextInt(3) == 0) bay(x, t - 2, z, Furniture.COBWEB, d);
                if (!free) continue;
                int roll = rand.nextInt(act == 1 ? 26 : 22);
                if (act == 0 && roll < 3) bay(x, f, z, f < 0 ? Furniture.REEDS : Furniture.SILT, d);
                else if (act == 1 && roll < 2) bay(x, f, z, Furniture.COKE, d);
                else if (act == 2 && roll == 0) bay(x, f, z, Furniture.SLATES, d);
                else if (roll == 5) put(x, f, z, SHARDS);
            }
    }

    /** No corner that has to be fought in may be black: where nothing reaches, somebody has left a light. */
    private void kindle() {
        byte[] lit = new byte[vox.length];
        for (int y = LOW; y <= HIGH; y++)
            for (int x = -R; x <= R; x++)
                for (int z = -R; z <= R; z++) {
                    int m = at(x, y, z);
                    int l = m == CANDLES ? 13 : m == FIRE || m == LIQUID && act == 1 ? 15 : m == SKIN ? 9 : m >= THINGS ? thing(m).light : 0;
                    if (l > 0) shine(lit, x, y, z, l);
                }
        for (int x = -hx; x <= hx; x++) for (int z = -hz; z <= hz; z++) if (floor(x, z) > OPEN && (open || roofOver(x, z) >= HIGH)) shine(lit, x, floor(x, z), z, 14);
        for (int added = 0; added < 20; added++) {
            int bx = 0, bz = 0, dark = 7;
            for (int x = -hx; x <= hx; x++)
                for (int z = -hz; z <= hz; z++) {
                    if (!walkable(x, z)) continue;
                    int l = lit[((floor(x, z) + 1 - LOW) * SIZE + z + R) * SIZE + x + R];
                    if (l < dark) {
                        dark = l;
                        bx = x;
                        bz = z;
                    }
                }
            if (dark >= 7) return;
            // On the nearest wall if there is one, and otherwise standing by itself.
            int best = 7, px = bx, pz = bz, pd = -1;
            for (int a = -4; a <= 4; a++)
                for (int b = -4; b <= 4; b++) {
                    int x = bx + a, z = bz + b, f = floor(x, z);
                    // A lamp up on the bank does nothing for whoever is at the bottom of it.
                    if (f <= OPEN || Math.abs(f - floor(bx, bz)) > 1 || at(x, f + 2, z) != AIR || nearDoor(x, z) || Math.abs(a) + Math.abs(b) >= best) continue;
                    for (int d = 0; d < 4; d++) {
                        int m = at(x - Room.DX[d], f + 2, z - Room.DZ[d]);
                        if (m != WALL && m != LOW_WALL && m != PILLAR && m != ROCK && m != CLAY && m != BASE) continue;
                        best = Math.abs(a) + Math.abs(b);
                        px = x;
                        pz = z;
                        pd = d;
                    }
                }
            int f = floor(px, pz);
            if (pd >= 0) bay(px, f + 2, pz, Furniture.SCONCE, pd);
            else if (at(px, f, pz) != AIR) {
                shine(lit, px, f + 1, pz, 8);
                continue;
            } else if (act == 1) put(px, f, pz, CANDLES);
            else bay(px, f, pz, rand.nextInt(3) == 0 ? Furniture.TALLOW : Furniture.CANDLESTICK, rand.nextInt(4));
            shine(lit, px, f + (pd >= 0 ? 2 : 0), pz, pd >= 0 ? Furniture.SCONCE.light : 14);
        }
    }

    /** Spreads light the way the game will, so that a lamp behind a wall does not count. */
    private void shine(byte[] lit, int x0, int y0, int z0, int level) {
        Deque<int[]> todo = new ArrayDeque<int[]>();
        todo.add(new int[]{x0, y0, z0, level});
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            if (!in(c[0], c[2]) || c[1] < LOW || c[1] > HIGH) continue;
            int i = ((c[1] - LOW) * SIZE + c[2] + R) * SIZE + c[0] + R, m = vox[i];
            if (lit[i] >= c[3] || c[3] < level && opaque(m)) continue;
            lit[i] = (byte) c[3];
            if (c[3] < 2) continue;
            for (int d = 0; d < 4; d++) todo.add(new int[]{c[0] + Room.DX[d], c[1], c[2] + Room.DZ[d], c[3] - 1});
            todo.add(new int[]{c[0], c[1] + 1, c[2], c[3] - 1});
            todo.add(new int[]{c[0], c[1] - 1, c[2], c[3] - 1});
        }
    }

    private static boolean opaque(int m) {
        return m >= MOTTO && m < THINGS || m >= FLOOR && m <= ROCK && m != BEAM || m >= CLAY && m <= GREEN || m >= LOW_WALL && m <= SKIN || m == COFFIN;
    }

    /** The reward needs a clear cell that can be reached, as close to the middle of the plan as possible. */
    private void settleFocus() {
        boolean[][] seen = reach();
        double best = 1e9;
        int fx = focusX, fz = focusZ;
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                if (!seen[x + R][z + R] || !empty(x, floor(x, z), z)) continue;
                int free = 0;
                for (int d = 0; d < 4; d++) if (in(x + Room.DX[d], z + Room.DZ[d]) && seen[x + Room.DX[d] + R][z + Room.DZ[d] + R]) free++;
                if (room.type.fight && free < 4 || free == 0) continue;
                double d = dist(x - fx, z - fz);
                if (d < best) {
                    best = d;
                    focusX = x;
                    focusZ = z;
                }
            }
    }
}
