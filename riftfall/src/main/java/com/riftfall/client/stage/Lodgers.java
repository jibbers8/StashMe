package com.riftfall.client.stage;

import com.riftfall.core.PlayerClass;

import net.minecraft.client.renderer.GlStateManager;

/** What lives on some of the workers and moves on its own: bees, a frog, two sparrows. Drawn in the space of the body they live on. */
final class Lodgers {
    private static final Mesh BEE = Mesh.model(), WINGS = Mesh.model(), FROG = Mesh.model(), LIDS = Mesh.model(), SPARROW = Mesh.model(), ARC = Mesh.model();
    /** The letters they have been practising, row by row. */
    private static final String[] WORD = {"#.#..#", "#.#...", "###..#", "#.#..#", "#.#..#"};
    private static final int[][] SPELT = spelt();

    private Lodgers() {}

    private static int[][] spelt() {
        int n = 0;
        int[][] out = new int[32][];
        for (int y = 0; y < WORD.length; y++) for (int x = 0; x < WORD[y].length(); x++) if (WORD[y].charAt(x) == '#') out[n++] = new int[]{x, y};
        return java.util.Arrays.copyOf(out, n);
    }

    private static float sin(float t) {
        return (float) Math.sin(t);
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** act is how far a figure is into its piece, 0 to 1; always 0 in a run. */
    static void draw(PlayerClass c, float time, float sway, float act) {
        if (c == PlayerClass.PYROMANCER) bees(time, act);
        else if (c == PlayerClass.RANGER) frog(time);
        else if (c == PlayerClass.STORMCALLER) sparrows(time, sway, act);
    }

    private static void bees(float time, float act) {
        if (BEE.isEmpty()) {
            Costume.bee(BEE);
            WINGS.dye(0xE8F0E8).push().turn(0, 30, 0).box(Tile.WHITE, .3f, 0, -.4f, 1.8f, .12f, .9f).pop().push().turn(0, -30, 0).box(Tile.WHITE, -2.1f, 0, -.4f, 1.8f, .12f, .9f).pop();
        }
        // A few on their rounds. The rest come out when there is something to say.
        int n = act > .01f ? SPELT.length : 7;
        for (int i = 0; i < n; i++) {
            float a = time * (.055f + i % 5 * .009f) + i * 2.4f, r = 9 + i % 3 * 2.5f + 2 * sin(time * .03f + i);
            float x = (float) Math.cos(a) * r, z = sin(a) * r * .9f, y = -6 + 7 * sin(a * .6f + i * 1.3f) + sin(time * .4f + i) * .6f, yaw = (float) Math.toDegrees(-a) + 180;
            if (i >= 7) {
                // Out of the comb on his shoulder.
                float out = Math.max(0, act * 1.6f - .1f);
                x = 6 + (x - 6) * Math.min(1, out);
                y = -1 + (y + 1) * Math.min(1, out);
                z *= Math.min(1, out);
            }
            float k = ease(act * 1.7f - .55f - i * .012f);
            if (k > 0) {
                int[] at = SPELT[i];
                x += ((at[0] - 2.5f) * 1.6f + sin(time * .3f + i) * .1f - x) * k;
                y += (6.5f + at[1] * 1.6f + sin(time * .37f + i * 2) * .1f - y) * k;
                z += (-6.4f - z) * k;
                yaw += (-yaw % 360 + sin(time * .1f + i) * 9) * k;
            }
            if (i >= 7 && act < .06f) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(yaw, 0, 1, 0);
            float fat = 1 + .45f * k;
            GlStateManager.scale(fat, fat, fat);
            BEE.draw();
            if (k > .9f) {
                // Settled, and holding their wings in so it can be read.
                GlStateManager.popMatrix();
                continue;
            }
            GlStateManager.translate(0, -.5f, -.2f);
            GlStateManager.rotate(sin(time * 3.1f + i) * 32, 0, 0, 1);
            WINGS.draw();
            GlStateManager.popMatrix();
        }
    }

    private static void frog(float time) {
        if (FROG.isEmpty()) {
            Costume.frog(FROG);
            for (int s = -1; s <= 1; s += 2) LIDS.dye(0x7FA83A).box(Tile.STEM, s * 1.1f - .7f, -2.75f, -1.7f, 1.4f, 1.5f, .6f);
        }
        // Goes under now and then, and comes up looking the other way.
        float t = time % 460, under = t > 400 ? ease((t - 400) / 8) * (1 - ease((t - 440) / 12)) : 0;
        float s = sin(time * .07f + 9.4f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(6.8f, 9.4f, -2.2f);
        GlStateManager.rotate(-6 + s * .8f, 0, 0, 1);
        GlStateManager.translate(0, 3.9f + 2.6f * under + .12f * sin(time * .11f), 0);
        GlStateManager.rotate(((int) (time / 460) & 1) == 0 ? -18 : 40, 0, 1, 0);
        FROG.draw();
        if (time % 74 < 4 || under > 0) LIDS.draw();
        GlStateManager.popMatrix();
    }

    private static void sparrows(float time, float sway, float act) {
        if (SPARROW.isEmpty()) Costume.sparrow(SPARROW);
        for (int i = 0; i < 3; i++) {
            float x = i == 0 ? -7.4f : i == 1 ? 7.2f : 2.2f;
            // Hop, look, hop back. When she makes it spark they all go up in the air at once.
            float t = (time + i * 71) % 150, hop = t < 7 ? sin(t / 7 * 3.14f) : 0, side = ((int) ((time + i * 71) / 150) & 1) == 0 ? 0 : .9f;
            float up = hop * 1.4f + ease(act * 2 - .5f) * (2.6f + 1.6f * Math.abs(sin(time * .5f + i))) + sway * Math.abs(sin(time * .6f + i * 2)) * 2;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + side, -3.8f - up, 3.4f);
            float look = sin(time * .05f + i * 4) > .2f ? 50 : -30;
            GlStateManager.rotate(look + i * 40, 0, 1, 0);
            GlStateManager.rotate(t > 90 && t < 104 ? 24 * Math.abs(sin(t * .8f)) : 0, 1, 0, 0);
            SPARROW.draw();
            GlStateManager.popMatrix();
        }
        // Something gets across, now and then, with a smell of tin.
        if (time * 7.3f % 97 < 5 || act > .5f && time * 3 % 17 < 7) {
            if (ARC.isEmpty()) ARC.glow(true).dye(0xCFFFF8).decal(Tile.SPARK, -5, -1.6f, 0, 10, 3.2f);
            GlStateManager.pushMatrix();
            GlStateManager.translate(((int) time & 1) == 0 ? -7 : 7, -9, 3.8f);
            GlStateManager.scale(.55f, ((int) (time * 2) & 1) == 0 ? 1 : -1, 1);
            ARC.draw();
            GlStateManager.popMatrix();
        }
    }
}
