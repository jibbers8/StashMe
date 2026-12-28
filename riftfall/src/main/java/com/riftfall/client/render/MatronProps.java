package com.riftfall.client.render;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MatronBrain;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** What Matron does to the floor: gold stars where she has patted it, a quilt, and whoever she has grown walking about on it. */
final class MatronProps {
    private static final int LINGER = 26, MAX = 90;
    private static final float DEG = 57.29578f, RAD = 1 / DEG;

    enum Look { PAT, SPOKE, FOLD, FOUND }

    static final class Mark {
        Look look;
        int owner, start, ticks, seq;
        double x, y, z;
        float a, b, yaw;
    }

    /** The whole way one of them goes, put together out of the marks for each stretch of it. */
    private static final class Road {
        int owner, start, ticks;
        /** Whether it is on its way back, and whether it will be. */
        boolean back, again;
        final List<Mark> parts = new ArrayList<Mark>();
        double endX, endY, endZ;
        AbstractClientPlayer who;
    }

    private static final List<Mark> MARKS = new ArrayList<Mark>();
    private static final List<Road> ROADS = new ArrayList<Road>();
    private static final ModelPlayer WIDE = new ModelPlayer(0, false), SLIM = new ModelPlayer(0, true);
    /** The model keeps whatever scale it is first drawn at, so it is only ever drawn at this one. */
    private static final float UNIT = .0625f;
    private static MobMesh mesh;
    private static int seq;

    private MatronProps() {}

    static void clear() {
        MARKS.clear();
        ROADS.clear();
    }

    static List<Mark> marks() {
        return MARKS;
    }

    private static MobMesh mesh() {
        return mesh != null ? mesh : (mesh = new MobMesh("matron_props"));
    }

    static void mark(World w, NBTTagCompound t, EntityRiftBoss by) {
        Shape.Type[] types = Shape.Type.values();
        int type = t.getInteger("t"), color = t.getInteger("color") & 0xFFFFFF;
        if (type < 0 || type >= types.length) return;
        Mark m = new Mark();
        m.owner = by.getEntityId();
        m.start = ClientState.tick;
        m.ticks = Math.max(1, t.getInteger("ticks"));
        m.x = t.getDouble("x");
        m.y = t.getDouble("y");
        m.z = t.getDouble("z");
        m.a = t.getFloat("a");
        m.b = t.getFloat("b");
        m.yaw = t.getFloat("yaw");
        if (color == MatronBrain.COPY || color == MatronBrain.BACK) {
            road(w, m, types[type], color == MatronBrain.BACK, by.phase() > 1);
            return;
        }
        if (color == MatronBrain.MOBILE) m.look = Look.SPOKE;
        else if (color == MatronBrain.SHEET) m.look = Look.FOLD;
        else if (color == MatronBrain.STILL) {
            // The whole room is only a warning.
            if (m.a > 2) return;
            m.look = Look.FOUND;
        } else if (types[type] == Shape.Type.CIRCLE) {
            m.look = Look.PAT;
            m.seq = seq++;
        } else return;
        if (MARKS.size() >= MAX) MARKS.remove(0);
        MARKS.add(m);
    }

    private static void road(World w, Mark m, Shape.Type type, boolean back, boolean second) {
        double a = Math.toRadians(m.yaw), ex = m.x, ez = m.z;
        if (type == Shape.Type.LINE) {
            ex -= Math.sin(a) * m.a;
            ez += Math.cos(a) * m.a;
        }
        Road r = ROADS.isEmpty() ? null : ROADS.get(ROADS.size() - 1);
        boolean on = r != null && r.owner == m.owner && r.start == m.start && r.ticks == 0 && Math.abs(r.endX - m.x) + Math.abs(r.endZ - m.z) < .1;
        if (!on) {
            r = new Road();
            r.owner = m.owner;
            r.start = m.start;
            r.back = back;
            if (ROADS.size() >= 12) ROADS.remove(0);
            ROADS.add(r);
        }
        r.endX = ex;
        r.endZ = ez;
        r.endY = m.y;
        if (type == Shape.Type.LINE) r.parts.add(m);
        else {
            r.ticks = m.ticks;
            r.again = second && !back && !r.parts.isEmpty();
        }
        // It ends where they are, unless it is on its way home again.
        double x = back && !r.parts.isEmpty() ? r.parts.get(0).x : ex, z = back && !r.parts.isEmpty() ? r.parts.get(0).z : ez;
        EntityPlayer near = w.getClosestPlayer(x, m.y, z, -1);
        if (near instanceof AbstractClientPlayer) r.who = (AbstractClientPlayer) near;
    }

    // ---- told to the body

    /** The last step of the mobile to have landed, or the next one to. Four marks come for each, and the first of them is the one followed. */
    private static Mark step(EntityRiftMob e, boolean next) {
        float now = ClientState.now();
        Mark best = null;
        for (int i = 0; i < MARKS.size(); i++) {
            Mark m = MARKS.get(i);
            if (m.look != Look.SPOKE || m.owner != e.getEntityId()) continue;
            int at = m.start + m.ticks;
            if (at > now != next) continue;
            if (best == null || (next ? at < best.start + best.ticks : at > best.start + best.ticks)) best = m;
        }
        return best;
    }

    /** Which way the first arm of the mobile points at this moment, or null if there is no knowing. */
    static Float spin(EntityRiftMob e) {
        Mark a = step(e, false), b = step(e, true);
        if (a == null || b == null) return a != null ? (Float) a.yaw : b != null ? (Float) b.yaw : null;
        float from = a.start + a.ticks;
        return a.yaw + (b.yaw - a.yaw) * (ClientState.now() - from) / Math.max(1, b.start + b.ticks - from);
    }

    /** How fast that is, from -1 to 1. */
    static float pace(EntityRiftMob e) {
        Mark a = step(e, false), b = step(e, true);
        return a == null || b == null ? 0 : Math.max(-1, Math.min(1, (b.yaw - a.yaw) / MatronBrain.STEPPED));
    }

    // ---- drawing

    static void draw(EntityRiftMob e, Anim a, double x, double y, double z, float partial) {
        float now = ClientState.now();
        boolean over = e.getHealth() <= 0;
        for (int i = MARKS.size() - 1; i >= 0; i--) {
            Mark m = MARKS.get(i);
            if (now - m.start > m.ticks + LINGER || m.owner == e.getEntityId() && over) MARKS.remove(i);
        }
        for (int i = ROADS.size() - 1; i >= 0; i--) {
            Road r = ROADS.get(i);
            if (now - r.start > r.ticks + LINGER || r.owner == e.getEntityId() && over) ROADS.remove(i);
        }
        if (MARKS.isEmpty() && ROADS.isEmpty()) return;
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
            for (int i = 0; i < MARKS.size(); i++) if (MARKS.get(i).owner == e.getEntityId()) piece(MARKS.get(i), now - MARKS.get(i).start, ox, oy, oz, glowing);
            for (int i = 0; i < ROADS.size(); i++) if (ROADS.get(i).owner == e.getEntityId()) pod(ROADS.get(i), now - ROADS.get(i).start, ox, oy, oz, glowing);
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        for (int i = 0; i < ROADS.size(); i++) if (ROADS.get(i).owner == e.getEntityId()) walk(e, ROADS.get(i), now - ROADS.get(i).start, ox, oy, oz, sky);
        GlStateManager.disableRescaleNormal();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void piece(Mark m, float age, double ox, double oy, double oz, boolean glowing) {
        float after = age - m.ticks;
        double x = m.x + ox, y = m.y + oy, z = m.z + oz;
        switch (m.look) {
            case PAT: {
                // Stuck on by the palm, with a little life in it, and worn off again.
                if (after < 0) return;
                float k = MobModel.spring(MobModel.seg(after, 0, 5)) * (1 - Anim.ease(MobModel.seg(after, 18, LINGER)));
                BossProps.piece(mesh(), "star", x, y + .02, z, m.seq * 47 % 72, 0, m.a * .95f * k, glowing);
                return;
            }
            case FOLD: {
                // Lies outside, wrong side up, and is turned in.
                float over = MobModel.in(MobModel.seg(after, -9, 0)), up = Math.min(1, age / 6) * (1 - Anim.ease(MobModel.seg(after, 14, LINGER)));
                if (up <= .01f) return;
                // Laid from right to left as she sees it, so the outside of it is on the left of the way it goes.
                double a = m.yaw * RAD, fx = -Math.sin(a), fz = Math.cos(a), nx = -fz, nz = fx;
                for (int i = 0; i < 3; i++) {
                    double d = m.a * (i + .5) / 3;
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x + fx * d + nx * m.b, y + .03 + .06 * i, z + fz * d + nz * m.b);
                    GlStateManager.rotate(-m.yaw - 90, 0, 1, 0);
                    // Hinged on that edge.
                    GlStateManager.rotate(-178 * (1 - over), 1, 0, 0);
                    float s = 2.05f / 8;
                    GlStateManager.scale(-s * m.a / 9.4f, -s * up, s);
                    GlStateManager.translate(0, -24, 0);
                    mesh().draw("fold", glowing);
                    GlStateManager.popMatrix();
                }
                return;
            }
            case FOUND: {
                float k = MobModel.spring(MobModel.seg(age, 0, 5)) * (1 - Anim.ease(MobModel.seg(age, 18, 28)));
                BossProps.piece(mesh(), "tag", x, y + 2.1 + age * .02, z, age * 14, 0, 1.5f * k, glowing);
                return;
            }
            default:
        }
    }

    private static void pod(Road r, float age, double ox, double oy, double oz, boolean glowing) {
        if (r.back || r.ticks == 0) return;
        Mark first = r.parts.isEmpty() ? null : r.parts.get(0);
        float up = Anim.ease(MobModel.seg(age, 0, 6)) * (1 - Anim.ease(MobModel.seg(age, MatronBrain.WAKE + 6, MatronBrain.WAKE + 16)));
        double x = first == null ? r.endX : first.x, y = first == null ? r.endY : first.y, z = first == null ? r.endZ : first.z;
        BossProps.piece(mesh(), "pod", x + ox, y + oy + .02, z + oz, r.start * 37 % 360, 0, 1.25f * up, glowing);
    }

    /** Up out of the floor, along the way somebody came, and arms out at the end of it. */
    private static void walk(EntityRiftMob e, Road r, float age, double ox, double oy, double oz, float sky) {
        if (r.who == null || r.ticks == 0) return;
        float done = age - r.ticks;
        if (r.again && done >= 0) return;
        int wake = r.back ? MatronBrain.WAKE - 8 : MatronBrain.WAKE;
        double gone = (age - wake) * MatronBrain.PACE, x = r.endX, z = r.endZ;
        float yaw = r.parts.isEmpty() ? e.renderYawOffset : r.parts.get(r.parts.size() - 1).yaw;
        boolean going = false;
        if (gone <= 0 && !r.parts.isEmpty()) {
            Mark m = r.parts.get(0);
            x = m.x;
            z = m.z;
            yaw = m.yaw;
            // Thinks better of it, and comes round.
            if (r.back) yaw += 180 * (1 - Anim.ease(MobModel.seg(age, 4, wake)));
        } else for (int i = 0; i < r.parts.size(); i++) {
            Mark m = r.parts.get(i);
            if (gone > m.a) {
                gone -= m.a;
                continue;
            }
            double a = m.yaw * RAD;
            x = m.x - Math.sin(a) * gone;
            z = m.z + Math.cos(a) * gone;
            yaw = m.yaw;
            going = true;
            break;
        }
        float rise = r.back ? 1 : Anim.ease(MobModel.seg(age, 3, wake - 6)), sunk = Anim.ease(MobModel.seg(done, 8, LINGER - 2)), step = age * .85f, reach = Math.max(going ? .75f : 0, MobModel.seg(age, r.ticks - 8, r.ticks));
        double y = BossProps.floor(e.worldObj, x, r.endY, z) + (going ? .08 * Math.abs(MathHelper.sin(step)) : 0) - 2 * (1 - rise) - 1.9 * sunk;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 200, sky);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + ox, y + oy, z + oz);
        GlStateManager.rotate(180 - yaw, 0, 1, 0);
        // It has not been doing this for long.
        GlStateManager.rotate(going ? 9 * MathHelper.sin(step) : 3 * MathHelper.sin(age * .3f), 0, 0, 1);
        GlStateManager.scale(-1, -1, 1);
        GlStateManager.translate(0, -1.501f, 0);
        GlStateManager.color(1, .87f, .82f, 1);
        Minecraft.getMinecraft().getTextureManager().bindTexture(r.who.getLocationSkin());
        ModelPlayer b = body(r.who);
        rest(b);
        float swing = going ? .75f * MathHelper.sin(step) : 0, hug = Math.max(0, MobModel.seg(age, r.ticks - 5, r.ticks) - sunk);
        b.bipedRightLeg.rotateAngleX = swing;
        b.bipedLeftLeg.rotateAngleX = -swing;
        b.bipedRightArm.rotateAngleX = -1.5f * reach + .12f * MathHelper.sin(age * .7f);
        b.bipedLeftArm.rotateAngleX = -1.5f * reach - .12f * MathHelper.sin(age * .7f);
        b.bipedRightArm.rotateAngleY = -.5f * hug;
        b.bipedLeftArm.rotateAngleY = .5f * hug;
        b.bipedRightArm.rotateAngleZ = .1f;
        b.bipedLeftArm.rotateAngleZ = -.1f;
        b.bipedHead.rotateAngleZ = .32f * MathHelper.sin(age * .11f + r.start);
        b.bipedHead.rotateAngleX = -.2f * reach;
        parts(b);
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static ModelPlayer body(AbstractClientPlayer p) {
        return p.getSkinType().equals("slim") ? SLIM : WIDE;
    }

    /** One of them before it is ready: head down and knees up, about its own middle. */
    static void curled(AbstractClientPlayer p, float scale, float t) {
        ModelPlayer b = body(p);
        rest(b);
        float kick = .10f * Math.max(0, MathHelper.sin(t * .13f)) * MathHelper.sin(t * .9f);
        b.bipedHead.rotateAngleX = .62f + .06f * MathHelper.sin(t * .04f);
        b.bipedBody.rotateAngleX = .18f;
        b.bipedRightLeg.rotateAngleX = -1.75f + kick;
        b.bipedLeftLeg.rotateAngleX = -1.60f - kick;
        b.bipedRightLeg.rotationPointZ = b.bipedLeftLeg.rotationPointZ = 1.8f;
        b.bipedRightArm.rotateAngleX = -1.25f;
        b.bipedLeftArm.rotateAngleX = -1.40f;
        b.bipedRightArm.rotateAngleY = -.55f;
        b.bipedLeftArm.rotateAngleY = .55f;
        GlStateManager.pushMatrix();
        GlStateManager.rotate(16, 1, 0, 0);
        GlStateManager.scale(scale / UNIT, scale / UNIT, scale / UNIT);
        GlStateManager.translate(0, -4.4f * UNIT, 2.6f * UNIT);
        parts(b);
        GlStateManager.popMatrix();
    }

    private static void rest(ModelPlayer b) {
        still(b.bipedHead);
        still(b.bipedBody);
        still(b.bipedRightArm);
        still(b.bipedLeftArm);
        still(b.bipedRightLeg);
        still(b.bipedLeftLeg);
        b.bipedRightLeg.rotationPointZ = b.bipedLeftLeg.rotationPointZ = .1f;
        b.bipedRightLeg.rotationPointY = b.bipedLeftLeg.rotationPointY = 12;
    }

    private static void still(ModelRenderer r) {
        r.rotateAngleX = r.rotateAngleY = r.rotateAngleZ = 0;
    }

    /** By hand, since the model will not be drawn without somebody to be. */
    private static void parts(ModelPlayer b) {
        both(b.bipedHead, b.bipedHeadwear);
        both(b.bipedBody, b.bipedBodyWear);
        both(b.bipedRightArm, b.bipedRightArmwear);
        both(b.bipedLeftArm, b.bipedLeftArmwear);
        both(b.bipedRightLeg, b.bipedRightLegwear);
        both(b.bipedLeftLeg, b.bipedLeftLegwear);
    }

    private static void both(ModelRenderer in, ModelRenderer over) {
        ModelBase.copyModelAngles(in, over);
        in.render(UNIT);
        over.render(UNIT);
    }
}
