package com.hoard.game.client.roam;

import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;

/**
 * Something small that we may notice or not. There is nothing to do about it. It was on its way before it came into sight and goes on when
 * we have gone by; the {@link Hand} only sees to it that its way and ours cross about now.
 */
abstract class Note extends Play {
    /** It comes out from behind something; it is there when we come round something; it is already there far off; it only needs the sky or the air; it is on the water. */
    static final int COMES = 0, WAITS = 1, THERE = 2, AIR = 3, WATER = 4;
    final int how;
    /** The parts of the country it belongs to, or "" for all of them. */
    final String where;
    /** Whether it wants grass underfoot, or a road, or would like to stand against the sky. */
    boolean green, road, sky;
    /** Where it comes from, and where it is going. */
    double inX, inZ, outX, outZ;
    /** Which way we were walking when it began, in degrees. */
    float heading;
    float age, inView, unseen;
    boolean seen;
    /** The time it was last here, so that it is not here again too soon. */
    double last = -9999;
    int high = 1;
    /** How far behind the first the last of them comes. */
    double tail;
    private final String[] who;

    Note(String id, int how, String where, double least, double most, String... who) {
        super(id);
        this.how = how;
        this.where = where;
        this.least = least;
        this.most = most;
        this.who = who;
    }

    @Override
    boolean may() {
        for (String w : who) if (!Roles.has(w)) return false;
        return true;
    }

    /** Somebody at the place it comes from, with a little to one side and behind. */
    Body come(String kind, double side, double behind) {
        double dx = x - inX, dz = z - inZ, l = Math.max(.1, Math.hypot(dx, dz)), px = inX - dx / l * behind - dz / l * side, pz = inZ - dz / l * behind + dx / l * side;
        double g = Sight.ground(px, pz, high);
        if (Double.isNaN(g)) {
            px = inX;
            pz = inZ;
            g = Sight.ground(px, pz, high);
        }
        Body b = new Body(kind, px, Double.isNaN(g) ? y : g, pz, (float) Math.toDegrees(Math.atan2(-dx, dz)));
        cast.add(b);
        return b;
    }

    Body on(Body b, double pace) {
        return b.go(outX, outZ, pace);
    }

    /** It has been where it was going; so it goes a little further, the same way as near as can be, and there is always something behind that. */
    void further(Body b, double pace) {
        if (!b.there()) return;
        double from = Math.toRadians(b.yaw);
        for (int i = 0; i < 7; i++) {
            double a = from + (i + 1 >> 1) * (i % 2 == 0 ? .5 : -.5), px = b.x - Math.sin(a) * 14, pz = b.z + Math.cos(a) * 14, g = Sight.ground(px, pz, high);
            if (Double.isNaN(g) || Math.abs(g - b.y) > 7) continue;
            b.go(px, pz, pace);
            return;
        }
        b.go(b.x + Math.sin(from) * 8, b.z - Math.cos(from) * 8, pace);
    }

    /** Where it is, moved to there: for whatever flies by its own rule. */
    static void drive(Body b, double nx, double ny, double nz, float dt) {
        if (dt <= 0) return;
        double dx = nx - b.x, dy = ny - b.y, dz = nz - b.z, d = Math.sqrt(dx * dx + dz * dz);
        if (d > .0005) {
            float turn = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - b.yaw);
            b.yaw += MathHelper.clamp_float(turn, -500 * dt, 500 * dt);
        }
        b.held = b.flies = true;
        b.girth = 0;
        b.m.grounded = false;
        b.speed = b.m.forward = (float) (d / dt);
        b.m.up = (float) (dy / dt);
        b.m.walked += d;
        b.x = nx;
        b.y = ny;
        b.z = nz;
    }

    /** How near somebody is that a wild thing keeps away from: we, or what we have brought with us. */
    static double near(Body b, EntityPlayerSP p) {
        return Math.min(b.far(p), com.hoard.game.client.Pup.dread(b.x, b.y, b.z));
    }

    /** Who it is about. */
    String family() {
        return who.length > 0 ? who[0] : how == COMES ? "people" : id;
    }

    /** Whether this very place will do. */
    boolean fits() {
        return true;
    }

    /** What there is to see of it that is nobody: a place, or null. */
    double[] eye() {
        return null;
    }

    /** One frame of it. False once it can be forgotten. */
    boolean live(Stage s, EntityPlayerSP p, float dt) {
        t += dt;
        age += dt;
        Hand.run(this, s, p, dt);
        boolean see = false;
        double near = 1e9;
        for (int i = 0; i < cast.size(); i++) {
            Body b = cast.get(i);
            double d = b.far(p);
            near = Math.min(near, d);
            if (!see && d < 90 && Sight.seen(s, b.x, b.y + b.tall * .7, b.z)) see = true;
            if (d > 84) {
                b.actor.gone += dt * .7f;
                if (b.actor.gone >= 1) cast.remove(i--);
            }
        }
        double[] e = eye();
        if (e != null) {
            near = Math.min(near, Math.hypot(e[0] - s.x, e[2] - s.z));
            see |= Sight.seen(s, e[0], e[1], e[2]);
        }
        if (see) {
            inView += dt;
            unseen = 0;
        } else unseen += dt;
        if (!seen && inView > .7f) {
            seen = true;
            Hand.I.noticed(this, near);
        }
        if (cast.isEmpty() && e == null) return false;
        // Out of sight for a while and not just behind our back.
        return !(unseen > (near < 24 ? 25 : 7) && age > 14) && (age < 240 || see);
    }

    static double off(double much) {
        return Passing.off(much);
    }

    static double rand(double a, double b) {
        return a + Math.random() * (b - a);
    }
}
