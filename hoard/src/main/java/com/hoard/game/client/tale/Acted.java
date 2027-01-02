package com.hoard.game.client.tale;

import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Hero;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.cast.Roster;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Big;
import com.hoard.engine.glass.Inks;
import com.hoard.engine.glass.Letters;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Air;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Mine;
import com.hoard.game.client.Music;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Who;
import com.hoard.game.client.roam.Stuff;
import com.hoard.game.client.ui.Curtain;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.client.ui.Show;
import com.hoard.game.client.ui.Window;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Foe;
import com.hoard.rpg.Lord;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;
import com.hoard.rpg.glass.Herald;
import com.hoard.rpg.story.People;
import com.hoard.rpg.story.Scene;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays a {@link Scene}. Whoever does anything in it is an actor of its own who takes the place of the real one for so long, beginning where
 * that one stands; so nothing that happens here happens to anybody.
 */
public final class Acted implements Hold.Scene {
    private final Scene scene;
    private final int id;
    private float t, skip;
    private int next;
    private boolean told;

    /** One of several pictures in something longer, which says itself when this one is over and how dark it is. */
    private boolean part;

    /** Null if it cannot be read: nobody is to miss the rest for the sake of one picture. */
    static Acted part(String scene) {
        try {
            Acted a = new Acted(Scene.of(scene), 0);
            a.part = true;
            return a;
        } catch (RuntimeException e) {
            Hoard.LOG.error("no scene", e);
            return null;
        }
    }

    private Acted(Scene scene, int id) {
        this.scene = scene;
        this.id = id;
    }

    static void listen() {
        Wire.onClient("scene", n -> begin(n.getString("scene"), n.getInteger("id")));
    }

    /** One that nobody but us sees, and that changes nothing. A name in words/scenes, or the words themselves. */
    public static void play(String scene) {
        begin(scene, 0);
    }

    private static void begin(String scene, int id) {
        Hold.Scene was = Hold.now();
        // Whoever is saying something is let finish.
        if (was instanceof Talk && ((Talk) was).going()) {
            Ours.then(() -> begin(scene, id));
            return;
        }
        if (was instanceof Acted) ((Acted) was).done();
        if (Show.now() != null) Show.open(null);
        try {
            Hold.take(new Acted(Scene.of(scene), id));
        } catch (RuntimeException e) {
            Hoard.LOG.error("no scene", e);
            seen(id);
        }
    }

    private static void seen(int id) {
        if (id == 0) return;
        NBTTagCompound n = new NBTTagCompound();
        n.setInteger("id", id);
        Wire.toServer("seen", n);
    }

    /** It has come to what it is about, and the country may do its part of it. */
    private void tell(String what) {
        if (id == 0) return;
        NBTTagCompound n = new NBTTagCompound();
        n.setInteger("id", id);
        Wire.toServer(what, n);
    }

    // ---- those who are in it

    private static final class Player {
        final String name;
        Role role;
        Stage.Actor actor;
        final Motion m = new Motion();
        double x, y, z, goX, goZ;
        float yaw, home, pace, scale = 1, mouth;
        boolean walks;
        Scene.Where looks;
        Stage.Actor real;
        /** When he came on, and whether he is getting up again. */
        float since;
        boolean rises;

        Player(String name) {
            this.name = name;
        }

        double eyes() {
            float[] e = actor.pose.model.marks.containsKey("eyes") ? actor.pose.mark("eyes") : null;
            return y + (e != null && e[1] > .2f ? e[1] : actor.pose.model.has("head") ? actor.pose.point("head", 0, 4, 0)[1] : 1.5) * scale;
        }
    }

    private final Map<String, Player> cast = new LinkedHashMap<String, Player>();
    private final java.util.Set<String> hidden = new java.util.HashSet<String>();
    private double ox, oy, oz;
    private float oyaw;
    private boolean placed;

    private static EntityPlayerSP me() {
        return Minecraft.getMinecraft().thePlayer;
    }

    private static Role role(String kind) {
        if (kind.equals("us")) return Hero.of(Mine.KIT.armour, "none", "none");
        if (kind.equals("dragon")) return Roles.of(com.hoard.game.client.Pup.kind());
        if (!kind.equals("me")) return Roles.of(kind.replace('/', ' ').replace('_', ' '));
        Weapon w = Weapons.of(Mine.KIT.hand[Mine.KIT.held] == null ? "squire" : Mine.KIT.hand[Mine.KIT.held]);
        return Hero.of(Mine.KIT.armour, w.family.name().toLowerCase(java.util.Locale.ROOT), w.id);
    }

    /** Whoever is called for and is not on yet comes on where the real one is. */
    private Player player(String who, String kind) {
        Player p = cast.get(who);
        if (p != null) return p;
        p = new Player(who);
        p.since = t;
        // Only a thing: one of those one can touch, or of those that lie about by the road.
        Model thing = kind == null ? null : kind.startsWith("thing.") ? Props.of(kind.substring(6)) : kind.startsWith("stuff.") ? Stuff.of(kind.substring(6)) : null;
        p.role = thing != null ? null : role(kind == null ? who : kind);
        p.actor = new Stage.Actor(thing != null ? new Pose(thing).clear().settle() : new Pose(p.role.model()));
        String foe = (kind == null ? who : kind).replace('_', ' ');
        if (Foe.known(foe)) p.scale = Foe.of(foe).scale;
        p.actor.scale = p.scale;
        p.m.seed = who.hashCode();
        p.m.grounded = true;
        final Player q = p;
        p.m.ground = (right, ahead) -> {
            double a = Math.toRadians(q.yaw);
            return q.m.mood != Motion.STAND ? 0 : Ways.step(Minecraft.getMinecraft().theWorld, q.x - Math.sin(a) * ahead * q.scale - Math.cos(a) * right * q.scale, q.y, q.z + Math.cos(a) * ahead * q.scale - Math.sin(a) * right * q.scale);
        };
        p.x = ox;
        p.y = oy;
        p.z = oz;
        p.yaw = oyaw;
        if (who.equals("me") && me() != null) {
            p.x = me().posX;
            p.y = me().posY;
            p.z = me().posZ;
            p.yaw = me().rotationYaw;
        } else {
            Folk.One o = one(who);
            Who f = o == null ? Who.of(who.replace('_', ' '), ox, oz) : null;
            if (o != null) {
                p.x = o.x;
                p.y = o.y;
                p.z = o.z;
                p.yaw = o.yaw;
                p.m.mood = o.motion.mood;
                p.m.moodIn = o.motion.moodIn;
                p.m.time = o.motion.time;
            } else if (f != null) {
                p.x = f.x;
                p.y = f.y;
                p.z = f.z;
                p.yaw = f.yaw;
                p.m.mood = f.motion.mood;
                p.m.moodIn = f.motion.moodIn;
                p.m.time = f.motion.time;
                p.m.bare = f.motion.bare;
                p.m.lost = f.motion.lost;
                p.m.extra = f.motion.extra;
            }
        }
        p.home = p.yaw;
        if (p.role != null) p.role.pose(p.actor.pose, p.m);
        cast.put(who, p);
        return p;
    }

    private static Folk.One one(String who) {
        for (Folk.One o : Folk.here()) if (o.who.id.equals(who)) return o;
        return null;
    }

    /** x y z, which way he faces and how high his eyes are above his feet. */
    private double[] stands(String who) {
        if (who.equals("here")) return new double[]{ox, oy, oz, oyaw, 1.6};
        Player p = cast.get(who);
        if (p != null) return new double[]{p.x, p.y, p.z, p.yaw, p.eyes() - p.y};
        if (who.equals("me") && me() != null) return new double[]{me().posX, me().posY, me().posZ, me().rotationYaw, me().getEyeHeight()};
        Folk.One o = one(who);
        if (o != null) return new double[]{o.x, o.y, o.z, o.yaw, o.eyes() - o.y};
        Who f = Who.of(who.replace('_', ' '), ox, oz);
        if (f != null) {
            float[] e = f.actor.pose.model.marks.containsKey("eyes") ? f.actor.pose.mark("eyes") : null;
            return new double[]{f.x, f.y, f.z, f.yaw, (e == null ? 1.5 : e[1]) * f.actor.scale};
        }
        return new double[]{ox, oy, oz, oyaw, 1.6};
    }

    /** Where that is now. eye: a place nobody gave a height is as high as the eyes there, and not the floor. */
    private double[] at(Scene.Where w, boolean eye) {
        double[] s = stands(w.who);
        double a = Math.toRadians(s[3]), up = w.eyes ? s[4] + w.up : w.high ? w.up : eye ? s[4] : 0;
        return new double[]{s[0] - Math.sin(a) * w.ahead - Math.cos(a) * w.right, s[1] + up, s[2] + Math.cos(a) * w.ahead - Math.sin(a) * w.right};
    }

    private static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private void act(Player p, String name) {
        if (p.role == null) return;
        Act a = Roster.act(p.role, name);
        if (a == null) a = Roles.act(p.name, name);
        if (p.m.act != null) {
            p.m.was = p.m.act;
            p.m.wasTime = p.m.actTime;
            p.m.wasLeft = 1;
        }
        p.m.act = a;
        p.m.actTime = 0;
    }

    private static int mood(String s) {
        if (s.equals("chair")) return Motion.CHAIR;
        String[] all = {"stand", "sit", "sleep", "eat", "talk", "dance", "cower", "dead", "flat", "sing", "lead", "haul", "carry", "table", "yield"};
        for (int i = 0; i < all.length; i++) if (all[i].equals(s)) return i;
        return 0;
    }

    private void frame(Player p, float dt) {
        Motion m = p.m;
        m.time += dt;
        if (p.rises && (m.moodIn -= dt * 2.5f) <= 0) {
            p.rises = false;
            m.mood = Motion.STAND;
        }
        m.moodIn = p.rises ? m.moodIn : Math.min(1, m.moodIn + dt * 2.5f);
        if (p.walks) {
            double dx = p.goX - p.x, dz = p.goZ - p.z, far = Math.sqrt(dx * dx + dz * dz), step = Math.min(far, p.pace * dt);
            if (far < .05) {
                p.walks = false;
                m.forward = 0;
            } else {
                p.home = yaw(dx, dz);
                p.x += dx / far * step;
                p.z += dz / far * step;
                m.walked += step / p.scale;
                m.forward = p.pace / p.scale;
                if (p.role != null) {
                    double f = Ways.floor(Minecraft.getMinecraft().theWorld, p.x, p.y + 1, p.z, 4);
                    p.y += (f - p.y) * Math.min(1, dt * 12);
                }
            }
        }
        float was = p.yaw, turn = MathHelper.wrapAngleTo180_float(p.home - p.yaw);
        p.yaw += MathHelper.clamp_float(turn * Math.min(1, dt * 5), -dt * 220, dt * 220);
        m.turning = dt > 0 ? (p.yaw - was) / dt : 0;
        float look = 0, down = 0;
        if (p.looks != null) {
            double[] to = at(p.looks, true);
            look = MathHelper.wrapAngleTo180_float(yaw(to[0] - p.x, to[2] - p.z) - p.yaw);
            look = Math.abs(look) > 100 ? 0 : MathHelper.clamp_float(look, -70, 70);
            down = (float) -Math.toDegrees(Math.atan2(to[1] - p.eyes(), Math.max(.6, Math.hypot(to[0] - p.x, to[2] - p.z))));
        }
        m.lookYaw += (look - m.lookYaw) * Math.min(1, dt * 5);
        m.lookPitch += (MathHelper.clamp_float(down, -45, 45) - m.lookPitch) * Math.min(1, dt * 5);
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
        m.mouth += (p.mouth - m.mouth) * Math.min(1, dt * 22);
        p.mouth = 0;
        p.actor.at(p.x, p.y, p.z, p.yaw);
        if (p.role != null) p.role.pose(p.actor.pose, m);
        m.felt.clear();
    }

    // ---- the eye

    /** What is being looked at, and since when. */
    private Scene.Step shot, before;
    private float since, moves;
    private final Camera from = new Camera();
    private int side;
    private Camera last;
    private double farX, farZ;
    private float waited;
    private boolean holds;

    private Camera eye(Scene.Step s, float age) {
        Camera c = new Camera();
        if (s.verb.equals("cam") || s.verb.equals("go")) {
            double[] a = at(new Scene.Where(s.head), true), b = at(s.where("to"), true);
            c.at(a[0], a[1], a[2]).towards(b[0], b[1], b[2]);
            c.fov = s.number("fov", 50);
            return c;
        }
        String how = s.word(0), who = s.word(1);
        double[] w = stands(who);
        double k = Math.max(.5, w[4] / 1.5), a = Math.toRadians(w[3]), fx = -Math.sin(a), fz = Math.cos(a), rx = -fz, rz = fx;
        if (how.equals("over") || how.equals("two")) {
            double[] v = stands(s.word(2));
            double dx = v[0] - w[0], dz = v[2] - w[2], d = Math.max(.5, Math.sqrt(dx * dx + dz * dz));
            dx /= d;
            dz /= d;
            double rX = -dz, rZ = dx;
            if (how.equals("over")) {
                if (side == 0) side = s.head.contains("left") ? -1 : 1;
                double back = 1.5 * k, out = .62 * k * side;
                back = Math.max(.9 * k, Math.min(back, Camera.clear(w[0], w[1] + w[4], w[2], w[0] - dx * back + rX * out, w[1] + w[4] + .2 * k, w[2] - dz * back + rZ * out)));
                c.at(w[0] - dx * back + rX * out, w[1] + w[4] + .2 * k, w[2] - dz * back + rZ * out).towards(v[0] - rX * out * .25, v[1] + v[4] - .1, v[2] - rZ * out * .25);
                c.fov = s.number("fov", 44);
            } else {
                double mx = w[0] + dx * d / 2, mz = w[2] + dz * d / 2, my = (w[1] + w[4] + v[1] + v[4]) / 2, off = d * .95 + 1.6 * Math.max(1, k);
                if (side == 0) side = s.head.contains("left") ? -1 : s.head.contains("right") ? 1 : Camera.clear(mx, my, mz, mx + rX * off, my, mz + rZ * off) >= Camera.clear(mx, my, mz, mx - rX * off, my, mz - rZ * off) - .2 ? 1 : -1;
                off = Math.max(1.5, Math.min(off, Camera.clear(mx, my, mz, mx + rX * off * side, my, mz + rZ * off * side)));
                c.at(mx + rX * off * side, my - .25, mz + rZ * off * side).towards(mx, my - .18, mz);
                c.fov = s.number("fov", 46);
            }
            return c;
        }
        // Of one alone: from before him, to whichever side there is room.
        double far = how.equals("face") ? 1.75 * k + .35 : how.equals("low") ? 2.7 * k : how.equals("wide") ? 9 * k : 4.3 * k;
        double up = how.equals("face") ? w[4] + .03 : how.equals("low") ? .42 * k : how.equals("wide") ? w[4] + 1.6 * k : w[4] * .62, aim = how.equals("face") ? w[4] - .1 * k : how.equals("low") ? w[4] * .86 : w[4] * .62;
        double turn = Math.toRadians(how.equals("face") ? 24 : how.equals("low") ? 16 : 20);
        if (side == 0) {
            double best = -1;
            for (int i = -1; i <= 1; i += 2) {
                double[] e = out(w, fx, fz, rx, rz, turn * i, far, up);
                double free = Camera.clear(w[0], w[1] + Math.max(up, .6), w[2], e[0], e[1], e[2]);
                if (free > best + .1) {
                    best = free;
                    side = i;
                }
            }
            if (s.head.contains("left")) side = -1;
            if (s.head.contains("right")) side = 1;
        }
        double[] e = out(w, fx, fz, rx, rz, turn * side, far, up);
        double free = Camera.clear(w[0], w[1] + Math.max(up, .6), w[2], e[0], e[1], e[2]);
        // Nearer and nearer, so slowly that nobody sees it; the face stands to one side of the picture.
        far = Math.max(.8 * k, Math.min(far, free)) * (1 - Math.min(.12, age * .014));
        e = out(w, fx, fz, rx, rz, turn * side, far, up);
        double off = how.equals("face") ? .24 * k * side : 0;
        c.at(e[0], e[1], e[2]).towards(w[0] - rx * off, w[1] + aim, w[2] - rz * off);
        c.fov = s.number("fov", how.equals("low") ? 54 : 44);
        return c;
    }

    /** We stand where we stood when it began, and that may be right before the glass: then it is done without us, unless it is us that it is about. */
    private void clear(Stage s, Camera c) {
        Player p = cast.get("me");
        if (p == null || shot.head.contains("me")) return;
        double dx = p.x - c.x, dz = p.z - c.z, d = Math.hypot(dx, dz), yaw = Math.toRadians(c.yaw);
        if (d < .9 || d < 3.4 && (-dx * Math.sin(yaw) + dz * Math.cos(yaw)) / d > .8) s.actors.remove(p.actor);
    }

    private static double[] out(double[] w, double fx, double fz, double rx, double rz, double turn, double far, double up) {
        return new double[]{w[0] + (fx * Math.cos(turn) + rx * Math.sin(turn)) * far, w[1] + up, w[2] + (fz * Math.cos(turn) + rz * Math.sin(turn)) * far};
    }

    // ---- light, and the rest of it

    private static final class Lit {
        Scene.Where at;
        int colour;
        float much, reach, now;
        boolean out;
    }

    private final Map<String, Lit> lamps = new HashMap<String, Lit>();
    private float dark, darkTo, darkRate = 2, flames, flamesTo, flamesRate = 1, grey, greyTo, shake;
    private boolean music;

    // ---- words

    private String line, by, voice;
    private String big, under;
    /** Whom a scene announced last, and when. */
    static String named;
    static int namedAt;
    private Lord lord;
    private float lineAt, lineFor, cardAt, cardFor;
    private int letters;

    private static String name(String who) {
        for (Lord l : Lord.values()) if (l.id.equals(who)) return l.name;
        People.Person p = People.of(who);
        return p == null ? "" : p.name;
    }

    // ---- what the lines do

    private void does(Scene.Step s, boolean hurried) {
        String w = s.word(0);
        float in = Math.max(.05f, s.number("within", s.number("for", .6f)));
        switch (s.verb) {
            case "at": {
                // The last three may be numbers; the rest is the name of the mark.
                int n = s.head.size();
                while (n > 0 && s.head.size() - n < 3 && s.head.get(n - 1).matches("-?\\d+(\\.\\d+)?") && Hoard.places().one(String.join(" ", s.head.subList(0, n))) == null) n--;
                Places.Place p = Hoard.places().one(String.join(" ", s.head.subList(0, n)));
                if (p == null) {
                    Hoard.LOG.warn("a scene is at " + s.head + ", and that is nowhere");
                    break;
                }
                double[] d = new double[3];
                for (int i = n; i < s.head.size(); i++) d[i - n] = Double.parseDouble(s.head.get(i));
                oyaw = p.yaw;
                double a = Math.toRadians(oyaw);
                ox = p.x - Math.sin(a) * d[0] - Math.cos(a) * d[1];
                oz = p.z + Math.cos(a) * d[0] - Math.sin(a) * d[1];
                oy = p.y + d[2];
                break;
            }
            case "shot": case "cam": case "go":
                if (s.verb.equals("shot")) for (int i = 1; i < s.head.size(); i++) if (s.head.get(i).equals("me")) player("me", null);
                // Straight on from a shot nobody has had a frame of yet: that is where it sets out from.
                if (shot != null && since == 0) last = eye(shot, 0);
                if (last != null) from.at(last.x, last.y, last.z);
                if (last != null) {
                    from.yaw = last.yaw;
                    from.pitch = last.pitch;
                    from.fov = last.fov;
                }
                before = shot;
                shot = s;
                since = 0;
                side = 0;
                moves = s.verb.equals("go") && last != null ? Math.max(.05f, s.number("within", s.lasts)) : 0;
                break;
            case "own": shot = null; since = 0; break;
            case "cast": {
                Player p = player(w, s.after("as", null));
                if (s.has("at")) {
                    double[] to = at(s.where("at"), false);
                    p.x = to[0];
                    p.z = to[2];
                    // On whatever there is to stand on, unless it says how high.
                    p.y = s.where("at").high ? to[1] : Ways.floor(Minecraft.getMinecraft().theWorld, to[0], to[1], to[2], 4);
                    p.yaw = p.home = oyaw;
                    p.walks = false;
                    p.m.forward = 0;
                }
                if (s.has("facing")) {
                    double[] to = at(s.where("facing"), false);
                    p.yaw = p.home = yaw(to[0] - p.x, to[2] - p.z);
                }
                hidden.remove(w);
                break;
            }
            case "gone": cast.remove(w); break;
            case "hide": hidden.add(w); cast.remove(w); break;
            case "walk": {
                Player p = player(w, null);
                double[] to = at(s.has("to") ? s.where("to") : s.where("at"), false);
                p.goX = to[0];
                p.goZ = to[2];
                double far = Math.hypot(p.goX - p.x, p.goZ - p.z);
                p.pace = (float) (s.has("for") || s.has("within") ? far / in : 1.25 * p.scale);
                p.walks = true;
                // Whoever carries something goes on carrying it.
                if (p.m.mood != Motion.CARRY && p.m.mood != Motion.HAUL && p.m.mood != Motion.LEAD) p.m.mood = Motion.STAND;
                break;
            }
            case "turn": {
                Player p = player(w, null);
                double[] to = at(s.where("to"), false);
                p.home = yaw(to[0] - p.x, to[2] - p.z);
                break;
            }
            case "look": player(w, null).looks = s.where("to"); break;
            case "act": act(player(w, null), s.word(1)); break;
            case "mood": {
                Player p = player(w, null);
                int mood = mood(s.word(1));
                p.rises = mood == Motion.STAND && p.m.mood != mood;
                if (p.rises) break;
                p.m.mood = mood;
                // Whoever has only just come on was sitting there already.
                p.m.moodIn = t - p.since < .05f ? 1 : 0;
                break;
            }
            case "body": {
                // What each kind has of its own: see Motion.
                Player p = player(w, null);
                for (int i = 1; i + 1 < s.head.size(); i += 2) {
                    float n = Float.parseFloat(s.head.get(i + 1));
                    switch (s.head.get(i)) {
                        case "extra": p.m.extra = n; break;
                        case "lost": p.m.lost = (int) n; break;
                        case "bare": p.m.bare = n; break;
                        case "size": p.actor.scale = p.scale = n; break;
                        default: break;
                    }
                }
                break;
            }
            case "dark":
                darkTo = Float.parseFloat(w);
                darkRate = 1 / in;
                break;
            case "grey": greyTo = Float.parseFloat(w); break;
            case "flames":
                flamesTo = 1 - Float.parseFloat(w);
                flamesRate = 1 / in;
                break;
            case "lamp": {
                Lit l = new Lit();
                l.at = s.where("at");
                l.colour = Integer.parseInt(s.after("colour", "ffb060"), 16);
                l.much = s.number("much", 1.4f);
                l.reach = s.number("reach", 8);
                if (l.at != null) lamps.put(s.after("as", "lamp " + s.at), l);
                break;
            }
            case "unlit": if (lamps.containsKey(w)) lamps.get(w).out = true; break;
            case "silence":
                if (hurried) break;
                Music.duck(Float.parseFloat(w), 0);
                Air.still(Float.parseFloat(w));
                break;
            case "music":
                if (w.startsWith("lord.")) Music.boss(w.substring(5));
                else {
                    Music.only(w.equals("none") ? null : w);
                    music = !w.equals("none");
                }
                break;
            case "now":
                tell("now");
                break;
            case "sound": {
                if (hurried) break;
                float vol = s.number("vol", 1), pitch = s.number("pitch", 1);
                if (!s.has("at")) Noises.near(w, vol, pitch);
                else {
                    // Heard from where the picture is taken, not from where we stand.
                    double[] at = at(s.where("at"), true);
                    Noises.at(w, at[0], at[1], at[2], Math.max(vol, 2), pitch);
                }
                break;
            }
            case "say":
                line = s.said.get(0);
                by = s.said.size() > 1 ? s.said.get(1) : name(w);
                voice = w;
                lineAt = s.at;
                lineFor = s.lasts == 0 ? Scene.reading(line) : Math.max(s.lasts, Scene.reading(line) * .6f);
                letters = 0;
                break;
            case "title": case "word":
                lord = s.verb.equals("title") ? Lord.of(w) : null;
                if (lord != null) {
                    named = lord.id;
                    namedAt = com.hoard.game.client.Client.ticks();
                }
                big = lord != null || s.said.isEmpty() ? "" : s.said.get(0);
                under = s.said.size() > 1 ? s.said.get(1) : "";
                cardAt = s.at;
                cardFor = Math.max(3.2f, s.lasts);
                if (lord != null && !hurried) Noises.near("music.herald." + lord.house.name().toLowerCase(java.util.Locale.ROOT), 1, 1);
                break;
            case "shake": shake = Math.max(shake, Float.parseFloat(w)); break;
            case "leave": {
                double[] to = at(s.where("to"), true);
                EntityPlayerSP p = me();
                p.rotationYaw = p.prevRotationYaw = yaw(to[0] - p.posX, to[2] - p.posZ);
                p.rotationPitch = p.prevRotationPitch = (float) -Math.toDegrees(Math.atan2(to[1] - p.posY - p.getEyeHeight(), Math.hypot(to[0] - p.posX, to[2] - p.posZ)));
                break;
            }
            default: break;
        }
    }

    // ---- every frame

    @Override
    public void look(Stage s, float step) {
        if (!placed) {
            placed = true;
            ox = me().posX;
            oy = me().posY;
            oz = me().posZ;
            oyaw = me().rotationYaw;
        }
        boolean hurried = skip > .4f;
        skip = !part && Keyboard.isKeyDown(Keyboard.KEY_SPACE) && Minecraft.getMinecraft().currentScreen == null ? skip + step : 0;
        float dt = step * (hurried ? 7 : 1);
        if (!holds) t += dt;
        while (next < scene.steps.size() && scene.steps.get(next).at <= t) does(scene.steps.get(next++), hurried);
        for (Player p : new ArrayList<Player>(cast.values())) {
            if (line != null && p.name.equals(voice)) speak(p);
            frame(p, dt);
            s.actors.add(p.actor);
            if (p.real == null) p.real = real(p.name);
            if (p.real != null) s.actors.remove(p.real);
        }
        for (String h : hidden) {
            Stage.Actor a = real(h);
            if (a != null) s.actors.remove(a);
        }
        // Within something longer there is nobody but who was asked for: it is another day by then.
        if (part) for (Folk.One o : Folk.here()) s.actors.remove(o.actor);
        if (part || hidden.contains("dragon")) com.hoard.game.client.Pup.away(s);
        float end = part ? 1e6f : scene.long_ - Scene.BACK, k = t < end ? 1 : 1 - Camera.smooth((t - end) / (Scene.BACK * .9f));
        since += dt;
        if (shot != null) {
            Camera c = eye(shot, since);
            if (moves > 0 && since < moves) {
                float e = Camera.smooth(since / moves);
                Camera m = new Camera();
                m.at(from.x + (c.x - from.x) * e, from.y + (c.y - from.y) * e, from.z + (c.z - from.z) * e);
                m.yaw = from.yaw + MathHelper.wrapAngleTo180_float(c.yaw - from.yaw) * e;
                m.pitch = from.pitch + (c.pitch - from.pitch) * e;
                m.fov = from.fov + (c.fov - from.fov) * e;
                c = m;
            }
            c.yaw += (float) Math.sin(t * .5) * .4f;
            c.pitch += (float) Math.sin(t * .37) * .28f;
            last = c;
            clear(s, c);
            // Into it and out of it over our own eyes, unless that would be a flight across the country.
            double far = Math.hypot(c.x - s.x, c.z - s.z);
            float in = before == null && t < end && !part ? Camera.smooth(since / .7f) : 1;
            if (far > 24) c.ease(s, t < end ? 1 : k > .5f ? 1 : 0);
            else c.ease(s, Math.min(in, k));
            if (far > 24 && t > end) s.dark = Math.max(s.dark, 1 - Math.abs(k - .5f) * 2);
            // A long way off it is dark until there is something to see.
            boolean jump = Math.hypot(c.x - farX, c.z - farZ) > 40;
            farX = c.x;
            farZ = c.z;
            if (jump && far > 40 && !Eyes.shut && !part) {
                holds = true;
                waited = 0;
            }
            if (holds) {
                waited += step;
                s.dark = 1;
                if (waited > .05f && (Eyes.built() || waited > 2)) holds = false;
            }
            s.hands.clear();
            s.roll = s.hurt = s.punch = 0;
            if (shot.verb.equals("shot") && shot.word(0).equals("face") && t < end) {
                // A candle's worth from beside the eye, as in a talk.
                double[] w = stands(shot.word(1));
                double lx = c.x - w[0], lz = c.z - w[2], n = Math.max(1, w[4] / 1.5);
                s.lamps.add(new Stage.Lamp(w[0] + lx * .75 - lz * .45, c.y + .5, w[2] + lz * .75 + lx * .45, .34f, .25f, .17f, (float) (3.4 * n)));
            }
        }
        s.bars = Math.max(s.bars, Math.min(k, Math.min(1, t * 1.6f)) * .75f);
        dark += MathHelper.clamp_float(darkTo - dark, -dt * darkRate, dt * darkRate);
        flames += MathHelper.clamp_float(flamesTo - flames, -dt * flamesRate, dt * flamesRate);
        grey += MathHelper.clamp_float(greyTo - grey, -dt, dt);
        if (t > end) {
            // What ends in the dark leaves it to whatever comes after.
            if (darkTo < 1) dark = Math.min(dark, k);
            flames = Math.min(flames, k);
            grey = Math.min(grey, k);
        }
        s.dark = Math.max(s.dark, dark);
        s.hush = Math.max(s.hush, flames);
        s.grey = grey;
        for (java.util.Iterator<Lit> i = lamps.values().iterator(); i.hasNext(); ) {
            Lit l = i.next();
            l.now += MathHelper.clamp_float((l.out || t > end ? 0 : 1) - l.now, -dt * 1.5f, dt * 2);
            if (l.out && l.now <= 0) {
                i.remove();
                continue;
            }
            double[] at = at(l.at, false);
            float n = l.much * l.now * (.94f + .06f * (float) Math.sin(t * 11));
            s.lamps.add(new Stage.Lamp(at[0], at[1], at[2], (l.colour >> 16 & 255) / 255f * n, (l.colour >> 8 & 255) / 255f * n, (l.colour & 255) / 255f * n, l.reach));
        }
        if (shake > 0) {
            float h = shake * shake * 2.2f * com.hoard.game.client.Feel.shake;
            s.yaw += (float) (Math.sin(t * 47) + Math.sin(t * 31.7)) * h;
            s.pitch += (float) (Math.sin(t * 53 + 2) + Math.sin(t * 37)) * h * .7f;
            shake = Math.max(0, shake - dt * .9f);
        }
    }

    private Stage.Actor real(String who) {
        Folk.One o = one(who);
        if (o != null) return o.actor;
        Who f = Who.of(who.replace('_', ' '), ox, oz);
        return f == null ? null : f.actor;
    }

    private void speak(Player p) {
        int n = (int) ((t - lineAt - .15f) * 26);
        if (n < 0 || n >= line.length()) return;
        char c = line.charAt(n);
        p.mouth = "aeiouAEIOU".indexOf(c) >= 0 ? .9f : "mbpMBP .,".indexOf(c) >= 0 ? 0 : .35f;
        if (skip > .4f) return;
        for (; letters <= n; letters++) if (letters % 3 == 0 && Character.isLetter(line.charAt(letters))) {
            Noises.at("talk." + Voices.of(voice), me().posX, me().posY + 1, me().posZ, 1, Voices.pitch(voice) * (.94f + .12f * ((line.charAt(letters) * 7919 & 15) / 15f)));
            letters = n;
        }
    }

    @Override
    public void draw(Window w, float step) {
        if (skip > .05f) {
            String s = "Hold Space to hurry";
            Letters.PLAIN.rimmed(w, s, w.wide - Letters.PLAIN.width(s) - 10, 8, Inks.alpha(Inks.DIM, .7f));
        }
        if (line != null) {
            float age = t - lineAt, a = Math.max(0, Math.min(1, Math.min(age * 5, (lineFor + .25f - age) * 5)));
            if (age > lineFor + .25f) line = null;
            else {
                int wide = Math.min(300, w.wide - 58), y = w.high - w.high / 9 - 34;
                List<String> l = Letters.PLAIN.wrap(line, wide);
                int len = 0;
                for (String o : l) len = Math.max(len, Letters.PLAIN.width(o));
                w.push(0, 0, a);
                y -= (l.size() - 1) * 6;
                if (!by.isEmpty()) Letters.PLAIN.rimmed(w, by, (w.wide - Letters.PLAIN.width(by)) / 2, y - 13, Inks.FLAME_DEEP);
                for (String o : l) {
                    Letters.PLAIN.draw(w, o, (w.wide - Letters.PLAIN.width(o)) / 2, y, Inks.PALE, Inks.FLAME, 0xFF120D16);
                    y += 12;
                }
                w.pop();
            }
        }
        if (cardFor > 0) {
            float age = t - cardAt;
            if (age > cardFor) {
                cardFor = 0;
                return;
            }
            if (lord != null) Herald.draw(w, lord, age, cardFor - age);
            else {
                float a = Math.max(0, Math.min(1, Math.min(age * 1.4f, (cardFor - age) * 1.6f)));
                int y = w.high - w.high / 5 - 34;
                w.push(0, 0, a);
                Big.rimmed(w, big, (w.wide - Letters.QUILL.width(big) * 2) / 2f, y, Inks.PALE);
                Letters.PLAIN.rimmed(w, under, (w.wide - Letters.PLAIN.width(under)) / 2, y + 32, Inks.alpha(Inks.DIM, Math.max(0, Math.min(1, age - .9f))));
                w.pop();
            }
        }
    }

    /** Whether there is nothing more to come of it but the dark. */
    boolean shuts() {
        return t >= scene.long_ - Scene.BACK && darkTo >= 1 && dark >= 1;
    }

    private void done() {
        if (told) return;
        told = true;
        if (music) Music.only(null);
        seen(id);
    }

    @Override
    public void tick() {
        if (Curtain.covers() && t < .1f) t = 0;
        if (over()) done();
    }

    @Override
    public boolean over() {
        return t >= scene.long_;
    }
}
