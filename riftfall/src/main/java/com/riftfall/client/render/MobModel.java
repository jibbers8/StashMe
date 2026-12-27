package com.riftfall.client.render;

import com.riftfall.client.Draw;
import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

/**
 * An ordinary enemy's body and how it moves. Each kind has a subclass that poses it from its {@link Anim}: walking,
 * winding up, striking, arriving and coming apart. What they share is here: flinching, reeling, glowing and elite marks.
 *
 * <p>In model space y is down, so moving something up is negative. A positive x turn bows forward.
 */
abstract class MobModel extends ModelBase {
    static final float PI = (float) Math.PI;
    final MobMesh mesh;
    /** How far a blow rocks it. */
    float give = 1;

    MobModel(MobKind kind) {
        mesh = new MobMesh(kind.id());
    }

    final Part part(String name) {
        return mesh.part(name);
    }

    final Part[] pair(String name) {
        return new Part[]{mesh.part(name + "R"), mesh.part(name + "L")};
    }

    /** Everything it does while it is up and about. yaw and pitch are where the head wants to look, in radians. */
    abstract void pose(EntityRiftMob e, Anim a, float yaw, float pitch);

    /** The way in, t from 0 to 1, laid over the pose. */
    abstract void arrive(EntityRiftMob e, Anim a, float t);

    /** The way out, t from 0 to 1, laid over the pose. */
    abstract void die(EntityRiftMob e, Anim a, float t);

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
        EntityRiftMob e = (EntityRiftMob) entity;
        Anim a = Anim.of(e);
        mesh.reset();
        pose(e, a, clamp(yaw, -70, 70) * PI / 180, clamp(pitch, -50, 50) * PI / 180);
        if (a.arrive < 1) arrive(e, a, a.arrive);
        if (a.dead > 0) die(e, a, a.dead);

        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, scale, scale);
        if (a.dead <= 0 && (a.hurt > 0 || a.stun > .01f)) {
            // Rocked back about the feet by a blow; reeling in a slow circle when stunned.
            float h = sin(a.hurt * PI) * .16f * give * ((e.getEntityId() + (int) (a.dist * 3) & 1) == 0 ? 1 : -1), s = a.stun * .10f * Math.min(1, give + .3f), t = age * .35f;
            GlStateManager.translate(0, 24, 0);
            GlStateManager.rotate((h * .8f + sin(t) * s) * 57.3f, 0, 0, 1);
            GlStateManager.rotate((-Math.abs(h) + cos(t) * s + a.stun * .08f) * 57.3f, 1, 0, 0);
            GlStateManager.translate(0, -24, 0);
        }
        // Whatever is left goes into the floor at the end.
        if (a.dead > .82f) GlStateManager.translate(0, 9 * in(seg(a.dead, .82f, 1)), 0);

        boolean hollow = e.flag(EntityRiftMob.F_HOLLOW);
        if (hollow) {
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(.62f, .70f, .76f, .55f);
        }
        mesh.draw(false);
        if (mesh.glows && !e.flag(EntityRiftMob.F_FROZEN) && !hollow) glow(mesh, 1 - seg(a.dead, .3f, .8f));
        if (hollow) {
            GlStateManager.disableBlend();
            GlStateManager.color(1, 1, 1, 1);
        }
        if (e.elite() || e.flag(EntityRiftMob.F_WARDED)) EliteMarks.draw(mesh, e, a, age);
        inside(e, a, age);
        GlStateManager.popMatrix();
    }

    /** Anything else that goes with it, drawn where the body is. */
    void inside(EntityRiftMob e, Anim a, float age) {}

    /** Draws what glows again, unshaded. Fires go out as the body does. */
    static void glow(MobMesh mesh, float strength) {
        if (strength <= .02f) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(mesh.glow);
        Draw.fullLight();
        GlStateManager.disableLighting();
        if (strength < 1) {
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1, 1, 1, strength);
        }
        GlStateManager.depthFunc(GL11.GL_LEQUAL);
        mesh.draw(true);
        if (strength < 1) {
            GlStateManager.disableBlend();
            GlStateManager.color(1, 1, 1, 1);
        }
        GlStateManager.enableLighting();
        Draw.restoreLight();
        Minecraft.getMinecraft().getTextureManager().bindTexture(mesh.texture);
    }

    // ---- for the subclasses

    /** Moves every root piece except the named ones. Up is negative. */
    final void lift(float y, Part... but) {
        next:
        for (int i = 0; i < mesh.roots.size(); i++) {
            Part p = mesh.roots.get(i);
            for (Part b : but) if (b == p) continue next;
            p.y += y;
        }
    }

    /** Drops one piece to the floor from this many units up, spinning a little and rocking once when it lands. */
    static void fall(Part p, float t, float from, float height, float x, float z, float rx, float ry, float rz) {
        float long_ = .055f * MathHelper.sqrt_float(Math.max(1, height)), k = clamp((t - from) / long_, 0, 1), after = t - from - long_;
        float hop = after > 0 && after < .1f ? sin(after / .1f * PI) * Math.min(3, height * .12f) : 0;
        p.move(x * k, height * k * k - hop, z * k);
        p.turn(rx * k, ry * k, rz * k);
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    /** Where v is between a and b, 0 to 1. */
    static float seg(float v, float a, float b) {
        return clamp((v - a) / (b - a), 0, 1);
    }

    static float ease(float t) {
        return Anim.ease(t);
    }

    static float in(float t) {
        return t * t;
    }

    static float out(float t) {
        return 1 - (1 - t) * (1 - t);
    }

    static float sin(float v) {
        return MathHelper.sin(v);
    }

    static float cos(float v) {
        return MathHelper.cos(v);
    }

    static float health(EntityRiftMob e) {
        return clamp(e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
    }
}
