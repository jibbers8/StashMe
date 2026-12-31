package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Somewhere to look from, and how to get there from somewhere else. */
final class Camera {
    double x, y, z;
    float yaw, pitch, fov = 50;

    Camera at(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    Camera towards(double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        return this;
    }

    Camera of(Stage s) {
        x = s.x;
        y = s.y;
        z = s.z;
        yaw = s.yaw;
        pitch = s.pitch;
        fov = s.fov;
        return this;
    }

    void set(Stage s) {
        s.x = x;
        s.y = y;
        s.z = z;
        s.yaw = yaw;
        s.pitch = pitch;
        s.fov = fov;
    }

    /** Moves the stage's own eye this far, 0 to 1, over to here. */
    void ease(Stage s, float k) {
        s.x += (x - s.x) * k;
        s.y += (y - s.y) * k;
        s.z += (z - s.z) * k;
        s.yaw += MathHelper.wrapAngleTo180_float(yaw - s.yaw) * k;
        s.pitch += (pitch - s.pitch) * k;
        s.fov += (fov - s.fov) * k;
    }

    static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** As far from here to there as nothing is in the way, less a little. */
    static double clear(double x, double y, double z, double tx, double ty, double tz) {
        World w = Minecraft.getMinecraft().theWorld;
        MovingObjectPosition m = w.rayTraceBlocks(new Vec3(x, y, z), new Vec3(tx, ty, tz), false, true, false);
        double all = Math.sqrt((tx - x) * (tx - x) + (ty - y) * (ty - y) + (tz - z) * (tz - z));
        return m == null || m.hitVec == null ? all : Math.max(0, m.hitVec.distanceTo(new Vec3(x, y, z)) - .25);
    }
}
