package com.hoard.rpg;

/**
 * Whether we press in time. Clicking as fast as one can gives the plain blows, one after another, and never less than that; a single press
 * just as the next blow could begin makes that one ring, and one after another the more so. A press too early spoils it until the next blow.
 */
public final class Rhythm {
    /** When a press is in time, and what it is worth. */
    public static final class Beat {
        /** Seconds before and after the moment the next blow may begin. */
        public final float from, to;
        /** By how much more they strike: the first that rings, the second, the last of all. */
        private final float[] more;
        /** One that is missed takes back one step and not all of them. */
        final boolean kind;
        /** Only the last of the row has a beat. */
        final boolean last;

        Beat(double from, double to, boolean kind, boolean last, double one, double two, double three) {
            this.from = (float) from;
            this.to = (float) to;
            this.kind = kind;
            this.last = last;
            more = new float[]{0, (float) one, (float) two, (float) three};
        }

        public float more(int ring) {
            return more[Math.max(0, Math.min(3, ring))];
        }
    }

    // A sword has time to show what it wants. Something heavy asks for more and gives more. A long knife forgives.
    private static final Beat SWORD = new Beat(-.07, .06, false, false, .10, .20, .35), GREAT = new Beat(-.06, .05, false, false, .12, .25, .50),
            KNIVES = new Beat(-.07, .09, true, false, .08, .16, .30), STAFF = new Beat(-.06, .08, true, false, .08, .16, .25),
            // Four as fast as they will go, a breath, and the fifth.
            BREATH = new Beat(.06, .2, true, true, .60, .60, .60);

    /** Null for those that are held, thrown and caught, or drawn: they have a time of their own to keep. */
    public static Beat of(Weapon w) {
        if (w.is("cutpurses")) return BREATH;
        if (w.is("candlewright") || w.is("fetch") || w.is("miller") || w.is("wasps") || w.is("flintsteel") || w.is("chandelier") || w.is("dowser") || w.is("snuffer")) return null;
        return w.family == Family.SWORD ? SWORD : w.family == Family.GREAT ? GREAT : w.family == Family.KNIVES ? KNIVES : w.family == Family.STAFF ? STAFF : null;
    }

    private boolean rung, spoiled;
    private int run;

    /** A press, so many seconds from the moment the next blow may begin; slack is what a slow picture makes of a press in time. */
    public void press(Beat b, float off, float slack) {
        if (b == null || spoiled || rung) return;
        if (off < b.from) spoiled = true;
        else if (off <= b.to + slack) rung = true;
    }

    /** The next blow begins, the so-manieth of so many; goes: it follows on another. How well it rings, from 0 to 3. */
    public int begin(Beat b, int step, int of, boolean goes) {
        boolean in = rung && goes;
        rung = spoiled = false;
        if (b == null) return 0;
        if (!goes) run = 0;
        if (b.last) return in && step == of - 1 ? 3 : 0;
        if (!in) {
            run = b.kind ? Math.max(0, run - 1) : 0;
            return 0;
        }
        run++;
        // Two is as well as it can be done with one that only ever does one thing.
        int most = of == 1 ? 2 : step == of - 1 ? 3 : Math.min(2, step + 1);
        return Math.min(most, run + (of > 2 && step > 0 ? 1 : 0));
    }

    public void stop() {
        rung = spoiled = false;
        run = 0;
    }
}
