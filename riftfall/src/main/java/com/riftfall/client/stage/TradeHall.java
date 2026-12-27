package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/**
 * The ringing chamber, with a bay for each of the six trades. Whoever is chosen steps out to the edge of the hole and has
 * the light; the rest wait their turn in the dark.
 */
public final class TradeHall {
    private static final int N = PlayerClass.values().length;
    private static final float BAY = 1.36f, HALF = BAY * N / 2, WALL = -1.15f, TOP = 3.7f, EDGE = 1.75f, SIDE = 7;
    /** What burns in each bay. Muted: the bells own the strong colours. */
    private static final int[] LAMP = {0x9DB4E8, 0xF0795A, 0xB8D67E, 0xB293E0, 0xFFB45E, 0x7FD9CF};
    private static Mesh room;
    private static final Mesh[] BAYS = new Mesh[N];
    private static final Mesh BIRD = new Mesh(32, true);

    private final Figure[] people = new Figure[N];
    private final float[] light = new float[N], out = new float[N], flare = new float[N], stand = new float[N];
    private int selected;
    /** 0 for the whole row, 1 for a portrait of whoever is chosen. */
    private float close;
    public boolean portrait;
    /** Slides the picture across the window, in halves of its width. */
    public float side;
    private float camera, time;

    public TradeHall(int selected, int open) {
        for (int i = 0; i < N; i++) {
            people[i] = new Figure(PlayerClass.values()[i]);
            people[i].awake = (open & 1 << i) != 0 ? 1 : 0;
            light[i] = 0;
        }
        this.selected = selected;
        out[selected] = 1;
        camera = x(selected) * .16f;
    }

    private static float x(int i) {
        return (i - (N - 1) / 2f) * BAY;
    }

    /** Skips the walk over, for a screen that opens on a portrait. */
    public void cut(int chosen) {
        close = 1;
        camera = x(chosen);
        out[chosen] = light[chosen] = 1;
    }

    /** Lets somebody in: their bay goes up like a struck match and settles. */
    public void hire(int i) {
        flare[i] = 1;
    }

    /** dt in ticks. */
    public void tick(float dt, int chosen, int hovered, int open) {
        time += dt;
        selected = chosen;
        for (int i = 0; i < N; i++) {
            boolean in = (open & 1 << i) != 0, near = i == chosen || i == hovered;
            float want = portrait && i != chosen ? .04f : in ? i == chosen ? 1 : i == hovered ? .78f : .34f : near ? .2f : .07f;
            light[i] += (want - light[i]) * Math.min(1, dt * .16f);
            float step = i == chosen ? 1 : i == hovered && in ? .42f : 0;
            out[i] += (step - out[i]) * Math.min(1, dt * .14f);
            people[i].awake += ((in ? 1 : 0) - people[i].awake) * Math.min(1, dt * .05f);
            flare[i] = Math.max(0, flare[i] - dt / 34);
            // The chosen one does their piece, then stands easy, then does it again.
            stand[i] = i == chosen ? stand[i] + dt : 0;
            boolean busy = in && (i == hovered || i == chosen && stand[i] % 220 > 14 && stand[i] % 220 < 96);
            people[i].tick(dt, busy);
        }
        close += ((portrait ? 1 : 0) - close) * Math.min(1, dt * .12f);
        camera += (x(chosen) * (.16f + .84f * close) - camera) * Math.min(1, dt * .09f);
    }

    /** How wide the picture is in blocks, at the figures. Tall windows keep the width and gain ceiling. */
    private static float width(float aspect) {
        return Math.max(HALF * 2 + 1.5f, 5.1f * aspect);
    }

    private static final float DISTANCE = 7.4f, EYE = 1.55f;

    private void view(float aspect, float lift) {
        float w = width(aspect) / 2 / DISTANCE * (1 - .1f * close);
        Stage.open(w, w / aspect, side, lift, 0x060908, .035f);
        Stage.look(camera, EYE, DISTANCE, 0, 3.5f);
    }

    /** lift slides the picture up the window, in halves of its height, to leave room for writing underneath. */
    public void draw(float aspect, float lift, float px) {
        build();
        view(aspect, lift);
        Stage.ambient(.075f, .09f, .095f);
        for (int i = 0; i < N; i++) {
            float flick = 1 + .05f * (float) Math.sin(time * .37f + i * 2) + .035f * (float) Math.sin(time * .91f + i * 5);
            float p = (light[i] * 2.6f + (i == selected ? out[i] * .9f : 0) + flare[i] * 5) * flick;
            Stage.lamp(i, x(i) + .3f, 2.25f, 1.05f + out[i] * .75f, mix(LAMP[i], 0xFFE9C8, .3f), p, 1.75f);
        }
        // Daylight down the hole, on the backs and shoulders of everybody.
        Stage.lamp(6, camera, 4.2f, -.4f, 0x7FA3A0, .8f, 5);
        Stage.lamp(7, x(selected) - .8f, 1.2f, 4.2f, 0xFFD9A8, .9f, 2.6f);

        room.draw();
        for (int i = 0; i < N; i++) BAYS[i].draw();
        moving();
        for (int i = 0; i < N; i++) people[i].draw(x(i) + px * .02f * out[i], 0, z(i), yaw(i), .98f, time, people[i].awake > .5f);

        Stage.glowing(true);
        for (int i = 0; i < N; i++) {
            people[i].flames(x(i), 0, z(i), yaw(i), .98f, time, people[i].awake * Math.min(1, light[i] * 2));
            flames(i, light[i]);
            float hot = light[i] * .1f + flare[i] * .5f;
            Stage.glow(x(i) + .1f, 1.6f, WALL + .3f, 1.3f, LAMP[i], hot);
            Stage.glow(x(i), .05f, z(i) + .1f, .8f, LAMP[i], light[i] * .07f);
        }
        Stage.shaft(x(selected) - .5f, TOP + .6f, EDGE - .9f, 1.7f, 4.5f, 5, 0xCFE3DC, .10f + .02f * (float) Math.sin(time * .03f));
        dust();
        Stage.glowing(false);
        Stage.close();
    }

    private float z(int i) {
        float s = out[i] * out[i] * (3 - 2 * out[i]);
        return -.1f + s * .95f;
    }

    /** Everybody half turns to whoever has the light. */
    private float yaw(int i) {
        return (selected - i) * 4f * (1 - out[i]) + (i < N / 2 ? 6 : -6);
    }

    private void dust() {
        Random r = new Random(5);
        for (int i = 0; i < 34; i++) {
            float dx = (r.nextFloat() - .5f) * 8.4f, sp = .004f + r.nextFloat() * .006f, ph = r.nextFloat() * 100, dz = r.nextFloat() * 2.4f - .8f;
            float y = 3.3f - (time * sp + ph) % 3.4f;
            Stage.glow(dx + .12f * (float) Math.sin(time * .02f + ph), y, dz, .018f, 0xE9E1CC, .22f + .18f * (float) Math.sin(time * .05f + ph));
        }
    }

    /** Which figure is at a place in the window, both 0 to 1, or -1. */
    public int at(float fx, float fy, float aspect, float lift) {
        int best = -1;
        float near = 1;
        for (int i = 0; i < N; i++) {
            float half = BAY * .5f / width(aspect), c = place(i, aspect), d = Math.abs(fx - c) / half;
            if (d < near && fy < foot(i, aspect, lift) + .03f && fy > head(i, aspect, lift) - .06f) {
                near = d;
                best = i;
            }
        }
        return best;
    }

    /** Middle of a figure across the window, 0 to 1. */
    public float place(int i, float aspect) {
        float w = width(aspect);
        return .5f + (x(i) - camera) * DISTANCE / (DISTANCE - z(i)) / w;
    }

    private float down(float y, int i, float aspect, float lift) {
        double b = Math.toRadians(3.5);
        float dy = y - EYE, dz = z(i) - DISTANCE;
        double ry = dy * Math.cos(b) - dz * Math.sin(b), rd = -(dy * Math.sin(b) + dz * Math.cos(b));
        return (float) (1 - ry / rd / (width(aspect) / 2 / DISTANCE / aspect) - lift) / 2;
    }

    public float foot(int i, float aspect, float lift) {
        return down(0, i, aspect, lift);
    }

    public float head(int i, float aspect, float lift) {
        return down(2.1f, i, aspect, lift);
    }

    static int mix(int a, int b, float t) {
        return com.riftfall.client.Draw.mix(a, b, t);
    }

    // ---- the room

    private static void build() {
        if (room != null) return;
        final Random r = new Random(11);
        Mesh m = new Mesh(32, true).shade(new Mesh.Shade() {
            @Override
            public float at(float x, float y, float z) {
                // Dark where the wall meets the floor and under the roof.
                float low = Math.min(1, .55f + .9f * Math.min(y < .02f ? z - WALL : y, 1)), high = y > 2.4f ? Math.max(.25f, 1 - (y - 2.4f) * .55f) : 1;
                return low * high;
            }
        });
        m.pave(Tile.FLAG, -SIDE, 0, WALL, 2 * SIDE, 0, 0, 0, 0, EDGE - .35f - WALL, 0, 1, 0);
        // The floor stops where the bell went through it. Slabs of every length hang over.
        for (float x = -SIDE; x < SIDE; ) {
            float w = .32f + r.nextFloat() * .34f, d = .1f + r.nextFloat() * .55f, sag = r.nextFloat() * 3;
            m.push().at(x + w / 2, 0, EDGE - .35f).turn(sag, r.nextFloat() * 3 - 1.5f, 0);
            m.box(Tile.FLAG, -w / 2 + .01f, -.13f, 0, w - .02f, .13f, d).pop();
            x += w;
        }
        m.pave(Tile.SOIL, -SIDE, -.13f, EDGE - .4f, 2 * SIDE, 0, 0, 0, -.9f, -.1f, 0, 0, 1);
        m.pave(Tile.WALL, -SIDE, TOP, WALL, 2 * SIDE, 0, 0, 0, -TOP, 0, 0, 0, 1);
        m.box(Tile.WALL_WET, -SIDE, 0, WALL, 2 * SIDE, .26f, .1f);
        // Timber frame: posts between the bays, braces, and the headstock everything hangs from.
        for (int i = 0; i <= N; i++) {
            float x = x(i) - BAY / 2;
            m.dye(0xE0D2BE).box(Tile.TIMBER, x - .09f, 0, WALL + .02f, .18f, 3.05f, .22f);
            m.box(Tile.TIMBER, x - .12f, 0, WALL + .02f, .24f, .22f, .28f);
            for (int s = -1; s <= 1; s += 2) if (i + s >= 0 && i + s <= N) m.push().at(x + s * .24f, 2.76f, WALL + .13f).turn(0, 0, s * -45).box(Tile.TIMBER, -.05f, -.32f, -.06f, .1f, .64f, .12f).pop();
            m.dye(0xFFFFFF).box(Tile.IRON, x - .1f, 2.3f, WALL, .2f, .07f, .26f);
        }
        m.dye(0xE8DAC4).box(Tile.TIMBER, -SIDE, 2.95f, WALL, 2 * SIDE, .3f, .4f).dye(0xFFFFFF);
        for (int i = 0; i <= N * 2; i++) m.box(Tile.IRON, -HALF + i * BAY / 2 - .05f, 2.93f, WALL - .01f, .1f, .34f, .43f);
        // Beyond the six bays the tower is only brick and dark.
        for (int s = -1; s <= 1; s += 2) {
            m.box(Tile.BRICK, s * (HALF + .8f) - .28f, 0, WALL, .56f, TOP, .5f);
            m.box(Tile.OAK, s * (HALF + 1.6f) - .4f, 0, WALL + .1f, .8f, .5f, .6f);
        }
        room = m;
        for (int i = 0; i < N; i++) {
            BAYS[i] = new Mesh(32, true);
            BAYS[i].push().at(x(i), 0, WALL);
        }
        vestry(BAYS[0], r);
        breach(BAYS[1], r);
        loft(BAYS[2]);
        parlour(BAYS[3]);
        dipping(BAYS[4], r);
        ropes(BAYS[5]);
    }

    /** The verger's: a locked door, a surplice on a peg, the good candlestick. */
    private static void vestry(Mesh m, Random r) {
        m.dye(0xE4D6C2).box(Tile.OAK, -.42f, 0, .02f, .84f, 1.95f, .07f);
        m.dye(0xFFFFFF).box(Tile.WALL, -.54f, 0, 0, .13f, 2.08f, .14f).box(Tile.WALL, .41f, 0, 0, .13f, 2.08f, .14f).box(Tile.WALL_WET, -.54f, 1.95f, 0, 1.08f, .2f, .16f);
        for (int i = 0; i < 3; i++) m.box(Tile.IRON, -.4f, .3f + i * .62f, .09f, .62f - i % 2 * .14f, .07f, .02f);
        m.box(Tile.BRASS, .24f, .95f, .09f, .09f, .09f, .06f);
        m.box(Tile.TIMBER, -.6f, 2.3f, .02f, 1.1f, .08f, .06f);
        for (int i = 0; i < 4; i++) m.box(Tile.IRON, -.5f + i * .29f, 2.26f, .06f, .04f, .04f, .1f);
        m.dye(0xF0EADC).taper(Tile.FOLDS, -.62f, 1.3f, .1f, .34f, .96f, .1f, .5f, .8f).dye(0x5A6CA0).taper(Tile.FOLDS, .26f, 1.42f, .1f, .26f, .84f, .1f, .5f, .8f).dye(0xFFFFFF);
        m.box(Tile.BRASS, .46f, 0, .5f, .2f, .05f, .2f).box(Tile.BRASS, .53f, .05f, .57f, .06f, 1.05f, .06f).box(Tile.BRASS, .5f, .5f, .54f, .12f, .06f, .12f).box(Tile.BRASS, .46f, 1.1f, .5f, .2f, .04f, .2f);
        m.box(Tile.WAX, .52f, 1.14f, .56f, .08f, .3f, .08f);
    }

    /** The breaker's: she has started on the wall. */
    private static void breach(Mesh m, Random r) {
        m.box(Tile.DARK, -.36f, .3f, .005f, .74f, 1.5f, .01f);
        float[][] teeth = {{-.44f, .22f, .2f}, {-.5f, .55f, .24f}, {-.42f, .95f, .16f}, {-.48f, 1.3f, .22f}, {-.36f, 1.66f, .3f}, {0, 1.76f, .32f}, {.3f, 1.56f, .24f}, {.36f, 1.15f, .16f}, {.3f, .7f, .24f}, {.34f, .3f, .2f}};
        for (float[] t : teeth) m.push().at(t[0] + .1f, t[1] + .1f, .05f).turn(0, 0, r.nextInt(16) - 8).box(Tile.WALL, -.16f, -.12f, -.06f, .34f, t[2], .15f).pop();
        for (int i = 0; i < 15; i++) {
            float s = .1f + r.nextFloat() * .17f, a = r.nextFloat();
            m.push().at((r.nextFloat() - .5f) * 1.02f, s * .3f + (i > 9 ? .16f : 0), .18f + a * .5f).turn(r.nextInt(40), r.nextInt(90), r.nextInt(40)).box(i % 3 == 0 ? Tile.BRICK : Tile.WALL, -s / 2, -s / 2, -s / 2, s * 1.3f, s, s).pop();
        }
        // Sheer legs, a hook, and one piece of the job already on it.
        m.dye(0xD8C4A6).push().at(-.5f, 0, .55f).turn(0, 0, -7).box(Tile.TIMBER, -.035f, 0, -.035f, .07f, 2.5f, .07f).pop().push().at(.42f, 0, .3f).turn(0, 0, 9).box(Tile.TIMBER, -.035f, 0, -.035f, .07f, 2.5f, .07f).pop().dye(0xFFFFFF);
        m.box(Tile.ROPE, -.13f, 1.9f, .4f, .035f, 1.05f, .035f).box(Tile.IRON, -.2f, 1.72f, .36f, .17f, .2f, .12f);
        m.push().at(-.12f, 1.52f, .42f).turn(0, 30, 14).box(Tile.GREEN, -.17f, -.2f, -.04f, .36f, .34f, .07f).box(Tile.FRACTURE, .19f, -.2f, -.04f, .015f, .34f, .07f).pop();
    }

    /** The fowler's: pigeon holes, and tenants. */
    private static void loft(Mesh m) {
        m.dye(0xCDBB9C).box(Tile.OAK, -.56f, .55f, .02f, 1.12f, 1.98f, .05f).dye(0xFFFFFF);
        for (int row = 0; row < 4; row++)
            for (int c = 0; c < 3; c++) {
                float x = -.5f + c * .36f, y = .68f + row * .47f;
                m.box(Tile.DARK, x, y, .071f, .27f, .3f, .005f);
                m.dye(0xE0CDAA).box(Tile.TIMBER, x - .03f, y - .05f, .06f, .33f, .045f, .17f).box(Tile.TIMBER, x - .03f, y + .3f, .06f, .33f, .04f, .06f).dye(0xFFFFFF);
            }
        for (int i = 0; i < 3; i++) m.push().at(-.4f + i * .37f, .02f, .3f + i % 2 * .16f).turn(0, i * 40, 0).box(Tile.WICKER, -.13f, 0, -.13f, .26f, .2f + i % 2 * .1f, .26f).pop();
        m.quad(Tile.NETTING, 0, 0, 1, .2f, 2.86f, .2f, .66f, 2.6f, .3f, .62f, 1.4f, .24f, .3f, 1.7f, .2f);
        for (int i = 0; i < 9; i++) m.dye(0xB9C0C9).push().at(-.5f + i * .12f, .015f, .5f + i * 7 % 5 * .08f).turn(0, i * 50, 0).box(Tile.PLUME, -.05f, 0, -.012f, .1f, .008f, .025f).pop();
        m.dye(0xFFFFFF);
    }

    /** The mourner's: kept as the customer would like to find it. */
    private static void parlour(Mesh m) {
        for (int s = -1; s <= 1; s += 2) {
            m.push().at(s * .5f, 0, .1f).taper(Tile.CRAPE, -.14f, .05f, 0, .28f, 1.45f, .09f, .6f, 1).taper(Tile.CRAPE, -.17f, 1.46f, -.01f, .34f, 1.4f, .1f, 1.15f, 1).pop();
            m.dye(0x9C86C4).box(Tile.LINEN, s * .5f - .1f, 1.42f, .1f, .2f, .1f, .12f).dye(0xFFFFFF);
        }
        for (int i = 0; i < 4; i++) m.push().at(-.42f + i * .28f, 2.72f - (i == 1 || i == 2 ? .1f : 0), .14f).turn(0, 0, i < 2 ? -20 : 20).box(Tile.CRAPE, -.17f, -.17f, -.03f, .34f, .3f, .07f).pop();
        // Somebody's, measured and ready.
        m.push().at(0, .02f, .16f).turn(-5, 0, 0).dye(0xC8B49A);
        m.taper(Tile.OAK, -.2f, 0, 0, .4f, 1.3f, .14f, 1.5f, 1);
        m.push().at(0, 1.3f, 0).taper(Tile.OAK, -.3f, 0, 0, .6f, .42f, .14f, .6f, 1).pop();
        m.dye(0xFFFFFF).box(Tile.BRASS, -.09f, 1.12f, .135f, .18f, .12f, .02f);
        for (int s = -1; s <= 1; s += 2) m.box(Tile.IRON, s * .25f - .02f, .7f, .1f, .04f, .16f, .07f);
        m.pop();
        for (int s = -1; s <= 1; s += 2) m.box(Tile.IRON, s * .5f - .07f, 0, .52f, .14f, .03f, .14f).box(Tile.IRON, s * .5f - .015f, 0, .575f, .03f, .7f, .03f).box(Tile.WAX, s * .5f - .035f, .7f, .555f, .07f, .24f + s * .05f, .07f);
    }

    /** The chandler's: rows of dips hung to set, and the vat. */
    private static void dipping(Mesh m, Random r) {
        for (int row = 0; row < 3; row++) {
            float y = 2.66f - row * .52f, z = .12f + row * .07f;
            m.dye(0xD8C09A).box(Tile.TIMBER, -.6f, y, z, 1.2f, .05f, .05f);
            for (int i = 0; i < 9; i++) {
                float l = .2f + r.nextFloat() * .14f, x = -.54f + i * .135f;
                m.dye(0x2A231C).box(Tile.DARK, x - .006f, y - .06f, z + .02f, .012f, .07f, .012f).dye(i * 7 % 4 == 0 ? 0xF0DCA8 : 0xFFFFFF).taper(Tile.WAX, x - .028f, y - .06f - l, z, .056f, l, .056f, .7f, .7f);
            }
        }
        m.dye(0xFFFFFF).taper(Tile.IRON, -.5f, .22f, .28f, .42f, .36f, .42f, 1.25f, 1.25f).box(Tile.WAX, -.52f, .56f, .26f, .46f, .03f, .46f);
        for (int s = 0; s < 4; s++) m.box(Tile.IRON, -.48f + s % 2 * .34f, 0, .3f + s / 2 * .34f, .04f, .24f, .04f);
        m.box(Tile.COAL, -.46f, .01f, .3f, .34f, .08f, .34f);
        m.dye(0xCDB48E).box(Tile.OAK, .16f, 0, .26f, .44f, .5f, .3f).dye(0xFFFFFF);
        float[][] c = {{.24f, .22f, .34f}, {.36f, .34f, .4f}, {.5f, .16f, .36f}, {.44f, .1f, .5f}, {.27f, .12f, .48f}};
        for (float[] k : c) m.box(Tile.WAX, k[0] - .045f, .5f, k[2] - .045f, .09f, .02f, .09f).box(Tile.WAX, k[0] - .028f, .5f, k[2] - .028f, .056f, k[1], .056f);
    }

    /** The ringer's: three ropes, a board of who did what, a shelf of handbells. */
    private static void ropes(Mesh m) {
        m.dye(0xFFFFFF).push().at(-.02f, 1.55f, .03f).quad(Tile.BOARD, 0, 0, 1, -.4f, .98f, .03f, .4f, .98f, .03f, .4f, 0, .03f, -.4f, 0, .03f).box(Tile.TIMBER, -.44f, -.05f, -.01f, .88f, .06f, .06f).box(Tile.TIMBER, -.44f, .97f, -.01f, .88f, .06f, .06f).pop();
        m.dye(0xD8C09A).box(Tile.TIMBER, -.55f, .98f, .02f, 1.1f, .05f, .22f).dye(0xFFFFFF);
        for (int i = 0; i < 5; i++) {
            float s = .11f - i * .012f, x = -.44f + i * .22f;
            m.taper(Tile.BRASS, x - s, 1.03f, .13f - s, 2 * s, 1.7f * s, 2 * s, .5f, .5f).dye(0x6A4526).box(Tile.HIDE, x - .02f, 1.03f + 1.7f * s, .11f, .04f, .09f, .04f).dye(0xFFFFFF);
        }
        for (int s = -1; s <= 1; s += 2) m.box(Tile.IRON, s * .4f - .02f, .8f, .02f, .04f, .2f, .16f);
        m.push().at(.44f, 0, .34f);
        for (int i = 0; i < 4; i++) m.push().at(0, .03f + i * .05f, 0).turn(0, i * 31, 0).box(Tile.ROPE, -.15f, 0, -.15f, .3f, .05f, .3f).pop();
        m.pop();
    }

    /** Things that sway, and the birds. */
    private void moving() {
        if (BIRD.isEmpty()) {
            BIRD.push().size(1 / 44f, -1 / 44f, -1 / 44f);
            Costume.pigeon(BIRD, 0x98A2B0, true);
            BIRD.pop();
            SWAYING.box(Tile.ROPE, -.015f, -1.9f, -.015f, .03f, 1.9f, .03f).box(Tile.SALLY, -.035f, -1.7f, -.035f, .07f, .55f, .07f).box(Tile.ROPE, -.03f, -1.96f, -.03f, .06f, .08f, .06f);
        }
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x(5) - .5f + i * .98f, 2.96f, WALL + .42f + i * .05f);
            GlStateManager.rotate(1.6f * (float) Math.sin(time * .045f + i * 2) + people[5].act * 5 * (float) Math.sin(time * .13f + i), 0, 0, 1);
            SWAYING.draw();
            GlStateManager.popMatrix();
        }
        int[][] roost = {{0, 1, 24}, {2, 2, -30}, {1, 3, 10}, {2, 0, -12}, {0, 3, 60}};
        for (int i = 0; i < roost.length; i++) {
            float t = time * .02f + i * 9.7f, look = (float) Math.sin(t) > .3f ? 28 : 0;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x(2) - .36f + roost[i][0] * .36f, .675f + roost[i][1] * .47f, WALL + .17f);
            GlStateManager.rotate(roost[i][2] + look, 0, 1, 0);
            GlStateManager.rotate(4 * Math.max(0, (float) Math.sin(time * .19f + i * 3)) * (i % 2), 1, 0, 0);
            BIRD.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static final Mesh SWAYING = new Mesh(32, true);

    private void flames(int i, float bright) {
        float b = Math.min(1, .25f + bright * 1.2f), x = x(i);
        if (bright < .1f) return;
        if (i == 0) candle(x + .56f, 1.45f, WALL + .6f, .15f, 3, b);
        if (i == 3) for (int s = -1; s <= 1; s += 2) candle(x + s * .5f, .94f + s * .05f, WALL + .59f, .13f, 5 + s, b * .9f);
        if (i == 4) {
            float[][] c = {{.24f, .22f, .34f}, {.36f, .34f, .4f}, {.5f, .16f, .36f}, {.44f, .1f, .5f}, {.27f, .12f, .48f}};
            for (int k = 0; k < c.length; k++) candle(x + c[k][0], .5f + c[k][1], WALL + c[k][2], .11f, k, b);
            Stage.glow(x - .29f, .1f, WALL + .62f, .4f, 0xE8743B, .35f * b);
        }
    }

    private void candle(float x, float y, float z, float size, int seed, float b) {
        Stage.flame(x, y, z, size, time, seed, b);
        Stage.glow(x, y + size * .4f, z, size * 3.2f, 0xF7A63C, b * (.3f + .05f * (float) Math.sin(time * .7f + seed)));
    }
}
