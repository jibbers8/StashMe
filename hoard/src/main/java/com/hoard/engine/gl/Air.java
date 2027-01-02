package com.hoard.engine.gl;

import com.hoard.engine.land.Light;

/** What colour the light and the sky are at this moment and in this part of the country. Worked out once a frame, then the same for everything drawn. */
final class Air {
    /** Towards what lights the land, and towards where the sun is seen, which is lower. */
    final float[] sun = new float[3], seen = new float[3];
    final float[] sunColour = new float[3], skyColour = new float[3], groundColour = new float[3], glowColour = new float[3];
    final float[] zenith = new float[3], west = new float[3], east = new float[3], sunGlow = new float[3], disc = new float[3];
    /** What the finished picture is tinted with, where it is dark and where it is light. */
    final float[] tintDark = new float[3], tintLight = new float[3];
    /** 1 when it is the light of the morning after that falls on the land. */
    float dawn;
    float haze, mist = 1;

    /** Sun, sky and ground as the land gets them, lamps, then the sky overhead, towards the sun, away from it, round the sun, and the sun itself. */
    private static final float[][] EVENING = {{3.3f, 1.85f, .9f}, {.15f, .23f, .56f}, {.1f, .075f, .13f}, {2.3f, 1.8f, 1.2f}, {.055f, .085f, .25f}, {1.5f, .52f, .17f}, {.3f, .19f, .31f}, {1.7f, .55f, .14f}, {4.6f, 2.05f, .5f}},
            NIGHT = {{.1f, .15f, .28f}, {.045f, .065f, .14f}, {.02f, .025f, .045f}, {2.3f, 1.8f, 1.2f}, {.006f, .011f, .035f}, {.02f, .03f, .07f}, {.02f, .03f, .07f}, {0, 0, 0}, {5, 1.4f, .3f}},
            DAWN = {{3.7f, 2.5f, 1.5f}, {.34f, .44f, .74f}, {.24f, .2f, .15f}, {2.3f, 1.8f, 1.2f}, {.12f, .27f, .7f}, {1.9f, 1.15f, .62f}, {.46f, .54f, .82f}, {1.9f, 1.05f, .45f}, {11, 7, 3}};
    /** The same for the plain look, whose numbers are colours and not light. */
    private static final float[][] EVENING_PLAIN = {{.66f, .52f, .34f}, {.68f, .66f, .8f}, {.46f, .42f, .5f}, {1.25f, 1.05f, .78f}, {.42f, .5f, .78f}, {1, .68f, .4f}, {.7f, .58f, .68f}, {0, 0, 0}, {1, .95f, .74f}},
            NIGHT_PLAIN = {{.1f, .12f, .2f}, {.24f, .27f, .4f}, {.13f, .13f, .2f}, {1.25f, 1.05f, .78f}, {.03f, .04f, .1f}, {.06f, .07f, .15f}, {.06f, .07f, .15f}, {0, 0, 0}, {1, .7f, .4f}},
            DAWN_PLAIN = {{.6f, .54f, .42f}, {.72f, .74f, .82f}, {.5f, .5f, .52f}, {1.25f, 1.05f, .78f}, {.45f, .64f, 1}, {1, .84f, .66f}, {.72f, .8f, .96f}, {0, 0, 0}, {1, 1, .9f}};

    /** How each kind of country changes the air over it, in the order of the kinds in Terrain: the sky overhead, the sky low down, what shade is lit by, dark and light parts of the finished picture, three numbers each; then haze and mist. */
    private static final float[][] PLACES = {
            {1, 1, 1, 1, 1, 1, 1, 1, 1, .93f, .97f, 1.1f, 1.02f, 1, .96f, 1, 1},
            {1.02f, .95f, 1.08f, 1.05f, .95f, .95f, .95f, .95f, 1.12f, .92f, .97f, 1.09f, 1.03f, 1, .95f, 1.1f, 1.15f},
            {.8f, 1.08f, .92f, .78f, .95f, .78f, .8f, 1.12f, .9f, .9f, 1.02f, 1.02f, .98f, 1.02f, .92f, 1.7f, 1.25f},
            {.9f, 1.08f, 1.16f, .86f, .9f, 1.2f, .95f, 1.05f, .92f, .91f, .99f, 1.08f, 1, 1, 1.02f, .75f, .8f},
            {1.02f, 1, .98f, 1.12f, 1.02f, .8f, 1, 1, 1, .94f, .97f, 1.08f, 1.04f, 1, .92f, 1.25f, 1.1f},
            {.97f, 1.02f, 1.02f, .97f, 1.02f, 1, .97f, 1.03f, .98f, .94f, .99f, 1.06f, 1.01f, 1.01f, .96f, .95f, 1}};
    private final float[] here = new float[17], want = new float[17];
    private boolean arrived;
    private double lastX, lastZ;

    /** Whose air we are in: the country round us, changing over a few seconds as we go. */
    boolean where(com.hoard.engine.land.Surface land, Stage s, float dt) {
        java.util.Arrays.fill(want, 0);
        for (int i = 0; i < 25; i++) {
            float[] p = PLACES[Math.max(0, Math.min(5, land.kind((int) s.x + (i % 5 - 2) * 14, (int) s.z + (i / 5 - 2) * 14)))];
            for (int k = 0; k < 17; k++) want[k] += p[k] / 25;
        }
        boolean far = Math.abs(s.x - lastX) + Math.abs(s.z - lastZ) > 40;
        float step = arrived && !far ? 1 - (float) Math.exp(-dt * .7) : 1;
        for (int k = 0; k < 17; k++) here[k] += (want[k] - here[k]) * step;
        arrived = true;
        lastX = s.x;
        lastZ = s.z;
        return step == 1;
    }

    /** How far the eye has opened: less light, wider. It takes a second or two over it. */
    float open = 1;
    float outside = 1;
    private final float[] veil = new float[3], least = new float[3];
    /** In the plain look nothing is ever darker than this, once our eyes are used to it. */
    private static final float[] LEAST = {.19f, .21f, .29f};

    /** @param roof how much of what is over us and round us has a roof on it, 0 to 1 */
    void adapt(float sky, float roof, float glow, float dt, boolean arrived) {
        float want = 1 + .95f * (float) Math.pow(1 - Math.min(1, sky + glow * .8f), 1.4);
        // Under a roof there is no such air.
        float out = ease(sky * 3.5f) * (1 - .8f * roof * roof);
        outside += (out - outside) * (arrived ? 1 : 1 - (float) Math.exp(-dt * 1.4));
        open += (want - open) * (arrived ? 1 : 1 - (float) Math.exp(-dt * 1.4));
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** How light somebody in the dark is at least. */
    private float reads;
    /** Whether it is the plain look. */
    private boolean plain;

    /** There is no mist at this quality, so where there should be a great deal of it the air itself is thicker. */
    boolean bare;

    void set(Stage s, boolean rich) {
        // The eye closes when something shines on us, and under a roof the far end of the nave must not go black for that.
        reads = rich ? .34f * (1 + (Math.min(1.25f, (float) Math.sqrt(1.95f / open)) - 1) * (1 - outside)) : .42f;
        plain = !rich;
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
        for (int c = 0; c < 3; c++) {
            zenith[c] *= here[c];
            west[c] *= here[3 + c];
            east[c] *= here[3 + c];
            sunGlow[c] *= here[3 + c] * Math.min(1, s.sun);
            skyColour[c] *= here[6 + c];
            tintDark[c] = here[9 + c];
            tintLight[c] = here[12 + c];
            // Every flame low and blue.
            glowColour[c] += ((c == 0 ? .1f : c == 1 ? .2f : .55f) - glowColour[c]) * s.hush;
        }
        haze = (rich ? .0008f : .0009f) * here[15] * (bare ? 1 + 1.2f * Math.max(0, here[15] - 1.25f) : 1);
        thin = 1 / 160f;
        mist = (1 - .35f * ease(night) * (1 - morning)) * here[16];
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

    /** In somebody's hall that is full of it: the far end goes green, and nothing of the evening comes in. */
    void deepen(float much, boolean rich) {
        float k = rich ? 1 : 2.6f;
        float[] to = {.022f * k, .07f * k, .066f * k};
        for (float[] c : new float[][]{zenith, west, east}) for (int i = 0; i < 3; i++) c[i] += (to[i] - c[i]) * much;
        for (int i = 0; i < 3; i++) {
            sunGlow[i] *= 1 - much;
            skyColour[i] *= 1 + much * (i == 0 ? -.25f : i == 1 ? .55f : .2f);
            groundColour[i] *= 1 + much * (i == 0 ? -.2f : i == 1 ? .5f : .25f);
            tintLight[i] *= 1 + much * (i == 0 ? -.07f : i == 1 ? .03f : 0);
        }
        haze += (.03f - haze) * much;
        thin += (1e-4f - thin) * much;
        mist *= 1 - much;
    }

    Shader give(Shader s, double eyeHeight, float far) {
        for (int c = 0; c < 3; c++) veil[c] = skyColour[c] * .06f * outside * here[15];
        for (int c = 0; c < 3; c++) least[c] = LEAST[c] * (.6f + .5f * (open - 1) + (plain ? .9f * Math.max(0, open - 1.5f) : 0));
        return s.set("uSun", sun).set("uLeast", least).set("uReads", reads).set("uSunSeen", seen).set("uSunColour", sunColour).set("uSkyColour", skyColour).set("uGroundColour", groundColour).set("uGlowColour", glowColour)
                .set("uZenith", zenith).set("uWest", west).set("uEast", east).set("uSunGlow", sunGlow).set("uDisc", disc).set("uDawn", dawn).set("uVeil", veil).set("uHaze", haze, thin, (float) eyeHeight, far);
    }
}
