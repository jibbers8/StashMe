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
        // The blow that kills it rocks it like any other, and then it falls.
        if (a.hurt > 0 || a.dead <= 0 && a.stun > .01f) {
            // Rocked back about the feet by a blow; reeling in a slow circle when stunned.
            float h = sin(a.hurt * PI) * .16f * give * ((e.getEntityId() + (int) (a.dist * 3) & 1) == 0 ? 1 : -1), s = a.dead > 0 ? 0 : a.stun * .10f * Math.min(1, give + .3f), t = age * .35f;
            GlStateManager.translate(0, 24, 0);
            GlStateManager.rotate((h * .8f + sin(t) * s) * 57.3f, 0, 0, 1);
            GlStateManager.rotate((-Math.abs(h) + cos(t) * s + (a.dead > 0 ? 0 : a.stun * .08f)) * 57.3f, 1, 0, 0);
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
        // The last moment before a blow is on its face: whatever glows there flares.
        if (mesh.glows && a.winding && a.long_ - a.windAge < 6 && !hollow) {
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_ONE, GL11.GL_ONE);
            for (int i = 0; i < 2; i++) glow(mesh, 1);
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
        }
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

    /** Shut for a moment every few seconds, 0 to 1. Each eye given its own number keeps its own time. */
    static float blink(float time, float every, int seed) {
        float t = (time + seed * 31.7f) % every;
        return t < 5 ? sin(t / 5 * PI) : 0;
    }

    /** What part of the way through its stride a leg is, 0 to 1. */
    static float frac(float v) {
        return v - MathHelper.floor_float(v);
    }

    /** Up quickly, past the mark, and back to 1. */
    static float spring(float t) {
        t = clamp(t, 0, 1);
        return 1 + 2.7f * (t - 1) * (t - 1) * (t - 1) + 1.7f * (t - 1) * (t - 1);
    }

    /**
     * Two bones and a foot. The foot is put somewhere and the rest works itself out, so a foot that is on the floor stays
     * where it was put while the body goes on over it. Built by leg() in tools/riftart/mobs.py.
     */
    static final class Leg {
        /** Share of a stride the foot spends on the floor. */
        private static final float DOWN = .58f;
        final Part up, low, foot;
        private final float l1, l2, knee, restX, restY, restZ;
        private final boolean splay, child;
        /** The foot, from where it stands at rest, and how far its toes point down. */
        float x, y, z, toe;
        /** How much of the pose is given outright instead, and what it is. */
        private float freed, freeUp, freeLow, freeRoll;

        /** knee is 1 to bend forward, -1 back. splay: it reaches out sideways like a spider's. child: it hangs from the body it carries. */
        Leg(MobMesh m, String n, float knee, boolean splay, boolean child) {
            up = m.part("up" + n);
            low = m.part("low" + n);
            foot = m.part("foot" + n);
            l1 = Math.max(.1f, low.atY());
            l2 = Math.max(.1f, foot.atY());
            this.knee = knee;
            this.splay = splay;
            this.child = child;
            float a = up.builtX(), b = a + low.builtX(), out = l1 * sin(a) + l2 * sin(b);
            restX = out * sin(up.builtY());
            restY = l1 * cos(a) + l2 * cos(b);
            restZ = out * cos(up.builtY());
        }

        Leg stand() {
            x = y = z = toe = freed = 0;
            return this;
        }

        /** One leg of a walk. blocks is how far one whole stride carries the body, so that the foot keeps pace with the floor. */
        Leg walk(float dist, float blocks, float offset, float lift, float go) {
            float f = frac(dist / blocks + offset), half = blocks * 8 * DOWN;
            if (f < DOWN) z += (-half + 2 * half * f / DOWN) * go;
            else {
                float t = (f - DOWN) / (1 - DOWN), arc = sin(t * PI);
                z += (half - 2 * half * ease(t)) * go;
                y -= arc * lift * go;
                toe += (1 - t) * arc * .9f * go;
            }
            return this;
        }

        Leg by(float x, float y, float z) {
            this.x += x;
            this.y += y;
            this.z += z;
            return this;
        }

        /** Leaves the floor: this much of it is held at these turns instead. */
        Leg free(float much, float up, float low, float roll) {
            freed = clamp(much, 0, 1);
            freeUp = up;
            freeLow = low;
            freeRoll = roll;
            return this;
        }

        /** Works out the turns, for a body that has been moved and tilted already. */
        void set(Part body) {
            float px = body.atX() + body.x, py = body.atY() + body.y, pz = body.atZ() + body.z;
            float sx = sin(body.rx), cx = cos(body.rx), sy = sin(body.ry), cy = cos(body.ry), sz = sin(body.rz), cz = cos(body.rz);
            float tx, ty, tz;
            if (child) {
                float wx = body.atX() + up.atX() + restX + x - px, wy = body.atY() + up.atY() + restY + y - py, wz = body.atZ() + up.atZ() + restZ + z - pz;
                // Undo the body's turns, last first.
                float ax = wx * cz + wy * sz, ay = -wx * sz + wy * cz, bx = ax * cy - wz * sy, bz = ax * sy + wz * cy;
                tx = bx - up.atX();
                ty = ay * cx + bz * sx - up.atY();
                tz = -ay * sx + bz * cx - up.atZ();
            } else {
                float hx = up.atX() - body.atX(), hy = up.atY() - body.atY(), hz = up.atZ() - body.atZ();
                float ay = hy * cx - hz * sx, az = hy * sx + hz * cx, bx = hx * cy + az * sy, bz = -hx * sy + az * cy;
                float nx = px + bx * cz - ay * sz, ny = py + bx * sz + ay * cz, nz = pz + bz;
                up.x = nx - up.atX();
                up.y = ny - up.atY();
                up.z = nz - up.atZ();
                tx = up.atX() + restX + x - nx;
                ty = up.atY() + restY + y - ny;
                tz = up.atZ() + restZ + z - nz;
            }
            float plane, yaw = up.builtY(), roll = 0;
            if (splay) {
                float want = (float) Math.atan2(-tx, -tz);
                yaw = want;
                plane = -MathHelper.sqrt_float(tx * tx + tz * tz);
            } else {
                plane = tx * sin(yaw) + tz * cos(yaw);
                float side = tx * cos(yaw) - tz * sin(yaw);
                roll = (float) Math.atan2(-side, Math.max(1, ty));
            }
            float d = clamp(MathHelper.sqrt_float(plane * plane + ty * ty), Math.abs(l1 - l2) + .05f, l1 + l2 - .05f);
            float a = (float) (Math.atan2(plane, ty) - knee * Math.acos(clamp((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d), -1, 1)));
            float reach = clamp(MathHelper.sqrt_float(plane * plane + ty * ty), .01f, 99);
            float b = (float) Math.atan2(plane * d / reach - l1 * sin(a), ty * d / reach - l1 * cos(a)) - a;
            if (freed > 0) {
                a += (freeUp - a) * freed;
                b += (freeLow - b) * freed;
                roll += (freeRoll - roll) * freed;
                if (splay) yaw += MathHelper.wrapAngleTo180_float((up.builtY() - yaw) * 57.29578f) / 57.29578f * freed;
            }
            up.aim(a);
            up.ry = yaw - up.builtY();
            up.rz = roll;
            low.aim(b);
            foot.aim((-a - b) * (1 - .6f * freed) + toe);
        }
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
