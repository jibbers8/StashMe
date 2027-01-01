package com.hoard.game.foe;

import com.hoard.rpg.Crowd;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Those who fight together. Between them they decide whose turn it is, where everybody else stands meanwhile, and who has told whom. It is
 * what makes four goblins a fight and not four goblins.
 */
final class Band {
    private static final List<Band> ALL = new ArrayList<Band>();
    /** How far the country has come: 0 at first, one more for every dragon that is dead. They get bolder. */
    static int nerve;

    final List<EntityFoe> all = new ArrayList<EntityFoe>();
    /** The name of the camp they belong to, or null. */
    String camp;
    /** Whose turn it is, and since when. */
    private final List<EntityFoe> turn = new ArrayList<EntityFoe>();
    private final List<EntityFoe> asking = new ArrayList<EntityFoe>();
    private int sinceMelee = 99, sinceShot = 99, drummed;
    int fallen, began;
    /** How many quick blows in a row somebody has rained on them without trying anything else. */
    int hammering;
    private long hammeredAt;
    double seenX, seenY, seenZ;
    int seenAgo = 999;

    private Band() {
    }

    void hammered(com.hoard.game.fight.Blow b) {
        if (b.from == null) return;
        long now = b.from.worldObj.getTotalWorldTime();
        if (b.heavy || b.reckoning || now - hammeredAt > 34) hammering = 0;
        // Three of them caught in one sweep are still one blow.
        if (!b.heavy && now != hammeredAt) hammering++;
        hammeredAt = now;
    }

    static Band start() {
        Band b = new Band();
        ALL.add(b);
        return b;
    }

    /** The band of whoever is fighting near this one, or a new one. */
    static Band of(EntityFoe f) {
        if (f.band != null) return f.band;
        for (EntityFoe o : Foes.all())
            if (o != f && o.band != null && o.getDistanceSqToEntity(f) < 24 * 24 && o.kind.voice.equals(f.kind.voice) && java.util.Objects.equals(o.side, f.side)) {
                o.band.join(f);
                return f.band;
            }
        start().join(f);
        return f.band;
    }

    void join(EntityFoe f) {
        if (f.band != null) f.band.leave(f);
        f.band = this;
        all.add(f);
        began = Math.max(began, all.size() + fallen);
    }

    void leave(EntityFoe f) {
        all.remove(f);
        turn.remove(f);
        asking.remove(f);
    }

    static void tick(World w) {
        for (Iterator<Band> i = ALL.iterator(); i.hasNext(); ) {
            Band b = i.next();
            for (Iterator<EntityFoe> k = b.all.iterator(); k.hasNext(); ) {
                EntityFoe f = k.next();
                if (f.isDead || f.worldObj != w) {
                    k.remove();
                    b.turn.remove(f);
                    b.asking.remove(f);
                }
            }
            if (b.all.isEmpty()) i.remove();
            else b.tick();
        }
    }

    private boolean shoots(EntityFoe f) {
        return f.kind.way == com.hoard.rpg.Foe.Way.RANGED || f.kind.way == com.hoard.rpg.Foe.Way.IMP && f.kind.move("throw") != null;
    }

    /** Whether somebody is beating a drum for them: they come more at a time, and sooner. */
    boolean drummed() {
        return drummed > 0;
    }

    void drum() {
        drummed = 30;
    }

    private void tick() {
        sinceMelee++;
        sinceShot++;
        seenAgo++;
        if (drummed > 0) drummed--;
        int close = 0, far = 0;
        // Whoever has already struck is no longer in the way of the next.
        for (EntityFoe f : turn) if (shoots(f)) far++;
        else if (f.act == null || f.move == null || f.actTime < f.act.strike) close++;
        int fighting = 0;
        for (EntityFoe f : all) if (f.aware) fighting++;
        roused = fighting > 0 ? roused + 1 : 0;
        places();
        // Somebody who stands about, or stops for a drink, is what an archer has been waiting for.
        Entity mark = all.isEmpty() ? null : all.get(0).mind.target;
        still = mark != null && Math.abs(Shots.goingX(mark)) + Math.abs(Shots.goingZ(mark)) < 1 ? still + 1 : 0;
        // Two come in at once as soon as there are three of them, but no two blows ever fall together: see room.
        int most = fighting >= 2 ? nerve >= 3 && fighting >= 5 ? 3 : 2 : 1, friends = all.isEmpty() ? 1 : all.get(0).friends(), gap = Math.max(2, (drummed() ? 3 : 5 - nerve) - (com.hoard.game.Hardness.now() == 2 ? 2 : 0));
        // One of them more for each of us, but never more at the same one than he would have on him alone.
        onOne = most;
        if (close < Crowd.attackers(most, friends) && sinceMelee >= gap) give(false);
        if (far < 1 + (nerve >= 2 || fighting >= 6 ? 1 : 0) && sinceShot >= (still > 9 ? 12 : 22 - nerve * 3)) give(true);
        asking.clear();
    }

    /** For how many ticks they have been at it. */
    private int roused;

    /** Whether somebody is still on his way, so that it is worth waiting for him. Not for long: whoever stands about too long gives it away. */
    boolean gathers(EntityFoe f) {
        if (roused > 70) return false;
        for (EntityFoe o : all) if (o != f && !shoots(o) && (!o.aware && o.getDistanceSqToEntity(f) < 900 || o.aware && o.mind.target != null && o.getDistanceSqToEntity(o.mind.target) > 49)) return true;
        return false;
    }

    /** The ticks their blows fall on, those that still matter. */
    private final java.util.ArrayDeque<Integer> falls = new java.util.ArrayDeque<Integer>();

    /** Whether a blow that takes this many ticks to come down leaves us time to answer the one before it. If it does, it is reckoned in. */
    boolean room(int ticks) {
        if (!free(ticks)) return false;
        falls.add(clock + ticks);
        return true;
    }

    /** The same, without reckoning it in. */
    boolean free(int ticks) {
        int now = clock + ticks, apart = drummed() ? 7 : 10 - nerve;
        falls.removeIf(f -> f < clock - 20);
        for (int f : falls) if (Math.abs(now - f) < apart) return false;
        return true;
    }

    private int clock;
    /** For how many ticks the one they are fighting has not moved from the spot. */
    private int still;
    /** Which way each one they fight is facing, as they have taken it in: they are not all that quick. In degrees, as {@link #post} has them. */
    private final java.util.Map<Entity, Double> fronts = new java.util.HashMap<Entity, Double>();

    private double front(Entity t) {
        Double d = fronts.get(t);
        return d == null ? 0 : d;
    }

    private static final double[][] ROUND = {{0}, {15, 160}, {0, 122, -122}, {-28, 38, 140, -140}, {0, 62, -62, 145, -145}};

    /** Shares out the places round the one they are fighting. There is always somebody he cannot see. */
    private void places() {
        clock++;
        List<Entity> us = new ArrayList<Entity>();
        for (EntityFoe f : all) if (f.aware && !shoots(f) && f.mind.target != null && !us.contains(f.mind.target)) us.add(f.mind.target);
        fronts.keySet().retainAll(us);
        for (Entity t : us) places(t);
    }

    private void places(Entity t) {
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (EntityFoe f : all) if (f.aware && !shoots(f) && f.mind.target == t && f.kind.way != com.hoard.rpg.Foe.Way.DRUM) l.add(f);
        double front = front(t);
        double turn = net.minecraft.util.MathHelper.wrapAngleTo180_double(t.rotationYaw + 90 - front);
        front += Math.max(-1.8, Math.min(1.8, turn));
        if (Math.abs(turn) > 150 && l.size() < 2) front += turn;
        fronts.put(t, front);
        if (clock % 8 != 0) return;
        int n = l.size();
        for (int i = 0; i < n; i++) {
            double at = n <= ROUND.length ? ROUND[n - 1][i] : i * 360.0 / n;
            EntityFoe best = null;
            double least = 1e9;
            for (EntityFoe f : l) {
                double d = Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(f.posZ - t.posZ, f.posX - t.posX)) - front - at));
                // A shield belongs in front.
                if (i == 0 && f.kind.way == com.hoard.rpg.Foe.Way.SHIELD) d -= 400;
                if (d < least) {
                    least = d;
                    best = f;
                }
            }
            l.remove(best);
            best.mind.post = at;
        }
    }

    private int onOne = 1;

    /** How many of them are going for this one of us now. */
    private int on(Entity t) {
        int n = 0;
        for (EntityFoe f : turn) if (!shoots(f) && f.mind.target == t && (f.act == null || f.move == null || f.actTime < f.act.strike)) n++;
        return n;
    }

    private void give(boolean shot) {
        EntityFoe best = null;
        double most = -1e9;
        for (EntityFoe f : asking) {
            if (shoots(f) != shot || turn.contains(f) || f.mind.target == null) continue;
            Entity t = f.mind.target;
            if (!shot && on(t) >= onOne) continue;
            double a = Math.toRadians(t.rotationYaw), dx = f.posX - t.posX, dz = f.posZ - t.posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            boolean inView = (-Math.sin(a) * dx + Math.cos(a) * dz) / d > .55;
            double k = f.mind.waited / 20.0 + (inView ? .6 : 0) - d * .22;
            if (k > most) {
                most = k;
                best = f;
            }
        }
        if (best == null) return;
        turn.add(best);
        if (shot) sinceShot = 0;
        else sinceMelee = 0;
    }

    /** May this one go in now? Ask every tick until it is told so. */
    boolean may(EntityFoe f) {
        if (turn.contains(f)) return true;
        // Among themselves nobody waits for his turn, only for his breath.
        if (f.mind.target instanceof EntityFoe) {
            if (f.mind.waited < 14 + f.getEntityId() % 5 * 5) {
                f.mind.waited++;
                return false;
            }
            return true;
        }
        if (!asking.contains(f)) asking.add(f);
        return false;
    }

    boolean hasTurn(EntityFoe f) {
        return turn.contains(f);
    }

    void done(EntityFoe f) {
        turn.remove(f);
    }

    /** Which place round the one they are fighting is this one's, in degrees. */
    double post(EntityFoe me) {
        return front(me.mind.target) + me.mind.post;
    }

    /** One of them has seen us. The rest hear of it one after another, not all in the same instant. */
    void alarm(EntityFoe by, Entity who) {
        int i = 0;
        for (EntityFoe f : new ArrayList<EntityFoe>(all)) {
            if (f == by || f.aware) continue;
            double d = f.getDistanceToEntity(by);
            if (d > 30) continue;
            f.mind.hearOf(who, 3 + (int) (d * .5) + 3 * i++);
        }
    }

    void fell(EntityFoe f) {
        fallen++;
        leave(f);
        for (EntityFoe o : new ArrayList<EntityFoe>(all)) if (o.aware && o.getDistanceSqToEntity(f) < 400) o.mind.friendFell(f);
    }

    void saw(Entity t) {
        seenX = t.posX;
        seenY = t.posY;
        seenZ = t.posZ;
        seenAgo = 0;
    }

    static void clear() {
        ALL.clear();
    }
}
