package com.riftfall.client.living;

/** How one floor of the city looks: its surfaces, which way its leaves turn, and its air. */
enum Theme {
    /** Grey daylight through what is left of a roof. */
    TERRACES("terraces", v(-.40f, .82f, .34f), v(.085f, .125f, .128f), 34);

    final String sheet;
    final float[] sunWay, fog;
    final float haze;

    Theme(String sheet, float[] sunWay, float[] fog, float haze) {
        this.sheet = sheet;
        float l = (float) Math.sqrt(sunWay[0] * sunWay[0] + sunWay[1] * sunWay[1] + sunWay[2] * sunWay[2]);
        this.sunWay = v(sunWay[0] / l, sunWay[1] / l, sunWay[2] / l);
        this.fog = fog;
        this.haze = haze;
    }

    private static float[] v(float a, float b, float c) {
        return new float[]{a, b, c};
    }
}
