package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;

import net.minecraft.client.entity.EntityPlayerSP;

/** The way over the marsh is lit, but only for those who are leaving. Walk out, look back, and there it is. */
final class Lanterns extends Aside {
    private static final int MOST = 24;
    private final java.util.List<Places.Place> way = new java.util.ArrayList<Places.Place>();
    private final java.util.List<Stuff> lamps = new java.util.ArrayList<Stuff>();
    private float[] lit = new float[0];
    private int reached;
    private float all;

    Lanterns() {
        super("lanterns");
        mark = "aside.lanterns.1";
        finds = 5;
    }

    @Override
    boolean built() {
        return spot(mark) != null && spot("aside.lanterns.end") != null;
    }

    @Override
    void set() {
        way.clear();
        lamps.clear();
        for (int i = 1; i <= MOST; i++) {
            Places.Place m = spot("aside.lanterns." + i);
            if (m == null) break;
            way.add(m);
            lamps.add(new Stuff("lantern", m.x, m.y - .72, m.z, m.yaw));
        }
        lit = new float[way.size()];
        reached = done ? way.size() : 0;
        all = done ? 1 : 0;
    }

    @Override
    void frame(Stage s, EntityPlayerSP p, float dt) {
        Places.Place end = spot("aside.lanterns.end");
        if (!done && Math.hypot(p.posX - end.x, p.posZ - end.z) < 4) {
            // From here one can see that it was never a long way.
            finish();
            Passing.cue("view");
        }
        if (done) all = Math.min(1, all + dt * .35f);
        for (int i = 0; i < way.size(); i++) {
            Places.Place m = way.get(i);
            double d = Math.hypot(m.x - p.posX, m.z - p.posZ);
            // Looking back is looking away from the end of it.
            boolean back = Math.hypot(m.x - end.x, m.z - end.z) > Math.hypot(p.posX - end.x, p.posZ - end.z) - 1.5;
            boolean turned = Math.abs(Sight.aside(s, end.x, end.z)) > 88;
            float want = done ? all * way.size() > i ? 1 : 0 : back && turned ? 1 : 0;
            lit[i] += (want - lit[i]) * Math.min(1, dt * (want > lit[i] ? 5 : 2.2f));
            if (!done && i >= reached && d < 3.2) {
                reached = i + 1;
                Noises.at("aside.lanterns", m.x, m.y, m.z, .8f, (float) Math.pow(2, new int[]{0, 2, 4, 7, 9}[i % 5] / 12.0 + i / 5 * .5));
            }
        }
    }

    @Override
    void play(float dt, EntityPlayerSP p) {
    }

    @Override
    void show(Stage s, float dt) {
        for (int i = 0; i < way.size(); i++) {
            float k = lit[i];
            if (k < .02f) continue;
            Places.Place m = way.get(i);
            Stuff l = lamps.get(i);
            l.actor.gone = 1 - k;
            l.roll = (float) Math.sin(s.time * 1.2 + i) * 4;
            l.show(s);
            s.motes.add(new Stage.Mote("glow", m.x, m.y - .4, m.z, .9f * k, 0, 1, .74f, .38f, .7f * k, 1.5f));
            // Only the nearest few really light anything: it is a long way, and the dark is wide.
            float in = k * (float) Math.min(1, (36 - Math.hypot(m.x - s.x, m.z - s.z)) / 8);
            if (in > 0) s.lamps.add(new Stage.Lamp(m.x, m.y - .3, m.z, 1.1f * in, .7f * in, .32f * in, 7));
        }
    }
}
