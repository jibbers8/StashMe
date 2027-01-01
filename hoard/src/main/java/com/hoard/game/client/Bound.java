package com.hoard.game.client;

import com.hoard.engine.cast.Chain;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import com.hoard.game.foe.Bonds;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Lash;

/** The four chains on Kiln's back, or what is left of them: from the ring on him to the rings in the walls, and when one has given, one end of it that he drags about with him and one that hangs there. */
final class Bound {
    private static final int LINKS = 52;
    private static final float GRAIN = 8;
    private final Stage.Actor[] line = new Stage.Actor[Bonds.MANY], rest = new Stage.Actor[Bonds.MANY];
    private final Chain[] links = new Chain[Bonds.MANY], ends = new Chain[Bonds.MANY];
    /** Where the torn end of each lies, how long ago it gave, and how hard it was last pulled tight, 1 to 0. */
    private final double[][] end = new double[Bonds.MANY][];
    private final float[] gave = new float[Bonds.MANY], hum = new float[Bonds.MANY];
    private final float[] a = new float[3], b = new float[3];

    Bound() {
        for (int i = 0; i < Bonds.MANY; i++) {
            Model m = new Model("chain", (int) GRAIN), r = new Model("chain", (int) GRAIN);
            links[i] = Chain.forged(m, "l", LINKS, 0x5C4A44);
            ends[i] = Chain.forged(r, "l", 16, 0x4E4240);
            line[i] = new Stage.Actor(new Pose(m.done()));
            rest[i] = new Stage.Actor(new Pose(r.done()));
            gave[i] = -1;
        }
    }

    void tight(int i) {
        hum[i] = 1;
        double[] c = Bonds.at(i);
        Noises.at("chain.taut", c[0], c[1], c[2], 3, .8f);
        for (int k = 0; k < 14; k++) Dust.chip(c[0] + Dust.off(.4), c[1] + Dust.off(.4), c[2] + Dust.off(.4), Dust.off(3), Dust.R.nextDouble() * 2, Dust.off(3), .1, 0x4A4240, 0, 1.4);
        Feel.rattle(.12f);
    }

    void gives(Seen o, int i) {
        double[] c = Bonds.at(i);
        gave[i] = 0;
        Noises.at("chain.snap", (c[0] + o.x) / 2, c[1], (c[2] + o.z) / 2, 4, 1);
        Feel.rattle(.5f);
        Flying.burst(c[0], c[1], c[2], 30, 5, 3, .09, .16, 0x4A4240, 0x6A5E58, 0xFFB050);
        Flying.burst(o.x + (c[0] - o.x) * .4, c[1], o.z + (c[2] - o.z) * .4, 24, 7, 4, .06, .1, 0xFFD080, 0xFF9030, 0x6A5E58);
    }

    /** One of the two that hold the ring shut. */
    void pin(Seen o) {
        double[] r = o.bone("ring");
        if (r == null) return;
        Noises.at("anvil", r[0], r[1], r[2], 2, .6f);
        Noises.at("chain.rattle", r[0], r[1], r[2], 2, .9f);
        Flying.burst(r[0], r[1], r[2], 34, 6, 4, .06, .1, 0xFFD080, 0xFF9030, 0x6A5E58);
        Feel.stop(.07f);
        Feel.rattle(.3f);
    }

    /** The ring is off him, and all four go down with it where he lay. */
    void loosed(Seen o) {
        double[] r = o.bone("ring");
        if (r == null) return;
        lay = new double[]{r[0], Ways.floor(o.foe.worldObj, r[0], o.y + 1, r[2], 6) + .2, r[2], r[1]};
        Noises.at("chain.snap", r[0], r[1], r[2], 4, 1.1f);
        Flying.burst(r[0], r[1], r[2], 60, 6, 5, .09, .14, 0x4A4240, 0x6A5E58, 0xFFC060);
        Feel.rattle(.4f);
    }

    private double[] lay;

    /** They outlast him: what lay in the hall when he was gone goes on lying there. */
    private static final java.util.List<Stage.Actor> LEFT = new java.util.ArrayList<Stage.Actor>();
    private static boolean his;

    static void forget() {
        LEFT.clear();
    }

    static void left(Stage s) {
        net.minecraft.entity.Entity p = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (his || LEFT.isEmpty() || p == null) {
            his = false;
            return;
        }
        Stage.Actor one = LEFT.get(0);
        if (p.getDistanceSq(one.x, one.y, one.z) > 110 * 110) forget();
        else s.actors.addAll(LEFT);
    }

    /** Dead, he holds nothing up any more. */
    void drops(Seen o, Stage s, float dt) {
        double[] r = o.bone("ring");
        if (lay == null && r != null) lay = new double[]{r[0], Ways.floor(o.foe.worldObj, r[0], o.y + 1, r[2], 6) + .2, r[2], r[1]};
        lies(o, s, dt);
    }

    private void lies(Seen o, Stage s, float dt) {
        if (lay == null) return;
        his = true;
        LEFT.clear();
        lay[3] = Math.max(lay[1], lay[3] - dt * 9);
        for (int i = 0; i < Bonds.MANY; i++) {
            double[] c = Bonds.at(i), to = gave[i] >= 0 && end[i] != null ? end[i] : lay;
            put(a, 0, 0, 0);
            put(b, lay[0] - c[0], lay[3] - c[1], lay[2] - c[2]);
            if (to != lay) {
                // That one had gone already.
                put(a, to[0] - c[0], to[1] - c[1], to[2] - c[2]);
            }
            links[i].hang(line[i].pose.clear(), a, b, 40, (float) (lay[1] - .1 - c[1]) * GRAIN, 0, 0);
            s.actors.add(line[i].at(c[0], c[1], c[2], 180));
            line[i].pose.settle();
            LEFT.add(line[i]);
            if (to == lay) continue;
            double dx = lay[0] - c[0], dz = lay[2] - c[2];
            stump(o, s, i, c, dx, dz, Math.sqrt(dx * dx + dz * dz) + .01, o.motion);
            LEFT.add(rest[i]);
        }
    }

    private double rose = -1;

    /** Up through the smoke hole, which was made for smoke. */
    private void leaves(Seen o, float dt) {
        if (lay == null) return;
        double up = o.y - lay[1], was = rose < 0 ? up : rose;
        rose = up;
        if (up < .4) return;
        // What his wings throw down comes back off the floor.
        if (up < 16 && Dust.R.nextFloat() < dt * 40 * (1 - up / 16)) {
            double a = Dust.R.nextDouble() * 6.283, x = o.x + Math.cos(a) * 3, z = o.z + Math.sin(a) * 3, v = 7 + Dust.R.nextDouble() * 5;
            Dust.mote("smoke", x, lay[1] + .3, z, Math.cos(a) * v, .6, Math.sin(a) * v, .7, 2.2, 0x8C8078, .45, 0, -.1, 1.6, 1.6);
        }
        for (int k = 0; k < 3; k++) {
            double at = 17 + k * 7;
            if (was >= at || up < at) continue;
            for (int i = 0; i < 9; i++) {
                double a = Dust.R.nextDouble() * 6.283, x = o.x + Math.cos(a) * 7.4, y = lay[1] + at + 5, z = o.z + Math.sin(a) * 7.4;
                for (int j = 0; j < 5; j++) Dust.chip(x + Dust.off(.6), y + Dust.off(.6), z + Dust.off(.6), Dust.off(1.6), -Dust.R.nextDouble() * 2, Dust.off(1.6), .16 + .05 * k + Dust.R.nextDouble() * .34, j % 2 == 0 ? 0x4C4A50 : 0x5E5A5C, 0, 3.6);
                for (int j = 0; j < 4; j++) Dust.mote("smoke", x + Dust.off(1), y + Dust.off(1), z + Dust.off(1), Dust.off(1), -2, Dust.off(1), .8, 1.4, j == 0 ? 0x6E686A : 0xE8ECF4, .6, 0, .35, .6, 3);
            }
            Noises.at("hit.stone.heavy", o.x, lay[1] + at, o.z, 5, .55f + .12f * k);
            Feel.rattle(.4f - .1f * k);
        }
    }

    void draw(Seen o, Stage s, float dt) {
        Motion m = o.motion;
        if (Bonds.loose(m.lost)) {
            lies(o, s, dt);
            leaves(o, dt);
            return;
        }
        double[] ring = o.bone("ring");
        if (ring == null) return;
        // The one that has been off the longest is the one he knows.
        boolean lashes = m.act != null && m.act.name.equals("lash") && Lash.is(m.actTime);
        int whip = -1;
        for (int i = 0; i < Bonds.MANY; i++) if (!Bonds.holds(m.lost, i) && (whip < 0 || gave[i] > gave[whip])) whip = i;
        for (int i = 0; i < Bonds.MANY; i++) {
            double[] c = Bonds.at(i);
            hum[i] = Math.max(0, hum[i] - dt * 1.4f);
            double dx = ring[0] - c[0], dy = ring[1] - c[1], dz = ring[2] - c[2], d = Math.sqrt(dx * dx + dz * dz), floor = Ways.floor(o.foe.worldObj, (ring[0] + c[0]) / 2, c[1] - 3, (ring[2] + c[2]) / 2, 12);
            if (Bonds.holds(m.lost, i)) {
                double over = Math.max(0, c[3] + 1 - d);
                // As much of it as he does not need hangs, and what there is no more room for hangs deeper.
                float sag = (float) Math.sqrt(.375 * Math.max(1, d) * (over + .15)) * GRAIN;
                put(a, 0, 0, 0);
                put(b, dx, dy, dz);
                links[i].hang(line[i].pose.clear(), a, b, sag, (float) (floor - c[1]) * GRAIN + 1.2f, 1 + 7 * hum[i] + Math.min(3, Math.abs(m.forward)) * .6f, m.time + i);
                s.actors.add(line[i].at(c[0], c[1], c[2], 180));
                line[i].pose.settle();
                continue;
            }
            if (gave[i] < 0) gave[i] = 9;
            gave[i] += dt;
            // His end: five or six yards that go where he goes, a little later.
            if (end[i] == null) end[i] = new double[]{c[0] + dx * .45, c[1], c[2] + dz * .45, 0};
            double[] e = end[i];
            double ex = e[0] - ring[0], ez = e[2] - ring[2], far = Math.sqrt(ex * ex + ez * ez) + .01, most = 6.4;
            if (far > most) {
                double k = (far - most) / far * Math.min(1, dt * 9);
                e[0] -= ex * k;
                e[2] -= ez * k;
                e[3] += far * k;
            }
            double f = Ways.floor(o.foe.worldObj, e[0], o.y + 1, e[2], 6);
            if (i == whip && lashes) {
                whips(o, ring, e, m.actTime, dt, f);
                put(a, e[0] - ring[0], e[1] - ring[1], e[2] - ring[2]);
                put(b, 0, 0, 0);
                links[i].hang(line[i].pose.clear(), a, b, (float) (2 + 14 * (1 - Lash.out(m.actTime))), (float) (f - ring[1]) * GRAIN + 1.2f, .6f, m.time + i);
                s.actors.add(line[i].at(ring[0], ring[1], ring[2], 180));
                line[i].pose.settle();
                stump(o, s, i, c, dx, dz, d, m);
                continue;
            }
            e[1] += Math.max(-dt * 11, Math.min(dt * 11, f + .12 - e[1]));
            if (e[3] > 3.5) {
                e[3] = 0;
                Noises.at("chain.drag", e[0], e[1], e[2], 1.2f, .9f + .2f * Dust.R.nextFloat());
            }
            put(a, e[0] - ring[0], e[1] - ring[1], e[2] - ring[2]);
            put(b, 0, 0, 0);
            links[i].hang(line[i].pose.clear(), a, b, 12, (float) (f - ring[1]) * GRAIN + 1.2f, .5f, m.time + i);
            s.actors.add(line[i].at(ring[0], ring[1], ring[2], 180));
            line[i].pose.settle();
            stump(o, s, i, c, dx, dz, d, m);
        }
    }

    /** Round after his neck, and out as far as it goes. */
    private void whips(Seen o, double[] ring, double[] e, float t, float dt, double f) {
        double a = Math.toRadians(o.yaw + Lash.at(t)), out = Lash.out(t), far = 5 + (Lash.FAR - 5) * out, x = o.x - Math.sin(a) * far, z = o.z + Math.cos(a) * far, k = t < Lash.FROM ? Math.min(1, dt * 6) : 1;
        double was = e[0], wz = e[2];
        e[0] += (x - e[0]) * k;
        e[2] += (z - e[2]) * k;
        e[1] += (f + .12 + .95 * out - e[1]) * Math.min(1, dt * 14);
        if (t >= Lash.FROM && t - dt < Lash.FROM) {
            Noises.at("chain.round", o.x, o.y + 2, o.z, 3, .8f);
            Noises.at("swing.heavy", o.x, o.y + 2, o.z, 2.4f, .5f);
        }
        if (t > .25f && t - dt <= .25f) Noises.at("chain.drag", ring[0], ring[1], ring[2], 2.4f, .8f);
        int soil = Dust.ground(e[0], f, e[2]);
        double went = Math.hypot(e[0] - was, e[2] - wz);
        for (double n = went * (t < Lash.FROM ? 1.5 : 1); n > Dust.R.nextFloat(); n--) Dust.puff(e[0] + Dust.off(.4), f, e[2] + Dust.off(.4), .8, soil);
        if (t < Lash.FROM) for (double n = went * 4; n > Dust.R.nextFloat(); n--) Dust.mote("spark", e[0], f + .1, e[2], Dust.off(2), 1 + Dust.R.nextDouble(), Dust.off(2), .07, -.04, 0xFFC060, 1, 2, 9, .2, .4);
    }

    /** And the other end, swinging where it was let go of. */
    private void stump(Seen o, Stage s, int i, double[] c, double dx, double dz, double d, Motion m) {
        double g = Ways.floor(o.foe.worldObj, c[0] + dx / d, c[1] - 1, c[2] + dz / d, 12), down = Math.min(1, gave[i] / .7), sw = Math.exp(-gave[i] * .5) * Math.sin(gave[i] * 3.1) * 2.4;
        put(a, 0, 0, 0);
        put(b, dx / d * (.9 + 9 * (1 - down) + sw), Math.max(g + .1 - c[1], -8.5) * down * down, dz / d * (.9 + 9 * (1 - down) + sw));
        ends[i].hang(rest[i].pose.clear(), a, b, 3, (float) (g - c[1]) * GRAIN + 1.2f, 1, m.time);
        s.actors.add(rest[i].at(c[0], c[1], c[2], 180));
        rest[i].pose.settle();
    }

    private static void put(float[] o, double x, double y, double z) {
        o[0] = (float) x * GRAIN;
        o[1] = (float) y * GRAIN;
        o[2] = (float) z * GRAIN;
    }
}
