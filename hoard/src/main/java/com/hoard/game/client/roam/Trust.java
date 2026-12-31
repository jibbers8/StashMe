package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Whoever puts his weapon away and stands quite still for half a minute, out in the open, is brought something by a crow. Nobody has ever been told this. */
final class Trust extends Play {
    private static final Trust I = new Trust();
    private float still;
    private Body crow;
    private Stuff thing;
    private boolean on;

    private Trust() {
        super("trust");
    }

    static Play here() {
        return I.on ? I : null;
    }

    static void clear() {
        I.on = false;
        I.still = 0;
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        if (I.on) {
            I.t += dt;
            Hand.run(I, s, p, dt);
            return;
        }
        boolean quiet = Math.abs(p.motionX) + Math.abs(p.motionZ) < .01 && p.onGround && Passing.sheathed() && !Passing.fallen() && Hand.I.sinceFight > 20 && Hand.I.sinceTalk > 5;
        I.still = quiet ? I.still + dt : 0;
        if (I.still < 30) return;
        I.still = 0;
        if (Passing.flag("trust") || Math.abs(com.hoard.rpg.Haunts.ground(com.hoard.game.Hoard.land(), (int) p.posX, (int) p.posZ) - p.posY) > 1.5) return;
        double r = Math.toRadians(p.rotationYaw - 14);
        I.x = p.posX - Math.sin(r) * 2.7;
        I.z = p.posZ + Math.cos(r) * 2.7;
        I.y = Sight.ground(I.x, I.z, 1);
        if (Double.isNaN(I.y) || Math.abs(I.y - p.posY) > 1.2) return;
        I.on = true;
        I.beat(1);
        I.set();
    }

    @Override
    void set() {
        cast.clear();
        double r = Math.toRadians(Notes.SUN + 30);
        crow = new Body("crow", x - Math.sin(r) * 38, y + 16, z + Math.cos(r) * 38, 0);
        crow.girth = 0;
        cast.add(crow);
        thing = new Stuff("button", x, y, z, 30);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        double d = Math.hypot(p.posX - crow.x, p.posZ - crow.z);
        switch (beat) {
            case 1:
                double l = Math.max(.01, Math.sqrt((x - crow.x) * (x - crow.x) + (z - crow.z) * (z - crow.z) + (y - crow.y) * (y - crow.y))), k = Math.min(1, Math.min(9, 1.2 + l * .8) * dt / l);
                Note.drive(crow, crow.x + (x - crow.x) * k, crow.y + (y - crow.y) * k, crow.z + (z - crow.z) * k, dt);
                if (l > .12) return;
                crow.y = y;
                crow.flies = false;
                crow.m.grounded = true;
                crow.m.up = 0;
                crow.speed = crow.m.forward = 0;
                beat(2);
                return;
            case 2:
                // It looks at us with one eye and then with the other. Then it seems to have decided.
                crow.watches = t > 1;
                crow.toward(p.posX, p.posZ);
                if (when(1.4, dt)) crow.noise("life.caw", .5, 1.25);
                if (when(3.4, dt)) crow.mood(Motion.EAT);
                if (when(4.6, dt)) {
                    Noises.at("ui.coin", x, y, z, .5f, 1.6f);
                    crow.mood(Motion.STAND);
                    beat(3);
                }
                if (d < 1.4) off();
                return;
            case 3:
                if (t > 5 || d < 2) off();
                return;
            case 4:
                double r = Math.toRadians(crow.yaw);
                Note.drive(crow, crow.x - Math.sin(r) * 6 * dt, crow.y + 3.6 * dt, crow.z + Math.cos(r) * 6 * dt, dt);
                if (t > 7) cast.clear();
                if (thing.gone && cast.isEmpty() || far(p) > 70) on = false;
                return;
            default:
        }
    }

    private void off() {
        if (beat < 3) thing.gone = true;
        crow.yaw += 150;
        crow.noise("life.caw", 1, 1);
        beat(4);
    }

    @Override
    void show(Stage s, float dt) {
        if (beat == 1 || beat == 2) {
            double[] h = crow.at("head", 0, 1, -4);
            thing.x = h[0];
            thing.y = h[1];
            thing.z = h[2];
        } else {
            thing.x = x;
            thing.y = y;
            thing.z = z;
        }
        thing.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return beat == 4 && !thing.gone && far(p) < 2.6 ? "Pick it up" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        thing.gone = true;
        Passing.ask("flag", "trust");
        gift("trust");
    }
}
