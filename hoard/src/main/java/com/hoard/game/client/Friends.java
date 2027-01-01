package com.hoard.game.client;

import com.hoard.engine.M4;
import com.hoard.engine.cast.Act;
import com.hoard.engine.cast.Hero;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Hud;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Pose;
import com.hoard.game.client.arms.Slash;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Told;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Weapon;
import com.hoard.rpg.Weapons;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * The others who play in this country, as we see them: a body that does what their hands do, what they hold, and their dragon. Where they
 * are Minecraft tells us; what they are doing they tell each other, a word at a time. And the same words about ourselves go out from here.
 */
public final class Friends implements Eyes.Prop {
    static final Friends I = new Friends();
    private static final String[] PUPS = {"", "hatchling", "hound", "mount", "skyborn"};
    private static final int SHOULDER = 0, RIDDEN = 3;
    private final Map<Integer, Friend> all = new HashMap<Integer, Friend>();
    private final Minecraft mc = Minecraft.getMinecraft();

    private Friends() {
    }

    static void register() {
        Eyes.PROPS.add(I);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(I);
        Glass.TELLERS.add((n, partial) -> I.names(n));
        Wire.onClient("news", t -> Told.NEWS.add(com.hoard.game.coop.Post.open(t.getByteArray("b"))));
        Wire.onClient("friend", t -> I.friend(t).looks(t));
        Wire.onClient("pose", t -> I.friend(t).pose(t));
        Wire.onClient("deed", t -> I.friend(t).deed(t));
    }

    /** Whether anybody else plays in this country: then time is not ours. */
    static boolean about() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return false;
        return !mc.isIntegratedServerRunning() || mc.getIntegratedServer().getCurrentPlayerCount() > 1;
    }

    private Friend friend(NBTTagCompound t) {
        int id = t.getInteger("who");
        Friend f = all.get(id);
        if (f == null) all.put(id, f = new Friend());
        f.seen = 0;
        return f;
    }

    @Override
    public void set(Stage s, float partial) {
        if (mc.theWorld == null || mc.thePlayer == null) return;
        if (!about()) {
            all.clear();
            told = null;
            return;
        }
        tell();
        float dt = Feel.dt;
        for (Iterator<Map.Entry<Integer, Friend>> i = all.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<Integer, Friend> f = i.next();
            Entity e = mc.theWorld.getEntityByID(f.getKey());
            f.getValue().seen += Feel.real;
            if (e instanceof EntityPlayer && e != mc.thePlayer) f.getValue().show(s, (EntityPlayer) e, partial, dt);
            else if (f.getValue().seen > 3) i.remove();
        }
    }

    /** By the clock and not by the picture: where that is slow a key goes up and down again between two of them. */
    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public void tick(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) return;
        if (about()) reach();
        else {
            fallen = null;
            holds = false;
        }
    }

    // ---- pulling somebody up

    /** Whoever is on his knees within our reach, and whether we have hold of him. */
    private Friend fallen;
    private boolean holds, keyWas;
    private float letsGo;

    boolean near() {
        return about() && fallen != null;
    }

    float pulled() {
        return near() && holds ? fallen.pull : 0;
    }

    /** A blow has torn us away from him. */
    void torn() {
        holds = false;
    }

    private void reach() {
        boolean key = Keys.down(com.hoard.game.client.ui.Controls.TALK);
        if (Fight.I.kneels >= 0) {
            // Nobody has to wait for a friend who is not coming.
            fallen = null;
            holds = false;
            letsGo = key && Fight.I.puller.isEmpty() ? letsGo + .05f : 0;
            if (Fight.I.kneels < 18) Glass.hint("{key.hoard.talk}  Hold to let go");
            if (letsGo > 1.2f) {
                letsGo = 0;
                pull(-1, true);
            }
            keyWas = key;
            return;
        }
        letsGo = 0;
        Friend was = fallen;
        fallen = null;
        String name = "";
        int id = -1;
        double best = 2.6 * 2.6;
        if (Fight.I.dying < 0 && !Reckon.on() && !Pup.riding()) for (Map.Entry<Integer, Friend> f : all.entrySet()) {
            Friend o = f.getValue();
            Entity e = mc.theWorld.getEntityByID(f.getKey());
            if (!o.kneels || e == null) continue;
            double d = mc.thePlayer.getDistanceSqToEntity(e) - (o == was ? .5 : 0);
            if (d > best) continue;
            best = d;
            fallen = o;
            name = e.getName();
            id = f.getKey();
        }
        boolean held = holds;
        if (fallen == null || !key || Fight.I.move != null || was != null && was != fallen) holds = false;
        else if (!keyWas) {
            holds = true;
            pull(id, false);
        }
        if (held && !holds) pull(-1, false);
        keyWas = key;
        if (fallen != null) Glass.hint(holds ? "Pulling " + name + " up" : "{key.hoard.talk}  Hold to pull " + name + " up");
    }

    private static void pull(int who, boolean out) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("who", who);
        t.setBoolean("out", out);
        Wire.toServer("pull", t);
    }

    // ---- what we say about ourselves

    private Move told;
    private float toldAt, toldDraw, sincePup;
    private boolean toldPup;
    private Act pupAct;
    private float pupAt;

    /** Whenever our hands begin something, and ten times a second where our dragon is. */
    private void tell() {
        Fight f = Fight.I;
        NBTTagCompound t = new NBTTagCompound();
        if (f.move != null && (f.move != told || f.t < toldAt - .001f)) {
            t.setString("act", f.move.like);
            t.setFloat("rate", f.pace());
        }
        told = f.move;
        toldAt = f.t;
        float draw = f.drawing ? Math.max(.1f, Math.round(f.drawn() * 5) / 5f) : 0;
        if (draw != toldDraw) t.setFloat("draw", toldDraw = draw);
        Pup p = Pup.I;
        boolean pup = p.age > 0 && p.actor != null;
        if (pup || toldPup) {
            Act a = p.motion.act;
            if (pup && a != null && (a != pupAct || p.motion.actTime < pupAt)) t.setString("pup", a.name);
            pupAct = a;
            pupAt = p.motion.actTime;
            if ((sincePup += Feel.real) > .1f || t.hasKey("pup") || pup != toldPup) {
                sincePup = 0;
                t.setByte("way", (byte) (pup ? p.way.ordinal() : -1));
                t.setDouble("x", p.x);
                t.setDouble("y", p.y);
                t.setDouble("z", p.z);
                t.setFloat("yaw", p.yaw);
            }
            toldPup = pup;
        }
        if (!t.hasNoTags()) Wire.toServer("pose", t);
    }

    // ---- over their heads

    private void names(Hud.Now n) {
        if (mc.thePlayer == null || !about() || com.hoard.game.client.ui.Hold.on()) return;
        for (Map.Entry<Integer, Friend> f : all.entrySet()) {
            Friend o = f.getValue();
            Entity e = mc.theWorld.getEntityByID(f.getKey());
            if (!o.placed || !(e instanceof EntityPlayer) || e == mc.thePlayer) continue;
            float[] at = Glass.see(o.x, o.y + (o.down ? 1.9 : 2.15), o.z);
            if (at[2] < 1.2f) continue;
            o.word.text = o.kneels ? e.getName() + "  " + (int) Math.ceil(o.left) : o.down ? e.getName() + " is down" : e.getName();
            o.word.colour = o.down || o.health < .3f ? 0xFFF08A6A : 0xFFFFE6B8;
            o.word.x = at[0];
            o.word.y = at[1];
            o.word.age = 0;
            o.word.life = 1;
            n.words.add(o.word);
        }
    }

    // ---- one of them

    private final class Friend {
        final Hud.Word word = new Hud.Word();
        String weapon = "squire", armour = "quilt";
        int stage;
        float health = 1, seen;
        boolean down, guard, kneels;
        /** On his knees: seconds he has left, and how far he is up again, 0 to 1. */
        float left, pull;
        private float embers;
        private String made = "";
        private Role role;
        private Stage.Actor actor;
        private final Motion motion = new Motion();
        boolean placed;
        double x, y, z;
        private double lastX, lastY, lastZ, goX, goY, goZ;
        private float yaw, draw, rate = 1, steps;
        /** The path of the blade: hilt and tip, newest last. */
        private final double[][] path = new double[10][];
        private int many;

        void looks(NBTTagCompound t) {
            weapon = t.getString("weapon");
            armour = t.getString("armour");
            stage = t.getInteger("stage");
            health = t.getFloat("health");
            guard = t.getBoolean("guard");
            boolean was = down;
            down = t.getBoolean("down");
            boolean knelt = kneels;
            kneels = t.hasKey("left");
            left = t.getFloat("left");
            pull = t.getFloat("pull");
            if (knelt && !down) {
                Noises.at("hearth", x, y + 1, z, 1, 1.15f);
                Fx.mark("ring", x, y, z, .8, 16, 0, 0xFFD890, .9, 1.5, .4);
                Fx.lamp(x, y + 1.2, z, 0xFFD080, 2.2, 9, .5);
            }
            if (down && !was) {
                motion.fell = Motion.KNEEL;
                motion.dead = 0;
                Noises.at("hurt", x, y + 1, z, 1, .8f);
            } else if (!down && !knelt) motion.dead = -1;
        }

        void pose(NBTTagCompound t) {
            if (t.hasKey("act")) begin(t.getString("act"), t.getFloat("rate"));
            if (t.hasKey("draw")) {
                float d = t.getFloat("draw");
                // Drawn back for the heavy one: it hangs over the shoulder until it is let go.
                if (d > 0 && draw == 0 && family() != Family.BOW && family() != Family.STAFF) begin(name() + ".heavy", 0);
                else if (d == 0 && draw > 0 && rate == 0 && !t.hasKey("act")) end();
                draw = d;
            }
            if (t.hasKey("pup")) pup.begin(t.getString("pup"));
            if (t.hasKey("way")) pup.told(t);
        }

        private Family family() {
            return Weapons.of(weapon).family;
        }

        private String name() {
            return family().name().toLowerCase(Locale.ROOT);
        }

        private void end() {
            if (motion.act == null) return;
            motion.was = motion.act;
            motion.wasTime = motion.actTime;
            motion.wasLeft = 1;
            motion.act = null;
        }

        private void begin(String act, float rate) {
            dress();
            Act a = null;
            for (Act o : role.acts()) if (o.name.equals(act)) a = o;
            if (a == null) return;
            boolean on = a == motion.act && this.rate == 0 && rate > 0;
            this.rate = rate <= 0 ? 0 : Math.min(3, rate);
            if (on) return;
            end();
            motion.act = a;
            motion.actTime = 0;
            many = 0;
        }

        /** The body, made again whenever he has put on or taken up something else. */
        private void dress() {
            Weapon w = Weapons.of(weapon);
            String is = armour + " " + w.id;
            if (is.equals(made)) return;
            made = is;
            role = Hero.of(armour, w.family.name().toLowerCase(Locale.ROOT), w.id);
            actor = new Stage.Actor(new Pose(role.model()));
            motion.act = motion.was = null;
            motion.wasLeft = 0;
            motion.kept = null;
        }

        // ---- what he has done in a moment

        void deed(NBTTagCompound t) {
            String what = t.getString("do");
            if (what.equals("drink")) Noises.at("drink", x, y + 1.4, z, .8f, 1);
            else if (what.equals("cast")) cast(t.getString("spell"), t.getFloat("much"));
            else if (what.equals("struck")) struck(t);
            else if (what.equals("landed")) landed(t);
        }

        private void struck(NBTTagCompound t) {
            String how = t.getString("how");
            double wx = t.getDouble("wx"), wz = t.getDouble("wz"), a = Math.toRadians(yaw);
            double[] at = {x - Math.sin(a) * .8, y + 1.3, z + Math.cos(a) * .8};
            if (how.equals("perfect") || how.equals("parried")) {
                Fx.clash(at[0], at[1], at[2], wx, wz, how.equals("perfect"));
                Noises.at(how.equals("perfect") ? "parry.perfect" : "parry", at[0], at[1], at[2], 1, 1);
            } else if (how.equals("guarded")) {
                Fx.clash(at[0], at[1], at[2], wx, wz, false);
                Noises.at("guard", at[0], at[1], at[2], 1, t.getBoolean("heavy") ? .85f : 1);
            } else if (how.equals("hurt")) {
                motion.struck = Math.min(1, .5f + t.getFloat("harm") / 40);
                motion.struckYaw = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-wx, wz)) - yaw);
                Noises.at("hurt", x, y + 1.4, z, .8f, 1);
            }
        }

        /** A blow of his has gone in: what it does is there for everybody to see. */
        private void landed(NBTTagCompound t) {
            double ax = t.getDouble("ax"), ay = t.getDouble("ay"), az = t.getDouble("az");
            boolean heavy = t.getBoolean("heavy"), good = t.getBoolean("crit");
            String of = t.getString("made");
            Fx.hit(ax, ay, az, t.getFloat("wx"), t.getFloat("wy"), t.getFloat("wz"), of, heavy ? 1 : .5f, good);
            Noises.at("hit." + of + (heavy ? ".heavy" : ""), ax, ay, az, .7f, .96f + Fx.R.nextFloat() * .1f);
            Entity e = mc.theWorld.getEntityByID(t.getInteger("on"));
            if (e instanceof EntityFoe && ((EntityFoe) e).glimpse instanceof Seen) ((Seen) ((EntityFoe) e).glimpse).spot(ax, ay, az);
            Blow.Prime had = Blow.Prime.NONE;
            for (Blow.Prime p : Blow.Prime.values()) if (p.name().equals(t.getString("had"))) had = p;
            Glass.hurt(ax, ay + .4, az, t.getFloat("harm"), good, had);
        }

        private void cast(String spell, float much) {
            begin(spell.equals("starfall") ? "starfall" : "cast", 1);
            if (spell.equals("starfall")) motion.actTime = 1.2f;
            double a = Math.toRadians(yaw), p = Math.toRadians(motion.lookPitch), dx = -Math.sin(a) * Math.cos(p), dy = -Math.sin(p), dz = Math.cos(a) * Math.cos(p);
            double[] from = {x + dx * .7 + Math.cos(a) * .3, y + 1.35, z + dz * .7 + Math.sin(a) * .3}, to = ray(from, dx, dy, dz, spell.equals("rime") ? 6 : 26);
            Noises.at("spell." + spell, from[0], from[1], from[2], 1, 1);
            if (spell.equals("lance")) {
                Fx.arc(from, to, .22, 0, 0xFF7A28, 3, .22);
                Fx.arc(from, to, .08, 0, 0xFFF0B0, 3, .16);
                Fx.lamp(from[0], from[1], from[2], 0xFF9A40, 2, 8, .2);
                Fx.lamp(to[0], to[1], to[2], 0xFF8A30, 2, 7, .3);
                for (int i = 0; i < 12; i++) Fx.mote("ember").at(to[0], to[1], to[2]).going(Fx.spread(6), Fx.R.nextDouble() * 4, Fx.spread(6)).size(.12, -.1).air(9, 1).colour(0xFFA040).glow(2.2, 1).life(.5);
            } else if (spell.equals("chain") || spell.equals("hook")) {
                boolean chain = spell.equals("chain");
                Fx.arc(from, to, chain ? .16 : .05, chain ? .6 : 0, chain ? 0xA898FF : 0xE0D8C0, chain ? 2.6 : 1, .28);
                Fx.lamp(to[0], to[1], to[2], chain ? 0xB0A0FF : 0xE0D8C0, 1.6, 6, .25);
            } else if (spell.equals("rime")) {
                for (int i = 0; i < 26; i++) {
                    double k = 6 + Fx.R.nextDouble() * 8;
                    Fx.mote("flake").at(from[0], from[1], from[2]).going(dx * k + Fx.spread(3), dy * k + Fx.spread(1.6), dz * k + Fx.spread(3)).size(.24, 0).air(1, 2).colour(0xDDF4FF).glow(1.4, .9).turn(Fx.R.nextInt(360), Fx.spread(200)).life(.5 + Fx.R.nextDouble() * .4);
                }
                Offs.frost(x + dx * 3.5, y, z + dz * 3.5, 3);
            } else {
                int c = spell.equals("ward") ? 0x9FE0C8 : spell.equals("starfall") ? 0xFFD080 : 0xD8C49A;
                Fx.mark("ring", x, y, z, 1, 24, 0, c, .9, 1.4, .4);
                Fx.lamp(x, y + 1.2, z, c, 2, 9, .4);
                for (int i = 0; i < 20; i++) Fx.mote("spark").at(x + Fx.spread(.7), y + Fx.R.nextDouble() * 1.8, z + Fx.spread(.7)).going(Fx.spread(2), 2 + Fx.R.nextDouble() * 3, Fx.spread(2)).size(.14, -.1).colour(c).glow(2, 1).life(.4 + Fx.R.nextDouble() * .5);
            }
        }

        /** As far that way as there is nothing in the way, or anybody. */
        private double[] ray(double[] from, double dx, double dy, double dz, double far) {
            double d = .5;
            for (; d < far; d += .4) {
                double px = from[0] + dx * d, py = from[1] + dy * d, pz = from[2] + dz * d;
                if (Fx.solid(px, py, pz)) break;
                boolean met = false;
                for (Entity e : mc.theWorld.loadedEntityList) if (e instanceof EntityFoe && !e.isDead && e.getEntityBoundingBox().expand(.3, .3, .3).isVecInside(new net.minecraft.util.Vec3(px, py, pz))) met = true;
                if (met) break;
            }
            return new double[]{from[0] + dx * d, from[1] + dy * d, from[2] + dz * d};
        }

        // ---- every frame

        void show(Stage s, EntityPlayer e, float partial, float dt) {
            dress();
            Motion m = motion;
            m.seed = e.getName().hashCode();
            x = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial;
            z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial;
            double ty = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial;
            float look = e.prevRotationYaw + MathHelper.wrapAngleTo180_float(e.rotationYaw - e.prevRotationYaw) * partial;
            boolean leapt = !placed || Math.abs(x - lastX) + Math.abs(z - lastZ) > 6 || Math.abs(ty - lastY) > 6;
            boolean rides = pup.way == RIDDEN && stage > 2, ground = e.onGround;
            if (leapt) {
                y = ty;
                yaw = look;
                goX = goY = goZ = 0;
            } else {
                y = ground ? y + (ty - y) * (1 - Math.exp(-dt * 18)) : ty;
                if (Math.abs(ty - y) > 1.1) y = ty;
                if (dt > 0) {
                    float ease = (float) (1 - Math.exp(-dt * 14));
                    goX += ((x - lastX) / dt - goX) * ease;
                    goY += ((ty - lastY) / dt - goY) * ease;
                    goZ += ((z - lastZ) / dt - goZ) * ease;
                }
            }
            double went = leapt ? 0 : Math.hypot(x - lastX, z - lastZ);
            lastX = x;
            lastY = ty;
            lastZ = z;
            placed = true;
            float was = yaw;
            yaw += MathHelper.wrapAngleTo180_float(look - yaw) * (1 - (float) Math.exp(-dt * 18));
            double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r);
            boolean carried = m.act != null && m.act.moved(m.act.end) != 0;
            m.time += dt;
            m.forward = carried ? 0 : (float) (goX * fx + goZ * fz);
            m.left = carried ? 0 : (float) (goX * fz - goZ * fx);
            m.up = (float) goY;
            m.walked += went;
            m.grounded = ground || Math.abs(goY) < 1.5 && !e.isInWater();
            m.swimming = e.isInWater() && !ground;
            if (dt > 0) m.turning += (MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw - was) / dt, -500, 500) - m.turning) * (1 - (float) Math.exp(-dt * 12));
            m.lookYaw = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(look - yaw), -70, 70);
            m.lookPitch = e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial;
            if (m.act != null) {
                // Held over the shoulder it waits just short of the blow.
                if (rate == 0) m.actTime = Math.min(m.act.strike * .92f, m.actTime + dt * .25f);
                else m.actTime += dt * rate;
                if (m.actTime >= m.act.end) end();
            }
            if (m.was != null) {
                m.wasTime += dt;
                if ((m.wasLeft -= dt * 6) <= 0) {
                    m.was = null;
                    m.wasLeft = 0;
                }
            }
            m.struck = Math.max(0, m.struck - dt * 2.6f);
            m.alert += ((fights() ? 1 : 0) - m.alert) * Math.min(1, dt * 6);
            m.guard += ((guard ? 1 : 0) - m.guard) * Math.min(1, dt * 16);
            m.aim += ((draw > 0 && family() == Family.BOW ? 1 : 0) - m.aim) * Math.min(1, dt * 14);
            // On his knees he stays, and gets up from them the way he went down.
            if (m.dead >= 0 && !down) m.dead = m.dead < dt * 1.4f || m.dead > .6f ? -1 : m.dead - dt * 1.4f;
            else if (kneels) m.dead = Math.min(.44f + .03f * (float) Math.sin(m.time * 1.7), m.dead + dt);
            else if (m.dead >= 0) m.dead += dt;
            if (kneels) light(s, dt);
            m.mood = rides ? Motion.SIT : Motion.STAND;
            m.moodIn = 1;
            pup.show(s, dt);
            if (rides) saddle();
            else actor.at(x, y, z, yaw);
            role.pose(actor.pose, m);
            m.felt.clear();
            s.actors.add(actor);
            if (went > 0 && ground && !rides && (steps += went) > 1.9) {
                steps = 0;
                Noises.step(e, .5f, .94f + Fx.R.nextFloat() * .12f);
            }
            blade(s);
        }

        /** A light that stands over him, to be seen from far away: thinner the less time there is, and broader once somebody has hold of him. */
        private void light(Stage s, float dt) {
            int n = 9;
            double[] at = new double[n * 3];
            float[] wide = new float[n], much = new float[n];
            float beat = .8f + .2f * (float) Math.sin(motion.time * (left < 6 ? 9 : 4));
            for (int i = 0; i < n; i++) {
                float k = i / (n - 1f);
                at[i * 3] = x;
                at[i * 3 + 1] = y + 1.5 + k * k * 34;
                at[i * 3 + 2] = z;
                wide[i] = .16f + .3f * (left / 20) + .5f * pull;
                much[i] = Math.min(1, k * 8) * (1 - k) * .6f * beat;
            }
            s.ribbons.add(new Stage.Ribbon(at, wide, much, 1, left < 6 ? .42f : .68f, left < 6 ? .24f : .34f, 1.8f));
            if ((embers += dt) < .12f) return;
            embers = 0;
            Fx.lamp(x, y + 1.6, z, 0xFFB050, 1.3 + pull, 7, .25);
            Fx.mote("ember").at(x + Fx.spread(.5), y + .4, z + Fx.spread(.5)).going(Fx.spread(.4), 1.2 + Fx.R.nextDouble() * 1.6, Fx.spread(.4)).size(.1, -.03).air(-1, .5).colour(0xFFC060).glow(2, 1).life(1.1);
        }

        /** In the saddle, which goes where the dragon goes. */
        private void saddle() {
            if (pup.actor == null || !pup.actor.pose.model.has("saddle")) return;
            Model.Bone b = pup.actor.pose.model.get("saddle");
            float[] at = pup.actor.pose.at[b.index], o = M4.point(M4.turn(M4.identity(), 1, (float) Math.toRadians(180 - pup.yaw)), at[12], at[13], at[14], new float[3]);
            actor.at(pup.x + o[0], pup.y + o[1] - .45, pup.z + o[2], pup.yaw);
        }

        private boolean fights() {
            if (motion.act != null || guard || draw > 0) return true;
            for (EntityFoe f : Fight.I.foes(mc.thePlayer, 40)) if (f.knowsUs() && f.getDistanceSq(x, y, z) < 14 * 14) return true;
            return false;
        }

        /** What a blade leaves in the air behind it. */
        private void blade(Stage s) {
            Act a = motion.act;
            Weapon w = Weapons.of(weapon);
            if (a == null || rate == 0 || !w.family.melee() || a.name.equals("cast") || motion.actTime < a.strike - .04f || motion.actTime > a.spent + .08f) {
                many = 0;
                sung = a != null && motion.actTime > a.strike;
                return;
            }
            if (!sung) {
                sung = true;
                Noises.at(w.family == Family.GREAT || a.name.contains("heavy") ? "swing.heavy" : w.family == Family.KNIVES ? "swing.knife" : "swing.light", x, y + 1.2, z, .8f, .96f + Fx.R.nextFloat() * .1f);
            }
            boolean other = a.name.equals("knives.2") || a.name.equals("knives.4");
            float[] tip = actor.pose.mark(other ? "tip 2" : "tip"), hilt = actor.pose.mark(other ? "heel 2" : "heel");
            if (tip == null) return;
            double[] t = world(tip), h = hilt == null ? new double[]{x, y + 1.2, z} : world(hilt);
            if (many == path.length) System.arraycopy(path, 1, path, 0, --many);
            path[many++] = new double[]{t[0], t[1], t[2], h[0], h[1], h[2]};
            if (many < 3) return;
            double[] at = new double[many * 3];
            float[] wide = new float[many], much = new float[many], across = new float[many * 3];
            for (int i = 0; i < many; i++) {
                double[] p = path[i];
                double dx = p[0] - p[3], dy = p[1] - p[4], dz = p[2] - p[5], l = Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), k = (float) i / (many - 1);
                // The outer half of it, thinner the older it is.
                double half = l * (.12 + .16 * k);
                at[i * 3] = p[0] - dx / l * half;
                at[i * 3 + 1] = p[1] - dy / l * half;
                at[i * 3 + 2] = p[2] - dz / l * half;
                across[i * 3] = (float) (dx / l);
                across[i * 3 + 1] = (float) (dy / l);
                across[i * 3 + 2] = (float) (dz / l);
                wide[i] = (float) (half * 2);
                much[i] = (float) (k * k * .75);
            }
            int c = Slash.air(w)[1];
            Stage.Ribbon b = new Stage.Ribbon(at, wide, much, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1.2f);
            b.across = across;
            s.ribbons.add(b);
        }

        private boolean sung;

        private double[] world(float[] at) {
            float[] o = M4.point(M4.turn(M4.identity(), 1, (float) Math.toRadians(180 - yaw)), at[0], at[1], at[2], new float[3]);
            return new double[]{x + o[0], y + o[1], z + o[2]};
        }

        // ---- his dragon

        private final Pet pup = new Pet();

        private final class Pet {
            int way = -1, age;
            double x, y, z, goX, goY, goZ, nx, ny, nz;
            float yaw, wants, since;
            Role role;
            Stage.Actor actor;
            final Motion motion = new Motion();

            void told(NBTTagCompound t) {
                int w = t.getByte("way");
                double px = t.getDouble("x"), py = t.getDouble("y"), pz = t.getDouble("z");
                boolean far = way < 0 || Math.abs(px - nx) + Math.abs(py - ny) + Math.abs(pz - nz) > 20;
                way = w;
                if (far) {
                    x = px;
                    y = py;
                    z = pz;
                    yaw = t.getFloat("yaw");
                    goX = goY = goZ = 0;
                } else if (since > .02f) {
                    goX = (px - nx) / Math.max(.05, since);
                    goY = (py - ny) / Math.max(.05, since);
                    goZ = (pz - nz) / Math.max(.05, since);
                }
                nx = px;
                ny = py;
                nz = pz;
                wants = t.getFloat("yaw");
                since = 0;
            }

            void begin(String act) {
                if (role == null) return;
                Act a = null;
                for (Act o : role.acts()) if (o.name.equals(act)) a = o;
                if (a == null) return;
                motion.was = motion.act;
                motion.wasTime = motion.actTime;
                motion.wasLeft = motion.was == null ? 0 : 1;
                motion.act = a;
                motion.actTime = 0;
            }

            void show(Stage s, float dt) {
                int a = MathHelper.clamp_int(stage, 0, 4);
                if (a == 0 || way < 0) return;
                if (a != age || role == null) {
                    age = a;
                    role = Roles.of(PUPS[a]);
                    actor = new Stage.Actor(new Pose(role.model()));
                    motion.kept = null;
                    motion.act = motion.was = null;
                    motion.seed = 4711;
                    motion.ground = (right, ahead) -> {
                        double r = Math.toRadians(yaw), px = x - Math.sin(r) * ahead - Math.cos(r) * right, pz = z + Math.cos(r) * ahead - Math.sin(r) * right;
                        return (float) MathHelper.clamp_double(Ways.floor(mc.theWorld, px, y + .6, pz, 2) - y, -1.2, 1.2);
                    };
                }
                Motion m = motion;
                boolean perched = way == SHOULDER;
                if (perched) {
                    double r = Math.toRadians(Friend.this.yaw);
                    x = Friend.this.x - Math.cos(r) * .36;
                    y = Friend.this.y + 1.42;
                    z = Friend.this.z - Math.sin(r) * .36;
                    yaw = Friend.this.yaw;
                } else {
                    since += dt;
                    double k = 1 - Math.exp(-dt * 11), late = Math.min(.2, since);
                    x += (nx + goX * late - x) * k;
                    y += (ny + goY * late - y) * k;
                    z += (nz + goZ * late - z) * k;
                    yaw += MathHelper.wrapAngleTo180_float(wants - yaw) * k;
                }
                m.time += dt;
                double r = Math.toRadians(yaw), vx = perched || since > .3f ? 0 : goX, vz = perched || since > .3f ? 0 : goZ;
                float ease = (float) (1 - Math.exp(-dt * 10));
                m.forward += (-vx * Math.sin(r) + vz * Math.cos(r) - m.forward) * ease;
                m.left += (vx * Math.cos(r) + vz * Math.sin(r) - m.left) * ease;
                m.up += ((perched ? 0 : goY) - m.up) * ease;
                m.walked += Math.hypot(vx, vz) * dt;
                m.grounded = way == SHOULDER || way == 1 || way == RIDDEN && y - Ways.floor(mc.theWorld, x, y + 1, z, 4) < .6;
                m.alert += ((fights() ? 1 : 0) - m.alert) * ease;
                m.extra = .6f;
                if (m.act != null && (m.actTime += dt) > m.act.end) {
                    m.was = m.act;
                    m.wasTime = m.actTime;
                    m.wasLeft = 1;
                    m.act = null;
                }
                if (m.was != null && (m.wasLeft -= dt * 5) <= 0) {
                    m.was = null;
                    m.wasLeft = 0;
                }
                actor.at(x, y, z, yaw);
                actor.scale = perched ? .62f : 1;
                role.pose(actor.pose, m);
                m.felt.clear();
                s.actors.add(actor);
            }
        }
    }
}
