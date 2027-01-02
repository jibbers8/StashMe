package com.hoard.game.client.roam;

import com.hoard.engine.M4;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.cast.Roles;
import com.hoard.engine.cast.Wain;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.land.Places;
import com.hoard.engine.model.Pose;
import com.hoard.game.Hoard;
import com.hoard.game.client.Banners;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.tale.Ours;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.Parties;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Holds;
import com.hoard.rpg.House;
import com.hoard.rpg.quarrel.Party;
import com.hoard.rpg.quarrel.Quarrel;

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
 * What there is to be seen of the quarrel of the houses: carts and lamps on the roads, from as far off as a lamp can be seen, and six fires with a
 * pole beside them. The people near us are real and belong to {@link com.hoard.game.foe.Parties}; those further off are drawn here, in the same step.
 */
public final class Feud implements Eyes.Prop {
    /** As far as anybody is drawn; as far as their lamp is. */
    private static final double FAR = 170, LAMP = 260;
    /** Whoever is as near as this is real, or is not there. */
    private static final double CLOSE = 52;
    private static final Feud I = new Feud();
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Quarrel q = new Quarrel(0);
    private final Map<Integer, Train> trains = new HashMap<Integer, Train>();
    private final Post[] posts = new Post[com.hoard.rpg.quarrel.Hold.values().length];
    private final List<Voice> voices = new ArrayList<Voice>();
    private World world;
    private float last = -1, came;
    private boolean heard, keyWas;
    private String haul = "";

    private Feud() {
    }

    public static void register() {
        Eyes.PROPS.add(I);
        FMLCommonHandler.instance().bus().register(I);
        Wire.onClient("quarrel", I::told);
        Hand.OTHERS.add(I::speaking);
    }

    /** What it costs there today, as far as we know. */
    public static int price(String shop, int cost) {
        return I.heard ? I.q.price(shop, cost, Ours.TALE) : cost;
    }

    /** What is said at the inn. */
    public static List<com.hoard.rpg.quarrel.News> news() {
        return I.heard ? I.q.news : new ArrayList<com.hoard.rpg.quarrel.News>();
    }

    /** What of theirs we have with us, or "". */
    public static String haul() {
        return I.haul;
    }

    // ---- what we are told

    private void told(NBTTagCompound t) {
        if (t.hasKey("says")) {
            voices.add(new Voice(t.getInteger("who"), t.getString("says")));
            return;
        }
        if (t.hasKey("haul")) {
            String now = t.getString("haul");
            if (t.getBoolean("got")) {
                Glass.say(taken(now));
                // It wants both arms. Whoever draws has it on his back.
                if (t.getBoolean("free")) com.hoard.game.client.Fight.putAway();
            }
            haul = now;
            return;
        }
        q.read(t.getString("as"));
        heard = true;
        if (mc.thePlayer != null) haul = t.getString("haul" + mc.thePlayer.getName());
        came = last;
        for (Party p : q.parties) {
            Train n = trains.get(p.id);
            if (n == null) trains.put(p.id, n = new Train(p));
            n.p = p;
            n.held = t.getBoolean("held" + p.id);
            n.real = t.getIntArray("real" + p.id);
            n.lap = t.getInteger("lap") / 20.;
        }
        for (Post o : posts) if (o != null) o.real = t.getIntArray("post" + o.h.ordinal());
    }

    private static String taken(String what) {
        switch (what) {
            case "toll": return "A box of somebody's money. It's locked. It's very locked.";
            case "wax": return "A bundle of candles, still warm from somebody else's cart.";
            case "salt": return "A sack of salt. It's heavy, and it isn't mine.";
            case "eels": return "A barrel of eels. They know something's wrong.";
            case "fish": return "A basket of fish. Nobody is going to lose me in the dark.";
            default: return "Firewood. I have stolen firewood.";
        }
    }

    private static String called(String what) {
        return what.equals("toll") ? "money" : what;
    }

    // ---- a frame

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || Hoard.land() == null || !HoardWorld.is(mc.theWorld)) return;
        if (mc.theWorld != world) {
            world = mc.theWorld;
            trains.clear();
            voices.clear();
            heard = false;
            haul = "";
            last = -1;
            NBTTagCompound t = new NBTTagCompound();
            t.setString("do", "hello");
            Wire.toServer("quarrel", t);
        }
        float dt = last < 0 ? 0 : Math.max(0, Math.min(.1f, s.time - last));
        if (last < 0) came = s.time;
        last = s.time;
        if (!heard) return;
        for (Iterator<Train> i = trains.values().iterator(); i.hasNext(); ) {
            Train t = i.next();
            if (!q.parties.contains(t.p) && (t.left += dt) > 1) i.remove();
            else t.frame(s, p, dt);
        }
        if (!Quarrel.hush(Ours.TALE)) for (com.hoard.rpg.quarrel.Hold h : com.hoard.rpg.quarrel.Hold.values()) {
            double dx = h.x() - s.x, dz = h.z() - s.z;
            if (dx * dx + dz * dz > LAMP * LAMP) continue;
            Post o = posts[h.ordinal()];
            if (o == null) o = posts[h.ordinal()] = new Post(h);
            o.frame(s, p, dt);
        }
        for (Iterator<Voice> i = voices.iterator(); i.hasNext(); ) if (!i.next().live(dt)) i.remove();
    }

    /** As high as the ground is there, going by about how high it ought to be. */
    private static double ground(World w, double x, double y, double z) {
        double g = Ways.under(w, x, y + 1.3, z, 5);
        return g < y - 3.5 ? y : g;
    }

    /** One of them, or one thing. */
    private static final class Figure {
        final Role role;
        final Pose pose;
        final Motion m = new Motion();
        final Stage.Actor actor;
        double x, y = -999, z;
        float yaw, posed = -1;

        Figure(String kind, int seed) {
            role = Roles.of(kind);
            pose = new Pose(role.model());
            actor = new Stage.Actor(pose);
            m.seed = seed * 7919;
            m.time = seed % 20;
        }

        void stand(World w, double nx, double ny, double nz, float to, float dt, double step) {
            double g = ground(w, nx, ny, nz);
            y = y == -999 || Math.abs(g - y) > 3 ? g : y + (g - y) * Math.min(1, dt * 9);
            x = nx;
            z = nz;
            yaw += MathHelper.wrapAngleTo180_float(to - yaw) * Math.min(1, dt * 7);
            if (posed < 0) yaw = to;
            m.time += dt;
            m.walked += step;
            m.forward += ((dt > 0 ? (float) (step / dt) : 0) - m.forward) * Math.min(1, dt * 8);
            m.moodIn = Math.min(1, m.moodIn + dt * 2);
        }

        private final float[] out = new float[3];

        /** Where that mark of its model is now. */
        double[] at(String mark) {
            float[] m = pose.mark(mark);
            M4.point(M4.turn(M4.identity(), 1, (float) Math.toRadians(180 - yaw)), m[0], m[1], m[2], out);
            return new double[]{x + out[0], y + out[1], z + out[2]};
        }

        /** Nobody can see from over there whether every hand is where it should be. */
        void show(Stage s, double far, float gone) {
            actor.at(x, y, z, yaw);
            if (posed < 0 || far < 50 || s.time - posed > (far < 90 ? .05 : .09)) {
                role.pose(pose, m);
                posed = s.time;
            }
            actor.gone = gone;
            s.actors.add(actor);
        }
    }

    private static float gone(double far) {
        return (float) Math.max(0, Math.min(1, (far - FAR + 26) / 24));
    }

    /** One party, as it goes along. */
    private final class Train {
        Party p;
        boolean held, met;
        int[] real = {};
        double lap, at = -1, verge;
        float left, creak, fade = 1;
        final Figure[] men;
        final float[] here;
        Figure wain, ox, guest;
        final Banners.Pole pole = new Banners.Pole(3.1f);
        double cx, cy, cz;

        Train(Party p) {
            this.p = p;
            men = new Figure[p.errand.men];
            here = new float[men.length];
            java.util.Arrays.fill(here, -1);
        }

        private double target() {
            double t = Math.min(1.6, last - came);
            return Math.min(p.track.far, p.at + (p.state == Party.State.WALK && !held ? Party.PACE * (lap + t) : 0));
        }

        void frame(Stage s, EntityPlayerSP us, float dt) {
            double to = target(), was = at;
            // What we hear comes once a second; what we see goes on evenly.
            if (at < 0 || Math.abs(to - at) > 7) was = at = to;
            else at += Math.max(0, Math.min(to - at, Math.max(Party.PACE * 1.05, (to - at) * 1.6) * dt));
            double step = Math.max(0, at - was);
            double[] a = new double[4], b = new double[2];
            p.track.at(at, a);
            double far = Math.hypot(a[0] - s.x, a[2] - s.z), near = 1e9;
            fade = left > 0 ? Math.max(0, 1 - left) : Math.min(1, fade + dt);
            if (far > LAMP) return;
            for (Train o : trains.values()) if (o != this && o.p.house != p.house && o.at >= 0 && o.p.state != Party.State.THERE) {
                o.p.track.at(o.at, b = new double[4]);
                near = Math.min(near, Math.hypot(a[0] - b[0], a[2] - b[2]));
            }
            double want = p.state == Party.State.MEET && p.way != Party.Way.PASS ? 0 : Party.verge(near);
            verge += (want - verge) * Math.min(1, dt * 1.5);
            float gone = Math.max(gone(far), 1 - fade);
            boolean behind = Eyes.behind(s, a[0], a[2]) && far > 50;
            b = new double[2];
            cart(s, us, dt, far, gone, step, behind);
            if (far > FAR) return;
            EntityPlayerSP me = mc.thePlayer;
            double[] first = null;
            for (int i = 0; i < men.length; i++) {
                p.place(i, b);
                Entity e = i < real.length && real[i] >= 0 ? world.getEntityByID(real[i]) : null;
                boolean gap = i < real.length && real[i] < 0 || real.length == 0 && (i >= p.men || far < CLOSE);
                // The one that is drawn goes as the real one comes, and the other way about.
                if (here[i] < 0) here[i] = e != null || gap ? 0 : 1;
                here[i] = Math.max(0, Math.min(1, here[i] + (e != null || gap ? -dt : dt) / .8f));
                p.spot(at, b[0], b[1] + verge, a);
                if (i == 0) first = e != null ? new double[]{e.posX, e.posY, e.posZ, e.rotationYaw} : gap ? null : a.clone();
                if (here[i] <= 0) continue;
                if (men[i] == null) men[i] = new Figure(Parties.kind(p.house, i), p.id * 5 + i);
                men[i].m.mood = p.errand == Party.Errand.COFFIN ? Motion.CARRY : Motion.STAND;
                men[i].stand(world, a[0], a[1], a[2], (float) a[3], dt, step);
                if (!behind) men[i].show(s, far, Math.max(gone, 1 - here[i]));
                if (i == 0 && first != null) first[1] = men[i].y;
            }
            // Those who come to take something carry what they mean to put up there.
            if (p.errand == Party.Errand.CLAIM && first != null && p.men > 0) {
                double r = Math.toRadians(first[3]);
                pole.show(s, p.house, first[0] + Math.sin(r) * .5 - Math.cos(r) * .55, first[1] + .25, first[2] - Math.cos(r) * .5 - Math.sin(r) * .55, (float) first[3] + 180, 0);
            }
            if (!met && far < 90 && !behind && Hand.met(s, "party", cx, cy + 1, cz)) met = true;
        }

        private void cart(Stage s, EntityPlayerSP us, float dt, double far, float gone, double step, boolean behind) {
            double[] a = new double[4];
            double back = p.cartBack();
            p.spot(at, back, .7 + verge, a);
            int seed = p.id * 13;
            if (p.errand.cart) {
                if (wain == null) {
                    wain = new Figure("wain", seed);
                    ox = new Figure("ox", seed + 1);
                }
                wain.m.extra = Wain.load(p.errand == Party.Errand.BRIDE ? "bride" : p.load);
                wain.stand(world, a[0], a[1], a[2], (float) a[3], dt, step);
                cx = wain.x;
                cy = wain.y;
                cz = wain.z;
                double r = Math.toRadians(wain.yaw);
                // It lies as the road does, from the one end of it to the other.
                double up = ground(world, cx - Math.sin(r) * 1.5, cy, cz + Math.cos(r) * 1.5) - ground(world, cx + Math.sin(r) * .9, cy, cz - Math.cos(r) * .9);
                wain.actor.pitch += ((float) Math.toDegrees(Math.atan2(Math.max(-1, Math.min(1, up)), 2.4)) - wain.actor.pitch) * Math.min(1, dt * 4);
                p.spot(at, back - 2.1, .7 + verge, a);
                ox.stand(world, a[0], a[1], a[2], (float) a[3], dt, step);
                ox.m.mood = p.state == Party.State.LEFT || p.state == Party.State.THERE ? Motion.EAT : Motion.STAND;
                if (!behind && far < FAR) {
                    wain.show(s, far, gone);
                    ox.show(s, far, gone);
                    // At the back of it, whose it is.
                    pole.show(s, p.house, cx + Math.sin(r) * .95 + Math.cos(r) * .5, cy + .75, cz - Math.cos(r) * .95 + Math.sin(r) * .5, wain.yaw + 90, 0);
                }
                if (p.errand == Party.Errand.BRIDE && far < FAR && p.state != Party.State.LEFT) {
                    if (guest == null) guest = new Figure("townswoman 6", seed + 2);
                    double k = .05;
                    guest.x = cx + Math.sin(r) * k;
                    guest.z = cz - Math.cos(r) * k;
                    guest.y = cy + .72;
                    guest.yaw = wain.yaw;
                    guest.m.time += dt;
                    guest.m.mood = Motion.CHAIR;
                    guest.m.moodIn = 1;
                    if (!behind) guest.show(s, far, gone);
                }
                double[] l = wain.at("light");
                lamp(s, l[0], l[1], l[2], far, fade);
                if (far < 26 && step > 0 && (creak -= step) < 0) {
                    creak = 1.1f + (float) Math.random() * 1.6f;
                    Noises.at("step.wood", cx, cy + .6, cz, .35f, .55f + (float) Math.random() * .12f);
                }
            } else if (p.errand == Party.Errand.COFFIN) {
                if (guest == null) guest = new Figure("coffin", seed);
                guest.stand(world, a[0], a[1], a[2], (float) a[3], dt, step);
                cx = guest.x;
                cy = guest.y;
                cz = guest.z;
                guest.y += 1.35 + Math.abs(Math.sin(guest.m.walked * 3)) * .04;
                if (!behind && far < FAR && p.men > 1) guest.show(s, far, gone);
                guest.y = cy;
                lamp(s, cx, cy + 1.9, cz, far, .6f * fade);
            } else if (p.errand == Party.Errand.RAM) {
                if (guest == null) guest = new Figure("sheep", seed);
                guest.stand(world, a[0], a[1], a[2], (float) a[3], dt, step);
                cx = guest.x;
                cy = guest.y;
                cz = guest.z;
                if (!behind && far < FAR) guest.show(s, far, gone);
            } else {
                cx = a[0];
                cy = a[1];
                cz = a[2];
                lamp(s, cx, ground(world, cx, cy, cz) + 2.1, cz, far, .7f * fade);
            }
        }

        /** What one sees of them first, and for a long while the only thing. */
        private void lamp(Stage s, double x, double y, double z, double far, float much) {
            if (much <= 0) return;
            float k = much * (float) Math.max(0, Math.min(1, (LAMP - far) / 50)), f = .9f + .1f * (float) Math.sin(s.time * 9 + p.id) * (float) Math.sin(s.time * 5.3);
            if (far < 60) s.lamps.add(new Stage.Lamp(x, y, z, 1.5f * k * f, .95f * k * f, .42f * k * f, 7));
            s.motes.add(new Stage.Mote("glow", x, y, z, (float) Math.min(1.5, .75 + far * .006), 0, 1, .76f, .4f, .8f * k * f, 1.7f));
        }

        /** Where our hand would go into it. */
        boolean reach(EntityPlayerSP us) {
            return p.errand.cart && !p.load.isEmpty() && haul.isEmpty() && left == 0 && Math.hypot(us.posX - cx, us.posZ - cz) < 2.6 && Math.abs(us.posY - cy) < 2;
        }
    }

    private static final class Fire {
        final float red, green, blue, size, smoke;
        final int hot, cool;

        private Fire(int hot, int cool, double size, double smoke) {
            red = (cool >> 16 & 255) / 255f;
            green = (cool >> 8 & 255) / 255f;
            blue = (cool & 255) / 255f * .8f;
            this.hot = hot;
            this.cool = cool;
            this.size = (float) size;
            this.smoke = (float) smoke;
        }

        private static final Fire CROWN = new Fire(0xFFE08A, 0xFF9A3C, 1, .32), MARROW = new Fire(0xFFC05A, 0xFF5A22, 1.45, .2),
                FENN = new Fire(0xE8FFE4, 0x8FD8B4, .7, .6), LEAVINGS = new Fire(0xFFD27A, 0xF08A3A, .85, .12), GILDED = new Fire(0xFFFFF0, 0xFFE9A8, 1.15, 0);

        /** A red one that wants feeding; a small pale one on wet wood; one that is mostly smoke; and one that burns without any. */
        static Fire of(House h) {
            return h == House.MARROW ? MARROW : h == House.FENN ? FENN : h == House.LEAVINGS ? LEAVINGS : h == House.GILDED ? GILDED : CROWN;
        }
    }

    /** One of the six. */
    private final class Post {
        final com.hoard.rpg.quarrel.Hold h;
        final Figure fire, men[] = new Figure[3];
        final Banners.Pole pole = new Banners.Pole(6.4f);
        int[] real = {};
        final float[] here = {-1, -1, -1};
        House up;
        float change, smoke;
        boolean first = true, met;
        final double y, fx, fz;

        Post(com.hoard.rpg.quarrel.Hold h) {
            this.h = h;
            double r = Math.toRadians(h.yaw());
            fx = h.x() - Math.sin(r) * 2.3;
            fz = h.z() + Math.cos(r) * 2.3;
            fire = new Figure("watchfire", 1);
            y = ground(world, fx, h.y(), fz);
        }

        void frame(Stage s, EntityPlayerSP us, float dt) {
            double far = Math.hypot(h.x() - s.x, h.z() - s.z);
            House now = Holds.fallen(q.has(h), Ours.TALE) ? null : q.has(h);
            if (first) up = now;
            first = false;
            // One cloth comes down, and then the other goes up.
            if (up != now) {
                if ((change += dt * .4f) >= 1) up = now;
            } else change = Math.max(0, change - dt * .4f);
            boolean lit = now != null && q.guard(h) > 0, behind = Eyes.behind(s, h.x(), h.z()) && far > 50;
            if (lit) {
                float k = (float) Math.max(0, Math.min(1, (LAMP - far) / 50)), f = .85f + .15f * (float) Math.sin(s.time * 11 + h.ordinal()) * (float) Math.sin(s.time * 6.1);
                // Everybody makes a fire after his own fashion: one knows from the next hill who is at home.
                Fire how = Fire.of(now);
                float r = how.red, g = how.green, b = how.blue;
                s.motes.add(new Stage.Mote("glow", fx, y + .5, fz, (float) Math.min(2.2, 1.3 + far * .006) * how.size, 0, r, g, b, .6f * k * f, 1.5f));
                if (far < 70) s.lamps.add(new Stage.Lamp(fx, y + .9, fz, 2 * r * k * f, 2 * g * k * f, 2 * b * k * f, 9 * how.size));
                if (far < 60) for (float n = dt * 16 * how.size; n > Math.random(); n--) Passing.mote("flame", fx + Passing.off(.22 * how.size), y + .2, fz + Passing.off(.22 * how.size), Passing.off(.1), .9 * how.size, Passing.off(.1), .34 * how.size, -.3, Math.random() < .3 ? how.hot : how.cool, .85, 1.5, -.4, .6, .55);
                if ((smoke -= dt) < 0 && far < FAR && how.smoke > 0) {
                    smoke = how.smoke;
                    Passing.mote("smoke", fx, y + 1, fz, .25, 1.1, .1, .5, .55, 0x9C929A, .3, 0, -.05, .1, 6);
                }
                if (far < 18 && Math.random() < dt * .8) Noises.at("fire", fx, y + .3, fz, .5f, 1);
            }
            if (far > FAR || behind) return;
            pole.show(s, up, h.x(), ground(world, h.x(), h.y(), h.z()), h.z(), h.yaw() + 180, change);
            fire.m.extra = Wain.load(h.yields);
            fire.stand(world, fx, h.y(), fz, h.yaw() + 180, 0, 0);
            fire.show(s, far, gone(far));
            for (int i = 0; i < 3; i++) {
                Entity e = i < real.length && real[i] >= 0 ? world.getEntityByID(real[i]) : null;
                boolean gap = now == null || (real.length > 0 ? i >= real.length || real[i] < 0 : i >= q.guard(h) || far < CLOSE);
                if (here[i] < 0) here[i] = e != null || gap ? 0 : 1;
                here[i] = Math.max(0, Math.min(1, here[i] + (e != null || gap ? -dt : dt) / .8f));
                if (here[i] <= 0) continue;
                String kind = Parties.kind(q.has(h), i);
                if (men[i] == null || !men[i].role.model().name.equals(Roles.of(kind).model().name)) men[i] = new Figure(kind, h.ordinal() * 7 + i);
                double[] a = Parties.stand(h, i);
                men[i].m.mood = i == 0 ? Motion.SIT : Motion.STAND;
                men[i].stand(world, a[0], a[1], a[2], (float) a[3], dt, 0);
                men[i].show(s, far, Math.max(gone(far), 1 - here[i]));
            }
            if (!met && far < 70 && Hand.met(s, "holding", h.x(), y + 3, h.z())) met = true;
        }

        /** Whether whoever has it is there to be given something. */
        boolean near(EntityPlayerSP us) {
            for (int id : real) {
                Entity e = id < 0 ? null : world.getEntityByID(id);
                if (e instanceof com.hoard.game.foe.EntityFoe && !((com.hoard.game.foe.EntityFoe) e).knowsUs() && e.getDistanceToEntity(us) < 3.2) return true;
            }
            return false;
        }
    }

    // ---- what they say

    private final class Voice {
        final int who;
        final Body b;

        Voice(int who, String words) {
            this.who = who;
            b = new Body("crown guard", 0, -999, 0, 0);
            b.say(words);
        }

        boolean live(float dt) {
            Entity e = world.getEntityByID(who);
            if (e == null || e.isDead || (b.said += dt) > b.saysFor) return false;
            b.x = e.posX;
            b.y = e.posY;
            b.z = e.posZ;
            return true;
        }
    }

    private Body speaking() {
        return voices.isEmpty() ? null : voices.get(voices.size() - 1).b;
    }

    // ---- a tick

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        EntityPlayerSP p = mc.thePlayer;
        if (e.phase != TickEvent.Phase.END || p == null || mc.isGamePaused() || mc.theWorld != world || !heard) return;
        boolean key = Controls.TALK.isKeyDown() && mc.currentScreen == null, press = key && !keyWas;
        keyWas = key;
        for (Train t : trains.values()) {
            if (t.left > 0) continue;
            // An ox and a cart are not walked through. They do not mind, and they do not stop.
            if (t.wain != null) {
                shove(p, t.wain, 1.15);
                shove(p, t.ox, .95);
            } else if (t.guest != null && t.p.errand == Party.Errand.RAM) shove(p, t.guest, .7);
        }
        for (Post o : posts) if (o != null) shove(p, o.fire, .8);
        if (Hold.on() || mc.currentScreen != null || Passing.busy() || Glass.hinted()) return;
        String hint = null;
        NBTTagCompound t = new NBTTagCompound();
        for (Train n : trains.values()) if (n.reach(p)) {
            hint = "Take the " + called(n.p.load);
            t.setString("do", "take");
            t.setInteger("id", n.p.id);
        }
        if (!haul.isEmpty()) {
            t.setString("do", "give");
            for (Post o : posts) if (o != null && o.near(p)) {
                hint = "Give them the " + called(haul);
                t.setString("to", o.h.id);
            }
            Places.Place d = Hoard.places().one("door inn");
            if (d != null && p.getDistance(d.x, d.y, d.z) < 4) {
                hint = "Leave the " + called(haul) + " for the innkeeper";
                t.setString("to", "inn");
            }
        }
        if (hint == null) return;
        Glass.hint("{key.hoard.talk}  " + hint);
        if (!press) return;
        p.swingItem();
        Wire.toServer("quarrel", t);
    }

    private static void shove(EntityPlayerSP p, Figure f, double g) {
        double dx = p.posX - f.x, dz = p.posZ - f.z, d = Math.sqrt(dx * dx + dz * dz);
        if (d >= g || d < .01 || p.posY - f.y > 1.6 || f.y - p.posY > 1.8) return;
        // Whoever leans against it gets past in the end, however narrow the road is.
        double k = Math.min(.065, (g - d) * .3);
        p.motionX += dx / d * k;
        p.motionZ += dz / d * k;
    }
}
