package com.riftfall.client;

import com.riftfall.core.Ability;

/** The one way to draw a skill's picture. Every screen goes through here, so the art can change in one place. */
public final class Icons {
    private Icons() {}

    /** Draws the icon with its top left corner at x, y, filling size by size pixels. */
    public static void ability(Ability a, float x, float y, float size) {
        Draw.item(Hud.icon(a), x, y, size / 16f);
    }
}
