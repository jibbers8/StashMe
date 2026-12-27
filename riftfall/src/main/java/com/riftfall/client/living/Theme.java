package com.riftfall.client.living;

/** How one floor of the city looks: its skins, its light and its air. */
enum Theme {
    /** Late sun on white ceramic, high above the haze. */
    TERRACES("terraces", v(2.75f, 1.72f, .82f), v(-.62f, .50f, .42f), v(.12f, .22f, .36f), v(.70f, .43f, .24f), v(.0045f, 58, .055f),
            v(1.0f, .40f, .05f), v(.10f, .95f, .66f), v(.33f, .035f, .045f));

    final String skins;
    final float[] sun, sunWay, sky, fog, haze, vein, trace, deep;

    Theme(String skins, float[] sun, float[] sunWay, float[] sky, float[] fog, float[] haze, float[] vein, float[] trace, float[] deep) {
        this.skins = skins;
        this.sun = sun;
        float l = (float) Math.sqrt(sunWay[0] * sunWay[0] + sunWay[1] * sunWay[1] + sunWay[2] * sunWay[2]);
        this.sunWay = v(sunWay[0] / l, sunWay[1] / l, sunWay[2] / l);
        this.sky = sky;
        this.fog = fog;
        this.haze = haze;
        this.vein = vein;
        this.trace = trace;
        this.deep = deep;
    }

    private static float[] v(float a, float b, float c) {
        return new float[]{a, b, c};
    }
}
