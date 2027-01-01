package com.hoard.rpg;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AmbushTest {
    @Test
    public void onlyWhoeverDoesNotKnow() {
        assertEquals(2, Ambush.times(false, false, false, Foe.Way.SKIRMISH));
        assertEquals(2, Ambush.times(false, false, false, Foe.Way.BRUTE));
        assertEquals("knows", 1, Ambush.times(true, false, false, Foe.Way.SKIRMISH));
        assertEquals("does not care", 1, Ambush.times(false, true, false, Foe.Way.SKIRMISH));
        assertEquals("down", 1, Ambush.times(false, false, true, Foe.Way.SKIRMISH));
        assertEquals("dragon", 1, Ambush.times(false, false, false, Foe.Way.DRAGON));
    }

    /** Creeping up on a back one comes within reach of a sword before one is heard, and walking up to it one does not. */
    @Test
    public void creepingGetsThere() {
        float reach = Moves.of("sword.1").reach;
        assertTrue(Ambush.heard(2.3, true) < reach - 1);
        assertTrue(Ambush.heard(4.4, false) > reach && Ambush.heard(2.3, false) > reach);
    }
}
