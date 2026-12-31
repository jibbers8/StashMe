package com.hoard.rpg;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RhythmTest {
    /** Clicks so long down and so long up for a minute; what of the plain row it comes to, 1 being all of it. */
    private static double clicks(Weapon w, double down, double up, int fps, int[] rings) {
        List<Move> c = Moves.chain(w);
        Rhythm.Beat b = Rhythm.of(w);
        Rhythm r = new Rhythm();
        double t = -1, queued = 0, frame = 1. / fps, harm = 0, plain = 0, takes = 0;
        int step = -1, blows = 0;
        boolean was = false, ours = false;
        for (Move m : c) {
            plain += m.harm;
            takes += m.open;
        }
        for (double now = 0; now < 60; now += frame) {
            boolean on = now % (down + up) < down;
            if (on && !was) {
                queued = .38;
                if (t >= 0) r.press(b, (float) (t - c.get(step).open), (float) Math.min(.04, frame));
            }
            if (!on) ours = false;
            was = on;
            if (t >= 0) {
                double s = c.get(step).strike;
                if (!(ours && s >= .08 && t >= s * .8 && t < s)) t += frame;
            }
            if (queued > 0) queued -= frame;
            if (queued > 0 && (t < 0 || t >= c.get(step).open)) {
                boolean goes = t >= 0;
                step = goes ? (step + 1) % c.size() : 0;
                int ring = r.begin(b, step, c.size(), goes);
                rings[ring]++;
                harm += c.get(step).harm * (ring > 0 ? 1 + b.more(ring) : 1);
                queued = 0;
                t = 0;
                ours = true;
                blows++;
            }
        }
        return harm / 60 / (plain / takes);
    }

    @Test
    public void clickingAsFastAsOneCanIsThePlainRow() {
        for (Weapon w : Weapons.all()) {
            if (!w.family.melee() || w.is("fetch") || w.is("wasps") || w.is("longdrop") || w.is("miller")) continue;
            for (double[] p : new double[][]{{.04, .06}, {.1, .06}, {.03, .03}}) {
                double k = clicks(w, p[0], p[1], 100, new int[4]);
                assertTrue(w.id + " " + p[0] + " " + k, k > .78 && k < 1.06);
            }
        }
    }

    /** One press for each blow, just when it can begin, is worth it. */
    @Test
    public void inTimeItRingsAndTheLastTheMost() {
        for (String id : new String[]{"squire", "heron", "gatekeeper", "woodsplitter", "floe", "patience", "briar", "crook"}) {
            Weapon w = Weapons.of(id);
            List<Move> c = Moves.chain(w);
            Rhythm r = new Rhythm();
            Rhythm.Beat b = Rhythm.of(w);
            assertEquals(0, r.begin(b, 0, c.size(), false));
            int best = 0;
            for (int i = 1; i < 9; i++) {
                r.press(b, -.02f, 0);
                int k = r.begin(b, i % c.size(), c.size(), true);
                assertTrue(id, k > 0);
                if (i % c.size() == c.size() - 1) best = k;
                else assertTrue(id, c.size() == 1 || k < 3);
            }
            assertEquals(id, c.size() == 1 ? 2 : 3, best);
            // Two clicks where one was wanted.
            r.press(b, -.2f, 0);
            r.press(b, -.01f, 0);
            assertEquals(id, 0, r.begin(b, 1 % c.size(), c.size(), true));
        }
    }

    @Test
    public void theServerCountsNothingTwice() {
        Weapon w = Weapons.of("squire");
        Move one = Moves.of("sword.1"), two = Moves.of("sword.2");
        Ration r = new Ration();
        assertTrue(r.swing(7, 1, 10, w, one, 100));
        assertTrue("another body", r.swing(8, 1, 10, w, one, 100));
        assertFalse("the same one", r.swing(7, 1, 10, w, one, 100.1));
        assertFalse("sooner than it can", r.swing(7, 2, 10.12f, w, one, 100.12));
        assertTrue("both held up and come at once", r.swing(7, 3, 10.33f, w, two, 100.12));
        r.cut();
        assertTrue("after a dodge", r.swing(7, 4, 10.5f, w, one, 100.5));
        // A clock that lies gets no further than our own.
        int n = 0;
        for (int i = 0; i < 100; i++) if (r.swing(7, 5 + i, 11 + i, w, i % 2 == 0 ? two : one, 101 + i * .01)) n++;
        assertTrue("" + n, n < 12);
    }

    /** What is honestly done must never be refused, at any speed the picture comes. */
    @Test
    public void theServerRefusesNothingHonest() {
        for (Weapon w : Weapons.all()) {
            if (!w.family.melee()) continue;
            Ration r = new Ration();
            double t = 5;
            for (int i = 0; i < 200; i++) {
                Move m = Moves.chain(w).get(i % Moves.chain(w).size());
                assertTrue(m.id + " " + i, r.swing(3, i, (float) t, w, m, 50 + t));
                t += (m.falls ? .3 : m.open) / w.pace(m) / 1.25;
            }
        }
    }
}
