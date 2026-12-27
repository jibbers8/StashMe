package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;
import com.riftfall.core.WeaponType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

/** Everything drawn on a held weapon besides its model: the live flame, the bowstring, the light in the wand. */
final class Props {
    private static final float[] AT = new float[3];

    private Props() {}

    /**
     * Drawn with the hand at the origin and nothing rotated yet, which on screen means squares already face the viewer.
     * faceY and faceX turn them there otherwise.
     */
    static void lights(Hands h, Look k, Pose p, float scale, float faceY, float faceX) {
        float t = ClientState.now();
        if (k == Look.CINDER_STAFF) {
            p.point((29 - k.grip) * scale / 16, (4.7f - 8) * scale / 16, AT);
            start(faceY, faceX);
            if (h.out > 0) {
                WeaponFx.square(4, 0, .05f + .02f * Pose.sin(t * .3f), .07f, .07f, 0x5A5350, .5f);
            } else {
                float heat = h.heat, tall = scale * (.2f + .22f * heat) * (1 + .12f * Pose.sin(t * 1.3f)), lean = .02f * Pose.sin(t * .7f);
                WeaponFx.square(0, 0, tall * .4f, tall * 2.2f, tall * 2.2f, 0xF7A63C, .28f + .2f * heat);
                WeaponFx.square(2, lean, tall * .8f, tall * .75f, tall, com.riftfall.client.Draw.mix(0xF7A63C, 0xFFE6A8, heat), .95f);
                WeaponFx.square(2, lean * .5f, tall * .6f, tall * .4f, tall * .65f, 0xFFF1C4, 1);
            }
            stop();
        } else if (k == Look.STARWAND) {
            p.point((12 - k.grip) * scale / 16, 0, AT);
            float lit = Math.min(1, .3f + h.stars * .15f), s = scale * (.32f + .05f * h.stars) * (1 + .06f * Pose.sin(t * .4f));
            start(faceY, faceX);
            WeaponFx.square(0, 0, 0, s, s, 0xF0CF8A, lit * .5f);
            WeaponFx.square(3, 0, 0, s * .4f, s * .4f, 0xFFF1C4, lit);
            stop();
        } else if (k == Look.VOID_REPEATER && h.hum() > .02f) {
            p.point((20 - k.grip) * scale / 16, 0, AT);
            float f = h.hum(), s = scale * (.3f + .16f * f) * (1 + .1f * Pose.sin(t * 2.6f));
            start(faceY, faceX);
            WeaponFx.square(8, 0, 0, s * ((t * .13f) % 1), s * ((t * .13f) % 1), 0xE2DCCD, f * (1 - (t * .13f) % 1));
            WeaponFx.square(0, 0, 0, s, s, 0xCBC4B4, f * .45f);
            stop();
        }
    }

    private static void start(float faceY, float faceX) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(AT[0], AT[1], AT[2]);
        GlStateManager.rotate(faceY, 0, 1, 0);
        GlStateManager.rotate(faceX, 1, 0, 0);
        Trail.glow();
        Minecraft.getMinecraft().getTextureManager().bindTexture(WeaponFx.SHEET);
    }

    private static void stop() {
        Trail.glowEnd();
        GlStateManager.popMatrix();
    }

    /** How far the string is back, in model units from its rest. */
    static float pull(Hands h) {
        float d = h.type == WeaponType.GALEBOW ? h.drawn() : 0;
        if (h.type == WeaponType.GALEBOW && h.move == com.riftfall.run.Arms.LET_GO) return h.age() < 3 ? -1.2f * Pose.sin(h.age() * 4) : 0;
        return Math.min(1, d) * 11;
    }

    static final float STRING = 14.1f;

    /** Drawn inside the bow's own space, grip at the origin. */
    static void bow(Hands h, Look k, float scale, ItemStack s) {
        float u = scale / 16, z = (STRING - 8) * u, top = 15.8f * u, back = z + pull(h) * u, w = .22f * u;
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = -1; i <= 1; i += 2) {
            r.pos(-w, i * top, z).color(233, 225, 204, 255).endVertex();
            r.pos(w, i * top, z).color(233, 225, 204, 255).endVertex();
            r.pos(w, 0, back).color(203, 196, 180, 255).endVertex();
            r.pos(-w, 0, back).color(203, 196, 180, 255).endVertex();
            r.pos(0, i * top, z - w).color(203, 196, 180, 255).endVertex();
            r.pos(0, i * top, z + w).color(203, 196, 180, 255).endVertex();
            r.pos(0, 0, back + w).color(180, 172, 158, 255).endVertex();
            r.pos(0, 0, back - w).color(180, 172, 158, 255).endVertex();
        }
        t.draw();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
        if (h.drawn() <= 0) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, .9f * u, back);
        Look.drawArrow(s, scale * .95f);
        if (h.drawn() > 1) {
            // Full, and for a moment perfect.
            GlStateManager.translate(0, 0, -21 * u);
            Trail.glow();
            Minecraft.getMinecraft().getTextureManager().bindTexture(WeaponFx.SHEET);
            float f = .22f * scale;
            WeaponFx.square(3, 0, 0, f, f, 0xF0CF8A, 1);
            Trail.glowEnd();
        }
        GlStateManager.popMatrix();
    }
}
