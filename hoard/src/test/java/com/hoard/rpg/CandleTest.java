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

    /** Up the whole of it, without a single thing to stand behind: who turns round when it comes gets there, soon enough; who walks on does not. */
    @Test
    public void whoeverTurnsRoundGetsThere() {
        for (int start = 0; start < 40; start++) {
            double took = walk(8000 + start * 3.1, true);
            assertTrue("went out, setting off at " + start, took > 0);
            assertTrue("it took " + took, took < 150);
        }
        int through = 0;
        for (int start = 0; start < 40; start++) if (walk(8000 + start * 3.1, false) > 0) through++;
        assertTrue(through + " of 40 got through without a thought", through < 4);
    }

    private static final double[][] WAY = {{554.5, 308}, {554.5, 262}, {553.5, 236}, {559, 222}, {561, 198}, {563, 186}, {562, 168}};

    /** The seconds it takes, or less than nothing if it went out. */
    private static double walk(double t, boolean turns) {
        Flame f = new Flame();
        f.light();
        double x = WAY[0][0], z = WAY[0][1], began = t;
        for (int i = 1; i < WAY.length; ) {
            double dx = WAY[i][0] - x, dz = WAY[i][1] - z, d = Math.hypot(dx, dz);
            if (d < .2) {
                i++;
                continue;
            }
            double[] w = Gale.way(x, z);
            double wind = Gale.at(t, x, z);
            boolean heeds = turns && w != null && (wind > .03 || Gale.ahead(t, x, z) < .5);
            // Backwards as long as there is enough of it; when it is down to a bud, one stops.
            double speed = 4.3 * (!heeds ? Flame.PACE : f.size > .5 ? Flame.BACKWARDS : 0);
            double back = w == null ? 0 : heeds ? 1 : (dx * w[0] + dz * w[2]) / d / Math.hypot(w[0], w[2]);
            if (f.step(DT, wind, 1, back, speed)) return -1;
            x += dx / d * Math.min(d, speed * DT);
            z += dz / d * Math.min(d, speed * DT);
            t += DT;
        }
        return t - began;
    }

    /** The wall of snow is where the wind begins, and not before or behind it. */
    @Test
    public void whatComesDownIsTheGust() {
        for (double[] w : WAY) for (double t = 8000; t < 8200; t += .05) {
            double here = Gale.along(w[0], w[1]), n = Gale.last(t, w[0], w[1]);
            for (int g = 0; g < 2; g++) {
                double off = Gale.front(t, n + g, w[1]) - here;
                if (off < 0 && off > -Gale.PACE * .6) assertEquals("not here yet, " + off, 0, Gale.at(t, w[0], w[1]), .01);
                if (off > Gale.PACE * .5 && off < Gale.PACE * 1.2 && w[1] != WAY[0][1] && w[1] != WAY[6][1] && w[1] != WAY[2][1]) assertTrue("it is here, " + off + " " + w[1], Gale.at(t, w[0], w[1]) > .5);
            }
        }
    }

    /** The iron at Kilnhall is down until Runa has let somebody by, and up for everybody whose story has gone past that, however old it is. */
    @Test
    public void theIronGoesUpForWhoeverIsLetIn() {
        for (String s : new String[]{"", "s fire 1", "s fire 2", "s fire 3", "s fire 3\nf light.here"}) assertTrue(s, Bars.down(story(s)));
        for (String s : new String[]{"s fire 4", "s fire 4\nf light.brought", "s fire 5", "s fire -1", "s fire 3\nf met.hald", "s fire 3\nf felled.hald", "s fire 2\nf freed.kiln"}) assertTrue(s, !Bars.down(story(s)));
        // Nobody gets in by running at it, and whoever is in gets out.
        for (double z = Bars.Z + 3, was = z; z > Bars.Z - 3; was = z, z -= .9) assertTrue(Bars.hold(Bars.X, Math.max(was, Bars.Z), z) >= Bars.Z + Bars.NEAR);
        assertEquals(Bars.Z + .1, Bars.hold(Bars.X, Bars.Z - .1, Bars.Z + .1), 0);
        assertTrue(Bars.behind(Bars.X, Bars.Z - .1) && !Bars.behind(Bars.X, Bars.Z + .1));
    }

    private static com.hoard.rpg.story.Tale story(String s) {
        com.hoard.rpg.story.Tale t = new com.hoard.rpg.story.Tale();
        t.read("f realm\ns road -1\n" + s);
        return t;
    }

    private static boolean gust(double wind, double open, double back, double speed) {
        Flame f = new Flame();
        f.light();
        f.size = 1;
        for (double t = 0; t < 2.4; t += DT) if (f.step(DT, wind, open, back, speed)) return true;
        return false;
    }
}
