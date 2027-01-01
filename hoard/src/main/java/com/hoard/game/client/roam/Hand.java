package com.hoard.game.client.roam;

import com.hoard.engine.gl.Stage;
import com.hoard.engine.glass.Hud;
import com.hoard.engine.land.Places;
import com.hoard.game.Hoard;
import com.hoard.game.client.Eyes;
import com.hoard.game.client.Noises;
import com.hoard.game.client.Passing;
import com.hoard.game.client.tale.Ours;
import com.hoard.game.client.ui.Controls;
import com.hoard.game.client.ui.Glass;
import com.hoard.game.client.ui.Hold;
import com.hoard.game.foe.Ways;
import com.hoard.game.world.HoardWorld;
import com.hoard.rpg.Haunts;

import net.minecraft.client.Minecraft;
import com.hoard.game.net.Wire;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Arranges the evening, and hopes nobody notices. It knows how the last while has been: fights, talk, long walking, the last thing worth
 * telling; and what is in front of our eyes. From that it decides whether now is the moment for one of the {@link Plays}, for some small
 * thing, or, mostly, for nothing at all.
 */
public final class Hand implements Eyes.Prop {
    static final Hand I = new Hand();
    /** Seconds of nothing in particular between two plays, after a fight, and after a hard one. */
    static final float BETWEEN = 240;
    private static final float AFTER = 35, AFTER_HARD = 120;
    private final Minecraft mc = Minecraft.getMinecraft();
    private World world;
    private float last = -1, looks, framed, unseen, wait;
    /** Seconds since: a fight, and how long that must be left alone; a play; talk; a small thing. */
    float sinceFight, leave, sincePlay, sinceTalk, sinceNote;
    private float hurt, health = -1;
    Play now;
    /** For trying one out: this one, here and now, whatever the time. */
    static String called;
    /** Bodies that have just been changed for real ones stay a moment, until those are there to be seen. */
    private static final List<Object[]> LEAVING = new ArrayList<Object[]>();
    private boolean keyWas;
    // Notes: those that are going on, how long until the next, and seconds of play so far.
    private final List<Note> notes = new ArrayList<Note>();
    private final Finder finder = new Finder();
    private float gap, heading, moved, sight, sinceCue = 999;
    /** The views we have come to already. */
    private final java.util.Set<String> shown = new java.util.HashSet<String>();
    double clock;
    private double wasX, wasZ;
    static String asked;
    /** What there was to notice, and when, for whoever wants to check how a walk has been. */
    public static final List<String> LOG = new ArrayList<String>();
    /** Whoever else can say something, and is not in a play. */
    static final List<java.util.function.Supplier<Body>> OTHERS = new ArrayList<java.util.function.Supplier<Body>>();

    private Hand() {
    }

    public static void register() {
        Eyes.PROPS.add(I);
        Glass.TELLERS.add((n, partial) -> I.tell(n));
        FMLCommonHandler.instance().bus().register(I);
        Passing.struck = I::swung;
        Mill.register();
        Wire.onClient("roam", I::joined);
    }

    private void clear() {
        now = null;
        notes.clear();
        shown.clear();
        finder.again();
        gap = 15;
        LEAVING.clear();
        Asides.clear();
        Town.clear();
        Trust.clear();
        last = -1;
        sincePlay = BETWEEN - 40;
        sinceFight = sinceTalk = 99;
        sinceNote = 0;
        leave = 0;
        health = -1;
    }

    /** All the bodies there are, for whoever wants to do something to every one. */
    List<Body> everybody() {
        List<Body> l = new ArrayList<Body>();
        if (now != null) l.addAll(now.cast);
        for (Play a : Asides.here()) l.addAll(a.cast);
        for (Play a : notes) l.addAll(a.cast);
        l.addAll(Town.everybody());
        return l;
    }

    // ---- a frame

    @Override
    public void set(Stage s, float partial) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || Hoard.land() == null || !HoardWorld.is(mc.theWorld)) return;
        if (mc.theWorld != world) {
            world = mc.theWorld;
            clear();
        }
        float dt = last < 0 ? 0 : Math.max(0, Math.min(.1f, s.time - last));
        last = s.time;
        remember(p, dt);
        // One that only waits, out of sight, gives way to one that matters more.
        if (now == null || !now.begun && (now.dear == 0 || now.far(p) > 60) && !seen(s, now.x, now.y + 1.4, now.z)) seek(s, p, dt);
        if (now != null) direct(s, p, dt);
        Asides.frame(s, p, dt);
        Town.frame(s, p, dt);
        Trust.frame(s, p, dt);
        little(s, p, dt);
        for (Iterator<Object[]> i = LEAVING.iterator(); i.hasNext(); ) {
            Object[] o = i.next();
            float left = (Float) o[1] - dt;
            o[1] = left;
            if (left <= 0) i.remove();
            else s.actors.add(((Body) o[0]).actor);
        }
    }

    /** What the last while was like. */
    private void remember(EntityPlayerSP p, float dt) {
        sinceFight += dt;
        sincePlay += dt;
        sinceTalk += dt;
        sinceNote += dt;
        sinceCue += dt;
        if (health >= 0 && p.getHealth() < health) hurt += health - p.getHealth();
        health = p.getHealth();
        if (Hold.on()) sinceTalk = 0;
        if ((looks -= dt) > 0) return;
        looks = .5f;
        if (Passing.fallen() || Passing.beset(34)) {
            if (sinceFight > 8) hurt = 0;
            sinceFight = 0;
            // Nothing at all at first. One has to hear one's own breath.
            gap = Math.max(gap, 16);
            leave = Passing.fallen() || hurt > p.getMaxHealth() * .4f ? AFTER_HARD : AFTER;
        }
    }

    /** Whether there is nothing that must not be disturbed. */
    boolean peace() {
        return sinceFight > leave && sinceTalk > 15 && !Hold.on() && !Passing.fallen();
    }

    private static boolean early() {
        int road = Ours.TALE.step("road");
        return road > 0 && road < 3;
    }

    // ---- the small things

    private void little(Stage s, EntityPlayerSP p, float dt) {
        clock += dt;
        // The way we are going, not every glance to the side.
        double mx = p.posX - wasX, mz = p.posZ - wasZ, m = Math.hypot(mx, mz);
        wasX = p.posX;
        wasZ = p.posZ;
        moved += ((dt > 0 && m < 3 && m / dt > 1 ? 1 : 0) - moved) * Math.min(1, dt * 1.5f);
        float want = moved > .5f && m > .001 ? (float) Math.toDegrees(Math.atan2(-mx, mz)) : s.yaw;
        heading += MathHelper.wrapAngleTo180_float(want - heading) * Math.min(1, dt * 1.6f);
        for (Iterator<Note> i = notes.iterator(); i.hasNext(); ) {
            Note n = i.next();
            if (n.live(s, p, dt)) continue;
            i.remove();
            // We never saw it. So it does not count, and there may be another soon.
            if (!n.seen) {
                write(n.id, -1);
                n.last = Math.min(n.last, clock - 480);
                gap = Math.min(gap, 5);
            }
        }
        if (Hold.on() || Passing.fallen() || mc.currentScreen != null) return;
        gap -= dt;
        boolean tired = sinceFight < leave && leave >= AFTER_HARD;
        if (asked == null && (gap > 0 || sinceFight < 15 || notes.size() > 3 || now != null && now.begun && !now.over)) return;
        // Under a roof or under the ground there is nothing passing by.
        if (Math.abs(com.hoard.rpg.Haunts.ground(Hoard.land(), (int) p.posX, (int) p.posZ) - p.posY) > 5 && p.onGround) return;
        if ((sight -= dt) < 0) {
            sight = 1;
            // The country has something to show here itself. One does not talk while somebody is singing.
            for (String kind : new String[]{"view ", "sight "}) for (Places.Place v : Hoard.places().like(kind)) {
                if (Math.hypot(v.x - p.posX, v.z - p.posZ) > 7 || Math.abs(v.y - p.posY) > 8 || !shown.add(v.name)) continue;
                write("(" + v.name + ")", 0);
                gap = Math.max(gap, 24 + (float) Math.random() * 12);
                sinceNote = 0;
                // One of our own dies down first, and then only now and again.
                if (sinceCue > 150 && sinceFight > 30 && Passing.cue("view")) sinceCue = 0;
                return;
            }
        }
        String here = Finder.region(p.posX, p.posZ);
        // Some places are for hearing the grass.
        boolean lonely = here.equals("downs") || here.equals("westering") || here.equals("cold") || here.equals("sorrow");
        tired |= lonely;
        Note n = finder.look(s, p, clock, heading, tired, asked);
        if (n == null || notes.contains(n)) return;
        asked = null;
        n.cast.clear();
        n.age = n.inView = n.unseen = 0;
        n.seen = n.over = false;
        n.last = clock;
        n.beat(0);
        n.set();
        notes.add(n);
        // Never on the beat; and rarer while there is something to get over.
        gap = tired ? 60 + (float) Math.random() * 30 : 25 + (float) Math.random() * 20;
    }

    void noticed(Note n, double far) {
        write(n.id, far);
        sinceNote = 0;
    }

    private void write(String what, double far) {
        EntityPlayerSP p = mc.thePlayer;
        if (LOG.size() > 300) LOG.remove(0);
        LOG.add(String.format("%.0f s  %s  %s  at %.0f %.0f %.0f", clock, what, far < 0 ? "not seen" : String.format("%.0f blocks off", far), p.posX, p.posY, p.posZ));
    }

    /** Somebody who lives here anyway has come into sight. That will do for a while. */
    public static boolean met(Stage s, String kind, double x, double y, double z) {
        if (!Sight.seen(s, x, y + .6, z)) return false;
        I.write("(" + kind + ")", Math.hypot(x - s.x, z - s.z));
        I.sinceNote = 0;
        I.gap = Math.max(I.gap, 14 + (float) Math.random() * 14);
        return true;
    }

    // ---- choosing one and putting it there

    private void seek(Stage s, EntityPlayerSP p, float dt) {
        if ((wait -= dt) > 0) return;
        wait = .8f;
        if (called != null && now == null) {
            for (Play o : Plays.all()) if (o.id.equals(called)) {
                double r = Math.toRadians(p.rotationYaw), far = (o.least + o.most) / 2;
                o.x = p.posX - Math.sin(r) * far;
                o.z = p.posZ + Math.cos(r) * far;
                o.y = Ways.floor(world, o.x, p.posY + 6, o.z, 20);
                o.yaw = p.rotationYaw + 180;
                start(o);
            }
            called = null;
            return;
        }
        // A little early, so that it is all there and going on by the time we come round the corner.
        if (sinceFight < leave - 10 || early()) return;
        Play best = null;
        double nearest = 1e9;
        double[] where = null;
        for (Play o : Plays.all()) {
            if (o == now || sincePlay < o.after - 15 || Ours.TALE.flag("play." + o.id) || !o.may()) continue;
            List<double[]> at = new ArrayList<double[]>();
            Places.Place m = Hoard.places().one(o.mark);
            if (m != null) at.add(new double[]{m.x, m.y, m.z, m.yaw});
            double[] own = o.stages();
            if (at.isEmpty()) for (int i = 0; i + 2 < own.length; i += 3) at.add(new double[]{own[i], Haunts.ground(Hoard.land(), (int) own[i], (int) own[i + 1]), own[i + 1], own[i + 2]});
            for (double[] a : at) {
                double d = Math.hypot(a[0] - p.posX, a[2] - p.posZ);
                // One that matters more goes first only once we are near it. From far off it would shut out everything on the way.
                double dear = d < 50 ? o.dear : 0;
                if (d > 105 || d < o.least + 14 || d - dear > nearest) continue;
                // What has been set already stays, unless this is a good deal nearer: we have turned off before we came to it.
                if (now != null && now.dear == 0 && dear == 0 && d > now.far(p) - 40) continue;
                if (d < 88 && seen(s, a[0], a[1] + 1.2, a[2]) || crowded(a[0], a[2])) continue;
                nearest = d - dear;
                best = o;
                where = a;
            }
        }
        if (best == null) return;
        best.x = where[0];
        best.y = where[1];
        best.z = where[2];
        best.yaw = (float) where[3];
        start(best);
        Passing.together(best.id, best.x, best.y, best.z, best.yaw, false);
    }

    /** What a friend of ours has come upon. We see the same one, in the same place, and it begins for both of us when it begins for either. */
    private void joined(NBTTagCompound t) {
        String id = t.getString("id");
        if (t.getString("do").equals("press")) {
            // A friend's hand on it is as good as ours.
            Play on = now != null && now.id.equals(id) ? now : null;
            for (Play a : Asides.here()) if (a.id.equals(id)) on = a;
            if (on != null && on.shared && mc.thePlayer != null) on.pressed(mc.thePlayer);
            return;
        }
        if (t.getString("do").equals("rouse")) {
            // It is a real one now, for a friend: then the one we have been looking at is not there any more.
            if (now == null) return;
            Body it = null;
            double near = 16;
            for (Body b : now.cast) {
                double d = Math.hypot(b.x - t.getDouble("x"), b.z - t.getDouble("z"));
                if (b.hidden || d >= near || !b.kind.equals(id)) continue;
                near = d;
                it = b;
            }
            if (it == null) return;
            now.begun = true;
            if (now.beat == 0) now.beat(1);
            now.struck(it);
            return;
        }
        if (now == null || !now.begun && !now.id.equals(id)) {
            now = null;
            for (Play o : Plays.all()) if (o.id.equals(id)) {
                o.x = t.getDouble("x");
                o.y = t.getDouble("y");
                o.z = t.getDouble("z");
                o.yaw = t.getFloat("yaw");
                start(o);
            }
        }
        if (now == null || !now.id.equals(id) || now.begun || !t.getBoolean("begun")) return;
        now.begun = true;
        now.beat(1);
    }

    private void start(Play o) {
        now = o;
        framed = 0;
        o.cast.clear();
        o.begun = o.over = false;
        o.beat(0);
        o.set();
    }

    /** A camp with somebody in it has a life of its own. */
    private static boolean crowded(double x, double z) {
        // What roams in the wild is never cleared, and has a smaller place of its own.
        for (Haunts.Camp c : Haunts.all()) if (Math.hypot(c.x - x, c.z - z) < (c.named ? 26 : 16) && !(c.named && Passing.flag("cleared." + c.name.replaceFirst("^camp ", "").replace(' ', '.')))) return true;
        return false;
    }

    /** Whether this place is before our eyes: in the picture, and nothing in between. */
    static boolean seen(Stage s, double x, double y, double z) {
        return ahead(s, x, z) > .5 && Ways.sees(Body.world(), s.x, s.y, s.z, x, y, z);
    }

    /** 1 is right in front of us, 0 to the side. */
    static double ahead(Stage s, double x, double z) {
        double dx = x - s.x, dz = z - s.z, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), r = Math.toRadians(s.yaw);
        return (-Math.sin(r) * dx + Math.cos(r) * dz) / d;
    }

    // ---- seeing it through

    private void direct(Stage s, EntityPlayerSP p, float dt) {
        Play o = now;
        o.t += dt;
        double far = o.far(p);
        if (!o.begun) {
            // It is given to us once, so it waits until we look, and until there is nothing else to look at.
            boolean good = far < o.most && far > o.least && peace() && ahead(s, o.x, o.z) > .8 && seen(s, o.x, o.y + 1.4, o.z);
            framed = good ? framed + dt : 0;
            if (framed > .45f || far < o.least && peace()) {
                o.begun = true;
                o.beat(1);
                Passing.together(o.id, o.x, o.y, o.z, o.yaw, true);
            } else if (far > 128) {
                now = null;
                return;
            }
        } else if (!o.over && far > o.leash) {
            o.left();
            o.end();
        }
        run(o, s, p, dt);
        if (o.over) {
            // They go when there is nobody left to see them go.
            // Nor is it over while something lies there that is ours to take.
            boolean any = !o.empty() && far < 70;
            for (Body b : o.cast) if (b.far(p) < 80 && (b.far(p) < 14 || seen(s, b.x, b.y + 1, b.z))) any = true;
            unseen = any ? 0 : unseen + dt;
            if (unseen > 1.5f || o.cast.isEmpty() && o.empty()) now = null;
        }
    }

    static void run(Play o, Stage s, EntityPlayerSP p, float dt) {
        o.play(dt, p);
        for (Body b : new ArrayList<Body>(o.cast)) {
            b.frame(dt, p);
            b.show(s);
        }
        o.show(s, dt);
    }

    static void done(Play o) {
        Passing.ask("flag", "play." + o.id);
        I.sincePlay = 0;
        I.unseen = 0;
    }

    static void leaving(Body b) {
        LEAVING.add(new Object[]{b, .16f});
    }

    // ---- being among us

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        EntityPlayerSP p = mc.thePlayer;
        if (e.phase != TickEvent.Phase.END || p == null || mc.isGamePaused() || !HoardWorld.is(mc.theWorld)) return;
        boolean key = Controls.TALK.isKeyDown() && mc.currentScreen == null, press = key && !keyWas;
        keyWas = key;
        for (Body b : everybody()) {
            double g = b.girth, dx = p.posX - b.x, dz = p.posZ - b.z, d = Math.sqrt(dx * dx + dz * dz);
            if (g <= 0 || d >= g || d < .01 || p.posY - b.y > b.tall || b.y - p.posY > 1.8 || b.flies || b.hidden) continue;
            p.motionX += dx / d * (g - d) * .3;
            p.motionZ += dz / d * (g - d) * .3;
        }
        if (Hold.on() || mc.currentScreen != null || Passing.busy()) return;
        Play on = now != null && now.hint(p) != null ? now : null;
        if (on == null) for (Play a : Asides.here()) if (a.hint(p) != null) on = a;
        if (on == null && Trust.here() != null && Trust.here().hint(p) != null) on = Trust.here();
        if (on == null) return;
        Glass.hint("{key.hoard.talk}  " + on.hint(p));
        if (press) {
            p.swingItem();
            on.pressed(p);
            if (on.shared) Passing.ask("press", on.id);
        }
    }

    private void swung(double[] a, double[] b, double thick) {
        List<Play> all = new ArrayList<Play>(Asides.here());
        if (now != null) all.add(now);
        for (Play o : all) o.swept(a, b);
        for (Play o : all) for (Body w : new ArrayList<Body>(o.cast)) {
            if (w.mercy > 0 || w.hidden) continue;
            double g = Math.max(.35, w.role.size().width / 2) + thick;
            for (int i = 0; i <= 6; i++) {
                double k = i / 6.0, x = a[0] + (b[0] - a[0]) * k - w.x, y = a[1] + (b[1] - a[1]) * k - w.y, z = a[2] + (b[2] - a[2]) * k - w.z;
                if (x * x + z * z > g * g || y < 0 || y > w.tall + .1) continue;
                double l = Math.max(.1, Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[2] - a[2]) * (b[2] - a[2])));
                w.jolt((b[0] - a[0]) / l, (b[2] - a[2]) / l);
                Noises.at("hit.flesh", w.x, w.y + w.tall * .6, w.z, .8f, 1);
                o.struck(w);
                break;
            }
        }
    }

    /** What they say, over their heads. One at a time, the latest. */
    private void tell(Hud.Now n) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || n.heard != null && n.heardSeen > .1f) return;
        Body best = null;
        List<Body> all = everybody();
        for (java.util.function.Supplier<Body> o : OTHERS) if (o.get() != null) all.add(o.get());
        for (Body b : all) if (b.says != null && b.far(p) < b.carries && (best == null || b.said < best.said)) best = b;
        if (best == null) return;
        float[] at = Glass.see(best.x, best.eyes() + .6, best.z);
        if (at[2] < .5f) return;
        n.heard = best.says;
        n.heardX = MathHelper.clamp_float(at[0], 60, n.wide - 60);
        n.heardY = Math.max(64, at[1]);
        n.heardSeen = Math.min(1, Math.min(best.said * 4, (best.saysFor - best.said) * 2));
    }
}
