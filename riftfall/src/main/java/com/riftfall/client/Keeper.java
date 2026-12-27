package com.riftfall.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.BlockPos;

import org.lwjgl.opengl.GL11;

import java.util.Collection;
import java.util.List;

/** The Tallyman, who keeps the counting room: an old coat, a stack of weights for a head, and tally sticks for fingers. */
final class Keeper {
    static final String[] SHEETS = {"cloth", "leather", "metal_plain", "metal_hoop", "deal", "page"};
    private static final int CLOTH = 0, HIDE = 1, BRONZE = 2, HOOP = 3, STICK = 4, PAGE = 5;
    private static WorldRenderer out;
    private static final TextureAtlasSprite[] SPRITES = new TextureAtlasSprite[SHEETS.length];
    private static int light;
    private static float yaw;

    private Keeper() {}

    static void draw(Minecraft mc, Collection<Scenery.Patch> near, double cx, double cy, double cz, float t) {
        for (Scenery.Patch p : near) {
            List<BlockPos> k = p.of(Scenery.Mark.KEEPER);
            for (int i = 0; i < k.size(); i++) draw(mc, k.get(i), cx, cy, cz, t);
        }
    }

    private static void draw(Minecraft mc, BlockPos p, double cx, double cy, double cz, float t) {
        double dx = mc.thePlayer.posX - p.getX() - .5, dz = mc.thePlayer.posZ - p.getZ() - .5;
        float want = (float) Math.toDegrees(Math.atan2(-dx, -dz)), now = ClientState.now();
        // Turns to whoever is closest, but never in a hurry.
        float off = want - yaw;
        while (off > 180) off -= 360;
        while (off < -180) off += 360;
        yaw += off * .04f;
        for (int i = 0; i < SHEETS.length; i++) SPRITES[i] = mc.getTextureMapBlocks().getAtlasSprite("riftfall:blocks/" + SHEETS[i]);
        light = mc.theWorld.getCombinedLight(p.up(), 0);
        float breath = (float) Math.sin(now * .06), nod = (float) Math.sin(now * .023) * 5;
        GlStateManager.pushMatrix();
        GlStateManager.translate(p.getX() + .5 - cx, p.getY() - cy, p.getZ() + .5 - cz);
        GlStateManager.rotate(yaw, 0f, 1f, 0f);
        GlStateManager.scale(1 / 16f, 1 / 16f, 1 / 16f);
        open();
        // The coat, wide at the hem, with nobody's feet under it.
        box(-6, 1, -4, 12, 9, 8, CLOTH, .82f);
        box(-5, 10, -3.5, 10, 9, 7, CLOTH, .94f);
        box(-7, 18 + breath * .3, -3.5, 14, 6, 7, CLOTH, 1);
        box(-1.2, 3, -4.3, 2.4, 20, .6, HIDE, 1);
        box(-4, 23 + breath * .3, -4, 8, 2, 8, HIDE, 1);
        for (int i = 0; i < 4; i++) box(1.6, 7 + i * 4, -4.5, 1, 1, .6, BRONZE, 1);
        // A strip of paper out of the pocket, down to the floor.
        box(3, 1, -4.4, 2.4, 9, .3, PAGE, 1);
        close();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 25 + breath * .3, 0);
        GlStateManager.rotate(nod, 1f, 0f, 0f);
        GlStateManager.rotate(nod * .7f, 0f, 0f, 1f);
        open();
        box(-3.6, 0, -3.6, 7.2, 3.4, 7.2, BRONZE, .9f);
        box(-3.9, 3.4, -3.9, 7.8, .8, 7.8, HOOP, 1);
        box(-2.9, 4.2, -2.9, 5.8, 2.8, 5.8, BRONZE, 1);
        box(-2.1, 7, -2.1, 4.2, 2.2, 4.2, BRONZE, 1);
        box(-.8, 9.2, -.8, 1.6, 1.6, 1.6, HOOP, 1);
        // Two holes that let the light through where eyes would be.
        light = 15 << 20 | 15 << 4;
        box(-2, 5.2, -3.1, 1, .9, .3, PAGE, 1);
        box(1, 5.2, -3.1, 1, .9, .3, PAGE, 1);
        light = mc.theWorld.getCombinedLight(p.up(), 0);
        close();
        GlStateManager.popMatrix();
        for (int s = -1; s <= 1; s += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(7.4 * s, 23 + breath * .3, 0);
            GlStateManager.rotate(-38 + (float) Math.sin(now * .05 + s) * 4, 1f, 0f, 0f);
            GlStateManager.rotate(-8f * s, 0f, 0f, 1f);
            open();
            box(-1.8, -10, -2, 3.6, 10.5, 4, CLOTH, .9f);
            box(-2, -11, -2.2, 4, 1.4, 4.4, HIDE, 1);
            // Counting, always.
            for (int f = 0; f < 5; f++) {
                double tap = f == (int) (now / 9 + s) % 5 ? 1.2 : 0;
                box(-1.9 + f * .85, -16 + (f == 0 || f == 4 ? 1.4 : 0) + tap, -.4 + f % 2 * .3, .5, 5.4, .5, STICK, 1);
            }
            close();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void open() {
        out = Tessellator.getInstance().getWorldRenderer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
    }

    private static void close() {
        Tessellator.getInstance().draw();
        out = null;
    }

    private static final int[][] FACES = {{0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0}, {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1}, {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0}, {1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1}, {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0}, {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1}};
    private static final float[] SHADE = {.8f, .8f, .65f, .65f, 1f, .5f};

    private static void box(double x, double y, double z, double dx, double dy, double dz, int sheet, float tone) {
        TextureAtlasSprite s = SPRITES[sheet];
        double k = sheet == BRONZE || sheet == HOOP ? .5 : 1;
        for (int f = 0; f < 6; f++) {
            int c = (int) (255 * SHADE[f] * tone);
            for (int i = 0; i < 4; i++) {
                int a = FACES[f][i * 3], b = FACES[f][i * 3 + 1], d = FACES[f][i * 3 + 2];
                double u = f < 2 || f > 3 ? a * dx : d * dz, v = f < 4 ? (1 - b) * dy : d * dz;
                out.pos(x + a * dx, y + b * dy, z + d * dz).color(c, c, c, 255).tex(s.getInterpolatedU(Math.min(16, u * k)), s.getInterpolatedV(Math.min(16, v * k)))
                        .lightmap(light >> 16 & 65535, light & 65535).endVertex();
            }
        }
    }
}
