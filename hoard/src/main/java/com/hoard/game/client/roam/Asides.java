package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;

import net.minecraft.client.entity.EntityPlayerSP;

import java.util.ArrayList;
import java.util.List;

/** What stands off the way and has something about it. */
final class Asides {
    private static final List<Play> HERE = new ArrayList<Play>();

    private Asides() {
    }

    static List<Play> here() {
        return HERE;
    }

    static void clear() {
        HERE.clear();
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        for (Play a : new ArrayList<Play>(HERE)) {
            a.t += dt;
            Hand.run(a, s, p, dt);
        }
    }
}
