package com.hoard.game.client;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.M4;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;

/**
 * Kiln, if somebody knocked his pins out: nobody has asked him, but on the night of the siege he lies on the roof over the gate, between the
 * two towers, asleep like a heap of coals. When the horn goes he opens his eyes, and now and then he leans out and breathes on the causeway.
 */
final class Furnace {
    private static final double X = 533.4, Y = 128, Z = 500.5;
    private static final float YAW = -90, FROM = 1.38f, TO = 3.85f;

    private final Role role = Roles.of("kiln");
    private final Pose pose = new Pose(role.model());
    private final Motion motion = new Motion();
    private final Stage.Actor actor = new Stage.Actor(pose);
    private float heat;

    Furnace() {
        motion.lost = com.hoard.game.foe.Bonds.LOOSE;
        motion.mood = Motion.SLEEP;
        motion.moodIn = 1;
    }

    /** He is about to. */
    void breathes() {
        motion.act = Roles.act("kiln", "breath");
        motion.actTime = 0;
    }

    private double[] bone(String name, double ahead) {
        Model.Bone b = pose.model.get(name);
        float[] m = pose.at[b.index], turn = M4.turn(M4.identity(), 1, (float) Math.toRadians(180 - YAW));
        float g = pose.model.grain, l = (float) Math.max(1e-6, Math.sqrt(m[8] * m[8] + m[9] * m[9] + m[10] * m[10]));
        float[] o = M4.point(turn, (float) (m[12] / g - m[8] / l * ahead), (float) (m[13] / g - m[9] / l * ahead), (float) (m[14] / g - m[10] / l * ahead), new float[3]);
        return new double[]{X + o[0], Y + o[1], Z + o[2]};
    }

    void draw(Stage s, float dt, boolean awake) {
        if (awake && motion.mood == Motion.SLEEP) {
            motion.mood = Motion.STAND;
            motion.moodIn = 0;
            Noises.far("kiln.roar", X + 5, Y + 3, Z, 2, 160);
        }
        motion.time += dt;
        motion.moodIn = Math.min(1, motion.moodIn + dt * .7f);
        motion.alert = Math.min(1, Math.max(0, motion.alert + (awake ? dt : -dt)));
        heat += ((awake ? .75f : .12f) - heat) * (1 - (float) Math.exp(-dt * .8));
        motion.extra = heat;
        motion.lookPitch = awake ? 14 : 0;
        float was = motion.actTime;
        if (motion.act != null && (motion.actTime += dt) > motion.act.end) motion.act = null;
        role.pose(pose, motion);
        s.actors.add(actor.at(X, Y, Z, YAW));
        double[] c = bone("core", 0);
        float beat = heat * (.94f + .06f * (float) Math.sin(motion.time * 11));
        s.lamps.add(new Stage.Lamp(c[0] + 3, c[1], c[2], 2.6f * beat, 1.2f * beat, .4f * beat, 16));
        for (float n = dt * heat * 16; n > Dust.R.nextFloat(); n--) Dust.mote(Dust.R.nextInt(3) == 0 ? "smoke" : "ember", c[0] + Dust.off(2), c[1] + 1.4, c[2] + Dust.off(2), 1 + Dust.off(.6), 1.5 + Dust.R.nextDouble() * 2, Dust.off(.6), .24, .5, 0xFF9A40, .8, 1.6, -1, .3, 1.4);
        if (motion.act == null) return;
        float t = motion.actTime;
        if (was < .05f && t >= .05f) Noises.far("kiln.inhale", c[0], c[1], c[2], 1.6f, 90);
        if (was < FROM && t >= FROM) Noises.far("kiln.breath", c[0], c[1], c[2], 2, 140);
        if (t < FROM || t > TO) return;
        // Down over the edge of the roof and on to the stones before the gate, and along them from there.
        double[] j = bone("mouth", 0);
        double side = Math.sin((t - FROM) / (TO - FROM) * 6.28) * 5, gx = 556 - j[0], gy = 111 - j[1], gz = Z + side - j[2], far = Math.sqrt(gx * gx + gy * gy + gz * gz);
        for (float n = dt * 420; n > Dust.R.nextFloat(); n--) {
            double v = 22 + Dust.R.nextDouble() * 9, w = 2.4;
            int k = Dust.R.nextInt(10);
            double vx = gx / far * v + Dust.off(w), vy = gy / far * v + 2 + Dust.off(1.4), vz = gz / far * v + Dust.off(w);
            if (k < 8) Dust.mote("flame", j[0], j[1], j[2], vx, vy, vz, .7, 2.6, k < 2 ? 0xFFF0A8 : k < 5 ? 0xFFA030 : 0xFF6A18, 1, 1.9, 1.5, .25, 1.05);
            else Dust.mote("smoke", j[0], j[1], j[2], vx * .8, vy + 1, vz * .8, .8, 3, 0x3A302E, .6, 0, -2, .4, 2);
        }
        double on = Math.min(1, (t - FROM) / .6);
        s.lamps.add(new Stage.Lamp(j[0] + gx * .5 * on, j[1] + gy * .5 * on, j[2] + gz * .5 * on, 4, 1.8f, .5f, 22));
        s.lamps.add(new Stage.Lamp(j[0] + gx * on, j[1] + gy * on + 2, j[2] + gz * on, 4, 1.7f, .45f, 20));
    }
}
