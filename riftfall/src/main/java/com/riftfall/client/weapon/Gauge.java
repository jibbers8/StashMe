package com.riftfall.client.weapon;

import com.riftfall.client.ClientState;
import com.riftfall.client.Draw;
import com.riftfall.core.Blow;
import com.riftfall.core.Cadence;
import com.riftfall.core.WeaponType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** A few pixels under the crosshair: the beat, whatever the weapon is holding, and when its second action is back. */
public final class Gauge {
    private static final int W = 26;
    private final Minecraft mc = Minecraft.getMinecraft();
    private float shown;

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS || !Controls.active(mc) || mc.gameSettings.thirdPersonView == 2) return;
        Hands h = Hands.of(mc.thePlayer);
        if (h.type == null) return;
        ScaledResolution r = e.resolution;
        Draw.begin();
        GlStateManager.pushMatrix();
        GlStateManager.translate(r.getScaledWidth() / 2, r.getScaledHeight() / 2 + 11, 0);
        boolean drew = bar(h);
        second(h, drew ? 5 : 0);
        GlStateManager.popMatrix();
        Draw.end();
        // The overlay code after this expects blending to be on.
        GlStateManager.enableBlend();
    }

    private boolean bar(Hands h) {
        WeaponType t = h.type;
        if (h.holding() && t != WeaponType.OATHBLADE) {
            float d = h.drawn();
            trough(Math.min(1, d), d > 1 ? 0xFFFFFF : d >= 1 ? 0xFFD98A : 0xB9A276, 1);
            return true;
        }
        if (t == WeaponType.CINDER_STAFF) {
            if (h.out > 0) {
                trough(1 - h.out / 55f, 0x5A5F58, .8f);
                return true;
            }
            if (h.heat < .02f) return false;
            boolean near = h.heat > .8f && (ClientState.tick & 2) == 0;
            trough(h.heat, near ? 0xFFFFFF : Draw.mix(0xFFC95E, 0xE8743B, h.heat), 1);
            return true;
        }
        if (t == WeaponType.STARWAND) {
            if (h.stars == 0) return false;
            for (int i = 0; i < 5; i++) {
                int x = -14 + i * 6;
                Draw.rect(x, 0, 4, 4, 0xA00E1110);
                if (i < h.stars) Draw.rect(x + 1, 1, 2, 2, 0xFFDDF07E);
            }
            return true;
        }
        if (t == WeaponType.VOID_REPEATER) {
            if (h.hum() < .05f) return false;
            trough(h.ramp, Draw.mix(0x7A5FA6, 0xE7D8FF, h.ramp), Math.min(1, h.hum() * 2));
            return true;
        }
        Blow b = h.blow();
        if (b == null || h.age() > h.length() + Cadence.LATE + 1) return false;
        // The bright end is where a fresh press lands best.
        float len = h.length(), at = Math.min(1, h.age() / len), from = 1 - Cadence.early(h.length()) / len;
        trough(at, h.rang ? 0xFFD98A : 0x9A9C8E, .85f);
        double x = -W / 2 + 1 + (W - 2) * from;
        Draw.rect(x, 0, W / 2 - 1 - x, 3, Draw.argb(at >= from ? 0xFFFFFF : 0xB9A276, at >= from ? .95f : .75f));
        return true;
    }

    private static void trough(float f, int color, float alpha) {
        Draw.rect(-W / 2, -1, W, 5, Draw.argb(Draw.SOOT, .6f * alpha));
        Draw.rect(-W / 2 + 1, 0, W - 2, 3, Draw.argb(Draw.STONE, .7f * alpha));
        Draw.rect(-W / 2 + 1, 0, (W - 2) * Draw.clamp(f, 0, 1), 3, Draw.argb(color, alpha));
    }

    /** Filling while the second action comes back, then a wink when it is ready. */
    private void second(Hands h, int y) {
        if (h.cooldown > 0 && h.cooldownMax > 12) {
            shown = 1;
            float f = 1 - (h.cooldown - ClientState.partial) / h.cooldownMax;
            Draw.rect(-W / 2, y, W, 3, Draw.argb(Draw.SOOT, .5f));
            Draw.rect(-W / 2 + 1, y + 1, (W - 2) * Draw.clamp(f, 0, 1), 1, Draw.argb(0x7FC7A0, .8f));
        } else if (shown > .02f) {
            shown *= .93f;
            Draw.rect(-W / 2 + 1, y + 1, W - 2, 1, Draw.argb(0xFFFFFF, shown));
        }
    }
}
