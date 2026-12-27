package com.riftfall.client.render;

import com.riftfall.client.Draw;
import com.riftfall.entity.EntityRiftOrb;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderRiftOrb extends Render<EntityRiftOrb> {
    public RenderRiftOrb(RenderManager m) {
        super(m);
        shadowSize = .12f;
        shadowOpaque = .5f;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRiftOrb e) {
        return Draw.GLOW;
    }

    @Override
    public void doRender(EntityRiftOrb e, double x, double y, double z, float yaw, float partial) {
        float t = e.ticksExisted + partial + e.getEntityId() * 7;
        int c = e.healing() ? 0xE0483A : 0xF0B84A;
        RenderRiftBolt.glowStart(this);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + .22 + Math.sin(t * .15) * .07, z);
        RenderRiftBolt.faceCamera(renderManager);
        RenderRiftBolt.billboard(.34f + .04f * (float) Math.sin(t * .4), c, .7f);
        RenderRiftBolt.billboard(.14f, Draw.mix(c, 0xFFFFFF, .7f), 1f);
        GlStateManager.popMatrix();
        RenderRiftBolt.glowEnd();
    }
}
