package com.riftfall.core;

import com.riftfall.core.Prop.Sort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The mess room under the depot, and the one room the city has left to its people: tiled, low, lamplit, and built round a floor drain that
 * somebody has potted a plant in. Everything looks at the plant except the lift, which looks at you.
 */
public final class StaffRoom extends Grown {
    /** Half of it, across and along, without the lift. */
    private static final int L = 11, W = 10;
    private static final int LOW = 5, TOP = 10;

    // What a FITTING is.
    public static final int TABLE = 0, ARMCHAIR = 1, KITCHEN = 2, TOOLS = 3, MANTEL = 4, DESK = 5, BOARD = 6, CARDS = 7, LOST = 8, STREET = 9, CAGE = 10, MAT = 11, KERB = 12, GIRDER = 13, RUN = 14, STRAY = 15,
            LETTERS = 16, CHAIR = 17, BUCKET = 18, RUG = 19, WET = 20;
    // And a FIXTURE.
    public static final int LAMP = 0, PLANT = 1, PERSON = 2, LOCKER = 3, TOOL = 4, TROPHY = 5, FOUND = 6, GATE = 7, DUMMY = 8, CLERK = 9, POLISHER = 10, POST = 11, HORN = 12, URN = 13, PUNCH = 14, DRIP = 15, VINE = 16, STRING = 17;

    /** What somebody can walk up to. */
    public enum Station { DOWN, SEEDLING, TRADE, PERSON, TOOL, DUMMY, DESK, BOARD, RECORDS, TROPHY, LOST, KETTLE, STREET, STRAY }

    public static final class Spot {
        public final Station what;
        /** Which trade, weapon or floor, where there is more than one of them. */
        public final int kind;
        /** Where it is, and how near somebody has to be to use it. */
        public final double x, y, z, near;

        Spot(Station what, int kind, double x, double y, double z, double near) {
            this.what = what;
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.near = near;
        }
    }

    /** Where somebody who arrives is put, and which way that faces them. */
    public static final double ARRIVE_X = 4.8, ARRIVE_Z = 9.2;
    public static final float ARRIVE_YAW = 180;
    public static final int LIFT_U = 9, LIFT_V = -W - 2;
    public static final double DUMMY_X = -8, DUMMY_Z = -6.5;
    public static final int TRADES = PlayerClass.values().length, WEAPONS = 11, FLOORS = 9;
    /** Where each trade spends its break, and which way it faces. */
    public static final double[][] PEOPLE = {{7.2, -7.7, -.1, 1}, {4.9, 1.2, -.7, .6}, {6.95, 5.0, -.45, 1}, {-6, -1, .8, .7}, {9.75, 1.9, -.5, 1}, {5.9, -1.6, .1, 1}};
    public static final List<Spot> SPOTS;

    static {
        List<Spot> s = new ArrayList<Spot>();
        s.add(new Spot(Station.DOWN, 0, LIFT_U, 1.4, LIFT_V, 2.6));
        s.add(new Spot(Station.SEEDLING, 0, 0, 1, 0, 5.2));
        for (int i = 0; i < TRADES; i++) s.add(new Spot(Station.TRADE, i, L + .4, 1.5, lockerZ(i), 3.4));
        for (int i = 0; i < TRADES; i++) s.add(new Spot(Station.PERSON, i, PEOPLE[i][0], 1.2, PEOPLE[i][1], 2.8));
        for (int i = 0; i < WEAPONS; i++) s.add(new Spot(Station.TOOL, i, -L - .4, toolY(i), toolZ(i), 3.2));
        s.add(new Spot(Station.DUMMY, 0, DUMMY_X, 1.2, DUMMY_Z, 2.6));
        s.add(new Spot(Station.DESK, 0, L + .2, 1.5, -2, 3.4));
        s.add(new Spot(Station.BOARD, 0, L + .4, 1.9, -7, 3.2));
        s.add(new Spot(Station.RECORDS, 0, -L - .3, 1.6, 7, 3));
        for (int i = 0; i < FLOORS; i++) s.add(new Spot(Station.TROPHY, i, trophyX(i), 2.1, -W - .3, 2.8));
        s.add(new Spot(Station.LOST, 0, -4.5, 1.5, W + .3, 3.8));
        s.add(new Spot(Station.KETTLE, 0, 6.4, 1.5, W, 2.4));
        s.add(new Spot(Station.STREET, 0, 4, 1.4, W + .4, 2.2));
        s.add(new Spot(Station.STRAY, 0, L + .4, 1.5, 7, 2.2));
        SPOTS = Collections.unmodifiableList(s);
    }

    public static double trophyX(int i) {
        return (i - 4) * 1.25;
    }

    public static double lockerZ(int i) {
        return 1 + i;
    }

    /** Six hooks over five. */
    public static double toolZ(int i) {
        return i < 6 ? 3.75 - i * 1.5 : 3 - (i - 6) * 1.5;
    }

    public static double toolY(int i) {
        return i < 6 ? 3.1 : 1.35;
    }

    /** The one there is. */
    public static Room room() {
        Room r = new Room(0, 0, 0);
        r.type = RoomType.START;
        r.shape = RoomShape.STAFF_ROOM;
        r.halfX = r.shape.length;
        r.halfZ = r.shape.width;
        r.decorSeed = 1902;
        return r;
    }

    StaffRoom(RoomPlan p, Random rand) {
        super(p, rand);
    }

    private static boolean lift(int u, int v) {
        return v < -W && v >= -W - 3 && Math.abs(u - LIFT_U) <= 1;
    }

    private static boolean floor(int u, int v) {
        return Math.abs(u) <= L && Math.abs(v) <= W || lift(u, v);
    }

    private static boolean high(int u, int v) {
        return Math.abs(u) <= 5 && Math.abs(v) <= 5;
    }

    @Override
    void plan() {
        for (int u = -L; u <= L; u++) for (int v = -W - 3; v <= W; v++) {
            if (!floor(u, v)) continue;
            int o = oct(u, v);
            p.cell(u, v, o <= 4 ? -1 : 0);
            p.skin(u, v, lift(u, v) ? METAL : o <= 4 ? OVER : trodden(u, v) ? PATH : GROUND);
            if (o == 4) p.step(u, v);
            p.top(u, v, 99);
        }
        p.focus(3, 8);
        p.facing = ARRIVE_YAW;
    }

    /** The way from the street door to the lift, which is the only way anybody has ever been in a hurry. */
    private static boolean trodden(int u, int v) {
        double t = (W - v) / (2. * W), c = 4 + (LIFT_U - 4) * Math.max(0, Math.min(1, (t - .15) * 1.5));
        return Math.abs(u - c) <= 1.2 || v == -W + 1 && Math.abs(u) < 5;
    }

    @Override
    void grow() {
        for (int u = -L - 2; u <= L + 2; u++) for (int v = -W - 5; v <= W + 2; v++) {
            if (!floor(u, v)) {
                boolean by = Math.abs(u - LIFT_U) < 4 && v < 0;
                for (int y = -2; y <= TOP + 1; y++)
                    put(u, y, v, y < 0 ? GROWTH : y == 0 ? PLINTH : y == 1 || by && y < LOW ? PILLAR : y == 2 ? CORNICE : fallen(u, y, v) ? GROWTH : patch(u, y, v) ? SPLIT : SHELL);
                continue;
            }
            if (lift(u, v)) {
                for (int y = 4; y <= TOP; y++) put(u, y, v, METAL);
                continue;
            }
            boolean shaft = Math.abs(u) <= 1 && Math.abs(v) <= 1;
            for (int y = high(u, v) ? shaft ? TOP + 5 : TOP : LOW; y <= TOP + 6; y++) {
                boolean rim = !high(u, v) && Math.abs(u) <= 6 && Math.abs(v) <= 6;
                put(u, y, v, y == LOW && rim ? METAL : rim && y > LOW && y < TOP ? y == 8 && (u + v & 1) == 0 ? SKIN : GROWTH : VAULT);
            }
        }
        // There was a fourth. It stood where everybody comes in.
        for (int a = -5; a <= 5; a += 10) for (int b = -5; b <= 5; b += 10) for (int y = a > 0 && b > 0 ? LOW : 0; y < TOP; y++) put(a, y, b, y == 0 ? PLINTH : y == LOW ? METAL : PILLAR);
        plant();
        way();
        walls();
        mess();
        overhead();
    }

    /** Where the tiles have come down, and where they are thinking about it. */
    private boolean fallen(int u, int y, int v) {
        return green(u, y, v) > .67;
    }

    private boolean patch(int u, int y, int v) {
        return green(u, y, v) > .60;
    }

    private Prop fitting(int kind, double u, double y, double v, double du, double dv) {
        Prop q = at(Sort.FITTING, u, y, v, du, dv, 1);
        q.kind = kind;
        return q;
    }

    /** @param which of them it is, where there are several */
    private Prop fixture(int kind, int which, double u, double y, double v, double du, double dv) {
        Prop q = at(Sort.FIXTURE, u, y, v, du, dv, 1);
        q.kind = kind;
        q.tx = which;
        return q;
    }

    private void solid(int u0, int v0, int u1, int v1, int from, int to) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) for (int y = from; y < to; y++) put(u, y, v, RoomPlan.BARRIER);
    }

    private void plant() {
        solid(-1, -1, 1, 1, -1, 0);
        solid(0, 0, 0, 0, 0, 3);
        fitting(KERB, 0, -1, 0, 0, 1);
        fixture(PLANT, 0, 0, 0, 0, 0, 1);
        fixture(POLISHER, 0, 0, -1, 0, 0, 1);
        lamp(2.9, 4.6, 2.3, TOP, 0, 15);
        for (int i = 0; i < 3; i++) fixture(VINE, i, new double[]{-3, 5.6, 8.5}[i], new double[]{4, 4, 4}[i], new double[]{-3.5, -4, 1.5}[i], 0, 1);
        for (int i = 0; i < 3; i++) fixture(STRING, i, 0, 5.9 + i * .25, -5.2 + i * 3.7, 0, 1);
    }

    private void way() {
        fitting(CAGE, LIFT_U, 0, LIFT_V, 0, 1);
        fixture(GATE, 0, LIFT_U, 0, -W - .5, 0, 1);
        lit(LIFT_U, 3, LIFT_V, 15);
        lit(LIFT_U, 3, -W, 13);
        fitting(STREET, 4, 0, W + .5, 0, -1);
        lit(4, 3, W - 2, 11);
        fitting(RUG, 3.7, 0, 6.6, 0, 1);
        fitting(WET, 5.9, 0, 5.7, .15, 1);
    }

    private void walls() {
        // North: what has been put an end to.
        at(Sort.FITTING, 0, 0, -W - .5, 0, 1, 1.25).kind = MANTEL;
        for (int i = 0; i < FLOORS; i++) {
            Prop q = at(Sort.FIXTURE, trophyX(i), 1.5625, -W - .02, 0, 1, 1.22);
            q.kind = TROPHY;
            q.tx = i;
        }
        solid(-5, -W, 5, -W, 0, 1);
        lit(-3, 3, -W + 1, 9);
        lit(2, 3, -W + 1, 9);
        // The corner nobody minds being hit in.
        fitting(MAT, DUMMY_X, 0, DUMMY_Z, 0, 1);
        fixture(DUMMY, 0, DUMMY_X, 0, DUMMY_Z, 1, 1);
        lamp(DUMMY_X, 3.7, DUMMY_Z, LOW, 1, 12);
        // West: tools, and who was on when.
        fitting(TOOLS, -L - .5, 0, 0, 1, 0);
        for (int i = 0; i < WEAPONS; i++) fixture(TOOL, i, -L - .32, toolY(i), toolZ(i), 1, 0);
        lit(-L + 1, 4, 2, 11);
        lit(-L + 1, 4, -2, 11);
        fitting(CARDS, -L - .5, 0, 7, 1, 0);
        fixture(PUNCH, 0, -L - .5, 1.3, 7, 1, 0);
        lit(-L + 1, 3, 7, 8);
        // South: what they were carrying.
        fitting(LOST, -4.5, 0, W + .5, 0, -1);
        fixture(FOUND, 0, -4.5, 0, W + .5, 0, -1);
        solid(-7, W, -2, W, 0, 1);
        lit(-4, 3, W - 1, 10);
        // East: today, whoever will hear about it, and six doors with names on.
        fitting(BOARD, L + .5, 0, -7, -1, 0);
        lit(L - 1, 3, -7, 10);
        fitting(DESK, L + .5, 0, -2, -1, 0);
        fixture(CLERK, 0, L + .7, 0, -2, -1, 0);
        solid(L, -3, L, -1, 0, 1);
        lit(L - 1, 3, -2, 9);
        for (int i = 0; i < TRADES; i++) fixture(LOCKER, i, L + .5, 0, lockerZ(i), -1, 0);
        fitting(STRAY, L + .5, 0, 7, -1, 0);
    }

    private void mess() {
        fitting(TABLE, 8.2, 0, 3.5, 0, 1);
        solid(7, 3, 9, 4, 0, 1);
        lamp(8.2, 3.1, 3.5, LOW, 2, 15);
        fitting(KITCHEN, 8, 0, W + .5, 0, -1);
        solid(6, W, 10, W, 0, 1);
        fixture(URN, 0, 6.4, 1, W, 0, -1);
        lit(8, 3, W - 1, 8);
        fitting(ARMCHAIR, -6, 0, -1, .8, .7);
        solid(-6, -1, -6, -1, 0, 1);
        lamp(-7, 3.2, -1.6, LOW, 2, 13);
        fitting(ARMCHAIR, -9, 0, 9, .9, -.6);
        solid(-9, 9, -9, 9, 0, 1);
        fitting(BUCKET, 10, 0, -4.1, 0, 1);
        fixture(DRIP, 0, 10, 0, -4.1, 0, 1);
        // One each. Whoever you are now is not here, and nor is anybody who has not been taken on.
        for (int i = 0; i < TRADES; i++) {
            double[] q = PEOPLE[i];
            fixture(PERSON, i, q[0], p.h((int) Math.round(q[0]), (int) Math.round(q[1])), q[1], q[2], q[3]);
        }
    }

    private void lamp(double u, double y, double v, int ceiling, int which, int level) {
        fixture(LAMP, which, u, y, v, 0, 1).ty = ceiling;
        lit((int) Math.round(u), (int) Math.floor(y) - 1, (int) Math.round(v), level);
    }

    private void overhead() {
        for (int s = -1; s <= 1; s += 2) {
            to(fitting(GIRDER, -5.5, 8.2, s * 2.5, 1, 0), 5.5, 8.2, s * 2.5);
        }
        double[][] runs = {
                {-L, 4.84, -W + .1, L, 4.84, -W + .1, .16}, {-L - .1, 4.6, -W, -L - .1, 4.6, W, .14}, {-L, 4.7, 3.6, -6, 4.7, 3.6, .10}, {-L, 4.6, 4.1, -6, 4.6, 4.1, .16},
                {L - .1, 4.6, -W, L - .1, 4.6, W, .12}, {6, 4.62, 8.6, L, 4.62, 8.6, .16}, {-4.7, 0, -5.62, -4.7, 5, -5.62, .10}};
        for (double[] r : runs) to(fitting(RUN, r[0], r[1], r[2], 0, 1), r[3], r[4], r[5]).path = new double[][]{{r[0], r[1], r[2], r[6]}, {r[3], r[4], r[5], r[6]}};
        fixture(POST, 0, 0, 4.25, 0, 0, 1);
        fixture(HORN, 0, 5, 4.3, -4.45, 0, 1);
    }
}
