package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** What the Pump has under the floor: eight mains that show every beat go by, and whatever comes up wherever a mark lands. */
final class PumpProps {
    private static final int LINGER = 9, MAX = 24, MAINS = 8, LONG = 11;
    /** Blocks from the middle to the first length of main, and how many of them the pressure covers in a tick. */
    private static final float FROM = 3.6f, FAST = .85f;

    private static final class Mark {
        int owner, start, ticks;
        double x, y, z;
        /** x, height and z from the middle, and a number of its own. */
        float[] spots;
    }

    private static final List<Mark> MARKS = new ArrayList<Mark>();
    private static MobMesh mesh;
    /** Where the three mouths were pointing, where they are going to, and since when. */
    private static float was, aim;
    private static int since = -1000;
    /** The floor along each main, and which pump that was. */
    private static final float[] FLOOR = new float[MAINS * LONG];
    private static int laid = -1;

    private PumpProps() {}

    static void clear() {
        MARKS.clear();
        laid = -1;
    }

    static boolean mark(World w, EntityRiftBoss by, Shape.Type type, NBTTagCompound t) {
        if (by.kind != MobKind.PUMP) return false;
        Shape s = new Shape(type, t.getDouble("x"), t.getDouble("z"), t.getFloat("a"), t.getFloat("b"), t.getFloat("yaw"));
        if (type == Shape.Type.CONE && s.b < 40 && since != ClientState.tick) {
            was = aim();
            // Any of the three will do for any of the marks.
            aim = was + MathHelper.wrapAngleTo180_float((s.yaw - was) * 3) / 3;
            since = ClientState.tick;
        }
        Mark m = new Mark();
        m.owner = by.getEntityId();
        m.start = ClientState.tick;
        m.ticks = Math.max(1, t.getInteger("ticks"));
        m.x = s.x;
        m.y = t.getDouble("y");
        m.z = s.z;
        Random r = new Random(m.start * 31L + (int) s.yaw);
        float[] f = new float[2400];
        int n = 0;
        for (float d = 3.3f; d < 16; d += 1.55f) {
            int round = Math.round(d * 6.283f / 1.9f);
            for (int i = 0; i < round && n < 600; i++) {
                double a = (i + r.nextDouble() * .7) * 6.2832 / round, q = d + (r.nextDouble() - .5) * .9, dx = Math.sin(a) * q, dz = Math.cos(a) * q;
                if (!s.contains(m.x + dx, m.z + dz)) continue;
                double y = BossProps.floor(w, m.x + dx, m.y, m.z + dz) - m.y;
                if (Math.abs(y) > .6) continue;
                f[n * 4] = (float) dx;
                f[n * 4 + 1] = (float) y;
                f[n * 4 + 2] = (float) dz;
                f[n++ * 4 + 3] = r.nextFloat();
            }
        }
        m.spots = Arrays.copyOf(f, n * 4);
        if (MARKS.size() >= MAX) MARKS.remove(0);
        MARKS.add(m);
        return true;
    }

    /** Which way the first mouth points, going round as on a map. */
    static float aim() {
        return was + (aim - was) * MobModel.spring(MobModel.seg(ClientState.now(), since, since + 7));
    }

    static void draw(EntityRiftMob e, Anim a, double x, double y, double z, float partial) {
        if (e.kind != MobKind.PUMP) return;
        float now = ClientState.now();
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            // Whatever was on its way when it stopped never arrives.
            if (now - m.start > m.ticks + LINGER || m.owner == e.getEntityId() && e.getHealth() <= 0 && now - m.start < m.ticks) MARKS.remove(i);
        }
        if (mesh == null) mesh = new MobMesh("pump_props");
        double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * partial), oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * partial), oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        // Enough to see them by in a dark room.
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 200), sky);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableCull();
        BossProps.bind(mesh, false);
        mains((EntityRiftBoss) e, a, x, y, z, partial, false);
        Draw.fullLight();
        GlStateManager.disableLighting();
        BossProps.bind(mesh, true);
        mains((EntityRiftBoss) e, a, x, y, z, partial, true);
        for (int i = 0; i < MARKS.size(); i++) {
            Mark m = MARKS.get(i);
            if (m.owner == e.getEntityId()) jets(m, now - m.start, m.x + ox, m.y + oy, m.z + oz);
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.enableCull();
        GlStateManager.disableRescaleNormal();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    /** It weeps through first, a little and then more. Then it all comes up. */
    private static void jets(Mark m, float age, double x, double y, double z) {
        float after = age - m.ticks;
        for (int i = 0; i + 3 < m.spots.length; i += 4) {
            float px = m.spots[i], py = m.spots[i + 1], pz = m.spots[i + 2], own = m.spots[i + 3];
            if (after < 0) {
                float from = own * m.ticks * .6f, wet = MobModel.seg(age, from, from + 7);
                BossProps.piece(mesh, "weep", x + px, y + py, z + pz, own * 1080, 0, wet * (.7f + .5f * own + .25f * MathHelper.sin(age * .9f + own * 20)), true);
                continue;
            }
            // Out from the middle, so that it goes off like a wave and not like a floor.
            float t = after - .10f * MathHelper.sqrt_float(px * px + pz * pz) - own * .8f;
            if (t < 0) continue;
            float low = 1 - MobModel.seg(t, 0, 2), gone = MobModel.seg(t, 2, 6.5f), size = (1.3f + .9f * own) * (1 - low * low) * (1 - gone);
            // Low about your own feet, because the next mark is already under them.
            double ex = x + px, ez = z + pz;
            size *= .4f + .6f * MobModel.seg((float) Math.sqrt(ex * ex + ez * ez), 2, 8);
            BossProps.piece(mesh, "jet" + (int) (own * 97) % 3, x + px, y + py - .3 * gone, z + pz, own * 1080 + t * 9, 5 * MathHelper.sin(own * 50), size, true);
        }
    }

    private static void mains(EntityRiftBoss e, Anim a, double x, double y, double z, float partial, boolean glowing) {
        if (laid != e.getEntityId()) lay(e);
        float beat = e.beatAt < 0 ? 1000 : e.ticksExisted + partial - e.beatAt, at = FROM - 1 + beat * FAST;
        for (int k = 0; k < MAINS; k++) {
            float yaw = e.rotationYaw + 22.5f + k * 45, rad = yaw * MobModel.PI / 180, fx = -MathHelper.sin(rad), fz = MathHelper.cos(rad);
            if (glowing) {
                int i = Math.round(at - FROM);
                if (i < 0 || i >= LONG || Float.isNaN(FLOOR[k * LONG + i])) continue;
                float fade = 1 - MobModel.seg(at, FROM + LONG - 3, FROM + LONG);
                BossProps.piece(mesh, "bulge", x + fx * at, y + FLOOR[k * LONG + i], z + fz * at, yaw, 0, (e.hushed ? .55f : 1.15f) * fade, true);
                continue;
            }
            for (int i = 0; i < LONG && !Float.isNaN(FLOOR[k * LONG + i]); i++) {
                // They come up one length after another, and go back the same way.
                float d = FROM + i, out = MobModel.spring(MobModel.seg(a.arrive, .10f + i * .035f, .18f + i * .035f)) * (1 - MobModel.ease(MobModel.seg(a.dead, .74f - i * .03f, .84f - i * .03f)));
                if (out < .02f) break;
                boolean last = i == LONG - 1 || Float.isNaN(FLOOR[k * LONG + i + 1]);
                BossProps.piece(mesh, last ? "end" : i == 0 || i == 4 ? "main0" : i < 7 ? "main1" : "main2", x + fx * d, y + FLOOR[k * LONG + i] - .5 * (1 - Math.min(1, out)), z + fz * d, yaw, 0, 1, false);
            }
        }
    }

    private static void lay(EntityRiftMob e) {
        // Not until it is where it is going to be.
        if (e.arriving > 0 && e.kind.arrive - e.arriving < 6) {
            Arrays.fill(FLOOR, Float.NaN);
            return;
        }
        laid = e.getEntityId();
        for (int k = 0; k < MAINS; k++) {
            double rad = Math.toRadians(e.rotationYaw + 22.5 + k * 45);
            boolean stop = false;
            for (int i = 0; i < LONG; i++) {
                double d = FROM + i, h = BossProps.floor(e.worldObj, e.posX - Math.sin(rad) * d, e.posY, e.posZ + Math.cos(rad) * d) - e.posY;
                stop |= Math.abs(h) > .3;
                FLOOR[k * LONG + i] = stop ? Float.NaN : (float) h;
            }
        }
    }
}
