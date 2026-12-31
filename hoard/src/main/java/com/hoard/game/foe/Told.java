package com.hoard.game.foe;

import com.hoard.engine.cast.Act;
import com.hoard.game.fight.Blow;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * What the server tells the client about everybody who is near, twenty times a second. Whoever plays at the machine the country is on is
 * handed it rather than sent it: nothing is rounded and nothing waits for the next tick. Once handed over it is never written to again.
 * Friends at other machines get the same by {@link com.hoard.game.coop.Post}.
 */
public final class Told {
    public static final class State {
        public int tick;
        public double x, y, z;
        public float yaw, lookYaw, lookPitch, walked;
        public boolean ground, wet, held, guard;
        public Act act;
        public float actTime, rate = 1;
        public float health = 1, poise = 1, broken, open, alert, aim, extra;
        public Blow.Prime prime = Blow.Prime.NONE;
        public int mood, lost;
        /** How many blows it has taken, and what the last was like. */
        public int blows;
        public float blowHard, blowYaw;
        public float dying = -1;
    }

    /** Everybody at one tick. */
    public static final class News {
        public final int tick;
        public final int[] who;
        public final State[] how;
        /** And everything that is in the air. */
        public final Shots.Seen[] shots;

        public News(int tick, int[] who, State[] how, Shots.Seen[] shots) {
            this.shots = shots;
            this.tick = tick;
            this.who = who;
            this.how = how;
        }
    }

    /** Read and emptied by the client, every frame. */
    public static final ConcurrentLinkedQueue<News> NEWS = new ConcurrentLinkedQueue<News>();
    private static int tick;

    private Told() {
    }

    static void send(World w) {
        tick++;
        List<EntityFoe> l = new ArrayList<EntityFoe>();
        for (Entity e : w.loadedEntityList) if (e instanceof EntityFoe && !e.isDead) l.add((EntityFoe) e);
        int[] who = new int[l.size()];
        State[] how = new State[who.length];
        for (int i = 0; i < who.length; i++) {
            who[i] = l.get(i).getEntityId();
            how[i] = l.get(i).told(tick);
        }
        // Nobody is looking: the menu is up, or the world is being left.
        if (NEWS.size() > 200) NEWS.clear();
        News n = new News(tick, who, how, Shots.seen());
        if (com.hoard.game.coop.Post.here(w)) NEWS.add(n);
        com.hoard.game.coop.Post.send(w, l, n);
    }
}
