package com.riftfall.client.render;

import com.riftfall.client.render.MobMesh.Part;
import com.riftfall.entity.EntityRiftBoss;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;

/**
 * A body built at half its size and drawn at twice that, so that its pixels are the pixels of the blocks around it. One unit is
 * an eighth of a block, and the floor is still at 24.
 *
 * <p>A boss acts out each attack by the clock from the tick it began. The ticks are the ones in {@link com.riftfall.entity.BossBrain}.
 */
abstract class BossModel extends MobModel {
    BossModel(MobKind kind) {
        super(kind);
        give = .15f;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, -24 * scale, 0);
        GlStateManager.scale(2, 2, 2);
        super.render(entity, limbSwing, limbAmount, age, yaw, pitch, scale);
        GlStateManager.popMatrix();
    }

    /** How long ago this attack began, or -1 when it is not that one or it has been over for long enough. */
    static float since(Anim a, int move, float end) {
        return a.move == move && a.windAge < end && a.dead <= 0 && a.arrive >= 1 ? a.windAge : -1;
    }

    /** Up between a and b, down again between c and d. Nothing at all for an attack that is not under way. */
    static float env(float t, float a, float b, float c, float d) {
        return t < 0 ? 0 : ease(seg(t, a, b)) * (1 - ease(seg(t, c, d)));
    }

    /** One knock, this many ticks either side. */
    static float hit(float t, float at, float wide) {
        return t < 0 ? 0 : Math.max(0, 1 - Math.abs(t - at) / wide);
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** Up quickly, a little too far, and back. */
    static float pop(float t) {
        t = clamp(t, 0, 1) - 1;
        return 1 + 2.7f * t * t * t + 1.7f * t * t;
    }

    static boolean second(EntityRiftMob e) {
        return e instanceof EntityRiftBoss && ((EntityRiftBoss) e).phase() > 1;
    }

    final Part[] row(String name, int n) {
        Part[] p = new Part[n];
        for (int i = 0; i < n; i++) p[i] = part(name + i);
        return p;
    }
}
