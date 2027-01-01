package com.hoard.rpg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CrowdTest {
    @Test
    public void aloneNothingChanges() {
        assertEquals(1, Crowd.health(1), 0);
        assertEquals(1, Crowd.poise(1), 0);
        assertEquals(2, Crowd.attackers(2, 1));
        // Nobody near at the moment, as when a mark goes on burning behind us.
        assertEquals(1, Crowd.health(0), 0);
    }

    @Test
    public void whomToGoFor() {
        assertTrue("the nearer", Crowd.pull(3, false, 0, false) < Crowd.pull(9, false, 0, false));
        assertTrue("who hurt it, a little further off", Crowd.pull(6, true, 0, false) < Crowd.pull(4, false, 0, false));
        assertTrue("but not from the other end of the field", Crowd.pull(20, true, 0, false) > Crowd.pull(4, false, 0, false));
        assertTrue("who has nobody on him", Crowd.pull(5, false, 0, false) < Crowd.pull(4, false, 2, false));
        assertTrue("it stays with the one it has", Crowd.pull(5, false, 0, true) < Crowd.pull(4, false, 0, false));
    }

    @Test
    public void eachFriendMakesItHarderButNotForHim() {
        for (int n = 2; n <= Crowd.MOST; n++) {
            assertTrue(Crowd.health(n) > Crowd.health(n - 1));
            assertTrue(Crowd.poise(n) > Crowd.poise(n - 1));
            // Together it still goes quicker than alone: company is meant to be worth it.
            assertTrue(Crowd.health(n) / n < Crowd.health(n - 1) / (n - 1));
        }
        assertEquals(2.8f, Crowd.health(4), 1e-5);
        assertEquals(1.9f, Crowd.poise(4), 1e-5);
        assertEquals(2.8f, Crowd.health(9), 1e-5);
    }

    /** Nobody who can be frightened ends up standing in a fire, and a fire in the way keeps nobody from coming for ever. */
    @Test
    public void roundTheFireAndNotThroughIt() {
        double[] out = {0, 0};
        assertTrue("too far off to matter", !Crowd.skirt(9, 0, -9, 0, 0, 0, 2, out));
        assertTrue("behind him", !Crowd.skirt(2.3, 0, 9, 0, 0, 0, 2, out));
        assertTrue("we stand on his side of it", !Crowd.skirt(2.8, 0, 2.4, .1, 0, 0, 2, out));
        assertTrue("he stands in it", Crowd.skirt(1, 0, -9, 0, 0, 0, 2, out));
        assertEquals("and gets out the short way", 1, out[0], 1e-9);
        assertTrue("in the very middle there is a way too", Crowd.skirt(0, 0, 0, 0, 0, 0, 2, out) && out[0] * out[0] + out[1] * out[1] > .9);
        for (int from = 0; from < 360; from += 15) for (double wide = 1; wide < 3; wide += .7) {
            double a = Math.toRadians(from), x = Math.cos(a) * 7, z = Math.sin(a) * 7, toX = -x, toZ = -z + .3, step = .25;
            int n = 0;
            for (; n < 400 && Math.hypot(toX - x, toZ - z) > .4; n++) {
                if (!Crowd.skirt(x, z, toX, toZ, 0, 0, wide, out)) {
                    double l = Math.hypot(toX - x, toZ - z);
                    out[0] = (toX - x) / l;
                    out[1] = (toZ - z) / l;
                }
                assertEquals(1, Math.hypot(out[0], out[1]), .01);
                x += out[0] * step;
                z += out[1] * step;
                assertTrue("in the fire at " + x + " " + z, Math.hypot(x, z) > wide - .26);
            }
            assertTrue("never got round from " + from, n < 400);
        }
    }
}
