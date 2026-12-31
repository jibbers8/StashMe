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
}
