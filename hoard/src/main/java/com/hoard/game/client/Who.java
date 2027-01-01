package com.hoard.game.client;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;

/** One of those who fight us, as he stands before us now: for a scene that wants to film him. */
public final class Who {
    public final double x, y, z;
    public final float yaw;
    public final Stage.Actor actor;
    public final Motion motion;

    private Who(Seen s) {
        x = s.x;
        y = s.y;
        z = s.z;
        yaw = s.yaw;
        actor = s.actor;
        motion = s.motion;
    }

    /** The nearest of this kind, or null. */
    public static Who of(String kind, double x, double z) {
        Seen best = null;
        double far = 1e9;
        for (Seen s : Cast.all()) {
            double d = (s.x - x) * (s.x - x) + (s.z - z) * (s.z - z);
            if (!s.ready() || !s.foe.kind.id.equals(kind) || d > far) continue;
            far = d;
            best = s;
        }
        return best == null ? null : new Who(best);
    }
}
