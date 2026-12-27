package com.riftfall.client.living;

/** How one floor of the city looks: its skins, its light and its air. */
enum Theme {
    /** Grey daylight through what is left of a roof. */
    TERRACES("terraces", v(4.6f, 4.1f, 3.2f), v(-.40f, .82f, .34f), v(.13f, .15f, .16f), v(.17f, .175f, .155f), v(.0105f, 60, .030f),
            v(.62f, .36f, .14f), v(.16f, .55f, .44f), v(.17f, .040f, .036f));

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
