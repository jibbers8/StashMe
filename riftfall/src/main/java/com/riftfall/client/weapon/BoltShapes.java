package com.riftfall.client.weapon;

import com.riftfall.Riftfall;
import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.WeaponType;
import com.riftfall.entity.EntityRiftBolt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

/** What a shot or a thrown weapon really looks like, inside its glow. */
public final class BoltShapes {
    private static ItemStack axe, bow;

    private BoltShapes() {}

    public static void axe(EntityRiftBolt e, double x, double y, double z, float partial) {
        if (axe == null) axe = new ItemStack(Riftfall.WEAPONS.get(WeaponType.WORLDSPLITTER));
        Entity owner = e.worldObj.getEntityByID(e.ownerId);
        ItemStack held = owner instanceof EntityLivingBase ? Hands.held((EntityLivingBase) owner) : null;
        float age = e.ticksExisted + partial, scale = Look.WORLDSPLITTER.scale * e.bulk, heading = (float) Math.toDegrees(Math.atan2(e.motionX, e.motionZ));
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + e.height / 2, z);
        GlStateManager.rotate(heading, 0, 1, 0);
        // Leaning over, or a thrown axe is a line seen edge on by the one who threw it.
        GlStateManager.rotate(38, 0, 0, 1);
        GlStateManager.pushMatrix();
        GlStateManager.rotate(age * 47, 1, 0, 0);
        GlStateManager.rotate(180, 0, 1, 0);
        GlStateManager.translate(0, -.42f * scale, 0);
        RenderHelper.enableStandardItemLighting();
        Look.WORLDSPLITTER.draw(axe, held == null ? 0 : Look.tier(held), scale);
        GlStateManager.popMatrix();
        // The wheel it cuts.
        Trail.glow();
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double r = .95 * scale / .66, in = r * .45;
        for (int arm = 0; arm < 2; arm++)
            for (int i = 0; i < 8; i++) {
                double a0 = Math.toRadians(age * 47 + arm * 180 + 60 - i * 13), a1 = a0 - Math.toRadians(13);
                int f0 = 120 - i * 15, f1 = 105 - i * 15;
                w.pos(0, Math.cos(a0) * in, Math.sin(a0) * in).color(230, 231, 218, 0).endVertex();
                w.pos(0, Math.cos(a1) * in, Math.sin(a1) * in).color(230, 231, 218, 0).endVertex();
                w.pos(0, Math.cos(a1) * r, Math.sin(a1) * r).color(230, 231, 218, f1).endVertex();
                w.pos(0, Math.cos(a0) * r, Math.sin(a0) * r).color(230, 231, 218, f0).endVertex();
            }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        Trail.glowEnd();
        GlStateManager.popMatrix();
    }

    /** False for arrows that are not a player's, which keep the plain glow so that they stand out as danger. */
    public static boolean arrow(EntityRiftBolt e, double x, double y, double z, float partial) {
        if (e.ownerId < 0) return false;
        if (bow == null) bow = new ItemStack(Riftfall.WEAPONS.get(WeaponType.GALEBOW));
        double mx = e.motionX, my = e.motionY, mz = e.motionZ, flat = Math.sqrt(mx * mx + mz * mz), speed = Math.sqrt(flat * flat + my * my);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + e.height / 2, z);
        GlStateManager.rotate((float) Math.toDegrees(Math.atan2(mx, mz)) + 180, 0, 1, 0);
        GlStateManager.rotate((float) Math.toDegrees(Math.atan2(my, flat)), 1, 0, 0);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, .5f * e.bulk);
        Look.drawArrow(bow, .8f * e.bulk);
        GlStateManager.popMatrix();
        // Behind it, the line it has drawn. A perfect shot's is gold.
        Trail.glow();
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        boolean sweet = e.bulk > 1.2f;
        int c = sweet ? 0xF0CF8A : 0xE9E1CC, a = sweet ? 230 : 110;
        double len = Math.min(4.5, speed * (sweet ? 2.2 : 1.5)) * Math.min(1, (e.ticksExisted + partial) / 3), h = sweet ? .07 : .035;
        WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 2; i++) {
            double sx = i == 0 ? h : 0, sy = i == 0 ? 0 : h;
            w.pos(-sx, -sy, 0).color(c >> 16, c >> 8 & 255, c & 255, a).endVertex();
            w.pos(sx, sy, 0).color(c >> 16, c >> 8 & 255, c & 255, a).endVertex();
            w.pos(0, 0, len).color(c >> 16, c >> 8 & 255, c & 255, 0).endVertex();
            w.pos(0, 0, len).color(c >> 16, c >> 8 & 255, c & 255, 0).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        Trail.glowEnd();
        GlStateManager.popMatrix();
        return true;
    }

    /** Flames and stars have a shape at their heart rather than a blob. Called with the glow state on, facing the viewer. */
    public static boolean heart(EntityRiftBolt e, float size, float flicker, int core, float partial) {
        int sprite;
        switch (e.style) {
            case CINDER:
            case FIRE:
            case FIREBALL: sprite = WeaponFx.FLAME; break;
            case STAR: sprite = WeaponFx.STAR; break;
            case FROST: sprite = WeaponFx.ICE; break;
            default: return false;
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(WeaponFx.SHEET);
        float t = e.ticksExisted + partial;
        if (sprite == WeaponFx.FLAME) {
            WeaponFx.square(sprite, 0, size * .4f, size * 2.4f * flicker, size * 3.1f, e.style.color, 1);
            WeaponFx.square(sprite, size * .1f, 0, size * 1.4f, size * 1.9f * flicker, Draw.mix(core, 0xFFF1C4, .5f), 1);
        } else {
            GlStateManager.rotate(sprite == WeaponFx.STAR ? t * 14 : (float) Math.sin(ClientState.now() * .2) * 20, 0, 0, 1);
            WeaponFx.square(sprite, 0, 0, size * 3.2f, size * 3.2f, core, 1);
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(Draw.GLOW);
        return true;
    }
}
