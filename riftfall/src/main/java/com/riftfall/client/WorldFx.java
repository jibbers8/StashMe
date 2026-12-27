package com.riftfall.client;

import com.riftfall.client.render.Anim;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.opengl.GL11;

/** Things drawn straight into the world: ground telegraphs, lightning and damage numbers. */
public final class WorldFx {
    /** How long a telegraph flashes after it lands. */
    private static final int AFTERGLOW = 5;
    private static final int BEAM_LIFE = 6;
    private static final int MAX_NUMBERS = 90, MAX_TELEGRAPHS = 200, MAX_BEAMS = 60;

    private static final int[] NUMBER_COLORS = {Draw.TALLOW, Draw.BRASS, 0xE8743B, 0xE9CF5B, 0xC23B3B, Draw.VERDIGRIS_LIGHT, Draw.DANGER, 0xA898D0, Draw.ASH, Draw.BRONZE_LIGHT, 0x9CCBD9};

    private static final class Telegraph {
        boolean round, landed;
        double x, y, z;
        GroundMesh mesh;
        int start, ticks, color, owner;
    }

    private static final class Number {
        double x, y, z, dx, dz;
        String text;
        int color, start, life;
        float size;
    }

    private static final class Beam {
        /** x, y, z per point. */
        double[] points;
        int start, color;
    }

    private static final List<Telegraph> TELEGRAPHS = new ArrayList<Telegraph>();
    private static final List<Number> NUMBERS = new ArrayList<Number>();
    private static final List<Beam> BEAMS = new ArrayList<Beam>();
    private static final Random RAND = new Random();

    // Current batch: camera offset and colour.
    private static WorldRenderer out;
    private static double camX, camY, camZ;
    private static int red, green, blue;

    private WorldFx() {}

    static void clear() {
        TELEGRAPHS.clear();
        NUMBERS.clear();
        BEAMS.clear();
    }

    // ---- incoming

    static void telegraph(World w, NBTTagCompound t) {
        if (TELEGRAPHS.size() >= MAX_TELEGRAPHS) TELEGRAPHS.remove(0);
        Telegraph g = new Telegraph();
        Shape.Type type = ClientState.pick(Shape.Type.values(), t.getInteger("t"));
        g.round = type == Shape.Type.CIRCLE;
        g.x = t.getDouble("x");
        g.y = t.getDouble("y");
        g.z = t.getDouble("z");
        g.mesh = new GroundMesh(w, type, g.x, g.y, g.z, t.getFloat("a"), t.getFloat("b"), t.getFloat("yaw"));
        g.ticks = Math.max(1, t.getInteger("ticks"));
        g.color = t.getInteger("color");
        g.start = ClientState.tick;
        g.owner = t.hasKey("id") ? t.getInteger("id") : -1;
        TELEGRAPHS.add(g);
    }

    static void number(NBTTagCompound t) {
        if (NUMBERS.size() >= MAX_NUMBERS) NUMBERS.remove(0);
        int c = t.getInteger("c");
        String v = Stat.trim(Math.abs(t.getFloat("v")));
        Number n = new Number();
        n.x = t.getFloat("x") + (RAND.nextDouble() - .5) * .5;
        n.y = t.getFloat("y");
        n.z = t.getFloat("z") + (RAND.nextDouble() - .5) * .5;
        n.dx = (RAND.nextDouble() - .5) * .6;
        n.dz = (RAND.nextDouble() - .5) * .6;
        n.color = NUMBER_COLORS[c < 0 || c >= NUMBER_COLORS.length ? 0 : c];
        n.start = ClientState.tick;
        n.life = c == 1 || c == 7 ? 30 : 22;
        n.size = c == 1 ? 1.6f : c == 7 ? 1.8f : c == 2 || c == 4 ? .8f : 1f;
        switch (c) {
            case 1: n.text = v + "!"; break;
            case 5: n.text = "+" + v; break;
            case 6: n.text = "-" + v; break;
            case 7: n.text = "Execute"; break;
            case 8: n.text = "Dodge"; break;
            case 9: n.text = "+" + v + "g"; break;
            case 10: n.text = "Blocked"; break;
            default: n.text = v;
        }
        NUMBERS.add(n);
    }

    static void beam(NBTTagCompound t) {
        if (BEAMS.size() >= MAX_BEAMS) BEAMS.remove(0);
        double ax = t.getFloat("ax"), ay = t.getFloat("ay"), az = t.getFloat("az");
        double dx = t.getFloat("bx") - ax, dy = t.getFloat("by") - ay, dz = t.getFloat("bz") - az;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = Math.max(3, Math.min(24, (int) (len * 1.8)));
        double spread = Math.min(.45, len / n * .7);
        Beam b = new Beam();
        b.points = new double[(n + 1) * 3];
        for (int i = 0; i <= n; i++) {
            double f = (double) i / n, j = i == 0 || i == n ? 0 : spread;
            b.points[i * 3] = ax + dx * f + (RAND.nextDouble() - .5) * 2 * j;
            b.points[i * 3 + 1] = ay + dy * f + (RAND.nextDouble() - .5) * 2 * j;
            b.points[i * 3 + 2] = az + dz * f + (RAND.nextDouble() - .5) * 2 * j;
        }
        b.color = t.getInteger("c");
        b.start = ClientState.tick;
        BEAMS.add(b);
    }

    // ---- ticking

    static void tick(Minecraft mc) {
        for (int i = TELEGRAPHS.size() - 1; i >= 0; i--) {
            Telegraph g = TELEGRAPHS.get(i);
            int age = ClientState.tick - g.start;
            Entity by = g.landed || g.owner < 0 ? null : mc.theWorld.getEntityByID(g.owner);
            if (by instanceof EntityRiftMob && ((EntityRiftMob) by).brokenOff()) {
                TELEGRAPHS.remove(i);
                continue;
            }
            if (!g.landed && age >= g.ticks) {
                g.landed = true;
                strikePose(mc, g);
            }
            if (age > g.ticks + AFTERGLOW) TELEGRAPHS.remove(i);
        }
        for (int i = NUMBERS.size() - 1; i >= 0; i--)
            if (ClientState.tick - NUMBERS.get(i).start > NUMBERS.get(i).life) NUMBERS.remove(i);
        for (int i = BEAMS.size() - 1; i >= 0; i--)
            if (ClientState.tick - BEAMS.get(i).start > BEAM_LIFE) BEAMS.remove(i);
    }

    /** Bosses hold their windup across several strikes, so each blow is animated when its marking lands. */
    private static void strikePose(Minecraft mc, Telegraph g) {
        List<Entity> all = mc.theWorld.loadedEntityList;
        for (int i = 0; i < all.size(); i++) {
            Entity e = all.get(i);
            if (!(e instanceof EntityRiftBoss)) continue;
            double dx = e.posX - g.x, dz = e.posZ - g.z;
            if (dx * dx + dz * dz < 4) Anim.of((EntityRiftBoss) e).strike();
        }
    }

    // ---- drawing

    static void render(Minecraft mc, float partial) {
        if (TELEGRAPHS.isEmpty() && NUMBERS.isEmpty() && BEAMS.isEmpty()) return;
        Entity v = mc.getRenderViewEntity();
        if (v == null) return;
        camX = v.lastTickPosX + (v.posX - v.lastTickPosX) * partial;
        camY = v.lastTickPosY + (v.posY - v.lastTickPosY) * partial;
        camZ = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * partial;

        mc.entityRenderer.disableLightmap();
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableAlpha();
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        if (!TELEGRAPHS.isEmpty()) {
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.enablePolygonOffset();
            GlStateManager.doPolygonOffset(-1f, -2f);
            open();
            for (int i = 0; i < TELEGRAPHS.size(); i++) drawTelegraph(TELEGRAPHS.get(i));
            Tessellator.getInstance().draw();
            GlStateManager.doPolygonOffset(0f, 0f);
            GlStateManager.disablePolygonOffset();
        }
        if (!BEAMS.isEmpty()) {
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
            double eye = v.getEyeHeight();
            open();
            for (int i = 0; i < BEAMS.size(); i++) drawBeam(BEAMS.get(i), eye);
            Tessellator.getInstance().draw();
        }
        out = null;

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        if (!NUMBERS.isEmpty()) {
            GlStateManager.disableDepth();
            for (int i = 0; i < NUMBERS.size(); i++) drawNumber(mc, NUMBERS.get(i));
            GlStateManager.enableDepth();
        }

        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private static void open() {
        out = Tessellator.getInstance().getWorldRenderer();
        out.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
    }

    private static void color(int rgb) {
        red = rgb >> 16 & 255;
        green = rgb >> 8 & 255;
        blue = rgb & 255;
    }

    private static void at(double x, double y, double z, float alpha) {
        out.pos(x - camX, y - camY, z - camZ).color(red, green, blue, (int) (Draw.clamp(alpha, 0, 1) * 255)).endVertex();
    }

    /** A wash fills outwards and reaches the edge at the moment of the hit. */
    private static void drawTelegraph(Telegraph g) {
        float age = ClientState.now() - g.start, t = Draw.clamp(age / g.ticks, 0, 1);
        float strength = Math.min(1, .3f + age / 4), base, wash, edge;
        if (age > g.ticks) {
            float left = Math.max(0, 1 - (age - g.ticks) / AFTERGLOW);
            color(Draw.mix(g.color, 0xFFFFFF, .5f * left));
            base = 0;
            wash = .55f * left;
            edge = left;
        } else {
            color(g.color);
            base = .13f * strength;
            wash = (.16f + .16f * t) * strength;
            // The last few ticks blink so the moment to move is readable.
            boolean blink = g.ticks - age < 7 && ((int) (age / 1.5f) & 1) == 0;
            edge = (blink ? 1 : .75f) * strength;
        }
        GroundMesh m = g.mesh;
        float soft = Math.min(1, .5f / m.depth), front = t * (1 + soft);
        for (int i = 0; i < m.fillSize; i += 4) {
            float p = m.fill[i + 3], alpha = base + wash * Draw.clamp((front - p) / soft, 0, 1);
            at(g.x + m.fill[i], g.y + m.fill[i + 1], g.z + m.fill[i + 2], g.round ? alpha * (.5f + .75f * p) : alpha);
        }
        for (int i = 0; i < m.edgeSize; i += 4) at(g.x + m.edge[i], g.y + m.edge[i + 1], g.z + m.edge[i + 2], edge);
    }

    private static void drawBeam(Beam b, double eye) {
        float age = ClientState.now() - b.start;
        float alpha = Draw.clamp(1 - age / BEAM_LIFE, 0, 1) * (((int) age & 1) == 0 ? 1f : .7f);
        color(b.color);
        ribbon(b.points, .22, alpha * .55f, eye);
        color(Draw.mix(b.color, 0xFFFFFF, .75f));
        ribbon(b.points, .06, alpha, eye);
    }

    private static void ribbon(double[] p, double width, float alpha, double eye) {
        for (int i = 0; i + 5 < p.length; i += 3) {
            double ax = p[i], ay = p[i + 1], az = p[i + 2], bx = p[i + 3], by = p[i + 4], bz = p[i + 5];
            double dx = bx - ax, dy = by - ay, dz = bz - az;
            double cx = camX - (ax + bx) / 2, cy = camY + eye - (ay + by) / 2, cz = camZ - (az + bz) / 2;
            double sx = dy * cz - dz * cy, sy = dz * cx - dx * cz, sz = dx * cy - dy * cx;
            double k = width / Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
            sx *= k;
            sy *= k;
            sz *= k;
            at(ax + sx, ay + sy, az + sz, 0);
            at(bx + sx, by + sy, bz + sz, 0);
            at(bx, by, bz, alpha);
            at(ax, ay, az, alpha);
            at(ax, ay, az, alpha);
            at(bx, by, bz, alpha);
            at(bx - sx, by - sy, bz - sz, 0);
            at(ax - sx, ay - sy, az - sz, 0);
        }
    }

    private static void drawNumber(Minecraft mc, Number n) {
        float age = ClientState.now() - n.start, t = age / n.life;
        if (t >= 1) return;
        float alpha = t < .6f ? 1 : (1 - t) / .4f;
        if (alpha < .04f) return;
        double rise = 1 - (1 - t) * (1 - t);
        double x = n.x + n.dx * rise - camX, y = n.y + rise * 1.1 - camY, z = n.z + n.dz * rise - camZ;
        double dist = Math.sqrt(x * x + y * y + z * z);
        float pop = age < 3 ? 1.5f - age / 6 : 1;
        float s = .026f * n.size * pop * Draw.clamp((float) dist / 9, 1, 3);
        RenderManager rm = mc.getRenderManager();
        FontRenderer font = Draw.font();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(mc.gameSettings.thirdPersonView == 2 ? -rm.playerViewX : rm.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-s, -s, s);
        font.drawStringWithShadow(n.text, -font.getStringWidth(n.text) / 2f, -4, Draw.argb(n.color, alpha));
        GlStateManager.popMatrix();
    }
}
