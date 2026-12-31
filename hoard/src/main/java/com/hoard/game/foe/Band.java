package com.hoard.game.foe;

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
    double seenX, seenY, seenZ;
    int seenAgo = 999;

    private Band() {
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
            if (o != f && o.band != null && o.getDistanceSqToEntity(f) < 24 * 24 && o.kind.voice.equals(f.kind.voice)) {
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
        return f.kind.way == com.hoard.rpg.Foe.Way.RANGED || f.kind.way == com.hoard.rpg.Foe.Way.IMP;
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
        for (EntityFoe f : turn) if (shoots(f)) far++;
        else close++;
        int fighting = 0;
        for (EntityFoe f : all) if (f.aware) fighting++;
        int most = 1 + (nerve >= 1 && fighting >= 3 ? 1 : 0) + (nerve >= 3 && fighting >= 4 ? 1 : 0) + (drummed() ? 1 : 0), gap = Math.max(8, (20 - nerve * 2) * (drummed() ? 6 : 10) / 10);
        // The big fights of the first hour are with three or four at once, and one of them is always about to do something.
        if (fighting >= 5) most++;
        if (close < most && sinceMelee >= gap) give(false);
        if (far < 1 + (nerve >= 2 ? 1 : 0) && sinceShot >= gap + 8) give(true);
        asking.clear();
    }

    private void give(boolean shot) {
        EntityFoe best = null;
        double most = -1e9;
        for (EntityFoe f : asking) {
            if (shoots(f) != shot || turn.contains(f) || f.mind.target == null) continue;
            Entity t = f.mind.target;
            double a = Math.toRadians(t.rotationYaw), dx = f.posX - t.posX, dz = f.posZ - t.posZ, d = Math.max(.1, Math.sqrt(dx * dx + dz * dz));
            boolean inView = (-Math.sin(a) * dx + Math.cos(a) * dz) / d > .35;
            double k = f.mind.waited / 20.0 + (inView ? 1.8 : 0) - d * .22;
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
        if (!asking.contains(f)) asking.add(f);
        return false;
    }

    boolean hasTurn(EntityFoe f) {
        return turn.contains(f);
    }

    void done(EntityFoe f) {
        if (turn.remove(f) && !shoots(f)) sinceMelee = Math.min(sinceMelee, 4);
    }

    /** Which place round the one they are fighting is this one's, in degrees: spread out, each going to the nearest free one. */
    double post(EntityFoe me, Entity at) {
        double mine = Math.toDegrees(Math.atan2(me.posZ - at.posZ, me.posX - at.posX)), push = 0;
        for (EntityFoe o : all) {
            if (o == me || !o.aware || shoots(o) || o.getDistanceSqToEntity(at) > 100) continue;
            double his = Math.toDegrees(Math.atan2(o.posZ - at.posZ, o.posX - at.posX)), d = net.minecraft.util.MathHelper.wrapAngleTo180_double(mine - his), room = Math.min(75, 300.0 / Math.max(1, all.size()));
            if (Math.abs(d) < room) push += (d == 0 ? (me.getEntityId() > o.getEntityId() ? 1 : -1) : Math.signum(d)) * (room - Math.abs(d));
        }
        return mine + Math.max(-50, Math.min(50, push));
    }

    /** One of them has seen us. The rest hear of it one after another, not all in the same instant. */
    void alarm(EntityFoe by, Entity who) {
        int i = 0;
        for (EntityFoe f : new ArrayList<EntityFoe>(all)) {
            if (f == by || f.aware) continue;
            double d = f.getDistanceToEntity(by);
            if (d > 30) continue;
            f.mind.hearOf(who, 6 + (int) (d * .8) + 5 * i++);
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
