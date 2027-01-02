package com.hoard.game.client;

import com.hoard.engine.cast.Hero;
import com.hoard.engine.cast.Motion;
import com.hoard.engine.cast.Role;
import com.hoard.engine.gl.Stage;
import com.hoard.engine.model.Model;
import com.hoard.engine.model.Paint;
import com.hoard.engine.model.Pose;
import com.hoard.game.client.arms.Hand;
import com.hoard.game.fight.Second;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.foe.Ways;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Family;
import com.hoard.rpg.Mix;
import com.hoard.rpg.Skill;
import com.hoard.rpg.Spell;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The off hand: what it does while a spell is wound up, and what every spell is once it has gone. Whom it touches is seen here, and told to the server. */
final class Spells {
    /** The hand is back where it was so long after letting go. */
    private static final float AFTER = .42f, GROWS = 1.1f;
    private static Spell spell, last;
    private static int slot;
    private static float t, after = 9, grown = 1;
    private static final boolean[] WAS = new boolean[3], RESTING = new boolean[3];
    private static int wanted = -1;
    private static float wait;
    private static boolean twice;
    private static final Deque<Spell> LATELY = new ArrayDeque<Spell>();

    /** One spell, out there. */
    private abstract static class Live {
        float age;
        final Set<Integer> had = new HashSet<Integer>();

        /** False when it is over. */
        abstract boolean run(Stage s, float dt);
    }

    private static final List<Live> LIVE = new ArrayList<Live>(), NEW = new ArrayList<Live>();

    private Spells() {
    }

    static void clear() {
        LIVE.clear();
        NEW.clear();
        LATELY.clear();
        stop();
        after = 9;
    }

    static void stop() {
        spell = null;
        wanted = -1;
        twice = false;
    }

    /** The hand is drawn back, and nothing else can be done until it has gone. */
    static boolean busy() {
        return spell != null;
    }

    /** With "Three in a Row", whether this would be the third. */
    static boolean third(Spell s) {
        return Fight.I.knows(Skill.WEAVE) && LATELY.size() == 2 && !LATELY.contains(s) && LATELY.peekFirst() != LATELY.peekLast();
    }

    static int colour(Spell s) {
        switch (s) {
            case LANCE: return 0xFF9A38;
            case RIME: return 0x9ADCFF;
            case CHAIN: return 0xA898FF;
            case UPTHRUST: return 0xD8B070;
            case HOOK: return 0x8CF0C0;
            case WARD: return 0x70C8F0;
            case STARFALL: return 0xFFE090;
            default: return 0xB8E0FF;
        }
    }

    // ---- the hand

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        after += dt;
        for (int i = 0; i < 3; i++) {
            // In a fight nobody looks into the corner to see whether it is ready again.
            boolean rested = Mine.KIT.ready(i) != null && Mine.ready(Mine.KIT.ready(i)) >= 1;
            if (rested && RESTING[i] && Music.danger() > 0 && Fight.I.dying < 0) Noises.near("focus.full", .2f, 1.5f);
            RESTING[i] = Mine.KIT.ready(i) != null && !rested;
            boolean down = Keys.down(Keys.SPELLS[i]) && !Reckon.on() && Fight.I.dying < 0 && !Candle.held();
            if (down && !WAS[i] && Mine.KIT.ready(i) != null) {
                wanted = i;
                wait = .35f;
            }
            WAS[i] = down;
        }
        if (wanted >= 0) {
            Fight f = Fight.I;
            boolean free = spell == null && after > .12f && f.swap < 0 && f.drink < 0 && f.winded <= 0 && (f.move == null || f.t >= f.move.spent);
            if (free && Mine.canCast(wanted)) begin(wanted);
            else if ((wait -= Feel.real) <= 0) {
                if (spell == null) nothing(palm(s));
                wanted = -1;
            }
        }
        // With "Long Breath" the world leans back, and the hand does not.
        if (spell != null) wind(s, p, Fight.I.knows(Skill.BREATH) ? Feel.real : dt);
        for (Iterator<Live> i = LIVE.iterator(); i.hasNext(); ) {
            Live l = i.next();
            l.age += dt;
            if (!l.run(s, dt)) i.remove();
        }
        LIVE.addAll(NEW);
        NEW.clear();
    }

    /** Something in the hand, but nothing comes. */
    private static void nothing(double[] h) {
        Noises.near("ui.deny", .7f, 1);
        for (int i = 0; i < 6; i++) Fx.mote("smoke_" + i % 3).at(h[0], h[1], h[2]).going(Fx.spread(.6), .6, Fx.spread(.6)).size(.1, .3).colour(0x8890A0).glow(.2, .5).life(.4);
    }

    private static void begin(int i) {
        spell = Mine.KIT.ready(i);
        slot = i;
        wanted = -1;
        t = 0;
        grown = 1;
        Fight f = Fight.I;
        if (f.guard) f.lower();
        if (f.drawing) f.stop();
        f.inspect = -1;
        Hands.I.fresh();
        if (f.knows(Skill.BREATH)) Feel.slow(.32f, spell.windup * 2.2f, .25f);
        // Heard as well as seen: the three that leave something on people each begin with a little of what they will be.
        if (spell == Spell.LANCE) Noises.near("burning", .45f, 1.35f);
        else if (spell == Spell.RIME) Noises.near("arm.floe.freeze", .3f, 1.5f);
        else if (spell == Spell.CHAIN) Noises.near("charged", .45f, 1.4f);
        else Noises.near("focus.full", .35f, .7f + spell.ordinal() * .06f);
    }

    private static void wind(Stage s, EntityPlayerSP p, float dt) {
        t += dt;
        int c = colour(spell);
        double[] h = palm(s);
        float k = Math.min(1, t / spell.windup);
        gather(s, p, h, c, k, dt);
        if (t < spell.windup) return;
        boolean held = Fight.I.knows(Skill.HELD) && Keys.down(Keys.SPELLS[slot]);
        if (held) {
            float most = Math.min(2, (Mine.free > 0 || third(spell) ? 1 : 0) + Mine.focus / spell.cost), was = grown;
            grown = Math.max(1, Math.min(most, 1 + (t - spell.windup) / GROWS));
            if (was < 2 && grown >= 2) {
                Noises.near("focus.full", .7f, 1.3f);
                Flights.flare(h[0], h[1], h[2], c, .8f);
            }
            Feel.rattle(.03f * grown);
            if (t < spell.windup + GROWS + 1.6f) return;
        }
        release(s, p, h);
    }

    /** What is to be seen in the hand before it goes: each comes together in a way of its own, so that one knows which it is without reading. */
    private static void gather(Stage s, EntityPlayerSP p, double[] h, int c, float k, float dt) {
        double mx = p.motionX * 20, mz = p.motionZ * 20;
        switch (spell) {
            case LANCE: {
                // The fire goes into the spear: as the one grows long and white, the other goes down.
                light(s, h, c, (.4f + 1.3f * k * k) * grown, 5);
                double[] d = Fight.look(s, 1, 0, 0, new double[3]);
                double wx = d[0] - s.x, wy = d[1] - s.y, wz = d[2] - s.z, back = .07 + .16 * k, on = .08 + .34 * k * grown;
                double[] line = {h[0] - wx * back, h[1] - wy * back, h[2] - wz * back, h[0], h[1], h[2], h[0] + wx * on, h[1] + wy * on, h[2] + wz * on};
                float w = .055f * k * grown;
                s.ribbons.add(new Stage.Ribbon(line, new float[]{0, w * 2, 0}, new float[]{.4f, 1, 1}, 1, .5f, .13f, 2));
                s.ribbons.add(new Stage.Ribbon(line, new float[]{0, w * .8f, 0}, new float[]{.4f, 1, 1}, 1, .95f, .74f, 2.8f));
                for (float n = dt * 80; n > Fx.R.nextFloat(); n--) {
                    double a = Fx.R.nextDouble() * 6.283, r = .2 + Fx.R.nextDouble() * .12, u = Fx.spread(.2);
                    Fx.mote("fire_0").film(Fx.FIRE).at(h[0] + Math.cos(a) * r, h[1] + u, h[2] + Math.sin(a) * r).going(-Math.cos(a) * r * 6 + mx, -u * 6 + .3, -Math.sin(a) * r * 6 + mz).size(.2 - .09 * k, -.5).glow(.85, 1).life(.13);
                }
                return;
            }
            case RIME: {
                // Hard little pieces that close on the palm, and the cold that runs down off it.
                light(s, h, c, .3f + .5f * k, 4);
                for (int i = 0; i < 7; i++) {
                    double a = i * 2.4 + t * 9 * (1 - k), r = .05 + (.3 - .012 * i) * (1 - k), u = ((i * 5 % 7) - 3) * .03;
                    float w = (.03f + .012f * (i % 3)) * (.3f + .7f * k) * (float) Math.sqrt(grown), v = i % 2 == 0 ? 1 : .8f;
                    s.chips.add(new Stage.Chip(h[0] + Math.cos(a) * r, h[1] + u, h[2] + Math.sin(a) * r, w, i * 53, i * 31, 0, .82f * v, .95f * v, 1, .45f));
                }
                for (float n = dt * 34; n > Fx.R.nextFloat(); n--) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(h[0] + Fx.spread(.07), h[1] - .04, h[2] + Fx.spread(.07)).going(mx + Fx.spread(.15), -.7, mz + Fx.spread(.15)).size(.08, .35).colour(0xD8F0FF).glow(.45, .4).life(.3).fade(.8);
                return;
            }
            case CHAIN: {
                // It will not keep still: it bites at the air, and its light stutters.
                light(s, h, c, (.25f + Fx.R.nextFloat() * 1.3f * k) * grown, 5);
                s.motes.add(new Stage.Mote("glow", h[0], h[1], h[2], .13f * k * grown, 0, .9f, .87f, 1, .8f, 2));
                for (float n = dt * (14 + 26 * k); n > Fx.R.nextFloat(); n--) {
                    double a = Fx.R.nextDouble() * 6.283, r = (.12 + Fx.R.nextDouble() * .16) * (.5 + .5 * k) * Math.sqrt(grown);
                    Fx.arc(h, new double[]{h[0] + Math.cos(a) * r, h[1] + Fx.spread(.22), h[2] + Math.sin(a) * r}, .1, .5, 0xA898FF, 2.4, .06);
                }
                return;
            }
            default:
        }
        light(s, h, c, (.5f + k) * grown, 5);
        s.motes.add(new Stage.Mote("glow", h[0], h[1], h[2], .22f * k * grown, 0, red(c), green(c), blue(c), .8f, 1.6f));
        s.motes.add(new Stage.Mote("circle", h[0], h[1], h[2], .42f * k * grown, Feel.now() * 260, red(c), green(c), blue(c), .85f * k, 1.8f));
        // It is drawn in from all round.
        for (float n = dt * 90; n > Fx.R.nextFloat(); n--) {
            double a = Fx.R.nextDouble() * 6.283, r = .3 + Fx.R.nextDouble() * .25, u = Fx.spread(.3);
            Fx.mote("spark").at(h[0] + Math.cos(a) * r, h[1] + u, h[2] + Math.sin(a) * r).going(-Math.cos(a) * r * 6 + mx, -u * 6, -Math.sin(a) * r * 6 + mz).size(.05, -.1).colour(c).glow(2, 1).life(.16);
        }
    }

    /** What shows at the hand as it goes. The fire brings its own, and not one of the three is a ring. */
    private static void leaves(Spell it, double[] h, float much) {
        switch (it) {
            case LANCE:
                break;
            case RIME:
                Fx.mote("glow").at(h[0], h[1], h[2]).size(.3, 5).colour(0xD8F4FF).glow(1.2, .6).life(.09);
                Fx.lamp(h[0], h[1], h[2], 0x9ADCFF, 1.2 * much, 6, .2);
                break;
            case CHAIN:
                Fx.mote("star").at(h[0], h[1], h[2]).size(.5 * much, -3).turn(Fx.R.nextFloat() * 90, 0).colour(0xF0ECFF).glow(2.8, 1).life(.07).fade(0);
                Fx.lamp(h[0], h[1], h[2], 0xB0A0FF, 2 * much, 8, .12);
                break;
            default:
                Flights.flare(h[0], h[1], h[2], colour(it), much);
        }
    }

    private static void release(Stage s, EntityPlayerSP p, double[] h) {
        Spell it = spell;
        last = it;
        spell = null;
        after = 0;
        // Where there is no ground, or a roof right above it, nothing can stand up, and nothing is paid.
        if (it == Spell.UPTHRUST && Rise.at(s, p) == null) {
            nothing(h);
            return;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("spell", it.id);
        tag.setFloat("much", grown);
        Wire.toServer("cast", tag);
        boolean free = Mine.free > 0 || third(it);
        twice = !free && Mine.focus > 98 && Fight.I.knows(Skill.OVERFLOW) && it != Spell.WARD && it != Spell.DOUBLE;
        if (free && LATELY.size() == 2) LATELY.clear();
        else {
            LATELY.addLast(it);
            if (LATELY.size() > 2) LATELY.removeFirst();
        }
        // What is free is the spell. What it grows by is paid for.
        Mine.focus = Math.max(0, Mine.focus - it.cost * (free ? grown - 1 : grown));
        Mine.free = 0;
        Mine.REST[it.ordinal()] = it.rest;
        Hands.I.fresh();
        leaves(it, h, 1 + grown * .3f);
        Noises.near("spell." + it.id, 1, 1.04f - .07f * grown);
        go(s, p, it, grown);
        if (twice) {
            final float much = grown;
            add(new Live() {
                @Override
                boolean run(Stage s, float dt) {
                    if (age < .3f) return true;
                    double[] h = palm(s);
                    leaves(it, h, 1.2f);
                    Noises.near("spell." + it.id, .8f, 1.12f);
                    after = 0;
                    go(s, Minecraft.getMinecraft().thePlayer, it, much);
                    return false;
                }
            });
        }
    }

    private static void add(Live l) {
        NEW.add(l);
    }

    /** Which hand it is: the left, unless that one is holding a bow. */
    private static boolean left() {
        return Fight.I.weapon().family != Family.BOW;
    }

    private static double[] palm(Stage s) {
        Hand h = left() ? Hands.I.left : Hands.I.right;
        double k = Hands.wide(s);
        return Fight.turn(s, h.x * k, (h.y + .08) * k, h.z - .1, new double[3]);
    }

    /** Puts the casting hand where it should be now, if there is any casting. True if there is. */
    static boolean pose(Hand h, Hand spare) {
        if (spell == null && after >= AFTER) return false;
        int side = left() ? -1 : 1;
        if (spell != null) {
            float k = Math.min(1, t / Math.max(.08f, spell.windup));
            k = k * k * (3 - 2 * k);
            drawn(spare, spell, side);
            float shake = (float) Math.sin(t * 70) * .004f * k * grown;
            h.towards(spare, k);
            h.x += shake;
            h.y -= shake;
            h.open = 1;
            return true;
        }
        // Out, held a moment, and home.
        float in = Math.min(1, after / .055f), back = Math.max(0, (after - .17f) / (AFTER - .17f));
        back = back * back * (3 - 2 * back);
        Hand home = new Hand().set(h);
        drawn(h, last, side);
        thrown(spare, last, side);
        h.towards(spare, 1 - (1 - in) * (1 - in));
        h.towards(home, back);
        if (back < .8f) h.open = last == Spell.HOOK || last == Spell.UPTHRUST ? 0 : 1;
        return true;
    }

    private static void drawn(Hand h, Spell s, int side) {
        switch (s) {
            case LANCE: put(h, side, .46, -.10, -.44, 10, 60, 0); break;
            case RIME: put(h, side, .12, -.24, -.50, -60, 50, 30); break;
            case CHAIN: put(h, side, .36, -.04, -.56, -10, 86, 0); break;
            case UPTHRUST: put(h, side, .40, -.46, -.84, -6, 20, 50); break;
            case HOOK: put(h, side, .56, -.20, -.48, 30, 66, 20); break;
            case WARD: put(h, side, .20, -.20, -.62, -10, 88, 90); break;
            case STARFALL: put(h, side, .40, -.08, -.86, 0, 70, 40); break;
            default: put(h, side, .24, -.22, -.52, -30, 70, 60);
        }
    }

    private static void thrown(Hand h, Spell s, int side) {
        // The flat of the hand to them, out of the way of what goes there.
        switch (s) {
            case LANCE: put(h, side, .27, -.27, -.98, -8, 80, 0); break;
            case RIME: put(h, side, .46, -.26, -.94, 26, 66, 24); break;
            case CHAIN: put(h, side, .25, -.24, -1.0, -10, 72, 0); break;
            case UPTHRUST: put(h, side, .30, -.04, -.80, -4, 88, 70); break;
            case HOOK: put(h, side, .24, -.28, -1.02, -8, 50, 80); break;
            case WARD: put(h, side, .24, .06, -.76, 0, 100, 0); break;
            case STARFALL: put(h, side, .30, -.40, -.98, 0, 40, 60); break;
            default: put(h, side, .34, -.26, -.98, 14, 74, 20);
        }
    }

    private static void put(Hand h, int side, double x, double y, double z, double az, double el, double roll) {
        h.x = (float) x * side;
        h.y = (float) y;
        h.z = (float) z;
        h.az = (float) az * side;
        h.el = (float) el;
        h.roll = (float) roll * side;
        h.open = 1;
    }

    // ---- what they are

    private static float red(int c) {
        return (c >> 16 & 255) / 255f;
    }

    private static float green(int c) {
        return (c >> 8 & 255) / 255f;
    }

    private static float blue(int c) {
        return (c & 255) / 255f;
    }

    private static void light(Stage s, double[] at, int c, float much, float reach) {
        s.lamps.add(new Stage.Lamp(at[0], at[1], at[2], red(c) * much, green(c) * much, blue(c) * much, reach));
    }

    private static void go(Stage s, EntityPlayerSP p, Spell it, float much) {
        switch (it) {
            case LANCE:
                Feel.kick(0, -1.8f, .8f);
                lance(s, much);
                break;
            case RIME:
                Feel.kick(.8f, -.4f, -.8f);
                Feel.nudge(0, 0, .05f);
                Feel.rattle(.14f * much);
                rime(s, p, much);
                break;
            case CHAIN:
                Feel.kick(0, -1.6f, 0);
                Feel.nudge(0, 0, .07f);
                Feel.flash(.75f, .7f, 1, .14f, .06f);
                chain(s, p, much);
                break;
            case UPTHRUST:
                Feel.kick(0, -2.2f, 0);
                upthrust(s, p, much);
                break;
            case HOOK:
                Feel.kick(0, -.8f, .8f);
                hook(s, p, much);
                break;
            case WARD:
                Feel.kick(0, 1.2f, 0);
                ward(p, much);
                break;
            case STARFALL:
                Feel.kick(0, 2.4f, 0);
                starfall(s, p, much);
                break;
            default:
                Feel.kick(0, -.6f, 1);
                for (int i = 0; i < 26; i++) Fx.mote("spark").at(p.posX + Fx.spread(.5), p.posY + Fx.R.nextDouble() * 1.8, p.posZ + Fx.spread(.5)).going(Fx.spread(2), Fx.R.nextDouble() * 2, Fx.spread(2)).size(.12, -.1).colour(0xB8E0FF).glow(1.8, .9).life(.5);
        }
    }

    /** Tells the server, and shows it at once. */
    static void touch(Spell it, EntityFoe e, double[] at, String part, double wx, double wy, double wz, float much, float hard) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("foe", e.getEntityId());
        t.setString("spell", it.id);
        t.setFloat("much", much);
        t.setString("part", part);
        Fight.put(t, "a", at[0], at[1], at[2]);
        Fight.put(t, "w", wx, wy, wz);
        Wire.toServer("spell", t);
        e.feel(wx, wz, Math.min(1, hard), .03f + .06f * hard);
        Fight.I.hitAt = Feel.now();
        Mine.target = e;
    }

    private static List<EntityFoe> around(double x, double y, double z, double reach) {
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, 70)) {
            double dx = e.posX - x, dy = Math.max(0, Math.abs(e.posY + e.height / 2 - y) - e.height / 2), dz = e.posZ - z, r = reach + e.width / 2;
            // It goes round a corner no more than we do.
            if (dx * dx + dy * dy + dz * dz < r * r && Ways.blow(e.worldObj, x, y + .3, z, e.posX, e.posY + e.height * .6, e.posZ)) l.add(e);
        }
        return l;
    }

    // ---- fire

    private static void lance(Stage s, final float much) {
        final double[] at = palm(s), from = at.clone(), to = new double[3];
        Flights.aim(70, .25, to);
        double dx = to[0] - at[0], dy = to[1] - at[1], dz = to[2] - at[2], l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
        final double wx = dx / l, wy = dy / l, wz = dz / l;
        // Two ways across it, for what winds round it.
        double flat = Math.max(.05, Math.sqrt(wx * wx + wz * wz));
        final double rx = -wz / flat, rz = wx / flat, ux = -wy * rz, uy = wx * rz * -1 + wz * rx, uz = wy * rx;
        // It kicks as it goes.
        Feel.punch = Math.max(Feel.punch, .22f + .1f * much);
        Feel.nudge(0, 0, .09f);
        Feel.rattle(.16f * much);
        Fx.mote("blast_0").film(Fx.BLAST).at(at[0] + wx * .35, at[1] + wy * .35, at[2] + wz * .35).turn(Fx.R.nextInt(4) * 90, 0).size(.35, 2.2).glow(1, .95).life(.16).fade(.3);
        Fx.lamp(at[0], at[1], at[2], 0xFF8A30, 2.4 * much, 13, .28);
        for (int i = 0; i < 18; i++) {
            double k = 5 + Fx.R.nextDouble() * 12;
            Fx.mote("ember").at(at[0], at[1], at[2]).going(wx * k + Fx.spread(3), wy * k + Fx.spread(3) + .6, wz * k + Fx.spread(3)).size(.07, -.08).air(9, 2.4).colour(i % 3 == 0 ? 0xFFF0B0 : 0xFFA030).glow(2, 1).life(.25 + Fx.R.nextDouble() * .3);
        }
        add(new Live() {
            int left = much > 1.6f ? 3 : 1;
            double gone, scorched;

            @Override
            boolean run(Stage s, float dt) {
                double far = 44 * dt;
                double[] a = at.clone(), b = {at[0] + wx * far, at[1] + wy * far, at[2] + wz * far};
                MovingObjectPosition wall = Minecraft.getMinecraft().theWorld.rayTraceBlocks(new Vec3(a[0], a[1], a[2]), new Vec3(b[0], b[1], b[2]), false, true, false);
                if (wall != null) {
                    b[0] = wall.hitVec.xCoord;
                    b[1] = wall.hitVec.yCoord;
                    b[2] = wall.hitVec.zCoord;
                }
                while (true) {
                    // Whoever stands in front has it first, however far it goes in one frame.
                    EntityFoe e = null;
                    EntityFoe.Touch q = null;
                    for (EntityFoe o : Fight.I.foes(Minecraft.getMinecraft().thePlayer, 70)) {
                        if (had.contains(o.getEntityId())) continue;
                        EntityFoe.Touch w = Fight.touch(o, a, b, .25 * much);
                        if (w == null || q != null && w.along >= q.along) continue;
                        e = o;
                        q = w;
                    }
                    if (e == null) break;
                    had.add(e.getEntityId());
                    double[] h = {q.x, q.y, q.z};
                    touch(Spell.LANCE, e, h, q.part, wx, wy, wz, much, 1);
                    Fx.hit(q.x, q.y, q.z, wx, wy, wz, e.kind.made, 1.2f, q.part.toLowerCase(java.util.Locale.ROOT).contains("head"));
                    trail(a, h);
                    burst(h, wx, wy, wz, much);
                    Feel.stop(.09f);
                    if (--left <= 0) return false;
                    System.arraycopy(h, 0, a, 0, 3);
                }
                System.arraycopy(b, 0, at, 0, 3);
                trail(a, b);
                if (wall != null) {
                    burst(at, -wx * .3, .4, -wz * .3, much);
                    Fx.splinter(wall, 18, false);
                    if (tinder(at)) fire(at[0], at[1], at[2], 2.2f * much);
                    return false;
                }
                // A white heart, fire about it, and dark red outside that.
                double length = Math.min(5.5 * much, gone);
                // One that meets nobody burns itself out.
                float still = Math.max(0, Math.min(1, (1.6f - age) / .45f));
                int n = 9;
                double[] line = new double[n * 3], one = new double[n * 3], two = new double[n * 3];
                float[] skin = new float[n], body = new float[n], heart = new float[n], string = new float[n], al = new float[n], faint = new float[n];
                for (int i = 0; i < n; i++) {
                    double k = i / (n - 1.0), back = (1 - k) * length, x = at[0] - wx * back, y = at[1] - wy * back, z = at[2] - wz * back;
                    line[i * 3] = x;
                    line[i * 3 + 1] = y;
                    line[i * 3 + 2] = z;
                    double turn = (gone - back) * 1.9, wide = .34 * much * Math.sin(Math.PI * Math.min(1, .12 + k * .86)), c = Math.cos(turn) * wide, q = Math.sin(turn) * wide;
                    for (int j = 0; j < 2; j++) {
                        double[] o = j == 0 ? one : two;
                        double sign = j == 0 ? 1 : -1;
                        o[i * 3] = x + (rx * c + ux * q) * sign;
                        o[i * 3 + 1] = y + uy * q * sign;
                        o[i * 3 + 2] = z + (rz * c + uz * q) * sign;
                    }
                    // Narrow behind, full near the head, and a point.
                    float fat = (float) (i == n - 1 ? .08 : Math.pow(k, .8) * (k > .8 ? .8 : 1));
                    // By our own hand it is a thread, or there would be nothing else to see.
                    fat *= (float) Math.min(1, .15 + Math.max(0, gone - back) / 5) * still;
                    skin[i] = .82f * fat * much;
                    body[i] = .46f * fat * much;
                    heart[i] = .2f * fat * much;
                    string[i] = .09f * fat * much + .01f;
                    al[i] = (float) Math.min(1, k * 1.8);
                    faint[i] = al[i] * .5f;
                }
                s.ribbons.add(new Stage.Ribbon(line, skin, faint, .82f, .2f, .07f, 1.5f));
                s.ribbons.add(new Stage.Ribbon(line, body, al, 1, .5f, .13f, 2));
                s.ribbons.add(new Stage.Ribbon(line, heart, al, 1, .95f, .74f, 2.8f));
                s.ribbons.add(new Stage.Ribbon(one, string, al, 1, .74f, .28f, 2.2f));
                s.ribbons.add(new Stage.Ribbon(two, string, al, 1, .42f, .12f, 2.2f));
                float near = (float) Math.min(1, .2 + gone / 6) * still;
                s.motes.add(new Stage.Mote("glow", at[0], at[1], at[2], 2.1f * much * near, 0, 1, .55f, .2f, .7f, 1.6f));
                s.motes.add(new Stage.Mote("blast_1", at[0] - wx * .2, at[1] - wy * .2, at[2] - wz * .2, 1.15f * much * near, (float) (gone * 70), 1, 1, 1, 1, 1.05f));
                light(s, at, 0xFF8A30, 3.8f * much * still, 15);
                if (age < 1.6f) return true;
                for (int i = 0; i < 5; i++) Fx.mote("smoke_" + i % 3).at(at[0], at[1], at[2]).going(wx * 4 + Fx.spread(1), .6 + Fx.spread(.5), wz * 4 + Fx.spread(1)).size(.5, .9).air(-.2, 2).colour(0x3A2C30).glow(.1, .5).life(.8).fade(.8);
                return false;
            }

            /** What it leaves in the air, and what it does to the ground it goes low over. */
            private void trail(double[] a, double[] b) {
                double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2], far = Math.sqrt(x * x + y * y + z * z);
                for (double k = 0; k < far; k += .28) {
                    double d = gone + k, near = Math.min(1, d / 6);
                    if (d < 1.2) continue;
                    double px = a[0] + wx * k, py = a[1] + wy * k, pz = a[2] + wz * k;
                    int i = Fx.R.nextInt(6);
                    Fx.mote("fire_" + (i & 3)).at(px + Fx.spread(.2), py + Fx.spread(.2), pz + Fx.spread(.2)).going(wx * 3 + Fx.spread(.9), wy * 3 + .5 + Fx.R.nextDouble(), wz * 3 + Fx.spread(.9)).turn(Fx.spread(24), 0).size((.3 + Fx.R.nextDouble() * .34) * near * much, -.7).air(0, 3).glow(.8, .95).life(.22 + Fx.R.nextDouble() * .3);
                    if (i == 0) Fx.mote("ember").at(px, py, pz).going(Fx.spread(1.6), Fx.spread(1.4) + .5, Fx.spread(1.6)).size(.08, -.04).air(3, .6).colour(0xFFB040).glow(2.2, 1).life(.5 + Fx.R.nextDouble() * .6);
                    if (i == 1) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(px, py, pz).going(Fx.spread(.4), .5 + Fx.R.nextDouble() * .5, Fx.spread(.4)).size(.3 * near, .7).colour(0x3A2C30).glow(.1, .5).life(.6 + Fx.R.nextDouble() * .5).later(.12);
                    if (d - scorched > 1.3) {
                        scorched = d;
                        double g = Fx.ground(px, py, pz, 3);
                        if (py - g < 1.9 && py > g) {
                            Fx.mark("scorch", px, g, pz, .8 * much, 0, Fx.R.nextInt(4) * 90, 0x140C08, .6, .8, 7);
                            for (int q = 0; q < 2; q++) Fx.mote("fire_" + Fx.R.nextInt(4)).at(px + Fx.spread(.35), g + .16, pz + Fx.spread(.35)).going(0, .5, 0).size(.34, -.4).glow(.8, 1).life(.3 + Fx.R.nextDouble() * .4).later(.05 * q);
                        }
                    }
                }
                gone += far;
            }
        });
    }

    /** The same three as a friend throws them, who sees to it himself whom they touch: from his hand to where they end, and whether anything is there. */
    static void theirs(String spell, final double[] from, final double[] to, final float much, final boolean meets) {
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
        final double far = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz)), wx = dx / far, wy = dy / far, wz = dz / far;
        if (spell.equals("lance")) {
            Fx.lamp(from[0], from[1], from[2], 0xFF8A30, 2 * much, 10, .25);
            add(new Live() {
                double gone;

                @Override
                boolean run(Stage s, float dt) {
                    double was = gone;
                    gone = Math.min(far, gone + 44 * dt);
                    for (double k = was; k < gone; k += .4) Fx.mote("fire_" + Fx.R.nextInt(4)).at(from[0] + wx * k + Fx.spread(.2), from[1] + wy * k + Fx.spread(.2), from[2] + wz * k + Fx.spread(.2)).going(wx * 3 + Fx.spread(.9), wy * 3 + .8, wz * 3 + Fx.spread(.9)).size((.3 + Fx.R.nextDouble() * .3) * much, -.7).air(0, 3).glow(.8, .95).life(.22 + Fx.R.nextDouble() * .3);
                    double back = Math.max(0, gone - 5.5 * much), mid = back + (gone - back) * .8;
                    double[] line = {from[0] + wx * back, from[1] + wy * back, from[2] + wz * back, from[0] + wx * mid, from[1] + wy * mid, from[2] + wz * mid, from[0] + wx * gone, from[1] + wy * gone, from[2] + wz * gone};
                    s.ribbons.add(new Stage.Ribbon(line, new float[]{0, .46f * much, .04f}, new float[]{0, 1, 1}, 1, .5f, .13f, 2));
                    s.ribbons.add(new Stage.Ribbon(line, new float[]{0, .2f * much, .02f}, new float[]{0, 1, 1}, 1, .95f, .74f, 2.8f));
                    double[] at = {line[6], line[7], line[8]};
                    s.motes.add(new Stage.Mote("glow", at[0], at[1], at[2], 2.1f * much, 0, 1, .55f, .2f, .7f, 1.6f));
                    light(s, at, 0xFF8A30, 3.4f * much, 14);
                    if (gone < far) return true;
                    if (meets) burst(at, wx, wy, wz, much);
                    return false;
                }
            });
        } else if (spell.equals("chain")) {
            Fx.arc(from, to, .30, .9, 0xA898FF, 2.8, .15);
            Fx.arc(from, to, .10, 1.5, 0x8C78F0, 2.4, .11);
            Fx.lamp(to[0], to[1], to[2], 0xB0A0FF, 2.2, 8, .25);
            Fx.mote("star").at(to[0], to[1], to[2]).size(1.2, -4).colour(0xF0ECFF).glow(3, 1).life(.1).fade(0);
            Noises.at("arc", to[0], to[1], to[2], .7f, .85f);
            add(new Live() {
                @Override
                boolean run(Stage s, float dt) {
                    if (age < .22f) return true;
                    Fx.arc(from, to, .13, .5, 0xC8BCFF, 2.8, .1);
                    return false;
                }
            });
        } else {
            for (int i = 0; i < 70; i++) {
                double k = 13 + Fx.R.nextDouble() * 7, flat = Math.max(.05, Math.sqrt(wx * wx + wz * wz)), side = Fx.spread(.62), vx = (wx - wz / flat * side) * k, vy = (wy + Fx.spread(.34)) * k, vz = (wz + wx / flat * side) * k;
                if (i % 2 == 0) Fx.mote("smoke_" + i % 3).at(from[0], from[1], from[2]).going(vx, vy, vz).size(.25, 2.6).air(.6, 3.2).colour(0xD8F0FF).glow(.55, .42).turn(Fx.R.nextInt(4) * 90, Fx.spread(60)).life(.55).fade(.8).later(i * .0025);
                else Fx.mote("flake").at(from[0], from[1], from[2]).going(vx * 1.1, vy, vz * 1.1).size(.16 + Fx.R.nextDouble() * .14, 0).air(2, 2).colour(0xE8FAFF).glow(1.5, 1).turn(Fx.R.nextInt(360), Fx.spread(500)).life(.5 + Fx.R.nextDouble() * .4).later(i * .0025);
            }
            Fx.lamp(from[0] + wx * 2, from[1] + wy * 2, from[2] + wz * 2, 0x9ADCFF, 1.5, 8, .25);
        }
    }

    private static void burst(final double[] where, double wx, double wy, double wz, final float much) {
        final double[] at = where.clone();
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        double off = Math.sqrt(p.getDistanceSq(at[0], at[1] - p.getEyeHeight(), at[2]));
        // Right in front of us it would hide whoever it hit.
        float big = much * (float) Math.max(.42, Math.min(1, off / 7));
        Feel.rattle((float) Math.min(.6, 3.4 * much / (3 + off)));
        Feel.punch = Math.max(Feel.punch, (float) Math.min(.4, 2.4 * much / (4 + off)));
        Fx.lamp(at[0], at[1], at[2], 0xFF9038, 6 * much, 18, .6);
        Fx.mote("star").at(at[0], at[1], at[2]).size(2.4 * big, -9).turn(Fx.R.nextFloat() * 90, 0).colour(0xFFF4D0).glow(2.8, 1).life(.09).fade(0);
        Fx.mote("glow").at(at[0], at[1], at[2]).size(2.6 * big, 12).colour(0xFF9A40).glow(2, .9).life(.16);
        // The burst itself, and smaller ones it throws off a moment later.
        Fx.mote("blast_0").film(Fx.BLAST).at(at[0], at[1], at[2]).turn(Fx.R.nextInt(4) * 90, Fx.spread(20)).size(1.9 * big, 3.6 * big).glow(.95, 1).life(.5).fade(.15);
        for (int i = 0; i < 6; i++) {
            double a = i * 1.047 + Fx.spread(.5), r = (.5 + Fx.R.nextDouble() * .7) * big, up = Fx.spread(.7) * big + .25;
            Fx.mote("blast_0").film(Fx.BLAST).at(at[0] + Math.cos(a) * r, at[1] + up, at[2] + Math.sin(a) * r).going(Math.cos(a) * 2 + wx * 1.5, 1.2 + up, Math.sin(a) * 2 + wz * 1.5).air(0, 3).turn(Fx.R.nextInt(4) * 90, Fx.spread(40)).size((.7 + Fx.R.nextDouble() * .7) * big, 1.6 * big).glow(.9, 1).life(.34 + Fx.R.nextDouble() * .24).fade(.15).later(.03 + i * .025);
        }
        // Fire that flies out and falls, sparks that bounce, smoke that stays.
        for (int i = 0; i < 16 * much; i++) Fx.mote("fire_" + (i & 3)).at(at[0], at[1], at[2]).going(wx * 3 + Fx.spread(9), wy * 2 + 2 + Fx.R.nextDouble() * 5, wz * 3 + Fx.spread(9)).size(.46 * Math.max(.6, big), -.55).air(11, 1.4).glow(.85, 1).life(.4 + Fx.R.nextDouble() * .4);
        for (int i = 0; i < 26 * much; i++) Fx.mote("ember").at(at[0], at[1], at[2]).going(wx * 4 + Fx.spread(15), wy * 3 + 2 + Fx.R.nextDouble() * 8, wz * 4 + Fx.spread(15)).size(.06 + Fx.R.nextDouble() * .07, -.03).air(15, .7).colour(i % 4 == 0 ? 0xFFF4C0 : 0xFFA030).glow(2.4, 1).life(.6 + Fx.R.nextDouble() * .9).bounce();
        for (int i = 0; i < 11 * much; i++) Fx.mote("smoke_" + i % 3).at(at[0] + Fx.spread(.5), at[1] + Fx.spread(.4), at[2] + Fx.spread(.5)).going(Fx.spread(1.6), 1.2 + Fx.R.nextDouble() * 1.8, Fx.spread(1.6)).size(.7 * big, 1.1).air(-.3, 1.4).turn(0, Fx.spread(30)).colour(i % 3 == 0 ? 0x4A3A3C : 0x1E181C).glow(0, .8).life(1 + Fx.R.nextDouble() * .9).later(.07 + Fx.R.nextDouble() * .1);
        final double g = Fx.ground(at[0], at[1] + .2, at[2], 4);
        if (at[1] - g < 2.6) {
            Fx.mark("scorch", at[0], g, at[2], 2.8 * much, 0, Fx.R.nextInt(4) * 90, 0x120A08, .9, 1, 14);
            // The ground has its share: clods, and the dust pressed out flat.
            Fx.crumbs(at[0], g, at[2], (int) (14 * much), 5.5, 3.2);
            Fx.dust(at[0], g, at[2], .9 * much, 6);
            // What fell of it burns out where it lies.
            add(new Live() {
                @Override
                boolean run(Stage s, float dt) {
                    float k = 1 - age / 1.7f;
                    for (float n = dt * 34 * k; n > Fx.R.nextFloat(); n--) {
                        double a = Fx.R.nextDouble() * 6.283, r = Math.sqrt(Fx.R.nextDouble()) * 1.15 * much;
                        Fx.mote("fire_" + Fx.R.nextInt(4)).at(at[0] + Math.cos(a) * r, g + .18, at[2] + Math.sin(a) * r).going(0, .6 + Fx.R.nextDouble() * .7, 0).size(.3 + .3 * k, -.5).glow(.8, 1).life(.3 + Fx.R.nextDouble() * .3);
                    }
                    light(s, new double[]{at[0], g + .6, at[2]}, 0xFF7A28, 1.6f * k, 8);
                    return k > .05f;
                }
            });
        }
        Noises.at("spell.lance.hit", at[0], at[1], at[2], 1, 1);
        Noises.at("spell.lance.hit", at[0], at[1], at[2], .8f, .68f);
    }

    /** Whether it would catch. */
    private static boolean tinder(double[] at) {
        for (int i = -1; i <= 1; i++) {
            String n = Fx.cell(at[0], at[1] + i * .6, at[2]).name();
            if (n.contains("GRASS") || n.contains("MEADOW") || n.contains("LEAF") || n.contains("LITTER") || n.contains("LEAVES") || n.contains("HAY") || n.contains("THATCH") || n.contains("HEATH") || n.contains("BRACKEN") || n.contains("REED") || n.contains("GORSE") || n.contains("PLANK") || n.contains("NEEDLES")
                    || n.contains("COPPER") || n.contains("SEDGE")) return true;
        }
        return false;
    }

    /** A patch that burns for a while, and lights whoever stands in it. */
    private static void fire(final double x, final double y, final double z, final float wide) {
        NBTTagCompound t = new NBTTagCompound();
        Fight.put(t, "a", x, y, z);
        t.setFloat("wide", wide);
        Wire.toServer("burn", t);
        add(new Live() {
            @Override
            boolean run(Stage s, float dt) {
                // It spreads from where it began, and dies back.
                float k = Math.min(1, age * 2.4f) * Math.min(1, (5 - age) * .8f);
                if (k <= 0) return false;
                for (float n = dt * 40 * wide * k; n > Fx.R.nextFloat(); n--) {
                    double a = Fx.R.nextDouble() * 6.283, r = Math.sqrt(Fx.R.nextDouble()) * wide * Math.min(1, .3 + age), fx = x + Math.cos(a) * r, fz = z + Math.sin(a) * r, g = Fx.ground(fx, y + 1, fz, 3);
                    if (Double.isNaN(g)) continue;
                    Fx.mote("flame").at(fx, g + .14, fz).going(Fx.spread(.2), .9 + Fx.R.nextDouble() * 1.4 * k, Fx.spread(.2)).size(.36 + .2 * k, -.55).colour(Fx.R.nextInt(3) == 0 ? 0xFFD870 : 0xFF7E28).glow(1.9, .95).life(.35 + Fx.R.nextDouble() * .3);
                    if (Fx.R.nextInt(5) == 0) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(fx, g + .7, fz).going(Fx.spread(.3), 1.3, Fx.spread(.3)).size(.4, .7).colour(0x3A302E).glow(0, .4).life(1.1).fade(.8);
                    if (Fx.R.nextInt(5) == 0) Fx.mote("ember").at(fx, g + .3, fz).going(Fx.spread(.8), 2 + Fx.R.nextDouble(), Fx.spread(.8)).size(.06, -.02).air(-.5, .6).colour(0xFFB040).glow(2, 1).life(1);
                }
                light(s, new double[]{x, y + .7, z}, 0xFF9038, 1.7f * k * (.88f + .12f * (float) Math.sin(age * 19)), 8);
                return true;
            }
        });
        Fx.mark("scorch", x, y, z, wide * 2, 0, Fx.R.nextInt(4) * 90, 0x140C08, .8, .5, 13);
    }

    // ---- cold

    private static void rime(Stage s, final EntityPlayerSP p, final float much) {
        final double x = s.x, y = s.y - .25, z = s.z, reach = 6 * Math.sqrt(much);
        final double[] d = Fight.look(s, 1, 0, 0, new double[3]);
        final double lx = d[0] - s.x, ly = d[1] - s.y, lz = d[2] - s.z, flat = Math.max(.05, Math.sqrt(lx * lx + lz * lz));
        add(new Live() {
            double at = .6, marked = 1.2;

            @Override
            boolean run(Stage s, float dt) {
                at += dt * 19;
                double rx = -lz / flat, rz = lx / flat;
                // So many in a second, and not in a picture.
                if (age < .2f) for (float n = dt * 420; n > Fx.R.nextFloat(); n--) {
                    int i = Fx.R.nextInt(6);
                    double side = Fx.spread(.62), up = Fx.spread(.34), k = 13 + Fx.R.nextDouble() * 7;
                    double vx = (lx + rx * side) * k, vy = (ly + up) * k, vz = (lz + rz * side) * k;
                    if (i % 2 == 0) Fx.mote("smoke_" + i % 3).at(x + lx * .7, y + ly * .7, z + lz * .7).going(vx, vy, vz).size(.25, 2.6).air(.6, 3.2).colour(0xD8F0FF).glow(.55, .42).turn(Fx.R.nextInt(4) * 90, Fx.spread(60)).life(.55).fade(.8);
                    else Fx.mote("flake").at(x + lx * .7, y + ly * .7, z + lz * .7).going(vx * 1.1, vy, vz * 1.1).size(.16 + Fx.R.nextDouble() * .14, 0).air(2, 2).colour(0xE8FAFF).glow(1.5, 1).turn(Fx.R.nextInt(360), Fx.spread(500)).life(.5 + Fx.R.nextDouble() * .4);
                }
                if (age < .25f) light(s, new double[]{x + lx * at * .6, y, z + lz * at * .6}, 0x9ADCFF, 1.5f, 8);
                while (marked < Math.min(at, reach)) {
                    double w = marked * .42;
                    for (double o = -w; o <= w + .01; o += Math.max(.9, w)) {
                        double mx = x + lx / flat * marked + rx * o + Fx.spread(.3), mz = z + lz / flat * marked + rz * o + Fx.spread(.3), g = Fx.ground(mx, y, mz, 5);
                        if (Double.isNaN(g)) continue;
                        Fx.mark("splat", mx, g, mz, 1.5 + marked * .16, 0, Fx.R.nextInt(4) * 90, 0xDCF2FF, .45, .5, 5);
                        if (Fx.R.nextInt(2) == 0) {
                            Fx.Bit c = Fx.chip(0xC8ECFF, .1 + Fx.R.nextDouble() * .1).at(mx, g + .05, mz).air(0, 9).life(5);
                            c.lies = true;
                            c.glow = .3f;
                        }
                        // The cold stays lying in the low places a while after the wind of it has gone.
                        if (Fx.R.nextInt(3) == 0) Fx.mote("smoke_" + Fx.R.nextInt(3)).at(mx, g + .22, mz).going(lx * .5 + Fx.spread(.2), .04, lz * .5 + Fx.spread(.2)).size(.8, .5).colour(0xD0E8F6).glow(.25, .3).turn(Fx.R.nextInt(4) * 90, Fx.spread(12)).life(1.3 + Fx.R.nextDouble() * .8).fade(.8).later(.12);
                    }
                    marked += 1.1;
                }
                for (EntityFoe e : around(x, y, z, Math.min(at, reach))) {
                    if (had.contains(e.getEntityId())) continue;
                    double dx = e.posX - x, dy = e.posY + e.height * .55 - y, dz = e.posZ - z, l = Math.max(.1, Math.sqrt(dx * dx + dy * dy + dz * dz));
                    if ((dx * lx + dy * ly + dz * lz) / l < (l < 2 ? .3 : .78)) continue;
                    double[] h = {e.posX - dx / l * e.width / 2, e.posY + e.height * .6, e.posZ - dz / l * e.width / 2};
                    if (!Fight.I.clear(new Vec3(x, y, z), new Vec3(h[0], h[1], h[2]))) continue;
                    had.add(e.getEntityId());
                    touch(Spell.RIME, e, h, "chest", dx / l, 0, dz / l, much, .5f);
                    caught(e, h, dx / l, dz / l, had.size() == 1);
                }
                return at < reach || age < .25f;
            }
        });
    }

    /** The cold has somebody: a crust flies off him, and it has grown up round his feet where he stood. */
    private static void caught(EntityFoe e, double[] h, double wx, double wz, boolean first) {
        Fx.mote("glow").at(h[0], h[1], h[2]).size(.7 + .4 * e.width, 3).colour(0xC8F0FF).glow(1.5, .7).life(.1);
        for (int i = 0; i < 14; i++) {
            Fx.Bit c = Fx.chip(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xC0ECFF : 0x86C4EC, .05 + Fx.R.nextDouble() * .09).at(h[0] + Fx.spread(e.width / 2), h[1] + Fx.spread(e.height * .35), h[2] + Fx.spread(e.width / 2)).going(wx * 2.5 + Fx.spread(2), .5 + Fx.R.nextDouble() * 2, wz * 2.5 + Fx.spread(2));
            c.glow = .4f;
        }
        double g = Fx.ground(e.posX, e.posY + .4, e.posZ, 2), r = e.width * .5 + .12;
        if (!Double.isNaN(g)) {
            Fx.mark("splat", e.posX, g, e.posZ, 1.5 + e.width, 0, Fx.R.nextInt(4) * 90, 0xE8F8FF, .9, .8, 7);
            for (int i = 0; i < 7; i++) {
                double a = i * .898 + Fx.spread(.3), tall = .2 - .02 * (i % 4);
                for (int j = 0; j < 2; j++) {
                    Fx.Bit c = Fx.chip(j == 0 ? 0xA8DCF8 : 0xF0FBFF, tall * (1 - .4 * j)).at(e.posX + Math.cos(a) * (r + .06 * j), g + .05 + j * tall * .8, e.posZ + Math.sin(a) * (r + .06 * j)).life(2.6 + Fx.R.nextDouble() * .8);
                    c.lies = true;
                    c.glow = .35f;
                }
            }
        }
        Noises.at("arm.floe.hit", h[0], h[1], h[2], first ? 1 : .6f, first ? .8f : .95f);
        if (!first) return;
        Feel.stop(.055f);
        Feel.rattle(.2f);
    }

    // ---- lightning

    private static void chain(Stage s, final EntityPlayerSP p, final float much) {
        final double[] from = palm(s), to = new double[3];
        EntityFoe e = Flights.aim(20, .5, to);
        if (e == null) e = Fight.I.ahead(p, 18, .92);
        if (e == null) {
            Fx.arc(from, to.clone(), .16, .8, 0xA898FF, 2.6, .25);
            Fx.lamp(to[0], to[1], to[2], 0xB0A0FF, 1.6, 6, .2);
            Fx.mark("scorch", to[0], to[1], to[2], 1, 0, 0, 0x1C1824, .7, 0, 8);
            Noises.at("arc", to[0], to[1], to[2], .6f, .85f);
            for (int i = 0; i < 12; i++) Fx.mote("ember").at(to[0], to[1], to[2]).going(Fx.spread(5), Fx.R.nextDouble() * 4, Fx.spread(5)).size(.1, -.1).air(12, 1).colour(0xD8D0FF).glow(2.6, 1).life(.3);
            return;
        }
        final EntityFoe first = e;
        final int most = Math.round(5 * much);
        add(new Live() {
            EntityFoe now = first;
            double[] was = from;
            final List<EntityFoe> all = new ArrayList<EntityFoe>();
            final List<double[]> path = new ArrayList<double[]>();
            float next;
            boolean done;

            @Override
            boolean run(Stage s, float dt) {
                if (age < next) return true;
                if (done) {
                    // Dark for a moment, and then once more down the whole of the way it took: thin, white, and gone.
                    // From where the hand is by now, or the end of it would hang in the air before us.
                    path.set(0, palm(s));
                    for (int i = 1; i < path.size(); i++) {
                        Fx.arc(path.get(i - 1), path.get(i), .13, .5, 0xC8BCFF, 2.8, .1);
                        if (i < 4) Fx.lamp(path.get(i)[0], path.get(i)[1], path.get(i)[2], 0xB0A0FF, 1.3, 6, .14);
                    }
                    return false;
                }
                next += .07f;
                double[] at = {now.posX, now.posY + now.height * .6, now.posZ};
                double dx = at[0] - was[0], dz = at[2] - was[2], l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                if (path.isEmpty()) path.add(was);
                path.add(at);
                Fx.arc(was, at, .30, .9, 0xA898FF, 2.8, .15);
                Fx.arc(was, at, .10, 1.5, 0x8C78F0, 2.4, .11);
                Fx.lamp(at[0], at[1], at[2], 0xB0A0FF, 2.4, 8, .3);
                Fx.mote("star").at(at[0], at[1], at[2]).size(1.2, -4).colour(0xF0ECFF).glow(3, 1).life(.1).fade(0);
                for (int i = 0; i < 12; i++) Fx.mote("ember").at(at[0], at[1], at[2]).going(Fx.spread(7), Fx.spread(5) + 2, Fx.spread(7)).size(.1, -.1).air(12, 1).colour(0xD8D0FF).glow(2.6, 1).life(.35);
                Noises.at("arc", at[0], at[1], at[2], .7f, all.isEmpty() ? .8f : 1.1f + all.size() * .06f);
                // It goes to ground through him, and leaves its mark there.
                double g = Fx.ground(at[0], now.posY + .4, at[2], 3);
                if (!Double.isNaN(g)) {
                    for (int i = 0; i < 2; i++) Fx.arc(at, new double[]{at[0] + Fx.spread(now.width * .8 + .3), g + .03, at[2] + Fx.spread(now.width * .8 + .3)}, .14, .4, 0xA898FF, 2.6, .13);
                    Fx.mark("scorch", at[0], g, at[2], .9 + now.width * .6, 0, Fx.R.nextInt(4) * 90, 0x14101C, .75, .6, 9);
                }
                Feel.stop(all.isEmpty() ? .06f : .025f);
                touch(Spell.CHAIN, now, at, "chest", dx / l, 0, dz / l, much * (1 - .06f * all.size()), .7f);
                Feel.rattle(.16f);
                all.add(now);
                boolean wet = now.isInWater();
                if (wet) for (int i = 0; i < 5; i++) Fx.arc(new double[]{at[0], now.posY + .4, at[2]}, new double[]{at[0] + Fx.spread(5), now.posY + .4, at[2] + Fx.spread(5)}, .08, .5, 0xC0B8FF, 2.4, .3);
                was = at;
                now = Flights.next(now, all, wet ? 14 : 7);
                if (now == null || all.size() >= (wet ? 12 : most)) {
                    done = true;
                    next = age + .16f;
                }
                return true;
            }
        });
    }

    // ---- stone

    private static Model column;

    private static Model column() {
        if (column != null) return column;
        Model m = new Model("column", 16);
        final int[] c = {0xFF8C8580, 0xFF7C7570, 0xFF9A938C, 0xFF6C6662};
        Paint rock = (f, x, y, z, u, v, w, h) -> {
            // The foot of it was in the earth until now.
            if (f != Paint.UP && y < -14 - Math.floorMod(x * 7 + z * 11, 5) * 2) {
                int q = Math.floorMod(x * 31 ^ y * 17 ^ z * 23, 11), lump = Math.floorMod((x / 4) * 5 + (y / 3) * 7 + (z / 4) * 3, 9);
                return lump == 0 ? c[q & 3] : q == 0 ? 0xFF8A6A42 : q < 4 ? 0xFF4A3A28 : q < 8 ? 0xFF5C4A34 : 0xFF6A5439;
            }
            int n = Math.floorMod((x / 3 * 7 ^ y / 4 * 13 ^ z / 3 * 5) + (x * 31 + y * 17 + z * 11) % 5 / 4, 4);
            return f == Paint.UP ? 0xFF9E978F - (Math.floorMod(x * 5 + z * 3, 4) * 0x040404) : c[n];
        };
        Model.Bone r = m.root("all", 0, 0, 0);
        // Its top is at 0, as wide as two blocks, and it is ragged at the edges.
        r.box(-15, -48, -15, 30, 47, 30, rock).box(-14, -2, -12, 24, 2, 26, rock).box(-8, -30, -17, 14, 26, 3, rock).box(14, -40, -9, 3, 30, 16, rock).box(-17, -36, -3, 3, 22, 13, rock).box(-3, -44, 14, 15, 34, 3, rock);
        return column = m.done();
    }

    /** Where the ground is to stand up. */
    private static final class Rise {
        double x, z, g;
        /** Under our own feet. */
        boolean self;

        /** Null if there is no place for it. */
        static Rise at(Stage s, EntityPlayerSP p) {
            double[] to = new double[3];
            EntityFoe e = Flights.aim(16, .5, to);
            if (e == null && s.pitch < 55) e = Fight.I.ahead(p, 14, .94);
            Rise r = new Rise();
            r.x = to[0];
            r.z = to[2];
            double y = to[1];
            if (e != null) {
                r.x = e.posX + e.motionX * 3;
                y = e.posY;
                r.z = e.posZ + e.motionZ * 3;
            }
            r.self = e == null && (s.pitch > 52 || Math.abs(r.x - p.posX) + Math.abs(r.z - p.posZ) < 1.8);
            if (r.self) {
                r.x = p.posX;
                y = p.posY;
                r.z = p.posZ;
            }
            r.g = Fx.ground(r.x, y + .6, r.z, 6);
            if (r.self) {
                // Under a low roof there is nowhere to go.
                for (int i = 1; i <= 4; i++) if (Fx.solid(p.posX, r.g + i + .5, p.posZ)) return null;
                return Double.isNaN(r.g) ? null : r;
            }
            // Whoever points out over an edge means the last of the ground before it.
            double dx = p.posX - r.x, dz = p.posZ - r.z, far = Math.sqrt(dx * dx + dz * dz);
            for (double back = 1.5; Double.isNaN(r.g) && far - back > 2; back += 1.5) {
                double x = to[0] + dx / far * back, z = to[2] + dz / far * back, g = Fx.ground(x, to[1] + (p.posY - to[1]) * back / far + 1, z, 6);
                if (Double.isNaN(g)) continue;
                r.x = x;
                r.z = z;
                r.g = g;
            }
            return Double.isNaN(r.g) ? null : r;
        }
    }

    private static void upthrust(Stage s, final EntityPlayerSP p, final float much) {
        Rise place = Rise.at(s, p);
        if (place == null) return;
        final boolean self = place.self;
        final double x = place.x, z = place.z, g = place.g;
        // Just where the server puts it, and never round our own head.
        double mx = Math.floor(x - .5) + 1, mz = Math.floor(z - .5) + 1;
        if (!self) for (int i = 0; i < 3 && Math.abs(mx - p.posX) < 1.4 && Math.abs(mz - p.posZ) < 1.4; i++)
            if (Math.abs(x - p.posX) >= Math.abs(z - p.posZ)) mx += x >= p.posX ? 1 : -1;
            else mz += z >= p.posZ ? 1 : -1;
        final double cx = mx, cz = mz, hx = x, hz = z;
        if (self) Fight.I.lift = .98;
        final Stage.Actor a = new Stage.Actor(new Pose(column()).settle());
        Fx.crumbs(cx, g, cz, 34, 7, 3);
        Fx.dust(cx, g, cz, 1.8, 3.6);
        Fx.mark("crack", cx, g, cz, 4.4, 0, Fx.R.nextInt(4) * 90, 0x140E0A, .85, 0, 9);
        Feel.rattle(.5f);
        Noises.at("land", cx, g, cz, 1.3f, .65f);
        add(new Live() {
            boolean told, sunk;

            @Override
            boolean run(Stage s, float dt) {
                float up = Math.min(1, age / (self ? .32f : .10f));
                up = 1 - (1 - up) * (1 - up);
                if (age > 4.45f) {
                    up = 1 - (age - 4.45f) / .5f;
                    if (!sunk) {
                        sunk = true;
                        Fx.dust(cx, g, cz, 1.4, 2);
                        Fx.crumbs(cx, g, cz, 14, 3, 2);
                    }
                }
                if (up <= 0) return false;
                a.at(cx, g + 3 * up + .02, cz, 0);
                s.actors.add(a);
                if (!told && (!self || p.posY > g + 2.9 || age > .5f)) {
                    told = true;
                    if (!self || p.posY > g + 2.6) {
                        NBTTagCompound t = new NBTTagCompound();
                        t.setDouble("x", cx);
                        t.setDouble("y", g);
                        t.setDouble("z", cz);
                        Wire.toServer("rise", t);
                    } else {
                        // Something held us down. What is not there for our feet must not be there for our eyes.
                        Fx.crumbs(cx, g, cz, 14, 3, 2);
                        Fx.dust(cx, g, cz, 1.4, 2);
                        return false;
                    }
                }
                if (age < .14f) for (EntityFoe e : around(hx, g + .5, hz, 1.3 * Math.sqrt(much))) {
                    if (had.contains(e.getEntityId())) continue;
                    had.add(e.getEntityId());
                    touch(Spell.UPTHRUST, e, new double[]{e.posX, e.posY + .3, e.posZ}, "legR", 0, 1, 0, much, .9f);
                    Fx.hit(e.posX, e.posY + .3, e.posZ, 0, 1, 0, e.kind.made, .8f, false);
                    Feel.stop(.05f);
                }
                return true;
            }
        });
    }

    // ---- the hook

    private static void hook(Stage s, final EntityPlayerSP p, final float much) {
        final double[] to = new double[3];
        EntityFoe hit = Flights.aim(24, .5, to);
        if (hit == null) {
            hit = Fight.I.ahead(p, 20, .965);
            if (hit != null) {
                to[0] = hit.posX;
                to[1] = hit.posY + hit.height * .6;
                to[2] = hit.posZ;
            }
        }
        final EntityFoe e = hit;
        final double far = Math.sqrt((to[0] - s.x) * (to[0] - s.x) + (to[1] - s.y) * (to[1] - s.y) + (to[2] - s.z) * (to[2] - s.z));
        final boolean wall = e == null && far < 23.5;
        add(new Live() {
            boolean in;
            float since;

            @Override
            boolean run(Stage s, float dt) {
                double k = Math.min(1, age * 85 / Math.max(1, far));
                double[] h = palm(s), at = {h[0] + (to[0] - h[0]) * k, h[1] + (to[1] - h[1]) * k, h[2] + (to[2] - h[2]) * k};
                if (in && e != null) {
                    to[0] = e.posX;
                    to[1] = e.posY + e.height * .6;
                    to[2] = e.posZ;
                }
                line(s, h, at, in ? 0 : .25 * (1 - k));
                if (k < 1) return true;
                if (!in) {
                    in = true;
                    if (e == null && !wall) return false;
                    Noises.at("spell.hook.hit", to[0], to[1], to[2], 1, 1);
                    Flights.flare(to[0], to[1], to[2], 0x8CF0C0, 1);
                    if (e != null) touch(Spell.HOOK, e, to, "chest", (h[0] - to[0]) / far, .2, (h[2] - to[2]) / far, much, .6f);
                    Feel.kick(0, 1, -.6f);
                    if (e == null || e.kind.weight > 3) Fight.I.tow(to[0], to[1], to[2]);
                }
                since += dt;
                double left = Math.sqrt((to[0] - s.x) * (to[0] - s.x) + (to[2] - s.z) * (to[2] - s.z));
                return since < .7f && left > 1.6 && (e == null || !e.isDead) && (since < .1f || Fight.I.towed != null || e != null && e.kind.weight <= 3);
            }
        });
    }

    private static void line(Stage s, double[] a, double[] b, double wave) {
        int n = 16;
        double[] at = new double[n * 3];
        float[] w = new float[n], al = new float[n], thin = new float[n];
        for (int i = 0; i < n; i++) {
            double k = i / (n - 1.0), q = Math.sin(k * 22 + Feel.now() * 40) * wave * Math.sin(k * Math.PI);
            at[i * 3] = a[0] + (b[0] - a[0]) * k;
            at[i * 3 + 1] = a[1] + (b[1] - a[1]) * k + q;
            at[i * 3 + 2] = a[2] + (b[2] - a[2]) * k;
            w[i] = i % 2 == 0 ? .11f : .05f;
            thin[i] = .03f;
            al[i] = .95f;
        }
        s.ribbons.add(new Stage.Ribbon(at, w, al, .5f, .95f, .72f, 1.8f));
        s.ribbons.add(new Stage.Ribbon(at, thin, al, 1, 1, 1, 2.4f));
        s.motes.add(new Stage.Mote("spark", b[0], b[1], b[2], .3f, 45, .6f, 1, .8f, 1, 2.4f));
        light(s, b, 0x8CF0C0, 1, 5);
    }

    // ---- the ward

    private static void ward(EntityPlayerSP p, final float much) {
        final double x = p.posX, y = p.posY, z = p.posZ;
        Fx.mark("circle", x, y, z, 6.8, 0, 0, 0x70C8F0, .8, 1.6, 5.5 * much);
        Fx.mote("ring").at(x, y + 1, z).size(1, 14).colour(0x9AE0FF).glow(1.8, .8).life(.3);
        add(new Live() {
            @Override
            boolean run(Stage s, float dt) {
                float all = 5.5f * much, up = Math.min(1, age / .22f), left = all - age;
                if (left <= 0) return false;
                double r = 3.4 * (1 - (1 - up) * (1 - up));
                // It frets before it goes.
                float k = left < 1 ? .6f + .4f * (float) Math.sin(age * 40) : 1;
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 6 + age * .25;
                    int n = 18;
                    double[] at = new double[n * 3];
                    float[] w = new float[n], al = new float[n];
                    for (int j = 0; j < n; j++) {
                        double e = Math.PI * j / (n - 1);
                        at[j * 3] = x + Math.cos(e) * Math.cos(a) * r;
                        at[j * 3 + 1] = y + Math.sin(e) * r;
                        at[j * 3 + 2] = z + Math.cos(e) * Math.sin(a) * r;
                        w[j] = .035f;
                        al[j] = .38f * k;
                    }
                    s.ribbons.add(new Stage.Ribbon(at, w, al, .5f, .82f, 1, 1.3f));
                }
                for (int i = 1; i < 4; i++) {
                    double e = i * Math.PI / 8;
                    int n = 33;
                    double[] at = new double[n * 3];
                    float[] w = new float[n], al = new float[n];
                    for (int j = 0; j < n; j++) {
                        double a = Math.PI * 2 * j / (n - 1);
                        at[j * 3] = x + Math.cos(e) * Math.cos(a) * r;
                        at[j * 3 + 1] = y + Math.sin(e) * r;
                        at[j * 3 + 2] = z + Math.cos(e) * Math.sin(a) * r;
                        w[j] = .035f;
                        al[j] = .38f * k;
                    }
                    s.ribbons.add(new Stage.Ribbon(at, w, al, .5f, .82f, 1, 1.3f));
                }
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6 - age * .5, e = .28 + .22 * (i % 3);
                    s.motes.add(new Stage.Mote("rune_" + (1 + i % 3), x + Math.cos(e) * Math.cos(a) * r, y + Math.sin(e) * r, z + Math.cos(e) * Math.sin(a) * r, .42f, 0, .6f, .88f, 1, .7f * k, 1.6f));
                }
                light(s, new double[]{x, y + 1.6, z}, 0x70C8F0, .7f * k, 7);
                return true;
            }
        });
    }

    /** What a ward of ours has just swallowed, or the end of it. eaten: how many. */
    static void warded(boolean end, double x, double y, double z, int eaten) {
        if (!end) {
            Noises.at("spell.ward.hit", x, y, z, 1, 1);
            Fx.mote("ring").at(x, y, z).size(.2, 5).colour(0xA0E4FF).glow(2, 1).life(.2);
            Fx.lamp(x, y, z, 0x80D0FF, 1.2, 5, .2);
            return;
        }
        float k = 1 + Math.min(8, eaten) * .12f;
        Fx.mote("glow").at(x, y, z).size(2 * k, 26).colour(0x90D8FF).glow(2.4, .9).life(.16);
        Fx.mote("ring").at(x, y, z).size(3, 26 * k).colour(0xC0ECFF).glow(2.2, 1).life(.3);
        Fx.mark("ring", x, y - .8, z, 4, 30 * k, 0, 0xA0E4FF, .8, 1.6, .4);
        Fx.lamp(x, y, z, 0x80D0FF, 3 * k, 12, .4);
        for (int i = 0; i < 40; i++) {
            double a = Fx.R.nextDouble() * 6.283, u = Fx.R.nextDouble() * 1.4, v = 7 + Fx.R.nextDouble() * 6;
            Fx.mote(i % 4 == 0 ? "rune_" + (1 + i % 3) : "shard").at(x + Math.cos(a) * 3 * Math.cos(u), y + Math.sin(u) * 3, z + Math.sin(a) * 3 * Math.cos(u)).going(Math.cos(a) * v * k, 1 + Math.sin(u) * 4, Math.sin(a) * v * k).size(.28, -.2).air(7, 1.5).colour(0xB0E8FF).glow(1.9, 1).turn(Fx.R.nextInt(360), Fx.spread(500)).life(.5 + Fx.R.nextDouble() * .3);
        }
        Noises.at("spell.ward.burst", x, y, z, 1.4f, 1);
        Feel.rattle(.5f);
        Feel.stop(.04f);
    }

    // ---- when two of them meet

    /**
     * Two spells have met on somebody. Each of the three is to be known by its shape and by how it moves, without its colours:
     * the blast is a spiked star that flies apart and turns black, the stop draws in, stands up and is still, the steam lies low and wide and rolls.
     */
    static void met(Mix m, double x, double y, double z, double g, Entity on) {
        double off = Minecraft.getMinecraft().thePlayer.getDistance(x, y, z);
        float near = (float) Math.max(.42, Math.min(1, off / 7)), felt = (float) Math.max(.2, 1 - off / 30);
        switch (m) {
            case BLAST: blast(x, y, z, g, near, felt); break;
            case STOP: still(x, y, z, g, on, off < 14); break;
            case STEAM: steam(x, y, z, g); break;
            default:
        }
    }

    private static void blast(double x, double y, double z, double g, float near, float felt) {
        double[] at = {x, y, z};
        Fx.lamp(x, y, z, 0xFFC890, 5.5, 15, .35);
        Fx.mote("star").at(x, y, z).size(3.4 * near, -12).turn(Fx.R.nextInt(45), 0).colour(0xFFFFFF).glow(3, 1).life(.08).fade(0);
        Fx.mote("blast_0").film(Fx.BLAST).at(x, y, z).turn(Fx.R.nextInt(4) * 90, 0).size(2.2 * near, 5 * near).glow(1, 1).life(.34).fade(.15);
        // Nine spikes, straight enough to make one star of it, and up as well as out.
        for (int i = 0; i < 9; i++) {
            double a = i * .698 + Fx.spread(.2), u = (i % 3) * .5 - .15, r = 3 + Fx.R.nextDouble() * 1.4;
            Fx.arc(at, new double[]{x + Math.cos(a) * r * Math.cos(u), Math.max(g + .1, y + Math.sin(u) * r), z + Math.sin(a) * r * Math.cos(u)}, .36, .45, 0xB49CFF, 3, .17);
        }
        // And black behind it.
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, k = 3 + Fx.R.nextDouble() * 3;
            Fx.mote("smoke_" + i % 3).at(x, y + Fx.spread(.5), z).going(Math.cos(a) * k, Fx.spread(1.5) + 1, Math.sin(a) * k).size(1.1 * near, 1.1).air(-.3, 4).turn(Fx.R.nextInt(4) * 90, Fx.spread(30)).colour(i % 3 == 0 ? 0x3A2E3C : 0x18141C).glow(0, .85).life(.8 + Fx.R.nextDouble() * .6).later(.05 + Fx.R.nextDouble() * .05);
        }
        for (int i = 0; i < 26; i++) Fx.mote("ember").at(x, y, z).going(Fx.spread(15), 2 + Fx.R.nextDouble() * 8, Fx.spread(15)).size(.1, -.05).air(15, .7).colour(i % 2 == 0 ? 0xFFA030 : 0xE0D0FF).glow(2.4, 1).life(.5 + Fx.R.nextDouble() * .8).bounce();
        Fx.mark("scorch", x, g, z, 4, 0, Fx.R.nextInt(4) * 90, 0x100A0C, .9, 1, 14);
        Fx.mark("crack", x, g, z, 3.4, 0, Fx.R.nextInt(4) * 90, 0x140E0A, .85, .8, 14);
        Fx.crumbs(x, g, z, 22, 7, 5);
        Fx.dust(x, g, z, 1.6, 8);
        Noises.at("erupt", x, y, z, 1.4f, .8f);
        Noises.at("spell.starfall.hit", x, y, z, 1.1f, 1);
        Noises.at("arc", x, y, z, 1, .75f);
        Feel.stop(.09f);
        Feel.rattle(.75f * felt);
        Feel.punch = Math.max(Feel.punch, .5f * felt);
        Feel.flash(1, .88f, .75f, .16f * felt, .08f);
    }

    /** Whether it is held just now. The server says so a moment after it has said that the two have met; some it cannot hold at all. */
    private static boolean iced(Entity on) {
        Seen held = on instanceof EntityFoe ? Cast.seen((EntityFoe) on) : null;
        return held != null && held.iced();
    }

    private static void still(final double x, double y, final double z, final double g, final Entity on, final boolean close) {
        final double w = on == null ? .5 : on.width * .62, h = on == null ? 1.6 : on.height;
        // Everything comes in to it, and then nothing moves any more.
        Fx.mark("ring", x, g, z, 3.6 + w, -12, 0, 0xE0F0FF, .9, 1.4, .28);
        Fx.mark("splat", x, g, z, 2.4 + 2 * w, 0, Fx.R.nextInt(4) * 90, 0xE8F8FF, .9, .8, 7);
        for (int i = 0; i < 20; i++) {
            double a = i * 2.4, r = 1.8 + w, u = h * Fx.R.nextDouble();
            Fx.mote("shard").at(x + Math.cos(a) * r, g + u, z + Math.sin(a) * r).going(-Math.cos(a) * r * 7, 0, -Math.sin(a) * r * 7).size(.26, -.6).colour(0xE8F8FF).glow(1.5, 1).turn(Fx.R.nextInt(360), 0).life(.14);
        }
        Noises.at("charged", x, y, z, .9f, .6f);
        add(new Live() {
            float waited;

            @Override
            boolean run(Stage s, float dt) {
                if (iced(on)) {
                    shut(x, z, g, w, h, on, close);
                    return false;
                }
                if ((waited += Feel.real) < .2f) return true;
                // Too great, or too firm on its feet: nothing closes, and what would have been ice flies off it.
                drops(x, z, g, w, h, 3);
                return false;
            }
        });
    }

    /** What was to be ice round somebody, or was: it falls. */
    private static void drops(double x, double z, double g, double w, double h, double out) {
        for (int i = 0; i < 18; i++) {
            double a = i * 2.4;
            Fx.chip(i % 2 == 0 ? 0xE8F8FF : 0x9CD0F4, .07 + Fx.R.nextDouble() * .12).at(x + Math.cos(a) * w, g + .2 + h * .8 * Fx.R.nextDouble(), z + Math.sin(a) * w).going(Math.cos(a) * out, .6, Math.sin(a) * out).glow(.4, 1);
        }
        Noises.at("arm.floe.hit", x, g + 1, z, .8f, 1.1f);
    }

    /** The ice shuts round one who is held, and stands exactly as long as he is. */
    private static void shut(final double x, final double z, final double g, final double w, final double h, final Entity on, boolean close) {
        final List<Fx.Bit> crust = new ArrayList<Fx.Bit>();
        for (int i = 0; i < 44; i++) {
            double a = i * 2.4, k = i / 44.0, big = (.34 - .2 * k) * Math.max(1, w);
            Fx.Bit b = Fx.chip(i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xBFE4FF : 0x8FC4F4, big * (.75 + .5 * Fx.R.nextDouble())).at(x + Math.cos(a) * w * (1.15 - .25 * k), g + big * .4 + h * .95 * k * k, z + Math.sin(a) * w * (1.15 - .25 * k)).life(Mix.STILL / 20.0 + .5);
            b.lies = true;
            b.glow = .5f;
            b.fade = .04f;
            crust.add(b);
        }
        // The lightning has frozen where it stood: crooked lines from the ground to over the head, and they do not stir.
        final int n = 7;
        final double[][] lines = new double[4][n * 3];
        for (int i = 0; i < lines.length; i++) for (int j = 0; j < n; j++) {
            double a = i * 1.571 + .5 + (j % 2 == 0 ? .22 : -.22) + Fx.spread(.1), r = (w + .34) * (1 - .25 * j / (n - 1));
            lines[i][j * 3] = x + Math.cos(a) * r;
            lines[i][j * 3 + 1] = g + .05 + (h + .5) * j / (n - 1);
            lines[i][j * 3 + 2] = z + Math.sin(a) * r;
        }
        Noises.at("arm.floe.freeze", x, g + h * .6, z, 1.3f, .8f);
        if (close) Feel.stop(.12f);
        add(new Live() {
            @Override
            boolean run(Stage s, float dt) {
                if (iced(on)) {
                    float[] wide = new float[n], thin = new float[n], al = new float[n];
                    for (int j = 0; j < n; j++) {
                        wide[j] = .1f * (1 - .8f * j / (n - 1));
                        thin[j] = wide[j] * .4f;
                        al[j] = 1;
                    }
                    for (double[] l : lines) {
                        s.ribbons.add(new Stage.Ribbon(l, wide, al, .62f, .74f, 1, 1.9f));
                        s.ribbons.add(new Stage.Ribbon(l, thin, al, 1, 1, 1, 2.6f));
                    }
                    light(s, new double[]{x, g + h * .6, z}, 0xB0D0FF, 1.5f, 7);
                    return true;
                }
                // It lets go, and what was round him drops.
                for (Fx.Bit b : crust) b.life = b.age;
                drops(x, z, g, w, h, 1.2);
                return false;
            }
        });
    }

    private static void steam(final double x, final double y, final double z, final double g) {
        final double reach = Mix.STEAM.reach, lasts = Mix.HIDDEN / 20.0;
        // No light, no star, no ring. It hides us for just as long as it is to be seen.
        for (int i = 0; i < 24; i++) {
            double a = i * 2.4, k = 3 + Fx.R.nextDouble() * 6;
            puff(x + Math.cos(a) * .4, g + .3 + Fx.R.nextDouble() * 1.1, z + Math.sin(a) * .4, Math.cos(a) * k, Math.sin(a) * k, 1.1 + Fx.R.nextDouble() * .7);
        }
        for (int i = 0; i < 12; i++) Fx.mote("drop").at(x, y, z).going(Fx.spread(5), 1.5 + Fx.R.nextDouble() * 4, Fx.spread(5)).size(.14, 0).air(16, .6).colour(0xC8E0EC).glow(.3, .9).life(.6);
        Noises.at("snuff", x, y, z, 1.5f, .7f);
        Noises.at("splash", x, y, z, .7f, 1.6f);
        Feel.rattle(.15f);
        add(new Live() {
            @Override
            boolean run(Stage s, float dt) {
                float k = (float) Math.max(.25, 1 - age / lasts);
                if (age < lasts - .9) for (float n = dt * 15 * k; n > Fx.R.nextFloat(); n--) {
                    double a = Fx.R.nextDouble() * 6.283, r = reach * .8 * Math.sqrt(Fx.R.nextDouble()), px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r, q = Fx.ground(px, g + 1, pz, 3);
                    if (!Double.isNaN(q)) puff(px, q + .3 + Fx.R.nextDouble() * .8, pz, Math.cos(a) * .5, Math.sin(a) * .5, 1.1 + Fx.R.nextDouble() * .5);
                }
                return age < lasts;
            }
        });
    }

    private static void puff(double x, double y, double z, double vx, double vz, double life) {
        Fx.mote("smoke_" + Fx.R.nextInt(3)).at(x, y, z).going(vx, .25 + Fx.R.nextDouble() * .35, vz).size(1, .9).air(0, 2.6).turn(Fx.R.nextInt(4) * 90, Fx.spread(14)).colour(Fx.R.nextBoolean() ? 0xEEF1F3 : 0xC2CBD2).glow(.2, .62).life(life).fade(.6);
    }

    // ---- stars

    private static void starfall(Stage s, EntityPlayerSP p, final float much) {
        double[] to = new double[3];
        EntityFoe e = Flights.aim(30, .5, to);
        if (e == null) e = Fight.I.ahead(p, 24, .95);
        double x = to[0], y = to[1], z = to[2];
        if (e != null) {
            x = e.posX;
            y = e.posY;
            z = e.posZ;
        }
        double g = Fx.ground(x, y + .6, z, 24);
        if (Double.isNaN(g)) g = y;
        final double fx = x, fy = g, fz = z;
        Fx.mark("circle", fx, fy, fz, 8.4, 0, 0, 0xFFD880, .9, 2, 1.75);
        final double[][] stars = new double[6][];
        for (int i = 0; i < 6; i++) {
            double a = i * 2.4 + Fx.R.nextDouble(), r = i == 5 ? 0 : 2 + Fx.R.nextDouble() * 2.2;
            stars[i] = new double[]{fx + Math.cos(a) * r, 0, fz + Math.sin(a) * r, i == 5 ? 1.55 : .75 + i * .13, 0};
            double q = Fx.ground(stars[i][0], fy + 1.5, stars[i][2], 8);
            stars[i][1] = Double.isNaN(q) ? fy : q;
        }
        add(new Live() {
            @Override
            boolean run(Stage s, float dt) {
                boolean any = false;
                for (int i = 0; i < 6; i++) {
                    double[] o = stars[i];
                    if (o[4] > 0) continue;
                    any = true;
                    boolean big = i == 5;
                    double left = o[3] - age, falls = big ? .5 : .36;
                    if (left > falls) continue;
                    if (left <= 0) {
                        o[4] = 1;
                        land(o, big);
                        continue;
                    }
                    double k = left / falls, hx = -9 * k, hy = 26 * k, hz = -5 * k;
                    float w = big ? 1.5f * much : .5f;
                    double[] at = {o[0] + hx, o[1] + hy, o[2] + hz}, line = new double[12];
                    for (int j = 0; j < 4; j++) {
                        double b = (1 - j / 3.0) * .28;
                        line[j * 3] = at[0] - 9 * b;
                        line[j * 3 + 1] = at[1] + 26 * b;
                        line[j * 3 + 2] = at[2] - 5 * b;
                    }
                    s.ribbons.add(new Stage.Ribbon(line, new float[]{0, w * .4f, w * .8f, w}, new float[]{0, .5f, .9f, 1}, 1, .78f, .35f, 2.4f));
                    s.ribbons.add(new Stage.Ribbon(line, new float[]{0, w * .1f, w * .3f, w * .45f}, new float[]{0, .5f, 1, 1}, 1, 1, .9f, 3));
                    s.motes.add(new Stage.Mote("glow", at[0], at[1], at[2], w * 2.6f, 0, 1, .8f, .4f, .9f, 2.4f));
                    s.motes.add(new Stage.Mote("star", at[0], at[1], at[2], w * 1.8f, age * 400, 1, 1, .9f, 1, 3));
                    light(s, at, 0xFFD880, big ? 4 : 1.8f, big ? 18 : 10);
                    for (float n = dt * (big ? 110 : 30); n > Fx.R.nextFloat(); n--) Fx.mote("ember").at(at[0], at[1], at[2]).going(Fx.spread(3), Fx.spread(3), Fx.spread(3)).size(.16, -.15).colour(0xFFD070).glow(2.4, 1).life(.5);
                }
                return any;
            }

            private void land(double[] o, boolean big) {
                double x = o[0], g = o[1], z = o[2], r = big ? 4 * Math.sqrt(much) : 1.9;
                Noises.at("spell.starfall.hit", x, g, z, big ? 1.6f : 1, big ? .8f : 1.1f + Fx.R.nextFloat() * .15f);
                Fx.lamp(x, g + 1, z, 0xFFD890, big ? 5 : 2.2, big ? 20 : 9, big ? .7 : .3);
                Fx.mote("glow").at(x, g + .5, z).size(big ? 3 : 1, big ? 34 : 12).colour(0xFFE0A0).glow(3, 1).life(big ? .16 : .1);
                Fx.mark("ring", x, g, z, 1, big ? 46 : 16, 0, 0xFFE0A0, .9, 2, big ? .5 : .25);
                Fx.mark("scorch", x, g, z, big ? 6.5 : 2, 0, Fx.R.nextInt(4) * 90, 0x140C08, .9, 1.4, 16);
                Fx.mark("crack", x, g, z, big ? 6 : 1.8, 0, Fx.R.nextInt(4) * 90, 0x140E0A, .85, big ? 1.4 : 0, 16);
                Fx.crumbs(x, g, z, big ? 70 : 12, big ? 11 : 5, big ? 7 : 2.5);
                Fx.dust(x, g, z, big ? 2.6 : 1, big ? 8 : 2.6);
                for (int i = 0; i < (big ? 70 : 16); i++) {
                    double a = Fx.R.nextDouble() * 6.283, v = Fx.R.nextDouble() * (big ? 11 : 5);
                    Fx.mote(i % 2 == 0 ? "flame" : "ember").at(x, g + .3, z).going(Math.cos(a) * v, 2 + Fx.R.nextDouble() * (big ? 9 : 4), Math.sin(a) * v).size(i % 2 == 0 ? (big ? .8 : .4) : .14, i % 2 == 0 ? -.8 : -.05).air(i % 2 == 0 ? 0 : 14, 2).colour(i % 3 == 0 ? 0xFFF0B0 : 0xFF9A38).glow(2.6, 1).life(.4 + Fx.R.nextDouble() * (big ? .8 : .3));
                }
                double away = Minecraft.getMinecraft().thePlayer.getDistance(x, g, z);
                Feel.rattle((float) ((big ? 1 : .35) * Math.max(.25, 1 - away / 30)));
                if (big) {
                    Feel.stop(.09f);
                    Feel.flash(1, .92f, .7f, .55f, .3f);
                    Feel.punch = .6f;
                }
                for (EntityFoe e : around(x, g + .6, z, r)) {
                    double dx = e.posX - x, dz = e.posZ - z, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                    touch(Spell.STARFALL, e, new double[]{e.posX, e.posY + e.height * .5, e.posZ}, "chest", dx / l, .5, dz / l, big ? much * (float) Math.max(.5, 1 - l / r * .5) : .16f, big ? 1 : .5f);
                    Fx.hit(e.posX, e.posY + e.height * .5, e.posZ, dx / l, .5, dz / l, e.kind.made, big ? 1.2f : .5f, false);
                }
            }
        });
    }

    // ---- somebody just like us

    private static final class Self {
        Role role;
        Stage.Actor actor;
        final Motion motion = new Motion();
        float blow = 1.2f;
        int seen;
    }

    private static final Map<Integer, Self> SELVES = new HashMap<Integer, Self>();

    static void set(Stage s) {
        for (Entity o : Minecraft.getMinecraft().theWorld.loadedEntityList) if (o instanceof Second && !o.isDead) stand(s, (Second) o);
        for (Iterator<Self> i = SELVES.values().iterator(); i.hasNext(); ) if (i.next().seen++ > 2) i.remove();
    }

    private static void stand(Stage s, Second o) {
        Self b = SELVES.get(o.getEntityId());
        if (b == null) {
            SELVES.put(o.getEntityId(), b = new Self());
            b.role = Hero.of(Mine.KIT.armour, Fight.I.weapon().family.name().toLowerCase(java.util.Locale.ROOT), Fight.I.weapon().id);
            b.actor = new Stage.Actor(new Pose(b.role.model()));
        }
        b.seen = 0;
        float k = Feel.partial;
        double x = o.lastTickPosX + (o.posX - o.lastTickPosX) * k, y = o.lastTickPosY + (o.posY - o.lastTickPosY) * k, z = o.lastTickPosZ + (o.posZ - o.lastTickPosZ) * k;
        Motion m = b.motion;
        m.time += Feel.dt;
        m.alert = 1;
        m.moodIn = 0;
        // It goes through the motions, which is all it knows.
        if ((b.blow -= Feel.dt) <= 0) {
            String n = Fight.I.weapon().family.name().toLowerCase(java.util.Locale.ROOT) + "." + (1 + Fx.R.nextInt(2));
            for (com.hoard.engine.cast.Act a : b.role.acts()) if (a.name.equals(n)) m.act = a;
            m.actTime = 0;
            b.blow = 1.5f;
        }
        if (m.act != null && (m.actTime += Feel.dt) > 1.1f) m.act = null;
        m.struck = o.hurtTime / 6f;
        b.role.pose(b.actor.pose, m);
        b.actor.at(x, y, z, o.rotationYaw);
        b.actor.gone = .16f + .05f * (float) Math.sin(m.time * 9);
        b.actor.flashRed = .55f;
        b.actor.flashGreen = .82f;
        b.actor.flashBlue = 1;
        // Brighter and brighter before the end.
        float late = Math.max(0, o.ticksExisted - 95) / 35f;
        b.actor.flash = .28f + late * (.35f + .25f * (float) Math.sin(m.time * (14 + 20 * late)));
        s.actors.add(b.actor);
        light(s, new double[]{x, y + 1.1, z}, 0xB8E0FF, .7f + late, 5);
        if (Fx.R.nextFloat() < Feel.dt * 14) Fx.mote("spark").at(x + Fx.spread(.4), y + Fx.R.nextDouble() * 1.7, z + Fx.spread(.4)).going(0, .7, 0).size(.1, -.1).colour(0xB8E0FF).glow(1.7, .9).life(.7);
    }
}
