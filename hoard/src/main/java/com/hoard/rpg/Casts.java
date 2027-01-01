package com.hoard.rpg;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * What a spell can have done, for the server, which only hears from the client whom it touched. Each cast that was paid for leaves something
 * to draw on: that spell, so strong and no stronger, so many bodies, each of them so often. There is plenty of time for it, for messages are
 * slow and some spells fly a long way; there is never more of it than was cast.
 */
public final class Casts {
    /** Seconds in which a cast must have done all it does. */
    static final double LASTS = 10;
    /** What each of the small stars does that fall before the great one, beside it. */
    private static final float SMALL = .2f;

    private static final class Cast {
        final Spell spell;
        final float much;
        final double until;
        int bodies;
        boolean risen, lit;
        /** How often each has been touched: by the thing itself, and by the small stars. */
        final Map<Integer, int[]> had = new HashMap<Integer, int[]>();

        Cast(Spell spell, float much, double until) {
            this.spell = spell;
            this.much = much;
            this.until = until;
            bodies = bodies(spell, much);
        }
    }

    private final Deque<Cast> all = new ArrayDeque<Cast>();
    private final Map<Integer, Double> primed = new HashMap<Integer, Double>();

    /** How many it can touch. The dome and the second self do their own work on the server and touch nobody from here. */
    private static int bodies(Spell s, float much) {
        switch (s) {
            case LANCE: return much > 1.6f ? 3 : 1;
            case HOOK: return 1;
            // Through water it goes to twelve, and who stands in water is not known here.
            case CHAIN: return Math.max(12, Math.round(5 * much));
            case RIME: case UPTHRUST: case STARFALL: return 40;
            default: return 0;
        }
    }

    /** One has been cast and paid for; twice: it goes off a second time by itself. */
    public void cast(Spell s, float much, boolean twice, double now) {
        old(now);
        for (int i = 0; i < (twice ? 2 : 1); i++) all.addLast(new Cast(s, much, now + LASTS));
    }

    private void old(double now) {
        for (Iterator<Cast> i = all.iterator(); i.hasNext(); ) if (i.next().until < now) i.remove();
    }

    /** That spell is said to have touched somebody this hard. As hard as it may have been, or 0 if it cannot have been. */
    public float touch(Spell s, int foe, float much, double now) {
        old(now);
        // Not a number is not a strength.
        if (!(much > 0)) return 0;
        boolean small = s == Spell.STARFALL && much < SMALL;
        for (Cast c : all) {
            if (c.spell != s) continue;
            int[] n = c.had.get(foe);
            if (n == null && c.bodies <= 0 || n != null && n[small ? 1 : 0] >= (small ? 5 : 1)) continue;
            if (n == null) {
                c.bodies--;
                c.had.put(foe, n = new int[2]);
            }
            n[small ? 1 : 0]++;
            return Math.min(much, c.much);
        }
        return 0;
    }

    /** The ground stands up once for each time it was asked to. */
    public boolean rise(double now) {
        old(now);
        for (Cast c : all) if (c.spell == Spell.UPTHRUST && !c.risen) return c.risen = true;
        return false;
    }

    /** A lance sets fire to one place, where it ends. */
    public boolean burn(double now) {
        old(now);
        for (Cast c : all) if (c.spell == Spell.LANCE && !c.lit) return c.lit = true;
        return false;
    }

    /** What a weapon leaves on somebody without striking: not over and over in one moment. */
    public boolean prime(int foe, double now) {
        Double was = primed.get(foe);
        if (was != null && now - was < .25) return false;
        if (primed.size() > 200) primed.clear();
        primed.put(foe, now);
        return true;
    }
}
