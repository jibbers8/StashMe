package com.hoard.game.client.roam;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Four goblins who have a song. They have never got to the end of it with anybody still there. */
final class Choir extends Aside {
    private Body[] four;
    private float heard;
    private Stuff drum;

    Choir() {
        super("choir");
        finds = 16;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.choir.4") != null;
    }

    @Override
    void set() {
        four = new Body[4];
        heard = 0;
        Places.Place d = spot("aside.choir.drum");
        if (d == null) d = spot(mark);
        drum = new Stuff("drum", d.x, d.y, d.z, d.yaw);
        if (done) return;
        for (int i = 0; i < 4; i++) {
            Places.Place m = spot("aside.choir." + (i + 1));
            four[i] = new Body(i == 3 ? "goblin drummer" : "goblin cutter", m.x, m.y, m.z, m.yaw);
            four[i].mood(i == 3 ? Motion.STAND : Motion.TALK);
            cast.add(four[i]);
        }
        Passing.aside("choir", true);
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (done || cast.isEmpty()) return;
        double d = far(p);
        switch (beat) {
            case 0:
                for (int i = 0; i < 4; i++) {
                    Body b = four[i];
                    b.watches = d < 14;
                    // Each a little later than the one before, and none of them where the tune is.
                    b.m.mouth = (float) Math.max(0, Math.sin(b.m.time * (3.1 + i * .23) + i)) * .9f;
                    b.m.brow = (float) Math.sin(b.m.time * 1.3 + i);
                }
                // Heard out, by somebody who did not hit any of them. They could hardly believe it.
                if (d < 15 && !Passing.swinging()) heard += dt;
                if (heard > 17) {
                    Passing.aside("choir", false);
                    beat(1);
                }
                return;
            case 1:
                if (when(.8, dt)) four[1].say("He's still here.");
                if (when(2.6, dt)) {
                    four[0].noise("aside.choir.clap", 1.4, 1);
                    for (Body b : four) b.mood(Motion.DANCE);
                }
                if (when(5.8, dt)) four[3].say("We've never had one of those.");
                if (when(8.2, dt)) {
                    for (int i = 0; i < 4; i++) four[i].mood(Motion.STAND).go(x + Math.cos(i + 1) * 60, z + Math.sin(i + 1) * 60, 3 + i * .3);
                    finish();
                    done = false;
                    beat(2);
                }
                return;
            case 2:
                for (int i = cast.size() - 1; i >= 0; i--) if (cast.get(i).far(p) > 55 || cast.get(i).there() && t > 6) cast.remove(i);
                if (cast.isEmpty()) done = true;
                return;
            case 3:
                for (int i = cast.size() - 1; i >= 0; i--) if (cast.get(i).far(p) > 45) cast.remove(i);
                return;
            default:
        }
    }

    @Override
    void show(Stage s, float dt) {
        if (done || beat == 2) drum.show(s);
        else if (!cast.isEmpty()) drum.show(s);
    }

    @Override
    String hint(EntityPlayerSP p) {
        return (done || beat == 2) && Math.hypot(p.posX - drum.x, p.posZ - drum.z) < 2.2 ? "Beat the drum" : null;
    }

    private int beats;

    @Override
    void pressed(EntityPlayerSP p) {
        Noises.at("drum.beat", drum.x, drum.y + .6, drum.z, 1.4f, 1);
        // From over the hill, a bar later, all four of them.
        if (++beats % 4 == 0) Passing.far("aside.choir.clap", drum.x + 40, drum.y + 6, drum.z - 40, .7f, 90);
    }

    @Override
    void struck(Body b) {
        if (beat > 1) return;
        // They will be back. One bad review is nothing to a choir.
        Passing.aside("choir", false);
        b.noise("aside.choir.oops", 1.3, 1);
        for (int i = 0; i < 4; i++) {
            four[i].noise("goblin.flee", 1, 1 + i * .05);
            four[i].mood(Motion.STAND).go(x + Math.cos(i * 1.6) * 50, z + Math.sin(i * 1.6) * 50, 6);
        }
        beat(3);
    }

    @Override
    void left() {
        Passing.aside("choir", false);
    }
}
