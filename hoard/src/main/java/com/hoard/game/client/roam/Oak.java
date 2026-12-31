package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** A hollow tree one can climb, and at the top of it a bed, made, with the whole wood for a counterpane. */
final class Oak extends Aside {
    private float lies = -1;
    private double sx, sy, sz;

    Oak() {
        super("oak");
    }

    @Override
    void set() {
        lies = -1;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (lies < 0) return;
        lies += dt;
        // Something has taken us somewhere else in the meantime.
        if (p.getDistance(sx, sy, sz) > 6) lies = -1;
        if (lies < 0) return;
        if (lies < 9 && (p.movementInput.moveForward != 0 || p.movementInput.moveStrafe != 0 || p.movementInput.jump) && lies > 1.5f) lies = 9;
        if (lies < 9) {
            Places.Place m = spot("aside.oak.bed");
            if (lies > .5f) {
                sx = m.x;
                sy = m.y;
                sz = m.z;
            }
            if (lies > .5f && lies < 6) {
                // On our back at first, with nothing but sky; then we lift our head a little, and there is the whole country.
                float k = Math.max(0, Math.min(1, (lies - 1.4f) / 3.4f));
                k = k * k * (3 - 2 * k);
                p.rotationYaw = p.prevRotationYaw = (float) Notes.SUN;
                p.rotationPitch = p.prevRotationPitch = -58 + 60 * k;
            }
            p.setPosition(sx, sy, sz);
            p.motionX = p.motionY = p.motionZ = 0;
        }
        if (when(1.5, dt)) Passing.cue("wonder");
        if (when(3, dt)) Passing.gust();
        if (when(6, dt) && !done) finish();
        if (lies > 9.5) lies = -1;
    }

    @Override
    void show(Stage s, float dt) {
        if (lies < 0) return;
        // One wave of wind, all the way over the crowns, from under our feet to the edge of the world.
        double r = Math.toRadians(Notes.SUN), far = (lies - 2.6) * 12;
        float much = (float) Math.max(0, Math.min(1, Math.min((lies - 2.6) / 2, (9.4 - lies) / 2)));
        s.mood.gust(sx - Math.sin(r) * (far - 20), sz + Math.cos(r) * (far - 20), sx - Math.sin(r) * 400, sz + Math.cos(r) * 400, much);
        s.dark = Math.max(s.dark, Math.max(0, 1 - Math.abs(lies - .6f) * 1.8f));
    }

    @Override
    String hint(EntityPlayerSP p) {
        return lies < 0 && far(p, spot("aside.oak.bed")) < 2.6 ? "Lie down for a minute" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        Places.Place m = spot("aside.oak.bed");
        lies = 0;
        t = 0;
        sx = p.posX;
        sy = p.posY;
        sz = p.posZ;
        Passing.ask("rest", "");
        Noises.at("cloth", m.x, m.y, m.z, 1, .8f);
    }

    @Override
    void left() {
        lies = -1;
    }
}
