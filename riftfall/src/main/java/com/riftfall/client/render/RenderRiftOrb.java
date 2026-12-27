package com.riftfall.client.render;

import com.riftfall.client.Draw;
import com.riftfall.entity.EntityRiftOrb;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** What the dead leave: a bead of red sap, or a square credit. Hard edged, with only a little light round it. */
public class RenderRiftOrb extends Render<EntityRiftOrb> {
    private static final double PIXEL = 1 / 16d;
    /** Light on the top, the sides and underneath. */
    private static final float[] SHADE = {1, .82f, .62f, .5f};

    public RenderRiftOrb(RenderManager m) {
        super(m);
        shadowSize = .12f;
        shadowOpaque = .5f;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRiftOrb e) {
        return Draw.GLOW;
    }

    @Override
    public void doRender(EntityRiftOrb e, double x, double y, double z, float yaw, float partial) {
        float t = e.ticksExisted + partial + e.getEntityId() * 7;
        boolean sap = e.healing();
        int c = sap ? 0xE0483A : 0xF0B84A;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + .22 + Math.sin(t * .15) * .07, z);
        RenderRiftBolt.glowStart(this);
        GlStateManager.pushMatrix();
        RenderRiftBolt.faceCamera(renderManager);
        RenderRiftBolt.billboard(.26f + .03f * (float) Math.sin(t * .4), c, .45f);
        GlStateManager.popMatrix();
        RenderRiftBolt.glowEnd();

        Draw.fullLight();
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.rotate(t * 5, 0, 1, 0);
        Tessellator s = Tessellator.getInstance();
        WorldRenderer w = s.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        if (sap) {
            box(w, 1.5, -2, 1, 1.5, c);
            box(w, .75, 1, 2.25, .75, 0xF8704C);
            box(w, .5, -1, 0, 1.7, 0xFDB98A);
        } else {
            box(w, 1.75, -1.75, 1.75, .5, 0xB57D14);
            box(w, 1.25, -1.25, 1.25, .6, c);
            box(w, .5, -.75, .75, .75, 0xFDEC9C);
        }
        s.draw();
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** In pixels: half its width, bottom, top, half its depth. */
    private static void box(WorldRenderer w, double wide, double low, double high, double deep, int c) {
        double a = wide * PIXEL, b = low * PIXEL, t = high * PIXEL, d = deep * PIXEL;
        quad(w, -a, t, -d, -a, t, d, a, t, d, a, t, -d, c, SHADE[0]);
        quad(w, -a, b, d, -a, b, -d, a, b, -d, a, b, d, c, SHADE[3]);
        quad(w, a, b, -d, -a, b, -d, -a, t, -d, a, t, -d, c, SHADE[1]);
        quad(w, -a, b, d, a, b, d, a, t, d, -a, t, d, c, SHADE[1]);
        quad(w, -a, b, -d, -a, b, d, -a, t, d, -a, t, -d, c, SHADE[2]);
        quad(w, a, b, d, a, b, -d, a, t, -d, a, t, d, c, SHADE[2]);
    }

    private static void quad(WorldRenderer w, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, int c, float k) {
        int r = (int) ((c >> 16 & 255) * k), g = (int) ((c >> 8 & 255) * k), b = (int) ((c & 255) * k);
        w.pos(x0, y0, z0).color(r, g, b, 255).endVertex();
        w.pos(x1, y1, z1).color(r, g, b, 255).endVertex();
        w.pos(x2, y2, z2).color(r, g, b, 255).endVertex();
        w.pos(x3, y3, z3).color(r, g, b, 255).endVertex();
    }
}
