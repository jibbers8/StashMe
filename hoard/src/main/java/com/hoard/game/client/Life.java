package com.hoard.game.client;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Land;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.roam.Legs;
import com.hoard.game.client.roam.Sight;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Haunts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Everything that lives here and wants nothing from us: deer, sheep, crows, hens, cats, fish and moths. Nobody can touch them and they
 * touch nobody, so they are only ever on this side of the wire. They are there before we look, and go before we are near.
 */
final class Life implements Eyes.Prop {
    static final Life I = new Life();
    private static final Random R = new Random();
    /** How many there are at once, how near they may turn up, and how far off they are forgotten. */
    private static final int MOST = 16, NEAR = 26, FAR = 54, GONE = 74;
    private static final int STANDS = 0, WALKS = 1, LOOKS = 2, BOLTS = 3, FLIES = 4;
    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<Beast> all = new ArrayList<Beast>();
    private final Map<String, List<Places.Place>> places = new HashMap<String, List<Places.Place>>();
    private World world;
    private float last = -1, next, leap = 4;
    /** How long we have been standing still. Some take that for an invitation. */
    private float stood;
    private float low;

    private Life() {
    }

    void clear() {
        all.clear();
        last = -1;
    }

    // ---- who lives where

    /** For a part of the country: a kind, how many at least and at most, and how often it is that one. A fifth number: only once the spring is back. */
    private static final Object[][] WHERE = {
            {"vale", "sheep", 3, 5, 5}, {"vale", "crow", 2, 4, 3}, {"vale", "deer", 2, 3, 1}, {"vale", "hare", 1, 2, 2}, {"vale", "fox", 1, 1, 1},
            {"highwick", "chicken", 2, 4, 4}, {"highwick", "crow", 1, 3, 2}, {"highwick", "cat", 1, 1, 3}, {"highwick", "swallow", 3, 4, 2},
            {"underwick", "chicken", 3, 5, 5}, {"underwick", "cat", 1, 1, 3}, {"underwick", "crow", 1, 2, 1},
            {"mirrormere", "sheep", 2, 4, 2}, {"mirrormere", "crow", 2, 3, 2}, {"mirrormere", "deer", 1, 2, 1},
            {"mirrormere", "duck", 5, 6, 4}, {"mirrormere", "heron", 1, 1, 3}, {"mirrormere", "goose", 2, 3, 2}, {"mirrormere", "dragonflies", 1, 1, 2},
            {"rustwood", "deer", 2, 4, 5}, {"rustwood", "stag", 1, 1, 2}, {"rustwood", "crow", 1, 3, 2}, {"rustwood", "owl", 1, 1, 3}, {"rustwood", "fox", 1, 1, 2},
            {"sorrow", "crow", 1, 3, 1}, {"sorrow", "owl", 1, 1, 1}, {"sallows", "crow", 2, 5, 1}, {"sallows", "heron", 1, 1, 1}, {"sallows", "frog", 2, 4, 3}, {"sallows", "dragonflies", 1, 1, 2}, {"cold", "stag", 1, 1, 1}, {"cold", "crow", 1, 2, 2},
            {"cold", "hare", 1, 2, 2}, {"cold", "fox", 1, 1, 1},
            {"westering", "sheep", 3, 5, 3}, {"westering", "crow", 2, 4, 2}, {"westering", "gull", 3, 5, 4}, {"downs", "deer", 2, 4, 3}, {"downs", "stag", 1, 1, 1}, {"downs", "crow", 2, 4, 2}, {"downs", "hare", 2, 3, 4},
            {"rustwood", "swallow", 4, 6, 4, 1}, {"rustwood", "hare", 2, 4, 4, 1}, {"rustwood", "deer", 3, 5, 3, 1}, {"sorrow", "swallow", 3, 5, 4, 1}, {"sorrow", "deer", 2, 4, 3, 1}, {"vale", "swallow", 3, 5, 3, 1},
    };

    /** Every kind of beast there may be. */
    static java.util.Set<String> kinds() {
        java.util.Set<String> all = new java.util.TreeSet<String>(java.util.Arrays.asList("moths", "duckling", "fish"));
        for (Object[] o : WHERE) all.add((String) o[1]);
        return all;
    }

    private List<Places.Place> like(String name) {
        List<Places.Place> l = places.get(name);
        if (l == null) places.put(name, l = Hoard.places().like(name));
        return l;
    }

    /** The smallest named part of the country round here, or null. */
    private String region(double x, double z) {
        Places.Place best = null;
        for (Places.Place p : like("region ")) if ((p.x - x) * (p.x - x) + (p.z - z) * (p.z - z) < p.size * p.size && (best == null || p.size < best.size)) best = p;
        return best == null ? null : best.name.substring(7);
    }

    /** Whether this row is for there, and for now. */
    private static boolean lives(Object[] o, String region, Stage s) {
        return o[0].equals(region) && (o.length < 6 || s.spring > .9f);
    }

    private void more(World w, EntityPlayerSP p, Stage s) {
        for (Places.Place f : like("fire")) if (Math.abs(f.x - p.posX) < 40 && Math.abs(f.z - p.posZ) < 40 && Math.abs(f.y - p.posY) < 14 && none("moths", f.x, f.z, 3)) {
            Beast m = new Beast("moths", null, f.x, f.y + .9, f.z);
            all.add(m);
        }
        if (all.size() >= MOST) return;
        double a = R.nextDouble() * Math.PI * 2, far = NEAR + R.nextDouble() * (FAR - NEAR), x = p.posX + Math.cos(a) * far, z = p.posZ + Math.sin(a) * far;
        // Where nobody is looking, or so far off that it makes no odds.
        double ahead = Math.cos(Math.toRadians(s.yaw)) * (z - p.posZ) - Math.sin(Math.toRadians(s.yaw)) * (x - p.posX);
        if (far < 44 && ahead > far * .45) return;
        String region = region(x, z);
        if (region == null) return;
        int sum = 0;
        for (Object[] o : WHERE) if (lives(o, region, s)) sum += (Integer) o[4];
        if (sum == 0) return;
        int pick = R.nextInt(sum);
        Object[] what = null;
        for (Object[] o : WHERE) if (what == null && lives(o, region, s) && (pick -= (Integer) o[4]) < 0) what = o;
        String kind = (String) what[1];
        // They keep away from their own kind's other families, from hearths unless they live there, and from anywhere with goblins in it.
        if (!none(kind, x, z, kind.equals("cat") ? 60 : 34)) return;
        if (!Roles.has(kind)) return;
        boolean tame = kind.equals("cat") || kind.equals("chicken") || kind.equals("swallow") && what.length < 6;
        boolean home = false;
        for (Places.Place h : like("hearth")) if (Math.hypot(h.x - x, h.z - z) < 26) home = true;
        if (home != tame) return;
        if (kind.equals("gull") && Air.shore(x, z) > 40) return;
        for (Haunts.Camp c : Haunts.all()) if (c.x > 1 && Math.hypot(c.x - x, c.z - z) < 24 && !c.name.startsWith("wild")) return;
        Flock flock = new Flock();
        int many = (Integer) what[2] + R.nextInt((Integer) what[3] - (Integer) what[2] + 1);
        for (int i = 0; i < many; i++) {
            double bx = x + (i == 0 ? 0 : R.nextGaussian() * 3.2), bz = z + (i == 0 ? 0 : R.nextGaussian() * 3.2);
            double by;
            // In the wood they are over the trees.
            if (kind.equals("swallow")) by = p.posY + (tame ? 11 : 20);
            else if (kind.equals("gull")) by = over(x, z) + 9 + R.nextInt(6);
            else if (kind.equals("owl")) by = Sight.bough(bx, Haunts.ground(Hoard.land(), (int) bx, (int) bz), bz);
            else if (kind.equals("duck") || kind.equals("dragonflies") || kind.equals("heron")) by = water(w, bx, p.posY, bz, kind.equals("heron"));
            else {
                int feet = feet(w, bx, tame ? p.posY : Double.NaN, bz, kind);
                by = feet == Ways.NO ? Double.NaN : feet / 8.0;
            }
            if (Double.isNaN(by)) continue;
            // One mother, and behind her as many as there are, and one that is late.
            Beast b = new Beast(i > 0 && kind.equals("duck") ? "duckling" : kind, flock, bx, by, bz);
            b.number = i;
            if (i > 0 && !all.isEmpty()) b.before = all.get(all.size() - 1).flock == flock ? all.get(all.size() - 1) : null;
            flock.x = x;
            flock.z = z;
            all.add(b);
        }
    }

    /** Where feet could be in this column: on the ground itself, or near this height if that is a number. */
    private static int feet(World w, double x, double near, double z, String kind) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        if (cx < 2 || cz < 2 || cx > Land.SIZE - 3 || cz > Land.SIZE - 3) return Ways.NO;
        double at = Double.isNaN(near) ? Haunts.ground(Hoard.land(), cx, cz) : near;
        int s = Ways.stand(w, cx, cz, (int) (at * 8), Double.isNaN(near) ? 1 : 6, Double.isNaN(near) ? 2 : 9, 0, kind.equals("deer") || kind.equals("stag") ? 2 : 1);
        if (s == Ways.NO || Ways.water(cx, (s >> 3), cz) || Ways.water(cx, (s >> 3) - 1, cz)) return Ways.NO;
        return s;
    }

    /** The highest thing under the rounds a gull makes, and never less than the sea. */
    private static double over(double x, double z) {
        double top = Land.SEA + 2;
        for (int i = 0; i < 17; i++) {
            double a = i * .7854, far = i == 0 ? 0 : i < 9 ? 12 : 26;
            int cx = (int) (x + Math.cos(a) * far), cz = (int) (z + Math.sin(a) * far);
            if (cx > 1 && cz > 1 && cx < Land.SIZE - 2 && cz < Land.SIZE - 2) top = Math.max(top, Haunts.ground(Hoard.land(), cx, cz));
        }
        return top;
    }

    /** The top of the water here, or for whoever wades the bottom of it, or NaN. */
    private static double water(World w, double x, double near, double z, boolean wades) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        if (cx < 3 || cz < 3 || cx > Land.SIZE - 4 || cz > Land.SIZE - 4) return Double.NaN;
        for (int y = (int) near + 12; y > near - 24 && y > 1; y--) {
            if (!Ways.water(cx, y, cz)) continue;
            boolean deep = Ways.water(cx, y - 1, cz);
            if (wades) return deep ? Double.NaN : y;
            return deep && Ways.water(cx + 2, y, cz) && Ways.water(cx - 2, y, cz) && Ways.water(cx, y, cz + 2) && Ways.water(cx, y, cz - 2) ? y + .87 : Double.NaN;
        }
        return Double.NaN;
    }

    /** Something goes over that is not to be looked at. For so long everything lies as flat as it can. */
    static void hide(float seconds) {
        I.low = seconds;
    }

    /** Where the nearest one of a kind is, east and south, or null if there is none within so many blocks. */
    static double[] near(String kind, double x, double y, double z, double within) {
        double[] at = null;
        for (Beast b : I.all) {
            double d = Math.hypot(b.x - x, b.z - z);
            if (!b.kind.equals(kind) || d > within || Math.abs(b.y - y) > 2) continue;
            within = d;
            at = new double[]{b.x, b.z};
        }
        return at;
    }

    private boolean none(String kind, double x, double z, double within) {
        for (Beast b : all) if (b.kind.equals(kind) && Math.abs(b.x - x) < within && Math.abs(b.z - z) < within) return false;
        return true;
    }

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || Hoard.land() == null) return;
        if (mc.theWorld != world) {
            world = mc.theWorld;
            clear();
        }
        float dt = last < 0 ? 0 : Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        if ((next -= dt) < 0) {
            next = .7f;
            more(world, p, s);
        }
        if ((leap -= dt) < 0) {
            leap = 3 + R.nextFloat() * 7;
            fish(p);
        }
        low = Math.max(0, low - dt);
        stood = Math.abs(p.motionX) + Math.abs(p.motionZ) < .02 ? stood + dt : 0;
        for (Iterator<Beast> i = all.iterator(); i.hasNext(); ) if (!i.next().live(s, p, dt)) i.remove();
    }

    /** One comes out of the water somewhere in front of us, and is gone again. */
    private void fish(EntityPlayerSP p) {
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(p.rotationYaw + (R.nextDouble() - .5) * 110), far = 7 + R.nextDouble() * 20;
            int x = (int) Math.floor(p.posX - Math.sin(a) * far), z = (int) Math.floor(p.posZ + Math.cos(a) * far);
            if (x < 3 || z < 3 || x > Land.SIZE - 4 || z > Land.SIZE - 4) continue;
            for (int y = (int) p.posY + 3; y > p.posY - 9; y--) {
                if (!Ways.water(x, y, z)) continue;
                boolean deep = Ways.water(x, y - 1, z);
                for (int k = 0; k < 4 && deep; k++) deep = Ways.water(x + (k - 1) % 2 * 2, y, z + (k - 2) % 2 * 2) && !Ways.water(x, y + 1, z);
                if (!deep) break;
                Beast f = new Beast("fish", null, x + .5, y + .86, z + .5);
                f.act("leap");
                f.ring();
                all.add(f);
                return;
            }
        }
    }

    /** Those that came together know what the others know. */
    private static final class Flock {
        double x, z;
        float fright;
        double fromX, fromZ;
        /** Whether we have noticed them, and when to look again whether we have. */
        boolean met;
        float look = 1;
    }

    private final class Beast {
        final String kind;
        final Flock flock;
        final Role role;
        final Pose pose;
        final Motion m = new Motion();
        final Stage.Actor actor;
        final double homeX, homeY, homeZ;
        double x, y, z, toX, toZ, rise;
        /** What it does, for how much longer; how fast it goes; and when it will next say something. */
        int does = STANDS;
        float left, speed, yaw, turn, says, born;
        final boolean bird, shy, wet, still;
        /** Which of its family it is, and the one it goes after. */
        int number;
        Beast before;
        /** On whose back it is sitting. */
        Beast rides;
        private float habit = 4 + R.nextFloat() * 6;
        private boolean bold;
        /** How long until the heron's bill is in the water. */
        private float splash;
        private final Legs legs = new Legs();

        Beast(String kind, Flock flock, double x, double y, double z) {
            this.kind = kind;
            this.flock = flock;
            role = Roles.of(kind);
            pose = new Pose(role.model());
            actor = new Stage.Actor(pose);
            homeX = this.x = x;
            homeY = this.y = y;
            homeZ = this.z = z;
            yaw = R.nextFloat() * 360;
            m.seed = R.nextInt(9999);
            m.time = R.nextFloat() * 20;
            m.mood = Motion.EAT;
            m.moodIn = 1;
            left = R.nextFloat() * 6;
            says = 3 + R.nextFloat() * 30;
            bird = kind.equals("crow");
            shy = kind.equals("deer") || kind.equals("stag") || kind.equals("hare") || kind.equals("fox") || kind.equals("heron") || kind.equals("frog") || bird;
            wet = kind.startsWith("duck");
            still = kind.equals("heron") || kind.equals("owl") || kind.equals("dragonflies");
            if (still) m.mood = Motion.STAND;
            actor.gone = 1;
        }

        void act(String name) {
            for (Act a : role.acts()) if (a.name.equals(name)) {
                m.act = a;
                m.actTime = 0;
            }
        }

        void ring() {
            Noises.at("life.splash", x, y, z, .7f, .9f + R.nextFloat() * .3f);
            for (int i = 0; i < 9; i++) Dust.chip(x + Dust.off(.2), y, z + Dust.off(.2), Dust.off(1.4), 1.2 + R.nextDouble() * 1.6, Dust.off(1.4), .05, 0xD8E8EC, .15, .6);
            Fx.mark("ring", x, y + .04, z, .3, 2, 0, 0xCFE0E6, .5, .3, .9);
            Fx.mark("ring", x, y + .04, z, .1, 1.1, 0, 0xCFE0E6, .4, .3, 1.3);
        }

        /** How near we can come before it goes. Creeping up on it helps. */
        double nerve(EntityPlayerSP p) {
            double n = kind.equals("stag") ? 17 : kind.equals("deer") ? 14 : bird ? 7 : kind.equals("sheep") ? 3.2 : kind.equals("hare") ? 3.6 : kind.equals("fox") ? 8 : kind.equals("heron") ? 10 : kind.equals("frog") ? 2.6 : kind.equals("goose") ? 0 : wet ? 5 : kind.equals("chicken") ? 2.4 : 1.3;
            return p.isSneaking() ? n * .45 : Fight.I.sprinting() ? n * 1.35 : n;
        }

        /** Where somebody is that it does not like, into flock.from, and whether it is that near. */
        boolean feared(EntityPlayerSP p, double near) {
            if (Math.abs(p.posY - y) < 8 && Math.hypot(p.posX - x, p.posZ - z) < near * (Fight.I.move != null ? 1.6 : 1)) {
                flock.fromX = p.posX;
                flock.fromZ = p.posZ;
                return true;
            }
            if (Pup.dread(x, y, z) < near) {
                flock.fromX = Pup.I.x;
                flock.fromZ = Pup.I.z;
                return true;
            }
            for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityFoe && Math.abs(((EntityFoe) o).posX - x) + Math.abs(((EntityFoe) o).posZ - z) < 8 + ((EntityFoe) o).width) {
                flock.fromX = ((EntityFoe) o).posX;
                flock.fromZ = ((EntityFoe) o).posZ;
                return true;
            }
            return false;
        }

        void bolt() {
            if (does == BOLTS || does == FLIES) return;
            double a = Math.atan2(z - flock.fromZ, x - flock.fromX) + (R.nextDouble() - .5) * .9;
            does = bird || kind.equals("heron") ? FLIES : BOLTS;
            // Whatever it was at, it lets go of: nobody flees lying flat.
            if (m.act != null) {
                m.was = m.act;
                m.wasTime = m.actTime;
                m.wasLeft = 1;
                m.act = null;
            }
            rides = null;
            boolean far = shy;
            left = bird ? 9 : far ? 5 + R.nextFloat() * 3 : 1.2f + R.nextFloat();
            toX = x + Math.cos(a) * (far ? 60 : 16);
            toZ = z + Math.sin(a) * (far ? 60 : 16);
            says = .1f;
            rise = 0;
        }

        /** False once it can be forgotten. */
        boolean live(Stage s, EntityPlayerSP p, float dt) {
            m.time += dt;
            born += dt;
            double dx = x - p.posX, dz = z - p.posZ, far = Math.sqrt(dx * dx + dz * dz);
            if (far > GONE) return false;
            if (m.act != null && (m.actTime += dt) > m.act.end) {
                m.act = null;
                if (kind.equals("fish")) {
                    ring();
                    return false;
                }
            }
            if (m.was != null && (m.wasLeft -= dt * 5) <= 0) {
                m.was = null;
                m.wasLeft = 0;
            }
            if (kind.equals("fish")) {
                float t = m.actTime / 1.05f;
                actor.gone = 0;
                m.grounded = false;
                show(s, x - Math.sin(Math.toRadians(yaw)) * 1.5 * t, y + 1.35 * 4 * t * (1 - t), z + Math.cos(Math.toRadians(yaw)) * 1.5 * t);
                return true;
            }
            actor.gone = Math.max(0, 1 - born * 1.5f);
            if (far > 58) actor.gone = Math.max(actor.gone, (float) Math.min(1, (far - 58) / 12));
            if (kind.equals("moths")) {
                if (far < 30) show(s, x, y, z);
                return true;
            }
            if (!flock.met && far < 44 && (flock.look -= dt) < 0) {
                flock.look = .4f;
                flock.met = com.hoard.game.client.roam.Hand.met(s, kind, x, y, z);
            }
            if (kind.equals("swallow") || kind.equals("gull")) return swoop(s, far, dt);
            if (low > 0 && does != FLIES) {
                // Not now.
                m.mood = Motion.FLAT;
                m.moodIn = Math.min(1, m.moodIn + dt * 4);
                m.forward = speed = 0;
                m.act = null;
                left = R.nextFloat() * 4;
                show(s, x, y, z);
                return true;
            }
            if (m.mood == Motion.FLAT) {
                m.moodIn -= dt * .8f;
                if (m.moodIn > 0) {
                    show(s, x, y, z);
                    return true;
                }
                m.mood = still ? Motion.STAND : Motion.EAT;
            }
            think(p, far, dt);
            habit(p, far, dt);
            if (does == FLIES) {
                actor.gone = Math.max(actor.gone, (float) Math.min(1, (y - homeY - 26) / 8));
                if (y > homeY + 34) return false;
            } else if (does == BOLTS && shy && far > 46 && (far > 70 || !Sight.seen(s, x, y + .8, z))) return false;
            step(dt);
            show(s, x, y, z);
            return true;
        }

        /** Round and round over the roofs, high and low, and never the same way twice. */
        private boolean swoop(Stage s, double far, float dt) {
            boolean gull = kind.equals("gull");
            // A gull goes wide and slowly, and where it meets the wind it all but stands in the air.
            double t = gull ? m.time * .2 + .85 * Math.sin(m.time * .2) + number * 1.3 : m.time * .62 + number * 1.7, rx = gull ? 20 + 5 * Math.sin(m.time * .07 + number * 2) : 13 + 4 * Math.sin(m.time * .13 + number), nx = homeX + Math.cos(t) * rx, nz = homeZ + Math.sin(t * 1.21) * rx, ny = homeY + 3.4 * Math.sin(t * .83 + number * 2);
            double dx = nx - x, dz = nz - z;
            float from = yaw;
            if (dx * dx + dz * dz > 1e-6) yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            m.grounded = false;
            m.forward = dt > 0 ? (float) (Math.hypot(dx, dz) / dt) : 0;
            m.up = dt > 0 ? (float) ((ny - y) / dt) : 0;
            m.turning = dt > 0 ? MathHelper.wrapAngleTo180_float(yaw - from) / dt : 0;
            actor.roll = MathHelper.clamp_float(m.turning * .25f, -50, 50);
            x = nx;
            y = ny;
            z = nz;
            if ((says -= dt) < 0) {
                says = 5 + R.nextFloat() * 14;
                // What gulls have to say is in the air of the whole coast.
                act(gull ? "cry" : R.nextBoolean() ? "roll" : "chatter");
                if (!gull) Noises.at("life.swallow", x, y, z, .7f, 1);
            }
            show(s, x, y, z);
            return true;
        }

        /** The one thing each of them does that is nobody's business but its own. */
        private void habit(EntityPlayerSP p, double far, float dt) {
            if (does == BOLTS || does == FLIES) return;
            float to = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(x - p.posX, p.posZ - z)) - yaw);
            boolean due = (habit -= dt) < 0;
            if (kind.equals("sheep")) {
                // Stand still for a while and they all look at you, one after another, chewing.
                if (stood > 3 + number * .7f && far < 13 && does == STANDS) m.lookYaw += (MathHelper.clamp_float(to, -80, 80) - m.lookYaw) * Math.min(1, dt * 10);
            } else if (kind.equals("crow")) {
                // The best view in the field is from a sheep.
                if (rides == null && due) {
                    habit = 6;
                    for (Beast b : all) if (b.kind.equals("sheep") && b.does == STANDS && Math.hypot(b.x - x, b.z - z) < 7 && free(b)) rides = b;
                }
                if (rides != null) {
                    if (rides.does == BOLTS || !all.contains(rides)) {
                        flock.fright = 1;
                        rides = null;
                        return;
                    }
                    double k = Math.min(1, dt * 3), a = Math.toRadians(rides.yaw);
                    x += (rides.x + Math.sin(a) * .15 - x) * k;
                    z += (rides.z - Math.cos(a) * .15 - z) * k;
                    y += (rides.y + 1.02 - y) * k;
                    yaw = rides.yaw + 20;
                    does = STANDS;
                    left = 3;
                    m.mood = Motion.STAND;
                }
            } else if (kind.equals("chicken")) {
                // Anybody who stands still that long must have corn.
                if (stood > 5 && far > 2.6 && far < 9 && due) {
                    habit = 1;
                    does = WALKS;
                    left = 5;
                    toX = p.posX;
                    toZ = p.posZ;
                }
            } else if (kind.equals("cat")) {
                // It comes with us for a while, by pure chance, and washes whenever we look round.
                if (due && far > 4 && far < 14 && stood == 0) {
                    habit = .8f;
                    does = WALKS;
                    left = 3;
                    toX = p.posX;
                    toZ = p.posZ;
                } else if (does == WALKS && stood > .3f && far < 9) {
                    does = STANDS;
                    left = 6;
                    m.mood = Motion.SIT;
                    act("wash");
                    habit = 5;
                }
            } else if (kind.equals("fox")) {
                // Curious, and does not want it known.
                if (far > 11 && far < 28 && due) {
                    habit = 1.2f;
                    double ahead = Math.cos(Math.toRadians(p.rotationYaw)) * (z - p.posZ) - Math.sin(Math.toRadians(p.rotationYaw)) * (x - p.posX);
                    if (ahead > far * .8) {
                        does = STANDS;
                        left = 5;
                        m.mood = Motion.SIT;
                        act("sniff");
                    } else {
                        does = WALKS;
                        left = 4;
                        toX = p.posX + (x - p.posX) / far * 10;
                        toZ = p.posZ + (z - p.posZ) / far * 10;
                    }
                }
            } else if (kind.equals("hare")) {
                if (does == LOOKS && m.act == null) act("freeze");
                else if (due) {
                    habit = 7 + R.nextFloat() * 6;
                    act("wash");
                }
            } else if (kind.equals("heron")) {
                m.lookYaw += (0 - m.lookYaw) * Math.min(1, dt);
                if (splash > 0 && (splash -= dt) <= 0 && m.act != null && m.act.name.equals("stab")) Noises.at("life.splash", x, y + .5, z, .5f, 1.2f);
                if (due) {
                    // Half a minute of nothing, and then very quickly a fish.
                    habit = 18 + R.nextFloat() * 14;
                    act("stab");
                    splash = 1.75f;
                }
            } else if (kind.equals("owl")) {
                // It keeps looking at us, however far round that is.
                m.lookYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to - m.lookYaw), -90 * dt, 90 * dt);
                m.lookPitch = (float) Math.toDegrees(Math.atan2(y - p.posY - 1, Math.max(1, far)));
                if (due) {
                    habit = 12 + R.nextFloat() * 20;
                    act(stood > 2 && far < 16 ? "tilt" : "hoot");
                    if (stood <= 2) Noises.at("life.owl", x, y, z, 1, 1);
                }
            } else if (kind.equals("goose")) {
                // It is not afraid of us. It would like that to be understood.
                if (far < 7 && far > 1.6) {
                    does = WALKS;
                    left = 1;
                    toX = p.posX;
                    toZ = p.posZ;
                    if (due) {
                        habit = 3;
                        act("hiss");
                        Noises.at("life.geese", x, y + 1, z, .5f, 1.3f);
                    }
                    bold = true;
                } else if (bold && far > 9) {
                    // That told him.
                    bold = false;
                    act("honk");
                    Noises.at("life.geese", x, y + 1, z, .9f, 1);
                }
            } else if (kind.equals("duckling")) {
                if (before != null) {
                    double lag = number > 3 ? 1.5 : .75, d = Math.hypot(before.x - x, before.z - z);
                    does = d > lag ? WALKS : STANDS;
                    left = 1;
                    toX = before.x;
                    toZ = before.z;
                    if (due && number > 3) {
                        habit = 9 + R.nextFloat() * 8;
                        act("peep");
                        Noises.at("life.ducklings", x, y, z, .7f, 1.1f);
                    }
                }
            } else if (kind.equals("duck")) {
                if (due) {
                    habit = 8 + R.nextFloat() * 10;
                    boolean says = R.nextInt(3) == 0;
                    act(says ? "quack" : "dabble");
                    if (says) Noises.at("life.duck", x, y, z, .8f, 1);
                }
            } else if (kind.equals("frog") && due) {
                habit = 5 + R.nextFloat() * 9;
                act(R.nextInt(4) == 0 ? "tongue" : "croak");
                Noises.at("life.frog", x, y, z, .7f, .9f + number * .08f);
            }
        }

        private boolean free(Beast sheep) {
            for (Beast b : all) if (b.rides == sheep) return false;
            return true;
        }

        private void think(EntityPlayerSP p, double far, float dt) {
            left -= dt;
            if (flock.fright > 0) flock.fright -= dt / 4;
            double nerve = nerve(p);
            if (does != BOLTS && does != FLIES) {
                if (feared(p, nerve)) flock.fright = 1;
                if (flock.fright > .1f && R.nextFloat() < dt * 9) {
                    bolt();
                    return;
                }
                // It has seen us. It has not made up its mind.
                if (shy && does != LOOKS && far < nerve * 1.7 && R.nextFloat() < dt * 2) {
                    does = LOOKS;
                    left = 2 + R.nextFloat() * 3;
                    if (!bird) act("start");
                }
            }
            if ((says -= dt) < 0) {
                says = 9 + R.nextFloat() * 40;
                if (kind.equals("sheep")) {
                    act("bleat");
                    Noises.at("life.bleat", x, y + 1, z, 1, .85f + (m.seed % 7) * .06f);
                } else if (bird) {
                    if (does != FLIES) act("caw");
                    Noises.at("life.caw", x, y + .5, z, 1.4f, .9f + (m.seed % 5) * .05f);
                } else if (kind.equals("chicken")) {
                    if (does == BOLTS) act("flap");
                    Noises.at("life.cluck", x, y + .4, z, .8f, .9f + (m.seed % 5) * .06f);
                } else if (kind.equals("cat")) {
                    if (does != BOLTS) act(far < 2.4 ? "arch" : "wash");
                    if (far < 6) Noises.at("life.mew", x, y + .3, z, .6f, 1);
                }
            }
            if (left > 0 || rides != null) return;
            if (still) {
                does = STANDS;
                left = 9;
            } else if (does == STANDS || does == LOOKS) {
                does = WALKS;
                double a = R.nextDouble() * Math.PI * 2, r = 2 + R.nextDouble() * 5;
                toX = (x + flock.x) / 2 + Math.cos(a) * r;
                toZ = (z + flock.z) / 2 + Math.sin(a) * r;
                left = 8;
            } else {
                does = STANDS;
                left = 4 + R.nextFloat() * 9;
                m.mood = kind.equals("cat") ? R.nextInt(3) == 0 ? Motion.SLEEP : Motion.SIT : kind.equals("fox") ? Motion.SIT : wet ? Motion.STAND : Motion.EAT;
            }
        }

        private void step(float dt) {
            boolean run = does == BOLTS, fly = does == FLIES;
            float want = run ? wet ? 2.4f : kind.equals("frog") ? 3 : kind.equals("sheep") ? 4.2f : kind.equals("chicken") ? 3 : kind.equals("cat") ? 5 : 7 : fly ? 7 : does == WALKS ? kind.equals("fox") ? 1.9f : kind.equals("goose") ? 1.3f : kind.equals("duckling") ? 1 : kind.equals("chicken") || bird || wet ? .5f : kind.equals("cat") ? 1.1f : .8f : 0;
            double wx = toX - x, wz = toZ - z;
            if (does == WALKS && wx * wx + wz * wz < .3) left = 0;
            float from = yaw;
            if (!fly && !wet && !still && rides == null) {
                walk(want, wx, wz, run, dt);
                feel(from, run, false, dt);
                return;
            }
            if (want > 0) {
                float to = (float) Math.toDegrees(Math.atan2(-wx, wz)), most = (run || fly ? 420 : 110) * dt;
                yaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to - yaw), -most, most);
            }
            speed += (want - speed) * Math.min(1, dt * (run ? 7 : 4));
            if (speed < .02f) speed = 0;
            double r = Math.toRadians(yaw), nx = x - Math.sin(r) * speed * dt, nz = z + Math.cos(r) * speed * dt;
            m.up = 0;
            if (fly) {
                rise = Math.min(4.4, rise + dt * 9);
                x = nx;
                z = nz;
                y += rise * dt;
                m.up = (float) rise;
            } else if (wet) {
                if (speed > 0 && Ways.water((int) Math.floor(nx), (int) Math.floor(y), (int) Math.floor(nz))) {
                    x = nx;
                    z = nz;
                } else if (speed > 0) {
                    toX = homeX;
                    toZ = homeZ;
                }
                m.swimming = true;
            }
            m.forward = speed;
            m.walked += speed * dt;
            feel(from, run, fly, dt);
        }

        /** Over the ground. Whoever runs away goes round what is in the way; whoever strolls and meets something lets it be. */
        private void walk(float want, double wx, double wz, boolean run, float dt) {
            legs.x = x;
            legs.y = y;
            legs.z = z;
            legs.yaw = yaw;
            legs.speed = speed;
            legs.high = kind.equals("deer") || kind.equals("stag") ? 2 : 1;
            legs.up = run && (legs.high == 2 || kind.equals("hare") || kind.equals("fox") || kind.equals("cat")) ? 2 : 1;
            legs.nimble = run ? 250 : 130;
            legs.go(world, want > 0 ? (float) Math.toDegrees(Math.atan2(-wx, wz)) : yaw, want, want > 0, dt);
            if (!run && legs.stuck > .3f) left = 0;
            else if (run && legs.stuck > .7f) {
                // With its nose to a rock it does not run on the spot: it breaks away to one side.
                double on = Math.atan2(wz, wx) + (R.nextBoolean() ? 1.9 : -1.9), away = Math.hypot(wx, wz);
                toX = x + Math.cos(on) * away;
                toZ = z + Math.sin(on) * away;
                legs.stuck = 0;
            }
            x = legs.x;
            y = legs.y;
            z = legs.z;
            yaw = legs.yaw;
            speed = legs.speed;
            actor.pitch = legs.pitch;
            m.up = 0;
            m.forward = legs.made;
            m.walked += legs.made * dt;
        }

        private void feel(float from, boolean run, boolean fly, float dt) {
            m.grounded = !fly;
            if (fly || rides != null) actor.pitch = 0;
            m.turning = dt > 0 ? MathHelper.wrapAngleTo180_float(yaw - from) / dt : 0;
            m.alert += ((does == LOOKS || run ? 1 : 0) - m.alert) * Math.min(1, dt * 6);
            m.moodIn += ((does == STANDS && speed == 0 && m.act == null ? 1 : 0) - m.moodIn) * Math.min(1, dt * 3);
            // Whoever is worried looks at what worries it.
            if (kind.equals("owl") || kind.equals("sheep") && stood > 3) return;
            float look = does == LOOKS ? MathHelper.clamp_float(MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(x - mc.thePlayer.posX, mc.thePlayer.posZ - z)) - yaw), -80, 80) : 0;
            m.lookYaw += (look - m.lookYaw) * Math.min(1, dt * 7);
        }

        private void show(Stage s, double x, double y, double z) {
            actor.at(x, y, z, yaw);
            // Well behind us nobody sees how it stands, not even by its shadow, and nothing else hangs on that.
            if (!Eyes.behind(s, x, z)) role.pose(pose, m);
            s.actors.add(actor);
        }
    }
}
