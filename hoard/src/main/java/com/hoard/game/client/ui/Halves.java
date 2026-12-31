package com.hoard.game.client.ui;

import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Eyes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

/** The same place seen both ways at once, Rich on the left and Classic on the right, so that nobody has to choose from words. */
final class Halves {
    private static int texture, wide, high;

    private Halves() {
    }

    /** The picture has just been drawn the way it is set. Draws it the other way too, and keeps a half of each. */
    static void draw(Stage s) {
        Minecraft mc = Minecraft.getMinecraft();
        int w = mc.displayWidth, h = mc.displayHeight, half = w / 2;
        boolean rich = s.rich;
        if (texture == 0 || wide != half || high != h) {
            if (texture != 0) GL11.glDeleteTextures(texture);
            texture = GL11.glGenTextures();
            wide = half;
            high = h;
            GlStateManager.bindTexture(texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, half, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        }
        GlStateManager.bindTexture(texture);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, rich ? 0 : w - half, 0, half, h);
        s.rich = !rich;
        try {
            Eyes.look(s);
        } finally {
            s.rich = rich;
        }
        // Over the half that is the wrong way round goes the one that was kept.
        lay(texture, rich ? 0 : w - half, half, h);
    }

    /** A texture as it is, on a part of the window: from x on, so wide and so high, in real pixels. */
    static void lay(int texture, int x, int wide, int high) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0, mc.displayWidth, 0, mc.displayHeight, -1, 1);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.disableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GlStateManager.enableTexture2D();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GlStateManager.bindTexture(texture);
        GlStateManager.color(1, 1, 1, 1);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer r = t.getWorldRenderer();
        r.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        r.pos(x, 0, 0).tex(0, 0).endVertex();
        r.pos(x + wide, 0, 0).tex(1, 0).endVertex();
        r.pos(x + wide, high, 0).tex(1, 1).endVertex();
        r.pos(x, high, 0).tex(0, 1).endVertex();
        t.draw();
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.popMatrix();
    }
}
