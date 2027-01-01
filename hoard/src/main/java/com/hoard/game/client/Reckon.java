package com.hoard.game.client;

import com.hoard.engine.cast.Ease;
import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Family;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Skill;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Locale;

/**
 * The end of somebody grand who has nothing left to stand on. We step in and what we hold goes into the one place that is open; they come
 * up with us on them; and down it goes, with all of us behind it. Both sides read the same watch, and while it is in them our eyes hang
 * on that place on their body, so that hands, steel and body stay together whatever they do. Nothing can touch us meanwhile, and our feet
 * stay on the ground they were on. A dragon has its own way of lying there, and gets the short one.
 */
final class Reckon {
    /** Seconds: it goes in, it is driven home, we have our eyes back, we have our hands back. */
    static final float IN = .35f, HOME = 1.42f, FREE = 1.98f;
    /** The same for somebody who has no ending of his own. */
    private static final float HOLD = .27f, ENDS = .64f, OVER = 1.02f;
    /** Our watch, and where in the swing of our hands that is. */
    private static final float[] WATCH = {0, IN, 1.27f, HOME, 2.3f}, SWING = {0, HOLD, .565f, ENDS, 1.15f};
    /** The same watch, and how far down we look: level, down at it, up at him as he comes up, and down over him. */
    private static final float[] EYES = {0, .35f, .55f, .95f, 1.27f, 1.44f, 1.6f, 2}, PITCH = {8, 11, 4, -13, -16, 24, 21, 12}, LEAN = {0, -3, 2, -5, -7, 5, 3, 0};
    private static EntityFoe on;
    private static Seen seen;
    private static float t, swungTo;
    private static boolean held, ended, pushed;
    private static int turns;
    private static float ox, oy, oz;
    private static boolean hung;

    private Reckon() {
    }

    static boolean on() {
        return on != null;
    }

    static void clear() {
        on = null;
        seen = null;
        Feel.barsTo = 0;
    }

    /** Whether there is somebody in front of us who can be ended. */
    static boolean ready(EntityPlayerSP p) {
        return who(p) != null;
    }

    /** Who has just had his: there is one to each time he goes down. */
    private static EntityFoe spent;
    private static long spentUntil;

    /** Whether it is this one. */
    static boolean near(EntityPlayerSP p, EntityFoe e) {
        return on == null && p != null && who(p) == e;
    }

    /** Where we go for it, and half as wide as it is there. A dragon lies with its head far from its middle: whichever of the two is nearer. */
    private static double[] spot(EntityPlayerSP p, EntityFoe e) {
        double[] middle = {e.posX, e.posY + e.height * .62, e.posZ, e.width / 2};
        Seen o = e.kind.way == com.hoard.rpg.Foe.Way.DRAGON ? Cast.seen(e) : null;
        if (o == null || o.open() || !o.pose.model.has("head")) return middle;
        double[] h = o.bone("head"), head = {h[0] + h[3] * 1.7, h[1] + h[4] * 1.7, h[2] + h[5] * 1.7, 1.3};
        return gap(p, head) < gap(p, middle) ? head : middle;
    }

    private static double gap(EntityPlayerSP p, double[] q) {
        return Math.sqrt((q[0] - p.posX) * (q[0] - p.posX) + (q[2] - p.posZ) * (q[2] - p.posZ)) - q[3];
    }

    private static EntityFoe who(EntityPlayerSP p) {
        EntityFoe best = null;
        double most = .55;
        net.minecraft.util.Vec3 look = p.getLook(1);
        for (EntityFoe e : Fight.I.foes(p, 12)) {
            if (!e.open() || e == spent && System.nanoTime() < spentUntil) continue;
            // A friend has him already.
            Seen o = Cast.seen(e);
            if (o != null && o.end >= 0) continue;
            double[] q = spot(p, e);
            double dx = q[0] - p.posX, dz = q[2] - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), flat = Math.max(.1, Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord));
            double reach = Fight.I.weapon().family.melee() ? 3.6 : 4.4;
            if (l - q[3] > reach || Math.abs(e.posY - p.posY) > 2 + e.height * .3) continue;
            double k = (dx * look.xCoord + dz * look.zCoord) / l / flat;
            if (k <= most || !Fight.I.clear(new net.minecraft.util.Vec3(p.posX, p.posY + 1.4, p.posZ), new net.minecraft.util.Vec3(q[0] - dx / l * q[3], e.posY + Math.min(1.2, e.height * .6), q[2] - dz / l * q[3]))) continue;
            most = k;
            best = e;
        }
        return best;
    }

    static void begin(Stage s, EntityPlayerSP p) {
        on = who(p);
        if (on == null) return;
        t = swungTo = 0;
        held = ended = pushed = hung = false;
        seen = Cast.seen(on);
        if (seen != null && !seen.open()) seen = null;
        if (seen != null) seen.end(p.posX, p.posZ);
        Fight f = Fight.I;
        if (f.guard) f.lower();
        f.slide = -1;
        f.play(Moves.of(f.weapon().family.name().toLowerCase(Locale.ROOT) + ".reckon." + (1 + turns++ % 2)), 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("foe", on.getEntityId());
        // In the world's own time, which is slow meanwhile, so this is more than enough.
        tag.setFloat("for", seen == null ? OVER : FREE);
        Wire.toServer("reckon", tag);
        if (seen == null) on.hold(ENDS);
        Mine.target = on;
        Feel.slow(.22f, seen == null ? .62f : HOME, .1f);
        Feel.barsTo = .7f;
        Feel.kick(0, -.8f, 0);
        Noises.near("reckoning.start", 1, 1);
        Music.duck(.9, .05);
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        EntityFoe e = on;
        // It runs by our own watch: the world is what is slow.
        if (seen != null) {
            grand(s, p, dt);
            return;
        }
        float was = t;
        t += Feel.real;
        Fight f = Fight.I;
        f.t = t;
        double[] to = spot(p, e);
        if (!ended) {
            Fight.face(p, to[0], to[1], to[2], .22f);
            Feel.wide = -13 * Math.min(1, t / .2f);
        }
        double dx = to[0] - p.posX, dz = to[2] - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), wx = dx / l, wz = dz / l;
        EntityFoe.Touch q = Fight.touch(e, new double[]{s.x, s.y, s.z}, to, .2);
        double[] at = q == null ? new double[]{to[0] - wx * to[3], to[1], to[2] - wz * to[3]} : new double[]{q.x, q.y, q.z};
        if (!held && t >= HOLD) {
            held = true;
            Fx.hit(at[0], at[1], at[2], wx, 0, wz, e.kind.made, .8f, false);
            e.feel(wx, wz, .6f, .1f);
            Noises.at("hit." + e.kind.made, at[0], at[1], at[2], 1, .9f);
            Feel.kick(0, -1.4f, .8f);
            Feel.rattle(.2f);
            if (f.weapon().family == Family.STAFF) Flights.flare(at[0], at[1], at[2], Flights.colour(f.weapon()), .8f);
        }
        if (!ended && t >= ENDS) {
            ended = true;
            end(s, p, e, at, wx, wz);
        }
        if (was < ENDS - .06f && t >= ENDS - .06f) Noises.swing(f.weapon().family == Family.KNIVES ? "knife" : f.weapon().family == Family.STAFF ? "staff" : "heavy", 0, 1, .9f);
        if (ended) Feel.barsTo = 0;
        if (t >= OVER || !ended && e.isDead) {
            clear();
            f.stop();
        }
    }

    private static float along(float[] at, float[] v, float x) {
        int i = 1;
        while (i < at.length - 1 && x > at[i]) i++;
        return v[i - 1] + (v[i] - v[i - 1]) * Ease.clamp((x - at[i - 1]) / (at[i] - at[i - 1]));
    }

    private static float eased(float[] at, float[] v, float x) {
        int i = 1;
        while (i < at.length - 1 && x > at[i]) i++;
        return v[i - 1] + (v[i] - v[i - 1]) * Ease.soft(Ease.clamp((x - at[i - 1]) / (at[i] - at[i - 1])));
    }

    private static void grand(Stage s, EntityPlayerSP p, float dt) {
        EntityFoe e = on;
        Fight f = Fight.I;
        // Its watch is ours; it is a watch that has stopped when it is gone, and then we go on alone.
        if (!e.isDead && seen.end >= t) t = seen.end;
        else if (ended) t += Math.min(.12f, Feel.real);
        else {
            // Gone from under our hands before we were done.
            clear();
            f.stop();
            return;
        }
        f.t = along(WATCH, SWING, t);
        double[] at = place();
        double dx = e.posX - p.posX, dz = e.posZ - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), wx = dx / l, wz = dz / l;
        if (!ended) {
            Fight.face(p, e, .22f);
            Feel.wide = -9 * Ease.soft(t / .3f);
        }
        if (!held && t >= IN) {
            held = true;
            Fx.hit(at[0], at[1], at[2], wx, .2, wz, e.kind.made, 1.1f, false);
            Noises.at("hit." + e.kind.made + ".heavy", at[0], at[1], at[2], 1, 1.1f);
            Noises.at(e.kind.voice + ".hurt", at[0], at[1], at[2], 1.4f, .8f);
            Feel.kick(0, -2.4f, 1.4f);
            Feel.rattle(.36f);
            Feel.nudge(0, 0, -.1f);
            seen.endHeld = .05f;
            if (f.weapon().family == Family.STAFF) Flights.flare(at[0], at[1], at[2], Flights.colour(f.weapon()), .8f);
        }
        // Up he comes: what is in him works, a little at a time.
        if (held && !ended && (int) (t * 5) != (int) (swungTo * 5)) {
            Fx.hit(at[0], at[1], at[2], wx * .3, .8, wz * .3, e.kind.made, e.kind.made.equals("flesh") ? .22f : .07f, false);
            Feel.rattle(.13f);
        }
        if (swungTo < HOME - .07f && t >= HOME - .07f) Noises.swing(f.weapon().family == Family.KNIVES ? "knife" : f.weapon().family == Family.STAFF ? "staff" : "heavy", 0, 1, .8f);
        if (!ended && t >= HOME) {
            ended = true;
            seen.endHeld = .13f;
            end(s, p, e, at, wx, wz);
            Fx.dust(e.posX, e.posY, e.posZ, 2 + e.width * .4, 6);
            Music.duck(.7, .02);
        }
        if (ended && !pushed && t >= 1.62f) {
            // Off him, with a hand on his shoulder.
            pushed = true;
            p.motionX = -wx * .42;
            p.motionZ = -wz * .42;
            Feel.kick(0, -1.2f, 0);
        }
        if (ended) {
            Feel.barsTo = 0;
            // He is down there now, and that is where we shall be looking when our eyes are our own again.
            float down = (12 - p.rotationPitch) * (1 - (float) Math.exp(-Feel.real * 9));
            p.rotationPitch += down;
            p.prevRotationPitch += down;
        }
        swungTo = t;
        if (t >= FREE) {
            clear();
            f.stop();
        }
    }

    private static double[] place() {
        float[] m = seen.pose.mark("weak");
        return seen.world(m);
    }

    /** How far in front of our eyes that place is when what we hold is in it. */
    private static double deep() {
        Family f = Fight.I.weapon().family;
        return f == Family.GREAT ? 2.05 : f == Family.SWORD ? 1.8 : f == Family.KNIVES ? 1.5 : 1.35;
    }

    /** Last of all, when everything else has had its say: our eyes hang on that place, and look where the weight goes. */
    static void view(Stage s) {
        if (on == null || seen == null) return;
        float b = Ease.soft(t / .32f) * (1 - Ease.soft((t - 1.52f) / (FREE - 1.52f)));
        if (b <= 0) return;
        double[] at = place();
        double dx = on.posX - s.x, dz = on.posZ - s.z;
        float to = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = eased(EYES, PITCH, t);
        double yaw = Math.toRadians(to), down = Math.toRadians(pitch), deep = deep();
        // The place sits a hand under the middle of the glass, which is where the steel points.
        double fx = -Math.sin(yaw) * Math.cos(down), fy = -Math.sin(down), fz = Math.cos(yaw) * Math.cos(down);
        float wx = (float) (at[0] - fx * deep - s.x), wy = (float) (at[1] - fy * deep + .2 * Math.cos(down) - s.y), wz = (float) (at[2] - fz * deep - s.z);
        // Nobody's neck does what his body does in the tenth of a second after the blow.
        float k = !hung ? 1 : 1 - (float) Math.exp(-Math.max(.001f, Feel.real) * (t > 1.27f ? 16 : 40));
        hung = true;
        ox += (wx - ox) * k;
        oy += (wy - oy) * k;
        oz += (wz - oz) * k;
        s.x += ox * b;
        s.y += oy * b;
        s.z += oz * b;
        double g = Fx.ground(s.x, s.y + 1, s.z, 4);
        if (!Double.isNaN(g)) s.y = Math.max(s.y, g + .95);
        s.yaw += net.minecraft.util.MathHelper.wrapAngleTo180_float(to - s.yaw) * b;
        s.pitch += (pitch - s.pitch) * b;
        s.roll += eased(EYES, LEAN, t) * b;
    }

    private static void end(Stage s, EntityPlayerSP p, EntityFoe e, double[] at, double wx, double wz) {
        spent = e;
        spentUntil = System.nanoTime() + 3000000000L;
        Family f = Fight.I.weapon().family;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("foe", e.getEntityId());
        tag.setBoolean("end", true);
        Fight.put(tag, "a", at[0], at[1], at[2]);
        Fight.put(tag, "w", wx, .35, wz);
        Wire.toServer("reckon", tag);
        e.feel(wx, wz, 1, .16f);
        Fx.hit(at[0], at[1], at[2], wx, .5, wz, e.kind.made, 1.6f, true);
        Fx.hit(at[0], at[1] + .1, at[2], 0, 1, 0, e.kind.made, .5f, false);
        Fx.mote("ring").at(at[0], at[1], at[2]).size(.4, 17).colour(0xFFF0C8).glow(1.5, .7).life(.2);
        Fx.mote("slash").at(at[0], at[1], at[2]).size(2.6, -3).turn(f == Family.GREAT ? 20 : 60, 0).colour(0xFFFFFF).glow(1.6, .8).life(.09).fade(0);
        Fx.lamp(at[0], at[1], at[2], 0xFFE0B0, 3, 9, .3);
        double g = Fx.ground(e.posX, e.posY + .5, e.posZ, 3);
        if (!Double.isNaN(g)) {
            Fx.dust(e.posX, g, e.posZ, 1.3, 4);
            Fx.mark("ring", e.posX, g, e.posZ, 1, 26, 0, 0xFFE8C0, .7, 1, .3);
            if (f == Family.GREAT) Fight.slam(e.posX - wx * .6, g, e.posZ - wz * .6, 1.3f);
            if (Fight.I.knows(Skill.RECKONER)) Fx.mark("ring", e.posX, g, e.posZ, 2, 70, 0, 0xFFC890, .8, 1.4, .5);
        }
        if (f == Family.STAFF) {
            int c = Flights.colour(Fight.I.weapon());
            for (int i = 0; i < 40; i++) Fx.mote("spark").at(at[0], at[1], at[2]).going(wx * 6 + Fx.spread(9), Fx.spread(7) + 2, wz * 6 + Fx.spread(9)).size(.18, -.2).air(6, 1.6).colour(i % 3 == 0 ? 0xFFFFFF : c).glow(2.4, 1).life(.3 + Fx.R.nextDouble() * .5);
            Noises.at("spell.ward.burst", at[0], at[1], at[2], 1, .9f);
        }
        Noises.at("reckoning.end", at[0], at[1], at[2], 1.2f, 1);
        Noises.at("hit." + e.kind.made + ".heavy", at[0], at[1], at[2], 1, .85f);
        Feel.stop(.13f);
        Feel.slow(.35f, .3f, .2f);
        Feel.punch = 1;
        Feel.wide = 5;
        Feel.flash(1, .96f, .86f, .26f, .09f);
        Feel.rattle(.7f);
        Feel.kick(0, 2.4f, 1.6f);
        Fight.I.hitAt = Fight.I.killedAt = Feel.now();
    }

    /** To just the right distance, and there we stay. The world is slow, so we are not. */
    static void walk(EntityPlayerSP p) {
        double[] q = spot(p, on);
        double dx = q[0] - p.posX, dz = q[2] - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), off = l - q[3] - (Fight.I.weapon().family == Family.KNIVES ? 1.05 : 1.45);
        double v = ended ? 0 : Math.max(-.3, Math.min(1.1, off * .55));
        if (seen != null) {
            if (pushed) return;
            v = ended ? 0 : Math.max(-.2, Math.min(.5, off * .4));
        }
        p.motionX = dx / l * v;
        p.motionZ = dz / l * v;
        p.motionY = Math.min(p.motionY, 0);
    }
}
