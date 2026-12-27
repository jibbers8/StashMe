package com.riftfall.client.stage;

import com.riftfall.client.Draw;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** A small lit scene behind a menu: its own camera, up to eight lamps and a little fog. */
public final class Stage {
    private static final FloatBuffer BUFFER = BufferUtils.createFloatBuffer(16);
    private static float camX, camY, camZ, yaw, pitch, halfW, halfH, shiftX, shiftY;

    private Stage() {}

    private static FloatBuffer floats(float a, float b, float c, float d) {
        BUFFER.clear();
        BUFFER.put(a).put(b).put(c).put(d).flip();
        return BUFFER;
    }

    /**
     * w and h are half the width and height of the picture at a distance of one. The shift slides the picture over the
     * window, in halves of it, without tilting anything.
     */
    static void open(float w, float h, float sx, float sy, int fog, float density) {
        halfW = w;
        halfH = h;
        shiftX = sx;
        shiftY = sy;
        GlStateManager.clearDepth(1);
        GlStateManager.depthMask(true);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        float near = .1f;
        GL11.glFrustum((-1 - sx) * w * near, (1 - sx) * w * near, (-1 - sy) * h * near, (1 - sy) * h * near, near, 60);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.enableDepth();
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        GlStateManager.disableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, .1f);
        GlStateManager.enableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.color(1, 1, 1, 1);
        // The lightmap would tint everything by wherever the player happens to be standing.
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glEnable(GL11.GL_NORMALIZE);
        GlStateManager.enableFog();
        GlStateManager.setFog(GL11.GL_EXP2);
        GlStateManager.setFogDensity(density);
        GL11.glFog(GL11.GL_FOG_COLOR, floats((fog >> 16 & 255) / 255f, (fog >> 8 & 255) / 255f, (fog & 255) / 255f, 1));
        lit(true);
        bind();
    }

    static void bind() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(Tile.SHEET);
    }

    static void look(float x, float y, float z, float yawDeg, float pitchDeg) {
        camX = x;
        camY = y;
        camZ = z;
        yaw = yawDeg;
        pitch = pitchDeg;
        GlStateManager.rotate(pitchDeg, 1, 0, 0);
        GlStateManager.rotate(yawDeg, 0, 1, 0);
        GlStateManager.translate(-x, -y, -z);
    }

    static void lit(boolean on) {
        if (on) {
            GlStateManager.enableLighting();
            GlStateManager.enableColorMaterial();
            GlStateManager.colorMaterial(GL11.GL_FRONT_AND_BACK, GL11.GL_AMBIENT_AND_DIFFUSE);
        } else {
            GlStateManager.disableLighting();
        }
    }

    private static boolean world;
    private static float skyX, skyY;

    /** Whether what is drawn next stands in a room of the game's own, lit by it, and not in one of these. */
    static void inWorld(boolean yes) {
        world = yes;
    }

    /** Between these two, things are drawn at full light. */
    static void shining(boolean on) {
        if (!world) {
            lit(!on);
            return;
        }
        if (on) {
            skyX = OpenGlHelper.lastBrightnessX;
            skyY = OpenGlHelper.lastBrightnessY;
            GlStateManager.disableLighting();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        } else {
            GlStateManager.enableLighting();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, skyX, skyY);
        }
    }

    static void ambient(float r, float g, float b) {
        GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, floats(r, g, b, 1));
    }

    /** A lamp at a point, a quarter as bright at `reach` as beside it. Call after the camera is set. */
    static void lamp(int i, float x, float y, float z, int rgb, float power, float reach) {
        int l = GL11.GL_LIGHT0 + i;
        GlStateManager.enableLight(i);
        GL11.glLight(l, GL11.GL_POSITION, floats(x, y, z, 1));
        GL11.glLight(l, GL11.GL_DIFFUSE, floats((rgb >> 16 & 255) / 255f * power, (rgb >> 8 & 255) / 255f * power, (rgb & 255) / 255f * power, 1));
        GL11.glLight(l, GL11.GL_AMBIENT, floats(0, 0, 0, 1));
        GL11.glLight(l, GL11.GL_SPECULAR, floats(0, 0, 0, 1));
        GL11.glLightf(l, GL11.GL_CONSTANT_ATTENUATION, 1);
        GL11.glLightf(l, GL11.GL_LINEAR_ATTENUATION, 0);
        GL11.glLightf(l, GL11.GL_QUADRATIC_ATTENUATION, 3 / (reach * reach));
    }

    static void close() {
        for (int i = 0; i < 8; i++) {
            GL11.glLightf(GL11.GL_LIGHT0 + i, GL11.GL_QUADRATIC_ATTENUATION, 0);
            GlStateManager.disableLight(i);
        }
        GlStateManager.disableLighting();
        GlStateManager.disableColorMaterial();
        GlStateManager.disableFog();
        GL11.glDisable(GL11.GL_NORMALIZE);
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.popMatrix();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        // Display lists set colours behind the state manager's back.
        GlStateManager.resetColor();
        Draw.begin();
    }

    // ---- light you can see

    /** The pulse that goes through the whole city about every five seconds: 0 to 1, up fast and down slowly. */
    static float beat(float time) {
        return beat(time, 0);
    }

    /** The same, a while after. */
    static float beat(float time, float late) {
        float t = (((time - late) % 96) + 96) % 96;
        return t < 7 ? t / 7 : (float) Math.exp((7 - t) / 14);
    }

    /** Between these two, sprites add light to what is behind them and hide nothing. */
    static void glowing(boolean on) {
        if (on) {
            lit(false);
            GlStateManager.disableFog();
            GlStateManager.enableBlend();
            GlStateManager.disableAlpha();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GlStateManager.depthMask(false);
        } else {
            GlStateManager.depthMask(true);
            GlStateManager.disableBlend();
            GlStateManager.enableAlpha();
            GlStateManager.enableFog();
            GlStateManager.resetColor();
            GlStateManager.color(1, 1, 1, 1);
            lit(true);
        }
    }

    private static void sprite(Tile t, float u, float v, float uw, float vh, float x0, float y0, float x1, float y1, int rgb, float alpha) {
        Tessellator te = Tessellator.getInstance();
        WorldRenderer w = te.getWorldRenderer();
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, a = (int) (255 * Draw.clamp(alpha, 0, 1));
        float s = Tile.SHEET_SIZE, ua = (t.u() + u + .05f) / s, ub = (t.u() + u + uw - .05f) / s, va = (t.v() + v + .05f) / s, vb = (t.v() + v + vh - .05f) / s;
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        w.pos(x0, y1, 0).tex(ua, va).color(r, g, b, a).endVertex();
        w.pos(x1, y1, 0).tex(ub, va).color(r, g, b, a).endVertex();
        w.pos(x1, y0, 0).tex(ub, vb).color(r, g, b, a).endVertex();
        w.pos(x0, y0, 0).tex(ua, vb).color(r, g, b, a).endVertex();
        te.draw();
    }

    /** A soft round light facing the camera. */
    static void glow(float x, float y, float z, float radius, int rgb, float alpha) {
        if (alpha <= .004f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.rotate(-pitch, 1, 0, 0);
        sprite(Tile.SOFT_GLOW, 0, 0, 32, 32, -radius, -radius, radius, radius, rgb, alpha);
        GlStateManager.popMatrix();
    }

    /** Any tile, facing the camera, w by h and turned by deg. */
    static void sprite(Tile t, float x, float y, float z, float w, float h, float deg, int rgb, float alpha) {
        if (alpha <= .004f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.rotate(-pitch, 1, 0, 0);
        GlStateManager.rotate(deg, 0, 0, 1);
        sprite(t, 0, 0, t.size, t.size, -w / 2, -h / 2, w / 2, h / 2, rgb, alpha);
        GlStateManager.popMatrix();
    }

    /** One hard square of light: a mote, a spark, a bee a long way off. */
    static void mote(float x, float y, float z, float size, int rgb, float alpha) {
        if (alpha <= .004f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.rotate(-pitch, 1, 0, 0);
        sprite(Tile.WHITE, 8, 8, 2, 2, -size / 2, -size / 2, size / 2, size / 2, rgb, alpha);
        GlStateManager.popMatrix();
    }

    /** A beam falling from (x, y, z), turned about its own length by nothing: it faces the camera sideways and leans by deg. */
    static void shaft(float x, float y, float z, float width, float length, float deg, int rgb, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.rotate(deg, 0, 0, 1);
        sprite(Tile.BEAM, 0, 0, 32, 32, -width / 2, -length, width / 2, 0, rgb, alpha);
        GlStateManager.popMatrix();
    }

    // ---- where things land in the window

    /** Horizontal place of a point, 0 at the left of the window and 1 at the right. */
    static float screenX(float x, float y, float z) {
        return project(x, y, z, true);
    }

    /** Vertical place of a point, 0 at the top and 1 at the bottom. */
    static float screenY(float x, float y, float z) {
        return project(x, y, z, false);
    }

    private static float project(float x, float y, float z, boolean across) {
        double a = Math.toRadians(yaw), b = Math.toRadians(pitch);
        double dx = x - camX, dy = y - camY, dz = z - camZ;
        double rx = dx * Math.cos(a) + dz * Math.sin(a), rz = -dx * Math.sin(a) + dz * Math.cos(a);
        double ry = dy * Math.cos(b) - rz * Math.sin(b), rd = dy * Math.sin(b) + rz * Math.cos(b);
        double d = Math.max(.05, -rd);
        return (float) (across ? (rx / d / halfW + shiftX + 1) / 2 : (1 - ry / d / halfH - shiftY) / 2);
    }
}
