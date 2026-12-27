package com.riftfall.client.render;

import com.riftfall.block.TileCasting;
import com.riftfall.core.Casting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

/** Big bells, moulds and ladles, turned on a lathe instead of stacked out of cubes. */
public class RenderCasting extends TileEntitySpecialRenderer<TileCasting> {
    public static final String[] SHEETS = {"metal_plain", "metal_green", "metal_clay", "metal_hoop", "metal_letters", "metal_lip", "metal_skin", "metal_band", "pouring"};
    private static final int PLAIN = 0, GREEN = 1, CLAY = 2, HOOP = 3, LETTERS = 4, LIP = 5, SKIN = 6, BAND = 7, POURING = 8;
    /** Raised when the textures have moved and every mesh is out of date. */
    public static int stale;

    /** How far everything free to swing has swung. One value will do: they all hear the same thing. */
    private static double angle, speed;

    private static final class Mesh {
        int list = -1, light, version, checked;
    }

    private static WorldRenderer out;
    private static World world;
    private static TextureAtlasSprite[] sprites;
    private static double cx, cy, cz, cosTilt, sinTilt, cosLean, sinLean;

    public static void push(double force) {
        speed += force;
    }

    public static void tick() {
        speed = (speed - angle * .004) * .992;
        angle += speed;
        if (Math.abs(angle) > .3) angle = Math.signum(angle) * .3;
    }

    @Override
    public void renderTileEntityAt(TileCasting t, double x, double y, double z, float partial, int destroy) {
        Casting c = t.casting;
        if (c == null) return;
        Mesh m = (Mesh) t.mesh;
        int now = com.riftfall.client.ClientState.tick;
        if (m == null) t.mesh = m = new Mesh();
        if (m.list < 0 || m.version != stale || now - m.checked > 40 || now < m.checked) {
            m.checked = now;
            int light = 0;
            for (int i = 0; i < 6; i++) light = light * 31 + getWorld().getCombinedLight(t.getPos().add(c.x + Math.cos(i * 1.05) * (c.radius + 1), c.y + 1 + i % 2 * c.height / 2, c.z + Math.sin(i * 1.05) * (c.radius + 1)), 0);
            if (m.list < 0 || light != m.light || m.version != stale) build(t, c, m);
            m.light = light;
            m.version = stale;
        }
        bindTexture(TextureMap.locationBlocksTexture);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableBlend();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableCull();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        if (c.swings) {
            // From the headstock, a little above the crown.
            GlStateManager.translate(c.x, c.y + c.height + .6, c.z);
            GlStateManager.rotate((float) Math.toDegrees(angle + speed * partial + .02 * Math.sin((now + partial) * .04 + t.getPos().getX())), 1f, 0f, 0f);
            GlStateManager.translate(-c.x, -c.y - c.height - .6, -c.z);
        }
        GlStateManager.callList(m.list);
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableCull();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        RenderHelper.enableStandardItemLighting();
    }

    private static void build(TileCasting t, Casting c, Mesh m) {
        TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        sprites = new TextureAtlasSprite[SHEETS.length];
        for (int i = 0; i < SHEETS.length; i++) sprites[i] = map.getAtlasSprite("riftfall:blocks/" + SHEETS[i]);
        world = t.getWorld();
        BlockPos p = t.getPos();
        cx = p.getX();
        cy = p.getY();
        cz = p.getZ();
        cosTilt = Math.cos(c.tilt);
        sinTilt = Math.sin(c.tilt);
        cosLean = Math.cos(c.lean);
        sinLean = Math.sin(c.lean);
        if (m.list < 0) m.list = GLAllocation.generateDisplayLists(1);
        Tessellator tess = Tessellator.getInstance();
        out = tess.getWorldRenderer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        shell(c);
        GL11.glNewList(m.list, GL11.GL_COMPILE);
        tess.draw();
        GL11.glEndList();
        out = null;
        world = null;
    }

    /** Distance along the profile decides how much of a sheet a ring takes, so the grain is the same size everywhere. */
    private static void shell(Casting c) {
        int sides = Math.max(16, (int) Math.round(Math.PI * c.radius) * 4), rows = Math.max(12, (int) Math.round(c.height * 3));
        // Half a block of sheet for every step round, or as near as makes the ends meet.
        double around = Math.max(1, Math.round(2 * Math.PI * c.radius / 4)) * 64.0 / sides;
        double thick = Math.max(.12, c.radius * .09);
        for (int pass = 0; pass < 2; pass++) {
            boolean inner = pass == 1;
            if (inner && c.metal == Casting.CLAY && c.chip == 0 && !c.ladle) continue;
            double run = 0;
            for (int r = 0; r < rows; r++) {
                double t0 = (double) r / rows, t1 = (double) (r + 1) / rows;
                double r0 = Casting.profile(t0) * c.radius, r1 = Casting.profile(t1) * c.radius, h0 = t0 * c.height, h1 = t1 * c.height;
                if (r == rows - 1) r1 = Math.min(r1, r0 * .55);
                if (inner) {
                    r0 = Math.max(.05, r0 - thick);
                    r1 = Math.max(.05, r1 - thick);
                }
                double len = Math.sqrt((r1 - r0) * (r1 - r0) + (h1 - h0) * (h1 - h0)) * 16, v0 = run % 64, v1 = v0 + len;
                if (v1 > 64) {
                    v0 = 0;
                    v1 = len;
                }
                run = v1;
                int sheet = sheet(c, (t0 + t1) / 2, inner);
                if (sheet == LETTERS || sheet == HOOP || sheet == BAND) {
                    double[] band = band(c, (t0 + t1) / 2);
                    v0 = 16 * (1 - (t1 - band[0]) / (band[1] - band[0]));
                    v1 = 16 * (1 - (t0 - band[0]) / (band[1] - band[0]));
                    v0 = Math.max(0, v0);
                    v1 = Math.min(16, v1);
                    double keep = v0;
                    v0 = v1;
                    v1 = keep;
                }
                // Slope of the wall, for shading.
                double ny = (r0 - r1) / Math.max(.001, h1 - h0), nl = Math.sqrt(1 + ny * ny);
                for (int s = 0; s < sides; s++) {
                    double a0 = Math.PI * 2 * s / sides, a1 = Math.PI * 2 * (s + 1) / sides, am = (a0 + a1) / 2;
                    if (c.chip > 0 && Casting.gone((t0 + t1) / 2, am, c.chip)) continue;
                    // Read from outside, so it runs the other way round.
                    double u1 = 64 - s * around % 64, u0 = Math.max(0, u1 - around), swap = u0;
                    u0 = u1;
                    u1 = swap;
                    double sign = inner ? -1 : 1;
                    float ao = inner ? .62f : t0 < .06 ? .8f : 1;
                    int light = light(c, (r0 + r1) / 2 + (inner ? -.5 : .7), (h0 + h1) / 2, am);
                    vertex(c, r0, h0, a0, sheet, u0, v0, sign / nl, sign * ny / nl, ao, light);
                    vertex(c, r0, h0, a1, sheet, u1, v0, sign / nl, sign * ny / nl, ao, light);
                    vertex(c, r1, h1, a1, sheet, u1, v1, sign / nl, sign * ny / nl, ao, light);
                    vertex(c, r1, h1, a0, sheet, u0, v1, sign / nl, sign * ny / nl, ao, light);
                }
            }
        }
        // The thickness of the lip, and the top.
        double r0 = Casting.profile(0) * c.radius;
        for (int s = 0; s < sides; s++) {
            double a0 = Math.PI * 2 * s / sides, a1 = Math.PI * 2 * (s + 1) / sides, am = (a0 + a1) / 2, u0 = s * around % 64, u1 = Math.min(64, u0 + around);
            if (c.chip == 0 || !Casting.gone(.5 / rows, am, c.chip)) {
                int light = light(c, r0, c.ladle ? .4 : -.4, am);
                quad(c, r0, 0, r0 - thick, 0, a0, a1, c.metal == Casting.CLAY ? CLAY : LIP, u0, u1, 0, 16 * thick, 0, -1, 1, light);
            }
            double top = Casting.profile((rows - 1.0) / rows) * c.radius * .55;
            quad(c, top, c.height, .02, c.height, a0, a1, c.metal == Casting.CLAY ? CLAY : c.metal == Casting.GREEN ? GREEN : PLAIN, u0, u1, 0, Math.min(60, top * 16), 0, 1, 1, light(c, top, c.height + .4, am));
        }
        if (c.ladle) {
            double r = c.radius * Casting.profile(.12) - thick;
            for (int s = 0; s < sides; s++) {
                double a0 = Math.PI * 2 * s / sides, a1 = Math.PI * 2 * (s + 1) / sides, u0 = s * around % 64;
                quad(c, r, c.height * .13, .02, c.height * .13, a0, a1, POURING, u0 / 4, Math.min(64, u0 + around) / 4, 0, 14, 0, -1, 1, 15 << 20 | 15 << 4);
            }
        } else if (c.metal != Casting.CLAY) {
            // Canons: the loops it hangs by.
            double r = c.radius * .2, h = c.radius * .32;
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2;
                block(c, Math.cos(a) * r - .12, c.height - .05, Math.sin(a) * r - .12, .24, h, .24);
            }
            block(c, -r - .14, c.height + h - .1, -.14, r * 2 + .28, .22, .28);
            block(c, -.14, c.height + h - .1, -r - .14, .28, .22, r * 2 + .28);
        }
    }

    private static double[] band(Casting c, double t) {
        return t < .3 ? new double[]{.1, .2} : t < .75 ? new double[]{.6, .72} : new double[]{.82, .9};
    }

    private static int sheet(Casting c, double t, boolean inner) {
        int plain = c.metal == Casting.CLAY ? CLAY : c.metal == Casting.GREEN ? GREEN : PLAIN;
        if (inner) return c.metal == Casting.CLAY ? SKIN : plain;
        if (t > .1 && t < .2 && c.radius > 1.4) return c.metal == Casting.CLAY ? HOOP : BAND;
        if (t > .6 && t < .72 && c.metal != Casting.CLAY && c.radius > 2.2) return LETTERS;
        if (t > .82 && t < .9 && c.radius > 1.4) return c.metal == Casting.CLAY ? HOOP : BAND;
        return t < .1 && c.metal == Casting.BRONZE ? LIP : plain;
    }

    private static void quad(Casting c, double ra, double ha, double rb, double hb, double a0, double a1, int sheet, double u0, double u1, double v0, double v1, double side, double up, float ao, int light) {
        vertex(c, ra, ha, a0, sheet, u0, v0, side, up, ao, light);
        vertex(c, ra, ha, a1, sheet, u1, v0, side, up, ao, light);
        vertex(c, rb, hb, a1, sheet, u1, v1, side, up, ao, light);
        vertex(c, rb, hb, a0, sheet, u0, v1, side, up, ao, light);
    }

    /** From the casting's own axes to the block's: x is the way it leans. */
    private static double[] place(Casting c, double x, double y, double z) {
        if (c.ladle) y = c.height - y;
        double lx = x * cosTilt + y * sinTilt, ly = y * cosTilt - x * sinTilt;
        return new double[]{c.x + lx * cosLean - z * sinLean, c.y + ly, c.z + lx * sinLean + z * cosLean};
    }

    private static void vertex(Casting c, double r, double h, double a, int sheet, double u, double v, double side, double up, float ao, int light) {
        double ca = Math.cos(a), sa = Math.sin(a);
        double[] p = place(c, r * ca, h, r * sa);
        // The normal goes the same way, without moving.
        if (c.ladle) up = -up;
        double nx = side * ca, lx = nx * cosTilt + up * sinTilt, ly = up * cosTilt - nx * sinTilt, nz = side * sa;
        double wx = lx * cosLean - nz * sinLean, wz = lx * sinLean + nz * cosLean;
        // The way the game shades the six sides of a cube, for every direction between them.
        double shade = .6 * wx * wx + .8 * wz * wz + (ly > 0 ? 1 : .5) * ly * ly;
        double n = wx * wx + wz * wz + ly * ly;
        shade = Math.min(1, shade / Math.max(.001, n) + .12 * Math.max(0, wz * .7 + wx * .3));
        put(p[0], p[1], p[2], sheet, u, v, (float) shade * ao, light);
    }

    private static void put(double x, double y, double z, int sheet, double u, double v, float shade, int light) {
        TextureAtlasSprite s = sprites[sheet];
        int k = Math.max(0, Math.min(255, (int) (shade * 255)));
        out.pos(x, y, z).color(k, k, k, 255).tex(s.getInterpolatedU(Math.max(.05, Math.min(15.95, u / 4))), s.getInterpolatedV(Math.max(.05, Math.min(15.95, v / 4)))).lightmap(light >> 16 & 65535, light & 65535).endVertex();
    }

    private static int light(Casting c, double r, double h, double a) {
        double[] p = place(c, r * Math.cos(a), h, r * Math.sin(a));
        return world.getCombinedLight(new BlockPos(cx + p[0], cy + p[1], cz + p[2]), 0);
    }

    private static void block(Casting c, double x, double y, double z, double dx, double dy, double dz) {
        int light = light(c, 0, c.height + .5, 0), sheet = c.metal == Casting.GREEN ? GREEN : PLAIN;
        double[][] f = {{0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0, .8}, {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, .8}, {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, .6}, {1, 0, 0, 1, 0, 1, 1, 1, 1, 1, 1, 0, .6}, {0, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1, 1}, {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, .5}};
        for (double[] q : f)
            for (int i = 0; i < 4; i++) {
                double[] p = place(c, x + q[i * 3] * dx, y + q[i * 3 + 1] * dy, z + q[i * 3 + 2] * dz);
                put(p[0], p[1], p[2], sheet, i == 1 || i == 2 ? 6 : 0, i > 1 ? 6 : 0, (float) q[12], light);
            }
    }
}
