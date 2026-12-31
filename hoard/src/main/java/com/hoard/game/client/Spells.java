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
    private static final boolean[] WAS = new boolean[3];
    private static int wanted = -1;
    private static float wait;
    private static boolean twice;
    private static final Deque<Spell> LATELY = new ArrayDeque<Spell>();

    /** One spell, out there. */
    private abstract static class Live {
        float age, much;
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
            boolean down = Keys.down(Keys.SPELLS[i]) && !Reckon.on() && Fight.I.dying < 0;
            if (down && !WAS[i] && Mine.KIT.ready(i) != null) {
                wanted = i;
                wait = .35f;
            }
            WAS[i] = down;
        }
        if (wanted >= 0) {
            Fight f = Fight.I;
            boolean free = spell == null && after > .12f && f.dodge < 0 && f.swap < 0 && f.drink < 0 && f.winded <= 0 && (f.move == null || f.t >= f.move.spent);
            if (free && Mine.canCast(wanted)) begin(wanted);
            else if ((wait -= Feel.real) <= 0) {
                if (spell == null) {
                    // Something in the hand, but nothing comes.
                    Noises.near("ui.deny", .7f, 1);
                    double[] h = palm(s);
                    for (int i = 0; i < 6; i++) Fx.mote("smoke_" + i % 3).at(h[0], h[1], h[2]).going(Fx.spread(.6), .6, Fx.spread(.6)).size(.1, .3).colour(0x8890A0).glow(.2, .5).life(.4);
                }
                wanted = -1;
            }
        }
        if (spell != null) wind(s, p, dt);
        for (Iterator<Live> i = LIVE.iterator(); i.hasNext(); ) {
            Live l = i.next();
            l.age += dt;
            if (!l.run(s, dt)) i.remove();
        }
        LIVE.addAll(NEW);
        NEW.clear();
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
        Noises.near("focus.full", .35f, .7f + spell.ordinal() * .06f);
    }

    private static void wind(Stage s, EntityPlayerSP p, float dt) {
        t += dt;
        int c = colour(spell);
        double[] h = palm(s);
        float k = Math.min(1, t / spell.windup);
        light(s, h, c, (.5f + k) * grown, 5);
        s.motes.add(new Stage.Mote("glow", h[0], h[1], h[2], .22f * k * grown, 0, red(c), green(c), blue(c), .8f, 1.6f));
        s.motes.add(new Stage.Mote("circle", h[0], h[1], h[2], .42f * k * grown, Feel.now() * 260, red(c), green(c), blue(c), .85f * k, 1.8f));
        // It is drawn in from all round.
        if (Fx.R.nextFloat() < dt * 90) {
            double a = Fx.R.nextDouble() * 6.283, r = .3 + Fx.R.nextDouble() * .25, u = Fx.spread(.3);
            Fx.mote("spark").at(h[0] + Math.cos(a) * r, h[1] + u, h[2] + Math.sin(a) * r).going(-Math.cos(a) * r * 6 + p.motionX * 20, -u * 6, -Math.sin(a) * r * 6 + p.motionZ * 20).size(.05, -.1).colour(c).glow(2, 1).life(.16);
        }
        if (t < spell.windup) return;
        boolean held = Fight.I.knows(Skill.HELD) && Keys.down(Keys.SPELLS[slot]);
        if (held) {
            float most = Mine.free > 0 || third(spell) ? 2 : Math.min(2, Mine.focus / spell.cost), was = grown;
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

    private static void release(Stage s, EntityPlayerSP p, double[] h) {
        Spell it = spell;
        last = it;
        spell = null;
        after = 0;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("spell", it.id);
        tag.setFloat("much", grown);
        Wire.toServer("cast", tag);
        boolean free = Mine.free > 0 || third(it);
        twice = !free && Mine.focus > 99 && Fight.I.knows(Skill.OVERFLOW);
        if (free && LATELY.size() == 2) LATELY.clear();
        else {
            LATELY.addLast(it);
            if (LATELY.size() > 2) LATELY.removeFirst();
            if (!free) Mine.focus = Math.max(0, Mine.focus - it.cost * grown);
        }
        Mine.free = 0;
        Mine.REST[it.ordinal()] = it.rest;
        Hands.I.fresh();
        Flights.flare(h[0], h[1], h[2], colour(it), 1 + grown * .3f);
        Noises.near("spell." + it.id, 1, 1.04f - .07f * grown);
        go(s, p, it, grown);
        if (twice) {
            final float much = grown;
            add(new Live() {
                @Override
                boolean run(Stage s, float dt) {
                    if (age < .3f) return true;
                    double[] h = palm(s);
                    Flights.flare(h[0], h[1], h[2], colour(it), 1.2f);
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
            case UPTHRUST: put(h, side, .34, -.50, -.62, -6, 20, 70); break;
            case HOOK: put(h, side, .56, -.20, -.48, 30, 66, 20); break;
            case WARD: put(h, side, .20, -.20, -.62, -10, 88, 90); break;
            case STARFALL: put(h, side, .26, .12, -.60, 0, 96, 60); break;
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
                rime(s, p, much);
                break;
            case CHAIN:
                Feel.kick(0, -1.2f, 0);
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
        add(new Live() {
            int left = much > 1.6f ? 3 : 1;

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
                for (EntityFoe e : Fight.I.foes(Minecraft.getMinecraft().thePlayer, 70)) {
                    if (had.contains(e.getEntityId())) continue;
                    EntityFoe.Touch q = Fight.touch(e, a, b, .25 * much);
                    if (q == null) continue;
                    had.add(e.getEntityId());
                    double[] h = {q.x, q.y, q.z};
                    touch(Spell.LANCE, e, h, q.part, wx, wy, wz, much, 1);
                    Fx.hit(q.x, q.y, q.z, wx, wy, wz, e.kind.made, 1, q.part.toLowerCase(java.util.Locale.ROOT).contains("head"));
                    burst(h, wx, wy, wz, .7f * much);
                    Fx.arc(from, h, .14 * much, 0, 0xFF7A24, 1.6, .2);
                    Feel.stop(.05f);
                    Feel.rattle(.3f);
                    if (--left <= 0) return false;
                }
                System.arraycopy(b, 0, at, 0, 3);
                if (wall != null) {
                    burst(at, -wx * .3, .4, -wz * .3, much);
                    Fx.arc(from, at.clone(), .14 * much, 0, 0xFF7A24, 1.6, .2);
                    Fx.splinter(wall, 10, false);
                    Fx.mark("scorch", at[0], at[1], at[2], 1.7 * much, 0, Fx.R.nextInt(4) * 90, 0x140C08, .85, .8, 12);
                    if (tinder(at)) fire(at[0], at[1], at[2], 2.2f * much);
                    return false;
                }
                double long_ = Math.min(3.4 * much, age * 44);
                double[] line = new double[15];
                float[] w = new float[5], al = {0, .5f, .85f, 1, 1}, thin = new float[5];
                for (int i = 0; i < 5; i++) {
                    double k = (1 - i / 4.0) * long_;
                    line[i * 3] = at[0] - wx * k;
                    line[i * 3 + 1] = at[1] - wy * k;
                    line[i * 3 + 2] = at[2] - wz * k;
                    w[i] = (i == 4 ? .05f : .16f + .05f * i) * much;
                    thin[i] = w[i] * .4f;
                }
                s.ribbons.add(new Stage.Ribbon(line, w, al, 1, .5f, .16f, 2.4f));
                s.ribbons.add(new Stage.Ribbon(line, thin, al, 1, .95f, .75f, 3));
                s.motes.add(new Stage.Mote("glow", at[0], at[1], at[2], .9f * much, 0, 1, .6f, .25f, .8f, 2));
                light(s, at, 0xFF9A38, 2.4f * much, 11);
                for (double k = 0; k < far; k += .35) {
                    Fx.mote("flame").at(a[0] + wx * k + Fx.spread(.12), a[1] + wy * k + Fx.spread(.12), a[2] + wz * k + Fx.spread(.12)).going(Fx.spread(.7), .4 + Fx.R.nextDouble() * .8, Fx.spread(.7)).size(.22 * much, -.6).colour(Fx.R.nextInt(3) == 0 ? 0xFFE080 : 0xFF7A24).glow(2.2, 1).life(.2 + Fx.R.nextDouble() * .2);
                    if (Fx.R.nextInt(3) == 0) Fx.mote("ember").at(a[0] + wx * k, a[1] + wy * k, a[2] + wz * k).going(Fx.spread(1.2), Fx.spread(1), Fx.spread(1.2)).size(.08, -.05).air(3, .6).colour(0xFFB040).glow(2, 1).life(.5 + Fx.R.nextDouble() * .4);
                }
                return age < 1.3f;
            }
        });
    }

    private static void burst(double[] at, double wx, double wy, double wz, float much) {
        Fx.lamp(at[0], at[1], at[2], 0xFF9A40, 3 * much, 10, .35);
        Fx.mote("glow").at(at[0], at[1], at[2]).size(1.2 * much, 9).colour(0xFFB050).glow(2.6, 1).life(.11);
        Fx.mote("ring").at(at[0], at[1], at[2]).size(.3, 9 * much).colour(0xFFC060).glow(2, .8).life(.18);
        for (int i = 0; i < 26 * much; i++) Fx.mote(i % 3 == 0 ? "ember" : "flame").at(at[0], at[1], at[2]).going(wx * 4 + Fx.spread(5), wy * 4 + 1 + Fx.spread(4), wz * 4 + Fx.spread(5)).size(i % 3 == 0 ? .1 : .42, i % 3 == 0 ? -.05 : -.8).air(i % 3 == 0 ? 12 : -2, 3).colour(i % 4 == 0 ? 0xFFE890 : 0xFF7A24).glow(2.4, 1).life(.25 + Fx.R.nextDouble() * .4);
        for (int i = 0; i < 6 * much; i++) Fx.mote("smoke_" + i % 3).at(at[0], at[1], at[2]).going(Fx.spread(1.6), 1 + Fx.R.nextDouble() * 1.5, Fx.spread(1.6)).size(.4, .9).air(-.4, 2).colour(0x40343A).glow(0, .55).life(.8).fade(.8);
        Noises.at("spell.lance.hit", at[0], at[1], at[2], 1, 1);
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
                for (int i = 0; i < 12; i++) {
                    double side = Fx.spread(.62), up = Fx.spread(.34), k = 13 + Fx.R.nextDouble() * 7;
                    double vx = (lx + rx * side) * k, vy = (ly + up) * k, vz = (lz + rz * side) * k;
                    if (age < .2f) {
                        if (i % 2 == 0) Fx.mote("smoke_" + i % 3).at(x + lx * .7, y + ly * .7, z + lz * .7).going(vx, vy, vz).size(.25, 2.6).air(.6, 3.2).colour(0xD8F0FF).glow(.55, .42).turn(Fx.R.nextInt(4) * 90, Fx.spread(60)).life(.55).fade(.8);
                        else Fx.mote("flake").at(x + lx * .7, y + ly * .7, z + lz * .7).going(vx * 1.1, vy, vz * 1.1).size(.16 + Fx.R.nextDouble() * .14, 0).air(2, 2).colour(0xE8FAFF).glow(1.5, 1).turn(Fx.R.nextInt(360), Fx.spread(500)).life(.5 + Fx.R.nextDouble() * .4);
                    }
                }
                if (age < .25f) light(s, new double[]{x + lx * at * .6, y, z + lz * at * .6}, 0x9ADCFF, 1.5f, 8);
                while (marked < Math.min(at, reach)) {
                    double w = marked * .42;
                    for (double o = -w; o <= w + .01; o += Math.max(.9, w)) {
                        double mx = x + lx / flat * marked + rx * o + Fx.spread(.3), mz = z + lz / flat * marked + rz * o + Fx.spread(.3), g = Fx.ground(mx, y, mz, 5);
                        if (Double.isNaN(g)) continue;
                        Fx.mark("splat", mx, g, mz, 1.5 + marked * .16, 0, Fx.R.nextInt(4) * 90, 0xDCF2FF, .7, .5, 7);
                        if (Fx.R.nextInt(2) == 0) {
                            Fx.Bit c = Fx.chip(0xC8ECFF, .1 + Fx.R.nextDouble() * .1).at(mx, g + .05, mz).air(0, 9).life(5);
                            c.lies = true;
                            c.glow = .3f;
                        }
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
                    Fx.mote("star").at(h[0], h[1], h[2]).size(.9, -3).colour(0xE8FAFF).glow(2.4, 1).life(.1).fade(0);
                    for (int i = 0; i < 12; i++) {
                        Fx.Bit c = Fx.chip(i % 2 == 0 ? 0xFFFFFF : 0xA8E0FF, .08).at(h[0] + Fx.spread(e.width / 2), h[1] + Fx.spread(e.height * .35), h[2] + Fx.spread(e.width / 2)).going(Fx.spread(2), Fx.R.nextDouble() * 2, Fx.spread(2));
                        c.glow = .4f;
                    }
                }
                return at < reach || age < .25f;
            }
        });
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
            for (int i = 0; i < 12; i++) Fx.mote("ember").at(to[0], to[1], to[2]).going(Fx.spread(5), Fx.R.nextDouble() * 4, Fx.spread(5)).size(.1, -.1).air(12, 1).colour(0xD8D0FF).glow(2.6, 1).life(.3);
            return;
        }
        final EntityFoe first = e;
        final int most = Math.round(5 * much);
        add(new Live() {
            EntityFoe now = first;
            double[] was = from;
            final List<EntityFoe> all = new ArrayList<EntityFoe>();
            float next;

            @Override
            boolean run(Stage s, float dt) {
                if (age < next) return true;
                next += .07f;
                double[] at = {now.posX, now.posY + now.height * .6, now.posZ};
                double dx = at[0] - was[0], dz = at[2] - was[2], l = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
                Fx.arc(was, at, .24, .9, 0xA898FF, 2.8, .36);
                Fx.arc(was, at, .10, 1.4, 0xA898FF, 2.4, .22);
                Fx.lamp(at[0], at[1], at[2], 0xB0A0FF, 2.4, 8, .3);
                Fx.mote("star").at(at[0], at[1], at[2]).size(1.2, -4).colour(0xF0ECFF).glow(3, 1).life(.1).fade(0);
                for (int i = 0; i < 12; i++) Fx.mote("ember").at(at[0], at[1], at[2]).going(Fx.spread(7), Fx.spread(5) + 2, Fx.spread(7)).size(.1, -.1).air(12, 1).colour(0xD8D0FF).glow(2.6, 1).life(.35);
                if (!all.isEmpty()) Noises.at("arc", at[0], at[1], at[2], .7f, 1.1f + all.size() * .06f);
                touch(Spell.CHAIN, now, at, "chest", dx / l, 0, dz / l, much * (1 - .06f * all.size()), .7f);
                Feel.rattle(.16f);
                all.add(now);
                boolean wet = now.isInWater();
                if (wet) for (int i = 0; i < 5; i++) Fx.arc(new double[]{at[0], now.posY + .4, at[2]}, new double[]{at[0] + Fx.spread(5), now.posY + .4, at[2] + Fx.spread(5)}, .08, .5, 0xC0B8FF, 2.4, .3);
                was = at;
                now = Flights.next(now, all, wet ? 14 : 7);
                return now != null && all.size() < (wet ? 12 : most);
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
            int n = Math.floorMod((x / 3 * 7 ^ y / 4 * 13 ^ z / 3 * 5) + (x * 31 + y * 17 + z * 11) % 5 / 4, 4);
            return f == Paint.UP ? 0xFF9E978F - (Math.floorMod(x * 5 + z * 3, 4) * 0x040404) : y < -20 ? 0xFF5C4A34 : c[n];
        };
        Model.Bone r = m.root("all", 0, 0, 0);
        // Its top is at 0, as wide as two blocks, and it is ragged at the edges.
        r.box(-15, -48, -15, 30, 47, 30, rock).box(-14, -2, -12, 24, 2, 26, rock).box(-8, -30, -17, 14, 26, 3, rock).box(14, -40, -9, 3, 30, 16, rock).box(-17, -36, -3, 3, 22, 13, rock).box(-3, -44, 14, 15, 34, 3, rock);
        return column = m.done();
    }

    private static void upthrust(Stage s, final EntityPlayerSP p, final float much) {
        double[] to = new double[3];
        EntityFoe e = Flights.aim(16, .5, to);
        if (e == null && s.pitch < 55) e = Fight.I.ahead(p, 14, .94);
        double x = to[0], y = to[1], z = to[2];
        if (e != null) {
            x = e.posX + e.motionX * 3;
            y = e.posY;
            z = e.posZ + e.motionZ * 3;
        }
        final boolean self = e == null && (s.pitch > 52 || Math.abs(x - p.posX) + Math.abs(z - p.posZ) < 1.8);
        if (self) {
            x = p.posX;
            y = p.posY;
            z = p.posZ;
        }
        final double g = Fx.ground(x, y + .6, z, 6);
        if (Double.isNaN(g)) return;
        // Just where the server puts it.
        final double cx = Math.floor(x - .5) + 1, cz = Math.floor(z - .5) + 1;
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
                    }
                }
                if (age < .14f) for (EntityFoe e : around(cx, g + .5, cz, 1.3 * Math.sqrt(much))) {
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

    static float wardLeft;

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
                    for (int j = 0; j < (big ? 4 : 1); j++) Fx.mote("ember").at(at[0], at[1], at[2]).going(Fx.spread(3), Fx.spread(3), Fx.spread(3)).size(.16, -.15).colour(0xFFD070).glow(2.4, 1).life(.5);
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
