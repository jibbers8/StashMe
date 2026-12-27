package com.riftfall.client.render;

import com.riftfall.Riftfall;
import com.riftfall.client.Draw;
import com.riftfall.entity.EliteTrait;
import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

/**
 * What each trait does to a body: something laid over its skin, and something fixed to it. The first tells you it is
 * no ordinary one from across the room, the second tells you which.
 */
final class EliteMarks {
    /** Skins are drawn to be laid over any sheet, 256 texels square. */
    private static final float SKIN = 256;
    private static final Map<EliteTrait, MobMesh> MARKS = new EnumMap<EliteTrait, MobMesh>(EliteTrait.class);
    private static final Map<EliteTrait, ResourceLocation> SKINS = new EnumMap<EliteTrait, ResourceLocation>(EliteTrait.class);
    private static final ResourceLocation WARD = skin("ward");

    private EliteMarks() {}

    private static ResourceLocation skin(String name) {
        return new ResourceLocation(Riftfall.ID, "textures/entity/skin_" + name + ".png");
    }

    static void draw(MobMesh body, EntityRiftMob e, Anim a, float age) {
        float left = 1 - MobModel.seg(a.dead, .2f, .6f);
        if (left <= .02f) return;
        for (EliteTrait t : e.traits) {
            if (!SKINS.containsKey(t)) {
                String n = t.name().toLowerCase(java.util.Locale.ROOT);
                SKINS.put(t, skin(n));
                MARKS.put(t, new MobMesh("mark_" + n));
            }
            boolean bright = t == EliteTrait.MOLTEN || t == EliteTrait.VAMPIRIC || t == EliteTrait.SPLITTING || t == EliteTrait.PHASING;
            float pulse = t == EliteTrait.VAMPIRIC ? .55f + .45f * Math.max(0, MathHelper.sin(age * .25f)) : t == EliteTrait.PHASING ? .6f + .3f * MathHelper.sin(age * .11f) : t == EliteTrait.SHIELDED && !e.flag(EntityRiftMob.F_SHIELD) ? 0 : .9f;
            over(body, SKINS.get(t), left * pulse, bright, t == EliteTrait.PHASING ? age * .2f : 0);
            if (t == EliteTrait.PHASING) late(body, left, age);
            if (t == EliteTrait.SHIELDED && !e.flag(EntityRiftMob.F_SHIELD)) continue;
            fix(body, MARKS.get(t), e, t, age);
        }
        if (e.flag(EntityRiftMob.F_WARDED)) over(body, WARD, left * (.45f + .2f * MathHelper.sin(age * .2f)), true, age * .35f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(body.texture);
    }

    /** Draws the whole body again in another skin, on top of itself. */
    private static void over(MobMesh body, ResourceLocation skin, float strength, boolean bright, float drift) {
        if (strength <= .02f) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(skin);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(1, 1, 1, strength);
        GlStateManager.depthMask(false);
        if (bright) {
            Draw.fullLight();
            GlStateManager.disableLighting();
        }
        GlStateManager.matrixMode(GL11.GL_TEXTURE);
        GlStateManager.loadIdentity();
        GlStateManager.scale(body.wide / SKIN, body.high / SKIN, 1);
        GlStateManager.translate(0, -Math.floor(drift) / body.high, 0);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        // Sits just proud of the skin it covers.
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-.5f, -1f);
        body.draw(false);
        GlStateManager.doPolygonOffset(0, 0);
        GlStateManager.disablePolygonOffset();
        GlStateManager.matrixMode(GL11.GL_TEXTURE);
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        if (bright) {
            GlStateManager.enableLighting();
            Draw.restoreLight();
        }
        GlStateManager.depthMask(true);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.disableBlend();
    }

    /** A second, fainter body that is never quite where the first one is. */
    private static void late(MobMesh body, float strength, float age) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(body.texture);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.color(.72f, .66f, .95f, .4f * strength);
        GlStateManager.pushMatrix();
        GlStateManager.translate(4.5f * MathHelper.sin(age * .13f), -.6f, 2.5f * MathHelper.cos(age * .17f));
        body.draw(false);
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.disableBlend();
    }

    private static void fix(MobMesh body, MobMesh mark, EntityRiftMob e, EliteTrait t, float age) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(mark.texture);
        for (int i = 0; i < body.anchors.size(); i++) {
            MobMesh.Anchor n = body.anchors.get(i);
            if (!mark.has(n.kind) || !n.visible()) continue;
            GlStateManager.pushMatrix();
            n.place();
            float s = n.size / 8;
            GlStateManager.scale(s, s, s);
            if (n.kind.equals("side") && i % 2 == 0) GlStateManager.rotate(180, 0, 1, 0);
            if (t == EliteTrait.SWIFT) {
                // Ribbons stream out behind.
                float run = Math.min(1, Anim.of(e).go);
                GlStateManager.rotate(18 + 46 * run + 7 * MathHelper.sin(age * .5f + i), 1, 0, 0);
            }
            mark.reset();
            mark.draw(n.kind, false);
            if (mark.glows) {
                GlStateManager.pushMatrix();
                Minecraft.getMinecraft().getTextureManager().bindTexture(mark.glow);
                Draw.fullLight();
                GlStateManager.disableLighting();
                mark.draw(n.kind, true);
                GlStateManager.enableLighting();
                Draw.restoreLight();
                Minecraft.getMinecraft().getTextureManager().bindTexture(mark.texture);
                GlStateManager.popMatrix();
            }
            GlStateManager.popMatrix();
        }
    }
}
