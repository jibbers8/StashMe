package com.hoard.rpg;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * What a hand can have done, for the server, which only hears what the client says it did. A swing touches a body once, and the next one
 * begins no sooner than the last has left off; what flies comes no faster than it can be loosed. A little is allowed for messages that
 * were held up and came all together.
 */
public final class Ration {
    /** As fast as anything makes a hand. */
    private static final float HASTE = 1.28f, SLACK = 1.2f;

    private int turn = -1;
    private float began;
    private Move last;
    private float due;
    private boolean free;
    private final Set<Integer> met = new HashSet<Integer>();
    /** Seconds of swinging we may still have done, and when that was reckoned. */
    private double credit = SLACK, reckoned = Double.NaN;
    private final Map<String, double[]> flown = new HashMap<String, double[]>();

    /** Whatever was under way is over sooner than usual: a dodge, a parry, a kill that is followed up, another weapon. */
    public void cut() {
        free = true;
    }

    private static float pace(Weapon w, Move m) {
        return (m.weapon == null ? w.pace : w.is("candlewright") ? 1.35f : w.is("miller") ? 1.7f : 1) * HASTE;
    }

    /** The so-manieth swing since the game began, by a client whose clock said "at" when it did, touches somebody; now: seconds of our own. */
    public boolean swing(int foe, int n, float at, Weapon w, Move m, double now) {
        if (n == turn) return m == last && met.add(foe);
        if (!Double.isNaN(reckoned)) credit = Math.min(SLACK, credit + Math.max(0, now - reckoned));
        reckoned = now;
        if (last != null && !free && at >= began && at - began < due - .03f) return false;
        // Its clock is its own, but it cannot have swung for longer than there has been time.
        if (credit < 0) return false;
        // One that comes down with us is over when we are.
        due = (m.falls ? .3f : m.open) / pace(w, m);
        credit -= due;
        turn = n;
        began = at;
        last = m;
        free = false;
        met.clear();
        met.add(foe);
        return true;
    }

    /** How many of one of these can touch the same body. */
    private static int many(Move m) {
        return m.id.equals("threestring.1") ? 5 : m.id.startsWith("fetch.") ? 4 : m.id.startsWith("kitestring") || m.id.startsWith("wasps") ? 3 : m.id.startsWith("chandelier") ? 2 : 1;
    }

    /** Something that is not the blade itself: an arrow, a wave, what the ground passes on. */
    public boolean flies(int foe, Move m, double now) {
        int many = many(m);
        double every = Math.max(.06, Math.min(m.takes, m.open)) / many / 1.4, most = m.id.startsWith("chandelier") ? 9 : 2 + many * 2;
        String key = foe + m.id;
        double[] c = flown.get(key);
        if (c == null) {
            if (flown.size() > 200) flown.clear();
            flown.put(key, c = new double[]{most, now});
        }
        c[0] = Math.min(most, c[0] + Math.max(0, now - c[1]) / every);
        c[1] = now;
        if (c[0] < 1) return false;
        c[0]--;
        return true;
    }
}
