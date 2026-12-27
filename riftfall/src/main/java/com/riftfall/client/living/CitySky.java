package com.riftfall.client.living;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.client.IRenderHandler;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** A flat white sort of day, in square clouds. There is not much of it to be seen through the holes in a roof. */
public final class CitySky extends IRenderHandler {
    private Program clouds;
    private boolean failed;

    @Override
    public void render(float partial, WorldClient world, Minecraft mc) {
        if (clouds == null && !failed) try {
            clouds = new Program("sky", "sky", false);
        } catch (java.io.IOException e) {
            com.riftfall.Riftfall.LOG.error("The sky goes without its clouds", e);
            failed = true;
        }
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        int before = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        if (clouds != null) {
            clouds.use();
            clouds.set("uTime", (world.getTotalWorldTime() % 720000L + partial) / 20);
        }
        GlStateManager.color(.62f, .69f, .67f, 1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        for (int s = -1; s <= 1; s += 2) for (int axis = 0; axis < 3; axis++) for (int i = 0; i < 4; i++) {
            double a = i == 0 || i == 3 ? -90 : 90, b = i < 2 ? -90 : 90;
            w.pos(axis == 0 ? s * 90 : a, axis == 1 ? s * 90 : axis == 0 ? a : b, axis == 2 ? s * 90 : b).endVertex();
        }
        t.draw();
        GL20.glUseProgram(before);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableFog();
    }
}
