package com.riftfall.client.weapon;

import com.riftfall.client.Draw;
import com.riftfall.core.Blow;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

import org.lwjgl.opengl.GL11;

/**
 * The air a weapon has just cut. Nothing is remembered from frame to frame: the pose is asked where it was a moment ago,
 * so the trail lies exactly where the edge went, on screen and on the body.
 */
final class Trail {
    /** Turns a pose into the place of the leading hand, in blocks from the eye. */
    interface Placer {
        void hand(Pose p, float[] out);
    }

    private static final int STEPS = 16;
    private static final float[] HAND = new float[3], A = new float[3], B = new float[3];
    private static final float[] PREV = new float[6], NEXT = new float[6];

    private Trail() {}

    static void draw(Hands h, Look k, float scale, boolean left, Placer placer) {
        float strength = h.cutting();
        if (strength <= 0) return;
        Blow b = h.blow();
        boolean skill = h.sweeping(), line = !skill && b != null && b.form == Blow.Form.LINE;
        // A quick weapon leaves a short trail, a turning one a long one.
        float span = skill ? h.whirling() ? 4 : 3 : (b != null && b.form == Blow.Form.SPIN ? 5 : line ? 3 : 2.6f) * Math.min(1.3f, h.length() / 14f + .3f);
        int c = h.rang || h.riposte ? 0xFFFFFF : k.color;
        int red = c >> 16 & 255, green = c >> 8 & 255, blue = c & 255;
        glow();
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        boolean had = false;
        for (int i = 0; i <= STEPS; i++) {
            Pose p = h.earlier(span * i / STEPS, left);
            if (p == null) break;
            placer.hand(p, HAND);
            if (line) {
                p.point((k.to - k.grip) * scale / 16, 0, A);
                float half = .035f * k.sweep * scale;
                set(NEXT, 0, p, HAND[0] + A[0], HAND[1] + A[1] + half, HAND[2] + A[2]);
                set(NEXT, 3, p, HAND[0] + A[0], HAND[1] + A[1] - half, HAND[2] + A[2]);
            } else {
                float mid = k.to - (k.to - k.from) * Math.min(1, .55f * k.sweep);
                p.point((mid - k.grip) * scale / 16, k.edge * scale / 24, A);
                p.point((k.to - k.grip) * scale / 16, k.edge * scale / 16, B);
                set(NEXT, 0, p, HAND[0] + A[0], HAND[1] + A[1], HAND[2] + A[2]);
                set(NEXT, 3, p, HAND[0] + B[0], HAND[1] + B[1], HAND[2] + B[2]);
            }
            if (had) {
                // In flat steps: it breaks up behind the edge rather than melting.
                float a0 = fade(i) * strength, a1 = a0, inner = line ? 1 : .08f, peak = h.rang ? .85f : .6f;
                put(w, PREV, 0, red, green, blue, a0 * peak * inner);
                put(w, NEXT, 0, red, green, blue, a1 * peak * inner);
                put(w, NEXT, 3, red, green, blue, a1 * peak);
                put(w, PREV, 3, red, green, blue, a0 * peak);
            }
            System.arraycopy(NEXT, 0, PREV, 0, 6);
            had = true;
        }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        glowEnd();
    }

    private static float fade(int i) {
        float f = 1 - (float) ((i - 1) / 2 * 2) / STEPS;
        return f * f;
    }

    private static void set(float[] o, int i, Pose p, float x, float y, float z) {
        float t = -p.v[6] * (float) Math.PI / 180, c = Pose.cos(t), s = Pose.sin(t);
        o[i] = x * c + z * s;
        o[i + 1] = y;
        o[i + 2] = -x * s + z * c;
    }

    private static void put(WorldRenderer w, float[] p, int i, int r, int g, int b, float a) {
        w.pos(p[i], p[i + 1], p[i + 2]).color(r, g, b, (int) (a * 255)).endVertex();
    }

    // ---- the state for anything that shines

    static void glow() {
        Draw.fullLight();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.depthMask(false);
    }

    static void glowEnd() {
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.color(1, 1, 1, 1);
    }
}
