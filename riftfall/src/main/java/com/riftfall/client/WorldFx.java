package com.riftfall.client;

import com.riftfall.client.render.Anim;
import com.riftfall.core.Shape;
import com.riftfall.core.Stat;
import com.riftfall.core.Status;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MatronBrain;
import com.riftfall.run.Flytraps;
import com.riftfall.world.RiftWorldProvider;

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

    private static final int[] NUMBER_COLORS = {Draw.TALLOW, Draw.BRASS, 0xF0A030, 0xE9E05B, 0xE8685C, Draw.VERDIGRIS_LIGHT, Draw.DANGER, 0xB79ADD, Draw.ASH, Draw.BRONZE_LIGHT, 0x8FD0E0, 0xBFC4BC};

    private static final class Telegraph {
        boolean round, landed, own;
        double x, y, z;
        GroundMesh mesh;
        int start, ticks, color, owner, rim;
        Shape shape;
    }

    private static final class Number {
        double x, y, z, dx, dz;
        String text;
        int color, start, life, style;
        float size, value;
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
    private static final List<EntityRiftMob> AFFLICTED = new ArrayList<EntityRiftMob>();
    private static EntityRiftMob boss;
    private static final int[] FLAGS = {EntityRiftMob.F_FROZEN, EntityRiftMob.F_BURNING, EntityRiftMob.F_CHILLED, EntityRiftMob.F_BLEEDING, EntityRiftMob.F_HEXED};
    private static final Status[] SHOWN = {Status.FROZEN, Status.BURN, Status.CHILL, Status.BLEED, Status.HEX};
    private static final int AFFLICTION = EntityRiftMob.F_FROZEN | EntityRiftMob.F_BURNING | EntityRiftMob.F_CHILLED | EntityRiftMob.F_BLEEDING | EntityRiftMob.F_HEXED;

    // Current batch: camera offset and colour.
    private static WorldRenderer out;
    private static double camX, camY, camZ;
    private static int red, green, blue;

    private WorldFx() {}

    static void clear() {
        TELEGRAPHS.clear();
        com.riftfall.client.render.BossProps.clear();
        NUMBERS.clear();
        DoorSigns.clear();
        BEAMS.clear();
        AFFLICTED.clear();
        boss = null;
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
        g.shape = new Shape(type, g.x, g.z, t.getFloat("a"), t.getFloat("b"), t.getFloat("yaw"));
        g.mesh = new GroundMesh(w, type, g.x, g.y, g.z, t.getFloat("a"), t.getFloat("b"), t.getFloat("yaw"));
        g.ticks = Math.max(1, t.getInteger("ticks"));
        // One colour means one thing: whatever is about to land inside this will hurt you.
        g.own = t.getBoolean("own");
        // The one mark of an enemy's that is not to be run out of.
        boolean still = t.getInteger("color") == MatronBrain.STILL;
        g.color = g.own || still ? t.getInteger("color") : Draw.DANGER;
        // What bites everybody has the green of a living thing round it, so that nobody takes it for an enemy's.
        g.rim = t.getInteger("color") == Flytraps.RIM ? Flytraps.RIM : g.color;
        g.start = ClientState.tick;
        g.owner = t.hasKey("id") ? t.getInteger("id") : -1;
        TELEGRAPHS.add(g);
        com.riftfall.client.render.BossProps.mark(w, t);
    }

    /** Whether something is about to land here that is not on this side. */
    static boolean threatened(double x, double z) {
        for (int i = 0; i < TELEGRAPHS.size(); i++) {
            Telegraph g = TELEGRAPHS.get(i);
            if (!g.own && !g.landed && g.color == Draw.DANGER && g.shape.contains(x, z)) return true;
        }
        return false;
    }

    /** How near the next thing to land on this spot is to landing, 0 to 1. Nothing if nothing is. */
    static float looming(double x, double y, double z, float partial) {
        float most = 0;
        for (int i = 0; i < TELEGRAPHS.size(); i++) {
            Telegraph g = TELEGRAPHS.get(i);
            if (g.own || g.landed || g.color != Draw.DANGER || Math.abs(g.y - y) > 3 || !g.shape.contains(x, z)) continue;
            most = Math.max(most, .25f + .75f * Draw.clamp((ClientState.tick - g.start + partial) / g.ticks, 0, 1));
        }
        return most;
    }

    static void number(NBTTagCompound t) {
        int c = t.getInteger("c");
        float v = Math.abs(t.getFloat("v"));
        double x = t.getFloat("x"), y = t.getFloat("y"), z = t.getFloat("z");
        if (c == 1) com.riftfall.client.weapon.WeaponFx.crit(x, y, z);
        Entity me = Minecraft.getMinecraft().getRenderViewEntity();
        if (me != null) {
            double dx = x - me.posX, dz = z - me.posZ, d = dx * dx + dz * dz;
            if (d > 32 * 32) return;
            // What happens to the player goes on the HUD. In the world it would be inside their own head.
            if (c >= 5 && c != 7 && c != 10 && d < 1 && Math.abs(y - me.posY) < 3) {
                if (c == 8) Hud.note("Dodged", Draw.TALLOW);
                return;
            }
            // Up against something three times your height, over its head is out of sight.
            y = Math.min(y, me.posY + me.getEyeHeight() + .2 + Math.sqrt(d) * .4);
        }
        int crowd = 0;
        for (int i = 0; i < NUMBERS.size(); i++) {
            Number n = NUMBERS.get(i);
            double dx = n.x - x, dy = n.y - y, dz = n.z - z;
            float age = ClientState.tick - n.start;
            if (dx * dx + dz * dz > 2.6 || dy * dy > 4) continue;
            // Small change is added up, or a Burn on five enemies would hide all five of them.
            if (n.style == c && (c != 1 && c < 5 && c != 0 || c == 11) && age < 14 || n.style == 0 && c == 0 && age < 3) {
                n.value += v;
                n.text = text(c, n.value);
                n.start = ClientState.tick;
                return;
            }
            if (age < 8) crowd++;
        }
        if (NUMBERS.size() >= MAX_NUMBERS) NUMBERS.remove(0);
        Number n = new Number();
        n.x = x + (RAND.nextDouble() - .5) * .4;
        n.y = y + Math.min(4, crowd) * .3;
        n.z = z + (RAND.nextDouble() - .5) * .4;
        n.dx = (RAND.nextDouble() - .5) * .5;
        n.dz = (RAND.nextDouble() - .5) * .5;
        n.color = NUMBER_COLORS[c < 0 || c >= NUMBER_COLORS.length ? 0 : c];
        n.start = ClientState.tick;
        n.style = c;
        n.value = v;
        n.life = c == 1 || c == 7 ? 28 : 20;
        n.size = c == 1 ? 1.5f : c == 7 ? 1.6f : c == 2 || c == 4 || c == 10 ? .8f : 1f;
        n.text = text(c, v);
        NUMBERS.add(n);
    }

    private static String text(int style, float amount) {
        // Past ten the tenths are noise.
        String v = amount >= 10 ? Integer.toString(Math.round(amount)) : Stat.trim(amount);
        switch (style) {
            case 5: return "+" + v;
            case 6: return "-" + v;
            case 7: return "Executed";
            case 8: return "Dodged";
            case 9: return "+" + v;
            case 10: return "Blocked";
            // Grey by itself says nothing about where the rest of the blow went.
            case 11: return "Only " + v;
            default: return v;
        }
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
        Entity v = mc.getRenderViewEntity();
        if (v == null || !(mc.theWorld.provider instanceof RiftWorldProvider)) return;
        AFFLICTED.clear();
        boss = null;
        List<Entity> all = mc.theWorld.loadedEntityList;
        for (int i = 0; i < all.size(); i++) {
            if (!(all.get(i) instanceof EntityRiftMob)) continue;
            EntityRiftMob m = (EntityRiftMob) all.get(i);
            if (m.kind.boss()) boss = m;
            else if (m.flag(AFFLICTION) && m.getDistanceSqToEntity(v) < 20 * 20) AFFLICTED.add(m);
        }
        DoorSigns.render(mc, partial);
        if (TELEGRAPHS.isEmpty() && NUMBERS.isEmpty() && BEAMS.isEmpty() && AFFLICTED.isEmpty()) return;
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
        for (int i = 0; i < AFFLICTED.size(); i++) statuses(mc, AFFLICTED.get(i), partial);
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

    /** The same for a boss, under its bar at the top of the screen. */
    static void bossStatuses(float cx, float y, float size) {
        if (boss == null || boss.isDead) return;
        int n = 0;
        for (int i = 0; i < FLAGS.length; i++) if (shows(boss, i)) n++;
        float x = cx - (n * (size + 3) - 3) / 2;
        for (int i = 0; i < FLAGS.length; i++) {
            if (!shows(boss, i)) continue;
            Icons.status(SHOWN[i], x, y, size);
            x += size + 3;
        }
    }

    /** What is on an enemy, in a row over its health. */
    private static void statuses(Minecraft mc, EntityRiftMob e, float partial) {
        if (e.getHealth() <= 0) return;
        int n = 0;
        for (int i = 0; i < FLAGS.length; i++) if (shows(e, i)) n++;
        double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial - camX, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial - camZ;
        double y = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial - camY + e.height + .35;
        float dist = (float) Math.sqrt(x * x + y * y + z * z), s = .0225f * (dist < 7 ? Math.max(.45f, dist / 7) : Math.max(1, dist / 14)), size = 14;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        face(mc);
        GlStateManager.scale(-s, -s, s);
        float at = -(n * (size + 1) - 1) / 2, top = (e.elite() || e.champion ? -14 : -3) - size;
        for (int i = 0; i < FLAGS.length; i++) {
            if (!shows(e, i)) continue;
            Icons.loose(SHOWN[i], at, top, size, 1);
            at += size + 1;
        }
        GlStateManager.popMatrix();
    }

    /** A Frozen enemy is also Chilled, which goes without saying. */
    private static boolean shows(EntityRiftMob e, int i) {
        return e.flag(FLAGS[i]) && !(FLAGS[i] == EntityRiftMob.F_CHILLED && e.flag(EntityRiftMob.F_FROZEN));
    }

    private static void face(Minecraft mc) {
        RenderManager rm = mc.getRenderManager();
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(mc.gameSettings.thirdPersonView == 2 ? -rm.playerViewX : rm.playerViewX, 1f, 0f, 0f);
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
            // Your side's own blows are only there to be aimed with, and stay faint.
            float loud = g.own ? .45f : 1;
            base = .14f * strength * loud;
            wash = (.18f + .16f * t) * strength * loud;
            // The last few ticks blink so the moment to move is readable.
            boolean blink = g.ticks - age < 7 && ((int) (age / 1.5f) & 1) == 0;
            edge = (blink ? 1 : .8f) * strength * (g.own ? .6f : 1);
            if (blink && !g.own) color(Draw.mix(g.color, 0xFFE0C8, .45f));
        }
        GroundMesh m = g.mesh;
        float soft = Math.min(1, .5f / m.depth), front = t * (1 + soft);
        for (int i = 0; i < m.fillSize; i += 4) {
            float p = m.fill[i + 3], alpha = base + wash * Draw.clamp((front - p) / soft, 0, 1);
            at(g.x + m.fill[i], g.y + m.fill[i + 1], g.z + m.fill[i + 2], g.round ? alpha * (.5f + .75f * p) : alpha);
        }
        if (g.rim != g.color && age <= g.ticks) color(g.rim);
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
        float pop = age < 3 ? 1.4f - age / 7.5f : 1;
        // Near enough the same size on the screen from arm's length to the far wall.
        float s = .031f * n.size * pop * Draw.clamp((float) dist / 8, .3f, 3);
        FontRenderer font = Draw.font();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        face(mc);
        GlStateManager.scale(-s, -s, s);
        if (n.style == 1 || n.style == 7) {
            // The ones worth looking up for are in the city's own lettering, and light up as they land.
            Draw.title(n.text, 0, -9, .62f, n.color, alpha, age / 2.5f);
            GlStateManager.popMatrix();
            return;
        }
        float left = -font.getStringWidth(n.text) / 2f;
        int dark = Draw.argb(Draw.SOOT, alpha * .9f);
        for (int i = 0; i < 4; i++) font.drawString(n.text, left + (i == 0 ? 1 : i == 1 ? -1 : 0), -4 + (i == 2 ? 1 : i == 3 ? -1 : 0), dark, false);
        font.drawString(n.text, left, -4, Draw.argb(n.color, alpha), false);
        GlStateManager.popMatrix();
    }
}
