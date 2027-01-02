package com.hoard.game.client;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Pose;
import com.hoard.game.foe.EntityFoe;

/** One of those who fight us, for whoever wants to talk to him: the body that is on the stage already, and not a second one. */
public final class Lords {
    private final Seen seen;

    private Lords(Seen s) {
        seen = s;
    }

    /** Null until he has been seen. */
    public static Lords of(EntityFoe f) {
        Seen s = Cast.seen(f);
        return s == null || !s.ready() ? null : new Lords(s);
    }

    /** Whether one of them is this near. */
    public static boolean by(net.minecraft.entity.Entity p, double far) {
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityFoe && !((EntityFoe) o).isDead && com.hoard.rpg.Lord.of(((EntityFoe) o).kind.id) != null && p.getDistanceSqToEntity((EntityFoe) o) < far * far) return true;
        return false;
    }

    public EntityFoe foe() {
        return seen.foe;
    }

    public boolean here() {
        return Cast.seen(seen.foe) == seen;
    }

    public Role role() {
        return seen.role;
    }

    public Pose pose() {
        return seen.pose;
    }

    public Stage.Actor actor() {
        return seen.actor;
    }

    public Motion motion() {
        return seen.motion;
    }

    public double x() {
        return seen.x;
    }

    public double y() {
        return seen.y;
    }

    public double z() {
        return seen.z;
    }

    public float yaw() {
        return seen.yaw;
    }

    /** He does that with his hands while he talks, for as long as the server has nothing else for him to do. */
    public void says(Act a) {
        seen.says = a;
    }
}
