package com.hoard.game.client.tale;

import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Window;
import com.hoard.rpg.Lord;
import com.hoard.rpg.glass.Herald;

/** A lord who gets up without a scene, because we have seen that one or have just hit him, is announced all the same: his cloth at the side of the picture, for as long as it takes to read, and nobody stops for it. */
public final class Greeting {
    private static final float LONG = 4.2f;
    private static Lord who;
    private static float age;

    private Greeting() {
    }

    /** He has got up. */
    public static void of(String id) {
        // Whoever has been announced in a scene has been announced.
        if (id.equals(Acted.named) && com.hoard.game.client.Client.ticks() - Acted.namedAt < 400) return;
        who = Lord.of(id);
        age = 0;
        if (who != null) Noises.near("music.herald." + who.house.name().toLowerCase(java.util.Locale.ROOT), .8f, 1);
    }

    public static void draw(Window w, float step) {
        if (who == null) return;
        age += step;
        if (age > LONG) who = null;
        else Herald.draw(w, who, age, LONG - age);
    }
}
