package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/** The title: what is left of the great bell, back in its frame, over the hole it made. More of it comes back as it is recast. */
public final class BellScene {
    private static final int SEGS = 28;
    private static final float WHO_X = -.95f, WHO_Z = 2.3f, WHO_YAW = 148;
    private static final float HUNG = 2.72f, TALL = 1.95f, MOUTH = 1.22f;
    /** Radius against the mouth, and height from the mouth, of a bell from crown to lip. */
    private static final float[][] PROFILE = {{0, 1}, {.3f, .995f}, {.44f, .965f}, {.515f, .9f}, {.54f, .81f}, {.56f, .7f}, {.585f, .58f}, {.62f, .45f}, {.68f, .33f}, {.77f, .21f},
            {.88f, .11f}, {.97f, .045f}, {1, 0}};
    private static Mesh nave, frame, rope;
    private static final Mesh[] BELLS = new Mesh[5];
    private static final Mesh BIRD = new Mesh(32, true);
    private static final float[][] CANDLES = {{-1.5f, 0, 1.75f, .22f}, {-1.33f, 0, 1.9f, .14f}, {-1.7f, 0, 1.92f, .1f}, {2.35f, 0, .75f, .3f}, {2.5f, 0, .95f, .16f}, {1.45f, 0, 2.1f, .1f},
            {.5f, 0, 2.35f, .12f}, {.7f, 0, 2.42f, .2f}, {-2.5f, 0, -.9f, .26f}, {-2.68f, 0, -.7f, .14f}, {1.3f, 0, -2.45f, .18f}, {1.12f, 0, -2.5f, .28f}, {-.6f, 0, -2.5f, .12f}};

    private final Figure who;
    private final float shift;
    private int stage;
    private float time, angle, speed = .012f, mouseX, mouseY;

    /** stage 0 to 4 says how much of the bell is back, shift slides the picture right, and who may be nobody. */
    public BellScene(PlayerClass who, int stage, float shift) {
        this.who = who == null ? null : new Figure(who);
        this.shift = shift;
        stage(stage);
    }

    /** Whether this is the title's view of it, off to one side. */
    public boolean titled() {
        return shift != 0;
    }

    public void stage(int n) {
        stage = Math.max(0, Math.min(4, n));
    }

    /** Somebody has hit it. */
    public void strike() {
        speed += speed < 0 ? -.022f : .022f;
    }

    /** dt in ticks; mx and my are where the mouse is, -1 to 1. */
    public void tick(float dt, float mx, float my) {
        float ticks = dt;
        time += dt;
        while (dt > 0) {
            float d = Math.min(.5f, dt);
            dt -= d;
            speed += (-.0036f * (float) Math.sin(angle) - .006f * speed) * d;
            // It never quite settles: there is a draught.
            if (Math.abs(angle) < .004f && Math.abs(speed) < .0022f) speed = speed < 0 ? -.0022f : .0022f;
            angle += speed * d;
        }
        mouseX += (mx - mouseX) * .06f;
        mouseY += (my - mouseY) * .06f;
        if (who != null) who.tick(ticks, false);
    }

    private static final float DIST = 6.7f;

    private void view(float aspect) {
        float h = .43f * Math.max(1, 1.5f / aspect);
        Stage.open(h * aspect, h, shift, -.02f, 0x080C0B, .055f);
        float a = -9 + mouseX * 2.4f + (float) Math.sin(time * .006f) * 1.2f;
        double r = Math.toRadians(a);
        Stage.look(.1f - (float) Math.sin(r) * DIST, 2.85f - mouseY * .16f, (float) Math.cos(r) * DIST, a, 13 + mouseY * .8f);
    }

    /** 0 to 1 across and down the window. */
    public boolean overBell(float fx, float fy, float aspect) {
        float x = Stage.screenX(0, 1.7f, 0), y = Stage.screenY(0, 1.7f, 0);
        return Math.abs(fx - x) * aspect < .26f && Math.abs(fy - y) < .25f;
    }

    public void draw(float aspect) {
        build();
        view(aspect);
        float f1 = 1 + .06f * (float) Math.sin(time * .41f) + .04f * (float) Math.sin(time * 1.13f), f2 = 1 + .07f * (float) Math.sin(time * .33f + 2);
        Stage.ambient(.07f, .085f, .09f);
        Stage.lamp(0, -1.5f, .55f, 1.8f, 0xFFB46A, 1.9f * f1, 1.7f);
        Stage.lamp(1, 2.35f, .6f, 1, 0xFFB46A, 1.9f * f2, 1.7f);
        Stage.lamp(2, .6f, .4f, 2.4f, 0xFFB46A, 1.2f * f1, 1.4f);
        Stage.lamp(3, 0, -1.6f, 0, 0x6FC0A8, 2.2f + .3f * (float) Math.sin(time * .02f), 2.1f);
        Stage.lamp(4, 1.4f, 5.6f, .6f, 0xBFD6DC, 2.6f, 3.6f);
        Stage.lamp(5, .2f, .35f, -2.5f, 0xFFB46A, 1.5f * f2, 1.8f);
        Stage.lamp(6, -2.6f, .5f, -.8f, 0xFFB46A, 1.4f * f1, 1.6f);
        Stage.lamp(7, -1.6f, 3.2f, 4.5f, 0xFFD9B0, .75f, 3.6f);

        nave.draw();
        frame.draw();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, HUNG, 0);
        GlStateManager.rotate((float) Math.toDegrees(angle), 0, 0, 1);
        bell(stage).draw();
        GlStateManager.popMatrix();
        hanging();
        if (who != null) who.draw(WHO_X, 0, WHO_Z, WHO_YAW, .95f, time, true);

        Stage.glowing(true);
        if (who != null) who.flames(WHO_X, 0, WHO_Z, WHO_YAW, .95f, time, 1);
        // Light from above falls through the roof, past the bell and on down.
        Stage.shaft(2.1f, 6.6f, .1f, 2.6f, 8.4f, -13, 0xBFD6DC, .17f);
        Stage.shaft(1.2f, 6.6f, -.4f, 1.2f, 8.4f, -9, 0xBFD6DC, .12f);
        Stage.glow(0, -1.2f, 0, 2.6f, 0x4E8C7B, .2f + .03f * (float) Math.sin(time * .02f));
        for (int i = 0; i < CANDLES.length; i++) {
            float[] c = CANDLES[i];
            Stage.flame(c[0], c[3] + .03f, c[2], .17f, time, i, 1);
            Stage.glow(c[0], c[3] + .1f, c[2], .5f, 0xF7A63C, .3f + .05f * (float) Math.sin(time * .8f + i * 2));
        }
        Random r = new Random(9);
        for (int i = 0; i < 70; i++) {
            float ph = r.nextFloat() * 100, sp = .003f + r.nextFloat() * .006f, y = 5.4f - (time * sp + ph) % 6.6f;
            float x = .9f - y * -.12f + (r.nextFloat() - .5f) * 2.4f + .1f * (float) Math.sin(time * .017f + ph), z = (r.nextFloat() - .5f) * 2.6f;
            Stage.glow(x, y, z, .016f + .01f * r.nextFloat(), 0xDCE6DE, .28f + .24f * (float) Math.sin(time * .045f + ph));
        }
        // Sparks come up out of it now and then. Something is still warm down there.
        for (int i = 0; i < 12; i++) {
            float life = (time * .009f + i * .37f) % 1, a = i * 2.4f + life * 1.4f;
            Stage.glow((float) Math.cos(a) * (.4f + i % 4 * .25f), -2.6f + life * 3.4f, (float) Math.sin(a) * .8f, .022f, 0xF7A63C, .7f * (float) Math.sin(life * Math.PI));
        }
        Stage.glowing(false);
        Stage.close();
    }

    // ---- what is there

    private static float rim(float a) {
        return 1.92f + .22f * (float) Math.sin(a * 3 + 1) + .14f * (float) Math.sin(a * 7) + .08f * (float) Math.sin(a * 13 + 2);
    }

    private static void build() {
        if (nave != null) return;
        Random r = new Random(23);
        Mesh m = new Mesh(32, true).shade(new Mesh.Shade() {
            @Override
            public float at(float x, float y, float z) {
                if (y < -.2f) return Math.max(.05f, 1 + (y + .2f) * .24f);
                return Math.min(1, .6f + .5f * Math.max(y, Math.min(z + 4.4f, 4)));
            }
        });
        for (int gx = -22; gx < 16; gx++)
            for (int gz = -10; gz < 11; gz++) {
                float x = (gx + .5f) * .56f + (gz % 2 == 0 ? .2f : 0), z = (gz + .5f) * .46f, d = (float) Math.hypot(x, z), a = (float) Math.atan2(z, x), edge = d - rim(a);
                if (edge < 0) continue;
                // The nearer the hole, the less a slab can be trusted.
                float loose = Math.max(0, 1 - edge / .7f), drop = r.nextFloat() * .05f * loose;
                m.push().at(x, -drop, z).turn(loose * (r.nextFloat() * 9) * (z > 0 ? -1 : 1), (r.nextFloat() - .5f) * (2 + 12 * loose), loose * r.nextFloat() * 9 * (x > 0 ? 1 : -1));
                m.box(Tile.FLAG, -.275f, -.14f, -.225f, .55f, .14f, .45f).pop();
            }
        for (int i = 0; i < 26; i++) {
            float a = r.nextFloat() * 6.28f, d = rim(a) + .1f + r.nextFloat() * .8f, s = .05f + r.nextFloat() * .12f;
            m.push().at((float) Math.cos(a) * d, s * .4f, (float) Math.sin(a) * d).turn(r.nextInt(60), r.nextInt(90), r.nextInt(60)).box(i % 4 == 0 ? Tile.OAK : Tile.WALL, -s / 2, -s / 2, -s / 2, s * 1.4f, s, s).pop();
        }
        // The shaft: earth for a yard, then somebody's cellar, then stone nobody laid.
        for (int ring = 0; ring < 9; ring++)
            for (int i = 0; i < 22; i++) {
                float a0 = i * 6.2832f / 22, a1 = (i + 1) * 6.2832f / 22, y0 = -.04f - ring * .8f, y1 = y0 - .8f;
                float r0 = rim(1.57f - a0) + .24f, r1 = rim(1.57f - a1) + .24f;
                float s0 = (float) Math.sin(a0), c0 = (float) Math.cos(a0), s1 = (float) Math.sin(a1), c1 = (float) Math.cos(a1);
                m.quad(ring == 0 ? Tile.SOIL : ring < 3 ? Tile.BRICK : ring % 3 == 0 ? Tile.WALL : Tile.WALL_WET, -s0, 0, -c0, s0 * r0, y0, c0 * r0, s1 * r1, y0, c1 * r1, s1 * r1, y1, c1 * r1, s0 * r0, y1, c0 * r0);
            }
        // Nave: back wall with one tall louvred opening, piers either side, and a roof with a hole to match the floor.
        m.pave(Tile.WALL, -17.4f, 6.6f, -4.6f, 16.8f, 0, 0, 0, -6.6f, 0, 0, 0, 1).pave(Tile.WALL, .8f, 6.6f, -4.6f, 12.6f, 0, 0, 0, -6.6f, 0, 0, 0, 1);
        m.pave(Tile.WALL_WET, -.6f, 1.6f, -4.6f, 1.4f, 0, 0, 0, -1.6f, 0, 0, 0, 1);
        // Night, behind the louvres.
        m.dye(0x5F7C86).quad(Tile.LINEN, 0, 0, 1, -.6f, 6.6f, -4.95f, .8f, 6.6f, -4.95f, .8f, 1.6f, -4.95f, -.6f, 1.6f, -4.95f);
        m.dye(0x9FB9BE);
        for (int i = 0; i < 11; i++) m.push().at(.1f, 1.8f + i * .44f, -4.62f).turn(32, 0, 0).box(Tile.OAK, -.68f, -.02f, -.18f, 1.36f, .05f, .4f).pop();
        m.dye(0xFFFFFF).box(Tile.WALL, -.78f, 1.5f, -4.66f, .2f, 5, .3f).box(Tile.WALL, .78f, 1.5f, -4.66f, .2f, 5, .3f).box(Tile.WALL_WET, -.86f, 1.4f, -4.66f, 1.9f, .2f, .42f);
        for (int s = -1; s <= 1; s += 2)
            for (int k = 0; k < 2; k++) {
                float x = s * (3.3f + k * 2.5f), z = -3.9f + k * 1.2f;
                m.box(Tile.WALL_WET, x - .48f, 0, z - .48f, .96f, .35f, .96f).box(Tile.WALL, x - .4f, .35f, z - .4f, .8f, .14f, .8f);
                for (int i = 0; i < 6; i++) m.box(Tile.WALL, x - .31f, .49f + i * .96f, z - .31f, .62f, .96f, .62f);
            }
        for (int i = 0; i < 3; i++) m.push().at(-5 + i * .1f, 0, 1.5f - i * 1.3f).turn(0, 14 + i * 5, i == 1 ? 9 : 0).dye(0xD0B898).box(Tile.OAK, -.9f, .4f, -.2f, 1.8f, .07f, .42f).box(Tile.OAK, -.9f, .4f, -.26f, 1.8f, .62f, .07f).box(Tile.OAK, -.92f, 0, -.26f, .07f, 1.05f, .5f).box(Tile.OAK, .85f, 0, -.26f, .07f, 1.05f, .5f).dye(0xFFFFFF).pop();
        // Pieces of the bell that nobody has carried back yet.
        for (int i = 0; i < 6; i++) {
            float a = -.55f + i * .36f, d = 2.8f + i % 3 * .3f;
            m.push().at((float) Math.cos(a) * -d, .1f, (float) Math.sin(a) * d).turn(64 + i * 9, i * 50, 12).box(i % 2 == 0 ? Tile.GREEN : Tile.BRONZE, -.22f, -.16f, -.03f, .42f, .3f, .06f).box(Tile.FRACTURE, .2f, -.16f, -.03f, .015f, .3f, .06f).pop();
        }
        for (float[] c : CANDLES) m.box(Tile.WAX, c[0] - .08f, 0, c[2] - .08f, .16f, .025f, .16f).taper(Tile.WAX, c[0] - .045f, 0, c[2] - .045f, .09f, c[3], .09f, .8f, .8f);
        nave = m;

        Mesh f = new Mesh(32, true).dye(0xF0E0C8);
        for (int s = -1; s <= 1; s += 2) {
            // Two A frames and the sill they stand on, either side of the drop.
            float x = s * 2.02f;
            f.dye(0xF0E0C8).box(Tile.TIMBER, x - .15f, 0, -1.9f, .3f, .26f, 3.8f);
            for (int k = -1; k <= 1; k += 2) f.push().at(x, .2f, k * 1.5f).turn(-k * 26, 0, 0).box(Tile.TIMBER, -.12f, 0, -.13f, .24f, 3.25f, .26f).pop();
            f.box(Tile.TIMBER, x - .1f, 1.36f, -1, .2f, .2f, 2).box(Tile.TIMBER, x - .2f, 2.86f, -.34f, .4f, .24f, .68f);
            f.dye(0xFFFFFF).box(Tile.IRON, x - .17f, 1.32f, -.12f, .34f, .28f, .24f).box(Tile.IRON, x - .22f, 3.02f, -.16f, .44f, .2f, .32f);
        }
        f.dye(0xF6E6D0).box(Tile.TIMBER, -2.35f, 3.02f, -.2f, 4.7f, .42f, .4f).dye(0xFFFFFF);
        for (int i = -2; i <= 2; i++) f.box(Tile.IRON, i * .42f - .05f, 2.98f, -.225f, .1f, .5f, .45f);
        // The wheel, for whoever used to swing it.
        f.push().at(1.62f, 3.1f, 0).turn(0, 90, 0);
        for (int i = 0; i < 16; i++) f.push().turn(0, 0, i * 22.5f).at(0, 1.02f, 0).dye(0xE0CAA8).box(Tile.TIMBER, -.215f, -.06f, -.05f, .43f, .12f, .1f).pop();
        for (int i = 0; i < 4; i++) f.push().turn(0, 0, i * 45).box(Tile.TIMBER, -.035f, -1, -.03f, .07f, 2, .06f).pop();
        f.dye(0xFFFFFF).box(Tile.IRON, -.14f, -.14f, -.09f, .28f, .28f, .18f).pop();
        frame = f;

        rope = new Mesh(32, true).box(Tile.ROPE, -.022f, -7, -.022f, .044f, 7, .044f);
        for (int i = 0; i < 9; i++) rope.box(Tile.ROPE, -.045f, -1.6f - i * .55f, -.045f, .09f, .08f, .09f);
        rope.box(Tile.SALLY, -.055f, -1.35f, -.055f, .11f, .7f, .11f);
        BIRD.push().size(1 / 40f, -1 / 40f, -1 / 40f);
        Costume.pigeon(BIRD, 0x98A2B0, true);
        BIRD.pop();
    }

    /** Whether a cell of the bell is still missing. The break faces the camera and a little to the left. */
    private static boolean gone(int stage, int seg, int ring) {
        if (stage >= 4 || ring < 2) return false;
        double a = seg * 2 * Math.PI / SEGS + .62;
        while (a > Math.PI) a -= 2 * Math.PI;
        float wide = 2.05f - .4f * stage, deep = .84f - .12f * stage;
        double off = Math.abs(a) / wide;
        if (off >= 1) return false;
        double up = deep * Math.sqrt(1 - off * off) + .13 * Math.sin(seg * 2.3 + stage) + .07 * Math.sin(seg * 5.1);
        return ring / (double) (PROFILE.length - 1) > 1 - up;
    }

    private static Mesh bell(int stage) {
        if (BELLS[stage] != null) return BELLS[stage];
        Mesh m = new Mesh(32, true);
        Random r = new Random(31);
        // The crown it hangs by.
        for (int i = 0; i < 3; i++) m.push().turn(0, i * 60, 0).box(Tile.BRONZE, -.26f, -.05f, -.05f, .1f, .34f, .1f).box(Tile.BRONZE, .16f, -.05f, -.05f, .1f, .34f, .1f).box(Tile.BRONZE, -.26f, .22f, -.05f, .52f, .1f, .1f).pop();
        m.box(Tile.IRON, -.07f, .1f, -.24f, .14f, .3f, .48f);
        float thick = .09f, step = 6.28319f / SEGS;
        for (int ring = 0; ring < PROFILE.length - 1; ring++) {
            float[] p = PROFILE[ring], q = PROFILE[ring + 1];
            float r0 = p[0] * MOUTH, r1 = q[0] * MOUTH, y0 = (p[1] - 1) * TALL, y1 = (q[1] - 1) * TALL;
            float run = (float) Math.hypot(r1 - r0, y1 - y0), slope = (r1 - r0) / Math.max(.02f, y0 - y1);
            boolean letters = ring == 4 || ring == 8, bead = ring == 3 || ring == 11;
            for (int i = 0; i < SEGS; i++) {
                if (gone(stage, i, ring)) continue;
                float a0 = i * step, a1 = a0 + step;
                int patch = (i * 7 + ring * 5 + i * ring) % 11;
                // Recast metal has had no time to go green.
                boolean fresh = !letters && ring > 2 && gone(Math.max(0, stage - 1), i, ring) && stage > 0;
                Tile t = letters ? Tile.BAND : bead || fresh ? Tile.BRASS : patch < 4 ? Tile.GREEN : Tile.BRONZE;
                float u = letters ? i % 4 * 8 : 4 + (i * 9 + ring * 3) % 20, v = letters ? 0 : 3 + r.nextInt(12);
                m.dye(fresh ? 0xFFF0D8 : 0xFFFFFF).turned(t, a0, a1, r0, y0, r1, y1, slope, u, v, 8, letters ? 32 : Math.min(16, run * 32), 1);
                m.dye(0x9A9488).turned(Tile.GREEN, a0, a1, Math.max(0, r0 - thick), y0 - .02f, r1 - thick, y1, slope, 4, 4, 8, Math.min(16, run * 32), -1).dye(0xFFFFFF);
                // Broken edges: bright, with the thickness of the wall in them.
                if (gone(stage, (i + 1) % SEGS, ring)) broken(m, a1, r0, y0, r1, y1, thick);
                if (gone(stage, (i + SEGS - 1) % SEGS, ring)) broken(m, a0, r0, y0, r1, y1, thick);
                if (ring + 2 == PROFILE.length || gone(stage, i, ring + 1)) {
                    float s0 = (float) Math.sin(a0), c0 = (float) Math.cos(a0), s1 = (float) Math.sin(a1), c1 = (float) Math.cos(a1), in = r1 - thick;
                    m.quad(ring + 2 == PROFILE.length ? Tile.BRASS : Tile.FRACTURE, 0, -1, 0, s0 * r1, y1, c0 * r1, s1 * r1, y1, c1 * r1, s1 * in, y1, c1 * in, s0 * in, y1, c0 * in);
                }
            }
        }
        return BELLS[stage] = m;
    }

    private static void broken(Mesh m, float a, float r0, float y0, float r1, float y1, float thick) {
        float s = (float) Math.sin(a), c = (float) Math.cos(a);
        m.quad(Tile.FRACTURE, c, 0, -s, s * r0, y0, c * r0, s * (r0 - thick), y0, c * (r0 - thick), s * (r1 - thick), y1, c * (r1 - thick), s * r1, y1, c * r1);
    }

    private void hanging() {
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(i == 0 ? -.72f : 1.62f, i == 0 ? 3.02f : 3.1f, i == 0 ? .1f : 1.04f);
            GlStateManager.rotate((float) Math.sin(time * .021f + i * 2) * .8f, 0, 0, 1);
            GlStateManager.rotate((float) Math.sin(time * .017f + i) * .8f, 1, 0, 0);
            rope.draw();
            GlStateManager.popMatrix();
        }
        float shuffle = (float) Math.sin(time * .008f) > .4f ? .25f : 0;
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(-1.35f + i * .42f + shuffle * i, 3.44f, 0);
            GlStateManager.rotate(i == 0 ? 25 : -40 + 30 * (float) Math.sin(time * .02f), 0, 1, 0);
            GlStateManager.rotate(5 * Math.max(0, (float) Math.sin(time * .16f + i * 3)), 1, 0, 0);
            BIRD.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
    }
}
