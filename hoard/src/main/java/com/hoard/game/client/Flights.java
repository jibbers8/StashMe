package com.hoard.game.client;

import com.hoard.engine.arms.Arsenal;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Pose;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.fight.Blow;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Move;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/** Whatever leaves our hands: arrows, bolts, a knife, a shield, a beam, and the crack that runs on from a heavy blow. It strikes where it is seen to strike. */
final class Flights {
    /** The eye this frame looks from. */
    static Stage s;

    private static class Shot {
        String kind;
        Move move;
        double x, y, z, vx, vy, vz;
        float fall, thick, much = 1, age, most = 4, spin;
        boolean best, big, sure, back, spent;
        int through, colour, hand;
        /** Turning where it is for so much longer; until it next touches everybody near. */
        float stays, again;
        EntityFoe after;
        final Set<Integer> had = new HashSet<Integer>();
        Stage.Actor actor;
        final double[] tail = new double[10 * 3];
        int tails;

        double speed() {
            return Math.sqrt(vx * vx + vy * vy + vz * vz);
        }
    }

    /** Something of ours, stuck in somebody or in something. */
    private static final class Pin {
        Stage.Actor actor;
        EntityFoe in;
        double x, y, z;
        float yaw, pitch, turned, left;
        boolean live;
    }

    private static final class Crack {
        double x, y, z, ax, az, gone, marked, far;
        float much;
        boolean throwsUp;
        final Set<Integer> had = new HashSet<Integer>();
    }

    private static final List<Shot> SHOTS = new ArrayList<Shot>();
    private static final List<Pin> PINS = new ArrayList<Pin>();
    private static final List<Crack> CRACKS = new ArrayList<Crack>();
    private static Pin wasp;
    /** Which of the two is out of the hand. */
    private static final boolean[] OUT = new boolean[2];
    private static int darts;
    private static float beamHit, releases, snuffIn = -1;
    private static boolean beaming, seven;
    private static final double[] END = new double[3], CORE = new double[3];

    private Flights() {
    }

    static void clear() {
        SHOTS.clear();
        PINS.clear();
        CRACKS.clear();
        wasp = null;
        OUT[0] = OUT[1] = false;
        beaming = false;
        snuffIn = -1;
        releases = 0;
    }

    static int colour(Weapon w) {
        return w.is("crook") ? 0xC8E878 : w.is("chandelier") ? 0xFFC468 : w.is("dowser") ? 0x7CC4FF : 0xC488FF;
    }

    /** Whether something of that kind is out there. */
    static boolean out(String kind) {
        for (Shot o : SHOTS) if (o.kind.equals(kind)) return true;
        return kind.equals("wasp") && wasp != null;
    }

    /** Whether that hand has thrown what it had, 0 the right one. */
    static boolean away(int hand) {
        return OUT[hand] || hand == 1 && out("wasp");
    }

    static boolean releasing() {
        return releases > 0;
    }

    // ---- where from and where to

    /** Where the crosshair rests: on somebody, on something, or far off. Fills in the place; gives whoever it is. */
    static EntityFoe aim(double far, double thick, double[] to) {
        double[] a = {s.x, s.y, s.z}, b = Fight.look(s, far, 0, 0, new double[3]);
        MovingObjectPosition m = Minecraft.getMinecraft().theWorld.rayTraceBlocks(new Vec3(a[0], a[1], a[2]), new Vec3(b[0], b[1], b[2]), false, true, false);
        if (m != null) {
            b[0] = m.hitVec.xCoord;
            b[1] = m.hitVec.yCoord;
            b[2] = m.hitVec.zCoord;
        }
        EntityFoe best = null;
        double near = 2;
        for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, far)) {
            EntityFoe.Touch q = Fight.touch(e, a, b, thick);
            if (q == null || q.along > near) continue;
            near = q.along;
            best = e;
            to[0] = q.x;
            to[1] = q.y;
            to[2] = q.z;
        }
        if (best == null) System.arraycopy(b, 0, to, 0, 3);
        return best;
    }

    /** The lit end of the staff, or the head of the arrow, in the world. */
    static double[] tip() {
        float[] t = Hands.I.arms.tip;
        double k = Hands.wide(s);
        return Fight.turn(s, t[0] * k, t[1] * k, t[2], new double[3]);
    }

    private static Shot shot(String kind, Move m, double[] from, double[] to, double speed, double turned) {
        Shot o = new Shot();
        o.kind = kind;
        o.move = m;
        o.x = from[0];
        o.y = from[1];
        o.z = from[2];
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2], l = Math.max(.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), a = Math.toRadians(turned), c = Math.cos(a), n = Math.sin(a);
        o.vx = (dx * c - dz * n) / l * speed;
        o.vy = dy / l * speed;
        o.vz = (dz * c + dx * n) / l * speed;
        o.thick = m == null ? .3f : m.thick;
        SHOTS.add(o);
        return o;
    }

    /** A thing we hold, let go of: it lies along the way it flies. */
    private static Stage.Actor thing(String model, float scale) {
        Pose p = new Pose(Arsenal.of(model));
        p.turn("grip", -90, 0, 0);
        Stage.Actor a = new Stage.Actor(p.settle());
        a.scale = scale;
        return a;
    }

    private static void point(Stage.Actor a, double vx, double vy, double vz) {
        a.yaw = (float) Math.toDegrees(Math.atan2(-vx, vz));
        a.pitch = (float) -Math.toDegrees(Math.atan2(vy, Math.sqrt(vx * vx + vz * vz)));
    }

    // ---- what is let go

    static void arrow(EntityPlayerSP p, float k, boolean best) {
        Weapon w = Fight.I.weapon();
        double[] from = Fight.look(s, .7, .1, -.09, new double[3]), to = new double[3];
        aim(80, .1, to);
        Move m = Moves.of(best ? "bow.perfect" : "bow.loose");
        if (w.is("longwait") && best) {
            // Through everybody, and a good way into the hill behind. Let go too soon, it is an arrow like any other.
            Shot o = shot("arrow", Moves.of("longwait.1"), from, to, 120, 0);
            o.fall = 1;
            o.much = 1;
            o.best = o.big = true;
            o.through = 99;
            o.actor = thing("arrow", 1.7f);
            Fx.mote("ring").at(from[0], from[1], from[2]).size(.3, 14).colour(0xFFE8B0).glow(1.8, .9).life(.2);
            Fx.lamp(from[0], from[1], from[2], 0xFFE0A0, 2, 8, .2);
            Fx.dust(p.posX, p.posY, p.posZ, 1, 3);
            return;
        }
        Shot o = shot("arrow", m, from, to, best ? 78 : 36 + 30 * k, 0);
        o.fall = best ? 4 : 11;
        o.much = best ? 1 : .5f + 1.1f * k;
        o.best = best;
        o.through = best ? 1 : 0;
        o.actor = thing("arrow", 1);
    }

    /** Five at once, and none of them for long. */
    static void fan(EntityPlayerSP p) {
        double[] from = Fight.look(s, .7, .05, -.12, new double[3]), to = new double[3];
        aim(9, .2, to);
        for (int i = 0; i < 5; i++) {
            Shot o = shot("arrow", Moves.of("threestring.1"), from, to, 58 + Fx.spread(4), (i - 2) * 6.5 + Fx.spread(1));
            o.vy += Fx.spread(1.6);
            o.fall = 9;
            o.most = .17f;
            o.actor = thing("arrow", .8f);
        }
        for (int i = 0; i < 10; i++) Fx.mote("feather").at(from[0], from[1], from[2]).going(Fx.spread(3), Fx.spread(2), Fx.spread(3)).size(.12, 0).air(3, 3).colour(0xE8DCC0).glow(.3, .9).turn(Fx.R.nextInt(360), Fx.spread(400)).life(.5);
    }

    /** One stitch. */
    static void dart(EntityPlayerSP p) {
        double[] to = new double[3];
        aim(40, .1, to);
        Shot o = shot("arrow", Moves.of("kitestring.1"), Fight.look(s, .7, .04, -.10, new double[3]), to, 60, Fx.spread(.9));
        o.vy += Fx.spread(.6);
        o.fall = 5;
        o.hand = 1;
        o.colour = 0xB8A0FF;
        o.actor = thing("arrow", .55f);
        flare(o.x, o.y, o.z, 0xA898FF, .35f);
    }

    /** One of The Wasps, out and home. */
    static void bee(EntityPlayerSP p, Move m) {
        int hand = m.id.equals("wasps.2") ? 1 : 0;
        double[] to = new double[3];
        EntityFoe e = aim(m.reach, .4, to);
        Shot o = shot("bee", m, Fight.look(s, .7, hand == 0 ? .14 : -.14, -.12, new double[3]), to, 34, 0);
        o.after = e == null ? Fight.I.ahead(p, m.reach, .95) : e;
        o.hand = hand;
        o.most = m.reach / 34;
        o.actor = thing("wasps", .9f);
        OUT[hand] = true;
        Noises.arm("wasps", "throw", hand == 0 ? 1 : -1, 1, 1);
    }

    /** All that burnt on Candlewright, in one go. */
    static void wave(EntityPlayerSP p, Move m, float much, float flame) {
        double[] to = Fight.look(s, 10, 0, 0, new double[3]);
        Shot o = shot("wave", m, Fight.look(s, 1.2, 0, -.35, new double[3]), to, 19, 0);
        o.much = much;
        o.thick = .5f + .08f * flame;
        o.through = 99;
        o.most = .22f + .035f * flame;
        o.colour = 0xFFA040;
        Feel.punch = Math.max(Feel.punch, .1f + .03f * flame);
        Feel.rattle(.03f * flame);
        Fx.lamp(o.x, o.y, o.z, 0xFF9A40, .4 * flame, 10, .4);
    }

    /** One more of them is burning. */
    static void kindled(int i) {
        double[] at = place(i);
        flare(at[0], at[1], at[2], 0xFFC468, .5f + (i == 6 ? 1 : 0));
    }

    /** The Snuffer draws in its breath: everybody within a few steps of the place in front of us comes along. */
    static void breathe(EntityPlayerSP p, float seconds) {
        double[] to = new double[3];
        EntityFoe e = aim(4.6, .8, to);
        if (e == null) e = Fight.I.ahead(p, 5, .8);
        if (e != null) {
            to[0] = e.posX;
            to[1] = e.posY + e.height * .5;
            to[2] = e.posZ;
        }
        System.arraycopy(to, 0, CORE, 0, 3);
        snuffIn = seconds;
        snuff(true);
    }

    /** A bolt out of a staff. It leans a little towards whoever is meant. */
    static void bolt(EntityPlayerSP p, Move m, boolean big) {
        double[] to = new double[3];
        EntityFoe e = aim(m.reach, .5, to);
        if (e == null) e = Fight.I.ahead(p, 26, .965);
        Shot o = shot("bolt", m, tip(), to, m.heavy ? 34 : 29, 0);
        o.after = e;
        o.big = big;
        o.much = big ? 2.2f : Fight.I.much;
        o.thick = big ? .7f : m.thick;
        o.colour = colour(Fight.I.weapon());
        o.most = 1.6f;
        flare(o.x, o.y, o.z, o.colour, big || m.heavy ? 1.5f : 1);
        Noises.arm("crook", "bolt", 0, 1, big ? .72f : m.heavy ? .85f : .96f + Fx.R.nextFloat() * .1f);
        Feel.kick(0, big ? -1.4f : m.heavy ? -1 : -.45f, 0);
    }

    static void flare(double x, double y, double z, int rgb, float much) {
        Fx.mote("star").at(x, y, z).size(.42 * much, -2).turn(Fx.R.nextFloat() * 90, 0).colour(0xFFFFFF).glow(2.4, 1).life(.08).fade(0);
        // Not for what comes ten times a second: its ring would never go.
        if (much >= .5f) Fx.mote("ring").at(x, y, z).size(.15, 5 * much).colour(rgb).glow(1.6, .8).life(.14);
        Fx.lamp(x, y, z, rgb, 1.2 * much, 6, .16);
        for (int i = 0; i < 6 * much; i++) Fx.mote("spark").at(x, y, z).going(Fx.spread(3), Fx.spread(3), Fx.spread(3)).size(.09, -.15).air(2, 3).colour(rgb).glow(2, 1).life(.2 + Fx.R.nextDouble() * .2);
    }

    static void shield(Stage s, EntityPlayerSP p, Move m, float much, int catches) {
        double[] to = new double[3];
        EntityFoe e = aim(m.reach, .6, to);
        Shot o = shot("shield", m, Fight.look(s, .8, -.1, -.2, new double[3]), to, 27 + 2.5 * catches, 0);
        o.much = much;
        if (m.heavy) {
            // Told to stay.
            o.stays = 1.5f;
            o.much = 1;
        }
        o.best = catches > 1;
        o.after = e == null ? Fight.I.ahead(p, 16, .94) : e;
        o.through = 3 + catches;
        o.most = m.heavy ? .45f : .75f;
        o.actor = new Stage.Actor(new Pose(Arsenal.of("fetch.shield")).settle());
        o.actor.scale = .9f;
        Noises.arm("fetch", m.heavy ? "heavy" : "swing", -1, 1, 1 + .05f * catches);
        Feel.kick(1, -1, -1.4f);
    }

    static void wasp(Stage s, EntityPlayerSP p) {
        if (wasp != null) drop();
        double[] to = new double[3];
        aim(30, .25, to);
        Shot o = shot("wasp", Moves.of("knives.heavy"), Fight.look(s, .7, -.12, -.12, new double[3]), to, 44, 0);
        o.fall = 5;
        o.much = Fight.I.much;
        o.most = 1.1f;
        o.actor = thing("wasps.off", .9f);
        Noises.near("swing.knife", 1, .9f);
    }

    private static void drop() {
        PINS.remove(wasp);
        wasp = null;
    }

    /** If the thrown one is stuck in somebody, takes us there, behind them. */
    static boolean fetch(EntityPlayerSP p) {
        if (wasp == null || wasp.in == null || wasp.in.isDead) return false;
        EntityFoe e = wasp.in;
        double yaw = Math.toRadians(e.renderYawOffset), far = e.width / 2 + 1.1;
        double[] there = {e.posX + Math.sin(yaw) * far, e.posY, e.posZ - Math.cos(yaw) * far};
        Vec3 eye = new Vec3(p.posX, p.posY + 1.4, p.posZ);
        if (!Fight.I.clear(eye, new Vec3(there[0], there[1] + 1.4, there[2])) || Double.isNaN(Fx.ground(there[0], there[1] + 1, there[2], 4))) {
            // No room behind; in front will do.
            double dx = p.posX - e.posX, dz = p.posZ - e.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            there[0] = e.posX + dx / l * far;
            there[2] = e.posZ + dz / l * far;
            if (!Fight.I.clear(eye, new Vec3(there[0], there[1] + 1.4, there[2]))) return false;
        }
        for (int i = 0; i < 14; i++) {
            double k = i / 14.0;
            Fx.mote("feather").at(p.posX + (there[0] - p.posX) * k, p.posY + 1 + (there[1] - p.posY) * k + Fx.spread(.4), p.posZ + (there[2] - p.posZ) * k).size(.16, -.2).colour(0xFFD060).glow(1.6, .9).turn(Fx.R.nextInt(360), 300).life(.25 + k * .2);
        }
        Fight.I.leap(there[0], there[1], there[2], e);
        Fight.I.marked.put(e.getEntityId(), Feel.now() + 6);
        Feel.punch = .5f;
        drop();
        return true;
    }

    /** Everything that was waiting goes, one after another; or the beam ends. */
    static void release(EntityPlayerSP p) {
        if (Fight.I.weapon().is("chandelier")) {
            releases = .001f;
            seven = Fight.I.waiting >= 7;
        }
        beaming = false;
    }

    private static void snuff(boolean in) {
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("in", in);
        Fight.put(t, "a", CORE[0], CORE[1], CORE[2]);
        Wire.toServer("snuff", t);
    }

    // ---- the beam

    static void beam(Stage s, EntityPlayerSP p, float dt) {
        Weapon w = Fight.I.weapon();
        int c = colour(w);
        Move m = Moves.of("dowser.1");
        double[] from = tip(), to = new double[3];
        if (!beaming) {
            beaming = true;
            beamHit = .05f;
            flare(from[0], from[1], from[2], c, 1.4f);
        }
        EntityFoe e = aim(m.reach, m.thick, to);
        System.arraycopy(to, 0, END, 0, 3);
        ribbon(s, from, to, .19f, .95f, c);
        s.lamps.add(new Stage.Lamp(to[0], to[1], to[2], (c >> 16 & 255) / 170f, (c >> 8 & 255) / 170f, (c & 255) / 170f, 6));
        if (Fx.R.nextFloat() < dt * 70) Fx.mote("spark").at(to[0], to[1], to[2]).going(Fx.spread(4), Fx.R.nextDouble() * 3, Fx.spread(4)).size(.1, -.15).air(7, 1).colour(c).glow(2.2, 1).life(.3);
        if (Fx.R.nextFloat() < dt * 30) {
            double k = Fx.R.nextDouble();
            Fx.mote("glow").at(from[0] + (to[0] - from[0]) * k, from[1] + (to[1] - from[1]) * k, from[2] + (to[2] - from[2]) * k).going(Fx.spread(.5), .3, Fx.spread(.5)).size(.12, -.15).colour(c).glow(1.4, .7).life(.5);
        }
        Feel.rattle(.02f);
        List<double[]> links = new ArrayList<double[]>();
        List<EntityFoe> hit = new ArrayList<EntityFoe>();
        if (e != null) {
            hit.add(e);
            for (int i = 0; i < 3; i++) {
                EntityFoe n = next(hit.get(hit.size() - 1), hit, 6.5);
                if (n == null) break;
                double[] a = i == 0 ? to : links.get(links.size() - 1), b = {n.posX, n.posY + n.height * .6, n.posZ};
                ribbon(s, a, b, .14f, .85f, c);
                links.add(b);
                hit.add(n);
            }
        }
        if ((beamHit -= dt) > 0) return;
        beamHit += .1f;
        if (beamHit < 0) beamHit = 0;
        Noises.near("staff.hit", .25f, 1.3f + Fx.R.nextFloat() * .2f);
        double[] at = to;
        for (int i = 0; i < hit.size(); i++) {
            EntityFoe o = hit.get(i);
            double dx = o.posX - from[0], dz = o.posZ - from[2], l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            Fight.I.hit(m, o, new EntityFoe.Touch("chest", at[0], at[1], at[2], 0), dx / l, 0, dz / l, i == 0 ? 1 : .75f, 0, false, Blow.Prime.NONE, false);
            if (i < links.size()) at = links.get(i);
        }
    }

    private static void ribbon(Stage s, double[] a, double[] b, float wide, float much, int c) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, u = (c & 255) / 255f;
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        int n = Math.max(3, Math.min(20, (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.5)));
        double[] at = new double[n * 3];
        float[] w = new float[n], thin = new float[n], al = new float[n];
        for (int i = 0; i < n; i++) {
            double k = i / (n - 1.0), q = Math.sin(k * Math.PI) * .07;
            at[i * 3] = a[0] + dx * k + Math.sin(Feel.now() * 31 + k * 19) * q;
            at[i * 3 + 1] = a[1] + dy * k + Math.sin(Feel.now() * 37 + k * 23) * q;
            at[i * 3 + 2] = a[2] + dz * k + Math.cos(Feel.now() * 29 + k * 21) * q;
            w[i] = wide * (1 + .35f * (float) Math.sin(Feel.now() * 40 + i * 1.7)) * (i == 0 ? .4f : 1);
            thin[i] = w[i] * .35f;
            al[i] = much;
        }
        s.ribbons.add(new Stage.Ribbon(at, w, al, r, g, u, 1.9f));
        s.ribbons.add(new Stage.Ribbon(at, thin, al, 1, 1, 1, 2.6f));
    }

    /** Whoever stands nearest to this one and is not one of those. */
    static EntityFoe next(EntityFoe from, List<EntityFoe> but, double reach) {
        EntityFoe best = null;
        double near = reach;
        for (EntityFoe e : Fight.I.foes(from, reach)) {
            if (but.contains(e)) continue;
            double d = e.getDistanceToEntity(from) - e.width / 2;
            if (d < near) {
                near = d;
                best = e;
            }
        }
        return best;
    }

    // ---- the crack

    static void crack(double x, double y, double z, double ax, double az, double far, float much, boolean throwsUp) {
        Crack c = new Crack();
        c.x = x;
        c.y = y;
        c.z = z;
        c.ax = ax;
        c.az = az;
        c.far = far;
        c.much = much;
        c.throwsUp = throwsUp;
        c.had.addAll(Fight.I.met());
        CRACKS.add(c);
    }

    private static boolean run(Crack c, float dt) {
        c.gone += dt * 21;
        double x = c.x + c.ax * c.gone, z = c.z + c.az * c.gone, g = Fx.ground(x, c.y + 1.3, z, 4);
        // It stops at a wall or at the edge of something.
        if (Double.isNaN(g) || g - c.y > 1.3) return false;
        c.y = g;
        while (c.marked < c.gone) {
            c.marked += .85;
            double k = 1 - c.marked / c.far * .5, mx = c.x + c.ax * c.marked + Fx.spread(.2), mz = c.z + c.az * c.marked + Fx.spread(.2);
            Fx.mark("crack", mx, g, mz, 1.9 * k, 0, Fx.R.nextInt(4) * 90, 0x140E0A, .85, c.throwsUp ? 1 : 0, 9);
            Fx.crumbs(mx, g, mz, (int) (9 * k), 5.2 * k, 1.5);
            Fx.dust(mx, g, mz, .55 * k, 1.4);
        }
        for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, c.far + 5)) {
            double dx = e.posX - x, dz = e.posZ - z, wide = 1.15 + e.width / 2;
            if (c.had.contains(e.getEntityId()) || dx * dx + dz * dz > wide * wide || Math.abs(e.posY - g) > 1.6) continue;
            c.had.add(e.getEntityId());
            Fight.I.hit(Moves.of("great.heavy"), e, new EntityFoe.Touch("legR", e.posX, e.posY + .4, e.posZ, 0), c.ax, .4, c.az, .55f * c.much, c.throwsUp && e.kind.weight <= 3 ? 8 : 0, false, Blow.Prime.NONE, false);
            Feel.rattle(.3f);
        }
        return c.gone < c.far;
    }

    // ---- every frame

    static void step(float dt) {
        for (int i = SHOTS.size() - 1; i >= 0; i--) if (!fly(SHOTS.get(i), dt)) SHOTS.remove(i);
        for (Iterator<Crack> i = CRACKS.iterator(); i.hasNext(); ) if (!run(i.next(), dt)) i.remove();
        for (Iterator<Pin> i = PINS.iterator(); i.hasNext(); ) {
            Pin p = i.next();
            p.left -= dt;
            if (p.left > 0 && (p.in == null || !p.in.isDead)) continue;
            i.remove();
            if (p == wasp) {
                wasp = null;
                Noises.near("ui.equip", .5f, 1.4f);
            }
        }
        if (releases > 0 && (releases -= dt) <= 0) {
            if (Fight.I.waiting > 0) {
                Fight.I.waiting--;
                double[] from = place(Fight.I.waiting), to = new double[3];
                EntityFoe e = aim(40, .5, to);
                if (e == null) e = Fight.I.ahead(Minecraft.getMinecraft().thePlayer, 26, .9);
                Shot o = shot("bolt", Moves.of("chandelier.1"), from, to, 32, 0);
                o.after = e;
                o.much = seven ? 1.35f : 1;
                o.big = seven && Fight.I.waiting == 0;
                o.most = 1.6f;
                o.colour = 0xFFC468;
                flare(from[0], from[1], from[2], o.colour, .8f);
                Feel.kick(0, -.3f, 0);
                releases = .045f;
            } else releases = 0;
        }
        if (snuffIn > 0) {
            for (float n = dt * 90; n > Fx.R.nextFloat(); n--) {
                double a = Fx.R.nextDouble() * 6.283, r = 2.2 + Fx.R.nextDouble() * 1.4, u = Fx.spread(1.6);
                Fx.mote("spark").at(CORE[0] + Math.cos(a) * r, CORE[1] + u, CORE[2] + Math.sin(a) * r).going(-Math.cos(a) * r * 5, -u * 5, -Math.sin(a) * r * 5).size(.13, -.3).colour(0xC488FF).glow(2, 1).life(.2);
            }
            if ((snuffIn -= dt) <= 0) {
                snuffIn = -1;
                snuff(false);
                Fx.mote("glow").at(CORE[0], CORE[1], CORE[2]).size(1, 22).colour(0xB070FF).glow(3, 1).life(.13);
                Fx.mote("ring").at(CORE[0], CORE[1], CORE[2]).size(.5, 24).colour(0xE0C0FF).glow(2.4, 1).life(.24);
                Fx.lamp(CORE[0], CORE[1], CORE[2], 0xB070FF, 4, 12, .4);
                for (int i = 0; i < 40; i++) Fx.mote("ember").at(CORE[0], CORE[1], CORE[2]).going(Fx.spread(13), Fx.spread(8) + 2, Fx.spread(13)).size(.16, -.2).air(6, 2).colour(i % 3 == 0 ? 0xFFFFFF : 0xB878FF).glow(2.4, 1).life(.35 + Fx.R.nextDouble() * .4);
                Noises.arm("snuffer", "clap", 0, 1, 1);
                Feel.rattle(.55f);
                Feel.stop(.05f);
            }
        }
    }

    /** Where one of the lights of the Chandelier waits, over our head but where we can see it. */
    private static double[] place(int i) {
        double a = Math.toRadians((i - 3) * 17), up = .52 + .05 * Math.sin(Feel.now() * 3 + i);
        return Fight.turn(s, Math.sin(a) * 1.7, up * 1.25 - Math.abs(i - 3) * .07, -Math.cos(a) * 1.6, new double[3]);
    }

    private static boolean fly(Shot o, float dt) {
        o.age += dt;
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (o.kind.equals("shield")) {
            if (o.stays > 0 && o.age > o.most || o.stays < 0) return stay(o, dt);
            if (!o.back && o.age > o.most) turnBack(o);
            if (o.back) {
                double dx = s.x - o.x, dy = s.y - .3 - o.y, dz = s.z - o.z, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                // Off somebody at arm's length it still goes up and comes down: catching it is a matter of time, not of clicking.
                double v = Math.min(34, l / Math.max(dt, .46 - o.age));
                if (l < Math.max(1, 34 * dt * 1.5) && o.age > .44f || o.age > 4) {
                    Noises.near("guard", .5f, 1.3f);
                    Feel.kick(-.6f, -.5f, 1);
                    Fight f = Fight.I;
                    f.homeAt = Feel.now();
                    // Asked for just as it arrives, it hardly touches the hand.
                    if (f.calm && Feel.now() - f.pressedAt < .24f && !o.move.heavy) {
                        f.catches = Math.min(5, f.catches + 1);
                        f.play(Moves.of("fetch.1"), 1 + .18f * f.catches);
                        Noises.arm("fetch", "back", 0, 1, 1 + .12f * f.catches);
                        Fx.mote("star").at(o.x, o.y, o.z).size(1.1, -5).colour(0xFFE8A0).glow(2.6, 1).life(.14).fade(0);
                    } else Noises.arm("fetch", "back", 0, .7f, 1);
                    return false;
                }
                l = Math.max(.01, l);
                o.vx = dx / l * v;
                o.vy = dy / l * v + Math.max(0, .40 - o.age) * 22;
                o.vz = dz / l * v;
            }
        } else if (o.kind.equals("bee")) {
            if (!o.back && o.age > o.most) turnBack(o);
            if (o.back) {
                double[] at = Fight.look(s, .5, o.hand == 0 ? .35 : -.35, -.35, new double[3]);
                double dx = at[0] - o.x, dy = at[1] - o.y, dz = at[2] - o.z, l = Math.sqrt(dx * dx + dy * dy + dz * dz), v = 24, k = Math.min(1, dt * 11);
                if (l < Math.max(.7, v * dt * 1.5) || o.age > 3) {
                    OUT[o.hand] = false;
                    Noises.arm("wasps", "back", o.hand == 0 ? 1 : -1, .8f, 1);
                    Hands.I.glint();
                    return false;
                }
                // Not straight home. They are wasps.
                double wob = Math.sin(o.age * 26 + o.hand * 3) * 5 * Math.min(1, l / 3);
                o.vx += (dx / l * v - dz / l * wob - o.vx) * k;
                o.vy += (dy / l * v + Math.cos(o.age * 19) * 3 * Math.min(1, l / 3) - o.vy) * k;
                o.vz += (dz / l * v + dx / l * wob - o.vz) * k;
            }
        } else if (o.age > o.most) {
            if (o.kind.equals("bolt")) fizzle(o);
            return false;
        }
        if (o.after != null && !o.back) {
            if (o.after.isDead || o.had.contains(o.after.getEntityId())) o.after = null;
            else {
                double v = o.speed(), dx = o.after.posX - o.x, dy = o.after.posY + o.after.height * .6 - o.y, dz = o.after.posZ - o.z, l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
                if (dx * o.vx + dy * o.vy + dz * o.vz > 0) {
                    double k = Math.min(1, dt * (o.kind.equals("shield") ? 14 : 6));
                    o.vx += (dx / l * v - o.vx) * k;
                    o.vy += (dy / l * v - o.vy) * k;
                    o.vz += (dz / l * v - o.vz) * k;
                } else o.after = null;
            }
        }
        o.vy -= o.fall * dt;
        double[] a = {o.x, o.y, o.z}, b = {o.x + o.vx * dt, o.y + o.vy * dt, o.z + o.vz * dt};
        MovingObjectPosition wall = o.back ? null : p.worldObj.rayTraceBlocks(new Vec3(a[0], a[1], a[2]), new Vec3(b[0], b[1], b[2]), false, true, false);
        if (wall != null) {
            b[0] = wall.hitVec.xCoord;
            b[1] = wall.hitVec.yCoord;
            b[2] = wall.hitVec.zCoord;
        }
        EntityFoe first = null;
        EntityFoe.Touch at = null;
        for (EntityFoe e : Fight.I.foes(p, 90)) {
            if (o.had.contains(e.getEntityId())) continue;
            EntityFoe.Touch q = Fight.touch(e, a, b, o.thick);
            if (q != null && (at == null || q.along < at.along)) {
                at = q;
                first = e;
            }
        }
        if (first != null) {
            o.had.add(first.getEntityId());
            o.x = at.x;
            o.y = at.y;
            o.z = at.z;
            if (!struck(o, first, at)) return false;
        } else {
            o.x = b[0];
            o.y = b[1];
            o.z = b[2];
            if (wall != null) return land(o, wall);
        }
        o.spin += dt * 1300;
        System.arraycopy(o.tail, 0, o.tail, 3, 9 * 3);
        o.tail[0] = o.x;
        o.tail[1] = o.y;
        o.tail[2] = o.z;
        o.tails = Math.min(10, o.tails + 1);
        return true;
    }

    /** Round and round in one place, until it is called. */
    private static boolean stay(Shot o, float dt) {
        if (o.stays > 0) {
            if ((o.stays -= dt) <= 0) {
                o.stays = 0;
                o.age = 0;
                turnBack(o);
                return true;
            }
        }
        o.vx *= .5;
        o.vy *= .5;
        o.vz *= .5;
        o.spin += dt * 1900;
        if ((o.again -= dt) > 0) return true;
        o.again = .21f;
        Fx.mote("ring").at(o.x, o.y, o.z).size(.8, 6).colour(0xF0DCA8).glow(.9, .6).life(.16);
        Noises.at("swing.light", o.x, o.y, o.z, .5f, 1.4f);
        for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, 30)) {
            double dx = e.posX - o.x, dy = e.posY + e.height * .5 - o.y, dz = e.posZ - o.z, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            if (l > 1.7 + e.width / 2 || Math.abs(dy) > 1.4 + e.height / 2) continue;
            Fight.I.hit(o.move, e, new EntityFoe.Touch("chest", e.posX - dx / l * e.width / 2, o.y, e.posZ - dz / l * e.width / 2, 0), -dz / l, 0, dx / l, .75f, 0, false, Blow.Prime.NONE, false);
        }
        return true;
    }

    private static void turnBack(Shot o) {
        o.back = true;
        o.had.clear();
        // Nobody is hit twice on the way home.
        for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, 40)) o.had.add(e.getEntityId());
    }

    /** False when it goes no further. */
    private static boolean struck(Shot o, EntityFoe e, EntityFoe.Touch q) {
        double v = Math.max(.01, o.speed()), wx = o.vx / v, wy = o.vy / v, wz = o.vz / v;
        if (o.spent) q = new EntityFoe.Touch("chest", q.x, q.y, q.z, q.along);
        // Three String's are spent after a few steps.
        float much = o.move.id.equals("threestring.1") && o.age > .13f ? o.much * .6f : o.much;
        Fight.I.hit(o.move, e, q, wx, wy, wz, much, 0, false, o.kind.equals("wave") ? Blow.Prime.BURNING : Blow.Prime.NONE, o.sure);
        if (o.kind.equals("wave")) return true;
        if (o.move.id.equals("longwait.1")) {
            // So much air comes with it that whoever stands beside the one it meets goes over as well.
            for (EntityFoe n : Fight.I.foes(e, 2.6)) {
                if (n == e || !o.had.add(n.getEntityId())) continue;
                Fight.I.hit(o.move, n, new EntityFoe.Touch("chest", n.posX, n.posY + n.height * .6, n.posZ, 0), wx, wy, wz, .35f, 0, false, Blow.Prime.NONE, false);
            }
        }
        if (o.kind.equals("bee")) {
            Feel.stop(.02f);
            o.vx = Fx.spread(9);
            o.vy = 5;
            o.vz = Fx.spread(9);
            turnBack(o);
            return true;
        }
        if (o.kind.equals("bolt")) {
            Noises.at("staff.hit", o.x, o.y, o.z, 1, o.big ? .8f : 1);
            splash(o);
            if (o.big && o.move.id.equals("crook.hook")) {
                Noises.arm("crook", "fetch", 0, 1, 1);
                NBTTagCompound t = new NBTTagCompound();
                t.setInteger("foe", e.getEntityId());
                Wire.toServer("herd", t);
            }
            return false;
        }
        if (o.kind.equals("wasp")) {
            wasp = pin(o, e, 6);
            return false;
        }
        if (o.kind.equals("shield")) {
            Noises.at("guard", o.x, o.y, o.z, .8f, 1.15f);
            Noises.arm("fetch", "bounce", 0, .8f, 1 + .08f * (o.much - 1));
            Feel.stop(.03f);
            if (o.stays > 0) {
                o.age = 99;
                return true;
            }
            EntityFoe n = null;
            double near = 9;
            for (EntityFoe f : Fight.I.foes(e, 9)) if (!o.had.contains(f.getEntityId()) && f.getDistanceToEntity(e) < near && Fight.I.clear(new Vec3(o.x, o.y, o.z), new Vec3(f.posX, f.posY + f.height * .6, f.posZ))) {
                near = f.getDistanceToEntity(e);
                n = f;
            }
            if (n == null || --o.through <= 0) turnBack(o);
            else {
                // Each it goes on to gets less of it than the one before.
                o.much *= .65f;
                steer(o, n, 27);
            }
            return true;
        }
        Noises.at("arrow.hit", o.x, o.y, o.z, 1, 1);
        Pin p = pin(o, e, 7);
        if (Fight.I.weapon().is("kitestring") && ++darts % 4 == 0) string(p);
        else p.live = o.hand == 1;
        if (o.big && o.through-- > 0) {
            Feel.punch = Math.max(Feel.punch, .3f);
            o.actor = thing("arrow", 1.7f);
            return true;
        }
        if (o.best) {
            Feel.punch = Math.max(Feel.punch, .2f);
            if (o.through-- > 0) {
                // On to one more who stands near, tired, and into whatever of him it finds: only the first was aimed at.
                EntityFoe n = next(e, seen(o), 7);
                if (n == null) return false;
                steer(o, n, 78);
                o.much *= .6f;
                o.spent = true;
                o.actor = thing("arrow", 1);
                o.tails = 0;
                return true;
            }
        }
        return false;
    }

    private static List<EntityFoe> seen(Shot o) {
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (int i : o.had) {
            Entity e = Minecraft.getMinecraft().theWorld.getEntityByID(i);
            if (e instanceof EntityFoe) l.add((EntityFoe) e);
        }
        return l;
    }

    private static void steer(Shot o, EntityFoe n, double v) {
        double dx = n.posX - o.x, dy = n.posY + n.height * .62 - o.y, dz = n.posZ - o.z, l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
        o.vx = dx / l * v;
        o.vy = dy / l * v;
        o.vz = dz / l * v;
        o.after = n;
        o.age = Math.min(o.age, .2f);
    }

    private static boolean land(Shot o, MovingObjectPosition m) {
        // A little further in than where it hit: if that is a barrel, whoever keeps the lamp oil has to hear of it.
        double in = .3 / Math.max(1, Math.sqrt(o.vx * o.vx + o.vy * o.vy + o.vz * o.vz));
        if (Fx.cell(o.x + o.vx * in, o.y + o.vy * in, o.z + o.vz * in) == com.hoard.engine.land.Vox.BARREL) {
            NBTTagCompound t = new NBTTagCompound();
            Fight.put(t, "a", o.x, o.y, o.z);
            Wire.toServer("crack", t);
        }
        if (o.kind.equals("wave")) {
            Fx.mark("scorch", o.x, o.y, o.z, 2.2, 0, Fx.R.nextInt(4) * 90, 0x140C08, .8, 0, 8);
            return false;
        }
        if (o.kind.equals("bee")) {
            Fx.splinter(m, 3, true);
            turnBack(o);
            return true;
        }
        Fx.splinter(m, o.kind.equals("shield") ? 10 : 5, !o.kind.equals("bolt"));
        if (o.kind.equals("bolt")) {
            splash(o);
            Fx.mark("scorch", o.x, o.y, o.z, o.big ? 1.6 : .8, 0, Fx.R.nextInt(4) * 90, 0x181018, .6, 0, 6);
            return false;
        }
        if (o.kind.equals("shield")) {
            Noises.at("guard", o.x, o.y, o.z, .7f, 1.2f);
            if (o.stays > 0) o.age = 99;
            else turnBack(o);
            return true;
        }
        Noises.at("arrow.hit", o.x, o.y, o.z, o.hand == 1 ? .4f : 1, o.hand == 1 ? 1.5f : 1);
        Pin p = pin(o, null, o.kind.equals("wasp") ? 1.2f : 12);
        if (o.kind.equals("wasp")) wasp = p;
        else if (Fight.I.weapon().is("kitestring")) {
            p.live = true;
            p.left = 5;
            if (++darts % 4 == 0) string(p);
        }
        return false;
    }

    private static Pin pin(Shot o, EntityFoe in, float seconds) {
        Pin p = new Pin();
        double v = Math.max(.01, o.speed());
        p.actor = o.actor;
        point(p.actor, o.vx, o.vy, o.vz);
        p.in = in;
        double far = in == null ? .55 : .35;
        p.x = o.x - o.vx / v * far;
        p.y = o.y - o.vy / v * far;
        p.z = o.z - o.vz / v * far;
        p.yaw = p.actor.yaw;
        p.pitch = p.actor.pitch;
        p.left = seconds;
        if (in != null) {
            // From here on it goes where they go, and turns as they turn.
            double[] at = where(in);
            double a = Math.toRadians(-at[3]), dx = p.x - at[0], dz = p.z - at[2];
            p.x = dx * Math.cos(a) - dz * Math.sin(a);
            p.z = dz * Math.cos(a) + dx * Math.sin(a);
            p.y -= at[1];
            p.turned = (float) at[3];
        }
        PINS.add(p);
        if (PINS.size() > 40) PINS.remove(0);
        return p;
    }

    private static double[] where(EntityFoe e) {
        if (e.glimpse instanceof Seen) {
            Seen n = (Seen) e.glimpse;
            return new double[]{n.x, n.y, n.z, n.yaw};
        }
        return new double[]{e.posX, e.posY, e.posZ, e.renderYawOffset};
    }

    private static double[] now(Pin p) {
        if (p.in == null) return new double[]{p.x, p.y, p.z};
        double[] at = where(p.in);
        double a = Math.toRadians(at[3]);
        return new double[]{at[0] + p.x * Math.cos(a) - p.z * Math.sin(a), at[1] + p.y, at[2] + p.z * Math.cos(a) + p.x * Math.sin(a)};
    }

    /** Lightning, from the arrow that has just struck to every other, through whoever is between. */
    private static void string(Pin from) {
        Noises.arm("kitestring", "sew", 0, .8f, 1);
        from.live = true;
        double[] a = now(from);
        Set<Integer> had = new HashSet<Integer>();
        if (from.in != null) had.add(from.in.getEntityId());
        int n = 0;
        for (Pin p : PINS) {
            if (p == from || !p.live) continue;
            double[] b = now(p);
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (l > 13 || l < .4 || n++ > 4) continue;
            Fx.arc(a, b, .16, .6, 0xA898FF, 2.4, .3);
            Fx.lamp(b[0], b[1], b[2], 0xB0A0FF, 1.2, 5, .25);
            for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, 60)) {
                if (had.contains(e.getEntityId())) continue;
                EntityFoe.Touch q = p.in == e ? new EntityFoe.Touch("chest", b[0], b[1], b[2], 1) : Fight.touch(e, a, b, .5);
                if (q == null) continue;
                had.add(e.getEntityId());
                Fight.I.hit(Moves.of("kitestring.1"), e, new EntityFoe.Touch("chest", q.x, q.y, q.z, 0), dx / Math.max(.1, l), 0, dz / Math.max(.1, l), 1.8f, 0, false, Blow.Prime.NONE, false);
            }
        }
        if (n > 0) Noises.at("arc", a[0], a[1], a[2], .8f, 1.15f);
    }

    private static void splash(Shot o) {
        double k = o.big || o.move.heavy ? 1.6 : 1;
        Fx.mote("ring").at(o.x, o.y, o.z).size(.2, 7 * k).colour(o.colour).glow(1.8, .9).life(.16);
        Fx.mote("glow").at(o.x, o.y, o.z).size(.5 * k, 3).colour(o.colour).glow(2, .9).life(.1);
        Fx.lamp(o.x, o.y, o.z, o.colour, 1.4 * k, 6 * k, .22);
        for (int i = 0; i < 12 * k; i++) Fx.mote("spark").at(o.x, o.y, o.z).going(Fx.spread(6) - o.vx * .06, Fx.spread(5) + 1.5, Fx.spread(6) - o.vz * .06).size(.13, -.2).air(9, 1.2).colour(i % 3 == 0 ? 0xFFFFFF : o.colour).glow(2.2, 1).life(.25 + Fx.R.nextDouble() * .3);
    }

    private static void fizzle(Shot o) {
        for (int i = 0; i < 5; i++) Fx.mote("spark").at(o.x, o.y, o.z).going(Fx.spread(2), Fx.spread(2), Fx.spread(2)).size(.1, -.15).colour(o.colour).glow(1.6, 1).life(.3);
    }

    /** A sickle of fire, standing at a slant across the way it goes, in three hard steps. */
    private static void crescent(Stage s, Shot o) {
        double v = Math.max(.01, Math.sqrt(o.vx * o.vx + o.vz * o.vz)), fx = o.vx / v, fz = o.vz / v, half = 1.1 + o.thick * 1.5;
        float gone = Math.min(1, (o.most - o.age) / .1f);
        int[] c = {0xFFF4C8, 0xFFB040, 0xE8541C};
        for (int step = 0; step < 3; step++) {
            int n = 13;
            double[] at = new double[n * 3];
            float[] w = new float[n], a = new float[n], up = new float[n * 3];
            for (int i = 0; i < n; i++) {
                double k = i / 6.0 - 1, back = k * k * .95 + step * .26;
                at[i * 3] = o.x - fz * k * half - fx * back;
                at[i * 3 + 1] = o.y + k * half * .28;
                at[i * 3 + 2] = o.z + fx * k * half - fz * back;
                w[i] = (float) ((.55 + o.thick * .5) * (1 - k * k * .85) * (1 - step * .2));
                a[i] = gone * (step == 0 ? .95f : step == 1 ? .8f : .55f);
                up[i * 3 + 1] = 1;
                up[i * 3] = (float) (-fx * .5);
                up[i * 3 + 2] = (float) (-fz * .5);
            }
            Stage.Ribbon r = new Stage.Ribbon(at, w, a, (c[step] >> 16 & 255) / 255f, (c[step] >> 8 & 255) / 255f, (c[step] & 255) / 255f, 2.4f - step * .4f);
            r.across = up;
            s.ribbons.add(r);
        }
        s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, 2.2f * gone, 1.1f * gone, .35f * gone, 8));
        for (int i = 0; i < 2; i++) {
            double k = Fx.spread(1) * half;
            Fx.mote("flame").at(o.x - fz * k, o.y + k * .28, o.z + fx * k).going(Fx.spread(1), 1 + Fx.R.nextDouble(), Fx.spread(1)).size(.36, -.6).air(-2, 2).colour(i == 0 ? 0xFFC050 : 0xF0701C).glow(2.2, 1).life(.35);
        }
        double g = Fx.ground(o.x, o.y + .4, o.z, 4);
        if (!Double.isNaN(g) && Fx.R.nextInt(2) == 0) Fx.mark("scorch", o.x, g, o.z, 1.6, 0, Fx.R.nextInt(4) * 90, 0x140C08, .6, 0, 6);
    }

    // ---- to be seen

    static void set(Stage s) {
        for (Shot o : SHOTS) {
            boolean bolt = o.kind.equals("bolt");
            if (o.actor != null) {
                o.actor.at(o.x, o.y, o.z, 0);
                point(o.actor, o.vx, o.vy, o.vz);
                if (o.kind.equals("shield")) {
                    // Flat, and round and round.
                    o.actor.yaw = o.spin;
                    o.actor.pitch = 82;
                } else if (o.kind.equals("wasp") || o.kind.equals("bee")) o.actor.pitch += o.spin;
                s.actors.add(o.actor);
            }
            if (o.kind.equals("wave")) {
                crescent(s, o);
                continue;
            }
            int c = bolt ? o.colour : o.kind.equals("wasp") || o.kind.equals("bee") ? 0xFFD060 : o.big ? 0xFFD890 : o.best ? 0xFFE8A0 : o.colour != 0 ? o.colour : 0xFFFFFF;
            float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f, big = o.big ? 1.8f : bolt && o.move.heavy ? 1.35f : 1;
            // What the Kite String shoots drags the thread it sews with.
            boolean thread = o.kind.equals("arrow") && o.colour != 0;
            if (o.tails > 1) {
                double[] at = new double[o.tails * 3];
                float[] w = new float[o.tails], al = new float[o.tails];
                for (int i = 0; i < o.tails; i++) {
                    int j = o.tails - 1 - i;
                    System.arraycopy(o.tail, i * 3, at, j * 3, 3);
                    float k = 1 - i / (float) o.tails;
                    w[j] = (bolt ? .30f * big : o.big ? .34f : o.kind.equals("shield") ? .5f : o.best ? .16f : thread ? .12f : .06f) * k;
                    al[j] = (bolt || o.best || thread ? .85f : .4f) * k;
                }
                s.ribbons.add(new Stage.Ribbon(at, w, al, r, g, b, bolt || o.best || thread ? 1.8f : .9f));
            }
            if (bolt) {
                float t = o.age * 900;
                s.motes.add(new Stage.Mote("glow", o.x, o.y, o.z, .75f * big, 0, r, g, b, .8f, 1.7f));
                s.motes.add(new Stage.Mote("spark", o.x, o.y, o.z, .34f * big, t, 1, 1, 1, 1, 2.6f));
                s.lamps.add(new Stage.Lamp(o.x, o.y, o.z, r * 1.1f * big, g * 1.1f * big, b * 1.1f * big, 6 * big));
                if (Fx.R.nextFloat() < Feel.dt * 60) Fx.mote("spark").at(o.x, o.y, o.z).going(Fx.spread(.8), Fx.spread(.8), Fx.spread(.8)).size(.11, -.2).colour(o.colour).glow(1.8, .9).life(.35);
            }
        }
        for (Pin p : PINS) {
            double[] at = now(p);
            p.actor.at(at[0], at[1], at[2], p.in == null ? p.yaw : p.yaw + (float) where(p.in)[3] - p.turned);
            p.actor.pitch = p.pitch;
            p.actor.gone = Math.max(0, 1 - p.left / .5f);
            s.actors.add(p.actor);
            if (p == wasp && p.in != null) s.motes.add(new Stage.Mote("star", at[0], at[1], at[2], .5f + .1f * (float) Math.sin(Feel.now() * 12), Feel.now() * 90, 1, .8f, .3f, .9f, 2));
        }
        for (int i = 0; i < Fight.I.waiting; i++) {
            double[] at = place(i);
            float k = 1 + .15f * (float) Math.sin(Feel.now() * 11 + i * 2);
            s.motes.add(new Stage.Mote("glow", at[0], at[1], at[2], .34f * k, 0, 1, .74f, .38f, .8f, 1.6f));
            s.motes.add(new Stage.Mote("spark", at[0], at[1], at[2], .17f * k, Feel.now() * 200 + i * 40, 1, .95f, .8f, 1, 2.6f));
        }
        if (Fight.I.waiting > 0) s.lamps.add(new Stage.Lamp(s.x, s.y + .8, s.z, .16f * Fight.I.waiting, .11f * Fight.I.waiting, .06f * Fight.I.waiting, 7));
        Hands.I.arms.thrown = out("shield") || away(1);
        Hands.I.arms.gone = away(0);
    }
}
