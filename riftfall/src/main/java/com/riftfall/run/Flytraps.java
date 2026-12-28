package com.riftfall.run;

import com.riftfall.core.Prop;
import com.riftfall.core.Room;
import com.riftfall.core.Scaling;
import com.riftfall.core.Shape;
import com.riftfall.entity.EntityRiftMob;
import com.riftfall.entity.MobKind;
import com.riftfall.entity.RiftDamage;
import com.riftfall.net.Net;
import com.riftfall.world.RoomBuilder;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;

import java.util.HashMap;
import java.util.Map;

/**
 * The flytraps rooted in a room. Anything that comes near is noticed, and then bitten where it was standing a moment later: the
 * mark on the floor is the place, so walking on is enough. They have no idea whose side they are on.
 */
public final class Flytraps {
    /** From how far it can reach, how wide the bite is, how long it leans back first, and how long it chews. */
    private static final double REACH = 3.6, WIDE = 1.6;
    /** The colour round the mark. Everything else that hurts is red to the edge. */
    public static final int RIM = 0xA8E070;
    static final int LEAN = 17, CHEW = 52;

    private final Run run;
    /** When each may bite again. */
    private final Map<Prop, Integer> busy = new HashMap<Prop, Integer>();
    private int time;

    Flytraps(Run run) {
        this.run = run;
    }

    void clear() {
        busy.clear();
    }

    void tick() {
        if (++time % 2 != 0) return;
        Room last = null;
        for (RunPlayer p : run.fighters()) {
            Room r = run.roomAt(p.entity().posX, p.entity().posZ);
            // Asking about a room twice does no harm: a trap that has begun is busy.
            if (r != null && r != last) look(r);
            last = r;
        }
    }

    private void look(Room r) {
        for (Prop p : run.plan(r).props) {
            if (p.sort != Prop.Sort.FLYTRAP || p.dead) continue;
            Integer free = busy.get(p);
            if (free != null && time < free) continue;
            BlockPos c = run.centerOf(r);
            double x = c.getX() + .5 + p.x, y = RoomBuilder.Y + p.y, z = c.getZ() + .5 + p.z;
            Entity near = nearest(x, y, z);
            if (near == null) continue;
            busy.put(p, time + LEAN + CHEW);
            lean(x, y, z, near);
        }
    }

    private Entity nearest(double x, double y, double z) {
        Entity best = null;
        double least = REACH;
        for (RunPlayer p : run.fighters()) {
            EntityPlayerMP e = p.entity();
            double d = Combat.flat(e, x, z);
            if (d < least && Math.abs(e.posY - y) < 2.5) {
                least = d;
                best = e;
            }
        }
        for (EntityRiftMob m : Combat.within(run, x, z, REACH)) {
            double d = Combat.flat(m, x, z);
            if (d < least && edible(m) && Math.abs(m.posY - y) < 2.5) {
                least = d;
                best = m;
            }
        }
        return best;
    }

    private static boolean edible(EntityRiftMob m) {
        return m.arriving <= 0 && !m.kind.boss() && m.kind != MobKind.ANCHOR;
    }

    private void lean(final double x, final double y, final double z, Entity at) {
        double dx = at.posX - x, dz = at.posZ - z, d = Math.max(.01, Math.sqrt(dx * dx + dz * dz)), k = Math.max(1.5, Math.min(REACH - .8, d)) / d;
        final double bx = x + dx * k, bz = z + dz * k;
        run.world().playSoundEffect(x, y + 1.5, z, "riftfall:gape", .9f, .9f + run.world().rand.nextFloat() * .2f);
        NBTTagCompound t = new NBTTagCompound();
        t.setDouble("x", x);
        t.setDouble("z", z);
        t.setDouble("bx", bx);
        t.setDouble("bz", bz);
        t.setInteger("ticks", LEAN);
        t.setInteger("chew", CHEW);
        for (RunPlayer p : run.present()) Net.send(p.entity(), Net.TRAP, t);
        final Shape s = Shape.circle(bx, bz, WIDE);
        run.telegraph(null, false, s, LEAN, RIM, new Runnable() {
            @Override
            public void run() {
                snap(s, x, y, z);
            }
        });
    }

    private void snap(Shape s, double x, double y, double z) {
        run.world().playSoundEffect(s.x, y + 1, s.z, "riftfall:snap", 1.3f, .85f + run.world().rand.nextFloat() * .2f);
        for (RunPlayer p : run.fighters()) {
            EntityPlayerMP e = p.entity();
            if (!s.contains(e.posX, e.posZ) || Math.abs(e.posY - y) > 2.5) continue;
            if (e.attackEntityFrom(new RiftDamage(null, false, "a flytrap"), 5.5f * Scaling.mobDamage(run.floor(), run.pacts))) push(e, x, z);
        }
        for (EntityRiftMob m : Combat.within(run, s.x, s.z, s.a)) {
            if (!edible(m) || !s.contains(m.posX, m.posZ) && Combat.flat(m, s.x, s.z) - m.width / 2 > s.a) continue;
            // A third of anything ordinary, and not much of anything that is not.
            Combat.deal(run, null, m, m.getMaxHealth() * (m.elite() ? .12f : .34f), Run.N_NORMAL);
            m.stunTicks = Math.max(m.stunTicks, m.elite() ? 0 : 16);
        }
    }

    private void push(EntityPlayerMP e, double x, double z) {
        double dx = e.posX - x, dz = e.posZ - z, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
        run.knock(e, dx / d, dz / d, .55);
    }
}
