package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.roam.Roads;

import net.minecraft.client.entity.EntityPlayerSP;

/** A door in a field, with nothing on the other side of it but the rest of the field. The key is under the mat. */
final class Door extends Aside {
    private Stuff leaf, other, key;
    private boolean has, tried;
    private float open, through;

    Door() {
        super("door");
        shared = true;
    }

    /** It stands in two places. */
    @Override
    double away(EntityPlayerSP p) {
        Places.Place m = spot("aside.door.out");
        return Math.min(super.away(p), Math.hypot(m.x - p.posX, m.z - p.posZ));
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.door.out") != null;
    }

    @Override
    void set() {
        leaf = new Stuff("leaf", 0, 0, 0, 0);
        other = new Stuff("leaf", 0, 0, 0, 0);
        ways[0] = new Way(spot(mark));
        ways[1] = new Way(spot("aside.door.out"));
        key = new Stuff("key", x + .15, y + .05, z + .1, 40);
        key.gone = true;
        has = done;
        tried = false;
        open = done ? 1 : 0;
        through = 0;
    }

    /** The middle of the opening, and which way one walks through it. */
    private static final class Way {
        final Places.Place mark;
        final double x, z;
        final int dx, dz;

        Way(Places.Place m) {
            int[] o = Roads.opening(m);
            mark = m;
            dx = o[0];
            dz = o[1];
            x = Math.floor(m.x) + .5 + dx;
            z = Math.floor(m.z) + .5 + dz;
        }

        /** How far before or behind it, and how far to one side. */
        double off(EntityPlayerSP p) {
            return (p.posX - x) * dx + (p.posZ - z) * dz;
        }

        double aside(EntityPlayerSP p) {
            return Math.abs((p.posX - x) * dz) + Math.abs((p.posZ - z) * dx);
        }

        /** On one of its posts. */
        void hang(Stuff l, float open) {
            l.x = x - (dz != 0 ? .47 : 0);
            l.y = mark.y;
            l.z = z - (dx != 0 ? .47 : 0);
            l.yaw = (dx != 0 ? 270 : 180) - open * 104;
        }
    }

    private final Way[] ways = new Way[2];

    @Override
    void play(float dt, EntityPlayerSP p) {
        boolean wide = done || beat > 1;
        open += ((wide ? 1 : 0) - open) * Math.min(1, dt * 2.2);
        ways[0].hang(leaf, open);
        ways[1].hang(other, open);
        if (through > 0) through -= dt;
        if (open < .6f) {
            // Shut is shut, though there is nothing on the other side of it but the other side.
            for (Way w : ways) {
                double off = w.off(p);
                if (w.aside(p) > .8 || Math.abs(p.posY - w.mark.y) > 1.8 || Math.abs(off) > .42) continue;
                double to = (off < 0 ? -.43 : .43) - off;
                p.setPosition(p.posX + w.dx * to, p.posY, p.posZ + w.dz * to);
                p.motionX *= Math.abs(w.dz);
                p.motionZ *= Math.abs(w.dx);
            }
            return;
        }
        // Through one of them, whichever way, is out of the other.
        for (int i = 0; i < 2; i++) {
            if (through > 0 || ways[i].aside(p) > .62 || Math.abs(p.posY - ways[i].mark.y) > 1.2 || Math.abs(ways[i].off(p)) > .4) continue;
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
            Way m = ways[i];
            if (Math.hypot(s.x - m.x, s.z - m.z) > 60) continue;
            s.lamps.add(new Stage.Lamp(m.x, m.mark.y + 1.2, m.z, .9f * open, .75f * open, .45f * open, 6));
            for (int k = 0; k < 9; k++) {
                double a = Math.sin(s.time * .5 + k * 2.4) * .34;
                s.motes.add(new Stage.Mote("glow", m.x + Math.abs(m.dz) * a, m.mark.y + .25 + k * .2, m.z + Math.abs(m.dx) * a, .55f, 0, 1, .86f, .6f, .3f * open, 1.1f));
            }
        }
    }

    @Override
    String hint(EntityPlayerSP p) {
        if (done || beat > 1 || far(p, spot(mark)) > 3.4) return null;
        return has ? "Unlock the door" : tried ? "Look under the mat" : "Try the door";
    }

    @Override
    void pressed(EntityPlayerSP p) {
        if (!has && !tried) {
            tried = true;
            Noises.at("aside.door.key", x, y + 1, z, .6f, .6f);
        } else if (!has) {
            has = true;
            Noises.at("aside.door.key", x, y, z, 1, 1);
            Passing.mote("star", x, y + .3, z, 0, .3, 0, .3, 0, 0xFFE6A0, 1, 1.4, 0, 0, .7);
        } else {
            Noises.at("aside.door.open", x, y + 1, z, 1, 1);
            beat(2);
        }
    }
}
