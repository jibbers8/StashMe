package com.riftfall.client;

import com.riftfall.Riftfall;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * Colours the light itself. Flames burn warm, daylight falls cold through the holes the bell made, and what neither reaches is
 * never quite black. Each act has its own of all three. The two are told apart by the game's own two kinds of light.
 * Vanilla works its light map out just before the fog is coloured, so this replaces it there and nowhere else.
 */
public final class RiftLight {
    /** The dark, a flame a little way off, a flame close by, and daylight, for the undercroft, the casting floor and the belfry. */
    private static final float[][][] ACTS = {
            {{.21f, .26f, .26f}, {.62f, .47f, .29f}, {1.05f, .80f, .50f}, {.62f, .78f, .82f}},
            {{.25f, .22f, .235f}, {.74f, .49f, .30f}, {1.10f, .82f, .52f}, {.62f, .70f, .80f}},
            {{.18f, .21f, .29f}, {.50f, .41f, .30f}, {.95f, .75f, .50f}, {.54f, .60f, .75f}},
    };
    /** The same for each part of the living city. */
    private static final float[][][] CITY = {
            {{.18f, .225f, .23f}, {.72f, .50f, .28f}, {1.12f, .82f, .47f}, {.95f, 1.05f, .90f}},
            {{.078f, .102f, .116f}, {.76f, .52f, .30f}, {1.70f, 1.26f, .76f}, {.80f, .95f, .90f}},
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
        int theme = ClientState.theme();
        float[][] c = theme >= 0 ? CITY[theme % CITY.length] : ACTS[ClientState.state == null ? 0 : ClientState.state.act % ACTS.length];
        float gamma = mc.gameSettings.gammaSetting;
        int[] out = map.getTextureData();
        for (int sky = 0; sky < 16; sky++) {
            // Daylight is thrown a long way down, so it fades more slowly than a flame does.
            float day = (float) Math.pow(sky / 15f, 1.25);
            for (int block = 0; block < 16; block++) {
                float f = (float) Math.pow(block / 15f, 1.05) * (block == 0 ? 1 : flicker);
                int rgb = 0;
                for (int k = 0; k < 3; k++) {
                    float warm = f < .5f ? c[1][k] * f * 2 : c[1][k] + (c[2][k] - c[1][k]) * (f - .5f) * 2;
                    float v = Math.min(1, c[0][k] + warm * (1 - c[0][k] * .6f) + c[3][k] * day * (1 - Math.min(1, warm) * .55f));
                    // The brightness slider still works.
                    float lifted = 1 - (1 - v) * (1 - v) * (1 - v) * (1 - v);
                    v += (lifted - v) * gamma * .45f;
                    rgb = rgb << 8 | (int) (v * 255);
                }
                out[sky * 16 + block] = 0xFF000000 | rgb;
            }
        }
        map.updateDynamicTexture();
    }
}
