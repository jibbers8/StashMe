package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.City;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.Tannoy;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.opengl.GL11;

/**
 * What a boss does to the rest of the room: teeth round the edge of a bite, a drawer of knives along a line, a bench on its way
 * down. Every piece belongs to a mark on the floor and arrives with it, so the mark stays the thing to read and this is only
 * what it meant.
 */
public final class BossProps {
    private static final int LINGER = 16, MAX = 120;
    private static final float DEG = 57.29578f;
    private static final String[] SHELF = {"pan", "pot", "plates"}, STREET = {"bench", "bin", "postbox"};

    private enum Look { BITE, TEETH, FALL, CUTLERY, SPARKS, CABLE, BEAM, LAMP }

    private static final class Mark {
        Look look;
        MobKind kind;
        boolean second;
        int owner, start, ticks;
        double x, y, z;
        float a, b, yaw;
        /** Where each piece stands: x and z from the middle, the height of the floor there, and a number of its own. */
        float[] spots;
    }

    private static final List<Mark> MARKS = new ArrayList<Mark>();
    private static MobMesh mesh, chef;

    private BossProps() {}

    public static void clear() {
        MARKS.clear();
        SwanProps.clear();
        MatronProps.clear();
        ResidentsProps.clear();
        TramProps.clear();
        LawnProps.clear();
        PumpProps.clear();
    }

    private static MobMesh mesh() {
        return mesh != null ? mesh : (mesh = new MobMesh("boss_props"));
    }

    // ---- incoming

    /** Told of every mark. Keeps the ones that are a boss's. */
    public static void mark(World w, NBTTagCompound t) {
        Entity by = t.hasKey("id") ? w.getEntityByID(t.getInteger("id")) : null;
        if (!(by instanceof EntityRiftBoss)) return;
        if (((EntityRiftBoss) by).kind == MobKind.SWAN) {
            SwanProps.mark(w, t, (EntityRiftBoss) by);
            return;
        }
        if (((EntityRiftBoss) by).kind == MobKind.MATRON) {
            MatronProps.mark(w, t, (EntityRiftBoss) by);
            return;
        }
        if (((EntityRiftBoss) by).kind == MobKind.RESIDENTS) {
            ResidentsProps.mark(w, (EntityRiftBoss) by, t);
            return;
        }
        if (((EntityRiftBoss) by).kind == MobKind.TRAM) {
            TramProps.mark(w, (EntityRiftBoss) by, t);
            return;
        }
        Shape.Type[] types = Shape.Type.values();
        int type = t.getInteger("t");
        if (type < 0 || type >= types.length) return;
        if (LawnProps.mark(w, (EntityRiftBoss) by, types[type], t) || PumpProps.mark(w, (EntityRiftBoss) by, types[type], t)) return;
        Mark m = new Mark();
        m.kind = ((EntityRiftBoss) by).kind;
        m.second = ((EntityRiftBoss) by).phase() > 1;
        m.owner = by.getEntityId();
        m.start = ClientState.tick;
        m.ticks = Math.max(1, t.getInteger("ticks"));
        m.x = t.getDouble("x");
        m.y = t.getDouble("y");
        m.z = t.getDouble("z");
        m.a = t.getFloat("a");
        m.b = t.getFloat("b");
        m.yaw = t.getFloat("yaw");
        m.look = look(m.kind, types[type], m.a, m.b);
        if (m.look == null) return;
        Random r = new Random((long) (m.x * 31 + m.z * 57) + m.start);
        switch (m.look) {
            case FALL: round(w, m, r, 1, 0); break;
            case BITE: round(w, m, r, 12, m.a - .35f); break;
            case TEETH: round(w, m, r, 26, (m.a + m.b) / 2); break;
            case SPARKS: round(w, m, r, m.b == 0 ? 12 : 22, m.b == 0 ? m.a * .75f : (m.a + m.b) / 2); break;
            case CUTLERY: along(w, m, r, 1.05f, 2, .45f); break;
            case CABLE: along(w, m, r, 1.35f, 2.2f, .25f); break;
            default: round(w, m, r, 1, 0);
        }
        if (MARKS.size() >= MAX) MARKS.remove(0);
        MARKS.add(m);
    }

    private static Look look(MobKind k, Shape.Type t, float a, float b) {
        // Anything small and round is something coming down.
        boolean rain = t == Shape.Type.CIRCLE && a < 3;
        if (rain) return Look.FALL;
        switch (k) {
            case GRAVEWARDEN: return t == Shape.Type.CIRCLE ? Look.BITE : t == Shape.Type.RING ? Look.TEETH : t == Shape.Type.LINE ? Look.CUTLERY : null;
            case FORGEMASTER: return t == Shape.Type.CIRCLE || t == Shape.Type.RING ? Look.SPARKS : t == Shape.Type.LINE ? Look.CABLE : null;
            default: return t == Shape.Type.LINE ? Look.BEAM : t == Shape.Type.RING && b > 20 ? Look.LAMP : null;
        }
    }

    private static void round(World w, Mark m, Random r, int n, float out) {
        m.spots = new float[n * 4];
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            spot(w, m, i, (float) (-Math.sin(a) * out), (float) (Math.cos(a) * out), r.nextFloat());
        }
    }

    private static void along(World w, Mark m, Random r, float apart, float from, float loose) {
        int n = Math.max(1, (int) ((m.a - from) / apart));
        double a = Math.toRadians(m.yaw), fx = -Math.sin(a), fz = Math.cos(a);
        m.spots = new float[n * 4];
        for (int i = 0; i < n; i++) {
            double d = from + i * apart, s = (r.nextDouble() * 2 - 1) * loose * m.b;
            spot(w, m, i, (float) (fx * d + fz * s), (float) (fz * d - fx * s), r.nextFloat());
        }
    }

    private static void spot(World w, Mark m, int i, float dx, float dz, float own) {
        m.spots[i * 4] = dx;
        m.spots[i * 4 + 1] = dz;
        m.spots[i * 4 + 2] = (float) (floor(w, m.x + dx, m.y, m.z + dz) - m.y);
        m.spots[i * 4 + 3] = own;
    }

    /** The top of whatever can be stood on here, near the height of the mark. */
    static double floor(World w, double x, double y, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z), top = MathHelper.floor_double(y) + 3;
        for (int i = 0; i < 9; i++) {
            BlockPos p = new BlockPos(bx, top - i, bz);
            IBlockState s = w.getBlockState(p);
            AxisAlignedBB b = s.getBlock().getCollisionBoundingBox(w, p, s);
            if (b != null && w.isAirBlock(p.up())) return b.maxY;
        }
        return y;
    }

    // ---- drawing

    /** Called with each boss, just after its body. x, y and z are where it is from the camera. */
    static void draw(EntityRiftMob e, Anim a, double x, double y, double z, float partial) {
        if (e.kind == MobKind.RESIDENTS) ResidentsProps.draw(e, x, y, z, partial);
        if (e.kind == MobKind.TRAM) TramProps.draw(e, a, x, y, z, partial);
        if (e.kind == MobKind.FORGEMASTER && a.dead > .62f) lastBee(e, a, x, y, z);
        if (e.kind == MobKind.SWAN) SwanProps.draw(e, a, x, y, z, partial);
        if (e.kind == MobKind.MATRON) MatronProps.draw(e, a, x, y, z, partial);
        LawnProps.draw(e, x, y, z, partial);
        PumpProps.draw(e, a, x, y, z, partial);
        if (MARKS.isEmpty()) return;
        float now = ClientState.now();
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            if (now - m.start > m.ticks + LINGER || m.owner == e.getEntityId() && e.getHealth() <= 0) MARKS.remove(i);
        }
        if (MARKS.isEmpty()) return;
        double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * partial), oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * partial), oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 160), sky);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableRescaleNormal();
        for (int pass = 0; pass < 2; pass++) {
            boolean glowing = pass == 1;
            if (glowing) {
                Draw.fullLight();
                GlStateManager.disableLighting();
            }
            bind(mesh(), glowing);
            for (int i = 0; i < MARKS.size(); i++) {
                Mark m = MARKS.get(i);
                if (m.owner == e.getEntityId()) pieces(m, now - m.start, ox, oy, oz, glowing);
            }
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.disableRescaleNormal();
        for (int i = 0; i < MARKS.size(); i++) {
            Mark m = MARKS.get(i);
            if (m.owner == e.getEntityId() && (m.look == Look.BEAM || m.look == Look.LAMP)) light(m, now - m.start, e, x, y, z, ox, oy, oz);
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    static void bind(MobMesh m, boolean glowing) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(glowing ? m.glow : m.texture);
    }

    private static void pieces(Mark m, float age, double ox, double oy, double oz, boolean glowing) {
        float left = m.ticks - age, after = -left;
        double x = m.x + ox, y = m.y + oy, z = m.z + oz;
        float[] s = m.spots;
        switch (m.look) {
            case FALL: {
                // Drops in from the dark, turning, and is flat on the floor at the tick the mark lands.
                float fall = 15;
                if (left > fall) return;
                float k = Math.max(0, left / fall), high = 15 * k * (.35f + .65f * k), own = s[3], shrink = after > 9 ? Math.max(0, 1 - (after - 9) / 6) : 1;
                float hop = after > 0 && after < 6 ? MathHelper.sin(after / 6 * 3.14f) * .7f : 0;
                String[] of = m.kind == MobKind.GRAVEWARDEN ? SHELF : STREET;
                String what = m.kind == MobKind.FORGEMASTER ? "parcel" : of[(int) (own * 97) % of.length];
                piece(mesh(), what, x, y + s[2] + high + hop, z, own * 360 + 140 * k, (own < .5f ? -1 : 1) * (150 * k + (after > 0 ? Math.min(1, after / 6) * 16 : 0)), 1.25f * shrink, glowing);
                return;
            }
            case BITE: {
                float rise = Anim.ease(Math.min(1, age / 9)) * (after > 0 ? 1 - Anim.ease(Math.min(1, after / 9)) : 1), snap = after > 0 ? 1 : MobModel.in(MobModel.seg(left, 5, 0));
                for (int i = 0; i + 3 < s.length; i += 4) {
                    double a = Math.atan2(s[i], s[i + 1]);
                    float in = 1 - .42f * snap, shake = after < 0 ? .04f * MathHelper.sin(age * 2 + i) : 0;
                    tooth(x + s[i] * in + shake, y + s[i + 2] - 1.7 * (1 - rise * (.62f + .38f * snap)), z + s[i + 1] * in, (float) a * DEG, 22 - 58 * snap, 1.45f, glowing);
                }
                head(m, left, x, y, z, glowing);
                return;
            }
            case TEETH: {
                float rise = after > 0 ? 1 - Anim.ease(Math.min(1, after / 9)) : Math.min(.28f, age / 20) + .72f * MobModel.in(MobModel.seg(left, 4, 0));
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float out = i % 8 == 0 ? .78f : 1.2f;
                    tooth(x + s[i] * out, y + s[i + 2] - 1.8 * (1 - rise), z + s[i + 1] * out, (float) Math.atan2(s[i], s[i + 1]) * DEG, i % 8 == 0 ? -14 : 14, 1.35f, glowing);
                }
                return;
            }
            case CUTLERY: {
                float gone = after > 7 ? Anim.ease(Math.min(1, (after - 7) / 7)) : 0;
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float own = s[i + 3], late = i * .12f;
                    // The points show first, along the whole line.
                    float up = (.16f * Math.min(1, age / 8) + .84f * Anim.ease(MobModel.seg(age, m.ticks - 3 + late * .5f, m.ticks + late * .5f))) * (1 - gone);
                    float rattle = after < 0 ? 5 * MathHelper.sin(age * 2.6f + i) : 0;
                    piece(mesh(), own < .5f ? "knife" : "fork", x + s[i], y + s[i + 2] - 2.05 * (1 - up), z + s[i + 1], own * 720, (own - .5f) * 26 + rattle, 1.05f, glowing);
                    if (m.second && after > 1 && i % 8 == 0) piece(mesh(), "jet", x + s[i], y + s[i + 2], z + s[i + 1], own * 360 + age * 9, 0, Math.max(0, 1.1f - after / 13) * (.85f + .3f * MathHelper.sin(age * 1.7f + i)), glowing);
                }
                return;
            }
            case SPARKS: {
                if (after < -5) return;
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float own = s[i + 3], k = after < 0 ? .3f + .06f * (5 + after) : Math.max(0, 1.5f - after / 7);
                    if (k <= 0 || ((int) (age * .8f + own * 9) & 1) == 0) continue;
                    piece(mesh(), "spark", x + s[i] + own - .5, y + s[i + 2], z + s[i + 1] + (own * 7 % 1) - .5, own * 360 + (int) age * 77, 0, k, glowing);
                }
                return;
            }
            case CABLE: {
                float up = Anim.ease(Math.min(1, age / 10)) * (after > 8 ? 1 - Anim.ease(Math.min(1, (after - 8) / 8)) : 1);
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float own = s[i + 3], heave = MathHelper.sin(age * .7f - i * .35f) * .12f * (1 + Math.min(2, age / m.ticks * 2));
                    piece(mesh(), "coil", x + s[i], y + s[i + 2] - .75 * (1 - up) + Math.max(0, heave), z + s[i + 1], m.yaw + 180 + (own - .5f) * 30, heave * 60, 1.15f, glowing);
                    boolean live = after > 0 ? after < 9 : left < 9 && ((int) (age + own * 13) & 3) == 0;
                    if (live && ((int) (age * .9f + own * 20) & 1) == 0) piece(mesh(), "spark", x + s[i], y + s[i + 2] + .1, z + s[i + 1], own * 360 + (int) age * 53, 0, after > 0 ? 1.2f : .55f, glowing);
                }
                return;
            }
            case LAMP: {
                float up = MobModel.spring(MobModel.seg(age, 0, 10)) * (after > 4 ? 1 - Anim.ease(Math.min(1, (after - 4) / 10)) : 1);
                piece(mesh(), "lamp", x, y + s[2] - 3.8 * (1 - up), z + .55, 0, 0, 1.1f, glowing);
                return;
            }
            default:
        }
    }

    private static void tooth(double x, double y, double z, float yaw, float lean, float size, boolean glowing) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(yaw, 0, 1, 0);
        GlStateManager.rotate(lean, 1, 0, 0);
        stand(mesh(), "tooth", size, glowing);
        GlStateManager.popMatrix();
    }

    /** Lent by the body itself, which is head down in the floor on the other side of the room. */
    private static void head(Mark m, float left, double x, double y, double z, boolean glowing) {
        float up = Anim.ease(MobModel.seg(left, 5, -1)) * (1 - Anim.ease(MobModel.seg(left, -5, -13)));
        if (up <= .01f) return;
        if (chef == null) chef = new MobMesh(MobKind.GRAVEWARDEN.id());
        MobMesh.Part jawU = chef.part("jawU"), jawL = chef.part("jawL");
        float gape = 1.15f * MobModel.seg(left, -4, 0);
        chef.reset();
        jawU.turn(-gape, 0, 0);
        jawL.turn(gape, 0, 0);
        bind(chef, glowing);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y - 5.2 + 5.6 * up, z);
        GlStateManager.rotate(m.start * 37 % 360, 0, 1, 0);
        GlStateManager.scale(-.17f, -.17f, .17f);
        // Mouth to the ceiling.
        GlStateManager.rotate(-90, 1, 0, 0);
        chef.piece("head", glowing);
        GlStateManager.popMatrix();
        bind(mesh(), glowing);
    }

    static void piece(MobMesh of, String name, double x, double y, double z, float yaw, float tip, float size, boolean glowing) {
        if (size <= .01f) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        if (tip != 0) {
            GlStateManager.translate(0, .5, 0);
            GlStateManager.rotate(tip, .3f, 0, 1);
            GlStateManager.translate(0, -.5, 0);
        }
        stand(of, name, size, glowing);
        GlStateManager.popMatrix();
    }

    private static void stand(MobMesh of, String name, float size, boolean glowing) {
        float k = size / 8;
        GlStateManager.scale(-k, -k, k);
        GlStateManager.translate(0, -24, 0);
        of.draw(name, glowing);
    }

    /** Light in the air: from the lodge down to the floor along each beam, and under the one lamp that is left on. */
    private static void light(Mark m, float age, EntityRiftMob e, double x, double y, double z, double ox, double oy, double oz) {
        float after = age - m.ticks, k = Math.min(1, age / m.ticks), alpha = after > 0 ? Math.max(0, .38f * (1 - after / 7)) : .05f + .11f * k * k;
        if (alpha <= 0) return;
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double bx = m.x + ox, by = m.y + oy, bz = m.z + oz;
        if (m.look == Look.BEAM) {
            double r = Math.toRadians(m.yaw), fx = -Math.sin(r), fz = Math.cos(r), top = y + 6.5;
            for (int s = -1; s <= 1; s += 2) {
                double sx = fz * m.b * s, sz = -fx * m.b * s;
                // The sheet along each side of it, bright where it leaves the lamp.
                at(w, bx, top, bz, alpha * 1.2f);
                at(w, bx, top, bz, alpha * 1.2f);
                at(w, bx + fx * m.a + sx, by + .1, bz + fz * m.a + sz, alpha * .2f);
                at(w, bx + fx * 1.5 + sx, by + .1, bz + fz * 1.5 + sz, alpha * .5f);
            }
            at(w, bx + fz * m.b, by + .06, bz - fx * m.b, alpha);
            at(w, bx - fz * m.b, by + .06, bz + fx * m.b, alpha);
            at(w, bx + fx * m.a - fz * m.b, by + .06, bz + fz * m.a + fx * m.b, alpha * .6f);
            at(w, bx + fx * m.a + fz * m.b, by + .06, bz + fz * m.a - fx * m.b, alpha * .6f);
        } else {
            // Under the lamp, for as long as it matters.
            float on = after > 0 ? Math.max(0, 1 - after / 9) : Math.min(1, Math.max(0, age - 6) / 5);
            int n = 12;
            for (int i = 0; i < n; i++) {
                double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
                at(w, bx + Math.sin(a0) * .3, by + 3.1, bz + Math.cos(a0) * .3, .34f * on);
                at(w, bx + Math.sin(a1) * .3, by + 3.1, bz + Math.cos(a1) * .3, .34f * on);
                at(w, bx + Math.sin(a1) * m.a, by + .1, bz + Math.cos(a1) * m.a, .05f * on);
                at(w, bx + Math.sin(a0) * m.a, by + .1, bz + Math.cos(a0) * m.a, .05f * on);
                at(w, bx, by + .07, bz, .42f * on);
                at(w, bx, by + .07, bz, .42f * on);
                at(w, bx + Math.sin(a1) * m.a, by + .07, bz + Math.cos(a1) * m.a, .16f * on);
                at(w, bx + Math.sin(a0) * m.a, by + .07, bz + Math.cos(a0) * m.a, .16f * on);
            }
        }
        t.draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
    }

    private static void at(WorldRenderer w, double x, double y, double z, float alpha) {
        w.pos(x, y, z).color(255, 214, 140, (int) (255 * Math.max(0, Math.min(1, alpha)))).endVertex();
    }

    /** One of them gets out. */
    private static void lastBee(EntityRiftMob e, Anim a, double x, double y, double z) {
        float t = MobModel.seg(a.dead, .62f, 1), turn = t * 9;
        bee(x + MathHelper.sin(turn) * (.4 + 1.6 * t), y + 1.4 + 6 * t * t, z + MathHelper.cos(turn) * (.4 + 1.6 * t), turn * DEG + 90, -20, a.dead * 400, 1);
    }

    // ---- what flies

    /** True if this was one of the bosses', and has been drawn. */
    static boolean bolt(EntityRiftBolt e, double x, double y, double z, float partial) {
        if (e.style == EntityRiftBolt.Style.CYGNET) return SwanProps.bolt(e, x, y, z, partial);
        boolean letter = e.style == EntityRiftBolt.Style.LETTER;
        if (!letter && e.style != EntityRiftBolt.Style.BEE) return false;
        float t = e.ticksExisted + partial, yaw = (float) Math.atan2(e.motionX, e.motionZ) * DEG;
        y += e.height / 2;
        if (letter) {
            flying("letter", x, y - .1 + .08 * MathHelper.sin(t * .3f + e.getEntityId()), z, yaw + 180 + t * 21, 18 * MathHelper.sin(t * .4f + e.getEntityId()), 1);
        } else {
            double side = MathHelper.sin(t * .9f + e.getEntityId()) * .12;
            double flat = Math.sqrt(e.motionX * e.motionX + e.motionZ * e.motionZ);
            bee(x + side, y + .08 * MathHelper.cos(t * 1.1f + e.getEntityId()), z + side, yaw, (float) Math.atan2(e.motionY, flat) * -DEG, t, 1);
        }
        return true;
    }

    private static void bee(double x, double y, double z, float yaw, float pitch, float t, float size) {
        MobMesh.Part r = mesh().part("beewingR"), l = mesh().part("beewingL");
        r.rz = -.7f + .8f * MathHelper.sin(t * 2.7f);
        l.rz = -r.rz;
        flying("bee", x, y, z, yaw, pitch, size);
    }

    private static void flying(String name, double x, double y, double z, float yaw, float pitch, float size) {
        flying(mesh(), name, x, y, z, yaw, pitch, size);
    }

    static void flying(MobMesh m, String name, double x, double y, double z, float yaw, float pitch, float size) {
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableCull();
        GlStateManager.color(1, 1, 1, 1);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 200), sky);
        for (int pass = 0; pass < 2; pass++) {
            boolean glowing = pass == 1;
            if (glowing) {
                Draw.fullLight();
                GlStateManager.disableLighting();
            }
            bind(m, glowing);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(yaw + 180, 0, 1, 0);
            GlStateManager.rotate(-pitch, 1, 0, 0);
            stand(m, name, size, glowing);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.enableCull();
        GlStateManager.disableRescaleNormal();
    }

    // ---- announcements

    /**
     * What a loudspeaker is saying, written out over its head as it is said. It hangs above the fight rather than in front of it,
     * gets no bigger the closer you stand, and is only for those near enough to hear.
     */
    static void caption(EntityRiftMob e, double x, double y, double z, float partial, RenderManager m) {
        double far = Math.sqrt(x * x + y * y + z * z);
        if (far > 26 || ClientState.state == null) return;
        String line = Tannoy.line(e, ClientState.state.floor, Minecraft.getMinecraft().thePlayer.getName());
        float age = Tannoy.age(e) + partial, left = Tannoy.lasts(line) - age;
        if (left <= 0) return;
        float alpha = Math.min(1, age / 4) * Math.min(1, left / 12) * (float) Math.min(1, (26 - far) / 6);
        if (alpha < .04f) return;

        // Larger in a short window, where the letters would otherwise lose pixels.
        float s = .023f * MathHelper.clamp_float((float) far / 7, .5f, 2.2f) * MathHelper.clamp_float(720f / Minecraft.getMinecraft().displayHeight, 1, 1.5f);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + e.height + 1.4, z);
        RenderRiftBolt.faceCamera(m);
        GlStateManager.scale(-s, -s, s);
        Draw.fullLight();
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        List<String> rows = Draw.wrap(line, 150, 1);
        float wide = 0, top = -rows.size() * 10;
        for (String r : rows) wide = Math.max(wide, Draw.width(r, 1));
        Draw.rect(-wide / 2 - 5, top - 4, wide + 10, rows.size() * 10 + 6, Draw.argb(Draw.SOOT, .72f * alpha));
        Draw.rect(-wide / 2 - 5, top - 4, 2, rows.size() * 10 + 6, Draw.argb(City.VOICE, alpha));
        // Just in front of the band, or the two fight over the same place.
        GlStateManager.translate(0, 0, -.4f);
        int told = (int) (age * 1.6f);
        for (String r : rows) {
            if (told <= 0) break;
            Draw.text(r.substring(0, Math.min(told, r.length())), -wide / 2, top, 1, City.VOICE, alpha);
            told -= r.length();
            top += 10;
        }
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }
}
