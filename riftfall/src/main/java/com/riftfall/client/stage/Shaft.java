package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/** Going down: a service lift on a tendon, and what the city keeps behind its walls sliding up past it, looking in. */
public final class Shaft {
    private static final float WIDE = 2.3f, BACK = -1.9f, BAND = 4;
    private static final int BANDS = 5;
    private static final float PERIOD = BAND * BANDS;
    /** Up, along the wall, the size of it and which way it faces: every eye down here. */
    private static final float[][] EYES = {{-1.9f, -1.65f, .42f, 0}, {-2.6f, .1f, .34f, 1}, {-5.2f, 1.7f, .36f, 0}, {-6.7f, -.3f, .5f, -1}, {-9.3f, .3f, .3f, 1}, {-10, -1.7f, .4f, 0}, {-11.1f, 1.6f, .42f, 0}, {-13.4f, -.1f, .56f, 1}, {-14.4f, -1.6f, .44f, 0}, {-15.2f, .5f, .3f, -1}, {-17.4f, 1.62f, .5f, 0}, {-18.1f, -.4f, .46f, -1}, {-18.9f, -1.7f, .3f, 0}};
    private static Mesh wall, cage, front, eye, rim;
    /** Whoever was last seen on their way to work. */
    static PlayerClass rider = PlayerClass.VANGUARD;
    private static Figure who;

    private Shaft() {}

    /** depth is how far down, in blocks; time in ticks. */
    public static void draw(float aspect, float depth, float time) {
        build();
        if (who == null || who.cls != rider) who = new Figure(rider);
        float h = .56f * Math.max(1, 1.4f / aspect);
        Stage.open(h * aspect, h, 0, 0, 0x0B1512, .1f);
        Stage.look((float) Math.sin(time * .017f) * .16f, 1.75f, 3.9f, (float) Math.sin(time * .021f) * 2.4f, 8);
        float swing = 1.1f * (float) Math.sin(time * .05f), off = ((depth % PERIOD) + PERIOD) % PERIOD, beat = Stage.beat(time);
        Stage.ambient(.13f, .16f, .15f);
        Stage.lamp(0, .1f, 2.6f, .9f, 0xFFD49A, 2.6f, 1.9f);
        Stage.lamp(1, 0, 6, .5f, 0x8FC0A0, 1.6f, 3);
        Stage.lamp(2, 0, -4, .4f, 0xE8583A, 1.1f + 1.2f * beat, 3);
        Stage.lamp(3, .6f, 2, 4, 0xFFE8C8, .8f, 2.6f);
        for (int i = -1; i <= 1; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, off + i * PERIOD, 0);
            wall.draw();
            GlStateManager.popMatrix();
        }
        for (float[] e : EYES) {
            float y = e[0] + off;
            if (y > PERIOD * .5f) y -= PERIOD;
            if (y < -PERIOD * .5f) y += PERIOD;
            // Asleep until the light gets to them.
            float open = Math.max(.08f, Math.min(1, 1.7f - Math.abs(y - 1.3f) * .42f));
            GlStateManager.pushMatrix();
            GlStateManager.translate(e[3] == 0 ? e[1] : e[3] * (WIDE - .1f), y, e[3] == 0 ? BACK + .1f : e[1]);
            GlStateManager.rotate(-e[3] * 72, 0, 1, 0);
            GlStateManager.scale(e[2], e[2], e[2]);
            rim.draw();
            GlStateManager.translate((e[3] == 0 ? -e[1] : 0) * .12f, (1.3f - y) * .08f, .06f);
            GlStateManager.scale(1, open, 1);
            eye.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 9, 0);
        GlStateManager.rotate(swing, 0, 0, 1);
        GlStateManager.translate(0, -9, 0);
        cage.draw();
        who.lookY = -.5f + .5f * (float) Math.sin(time * .019f);
        who.lookX = (float) Math.sin(time * .013f);
        who.draw(-.12f, 0, -.1f, 14, 1, time, true);
        front.draw();
        Stage.glowing(true);
        who.glows(-.12f, 0, -.1f, 14, 1, time, 1);
        Stage.glow(0, 2.42f, .1f, 1.1f, 0xFFC870, .42f);
        GlStateManager.popMatrix();
        for (float[] e : EYES) {
            float y = e[0] + off;
            if (y > PERIOD * .5f) y -= PERIOD;
            if (y < -PERIOD * .5f) y += PERIOD;
            if (e[3] == 0) Stage.glow(e[1], y, BACK + .3f, e[2] * 1.7f, 0xFFB040, .3f * Math.max(0, Math.min(1, 1.7f - Math.abs(y - 1.3f) * .42f)));
        }
        Random r = new Random(4);
        for (int i = 0; i < 40; i++) {
            float ph = r.nextFloat() * 6, x = (r.nextFloat() - .5f) * 4, z = r.nextFloat() * 3 - 1.6f, y = (depth * (.7f + r.nextFloat() * .3f) + ph) % 6 - 2;
            Stage.mote(x, y, z, .024f, i % 4 == 0 ? 0xFFB060 : 0xD4E8A0, .6f);
        }
        Stage.glowing(false);
        Stage.close();
    }

    private static void build() {
        if (wall != null) return;
        Random r = new Random(41);
        Mesh m = wall = Mesh.room();
        // Clean at the top of every stretch and less so by the foot of it, and then it says it is clean again.
        Tile[] skin = {Tile.WALL, Tile.GLAZED, Tile.PLATES, Tile.GROWTH, Tile.SAPSKIN};
        for (int b = 0; b < BANDS; b++) {
            float y = -b * BAND;
            m.dye(0xFFFFFF).pave(skin[b], -WIDE, y, BACK, 2 * WIDE, 0, 0, 0, -BAND, 0, 0, 0, 1);
            for (int s = -1; s <= 1; s += 2) m.pave(skin[b], s * WIDE, y, BACK, 0, 0, 5, 0, -BAND, 0, -s, 0, 0);
            // A rib at every join.
            m.limb(Tile.TRUNK, Mesh.curve(8, Mesh.p(-WIDE + .1f, y - .3f, 2.4f, .5f), Mesh.p(-WIDE + .1f, y, -.6f, .5f), Mesh.p(-WIDE + .5f, y + .1f, BACK + .1f, .55f), Mesh.p(WIDE - .5f, y + .1f, BACK + .1f, .55f), Mesh.p(WIDE - .1f, y, -.6f, .5f), Mesh.p(WIDE - .1f, y - .3f, 2.4f, .5f)));
            for (int i = 0; i < 5; i++) {
                float x = -1.9f + i * .95f + r.nextFloat() * .3f, l = .5f + r.nextFloat() * .9f;
                m.dye(i % 2 == 0 ? 0x6FA048 : 0x4E8440).decal(Tile.IVY, x - .4f, y - .1f - l, BACK + .32f + i * .01f, .8f, l);
            }
            m.dye(0xFFFFFF).box(Tile.SIGN, -.6f, y - .95f, BACK, 1.2f, .32f, .06f);
            for (int s = -1; s <= 1; s += 2) m.box(Tile.VERDIGRIS, s * 1.55f - .06f, y - BAND, BACK + .02f, .12f, BAND, .14f).box(Tile.COPPER, s * 1.55f - .1f, y - BAND * .5f, BACK, .2f, .12f, .22f);
        }
        // One vein the whole way, wandering, and it has to meet itself.
        float[][] k = new float[13][];
        for (int i = 0; i < k.length; i++) k[i] = Mesh.p((float) Math.sin(i * Math.PI / 3) * .9f + .2f, -i * PERIOD / 12, BACK + .12f, .24f);
        m.limb(Tile.FLESH, Mesh.curve(48, k));
        m.glow(true);
        for (int i = 0; i < k.length; i++) k[i] = Mesh.p(k[i][0] + .02f, k[i][1], BACK + .24f, .07f);
        m.limb(Tile.SAP, Mesh.curve(48, k)).glow(false);

        rim = Mesh.room();
        for (int i = 0; i < 10; i++) rim.push().turn(0, 0, i * 36).box(i % 2 == 0 ? Tile.CERAMIC : Tile.BARK, -.36f, .86f, -.1f, .72f, .26f, .26f).pop();
        rim.box(Tile.DARK, -.86f, -.6f, -.02f, 1.72f, 1.2f, .04f).box(Tile.DARK, -.6f, -.86f, -.02f, 1.2f, 1.72f, .04f);
        eye = Mesh.room().glow(true).decal(Tile.IRIS, -.78f, -.78f, 0, 1.56f, 1.56f).glow(false);

        Mesh c = cage = Mesh.room();
        c.box(Tile.PLATES, -.95f, -.16f, -.75f, 1.9f, .16f, 1.5f).box(Tile.COPPER, -.98f, -.12f, .7f, 1.96f, .1f, .1f).box(Tile.COPPER, -.98f, -.12f, -.8f, 1.96f, .1f, .1f);
        for (int s = -1; s <= 1; s += 2) c.box(Tile.VERDIGRIS, s * .9f - .05f, 0, -.72f, .1f, 2.5f, .1f).box(Tile.VERDIGRIS, s * .9f - .05f, 0, .62f, .1f, 2.5f, .1f).box(Tile.COPPER, s * .9f - .04f, .95f, -.7f, .08f, .08f, 1.4f).box(Tile.COPPER, s * .9f - .04f, 2.42f, -.7f, .08f, .1f, 1.4f);
        c.box(Tile.COPPER, -.9f, 2.42f, -.72f, 1.8f, .1f, .1f).box(Tile.COPPER, -.9f, 2.42f, .62f, 1.8f, .1f, .1f).box(Tile.COPPER, -.9f, .95f, -.72f, 1.8f, .08f, .08f);
        // Wire rope went slack years ago. This has not.
        c.limb(Tile.FLESH, Mesh.p(0, 2.9f, 0, .26f), Mesh.p(0, 13, 0, .2f)).box(Tile.IRON, -.16f, 2.72f, -.16f, .32f, .3f, .32f);
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) c.limb(Tile.BARK, Mesh.curve(4, Mesh.p(0, 3.3f, 0, .14f), Mesh.p(s * .4f, 2.86f, t * .3f, .1f), Mesh.p(s * .88f, 2.5f, t * .66f, .09f), Mesh.p(s * .9f, 1.8f, t * .68f, .06f)));
        for (int i = 0; i < 6; i++) c.push().at(0, 2.54f, .1f).turn(0, i * 60, 0).turn(100, 0, 0).leaf(Tile.SOLAR, .26f, .16f, Mesh.OVAL, -20, 16).pop();
        c.glow(true).push().at(0, 2.44f, .1f).ball(Tile.LENS, .08f, .09f, .08f).pop().glow(false);

        // The gate, which he did shut.
        Mesh f = front = Mesh.room();
        f.box(Tile.COPPER, -.9f, .72f, .66f, 1.8f, .06f, .06f);
        for (int i = 0; i < 6; i++) f.box(Tile.VERDIGRIS, -.76f + i * .3f, 0, .67f, .04f, .72f, .04f);
    }
}
