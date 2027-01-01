package com.hoard.game.client;

import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Vox;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Siege;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Random;

/**
 * What there is to see of the night of the siege besides those who fight in it: the evening going out of the sky and into the lamps they carry,
 * the line of those coming up from the vale, the crowd before the gate, and the bars.
 */
public final class Onslaught implements Eyes.Prop {
    static final Onslaught I = new Onslaught();
    /** The road they come by, out of the trees beyond the vale, along the lake, and up the causeway: x z. */
    private static final double[] ROAD = {792, 436, 770, 439, 752, 446, 742, 453, 733, 462, 724, 467, 711, 467, 692, 476, 673, 483, 657, 494, 647, 508, 642, 528, 636, 542, 618, 545, 598, 545, 597, 531, 600, 517, 601, 501, 608, 489, 615, 482, 614, 475, 603, 475, 590, 476, 582, 479, 576, 483, 571, 489, 565, 494, 560, 499, 546, 500.5};
    private static final int LIGHTS = 74, NEAR = 15;
    private static final double APART = 4.6;

    private final Minecraft mc = Minecraft.getMinecraft();
    private Siege.Stage stage;
    private double began, last = -1;
    private boolean kiln, open, woken;
    private float dusk, bars = 1, line, shaken;
    /** Every block of the way: x y z. */
    private double[] way;
    private Role[] roles;
    private final Pose[] poses = new Pose[4];
    private final Motion[] motions = new Motion[4];
    private Stage.Actor gate;
    private Furnace furnace;

    private Onslaught() {
    }

    static void register() {
        Eyes.PROPS.add(I);
        Wire.onClient("siege", I::heard);
    }

    private void heard(NBTTagCompound t) {
        String what = t.getString("what");
        Siege.Stage s = Siege.Stage.of(t.getString("stage"));
        double at = Feel.now() - t.getInteger("t") / 20.0;
        kiln = t.getBoolean("kiln");
        open = t.getBoolean("open");
        // Lights on a hill have no music. Ladders have.
        Music.siege(!what.equals("end") && s != null && s != Siege.Stage.NIGHT);
        if (what.equals("end")) {
            stage = null;
            Music.siege(false);
            return;
        }
        if (what.equals("night")) woken = true;
        if (s != stage) woken = false;
        stage = s;
        // Nothing but wind until the first ladder, and none of it again once they have gone. Whoever waits in the hall brings her own.
        Music.siege(s == Siege.Stage.WALL || s == Siege.Stage.GATE || s == Siege.Stage.COURT);
        if (Math.abs(began - at) > .3 || what.equals("night")) began = at;
        if (stage == Siege.Stage.NIGHT && t.getInteger("t") > 0 && what.equals("stage") && line > 0) woken = true;
        if (what.equals("horn")) {
            // From over there, and then from the hill behind it.
            Noises.far("siege.horn", t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), 2, 200);
        }
        if (what.equals("kiln") && furnace != null) furnace.breathes();
        if (what.equals("boom")) {
            double d = mc.thePlayer == null ? 99 : mc.thePlayer.getDistance(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
            if (d < 40) Feel.rattle((float) (.34 * (1 - d / 44)));
            shaken = 1;
            Noises.far("siege.ram", t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), 2.4f, 120);
            for (int i = 0; i < 26; i++) Dust.mote("smoke_1", 538.6 + Dust.off(.6), 112.2 + Dust.R.nextDouble() * 6, 500.5 + Dust.off(2.6), -1.2 + Dust.off(.6), -.3, Dust.off(.5), .5, .9, 0xA89A88, .5, 0, .6, .7, 1.8);
        }
        if (what.equals("ladder")) Noises.far("siege.ladder", t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), 2, 60);
        if (what.equals("ladder")) for (int i = 0; i < 8; i++) Dust.mote("smoke_1", t.getDouble("x") - .5, t.getDouble("y"), t.getDouble("z") + Dust.off(.6), -1 + Dust.off(.5), .6, Dust.off(.6), .35, .7, 0xB8AFA0, .5, 0, .4, .8, 1);
    }

    private static float ease(float a, float b, double dt, double seconds) {
        return (float) (a + (b - a) * (1 - Math.exp(-dt / seconds * 3)));
    }

    /** How long the whole way is, a block to each step. */
    private void pave() {
        int n = 0;
        for (int i = 0; i + 3 < ROAD.length; i += 2) n += (int) Math.hypot(ROAD[i + 2] - ROAD[i], ROAD[i + 3] - ROAD[i + 1]);
        way = new double[n * 3];
        int k = 0;
        for (int i = 0; i + 3 < ROAD.length; i += 2) {
            int m = (int) Math.hypot(ROAD[i + 2] - ROAD[i], ROAD[i + 3] - ROAD[i + 1]);
            for (int j = 0; j < m; j++) {
                double x = ROAD[i] + (ROAD[i + 2] - ROAD[i]) * j / m, z = ROAD[i + 1] + (ROAD[i + 3] - ROAD[i + 1]) * j / m;
                way[k++] = x;
                way[k++] = ground(x, z);
                way[k++] = z;
            }
        }
    }

    private static double ground(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        // Under the trees, not on them.
        for (int y = 118; y > 70; y--) {
            Vox v = Vox.of(Hoard.land().cell(bx, y, bz));
            if (v.solid && v != Vox.LEAVES) return y + 1;
        }
        return 80;
    }

    @Override
    public void set(Stage s, float partial) {
        double t = Feel.now(), dt = last < 0 ? 0 : Math.max(0, Math.min(.1, t - last));
        last = t;
        boolean on = stage != null && stage != Siege.Stage.WON;
        double sec = t - began;
        line = ease(line, !on ? 0 : stage == Siege.Stage.NIGHT ? woken ? (float) Math.min(1, sec / Siege.NIGHT) : 0 : 1, dt, 1);
        // It goes out of the sky as they come. They have it with them.
        dusk = ease(dusk, on ? stage == Siege.Stage.NIGHT ? .25f + .75f * line : 1 : 0, dt, 5);
        if (dusk < .002f) return;
        s.night = Math.max(s.night, .66f * dusk);
        s.stars = Math.max(s.stars, .5f * dusk);
        if (Hoard.land() == null) return;
        if (way == null) pave();
        for (java.util.Iterator<double[]> i = over.keySet().iterator(); i.hasNext(); ) if (!falls(s, i.next(), dt)) i.remove();
        if (line > .01f) lights(s, t, dt, on && stage == Siege.Stage.NIGHT ? sec : 999);
        gate(s, dt);
        if (!kiln || !on || stage == Siege.Stage.HALL) return;
        if (furnace == null) furnace = new Furnace();
        furnace.draw(s, (float) dt, stage != Siege.Stage.NIGHT || woken && sec > Siege.HORN);
    }

    private void lights(Stage s, double t, double dt, double sec) {
        if (roles == null) {
            roles = new Role[]{Roles.of("gilded pike"), Roles.of("gilded lamp"), Roles.of("gilded pike"), Roles.of("gilded knight")};
            for (int i = 0; i < 4; i++) {
                poses[i] = new Pose(roles[i].model());
                motions[i] = new Motion();
                motions[i].seed = i * 77;
            }
        }
        int all = way.length / 3;
        // So much of the line is on the road by now; the first of them stops a little way off from the gate.
        double front = all - Siege.left(sec);
        boolean walks = stage == Siege.Stage.NIGHT;
        for (int i = 0; i < 4; i++) {
            Motion m = motions[i];
            m.time = (float) t;
            m.forward = walks ? (float) Siege.MARCH : 0;
            m.walked += m.forward * dt;
            m.alert = walks ? 0 : 1;
            roles[i].pose(poses[i], m);
        }
        boolean thin = stage == Siege.Stage.COURT || stage == Siege.Stage.HALL;
        Random r = new Random(7);
        for (int i = 0; i < LIGHTS; i++) {
            double across = (r.nextDouble() - .5) * 2.6, off = r.nextDouble() * 2, sway = r.nextDouble() * 9;
            double at = front - i * APART - off - (thin ? 26 : 9);
            float lit = (float) Siege.lit(i, sec) * Math.min(1, line * 8);
            if (at < 1 || lit <= 0) continue;
            int k = Math.min(all - 2, (int) at);
            double f = Math.min(1, at - k), x = way[k * 3] + (way[k * 3 + 3] - way[k * 3]) * f, z = way[k * 3 + 2] + (way[k * 3 + 5] - way[k * 3 + 2]) * f;
            double gx = way[k * 3 + 3] - way[k * 3], gz = way[k * 3 + 5] - way[k * 3 + 2], l = Math.max(.01, Math.hypot(gx, gz));
            x -= gz / l * across;
            z += gx / l * across;
            double y = way[k * 3 + 1] + (way[k * 3 + 4] - way[k * 3 + 1]) * f, d = Math.sqrt((x - s.x) * (x - s.x) + (z - s.z) * (z - s.z));
            float yaw = (float) Math.toDegrees(Math.atan2(-gx, gz));
            // Two steps of each tread up; the lamp goes up and down with whoever carries it.
            double bob = Math.sin(t * 5 + sway) * (walks ? .07 : .02), up = y + 3.1 + bob;
            float beat = (float) (.9 + .1 * Math.sin(t * 7 + sway * 3) + .05 * Math.sin(t * 17 + sway));
            double big = Math.max(.5, d * .0125);
            s.motes.add(new Stage.Mote("glow", x, up, z, (float) (big * 2.6 * beat * (2 - lit)), 0, 1, .62f, .24f, .5f * lit, 1.5f));
            s.motes.add(new Stage.Mote("dot", x, up, z, (float) (big * .62), 0, 1, .86f, .55f, lit, 2.6f));
            if (d > 120) continue;
            // Near enough to be somebody: who carries it, and two beside him in its light.
            for (int j = 0; j < 3; j++) {
                int who = j == 0 ? 1 : j == 1 ? 0 : i % 5 == 0 ? 3 : 2;
                double back = j == 0 ? 0 : 1.1, side = j == 0 ? 0 : j == 1 ? .9 : -.9, ax = x - gx / l * back - gz / l * side, az = z - gz / l * back + gx / l * side;
                if (Eyes.behind(s, ax, az)) continue;
                s.actors.add(new Stage.Actor(poses[who]).at(ax, ground(ax, az), az, yaw));
            }
            if (i < 3) s.lamps.add(new Stage.Lamp(x, up, z, 1.5f * beat * lit, .85f * beat * lit, .32f * beat * lit, 9));
        }
    }

    /** Ladders on their way down: how far over, in degrees, how fast, and where its foot is. */
    private final java.util.Map<double[], Stage.Actor> over = new java.util.LinkedHashMap<double[], Stage.Actor>();

    /** Pushed off. It stands upright for a moment, as if it were thinking about it. */
    static void topples(Seen s) {
        I.over.put(new double[]{0, 16, s.x, s.y, s.z, 0}, s.actor);
        Noises.at("hit.wood.heavy", s.x, s.y + 9, s.z, 1.6f, .8f);
    }

    private boolean falls(Stage s, double[] o, double dt) {
        // Slow where it stands on end, and then there is no holding it.
        o[1] += Math.sin(Math.toRadians(Math.max(4, o[0]))) * 150 * dt;
        o[0] += o[1] * dt;
        if (o[0] > 100) {
            // Over the ledge with it, and down where nobody sees it.
            o[5] += 20 * dt;
            o[3] -= o[5] * dt;
        }
        if (o[0] > 100 && o[5] - 20 * dt < 1e-6) {
            Noises.at("break", o[2] + 5, o[3], o[4], 1.8f, .7f);
            Noises.at("land", o[2] + 5, o[3], o[4], 1.6f, .8f);
            for (int i = 0; i < 26; i++) Dust.chip(o[2] + 1 + Dust.R.nextDouble() * 9, o[3] + .3, o[4] + Dust.off(.6), 1 + Dust.off(2), 2 + Dust.R.nextDouble() * 4, Dust.off(2), Dust.R.nextInt(3) == 0 ? .18 : .1, 0x6E5038, 0, 2);
            for (int i = 0; i < 10; i++) Dust.mote("smoke_1", o[2] + 1 + Dust.R.nextDouble() * 8, o[3] + .2, o[4] + Dust.off(1), Dust.off(1), .6, Dust.off(1), .6, 1, 0x8A8074, .5, 0, .2, .8, 1.6);
        }
        Stage.Actor a = over.get(o);
        a.at(o[2], o[3], o[4], 90);
        a.pitch = (float) -Math.min(o[0], 128);
        s.actors.add(a);
        return o[5] < 24;
    }

    private void gate(Stage s, double dt) {
        // They come down with the first lights and go up again by whoever's hand that is.
        float to = stage == null || open ? 1 : stage == Siege.Stage.NIGHT ? line > .3f ? 0 : 1 : 0;
        bars += Math.max(-dt * .9, Math.min(dt * .36, to - bars));
        shaken = Math.max(0, shaken - (float) dt * 2.4f);
        if (bars > .99f) return;
        if (gate == null) {
            Role r = Roles.of("portcullis");
            Pose p = new Pose(r.model());
            r.pose(p, new Motion());
            gate = new Stage.Actor(p);
        }
        double rock = Math.sin(shaken * 40) * shaken * .07;
        s.actors.add(gate.at(539.5 - rock, 112 + bars * 4.3, 500.5, 90));
    }

    /** Whether it is going on: then not everybody who has been struck by somebody is our business. */
    public static boolean on() {
        return I.stage != null;
    }

    /** Another game. */
    static void clear() {
        I.stage = null;
        Music.siege(false);
        I.over.clear();
        I.furnace = null;
        I.dusk = I.line = 0;
        I.bars = 1;
        I.woken = false;
    }
}
