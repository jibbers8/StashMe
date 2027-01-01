package com.hoard.game.client;

import com.hoard.engine.cast.Beast;
import com.hoard.engine.cast.Biped;
import com.hoard.engine.cast.Body;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.gl.Stage;
import com.hoard.game.fight.Blow;
import com.hoard.game.foe.Ways;
import com.hoard.rpg.Family;
import com.hoard.rpg.Move;
import com.hoard.rpg.Moves;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Those who have just been killed, on their way down. What killed them says how they go: thrown, folded over the point, spun, let down on
 * their knees, cut down from behind, tripped while running away; or stiff, burnt black or frozen white, until they fall to pieces. What
 * they held goes its own way at once. Whoever is thrown, and whatever is bone, stone or wood, comes apart where it lands; the others lie
 * there a while.
 */
final class Falls {
    private static final List<Falls> ALL = new ArrayList<Falls>();
    private static final int MOST = 12, STIFF = 0, BEAST = 7;
    /** Seconds one that is burnt or frozen stands there. */
    private static final float STANDS = .55f;

    private final Seen s;
    private final int how;
    private final boolean fire, ice, apart;
    private final int[] held;
    private final boolean[] dropped;
    private final double[] way;
    private double x, y, z, vx, vy, vz;
    private float age, left, turnTo = Float.NaN, slope;
    private boolean ground, down;
    /** Whether it was in water a moment ago: 1 yes, 0 no, -1 nobody has looked. */
    private int wet = -1;

    private Falls(Seen s, int how, double[] way, boolean fire, boolean ice) {
        this.s = s;
        this.how = how;
        this.way = way;
        this.fire = fire;
        this.ice = ice;
        x = s.x;
        y = s.y;
        z = s.z;
        ground = s.motion.grounded;
        String made = s.foe.kind.made;
        apart = how == STIFF || how == Motion.THROWN || made.equals("bone") || made.equals("stone") || made.equals("wood");
        left = s.foe.kind.boss ? 14 : 7;
        held = how == STIFF ? new int[0] : ((Body) s.role).inHand();
        dropped = new boolean[held.length];
    }

    static void clear() {
        ALL.clear();
    }

    /** False if there is nothing in between: whoever has it as well as dead already, and whatever has no body to fall with, comes apart where it stands. */
    static boolean begin(Seen s, NBTTagCompound t, double[] way) {
        boolean two = s.role instanceof Biped;
        if (!two && !(s.role instanceof Beast) || t.getBoolean("reckoning") && (!two || !s.open() || s.foe.kind.made.equals("stone") || s.role instanceof com.hoard.engine.cast.HollowArmour || s.role instanceof com.hoard.engine.cast.ArmourCaptain) || !t.hasKey("by")) return false;
        String by = t.getString("by"), part = t.getString("part").toLowerCase(java.util.Locale.ROOT);
        Blow.Prime prime = Blow.Prime.values()[t.getByte("prime") & 3];
        boolean fire = prime == Blow.Prime.BURNING || by.equals("lance") || by.equals("starfall") || by.equals("fire") || by.equals("erupt") || by.equals("tallow") || by.equals("dragon"), ice = !fire && (prime == Blow.Prime.CHILLED || by.equals("rime") || by.equals("shatter"));
        boolean heavy = t.getBoolean("heavy"), big = s.foe.kind.weight >= 4;
        double l = Math.max(.01, Math.sqrt(way[0] * way[0] + way[2] * way[2])), wx = way[0] / l, wz = way[2] / l, r = Math.toRadians(s.yaw), along = wx * -Math.sin(r) + wz * Math.cos(r);
        Move m = Moves.of(by);
        String like = m == null ? "" : m.like;
        boolean point = m != null && m.family == Family.BOW && !like.contains("stave") || like.contains("thrust") || like.contains("riposte") || like.contains("open") || like.contains("throw") || by.startsWith("briar") || by.startsWith("wasps");
        boolean across = like.matches("(sword|great|knives)\\.[1245]") || like.contains("whirl") || like.contains("dashcut") || like.contains("stave");
        int how;
        if ((ice || fire && !by.equals("fire") && !by.equals("tallow")) && !(m != null && heavy)) how = STIFF;
        else if (!two) how = BEAST;
        else if (s.motion.forward > 2.6f && s.motion.act == null && !(heavy && along < 0)) how = Motion.TRIPPED;
        else if (heavy && !big && !(point && along < .3)) how = Motion.THROWN;
        else if (along > .45 && m != null) how = Motion.CUT_DOWN;
        else if (point) how = Motion.FOLDED;
        // Nobody who weighs that much goes round for anybody; and what hits the legs lets them down.
        else if (across && !big && !part.contains("leg") && !part.contains("shin") && !part.contains("foot")) how = Motion.SPUN;
        else how = Motion.KNEEL;
        if (t.getBoolean("reckoning")) how = Motion.KNEEL;
        while (ALL.size() >= MOST) ALL.remove(0).crumble(.15);
        Falls f = new Falls(s, how, way, fire, ice);
        // Whoever has just been ended is on his knees already.
        if (t.getBoolean("reckoning")) f.age = .13f;
        double push = how == Motion.THROWN ? .85 : how == Motion.SPUN || how == Motion.CUT_DOWN ? .3 : how == Motion.KNEEL || how == STIFF ? 0 : .42;
        if (how != Motion.THROWN) push = Math.min(push, 3.6 / l);
        if (how == BEAST) push = heavy ? .7 : .4;
        push /= 1 + Math.max(0, s.foe.kind.weight - 1) * .22;
        f.vx = way[0] * push;
        f.vz = way[2] * push;
        if (how == Motion.THROWN) {
            f.vy = Math.max(3.6, Math.min(8.5, way[1] + 1.6));
            f.ground = false;
        } else if (!f.ground) f.vy = s.motion.up;
        else if (how == BEAST && heavy) {
            f.vy = 3.4;
            f.ground = false;
        }
        if (how == Motion.TRIPPED || how == BEAST) {
            f.vx += -Math.sin(r) * s.motion.forward;
            f.vz += Math.cos(r) * s.motion.forward;
        }
        // Struck from one side it is brought round, so that it can go straight over backwards or on its face.
        s.motion.fellTo = along > 0 ? 1 : -1;
        if (how == Motion.THROWN || how == Motion.CUT_DOWN) f.turnTo = (float) Math.toDegrees(Math.atan2(-wx, wz)) + (along > 0 ? 0 : 180);
        if (how == Motion.FOLDED) f.turnTo = (float) Math.toDegrees(Math.atan2(-wx, wz)) + 180;
        Motion o = s.motion;
        o.fell = how;
        o.struckYaw = net.minecraft.util.MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-wx, wz)) - s.yaw);
        if (o.struckYaw == 0) o.struckYaw = (o.seed & 2) - 1;
        if (o.act != null) {
            o.was = o.act;
            o.wasTime = o.actTime;
            o.wasLeft = 1;
            o.act = null;
        }
        o.mood = Motion.STAND;
        o.grounded = true;
        o.turning = o.left = o.up = o.guard = o.aim = 0;
        s.actor.rim = 0;
        s.actor.flash = 0;
        ALL.add(f);
        return true;
    }

    static void set(Stage stage, float dt) {
        World w = Minecraft.getMinecraft().theWorld;
        for (int i = ALL.size() - 1; i >= 0; i--) {
            Falls f = ALL.get(i);
            if (f.show(stage, w, dt)) ALL.remove(i);
        }
    }

    /** True when there is no more of it to be shown. */
    private boolean show(Stage stage, World w, float dt) {
        age += dt;
        boolean wall = move(w, dt);
        Stage.Actor a = s.actor;
        if (how == STIFF) {
            // Stiff as it was. What little it moves is shaking, more and more of it.
            float in = Math.min(1, age / .09f), shake = age * age * .11f;
            a.flash = in * (fire ? .86f : .45f);
            a.flashRed = fire ? .035f : .26f;
            a.flashGreen = fire ? .026f : .44f;
            a.flashBlue = fire ? .028f : .62f;
            a.at(x + (dt > 0 ? Dust.off(shake) : 0), y, z + (dt > 0 ? Dust.off(shake) : 0), s.yaw);
            for (float n = dt * (fire ? 55 : 26); n > Dust.R.nextFloat(); n--) {
                double b = s.foe.width * .5, h = s.foe.height;
                if (fire) Dust.mote("ember", x + Dust.off(b), y + Dust.R.nextDouble() * h, z + Dust.off(b), Dust.off(.5), .8 + Dust.R.nextDouble() * 1.6, Dust.off(.5), .07, .02, 0xFF8A30, 1, 1, -1, .5, .7);
                else Dust.mote("flake", x + Dust.off(b), y + Dust.R.nextDouble() * h, z + Dust.off(b), Dust.off(.4), -.3, Dust.off(.4), .09, .02, 0xDDF2FF, .9, .4, 1, 1, .8);
            }
            if (age > STANDS) {
                crumble(.35);
                return true;
            }
            stage.actors.add(a);
            return false;
        }
        Motion m = s.motion;
        m.time += dt;
        m.dead = age;
        m.forward *= (float) Math.exp(-dt * 12);
        m.struck = Math.max(0, m.struck - dt * 5);
        m.broken = Math.max(0, m.broken - dt * 9);
        m.lookYaw *= (float) Math.exp(-dt * 9);
        m.lookPitch *= (float) Math.exp(-dt * 9);
        if (m.was != null && (m.wasLeft -= dt * 8) <= 0) m.was = null;
        if (turnTo == turnTo) s.yaw += net.minecraft.util.MathHelper.wrapAngleTo180_float(turnTo - s.yaw) * (1 - (float) Math.exp(-dt * 16));
        s.role.pose(s.pose, m);
        float lands = ((Body) s.role).lands(how);
        for (int i = 0; i < held.length; i++) {
            // Out of the hand at once, or when the fingers open.
            if (!dropped[i] && age >= (how == Motion.KNEEL ? .16f : how == Motion.FOLDED ? .1f : .02f)) {
                dropped[i] = true;
                boolean far = how == Motion.THROWN || how == Motion.SPUN || how == Motion.TRIPPED;
                a.at(x, y, z, s.yaw);
                Bits.off(a, s.pose.model.bones.get(held[i]).name, far ? new double[]{way[0] * .5 + Dust.off(1.5), 4.5 + Dust.R.nextDouble() * 2, way[2] * .5 + Dust.off(1.5)} : new double[]{Dust.off(.8), .4, Dust.off(.8)}, "armour", left);
                Bits.quiet();
            }
            if (dropped[i]) s.pose.hide(held[i]);
        }
        slope(w, dt, Math.min(1, age / lands));
        a.at(x, y, z, s.yaw);
        a.pitch = slope;
        if (wall && how == Motion.THROWN && age > .06f) {
            hits(1.4);
            way[0] *= -.25;
            way[2] *= -.25;
            crumble(1);
            return true;
        }
        if (!down && (how == Motion.THROWN ? ground && age > .1f : age >= lands && ground)) {
            down = true;
            hits(how == Motion.THROWN ? 1.2 : .7);
            if (apart) {
                crumble(how == Motion.THROWN ? .75 : .3);
                return true;
            }
        }
        if (down) left -= dt;
        a.gone = left > 0 ? 0 : Math.min(1, -left / .9f);
        stage.actors.add(a);
        return left < -.9f;
    }

    /** Thirty or more pounds of something, on the ground. */
    private void hits(double much) {
        double big = .8 + s.foe.width * .6;
        double r = Math.toRadians(s.yaw), to = how == Motion.THROWN ? 0 : s.foe.height * .45, px = x - Math.sin(r) * to, pz = z + Math.cos(r) * to;
        Dust.puff(px, y, pz, big * much, Dust.ground(px, y, pz));
        String made = s.foe.kind.made;
        Noises.at(made.equals("armour") ? "hit.armour" : made.equals("bone") ? "hit.bone" : made.equals("stone") ? "hit.stone" : made.equals("flesh") ? "hit.flesh" : "hit.wood", x, y, z, (float) Math.min(1, .45 * much), .62f + Dust.R.nextFloat() * .12f);
        if (s.foe.kind.weight >= 4) {
            // Only the dragons have a fall of their own.
            String own = s.foe.kind.voice + ".land";
            if (Noises.known(own)) Noises.at(own, x, y, z, 1.4f, .85f);
            else {
                Noises.at("land", x, y, z, 2, .5f);
                Noises.at("hit.stone.heavy", x, y, z, 1.6f, .45f);
            }
            Feel.rattle(.3f);
        }
    }

    /** What is left of it falls to pieces, with so much of the blow still in them. */
    private void crumble(double much) {
        Stage.Actor a = s.actor;
        double[] go = how == Motion.THROWN && much > .5 ? new double[]{(vx + way[0] * .3) * much, 2.4, (vz + way[2] * .3) * much} : new double[]{way[0] * much, 1 + much, way[2] * much};
        Bits.burst(a, go, null, ice ? "stone" : s.foe.kind.made, Math.max(2, left));
        Bits.quiet();
        if (fire && how == STIFF) Bits.last(.035f, .026f, .028f, .86f);
        if (ice && how == STIFF) Bits.last(.26f, .44f, .62f, .45f);
        if (how != STIFF) return;
        for (int i = 0; i < 16 + s.foe.kind.weight * 4; i++) {
            double w = s.foe.width * .4;
            Dust.chip(x + Dust.off(w), y + s.foe.height * Dust.R.nextDouble(), z + Dust.off(w), Dust.off(3), 1 + Dust.R.nextDouble() * 3, Dust.off(3), Dust.R.nextInt(3) == 0 ? .125 : .0625, fire ? Dust.R.nextInt(4) == 0 ? 0xE8641C : 0x1C1716 : 0xCDEBFA, fire ? .3 : .1, 1.6);
        }
        Noises.at(ice ? "hit.stone" : "hit.wood", x, y + 1, z, .9f, ice ? 1.5f : .8f);
    }

    /** Over the ground, through the air and up against walls. True if it met one hard. */
    private boolean move(World w, float dt) {
        boolean hard = false;
        int steps = Math.max(1, (int) Math.ceil(dt / .02f));
        double d = dt / steps, h = Math.min(1, s.foe.height * .45);
        for (int i = 0; i < steps; i++) {
            double r = s.foe.width * .4, nx = x + vx * d, nz = z + vz * d;
            if (vx != 0 && Ways.solid(w, nx + Math.signum(vx) * r, y + h, z)) {
                hard |= Math.abs(vx) > 3;
                vx = 0;
                nx = x;
            }
            if (vz != 0 && Ways.solid(w, x, y + h, nz + Math.signum(vz) * r)) {
                hard |= Math.abs(vz) > 3;
                vz = 0;
                nz = z;
            }
            x = nx;
            z = nz;
            double floor = Ways.under(w, x, y + .6, z, 24);
            if (ground && y - floor > .7) ground = false;
            if (ground) {
                y += (floor - y) * (1 - Math.exp(-d * 18));
                double k = Math.exp(-d * (how == Motion.TRIPPED ? 3.2 : how == Motion.CUT_DOWN ? 4 : 5.5));
                vx *= k;
                vz *= k;
            } else {
                boolean in = Ways.water((int) Math.floor(x), (int) Math.floor(y + .3), (int) Math.floor(z));
                if (in && wet == 0) {
                    Flying.water(x, z, 1);
                    Noises.at("splash", x, y, z, .8f, .8f);
                }
                wet = in ? 1 : 0;
                vy -= 23 * d;
                if (in) {
                    // Water lets it down slowly, and not far from where it went in.
                    vy = Math.max(vy, -1.4);
                    vx *= Math.exp(-d * 4);
                    vz *= Math.exp(-d * 4);
                }
                y += vy * d;
                if (y <= floor && vy <= 0) {
                    y = floor;
                    vy = 0;
                    ground = true;
                }
            }
            if (y < -4) left = -1;
        }
        return hard;
    }

    /** Lies along the ground as the ground is: one end of it is where its feet were, the other a body's length off. */
    private void slope(World w, float dt, float much) {
        if (!ground || how == BEAST) return;
        double r = Math.toRadians(s.yaw), to = s.foe.height * .7 * (how == Motion.THROWN && s.motion.fellTo < 0 ? -1 : 1);
        // More of it over the edge than on it: it goes over.
        double mx = x - Math.sin(r) * to * .5, mz = z + Math.cos(r) * to * .5;
        if (s.foe.kind.weight < 4 && y - Ways.under(w, mx, y + .3, mz, 3) > .95 && age > .35f) {
            double l = Math.max(.01, Math.abs(to) * .5);
            vx += (mx - x) / l * 9 * dt;
            vz += (mz - z) / l * 9 * dt;
        }
        if (how == Motion.FOLDED) return;
        double there = Ways.under(w, x - Math.sin(r) * to, y + 1.1, z + Math.cos(r) * to, 2), up = Math.max(-.9, Math.min(.9, there - y));
        // Spun, it may face anywhere by the end of it.
        if (how == Motion.SPUN) return;
        slope += (-(float) Math.toDegrees(Math.atan2(up, to)) * much * much - slope) * (1 - (float) Math.exp(-dt * 12));
    }
}
