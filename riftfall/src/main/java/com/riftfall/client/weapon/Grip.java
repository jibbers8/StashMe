package com.riftfall.client.weapon;

import com.riftfall.client.LayerCostume;
import com.riftfall.client.stage.Sleeve;
import com.riftfall.core.PlayerClass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EnumPlayerModelParts;

import org.lwjgl.opengl.GL11;

/**
 * The player's own arms on screen: a hand closed round the haft, turned the way the weapon is, and a forearm from there to a shoulder that is always
 * out of sight. Painted from the player's skin, with the costume of their class over it.
 */
final class Grip {
    /** A pixel of the skin, in blocks. */
    private static final float PX = .036f;
    private static WorldRenderer out;
    /** Where on the skin this arm begins, and how wide it is. */
    private static int u, v, wide;

    private Grip() {}

    /** At x, y, z, round a weapon held as o. other is the second hand on the same haft. */
    static void draw(AbstractClientPlayer p, Pose o, float x, float y, float z, boolean left, boolean other) {
        if (p.isInvisible()) return;
        float side = left ? -1 : 1, sx = other ? .1f * -side : .85f * side, dx = sx - x, dy = -1.05f - y, dz = (other ? -.5f : .1f) - z;
        float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        Minecraft.getMinecraft().getTextureManager().bindTexture(p.getLocationSkin());
        wide = p.getSkinType().equals("slim") ? 3 : 4;
        GL11.glEnable(GL11.GL_NORMALIZE);
        GlStateManager.disableCull();
        GlStateManager.enableAlpha();
        PlayerClass trade = LayerCostume.trade(p);
        for (int layer = 0; layer < 2; layer++) {
            // The skin's own jacket would come through the clothes.
            if (layer == 1 && trade != null) break;
            if (layer == 1 && !p.isWearing(left ? EnumPlayerModelParts.LEFT_SLEEVE : EnumPlayerModelParts.RIGHT_SLEEVE)) break;
            u = left ? layer == 0 ? 32 : 48 : 40;
            v = left ? 48 : layer == 0 ? 16 : 32;
            float g = layer * .5f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.pushMatrix();
            // Point +y at the shoulder.
            GlStateManager.rotate((float) Math.toDegrees(Math.atan2(dx, dz)), 0, 1, 0);
            GlStateManager.rotate((float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dy / d)))), 1, 0, 0);
            GlStateManager.scale(PX, PX, PX);
            begin();
            // The wrist and as much sleeve as there is on the skin, then the last row of that for as long as it takes. A costume has its own sleeve.
            if (trade != null) box(0, 7.5f, 0, 3.4f, 14, 3.4f, 28, 24);
            else {
                box(0, 5, 0, 3.4f + g, 9, 3.4f + g, 28, 20);
                box(0, (9.5f + d / PX) / 2, 0, 3.4f + g, d / PX - 9.5f, 3.4f + g, 21, 20);
            }
            Tessellator.getInstance().draw();
            if (trade != null) Sleeve.draw(trade, left, false);
            GlStateManager.popMatrix();
            o.rotate();
            GlStateManager.scale(PX, PX, PX);
            if (trade != null) Sleeve.draw(trade, left, true);
            Minecraft.getMinecraft().getTextureManager().bindTexture(p.getLocationSkin());
            begin();
            box(.5f * side, 0, .5f, 3.2f + g, 4.2f + g, 3.4f + g, 28, 32);
            for (int i = 0; i < 4; i++) box(-.1f * side, 1.65f - i * 1.1f, i == 0 || i == 3 ? -1.5f : -1.7f, 3.8f + g, 1 + g * .3f, 1.4f + g, 28 + i, 29 + i);
            box(-1.7f * side, 1.5f, .1f, 1.2f + g, 1.3f + g * .5f, 3.4f + g, 28, 30);
            Tessellator.getInstance().draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.enableCull();
        GL11.glDisable(GL11.GL_NORMALIZE);
    }

    private static void begin() {
        out = Tessellator.getInstance().getWorldRenderer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_NORMAL);
    }

    /** A box painted from rows r0 to r1 of the arm, top to bottom, all four sides of it. Rows count from the top of the skin's own arm box. */
    private static void box(float x, float y, float z, float w, float h, float d, int r0, int r1) {
        float a = w / 2, b = h / 2, c = d / 2, t = (v + (r0 - 16)) / 64f, s = (v + (r1 - 16)) / 64f;
        float u0 = u / 64f, u1 = (u + 4) / 64f, u2 = (u + 4 + wide) / 64f, u3 = (u + 8 + wide) / 64f, u4 = (u + 8 + 2 * wide) / 64f;
        side(x - a, y, z - c, x - a, z + c, b, -1, 0, u0, u1, t, s);
        side(x - a, y, z + c, x + a, z + c, b, 0, 1, u1, u2, t, s);
        side(x + a, y, z + c, x + a, z - c, b, 1, 0, u2, u3, t, s);
        side(x + a, y, z - c, x - a, z - c, b, 0, -1, u3, u4, t, s);
        // Ends take the hand's own square.
        float p0 = (u + 4 + wide) / 64f, p1 = (u + 4 + 2 * wide) / 64f, q0 = v / 64f, q1 = (v + 4) / 64f;
        for (int k = -1; k <= 1; k += 2) {
            put(x - a, y + b * k, z - c, p0, q0, 0, k, 0);
            put(x + a, y + b * k, z - c, p1, q0, 0, k, 0);
            put(x + a, y + b * k, z + c, p1, q1, 0, k, 0);
            put(x - a, y + b * k, z + c, p0, q1, 0, k, 0);
        }
    }

    private static void side(float x0, float y, float z0, float x1, float z1, float half, int nx, int nz, float u0, float u1, float t, float s) {
        put(x0, y + half, z0, u0, s, nx, 0, nz);
        put(x1, y + half, z1, u1, s, nx, 0, nz);
        put(x1, y - half, z1, u1, t, nx, 0, nz);
        put(x0, y - half, z0, u0, t, nx, 0, nz);
    }

    private static void put(float x, float y, float z, float s, float t, int nx, int ny, int nz) {
        out.pos(x, y, z).tex(s, t).normal(nx, ny, nz).endVertex();
    }
}
