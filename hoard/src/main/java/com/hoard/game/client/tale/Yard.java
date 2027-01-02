package com.hoard.game.client.tale;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Fight;
import com.hoard.game.client.Lords;
import com.hoard.game.client.Mine;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Garrison;
import com.hoard.rpg.story.Evening;
import com.hoard.rpg.story.Heard;
import com.hoard.rpg.story.People;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** An evening in the captain's hold, as one of us sees it who has their coat on: what they say, what they ask, and what there is to carry. */
public final class Yard implements Eyes.Prop {
    /** What the server says about us: see game.foe.Inside. */
    private static boolean blown, aside, now;
    private static String load = "";
    private static int asks = -1, asked = -1;
    private static int[] eyes = {};

    private static final Map<Integer, Folk.One> SOULS = new HashMap<Integer, Folk.One>();
    private static final List<Folk.One> HERE = new ArrayList<Folk.One>();
    private static final Set<String> HEARD = new HashSet<String>();
    private static Evening.Scene scene;
    private static int line, pause = 60, beat, told;
    private static boolean toldAway, toldTalk, jem;
    private static float carried;
    private static String shown = "", worn = "";

    private Yard() {
    }

    static void register() {
        Eyes.PROPS.add(new Yard());
        Wire.onClient("hold", t -> heard(t));
    }

    static void clear() {
        blown = aside = now = jem = false;
        load = "";
        asks = asked = -1;
        eyes = new int[0];
        SOULS.clear();
        HERE.clear();
        HEARD.clear();
        scene = null;
        pause = 60;
        worn = "";
    }

    private static void heard(NBTTagCompound t) {
        if (t.hasKey("wear")) {
            Fight.putAway();
            return;
        }
        if (t.hasKey("says")) {
            says(t.getInteger("id"), t.getString("says"));
            return;
        }
        blown = t.getBoolean("blown");
        aside = t.getBoolean("aside");
        now = t.getBoolean("now");
        load = t.getString("load");
        asks = t.getInteger("asks");
        if (asks < 0) asked = -1;
        eyes = t.getIntArray("eyes");
    }

    /** Whether we go about in there as one of them. */
    static boolean passes() {
        return Mine.KIT.armour.equals("coat") && !blown;
    }

    /** Near the captain's hold, as one of them, with nobody any the wiser: then whatever belongs to us keeps out of sight. */
    public static boolean hushed() {
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        Places.Place at = Hoard.places().one(Garrison.MARK);
        return p != null && at != null && passes() && !aside && !Ours.TALE.flag("felled.sorrel") && Math.hypot(p.posX - at.x, p.posZ - at.z) < 40;
    }

    /** What we have in our arms, or the last thing we had, and how much of it is to be seen. */
    public static String load() {
        return shown;
    }

    /** "water", "sack" or "coat", as it is held. */
    public static com.hoard.engine.model.Model model(String what) {
        return Props.of(what.equals("water") ? "bucket" : what.equals("coat") ? "folded coat" : "sack");
    }

    public static float carried() {
        return carried;
    }

    // ---- who is there

    private static Folk.One one(EntityFoe f) {
        Folk.One o = SOULS.get(f.getEntityId());
        if (o != null && o.lord.here()) {
            o.follow();
            return o;
        }
        People.Person who = People.of(f.face.isEmpty() ? "lord." + f.kind.id : f.face);
        Lords l = who == null ? null : Lords.of(f);
        if (l == null) return null;
        SOULS.put(f.getEntityId(), o = new Folk.One(who, l));
        return o;
    }

    private static boolean up(Folk.One o) {
        EntityFoe f = o.lord.foe();
        return !f.isDead && f.health01() > 0 && !f.knowsUs();
    }

    private static void says(int id, String what) {
        Entity e = Minecraft.getMinecraft().theWorld == null ? null : Minecraft.getMinecraft().theWorld.getEntityByID(id);
        if (!(e instanceof EntityFoe)) return;
        Folk.One o = one((EntityFoe) e);
        List<Heard> l = Evening.barks(what, o == null ? "hold.lad" : o.who.id);
        if (l.isEmpty()) return;
        if (o == null) {
            People.Person lad = People.of("hold.lad");
            Lords b = lad == null ? null : Lords.of((EntityFoe) e);
            if (b == null) return;
            o = new Folk.One(lad, b);
        }
        scene = null;
        pause = 70;
        Mutter.say(o, l.get((int) (Math.random() * l.size())), !what.equals("looks") && !what.equals("knows") && !what.equals("warm"));
    }

    // ---- every tick

    /** True if there is nothing else to be done just now. */
    static boolean tick(EntityPlayerSP p, boolean pressed, boolean free) {
        beat++;
        // Put on, and also when the game is begun again in the middle of it: one's hands are empty.
        if (!worn.equals(Mine.KIT.armour) && p.ticksExisted > 1) {
            worn = Mine.KIT.armour;
            if (worn.equals("coat")) Fight.putAway();
        }
        boolean away = Fight.sheathed() || Mine.KIT.bare(), talk = Hold.on();
        if (away != toldAway || talk != toldTalk || beat - told > 20) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("do", "guise");
            t.setBoolean("away", away);
            t.setBoolean("talking", talk);
            Wire.toServer("hold", t);
            toldAway = away;
            toldTalk = talk;
            told = beat;
        }
        Places.Place at = Hoard.places().one(Garrison.MARK);
        if (at == null || Math.hypot(p.posX - at.x, p.posZ - at.z) > 50) {
            HERE.clear();
            scene = null;
            return false;
        }
        HERE.clear();
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityFoe && !((EntityFoe) o).face.isEmpty()) {
            Folk.One s = one((EntityFoe) o);
            if (s != null && up(s)) HERE.add(s);
        }
        evening(p);
        if (!free) return false;
        if (asks >= 0 && now && asked != asks) {
            for (Folk.One o : HERE) if (o.lord.foe().getEntityId() == asks && p.getDistance(o.x, o.y, o.z) < 4.2) {
                asked = asks;
                Folk.talk(o);
                return true;
            }
        }
        return errands(p, at, pressed) || greet(p, pressed) || empty(p, at, pressed);
    }

    private static Folk.One of(String who) {
        for (Folk.One o : HERE) if (o.who.id.equals(who)) return o;
        return null;
    }

    private static boolean watched() {
        return eyes.length > 0;
    }

    /** They go on with what they were saying, for as long as they think nothing of us. */
    private static void evening(EntityPlayerSP p) {
        if (Hold.on()) return;
        Folk.One j = of("hold.jem");
        if (!jem && j != null && passes() && p.getDistance(j.x, j.y, j.z) < 4.5 && !Mutter.busy()) {
            jem = true;
            Mutter.say(j, Evening.barks(Ours.stage == 1 ? "pocket" : "coat", "hold.jem").get(0), false);
            return;
        }
        if (aside || asks >= 0) {
            scene = null;
            return;
        }
        if (watched()) {
            pause = Math.max(pause, 30);
            return;
        }
        if (Mutter.busy() || --pause > 0) return;
        if (scene == null) {
            pause = 15;
            scene = pick(p);
            line = 0;
            if (scene == null) return;
        }
        Heard h = scene.lines.get(line);
        Folk.One o = of(h.who);
        if (o == null || p.getDistance(o.x, o.y, o.z) > 13) {
            scene = null;
            return;
        }
        Mutter.say(o, h, false);
        pause = 6;
        if (++line >= scene.lines.size()) {
            HEARD.add(scene.name);
            scene = null;
            pause = 130 + (int) (Math.random() * 120);
        }
    }

    private static Evening.Scene pick(EntityPlayerSP p) {
        Evening.Scene best = null;
        double near = 99;
        boolean any = false;
        for (Evening.Scene s : Evening.scenes()) {
            if (!s.when.holds(Ours.TALE)) continue;
            double far = 0;
            for (Heard h : s.lines) {
                Folk.One o = of(h.who);
                far = Math.max(far, o == null ? 99 : p.getDistance(o.x, o.y, o.z) + (Math.abs(o.y - p.posY) > 7 ? 9 : 0));
            }
            // They have to be near each other too, or they would be shouting.
            if (far > 11 || !together(s)) continue;
            any = true;
            if (HEARD.contains(s.name) || far >= near) continue;
            near = far;
            best = s;
        }
        if (best == null && any && Math.random() < .02) HEARD.clear();
        return best;
    }

    private static boolean together(Evening.Scene s) {
        Folk.One a = of(s.lines.get(0).who);
        for (Heard h : s.lines) {
            Folk.One o = of(h.who);
            if (a == null || o == null || Math.hypot(a.x - o.x, a.z - o.z) > 9) return false;
        }
        return true;
    }

    private static boolean errands(EntityPlayerSP p, Places.Place at, boolean pressed) {
        if (aside || Ours.TALE.flag("felled.sorrel") || p.posY > at.y + 3) return false;
        double a = Math.toRadians(p.rotationYaw), lx = -Math.sin(a), lz = Math.cos(a), best = 9;
        Garrison.Errand what = null;
        for (Garrison.Errand e : Garrison.errands()) {
            if (Ours.TALE.flag(e.flag()) || !(load.isEmpty() || load.equals(e.load))) continue;
            double x = at.x + (load.isEmpty() ? e.fromX : e.toX), z = at.z + (load.isEmpty() ? e.fromZ : e.toZ);
            Folk.One davy = e.id.equals("coat") && !load.isEmpty() ? of("hold.davy") : null;
            if (davy != null) {
                x = davy.x;
                z = davy.z;
            }
            double s = Folk.score(p, x, at.y, z, lx, lz, load.isEmpty() ? 2.8 : 3);
            if (s < best) {
                best = s;
                what = e;
            }
        }
        boolean back = false;
        if (what == null && !load.isEmpty()) for (Garrison.Errand e : Garrison.errands()) if (e.load.equals(load) && Folk.score(p, at.x + e.fromX, at.y, at.z + e.fromZ, lx, lz, 2.5) < 9) {
            what = e;
            back = true;
        }
        if (what == null) return false;
        Glass.hint("{key.hoard.talk}  " + (back ? "Put it back" : load.isEmpty() ? what.takes : what.gives));
        if (!pressed) return true;
        p.swingItem();
        NBTTagCompound t = new NBTTagCompound();
        t.setString("do", back ? "back" : load.isEmpty() ? "take" : "give");
        t.setString("id", what.id);
        Wire.toServer("hold", t);
        return true;
    }

    /** Nobody walks about at home with a sword in his hand. */
    private static boolean empty(EntityPlayerSP p, Places.Place at, boolean pressed) {
        if (!passes() || aside || Mine.KIT.bare() || Fight.putDown() || Math.hypot(p.posX - at.x, p.posZ - at.z) > 27 || Ours.TALE.flag("met.sorrel")) return false;
        Glass.hint("{key.hoard.talk}  Put it away");
        if (pressed) Fight.putAway();
        return true;
    }

    /** One can talk to them, if one dares. */
    private static boolean greet(EntityPlayerSP p, boolean pressed) {
        if (!passes() || aside || !load.isEmpty()) return false;
        double a = Math.toRadians(p.rotationYaw), lx = -Math.sin(a), lz = Math.cos(a), best = 9;
        Folk.One near = null;
        for (Folk.One o : HERE) {
            if (o.who.small(Ours.TALE).isEmpty()) continue;
            double s = Folk.score(p, o.x, o.y, o.z, lx, lz, 2.8);
            if (s < best) {
                best = s;
                near = o;
            }
        }
        if (near == null) return false;
        boolean wants = near.lord.foe().getEntityId() == asks;
        Glass.hint("{key.hoard.talk}  Talk to " + near.who.called);
        if (pressed) {
            if (wants) Folk.talk(near);
            else Folk.chat(near);
        }
        return true;
    }

    // ---- what lies about

    private static final class Piece {
        final String look;
        final double dx, dz, up;
        final float yaw;
        final Garrison.Errand of;
        /** There before it is done, or after. */
        final boolean before, after;
        Pose pose;
        Stage.Actor actor;
        double y = Double.NaN;

        Piece(String look, double dx, double dz, double up, double yaw, String of, boolean before, boolean after) {
            this.look = look;
            this.dx = dx;
            this.dz = dz;
            this.up = up;
            this.yaw = (float) yaw;
            this.of = of == null ? null : Garrison.errand(of);
            this.before = before;
            this.after = after;
        }
    }

    private static final Piece[] PIECES = {
            new Piece("bucket", 6.4, 3.6, 0, 20, "sand", true, true),
            new Piece("sandbag", 1.5, 1.3, 0, 75, "sand", true, false),
            new Piece("sandbag wet", 1.5, 1.3, 0, 75, "sand", false, true),
            new Piece("strings", 2, 3, 0, 8, "strings", true, false),
            new Piece("strings bare", 2, 3, 0, 8, "strings", false, true),
            new Piece("sacks", -7.6, -8, 0, 30, null, true, true),
            new Piece("hatch", Garrison.HATCHES[0][0], Garrison.HATCHES[0][1], 0, 0, null, true, true),
            new Piece("hatch", Garrison.HATCHES[1][0], Garrison.HATCHES[1][1], 0, 90, null, true, true),
            new Piece("sack", Garrison.HATCHES[0][0], Garrison.HATCHES[0][1], .2, 20, "hatch", false, true),
            new Piece("hung coat", 0, -7.68, .9, 0, "coat", true, false),
    };
    /** Which lid is being rattled, and for how long yet. */
    private static final float[] RATTLES = {0, 0}, OPEN = {0, 0};

    /** Somebody has gone down through one, or is about to come up. */
    public static void lid(int which, boolean open, float seconds) {
        (open ? OPEN : RATTLES)[which] = seconds;
    }

    private static float last;

    @Override
    public void set(Stage s, float partial) {
        float dt = Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        if (!load.isEmpty()) shown = load;
        carried = Math.max(0, Math.min(1, carried + (load.isEmpty() ? -dt * 4 : dt * 3)));
        Places.Place at = Hoard.places().one(Garrison.MARK);
        if (at == null || Ours.TALE.step("road") == 0) return;
        double far = Math.hypot(at.x - s.x, at.z - s.z);
        if (far > 80) return;
        for (int i = 0; i < 2; i++) {
            RATTLES[i] = Math.max(0, RATTLES[i] - dt);
            OPEN[i] = Math.max(0, OPEN[i] - dt);
        }
        int lid = 0;
        for (Piece p : PIECES) {
            boolean hatch = p.look.equals("hatch");
            int nth = hatch ? lid++ : -1;
            boolean done = p.of != null && Ours.TALE.flag(p.of.flag());
            if (p.of != null && !(done ? p.after : p.before)) continue;
            // What we have in our arms does not stand there as well.
            if (!done && (p.look.equals("bucket") && load.equals("water") || p.look.equals("hung coat") && load.equals("coat"))) continue;
            double x = at.x + p.dx, z = at.z + p.dz;
            if (Double.isNaN(p.y)) {
                if (far > 50) continue;
                p.y = p.up > .5 ? at.y : Ways.floor(Minecraft.getMinecraft().theWorld, x, at.y + .7, z, 2);
            }
            if (p.actor == null) {
                p.pose = new Pose(Props.of(p.look)).clear().settle();
                p.actor = new Stage.Actor(p.pose);
            }
            if (hatch) {
                float r = RATTLES[nth], o = OPEN[nth];
                p.pose.clear().turn("lid", o > 0 ? 104 * Math.min(1, o * 5) : r > 0 ? 5 + 7 * Math.abs(Math.sin(r * 31)) : 0, 0, 0).settle();
            }
            p.actor.at(x, p.y + p.up, z, p.yaw);
            p.actor.gone = (float) Math.max(0, Math.min(1, (far - 70) / 9));
            s.actors.add(p.actor);
        }
    }
}
