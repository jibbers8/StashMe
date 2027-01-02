package com.hoard.game.client.tale;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roster;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Passing;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.story.People;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

import java.util.Random;

/**
 * Saint Orrin's, when Dirge is dead: the forty get up once more, of themselves, and stand in the nave as they stood in the yard at Highwick, and
 * their captain has something to report. Then they are let go, or are told to stand for one more night.
 */
final class Muster implements Eyes.Prop {
    /** So many behind each other and beside each other, with the captain before them, and how far apart. */
    private static final int DEEP = 8, WIDE = 5;
    private static final double APART = 2.7, ACROSS = 2.6;
    private static final int WAIT = 0, GOES = 1, MARCH = 2;
    private static final Random R = new Random();
    private static final Muster I = new Muster();
    private Motion[] how;
    private Pose[] pose;
    private final Stage.Actor[] who = new Stage.Actor[DEEP * WIDE];
    private final double[][] at = new double[DEEP * WIDE][];
    private final boolean[] up = new boolean[DEEP * WIDE];
    private Folk.One captain;
    private boolean here, was, known;
    private int does;
    private float t, last;

    private Muster() {
    }

    static void register() {
        Eyes.PROPS.add(I);
    }

    /** Whether they stand there, so that it is worth looking at how they go. */
    static boolean stands() {
        return I.here && I.does == WAIT;
    }

    private static double off(double much) {
        return (R.nextDouble() - .5) * 2 * much;
    }

    /** They have been told. */
    static void told(boolean sworn) {
        if (!I.here) return;
        I.does = sworn ? MARCH : GOES;
        I.t = 0;
    }

    /** So far on with it, by the clock of whoever is showing it. */
    static void at(float t) {
        if (I.does != WAIT) I.t = t;
    }

    /** Where the captain stands. They are behind her, eastwards. */
    static double[] front() {
        Places.Place l = Hoard.places().one("lair dirge");
        return l == null ? null : new double[]{l.x + 4 + I.aside, l.y, l.z};
    }

    /** So much further on, so that nobody has to stand in what is left of him. */
    private double aside;

    private double clear(EntityPlayerSP p) {
        Places.Place l = Hoard.places().one("lair dirge");
        for (Object o : p.worldObj.loadedEntityList) {
            if (!(o instanceof com.hoard.game.foe.EntityFoe) || !((com.hoard.game.foe.EntityFoe) o).kind.id.equals("dirge")) continue;
            net.minecraft.entity.Entity e = (net.minecraft.entity.Entity) o;
            double x = e.posX - l.x - 4;
            if (Math.abs(e.posZ - l.z) > 11) return 0;
            // On past him towards the door, or else all of them before him, towards the organ.
            return x < 1.5 ? Math.max(0, Math.min(9, x + 7.5)) : x > 4 + DEEP * APART + 6 ? 0 : Math.max(-33, x - 7 - 4 - DEEP * APART);
        }
        return 0;
    }

    private void comes(EntityPlayerSP p, boolean seen) {
        aside = clear(p);
        double[] f = front();
        if (pose == null) {
            Role r = Roster.role("forty");
            pose = new Pose[DEEP];
            how = new Motion[DEEP];
            for (int i = 0; i < DEEP; i++) {
                pose[i] = new Pose(r.model());
                how[i] = new Motion();
                how[i].seed = i * 7919 + 13;
            }
        }
        for (int i = 0; i < who.length; i++) {
            int row = i / WIDE, file = i % WIDE;
            double x = f[0] + 4 + row * APART + R.nextDouble() * .16, z = f[2] + (file - (WIDE - 1) / 2.0) * ACROSS + R.nextDouble() * .16;
            // The dead stand a little higher in it than we do, and nobody can see their feet.
            double y = Ways.floor(p.worldObj, x, f[1] + 2, z, 6);
            at[i] = new double[]{x, y < f[1] + .5 ? y + .45 : y, z};
            who[i] = new Stage.Actor(pose[row]);
            up[i] = seen;
        }
        // The fortieth is she.
        at[who.length - 1] = null;
        People.Person c = People.of("lord.dirge");
        captain = c == null ? null : new Folk.One(c);
        if (captain != null) {
            captain.x = f[0];
            captain.z = f[2];
            captain.y = Ways.floor(p.worldObj, f[0], f[1] + 2, f[2], 6);
            captain.home = captain.yaw = 90;
            captain.placed = true;
        }
        for (Motion m : how) {
            m.lost = 0;
            m.extra = 0;
            m.act = m.was = null;
            m.forward = 0;
        }
        here = true;
        does = WAIT;
        t = seen ? 60 : 0;
    }

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        double[] f = front();
        float dt = Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        if (p == null || f == null) return;
        boolean waits = Ours.TALE.flag("down.dirge") && !Ours.TALE.flag("freed.dirge");
        double far = Math.hypot(p.posX - f[0], p.posZ - f[2]);
        if (waits && !here && far < 90) comes(p, known && was);
        // Should nobody look on while they go, they have gone.
        if (here && (far > 110 || !waits && does == WAIT && gone > 3)) here = false;
        gone = !waits && does == WAIT ? gone + dt : 0;
        known = true;
        was = waits;
        if (!here) return;
        t += dt;
        for (int i = 0; i < DEEP; i++) moves(how[i], pose[i], i, dt);
        for (int i = 0; i < who.length; i++) if (at[i] != null) one(s, i, dt);
        if (captain != null) captain(s, p, dt);
        if (does != WAIT && t > 19) here = false;
    }

    private float gone;

    /** When a row begins with it. */
    private float due(int row) {
        return does == WAIT ? 1.2f + row * .5f : does == GOES ? 2.2f + row * .22f : 2.4f + (DEEP - 1 - row) * .55f;
    }

    private void moves(Motion m, Pose p, int row, float dt) {
        m.time += dt;
        float k = t - due(row);
        m.forward = 0;
        if (does == WAIT) {
            m.extra = Math.max(0, Math.min(1, (k - 1.6f) / 1.5f));
            if (k < 1.95f) act(m, "rise", Math.max(.002f, k));
            else m.act = null;
        } else if (does == GOES) {
            if (k > 0 && k < 2.5f) act(m, "bare", k);
            else {
                m.act = null;
                if (k >= 2.5f) m.lost = 1;
            }
            m.extra = k < 3.4f ? 1 + .3f * Math.max(0, Math.min(1, k)) : Math.max(0, 1.3f - (k - 3.4f) * 1.3f);
        } else {
            // One blade after another goes up, from the front; then the last rank leads off.
            float q = t - .5f - row * .12f;
            if (q > 0 && q < 2.3f) act(m, "salute", q);
            else m.act = null;
            m.extra = 1 + .4f * Math.max(0, Math.min(1, q));
            float w = Math.max(0, Math.min(1, (t - 3.2f - (DEEP - 1 - row) * .5f) / .7f));
            m.forward = 2.1f * w;
        }
        m.moodIn = 0;
        Roster.role("forty").pose(p, m);
    }

    private static void act(Motion m, String name, float t) {
        m.act = Roster.act(Roster.role("forty"), name);
        m.actTime = Math.min(t, m.act.end - .01f);
        m.was = null;
        m.wasLeft = 0;
    }

    private void one(Stage s, int i, float dt) {
        int row = i / WIDE;
        double[] a = at[i];
        Stage.Actor o = who[i];
        float yaw = 90, k = t - due(row);
        if (does == WAIT && k < -.1f) return;
        if (does == WAIT && !up[i] && k > .2f) {
            up[i] = true;
            Passing.ring(a[0], a[2], 1);
            if (i % WIDE == 2) Noises.at("splash", a[0], a[1] + .5, a[2], .5f, 1.1f + R.nextFloat() * .2f);
        }
        if (does == WAIT && k > .3f && k < 2.4f && R.nextFloat() < dt * 14) Passing.mote("drop", a[0] + off(.4), a[1] + 1 + R.nextDouble(), a[2] + off(.4), 0, 0, 0, .09, 0, 0xA9D3CC, .9, .3, 14, .1, .9);
        o.gone = 0;
        if (does == MARCH) {
            // About turn, by the left, and away up the nave to the doors.
            float w = Math.max(0, Math.min(1, (t - 2.9f - (DEEP - 1 - row) * .5f) / .6f));
            yaw = 90 - 180 * w * w * (3 - 2 * w);
            a[0] += how[row].forward * dt;
            double y = Ways.floor(Minecraft.getMinecraft().theWorld, a[0], a[1] + 1.2, a[2], 3);
            a[1] += Math.max(-3 * dt, Math.min(3 * dt, (y < front()[1] + .5 ? y + .45 : y) - a[1]));
            float out = (float) Math.max(0, Math.min(1, (a[0] - front()[0] - 31) / 7));
            o.gone = out;
            if (out >= 1) return;
            if (how[row].forward > 1 && R.nextFloat() < dt * 1.5f) Passing.ring(a[0], a[2], .4f);
        } else if (does == GOES) {
            float g = k - 3.2f - (i * 37 % 11) * .09f;
            if (g > 0) {
                o.gone = Math.min(1, g / 2.2f);
                leaves(s, a, i, g, dt);
                if (o.gone >= 1) return;
            }
        }
        float lit = how[row].extra * (1 - o.gone);
        double ahead = Math.sin(Math.toRadians(yaw)) * -.3;
        if (lit > .02f) s.motes.add(new Stage.Mote("glow", a[0] + ahead, a[1] + 1.2, a[2], 1.5f, 0, 1, .74f, .42f, .55f * lit, 1.5f));
        if (i % 2 == 0 && lit > .02f) s.lamps.add(new Stage.Lamp(a[0] + ahead * 4, a[1] + 1.7, a[2] + .6, 1.5f * lit, 1.05f * lit, .55f * lit, 5));
        o.at(a[0], a[1], a[2], yaw);
        s.actors.add(o);
    }

    /** What was in him goes up through where the roof was, and towards the window. */
    private static void leaves(Stage s, double[] a, int i, float g, float dt) {
        if (g > 9) return;
        double up = .28 * g * g * Math.min(1, g / 2) + .1 * g, x = a[0] - .2 - .05 * g * g + Math.sin(g * 1.1 + i) * .2, y = a[1] + 1.2 + up, z = a[2] + Math.cos(g * .9 + i * 2) * .2;
        float seen = Math.min(1, g * 2) * Math.min(1, (9 - g) / 2);
        s.motes.add(new Stage.Mote("dot", x, y, z, .3f, 0, 1, .82f, .5f, seen, 5));
        s.motes.add(new Stage.Mote("glow", x, y, z, 1.7f, 0, 1, .66f, .3f, .7f * seen, 2));
        if (i % 3 == 0) s.lamps.add(new Stage.Lamp(x, y, z, 1.3f * seen, .85f * seen, .4f * seen, 9));
        if (g < 2.2f && R.nextFloat() < dt * 16) Passing.mote("ember", a[0] + off(.5), a[1] + R.nextDouble() * 1.8, a[2] + off(.5), 0, .8, 0, .08, 0, 0xFFD9A0, 1, 1.6, -.4, .2, 1.4);
    }

    private void captain(Stage s, EntityPlayerSP p, float dt) {
        float in = does == WAIT ? Math.max(0, Math.min(1, (t - 6.4f) / 1.6f)) : 1;
        if (does == MARCH) {
            // She goes last.
            float w = Math.max(0, Math.min(1, (t - 7.5f) / .8f));
            captain.home = 90 - 180 * w;
            if (w >= 1) {
                captain.x += 1.9 * dt;
                captain.y = Ways.floor(p.worldObj, captain.x, captain.y + 1.2, captain.z, 3);
                in = (float) Math.max(0, Math.min(1, (20 - t) / 3));
            }
        } else if (does == GOES) in = Math.max(0, Math.min(1, (11 - t) / 2));
        if (in <= 0) return;
        captain.frame(dt, p);
        captain.actor.gone = 1 - in;
        captain.actor.at(captain.x, captain.y, captain.z, captain.yaw);
        s.actors.add(captain.actor);
        s.lamps.add(new Stage.Lamp(captain.x - .5, captain.y + 1.6, captain.z, .6f * in, .75f * in, .7f * in, 5));
    }

    /** Whether it is she who is to be talked to. */
    static boolean asks(EntityPlayerSP p, boolean pressed) {
        if (!stands() || I.captain == null || I.t < 8 || Math.hypot(I.captain.x - p.posX, I.captain.z - p.posZ) > 4 || Math.abs(I.captain.y - p.posY) > 3 || I.captain.who.news(Ours.TALE) == null) return false;
        Glass.hint("{key.hoard.talk}  Talk to " + I.captain.who.called);
        if (pressed) Folk.talk(I.captain);
        return true;
    }
}
