package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.FloorLayout;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.GroundskeeperBrain;
import com.riftfall.entity.MobKind;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What the Groundskeeper does to its lawn. Grass stands up wherever a mark is going to be mown, and woods roll in on a jack. */
final class LawnProps {
    private static final int LINGER = 20, MAX = 24;

    private static final class Mark {
        Shape shape;
        int owner, start, ticks;
        double y;
        boolean second;
        /** x, height and z in the world, a number of its own, and how far along the lane. */
        float[] spots;
        double x0, z0;
    }

    private static final List<Mark> MARKS = new ArrayList<Mark>();
    private static MobMesh mesh;

    private LawnProps() {}

    static void clear() {
        MARKS.clear();
    }

    /** True if this one is the Groundskeeper's, whether or not anything grows on it. */
    static boolean mark(World w, EntityRiftBoss by, Shape.Type type, NBTTagCompound t) {
        if (by.kind != MobKind.GROUNDSKEEPER) return false;
        Mark m = new Mark();
        m.shape = new Shape(type, t.getDouble("x"), t.getDouble("z"), t.getFloat("a"), t.getFloat("b"), t.getFloat("yaw"));
        m.y = t.getDouble("y");
        m.owner = by.getEntityId();
        m.start = ClientState.tick;
        m.ticks = Math.max(1, t.getInteger("ticks"));
        m.second = by.phase() > 1;
        boolean lanes = type == Shape.Type.STRIPES || type == Shape.Type.CHECKS;
        if (type == Shape.Type.CONE) return true;
        if (lanes || type == Shape.Type.LINE && m.shape.b > 2) sow(w, m, by, lanes);
        if (MARKS.size() >= MAX) MARKS.remove(0);
        MARKS.add(m);
        return true;
    }

    private static void sow(World w, Mark m, EntityRiftMob by, boolean lanes) {
        Random r = new Random(m.start * 31L);
        double gap = lanes ? 1.45 : 1.05, x0 = m.shape.x, z0 = m.shape.z, reach = m.shape.a;
        if (lanes) {
            // As far as the lawn goes, from the middle of the room.
            x0 = middle(by.posX, ClientState.map == null ? 0 : ClientState.map.ox);
            z0 = middle(by.posZ, ClientState.map == null ? 0 : ClientState.map.oz);
            reach = 14.2;
        }
        m.x0 = m.shape.x;
        m.z0 = m.shape.z;
        double rad = Math.toRadians(m.shape.yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
        float[] s = new float[2000];
        int n = 0;
        for (double u = -reach; u <= reach; u += gap) for (double v = -reach; v <= reach && n < 400; v += gap) {
            double x = x0 + u + (r.nextDouble() - .5) * gap * .8, z = z0 + v + (r.nextDouble() - .5) * gap * .8;
            if (!m.shape.contains(x, z)) continue;
            double y = BossProps.floor(w, x, m.y, z);
            if (Math.abs(y - m.y) > .6) continue;
            s[n * 5] = (float) (x - m.x0);
            s[n * 5 + 1] = (float) (y - m.y);
            s[n * 5 + 2] = (float) (z - m.z0);
            s[n * 5 + 3] = r.nextFloat();
            s[n * 5 + 4] = (float) ((x - m.x0) * fx + (z - m.z0) * fz);
            n++;
        }
        m.spots = java.util.Arrays.copyOf(s, n * 5);
    }

    /** The middle of the room that something is in, one way or the other. */
    private static double middle(double at, int from) {
        return from + Math.floor((at - from) / FloorLayout.CELL) * FloorLayout.CELL + FloorLayout.CELL / 2 + .5;
    }

    static void draw(EntityRiftMob e, double x, double y, double z, float partial) {
        if (e.kind != MobKind.GROUNDSKEEPER || MARKS.isEmpty()) return;
        float now = ClientState.now();
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            if (now - m.start > m.ticks + LINGER || m.owner == e.getEntityId() && e.getHealth() <= 0) MARKS.remove(i);
        }
        if (mesh == null) mesh = new MobMesh("lawn_props");
        double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * partial), oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * partial), oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 150), sky);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableCull();
        for (int pass = 0; pass < 2; pass++) {
            boolean glowing = pass == 1;
            if (glowing) {
                Draw.fullLight();
                GlStateManager.disableLighting();
            }
            BossProps.bind(mesh, glowing);
            for (int i = 0; i < MARKS.size(); i++) {
                Mark m = MARKS.get(i);
                if (m.owner != e.getEntityId()) continue;
                float age = now - m.start;
                if (m.spots != null) grass(m, age, m.x0 + ox, m.y + oy, m.z0 + oz, glowing);
                else if (m.shape.type == Shape.Type.LINE) roll(m, age, ox, oy, oz, glowing);
                else if (m.shape.type == Shape.Type.CIRCLE) jack(m, age, m.shape.x + ox, m.y + oy, m.shape.z + oz, glowing);
            }
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.enableCull();
        GlStateManager.disableRescaleNormal();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    /** Comes up a little way while there is still time. In the lanes it all goes up at once; in front of the mower it waits for the reel. */
    private static void grass(Mark m, float age, double x, double y, double z, boolean glowing) {
        boolean mown = m.shape.type == Shape.Type.LINE;
        float after = age - m.ticks, run = GroundskeeperBrain.RUN[m.second ? 1 : 0];
        for (int i = 0; i + 4 < m.spots.length; i += 5) {
            float own = m.spots[i + 3], tip = .20f * Anim.ease(MobModel.seg(age, own * 9, own * 9 + 7)), high, lean;
            boolean flower = own > .86f;
            if (glowing && !flower) continue;
            if (mown) {
                // The same curve the brain drives by.
                float gone = m.spots[i + 4] / m.shape.a, u = MobModel.seg(after, 0, run), at = u * u * (3 - 2 * u);
                if (after > 0 && at > gone - .06f) continue;
                high = .30f + .28f * Anim.ease(MobModel.seg(age, own * 8, own * 8 + 12));
                high *= Anim.ease(MobModel.seg(age, own * 6, own * 6 + 5));
                lean = 9 * MathHelper.sin(age * .8f + own * 20) * MobModel.seg(age, m.ticks - 14, m.ticks);
            } else {
                float shoot = MobModel.spring(MobModel.seg(after, -1.5f, 1.5f)), cut = 1 - Anim.ease(MobModel.seg(after, 7 + own * 3, 12 + own * 3));
                high = (tip + (1.15f + own * .45f) * shoot) * cut;
                lean = (after < -1 ? 14 : 6) * MathHelper.sin(age * 2.1f + own * 30) * (after < -1 ? MobModel.seg(age, 0, m.ticks) : cut);
            }
            if (high < .03f) continue;
            BossProps.piece(mesh, flower ? "tuft3" : "tuft" + (int) (own * 97) % 3, x + m.spots[i], y + m.spots[i + 1], z + m.spots[i + 2], own * 1080, lean, high, glowing);
        }
    }

    /** Let go fourteen ticks before it gets there. It is biased, like all of them, and comes in on a curve. */
    private static void roll(Mark m, float age, double ox, double oy, double oz, boolean glowing) {
        float left = m.ticks - age;
        if (left > 14 || left < 0) return;
        float k = 1 - left / 14, len = m.shape.a;
        double rad = Math.toRadians(m.shape.yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
        for (int i = -1; i <= 1; i++) {
            float at = Math.max(0, k * (1 + .08f * i * i) - .10f * i * i), side = i * .72f * MathHelper.sin(at * 3.1416f) + i * .5f * at;
            double d = Math.min(len, 2 + (len - 2) * at), x = m.shape.x + fx * d + fz * side, z = m.shape.z + fz * d - fx * side;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + ox, m.y + oy + .55, z + oz);
            GlStateManager.rotate(180 - m.shape.yaw + i * 14, 0, 1, 0);
            GlStateManager.rotate((float) -d * 104, 1, 0, 0);
            GlStateManager.translate(0, -.55, 0);
            BossProps.piece(mesh, "wood", 0, 0, 0, 0, 0, 1.1f, glowing);
            GlStateManager.popMatrix();
        }
    }

    /** Lands where somebody was, hops twice, and sits there until it has company. */
    private static void jack(Mark m, float age, double x, double y, double z, boolean glowing) {
        float after = age - m.ticks, in = MobModel.seg(age, 0, 9);
        if (after < 0) {
            float hop = age < 9 ? 7 * (1 - in) : age < 14 ? .9f * MathHelper.sin((age - 9) / 5 * 3.14f) : 0;
            BossProps.piece(mesh, "jack", x, y + hop, z, age * 20, 0, 1.3f, glowing);
            return;
        }
        // And they all go everywhere.
        float out = 1 - (1 - MobModel.seg(after, 0, 12)) * (1 - MobModel.seg(after, 0, 12)), small = 1 - Anim.ease(MobModel.seg(after, 12, 19));
        for (int i = 0; i < 4; i++) {
            float a = i * 1.57f + m.start, d = .5f + 2.6f * out;
            BossProps.piece(mesh, i == 3 ? "jack" : "wood", x + MathHelper.sin(a) * d, y + 1.6f * MathHelper.sin(out * 3.14f), z + MathHelper.cos(a) * d, a * 57, out * 500, 1.1f * small, glowing);
        }
    }
}
