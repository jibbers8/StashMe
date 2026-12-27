package com.riftfall.client.render;

import com.riftfall.client.Draw;
import com.riftfall.client.weapon.BoltShapes;
import com.riftfall.entity.EntityRiftBolt;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

public class RenderRiftBolt extends Render<EntityRiftBolt> {
    public RenderRiftBolt(RenderManager m) {
        super(m);
        shadowSize = 0;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRiftBolt e) {
        return Draw.GLOW;
    }

    @Override
    public void doRender(EntityRiftBolt e, double x, double y, double z, float yaw, float partial) {
        if (e.style == EntityRiftBolt.Style.AXE) {
            BoltShapes.axe(e, x, y, z, partial);
            return;
        }
        if (e.style == EntityRiftBolt.Style.ARROW && BoltShapes.arrow(e, x, y, z, partial)) return;
        if (BossProps.bolt(e, x, y, z, partial)) return;
        float size = e.style.size * e.bulk, flicker = 1 + .1f * (float) Math.sin((e.ticksExisted + partial) * 1.7 + e.getEntityId());
        int c = e.style.color, core = Draw.mix(c, 0xFFFFFF, .7f);
        glowStart(this);
        streak(e, x, y + e.height / 2, z, size, c, core);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + e.height / 2, z);
        faceCamera(renderManager);
        billboard(size * 2.6f * flicker, c, .75f);
        if (!BoltShapes.heart(e, size, flicker, core, partial)) billboard(size * 1.15f, core, 1f);
        GlStateManager.popMatrix();
        glowEnd();
    }

    /** A ribbon from the bolt back along its path, turned towards the viewer. */
    private void streak(EntityRiftBolt e, double x, double y, double z, float size, int c, int core) {
        double mx = e.motionX, my = e.motionY, mz = e.motionZ, speed = Math.sqrt(mx * mx + my * my + mz * mz);
        if (speed < .03) return;
        double len = Math.min(3.2, .5 + speed * 2.6) * (e.style == EntityRiftBolt.Style.ARROW ? 1.3 : 1);
        mx /= speed;
        my /= speed;
        mz /= speed;
        Entity v = renderManager.livingPlayer;
        double cx = -x, cy = (v == null ? 0 : v.getEyeHeight()) - y, cz = -z;
        double sx = my * cz - mz * cy, sy = mz * cx - mx * cz, sz = mx * cy - my * cx, d = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (d < 1e-4) return;
        sx /= d;
        sy /= d;
        sz /= d;
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        ribbon(w, x, y, z, mx * len, my * len, mz * len, sx * size * 1.3, sy * size * 1.3, sz * size * 1.3, c, 190);
        ribbon(w, x, y, z, mx * len * .7, my * len * .7, mz * len * .7, sx * size * .5, sy * size * .5, sz * size * .5, core, 230);
        t.draw();
    }

    /** Uses the near half of the glow texture, so the ribbon is brightest at the head and soft at its edges. */
    private static void ribbon(WorldRenderer w, double x, double y, double z, double tx, double ty, double tz, double sx, double sy, double sz, int c, int a) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        w.pos(x + sx, y + sy, z + sz).tex(0, .5).color(r, g, b, a).endVertex();
        w.pos(x - sx, y - sy, z - sz).tex(1, .5).color(r, g, b, a).endVertex();
        w.pos(x - sx - tx, y - sy - ty, z - sz - tz).tex(1, 0).color(r, g, b, 0).endVertex();
        w.pos(x + sx - tx, y + sy - ty, z + sz - tz).tex(0, 0).color(r, g, b, 0).endVertex();
    }

    // Shared with the orbs and name plates.

    static void glowStart(Render<?> r) {
        r.bindTexture(Draw.GLOW);
        Draw.fullLight();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.depthMask(false);
    }

    static void glowEnd() {
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        Draw.restoreLight();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static void faceCamera(RenderManager m) {
        GlStateManager.rotate(-m.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(m.options != null && m.options.thirdPersonView == 2 ? -m.playerViewX : m.playerViewX, 1f, 0f, 0f);
    }

    static void billboard(float half, int rgb, float alpha) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, a = (int) (alpha * 255);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        w.pos(-half, -half, 0).tex(0, 1).color(r, g, b, a).endVertex();
        w.pos(half, -half, 0).tex(1, 1).color(r, g, b, a).endVertex();
        w.pos(half, half, 0).tex(1, 0).color(r, g, b, a).endVertex();
        w.pos(-half, half, 0).tex(0, 0).color(r, g, b, a).endVertex();
        t.draw();
    }
}
