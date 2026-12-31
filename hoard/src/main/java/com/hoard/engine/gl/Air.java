package com.hoard.engine.gl;

import com.hoard.engine.land.Light;

/** What colour the light and the sky are at this moment and in this part of the country. Worked out once a frame, then the same for everything drawn. */
final class Air {
    /** Towards what lights the land, and towards where the sun is seen, which is lower. */
    final float[] sun = new float[3], seen = new float[3];
    final float[] sunColour = new float[3], skyColour = new float[3], groundColour = new float[3], glowColour = new float[3];
    final float[] zenith = new float[3], west = new float[3], east = new float[3], sunGlow = new float[3];
    float haze;

    private static final float[][] EVENING = {{3.3f, 1.5f, .58f}, {.2f, .23f, .44f}, {.2f, .12f, .1f}, {3.4f, 1.7f, .7f}, {.06f, .1f, .27f}, {1.7f, .66f, .2f}, {.32f, .22f, .32f}, {2.2f, .8f, .2f}};
    /** The same for the plain look, whose numbers are colours and not light. */
    private static final float[][] EVENING_PLAIN = {{.72f, .5f, .3f}, {.5f, .48f, .6f}, {.3f, .27f, .33f}, {1, .85f, .6f}, {.36f, .42f, .66f}, {.98f, .62f, .36f}, {.62f, .5f, .6f}, {0, 0, 0}};

    void set(Stage s, boolean rich) {
        float[][] a = rich ? EVENING : EVENING_PLAIN, to = {sunColour, skyColour, groundColour, glowColour, zenith, west, east, sunGlow};
        for (int i = 0; i < 8; i++) System.arraycopy(a[i], 0, to[i], 0, 3);
        System.arraycopy(Light.EVENING, 0, sun, 0, 3);
        float flat = (float) Math.hypot(sun[0], sun[2]), up = (float) Math.toRadians(14);
        seen[0] = (float) (sun[0] / flat * Math.cos(up));
        seen[1] = (float) Math.sin(up);
        seen[2] = (float) (sun[2] / flat * Math.cos(up));
        haze = rich ? .0011f : .0009f;
    }

    Shader give(Shader s, double eyeHeight, float far) {
        return s.set("uSun", sun).set("uSunSeen", seen).set("uSunColour", sunColour).set("uSkyColour", skyColour).set("uGroundColour", groundColour).set("uGlowColour", glowColour)
                .set("uZenith", zenith).set("uWest", west).set("uEast", east).set("uSunGlow", sunGlow).set("uHaze", haze, 1 / 160f, (float) eyeHeight, far);
    }
}
