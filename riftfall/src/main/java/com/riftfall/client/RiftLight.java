package com.riftfall.client;

import com.riftfall.Riftfall;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * Colours the light itself. Flames burn warm and the dark between them is cold, in a different way for each act.
 * Vanilla works its light map out just before the fog is coloured, so this replaces it there and nowhere else.
 */
public final class RiftLight {
    /** Unlit, half lit and fully lit, for the undercroft, the casting floor and the belfry. */
    private static final float[][][] ACTS = {
            {{.18f, .27f, .255f}, {.58f, .50f, .37f}, {1.06f, .90f, .66f}},
            {{.33f, .20f, .165f}, {.70f, .45f, .30f}, {1.10f, .84f, .58f}},
            {{.31f, .36f, .47f}, {.56f, .54f, .53f}, {1.06f, .95f, .78f}},
    };
    private DynamicTexture map;
    private float flicker = 1, aim = 1;
    private int tick;

    @SubscribeEvent
    public void onFog(EntityViewRenderEvent.FogColors e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.theWorld.provider.getDimensionId() != Riftfall.dimension) return;
        if (map == null) map = ReflectionHelper.getPrivateValue(EntityRenderer.class, mc.entityRenderer, "field_78513_d", "lightmapTexture");
        if (ClientState.tick != tick) {
            tick = ClientState.tick;
            if (tick % 3 == 0) aim = .93f + mc.theWorld.rand.nextFloat() * .1f;
            flicker += (aim - flicker) * .35f;
        }
        int act = ClientState.state == null ? 0 : ClientState.state.act % ACTS.length;
        float[][] c = ACTS[act];
        float gamma = mc.gameSettings.gammaSetting;
        int[] out = map.getTextureData();
        for (int block = 0; block < 16; block++) {
            float t = block / 15f;
            t = (float) Math.pow(t, 1.45) * (block == 0 ? 1 : flicker);
            int rgb = 0;
            for (int k = 0; k < 3; k++) {
                float v = t < .4f ? c[0][k] + (c[1][k] - c[0][k]) * t / .4f : c[1][k] + (c[2][k] - c[1][k]) * (t - .4f) / .6f;
                v = Math.min(1, v);
                // The brightness slider still works.
                float lifted = 1 - (1 - v) * (1 - v) * (1 - v) * (1 - v);
                v += (lifted - v) * gamma * .45f;
                rgb = rgb << 8 | (int) (v * 255);
            }
            for (int sky = 0; sky < 16; sky++) out[sky * 16 + block] = 0xFF000000 | rgb;
        }
        map.updateDynamicTexture();
    }
}
