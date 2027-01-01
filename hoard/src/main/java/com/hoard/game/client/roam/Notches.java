package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** The woodcutter's hut. He counted the evenings on the wall, one cut for each, for eleven years. The last one is still wet. */
final class Notches extends Aside {
    private final java.util.List<Stuff> cuts = new java.util.ArrayList<Stuff>();

    Notches() {
        super("notches");
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.notches.wall") != null;
    }

    @Override
    void set() {
        cuts.clear();
        // Ours is still there. And there is one more after it, which is not ours.
        if (done) {
            cut(0);
            cut(1);
        }
    }

    private void cut(int n) {
        Places.Place m = spot("aside.notches.wall");
        double r = Math.toRadians(m.yaw);
        // To the right, as one stands before it.
        Stuff c = new Stuff("notch", m.x + Math.cos(r) * -(.08 + n * .1), m.y, m.z + Math.sin(r) * -(.08 + n * .1), m.yaw);
        c.roll = n * 7 - 3;
        cuts.add(c);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (beat != 1) return;
        if (when(1.6, dt)) {
            Noises.at("step.wood", x, y + 1, z, .8f, .6f);
            Passing.cue("odd");
        }
        // Outside, where there is nobody.
        if (when(3.4, dt) || when(4.6, dt)) Passing.far("far.axe", x + 24, y + 1, z + 14, .5f, 60);
        if (when(3.8, dt)) finish();
    }

    @Override
    void show(Stage s, float dt) {
        for (Stuff c : cuts) c.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return !done && beat == 0 && far(p, spot("aside.notches.wall")) < 2.8 ? "Cut one for today" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        Places.Place m = spot("aside.notches.wall");
        cut(0);
        Noises.at("aside.notches", m.x, m.y, m.z, 1, 1);
        double r = Math.toRadians(m.yaw);
        for (int i = 0; i < 7; i++) Passing.chip(m.x, m.y, m.z, -Math.sin(r) * 1.4 + Passing.off(.6), .8 + Passing.off(.6), Math.cos(r) * 1.4 + Passing.off(.6), .05, 0xD8B27C, .8);
        beat(1);
    }
}
