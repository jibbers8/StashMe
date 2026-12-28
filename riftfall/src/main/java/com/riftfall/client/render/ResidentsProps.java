package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.opengl.GL11;

/**
 * What the Residents' Association does to the room: springs through the carpet of a sixth of it, a sleeve that reaches under the rug,
 * the walls of their own flats going up and down again, and a spare bed. The body asks here which way it is pointing.
 */
final class ResidentsProps {
    private static final int LINGER = 22, MAX = 80;

    private static final class Mark {
        Shape.Type type;
        int owner, start, ticks;
        double x, y, z;
        float a, b, yaw;
        /** x and z from the middle, the height of the floor there, and a number of its own. */
        float[] spots;

        boolean wall() {
            return type == Shape.Type.CONE && b < 12;
        }
    }

    private static final List<Mark> MARKS = new ArrayList<Mark>();
    private static MobMesh mesh;

    private ResidentsProps() {}

    static void clear() {
        MARKS.clear();
    }

    private static MobMesh mesh() {
        return mesh != null ? mesh : (mesh = new MobMesh("residents_props"));
    }

    static void mark(World w, EntityRiftBoss by, NBTTagCompound t) {
        Shape.Type[] types = Shape.Type.values();
        int type = t.getInteger("t");
        if (type < 0 || type >= types.length) return;
        Mark m = new Mark();
        m.type = types[type];
        m.owner = by.getEntityId();
        m.start = ClientState.tick;
        m.ticks = Math.max(1, t.getInteger("ticks"));
        m.x = t.getDouble("x");
        m.y = t.getDouble("y");
        m.z = t.getDouble("z");
        m.a = t.getFloat("a");
        m.b = t.getFloat("b");
        m.yaw = t.getFloat("yaw");
        Random r = new Random((long) (m.x * 31 + m.z * 57 + m.yaw * 13) + m.start);
        if (m.type == Shape.Type.CONE && m.a > 8) {
            if (m.wall()) {
                m.spots = new float[11 * 4];
                for (int i = 0; i < 11; i++) spot(w, m, i, 0, 3.2f + i * 1.32f, r.nextFloat());
            } else {
                m.spots = new float[22 * 4];
                // Evenly spread, so that nowhere in it looks like a gap: one, two, three, and so on across as it gets wider.
                int n = 0;
                for (int row = 0; row < 6; row++) {
                    int wide = Math.min(5, 2 + (row + 1) / 2);
                    for (int i = 0; i < wide && n < 22; i++, n++) spot(w, m, n, ((i + .5f) / wide - .5f) * 52 + (r.nextFloat() - .5f) * 7, 3.6f + row * 2.1f + (r.nextFloat() - .5f), r.nextFloat());
                }
            }
        } else if (m.type == Shape.Type.LINE) {
            m.spots = new float[26 * 4];
            for (int i = 0; i < 26; i++) spot(w, m, i, 0, 2.2f + i * .9f, r.nextFloat());
        } else {
            m.spots = new float[4];
            spot(w, m, 0, 0, 0, r.nextFloat());
        }
        if (MARKS.size() >= MAX) MARKS.remove(0);
        MARKS.add(m);
    }

    private static void spot(World w, Mark m, int i, float turn, float out, float own) {
        double a = Math.toRadians(m.yaw + turn);
        float dx = (float) (-Math.sin(a) * out), dz = (float) (Math.cos(a) * out);
        m.spots[i * 4] = dx;
        m.spots[i * 4 + 1] = dz;
        m.spots[i * 4 + 2] = (float) (BossProps.floor(w, m.x + dx, m.y, m.z + dz) - m.y);
        m.spots[i * 4 + 3] = own;
    }

    /** Ticks since the nearest reach (or kick) of the member facing this way lands, less than nothing before it does. 99 for none. */
    static float reaching(EntityRiftMob e, float yaw, boolean kick) {
        float best = 99, now = ClientState.now();
        for (int i = 0; i < MARKS.size(); i++) {
            Mark m = MARKS.get(i);
            if (m.owner != e.getEntityId() || kick != (m.type == Shape.Type.CONE && m.a < 8) || !kick && m.type != Shape.Type.LINE) continue;
            if (Math.abs(MathHelper.wrapAngleTo180_float(m.yaw - yaw)) > 30.01f) continue;
            float t = now - m.start - m.ticks;
            if (Math.abs(t) < Math.abs(best)) best = t;
        }
        return best;
    }

    /** The turn from the way a member faces to where they are reaching, in degrees. */
    static float aside(EntityRiftMob e, float yaw) {
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            float by = MathHelper.wrapAngleTo180_float(m.yaw - yaw);
            if (m.owner == e.getEntityId() && m.type == Shape.Type.LINE && Math.abs(by) <= 30.01f) return by;
        }
        return 0;
    }

    // ---- drawing

    static void draw(EntityRiftMob e, double x, double y, double z, float partial) {
        float now = ClientState.now();
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            if (now - m.start > m.ticks + LINGER || m.owner == e.getEntityId() && e.getHealth() <= 0) MARKS.remove(i);
        }
        if (MARKS.isEmpty()) return;
        double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * partial), oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * partial), oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
        float block = OpenGlHelper.lastBrightnessX, sky = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(block, 170), sky);
        GlStateManager.color(1, 1, 1, 1);
        // Some of it is stretched one way and not another.
        GL11.glEnable(GL11.GL_NORMALIZE);
        GlStateManager.disableCull();
        BossProps.bind(mesh(), false);
        for (int i = 0; i < MARKS.size(); i++) {
            Mark m = MARKS.get(i);
            if (m.owner == e.getEntityId()) pieces(m, now - m.start, m.x + ox, m.y + oy, m.z + oz);
        }
        GlStateManager.enableCull();
        GL11.glDisable(GL11.GL_NORMALIZE);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    /** One piece with its front the way yaw goes, standing on the floor. */
    static void piece(MobMesh of, String name, double x, double y, double z, float yaw, float size, boolean glowing) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180 - yaw, 0, 1, 0);
        stand(of, name, size, glowing);
        GlStateManager.popMatrix();
    }

    /** At the origin, whatever place it was given in the drawing to keep it out of the shade of the others. */
    static void stand(MobMesh of, String name, float size, boolean glowing) {
        float k = size / 8;
        GlStateManager.scale(-k, -k, k);
        of.piece(name, glowing);
    }

    private static float ease(float t) {
        return Anim.ease(Math.max(0, Math.min(1, t)));
    }

    private static void pieces(Mark m, float age, double x, double y, double z) {
        float after = age - m.ticks;
        float[] s = m.spots;
        switch (m.type) {
            case CONE:
                if (m.a < 8) return;
                if (m.wall()) walls(m, after, x, y, z);
                else springs(m, age, after, x, y, z);
                return;
            case LINE: sleeve(m, age, after, x, y, z); return;
            case CIRCLE: if (m.a < 3) bed(m, age, after, x, y, z); return;
            default:
        }
    }

    /** They tremble under the carpet from the moment it is marked, and all come through it at once. */
    private static void springs(Mark m, float age, float after, double x, double y, double z) {
        float[] s = m.spots;
        for (int i = 0; i + 3 < s.length; i += 4) {
            float own = s[i + 3], late = after - own * 1.6f, up;
            if (after < 0) up = Math.min(.13f, age / 60) + .05f * Math.max(0, MathHelper.sin(age * (.9f + age / m.ticks) + own * 9));
            else {
                float t = Math.max(0, late);
                up = .15f + .85f * MobModel.spring(t / 4) + .22f * MathHelper.sin(t * 1.5f) * Math.max(0, 1 - t / 11);
                up *= 1 - ease((t - 9) / 8);
            }
            if (up <= .01f) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + s[i], y + s[i + 2] - .1, z + s[i + 1]);
            GlStateManager.rotate(own * 360, 0, 1, 0);
            GlStateManager.rotate(after > 0 ? 14 * MathHelper.sin(after * 1.1f + own * 6) * Math.max(0, 1 - after / 14) : 0, 1, 0, 0);
            GlStateManager.scale(1, Math.max(.05f, up), 1);
            stand(mesh(), "spring", 1.25f + own * .5f, false);
            GlStateManager.popMatrix();
        }
    }

    /** A party wall, that stands up on its bottom edge and lies down again on the other side. */
    private static void walls(Mark m, float after, double x, double y, double z) {
        float[] s = m.spots;
        for (int i = 0; i + 3 < s.length; i += 4) {
            float own = s[i + 3], late = after - i * .12f, tip = late < 0 ? 86 * (1 - MobModel.in(MobModel.seg(late, -7, 0))) : -88 * MobModel.in(MobModel.seg(late, 2.5f, 7.5f)), show = ease((late + 8) / 3) * (1 - ease((after - 9) / 5));
            if (show <= .01f) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + s[i], y + s[i + 2] + .03, z + s[i + 1]);
            // Its face goes ahead of it round the room.
            GlStateManager.rotate(-(m.yaw + 90), 0, 1, 0);
            GlStateManager.rotate(tip, 1, 0, 0);
            GlStateManager.scale(1, show, 1);
            stand(mesh(), "wall" + Math.floorMod(i / 4 + (int) (m.yaw / 15), 3), 1.32f, false);
            GlStateManager.popMatrix();
        }
    }

    private static void sleeve(Mark m, float age, float after, double x, double y, double z) {
        float[] s = m.spots;
        int n = s.length / 4;
        // Feels about at the edge of the settee, then all of it at once, then back in with whatever it has got.
        float far = after < -2 ? 1 + .6f * MathHelper.sin(age * .5f) : after < 1 ? 1 + (n - 2) * MobModel.seg(after, -2, 1) : 1 + (n - 2) * (1 - ease((after - 3) / 12));
        if (after > 15) return;
        float grip = after < 1 ? 0 : ease((after - 1) / 2);
        for (int k = 0; k < n && k < far; k++) {
            int i = k * 4;
            double up = .16 * MathHelper.sin(k * .9f - age * .7f) - (after < -2 ? .1 : 0);
            piece(mesh(), "sleeve", x + s[i], y + s[i + 2] + up - .1, z + s[i + 1], m.yaw, .98f, false);
        }
        int i = Math.min(n - 1, (int) far) * 4;
        double out = 2.2 + far * .9, a = Math.toRadians(m.yaw);
        for (int f = 0; f < 4; f++) {
            MobMesh.Part p = mesh().part("grab" + f), tip = mesh().part("tip" + f);
            p.rx = p.rz = tip.rx = 0;
            float curl = .1f + 1.05f * grip + (after < -2 ? .25f * MathHelper.sin(age * .8f + f) : 0);
            p.turn(-.5f * (1 - grip) + curl * .6f, 0, 0);
            tip.turn(curl, 0, 0);
        }
        piece(mesh(), "grab", x - Math.sin(a) * out, y + s[i + 2], z + Math.cos(a) * out, m.yaw, 1.3f, false);
    }

    /** Folds out of the floor under somebody and shuts. */
    private static void bed(Mark m, float age, float after, double x, double y, double z) {
        float[] s = m.spots;
        float up = ease(age / 9) * (1 - ease((after - 9) / 8)), shut = MobModel.in(MobModel.seg(after, -4, 0)) * (1 - ease((after - 7) / 6));
        if (up <= .01f) return;
        MobMesh.Part p = mesh().part("pillow");
        p.rx = p.y = 0;
        p.turn(.35f + 1.5f * shut, 0, 0).move(0, -2 * shut, 0);
        piece(mesh(), "bed", x, y + s[2] - 1 + up * (.72 + .5 * shut), z, s[3] * 360, .98f, false);
    }
}
