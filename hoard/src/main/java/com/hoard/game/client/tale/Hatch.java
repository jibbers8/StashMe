package com.hoard.game.client.tale;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.cast.Roster;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Pose;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Show;
import com.hoard.game.client.ui.Window;
import com.hoard.rpg.glass.NameBoard;


/** The egg goes into the great hearth, and something comes out. */
final class Hatch implements Hold.Scene {
    private static final String[] WHAT = {"", "startle", "look", "shake", "chirp", "hop", "look", "beg"};
    private static final float[] WHEN = {0, 6.2f, 7.2f, 8.6f, 9.8f, 11, 12.2f, 13.6f};
    private final double x, y, z, dx, dz;
    private final Pose egg = new Pose(Props.of("bare egg"));
    private final Stage.Actor shell = new Stage.Actor(egg);
    private final Role role = Roles.of("hatchling");
    private final Pose pose = new Pose(role.model());
    private final Stage.Actor pup = new Stage.Actor(pose);
    private final Motion m = new Motion();
    private float t, out = -1;
    private int did, cracks;
    private boolean asked;

    /** The fire, and which way somebody sitting before it looks. */
    private Hatch(double x, double y, double z, float yaw) {
        dx = Math.sin(Math.toRadians(yaw));
        dz = -Math.cos(Math.toRadians(yaw));
        this.x = x;
        this.y = y;
        this.z = z;
        m.seed = 5;
        m.mood = Motion.SLEEP;
        m.moodIn = 1;
    }

    static void begin(double x, double y, double z, float yaw) {
        Hatch h = new Hatch(x, y, z, yaw);
        Hold.take(h);
        Noises.at("hearth", h.x, y + .5, h.z, 1, 1);
    }

    private void act(String name) {
        com.hoard.engine.cast.Act a = Roster.act(role, name);
        if (a == null) return;
        if (m.act != null) {
            m.was = m.act;
            m.wasTime = m.actTime;
            m.wasLeft = 1;
        }
        m.act = a;
        m.actTime = 0;
        if (name.equals("chirp") || name.equals("beg")) Noises.at("pup.chirp", x, y + .6, z, 1, 1);
        if (name.equals("startle")) Noises.at("pup.chirp", x, y + .6, z, .7f, 1.25f);
    }

    @Override
    public void look(Stage s, float step) {
        if (out < 0) t += step;
        else out += step;
        // Out of the fire and up on to the hearthstone.
        float hatch = 5.6f, down = Camera.smooth((t - 10.8f) / 1.2f);
        // It lies in the embers on our side of the flames, or there would be nothing to see but fire.
        double from = .8 + 1.3 * down, px = x + dx * from, pz = z + dz * from, py = y + .3 + .2 * down + .5 * Math.sin(down * Math.PI);
        if (t < hatch) {
            float shake = t > 2 ? Math.min(1, (t - 2) / 3) : 0;
            float beat = (float) Math.max(0, Math.sin(t * (3 + shake * 4)));
            egg.clear().turn("egg", Math.sin(t * 31) * 7 * shake * beat, 0, Math.cos(t * 27) * 9 * shake * beat);
            egg.shine = 1 + shake * 2.5f;
            egg.settle();
            s.actors.add(shell.at(px, y + .15, pz, 20));
            int n = t > 2.4f ? 1 + (int) ((t - 2.4f) / .75f) : 0;
            if (n > cracks) {
                cracks = n;
                Noises.at("hit.stone", x, y + .5, z, .5f, 1.5f + n * .08f);
            }
        } else {
            if (cracks < 99) {
                cracks = 99;
                Noises.at("shatter", x, y + .5, z, 1, 1.2f);
            }
            m.time += step;
            if (m.act != null && (m.actTime += step) >= m.act.end) {
                m.was = m.act;
                m.wasTime = m.act.end;
                m.wasLeft = 1;
                m.act = null;
            }
            if (m.was != null && (m.wasLeft -= step * 5) <= 0) {
                m.was = null;
                m.wasLeft = 0;
            }
            m.moodIn = Math.max(0, 1 - (t - 6) * 1.2f);
            while (did + 1 < WHEN.length && t > WHEN[did + 1]) act(WHAT[++did]);
            if (asked && m.act == null && m.time % 4 < step) act(m.time % 8 < 4 ? "look" : "chirp");
            m.forward = down > 0 && down < 1 ? 1.5f : 0;
            m.walked += m.forward * step;
            role.pose(pose, m);
            pup.flash = Math.max(0, 1 - (t - hatch) * 2.5f);
            s.actors.add(pup.at(px, py, pz, (float) Math.toDegrees(Math.atan2(-dx, dz))));
            // Bits of shell, and the light it had in it.
            float b = t - hatch;
            if (b < 1.4f) for (int i = 0; i < 26; i++) {
                double a = i * 2.39996, v = 1.2 + i % 5 * .4, up = 2.2 + i % 7 * .4;
                s.chips.add(new Stage.Chip(x + dx * .8 + Math.cos(a) * v * b, y + .7 + up * b - 5 * b * b, z + dz * .8 + Math.sin(a) * v * b, .06f + i % 3 * .03f, i * 40 + b * 400, b * 300, 0, .5f, .34f, .38f, i % 4 == 0 ? 1.2f : 0));
            }
        }
        float hot = t < hatch ? Math.min(1, t / 3) : Math.max(.35f, 1.8f - (t - hatch));
        s.lamps.add(new Stage.Lamp(x, y + 1, z, 1.7f * hot, .95f * hot, .4f * hot, 8));
        for (int i = 0; i < 14; i++) {
            float k = (t * .5f + i * .137f) % 1;
            s.motes.add(new Stage.Mote("ember", x + Math.sin(i * 7.3 + t) * .5, y + .3 + k * 2.2, z + Math.cos(i * 5.1 + t * .8) * .5, .09f, i * 50, 1, .6f, .25f, (1 - k) * hot, 1.4f));
        }
        float k = out < 0 ? Camera.smooth(t / 1.2f) : 1 - Camera.smooth(out / .6f);
        // Low, before the fire, creeping nearer; and then down at its own height.
        double near = 3.4 - Math.min(.8, t * .13) + .25 * down, side = .5;
        Camera c = new Camera().at(x + dx * near - dz * side + dx * 1.55 * down, y + 1.05 + .05 * down, z + dz * near + dx * side + dz * 1.55 * down);
        c.towards(px, py + .45 + .13 * down, pz);
        c.fov = 44;
        c.ease(s, k);
        s.hands.clear();
        s.bars = Math.max(s.bars, k * .6f);
        if (t > 15 && !asked) {
            asked = true;
            Show.open(new NameBoard(name -> {
                Ours.send("name", "name", name);
                act("purr");
                Noises.at("pup.purr", x, y + .5, z, 1, 1);
                Show.open(null);
                out = 0;
                t = Math.max(t, 15);
            }));
        }
    }

    @Override
    public void draw(Window w, float step) {
    }

    @Override
    public void tick() {
        // However the page was left, it has to be called something.
        if (asked && out < 0 && Show.now() == null) asked = false;
    }

    @Override
    public boolean over() {
        return out > .6f;
    }
}
