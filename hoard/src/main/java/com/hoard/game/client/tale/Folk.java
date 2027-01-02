package com.hoard.game.client.tale;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.cast.Roster;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Lords;
import com.hoard.game.client.Noises;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Show;
import com.hoard.game.foe.Ways;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Spot;
import com.hoard.rpg.story.Things;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Everybody who lives here, and everything one can put a hand to. They are not Minecraft's creatures at all: where each stands follows
 * from how the story stands, so nobody can be lost, pushed into a river or saved twice.
 */
public final class Folk implements Eyes.Prop {
    /** Somebody, standing somewhere. */
    static final class One {
        final People.Person who;
        final Role role;
        final Pose pose;
        final Stage.Actor actor;
        final Motion motion;
        /** Not one of the folk but one of the great ones who fight us: then the body is his, and it is he who moves it. */
        final Lords lord;
        double x, y, z;
        float home, yaw;
        float next = 4;
        boolean placed;
        /** Which of their places they are at. */
        People.Stand stand;
        /** Where they were put, where they are strolling to, and how long they stay where they are. */
        double hx, hz, gx, gz;
        float pace, stay = 3 + (float) Math.random() * 12;

        One(People.Person who) {
            this.who = who;
            // "townsman 3/2" is another guard, with a face of his own.
            role = Roles.of(who.id.replace('/', ' '));
            pose = new Pose(role.model());
            actor = new Stage.Actor(pose);
            motion = new Motion();
            lord = null;
            motion.seed = who.id.hashCode();
            // Their own light, which they have back.
            if (who.id.startsWith("forty")) motion.extra = 1;
            motion.moodIn = 0;
            // On steps and slopes each foot stands on its own bit of it.
            motion.ground = (right, ahead) -> {
                double a = Math.toRadians(yaw);
                return motion.mood != Motion.STAND && motion.moodIn > .5f ? 0 : Ways.step(Minecraft.getMinecraft().theWorld, x - Math.sin(a) * ahead - Math.cos(a) * right, y, z + Math.cos(a) * ahead - Math.sin(a) * right);
            };
            does = mood(who.does);
        }

        One(People.Person who, Lords l) {
            this.who = who;
            lord = l;
            role = l.role();
            pose = l.pose();
            actor = l.actor();
            motion = l.motion();
            does = Motion.STAND;
            follow();
        }

        /** To where he is now. */
        void follow() {
            x = lord.x();
            y = lord.y();
            z = lord.z();
            yaw = lord.yaw();
        }

        private int mood(String s) {
            switch (s) {
                case "sit": return Motion.SIT;
                case "sleep": return Motion.SLEEP;
                case "eat": return Motion.EAT;
                case "dance": return Motion.DANCE;
                case "talk": return Motion.TALK;
                case "sing": return Motion.SING;
                case "table": return Motion.TABLE;
                case "chair": return Motion.CHAIR;
                case "haul": return Motion.HAUL;
                case "carry": return Motion.CARRY;
                default: return Motion.STAND;
            }
        }

        /** The mood they are in when left alone, whom they are with, and the time that has not been drawn. */
        int does;
        One with;
        float owed;
        boolean seen;
        boolean hushed, chair;

        /** Two who talk stop when we come by, and watch us go. */
        private void live(float dt, double far) {
            hushed = does == Motion.TALK && far < (hushed ? 6.5 : 4.5);
            // One speaks and the other listens, turn about.
            boolean mine = with == null || ((int) Math.floor((motion.time + 40) / 3.4f) & 1) == (who.id.compareTo(with.who.id) > 0 ? 0 : 1);
            int want = hushed || does == Motion.TALK && !mine ? Motion.STAND : does;
            if (motion.mood != want) {
                if ((motion.moodIn -= dt * 3) <= 0) {
                    motion.mood = want;
                    motion.moodIn = 0;
                }
            } else motion.moodIn = Math.min(1, motion.moodIn + dt * 2.5f);
        }

        private boolean rose;

        private void rises(boolean light, float dt) {
            rose = light || motion.mood != does || motion.moodIn < 1;
            int want = light ? Motion.STAND : does;
            if (motion.mood != want) {
                if ((motion.moodIn -= dt * 1.3f) > 0) return;
                motion.mood = want;
                motion.moodIn = 0;
            } else motion.moodIn = Math.min(1, motion.moodIn + dt * 1.6f);
        }

        /** Whether that is where they are now. */
        boolean at(String mark) {
            return stand != null && stand.spot != null && stand.spot.mark.startsWith(mark);
        }

        /** Not one who gets up for us. */
        boolean down() {
            return does == Motion.SIT || does == Motion.SLEEP || does == Motion.EAT || does == Motion.DANCE || does == Motion.TABLE || does == Motion.CHAIR;
        }

        double eyes() {
            float[] m = pose.model.marks.containsKey("eyes") ? pose.mark("eyes") : null;
            return y + (m == null ? pose.model.has("head") ? pose.point("head", 0, 4, 0)[1] : 1.5 : m[1]) * actor.scale;
        }

        /** Does something they know how to do. */
        void act(String name) {
            Act a = Roster.act(role, name);
            if (a == null || motion.act == a) return;
            if (lord != null) {
                lord.says(a);
                return;
            }
            if (motion.act != null) {
                motion.was = motion.act;
                motion.wasTime = motion.actTime;
                motion.wasLeft = 1;
            }
            motion.act = a;
            motion.actTime = 0;
        }

        /** The ground under it when it last looked, and where it was then. */
        private double floor = Double.NaN, floorX, floorZ;

        /** The townsfolk have somewhere to be, though it is never far and never matters. */
        private void stroll(float dt, World w, boolean held) {
            boolean going = !held && stay <= 0;
            double dx = gx - x, dz = gz - z, far = Math.sqrt(dx * dx + dz * dz);
            if (going && far < .3) {
                stay = 5 + (float) Math.random() * 16;
                going = false;
            }
            if (going) home = (float) Math.toDegrees(Math.atan2(-dx, dz));
            // They turn first, and then they walk.
            boolean facing = Math.abs(MathHelper.wrapAngleTo180_float(home - yaw)) < 40;
            pace += ((going && facing ? 1.15f : 0) - pace) * Math.min(1, dt * 4);
            if (pace > .02f && far > .05) {
                double step = Math.min(far, pace * dt);
                x += dx / far * step;
                z += dz / far * step;
                motion.walked += step;
            }
            // Also when it has just stopped, or it would stay hanging where it was halfway down a step.
            if (Math.abs(x - floorX) + Math.abs(z - floorZ) > .02 || Double.isNaN(floor)) {
                floor = ground(w, x, Double.isNaN(floor) ? y : floor, z);
                floorX = x;
                floorZ = z;
            }
            y += (floor - y) * Math.min(1, dt * 12);
            motion.forward = pace < .02f ? 0 : pace;
            if (going || held || (stay -= dt) > 0) return;
            for (int i = 0; i < 6; i++) {
                double a = Math.random() * Math.PI * 2, r = 2 + Math.random() * 6, tx = hx + Math.cos(a) * r, tz = hz + Math.sin(a) * r;
                if (!Ways.straight(w, x, y, z, tx, tz, 1, 2, false)) continue;
                gx = tx;
                gz = tz;
                stay = 0;
                return;
            }
            stay = 6;
        }

        /** 1 while she runs to where she wants to be, and 2 when she is there. */
        int comes;

        private void run(float dt, World w) {
            double dx = gx - x, dz = gz - z, far = Math.sqrt(dx * dx + dz * dz);
            pace += ((far < .1 ? 0 : Math.min(5.2f, .8f + (float) far * 2.2f)) - pace) * Math.min(1, dt * 6);
            if (far > .1) {
                double step = Math.min(far, pace * dt);
                x += dx / far * step;
                z += dz / far * step;
                motion.walked += step;
                yaw += MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw) * Math.min(1, dt * 10);
            } else {
                comes = 2;
                pace = 0;
            }
            motion.forward = pace < .05f ? 0 : pace;
            floor = ground(w, x, Double.isNaN(floor) ? y : floor, z);
            y += (floor - y) * Math.min(1, dt * 12);
        }

        void frame(float dt, EntityPlayerSP p) {
            Motion m = motion;
            m.time += dt;
            double dx = p.posX - x, dz = p.posZ - z, far = Math.sqrt(dx * dx + dz * dz);
            Talk t = Talk.with(this);
            One speaks = t == null ? Talk.heard(this) : null;
            double up = p.posY + p.getEyeHeight();
            if (t != null && t.to != null) {
                dx = t.to.x - x;
                dz = t.to.z - z;
                up = t.to.y;
                far = Math.sqrt(dx * dx + dz * dz);
            }
            if (comes == 1) run(dt, p.worldObj);
            if (placed && who.does.equals("stroll")) stroll(dt, p.worldObj, t != null || far < 3.4 || motion.act != null);
            // Somebody comes through the hall with a light, and they get up for it. Nobody has told them to.
            boolean light = t == null && comes == 0 && com.hoard.game.client.Candle.hall() && com.hoard.game.client.Candle.burns() && far < 15 && !motion.swimming;
            if (light || rose) rises(light, dt);
            else if (who.busy() || does != Motion.STAND || motion.mood != Motion.STAND) live(dt, far);
            float to = home;
            if (with != null && !hushed) to = (float) Math.toDegrees(Math.atan2(x - with.x, with.z - z));
            else if ((t != null || far < (hushed ? 6.5 : 3.4)) && !down()) to = (float) Math.toDegrees(Math.atan2(-dx, dz));
            if (light) to = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float turn = MathHelper.wrapAngleTo180_float(to - yaw), most = dt * 200;
            float was = yaw;
            // Eased, so that nobody spins round like a weathercock.
            yaw += MathHelper.clamp_float(turn * Math.min(1, dt * 5), -most, most);
            m.turning = dt > 0 ? (yaw - was) / dt : 0;
            float look = light ? MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw) : does == Motion.SLEEP || who.busy() && far > 5 && far < 9 || with != null && !hushed ? 0 : far < 9 ? MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw) : (float) Math.sin(m.time * .21 + m.seed) * 30;
            // While somebody else at the table has the word they look at him.
            if (speaks != null) {
                dx = speaks.x - x;
                dz = speaks.z - z;
                far = Math.sqrt(dx * dx + dz * dz);
                up = speaks.eyes();
                look = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            }
            // At Lord Fenn's nobody is stared at. One is looked at, now and then, over a spoon.
            boolean polite = t == null && speaks == null && at("seat fenn") && !Feast.stares(this);
            if (polite) look = (float) Math.sin(m.time * .37 + m.seed) * 16;
            if (Math.abs(look) > 75) look = speaks != null || at("seat fenn") ? Math.signum(look) * 62 : 0;
            float down = polite ? 13 : far < 9 ? (float) -Math.toDegrees(Math.atan2(up - eyes(), Math.max(.6, far))) : 0;
            m.lookYaw += (look - m.lookYaw) * Math.min(1, dt * 5);
            m.lookPitch += (MathHelper.clamp_float(down, -35, 35) - m.lookPitch) * Math.min(1, dt * 5);
            if (m.act != null && (m.actTime += dt) >= m.act.end) {
                m.was = m.act;
                m.wasTime = m.act.end;
                m.wasLeft = 1;
                m.act = null;
            }
            if (m.was != null && (m.wasLeft -= dt * 5) <= 0) {
                m.was = null;
                m.wasLeft = 0;
            }
            if (t == null) {
                m.mouth += ((Mutter.saying(this) ? .45f + .45f * (float) Math.sin(m.time * 23) : 0) - m.mouth) * Math.min(1, dt * 16);
                m.brow += (0 - m.brow) * Math.min(1, dt * 4);
                // Left to themselves they get on with something.
                if ((next -= dt) < 0) {
                    boolean at = who.does.equals("work");
                    next = at ? 2.5f + (float) Math.random() * 2 : 5 + (float) Math.random() * 9;
                    if (pace < .1f && !down() && !light && !hushed && does != Motion.TALK) act(far <= (at ? 2.5 : 4) ? "nod" : !at && Math.random() < .4 && Roster.act(role, "rest") != null ? "rest" : "work");
                }
            }
            if (who.id.startsWith("fenn.") && !at("seat fenn")) {
                // Up here hair is hair, and whoever can breathe does.
                m.bare = 1;
                m.lost = com.hoard.engine.cast.Guest.BLINKS;
                m.extra = .5f + .5f * (float) Math.sin(m.time * 1.5);
            }
            actor.at(x, y, z, yaw);
            role.pose(pose, m);
        }
    }

    /** Something one can touch. */
    static final class Piece {
        final Things.Thing thing;
        double x, y, z;
        float yaw, opened = -1;
        Pose pose;
        Stage.Actor actor;
        boolean gone, warm;
        float caught = 9;

        Piece(Things.Thing t) {
            thing = t;
        }
    }

    private static final Map<String, One> ALL = new HashMap<String, One>();
    private static final List<One> HERE = new ArrayList<One>();
    private static final List<Piece> THINGS = new ArrayList<Piece>(), OPENED = new ArrayList<Piece>();
    private static final Map<String, Integer> SMALL = new HashMap<String, Integer>();
    private static int turn = -1;
    private static World world;
    private static int beat;
    private static float last, began;
    private static boolean opened;
    private static One near;
    private static Piece touch;

    private Folk() {
    }

    public static void register() {
        Folk f = new Folk();
        Ours.listen();
        Acted.listen();
        Muster.register();
        Feast.register();
        Ridge.register();
        Grates.register();
        Yard.register();
        Eyes.PROPS.add(f);
        Glass.TELLERS.add(new Tells());
        MinecraftForge.EVENT_BUS.register(f);
        MinecraftForge.EVENT_BUS.register(new Bags());
    }

    /** x y z and for how long each of those has been rising we have talked to ourselves; less than nothing until somebody looks. */
    private static final List<double[]> RISEN = new ArrayList<double[]>();

    /** Now. */
    static void rise() {
        for (double[] r : RISEN) if (r[3] < 0) r[3] = 0;
    }

    private static void risen(Stage s, float dt) {
        for (java.util.Iterator<double[]> i = RISEN.iterator(); i.hasNext(); ) {
            double[] r = i.next();
            if (r[3] < 0) continue;
            double t = r[3] += dt, y = r[1] + .16 * t * t * Math.min(1, t / 3);
            if (t > 16) {
                i.remove();
                continue;
            }
            float seen = (float) (Math.min(1, t * 1.2) * Math.min(1, (16 - t) / 3)), still = .92f + .08f * (float) Math.sin(t * 5 + r[0]);
            double x = r[0] + Math.sin(t * .7 + r[2]) * .12 * Math.min(3, t);
            s.motes.add(new Stage.Mote("dot", x, y, r[2], .34f, 0, 1, .78f, .4f, seen, 6 * still));
            s.motes.add(new Stage.Mote("glow", x, y, r[2], 2.2f, 0, 1, .6f, .24f, .8f * seen * still, 2.4f));
            s.lamps.add(new Stage.Lamp(x, y, r[2], 1.7f * seen, 1.05f * seen, .45f * seen, 9));
        }
    }

    // ---- who is where

    /** Somebody ought to be somewhere else as soon as nobody is looking. */
    private static boolean later;

    private static boolean seen(One o) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p == null) return false;
        double dx = o.x - p.posX, dz = o.z - p.posZ, d = Math.sqrt(dx * dx + dz * dz), a = Math.toRadians(p.rotationYaw);
        return d < 9 || d < 45 && (-Math.sin(a) * dx + Math.cos(a) * dz) / d > .3 || Talk.with(o) != null;
    }

    /** By the head of whatever has gone down there, on the side of it that she comes from. */
    private static Places.Place fallen(World w, String id) {
        for (Object o : w.loadedEntityList) {
            if (!(o instanceof EntityFoe) || !((EntityFoe) o).kind.id.equals(id)) continue;
            EntityFoe e = (EntityFoe) o;
            Places.Place door = Hoard.places().one("door high");
            double a = Math.toRadians(e.rotationYaw), fx = -Math.sin(a), fz = Math.cos(a), side = door != null && (door.x - e.posX) * fz - (door.z - e.posZ) * fx < 0 ? -1 : 1;
            return new Places.Place("fallen " + id, e.posX + fx * 5.4 + fz * side * 3.1, e.posY, e.posZ + fz * 5.4 - fx * side * 3.1, (float) Math.toDegrees(Math.atan2(fz * side, fx * side)), 0);
        }
        return null;
    }

    private static void arrange(World w) {
        // Who was dead and is let go does not go out like a candle: there is a light where he stood, and it goes up after the others.
        if (Ours.TALE.flag("freed.dirge")) for (One o : HERE) if (o.who.id.startsWith("ghost.") && o.who.where(Ours.TALE) == null) RISEN.add(new double[]{o.x, o.y + 1.4, o.z, -1});
        List<One> was = new ArrayList<One>(HERE);
        later = false;
        HERE.clear();
        for (People.Person o : People.all()) {
            People.Stand stand = o.stand(Ours.TALE);
            One one = ALL.get(o.id);
            // Nobody is gone from before our eyes only because the story has a use for them elsewhere: they stay until we have turned our back.
            if (one != null && stand != null && one.stand != null && one.stand != stand && one.placed && was.contains(one) && seen(one)) {
                stand = one.stand;
                later = true;
            }
            Spot s = stand == null ? null : stand.spot;
            // She has run in to him, and stays by him till we have looked away, whatever became of him.
            boolean by = s != null && o.id.startsWith("lord.") || stand == null && one != null && one.comes > 0 && was.contains(one) && seen(one);
            if (by && one != null && one.comes > 0) {
                later = true;
                HERE.add(one);
                continue;
            }
            Places.Place at = s == null ? null : by ? fallen(w, o.id.substring(5)) : Hoard.places().one(s.mark);
            if (by) later = true;
            if (at == null) continue;
            if (one == null) ALL.put(o.id, one = new One(o));
            one.stand = stand;
            if (by) one.comes = 1;
            one.does = one.mood(stand.does.isEmpty() ? o.does : stand.does);
            double x = at.x + s.dx, z = at.z + s.dz;
            if (one.hx != x || one.hz != z || !one.placed) {
                one.x = one.hx = one.gx = x;
                one.z = one.hz = one.gz = z;
                one.y = at.y;
                one.home = one.yaw = s.dx == 0 && s.dz == 0 ? at.yaw : (float) Math.toDegrees(Math.atan2(s.dx, -s.dz));
                String with = stand.with.isEmpty() ? o.with : stand.with;
                String[] to = with.split(" ");
                // "sit 0 -2": looking at what is there, counted from the same mark.
                if (with.matches("-?[0-9.]+ -?[0-9.]+")) one.home = one.yaw = (float) Math.toDegrees(Math.atan2(s.dx - Double.parseDouble(to[0]), Double.parseDouble(to[1]) - s.dz));
                one.placed = false;
                Places.Place door = by ? Hoard.places().one("door high") : null;
                if (door != null) {
                    double ox = door.x - x, oz = door.z - z, l = Math.max(1, Math.sqrt(ox * ox + oz * oz)), far = Math.min(l, 22);
                    one.x += ox / l * far;
                    one.z += oz / l * far;
                    one.yaw = (float) Math.toDegrees(Math.atan2(ox, -oz));
                    one.pace = 4.5f;
                }
            }
            if (one.placed && one.chair && one.does == Motion.SIT) one.does = Motion.CHAIR;
            HERE.add(one);
        }
        for (One o : HERE) o.with = o.who.with.isEmpty() ? null : ALL.get(o.who.with);
        List<Piece> had = new ArrayList<Piece>(THINGS);
        THINGS.clear();
        for (Things.Thing t : Things.all(Hoard.places())) {
            Piece p = null;
            for (Piece o : had) if (o.thing == t) p = o;
            if (!t.when.holds(Ours.TALE)) {
                // A chest stays where it is, open.
                if (!(t.look.equals("chest") || t.look.equals("osric") && Ours.TALE.step("road") > 0) || !Ours.TALE.flag(t.id)) continue;
                if (p == null) p = new Piece(t);
                if (p.opened < 0) p.opened = had.contains(p) ? 0 : 9;
            }
            Places.Place at = Hoard.places().one(t.spot.mark);
            if (at == null) continue;
            if (p == null) p = new Piece(t);
            p.x = at.x + t.spot.dx;
            p.z = at.z + t.spot.dz;
            if (t.id.startsWith("hearth.")) {
                // The mark is where one sits, looking at the fire; it is the fire one goes up to.
                double on = t.id.equals("hearth.3") ? 3.3 : 2;
                p.x = at.x - Math.sin(Math.toRadians(at.yaw)) * on;
                p.z = at.z + Math.cos(Math.toRadians(at.yaw)) * on;
            }
            if (t.look.equals("item.ring")) {
                // On the altar, which is a pace ahead of where one stands.
                p.x = at.x - Math.sin(Math.toRadians(at.yaw));
                p.z = at.z + Math.cos(Math.toRadians(at.yaw));
            }
            if (p.actor == null) {
                p.y = at.y;
                p.yaw = t.spot.mark.startsWith("kit") ? 35 : at.yaw;
                if (!t.look.equals("none")) {
                    p.pose = new Pose(Props.of(t.look)).clear().settle();
                    p.actor = new Stage.Actor(p.pose);
                }
                p.gone = true;
            }
            THINGS.add(p);
        }
    }

    /** The ground may not have come yet when we first ask for it. */
    private static double ground(World w, double x, double y, double z) {
        double from = y + .6;
        // The mark may be a step or an altar: then it is the top of that which is meant.
        for (int i = 0; i < 2 && Ways.solid(w, x, from, z); i++) from = Math.floor(from) + 1.1;
        double at = Ways.floor(w, x, from, z, 5);
        // No room to stand there, or nothing to stand on: better where they were than half a block above it.
        return at == from ? Ways.solid(w, x, y - .05, z) ? y : Ways.under(w, x, from, z, 5) : at;
    }

    @Override
    public void set(Stage s, float partial) {
        Minecraft mc = Minecraft.getMinecraft();
        World w = mc.theWorld;
        if (w != world) {
            world = w;
            turn = -1;
            last = began = s.time;
            ALL.clear();
            THINGS.clear();
            RISEN.clear();
            Mutter.clear();
            Yard.clear();
        }
        if (turn != Ours.turn || later && beat % 30 == 0) {
            turn = Ours.turn;
            arrange(w);
        }
        float dt = Math.max(0, Math.min(.25f, s.time - last));
        last = s.time;
        Freed.late(dt);
        if (lord != null) lord.follow();
        Sky.set(s);
        risen(s, dt);
        beat++;
        int nth = 0;
        for (One o : HERE) {
            double dx = o.x - s.x, dz = o.z - s.z, far = dx * dx + dz * dz;
            if (far > 90 * 90) continue;
            if (!o.placed && far < 60 * 60) {
                // Who is to sit where there is a chair has his feet on the floor and not on the chair.
                o.chair = Ways.solid(w, o.x, o.y + .3, o.z);
                if (o.does == Motion.SIT && o.chair) o.does = Motion.CHAIR;
                else o.y = ground(w, o.x, o.y, o.z);
                o.placed = true;
            }
            // Far off nobody can tell whether they move sixty times a second or fifteen.
            o.owed += dt;
            if (far < 26 * 26 || (beat + nth++ & 3) == 0 || !o.seen) {
                o.frame(Math.min(.25f, o.owed), mc.thePlayer);
                o.owed = 0;
                o.seen = true;
            }
            o.actor.gone = haze(far, 90);
            s.actors.add(o.actor);
        }
        for (Piece p : THINGS) {
            if (p.thing.id.startsWith("hearth.")) catches(s, p, dt);
            if (p.actor == null) continue;
            double dx = p.x - s.x, dz = p.z - s.z, far = dx * dx + dz * dz;
            if (far > 70 * 70) continue;
            if (p.gone && far < 50 * 50) {
                p.y = ground(w, p.x, p.y, p.z);
                p.gone = false;
            }
            p.actor.gone = haze(far, 70);
            piece(s, p, dt, Math.sqrt(far));
        }
    }

    /** How much is missing of whoever is that far off, squared: nobody is there from one frame to the next. */
    private static float haze(double far, double last) {
        return (float) Math.max(0, Math.min(1, (Math.sqrt(far) - last + 10) / 9));
    }

    /** A hearth we have come by for the first time: it knows us from now on, and says so. */
    private static void catches(Stage s, Piece p, float dt) {
        boolean warm = Ours.TALE.flag(p.thing.id);
        if (warm && !p.warm && s.time - began > 4) {
            p.caught = 0;
            Noises.at("hearth", p.x, p.y + .5, p.z, 1, 1);
        }
        p.warm = warm;
        if (p.caught >= 3) return;
        float t = p.caught += dt, k = Math.min(1, t * 5) * (1 - t / 3);
        s.lamps.add(new Stage.Lamp(p.x, p.y + 1.2, p.z, 2.6f * k, 1.5f * k, .6f * k, 13));
        for (int i = 0; i < 40; i++) {
            float u = t * (.6f + i % 5 * .13f) - i * .012f;
            if (u <= 0 || u >= 1.6f) continue;
            double a = i * 2.39996 + u * 2.2, out = .25 + u * (.35 + i % 3 * .2);
            s.motes.add(new Stage.Mote("ember", p.x + Math.cos(a) * out, p.y + .4 + u * 3.2, p.z + Math.sin(a) * out, .11f, i * 40, 1, .62f, .24f, Math.min(1, 1.6f - u), 1.6f));
        }
    }

    private static void piece(Stage s, Piece p, float dt, double far) {
        String look = p.thing.look;
        float t = s.time;
        double y = p.y;
        boolean glint = p.opened < 0 && !p.thing.words.equals("-");
        if (look.equals("chest")) {
            if (p.opened >= 0 && p.opened < 2) p.opened += dt;
            if (p.opened >= 0) {
                float k = Math.min(1, p.opened * 3.2f), over = (float) (Math.sin(Math.min(1, p.opened * 2.2f) * Math.PI) * 9);
                p.pose.clear().turn("lid", 108 * k * k * (3 - 2 * k) + over, 0, 0).settle();
                if (p.opened < 1.6f) s.lamps.add(new Stage.Lamp(p.x, p.y + 1, p.z, 1.6f * (1.6f - p.opened), 1.1f * (1.6f - p.opened), .5f * (1.6f - p.opened), 5));
            }
        } else if (look.startsWith("weapon.")) {
            // Stuck in the ground by its point, near enough.
            p.actor.pitch = 0;
            p.pose.clear();
            p.actor.scale = .78f;
            y += 1.12;
            p.actor.roll = 180 + 9;
        } else if (look.equals("egg")) {
            double k = Math.sin(t * 1.3) > .93 ? Math.sin(t * 34) * 5 : 0;
            p.pose.clear().turn("egg", 0, 0, k).settle();
            s.lamps.add(new Stage.Lamp(p.x, p.y + .8, p.z, 1.1f + .2f * (float) Math.sin(t * 2.1), .62f, .25f, 4.5f));
        } else if (look.equals("candles")) {
            s.lamps.add(new Stage.Lamp(p.x, p.y + .7, p.z, 1.1f + .1f * (float) Math.sin(t * 9 + p.x), .72f, .34f, 5));
        } else if (look.equals("brazier")) {
            float f = .9f + .1f * (float) Math.sin(t * 13 + p.x) + .08f * (float) Math.sin(t * 7.3 + p.z);
            s.lamps.add(new Stage.Lamp(p.x, p.y + 1.3, p.z, 2.2f * f, 1.15f * f, .42f * f, 9));
            for (int i = 0; i < 5; i++) {
                float k = (t * .9f + i * .2f + (float) (p.x * .37 % 1)) % 1, a = Math.min(1, k * 6) * (1 - k);
                int turn = (int) (t * .9f + i * .2f + (float) (p.x * .37 % 1)) * 7 + i * 3;
                s.motes.add(new Stage.Mote("flame", p.x + Math.sin(turn) * .2, p.y + .95 + k * .8, p.z + Math.cos(turn * 1.7) * .2, .42f * (1 - k * .6f), turn * 40, 1, .62f, .25f, a, 2));
            }
        }
        p.actor.at(p.x, y, p.z, p.yaw);
        if (look.equals("item.ring")) {
            p.actor.yaw = t * 50;
            p.actor.y += .9 + Math.sin(t * 1.7) * .04;
        }
        s.actors.add(p.actor);
        // A spark on it now and then, so that nobody walks past.
        if (glint && far < 26) {
            float k = (t * .55f + p.thing.id.hashCode() % 7 * .13f) % 1;
            if (k < .35f) {
                float a = (float) Math.sin(k / .35 * Math.PI);
                double up = look.startsWith("weapon.") ? 1.35 : look.equals("chest") ? .75 : look.equals("item.ring") ? 1.2 : .55;
                s.motes.add(new Stage.Mote("star", p.x + .1, p.y + up, p.z + .1, .1f + .3f * a, k * 120, 1, .86f, .55f, a, 1.6f));
            }
        }
    }

    // ---- putting a hand to them

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || !HoardWorld.is(mc.theWorld)) {
            if (p == null && opened) {
                opened = false;
                Ours.clear();
            }
            return;
        }
        if (mc.isGamePaused()) return;
        if (!opened && Ours.TALE.step("road") != 0 && p.ticksExisted > 1) {
            opened = true;
            if (Ours.TALE.step("road") == 1) Opening.begin();
        }
        Ours.tick();
        Mutter.tick(p, HERE);
        near = null;
        touch = null;
        boolean pressed = false;
        while (Controls.TALK.isPressed()) pressed = true;
        if (mc.currentScreen != null || Hold.on() || com.hoard.game.client.Mine.busy() || com.hoard.game.client.ui.Curtain.down()) {
            Yard.tick(p, false, false);
            return;
        }
        push(p);
        Feast.tick(p);
        boolean light = com.hoard.game.client.Candle.key(p, pressed);
        if (Yard.tick(p, pressed && !light, !beset(p)) || light || Muster.asks(p, pressed) || lord(p, pressed)) return;
        if (beset(p)) {
            Lessons.tick(p);
            return;
        }
        float yaw = (float) Math.toRadians(p.rotationYaw);
        double lx = -Math.sin(yaw), lz = Math.cos(yaw), best = 9;
        com.hoard.rpg.story.Quests.Quest q = Ours.TALE.now();
        String wanted = q == null ? "" : q.step(Ours.TALE.step(q.id)).where;
        for (One o : HERE) {
            if (o.who.busy() || o.who.id.startsWith("lord.") && o.who.news(Ours.TALE) == null) continue;
            // Across the table in the council one is heard from the other end of it.
            double s = score(p, o.x, o.y, o.z, lx, lz, o.at("council") ? 7.5 : 3.4) - (wanted.startsWith("who:") && ("," + wanted.substring(4) + ",").contains("," + o.who.id + ",")
                    // Of several it is the one who has not had his yet.
                    && (wanted.indexOf(',') < 0 || com.hoard.rpg.story.People.of(o.who.id).news(Ours.TALE) != null) ? o.at("council") ? 3.5 : 1.2 : 0);
            if (s < best) {
                best = s;
                near = o;
            }
        }
        for (Piece o : THINGS) {
            if (o.opened >= 0 || o.thing.words.equals("-")) continue;
            boolean wide = o.thing.look.equals("none");
            double px = o.x, pz = o.z;
            if (o.thing.id.startsWith("hearth.")) {
                // A hearth is as broad as its stones: the nearest of them is what we stand at.
                double dx = p.posX - px, dz = p.posZ - pz, far = Math.sqrt(dx * dx + dz * dz), out = Math.min(far * .7, o.thing.id.equals("hearth.3") ? 2.4 : .8);
                if (far > .1) {
                    px += dx / far * out;
                    pz += dz / far * out;
                }
            }
            double s = score(p, px, o.y, pz, lx, lz, wide ? o.thing.id.startsWith("stones") ? 3.2 : 3.6 : 2.6) + .3;
            // Standing among the stones is enough; there is nothing to look at.
            if (o.thing.id.startsWith("stones") && Math.hypot(p.posX - o.x, p.posZ - o.z) < 3.4 && Math.abs(p.posY - o.y) < 4) s = Math.min(s, 2);
            // What we have been sent for comes before whatever else is there.
            if (wanted.equals(o.thing.spot.mark)) s -= 1.2;
            if (s < best) {
                best = s;
                touch = o;
            }
        }
        if (touch != null) {
            near = null;
            if (!touch.thing.open.holds(Ours.TALE)) Glass.hint("It will keep, until they are gone");
            else {
                Glass.hint("{key.hoard.talk}  " + (touch.thing.id.equals("hearth.3") && Ours.TALE.step("road") == 7 ? "Put the egg in with the candles" : touch.thing.words));
                if (pressed) touch(p, touch);
            }
        } else if (near != null) {
            Glass.hint("{key.hoard.talk}  Talk to " + near.who.called);
            if (pressed) talk(near);
        } else Lessons.tick(p);
    }

    /** With somebody awake and this close there is one thing to do, and none of ours is it. */
    private static boolean beset(EntityPlayerSP p) {
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            if (!e.isDead && e.knowsUs() && e.health01() > 0 && e.getDistanceToEntity(p) < 8 + e.width / 2) return true;
        }
        return false;
    }

    static double score(EntityPlayerSP p, double x, double y, double z, double lx, double lz, double reach) {
        double dx = x - p.posX, dz = z - p.posZ, far = Math.sqrt(dx * dx + dz * dz);
        if (far > reach || Math.abs(y - p.posY) > 2.6) return 99;
        double off = far < .01 ? 0 : 1 - (dx * lx + dz * lz) / far;
        // At our very feet it need not be looked at; but if we are looking at another one, it is that one we mean.
        if (far < .7) return far * .6 + off * 1.6;
        // How far it is to the side of where we look counts, and not the angle: what lies at our feet comes before what lies behind it.
        return off > .5 ? 99 : far * .6 + Math.abs(dx * lz - dz * lx) * 1.3;
    }

    /** Nobody is walked through. */
    private static void push(EntityPlayerSP p) {
        for (One o : HERE) {
            double dx = p.posX - o.x, dz = p.posZ - o.z, d = Math.sqrt(dx * dx + dz * dz);
            if (d > .75 || d < .01 || Math.abs(p.posY - o.y) > 1.8) continue;
            double out = (.75 - d) * .25, sx = 0, sz = 0, go = Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ);
            // Walked into straight, they are gone round, and in a narrow place squeezed by: nobody bars a door by standing in it.
            if (p.moveForward > 0 && p.isCollidedHorizontally | ++leant > 12) out *= .2;
            if (p.moveForward > 0 && go > .001) {
                double fx = p.motionX / go, fz = p.motionZ / go, side = fx * dz - fz * dx >= 0 ? 1 : -1;
                if (fx * dx + fz * dz < 0) {
                    sx = -fz * side * .05;
                    sz = fx * side * .05;
                }
            }
            p.motionX += dx / d * out + sx;
            p.motionZ += dz / d * out + sz;
            return;
        }
        leant = 0;
    }

    /** Ticks we have been up against somebody. */
    private static int leant;

    /** The great one we are near enough to talk to, and whether he has begun it himself since we came up to him. */
    private static One lord;
    private static int begun = -1;
    private static boolean ended;

    /** One of the great ones, before he fights us or after: what he has to say he says himself when we come up to him, and on his knee he waits to be asked. */
    private static boolean followed(EntityFoe by) {
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            if (e.kind.id.startsWith("gilded") && !e.isDead && e.health01() > 0 && e.getDistanceToEntity(by) < 19) return true;
        }
        return false;
    }

    private static boolean lord(EntityPlayerSP p, boolean pressed) {
        EntityFoe best = null;
        double near = 9;
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) {
            if (!(o instanceof EntityFoe)) continue;
            EntityFoe e = (EntityFoe) o;
            // And a dragon that is down, when there is somebody who has something to say about it.
            if (e.kind.way != com.hoard.rpg.Foe.Way.LORD && !(Ours.TALE.flag("down." + e.kind.id) && People.of("lord." + e.kind.id) != null && People.of("lord." + e.kind.id).stands.isEmpty())) continue;
            double d = Math.hypot(e.posX - p.posX, e.posZ - p.posZ) - e.width / 2;
            if (d < near && Math.abs(e.posY - p.posY) < 4) {
                near = d;
                best = e;
            }
        }
        if (best == null) begun = -1;
        People.Person who = best == null ? null : People.of("lord." + best.kind.id);
        Lords l = who == null || best.knowsUs() || who.news(Ours.TALE) == null ? null : Lords.of(best);
        if (l == null) {
            lord = null;
            return false;
        }
        if (lord == null || lord.lord.foe() != best) lord = new One(who, l);
        boolean down = Ours.TALE.flag("down." + best.kind.id), guise = !down && Yard.passes(), sup = com.hoard.rpg.Guests.on(Ours.TALE) && Ours.TALE.flag("sup.asked"), done = Ours.TALE.flag("sup.done");
        // While we look at his guests he leaves it to us to come and say so. What he has to say then is a new thing.
        if (done && !ended) begun = -1;
        ended = done;
        boolean first = !down && !guise && !(sup && !done) && begun != best.getEntityId() && near < 5 && p.onGround && p.canEntityBeSeen(best);
        if (near > (down ? 3.4 : guise ? 2.6 : 6)) return false;
        // What there is between her and us is nobody else's: first whoever has come in behind us.
        if (best.kind.id.equals("orla") && !down && followed(best)) {
            Glass.hint("Not with the Gilded at your back");
            return true;
        }
        Glass.hint("{key.hoard.talk}  Talk to " + who.called);
        if (!first && !pressed) return true;
        begun = best.getEntityId();
        talk(lord);
        return true;
    }

    /** One of the great ones says something in the middle of everything else, and it stands over his head. */
    public static void says(EntityFoe f, String words) {
        People.Person who = People.of("lord." + f.kind.id);
        Lords l = who == null ? null : Lords.of(f);
        if (l != null) Mutter.says(lord != null && lord.lord.foe() == f ? lord : new One(who, l), words);
    }

    static void talk(One o) {
        talk(o, o.who.news(Ours.TALE));
    }

    /** Only a word in passing, whatever else there would be to say. */
    static void chat(One o) {
        talk(o, null);
    }

    private static void talk(One o, People.Say s) {
        List<People.Node> l;
        String id = "small";
        if (s != null) {
            l = s.nodes;
            id = s.id;
        } else {
            // One line, and the next one the next time.
            List<People.Node> all = new ArrayList<People.Node>();
            List<String[]> after = new ArrayList<String[]>();
            for (People.Small m : o.who.small(Ours.TALE)) for (People.Node n : m.lines) {
                all.add(n);
                after.add(m.after);
            }
            if (all.isEmpty()) return;
            Integer was = SMALL.get(o.who.id);
            int i = (was == null ? 0 : was + 1) % all.size();
            SMALL.put(o.who.id, i);
            l = new ArrayList<People.Node>();
            l.add(all.get(i));
            if (after.get(i).length > 0) {
                People.Node n = new People.Node();
                n.effects = after.get(i);
                l.add(n);
            }
        }
        Talk t = new Talk(o, id, l);
        Hold.take(t);
        Show.open(t.board);
    }

    private static void touch(EntityPlayerSP p, Piece o) {
        String id = o.thing.id;
        p.swingItem();
        if (id.startsWith("chest.")) {
            Noises.at("chest", o.x, o.y + .5, o.z, 1, 1);
            o.opened = 0;
        } else if (id.equals("osric")) {
            Glass.say("\"He was very loud,\" I said. It didn't seem like enough. \"He was hardly ever wrong for long.\"");
        } else if (id.equals("egg")) {
            Glass.say("It's an egg. It's warm. I don't know what I expected.");
        } else if (id.equals("organ")) {
            Organ.begin();
            return;
        } else if (id.startsWith("stones.")) Noises.at("stones", o.x, o.y + 1, o.z, 1, 1);
        Ours.send("touch", "id", id);
        if (id.startsWith("hearth.")) {
            if (id.equals("hearth.3") && Ours.TALE.step("road") == 7) {
                Hatch.begin(o.x, o.y, o.z, o.yaw);
                return;
            }
            Noises.at("hearth", o.x, o.y + .5, o.z, 1, 1);
            Bags.hearth(Integer.parseInt(id.substring(7)));
        }
    }

    // ---- asked by others

    /** Where somebody is now, x y z, or null if they are nowhere. */
    static double[] where(String who) {
        for (One o : HERE) if (o.who.id.equals(who)) return new double[]{o.x, o.y, o.z};
        return null;
    }

    static List<One> here() {
        return HERE;
    }
}
