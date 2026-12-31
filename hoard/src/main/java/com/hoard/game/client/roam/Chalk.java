package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** He was cut into the hill before anybody was there to do it. Give him his eye back and he turns over in his sleep. */
final class Chalk extends Aside {
    /** Two ways to lie, in blocks: x to the right, y up the hill, from his middle; his eye falls on the lamp both times. Lines, thick, from one place to the next. */
    private static final double[][][] LIES = {
            {{-1.5, 15, 1.4, 16.6}, {1.4, 16.6, 4, 15}, {4, 15, 4, 12.4}, {4, 12.4, 1.4, 10.8}, {1.4, 10.8, -1.4, 12.4}, {-1.4, 12.4, -1.5, 15}, {1.3, 10.8, 1, 3}, {.6, 9.4, -6, 7}, {-6, 7, -9, 1}, {1.6, 9.4, 7, 6}, {7, 6, 7.4, -1}, {1, 3, -3.4, -5}, {-3.4, -5, -3, -13}, {-3, -13, -5, -13.4}, {1, 3, 5, -5}, {5, -5, 4.4, -13}, {4.4, -13, 6.6, -13.4}},
            {{-1.5, 15, 1.4, 16.6}, {1.4, 16.6, 4, 15}, {4, 15, 4, 12.4}, {4, 12.4, 1.4, 10.8}, {1.4, 10.8, -1.4, 12.4}, {-1.4, 12.4, -1.5, 15}, {1.3, 10.8, 0, 3}, {1, 9.6, -5, 11}, {-5, 11, -13, 13.4}, {-13, 13.4, -14.4, 14.6}, {-13, 13.4, -14.6, 12.8}, {1.4, 9.4, 6, 4}, {6, 4, 2.4, 0}, {0, 3, 5.6, -2}, {5.6, -2, .4, -7}, {.4, -7, -1.6, -6.4}, {0, 3, 3.4, -5}, {3.4, -5, -2, -10.6}, {-2, -10.6, -4, -9.8}}};
    private final java.util.List<Stuff> white = new java.util.ArrayList<Stuff>();
    private boolean lit;
    private int pose = -1;

    Chalk() {
        super("chalk");
        finds = 34;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.chalk.eye") != null;
    }

    @Override
    void set() {
        lit = done;
        draw(Passing.flag("aside.chalk.turned") ? 1 : 0);
    }

    /** Lays him on the grass, a clod of chalk at a time. */
    private void draw(int which) {
        if (pose == which && !white.isEmpty()) return;
        pose = which;
        white.clear();
        Places.Place eye = spot("aside.chalk.eye");
        // Uphill is east here, so his head is that way; and his eye is where the lamp is.
        java.util.Set<Long> been = new java.util.HashSet<Long>();
        for (double[] l : LIES[which]) {
            double len = Math.hypot(l[2] - l[0], l[3] - l[1]);
            int n = Math.max(1, (int) Math.ceil(len / .7));
            for (int i = 0; i <= n; i++) {
                double u = l[0] + (l[2] - l[0]) * i / n - 1.3, v = l[1] + (l[3] - l[1]) * i / n - 14;
                int cx = (int) Math.floor(eye.x + v * STAND[0] + u * STAND[1]), cz = (int) Math.floor(eye.z - v * STAND[1] + u * STAND[0]);
                for (int k = 0; k < 4; k++) {
                    int bx = cx + k % 2, bz = cz + k / 2;
                    if (!been.add((long) bx << 32 ^ bz)) continue;
                    double g = Sight.ground(bx + .5, bz + .5, 1);
                    if (Double.isNaN(g)) continue;
                    Stuff w = new Stuff("chalk", bx + .5, g - .04, bz + .5, 0);
                    // A little out of the ground on every side.
                    w.actor.scale = 1.03f;
                    white.add(w);
                }
            }
        }
    }

    /** Which way his head points: mostly north, and a little uphill to the east. */
    private static final double[] STAND = {.42, .907};

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (beat == 1 && when(1.4, dt)) {
            Passing.cue("wonder");
            finish();
        }
        // He will not do it while anybody is watching. Would you?
        if (done && pose == 0 && far(p) > 95) {
            Passing.ask("flag", "aside.chalk.turned");
            draw(1);
            Passing.far("aside.chalk.turn", x, y, z, .8f, 200);
        }
    }

    @Override
    void show(Stage s, float dt) {
        double d = Math.hypot(s.x - x, s.z - z);
        if (d < 120) for (Stuff w : white) w.show(s);
        if (!lit) return;
        Places.Place e = spot("aside.chalk.eye");
        float f = .9f + .1f * (float) Math.sin(s.time * 11) * (float) Math.sin(s.time * 7.3);
        s.motes.add(new Stage.Mote("glow", e.x, e.y + .35, e.z, 1.5f * f, 0, 1, .74f, .36f, .8f, 1.7f));
        s.lamps.add(new Stage.Lamp(e.x, e.y + .6, e.z, 1.7f * f, 1.05f * f, .45f * f, 13));
        if (Math.random() < dt * 14 && d < 50) Passing.mote("flame", e.x + Passing.off(.1), e.y + .15, e.z + Passing.off(.1), Passing.off(.1), 1, Passing.off(.1), .3, -.25, 0xFFB050, 1, 1.5, -.2, .3, .5);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return !lit && far(p, spot("aside.chalk.eye")) < 2.8 ? "Light his eye" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        lit = true;
        Noises.at("aside.chalk.light", x, y, z, 1, 1);
        beat(1);
    }
}
