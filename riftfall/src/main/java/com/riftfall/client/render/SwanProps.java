package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.Shape;
import com.riftfall.entity.BossBrain;
import com.riftfall.entity.EntityRiftBolt;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.SwanBrain;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What the Swan does to the floor: water thrown up, feathers left standing in it, and the small ones coming along behind in a line. */
final class SwanProps {
    private static final int LINGER = 18, MAX = 60, FILE = 5;
    private static final float DEG = 57.29578f;

    private enum Look { FEATHERS, WAKE, FILE, STAB, RUNWAY, WASH, WHIRL, RING }

    private static final class Mark {
        Look look;
        boolean second;
        int owner, start, ticks;
        double x, y, z;
        float a, b, yaw;
        /** x and z from the middle, how high the floor is there, and a number of its own. */
        float[] spots;
    }

    private static final List<Mark> MARKS = new ArrayList<Mark>();
    private static MobMesh mesh;

    private SwanProps() {}

    static void clear() {
        MARKS.clear();
    }

    private static MobMesh mesh() {
        return mesh != null ? mesh : (mesh = new MobMesh("swan_props"));
    }

    static void mark(World w, NBTTagCompound t, EntityRiftBoss by) {
        Shape.Type[] types = Shape.Type.values();
        int type = t.getInteger("t");
        if (type < 0 || type >= types.length) return;
        Mark m = new Mark();
        m.owner = by.getEntityId();
        m.second = by.phase() > 1;
        m.start = ClientState.tick;
        m.ticks = Math.max(1, t.getInteger("ticks"));
        m.x = t.getDouble("x");
        m.y = t.getDouble("y");
        m.z = t.getDouble("z");
        m.a = t.getFloat("a");
        m.b = t.getFloat("b");
        m.yaw = t.getFloat("yaw");
        Random r = new Random(m.start * 31L + (long) (m.yaw * 7));
        switch (types[type]) {
            case CONE:
                if (m.b < 80) return;
                m.look = Look.FEATHERS;
                m.spots = new float[17 * 4];
                for (int i = 0; i < 17; i++) polar(w, m, i, m.yaw + (r.nextFloat() - .5f) * 160, 3 + 5.6f * MathHelper.sqrt_float(r.nextFloat()), r.nextFloat());
                break;
            case ARC:
                m.look = (t.getInteger("color") & 0xFFFFFF) == SwanBrain.CYGNETS ? Look.FILE : Look.WAKE;
                // How high the floor is along it.
                m.spots = new float[9 * 4];
                for (int i = 0; i < 9; i++) polar(w, m, i, m.yaw + Math.signum(m.a) * (i / 8f * 2 - 1) * Shape.BEND, Math.abs(m.a), r.nextFloat());
                break;
            case LINE: {
                m.look = m.b > 2 ? Look.RUNWAY : m.b > 1.3f ? Look.WASH : Look.STAB;
                int n = Math.max(1, (int) (m.a / 1.5f));
                m.spots = new float[n * 4];
                double a = Math.toRadians(m.yaw), fx = -Math.sin(a), fz = Math.cos(a);
                for (int i = 0; i < n; i++) spot(w, m, i, (float) (fx * (i + .5) * 1.5), (float) (fz * (i + .5) * 1.5), r.nextFloat());
                break;
            }
            case CIRCLE:
            default: {
                m.look = types[type] == Shape.Type.RING ? Look.RING : Look.WHIRL;
                m.spots = new float[20 * 4];
                for (int i = 0; i < 20; i++) polar(w, m, i, i * 18, m.look == Look.RING ? (m.a + m.b) / 2 : m.a * .7f, r.nextFloat());
            }
        }
        if (MARKS.size() >= MAX) MARKS.remove(0);
        MARKS.add(m);
    }

    private static void polar(World w, Mark m, int i, float yaw, float out, float own) {
        double a = Math.toRadians(yaw);
        spot(w, m, i, (float) (-Math.sin(a) * out), (float) (Math.cos(a) * out), own);
    }

    private static void spot(World w, Mark m, int i, float dx, float dz, float own) {
        m.spots[i * 4] = dx;
        m.spots[i * 4 + 1] = dz;
        m.spots[i * 4 + 2] = (float) (BossProps.floor(w, m.x + dx, m.y, m.z + dz) - m.y);
        m.spots[i * 4 + 3] = own;
    }

    static void draw(EntityRiftMob e, Anim a, double x, double y, double z, float partial) {
        float now = ClientState.now();
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            if (now - m.start > m.ticks + LINGER || m.owner == e.getEntityId() && e.getHealth() <= 0) MARKS.remove(i);
        }
        float change = BossModel.since(a, BossBrain.CHANGE, BossBrain.CHANGE_TICKS + 20);
        if (MARKS.isEmpty() && change < 12) return;
        double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * partial), oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * partial), oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 176), sky);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableRescaleNormal();
        for (int pass = 0; pass < 2; pass++) {
            boolean glowing = pass == 1;
            if (glowing) {
                Draw.fullLight();
                GlStateManager.disableLighting();
            }
            BossProps.bind(mesh(), glowing);
            for (int i = 0; i < MARKS.size(); i++) if (MARKS.get(i).owner == e.getEntityId()) pieces(MARKS.get(i), now - MARKS.get(i).start, ox, oy, oz, glowing);
            if (change >= 12) shards(change, x, y, z, glowing);
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.disableRescaleNormal();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void piece(String name, double x, double y, double z, float yaw, float tip, float size, boolean glowing) {
        BossProps.piece(mesh(), name, x, y, z, yaw, tip, size, glowing);
    }

    /** Up in three ticks and down again in nine. */
    private static float gush(float after) {
        return after < 0 || after > 13 ? 0 : after < 3 ? after / 3 : 1 - Anim.ease((after - 3) / 10);
    }

    private static void pieces(Mark m, float age, double ox, double oy, double oz, boolean glowing) {
        float after = age - m.ticks, s[] = m.spots;
        double x = m.x + ox, y = m.y + oy, z = m.z + oz;
        switch (m.look) {
            case FEATHERS:
                if (after < 0) return;
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float own = s[i + 3], g = gush(after - own * 2);
                    if (i % 16 == 0) piece("splash", x + s[i], y + s[i + 2] - 1.2 * (1 - g), z + s[i + 1], own * 360, 0, .85f * g, glowing);
                    else piece(m.second ? "quill2" : "quill", x + s[i], y + s[i + 2] - .3 - 2 * Anim.ease(MobModel.seg(after, 11, 18)), z + s[i + 1], own * 720, (own - .5f) * 50 + 12 * MathHelper.sin(after * 1.9f) * Math.max(0, 1 - after / 8), .95f * Math.min(1, after / 2), glowing);
                }
                return;
            case WAKE:
                // Thrown up on both sides as it goes by.
                for (int i = 0; i < 9; i++) {
                    float g = gush(after - (i / 8f - .5f) * 7), f = 1 + (i % 2 == 0 ? 1 : -1) * m.b * .85f / Math.abs(m.a);
                    if (g > 0) piece(i % 3 == 0 ? "splash" : "spray", x + s[i * 4] * f, y + s[i * 4 + 2] - .8 * (1 - g), z + s[i * 4 + 1] * f, s[i * 4 + 3] * 360, 0, (.6f + .5f * s[i * 4 + 3]) * g, glowing);
                }
                return;
            case FILE:
                file(m, after, x, y, z, glowing);
                return;
            case STAB:
                for (int i = 2; i * 4 < s.length; i++) {
                    float g = gush(after - i * .3f);
                    if (g > 0) piece(i * 4 + 4 >= s.length ? "splash" : "spray", x + s[i * 4], y + s[i * 4 + 2] - .6 * (1 - g), z + s[i * 4 + 1], s[i * 4 + 3] * 360, 0, (i * 4 + 4 >= s.length ? 1.1f : .7f) * g, glowing);
                }
                return;
            case RUNWAY:
            case WASH: {
                double a = Math.toRadians(m.yaw), side = m.look == Look.RUNWAY ? m.b * .8 : 0;
                for (int i = 0; i * 4 < s.length; i++) {
                    float g = gush(after - i * (m.look == Look.RUNWAY ? .8f : .4f));
                    if (g <= 0) continue;
                    for (int k = -1; k <= (side > 0 ? 1 : -1); k += 2) piece(side > 0 ? "splash" : "curl", x + s[i * 4] + Math.cos(a) * side * k, y + s[i * 4 + 2] - 1.2 * (1 - g), z + s[i * 4 + 1] + Math.sin(a) * side * k, side > 0 ? s[i * 4 + 3] * 360 : m.yaw, 0, 1.3f * g, glowing);
                }
                return;
            }
            case WHIRL:
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float own = s[i + 3], g = gush(after - own * 2);
                    if (after >= 0) piece("splash", x + s[i], y + s[i + 2] - 2 * (1 - g), z + s[i + 1], own * 360, 0, 1.7f * g, glowing);
                    else {
                        // Round and in, faster the nearer it gets.
                        float k = MobModel.frac(own + age * .022f), out = m.a * (1.6f - 1.35f * k), turn = i * .4f + own * 3 + age * .05f + k * k * 5, big = Math.min(1, age / 10) * MathHelper.sin(k * 3.14f);
                        piece("curl", x - Math.sin(turn) * out, y, z + Math.cos(turn) * out, turn * DEG + 90, 0, .9f * big, glowing);
                    }
                }
                return;
            default:
                // One wave going out through where the ring is drawn.
                for (int i = 0; i + 3 < s.length; i += 4) {
                    float k = MobModel.seg(after, -5, 7), g = MathHelper.sin(k * 3.14f), f = (m.a + (m.b - m.a) * k) / ((m.a + m.b) / 2);
                    if (g > 0) piece("curl", x + s[i] * f, y + s[i + 2] - .5 * (1 - g), z + s[i + 1] * f, i / 4 * 18 - 90, 0, 2.1f * g, glowing);
                }
        }
    }

    /** One line of them over however many bends there are. Each bend draws the ones that are on it. */
    private static void file(Mark m, float after, double x, double y, double z, boolean glowing) {
        float r = Math.abs(m.a), each = Math.max(5, Math.round(r * 2 * Shape.BEND / DEG / SwanBrain.PACE)), apart = 1.25f / (r * 2 * Shape.BEND / DEG);
        for (int i = 0; i < FILE; i++) {
            float u = after / each + .5f + (FILE / 2 - i) * apart;
            if (u < 0 || u >= 1) continue;
            double a = Math.toRadians(m.yaw + Math.signum(m.a) * (u * 2 - 1) * Shape.BEND);
            float t = ClientState.now() + i * 5, up = m.spots[Math.min(8, Math.round(u * 8)) * 4 + 2], wag = MathHelper.sin(t * .9f);
            pose(t);
            piece(i % 2 == 1 || !m.second ? "cygnet" : "cygnet2", x - Math.sin(a) * r, y + up + .12 * Math.abs(wag), z + Math.cos(a) * r, (float) a * DEG + 90 * Math.signum(m.a) + 180 + 8 * wag, 0, 1.25f, glowing);
        }
    }

    private static void pose(float t) {
        mesh().reset();
        for (String n : new String[]{"cygnet", "cygnet2"}) {
            mesh().part(n + "_head").turn(.12f * MathHelper.sin(t * .5f), .2f * MathHelper.sin(t * .23f), 0);
            mesh().part(n + "_footR").turn(t * .8f, 0, 0);
            mesh().part(n + "_footL").turn(t * .8f + .6f, 0, 0);
        }
    }

    /** What was round the outside of it, all over the room. */
    private static void shards(float t, double x, double y, double z, boolean glowing) {
        for (int i = 0; i < 22; i++) {
            float at = i < 9 ? 14 + i * 3.6f : BossBrain.CHANGE_BLOW - 1, k = t - at;
            if (k < 0 || k > 34) continue;
            double a = i * 2.4, out = .8 + k * (i < 9 ? .10 : .34 + i % 4 * .07);
            double up = 2.4 + i % 5 * .8 + k * .16 - k * k * .021;
            float rest = up < 0 ? 1 : 0, own = i * .618f % 1;
            if (up < 0) {
                // Slides a little way and stays there.
                double fell = (.16 + Math.sqrt(.0256 + .084 * (2.4 + i % 5 * .8))) / .042;
                out = .8 + fell * (i < 9 ? .10 : .34 + i % 4 * .07) + Math.min(6, k - fell) * .04;
                up = 0;
                k = (float) fell;
            }
            piece("shard" + i % 3, x + Math.sin(a) * out, y + up, z + Math.cos(a) * out, own * 360 + k * 9, rest > 0 ? 78 : k * 23, 1.3f * (1 - MobModel.seg(t - at, 26, 34)), glowing);
        }
    }

    static boolean bolt(EntityRiftBolt e, double x, double y, double z, float partial) {
        float t = e.ticksExisted + partial;
        pose(t);
        BossProps.flying(mesh(), "cygnet2", x, y - .1 + .16 * Math.abs(MathHelper.sin(t * .8f)), z, (float) Math.atan2(e.motionX, e.motionZ) * DEG + 9 * MathHelper.sin(t * .8f), 0, 1.35f);
        return true;
    }
}
