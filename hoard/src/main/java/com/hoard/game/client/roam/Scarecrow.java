package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** He is never seen to move. He is only somewhere else, and always looking at us; and in the end he points. */
final class Scarecrow extends Aside {
    private Stuff him;
    private int at;
    private float unseen, met;
    private float arm;

    Scarecrow() {
        super("scarecrow");
        finds = 14;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.scarecrow.5") != null && spot("aside.scarecrow.prize") != null;
    }

    @Override
    void set() {
        at = 1;
        him = new Stuff("scarecrow", 0, 0, 0, 0);
        unseen = met = 0;
        stand();
        if (done) him.yaw += 180;
    }

    private void stand() {
        Places.Place m = spot("aside.scarecrow." + at);
        him.x = m.x;
        double g = Sight.ground(m.x, m.z, 1);
        him.y = Double.isNaN(g) ? m.y : g;
        him.z = m.z;
        him.yaw = m.yaw;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
    }

    @Override
    void frame(Stage s, EntityPlayerSP p, float dt) {
        double d = Math.hypot(him.x - p.posX, him.z - p.posZ);
        boolean seen = d < 70 && (Sight.seen(s, him.x, him.y + 1.4, him.z) || Sight.seen(s, him.x, him.y + 2, him.z));
        if (seen) {
            met += dt;
            unseen = 0;
        } else unseen += dt;
        if (!done && at < 5 && met > .8f && unseen > .5f && d < 40) {
            Places.Place to = spot("aside.scarecrow." + (at + 1));
            // Not where we would see him come, nor on top of us.
            if (Sight.seen(s, to.x, to.y + 1.4, to.z) || far(p, to) < 5) return;
            at++;
            met = 0;
            stand();
            him.yaw = (float) Math.toDegrees(Math.atan2(-(p.posX - him.x), p.posZ - him.z));
            Noises.at("aside.scarecrow", him.x, him.y + 1, him.z, 1, 1);
        }
        if (at == 5) {
            Places.Place prize = spot("aside.scarecrow.prize");
            him.yaw = (float) Math.toDegrees(Math.atan2(-(prize.x - him.x), prize.z - him.z)) + 90;
        }
        him.pose.clear();
        if (at == 5) {
            // His left arm has come down, and the other one is as straight as a stick, being one.
            him.pose.turn("armL", 0, 0, 62).turn("head", 0, 78, 0);
        } else him.pose.turn("head", 0, 0, at * 5 - 8).turn("armL", 0, 0, at * 6 - 6).turn("armR", 0, 0, 8 - at * 3);
        him.pose.settle();
    }

    @Override
    void show(Stage s, float dt) {
        him.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return !done && at == 5 && far(p, spot("aside.scarecrow.prize")) < 2.6 ? "Dig here" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        Places.Place m = spot("aside.scarecrow.prize");
        Noises.at("step.gravel", m.x, m.y, m.z, 2, .7f);
        for (int i = 0; i < 22; i++) Passing.chip(m.x + Passing.off(.4), m.y + .1, m.z + Passing.off(.4), Passing.off(2.4), 2 + Math.random() * 2.4, Passing.off(2.4), .1, 0x5A4030, 1.4);
        finish();
        // When we look round he is back where he was, with his back to us. He has done his part.
        at = 1;
        stand();
        him.yaw += 180;
    }
}
