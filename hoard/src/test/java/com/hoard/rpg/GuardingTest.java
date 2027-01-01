package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class GuardingTest {
    @Test
    public void oneThatComesBackByItselfTurnsNothing() {
        Guarding g = new Guarding();
        assertEquals(100, g.up(100, false, -99));
        // Struck out of it with the button still down, and up again behind every blow.
        for (int now = 112; now < 300; now += 12) assertEquals(Guarding.LATE, g.up(now, true, -99));
        assertEquals("but asking for it anew does", 300, g.up(300, false, -99));
    }

    @Test
    public void beatingOnTheButtonIsNoParry() {
        Guarding g = new Guarding();
        g.up(100, false, -99);
        for (int now = 104; now < 200; now += 4) assertEquals(Guarding.LATE, g.up(now, false, -99));
    }

    @Test
    public void whoHasJustTurnedOneMayTurnTheNext() {
        Guarding g = new Guarding();
        g.up(100, false, -99);
        assertEquals(105, g.up(105, false, 102));
    }
}
