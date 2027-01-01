package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** It rows itself. It goes to the middle, and there it stops, and waits until we have looked down. */
final class Boat extends Aside {
    private static final double PACE = 3.4;
    private Stuff boat;
    private float row, looked, speed, sat, deep;
    private boolean in, stopped;

    Boat() {
        super("boat");
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.boat.middle") != null;
    }

    @Override
    void set() {
        boat = new Stuff("boat", x, y, z, yaw);
        double w = Sight.water(x, y + 2, z);
        if (!Double.isNaN(w)) boat.y = w - .3;
        y = boat.y;
        in = stopped = false;
        speed = 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        Places.Place middle = spot("aside.boat.middle");
        double tx = x, tz = z;
        if (beat == 1) {
            tx = middle.x;
            tz = middle.z;
        }
        double dx = tx - boat.x, dz = tz - boat.z, d = Math.hypot(dx, dz);
        boolean going = beat == 1 || beat == 3;
        speed += ((going && d > .3 ? (float) Math.min(PACE, .5 + d * .5) : 0) - speed) * Math.min(1, dt * 1.2);
        if (going && d > .3) {
            float want = (float) Math.toDegrees(Math.atan2(-dx, dz)), turn = net.minecraft.util.MathHelper.wrapAngleTo180_float(want - boat.yaw);
            boat.yaw += Math.max(-40 * dt, Math.min(40 * dt, turn));
            boat.x += dx / d * speed * dt;
            boat.z += dz / d * speed * dt;
            float was = row;
            row += dt * (.5f + speed * .22f);
            if ((int) (row + .5f) != (int) (was + .5f)) {
                double r = Math.toRadians(boat.yaw);
                for (int i = -1; i <= 1; i += 2) Passing.ring(boat.x + Math.cos(r) * 1.9 * i, y + .33, boat.z + Math.sin(r) * 1.9 * i, .2, .9, 1.2);
            }
            Passing.aside("boat", boat.x, boat.y, boat.z);
        } else if (going) {
            Passing.aside("boat", false);
            beat(beat == 1 ? 2 : 0);
            looked = 0;
        }
        if (beat == 2) {
            // It has all the time in the world. So does what is down there.
            if (in && p.rotationPitch > 48) looked += dt;
            // Something down there breathes, and it comes up beside us.
            if (in && looked == 0 && (when(4, dt) || when(12, dt) || when(22, dt))) {
                double r = Math.toRadians(boat.yaw);
                for (int i = 0; i < 4; i++) Passing.ring(boat.x + Math.cos(r) * (1.5 + i * .2) + Passing.off(.3), y + .33, boat.z + Math.sin(r) * (1.5 + i * .2) + Passing.off(.3), .1, .7, 1.4);
            }
            if (looked > 1 && looked - dt <= 1) {
                Passing.cue("wonder");
                Passing.still(10);
            }
            if (looked > 7 && !stopped) {
                stopped = true;
                if (!done) finish();
            }
            if (looked > 9 || !in && t > 12 || t > 40) {
                stopped = false;
                beat(3);
            }
        }
        // Carried off by something else: it does not take us back.
        if (in && sat > .5 && p.getDistance(boat.x, boat.y, boat.z) > 6) left();
        if (!in) return;
        sat += dt;
        double r = Math.toRadians(boat.yaw), px = boat.x + Math.sin(r) * .5, pz = boat.z - Math.cos(r) * .5;
        p.setPosition(px, boat.y + .4 + Math.sin(sat * 1.1) * .03, pz);
        p.motionX = p.motionY = p.motionZ = 0;
        p.fallDistance = 0;
        if (p.movementInput.sneak && sat > 1 || beat == 0 && sat > 2) out(p);
    }

    private void out(EntityPlayerSP p) {
        in = false;
        // Back on the boards if we are beside them, else over the side.
        if (beat == 0) {
            for (int i = 1; i < 6; i++) for (int k = 0; k < 8; k++) {
                double a = k * .785, px = x + Math.cos(a) * i, pz = z + Math.sin(a) * i, g = Sight.ground(px, pz, 2);
                if (Double.isNaN(g) || g < y || g > y + 3) continue;
                p.setPosition(px, g + .02, pz);
                return;
            }
        }
        p.motionY = .32;
    }

    @Override
    void show(Stage s, float dt) {
        double pull = Math.sin(row * Math.PI * 2), lift = Math.max(0, Math.cos(row * Math.PI * 2));
        boat.pose.clear().turn("oarR", 0, pull * 30 * Math.min(1, speed), -9 + lift * 14).turn("oarL", 0, -pull * 30 * Math.min(1, speed), 9 - lift * 14).settle();
        boat.roll = (float) Math.sin(s.time * .9) * 1.6f;
        boat.pitch = (float) Math.sin(s.time * .63) * 1.1f;
        boat.show(s);
        // While we look, it is night down there, as it has been for a long time.
        deep += ((beat == 2 && looked > .4f ? 1 : 0) - deep) * Math.min(1, dt * .5f);
        if (deep > .01f) s.mood.night(deep);
        if (beat != 2) return;
        Places.Place m = spot("aside.boat.middle");
        if (looked <= 1) {
            // Hardly to be seen: light from under a boat makes anybody look over the side.
            float faint = .2f * (float) Math.pow(Math.max(0, Math.sin(t * .7)), 4);
            if (faint > .01f) s.lamps.add(new Stage.Lamp(m.x, y - 11, m.z, 1.3f * faint, .75f * faint, .35f * faint, 26));
            return;
        }
        // Once, a long way down, something lights up from the inside. Like a heart, if hearts were that slow.
        float glow = (float) Math.pow(Math.max(0, Math.sin((looked - 1) / 5 * Math.PI)), 2);
        s.lamps.add(new Stage.Lamp(m.x, y - 11, m.z, 1.3f * glow, .75f * glow, .35f * glow, 26));
        s.motes.add(new Stage.Mote("glow", m.x, y - 11.5, m.z, 5 * glow, 0, 1, .7f, .35f, .55f * glow, 1.6f));
    }

    @Override
    String hint(EntityPlayerSP p) {
        return !in && beat == 0 && Math.hypot(p.posX - boat.x, p.posZ - boat.z) < 3.4 && Math.abs(p.posY - boat.y) < 3 ? "Get in" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        in = true;
        sat = 0;
        Noises.at("step.wood", boat.x, boat.y, boat.z, 1, .8f);
        beat(1);
    }

    @Override
    void left() {
        in = false;
        Passing.aside("boat", false);
    }
}
