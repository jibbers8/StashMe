package com.riftfall.client.living;

/** How one floor of the city looks: its surfaces, which way its leaves turn, and its air. */
enum Theme {
    /** Grey daylight through what is left of a roof. */
    TERRACES("terraces", v(-.40f, .82f, .34f), v(.085f, .125f, .128f), 34),
    /** Lamplight, and what lamplight does not get to. */
    STAFF("staff", v(.30f, .90f, .10f), v(.020f, .024f, .024f), 40);

    final String sheet;
    final float[] sunWay, fog;
    final float haze;
    /** How much of its breathing the walls do. The Staff Room has been asked to keep it down. */
    final float calm;

    Theme(String sheet, float[] sunWay, float[] fog, float haze) {
        this.sheet = sheet;
        float l = (float) Math.sqrt(sunWay[0] * sunWay[0] + sunWay[1] * sunWay[1] + sunWay[2] * sunWay[2]);
        this.sunWay = v(sunWay[0] / l, sunWay[1] / l, sunWay[2] / l);
        this.fog = fog;
        this.haze = haze;
        calm = ordinal() == 0 ? 1 : .12f;
    }

    private static float[] v(float a, float b, float c) {
        return new float[]{a, b, c};
    }
}
