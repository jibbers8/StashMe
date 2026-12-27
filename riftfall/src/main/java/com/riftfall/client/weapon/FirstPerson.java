package com.riftfall.client.weapon;

import com.riftfall.core.WeaponType;
import com.riftfall.run.Arms;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

/** The player's own hands and weapon on screen, in place of vanilla's. */
public final class FirstPerson implements Trail.Placer {
    private static final float[] AT = new float[3];
    private final Minecraft mc = Minecraft.getMinecraft();
    private ModelPlayer broad, slim;

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (mc.gameSettings.thirdPersonView != 0) return;
        float p = (float) e.renderPartialTicks;
        e.pitch += Kick.pitch(p);
        e.roll += Kick.roll(p);
    }

    @SubscribeEvent
    public void onHand(RenderHandEvent e) {
        ItemStack s = mc.thePlayer == null || mc.getRenderViewEntity() != mc.thePlayer ? null : Hands.held(mc.thePlayer);
        if (s == null || mc.thePlayer.isSpectator()) return;
        e.setCanceled(true);
        float partial = e.partialTicks;
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        boolean water = ActiveRenderInfo.getBlockAtEntityViewpoint(mc.theWorld, mc.thePlayer, partial).getMaterial() == Material.water;
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.loadIdentity();
        Project.gluPerspective(water ? 60 : 70, (float) mc.displayWidth / mc.displayHeight, .05f, mc.gameSettings.renderDistanceChunks * 32f);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.loadIdentity();
        GlStateManager.pushMatrix();
        shake(mc.thePlayer, partial);
        if (mc.gameSettings.thirdPersonView == 0 && !mc.thePlayer.isPlayerSleeping() && !mc.gameSettings.hideGUI) {
            mc.entityRenderer.enableLightmap();
            draw(mc.thePlayer, s, partial);
            mc.entityRenderer.disableLightmap();
        }
        GlStateManager.popMatrix();
        if (mc.gameSettings.thirdPersonView == 0 && !mc.thePlayer.isPlayerSleeping()) mc.entityRenderer.itemRenderer.renderOverlays(partial);
    }

    /** What vanilla does to the hand when its owner is hurt or walking. */
    private void shake(EntityPlayerSP p, float partial) {
        float f = p.hurtTime - partial;
        if (f >= 0 && p.maxHurtTime > 0) {
            f /= p.maxHurtTime;
            f = MathHelper.sin(f * f * f * f * 3.1415927f);
            GlStateManager.rotate(-p.attackedAtYaw, 0, 1, 0);
            GlStateManager.rotate(-f * 14, 0, 0, 1);
            GlStateManager.rotate(p.attackedAtYaw, 0, 1, 0);
        }
        if (!mc.gameSettings.viewBobbing) return;
        float walked = -(p.distanceWalkedModified + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * partial) * 3.1415927f;
        float yaw = p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * partial, pitch = p.prevCameraPitch + (p.cameraPitch - p.prevCameraPitch) * partial;
        // The heavier the hands, the more they roll with the step.
        GlStateManager.translate(MathHelper.sin(walked) * yaw * .5f, -Math.abs(MathHelper.cos(walked) * yaw), 0);
        GlStateManager.rotate(MathHelper.sin(walked) * yaw * 3, 0, 0, 1);
        GlStateManager.rotate(Math.abs(MathHelper.cos(walked - .2f) * yaw) * 5, 1, 0, 0);
        GlStateManager.rotate(pitch, 1, 0, 0);
    }

    private void draw(EntityPlayerSP p, ItemStack s, float partial) {
        float pitch = p.prevRotationPitch + (p.rotationPitch - p.prevRotationPitch) * partial, yaw = p.prevRotationYaw + (p.rotationYaw - p.prevRotationYaw) * partial;
        GlStateManager.pushMatrix();
        GlStateManager.rotate(pitch, 1, 0, 0);
        GlStateManager.rotate(yaw, 0, 1, 0);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
        int light = mc.theWorld.getCombinedLight(new BlockPos(p.posX, p.posY + p.getEyeHeight(), p.posZ), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >> 16);
        // Hands lag a little behind a turning head.
        GlStateManager.rotate((pitch - p.prevRenderArmPitch - (p.renderArmPitch - p.prevRenderArmPitch) * partial) * .1f, 1, 0, 0);
        GlStateManager.rotate((yaw - p.prevRenderArmYaw - (p.renderArmYaw - p.prevRenderArmYaw) * partial) * .1f, 0, 1, 0);
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1, 1, 1, 1);

        Hands h = Hands.of(p);
        WeaponType type = ((com.riftfall.item.ItemRiftWeapon) s.getItem()).type;
        if (h.type != type) h.play(type, Arms.DROP, 1, 1, false);
        Look k = Look.of(type);
        int tier = Look.tier(s);
        float scale = k.scale * k.near;
        Pose r = h.right();
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-r.v[6], 0, 1, 0);
        one(p, h, k, r, scale, s, tier, k.leftHanded());
        if (k.twoHanded() && !h.away) {
            r.point(k.up(k.other) * k.near, 0, AT);
            // Overhead it would lie right across the view, so it slips out of the corner of the eye instead.
            float x = r.v[0] + AT[0], y = r.v[1] + AT[1], up = Math.max(0, Math.min(1, (y + .15f) / .3f));
            if (up < 1) arm(p, x + (-1.1f - x) * up, y + (-1 - y) * up, r.v[2] + AT[2], true);
        }
        if (k == Look.GALEBOW) {
            r.point(0, (Props.STRING - 8 + Props.pull(h) + .6f) * scale / 16, AT);
            float at = h.holding() ? Math.min(1, h.age() / 3) : 0;
            // The other hand comes up to the string and goes away again.
            arm(p, .5f + (r.v[0] + AT[0] - .5f) * at, -.75f + (r.v[1] + AT[1] + .75f) * at, -.55f + (r.v[2] + AT[2] + .55f) * at, false);
        }
        GlStateManager.popMatrix();
        if (k == Look.TWIN_FANGS) {
            Pose l = h.left();
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-l.v[6], 0, 1, 0);
            one(p, h, k, l, scale, s, tier, true);
            GlStateManager.popMatrix();
            Trail.draw(h, k, scale, true, this);
        }
        if (!h.away) Trail.draw(h, k, scale, false, this);
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
    }

    private void one(EntityPlayerSP p, Hands h, Look k, Pose o, float scale, ItemStack s, int tier, boolean left) {
        arm(p, o.v[0], o.v[1], o.v[2], left);
        if (h.away) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(o.v[0], o.v[1], o.v[2]);
        GlStateManager.pushMatrix();
        o.rotate();
        k.draw(s, tier, scale);
        if (k == Look.GALEBOW) Props.bow(h, k, scale, s);
        GlStateManager.popMatrix();
        Props.lights(h, k, o, scale, 0, 0);
        GlStateManager.popMatrix();
    }

    @Override
    public void hand(Pose p, float[] out) {
        out[0] = p.v[0];
        out[1] = p.v[1];
        out[2] = p.v[2];
    }

    /** The player's own arm, from a shoulder somewhere off screen to the hand at x, y, z. */
    private void arm(AbstractClientPlayer p, float x, float y, float z, boolean left) {
        if (p.isInvisible()) return;
        boolean thin = p.getSkinType().equals("slim");
        if (broad == null) {
            broad = new ModelPlayer(0, false);
            slim = new ModelPlayer(0, true);
        }
        ModelPlayer m = thin ? slim : broad;
        ModelRenderer arm = left ? m.bipedLeftArm : m.bipedRightArm, sleeve = left ? m.bipedLeftArmwear : m.bipedRightArmwear;
        // A raised arm swings wide, so that an elbow never fills the screen.
        float wide = .42f + Math.max(0, y + .35f) * .75f, sx = left ? -wide : wide, dx = x - sx, dy = y + 1.05f, dz = z + .12f, d = MathHelper.sqrt_float(dx * dx + dy * dy + dz * dz);
        mc.getTextureManager().bindTexture(p.getLocationSkin());
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        // Point +y of the arm, which runs shoulder to hand, along the way it reaches.
        GlStateManager.rotate((float) Math.toDegrees(Math.atan2(dx, dz)), 0, 1, 0);
        GlStateManager.rotate((float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dy / d)))), 1, 0, 0);
        GlStateManager.rotate(left ? 90 : -90, 0, 1, 0);
        float u = .055f;
        // Far enough back that the shoulder is always out of sight.
        GlStateManager.scale(1, Math.max(1, d / .62f), 1);
        // The box runs from two above its pivot to ten below; the grip closes a pixel and a half short of the end.
        GlStateManager.translate((left ? -1 : 1) * u, -8.6f * u, 0);
        GlStateManager.disableCull();
        still(arm);
        still(sleeve);
        arm.render(u);
        if (p.isWearing(left ? net.minecraft.entity.player.EnumPlayerModelParts.LEFT_SLEEVE : net.minecraft.entity.player.EnumPlayerModelParts.RIGHT_SLEEVE)) {
            GlStateManager.enableBlend();
            sleeve.render(u);
            GlStateManager.disableBlend();
        }
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private static void still(ModelRenderer r) {
        r.rotationPointX = r.rotationPointY = r.rotationPointZ = 0;
        r.rotateAngleX = r.rotateAngleY = r.rotateAngleZ = 0;
    }
}
