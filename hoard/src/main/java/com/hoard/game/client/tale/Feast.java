package com.hoard.game.client.tale;

import com.hoard.engine.cast.Guest;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Coat;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Guests;
import com.hoard.rpg.Guests.Sign;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import static com.hoard.engine.model.Coat.ramp;

/**
 * Supper at Lord Fenn's. His hall is full to the ceiling, and one breathes it; down the middle of it stands a table that is laid, with seven at it, and
 * what each of them does to a candle, a cup and the water is done here. When he stands up it all runs out through the floor and takes the table with it.
 */
public final class Feast implements Eyes.Prop {
    /** From his seat on the floor: where each of them sits, to the east and to the south, in the order of {@link Guests#ALL}. */
    private static final double[][] SEATS = {{-5.5, -1.75}, {2.5, -1.75}, {-1.5, 1.75}, {6.6, 0}, {2.5, 1.75}, {-5.5, 1.75}, {-1.5, -1.75}};
    /** The table: its ends, half its width, and how high it is. */
    private static final double WEST = -7.9, EAST = 5.6, HALF = 1, TOP = .92;
    /** How high the hall is, and seconds until all of it has run out. */
    private static final double HIGH = 13.6, DRAINS = 3.4;
    private static final Random R = new Random();
    private static final Feast I = new Feast();

    /** One of them, and what stands before them. */
    private static final class Place {
        final String who;
        Folk.One one;
        final Pose chair = new Pose(model("chair")), plate, cup = new Pose(model("cup")), candle = new Pose(model("candle"));
        final Stage.Actor chairs = new Stage.Actor(chair), plates, cups = new Stage.Actor(cup), candles = new Stage.Actor(candle);
        /** How much is in the cup, and how much it was lifted when we last looked. */
        float full = 1, was;
        double lean, side;

        Place(String who) {
            this.who = who;
            plate = new Pose(model(who.equals("steward") ? "dish" : "plate"));
            plates = new Stage.Actor(plate);
            chair.clear().settle();
        }
    }

    /** Something going up through the water: where, how fast, how big, and how long it has been. */
    private static final class Bubble {
        double x, y, z, up;
        float size, age, turn;
    }

    private final List<Place> places = new ArrayList<Place>();
    private final List<Stage.Actor> table = new ArrayList<Stage.Actor>(), fish = new ArrayList<Stage.Actor>();
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private double x, y, z;
    private boolean laid;
    private float last;
    /** 1 while it is full, and then down to 0. */
    private float water;
    /** The breath of the one who has any: where in it they are, how long they have been holding it, and for how long they cannot. */
    private float breath, held, spent, looked;
    private float flat;

    private Feast() {
    }

    static void register() {
        Eyes.PROPS.add(I);
    }

    // ---- for others

    /** How high it stands in that hall just now, in the height of the world, or less than nothing if that is for Lord Fenn to say. */
    public static double surface() {
        return I.laid && I.water > 0 ? I.y + .3 + HIGH * I.water * I.water : -1;
    }

    /** Out of everybody's way, for whoever has wings and a tail. */
    public static final double DOOR_X = 424.5, DOOR_Z = 760.5;

    /** Whether we are down there with them. */
    public static boolean within() {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        return p != null && I.laid && I.water > .5f && I.in(p.posX, p.posY + 1, p.posZ) > .5;
    }

    /** Whether this is in the hall, and how far in from its doors, 0 to 1. */
    private double in(double px, double py, double pz) {
        if (py < y - 1 || py > y + 15 || Math.abs(pz - z) > 12 || px < x - 17.5) return 0;
        return Math.max(0, Math.min(1, (x + 18 - px) / 2.6));
    }

    private static boolean on() {
        return Guests.on(Ours.TALE);
    }

    // ---- what it is made of

    private static final java.util.Map<String, Model> MADE = new java.util.HashMap<String, Model>();

    private static Model model(String what) {
        Model m = MADE.get(what);
        if (m == null) MADE.put(what, m = make(what).done());
        return m;
    }

    private static Model make(String what) {
        Model m = new Model("feast " + what, 16);
        Model.Bone r = m.root("root", 0, 0, 0);
        int[] silver = ramp(0xA9B6B8), linen = ramp(0xC9D2C4, .8), oak = ramp(0x4A3A2E), weed = ramp(0x4A6B38, .9);
        Coat plate = Coat.plate(silver), cloth = Coat.cloth(linen), wood = Coat.wood(oak);
        if (what.startsWith("table")) {
            // A quarter of it. The cloth never quite lies down.
            char end = what.charAt(what.length() - 1);
            Coat hem = cloth.bottom(1, Coat.cloth(ramp(0x3E6A56))).ink("s", 0x8FA6A0);
            r.box(-27, 13, -16, 54, 2, 32, cloth).box(-26, 11, -15, 52, 2, 30, wood);
            r.box(-20, 0, -11, 3, 11, 3, wood).box(17, 0, 8, 3, 11, 3, wood).box(-20, 0, 8, 3, 11, 3, wood).box(17, 0, -11, 3, 11, 3, wood);
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
                Model.Bone d = r.bone("drape" + (s < 0 ? "N" : "S") + i, -18 + i * 18, 14.6, s * 16.2);
                d.box(-9, -9 - i % 2, s < 0 ? -1 : 0, 18, 9 + i % 2, 1, hem);
            }
            if (end != '-') {
                int s = end == 'w' ? -1 : 1;
                Model.Bone d = r.bone("end", s * 27.2, 14.6, 0);
                d.box(s < 0 ? -1 : 0, -9, -16, 1, 9, 32, hem);
            }
            // Down the middle: something green that came by itself, and what there is to eat.
            r.box(-25, 14.7, -2, 50, 1, 4, Coat.fur(weed));
        } else if (what.equals("chair")) {
            Coat seat = Coat.cloth(ramp(0x2F5A4C));
            r.box(-6, 6, -6, 12, 2, 12, wood).box(-5, 8, -5, 10, 1, 10, seat).box(-6, 0, -6, 2, 6, 2, wood).box(4, 0, -6, 2, 6, 2, wood).box(-6, 0, 4, 2, 24, 2, wood).box(4, 0, 4, 2, 24, 2, wood);
            r.box(-4, 11, 4.5, 8, 11, 1, seat).box(-5, 22, 4.2, 10, 3, 2, wood).box(-1, 25, 4.2, 2, 2, 2, plate);
        } else if (what.equals("plate") || what.equals("dish")) {
            r.box(-4, 0, -4, 8, 1, 8, plate).box(-3, .6, -3, 6, 1, 6, plate.shade(-1)).box(5, 0, -3.5, 1, 1, 7, plate.shade(1)).box(-6, 0, -3.5, 1, 1, 7, plate.shade(1)).box(-6.6, 0, -4.4, 2, 1, 2, plate.shade(1));
            if (what.equals("dish")) {
                Model.Bone lid = r.bone("lid", 0, 1, 0);
                lid.box(-3.5, 0, -3.5, 7, 3, 7, plate).box(-2.5, 3, -2.5, 5, 1, 5, plate.shade(1)).box(-.5, 4, -.5, 1, 1, 1, plate);
                Coat eel = Coat.flat(ramp(0x3A4A3E));
                lid.bone("tail", 3, .4, 1).box(0, 0, -.5, 3, 1, 1, eel).box(2.4, .4, -.5, 1, 2, 1, eel.shade(1));
            }
            Model.Bone full = r.bone("full", 0, 1, 0), bones = r.bone("bones", 0, 1, 0);
            if (!what.equals("dish")) {
                Coat trout = Coat.flat(ramp(0x8E9C7A));
                full.box(-3, .4, -1, 5, 1, 2, trout).box(1.6, .4, -1.5, 2, 1, 3, trout.shade(-1)).box(-3.4, .6, -.5, 1, 1, 1, trout.shade(1)).box(-2, .4, 1.4, 2, 1, 1, Coat.flat(ramp(0xB0A04A))).box(.2, .4, 1.6, 2, 1, 1, Coat.flat(ramp(0xB0A04A)).shade(1));
                Coat bone = Coat.flat(ramp(0xE4E2D0));
                bones.box(-3, .3, -.3, 6, 1, 1, bone);
                for (int i = 0; i < 4; i++) bones.box(-2 + i * 1.3, .3, -1.6, 1, 1, 4, bone.shade(i % 2));
                bones.box(-3.9, .3, -.9, 1, 1, 2, bone.shade(-1));
            }
        } else if (what.equals("cup")) {
            r.box(-1.5, 0, -1.5, 3, 1, 3, plate).box(-.5, 1, -.5, 1, 2, 1, plate.shade(-1));
            r.box(-2, 3, -2, 4, 1, 4, plate).box(-2, 4, -2, 4, 3, 1, plate.shade(1)).box(-2, 4, 1, 4, 3, 1, plate.shade(1)).box(-2, 4, -1, 1, 3, 2, plate.shade(1)).box(1, 4, -1, 1, 3, 2, plate.shade(1));
            r.bone("wine", 0, 4, 0).box(-1, -.9, -1, 2, 1, 2, Coat.flat(ramp(0x7E1E2C, 1.1)));
        } else if (what.equals("candle")) {
            r.box(-2, 0, -2, 4, 1, 4, plate).box(-1, 1, -1, 2, 7, 2, Coat.flat(ramp(0xE9DDBE))).box(-.5, 8, -.5, 1, 1, 1, Coat.flat(ramp(0x2A2420)));
            Model.Bone f = r.bone("flame", 0, 8.4, 0), g = f.bone("flame2", 0, 2.2, 0);
            f.box(-1, 0, -1, 2, 3, 2, Coat.glow(0xFFC45A, 200));
            g.box(-.5, 0, -.5, 1, 3, 1, Coat.glow(0xFFE9A8, 245));
        } else if (what.equals("bowl")) {
            r.box(-4, 0, -4, 8, 1, 8, plate).box(-5, 1, -5, 10, 3, 10, plate.shade(1));
            int[][] at = {{-3, 4, -2}, {1, 4, 1}, {0, 6, -3}, {-2, 7, 2}, {2, 5, -1}};
            for (int i = 0; i < at.length; i++) {
                Coat apple = Coat.flat(ramp(i % 2 == 0 ? 0xA83A2E : 0x8E9A3A));
                r.bone("apple" + i, at[i][0], at[i][1], at[i][2]).box(-1.5, 0, -1.5, 3, 3, 3, apple).box(-.5, 3, -.5, 1, 1, 1, Coat.flat(oak));
            }
        } else if (what.equals("pike")) {
            // The fish of the evening, and it looks as if it had been told a joke.
            Coat green = Coat.flat(ramp(0x6E7E4E)).patches(3, true, Coat.flat(ramp(0x8E9A5E)));
            r.box(-13, 0, -4, 26, 1, 8, plate).box(-10, 1, -2, 18, 3, 4, green).box(8, 1, -1.5, 4, 2, 3, green.shade(-1)).box(8, 3, -1, 3, 1, 2, green).box(-13, 1, -.5, 3, 4, 1, green.shade(1)).box(-4, 4, -.5, 5, 2, 1, green.shade(-1)).box(8.6, 2.4, -2.1, 1, 1, 1, Coat.flat(ramp(0xE8E4C0))).box(11, 1, -1, 1, 1, 2, Coat.flat(ramp(0xB0A04A)));
        } else if (what.startsWith("fish")) {
            Coat c = Coat.flat(ramp(what.endsWith("1") ? 0xC9CFBE : what.endsWith("2") ? 0xB8862E : 0x7E9C96, 1.1));
            r.box(-.5, -1, -3, 1, 2, 5, c).box(-.5, -.5, -4, 1, 1, 1, c.shade(-1));
            r.bone("tail", 0, 0, 2).box(-.5, -1.5, 0, 1, 3, 1, c.shade(1)).box(-.5, -.5, 0, 1, 1, 1, c);
        }
        return m;
    }

    private void lay(Places.Place p) {
        x = p.x;
        y = p.y;
        z = p.z;
        if (places.isEmpty()) {
            for (String w : Guests.ALL) places.add(new Place(w));
            for (int i = 0; i < 4; i++) table.add(new Stage.Actor(new Pose(model(i == 0 ? "table w" : i == 3 ? "table e" : "table " + i + "-"))));
            table.add(new Stage.Actor(new Pose(model("bowl"))));
            table.add(new Stage.Actor(new Pose(model("pike"))));
            table.add(new Stage.Actor(new Pose(model("bowl"))));
            for (int i = 0; i < 9; i++) fish.add(new Stage.Actor(new Pose(model("fish" + i % 3))));
        }
        for (Place o : places) {
            o.full = .4f + R.nextFloat() * .5f;
            o.was = 0;
        }
        bubbles.clear();
        held = spent = looked = flat = 0;
        water = 1;
        laid = true;
    }

    // ---- each frame

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        float dt = Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        Places.Place seat = Hoard.places().one("seat fenn");
        if (p == null || seat == null) return;
        boolean near = Math.hypot(p.posX - seat.x, p.posZ - seat.z) < 70 && Math.abs(p.posY - seat.y) < 40, on = on();
        if (!near || !on && !laid) {
            laid = false;
            return;
        }
        if (!laid) lay(seat);
        // Not while he is still speaking, and not while it is dark.
        if (!on && !Talk.any() && !(Hold.on() && s.dark > .9f)) {
            if (water >= 1) Noises.near("feast.drain", 1, 1);
            water = Math.max(0, water - dt / (float) DRAINS);
        }
        if (water <= 0) {
            laid = false;
            return;
        }
        flat = Math.max(0, flat - dt);
        double top = surface(), k = in(s.x, s.y, s.z);
        if (s.y < top) s.deep = (float) k * Math.min(1, (float) (top - s.y) * 2);
        s.hush = Math.max(s.hush, Math.min(1, flat * 1.4f));
        // What comes down through the hole in the roof, where the lake is.
        s.lamps.add(new Stage.Lamp(x + 1.3, y + 8, z + .5, .3f * water, .62f * water, .58f * water, 15));
        for (Place o : places) {
            o.one = on ? find("fenn." + o.who) : o.one;
            guest(s, o, p, dt, on);
        }
        table(s, dt, on);
        swim(s, dt);
        rises(s, dt);
        drifts(s, k);
        curtain(s, water * water);
    }

    private static Folk.One find(String id) {
        for (Folk.One o : Folk.here()) if (o.who.id.equals(id)) return o;
        return null;
    }

    private static float wave(double t) {
        return (float) Math.sin(t * Math.PI * 2);
    }

    /** How far gone it all is, the further east the sooner. */
    private float gone(double px) {
        float t = 1 - water;
        return Math.max(0, Math.min(1, (t * 2.4f - .4f - (float) (x + 7 - px) * .03f)));
    }

    private void guest(Stage s, Place o, EntityPlayerSP p, float dt, boolean on) {
        int i = Guests.ALL.indexOf(o.who);
        double gx = x + SEATS[i][0], gz = z + SEATS[i][1];
        float yaw = SEATS[i][1] == 0 ? 90 : SEATS[i][1] < 0 ? 0 : 180;
        double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), rx = -Math.cos(a), rz = -Math.sin(a), out = SEATS[i][1] == 0 ? .2 : 0;
        float gone = gone(gx), t = s.time;
        o.chairs.at(gx - fx * .05, y, gz - fz * .05, yaw);
        o.chairs.gone = gone;
        if (!on) o.chairs.pitch = -gone * 50;
        else o.chairs.pitch = 0;
        s.actors.add(o.chairs);
        if (o.one == null) return;
        com.hoard.engine.cast.Motion m = o.one.motion;
        boolean alive = o.who.equals(Guests.alive(Ours.TALE)) && !Ours.TALE.flag("sup.right");
        if (m.time < 5) m.time += 5 + i * 1.37f;
        m.lost = Guests.shows(Ours.TALE, o.who, Sign.BLINKS) ? Guest.BLINKS : 0;
        m.bare += ((Guests.shows(Ours.TALE, o.who, Sign.HANGS) ? 1 : 0) - m.bare) * Math.min(1, dt * (m.time < 20 ? 60 : .8f));
        float gives = alive && on ? breathes(o.one, p, dt) : 0;
        if (!alive) m.extra = Math.max(0, m.extra - dt * .6f);
        float[] mouth = o.one.pose.mark("mouth");
        double mx = mouth[0], my = mouth[1], mz = -mouth[2] + .05;
        double b = Math.toRadians(o.one.yaw), wx = o.one.x - Math.cos(b) * mx - Math.sin(b) * mz, wy = o.one.y + my, wz = o.one.z - Math.sin(b) * mx + Math.cos(b) * mz;
        if (gives > 0 && Guests.shows(Ours.TALE, o.who, Sign.BREATH)) for (float n = gives * dt; n > R.nextFloat(); n--) bubble(wx, wy, wz, .035 + R.nextDouble() * .05);
        // Under the steward's cover there is something that has not been told.
        if (o.who.equals("steward")) {
            if (on && t % 5.3f < dt) Noises.at("feast.lid", gx + fx, y + TOP, gz + fz, .8f, .95f + R.nextFloat() * .1f);
            float c = t % 5.3f, rattle = c < 1.1f ? (float) Math.sin(c / 1.1 * Math.PI) : 0;
            if (rattle > .2f && R.nextFloat() < dt * 9) bubble(gx + fx * 1.05 + (R.nextDouble() - .5) * .4, y + TOP + .15, gz + fz * .88 + (R.nextDouble() - .5) * .1, .03 + R.nextDouble() * .03);
            o.plate.clear().turn("lid", wave(t * 7) * 5 * rattle, 0, wave(t * 5.3) * 7 * rattle).move("lid", 0, rattle * .7, 0).turn("tail", 0, wave(t * 3) * 24 * rattle, 0).settle();
        } else {
            boolean bare = Guests.shows(Ours.TALE, o.who, Sign.EMPTIES);
            o.plate.clear().grow(bare ? "full" : "bones", .001, .001, .001).settle();
        }
        drinks(s, o, m, dt, wx, wy, wz, fx, fz, rx, rz, on);
        float lifts = Guest.lifts(m.time);
        o.cup.clear().move("wine", 0, o.full * 2.6, 0);
        if (o.full < .05f) o.cup.grow("wine", .001, .001, .001);
        if (lifts > .08f && m.act == null) o.cup.grow("root", .001, .001, .001);
        o.cup.settle();
        set(s, o.plates, gx + fx * (1.05 + out), y + TOP, gz + fz * (1.05 + out), yaw, gone);
        set(s, o.cups, gx + fx * (1.12 + out) + rx * .44, y + TOP, gz + fz * (1.12 + out) + rz * .44, yaw, gone);
        // Most flames here stand as if they had been painted.
        double lean = 0, side = 0;
        if (Guests.shows(Ours.TALE, o.who, Sign.LEANS)) lean = gives > 0 ? -12 - 22 * Math.min(1, gives / 9) : inhales ? 15 : 0;
        if (o.who.equals("aunt")) side = Guest.fans(m.time) * (18 + 16 * wave(m.time * 1.9f));
        o.lean += (lean - o.lean) * Math.min(1, dt * 7);
        o.side += (side - o.side) * Math.min(1, dt * 12);
        double low = Math.min(1, flat * 1.6), stir = .5 * wave(t * .7 + i);
        o.candle.clear().turn("flame", o.lean, 0, o.side + stir).turn("flame2", o.lean * .8, 0, o.side * .8).grow("flame", 1 + low * .5, 1 - low * .7, 1 + low * .5).settle();
        double cx = gx + fx * (1.38 + out) - rx * .46, cz = gz + fz * (1.38 + out) - rz * .46;
        set(s, o.candles, cx, y + TOP, cz, yaw, gone);
        float lit = (1 - gone) * (1 - .8f * (float) low);
        s.motes.add(new Stage.Mote("glow", cx, y + TOP + .62, cz, .8f, 0, 1, .74f, .36f, .5f * lit, 1.3f));
        s.lamps.add(new Stage.Lamp(cx, y + TOP + .75, cz, 1.05f * lit, .7f * lit, .32f * lit, 4.2f));
        if (!on) {
            m.time += dt;
            o.one.role.pose(o.one.pose, m);
            // Out with the tide, as they came.
            o.one.actor.gone = gone;
            o.one.actor.y = y - gone * .8;
            if (gone < 1) s.actors.add(o.one.actor);
            if (R.nextFloat() < dt * 20 * (1 - gone)) bubble(o.one.x + R.nextDouble() - .5, y + R.nextDouble() * 1.4, o.one.z + R.nextDouble() - .5, .05 + R.nextDouble() * .06);
        }
    }

    private static void set(Stage s, Stage.Actor a, double ax, double ay, double az, float yaw, float gone) {
        a.at(ax, ay - gone * .5, az, yaw);
        a.gone = gone;
        s.actors.add(a);
    }

    /** What is in the cup after it has been to somebody's mouth. */
    private void drinks(Stage s, Place o, com.hoard.engine.cast.Motion m, float dt, double wx, double wy, double wz, double fx, double fz, double rx, double rz, boolean on) {
        float l = Guest.lifts(m.time);
        boolean down = o.was > .5f && l <= .5f, swallows = Guests.shows(Ours.TALE, o.who, Sign.EMPTIES), captain = o.who.equals("captain");
        o.was = l;
        if (captain) {
            // It goes in, and it comes out again where the pike did.
            if (down) o.full = o.full < .3f ? 1 : o.full - .34f;
            float much = l > .3f ? 1 : .14f;
            if (on && R.nextFloat() < dt * 22 * much) Passing.mote("smoke", o.one.x + rx * .13 + fx * .24 + (R.nextDouble() - .5) * .05, o.one.y + 1.12, o.one.z + rz * .13 + fz * .24 + (R.nextDouble() - .5) * .05, (R.nextDouble() - .5) * .1 + fx * .07, .1 + R.nextDouble() * .12, (R.nextDouble() - .5) * .1 + fz * .07, .07, .16, 0x8E1A2A, .5, 0, 0, .3, 3.2);
            return;
        }
        if (swallows && down) o.full = Math.max(0, o.full - .3f);
        if (!swallows) o.full = Math.max(o.full, .95f);
    }

    /** Whether they are drawing it in just now. */
    private boolean inhales;

    /**
     * How much of it they let go at this moment. Whoever knows that he ought not to breathe does not do it while somebody is looking: but nobody can go
     * on like that for ever, and it has to come out as soon as one turns away.
     */
    private float breathes(Folk.One o, EntityPlayerSP p, float dt) {
        double dx = o.x - p.posX, dy = o.eyes() - p.posY - p.getEyeHeight(), dz = o.z - p.posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        net.minecraft.util.Vec3 l = p.getLookVec();
        boolean talks = Talk.with(o) != null, seen = talks || !Hold.on() && d < 6 && (dx * l.xCoord + dy * l.yCoord + dz * l.zCoord) / d > .965;
        looked = seen ? looked + dt : 0;
        com.hoard.engine.cast.Motion m = o.motion;
        spent = Math.max(0, spent - dt);
        boolean holds = spent <= 0 && looked > .22f;
        inhales = false;
        if (holds) {
            held += dt;
            float red = Math.max(0, held - 4) / 5;
            m.extra += (.85f + .1f * red * wave(held * 2.6) - m.extra) * Math.min(1, dt * 5);
            m.brow = Math.max(m.brow, Math.min(1, held / 5));
            if (held < 9) return 0;
        }
        if (held > 1.4f) {
            // There.
            spent = held > 8.9f ? 7 : 2.6f;
            Noises.at("feast.gasp", o.x, o.eyes(), o.z, held > 8.9f ? 1.3f : .8f, held > 8.9f ? 1 : 1.15f);
            breath = 1.5f;
        }
        held = 0;
        float quick = spent > 0 ? 2.1f : 1, was = breath;
        breath = (breath + dt * quick) % 4.4f;
        if (was > breath) breath = 0;
        // In, out, and a little while of neither.
        inhales = breath < 1.5f;
        if (was < 1.5f && !inhales && spent <= 0 && Guests.shows(Ours.TALE, o.who.id.substring(5), Sign.BREATH)) Noises.at("feast.breath", o.x, o.eyes(), o.z, 1, 1);
        float full = inhales ? breath / 1.5f : Math.max(0, 1 - (breath - 1.5f) / 2);
        m.extra += (full - m.extra) * Math.min(1, dt * 8);
        return inhales || breath > 3.5f ? 0 : spent > 0 ? 20 : 11 * (1 - (breath - 1.5f) / 2.4f);
    }

    private void table(Stage s, float dt, boolean on) {
        for (int i = 0; i < table.size(); i++) {
            Stage.Actor a = table.get(i);
            double ax = i < 4 ? x + WEST + 27 / 16.0 + i * 54 / 16.0 : x + (i == 4 ? -3.5 : i == 5 ? -.1 : 4.2), ay = i < 4 ? y : y + TOP + .05;
            float gone = gone(ax), t = s.time;
            a.pose.clear();
            if (i < 4) {
                for (int k = 0; k < 3; k++) {
                    double b = 10 + 9 * wave(t * .11 + i * .31 + k * .17) + 5 * wave(t * .19 + k * .4 + i), c = 10 + 9 * wave(t * .1 + i * .27 + k * .2 + .5) + 5 * wave(t * .17 + k * .3 + i);
                    a.pose.turn("drapeN" + k, b, 0, 0).turn("drapeS" + k, -c, 0, 0);
                }
                if (i == 0 || i == 3) a.pose.turn("end", 0, 0, (i == 0 ? -1 : 1) * (14 + 8 * wave(t * .12)));
            } else if (i != 5) for (int k = 0; k < 5; k++) a.pose.move("apple" + k, .5 * wave(t * .07 + k), 2.5 + k + 1.4 * wave(t * .1 + k * .3), 0).turn("apple" + k, 20 * wave(t * .05 + k), 40 * wave(t * .03 + k), 0);
            a.pose.settle();
            a.at(ax + gone * 2.5, ay - gone * .7, z + (i > 3 ? i == 5 ? 0 : .1 : 0), 180);
            a.yaw += on ? 0 : gone * (i % 2 == 0 ? 26 : -20);
            a.roll = on ? 0 : gone * 30;
            a.gone = gone;
            if (gone < 1) s.actors.add(a);
        }
    }

    /** They live here as well. */
    private void swim(Stage s, float dt) {
        for (int i = 0; i < fish.size(); i++) {
            Stage.Actor a = fish.get(i);
            double t = s.time * (.045 + i % 3 * .008) + i / 3 * .33 + i % 3 * .012, w = 4.6 + i / 3 * 1.6, n = t * Math.PI * 2;
            double fx = x - 1 + Math.cos(n) * (w + 3), fz = z + Math.sin(n) * w + i % 3 * .25, fy = y + 2.5 + i / 3 * 1.1 + .4 * Math.sin(n * 2 + i) + i % 3 * .16;
            a.at(fx, fy, fz, (float) Math.toDegrees(Math.atan2(Math.sin(n) * (w + 3), Math.cos(n) * w)));
            a.yaw += 6 * wave(s.time * 1.5 + i * .3);
            a.pose.clear().turn("tail", 0, 26 * wave(s.time * 1.5 + i * .3 + .2), 0).settle();
            a.scale = .9f + i % 2 * .25f;
            a.gone = Math.max(0, 1 - water * 1.4f);
            if (fy < surface()) s.actors.add(a);
        }
    }

    private void bubble(double bx, double by, double bz, double size) {
        if (bubbles.size() > 240) return;
        Bubble b = new Bubble();
        b.x = bx;
        b.y = by;
        b.z = bz;
        b.size = (float) size;
        b.up = .7 + size * 7;
        b.turn = R.nextFloat() * 6;
        bubbles.add(b);
    }

    private void rises(Stage s, float dt) {
        double top = surface();
        for (Iterator<Bubble> i = bubbles.iterator(); i.hasNext(); ) {
            Bubble b = i.next();
            b.age += dt;
            b.y += b.up * dt;
            if (b.y > top || b.age > 9) {
                i.remove();
                continue;
            }
            double w = Math.min(.12, b.age * .1);
            s.motes.add(new Stage.Mote("bubble", b.x + Math.sin(b.age * 5 + b.turn) * w, b.y, b.z + Math.cos(b.age * 4.3 + b.turn) * w, b.size * 2 * (1 + b.age * .09f), 0, .8f, .95f, .9f, .9f, .45f));
        }
    }

    /** What is always in the water: only so much of it that one sees that there is some. */
    private void drifts(Stage s, double k) {
        if (k <= 0) return;
        float t = s.time;
        for (int i = 0; i < 70; i++) {
            double a = i * 7.31, bx = (i * 3.77 + t * .11) % 30 - 15, by = (i * 1.93 + t * (i % 4 == 0 ? .05 : -.03) + 100) % 8, bz = (i * 5.17 + Math.sin(t * .1 + a) * .6) % 20 - 10;
            if (y + by > surface()) continue;
            s.motes.add(new Stage.Mote("dot", x - 1 + bx, y + .3 + by, z + bz + Math.sin(t * .23 + a) * .3, .035f + i % 3 * .012f, 0, .62f, .8f, .66f, (float) (.5 * k), .55f));
        }
    }

    /** It stands in the doorway like a curtain, and does not come out. */
    private void curtain(Stage s, double k) {
        double near = Math.max(0, Math.min(1, (Math.abs(s.x - x - 17.6) - .8) / 2.4));
        if (k * near <= 0 || Math.abs(s.x - x) > 60) return;
        float t = s.time;
        for (int i = 0; i < 24; i++) {
            double w = i % 3 - 1, h = i / 3;
            float a = (float) ((.13 + .06 * Math.sin(t * .9 + h * 1.1 + w * 2)) * k * near);
            s.motes.add(new Stage.Mote("glow", x + 17.6 + .12 * Math.sin(t * .7 + h), y + .6 + h * 1.25, z + w * 2 + .3 * Math.sin(t * .5 + h * 1.7), 3.1f, 0, .2f, .62f, .52f, a, .8f));
        }
        for (int i = 0; i < 7; i++) {
            double up = (t * (.5 + i * .07) + i * 2.3) % 9.5;
            s.motes.add(new Stage.Mote("bubble", x + 17.5, y + up, z + (i - 3) * .9 + .15 * Math.sin(t * 3 + i), .07f + i % 3 * .03f, 0, .8f, .95f, .9f, (float) (.7 * k * near), .45f));
        }
    }

    // ---- each tick

    private boolean was, drawn;
    /** How often he has had to say it, and when a weapon was last swung: one long burst of it is one rudeness, not ten. */
    private int warned, struck = -99, age;

    /** Manners. And nobody walks through a table. */
    static void tick(EntityPlayerSP p) {
        I.manners(p);
    }

    private void manners(EntityPlayerSP p) {
        boolean in = laid && on() && Math.abs(p.posZ - z) < 13 && p.posX > x - 18 && p.posX < x + 30 && p.posY > y - 2 && p.posY < y + 14;
        if (was && laid && !on()) Passing.arms(true);
        if (!in) {
            was = false;
            warned = 0;
            return;
        }
        age++;
        if (in(p.posX, p.posY + 1, p.posZ) > .5) {
            // One does not come in to supper with that in one's hand.
            if (!was) {
                Passing.arms(false);
                passes(p);
            }
            was = true;
        }
        double dx = p.posX - x, dz = p.posZ - z, lx = dx - WEST + .3, rx = EAST + .3 - dx, nz = dz + HALF + .3, sz = HALF + .3 - dz;
        if (lx > 0 && rx > 0 && nz > 0 && sz > 0 && p.posY < y + 2.4) {
            double l = Math.min(Math.min(lx, rx), Math.min(nz, sz)), push = Math.min(.3, l * .6);
            if (l == lx) p.motionX = -push;
            else if (l == rx) p.motionX = push;
            else if (l == nz) p.motionZ = -push;
            else p.motionZ = push;
        }
        boolean strikes = Passing.strikes();
        if (strikes && !drawn && age - struck > 40) {
            if (++warned < 3) {
                flat = 2.4f;
                Passing.still(4);
                Noises.at("feast.turn", x, y + 1, z, 1.4f, warned == 1 ? 1 : .8f);
                says(warned == 1 ? "Not at table." : "I have said it once. Put that away, or we shall both stand up.");
            } else {
                NBTTagCompound t = new NBTTagCompound();
                t.setString("do", "rude");
                Wire.toServer("supper", t);
                warned = 0;
            }
        }
        if (strikes) struck = age;
        drawn = strikes;
    }

    /** In through the curtain: it closes behind us with a sound of its own. */
    private void passes(EntityPlayerSP p) {
        Noises.near("feast.gasp", .5f, .7f);
        for (int i = 0; i < 26; i++) bubble(p.posX + R.nextDouble() - .5, p.posY + R.nextDouble() * 1.8, p.posZ + R.nextDouble() * 1.4 - .7, .02 + R.nextDouble() * .05);
    }

    /** Whether this one is looking at us just now. All of them do it if we have forgotten ourselves, or have said something; and one of them has more cause to than the rest. */
    static boolean stares(Folk.One o) {
        if (I.flat > 0 || Ours.TALE.flag("sup.done")) return true;
        float often = o.who.id.equals("fenn." + Guests.alive(Ours.TALE)) ? 4.1f : 8.3f;
        return (o.motion.time + (o.motion.seed & 7)) % often < 1.3f;
    }

    /** Lord Fenn, from where he sits. */
    private static void says(String words) {
        for (Object o : Minecraft.getMinecraft().theWorld.loadedEntityList) if (o instanceof EntityFoe && ((EntityFoe) o).kind.id.equals("fenn")) Folk.says((EntityFoe) o, words);
    }
}
