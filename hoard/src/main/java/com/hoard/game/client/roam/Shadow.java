package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Something very large goes over. Everything that is alive lies down, and after a while gets up again, a little ashamed. */
final class Shadow extends Play {
    private double fx, fz, ox, oz;
    private Body late;

    Shadow() {
        super("shadow");
        least = 0;
        most = 60;
    }

    /** Not before the pedlar has had his second half: both are on the wood road, and the first of them eats the other. */
    @Override
    boolean may() {
        return Passing.flag("play.upset") || !Passing.flag("helped.cart");
    }

    @Override
    void set() {
        String[] who = {"sheep", "sheep", "sheep", "deer", "deer", "townsman 5", "hare", "sheep"};
        for (int i = 0; i < who.length; i++) {
            double a = i * 2.4, r = 4 + i * 1.9;
            Body b = put(who[i], Math.cos(a) * r, Math.sin(a) * r * .7, (float) (a * 57));
            b.mood(who[i].startsWith("t") ? Motion.STAND : Motion.EAT);
            if (i == 5) late = b;
        }
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (beat == 1) {
            if (when(.05, dt)) {
                // From behind us, over our heads, and on over them.
                double dx = x - p.posX, dz = z - p.posZ, l = Math.max(1, Math.hypot(dx, dz));
                fx = dx / l;
                fz = dz / l;
                ox = p.posX - fx * 120;
                oz = p.posZ - fz * 120;
                Passing.still(12);
            }
            if (when(1.4, dt)) Passing.cue("shadow");
            if (when(1.8, dt)) Passing.hide(9.5);
            // They have it before we do.
            for (int i = 0; i < cast.size(); i++) if (when(1.8 + i * .13, dt)) cast.get(i).stop().mood(Motion.FLAT);
            if (when(3.6, dt)) Passing.far("vesper.wing", p.posX, p.posY + 40, p.posZ, .8f, 160);
            if (when(4.6, dt)) Passing.rattle(.12);
            if (when(5.2, dt)) Passing.far("vesper.wing", x, y + 40, z, .8f, 160);
            if (t > 11) beat(2);
        }
        if (beat == 2) {
            int n = cast.size();
            for (int i = 0; i < n; i++) if (when(.4 + ((i * 5) % n) * .55, dt)) {
                Body b = cast.get(i);
                b.mood(Motion.STAND);
                if (b.kind.equals("sheep")) b.act("bleat");
                if (i == 0) b.noise("life.bleat", 1.2, .9);
            }
            if (when(6.5, dt) && late.far(p) < 30) late.say("I dropped something.").toward(p.posX, p.posZ);
            if (when(9, dt)) {
                for (Body b : cast) if (b != late) b.mood(Motion.EAT);
                late.act("shrug");
                go(late, 60, 20, 1.6);
                end();
                beat(3);
            }
        }
    }

    @Override
    void show(Stage s, float dt) {
        if (beat != 1) return;
        double far = (t - 1.2) * 34;
        s.mood.shadow(ox + fx * far, oz + fz * far, 26, (float) Math.max(0, Math.min(1, Math.min(t - 1, (10 - t) / 2))));
    }

    @Override
    void struck(Body b) {
        b.mood(Motion.STAND);
        if (b != late) go(b, 50, 30, 6);
    }
}
