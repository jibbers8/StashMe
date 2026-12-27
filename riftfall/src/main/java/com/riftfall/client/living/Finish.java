package com.riftfall.client.living;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

/** The last pass over the picture, before the hand and the bars are drawn: light that spills, light that slants, and corners that are dark. */
final class Finish {
    private static final int BINDING = 0x8CA6, UNIT = 33984;
    private Program bright, blur, contact, finish;
    private int wide, tall, picture = -1, depth = -1;
    private final int[] frames = new int[6], sheets = new int[6];
    private static final int[] PART = {4, 4, 16, 16, 2, 2};
    private boolean broken;
    private final FloatBuffer view = BufferUtils.createFloatBuffer(16), lens = BufferUtils.createFloatBuffer(16);

    private static int sheet(int w, int h, boolean deep) {
        int t = GL11.glGenTextures();
        GlStateManager.bindTexture(t);
        int f = deep ? GL11.GL_NEAREST : GL11.GL_LINEAR;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, f);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, f);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        if (deep) GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_DEPTH_TEXTURE_MODE, GL11.GL_LUMINANCE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, deep ? GL14.GL_DEPTH_COMPONENT24 : GL11.GL_RGBA8, w, h, 0, deep ? GL11.GL_DEPTH_COMPONENT : GL11.GL_RGBA, deep ? GL11.GL_UNSIGNED_INT : GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        return t;
    }

    private boolean ready(int w, int h) throws IOException {
        if (broken || !OpenGlHelper.framebufferSupported) return false;
        if (bright == null) {
            bright = new Program("screen", "bright", false);
            blur = new Program("screen", "blur", false);
            contact = new Program("screen", "contact", false);
            finish = new Program("screen", "finish", false);
        }
        if (w == wide && h == tall) return true;
        if (picture >= 0) {
            GlStateManager.deleteTexture(picture);
            GlStateManager.deleteTexture(depth);
            for (int i = 0; i < 6; i++) {
                GlStateManager.deleteTexture(sheets[i]);
                OpenGlHelper.glDeleteFramebuffers(frames[i]);
            }
        }
        wide = w;
        tall = h;
        picture = sheet(w, h, false);
        depth = sheet(w, h, true);
        int was = GL11.glGetInteger(BINDING);
        for (int i = 0; i < 6; i++) {
            sheets[i] = sheet(Math.max(1, w / PART[i]), Math.max(1, h / PART[i]), false);
            frames[i] = OpenGlHelper.glGenFramebuffers();
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, frames[i]);
            OpenGlHelper.glFramebufferTexture2D(OpenGlHelper.GL_FRAMEBUFFER, OpenGlHelper.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, sheets[i], 0);
            if (OpenGlHelper.glCheckFramebufferStatus(OpenGlHelper.GL_FRAMEBUFFER) != OpenGlHelper.GL_FRAMEBUFFER_COMPLETE) broken = true;
        }
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, was);
        return !broken;
    }

    private static void bind(int unit, int t) {
        GlStateManager.setActiveTexture(UNIT + unit);
        GlStateManager.bindTexture(t);
    }

    private static void quad() {
        GL11.glBegin(GL11.GL_TRIANGLES);
        GL11.glVertex2f(-1, -1);
        GL11.glVertex2f(3, -1);
        GL11.glVertex2f(-1, 3);
        GL11.glEnd();
    }

    private void into(int i) {
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, frames[i]);
        GL11.glViewport(0, 0, Math.max(1, wide / PART[i]), Math.max(1, tall / PART[i]));
    }

    private void soften(int a, int b) {
        blur.use();
        blur.set("uFrom", 0);
        for (int k = 0; k < 2; k++) {
            into(k == 0 ? b : a);
            bind(0, sheets[k == 0 ? a : b]);
            blur.set2("uTexel", k == 0 ? (double) PART[a] / wide : 0, k == 0 ? 0 : (double) PART[a] / tall);
            quad();
        }
    }

    void draw(Theme t) {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (!ready(mc.displayWidth, mc.displayHeight)) return;
        } catch (IOException x) {
            com.riftfall.Riftfall.LOG.warn("The picture goes without its last pass", x);
            broken = true;
            return;
        }
        int frame = GL11.glGetInteger(BINDING), program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        view.clear();
        lens.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, view);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, lens);
        // Where on the screen the sun is, if it is in front at all.
        float[] s = t.sunWay;
        float vx = view.get(0) * s[0] + view.get(4) * s[1] + view.get(8) * s[2], vy = view.get(1) * s[0] + view.get(5) * s[1] + view.get(9) * s[2], vz = view.get(2) * s[0] + view.get(6) * s[1] + view.get(10) * s[2];
        float rays = Math.max(0, Math.min(1, (-vz - .15f) * 1.8f)), sx = .5f, sy = .5f;
        if (rays > 0) {
            sx = .5f - lens.get(0) * vx / vz * .5f;
            sy = .5f - lens.get(5) * vy / vz * .5f;
        }
        float a = lens.get(10), b = lens.get(14), near = b / (a - 1), far = b / (a + 1);

        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.disableFog();
        bind(0, picture);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, wide, tall);
        bind(0, depth);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, wide, tall);

        contact.use();
        contact.set("uDepth", 0);
        contact.set2("uTexel", 1. / wide, 1. / tall);
        contact.set2("uSunAt", sx, sy);
        contact.set("uNear", near);
        contact.set("uFar", far);
        contact.set("uRays", rays);
        contact.set("uTall", lens.get(5) * .5f);
        into(4);
        quad();
        soften(4, 5);

        bright.use();
        bright.set("uFrom", 0);
        bright.set2("uTexel", 1. / wide, 1. / tall);
        bind(0, picture);
        into(0);
        quad();
        soften(0, 1);
        bright.use();
        bright.set2("uTexel", 2. / wide, 2. / tall);
        into(2);
        blur.use();
        blur.set2("uTexel", 1.5 / wide, 1.5 / tall);
        bind(0, sheets[0]);
        quad();
        soften(2, 3);
        soften(2, 3);

        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, frame);
        GL11.glViewport(0, 0, wide, tall);
        finish.use();
        finish.set("uFrom", 0);
        finish.set("uSmall", 2);
        finish.set("uWide", 3);
        finish.set("uContact", 4);
        finish.set("uBeam", t.sun[0] * .025, t.sun[1] * .025, t.sun[2] * .025);
        bind(2, sheets[0]);
        bind(3, sheets[2]);
        bind(4, sheets[4]);
        bind(0, picture);
        quad();
        GL20.glUseProgram(program);
        for (int i = 4; i >= 2; i--) bind(i, 0);
        bind(0, 0);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.color(1, 1, 1, 1);
    }
}
