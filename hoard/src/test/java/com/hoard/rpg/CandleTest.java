package com.hoard.rpg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Whether the Long Candle can be got up to Kilnhall, and whether it can be lost by the way. */
public class CandleTest {
    private static final double DT = 1 / 20.0;

    /** Gusts come everywhere on the way, never without a pause in which one gets somewhere. */
    @Test
    public void thePausesAreLongEnough() {
        for (double z = Gale.DOOR + 3; z < Gale.FOOT - 3; z += 3) {
            if (z > Gale.OUT - 3 && z < Gale.TOP + 2) continue;
            double x = z > Gale.TOP - 2 ? 554.5 : 561, blown = 0, still = 0, least = 99;
            boolean before = true;
            for (double t = 5000; t < 5300; t += DT) {
                boolean now = Gale.at(t, x, z) > .15;
                if (now) blown += DT;
                else still += DT;
                if (now && !before) {
                    if (t > 5020) least = Math.min(least, still);
                    still = 0;
                }
                before = now;
            }
            assertTrue("at " + z + " there is hardly any wind", blown > 40);
            assertTrue("at " + z + " there is a pause of only " + least, least > (z > 200 ? 4.4 : 2));
        }
    }

    /** It is the same for everybody, and it comes from up the mountain: further up first. */
    @Test
    public void itIsSeenBeforeItIsFelt() {
        for (double t = 7000; t < 7100; t += 3.7) {
            double down = Gale.ahead(t, 554.5, 300), up = Gale.ahead(t, 554.5, 276);
            if (up > 0 && down > up) assertEquals(2, down - up, .7);
        }
        assertEquals(Gale.at(100, 554, 290), Gale.at(100, 554, 290), 0);
        assertEquals(0, Gale.at(100, 612, 474), 0);
    }

    /** A whole gust in the face puts it out, one in the back does not, nor one behind a stone. */
    @Test
    public void whatPutsItOut() {
        assertTrue("in the open", gust(1, 1, 0, 2.4));
        assertTrue("walking into it", gust(1, 1, -1, 3.4));
        assertFalse("with one's back to it, standing", gust(1, 1, 1, 0));
        assertFalse("with one's back to it, going slowly", gust(1, 1, 1, 1.9));
        assertFalse("behind a stone", gust(1, 0, -1, 3.4));
        Flame f = new Flame();
        f.light();
        f.size = 1;
        double t = 0;
        while (!f.step(DT, 0, 1, 0, 5.6) && t < 20) t += DT;
        assertTrue("running blows it out in " + t, t > 1.2 && t < 4);
        f.light();
        for (t = 0; t < 30; t += DT) assertFalse("walking does not", f.step(DT, 0, 1, 0, 4.3));
        assertEquals(1, f.size, 1e-6);
    }

    private static boolean gust(double wind, double open, double back, double speed) {
        Flame f = new Flame();
        f.light();
        f.size = 1;
        for (double t = 0; t < 2.4; t += DT) if (f.step(DT, wind, open, back, speed)) return true;
        return false;
    }
}
