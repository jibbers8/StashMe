package com.riftfall.core;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Random;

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
    public static final byte AIR = 0, FLOOR = 1, PATH = 2, BASE = 3, WALL = 4, PILLAR = 5, TRIM = 6, ACCENT = 7, BEAM = 8, ROCK = 9,
            CLAY = 10, BRONZE = 11, GREEN = 12, LIGHT = 13, BARS = 14, LIQUID = 15, SLAB = 16, BARRIER = 17, PLANK = 18, FIRE = 19,
            STEP = 20; // and 21 to 23: rising to the north, east, south and west
    // Things that can be walked through
    public static final byte CANDLES = 30, ROPE = 31, CRACK = 32, SHARDS = 33;
    // Things that cannot
    public static final byte BELL = 40, GREAT_BELL = 41, COFFIN = 42, MOULD = 43, HANDBELLS = 44;

    public final Room room;
    public final int act;
    /** No walls or roof, only the drop. */
    public final boolean open;
    /** Where the reward, the way down or the fixture appears. */
    public int focusX, focusZ;

    private final byte[] vox = new byte[SIZE * SIZE * (HIGH - LOW + 1)];
    private final int[][] ground = new int[SIZE][SIZE];
    private final int[][] roof = new int[SIZE][SIZE];
    private final byte[][] skin = new byte[SIZE][SIZE];
    /** Cells whose surface is water, lava or another thing nobody should stand in. */
    private final boolean[][] wet = new boolean[SIZE][SIZE];
    /** Cells that are a deck with space beneath rather than solid ground. */
    private final boolean[][] deck = new boolean[SIZE][SIZE];
    /** Cells whose edges are cut into stairs. */
    private final boolean[][] steps = new boolean[SIZE][SIZE];
    private final Random rand;
    private final int turn, hx, hz;
    private final boolean flip;

    public RoomPlan(Room room, int act) {
        this.room = room;
        this.act = act;
        this.open = act == 2 && room.type.fight && room.type != RoomType.BOSS;
        rand = new Random(room.decorSeed);
        turn = room.turn;
        flip = (room.variant & 1) == 1;
        hx = room.halfX;
        hz = room.halfZ;
        for (int[] a : ground) Arrays.fill(a, OUT);
        draw();
        cutDoorways();
        joinUp();
        solidify();
        if (!open) enclose();
        dress();
        settleFocus();
    }

    // ---- reading

    private static boolean in(int x, int z) {
        return x >= -R && x <= R && z >= -R && z <= R;
    }

    public byte at(int x, int y, int z) {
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

    public static boolean solid(byte m) {
        return m != AIR && m != LIQUID && !(m >= CANDLES && m < BELL) && !(m >= STEP && m <= STEP + 3);
    }

    /** Dry floor with room to stand on it. */
    public boolean walkable(int x, int z) {
        int f = floor(x, z);
        return f > OPEN && !isWet(x, z) && !solid(at(x, f, z)) && !solid(at(x, f + 1, z));
    }

    // ---- drawing

    private void put(int x, int y, int z, int m) {
        if (in(x, z) && y >= LOW && y <= HIGH) vox[((y - LOW) * SIZE + z + R) * SIZE + x + R] = (byte) m;
    }

    private int tx(int u, int v) {
        int w = flip ? -v : v;
        return turn == 0 ? u : turn == 1 ? -w : turn == 2 ? -u : w;
    }

    private int tz(int u, int v) {
        int w = flip ? -v : v;
        return turn == 0 ? w : turn == 1 ? u : turn == 2 ? -w : -u;
    }

    private void cell(int u, int v, int h) {
        int x = tx(u, v), z = tz(u, v);
        if (Math.abs(x) > hx || Math.abs(z) > hz) return;
        ground[x + R][z + R] = h;
        wet[x + R][z + R] = deck[x + R][z + R] = false;
        skin[x + R][z + R] = FLOOR;
    }

    private void skin(int u, int v, int m) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) skin[x + R][z + R] = (byte) m;
    }

    private void step(int u, int v) {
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

    private void span(int u, int v, int h, int m) {
        cell(u, v, h);
        int x = tx(u, v), z = tz(u, v);
        if (!in(x, z)) return;
        deck[x + R][z + R] = true;
        skin[x + R][z + R] = (byte) m;
    }

    private int h(int u, int v) {
        return floor(tx(u, v), tz(u, v));
    }

    private void top(int u, int v, int y) {
        int x = tx(u, v), z = tz(u, v);
        if (in(x, z)) roof[x + R][z + R] = y;
    }

    private void set(int u, int y, int v, int m) {
        put(tx(u, v), y, tz(u, v), m);
    }

    /** Places something on the floor, if there is a floor. */
    private void on(int u, int v, int m) {
        int f = h(u, v);
        if (f > OPEN && !isWet(tx(u, v), tz(u, v))) set(u, f, v, m);
    }

    private void column(int u, int v, int radius, int height, int m) {
        for (int a = -radius; a <= radius; a++)
            for (int b = -radius; b <= radius; b++) {
                if (radius > 1 && Math.abs(a) == radius && Math.abs(b) == radius) continue;
                int f = h(u + a, v + b);
                if (f <= OPEN) continue;
                for (int y = f; y < height; y++) set(u + a, y, v + b, y == f || y == height - 1 ? TRIM : m);
            }
    }

    private void hang(int u, int v, int from, int to, int m) {
        for (int y = from; y > to; y--) set(u, y, v, ROPE);
        set(u, to, v, m);
    }

    /** Radius of a bell at a height, both as fractions: a flared lip, a waist and a shoulder. */
    private static double profile(double t) {
        if (t < .12) return 1 - t * 1.4;
        if (t < .45) return .83 - (t - .12) * .55;
        if (t < .8) return .65 - (t - .45) * .25;
        return .56 - (t - .8) * 1.6;
    }

    /**
     * A bell too big to be one block, with its mouth at the given point.
     *
     * @param tilt  radians it leans over towards u
     * @param chip  how much of the lip is missing, from 0 to 1
     * @param cover true for a solid mass, false for a hollow shell
     */
    private void bell(double u0, double y0, double v0, double radius, double height, double tilt, double chip, boolean cover, int metal, int band) {
        double cos = Math.cos(tilt), sin = Math.sin(tilt), phase = rand.nextDouble() * 6.28;
        int reach = (int) Math.ceil(Math.max(radius, height)) + 2;
        for (int u = (int) u0 - reach; u <= u0 + reach; u++)
            for (int v = (int) v0 - reach; v <= v0 + reach; v++)
                for (int y = (int) y0 - reach; y <= y0 + reach; y++) {
                    double a = u - u0, b = y - y0, c = v - v0;
                    double axial = b * cos + a * sin, side = a * cos - b * sin;
                    double t = axial / height, r = Math.sqrt(side * side + c * c);
                    if (t < 0 || t > 1.02) continue;
                    double edge = radius * profile(Math.min(1, t));
                    if (r > edge + .5 || !cover && r < edge - .65 && t < .97) continue;
                    double angle = Math.atan2(c, side) + phase;
                    if (t < chip * (.55 + .45 * Math.sin(angle * 2) + .25 * Math.sin(angle * 5))) continue;
                    set(u, y, v, Math.abs(t - .16) < .5 / height || Math.abs(t - .78) < .5 / height ? band : metal);
                }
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
            default: askew(L);
        }
    }

    // ---- the undercroft

    /** Two ramps wind down a shaft to the bell that fell in it. */
    private void well() {
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                double d = dist(u, v);
                if (d > 16.4) continue;
                double around = (Math.atan2(v, u) / Math.PI + 2.25) % 1;
                cell(u, v, d > 11.6 ? 0 : d > 6.6 ? -1 - (int) (around * 5) : -6);
                if (d > 6.6 && d <= 11.6) {
                    step(u, v);
                    skin(u, v, PATH);
                } else if (d <= 6.6 && rand.nextInt(3) == 0) skin(u, v, ROCK);
                if (Math.abs(d - 11.9) < .5) skin(u, v, TRIM);
                top(u, v, d < 3 ? 22 : (int) (13 - d * d / 38));
            }
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * (i + .5) / 8;
            int u = (int) Math.round(Math.cos(a) * 13), v = (int) Math.round(Math.sin(a) * 13);
            if (i % 4 == 0 || i % 4 == 3) column(u, v, 0, 9, PILLAR);
            else if (i % 2 == 0) on(u, v, CANDLES);
        }
        bell(-1, -7, 0, 4.2, 6, .5, .25, true, GREEN, ACCENT);
        for (int y = -1; y < 22; y++) set(2, y, 0, ROPE);
        for (int i = 0; i < 5; i++) on(rand.nextInt(11) - 5, rand.nextInt(11) - 5, i < 3 ? SHARDS : CANDLES);
    }

    /** The nave has sunk and flooded, the aisles have not, and one bay of the vault is down. */
    private void nave(int L, int W) {
        int fall = 6 + rand.nextInt(3);
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                int av = Math.abs(v), au = Math.abs(u);
                if (av > 9 && au > 12 - (av - 9)) continue;
                boolean stair = au <= 2;
                int h = av >= 6 || au >= 13 ? 0 : stair ? Math.max(-2, av - 6) : au >= 12 ? -1 : -2;
                cell(u, v, h);
                if (stair || au >= 12) step(u, v);
                if (h == 0 && av <= 1 || h == -2 && av <= 1) skin(u, v, PATH);
                if (av == 6 || au == 13 && av < 6) skin(u, v, TRIM);
                if (h == -2 && av <= 4 && av >= 2 && (au + rand.nextInt(3)) % 5 < 2) drown(u, v, -2);
                boolean rib = au % 4 == 3;
                top(u, v, (av <= 5 ? 13 - v * v / 7 : 8 - (av - 6) / 3) - (rib ? 1 : 0));
            }
        for (int u = -11; u <= 11; u++) {
            if (Math.abs(u) % 4 != 3) continue;
            for (int s = -1; s <= 1; s += 2) {
                if (s > 0 && Math.abs(u - fall) <= 2) continue;
                column(u, 6 * s, 0, 9, PILLAR);
                if (rand.nextInt(2) == 0) on(u, 7 * s, CANDLES);
            }
        }
        // Pews, still in rows.
        for (int u = -10; u <= 10; u += 2)
            for (int s = -1; s <= 1; s += 2) {
                if (Math.abs(u) < 4 || rand.nextInt(4) == 0) continue;
                for (int v = 2; v <= 4; v++) if (rand.nextInt(6) > 0 && h(u, v * s) == -2) {
                    cell(u, v * s, -2);
                    on(u, v * s, PLANK);
                }
            }
        // The fall: a slope of masonry under an open bay.
        for (int u = fall - 5; u <= fall + 5; u++)
            for (int v = 2; v <= W; v++) {
                double d = dist(u - fall, (v - 9) * .8) + rand.nextDouble() * .8;
                if (d > 5 || h(u, v) == OUT) continue;
                cell(u, v, Math.max(h(u, v), (int) Math.round(3.4 - d)));
                skin(u, v, ROCK);
                step(u, v);
                if (d < 3.5) top(u, v, 19);
            }
        for (int s = -1; s <= 1; s += 2) hang(-4 * s, 0, 12, 7, BELL);
    }

    /** What came through the roof lies across the crack it made. The two halves are joined where the floor held. */
    private void fallenBell() {
        double p = rand.nextDouble() * 6, q = rand.nextDouble() * 6;
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                double a = Math.atan2(v, u), d = dist(u, v), rim = 15.2 + Math.sin(a * 3 + p) * 1.1 + Math.sin(a * 7 + q) * .7;
                if (d > rim) continue;
                double crack = Math.abs(v - 3 * Math.sin(u * .28 + p) - u * .25), wide = 1.1 + 1.5 * Math.abs(Math.sin(u * .5 + q));
                cell(u, v, crack < 5 ? -1 : d > 12 && crack > 9 ? 1 : 0);
                step(u, v);
                if (crack < 6 && rand.nextInt(2) == 0) skin(u, v, ROCK);
                boolean bridge = Math.abs(Math.abs(u) - 10) <= 1;
                if (crack < wide && !bridge) drown(u, v, -2);
                double hole = dist(u - 1, v) + Math.sin(a * 5) * .8;
                top(u, v, hole < 6 ? 23 : hole < 7 ? 13 : 10 + (int) (Math.sin(u * .7 + p) + Math.sin(v * .6 + q)));
            }
        bell(-6, 3, 0, 6.5, 11, 1.35, .3, false, GREEN, ACCENT);
        for (int i = 0; i < 9; i++) on(rand.nextInt(25) - 12, rand.nextInt(25) - 12, i < 6 ? SHARDS : CANDLES);
        cracks(0, 0, 9, 12);
        for (int i = 0; i < 4; i++) {
            int u = rand.nextInt(21) - 10, v = rand.nextInt(21) - 10;
            if (dist(u, v) > 8) boulder(u, v);
        }
    }

    /** Graves cut into a hillside, five terraces of them, with the coffins working loose from the walls. */
    private void burialStair(int L, int W) {
        int a = 5 + rand.nextInt(3), b = rand.nextInt(5) - 2;
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(u) + Math.abs(v) > L + W - 5) continue;
                double w = u + 2.2 * Math.sin(v * .33 + a);
                int h = w < -10 ? -4 : w < -4 ? -2 : w < 4 ? 0 : w < 10 ? 2 : 4;
                cell(u, v, h);
                top(u, v, 9 + Math.max(0, h) + (int) Math.round(1.5 * Math.cos(v * .3)));
                if (Math.abs(v) > 12 && rand.nextInt(3) == 0) skin(u, v, ROCK);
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
                skin(u + 1, v, TRIM);
            }
        for (int i = 0; i < 22; i++) {
            int u = rand.nextInt(2 * L - 3) - L + 2, v = rand.nextInt(2 * W - 3) - W + 2;
            if (h(u, v) <= OPEN || h(u, v) % 2 != 0 || at(tx(u, v), h(u, v), tz(u, v)) != AIR) continue;
            on(u, v, rand.nextInt(3) == 0 ? SLAB : TRIM);
        }
    }

    /** A vaulted passage runs all the way round the tower where the ropes come down. */
    private void ringingTower() {
        for (int u = -16; u <= 16; u++)
            for (int v = -16; v <= 16; v++) {
                double d = dist(u, v);
                int oct = Math.max(Math.max(Math.abs(u), Math.abs(v)), (int) Math.round((Math.abs(u) + Math.abs(v)) * .72));
                if (oct > 16) continue;
                int diag = Math.abs(Math.abs(u) - Math.abs(v));
                cell(u, v, d < 7.4 ? 1 : 0);
                step(u, v);
                if (d < 7.4) skin(u, v, d > 5.6 ? TRIM : Math.abs(d - 3.5) < .5 ? ACCENT : PATH);
                else if (Math.abs(oct - 11) == 0) skin(u, v, PATH);
                top(u, v, d < 5.6 ? 23 : 7 - Math.abs(oct - 11) / 3);
                boolean drum = d >= 5.6 && d < 7.4 && diag > 2;
                if (drum) for (int y = 1; y < 24; y++) set(u, y, v, y == 4 || y == 9 || y == 16 ? TRIM : y == 1 ? BASE : WALL);
                else if (d >= 5.6 && d < 7.4) for (int y = 5; y < 24; y++) set(u, y, v, y == 5 ? ACCENT : WALL);
            }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            int u = (int) Math.round(Math.cos(a) * 3.5), v = (int) Math.round(Math.sin(a) * 3.5);
            hang(u, v, 22, 4 + i % 3, i % 2 == 0 ? BELL : ROPE);
            int bu = (int) Math.round(Math.cos(a + .39) * 15), bv = (int) Math.round(Math.sin(a + .39) * 15);
            column(bu, bv, 1, 7, PILLAR);
            int cu = (int) Math.round(Math.cos(a + .39) * 11), cv = (int) Math.round(Math.sin(a + .39) * 11);
            if (i % 3 != 1) on(cu, cv, i % 2 == 0 ? HANDBELLS : CANDLES);
        }
    }

    // ---- the casting floor

    /** The mould stands in a pit with catwalks over it and the runner still leading to its mouth. */
    private void castingPit(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                int au = Math.abs(u), av = Math.abs(v);
                if (au + av > 27) continue;
                boolean pit = au <= 10 && av <= 10 && au + av <= 17;
                cell(u, v, pit ? -5 : 0);
                if (pit) skin(u, v, rand.nextInt(3) == 0 ? ROCK : BASE);
                else if (au <= 11 && av <= 11 && au + av <= 19) skin(u, v, TRIM);
                top(u, v, 10 + Math.floorMod(u, 8) / 2);
            }
        bell(-3, -5, 4, 4.4, 8, 0, 0, true, CLAY, BASE);
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i <= 5; i++)
                for (int w = 0; w < 3; w++) {
                    // Stairs hug the pit wall on opposite sides.
                    int u = s * (5 - i), v = s * (-10 + w);
                    cell(u, v, -i);
                    step(u, v);
                    skin(u, v, TRIM);
                }
        for (int u = -11; u <= 11; u++) for (int v = -4; v <= -2; v++) span(u, v, 0, v == -3 ? BARS : TRIM);
        for (int v = -4; v <= 11; v++) for (int u = 4; u <= 6; u++) span(u, v, 0, u == 5 ? BARS : TRIM);
        for (int u = -L; u <= -8; u++) {
            if (Math.abs(u + 12) <= 1) continue;
            cell(u, 4, 0);
            drown(u, 4, 0);
        }
        for (int s = -1; s <= 1; s += 2) {
            on(13 * s, 9 * s, MOULD);
            on(9 * s, 13 * s, MOULD);
            hang(s * 8, s * 7, 10, 2, BELL);
            on(-8 * s, 6 * s, CANDLES);
        }
        for (int i = 0; i < 4; i++) set(-3, 4 + i * 2, 4, BARS);
    }

    /** Molten bronze branches across the floor from the furnace to the moulds it feeds. */
    private void runners(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(v) > W - 3 && Math.floorMod(u + 2, 10) < 3) continue;
                cell(u, v, u < -10 ? 2 : u == -10 ? 1 : 0);
                if (u == -10) step(u, v);
                if (u == -11) skin(u, v, TRIM);
                top(u, v, 9 + (Math.floorMod(v + W, 10) < 5 ? 2 : 0) - (Math.floorMod(v + W, 5) == 0 ? 1 : 0));
            }
        int from = rand.nextBoolean() ? 1 : -1;
        int[] ends = {-W + 4, -W / 3, W / 4 + 1, W - 4};
        for (int u = -15; u <= -9; u++) for (int v = 4 * from; Math.abs(v - 4 * from) < 2; v++) drown(u, v, h(u, v));
        for (int e = 0; e < 4; e++) {
            int v = 4 * from, stop = 9 - e % 2 * 4;
            for (int u = -9; u <= stop; u++) {
                boolean plate = Math.abs(u - (e % 2 == 0 ? 2 : -3)) <= 1;
                if (u > -9 + e * 2 && v != ends[e]) {
                    v += Integer.signum(ends[e] - v);
                    if (!plate) drown(u, v - Integer.signum(ends[e] - 4 * from), 0);
                }
                if (plate) skin(u, v, BARS);
                else drown(u, v, 0);
            }
            bell(stop + 2, 0, ends[e], 2.2, 3.4, 0, 0, true, CLAY, e % 2 == 0 ? BRONZE : CLAY);
        }
        for (int i = 0; i < 7; i++) on(rand.nextInt(2 * L - 4) - L + 2, (rand.nextBoolean() ? 1 : -1) * (W - 1 - rand.nextInt(3)), i < 3 ? MOULD : i < 5 ? CANDLES : SHARDS);
        for (int s = -1; s <= 1; s += 2) column(-7, s * 10, 1, 9, PILLAR);
        for (int s = -1; s <= 1; s += 2) column(6, s * 7, 0, 9, PILLAR);
    }

    /** Tiers step down to where the great ladle hangs. Everything rolls towards the middle, including you. */
    private void ladle(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u - 5, v * .9);
                if (dist(u, v) > 18.5) continue;
                int h = d < 6 ? -3 : Math.min(3, (int) ((d - 6) / 2.4) - 2);
                cell(u, v, h);
                step(u, v);
                skin(u, v, h == -3 ? BASE : (h & 1) == 0 ? FLOOR : TRIM);
                if (h == -3 && Math.abs(d - 4) < .5) skin(u, v, ACCENT);
                top(u, v, 11 + (int) (d < 7 ? 4 : 0) - (Math.floorMod(u, 6) == 0 ? 1 : 0));
            }
        // The ladle is a bell the wrong way up, which is all a ladle is.
        for (int y = 0; y < 5; y++)
            for (int u = -5; u <= 5; u++)
                for (int v = -5; v <= 5; v++) {
                    double r = dist(u, v), edge = 2.6 + y * .42;
                    if (r > edge + .4 || y > 0 && r < edge - .7) {
                        if (r < edge && y == 3) set(5 + u, 4 + y, v, FIRE);
                        continue;
                    }
                    set(5 + u, 4 + y, v, y == 4 ? ACCENT : BRONZE);
                }
        for (int s = -1; s <= 1; s += 2) for (int y = 9; y < 15; y++) set(5, y, 4 * s, BARS);
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4;
            int u = (int) (Math.cos(a) * 13), v = (int) (Math.sin(a) * 13);
            if (i % 3 == 0) column(u, v, 0, 9, PILLAR);
            else on(u, v, i % 3 == 1 ? MOULD : CANDLES);
        }
    }

    /** Clay bells of every size, left where they set. Good cover, and never the same maze. */
    private void mouldYard(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(u) > L - 3 && Math.abs(v) > W - 3) continue;
                double heap = Math.sin(u * .4 + variantPhase()) + Math.sin(v * .5);
                cell(u, v, heap > 1.35 ? 1 : 0);
                step(u, v);
                skin(u, v, rand.nextInt(4) == 0 ? ROCK : CLAY + (rand.nextInt(3) == 0 ? 0 : FLOOR - CLAY));
                top(u, v, Math.floorMod(u, 5) == 0 ? 8 : 9 + (Math.abs(v) < 5 ? 2 : 0));
            }
        double[][] put = new double[14][];
        int n = 0;
        for (int tries = 0; tries < 200 && n < put.length; tries++) {
            double r = n < 2 ? 4 : n < 6 ? 2.8 : 1.6;
            int u = rand.nextInt(2 * L - 7) - L + 4, v = rand.nextInt(2 * W - 7) - W + 4;
            boolean ok = Math.min(Math.abs(u), Math.abs(v)) > r - .5;
            for (int i = 0; i < n; i++) ok &= dist(u - put[i][0], v - put[i][1]) > r + put[i][2] + 2.6;
            if (!ok) continue;
            put[n] = new double[]{u, v, r};
            boolean broken = n == 1 || n == 4;
            // A cracked one still has its casting inside.
            bell(u, h(u, v), v, r, r * 1.7, broken ? 0 : (rand.nextDouble() - .5) * .15, broken ? .7 : 0, !broken, CLAY, broken ? BASE : CLAY);
            if (broken) bell(u, h(u, v), v, r * .55, r, .2, 0, true, BRONZE, ACCENT);
            n++;
        }
        for (int s = -1; s <= 1; s += 2) for (int u = -10; u <= 10; u += 5) for (int y = 5 + rand.nextInt(3); y < 9; y++) set(u, y, s * 6, BARS);
        for (int i = 0; i < 6; i++) on(rand.nextInt(2 * L - 4) - L + 2, rand.nextInt(2 * W - 4) - W + 2, CANDLES);
    }

    private double variantPhase() {
        return room.variant * .8;
    }

    /** Scales for weighing bells. One pan is down, one is up, and the beam between them is overhead. */
    private void weighhouse(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                double a = dist(u + 8, v), b = dist(u - 8, v);
                if (a > 11.8 && b > 11.8 && Math.abs(v) > 7) continue;
                int h = a < 6 ? -3 : a < 7 ? -2 : a < 8 ? -1 : b < 5 ? 4 : b < 6 ? 3 : b < 7 ? 2 : b < 8 ? 1 : 0;
                cell(u, v, h);
                step(u, v);
                if (a < 6 || b < 5) skin(u, v, Math.abs(a - 4) < .5 || Math.abs(b - 3.5) < .5 ? ACCENT : BRONZE);
                top(u, v, 14 - Math.abs(v) / 3);
            }
        for (int u = -13; u <= 13; u++) {
            int y = 9 + Math.round(u * .22f);
            set(u, y, 0, BEAM);
            set(u, y + 1, 0, Math.abs(u) < 3 ? ACCENT : BEAM);
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (i + .5) / 2;
            int u = (int) Math.round(Math.cos(a) * 4), v = (int) Math.round(Math.sin(a) * 4);
            for (int y = -3; y < 8; y++) set(u - 8, y, v, ROPE);
            for (int y = 4; y < 11; y++) set(u + 8, y, v, ROPE);
        }
        column(0, 5, 1, 13, PILLAR);
        column(0, -5, 1, 13, PILLAR);
        for (int i = 0; i < 6; i++) on(rand.nextInt(9) - 4, (rand.nextBoolean() ? 1 : -1) * (7 + rand.nextInt(3)), i < 3 ? HANDBELLS : CANDLES);
        on(-8, 2, BELL);
    }

    // ---- the belfry, inverted

    /** Timber and bells and nothing underneath. */
    private void bellFrame(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                boolean a = Math.abs(u) <= 2 || Math.abs(Math.abs(u) - 13) <= 2, b = Math.abs(v) <= 2 || Math.abs(Math.abs(v) - 13) <= 2;
                if (!a && !b || Math.abs(u) > 15 && Math.abs(v) > 2 || Math.abs(v) > 15 && Math.abs(u) > 2) continue;
                span(u, v, 0, Math.abs(u) % 13 == 0 && a || Math.abs(v) % 13 == 0 && b ? BEAM : PLANK);
            }
        int gone = rand.nextInt(4);
        for (int s = 0; s < 4; s++) {
            int su = s % 2 * 2 - 1, sv = s / 2 * 2 - 1;
            // The bells hang between the walkways at four different heights.
            double r = 3.1;
            int y = new int[]{-4, 0, 3, 6}[(s + gone) % 4];
            bell(7.5 * su, y, 7.5 * sv, r, 5, 0, s == gone ? .4 : 0, false, s == gone ? GREEN : BRONZE, ACCENT);
            for (int k = y + 5; k < 14; k++) set((int) Math.round(7.5 * su), k, (int) Math.round(7.5 * sv), ROPE);
            for (int t = 2; t <= 13; t += 11) for (int k = 0; k < 14; k++) set(t * su + (t == 2 ? su : 0), k, 13 * sv + (t == 2 ? 2 * sv : 0), t == 2 ? AIR : BEAM);
            on(3 * su, 3 * sv, AIR);
        }
        for (int s = -1; s <= 1; s += 2)
            for (int k = -13; k <= 13; k++) {
                set(k, 14, 13 * s, BEAM);
                set(13 * s, 14, k, BEAM);
                if (Math.abs(k) != 13 && k % 4 == 0) hang(k, 13 * s, 13, 7 + Math.abs(k) / 4, BELL);
            }
        for (int s = -1; s <= 1; s += 2) for (int k = -13; k <= 13; k++) set(k, 14, Math.round(7.5f * s), BEAM);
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
                skin(u, v, Math.abs(d - 12.5) < .5 || Math.abs(d - 4.5) < .5 ? ACCENT : d > 14.4 ? GREEN : hub ? BRONZE : rim ? FLOOR : BEAM);
            }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * i / 6 + .26;
            int u = (int) Math.round(Math.cos(a) * 11.6), v = (int) Math.round(Math.sin(a) * 11.6);
            if (Math.min(Math.abs(u), Math.abs(v)) <= 2) continue;
            // Lifting pins: one for each stroke of the hour.
            if (i % 2 == 0) for (int y = 0; y < 3; y++) set(u, y, v, y == 2 ? ACCENT : GREEN);
            else on(u, v, CANDLES);
        }
        for (int y = 10; y <= HIGH; y++) set(0, y, 0, ROPE);
        bell(0, 6, 0, 2.6, 4, 0, 0, false, BRONZE, ACCENT);
    }

    /** The floor kept the shape of the last note. Doors are at the still points. */
    private void standingWave(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 16.4 || d < 6.4) continue;
                double wave = Math.sin(2 * a);
                int h = (int) Math.round(wave * 4);
                cell(u, v, h);
                step(u, v);
                skin(u, v, Math.abs(d - 11.5) < .6 ? ACCENT : (Math.round(d) & 1) == 0 ? FLOOR : PATH);
            }
        bell(0, 1, 0, 5, 8, 0, .2, false, GREEN, ACCENT);
        for (int y = 9; y <= HIGH; y++) set(0, y, 0, ROPE);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * i / 8 + .2, r = i % 2 == 0 ? 15 : 8;
            on((int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r), i % 4 == 1 ? CANDLES : i % 4 == 3 ? SHARDS : HANDBELLS);
        }
    }

    /** The tip of a spire, broken off and landed point up. */
    private void spire(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 16.2 + Math.sin(a * 4 + 1) * .8) continue;
                int h = Math.max(0, Math.min(6, (int) ((13.5 - d) / 1.7)));
                cell(u, v, h);
                step(u, v);
                skin(u, v, (h & 1) == 1 ? GREEN : PATH);
                boolean split = d > 8 && d < 13.6 && Math.abs(Math.sin(a * 2 + .8)) > .93;
                if (split) gap(u, v);
            }
        for (int y = 6; y < 12; y++) set(0, y, 0, y == 9 ? ACCENT : TRIM);
        for (int s = -1; s <= 1; s += 2) set(s, 9, 0, ACCENT);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (i + .5) / 2;
            int u = (int) Math.round(Math.cos(a) * 14), v = (int) Math.round(Math.sin(a) * 14);
            column(u, v, 1, 3 + rand.nextInt(6), PILLAR);
            on((int) Math.round(Math.cos(a + .4) * 14), (int) Math.round(Math.sin(a + .4) * 14), CANDLES);
        }
    }

    /** One whole pitch of the church roof, slates and chimneys and holes. */
    private void fallenRoof(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(v) == W && Math.floorMod(u, 5) < 2 || Math.abs(u) == L && Math.abs(v) > 2 && rand.nextBoolean()) continue;
                int h = 4 - Math.abs(v) / 3;
                cell(u, v, h);
                step(u, v);
                skin(u, v, v == 0 ? ACCENT : Math.abs(u) == 9 ? BEAM : rand.nextInt(5) == 0 ? GREEN : BASE);
            }
        for (int i = 0; i < 4; i++) {
            int cu = (i % 2 * 2 - 1) * (4 + rand.nextInt(3)) + (i < 2 ? 5 : 0) * (i % 2 * 2 - 1), cv = (i / 2 * 2 - 1) * (6 + rand.nextInt(3));
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) if (dist(u, v) < 1.6 + rand.nextDouble()) gap(cu + u, cv + v);
        }
        for (int s = -1; s <= 1; s += 2) {
            column(s * 6, -s * 4, 1, 8, PILLAR);
            on(s * 13, s * 5, CANDLES);
            on(s * 7, s * 2, CANDLES);
        }
        bell(-13, 4, 0, 1.6, 2.6, 0, 0, false, BRONZE, ACCENT);
    }

    // ---- arenas: the middle stays level, because the boss needs it

    private void graveBowl(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (d > 17.4) continue;
                cell(u, v, d > 16.3 ? 2 : d > 15 ? 1 : 0);
                step(u, v);
                skin(u, v, Math.abs(d - 6) < .5 || Math.abs(d - 13) < .5 ? ACCENT : d < 6 ? PATH : d > 15 ? TRIM : FLOOR);
                top(u, v, d < 4 + Math.sin(Math.atan2(v, u) * 5) * .8 ? 25 : (int) (17 - d * d / 45));
            }
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * (i + .5) / 12;
            on((int) Math.round(Math.cos(a) * 16.6), (int) Math.round(Math.sin(a) * 16.6), i % 3 == 0 ? CANDLES : i % 3 == 1 ? COFFIN : TRIM);
        }
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 3 + .4;
            hang((int) Math.round(Math.cos(a) * 11), (int) Math.round(Math.sin(a) * 11), 13, 9 - i % 3, BELL);
        }
        cracks(0, 0, 9, 11);
    }

    private void pouringFloor(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (Math.max(Math.abs(u), Math.abs(v)) > 17 || Math.abs(u) + Math.abs(v) > 27) continue;
                cell(u, v, 0);
                skin(u, v, d < 4 ? BRONZE : Math.abs(d - 7) < .5 || Math.abs(d - 12.5) < .5 ? ACCENT : Math.cos(a * 8) > .96 && d > 7 ? TRIM : FLOOR);
                if (d > 13.6 && d < 15.6 && Math.min(Math.abs(u), Math.abs(v)) > 3) drown(u, v, 0);
                top(u, v, d < 5 ? 22 : 13 + Math.floorMod(u + v, 8) / 3);
            }
        for (int s = 0; s < 4; s++) {
            int su = s % 2 * 2 - 1, sv = s / 2 * 2 - 1;
            bell(12 * su, 0, 13 * sv, 2.4, 5, 0, 0, true, CLAY, CLAY);
            hang(8 * su, 8 * sv, 14, 8, BELL);
        }
    }

    /** The last fight is inside the bell itself, with the crack that ended it letting in the sky. */
    private void insideTheBell(int L) {
        double crack = Math.PI / 4 + (rand.nextInt(4)) * Math.PI / 2;
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (d > 17.4) continue;
                cell(u, v, 0);
                skin(u, v, Math.abs(d - 5) < .5 || Math.abs(d - 10) < .5 || Math.abs(d - 15) < .5 ? ACCENT : d < 5 ? BRONZE : (Math.round(d) & 1) == 0 ? PATH : FLOOR);
                top(u, v, 25);
            }
        for (int u = -20; u <= 20; u++)
            for (int v = -20; v <= 20; v++)
                for (int y = 0; y < 25; y++) {
                    double d = dist(u, v), edge = 18.4 * profile(y / 27.0 * .95 + .02) + .4, a = Math.atan2(v, u);
                    double off = Math.abs(Math.IEEEremainder(a - crack - Math.sin(y * .9) * .07, 2 * Math.PI)) * d;
                    if (d > edge + .7 || d < edge - .7 || y < 17 && off < 2.2 - y * .11) continue;
                    set(u, y, v, y == 5 || y == 6 || y == 19 ? ACCENT : rand.nextInt(7) == 0 ? GREEN : BRONZE);
                }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * (i + .5) / 6;
            on((int) Math.round(Math.cos(a) * 15.6), (int) Math.round(Math.sin(a) * 15.6), i % 2 == 0 ? CANDLES : SHARDS);
        }
        cracks((int) (Math.cos(crack) * 14), (int) (Math.sin(crack) * 14), 5, 9);
    }

    // ---- quiet rooms

    /** The bottom of the hole, and the rope you came down. */
    private void shaft(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v), a = Math.atan2(v, u);
                if (d > 6.6 + Math.sin(a * 5 + variantPhase()) * .7) continue;
                cell(u, v, 0);
                skin(u, v, d < 3 ? PATH : rand.nextInt(3) == 0 ? ROCK : FLOOR);
                top(u, v, 24 - (d > 5 ? rand.nextInt(3) : 0));
            }
        for (int y = 3; y < 25; y++) set(0, y, 0, ROPE);
        // Broken joists still stick out of the sides all the way up.
        for (int i = 0; i < 9; i++) {
            double a = i * 2.1;
            for (int r = 4 + i % 2; r < 8; r++) set((int) Math.round(Math.cos(a) * r), 5 + i * 2, (int) Math.round(Math.sin(a) * r), BEAM);
        }
        for (int i = 0; i < 5; i++) on((int) (Math.cos(i * 1.3) * 5), (int) (Math.sin(i * 1.3) * 5), i % 2 == 0 ? CANDLES : SHARDS);
        cracks(0, 0, 7, 6);
    }

    private void apse(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                boolean round = u > 1 && dist(u - 1, v) < 7.4;
                if (!round && (u > 1 || Math.abs(v) > 4)) continue;
                cell(u, v, u >= 3 ? 1 : 0);
                step(u, v);
                skin(u, v, u == 3 ? TRIM : Math.abs(v) <= 1 ? PATH : FLOOR);
                top(u, v, round ? 12 - (int) (dist(u - 1, v) * .6) : 8 - Math.abs(v) / 2);
            }
        focus(4, 0);
        for (int s = -1; s <= 1; s += 2) {
            on(4, 3 * s, CANDLES);
            on(6, 2 * s, HANDBELLS);
            on(-4, 4 * s, COFFIN);
            column(1, 4 * s, 0, 8, PILLAR);
        }
        bell(5, 6, 0, 2.2, 3.6, 0, 0, false, BRONZE, ACCENT);
    }

    private void font(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (Math.abs(u) + Math.abs(v) > 11) continue;
                cell(u, v, d < 1.6 ? -1 : d < 5.2 ? -2 : d < 6.2 ? -1 : 0);
                step(u, v);
                if (d < 1.6) skin(u, v, ACCENT);
                else if (d < 4.4) {
                    skin(u, v, TRIM);
                    if (Math.abs(u) > 1 && Math.abs(v) > 0) drown(u, v, -2);
                }
                top(u, v, 11 - (int) (d * .7));
            }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * (i + .5) / 4;
            on((int) Math.round(Math.cos(a) * 7), (int) Math.round(Math.sin(a) * 7), i % 2 == 0 ? CANDLES : ROPE);
        }
        for (int y = 5; y < 11; y++) set(0, y, 0, y == 5 ? BELL : ROPE);
    }

    /** Shelves of small bells, each with a price, and a counter bent round the one who keeps them. */
    private void countingRoom(int L, int W) {
        for (int u = -L; u <= L; u++)
            for (int v = -W; v <= W; v++) {
                if (Math.abs(u) + Math.abs(v) > 12) continue;
                cell(u, v, 0);
                skin(u, v, (u + v & 1) == 0 ? PLANK : FLOOR);
                top(u, v, 6 + (Math.abs(u) < 3 ? 1 : 0));
            }
        for (int i = -3; i <= 3; i++)
            if (Math.abs(i) != 0) {
                on(3, i, SLAB);
                if (Math.abs(i) == 3) on(2, i, SLAB);
            }
        for (int s = -1; s <= 1; s += 2)
            for (int u = -5; u <= 5; u++) {
                if (Math.abs(u) <= 2) continue;
                on(u, 6 * s, BEAM);
                set(u, 1, 6 * s, u % 2 == 0 ? HANDBELLS : CANDLES);
                if (u % 2 != 0) hang(u, 5 * s, 6, 4 + Math.abs(u) % 3 / 2, BELL);
            }
    }

    private void cupola(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double d = dist(u, v);
                if (d > 8.3) continue;
                cell(u, v, 0);
                skin(u, v, d < 2.5 ? ACCENT : d < 4 ? BASE : FLOOR);
                if (d > 5.8 && d < 7.4 && Math.min(Math.abs(u), Math.abs(v)) > 2) drown(u, v, 0);
                top(u, v, d < 2 ? 20 : 10 - (int) (d * .4));
            }
        bell(0, 4, 0, 3.6, 6, 0, 0, false, GREEN, ACCENT);
        for (int s = 0; s < 4; s++) {
            int su = s % 2 * 2 - 1, sv = s / 2 * 2 - 1;
            for (int y = 0; y < 5; y++) set(3 * su, y, 3 * sv, y == 0 ? TRIM : BARS);
        }
    }

    /** Built square, but not to anything else. */
    private void askew(int L) {
        double a = .35 + rand.nextDouble() * .6, c = Math.cos(a), s = Math.sin(a);
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double p = u * c + v * s, q = v * c - u * s;
                if (Math.max(Math.abs(p), Math.abs(q)) > 6.6) continue;
                cell(u, v, 0);
                skin(u, v, Math.abs(Math.abs(p) - 4) < .55 || Math.abs(Math.abs(q) - 4) < .55 ? ACCENT : (Math.round(p) + Math.round(q) & 1) == 0 ? PATH : BASE);
                top(u, v, 7 + (int) Math.round(p * .5));
                if (Math.abs(Math.abs(p) - 5) < .5 && Math.abs(Math.abs(q) - 5) < .5) on(u, v, CANDLES);
            }
        for (int i = 0; i < 5; i++) hang((int) (Math.cos(i * 1.3) * 3), (int) (Math.sin(i * 1.3) * 3), 8, 3 + i % 3, BELL);
    }

    private void hollow(int L) {
        for (int u = -L; u <= L; u++)
            for (int v = -L; v <= L; v++) {
                double a = Math.atan2(v, u), d = dist(u, v);
                if (d > 4.4 + Math.sin(a * 3 + variantPhase()) * .9) continue;
                cell(u, v, 0);
                skin(u, v, rand.nextInt(3) == 0 ? ROCK : BASE);
                top(u, v, 5 - (d > 3 ? 1 : 0));
            }
        for (int i = 0; i < 5; i++) on((int) (Math.cos(i * 1.26) * 3.4), (int) (Math.sin(i * 1.26) * 3.4), i % 2 == 0 ? CANDLES : HANDBELLS);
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

    private void focus(int u, int v) {
        focusX = tx(u, v);
        focusZ = tz(u, v);
    }

    // ---- making it a room

    /** Cuts a level doorstep at each door, then climbs or bridges until it meets the plan. */
    private void cutDoorways() {
        for (int d = 0; d < 4; d++) {
            if (!room.doors[d]) continue;
            int dx = Room.DX[d], dz = Room.DZ[d], reach = dx != 0 ? hx : hz, level = 0;
            for (int i = reach; i >= 0; i--) {
                boolean met = i < reach - 1;
                for (int s = -1; s <= 1; s++) {
                    int x = dx * i + dz * s, z = dz * i + dx * s;
                    int f = floor(x, z);
                    met &= f > OPEN && Math.abs(f - level) <= 1 && walkable(x, z);
                }
                if (met) break;
                int next = floor(dx * i, dz * i);
                boolean over = next <= OPEN || isWet(dx * i, dz * i);
                if (!over && i < reach - 1) level += Integer.signum(next - level);
                for (int s = -2; s <= 2; s++) {
                    int x = dx * i + dz * s, z = dz * i + dx * s;
                    boolean blank = floor(x, z) == OUT;
                    // Outer cells only widen the way; they must not carve a gutter through a lower floor.
                    if (Math.abs(s) == 2 && !blank && floor(x, z) > OPEN && floor(x, z) <= level) continue;
                    ground[x + R][z + R] = level;
                    wet[x + R][z + R] = false;
                    steps[x + R][z + R] = true;
                    deck[x + R][z + R] = open || over && !blank;
                    skin[x + R][z + R] = over && !blank ? BARS : PATH;
                    roof[x + R][z + R] = Math.max(roof[x + R][z + R], level + 6);
                    for (int y = level; y < level + 4; y++) put(x, y, z, AIR);
                }
            }
        }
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

    /** Puts something under every floor, and cuts stairs where it was asked for. */
    private void solidify() {
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                int f = floor(x, z);
                if (f <= OPEN) continue;
                boolean w = isWet(x, z);
                int m = skin[x + R][z + R];
                put(x, f - 1, z, w ? LIQUID : m);
                if (deck[x + R][z + R]) {
                    if (open && (x + z) % 5 == 0) put(x, f - 2, z, BEAM);
                } else {
                    int low = f, edge = 9;
                    for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                        int n = floor(x + a, z + b);
                        if (n > OPEN) low = Math.min(low, n);
                    }
                    if (open) {
                        // Hanging in the open: thick in the middle, ragged at the edge.
                        for (int r = 1; r <= 5 && edge == 9; r++)
                            for (int d = 0; d < 4; d++) if (floor(x + Room.DX[d] * r, z + Room.DZ[d] * r) <= OPEN) edge = r;
                        low = Math.min(low, f - Math.min(5, edge) - rand.nextInt(2));
                    }
                    for (int y = f - 2; y >= low - 2; y--) put(x, y, z, open && y < f - 3 ? ROCK : BASE);
                }
                if (w || !steps[x + R][z + R] || at(x, f, z) != AIR) continue;
                for (int d = 0; d < 4; d++) {
                    int nx = x + Room.DX[d], nz = z + Room.DZ[d];
                    if (floor(nx, nz) == f + 1 && !isWet(nx, nz) && !solid(at(nx, f + 1, nz)) && steps[nx + R][nz + R]) {
                        put(x, f, z, STEP + d);
                        break;
                    }
                }
            }
    }

    /** Walls two thick with an arcade cut into them, and a roof that follows the plan. */
    private void enclose() {
        boolean metal = room.shape == RoomShape.INSIDE_THE_BELL;
        for (int x = -hx - 2; x <= hx + 2; x++)
            for (int z = -hz - 2; z <= hz + 2; z++) {
                int f = floor(x, z);
                if (f != OUT) {
                    int t = roof[x + R][z + R], up = t;
                    for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (floor(x + a, z + b) != OUT) up = Math.max(up, roof[x + a + R][z + b + R]);
                    boolean hole = t >= 19;
                    for (int y = t; y <= Math.min(HIGH, Math.max(t, up)); y++) if (!metal && at(x, y, z) == AIR) put(x, y, z, hole ? LIGHT : y == t ? roofing(x, z) : WALL);
                    continue;
                }
                int near = 9, low = 99, high = 0, nx = 0, nz = 0;
                for (int a = -2; a <= 2; a++)
                    for (int b = -2; b <= 2; b++) {
                        int n = floor(x + a, z + b);
                        if (n == OUT) continue;
                        int r = Math.max(Math.abs(a), Math.abs(b));
                        if (r < near || r == near && a * b == 0) {
                            near = r;
                            nx = a;
                            nz = b;
                        }
                        low = Math.min(low, Math.max(n, -8));
                        high = Math.max(high, roof[x + a + R][z + b + R]);
                    }
                if (near > 2 || metal) continue;
                boolean straight = nx * nz == 0;
                int along = nx != 0 ? z : x, beat = Math.floorMod(along, 4), base = floorOr(x + nx, z + nz, 0);
                boolean recess = near == 1 && straight && beat != 0 && (hx > 9 || beat == 2);
                int head = base + (hx > 9 ? 4 : 2);
                for (int y = low - 2; y <= Math.min(HIGH, high); y++) {
                    int m = room.shape == RoomShape.HOLLOW || room.shape == RoomShape.SHAFT && y > 6 && rand.nextInt(3) > 0 ? ROCK
                            : y <= base ? BASE : near == 1 && beat == 0 && straight ? y == head + 1 ? TRIM : PILLAR : y == head + 2 ? TRIM : WALL;
                    if (recess && y > base && y <= head - (beat == 2 ? 0 : 1)) m = AIR;
                    if (at(x, y, z) == AIR) put(x, y, z, m);
                }
                if (recess && beat == 2 && base > OPEN) furnish(x, base + 1, z, nx, nz);
            }
    }

    private int roofing(int x, int z) {
        return Math.floorMod(room.halfX > room.halfZ ? x : z, 4) == 3 ? BEAM : WALL;
    }

    /** One bay of the arcade. */
    private void furnish(int x, int y, int z, int nx, int nz) {
        int roll = rand.nextInt(10);
        if (roll < 3) put(x, y, z, CANDLES);
        else if (roll < 5) {
            put(x, y + 3, z, hx > 9 ? ROPE : AIR);
            put(x, y + (hx > 9 ? 2 : 1), z, BELL);
        } else if (act == 0) {
            if (roll < 7) put(x, y, z, COFFIN);
        } else if (act == 1) {
            if (roll < 7) {
                // A furnace mouth
                put(x, y, z, BARS);
                put(x, y + 1, z, BARS);
                put(x - nx, y, z - nz, FIRE);
                put(x - nx, y + 1, z - nz, FIRE);
            } else if (roll == 7) put(x, y, z, MOULD);
        } else if (roll < 7) put(x, y, z, HANDBELLS);
    }

    /** Enough light to fight by, wherever the plan left a dark stretch. */
    private void dress() {
        for (int x = -hx + 1; x < hx; x++)
            for (int z = -hz + 1; z < hz; z++) {
                if (!walkable(x, z) || at(x, floor(x, z), z) != AIR || Math.min(Math.abs(x), Math.abs(z)) < 3) continue;
                boolean dark = true;
                for (int a = -6; a <= 6 && dark; a++)
                    for (int b = -6; b <= 6 && dark; b++)
                        for (int y = -2; y < 5 && dark; y++) {
                            byte m = at(x + a, floor(x, z) + y, z + b);
                            dark = m != CANDLES && m != FIRE && !(m == LIQUID && act == 1);
                        }
                boolean edge = false;
                for (int d = 0; d < 4; d++) edge |= !walkable(x + Room.DX[d], z + Room.DZ[d]);
                if (dark && (edge || rand.nextInt(12) == 0)) put(x, floor(x, z), z, CANDLES);
            }
    }

    /** The reward needs a clear cell that can be reached, as close to the middle of the plan as possible. */
    private void settleFocus() {
        boolean[][] seen = reach();
        double best = 1e9;
        int fx = focusX, fz = focusZ;
        for (int x = -hx; x <= hx; x++)
            for (int z = -hz; z <= hz; z++) {
                if (!seen[x + R][z + R] || at(x, floor(x, z), z) != AIR && at(x, floor(x, z), z) != CRACK) continue;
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
