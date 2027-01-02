package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.foe.Shots;
import com.hoard.game.foe.Told;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Everything in the air that is not ours, what it does when it lands, the shock that runs along the ground, fire on it, and coins. */
final class Flying {
    private static final class Shot {
        Shots.Seen now;
        int at;
        Stage.Actor actor;
        double x, y, z;
        float age;
        boolean passed;
        final double[] tail = new double[8 * 3];
        int tails;
        /** Seconds since the last joint of its tail was laid: it is as long on a quick machine as on a slow one. */
        float since;
    }

    private static final class Stuck {
        Stage.Actor actor;
        float left = 9;
    }

    private static final class Ring {
        double x, y, z, far, at = 1;
    }

    private static final class Fire {
        double x, y, z, wide;
        float left, age;
    }

    private static final class Coin {
        double x, y, z, vx, vy, vz;
        float age, wait, spin, turn;
        int worth;
        Stage.Actor actor;
    }

    private static final Map<Integer, Shot> SHOTS = new HashMap<Integer, Shot>();
    private static final List<Stuck> STUCK = new ArrayList<Stuck>();
    private static final List<Ring> RINGS = new ArrayList<Ring>();
    private static final List<Fire> FIRES = new ArrayList<Fire>();
    private static final List<Coin> COINS = new ArrayList<Coin>();
    private static final Map<String, Model> MODELS = new HashMap<String, Model>();
    private static int purse, chain;
    private static float purseWait, chainWait;

    private Flying() {
    }

    static void clear() {
        SHOTS.clear();
        STUCK.clear();
        RINGS.clear();
        FIRES.clear();
        COINS.clear();
        Rising.clear();
        WATER.clear();
        purse = 0;
    }

    // ---- what they look like

    private static int pick(int seed, int... of) {
        return 0xFF000000 | of[Math.floorMod(seed * 7919 ^ seed >> 3, of.length)];
    }

    private static Model model(String kind) {
        Model m = MODELS.get(kind);
        if (m != null) return m;
        if (kind.equals("tree")) {
            MODELS.put(kind, m = com.hoard.engine.cast.wyrm.Hawthorn.uprooted());
            return m;
        }
        m = new Model(kind, 16);
        Model.Bone r = m.root("all", 0, 0, 0);
        if (kind.endsWith("arrow")) {
            final boolean gold = kind.startsWith("gold");
            Paint wood = (f, x, y, z, u, v, w, h) -> gold ? pick(z, 0xE8B848, 0xD49A30) : pick(z, 0x8A6238, 0x7A5430), iron = (f, x, y, z, u, v, w, h) -> gold ? 0xA0FFE27A : pick(x + y * 3 + z, 0x9AA2AC, 0x767E88),
                    fletch = (f, x, y, z, u, v, w, h) -> gold ? pick(z, 0xFFF0C0, 0xE8C878) : pick(z, 0xC8543A, 0xA83E2C, 0xD8C8A8);
            r.box(-.5, -.5, -7, 1, 1, 14, wood).box(-1, -1, -10, 2, 2, 3, iron).box(-.5, -.5, -11, 1, 1, 1, iron).box(-1.5, -.5, 4, 3, 1, 4, fletch).box(-.5, -1.5, 4, 1, 3, 4, fletch);
        } else if (kind.equals("gold shaft")) {
            Paint light = (f, x, y, z, u, v, w, h) -> 0xF8000000 | (z < -20 ? 0xFFF8E0 : pick(z >> 2, 0xFFE2A0, 0xFFD27A) & 0xFFFFFF);
            r.box(-.5, -.5, -40, 1, 1, 70, light).box(-1, -.5, -32, 2, 1, 50, light).box(-.5, -1, -28, 1, 2, 42, light);
        } else if (kind.equals("firepot")) {
            Paint clay = (f, x, y, z, u, v, w, h) -> y == 1 ? pick(x + z, 0xD8A070, 0xC08858) : pick(x * 3 + y + z, 0xA85A34, 0x944C2A, 0x84401F), rag = (f, x, y, z, u, v, w, h) -> 0xD0FF9A30;
            r.box(-2.5, -3, -2.5, 5, 5, 5, clay).box(-1.5, 2, -1.5, 3, 2, 3, clay).box(-1, 4, -1, 2, 2, 2, rag);
        } else if (kind.equals("knife")) {
            Paint steel = (f, x, y, z, u, v, w, h) -> f == Paint.UP || f == Paint.DOWN ? pick(z, 0xC4CCD4, 0xB0B8C0) : pick(z, 0x8A929A, 0x7A828A), hide = (f, x, y, z, u, v, w, h) -> pick(z, 0x5A3A28, 0x3E281C);
            r.box(-.5, -1, -7, 1, 2, 7, steel).box(-.5, -.5, -8, 1, 1, 1, steel).box(-.5, -1.5, 0, 1, 3, 1, steel).box(-.5, -.5, 1, 1, 1, 3, hide);
        } else if (kind.equals("lantern")) {
            Paint iron = (f, x, y, z, u, v, w, h) -> pick(x * 3 + y + z, 0x5A5450, 0x443F3C, 0x6E6762), light = (f, x, y, z, u, v, w, h) -> 0xF0000000 | pick(x + y * 3 + z, 0xFFC466, 0xFFE0A0) & 0xFFFFFF;
            r.box(-2, 2, -2, 4, 1, 4, iron).box(-1.5, 3, -1.5, 3, 1, 3, iron).box(-1.5, -2, -1.5, 3, 4, 3, light).box(-2, -3, -2, 4, 1, 4, iron);
            for (int i = 0; i < 4; i++) r.box(i % 2 == 0 ? -2 : 1, -2, i < 2 ? -2 : 1, 1, 4, 1, iron);
        } else if (kind.equals("coat")) {
            // Open, and coming at us inside first: each strip of it hangs from the one before and is blown about by itself.
            Paint in = (f, x, y, z, u, v, w, h) -> Math.floorMod(x, 7) == 3 ? pick(y, 0x4A2014, 0xCDB891, 0x4A2014, 0x5A2A1A) : pick(x * 3 + y * 5, 0x7E3A22, 0x743420, 0x8A4228, 0x7E3A22), was = (f, x, y, z, u, v, w, h) -> pick(x * 3 + y, 0x1F2F5E, 0x1A2850);
            Model.Bone a = r.bone("a", 0, 0, 0), b = a.bone("b", 0, -7, 0), c = b.bone("c", 0, -7, 0);
            a.box(-7, -7, -.5, 14, 8, 1, in).box(-5, 1, -1, 10, 2, 2, was);
            b.box(-7.5, -7, -.5, 15, 7, 1, in);
            c.box(-8, -7, -.5, 16, 7, 1, in).box(-8, -8, -.5, 5, 1, 1, in).box(1, -8, -.5, 6, 1, 1, in);
            for (int i = -1; i <= 1; i += 2) a.bone(i < 0 ? "r" : "l", i * 7, 0, 0).box(i < 0 ? -11 : 0, -4, -1, 11, 4, 2, in).box(i < 0 ? -12 : 9, -4.4, -1.4, 3, 5, 3, was);
        } else if (kind.equals("coat down") || kind.equals("cloak down")) {
            // As cloth lies that somebody has let go of: in ridges, and with a corner over itself.
            boolean hers = kind.startsWith("cloak");
            Paint in = hers ? (f, x, y, z, u, v, w, h) -> pick(x * 3 + z * 5 + y, 0x1F2F5E, 0x1A2850, 0x26386C) : (f, x, y, z, u, v, w, h) -> pick(x * 3 + z * 5 + y, 0x7E3A22, 0x6A301C, 0x8A4228), out = hers ? (f, x, y, z, u, v, w, h) -> pick(x + z, 0xE2B04A, 0xC79A45, 0xB88A3C) : (f, x, y, z, u, v, w, h) -> pick(x + z, 0x1F2F5E, 0x1A2850);
            r.bone("a", 0, .2, 0).box(-9, 0, -7, 17, 1, 13, in).box(-11, 0, -3, 4, 1, 7, in).box(5, 0, -10, 6, 1, 8, in);
            r.bone("b", 0, .8, 0).turned(0, 24, 0).box(-7, 0, -4, 13, 2, 3, in).box(-5, 0, 2, 11, 1, 2, in).box(-2, .6, -1, 9, 1, 2, in);
            r.bone("c", 2, 1.4, 1).turned(4, -38, 6).box(-6, 0, -2, 11, 1, 3, in).box(-6, 0, -3, 11, 1, 1, out).box(4, 0, -2, 3, 1, 4, out);
        } else if (kind.equals("stone") || kind.equals("boulder")) {
            Paint rock = (f, x, y, z, u, v, w, h) -> f == Paint.UP ? pick(x * 5 + z, 0xA29C98, 0x928C88) : pick(x * 3 + y * 5 + z * 7, 0x7E7876, 0x6E6866, 0x5E5858);
            if (kind.equals("boulder")) r.box(-8, -7, -7, 16, 14, 14, rock).box(-6, -9, -6, 12, 18, 11, rock).box(-7, -6, -9, 13, 11, 18, rock);
            else r.box(-2, -2, -2, 4, 4, 4, rock).box(-1, -2.5, -3, 3, 4, 5, rock);
        } else if (kind.equals("ice")) {
            Paint ice = (f, x, y, z, u, v, w, h) -> 0x60000000 | pick(x + y + z, 0xBFEFFF, 0x8FD4F4, 0xE4FAFF) & 0xFFFFFF;
            r.box(-1, -1, -6, 2, 2, 9, ice).box(-1.5, -1.5, -2, 3, 3, 4, ice).box(-.5, -.5, -8, 1, 1, 2, ice);
        } else if (kind.equals("bolt")) {
            Paint light = (f, x, y, z, u, v, w, h) -> 0xF0000000 | pick(x + y * 3 + z * 5, 0xE9D2FF, 0xB98CFF, 0xFFFFFF) & 0xFFFFFF;
            r.box(-1, -1, -4, 2, 2, 8, light).box(-3, -.5, -1, 6, 1, 2, light).box(-.5, -3, -1, 1, 6, 2, light);
        } else if (kind.equals("ooze")) {
            Paint wet = (f, x, y, z, u, v, w, h) -> pick(x * 3 + y * 5 + z * 7, 0x4E5A2A, 0x6E7C34, 0x39421F, 0x8E9C4A);
            r.box(-2.5, -2, -2.5, 5, 4, 5, wet).box(-1.5, -3, -1.5, 3, 6, 3, wet).box(-1, -1, 2, 2, 2, 3, wet);
        } else if (kind.equals("slag")) {
            Paint hot = (f, x, y, z, u, v, w, h) -> Math.floorMod(x * 5 + y * 3 + z * 7, 5) < 2 ? 0xE0FFB040 : Math.floorMod(x + y * 2 + z, 3) == 0 ? 0xC0E85018 : 0xFF3A2620;
            r.box(-4, -4, -4, 8, 8, 8, hot).box(-3, -5, -3, 6, 10, 6, hot);
        } else if (kind.equals("sunlet")) {
            Paint hot = (f, x, y, z, u, v, w, h) -> 0xF8000000 | pick(x * 3 + y * 5 + z * 7, 0xFFF6C8, 0xFFD060, 0xFFB038) & 0xFFFFFF;
            r.box(-9, -7, -7, 18, 14, 14, hot).box(-7, -9, -7, 14, 18, 14, hot).box(-7, -7, -9, 14, 14, 18, hot);
        } else if (kind.equals("coin")) {
            Paint gold = (f, x, y, z, u, v, w, h) -> 0xD0000000 | pick(x * 3 + y * 5 + z, 0xFFD65A, 0xF0B838, 0xFFE68A) & 0xFFFFFF;
            r.box(-1, -1.5, -.5, 2, 3, 1, gold).box(-1.5, -1, -.5, 3, 2, 1, gold);
        } else r.box(-1, -1, -1, 2, 2, 2, (f, x, y, z, u, v, w, h) -> 0xA0FFE0A0);
        MODELS.put(kind, m.done());
        return m;
    }

    static Stage.Actor actor(String kind) {
        return new Stage.Actor(new Pose(model(kind)).settle());
    }

    // ---- hearing about it

    static void register() {
        Wire.onClient("shot", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                String what = t.getString("what");
                double x = t.getDouble("x"), y = t.getDouble("y"), z = t.getDouble("z");
                if (what.equals("erupt")) Rising.come(t.getString("kind"), x, y, z, t.getFloat("for"), t.getFloat("far"));
                else if (what.equals("ring")) ring(x, y, z, t.getFloat("far"));
                else if (what.equals("fire")) fire(x, y, z, t.getFloat("far"), t.getFloat("for"));
                else ended(SHOTS.remove(t.getInteger("id")), what, t.getString("kind"), x, y, z, t.getFloat("vx"), t.getFloat("vy"), t.getFloat("vz"));
            }
        });
        Wire.onClient("coins", new Wire.ToClient() {
            @Override
            public void got(NBTTagCompound t) {
                spill(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getInteger("coins"));
            }
        });
    }

    private static void ring(double x, double y, double z, float far) {
        Ring r = new Ring();
        r.x = x;
        r.y = y;
        r.z = z;
        r.far = far;
        RINGS.add(r);
        Dust.stain("crack", x, y + .05, z, 3.4, 0x241A18, .85, 0, 7);
        burst(x, y, z, 26, 4, 5, .09, .12, Dust.ground(x, y, z));
    }

    private static final List<Stage.Ring> WATER = new ArrayList<Stage.Ring>();
    private static float now;

    /** A ring on the water, going outwards. */
    static void water(double x, double z, float hard) {
        if (WATER.size() > 14) WATER.remove(0);
        WATER.add(new Stage.Ring(x, z, now, hard));
    }

    private static void fire(double x, double y, double z, float wide, float seconds) {
        // A wick on a lid: it chars nothing, it is heard when one is beside it, and being told of it again only keeps it alight.
        boolean wick = wide < .5f;
        if (wick) Noises.at("burning", x, y + .1, z, .3f, 1.5f);
        for (Fire f : FIRES) if (wick && Math.abs(f.x - x) + Math.abs(f.y - y) + Math.abs(f.z - z) < .1) {
            f.left = Math.max(f.left, seconds);
            return;
        }
        Fire f = new Fire();
        f.x = x;
        f.y = y;
        f.z = z;
        f.wide = wide;
        f.left = seconds;
        FIRES.add(f);
        if (!wick) Dust.stain("scorch", x, y + .05, z, wide * 2.2, 0x140E0C, .8, 0, seconds + 5);
    }

    /** Solid crumbs thrown up and out. */
    static void burst(double x, double y, double z, int many, double out, double up, double size, double more, int... colours) {
        for (int i = 0; i < many; i++) {
            double a = Dust.R.nextDouble() * 6.283, v = out * (.3 + Dust.R.nextDouble() * .9);
            Dust.chip(x + Math.cos(a) * .3, y + .25, z + Math.sin(a) * .3, Math.cos(a) * v, up * (.4 + Dust.R.nextDouble()), Math.sin(a) * v, size + Dust.R.nextDouble() * more, pick(i, colours) & 0xFFFFFF, 0, 1.4);
        }
    }

    private static void ended(Shot s, String what, String kind, double x, double y, double z, double vx, double vy, double vz) {
        double l = Math.max(.1, Math.sqrt(vx * vx + vy * vy + vz * vz));
        if (kind.equals("gold shaft")) {
            Noises.at("shatter", x, y, z, .8f, 1.5f);
            for (int i = 0; i < 26; i++) Dust.mote(i % 3 == 0 ? "star" : "ember", x, y, z, Dust.off(5), Dust.off(5), Dust.off(5), .26, -.3, 0xFFE2A0, 1, 2.2, 1, .7, .6);
        } else if (kind.endsWith("arrow") || kind.equals("knife")) {
            if (!what.equals("land") || s == null) return;
            Stuck k = new Stuck();
            k.actor = s.actor;
            // Half its head in.
            aim(k.actor.at(x - vx / l * (kind.equals("knife") ? .25 : .45), y - vy / l * (kind.equals("knife") ? .25 : .45), z - vz / l * (kind.equals("knife") ? .25 : .45), 0), vx, vy, vz);
            STUCK.add(k);
            if (STUCK.size() > 24) STUCK.remove(0);
            Noises.at("arrow.hit", x, y, z, .7f, 1);
            burst(x - vx / l * .2, y - vy / l * .2 - .2, z - vz / l * .2, 5, 1.4, 1.6, .04, .03, Dust.ground(x, y, z));
        } else if (kind.equals("coat")) {
            Noises.at("cloth", x, y, z, 1.6f, .7f);
        } else if (kind.endsWith(" down")) {
            Noises.at("cloth", x, y, z, .8f, 1);
        } else if (kind.equals("firepot") || kind.equals("slag") || kind.equals("lantern")) {
            Noises.at("pot.break", x, y, z, 1.4f, 1);
            if (kind.equals("lantern")) {
                Noises.at("shatter", x, y, z, .8f, 1.3f);
                for (int i = 0; i < 16; i++) Dust.chip(x, y + .3, z, Dust.off(4), 2 + Dust.R.nextDouble() * 3, Dust.off(4), .03 + Dust.R.nextDouble() * .04, 0xFFE0A0, .5, 1.6);
            }
            burst(x, y, z, 10, 4, 4, .06, .05, 0x944C2A, 0xA85A34);
            for (int i = 0; i < 30; i++) {
                double a = Dust.R.nextDouble() * 6.28, v = 1 + Dust.R.nextDouble() * 5;
                Dust.mote("flame", x + Dust.off(.3), y + .2, z + Dust.off(.3), Math.cos(a) * v, 1 + Dust.R.nextDouble() * 3.5, Math.sin(a) * v, .7, -.6, i % 3 == 0 ? 0xFFD070 : 0xFF7A24, 1, 1.8, 1, .85, .6);
                if (i % 4 == 0) Dust.mote("smoke", x + Dust.off(.8), y + .5, z + Dust.off(.8), Dust.off(.6), 1.2, Dust.off(.6), .7, 1, 0x3A302E, .5, 0, -.4, .4, 1.3);
            }
        } else if (kind.equals("boulder") || kind.equals("tree")) {
            Noises.at("hit.stone.heavy", x, y, z, 1.6f, .8f);
            Dust.stain("crack", x, y + .05, z, 3, 0x241A18, .8, 0, 6);
            Dust.puff(x, y, z, 2.4, Dust.ground(x, y, z));
            if (kind.equals("tree")) burst(x, y, z, 40, 5, 6, .08, .22, 0x5C4634, 0xC8662A, 0xB88A58, 0xD88838);
            else burst(x, y, z, 36, 5, 6, .1, .22, 0x7E7876, 0x6E6866, 0xA29C98);
        } else if (kind.equals("sunlet")) {
            Noises.at("erupt", x, y, z, 1.4f, 1.1f);
            for (int i = 0; i < 50; i++) Dust.mote("flame", x, y, z, Dust.off(9), Dust.off(9), Dust.off(9), .9, -.5, i % 2 == 0 ? 0xFFE08A : 0xFF9A3C, 1, 2.2, 0, .85, .7);
        } else if (kind.equals("stone")) {
            Noises.at("hit.stone", x, y, z, .5f, 1.2f);
            burst(x, y, z, 7, 2, 2, .05, .05, 0x7E7876, 0xA29C98);
        } else if (!what.equals("gone")) {
            Noises.at(kind.equals("ice") ? "shatter" : kind.equals("ooze") ? "splash" : "snuff", x, y, z, .6f, 1.3f);
            burst(x, y - .2, z, 12, 2.4, 2.4, .05, .04, kind.equals("ice") ? 0xBFEFFF : kind.equals("ooze") ? 0x6E7C34 : kind.equals("bolt") ? 0xC9A4FF : 0xBFFFE0);
        }
    }

    private static void spill(double x, double y, double z, int coins) {
        // Few enough to draw, many enough to be a spray.
        int n = Math.min(22, Math.max(3, coins));
        for (int i = 0; i < n; i++) {
            Coin c = new Coin();
            c.worth = coins / n + (i < coins % n ? 1 : 0);
            double a = Dust.R.nextDouble() * 6.28, v = 1.2 + Dust.R.nextDouble() * 2.6;
            c.x = x;
            c.y = y;
            c.z = z;
            c.vx = Math.cos(a) * v;
            c.vy = 4 + Dust.R.nextDouble() * 3.6;
            c.vz = Math.sin(a) * v;
            c.wait = .75f + i * .035f + Dust.R.nextFloat() * .2f;
            c.spin = 400 + Dust.R.nextInt(700);
            c.turn = Dust.R.nextInt(360);
            c.actor = actor("coin");
            c.actor.scale = .85f;
            COINS.add(c);
        }
        Noises.at("coin.spill", x, y, z, .7f, 1);
        Pup.I.coins(x, y, z);
    }

    static void told(Told.News n) {
        for (Shots.Seen a : n.shots) {
            Shot s = SHOTS.get(a.id);
            if (s == null) {
                SHOTS.put(a.id, s = new Shot());
                s.actor = actor(a.kind);
                leaves(a);
                s.x = a.x - a.vx / 20;
                s.y = a.y - a.vy / 20;
                s.z = a.z - a.vz / 20;
            }
            s.now = a;
            s.at = n.tick;
        }
    }

    /** Whoever is shot at from behind hears the string first. */
    private static void leaves(Shots.Seen a) {
        if (a.kind.endsWith("arrow")) Noises.at("bow.loose", a.x, a.y, a.z, 2, .9f);
        else if (a.kind.equals("firepot") || a.kind.equals("lantern") || a.kind.equals("stone") || a.kind.equals("knife")) Noises.at("pot.throw", a.x, a.y, a.z, 1.8f, 1);
        else if (a.kind.equals("boulder")) Noises.at("swing.heavy", a.x, a.y, a.z, 2, .6f);
        else if (a.kind.equals("bolt") || a.kind.equals("ice") || a.kind.equals("candle")) Noises.at("staff.bolt", a.x, a.y, a.z, 1.8f, a.kind.equals("ice") ? 1.4f : .8f);
    }

    private static void aim(Stage.Actor a, double vx, double vy, double vz) {
        a.yaw = (float) Math.toDegrees(Math.atan2(-vx, vz));
        a.pitch = (float) -Math.toDegrees(Math.atan2(vy, Math.sqrt(vx * vx + vz * vz)));
    }

    // ---- every frame

    static void set(Stage s, float dt, double clock) {
        World w = Minecraft.getMinecraft().theWorld;
        for (Iterator<Shot> i = SHOTS.values().iterator(); i.hasNext(); ) if (!fly(s, i.next(), dt, clock)) i.remove();
        for (Iterator<Stuck> i = STUCK.iterator(); i.hasNext(); ) {
            Stuck k = i.next();
            k.left -= dt;
            if (k.left < -.8f) {
                i.remove();
                continue;
            }
            k.actor.gone = k.left > 0 ? 0 : Math.min(1, -k.left / .8f);
            s.actors.add(k.actor);
        }
        for (Iterator<Ring> i = RINGS.iterator(); i.hasNext(); ) if (!spread(w, i.next(), dt)) i.remove();
        for (Iterator<Fire> i = FIRES.iterator(); i.hasNext(); ) if (!burn(s, w, i.next(), dt)) i.remove();
        Rising.set(s, dt);
        now = s.time;
        for (Iterator<Stage.Ring> i = WATER.iterator(); i.hasNext(); ) if (s.time - i.next().began > 4) i.remove();
        s.rings.addAll(WATER);
        coins(s, w, dt);
    }

    private static boolean spread(World w, Ring r, float dt) {
        double was = r.at;
        // Catching up with where the server has it, so that it is under our feet when it is under our feet.
        r.at += Shots.RING_SPEED * dt * (r.at < 2 ? 1.6 : 1);
        int n = (int) Math.min(60, r.at * 130 * dt);
        for (int j = 0; j < n; j++) {
            double a = Dust.R.nextDouble() * 6.283, d = was + Dust.R.nextDouble() * (r.at - was), x = r.x + Math.cos(a) * d, z = r.z + Math.sin(a) * d, y = Ways.under(w, x, r.y + .6, z, 3);
            if (Math.abs(y - r.y) > 2.2) continue;
            int c = Dust.ground(x, y, z);
            if (j % 3 == 0) Dust.chip(x, y + .05, z, Math.cos(a) * 2, 3 + Dust.R.nextDouble() * 2.6, Math.sin(a) * 2, .08 + Dust.R.nextDouble() * .1, c, 0, .7);
            // On a black floor it would be soot on soot, and it has to be jumped: a little of it is always lighter than what it runs over.
            else if (j % 6 == 1) Dust.mote("smoke", x, y + .1, z, Math.cos(a) * 3, .4, Math.sin(a) * 3, .3, .6, 0xD8CDB8, .5, .5, 0, .9, .3);
            else Dust.mote("smoke", x, y + .15, z, Math.cos(a) * 3, 1 + Dust.R.nextDouble(), Math.sin(a) * 3, .4, .9, c, .55, .3, 0, .9, .45);
        }
        return r.at < r.far;
    }

    private static boolean burn(Stage s, World w, Fire f, float dt) {
        f.left -= dt;
        f.age += dt;
        if (f.left <= 0) return false;
        float much = Math.min(1, f.left) * Math.min(1, f.age * 3);
        for (float n = dt * 34 * (float) f.wide * much; n > Dust.R.nextFloat(); n--) {
            double a = Dust.R.nextDouble() * 6.283, d = Math.sqrt(Dust.R.nextDouble()) * f.wide, x = f.x + Math.cos(a) * d, z = f.z + Math.sin(a) * d;
            double at = Ways.under(w, x, f.y + .6, z, 2);
            // Past the edge there is nothing for it to burn on.
            if (at < f.y - 1.3) continue;
            Dust.mote("flame", x, at + .12, z, Dust.off(.15), .7 + Dust.R.nextDouble(), Dust.off(.15), .45, -.5, Dust.R.nextInt(3) == 0 ? 0xFFD070 : 0xFF7E28, .95, 1.5, -.8, .2, .55);
        }
        float k = much * (.85f + .15f * (float) Math.sin(f.age * 17));
        s.lamps.add(new Stage.Lamp(f.x, f.y + .6, f.z, 1.6f * k, .75f * k, .22f * k, 7));
        return true;
    }

    private static boolean fly(Stage s, Shot o, float dt, double clock) {
        o.age += dt;
        // Told nothing of it for a while: whatever ended it went by unheard.
        if (clock - o.at > 12) return false;
        Shots.Seen b = o.now;
        // A little ahead of everybody else, because it is where it is when it hits.
        double k = (clock + 1.7 - o.at) / 20, e = Math.min(1, dt * 30);
        o.x += b.vx * dt;
        o.y += b.vy * dt;
        o.z += b.vz * dt;
        o.x += (b.x + b.vx * k - o.x) * e;
        o.y += (b.y + b.vy * k - o.y) * e;
        o.z += (b.z + b.vz * k - o.z) * e;
        o.actor.at(o.x, o.y, o.z, o.actor.yaw);
        boolean dart = b.kind.endsWith("arrow") || b.kind.equals("ice") || b.kind.equals("bolt") || b.kind.equals("gold shaft");
        net.minecraft.entity.player.EntityPlayer us = Minecraft.getMinecraft().thePlayer;
        if (dart && !o.passed && us != null) {
            // Past our ear, once it has us behind it.
            double ex = us.posX - o.x, ey = us.posY + us.getEyeHeight() - o.y, ez = us.posZ - o.z;
            if (ex * b.vx + ey * b.vy + ez * b.vz < 0) {
                o.passed = true;
                if (o.age > .15f && ex * ex + ey * ey + ez * ez < 2.5 * 2.5) Noises.at("arrow.whoosh", o.x, o.y, o.z, .8f, 1);
            }
        }
        aim(o.actor, b.vx, b.vy, b.vz);
        if (b.kind.endsWith(" down")) {
            o.actor.pitch = 0;
            o.actor.yaw = b.id * 83 % 360;
        } else if (b.kind.equals("coat")) {
            // It does not tumble: it opens.
            double k2 = Math.min(1, o.age * 5), f = o.age * 17;
            o.actor.pitch = (float) (-20 + 14 * Math.sin(f * .6));
            o.actor.pose.clear().turn("a", -22 * k2 + 8 * Math.sin(f), 0, 6 * Math.sin(f * .7)).turn("b", 26 * k2 + 16 * Math.sin(f - 1), 0, 0).turn("c", 24 * k2 + 22 * Math.sin(f - 2), 0, 0)
                    .turn("l", 0, 24 + 20 * Math.sin(f - .5), 30 * k2 - 40 + 24 * Math.sin(f * .9)).turn("r", 0, -24 - 20 * Math.sin(f), 40 - 30 * k2 - 24 * Math.sin(f * .8)).settle();
        } else if (!dart) o.actor.pitch = o.age * (b.kind.equals("knife") ? -1300 : 420);
        if (b.kind.equals("sunlet")) {
            s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, 2, 1.3f, .45f, 12));
            s.motes.add(new Stage.Mote("glow", o.x, o.y, o.z, 5, 0, 1, .7f, .25f, .8f, 1.8f));
            for (float n = dt * 60; n > Dust.R.nextFloat(); n--) Dust.mote("flame", o.x + Dust.off(.6), o.y + Dust.off(.6), o.z + Dust.off(.6), Dust.off(1), Dust.off(1), Dust.off(1), .9, -.8, Dust.R.nextBoolean() ? 0xFFE08A : 0xFF9A3C, 1, 2, -.5, .3, .8);
        }
        if (!b.kind.equals("candle")) s.actors.add(o.actor);
        o.since += dt;
        if (o.tails == 0 || o.since > 1 / 64f) {
            o.since = 0;
            System.arraycopy(o.tail, 0, o.tail, 3, 7 * 3);
            o.tails = Math.min(8, o.tails + 1);
        }
        o.tail[0] = o.x;
        o.tail[1] = o.y;
        o.tail[2] = o.z;
        if (dart && o.tails > 2) {
            double[] at = new double[o.tails * 3];
            float[] wide = new float[o.tails], much = new float[o.tails];
            for (int i = 0; i < o.tails; i++) {
                int j = o.tails - 1 - i;
                System.arraycopy(o.tail, i * 3, at, j * 3, 3);
                wide[j] = .07f * (1 - i / 8f);
                much[j] = .5f * (1 - i / (float) o.tails);
            }
            boolean gold = b.kind.startsWith("gold"), ice = b.kind.equals("ice");
            s.ribbons.add(new Stage.Ribbon(at, wide, much, gold ? 1 : ice ? .7f : .95f, gold ? .8f : .92f, gold ? .35f : ice ? 1 : .85f, gold || ice ? 1.2f : .5f));
            if (gold) s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, .9f, .65f, .2f, 4));
        }
        if (b.kind.equals("arrow")) {
            // From in front there is no tail to see: a pin of light on its head, never less than a few pixels wide.
            double far = Math.sqrt((o.x - s.x) * (o.x - s.x) + (o.y - s.y) * (o.y - s.y) + (o.z - s.z) * (o.z - s.z)), v = Math.max(.1, Math.sqrt(b.vx * b.vx + b.vy * b.vy + b.vz * b.vz));
            s.motes.add(new Stage.Mote("dot", o.x + b.vx / v * .72, o.y + b.vy / v * .72, o.z + b.vz / v * .72, (float) Math.max(.07, far * .0045), 0, .95f, .9f, .8f, .75f, .55f));
        }
        if (b.kind.equals("firepot") || b.kind.equals("slag") || b.kind.equals("lantern")) {
            Dust.mote("flame", o.x, o.y + .2, o.z, Dust.off(.4), .4, Dust.off(.4), .3, -.4, 0xFF9A3C, .9, 1.6, -.5, .3, .4);
            s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, 1.2f, .6f, .2f, 5));
        } else if (b.kind.equals("bolt")) {
            s.motes.add(new Stage.Mote("glow", o.x, o.y, o.z, 1.6f, 0, .7f, .45f, 1, .8f, 1.5f));
            s.motes.add(new Stage.Mote("star", o.x, o.y, o.z, .9f, o.age * 300, .92f, .8f, 1, 1, 2.2f));
            s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, .9f, .55f, 1.5f, 6));
            if (Dust.R.nextFloat() < dt * 50) Dust.mote("spark", o.x, o.y, o.z, Dust.off(.6), Dust.off(.6), Dust.off(.6), .2, -.3, 0xC9A4FF, 1, 1.8, 0, .4, .5);
        } else if (b.kind.equals("ooze")) {
            if (Dust.R.nextFloat() < dt * 30) Dust.mote("drop", o.x, o.y, o.z, Dust.off(.5), 0, Dust.off(.5), .16, 0, 0x7C8A3C, .9, 0, 12, .1, .6);
        } else if (b.kind.equals("candle")) {
            float f = .9f + .15f * (float) Math.sin(o.age * 21);
            s.motes.add(new Stage.Mote("glow", o.x, o.y, o.z, 1.3f * f, 0, .55f, 1, .8f, .6f, 1.3f));
            s.motes.add(new Stage.Mote("flame", o.x, o.y + .1, o.z, .75f * f, 0, .8f, 1, .9f, 1, 2));
            s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, .4f, 1, .75f, 6));
            if (Dust.R.nextFloat() < dt * 40) Dust.mote("flame", o.x, o.y, o.z, Dust.off(.3), .3, Dust.off(.3), .4, -.5, 0x9CFFD8, .8, 1.4, -.3, .2, .6);
        }
        return true;
    }

    private static void coins(Stage s, World w, float dt) {
        chainWait -= dt;
        if (chainWait <= 0) chain = 0;
        for (int i = COINS.size() - 1; i >= 0; i--) {
            Coin c = COINS.get(i);
            c.age += dt;
            c.turn += c.spin * dt;
            if (c.age > c.wait) {
                // To the belt, faster and faster.
                double dx = s.x - c.x, dy = s.y - .75 - c.y, dz = s.z - c.z, l = Math.sqrt(dx * dx + dy * dy + dz * dz), v = 4 + (c.age - c.wait) * 34, e = Math.min(1, dt * 9);
                if (l < .55 || l < v * dt || c.age > c.wait + 4) {
                    purse += c.worth;
                    chain++;
                    chainWait = .5f;
                    Noises.near("ui.coin", .35f, Math.min(1.7f, .95f + chain * .035f));
                    COINS.remove(i);
                    continue;
                }
                c.vx += (dx / l * v - c.vx) * e;
                c.vy += (dy / l * v - c.vy) * e;
                c.vz += (dz / l * v - c.vz) * e;
                c.x += c.vx * dt;
                c.y += c.vy * dt;
                c.z += c.vz * dt;
            } else {
                c.vy -= 19 * dt;
                c.x += c.vx * dt;
                c.z += c.vz * dt;
                double y = c.y + c.vy * dt;
                if (Ways.solid(w, c.x, y - .08, c.z)) {
                    c.vy = c.vy < -1.2 ? -c.vy * .5 : 0;
                    c.vx *= .6;
                    c.vz *= .6;
                    c.spin *= .7f;
                } else c.y = y;
            }
            c.actor.at(c.x, c.y, c.z, c.turn);
            c.actor.pitch = c.vy == 0 ? 90 : c.turn * .4f;
            s.actors.add(c.actor);
            if (Dust.R.nextFloat() < dt * 1.6) s.motes.add(new Stage.Mote("star", c.x, c.y, c.z, .3f, 20, 1, .9f, .5f, 1, 1.6f));
        }
        purseWait -= dt;
        if (purse > 0 && purseWait <= 0) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("coins", purse);
            Wire.toServer("coins", t);
            purse = 0;
            purseWait = .12f;
        }
    }
}
