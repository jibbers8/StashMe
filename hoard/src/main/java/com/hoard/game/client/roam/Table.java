package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** Laid for one more than can come. It has been about to arrive for eleven years, and nobody has liked to begin. */
final class Table extends Aside {
    private Stuff[] candles;
    private float lit;
    /** Whether the one it is laid for has sat down since. */
    private boolean came;

    Table() {
        super("table");
        shared = true;
        finds = 8;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.table.sun") != null;
    }

    @Override
    void set() {
        Places.Place sun = spot("aside.table.sun");
        candles = new Stuff[3];
        for (int i = 0; i < 3; i++) {
            double k = .3 + i * .2, cx = x + (sun.x - x) * k, cz = z + (sun.z - z) * k;
            candles[i] = new Stuff("candle", cx, com.hoard.game.foe.Ways.floor(Body.world(), cx, Math.max(y, sun.y) + 1.6, cz, 4), cz, i * 30);
        }
        came = Passing.flag("freed.vesper");
        lit = done || came ? 1 : 0;
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
        if (beat != 1) return;
        if (came) {
            lit = Math.max(0, 1 - t / 2.4f);
            if (!done && when(3.4, dt)) finish();
            return;
        }
        lit = Math.min(1, t / 2.4f);
        if (when(1.6, dt)) Passing.cue("view");
        // It gets no lower. But for a moment it does look as if it had seen.
        if (when(5, dt)) finish();
    }

    @Override
    void show(Stage s, float dt) {
        for (int i = 0; i < 3; i++) {
            float k = Math.max(0, Math.min(1, lit * 3 - i));
            candles[i].pose.clear().grow("flame", k, k, k).settle();
            candles[i].actor.scale = came ? .2f : .55f;
            candles[i].show(s);
            if (k > 0) s.lamps.add(new Stage.Lamp(candles[i].x, candles[i].y + .35, candles[i].z, .9f * k, .6f * k, .28f * k, 5));
        }
        if (came || beat != 1 || t > 9) return;
        Places.Place sun = spot("aside.table.sun");
        s.mood.shaft((x + sun.x) / 2, y, (z + sun.z) / 2, 7, (float) Math.max(0, Math.min(1, Math.min(t / 3, (9 - t) / 3))));
    }

    @Override
    String hint(EntityPlayerSP p) {
        if (came) return beat == 0 && lit > 0 && far(p) < 3 ? "Put the candles out" : null;
        return !done && beat == 0 && far(p) < 3 ? "Light the candles for it" : null;
    }

    @Override
    void pressed(EntityPlayerSP p) {
        Noises.at("aside.chalk.light", x, y + 1, z, came ? .25f : .6f, came ? .7f : 1.4f);
        beat(1);
    }
}
