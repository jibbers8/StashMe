package com.hoard.game.client;

import com.hoard.engine.arms.LongCandle;
import com.hoard.engine.arms.Sleeves;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.client.arms.Rig;
import com.hoard.game.client.tale.Ours;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Flame;
import com.hoard.rpg.Gale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Long Candle: in both our hands, or stood in the snow; its flame, and what the wind does to it; and the giants' old lamps, which burn on
 * once somebody has lit them. Until it is handed over it is never anywhere but in our bag as far as the story is concerned, so nobody can lose it.
 */
public final class Candle implements Eyes.Prop {
    static final Candle I = new Candle();
    public static final int AWAY = 0, HELD = 1, STANDS = 2;
    /** Further from it than this and we have been back for it. */
    private static final double LEFT = 44;
    private static final Minecraft mc = Minecraft.getMinecraft();

    /** Whoever stands about and keeps the wind off, x y z each. */
    public static final List<double[]> BODIES = new ArrayList<double[]>();

    private final Flame flame = new Flame();
    private int mode;
    /** Where it stands, if it stands: the floor under it. */
    private double x, y, z;
    private World world;
    private static final double FOOT = 308;
    private float dusk;
    private float up, shown, lean, smoke, lastHealth = -1, since, bow;
    private double wasX, wasZ, speed;
    private int told, toldMode = -1;
    private boolean toldLit, asked, setBefore;
    private final Rig rig = new Rig();
    private final Hand low = new Hand(), high = new Hand(), other = new Hand();

    /** What another of us has: how, how big, where. */
    private static final class Theirs {
        int mode;
        float size, shown;
        double x, y, z;
        float seen;
    }

    private final Map<Integer, Theirs> theirs = new HashMap<Integer, Theirs>();

    private Candle() {
    }

    public static void register() {
        Eyes.PROPS.add(I);
        FMLCommonHandler.instance().bus().register(I);
        Wire.onClient("candle", I::heard);
    }

    // ---- how things stand

    /** Both hands are full of it. */
    public static boolean held() {
        return I.mode == HELD;
    }

    /** How fast one goes with it, and backwards, feeling for every step, a good deal slower. */
    static double pace(EntityPlayerSP p) {
        return p.movementInput.moveForward < 0 ? Flame.BACKWARDS : Flame.PACE;
    }

    public static boolean burns() {
        return I.mode != AWAY && I.flame.lit;
    }

    public static int mode() {
        return I.mode;
    }

    /** How big our flame is, 0 to 1. */
    public static double size() {
        return burns() ? I.flame.size : 0;
    }

    /** Where our flame is. */
    public static double[] at() {
        EntityPlayerSP p = mc.thePlayer;
        if (I.mode == STANDS) return new double[]{I.x, I.y + LongCandle.FOOT + LongCandle.WICK, I.z};
        double a = Math.toRadians(p.rotationYaw);
        return new double[]{p.posX - Math.sin(a) * .5, p.posY + 1.55, p.posZ + Math.cos(a) * .5};
    }

    /** The nearest flame that somebody has brought here, ours or a friend's: x y z and how big; null if there is none within that. */
    public static double[] near(double x, double y, double z, double within) {
        double[] best = null;
        if (burns()) best = nearer(best, at(), I.flame.size, x, y, z, within);
        for (Theirs o : I.theirs.values()) if (o.mode != AWAY && o.size > 0) best = nearer(best, new double[]{o.x, o.y + 1.6, o.z}, o.size, x, y, z, within);
        return best;
    }

    private static double[] nearer(double[] best, double[] at, double size, double x, double y, double z, double within) {
        double d = Math.sqrt((at[0] - x) * (at[0] - x) + (at[1] - y) * (at[1] - y) + (at[2] - z) * (at[2] - z));
        if (d > within || best != null && best[4] <= d) return best;
        return new double[]{at[0], at[1], at[2], size, d};
    }

    /** It is ours to carry: on the way up, and then through the hall until it stands before him. */
    static boolean ours() {
        return Ours.TALE.step("fire") == 3 && Mine.KIT.items("longcandle") > 0 || hall();
    }

    /** Runa has let it in, and it has not been set down yet. */
    public static boolean hall() {
        return Ours.TALE.flag("light.brought") && !Ours.TALE.flag("light.stands") && Ours.TALE.step("fire") == 4 && !Ours.TALE.flag("felled.hald");
    }

    public static double seconds(World w) {
        return w.getTotalWorldTime() / 20.0;
    }

    // ---- the giants' lamps

    static List<Places.Place> lamps() {
        return Hoard.places() == null ? new ArrayList<Places.Place>() : Hoard.places().like("long lamp ");
    }

    /** The first has always been kept going. */
    static boolean burning(Places.Place l) {
        String n = l.name.substring(10);
        return n.equals("1") || Ours.TALE.flag("lamp." + n);
    }

    private static Places.Place lamp(EntityPlayerSP p, boolean lit) {
        Places.Place best = null;
        double near = 3.1;
        for (Places.Place l : lamps()) {
            double d = Math.hypot(l.x - p.posX, l.z - p.posZ);
            if (burning(l) != lit || d > near || Math.abs(l.y - 2 - p.posY) > 3.9) continue;
            near = d;
            best = l;
        }
        return best;
    }

    // ---- what the hands do

    /** The key that is for doing things. True if there is something to do with the candle here, and nothing else is meant. */
    public static boolean key(EntityPlayerSP p, boolean pressed) {
        return I.does(p, pressed);
    }

    private boolean does(EntityPlayerSP p, boolean pressed) {
        if (!ours() || Fight.I.dying >= 0 || p.ridingEntity != null) return false;
        String say = null;
        Runnable then = null;
        final Places.Place lit = lamp(p, true), dark = lamp(p, false);
        double by = mode == STANDS ? Math.sqrt(p.getDistanceSq(x, p.posY, z)) : 99;
        if (mode == STANDS && by < 2.3 && Math.abs(y - p.posY) < 2.4) {
            say = "Take up the candle";
            then = this::take;
        } else if (hall() && mode == AWAY && !carried()) {
            // Whoever let it out of his hands in there finds it where Runa put it.
            Places.Place d = Hoard.places().one("door high");
            if (d != null && p.getDistance(d.x, d.y, d.z) < 4) {
                say = "Take up the candle";
                then = () -> light(p);
            }
        } else if (mode == HELD && hall() && before() != null && p.getDistance(before()[0], before()[1], before()[2]) < 5.5) {
            say = "Set it down";
            then = this::stands;
        } else if (mode == HELD && hall() && !flame.lit && Math.abs(p.posX - 565.5) < 3 && p.posZ < 150) {
            // All the length of the hall there are coals under the floor.
            say = "Light it at the coals";
            then = () -> light(p);
        } else if (!flame.lit && lit != null) {
            say = "Light the Long Candle";
            then = () -> light(p);
        } else if (!flame.lit && mode != STANDS && borrowed(p)) {
            say = "Take a light from it";
            then = () -> light(p);
        } else if (flame.lit && mode == HELD && dark != null) {
            say = "Light the old lamp";
            then = () -> {
                Passing.ask("flag", "lamp." + dark.name.substring(10));
                bow = 1;
                Noises.at("hearth", dark.x, dark.y, dark.z, 1, 1.1f);
                burst(dark.x, dark.y + .2, dark.z, 16);
            };
        }
        if (say == null) {
            // Nobody would guess it, and it has to be known before the first wolf.
            if (mode == HELD && flame.lit && !setBefore && since > 3 && since < 12) Glass.hint("{key.attack}  Set it down");
            return false;
        }
        Glass.hint("{key.hoard.talk}  " + say);
        if (pressed) then.run();
        return true;
    }

    /** Whether one of us others has it. */
    private boolean carried() {
        for (Theirs o : theirs.values()) if (o.mode != AWAY) return true;
        return false;
    }

    private boolean borrowed(EntityPlayerSP p) {
        for (Theirs o : theirs.values()) if (o.mode != AWAY && o.size > .1 && p.getDistance(o.x, o.y, o.z) < 2.6) return true;
        return false;
    }

    private void light(EntityPlayerSP p) {
        flame.light();
        mode = HELD;
        since = 0;
        Noises.near("ui.equip", .4f, .8f);
        double[] a = at();
        Noises.at("aside.chalk.light", a[0], a[1], a[2], .9f, .8f);
        burst(a[0], a[1], a[2], 7);
    }

    private void take() {
        mode = HELD;
        since = 0;
        Noises.near("ui.equip", .5f, .8f);
    }

    /** The button that is for striking: with this in both hands all one can do is set it down. What is out goes back into the bag. */
    static void letGo(EntityPlayerSP p) {
        if (I.mode == HELD && I.up > .25f) I.down(p);
    }

    /** Back on the back, if it is out. */
    static void stow() {
        if (I.mode == HELD && !I.flame.lit && I.since > .8f) I.put(true);
    }

    private void down(EntityPlayerSP p) {
        if (!flame.lit) {
            mode = AWAY;
            Noises.near("ui.equip", .4f, .7f);
            return;
        }
        // Beside where one is looking, where it is in nobody's way; but not into a wall, and not over an edge.
        x = p.posX;
        y = p.posY;
        z = p.posZ;
        for (int off : new int[]{38, -38, 70, -70, 0}) {
            double a = Math.toRadians(p.rotationYaw + off), px = p.posX - Math.sin(a) * 1.5, pz = p.posZ + Math.cos(a) * 1.5;
            if (Ways.solid(p.worldObj, px, p.posY + 1.5, pz) || !Ways.sees(p.worldObj, p.posX, p.posY + 1.4, p.posZ, px, p.posY + 1.5, pz)) continue;
            double py = Ways.floor(p.worldObj, px, p.posY + 1.2, pz, 4);
            if (Double.isNaN(py) || Math.abs(py - p.posY) > 1.1) continue;
            x = px;
            y = py;
            z = pz;
            break;
        }
        mode = STANDS;
        setBefore = true;
        Noises.at("step.snow", x, y, z, 1, .7f);
    }

    private void stands() {
        mode = AWAY;
        flame.out();
        double[] b = before();
        if (b != null) Noises.at("step.stone", b[0], b[1], b[2], 1, .7f);
        Passing.ask("flag", "light.stands");
    }

    // ---- twenty times a second

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        EntityPlayerSP p = mc.thePlayer;
        if (mc.theWorld != world) {
            world = mc.theWorld;
            mode = AWAY;
            flame.out();
            theirs.clear();
            told = 0;
            toldMode = -1;
            lastHealth = -1;
            asked = false;
        }
        if (p == null || world == null || mc.isGamePaused() || !HoardWorld.is(world) || Hoard.places() == null) return;
        for (Iterator<Theirs> i = theirs.values().iterator(); i.hasNext(); ) if ((i.next().seen += .05f) > 4) i.remove();
        speed += (Math.hypot(p.posX - wasX, p.posZ - wasZ) * 20 - speed) * .3;
        if (speed > 12) speed = 0;
        wasX = p.posX;
        wasZ = p.posZ;
        since += .05f;
        if (mode != AWAY && (Ours.TALE.step("fire") > 0 && p.ticksExisted > 60 && !ours() || Fight.I.dying >= 0 || p.ridingEntity != null)) put(false);
        if (mode == STANDS && p.getDistance(x, y, z) > LEFT) put(false);
        float health = p.getHealth();
        if (mode == HELD && flame.lit && lastHealth > health + .5f) {
            flame.size -= .4;
            Feel.nudge(0, -.05f, .05f);
            if (flame.size <= 0) gone();
        }
        else if (mode == HELD && !flame.lit && lastHealth > health + .5f) put(true);
        lastHealth = health;
        if (mode != AWAY && flame.lit) {
            double[] a = at(), w = Gale.way(a[0], a[2]);
            double wind = Gale.at(seconds(world), a[0], a[2]), open = w == null || wind < .02 ? 1 : open(world, a[0], a[1], a[2], w, mode == HELD);
            double back = 0;
            if (w != null && mode == HELD) {
                double r = Math.toRadians(p.rotationYaw), h = Math.hypot(w[0], w[2]);
                back = (-Math.sin(r) * w[0] + Math.cos(r) * w[2]) / h;
            }
            if (sky(a)) wind = 0;
            felt = Flame.felt(wind, open, back, mode == HELD ? speed : 0);
            if (p.isInWater() && mode == HELD) felt = 1;
            if (flame.step(.05, wind, open, back, mode == HELD ? speed : 0)) gone();
            // She has seen it before we have said a word.
            Places.Place r = Hoard.places().one("person runa");
            if (flame.lit && !asked && mode == HELD && Ours.TALE.step("fire") == 3 && r != null && p.getDistance(r.x, r.y, r.z) < 9) {
                asked = true;
                Passing.ask("flag", "light.here");
            }
        } else felt = 0;
        if (hall() && mode != AWAY && Ours.TALE.flag("met.hald")) stands();
        boolean lit = flame.lit;
        if (++told % 8 == 0 && mode != AWAY || mode != toldMode || lit != toldLit) tell(p);
    }

    /** How hard it is being blown at, for the eye. */
    private double felt;

    private static boolean sky(double[] a) {
        return Hoard.land() != null && com.hoard.rpg.Haunts.ground(Hoard.land(), MathHelper.floor_double(a[0]), MathHelper.floor_double(a[2])) > a[1] + 1;
    }

    /** What of the wind gets past whatever stands between it and there: 0 nothing, 1 all of it. */
    static double open(World w, double x, double y, double z, double[] way, boolean mine) {
        double h = Math.hypot(way[0], way[2]), sx = -way[2] / h * .28, sz = way[0] / h * .28;
        int past = 0;
        for (int i = -1; i <= 1; i++) {
            boolean free = true;
            for (double d = .35; d < 6.5 && free; d += .3) free = !Ways.solid(w, x + sx * i - way[0] * d, y - way[1] * d, z + sz * i - way[2] * d);
            if (free) past++;
        }
        double k = past / 3.0;
        for (double[] b : BODIES) k *= 1 - .9 * behind(b[0], b[1], b[2], x, y, z, way);
        for (Object o : w.playerEntities) if (o != mc.thePlayer || !mine) {
            Entity e = (Entity) o;
            k *= 1 - .9 * behind(e.posX, e.posY, e.posZ, x, y, z, way);
        }
        return k;
    }

    private static double behind(double bx, double by, double bz, double x, double y, double z, double[] way) {
        double h = Math.hypot(way[0], way[2]), dx = x - bx, dz = z - bz, along = (dx * way[0] + dz * way[2]) / h, off = Math.abs(dx * way[2] - dz * way[0]) / h;
        if (along < .1 || along > 2.6 || y < by - .2 || y > by + 2.4) return 0;
        return MathHelper.clamp_double((1.05 - off) / .45, 0, 1);
    }

    private void gone() {
        flame.out();
        smoke = 2.6f;
        double[] a = at();
        Noises.at("snuff", a[0], a[1], a[2], 1, 1);
    }

    private void put(boolean aloud) {
        mode = AWAY;
        flame.out();
        if (aloud) Noises.near("ui.equip", .4f, .7f);
    }

    private void tell(EntityPlayerSP p) {
        toldMode = mode;
        toldLit = flame.lit;
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("mode", (byte) mode);
        t.setFloat("size", (float) size());
        t.setDouble("x", mode == STANDS ? x : p.posX);
        t.setDouble("y", mode == STANDS ? y : p.posY);
        t.setDouble("z", mode == STANDS ? z : p.posZ);
        Wire.toServer("candle", t);
    }

    /** From the server: what a friend has, or, when we have just come back, what we had ourselves. */
    private void heard(NBTTagCompound t) {
        if (!t.hasKey("who")) {
            if (mc.thePlayer == null) return;
            world = mc.theWorld;
            mode = t.getByte("mode");
            x = t.getDouble("x");
            y = t.getDouble("y");
            z = t.getDouble("z");
            flame.out();
            if (mode != AWAY && t.getFloat("size") > 0) {
                flame.light();
                flame.size = Math.max(.3, t.getFloat("size"));
            }
            return;
        }
        Theirs o = theirs.get(t.getInteger("who"));
        if (o == null) theirs.put(t.getInteger("who"), o = new Theirs());
        o.mode = t.getByte("mode");
        o.size = t.getFloat("size");
        o.x = t.getDouble("x");
        o.y = t.getDouble("y");
        o.z = t.getDouble("z");
        o.seen = 0;
    }

    /** What this one has in his hands, for whoever draws him: -1 for nothing, 0 for one that is out. */
    static float of(int id) {
        Theirs o = I.theirs.get(id);
        return o == null || o.mode != HELD ? -1 : o.size;
    }

    // ---- every frame

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || mc.theWorld == null || !HoardWorld.is(mc.theWorld) || Hoard.places() == null) return;
        float dt = Feel.dt;
        shown += ((float) size() - shown) * (1 - (float) Math.exp(-dt * 14));
        up = mode == HELD ? Math.min(1, up + dt * 3.2f) : Math.max(0, up - dt * 5);
        smoke = Math.max(0, smoke - dt);
        bow = Math.max(0, bow - dt * 1.6f);
        double t = seconds(mc.theWorld) + partial / 20.0;
        // The evening gets on while one climbs with it. Down at the foot it is still gold.
        float late = ours() && mode != AWAY && p.posZ > 120 ? .6f * (float) MathHelper.clamp_double((FOOT - p.posZ) / 40, 0, 1) : 0;
        dusk += MathHelper.clamp_float(late - dusk, -dt * .2f, dt * .12f);
        if (dusk > .01f) s.mood.night(dusk);
        if (up > 0 && mc.gameSettings.thirdPersonView == 0) inHand(s, p, dt, t);
        if (mode == STANDS) {
            model(s, x, y, z);
            burn(s, x, y + LongCandle.FOOT + LongCandle.WICK, z, shown, 1, t, true);
        }
        for (Map.Entry<Integer, Theirs> f : theirs.entrySet()) {
            Theirs o = f.getValue();
            o.shown += (o.size - o.shown) * (1 - (float) Math.exp(-dt * 10));
            if (o.mode == STANDS) {
                model(s, o.x, o.y, o.z);
                burn(s, o.x, o.y + LongCandle.FOOT + LongCandle.WICK, o.z, o.shown, 1, t, true);
            }
        }
        if (Ours.TALE.flag("light.stands")) {
            double[] h = before();
            if (h != null && Math.hypot(h[0] - s.x, h[2] - s.z) < 90) {
                model(s, h[0], h[1], h[2]);
                burn(s, h[0], h[1] + LongCandle.FOOT + LongCandle.WICK, h[2], 1, 1.25f, t, true);
            }
        }
        for (Places.Place l : lamps()) if (burning(l)) lampLight(s, l, t);
    }

    /** The flame on what a friend carries. */
    static void friend(Stage s, int id, double[] tip) {
        Theirs o = I.theirs.get(id);
        if (o != null && o.mode == HELD) I.burn(s, tip[0], tip[1], tip[2], o.shown, 1, seconds(mc.theWorld), true);
    }

    /** Where it stands in Lord Hald's hall, by the wall, a little inside the door. */
    public static double[] before() {
        Places.Place h = Hoard.places().one("seat hald");
        return h == null ? null : new double[]{h.x + 13.5, h.y, h.z + 19};
    }

    private final Map<String, Pose> poses = new HashMap<String, Pose>();
    private int stood;
    private float stoodAt = -1;

    private void model(Stage s, double x, double y, double z) {
        if (stoodAt != s.time) {
            stoodAt = s.time;
            stood = 0;
        }
        String k = "" + stood++;
        Pose p = poses.get(k);
        if (p == null) poses.put(k, p = new Pose(LongCandle.model()));
        p.clear().settle();
        s.actors.add(new Stage.Actor(p).at(x, y + LongCandle.FOOT, z, 20));
    }

    private void inHand(Stage s, EntityPlayerSP p, float dt, double t) {
        float k = up * up * (3 - 2 * up), w = (float) (Feel.stride * Math.PI * 2), go = Feel.pace, gust = (float) Math.min(1, felt * 1.2);
        lean += (gust - lean) * (1 - (float) Math.exp(-dt * 6));
        double shake = lean * .008;
        float side = (float) (Math.sin(w) * .022 * go + Math.sin(s.time * 31) * shake), sink = (float) (-Math.abs(Math.sin(w)) * .022 * go + Math.sin(s.time * 1.7) * .006 + Math.sin(s.time * 37) * shake);
        float reach = (float) Math.sin(Math.PI * Math.min(1, bow)) * .5f;
        low.x = .25f + side - .05f * lean;
        low.y = -.86f + sink - (1 - k) * .9f - .04f * lean;
        low.z = -1.0f + .10f * lean - .45f * reach;
        low.az = -3 + (float) Math.sin(w) * 1.4f * go;
        low.el = 86 - 3 * go * (float) Math.sin(w * 2) + 6 * lean - 34 * reach;
        low.roll = 24;
        low.open = 0;
        high.set(low);
        float[] a = low.along();
        float up2 = .47f;
        high.x += a[0] * up2;
        high.y += a[1] * up2;
        high.z += a[2] * up2;
        rig.elbows(-.50, -1.15, -.05, .66, -1.1, .2);
        rig.held(s.hands, 0, LongCandle.model(), low, Rig.SIZE);
        rig.arm(s.hands, Sleeves.of(Mine.KIT.armour, 1), low, 1);
        rig.arm(s.hands, Sleeves.of(Mine.KIT.armour, -1), high, -1);
        double f = LongCandle.WICK * Rig.SIZE, wide = Hands.wide(s);
        double[] tip = Fight.turn(s, (low.x + a[0] * f) * wide, (low.y + a[1] * f) * wide, low.z + a[2] * f, new double[3]);
        burn(s, tip[0], tip[1], tip[2], shown, .62f, t, false);
        if (flame.lit && run() && Math.random() < dt * 40) Fx.mote("ember").at(tip[0], tip[1] + .05, tip[2]).going(Fx.spread(.3), .5, Fx.spread(.3)).size(.05, 0).colour(0xFFC060).glow(1.6, 1).life(.5);
        if (smoke > 0 && Math.random() < dt * 26) Fx.mote("smoke").at(tip[0], tip[1], tip[2]).going(Fx.spread(.06), .5, Fx.spread(.06)).size(.07, .16).colour(0xB8B4AE).glow(0, .5 * Math.min(1, smoke)).life(1.3);
    }

    private boolean run() {
        return speed > 4.6;
    }

    /** One flame on a wick, in the wind that is there, and the light it throws. big: how big it is at its biggest, against one that stands in a room. */
    private void burn(Stage s, double x, double y, double z, float size, float big, double t, boolean own) {
        if (size <= .01f) return;
        double[] w = Gale.way(x, z);
        double wind = w == null ? 0 : Gale.at(t, x, z), soon = w == null ? 0 : Gale.at(t + .9, x, z) * .28;
        double open = w == null || wind + soon < .02 ? 1 : open(mc.theWorld, x, y, z, w, !own);
        double push = Math.min(1.25, Math.max(wind, soon) * open * (own ? 1 : .35 + .65 * felt) + .06 * Math.sin(s.time * 2.3 + x) + .04 * Math.sin(s.time * 5.9));
        double dx = w == null ? 0 : w[0], dz = w == null ? 0 : w[2];
        if (!own) {
            // What we make ourselves by going.
            dx = dx * push - (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * 3.2;
            dz = dz * push - (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * 3.2;
        } else {
            dx *= push;
            dz *= push;
        }
        double flat = Math.hypot(dx, dz);
        if (flat > 1.3) {
            dx *= 1.3 / flat;
            dz *= 1.3 / flat;
            flat = 1.3;
        }
        float still = .9f + .1f * (float) (Math.sin(s.time * 11.3 + z) * Math.sin(s.time * 4.7)) - (float) Math.min(.35, wind * open * .3) * (float) Math.random();
        double high = (.16 + .30 * size) * big * (1 - .35 * Math.min(1, flat));
        int n = 7;
        for (int i = 0; i < n; i++) {
            float k = i / (float) (n - 1), q = k * k;
            double wave = Math.sin(s.time * 13 - k * 4 + z) * .018 * k * big;
            float wide = (.15f + .10f * size) * big * (float) (Math.pow(1 - k, .7) * (.55 + 1.5 * k) + .12);
            shines(s, !own, "dot", x + dx * high * (k * .8 + q * .6) + wave, y + high * k * (1 - .45 * Math.min(1, flat) * k), z + dz * high * (k * .8 + q * .6), wide * still,
                    .40f + .44f * (1 - k), .06f + .36f * (1 - k) * (1 - k), .9f, .95f + .75f * (1 - k));
        }
        shines(s, !own, "glow", x, y + high * .35, z, (.9f + 1.5f * size) * big * still, .62f, .24f, .34f * (.4f + .6f * size), 1.1f);
        float l = (.35f + .95f * size) * still;
        s.lamps.add(new Stage.Lamp(x, y + .25, z, .84f * l, .45f * l, .18f * l, 6 + 9 * size));
    }

    /** What is in our own hands is drawn that much nearer and smaller, which looks the same, so that no wall and no wing gets between us and it. */
    private static void shines(Stage s, boolean hand, String picture, double x, double y, double z, float size, float green, float blue, float alpha, float glow) {
        float k = hand ? .3f : 1;
        Stage.Mote m = new Stage.Mote(picture, s.x + (x - s.x) * k, s.y + (y - s.y) * k, s.z + (z - s.z) * k, size * k, 0, 1, green, blue, alpha, glow);
        m.held = hand;
        s.motes.add(m);
    }

    /** A bowl of fire as broad as a shield; and from far off, a light. */
    private void lampLight(Stage s, Places.Place l, double t) {
        double dx = l.x - s.x, dy = l.y - s.y, dz = l.z - s.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int seed = l.name.charAt(10) * 7;
        float still = .88f + .12f * (float) (Math.sin(s.time * 5.1 + seed) * Math.sin(s.time * 2.3 + seed));
        if (far > 30 && far < 900) {
            double k = (far - Math.min(4, far * .03)) / far;
            float in = (float) Math.min(1, (far - 30) / 30);
            s.motes.add(new Stage.Mote("dot", s.x + dx * k, s.y + (dy + .7) * k, s.z + dz * k, (float) Math.max(.6, far * .011), 0, 1, .62f, .2f, in, 5 * still));
            s.motes.add(new Stage.Mote("glow", s.x + dx * k, s.y + (dy + .7) * k, s.z + dz * k, (float) Math.max(3, far * .06), 0, 1, .48f, .12f, .55f * in * still, 2));
        }
        if (far > 90) return;
        double[] w = Gale.way(l.x, l.z);
        double push = w == null ? 0 : Gale.at(t, l.x, l.z) * .9, wx = w == null ? 0 : w[0] * push, wz = w == null ? 0 : w[2] * push;
        int many = far < 30 ? 13 : 7;
        for (int i = 0; i < many; i++) {
            double life = .5 + .35 * hash(seed, i, 1), q = s.time / life + hash(seed, i, 2), n = Math.floor(q), k = q - n, a = hash(seed + n, i, 3) * 6.283, out = Math.sqrt(hash(seed + n, i, 4)) * .2 * (1 - k * .7);
            float hot = (float) (1 - k), size = Math.round((.5 - .38 * k) * (.75 + .5 * hash(seed + n, i, 5)) * 16) / 16f;
            double lift = k * (.75 + .4 * hash(seed + n, i, 6)) * (1 - .5 * push);
            s.motes.add(new Stage.Mote("flame", l.x + Math.cos(a) * out + wx * k * 1.3, l.y + .05 + lift, l.z + Math.sin(a) * out + wz * k * 1.3, size, n % 2 == 0 ? 0 : 8, 1, .42f + .42f * hot * hot, .08f + .26f * hot * hot * hot, Math.min(1, hot * 2.2f), .9f + .75f * hot));
        }
        if (far < 34) s.lamps.add(new Stage.Lamp(l.x, l.y + .7, l.z, 1.35f * still, .70f * still, .27f * still, 11));
    }

    private static double hash(double a, int b, int c) {
        long h = (long) a * 374761393L + b * 668265263L + c * 1274126177L;
        h = (h ^ h >>> 13) * 1274126177L;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535.0;
    }

    private static void burst(double x, double y, double z, int many) {
        for (int i = 0; i < many; i++) Fx.mote("ember").at(x + Fx.spread(.1), y, z + Fx.spread(.1)).going(Fx.spread(1.1), .8 + Fx.R.nextDouble() * 1.6, Fx.spread(1.1)).size(.07, -.02).air(1.4, .8).colour(0xFFB850).glow(1.8, 1).life(.4 + Fx.R.nextDouble() * .5);
        Fx.lamp(x, y, z, 0xFFB050, 1.4, 8, .35);
    }
}
