package com.hoard.engine.gl;

import com.hoard.engine.land.Light;

/** What colour the light and the sky are at this moment and in this part of the country. Worked out once a frame, then the same for everything drawn. */
final class Air {
    /** Towards what lights the land, and towards where the sun is seen, which is lower. */
    final float[] sun = new float[3], seen = new float[3];
    final float[] sunColour = new float[3], skyColour = new float[3], groundColour = new float[3], glowColour = new float[3];
    final float[] zenith = new float[3], west = new float[3], east = new float[3], sunGlow = new float[3], disc = new float[3];
    /** What the finished picture is tinted with, where it is dark and where it is light. */
    final float[] tintDark = {.93f, .97f, 1.1f}, tintLight = {1.02f, 1, .96f};
    /** 1 when it is the light of the morning after that falls on the land. */
    float dawn;
    float haze, mist = 1;

    /** Sun, sky and ground as the land gets them, lamps, then the sky overhead, towards the sun, away from it, round the sun, and the sun itself. */
    private static final float[][] EVENING = {{3.3f, 1.85f, .9f}, {.15f, .23f, .56f}, {.1f, .075f, .13f}, {3f, 1.9f, 1.1f}, {.055f, .085f, .25f}, {1.5f, .52f, .17f}, {.3f, .19f, .31f}, {1.7f, .55f, .14f}, {4.6f, 2.05f, .5f}},
            NIGHT = {{.1f, .15f, .28f}, {.045f, .065f, .14f}, {.02f, .025f, .045f}, {3f, 1.9f, 1.1f}, {.006f, .011f, .035f}, {.02f, .03f, .07f}, {.02f, .03f, .07f}, {0, 0, 0}, {5, 1.4f, .3f}},
            DAWN = {{3.7f, 2.5f, 1.5f}, {.34f, .44f, .74f}, {.24f, .2f, .15f}, {3f, 1.9f, 1.1f}, {.12f, .27f, .7f}, {1.9f, 1.15f, .62f}, {.46f, .54f, .82f}, {1.9f, 1.05f, .45f}, {11, 7, 3}};
    /** The same for the plain look, whose numbers are colours and not light. */
    private static final float[][] EVENING_PLAIN = {{.66f, .52f, .34f}, {.68f, .66f, .8f}, {.46f, .42f, .5f}, {1.25f, 1.05f, .78f}, {.42f, .5f, .78f}, {1, .68f, .4f}, {.7f, .58f, .68f}, {0, 0, 0}, {1, .95f, .74f}},
            NIGHT_PLAIN = {{.1f, .12f, .2f}, {.24f, .27f, .4f}, {.13f, .13f, .2f}, {1.25f, 1.05f, .78f}, {.03f, .04f, .1f}, {.06f, .07f, .15f}, {.06f, .07f, .15f}, {0, 0, 0}, {1, .7f, .4f}},
            DAWN_PLAIN = {{.6f, .54f, .42f}, {.72f, .74f, .82f}, {.5f, .5f, .52f}, {1.25f, 1.05f, .78f}, {.45f, .64f, 1}, {1, .84f, .66f}, {.72f, .8f, .96f}, {0, 0, 0}, {1, 1, .9f}};

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    void set(Stage s, boolean rich) {
        float night = Math.max(0, Math.min(1, s.night)), morning = Math.max(0, Math.min(1, s.dawn));
        float[][] a = rich ? EVENING : EVENING_PLAIN, n = rich ? NIGHT : NIGHT_PLAIN, d = rich ? DAWN : DAWN_PLAIN;
        float[][] to = {sunColour, skyColour, groundColour, glowColour, zenith, west, east, sunGlow, disc};
        // The sun has gone before the sky has: what it lights fades first, the sky last.
        float[] nights = {ease(night * 1.7f), ease(night * 1.2f), ease(night * 1.3f), 0, ease(night), ease(night * 1.1f - .1f), ease(night * 1.15f), ease(night * 1.4f), ease(night)};
        for (int i = 0; i < 9; i++)
            for (int c = 0; c < 3; c++) {
                float v = a[i][c] + (n[i][c] - a[i][c]) * nights[i];
                float m = i == 0 ? ease(morning * 1.3f - .3f) : i == 4 ? ease(morning * 1.1f - .1f) : ease(morning * 1.2f);
                to[i][c] = v + (d[i][c] - v) * m;
            }
        dawn = morning > .05f ? 1 : 0;
        // What little light the night has goes out as the first of the morning comes in, so nobody sees the shadows change sides.
        if (morning > 0) for (int c = 0; c < 3; c++) sunColour[c] *= Math.min(1, Math.abs(morning - .05f) * 14);
        System.arraycopy(dawn > 0 ? Light.MORNING : Light.EVENING, 0, sun, 0, 3);
        float flat = (float) Math.hypot(sun[0], sun[2]), up = (float) Math.toRadians(morning > 0 ? -13 + 30 * ease(morning) : 13.5f - 28 * ease(night));
        seen[0] = (float) (sun[0] / flat * Math.cos(up));
        seen[1] = (float) Math.sin(up);
        seen[2] = (float) (sun[2] / flat * Math.cos(up));
        haze = rich ? .0008f : .0009f;
        thin = 1 / 160f;
        mist = 1 - .35f * ease(night) * (1 - morning);
    }

    private float thin = 1 / 160f;

    /** The eye is under water: everything is near, green and dim. */
    void drown(boolean rich) {
        float k = rich ? 1 : 3.2f;
        for (float[] c : new float[][]{zenith, west, east}) {
            c[0] = .018f * k;
            c[1] = .05f * k;
            c[2] = .056f * k;
        }
        java.util.Arrays.fill(sunGlow, 0);
        for (int i = 0; i < 3; i++) sunColour[i] *= .3f;
        haze = .11f;
        thin = 1e-4f;
        mist = 0;
    }

    Shader give(Shader s, double eyeHeight, float far) {
        return s.set("uSun", sun).set("uSunSeen", seen).set("uSunColour", sunColour).set("uSkyColour", skyColour).set("uGroundColour", groundColour).set("uGlowColour", glowColour)
                .set("uZenith", zenith).set("uWest", west).set("uEast", east).set("uSunGlow", sunGlow).set("uDisc", disc).set("uDawn", dawn).set("uHaze", haze, thin, (float) eyeHeight, far);
    }
}
