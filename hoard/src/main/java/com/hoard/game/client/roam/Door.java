package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** A door in a field, with nothing on the other side of it but the rest of the field. The key is under the mat. */
final class Door extends Aside {
    private Stuff leaf, other, key;
    private boolean has;
    private float open, through;
    private double side;

    Door() {
        super("door");
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.door.out") != null;
    }

    @Override
    void set() {
        leaf = new Stuff("leaf", 0, 0, 0, 0);
        other = new Stuff("leaf", 0, 0, 0, 0);
        hang(leaf, spot(mark));
        hang(other, spot("aside.door.out"));
        key = new Stuff("key", x + .15, y + .05, z + .1, 40);
        key.gone = true;
        has = done;
        open = done ? 1 : 0;
        through = 0;
    }

    /** On the left side of the opening, which is the block north of the mark. */
    private static void hang(Stuff l, Places.Place m) {
        l.x = Math.floor(m.x) + .03;
        l.y = m.y;
        l.z = Math.floor(m.z) - .5;
        l.yaw = 180;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        boolean wide = done || beat > 1;
        open += ((wide ? 1 : 0) - open) * Math.min(1, dt * 2.2);
        leaf.yaw = 180 - open * 104;
        other.yaw = 180 - open * 104;
        if (through > 0) through -= dt;
        if (open < .6f) {
            // Shut is shut, though there is nothing on the other side of it but the other side.
            Places.Place m = spot(mark);
            double off = p.posZ - (Math.floor(m.z) - .5);
            if (Math.abs(p.posX - (Math.floor(m.x) + .5)) < .8 && Math.abs(p.posY - m.y) < 1.8 && Math.abs(off) < .42) {
                p.setPosition(p.posX, p.posY, Math.floor(m.z) - .5 + (off < 0 ? -.43 : .43));
                p.motionZ = 0;
            }
            return;
        }
        // Through one of them, whichever way, is out of the other.
        for (int i = 0; i < 2; i++) {
            Places.Place m = spot(i == 0 ? mark : "aside.door.out"), to = spot(i == 0 ? "aside.door.out" : mark);
            if (through > 0 || Math.abs(p.posX - (Math.floor(m.x) + .5)) > .62 || Math.abs(p.posY - m.y) > 1.2 || Math.abs(p.posZ - (Math.floor(m.z) - .5)) > .4) continue;
            through = 1.6f;
            Passing.ask("door", i == 0 ? "aside.door.out" : mark);
            Passing.cue("odd");
            Noises.near("aside.door.open", .7f, 1.1f);
            if (!done) finish();
            return;
        }
    }

    @Override
    void show(Stage s, float dt) {
        if (Math.hypot(s.x - leaf.x, s.z - leaf.z) < 90) leaf.show(s);
        if (Math.hypot(s.x - other.x, s.z - other.z) < 60) other.show(s);
        key.show(s);
        s.dark = Math.max(s.dark, Math.min(1, through * 1.4f - .9f));
        if (open < .3f) return;
        // There is a light on in there. Wherever there is.
        for (int i = 0; i < 2; i++) {
            Places.Place m = spot(i == 0 ? mark : "aside.door.out");
            if (Math.hypot(s.x - m.x, s.z - m.z) > 60) continue;
            s.lamps.add(new Stage.Lamp(Math.floor(m.x) + .5, m.y + 1.2, Math.floor(m.z) - .5, .9f * open, .75f * open, .45f * open, 6));
            for (int k = 0; k < 9; k++) {
                double a = s.time * .5 + k * 2.4;
                s.motes.add(new Stage.Mote("glow", Math.floor(m.x) + .5 + Math.sin(a) * .34, m.y + .25 + k * .2, Math.floor(m.z) - .5, .55f, 0, 1, .86f, .6f, .3f * open, 1.1f));
            }
        }
    }

    @Override
    String hint(EntityPlayerSP p) {
        if (done || beat > 1 || far(p, spot(mark)) > 3.4) return null;
        return has ? "Unlock the door" : "Look under the mat";
    }

    @Override
    void pressed(EntityPlayerSP p) {
        if (!has) {
            has = true;
            Noises.at("aside.door.key", x, y, z, 1, 1);
            Passing.mote("star", x, y + .3, z, 0, .3, 0, .3, 0, 0xFFE6A0, 1, 1.4, 0, 0, .7);
        } else {
            Noises.at("aside.door.open", x, y + 1, z, 1, 1);
            beat(2);
        }
    }
}
