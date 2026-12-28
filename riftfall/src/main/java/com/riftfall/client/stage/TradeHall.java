package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;
import com.riftfall.core.WeaponType;

import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/**
 * Where the shift clocks on: the depot, with a bay for each of the six trades. Whoever is chosen steps out to the edge of the
 * platform and has the light; the rest wait their turn in the dark.
 */
public final class TradeHall {
    private static final int N = PlayerClass.values().length;
    private static final float BAY = 1.36f, HALF = BAY * N / 2, WALL = -1.15f, TOP = 3.7f, EDGE = 1.75f, SIDE = 7;
    /** What each bay is lit by, near enough white. */
    private static final int[] LAMP = {0xFFC98A, 0xFFB08A, 0xCFEFF0, 0xE8F4DC, 0xFFC25E, 0xA8EFE4};
    private static Mesh room;
    private static final Mesh[] BAYS = new Mesh[N];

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
        Shaft.rider = PlayerClass.values()[selected];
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

    /** Gives somebody something else to hold. */
    public void hold(int i, WeaponType tool) {
        people[i].tool = tool;
    }

    /** Lets somebody in: their lamp flies open, and settles. */
    public void hire(int i) {
        flare[i] = 1;
    }

    /** dt in ticks. */
    public void tick(float dt, int chosen, int hovered, int open) {
        time += dt;
        selected = chosen;
        Shaft.rider = PlayerClass.values()[chosen];
        for (int i = 0; i < N; i++) {
            boolean in = (open & 1 << i) != 0, near = i == chosen || i == hovered;
            float want = portrait && i != chosen ? .04f : in ? i == chosen ? 1 : i == hovered ? .7f : .22f : near ? .2f : .07f;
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
        return Math.max(HALF * 2 + 2.8f, 5.75f * aspect);
    }

    private static final float DISTANCE = 7.4f, EYE = 1.68f;

    private void view(float aspect, float lift) {
        float w = width(aspect) / 2 / DISTANCE * (1 - .2f * close);
        Stage.open(w, w / aspect, side, lift, 0x0C1613, .035f);
        Stage.look(camera, EYE, DISTANCE, 0, 3.5f);
    }

    /** lift slides the picture up the window, in halves of its height, to leave room for writing underneath. */
    public void draw(float aspect, float lift, float px) {
        build();
        view(aspect, lift);
        Stage.ambient(.11f, .15f, .14f);
        for (int i = 0; i < N; i++) {
            float flick = 1 + .1f * Stage.beat(time, i * 5);
            float p = (light[i] * 2.6f + (i == selected ? out[i] * 1.5f : 0) + flare[i] * 5) * flick;
            Stage.lamp(i, x(i) + .3f, 2.25f, 1.05f + out[i] * 1.05f, mix(LAMP[i], 0xFFE9C8, .3f), p, 1.75f);
        }
        // What comes through the leaves, on the backs and shoulders of everybody.
        Stage.lamp(6, camera, 4.2f, -.4f, 0x8FC09A, .9f, 5);
        Stage.lamp(7, x(selected) - .8f, 1.2f, 4.2f, 0xFFD9A8, .9f, 2.6f);

        room.draw();
        for (int i = 0; i < N; i++) BAYS[i].draw();
        moving();
        for (int i = 0; i < N; i++) people[i].draw(x(i) + px * .02f * out[i], 0, z(i), yaw(i), .98f, time, people[i].awake > .5f);

        Stage.glowing(true);
        for (int i = 0; i < N; i++) {
            people[i].glows(x(i), 0, z(i), yaw(i), .98f, time, people[i].awake * Math.min(1, light[i] * 2));
            sources(i, light[i]);
            float hot = light[i] * .1f + flare[i] * .5f;
            Stage.glow(x(i) + .1f, 1.6f, WALL + .3f, 1.3f, LAMP[i], hot);
            Stage.glow(x(i), .05f, z(i) + .1f, .8f, LAMP[i], light[i] * .07f);
        }
        Stage.shaft(x(selected) - .5f, TOP + .6f, EDGE - .9f, 1.7f, 4.5f, 5, 0xD8EFC0, .10f + .02f * (float) Math.sin(time * .03f));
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
            Stage.mote(dx + .12f * (float) Math.sin(time * .02f + ph), y, dz, .02f, 0xE4F0B0, .22f + .18f * (float) Math.sin(time * .05f + ph));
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

    private static Mesh petal, bulb, hand, lid, rope;

    private static void build() {
        if (room != null) return;
        final Random r = new Random(11);
        Mesh.Light corners = new Mesh.Light() {
            @Override
            public void at(float x, float y, float z, float nx, float ny, float nz, float[] rgb) {
                // Dark where the wall meets the floor and under the roof.
                float low = Math.min(1, .5f + .9f * Math.min(y < .02f ? z - WALL : y, 1)), high = y > 2.4f ? Math.max(.3f, 1 - (y - 2.4f) * .5f) : 1;
                rgb[0] = rgb[1] = rgb[2] = low * high;
            }
        };
        Mesh m = Mesh.room().light(corners);
        m.pave(Tile.SETTS, -SIDE, 0, WALL, 2 * SIDE, 0, 0, 0, 0, EDGE - WALL, 0, 1, 0);
        // The edge of the platform, worn by everyone who ever stood on it waiting to start.
        m.box(Tile.CERAMIC, -SIDE, -.12f, EDGE - .06f, 2 * SIDE, .16f, .22f).pave(Tile.VAULT, -SIDE, -.1f, EDGE + .1f, 2 * SIDE, 0, 0, 0, -1.2f, 0, 0, 0, 1);
        m.pave(Tile.GLAZED, -SIDE, TOP, WALL, 2 * SIDE, 0, 0, 0, -TOP, 0, 0, 0, 1);
        m.box(Tile.VERDIGRIS, -SIDE, 0, WALL, 2 * SIDE, .22f, .08f).box(Tile.COPPER, -SIDE, 1.2f, WALL, 2 * SIDE, .06f, .05f);
        // Iron columns, six to the roof they were cast for, and what has since taken the weight off them.
        for (int i = 0; i <= N; i++) {
            float x = x(i) - BAY / 2;
            m.box(Tile.VERDIGRIS, x - .07f, 0, WALL + .06f, .14f, 3.05f, .14f).box(Tile.COPPER, x - .12f, 0, WALL + .02f, .24f, .2f, .24f).box(Tile.COPPER, x - .11f, 2.72f, WALL + .02f, .22f, .1f, .22f);
            float s = i % 2 == 0 ? 1 : -1;
            m.limb(Tile.BARK, Mesh.curve(7, Mesh.p(x + s * .16f, 0, WALL + .34f, .17f), Mesh.p(x - s * .1f, .8f, WALL + .28f, .14f), Mesh.p(x + s * .12f, 1.7f, WALL + .27f, .13f), Mesh.p(x - s * .06f, 2.5f, WALL + .3f, .12f), Mesh.p(x + s * .3f, 3.02f, WALL + .42f, .1f)));
            for (int k = 0; k < 3; k++) m.push().at(x + (k - 1) * .08f, 1.2f + k * .62f, WALL + .34f).turn(0, (k * 5 + i * 3) % 7 * 20 - 60, 0).turn(38, 0, 0).dye(k % 2 == 0 ? 0x6FA048 : 0x9CC85A).leaf(Tile.LEAF, .26f, .16f, Mesh.OVAL, -40, 18).pop();
            m.dye(0xFFFFFF);
        }
        m.box(Tile.CORNICE, -SIDE, 2.98f, WALL, 2 * SIDE, .34f, .36f).box(Tile.VERDIGRIS, -SIDE, 3.3f, WALL, 2 * SIDE, .12f, .46f);
        for (int i = 0; i < 26; i++) {
            float x = -SIDE + i * .55f + r.nextFloat() * .3f, l = .2f + r.nextFloat() * .34f;
            if (x > -1 && x < .55f) continue;
            m.dye(i % 2 == 0 ? 0x6FA048 : 0x4E8440).decal(Tile.IVY, x, 3.3f - l, WALL + .47f, .5f, l + .1f);
        }
        m.dye(0xFFFFFF);
        for (int i = 0; i < 12; i++) m.box(Tile.CANOPY, -SIDE + i * 1.2f, 3.38f + (i * 5 & 3) * .06f, WALL, 1.1f, .4f, .7f + (i * 3 & 3) * .1f);
        // Beyond the six bays it is only tiles, and roots, and a bench.
        for (int s = -1; s <= 1; s += 2) {
            m.box(Tile.WALL_LEAFY, s * (HALF + .95f) - .3f, 0, WALL, .6f, TOP, .5f);
            m.box(Tile.WOOD, s * (HALF + 1.9f) - .55f, .42f, WALL + .2f, 1.1f, .08f, .4f).box(Tile.IRON, s * (HALF + 1.9f) - .45f, 0, WALL + .25f, .08f, .42f, .3f).box(Tile.IRON, s * (HALF + 1.9f) + .37f, 0, WALL + .25f, .08f, .42f, .3f);
        }
        // Orders of the day. They have been the same orders for a while.
        for (int s = -1; s <= 1; s += 2) m.box(Tile.COPPER, s * (HALF + 1.9f) - .34f, 1.36f, WALL, .68f, .68f, .05f).decal(Tile.NOTICE, s * (HALF + 1.9f) - .3f, 1.4f, WALL + .06f, .6f, .6f);
        // The clock they all clock on by. It has a good view from up there.
        m.box(Tile.VERDIGRIS, -.46f, 2.82f, WALL + .36f, .92f, .92f, .1f).box(Tile.COPPER, -.5f, 3.7f, WALL + .34f, 1, .08f, .18f).box(Tile.COPPER, -.5f, 2.78f, WALL + .34f, 1, .08f, .18f);
        m.glow(true).dye(0xD8D0C0).decal(Tile.DIAL, -.42f, 2.86f, WALL + .47f, .84f, .84f).glow(false).dye(0xFFFFFF);
        room = m;
        for (int i = 0; i < N; i++) {
            BAYS[i] = Mesh.room().light(corners);
            BAYS[i].push().at(x(i), 0, WALL);
        }
        tram(BAYS[0]);
        yard(BAYS[1]);
        glazing(BAYS[2]);
        ward(BAYS[3]);
        apiary(BAYS[4]);
        board(BAYS[5]);

        petal = Mesh.room().dye(0xFFFFFF).leaf(Tile.SOLAR, .3f, .2f, Mesh.OVAL, -30, 20);
        bulb = Mesh.room().glow(true).dye(0xFFF0C8).push().at(0, -.12f, 0).ball(Tile.LENS, .08f, .1f, .08f).pop().glow(false);
        rope = Mesh.room().limb(Tile.STEM, Mesh.curve(4, Mesh.p(0, 0, 0, .05f), Mesh.p(.04f, .28f, -.3f, .05f), Mesh.p(-.02f, .4f, -.8f, .07f)));
        hand = Mesh.room().dye(0x2A2018).box(Tile.WHITE, -.02f, -.05f, 0, .04f, .33f, .02f);
        lid = Mesh.room().dye(0x3F6386).box(Tile.PLATED, -.19f, -.4f, 0, .38f, .4f, .05f);
    }

    /** The conductor's: the front of the last tram in, which has not been told either. */
    private static void tram(Mesh m) {
        m.dye(0x3F6386).box(Tile.PLATED, -.58f, .28f, .02f, 1.16f, .8f, .34f).dye(0xE8DEC4).box(Tile.PLATED, -.58f, 1.08f, .02f, 1.16f, .1f, .36f).box(Tile.PLATED, -.58f, 1.92f, .02f, 1.16f, .44f, .32f);
        for (int s = -1; s <= 1; s += 2) m.dye(0xE8DEC4).box(Tile.PLATED, s * .53f - .05f, 1.18f, .02f, .1f, .76f, .3f);
        m.box(Tile.PLATED, -.03f, 1.18f, .04f, .06f, .76f, .27f).dye(0xFFFFFF).box(Tile.PANE_DARK, -.48f, 1.18f, .04f, .96f, .76f, .2f);
        m.taper(Tile.VERDIGRIS, -.56f, 2.36f, .02f, 1.12f, .14f, .32f, .8f, .7f).box(Tile.DARK, -.36f, 2.02f, .33f, .72f, .24f, .03f).glow(true).dye(0xFFC860).decal(Tile.SIGN, -.32f, 2.05f, .37f, .64f, .18f, 0, 2, 32, 11).glow(false).dye(0xFFFFFF);
        m.box(Tile.COPPER, -.62f, .2f, .02f, 1.24f, .12f, .42f).box(Tile.IRON, -.4f, .02f, .06f, .8f, .2f, .28f);
        m.push().at(0, .7f, .36f).box(Tile.COPPER, -.24f, -.24f, 0, .48f, .48f, .07f).glow(true).decal(Tile.IRIS, -.19f, -.19f, .08f, .38f, .38f).glow(false).pop();
        // Rooted to the spot.
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) m.limb(Tile.BARK, Mesh.curve(4, Mesh.p(s * .5f, 1.1f - i * .3f, .34f, .1f), Mesh.p(s * (.42f - i * .06f), .6f - i * .16f, .44f, .09f), Mesh.p(s * (.5f - i * .12f), .02f, .54f + i * .1f, .06f)));
        for (int i = 0; i < 4; i++) m.push().at(-.4f + i * .27f, 2.44f, .26f).turn(0, i * 60 - 90, 0).turn(-20, 0, 0).dye(i % 2 == 0 ? 0x7FB052 : 0x5A9040).leaf(Tile.LEAF, .3f, .18f, Mesh.OVAL, 40, 18).pop();
        m.dye(0xFFFFFF);
    }

    /** The surgeon's: a slice of one of her patients, and what it took. */
    private static void yard(Mesh m) {
        for (int i = 0; i < 3; i++) m.push().at(0, 1.48f, .08f).turn(0, 0, i * 30).box(Tile.BARK, -.62f, -.36f, 0, 1.24f, .72f, .2f).pop();
        m.push().at(0, 1.48f, .29f);
        for (int i = 0; i < 3; i++) m.push().turn(0, 0, i * 30).decal(Tile.RINGS, -.55f, -.32f, i * .002f, 1.1f, .64f, 0, 6, 32, 20).pop();
        m.decal(Tile.RINGS, -.45f, -.45f, .01f, .9f, .9f).pop();
        // Two saws, crossed on it. She has never been one for flags.
        for (int s = -1; s <= 1; s += 2) {
            m.push().at(0, 1.52f, .34f + (s > 0 ? .05f : 0)).turn(0, 0, s * 52).dye(0xC8CCC4).box(Tile.PLATED, -.09f, -.62f, 0, .18f, 1.24f, .025f);
            for (int i = 0; i < 12; i++) m.push().at(.09f, -.58f + i * .1f, .012f).turn(0, 0, 45).box(Tile.PLATED, -.035f, -.035f, -.012f, .07f, .07f, .024f).pop();
            m.dye(0xB43A26).box(Tile.WOOD, -.06f, .62f, -.02f, .12f, .22f, .06f).pop();
        }
        m.dye(0xFFFFFF);
        for (int i = 0; i < 5; i++) {
            float x = i < 3 ? -.42f + i * .4f : -.22f + (i - 3) * .42f, y = i < 3 ? .17f : .47f;
            m.box(Tile.BARK, x - .17f, y - .17f, .1f, .34f, .33f, .5f).decal(Tile.RINGS, x - .15f, y - .15f, .605f, .3f, .3f);
        }
        m.push().at(.05f, .83f, .36f).turn(0, 0, 0);
        for (int i = 0; i < 4; i++) m.push().turn(0, i * 90 + 20, 0).turn(-30, 0, 0).dye(0xB0D868).leaf(Tile.LEAF, .26f, .15f, Mesh.OVAL, 40, 18).pop();
        m.pop().dye(0xFFFFFF);
    }

    /** The cleaner's: half of it done. There is another street out there, and it is just as clean. */
    private static void glazing(Mesh m) {
        m.box(Tile.CERAMIC, -.62f, .7f, .02f, .12f, 1.5f, .16f).box(Tile.CERAMIC, .5f, .7f, .02f, .12f, 1.5f, .16f).box(Tile.CERAMIC, -.7f, .58f, .02f, 1.4f, .14f, .26f);
        m.push().at(0, 2.2f, .1f);
        for (int i = 0; i < 7; i++) m.push().turn(0, 0, -90 + i * 30).box(i == 3 ? Tile.COPPER : Tile.CERAMIC, -.17f, .5f, -.08f, .34f, .13f, .17f).pop();
        m.pop();
        m.box(Tile.PANE_DARK, -.5f, .72f, .03f, 1, 1.5f, .02f).box(Tile.PANE_DARK, -.38f, 2.2f, .03f, .76f, .36f, .02f);
        m.glow(true).dye(0xA8D8D8).box(Tile.GLASS, .04f, .74f, .06f, .44f, 1.74f, .01f).dye(0xE8FFF8);
        for (int i = 0; i < 3; i++) m.push().at(.17f + i * .1f, 1.5f + i * .12f, .075f).turn(0, 0, -24).box(Tile.WHITE, -.015f, -.36f, 0, .03f + i % 2 * .03f, .72f, .005f).pop();
        m.glow(false).dye(0x7A8A60).box(Tile.MOSS, -.5f, .72f, .055f, .3f, .7f, .02f).dye(0x8A9478).box(Tile.GAUZE, -.48f, .74f, .06f, .5f, 1.72f, .012f).dye(0xFFFFFF);
        m.box(Tile.COPPER, -.02f, .72f, .05f, .05f, 1.9f, .06f).box(Tile.COPPER, -.5f, 1.5f, .05f, 1, .05f, .06f);
        // A cradle, let down from the roof, for a man who does not use one.
        for (int s = -1; s <= 1; s += 2) m.box(Tile.CABLE, s * .56f - .015f, .4f, .42f, .03f, 2.7f, .03f);
        m.box(Tile.WOOD, -.62f, .3f, .28f, 1.24f, .07f, .34f).box(Tile.COPPER, -.62f, .62f, .56f, 1.24f, .04f, .04f);
        m.dye(0xA8B4B0).taper(Tile.PLATED, -.44f, .37f, .32f, .2f, .22f, .2f, 1.3f, 1.3f).dye(0xE2B93C).box(Tile.SPONGE, -.06f, .37f, .36f, .24f, .12f, .16f).dye(0xFFFFFF).box(Tile.RUBBER, .3f, .37f, .36f, .2f, .1f, .14f);
    }

    /** The medic's: one bed, always made, and three on the drip. */
    private static void ward(Mesh m) {
        m.box(Tile.COPPER, -.62f, 2.5f, .5f, 1.24f, .05f, .05f);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) m.dye(i == 0 ? 0xA9C4B4 : 0x8FB0A0).taper(Tile.FOLDS, s * (.52f - i * .15f) - .12f, .1f, .44f - i * .08f, .24f, 2.4f, .1f, .7f, .8f);
        m.dye(0xE4E2D4).box(Tile.PLATED, -.34f, 1.35f, .02f, .68f, .84f, .2f).dye(0xB83A38).box(Tile.WHITE, -.12f, 1.56f, .22f, .24f, .26f, .02f).box(Tile.WHITE, -.06f, 1.82f, .22f, .12f, .12f, .02f);
        m.dye(0xE8E4D4).box(Tile.LINEN, -.36f, .5f, .08f, .72f, .16f, .6f).dye(0xB83A38).box(Tile.LINEN, -.37f, .52f, .4f, .74f, .16f, .3f).dye(0xFFFFFF).box(Tile.IRON, -.38f, .42f, .06f, .76f, .08f, .64f);
        for (int s = -1; s <= 1; s += 2) m.box(Tile.IRON, s * .34f - .03f, 0, .62f, .06f, .92f, .06f);
        m.box(Tile.COPPER, -.36f, .86f, .63f, .72f, .05f, .04f);
        for (int i = 0; i < 3; i++) {
            float x = -.24f + i * .24f, y = 2.3f - (i == 1 ? .1f : 0);
            m.dye(0xFFFFFF).box(Tile.STEM, x - .015f, y, .52f, .03f, .24f, .03f).glow(true).dye(i == 1 ? 0xFF7A66 : 0xE05A4A).push().at(x, y - .1f, .535f).ball(Tile.POD, .085f, .13f, .085f).pop().glow(false);
        }
        m.dye(0xFFFFFF);
    }

    /** The keeper's: three storeys, all let. */
    private static void apiary(Mesh m) {
        int[] paint = {0xE8E0C8, 0xD8B45A, 0x9FB8A8};
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3 + (s > 0 ? 1 : 0); i++) {
            float x = s * .33f, y = .2f + i * .44f;
            m.dye(paint[(i + (s > 0 ? 1 : 0)) % 3]).box(Tile.WOOD, x - .28f, y, .06f, .56f, .42f, .44f).dye(0xFFFFFF).box(Tile.DARK, x - .16f, y + .05f, .505f, .32f, .06f, .01f).box(Tile.WOOD, x - .2f, y + .01f, .5f, .4f, .03f, .1f);
            m.box(Tile.HIVE, x - .12f - s * .06f, y + .16f, .46f, .3f, .24f, .08f).glow(true).box(Tile.COMB, x - .09f - s * .06f, y + .19f, .535f, .24f, .18f, .012f).glow(false);
        }
        m.box(Tile.IRON, -.62f, .1f, .08f, 1.24f, .1f, .4f);
        // Where the boxes ran out they carried on by themselves.
        for (int i = 0; i < 5; i++) m.push().at(-.5f + i * .13f, 2.62f - Math.abs(i - 2) * .1f, .16f + i % 2 * .1f).turn(0, 0, (i - 2) * 6).box(Tile.HIVE, -.05f, -.92f + Math.abs(i - 2) * .2f, 0, .1f, .92f - Math.abs(i - 2) * .2f, .3f).glow(true).box(Tile.COMB, -.035f, -.86f + Math.abs(i - 2) * .2f, .3f, .07f, .7f - Math.abs(i - 2) * .2f, .012f).glow(false).pop();
        m.glow(true).box(Tile.HONEY, -.27f, 1.36f, .34f, .05f, .42f, .03f).box(Tile.HONEY, .28f, .62f, .52f, .05f, .3f, .03f).glow(false);
        // A smoker, for form's sake.
        m.dye(0xC8CCC4).taper(Tile.PLATED, -.52f, .0f, .56f, .18f, .24f, .18f, 1, 1).taper(Tile.PLATED, -.5f, .24f, .58f, .14f, .12f, .14f, .4f, .4f).dye(0x8A5E2C).box(Tile.HIDE, -.34f, .03f, .58f, .12f, .2f, .14f).dye(0xFFFFFF);
    }

    /** The electrician's: a board with every light in the city on it, and no off. */
    private static void board(Mesh m) {
        m.box(Tile.SLATE, -.58f, .5f, .02f, 1.16f, 1.66f, .1f).box(Tile.COPPER, -.62f, .44f, .02f, 1.24f, .07f, .14f).box(Tile.COPPER, -.62f, 2.14f, .02f, 1.24f, .07f, .14f);
        for (int i = 0; i < 3; i++) m.box(Tile.COPPER, -.5f + i * .36f, 1.7f, .12f, .3f, .3f, .04f).glow(true).dye(0xCFC8B8).decal(Tile.DIAL, -.48f + i * .36f, 1.72f, .165f, .26f, .26f).glow(false).dye(0xFFFFFF);
        for (int i = 0; i < 4; i++) {
            float x = -.45f + i * .29f;
            m.box(Tile.PORCELAIN, x - .06f, 1.36f, .12f, .12f, .14f, .1f).box(Tile.PORCELAIN, x - .06f, 1.02f, .12f, .12f, .14f, .1f).push().at(x, 1.1f, .2f).turn(i == 2 ? 70 : 12, 0, 0).box(Tile.COPPER, -.025f, 0, -.02f, .05f, .34f, .04f).dye(0xC43A2A).box(Tile.RUBBER, -.04f, .34f, -.035f, .08f, .16f, .07f).dye(0xFFFFFF).pop();
        }
        m.glow(true);
        for (int i = 0; i < 16; i++) m.dye(i * 7 % 5 == 0 ? 0x3A4A3A : i * 3 % 4 == 0 ? 0xFFB848 : 0x9FF0E0).box(Tile.WHITE, -.5f + i % 8 * .135f, .66f + i / 8 * .14f, .12f, .06f, .06f, .02f);
        m.glow(false).dye(0xFFFFFF);
        // Everything leaves by the top, and not all of it is cable.
        for (int i = 0; i < 5; i++) m.limb(i % 2 == 0 ? Tile.CABLE : Tile.BARK, Mesh.curve(5, Mesh.p(-.44f + i * .22f, 2.16f, .1f, .07f), Mesh.p(-.5f + i * .27f, 2.5f, .26f, .07f), Mesh.p(-.3f + i * .14f, 3.02f, .2f, .07f)));
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) {
            m.push().at(s * .5f, .1f + i * .02f, .3f + i * .24f);
            for (int k = 0; k < 3; k++) m.taper(Tile.PORCELAIN, -.11f + k * .012f, k * .1f, -.11f + k * .012f, .22f - k * .024f, .1f, .22f - k * .024f, .65f, .65f);
            m.pop();
        }
        m.push().at(0, .16f, .34f);
        for (int i = 0; i < 10; i++) m.push().turn(0, 0, i * 36).box(Tile.CABLE, -.07f, .17f, -.05f, .14f, .06f, .1f).pop();
        m.pop();
    }

    /** Lamps that open for whoever is under them, the hands of the clock, and the tram's one eye. */
    private void moving() {
        for (int i = 0; i < N; i++) {
            float open = Math.min(1, light[i] + flare[i]), hot = Math.min(1, .25f + open);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x(i), 2.66f, WALL + .4f + .75f);
            GlStateManager.rotate(1.6f * (float) Math.sin(time * .045f + i * 2), 0, 0, 1);
            rope.draw();
            for (int k = 0; k < 6; k++) {
                GlStateManager.pushMatrix();
                GlStateManager.rotate(k * 60 + 15, 0, 1, 0);
                GlStateManager.translate(0, 0, .03f);
                GlStateManager.rotate(172 - 78 * open, 1, 0, 0);
                petal.draw();
                GlStateManager.popMatrix();
            }
            GlStateManager.scale(hot, hot, hot);
            if (open > .1f) bulb.draw();
            GlStateManager.popMatrix();
        }
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 3.28f, WALL + .48f + i * .012f);
            // The long one goes round in a minute, a tick at a time. The short one has not moved.
            GlStateManager.rotate(i == 0 ? -6 * (int) (time / 20) : 52, 0, 0, 1);
            GlStateManager.scale(1, i == 0 ? 1 : .68f, 1);
            hand.draw();
            GlStateManager.popMatrix();
        }
        float shut = Math.max(1 - Math.min(1, light[0] * 1.6f), time % 137 < 5 ? 1 : .12f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x(0), .9f, WALL + .45f);
        GlStateManager.scale(1, shut, 1);
        lid.draw();
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
    }

    /** Whatever else is giving light in a bay, or using it. */
    private void sources(int i, float bright) {
        float b = Math.min(1, .25f + bright * 1.2f), x = x(i), beat = Stage.beat(time, i * 5);
        Stage.glow(x, 2.52f, WALL + 1.17f, .5f + .2f * bright, 0xFFE9B8, Math.min(1, bright + flare[i]) * .5f);
        if (bright < .1f) return;
        if (i == 0) Stage.glow(x, .7f, WALL + .5f, .55f, 0xFFB848, b * .34f);
        if (i == 3) for (int k = 0; k < 3; k++) Stage.glow(x - .24f + k * .24f, 2.2f, WALL + .6f, .3f, 0xE8443A, b * (.2f + .3f * beat));
        if (i == 4) {
            Stage.glow(x, 1.2f, WALL + .6f, .8f, 0xF0A030, b * (.14f + .1f * beat));
            for (int k = 0; k < 9; k++) {
                float a = time * (.05f + k * .004f) + k * 2.1f;
                Stage.mote(x + .55f * (float) Math.sin(a), 1.4f + .8f * (float) Math.sin(a * .37f + k), WALL + .8f + .3f * (float) Math.cos(a), .03f, 0xFFC850, b);
            }
        }
        if (i == 5 && time * 7.3f % 61 < 4) Stage.sprite(Tile.SPARK, x - .15f + .3f * ((int) time & 1), 1.3f, WALL + .3f, .4f, .2f, 0, 0xCFFFF8, b);
    }
}
