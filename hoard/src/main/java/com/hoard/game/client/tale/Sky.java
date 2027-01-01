package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.rpg.story.Facts;

/** How the country looks for what we have done to it: green, starry, burning, dark, light. */
public final class Sky {
    /** What a scene is showing just now of the one that is coming home, 0 to 1, and which that is. */
    static String coming = "";
    static float come;
    static float night, dawn;
    /** Once there are days again: 0 morning, 1 evening. Whoever sits by a fire for long enough has the other. */
    static int hour;

    private Sky() {
    }

    /** How far down the sun is while she is fighting us for it, or less than nothing if we are not there. */
    public static float dusk = -1;

    /** Another game, another sky. */
    static void clear() {
        coming = "";
        come = night = dawn = 0;
        dusk = -1;
        hour = 0;
    }

    /** Every frame, for the game. */
    public static void set(Stage s) {
        set(s, Ours.TALE);
        if (coming.equals("hawthorn")) {
            Places.Place l = Hoard.places().one("lair hawthorn");
            s.spring = 0;
            s.springX = (float) l.x;
            s.springZ = (float) l.z;
            // Slowly over the first leaves, then as fast as wind.
            s.springFar = 1300 * come * come;
        } else if (coming.equals("dirge")) {
            s.lanterns = come;
            s.stars = .18f + .52f * come;
        } else if (coming.equals("kiln")) s.fires = come;
        else if (coming.equals("vesper") || coming.equals("dawn")) {
            s.vesper = 0;
            s.night = night;
            s.dawn = dawn;
            s.stars = Math.max(s.stars, night);
        }
        if (dusk >= 0) {
            // Out at the sun itself, while it is being fought over: that one is not in the sky, it is over there.
            s.vesper = 0;
            s.night = Math.max(s.night, dusk);
            s.stars = Math.max(s.stars, dusk);
        }
    }

    /** For a story that stands like this, whoever's it is: the title screen shows the last one played. */
    public static void set(Stage s, Facts f) {
        s.spring = f.flag("freed.hawthorn") ? 1 : 0;
        s.springFar = 0;
        s.lanterns = f.flag("freed.dirge") ? 1 : 0;
        s.stars = f.flag("freed.dirge") ? .7f : .18f;
        s.fires = f.flag("freed.kiln") ? 1 : 0;
        s.vesper = f.flag("freed.vesper") ? 0 : 1;
        // Between the sun and the morning there is one night, and it lasts for as long as nobody has settled who is to sit in the high seat.
        boolean dark = f.flag("freed.vesper") && !f.flag("dawn");
        s.dawn = f.flag("dawn") && hour == 0 ? 1 : 0;
        s.night = dark ? 1 : s.dawn;
        if (dark) s.stars = 1;
    }
}
