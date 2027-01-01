package com.hoard.game.client.tale;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Pose;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Noises;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

/**
 * Kiln, if somebody knocked his pins out: he lies on the ridge below the mountains, where he can be seen from the town and from the castle as one
 * red light that was not there before. Whoever goes up to him sees him lift his head, and then sees him go; he is back when nobody is near.
 */
final class Ridge implements Eyes.Prop {
    private static final Ridge I = new Ridge();
    private static final double X = 628.5, Y = 165, Z = 256.5;
    private static final float YAW = 20;

    private final Role role = Roles.of("kiln");
    private final Pose pose = new Pose(role.model());
    private final Motion motion = new Motion();
    private final Stage.Actor actor = new Stage.Actor(pose);
    private float last, up = -1;
    private boolean gone;

    private Ridge() {
        motion.lost = com.hoard.game.foe.Bonds.LOOSE;
    }

    static void register() {
        Eyes.PROPS.add(I);
    }

    @Override
    public void set(Stage s, float partial) {
        float dt = Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        int siege = Ours.TALE.step("siege");
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        // That night he has somewhere else to be.
        if (p == null || !Ours.TALE.flag("kiln.loose") || !Ours.TALE.flag("freed.kiln") || siege > 1 && siege < 6) return;
        double dx = p.posX - X, dz = p.posZ - Z, far = Math.sqrt(dx * dx + dz * dz + (p.posY - Y) * (p.posY - Y));
        if (gone) {
            if (far > 170) gone = false;
            else return;
            up = -1;
        }
        boolean awake = far < 62;
        if (up < 0 && far < 34) up = 0;
        double lift = 0, off = 0;
        if (up >= 0) {
            float was = up;
            up += dt;
            if (motion.act == null && was < .1f) {
                motion.act = Roles.act("kiln", "takeoff");
                motion.actTime = 0;
                Noises.far("kiln.roar", X, Y + 3, Z, 1.4f, 120);
            }
            float t = Math.max(0, up - .7f);
            lift = Math.min(70, 2.4 * t * t * Math.min(1, t / 3) + t * 1.5);
            off = 1.3 * t * t;
            if (t > 0 && (int) (up / 1.2f) != (int) (was / 1.2f)) Noises.far("kiln.wing", X, Y + lift, Z - off, 2.4f, 120);
            if (up > 9) {
                gone = true;
                motion.act = null;
                return;
            }
        }
        int mood = awake || up >= 0 ? Motion.STAND : Motion.SLEEP;
        if (motion.mood != mood) {
            motion.mood = mood;
            motion.moodIn = 0;
        }
        motion.time += dt;
        motion.moodIn = Math.min(1, motion.moodIn + dt * .6f);
        motion.alert += ((awake ? 1 : 0) - motion.alert) * Math.min(1, dt);
        motion.extra += ((awake ? .6f : .22f) - motion.extra) * Math.min(1, dt * .7f);
        if (motion.act != null && (motion.actTime += dt) >= motion.act.end) motion.act = null;
        motion.grounded = up < 1;
        motion.up = up < 1 ? 0 : 5;
        motion.forward = up < 1 ? 0 : 2.6f * up;
        double x = X, y = Y + lift, z = Z - off, sx = x - s.x, sz = z - s.z, d = Math.sqrt(sx * sx + sz * sz);
        // From the town he is a coal somebody has left up there. It breathes.
        float beat = .8f + .2f * (float) Math.sin(s.time * .9), big = (float) Math.max(2.2, d * .03);
        s.motes.add(new Stage.Mote("glow", x, y + 2.2, z, big * 2.2f * beat, 0, 1, .42f, .14f, .55f * beat, 1.8f));
        if (d > 90) s.motes.add(new Stage.Mote("dot", x, y + 2, z, big * .3f, 0, 1, .6f, .25f, .8f * beat, 2.4f));
        if (d > 200 || Eyes.behind(s, x, z)) return;
        role.pose(pose, motion);
        s.actors.add(actor.at(x, y, z, YAW + (up < 0 ? 0 : 160 * Math.min(1, up / 3))));
        s.lamps.add(new Stage.Lamp(x, y + 2, z, 2.2f * beat, .95f * beat, .3f * beat, 14));
    }
}
