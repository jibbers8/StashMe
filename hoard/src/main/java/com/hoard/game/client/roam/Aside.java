package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** One of the places off the way. It stands where it stands, whether anybody comes or not, and remembers whoever did. */
abstract class Aside extends Play {
    /** How near one has to have been for it to count as found. */
    double finds = 9;
    /** From how far off there is anything of it to see. */
    double shows = 110;
    /** The way things stood when we last came near; what changes while we are here is up to each of them. */
    boolean done;
    private boolean told;

    Aside(String id) {
        super(id);
        mark = "aside " + id;
        shared = false;
    }

    static Places.Place spot(String name) {
        return Hoard.places().one(name);
    }

    static double far(EntityPlayerSP p, Places.Place m) {
        return m == null ? 1e9 : Math.sqrt((p.posX - m.x) * (p.posX - m.x) + (p.posY - m.y) * (p.posY - m.y) + (p.posZ - m.z) * (p.posZ - m.z));
    }

    /** How far off it is, or the nearest part of it. */
    double away(EntityPlayerSP p) {
        Places.Place m = spot(mark);
        return Math.hypot(m.x - p.posX, m.z - p.posZ);
    }

    /** Everything that has to be there is there. */
    boolean built() {
        return spot(mark) != null;
    }

    void here() {
        Places.Place m = spot(mark);
        x = m.x;
        y = m.y;
        z = m.z;
        yaw = m.yaw;
        cast.clear();
        done = Passing.flag("aside." + id);
        told = Passing.flag("found.aside " + id);
        beat(0);
        set();
    }

    void look(EntityPlayerSP p) {
        if (told || p.getDistance(x, y, z) > finds) return;
        told = true;
        Passing.ask("found", "aside " + id);
    }

    /** It has given what it had to give. */
    void finish() {
        done = true;
        Passing.ask("flag", "aside." + id);
        gift(id);
    }

    /** Whether we have been told to go on doing nothing: Stage first, so that it can look at the picture. */
    void frame(Stage s, EntityPlayerSP p, float dt) {
    }

    static boolean facing(Stage s, double x, double z, double within) {
        return Math.abs(Sight.aside(s, x, z)) < within;
    }
}
