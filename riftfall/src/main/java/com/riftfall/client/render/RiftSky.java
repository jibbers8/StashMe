package com.riftfall.client.render;

import com.riftfall.Riftfall;
import com.riftfall.client.ClientState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IRenderHandler;

import java.util.Random;

import org.lwjgl.opengl.GL11;

/** The nothing the belfry hangs over: a textured box like the End's, with cold stars and slow bronze dust in front. */
public class RiftSky extends IRenderHandler {
    private static final ResourceLocation TEXTURE = new ResourceLocation(Riftfall.ID, "textures/environment/rift_sky.png");
    private int box = -1, stars, dust;
    private final IRenderHandler city = new com.riftfall.client.living.CitySky();

    @Override
    public void render(float partial, WorldClient world, Minecraft mc) {
        if (com.riftfall.client.living.Living.here()) {
            city.render(partial, world, mc);
            return;
        }
        // Only the belfry is out in the open. Under a roof, a chunk still loading should be dark, not full of stars.
        if (ClientState.state == null || ClientState.state.act != 2) return;
        if (box < 0) {
            box = compileBox();
            stars = compileStars(71L, 600, .08, .24, 0xC4D4D6);
            dust = compileStars(1312L, 70, .25, .6, 0x8A6236);
        }
        float t = world.getTotalWorldTime() % 720000L + partial;
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.depthMask(false);

        mc.getTextureManager().bindTexture(TEXTURE);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.callList(box);

        GlStateManager.disableTexture2D();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.pushMatrix();
        GlStateManager.rotate(25f, 1f, 0f, 0f);
        GlStateManager.rotate(t * .012f, 0f, 1f, 0f);
        GlStateManager.callList(stars);
        GlStateManager.rotate(t * .02f, .3f, 1f, 0f);
        GlStateManager.callList(dust);
        GlStateManager.popMatrix();

        // The lists set vertex colours behind the state manager's back.
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableFog();
    }

    private static int compileBox() {
        int list = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(list, GL11.GL_COMPILE);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        double d = 100, u = 4;
        // Per face: the two axes it spans, then its direction.
        double[][] faces = {{1, 0, 0, 0, 0, 1, 0, -1, 0}, {1, 0, 0, 0, 0, 1, 0, 1, 0}, {1, 0, 0, 0, 1, 0, 0, 0, -1}, {1, 0, 0, 0, 1, 0, 0, 0, 1},
                {0, 0, 1, 0, 1, 0, -1, 0, 0}, {0, 0, 1, 0, 1, 0, 1, 0, 0}};
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        for (double[] f : faces)
            for (int i = 0; i < 4; i++) {
                int a = i == 1 || i == 2 ? 1 : -1, b = i >= 2 ? 1 : -1;
                w.pos((f[0] * a + f[3] * b + f[6]) * d, (f[1] * a + f[4] * b + f[7]) * d, (f[2] * a + f[5] * b + f[8]) * d)
                        .tex(a > 0 ? u : 0, b > 0 ? u : 0).endVertex();
            }
        t.draw();
        GL11.glEndList();
        return list;
    }

    private static int compileStars(long seed, int count, double min, double max, int rgb) {
        Random r = new Random(seed);
        int list = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(list, GL11.GL_COMPILE);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < count; i++) {
            double y = r.nextDouble() * 2 - 1, yaw = r.nextDouble() * Math.PI * 2, flat = Math.sqrt(1 - y * y);
            double x = Math.cos(yaw) * flat, z = Math.sin(yaw) * flat;
            // Two directions perpendicular to the view: along the horizon, and up the sphere.
            double ax = -Math.sin(yaw), az = Math.cos(yaw), bx = -y * Math.cos(yaw), bz = -y * Math.sin(yaw);
            double spin = r.nextDouble() * Math.PI, s = min + r.nextDouble() * (max - min), c0 = Math.cos(spin) * s, s0 = Math.sin(spin) * s;
            int alpha = 70 + r.nextInt(150);
            for (int k = 0; k < 4; k++) {
                double p = k == 0 ? c0 : k == 1 ? -s0 : k == 2 ? -c0 : s0, q = k == 0 ? s0 : k == 1 ? c0 : k == 2 ? -s0 : -c0;
                w.pos(x * 90 + ax * p + bx * q, y * 90 + flat * q, z * 90 + az * p + bz * q)
                        .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha).endVertex();
            }
        }
        t.draw();
        GL11.glEndList();
        return list;
    }
}
