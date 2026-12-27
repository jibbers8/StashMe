package com.riftfall.client.stage;

import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/** Going down: the wall slides up past a bucket with one candle in it. */
public final class Shaft {
    private static final float RADIUS = 1.9f, COURSE = .8f;
    private static final int COURSES = 10, SIDES = 20;
    private static final float PERIOD = COURSE * COURSES;
    private static Mesh wall, bucket, rope;

    private Shaft() {}

    /** depth is how far down, in blocks; time in ticks. */
    public static void draw(float aspect, float depth, float time) {
        build();
        float h = .62f * Math.max(1, 1.4f / aspect);
        Stage.open(h * aspect, h, 0, 0, 0x060908, .16f);
        float drift = (float) Math.sin(time * .021f) * 4;
        Stage.look((float) Math.sin(time * .017f) * .12f, .35f, 1.45f, drift, 9);
        float flick = 1 + .07f * (float) Math.sin(time * .43f) + .05f * (float) Math.sin(time * 1.21f);
        Stage.ambient(.05f, .065f, .07f);
        float swing = 3.2f * (float) Math.sin(time * .05f), x = (float) Math.sin(Math.toRadians(swing)) * 2.4f;
        Stage.lamp(0, x + .1f, .22f, .32f, 0xFFB870, 2.5f * flick, 1.5f);
        Stage.lamp(1, 0, 3.4f, 0, 0x86AFA8, 1.5f, 2.2f);
        Stage.lamp(2, 0, -3.6f, 0, 0x3F7A6C, 1.1f, 2.4f);
        float off = depth % PERIOD;
        for (int i = -1; i <= 1; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, off + i * PERIOD, 0);
            wall.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 2.4f, 0);
        GlStateManager.rotate(swing, 0, 0, 1);
        rope.draw();
        GlStateManager.translate(0, -2.4f, 0);
        GlStateManager.rotate(time * .5f, 0, 1, 0);
        bucket.draw();
        GlStateManager.popMatrix();
        Stage.glowing(true);
        Stage.flame(x, .1f, .02f, .17f, time, 3, 1);
        Stage.glow(x, .17f, .02f, .75f, 0xF7A63C, .34f * flick);
        Stage.shaft(.2f, 3.6f, -.3f, 1.4f, 5, 3, 0xBFD6DC, .1f);
        Random r = new Random(4);
        for (int i = 0; i < 26; i++) {
            float ph = r.nextFloat() * 4, a = r.nextFloat() * 6.28f, d = .4f + r.nextFloat();
            Stage.glow((float) Math.cos(a) * d, (depth * (.7f + r.nextFloat() * .3f) + ph) % 4 - 2, (float) Math.sin(a) * d * .6f, .012f, 0xE9E1CC, .4f);
        }
        Stage.glowing(false);
        Stage.close();
    }

    private static void build() {
        if (wall != null) return;
        Random r = new Random(41);
        Mesh m = new Mesh(32, true);
        Tile[] strata = {Tile.WALL, Tile.WALL, Tile.WALL_WET, Tile.BRICK, Tile.BRICK, Tile.BRICK, Tile.WALL, Tile.WALL_WET, Tile.SOIL, Tile.WALL};
        for (int c = 0; c < COURSES; c++)
            for (int i = 0; i < SIDES; i++) {
                float a0 = i * 6.28319f / SIDES, a1 = (i + 1) * 6.28319f / SIDES, y0 = -c * COURSE, y1 = y0 - COURSE;
                float s0 = (float) Math.sin(a0) * RADIUS, c0 = (float) Math.cos(a0) * RADIUS, s1 = (float) Math.sin(a1) * RADIUS, c1 = (float) Math.cos(a1) * RADIUS;
                m.quad(strata[c], -s0, 0, -c0, s0, y0, c0, s1, y0, c1, s1, y1, c1, s0, y1, c0);
            }
        // What people have left in the wall: beams, pegs, a shelf or two, somebody's candles.
        for (int i = 0; i < 9; i++) {
            float y = -.3f - i * .87f, a = 180 + (r.nextFloat() - .5f) * 130;
            m.push().at(0, y, 0).turn(0, a, 0);
            if (i % 3 == 0) m.box(Tile.TIMBER, -.7f, 0, RADIUS - .22f, 1.4f, .16f, .3f).box(Tile.IRON, -.5f, -.02f, RADIUS - .24f, .08f, .2f, .3f).box(Tile.IRON, .42f, -.02f, RADIUS - .24f, .08f, .2f, .3f);
            else if (i % 3 == 1) m.dye(0xD8C4A6).box(Tile.OAK, -.3f, 0, RADIUS - .26f, .6f, .05f, .24f).dye(0xFFFFFF).box(Tile.WAX, -.16f, .05f, RADIUS - .16f, .06f, .14f, .06f).box(Tile.WAX, .02f, .05f, RADIUS - .14f, .06f, .09f, .06f);
            else m.box(Tile.IRON, -.03f, 0, RADIUS - .2f, .06f, .06f, .22f).box(Tile.ROPE, -.02f, -.75f, RADIUS - .19f, .04f, .78f, .04f);
            m.pop();
        }
        wall = m;
        Mesh b = new Mesh(32, true);
        b.dye(0xD8BE98).taper(Tile.OAK, -.2f, -.36f, -.2f, .4f, .34f, .4f, 1.18f, 1.18f).dye(0xFFFFFF);
        b.box(Tile.IRON, -.22f, -.3f, -.22f, .44f, .04f, .44f).box(Tile.IRON, -.236f, -.1f, -.236f, .472f, .04f, .472f);
        for (int s = -1; s <= 1; s += 2) b.push().at(s * .235f, -.08f, 0).turn(0, 0, s * 25).box(Tile.IRON, -.012f, 0, -.012f, .024f, .55f, .024f).pop();
        b.box(Tile.WAX, -.03f, -.06f, -.03f, .06f, .15f, .06f).dye(0x2A231C).box(Tile.DARK, -.17f, -.04f, -.17f, .34f, .01f, .34f);
        bucket = b;
        rope = new Mesh(32, true).box(Tile.ROPE, -.018f, -2.05f, -.018f, .036f, 6, .036f).box(Tile.ROPE, -.04f, -2.08f, -.04f, .08f, .1f, .08f);
    }
}
