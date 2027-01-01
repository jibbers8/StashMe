package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WokenTest {
    private static boolean wakes(Woken w, String who, String kind, double x, double now) {
        if (w.already(who, kind, x, 0, now)) return false;
        w.woke(who, kind, x, 0, now);
        return true;
    }

    @Test
    public void aloneItIsAlwaysOurWord() {
        Woken w = new Woken();
        for (int i = 0; i < 3; i++) assertTrue(wakes(w, "a", "wolf", i, i * .1));
        assertTrue(wakes(w, "a", "ogre", 0, 1));
    }

    @Test
    public void threeWolvesAreThreeHoweverManySaySo() {
        Woken w = new Woken();
        int n = 0;
        for (String who : new String[]{"a", "b", "c", "d"}) for (int i = 0; i < 3; i++) if (wakes(w, who, "wolf", i * 2 + who.charAt(0) * .01, 2)) n++;
        assertTrue("" + n, n == 3);
    }

    @Test
    public void anotherPlaceAnotherTimeAnotherKind() {
        Woken w = new Woken();
        assertTrue(wakes(w, "a", "goblin cutter", 0, 0));
        assertTrue(wakes(w, "b", "goblin cutter", 200, 1));
        assertTrue(wakes(w, "b", "ogre", 0, 1));
        assertFalse(wakes(w, "b", "goblin cutter", 3, 1));
        assertTrue(wakes(w, "b", "goblin cutter", 3, 500));
    }
}
