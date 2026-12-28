package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

import org.lwjgl.opengl.GL11;

/** Red shoots out of the hand and up the haft, for as long as somebody is beside themselves. Others see the same thing on their shoulders. */
final class Overgrowth {
    private static final int BARK = 0x5A2420, RED = 0xC9402F, TIP = 0xFF7A52;
    private static float grown;
    private static float last;
    private static WorldRenderer out;

    private Overgrowth() {}

    static void draw(Hands h, Pose o, Look k, float scale) {
        float now = ClientState.now();
        // It has let go for a while, so it starts again from nothing.
        if (now - last > 5) grown = 0;
        grown = Math.min(1, grown + Math.max(0, Math.min(3, now - last)) / 6);
        last = now;
        float up = grown * (1 + .05f * Pose.sin(now * .7f)), u = scale / 16, long_ = Math.min(17, (k.to - k.grip) * .8f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(o.v[0], o.v[1], o.v[2]);
        o.rotate();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        out = Tessellator.getInstance().getWorldRenderer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        // Wound round the haft in short straight pieces, with a thorn at every other joint.
        for (int s = 0; s < 3; s++) {
            float px = 0, py = 0, pz = 0;
            int n = 9;
            for (int i = 0; i <= n; i++) {
                float f = (float) i / n;
                if (f > up) break;
                double a = s * 2.1 + i * (.85 + s * .12);
                float r = (1.9f - .5f * f) * u, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, y = (-1.5f + (long_ + 1.5f) * f * (1 - s * .16f)) * u, w = (.62f - .28f * f) * u;
                if (i > 0) {
                    beam(px, py, pz, x, y, z, w, Draw.mix(BARK, RED, .35f + .5f * f));
                    if (i % 2 == s % 2) beam(x, y, z, x * 2.1f, y + 1.3f * u, z * 2.1f, w * .7f, i > n - 3 ? TIP : RED);
                }
                px = x;
                py = y;
                pz = z;
            }
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    /** A square stick, a little darker on two of its sides. */
    private static void beam(float x0, float y0, float z0, float x1, float y1, float z1, float w, int c) {
        for (int i = 0; i < 4; i++) {
            float a = i * 1.5708f + .7854f, b = a + 1.5708f, ax = Pose.cos(a) * w, az = Pose.sin(a) * w, bx = Pose.cos(b) * w, bz = Pose.sin(b) * w;
            int s = Draw.mix(0, c, i == 0 ? 1 : i == 2 ? .55f : .78f);
            put(x0 + ax, y0, z0 + az, s);
            put(x0 + bx, y0, z0 + bz, s);
            put(x1 + bx, y1, z1 + bz, s);
            put(x1 + ax, y1, z1 + az, s);
        }
    }

    private static void put(float x, float y, float z, int c) {
        out.pos(x, y, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
    }
}
