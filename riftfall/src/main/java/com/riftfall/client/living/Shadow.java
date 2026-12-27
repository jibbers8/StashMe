package com.riftfall.client.living;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;

/** What the sun can see: the city round the player drawn once more from up there, keeping only how far away everything is. */
final class Shadow {
    private static final int SIZE = 2048, BINDING = 0x8CA6;
    /** How far to each side of the player it reaches, and how far up and down the light. */
    private static final double SPAN = 32, DEEP = 70;
    private int frame = -1, map = -1, before;
    private boolean broken;
    /** From a place relative to the eye to one on the map. */
    final float[] to = new float[16];
    private final FloatBuffer clip = BufferUtils.createFloatBuffer(16);
    private final java.nio.IntBuffer port = BufferUtils.createIntBuffer(16);

    boolean on() {
        return !broken && map >= 0;
    }

    int map() {
        return map;
    }

    private void make() {
        if (!OpenGlHelper.framebufferSupported) {
            broken = true;
            return;
        }
        map = GL11.glGenTextures();
        GlStateManager.bindTexture(map);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL14.GL_COMPARE_R_TO_TEXTURE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_FUNC, GL11.GL_LEQUAL);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_DEPTH_TEXTURE_MODE, GL11.GL_LUMINANCE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL14.GL_DEPTH_COMPONENT24, SIZE, SIZE, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_UNSIGNED_INT, (ByteBuffer) null);
        GlStateManager.bindTexture(0);
        frame = OpenGlHelper.glGenFramebuffers();
        int was = GL11.glGetInteger(BINDING);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, frame);
        OpenGlHelper.glFramebufferTexture2D(OpenGlHelper.GL_FRAMEBUFFER, OpenGlHelper.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, map, 0);
        GL11.glDrawBuffer(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        int state = OpenGlHelper.glCheckFramebufferStatus(OpenGlHelper.GL_FRAMEBUFFER);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, was);
        if (state != OpenGlHelper.GL_FRAMEBUFFER_COMPLETE) {
            com.riftfall.Riftfall.LOG.warn("No shadow map on this machine: {}", state);
            broken = true;
        }
    }

    /** From here until {@link #end}, everything goes on the map. */
    boolean begin(float[] sun, double ex, double ey, double ez) {
        if (map < 0 && !broken) make();
        if (broken) return false;
        double l = Math.hypot(sun[0], sun[2]), rx = sun[2] / l, rz = -sun[0] / l;
        double ux = sun[1] * rz, uy = sun[2] * rx - sun[0] * rz, uz = -sun[1] * rx, texel = SPAN * 2 / SIZE;
        if (uy < 0) {
            ux = -ux;
            uy = -uy;
            uz = -uz;
        }
        // Moves in whole texels, or every edge would crawl as the player walks.
        double a = ex * rx + ez * rz, b = ex * ux + ey * uy + ez * uz, sa = a - Math.floor(a / texel) * texel, sb = b - Math.floor(b / texel) * texel;
        double[][] rows = {{rx / SPAN, 0, rz / SPAN, sa / SPAN}, {ux / SPAN, uy / SPAN, uz / SPAN, sb / SPAN}, {-sun[0] / DEEP, -sun[1] / DEEP, -sun[2] / DEEP, 0}};
        clip.clear();
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 3; r++) {
                clip.put((float) rows[r][c]);
                to[c * 4 + r] = (float) (rows[r][c] * .5 + (c == 3 ? .5 : 0));
            }
            clip.put(c == 3 ? 1 : 0);
            to[c * 4 + 3] = c == 3 ? 1 : 0;
        }
        clip.flip();
        before = GL11.glGetInteger(BINDING);
        port.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, port);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, frame);
        GL11.glViewport(0, 0, SIZE, SIZE);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadMatrix(clip);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(2.2f, 5);
        return true;
    }

    void end() {
        GL11.glPolygonOffset(0, 0);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, before);
        GL11.glViewport(port.get(0), port.get(1), port.get(2), port.get(3));
    }
}
