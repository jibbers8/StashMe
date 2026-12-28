package com.riftfall.client.weapon;

import com.riftfall.client.Draw;
import com.riftfall.client.Feel;
import com.riftfall.client.Icons;
import com.riftfall.core.WeaponType;
import com.riftfall.run.Arms;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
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
    private static final float[] AT = new float[3], SWAY = new float[4];
    private final Pose fingers = new Pose();
    private final Minecraft mc = Minecraft.getMinecraft();

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (mc.gameSettings.thirdPersonView != 0) return;
        float p = (float) e.renderPartialTicks;
        e.pitch += Kick.pitch(p);
        e.roll += Kick.roll(p) + Feel.roll();
    }

    @SubscribeEvent
    public void onHand(RenderHandEvent e) {
        // Between shifts there is nothing in it, and it is nobody's idea of a hand.
        if (com.riftfall.client.Staff.idle()) {
            e.setCanceled(true);
            return;
        }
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
        Feel.hand(SWAY);
        if (SWAY[1] < -1.2f) {
            // Dropped, and out of sight.
            GlStateManager.disableRescaleNormal();
            RenderHelper.disableStandardItemLighting();
            return;
        }
        GlStateManager.translate(SWAY[0], SWAY[1], SWAY[2]);
        if (SWAY[3] != 0) GlStateManager.rotate(SWAY[3], 0, 0, 1);

        Hands h = Hands.of(p);
        WeaponType type = ((com.riftfall.item.ItemRiftWeapon) s.getItem()).type;
        if (h.type != type) h.play(type, Arms.DROP, 1, 1, false);
        Look k = Look.of(type);
        int tier = Look.tier(s);
        float scale = k.scale * k.near;
        Pose r = h.right();
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-r.v[6], 0, 1, 0);
        one(p, h, k, r, scale, tier, k.leftHanded());
        if (k.twoHanded() && !h.away) {
            r.point(k.up(k.other) * k.near, 0, AT);
            // Overhead it would lie right across the view, so it slips out of the corner of the eye instead.
            float x = r.v[0] + AT[0], y = r.v[1] + AT[1], up = Math.max(0, Math.min(1, (y + .15f) / .3f));
            x += (-1.1f - x) * up;
            y += (-1 - y) * up;
            float z = r.v[2] + AT[2], f = h.free(fingers);
            if (f > 0) {
                // Off the haft for a moment.
                x += (fingers.v[0] - x) * f;
                y += (fingers.v[1] - y) * f;
                z += (fingers.v[2] - z) * f;
            }
            if (f > 0 || up < 1) Grip.draw(p, f > .5f ? fingers : r, x, y, z, true, f <= .5f);
            if (f > 0 && h.shown != null) offer(h, x, y, z);
        } else if (k != Look.TWIN_FANGS && h.free(fingers) > 0) {
            Grip.draw(p, fingers, fingers.v[0], fingers.v[1], fingers.v[2], !k.leftHanded(), false);
            if (h.shown != null) offer(h, fingers.v[0], fingers.v[1], fingers.v[2]);
        }
        if (h.furious) Overgrowth.draw(h, r, k, scale);
        if (k == Look.GALEBOW) string(p, h, r, scale);
        GlStateManager.popMatrix();
        if (k == Look.TWIN_FANGS) {
            Pose l = h.left();
            GlStateManager.pushMatrix();
            GlStateManager.rotate(-l.v[6], 0, 1, 0);
            one(p, h, k, l, scale, tier, true);
            GlStateManager.popMatrix();
            Trail.draw(h, k, scale, true, this);
        }
        if (!h.away) Trail.draw(h, k, scale, false, this);
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
    }

    /** What has just been picked up, over the hand that is holding it. A picture, but one with a side to it. */
    private static void offer(Hands h, float x, float y, float z) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + .27f, z + .02f);
        GlStateManager.rotate(18 * Pose.sin(h.age() * .12f), 0, 1, 0);
        GlStateManager.scale(1, -1, 1);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        Draw.fullLight();
        for (int i = 4; i >= 0; i--) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, -i * .012f);
            Icons.held(h.shown, .34f, i == 0 ? 0xFFFFFF : 0x4A4034);
            GlStateManager.popMatrix();
        }
        Draw.restoreLight();
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /** The hand on the bowstring: up from below to take hold of it, back with it, and away once it is let go. */
    private void string(EntityPlayerSP p, Hands h, Pose r, float scale) {
        float there = h.holding() ? Math.min(1, h.age() / 4) : h.move == Arms.LET_GO ? Math.max(0, 1 - h.age() / 5) : 0;
        if (there <= 0) return;
        there *= there * (3 - 2 * there);
        r.point(0, (Props.STRING + (h.holding() ? Props.pull(h) : 9) + .6f) * scale / 16, AT);
        fingers.set(r);
        fingers.v[5] += 60;
        Grip.draw(p, fingers, .3f + (r.v[0] + AT[0] - .3f) * there, -1.1f + (r.v[1] + AT[1] + 1.1f) * there, -.5f + (r.v[2] + AT[2] + .5f) * there, false, false);
    }

    private void one(EntityPlayerSP p, Hands h, Look k, Pose o, float scale, int tier, boolean left) {
        Grip.draw(p, o, o.v[0], o.v[1], o.v[2], left, false);
        if (h.away) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(o.v[0], o.v[1], o.v[2]);
        GlStateManager.pushMatrix();
        o.rotate();
        k.draw(h, tier, scale);
        if (k == Look.GALEBOW) Props.bow(h, scale);
        GlStateManager.popMatrix();
        Props.lights(h, k, o, scale, tier, 0, 0);
        GlStateManager.popMatrix();
    }

    @Override
    public void hand(Pose p, float[] out) {
        out[0] = p.v[0];
        out[1] = p.v[1];
        out[2] = p.v[2];
    }
}
