package com.riftfall.client;

import com.riftfall.entity.EntityRiftMob;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Which way trouble lies: the edge of the screen a blow came over, and a mark for each one out of sight that is about to land another. */
public final class Bearing {
    /** How near somebody has to be to matter when they cannot be seen, and how long a blow shows. */
    private static final double NEAR = 6;
    private static final int LASTS = 14, MOST = 4;
    private static double hurtX, hurtZ;
    private static int hurtAt = -LASTS;

    static void hurt(NBTTagCompound t) {
        hurtX = t.getDouble("x");
        hurtZ = t.getDouble("z");
        hurtAt = ClientState.tick;
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || ClientState.state == null || mc.thePlayer == null || mc.gameSettings.hideGUI || mc.currentScreen != null) return;
        int w = e.resolution.getScaledWidth(), h = e.resolution.getScaledHeight();
        double px = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * e.partialTicks;
        double pz = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * e.partialTicks;
        float yaw = mc.thePlayer.prevRotationYaw + (mc.thePlayer.rotationYaw - mc.thePlayer.prevRotationYaw) * e.partialTicks;
        Draw.begin();
        float age = ClientState.tick + e.partialTicks - hurtAt;
        if (age >= 0 && age < LASTS) edge(w, h, Math.toRadians(round(px, pz, yaw, hurtX, hurtZ)), 1 - age / LASTS);
        if (ClientState.state.fight && !ClientState.state.downed) {
            int n = 0;
            // Half of what the screen shows from side to side, less a little, or a mark would sit beside what it points at.
            double seen = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(mc.gameSettings.fovSetting / 2)) * w / h)) - 4;
            for (Entity o : mc.theWorld.loadedEntityList) {
                if (!(o instanceof EntityRiftMob)) continue;
                EntityRiftMob m = (EntityRiftMob) o;
                if (m.getHealth() <= 0 || !m.flag(EntityRiftMob.F_WINDUP) || Math.abs(m.posY - mc.thePlayer.posY) > 4) continue;
                if (Math.hypot(m.posX - px, m.posZ - pz) - m.width / 2 > NEAR) continue;
                double a = round(px, pz, yaw, m.posX, m.posZ);
                if (Math.abs(a) < seen) continue;
                chevron(w / 2f, h / 2f, Math.min(w, h) * .3f, (float) a);
                if (++n >= MOST) break;
            }
        }
        Draw.end();
    }

    /** Degrees clockwise from straight ahead, -180 to 180. */
    private static double round(double px, double pz, float yaw, double x, double z) {
        double a = Math.toDegrees(Math.atan2(-(x - px), z - pz)) - yaw;
        a %= 360;
        return a > 180 ? a - 360 : a < -180 ? a + 360 : a;
    }

    private static void edge(int w, int h, double a, float strength) {
        double right = Math.sin(a), ahead = Math.cos(a), ex = w * .22, ey = h * .28;
        int none = 0xC02010;
        int r = Draw.argb(none, (float) Math.max(0, right) * .6f * strength), l = Draw.argb(none, (float) Math.max(0, -right) * .6f * strength);
        int t = Draw.argb(none, (float) Math.max(0, ahead) * .3f * strength), b = Draw.argb(none, (float) Math.max(0, -ahead) * .6f * strength);
        Draw.gradient(0, 0, ex, h, l, none, none, l);
        Draw.gradient(w - ex, 0, ex, h, none, r, r, none);
        Draw.gradient(0, 0, w, ey, t, t, none, none);
        Draw.gradient(0, h - ey, w, ey, none, none, b, b);
    }

    /** Six hard squares, pointing outwards. */
    private static void chevron(float cx, float cy, float out, float a) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0);
        GlStateManager.rotate(a, 0, 0, 1);
        GlStateManager.translate(0, -out, 0);
        int dark = Draw.argb(Draw.SOOT, .8f), lit = 0xFF000000 | (ClientState.tick / 2 % 2 == 0 ? 0xFF5030 : 0xFFB080);
        for (int i = -2; i <= 2; i++) Draw.rect(i * 3 - 2.5, Math.abs(i) * 3 - 1, 5, 5, dark);
        for (int i = -2; i <= 2; i++) Draw.rect(i * 3 - 1.5, Math.abs(i) * 3, 3, 3, lit);
        GlStateManager.popMatrix();
    }
}
