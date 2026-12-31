package com.hoard.game.client;

import com.hoard.engine.gl.Stage;
import com.hoard.game.foe.EntityFoe;
import com.hoard.game.net.Wire;
import com.hoard.rpg.Family;
import com.hoard.rpg.Moves;
import com.hoard.rpg.Skill;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Locale;

/** The end of somebody who has nothing left to stand on. It takes a little over a second, nothing can touch us in it, and our feet stay on the ground they were on. */
final class Reckon {
    /** Seconds: something takes hold of them, and something ends it. */
    private static final float HOLD = .27f, ENDS = .64f, OVER = 1.02f;
    private static EntityFoe on;
    private static float t;
    private static boolean held, ended;
    private static int turns;

    private Reckon() {
    }

    static boolean on() {
        return on != null;
    }

    static void clear() {
        on = null;
        Feel.barsTo = 0;
    }

    /** Whether there is somebody in front of us who can be ended. */
    static boolean ready(EntityPlayerSP p) {
        return who(p) != null;
    }

    private static EntityFoe who(EntityPlayerSP p) {
        EntityFoe best = null;
        double most = .55;
        net.minecraft.util.Vec3 look = p.getLook(1);
        for (EntityFoe e : Fight.I.foes(p, 5)) {
            if (!e.isBroken() || !e.kind.grand()) continue;
            double dx = e.posX - p.posX, dz = e.posZ - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), flat = Math.max(.1, Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord));
            double reach = Fight.I.weapon().family.melee() ? 3.6 : 4.4;
            if (l - e.width / 2 > reach || Math.abs(e.posY - p.posY) > 2 + e.height * .3) continue;
            double k = (dx * look.xCoord + dz * look.zCoord) / l / flat;
            if (k <= most || !Fight.I.clear(new net.minecraft.util.Vec3(p.posX, p.posY + 1.4, p.posZ), new net.minecraft.util.Vec3(e.posX - dx / l * e.width / 2, e.posY + Math.min(1.2, e.height * .6), e.posZ - dz / l * e.width / 2))) continue;
            most = k;
            best = e;
        }
        return best;
    }

    static void begin(Stage s, EntityPlayerSP p) {
        on = who(p);
        if (on == null) return;
        t = 0;
        held = ended = false;
        Fight f = Fight.I;
        if (f.guard) f.lower();
        f.slide = f.dodge = -1;
        f.play(Moves.of(f.weapon().family.name().toLowerCase(Locale.ROOT) + ".reckon." + (1 + turns++ % 2)), 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("foe", on.getEntityId());
        // In the world's own time, which is slow meanwhile, so this is more than enough.
        tag.setFloat("for", OVER);
        Wire.toServer("reckon", tag);
        on.hold(ENDS);
        Mine.target = on;
        Feel.slow(.22f, .62f, .1f);
        Feel.barsTo = .7f;
        Feel.kick(0, -.8f, 0);
        Noises.near("reckoning.start", 1, 1);
        Music.duck(.9, .05);
    }

    static void frame(Stage s, EntityPlayerSP p, float dt) {
        EntityFoe e = on;
        // It runs by our own watch: the world is what is slow.
        float was = t;
        t += Feel.real;
        Fight f = Fight.I;
        f.t = t;
        if (!ended) {
            Fight.face(p, e, .22f);
            Feel.wide = -13 * Math.min(1, t / .2f);
        }
        double dx = e.posX - p.posX, dz = e.posZ - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), wx = dx / l, wz = dz / l;
        EntityFoe.Touch q = Fight.touch(e, new double[]{s.x, s.y, s.z}, new double[]{e.posX, e.posY + e.height * .62, e.posZ}, .2);
        double[] at = q == null ? new double[]{e.posX - wx * e.width / 2, e.posY + e.height * .62, e.posZ - wz * e.width / 2} : new double[]{q.x, q.y, q.z};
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

    private static void end(Stage s, EntityPlayerSP p, EntityFoe e, double[] at, double wx, double wz) {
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
        EntityFoe e = on;
        double dx = e.posX - p.posX, dz = e.posZ - p.posZ, l = Math.max(.1, Math.sqrt(dx * dx + dz * dz)), off = l - e.width / 2 - (Fight.I.weapon().family == Family.KNIVES ? 1.05 : 1.45);
        double v = ended ? 0 : Math.max(-.3, Math.min(1.1, off * .55));
        p.motionX = dx / l * v;
        p.motionZ = dz / l * v;
        p.motionY = Math.min(p.motionY, 0);
    }
}
