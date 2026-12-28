package com.riftfall.client.stage;

import com.riftfall.Riftfall;
import com.riftfall.client.weapon.Weapons;
import com.riftfall.core.PlayerClass;
import com.riftfall.core.WeaponType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** The six and what they carry, off duty: the same people as in the Trade Hall, standing in a room of the game's own and lit by it. */
public final class Break {
    private static final Figure[] ALL = new Figure[PlayerClass.values().length];
    private static final float[] LAST = new float[ALL.length];
    private static final ItemStack[] TOOLS = new ItemStack[WeaponType.values().length];
    private static final FloatBuffer COLOR = BufferUtils.createFloatBuffer(4);

    private Break() {}

    /** Who has got the armchair. */
    public static boolean sits(int trade) {
        return trade == PlayerClass.SHADE.ordinal();
    }

    private static void open(double x, double y, double z, float block, float sky) {
        Minecraft.getMinecraft().entityRenderer.enableLightmap();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(0, block * 15 * 16 - 8), Math.max(0, sky * 15 * 16 - 8));
        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.translate(x, y, z);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.disableCull();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.enableRescaleNormal();
        GL11.glEnable(GL11.GL_NORMALIZE);
    }

    private static void close() {
        GL11.glDisable(GL11.GL_NORMALIZE);
        GlStateManager.disableRescaleNormal();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.resetColor();
        GlStateManager.color(1, 1, 1, 1);
    }

    /** @param busy whether they are at whatever they do, rather than between goes at it */
    public static void draw(int trade, double x, double y, double z, float yaw, float now, boolean busy, float lookX, float lookY, float block, float sky) {
        Figure f = ALL[trade];
        if (f == null) f = ALL[trade] = new Figure(PlayerClass.values()[trade]);
        f.tick(Math.max(0, Math.min(5, now - LAST[trade])), busy);
        LAST[trade] = now;
        f.lookX = lookX;
        f.lookY = lookY;
        f.sit = sits(trade) ? 1 : 0;
        open(x, y, z, block, sky);
        Stage.bind();
        Stage.inWorld(true);
        f.draw(0, 0, 0, yaw, 1, now, false);
        Stage.inWorld(false);
        close();
    }

    /** On its hook, facing the room, or the shape of it in paint. */
    public static void tool(int weapon, double x, double y, double z, float yaw, boolean here, float lifted, float now, float block, float sky) {
        if (TOOLS[weapon] == null) TOOLS[weapon] = new ItemStack(Riftfall.WEAPONS.get(WeaponType.values()[weapon]));
        open(x, y, z, block, sky);
        GlStateManager.rotate(yaw, 0, 1, 0);
        GlStateManager.translate(0, 0, here ? .10f + lifted * .14f : -.055f);
        GlStateManager.rotate(LEAN[weapon] + (here ? lifted * (float) Math.sin(now * .12f) * 3 : 0), 0, 0, 1);
        if (!here) {
            GlStateManager.scale(1, 1, .001f);
            // Paint has one colour, whichever way the thing it goes round was facing.
            GlStateManager.disableTexture2D();
            GlStateManager.disableColorMaterial();
            GL11.glDisable(GL11.GL_LIGHT0);
            GL11.glDisable(GL11.GL_LIGHT1);
            paint(.62f, .60f, .46f);
        }
        GlStateManager.rotate(90, 0, 1, 0);
        Stage.inWorld(true);
        GlStateManager.translate(0, -.2f, 0);
        if (here) Weapons.draw(TOOLS[weapon], SIZE[weapon]);
        else Weapons.shape(TOOLS[weapon], SIZE[weapon]);
        Stage.inWorld(false);
        if (!here) {
            paint(.4f, .4f, .4f);
            GL11.glEnable(GL11.GL_LIGHT0);
            GL11.glEnable(GL11.GL_LIGHT1);
            GlStateManager.enableTexture2D();
        }
        close();
    }

    private static final float[] LEAN = {38, 32, 0, 24, -30, 34, -36, 30, -34, 34, -28}, SIZE = {.86f, .84f, .86f, 1.2f, 1, .96f, .86f, .76f, .84f, .96f, .82f};

    private static void paint(float r, float g, float b) {
        COLOR.clear();
        COLOR.put(r).put(g).put(b).put(1).flip();
        GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, COLOR);
    }
}
