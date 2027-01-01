package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Somebody has our purse, and would like us to run after him. It is no fun otherwise. */
final class Thief extends Play {
    private static final String[] JEERS = {"Slow! Slow!", "It's heavy! Is it all buttons?", "My gran's faster! She's dead!", "This way! No, this way!"};
    private Body b;
    private Stuff purse;
    private double tx, tz;
    private int jeer;
    private float lag;
    private boolean given;

    Thief() {
        super("thief");
        least = 6;
        most = 40;
        leash = 95;
    }

    /** The handcart stands on the same road and is worth more: he comes on a later way through the town. */
    @Override
    boolean may() {
        return Passing.flag("play.handcart");
    }

    @Override
    void set() {
        // He is behind something, and only his ears show.
        b = put("thief", 0, 0, 0).mood(Motion.COWER);
        purse = new Stuff("purse", x, y, z, 0);
        purse.gone = true;
        Places.Place tree = Hoard.places().one("play.thief.tree");
        tx = tree != null ? tree.x : sx(14, 30);
        tz = tree != null ? tree.z : sz(14, 30);
        jeer = 0;
        lag = 0;
        given = false;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double d = b.far(p), left = b.far(tx, tz);
        switch (beat) {
            case 1:
                b.mood(Motion.STAND).go(p.posX, p.posZ, d < 6 ? 7.4 : 5.4);
                if (d < 1.5) {
                    Passing.ask("purse", "");
                    purse.gone = false;
                    b.act("laugh");
                    Noises.at("ui.coin", b.x, b.y + .8, b.z, 1.4f, .9f);
                    b.noise("goblin.laugh", .5, 1.1);
                    b.say("Thank you very much!");
                    b.go(tx, tz, 6.4);
                    beat(2);
                } else if (t > 14) {
                    // We were too quick for him, or he for us.
                    go(b, 40, 40, 5);
                    end();
                    beat(9);
                }
                return;
            case 2:
                // Never so far ahead that it is hopeless, never so near that it is over.
                lag = d > 15 ? lag + dt : 0;
                if (d > 13 && t > 2) {
                    b.stop().toward(p.posX, p.posZ);
                    b.watches = true;
                    if ((int) (lag / 3.6f) >= jeer - 3 && lag % 3.6f < dt && jeer < JEERS.length) {
                        b.say(JEERS[jeer++]).act("laugh");
                        b.noise("goblin.laugh", 1.4, 1);
                    }
                } else {
                    b.watches = false;
                    b.go(tx, tz, d < 5 ? 6.6 : d < 9 ? 5.6 : 4.6);
                }
                if (lag > 16 || d > 60) beat(5);
                if (left < 7) {
                    b.say("You'll never catch m");
                    b.go(tx, tz, 6.4);
                    beat(3);
                }
                return;
            case 3:
                // It is a very old tree. It has been standing there the whole time.
                if (left > 1.1 && t < 4) return;
                b.stop();
                b.jolt(b.x - tx, b.z - tz);
                Noises.at("hit.wood", b.x, b.y + 1, b.z, 1.6f, .8f);
                Passing.rattle(.2);
                for (int i = 0; i < 18; i++) Passing.mote("leaf", tx + Passing.off(2), b.y + 5 + Passing.off(1), tz + Passing.off(2), Passing.off(.4), -.4, Passing.off(.4), .22, 0, 0xC0702C, 1, 0, .5, .5, 4);
                b.mood(Motion.SIT);
                beat(4);
                return;
            case 4:
                b.watches = t > 2;
                for (int i = 0; i < 3 && t < 9; i++) if (Math.random() < dt * 3) Passing.mote("star", b.x + Math.cos(t * 5 + i * 2.1) * .4, b.y + 1.25, b.z + Math.sin(t * 5 + i * 2.1) * .4, 0, 0, 0, .14, 0, 0xFFE28A, 1, 1.3, 0, 0, .3);
                if (when(2.2, dt)) b.say("Who put that there?");
                if (t > 4 && d < 4 && !purse.gone) {
                    purse.gone = true;
                    b.say("Take it. Take mine as well. I don't deserve it.");
                    back();
                    gift("thief");
                    beat(6);
                } else if (t > 60 || d > 60) beat(5);
                return;
            case 5:
                // No fun at all. He brings it back, to find out what is wrong with us.
                b.mood(Motion.STAND).go(p.posX, p.posZ, d > 20 ? 6.5 : 2.4);
                if (d < 3.4 || t > 14) {
                    b.stop();
                    b.say("Are you not going to run after me?").act("shrug");
                    purse.gone = true;
                    back();
                    beat(7);
                }
                return;
            case 6:
                if (when(5, dt)) b.mood(Motion.STAND);
                if (when(6, dt)) {
                    go(b, 50, 50, 1.6);
                    end();
                }
                return;
            case 7:
                b.watches = t < 4;
                if (when(3.4, dt)) b.say("Some people have no manners.");
                if (when(5.4, dt)) {
                    go(b, 60, 40, 2.2);
                    end();
                }
                return;
            default:
        }
    }

    private void back() {
        if (given) return;
        given = true;
        Passing.ask("purse back", "");
        Noises.at("coin.spill", b.x, b.y + .5, b.z, 1, 1);
    }

    @Override
    void left() {
        back();
    }

    @Override
    void show(Stage s, float dt) {
        double[] h = b.at("handL", 0, -2, 0);
        purse.x = h[0];
        purse.y = h[1] - .25;
        purse.z = h[2];
        purse.show(s);
    }

    @Override
    void struck(Body w) {
        purse.gone = true;
        back();
        if (beat < 6) {
            b.say("All right! ALL RIGHT! It was only buttons!");
            go(b, 60, 50, 6.6);
            gift("thief");
            end();
            beat(9);
        }
    }
}
