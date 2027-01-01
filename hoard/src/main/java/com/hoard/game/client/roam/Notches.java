package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.ui.Glass;

import net.minecraft.client.entity.EntityPlayerSP;

/** The woodcutter's hut. He counted the evenings on the wall, one cut for each, for eleven years. The last one is still wet. A little way off stands the one tree he has never cut. */
final class Notches extends Aside {
    /** The tree, where it is still spring, and how near its trunk one has to be to sit down against it. */
    private static final double X = 757.5, Z = 604.5, NEAR = 5;
    private static final String SAT = "aside.notches.tree";
    private final java.util.List<Stuff> cuts = new java.util.ArrayList<Stuff>();
    private float sits = -1;
    private double sx, sz;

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
        sits = -1;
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
        if (sits >= 0) {
            sit(dt, p);
            return;
        }
        if (beat != 1) return;
        if (when(1.6, dt)) {
            Noises.at("step.wood", x, y + 1, z, .8f, .6f);
            Passing.cue("odd");
        }
        // Outside, where there is nobody, and from where the green tree is.
        if (when(3.4, dt) || when(4.6, dt)) Passing.far("far.axe", X, y + 1, Z, .5f, 60);
        if (when(3.8, dt)) {
            done = true;
            Passing.ask("flag", "aside." + id);
        }
        if (when(6.4, dt)) Glass.say("There's one tree out there he never cut. It hasn't heard about the autumn.");
    }

    /** With our back against it, for as long as we like. */
    private void sit(float dt, EntityPlayerSP p) {
        float was = sits;
        sits += dt;
        if (sits > 1.5f && (p.movementInput.moveForward != 0 || p.movementInput.moveStrafe != 0 || p.movementInput.jump) || Math.hypot(p.posX - sx, p.posZ - sz) > 2 || Passing.fallen()) {
            sits = -1;
            return;
        }
        if (Math.random() < dt * 5) Passing.mote("leaf", sx + Passing.off(4), p.posY + 4 + Math.random() * 2, sz + Passing.off(4), Passing.off(.3), -.7, Passing.off(.3), .1, 0, 0x8FC24E, .9, .1, 7, .5, 2);
        if (was < 1 && sits >= 1) Passing.cue("wonder");
        if (was < 3 && sits >= 3) Passing.gust();
        if (was < 5 && sits >= 5 && !Passing.flag(SAT)) {
            Passing.ask("flag", SAT);
            gift(id);
        }
    }

    @Override
    void show(Stage s, float dt) {
        for (Stuff c : cuts) c.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        if (!done && beat == 0 && far(p, spot("aside.notches.wall")) < 2.8) return "Cut one for today";
        return done && sits < 0 && p.onGround && Math.hypot(p.posX - X, p.posZ - Z) < NEAR ? "Sit down for a minute" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        if (done) {
            sits = 0;
            sx = p.posX;
            sz = p.posZ;
            Passing.ask("rest", "");
            Noises.at("cloth", sx, p.posY, sz, 1, .8f);
            return;
        }
        Places.Place m = spot("aside.notches.wall");
        cut(0);
        Noises.at("aside.notches", m.x, m.y, m.z, 1, 1);
        double r = Math.toRadians(m.yaw);
        for (int i = 0; i < 7; i++) Passing.chip(m.x, m.y, m.z, -Math.sin(r) * 1.4 + Passing.off(.6), .8 + Passing.off(.6), Math.cos(r) * 1.4 + Passing.off(.6), .05, 0xD8B27C, .8);
        beat(1);
    }
}
