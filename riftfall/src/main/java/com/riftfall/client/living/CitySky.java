package com.riftfall.client.living;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.client.IRenderHandler;

import java.util.Random;

import org.lwjgl.opengl.GL11;

import static com.riftfall.client.living.Geo.*;

/** Evening over the rest of the city: the sun, some high cloud, and towers going off into the haze in every direction. */
public final class CitySky extends IRenderHandler {
    private int dome = -1, disc;
    private Program clouds;
    private Buffer towers;

    private static final float[][] BANDS = {
            // height, red, green, blue: from straight down, through the horizon, to straight up
            {-1, .62f, .45f, .36f}, {-.25f, .84f, .62f, .44f}, {-.02f, .90f, .62f, .38f}, {.05f, .94f, .64f, .38f}, {.16f, .80f, .56f, .44f}, {.34f, .46f, .50f, .56f}, {.62f, .22f, .37f, .52f}, {1, .11f, .24f, .40f}};

    @Override
    public void render(float partial, WorldClient world, Minecraft mc) {
        Theme t = Living.INSTANCE.theme();
        if (dome < 0) {
            dome = dome(t.sunWay);
            disc = disc(t.sunWay);
            try {
                clouds = new Program("sky", "sky", false);
            } catch (java.io.IOException e) {
                com.riftfall.Riftfall.LOG.error("The sky goes without its clouds", e);
            }
        }
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        int before = GL11.glGetInteger(org.lwjgl.opengl.GL20.GL_CURRENT_PROGRAM);
        if (clouds != null) {
            clouds.use();
            clouds.set("uSunDir", t.sunWay);
            clouds.set("uTime", (world.getTotalWorldTime() % 720000L + partial) / 20);
        }
        GlStateManager.callList(dome);
        org.lwjgl.opengl.GL20.glUseProgram(before);
        GlStateManager.callList(disc);
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();

        GlStateManager.depthMask(true);
        if (towers == null) towers = towers();
        double eye = mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * partial - 64;
        Living.INSTANCE.sky(t, towers, 0, 3 + eye * .12, world.getTotalWorldTime() % 720000L + partial, new float[]{.0085f, -14, .05f});
        // The room in front of them starts with a clean slate.
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);

        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableFog();
        GlStateManager.depthMask(true);
    }

    private static float[] band(double y) {
        for (int i = 1; i < BANDS.length; i++) if (y <= BANDS[i][0]) {
            float[] a = BANDS[i - 1], b = BANDS[i];
            float k = (float) ((y - a[0]) / (b[0] - a[0]));
            return new float[]{a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k};
        }
        return new float[]{.2f, .38f, .54f};
    }

    private static int dome(float[] sun) {
        int list = GLAllocation.generateDisplayLists(1), rows = 64, sides = 96;
        GL11.glNewList(list, GL11.GL_COMPILE);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < rows; i++)
            for (int s = 0; s < sides; s++)
                for (int k = 0; k < 4; k++) {
                    double up = Math.PI * ((i + (k == 1 || k == 2 ? 1 : 0)) / (double) rows - .5), a = Math.PI * 2 * (s + (k > 1 ? 1 : 0)) / sides;
                    double y = Math.sin(up), x = Math.cos(up) * Math.cos(a), z = Math.cos(up) * Math.sin(a);
                    float[] c = band(y);
                    double near = Math.max(0, x * sun[0] + y * sun[1] + z * sun[2]);
                    double glow = Math.pow(near, 5) * .10 + Math.pow(near, 40) * .30;
                    int[] rgb = new int[3];
                    double[] add = {1, .78, .46};
                    for (int j = 0; j < 3; j++) rgb[j] = (int) (255 * Math.min(1, c[j] + glow * add[j]));
                    w.pos(x * 100, y * 100, z * 100).color(rgb[0], rgb[1], rgb[2], 255).endVertex();
                }
        t.draw();
        GL11.glEndList();
        return list;
    }

    private static int disc(float[] sun) {
        int list = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(list, GL11.GL_COMPILE);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        // The sun itself, and the light round it.
        double[] a = {sun[2], 0, -sun[0]};
        double l = Math.sqrt(a[0] * a[0] + a[2] * a[2]);
        a[0] /= l;
        a[2] /= l;
        double[] b = {a[1] * sun[2] - a[2] * sun[1], a[2] * sun[0] - a[0] * sun[2], a[0] * sun[1] - a[1] * sun[0]};
        double[][] rings = {{0, 5.2, 255, 250, 225, 255, 255}, {5.2, 6.4, 255, 244, 205, 255, 120}, {6.4, 24, 255, 214, 140, 120, 0}};
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (double[] r : rings)
            for (int s = 0; s < 40; s++)
                for (int k = 0; k < 4; k++) {
                    double g = Math.PI * 2 * (s + (k > 1 ? 1 : 0)) / 40, d = k == 1 || k == 2 ? r[1] : r[0];
                    double p = Math.cos(g) * d, q = Math.sin(g) * d;
                    w.pos(sun[0] * 98 + a[0] * p + b[0] * q, sun[1] * 98 + a[1] * p + b[1] * q, sun[2] * 98 + a[2] * p + b[2] * q)
                            .color((int) r[2], (int) r[3], (int) r[4], (int) (k == 1 || k == 2 ? r[6] : r[5])).endVertex();
                }
        t.draw();
        GL11.glEndList();
        return list;
    }

    private static Buffer towers() {
        Geo g = new Geo();
        Random q = new Random(77);
        double[][] tops = new double[64][];
        for (int i = 0; i < 64; i++) {
            double a = i * 2.39996 + q.nextDouble() * .3, d = 58 + Math.pow(i / 64., .8) * 100, s = 1.3 + q.nextDouble() * 1.2;
            g.push();
            g.at().move(Math.cos(a) * d, -54, Math.sin(a) * d).y(q.nextDouble() * 6.3).scale(s);
            double h = (46 + q.nextDouble() * 26 + d * .14) / s;
            if (i % 4 == 3) tree(g, q, h * .84);
            else tower(g, q, h, i % 3);
            g.pop();
            tops[i] = new double[]{Math.cos(a) * d, -54 + h * s * (.45 + q.nextDouble() * .25), Math.sin(a) * d};
        }
        // Ways across, where two of them stand near enough to have reached for each other.
        for (int i = 0; i < tops.length; i++)
            for (int j = i + 1; j < tops.length; j++) {
                double x = tops[j][0] - tops[i][0], z = tops[j][2] - tops[i][2], l = Math.hypot(x, z);
                if (l > 24) continue;
                double[][] k = new double[9][], v = new double[9][];
                for (int n = 0; n < 9; n++) {
                    double t = n / 8.;
                    k[n] = new double[]{tops[i][0] + x * t, tops[i][1] + (tops[j][1] - tops[i][1]) * t + Math.sin(Math.PI * t) * 1.6, tops[i][2] + z * t, .42};
                    v[n] = new double[]{k[n][0], k[n][1] - .5 - Math.sin(Math.PI * t) * 1.2, k[n][2], .22};
                }
                g.skin(CERAMIC, 0xFFF4E4).tube(k, 6);
                g.skin(BARK, 0x9CB060).tube(v, 4);
            }
        return g.upload();
    }

    /** A tower that was built, and then kept growing: floors like shells, gardens on every ledge, lights in all of it. */
    private static void tower(Geo g, Random q, double h, int kind) {
        int floors = (int) (h / 3.4);
        double base = 2.0 + q.nextDouble() * 1.1, ph = q.nextDouble() * 6;
        for (int f = 0; f < floors; f++) {
            double t = (double) f / floors, y = f * 3.4, r = base * (1.05 - t * .55) * (1 + .16 * Math.sin(f * (kind == 0 ? 1.1 : 2.1) + ph)), n = base * (1.05 - (t + 1. / floors) * .55) * (1 + .16 * Math.sin((f + 1) * (kind == 0 ? 1.1 : 2.1) + ph));
            g.push();
            g.at().move(Math.sin(f * .5 + ph) * .3, y, Math.cos(f * .4 + ph) * .3);
            g.skin(CERAMIC, f % 3 == 1 ? 0xE8E0D4 : 0xFFF2E0).lathe(new double[][]{{r * .92, 0}, {r * 1.02, .5}, {r, 2.3}, {n * .9 + .1, 3.4}}, 12);
            g.skin(GLOW, q.nextInt(4) == 0 ? 0x90F0D0 : 0xFFB860).glow(.95).lathe(new double[][]{{r * 1.03, 1.1}, {r * 1.03, 1.75}}, 12);
            g.skin(CERAMIC, 0xFFF8EC);
            // Bars between the lights.
            for (int i = 0; i < 9; i++) {
                double a = i * .698;
                g.push();
                g.at().y(a).move(0, 1.42, r * 1.03);
                g.box(.42, .75, .1, 0);
                g.pop();
            }
            if (f % 2 == 1) {
                g.skin(COPPER, 0xFFFFFF).lathe(new double[][]{{r, 2.2}, {r + .85, 2.45}, {r + .9, 2.65}, {r * .9, 2.7}}, 12);
                g.skin(MOSS, 0x90B848).lathe(new double[][]{{r + .8, 2.66}, {r + .5, 3.0}, {r * .9, 3.05}}, 12);
                for (int i = 0; i < 6; i++) {
                    double a = i * 1.047 + f;
                    g.push();
                    g.at().y(a).move(0, 2.75, r + .5).x(-.3);
                    g.skin(LEAF, green(q)).leaf(1.5 + q.nextDouble(), .9, OVAL, 4, 2.0, .2);
                    g.pop();
                }
            }
            g.pop();
        }
        double top = floors * 3.4;
        // What the tower turns to the light.
        for (int i = 0; i < 7; i++) {
            g.push();
            g.at().move(0, top - .4, 0).y(i * .898 + ph).x(-.55);
            g.skin(kind == 2 ? LEAF : SOLAR, kind == 2 ? green(q) : 0xFFFFFF).leaf(base * 2.6, base * 1.2, OVAL, 6, .9, .2);
            g.pop();
        }
        g.skin(COPPER, 0xFFFFFF).tube(new double[][]{{0, top - 1, 0, .3}, {0, top + 2, 0, .12}, {0, top + 5, 0, .03}}, 5);
        for (int i = 0; i < 2; i++) {
            double a = ph + i * 3;
            double[][] v = new double[22][];
            for (int j = 0; j < 22; j++) {
                double t = j / 21., b = a + t * 5.5, r = base * (1.12 - t * .55) * 1.12;
                v[j] = new double[]{Math.cos(b) * r, h * t * .95, Math.sin(b) * r, .48 * (1 - t) + .10};
            }
            g.skin(BARK, 0x9CB060).tube(v, 6);
        }
    }

    private static int green(Random q) {
        return Flora.green(q);
    }

    /** A tree with a district in it. */
    private static void tree(Geo g, Random q, double h) {
        for (int i = 0; i < 4; i++) {
            double a = i * 1.571;
            g.skin(BARK, 0xE0D4B0).tube(Geo.curve(12, new double[]{Math.cos(a) * 3, 0, Math.sin(a) * 3, .9}, new double[]{Math.cos(a) * .7, h * .35, Math.sin(a) * .7, .8}, new double[]{Math.cos(a + 1) * .5, h * .75, Math.sin(a + 1) * .5, .6},
                    new double[]{Math.cos(a + 1.5) * 4, h, Math.sin(a + 1.5) * 4, .2}), 6);
        }
        for (int i = 0; i < 26; i++) {
            double a = i * 2.4, r = Math.sqrt(i / 26.) * 6.5;
            g.push();
            g.at().move(Math.cos(a) * r, h + 1.6 - r * r * .045, Math.sin(a) * r).y(Math.PI / 2 - a).x(-.15);
            g.skin(LEAF, Flora.shade(green(q), .8 + .3 * (1 - r / 7))).leaf(4.6, 3.2, HEART, 5, .9, .1);
            g.pop();
        }
        for (int i = 0; i < 9; i++) {
            double a = i * 2.4, y = h * (.35 + .06 * i);
            g.push();
            g.at().move(Math.cos(a) * 1.3, y, Math.sin(a) * 1.3);
            g.skin(CERAMIC, 0xFFF4E4).lathe(new double[][]{{.2, -.5}, {.8, -.2}, {.85, .3}, {.4, .7}, {0, .8}}, 8);
            g.skin(GLOW, 0xFFC878).glow(.9).lathe(new double[][]{{.86, -.05}, {.88, .15}}, 8);
            g.pop();
        }
    }
}
